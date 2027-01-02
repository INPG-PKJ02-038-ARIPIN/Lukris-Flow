package studio.lukris.camera;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.*;
import android.os.*;
import android.media.*;
import android.provider.MediaStore;
import java.io.*;
public class Probe extends Instrumentation {
 public void onCreate(Bundle b){start();}
 public void onStart(){
  Bundle result=new Bundle();
  try{
   Context ctx=getTargetContext();
   Studio activity=(Studio)startActivitySync(new Intent(ctx,Studio.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
   File src=new File(ctx.getCacheDir(),"test.png");
   Bitmap im=Bitmap.createBitmap(640,480,Bitmap.Config.ARGB_8888);
   Canvas canvas=new Canvas(im);canvas.drawColor(Color.BLUE);Paint paint=new Paint();paint.setColor(Color.RED);canvas.drawRect(0,0,640,240,paint);
   try(FileOutputStream out=new FileOutputStream(src)){im.compress(Bitmap.CompressFormat.PNG,100,out);}
   Project p=new Project();p.portrait=false;
   for(int i=0;i<2;i++){
    Project.Clip c=new Project.Clip();c.photo=true;c.uri=Uri.fromFile(src).toString();c.fx=i;c.duration=c.end=500;c.text="Lukris";c.keys.put(0,new float[]{0,.8f,.06f});c.keys.put(500,new float[]{1,.8f,.06f});p.clips.add(c);
   }
   if(p.at(499)!=0||p.at(500)!=1||new Project(p.save()).total()!=1000||Math.abs(new Project(p.save()).clips.get(0).pose(250)[0]-.5f)>.001)throw new Exception("timeline");
   runOnMainSync(()->activity.open("test",p));Thread.sleep(650);
   NativeExport engine=new NativeExport();
   engine.run(ctx,p,480,3000000,n->{});
   Uri video=null;
   for(int i=0;i<10&&video==null;i++){
    try(android.database.Cursor rows=ctx.getContentResolver().query(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,new String[]{"_id"},null,null,"_id DESC")){
     if(rows.moveToFirst())video=ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,rows.getLong(0));
    }
    Thread.sleep(100);
   }
   MediaMetadataRetriever r=new MediaMetadataRetriever();r.setDataSource(ctx,video);
   int duration=Integer.parseInt(r.extractMetadata(9));if(Math.abs(duration-1000)>90)throw new Exception("duration "+duration);
   try(Frames frames=new Frames(ctx,video,0)){Bitmap a=frames.at(150000);
   int red=a.getPixel(a.getWidth()/2,100);Bitmap b=frames.at(760000);int gray=b.getPixel(b.getWidth()/2,100);
   if(Color.red(red)-Color.blue(red)<80||Math.abs(Color.red(gray)-Color.blue(gray))>20)throw new Exception("orientation/color "+red+" "+gray);}
   r.release();
   Project q=new Project();q.portrait=false;Project.Clip c=new Project.Clip();c.uri=video.toString();c.end=c.duration=duration;q.clips.add(c);
   runOnMainSync(()->activity.open("video",q));for(int i=0;i<80&&!activity.ready;i++)Thread.sleep(150);
   runOnMainSync(()->{activity.seek(500);activity.split();});for(int i=0;i<80&&!activity.ready;i++)Thread.sleep(150);
   if(q.clips.size()!=2||!activity.ready)throw new Exception("clip split or preview");
   runOnMainSync(()->activity.toggle());Thread.sleep(300);runOnMainSync(()->{activity.stop();activity.seek(700);});
   boolean visible=false;
   for(int j=0;j<24&&!visible;j++){
    Thread.sleep(400);
    boolean[] success={false};
    runOnMainSync(()->{Bitmap shot=activity.texture.getBitmap(80,48);if(shot!=null)success[0]=Color.red(shot.getPixel(40,10))>20;});
    visible=success[0];
   }
   if(!visible)throw new Exception("No decoded pixels in preview texture");
   Thread.sleep(650);
   try(FileOutputStream file=new FileOutputStream(new File(ctx.getCacheDir(),"editor.png"))){
    getUiAutomation().takeScreenshot().compress(Bitmap.CompressFormat.PNG,100,file);
   }
   engine.run(ctx,q,480,3000000,n->{});
   runOnMainSync(activity::home);waitForIdleSync();Thread.sleep(1000);
   try(FileOutputStream file=new FileOutputStream(new File(ctx.getCacheDir(),"home.png"))){
    getUiAutomation().takeScreenshot().compress(Bitmap.CompressFormat.PNG,100,file);
   }
   result.putString("result","FLOW_OK");finish(Activity.RESULT_OK,result);
  }catch(Throwable e){result.putString("error",android.util.Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,result);}
 }
}
