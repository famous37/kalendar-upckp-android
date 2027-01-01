"""Verify the fixed calendar and all reachable article files in the full personal edition."""
import datetime as dt
import hashlib
import json
from pathlib import Path
from zipfile import ZipFile
import argparse

def check(filename):
    with ZipFile(filename) as apk:
        def load(name):
            return json.loads(apk.read("assets/"+name+".json"))
        months=load("calendar")["months"]
        english=load("calendar_en_2027")
        links=load("saint-links")
        index=load("lives-uk/index")
        # LifeBooks.read enforces this uncompressed limit on the index and each article.
        assert all(i.file_size<=2_000_000 for i in apk.infolist() if i.filename.startswith("assets/lives-uk/"))
        assert len(index)==1691
        for identifier,uk_title,_,en_title in index.values():
            for prefix,title in (("",uk_title),("en-",en_title)):
                life=load("lives-uk/"+prefix+identifier)
                assert life[0]==title and life[0].strip() and any(part.strip() for part in life[1:])
        count=0
        seen=set()
        reachable=set()
        for year in range(2027,2037):
            day=dt.date(year,1,1)
            while day.year==year:
                for style,shift in (("Julian",13),("Revised Julian",0),("Gregorian",0)):
                    # This constant offset is specific to the requested decade.
                    fixed=day-dt.timedelta(days=shift)
                    key=fixed.strftime("%m-%d")
                    at=(style,day,key)
                    record=months[fixed.month-1][fixed.day-1]
                    assert record.get('saints') or record.get('feast'),at
                    assert any(english["fixed"][key]) or english["feasts"].get(key,"").strip(),at
                    assert links[key],at
                    for reference in links[key].values():
                        for k in ([x[1] for x in reference] if isinstance(reference,list) else [reference]):
                            assert key in index[k][2] or '*' in index[k][2],(at,k)
                            reachable.add(index[k][0])
                    count+=1
                    seen.add(key)
                day+=dt.timedelta(days=1)
        assert count==10959 and len(seen)==366
        print(count,"calendar/style combinations,",len(seen),"bilingual dates,",
              len(reachable),"distinct pairs linked by fixed date")
        for reference in links["*"].values():
            for k in ([x[1] for x in reference] if isinstance(reference,list) else [reference]):
                reachable.add(index[k][0])
        assert len(reachable)==1675
        print("With movable and shared links:",len(reachable),"pairs")
        # Lookup keys are expressed in the language of the reference.
        # Check each edition against its own chapter directory and verse rows.
        for lang in ("uk","en"):
            readings=load("readings-"+lang)
            directory=readings.pop("$chapters")
            assert set(readings).issubset(directory)
            for key in directory.keys()-readings.keys():
                entry=directory[key]
                assert entry[3] and len(entry[2])==len(entry[5]),key
                assert all(chapter and all(v[0] and v[1].strip() for v in chapter) for chapter in entry[5]),key
            print(lang,len(directory)-len(readings),"references with variant numbering or verse coverage and local chapter context")
            for key,passage in readings.items():
                assert passage[0] and passage[1],key
                assert all(v[0] and v[1].strip() for v in passage[1]),key
            print(lang,len(readings),"indexed readings")
        assert not any(p.endswith((".jks",".p12",".keystore")) for p in apk.namelist())
    print("SHA-256",hashlib.sha256(Path(filename).read_bytes()).hexdigest())

if __name__=="__main__":
    if not __debug__:
        raise SystemExit("Run without -O so integrity checks are active.")
    args=argparse.ArgumentParser()
    args.add_argument("apk")
    check(args.parse_args().apk)
