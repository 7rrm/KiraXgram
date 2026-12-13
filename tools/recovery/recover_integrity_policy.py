#!/usr/bin/env python3
"""Recover ONLY noncredential detector literals from the verified official APK.
Requires androguard. Does not export original API/signing/SMS values or endpoints.
Field roles were audited against retained SamsungDatastore/KotlinFragmentsManager.
"""
import argparse
import hashlib
import json
import zipfile
from pathlib import Path
from loguru import logger
logger.remove()
from androguard.core.dex import DEX

EXPECTED = '5c17f529b17e157d7522e875ff671445a90dc73d156f536657d38a6f23c41721'
FIELDS = {
    '㝫': 'Name_Arr', '㐹': 'Name_Arr2', 'ર': 'Name_Arr3',
    'ᖡ': 'Name_ArrTwo', 'ᑔ': 'Name_ArrTwo1', 'љ': 'Name_ArrTwo2',
    'ᑬ': 'Name_ArrTwo3', 'လ': 'Name_ArrTwo4', 'ㄺ': 'Name_ArrTwo5',
    '₵': 'Name_ArrTwo6', 'ᵄ': 'XName_Arr', '㔀': 'XName_ArrTwo',
}
p = argparse.ArgumentParser(description=__doc__)
p.add_argument('apk', type=Path)
p.add_argument('output', type=Path)
a = p.parse_args()
assert hashlib.sha256(a.apk.read_bytes()).hexdigest() == EXPECTED, 'APK checksum mismatch'
with zipfile.ZipFile(a.apk) as apk:
    dex = DEX(apk.read('classes6.dex'))
cls = next(c for c in dex.get_classes() if c.get_name() == 'Llk0;')
method = next(m for m in cls.get_methods() if m.get_name() == '<clinit>')
registers = {}
pending = None
result = {}
for ins in method.get_instructions():
    op, operands = ins.get_name(), ins.get_operands()
    if op == 'const-string':
        registers[operands[0][1]] = operands[-1][-1]
    elif op.startswith('filled-new-array'):
        pending = [registers[o[1]] for o in operands if int(o[0]) == 0]
    elif op == 'move-result-object':
        registers[operands[0][1]] = pending
        pending = None
    elif op == 'sput-object':
        reference = operands[-1][-1]
        if '->' not in reference:
            continue
        field = reference.split('->', 1)[1].split(' ', 1)[0]
        if field not in FIELDS:
            continue  # Never emit other arrays: some contain private deployment identities.
        values = registers[operands[0][1]]
        assert isinstance(values, list) and all(isinstance(x, str) for x in values)
        # DEX strings use UTF-16; normalize the emoji surrogate pair to a real codepoint.
        value = ''.join(values).encode('utf-16-le', 'surrogatepass').decode('utf-16-le')
        assert value.strip()
        result[FIELDS[field]] = value
assert set(result) == set(FIELDS.values()), 'Incomplete detector recovery'
a.output.parent.mkdir(parents=True, exist_ok=True)
a.output.write_text(json.dumps(result, ensure_ascii=True, indent=2) + '\n')
print('Recovered 12 noncredential integrity detector operands; no API/signing/SMS secrets exported.')
