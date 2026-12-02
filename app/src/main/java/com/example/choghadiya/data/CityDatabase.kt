package com.example.choghadiya.data

import com.example.choghadiya.model.CityLocation

object CityDatabase {

    val DEFAULT_CITY = CityLocation("New Delhi, India", 28.6139, 77.2090, "Asia/Kolkata")
    val MUMBAI = CityLocation("Mumbai, India", 19.0760, 72.8777, "Asia/Kolkata")

    val CITIES = listOf(
        CityLocation("New Delhi, India", 28.6139, 77.2090, "Asia/Kolkata"),
        MUMBAI,
        CityLocation("Ahmedabad, India", 23.0225, 72.5714, "Asia/Kolkata"),
        CityLocation("Bengaluru, India", 12.9716, 77.5946, "Asia/Kolkata"),
        CityLocation("Kolkata, India", 22.5726, 88.3639, "Asia/Kolkata"),
        CityLocation("Chennai, India", 13.0827, 80.2707, "Asia/Kolkata"),
        CityLocation("Hyderabad, India", 17.3850, 78.4867, "Asia/Kolkata"),
        CityLocation("Pune, India", 18.5204, 73.8567, "Asia/Kolkata"),
        CityLocation("Jaipur, India", 26.9124, 75.7873, "Asia/Kolkata"),
        CityLocation("Surat, India", 21.1702, 72.8311, "Asia/Kolkata"),
        CityLocation("Vadodara, India", 22.3072, 73.1812, "Asia/Kolkata"),
        CityLocation("Rajkot, India", 22.3039, 70.8022, "Asia/Kolkata"),
        CityLocation("Lucknow, India", 26.8467, 80.9462, "Asia/Kolkata"),
        CityLocation("Varanasi, India", 25.3176, 82.9739, "Asia/Kolkata"),
        CityLocation("Patna, India", 25.5941, 85.1376, "Asia/Kolkata"),
        CityLocation("Bhopal, India", 23.2599, 77.4126, "Asia/Kolkata"),
        CityLocation("Indore, India", 22.7196, 75.8577, "Asia/Kolkata"),
        CityLocation("Chandigarh, India", 30.7333, 76.7794, "Asia/Kolkata"),
        CityLocation("Amritsar, India", 31.6340, 74.8723, "Asia/Kolkata"),
        CityLocation("Nagpur, India", 21.1458, 79.0882, "Asia/Kolkata"),
        CityLocation("Nashik, India", 20.0059, 73.7898, "Asia/Kolkata"),
        CityLocation("Thane, India", 19.2183, 72.9781, "Asia/Kolkata"),
        CityLocation("Agra, India", 27.1767, 78.0081, "Asia/Kolkata"),
        CityLocation("Kanpur, India", 26.4499, 80.3319, "Asia/Kolkata"),
        CityLocation("Guwahati, India", 26.1445, 91.7362, "Asia/Kolkata"),
        CityLocation("Bhubaneswar, India", 20.2961, 85.8245, "Asia/Kolkata"),
        CityLocation("Coimbatore, India", 11.0168, 76.9558, "Asia/Kolkata"),
        CityLocation("Kochi, India", 9.9312, 76.2673, "Asia/Kolkata"),
        CityLocation("Thiruvananthapuram, India", 8.5241, 76.9366, "Asia/Kolkata"),
        CityLocation("Madurai, India", 9.9252, 78.1198, "Asia/Kolkata"),
        CityLocation("Visakhapatnam, India", 17.6868, 83.2185, "Asia/Kolkata"),
        CityLocation("Vijayawada, India", 16.5062, 80.6480, "Asia/Kolkata"),
        CityLocation("Gwalior, India", 26.2183, 78.1828, "Asia/Kolkata"),
        CityLocation("Jodhpur, India", 26.2389, 73.0243, "Asia/Kolkata"),
        CityLocation("Udaipur, India", 24.5854, 73.7125, "Asia/Kolkata"),
        CityLocation("Dehradun, India", 30.3165, 78.0322, "Asia/Kolkata"),
        CityLocation("Shimla, India", 31.1048, 77.1734, "Asia/Kolkata"),
        CityLocation("Jammu, India", 32.7266, 74.8570, "Asia/Kolkata"),
        CityLocation("Srinagar, India", 34.0837, 74.7973, "Asia/Kolkata"),
        CityLocation("Ranchi, India", 23.3441, 85.3096, "Asia/Kolkata"),
        CityLocation("Raipur, India", 21.2514, 81.6296, "Asia/Kolkata"),
        CityLocation("Ludhiana, India", 30.9010, 75.8573, "Asia/Kolkata"),
        CityLocation("Faridabad, India", 28.4089, 77.3178, "Asia/Kolkata"),
        CityLocation("Ghaziabad, India", 28.6692, 77.4538, "Asia/Kolkata"),
        CityLocation("Noida, India", 28.5355, 77.3910, "Asia/Kolkata"),
        CityLocation("Gurugram, India", 28.4595, 77.0266, "Asia/Kolkata"),

        // International Cities
        CityLocation("London, UK", 51.5074, -0.1278, "Europe/London"),
        CityLocation("New York, USA", 40.7128, -74.0060, "America/New_York"),
        CityLocation("San Francisco, USA", 37.7749, -122.4194, "America/Los_Angeles"),
        CityLocation("Chicago, USA", 41.8781, -87.6298, "America/Chicago"),
        CityLocation("Houston, USA", 29.7604, -95.3698, "America/Chicago"),
        CityLocation("Toronto, Canada", 43.6532, -79.3832, "America/Toronto"),
        CityLocation("Vancouver, Canada", 49.2827, -123.1207, "America/Vancouver"),
        CityLocation("Dubai, UAE", 25.2048, 55.2708, "Asia/Dubai"),
        CityLocation("Abu Dhabi, UAE", 24.4539, 54.3773, "Asia/Dubai"),
        CityLocation("Singapore", 1.3521, 103.8198, "Asia/Singapore"),
        CityLocation("Tokyo, Japan", 35.6762, 139.6503, "Asia/Tokyo"),
        CityLocation("Sydney, Australia", -33.8688, 151.2093, "Australia/Sydney"),
        CityLocation("Melbourne, Australia", -37.8136, 144.9631, "Australia/Melbourne"),
        CityLocation("Auckland, New Zealand", -36.8485, 174.7633, "Pacific/Auckland"),
        CityLocation("Bangkok, Thailand", 13.7563, 100.5018, "Asia/Bangkok"),
        CityLocation("Kuala Lumpur, Malaysia", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
        CityLocation("Kathmandu, Nepal", 27.7172, 85.3240, "Asia/Kathmandu"),
        CityLocation("Colombo, Sri Lanka", 6.9271, 79.8612, "Asia/Colombo")
    )
}
