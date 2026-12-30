"""Check pack structure, source resolution and rejection of broken references."""
import copy, json, runpy, sys
from octoechos_edition import TONES, check_translation, check_weekday_positions, verify_shape
from pathlib import Path
module = runpy.run_path(str(Path(__file__).with_name('build-octoechos.py')))
records,books = module['load']()
render=module['render']
for lang in ('uk','en'):
    pack=render(records,books,lang)
    if len(sys.argv)>1:
        assert json.loads((Path(sys.argv[1])/f'octoechos-{lang}.json').read_text())==pack
    verify_shape(pack)
    compline=[b for b in pack if b['key'].startswith('theotokos_supplicatory')]
    assert [b['day'] for b in compline if b['tone']==1]==[2,3,4,5,6,7]
    assert [sum(b['day']==d and b['tone']==1 for b in pack) for d in range(1,8)]==[3,4,4,4,4,4,4]
    second_monday=next(b for b in pack if b['tone']==2 and b['key']=='monday')
    conditional='коли немає Мінеї' if lang=='uk' else 'if there is no Menaion'
    assert [i for i,v in enumerate(second_monday['groups'][0][1]) if conditional in v[0]]==[3,4,5]
    third_week=[b for b in pack if b['tone']==3 and b['key'] in
                ('monday','tuesday','wednesday','thursday','friday','saturday')]
    for b in third_week:
        conditional_rows=[i for i,v in enumerate(b['groups'][0][1]) if conditional in v[0]]
        assert conditional_rows==([3,4,5] if b['day'] in (2,3,5) else []),b['key']
        assert len(b['groups'])==7
    assert [len(rows) for _,rows in third_week[5]['groups']]==[7,4,3,4,6,4,6]
    assert third_week[2]['groups'][5][1][2][1]!=third_week[3]['groups'][5][1][2][1]
    fourth_week=[b for b in pack if b['tone']==4 and b['key'] in module['WEEKDAYS']]
    for b in fourth_week:
        conditional_rows=[i for i,v in enumerate(b['groups'][0][1]) if conditional in v[0]]
        assert conditional_rows==([3,4,5] if b['day'] in (2,4,6) else []), b['key']
    opening=fourth_week[4]['groups'][0][1]
    assert opening[3]==opening[4] and opening[3]!=opening[5]
    saturday4=fourth_week[5]['groups']
    assert [len(rows) for _,rows in saturday4]==[7,4,3,4,7,4,6]
    assert saturday4[0][1][0]==saturday4[0][1][1]
    assert saturday4[4][1][-2][0].startswith('Слава…' if lang=='uk' else 'Glory…')
    assert saturday4[4][1][-1][0].startswith('І нині…' if lang=='uk' else 'Both now…')
    fifth_week=[b for b in pack if b['tone']==5 and b['key'] in module['WEEKDAYS']]
    assert [b['day'] for b in fifth_week]==list(range(2,8))
    for b in fifth_week:
        d=b['day']
        assert [len(rows) for _,rows in b['groups']]==[7,4,3,4,{2:2,7:6}.get(d,3),4,7 if d==5 else 6]
        assert not any(conditional in v[0] for v in b['groups'][0][1])
    assert fifth_week[3]['groups'][3][1][0]==fifth_week[3]['groups'][3][1][1]
    assert fifth_week[5]['groups'][0][1][3]==fifth_week[5]['groups'][0][1][4]
    assert all(bool(b['evening'])==(b in compline) for b in pack)
    for tone,(_,count,_,_,_) in TONES.items():
        assert [b['ukEdition'].split('/')[-2] for b in compline if b['tone']==tone]==[
            f'hlas-{tone}-'+d for d in ['nedilya','ponedilok','vivtorok','sereda','chetver','pyatnytsya'][:count]]
    for b in compline:
        assert ('тричі' if lang=='uk' else 'three times') in b['beforeSessional']
        assert ('Достойно' if lang=='uk' else 'truly meet') in b['closing']
        lead=b['tone']==5 and b['day'] in (3,5)
        assert [len(rows) for _,rows in b['groups']]==[6 if lead else 5]+[5]*4+[1]+[5]*3
        first_rows=b['groups'][0][1]
        refrain='Приспів' if lang=='uk' else 'Refrain'
        assert [j for j,row in enumerate(first_rows) if row[0]==refrain]==([1] if lead else [])
        if lead:
            assert books[b['key'],5][1]['odes'][0]['hymns'][0]['source_line']==66
        assert b['groups'][5][0]==('Після пісні 6' if lang=='uk' else 'After ode 6')
        for _,rows in b['groups']:
            if len(rows)==1:continue
            assert rows[-2][0].startswith('Слава…' if lang=='uk' else 'Glory…')
            assert rows[-1][0].startswith('І нині…' if lang=='uk' else 'Both now…')
    monday2,tuesday2=[b for b in compline if b['tone']==2][:2]
    assert ('похвальний' if lang=='uk' else 'of praise') in monday2['title']
    assert monday2['groups'][0][1][0]==tuesday2['groups'][0][1][0]
    for i in [3,8]:
        assert monday2['groups'][i][1][0]==tuesday2['groups'][i][1][0]
    bow='поклін' if lang=='uk' else 'a bow'
    assert bow not in monday2['closing'] and bow in tuesday2['closing']
    wed2,thu2=[b for b in compline if b['tone']==2][2:4]
    for b in (wed2,thu2):
        assert bow in b['closing'] and b['groups'][5][1][0][0] in ('Сідальний','Sessional hymn')
    assert [j for j,(a,b) in enumerate(zip(wed2['groups'],thu2['groups'])) if a[1][0]!=b[1][0]]==[2,5]
    closing=[b['closing'] for b in compline if b['tone']==1]
    assert [bow in line for line in closing]==[False,True,True,True,True,False]
    for word,active in [(('Трисвяте','Trisagion'),[1,2,3,4]),(('Отче наш','Lord’s Prayer'),[2,3,4])]:
        assert [i for i,line in enumerate(closing) if word[int(lang=='en')] in line]==active
    assert all(('відпуст' if lang=='uk' else 'dismissal') in b['closing'] for b in compline)
    evenings3=[b for b in compline if b['tone']==3]
    for b in evenings3:
        d=b['day']
        assert (('молебний' if lang=='uk' else 'supplicatory') in b['title'])==(d in (2,5))
        closing=b['closing']
        assert ('Трисвяте' if lang=='uk' else 'Trisagion') in closing
        assert ('Отче наш' if lang=='uk' else 'Lord’s Prayer') in closing
        assert (('земний поклін' if lang=='uk' else 'a prostration') in closing)==(d==4)
        assert (bow in closing)==(d not in ((7,) if lang=='uk' else (4,7)))
        assert (('виголос' if lang=='uk' else 'exclamation') in closing)==(d==6)
        plural='тропарі.' if lang=='uk' else 'the troparia.'
        singular='тропар.' if lang=='uk' else 'the troparion.'
        assert (singular if d in (3,4) else plural) in closing
    assert evenings3[0]['groups'][-1][1][0][1]==records['octoechos.weekday.3.mon.compline.theotokos.9.irmos'][lang]
    assert evenings3[1]['groups'][-1][1][0][1]==records['KatavasiaCycle.text(Cycle.MEETING,9,en)'][lang]
    wed_sessional=evenings3[2]['groups'][5][1][0]
    assert wed_sessional[1]==third_week[2]['groups'][2][1][2][1]
    assert wed_sessional[0]!=third_week[2]['groups'][2][1][2][0]
    evenings4=[b for b in compline if b['tone']==4]
    for b in evenings4:
        d=b['day']
        assert ('молебний' if lang=='uk' else 'supplicatory') not in b['title']
        closing=b['closing']
        assert ('Трисвяте' if lang=='uk' else 'Trisagion') in closing
        assert ('Отче наш' if lang=='uk' else 'Lord’s Prayer') in closing
        prostration=('земний поклін' if lang=='uk' else 'a prostration') in closing
        assert prostration==(d in (2,4,5,7)),d
        assert (bow in closing or prostration)==(d!=3)
        assert ('виголос' if lang=='uk' else 'exclamation') not in closing
        plural='тропарі.' if lang=='uk' else 'the troparia.'
        singular='тропар.' if lang=='uk' else 'the troparion.'
        assert (singular if d in (6,7) else plural) in closing
    for i,o in ((0,1),(1,3),(7,8),(8,9)):
        assert evenings4[0]['groups'][i][1][0][1]==records[f'HymnCycle.resurrectionIrmos(4,{o})'][lang]
    shared_opening=records['HymnCycle.resurrectionIrmos(2,1)'][lang]
    for b in pack:
        if b['tone']==2 and b['key'] in ['first_resurrection','theotokos_supplicatory',
                'theotokos_supplicatory_tuesday','theotokos_supplicatory_friday']:
            assert b['groups'][0][1][0][1]==shared_opening
    fri2,sat2=[b for b in compline if b['tone']==2][4:6]
    assert ('тропарі.' if lang=='uk' else 'the troparia.') in fri2['closing']
    assert ('тропар.' if lang=='uk' else 'the troparion.') in sat2['closing']
    assert [r[0] for _,r in sat2['groups'] if len(r)>1]==[r[0] for _,r in thu2['groups'] if len(r)>1]
    assert next(b for b in pack if b['tone']==2 and b['key']=='friday')['groups'][2][1][2][1]==fri2['groups'][5][1][0][1]
    assert [b['day'] for b in compline if b['tone']==2]==list(range(2,8))
    thu=compline[3]
    assert thu['evening']==('У середу ввечері' if lang=='uk' else 'Wednesday evening')
    assert thu['ukEdition'].endswith('/hlas-1-sereda/')
    assert thu['groups'][0][1][0]==compline[1]['groups'][0][1][0]
    assert ('моєї плоті' if lang=='uk' else 'my flesh') in thu['groups'][7][1][2][1]
    friday=compline[4]['groups'][2][1][0]
    assert friday[1]==records['KatavasiaCycle.text(Cycle.NATIVITY,4,en)'][lang]
    assert ('Ти прийшов, Всехвальний' if lang=='uk' else 'you came, O Praised One') in friday[1]
    wed=next(b for b in pack if b['key']=='wednesday')
    sessional=compline[2]['groups'][5][1][0]
    shared_hymn=wed['groups'][3][1][3]
    assert sessional[1]==shared_hymn[1] and sessional[0]!=shared_hymn[0]
    def one(key):
        return next(b for b in pack if b['key']==key and b['tone']==1)
    first,second=map(one,('penitential_tuesday','forerunner_tuesday'))
    assert first['day']==second['day']==3
    assert first['ukEdition']==second['ukEdition'] and first['ukEdition'].endswith('/hlas-1-vivtorok/')
    assert [len(rows) for _,rows in second['groups']]==[5,5,5,5,5,6,5,6]
    for (_,a),(_,b) in zip(first['groups'],second['groups']):
        assert a[0]==b[0] and len(a)==6
        assert [line[0] for line in a[3:5]]==[('Мученичий' if lang=='uk' else 'Martyrikon')]*2
    def repeats(key):
        return sum(label.endswith((' · двічі',' · twice')) for _,rows in one(key)['groups'] for label,_,_ in rows)
    assert repeats('angels')==4 and repeats('forerunner_tuesday')==0
    assert repeats('theotokos_wednesday')==6
    assert [i for i,(_,rows) in enumerate(one('theotokos_wednesday')['groups'])
            if rows[1][0].endswith((' · двічі',' · twice'))]==[1,2,4,5,6,7]
    assert repeats('apostles_thursday')==8 and repeats('nicholas_thursday')==0
    assert all(a[0]==b[0] for (_,a),(_,b) in zip(one('apostles_thursday')['groups'],one('first_resurrection')['groups']))
    assert one('cross_friday')['groups'][3][1][0]==one('nicholas_thursday')['groups'][3][1][0]
    assert one('theotokos_friday')['groups'][1][1][0]==one('cross_friday')['groups'][1][1][0]
    departed=one('departed_saturday')
    assert departed['day']==7 and ('Мінеї' if lang=='uk' else 'Menaion') in departed['title']
    assert [i for i,row in enumerate(departed['groups'][0][1]) if row[0] in ('Приспів','Refrain')]==[1,3]
    departed2=next(b for b in pack if b['key']=='departed_saturday' and b['tone']==2)
    assert departed2['condition']==('Коли немає Мінеї' if lang=='uk' else 'When there is no Menaion')
    kollyva='кутею' if lang=='uk' else 'kollyva'
    assert kollyva in departed['condition'] and kollyva not in departed2['title']
    for j in (1,3):assert departed2['groups'][0][1][j]==departed['groups'][0][1][j]
    for canon in [b for b in pack if b['key'] in ('saints_saturday','departed_saturday')]:
        for _,rows in canon['groups']:
            assert rows[-2][0].startswith(('Слава…','Glory…'))
            assert rows[-1][0].startswith(('І нині…','Both now…'))
    shared_fourth=[next(rows[0][1] for group,rows in b['groups']
                        if group==('Пісня 7' if lang=='uk' else 'Ode 7'))
                   for b in pack if b['tone']==4 and b['key'] in
                   ('forerunner_tuesday','theotokos_supplicatory_saturday')]
    assert len(shared_fourth)==2 and shared_fourth[0]==shared_fourth[1]
    def third(key,ode,position=0):
        entry=next(b for b in pack if b['tone']==3 and b['key']==key)
        return next(rows[position][1] for label,rows in entry['groups'] if label==('Пісня ' if lang=='uk' else 'Ode ')+str(ode))
    assert third('penitential',6)==third('theotokos_supplicatory_friday',6)
    assert third('forerunner_tuesday',7)==third('theotokos_supplicatory_friday',7)
    assert third('penitential',7)!=third('forerunner_tuesday',7)
    assert third('theotokos_friday',8,1)==third('theotokos_supplicatory_thursday',8,1)
    saints4=books['saints_saturday',4][1]['odes']
    departed4=books['departed_saturday',4][1]['odes']
    assert [sum(1+len(o['hymns']) for o in group) for group in (saints4,departed4)]==[48,42]
    assert [o['hymns'][-1]['ukrainian_source_line'] for o in saints4]==[54,81,103,126,148,170,193,213]
    for ode in saints4+departed4[-1:]:
        assert ode['hymns'][-1]['doxology_source']=='ukrainian_comparison_source_url'
    assert departed4[-1]['hymns'][-1]['ukrainian_source_line']==221
    assert [v['kind'] for v in departed4[0]['hymns']].count('refrain')==2
    first_saturday=books['saints_saturday',3][1]
    assert [o['hymns'][-1]['ukrainian_source_line'] for o in first_saturday['odes']]==[56,88,110,133,156,178,200,221]
    departed3=books['departed_saturday',3][1]['odes']
    assert [v['kind'] for v in departed3[0]['hymns']].count('refrain')==2
    assert departed3[-1]['hymns'][-2]['parallel_source_line']==794
    pairs=[b for b in pack if 'paired' in b]
    assert len(pairs)==sum(morning for _,_,morning,_,_ in TONES.values())
    for first in pairs:
        other=pack[pack.index(first)+1]
        assert first['paired'][0]==other['key']
        assert all(first[k]==other[k] for k in ('day','tone','source','ukEdition'))
        assert len(first['groups'])==len(other['groups'])==8
        assert [g[0] for g in first['groups']]==[g[0] for g in other['groups']]
    for b in (b for b in pairs if b['tone']==3):
        d=b['day']
        partner,magnificat,ending=b['paired']
        assert bool(magnificat)==(d!=3)
        assert (('з поклонами' if lang=='uk' else 'with bows') in magnificat)==(d==5)
        assert ('Єктенія.' if lang=='uk' else 'Litany.') in ending
        assert (('Світильний' if lang=='uk' else 'Exapostilarion') in ending)==(d!=4)
        assert (('псалми' if lang=='uk' else 'psalms') in ending)==(d in (2,3,7))
        assert (('за звичаєм' if lang=='uk' else 'as usual') in ending)==(d==4)
        assert ('поклін' if lang=='uk' else 'a bow') not in ending
        # Exact position of each repeat in the Slavonic day, not just its total.
        double=[row['source_line'] for k in [b['key'],partner] for ode in books[k,3][1]['odes']
                for row in ode['hymns'] if row.get('explicit_repeat')==2]
        assert double=={2:[285,305,347],4:[191,272,292],5:[181,200,220,239,259,279,299,319]}.get(d,[])
        if d==7:
            second=next(p for p in pack if p['tone']==3 and p['key']==partner)
            assert second['condition']==departed2['condition']
    for b in (b for b in pairs if b['tone']==4):
        d=b['day']
        partner,mag,end=b['paired']
        assert bool(mag)==(d in (2,3,6))
        if d==5:
            assert end==''
            assert books['thursday',4][1]['sections'][5]['hymns'][0]['source_line']==345
        else:
            assert ('Єктенія.' if lang=='uk' else 'Litany.') in end
            assert ('Світильний' if lang=='uk' else 'Exapostilarion') in end
            assert ('псалми' if lang=='uk' else 'psalms') in end
            ground=('земний поклін' if lang=='uk' else 'a prostration') in end
            assert ground==(d==4)
            assert (bow in end or ground)==(d in (2,4,7))
        double=[row['source_line'] for k in [b['key'],partner] for ode in books[k,4][1]['odes']
                for row in ode['hymns'] if row.get('explicit_repeat')==2]
        assert double=={2:[194,213,253,273,293,313],4:[195,215,234],5:[186,206,226,247,267,287,307,327]}.get(d,[])
    monday_pair=next(b['paired'] for b in pairs if b['tone']==2 and b['day']==2)
    assert monday_pair[1]==('Пісня Богородиці' if lang=='uk' else 'The Magnificat')
    assert monday_pair[2].endswith('Далі за звичаєм.' if lang=='uk' else 'Continue as usual.')
    john=next(b for b in pack if b['tone']==2 and b['key']=='forerunner_tuesday')
    assert [len(r) for _,r in john['groups']]==[5,5,6,6,5,5,6,6]
    assert john['groups'][-1][1][-1][0]==('Тропар' if lang=='uk' else 'Troparion')
    wed_mary=books['theotokos_wednesday',2][1]['odes']
    assert [o['ode'] for o in wed_mary if o['irmos'].get('rubric')=='same_irmos_as_preceding_canon']==[4,7]
    assert not any('explicit_repeat' in h for o in wed_mary for h in o['hymns'])
    apostles2=books['apostles_thursday',2][1]['odes']
    assert [o['ode'] for o in apostles2 if o['hymns'][0].get('explicit_repeat')==2]==[1,4,5,7,8,9]
    nicholas=books['nicholas_thursday',2][1]['odes']
    assert [len(o['hymns']) for o in nicholas]==[4]*6+[5,5]
    assert [h['ukrainian_source_line'] for h in nicholas[-1]['hymns']]==[236,238,239,241,242]
    fri_cross=next(b for b in pack if b['tone']==2 and b['key']=='cross_friday')
    assert fri_cross['groups'][-1][1][0][1]==records['KatavasiaCycle.text(Cycle.THEOPHANY,9,en)'][lang]
    assert not fri_cross['paired'][1]
    for day,odes in ((4,[1,3,4]),(6,[5])):
        first=next(b for b in pairs if b['tone']==3 and b['day']==day)
        second=books[first['paired'][0],3][1]
        assert [o['ode'] for o in second['odes'] if o['irmos'].get('rubric')=='same_irmos_as_preceding_canon']==odes
    first_tone=[b['paired'] for b in pairs if b['tone']==1]
    assert [bool(p[1]) for p in first_tone]==[False,False,True,True,True,True]
    assert ('поклін' if lang=='uk' else 'a bow') in first_tone[1][2]
    assert ('земний поклін' if lang=='uk' else 'a prostration') in first_tone[4][2]
    assert ('приспівами' if lang=='uk' else 'refrains') in first_tone[5][1]
    flagged = [s for b in pack for _,v in b['groups'] for s in v if s[2]]
    assert not flagged
    shared='octoechos.cross-resurrection.8.4.irmos'
    def ode_four(data):
        return [b['groups'][2][1][0] for b in data
                if b['key'] in ('cross_resurrection','theotokos') and b['tone']==8]
    actual=ode_four(pack)
    assert len(actual)==2 and actual[0]==actual[1] and actual[0][1]==records[shared][lang]
    assert ('тайну Твого домобудівництва' if lang=='uk' else 'mystery of your dispensation') in actual[0][1]
    # Keep warning propagation covered even when the real edition has no open variants.
    simulated=copy.deepcopy((records,books))
    simulated[0][shared]['status']='provisional_variant_needs_witness_verification'
    assert all(row[2] for row in ode_four(render(*simulated,lang)))
    for fault in ('missing','wrong','mismatched','unreviewed'):
        bad=copy.deepcopy(books)
        section=bad['first_resurrection',1][1]['odes'][0]
        if fault=='wrong':section['irmos_ref']='HymnCycle.resurrectionIrmos(1,9)'
        if fault=='mismatched':section['hymns'][0]['ref']='HymnCycle.resurrectionIrmos(1,1)'
        if fault=='unreviewed':section['hymns'][0]['status']='excluded'
        if fault=='missing':section['irmos_ref']='not_found_1'
        try:render(records,bad,lang)
        except (KeyError,AssertionError):continue
        raise AssertionError(fault)
