"""Alex local desktop prototype: wake-word style voice, Ollama chat, and opt-in local notes.

This is a COMPUTER prototype, not Android APK code. It listens in short microphone
windows; it is not a guaranteed always-on wake-word engine.
"""
import datetime
import json
import pathlib
import re
import sys
import webbrowser

import numpy as np
import pyttsx3
import requests
import sounddevice as sd
from faster_whisper import WhisperModel

MODEL = "llama3.2"
OLLAMA_URL = "http://127.0.0.1:11434/api/chat"
MEMORY = pathlib.Path.home() / ".alex" / "alex_memory.json"
SAMPLE_RATE = 16000
LISTEN_SECONDS = 6
SYSTEM_PROMPT = (
    "You are Alex, a calm, helpful personal assistant. "
    "Answer clearly and briefly. Be honest about limitations. "
    "Never claim to have performed an action unless it actually happened. "
    "Do not request or store passwords, PINs, OTPs, or payment credentials."
)
SITES = {
    "youtube": "https://www.youtube.com/",
    "google": "https://www.google.com/",
    "gmail": "https://mail.google.com/",
}


def load_notes():
    try:
        data = json.loads(MEMORY.read_text(encoding="utf-8"))
        return data if isinstance(data, list) else []
    except (OSError, json.JSONDecodeError):
        return []


def save_note(note):
    MEMORY.parent.mkdir(parents=True, exist_ok=True)
    notes = load_notes()
    notes.append({"note": note, "saved_at": datetime.datetime.now().isoformat(timespec="seconds")})
    MEMORY.write_text(json.dumps(notes, ensure_ascii=False, indent=2), encoding="utf-8")


def speak(engine, text):
    print(f"Alex: {text}")
    engine.say(text)
    engine.runAndWait()


def listen(ears):
    print("Listening for 'Alex'...")
    audio = sd.rec(
        int(LISTEN_SECONDS * SAMPLE_RATE),
        samplerate=SAMPLE_RATE,
        channels=1,
        dtype="float32",
    )
    sd.wait()
    segments, _ = ears.transcribe(audio.reshape(-1), language=None, vad_filter=True)
    return " ".join(segment.text for segment in segments).strip()


def ask_local_ai(history):
    notes = [item.get("note", "") for item in load_notes() if isinstance(item, dict)]
    system = SYSTEM_PROMPT + "\nUser-approved notes: " + "; ".join(notes[-30:])
    response = requests.post(
        OLLAMA_URL,
        json={
            "model": MODEL,
            "stream": False,
            "messages": [{"role": "system", "content": system}] + history[-10:],
        },
        timeout=180,
    )
    response.raise_for_status()
    return response.json()["message"]["content"].strip()


def run_command(text):
    low = text.lower().strip()
    if "what time" in low or "current time" in low:
        return datetime.datetime.now().strftime("It is %I:%M %p.")
    if low.startswith("remember "):
        note = text[len("remember "):].strip(" .,")
        if note:
            save_note(note)
            return "Saved that note on this computer."
        return "Tell me what you want me to remember."
    match = re.fullmatch(r"open (youtube|google|gmail)", low)
    if match:
        site = match.group(1)
        webbrowser.open(SITES[site])
        return f"Opening {site}."
    return None


def main():
    print("Loading multilingual speech recognition model...")
    ears = WhisperModel("base", device="cpu", compute_type="int8")
    voice = pyttsx3.init()
    history = []
    speak(voice, "Alex is ready. Say Alex followed by your request.")
    while True:
        heard = listen(ears)
        match = re.search(r"\balex\b", heard, flags=re.IGNORECASE)
        if not match:
            continue
        request_text = heard[match.end():].strip(" ,.!?")
        if not request_text:
            speak(voice, "Yes? What would you like me to do?")
            request_text = listen(ears)
        if not request_text:
            continue
        print("You:", request_text)
        answer = run_command(request_text)
        if answer is None:
            history.append({"role": "user", "content": request_text})
            try:
                answer = ask_local_ai(history)
                history.append({"role": "assistant", "content": answer})
            except requests.RequestException as exc:
                history.pop()
                answer = (
                    "I cannot reach the local Ollama service. "
                    "Check that Ollama is running and the llama3.2 model is installed."
                )
                print("Local AI connection detail:", exc)
        speak(voice, answer)


if __name__ == "__main__":
    try:
        main()
    except KeyboardInterrupt:
        print("\nAlex stopped.")
        sys.exit(0)
