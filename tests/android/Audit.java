package studio.lukris.camera;
import android.app.Instrumentation;
import android.os.Bundle;
import android.content.*;
import android.net.Uri;
import java.io.*;
import android.util.Base64;
import android.graphics.*;
public class Audit extends Instrumentation {
 Main host;
 public void onCreate(Bundle b){start();}
 void log(String msg){Bundle b=new Bundle();b.putString("msg",msg);sendStatus(1,b);}
 void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
 static class Host extends Main{
  Context ctx;
  Host(Context c){ctx=c;}
  public File getFilesDir(){File f=new File(ctx.getCacheDir(),"audit77");f.mkdirs();return f;}
  public SharedPreferences getSharedPreferences(String name,int mode){return ctx.getSharedPreferences("audit77",0);}
 }
 public void onStart(){
  try{
   Context c=getTargetContext();
   runOnMainSync(()->host=new Host(c));
   Scan scan=host.scan=new Scan(c);
   Vault v=scan.vault=new Vault(host);
   v.clearWork();
   check(v.set("draft","{\"S\":{\"name\":\"trial\"}}")&&v.projects().contains("work"),"create");
   check(v.renameProject("work","test77")&&v.get("draft").contains("test77")&&v.projects().contains("test77"),"rename");
   check(!v.deleteProject("../work"),"path");
   log("project create read rename OK");
   check(v.duplicate78("work","trial-copy"),"duplicate");
   for(int j=0;j<120&&v.copyStatus78()==0;j++)Thread.sleep(250);
   check(v.copyStatus78()==1,"copy status");
   org.json.JSONArray cards=new org.json.JSONArray(v.projects());
   String copy=null;
   for(int j=0;j<cards.length();j++){
    org.json.JSONObject card=cards.getJSONObject(j);
    if("trial-copy".equals(card.optString("name")))copy=card.getString("id");
   }
   check(copy!=null&&!"work".equals(copy),"copy id");
   check(v.trash78(copy,true)&&v.projects().contains("\"trash\":true"),"trash");
   check(v.trash78(copy,false)&&v.deleteProject(copy),"restore and delete");
   log("duplicate trash restore OK");
   for(String name:new String[]{"389","156"}){
    v.clearWork();
    File f=new File(host.getFilesDir(),name+".mp4");
    try(InputStream in=getContext().getAssets().open(f.getName());OutputStream out=new FileOutputStream(f)){
     byte[] b=new byte[16384];int n;while((n=in.read(b))>0)out.write(b,0,n);
    }
    int id=scan.register(Uri.fromFile(f));
    Stabilizer st=new Stabilizer(scan);
    String key="taudit"+name;
    v.path(key).delete();
    check(st.begin(id,key,0,.6),"begin");
    while(st.progress()>=0&&st.progress()<100)Thread.sleep(200);
    log(name+" mesh="+st.progress()+" bytes="+v.size(key));
    check(scan.start(id,180,320,.5,.65,18,1),"scan");
    int packets=0;
    for(;;){
     String r=scan.read();
     if(r.equals("done")||r.equals("error")){log(name+" scan="+r+" packets="+packets+" end="+v.scanPosition());break;}
     if(r.isEmpty())Thread.sleep(100);else packets++;
    }
    f.delete();
   }
   Export e=new Export(new Codec(scan));
   Bitmap b=Bitmap.createBitmap(180,320,Bitmap.Config.ARGB_8888);
   for(int fps:new int[]{30,60,90,120}){
    v.clearWork();
    if(!e.begin(180,320,12,1,750000,fps)){log("unsupported "+fps);continue;}
    FrameClock clock=new FrameClock(fps);
    for(int i=0;i<12;i++){
     b.eraseColor(Color.rgb(i*20,40,80));
     ByteArrayOutputStream out=new ByteArrayOutputStream();b.compress(Bitmap.CompressFormat.JPEG,90,out);
     check(e.frame(i,Base64.encodeToString(out.toByteArray(),2),Base64.encodeToString(new byte[clock.bytes(i)],2)),"frame");
    }
    int at=0;while(at>=0&&at<12)at=e.encodeStep(0);
    log("fps="+fps+" encoded="+at+" mux="+(at==12&&e.join(0)&&e.end()));
    e.cancel();
   }
   check(v.deleteProject("work")&&!v.projects().contains("work"),"delete");
   log("project delete OK");finish(-1,new Bundle());
  }catch(Throwable e){log(android.util.Log.getStackTraceString(e));finish(0,new Bundle());}
 }
}
