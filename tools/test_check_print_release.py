"""Synthetic checks, not actual Android PDF export evidence."""
import unittest
from pathlib import Path
from check_print_release import MONTHS, ROOT, credit_catalog, check_credits, check_text, check_poster_hierarchy
import fitz
from check_print_art_identity import EXPECTED
import json

class ReleaseTextTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        ids=json.loads((ROOT/'tools/print_art_approved_35.json').read_text())
        cls.entries=credit_catalog((ROOT/'app/src/main/assets/print-art-attribution.md').read_text(),ids)
    def credits(self, subjects):
        return 'Джерела іконографії https://commons.wikimedia.org/wiki/ Обробка: '+ '\n'.join(' '.join((url.split('/wiki/',1)[1],author,license,license_url)) for subject in subjects for url,author,license,license_url in self.entries[subject])
    def flip(self):
        return ['2027']+[m+' 2027' for m in MONTHS]+['Уклав і розробив Василь Шлемко\nEmail: drvasylshlemko@gmail.com\nWebsite: drshlemko.com']
    def test_poster_hierarchy(self):
        # Synthetic page adapter: checks only layout constraints, not Android rendering.
        class Page:
            rect=fitz.Rect(0,0,1000,700)
            def __init__(self, duplicate=False, early=False):
                self.duplicate, self.early=duplicate, early
            def search_for(self, text):
                if text.startswith('ПРАВОСЛАВНИЙ'):
                    return [fitz.Rect(250,20,750,45)]
                labels=[fitz.Rect(440,30 if self.early else 405,555,48 if self.early else 422)]
                return labels+labels if self.duplicate else labels
            def get_text(self, **kwargs):return 'ПРАВОСЛАВНИЙ КАЛЕНДАР · 2027'
            def get_image_info(self):return [{'bbox':(410,100,590,390)}]
        self.assertEqual(check_poster_hierarchy(Page()),[])
        self.assertTrue(check_poster_hierarchy(Page(duplicate=True)))
        self.assertTrue(check_poster_hierarchy(Page(early=True)))
    def test_catalog(self):
        self.assertEqual(len(self.entries),35)
        self.assertEqual(sum(map(len,self.entries.values())),36)
    def test_flip(self):
        self.assertEqual(check_text(self.flip(),'flip-A5.pdf',self.entries),[])
    def test_swapped_months(self):
        p=self.flip();p[1],p[2]=p[2],p[1]
        self.assertEqual(len(check_text(p,'flip-A5.pdf',self.entries)),2)
    def test_no_printed_credits_for_public_domain(self):
        p=self.flip();p[-1]=self.credits({'pascha'})
        self.assertTrue(check_text(p,'flip-A5.pdf',self.entries))
    def test_missing_required_credits(self):
        self.assertTrue(check_credits('',{'palm'},self.entries))
    def test_license_missing(self):
        t=self.credits({'palm'}).replace('https://creativecommons.org/licenses/by-sa/4.0','')
        self.assertTrue(check_credits(t,{'palm'},self.entries))
    def test_no_art(self):
        p=['2027 '+ ' '.join(MONTHS)]
        self.assertEqual(check_text(p,'liturgical-A5.pdf',self.entries),[])
    def test_unexpected_credit(self):
        self.assertTrue(check_credits(self.credits({'palm'}),set(),self.entries))
    def test_invalid_text(self):
        self.assertTrue(check_text(['fixture \ufffd'],'liturgical-A5.pdf',self.entries))
    def test_wrapped_credits(self):
        self.assertEqual(check_credits(self.credits({'palm'}).replace('commons','com\nmons'),{'palm'},self.entries),[])

if __name__=='__main__':unittest.main()