print('Octoechos · both languages and eight rejected corruptions verified')

# Retrieval line numbers may shift if a source site changes its navigation.
# A repeat points to a rubric. It must expand to the preceding text, never a
# second translation that could silently diverge from the original.
for tone in range(1,9):
    if tone==2:
        first=books['penitential',tone][1]['odes']
        second=books['angels',tone][1]['odes']
        assert all(a['irmos']['ref']!=b['irmos']['ref'] for a,b in zip(first,second))
        assert [o['ode'] for o in second if o['hymns'][0].get('explicit_repeat')==2]==[5,6,7,9]
    if tone==1:
        for earlier,again in zip(books['penitential',tone][1]['odes'],books['angels',tone][1]['odes']):
            same=again['irmos']
            assert same['rubric']=='same_irmos_as_preceding_canon'
            assert same['ref']==earlier['irmos']['ref']
            assert same['source_incipit']==earlier['irmos']['source_incipit']
    if tone==1:
        friday=books['friday',tone][1]['sections'][0]['hymns']
        assert friday[4]['rubric']=='repeat_preceding_sticheron'
        assert friday[4]['ref']==friday[3]['id'] and friday[4]['source_incipit']==friday[3]['source_incipit']

thursday=books['thursday',2][1]['sections']
assert [h.get('rubric') for h in thursday[0]['hymns'][3:6]]==['if_no_menaion_stichera']*3
sessional=thursday[3]['hymns']
assert sessional[1]['rubric']=='repeat_preceding_sessional_hymn'
assert sessional[1]['ref']==sessional[0]['id']

