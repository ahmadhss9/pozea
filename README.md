<p align="center"><img src="docs/icon.svg" width="108" alt="POZEA posing icon"></p>
<h1 align="center">POZEA</h1>
<p align="center">Pick a pose. Float the guide over your camera. Take the shot.</p>

<p align="center"><img src="docs/collections.png" width="280" alt="POZEA built-in collections on Android"></p>

## Offline library

Open **Collections → Built-in** for 288 poses. Choose Everyday (73), Portrait (80), Duo (55) or Glamour (80), then filter by category. Select an angle and tap **Use this angle** to float it above a camera, or **Add to my collections** to save a private copy. Home is reserved for a later update.

The [OpenSegra catalog](https://github.com/opensegra/ai-library/tree/22ba148db7e7714920b08fecd9b33aa564881915) provides 1,439 original 2D WebP views. 287 poses have front, above, below, side and diagonal views. P-GL-018 has four views because the source omits Below. No 3D model or generated replacement is bundled. See the [included notice](app/src/main/assets/NOTICE.txt). The catalog includes mature poses.

## Photo guide

Choose **Collections → Add image** to save a private copy of a reference photo, up to 1440 pixels on its longest side. Open it from All photos and tap **Use this pose**. Grant display over other apps in Android settings, return and tap again.

The image floats at 25% opacity. Tap the floating photo icon to adjust opacity from 10% to 100%, hide, show or close. Use − and + to resize the photo from 15% to 100% of the available fit. Left and Right rotate it by 90°. Choose Move photo, drag the image and tap Done moving. Collapsing the controls also ends Move mode. Drag the icon separately to reposition the controls. Settings saves the same opacity. The foreground notification also closes it. Some camera and privacy-sensitive apps block overlays.

A photo can belong to several named collections. Deleting a collection keeps its photos. Removing a saved copy leaves the original untouched.

## Build

Use Android Studio, SDK 37 and JDK 25. Run `gradlew.bat assembleDebug`. Minimum Android version is 10. Gallery imports and Saved work without network access.

The Android app requires no internet permission or sign-in. Assets are already included. To reimport, clone OpenSegra AI Library into build/opensegra and run `node tools/import-poses.cjs` from the project root.

## Separate Pixabay experiment

The optional Node 22 server is not used by the APK. Set PIXABAY_KEY on the server and run `node server/feed.mjs` locally. GET /search?q=friends returns temporary photo previews with source links. Run `node --test server/search.test.mjs` for the mock test. Before public deployment add durable 24-hour caching, request limits and visible attribution following [Pixabay API requirements](https://pixabay.com/api/docs/).
