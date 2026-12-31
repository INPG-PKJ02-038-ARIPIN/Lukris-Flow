package studio.lukris.camera;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
public class Restart{
 public static void main(String[] args)throws Exception{
  File journal=new File(args[0]+".journal");
  ByteBuffer input=ByteBuffer.wrap(Files.readAllBytes(Paths.get(args[0]+".bin"))).order(ByteOrder.LITTLE_ENDIAN);
  byte[] full=Files.readAllBytes(Paths.get(args[0]+".state"));
  int cut=ByteBuffer.wrap(full).order(ByteOrder.LITTLE_ENDIAN).getInt();
  byte[] state=Arrays.copyOfRange(full,4,full.length);
  try(Journal j=new Journal(journal)){
   j.replay(payload->{
    byte[] expected=new byte[input.getInt()];input.get(expected);
    if(!Arrays.equals(payload,expected))throw new IOException("packet");
   });
   if(j.count>0&&(!Arrays.equals(state,j.state)||j.last!=cut))throw new IOException("state");
   System.out.println("Recovered "+j.count+" samples ending at "+j.last);
   while(input.hasRemaining()){
    byte[] row=new byte[input.getInt()];input.get(row);
    int frame=(int)ByteBuffer.wrap(row).order(ByteOrder.LITTLE_ENDIAN).getFloat();
    j.save(frame,0,frame*1000000L/30,row,state);
    if(frame==cut)Runtime.getRuntime().halt(77);
   }
   System.out.println("Complete "+j.count);
  }
 }
}
