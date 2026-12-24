"""Seed a pulled SchneaggchatV3 Room DB (schema v116) with German demo data for store screenshots.

Usage: python3 seed_demo_data.py database.db [--no-wall] [--android-user ID]   (WAL-checkpointed copy; apply_demo_data.sh does all of it)
--no-wall leaves out the three open event invites (INVITES), so no answer wall covers the other screens.
--android-user is the Android profile the app runs in (default 0, the owner); the picture paths contain it.

Built for the test-server account "luca" whose friends vanessa/claude (EMMA below, was emma, nickname "Emmi")/noah already exist on the
device; the logged-in user is detected automatically, missing old friends are simply skipped.
OWN_USER=<name> in the environment picks the logged-in user when several rows qualify (a non-friend
group member also has no friendship status), e.g. OWN_USER=luca.
All other people, chats, messages, the poll, the events and everyone's "Über mich" tags are
fictional and created here (tags: hobbies, languages and "Ich suche" for sport partners; never
relationship, gender or dating, user 2026-12-03).
Times are relative to "now", so re-running later gives fresh "today" timestamps."""
import datetime, json, os, sqlite3, sys, time

PKG = "org.lerchenflo.schneaggchatv3mp.debug"
ANDROID_USER = sys.argv[sys.argv.index("--android-user") + 1] if "--android-user" in sys.argv else "0"
FILES = f"/data/user/{ANDROID_USER}/{PKG}/files"
ME = None  # logged-in user, detected below (the only user row without a friendship status)
VANESSA, EMMA, NOAH = "6a93f644c99a8eb72043ae00", "6a93f50ec99a8eb72043adcc", "6a93f46ac99a8eb72043adbf"
NEW = {  # id: (name, birthDate, lat, long, battery, speed)
    "de0000000000000000000001": ("Jonas", "2001-11-12", 47.4180, 9.7290, 64, 0.0),
    "de0000000000000000000002": ("Sophie", "2002-04-03", 47.4255, 9.7480, 88, 0.0),
    "de0000000000000000000003": ("Max", "2000-07-21", 47.4045, 9.7495, 41, 13.0),
    "de0000000000000000000004": ("Mia", "2003-01-30", 47.4085, 9.7275, 92, 0.0),
    "de0000000000000000000005": ("Paul", "1999-10-15", 47.3955, 9.7650, 23, 0.0),
    "de0000000000000000000006": ("Lena", "2001-06-08", 47.4259, 9.7489, 70, 0.0),
    "de0000000000000000000007": ("Tobias", "1998-02-17", 47.4049, 9.7503, 35, 0.0),
    "de0000000000000000000008": ("Alex", "2002-12-01", 47.4252, 9.7493, 59, 0.0),
}
JONAS, SOPHIE, MAX, MIA, PAUL, LENA, TOBIAS, ALEX = NEW
EXISTING_LOC = {VANESSA: (47.4155, 9.7400, 77), EMMA: (47.4160, 9.7640, 55), NOAH: (47.3930, 9.7300, 81)}
# All around Dornbirn (the emulator's own position is set to 47.4118 / 9.7435 by capture_store_shots.sh).
# Sophie/Lena/Alex and Max/Tobias stand within ~80 m of each other, so the map shows them as
# clusters; everyone else is at least ~800 m apart, so their faces never overlap at the shot's zoom.
G_SKI, G_WG, G_FB = "de00000000000000000000a1", "de00000000000000000000a2", "de00000000000000000000a3"
# A group and a fork of it (group fork, 3.1.1): the fork's details show "Forked from Bergfreunde by Mia"
G_BERG, G_BERG_FORK = "de00000000000000000000a4", "de00000000000000000000a5"

WALL = "--no-wall" not in sys.argv[2:]
SCHEMA = 116  # Database.kt version the inserts below are written for

now = int(time.time() * 1000)
MIN, HOUR, DAY = 60_000, 3_600_000, 86_400_000
db = sqlite3.connect(sys.argv[1])
c = db.cursor()
own = c.execute("select id, name from users where frienshipStatus is null or frienshipStatus = ''").fetchall()
if len(own) > 1 and os.environ.get("OWN_USER"):
    own = [row for row in own if row[1] == os.environ["OWN_USER"]]
if len(own) != 1:
    sys.exit(f"cannot tell the logged-in user apart, candidates: {own} (set OWN_USER=<name>)")
ME, ME_NAME = own[0]
schema = c.execute("pragma user_version").fetchone()[0]
if schema != SCHEMA:
    sys.exit(f"the app's database is version {schema}, this script is written for {SCHEMA}: check the inserts, then raise SCHEMA")
# Only demo content in the shots, and re-runnable: every chat, message and event goes, also those of a previous
# run and whatever the test account collected. Without the sync cursor the next sync with the real server loads
# everything again; the server does not know the demo chats (ids start with "de0000"), so that sync removes them.
# Waiting offline changes go too: a test answer still waiting would show over the demo events.
for table in ("message_readers", "messages", "chat_members", "chat_history_edges", "chats", "chat_extensions",
              "events", "sync_cursors", "queued_actions"):
    c.execute(f"delete from {table}")
