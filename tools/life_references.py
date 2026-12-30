"""Restore only dangling references with unambiguous chapter and verse in the source."""
import re
BOOKS=dict(x.split('=',1) for x in """Мф=Matthew|Лк=Luke|Пс=Psalm|Діян=Acts|Рим=Romans|Ін=John|1Кор=1 Corinthians|2Тим=2 Timothy|Мк=Mark|Дан=Daniel|Гал=Galatians|Іс=Isaiah|Зах=Zechariah|Флп=Philippians|1Пет=1 Peter|Кол=Colossians|Євр=Hebrews|Одкр=Revelation|1Тим=1 Timothy|Тит=Titus|Флм=Philemon|3Цар=1 Kings|Іов=Job|Вих=Exodus|Іоїл=Joel|Єз=Ezekiel|Бут=Genesis|Втор=Deuteronomy|Притч=Proverbs|Єр=Jeremiah|1Цар=1 Samuel|Ос=Hosea|Тов=Tobit|Еф=Ephesians|1Ін=1 John|Чис=Numbers|2Сол=2 Thessalonians|Агг=Haggai|Мих=Micah|Сир=Sirach|Прем=Wisdom|2Кор=2 Corinthians|2Мак=2 Maccabees|Як=James""".split('|'))
SOURCE=re.compile(r'(?<!\w)([1-4]?[А-ЯІЇЄ][а-яіїєґ]{1,10})\.? *(\d+:\d+(?:[–-]\d+)?)\)')
ORPHAN=re.compile(r'(?<=[.”!?"]) (\d+:\d+(?:[–-]\d+)?)\)')
def restore(uk,en):
    en=en.replace('(Rom. (Matt. 6:21,22)','(Romans 6:21–22)') if 'Рим. 6:21,22' in uk else en
    if not ORPHAN.search(en):return en
    refs={}
    for book,ref in SOURCE.findall(uk):
        refs.setdefault(ref.replace('-','–'),set()).add(book)
    def match(m):
        ref=m[1].replace('-','–')
        choices=refs.get(ref,set())
        if len(choices)!=1:return m[0]
        book=BOOKS.get(next(iter(choices)))
        if not book or re.search(r'\([^()]{0,28}$',en[:m.start()]):return m[0]
        return f' ({book} {ref})'
    return ORPHAN.sub(match,en)
