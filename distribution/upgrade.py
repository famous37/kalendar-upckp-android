"""Exercise the public Beta 1 -> signed Beta 2 update on an isolated emulator."""
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path
from statistics import median

pkg = 'com.shlemko.upckpcalendar.beta'
out = Path('verification')
out.mkdir(exist_ok=True)
def adb(*args):
    return subprocess.check_output(['adb',*map(str,args)],text=True).strip()
def start():
    adb('shell','am','start','-W','-n',pkg+'/com.shlemko.upckpcalendar.MainActivity')
def launch():
    adb('shell','am','force-stop',pkg)
    start()
def dump():
    adb('shell','uiautomator','dump','/sdcard/upgrade-ui.xml')
    raw=adb('exec-out','cat','/sdcard/upgrade-ui.xml')
    return ET.fromstring(raw)
def node(ui,name):
    return next((n for n in ui.iter('node') if name in (n.get('text'),n.get('content-desc'))),None)
def find(name, scroll=False):
    for i in range(9):
        n=node(dump(),name)
        if n is not None:return n
        if scroll: swipe(up=True)
        else: time.sleep(.25)
    raise AssertionError('Missing UI: '+name)
def tap(name,scroll=False):
    n=find(name,scroll)
    l,t,r,b=map(int,re.findall(r'\d+',n.get('bounds')))
    adb('shell','input','tap',(l+r)//2,(t+b)//2)
def size():
    return tuple(map(int,re.findall(r'(\d+)x(\d+)',adb('shell','wm','size'))[-1]))
def swipe(up=True):
    w,h=size()
    y,z=(.73,.32) if up else (.31,.74)
    adb('shell','input','swipe',w//2,int(h*y),w//2,int(h*z),355)
def shot(name):
    (out/(name+'.png')).write_bytes(subprocess.check_output(['adb','exec-out','screencap','-p']))
def verify_month_geometry(label,density):
    """Check the installed release using date-cell accessibility bounds."""
    day=re.compile(r"^(?:Понеділок|Вівторок|Середа|Четвер|П’ятниця|Субота|Неділя), ")
    nodes=[n for n in dump().iter("node") if day.match(n.get("content-desc",""))]
    assert len(nodes)>=(8 if label=="small" else 28), (label,len(nodes))
    rects=[list(map(int,re.findall(r"-?\d+",n.get("bounds")))) for n in nodes]
    widths=[(r-l)*160/density for l,t,r,b in rects]
    heights=[(b-t)*160/density for l,t,r,b in rects]
    assert median(widths)>=47 and 47<=median(heights)<106,(label,median(widths),median(heights))
    print(label, len(nodes), "visible dates;",round(median(widths),1),"x",round(median(heights),1),"dp",flush=True)
def civil():
    for n in dump().iter('node'):
        label=n.get('content-desc','')
        if label.startswith('Обрати цивільну дату, '):return label
    raise AssertionError('No selected civil date')
old,new=sys.argv[1:3]
adb('install',old)
start()
tap('Наступний день')
selected=civil()
tap('Додати день до вибраного')
find('Прибрати день із вибраного')
tap('Налаштування');tap('Розмір тексту');tap('Збільшений')
tap('Оформлення');tap('Темна')
find('Темна');find('Збільшений')
adb('shell','input','keyevent',4)
find('Прибрати день із вибраного')
assert 'Success' in adb('install','-r',new)
launch()
find('Прибрати день із вибраного')
assert civil()==selected, (civil(),selected)
tap('Вибране');find('Вибрані дні')
assert node(dump(),'Ще немає вибраних днів') is None
tap('Налаштування');find('Темна');find('Збільшений',True)
shot('upgraded-settings')
adb('shell','input','keyevent',4)
tap('День')
find('Прибрати день із вибраного')
print('Update retained the civil date, the actual bookmark, dark theme and font size.',flush=True)
if int(adb('shell','getprop','ro.build.version.sdk'))>=35:
    tap('Налаштування')
    tap('Щоденне нагадування',True)
    # The permission dialog follows the language of the Android system.
    for i in range(8):
        ui=dump()
        allow=next((n for n in ui.iter('node') if n.get('resource-id','').endswith('/permission_allow_button')),None)
        if allow is not None:
            l,t,r,b=map(int,re.findall(r'\d+',allow.get('bounds')))
            adb('shell','input','tap',(l+r)//2,(t+b)//2)
            break
        if node(ui,'Час нагадування') is not None:break
    find('Час нагадування',True)
    alarms=adb('shell','dumpsys','alarm')
    assert 'com.shlemko.upckpcalendar.DAILY' in alarms
    tap('Щоденне нагадування')
    adb('shell','input','keyevent',4)
    for label,dimensions,density,scale in [('small','640x1136',320,'1.4'),('foldable','1680x1840',400,'1.15'),('tablet','1600x1800',240,'1.0')]:
        adb('shell','wm','size',dimensions);adb('shell','wm','density',density)
        adb('shell','settings','put','system','font_scale',scale)
        launch();find('Церковний календар');find('Прибрати день із вибраного')
        shot(label+'-day')
        tap('Місяць');find('Наступний місяць')
        verify_month_geometry(label,density)
        shot(label+'-month')
        tap('Наступний місяць')
        tap('Попередній місяць')
        tap('День')
    adb('shell','wm','size','reset');adb('shell','wm','density','reset');adb('shell','settings','put','system','font_scale','1.0')
    print('Phone/tablet and large text checked. Optional notification permission, alarm scheduling and switch verified.')
