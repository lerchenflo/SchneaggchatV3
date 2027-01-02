# Files, view once and quick snap (`chat-35`, `chat-29`, `chat-41`)

Status: app side built 2027-01-02 on branch `files-view-once` (files are on `main` already), not tried on a device or against the server yet. Approved 2026-12-31. It replaces the old draft `docs/view-once-messages-plan.md` (deleted, see git history).

## Basics
- Files are built completely first, then view once.
- View once works for files too (user, 2027-01-02; replaces the earlier "not for files"). Off by default, like for everything except a quick snap.
- Upload limit: 250 MB per account in 24 hours for files, pictures and voice together. The server also refuses uploads when its disk is nearly full.
- Own branch `files-view-once` in both repos. `main` comes in regularly, merge before the release.

## Files
- The "+" menu gets "File": all types, up to 25 MB, several at once, caption possible. Every file is its own message.
- Before sending it says "Can be downloaded for 5 days". After sending there is no more note about it.
- Every phone and computer downloads the file by itself, also on mobile data. A tap opens it in another app, "Save" puts it into Downloads (iPhone: Files), "Share" passes it on.
- The server deletes it after 5 days, the phone keeps it. Whoever was offline longer sees "No longer available".
- A tap opens every file at once, programs (apk, exe, ...) too, without a warning (user, 2027-01-01). Android: no permission to install an apk from the app (user), it has to be saved first. The bubble always shows the real ending. Save and Share are in the long press menu.

## View once: pictures, voice, text, files
- One "1" button in the input bar for all of them. It appears once there is something to send, off again after each send.
- Not opened: blue box "Photo, tap to view" (mockup A), nothing shines through.
- Opening needs a connection, the server notes it first. The picture is gone when you close it, text and voice when you leave the chat. "Photo · opened" stays.
- Pictures, voice messages and files are never loaded before the tap, and a text or caption is not stored (user, 2027-01-02): nothing unopened is on the phone or in its backup. The text comes with the answer of the open call.
- Unopened messages are emptied on the phone after leaving the group, else after 6 days.
- Files: closed bubble "File, tap to save". The tap loads the file, then opens it on the server, then saves it; it stays usable until the chat is left (user, 2027-01-02). Load first, open second: a broken download must not use up the one time.
- The sender sees "not opened yet", in groups "2 of 5 opened".
- Deleted on the server 1 hour after the last person opened it, or after 5 days if somebody never does. Then it is gone from all phones too.
- Never shown in pushes, chat list, search, gallery, shared content or reply quotes. No Copy after closing.

## Quick snap
- Setting under Appearance, off by default, synced (`quickSnap`). Then a camera button shows inside the chat, on phones only. It opens the phone's camera, always for this one chat, no mass snaps.
- The screen after the photo: "T" button and pen (a tap on the photo writes there too), no caption (user, 2027-01-02), Save (full quality, never by itself), Send. The round "1" is on by default and can be turned off per photo, then it goes out as a normal picture.
- **Texts and drawings are stored in the image file itself** (user, 2027-01-02), as XMP metadata of the JPEG, and drawn on top when it is shown. The sent picture stays clean, a button in the viewer hides them. No field in the message, the server stores the file byte for byte and knows nothing about it.
- The texts are also in the normal description field of the photo, so other programs find them in a search.
- Format and limits: `PictureLayer` in `utilities/media/PictureLayer.kt` (20 texts of 100 characters, 200 lines, 4000 numbers; the metadata block must stay below 64 KB). Only JPEG, so only photos of the quick snap get the tools (`chat-50`).
- Whoever makes a smaller copy of such a picture must keep its metadata.
- **Saved as shown** (user, 2027-01-02): a copy for the gallery (viewer, quick snap, received pictures) has the texts and drawings painted into the pixels when they are shown, and is clean when they were hidden. They stay in the metadata both times, with `painted` or `hidden` set, so the app never draws them on that file again.
- A file with unpainted ones that is picked for sending has an eye button in the preview (hidden at first if saved hidden). Off: they are removed from the sent copy, metadata too (user, 2027-01-02).

## Contract with the server (agreed with its session, 2026-12-31)
Files:
- `POST /messages/send/file`, multipart: part `file` (file name in UTF-8 and Content-Type on the part) and part `request` with `messageId` (null), `chatId`, `msgType` "FILE", `content` (caption or "", at most 10000), `answerId`, `clientMessageId`. Answer: the message.
- Message: `file` with `name`, `size`, `mimeType`, else null. It stays when `mediaExpired` is true, so name and size can still be shown. The server cleans the name. `mimeType` is only what the sender claims, the app goes by the ending of the name.
- `GET /messages/files/{id}`: always a download (`application/octet-stream`) with Content-Length for the progress. 410 expired, 404 unknown or not visible, 403 `CHAT_NOT_MEMBER`, 400 not a file message.
- The caption can be edited with `POST /messages/edit`, like an image caption.
- Deleted by the nightly run after 5 days, so in practice after 5 to 6.
- Push of a new message: `content` is the text or caption, else the poll's title, else the file's name, else "" (user, 2027-01-01: reuse existing fields, so no `fileName`). `messageType` "FILE" does not say which of them it is, so never store it as the caption. Reactions stay as they are.

Errors (also for pictures and voice):
- Too big: 413. Empty file: 400, so check it before sending.
- 509: daily limit, 250 MB in 24 hours. 429 is only the normal rate limit.
- 507: server disk nearly full.
- The status code alone says what happened (user, 2027-01-01). After 507 and 509 the message stays in the chat as not sent, a popup says why, and the app tries it again 24 hours later; also for pictures and voice. Messages after it go on. A retry with the same `clientMessageId` is never counted twice.

