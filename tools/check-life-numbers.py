"""Triage numerical differences without altering text or inferring missing dates."""
import sys, re, json
from collections import Counter
from calendar_lives import load,Path,build
from life_centuries import _words
ordinals={word:str(i) for i,word in enumerate(_words,1)}
ordinal='(?:'+'|'.join(ordinals)+')'
century_words=re.compile(r'\b'+ordinal+r'(?=(?:,? (?:and |or |to (?:the )?|through )?(?:early |late )?'+ordinal+r'){0,2}(?:[ -]centur(?:y|ies)| Ecumenical Council)\b)',re.I)
councils=['перш','друг','трет','четверт','п’ят','шост','сьом']
uk_council=re.compile(r"\b("+'|'.join(councils)+r")(?:ий|ій|ого|ього|ому|ьому|им|ім)(?= Вселенськ)",re.I)
def tokens(s):
    s=uk_council.sub(lambda m:str(1+councils.index(m[1].lower())),s.replace("'",'’'))
    s=re.sub(r'\b[IІ](?= Вселенськ)','1',s)
    s=century_words.sub(lambda m:ordinals[m[0].lower()],s)
    s=re.sub(r'(?<=\d)[,   ](?=\d\d\d\b)','',s)
    s=s.translate(str.maketrans('ІХ','IX'))
    romans='I II III IV V VI VII VIII IX X XI XII XIII XIV XV XVI XVII XVIII XIX XX XXI'.split()
    def arabic(m):
        word=m[0]
        return str(romans.index(word)+1) if word in romans[1:] else word
    s=re.sub(r'\b[IVX]+\b',arabic,s)
    return Counter(re.findall(r'\d+',s))
def review(uk,en):
    files,summary=build(uk,en)
    found=[]
    for n in range(summary['texts']):
        u,e=[json.loads(files['lives-uk/'+p+str(n).zfill(4)+'.json']) for p in ('','en-')]
        for i,(a,b) in enumerate(zip(u,e)):
            left,right=tokens(a),tokens(b)
            if left!=right:
                x,y=[list(c.elements()) for c in (left-right,right-left)]
                kind='title' if not i else 'year-or-quantity' if any(len(z)>=3 for z in x+y) else 'small-number'
                found.append([str(n).zfill(4),i,kind,x,y])
    return dict(edition=summary['sha256'],counts=dict(Counter(r[2] for r in found)),review=found)
if __name__=='__main__':
    folder,out=map(Path,sys.argv[1:])
    report=review(*[load(folder/(name+'.json')) for name in ('UA','EN')])
    print(report['counts'])
    print([i for i in report['review'] if i[2]=='year-or-quantity'][:10])
    out.write_text(json.dumps(report,ensure_ascii=False,indent=1)+'\n')
