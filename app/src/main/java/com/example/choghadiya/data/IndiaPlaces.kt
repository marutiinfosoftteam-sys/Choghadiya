package com.example.choghadiya.data

import android.content.Context
import com.example.choghadiya.model.CityLocation
import java.nio.charset.StandardCharsets
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sqrt

/**
 * Offline database of every populated place in India (cities, towns and villages).
 *
 * Source: GeoNames (www.geonames.org), CC BY 4.0 — filtered and converted by
 * tools/geonames/build_india_places.mjs into the compact asset `india_places.bin`.
 * The whole file is kept in memory (~11 MB) and searched by binary search on names
 * sorted by [normalize]d key, so search works without any network connection.
 */
class IndiaPlaces private constructor(private val data: ByteArray) {

    data class Place(
        val index: Int,
        val name: String,
        val state: String,
        val district: String,
        val latitude: Double,
        val longitude: Double,
        /** Importance used for ordering: capitals and big towns first. */
        val rank: Int
    ) {
        /** "Rampur, Uttar Pradesh" – the name shown in the app once selected. */
        val displayName: String get() = if (state.isBlank()) name else "$name, $state"

        fun toCityLocation() = CityLocation(displayName, latitude, longitude, TIME_ZONE)
    }

    data class SearchResult(val places: List<Place>, val totalMatches: Int)

    val states: List<String>
    val districts: List<String>
    val size: Int

    private val stateKeys: Array<String>
    private val districtKeys: Array<String>
    private val latMinE5: Int
    private val lngMinE5: Int
    private val offsets: IntArray
    private val aliasOffsets: IntArray

    init {
        var pos = 0
        require(data.size > 8 && String(data, 0, 4, StandardCharsets.US_ASCII) == "CPLC") { "Not a place database" }
        pos += 4
        val version = u8(pos); pos += 1
        require(version == 1) { "Unsupported place database version $version" }

        val stateCount = u8(pos); pos += 1
        states = List(stateCount) { val s = str(pos); pos += 1 + u8(pos); s }
        val districtCount = u16(pos); pos += 2
        districts = List(districtCount) { val s = str(pos); pos += 1 + u8(pos); s }
        stateKeys = Array(stateCount) { normalize(states[it]) }
        districtKeys = Array(districtCount) { normalize(districts[it]) }

        size = u32(pos); pos += 4
        latMinE5 = i32(pos); pos += 4
        lngMinE5 = i32(pos); pos += 4
        offsets = IntArray(size)
        for (i in 0 until size) {
            offsets[i] = pos
            pos += 1 + u8(pos) + RECORD_TAIL
        }
        val aliasCount = u32(pos); pos += 4
        aliasOffsets = IntArray(aliasCount)
        for (i in 0 until aliasCount) {
            aliasOffsets[i] = pos
            pos += 1 + u8(pos) + 3
        }
        require(pos == data.size) { "Corrupt place database" }
    }

    fun place(index: Int): Place {
        val o = offsets[index]
        val len = u8(o)
        var p = o + 1 + len
        val state = u8(p); p += 1
        val district = u16(p); p += 2
        val lat = (latMinE5 + u24(p)) / 1e5; p += 3
        val lng = (lngMinE5 + u24(p)) / 1e5; p += 3
        val rank = u8(p)
        return Place(
            index = index,
            name = String(data, o + 1, len, StandardCharsets.UTF_8),
            state = states[state],
            district = districts[district],
            latitude = lat,
            longitude = lng,
            rank = rank
        )
    }

