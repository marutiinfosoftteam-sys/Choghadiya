// Builds app/src/main/assets/india_places.bin from the official GeoNames dump.
//
// Data source: GeoNames (https://www.geonames.org), licensed under Creative Commons
// Attribution 4.0 (https://creativecommons.org/licenses/by/4.0/). The data is filtered and
// converted (see below); attribution is shown in the app's About screen.
//
// Usage (Node 20+):
//   1. Download and unzip into one folder:
//        https://download.geonames.org/export/dump/IN.zip            -> IN.txt
//        https://download.geonames.org/export/dump/admin1CodesASCII.txt
//        https://download.geonames.org/export/dump/admin2Codes.txt
//   2. node tools/geonames/build_india_places.mjs <that folder> app/src/main/assets/india_places.bin
//
// What is kept: every populated place (feature class P) in India except abandoned (PPLQ),
// destroyed (PPLW) and historical (PPLH, PPLCH) places. All of India uses Indian Standard
// Time, so every place gets Asia/Kolkata (GeoNames tags 3 border villages Asia/Karachi;
// that is corrected here). Names use GeoNames' ASCII spelling; for larger places, ASCII and
// Indic-script alternate names are added as search aliases (e.g. "Bombay" -> Mumbai).
//
// Binary format (big-endian), version 1 — must match IndiaPlaces.kt:
//   "CPLC" u8 version
//   u8 stateCount   { u8 len, utf8 }      index 0 = unknown
//   u16 districtCount { u8 len, utf8 }    index 0 = unknown
//   u32 placeCount, i32 latMinE5, i32 lngMinE5
//   placeCount × { u8 len, ascii name, u8 state, u16 district, u24 lat-latMin, u24 lng-lngMin, u8 rank }
//       sorted by normalized key (unsigned UTF-8 byte order)
//   u32 aliasCount × { u8 len, utf8 key, u24 placeIndex }   sorted by key (end of file)

import fs from 'node:fs';
import path from 'node:path';
import readline from 'node:readline';

const [, , srcDir, outFile] = process.argv;
if (!srcDir || !outFile) {
  console.error('usage: node build_india_places.mjs <geonames folder> <output .bin>');
  process.exit(2);
}

const EXCLUDED = new Set(['PPLQ', 'PPLW', 'PPLH', 'PPLCH']);
const FEATURE_SCORE = { PPLC: 7, PPLA: 6, PPLA2: 5, PPLA3: 4, PPLA4: 4, PPLA5: 4, PPL: 2 };

// ---- Key normalisation (must match IndiaPlaces.normalize in Kotlin) -------------------
// ASCII letters/digits are lower-cased; code points in the Indic / Arabic / Meetei / Ol Chiki
// script blocks are kept as-is; everything else becomes a single space; trimmed.
const KEEP_RANGES = [[0x0600, 0x06ff], [0x0750, 0x077f], [0x0900, 0x0dff], [0x1c50, 0x1c7f], [0xaae0, 0xaaff], [0xabc0, 0xabff]];
function keepNonAscii(cp) { return KEEP_RANGES.some(([a, b]) => cp >= a && cp <= b); }
export function normalize(text) {
  let out = '';
  let pendingSpace = false;
  for (const ch of text) {
    const cp = ch.codePointAt(0);
    let mapped = null;
    if (cp < 128) {
      if ((cp >= 48 && cp <= 57) || (cp >= 97 && cp <= 122)) mapped = ch;
      else if (cp >= 65 && cp <= 90) mapped = String.fromCharCode(cp + 32);
    } else if (keepNonAscii(cp)) mapped = ch;
    if (mapped === null) { pendingSpace = out.length > 0; continue; }
    if (pendingSpace) { out += ' '; pendingSpace = false; }
    out += mapped;
  }
  return out;
}
const isAscii = s => /^[\x20-\x7e]+$/.test(s);
const isIndicOnly = s => [...s].every(ch => { const cp = ch.codePointAt(0); return cp === 32 || keepNonAscii(cp) || cp === 0x200c || cp === 0x200d; });

// ---- Admin names -------------------------------------------------------------------------
function readLines(file) { return fs.readFileSync(file, 'utf8').split('\n').filter(Boolean).map(l => l.split('\t')); }
const stateName = new Map();
for (const f of readLines(path.join(srcDir, 'admin1CodesASCII.txt'))) if (f[0].startsWith('IN.')) stateName.set(f[0].slice(3), f[2] || f[1]);
const districtName = new Map();
for (const f of readLines(path.join(srcDir, 'admin2Codes.txt'))) if (f[0].startsWith('IN.')) districtName.set(f[0].slice(3), f[2] || f[1]);

const states = [''];
const stateIndex = new Map([['', 0]]);
const districts = [''];
const districtIndex = new Map([['', 0]]);
function intern(list, index, value) {
  if (!index.has(value)) { index.set(value, list.length); list.push(value); }
  return index.get(value);
}

