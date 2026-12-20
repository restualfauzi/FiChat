# FiChat

> **Offline-First, Peer-to-Peer Mesh Messaging System**

FiChat is a decentralized communication application designed to enable real-time messaging, voice notes, file sharing, and emergency communication **without relying on traditional cellular towers or a continuous internet connection**.

The application uses nearby device-to-device connectivity to create a local communication network. When the intended recipient is outside direct communication range, FiChat can use **multi-hop mesh routing**, allowing participating devices to relay messages toward their destination.

FiChat is designed for situations where conventional communication infrastructure may be unavailable, unreliable, or overloaded — including remote areas, outdoor activities, network outages, and emergency situations.

---

## Key Features

### Offline Communication

Communicate with nearby FiChat users without requiring mobile data or a traditional cellular connection.

### Multi-Hop Mesh Networking

Messages can travel through multiple nearby FiChat devices.

```text
User A
   │
   ▼
Node B
   │
   ▼
Node C
   │
   ▼
User D
```

This allows the communication range to extend beyond the direct range of a single device.

### End-to-End Encryption

Messages are encrypted at the application level so that relay devices are not intended to have access to the message content.

### Peer Discovery & Radar

Discover nearby FiChat devices and visualize nearby peers through the application's local discovery interface.

### Rich Messaging

FiChat is designed to support:

* Text messages
* Voice notes
* Images
* File sharing
* Emergency SOS communication
* Mesh relay messaging

### Global Bridge

When internet connectivity is available, FiChat can use its Global Bridge functionality to extend communication beyond the local mesh network.

### Offline Map Caching

Frequently accessed map data can be cached locally to improve usability when an internet connection is unavailable.

### Battery-Conscious Design

The application is designed with battery efficiency in mind by minimizing unnecessary background activity and optimizing local device discovery and communication.

### Minimalist UI

A clean monochromatic interface focused on:

* Readability
* Fast navigation
* Low visual distraction
* Accessibility
* Efficient interaction

---

# Architecture

FiChat follows a modular Android architecture designed to separate UI, business logic, networking, and local data management.

```text
┌─────────────────────────────┐
│          UI Layer           │
│     Jetpack Compose        │
└──────────────┬──────────────┘
               │
┌──────────────▼──────────────┐
│       ViewModel Layer       │
│       State & Events        │
└──────────────┬──────────────┘
               │
┌──────────────▼──────────────┐
│       Domain Layer          │
│   Business Logic / UseCase  │
└──────────────┬──────────────┘
               │
┌──────────────▼──────────────┐
│         Data Layer          │
│ Database / Network / Mesh   │
└──────────────┬──────────────┘
               │
       ┌───────┴────────┐
       ▼                ▼
   Bluetooth          Wi-Fi P2P
       │                │
       └───────┬────────┘
               ▼
        Nearby Devices
```

---

# Technology Stack

FiChat is built natively for Android using modern Android development technologies.

