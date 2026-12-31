#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Drive the real app in an emulator and take real screenshots.

Small screen: 360x640dp (720x1280 px at 320dpi) + font scale 1.3.
Every step dumps the UI tree to shots/NN-*.txt so a failed tap is visible.
"""
import os, re, subprocess, sys, time
import xml.etree.ElementTree as ET

OUT = "shots"
os.makedirs(OUT, exist_ok=True)
n = [0]

CONTINUE = ["وزّع الأدوار وابدأ", "يلا", "تمام", "كمّل", "بعدين", "استمر", "جاهز",
            "ابدأ", "دوري ·", "سلّم", "التالي", "متابعة"]


def sh(cmd, timeout=25):
    try:
        return subprocess.run(cmd, shell=True, capture_output=True, text=True,
                              timeout=timeout)
    except subprocess.TimeoutExpired:
        print("TIMEOUT:", cmd, flush=True)
        return subprocess.CompletedProcess(cmd, 1, "", "timeout")


def shb(cmd, timeout=30):
    try:
        return subprocess.run(cmd, shell=True, capture_output=True, timeout=timeout).stdout
    except subprocess.TimeoutExpired:
        print("TIMEOUT(bytes):", cmd, flush=True)
        return b""


LAST = {"nodes": []}


def dump(retries=3):
    for attempt in range(retries):
        sh("adb shell uiautomator dump --compressed /sdcard/ui.xml", 15)
        r = sh("adb pull /sdcard/ui.xml /tmp/ui.xml", 15)
        try:
            tree = ET.parse("/tmp/ui.xml")
        except Exception:
            time.sleep(0.7)
            continue
        nodes = []
        for node in tree.iter("node"):
            t = node.get("text") or ""
            d = node.get("content-desc") or ""
            b = node.get("bounds") or ""
            c = node.get("clickable") or ""
            if t.strip() or d.strip() or c == "true":
                nodes.append((t, d, b + ("|c" if c == "true" else "")))
        if nodes:
            LAST["nodes"] = nodes
            return nodes
        time.sleep(0.7)
    print("DUMP-FAILED", flush=True)
    return LAST["nodes"]
    out = []
    for node in tree.iter("node"):
        t = node.get("text") or ""
        d = node.get("content-desc") or ""
        b = node.get("bounds") or ""
        if t.strip() or d.strip():
            out.append((t, d, b))
    return out


def center(b):
    m = re.findall(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", b)
    if not m:
        return None
    x1, y1, x2, y2 = map(int, m[0])
    return (x1 + x2) // 2, (y1 + y2) // 2


def clickable_rects():
    """كل العناصر القابلة للضغط كـ (x1,y1,x2,y2)."""
    sh("adb shell uiautomator dump --compressed /sdcard/ui.xml", 15)
    sh("adb pull /sdcard/ui.xml /tmp/ui.xml", 15)
    out = []
    try:
        tree = ET.parse("/tmp/ui.xml")
    except Exception:
        return out
    for node in tree.iter("node"):
        if (node.get("clickable") or "") != "true":
            continue
        m = re.findall(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds") or "")
        if m:
            out.append(tuple(map(int, m[0])))
    return out


def tap_container_of(px, py):
    """يدوس على أصغر عنصر قابل للضغط حاوي النقطة دي (الزرار الحاوي مش الدايرة)."""
    rects = [r for r in clickable_rects()
             if r[0] <= px <= r[2] and r[1] <= py <= r[3]]
    if not rects:
        return False
    rects.sort(key=lambda r: (r[2] - r[0]) * (r[3] - r[1]))
    x1, y1, x2, y2 = rects[0]
    sh("adb shell input tap %d %d" % ((x1 + x2) // 2, (y1 + y2) // 2))
    time.sleep(1.3)
    return True


def tap_clickable_low(min_y=850):
    nodes = dump()
    best = None
    for t, d, b in nodes:
        if not b.endswith("|c"):
            continue
        m = re.findall(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", b)
        if not m:
            continue
        x1, y1, x2, y2 = map(int, m[0])
        if y1 < min_y or (x2 - x1) < 60:
            continue
        if best is None or y1 < best[1]:
            best = ((x1 + x2) // 2, y1, (y1 + y2) // 2)
    if best:
        sh("adb shell input tap %d %d" % (best[0], best[2]))
        time.sleep(1.3)
        return True
    return False


def tap_avatar_inside():
    """يلاقي دايرة اللاعب ويدوس على الزرار الحاوي ليها."""
    nodes = dump()
    best = None
    for t, d, b in nodes:
        if not (t.strip() or d.strip()) or len(t.strip()) > 2:
            continue
        m = re.findall(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", b)
        if not m:
            continue
        x1, y1, x2, y2 = map(int, m[0])
        area = (x2 - x1) * (y2 - y1)
        if area > 2000 and (best is None or area > best[0]):
            best = (area, (x1 + x2) // 2, (y1 + y2) // 2)
    if best and tap_container_of(best[1], best[2]):
        return True
    return tap_avatar() or tap_clickable_low()


def tap_avatar():
    """أكبر دايرة في شاشة التسليم = دور اللاعب اللي جايب الموبايل."""
    nodes = dump()
    best = None
    for t, d, b in nodes:
        if (t.strip() or d.strip()) and len(t.strip()) <= 2:
            m = re.findall(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", b)
            if not m:
                continue
            x1, y1, x2, y2 = map(int, m[0])
            area = (x2 - x1) * (y2 - y1)
            if area > 2000 and (best is None or area > best[0]):
                best = (area, (x1 + x2) // 2, (y1 + y2) // 2)
    if best:
        sh("adb shell input tap %d %d" % (best[1], best[2]))
        time.sleep(1.2)
        return True
    return False


def wait_for(needle, timeout=25):
    end = time.time() + timeout
    while time.time() < end:
        nodes = dump()
        for t, d, b in nodes:
            if needle in t or needle in d:
                return True
        time.sleep(1.0)
    print("WAIT-FAILED:", needle, flush=True)
    return False


def shot(name):
    n[0] += 1
    base = "%s/%02d-%s" % (OUT, n[0], name)
    with open(base + ".png", "wb") as f:
        f.write(shb("adb exec-out screencap -p"))
    with open(base + ".txt", "w") as f:
        for t, d, b in dump():
            f.write("%r | %r | %s\n" % (t, d, b))
    print("shot", base)


def tap_first_clickable(min_y=100, max_y=1030, skip=0):
    rects = [r for r in clickable_rects() if r[1] >= min_y and r[3] <= max_y]
    rects.sort(key=lambda r: r[1])
    if len(rects) > skip:
        x1, y1, x2, y2 = rects[skip]
        sh("adb shell input tap %d %d" % ((x1 + x2) // 2, (y1 + y2) // 2))
        time.sleep(1.2)
        return True
    return False


def crash_tail(tag):
    """أي أثر لكراش أو إعادة تشغيل النشاط، من crash buffer ومن الـmain."""
    c = sh("adb logcat -d -b crash").stdout.strip()
    m = sh("adb logcat -d -v brief | grep -iE 'AndroidRuntime|FATAL EXCEPTION|Force finishing|"
           "ActivityTaskManager.*monkeybomb|ANR in' | tail -40").stdout.strip()
    if c or m:
        with open("shots/crash-%s.txt" % tag, "w") as f:
            f.write("== crash buffer ==\n" + c[:6000] + "\n== main ==\n" + m[:4000])
        print("CRASH/LOG", tag, flush=True)
        return True
    return False


def tap_text(needle, idx=0, scroll=True):
    for attempt in range(2):
        nodes = dump()
        hits = [(t, d, b) for (t, d, b) in nodes if needle in t or needle in d]
        if len(hits) > idx:
            c = center(hits[idx][2])
            if c:
                sh("adb shell input tap %d %d" % c)
                time.sleep(1.3)
                return True
        if not scroll:
            return False
        sh("adb shell input swipe 360 950 360 450 260")
        time.sleep(0.8)
    return False


def tap_bottom():
    """Last resort: tap the bottom-most wide clickable thing."""
    nodes = dump()
    best = None
    for t, d, b in nodes:
        m = re.findall(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", b)
        if not m:
            continue
        x1, y1, x2, y2 = map(int, m[0])
        if y2 - y1 < 40 or x2 - x1 < 300:
            continue
        if best is None or y1 > best[1]:
            best = ((x1 + x2) // 2, (y1 + y2) // 2, y1)
    if best:
        sh("adb shell input tap %d %d" % (best[0], best[1]))
        time.sleep(1.4)
        return True
    return False


def advance(limit=25):
    for _ in range(limit):
        moved = False
        for label in CONTINUE:
            if tap_text(label):
                moved = True
                break
        if not moved and not tap_bottom():
            return False
    return True


def scroll_top():
    for _ in range(3):
        sh("adb shell input swipe 360 400 360 1000 200")
    time.sleep(0.5)


def launch(target):
    """يفتح شاشة معينة بالـextra اللي في فرع shots، من غير أي دوس أعمى."""
    sh("adb shell am force-stop com.monkeybomb.game")
    time.sleep(0.8)
    if target:
        sh('adb shell am start -n com.monkeybomb.game/.MainActivity --es mb_shot %s' % target)
    else:
        sh('adb shell am start -n com.monkeybomb.game/.MainActivity')
    time.sleep(3.4)


def capture(target, scrolls=0):
    sh("adb logcat -c")
    launch(target)
    for _ in range(scrolls):
        sh("adb shell input swipe 360 1000 360 520 300")
        time.sleep(0.9)
    shot(target or "home")
    # لو التطبيق وقع، السبب يبان في الـlog
    crash = sh("adb logcat -d -b crash").stdout.strip()
    if crash:
        with open("shots/%02d-crash.txt" % n[0], "w") as f:
            f.write(crash[-6000:])
        print("CRASH in", target, flush=True)


def is_home(nodes):
    return any("كمّل الحملة" in t or "ابدأ القنبلة" in t for t, d, b in nodes)


def open_settings():
    launch(None)
    if not tap_text("إعدادات", 0, scroll=False):
        tap_text("إعدادات")
    time.sleep(1.2)


def step(tag, needle, scroll=True):
    """يدوس عنصر ويسجّل اسم الشاشة اللي وقف عليها + أي كراش."""
    sh("adb logcat -c")
    ok = tap_text(needle, 0, scroll=scroll)
    time.sleep(1.4)
    nodes = dump()
    shot(tag)
    first = next((t for t, d, b in nodes if t.strip()), "")
    print("STEP=%s tapped=%s screen_first=%r home=%s" % (tag, ok, first[:30], is_home(nodes)), flush=True)
    crash_tail(tag)


def main():
    sh("adb shell pm clear com.monkeybomb.game")
    time.sleep(1)

    # 1) كل عنصر في الإعدادات
    open_settings()
    shot("settings-open")
    for i, item in enumerate(["المؤثرات الصوتية", "الاهتزاز", "المفاجآت", "تقليل الحركة",
                              "تقليل الوميض", "رموز لعمى الألوان", "المخرب",
                              "تصفير التقدم", "سهل", "صعب"]):
        open_settings()
        step("set-%02d" % i, item)

    # 2) شاشة التخصيص: كل نوع اختيار
    for i, item in enumerate(["أسلاك", "الكابل", "صعب", "المفاجآت"]):
        launch(None)
        sh("adb shell input swipe 540 1900 540 900 300")
        time.sleep(1.0)
        tap_text("مخصص")
        time.sleep(1.2)
        if i == 0:
            shot("custom-open")
        step("cus-%02d" % i, item)

    # 3) ابدأ القنبلة من شاشة التخصيص -> صفحة اللاعبين -> وزّع الأدوار وابدأ
    launch(None)
    sh("adb shell input swipe 540 1900 540 900 300")
    time.sleep(1.0)
    tap_text("مخصص")
    time.sleep(1.2)
    step("custom-start", "ابدأ القنبلة", scroll=False)
    step("custom-setup-start", "وزّع الأدوار وابدأ", scroll=False)

    # 4) بلا نهاية (٣ لاعبين) -> وزّع الأدوار وابدأ
    launch(None)
    sh("adb shell input swipe 540 1900 540 900 300")
    time.sleep(1.0)
    tap_text("بلا نهاية")
    time.sleep(1.2)
    step("endless-setup", "وزّع الأدوار وابدأ", scroll=False)

    print("done", flush=True)


if __name__ == "__main__":
    main()
