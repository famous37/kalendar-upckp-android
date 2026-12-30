"""Resolve reviewed source references for offline reading, without appointing services."""
import json
import re
import sys
from pathlib import Path
from octoechos_edition import WEEKDAYS, BILINGUAL_RECORDS, check_translation, check_weekday_positions, expected_books, verify_shape

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'app/src/main/java/com/shlemko/upckpcalendar'
ODES = [1,3,4,5,6,7,8,9]
BOOKS = {
    'first_resurrection': ('Воскресний канон','Resurrection canon'),
    'cross_resurrection': ('Хрестовоскресний канон','Cross and Resurrection canon'),
    'theotokos': ('Богородичний канон','Canon to the Theotokos'),
    'penitential': ('Понеділок · покаянний канон утрені','Monday · penitential canon at Matins'),
    'angels': ('Понеділок · канон ангелам на утрені','Monday · canon to the angels at Matins'),
    'penitential_tuesday': ('Вівторок · покаянний канон утрені', 'Tuesday · penitential canon at Matins'),
    'forerunner_tuesday': ('Вівторок · канон Іоанові Предтечі на утрені', 'Tuesday · canon to St John the Forerunner at Matins'),
    'cross_wednesday': ('Середа · канон Чесному й Животворчому Хресту на утрені', 'Wednesday · canon to the Precious and Life-giving Cross at Matins'),
    'theotokos_wednesday': ('Середа · канон Пресвятій Богородиці на утрені', 'Wednesday · canon to the Most Holy Theotokos at Matins'),
    'apostles_thursday': ('Четвер · канон апостолам на утрені', 'Thursday · canon to the Apostles at Matins'),
    'nicholas_thursday': ('Четвер · канон святителеві Миколаю на утрені', 'Thursday · canon to St Nicholas at Matins'),
    'cross_friday': ('П’ятниця · канон Чесному й Животворчому Хресту на утрені', 'Friday · canon to the Precious and Life-giving Cross at Matins'),
    'theotokos_friday': ('П’ятниця · канон Пресвятій Богородиці на утрені', 'Friday · canon to the Most Holy Theotokos at Matins'),
    'saints_saturday': ('Субота · канон святим на утрені', 'Saturday · canon to the saints at Matins'),
    'departed_saturday': ('Субота · канон за спочилих', 'Saturday · canon for the departed'),
    'theotokos_supplicatory': ('На понеділок · молебний канон Богородиці на повечір’ї','For Monday · supplicatory canon to the Theotokos at Compline'),
    'theotokos_supplicatory_tuesday': ('На вівторок · канон Богородиці на повечір’ї','For Tuesday · canon to the Theotokos at Compline'),
    'theotokos_supplicatory_wednesday': ('На середу · канон Богородиці на повечір’ї','For Wednesday · canon to the Theotokos at Compline'),
    'theotokos_supplicatory_thursday': ('На четвер · канон Богородиці на повечір’ї','For Thursday · canon to the Theotokos at Compline'),
    'theotokos_supplicatory_friday': ('На п’ятницю · канон Богородиці на повечір’ї','For Friday · canon to the Theotokos at Compline'),
    'theotokos_supplicatory_saturday': ('На суботу · канон Богородиці на повечір’ї','For Saturday · canon to the Theotokos at Compline'),
    'monday': ('Понеділок · піснеспіви','Monday · hymns'),
    'tuesday': ('Вівторок · піснеспіви','Tuesday · hymns'),
    'wednesday': ('Середа · піснеспіви','Wednesday · hymns'),
    'thursday': ('Четвер · піснеспіви','Thursday · hymns'),
    'friday': ('П’ятниця · піснеспіви','Friday · hymns'),
    'saturday': ('Субота · піснеспіви','Saturday · hymns')
}
KINDS = {
    'refrain': ('Приспів','Refrain'),
    'irmos': ('Ірмос','Irmos'), 'troparion': ('Тропар','Troparion'),
    'theotokion': ('Богородичний','Theotokion'), 'sticheron': ('Стихира','Sticheron'),
    'sessional_hymn': ('Сідальний','Sessional hymn'), 'triadikon': ('Троїчний','Triadikon'),
    'beatitude_troparion': ('Тропар блаженних','Troparion at the Beatitudes'),
    'cross_theotokion': ('Хрестобогородичний','Cross-Theotokion')
}
DOXOLOGY = {
    'glory': ('Слава…','Glory…'), 'both_now': ('І нині…','Both now…'),
    'glory_both_now': ('Слава… І нині…','Glory… Both now…')
}
EVENINGS=(('У неділю ввечері','Sunday evening'),('У понеділок увечері','Monday evening'),
          ('У вівторок увечері','Tuesday evening'),('У середу ввечері','Wednesday evening'),
          ('У четвер увечері','Thursday evening'),('У п’ятницю ввечері','Friday evening'))
