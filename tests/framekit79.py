"""Run with a portrait MP4 >7s. LIVE=1 fetches the published packs."""
from playwright.sync_api import sync_playwright
import sys, os, json, hashlib, pathlib, zipfile
hashes=json.load(open('framekit/hashes.json'))
entries=json.load(open('framekit/list.json'))
for k,h in hashes.items():
 data=pathlib.Path('motion/v1/'+k+'.json').read_bytes()
 assert hashlib.sha256(data).hexdigest()==h
 for i,cmd in json.loads(data).items():
  x=entries[int(i)]
  assert cmd==[x['index'],x['preview'],x['phase']]
with sync_playwright() as w:
 b=w.chromium.launch(executable_path='/usr/bin/chromium',args=['--enable-unsafe-swiftshader'])
 p=b.new_page(viewport=dict(width=390,height=820),has_touch=True,is_mobile=True)
 errors=[]
 p.on('pageerror',lambda err:errors.append(str(err)))
 p.set_default_timeout(25000)
 src=zipfile.ZipFile(sys.argv[2]).read('assets/index.html') if len(sys.argv)>2 else pathlib.Path('assets/index.html').read_bytes()
 p.route('https://appassets.androidplatform.net/**',lambda r:r.fulfill(body=src,content_type='text/html'))
 if not os.getenv('LIVE'):
  p.route('https://raw.githubusercontent.com/**',lambda r:r.fulfill(path='motion/v1/'+r.request.url.split('/')[-1],headers={'Access-Control-Allow-Origin':'*'},content_type='application/json'))
 p.goto('https://appassets.androidplatform.net/index.html')
 ev=p.evaluate
 p.click('#createFlow')
 p.locator('main #file').set_input_files(sys.argv[1])
 p.wait_for_function("S.klip.length===1&&pilih==='klip0'")
 p.locator('#aksi button').filter(has_text="Framekit").click()
 p.wait_for_timeout(800)
 stats=ev("""async()=>{
  const c=document.createElement('canvas');c.width=c.height=112;
  const stats={},keys=new Set;let i=0;
  for(const x of flow79.list){
   flow79.paintCard(c,x,.48);
   stats[x.type]=(stats[x.type]||0)+1;
   if(x.type==='Filter')keys.add(c.toDataURL());
   if(++i%90===0)await new Promise(r=>setTimeout(r,0))
  }
  return [stats,keys.size]
 }""")
 print(stats,flush=True)
 assert sum(stats[0].values())==3188 and stats[1]==290
 pix="document.querySelector('#grid79 canvas').toDataURL()"
 before=ev(pix)
 ev("$('seek79').value=6;$('seek79').dispatchEvent(new Event('input'))")
 p.wait_for_function("prev=>Math.abs(waktu-6)<.05&&"+pix+"!==prev",arg=before)
 print('playhead',ev('[waktu,M[S.klip[0].m].el.currentTime]'),flush=True)
 assert ev(pix)!=before and abs(ev('waktu')-6)<.05
 p.locator('#grid79 button.card').first.click()
 p.wait_for_function('S.fl?.key79&&!fastOutput.hidden')
 ev("flow79.open('Animasi',S.klip[0])")
 def download():
  p.locator('#grid79 .eye79').first.click()
  p.wait_for_timeout(250);before=ev(pix)
  p.wait_for_function("prev=>"+pix+"!==prev",arg=before)
  assert ev(pix)!=before
  p.locator('#grid79 .eye79').nth(1).click()
  assert ev("document.querySelectorAll('#grid79 .eye79[aria-pressed=true]').length===1")
  assert ev("!flow79.ready(flow79.list.find(x=>x.key===$('grid79').firstChild.dataset.key))")
  p.locator('#grid79 .down79').first.click()
  p.wait_for_function("!document.querySelector('#grid79 .tile79:first-child .down79')")
  p.locator('#grid79 button.card').first.click()
  p.wait_for_timeout(200)
 download()
 assert ev('S.klip[0].moves79[0]')
 ev("S.klip.push({...S.klip[0],awal:2,dur:3});S.klip[0].dur=3;waktu=2.9;tata();openJoin78(1)")
 download()
 assert ev('S.klip[1].join78.key79')
 ev("flow79.open('Transisi',S.klip[1],1)")
 p.on('dialog',lambda d:d.accept())
 p.click('#clear79')
 assert ev("flow79.missing()&&$('size79').innerText==='0 unduhan'&&S.fl.key79")
 p.click('#restore79')
 p.wait_for_function("!flow79.missing()")
 assert not errors,errors
 print('OK playhead, single eye, downloads, apply, cache, restore')
