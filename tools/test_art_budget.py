import io
import random
import unittest
from PIL import Image
from art_budget import encode_webp, profile, require_budget, require_quality_dimensions, MAX_IMAGES, TOTAL_BYTES


class ArtBudgetTests(unittest.TestCase):
    def test_regular_and_feast(self):
        original = Image.effect_noise((1600, 1200), 45).convert("RGB")
        for item in ({"id": "regular"}, {"id": "feast", "paschaOffsets": [0]}):
            image, data, quality = encode_webp(original, item)
            maximum, minimum, cap = profile(item)
            self.assertLessEqual(max(image.size), maximum)
            self.assertGreaterEqual(max(image.size), minimum)
            self.assertLessEqual(len(data), cap)
            self.assertGreaterEqual(quality, 68)
            with Image.open(io.BytesIO(data)) as decoded:
                self.assertEqual(decoded.size, image.size)
                self.assertEqual(decoded.format, "WEBP")
                decoded.verify()
        self.assertEqual(original.size, (1600, 1200))

    def test_no_upscale(self):
        image, _, _ = encode_webp(Image.new("RGB", (90, 120), "gold"), {"id": "small"})
        self.assertEqual(image.size, (90, 120))

    def test_budget_boundaries(self):
        require_budget(MAX_IMAGES, TOTAL_BYTES)
        with self.assertRaises(ValueError):
            require_budget(MAX_IMAGES + 1, TOTAL_BYTES)
        with self.assertRaises(ValueError):
            require_budget(MAX_IMAGES, TOTAL_BYTES + 1)

    def test_minimum_dimensions(self):
        require_quality_dimensions((240, 400), 'portrait')
        require_quality_dimensions((400, 240), 'landscape')
        for size in ((239, 400), (240, 399), (90, 120)):
            with self.assertRaises(ValueError):
                require_quality_dimensions(size, 'small')

    def test_fallback_within_hard_dimensions(self):
        rng = random.Random(17)
        pixels = bytes(max(0, min(255, int(rng.gauss(128, 26)))) for _ in range(480 * 480))
        original = Image.frombytes("L", (480, 480), pixels).convert("RGB")
        image, data, quality = encode_webp(original, {"id": "fallback"})
        self.assertLess(max(image.size), 480)
        require_quality_dimensions(image.size, "fallback")
        self.assertLessEqual(len(data), 48 * 1024)
        self.assertGreaterEqual(quality, 68)
        self.assertEqual(original.size, (480, 480))

    def test_quality_floor_failure(self):
        rng = random.Random(42)
        original = Image.frombytes("RGB", (480, 480), rng.randbytes(480 * 480 * 3))
        with self.assertRaises(ValueError):
            encode_webp(original, {"id": "noisy"})


if __name__ == "__main__":
    unittest.main()