keep_users = {ME, VANESSA, EMMA, NOAH} | set(NEW)
marks = ",".join("?" * len(keep_users))
c.execute(f"delete from users where id not in ({marks})", tuple(keep_users))
present = {row[0] for row in c.execute("select id from users")}
# Old friends that are not on this device are left out of groups and events
EXISTING_LOC = {k: v for k, v in EXISTING_LOC.items() if k in present}

# --- users ---------------------------------------------------------------
for uid, (name, bday, lat, lng, bat, speed) in NEW.items():
    c.execute("""insert or replace into users (id, updatedAt, profilePicUpdatedAt, name, nickName, description, status,
        profilePictureUrl, locationLat, locationLong, locationDate, locationSpeed, locationHeading, locationAltitude,
        locationBattery, locationDistance24h, frienshipStatus, requesterId, locationShared, shareSpeedHeading, snailTrail,
        wakeupEnabled, canWakeThisFriend, lastSeen, birthDate, phoneNumber, email, emailVerifiedAt, createdAt, tags)
        values (?,?,?,?,'','','',?,?,?,?,?,?,?,?,?, 'ACCEPTED', ?, 1, 1, 0, 0, 0, ?, ?, null, null, null, ?, '[]')""",
              (uid, now, now, name, f"{FILES}/{uid}.upb", lat, lng, now - 4 * MIN, speed, 90.0, 430.0, bat, 12_000.0,
               ME, now - 10 * MIN, bday, now - 300 * DAY))
# Nickname (given by the logged-in user), own status and the text friends write about the person,
# so the chat details show every field filled
PROFILES = {  # id: (nickName, status, description)
    EMMA: ("Emmi", "Immer auf der Suche nach dem besten Kaffee ☕",
           "Kommt zu jeder Skitour, aber nie vor 11 😄 Backt den besten Apfelstrudel im Ländle."),
    VANESSA: ("", "Gerade in Wien 🎓", "Hat immer einen Plan B, und einen Plan C."),
    NOAH: ("", "Kletterhalle > alles 🧗", "Hilft bei jedem Umzug, wenn's danach Pizza gibt 🍕"),
    JONAS: ("Joni", "Bödele, ich komme! ⛷️", "Organisiert jede Tour und hat immer Tee im Rucksack."),
    SOPHIE: ("", "📚 Prüfungsphase", "Kennt jeden Wanderweg im Bregenzerwald."),
    MAX: ("", "Unterwegs 🚴", ""),
    MIA: ("", "", "Die beste WG-Köchin, solange niemand ans Putzen erinnert."),
}
for uid, (nick, status, description) in PROFILES.items():
    c.execute("update users set nickName=?, status=?, description=? where id=?", (nick, status, description, uid))
for uid, (lat, lng, bat) in EXISTING_LOC.items():
    c.execute("""update users set locationLat=?, locationLong=?, locationDate=?, locationSpeed=0, locationHeading=0,
        locationBattery=?, locationShared=1, shareSpeedHeading=1, lastSeen=? where id=?""",
              (lat, lng, now - 7 * MIN, bat, now - 20 * MIN, uid))

# --- "Über mich" tags ------------------------------------------------------
# Tag ids are the catalog's slugs (the catalog itself comes from the server sync before the seeding).
# Stored like UserTagEntity: users.tags is a JSON list. "Ich suche" entries link up to 5 tags and end
# 30 days after they were added or renewed (expiresAt). Tags luca has too show green on the badges.
def tag(tag_id, level=None, note=None, favourite=False, linked=(), days_left=None):
    return {"tagId": tag_id, "level": level, "note": note, "favourite": favourite, "partnerId": None,
            "linkedTagIds": list(linked), "expiresAt": now + days_left * DAY if days_left else None}

TAGS = {
    "ME": [tag("ski-touring", "ADVANCED", favourite=True), tag("climbing", "BEGINNER"), tag("road-cycling", "INTERESTED"),
           tag("hiking", "ADVANCED"), tag("football", "ADVANCED"), tag("movies"), tag("swimming", "ADVANCED"),
           tag("vorarlbergerisch", "PRO"), tag("sports-partner", linked=["climbing"], days_left=24)],
    EMMA: [tag("skiing", "ADVANCED", favourite=True), tag("baking", "PRO", note="Apfelstrudel nach Omas Rezept 🍎", favourite=True),
           tag("ski-touring", "BEGINNER"), tag("coffee"), tag("climbing", "WANTS_TO_LEARN"), tag("english", "ADVANCED"),
           tag("italian", "BEGINNER"), tag("sports-partner", linked=["climbing", "bouldering"], days_left=21)],
    NOAH: [tag("climbing", "PRO", note="Am liebsten in der Kletterhalle Dornbirn", favourite=True), tag("bouldering", "ADVANCED"),
           tag("mountain-biking", "ADVANCED"), tag("sports-partner", linked=["climbing"], days_left=12)],
    VANESSA: [tag("travelling", favourite=True), tag("tennis", "ADVANCED"), tag("french", "BEGINNER"), tag("english", "PRO"),
              tag("travel-buddy", linked=["hiking"], days_left=18)],
    JONAS: [tag("ski-touring", "PRO", note="Fast jedes Wochenende am Bödele", favourite=True), tag("skiing", "PRO"),
            tag("hiking", "ADVANCED"), tag("english", "ADVANCED"), tag("carpool", linked=["ski-touring"], days_left=27)],
    SOPHIE: [tag("hiking", "PRO", favourite=True), tag("photography", "BEGINNER"), tag("reading"), tag("english", "PRO"),
             tag("french", "ADVANCED")],
    MAX: [tag("motorcycling", "ADVANCED", favourite=True), tag("road-cycling", "ADVANCED"), tag("ski-touring", "ADVANCED"),
          tag("sports-partner", linked=["motorcycling", "road-cycling"], days_left=27)],
    MIA: [tag("cooking", "PRO", favourite=True), tag("yoga", "BEGINNER"), tag("board-games")],
    PAUL: [tag("football", "ADVANCED", favourite=True), tag("road-cycling", "WANTS_TO_LEARN"), tag("video-games")],
    TOBIAS: [tag("road-cycling", "PRO", favourite=True), tag("mountain-biking", "ADVANCED")],
    ALEX: [tag("bouldering", "BEGINNER"), tag("djing", "ADVANCED"), tag("festivals")],
}

