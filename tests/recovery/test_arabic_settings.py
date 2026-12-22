"""Arabic resource coverage/format tests. Does not prove every runtime screen layout."""
from pathlib import Path
import re
import unittest
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2]
MAIN = ROOT / 'TMessagesProj/src/main'

class ArabicSettingsTests(unittest.TestCase):
    def test_all_settings_resource_references_have_arabic(self):
        base, arabic = {}, {}
        for name in ('res', 'res-cherrygram', 'res-tabs', 'res-payments', 'res-solar'):
            for folder, target in [('values', base), ('values-ar', arabic)]:
                for file in (MAIN / name / folder).glob('*.xml'):
                    for node in ET.parse(file).getroot():
                        if node.tag == 'string':
                            key = node.attrib['name']
                            if target is arabic:
                                self.assertNotIn(key, arabic, 'Duplicate Arabic resource: ' + key)
                            target[key] = node
        refs = set()
        for path in (MAIN / 'java/uz/unnarsx/cherrygram/preferences').rglob('*'):
            if path.suffix in ('.java', '.kt'):
                refs.update(re.findall(r'R\.string\.([A-Za-z0-9_]+)', path.read_text()))
        self.assertGreater(len(refs), 400)
        missing = [key for key in sorted(refs) if key in base and key not in arabic and base[key].get('translatable') != 'false']
        self.assertEqual(missing, [])
        placeholders = lambda node: sorted(re.findall(r'%(?:\d+\$)?[dsf]', ''.join(node.itertext())))
        for key in refs & arabic.keys() & base.keys():
            self.assertEqual(placeholders(base[key]), placeholders(arabic[key]), key)

    def test_shared_settings_use_packaged_filename(self):
        # TelegramBuildAppPlugin only includes values-*/cg_strings.xml here.
        import json
        shared = json.loads((ROOT / 'config/kirax-arabic-shared-settings.json').read_text())
        packaged = {node.attrib['name'] for node in ET.parse(MAIN / 'res-cherrygram/values-ar/cg_strings.xml').getroot() if node.tag == 'string'}
        self.assertFalse(shared.keys() - packaged)

    def test_no_original_team_numeric_ids_in_extension_java(self):
        old_ids = ('282287840', '706402791', '553511970', '5710829964', '6578415824')
        for path in (MAIN / 'java/uz/unnarsx/cherrygram').rglob('*'):
            if path.suffix in ('.java', '.kt'):
                for old_id in old_ids:
                    self.assertNotRegex(path.read_text(), r'(?<!\d)' + old_id + r'L?\b', str(path))

if __name__ == '__main__':
    unittest.main()
