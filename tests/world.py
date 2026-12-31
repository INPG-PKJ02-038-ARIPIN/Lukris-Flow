from playwright.sync_api import sync_playwright
import glob,sys
w=sync_playwright().start();b=w.chromium.launch(executable_path='/usr/bin/chromium',args=['--no-sandbox','--enable-unsafe-swiftshader'])
p=b.new_page(viewport=dict(width=390,height=820),has_touch=True)
p.on('pageerror',lambda e:print('error',e.stack[:450]))
p.on('console',lambda e:print(e.text[:160]) if e.type=='error' else None)
p.set_default_timeout(20000)
s=open('assets/index.html').read()
p.route('https://appassets.androidplatform.net/**',lambda r:r.fulfill(body=s,content_type='text/html'))
p.goto('https://appassets.androidplatform.net/index.html')
ev=p.evaluate
def snap(k):p.screenshot(path='/tmp/'+k+'.png')
p.wait_for_timeout(450);snap('start')
print(ev('[typeof cameraUI,typeof meshes,typeof home]'))
p.click('#createFlow');p.wait_for_timeout(400);snap('empty')
video=sys.argv[1]
p.locator('main #file').set_input_files(video)
p.wait_for_function("S.klip.length===1")
snap('klip');print(ev('[pilih,S.klip.length]'))
def move(x,y,a,b):
 p.mouse.move(x,y);p.mouse.down();p.mouse.move(a,b,steps=4)
def center():
 r=p.locator('#bingkai').bounding_box();return r['x']+r['width']/2,r['y']+r['height']/2
x,y=center()
move(x,y,x+40,y+3);print('clip',ev("[pilih,S.klip[0],lines.map(l=>l.hidden)]"));p.mouse.up()
assert ev("pilih==='klip0'&&S.klip[0].x>0&&S.klip[0].y===0")
ev("itemBaru({jenis:'shape',isi:'Kotak',x:65,y:70});pilih=null;tata()");p.wait_for_timeout(500)
x,y=center();s=ev("skalaPemutar()")
move(x+65/s,y+70/s,x+1,y+1);print('shape',ev("[pilih,S.L[0],lines.map(l=>l.hidden)]"));snap('snap');p.mouse.up()
assert ev("pilih==='L0'&&!S.L[0].x&&!S.L[0].y&&document.querySelector('.pita.dipilih')!==null")
p.click('#depthMode');p.wait_for_timeout(500);assert ev("space==='rec'&&!worldView.hidden");p.click('#orbitMode');x,y=center();move(x,y,x+42,y-34);p.mouse.up();p.wait_for_timeout(600);print('rec',ev("[space,pilih,S.L[0]]"));snap('rec')
p.click('#orbitMode');p.click('#freeMode');p.wait_for_timeout(800);snap('free');move(x,y,x-130,y+20);p.mouse.up();p.wait_for_timeout(450);snap('orbit')
assert ev("space==='free'&&S.L[0].yaw3>0&&S.L[0].pitch3<0&&!worldView.hidden")
print(ev("[space,document.fonts.check('16px FlowIcons'),getComputedStyle($('worldView')).display]"))
def gesture(mode):
 p.click('#'+mode+'Mode');p.click('#resetPose');p.wait_for_timeout(400)
 x,y=center()
 def pose():return ev("(()=>{const v=engine().view();return [v.az,v.el,v.dist,v.target.x,v.target.y]})()")
 start=pose()
 c=p.context.new_cdp_session(p)
 def touch(typ,points):
  c.send('Input.dispatchTouchEvent',{'type':'touch'+typ,'touchPoints':[dict(x=x+a,y=y+b,id=i+1) for i,(a,b) in enumerate(points)]})
 touch('Start',[(-32,0),(32,0)])
 touch('Move',[(-52,10),(67,10)])
 touch('Move',[(-60,16),(80,16)])
 touch('End',[])
 p.wait_for_timeout(250);zoom=pose()
 assert zoom[2]<start[2] and zoom[3:]!=start[3:],(start,zoom)
 assert ev("!spin&&!fingers.size")
 move(x,y,x+60,y+15);p.mouse.up();p.wait_for_timeout(350)
 assert pose()[0]!=zoom[0]
 print('gestures',mode,pose())
 snap('new-'+mode)
 p.click('#resetPose');assert pose()==start
 c.detach()
gesture('rec')
gesture('free')
p.click('#flatMode');p.click('#flowReturn');p.wait_for_selector('.flowCard');snap('list')
b.close()
