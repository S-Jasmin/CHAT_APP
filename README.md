# Chat App

A real-time Android chat application built with Firebase, featuring a modern UI with multiple themes, push notifications, and full messaging capabilities.

## Features

- **Authentication** — Email/password sign up and login via Firebase Auth
- **Real-time Messaging** — One-to-one chat powered by Firebase Realtime Database
- **Message Status** — Sent → Delivered → Read indicators
- **Message Actions** — Edit, unsend (delete for everyone), and reply/quote messages
- **Typing Indicator** — Shows when the other user is typing
- **Online Presence** — Online status and last seen timestamps
- **Push Notifications** — FCM notifications for incoming messages
- **Profile Management** — Update display name, profile photo, and password
- **User Search** — Filter contacts by name or email
- **Multiple Themes** — Navy (Dark), Teal, Green, Brown — persisted across sessions
- **Splash Screen** — Animated logo with typing effect

## Tech Stack

- **Language:** Java
- **Min SDK:** 31 (Android 12)
- **Target SDK:** 36
- **Firebase BOM:** 33.16.0
  - Firebase Authentication
  - Firebase Realtime Database
  - Firebase Cloud Messaging (FCM)
  - Firebase Storage
- **Glide** 4.15.1 — image loading
- **OkHttp** 4.12.0 — HTTP for FCM notifications
- **Material Design 3** components
- **View Binding**

## Project Structure

```
app/src/main/java/com/example/chat_app/
├── SplashActivity.java          # Launch screen with animations
├── AuthenticationActivity.java  # Login screen
├── SignUpActivity.java          # Registration screen
├── MainActivity.java            # Contacts / user list
├── ChatActivity.java            # One-to-one chat screen
├── ProfileActivity.java         # Edit profile, change password
├── MessageAdapter.java          # RecyclerView adapter for messages
├── UserAdapter.java             # RecyclerView adapter for contacts
├── MessageModel.java            # Message data model
├── UserModel.java               # User data model
├── ThemeHelper.java             # Theme persistence and application
├── FcmNotificationService.java  # FCM message handling
└── FcmSender.java               # FCM HTTP sender
```

## Setup

### 1. Clone the repository

```bash
git clone https://github.com/your-username/chat-app.git
cd chat-app
```

### 2. Connect Firebase

1. Go to [Firebase Console](https://console.firebase.google.com/) and create a project
2. Add an Android app with package name `com.example.chat_app`
3. Download `google-services.json` and place it in the `app/` directory
4. Enable **Email/Password** authentication in Firebase Auth
5. Create a **Realtime Database** and set the following rules:

```json
{
  "rules": {
    ".read": "auth != null",
    ".write": "auth != null"
  }
}
```

6. Enable **Firebase Storage** for profile photo uploads

### 3. FCM Notifications (optional)

Open `FcmSender.java` and replace the placeholder with your FCM server key:

```java
private static final String FCM_SERVER_KEY = "YOUR_SERVER_KEY_HERE";
```

> Note: The legacy FCM HTTP API is deprecated. For production, migrate to the [FCM HTTP v1 API](https://firebase.google.com/docs/cloud-messaging/migrate-v1) using Firebase Admin SDK or Cloud Functions.

### 4. Build and run

Open the project in Android Studio, sync Gradle, and run on a device or emulator (API 31+).

## Themes

The app ships with four themes selectable from the main menu:

| Theme | Style |
|-------|-------|
| Navy (Dark) | Deep navy blue gradient — default |
| Teal | Teal to pink gradient |
| Green | Forest green gradient |
| Brown | Warm brown / caramel tones |

## Screenshots
<img width="1080" height="2280" alt="Theme_4" src="https://github.com/user-attachments/assets/ec0eec69-e0ea-466b-b9b8-375fdc51c69b" />
<img width="1080" height="2280" alt="Theme_2" src="https://github.com/user-attachments/assets/f14d3da8-377a-4dab-a14f-73657ebdf7cc" />
<img width="1080" height="2280" alt="Theme_3" src="https://github.com/user-attachments/assets/3d58c21d-8902-433d-aeb7-d4f7c3630676" />
<img width="1080" height="2280" alt="Theme_1" src="https://github.com/user-attachments/assets/f0227006-fbe2-47cc-a60c-439e41094812" />
<img width="1080" height="2280" alt="SignIn" src="https://github.com/user-attachments/assets/791f18a3-113a-40be-abd8-f28e1070b550" />
<img width="1080" height="2280" alt="Login" src="https://github.com/user-attachments/assets/ab2a8ad3-b424-43ef-b0d7-343667765558" />



## License

This project is open source. Feel free to use and modify it.
