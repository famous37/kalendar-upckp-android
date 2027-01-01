"""Exercise the built APK through its launcher on the isolated Android CI emulator."""
import datetime as dt
from pathlib import Path
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

app, activity, target = sys.argv[1:]
out = Path(target)


def adb(*args):
    return subprocess.check_output(['adb', *args], timeout=35)


def shell(*args):
    return adb('shell', *args).decode().strip()


def launch():
    shell('am', 'start', '-W', '-a', 'android.intent.action.MAIN',
          '-c', 'android.intent.category.LAUNCHER', '-f', '0x10200000',
          '-n', app+'/'+activity)


def inspect(label, civil, current):
    for attempt in range(3):
        shell('uiautomator', 'dump', '/sdcard/reopened.xml')
        data = adb('exec-out', 'cat', '/sdcard/reopened.xml')
        nodes = [v.attrib for v in ET.fromstring(data).iter('node') if v.get('package') == app]
        right = [v for v in nodes if v['content-desc'] in ('Next day', 'Наступний день')]
        if right:
            break
        time.sleep(.3)
    (out / ('return-'+label+'.xml')).write_bytes(data)
    (out / ('return-'+label+'.png')).write_bytes(adb('exec-out', 'screencap', '-p'))
    assert len(right) == 1, (label, 'missing day navigation')
    # Check what the user sees, independently of the app's internal selection.
    visible = [v['text'] for v in nodes]
    uk = 'Наступний день' == right[0]['content-desc']
    months = 'січня лютого березня квітня травня червня липня серпня вересня жовтня листопада грудня'.split()
    expected = f'{civil.day} {months[civil.month-1] if uk else civil.strftime("%B")} {civil.year}'
    assert any(expected in text for text in visible), (label, expected, visible[:9])
    today = 'Сьогодні' if uk else 'Today'
    assert any(v['text'].startswith(today) and v['selected'] == str(current).lower()
               for v in nodes), (label, visible[:9])
    print(label, expected, 'is today', current, flush=True)
    return right[0]['bounds']


assert shell('getprop', 'ro.kernel.qemu') == '1'
assert shell('settings', 'get', 'global', 'airplane_mode_on') == '1'
today = dt.date.fromisoformat(shell('date', '+%F'))
button = inspect('initial', today, True)
for path in ('home', 'back', 'restart'):
    x, y, r, b = map(int, re.findall(r'\d+', button))
    for i in range(2):
        shell('input', 'tap', str((x+r)//2), str((y+b)//2))
        time.sleep(.35)
    inspect(path+'-away', today+dt.timedelta(days=2), False)
    if path == 'restart':
        shell('am', 'force-stop', app)
    else:
        shell('input', 'keyevent', 'KEYCODE_'+path.upper())
    time.sleep(.6)
    launch()
    today = dt.date.fromisoformat(shell('date', '+%F'))
    button = inspect(path+'-returned', today, True)
