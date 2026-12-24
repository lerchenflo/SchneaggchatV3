"""Device test of the offline queue (plans/offline-queue-plan.md): luca's phone goes offline, changes
things, comes back, and claude's phone has to show them. Prints PASS/FAIL lines only.

Needs two running emulators with the debug app, logged in with login.py: Pixel_10_Pro (Android user
10, luca, app language German) and Pixel_7 (Android user 0, claude). Uses the test server only and
removes its own test data.

Usage: python3 scripts/devicetest/offline_queue.py [changes] [game] [refusal] [closed] [friends]
       (no name = all of them)
"""
import json
import sys
import time
import traceback
import uuid

from common import Account, Phone, check, results, wait_for

TAG = time.strftime("%H%M%S")  # in every test text, so a run only sees its own data
DAY_MS = 86_400_000


class Setup:
    def __init__(self):
        self.luca_phone, self.claude_phone = Phone("Pixel_10_Pro", 10), Phone("Pixel_7", 0)
        self.luca, self.claude = Account("luca"), Account("claude")
        ids = dict(self.luca_phone.database("select name, id from users"))
        self.luca_id, self.claude_id = ids["luca"], ids["claude"]
        chats = self.luca_phone.database(
            "select m.chatId from messages m join chats c on c.id = m.chatId where m.senderId = ? and c.type = 'DIRECT' limit 1",
            self.claude_id,
        )
        if not chats:
            sys.exit("luca and claude have no chat with a message from claude")
        self.chat_id = chats[0][0]

    # ─── Test data, created through the API ───────────────────────────────────

    def send_text(self, account, text):
        return self._id(account.call("POST", "/messages/send/text", dict(
            messageId=None, chatId=self.chat_id, msgType="TEXT", content=text, answerId=None, clientMessageId=str(uuid.uuid4()))))

    def send_poll(self, account, title):
        poll = dict(title=title, description=None, maxAnswers=1, customAnswersEnabled=False, maxAllowedCustomAnswers=None,
                    visibility="PUBLIC", closeDate=None, voteOptions=[dict(text="opt-one"), dict(text="opt-two")])
        return self._id(account.call("POST", "/messages/send/poll", dict(
            chatId=self.chat_id, msgType="POLL", answerId=None, clientMessageId=str(uuid.uuid4()), poll=poll)))

    def create_event(self, title):
        answer = self.claude.call("POST", "/events/upsert", dict(
            eventId=None, categoryId="motor", tagIds=[], targetLevels=[], title=title, description="test", location=None,
            startDate=int(time.time() * 1000) + 3 * DAY_MS, closeDate=None, signupDeadline=None, invitedUsers=[self.luca_id],
            visibility="INVITED_FRIENDS_ONLY", maxUsers=None, entryFeeCents=0, membersCanAdd=False, groupDeleteDelay="NEVER",
            createGroup=False, reminderMinutes=[]), multipart=True)
        return answer.get("eventId") or answer.get("id") or sys.exit(f"event not created: {answer}")

    @staticmethod
    def _id(answer):
        return answer.get("messageId") or answer.get("id") or sys.exit(f"message not sent: {answer}")

    def delete_event(self, event_id):
        return self.claude.call("DELETE", f"/events/delete?eventid={event_id}&deletegroup=true&deleteevent=true")

    # ─── What the phones have stored ──────────────────────────────────────────

    def message(self, phone, message_id, columns):
        rows = phone.database(f"select {columns} from messages where id = ?", message_id)
        return rows[0] if rows else None

    def event_answer(self, phone, event_id):
        """luca's own answer: "ACCEPTED", "" without one, None when the event is not on the phone."""
        rows = phone.database("select participations from events where id = ?", event_id)
        if not rows:
            return None
        return next((p["status"] for p in json.loads(rows[0][0] or "[]") if p["userId"] == self.luca_id), "")

    def queue(self):
        """The kinds of change that wait on luca's phone, e.g. ["event", "message", "vote"]."""
        return sorted(target.split(":")[0] for (target,) in self.luca_phone.database("select target from queued_actions where refusal is null"))

    def friendship(self, phone, user_id):
        rows = phone.database("select frienshipStatus from users where id = ?", user_id)
        return rows[0][0] if rows else None

    def friend_settings(self, phone, user_id):
        return phone.database("select nickName, locationShared, shareSpeedHeading, snailTrail, wakeupEnabled from users where id = ?", user_id)[0]

    # ─── Steps on luca's phone ────────────────────────────────────────────────

    def open_chat(self):
        for name in ("Emmi", "claude"):
            if self.luca_phone.tap(name):
                time.sleep(2)
                self.luca_phone.close_popups()
                return True
        return False

    def accept_invite(self, title):
        """Taps the accept button of the card with [title]; other invites can be on the wall too."""
        nodes = self.luca_phone.nodes()
        card = next((n for n in nodes if title in n["text"]), None)
        buttons = [n for n in nodes if n["text"] in ("Ich komme", "Beitreten")]
        if card is None or not buttons:
            return False
        button = min(buttons, key=lambda n: abs(n["y"] - card["y"]))
        self.luca_phone.tap_at(button["x"], button["y"])
        return True

    def react(self, text):
        return self.luca_phone.long_press(text) and self.luca_phone.tap("👍")

    def edit(self, text, suffix):
        phone = self.luca_phone
        if not (phone.long_press(text) and phone.tap("Bearbeiten")):
            return False
        field = [n for n in phone.nodes() if n["cls"] == "EditText"][-1]
        phone.tap_at(field["x"], field["y"])
        phone.shell("input keyevent 123")  # cursor to the end
        phone.type(suffix)
        nodes = phone.nodes()
        field = [n for n in nodes if n["cls"] == "EditText"][-1]
        beside = [n for n in nodes if n["x"] > field["right"] - 160 and abs(n["y"] - field["y"]) < 90
                  and (n["desc"] or n["clickable"]) and n["cls"] != "EditText"]
        if not beside:
            return False
        send = max(beside, key=lambda n: n["x"])
        phone.tap_at(send["x"], send["y"])
        phone.shell("input keyevent 111")  # closes the keyboard
        time.sleep(1)
        return True


