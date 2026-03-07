# Fleet Vision 🚗💨

**Fleet Vision** is a real-time driver assistance and safety application designed to prevent accidents caused by drowsiness and fatigue. Using advanced AI and computer vision, it monitors driver behavior and provides proactive alerts and solutions.

## 🌟 Features

- **Drowsiness Detection**: Real-time monitoring of Eye Aspect Ratio (EAR). If eyes remain closed for more than **3 seconds**, a high-volume buzzer alert is triggered.
- **Yawn Detection**: Detects excessive yawning and suggests the driver take a break.
- **Live Analytics**: Visualizes drowsiness levels with a real-time line graph powered by MPAndroidChart.
- **Smart Suggestions**: AI-driven status updates ("Drive" vs. "Rest") based on current alertness.
- **Location-Based Assistance**: One-tap navigation to the nearest **restrooms and rest stops** using Google Maps and device GPS.
- **Emergency Integration**: Quick-dial button to contact a pre-configured emergency number from the user profile.
- **User Profile Management**: Persistent storage of user details (Name, Age, Phone, Emergency Contact) using Room Database.
- **Adaptive UI**: Supports both **Light and Dark modes** with a seamless toggle.
- **Privacy-Focused**: Real-time processing happens on-device using Google ML Kit.

## 🛠 Tech Stack

- **Language**: Java
- **UI Framework**: Android XML (View Binding)
- **Camera Engine**: [CameraX](https://developer.android.com/tracking/camerax)
- **AI/ML**: [Google ML Kit Face Detection](https://developers.google.com/ml-kit/vision/face-detection)
- **Database**: [Room Persistence Library](https://developer.android.com/training/data-storage/room)
- **Networking/Maps**: Google Play Services Location
- **Graphics**: [MPAndroidChart](https://github.com/PhilJay/MPAndroidChart)
- **Architecture**: MVVM (ViewModel, LiveData)

## 📸 Permissions Required

To function effectively, the app requires:
- `CAMERA`: For real-time face monitoring.
- `ACCESS_FINE_LOCATION`: To find nearby rest stops accurately.
- `CALL_PHONE`: To initiate emergency calls directly from the app.

## 🚀 Getting Started

1.  **Clone the repository**:
    ```sh
    git clone https://github.com/ag13032005/Fleet-Vision.git
    ```
2.  **Open in Android Studio**:
    - Select "Open an Existing Project".
    - Navigate to the `FleetVision` folder.
3.  **Sync Gradle**: Let the IDE download the necessary dependencies (ML Kit, CameraX, Room, etc.).
4.  **Run the App**:
    - Use a physical Android device for the best experience (CameraX and ML Kit perform better on hardware).
    - Ensure your face is well-lit for accurate detection.


## 🛡 Safety Warning

*Fleet Vision is intended as a supplementary safety tool and should not replace attentive driving. Always prioritize road safety and pull over if you feel tired, regardless of app alerts.*

## 📄 License

This project is licensed under the MIT License - see the LICENSE file for details.

---

### Developer Note
To customize the drowsiness sensitivity, you can modify the `DROWSY_THRESHOLD` and `DROWSY_TIME_THRESHOLD` constants in `MainActivity.java`.
