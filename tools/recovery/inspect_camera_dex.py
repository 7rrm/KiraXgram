"""Print selected APK instructions only; never dump developer configuration/keys."""
from pathlib import Path
import sys
from loguru import logger
logger.remove()
from androguard.core.dex import DEX
allowed={'Lᶂ;':{'₵'}, 'Lଔ;':{'㟤','㒟','<init>'}, 'Lଔ$ጚ;':None,'Lߐ;':{'㠗'}}
for path in Path(sys.argv[1]).glob('*.dex'):
 dex=DEX(path.read_bytes())
 for c in dex.get_classes():
  if c.get_name() not in allowed:continue
  print('CLASS',c.get_name(),'DEX',path.name,'SUPER',c.get_superclassname())
  if c.get_name()=='Lଔ;':
   for f in c.get_fields():print('FIELD',f.get_name(),f.get_descriptor())
  for m in c.get_methods():
   names=allowed[c.get_name()]
   if names is not None and m.get_name() not in names:continue
   print('METHOD',m.get_name(),m.get_descriptor())
   off=0
   for i in m.get_instructions():
    print(f'{off:04x}',i.get_name(),i.get_output());off+=i.get_length()
