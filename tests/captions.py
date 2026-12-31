from playwright.sync_api import sync_playwright
import glob,sys
w=sync_playwright().start();b=w.chromium.launch(executable_path='/usr/bin/chromium',args=['--no-sandbox','--enable-unsafe-swiftshader'])
p=b.new_page(viewport=dict(width=390,height=820),has_touch=True)
p.on('pageerror',lambda e:print('error',e.stack[:450]))
p.on('console',lambda e:print(e.text[:160]) if e.type=='error' else None)
p.set_default_timeout(50000)
s=open('assets/index.html').read().replace('const vault=window.LukrisVault,','let vault=window.LukrisVault;const ')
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
# Simulate Android bridge returns to exercise timestamp conversion, retry and undo.
ev("""()=>{vault={register:()=>42};saveProject=async()=>{};window.FlowSpeech={begin(){return true},unload(){},poll(){return '+0\\t120\\tTes satu\\n120\\t240\\tTes dua'}}}""")
for times in range(2):
 ev('captionDialog()')
 p.get_by_text('Buat caption',exact=True).click()
 p.wait_for_function("!cpDialog.open")
 assert ev("S.L.length===2&&S.L[0].isi==='Tes satu'&&Math.abs(S.L[1].mulai-1.2)<0.001")
ev("FlowSpeech.poll=()=>'-';captionDialog()")
p.get_by_text('Buat caption',exact=True).click()
p.wait_for_function("cpDialog.textContent.includes('tidak memiliki trek audio')")
assert ev("S.L.length===2")
print('PASS')
b.close()
