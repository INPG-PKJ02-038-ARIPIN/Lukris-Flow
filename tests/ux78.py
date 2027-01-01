"""Pass one MP4 over 5 seconds. Use an isolated Chromium origin with the bundled editor."""
import sys
from playwright.sync_api import sync_playwright
with sync_playwright() as w:
 b=w.chromium.launch(executable_path='/usr/bin/chromium',args=['--enable-unsafe-swiftshader'])
 p=b.new_page(viewport=dict(width=360,height=740),is_mobile=True,has_touch=True)
 errors=[]
 p.on('pageerror',lambda e:errors.append(str(e)))
 p.set_default_timeout(15000)
 p.route('https://appassets.androidplatform.net/**',lambda r:r.fulfill(path='assets/index.html',content_type='text/html'))
 p.goto('https://appassets.androidplatform.net/index.html')
 ev=p.evaluate
 p.click('#searchOpen');p.fill('#findFlow','zzzz');p.click('#createFlow')
 p.locator('main #file').set_input_files(sys.argv[1])
 p.wait_for_function("S.klip.length===1&&pilih==='klip0'")
 p.click('#flowReturn');p.wait_for_selector('.flowCard')
 assert ev("!$('findFlow').value&&!document.querySelector('.flowCard button')")
 p.click('.manageFlow');p.click('button:text("Gandakan proyek")')
 p.wait_for_function('records.length===2')
 p.locator('.manageFlow').first.click()
 p.click('button:text("Pindah ke sampah")')
 p.wait_for_function("document.querySelectorAll('.flowCard').length===1")
 p.click('.trash78');p.click('.manageFlow');p.click('button:text("Pulihkan proyek")')
 p.wait_for_selector('.emptyFlow');p.click('.trash78');p.locator('.flowCard').first.click()
 p.wait_for_function('S.klip.length===1&&library.hidden&&!restoring')
 ev("selectObject('klip0');pindahKe(2)")
 p.click('#aksi button:text("Kunci")')
 assert ev("S.klip[0].locked78")
 p.click('#aksi button:text("Buka kunci")')
 p.click('#aksi button:text("Volume")')
 p.locator('.audio78 input').first.fill('54');p.click('dialog[open] button:text-is("Terapkan")')
 assert ev('S.klip[0].volume===.54')
 p.click('#aksi button:text("Belah")')
 assert ev('S.klip.length===2')
 assert ev("""()=>{
  const k={dur:10,awal:3,ramp:.75,keyTrack:[{time:0,values:{ramp:.7}},{time:10,values:{ramp:-.6}}]};
  const [a,b]=split77(k,4,true);
  for(let i=0;i<=300;i++){
    let t=i/30;
    if(Math.abs(sourceTime(k,t)-sourceTime(t<4?a:b,t<4?t:t-4))>1e-6)return false
  }
  return true
 }""")
 ev("S.klip.push({...S.klip[0]});tata();openJoin78(2)")
 p.route("https://raw.githubusercontent.com/**",lambda r:r.fulfill(path="motion/v1/"+r.request.url.split("/")[-1],headers={"Access-Control-Allow-Origin":"*"},content_type="application/json"))
 p.fill('#dur79','1.4')
 p.locator('#grid79 .down79').first.click()
 p.wait_for_function("!document.querySelector('#grid79 .tile79:first-child .down79')")
 p.locator('#grid79 .card').first.click()
 assert ev('S.klip[2].join78.dur===1.4&&S.klip[1].join78.dur===0')
 assert ev('!document.querySelector("#flow79").open')
 p.click('#send76');p.click('#target78 summary')
 p.fill('#targetSize78','2');p.click('#fit78')
 assert ev("parseFloat($('estimate').textContent)<=2.05")
 p.click('#back76')
 p.set_viewport_size(dict(width=740,height=360));p.wait_for_timeout(450)
 assert ev('bingkai.offsetHeight>145')
 assert not errors,errors
 print('OK home, copy, trash, lock, volume, split, ramp, transitions, compression, landscape')
