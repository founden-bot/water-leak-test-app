"""Walks through the installed app on an emulator the way a person does, checks what each screen says, and keeps pictures of them."""
import re, subprocess, sys, time, xml.etree.ElementTree as ET

OUT = sys.argv[1]
APP = "now.waterdamagerepair.leaktest"


def adb(*args, binary=False):
    out = subprocess.run(["adb", *args], capture_output=True, timeout=60).stdout
    return out if binary else out.decode(errors="replace")


def nodes():
    # A screen that counts seconds is never idle, which the dump waits for: it is asked again.
    for _ in range(8):
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
        try:
            root = ET.fromstring(adb("exec-out", "cat", "/sdcard/ui.xml"))
        except ET.ParseError:
            time.sleep(1)
            continue
        adb("shell", "rm", "-f", "/sdcard/ui.xml")
        found = []
        for n in root.iter("node"):
            box = [int(v) for v in re.findall(r"-?\d+", n.get("bounds", ""))]
            for words in {n.get("text"), n.get("content-desc")} - {"", None}:
                found.append((words, box))
            if n.get("class") == "android.widget.EditText":
                found.append(("EDIT", box))
        return found
    shot("unreadable")
    sys.exit("the screen could not be read")


def find(words, seconds=15, last=False):
    until = time.time() + seconds
    while True:
        seen = nodes()
        hits = [b for w, b in seen if (words.search(w) if isinstance(words, re.Pattern) else w == words) and b[3] > b[1]]
        if hits:
            return hits[-1 if last else 0]
        if time.time() > until:
            shot("missing")
            sys.exit(f"not on the screen: {words}\n" + "\n".join(w for w, _ in seen))
        time.sleep(0.7)


