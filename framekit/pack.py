from pathlib import Path
import hashlib,json,sys
data=Path(sys.argv[1]).read_bytes()
assert hashlib.sha256(data).hexdigest()=='d8a8b77b6454c41be7dde76b0e2d20bf8c17ea2922be41404243e496ee2192a4'
out=[]
for a in json.loads(data)['items']:
 r=a['recipe'];v=r.get('recipe',r);f=r.get('family','sk'+a['type'])
 item=dict(key=a['id'],type=a['type'],name=a['name'],group=v.get('group',f),family=f,index=r['index'])
 if a['type'] in ('Transisi','Animasi'):
  item.update(phase=v.get('phase'),preview=v.get('id'))
 else:item['recipe']=v
 out.append(item)
Path('framekit/list.json').write_text(json.dumps(out,ensure_ascii=False,separators=(',',':')))
# Distribute compact Flow commands by numeric slot. Only the requested item is cached.
base=Path('motion/v1')
base.mkdir(parents=True,exist_ok=True)
groups={}
for i,x in enumerate(out):
 if x['type'] not in ['Animasi','Transisi']:continue
 group=str(i//40)
 cmd=[x['index'],x['preview'],x['phase']]
 groups.setdefault(group,{})[i]=cmd
hashes={}
for k,group in groups.items():
 b=json.dumps(group,ensure_ascii=False,separators=(',',':')).encode()
 (base/(k+'.json')).write_bytes(b)
 hashes[k]=hashlib.sha256(b).hexdigest()
Path('framekit/hashes.json').write_text(json.dumps(hashes))
