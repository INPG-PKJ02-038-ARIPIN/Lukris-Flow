package studio.lukris.camera;

// Count from the origin. At 90 fps, PCM alternates 533/534 sample frames.
final class FrameClock {
 final int fps;
 FrameClock(int fps){
  if(fps!=24&&fps!=25&&fps!=30&&fps!=48&&fps!=50&&fps!=60&&fps!=90&&fps!=120)
   throw new IllegalArgumentException("Unsupported frame rate");
  this.fps=fps;
 }
 long us(int i){return (i*1000000L+fps/2)/fps;}
 long samples(int i){return i*48000L/fps;}
 int bytes(int i){return (int)(samples(i+1)-samples(i))*4;}
}
