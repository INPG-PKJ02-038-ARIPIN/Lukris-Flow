package studio.lukris.camera;
import java.io.*;
class Crash{
 public static void main(String[]args)throws Exception{
  File f=File.createTempFile("log","test");byte[] p=new byte[200],s=new byte[500];
  try(Journal j=new Journal(f)){for(int i=0;i<100;i++)j.save(i*2,5000,5000+i*66667,p,s);}
  try(RandomAccessFile r=new RandomAccessFile(f,"rw")){r.setLength(r.length()-50);}
  try(Journal j=new Journal(f)){j.replay(x->{});if(j.count!=99||j.last!=196)throw new Error();j.save(198,j.first,j.pts+66667,p,s);}
  try(Journal j=new Journal(f)){j.replay(x->{});if(j.count!=100||j.last!=198)throw new Error();}
  f.delete();System.out.println("100 samples recovered");
 }
}
