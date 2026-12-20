# Store screenshots: recreate the demo data

Fills the debug app on an emulator with fictional German demo content (friends with locations
around Vorarlberg, five groups (one a fork of another) with a poll, direct chats, events with tags, everyone's "Über mich"
tags), so store screenshots never show real people or an empty app. Other content of the test account
(other friends, test groups and events) is removed from the local database for the shots.

Tags show hobbies, languages and "Ich suche" for sport partners only, never relationship, gender or
dating (user, 2026-12-03). Exception: Lena has the most a profile can hold (120 tags, every "Ich suche"
entry with 5 links, 10 stars, 200-character notes, relationship and gender) to review the layout with
everything filled; she is in no store shot.

## Automatic (recommended)

1. Start the emulator (developed on the **Pixel 10 Pro** AVD, 1280x2856), install the **debug**
   build and log in with the test-server account `luca`.
2. Run

   ```bash
   python3 storeassets/demo/capture_store_shots.py \
     --web-out ../SchneaggchatV3server/src/main/resources/static/web_images/screens
   ```

   It runs every step below by itself, without any check in between, and writes the 9 raw
   captures to `storeassets/shots/` (clean status bar: 09:41, full battery). `--web-out` also writes
   the 600 px WebP copies the website shows; leave it out if you only need the raw shots.
   `--out DIR` writes the captures somewhere else (e.g. a test run that must not replace the set).
   `--seed-only` only puts the demo data in the app, answer wall included: to test a screen with real-looking content.
3. When done: run it once more with `--restore` (test server, demo mode off), the same as
   `python3 storeassets/demo/app_settings.py server_url=test demo_mode=false --start`. The next sync then
   replaces the demo data.

With a phone connected next to the emulator, add `ANDROID_SERIAL=emulator-5554` in front of each
command, otherwise `adb` refuses to pick a device.

Takes about 3 minutes. Needs `adb`, `sqlite3`, `python3`, ImageMagick 7 (`magick`) and, for
`--web-out`, `cwebp` (`brew install imagemagick webp`).

Limits:
- The map taps (`MAP_TAPS`) and the tap on Mia's marker are screen coordinates for the Pixel 10 Pro
  AVD. On another device size the map (03) and compass (06) shots need new values.
- A tour step for something new (e.g. "Neu: Über mich" in the settings of 3.0.20) is skipped with its
  skip icon ("Tour überspringen") after every tab switch.
- The C-Challenge (07) shows that day's puzzle. If today's puzzle was already solved on this
  account, the screen shows the result instead.

## What the script does (manual steps, if you need them)

The script does steps 1 and 2 without tapping: `app_settings.py` writes both values straight into the app's
settings file on the emulator (debug build only).

1. Developer settings → turn on **Demo-Modus**. This hides the offline and test-server bars, the sync
   indicator in the chat list and the "Entwickler" entry in the settings. Once unlocked, one tap on the
   version text at the bottom of the settings opens the developer settings (the only way in demo mode).
2. Developer settings → change the server URL to the unreachable `http://10.0.2.2:1`. Internet stays
   on, so the map tiles load, but no sync can overwrite the demo data. (Alternative: airplane mode,
   then run `apply_demo_data.sh` without `ONLINE_OK=1`.)
3. Set the emulator's own position to Dornbirn: `adb emu geo fix 9.7435 47.4118 430`. The compass
   distances and the map's own-location dot come from it.
4. Run `ONLINE_OK=1 storeassets/demo/apply_demo_data.sh`. It can be run again; it replaces the previous
   demo rows and restarts the app. `WALL=0` in front leaves out the three open event invites: use it for every
   shot except `09-antwortwand`, otherwise the answer wall covers the lower half of each tab.
5. Pin vanessa's chat (long-press → "Chat anpinnen").
6. Capture, with the status bar in demo mode:
   - `01-chats`: chat list, scrolled to the top
   - `02-chat`: group "Skitour Bödele", poll title near the top, emma's message and reactions below
   - `05-umfrage`: same chat scrolled up, the whole poll with the message above it
   - `04-events`: Events tab (the public demo event that fits one of luca's tags shows "Passt zu dir")
   - `08-tags`: chat list → "Emmi" → her name in the top bar: emma's chat details with her tags
   - `03-karte`: Karte tab from its default view: switch the "Events" chip off (the pins cover the friends there) and on again at the end; tap the friends cluster, tap it again, double-tap
     once more (two clusters, single faces around them)
   - `06-kompass`: tap the "Mia" chip, tap her marker, "Kompass"
   - `07-spiel`: Spiele → C-Challenge, intro dismissed
   - `09-antwortwand`: last, after seeding again without `WALL=0`: chat list with the answer wall. Three cards
     (an open invite with Maybe, an own Maybe that came back because its sign-up deadline is tomorrow, another open
     invite); the last one is cut off, so the shot shows that there is more to scroll. The cards can't be
     answered, that needs a server.

The seeding backs up the untouched database to `.last-backup-database.db` (gitignored).
Logging out or syncing with the real server removes the demo data again.

The store images (captions, phone frame, zoomed boxes) are rendered from these raw shots by
`render_store_images.sh`. Its callout regions are measured for the 1280x2856 Pixel 10 Pro captures.
The captions use Noto Sans ExtraBold; the default path is the Linux one, so on macOS pass the font
file: `FONT=/path/to/NotoSans-ExtraBold.ttf bash storeassets/demo/render_store_images.sh`.

All store PNGs (raw shots, rendered store images, icons, feature graphic) are gitignored and live only
on the machine that made them; rerun the capture and render steps to get them on another device.

## Files

| File | What it is |
|---|---|
| `capture_store_shots.py` | Runs all steps above unattended and captures the raw shots (optionally website copies) |
| `app_settings.py` | Prints or changes the app's saved settings on the emulator (server URL, demo mode, ...) without the UI |
| `apply_demo_data.sh` | Pulls the DB, seeds it, pushes the DB and the profile/group pictures back, then restarts the app |
| `seed_demo_data.py` | All demo content: names, positions, messages, poll, events. Times are relative to "now"; the first three events fit the current month (no barbecue at the lake in November), nine more follow later so the list scrolls, and `INVITES` holds the three unanswered ones for the answer wall. Every event has a location in a real place around Vorarlberg, at least ~1 km from every friend, so event markers never sit on the friends cluster the script taps on the map. `MAP_EVENTS` adds one event per look of the event pin (running, in a few hours, tomorrow, Maybe, not interested, not joined) inside the map shot. Written for Room schema v115 and stops on any other: update the inserts, then raise `SCHEMA`. It also stops when a tag is not in the synced catalog |
| `render_store_images.sh` | Renders the store images from `storeassets/shots/` |
| `avatars/` | AI-generated faces (not real people), one per demo user, named like the user |
| `../shots/` | The raw captures (1280x2856), kept in git for reuse |
