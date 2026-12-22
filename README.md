# VAYRIS

Lightweight Android personal assistant focused on on-device commands, reminders, voice shortcuts, and optional caller announcements.

## V1.4.2 preview changes

- Contact lookup now supports Arabic/Latin phonetic matching and asks when multiple contacts are plausible.
- Music commands search Spotify first, then local audio files when Spotify is unavailable and storage permission is granted.
- Message drafts show an in-app recipient/content confirmation before opening the supported messaging composer; the user completes sending in the target app.
- Voice listening now reports recognizer errors and live listening status; TTS includes language fallback, installed-voice selection, and a voice test.

## Current preview
- Version: 1.4.0
- Minimum Android: 6.0 (API 23)
- Target SDK: 28

## Cost and offline behavior
- Core local commands, settings, reminders, and app-launch shortcuts do not require an AI subscription, API key, or per-request payment.
- The app does not impose a usage quota on its local command parser.
- Voice recognition uses the Android speech-recognition provider. VAYRIS requests offline recognition; on Android 12+ it uses the on-device recognizer when the device reports one is available. On older Android versions, offline recognition depends on the speech provider and installed language packs.
- A speech provider, mobile data, or third-party app may have its own availability, data use, or terms. VAYRIS cannot promise unlimited free cloud speech or unlimited generative AI.
- No general-purpose LLM is bundled. Open-ended AI conversation is not part of this preview.

## Voice
- Start and stop voice listening from the chat screen.
- Select an installed TTS voice and adjust speech rate and pitch.
- The assistant can greet on startup; this can be disabled in Voice settings.
- Voice listening runs as a foreground service with a persistent Android notification.
- If the Android speech provider is unavailable, the service stops cleanly rather than retrying forever.

## Local commands and integrations
- Launch supported installed apps using Arabic or English phrases.
- Open WhatsApp/SMS composers with a prepared message; the user reviews and sends it.
- Open the dialer for a selected contact; VAYRIS does not place calls automatically.
- Use Android Accessibility only after the user explicitly enables the service in system settings.
- Integration shortcuts open compatible apps or Android intents. OAuth account connections and cloud sync are not implemented.

## Caller announcements and privacy
- Caller announcements are off by default.
- Phone and Contacts permissions are requested only when the user turns this feature on.
- Conversation history and settings are stored locally in app preferences.
- No contact list or call history is uploaded by VAYRIS.
- No bundled API token or shared cloud AI key is used.

## Build and verification
GitHub Actions builds a debug APK. A successful CI build confirms compilation, not physical-device behavior. Test voice recognition, battery use, Android permissions, app launching, and Accessibility on the target phone before relying on them.
