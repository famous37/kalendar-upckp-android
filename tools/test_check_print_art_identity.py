"""Unit tests of the identity checker using synthetic images, not calendar exports."""
import io
import tempfile
import unittest
from pathlib import Path

import fitz
from PIL import Image, ImageDraw
from check_print_art_identity import classify, fingerprint, inspect_pdf


def sample(shape):
    im=Image.new('RGB',(600,900),'white')
    d=ImageDraw.Draw(im)
    if shape=='a': d.ellipse((60,100,450,600),fill='black')
    else: d.rectangle((350,400,560,800),fill='black')
    return im


def encoded(im,fmt='PNG',**kwargs):
    b=io.BytesIO();im.save(b,fmt,**kwargs);return b.getvalue()


class ArtIdentityTest(unittest.TestCase):
    def setUp(self):
        self.a,self.b=sample('a'),sample('b')
        self.cat={'a':fingerprint(self.a),'b':fingerprint(self.b)}
        self.tmp=tempfile.TemporaryDirectory()
        self.path=Path(self.tmp.name)/'test.pdf'
    def tearDown(self):self.tmp.cleanup()
    def pdf(self, images):
        with fitz.open() as doc:
            for im in images:
                p=doc.new_page(width=420,height=595)
                if im is not None:p.insert_image(fitz.Rect(20,20,140,200),stream=encoded(im))
            doc.save(self.path)
    def test_exact(self):self.assertEqual(classify(fingerprint(self.a),self.cat)[0],'a')
    def test_jpeg_resize(self):
        raw=encoded(self.a.resize((150,225)),'JPEG',quality=35)
        with Image.open(io.BytesIO(raw)) as im:self.assertEqual(classify(fingerprint(im),self.cat)[0],'a')
    def test_unknown(self):
        self.assertIsNone(classify(fingerprint(Image.new('RGB',(600,900),'black')),self.cat)[0])
    def test_ambiguous(self):
        self.assertIsNone(classify(fingerprint(self.a),{'a':fingerprint(self.a),'copy':fingerprint(self.a)})[0])
    def test_correct_pages(self):
        self.pdf([self.a,self.b,None]);self.assertTrue(inspect_pdf(self.path,[('a',),('b',),()],self.cat)['passed'])
    def test_swapped_art(self):
        self.pdf([self.b,self.a]);self.assertFalse(inspect_pdf(self.path,[('a',),('b',)],self.cat)['passed'])
    def test_missing_art(self):
        self.pdf([None]);self.assertFalse(inspect_pdf(self.path,[('a',)],self.cat)['passed'])
    def test_unexpected_art(self):
        self.pdf([None,self.a,None]);self.assertFalse(inspect_pdf(self.path,None,self.cat)['passed'])
    def test_no_art(self):
        self.pdf([None,None,None]);self.assertTrue(inspect_pdf(self.path,None,self.cat)['passed'])

if __name__=='__main__':unittest.main()
