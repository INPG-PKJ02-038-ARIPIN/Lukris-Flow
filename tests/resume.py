import json,zipfile
from playwright.sync_api import sync_playwright
z=zipfile.ZipFile('../Contoh-Checkpoint-102.zip')
assert z.testzip()==None
sizes={k:z.getinfo(k).file_size for k in z.namelist()}
job=z.read("job").decode()
for a in json.loads(job)['assets']:assert sizes[a['key']]==a['bytes']
with sync_playwright() as w:
 b=w.chromium.launch(executable_path='/usr/bin/chromium',args=['--no-sandbox','--enable-unsafe-swiftshader'])
 p=b.new_page(viewport=dict(width=390,height=820))
 p.on('pageerror',lambda e:print('ERROR',e.stack))
 s=open('assets/index.html').read()
 p.add_init_script('window.sizes='+json.dumps(sizes)+';window.jobJson='+json.dumps(job)+""";
 window.LukrisVault={get(k){return k==='job'?jobJson:''},size(k){return sizes[k]||0},set(){return true},register(){return 5},clearWork(){}};
 window.indices=[];window.segs=[];window.muxed=[];
 window.LukrisCodec={progress(){return 102},hasSound(){return false},begin(){return true},frame(i,img){if(!img.startsWith('/9j/'))throw Error();indices.push(i);return true},encodeStep(i){segs.push(i);return Math.min(478,i+96)},join(i){muxed.push(i);return true},end(){window.done6=true;return true},cancel(){window.fail6=true}}
 """)
 def serve(r):
  if '/local/' in r.request.url:r.fulfill(body=z.read(r.request.url.split('/')[-1]),content_type='application/octet-stream')
  else:r.fulfill(body=s,content_type='text/html')
 p.route('https://appassets.androidplatform.net/**',serve)
 p.goto('https://appassets.androidplatform.net/index.html')
 p.wait_for_function('window.done6||window.fail6',timeout=240000)
 print(p.evaluate('[indices[0],indices.at(-1),indices.length,segs,muxed,window.done6]'))
 assert p.evaluate('indices.every((v,i)=>v===102+i)&&indices.length===376&&done6')
