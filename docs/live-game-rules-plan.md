# Info button for the online games - Plan
Status: built, Vori texts open · Date: 2026-12-24 · To-do: `game-43`

## Goal
Many players don't understand the hard online games, above all Schneagg.io with its items. A small info button in the lobby opens a compact explanation. Players learn the rest while playing.

## Scope / non-goals
- In: Schneagg.io, Jass, Tarock, Salt!, Boom Grid.
- Out: the other 13 online games, the solo games, a button during a match, opening by itself, a tour step, pictures, server changes.

## Decisions
| # | Question | Decision | Why | Date |
|---|---|---|---|---|
| 1 | Where | Only in the lobby | user | 2026-12-24 |
| 2 | Games | Only the hard ones: Schneagg.io, Jass, Tarock, Salt!, Boom Grid | user | 2026-12-24 |
| 3 | Form | Short text, then one line per thing with its icon | user | 2026-12-24 |
| 4 | Length | About 4 sentences and 6 lines | user, on the Schneagg.io draft | 2026-12-24 |
| 5 | Opens by itself | No, only by tap | user | 2026-12-24 |
| 6 | Jass | Only the kind that is set in the lobby; Bock, Geiß and Slalom only when switched on | user | 2026-12-24 |
| 7 | Tour step | None | user | 2026-12-24 |

## Reuse
- `LiveSheetFrame` (`games/presentation/live/LiveSheets.kt`): the sheet, with a new `LiveSheet.RULES`. It closes by itself when the match starts.
- `IoExtra.icon` (`schneaggio/IoExtras.kt`) and the names `live_io_extra_life`, `live_io_boost`, `live_io_lantern`: same icons and words as on the map.
- Jass signs and arrows (`JassCallSign`, `jass/JassCardImage.kt`): same signs as in the call panel.
- Names of the Salt! sabotages (`live_salt_dark`, `live_salt_mirror`, `live_salt_same`).
- New, reusable: `LiveGameRules.kt` with `rulesOf(lobby)` and the sheet content. A game without rules returns null and has no button, so another game later only needs its texts.
- Left alone: the two old info dialogs (`JassInfoDialog`, `MoreInfoButton`) belong to solo screens.

## Design
- `LiveGameRules(intro, points)`, `LiveRulePoint(sign, title, text)`: `sign` draws an icon, a card sign or a short text like "+2".
- `rulesOf(lobby)` picks by game, for Jass also by `variant`, `seats` and `noTrump`; the goal comes from `target`.
- Button: info icon next to the game's name in `LobbyGame`, only when `rulesOf(lobby)` is not null. Everybody in the lobby has it, also who only watches.

### Texts (German drafts, the app's base texts are English)
**Schneagg.io.** Fahr aus deinem Land raus, umkreise neues Land und komm zurück, dann gehört es dir. Solange du draußen bist, ziehst du eine Spur. Fährt ein Gegner oder du selbst darüber, bist du raus. Fahr über die Spuren der anderen, das bringt 1 Punkt.
- +2 Gebiete: Mehr als die Hälfte gehört euch? Dann gibt es alle 10 Sekunden so viele Punkte
- Herz, Extraleben: rettet dich einmal, nur deine Spur ist weg
- Blitz, Turbo: antippen, 5 Sekunden schneller
- Taschenlampe, Laterne: antippen, 10 Sekunden weiter sehen
- Kreis, Zone: Sie wird kleiner. Wer draußen ist, ist raus
- Berg, Gelände: Von Hügeln siehst du weiter, im Wald weniger. Um Wasser und Berge musst du herum

**Jass, Kreuzjass.** Zwei gegen zwei, dein Partner sitzt gegenüber. Einer wählt den Trumpf oder schiebt die Wahl zum Partner. Spiel die angespielte Farbe oder stich mit Trumpf, die höchste Karte nimmt den Stich. Wer zuerst (Ziel) Punkte hat, gewinnt.
- Trumpf: Unter (20 Punkte) und Neuner (14) sind die stärksten Karten. Den Trumpf-Unter musst du nie hergeben
- Weis: 3 Karten in Folge zählen 20, 4 in Folge 50, vier Gleiche ab 100. Nur das Team mit dem besten Weis schreibt
- Stöck: König und Ober vom Trumpf in einer Hand zählen 20
- Pfeil hoch, Bock: kein Trumpf, die höchste Karte gewinnt
- Pfeil runter, Geiß: kein Trumpf, die niedrigste gewinnt
- Beide Pfeile, Slalom: Bock und Geiß wechseln mit jedem Stich

