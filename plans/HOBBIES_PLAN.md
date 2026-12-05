# Hobbies plan

Status (2026-12-05): **built** (user, 2026-12-05: "Hobbies: build" ticked). The unified tags below are built in client and server. Left as own to-dos in `plans/Todo.md`: @tag annotations, tags in the new-friend search results. Open decision: which groups drop levels ("Essen & Trinken", admin-switchable per group on the server).

## Unified tags (user interview, 2026-12-03; replaces the hobby-only model wherever it differs)

- **Hobbies become tags:** one profile system ("just how it is currently, but a bit more unified"). Rename hobby → tag in client and server code, API and catalog now, while unreleased (hard cut as before). In the app the screen is **"Über mich"** and the entries are **"Tags"** ("Tag hinzufügen", "Nach Tag filtern").
- **Groups** = today's categories, each with rules as catalog data: one or many per user, levels on/off, whether users may create tags in it, kind (normal / relationship / looking for / gender), default visibility, forEvents as today.
- **Normal groups:** all of today's categories, incl. "Arbeit" ("keep as normal group"), plus a new "Sprachen". Users may create tags in every normal group: "whatever they like, they can tag themselves with; I do not want to constrain them in any way".
- **Levels:** one shared scale (Profi, Fortgeschritten, Anfänger, Will es lernen, Interessiert), no per-group texts or subsets. A group either has levels, and then one is required as today, or has none at all ("remove it completely if not usable", e.g. food likes). Sprachen uses the levels.
  - Open: which seed groups lose levels. "Essen & Trinken" mixes activities (Kochen) and likes (Wein); it stays on until the user decides, admin-switchable per group.
- **Relationship** (fixed list, one, no levels, default visible to friends): Single, Vergeben, Verheiratet, Kompliziert.
  - Optional partner, picked from friends.
  - The name shows only when both link each other; one-sided only the status shows.
- **Looking for** (fixed list, many, no levels): e.g. Neue Freunde, Sportpartner, Leute zum Feiern, Fahrgemeinschaft.
  - Each entry carries up to 5 tags from other groups, gender included (e.g. "Sportpartner · Skifahren, Weiblich").
  - Ends 30 days after it was added or renewed.
- **Gender** (fixed: Männlich, Weiblich only, users can never add values; one; optional): usable in looking-for entries and as a friend-search filter.
- **Privacy per group:** one "who sees it" per group with a default per group; replaces the single hobby visibility.
- **Events:** tags, match badge and tag push come only from forEvents groups, never from relationship, looking for or gender.
- **Friend search:** filtering by a tag also finds looking-for entries that carry it.
- **Picker:** tiles that open in place (A + C merged, interactive prototype approved 2026-12-02). It shows quick picks on top and categories as tiles; a tile opens its entries under its row; search shows the matches under category headers. Owned tags stay visible, checked. Used in all pickers.
- **Decided (user, 2026-12-03):**
  - Gender is visible to everyone by default (user can change it), so strangers can search by it.
  - Friend-search filters combine with AND across groups and OR within one group (Skifahren AND Weiblich; Skifahren OR Snowboarden).
  - The client rename hobby → tag runs as one big step (about 86 files) once the server contract is in, with one review stop.
- **Server:** handover sent 2026-12-03 (live session); the client builds on its contract reply.
- **Tour step** (user, 2026-12-03): only in version 3.0.20 ("users get this step if they update to this version and go to the settings"), on the settings screen, pointing at "Über mich".

## Goal

Every user can tag themselves with hobbies and add their own note to each one. People find common ground through them, and events can carry hobby tags too.

## Decided (user interview, 2026-11-29)

### Hobbies and categories
- **Hybrid model**, chosen over a flat list and a deep willhaben-like tree:
  - A hobby has one id, names per language and an optional parent.
  - Today the parents are only curated categories (starter list below), seeded with their most-used hobbies.
  - Users pick a hobby by typing. The server sends no usage numbers (contract change, user 2026-11-29): the client sorts the suggestions itself (e.g. by name or by how many friends have it); decide in the step 3 interview.
  - Searching a category also finds everyone with a hobby below it; the same applies to event tags.
  - The data allows any depth. A later split ("Motorradfahren" → "Supermoto", "Chopper") is only an admin move, with no migration.
