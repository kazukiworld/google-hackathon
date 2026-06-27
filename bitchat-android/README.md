<h1 align="center">SYNC</h1>

<p align="center"><strong>An off-grid disaster communication network that turns any cry for help into a structured, location-aware alert — powered by Google Gemini and a serverless Bluetooth mesh.</strong></p>

<p align="center">
  <em>When the towers fall, the network lives on.</em>
</p>

---

## The Problem

Japan experiences thousands of earthquakes every year. A major quake rarely arrives alone — it brings fires, structural collapse, flooding, and prolonged power and cellular outages in its wake. In exactly the moments when people most need to coordinate, call for rescue, and warn their neighbors, the infrastructure they rely on is gone:

- **Cell towers go down or saturate.** Voice and data networks fail precisely when everyone tries to use them at once.
- **Power is cut.** Wi-Fi routers, cell base stations, and the internet backbone in an affected area go dark.
- **Help is fragmented.** Someone trapped under debris, a neighbor who smells gas, a parent looking for a child — each is shouting into a void with no shared channel to reach the people physically around them.

Disaster response in the first hours is overwhelmingly *local*. The people who can actually help you are usually within a few hundred meters. **SYNC** is built for that reality: a communication layer that needs **no internet, no servers, no cell signal, and no phone numbers** to keep a neighborhood talking — and that uses AI to make sure a panicked, half-typed message becomes an alert that everyone nearby instantly understands and can act on.

---

## What SYNC Does

SYNC is an Android app that creates a **decentralized Bluetooth mesh network** between nearby phones. Every device is both a sender and a relay, so a single message hops phone-to-phone across a neighborhood without ever touching a tower or a server.

On top of that resilient transport, SYNC adds an **AI emergency layer powered by Google Gemini**. Every message a user types is analyzed — on-device with **Gemini Nano** when possible, or via the **Gemini API** in the cloud when connectivity exists. If the AI determines the message describes a real emergency, SYNC automatically:

1. **Classifies the disaster** (earthquake, fire, flood, medical, etc.) and its **severity**.
2. **Attaches the sender's location** (coordinates + human-readable place name).
3. **Broadcasts a structured, high-visibility ALERT** across the entire mesh, so everyone nearby — and everyone their phones can relay to — sees a color-coded, mappable danger notice instead of a sentence that's easy to miss.

A frantic message like *"help the building is on fire we're stuck on the 3rd floor"* becomes a structured **FIRE ALERT — CRITICAL**, pinned with a 🔥 banner, the original words, a 📍 location line, and a one-tap **"Open in Maps"** button — propagated to every phone in range and beyond via multi-hop relay.

---

## How It Works

### 1. The Mesh: communication without infrastructure

SYNC builds on a battle-tested **Bluetooth Low Energy (BLE) mesh** protocol. Each phone simultaneously acts as a **central and a peripheral**, discovering peers automatically and relaying messages on their behalf.

- **No internet, no servers, no SIM required.** The mesh is entirely peer-to-peer.
- **Multi-hop relay (up to 7 hops).** A message from someone out of your direct Bluetooth range still reaches you if there's a chain of phones between you — extending effective range across an entire block or shelter.
- **Store & forward.** Messages are cached for peers who are temporarily out of range and delivered when they reconnect — critical when people are moving through a disaster zone.
- **End-to-end encryption.** Private messages use X25519 key exchange + AES-256-GCM; the mesh is encrypted by design, so coordination stays private even on a public network.
- **Resilient by construction.** There is no single point of failure. As long as two phones are near each other, SYNC works.

This means a neighborhood can spin up its own communication network the instant a disaster hits — no setup, no signup, no infrastructure.

### 2. The AI: turning panic into actionable alerts with Gemini

A person in danger does not write clean, structured reports. They type fast, in fragments, in their own words, often in the middle of chaos. SYNC uses **Google Gemini** to bridge the gap between *how people actually cry for help* and *what a rescue network needs to act*.

Every outgoing message is passed through `GeminiEmergencyService`, which prompts Gemini to return a strict JSON classification:

