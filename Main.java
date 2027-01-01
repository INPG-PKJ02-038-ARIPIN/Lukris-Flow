package studio.lukris.camera;
import android.app.*;
import android.os.*;
import android.net.Uri;
import android.content.*;
import android.provider.MediaStore;
import android.view.*;
import android.webkit.*;
import java.io.*;
public class Main extends FlowScreen {
 Detail detail; Speech speech; Stabilizer stabilizer; Vault vault;WebView web; Scan scan; Codec movie;Export exporter;
 ValueCallback<Uri[]> picker;
 final String home="https://appassets.androidplatform.net/index.html";
 final Save sink=new Save();
 public class Save {
  Uri dest;OutputStream out;
  @JavascriptInterface public synchronized boolean begin(boolean mp4){
   finish(false);
   try{
    ContentValues v=new ContentValues();
    v.put("_display_name","Lukris-"+System.currentTimeMillis()+(mp4?".mp4":".webm"));
    v.put("mime_type",mp4?"video/mp4":"video/webm");
    v.put("relative_path","Download/Lukris");v.put("is_pending",1);
    dest=getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,v);
    out=new BufferedOutputStream(getContentResolver().openOutputStream(dest));return true;
   }catch(Exception e){finish(false);return false;}
  }
  @JavascriptInterface public synchronized boolean write(String b){
   try{if(out==null||b.length()>180000)return false;out.write(android.util.Base64.decode(b,0));return true;}catch(Exception e){return false;}
  }
  @JavascriptInterface public synchronized boolean finish(boolean keep){
   if(dest==null)return false;
   try{
    if(out!=null)out.close();
    if(keep){ContentValues v=new ContentValues();v.put("is_pending",0);return getContentResolver().update(dest,v,null,null)>0;}
    getContentResolver().delete(dest,null,null);
   }catch(Exception e){}finally{out=null;dest=null;}return false;
  }
 }
 public void onCreate(Bundle b){
  super.onCreate(b);
  android.content.pm.PackageInfo pkg=WebView.getCurrentWebViewPackage();
  String version=pkg==null?"missing":pkg.packageName+"-"+pkg.versionName;
  // Retry at most once per launch. A previous failure must not lock out an updated editor.
  boolean retry=getIntent().getBooleanExtra("retry78",false);
  if(pkg==null){
   recover();return;
  }
  try{web=new WebView(this);}catch(RuntimeException | LinkageError failure){
   android.util.Log.e("Lukris","WebView initialization failed",failure);recover();return;
  }
  if(retry)web.setLayerType(View.LAYER_TYPE_SOFTWARE,null);
  setContentView(web);web.setBackgroundColor(0xff121214);
  web.setKeepScreenOn(true);WebSettings s=web.getSettings();
  s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(true);s.setMediaPlaybackRequiresUserGesture(false);
  scan=new Scan(getApplicationContext());web.addJavascriptInterface(scan,"LukrisScan");
  vault=new Vault(this);scan.vault=vault;web.addJavascriptInterface(vault,"LukrisVault");
  stabilizer=new Stabilizer(scan);web.addJavascriptInterface(stabilizer,"FlowStabilizer");
  detail=new Detail(scan);speech=new Speech(this,scan);web.addJavascriptInterface(detail,"FlowContact");web.addJavascriptInterface(speech,"FlowSpeech");
  movie=new Codec(scan);exporter=new Export(movie);web.addJavascriptInterface(exporter,"LukrisCodec");
  web.addJavascriptInterface(new FlowAssets(getApplicationContext()),"FlowAssets");
  web.addJavascriptInterface(sink,"LukrisSave");
  web.setWebViewClient(new WebViewClient(){
   @Override public boolean onRenderProcessGone(WebView dead,RenderProcessGoneDetail info){
    android.util.Log.e("Lukris","Renderer lost "+version+" crash="+info.didCrash());
    if(dead.getParent() instanceof ViewGroup)((ViewGroup)dead.getParent()).removeView(dead);
    dead.destroy();
    if(dead==web){
     web=null;
     if(!isFinishing()&&!isDestroyed()){
      if(retry)recover();
      else {getIntent().putExtra("retry78",true);recreate();}
     }
    }
    return true;
   }
   public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return !r.getUrl().toString().equals(home);}
   public WebResourceResponse shouldInterceptRequest(WebView w,WebResourceRequest r){
    if("appassets.androidplatform.net".equals(r.getUrl().getHost())&&r.getUrl().getPath().startsWith("/local/")){
     try{return new WebResourceResponse("application/octet-stream",null,new FileInputStream(vault.path(r.getUrl().getLastPathSegment())));}catch(Exception e){return new WebResourceResponse("text/plain","UTF-8",null);}
    }
    if(home.equals(r.getUrl().toString()))try{return new WebResourceResponse("text/html","UTF-8",getAssets().open("index.html"));}catch(IOException e){}
    if(r.isForMainFrame())return new WebResourceResponse("text/plain","UTF-8",null);
    return null;
   }
  });
  web.setWebChromeClient(new WebChromeClient(){
   public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> c,FileChooserParams p){
    if(picker!=null)picker.onReceiveValue(null);picker=c;
    Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
    String[] types=p.getAcceptTypes();
    if(String.join(",",types).contains("*/*")||String.join(",",types).contains(".glb"))i.setType("*/*");
    else if(String.join(",",types).contains("audio")&&String.join(",",types).contains("image"))i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/*","video/*","audio/*"});
    else if(types.length==1&&types[0].equals("image/*"))i.setType("image/*");
    else if(types.length>0&&types[0].startsWith("video"))i.setType("video/*");
    else if(types.length>0&&types[0].startsWith("audio"))i.setType("audio/*");
    else i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/*","video/*"});
    i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,p.getMode()==FileChooserParams.MODE_OPEN_MULTIPLE);
    try{startActivityForResult(i,11);}catch(Exception e){picker=null;c.onReceiveValue(null);}return true;
   }
  });
  web.loadUrl(home);
 }
 void recover(){
  startActivity(new Intent(this,Recovery.class));
  finish();
 }
 protected void onActivityResult(int code,int result,Intent data){
  super.onActivityResult(code,result,data);
  if(web==null)return;
  if(code==71||code==72){vault.result(code,result==RESULT_OK&&data!=null?data.getData():null);return;}
  if(code!=11||picker==null)return;
  java.util.ArrayList<Uri> list=new java.util.ArrayList<>();
  if(result==RESULT_OK&&data!=null){
   ClipData d=data.getClipData();
   if(d!=null){for(int i=0;i<d.getItemCount();i++)list.add(d.getItemAt(i).getUri());}
   else if(data.getData()!=null)list.add(data.getData());
  }
  list.removeIf(u->u==null||!"content".equals(u.getScheme()));
  java.util.ArrayList<Integer> ids=new java.util.ArrayList<>();for(Uri u:list)ids.add(scan.register(u));ValueCallback<Uri[]> cb=picker;picker=null;web.evaluateJavascript("window.lukrisIds="+ids.toString(),z->cb.onReceiveValue(list.isEmpty()?null:list.toArray(new Uri[0])));
 }
 public void onBackPressed(){
  if(web==null){finish();return;}
  web.evaluateJavascript("(()=>{if(window.closeExport76?.())return true;if(document.querySelector('dialog[open]')){if(window.closeDialog78?.())return true}if(window.dockOpen){cameraHost.shadowRoot.querySelector('#back').click();return true}if(!lembar.hidden){kl.querySelector('button').click();return true}if(window.exitMenu78?.())return true;if(pilih){pilih=null;tata();return true}if(window.flowBack&&window.flowBack())return true;return false})()",r->{if(!"true".equals(r))new AlertDialog.Builder(this).setMessage("Keluar dan tutup proyek ini?").setNegativeButton("Batal",null).setPositiveButton("Keluar",(d,i)->finish()).show();});
 }
 protected void onDestroy(){if(scan!=null){speech.stop();detail.stop();stabilizer.stop();vault.closeSource();exporter.cancel();movie.destroy();scan.cancel();sink.finish(false);if(web!=null)web.destroy();}super.onDestroy();}
}