- **New hobbies:**
  - A user creates one at once ("Add X") and must pick a curated category for it ("Sonstiges" is one of them).
  - Users never create categories.
  - Everyone can use a new hobby right away.
  - **No automatic translation** (user, 2026-11-29, after comparing DeepL, LibreTranslate and on-device; on-device was checked: Android ML Kit about 30 MB per language model and translates through English, iOS 18 only through a SwiftUI `.translationTask` bridge, nothing on Desktop).
  - At creation only the **English** name is required (user, 2026-11-29). German and Italian are optional. Austrian (de-AT / Vori) can be entered only after German is filled in. An admin fills the missing names later.
  - Fallback while a name is missing: de → en, de-AT → de → en, it → en.
  - Only the hobby name is translated, never the note.
  - An admin can correct translations on the admin page.
- **Cleanup only on the server admin page:** an admin translates, merges, moves, splits and deletes hobbies.
  - A merge keeps every user's tag.
  - A user who had both hobbies keeps both notes, joined with a line break and kept in full, even over 200 characters. The user's next edit must bring the note under 200.
- **Per user:** as many hobbies as wanted; the server rejects more than 120.

### Note per hobby
- A user can write their own note on each of their hobbies, e.g. on "Motorradfahren": "only supermoto, I hate Harley riders". A searcher sees whether they fit, without needing many fine-grained tags.
- Preferences and dislikes live only in this free text, never as structured data.
- Max 200 characters.
- Who can read it: the same people who may see the hobbies (see "Privacy" below).
- **Display (user, 2026-11-29):** a hobby badge with a note shows a small note icon; the note text appears only when the badge is tapped, keeping the badge row short. Show the Note as a Tooltip

### Skill level per hobby (user, 2026-11-29)
- Every hobby on a profile has exactly one level, **required**. The user picks it when adding the hobby and can change it later. The levels:
  - **Profi** (professional)
  - **Fortgeschritten** (advanced)
  - **Anfänger** (beginner)
  - **Will es lernen** (wants to learn)
  - **Interessiert** (interested): interested in the topic, but does not do it and does not want to learn it.
- The note explains more, e.g. "Anfänger, only supermoto".
- The level shows with the hobby (badge, user popup). It follows the hobby privacy setting.
- **Event push by level:** the event creator can choose per event which levels it is for (default: all). Only users who have one of the event's hobbies at one of those levels get the hobby push.
  - The "matches your hobby" badge and the sort-first in the event list ignore the levels: every holder of the hobby sees them (user, 2026-11-29).
