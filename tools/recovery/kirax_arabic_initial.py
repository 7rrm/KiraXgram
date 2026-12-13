"""Generate complete extension Arabic resources; keep source formatting arguments intact.
Run at repo root. Named JSON keys make reordering the English resources safe.
"""
from pathlib import Path
import copy
import json
import re
import xml.etree.ElementTree as ET

base = Path('TMessagesProj/src/main/res-cherrygram')
source = ET.parse(base / 'values/cg_strings.xml').getroot()
translations = json.loads(Path('config/kirax-arabic-translations.json').read_text())
strings = {x.attrib['name']: x for x in source if x.tag == 'string'}
assert strings.keys() == translations.keys(), (strings.keys() - translations.keys(), translations.keys() - strings.keys())
output = ET.Element('resources')
count = 0
for key, original in strings.items():
    text = translations[key]
    assert text.strip(), key
    placeholders = lambda value: sorted(re.findall(r'%(?:\d+\$)?[dsf]', value))
    assert placeholders(''.join(original.itertext())) == placeholders(text), key
    if original.get('translatable') == 'false':
        continue  # Android must inherit non-translatable names/time patterns.
    attrs = dict(original.attrib)
    node = ET.SubElement(output, 'string', attrs)
    node.text = text
    # Preserve clickable documentation links rather than replacing them with plain URLs.
    if key in ('CP_GeminiAI_API_Key_Desc', 'CP_GeminiAI_Model_Desc'):
        original_text = ''.join(original.itertext())
        match = re.search(r'<a href="([^"]+)">([^<]+)</a>', original_text)
        assert match is not None, key
        tail = ' للحصول على مفتاح API.' if key == 'CP_GeminiAI_API_Key_Desc' else ' للاطّلاع على النماذج المتاحة.'
        node.text = 'زر <a href="' + match[1] + '">' + match[2] + '</a>' + tail
    count += 1
shared = json.loads(Path('config/kirax-arabic-shared-settings.json').read_text())
for key, text in shared.items():
    assert key not in strings, key
    ET.SubElement(output, 'string', {'name': key}).text = text.replace('\\\\n', '\\n')
path = base / 'values-ar/cg_strings.xml'
path.parent.mkdir(exist_ok=True)
ET.indent(output, space='    ')
ET.ElementTree(output).write(path, encoding='utf-8', xml_declaration=True)
# Telegram's build plugin packages only cg_strings.xml from this resource tree.
# Shared settings must live in this same file to enter localization_ar.bin.
legacy = base / 'values-ar/kirax_shared_settings.xml'
if legacy.exists():
    legacy.unlink()
print(f'Arabic: {count} extension strings + {len(shared)} shared settings in packaged cg_strings.xml')
