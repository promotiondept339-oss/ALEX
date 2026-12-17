# Raihan's Alex Guitar Learning Path

**Profile:** Intermediate player · Electric guitar · Equal priority: technique and tone.

This is the first owner-specific learning-path specification for Alex. It is a learning plan, not a claim that live audio analysis, tuner DSP, preset editing, or guitar-hardware connectivity is already implemented.

## Learning outcomes

By progressing through the path, the learner should be able to:
- play clean, even alternate-picked phrases and controlled legato lines;
- connect scale shapes to major/minor triads and arpeggios across the fretboard;
- keep time through subdivisions, accents, and string changes;
- shape usable clean, crunch, rhythm, and lead tones;
- understand gain staging, EQ, modulation, delay, and reverb;
- compare a recorded practice take against a clear musical goal and identify one improvement at a time.

## Course structure

### Stage 1 — Baseline and setup
- Confirm standard tuning (E A D G B E), string condition, action/intonation concerns, and comfortable strap/hand position.
- Record a short, user-initiated baseline sample: a scale fragment, a chord progression, and a short lead phrase.
- Establish a comfortable practice tempo for each exercise; do not assume one fixed speed fits every technique.
- Create a clean reference preset and save a backup before experimenting.

### Stage 2 — Technique control
- Alternate picking: one-string consistency, string crossing, accents, and short bursts.
- Legato: hammer-ons, pull-offs, connected three-notes-per-string phrases, and even volume.
- Bends and vibrato: pitch accuracy, controlled width, and consistent timing.
- Palm muting and articulation: distinguish muted rhythm notes from open notes.
- Slides and position shifts: keep transitions intentional and in time.

### Stage 3 — Fretboard, scales, and arpeggios
- Map root notes and octave shapes.
- Connect major and natural-minor scale positions to chord tones.
- Practise major, minor, and dominant-seventh arpeggio shapes.
- Use triads on the top and middle string sets for compact chord-tone targeting.
- Improvise short phrases that resolve to a chord tone.

### Stage 4 — Rhythm and musical phrasing
- Practise quarter, eighth, and sixteenth-note subdivisions at comfortable tempos.
- Use a metronome or backing track when available.
- Work on rests, syncopation, accents, phrase length, and call-and-response.
- Increase tempo only after the phrase is relaxed and consistently accurate.

### Stage 5 — Tone Lab
Build and compare four reference sounds:
1. Clean: clear attack and balanced EQ.
2. Crunch: moderate gain with chord definition.
3. Rhythm: controlled low end and enough midrange to remain clear.
4. Lead: sustain and ambience without masking note definition.

Teach the signal chain in order: input/output level, gain or drive, amp/cabinet model where supported, EQ, modulation, delay, and reverb. Change one parameter at a time and save named versions.

### Stage 6 — Hardware workshop
- Maintain separate device profiles for Cuvave Cube Baby and Digitech GNX 3000.
- First identify the exact model/revision, supported connection type, protocol, and Android compatibility.
- Treat USB, MIDI, Bluetooth, and vendor-specific wireless features as unverified until tested against the actual device.
- Read and back up a preset before any write. Require explicit owner confirmation before changing or transferring a preset.
- Never claim a device is connected or a preset was changed without a successful read-back verification.

## Weekly practice rhythm

Use a flexible 25–35 minute session, adjusting for energy and comfort:
- 5 minutes: tuning and relaxed warm-up.
- 8 minutes: one technique focus.
- 7 minutes: fretboard or arpeggio application.
- 5–10 minutes: tone experiment or musical phrase.
- 2 minutes: note what improved and choose the next small target.

A useful weekly rotation:
- Day A: alternate picking + clean tone.
- Day B: legato + lead tone.
- Day C: arpeggios + chord-tone phrasing.
- Day D: bends, vibrato, and articulation.
- Day E: rhythm and playing along with a backing track.
- Remaining days: rest, optional light review, or a fun song session.

## Alex lesson interaction

Each lesson should follow this loop:
1. Alex explains the musical goal in simple language.
2. Alex demonstrates with an original short tab or exercise.
3. Alex gives a slow practice version and a progression target.
4. The learner practises and optionally submits a short recording.
5. Alex gives evidence-based feedback, separating what is audible from what cannot be determined.
6. Alex changes only one or two exercise variables for the next attempt.
7. Alex records lesson completion and the next practice target.

## Starter exercises

Original legato exercise:
```
e|--5h7p5----5h8p5----|
B|--------8--------8--|
G|--------------------|
D|--------------------|
A|--------------------|
E|--------------------|
```
`h` means hammer-on; `p` means pull-off. Keep the notes even and relaxed.

Original arpeggio exercise:
```
e|---------5---------|
B|-------5---5-------|
G|-----5-------5-----|
D|---7-----------7---|
A|-------------------|
E|-------------------|
```
Play slowly, listen for each note, and keep the rhythm even.

## Feedback and privacy boundaries

- Audio analysis starts only when the learner deliberately starts or uploads a recording.
- No hidden or continuous microphone recording.
- Feedback may cover audible timing, note clarity, pitch accuracy, and phrase consistency when the recording supports it; do not invent observations.
- A phone microphone tuner and real-time listening require dedicated audio-processing implementation and device testing.
- Copyrighted songs: do not reproduce full protected tabs or sheet music. Alex can teach the underlying technique, create original exercises, work with public-domain material, or discuss a short user-provided passage within allowed limits.

## Implementation status

The development branch now includes:
- the personalized course specification in this document;
- a Kotlin lesson-plan model for starter practice steps;
- an offline Android Guitar Coach screen with six selectable lesson areas and locally saved completion progress;
- a button on the Alex home screen to open Guitar Coach.

Still not implemented or verified:
- live audio analysis and corrective feedback;
- microphone-based tuner DSP;
- metronome playback;
- preset editing or transfer;
- Cube Baby / Digitech GNX 3000 communication;
- cloud lesson-progress sync.

The new Android changes have not yet passed a verified GitHub Actions build, so do not install or treat this development branch as a tested release until the build succeeds and the APK is tested on the phone.
