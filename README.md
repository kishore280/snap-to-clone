# snap-forward

Offers every snap that the main Snapchat saves to the Dual Apps clone of Snapchat.

1. Snapchat saves a snap to `DCIM/Snapchat/` (Snapchat's Save Button must be on Camera Roll, and you press it).
2. A foreground service sees the new file in the media store and posts a "Snap saved" notification.
3. The notification opens the share sheet. "Snapchat (2)" is the clone (Android user 999).
4. The clone opens the file in its editor. You press Send to, pick the contact and send.

The quiet "Watching for snaps" notification is the service itself. Its Stop button stops it.

## Install

Download `snap-to-clone-1.0.0.apk` from the latest release and open it on the phone (Android 14+).

## Build and install

Needs Android 14 or newer (`minSdk 34`).

```bash
export JAVA_HOME="C:/Program Files/Eclipse Adoptium/jdk-17.0.15.6-hotspot"
./gradlew assembleDebug
adb install --user 0 -r app/build/outputs/apk/debug/app-debug.apk
```

Open the app and press **Start watching**. It asks for photo, video and notification access.
The service is not exported, so only the app can start it (not `adb`).

## Facts that cost time to find

- Filter by folder, not by `owner_package_name`: Android hides other apps' owners from a query, so the result is empty.
- A JobScheduler content trigger missed Snapchat's saves. A `ContentObserver` in a foreground service does not.
- `file://` paths are refused by Snapchat ("You can only share images and videos"). Use the `content://` address.
- No intent extra, flag or link skips the editor (checked in the decompiled share-in entry point).

## Files

- `Snaps.kt`: finds Snapchat files newer than the saved mark.
- `Offer.kt`: the "Snap saved" notification and its share intent.
- `WatchService.kt`: the foreground service, its quiet notification, the boot receiver.
- `MainActivity.kt`: Start and Stop, and the permissions.

## Release build

Put `keystore.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) in the project root. It is not in git.
Then run `./gradlew assembleRelease`. Without that file, the release build is unsigned.
