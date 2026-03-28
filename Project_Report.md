# Project Report: Attendance Pro (Face Recognition System)

## 1. Introduction
**Attendance Pro** is a modern, AI-powered mobile application designed to automate the process of marking attendance using face recognition. It eliminates the need for manual registers or QR codes by using high-precision neural networks to verify identities in real-time.

## 2. Technology Stack (What we used)
The application is built using the latest industry-standard tools for Android development:
*   **Language**: Kotlin (Modern, expressive, and safe).
*   **UI Framework**: Jetpack Compose (Modern toolkit for building native UI).
*   **Architecture**: MVVM (Model-View-ViewModel) for clean code and stability.
*   **Computer Vision**: Google ML Kit Face Detection (To locate faces and analyze landmarks).
*   **Deep Learning Engine**: TensorFlow Lite (Using the **MobileFaceNet** model for face embedding extraction).
*   **Camera Integration**: CameraX (Robust camera handling across various devices).
*   **Local Database**: Room Database (To store student profiles and attendance logs securely).
*   **Data Export**: Apache POI (To generate professional Excel reports).
*   **Dependency Injection/Management**: Version Catalog (TOML) for modern dependency handling.

## 3. Implementation Details (How we made it)
The development process focused on three core pillars: **Accuracy, Security, and Speed**.
1.  **Face Analysis Pipeline**: We built a custom analyzer that captures frames from the camera, uses ML Kit to detect a face, and then passes that face through a MobileFaceNet model to create a unique mathematical "fingerprint" (embedding).
2.  **Orientation Logic**: Deep analysis was performed to ensure that images are processed and saved vertically (portrait), regardless of the device's hardware sensor orientation.
3.  **Data Synchronization**: We implemented a reactive data flow where the UI automatically updates whenever a student is registered or attendance is marked.

## 4. Key Functions & Features
*   **Real-time Scanner**: An automated scanner that recognizes faces instantly and marks attendance without user intervention.
*   **Seamless Enrollment**: A professional enrollment form that captures a student's Name, ID, and Branch.
*   **Liveness Detection (Anti-Spoofing)**: Prevents users from marking attendance using a photo. It requires the person to blink or move slightly to verify they are a "live" human.
*   **Duplicate Prevention**: 
    *   **Face Check**: Scans the database to ensure the face isn't already registered under a different name.
    *   **ID Check**: Ensures each Student ID is unique.
*   **Daily Reset Logic**: Automatically allows the same student to mark their attendance again the next day (after 12:00 AM).
*   **Student Management**: A dedicated list to view all registered students with an option to remove them.
*   **Excel Export**: Generates detailed attendance reports and saves them directly to the device’s **Downloads** folder.
*   **Modern UI/UX**: Includes Glassmorphism effects, pulsing scanning animations, and smooth screen transitions.

## 5. Advantages
*   **High Efficiency**: Reduces the time taken for attendance from minutes to seconds.
*   **Security**: Liveness detection and duplicate checks prevent fraud.
*   **Offline Capability**: The app works entirely locally; no internet is required for recognition or database management.
*   **Professional Reporting**: Easy-to-read Excel files ready for administrative use.
*   **User Friendly**: Fully automated scanner reset makes it easy for students to scan one after another.

## 6. Development Team
**Developed by Harish patel.**
This project represents a commitment to bringing AI technology into everyday educational and professional environments.
