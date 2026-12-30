"""Verify all stored labels, boundaries and, optionally, the pinned source lines."""
from pathlib import Path
import hashlib,json,re,sys
ranges={"Prov1:1-20":[[1,1,20]],"Prov3:34-4:22":[[3,34,35],[4,1,22]],"Prov8:32-9:11":[[8,32,36],[9,1,11]],"Prov10:31-11:12":[[10,31,32],[11,1,12]],"Prov12:23-13:9":[[12,23,28],[13,1,9]],"Prov15:20-16:9":[[15,20,33],[16,1,9]],"Prov21:3-21":[[21,3,21]],"Prov23:15-24:5":[[23,15,35],[24,1,5]],"Ezek1:1-20":[[1,1,20]],"Acts8:26-39":[[8,26,39]],"Acts15:5-34":[[15,5,34]],"Lk17:26-37":[[17,26,37]]}
def check(source=None):
    data=(Path(__file__).parent/'data/ylt-1898.json').read_bytes()
    assert hashlib.sha256(data).hexdigest()=='782c2adfe2a2a6e6842e60750b6b52ab0ca14e4567451ed22fd4fe48dc23e9da'
    pack=json.loads(data)
    assert set(pack)==set(ranges)
    if source:
        raw=Path(source).read_bytes()
        assert hashlib.sha1(b'blob '+str(len(raw)).encode()+b'\0'+raw).hexdigest()=='8167dfda1ca6c411188b09769b938a5b6f02b10f'
        books={};book=''
        for line in raw.decode().splitlines():
            if line.startswith('### '):
                book=line[4:];books[book]={}
            row=re.fullmatch(r'\[(\d+:\d+)\] (.+)',line)
            if row:books[book][row[1]]=row[2]
    total=0
    for key,spans in ranges.items():
        labels=[f'{c}:{v}' for c,a,z in spans for v in range(a,z+1)]
        assert [v for v,t in pack[key] if t.strip()]==labels,key
        if source:
            book={'Prov':'Proverbs','Ezek':'Ezekiel','Acts':'Acts','Lk':'Luke'}[re.match('[A-Za-z]+',key)[0]]
            assert pack[key]==[[v,books[book][v]] for v in labels],key
        total+=len(labels)
    assert total==233
    return pack
if __name__=='__main__':
    check(sys.argv[1] if len(sys.argv)>1 else None)
    print('Young 1898 · 12 separate comparison passages, 233 original verse labels')
