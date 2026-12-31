package studio.lukris.camera;
import java.nio.file.*;
import java.io.*;
import java.util.*;
import java.util.zip.*;
public class Portable{
 public static void main(String[] args)throws Exception{
  File a=Files.createTempDirectory("first").toFile(),b=Files.createTempDirectory("second").toFile();
  Set<String> names=new HashSet<>(Arrays.asList("job","m1234","scan","f0","r0","tmode","s0","c0m1234","a983","t123"));
  for(String k:names)Files.write(new File(a,k).toPath(),k.getBytes());
  Files.copy(Paths.get(args[0]),new File(a,"m1234").toPath(),StandardCopyOption.REPLACE_EXISTING);
  ByteArrayOutputStream out=new ByteArrayOutputStream();
  Archive.write(a,names,out);byte[] data=out.toByteArray();Archive.read(b,new ByteArrayInputStream(data));
  for(String k:names)if(!Arrays.equals(Files.readAllBytes(new File(a,k).toPath()),Files.readAllBytes(new File(b,k).toPath())))throw new Error();
  System.out.println("10 items identical");
  try{Archive.read(Files.createTempDirectory("bad").toFile(),new ByteArrayInputStream(data,0,data.length/2));throw new Error();}catch(IOException expected){System.out.println("truncated rejected");}
  for(String bad:new String[]{"../x","/etc","a/b","..","a.txt","job.tmp","f-9"})if(Archive.valid(bad))throw new Error();
  System.out.println("invalid names rejected");
 }
}
