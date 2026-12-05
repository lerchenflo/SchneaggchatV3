# Group Invite Links Plan

Paths: client `C/` = `composeApp/src/commonMain/kotlin/org/lerchenflo/schneaggchatv3mp/`, server `S/` = `SchneaggchatV3server/src/main/kotlin/com/lerchenflo/schneaggchatv3server/`. Checked against the code base 2026-12-05 (chat 2b: groups are GROUP chats in `chats`, endpoints under `/chats/*`).

**Status**: proposal, not decided. Start after chat 2b is finished. Bigger than the fork (`group-fork-plan.md`): deep links do not exist yet on any platform.

**Goal**: group admins create a link; anyone with the link joins the group without the friend rule.

No longer part of this plan: fork integration (`onlyFromGroupId`). Forks add the parent's members directly (user, 2026-12-05).

---

## 1. Fits the code base: what already exists, what is new

| Topic | Today | Consequence |
|---|---|---|
| Who may add members | `Chat.canAddMembers(userId)` (`C/chat/domain/Chat.kt`): admins, everyone while `membersCanAdd` is on; server `ChatService.changeMembers` same rule + `requireFriend` | Links: **admins only** create and revoke (user, 2026-12-05), independent of `membersCanAdd`. A link works only while its creator is still an admin of the group (left / removed / admin revoked -> link dead). |
| Adding a member | `ChatService.addMember` (`S/chat/ChatService.kt:601`, under `ChatLocks`, colors, `membershipVersion`, `onSharedGroupChanged`) | Join reuses it; no new add code. |
| Event chats | Joined through the event (cap `maxMembers`, invite lists, "going") | **Links allowed in event chats** (user, 2026-12-05). Admins make links, so a link join is like an admin add: chat member, the event's member cap applies (`addMember(maxMembers)`). Open: whether the joiner also joins the event ("going"). |
| History | `historyVisibility` fixed at create; new groups `SINCE_JOIN`, **migrated groups `FULL`** | No extra rule for links (user, 2026-12-05): the joiner sees what the group's own setting says. The creator picks "from join" or "all time" when creating the group (picker planned in chat phase 2c). |
| Picture privacy | `onSharedGroupChanged`: sharing a group opens profile pictures under "friends and groups" | Joiner sees members' pictures and the other way round, like any added member. Mention in the join screen? (D6) |
| E2E (`E2E_ROADMAP_PLAN.md` P2.4) | Member added -> session rotation and share; `FULL` also shares older sessions | A join is a normal member add; nothing extra (`FULL` groups also share older keys, as for any add). |
| System messages | `GROUP_MEMBER_ADDED`, `GROUP_MEMBER_JOINED_EVENT` (event only) | New `GROUP_MEMBER_JOINED_LINK` (actor = joiner). Client: `SystemEvent.kt` + `SystemEventText.kt` + strings; old clients show the `UNKNOWN` line. |
| Group picture for non-members | `GET /chats/profilepic/{id}` needs auth + membership | Preview needs a picture route by token. |
| Rate limits | `S/core/security/ratelimit/` (Redis) | Reuse for preview and join. |
| Deep links | **None**: no `VIEW` intent filter (`androidApp/src/main/AndroidManifest.xml`), no Associated Domains in `iosApp/iosApp/iosApp.entitlements`, no `.well-known` files on the server | All new (section 4). |
| Website | Server `website/` package, Thymeleaf `templates/`, texts in `static/i18n/strings-{en,de,de-at}.xml` (no Italian) | `/join/{token}` fallback page goes there. |
| Domain | `BASE_SERVER_URL = https://schneaggchat.lerchenflo.eu`, test `schneaggchattest.lerchenflo.eu` (`C/constants.kt`) | Links use the server the app talks to; both hosts need the `.well-known` files. |
| Sharing | `ShareUtils` (share sheet) | Reuse for "share link". |

---

## 2. Behaviour (v1 proposal, simplest version)

- Group details menu (GROUP, event chats included, admins only): **"Invite link"** opens a small screen: current link (create if none), copy, share, revoke. One active link per group in v1 (revoke = new token next time). No label, expiry, max uses or approval in v1.
- Link: `https://<server host>/join/<token>`, token random 128 bit (URL-safe base64), never the chat id.
- Opening the link in the app: join screen with name, picture, member count, **Join** button. Already a member: open the chat. Link dead: "This link no longer works".
- Join: server adds the user (no friend rule), posts `GROUP_MEMBER_JOINED_LINK`, notifies like an add; the app opens the chat.
- Not logged in: the app keeps the token in memory, continues after login or sign-up (lost on process death, fine).
- App not installed / desktop browser: website page with the same preview and store links.

