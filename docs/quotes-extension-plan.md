# Quotes extension - Plan
Status: in progress · Date: 2026-12-24 · To-do: `ext-5` (GitHub #797)

## Goal
A chat collects quotes: who said what, when and in which situation. The type, repository, Room, sync and server exist; only the screen is missing.

## Scope / non-goals
- In: quotes screen with person filter, add, edit, delete, random quote.
- Out for now (user, 2026-12-24): adding a quote from the chat. Its answers are kept under "Later".
- Out: `@quotes`, sending a quote into the chat, tour step, server changes, read-only chats (`ext-3`).

## Decisions
| # | Question | Decision | Why | Date |
|---|---|---|---|---|
| 1 | Layout | One list of cards, newest first, person chips on top (All, then everybody quoted, with count) | user | 2026-12-24 |
| 2 | Random quote | Popup with one big quote, "Another one" and close; respects the person filter | user | 2026-12-24 |
| 3 | Fields | Text, said by (member or free name), date and time, context (optional) | user | 2026-12-24 |
| 4 | Add from chat | Not now | user | 2026-12-24 |
| 5 | Tour step | No | user | 2026-12-24 |
| 6 | Uncommitted game changes | Work on top, stage only quotes parts | user | 2026-12-24 |
| 7 | Rights | As the server has them: every member adds and edits; quote creator, extension creator or group admin deletes | same as the money split | 2026-12-24 |
| 8 | Tap on a card | Opens the edit dialog, delete is in there with a confirmation | proposal | 2026-12-24 |
| 10 | Reviews | None inside `chatextensions/`, only for changes outside of it | user | 2026-12-24 |
| 9 | Sorting | By the date it was said, without one by the date it was added | proposal | 2026-12-24 |

## Reuse
- `FormDialog` (`sharedUi/popups/FormDialog.kt`) for add/edit: stays above the keyboard, a tap outside loses nothing.
- `DateTimePickerPopup` (`sharedUi/pickers/DateTimePickerPopups.kt:100`), no date in the future.
- `ChatExtensionRepository.upsertItem` / `deleteItem`; rename and delete of the extension come from `ChatExtensionScreenRoot`.
- Merged instead of copied: member names and pictures (`split/SplitMembers.kt`), the member picker field (private in `SplitExpenseEditorScreen.kt`), the empty message (private in `SplitScreen.kt`) and the delete rule (private in `SplitViewModel.kt`) move to `chatextensions/` and serve split and quotes, later also bingo and the decision maker.

## Design
- `domain/quotes/QuoteRules.kt`: limits (text 1000, name 50, context 500, as on the server), sorting, people with counts, filter, random pick that never repeats the quote just shown when there is another.
- `presentation/quotes/`: `QuotesState.kt` (state, actions), `QuotesViewModel.kt`, `QuotesScreen.kt`, `QuoteEditorDialog.kt`, `RandomQuoteDialog.kt`.
- "Said by": the member picker plus the entry "Someone else", which shows a name field. Exactly one of `saidByUserId` / `saidByName` is sent.
- People in the filter: members by id, free names by the trimmed name, ignoring case. Former members stay as long as they are quoted.
- If the last quote of the chosen person is gone, the filter goes back to All.
- Random button in the title bar, hidden without quotes. Add button as in the split.
- Failed save (offline, refused): the dialog stays open with the typed text, the error shows as usual.

## Compatibility + migration
- No new field, no database version, no server change.
- Apps up to 3.1.2 don't list quotes extensions; other members see them after the update.

## Security + privacy
Nothing new: the server checks chat membership and delete rights. Quotes are visible to all members of the chat.

## Steps
1. Member names out of the split - `SplitMembers.kt` becomes `presentation/ExtensionMembers.kt`, new name and import in the 5 split files that use it (6 files, only names) - compile - low risk - revert the commit.
2. Member picker field, empty message and delete rule out of the split - 2 new files, `SplitExpenseEditorScreen.kt`, `SplitScreen.kt`, `SplitViewModel.kt` - compile, split looks the same - low risk - revert the commit.
3. Rules, state and ViewModel - `QuoteRules.kt`, `QuotesState.kt`, `QuotesViewModel.kt`, `Modules.kt` - compile - low risk.
4. Texts and list - `strings.xml` (en, de, it), `QuotesScreen.kt` - compile, contrast check, preview - low risk.
5. Dialogs - `QuoteEditorDialog.kt`, `RandomQuoteDialog.kt`, `QuotesScreen.kt` - compile, contrast check, preview - low risk.
6. Switch on - `ChatExtensionType.kt`, `ChatExtensionScreen.kt`, `README.md`, to-do - compile - rollback: `isAvailable` back to false.

## Later: add from the chat (answers of 2026-12-24)
Message menu "Save as quote", opens the add dialog filled with text, sender and time; several quotes extensions: pick one there; none in the chat: the entry is hidden.

## Done criteria + verification
- Add, edit, delete, filter and random work in a group and a direct chat; a second account sees changes live.
- Own quote deletable, someone else's only as creator of the extension or admin.
- Long text, long names, light and dark theme, keyboard open.

## Open points
None.