**Jass, Steigern zu dritt.** Wer am meisten bietet, spielt allein gegen die anderen zwei. Er nimmt die 6 Karten aus der Mitte, legt 6 weg und wählt den Trumpf. Er braucht so viele Punkte, wie er geboten hat, die anderen (Ziel). Danach die Zeilen Trumpf, Weis, Stöck und:
- Doppelt: Die erste Runde zählt doppelt, später jede Runde mit demselben Trumpf

**Jass, Steigern zu fünft.** Wer am meisten bietet, tauscht eine Karte und ruft dann eine Karte: Wer sie hat, ist bis zum Schluss sein Partner. Zwei spielen gegen drei. Ziele, Zeilen und Doppelt wie zu dritt.

**Tarock.** Königrufen zu viert. Alle steigern, wer das höchste Spiel ansagt, spielt es, oft mit einem geheimen Partner: Wer den gerufenen König hat, hilft mit. Spiel die angespielte Farbe, sonst ein Tarock, es sticht jede Farbe. Von 70 Punkten braucht ihr etwas mehr als die Hälfte.
- Wertvoll: Könige, I, XXI und Sküs zählen je 5
- Talon: 6 Karten in der Mitte, je nach Spiel nimmst du 3 oder alle und legst gleich viele weg
- Spiele: Bei jedem Gebot steht dabei, was du dafür schaffen musst
- Ansagen: Extras wie den letzten Stich mit dem I zählen angesagt doppelt

**Salz!** Erledigt eure Aufgaben auf dem Hof. Einer von euch ist der Verräter und salzt die Schnecken, eine nach der anderen. Findet ihr ihn oder schafft ihr alle Aufgaben, gewinnt ihr. Sind gleich viele Verräter wie Schnecken übrig, gewinnt er.
- Pfütze: Hier wurde jemand gesalzen. Melde sie, dann stimmt ihr ab
- Glocke: Jeder darf sie einmal läuten, auch dann wird abgestimmt
- Schleimspur: zeigt 15 Sekunden lang, wo jemand war
- Sabotage: Der Verräter kann das Licht ausmachen, die Steuerung spiegeln oder alle gleich aussehen lassen
- Geist: Auch wenn du raus bist, zählen deine Aufgaben noch

**Boom Grid.** Alle wählen gleichzeitig und geheim einen Schritt und ein Feld für ihre Bombe. Dann passiert alles auf einmal: erst die Schritte, dann die Bomben. Wer auf einem Bombenfeld steht, ist raus, auch bei der eigenen Bombe. Wer übrig bleibt, gewinnt.
- Schritt: ein Feld weit, oder stehen bleiben
- Bombe: auf jedes Feld, auch weit weg
- Zusammenstoß: Wollen zwei auf dasselbe Feld, bleiben beide, wo sie waren
- Rand: Nach jeder dritten Runde fällt der rote Rand weg
- Geist: Wer raus ist, wirft weiter Bomben

## Compatibility + migration
Client only, no stored data. Texts name fixed server numbers (5 s boost, 10 s lantern, 10 s income, Weis points): when the server changes one, the text has to follow.

## Security + privacy
Nothing: only fixed texts and the lobby settings everybody already sees.

## Steps
1. Sheet, button and Schneagg.io, English - `LiveGameRules.kt` (new), `LiveSheets.kt`, `LiveLobbyScreen.kt`, `LiveGamesState.kt`, `LiveGamesViewModel.kt`, `strings.xml` - compile, contrast check, preview - low risk - rollback: revert the commit
2. Jass, Tarock, Salt!, Boom Grid, English - `LiveGameRules.kt`, `strings.xml` - compile, previews
3. German and Italian texts, changelog line, to-do entry removed - `values-de`, `values-it`, `README.md`, `todo/` - compile
4. Vori texts with the `vori-translator` skill when the user starts it

## Done criteria + verification
- The five games have the button, all others don't; Jass shows the text of the set kind.
- The user reads the texts on the phone, light and dark, and one person who doesn't know Schneagg.io understands the items.

## Open points
None.
