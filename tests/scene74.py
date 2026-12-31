"""Run with a portrait MP4 and the corresponding output file of bench73.
The WebView bridge is simulated. Camera controls and packet decoding use the app code.
"""
import base64
import struct
import sys
from playwright.sync_api import sync_playwright

packets = []
with open(sys.argv[2], 'rb') as src:
    while header := src.read(4):
        length, = struct.unpack('<I', header)
        packets.append(base64.b64encode(src.read(4 * length)).decode())
assert packets
with sync_playwright() as pw:
    browser = pw.chromium.launch(executable_path='/usr/bin/chromium',
                                 args=['--enable-unsafe-swiftshader'])
    page = browser.new_page(viewport={'width':390, 'height':844}, has_touch=True, is_mobile=True)
    errors = []
    page.on('pageerror', lambda exc: errors.append(str(exc)))
    page.route('https://appassets.androidplatform.net/**',
               lambda route: route.fulfill(path='assets/index.html', content_type='text/html'))
    page.goto('https://appassets.androidplatform.net/index.html')
    click, js = page.click, page.evaluate
    click('#createFlow')
    js("""rows=>{
       window.lukrisIds=[23];
       window.LukrisScan={start:id=>id===23,read:()=>rows.shift()||'done',cancel(){}}
    }""", packets)
    page.locator('main #file').set_input_files(sys.argv[1])
    page.wait_for_function("S.klip.length===1 && pilih==='klip0'")
    js('showCamera(0,true)')
    click('#tr')
    page.wait_for_selector('#scene73',timeout=60000)
    print(page.locator('#kameraPanel #panel').inner_text(),flush=True)
    assert 'C++' in page.locator('#kameraPanel #panel').inner_text()
    cam='M[S.klip[0].m].camera'
    assert js(cam+'.trackData.times.length') == len(packets)
    click('#scene73')
    page.wait_for_timeout(250)
    before=js('guide.toDataURL()')
    page.mouse.move(165,172)
    page.mouse.down()
    page.mouse.move(245,191,steps=5)
    page.mouse.up()
    page.wait_for_timeout(250)
    assert before != js('guide.toDataURL()')
    if len(sys.argv)>3: page.screenshot(path=sys.argv[3]+'-scene.png')
    click('#tracked73')
    page.wait_for_timeout(200)
    box=page.locator('#kameraGuide').bounding_box()
    page.mouse.click(box['x']+.5*box['width'],box['y']+.76*box['height'])
    click('[data-a="text"]')
    assert js(cam+'.layers.length')==1
    assert js(cam+".layers[0].occlude")
    page.wait_for_timeout(250)
    box=page.locator('#kameraGuide').bounding_box()
    x,y=box['x']+box['width']/2,box['y']+box['height']-box['width']*.06
    page.mouse.move(x,y)
    page.mouse.down()
    page.mouse.move(x+26,y,steps=4)
    page.mouse.up()
    assert js(cam+".layers[0].px")>0
    if len(sys.argv)>3: page.screenshot(path=sys.argv[3]+'-xyz.png')
    click("#axis74")
    click("#occ73")
    assert not js(cam+".layers[0].occlude")
    click("#occ73")
    assert js(cam+'.layers[0].occlude')
    click('#detach73')
    assert not js(cam+'.layers[0].onGround')
    click('#snap73')
    page.wait_for_timeout(250)
    box=page.locator('#kameraGuide').bounding_box()
    page.mouse.click(box['x']+.52*box['width'],box['y']+.80*box['height'])
    assert js(cam+'.layers[0].onGround')
    click('#b3d')
    js("itemBaru({jenis:'shape',isi:'Kotak'});itemBaru({jenis:'teks',isi:'LUKRIS'})")
    click('#chain74')
    page.locator('#links74 button').first.click()
    page.locator('#links74 button').nth(1).click()
    click('#link74')
    page.wait_for_timeout(250)
    box=page.locator('#kameraGuide').bounding_box()
    page.mouse.click(box['x']+.51*box['width'],box['y']+.77*box['height'])
    assert js("S.L[0].chain74.group===S.L[1].chain74.group")
    click('#manual73')
    page.wait_for_timeout(550)
    js("engine().free()")
    if len(sys.argv)>3: page.screenshot(path=sys.argv[3]+'-rec.png')
    js("()=>{const b=document.createElement('canvas');b.width=LW;b.height=LH;engine().capture(b.getContext('2d'),[.1,0,1.25,0,0,0])}")
    assert js("space==='rec' && !recordCam.hidden")
    assert not errors, errors
    print('OK: native packets, scene orbit, XYZ, surface, detach, snap, occlusion, multi-layer chain, Rec Cam')
