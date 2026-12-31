package studio.lukris.check;
import android.app.*;
import android.content.*;
import android.os.*;
import android.net.Uri;
import java.io.*;
import java.lang.reflect.*;
public class Check extends Instrumentation{
 String id;
 public void onCreate(Bundle b){id=b.getString("clip","both");start();}
 void log(String m){android.util.Log.i("FlowTest",m);Bundle b=new Bundle();b.putString("msg",m);sendStatus(1,b);}
 public void onStart(){
  try{
   String pkg="studio.lukris.camera";
   Activity a;
   if(id.equals("main")){
    ActivityMonitor monitor=addMonitor(pkg+".Recovery",null,false);
    startActivitySync(new Intent().setClassName(pkg,pkg+".Main").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    a=waitForMonitorWithTimeout(monitor,180000);
    if(a==null)throw new IOException("Main still open");
   }else a=startActivitySync(new Intent().setClassName(pkg,pkg+".Recovery").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
   final Activity target=a;
   Method method=a.getClass().getDeclaredMethod("startMovie",Uri.class,String.class);method.setAccessible(true);
   Field thread=a.getClass().getDeclaredField("job");thread.setAccessible(true);
   for(String clip:new String[]{"1","2"}){
    if(id.length()==1&&!id.equals(clip))continue;
    boolean first=clip.equals("1");
    String asset=first?"389491_tiny.mp4":"15633295_360_640_30fps.mp4";
    File file=new File(getTargetContext().getCacheDir(),asset);
    try(InputStream in=getContext().getAssets().open(asset);OutputStream out=new FileOutputStream(file)){
     byte[] buf=new byte[131072];int n;while((n=in.read(buf))>0)out.write(buf,0,n);
    }
    log("Starting "+asset+" bytes="+file.length());
    runOnMainSync(()->{
     try{method.invoke(target,Uri.fromFile(file),first?"SATU,LANGKAH,LAGI":"PAGI,DI SINI,KITA,MELANGKAH,SETIAP,HARI");}
     catch(Exception e){throw new RuntimeException(e);}
    });
    Thread worker=(Thread)thread.get(target);if(worker!=null)worker.join();
    file.delete();Thread.sleep(1500);
   }
   log("Finished");finish(-1,new Bundle());
  }catch(Throwable t){log(t.toString());finish(0,new Bundle());}
 }
}
