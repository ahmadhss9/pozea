# POZEA

Build with Android Studio, SDK 37, JDK 25 and `gradlew.bat assembleDebug`. Android 10 or newer.

Choose + Gallery to import a private JPEG copy (up to 1440 px). Saved → New collection accepts a custom name. Open a photo and tick any number of collections. Removing a collection keeps the photos. Removing an offline copy removes the photo from all collections and leaves the gallery original intact. The local library is shared by users of this Android profile.

Use this pose opens system overlay settings if necessary. Grant display over other apps and tap again. Drag ◎ to move, tap to expand or collapse, and choose Stickman to run bundled ML Kit once per image. The foreground notification closes the service. Some apps suppress overlays and high opacity can block touches. Lower opacity or hide the guide to access camera controls.

## Online setup

Register an Android OAuth client for com.pozea.app and the signing certificate, and a Google web client for ID tokens. Set GOOGLE_CLIENT_ID (web client ID) and POSE_FEED (HTTPS base URL) in user Gradle properties before building.

Run npm install and npm start in server with Node 22 behind an HTTPS reverse proxy to localhost port 8080. Set GOOGLE_CLIENT_ID to the same audience. Set BOARD_ID and PINTEREST_TOKEN on the server only, using a Pinterest board authorized for boards:read and pins:read. Renew the token before expiry. Keep authorization headers out of logs.

The first 50 board entries supply previews and links. For photos you have permission to distribute offline, put independently licensed JPEGs in server/licensed/<pin-id>.jpg and list their comma-separated IDs in OFFLINE_IDS. Only these show Like. Keep images under 12 MB. Users sign in with Google for the shared board. Personal Pinterest accounts are outside this flow.

Pending production deployment, live provider testing, multi-person selection, angles, advanced category filtering and settings. Storage currently uses files and SharedPreferences. No background sync.
