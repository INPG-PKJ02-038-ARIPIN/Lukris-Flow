package studio.lukris.camera;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.webkit.JavascriptInterface;
import org.json.JSONArray;

public final class Detail {
 private final Scan scan;
 private volatile String result="";
 private Thread worker;
 Detail(Scan scan){this.scan=scan;}
 private static native long start(double x,double y);
 private static native void release(long h);
 private static native double[] next(long h,byte[] g,int w,int height,int cw,int ch,int r);
 @JavascriptInterface public String poll(){return result;}
 synchronized void stop(){if(worker!=null)worker.interrupt();}
 @JavascriptInterface public synchronized boolean begin(int id,int ref,int end,double x,double y,int cw,int ch){
  Uri src=scan.files.get(id);
  if(src==null||worker!=null||cw<1||ch<1||cw>2048||ch>2048||ref<0||end<ref)return false;
  result="";
  worker=new Thread(()->{
   long h=0;Decoder decoder=null;String data="[]";
   try{
    android.os.Process.setThreadPriority(10);System.loadLibrary("mesh");
    MediaMetadataRetriever r=new MediaMetadataRetriever();int rotation=0;
    try{r.setDataSource(scan.context,src);String val=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION);if(val!=null)rotation=Integer.parseInt(val);}finally{r.release();}
    decoder=new Decoder(scan.context,src,Math.max(0,ref*1000000L/30-50000));
    JSONArray path=new JSONArray();h=start(x,y);
    int until=Math.min(end,ref+200);byte[] gray;int last=-1;
    while(!Thread.interrupted()&&(gray=decoder.read())!=null){
     int frame=(int)Math.round(decoder.timeUs()*30e-6);
     if(frame<ref||frame==last)continue;
     if(frame>until||frame>ref+2&&last<0)break;
     int[] size=decoder.size();
     double[] q=next(h,gray,size[0],size[1],cw,ch,rotation);
     if(q==null)break;
     path.put(new JSONArray().put(frame-ref).put(q[0]).put(q[1]));last=frame;
    }
    data=path.toString();
   }catch(Throwable ex){android.util.Log.w("Lukris","Detail",ex);}
   finally{
    if(h!=0)release(h);
    if(decoder!=null)try{decoder.close();}catch(Exception ignore){}
    synchronized(Detail.this){worker=null;result=data;}
   }
  },"Contact");worker.start();return true;
 }
}
