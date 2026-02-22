# SafeHerAI - AI-Powered Women Safety Application

SafeHerAI is an AI-powered, offline-first women safety Android application designed to act as a silent guardian during emergencies.\It combines real-time sensor monitoring, intelligent unsafe zone prediction, automatic SOS execution, medical preparedness, and secure evidence collection into one intelligent safety ecosystem.

## 🚀 Features

1️⃣ Smart Multi-Trigger SOS System

Supports manual and automatic activation through button tap, shake detection, voice command, power button, and safety timer.

2️⃣ Offline-First Emergency Execution

Core SOS features work without internet using SMS and cellular calls for reliable emergency response.

3️⃣ Real-Time Live Alert Sharing

Automatically sends GPS location, movement speed, battery level, and medical details to emergency contacts.

4️⃣ Emergency Siren & Deterrence

Activates a loud alarm during SOS to attract attention and discourage threats nearby.

5️⃣ Secure Evidence Vault

Automatically records audio and captures images during emergencies for secure legal evidence storage.

6️⃣ AI-Based Unsafe Zone Prediction

Uses machine learning (K-Means clustering) to identify high-risk areas and warn users proactively.

7️⃣ Location Accuracy Enhancement

Implements a Kalman Filter to improve GPS precision in noisy urban environments.

8️⃣ Anonymous Community Reporting

Allows users to report unsafe incidents anonymously to improve safety heatmaps and predictions.

9️⃣ Legal Guidance & Instant Escape Tools

Provides automatic law suggestions, nearby police/hospital locator, and a fake call feature for safe exit from risky situations.

🔟 Complete Safety Ecosystem

Integrates prevention, real-time response, medical preparedness, privacy protection, and cloud synchronization into one intelligent mobile platform.

# 📱 Application Screenshots

> 📂 Created a folder named `screenshots/` in  and placed the images there.

# 🏗 System Architecture (Offline-First Design)

SafeHerAI follows a resilient offline-first client-server architecture:

### 🔹 Android Client (Core Brain)

-   Real-Time Sensor Processing
-   AI Inference Engine (On-device)
-   Emergency Protocol Executor

### 🔹 Device Hardware Integration

-   Accelerometer
-   Microphone
-   Cellular Radio (SMS & Call APIs)

### 🔹 Cloud Backend (Firebase)

-   Authentication
-   Firestore Database
-   Community Intelligence Aggregation
-   Incident Clustering Data Sync

Even without internet, SOS works using cellular network only.

## 🛠 Tech Stack

- **Language**: Java
- **Intelligence**: TensorFlow Lite, ML Kit Face Detection
- **Backend**: Firebase (Auth, Firestore, Realtime Database)
- **Maps**: Google Maps SDK
- **Architecture**: Android Foreground Services for unkillable performance.

## ⚙️ Setup Instructions

### 1. Prerequisites
- Android Studio Iguana or newer.
- A Firebase project.
- A Google Cloud project with Maps SDK for Android enabled.

### 2. Firebase Setup (Studio Integration)
To connect the app to your Firebase backend:
1. Go to the [Firebase Console](https://console.firebase.google.com/).
2. Create a new project and add an Android app with package name `com.safeherai`.
3. Download the `google-services.json` file.
4. Place `google-services.json` inside the `app/` directory of this project.
5. In Android Studio, go to **Tools > Firebase** to use the Firebase Assistant for verification.
6. Enable **Email/Password Authentication**, **Cloud Firestore**, and **Realtime Database** in the console.

### 3. Assets & Models
For the AI and information features to function:
1. **Scream Detection Model**: Ensure your `.tflite` audio classification model is placed in `app/src/main/assets/`.
2. **Laws Database**: The `laws_india.json` file must be present in `app/src/main/assets/` for the Protection Laws feature to work.

### 4. API Key Configuration
For security, API keys are **not** committed to the repository. You must add them locally:
1. Create a `local.properties` file in the root directory.
2. Add your Google Maps API Key:
   ```properties
   MAPS_API_KEY=YOUR_API_KEY_HERE
   ```

### 5. Permissions (Critical)
For the SOS functionalities to work automatically in the background, the user **must** manually grant the following permissions in App Info settings after installation:
- Location (Allow all the time)
- Camera & Microphone
- SMS & Phone
- Display over other apps (For emergency UI)

## 🔒 Security Note
**Never commit your `local.properties` or `google-services.json` to version control.** These files are already ignored by Git.

## 📄 License
This project is licensed under the MIT License.