def max_tags():
    """Lena has the most a profile can hold (user 2026-12-03: to review the layout with everything filled):
    120 tags (TagLimits.MAX_TAGS), every "Ich suche" entry with 5 linked tags (MAX_LINKED_TAGS), 10 stars
    (MAX_FAVOURITES), 200-character notes (NOTE_MAX_LENGTH), relationship and gender. Lena is in no store
    shot, so her relationship tag never shows there. Built from the synced catalog."""
    # group -> tags and branches (e.g. Sport -> Wintersport) -> tags: every tag takes kind and levels from its group
    rows = c.execute("""with recursive below(id, root) as (
                            select id, id from tags where parentId is null and group_forProfile = 1
                            union all select t.id, below.root from tags t join below on t.parentId = below.id)
                        select below.id, g.id, g.group_kind, g.group_levels from below join tags g on g.id = below.root
                        where below.id != below.root order by g.id, below.id""").fetchall()
    normal = [(tid, levels) for tid, gid, kind, levels in rows if kind == "NORMAL"]
    looking = [tid for tid, gid, kind, levels in rows if kind == "LOOKING_FOR"]
    note = ("Lange Notiz zum Testen: so sieht es aus, wenn jemand wirklich alles ausfüllt, was geht. "
            "Mit Umlauten (äöü), Emojis 🎿🧗🚴 und einem Satz, der einfach nicht aufhören will, bis die Grenze erreicht ist.")
    note = (note * 2)[:200]
    tags = [tag(tid, linked=[n for n, _ in normal[i * 5:i * 5 + 5]], days_left=1 + (i * 4) % 30)
            for i, tid in enumerate(looking)]
    tags += [tag("single"), tag("female")]
    levels = ALL_TAG_LEVELS
    for i, (tid, has_levels) in enumerate(normal[:120 - len(tags)]):
        tags.append(tag(tid, levels[i % len(levels)] if has_levels else None,
                        note=note if i % 9 == 0 else None, favourite=i < 10))
    return tags

ALL_TAG_LEVELS = ["PRO", "ADVANCED", "BEGINNER", "WANTS_TO_LEARN", "INTERESTED"]
TAGS[LENA] = max_tags()
catalog = {row[0] for row in c.execute("select id from tags")}

def check_tags(where, tag_ids):
    """The catalog is the server's: a tag that was renamed or removed there would show as nothing in the app."""
    unknown = [t for t in tag_ids if t not in catalog]
    if unknown:
        sys.exit(f"{where}: not in the synced tag catalog: {unknown}")

for uid, tags in TAGS.items():
    check_tags(f"tags of {uid}", [i for t in tags for i in (t["tagId"], *t["linkedTagIds"])])
    c.execute("update users set tags=? where id=?", (json.dumps(tags, ensure_ascii=False), ME if uid == "ME" else uid))

# --- groups --------------------------------------------------------------
groups = {
    G_SKI: ("Skitour Bödele ⛷️", "Wer kommt mit aufs Bödele?", [ME, JONAS, SOPHIE, MAX, EMMA]),
    G_WG: ("WG Dornbirn 🏠", "Putzplan, Einkauf und Pizza", [ME, MIA, PAUL, NOAH]),
    G_FB: ("Fußball Freitag ⚽", "Jeden Freitag 18:30 im Birkenwiese", [ME, JONAS, MAX, PAUL, VANESSA, NOAH]),
    # Names without emoji: forks get "<parent name> Fork", and group names allow only letters, digits, space, _ - .
    G_BERG: ("Bergfreunde", "Touren, Hütten und Gipfelbier", [ME, JONAS, SOPHIE, MAX, MIA, PAUL, ALEX]),
    # The forker is first, so they are its only admin (like a real fork)
    G_BERG_FORK: ("Bergfreunde Fork", "", [MIA, ME, SOPHIE, JONAS, ALEX]),
}
known = present | set(NEW)
groups = {g: (n, d, [u for u in m if u in known]) for g, (n, d, m) in groups.items()}
colors = [0xFF1ED660, 0xFF005EB2, 0xFFE57373, 0xFFFFB74D, 0xFF9575CD, 0xFF4DD0E1]
def chat(chat_id, chat_type, members, partner=None, name="", picture="", desc=""):
    c.execute("""insert into chats (id, type, partnerUserId, name, profilePictureUrl, description, createDate, updatedAt,
                 profilePicUpdatedAt, expiresAt, membersCanAdd, membershipVersion, historyVisibility, muted, membershipState)
                 values (?,?,?,?,?,?,?,?,?,null,0,0,'FULL',0,'ACTIVE')""",
              (chat_id, chat_type, partner, name, picture, desc, now - 120 * DAY, now, now))
    # Nothing older to load: the app would ask the server when scrolling up
    c.execute("insert into chat_history_edges (chatId, edge, complete) values (?,0,1)", (chat_id,))
    for i, uid in enumerate(members):
        is_group = chat_type == "GROUP"
        c.execute("insert into chat_members (chatId, userId, joinDate, admin, color) values (?,?,?,?,?)",
                  (chat_id, uid, now - 120 * DAY, int(is_group and i == 0), colors[i % len(colors)] - (1 << 32) if is_group else 0))

