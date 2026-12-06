<p align="center">
  <img src="app/shared/src/commonMain/composeResources/drawable/app_icon.png" width="110" alt="SingWithMe Logo" />
</p>

<h1 align="center">SingWithMe</h1>

<p align="center">
  <strong>A complete, zero-barrier Live Performance Microphone &amp; Full-Control Digital Audio Workstation (DAW) built with Kotlin Multiplatform &amp; Compose Multiplatform — 100% Free, All in One Place.</strong>
</p>

<p align="center">
  <a href="https://kotlinlang.org/"><img src="https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin" /></a>
  <a href="https://www.jetbrains.com/compose-multiplatform/"><img src="https://img.shields.io/badge/Compose%20Multiplatform-1.12.2-4285F4?logo=jetpackcompose&logoColor=white" alt="Compose Multiplatform" /></a>
  <a href="#cross-platform-targets--kotlin-multiplatform-architecture"><img src="https://img.shields.io/badge/Targets-Android%20%7C%20iOS%20%7C%20Desktop%20%7C%20Web%20%7C%20Ktor%20Server-00E5FF" alt="Targets" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-Apache%202.0-39FF14" alt="License" /></a>
</p>

---

## Table of Contents

1. [App Screenshots](#app-screenshots)
2. [Demo Video](#demo-video)
3. [Why SingWithMe Exists — Our Unique Value Proposition](#why-singwithme-exists--our-unique-value-proposition)
4. [What Makes SingWithMe Different from Existing Apps](#what-makes-singwithme-different-from-existing-apps)
5. [Real-Time Digital Audio Workstation (DAW) & DSP Pipeline](#real-time-digital-audio-workstation-daw--dsp-pipeline)
6. [All-in-One Studio Workspaces](#all-in-one-studio-workspaces)
7. [Cross-Platform Targets & Kotlin Multiplatform Architecture](#cross-platform-targets--kotlin-multiplatform-architecture)
8. [Repository Layout](#repository-layout)
9. [Prerequisites & Installation Instructions](#prerequisites--installation-instructions)
10. [How to Launch on Every Target](#how-to-launch-on-every-target)
11. [How to Try Key Features (Judge Walkthrough)](#how-to-try-key-features-judge-walkthrough)
12. [Running Automated Tests](#running-automated-tests)
13. [KotlinConf 2027 KMP Contest Checklist](#kotlinconf-2027-kmp-contest-checklist)
14. [License](#license)

---

## App Screenshots

| 1. Splash Screen | 2. Studio Page | 3. Tracks Page |
| :---: | :---: | :---: |
| <a href="docs/screenshots/01_splash_screen.jpg"><img src="docs/screenshots/01_splash_screen.jpg" width="240" alt="SingWithMe Splash Screen" /></a> | <a href="docs/screenshots/02_studio_page.jpg"><img src="docs/screenshots/02_studio_page.jpg" width="240" alt="SingWithMe Studio Page" /></a> | <a href="docs/screenshots/03_tracks_page.jpg"><img src="docs/screenshots/03_tracks_page.jpg" width="240" alt="SingWithMe Tracks Page" /></a> |
| *Pro Studio Launch & Readiness Status* | *Live Mic DSP Console, Routing, AutoTune & 12-Band EQ* | *7-Channel StemDeck Mixer, Lyrics & Key/Tempo Tools* |

| 4. Trainer Page | 5. Records Page | 6. Settings Page |
| :---: | :---: | :---: |
| <a href="docs/screenshots/04_trainer_page.jpg"><img src="docs/screenshots/04_trainer_page.jpg" width="240" alt="SingWithMe Trainer Page" /></a> | <a href="docs/screenshots/05_records_page.jpg"><img src="docs/screenshots/05_records_page.jpg" width="240" alt="SingWithMe Records Page" /></a> | <a href="docs/screenshots/06_settings_page.jpg"><img src="docs/screenshots/06_settings_page.jpg" width="240" alt="SingWithMe Settings Page" /></a> |
| *Real-Time YIN Pitch Monitor, Range Analyzer & Sargam Drills* | *Dry/Wet Multi-Track Recorder & Post-Production DSP* | *Theme Toggle, WAV Storage, Hardware AEC & Audio Engine* |

---

## Demo Video

Watch the full screen-recorded walkthrough of **SingWithMe** demonstrating the Splash Screen, Studio DSP Console, Tracks & 7-Channel StemDeck, Vocal Trainer & Sargam Riyaaz, Multi-Track Records, and Settings:

<p align="center">
  <video src="docs/media/Screen_Recording_20261206_162733_SingWithMe.mp4" controls width="320" poster="docs/screenshots/01_splash_screen.jpg">
    <a href="docs/media/Screen_Recording_20261206_162733_SingWithMe.mp4">Watch Demo Video (Screen_Recording_20261206_162733_SingWithMe.mp4)</a>
  </video>
</p>

* **Watch / Review Demo Recording:** [`docs/media/Screen_Recording_20261206_162733_SingWithMe.mp4`](docs/media/Screen_Recording_20261206_162733_SingWithMe.mp4)

---

## Why SingWithMe Exists — Our Unique Value Proposition

In today's market, there is a glaring hardware and software divide for anyone who wants to sing, perform, practice vocals, or stream with studio-quality sound:

* If you want a **live microphone** that routes your voice to a speaker, PA system, or headphones in real time, you usually need to buy a **dedicated hardware microphone ($100–$300)**, an **audio interface ($120–$250)**, XLR cables, and a mixer.
* If you want **real-time vocal processing** (AutoTune, multi-band EQ, compression, harmonies, reverb, delay, noise gating), you have to purchase a **desktop DAW** plus expensive third-party VST plugins — locking out students, hobbyists, street performers, and mobile-first creators.
* If you also want **backing track stem separation**, **key/tempo transposition**, **synchronized karaoke lyrics**, **interactive vocal pitch training**, and **multi-track dry/wet recording**, you are forced to juggle **4 to 6 separate paid subscriptions and apps**.

**SingWithMe eliminates every single barrier.**

Our core USP is simple yet transformative: **SingWithMe turns the smartphone, laptop, or browser you already own into a physical-grade live performance microphone AND a full-control Digital Audio Workstation (DAW) — a product category that does not currently exist in a unified, accessible, zero-cost form on the market.**

### Built to Help Everyone — 100% Free in One Place

* **Aspiring Singers & Home Performers:** Plug in wired earphones, a USB-C DAC, an AUX cable to a party speaker, or pair Bluetooth headphones and immediately perform live with studio vocal polish — no hardware mixer required.
* **Indian Classical & Western Vocal Students:** Practice **Sargam Riyaaz** and pitch accuracy with real-time YIN pitch tracking, a vocal range analyzer, and mathematically accurate reference tones without paying for private pitch-training apps.
* **Karaoke & Jam Session Enthusiasts:** Import any song (local audio files or YouTube/Spotify links), split it into **7 independent stems**, mute only the lead vocals, transpose the key or tempo without chipmunk artifacts, and sing along with synced lyrics.
* **Podcasters, Content Creators & Vocalists:** Record simultaneous **Dry (raw mic)** and **Wet (processed DSP)** takes, remix FX after recording, and export uncompressed **16-bit 48 kHz WAV** files — with **zero subscriptions, zero watermarks, and zero paywalls**.

---

## What Makes SingWithMe Different from Existing Apps

| Capability | Typical Karaoke / Mic Apps | Traditional Desktop DAWs | **SingWithMe (KMP)** |
| :--- | :--- | :--- | :--- |
| **Live Mic -> Speaker / Headphone Routing** | Often absent or high latency without safety gating | Requires audio interface & manual routing | **Built-in with Anti-Feedback Hard-Lock & Auto-Kill** |
| **DSP Processor Depth** | 1–3 basic presets ("Hall", "Echo") | Pro controls, steep learning curve & paid plugins | **9-stage zero-allocation DSP chain with granular pro controls** |
| **Equalizer Control** | Basic Bass/Treble or 3 presets | Parametric/Graphic EQ (paid/desktop only) | **Full 12-Band Graphic Biquad EQ (32 Hz – 16 kHz, ±12 dB)** + 3-band sync |
| **AutoTune & Pitch Correction** | Paywalled or fixed strength | Expensive third-party plugins | **Real-time YIN AutoTune: 12 keys × 5 scales, Amount & Retune Speed** |
| **Stem Isolation** | Usually 2-stem cloud paywall | Not included natively | **On-device 7-Channel StemDeck (STFT + HPSS + Mid-Side)** |
| **Pitch & Riyaaz Trainer** | Separate paid apps | Not included | **Live YIN Pitch Canvas + Range Analyzer + 6 Sargam Exercises** |
| **Multi-Track Dry/Wet Recording** | Compressed single mixdown | Desktop-only setup | **Simultaneous Dry + Wet PCM capture + Post-Production FX Remix** |
| **Platforms & Cost** | Mobile-only + subscriptions | Desktop-only + \$200–\$600+ | **Android, iOS, Desktop, Web & Ktor Server — 100% Free & Open Source** |

---

## Real-Time Digital Audio Workstation (DAW) & DSP Pipeline

At the heart of `:core` sits [`AudioDspPipeline`](core/src/commonMain/kotlin/com/example/singwithme/dsp/AudioDspPipeline.kt), a **pure Kotlin Multiplatform, zero-heap-allocation audio processing engine** operating at 44.1 kHz or 48 kHz with selectable buffer sizes (**Ultra-Low 64 samples / 1.3 ms**, **Balanced 128 samples / 2.6 ms**, **Safe 256 samples / 5.3 ms**).

Unlike consumer microphone apps that offer only opaque "pop" or "echo" buttons, SingWithMe exposes authentic studio parameters for every processor in the signal chain:

```text
Mic Input (16-bit PCM)
  │
  ▼  1. Normalized Float Conversion & Input Gain Staging (-24 dB to +12 dB)
  ▼  2. Hardware Acoustic Echo Cancellation (Android AEC / iOS VoiceChat / Web AEC)
  ▼  3. Software Noise Gate / Squelch (-80 dB to -10 dB, 1.5 ms attack / 60 ms release)
  ▼  4. Real-Time AutoTune Engine (Downsampled YIN + Scale Snap + ~3 ms Dual-Delay Crossfade)
  ▼  5. 12-Band Graphic Studio Equalizer (Direct Form II Transposed IIR Biquads)
  ▼  6. Studio Vocal Dynamics Compressor (Threshold, Ratio, Attack, Release, Makeup + Live GR)
  ▼  7. Creative Voice FX Engine (Formant Shifter, Vocoder, Megaphone, Overdrive)
  ▼  8. Vocal Doubler & Granular Pitch Harmonizer (LFO Doubler + Diatonic/Octave Voices)
  ▼  9. Studio Delay / Echo (10–1000 ms circular buffer, linear interp, 0–90% damped feedback)
  ▼ 10. Algorithmic Schroeder / Freeverb Reverb (8 Parallel Comb + 4 All-Pass Diffusers)
  ▼ 11. Soft-Knee Safety Limiter (-1.5 dBFS knee, strict [-1.0, 1.0] ceiling)
  │
  ▼
Live Output (External Headphones / AUX / Bluetooth / USB-C DAC) + Dual-Channel Meter Bridge
```

### Detailed Processor Controls

1. **Input Gain Staging & Live Telemetry (`-24.0 dB` to `+12.0 dB`):**
   * Pre-fader digital gain control with real-time RMS metering, peak dBFS readout, and `-0.5 dBFS` clipping detection (`isClipping`).
2. **Anti-Feedback Hard-Lock & Hardware AEC:**
   * **Strict Speaker Safety:** Live microphone output is **never** routed to internal phone speakers. The mic engage button automatically hard-locks when no safe external output (wired 3.5 mm jack, USB-C DAC, AUX, or Bluetooth audio device) is detected — with a `Force Wired Mode` override in Settings for line-out/TRRS setups.
   * **Instant Auto-Kill & Interruption Protection:** Disconnecting headphones/Bluetooth immediately disengages the live loop and triggers an alert banner; incoming phone calls pause the mic feed.
   * **Hardware Acoustic Echo Cancellation (AEC):** Enabled by default using `AcousticEchoCanceler` on Android, `AVAudioSessionModeVoiceChat` on iOS, and browser AEC constraints on Web, with a manual toggle in Settings for sealed studio IEMs.
3. **Software Noise Gate (`NoiseGate`):**
   * Adjustable squelch threshold (`-80 dB` to `-10 dB`) with smooth exponential attack (`1.5 ms`) and release (`60 ms`) envelopes to eliminate room noise, fan hum, and feedback buildup between phrases.
4. **Real-Time AutoTune & Pitch Correction (`AutoTuneEngine`):**
   * **Pitch Detection:** Sub-harmonic robust downsampled **YIN / Autocorrelation** (`48 kHz -> 12 kHz`) with parabolic interpolation (`65 Hz` to `1050 Hz`, C2–C6).
   * **Scale Quantization:** All **12 Musical Keys** (`C` through `B`) across **5 Scales** (`Chromatic`, `Major`, `Natural Minor`, `Pentatonic Major`, `Pentatonic Minor`).
   * **Fine Controls:** `Correction Amount` (`0%` to `100%`) and `Retune Speed` (`0.0` = instant hard T-Pain/Cher snap to `1.0` = smooth natural human vibrato), plus automatic **unvoiced consonant bypass** (`s`, `t`, `k`, breaths) and ultra-low ~3 ms dual-delay Hann-windowed crossfading.
5. **12-Band Studio Equalizer (`EqualizerEngine` & `StudioEqualizer12Band`):**
   * Full 12-band interactive graphical channel strip spanning `32 Hz` (Sub Rumble Low-Shelf), `62 Hz`, `115 Hz`, `250 Hz`, `450 Hz`, `630 Hz`, `1.25 kHz`, `2.70 kHz`, `5.30 kHz`, `7.50 kHz`, `13.00 kHz`, and `16.00 kHz` (Studio Air High-Shelf), each adjustable `±12 dB` via Robert Bristow-Johnson Direct Form II Transposed IIR Biquad filters, synchronized with quick 3-band Bass/Mid/Treble controls.
6. **Vocal Dynamics Compressor (`CompressorEngine`):**
   * Full studio dynamics parameters: **Threshold** (`-40 dB` to `0 dB`), **Ratio** (`1:1` to `12:1`), **Attack** (`1 ms` to `50 ms`), **Release** (`20 ms` to `500 ms`), **Makeup Gain** (`0 dB` to `+18 dB`), and a **real-time Gain Reduction (GR) meter** in dB.
7. **Creative Voice Effects (`VoiceEffectsEngine`):**
   * **Formant Shifter:** 3-stage peaking formant filter bank shifting perceived vocal tract resonance from deep bass/monster to bright high timbre.
   * **Robot / Vocoder:** Envelope-following sawtooth carrier modulator (`90 Hz – 240 Hz`) with ring modulation.
   * **Megaphone / Lo-Fi:** Resonant bandpass (`450 Hz – 3.4 kHz`, `+8 dB` `@ 1.8 kHz`) with `tanh` horn driver saturation.
   * **Overdrive / Saturation:** Variable drive (`1.5x – 8.0x`) cubic polynomial soft clipper.
8. **Vocal Doubler & Pitch Harmonizer (`HarmonizerEngine`):**
   * **Studio Doubler:** LFO-modulated `18–26 ms` stereo-thickening delay line.
   * **Granular Harmonizer:** Overlap-add Hann-windowed pitch shifter supporting **High 3rd (+4 st)**, **High 5th (+7 st)**, **Octave Down (-12 st)**, **Octave Up (+12 st)**, and **Duet (+4 st & -12 st)** with independent Doubler Mix and Harmony Mix sliders.
9. **Studio Delay & Algorithmic Reverb (`DelayEngine`, `ReverbEngine`):**
   * **Delay:** Fractional circular delay (`10 ms – 1000 ms`), `0% – 90%` feedback with warm low-pass damping, and Wet/Dry mix.
   * **Reverb:** 8 parallel Low-Pass Feedback Comb Filters + 4 cascaded All-Pass Filters (`0.1 s – 5.0 s` room decay, `0% – 100%` wet/dry mix).
10. **Soft-Knee Limiter (`SoftLimiter`):**
    * Rational saturation curve starting at `-1.5 dBFS` guaranteeing output never exceeds `[-1.0, 1.0]` to protect speakers and ears.

---

## All-in-One Studio Workspaces

SingWithMe organizes its complete workstation into **5 primary tabs** plus dedicated **FAQ** and **Support** views:

1. **🎙️ Studio (`HeroMicSection`, `MixerConsole`, `AudioRoutingSection`):**
   * Live Mic transport control with safety status indicators, Dual-Channel Input/Output Waveform Meter Bridge (30–60 fps), real-time AutoTune note target telemetry (`Detected Note -> Target Note`), input/output device selector, and an 8-mode tabbed DSP Rack (`Full Console`, `Gain & Gate`, `Auto-Tune`, `12-Ch EQ`, `Compressor`, `Harmonies`, `Voice FX`, `Reverb & Delay`).
2. **🎵 Tracks & StemDeck (`TracksScreen`, `DemucsStemSeparator`, `WsolaTimePitchShifter`, `LrclibLyricsProvider`):**
   * **On-Device 7-Channel Stem Separation:** `DemucsStemSeparator` combines STFT overlap-add, 7-frame Temporal HPSS (Harmonic-Percussive Source Separation), and Stereo Mid-Side imaging to split tracks into **Vocals, Drums, Bass, Guitar, Piano, Other, and Backing Vocals** with partition-of-unity Wiener masks.
   * **StemDeck Mixer:** Per-stem **Level fader (0–150%)**, **Mute**, **Solo**, and **Pan**, plus one-tap presets (`Karaoke`, `Acapella`, `Instrumental`, `Full Mix`).
   * **WSOLA Key & Tempo Shifting:** Shift song key `-12` to `+12` semitones and playback tempo `0.50x` to `1.50x` independently without metallic artifacts.
   * **Track Import & Synced Lyrics:** Load local audio (`WAV`, `MP3`, `M4A`, `OGG`) or `.lrc` lyric files, search & import YouTube/Spotify tracks via `TrackSearchAndImportService`, and automatically fetch timestamped lyrics from **LRCLIB** (`lrclib.net`), complete with Karaoke queue, metronome, A/B loop markers, and synchronized studio FX rack.
3. **🎯 Vocal Trainer & Riyaaz (`TrainerScreen`, `SargamExerciseCatalog`, `SargamAudioSynthesizer`):**
   * **Real-Time Pitch Target Canvas:** Live YIN pitch dot & trailing pitch curve plotted against scrolling target note blocks (`±25 cents` tolerance) with instant accuracy scoring.
   * **Vocal Range Analyzer:** Guided low-note and high-note test classifying voice type (`Soprano`, `Alto`, `Tenor`, `Baritone`, `Bass`).
   * **6 Classical Sargam Riyaaz Routines:** *Shuddha Swara Aroha & Avroha*, *Joda Swara Alankar*, *Teen Swara Alankar*, *Chhand Alankar*, *Kharaj & Pancham Resonance*, and *Char Swara Alankar* — transposable to any root **Sa** key with pure synthesized harmonium/flute reference tones (`SargamAudioSynthesizer`).
4. **⏺️ Multi-Track Records (`RecordsScreen`, `WavExporter`, `AudioFormatEncoder`):**
   * **Simultaneous Dry + Wet Capture:** Record raw unprocessed microphone audio alongside the real-time DSP-processed vocal stream, with pause/resume and overdub mode.
   * **Post-Production Remixing:** Re-balance Dry/Wet mix, Reverb, and AutoTune intensity on recorded takes after singing.
   * **Lossless Export & Persistence:** Saves canonical **16-bit 48 kHz PCM WAV** files directly to `Music/SingWithMe` (Android/Desktop) with selectable format labels (`WAV`, `MP3`, `FLAC`, `M4A`) and persistent local storage manifests (`AppLocalStorage`).
5. **⚙️ Settings, FAQ & Support (`SettingsScreen`, `FaqScreen`, `ContactUsScreen`):**
   * Switch between **Dark Studio (OLED)** and **Cream Light** themes, configure sample rate (`44.1 kHz` / `48.0 kHz`), buffer size (`64` / `128` / `256` samples), Hardware AEC, Force Wired Mode, Background Audio, custom storage path, and one-tap DSP presets (*Lead Pop Star*, *Acoustic Warmth*, *Club T-Pain*).

---

## Cross-Platform Targets & Kotlin Multiplatform Architecture

SingWithMe maximizes code reuse via **Kotlin Multiplatform (KMP)** and **Compose Multiplatform**:

| Module | Targets | Shared Responsibilities |
| :--- | :--- | :--- |
| **`:core`** | `commonMain`, `android`, `iosArm64`, `iosSimulatorArm64`, `jvm`, `js`, `wasmJs` | Entire DSP pipeline (`AudioDspPipeline`, `AutoTuneEngine`, `EqualizerEngine`, `CompressorEngine`, `VoiceEffectsEngine`, `HarmonizerEngine`, `DelayEngine`, `ReverbEngine`, `NoiseGate`, `SoftLimiter`), `DemucsStemSeparator`, `UNetVocalSeparator`, `WsolaTimePitchShifter`, `FastFourierTransform`, `KaraokeAudioProcessor`, `LrclibLyricsProvider`, `TrackSearchAndImportService`, `SargamAudioSynthesizer`, `WavExporter`, `AppLocalStorage`, state models, and `expect`/`actual` audio hardware controllers. |
| **`:app:shared`** | `commonMain`, `android`, `iosArm64`, `iosSimulatorArm64`, `jvm`, `js`, `wasmJs` | Shared `SingViewModel` + full Compose Multiplatform Material 3 studio UI (`App`, `MainScreen`, `HeroMicSection`, `MixerConsole`, `StudioEqualizer12Band`, `TracksScreen`, `TrainerScreen`, `RecordsScreen`, `SettingsScreen`, `FaqScreen`, `ContactUsScreen`, `GraphicalKnob`). |
| **`:app:androidApp`** | Android (minSdk 24, targetSdk 37) | `MainActivity` with edge-to-edge UI, runtime `RECORD_AUDIO`/`BLUETOOTH_CONNECT` permissions, and headset/Bluetooth broadcast monitoring backed by `AudioRecord`/`AudioTrack` + `AcousticEchoCanceler`. |
| **`:app:desktopApp`** | JVM Desktop (macOS/Windows/Linux) | Desktop window entry point (`main.kt`) and packaging (`Dmg`, `Msi`, `Deb`) backed by Java Sound API (`TargetDataLine`/`SourceDataLine`). |
| **`:app:webApp`** | Web (`js` & `wasmJs`) | Browser `ComposeViewport` entry point backed by Web Audio API (`getUserMedia` + `AudioContext`). |
| **`:app:iosApp`** | iOS (SwiftUI wrapper -> `Shared.framework`) | SwiftUI `ContentView` hosting `MainViewController`, backed by `AVAudioSession` (`PlayAndRecord` + `VoiceChat` hardware AEC) and route-change auto-kill observer. |
| **`:server`** | JVM (Ktor Netty on port `8080`) | Companion HTTP service exposing `/api/health`, `/api/search`, and `/api/lyrics` reusing `:core` multiplatform networking and lyric services. |

---

## Repository Layout

```text
SingWithMe/
├── core/                                # Shared KMP DSP, Audio Models & Platform Drivers
│   └── src/
│       ├── commonMain/kotlin/.../
│       │   ├── audio/                   # AudioEngineController, TrackSearchAndImportService, LrclibLyricsProvider, WavExporter, SargamAudioSynthesizer
│       │   ├── dsp/                     # AudioDspPipeline, AutoTuneEngine, EqualizerEngine, CompressorEngine, DemucsStemSeparator, WsolaTimePitchShifter, etc.
│       │   ├── model/                   # SingSessionState, StemType, SargamExerciseCatalog, TrainerState, RecordsState, SettingsState
│       │   ├── net/                     # PlatformHttpClient expect/actual, MiniJson
│       │   └── storage/                 # AppLocalStorage persistent manifests
│       ├── androidMain/                 # AndroidAudioEngineController (low-latency AudioRecord/AudioTrack + AEC), MediaCodec decoder
│       ├── iosMain/                     # IosAudioEngineController (AVFAudio + RouteChangeNotification)
│       ├── jvmMain/                     # JvmAudioEngineController (javax.sound.sampled)
│       ├── jsMain/ & wasmJsMain/        # Browser Web Audio API controllers
├── app/
│   ├── shared/                          # Shared Compose Multiplatform UI + SingViewModel + commonTest
│   ├── androidApp/                      # Android launcher app & manifest
│   ├── desktopApp/                      # Desktop JVM Compose application
│   ├── webApp/                          # Kotlin/JS & WasmJS web entry point
│   └── iosApp/                          # Xcode SwiftUI host project
├── server/                              # Ktor Netty companion API server (:server)
├── docs/
│   ├── screenshots/                     # App UI screenshots (Splash, Studio, Tracks, Trainer, Records, Settings)
│   └── media/                           # Screen recording demo walkthrough (MP4)
├── LICENSE                              # Apache License 2.0
├── ESSAY.md                             # KotlinConf KMP Contest submission essay
└── README.md
```

---

## Prerequisites & Installation Instructions

To build and evaluate SingWithMe from source:

1. **JDK 17 or JDK 21** (required for Gradle 8/9 & Kotlin `2.4.21` / AGP `9.1.1`).
2. **Git** to clone the repository:
   ```bash
   git clone https://github.com/Priyanshu-Ghosh-unplugged/SingWithMe.git
   cd SingWithMe
   ```
3. **Android SDK (optional, only for Android target):**
   * Android Studio (or Android SDK Platform 37 + Build-Tools) with `ANDROID_HOME` configured or `local.properties` containing `sdk.dir=<path-to-android-sdk>`.
4. **Xcode (optional, macOS only, for iOS target):**
   * Xcode 15+ to build and launch `app/iosApp/iosApp.xcodeproj` on Simulator or physical iOS device.

---

## How to Launch on Every Target

> On Windows PowerShell / CMD, replace `./gradlew` with `.\gradlew.bat`.

### 1. Desktop (JVM — Fastest Way to Evaluate Full Microphone + DAW)
```bash
./gradlew :app:desktopApp:run
```
This launches the native desktop console window on Windows, macOS, or Linux with real-time Java Sound microphone capture and speaker/headphone output.

### 2. Android
Build the debug APK:
```bash
./gradlew :app:androidApp:assembleDebug
```
Install directly onto a connected device or emulator:
```bash
./gradlew :app:androidApp:installDebug
```
> **Hardware Tip:** On Android, connect **wired headphones, a USB-C audio interface, or a Bluetooth headset/speaker** to unlock the anti-feedback hard-lock, or toggle **Force Wired Mode** inside **Settings** if testing on an emulator.

### 3. Web (Kotlin/JS & Kotlin/WasmJS)
Launch the interactive browser development server:
```bash
# Kotlin/JS target
./gradlew :app:webApp:jsBrowserDevelopmentRun

# OR Kotlin/WasmJS target
./gradlew :app:webApp:wasmJsBrowserDevelopmentRun
```
Open the printed `http://localhost:8080` (or assigned Vite/Webpack port) in Chrome, Edge, or Firefox and grant browser microphone permission when prompted.

### 4. iOS (macOS + Xcode)
1. Generate/compile the shared framework or open `app/iosApp/iosApp.xcodeproj` in Xcode.
2. Select an iOS Simulator or physical iPhone target and press **Run (`Cmd + R`)**.
3. Grant microphone & Bluetooth permissions when prompted.

### 5. Companion Ktor Server (`:server`)
Start the backend API server on `http://localhost:8080`:
```bash
./gradlew :server:run
```
Verify endpoints:
* Health check: `GET http://localhost:8080/api/health`
* Track search: `GET http://localhost:8080/api/search?q=bohemian+rhapsody&source=YOUTUBE`
* Synced lyrics: `GET http://localhost:8080/api/lyrics?title=Bohemian+Rhapsody&artist=Queen&duration=354`

---

## How to Try Key Features (Judge Walkthrough)

1. **Test the Live Microphone & Anti-Feedback Safety Lock (`Studio` tab):**
   * Connect headphones/audio device (or open **Settings -> Force Wired Mode** on desktop/emulator).
   * Grant Microphone permission and tap **ENGAGE LIVE MIC** in the `Studio` transport card.
   * Sing or speak into your mic and watch the **Dual-Channel Meter Bridge** animate input vs. DSP-processed output RMS, Peak dBFS, and Limiter status in real time.
2. **Explore Granular DAW Processors (`Studio` -> `DSP Processor Modules`):**
   * Switch between `Auto-Tune`, `12-Ch EQ`, `Compressor`, `Harmonies`, `Voice FX`, and `Reverb & Delay`.
   * Try **Auto-Tune** in `C Major` with `Amount = 100%` and `Retune Speed = 0.0` (hard tune) vs. `0.7` (natural), and watch live `Detected -> Target Note` readout update in real time.
   * Shape your tone across all 12 frequency bands (`32 Hz` to `16 kHz`) or try **Vocoder / Megaphone / Formant Shift** in `Voice FX`.
3. **Separate 7 Stems & Sing Karaoke (`Tracks` tab):**
   * Select a track or import any `.wav`/`.mp3`/`.m4a` file (or search via the YouTube/Spotify import modal).
   * Toggle between **Karaoke** (vocals muted, backing instruments active), **Acapella**, or adjust individual faders for **Vocals, Drums, Bass, Guitar, Piano, Other, and Backing Vocals**.
   * Shift **Key (`-12` to `+12` semitones)** or **Tempo (`0.50x` to `1.50x`)** using the WSOLA shifter and follow synced LRCLIB lyrics.
4. **Practice Pitch & Indian Classical Sargam (`Trainer` tab):**
   * Select any of the 6 Sargam exercises (*Shuddha Swara*, *Joda Swara*, *Teen Swara Palta*, etc.), pick a root **Sa** key, tap **Start**, and align your live YIN pitch trail inside the glowing target note blocks.
5. **Record Dry + Wet Takes & Export WAV (`Records` tab):**
   * Enable both **Dry** and **Wet** tracks, hit **Record**, sing a phrase, stop and save.
   * Replay the take while adjusting the **Post-Production Dry/Wet Mix, Reverb, and AutoTune** sliders, or export as a lossless 16-bit 48 kHz `.wav` file.

---

## Running Automated Tests

All unit tests across the shared DSP engine, StemDeck 7-stem separation, lyrics/track search services, and Ktor server run cleanly via Gradle:

```bash
# Run shared KMP & DSP unit tests (AutoTune, Biquad EQ, Compressor, Harmonizer, Voice FX, Reverb, Delay, StemDeck)
./gradlew :core:jvmTest :app:shared:jvmTest

# Run Ktor server route & health tests
./gradlew :server:test

# Run all verification tasks together
./gradlew :core:jvmTest :app:shared:jvmTest :server:test
```

---

## KotlinConf 2027 KMP Contest Checklist

This repository is structured for the [Kotlin Multiplatform Contest (KotlinConf 2027)](https://kotlinconf.com/contest/):

* [x] **Multiplatform Targets:** Shares core DSP, ViewModel, networking, and Compose UI across Android, iOS, Desktop (JVM), Web (JS/WasmJS), and Ktor Server.
* [x] **Open-Source License:** Documented in [`LICENSE`](LICENSE) (Apache License 2.0).
* [x] **Comprehensive Documentation:** Detailed product overview, architecture, build/run instructions for all targets, and feature walkthrough in [`README.md`](README.md), plus KDoc across public APIs.
* [x] **Contest Essay:** Draft prepared in [`ESSAY.md`](ESSAY.md) (fill in personal academic background & hobbies before final form submission).
* [x] **Demo Screencast & Screenshots:** Added all 6 app screenshots and the walkthrough video (`docs/media/Screen_Recording_20261206_162733_SingWithMe.mp4`) in [App Screenshots](#app-screenshots) and [Demo Video](#demo-video).

---

## License

Licensed under the **Apache License, Version 2.0**. See [`LICENSE`](LICENSE) for the full license text.