friday_two=books['friday',2][1]['sections'][0]['hymns'][3:6]
assert all(h.get('rubric')=='if_no_menaion' for h in friday_two)
assert len({h['id'] for h in friday_two})==3

# The Menaion condition belongs to specific stichera. An absent service
# and an absent set of stichera for the saint are distinct rubrics.
for day in module['WEEKDAYS']:
    for tone in (1,2):
        hymns=books[day,tone][1]['sections'][0]['hymns']
        conditional=[(i,h['rubric']) for i,h in enumerate(hymns) if h.get('rubric','').startswith('if_no_menaion')]
        expected=[]
        if tone==2 and day in ('monday','wednesday','thursday','friday'):
            cue='if_no_menaion_stichera' if day=='thursday' else 'if_no_menaion'
            expected=[(i,cue) for i in (3,4,5)]
        assert conditional==expected,(day,tone,conditional)
saturday_two=books['saturday',2][1]['sections']
assert [len(section['hymns']) for section in saturday_two]==[7,4,4,4,5,5,6]
opening=saturday_two[0]['hymns']
assert opening[1]['rubric']=='repeat_preceding_sticheron' and opening[1]['ref']==opening[0]['id']

# Swaps and substitutions must fail even when the overall row count is unchanged.
def expect_failure(fn,*args):
    try:
        fn(*args)
    except AssertionError:
        return
    raise AssertionError('accepted a corrupted edition')

