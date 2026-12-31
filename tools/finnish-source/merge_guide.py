"""Reconcile official dated website citations with visually checked annual guide citations.
Only short reference identifiers and office headings are emitted; optional / conflicting
source references remain in the audit, not silently appended as normative readings."""
import re,json,pathlib,collections
R=pathlib.Path(__file__).parent
GUIDE='https://ort.fi/wp-content/uploads/2026/08/Liturgiset_ohjeet_2027.pdf'
def whole(ref):return re.sub(r'(?<=\d)[ab](?=,|$|-)', '',ref)
def supplement(by_date,overrides):
 rows=json.loads((R/'guide-rest-2027.json').read_text())+json.loads((R/'guide-composites-2027.json').read_text())
 for g in rows:
  date=g['date']
  # Assign Sebaste martyrs' Vespers on Monday evening to the next liturgical
  # date, as with other feast Vespers in the calendar (March 9).
  if date=='2027-03-08' and g['kind']=='explicit_vespers' and 'subsequent' in g['note']:
   g=dict(g,printedDate=date,date='2027-03-09',note=g['note']+' Associated with March9 Forty Martyrs feast; printed evening schedule on March8.')
   date=g['date']
  if date not in by_date:raise ValueError(date)
  r=by_date[date];r.setdefault('guideSourceRows',[]).append(g)
  k=g['kind'];office=g['office'];refs=g['refs']
  if date in overrides:
   # Primary exact step-by-step overrides already compiled. Keep supplementary
   # guide evidence, but don't blindly repeat those rites.
   continue
  accept=k in ('explicit_vespers','explicit_holy_week','explicit_royal_hours','explicit_vespers_liturgy','explicit_transfer')
  if k=='source_problem' and date in ('2027-05-21','2027-07-18'):
   accept=True
  if k=='source_problem' and date=='2027-01-28':
   # The printed unusual Gal3:22–6:2 is independently adjudicated
   # by Ephrem's Menaion and official GOA. Keep principal Matthew.
   accept=True;refs=['Gal 5:22-6:2',refs[1]]
   r['issues'].append('Printed Gal 3:22–6:2 corrected to Gal 5:22–6:2: Ephrem Menaion apostolic reading 203 (https://myrrh-bearers.org/english/january/M01-28-Ephraim.html), also official GOA (https://greekorthodox.org.au/event/ephraim-the-syrian-3/). Both Finnish sources print 3; correction recorded, not silently changed.')
  if k=='dedicated_saint_reference' and date in ('2027-01-04','2027-01-16','2027-01-31','2027-02-01'):
   accept=True
  if not accept:
   # Guide has explicit saint references for separate days/services, alternatives and
   # non-celebrated feasts: never promote all such citations to the main rite.
   continue
  if not refs:continue
  r.setdefault('websiteRefs',list(r['refs']))
  norm=[whole(x) for x in refs]
  # Correct known same-group divergent reference identifiers, retaining exact website
  # evidence and guide reference in provenance (not a silent normalization).
  remove=set()
  if date=='2027-02-02':remove.add('Ex 12:50-13:3,10-12,14-16,22:29')
  if date=='2027-02-24':remove.update(['Mal 3:1-2,5-7,12,17,4:4-6','Wis 4:7,16-17,19,20,5:1-7'])
  if date=='2027-03-21':remove.add('Prov 3:14-19')
  if remove:r['issues'].append('Guide supersedes these website citations: '+', '.join(sorted(remove)))
  r['refs']=[z for z in r['refs'] if z[1] not in remove and not (z[1] in norm and z[0] in (office,'Other'))]
  # Preserve guide order within each office. Add ordinary Triodion parimias before
  # dedicated ones; the combined section is sorted by source-ordered appointments.
  index=max([i+1 for i,z in enumerate(r['refs']) if z[0]==office],default=len(r['refs']))
  r['refs'][index:index]=[[office,x] for x in norm]
  r['evidence'].extend([[office,x,'official printed guide'] for x in (g['refs'] if date=='2027-01-28' and k=='source_problem' else refs)])
  r.setdefault('guideSupplemented',[]).append({'url':GUIDE,'printedPages':g['printedPages'],'kind':k,'refs':refs,'note':g['note']})
 # Arrange office blocks coherently: printed guide Vespers associated with feast,
 # then Matins and Hours and Liturgy; keep Holy Week explicit sequence.
 for d,r in by_date.items():
  if not r.get('guideSupplemented'):continue
  if d in ('2027-03-22','2027-03-23','2027-03-24'):
   order=['Matins','First Hour','Third Hour','Sixth Hour','Ninth Hour','Vespers','Liturgy','Other']
  else:order=['Vespers','Matins','First Hour','Third Hour','Sixth Hour','Ninth Hour','Liturgy','Other']
  r['refs'].sort(key=lambda x:order.index(x[0]))
  uniq=[]
  for z in r['refs']:
   if z not in uniq:uniq.append(z)
  r['refs']=uniq
 # Audit every guide discrepancy (unresolved true source defect remains visible).
 for d,r in by_date.items():
  for g in r.get('guideSourceRows',[]):
   if g['kind'] in ('invalid_source_reference','printed_date_conflict','printed_date_typo','source_problem'):
    r['issues'].append('Annual guide: '+g['note'])
