from life_references import restore
a='(1Кор. 2:9)'
assert restore(a,'Word.” 2:9).')=='Word.” (1 Corinthians 2:9).'
assert restore(a,'Word.” 2:8).')=='Word.” 2:8).'
assert restore(a,'Word (1 Cor. 2:9).')=='Word (1 Cor. 2:9).'
assert restore(a+' (Мф. 2:9)','Word. 2:9).')=='Word. 2:9).'
assert restore('(3Цар. 17:16)','Widow.” 17:16).')=='Widow.” (1 Kings 17:16).'
