"""Check pack structure, source resolution and rejection of broken references."""
import copy, json, runpy, sys
from pathlib import Path
module = runpy.run_path(str(Path(__file__).with_name('build-octoechos.py')))
records,books = module['load']()
render=module['render']
for lang in ('uk','en'):
    pack=render(records,books,lang)
    if len(sys.argv)>1:
        assert json.loads((Path(sys.argv[1])/f'octoechos-{lang}.json').read_text())==pack
    assert [sum(b['tone']==t for b in pack) for t in range(1,9)]==[8]+[3]*7
    assert sum(len(b['groups']) for b in pack)==231
    flagged = [s for b in pack for _,v in b['groups'] for s in v if s[2]]
    assert len(flagged)==2 and flagged[0]==flagged[1]
    assert flagged[0][1]==records['octoechos.cross-resurrection.8.4.irmos'][lang]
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
