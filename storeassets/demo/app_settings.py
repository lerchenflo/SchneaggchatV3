#!/usr/bin/env python3
"""Change the app's saved settings on the emulator directly in its settings file, without tapping through the UI.

Usage: python3 app_settings.py server_url=test demo_mode=false
       python3 app_settings.py server_url=http://10.0.2.2:1 demo_mode=true --start

A value is true / false, a whole number or a text; server_url also takes "test" and "live". Names are
the keys in Preferencemanager.kt (PrefsKeys). Without any value the current settings are printed
(names only for texts that could be private). --start opens the app afterwards.

The app is stopped first: it keeps its settings in memory and would overwrite the file. Works on the
Android profile on screen, debug build only (run-as). The login tokens are stored elsewhere and stay.

File format: Jetpack DataStore's PreferenceMap (protobuf): one field 1 per setting, holding the name
(field 1) and the value (field 2: bool = 1, int = 3, long = 4, string = 5). Settings that are not
changed are copied byte for byte.
"""
import os
import shutil
import subprocess
import sys
import tempfile

PKG = "org.lerchenflo.schneaggchatv3mp.debug"
FILE = "files/prefs.preferences_pb"
SERVERS = {"test": "https://schneaggchattest.lerchenflo.eu", "live": "https://schneaggchat.lerchenflo.eu"}
PRINTABLE = {"server_url", "map_style_name", "last_started_version", "events_view_mode"}

ADB = shutil.which("adb") or os.path.expanduser("~/Library/Android/sdk/platform-tools/adb")


# ─── Protobuf ────────────────────────────────────────────────────────────────

def varint(number):
    out = bytearray()
    while True:
        low, number = number & 0x7F, number >> 7
        out.append(low | (0x80 if number else 0))
        if not number:
            return bytes(out)


def read_varint(data, pos):
    number = shift = 0
    while True:
        byte = data[pos]
        number |= (byte & 0x7F) << shift
        pos, shift = pos + 1, shift + 7
        if not byte & 0x80:
            return number, pos


def fields(data):
    """(field number, wire type, content) of every field in a message."""
    pos = 0
    while pos < len(data):
        tag, pos = read_varint(data, pos)
        wire = tag & 7
        if wire == 0:
            value, pos = read_varint(data, pos)
        else:
            if wire == 2:
                length, pos = read_varint(data, pos)
            elif wire in (1, 5):
                length = 8 if wire == 1 else 4
            else:
                sys.exit(f"unknown data in the settings file (wire type {wire}), nothing changed")
            value, pos = data[pos:pos + length], pos + length
        yield tag >> 3, wire, value


def block(number, content):
    return varint(number << 3 | 2) + varint(len(content)) + content


def decode(data):
    """Setting name -> its value message, still encoded."""
    settings = {}
    for _, _, entry in fields(data):
        parts = {number: content for number, _, content in fields(entry)}
        settings[parts[1].decode()] = parts.get(2, b"")
    return settings


def encode(settings):
    return b"".join(block(1, block(1, name.encode()) + block(2, value)) for name, value in settings.items())


def encode_value(value, old):
    """`old`: the value stored so far; a whole number keeps its type (int or long)."""
    if isinstance(value, bool):
        return varint(1 << 3) + varint(int(value))
    if isinstance(value, int):
        number = next((n for n, _, _ in fields(old or b"")), None)
        if number not in (3, 4):
            sys.exit("a number can only replace a number that is stored already (int or long is unknown)")
        return varint(number << 3) + varint(value % (1 << 64))
    return block(5, value.encode())


# ─── Emulator ────────────────────────────────────────────────────────────────

def adb(*args, binary=False):
    result = subprocess.run([ADB, *args], capture_output=True)
    if result.returncode != 0:
        sys.exit(f"adb {' '.join(args[:2])} failed: {(result.stderr or result.stdout).decode().strip()}")
    return result.stdout if binary else result.stdout.decode().strip()


def run_as():
    # run-as alone always takes the owner (user 0), also while another profile is on screen
    return ["run-as", PKG, "--user", adb("shell", "am", "get-current-user")]


def read_settings():
    return decode(adb("exec-out", *run_as(), "cat", FILE, binary=True))


def write_settings(**changes):
    """Stops the app and stores [changes]; the app reads them at its next start."""
    adb("shell", "am", "force-stop", PKG)
    settings = read_settings()
    for name, value in changes.items():
        settings[name] = encode_value(value, settings.get(name))

    remote = "/data/local/tmp/prefs.preferences_pb"
    with tempfile.NamedTemporaryFile() as local:
        local.write(encode(settings))
        local.flush()
        adb("push", local.name, remote)
    adb("shell", *run_as(), "cp", remote, FILE)
    adb("shell", "rm", remote)

    stored = read_settings()
    if any(stored.get(name) != settings[name] for name in changes):
        sys.exit("the settings file was not changed")


# ─── Command line ────────────────────────────────────────────────────────────

def parse(text):
    name, separator, value = text.partition("=")
    if not separator:
        sys.exit(f"'{text}' is not name=value")
    if name == "server_url":
        return name, SERVERS.get(value, value)
    if value in ("true", "false"):
        return name, value == "true"
    return name, int(value) if value.lstrip("-").isdigit() else value


def show(name, value):
    number, _, content = next(iter(fields(value)), (None, None, b""))
    if number == 1:
        return str(bool(content)).lower()
    if number in (3, 4):
        return str(content)
    return content.decode() if number == 5 and name in PRINTABLE else "(set)"


def main():
    changes = dict(parse(arg) for arg in sys.argv[1:] if not arg.startswith("--"))
    if changes:
        write_settings(**changes)
    else:
        for name, value in sorted(read_settings().items()):
            print(f"{name} = {show(name, value)}")
    if "--start" in sys.argv:
        adb("shell", "am", "start", "-n", f"{PKG}/org.lerchenflo.androidApp.MainActivity")


if __name__ == "__main__":
    main()
