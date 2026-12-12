# Sensor-Scope

This project was for COMP433. This Android app is for collecting and analyzing motion-sensor data First, the user picks the accelerometer or gyroscope, starts a new session, and then the app:

- Saves raw X/Y/Z readings to a session file
- Plots live data in the time domain
- Shows frequency content using an FFT
- Classifies motion as LOW, MEDIUM, or HIGH using threshold-based features
- Updates an animation to match the current motion level

## Demo



https://github.com/user-attachments/assets/313443fb-26a1-4e48-991e-77cdb167b2f4



## How to Run

### Prerequisites
- [Android Studio](https://developer.android.com/studio) (latest stable version)
- An Android device with an accelerometer and gyroscope, or an Android emulator

### Setup
1. Clone the repository:
   ```bash
   git clone https://github.com/audreyfng05/Sensor-Scope.git
   ```
2. Open Android Studio and select **File → Open**, then choose the `Sensor-Scope` folder.
3. Wait for Gradle to sync. Android Studio downloads any required dependencies automatically.

### Run on a Physical Device (Recommended)
1. Enable **Developer Options** and **USB Debugging** on your phone.
2. Connect the phone to your computer via USB.
3. Select your device from the device dropdown and click **Run ▶**.

### Run on an Emulator
1. Create a virtual device in **Device Manager**.
2. Click **Run ▶**.
3. To simulate motion, open the emulator's **Extended Controls (⋯) → Virtual Sensors** and move the device model.

### Usage
1. Choose **Accelerometer** or **Gyroscope** on the start screen.
2. Start a new session to begin recording.
3. Move the device to see live time and frequency plots, the motion classification (LOW / MEDIUM / HIGH), and the matching animation.

