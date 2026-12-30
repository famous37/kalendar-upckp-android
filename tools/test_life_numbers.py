import unittest,runpy
from pathlib import Path
tokens=runpy.run_path(str(Path(__file__).with_name('check-life-numbers.py')))['tokens']
class CenturyReview(unittest.TestCase):
    def test_pairs(self):
        for a,b in [
            ('XV–XVII століть','fifteenth to seventeenth centuries'),
            ('У VI столітті','sixth-century Palestine'),
            ('I Вселенського Собору','First Ecumenical Council'),
            ('П’ятого Вселенського Собору','Fifth Ecumenical Council'),
            ('Третій Вселенський Собор','Third Ecumenical Council'),
            ('XV–XVII століть','the fifteenth to the seventeenth century'),
            ('II Вселенського Собору','Second Ecumenical Council'),
            ('IV століття','fourth century'),
            ('IX–VIII століття','ninth and eighth centuries'),
            ('XVI, XVII та XVIII століть','sixteenth, seventeenth and eighteenth centuries'),
            ('наприкінці VIII — на початку IX століття','in the late eighth and early ninth centuries'),
            ('у XVII–XIX століттях','in the seventeenth through nineteenth centuries'),
            ('XXI ст.','twenty-first century'),
            ('Василій II (Х ст.)','Basil II (tenth century)'),
        ]:self.assertEqual(tokens(a),tokens(b))
    def test_calendar_ordinals(self):
        for a,b in [
            ('Двадцять сьомого серпня','27 August'),
            ("П'ятого березня","5 March"),
            ('Тридцять першого грудня 897 року','31 December 897'),
            ('Третього липня','3 July'),
            ('у третьому столітті','in the third century'),
            ('кінця дванадцятого або початку тринадцятого століття','late twelfth or early thirteenth century'),
            ('двадцять перше століття','twenty-first century'),
        ]: self.assertEqual(tokens(a),tokens(b))
        self.assertNotEqual(tokens('двадцять другого січня'),tokens('2 January'))
        self.assertFalse(tokens('на початку другого дня'))
    def test_unrelated(self):
        self.assertNotEqual(tokens('IX ст.'),tokens('eleventh century'))
        self.assertFalse(tokens('the first and second disciples'))
        self.assertEqual(tokens('4,299'),tokens('4 299'))
if __name__=='__main__':unittest.main()
