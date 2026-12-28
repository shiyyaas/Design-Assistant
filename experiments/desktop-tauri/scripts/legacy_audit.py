"""Read-only research checker for a disposable WinUI data fixture.
Not a production migrator. No credentials or personal data should be supplied.
"""
import json, re, hashlib
from pathlib import Path
SAFE_ID=re.compile(r'^[a-zA-Z0-9_-]{1,128}$')
RESERVED=re.compile(r'^(CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9])$',re.I)
def valid_id(value):
    return isinstance(value,str) and SAFE_ID.fullmatch(value) is not None and not RESERVED.fullmatch(value)
def audit(root):
    root=Path(root)
    if root.is_symlink(): raise ValueError('linked root')
    report={'datasets':[], 'issues':[]}
    def issue(label): report['issues'].append(label)
    for directory in sorted(root.iterdir()):
        if directory.name in ('mode','theme'): continue
        if directory.is_symlink(): issue('linked dataset');continue
        if not directory.is_dir() or not (directory.name=='local' or re.fullmatch('[0-9A-Fa-f]{64}',directory.name)): continue
        d={'kind':'local' if directory.name=='local' else 'hosted','garments':0,'looks':0,'runway':0,'missing_pieces':0}
        files={}; collisions=set()
        for file in sorted(directory.iterdir()):
            if file.is_symlink(): issue('linked file');continue
            if not file.is_file(): continue
            key=file.name.casefold()
            if key in files: collisions.add(key);issue('case-insensitive name collision')
            files[key]=file
        ids=set()
        for key,file in files.items():
            if key in collisions: continue
            if file.suffix=='.garment':
                try:
                    obj=json.loads(file.read_text(encoding='utf-8'));item=obj['Id']
                    if not valid_id(item) or item!=file.stem: raise ValueError('invalid id')
                    if (item+'.photo').casefold() not in files: issue('missing original photo')
                    ids.add(item);d['garments']+=1
                except (ValueError,KeyError,OSError,TypeError): issue('invalid garment record')
        for key,file in files.items():
            if key in collisions: continue
            if file.suffix=='.look':
                try:
                    obj=json.loads(file.read_text(encoding='utf-8'))
                    if not valid_id(obj['Id']) or obj['Id']!=file.stem: raise ValueError('invalid id')
                    for piece in obj['Items']:
                        ref=piece['garment_id']
                        if not valid_id(ref): raise ValueError('invalid reference')
                        if d['kind']=='local' and ref not in ids: d['missing_pieces']+=1
                    d['looks']+=1
                except (ValueError,KeyError,OSError,TypeError): issue('invalid look record')
            elif file.suffix=='.run':
                if not valid_id(file.stem): issue('invalid clip id')
                else:
                    d['runway']+=1
                    if d['kind']=='local' and (file.stem+'.mp4').casefold() not in files: issue('missing local clip')
        report['datasets'].append(d)
    return report
if __name__=='__main__':
    import argparse
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('fixture',type=Path);args=p.parse_args()
    print(json.dumps(audit(args.fixture),indent=2))
