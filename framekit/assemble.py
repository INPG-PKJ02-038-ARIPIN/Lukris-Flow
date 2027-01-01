from pathlib import Path
d=Path(__file__).parent
p=d.parent/'assets/index.html'
s=p.read_text()
start='// BEGIN FLOW79\n'
end='// END FLOW79\n'
if start in s:s=s.split(start)[0]+s.split(end)[1]
code=(d/'engine.js').read_text()+'\n'+(d/'render.js').read_text().replace('CATALOG79',(d/'list.json').read_text())+'\n'+(d/'panel.js').read_text().replace('HASHES79',(d/'hashes.json').read_text())
assert '</script' not in code.lower()
marker='label();tata();\nbootFlow();'
assert s.count(marker)==1
p.write_text(s.replace(marker,start+code+'\n'+end+marker))
