package studio.lukris.camera;
public class Clock {
 public static void main(String[] args){
  for(int fps:new int[]{24,25,30,48,50,60,90,120}){
   FrameClock c=new FrameClock(fps);long samples=0;
   for(int i=0;i<fps*7200;i++){
    if(samples!=c.samples(i)||c.us(i+1)<=c.us(i)||Math.abs(samples-c.us(i)*.048)>1.03)throw new AssertionError();
    samples+=c.bytes(i)/4;
   }
   if(samples!=7200L*48000)throw new AssertionError();
  }
  System.out.println("OK two hours at all rates");
 }
}
