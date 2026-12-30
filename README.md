<p align="center"><img src="docs/icon.svg" width="108" alt="POZEA posing icon"></p>
<h1 align="center">POZEA</h1>
<p align="center">Pick a pose. Float the guide over your camera. Take the shot.</p>

## Photo guide

Choose **Collections → Add image** to save a private copy of a reference photo, up to 1440 pixels on its longest side. Open it from All photos and tap **Use this pose**. Grant display over other apps in Android settings, return and tap again.

The image floats at 25% opacity. Tap the floating photo icon to adjust opacity from 10% to 100%, hide, show or close. Use − and + to resize the photo from 15% to 100% of the available fit. Left and Right rotate it by 90°. Choose Move photo, drag the image and tap Done moving. Collapsing the controls also ends Move mode. Drag the icon separately to reposition the controls. Settings saves the same opacity. The foreground notification also closes it. Some camera and privacy-sensitive apps block overlays.

A photo can belong to several named collections. Deleting a collection keeps its photos. Removing a saved copy leaves the original untouched.

## Build

Use Android Studio, SDK 37 and JDK 25. Run `gradlew.bat assembleDebug`. Minimum Android version is 10. Gallery imports and Saved work without network access.

## Pinterest login

Tap **Log in** on Home. Enter your Pinterest email address and Pinterest password on Pinterest's own page. A Gmail address works if it is linked to the Pinterest account. Never enter your Google password into the Pinterest password field.

The embedded browser keeps Pinterest login, browsing and search together. POZEA does not launch links in other apps. Google OAuth does not support this embedded browser. For a Google-only Pinterest account, use Pinterest's password recovery flow to set a Pinterest password. Email verification or account recovery may require access to your inbox.

Pinterest controls session expiry and website availability. Use Collections → Add image to import a permitted photo. Link-only shares cannot be imported.