for gid, (name, desc, members) in groups.items():
    chat(gid, "GROUP", members, name=name, picture=f"{FILES}/{gid}.gpb", desc=desc)
# Fork entry (ChatEntity fork columns), set by the server on a real fork: parent id, parent name then, time, forker
c.execute("update chats set forkParentChatId=?, forkParentName=?, forkedAt=?, forkedBy=?, createDate=? where id=?",
          (G_BERG, groups[G_BERG][0], now - 10 * DAY, MIA, now - 10 * DAY, G_BERG_FORK))
# Every friend has a direct chat, also without messages
DIRECT = {uid: f"de00000000000000000000d{i:x}" for i, uid in enumerate([VANESSA, EMMA, NOAH, *NEW]) if uid in known}
for uid, chat_id in DIRECT.items():
    chat(chat_id, "DIRECT", [ME, uid], partner=uid)

# --- messages ------------------------------------------------------------
msg_no = 0
def msg(sender, receiver, text, ago, group=False, read=True, reactions=(), msg_type="TEXT", poll=None, answer=None):
    """`receiver` is a group chat's id (group=True) or the other person of a direct chat."""
    global msg_no
    if sender not in known or (not group and receiver not in known):
        return None
    reactions = [(u, e) for u, e in reactions if u in known]
    msg_no += 1
    mid = f"de0000000000000000{msg_no:06d}"
    send = now - ago
    chat_id = receiver if group else DIRECT[receiver if sender == ME else sender]
    react = [{"userId": u, "content": e, "reactedAt": send + MIN} for u, e in reactions]
    c.execute("""insert into messages (id, msgType, content, poll, systemEvent, mediaPath, senderId, chatId,
        sendDate, updatedAt, deleted, edited, myMessage, readByMe, answerId, sent, reactions, version, createdVersion,
        clientMessageId, mediaExpired) values (?,?,?,?,null,null,?,?,?,?,0,0,?,?,?,1,?,?,?,null,0)""",
              (mid, msg_type, text, json.dumps(poll, ensure_ascii=False) if poll else None, sender, chat_id, send, str(send),
               int(sender == ME), int(read or sender == ME), answer, json.dumps(react, ensure_ascii=False), msg_no, msg_no))
    if sender == ME:  # read ticks
        readers = groups[receiver][2] if group else [receiver]
        for r in readers:
            if r != ME:
                c.execute("insert into message_readers (messageId, readerID, readDate) values (?,?,?)", (mid, r, str(send + 2 * MIN)))
    return mid

