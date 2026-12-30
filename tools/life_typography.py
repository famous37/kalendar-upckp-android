"""Speaker punctuation and ecclesiastical terminology for parallel readings."""
import re
places={'Kyiv':'Kyiv','Volyn':'Volyn','Constantinople':'Constantinople','Jerusalem':'Jerusalem','Colophone':'Colophon','Colofan':'Colophon','Rostov':'Rostov','Novgorod':'Novgorod','Irkutsk':'Irkutsk','Tambov':'Tambov','Perm':'Perm','Vladimir':'Vladimir','Cyprus':'Cyprus','Voronezh':'Voronezh','Tver':'Tver','Samosat':'Samosata','Tsilkana':'Tsilkani','Urbinsky':'Urbnisi','Alexandrian':'Alexandria','Ipponii':'Hippo','Anochian':'Antioch','Vladimir-Suzdal':'Vladimir-Suzdal'}
def polish(n,i,u,e):
    # Keep internal quotation marks in nested quotations.
    if '«' not in u and '»' not in u and u.count('“')==u.count('”'):
        u=re.sub('“([^“”]+)”',r'«\1»',u)
    if e.count('"')%2==0:
        e=re.sub(r'"([^"\n]+)"',r'“\1”',e)
    u=u.replace('Проибувши','Пробувши').replace('в якості і ревізора, і дорогого гостя','і як ревізор, і як дорогий гість')
    u=re.sub(r'\bкафедр','катедр',u)
    u=re.sub(r'\bКафедр','Катедр',u)
    u=re.sub(r'\b[ІIXХV]{2,}(?=\s+(?:ст\.|століт|віц|віку|вік))',
             lambda m:m[0].translate(str.maketrans('ІХ','IX')),u)
    # Normalise only ranges of years. Do not treat Scripture references as dates.
    def dates(text):
        return re.sub(r'(?<![\d:])(\d{3,4})\s*[-–]\s*(\d{3,4})(?!\d)',r'\1–\2',text)
    if ('катедр' in u.lower() and 'department' in e.lower() and (n,i)!=('1535',3)):
        e=e.replace('the Sloboda-Ukrainian Department in the city of Kyiv. Kharkiv.', 'the see of Sloboda Ukraine in Kharkiv.')
        e=e.replace('While at the ordination department','During his patriarchate')
        e=e.replace('the decoration of age and department','an ornament of his age and of his see')
        e=e.replace('the bishop’s department','the episcopal see').replace('the primate department','the primatial see')
        for place,name in places.items():
            e=re.sub(r'\b'+re.escape(place)+r' [Dd]epartment\b','see of '+name,e)
        e=re.sub(r'\b[Dd]epartment\b','see',e)
    e=e.replace('the most advanced seminars','the seminaries most in need of reform') if (n,i)==('1535',8) else e
    if (n,i)==('1496',14):
        e='His monograph Essays on Surgery for Purulent Infections appeared in 1934 and became widely known abroad. For several years Professor Voyno-Yasenetsky headed the main operating theatre at the Institute of Emergency Care in Tashkent.'
    return dates(u),dates(e)
