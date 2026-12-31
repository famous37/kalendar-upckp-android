from pathlib import Path
import copy, hashlib, json, runpy, tempfile
v=runpy.run_path(str(Path(__file__).with_name('validate-prayerbook-translit.py')))['validate']
with tempfile.TemporaryDirectory(prefix='prayerbook-translit-validator-') as d:
 p=Path(d)/'source.json';t=Path(d)/'translit.json'
 source={'version':1,'prayers':[{'id':'test','languages':{'cu':{'title':'Мл҃тва','blocks':[{'type':'text','text':'Гдⷭ҇и поми́луй (3).'}],'source':{'shareable':True}}}}]}
 p.write_text(json.dumps(source,ensure_ascii=False))
 data={'version':1,'sourceSha256':hashlib.sha256(p.read_bytes()).hexdigest(),'method':{'uk':'Передача читання','en':'Reading aid; not a translation.'},'rights':{'uk':'Успадковано','en':'Inherited.'},'prayers':[{'id':'test','title':'Молитва','blocks':[{'type':'text','text':'Господи поми́луй (3).'}]}]}
 def write(o): t.write_text(json.dumps(o,ensure_ascii=False))
 write(data);assert v(p,t)['blockCount']==1
 def mutate(fn):
  o=copy.deepcopy(data);fn(o);write(o)
  try:v(p,t)
  except ValueError:return
  raise AssertionError('invalid corpus accepted')
 mutate(lambda o:o.update(sourceSha256='0'*64))
 mutate(lambda o:o['prayers'].clear())
 mutate(lambda o:o['prayers'].append(o['prayers'][0]))
 mutate(lambda o:o['prayers'][0]['blocks'].clear())
 mutate(lambda o:o['prayers'][0]['blocks'][0].update(type='rubric'))
 mutate(lambda o:o['prayers'][0]['blocks'][0].update(text='Гдⷭ҇и помилуй (3).'))
 mutate(lambda o:o['prayers'][0]['blocks'][0].update(text='Господи помилуй (4).'))
 mutate(lambda o:o['prayers'][0]['blocks'][0].update(text='Господи помилуй (3). Latin'))
 mutate(lambda o:o['prayers'][0]['blocks'][0].update(text='Господи помилуй (3). ́'))
 mutate(lambda o:o['prayers'][0]['blocks'][0].update(text='Господи поми́луй (3)!'))
 mutate(lambda o:o['prayers'][0]['blocks'][0].update(text='Господи помилуй (3).'))
 mutate(lambda o:o['prayers'][0]['blocks'][0].update(text='Господи (3).'))
 mutate(lambda o:o['method'].update(en='An English translation'))
 write(data);r=v(p,t);m=Path(d)/'manifest.json';m.write_text(json.dumps(r,ensure_ascii=False));v(p,t,m)
 o=copy.deepcopy(data);o['prayers'][0]['blocks'][0]['text']='Господи помо́жи (3).';write(o)
 try:v(p,t,m)
 except ValueError:pass
 else:raise AssertionError('modified reviewed corpus accepted')
 print('PASS positive source/manifest; 13 structural mutations rejected; frozen text mutation rejected')
