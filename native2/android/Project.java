package studio.lukris.camera;
import android.graphics.*;
import org.json.*;
import java.util.*;

final class Project {
 static final String[] names={"Asli","Mono","Hangat","Sejuk","Vintage","Sepia","Kontras","Pudar","Senja","Terang","Gelap","Negatif","Pastel","Noir","Laut","Hutan","Lavender","Emas","Biru","Merah","Saturasi"};
 static ColorMatrixColorFilter filter(int i){
  float[][] table={{1,1,1,1,0},{0,1,1,1,0},{1,1.15f,1,.85f,0},{1,.88f,1,1.14f,0},{.65f,1,.92f,.79f,16},{0,1.23f,1.05f,.8f,0},{1,1.24f,1.24f,1.24f,-30},{.8f,.86f,.86f,.86f,24},{1.35f,1.15f,.92f,.77f,4},{1,1,1,1,25},{1,.78f,.78f,.78f,0},{1,-1,-1,-1,255},{.65f,.95f,.95f,1,23},{0,1.4f,1.4f,1.4f,-48},{1.2f,.74f,1,1.15f,0},{1,.83f,1.12f,.81f,0},{.85f,1.1f,.91f,1.18f,0},{1,1.2f,1.08f,.76f,0},{1,.72f,.91f,1.26f,0},{1,1.25f,.83f,.85f,0},{1.65f,1,1,1,0}};
  float[] v=table[i];ColorMatrix m=new ColorMatrix();m.setSaturation(v[0]);
  float a=v[4];m.postConcat(new ColorMatrix(new float[]{v[1],0,0,0,a,0,v[2],0,0,a,0,0,v[3],0,a,0,0,0,1,0}));
  return new ColorMatrixColorFilter(m);
 }
 static class Clip {
  String uri="",text="";int from,end,duration,fx;boolean photo,mute,fade;float x=.5f,y=.73f,size=.077f;
  TreeMap<Integer,float[]> keys=new TreeMap<>();
  float[] pose(int local){
   if(keys.isEmpty())return new float[]{x,y,size};
   int at=from+local;
   Map.Entry<Integer,float[]> a=keys.floorEntry(at),b=keys.ceilingEntry(at);
   if(a==null)return b.getValue();
   if(b==null||a.getKey().equals(b.getKey()))return a.getValue();
   float v=(at-a.getKey())/(float)(b.getKey()-a.getKey());
   float[] result=new float[3];
   for(int i=0;i<3;i++)result[i]=a.getValue()[i]*(1-v)+b.getValue()[i]*v;
   return result;
  }
  JSONArray frames()throws Exception{
   JSONArray list=new JSONArray();
   for(Map.Entry<Integer,float[]> e:keys.entrySet()){
    float[] f=e.getValue();list.put(new JSONArray().put(e.getKey()).put(f[0]).put(f[1]).put(f[2]));
   }
   return list;
  }
  int len(){return end-from;}
  JSONObject json()throws Exception{return new JSONObject().put("keys",frames()).put("uri",uri).put("photo",photo).put("from",from).put("end",end).put("duration",duration).put("text",text).put("x",x).put("y",y).put("size",size).put("fx",fx).put("mute",mute).put("fade",fade);}
  Clip(){}
  Clip(JSONObject j)throws Exception{uri=j.getString("uri");photo=j.getBoolean("photo");from=j.getInt("from");end=j.getInt("end");duration=j.getInt("duration");fx=j.getInt("fx");text=j.getString("text");mute=j.optBoolean("mute");fade=j.optBoolean("fade");x=(float)j.optDouble("x",.5);y=(float)j.optDouble("y",.73);size=(float)j.optDouble("size",.077);
   JSONArray frames=j.optJSONArray("keys");
   if(frames!=null)for(int i=0;i<frames.length();i++){
    JSONArray f=frames.getJSONArray(i);keys.put(f.getInt(0),new float[]{(float)f.getDouble(1),(float)f.getDouble(2),(float)f.getDouble(3)});
   }
  }
  void overlay(Canvas c,int w,int h,int t){
   Paint p=new Paint(3);
   if(!text.isEmpty()){
    p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.DEFAULT_BOLD);float[] f=pose(t);p.setTextSize(f[2]*w);
    p.setColor(Color.WHITE);p.setShadowLayer(w*.012f,0,2,Color.BLACK);
    c.drawText(text,w*f[0],h*f[1],p);
   }
   if(fade){p.reset();p.setColor(Color.BLACK);p.setAlpha(Math.max(0,Math.min(255,255-Math.min(t,len()-t)*255/350)));c.drawRect(0,0,w,h,p);}
  }
 }
 ArrayList<Clip> clips=new ArrayList<>();String title="Proyek baru";int fps=30;boolean portrait=true,favorite;long modified;
 int start(int i){int s=0;for(int k=0;k<i;k++)s+=clips.get(k).len();return s;}
 int total(){return start(clips.size());}
 int at(int t){int n=clips.size();if(n==0)return -1;for(int i=0;i<n-1;i++)if((t-=clips.get(i).len())<0)return i;return n-1;}
 String save(){try{JSONArray a=new JSONArray();for(Clip c:clips)a.put(c.json());return new JSONObject().put("title",title).put("fps",fps).put("portrait",portrait).put("favorite",favorite).put("modified",modified).put("clips",a).toString();}catch(Exception e){throw new IllegalStateException(e);}}
 Project(){}
 Project(String s)throws Exception{JSONObject j=new JSONObject(s);title=j.getString("title");fps=j.getInt("fps");portrait=j.getBoolean("portrait");favorite=j.optBoolean("favorite");modified=j.optLong("modified");JSONArray a=j.getJSONArray("clips");for(int i=0;i<a.length();i++)clips.add(new Clip(a.getJSONObject(i)));}
}