- Not a filter in the friend search or the chat selector (user's choice: only the event push).

### Favourite hobbies (user, 2026-11-29)
- A user can star up to **10** of their hobbies as favourites ("we do not want to restrict the user"); the server rejects an 11th.
- Starred hobbies show first in the badge row and the user popup; the rest follow in the order they were added.
- Proposal, not asked: the friend search lists users whose matching hobby is starred first.
- Chosen over a full drag order (many users never reorder) and over no priority at all.

### Privacy (user, 2026-11-29, replaces "everyone sees them")
- An own privacy setting for the hobbies and their notes, separate from the profile picture setting, with the same three values: public / friends and groups / friends only (like `C/settings/domain/ProfilePicVisibility.kt`).
- **Default: public**, for every user (hobbies are for finding people).
- The server applies it everywhere: user sync, user popup lookup and the hobby filter in the new friend search. Someone the setting hides never shows up in that search.

### Where hobbies show
- Badges in the chat details badge row (`C/chat/presentation/chatdetails/ChatDetailsBadges.kt`, `ChatDetailsBadgeRow`, colors from `BadgeColor`), next to birthday / group timer.
- Badges in the user popup (`C/chat/presentation/userpopup/UserPopup.kt`).
- Hobbies the viewer shares with that person are highlighted, like "common friends" in the popup.
- **How many show** (user, 2026-11-29): starred ones first, then the rest up to 8 badges in total; a "+N" badge opens the full list in a bottom sheet.
- **Hobby filter in the new friend search** (`C/chat/presentation/newchat/NewChat.kt`, user, 2026-11-29): finds users with that hobby, or with a hobby below a filtered category, among everyone the privacy setting allows. It runs on the server as part of the normal new-friend search (`GET /users/availableusers` with `hobbyids`, contract change 2026-11-29; every result also carries the user's hobbies); add them as a friend through the user popup.
  - Built (user, 2026-12-01): one hobby at a time, picked only from the own hobbies and the categories above them (find people like you); the server's order stays (starred match first). Showing the results' hobbies is a Next up to-do.
- **Hobby filter in the chat selector:** filters the own chats locally by hobby, showing friends with that hobby. Group chats in this filter are a separate to-do for later (user, 2026-11-29).
  - Built (user, 2026-11-29): one hobby or category at a time (a category shows friends with any hobby below it), on top of the existing All / People / Groups / Unread filter; the picker offers only hobbies friends have (and their categories), most friends first.
- **The two filters are separate:** each screen has its own, and a filter set in one never applies to the other (user: "I do not want to filter through both at the same time").
- Users edit their hobbies and notes in the user settings, next to the status (assumed, not asked: functionality first).
- **Editing** (user, 2026-11-29): an own screen opened from the user settings.
  - Every change (add, remove, level, star, note) saves at once, like the status; a failure shows the error popup and the old value comes back.
  - Picker suggestions: hobbies most of the user's friends have first, then A-Z (works offline from the synced friends).
  - "Add X": a form with the 4 name fields; the typed text goes into the field of the app's language, English stays required.
  - Removing: at once, with an Undo snackbar that adds it back with level, note and star.

### Categories = event types, rebuilt as server data (user, 2026-11-29)
- The fixed `EventType` enum (13 types, `C/events/domain/EventType.kt`, server `events/eventmodel/EventType.kt`) goes away. Categories and event types become one dynamic catalog on the server, so an admin adds a category without an app release.
- Chosen over reusing the enum. That costs more:
  - Icons per category.
  - Labels coming from the server.
  - Map markers (`C/events/presentation/uielements/EventTypeBitmap.kt`).
  - A migration of existing events from the enum names to category ids.
- **Breaking update, no compatibility for old app versions** (user, 2026-11-29): other features break old clients too, and old apps are forced to update automatically.
- Each category has two flags: offered for hobbies, offered for events.
  - Event-only categories (party, meetup, trip) show only in the event type picker. They have no hobbies and never show in the hobby picker, the "Add X" category choice or the hobby filters.
  - An event of an event-only type can still carry hobby tags of any category (e.g. party + "beer").
  - All other categories are for both.
- **Icons:** the app maps known category ids to Material icons (today's `EventType.icon()` becomes a map by id). A category the app doesn't know yet shows a default icon until an app update. The same applies to the map markers.
- **Only explicit tags match:** the event type is just a category filter. Push and the "matches your hobby" badge come only from the hobby tags the creator set.

### Events
- **Hobby tags on events:** set only by the event creator, in the create / edit popup.
- **Contract change** (server, user 2026-11-29): `hobbyIds` and `targetLevels` are optional in `EventRequest`: no `hobbyIds` = no tags, no or empty `targetLevels` = all five levels. `EventResponse` always carries both lists.
- **What they do:**
  - Badges on the event card and the detail page.
  - Filter events by hobby.
  - Matching public events in the normal event list get a "matches your hobby" badge and sort first.
- **Hobby push:** users with a matching hobby get a push when a public event with it is created. On by default, with a notification setting to turn it off. No rate limit: one push per matching event (user, 2026-11-29).
- **No distance limit for now.** Location-based pushes and suggestions come later (user: "we will add the location based notifications later on").

### Tour
- A tag-based tour step, shown once to everyone who hasn't seen it, the first time its screen opens.
- Needs kmp-taptarget 1.0.5 (see the onboarding item in `plans/Todo.md`).

### Why not the other models
- **Flat list without parents:** searching "Motorrad" never finds "Supermoto", and duplicates pile up.
- **Deep tree:**
  - Large curation and translation work up front.
  - Users can't add what is missing.
  - A hobby often fits two parents.
  - Picking is slower.
  - The note already carries the fine detail.

## Open

- **Server contract agreed** (2026-11-29, see the status line). Settled there by the user: "Add X" with an existing name returns the existing entry; merge keeps the higher level and the star if either had it; deleting a hobby removes it from users and events; deleting a category is refused while it has hobbies or events. Visibility values are `PUBLIC / FRIENDS_AND_GROUPS / FRIENDS`.
- **Client build order** (user, 2026-11-29; each step max 5 files, review stop; starts once the contract is in): 1 catalog (domain models, Room, delta sync) → 2 user hobbies in the user sync + badges in chat details and user popup → 3 editing in user settings (picker, "Add X", level, note, star) → 4 privacy setting → 5 chat selector filter → 6 friend search filter → 7 `EventType` enum → server categories (icons and map markers by id) → 8 event hobby tags, target levels, match badge and sort, push setting → 9 tour step.
- **Client progress** (2026-12-01): steps 1-7 built and committed (catalog sync, hobbies on users + badges, My hobbies editing, privacy + push settings, chat selector filter, friend search filter, event categories). Open: step 8 (event hobby tags, target levels, match badge + sort, hobby push `hobby_event` + socket `hobbyevent`) and step 9 (tour step).
- **Later:** location-based push and suggestions (radius); seed / feature quiz entries once built.
- **Server handover:**
  - Hobby catalog with translations and parent.
  - User hobbies with level, note and favourite star (max 10).
  - Target levels on events for the hobby push.
  - Create endpoint.
  - Hobby filter for the new friend search.
  - The hobby privacy setting.
  - Event hobby tags.
  - The push and its setting.
  - Admin page tools.
  
  Hand over only after the user approves the plan; describe behaviour and field names, the server designs its side.

## Follow-ups (user, 2026-11-29; each its own to-do in `plans/Todo.md`)

- **@hobby annotations** (will be built, after the chat-based migration): extends the existing annotations (`utilities/annotations/ComboAnnotationTypes`, `C/sharedUi/text/ComboAnnotationSources.kt`). In a chat, @Motorradfahren mentions every member who has that hobby, with the mention highlight and push, like @user.
- **Hobby groups** (Next up, after "Send unsent messages" and the chat-based migration): public groups per hobby that everyone with that hobby can join, so e.g. riders find each other.

## Sync (decided, user 2026-11-29: "Sounds good")

The data splits into three parts that sync differently:

1. **Catalog** (categories + hobbies, with their translations, parent and flags). One catalog for all users.
   - Stored in Room and pulled with a delta sync: a version watermark, "changes since version N".
   - New, renamed, translated and moved entries come as upserts.
   - Deleted entries come as deletions; a merged one comes as a deletion with `mergedIntoId`, so the client re-points its local references.
   - Pulled at login and app start, and after a socket notification "catalog changed".
   - The picker and the badges work offline.
2. **A user's hobbies with their levels, notes and stars** (a list of hobby id + level + note + favourite per user). Each user's notes are their own, so they belong to the user's profile, not to the tag.
   - They come with the existing user sync as a new field of the user.
   - An edit on one device goes to the server first (online only, an error popup when it fails, like the status). The server bumps the user's `lastChanged` and sends the existing user socket push, so the user's other devices and their friends update.
   - Non-friends are not stored locally: their hobbies come with the user popup's lookup and with the hobby search.
3. **Event hobby tags** (a list of hobby ids on the event) come with the existing event sync.

- **Hobby filter in the new friend search** runs on the server inside `/users/availableusers` (unpaged like today, only users the privacy setting allows), since non-friends are not stored locally. The **chat selector filter** runs locally on the synced users.
- **Admin merge:** the server rewrites the user hobbies (joining the notes) and the event tags, and bumps the `lastChanged` of the affected users and events, so the normal syncs pick it up.

## Starter list (approved by the user, 2026-11-29)

The server seeds this list. The de-AT names stay empty in the seed (they fall back to German) until the `vori-translator` skill fills them for review. Ids are stable English slugs.

| Category id | en | de | it |
|---|---|---|---|
| sport | Sport | Sport | Sport |
| winter-sports | Winter sports | Wintersport | Sport invernali |
| outdoor | Outdoor & nature | Outdoor & Natur | Outdoor e natura |
| motor | Motor & vehicles | Motor & Fahrzeuge | Motori e veicoli |
| music | Music | Musik | Musica |
| creative | Art & crafts | Kunst & Kreatives | Arte e creatività |
| games-tech | Games & tech | Spiele & Technik | Giochi e tecnologia |
| food | Food & drinks | Essen & Trinken | Cibo e bevande |
| culture | Travel & culture | Reisen & Kultur | Viaggi e cultura |
| community | Community | Gemeinschaft | Comunità |
| animals | Animals | Tiere | Animali |
| other | Other | Sonstiges | Altro |
| party | Party | Party | Festa |
| meetup | Meetup | Treffen | Ritrovo |
| trip | Trip | Ausflug | Gita |
| work | Work | Arbeit | Lavoro |

Event-only categories (no hobbies): party, meetup, trip. `work` (jobs like car mechanic, user 2026-11-29) and `other` are for both.

Migration of the old `EventType` values (one-time server migration; old apps are not supported):

| Old EventType | New category | Extra hobby tag |
|---|---|---|
| SPORT | sport | |
| FOOD | food | |
| BEER | food | beer |
| DRIVING | motor | |
| HORSE_RIDING | animals | horse-riding |
| PARTY | party | |
| GAMING | games-tech | |
| MOVIE | culture | movies |
| TRIP | trip | |
| MEETUP | meetup | |
| OUTDOOR | outdoor | |
| WORK | work | |
| OTHER | other | |

| Category | Hobby id | en | de | it |
|---|---|---|---|---|
| sport | football | Football | Fußball | Calcio |
| sport | basketball | Basketball | Basketball | Pallacanestro |
| sport | volleyball | Volleyball | Volleyball | Pallavolo |
| sport | handball | Handball | Handball | Pallamano |
| sport | tennis | Tennis | Tennis | Tennis |
| sport | table-tennis | Table tennis | Tischtennis | Ping pong |
| sport | running | Running | Laufen | Corsa |
| sport | fitness | Fitness | Fitness | Fitness |
| sport | yoga | Yoga | Yoga | Yoga |
| sport | swimming | Swimming | Schwimmen | Nuoto |
| sport | martial-arts | Martial arts | Kampfsport | Arti marziali |
| sport | ice-hockey | Ice hockey | Eishockey | Hockey su ghiaccio |
| sport | road-cycling | Road cycling | Rennradfahren | Ciclismo su strada |
| winter-sports | skiing | Skiing | Skifahren | Sci |
| winter-sports | snowboarding | Snowboarding | Snowboarden | Snowboard |
| winter-sports | ski-touring | Ski touring | Skitouren | Scialpinismo |
| winter-sports | cross-country-skiing | Cross-country skiing | Langlaufen | Sci di fondo |
| winter-sports | ice-skating | Ice skating | Eislaufen | Pattinaggio su ghiaccio |
| winter-sports | sledding | Sledding | Rodeln | Slittino |
| outdoor | hiking | Hiking | Wandern | Escursionismo |
| outdoor | climbing | Climbing | Klettern | Arrampicata |
| outdoor | bouldering | Bouldering | Bouldern | Bouldering |
| outdoor | mountain-biking | Mountain biking | Mountainbiken | Mountain bike |
| outdoor | camping | Camping | Camping | Campeggio |
| outdoor | fishing | Fishing | Fischen | Pesca |
| outdoor | hunting | Hunting | Jagen | Caccia |
| outdoor | paragliding | Paragliding | Paragleiten | Parapendio |
| outdoor | sailing | Sailing | Segeln | Vela |
| outdoor | diving | Diving | Tauchen | Immersioni |
| outdoor | stand-up-paddling | Stand-up paddling | Stand-up-Paddeln | Stand up paddle |
| outdoor | gardening | Gardening | Gärtnern | Giardinaggio |
| motor | motorcycling | Motorcycling | Motorradfahren | Motociclismo |
| motor | cars | Cars | Autos | Auto |
| motor | car-tuning | Car tuning | Tuning | Tuning |
| motor | motocross | Motocross | Motocross | Motocross |
| motor | karting | Karting | Kartfahren | Go-kart |
| motor | vintage-vehicles | Vintage vehicles | Oldtimer | Veicoli d'epoca |
| motor | tractors | Tractors | Traktoren | Trattori |
| music | making-music | Making music | Musizieren | Suonare |
| music | singing | Singing | Singen | Cantare |
| music | guitar | Guitar | Gitarre | Chitarra |
| music | piano | Piano | Klavier | Pianoforte |
| music | drums | Drums | Schlagzeug | Batteria |
| music | brass-band | Brass band | Blasmusik | Banda musicale |
| music | djing | DJing | Auflegen | DJ |
| music | concerts | Concerts | Konzerte | Concerti |
| music | festivals | Festivals | Festivals | Festival |
| creative | drawing | Drawing | Zeichnen | Disegno |
| creative | painting | Painting | Malen | Pittura |
| creative | photography | Photography | Fotografieren | Fotografia |
| creative | filmmaking | Filmmaking | Filmen | Video |
| creative | crafts | Crafts | Basteln | Bricolage |
| creative | diy | DIY | Heimwerken | Fai da te |
| creative | woodworking | Woodworking | Holzarbeiten | Lavorazione del legno |
| creative | knitting | Knitting | Stricken | Lavoro a maglia |
| creative | sewing | Sewing | Nähen | Cucito |
| creative | writing | Writing | Schreiben | Scrittura |
| creative | dancing | Dancing | Tanzen | Ballo |
| creative | theatre | Theatre | Theater | Teatro |
| games-tech | video-games | Video games | Videospiele | Videogiochi |
| games-tech | board-games | Board games | Brettspiele | Giochi da tavolo |
| games-tech | card-games | Card games | Kartenspiele | Giochi di carte |
| games-tech | jass | Jass | Jassen | Jass |
| games-tech | chess | Chess | Schach | Scacchi |
| games-tech | darts | Darts | Darts | Freccette |
| games-tech | programming | Programming | Programmieren | Programmazione |
| games-tech | electronics | Electronics | Elektronik | Elettronica |
| games-tech | 3d-printing | 3D printing | 3D-Druck | Stampa 3D |
| games-tech | drones | Drones | Drohnen | Droni |
| food | cooking | Cooking | Kochen | Cucina |
| food | baking | Baking | Backen | Pasticceria |
| food | barbecue | Barbecue | Grillen | Barbecue |
| food | coffee | Coffee | Kaffee | Caffè |
| food | wine | Wine | Wein | Vino |
| food | beer | Beer | Bier | Birra |
| food | cocktails | Cocktails | Cocktails | Cocktail |
| culture | travelling | Travelling | Reisen | Viaggiare |
| culture | reading | Reading | Lesen | Lettura |
| culture | movies | Movies | Filme | Film |
| culture | series | TV series | Serien | Serie TV |
| culture | anime | Anime | Anime | Anime |
| culture | languages | Languages | Sprachen | Lingue |
| culture | history | History | Geschichte | Storia |
| culture | museums | Museums | Museen | Musei |
| culture | carnival | Carnival | Fasnat | Carnevale |
| community | fire-brigade | Fire brigade | Feuerwehr | Vigili del fuoco |
| community | volunteering | Volunteering | Ehrenamt | Volontariato |
| community | partying | Partying | Feiern | Feste |
| community | politics | Politics | Politik | Politica |
| animals | dogs | Dogs | Hunde | Cani |
| animals | cats | Cats | Katzen | Gatti |
| animals | horse-riding | Horse riding | Reiten | Equitazione |
| animals | aquariums | Aquariums | Aquaristik | Acquariofilia |
| animals | beekeeping | Beekeeping | Imkern | Apicoltura |
| work | car-mechanic | Car mechanic | Kfz-Mechanik | Meccanico |
| work | electrician | Electrician | Elektrik | Elettricista |
| work | carpentry | Carpentry | Tischlerei | Falegnameria |
| work | plumbing | Plumbing | Installation | Idraulica |
| work | construction | Construction | Bau | Edilizia |
| work | metalworking | Metalworking | Metallbau | Lavorazione dei metalli |
| work | farming | Farming | Landwirtschaft | Agricoltura |
| work | it | IT | IT | Informatica |
| work | nursing | Nursing | Pflege | Assistenza sanitaria |
| work | teaching | Teaching | Unterrichten | Insegnamento |
| work | gastronomy | Gastronomy | Gastronomie | Ristorazione |
| work | hairdressing | Hairdressing | Friseur | Parrucchiere |
| work | retail | Retail | Handel | Commercio |
| work | logistics | Logistics | Logistik | Logistica |

16 categories, 108 hobbies. "other" starts empty and only holds user-created hobbies until an admin moves them.
