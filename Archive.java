package studio.lukris.camera;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
final class Archive {
 static boolean valid(String k){return k.matches("card|staging|draft|job|scan|format|[mai][0-9a-z]{1,60}|[frs][0-9]{1,10}|[ct][0-9a-z]{1,60}");}
 static void write(File root,Set<String> needed,OutputStream out)throws IOException{
  write(root,needed,out,null);
 }
 static void write(File root,Set<String> needed,OutputStream out,byte[] draft)throws IOException{
  try(ZipOutputStream z=new ZipOutputStream(new BufferedOutputStream(out))){
   z.setLevel(0);
   if(draft!=null){
    z.putNextEntry(new ZipEntry("draft"));z.write(draft);z.closeEntry();
   }
   for(String name:needed){if(!valid(name))throw new IOException();z.putNextEntry(new ZipEntry(name));Files.copy(new File(root,name).toPath(),z);z.closeEntry();}
   z.putNextEntry(new ZipEntry("complete"));z.write(6);z.closeEntry();
  }
 }

 static void read(File next,InputStream src)throws IOException{
  boolean ok=false;
  try(ZipInputStream z=new ZipInputStream(new BufferedInputStream(src))){
   byte[] b=new byte[262144];int count=0;
   for(ZipEntry e;(e=z.getNextEntry())!=null;){
    String k=e.getName();
    if(k.equals("complete")){if(z.read()!=6||z.read()!=-1)throw new IOException();ok=true;break;}
    File f=new File(next,k);
    if(!valid(k)||f.exists()||++count>1500000)throw new IOException();
    try(FileOutputStream out=new FileOutputStream(f)){
     for(int n;(n=z.read(b))!=-1;){if(next.getUsableSpace()<32000000)throw new IOException();out.write(b,0,n);}
    }
   }

   if(!ok)throw new IOException("Incomplete package");
  }
 }
}
