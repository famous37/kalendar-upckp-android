"""Spell English century ordinals, leaving years, regnal numbers and citations alone."""
import re
_words = 'first second third fourth fifth sixth seventh eighth ninth tenth eleventh twelfth thirteenth fourteenth fifteenth sixteenth seventeenth eighteenth nineteenth twentieth twenty-first'.split()
_numbers = dict(zip('I II III IV V VI VII VIII IX X XI XII XIII XIV XV XVI XVII XVIII XIX XX XXI'.split(), _words))
_numbers.update({str(i)+('st' if i in (1,21) else 'nd' if i==2 else 'rd' if i==3 else 'th'):word for i,word in enumerate(_words,1)})
_num = r'(?<![\w])('+'|'.join(sorted(_numbers,key=len,reverse=True))+r')\b'
_range = re.compile(_num+r'(\s*[–—-]\s*| and | or | or early | and early | – early | - early )'+_num+r' (century|centuries)\b')
_single = re.compile(_num+r' (century|centuries)\b')

def _pair(m):
    first,bridge,last,unit=m.groups()
    if bridge in (' – early ',' - early '):
        bridge,unit=' and early ','centuries'
    elif bridge.strip() in ('-','–','—'):
        if m[0]=='I-II century': return 'first or second century'
        bridge=' through ' if abs(_words.index(_numbers[first])-_words.index(_numbers[last]))>1 else ' and '
        unit='centuries'
    return _numbers[first]+bridge+_numbers[last]+' '+unit

def style(s):
    s=s.replace('at the end of XIV – early XV century','in the late fourteenth and early fifteenth centuries')
    s=s.replace('in the second half of the XIII – early XIV century','in the second half of the thirteenth century and early in the fourteenth')
    s=s.replace('in the IX – early X century','in the ninth and early tenth centuries')
    s=re.sub('2nd half of the (?='+_num+' century)', 'second half of the ',s)
    s=s.replace('at the end of the VIII – early IX century','in the late eighth and early ninth centuries')
    s=_range.sub(_pair,s)
    return _single.sub(lambda m:_numbers[m[1]]+' '+m[2],s)
