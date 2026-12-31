#!/usr/bin/env python3
"""Check Ukrainian-letter reading aid against exact original CU source.

This is an offline structural/fidelity guard, not a substitute for the
source-specific philological review. The frozen audit verifies reviewed bytes.
"""
import argparse, collections, hashlib, json, re, unicodedata
from pathlib import Path

UK_LETTERS=set('АБВГҐДЕЄЖЗИІЇЙКЛМНОПРСТУФХЦЧШЩЬЮЯабвгґдеєжзиіїйклмнопрстуфхцчшщьюя')
# U+0301 is the usual Ukrainian stress mark. Ordinary punctuation permitted.
UK_MARKS=set(" \n\t!(),-.0123456789:;[]«»’ʼ'–—?…\u0301")

def require(ok,message):
    if not ok: raise ValueError(message)

def sha(raw): return hashlib.sha256(raw).hexdigest()

def canonical_sha(value):
    return sha(json.dumps(value,ensure_ascii=False,sort_keys=True,separators=(',',':')).encode('utf-8'))

def char_error(text):
    return sorted({f'U+{ord(ch):04X} {unicodedata.name(ch,"UNKNOWN")}' for ch in text if ch not in UK_LETTERS and ch not in UK_MARKS})

def check_text(value,key):
    require(isinstance(value,str) and value and value.strip()==value,f'{key}: blank or trailing whitespace')
    require(value==unicodedata.normalize('NFC',value),f'{key}: non-NFC Unicode text')
    require(not char_error(value),f'{key}: non-Ukrainian character(s) {char_error(value)}')
    require(not re.search(r'(?<![А-Яа-яҐґЄєІіЇї])\u0301',value),f'{key}: detached accent')
    require(not re.search(r'(?:\u0301){2,}',value),f'{key}: repeated accent')

# Explicit numeral forms that occur in this reviewed corpus. Titlo alone
# is not a numeral (e.g. sacred-name abbreviations); м҃-цꙋ is the\n# abbreviated Great Lent ('четыредесятницу') and not a separate numeral.
NUMERAL_FORMS={'а҃':1,'в҃':2,'г҃':3,'д҃':4,'є҃':5,'ѕ҃':6,'з҃':7,'и҃':8,'ѳ҃':9,'і҃':10,'а҃і':11,'в҃і':12,'г҃і':13,'д҃і':14,'є҃і':15,'ѕ҃і':16,'з҃і':17,'и҃і':18,'ѳ҃і':19,'к҃':20,'к҃а':21,'к҃в':22,'к҃г':23,'к҃ѕ':26,'м҃':40,'ч҃':90,'р҃в':102,'рє҃і':115,'р҃л':130,'рм҃в':142}

def expected_numbers(text):
    # Whole source words only; conversion of a fragment of a sacred-name
    # abbreviation would corrupt that word. No numeral inference from text.
    out=[]
    text=text.replace('м҃-цꙋ','')
    for token in re.findall(r'[0-9]+|[А-Яа-яЁёІіЇїЄє\u0455\u0460-\u047f\u0483-\u0487\u2de0-\u2dff\ua640-\ua69f\u1c80-\u1c8f\u0300-\u036f]+',text):
        if token.isascii() and token.isdigit(): out.append(int(token));continue
        token=''.join(ch for ch in token.casefold() if ch not in '\u0300\u0301\u0311\u033e\u0486')
        if token in NUMERAL_FORMS:out.append(NUMERAL_FORMS[token])
    return out

def check_numbers(old,new,key):
    a=expected_numbers(old);b=[int(n) for n in re.findall(r'[0-9]+',new)]
    require(a==b,f'{key}: numeral sequence mismatch {a} -> {b}')

def check_alignment(old,new,key):
    check_numbers(old,new,key)
    # All source title/body words and sentence delimiters survive in this
    # conservative edition; only the hyphen of the 40-day Lent ligature
    # disappears when it is expanded to a single word.
    require(len(old.split())==len(new.split()),f'{key}: word-count mismatch')
    punctuation=lambda x:re.findall(r'[!(),:;\[\]«».?–—-]',x)
    require(punctuation(old.replace('м҃-цꙋ',''))==punctuation(new),f'{key}: sentence punctuation mismatch')
    count=sum(ch in '\u0300\u0301\u0311' for ch in unicodedata.normalize('NFD',old))
    require(count==new.count('\u0301'),f'{key}: source stress mark count mismatch')
    return count

