import unittest
from tempfile import TemporaryDirectory
from zipfile import ZipFile
from pathlib import Path
import calendar_lives as lives
from personal_reading import recover, polish


class OfflineReading(unittest.TestCase):
    def test_complete_set_and_leap_day(self):
        keys, aliases, stories = lives.calendar()
        self.assertEqual(1691, len(keys))
        # Synthetic input, with the same schema and an authentic paragraph for validation.
        data = {aliases.get(k, k): ["Святий " + k, next(iter(stories.values()))[1]] for k in keys if aliases.get(k, k)}
        self.assertEqual(1667, len(data))
        files, report = lives.build(data)
        self.assertEqual(366, report['completeDates'])
        self.assertEqual(1691, report['entries'])
        self.assertIn(b'02-29', files['lives-uk/index.json'])
        with TemporaryDirectory() as tmp:
            apk = Path(tmp) / 'roundtrip.apk'
            with ZipFile(apk, 'w') as z:
                for name in lives.SHARED:
                    z.write(lives.ROOT / name, 'assets/' + name)
                for name, content in files.items():
                    z.writestr('assets/' + name, content)
            self.assertEqual(data, recover(apk))
        revisions = lives.load(Path(__file__).with_name('reading-revisions-uk.json'))
        for key, article in revisions.items():
            self.assertIn(key, data)
            lives.validate(article, key)
        data.pop(next(aliases.get(k, k) for k in keys if '02-29' in keys[k] and aliases.get(k, k)))
        self.assertRaises(ValueError, lives.build, data)

    def test_editorial_boundaries(self):
        body = ' '.join(['Тут починається наступне речення.'] * 140)
        rows = polish('x', ['Назва', body])
        self.assertGreater(len(rows), 2)
        self.assertEqual(' '.join(rows[1:]), body)
        self.assertNotEqual(polish('prorok-mykhey', ['Михей'])[0],
                            polish('prorok_mykhey', ['Михей'])[0])

    def test_bad_article(self):
        for value in ([], ['Святитель', '…'], ['Святитель', '<script>' * 20],
                      ['Святитель', 'Ще в розробці. ' * 5], ['Святитель', 'https://example.org/' * 5]):
            self.assertRaises(ValueError, lives.validate, value, 'example')

    def test_read_back_from_apk(self):
        files, report = lives.build(None)
        self.assertLess(report['completeDates'], 366)
        with TemporaryDirectory() as tmp:
            apk = Path(tmp) / 'example.apk'
            with ZipFile(apk, 'w') as z:
                for name in lives.SHARED:
                    z.write(lives.ROOT / name, 'assets/' + name)
                for name, content in files.items():
                    z.writestr('assets/' + name, content)
            lives.verify(apk, files)
            self.assertRaises(ValueError, recover, apk)
            files['lives-uk/0001.json'] += b' '
            self.assertRaises(ValueError, lives.verify, apk, files)


if __name__ == '__main__':
    unittest.main()
