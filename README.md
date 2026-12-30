<p align="center"><img src="docs/icon.svg" width="108" alt="POZEA posing icon"></p>
<h1 align="center">POZEA</h1>
<p align="center">Pick a pose. Float the guide over your camera. Take the shot.</p>

## Photo guide

Choose **+ Gallery** to save a private copy of a reference photo, up to 1440 pixels on its longest side. Open it from Saved and tap **Use this pose**. Grant display over other apps in Android settings, return and tap again.

The image floats at 25% opacity. Tap the floating photo icon to adjust opacity from 10% to 100%, hide, show or close. Drag the icon to reposition. Settings saves the same opacity. The foreground notification also closes it. Some camera and privacy-sensitive apps block overlays.

A photo can belong to several named collections. Deleting a collection keeps its photos. Removing a saved copy leaves the original untouched.

## Build

Use Android Studio, SDK 37 and JDK 25. Run `gradlew.bat assembleDebug`. Minimum Android version is 10. Gallery imports and Saved work without network access.

## Online setup

Register an Android OAuth client for com.pozea.app and the signing certificate, and a Google web client for ID tokens. Set GOOGLE_CLIENT_ID (web client ID) and POSE_FEED (HTTPS base URL) in user Gradle properties before building.

Run npm install and npm start in server with Node 22 behind an HTTPS reverse proxy to localhost port 8080. Set GOOGLE_CLIENT_ID to the same audience. Set BOARD_ID and PINTEREST_TOKEN on the server only, using a Pinterest board authorized for boards:read and pins:read. Renew the token before expiry. Keep authorization headers out of logs.

The initial feed shows up to 50 board entries. Search adds "pose" to the query and calls the [Pinterest account search endpoint](https://developers.pinterest.com/docs/api/v5/search_user_pins-list/). Results depend on the authorized Pinterest account. Run `node --test server/search.test.mjs` for query tests. For photos you have permission to distribute offline, put independently licensed JPEGs in server/licensed/<pin-id>.jpg and list their comma-separated IDs in OFFLINE_IDS. Only these show Like. Keep images under 12 MB. Users sign in with Google for the shared board. Personal Pinterest accounts are outside this flow.

Home opens Pinterest in an embedded browser and adds pose to search queries. Pinterest controls website availability and sign-in. Only permitted direct image downloads offered to the browser are supported. External downloads and link-only shares cannot be imported automatically. Use the + button or share an image file to POZEA, then choose a collection or create one. The optional native API feed requires the configured service. Google sign-in authenticates access to POZEA. The Pinterest board uses separate server credentials.
