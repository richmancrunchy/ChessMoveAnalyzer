# Chess Move Analyzer — Android overlay prototype

This is **Stage 1**: a floating bubble and panel. It does not yet read Chess.com or classify moves.

## Build without a PC (GitHub Actions)
1. Create a GitHub repository from this project (upload the ZIP contents, not the ZIP itself).
2. Open the repository's **Actions** tab.
3. Select **Build Android APK** and tap **Run workflow** (or push to `main`).
4. Open the completed workflow run, find **Artifacts**, and download `ChessMoveAnalyzer-debug`.
5. Extract the APK on your Android phone and install it. Android may ask you to allow installs from that browser/file manager.

## First launch
1. Open Chess Move Analyzer.
2. Tap **Start Floating Panel**.
3. Allow **Display over other apps**.
4. Return to the app. The floating pawn bubble should appear.
5. Tap it to open the panel. Drag the bubble to move it.

## Current limitations
- No screen capture, board recognition, move history, or engine evaluation yet.
- The ON/OFF switch currently controls the prototype UI state only.
- The overlay service uses Android's special-use foreground-service type. Some Android vendors may show an additional permission or battery-management prompt.
- This is a sideloadable debug build, not a Play Store release.

## Next stage
Add explicit screen-capture consent, detect the chessboard and moves from captured frames, then evaluate completed moves with a chess engine. The analyzer should only classify moves already played and must not provide move suggestions during live play.
