# Minutewise

Plan every hour, track where every minute goes, protect your focus, cap passive scrolling and make room for rest.

```
www/        the app itself (HTML/JS, works offline, data stays on the phone)
android/    Android app project that wraps www/ and adds real notifications
.github/    a workflow that builds the Android APK for you on GitHub
```

## What it does

- **Now**: a 24-hour ring of today, coloured by what every minute went to, with the current activity's timer in the centre. One tap switches activity.
- **Seven kinds of time**: High-impact, Shallow work, Rest, Wellbeing, Essentials, Sleep, Passive drain. You can rename activities and add your own.
- **Drain guard**: starting a passive activity (scrolling, bingeing) asks *"Is this for your wellbeing?"*. Yes: it's logged as wellbeing with a time cap (15–60 min) and you're reminded when it's up. No: you get better options (10 minutes on your top task, a walk, breathing, a lie-down), or you log it honestly as drain.
- **Focus blocks**: a full-screen timer for a task, then a prompt to take a break.
- **Rest nudges**: a reminder after 90 minutes of continuous work (you can change this), and a warning when rest is behind target or drain is over its limit.
- **Day**: 24 hour bars showing every minute, with untracked gaps hatched. Tap an hour to fill or fix it.
- **Plan**: time-block your day, or start from an ideal-day template built around your wake and bed times. Plan and actual sit side by side, with a "% of plan followed" score.
- **Tasks**: a Top 3, impact levels, estimates against time spent, and ▶ to focus.
- **Stats**: a day score, where the day went, and the last 7 days with written insights (when you drift, your best focus hour, rest shortfalls).
- **Hourly check-in** on the hour (quiet while you sleep in the Android app), plus backup and restore.

The app opens with a **sample week** so you can see how it works. Press **Start fresh** on the Now screen to clear it.

---

## Option 1: Build the Android APK on GitHub (no software to install)

1. Create a free account at github.com and make a **new repository** (it can be private).
2. On the repository page choose **Add file → Upload files** and drag in the `www` and `android` folders and `README.md`. Commit.
3. Hidden folders often don't upload, so add the workflow by hand: **Add file → Create new file**, name it `.github/workflows/build-android.yml`, paste the contents of that file from this zip, and commit.
4. Open the **Actions** tab. The *Build Android app* run starts by itself (or press **Run workflow**). It takes about 3–5 minutes.
5. Open the finished run and download **Minutewise-APK** under *Artifacts*. Unzip it to get `app-debug.apk`.
6. Copy `app-debug.apk` to your phone (Google Drive, email or USB), tap it, allow *Install unknown apps* for that app, and install.
7. Open Minutewise and allow notifications.

## Option 2: Android Studio

1. Install Android Studio and choose **Open** on the `android` folder.
2. Let Gradle sync (it downloads what it needs).
3. Plug in your phone with USB debugging on and press **Run ▶**, or use **Build → Build APK(s)**.

If you change anything in `www/`, copy it into `android/app/src/main/assets/www/` before building. The GitHub workflow does this for you.

## Option 3: Install as a web app (PWA)

Host the `www` folder on any HTTPS host, for example by dragging it onto Netlify Drop (app.netlify.com/drop) or using GitHub Pages. Open the link in Chrome on Android, then tap **⋮ → Install app**. It works offline. In this version, reminders only fire while the app is open.

## Publishing on Google Play

1. Create a signing key once and keep it safe (if you lose it, you can't update the app):
   `keytool -genkey -v -keystore release.jks -alias minutewise -keyalg RSA -keysize 2048 -validity 10000`
2. In your GitHub repository go to **Settings → Secrets and variables → Actions** and add:
   `KEYSTORE_BASE64` (the output of `base64 -w0 release.jks`), `KEYSTORE_PASSWORD`, `KEY_ALIAS` (minutewise) and `KEY_PASSWORD`.
3. The workflow then also produces **Minutewise-release**, containing `app-release.aab` for the Play Console.
4. Open a Google Play developer account (one-time fee) and create the app. Upload the `.aab` and fill in the store listing and the privacy form (the app collects no data; everything stays on the device). Check Google's current testing rules for new personal accounts before you aim for production.
5. Before publishing, change `applicationId` in `android/app/build.gradle` to something unique, such as `com.yourname.minutewise`.

## Notes

- Your data is stored on the device in the app's local storage. Use **Settings → Copy backup** now and then.
- On Android 12 and later, exact timing for focus and break alarms needs *Alarms & reminders* permission (Settings → Apps → Minutewise). Without it, reminders can arrive a few minutes late.
- Fonts load from Google Fonts when you're online. Offline, the app falls back to the system font.
