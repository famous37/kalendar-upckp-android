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
# Match ordinals only with an explicit month or century, never a personal name.
stems="перш друг трет четверт п’ят шост сьом восьм дев’ят десят одинадцят дванадцят тринадцят чотирнадцят п’ятнадцят шістнадцят сімнадцят вісімнадцят дев’ятнадцят двадцят".split()
uk_days={stem+('ього' if n==3 else 'ого'):str(n) for n,stem in enumerate(stems,1)}
uk_days.update({'двадцять '+w:str(20+int(v)) for w,v in list(uk_days.items())[:9]})
uk_days.update({'тридцятого':'30','тридцять першого':'31'})
months='січня лютого березня квітня травня червня липня серпня вересня жовтня листопада грудня'.split()
uk_date=re.compile(r'\b('+'|'.join(uk_days)+r')(?= (?:'+'|'.join(months)+r')\b)',re.I)
uk_centuries={stem+end:str(i) for i,stem in enumerate(stems,1)
              for end in (('ього','ьому','є') if i==3 else ('ого','ому','е'))}
for ending in ('ого','ому','е'):
    uk_centuries['двадцять перш'+ending]='21'
units=r'століт(?:тя|ті|тях|ь)\b'
uk_ord='(?:'+'|'.join(uk_centuries)+')'
uk_century=re.compile(r'\b'+uk_ord+r'(?=(?: (?:або|чи|і|й|та) (?:початку |кінця )?'+uk_ord+r')? '+units+r')',re.I)
def tokens(s):
    s=uk_council.sub(lambda m:str(1+councils.index(m[1].lower())),s.replace("'",'’'))
    s=re.sub(r'\b[IІ](?= Вселенськ)','1',s)
    s=uk_date.sub(lambda m:uk_days[m[0].lower()],s)
    s=uk_century.sub(lambda m:uk_centuries[m[0].lower()],s)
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