---

## 3. Server part (hand over to `SchneaggchatV3server`)

Client agents never write server code: send via `SendMessage` to a live server session or add to `SchneaggchatV3server/Todo.md`; the server agent designs its side and answers with the contract.

- Model `ChatInvite(id, token (unique index), chatId, createdBy, createdAt, revoked: Boolean = false)`. Later options as nullable fields (`label`, `expiresAt`, `maxUses` + `uses`, `requiresApproval`).
- `POST /chats/invite?chatid=` -> `{ token, url }`: caller is an admin, GROUP (event chats included); returns the active link or creates one.
- `GET /chats/invite?chatid=` -> active link or 404 (same rule).
- `DELETE /chats/invite?chatid=` -> revokes the active link (same rule).
- `GET /join/preview/{token}` (auth) -> `{ chatId, name, memberCount, alreadyMember }`; `GET /join/picture/{token}` (auth) -> picture bytes. Dead link (revoked, chat deleted, creator can no longer add): 404, same answer for every reason.
- `POST /join/{token}` (auth) -> `ChatResponse` of the joined chat: link alive, caller not a member, then `addMember` + `GROUP_MEMBER_JOINED_LINK` system message + `notifyChatUpdate`.
- `GET /join/{token}` without auth: website page (Thymeleaf) with name, picture, member count and store links; texts in `strings-en/de/de-at.xml`.
- `/.well-known/assetlinks.json` (Android package `org.lerchenflo.schneaggchatv3mp`, release + debug signing SHA-256) and `/.well-known/apple-app-site-association` (`applinks` for `/join/*`) on both hosts.
- Rate limits on preview, picture and join (per user and per IP).
- Tests (`scripts/docker-test/api_test.py`): non-admin refused (also with `membersCanAdd` on); event chat: join counts against the event's member cap; DIRECT refused; join adds a non-friend; second join answers "already member"; revoked / deleted chat / creator removed -> 404; preview never leaks the chat id of a dead link; rate limit hits.

---

## 4. Client part

1. Deep link entry: Android `VIEW` intent filter (`https`, both hosts, path prefix `/join/`, `autoVerify="true"`) in `AndroidManifest.xml`, read in `MainActivity` (same place as the notification launch extras); iOS Associated Domains (`applinks:<host>`) in `iosApp.entitlements` + `iosAppDebug.entitlements`, URL handed from Swift `onOpenURL` / `onContinueUserActivity` into Kotlin like `IosPushDelegateBridge`. Desktop: later (custom scheme needs OS registration in packaging).
2. New route `Route.JoinChat(token)` (wiring checklist "New route" in `CLAUDE.md`: `Route.kt`, `NavigationState.kt` subclass, `App.kt` entry, nav bar hidden, ViewModel in `Modules.kt`).
3. Data: `ChatInviteRemoteDataSource` (or methods on `ChatRemoteDataSource`) + `ChatRepository.getInviteLink / createInviteLink / revokeInviteLink / previewInvite / joinByInvite` (`joinByInvite` writes the answer through `ChatResponseWriter` like `createGroup`).
4. UI: invite link screen or dialog from the group details menu; join screen (MVI, `JoinChatViewModel`).
5. `SystemEventType.GROUP_MEMBER_JOINED_LINK` + text.
6. Strings EN/DE/IT (+ iOS notification tables only if a new push type is added; v1 has none).
7. Tests: `JoinChatViewModelTest` (preview shown, join opens the chat, already member opens the chat, dead link message, not logged in keeps the token), group details: menu item only for admins (also in event chats); deep link parser unit test (both hosts, wrong host, missing token).

---

## 5. Open decisions

| # | Question | Recommendation |
|---|---|---|
| D1 | Who creates and revokes links | **Decided 2026-12-05: admins only** |
| D2 | Event chats | **Decided 2026-12-05: links allowed.** Open: does a link join also join the event ("going")? Recommended: no, like an admin add |
| D3 | History for link joiners | **Decided 2026-12-05: follows the group's setting**, no extra rule (picker "from join" / "all time" in phase 2c) |
| D4 | Options (expiry, max uses, label) | Later; v1 one link per group |
| D5 | Join requests with admin approval | Later (needs a new push type, socket message and a requests screen) |
| D6 | Blocked users | Refuse the join when the joiner and any admin blocked each other? Or ignore (they can leave) |
| D7 | Tour step | Ask when building (project rule) |