SLOTS = {
    'praises': ('На хвалітних','At the Praises'),
    'lord_i_have_cried': ('На «Господи, взиваю»','At “Lord, I have cried”'),
    'aposticha': ('На стиховні','Aposticha'), 'beatitudes': ('Блаженні','Beatitudes'),
    **{'kathisma_'+str(n): ('Після кафизми '+str(n),'After kathisma '+str(n)) for n in (1,2,3)}
}
SERVICES = {'vespers':('Вечірня напередодні','Vespers on the eve'),
            'matins':('Утреня','Matins'),'liturgy':('Літургія','Divine Liturgy')}


def existing_irmoi():
    # Only accept the explicit bilingual arrays. Do not run a source expression.
    result = {}
    for label in ['RESURRECTION_IRMOI','BLIND_ASCENSION_TEXT','NATIVITY_TEXT','HOLY_SATURDAY_TEXT','THEOPHANY_TEXT','MEETING_TEXT']:
        resurrection = label == 'RESURRECTION_IRMOI'
        java = (JAVA / ('HymnCycle.java' if resurrection else 'KatavasiaCycle.java')).read_text()
        body = java.split(' '+label+'=')[1].split('};')[0]
        words = [json.loads(x) for x in re.findall(r'"(?:[^"\\]|\\.)*"',body)]
        assert len(words) == (128 if resurrection else 16), label
        for i in range(0,len(words),2):
            ode = ODES[(i//2)%8]
            key = (f'HymnCycle.resurrectionIrmos({i//16+1},{ode})' if resurrection else
                   f'KatavasiaCycle.text(Cycle.{label[:-5]},{ode},en)')
            result[key] = dict(kind='irmos',uk=words[i],en=words[i+1])
    return result


def load():
    records = existing_irmoi()
    books = {}
    covered = set()
    def register(node):
        if isinstance(node,list):
            for row in node:
                register(row)
        if not isinstance(node,dict):
            return
        if 'uk' in node or 'en' in node:
            assert node['id'] not in records and node['kind'] in KINDS
            check_translation(node)
            records[node['id']] = node
        for value in node.values():
            register(value)

    def add(key,tone,url,content,day=1):
        expected=(f'https://azbyka.ru/bogosluzhenie/oktoih-voskresnyj-glas-{tone}/' if day==1 else
                  f'https://xn----7sbahbba0chrecjllhdbcuymu3s.xn--p1ai/bogoslujebnie/oktoih/{tone}_{day}.html')
        assert url==expected and (key,tone) not in books, (key,tone,day)
        assert key in BOOKS and 1<=tone<=8
        books[key,tone] = (url,content,day)

    for path in sorted((ROOT/'liturgical-corpus/octoechos').glob('*/*.json')):
        data = json.loads(path.read_text())
        assert data['status']=='draft_translations_for_editorial_review'
        register(data)
        if 'tones' not in data:
            check_weekday_positions(data,covered)
        if 'tones' in data:
            for t in data['tones']:
                add(data['canon'],t['tone'],t['source_url'],t)
        elif 'sections' in data:
            day=data['liturgical_day']
            weekday=WEEKDAYS.index(day)
            assert data['source_url'].endswith(f"/{data['tone']}_{weekday+2}.html"),day
            slots=['lord_i_have_cried','aposticha','kathisma_1','kathisma_2',
                   'praises' if day=='saturday' else 'kathisma_3','aposticha','beatitudes']
            services=['vespers']*2+['matins']*4+['liturgy']
            assert [(s['service'],s['slot']) for s in data['sections']]==list(zip(services,slots)),day
            add(day,data['tone'],data['source_url'],data,weekday+2)
        else:
            if data.get('service')=='matins':
                weekday=WEEKDAYS.index(data['liturgical_day'])
                assert data['source_url'].endswith(f"/{data['tone']}_{weekday+2}.html")
                assert data['canon_order']=='interleave_by_ode' and len(data['canons'])==2
                first,second=data['canons']
                for a,b in zip(first['odes'],second['odes']):
                    ir=b['irmos']
                    if ir.get('rubric')=='same_irmos_as_preceding_canon':
                        assert ir['ref']==(a['irmos'].get('ref') or a['irmos']['id'])
                first['paired_key']=second['canon']
                first['between_odes']=data.get('between_odes_rubrics',[])
                first['closing_order']=data['closing_rubrics']
                for item in data['canons']:
                    if 'ukrainian_comparison_source_url' in data:
                        item['ukrainian_comparison_source_url']=data['ukrainian_comparison_source_url']
            if data.get('service')=='compline':
                day=data['liturgical_day']
                weekday=WEEKDAYS.index(day)
                previous='sunday' if not weekday else WEEKDAYS[weekday-1]
                assert data['civil_day']==previous+'_evening'
                assert data['source_url'].endswith(f"/{data['tone']}_{weekday+2}.html"),day
                assert data['canon']=='theotokos_supplicatory'+('_'+day if weekday else '')
                assert [a['after_ode'] for a in data['interludes']]==[6]
                for ode in data['odes']:
                    stanzas=ode['hymns']
                    # A printed refrain belongs to its particular ode. Never expand
                    # it by inference to the other odes or confuse it with a troparion.
                    if stanzas[0]['kind']=='refrain':
                        assert ode['ode']==1 and not stanzas[0].get('doxology')
                        stanzas=stanzas[1:]
                    assert all(h['kind']=='troparion' for h in stanzas)
                    assert [h.get('doxology') for h in stanzas]==[None,None,'glory','both_now']
            for canon in data.get('canons',[data]):
                add(canon['canon'],data['tone'],data['source_url'],canon,WEEKDAYS.index(data['liturgical_day'])+2)
    assert {key:item[2] for key,item in books.items()}==expected_books()
    assert sum('id' in item for item in records.values())==BILINGUAL_RECORDS
    return records,books


def render(records,books,lang):
    i = int(lang=='en')
    used=set()
    def verse(entry):
        ref=entry.get('ref')
        row=records[ref] if ref else entry
        if 'id' in row:used.add(row['id'])
        assert row['kind']==entry.get('kind','irmos')
        flag=row.get('status')
        assert flag in (None,'provisional_variant_needs_witness_verification')
        # The cue belongs to this position. Reusing the same stanza elsewhere
        # must never carry over the original position's doxology.
        label=KINDS[row['kind']][i]
        if entry.get('doxology'):
            label=DOXOLOGY[entry['doxology']][i]+' · '+label
        if entry.get('theme')=='martyrion' and row['kind']=='troparion':
            label=label.replace(KINDS['troparion'][i],('Мученичий','Martyrikon')[i])
        if entry.get('rubric')=='if_no_menaion':
            label+=(' · коли немає Мінеї',' · if there is no Menaion')[i]
        if entry.get('rubric')=='if_no_menaion_stichera':
            label+=(' · коли в Мінеї немає стихир святому',
                    ' · if the Menaion has no stichera for the saint')[i]
        if 'explicit_repeat' in entry:
            assert type(entry['explicit_repeat']) is int and entry['explicit_repeat']==2
            label+=(' · двічі',' · twice')[i]
        return [label,row[lang],bool(flag)]

    out=[]
    for key,tone in sorted(books,key=lambda pair:(pair[1],list(BOOKS).index(pair[0]))):
        url,book,day=books[key,tone]
        evening=EVENINGS[day-2][i] if book.get('service')=='compline' else ''
        groups=[]
        if 'odes' in book:
            assert [o['ode'] for o in book['odes']]==ODES
            for ode in book['odes']:
                n=ode['ode']
                entry=ode.get('irmos') or {'ref':ode['irmos_ref']}
                if 'ref' in entry:
                    assert int(re.findall(r'\d+',entry['ref'])[-1])==n,entry
                verses=[verse(entry)]+[verse(h) for h in ode['hymns']]
                assert len(verses)>1
                groups.append([('Пісня ','Ode ')[i]+str(n),verses])
                for part in book.get('interludes',[]):
                    if part['after_ode']==n:
                        groups.append([('Після пісні ','After ode ')[i]+str(n),[verse(h) for h in part['hymns']]])
        else:
            for section in book['sections']:
                label=SERVICES[section['service']][i]+' · '+SLOTS[section['slot']][i]
                groups.append([label,[verse(h) for h in section['hymns']]])
        title=BOOKS[key][i]
        if key=='theotokos_supplicatory' and tone==4:
            title=('На понеділок · канон Богородиці на повечір’ї',
                   'For Monday · canon to the Theotokos at Compline')[i]
        if key=='theotokos_supplicatory_thursday' and tone==3:
            title=('На четвер · молебний канон Богородиці на повечір’ї',
                   'For Thursday · supplicatory canon to the Theotokos at Compline')[i]
        if key=='theotokos_supplicatory' and tone==2:
            title=('На понеділок · похвальний канон Богородиці на повечір’ї',
                   'For Monday · canon of praise to the Theotokos at Compline')[i]
        out.append(dict(key=key,tone=tone,day=day,evening=evening,title=title,source=url,groups=groups))
        if key=='departed_saturday':
            condition={
                'when_no_menaion_or_at_memorial_over_koliva':(
                    'Коли немає Мінеї або під час поминання над кутею',
                    'When there is no Menaion or at a memorial over kollyva'),
                'if_no_menaion':('Коли немає Мінеї','When there is no Menaion')
            }[book['rubric']][i]
            out[-1]['condition']=condition
            out[-1]['title']+=(', ' if not i else ' ')+condition[0].lower()+condition[1:]
        if book.get('paired_key'):
            partner=books[book['paired_key'],tone]
            assert partner[2]==day and partner[0]==url
            order=book['closing_order']
            if not order:
                # Tone 4 Thursday goes directly from ode nine to the aposticha (344).
                assert (tone,day)==(4,5) and order==[], (tone,day)
                ending=''
            else:
                assert (tone,day)!=(4,5)
                assert order[0]['ref']=='axion_estin' and order[1]['ref'] in ('litany','little_litany')
                tail=[cue['ref'] for cue in order[2:]]
                assert tail in (['exapostilarion','usual_psalms'],['exapostilarion','usual_continuation'],
                                ['usual_continuation'],['exapostilarion']), (tone,day,tail)
                ending=['«Достойно є…»','“It is truly meet…”'][i]
                if order[0].get('prostration'):
                    ending+=(' і земний поклін',' and a prostration')[i]
                elif order[0].get('bow'):
                    ending+=(' і поклін',' and a bow')[i]
                small=order[1]['ref']=='little_litany'
                ending+=('. Мала єктенія.' if small else '. Єктенія.',
                         '. Little litany.' if small else '. Litany.')[i]
                for cue in tail:
                    ending+={
                        'exapostilarion':(' Світильний за уставом.',' Exapostilarion according to the order of the day.'),
                        'usual_psalms':(' Звичайні псалми.',' The usual psalms.'),
                        'usual_continuation':(' Далі за звичаєм.',' Continue as usual.')
                    }[cue][i]
            afterEight=''
            if book['between_odes']:
                rubric,=book['between_odes']
                assert rubric['after_ode']==8 and rubric['ref']=='magnificat'
                afterEight=('Пісня Богородиці','The Magnificat')[i]
                if rubric.get('bows'):afterEight+=(' з поклонами',' with bows')[i]
                if rubric.get('verses_with_refrains'):afterEight+=(' з приспівами',' with refrains')[i]
            out[-1]['paired']=[book['paired_key'],afterEight,ending]
        if evening:
            assert book['interludes'][0]['preceding_rubrics']==[
                {'ref':'kyrie_eleison','repeat':3},{'ref':'glory_both_now'}]
            assert book['closing_rubric']['ref']=='axion_estin'
            out[-1]['beforeSessional']=('«Господи, помилуй» тричі. Слава… І нині…',
                                         '“Lord, have mercy” three times. Glory… Both now…')[i]
            out[-1]['closing']=('Після канону — «Достойно є…»','After the canon, “It is truly meet…”')[i]
            rubric=book['closing_rubric']
            if rubric.get('prostration'):
                out[-1]['closing']+=(' і земний поклін',' and a prostration')[i]
            elif rubric.get('bow'):
                out[-1]['closing']+=(' і поклін',' and a bow')[i]
            continuation=book['closing_rubric']['continuation']
            assert continuation in ('usual','trisagion','troparia','troparion')
            text=out[-1]['closing']+'.'
            if continuation=='trisagion':
                text+=(' Трисвяте.',' Trisagion.')[i]
            if continuation in ('troparion','troparia'):
                name=('тропар','the troparion') if continuation=='troparion' else ('тропарі','the troparia')
                text+=(' Трисвяте. Після «Отче наш» — ',' Trisagion. After the Lord’s Prayer, ')[i]
                if rubric.get('priest_exclamation'):
                    text+=('виголос священника, потім ','the priest’s exclamation, then ')[i]
                text+=name[i]+'.'
            out[-1]['closing']=text+(' Далі за звичаєм і відпуст.',' Continue as usual, then the dismissal.')[i]
        # The Ukrainian edition files the previous evening under its civil day.
        def ukrainian(slot):
            slug=('subota','nedilya','ponedilok','vivtorok','sereda','chetver','pyatnytsya','subota-2')[slot]
            return f'https://parafia.org.ua/biblioteka/bohosluzhbovi-knyzhky/oktojih/hlas-{tone}-{slug}/'
        comparison=ukrainian(day-1 if evening else day)
        assert book.get('ukrainian_comparison_source_url',comparison)==comparison
        out[-1]['ukEdition']=comparison
        if key in WEEKDAYS:
            vespers=ukrainian(day-1)
            assert book.get('ukrainian_vespers_source_url',vespers)==vespers
            out[-1]['ukVespers']=vespers
    unused={key for key,row in records.items() if 'id' in row}-used
    assert not unused,sorted(unused)
    verify_shape(out)
    return out


def inventory(pack):
    """One entry per selection, its tone, day (Sunday = 1), key and stanza counts by section."""
    return [str(b['tone'])+'/'+str(b['day'])+'/'+b['key']+'/'+','.join(str(len(rows)) for _,rows in b['groups'])
            + ('/'+b['paired'][0] if 'paired' in b else '')
            + ('/magnificat' if 'paired' in b and b['paired'][1] else '')
            + ('/no-ending' if 'paired' in b and b['paired'][2]=='' else '') for b in pack]


def verify_readers(pack, refresh=False):
    # A reviewed inventory lives in both offline readers. Refresh only when
    # deliberately changing the edition, then review the diff before committing.
    entries=inventory(pack)
    for path,spaces in ((ROOT/'archive/services/OctoechosReader.java',8),(ROOT/'archive/services/octoechos.mjs',2)):
        content=path.read_text()
        start=content.index('// BEGIN BOOK INDEX')+len('// BEGIN BOOK INDEX')
        end=content.rindex('// END BOOK INDEX')
        lines=',\n'.join(' '*spaces+json.dumps(entry) for entry in entries)
        indexed=content[:start]+'\n'+lines+'\n'+' '*spaces+content[end:]
        if indexed!=content:
            if not refresh:
                raise ValueError(f'{path.name} requires a reviewed index. Run tools/build-octoechos.py --refresh-index')
            path.write_text(indexed)


if __name__=='__main__':
    records,books=load()
    packs=[render(records,books,lang) for lang in ('uk','en')]
    assert inventory(packs[0])==inventory(packs[1])
    targets=sys.argv[1:]
    refresh=bool(targets and targets[0]=='--refresh-index')
    if refresh: targets=targets[1:]
    verify_readers(packs[0], refresh)
    for lang,pack in zip(('uk','en'),packs):
        lines=[entry for book in pack for _,group in book['groups'] for entry in group]
        print(lang,len(pack),'selections',len(lines),'texts',sum(v[2] for v in lines),'provisional placements')
        assert len({v[1] for v in lines})>650
        for target in targets:
            folder=Path(target)
            folder.mkdir(exist_ok=True,parents=True)
            (folder/f'octoechos-{lang}.json').write_text(json.dumps(pack,ensure_ascii=False,separators=(',',':')))
