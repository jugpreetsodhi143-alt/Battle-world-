# BATTLE MODE

An Android aim-assist developer lab for testing targeting logic in a standalone simulation and, later, in a game you own or control.

## Current build
- Select Head, Neck, Body, or Foot.
- Adjust simulated aim strength from 1 to 10.
- Run a visual crosshair movement demo.
- No special permissions, overlays, accessibility services, game injection, or protected game-memory access.

## Important limitation
The current demo is self-contained. It does not control BGMI or any other third-party game. BGMI compatibility can be checked separately, but automatic aiming or anti-cheat bypass for BGMI is not included.

## Build
Run gradle assembleDebug. The APK is created at app/build/outputs/apk/debug/app-debug.apk.