# Skitour group: lively chat + poll, newest -> top of the chat list
msg(JONAS, G_SKI, "Leute, am Wochenende soll's 40 cm Neuschnee geben ❄️", 5 * HOUR, True, reactions=[(SOPHIE, "🔥"), (MAX, "🔥"), (ME, "😍")])
msg(SOPHIE, G_SKI, "Bin dabei! Felle sind schon gewachst 😄", 4 * HOUR + 50 * MIN, True)
msg(ME, G_SKI, "Ich auch. Treffpunkt beim Parkplatz Bödele?", 4 * HOUR + 40 * MIN, True, reactions=[(JONAS, "👍"), (EMMA, "👍")])
msg(MAX, G_SKI, "Passt, ich nehm die Lawinenausrüstung mit", 4 * HOUR + 30 * MIN, True)
poll = {
    "creatorId": JONAS, "title": "Wann starten wir am Samstag?", "description": "Früh = besserer Schnee 😉",
    "maxAnswers": 1, "customAnswersEnabled": True, "maxAllowedCustomAnswers": None, "visibility": "PUBLIC",
    "expiresAt": now + 2 * DAY, "allowDeleteOptions": False, "showCheckboxes": True, "visibleToAll": True,
    "voteOptions": [
        {"id": "de00000000000000000p0001", "text": "7:00 – Sonnenaufgang 🌅", "custom": False, "creatorId": JONAS,
         "voters": [{"userId": JONAS, "votedAt": now - 3 * HOUR}, {"userId": SOPHIE, "votedAt": now - 3 * HOUR},
                    {"userId": ME, "votedAt": now - 2 * HOUR}], "maxVoters": None, "createdByMe": False,
         # Follow-up poll for everyone who picked the early start
         "subPoll": {
             "creatorId": JONAS, "title": "Wer fährt? 🚗", "description": None, "maxAnswers": 1,
             "customAnswersEnabled": False, "maxAllowedCustomAnswers": None, "visibility": "PUBLIC",
             "expiresAt": now + 2 * DAY, "allowDeleteOptions": False, "showCheckboxes": True, "visibleToAll": True,
             "voteOptions": [
                 {"id": "de00000000000000000p0011", "text": "Ich fahre (4 Plätze)", "custom": False, "creatorId": JONAS,
                  "voters": [{"userId": ME, "votedAt": now - 2 * HOUR}], "maxVoters": 1, "createdByMe": False, "subPoll": None},
                 {"id": "de00000000000000000p0012", "text": "Ich fahre mit", "custom": False, "creatorId": JONAS,
                  "voters": [{"userId": JONAS, "votedAt": now - 3 * HOUR}, {"userId": SOPHIE, "votedAt": now - 3 * HOUR}],
                  "maxVoters": None, "createdByMe": False, "subPoll": None},
             ],
         }},
        {"id": "de00000000000000000p0002", "text": "9:00", "custom": False, "creatorId": JONAS,
         "voters": [{"userId": MAX, "votedAt": now - 2 * HOUR}], "maxVoters": None, "createdByMe": False, "subPoll": None},
        {"id": "de00000000000000000p0003", "text": "11:00 – ausschlafen 😴", "custom": True, "creatorId": EMMA,
         "voters": [{"userId": EMMA, "votedAt": now - HOUR}], "maxVoters": None, "createdByMe": False, "subPoll": None},
    ],
}
def keep_known_voters(p):
    for option in p["voteOptions"]:
        option["voters"] = [v for v in option["voters"] if v["userId"] in known]
        if option["subPoll"]:
            keep_known_voters(option["subPoll"])
keep_known_voters(poll)
msg(JONAS, G_SKI, poll["title"], 3 * HOUR, True, msg_type="POLL", poll=poll)
msg(EMMA, G_SKI, "11 Uhr gewinnt sicher nicht 😂", 50 * MIN, True, read=False, reactions=[(SOPHIE, "😂"), (MAX, "Wetten? 😏")])
msg(SOPHIE, G_SKI, "Ich bring Tee und Kuchen mit 🍰", 12 * MIN, True, read=False, reactions=[(MAX, "❤️"), (JONAS, "❤️")])

# WG group
msg(PAUL, G_BERG, "Wer kommt am Sonntag mit auf die Hohe Kugel? 🥾", 3 * HOUR + 40 * MIN, True, reactions=[(SOPHIE, "🙌")])
msg(MAX, G_BERG, "Bin dabei, aber erst ab 10", 3 * HOUR + 20 * MIN, True)
msg(ME, G_BERG, "Ich auch, wer fährt?", 2 * HOUR + 15 * MIN, True, reactions=[(JONAS, "👍")])
msg(MIA, G_BERG_FORK, "Hab für die Kletterleute eine eigene Gruppe gemacht 🧗", 10 * DAY, True)
msg(SOPHIE, G_BERG_FORK, "Super Idee! Donnerstag in die Halle?", 3 * HOUR, True, reactions=[(MIA, "👍"), (ALEX, "👍")])
msg(JONAS, G_BERG_FORK, "Donnerstag passt 💪", 2 * HOUR + 30 * MIN, True, read=False)
msg(MIA, G_WG, "Wer hat meinen Joghurt gegessen?? 😤", 9 * HOUR, True, reactions=[(PAUL, "😂"), (NOAH, "😇")])
msg(PAUL, G_WG, "Ich wars nicht 🙈", 8 * HOUR + 55 * MIN, True)
msg(ME, G_WG, "Heute Abend Pizza? Ich bestell 🍕", 2 * HOUR, True, reactions=[(MIA, "❤️"), (PAUL, "🙌"), (NOAH, "🙌")])
msg(NOAH, G_WG, "Für mich eine Diavola bitte!", 40 * MIN, True, read=False)

# Football group
msg(MAX, G_FB, "Freitag 18:30 wie immer? Wer ist dabei?", DAY + 3 * HOUR, True)
msg(VANESSA, G_FB, "Bin dabei ⚽", DAY + 2 * HOUR, True, reactions=[(MAX, "💪")])
msg(ME, G_FB, "Ich auch, bring den Ball mit", DAY + HOUR, True)
# Mention and link in a last message: the chat list shows them as plain text
msg(MAX, G_FB, f"@user/{ME} super! Anfahrt: https://www.dornbirn.at", DAY, True)