    /**
     * Prefix search on place names and alternate names. Extra words after the name are
     * matched against the state or district: "rampur bareilly", "surat gujarat".
     */
    fun search(query: String, limit: Int = 60): SearchResult {
        val q = normalize(query)
        if (q.isEmpty()) return SearchResult(emptyList(), 0)
        val hits = HashMap<Int, Boolean>() // place index -> exact name match

        fun addNameMatches(prefix: String, qualifier: String?) {
            val bytes = prefix.toByteArray(StandardCharsets.UTF_8)
            var i = lowerBound(size) { compare(nameKey(it), bytes) >= 0 }
            var scanned = 0
            while (i < size && scanned < MAX_SCAN) {
                val key = nameKey(i)
                if (!startsWith(key, bytes)) break
                if (qualifier == null || qualifies(i, qualifier)) {
                    val exact = key.size == bytes.size
                    hits[i] = (hits[i] ?: false) || exact
                }
                i++; scanned++
            }
        }

        fun addAliasMatches(prefix: String, qualifier: String?) {
            val bytes = prefix.toByteArray(StandardCharsets.UTF_8)
            var i = lowerBound(aliasOffsets.size) { compare(aliasKey(it), bytes) >= 0 }
            var scanned = 0
            while (i < aliasOffsets.size && scanned < MAX_SCAN) {
                val key = aliasKey(i)
                if (!startsWith(key, bytes)) break
                val target = aliasTarget(i)
                if (qualifier == null || qualifies(target, qualifier)) {
                    hits[target] = (hits[target] ?: false) || key.size == bytes.size
                }
                i++; scanned++
            }
        }

        addNameMatches(q, null)
        addAliasMatches(q, null)
        // "name qualifier": try every split point so multi-word names and aliases still work.
        var space = q.indexOf(' ')
        while (space > 0) {
            val prefix = q.substring(0, space)
            val qualifier = q.substring(space + 1)
            addNameMatches(prefix, qualifier)
            addAliasMatches(prefix, qualifier)
            space = q.indexOf(' ', space + 1)
        }

        // Also match exact state names (e.g. "Goa", "Sikkim") or state/district prefixes when no place matched.
        val exactStateIds = stateKeys.indices.filterTo(HashSet()) { it > 0 && stateKeys[it] == q }
        val fallbackStateIds = if (hits.isEmpty() && q.length >= 3) {
            stateKeys.indices.filterTo(HashSet()) { it > 0 && stateKeys[it].startsWith(q) }
        } else emptySet()
        val targetStateIds = if (fallbackStateIds.isEmpty()) exactStateIds else exactStateIds + fallbackStateIds
        val targetDistrictIds = if (hits.isEmpty() && targetStateIds.isEmpty() && q.length >= 3) {
            districtKeys.indices.filterTo(HashSet()) { it > 0 && districtKeys[it].startsWith(q) }
        } else emptySet()
        if (targetStateIds.isNotEmpty() || targetDistrictIds.isNotEmpty()) {
            for (i in 0 until size) {
                val o = offsets[i] + 1 + u8(offsets[i])
                if (u8(o) in targetStateIds || u16(o + 1) in targetDistrictIds) {
                    if (i !in hits) hits[i] = false
                }
            }
        }

        if (hits.isEmpty() || limit <= 0) return SearchResult(emptyList(), hits.size)

        val thresholdScore = if (hits.size <= limit) 0 else {
            val counts = IntArray(512)
            for ((index, exact) in hits) {
                counts[(if (exact) 256 else 0) + rankAt(index)]++
            }
            var seen = 0
            var threshold = 0
            for (s in 511 downTo 0) {
                seen += counts[s]
                if (seen >= limit) {
                    threshold = s
                    break
                }
            }
            threshold
        }

        val ordered = hits.entries
            .asSequence()
            .filter { (index, exact) -> (if (exact) 256 else 0) + rankAt(index) >= thresholdScore }
            .map { (index, exact) -> Triple(index, exact, place(index)) }
            .sortedWith(
                compareByDescending<Triple<Int, Boolean, Place>> { it.second }
                    .thenByDescending { it.third.rank }
                    .thenBy { it.third.name.length }
                    .thenBy { it.third.displayName }
            )
            .take(limit)
            .map { it.third }
            .toList()
        return SearchResult(ordered, hits.size)
    }

    /** Nearest place to the given coordinates and its distance in km, or null if empty. */
    fun nearest(latitude: Double, longitude: Double): Pair<Place, Double>? {
        if (size == 0) return null
        val cosLat = cos(Math.toRadians(latitude))
        var best = -1
        var bestScore = Double.MAX_VALUE
        for (i in 0 until size) {
            val o = offsets[i] + 1 + u8(offsets[i]) + 3
            val dLat = (latMinE5 + u24(o)) / 1e5 - latitude
            val dLng = ((lngMinE5 + u24(o + 3)) / 1e5 - longitude) * cosLat
            val score = dLat * dLat + dLng * dLng
            if (score < bestScore) { bestScore = score; best = i }
        }
        val place = place(best)
        return place to distanceKm(latitude, longitude, place.latitude, place.longitude)
    }

    private fun rankAt(index: Int): Int {
        val o = offsets[index]
        return u8(o + 1 + u8(o) + 9)
    }

    private fun qualifies(index: Int, qualifier: String): Boolean {
        val o = offsets[index] + 1 + u8(offsets[index])
        return stateKeys[u8(o)].startsWith(qualifier) || districtKeys[u16(o + 1)].startsWith(qualifier)
    }

    private fun nameKey(index: Int): ByteArray {
        val o = offsets[index]
        return normalize(String(data, o + 1, u8(o), StandardCharsets.UTF_8)).toByteArray(StandardCharsets.UTF_8)
    }

