# Alex Assistant

A standalone Android assistant project for the iQOO Neo 10 / OriginOS 6.

## Current milestone
This first milestone is a safe, installable Android starter app:
- Bangla/English assistant screen
- Tap-to-speak using Android speech recognition
- Text-to-speech replies
- Basic on-device command examples
- No silent SMS, WhatsApp, Messenger, call, or other external actions

## Build an APK
GitHub Actions builds a debug APK on pushes to `main` and manual runs.
Open **Actions → Build Android APK → latest run → Artifacts** and download `alex-debug-apk`.

## Security
Do not put AI provider API keys in the Android app. A later online-AI milestone must use a protected backend proxy. Android notification access and any future message/call actions must be opt-in and clearly permissioned.

## Requirements
- Android Studio / JDK 17 for local builds
- Android Gradle Plugin 8.7.3
- Gradle 8.9
- Android compile SDK 35
