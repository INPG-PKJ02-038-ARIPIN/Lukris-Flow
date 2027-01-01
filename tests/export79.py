"""Pass two vertical MP4s, a WAV and an output path. Tests the Chromium export path."""
import json,sys,subprocess,tempfile
from playwright.sync_api import sync_playwright
with sync_playwright() as w, tempfile.TemporaryDirectory() as tmp:
 b=w.chromium.launch(executable_path='/usr/bin/chromium',args=['--enable-unsafe-swiftshader'])
 p=b.new_page(viewport=dict(width=390,height=844),has_touch=True,is_mobile=True)
 errors=[]
 p.on('pageerror',lambda e:errors.append(str(e)))
 p.route('https://appassets.androidplatform.net/**',lambda r:r.fulfill(path='assets/index.html',content_type='text/html'))
 p.goto('https://appassets.androidplatform.net/index.html')
 ev=p.evaluate
 p.click('#createFlow')
 p.locator('main #file').set_input_files(sys.argv[1:3])
 p.wait_for_function("S.klip.length===2 && pilih==='klip0'")
 ev('S.klip.forEach(k=>k.dur=2); PX=65;pindahKe(0)')
 if len(sys.argv)>2:
  p.locator('#fileM').set_input_files(sys.argv[3])
  p.wait_for_function("S.L.some(l=>l.jenis==='audio')")
  ev('bisu=false;S.L[0].lama=4;pindahKe(0)')
 p.on('console',lambda m: print(m.text[:180]) if m.type=='error' else None)
 p.route('https://raw.githubusercontent.com/**',lambda r:r.fulfill(path='motion/v1/'+r.request.url.split('/')[-1],headers={'Access-Control-Allow-Origin':'*'},content_type='application/json'))
 print(ev("""async()=>{
  const choose=(f,n=0)=>flow79.list.find(x=>x.family===f&&x.index===n);
  const a=choose('image'),tr=choose('transitions',2),tx=choose('textAnimation');
  for(const x of [a,tr,tx])await flow79.download(x);
  let k=S.klip[0];k.dur=2;k.moves79=[a.key,null,null];k.times79=[.55,1,1];
  S.klip[1].join78={n:0,vals:DATA[0][0].v,dur:.65,key79:tr.key};
  S.fl={k:0,mulai:0,lama:4,key79:choose('filters',8).key};
  const l=S.L[0];if(l){l.eq79=choose('eq',1).key;l.rooms79=choose('rooms').key}
  itemBaru({jenis:'teks',isi:'LUKRIS FLOW',moves79:[tx.key,null,null],times79:[.6,1,1],style79:choose('text').key});
  S.L.at(-1).mulai=0;S.L.at(-1).lama=4;pindahKe(0);tata();return total()
 }"""))
 for fps in [30]:
  p.click('#send76')
  p.locator('#rates76 button').get_by_text(str(fps),exact=True).click()
  p.click('#sizes76 button:text("360p")')
  with p.expect_download(timeout=210000) as dl:
   p.click('#exportGo')
  path=sys.argv[4]
  dl.value.save_as(path)
  info=json.loads(subprocess.check_output(['ffprobe','-loglevel','error','-show_streams','-of','json',path]))
  video=info['streams'][0]
  print(fps,[(x['codec_name'],x.get('r_frame_rate'),x.get('nb_frames'),x.get('duration')) for x in info['streams']],flush=True)
  assert int(video['nb_frames'])==fps*4 and abs(float(video['duration'])-4)<.001
  assert (video['width'],video['height'])==(360,640)
  if len(sys.argv)>2:assert abs(float(info['streams'][1]['duration'])-4)<.03
  p.click('#pause76')
 assert not errors,errors
