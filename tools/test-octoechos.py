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
    assert [sum(b['tone']==t for b in pack) for t in range(1,9)]==[12]+[3]*7
    assert sum(len(b['groups']) for b in pack)==259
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