def tap(words, times=1, **how):
    box = find(words, **how)
    for _ in range(times):
        adb("shell", "input", "tap", str((box[0] + box[2]) // 2), str((box[1] + box[3]) // 2))
    time.sleep(1.2)
    print("tapped", words if isinstance(words, str) else words.pattern)


def shot(name):
    time.sleep(1)
    open(f"{OUT}/{name}.png", "wb").write(adb("exec-out", "screencap", "-p", binary=True))
    print("picture", name)


def scroll(up=False):
    w, h = map(int, re.findall(r"(\d+)x(\d+)", adb("shell", "wm", "size"))[-1])
    a, b = (0.35, 0.75) if up else (0.72, 0.3)
    adb("shell", "input", "swipe", str(w // 2), str(int(h * a)), str(w // 2), str(int(h * b)), "500")
    time.sleep(1.2)


def scroll_to(words):
    for _ in range(8):
        if any((words.search(w) if isinstance(words, re.Pattern) else w == words) for w, _ in nodes()):
            return
        scroll()
    find(words, 1)


def back():
    adb("shell", "input", "keyevent", "BACK")
    time.sleep(1.2)


def write(digits):
    tap("EDIT")
    adb("shell", "input", "text", digits)
    time.sleep(1)


def hide_keyboard():
    if "mInputShown=true" in adb("shell", "dumpsys", "input_method"):
        back()


def start(*extra, first="Is there a water leak?"):
    adb("shell", "am", "start", "-W", "-n", f"{APP}/.MainActivity", *extra)
    find(first, 40)


def opened(words, path):
    adb("logcat", "-c")
    tap(words)
    time.sleep(3)
    went = re.findall(r"START u0 .*?dat=(\S+)", adb("logcat", "-d", "ActivityTaskManager:I", "*:S"))
    print("opened", went)
    assert any("waterdamagerepair.now" in o for o in went), f"{words} opened nothing"
    adb("shell", "am", "force-stop", "com.android.chrome")
    adb("shell", "am", "start", "-W", "-n", f"{APP}/.MainActivity")
    time.sleep(1.5)


demo = ["shell", "am", "broadcast", "-a", "com.android.systemui.demo", "-e", "command"]
adb("shell", "settings", "put", "global", "sysui_demo_allowed", "1")
time.sleep(3)
adb(*demo, "enter")
adb(*demo, "clock", "-e", "hhmm", "0941")
adb(*demo, "battery", "-e", "level", "100", "-e", "plugged", "false")
adb(*demo, "network", "-e", "wifi", "show", "-e", "level", "4", "-e", "fully", "true")
adb(*demo, "notifications", "-e", "visible", "false")
adb("shell", "pm", "clear", APP)
adb("logcat", "-c")


def first_test():
    """A test from the first tap to the running clock."""
    start()
    shot("home")
    tap("Results")
    find("No tests yet")
    shot("empty")
    tap("Check")
    tap("Start the test")
    find("Turn off everything that uses water")
    shot("off")
    tap("Everything is off")
    find("Find your water meter")
    shot("meter")
    scroll_to("Next")
    tap("It is moving")
    scroll_to("Next")
    shot("dial")
    tap("Next")
    find("Type the first reading")
    scroll_to("Start the clock")
    tap("Start the clock")
    scroll(up=True)
    find(re.compile("^Type the digits you see"))
    write("48210.4")
    shot("first")
    hide_keyboard()
    scroll_to("Start the clock")
    shot("wait")
    tap("Start the clock")
    tap(re.compile("^Allow$"))
    find("Use no water until the clock stops")
    find("You can close the app. It reminds you when it is time.")
    shot("running")
    alarms = adb("shell", "dumpsys", "alarm")
    assert f"{APP}/.ClockReceiver" in alarms or f"{APP}/{APP}.ClockReceiver" in alarms or "ClockReceiver" in alarms, "no alarm was set"
    scroll_to("See the result")
    write("48210.2")
    hide_keyboard()
    scroll_to("See the result")
    tap("See the result")
    find(re.compile("^This is lower than the first reading, 48210.4"))
    scroll_to("Stop this test")
    tap("Stop this test")
    tap("No")
    back()
    find(re.compile(r"^(2 h|1 h 59 min) left$"))
    shot("home-running")


def leak_found():
    """Two hours later: the reminder's own screen, a leak of 0.6 gallons an hour, and the test with the main valve shut."""
    adb("shell", "am", "force-stop", APP)
    start("--ez", "demo", "true", first="Is there a water leak?")
    find("Time for the second reading")
    tap("Open the running test")
    find("Read the meter again")
    write("48211.6")
    shot("second")
    hide_keyboard()
    scroll_to("See the result")
    tap("See the result")
    find("Water is leaking")
    find(re.compile(r"^14(\.\d)?$"))
    shot("leak")
    tap("Use my own price")
    shot("price")
    tap("Cancel")
    scroll_to("Find where it is")
    tap("Find where it is")
    find(re.compile("^Shut the main valve where"))
    shot("where")
    scroll_to("Test with the main valve shut")
    tap("Test with the main valve shut")
    find("Meter test, main valve shut")
    shot("shut")
    tap("Everything is off")
    scroll_to("Next")
    tap("Next")
    write("731.25")
    hide_keyboard()
    tap("Cubic feet")
    scroll_to("Start the clock")
    tap("30 minutes")
    tap("Start the clock")
    scroll_to("See the result")
    write("731.25")
    hide_keyboard()
    scroll_to("See the result")
    tap("See the result")
    find("The meter stood still")
    shot("inside")
    tap("Check")
    scroll_to("Listen for the leak")
    tap("Listen for the leak")
    find("Loudest")
    shot("spots")


def other_tests():
    """The toilet, the drip, the listening and what to do now."""
    adb("shell", "am", "force-stop", APP)
    start()
    scroll_to("Listen for the leak")
    shot("home-more")
    tap("Toilet test")
    find("Take the lid off the tank.")
    shot("toilet")
    tap("Start 10 minutes")
    find("Don't flush yet")
    shot("toilet-running")
    back()
    scroll_to("Dripping faucet")
    tap("Dripping faucet")
    tap("Drop", times=8)
    find("8 drops counted")
    shot("drip")
    scroll_to("Save the result")
    tap("Save the result")
    find("Saved in Results")
    back()
    scroll_to("Listen for the leak")
    tap("Listen for the leak")
    tap("Start listening")
    tap(re.compile("^While using the app$"))
    find("Loudness")
    for n in range(1, 4):
        tap("Save this spot")
        find(f"Spot {n}", 12)
    shot("listen")
    tap("Stop")
    back()
    scroll(up=True)
    scroll(up=True)
    tap("Water coming out right now?")
    find(re.compile("^Shut off the main water valve"))
    shot("now")
    scroll_to("Repair help on our website")
    opened("Repair help on our website", "/plumbing")
    back()


def results_and_help():
    """What was saved, the help, and the dark screens."""
    adb("shell", "am", "force-stop", APP)
    start()
    tap("Results")
    find(re.compile(r"^Leak: 14(\.\d)? gallons a day$"))
    shot("results")
    tap("Get it fixed")
    find("Money off your water bill")
    shot("fix")
    opened("Help with the repair", "/plumbing")
    opened("Money off your water bill", "/water-bill")
    tap("About this app")
    shot("about")
    scroll_to("Privacy policy")

    adb("shell", "cmd", "uimode", "night", "yes")
    time.sleep(2)
    tap("Results")
    shot("dark-results")
    tap("Check")
    shot("dark-home")
    adb("shell", "cmd", "uimode", "night", "no")
    time.sleep(2)


def spanish():
    """Spanish, on the app's own language setting."""
    adb("shell", "cmd", "locale", "set-app-locales", APP, "--locales", "es")
    time.sleep(2)
    start(first="¿Hay una fuga de agua?")
    shot("es-home")
    tap("Resultados")
    shot("es-results")
    tap("Reparar")
    find("Ayuda con la reparación")
    shot("es-fix")
    tap("Revisar")
    tap("¿Está saliendo agua ahora mismo?")
    shot("es-now")
    back()
    tap("Empezar la prueba")
    tap("Todo está cerrado")
    find("Busca tu medidor de agua")
    scroll_to("Siguiente")
    tap("Se mueve")
    scroll_to("Siguiente")
    shot("es-dial")
    tap("Siguiente")
    find("Escribe la primera lectura")
    write("48210.4")
    hide_keyboard()
    scroll_to("Iniciar el reloj")
    tap("Iniciar el reloj")
    find("No uses agua hasta que pare el reloj")
    shot("es-running")
    adb("shell", "am", "force-stop", APP)
    start("--ez", "demo", "true", first="¿Hay una fuga de agua?")
    tap("Ver la prueba en marcha")
    find("Lee el medidor otra vez")
    write("48211.6")
    hide_keyboard()
    scroll_to("Ver el resultado")
    tap("Ver el resultado")
    find("Hay una fuga de agua")
    shot("es-leak")
    tap("Revisar")
    scroll_to("Escuchar la fuga")
    tap("Escuchar la fuga")
    shot("es-spots")
    adb("shell", "cmd", "locale", "set-app-locales", APP, "--locales", "en-US")
    time.sleep(2)


def large_and_tablet():
    """Large letters, and two tablets."""
    adb("shell", "settings", "put", "system", "font_scale", "1.5")
    time.sleep(2)
    adb("shell", "am", "force-stop", APP)
    start()
    shot("large-home")
    adb("shell", "settings", "put", "system", "font_scale", "1.0")
    for name, size, density in (("tablet7", "1200x1920", "320"), ("tablet10", "1600x2560", "320")):
        adb("shell", "wm", "size", size)
        adb("shell", "wm", "density", density)
        time.sleep(3)
        adb("shell", "am", "force-stop", APP)
        start()
        shot(name + "-home")
        tap("Results")
        shot(name + "-results")
    adb("shell", "wm", "size", "reset")
    adb("shell", "wm", "density", "reset")


# Every part is walked even when one before it stopped, so one run shows everything that is wrong.
stopped = []
for part in (first_test, leak_found, other_tests, results_and_help, spanish, large_and_tablet):
    print("--", part.__name__)
    try:
        part()
    except (SystemExit, AssertionError) as why:
        print("STOPPED", part.__name__, why)
        stopped.append(part.__name__)
        shot("stopped-" + part.__name__)
        adb("shell", "wm", "size", "reset")
        adb("shell", "wm", "density", "reset")
        adb("shell", "settings", "put", "system", "font_scale", "1.0")
        adb("shell", "am", "force-stop", APP)

crashes = [l for l in adb("logcat", "-d", "-b", "crash").splitlines() if APP in l]
assert not crashes, "\n".join(crashes[:20])
assert not stopped, "stopped in: " + ", ".join(stopped)
print("walked every screen")