# Direct chats
msg(EMMA, ME, "Das neue Café am Marktplatz 😍 https://www.dornbirn.at", 2 * DAY, read=True)
msg(EMMA, ME, "Hast du heute schon etwas vor?", 3 * HOUR, read=True)
msg(ME, EMMA, "Noch nichts, warum? 😄", 2 * HOUR + 50 * MIN)
msg(EMMA, ME, "Kaffee in der Stadt? ☕", 25 * MIN, read=False)
msg(SOPHIE, ME, "Danke fürs Mitnehmen gestern! 🙏", DAY + 5 * HOUR)
msg(ME, SOPHIE, "Gern, jederzeit!", DAY + 4 * HOUR, reactions=[(SOPHIE, "❤️")])
msg(JONAS, ME, "Schickst du mir die Route vom Samstag?", 6 * HOUR)
msg(ME, JONAS, "Klar, schau auf die Karte, hab sie eingezeichnet 🗺️", 5 * HOUR + 40 * MIN, reactions=[(JONAS, "👍")])
msg(ME, VANESSA, "Alles Gute zum Geburtstag 🎉", 4 * DAY)
msg(VANESSA, ME, "Danke dir!! 🥰", 4 * DAY - HOUR)
msg(NOAH, ME, "Danke 👍", 5 * DAY)
msg(MIA, ME, "Alles Gute zum Geburtstag 🎉🎂", 2 * DAY)
msg(ME, MIA, "Danke dir!! 😊", 2 * DAY - HOUR)
msg(LENA, ME, "Kommst du am Samstag auch zum Grillen? 🔥", 26 * HOUR)
msg(ME, LENA, "Fix! Ich bring Würstel mit 🌭", 25 * HOUR, reactions=[(LENA, "😂")])
msg(TOBIAS, ME, "Danke für den Tipp mit dem Radweg 🚴 **Super** Strecke: https://www.bodensee-radweg.com", 3 * DAY)
msg(ALEX, ME, "Wo bist du gerade? Ich seh dich auf der Karte 😄", 9 * HOUR)
msg(ME, ALEX, "Beim Bahnhof, komm vorbei!", 8 * HOUR + 50 * MIN)
msg(PAUL, ME, "Bist du schon zu Hause?", 7 * HOUR)
msg(ME, PAUL, "In 10 Minuten 🚲", 6 * HOUR + 55 * MIN)

# --- events --------------------------------------------------------------
def event(eid, category, tag_ids, visibility, title, desc, start, invited, accepted, creator, location, chat_id=None,
          max_users=None, invite_me=True, own_status=None, signup_deadline=None):
    """`creator` is one of the fictional friends, so every card shows a different face. Invited without being in
    `accepted`, luca still owes an answer: the event shows on the answer wall (see INVITES)."""
    check_tags(title, [category, *tag_ids])
    invited = [u for u in invited if u in known and u != creator] + ([ME] if invite_me else [])
    parts = [{"userId": u, "status": "ACCEPTED", "updatedAt": now - HOUR} for u in accepted if u in known]
    if own_status:
        parts.append({"userId": ME, "status": own_status, "updatedAt": now - DAY})
    # Named columns: the events table changed its column order between schema versions.
    # reminderMinutes is a comma-separated int list (RoomTypeConverters.fromIntList), empty = no reminder.
    # categoryId is a catalog group (forEvents), tagIds its tags (JSON lists like the entity's converters)
    # location is a LatLong as JSON ({"lat", "long"}, RoomTypeConverters.latLongToString)
    c.execute("""insert or replace into events (id, creatorId, categoryId, tagIds, targetLevels, title, description, chatId,
                 location, startDate, closeDate, signupDeadline, invitedUsers, reminderMinutes, participations, visibility, maxUsers,
                 entryFeeCents, groupDeleteDelay, createdAt, updatedAt, updatedBy)
                 values (?,?,?,?,?,?,?,?,?,?,null,?,?,?,?,?,?,0,?,?,?,?)""",
              (eid, creator, category, json.dumps(tag_ids), json.dumps(ALL_TAG_LEVELS), title, desc, chat_id,
               json.dumps({"lat": location[0], "long": location[1]}), start, signup_deadline,
               json.dumps(invited), "", json.dumps(parts), visibility, max_users, "ONE_DAY", now - DAY, now - HOUR, creator))

def at(days, hour, minute=0):
    """Local wall-clock time `days` from today - events start at round times, not 'now + x hours'."""
    day = datetime.datetime.now().astimezone() + datetime.timedelta(days=days)
    return int(day.replace(hour=hour, minute=minute, second=0, microsecond=0).timestamp() * 1000)

def half_hour_before(millis):
    """The last full or half hour before `millis`, for events that start around now."""
    return millis - millis % (30 * MIN)

everyone = [JONAS, SOPHIE, MAX, MIA, PAUL, LENA, TOBIAS, ALEX, VANESSA, EMMA, NOAH]

