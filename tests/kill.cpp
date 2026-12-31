#define main demo
#include "../engine.cpp"
#undef main
#include <fstream>
#include <signal.h>
#include <unistd.h>
#include <cassert>
int main(int argc,char**argv){
 int n=atoi(argv[1]),cut=atoi(argv[2]),start=0;
 string dir=argv[3];bool two=n>500;
 Tracker t(360,640,two?.42:.61,two?.435:.33);t.extended=two;
 ifstream src(argv[4],ios::binary);
 auto image=[&](int i){vector<unsigned char> pixels(360*640);src.seekg(long(i)*pixels.size());src.read((char*)pixels.data(),pixels.size());assert(src);Image a(360,640);copy(pixels.begin(),pixels.end(),a.d.begin());return a;};
 ifstream state(dir+".state",ios::binary);
 if(state){int prev;state.read((char*)&prev,4);vector<uint8_t> s((istreambuf_iterator<char>(state)),{});assert(loadTrack(t,s));t.last=makeP(image(prev));start=prev+1;}
 ofstream out(dir+".bin",ios::binary|(start?ios::app:ios::trunc));
 fprintf(stderr,"PID %d start %d\n",getpid(),start);
 for(int i=start;i<n;i++){
  if(i%2&&i!=n-1)continue;
  auto o=t.run(image(i),i,(((i+1)/2)%((n+4799)/4800))==0);
  int len=o.size()*4;out.write((char*)&len,4);out.write((char*)o.data(),len);out.flush();
  if(cut>0){auto s=saveTrack(t);ofstream file(dir+".tmp",ios::binary);file.write((char*)&i,4);file.write((char*)s.data(),s.size());file.close();rename((dir+".tmp").c_str(),(dir+".state").c_str());}
  if(i==cut)kill(getpid(),SIGKILL);
 }
}