# ─── Sections ─────────────────────────────────────────────────────────────────

def changes(s):
    """Event answer, reaction, edit, delete and vote: shown at once, kept over a restart, sent once."""
    phone = s.luca_phone
    react, edit, delete, poll = f"QREACT{TAG}", f"QEDIT{TAG}", f"QDEL{TAG}", f"QPOLL{TAG}"
    ids = dict(react=s.send_text(s.claude, react), edit=s.send_text(s.luca, edit), delete=s.send_text(s.luca, delete), poll=s.send_poll(s.claude, poll))
    event_id = s.create_event(f"QEVENT{TAG}")
    phone.restart()
    check("setup: synced to luca", wait_for(lambda: s.message(phone, ids["poll"], "id") and s.event_answer(phone, event_id) is not None))

    phone.airplane_mode(True)
    phone.close_popups()
    check("answer wall shows the invite", wait_for(lambda: phone.sees(f"QEVENT{TAG}"), 8) and s.accept_invite(f"QEVENT{TAG}"))
    check("offline: card leaves the wall at once", not phone.sees(f"QEVENT{TAG}"))
    check("chat open with the test messages", s.open_chat() and phone.sees(react) and phone.sees(edit) and phone.sees(poll))
    check("offline: reaction tapped", s.react(react))
    check("offline: deleted message gone at once", phone.long_press(delete) and phone.tap("Löschen") and phone.tap("ja") and not phone.sees(delete))
    check("offline: edited text shows at once", s.edit(edit, "X1") and phone.sees(edit + "X1"), phone.texts())
    check("offline: poll option tapped", phone.tap("opt-one"))
    expected = ["event", "message", "message", "reaction", "vote"]
    check("queue holds all five changes", s.queue() == expected, s.queue())
    phone.restart()
    s.open_chat()
    check("restart offline: edit and delete still shown", phone.sees(edit + "X1") and not phone.sees(delete))
    check("restart offline: queue unchanged", s.queue() == expected, s.queue())

    phone.airplane_mode(False)
    check("online: queue sent and empty", wait_for(lambda: not s.queue(), 60), s.queue())
    time.sleep(4)
    for name, device in (("luca", phone), ("claude", s.claude_phone)):
        row = s.message(device, ids["react"], "reactions")
        check(f"{name}: reaction stored once", row and len(json.loads(row[0] or "[]")) == 1 and s.luca_id in row[0], row)
        check(f"{name}: edited text", s.message(device, ids["edit"], "content, edited") == (edit + "X1", 1))
        check(f"{name}: message deleted", s.message(device, ids["delete"], "deleted") in (None, (1,)))
        row = s.message(device, ids["poll"], "poll")
        check(f"{name}: vote counted once", row and [len(o["voters"]) for o in json.loads(row[0])["voteOptions"]] == [1, 0], row)
        check(f"{name}: event answer arrived", s.event_answer(device, event_id) == "ACCEPTED", s.event_answer(device, event_id))

    # The app repeats a change when the first answer got lost
    again = [s.luca.call("POST", "/messages/react", dict(messageId=ids["react"], content="👍", add=True)) for _ in range(2)]
    check("repeat: same reaction changes nothing", all(len(a.get("reactions", [])) == 1 for a in again), again[0])
    check("repeat: delete is accepted", "http" not in s.luca.call("DELETE", "/messages/delete?messageid=" + ids["delete"]))
    check("repeat: edit is accepted", "http" not in s.luca.call("POST", "/messages/edit", dict(messageId=ids["edit"], newContent=edit + "X1")))


