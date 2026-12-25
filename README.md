# VAYRIS

Lightweight Android personal assistant focused on on-device commands, reminders, voice shortcuts, and optional caller announcements.

## Current preview
- Version: 2.0.0 visual redesign preview
- Minimum Android: 6.0 (API 23)
- Target SDK: 35

## Visual identity\n- Updated animated orbital assistant mark, custom launcher icon, line-drawn navigation icons, and unified feature/settings tiles.\n- Refreshed Home screen with a dedicated assistant hero panel and consistent dark-space surfaces.\n\n## Cost and offline behavior
- Core local commands, settings, reminders, and app-launch shortcuts do not require an AI subscription, API key, or per-request payment.
- The app does not impose a usage quota on its local command parser.
- Voice recognition uses the Android speech-recognition provider. VAYRIS requests offline recognition; on Android 12+ it uses the on-device recognizer when the device reports one is available. On older Android versions, offline recognition depends on the speech provider and installed language packs.
- A speech provider, mobile data, or third-party app may have its own availability, data use, or terms. VAYRIS cannot promise unlimited free cloud speech or unlimited generative AI.
- No general-purpose LLM is bundled. Open-ended AI conversation is not part of this preview.

## Chat and personalization
- Multiple local conversations with separate histories, automatic titles, a conversation switcher, rename/delete actions, a conversation search that checks titles and saved message contents, long-press message copying, conversation sharing through Android's share sheet, and a new-chat action.
- A floating VAYRIS orb on the Home and Settings screens opens chat with one tap; long-press opens conversation history.
- Chat toolbar exposes conversation history, new chat, and quick tools; six selectable modes are visible above the composer: Internet opens browser search, Study and Developer add topic-specific search framing, Offline stays local, and Focus explains the current local-only limits.
- Voice mode opens a centered animated VAYRIS orb stage and greets once with “تحت أمرك يا بويكا” when listening becomes ready. Startup greeting is off by default to reduce unsolicited speech.
- A custom persona-instructions field saves the user's prompt locally. It is not yet interpreted by a generative model because this build does not bundle an LLM; local command handling remains deterministic.

## Voice
- Start and stop voice listening from the chat screen.
- Select an installed TTS voice and adjust speech rate and pitch.
- The assistant can greet on startup; this can be disabled in Voice settings.
- Voice listening runs as a foreground service with a persistent Android notification; Android 13+ notification permission is requested when the user enables listening.
- If the Android speech provider is unavailable, the service stops cleanly rather than retrying forever.

## Local commands and integrations
- Launch supported installed apps using conversational phrases in Arabic and several common command languages (English, Spanish, French, German, Turkish, Portuguese, and Russian), with common spoken-name aliases such as ChatGPT / Chat GPT / شات جي بي تي / جات جي بي تي. App lookup checks installed launcher labels and uses conservative typo matching; Android 11 package visibility is declared for ChatGPT. Availability still depends on the app being installed and visible to Android.
- App commands use a shorter local dispatch delay. No cloud request is needed for app launching, and unknown app names receive a clear fallback rather than being treated as a successful launch.
- Music requests are parsed from Arabic or English phrasing; Android 13+ uses READ_MEDIA_AUDIO and earlier Android versions use READ_EXTERNAL_STORAGE. VAYRIS sends a play-from-search request to Spotify when installed, then falls back to local audio search when Spotify is unavailable. Direct track playback depends on the receiving music app's intent support; some apps may show search results instead.
- WhatsApp/SMS messages show a recipient-and-content confirmation inside VAYRIS, then open the supported composer. The user still completes the send action in the messaging app; silent WhatsApp sending is not implemented.
- Calls require an explicit confirmation, then use Android's call permission and direct call intent.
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