# Every event has a location (event markers on the map, the location preview in the event detail). They lie
# at least ~1 km from every friend, most in other towns (MAP_EVENTS: in the free spots of the map shot), so at the map shot's zoom no event marker sits on a
# friends cluster and the scripted cluster taps (MAP_TAPS) still hit the friends.
# (category, tags, visibility, title, description, hour, minute, max users, (lat, long)) - three events that fit the month the
# shots are taken in. Each month has one public event with a tag luca has, so the events shot shows the
# "Passt zu dir" badge (it fits only public events of others).
SKITOUR = ("sport", ["ski-touring"], "PUBLIC", "Skitour aufs Bödele ⛷️", "Treffpunkt Parkplatz Bödele, Lawinenausrüstung nicht vergessen.", 7, 0, 8, (47.4235, 9.8065))
GLUEHWEIN = ("food", ["wine"], "FRIENDS_ONLY", "Glühwein am Christkindlemarkt 🎄", "Treffpunkt beim Kornmarkt, danach noch auf ein Raclettebrot.", 18, 30, None, (47.5035, 9.7470))
FONDUE = ("food", ["cooking"], "FRIENDS_ONLY", "Fondue-Abend 🧀", "Käsefondue bei mir, bringt Brot und gute Laune mit.", 19, 0, None, (47.4270, 9.6590))
WANDERUNG = ("outdoor", ["hiking"], "PUBLIC", "Wanderung auf die Hohe Kugel 🥾", "Gemütlich rauf, oben gibts Kässpätzle.", 9, 0, 10, (47.3550, 9.6930))
RADTOUR = ("sport", ["road-cycling"], "PUBLIC", "Radtour an den Bodensee 🚴", "Wir fahren gemeinsam los, Pause an der Harder Bucht.", 10, 0, 8, (47.4880, 9.6870))
GRILLEN = ("food", ["barbecue"], "FRIENDS_ONLY", "Grillabend am See 🔥", "Bring was zum Grillen mit, Getränke sind organisiert!", 18, 30, None, (47.5120, 9.7280))
BADEN = ("outdoor", ["swimming"], "PUBLIC", "Baden im Bodensee 🏊", "Treffpunkt beim Strand, Sonnencreme nicht vergessen.", 14, 0, None, (47.5060, 9.7360))
KINO = ("culture", ["movies"], "PUBLIC", "Kinoabend 🍿", "Wir schauen den neuen Film, Popcorn geht auf mich.", 20, 0, None, (47.3655, 9.6860))
SPIELEABEND = ("games", ["board-games", "card-games"], "FRIENDS_ONLY", "Spieleabend 🎲", "Catan, Uno und Pizza.", 19, 30, None, (47.4290, 9.7360))

def seasonal_events(month):
    if month == 12:
        return [GLUEHWEIN, SKITOUR, SPIELEABEND]
    if month in (1, 2):
        return [FONDUE, SKITOUR, SPIELEABEND]
    if month in (3, 4, 5):
        return [WANDERUNG, RADTOUR, SPIELEABEND]
    if month in (6, 7, 8):
        return [GRILLEN, BADEN, SPIELEABEND]
    if month == 11:
        return [FONDUE, KINO, SPIELEABEND]
    return [WANDERUNG, KINO, SPIELEABEND]  # September, October

