package studio.lukris.camera;
import java.io.*;
import java.nio.file.*;
import android.webkit.JavascriptInterface;
import android.content.Context;
import org.json.JSONObject;

// Disposable downloads only. Never read or write the project store.
public final class FlowAssets {
 private final File dir;
 FlowAssets(Context c){dir=new File(c.getCacheDir(),"flow-motion-v1");}
 private File file(int i)throws IOException{
  if(i<0||i>=3188)throw new IOException();
  return new File(dir,i+".json");
 }
 @JavascriptInterface public synchronized boolean store(int i,String body){
  if(body==null||body.length()>4096)return false;
  try{
   new JSONObject(body);File to=file(i);
   dir.mkdirs();File tmp=new File(dir,"pending");
   Files.write(tmp.toPath(),body.getBytes("UTF-8"));
   Files.move(tmp.toPath(),to.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
   return true;
  }catch(Exception e){return false;}
 }
 @JavascriptInterface public synchronized String read(){
  JSONObject entries=new JSONObject();
  File[] all=dir.listFiles();
  if(all!=null)for(File f:all)try{
   if(f.getName().matches("[0-9]{1,4}\\.json")&&f.length()<16384)
    entries.put(f.getName().split("[.]")[0],new JSONObject(new String(Files.readAllBytes(f.toPath()),"UTF-8")));
  }catch(Exception ignored){}
  return entries.toString();
 }
 @JavascriptInterface public synchronized boolean clear(){
  File[] all=dir.listFiles();boolean ok=true;
  if(all!=null)for(File f:all)if(!f.delete())ok=false;
  return ok;
 }
}
