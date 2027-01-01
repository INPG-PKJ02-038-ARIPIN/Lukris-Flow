"""Exercise clip lookup, ruler reuse and bounded history on a long timeline."""
import sys
from playwright.sync_api import sync_playwright
with sync_playwright() as pw:
 b=pw.chromium.launch(executable_path='/usr/bin/chromium')
 for path in sys.argv[2:]+['assets/index.html']:
  p=b.new_page(viewport=dict(width=390,height=820))
  p.route('https://appassets.androidplatform.net/**',lambda r:r.fulfill(path=path,content_type='text/html'))
  p.goto('https://appassets.androidplatform.net/index.html')
  p.click('#createFlow')
  p.locator('main #file').set_input_files(sys.argv[1])
  p.wait_for_function('S.klip.length===1')
  result=p.evaluate('''()=>{
    if(typeof split77==='function'){
      const [a,b]=split77({awal:2,dur:5,keyTrack:[{time:0,values:{x:0}},{time:5,values:{x:10}}]},2,true);
      if(b.awal!==4||b.dur!==3||b.keyTrack[1].time!==3||b.keyTrack[0].values.x!==4)throw Error('split');
      b.keyTrack[0].values.x=80;
      if(a.keyTrack[1].values.x!==4)throw Error('shared key');
      PX=60;waktu=.3;
      const touch=(name,id,x)=>gulung.dispatchEvent(new PointerEvent(name,{pointerType:'touch',pointerId:id,clientX:x,bubbles:true}));
      touch('pointerdown',1,40);touch('pointerdown',2,100);touch('pointermove',2,120);touch('pointermove',2,160);
      touch('pointerup',1,40);touch('pointerup',2,160);
      if(PX!==120||waktu!==.3||pinchPaint77)throw Error('pinch')
    }
    S.klip=Array.from({length:500},(_,i)=>({...S.klip[0],dur:i%2?3:2}));
    PX=50;waktu=1249;tata();
    const tick=skala.firstElementChild;
    tata();
    const same=tick===skala.firstElementChild;
    const t=performance.now();
    for(let j=0;j<200;j++){
      waktu=1249-j*5;
      if(pasangan()[0]!==499-j*2)throw Error('clip mismatch')
    }
    const ms=performance.now()-t;
    S.L=[{mulai:1250,lama:2}];waktu=1251;
    if(pasangan()[0]!==-1||total()!==1252)throw Error('tail');
    for(let j=0;j<70;j++)catat();
    return {ms,same,undo:lalu.length}
  }''')
  print(path,result)
  if path=='assets/index.html':assert result['same'] and result['undo']==50
  p.close()
