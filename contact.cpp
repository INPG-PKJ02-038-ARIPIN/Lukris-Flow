// Refine the receding baseline against actual neighboring frame pairs.
#include <opencv2/core.hpp>
#include <opencv2/imgproc.hpp>
#include <opencv2/calib3d.hpp>
#include <opencv2/video/tracking.hpp>
#include <vector>
#include <cmath>
using namespace cv;
struct Contact {
 Mat last; Point2d p;
 Contact(double x,double y):p(x,y){}
 bool add(const Mat &g){
  if(last.empty()){last=g.clone();return true;}
  if(p.x<10||p.y<10||p.x>g.cols-10||p.y>g.rows-10)return false;
  Mat mask=Mat::zeros(g.size(),CV_8U);
  circle(mask,Point(int(p.x),int(p.y)),55,255,-1);
  std::vector<Point2f> a,b,u,v;
  goodFeaturesToTrack(last,a,55,.01,6,mask);
  if(a.size()<8)return false;
  std::vector<uchar> ok;std::vector<float> cost;
  calcOpticalFlowPyrLK(last,g,a,b,ok,cost,Size(23,23),2);
  for(int i=0;i<(int)a.size();++i)if(ok[i]){u.push_back(a[i]);v.push_back(b[i]);}
  if(u.size()<8)return false;
  Mat in;Mat A=estimateAffine2D(u,v,in,RANSAC,1.15);
  if(A.empty()||countNonZero(in)<8)return false;
  const double *m=A.ptr<double>();
  Point2d q(m[0]*p.x+m[1]*p.y+m[2],m[3]*p.x+m[4]*p.y+m[5]);
  double det=m[0]*m[4]-m[1]*m[3];
  if(!std::isfinite(q.x+q.y)||norm(q-p)>60||det<.6||det>1.6)return false;
  p=q;g.copyTo(last);return true;
 }
};
#ifdef __ANDROID__
#include <jni.h>
#define FN(k) Java_studio_lukris_camera_Detail_##k
extern "C" JNIEXPORT jlong JNICALL FN(start)(JNIEnv*,jclass,jdouble x,jdouble y){try{return (jlong)new Contact(x,y);}catch(...){return 0;}}
extern "C" JNIEXPORT void JNICALL FN(release)(JNIEnv*,jclass,jlong h){delete (Contact*)h;}
extern "C" JNIEXPORT jdoubleArray JNICALL FN(next)(JNIEnv* env,jclass,jlong h,jbyteArray gray,jint w,jint height,jint cw,jint ch,jint rotation){
 try{
  if(!h||env->GetArrayLength(gray)!=w*height)return nullptr;
  Mat raw(height,w,CV_8U),g;
  env->GetByteArrayRegion(gray,0,w*height,(jbyte*)raw.data);
  if(rotation)rotate(raw,raw,rotation==90?ROTATE_90_CLOCKWISE:rotation==180?ROTATE_180:ROTATE_90_COUNTERCLOCKWISE);
  resize(raw,g,Size(cw,ch),0,0,INTER_AREA);
  auto c=(Contact*)h;if(!c->add(g))return nullptr;
  jdouble values[]={c->p.x,c->p.y};auto out=env->NewDoubleArray(2);env->SetDoubleArrayRegion(out,0,2,values);return out;
 }catch(...){return nullptr;}
}
#else
#include <iostream>
#include <fstream>
int main(int argc,char**v){
 setNumThreads(1);std::ifstream f(v[1],std::ios::binary);int ref=atoi(v[2]);Contact c(atof(v[3]),atof(v[4]));Mat g(640,360,CV_8U);f.seekg(ref*360LL*640);
 for(int j=0;j<201&&f.read((char*)g.data,360*640)&&c.add(g);j++)std::cout<<c.p.x<<" "<<c.p.y<<"\n";
}
#endif
