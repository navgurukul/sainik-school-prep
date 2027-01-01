"""Walks through the main screens on a running emulator, as a learner would, and fails if one of them doesn't work.

  python3 -I tools/device_walk.py <app.apk> <stand-in Noodle apk>      (see tools/stand_in_app.sh)

Starts from a clean install, so never point it at a phone whose progress you want to keep: it refuses real phones.
Pictures of each screen go to smoke/.
"""
import html, re, subprocess, sys, time
from pathlib import Path

APP, NOODLE = "org.navgurukul.sainik", "org.navgurukul.noodle"
NAME = "Sainik School Prep"  # What the phone calls the app.
OUT = Path("smoke"); OUT.mkdir(exist_ok=True)
ONES = "zero one two three four five six seven eight nine".split()
TENS = "- - twenty thirty forty fifty sixty seventy eighty ninety".split()
WORDS = {f"{TENS[n // 10]} {ONES[n % 10]}": n for n in range(21, 100) if n % 10}


def adb(*args, check=True):
    r = subprocess.run(["adb", *args], capture_output=True, timeout=120)
    if check and r.returncode:
        sys.exit(f"::error::adb {' '.join(args)}: {(r.stdout + r.stderr).decode(errors='replace')[-500:]}")
    return r.stdout


def clear_log():
    """Some Android versions refuse now and then, so it tries a few times. An old line left behind does no harm."""
    for _ in range(5):
        if subprocess.run(["adb", "logcat", "-c"], capture_output=True, timeout=120).returncode == 0:
            return
        time.sleep(1)


def read_screen():
    found = []
    adb("shell", "rm", "-f", "/sdcard/walk.xml")
    adb("shell", "uiautomator", "dump", "/sdcard/walk.xml", check=False)
    for node in re.findall(r"<node[^>]*>", adb("shell", "cat /sdcard/walk.xml 2>/dev/null", check=False).decode(errors="replace")):
        at = dict(re.findall(r'([\w-]+)="([^"]*)"', node))
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", at["bounds"])[:4])
        for words in {html.unescape(at.get("text", "")), html.unescape(at.get("content-desc", ""))} - {""}:
            found.append((words, (x1 + x2) // 2, (y1 + y2) // 2))
    return found


def screen():
    """What is on the screen: (words, middle x, middle y). If one of the emulator's own apps has crashed, its message
    covers ours, so that is closed first. A message about our own app fails the walk."""
    for _ in range(5):
        found = read_screen()
        about = next((m[1] for words, _, _ in found if (m := re.fullmatch(r"(.+) (?:has stopped|keeps stopping|isn.t responding)", words))), None)
        if about is None:
            break
        if about in (NAME, APP) or crashed():
            fail(f"the phone says: {about} stopped or froze")
        close = next(((x, y) for words, x, y in found if words.lower() in ("close app", "close", "ok")), None)
        if close is None:
            break
        print(f"note: closed the phone's message that {about} stopped", flush=True)
        adb("shell", "input", "tap", *map(str, close)); time.sleep(1)
    return found


def crashed():
    log = adb("logcat", "-d").decode(errors="replace")
    hit = re.search(rf"FATAL EXCEPTION.*\n(?:.*\n){{0,2}}.*Process: {APP}|ANR in {APP}", log)
    return log[hit.start():hit.start() + 2500] if hit else None


def picture(name):
    (OUT / f"{name}.png").write_bytes(adb("exec-out", "screencap", "-p"))


def fail(why):
    picture("failed")
    print(f"::error::{why}\nOn the screen: {[w for w, _, _ in read_screen()]}\n{crashed() or 'The app did not crash.'}")
    sys.exit(1)


def find(pattern, seconds=30, scroll=False):
    """Waits for words that match all of [pattern]. [scroll] also looks further down the page."""
    end = time.time() + seconds
    while True:
        for words, x, y in screen():
            if re.fullmatch(pattern, words):
                return words, x, y
        if time.time() > end:
            fail(f"'{pattern}' did not appear")
        if scroll:
            adb("shell", "input", "swipe", str(W // 2), str(H * 6 // 10), str(W // 2), str(H * 4 // 10), "400")
        time.sleep(0.7)


def tap(pattern, **how):
    _, x, y = find(pattern, **how)
    adb("shell", "input", "tap", str(x), str(y))


def started(what, seconds=20):
    """Waits until the phone was asked to open [what]."""
    for _ in range(seconds):
        log = adb("logcat", "-d").decode(errors="replace")
        if any(what in line for line in log.splitlines() if "START u0" in line):
            return
        time.sleep(1)
    fail(f"the app did not open {what}")


def back_to_app():
    """Opens the app, and waits until it stays in front: another app that is still starting can cover it a moment later."""
    in_front = 0
    for _ in range(30):
        if f"{APP}/" in next((line for line in adb("shell", "dumpsys", "window").decode(errors="replace").splitlines() if "mCurrentFocus" in line), ""):
            in_front += 1
            if in_front == 4:
                return
        else:
            in_front = 0
            screen()  # Closes another app's crash message, if there is one.
            adb("shell", "am", "start", "-n", f"{APP}/.MainActivity")
        time.sleep(1)
    fail("the app did not come back to the front")


def step(name, say):
    picture(name); print("ok:", say, flush=True)


app, noodle = sys.argv[1:3]
if adb("shell", "getprop", "ro.kernel.qemu").strip() != b"1" and adb("shell", "getprop", "ro.boot.qemu").strip() != b"1":
    sys.exit("This is a real phone. The walk deletes the app's saved progress, so it runs on emulators only.")
adb("uninstall", APP, check=False); adb("uninstall", NOODLE, check=False)
adb("install", app); adb("install", noodle)
W, H = map(int, re.findall(r"(\d+)x(\d+)", adb("shell", "wm", "size").decode())[-1])
clear_log()

back_to_app()
tap("English", seconds=90)
find("Practice"); find("More apps"); step("1-home", "first start, English, home")

tap("Start", scroll=True)
find("Question 1 of 10"); tap(r"A\. .*", scroll=True)
find(r"Right!|Not this time\..*", scroll=True); tap("Next")
find("Question 2 of 10"); step("2-daily", "a daily question, its explanation, the next one")
tap("Back")

tap("Take a full test", scroll=True); tap("Start the test")
tap(r"A\. .*", scroll=True); tap("Fill circle A"); tap("OMR sheet")
find(r"1 of \d+ filled.*"); step("3-omr", "a full test, one circle filled on the OMR sheet")
tap("Finish the test", scroll=True); tap("Finish and see my marks", scroll=True)
find("Your marks"); step("4-marks", "the marks"); tap("Back")

tap("More apps"); find("More apps from NavGurukul"); step("5-more", "the More apps tab")
tap("Open", scroll=True); started(NOODLE); print("ok: Open starts an installed app", flush=True)
back_to_app()

tap("Numeracy", scroll=True)
question, _, _ = find(r"Tap .*, .*, then .*")
step("6-gate", "the grown-ups' gate")
for name in re.fullmatch(r"Tap (.*), (.*), then (.*)", question).groups():
    tap(str(WORDS[name.lower().replace("-", " ")]))
started("play.google.com"); print("ok: Get opens Google Play after the gate", flush=True)

back_to_app(); tap("Practice"); tap("हिंदी", scroll=False); find("अभ्यास"); step("7-hindi", "Hindi")
if crashed():
    fail("the app crashed during the walk")
print("The walk passed.")
