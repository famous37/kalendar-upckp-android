"""Offline integrity checks for a full, locally assembled personal-test calendar.
No reading files or signing credentials leave the owner's machine.
"""
import argparse
import datetime
import hashlib
import json
import re
from pathlib import Path
from zipfile import ZipFile

SHELF='assets/lives-uk/'
SIG=re.compile(r'META-INF/(MANIFEST\.MF|[^/]+\.(SF|RSA|DSA|EC))$')

def require(value,message):
    if not value:
        raise ValueError(message)

def entries(z):
    names=z.namelist()
    require(len(names)==len(set(names)), 'Duplicate ZIP member')
    require(z.testzip() is None,'Bad ZIP CRC')
    return {n for n in names if not SIG.fullmatch(n)}

def shelf(z):
    index=json.loads(z.read(SHELF+'index.json'))
    links=json.loads(z.read('assets/saint-links.json'))
    dates={(datetime.date(2024,1,1)+datetime.timedelta(days=n)).strftime('%m-%d') for n in range(366)}
    require(set(links)==dates|{'*'},'Incomplete calendar dates')
    require(len(index)==1691,'Incorrect key count')
    codes={f'{n:04d}' for n in range(1675)}
    require({item[0] for item in index.values()}==codes,'Incorrect article set')
    names={SHELF+prefix+code+'.json' for code in codes for prefix in ('','en-')}|{SHELF+'index.json'}
    require(names=={x for x in z.namelist() if x.startswith(SHELF)},'Unexpected shelf files')
    used=set()
    count=0
    for day,rows in links.items():
        require(rows,'Empty calendar date '+day)
        for value in rows.values():
            for key in ([pair[1] for pair in value] if isinstance(value,list) else [value]):
                record=index[key]
                require(day in record[2] or '*' in record[2],'Wrong day '+key)
                used.add(key)
                count+=1
    require(used==set(index),'Orphaned readings')
    for key,(code,uk,days,en) in index.items():
        for prefix,title in (('',uk),('en-',en)):
            data=json.loads(z.read(SHELF+prefix+code+'.json'))
            require(len(data)>1 and data[0]==title and any(v.strip() for v in data[1:]),'Bad article '+key)
    digest=hashlib.sha256()
    for name in sorted(names):
        digest.update(name.encode()+b'\0'+hashlib.sha256(z.read(name)).digest())
    print(f'{len(codes)} pairs, {len(dates)} dates, {len(index)} keys, {count} references, SHA256 {digest.hexdigest()}')
    return names

def compare(z,base,paths):
    for name in sorted(paths):
        require(z.getinfo(name).compress_type==base.getinfo(name).compress_type,'Compression changed '+name)
        require(z.read(name)==base.read(name),'Changed member '+name)

def main():
    p=argparse.ArgumentParser()
    p.add_argument('private_reference',type=Path)
    p.add_argument('--control',type=Path)
    p.add_argument('--full',type=Path)
    args=p.parse_args()
    with ZipFile(args.private_reference) as source:
        entries(source)
        readings=shelf(source)
        if args.control or args.full:
            require(args.control and args.full,'Supply both builds')
            with ZipFile(args.control) as ci, ZipFile(args.full) as apk:
                base={n for n in entries(ci) if not n.startswith(SHELF)}
                require(entries(apk)==base|readings,'Unexpected member list')
                require(shelf(apk)==readings,'Changed shelf')
                compare(apk,source,readings)
                compare(apk,ci,base)
                print(f'{len(base)} program and shared asset files identical to tested Android output')
if __name__=='__main__':
    main()
