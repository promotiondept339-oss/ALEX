# Alex Stem Studio — Music Separation and Practice Mixer

## Goal

Add an offline-first, user-controlled music practice workspace inspired by stem-separation tools. The learner imports an audio file they own or have permission to process, separates it into stems, and controls each stem independently while all tracks remain sample-aligned.

## Primary Android experience

1. **Import audio** using Android's system document picker. Do not scrape streaming services or download tracks from links.
2. **Choose separation mode**:
   - 2 stems: vocals and instrumental (karaoke / vocal removal).
   - 4 stems: vocals, drums, bass, and other.
   - Optional 6 stems: vocals, drums, bass, guitar, piano, and other only if the selected model demonstrates acceptable guitar/piano quality on Android.
3. **Process locally by default** where device performance and model licensing permit. Explain the model download size, storage, processing time, battery use, and device heat before the first run. Do not upload audio without a separate, explicit cloud-processing choice.
4. **Practice mixer**:
   - one aligned track per stem;
   - play, pause, seek, loop a selected section;
   - independent volume, mute, and solo;
   - master volume and reset-to-original mix;
   - waveform/progress display and processing status.
5. **Practice workflow**:
   - mute vocals to play along;
   - mute guitar/other stem when a reliable guitar stem is available;
   - isolate drums or bass for rhythm practice;
   - save a named mix preset for the current song;
   - export stems only when the user requests it and storage is available.

## Model and runtime decision

- Prefer a vetted on-device model/runtime for privacy and avoiding per-song cloud fees.
- A Demucs-family model is a candidate: the upstream project documents four outputs (vocals, drums, bass, other) and a six-source model that adds guitar and piano. The six-source guitar/piano outputs must be treated as experimental until quality is tested on the target phone.
- Evaluate Android-compatible ONNX or mobile inference implementations with actual benchmark recordings on the user's device before selecting a model. Do not assume desktop PyTorch Demucs can be embedded directly in the Android app.
- Check both source-code and model-weight licenses before bundling or distributing any model. Model code and pretrained weights may have different licensing conditions.
- If local inference proves too slow or memory-heavy, offer an optional, clearly disclosed cloud mode only after estimating hosting cost, privacy impact, upload limits, and deletion policy. Never silently upload recordings.

## Android technical design

- StemImport: Android system document picker; accepted formats depend on the decoder available in the app. Start with WAV/MP3/M4A where tested.
- StemJob: explicit states QUEUED, RUNNING, CANCELLED, FAILED, COMPLETED; progress must be real, not simulated.
- StemSeparationEngine: replaceable interface around a verified on-device inference implementation. Do not return success until every expected output file is present and validated.
- StemSession: song metadata, model identifier/version, output file paths, duration, sample rate, channel count, and completion state.
- StemMixer: synchronized playback with per-stem gain, mute/solo, seek, loop, and master gain. All stems must share a common timeline and be sample-aligned.
- StemStorage: app-private storage by default; explicit export through Android's document picker. Provide delete controls for imported source and generated stems.
- StemModelManager: show model download size, checksum, version, license notice, available storage requirement, and delete-model control.
- Keep processing off the UI thread; support cancellation and recovery after app process death. Avoid loading an entire long track into memory at once.

## Privacy, rights, and safety

- Process only files the user owns or has permission to use. Separation does not remove copyright from the source recording or resulting stems.
- No hidden microphone recording. The stem splitter uses imported audio files, not background recording.
- No third-party URL ripping or streaming-service extraction.
- Keep local processing local. Cloud mode, if ever added, must require separate consent and disclose retention/deletion.
- Do not claim perfect separation: artifacts and bleed between stems are normal, especially for dense mixes and guitar/piano separation.

## Acceptance tests before calling it ready

1. Import and reject unsupported/corrupt files with a clear explanation.
2. Run the selected model on a known test file and verify all expected stems exist, have matching duration/sample rate, and are non-empty.
3. Confirm cancellation stops processing and cleans incomplete outputs.
4. Confirm all stems stay synchronized through repeated seek, pause/resume, and loop.
5. Confirm solo/mute/volume work independently and the original mix can be restored.
6. Measure peak RAM, storage, processing time, battery impact, and device temperature on the actual Android handset.
7. Test on the user's phone before publishing an APK; no success claim based only on a CI compile.

## Implementation status

This document is a product and engineering specification only. Stem separation, model download, inference, mixer playback, stem export, and device benchmarking are not implemented by this document. Do not display an active-looking split button or claim that stems are generated until the complete engine and playback path pass the acceptance tests.