```json
{
  "isEmergency": true,
  "disasterType": "earthquake | fire | flood | hurricane | tornado | medical | other",
  "severity": "low | moderate | critical",
  "summary": "a short, one-sentence summary of the situation"
}
```

Gemini interprets arbitrary natural language — in any phrasing — and decides whether it represents a genuine emergency. If it does, SYNC promotes the message from an ordinary chat line into a **`BitchatAlertPayload`**: a structured, machine-readable alert carrying the disaster type, severity, original message, timestamp, and the sender's resolved location. That payload is then broadcast across the mesh as a special **Alert** message type that every device renders distinctively.

#### Two ways to run Gemini — by design

SYNC is built for the disaster case, where connectivity is unreliable or absent. So it runs Gemini in **two complementary modes**, and prefers the resilient one first:

- **On-device with Gemini Nano (via AICore):** On supported Android devices (API 31+), SYNC runs the classification **entirely on the phone**, with **no internet connection at all**. This is the heart of the disaster use case: even with every tower down and no data signal, the AI still works, locally, on the device in your pocket. SYNC attempts on-device inference *first*.
- **Gemini API in the cloud (`gemini-2.5-flash`):** When the device can reach the internet (e.g. through a surviving relay, satellite, or restored connectivity), or when on-device inference isn't available, SYNC falls back to the Gemini API for the same structured analysis with a larger model.

This dual-path design means the intelligence layer degrades gracefully: full cloud power when the network is up, full local capability when it's down, and a seamless fallback between them — exactly the robustness a disaster tool demands.

### 3. The Alert: instantly understandable, instantly actionable

When an alert reaches a phone, SYNC doesn't show a plain chat bubble. It renders a dedicated, color-coded alert card:

- **Disaster-specific styling** — 🔥 fire (orange), 🫨 earthquake (brown), 🌊 flood (blue), and more — so the danger type is recognizable at a glance, even in a panic.
- **The original human message**, preserved so context is never lost.
- **A 📍 location line** with the resolved place name.
- **A one-tap "Open in Maps" button** that launches a `geo:` intent straight to the sender's coordinates — so responders and neighbors can navigate to the person in need immediately.

The result: someone half a block away, who would never have noticed a line of text, now sees an unmissable, mappable, categorized emergency — and can move to help.

---

## Why This Matters

- **It works when everything else fails.** No internet, no cell network, no servers, no accounts. SYNC is designed for the exact conditions a major earthquake creates.
- **It makes communication actionable, not just possible.** Plenty of tools can move bytes. SYNC uses Gemini to ensure that a desperate, messy message becomes a *structured alert with type, severity, and location* — something a whole neighborhood can act on, not just read.
- **It scales human-to-human help.** By turning every phone into a relay and every cry for help into a broadcast alert, SYNC lets ordinary people warn and assist each other in the critical first hours, before official responders can arrive.
- **The AI runs where it's needed — on the edge.** Running Gemini Nano on-device means the intelligence travels with the user into the disaster zone, not stranded behind a dead network.

---

## Google Gemini & Google Technologies Used

SYNC is built directly on Google's AI stack:

| Capability | Google Technology | Role in SYNC |
|---|---|---|
| Cloud emergency classification | **Gemini API** (`gemini-2.5-flash`, `generativelanguage.googleapis.com`) | Interprets arbitrary messages and returns structured JSON emergency data when online |
| On-device emergency classification | **Gemini Nano via Android AICore** (`com.google.ai.edge.aicore`) | Runs the same analysis fully offline on-device — the core of the off-grid disaster use case |
| Structured output | **Gemini JSON response schema** (`responseMimeType: application/json`) | Forces reliable, parseable alert payloads instead of free text |
| Maps / navigation | **Android `geo:` intents** (Google Maps) | One-tap navigation from an alert directly to the victim's coordinates |
| Platform | **Android (Jetpack Compose, Material 3)** | Modern, accessible UI for the alert and chat experience |

