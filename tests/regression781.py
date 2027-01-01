"""Run with one MP4. Check timeline windowing and actual PCM after trimming."""
import sys,io,wave,base64,struct
from playwright.sync_api import sync_playwright
samples=io.BytesIO()
with wave.open(samples,"wb") as a:
 a.setparams((1,2,48000,0,'NONE','NONE'))
 a.writeframes(bytes(96000)+struct.pack('<h',12000)*48000)
with sync_playwright() as pw:
 b=pw.chromium.launch(executable_path='/usr/bin/chromium')
 p=b.new_page(viewport=dict(width=360,height=740))
 errors=[]
 p.on('pageerror',lambda err:errors.append(str(err)))
 p.route('https://appassets.androidplatform.net/**',lambda r:r.fulfill(body=open('assets/index.html').read().replace('async function audioMix(){','window.mixTest=audioMix;async function audioMix(){'),content_type='text/html'))
 p.goto('https://appassets.androidplatform.net/index.html')
 p.click('#createFlow')
 p.locator('main #file').set_input_files(sys.argv[1])
 p.wait_for_function('S.klip.length===1')
 ev=p.evaluate
 ev("""()=>{
   S.klip=Array.from({length:500},(_,i)=>({...S.klip[0],dur:2,keyTrack:[{time:.2,values:{x:i}}]}));
   waktu=0;PX=50;tata()
 }""")
 for i in [0,220,499,1]:
  ev('i=>gulung.scrollLeft=i*100',i)
  p.wait_for_function('i=>Array.from(video.querySelectorAll(".klip")).some(c=>+c.dataset.clipIndex===i&&c.querySelector(".kDot"))',arg=i)
  assert ev("video.querySelectorAll('.klip').length")<20
 assert ev("""async data=>{
   S.klip.splice(1);S.mainMuted=true;S.exportAudio=true;bisu=false;
   const blob=new Blob([Uint8Array.from(atob(data),c=>c.charCodeAt(0))],{type:'audio/wav'});
   rawAudio.set('trimTest',blob);unggahan.trimTest=new Audio(URL.createObjectURL(blob));
   const layer={jenis:'audio',isi:'trimTest',mulai:0,lama:1,volume:1};S.L=[layer];
   const before=(await mixTest())(4);layer.offsetMedia78=1;
   const after=(await mixTest())(4);
   return before.every(x=>x===0)&&after.some(x=>Math.abs(x)>0)
 }""",base64.b64encode(samples.getvalue()).decode())
 assert not errors,errors
 print("OK 500 clips, markers, PCM offset")
