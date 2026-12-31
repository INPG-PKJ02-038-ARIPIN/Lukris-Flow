package studio.lukris.camera;
import android.webkit.JavascriptInterface;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import java.io.*;
import android.os.Process;
final public class Stabilizer {
 private final Scan scan;
 private volatile Thread active;
 private volatile int percent;
 Stabilizer(Scan s){scan=s;}
 static native long create(int w,int h,double fps);
 static native boolean push(long ptr,byte[] g,int w,int h,float time);
 static native boolean finish(long ptr,String path,int rotation);
 static native void drop(long ptr);
 @JavascriptInterface public int progress(){return percent;}
 private String activeKey;
 @JavascriptInterface public synchronized void cancel(String key){
  if(active!=null&&key.equals(activeKey))active.interrupt();
 }
 synchronized void stop(){if(active!=null)active.interrupt();}
 @JavascriptInterface public synchronized boolean begin(int id,String key,double from,double duration){
  Uri source=scan.files.get(id);
  if(active!=null||source==null||!key.matches("t[0-9a-z]{4,60}")||!(from>=0&&duration>0))return false;
  File dest=scan.vault.path(key);if(dest.exists())return false;
  activeKey=key;percent=0;
  active=new Thread(()->{

   File tmp=new File(dest+".part");long ptr=0;int result=-1;
   try{
    Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
    System.loadLibrary("mesh");
    int rot;double fps=30;
    MediaMetadataRetriever r=new MediaMetadataRetriever();
    try{
     r.setDataSource(scan.context,source);
     String rotation=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION);
     rot=rotation==null?0:Integer.parseInt(rotation);
     String frames=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT);
     String ms=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
     if(frames!=null&&ms!=null)fps=Math.max(1,Math.min(120,1000.*Long.parseLong(frames)/Math.max(1,Long.parseLong(ms))));
    }finally{r.release();}
    long start=Math.round(from*1e6),end=start+Math.round(duration*1e6);
    for(int pass=0;pass<2;pass++){
     Decoder d=new Decoder(scan.context,source,start);
     try{
      byte[] gray;
      while((gray=d.read())!=null){
       if(Thread.currentThread().isInterrupted())throw new InterruptedException();
       long time=d.timeUs();if(time<start)continue;if(time>=end)break;
       int[] size=d.size();if(ptr==0)ptr=create(size[0],size[1],fps);
       if(ptr==0||!push(ptr,gray,size[0],size[1],time/1000000f))throw new IOException("mesh");
       percent=(int)(pass*49+49.*(time-start)/(end-start));
      }
     }finally{d.close();}
     if(ptr==0||!finish(ptr,pass==0?null:tmp.getAbsolutePath(),rot))throw new IOException("frame count");
     percent=(pass+1)*49;
    }
    if(Thread.currentThread().isInterrupted())throw new InterruptedException();
    Vault.move(tmp,dest);result=100;
   }catch(Throwable e){if(!Thread.currentThread().isInterrupted())android.util.Log.e("Lukris","Stabilizer",e);}
   finally{
    if(ptr!=0)drop(ptr);tmp.delete();
    synchronized(this){active=null;percent=result;}
   }
  },"Lukris-stabilizer");active.start();return true;
 }
}
