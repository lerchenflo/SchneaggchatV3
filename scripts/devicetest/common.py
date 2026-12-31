"""Shared helpers for the device tests: two emulators, the test server's API and the app's database.

Accounts and their password come from the git-ignored storeassets/demo/.test-accounts. Every tap
first checks that Schneaggchat is in front, so nothing is ever tapped in another app (Hufly is
installed on the same emulators and must stay untouched).
"""
import html
import json
import os
import re
import shlex
import sqlite3
import subprocess
import sys
import tempfile
import time
import urllib.error
import urllib.request
import uuid

REPO = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
ADB = os.environ.get("ADB") or os.path.expanduser("~/Library/Android/sdk/platform-tools/adb")
PKG = "org.lerchenflo.schneaggchatv3mp.debug"
ACTIVITY = PKG + "/org.lerchenflo.androidApp.MainActivity"
TEST_SERVER = "https://schneaggchattest.lerchenflo.eu"
LOCAL_FILES = tempfile.mkdtemp(prefix="devicetest-")


def password():
    with open(os.path.join(REPO, "storeassets/demo/.test-accounts")) as file:
        values = dict(line.split("=", 1) for line in file.read().splitlines() if "=" in line and not line.startswith("#"))
    return values["password"].strip()


class Phone:
    """One emulator, found by its AVD name, and the Android profile the app runs in."""

    def __init__(self, avd, user):
        self.avd, self.user = avd, str(user)
        self.serial = next((s for s in self._running() if self._avd_name(s) == avd), None)
        if self.serial is None:
            sys.exit(f"emulator {avd} is not running")

    @staticmethod
    def _running():
        lines = subprocess.run([ADB, "devices"], capture_output=True, text=True).stdout.splitlines()
        return [line.split()[0] for line in lines if line.startswith("emulator-") and line.endswith("device")]

    @staticmethod
    def _avd_name(serial):
        out = subprocess.run([ADB, "-s", serial, "emu", "avd", "name"], capture_output=True, text=True).stdout
        return out.splitlines()[0].strip() if out else ""

    def adb(self, *args, **kwargs):
        return subprocess.run([ADB, "-s", self.serial, *map(str, args)], capture_output=True, **kwargs)

    def shell(self, command):
        return self.adb("shell", command).stdout.decode("utf8", "replace")

    # ─── App ──────────────────────────────────────────────────────────────────

    def stop(self):
        self.shell(f"am force-stop --user {self.user} {PKG}")

    def install(self, apk):
        """Installs the app of the [apk] file over the one that is there, its data stays. Ends the script if it doesn't work.
        Keywords: install, apk, update, app, build
        """
        answer = self.adb("install", "-r", "--user", self.user, apk)
        if answer.returncode != 0:
            sys.exit("install failed: " + answer.stderr.decode("utf8", "replace").strip()[:300])

    def start(self):
        self.shell("input keyevent 224; wm dismiss-keyguard")  # wakes it; does nothing against a PIN
        self.shell(f"am start --user {self.user} -n {ACTIVITY}")
        time.sleep(6)

    def restart(self):
        self.stop()
        self.start()
        self.close_popups()

    def kill_in_background(self):
        """Like the system does it: waiting background jobs stay (a force-stop would cancel them)."""
        self.shell("input keyevent 3")
        time.sleep(5)
        self.shell(f"am kill --user {self.user} {PKG}")
        time.sleep(2)

    def is_running(self):
        return any(line.startswith(f"u{self.user}_") and line.rstrip().endswith(PKG) for line in self.shell("ps -A").splitlines())

    def airplane_mode(self, on):
        self.shell("cmd connectivity airplane-mode " + ("enable" if on else "disable"))
        time.sleep(6 if on else 3)

    def run_as(self, command):
        return f"run-as {PKG} --user {self.user} {command}"

    def database(self, sql, *args):
        path = os.path.join(LOCAL_FILES, self.avd + ".db")
        for suffix in ("", "-wal"):
            with open(path + suffix, "wb") as file:
                file.write(self.adb("exec-out", self.run_as("cat databases/database.db" + suffix)).stdout)
        if os.path.exists(path + "-shm"):
            os.remove(path + "-shm")
        connection = sqlite3.connect(path)
        try:
            return connection.execute(sql, args).fetchall()
        finally:
            connection.close()

    def has_settings(self):
        """Whether the app has already written its settings file.
        Keywords: settings, preferences, file, exists, fresh install
        """
        return "prefs.preferences_pb" in self.shell(self.run_as("ls files"))

    def use_server(self, url):
        """Writes the server URL into the stopped app's preferences file (plain DataStore protobuf).
        Keywords: server, url, address, change, switch, local, docker, test server
        """
        self.stop()
        path = "files/prefs.preferences_pb"
        data = self.adb("exec-out", self.run_as("cat " + path)).stdout
        entries = [entry for key, entry in _preference_entries(data) if key != "server_url"]
        entries.append(_field(0x0A, b"server_url") + _field(0x12, _field(0x2A, url.encode())))
        self.adb("exec-in", self.run_as(f"sh -c 'cat > {path}'"), input=b"".join(_field(0x0A, e) for e in entries))
        self.start()

    # ─── Screen ───────────────────────────────────────────────────────────────

    def nodes(self):
        dump = ""
        for _ in range(4):
            self.shell("uiautomator dump /sdcard/ui.xml")
            dump = self.adb("exec-out", "cat", "/sdcard/ui.xml").stdout.decode("utf8", "replace")
            if "<node" in dump:
                break
            time.sleep(1)
        return [_node(match) for match in re.findall(r"<node [^>]*>", dump)]

    def find(self, text, exact=True):
        if exact:
            return [n for n in self.nodes() if text in (n["text"], n["desc"])]
        return [n for n in self.nodes() if text in n["text"] or text in n["desc"]]

    def sees(self, text):
        return bool(self.find(text, exact=False))

    def texts(self):
        """What is on the screen, for a failed check. Typed text stays out (it may be a password)."""
        return [n["text"] or n["desc"] for n in self.nodes() if (n["text"] or n["desc"]) and n["cls"] != "EditText"][:24]

    def shows_popup_window(self):
        """Error popups and snackbars are windows of their own, which a screen dump does not contain."""
        return bool(re.search(r"Window #.*pop-?up", self.shell("dumpsys window windows"), re.IGNORECASE))

    def tap_at(self, x, y):
        front = next((n["pkg"] for n in self.nodes()), "nothing")
        if front not in (PKG, "com.google.android.permissioncontroller", "com.google.android.gms", "com.android.credentialmanager"):
            raise RuntimeError(f"not tapped: {front} is in front, not Schneaggchat")
        self.shell(f"input tap {x} {y}")
        time.sleep(1.2)

    def tap(self, text, exact=True):
        hits = self.find(text, exact)
        if hits:
            self.tap_at(hits[0]["x"], hits[0]["y"])
        return bool(hits)

    def long_press(self, text):
        hits = self.find(text, exact=False)
        if hits:
            x, y = hits[-1]["x"], hits[-1]["y"]
            self.shell(f"input swipe {x} {y} {x} {y} 900")
            time.sleep(1.5)
        return bool(hits)

    def type(self, text):
        self.shell("input text " + shlex.quote(text.replace(" ", "%s")))
        time.sleep(0.6)

    def close_popups(self):
        """The changelog after an update, and tour steps for something new."""
        for _ in range(4):
            if self.find("Neuigkeiten") or self.find("What's New"):
                self.shell("input keyevent 4")
                time.sleep(1.2)
            elif not self.tap("Tour überspringen"):
                return


