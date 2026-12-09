# Group Fork Plan

**Server contract (2026-12-07, server branch `3.1.1`) wins over the text below where they differ:**
- `forkInfo` has a fourth field `forkedBy: String` (user id of the forker, stays the same when they leave). Client: `ChatForkInfo.forkedBy`, column `forkedBy`, `ForkInfoResponse.forkedBy`.
- Prefilled name is `"<parent name> Fork"`, not `"<parent name> (Fork)"` (brackets are refused). Group names: 3 to 25 characters, only letters, digits, space, `_ - .`, first and last character a letter or digit. The client drops characters that are not allowed and cuts the parent name so the whole name fits 25 characters.
- **No `/chats/fork`** (user, 2026-12-07): a fork is the normal `POST /chats/create` with the extra part `parentChatId`. It must stay optional: without it the endpoint works exactly as before, so older app versions can still create groups. Every `/chats/fork` below means this. Other parts unchanged: `name`, `memberlist`, `description` (required, may be empty), `profilepic`, `membersCanAdd`, `historyVisibility` (optional, default `SINCE_JOIN`).
- Refusals: 404 `CHAT_NOT_FOUND` (parent unknown or deleted), 403 `CHAT_NOT_MEMBER` (requester not in the parent), 400 `CHAT_DIRECT_NOT_ALLOWED`, 403 `CHAT_NOT_FRIENDS` (picked id not in the parent), 400 plain texts for invalid ids, name, description, picture or fewer than 3 members.
- Details row (user, 2026-12-07): "Forked from <parent name> by <user name>" (`forkedBy`, name through `UserIdentityRepository`); a tap still opens the parent when it is on the device.

Built for 3.1.1 on the client branch `beta`.

Paths: client `C/` = `composeApp/src/commonMain/kotlin/org/lerchenflo/schneaggchatv3mp/`, client tests `T/` = `composeApp/src/commonTest/kotlin/org/lerchenflo/schneaggchatv3mp/`, server `S/` = `SchneaggchatV3server/src/main/kotlin/com/lerchenflo/schneaggchatv3server/`. Checked against the code base 2026-12-05 (chat 2b, `chats` instead of `groups`).

Replaces the old `GROUP_FORK_PLAN.md` (2026-10-26, written for `groups` before chat 2b, deleted 2026-12-05; still in git history) and the to-do items in `plans/Todo.md` "Group fork" (:331) and GitHub issue #648 (:298).

**Start only after chat 2b is finished** (client compiles again, server 2b merged). Release order: the 3.1.1 server must be live before the 3.1.1 app: an older server ignores `parentChatId` and creates a normal group without `forkInfo` (or answers 403 `CHAT_NOT_FRIENDS` when a picked person is no friend).

---

## 1. What it does (user decisions 2026-12-05)

- Any active member of a GROUP chat taps **"Fork group"** in the group details menu.
- The group creator opens in fork mode:
  - member list = the parent's members (not the own user), **all ticked**; the user unticks the people to leave out. Only parent members are listed, **friends or not**. No other people can be added on this screen.
  - name prefilled `"<parent name> (Fork)"`, editable.
  - description **empty** (never copied).
  - picture prefilled with the parent's picture from the device (`<parentId>.gpb`), the user can replace it. Parent picture not on the device: the user picks one (normal creator rule, a picture is required).
- Create sends the normal group creation plus the parent chat id. The **server** checks that the requester and every picked member are members of the parent; only then non-friends are allowed.
- The fork is a normal GROUP chat with a nullable **fork entry** (`forkInfo`): parent chat id, parent name at fork time, fork time. `null` = not a fork.
- The fork's details show **"Forked from <parent name>"**. Tappable (opens the parent chat) when the parent is on the device, plain text otherwise (viewer was never in the parent, or it was deleted).
- Nothing happens in the parent: no system message, no push, no fork count. People left out never see the fork.

Not copied: messages, description, group extensions, admins (forker is the only admin), delete timer, event link, `membersCanAdd` (off, like a new group), history visibility (`SINCE_JOIN`, like a new group). The fork's first line is the normal `GROUP_CREATED` system message.

Rules that stay as they are: at least 3 members incl. the forker (server `memberIds.size > 2`, client `selectedUsers.size >= 2`); fork of a fork allowed (points to its direct parent); forking an event chat gives a plain group; DIRECT chats cannot be forked; a parent the user left (`MembershipState.LEFT`) cannot be forked.

