# Full Browser

A minimal fullscreen Android web browser. The status bar and navigation bar are hidden
(immersive sticky mode — swipe from the edge to peek at them, they hide again automatically).

- Address bar overlay at the top: back / forward / reload / URL or search / ✕ to hide it
- When hidden, tap the ☰ button in the top-right corner to bring it back
- Fullscreen video supported, Back button navigates history

## Build on GitHub
1. Push this folder to a GitHub repository (branch `main`).
2. Open the **Actions** tab → **Build APK** (runs automatically on push, or click "Run workflow").
3. When it finishes, download the **FullBrowser-debug-apk** artifact, unzip it and install the APK.

## Build locally
Needs JDK 17, Android SDK and Gradle 8.7+:  `gradle assembleDebug`
