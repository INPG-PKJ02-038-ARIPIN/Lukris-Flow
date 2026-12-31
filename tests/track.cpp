#define main demo
#include "../engine.cpp"
#undef main
#include <cassert>
int main(int argc,char**argv){
 int n=atoi(argv[1]);Tracker a(360,640,.61,.33),b=a;a.extended=b.extended=n>1800;
 vector<uint8_t>d(360*640);
 for(int i=0;i<n;i++){
  assert(fread(d.data(),1,d.size(),stdin)==d.size());
  if(i%2&&i!=n-1)continue;
  Image pic(360,640);copy(d.begin(),d.end(),pic.d.begin());
  auto left=a.run(Image(pic),i,true),right=b.run(Image(pic),i,true);
  assert(left==right);
  if(i%250==248||i==0){
   auto state=saveTrack(b);b=Tracker(360,640,.61,.33);b.extended=n>1800;
   assert(loadTrack(b,state));b.last=makeP(move(pic));state.pop_back();assert(!loadTrack(b,state));
   printf("resume %d\n",i);
  }
 }
 printf("identical %d\n",n);
}
