<p align="center"><img src="docs/icon.svg" width="108" alt="POZEA posing icon"></p>
<h1 align="center">POZEA</h1>
<p align="center">Pick a pose. Float the guide over your camera. Take the shot.</p>

<p align="center"><a href="https://github.com/ahmadhss9/pozea/releases/download/v0.1.0/POZEA-v0.1.0.apk"><strong>Download POZEA v0.1.0 for Android</strong></a> · Android 10+ · 19 MB</p>

## Your photos

POZEA opens on **Collections → All**. Follow the welcome guide to link a photo folder. Look under Pictures for Pins or Pin, or select the actual folder your phone uses. Choose **Use this folder** to grant read access. You can skip this and use individual photo imports.

All lists images directly inside the linked folder and refreshes when you return to the app. Tap Refresh to rescan. Opening a folder photo saves a private copy for offline use. Organize it into one or more albums. Changing or disconnecting the folder in Settings leaves saved copies and the originals intact. Reopen the welcome guide from **Settings → How POZEA works**.

## Photo guide

Choose **Collections → Add image** to save a private copy of a reference photo, up to 1440 pixels on its longest side. Open it from All photos and tap **Use this pose**. Grant display over other apps in Android settings, return and tap again.

The image floats at 25% opacity. Tap the floating photo icon to adjust opacity from 10% to 100%, hide, show or close. Use − and + to resize the photo from 15% to 100% of the available fit. Left and Right rotate it by 90°. Choose Move photo, drag the image and tap Done moving. Collapsing the controls also ends Move mode. Drag the icon separately to reposition the controls. Settings saves the same opacity. The foreground notification also closes it. Some camera and privacy-sensitive apps block overlays.

A photo can belong to several named collections. Deleting a collection keeps its photos. Removing a saved copy leaves the original untouched.

## Build

Use Android Studio, SDK 37 and JDK 25. Run `gradlew.bat assembleDebug`. Minimum Android version is 10. Gallery imports and Saved work without network access.

The Android app requires no internet permission or sign-in. No bundled reference images are included.

## Separate Pixabay experiment

The optional Node 22 server is not used by the APK. Set PIXABAY_KEY on the server and run `node server/feed.mjs` locally. GET /search?q=friends returns temporary photo previews with source links. Run `node --test server/search.test.mjs` for the mock test. Before public deployment add durable 24-hour caching, request limits and visible attribution following [Pixabay API requirements](https://pixabay.com/api/docs/).
