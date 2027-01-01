package studio.lukris.camera;
import android.webkit.JavascriptInterface;
import android.content.*;
import android.net.Uri;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import org.json.*;

public final class Vault {
 final Main app;
 final File root;
 volatile boolean transferring;
 Vault(Main a){
  app=a;root=new File(a.getFilesDir(),prefs().getString("active","work"));root.mkdirs();
 }
 SharedPreferences prefs(){return app.getSharedPreferences("checkpoint6",0);}
 static boolean valid(String key){return Archive.valid(key);}
 File path(String k){if(!valid(k))throw new IllegalArgumentException();return new File(root,k);}
 static void move(File a,File b)throws IOException{Files.move(a.toPath(),b.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
 static void put(File f,byte[] data)throws IOException{
  File tmp=new File(f+".tmp");
  try(FileOutputStream out=new FileOutputStream(tmp)){out.write(data);out.getFD().sync();}
  move(tmp,f);
 }
 @JavascriptInterface public int scanPosition(){
  if(!path("scan").exists())return 0;
  try(RandomAccessFile f=new RandomAccessFile(path("scan"),"r")){
   long end=f.length(),at=0;int last=0;
   while(at+12<=end){
    f.seek(at);int n=f.readInt();at+=n+8;
    if(n<28||n>65536||at>end)break;
    f.readInt();last=f.readInt()+1;
   }
   return last;
  }catch(Exception e){return 0;}
 }
 @JavascriptInterface public String get(String k){
  try{File f=path(k);if(f.length()<=32000000)return new String(Files.readAllBytes(f.toPath()),"UTF-8");}catch(Exception e){}return "";
 }
 @JavascriptInterface public boolean set(String k,String value){
  try{if(transferring||value.length()>12000000)return false;put(path(k),value.getBytes("UTF-8"));return true;}catch(Exception e){return false;}
 }
 @JavascriptInterface public long size(String k){return path(k).length();}
 @JavascriptInterface public int register(String key){return app.scan.register(Uri.fromFile(path(key)));}
 @JavascriptInterface public boolean append(String k,long offset,String base,boolean last){
  try{
   if(transferring||base.length()>1600000)return false;
   File dest=path(k),tmp=new File(dest+".tmp");
   try(RandomAccessFile f=new RandomAccessFile(tmp,"rw")){
    if(offset==0)f.setLength(0);
    if(offset!=f.length())return false;
    f.seek(offset);f.write(android.util.Base64.decode(base,0));if(last)f.getFD().sync();
   }
   if(last)move(tmp,dest);return true;
  }catch(Exception e){return false;}
 }
 @JavascriptInterface public long partial(String k){return new File(path(k)+".tmp").length();}
 @JavascriptInterface public void clearWork(){
  if(transferring)return;
  for(File f:root.listFiles())if(f.getName().matches("job|scan|format|tmode|c[01][ma][a-z0-9]+|[frs][0-9]+(\\.tmp)?"))f.delete();
 }
 private volatile boolean compact;
 @JavascriptInterface public void portable(){startTransfer(true,true);}
 @JavascriptInterface public void transfer(boolean send){startTransfer(send,false);}
 private void startTransfer(boolean send,boolean lightweight){
  compact=lightweight;
  app.runOnUiThread(()->{
   Intent i=new Intent(send?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(send?"application/zip":"*/*");
   if(send)i.putExtra(Intent.EXTRA_TITLE,(lightweight?"Lukris-Link-":"Lukris-")+System.currentTimeMillis()+".zip");
   try{app.startActivityForResult(i,send?71:72);}catch(Exception e){finish("Pemilih file tidak tersedia",false);}
  });
 }
 @JavascriptInterface public String current(){return root.getName();}
 @JavascriptInterface public String projects(){
  JSONArray out=new JSONArray();
  File[] all=app.getFilesDir().listFiles();if(all==null)return "[]";
  for(File dir:all){
   if(!dir.isDirectory()||!dir.getName().matches("work[0-9a-f-]*"))continue;
   File draft=new File(dir,"draft"),meta=new File(dir,"card");
   if(!draft.exists()&&!new File(dir,"job").exists()&&!new File(dir,"staging").exists())continue;
   try{
    JSONObject row=new JSONObject();
    if(meta.length()>0&&meta.length()<100000)try{row=new JSONObject(new String(Files.readAllBytes(meta.toPath()),"UTF-8"));}catch(Exception ignored){}
    row.put("trash",new File(dir,".trash").exists());row.put("id",dir.getName());row.put("time",draft.lastModified());out.put(row);
   }catch(Exception ignored){}
  }
  return out.toString();
 }
 private File projectDir(String id)throws IOException{
  if(transferring||id==null||!id.matches("work[0-9a-f-]*"))throw new IOException();
  // Android may alias the files directory via /data/user/0 or /data/data.
  File parent=app.getFilesDir().getCanonicalFile();
  File d=new File(parent,id);
  if(!d.isDirectory()||!d.equals(d.getCanonicalFile()))throw new IOException();
  return d;
 }
 private volatile int copyStatus=1;
 @JavascriptInterface public int copyStatus78(){return copyStatus;}
 @JavascriptInterface public synchronized boolean trash78(String id,boolean trash){
  try{
   File dir=projectDir(id);
   if(new File(dir,"job").exists()||new File(dir,"staging").exists())return false;
   File marker=new File(dir,".trash");
   if(trash)put(marker,new byte[]{1});else if(marker.exists()&&!marker.delete())return false;
   return true;
  }catch(Exception e){return false;}
 }
 @JavascriptInterface public synchronized boolean duplicate78(String id,String title){
  if(copyStatus==0||title==null||title.isEmpty()||title.length()>56)return false;
  try{
   File src=projectDir(id);
   if(!new File(src,"draft").isFile()||new File(src,"job").exists()||new File(src,"staging").exists())return false;
   copyStatus=0;
   new Thread(()->{
    String token=UUID.randomUUID().toString();
    File tmp=new File(app.getFilesDir(),"copy-"+token);
    try{
     if(!tmp.mkdir())throw new IOException();
     for(File f:src.listFiles()){
      String name=f.getName();
      if(!valid(name)||!f.isFile()||name.matches("scan|format|tmode|[frs][0-9]+"))continue;
      File dest=new File(tmp,name);
      if(name.equals("card")||name.equals("draft")){
       JSONObject doc=new JSONObject(new String(Files.readAllBytes(f.toPath()),"UTF-8"));
       (name.equals("card")?doc:doc.getJSONObject("S")).put("name",title);
       put(dest,doc.toString().getBytes("UTF-8"));
      }else Files.copy(f.toPath(),dest.toPath());
     }
     if(!new File(tmp,"draft").isFile())throw new IOException();
     move(tmp,new File(app.getFilesDir(),"work"+token));copyStatus=1;
    }catch(Exception e){
     File[] files=tmp.listFiles();if(files!=null)for(File f:files)f.delete();
     tmp.delete();copyStatus=-1;
    }
   },"Flow-copy").start();return true;
  }catch(Exception e){return false;}
 }
 @JavascriptInterface public synchronized boolean renameProject(String id,String title){
  try{
   File d=projectDir(id);
   title=title.trim();if(title.isEmpty()||title.length()>56)return false;
   for(String key:new String[]{"draft","staging","job","card"}){
    File f=new File(d,key);if(!f.exists()&&!key.equals("card"))continue;
    JSONObject data=new JSONObject();
    if(f.length()>0){
     try{data=new JSONObject(new String(Files.readAllBytes(f.toPath()),"UTF-8"));}
     catch(JSONException bad){if(!key.equals("card"))continue;}
    }
    if(!key.equals("card")&&data.optJSONObject("S")==null)continue;
    (key.equals("card")?data:data.getJSONObject("S")).put("name",title);
    put(f,data.toString().getBytes("UTF-8"));
   }
   return true;
  }catch(Exception e){android.util.Log.e("Lukris","Project rename failed",e);return false;}
 }
 @JavascriptInterface public synchronized boolean deleteProject(String id){
  try{
   File d=projectDir(id);
   if(!new File(d,"draft").exists()&&!new File(d,"job").exists()&&!new File(d,"staging").exists())return false;
   File trash=new File(app.getFilesDir(),"deleted-"+UUID.randomUUID());
   if(!d.renameTo(trash))return false;
   SharedPreferences.Editor edit=prefs().edit();
   for(String k:prefs().getAll().keySet())if(k.startsWith(id+":"))edit.remove(k);
   if(id.equals(prefs().getString("active","work")))edit.remove("active").remove("openEditor");
   edit.apply();
   new Thread(()->{File[] files=trash.listFiles();if(files!=null)for(File f:files)f.delete();trash.delete();},"Lukris-cleanup").start();
   return true;
  }catch(Exception e){return false;}
 }
 @JavascriptInterface public boolean selectProject(String name){
  if(transferring||!name.matches("work[0-9a-f-]*"))return false;
  File dir=new File(app.getFilesDir(),name);
  if(!dir.isDirectory()&&!dir.mkdir())return false;
  if(!prefs().edit().putString("active",name).putBoolean("openEditor",true).commit())return false;
  app.runOnUiThread(()->app.recreate());return true;
 }
 @JavascriptInterface public boolean openEditor(){
  boolean open=prefs().getBoolean("openEditor",false);prefs().edit().remove("openEditor").apply();return open;
 }
 void finish(String msg,boolean reload){
  transferring=false;
  app.runOnUiThread(()->{if(app.isDestroyed())return;
   if(reload)app.recreate();else app.web.evaluateJavascript("window.transferEnd("+JSONObject.quote(msg)+")",null);
  });
 }
 void result(int code,Uri uri){
  if(uri==null){finish("Dibatalkan",false);return;}
  transferring=true;
  new Thread(()->{
   try{
    if(code==71){pack(uri);finish("Paket proyek tersimpan",false);}
    else{unpack(uri);finish("",true);}
   }catch(Exception e){finish("Transfer gagal. Cek paket dan ruang kosong.",false);}
  }).start();
 }
 // SAF read grants are held only while a source is being copied into private storage.
 @JavascriptInterface public boolean link(String k,int id){
  try{
   Uri u=app.scan.files.get(id);
   if(u==null||!"content".equals(u.getScheme())||!valid(k))return false;
   app.getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);
   return prefs().edit().putString(root.getName()+":"+k,u.toString()).commit();
  }catch(Exception e){return false;}
 }
 InputStream source;String reading;
 synchronized void closeSource(){try{if(source!=null)source.close();}catch(Exception e){}source=null;reading=null;}
 @JavascriptInterface public synchronized long pump(String key,long size){
  String ref=root.getName()+":"+key,location=prefs().getString(ref,null);
  if(location==null||transferring||size<=0)return -1;
  Uri uri=Uri.parse(location);
  try{
   File dst=path(key),tmp=new File(dst+".tmp");
   long offset=tmp.length();
   if(!key.equals(reading)){
    closeSource();source=app.getContentResolver().openInputStream(uri);
    for(long left=offset;left>0;){long n=source.skip(left);if(n<=0){if(source.read()==-1)throw new EOFException();n=1;}left-=n;}
    reading=key;
   }
   byte[] buffer=new byte[131072];long stop=Math.min(size,offset+4194304);
   try(FileOutputStream out=new FileOutputStream(tmp,true)){
    while(offset<stop){int n=source.read(buffer,0,(int)Math.min(stop-offset,buffer.length));if(n<=0)throw new EOFException();out.write(buffer,0,n);offset+=n;}
    if(offset==size)out.getFD().sync();
   }
   if(offset==size){
    closeSource();move(tmp,dst);prefs().edit().remove(ref).apply();
    if(!prefs().getAll().containsValue(location))try{app.getContentResolver().releasePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception e){}
   }
   return offset;
  }catch(Exception e){closeSource();return -1;}
 }
 @JavascriptInterface public void staged(){path("staging").delete();}
 void pack(Uri uri)throws Exception{
  Set<String> needed=new HashSet<>();
  boolean pending=path("job").exists();
  String key=pending?"job":"draft";
  JSONObject p=new JSONObject(get(key));
  JSONArray media=p.getJSONArray("assets");
  if(compact&&!pending){
   byte[] draft=LinkedProject.prepare(p,needed);
   Archive.write(root,needed,app.getContentResolver().openOutputStream(uri),draft);return;
  }
  for(int j=0;j<media.length();j++){
   JSONObject a=media.getJSONObject(j);
   if(!a.optBoolean("missing"))needed.add(a.getString("key"));
  }
  needed.add(key);
  if(pending)for(String name:root.list())if(name.matches("scan|format|tmode|c[01][ma][a-z0-9]+|[frs][0-9]+"))needed.add(name);
  Archive.write(root,needed,app.getContentResolver().openOutputStream(uri));
 }
 void unpack(Uri uri)throws Exception{
  File next=new File(app.getFilesDir(),"work"+UUID.randomUUID());if(!next.mkdir())throw new IOException();
  try{
   Archive.read(next,app.getContentResolver().openInputStream(uri));
   File doc=new File(next,"job");if(!doc.exists())doc=new File(next,"draft");
   if(doc.length()>12000000)throw new IOException();
   JSONObject p=new JSONObject(new String(Files.readAllBytes(doc.toPath()),"UTF-8"));
   if(p.getInt("version")!=6||!p.getJSONObject("S").has("klip"))throw new IOException();
   JSONArray assets=p.getJSONArray("assets");
   for(int i=0;i<assets.length();i++){JSONObject item=assets.getJSONObject(i);String name=item.getString("key");
    if(!valid(name))throw new IOException();
    if(item.optBoolean("missing")&&name.matches("[mai][0-9a-z]+")&&doc.getName().equals("draft")){
     if(new File(next,name).exists())throw new IOException();
    }else if(new File(next,name).length()!=item.getLong("bytes"))throw new IOException();}
   if(!prefs().edit().putString("active",next.getName()).putBoolean("openEditor",true).commit())throw new IOException();
  }finally{if(!next.getName().equals(prefs().getString("active",""))){for(File f:next.listFiles())f.delete();next.delete();}}
 }
}