Not in this plan (later, only if asked): "Forks you're in" list in the parent, "Original group no longer exists" hint, quote message, send to upstream, block check between forker and members, invite links (`group-invite-links-plan.md`).

---

## 2. Server part (hand over to `SchneaggchatV3server`)

Client agents never write server code: send this section to a live server session (`ListAgents` / `SendMessage`) or add it to `SchneaggchatV3server/Todo.md`. The server agent designs its side and answers with the contract it built; follow that answer if it differs.

Behaviour and exact field names:

1. **Model** `S/chat/model/Chat.kt`: new nullable embedded field `forkInfo: ForkInfo? = null`, `ForkInfo(parentChatId: ObjectId, parentName: String, forkedAt: Instant)`. Set only by the server, never changed afterwards. Old documents: null, no migration.
2. **Response** `ChatResponse` (`S/chat/model/ChatResponse.kt`, filled in `ChatMapper.toChatResponse`): `forkInfo: ForkInfoResponse? = null` with `parentChatId: String` (hex), `parentName: String`, `forkedAt: Long` (epoch ms). Sent in `/chats/create`, `/chats/fork`, `/chats/sync` and the `chatchange` socket message like every other chat field.
3. **Endpoint** `POST /chats/fork`, multipart, same parts as `/chats/create` (`name`, `memberlist` comma separated user ids, `description`, `profilepic`, `membersCanAdd`, optional `historyVisibility`) plus **`parentChatId`**. Answers the new `ChatResponse` like `/chats/create`.
4. **Checks before creating** (in the fork path, e.g. `ChatService.forkGroupChat`):
   - parent exists, not deleted, `type == GROUP` (else the existing not-found / direct-not-allowed errors);
   - requester is a member of the parent (else 403, same error as other member-only chat calls);
   - every id in `memberlist` is a member of the parent (else 400/403 `CHAT_NOT_FRIENDS`-style refusal; a friend who is not in the parent is refused too).
