# LockIn — Focus & Anti-Doomscroll Android App

**LockIn** is a personal Android app built with **Kotlin**, **Jetpack Compose**, and **Material 3**. It blocks short-form feeds (Instagram Reels, TikTok, and YouTube Shorts) using an Android `AccessibilityService`, enforces a "kinda strict" lock with cooldown + confirmation phrase friction, and rewards completed study sessions with banked scroll time.

You **do not** need Android Studio or any coding tools to get the app on your phone — GitHub Actions can build the downloadable `.apk` for you in the cloud for free.

---

## Easiest Way: Build the APK in the Cloud with GitHub (No Android Studio Needed)

### Step 1: Create a free GitHub account & new repository
1. Go to [github.com](https://github.com) and sign up (or log in).
2. Click the **`+`** icon in the top-right corner → **New repository**.
3. Give it a name like `lockin-app`.
4. Choose **Private** (just for you) or **Public** — either works with free GitHub Actions.
5. Click **Create repository**. (Leave "Add a README" unchecked.)

### Step 2: Upload the LockIn files (including the hidden `.github` folder!)
1. Unzip `LockIn-Android.zip` on your computer. Inside, you will see a folder called `LockIn`.
2. On your new empty GitHub repository page, click the **`uploading an existing file`** link.
3. Open the unzipped `LockIn` folder and select **everything inside it** (`app`, `gradle`, `.github`, `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `README.md`, etc.) and drag them into GitHub's upload box.

> **Important tip about hidden folders (`.github`):**
> On Mac and Windows, folders starting with a dot like `.github` are sometimes hidden, so dragging files in your browser might skip it!
> - **Mac:** Press `Cmd + Shift + .` (period) inside Finder to show hidden files before selecting everything.
> - **Windows:** In File Explorer, click **View → Show → Hidden items** so `.github` is visible.
> - **Double-check after uploading:** In your GitHub repo's file list, make sure you see **`.github/workflows/build-apk.yml`**. If `.github` didn't upload, click **Add file → Create new file**, type `.github/workflows/build-apk.yml` as the filename, paste the contents of that file from the zip, and click **Commit changes**.

4. Click **Commit changes** at the bottom of the upload page.

### Step 3: Run the cloud build & download your APK
1. Open the **Actions** tab near the top of your GitHub repository.
2. You should see a workflow run called **Build LockIn Debug APK** already running automatically (from your upload).
   - If you don't see a run yet, click **Build LockIn Debug APK** on the left sidebar → **Run workflow** → **Run workflow**.
3. Wait about **2–4 minutes** until the yellow spinning dot turns into a **green checkmark (✓)**.
4. Click into that finished workflow run, scroll down to **Artifacts**, and click **`LockIn-debug-apk`** to download it.

### Step 4: Install the APK on your Android phone
1. Transfer the downloaded `LockIn-debug-apk.zip` to your Android phone (or download it directly from GitHub on your phone).
2. Unzip it using your phone's **Files** app — inside is **`app-debug.apk`**.
3. Tap **`app-debug.apk`** to install it.
   - If Android asks about installing from your browser/Files app, tap **Settings → Allow from this source**, then tap **Install**.
   - If Google Play Protect warns about an unrecognized app (normal for personal sideloaded builds), tap **More details → Install anyway**.

### Step 5: First-time phone setup (2 minutes)
1. **Enable Accessibility Service**:
   - Open LockIn and tap **Enable** on the red *Accessibility Required* banner (or go to **Settings → Accessibility → Installed apps → LockIn Focus Guard → Turn ON**).
   - **Android 13+ tip for sideloaded APKs:** If the Accessibility switch is grayed out and says *"Restricted setting"*, open **Settings → Apps → LockIn → ⋮ (top-right menu) → Allow restricted settings**, then go back to Accessibility Settings and turn it ON.
2. **Allow Notifications (Android 13+)**:
   - Tap **Allow** when LockIn asks for notification permission so the background study timer shows your live countdown and **Give Up** button.
3. **Disable Battery Optimization**:
   - Open LockIn's **Settings** tab → tap **Battery Optimization Settings** → set **LockIn** to **Unrestricted** so Android doesn't pause the blocker or timer in the background.

---

## Features Included

- **Per-app granular blocking toggles**
  - **Instagram**: Reels tab/player *(default ON)*, Explore page *(default ON)*, Stories *(default OFF)*, Entire app *(default OFF)*
  - **TikTok**: Entire app *(default ON)*, For You feed only *(default OFF)*
  - **YouTube**: Shorts tab/shelves/player *(default ON)*, Home feed recommendations *(default OFF)*, Comments *(default OFF)*
- **"Kinda strict" enforcement**
  - Immediately navigates back and opens the LockIn block screen whenever banked scroll time is `0` (or no unlock pass is active).
  - When you have banked scroll time, activate a short unlock pass (2m, 5m, 10m, or remaining balance) that **only counts down while actively using a blocked feed/app** and can be paused/refunded anytime.
  - Turning off any active block toggle or relaxing strict mode requires waiting out a configurable cooldown timer (default **30s**) and typing a confirmation phrase (default: `"I am choosing to break focus"`).
- **Study-to-earn time bank**
  - Built-in Study Timer (`15`, `25`, `45`, `60` min presets + custom `1–240` min) backed by a foreground service notification so it runs reliably in the background.
  - Configurable study-to-scroll exchange rate (default **5 min study = 1 min scroll**, so 25 min earns 5 min).
  - Persistent Jetpack DataStore storage tracking banked scroll time, today's studied minutes, study streak, active unlock pass state, rules, strict settings, and session history.
  - Canceling an in-progress study session forfeits the unearned credit for that session.

---

## Optional: Build Locally with Android Studio

If you ever want to edit or run the app directly on your computer:
1. Open the unzipped `LockIn` folder in **Android Studio** (Ladybug or newer recommended).
2. Let Gradle sync (uses Gradle **8.9**, AGP **8.7.2**, Kotlin **2.0.21**, JDK **17**, `compileSdk 35`).
3. Connect an Android 8.0+ (API 26+) phone via USB with USB Debugging enabled and click **Run (▶)**.

### Updating Feed Selectors After App Updates
Instagram, TikTok, and YouTube occasionally change their internal resource IDs. All detection heuristics are isolated in:
- `app/src/main/java/com/lockin/app/detector/InstagramDetector.kt`
- `app/src/main/java/com/lockin/app/detector/TikTokDetector.kt`
- `app/src/main/java/com/lockin/app/detector/YouTubeDetector.kt`

Edit the `*_VIEW_IDS`, `*_ID_SUBSTRINGS`, or `*_TAB_LABELS` sets in those files, push/upload the change to GitHub, and GitHub Actions will automatically build a fresh APK for you.