    private fun aliasKey(index: Int): ByteArray {
        val o = aliasOffsets[index]
        return data.copyOfRange(o + 1, o + 1 + u8(o))
    }

    private fun aliasTarget(index: Int): Int {
        val o = aliasOffsets[index]
        return u24(o + 1 + u8(o))
    }

    private inline fun lowerBound(count: Int, isAtOrAfter: (Int) -> Boolean): Int {
        var lo = 0
        var hi = count
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (isAtOrAfter(mid)) hi = mid else lo = mid + 1
        }
        return lo
    }

    private fun u8(p: Int) = data[p].toInt() and 0xFF
    private fun u16(p: Int) = (u8(p) shl 8) or u8(p + 1)
    private fun u24(p: Int) = (u8(p) shl 16) or (u8(p + 1) shl 8) or u8(p + 2)
    private fun u32(p: Int) = (u8(p) shl 24) or (u8(p + 1) shl 16) or (u8(p + 2) shl 8) or u8(p + 3)
    private fun i32(p: Int) = u32(p)
    private fun str(p: Int) = String(data, p + 1, u8(p), StandardCharsets.UTF_8)

    companion object {
        const val ASSET_NAME = "india_places.bin"
        /** All of India observes Indian Standard Time. */
        const val TIME_ZONE = "Asia/Kolkata"
        private const val RECORD_TAIL = 1 + 2 + 3 + 3 + 1 // state, district, lat, lng, rank
        private const val MAX_SCAN = 250_000

        @Volatile
        private var instance: IndiaPlaces? = null

        fun parse(bytes: ByteArray) = IndiaPlaces(bytes)

        /** Loads (once) from the APK assets. Call off the main thread. */
        fun load(context: Context): IndiaPlaces =
            instance ?: synchronized(this) {
                instance ?: readAssetBytes(context.applicationContext ?: context).let(::parse)
                    .also { instance = it }
            }

        private fun readAssetBytes(context: Context): ByteArray =
            context.assets.open(ASSET_NAME).use { stream ->
                val expected = stream.available()
                if (expected > 0) {
                    val exact = ByteArray(expected)
                    var offset = 0
                    while (offset < expected) {
                        val read = stream.read(exact, offset, expected - offset)
                        if (read < 0) break
                        offset += read
                    }
                    if (offset == expected && stream.read() == -1) return exact
                    val extra = stream.readBytes()
                    return if (extra.isEmpty()) exact.copyOf(offset) else exact.copyOf(offset) + extra
                }
                stream.readBytes()
            }

        /**
         * Search key: ASCII letters/digits lower-cased; Indic, Arabic, Meetei and Ol Chiki
         * script characters kept; everything else collapses to single spaces.
         * Must match normalize() in tools/geonames/build_india_places.mjs.
         */
        fun normalize(text: String): String {
            val out = StringBuilder(text.length)
            var pendingSpace = false
            var i = 0
            while (i < text.length) {
                val cp = text.codePointAt(i)
                i += Character.charCount(cp)
                val mapped: Int? = when {
                    cp in '0'.code..'9'.code || cp in 'a'.code..'z'.code -> cp
                    cp in 'A'.code..'Z'.code -> cp + 32
                    cp >= 128 && KEEP_RANGES.any { cp in it } -> cp
                    else -> null
                }
                if (mapped == null) {
                    pendingSpace = out.isNotEmpty()
                    continue
                }
                if (pendingSpace) { out.append(' '); pendingSpace = false }
                out.appendCodePoint(mapped)
            }
            return out.toString()
        }

        private val KEEP_RANGES = listOf(
            0x0600..0x06FF, 0x0750..0x077F, 0x0900..0x0DFF, 0x1C50..0x1C7F, 0xAAE0..0xAAFF, 0xABC0..0xABFF
        )

        fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
            val dLat = Math.toRadians(lat2 - lat1)
            val dLng = Math.toRadians(lng2 - lng1)
            val a = Math.sin(dLat / 2).let { it * it } +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * Math.sin(dLng / 2).let { it * it }
            return 2 * 6371.0 * asin(sqrt(a))
        }

        private fun compare(a: ByteArray, b: ByteArray): Int {
            val n = minOf(a.size, b.size)
            for (i in 0 until n) {
                val x = a[i].toInt() and 0xFF
                val y = b[i].toInt() and 0xFF
                if (x != y) return x - y
            }
            return a.size - b.size
        }

        private fun startsWith(key: ByteArray, prefix: ByteArray): Boolean {
            if (key.size < prefix.size) return false
            for (i in prefix.indices) if (key[i] != prefix[i]) return false
            return true
        }
    }
}