5. **Create**: `ChatService.createGroupChat` gets `forkOf: Chat? = null`. When set: skip `requireFriend` (membership was checked in step 4), set `forkInfo = ForkInfo(forkOf.id, forkOf.name.orEmpty(), now)`. Everything else as today (name/description/picture validation, colors, `onSharedGroupChanged`, `notifyChatUpdate` to the fork members only, `GROUP_CREATED` system message, `LogType.GROUP_CREATED` or a new `GROUP_FORKED`). Nothing is written to or pushed into the parent.
6. **Security**: run `spring-endpoint-security-check` on `/chats/fork`; same rate limit as `/chats/create`.
7. **Tests** (server agent, `scripts/docker-test/api_test.py` like the other chat routes):
   - member forks with a non-friend parent member -> OK; response has `forkInfo` (parent id, parent name); members = picked ids + forker; forker ADMIN, the others MEMBER.
   - refused: requester not in the parent; requester left the parent; parent deleted; parent is DIRECT; a picked id not in the parent (also when it is the requester's friend); fewer than 3 members; invalid ObjectId in `parentChatId`.
   - fork of a fork: `forkInfo.parentChatId` = the direct parent.
   - parent unchanged: parent `ChatResponse` and `updatedAt` unchanged, no `chatchange` / push / system message for parent members left out.
   - `/chats/sync` of a fork member returns `forkInfo`; normal `/chats/create` still refuses non-friends.

---

## 3. Client steps (max 5 files per step, compile, then stop for review)

Before coding: run `code-reuse-scout` with the new functions (`ChatForkInfo`, `GroupCreatorViewModel.loadForkParent`, `ForkedFromRow`). Reuse already found: `GroupCreatorScreen` / `GroupCreatorViewModel`, `ChatRepository.createGroup`, `UserIdentityRepository.observeUsers` (names of non-friend members), plain user rows in `ChatListItem` (`id` = user id, see `User.toChatListItem`), `PictureManager.loadPictureFromStorage`, `ChatDetailsAction.OnOpenChat`.

### Step 1: data (5 files)

1. `C/chat/domain/Chat.kt`
   ```kotlin
   /** Set when this GROUP chat was forked from another one. Written by the server only. */
   data class ChatForkInfo(
       val parentChatId: String,
       /** The parent's name at fork time: shown when the parent is not on this device. */
       val parentName: String,
       val forkedAt: Long,
   )
   ```
   and on `Chat`: `val forkInfo: ChatForkInfo? = null,` (after `membershipState`).
2. `C/datasource/network/dto/ChatNetworkDtos.kt`: `@Serializable data class ForkInfoResponse(val parentChatId: String, val parentName: String, val forkedAt: Long)`; on `ChatResponse`: `val forkInfo: ForkInfoResponse? = null,`.
3. `C/chat/data/remote/dto/ChatResponseMapper.kt` `toChat`: `forkInfo = forkInfo?.let { ChatForkInfo(it.parentChatId, it.parentName, it.forkedAt) },`.
4. `C/chat/data/local/entity/ChatEntity.kt`: three flat nullable columns `forkParentChatId: String? = null`, `forkParentName: String? = null`, `forkedAt: Long? = null` (no `@Embedded`, `ChatListRow` does not need them). `ChatEntityMapper.kt`: `toChat` builds `ChatForkInfo` when `forkParentChatId != null` (`forkParentName.orEmpty()`, `forkedAt ?: 0L`); `toEntity` writes the three columns from `forkInfo`.
5. `C/datasource/database/Database.kt`: `version` + 1 (destructive migration, full re-sync).

Stored-field checklist (`CLAUDE.md`): entity, both entity mappers, DTO mapper, no new `TypeConverter` (only String/Long), version bump.

### Step 2: network + repository (4 files)

1. `C/chat/data/remote/ChatRemoteDataSource.kt` + `KtorChatRemoteDataSource.kt` `createGroup`: new last parameter `forkedFromChatId: String? = null`. Endpoint `if (forkedFromChatId == null) "/chats/create" else "/chats/fork"`; inside `parts`: `forkedFromChatId?.let { append("parentChatId", it) }`.
2. `C/chat/domain/ChatRepository.kt` + `C/chat/data/OfflineFirstChatRepository.kt` `createGroup`: same new parameter, passed through. KDoc: "Set: create a fork of that GROUP chat; members may be non-friends, the server allows only members of the parent."

### Step 3: fork mode in the group creator (5 files)

1. `C/app/navigation/Route.kt`: `data object GroupCreator` -> `data class GroupCreator(val forkFromChatId: String? = null): Route`. Every `Route.GroupCreator` use becomes `Route.GroupCreator()` (grep). `NavigationState.kt:254` registration stays `subclass(Route.GroupCreator::class, Route.GroupCreator.serializer())` (check it still compiles); `chatRoutes` unchanged.
2. `C/app/App.kt:727`: `entry<Route.GroupCreator> { route -> GroupCreatorScreenRoot(forkFromChatId = route.forkFromChatId) }`.
3. `C/chat/presentation/newchat/GroupCreator.kt` `GroupCreatorScreenRoot(forkFromChatId: String?)`: `koinViewModel<GroupCreatorViewModel> { parametersOf(forkFromChatId) }`. Title in fork mode: string `group_fork_title` ("Fork group").
4. `C/di/Modules.kt:449`: replace `viewModelOf(::GroupCreatorViewModel)` with an explicit lambda like `ChatDetailsViewModel` (`viewModel { (forkFromChatId: String?) -> GroupCreatorViewModel(..., userIdentityRepository = get(), forkFromChatId = forkFromChatId) }`).
5. `C/chat/presentation/newchat/GroupCreatorViewModel.kt`:
   - new constructor params `userIdentityRepository: UserIdentityRepository`, `forkFromChatId: String?`.
   - `init`: `if (forkFromChatId == null)` the friend list flow as today, `else loadForkParent(forkFromChatId)`.
   - `loadForkParent`: `chatRepository.getChatById(parentId)` (null: error popup + navigate back); `ownId` from `SessionCache`; member ids = `parent.members.map { it.userId } - ownId`; `userIdentityRepository.observeUsers(memberIds)` mapped to plain user rows `ChatListItem(id = userId, type = ChatType.DIRECT, partnerUserId = userId, name = identity.name.textOr(unknown, deleted), profilePictureUrl = identity.profilePictureUrl)` -> `availableUsers`; on the **first** emission also `selectedUsers = availableUsers` (all ticked; later emissions only refresh names, never re-tick). Prefill once: `groupname.text = parent.name + getString(Res.string.group_fork_name_suffix)`, `profilepic = pictureManager.loadPictureFromStorage(parentId + GROUPPROFILEPICTURE_FILE_NAME)`. Search filters the list by name in fork mode (`_searchTermFlow`).
   - `onCreateGroup`: pass `forkedFromChatId = forkFromChatId`. `memberIds` stays `selectedUsers.mapNotNull { it.partnerUserId }` (works for both row kinds).

### Step 4: entry point and "Forked from" (5 files + strings)

1. `C/chat/presentation/chatdetails/ChatDetailsState.kt`: action `data object OnForkGroupClick : ChatDetailsAction`; on `GroupDetails` add `val forkParentOnDevice: Boolean = false`.
2. `ChatDetailsViewModel.kt`:
   - `OnForkGroupClick -> navigate { navigator.navigate(Route.GroupCreator(forkFromChatId = chatId)) }`.
   - in `chatFlow` GROUP branch: `forkParentOnDevice = group.forkInfo?.let { chatRepository.getChatById(it.parentChatId) != null } ?: false`.
   - the row tap reuses `ChatDetailsAction.OnOpenChat(parentChatId)`.
3. `ChatDetailsMenu.kt` `groupMenuItems`: `TitleMenuItem(text = group_fork, icon = <fork icon, e.g. Icons.AutoMirrored.Filled.CallSplit>, onClick = { onAction(ChatDetailsAction.OnForkGroupClick) })`, added after `addExtension`, for every member, hidden when the own membership is `LEFT` (same as the other write items, check how the screen hides them).
4. `ChatDetailsScreen.kt` (under `ChatDetailsAboutCard`, :125) + small `ForkedFromRow` composable in `Composables.kt`: shown when `group.forkInfo != null`; text `chat_details_forked_from` ("Forked from %1$s") with `forkInfo.parentName`; clickable only when `forkParentOnDevice`. Theme colors only.
5. Strings in `values/strings.xml` + German (`values-de`) + Italian (`values-it`), nothing in `values-de-rAT`: `group_fork` ("Fork group"), `group_fork_title` ("Fork group"), `group_fork_name_suffix` (" (Fork)", used for the prefilled name instead of the hard-coded text), `chat_details_forked_from` ("Forked from %1$s").

### Step 5: tests (user asked, 2026-12-05)

Run only when the user says so (Gradle rule): `./gradlew :composeApp:jvmTest --tests "*GroupCreatorViewModelTest*" --tests "*ChatDetailsViewModelTest*" --tests "*ChatForkMapperTest*"`.

1. `T/fakes/FakeChatRepository.kt`: `CreateCall` gets `forkedFromChatId: String?`, recorded in `createGroup`.
2. New `T/chat/presentation/newchat/GroupCreatorViewModelTest.kt` (setup like `NewChatViewModelTest`: `MainDispatcherRule`, `TestViewModelStore`, `startTestKoin`, `loginTestUser`, `FakeChatRepository` with `testGroup(...)`, `FakeUserIdentityRepository`, `FakePictureManager`, `FakeChatListRepository`, `FakeErrorChannel`, `FakeDataSyncCoordinator`, `Navigator`):
   - fork mode lists the parent members without the own user, incl. a non-friend, all ticked.
   - fork mode prefills `"<parent> (Fork)"`, empty description, picture bytes from `storedPictures["<parentId>.gpb"]`.
   - no parent picture on the device: `profilepic == null`, `creationPermitted == false` until a picture is picked.
   - unticking one member, then create: one `createCalls` entry with `forkedFromChatId = parentId` and only the ticked ids; navigates to `Route.Chat(createdGroupId)`.
   - a name update from `observeUsers` after an untick keeps the untick.
   - normal mode (`forkFromChatId = null`): friend list as before, `createCalls.forkedFromChatId == null`.
   - parent not in the repository: error reported, navigates back.
3. `T/chat/presentation/chatdetails/ChatDetailsViewModelTest.kt`:
   - `OnForkGroupClick` navigates to `Route.GroupCreator(forkFromChatId = chatId)`.
   - fork whose parent is in the repository: `forkParentOnDevice == true`; parent missing: `false`; not a fork: `forkInfo == null`, `false`.
4. New `T/chat/data/ChatForkMapperTest.kt`: `ChatResponse` with `forkInfo` -> `Chat.forkInfo` filled; without -> null; `Chat.toEntity().toChat()` keeps `forkInfo` (and null stays null).
5. Navigation: `Route.GroupCreator(forkFromChatId = "x")` survives the back stack save (serializer registered), if a NavKey serialization test exists, add the case there.

Device test (add to `plans/Todo.md` `## Device tests` when built): fork with a non-friend member on two phones; left-out member sees nothing (chat list, push, parent chat); fork details "Forked from" opens the parent; member who was never in the parent sees plain text; fork of an event chat is a plain group.

### After building

`readme-changelog` skill inline (German bullet), `string-resource-extractor` if any text is hard-coded, ask the user about a tour step (project rule), tick the two fork items in `plans/Todo.md` and move them to `## Done`.
