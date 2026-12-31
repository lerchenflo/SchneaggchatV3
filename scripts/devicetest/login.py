"""Changes the server and logs in on an emulator, by itself: no tapping through the login screen.

Usage: python3 scripts/devicetest/login.py <avd> <android user> <account> [--server URL] [--password PW] [--apk FILE]
       python3 scripts/devicetest/login.py Pixel_7 0 claude
       python3 scripts/devicetest/login.py Pixel_7 10 rider1 --server http://10.0.2.2:18090 --password <pw> --apk app.apk

Without --server it is the test server with the password from storeassets/demo/.test-accounts. That password is
never typed on another server, a local one (seen from the emulator: 10.0.2.2) needs its own --password.
--apk installs this build first. Already logged in: the server is changed and the app opened, nothing else.
"""
import argparse
import re
import sys
import time

from common import TEST_SERVER, Phone, password


def arguments():
    """What was typed in the command line, checked.
    Keywords: arguments, options, command line, server, password, account
    """
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("avd")
    parser.add_argument("user", help="Android profile, 0 is the owner")
    parser.add_argument("account")
    parser.add_argument("--server", default=TEST_SERVER)
    parser.add_argument("--password")
    parser.add_argument("--apk")
    args = parser.parse_args()
    args.server = args.server.rstrip("/")
    if args.server != TEST_SERVER:
        if not re.match(r"http://(10\.0\.2\.2|127\.0\.0\.1|localhost)(:\d+)?$", args.server):
            parser.error("only the test server or one on this computer (http://10.0.2.2:<port>)")
        if not args.password:
            parser.error("another server needs its own --password")
    return args


def login_fields(phone):
    """The two text fields of the login screen from top to bottom, None on any other screen.
    Keywords: login, form, fields, screen, logged in
    """
    fields = [n for n in phone.nodes() if n["cls"] == "EditText"]
    return fields if len(fields) == 2 else None


def main():
    args = arguments()
    phone = Phone(args.avd, args.user)
    if args.apk:
        phone.install(args.apk)
    if not phone.has_settings():
        phone.start()  # a fresh install has none before its first start
    phone.use_server(args.server)
    while phone.tap("Allow") or phone.tap("Zulassen"):  # notification permission of a fresh install
        pass

    fields = login_fields(phone)
    if fields is None:
        phone.close_popups()
        print("no login form, already logged in? screen:", phone.texts()[:12])
        return
    if args.server == TEST_SERVER and not (phone.sees("est server") or phone.sees("estserver") or phone.sees("Testmodus")):
        sys.exit("stopped: the app is not on the test server")  # never type the password elsewhere
    title = next(n["text"] for n in phone.nodes() if n["text"] and "erver" not in n["text"])
    for field, value in zip(fields, (args.account, args.password or password())):
        phone.tap_at(field["x"], field["y"])
        phone.type(value)
    phone.shell("input keyevent 111")  # closes the keyboard, it can lie over the button
    time.sleep(1)
    button = max((n for n in phone.nodes() if n["text"] == title), key=lambda n: n["y"])
    phone.tap_at(button["x"], button["y"])

    for _ in range(12):
        time.sleep(1.5)
        # Never save the test password in a Google account
        if phone.tap("Not now") or phone.tap("Nicht jetzt"):
            print("save-password prompt was shown")
        elif not any(n["cls"] == "EditText" and n["text"] == args.account for n in phone.nodes()):
            break
    else:
        sys.exit(f"login did not work, screen: {phone.texts()}")
    phone.close_popups()
    print("screen:", phone.texts()[:12])


if __name__ == "__main__":
    main()