# Who is invited and who comes stays the same; day 2, 3 and 5 from today
SLOTS = [
    dict(days=2, invited=everyone, accepted=[ME, SOPHIE, MIA, PAUL, LENA, VANESSA, NOAH], creator=SOPHIE),
    dict(days=3, invited=[JONAS, SOPHIE, MAX, EMMA], accepted=[ME, JONAS, SOPHIE, MAX], creator=JONAS),
    dict(days=5, invited=everyone, accepted=[ME, MIA, PAUL, EMMA], creator=MIA),
]
# Any season, further ahead than the three above, so the events shot stays the same and the list is long enough to scroll
LATER = [
    (7, PAUL, ("sport", ["football"], "PUBLIC", "Hallenfußball ⚽", "Wir suchen noch zwei Leute, Niveau egal.", 18, 30, 12, (47.4380, 9.6560))),
    (8, NOAH, ("sport", ["climbing", "bouldering"], "PUBLIC", "Klettern in der Halle 🧗", "Gurt und Schuhe kann man ausleihen.", 17, 0, 6, (47.3835, 9.7174))),
    (9, EMMA, ("food", ["baking", "coffee"], "FRIENDS_ONLY", "Kaffee und Apfelstrudel ☕", "Ich backe, ihr esst.", 15, 0, None, (47.4660, 9.7500))),
    (9, ALEX, ("music", ["djing"], "FRIENDS_ONLY", "DJ-Abend im Keller 🎧", "Bringt gute Laune und Ohrstöpsel mit.", 21, 0, None, (47.2380, 9.5980))),
    (11, MAX, ("motor", ["motorcycling"], "PUBLIC", "Schraubertreff 🏍️", "Ölwechsel, Kette, Benzingespräche.", 14, 0, None, (47.4760, 9.7300))),
    (13, VANESSA, ("culture", ["travelling"], "FRIENDS_ONLY", "Reisefotos aus Wien 📸", "Mit Punsch und viel zu vielen Bildern.", 19, 0, None, (47.4700, 9.7610))),
    (14, TOBIAS, ("sport", ["road-cycling"], "PUBLIC", "Radtraining auf der Rolle 🚴", "Eine Stunde, danach Pasta.", 18, 0, 5, (47.4800, 9.7650))),
    (16, SOPHIE, ("creative", ["photography"], "PUBLIC", "Fotospaziergang 📷", "Handy reicht, Kamera geht auch.", 10, 30, None, (47.3560, 9.7570))),
    (20, LENA, ("games", ["card-games"], "FRIENDS_ONLY", "Jassabend 🃏", "Auch für alle, die es erst lernen wollen.", 19, 30, 8, (47.3340, 9.6400))),
]
# One event per look of the event pin, all inside the map shot (user, 2026-12-20): running now, in a few hours,
# tomorrow, Maybe, not interested, not joined. With SPIELEABEND and the climbing above all 8 category colors show.
# No invite, so none lands on the answer wall. The hike is public with a tag luca has: "Passt zu dir" at the top of
# the events shot.
# (start, creator, own answer, category, tags, visibility, title, description, max users, (lat, long))
MAP_EVENTS = [
    (half_hour_before(now - HOUR), ALEX, "ACCEPTED", "music", ["guitar"], "FRIENDS_ONLY", "Jam-Session im Proberaum 🎸",
     "Instrumente sind da, einfach vorbeikommen.", None, (47.4388, 9.7621)),
    (half_hour_before(now + 3 * HOUR), LENA, None, "outdoor", ["hiking"], "PUBLIC", "Spontane Wanderung 🥾",
     "Wer hat Lust? Eine kleine Runde, danach einkehren.", 10, (47.4279, 9.7712)),
    (at(1, 19), TOBIAS, "ACCEPTED", "food", ["cooking"], "FRIENDS_ONLY", "Burgerabend 🍔",
     "Ich mach die Patties, ihr bringt den Rest.", None, (47.3983, 9.7163)),
    (at(4, 8), SOPHIE, "MAYBE", "trip", [], "FRIENDS_ONLY", "Tagesausflug nach Zürich 🚆",
     "Wir fahren mit dem Zug, Treffpunkt am Bahnsteig.", 6, (47.4279, 9.7163)),
    (at(6, 9), MAX, "DISMISSED", "other", [], "FRIENDS_ONLY", "Umzugshilfe 📦",
     "Vierter Stock, kein Lift. Pizza gibts danach!", None, (47.3897, 9.7449)),
    (at(9, 18), MIA, None, "creative", ["painting"], "FRIENDS_ONLY", "Malabend 🎨",
     "Farben und Leinwand sind da, Talent ist keine Pflicht.", 8, (47.4030, 9.7746)),
]
# The answer wall: three open invites (user, 2026-12-12), so the last card is cut off and shows there is more to scroll.
# Sorted by start like the wall. The first can still get a Maybe (more than 2 days ahead), the second is an own Maybe
# that came back for the final answer, because its sign-up deadline is less than 2 days away.
# (days, creator, details, accepted, own answer so far, sign-up deadline)
INVITES = [
    (4, LENA, ("food", ["cooking"], "INVITED_FRIENDS_ONLY", "Pizzaabend 🍕", "Der Teig ist fertig, bring deinen Lieblingsbelag mit.", 18, 30, None, (47.3640, 9.6790)),
     [LENA, SOPHIE, PAUL], None, None),
    (8, JONAS, ("outdoor", ["hiking"], "INVITED_FRIENDS_ONLY", "Hüttenwochenende 🏔️", "Die Hütte ist reserviert, wir brauchen noch die genaue Anzahl.", 14, 0, 8, (47.3900, 9.8200)),
     [JONAS, MAX, SOPHIE, ALEX, MIA], "MAYBE", at(1, 20)),
    (12, MIA, ("games", ["board-games"], "INVITED_FRIENDS_ONLY", "Quizabend 🧠", "Teams zu viert, die Letzten zahlen die Getränke.", 20, 0, None, (47.5030, 9.7470)),
     [MIA, TOBIAS], None, None),
]
planned = [(slot["days"], slot["creator"], details, slot["invited"], slot["accepted"])
           for details, slot in zip(seasonal_events(datetime.date.today().month), SLOTS)]
planned += [(days, creator, details, everyone, [creator, JONAS, MIA]) for days, creator, details in LATER if creator in known]
for i, (days, creator, (category, tag_ids, visibility, title, desc, hour, minute, max_users, location), invited, accepted) in enumerate(planned, start=1):
    event(f"de00000000000000000e{i:04d}", category, tag_ids, visibility, title, desc, at(days, hour, minute),
          invited, accepted, creator, location, max_users=max_users,
          invite_me=ME in accepted)  # an unanswered invite would land on the answer wall
for i, (start, creator, own_status, category, tag_ids, visibility, title, desc, max_users, location) in enumerate(MAP_EVENTS, start=1):
    event(f"de00000000000000000c{i:04d}", category, tag_ids, visibility, title, desc, start, [], [creator, JONAS, EMMA],
          creator, location, max_users=max_users, invite_me=False, own_status=own_status)
if WALL:
    for i, (days, creator, (category, tag_ids, visibility, title, desc, hour, minute, max_users, location), accepted, own_status, deadline) in enumerate(INVITES, start=1):
        event(f"de00000000000000000f{i:04d}", category, tag_ids, visibility, title, desc, at(days, hour, minute),
              everyone, accepted, creator, location, max_users=max_users, own_status=own_status, signup_deadline=deadline)

db.commit()
print("users", c.execute("select count(*) from users").fetchone()[0],
      "chats", c.execute("select count(*) from chats").fetchone()[0],
      "messages", c.execute("select count(*) from messages").fetchone()[0],
      "events", c.execute("select count(*) from events").fetchone()[0])
