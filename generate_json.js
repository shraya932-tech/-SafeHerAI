const fs = require('fs');

const CENTER_LAT = 13.0425;
const CENTER_LNG = 77.6180;
const NUM_INCIDENTS = 15;
const OUTPUT_FILE = "firebase_seed_data.json";

const INCIDENT_TYPES = ["Harassment", "Theft", "Unsafe Area"];
const DESCRIPTIONS = [
    "Test incident for heatmap",
    "Reported suspicious activity near the junction",
    "Street lights not working, very dark",
    "Crowded area but felt unsafe",
    "Phone snatching incident reported"
];

function generateRandomPoint(lat, lng, radiusKm) {
    const radiusInDegrees = radiusKm / 111.0;
    const u = Math.random();
    const v = Math.random();
    const w = radiusInDegrees * Math.sqrt(u);
    const t = 2 * Math.PI * v;
    const x = w * Math.cos(t);
    const y = w * Math.sin(t);
    const newLat = x + lat;
    const newLng = y / Math.cos(lat * Math.PI / 180) + lng;
    return { lat: newLat, lng: newLng };
}

const data = {};
const currentTime = Date.now();

for (let i = 0; i < NUM_INCIDENTS; i++) {
    const point = generateRandomPoint(CENTER_LAT, CENTER_LNG, 2.0);
    const reportId = `seed_incident_${i}`;
    
    data[reportId] = {
        id: reportId,
        latitude: point.lat,
        longitude: point.lng,
        locationName: "Hebbal, Bangalore",
        type: INCIDENT_TYPES[Math.floor(Math.random() * INCIDENT_TYPES.length)],
        severity: Math.floor(Math.random() * 3) + 3, // 3 to 5
        description: DESCRIPTIONS[Math.floor(Math.random() * DESCRIPTIONS.length)],
        timestamp: currentTime
    };
}

fs.writeFileSync(OUTPUT_FILE, JSON.stringify(data, null, 2));
console.log(`Successfully generated ${NUM_INCIDENTS} incidents in ${OUTPUT_FILE}`);
