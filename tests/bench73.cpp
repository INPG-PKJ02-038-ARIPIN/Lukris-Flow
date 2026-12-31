#define main demo
#include "../engine.cpp"
#undef main
#include <chrono>
int main(int argc,char**argv){
 int n=atoi(argv[1]);Tracker a(360,640,n==478?.61:.42,n==478?.33:.435);a.extended=n>1800;
 vector<uint8_t>d(360*640);auto start=chrono::steady_clock::now();
 for(int i=0;i<n;i++){
  if(fread(d.data(),1,d.size(),stdin)!=d.size())return 1;
  if(i%2&&i!=n-1)continue;
  Image pic(360,640);copy(d.begin(),d.end(),pic.d.begin());
  auto row=a.run(move(pic),i,true);int count=row.size();fwrite(&count,4,1,stdout);fwrite(row.data(),4,count,stdout);
 }
 fprintf(stderr,"%d %.3f\n",n,chrono::duration<double>(chrono::steady_clock::now()-start).count());
}
