"""Run against a fresh debug install on an unlocked test device. No user data is cleared."""
from pathlib import Path
import re
import subprocess
import time
import xml.etree.ElementTree as ET

PACKAGE = "dev.tiffin.app"
VIDEO = "/sdcard/tiffin-flow.mp4"


def adb(*args):
    return subprocess.check_output(["adb", *args], timeout=12).decode()


def launch():
    adb("shell", "am", "force-stop", PACKAGE)
    adb("shell", "am", "start", "-W", "-n", PACKAGE + "/.MainActivity")


def locate(label, tap=False, scroll=False):
    for attempt in range(5):
        adb("shell", "uiautomator", "dump", "/sdcard/tiffin-window.xml")
        root = ET.fromstring(adb("exec-out", "cat", "/sdcard/tiffin-window.xml"))
        for node in root.iter("node"):
            if node.get("package") == PACKAGE and node.get("text") == label:
                if tap:
                    a, b, c, d = map(int, re.findall(r"\d+", node.get("bounds")))
                    adb("shell", "input", "tap", str((a+c)//2), str((b+d)//2))
                return
        if scroll and attempt:
            width, height = map(int, re.findall(r"(\d+)x(\d+)", adb("shell", "wm", "size"))[-1])
            adb("shell", "input", "swipe", str(width//2), str(height*3//4),
                str(width//2), str(height//3), "350")
        time.sleep(.3)
    raise AssertionError("Missing " + label)


if __name__ == "__main__":
    if Path("tiffin-flow.mp4").exists() or adb("shell", "if [ -f /sdcard/tiffin-flow.mp4 ]; then echo exists; fi").strip():
        raise SystemExit("Move the previous tiffin-flow.mp4 before recording.")
    if adb("shell", "pidof screenrecord || true").strip():
        raise SystemExit("A recording is already running.")
    for _ in range(2):
        launch()
        locate("Kitchens near you")
    recorder = subprocess.Popen(["adb", "shell", "screenrecord", "--time-limit", "85", VIDEO])
    try:
        time.sleep(1)
        launch()
        locate("Maybe later", tap=True, scroll=True)
        locate("Meera’s Rasoi", tap=True)
        locate("Subscribe", tap=True)
        locate("₹249 a month", scroll=True)
        locate("Start trial for ₹1", tap=True, scroll=True)
        locate("Palak paneer", scroll=True)
        launch()
        locate("PLUS ACTIVE")
        locate("Meera’s Rasoi", tap=True)
        locate("Palak paneer", scroll=True)
        time.sleep(2)
    finally:
        if recorder.poll() is None:
            pid = adb("shell", "pidof screenrecord || true").strip()
            if pid.isdigit():
                adb("shell", "kill", "-2", pid)
        recorder.wait(timeout=90)
    adb("pull", VIDEO, "tiffin-flow.mp4")
    print("Passed third launch, purchase and force-stop checks. Review tiffin-flow.mp4.")
