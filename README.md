# Location Share

An Android app with real accounts and private groups: sign up with an email +
password, create a group (or join one with a code/link a friend sent you),
tap "Start Sharing," and only the people in your group see your marker on the
map (and you see theirs). Built with Kotlin + OpenStreetMap (no API key
needed) + Firebase Authentication + Firebase Realtime Database.

**Privacy note:** locations are scoped to a group, and only signed-in members
of that group can read or write its data (see the database rules below —
you must apply them, they aren't automatic). Group codes are long and
random, so guessing one is impractical, but treat the code/link like you
would a house key: only share it with people you actually want in the group.

## Step 1 — Create a free Firebase project (one-time, ~3 minutes)

1. Go to https://console.firebase.google.com and create a new project (any name).
2. Click **Add app → Android**. For the package name enter exactly:
   `com.example.locationshare`
3. Download the `google-services.json` file it gives you.
4. Put that file in this project at `app/google-services.json`
   (same folder as `app/build.gradle`).
5. In the Firebase console, go to **Build → Authentication → Get started**,
   then enable the **Email/Password** sign-in provider.
6. Go to **Build → Realtime Database → Create Database**. Start in test mode,
   then immediately apply the rules below (test mode alone is not private).

## Step 2 — Build the APK

### Option A: GitHub Actions (recommended, no local setup)
1. Create a new GitHub repo and push this whole folder to it (including the
   `google-services.json` you just added, and the `.github` folder).
2. Go to the repo's **Actions** tab — a build should start automatically.
3. When it finishes, open the run and download the `LocationShare-debug-apk`
   artifact. Unzip it to get `app-debug.apk`.
4. Send that APK to your friend's phone (e.g. via a messaging app) and both
   install it. Android will warn about "unknown sources" — that's expected
   for an APK not from the Play Store.

### Option B: Termux (build directly on an Android phone)
```
pkg update && pkg install openjdk-17 gradle git
git clone <your repo url>
cd LocationShare
gradle assembleDebug
```
The APK will be at `app/build/outputs/apk/debug/app-debug.apk`. Termux builds
of Android apps can be finicky depending on your device — if it fails, GitHub
Actions is more reliable.

## Lock down the database (do this — it's required for privacy)

In the Firebase console, go to **Realtime Database → Rules** and paste this.
It means: you must be signed in, and you can only read a group's data if
you're already listed as one of its members; anyone signed in can join a
group (add themselves as a member) since that's how joining by code works.

```json
{
  "rules": {
    "groups": {
      "$groupCode": {
        ".read": "auth != null && data.child('members').child(auth.uid).exists()",
        "members": {
          "$uid": {
            ".write": "auth != null && auth.uid === $uid"
          }
        },
        "locations": {
          "$uid": {
            ".write": "auth != null && auth.uid === $uid && root.child('groups').child($groupCode).child('members').child(auth.uid).exists()"
          }
        }
      }
    }
  }
}
```

Note: because joining just requires writing your own member entry, entering a
code that doesn't already belong to a group silently creates a brand-new
(empty) group with that code, instead of showing an error. Long random codes
make that a non-issue in practice — just double check the code your friend
sends you.

## How invites work

Tap **Invite** on the map screen to share a message containing the group
code and a `locationshare://join?code=XXXX` link. If the recipient already
has the app installed, tapping the link opens it straight to the join
screen with the code pre-filled; otherwise they can install the app and type
the code in manually.

## What's not included (possible next steps)

- Background tracking while the app is closed (currently only tracks while
  the app is open; would need a foreground service + notification)
- Push notifications when a friend gets close
- Leaving a group / removing a member
- Belonging to more than one group at once
