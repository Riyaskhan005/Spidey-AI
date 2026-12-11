Things R.I.O
=============

R.I.O uses a configured online chat provider (Gemini, Grok, Groq, or OpenAI).
Voice replies are generated with Google's Gemini text-to-speech API. In AI
settings, save a Gemini API key under the Gemini chat provider and choose a
Gemini voice. The selected chat provider and speech voice are independent.
Voice replies need an internet connection and a Gemini API key.

Build and test on Windows:

    .\gradlew.bat testDebugUnitTest assembleDebug

The debug APK is written to app\build\outputs\apk\debug\app-debug.apk.