The Gemini integration lives in [`GeminiEmergencyService.kt`](app/src/main/java/com/bitchat/android/util/GeminiEmergencyService.kt), the alert data model in [`BitchatAlertPayload.kt`](app/src/main/java/com/bitchat/android/model/BitchatAlertPayload.kt), the send-time analysis flow in [`ChatViewModel.kt`](app/src/main/java/com/bitchat/android/ui/ChatViewModel.kt), and the alert UI in [`MessageComponents.kt`](app/src/main/java/com/bitchat/android/ui/MessageComponents.kt).

---

## A Complete, Usable Application

SYNC is not a mockup — it is a fully functional Android app built on a mature, cross-platform mesh foundation, with the AI emergency layer integrated end-to-end:

- **Real Bluetooth LE mesh networking** with automatic peer discovery, multi-hop routing, store-and-forward, and battery-adaptive scanning.
- **End-to-end encryption** (X25519 + AES-256-GCM for private messages; Ed25519 signatures for authenticity).
- **Working dual-mode Gemini integration** — on-device Nano with automatic cloud fallback — wired into the live message-send path.
- **A polished alert experience** with disaster-typed visuals, location display, and one-tap maps navigation.
- **A modern Jetpack Compose UI** (Material 3, dark/light themes), channels, mentions, and IRC-style commands for everyday coordination.
- **Privacy by default** — no accounts, no phone numbers, ephemeral messages, and an emergency wipe.

### Configuring the Gemini API key

For cloud analysis, set a Gemini API key in the app's settings (Emergency Alerts section). On supported devices, on-device Gemini Nano works with **no key and no network** at all. The key is stored locally in encrypted preferences and is never committed to the repository.

---

## Build & Run

### Prerequisites

- **Android Studio**: Arctic Fox (2020.3.1) or newer
- **Android SDK**: API 26 (Android 8.0) minimum; **API 31+** required for on-device Gemini Nano
- **A physical Android device** (Bluetooth LE mesh cannot be emulated)

### Steps

1. **Clone and open the project:**
   ```bash
   git clone https://github.com/kazukiworld/google-hackathon.git
   cd google-hackathon/bitchat-android
   ```
   Open the `bitchat-android` directory in Android Studio.

2. **Build:**
   ```bash
   ./gradlew assembleDebug
   ```

3. **Install on a device:**
   ```bash
   ./gradlew installDebug
   ```

4. **Try it:** Grant Bluetooth + location permissions, optionally add a Gemini API key in settings, then type a message describing an emergency (e.g. *"there's a fire on the second floor, we're trapped"*) and watch it become a structured, mapped ALERT broadcast across the mesh.

### Permissions

- **Bluetooth** — core mesh functionality
- **Location** — required by Android for BLE scanning, and used to geotag alerts
- **Notifications** — surfacing incoming alerts

---

## Technical Architecture (at a glance)

- **Transport:** Bluetooth LE mesh — each device is central + peripheral, TTL-based multi-hop routing (max 7 hops), automatic fragmentation, deduplication, and store-and-forward.
- **Security:** X25519 key exchange, AES-256-GCM encryption, Ed25519 signatures, ephemeral session keys.
- **AI layer:** `GeminiEmergencyService` → on-device Gemini Nano (AICore) first, Gemini API (`gemini-2.5-flash`) fallback → strict JSON classification → `BitchatAlertPayload`.
- **App:** Kotlin, MVVM, Jetpack Compose (Material 3), Kotlin Coroutines & Flow, foreground service for persistent mesh connectivity.

For a deeper architectural reference, see [`AGENTS.md`](AGENTS.md).

---

## Credits

SYNC's resilient mesh transport is built on the open-source **bitchat** project ([iOS](https://github.com/jackjackbits/bitchat) / [Android](https://github.com/permissionlesstech/bitchat-android)), released into the public domain. SYNC extends that foundation with a Google Gemini–powered emergency detection and alerting layer purpose-built for disaster response.

## License

This project is released into the public domain. See [LICENSE.md](LICENSE.md) for details.