View once:
- `viewOnce` (default false) in the text, image, audio and file requests and in the message. Always false for polls.
- `openedAt` (epoch ms, null = not opened) on the reader.
- `POST /messages/open` with `messageId`. Answer: the message with its text or caption; repeating it changes nothing. 400 own message, or neither view once nor a voice message; 410 already deleted, 404 / 403 as above. Normal voice messages use the same call for "heard".
- Editing is refused with 400 once somebody opened it.
- Deleted 1 hour after everybody opened it, else after 5 days. Who joined the chat after it was sent is not waited for.
- 1 hour after the own `openedAt` that person gets nothing of it any more (user, 2027-01-02): picture, voice and file answer 410, text and caption are "" in every answer. `mediaExpired` stays false until the real deletion, no new version, no push. Before that everything can be repeated. Sender and who has not opened it are not affected. `file` (name, size) stays, also after the deletion.
- **Keep a picture** (user, 2027-01-02): `POST /messages/keep` with `messageId` makes an opened view-once picture a normal one for everybody: `viewOnce` false, new version, through socket and sync, no push. Only pictures. Repeating it: 200. 400 own message, not opened, or no view-once picture; 404 / 403 as above; 410 deleted, or the own `openedAt` is over 1 hour ago. Kept = picture, `viewOnce` false, at least one reader with `openedAt`.
- App: the opened picture has only "Keep in chat" (no gallery save, so nobody saves unnoticed), always with a question first. The sender sees "Kept by Bob", in a group "Kept in the chat"; there is no note before sending.
- After the deletion: empty `content`, `mediaExpired` true, new version. This also happens to TEXT, so `mediaExpired` is not only about pictures and voice.
- Push: empty `content` and `viewOnce` "true", so the phone can write "Photo, view once". The iPhone has its own tables for these texts (`NotificationStrings.swift`).

Decided since (2027-01-01):
- The app stores only name and size of a file, the name's ending tells the type. Picture, voice and file share `mediaPath`, caption is `content`.
- One rule for the one-line preview everywhere: caption, poll title or file name, the type word only without one (`Message.previewText`).
- The server keeps at least 5 GB of its disk free. Deleting a message does not give its bytes back to the daily limit.

## Steps: files (all done in the app and on the server)
1. **App:** an unknown message type shows "Please update the app" instead of stopping the sync, so later types never cause this again.
2. **Server:** send and load files, deletion after 5 days and with the message or chat, API test. 25 MB per file, 30 MB per request. Own Docker volume and a line in `server_docker/backup.sh`, else a server update deletes all files.
3. **Server:** daily limit and disk stop for files, pictures and voice, API test. Solves point S4 of the security review for uploads.
4. **App, data:** file fields plus `viewOnce` and `openedAt`, one database migration 116 → 117 for both with its test, mappers.
5. **App, sending and loading:** next to the voice functions in `OfflineFirstMessageRepository.kt`; offline queue, automatic download, sweep of stray files, longer time limit (today 30 seconds).
6. **App, platforms:** pick, open, save and share files on Android, iPhone and desktop. Own small picker, no new library.
7. **App, sending screen:** "File" in `AddMediaMenu.kt`, preview with the 5-day note, size check before the upload.
8. **App, file bubble:** icon, name, size, progress, "No longer available".
9. **App, everywhere else:** chat list, quote, search, pushes on Android and iPhone, "Files" in shared content. Then you test files on your devices.

## Steps: view once (all done in the app and on the server)
10. **Server:** flag, open call, deletion after 1 hour or 5 days (own run every few minutes, today's runs once a night), no content in pushes, API test.
11. **App, sending:** `viewOnce` for text, picture and voice, "1" button.
12. **App, bubble:** blue box, open, vanish, "opened", also after a crash or on a second device.
13. **App, hide it everywhere:** pushes on Android and iPhone, chat list, quote, search, gallery, shared content.
14. **Finish:** texts en/de/it, changelog, tour step for sending files (at the "+" button, shown once to everybody). No step for the "1" button, people know it from other apps (user, 2027-01-02).
15. **Quick snap** and view once for files (user, 2027-01-02).

Left: Vori texts, device tests, merge of the branch.

## Not in this change
- Own to-dos: voice keeps playing (`chat-39`), expiry date (`chat-42`).
- Also not: in groups "only the first one can open it", a push to the sender when it is opened, a timer, sharing files into the app from other apps, PDF preview, playing videos, screenshot protection.

## Easy to get wrong
- **Apps up to 3.1.2 and the current beta get no new messages at all** once somebody sends them a file, until they update. You accepted this. Stores don't update everybody on the same day, so warn users and testers before the first file.
- 25 MB must not sit in memory several times, on phone and server: read and write in pieces, unlike pictures today.
- A retried send must not count twice against the daily limit.
- People who left the group no longer count for "opened by everybody".
- Release order: server first, then the app.

## Done when
- A 25 MB file goes Android → iPhone → desktop and opens on each, also when sent offline. 26 MB is refused before the upload.
- After 5 days the file is gone from the server and still opens on the phones.
- Upload number 11 of 25 MB on one day gets the limit message, and text messages still go through.
- Picture, voice and text as view once: opened once, gone on both own devices, gone from the server after about an hour.
- Somebody outside the chat can neither load nor open anything.
