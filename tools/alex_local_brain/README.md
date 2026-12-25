# Alex Local AI Brain (Desktop Prototype)

This folder contains a Python desktop prototype based on the supplied Alex starter.

## What it does
- Listens in short microphone windows and looks for the wake word "Alex".
- Uses multilingual Faster-Whisper speech recognition.
- Sends conversation context to a local Ollama server running at 127.0.0.1.
- Uses the Llama 3.2 model.
- Speaks replies using the computer's text-to-speech engine.
- Saves only explicit "remember ..." notes in a local JSON file.

## Setup (computer, not Android)
1. Install Python 3.10 or newer.
2. Install Ollama from https://ollama.com and start it.
3. Run: `ollama pull llama3.2`
4. In this folder run: `python -m pip install -r requirements.txt`
5. Run: `python alex.py`
6. Say: "Alex, what time is it?"

## Important limitations
- This is a desktop prototype. It does not run inside the Android APK.
- It records in six-second windows; it is not a production wake-word detector.
- The first speech-model run may download model files and needs disk space.
- CPU/RAM requirements vary; the base Whisper model may be slow on older computers.
- Ollama must be running locally. The code intentionally uses loopback (127.0.0.1), not a public network address.
- Notes are stored locally in ~/.alex/alex_memory.json. Review or delete that file to clear them.
- The prototype does not control Android apps, read webpages, operate Cuvave hardware, or execute arbitrary shell commands.
- Do not speak passwords, PINs, OTPs, or financial credentials to the assistant.

## Android integration plan
The Android app needs a separate implementation: supported on-device speech services, an Android-compatible local inference runtime or a user-configured trusted local Ollama host, encrypted opt-in memory, and permission-scoped Android actions. Never embed a long-lived API key in the APK.
