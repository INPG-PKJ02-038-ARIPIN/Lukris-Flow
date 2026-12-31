#include "whisper.h"
#include <vector>
#include <string>
#include <cmath>
#include <stdexcept>
#include <sstream>
#include <fstream>
using namespace std;
static whisper_context* openModel(const char* file){
 auto opt=whisper_context_default_params();opt.use_gpu=false;
 return whisper_init_from_file_with_params(file,opt);
}
static string transcribe(whisper_context* model,const short* pcm,int n,const char* lang){
 vector<float> mono(n);double sum=0;
 for(int i=0;i<n;i++){mono[i]=pcm[i]/32768.f;sum+=mono[i]*mono[i];}
 if(!n||sum/n<1e-7)return "";
 auto p=whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
 p.language=lang;p.n_threads=3;p.greedy.best_of=1;p.translate=false;p.no_context=true;
 p.print_progress=p.print_realtime=p.print_timestamps=p.print_special=false;
 p.suppress_blank=true;p.suppress_nst=true;p.token_timestamps=true;p.split_on_word=true;p.max_len=36;p.temperature_inc=0;
 if(whisper_full(model,p,mono.data(),n))throw runtime_error("whisper");
 ostringstream out;
 for(int i=0;i<whisper_full_n_segments(model);i++){
  if(whisper_full_get_segment_no_speech_prob(model,i)>.72f)continue;
  string s=whisper_full_get_segment_text(model,i);
  for(auto &ch:s)if(ch=='\n'||ch=='\t'||ch=='\r')ch=' ';
  out<<whisper_full_get_segment_t0(model,i)<<'\t'<<whisper_full_get_segment_t1(model,i)<<'\t'<<s<<'\n';
 }
 return out.str();
}
#ifdef __ANDROID__
#include <jni.h>
#define API(name) Java_studio_lukris_camera_Speech_##name
extern "C" JNIEXPORT jlong JNICALL API(load)(JNIEnv*e,jclass,jstring path){
 const char *p=e->GetStringUTFChars(path,0);whisper_context *c=nullptr;
 try{c=openModel(p);}catch(...){}e->ReleaseStringUTFChars(path,p);return (jlong)c;
}
extern "C" JNIEXPORT void JNICALL API(drop)(JNIEnv*,jclass,jlong h){if(h)whisper_free((whisper_context*)h);}
extern "C" JNIEXPORT jbyteArray JNICALL API(run)(JNIEnv*e,jclass,jlong h,jbyteArray data,jint lang){
 try{
  vector<short> pcm(e->GetArrayLength(data)/2);
  e->GetByteArrayRegion(data,0,pcm.size()*2,(jbyte*)pcm.data());
  string s=transcribe((whisper_context*)h,pcm.data(),pcm.size(),lang==1?"id":lang==2?"en":"auto");
  auto b=e->NewByteArray(s.size());if(b)e->SetByteArrayRegion(b,0,s.size(),(jbyte*)s.data());return b;
 }catch(...){return nullptr;}
}
#else
#include <iostream>
int main(int argc,char**argv){
 auto c=openModel(argv[1]);if(!c)return 1;
 vector<short> a(480000);ifstream f(argv[2],ios::binary);f.read((char*)a.data(),960000);
 cout<<transcribe(c,a.data(),f.gcount()/2,argc>3?argv[3]:"auto");whisper_free(c);
}
#endif
