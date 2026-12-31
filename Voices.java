package studio.lukris.camera;
import android.content.Context;
import android.media.*;
import android.net.Uri;
import java.nio.*;

// Read a bounded interval, honoring the decoder's actual sample rate and timestamps.
final class Voices {
 static byte[] read(Context app,Uri uri,double begin,double length)throws Exception{
  MediaExtractor ex=new MediaExtractor();MediaCodec dec=null;
  try{
   ex.setDataSource(app,uri,null);int track=Decoder.findTrack(ex,"audio");
   if(track<0)return null;
   MediaFormat f=ex.getTrackFormat(track);ex.selectTrack(track);
   long base=ex.getSampleTime();if(base<0)return null;
   long start=base+Math.round(begin*1000000),end=start+Math.round(length*1000000);
   ex.seekTo(start,MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
   dec=MediaCodec.createDecoderByType(f.getString(MediaFormat.KEY_MIME));dec.configure(f,null,null,0);dec.start();
   MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
   int n=(int)Math.ceil(length*16000);
   ByteBuffer out=ByteBuffer.allocate(n*2).order(ByteOrder.LITTLE_ENDIAN);
   boolean sent=false;
   long deadline=System.nanoTime()+90000000000L;
   while(!Thread.currentThread().isInterrupted()){
    if(System.nanoTime()>deadline)throw new IllegalStateException("Audio timeout");
    if(!sent){
     int i=dec.dequeueInputBuffer(5000);
     if(i>=0){
      ByteBuffer buf=dec.getInputBuffer(i);buf.clear();long t=ex.getSampleTime();
      int size=t<0||t>=end?-1:ex.readSampleData(buf,0);
      if(size<0){dec.queueInputBuffer(i,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM);sent=true;}
      else{dec.queueInputBuffer(i,0,size,t,0);ex.advance();}
     }
    }
    int k=dec.dequeueOutputBuffer(info,5000);
    if(k<0)continue;
    if(info.size>0){
     MediaFormat fmt=dec.getOutputFormat(k);
     int rate=fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE),ch=fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
     int enc=fmt.getInteger(MediaFormat.KEY_PCM_ENCODING,AudioFormat.ENCODING_PCM_16BIT);
     boolean fp=enc==AudioFormat.ENCODING_PCM_FLOAT;
     if(!fp&&enc!=AudioFormat.ENCODING_PCM_16BIT)throw new IllegalStateException();
     int step=fp?4:2,stride=ch*step,count=info.size/stride;
     ByteBuffer b=dec.getOutputBuffer(k).order(ByteOrder.LITTLE_ENDIAN);
     double from=(info.presentationTimeUs-start)*.016,scale=rate/16000.;
     for(int j=Math.max(0,(int)Math.ceil(from));j<n;j++){
      int z=(int)((j-from)*scale);if(z>=count)break;
      double sum=0;int used=0;
      for(int a=z;a<Math.min(count,z+Math.max(1,rate/16000));a++)for(int c=0;c<ch;c++){
       int pos=info.offset+a*stride+c*step;
       sum+=fp?32767*b.getFloat(pos):b.getShort(pos);used++;
      }
      out.putShort(j*2,(short)Math.min(32767,Math.max(-32768,sum/used)));
     }
    }
    dec.releaseOutputBuffer(k,false);
    if((info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0)break;
   }
   return out.array();
  }finally{if(dec!=null)dec.release();ex.release();}
 }
}