for bad in ('', 'Lord Бог', 'Слово\u200b','Бoг',' слова','Слово\n'):
    expect_failure(check_translation,dict(id='test',uk=bad,en='Word'))
expect_failure(check_translation,dict(id='test',uk='Слово',en='Wоrd'))
# Misordered positions, missing incipits and unrecognised conditions must be
# rejected even when both languages and all section lengths still agree.
for fault in ('reorder','duplicate','missing','condition'):
    day=copy.deepcopy(books['monday',3][1])
    rows=day['sections'][0]['hymns']
    if fault=='reorder':rows[1],rows[2]=rows[2],rows[1]
    if fault=='duplicate':rows[1]['source_line']=rows[0]['source_line']
    if fault=='missing':rows[1]['source_incipit']=' '
    if fault=='condition':rows[3]['rubric']='unknown'
    expect_failure(check_weekday_positions,day)
for fault in ('omit_condition','wrong_ref','wrong_repeat'):
    day=copy.deepcopy(books['friday',4][1])
    echo=day['sections'][0]['hymns'][4]
    if fault=='omit_condition':del echo['rubric']
    if fault=='wrong_ref':echo['ref']=day['sections'][0]['hymns'][2].get('id')
    if fault=='wrong_repeat':echo['repeat']='unknown'
    expect_failure(check_weekday_positions,day)
