"""Run from project root with a vertical MP4 longer than 5 seconds."""
import sys
from playwright.sync_api import sync_playwright

with sync_playwright() as pw:
    browser = pw.chromium.launch(executable_path='/usr/bin/chromium',
                                 args=['--enable-unsafe-swiftshader'])
    page = browser.new_page(viewport={'width':390, 'height':844}, has_touch=True, is_mobile=True)
    errors = []
    page.on('pageerror', lambda exc: errors.append(str(exc)))
    page.route('https://appassets.androidplatform.net/**',
               lambda route: route.fulfill(path='assets/index.html', content_type='text/html'))
    page.goto('https://appassets.androidplatform.net/index.html')
    page.set_default_timeout(15000)
    click, js = page.click, page.evaluate
    click('#createFlow')
    page.locator('main #file').set_input_files(sys.argv[1])
    page.wait_for_function("S.klip.length===1 && pilih==='klip0'")
    assert js("""()=>{
        const clip={dur:8,awal:2,keyTrack:[{time:0,values:{ramp:-.7}},{time:8,values:{ramp:.7}}]};
        let t=2;
        for(let i=1;i<=480;i++){
          const next=sourceTime(clip,i/60);
          if(next<=t||Math.abs(timelineTime(clip,next)-i/60)>.001)return false;
          t=next
        }
        return Math.abs(t-10)<1e-6
    }""")
    js("""()=>{itemBaru({jenis:'teks',isi:'LUKRIS',anim:null});pindahKe(.6)}""")
    click('#kfEdit')
    page.locator('#keyEditor textarea').fill('SATU\nLANGKAH')
    page.locator('#keyEditor input[aria-label=Huruf]').click(position={'x':120,'y':16})
    assert js('S.L[0].fontSize===12')
    click('#keyEditor .ok')
    js("pindahKe(2.1)")
    page.wait_for_function('Math.abs(animateAt.last-2.1)<.02')
    js("S.L[0].x=120")
    click('#kf')
    js("pindahKe(1.35)")
    page.wait_for_function('Math.abs(S.L[0].x-60)<2')
    click('#depthMode')
    click('#kf')
    js("pindahKe(3.5)")
    page.wait_for_function('Math.abs(lastPoseTime-3.5)<.02')
    js("engine().move(16,20)")
    click('#kf')
    assert js("S.shots[0].keys.length===2 && cameraAt(2)[0]<0")
    click('#flatMode')
    click('#flowReturn')
    click('.manageFlow')
    page.locator('.flowName').fill('Uji Lukris')
    click('button:text("Simpan nama")')
    page.wait_for_selector('.flowCard:has-text("Uji Lukris")')
    page.reload()
    click('.flowCard')
    page.wait_for_function('S.shots?.length===1')
    assert js("S.name==='Uji Lukris' && S.L[0].keyTrack.length===2")
    click('#flowReturn')
    click('.manageFlow')
    click('button:text("Hapus proyek")')
    click('button:text("Hapus permanen")')
    page.wait_for_selector('.emptyFlow')
    assert not errors, errors
    browser.close()
    print("OK: ruler, transform, variable speed, Rec Cam, project CRUD")
