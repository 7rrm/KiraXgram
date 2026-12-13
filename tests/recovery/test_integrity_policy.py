"""Public detector configuration regression tests, not an Android integration test."""
import json
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
POLICY = json.loads((ROOT / 'config/kirax-integrity-policy.json').read_text())

class IntegrityPolicyTest(unittest.TestCase):
    def test_complete_nonempty_schema(self):
        expected = {'Name_Arr', 'Name_Arr2', 'Name_Arr3', 'Name_ArrTwo', 'XName_Arr', 'XName_ArrTwo'}
        expected.update('Name_ArrTwo' + str(i) for i in range(1, 7))
        self.assertEqual(set(POLICY), expected)
        self.assertTrue(all(isinstance(v, str) and v.strip() for v in POLICY.values()))

    def test_filename_detectors_preserved(self):
        names = [POLICY[k] for k in ['Name_Arr', 'Name_Arr2', 'Name_Arr3', 'Name_ArrTwo']]
        for filename in ['configs.cfg', 'deletedMessages.db', 'deletedMessages.db-journal', 'AntiRecall.cfg']:
            with self.subTest(filename=filename):
                self.assertTrue(any(n in filename for n in names))
        for filename in ['cache4.db', 'settings.xml', 'photo.jpg']:
            with self.subTest(filename=filename):
                self.assertFalse(any(n in filename for n in names))

    def test_drawer_detectors_preserved(self):
        values = {POLICY['Name_ArrTwo' + str(i)] for i in range(1, 6)}
        self.assertEqual(values, {'Ghost', 'Mode', '\U0001f47b', 'Кастомизация', 'Customisation'})
        self.assertNotIn('Settings', values)

    def test_normalized_marker(self):
        token = POLICY['Name_ArrTwo6']
        self.assertEqual(token, 'trim')
        normalize = lambda s: ''.join(c for c in s.lower() if c.isascii() and c.isalnum())
        self.assertIn(token, normalize('T-r_i.m'))
        self.assertNotIn(token, normalize('KiraXgram'))

    def test_directory_targets(self):
        self.assertEqual({POLICY['XName_Arr'], POLICY['XName_ArrTwo']}, {'Re-Telegram', 'TeleVip'})

if __name__ == '__main__':
    unittest.main()
