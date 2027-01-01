package studio.lukris.camera;
import android.media.*;
import java.nio.ByteBuffer;
import java.io.*;

// One AAC stream per final mux. No encoder resets on video segment boundaries.
final class TimelineAudio {
 final MediaMuxer mux;
 final int n;
 final FrameClock clock;byte[] pcm=new byte[0];
 int audioTrack;
 TimelineAudio(MediaMuxer mux,int frames,FrameClock timing){this.mux=mux;n=frames;clock=timing;}
 static void check(boolean ok){if(!ok)throw new IllegalStateException("Audio timeline");}
 void frame(File cache,int index)throws IOException{
  check(samples==clock.samples(index));
  if(pcm.length!=clock.bytes(index))pcm=new byte[clock.bytes(index)];
  try(RandomAccessFile f=new RandomAccessFile(cache,"r")){
   long offset=f.length()-pcm.length;
   if(offset<2)throw new IOException("Missing PCM");
   f.seek(offset);f.readFully(pcm);
  }
  putPCM(pcm);
 }
 void finish(){
  check(samples==clock.samples(n));
  // Some codecs only output the last partial AAC block with extra look-ahead.
  // The counter in pullAudio prevents any padding packets entering the MP4.
  // Flush delayed encoders before EOS. Only real timeline packets pass pullAudio.
  long required=(clock.samples(n)+1023)/1024;
  byte[] silence=new byte[4096];
  for(int i=0;i<6 && blocks<required;i++)putPCM(silence);
  putPCM(null);
  android.util.Log.i("FlowExport","AAC blocks="+blocks+" expected="+required);
  check(blocks==required);
  ai.set(0,0,clock.us(n),MediaCodec.BUFFER_FLAG_END_OF_STREAM);
  mux.writeSampleData(audioTrack,ByteBuffer.allocateDirect(1),ai);
 }
 void close(){
  if(aac!=null)try{aac.release();}catch(Exception ignored){}finally{aac=null;}
 }
 MediaCodec aac;
 long samples,blocks;
 int discard;
 final MediaCodec.BufferInfo ai=new MediaCodec.BufferInfo();
 void startAudio()throws Exception{
  samples=blocks=0;discard=1;
  MediaFormat f=MediaFormat.createAudioFormat("audio/mp4a-latm",48000,2);
  f.setInteger(MediaFormat.KEY_BIT_RATE,160000);f.setInteger(MediaFormat.KEY_AAC_PROFILE,MediaCodecInfo.CodecProfileLevel.AACObjectLC);
  f.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE,8192);
  aac=MediaCodec.createEncoderByType("audio/mp4a-latm");aac.configure(f,null,null,MediaCodec.CONFIGURE_FLAG_ENCODE);aac.start();
  MediaFormat track=MediaFormat.createAudioFormat("audio/mp4a-latm",48000,2);
  track.setByteBuffer("csd-0",ByteBuffer.wrap(new byte[]{0x11,(byte)0x90}));
  audioTrack=mux.addTrack(track);
 }
 void pullAudio(boolean eos){
  long until=System.nanoTime()+10000000000L;
  while(true){
   int k=aac.dequeueOutputBuffer(ai,eos?5000:0);
   if(k==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){
    MediaFormat actual=aac.getOutputFormat();
    int delay=actual.getInteger(MediaFormat.KEY_ENCODER_DELAY,1024);
    // The Android reference AAC-LC encoder has two 1024-sample priming
    // packets on API 31. Its output format may omit KEY_ENCODER_DELAY.
    // Limit the measured fallback to this implementation and format.
    if(!actual.containsKey(MediaFormat.KEY_ENCODER_DELAY)
       && "c2.android.aac.encoder".equals(aac.getName()))delay=2048;
    android.util.Log.i("FlowExport","AAC "+aac.getName()+" delay="+delay+
      " reported="+actual.containsKey(MediaFormat.KEY_ENCODER_DELAY));
    if(delay>0&&delay%1024==0)discard=delay/1024;
    continue;
   }
   if(k<0){if(k==MediaCodec.INFO_TRY_AGAIN_LATER&&!eos)return;check(System.nanoTime()<until);continue;}
   boolean end=(ai.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;
   try{
    if(ai.size>0&&(ai.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG)==0){
     if(discard>0)discard--;
     else if(blocks*1024L<clock.samples(n)){
      ByteBuffer b=aac.getOutputBuffer(k);b.position(ai.offset);b.limit(ai.offset+ai.size);
      ai.presentationTimeUs=blocks*1024000000L/48000;blocks++;
      ai.flags &= ~MediaCodec.BUFFER_FLAG_END_OF_STREAM;
      mux.writeSampleData(audioTrack,b,ai);
     }
    }
   }finally{aac.releaseOutputBuffer(k,false);}
   if(end)return;
  }
 }
 void putPCM(byte[] pcm){
  int off=0;long start=System.nanoTime();
  do{
   check(System.nanoTime()-start<10000000000L);
   pullAudio(false);int i=aac.dequeueInputBuffer(5000);if(i<0)continue;
   ByteBuffer b=aac.getInputBuffer(i);b.clear();int size=pcm==null?0:Math.min(b.remaining()/4*4,pcm.length-off);
   if(size>0)b.put(pcm,off,size);
   aac.queueInputBuffer(i,0,size,samples*1000000L/48000,pcm==null?MediaCodec.BUFFER_FLAG_END_OF_STREAM:0);
   samples+=size/4;off+=size;
   if(pcm==null||off==pcm.length)break;
  }while(true);
  pullAudio(pcm==null);
 }
}
