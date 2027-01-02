package studio.lukris.camera;
public class ClockTest {
 public static void main(String[] args){
  for(int rate:new int[]{24,25,30,48,50,60,90,120}){
   FrameClock c=new FrameClock(rate);long bytes=0;
   for(int f=0;f<3600*rate;f++){
    if(c.us(f+1)<=c.us(f)||Math.abs(c.us(f)*rate-f*1000000L)*2>rate)throw new AssertionError();
    bytes+=c.bytes(f);
   }
   if(bytes!=3600L*48000*4||c.us(3600*rate)!=3600000000L)throw new AssertionError();
   System.out.println(rate+" fps timing OK");
  }
 }
}