| Component         | Technology                                                       |
| ----------------- | ---------------------------------------------------------------- |
| Language          | [Kotlin](https://kotlinlang.org/)                                |
| UI                | [Jetpack Compose](https://developer.android.com/jetpack/compose) |
| Architecture      | MVVM + Clean Architecture                                        |
| Async Programming | Kotlin Coroutines & Flow                                         |
| Local Database    | Room                                                             |
| Local Preferences | EncryptedSharedPreferences                                       |
| Connectivity      | Bluetooth / BLE                                                  |
| P2P Networking    | Wi-Fi Direct / Nearby device connectivity                        |
| Backend Services  | Firebase / Global Bridge infrastructure                          |
| Build System      | Gradle                                                           |
| Platform          | Android                                                          |

---

# Getting Started

## Prerequisites

Before building FiChat, make sure you have:

* **Android Studio:** Ladybug (2024.2.1) or newer
* **JDK:** Java 17 or newer
* **Minimum Android SDK:** API 24 (Android 7.0)
* **Target Android SDK:** API 34 / 35
* At least **2 physical Android devices** for mesh and peer-to-peer testing

> **Important:** Physical Android devices are strongly recommended for Bluetooth, Wi-Fi Direct, and mesh-network testing. Android emulators cannot fully reproduce real-world peer-to-peer hardware behavior.

---

# Installation

## 1. Clone the Repository

```bash
git clone https://github.com/restualfauzi/FiChat.git
cd FiChat
```

## 2. Open the Project

Open the cloned project using **Android Studio**.

Wait for Gradle synchronization to complete.

## 3. Configure Firebase

If your local build requires Firebase services, configure the appropriate Firebase project and place the required configuration file in the correct Android application module.

Do not publish private credentials, service-account keys, signing keys, or other sensitive secrets.

## 4. Sync Gradle

In Android Studio:

**File → Sync Project with Gradle Files**

Wait until synchronization finishes successfully.

## 5. Connect an Android Device

Enable:

* Developer Options
* USB Debugging

Then connect your Android device to Android Studio.

## 6. Run FiChat

Click:

**Run ▶**

Select your Android device and wait for the application to install.

---

# Testing Mesh Communication

For meaningful mesh testing, use at least two physical Android devices.

Example:

```text
Device A
   │
   │ Bluetooth / P2P
   ▼
Device B
   │
   │ Bluetooth / P2P
   ▼
Device C
```

You can test:

1. Device discovery
2. Direct messaging
3. Message relay
4. Multi-hop communication
5. Connection recovery
6. Offline messaging
7. File transfer
8. Voice notes
9. SOS communication

Testing should be performed in different physical environments because Bluetooth and Wi-Fi communication range can vary significantly depending on hardware, obstacles, interference, and Android device behavior.

---

# Project Structure

The project follows a standard Android project structure.

```text
FiChat/
│
├── app/
│   └── src/
│       └── main/
│           ├── java/
│           │   └── ...
│           │
│           ├── res/
│           │   ├── drawable/
│           │   ├── mipmap/
│           │   ├── values/
│           │   └── ...
│           │
│           └── AndroidManifest.xml
│
├── gradle/
│   └── wrapper/
│
├── .gitignore
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradlew
├── gradlew.bat
├── README.md
└── LICENSE
```

---

# Privacy & Security

Privacy and security are important design principles of FiChat.

FiChat aims to minimize unnecessary dependence on centralized communication infrastructure.

The application is designed around:

* Peer-to-peer communication
* Local device discovery
* Encrypted message payloads
* Minimal relay information
* Local data storage
* No unnecessary message exposure to relay devices

### Important Security Notice

FiChat is an actively developed project.

Security-sensitive functionality should be independently reviewed and tested before FiChat is used for critical or life-safety communication.

Do not assume that any communication system is completely secure without an appropriate security audit.

---

# Communication Model

FiChat supports two primary communication environments.

## Offline Mesh

```text
Phone A
   │
   ▼
Phone B
   │
   ▼
Phone C
   │
   ▼
Phone D
```

Communication can remain within the local peer-to-peer network.

## Global Bridge

When internet connectivity is available:

```text
FiChat User
     │
     ▼
Local Network
     │
     ▼
Global Bridge
     │
     ▼
Internet
     │
     ▼
Remote FiChat User
```

This allows FiChat to combine local mesh communication with internet-based communication when connectivity is available.

---

# Roadmap

FiChat is continuously evolving.

### Current Development

* [x] Android application
* [x] Peer discovery
* [x] Offline-first messaging
* [x] Bluetooth-based communication
* [x] Mesh networking foundation
* [x] Global Bridge
* [x] Offline map caching
* [ ] Advanced mesh routing optimization
* [ ] Improved battery optimization
* [ ] Advanced network diagnostics
* [ ] Improved file transfer reliability
* [ ] Expanded multi-device testing
* [ ] Security audit
* [ ] Performance optimization

> Roadmap items may change as development progresses.

---

# Development

For development and testing, we recommend using:

* Android Studio
* Kotlin
* Java 17+
* Physical Android devices
* USB debugging
* Stable Wi-Fi/Bluetooth test environments

When developing networking functionality, test both:

**Connected conditions**

and

**Disconnected conditions**

because FiChat is designed around offline-first communication.

---

# Troubleshooting

## Gradle Sync Failed

Try:

```text
File
→ Sync Project with Gradle Files
```

If the problem persists, check that your Android Studio, JDK, Gradle, and Android SDK versions are compatible with the project.

## Bluetooth Not Working

Check that:

* Bluetooth is enabled.
* Required Android permissions are granted.
* Nearby-device permissions are enabled on supported Android versions.
* The application is allowed to run required background services.
* You are testing on physical devices.

## Devices Cannot Discover Each Other

Make sure:

1. Both devices have FiChat installed.
2. Bluetooth is enabled.
3. Required permissions have been granted.
4. Both applications are running.
5. Devices are within communication range.
6. Battery optimization is not preventing required background activity.

---

# Contributing

Contributions, bug reports, ideas, and improvements are welcome.

Before submitting a contribution:

1. Fork the repository.
2. Create a new branch.
3. Make your changes.
4. Test the application.
5. Commit your changes.
6. Open a Pull Request.

Example:

```bash
git checkout -b feature/improve-mesh-routing
```

Use clear commit messages such as:

```text
feat: add mesh routing
fix: resolve bluetooth discovery issue
ui: improve chat screen
refactor: simplify message routing
docs: update installation guide
```

---

# Releases

Official application builds should be distributed through **GitHub Releases** rather than committed directly into the source-code directories.

Example:

```text
FiChat v1.3.8
├── FiChat-v1.3.8.apk
└── Release Notes
```

This keeps the source repository clean while allowing users and testers to download specific application versions.

---

# 📄 License

This project is currently maintained by the FiChat development team.

See the `LICENSE` file in this repository for the applicable license and usage terms.

---

# 💬 Project Status

**FiChat is actively under development.**

Features, architecture, APIs, and networking behavior may change between releases.

For production or emergency-critical usage, always verify the reliability and security of the specific FiChat version being used.

---

<p align="center">

**FiChat**

*Communication beyond cellular networks.*

📡 • 🔒 • 🌐 • 🛰️

</p>