# The continuation of a split Theotokion cannot become a separate hymn.
saturday4=books['saturday',4][1]
span=saturday4['sections'][0]['hymns'][-1]
assert (span['source_line'],span['source_end_line'])==(50,51)
for invalid in (49, True, '51', saturday4['sections'][1]['hymns'][0]['source_line']):
    bad_span=copy.deepcopy(saturday4)
    bad_span['sections'][0]['hymns'][-1]['source_end_line']=invalid
    expect_failure(check_weekday_positions,bad_span)
witness=set()
check_weekday_positions(saturday4,witness)
assert (saturday4['source_url'],51) in witness
overlap=copy.deepcopy(books['theotokos_supplicatory_saturday',4][1])
overlap['odes'][0]['irmos']['source_line']=51
expect_failure(check_weekday_positions,overlap,witness)
# Detect collisions across separate files from the same day.
witness=set()
check_weekday_positions(books['thursday',3][1],witness)
other=copy.deepcopy(books['theotokos_supplicatory_thursday',3][1])
other['odes'][0]['irmos']['source_line']=books['thursday',3][1]['sections'][1]['hymns'][-1]['source_line']
expect_failure(check_weekday_positions,other,witness)
broken=copy.deepcopy(pack)
broken[0]['day'],broken[3]['day']=broken[3]['day'],broken[0]['day']
expect_failure(verify_shape,broken)
broken=copy.deepcopy(pack)
broken[-1]['groups'][0][1].append(broken[0]['groups'][0][1].pop())
expect_failure(verify_shape,broken)
orphan=copy.deepcopy(records)
# A duplicated string must never conceal an unreachable record.
orphan['unreachable']=dict(next(x for x in records.values() if 'id' in x),id='unreachable')
expect_failure(render,orphan,books,'uk')
print('Verified source IDs, scripts, section counts and service days by tone')
