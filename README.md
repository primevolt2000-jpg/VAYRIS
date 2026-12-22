# VAYRIS

A lightweight Android assistant for local commands, voice shortcuts, reminders, and caller announcements.

## Current release
- Version: 0.9.1
- Android minimum: 6.0 (API 23)
- Target SDK: 28

## No cloud AI token
VAYRIS does not require a Hugging Face or other AI API token. Core commands run on the phone and do not depend on an AI service. Free-form generative conversation is not currently provided by a bundled local language model.

## Local commands
- `مساعدة` / `help`
- `افتح واتساب`, `افتح يوتيوب`, `افتح الخرائط`, `افتح المتصفح`
- `افتح الكاميرا`, `افتح الرسائل`, `افتح الهاتف`, `افتح الإعدادات`
- `شغل إعلان المكالمات`, `اقفل إعلان المكالمات`
- `الوقت`, `التاريخ`
- `فايرس وضع توني`, `فايرس وضع الإنترنت`, `فايرس وضع أوفلاين`, `فايرس وضع الدراسة`, `فايرس وضع المطور`, `فايرس وضع التركيز`
- In Internet mode, a query opens the browser search page.

Voice mode listens for “VAYRIS” or “فايرس” followed by a command and speaks back supported command responses. Android may restrict background app launches; if so, open VAYRIS and retry.

## Caller announcements
When enabled, the app announces incoming callers using Android text-to-speech. A saved contact name is used when available; otherwise the incoming number is announced when Android supplies it. Phone, Contacts, and (on some Android versions) Call Log permissions may be required. Call announcements can be turned off from Settings. The feature must be tested on the target phone and carrier because Android versions and manufacturers differ in how they expose caller IDs.

## Privacy and security
- No shared API key or cloud AI token is bundled.
- Caller identification uses permissions requested by Android at runtime.
- Conversation history is stored locally in app preferences.
- The app does not upload contacts or call history to a server.

## Build
The GitHub Actions workflow builds a debug APK and uploads it as a workflow artifact. A successful CI build does not replace testing on a physical Android device.
