package studio.lukris.camera;
import java.io.*;
import java.util.zip.CRC32;
final class Journal implements Closeable {
 final RandomAccessFile log;
 int count,last=-2;
 long first=Long.MIN_VALUE,pts=-1;
 byte[] state;
 interface Receiver { void accept(byte[] data)throws Exception; }
 Journal(File path)throws IOException{log=new RandomAccessFile(path,"rw");}
 void replay(Receiver receiver)throws Exception{
  long good=0;
  log.seek(0);
  while(log.length()-good>=8){
   int n=log.readInt(),crc=log.readInt();
   if(n<28||n>65536||n>log.length()-log.getFilePointer())break;
   byte[] b=new byte[n];log.readFully(b);
   CRC32 c=new CRC32();c.update(b);if((int)c.getValue()!=crc)break;
   DataInputStream in=new DataInputStream(new ByteArrayInputStream(b));
   int frame=in.readInt();long start=in.readLong(),at=in.readLong();int bytes=in.readInt();
   if(frame<=last||bytes<36||bytes>n-24||bytes%4!=0)break;
   byte[] packet=new byte[bytes];in.readFully(packet);
   state=new byte[in.available()];in.readFully(state);
   receiver.accept(packet);last=frame;first=start;pts=at;count++;good=log.getFilePointer();
  }
  if(log.length()!=good)log.setLength(good);
  log.seek(good);
 }
 void save(int frame,long start,long at,byte[] packet,byte[] next)throws IOException{
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);
  out.writeInt(frame);out.writeLong(start);out.writeLong(at);out.writeInt(packet.length);out.write(packet);out.write(next);
  byte[] b=bytes.toByteArray();CRC32 crc=new CRC32();crc.update(b);
  log.writeInt(b.length);log.writeInt((int)crc.getValue());log.write(b);
  if((++count%12)==0)log.getFD().sync();
 }
 public void close()throws IOException{log.close();}
}
