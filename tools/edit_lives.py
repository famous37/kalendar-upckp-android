"""Apply paired editorial changes to the personal alpha.9 archive, outside git."""
import sys
from life_references import restore
from calendar_lives import load, build, encode, sha256, Path, calendar
here=Path(__file__).resolve().parent
def edit(ua,en):
    _,editions,original=calendar()
    updates={k:(ut,et,u,e) for k,date,ut,et,u,e in (line.split('\t') for line in (here/'commemorations.tsv').read_text().splitlines())}
    assert len(updates)==12 and updates.keys()<=ua.keys()
    titles=load(here/"paired-headings.json")
    apostles=load(here/"apostle-titles.json")
    paragraphs=load(here/'life-paragraphs.json')
    uk,eng={},{}
    def pair(key,article):
        a=list(article)
        b=list(en[sha256(encode(a)).hexdigest()])
        if key in updates:
            ut,et,u,e=updates[key]
            a,b=[ut,u],[et,e]
        import re
        for i,(u,e) in enumerate(zip(a,b)):
            if i==0:
                if u in apostles:
                    e=apostles[u]
                    u=u.replace('від 70-ти:', 'від сімдесятьох').replace('від 70-ти', 'від сімдесятьох')
                # Retain the original year in the narrative. Omit appended catalogue dates
                # from the English title where there is no equivalent in Ukrainian.
                if not re.search(r'\d{3,4}',u):
                    e=re.sub(r' \((?:c\. |† ?|after |before )?\d{3,4}(?:[–-]\d{2,4})?(?:, (?:Georgia|Serbia|Bulgaria|Romania))?\)','',e)
                u=re.sub(r'^C(?=вя)','С',u)
            for old,new in [('honest relics','precious relics'),('honest body','precious body'),
                            ('the gift of transparency','the gift of spiritual insight'),
                            ('the gift of foresight and wondermaking','the gifts of spiritual insight and wonderworking'),
                            ('the gift of wondermaking','the gift of working miracles'),
                            ('John the Merciful Merciful','John the Merciful')]:
                e=e.replace(old,new)
            e=paragraphs.get(sha256(u.encode()).hexdigest(),e)
            for old,new in [
                ('Gregory of Nissa','Gregory of Nyssa'),('Gregory the Nissky','Gregory of Nyssa'),
                ('Bishop of Nissa','Bishop of Nyssa'),('Joseph the Songwriter','Joseph the Hymnographer'),
                ('Small Asia','Asia Minor'),('John the Ladder','John Climacus'),
                ('John the Baptist Baptist','John the Baptist'),('the feat of silence','the discipline of silence'),
                ('the Cathedral of the 70 Apostles','the Synaxis of the Seventy Apostles'),
                ('the Cathedral of the Saints of the 70th Apostles','the Synaxis of the Seventy Apostles'),
                ('Kievological schools','theological schools of Kyiv'),
                ('Kievites','people of Kyiv'),('Kievans','people of Kyiv'),('Chernigovians','people of Chernihiv'),
                ('the Reverend fathers','the venerable fathers'),('The Reverend brothers','The venerable brothers'),
                ('the Cathedral of Saints: Vassian','the council of bishops: Vassian'),
                ('the Cathedral of the Saints to the Patriarchal throne','the council of bishops to the patriarchal throne'),
                ('the Cathedral of the Saints. Pointing','the assembly of saints. Pointing'),
                ('the Cathedral of the Saints and the whole army','the council of bishops and the whole army'),
                ('The beggar, who was trembling from the cold, gave his syndon, remaining half naked.',
                 'He gave his linen garment to a beggar shivering in the cold and was left half naked.'),
                ('In summer and winter, Maxim walked almost naked, carrying with prayer and heat, and cold.',
                 'In summer and winter Maximus went almost naked, enduring heat and cold with prayer.')]:
                e=e.replace(old,new)
            e=re.sub(r'\bKiev\b','Kyiv',e)
            e=re.sub(r'\bChernigov\b','Chernihiv',e)
            e=re.sub(r'\bPechersk(?:y|iy) Monastery\b','Kyiv Caves Monastery',e)
            e=re.sub(r'\bSt\. (?=[A-Z])','St ',e)
            u=u.replace('Іісус','Ісус').replace('Іїсус','Ісус').replace('Iсус','Ісус')
            u=re.sub(r"(?<=[А-Яа-яІіЇїЄєҐґ])['ʼ](?=[яюєїЯЮЄЇ])",'’',u)
            if 'Незадовго до руйнування Єрусалима 72 року помер Евод' in u:
                u=u.split('Незадовго до руйнування Єрусалима 72 року')[0]+'Після смерти Євода, одного із сімдесяти учнів Христових, Ігнатій став його наступником на Антіохійській катедрі в Сирії.'
                e=e.split('Shortly before Jerusalem was destroyed')[0]+'After the death of Evodius, one of the Seventy, Ignatius succeeded him as Bishop of Antioch in Syria.'
            for old,new in [
                ('On 29 April 1662','On 29 April (12 May) 1662'),
                ('The Coptic Church also commemorates him on October 25. In addition, the saint is told in Lavsaika, where he is called Apollos.', 'The Coptic Church also commemorates him on 25 Paopi (22 October). The Lausiac History calls him Apollos.'),
                ('August 29, September 12). He later moved to Phoenicia','August 29, September 23 and October 12). He later moved to Phoenicia'),
                ('In 1745, on the fourth of the week of Lent','On 14 March 1745, Thursday of the third week of Great Lent'),
                ('Orthodox Church of January 19, 1918','Orthodox Church of January 19 (February 1), 1918'),
                ('on April 29, 1671','on 29 April (12 May) 1671'),
                ('on October 4, 1515','on 4 (17) October 1515'),
                ('On April 17, 1641','On 17 (30) April 1641')]:
                e=e.replace(old,new)
            e=restore(u,e)
            if u.startswith('4З1 року в місті Ефесі'):
                u='431'+u[3:]
                e='In 431 the Third Ecumenical Council convened in Ephesus. It condemned the heresy of Nestorius, who opposed the Orthodox confession of the divine nature of Jesus Christ. Saint Cyril, Patriarch of Alexandria († 444, commemorated on 22 June), presided over the council. Patriarch Juvenal was among those who supported him.'
            u=u.replace('Нині~6о','Нині-бо').replace('Мир Аикійських','Мир Лікійських').replace('принесті тобі','принести тобі')
            if u.startswith('. Онисифор святий'):u=u[2:]
            u=u.replace('єдинородиих','єдинородних').replace('моменту Непорочного Зачаття і воплочення Слова','моменту воплочення Слова')
            for lang,line in ((a,u),(b,e)):
                lang[i]=re.sub(r' +([,!?])',r'\1',re.sub('  +',' ',line))
        if a[0] in titles:a[0],b[0]=titles[a[0]]
        digest=sha256(encode(a)).hexdigest()
        assert eng.setdefault(digest,b)==b
        return a
    for k,v in ua.items():
        uk[k]=pair(k,v)
    for k,v in original.items():
        if editions.get(k,k)=='': pair(k,v)
    return uk,eng
if __name__=='__main__':
    source,target=map(Path,sys.argv[1:])
    uk,en=edit(load(source/'UA.json'),load(source/'EN.json'))
    print(build(uk,en)[1])
    target.mkdir(parents=True,exist_ok=True)
    for name,obj in [('UA',uk),('EN',en)]:
        (target/(name+'.json')).write_bytes(encode(obj))
