"""Pure extraction tests. The signed bilingual Bible is only required for integration."""
from pathlib import Path
import runpy
import unittest
import json

scope=runpy.run_path(str(Path(__file__).with_name('build-calendar-readings.py')))
extract=scope['extract']

class ReadingsTest(unittest.TestCase):
    def setUp(self):
        self.data=scope['chapters']([
            {'n':1,'rows':[[1,'one'],[2,'two'],[3,'three']]},
            {'n':2,'rows':[[1,'first'],['2–3','two and three'],[4,'last']]},
            {'n':3,'rows':[[1,'first'],[3,'gap']]}])

    def test_disjoint_across_chapters(self):
        self.assertEqual(extract(self.data,'1:1,3-2:1;2:4'),
                         [['1:1','one'],['1:3','three'],['2:1','first'],['2:4','last']])
        self.assertEqual(extract(self.data,'2:2-3'),[['2:2-3','two and three']])

    def test_no_inferred_verse_or_partial_text(self):
        for numbers in ('1:3-4','2:2','2:3','3:1-3','1:1,3:1-3','2:4-1:1','4:1'):
            self.assertEqual(extract(self.data,numbers),[],numbers)

    def test_lectionary_source_anchors(self):
        cycle=json.loads((Path(__file__).resolve().parents[1]/'app/src/main/assets/lectionary_cycle.json').read_text())
        # UOC-KP printed editions plus the live Ukrainian index.
        self.assertEqual(cycle['ordinary'][8][0],['1Cor 11:31-12:6','Mt 18:1-11'])
        self.assertEqual(cycle['triodion']['-52'],['Jude 1:11-25','Lk 23:1-34,44-56'])
        self.assertEqual(cycle['additionalOffices']['-22'],[['Memorial','1Cor 15:47-57'],['Memorial','Jn 5:24-30']])
        for day in ('-57','-36','-29','48'):
            self.assertIn(['Memorial','1Thess 4:13-17'],cycle['additionalOffices'][day])
        self.assertEqual(cycle['pascha'][0],['Acts 1:1-8','Jn 1:1-17'])
        self.assertEqual(cycle['pascha'][39],['Acts 1:1-12','Lk 24:36-53'])
        self.assertEqual(cycle['pascha'][49],['Acts 2:1-11','Jn 7:37-52,8:12'])
        self.assertEqual(cycle['additionalOffices']['49'],[['Matins','Jn 20:19-23']])

    def test_chapter_context_without_substitution(self):
        context=scope['chapter_context']
        self.assertEqual(context(self.data,'1:1,3:1-3',1,'Exodus','en'),[1,'Exodus',[1,3],['3:2'],False])
        self.assertEqual(context(self.data,'2:2',1,'Exodus','en')[3],[])  # merged, not missing
        self.assertEqual(context(self.data,'1:2,3-2:1,4',1,'Exodus','en')[2],[1,2])
        self.assertEqual(context(self.data,'3:1-6',1,'Exodus','en')[3],['3:2','3:4–6'])
        with self.assertRaises(ValueError):context(self.data,'4:1',1,'Exodus','en')

    def test_doxology_requires_actual_text(self):
        rows=[[i,'row']for i in range(19,24)]+[[24,'Now to him that is'],[25,'but now is manifested'],[26,'to the only wise God']]
        chapters=[{'n':14,'rows':rows},{'n':16,'rows':[[24,'row']]}]
        data=scope['chapters'](chapters)
        numbers='14:19-23,16:25-27'
        self.assertEqual(extract(data,numbers),[])
        self.assertEqual(scope['chapter_context'](data,numbers,73,'Romans','en'),
                         [73,'Romans',[14,16],['16:25–27'],True])
        parallel=scope['parallel_passage']
        entry=scope['chapter_context'](data,numbers,73,'Romans','en')
        self.assertEqual(parallel(data,numbers,entry,'en')[0],'14:19–26')
        self.assertIsNone(parallel(data,'14:20-23,16:25-27',entry,'en'))
        rows[-1][1]="unverified"
        self.assertFalse(scope['chapter_context'](scope['chapters'](chapters),numbers,73,'Romans','en')[4])

    def test_joel_chapter_boundary(self):
        data=scope['chapters']([{'n':n,'rows':[[v,'valley' if v==12 else 'blood' if v==21 else 'row'] for v in range(1,z+1)]}
                for n,z in enumerate([20,27,5,21],1)])
        parallel=scope['parallel_passage']
        entry=scope['chapter_context'](data,'3:12-21',46,'Joel','en')
        self.assertIsNone(parallel(data,'3:12-21',entry,'uk'))
        self.assertEqual(parallel(data,'3:12-21',entry,'en')[1][0][0],'4:12')
        data[4].pop()
        self.assertIsNone(parallel(data,'3:12-21',entry,'en'))

if __name__=='__main__': unittest.main()
