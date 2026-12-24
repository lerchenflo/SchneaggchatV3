# Birthday presents (new chat extension)

Status: ready to build, 2026-12-24 (planned with the user, to-do `ext-14`). For the other session. Nothing built yet.
Paths: `C/` = `composeApp/src/commonMain/kotlin/org/lerchenflo/schneaggchatv3mp/`, `E/` = `C/chatextensions/`.

## What it does
- You create it in a chat and pick the birthday person. Several per chat are possible.
- Everyone can add presents: title, estimated price (optional), link (optional). Each one shows who added it.
- The birthday person can mark a present as important when adding it. Important ones are on top.
- One button, "I'm in": you help to gift it. You can be in on several presents and leave again.
- The price is split between everyone who is in: 50 € with 2 people shows "25 € each". Nobody in yet: the full price. No price: no share.
- "I bought it": the others see who bought it, and can see the real price if entered. The share then uses the real price. Can be undone by the buyer.

## What the birthday person sees
- All presents, who added them, and only the number of people who are in.
- No names, no share, no "I'm in", no "bought". This is hidden in the app only, the server sends everybody the same (user: as little server work as possible).
- That means the names are on the birthday person's phone too, somebody technical could read them there.

## Settled, and what is not included
- Ideas from others are visible to the birthday person too, with the name of who added them (read from the user's answer "everyone, but show by whom it was added").
- Name in the app: "Birthday presents" / "Geburtstagsgeschenke" / "Regali di compleanno".
- Internal name `GIFT_LIST`, not "birthday", so the same thing can work for Christmas later.
- Not in this version: push messages for new presents or votes, sending the cost to Money split, repeating it every year.

## Data (server and app use exactly these names)
- New type `GIFT_LIST`, at most 1000 items. Settings `gift_list`: `birthdayUserId`, `currency` (3 letters, default EUR).
- Item `gift`: `title` (1 to 100), `priceCents` (optional, 0 to 100,000,000), `link` (optional, up to 2000, only http/https), `isImportant`.
- Item `gift_vote`: `giftId`, `boughtAt` (optional, time), `paidCents` (optional, same limits as the price).
- Who added a present and who is in both come from the item's `createdBy`, which the server sets itself.
- Why one item per vote: a list of names inside the present would lose a vote when two people tap at the same moment.

## Server (small, no new endpoint)
- Only the new type, the settings class and the two item classes with their limits, following the guide at the top of `ExtensionItemData.kt`.
- `gift_vote` points to its `gift` through `referencedItems()`, so a vote for a deleted present is refused.
- `isImportant` needs `@get:JsonProperty("isImportant")`, like `isSettlement` in `SplitExpense`; otherwise the name changes on the wire.
- Saving, syncing, live updates and rights stay as they are.

## App: reuse first
- Create, rename, delete, sync, live updates and storage are already there (`E/domain/ChatExtensionRepository.kt`). No new table, no migration.
- Money: `formatMoney`, `isValidAmountInput`, `parseAmountToCents` in `C/utilities/format/NumberFormat.kt`.
- Members: `resolveExtensionMembers` (`E/presentation/ExtensionMembers.kt`), `MemberPickerField` and `MemberAvatar` (`E/presentation/ExtensionFormFields.kt`), shared since the Quotes extension.
- Empty list and delete rule: `CenteredMessage` (`E/presentation/CenteredMessage.kt`), `canDeleteItem` (`E/domain/ExtensionRights.kt`).
- `E/presentation/quotes/` is the newest extension screen: take its structure as the model.

## Steps (max 5 code files each, review after each)
In the night run (user, 2026-12-24): all steps in a row on an own branch, one commit per step, review in the morning. Open questions, like the tour step, go into the summary.

1. **Server:** type, settings, items, API test. Hand it over when the app part starts: to the server session, or as an entry in the server's `Todo.md` when none is running.
2. **App data and rules:** type (still hidden), settings, items, name and icon, and a small `GiftList.kt` in `E/domain/`: who is in, share per person (rounded up to the cent), order, what the birthday person may see.
3. **Creating:** birthday person and currency in `AddExtensionDialog`, shared member picker.
4. **List screen:** cards with price, share, link, "I'm in", bought, and the reduced view for the birthday person. With previews.
5. **Add and edit a present:** editor, delete, "I bought it" with the real price.
6. **Finish:** make the type available, texts in en/de/it, changelog, ask whether it needs a tour step.

## Easy to get wrong
- The chat details count all items of an extension (`E/presentation/ExtensionListSection.kt:62`). Here only presents may count, not votes.
- Deleting a present leaves its votes behind: the app must ignore votes without a present. Two votes of the same person (two phones) count once.
- The server lets every member edit every item, so the app shows "edit" only to the person who added it. Delete: also the creator of the list and group admins, like today.
- The birthday person must not notice "bought" indirectly either, for example because the order changes.
- Somebody who is in and leaves the group: their vote no longer counts for the share.
- Release order: server first. Older apps don't know the type and simply don't show it.

## Done when
- With three accounts: 50 € and two people in show 25 € each, live on both phones; the birthday person only sees "2".
- Two people tapping "I'm in" at the same moment are both on the list.
