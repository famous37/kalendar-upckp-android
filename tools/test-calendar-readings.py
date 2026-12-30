"""Pure extraction tests. The signed bilingual Bible is only required for integration."""
from pathlib import Path
import runpy
import unittest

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
        rows[-1][1]='unverified'
        self.assertFalse(scope['chapter_context'](scope['chapters'](chapters),numbers,73,'Romans','en')[4])

if __name__=='__main__': unittest.main()
