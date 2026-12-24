"""Logs a test account in on an emulator, always on the test server.

Usage: python3 scripts/devicetest/login.py <avd> <android user> <account>
       python3 scripts/devicetest/login.py Pixel_7 0 claude
"""
import sys
import time

from common import Phone, password


def main():
    avd, user, account = sys.argv[1:4]
    phone = Phone(avd, user)
    phone.use_test_server()
    while phone.tap("Allow") or phone.tap("Zulassen"):  # notification permission of a fresh install
        pass

    fields = [n for n in phone.nodes() if n["cls"] == "EditText"]
    if len(fields) != 2:
        sys.exit(f"no login form, already logged in? screen: {phone.texts()}")
    if not (phone.sees("est server") or phone.sees("estserver") or phone.sees("Testmodus")):
        sys.exit("stopped: the app is not on the test server")  # never type the password elsewhere
    title = next(n["text"] for n in phone.nodes() if n["text"] and "erver" not in n["text"])
    for field, value in zip(fields, (account, password())):
        phone.tap_at(field["x"], field["y"])
        phone.type(value)
    button = max((n for n in phone.nodes() if n["text"] == title), key=lambda n: n["y"])
    phone.tap_at(button["x"], button["y"])

    for _ in range(12):
        time.sleep(1.5)
        # Never save the test password in a Google account
        if phone.tap("Not now") or phone.tap("Nicht jetzt"):
            print("save-password prompt was shown")
        elif not any(n["cls"] == "EditText" and n["text"] == account for n in phone.nodes()):
            break
    phone.close_popups()
    print("screen:", phone.texts()[:12])


if __name__ == "__main__":
    main()
