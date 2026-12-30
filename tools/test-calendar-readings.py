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

if __name__=='__main__': unittest.main()
