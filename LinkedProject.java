package studio.lukris.camera;
import java.io.IOException;
import java.util.Set;
import org.json.*;

// The lightweight package keeps camera tracking but rebuilds stabilization from the source.
final class LinkedProject {
 static byte[] prepare(JSONObject p,Set<String> needed)throws Exception{
   JSONArray media=p.getJSONArray("assets");
   JSONArray keep=new JSONArray();
   for(int j=0;j<media.length();j++){
    JSONObject a=media.getJSONObject(j);
    if(a.optBoolean("mesh"))continue;
    if(a.optBoolean("tracking"))needed.add(a.getString("key"));
    else a.put("missing",true);
    keep.put(a);
   }
   JSONArray clips=p.getJSONObject("S").getJSONArray("klip");
   for(int j=0;j<clips.length();j++){
    JSONObject k=clips.getJSONObject(j);
    if(k.has("stab")||k.has("waitMesh")){
     k.remove("stab");k.remove("waitMesh");k.put("rebuildStab",true);
    }
   }
   p.remove("stableBank");p.put("assets",keep);
   byte[] draft=p.toString().getBytes("UTF-8");
   if(draft.length>12000000)throw new IOException();
   return draft;
 }
}
