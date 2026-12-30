"""Context-sensitive corrections in the third reader edition."""
from pathlib import Path
import re
peter=[]
parallel={}
for line in Path(__file__).with_name('lives-263.tsv').read_text().splitlines():
    n,u,e=line.split('\t')
    if n=='0656':peter.append((u,e))
    elif n=='1562':parallel['1562',7]=parallel['1600',4]=(u,e)
    elif n=='1610':parallel[n,14]=(u,e)
    else:raise ValueError(n)

def terms(n,i,u,e):
    if (n,i) in parallel:return parallel[n,i]
    if n=='0656':return peter[i]
    def replace(pattern,word,s):
        return re.sub(r'\b(?:'+pattern+r')\b',lambda m:word.capitalize() if m[0][0].isupper() else word,s,flags=re.I)
    if 'гумен' in u.lower():
        e=replace('agumenia|igumenia|hegumena|igumena','abbess',e)
        e=replace('agumens|igumens|hegumens','abbots',e)
        e=replace('agumen|aguent|hegumen|igumen','abbess' if n in {'0403','0679','0698'} else 'abbot',e)
        e=replace('agumenism|agumensity|agumenity|agumenty|agumency|agumenstvo','office of abbot',e)
        e=re.sub(r'\ba ([Aa]bbot|[Aa]bbess)\b',r'an \1',e)
        e=e.replace('the Abode’s Abbot','the abbot').replace("The Abode's Abbot","The abbot")
    if (n,i)==('1136',15):
        e='Six months before his death, Sergius gathered the brethren and gave his blessing for his disciple Nikon, a monk of proven obedience and spiritual experience, to succeed him as abbot. Sergius died in the stillness of his cell on September 25, 1392. The day before, he had called the brethren together for the last time, urging them to watch over themselves, to fear God above all, to keep their souls pure and to love one another sincerely.'
    if 'скит' in u.lower():
        e=replace('skit','Scetis' if n in {'0665','0669','0821'} else 'skete',e)
        e=e.replace('the Scetis','Scetis').replace('the distant Scetis','distant Scetis')
    if 'захвор' in u.lower():
        e=e.replace('was injured','fell ill')
    if n in {'0427','0752'}:e=e.replace('were injured','suffered martyrdom')
    if n=='0466':e=e.replace('was injured','suffered martyrdom')
    if n=='0892':e=e.replace('was injured for','suffered persecution for')
    if 'престави' in u.lower() and 'was introduced' in e:
        e=e.replace('St Boris, the most holy king, was introduced in the Holy Baptism of Michael,','Boris, who received the name Michael at baptism, died')
        e=e.replace('The holy mate of God was introduced','Saint Ignatius died')
        e=e.replace('was introduced','died')
    if (n,i)==('0716',5):
        e='Polyxenia remained a virgin throughout her life. She died around the year 109.'
    if (n,i)==('0403',9):
        e='When the pagans learnt of the monasteries, they sent soldiers to seize the monks and nuns. The communities took refuge in the mountains. Galaction alone chose to stay in his cell, reading the Scriptures. Seeing the soldiers lead him away in chains, Episteme begged the abbess to let her go too. She wished to suffer for Christ with her betrothed, who had taught her the faith. In tears the abbess gave Episteme her blessing.'
    if (n,i)==('0770',13):
        e='Abbess Vriena fainted at the sight of Saint Febronia’s mutilated remains. By evening she had regained consciousness. She ordered the convent gates opened so that everyone might come to venerate the martyr and glorify God, who had given her such endurance in suffering for Christ the Saviour.'
    if (n,i)==('0521',1):
        u='Ріпсімія не бажала виходити заміж за імператора Діоклетіяна (284–305) й утекла до Вірменії разом з ігуменею Гаїанією та сестрами обителі. Діоклетіян запропонував вірменському цареві Тиридатові або відіслати Ріпсімію назад, або самому взяти її за дружину. Посланцям царя Ріпсімія відповіла, що разом із сестрами заручена Небесному Женихові. За житієм, почувши з неба голос, що закликав дів не боятися, посланці зі страхом відійшли. За наказом Тиридата Ріпсімію жорстоко катували й убили. Гаїанія, що підбадьорювала її під час мук, і дві черниці також зазнали катувань. Їм відтяли голови. Ще 33 сестер порубали мечами, а тіла кинули звірам. Подальші нещастя царя, його наближених і воїнів житіє тлумачить як Божу кару за вбивство мучениць.'
        e='Hripsime fled to Armenia with her abbess, Gayane, and the other sisters to escape marriage to the emperor Diocletian (284–305). Diocletian urged King Tiridates of Armenia either to send her back or to marry her himself. Hripsime told the king’s messengers that she and her sisters were betrothed to the heavenly Bridegroom. According to her Life, the messengers fled in fear when they heard a voice from heaven urging the women to take courage. On the orders of Tiridates, Hripsime was tortured and killed. Gayane, who had encouraged her to stand firm, and two other nuns were tortured and beheaded. Another 33 sisters were put to the sword and their bodies left for wild animals. The Life interprets the misfortunes that later befell the king, his courtiers and his soldiers as divine judgement for these deaths.'
    if (n,i)==('1076',2):
        e=e.replace('For thirty years he spent the Monk in the Pokrovsky monastery, where he was both an abbot and an old man-spiritual. By the fifty-first year of his life he was seriously injured, left the office of abbot and took a big schema.','He spent thirty years at the Monastery of the Intercession as abbot and spiritual father. In his fifty-first year he fell seriously ill, resigned as abbot and received the Great Schema.')
    if (n,i)==('0669',2):
        e=e.replace('the emperor Justinian widowed','the emperor Justinian was widowed').replace('the abbey of Daniel','Abba Daniel')
    return u,e