def game(s):
    """Plays Stack Tower offline until the game is over."""
    phone = s.luca_phone
    phone.restart()
    phone.airplane_mode(True)
    phone.tap("Spiele")
    time.sleep(2)
    phone.close_popups()
    for _ in range(7):
        if phone.find("Stack Tower"):
            break
        phone.shell("input swipe 640 1400 640 500 300")  # above the answer wall
        time.sleep(1)
    check("game found", phone.tap("Stack Tower"))
    time.sleep(2.5)
    phone.close_popups()
    phone.tap_at(640, 1500)
    for attempt in range(60):
        phone.shell("input tap 640 1500")
        time.sleep(0.35)
        if attempt % 10 == 9 and "score" in s.queue():
            break
    check("offline: score waits in the queue", "score" in s.queue(), phone.texts())
    phone.airplane_mode(False)
    check("online: score sent", wait_for(lambda: "score" not in s.queue(), 60), s.queue())


def refusal(s):
    """The event is gone by the time the offline answer is sent: one popup, then the queue is empty."""
    phone = s.luca_phone
    title = f"QGONE{TAG}"
    event_id = s.create_event(title)
    phone.restart()
    check("setup: event synced to luca", wait_for(lambda: s.event_answer(phone, event_id) is not None))
    phone.airplane_mode(True)
    phone.close_popups()
    check("offline: event answered", wait_for(lambda: phone.sees(title), 8) and s.accept_invite(title) and s.queue() == ["event"], s.queue())
    s.delete_event(event_id)
    phone.shell("logcat -c")
    phone.shell("cmd connectivity airplane-mode disable")  # no pause: the popup is gone after 5 seconds
    check("online: an error popup shows", wait_for(phone.shows_popup_window, 45, pause=0.3))
    check("online: the server refused this answer", f"server refused event:{event_id}" in phone.shell("logcat -d"))
    check("online: nothing left in the queue", not phone.database("select target from queued_actions"))
    time.sleep(6)
    phone.stop()
    phone.start()
    check("restart: popup does not come back", not wait_for(phone.shows_popup_window, 5, pause=0.3))


def closed(s):
    """The app is closed while a change waits: the background job sends it without opening the app."""
    phone = s.luca_phone
    text = f"QCLOSED{TAG}"
    message_id = s.send_text(s.claude, text)
    phone.restart()
    check("setup: message synced to luca", wait_for(lambda: s.message(phone, message_id, "id")))
    phone.airplane_mode(True)
    check("offline: reaction waits in the queue", s.open_chat() and s.react(text) and s.queue() == ["reaction"], s.queue())
    phone.kill_in_background()
    check("app is closed", not phone.is_running())
    phone.airplane_mode(False)
    check("online, app never opened: claude has the reaction",
          wait_for(lambda: s.luca_id in (s.message(s.claude_phone, message_id, "reactions") or ("",))[0], 150), s.queue())
    check("queue is empty", not s.queue(), s.queue())
    phone.start()


def friends(s):
    """Declines and then accepts a friend request offline. Ends with both being friends again."""
    phone = s.luca_phone
    settings = [(s.luca, s.claude_id, s.friend_settings(phone, s.claude_id)), (s.claude, s.luca_id, s.friend_settings(s.claude_phone, s.luca_id))]
    try:
        answer_requests_offline(s, phone)
    finally:
        phone.airplane_mode(False)
        make_friends_again(s)
        for account, friend_id, values in settings:
            restore_friend_settings(account, friend_id, *values)


