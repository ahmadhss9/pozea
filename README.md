<p align="center"><img src="docs/icon.svg" width="108" alt="POZEA posing icon"></p>
<h1 align="center">POZEA</h1>
<p align="center">Pick a pose. Float the guide over your camera. Take the shot.</p>

## Photo guide

Choose **Collections → Add image** to save a private copy of a reference photo, up to 1440 pixels on its longest side. Open it from All photos and tap **Use this pose**. Grant display over other apps in Android settings, return and tap again.

The image floats at 25% opacity. Tap the floating photo icon to adjust opacity from 10% to 100%, hide, show or close. Use − and + to resize the photo from 15% to 100% of the available fit. Left and Right rotate it by 90°. Choose Move photo, drag the image and tap Done moving. Collapsing the controls also ends Move mode. Drag the icon separately to reposition the controls. Settings saves the same opacity. The foreground notification also closes it. Some camera and privacy-sensitive apps block overlays.

A photo can belong to several named collections. Deleting a collection keeps its photos. Removing a saved copy leaves the original untouched.

## Build

Use Android Studio, SDK 37 and JDK 25. Run `gradlew.bat assembleDebug`. Minimum Android version is 10. Gallery imports and Saved work without network access.

## Guest browsing

POZEA requires no account, API key or backend. Home shows local photos first. Pinterest loads only after an explicit search or browse action. Pinterest determines which Pins guests can browse and may request sign-in. This app does not bypass those limits. The embedded website may store first-party cookies.

Use Collections → Add image or share a permitted image file to POZEA. A shared link alone does not include the image. Photos, collections and the floating guide work offline.
