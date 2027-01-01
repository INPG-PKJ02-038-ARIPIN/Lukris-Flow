"""Run with an MP4 and optional WAV. Verify all four requested rates in Chromium."""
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
 p.locator('main #file').set_input_files(sys.argv[1])
 p.wait_for_function("S.klip.length===1 && pilih==='klip0'")
 ev('S.klip[0].dur=2; PX=65;pindahKe(0)')
 if len(sys.argv)>2:
  p.locator('#fileM').set_input_files(sys.argv[2])
  p.wait_for_function("S.L.some(l=>l.jenis==='audio')")
  ev('bisu=false;S.L[0].lama=2;pindahKe(0)')
 for fps in [30,60,90,120]:
  p.click('#send76')
  p.locator('#rates76 button').get_by_text(str(fps),exact=True).click()
  p.click('#sizes76 button:text("360p")')
  with p.expect_download(timeout=45000) as dl:
   p.click('#exportGo')
  path=tmp+'/result.mp4'
  dl.value.save_as(path)
  info=json.loads(subprocess.check_output(['ffprobe','-loglevel','error','-show_streams','-of','json',path]))
  video=info['streams'][0]
  print(fps,[(x['codec_name'],x.get('r_frame_rate'),x.get('nb_frames'),x.get('duration')) for x in info['streams']],flush=True)
  assert int(video['nb_frames'])==fps*2 and abs(float(video['duration'])-2)<.001
  assert (video['width'],video['height'])==(360,640)
  if len(sys.argv)>2:assert abs(float(info['streams'][1]['duration'])-2)<.03
  p.click('#pause76')
 assert not errors,errors