// ---- Places ---------------------------------------------------------------------------------
const places = [];
let skipped = 0, tzCorrected = 0;
const rl = readline.createInterface({ input: fs.createReadStream(path.join(srcDir, 'IN.txt')) });
for await (const line of rl) {
  const f = line.split('\t');
  if (f[6] !== 'P' || EXCLUDED.has(f[7])) { if (f[6] === 'P') skipped++; continue; }
  const name = (f[2] || f[1]).trim();
  const key = normalize(name);
  if (!key || Buffer.byteLength(name) > 255) { skipped++; continue; }
  if (f[17] !== 'Asia/Kolkata') tzCorrected++;
  const lat = Math.round(parseFloat(f[4]) * 1e5);
  const lng = Math.round(parseFloat(f[5]) * 1e5);
  const state = stateName.get(f[10]) || '';
  const district = f[11] ? (districtName.get(`${f[10]}.${f[11]}`) || '') : '';
  const population = parseInt(f[14] || '0', 10) || 0;
  const featureScore = FEATURE_SCORE[f[7]] ?? 1;
  const rank = Math.min(255, featureScore * 30 + Math.min(29, Math.floor(Math.log10(population + 1) * 4)));
  places.push({
    name, key, keyBytes: Buffer.from(key, 'utf8'), lat, lng, rank,
    state: intern(states, stateIndex, state),
    district: intern(districts, districtIndex, district),
    alternates: (featureScore >= 4 || population >= 5000) ? f[3] : ''
  });
}

places.sort((a, b) => Buffer.compare(a.keyBytes, b.keyBytes) || b.rank - a.rank || a.name.localeCompare(b.name));

// ---- Aliases (ASCII + Indic-script alternate names of larger places) -----------------------
const aliases = [];
places.forEach((p, index) => {
  if (!p.alternates) return;
  const seen = new Set([p.key]);
  let added = 0;
  for (const raw of p.alternates.split(',')) {
    const alt = raw.trim();
    if (alt.length < 2 || alt.length > 60 || added >= 12) continue;
    if (!isAscii(alt) && !isIndicOnly(alt)) continue;
    const key = normalize(alt);
    if (!key || seen.has(key) || Buffer.byteLength(key) > 255) continue;
    seen.add(key);
    aliases.push({ keyBytes: Buffer.from(key, 'utf8'), index });
    added++;
  }
});
aliases.sort((a, b) => Buffer.compare(a.keyBytes, b.keyBytes) || a.index - b.index);

// ---- Write ----------------------------------------------------------------------------------
let latMin = Infinity, lngMin = Infinity, latMax = -Infinity, lngMax = -Infinity;
for (const p of places) {
  latMin = Math.min(latMin, p.lat); latMax = Math.max(latMax, p.lat);
  lngMin = Math.min(lngMin, p.lng); lngMax = Math.max(lngMax, p.lng);
}
const maxLatOff = latMax - latMin;
const maxLngOff = lngMax - lngMin;
if (maxLatOff >= 1 << 24 || maxLngOff >= 1 << 24) throw new Error('coordinate range exceeds 24 bits');
if (places.length >= 1 << 24) throw new Error('too many places for 24-bit alias index');
if (states.length > 255 || districts.length > 65535) throw new Error('too many admin names');

const chunks = [];
const u8 = v => { const b = Buffer.alloc(1); b.writeUInt8(v); chunks.push(b); };
const u16 = v => { const b = Buffer.alloc(2); b.writeUInt16BE(v); chunks.push(b); };
const u24 = v => { const b = Buffer.alloc(3); b.writeUIntBE(v, 0, 3); chunks.push(b); };
const u32 = v => { const b = Buffer.alloc(4); b.writeUInt32BE(v); chunks.push(b); };
const i32 = v => { const b = Buffer.alloc(4); b.writeInt32BE(v); chunks.push(b); };
const str = s => { const b = Buffer.from(s, 'utf8'); if (b.length > 255) throw new Error('string too long: ' + s); u8(b.length); chunks.push(b); };

chunks.push(Buffer.from('CPLC', 'ascii'));
u8(1);
u8(states.length); states.forEach(str);
u16(districts.length); districts.forEach(str);
u32(places.length); i32(latMin); i32(lngMin);
for (const p of places) {
  str(p.name); u8(p.state); u16(p.district); u24(p.lat - latMin); u24(p.lng - lngMin); u8(p.rank);
}
u32(aliases.length);
for (const a of aliases) { u8(a.keyBytes.length); chunks.push(a.keyBytes); u24(a.index); }

const out = Buffer.concat(chunks);
fs.mkdirSync(path.dirname(outFile), { recursive: true });
fs.writeFileSync(outFile, out);
console.log(JSON.stringify({
  places: places.length, aliases: aliases.length, states: states.length - 1, districts: districts.length - 1,
  skipped, timeZoneCorrected: tzCorrected, bytes: out.length
}));
