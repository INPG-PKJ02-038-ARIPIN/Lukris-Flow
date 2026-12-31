package studio.lukris.camera;
import java.nio.file.*;
import java.util.*;
import java.io.*;
import org.json.*;
public class Linked {
 public static void main(String[] args)throws Exception{
  File src=Files.createTempDirectory("source").toFile(),dst=Files.createTempDirectory("target").toFile();
  JSONObject doc=new JSONObject(new String(Files.readAllBytes(Paths.get(args[0])),"UTF-8"));
  JSONArray assets=doc.getJSONArray("assets");
  assets.put(new JSONObject().put("key","t102").put("bytes",3).put("mesh",true));
  assets.put(new JSONObject().put("key","t103").put("bytes",3).put("tracking",true));
  Files.write(new File(src,"t103").toPath(),new byte[]{1,2,3});
  Set<String> needed=new HashSet<>();
  byte[] draft=LinkedProject.prepare(doc,needed);
  Archive.write(src,needed,new FileOutputStream(args[1]),draft);
  Archive.read(dst,new FileInputStream(args[1]));
  JSONObject copy=new JSONObject(new String(Files.readAllBytes(new File(dst,"draft").toPath()),"UTF-8"));
  JSONArray clips=copy.getJSONObject("S").getJSONArray("klip");
  if(!clips.getJSONObject(0).getBoolean("rebuildStab")||clips.getJSONObject(0).has("stab")||clips.getJSONObject(1).optBoolean("rebuildStab"))throw new AssertionError();
  if(dst.list().length!=2||new File(dst,"t103").length()!=3)throw new AssertionError();
  for(int i=0;i<copy.getJSONArray("assets").length();i++){
   JSONObject item=copy.getJSONArray("assets").getJSONObject(i);
   if(!item.optBoolean("tracking")&&!item.getBoolean("missing"))throw new AssertionError();
  }
  System.out.println("References, tracking and selective rebuild OK");
 }
}