def validate(source_path,translit_path,manifest=None):
    raw=source_path.read_bytes(); traw=translit_path.read_bytes()
    source=json.loads(raw);target=json.loads(traw)
    require(source.get('version')==1 and target.get('version')==1,'version mismatch')
    require(target.get('sourceSha256')==sha(raw),'exact original source SHA mismatch')
    for field in ('method','rights'):
        labels=target.get(field);require(isinstance(labels,dict) and set(labels)=={'uk','en'} and all(isinstance(x,str) and x.strip() for x in labels.values()),f'missing bilingual {field}')
    method=target['method']['en'].casefold()
    require('translit' in method or 'reading' in method,'method must identify transliteration/reading aid')
    require(bool(re.search(r'not (?:a )?(?:ukrainian )?translation',method)),'method must distinguish transliteration from translation')
    srows=source['prayers'];trows=target['prayers']
    expected=[p['id'] for p in srows];actual=[q['id'] for q in trows]
    require(len(expected)==len(set(expected)) and actual==expected,'prayer inventory/order mismatch')
    entries={}; counts=collections.Counter(); stressCount=0; numeralCount=0; wordCount=0
    for p,q in zip(srows,trows):
        id=p['id'];require(set(q)=={'id','title','blocks'},f'{id}: unexpected entry fields')
        require('cu' in p['languages'],f'{id}: no original CU')
        old=p['languages']['cu'];new=q;check_text(new['title'],f'{id}:title');stressCount+=check_alignment(old['title'],new['title'],f'{id}:title');numeralCount+=len(expected_numbers(old['title']));wordCount+=len(old['title'].split())
        require(isinstance(new['blocks'],list) and len(new['blocks'])==len(old['blocks']),f'{id}: block count mismatch')
        require(old['source'].get('shareable') is True,f'{id}: missing inherited permission')
        for i,(a,b) in enumerate(zip(old['blocks'],new['blocks'])):
            key=f'{id}:{i+1}'
            require(set(b)=={'type','text'} and b['type']==a['type'],f'{key}: block type/order mismatch')
            check_text(b['text'],key)
            if a['text'].startswith('Редакційна примітка (українською):'):
                require(a['text']==b['text'],f'{key}: already-Ukrainian editorial note changed')
            stressCount+=check_alignment(a['text'],b['text'],key)
            numeralCount+=len(expected_numbers(a['text']))
            wordCount+=len(a['text'].split())
            counts[b['type']]+=1
        entries[id]={'blocks':len(new['blocks']),'cuSha256':canonical_sha({'title':old['title'],'blocks':old['blocks']}),'translitSha256':canonical_sha({'title':new['title'],'blocks':new['blocks']}),'sourceSha256':canonical_sha(old['source'])}
    result={'version':1,'sourceSha256':sha(raw),'runtimeSha256':sha(traw),'entries':entries,'entryCount':len(entries),'blockCount':sum(counts.values()),'blockTypes':dict(counts),'stressCount':stressCount,'numeralCount':numeralCount,'wordCount':wordCount}
    if manifest is not None:
        recorded=json.loads(manifest.read_text(encoding='utf-8'));require(recorded==result,'reviewed transliteration manifest differs')
    return result

def main():
    p=argparse.ArgumentParser()
    p.add_argument('source',type=Path,nargs='?',default=Path('app/src/main/assets/prayerbook.json'))
    p.add_argument('translit',type=Path,nargs='?',default=Path('app/src/main/assets/prayerbook-translit-uk.json'))
    p.add_argument('--manifest',type=Path)
    p.add_argument('--write-manifest',type=Path)
    a=p.parse_args();j=validate(a.source,a.translit,a.manifest)
    if a.write_manifest:a.write_manifest.write_text(json.dumps(j,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    print('PASS',json.dumps({k:v for k,v in j.items() if k!='entries'},ensure_ascii=False))
if __name__=='__main__':main()
