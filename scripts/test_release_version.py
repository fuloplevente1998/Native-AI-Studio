"""Version-name scheme: only the Play-bound base version has notes; `-test<PR>`/`-rc<N>` builds reuse them."""
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import publish_github_release as release


class SplitVersionTest(unittest.TestCase):
    def test_plain_and_suffixed(self):
        self.assertEqual(release.split_version("1.7.5"), ("1.7.5", ""))
        self.assertEqual(release.split_version("1.7.5-test546"), ("1.7.5", "-test546"))
        self.assertEqual(release.split_version("1.8-rc1"), ("1.8", "-rc1"))

    def test_invalid_rejected(self):
        for bad in ("1.7.5-beta", "1.7.5-test", "v1.7.5", "1.7.5-test1-x", ""):
            with self.assertRaises(ValueError):
                release.split_version(bad)

    def test_notes_use_base_version(self):
        self.assertEqual(release.release_notes("1.7.4-test546"), release.release_notes("1.7.4"))


if __name__ == "__main__":
    unittest.main()
