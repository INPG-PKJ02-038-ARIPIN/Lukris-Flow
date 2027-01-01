"""Exercise selected-item handles, end clamp, cover, filter tabs and animation timing."""
import sys
from playwright.sync_api import sync_playwright
with sync_playwright() as pw:
 b=pw.chromium.launch(executable_path='/usr/bin/chromium',args=['--enable-unsafe-swiftshader'])
 p=b.new_page(viewport=dict(width=390,height=844),has_touch=True,is_mobile=True)
 errors=[]
 p.on('pageerror',lambda e:errors.append(str(e)))
 p.route('https://appassets.androidplatform.net/**',lambda r:r.fulfill(path='assets/index.html',content_type='text/html'))
 p.goto('https://appassets.androidplatform.net/index.html')
 p.set_default_timeout(10000)
 ev=p.evaluate
 p.click('#createFlow')
 assert not p.locator("#atas").get_by_text("Kosongkan").count()
 p.locator('main #file').set_input_files(sys.argv[1])
 p.wait_for_function("S.klip.length===1 && pilih==='klip0'")
 ev('S.klip[0].dur=2;PX=60;pindahKe(.5)')
 p.wait_for_timeout(400)
 def drag(handle,dx,hold):
  p.wait_for_timeout(180)
  p.locator(handle).wait_for(state="visible")
  r=ev("sel=>document.querySelector(sel).getBoundingClientRect().toJSON()",handle)
  x=r['x']+r['width']/2;y=r['y']+r['height']/2
  p.mouse.move(x,y);p.mouse.down();p.wait_for_timeout(400 if hold else 20)
  p.mouse.move(x+dx,y,steps=3);p.mouse.up()
  print(handle,dx,hold,ev('[S.klip[0].dur,S.klip[0].awal,total(),waktu,pilih]'))
 drag('.klip .kanan',-30,False)
 assert ev('S.klip[0].dur===2')
 drag('.klip .kanan',-30,True)
 assert ev('S.klip[0].dur===1.5')
 drag('.klip .kiri',30,True)
 assert ev('S.klip[0].dur===1 && S.klip[0].awal===.5')
 ev('pindahKe(0)')
 with p.expect_file_chooser() as chooser:p.click('#cover76')
 chooser.value.set_files(sys.argv[2])
 p.wait_for_function('!!S.cover')
 p.route("https://raw.githubusercontent.com/**",lambda r:r.fulfill(path="motion/v1/"+r.request.url.split("/")[-1],headers={"Access-Control-Allow-Origin":"*"},content_type="application/json"))
 ev('tambahTeks()')
 for i,val in enumerate([.3,.6,.2]):
  p.locator('#tkat button').nth(i).click()
  p.fill('#seconds76',str(val));p.locator('#seconds76').press('Tab')
  p.locator('#tkartu button:text("Animasi · Framekit")').click()
  p.fill('#dur79',str(val))
  p.locator('#grid79 .down79').first.click()
  p.wait_for_function("!document.querySelector('#grid79 .tile79:first-child .down79')")
  p.locator('#grid79 .card').first.click()
 ev("playing=false;kl.querySelector('button').click();pindahKe(0)")
 assert ev("S.L[0].durations.join()==='0.3,0.6,0.2'")
 drag('#gulung .pita.dipilih .kanan',60,False)
 assert ev('S.L[0].lama===1')
 drag('#gulung .pita.dipilih .kanan',60,True)
 assert ev('S.L[0].lama===2')
 ev('gulung.scrollLeft=90000')
 p.wait_for_timeout(300)
 print(ev('[total(),waktu,PX,gulung.scrollLeft,gulung.scrollWidth,gulung.clientWidth]'))
 assert ev('Math.abs(waktu-2)<.01 && Math.abs(gulung.scrollLeft-2*PX)<=1')
 assert ev("""()=>{
 const l=S.L[0];l.lama=12;
 const at=t=>phase76(t,l.lama,l.moves79,l.times79);
 return at(0)[0]===0&&at(.4)[0]===1&&at(3.21)[0]===1&&at(11.99)[0]===2&&Math.abs(at(.45)[1]-at(1.05)[1])<.001
 }""")
 ev("tata();pindahKe(0);bukaLembar('filter')")
 p.click('#classic79')
 p.wait_for_selector('#filters .card:nth-child(31)')
 for name in ['Alam','Potret','Film','Malam']:
  p.click('#filterTabs76 button:text("'+name+'")')
  assert p.locator('#filters .card:visible').count()==6
 p.locator('#filters .card:visible').last.click()
 assert ev('S.fl.k===30')
 ev("kl.querySelector('button').click()")
 p.click('#flowReturn');p.wait_for_selector('.flowCard .cover img')
 p.reload();p.click('.flowCard');p.wait_for_function('!!S.cover')
 assert ev("S.fl.k===30&&S.L[0].durations[1]===.6&&flow79.list.find(x=>x.key===S.L[0].moves79[2]).phase==='Keluar'")
 assert not errors,errors
 print("OK")
