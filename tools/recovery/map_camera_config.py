"""Map Kotlin delegated camera settings from retained property strings, not guesses.
Usage: python map_camera_config.py C0791.java output.json
"""
import re,json,sys
from pathlib import Path
source=Path(sys.argv[1]).read_text()
properties=re.findall(r'new v77\([^,]+, "([^"]+)", "([^"]+)"',source)
if not properties:raise SystemExit('No retained property metadata')
rows={}
pattern=r'public final (\w+) (m\d+)\(([^)]*)\)\s*\{\s*([^}]+)\}'
for typ,name,args,body in re.findall(pattern,source):
 match=re.search(r'f4482\[(\d+)\]',body)
 if match:
  index=int(match.group(1));prop,getter=properties[index]
  target=('set'+prop[0].upper()+prop[1:]) if typ=='void' else getter.split('(')[0]
  rows[name]={'property_index':index,'property':prop,'target':target,'type':typ,'arguments':args}
if len(rows)!=2*len(properties):
 raise SystemExit(f'Expected getter/setter pair for {len(properties)} properties, got {len(rows)}')
Path(sys.argv[2]).write_text(json.dumps(rows,ensure_ascii=False,indent=2)+'\n')
print(f'Mapped {len(rows)} accessor methods from {len(properties)} retained properties')
