package studio.lukris.camera;

import android.content.Context;
import android.graphics.*;
import android.media.*;
import android.net.Uri;
import android.util.Log;
import java.io.*;
import java.nio.ByteBuffer;

// One pass for devices where Chromium cannot keep a renderer alive.
final class NativeMovie {
 static {System.loadLibrary("lukris");}
 static native boolean plane(ByteBuffer src,int sr,int sp,int l,int top,int sw,int sh,
   ByteBuffer dst,int dr,int dp,int w,int h,ByteBuffer mask,int mw,int mh,int x,int y,int size,int ink);
 static native void anchor(long ptr,double[] position);
 interface Progress {void update(String text);}
 static class Title {
  final int mw=384,mh=108;
  final double[] coord={0,0,0,.5,.61,0};
  ByteBuffer mask;
  Title(String text){
   Bitmap b=Bitmap.createBitmap(mw,mh,Bitmap.Config.ARGB_8888);
   Canvas canvas=new Canvas(b);
   Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
   p.setTypeface(Typeface.DEFAULT_BOLD);
   p.setTextSize(84);p.setTextAlign(Paint.Align.CENTER);p.setColor(Color.WHITE);
   p.setTextSize(84*Math.min(1,372/Math.max(1,p.measureText(text))));
   canvas.drawText(text,mw/2,91,p);
   mask=ByteBuffer.allocateDirect(mw*mh);
   for(int j=0;j<mh;j++)for(int i=0;i<mw;i++)mask.put((byte)(b.getPixel(i,j)>>>24));
   mask.flip();b.recycle();
  }
 }
 final Progress progress;
 MediaCodec enc,dec;
 MediaMuxer mux;
 int track=-1,count,w,h,solves;
 long ptr;
 MediaCodec.BufferInfo out=new MediaCodec.BufferInfo();
 NativeMovie(Progress p){progress=p;}
 void check()throws InterruptedException{
  if(Thread.interrupted())throw new InterruptedException();
 }
 boolean drain(long wait)throws Exception{
  check();
  int n=enc.dequeueOutputBuffer(out,wait);
  if(n==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){
   track=mux.addTrack(enc.getOutputFormat());mux.start();
  }
  if(n<0)return false;
  try{
   if(out.size>0&&(out.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG)==0){
    mux.writeSampleData(track,enc.getOutputBuffer(n),out);count++;
   }
   return (out.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;
  }finally{enc.releaseOutputBuffer(n,false);}
 }
 int input()throws Exception{
  long until=System.nanoTime()+60000000000L;
  while(System.nanoTime()<until){
   drain(0);
   int n=enc.dequeueInputBuffer(10000);
   if(n>=0)return n;
  }
  throw new IOException("Encoder timeout");
 }
 void render(Image src,int frame,Title title,long pts)throws Exception{
  Rect r=src.getCropRect();
  Image.Plane[] in=src.getPlanes();
  if(frame%2==0){
   Image.Plane y=in[0];
   if(Scan.step(ptr,y.getBuffer(),y.getRowStride(),y.getPixelStride(),r.left,r.top,r.width(),r.height(),0,frame,false)==null)
    throw new IOException("Gagal tracking");
   solves++;
  }
  anchor(ptr,title.coord);
  int n=input();
  Image dest=enc.getInputImage(n);
  if(dest==null)throw new IOException("Encoder tidak menerima YUV");
  Image.Plane[] dst=dest.getPlanes();
  double[] a=title.coord;
  int size=(int)(w*Math.min(3,.43*a[5]));
  if(Math.abs(a[3])>3||Math.abs(a[4])>3)size=0;
  for(int i=0;i<3;i++){
   int div=i==0?1:2;
   Image.Plane s=in[i],d=dst[i];
   if(!plane(s.getBuffer().slice(),s.getRowStride(),s.getPixelStride(),r.left/div,r.top/div,
      r.width()/div,r.height()/div,d.getBuffer().slice(),d.getRowStride(),d.getPixelStride(),
      w/div,h/div,title.mask,title.mw,title.mh,(int)(a[3]*w/div),(int)(a[4]*h/div),
      size/div,i==0?210:i==1?20:150))throw new IOException("Format YUV tidak didukung");
  }
  enc.queueInputBuffer(n,0,w*h*3/2,pts,0);
 }
 void run(Context c,Uri uri,String labels,File file)throws Exception{
  MediaExtractor ex=new MediaExtractor();
  try{
   ex.setDataSource(c,uri,null);
   MediaFormat f=null;
   for(int i=0;i<ex.getTrackCount();i++){
    MediaFormat test=ex.getTrackFormat(i);
    if(test.getString("mime").startsWith("video/")){f=test;ex.selectTrack(i);break;}
   }
   if(f==null)throw new IOException("Video tidak ditemukan");
   int W=f.getInteger("width"),H=f.getInteger("height");
   int rot=f.getInteger("rotation-degrees",0);
   double scale=Math.min(1,320./Math.max(W,H));
   w=(int)Math.round(W*scale/2)*2;h=(int)Math.round(H*scale/2)*2;
   if(Math.min(w,h)<48)throw new IOException("Rasio video tidak didukung");
   long duration=f.getLong(MediaFormat.KEY_DURATION,0L);
   // Fragmented MP4 can report a zero duration. Inspect packet timestamps
   // separately so that decoding still starts from the first sync sample.
   if(duration<=0){
    MediaExtractor timing=new MediaExtractor();
    try{
     timing.setDataSource(c,uri,null);
     timing.selectTrack(ex.getSampleTrackIndex());
     long first=timing.getSampleTime(),max=first;
     int samples=0;
     do{
      check();max=Math.max(max,timing.getSampleTime());samples++;
     }while(timing.advance());
     duration=max-first+Math.max(1,(max-first)/Math.max(1,samples-1));
    }finally{timing.release();}
   }
   String[] names=labels.split(",");
   Title[] titles=new Title[names.length];
   for(int i=0;i<names.length;i++)titles[i]=new Title(names[i].trim());
   ptr=Scan.create(w,h,.5,.34,duration>60000000);
   int flexible=MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible;
   f.setInteger("color-format",flexible);f.setInteger("rotation-degrees",0);
   dec=MediaCodec.createDecoderByType(f.getString("mime"));dec.configure(f,null,null,0);dec.start();
   MediaFormat fmt=MediaFormat.createVideoFormat("video/avc",w,h);
   fmt.setInteger("color-format",flexible);fmt.setInteger("bitrate",650000);
   fmt.setInteger("frame-rate",30);fmt.setInteger("i-frame-interval",2);
   enc=MediaCodec.createEncoderByType("video/avc");enc.configure(fmt,null,null,MediaCodec.CONFIGURE_FLAG_ENCODE);enc.start();
   mux=new MediaMuxer(file.getPath(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
   mux.setOrientationHint(rot);
   Log.i("FlowNative",dec.getName()+" -> "+enc.getName()+" "+w+"x"+h+" duration="+duration);
   MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
   boolean eos=false;
   long start=-1,last=-1,deadline=System.nanoTime()+90000000000L;
   int frames=0;
   for(;;){
    check();
    if(System.nanoTime()>deadline)throw new IOException("Decoder timeout");
    if(!eos){
     int n=dec.dequeueInputBuffer(1000);
     if(n>=0){
      int size=ex.readSampleData(dec.getInputBuffer(n),0);
      if(size<0){dec.queueInputBuffer(n,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM);eos=true;}
      else{dec.queueInputBuffer(n,0,size,ex.getSampleTime(),0);ex.advance();}
     }
    }
    int k=dec.dequeueOutputBuffer(info,5000);
    if(k<0)continue;
    try{
     if(info.size>0){
      if(frames==0)start=info.presentationTimeUs;
      last=info.presentationTimeUs-start;
      int idx=(int)Math.min(names.length-1,last*names.length/Math.max(1,duration));
      try(Image image=dec.getOutputImage(k)){
       if(image==null)throw new IOException("Decoder YUV tidak tersedia");
       render(image,frames,titles[idx],last);
      }
      frames++;
      if(frames==1||frames%30==0){
       String msg="Tracking + MediaCodec · "+frames+" frame · "+(Math.min(100,last*100/duration))+"%";
       Log.i("FlowNative",msg+" solved="+solves+" encoded="+count);progress.update(msg);
      }
      deadline=System.nanoTime()+90000000000L;
     }
    }finally{dec.releaseOutputBuffer(k,false);}
    if((info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0)break;
   }
   enc.queueInputBuffer(input(),0,0,last+33333,MediaCodec.BUFFER_FLAG_END_OF_STREAM);
   while(!drain(20000))if(System.nanoTime()>deadline)throw new IOException("Encoder EOS timeout");
   if(count!=frames||frames==0)throw new IOException("Jumlah frame tidak sesuai");
   mux.stop();
   Log.i("FlowNative","DONE solved="+solves+" frames="+frames+" encoded="+count+" lastUs="+last);
  }finally{
   if(ptr!=0)Scan.drop(ptr);
   ex.release();
   if(dec!=null)dec.release();
   if(enc!=null)enc.release();
   if(mux!=null)mux.release();
  }
 }
}
