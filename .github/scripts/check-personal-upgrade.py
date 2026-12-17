"""In-place debug upgrade on a disposable Android emulator, before instrumentation."""
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path

PKG = "com.shlemko.upckpcalendar.beta.personaltest"
PREFS = "shared_prefs/calendar_settings.xml"
SEED = b"""<map>
<string name="language">en</string>
<int name="theme" value="2" />
<int name="calendar_style" value="1" />
<int name="reminder_minutes" value="557" />
<boolean name="daily_reminder" value="true" />
<boolean name="seasonal" value="true" />
<boolean name="church_first" value="false" />
<set name="favorite_old_dates"><string>12-25</string><string>pascha:0</string></set>
</map>"""


def adb(*args, data=None):
    return subprocess.run(["adb", *args], input=data, stdout=subprocess.PIPE,
                          check=True, timeout=120).stdout.decode().strip()


def apk(root):
    path, = Path(root).glob("app/build/outputs/apk/debug/*.apk")
    return str(path)


def values(xml):
    return {node.attrib["name"]: (node.tag, node.get("value"), node.text.strip()
            if node.tag == "string" else "", sorted(n.text for n in node))
            for node in ET.fromstring(xml)}


def launch(label):
    result = adb("shell", "am", "start", "-W", "-n",
                 PKG + "/com.shlemko.upckpcalendar.MainActivity")
    if "Status: ok" not in result:
        raise RuntimeError(result)
    print(label, *[line for line in result.splitlines()
                    if line.startswith(("LaunchState:", "TotalTime:", "WaitTime:"))], flush=True)
    time.sleep(3)


def verify(version, code):
    details = adb("shell", "dumpsys", "package", PKG)
    if "versionCode=" + code + " " not in details or "versionName=" + version not in details:
        raise RuntimeError("Unexpected installed version: " + version)
    launch(version + " after install")
    activities = adb("shell", "dumpsys", "activity", "activities")
    if not any(PKG in line and "MainActivity" in line and "resumedactivity" in line.lower()
               for line in activities.splitlines()):
        raise RuntimeError("Calendar failed to reach foreground: " + version)
    adb("shell", "input", "keyevent", "HOME")
    time.sleep(1)
    if code == "42040":
        launch(version + " after HOME")
        memory = adb("shell", "dumpsys", "meminfo", PKG)
        print("Post-resume debug memory (KiB):", *[line.strip() for line in memory.splitlines()
                                                     if "TOTAL PSS:" in line], flush=True)
        # Test grant, process restart on revoke, and permission restoration only
        # on the isolated, seeded emulator install. Never target the release ID.
        notification = "android.permission.POST_NOTIFICATIONS"
        for operation, expected in [("grant", "granted=true"), ("revoke", "granted=false"),
                                    ("grant", "granted=true")]:
            adb("shell", "pm", operation, PKG, notification)
            launch("Notification permission " + operation)
            lines = adb("shell", "dumpsys", "package", PKG).splitlines()
            if not any(notification + ":" in line and expected in line for line in lines):
                raise RuntimeError("Runtime permission state did not change: " + operation)
        adb("shell", "input", "keyevent", "HOME")
        time.sleep(1)
    adb("shell", "am", "force-stop", PKG)
    actual = values(adb("exec-out", "run-as", PKG, "cat", PREFS))
    for key, value in values(SEED).items():
        if actual.get(key) != value:
            raise RuntimeError(f"{version}: changed {key}: {actual.get(key)}")
    print(version, "foreground launch and eight persisted fields OK", flush=True)


if adb("shell", "getprop", "ro.kernel.qemu") != "1":
    raise RuntimeError("Disposable emulator required")
adb("install", "-t", apk("baseline422"))
adb("shell", "run-as", PKG, "mkdir", "-p", "shared_prefs")
adb("shell", "-T", "run-as", PKG, "tee", PREFS, data=SEED)
verify("4.2.2", "42029")
adb("install", "-r", "-t", apk("."))
verify("4.2.4-personal", "42040")
adb("uninstall", PKG)
