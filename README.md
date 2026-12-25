# RootMyGalaxy++

<img width="108" height="108" alt="icon" src="https://github.com/user-attachments/assets/2ba0e360-0876-489c-b256-f75df7589785" />

RootMyGalaxy++ is a one-click installer for supported Samsung Galaxy devices.  
It is an independent fork of [Root My Galaxy](https://github.com/BuSung-dev/Root-My-Galaxy).

The app keeps the original payload system and adds support for KernelSU-Next, ReSukiSU,  
SUSFS payloads, three different root-on-boot methods, Shizuku integration, and repair tools.

Package name: `dev.rushiranpise.rmgplusplus`

[Latest release](https://github.com/3uer/RootMyGalaxyPlusPlus/releases)

Payloads are maintained in [Root-My-Galaxy-Payloads](https://github.com/rushiranpise/Root-My-Galaxy-Payloads).

## Screenshots

<!-- Replace with real screenshots when available -->

![Home screen](docs/screenshots/home.png)
![Payload selection](docs/screenshots/payload-picker.png)
![Settings](docs/screenshots/settings.png)
![Logs](docs/screenshots/logs.png)

## Build

Requirements:

- JDK 21
- Android SDK 37
- NDK 28+
- CMake 3.22.1

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
./gradlew :app:assembleDebug
```

The debug APK will be at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Settings

The settings are organized into sections:

- **Appearance** — theme and language
- **Payload Management** — sources, cache, local payloads
- **Run Management** — limits and protection options
- **Shizuku** — start and auto-start settings
- **Root Management** — KernelSU version, manager, auto-root
- **Recovery** — reload modules, soft reboot, full unroot

## Payload Sources

The app can use multiple payload catalogs at the same time.  
Sources can be pinned to a specific commit so they do not change unexpectedly.

## Root on Boot

Three methods are available. Only one can be enabled at a time:

1. Auto Root via Payload
2. Auto Root via Helper
3. Auto Root via DirtyFrag

## Disclaimer

This tool is intended for devices you own.  
Rooting can void warranty and may brick the device. Use at your own risk.
