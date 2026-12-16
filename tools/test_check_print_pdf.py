import io
import tempfile
import unittest
from pathlib import Path

import fitz
from PIL import Image
from check_print_pdf import inspect, SIZES


class PreflightTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.path = Path(self.temp.name) / 'fixture.pdf'
        buf = io.BytesIO()
        Image.new('RGB', (600, 600), '#bcbcbc').save(buf, 'PNG')
        self.image = buf.getvalue()

    def tearDown(self):
        self.temp.cleanup()

    def make_pdf(self, mode, paper, month=0, missing=False, low_dpi=False,
                 wrong_size=False, wrong_count=False, tiny=False):
        width, height = SIZES[paper] if mode == 'full' else SIZES[paper][::-1]
        if wrong_size:
            width += 30
        count = 3 if mode == 'full' else (14 if month == 0 else 2) if mode == 'flip' else 1
        if wrong_count:
            count += 1
        with fitz.open() as doc:
            for n in range(count):
                p = doc.new_page(width=width, height=height)
                p.insert_text((20, 25), 'Preflight fixture', fontsize=6 if tiny else 12)
                if mode != 'full' and (mode != 'flip' or n != count-1) and not missing:
                    side = 300 if low_dpi else 140
                    p.insert_image(fitz.Rect(20, 40, 20+side, 40+side), stream=self.image)
            doc.save(self.path)
        return inspect(self.path, mode, paper, month)

    def test_supported_annual_modes(self):
        for mode, paper in [('full','A5'),('flip','A5'),('wall','A3'),('classic','A2'),('classic','A1')]:
            with self.subTest(mode=mode,paper=paper):
                self.assertTrue(self.make_pdf(mode,paper)['passed'])
                self.path.unlink()

    def test_monthly_flip(self):
        self.assertTrue(self.make_pdf('flip','A5',2)['passed'])

    def test_missing_icon(self):
        self.assertFalse(self.make_pdf('wall','A3',missing=True)['passed'])

    def test_low_resolution(self):
        self.assertFalse(self.make_pdf('wall','A3',low_dpi=True)['passed'])

    def test_wrong_paper(self):
        self.assertFalse(self.make_pdf('wall','A3',wrong_size=True)['passed'])

    def test_wrong_page_count(self):
        self.assertFalse(self.make_pdf('flip','A5',wrong_count=True)['passed'])

    def test_small_font_warning(self):
        self.assertTrue(self.make_pdf('classic','A2',tiny=True)['warnings'])

if __name__ == '__main__':
    unittest.main()