def _node(match):
    def value(key):
        found = re.search(r" " + key + r'="([^"]*)"', match)
        return html.unescape(found[1]) if found else ""

    left, top, right, bottom = map(int, re.findall(r"\d+", value("bounds")))
    return dict(text=value("text"), desc=value("content-desc"), cls=value("class").split(".")[-1], pkg=value("package"),
                clickable=value("clickable") == "true", left=left, top=top, right=right, x=(left + right) // 2, y=(top + bottom) // 2)


def _read_varint(data, i):
    result = shift = 0
    while True:
        byte = data[i]
        i += 1
        result |= (byte & 127) << shift
        shift += 7
        if byte < 128:
            return result, i


def _varint(number):
    out = b""
    while number > 127:
        out += bytes([number & 127 | 128])
        number >>= 7
    return out + bytes([number])


def _field(tag, content):
    return _varint(tag) + _varint(len(content)) + content


def _preference_entries(data):
    i = 0
    while i < len(data):
        _, i = _read_varint(data, i)
        length, i = _read_varint(data, i)
        entry = data[i:i + length]
        i += length
        _, j = _read_varint(entry, 0)
        key_length, j = _read_varint(entry, j)
        yield entry[j:j + key_length].decode(), entry


# ─── Test server ──────────────────────────────────────────────────────────────

class Account:
    """A test account, logged in on the test server's API as a second device."""

    def __init__(self, name):
        answer = request("POST", "/auth/login", dict(username=name, password=password(), deviceName="devicetest", deviceType="DESKTOP"))
        if "accessToken" not in answer:
            sys.exit(f"login of {name} on the test server failed: {answer}")
        self.name, self._token = name, answer["accessToken"]

    def call(self, method, path, body=None, multipart=False):
        return request(method, path, body, self._token, multipart)


def request(method, path, body=None, token=None, multipart=False):
    """The JSON answer, or dict(http=status, error=text) for a refusal."""
    headers, data = {"User-Agent": "devicetest", "Accept": "application/json"}, None
    if token:
        headers["Authorization"] = "Bearer " + token
    if multipart:
        boundary = uuid.uuid4().hex
        headers["Content-Type"] = "multipart/form-data; boundary=" + boundary
        data = (f'--{boundary}\r\nContent-Disposition: form-data; name="request"\r\nContent-Type: application/json\r\n\r\n'
                f"{json.dumps(body)}\r\n--{boundary}--\r\n").encode()
    elif body is not None:
        headers["Content-Type"] = "application/json"
        data = json.dumps(body).encode()
    try:
        answer = urllib.request.urlopen(urllib.request.Request(TEST_SERVER + path, data, headers, method=method), timeout=20).read()
        return json.loads(answer) if answer else {}
    except urllib.error.HTTPError as error:
        return dict(http=error.code, error=error.read()[:200].decode("utf8", "replace"))


# ─── Checks ───────────────────────────────────────────────────────────────────

results = []


def check(name, passed, info=""):
    results.append(bool(passed))
    print(("PASS " if passed else "FAIL ") + name + (f" | {str(info)[:300]}" if info and not passed else ""), flush=True)


def wait_for(condition, seconds=25, pause=1.5):
    end = time.time() + seconds
    while True:
        result = condition()
        if result or time.time() > end:
            return result
        time.sleep(pause)
