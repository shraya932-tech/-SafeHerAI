import json
import random
import time
import math

# Configuration
CENTER_LAT = 13.0425
CENTER_LNG = 77.6180
RADIUS_KM = 2.0
NUM_INCIDENTS = 15
OUTPUT_FILE = "firebase_seed_data.json"

INCIDENT_TYPES = ["Harassment", "Theft", "Unsafe Area"]
DESCRIPTIONS = [
    "Test incident for heatmap",
    "Reported suspicious activity near the junction",
    "Street lights not working, very dark",
    "Crowded area but felt unsafe",
    "Phone snatching incident reported"
]

def generate_random_point(lat, lng, radius_km):
    # Convert radius from km to degrees (approx)
    radius_in_degrees = radius_km / 111.0
    
    u = random.random()
    v = random.random()
    w = radius_in_degrees * math.sqrt(u)
    t = 2 * math.pi * v
    
    x = w * math.cos(t)
    y = w * math.sin(t)
    
    # Adjust for longitude shrinking as latitude increases
    new_lat = x + lat
    new_lng = y / math.cos(math.radians(lat)) + lng
    
    return new_lat, new_lng

def generate_data():
    data = {}
    current_time = int(time.time() * 1000) # Milliseconds
    
    for i in range(NUM_INCIDENTS):
        lat, lng = generate_random_point(CENTER_LAT, CENTER_LNG, RADIUS_KM)
        report_id = f"seed_incident_{i}"
        
        report = {
            "id": report_id,
            "latitude": lat,
            "longitude": lng,
            "locationName": "Hebbal, Bangalore",
            "type": random.choice(INCIDENT_TYPES),
            "severity": random.randint(3, 5), # High severity
            "description": random.choice(DESCRIPTIONS),
            "timestamp": current_time
        }
        
        data[report_id] = report
        
    return data

if __name__ == "__main__":
    seed_data = generate_data()
    
    # Firebase import format is just the JSON object
    with open(OUTPUT_FILE, "w") as f:
        json.dump(seed_data, f, indent=2)
        
    print(f"Successfully generated {NUM_INCIDENTS} incidents in {OUTPUT_FILE}")
    print(f"Center: {CENTER_LAT}, {CENTER_LNG}")
    print("Instructions: Go to Firebase Console -> Realtime Database -> Import JSON")
