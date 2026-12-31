package studio.lukris.camera;
import android.webkit.JavascriptInterface;
import android.content.Context;
import android.util.Base64;
import java.io.*;
import java.util.concurrent.*;

public final class Speech {
 private static native long load(String path);
 private static native void drop(long ptr);
 private static native byte[] run(long ptr,byte[] data,int language);
 private final ExecutorService executor=Executors.newSingleThreadExecutor();
 private final Context context;private final Scan scan;
 private volatile String result="";
 private long model;
 private volatile boolean busy;
 Speech(Context c,Scan scan){this.scan=scan;context=c.getApplicationContext();}
 private File weights()throws Exception{
  File dest=new File(context.getCacheDir(),"whisper-tiny-q5.bin");
  if(dest.length()==32152673)return dest;
  File tmp=File.createTempFile("weights",".part",context.getCacheDir());
  try(InputStream in=context.getAssets().open("speech.bin");FileOutputStream out=new FileOutputStream(tmp)){
   byte[] buffer=new byte[131072];int n;while((n=in.read(buffer))>0)out.write(buffer,0,n);
  }
  if(tmp.length()!=32152673)throw new IOException();
  Vault.move(tmp,dest);return dest;
 }
 @JavascriptInterface public synchronized boolean begin(int id,double start,double length,int language){
  if(busy||executor.isShutdown()||!scan.files.containsKey(id)||!(start>=0&&length>0&&length<=29))return false;
  result="";busy=true;
  executor.execute(()->{
   String out="!";
   try{
    android.os.Process.setThreadPriority(8);
    byte[] pcm=Voices.read(context,scan.files.get(id),start,length);if(pcm==null){out="-";return;} System.loadLibrary("speech");
    if(model==0)model=load(weights().getAbsolutePath());
    if(model!=0){byte[] data=run(model,pcm,language);if(data!=null)out="+"+new String(data,"UTF-8");}
   }catch(Throwable ex){android.util.Log.w("Lukris","Speech",ex);}
   finally{busy=false;result=out;}
  });return true;
 }
 @JavascriptInterface public String poll(){return result;}
 @JavascriptInterface public synchronized void unload(){if(!executor.isShutdown())executor.execute(()->{if(model!=0){drop(model);model=0;}});}
 synchronized void stop(){unload();executor.shutdown();}
}
