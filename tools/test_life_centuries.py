import unittest
from life_centuries import style

class CenturyForms(unittest.TestCase):
    def test_context(self):
        for old,new in [
            ('Basil II (late X century)', 'Basil II (late tenth century)'),
            ('Romanus IV Diogenes (XI century)', 'Romanus IV Diogenes (eleventh century)'),
            ('in the late XII – early XIII century', 'in the late twelfth and early thirteenth centuries'),
            ('the IX-VIII centuries BC', 'the ninth and eighth centuries BC'),
            ('in the 17th and 18th centuries', 'in the seventeenth and eighteenth centuries'),
            ('the 2nd half of the XV century', 'the second half of the fifteenth century'),
            ('in the mid-X century', 'in the mid-tenth century'),
            ('in the V-VII centuries', 'in the fifth through seventh centuries'),
        ]:
            self.assertEqual(style(old),new)
            self.assertEqual(style(new),new)
    def test_other_numbers(self):
        for s in ('Pius IX, chapter IV, 1615, 7th day, 1 Kings 2:3', 'XXV century', '1615th century', 'VII Ecumenical Council', 'Isaiah 7:14', 'XXI.'):
            self.assertEqual(style(s),s)
if __name__=='__main__':unittest.main()