def answer_requests_offline(s, phone):
    for button, name, expected in (("Ablehnen", "decline", None), ("Akzeptieren", "accept", "ACCEPTED")):
        s.claude.call("POST", f"/users/removefriend/{s.luca_id}", "")
        wait_for(lambda: s.friendship(phone, s.claude_id) != "ACCEPTED")
        s.claude.call("POST", f"/users/addfriend/{s.luca_id}", "")
        phone.restart()
        check(f"{name}: request arrived", wait_for(lambda: s.friendship(phone, s.claude_id) == "PENDING"), s.friendship(phone, s.claude_id))
        phone.airplane_mode(True)
        phone.tap("hinzufügen")
        time.sleep(2)
        phone.close_popups()
        opened = phone.tap("Emmi") or phone.tap("claude")
        check(f"{name}: tapped offline", opened and phone.tap(button), phone.texts())
        check(f"{name}: waits in the queue", s.queue() == ["friend"], s.queue())
        if expected is None:
            check(f"{name}: request leaves the list at once", not (phone.find("Emmi") or phone.find("claude")), phone.texts())
        phone.airplane_mode(False)
        check(f"{name}: sent", wait_for(lambda: not s.queue(), 60), s.queue())
        check(f"{name}: claude sees it", wait_for(lambda: s.friendship(s.claude_phone, s.luca_id) == expected), s.friendship(s.claude_phone, s.luca_id))


def restore_friend_settings(account, friend_id, nickname, share, speed_heading, snail_trail, allow_wake):
    """The server deletes these together with the friendship."""
    answers = [account.call("POST", "/users/sharelocation", dict(
        friendId=friend_id, share=bool(share), shareSpeedHeading=bool(speed_heading), shareSnailTrail=bool(snail_trail)))]
    if allow_wake:
        answers.append(account.call("POST", "/users/setwakepermission", dict(friendId=friend_id, allowWake=True)))
    if nickname:
        answers.append(account.call("POST", "/users/changeprofile", dict(
            userId=friend_id, newNickName=nickname, newStatus=None, newDescription=None, newEmail=None, newBirthDate=None, newPhoneNumber=None)))
    check(f"{account.name}: friend settings restored", not any("http" in a for a in answers), answers)


def make_friends_again(s):
    if wait_for(lambda: s.friendship(s.claude_phone, s.luca_id) == "ACCEPTED", 6):
        return
    s.claude.call("POST", f"/users/addfriend/{s.luca_id}", "")
    s.luca.call("POST", f"/users/addfriend/{s.claude_id}", "")


def clean_up(s):
    """Removes the test messages and events, also the ones an aborted earlier run left."""
    failed = 0
    for (event_id,) in s.claude_phone.database("select id from events where creatorId = ? and (title like 'QEVENT%' or title like 'QGONE%')", s.claude_id):
        failed += "http" in s.delete_event(event_id)
    rows = s.claude_phone.database(
        "select id, senderId from messages where deleted = 0 and chatId = ? and (content like 'QREACT%' or content like 'QEDIT%' "
        "or content like 'QDEL%' or content like 'QCLOSED%' or poll like '%QPOLL%')", s.chat_id)
    for message_id, sender in rows:
        failed += "http" in (s.claude if sender == s.claude_id else s.luca).call("DELETE", "/messages/delete?messageid=" + message_id)
    print("test data removed" if not failed else f"test data: {failed} items could not be removed")


SECTIONS = dict(changes=changes, game=game, refusal=refusal, closed=closed, friends=friends)


def main():
    names = sys.argv[1:] or list(SECTIONS)
    s = Setup()
    clean_up(s)  # what an aborted run left would be in the way
    for name in names:
        print(f"── {name}", flush=True)
        try:
            SECTIONS[name](s)
        except Exception as error:
            traceback.print_exc(limit=2)
            check(f"{name} ran through", False, error)
        finally:
            s.luca_phone.airplane_mode(False)
    time.sleep(3)
    clean_up(s)
    print(f"{sum(results)}/{len(results)} passed")


if __name__ == "__main__":
    main()
