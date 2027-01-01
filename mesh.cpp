// Port of INPG-PKJ02-038-ARIPIN/stabil-videos core/stabil.py, commit 7299470 (GPL-3.0).
// Use decoder luma directly. Store normalized mesh offsets for non-destructive rendering.
#include <opencv2/core.hpp>
#include <opencv2/imgproc.hpp>
#include <opencv2/calib3d.hpp>
#include <opencv2/video/tracking.hpp>
#include <vector>
#include <algorithm>
#include <cmath>
#include <fstream>
#include <stdexcept>
using namespace cv;
using namespace std;
static float med(vector<float>& v){
 sort(v.begin(),v.end());return (v[v.size()/2]+v[(v.size()-1)/2])*.5f;
}
static Mat smooth(const Mat& path,double sigma,double blur){
 int n=path.rows,pad=min(n-1,int(4*sigma));
 Mat ext;copyMakeBorder(path,ext,pad,pad,0,0,BORDER_REFLECT_101);
 for(int i=0;i<pad;i++){
  addWeighted(path.row(0),2,ext.row(i),-1,0,ext.row(i));
  addWeighted(path.row(n-1),2,ext.row(ext.rows-1-i),-1,0,ext.row(ext.rows-1-i));
 }
 Mat one=Mat::ones(1,1,CV_32F);sepFilter2D(ext,ext,-1,one,getGaussianKernel(2*int(4*sigma+.5)+1,sigma,CV_32F),Point(-1,-1),0,BORDER_REFLECT);
 Mat corr=ext.rowRange(pad,pad+n)-path;
 sepFilter2D(corr,corr,-1,one,getGaussianKernel(2*int(4*blur+.5)+1,blur,CV_32F),Point(-1,-1),0,BORDER_REFLECT);
 return corr;
}
struct Mesh{
 int cols,rows,w,h,pass=0,count=0;
 float sigma;Mat prev,grid,path,total,mx,my;
 vector<float> times;
 vector<int> cuts;
 vector<Mat> previousPyramid;Mat baseMap;
 Mesh(int W,int H,double fps):cols(H>=W?9:15),rows(H>=W?15:9),sigma(22*fps/30){
  double s=min(1.,720./min(W,H));w=round(W*s);h=round(H*s);
  if(w<16||h<16||w>8192||h>8192)throw runtime_error("size");
  grid.create(rows,cols,CV_32FC2);
  for(int y=0;y<rows;y++)for(int x=0;x<cols;x++)grid.at<Point2f>(y,x)={float(x)*(w-1)/(cols-1),float(y)*(h-1)/(rows-1)};
  mx.create(h,w,CV_32F);my.create(h,w,CV_32F);
  for(int y=0;y<h;y++)for(int x=0;x<w;x++){mx.at<float>(y,x)=(x-w*.5f)/1.18f+w*.5f;my.at<float>(y,x)=(y-h*.5f)/1.18f+h*.5f;}
  Mat maps[]={mx,my};merge(maps,2,baseMap);
 }
 Mat warp(const Mat& g,int frame){
  Mat field,d,output;resize(total.row(frame).reshape(2,rows),field,g.size(),0,0,INTER_CUBIC);
  remap(field,d,mx,my,INTER_LINEAR,BORDER_REPLICATE);
  Mat base=baseMap-d;
  remap(g,output,base,noArray(),INTER_CUBIC,BORDER_REFLECT);return output;
 }
 Mat motion(const Mat& g){
  Mat zero=Mat::zeros(grid.size(),CV_32FC2);
  if(prev.empty())return zero;
  vector<Point2f> p,q,b,pts;
  int sy=h/8,sx=w/5;
  for(int y=0;y+sy<=h;y+=sy)for(int x=0;x+sx<=w;x+=sx){
   goodFeaturesToTrack(prev(Rect(x,y,sx,sy)),pts,30,.01,8);
   for(auto a:pts)p.push_back(a+Point2f(x,y));
  }
  if(p.size()<8){cuts.push_back(count);previousPyramid.clear();return zero;}
  vector<uchar> ok,back;vector<float> err;
  // Reuse gradients in both directions and retain this frame for the next pair.
  vector<Mat> current;
  if(previousPyramid.empty())buildOpticalFlowPyramid(prev,previousPyramid,Size(21,21),3);
  buildOpticalFlowPyramid(g,current,Size(21,21),3);
  calcOpticalFlowPyrLK(previousPyramid,current,p,q,ok,err,Size(21,21),3);
  b=p; // Verify the round trip near the known source point.
  calcOpticalFlowPyrLK(current,previousPyramid,q,b,back,err,Size(21,21),1,TermCriteria(TermCriteria::COUNT|TermCriteria::EPS,20,.01),OPTFLOW_USE_INITIAL_FLOW);
  previousPyramid.swap(current);
  vector<Point2f> a,z,pr;
  for(size_t j=0;j<p.size();j++)if(ok[j]&&back[j]&&q[j].x>=0&&q[j].y>=0&&q[j].x<w&&q[j].y<h&&norm(b[j]-p[j])<.6){a.push_back(p[j]);z.push_back(q[j]);}
  // Do not propagate smoothing across a loss of correspondence.
  if(a.size()<8||a.size()*10<p.size()){cuts.push_back(count);return zero;}
  Mat hom=findHomography(a,z,RANSAC,3.);
  if(hom.empty()||!checkRange(hom))return zero;
  perspectiveTransform(a,pr,hom);
  Mat base,local=zero.clone();perspectiveTransform(grid,base,hom);base-=grid;
  vector<int> inliers;
  for(int j=0;j<int(a.size());j++)if(norm(z[j]-pr[j])<6)inliers.push_back(j);
  // A poorly supported perspective fit can bend the entire picture on a cut.
  if(inliers.size()<8||inliers.size()*4<a.size()){cuts.push_back(count);return zero;}
  // Require spatial support before extrapolating a perspective warp.
  unsigned coverage=0;
  for(int j:inliers)coverage|=1u<<(int(a[j].x>=w*.5)+2*int(a[j].y>=h*.5));
  if(__builtin_popcount(coverage)<3)return zero;
  vector<pair<float,int>> near;vector<float> u,v;near.reserve(inliers.size());
  for(int i=0;i<rows*cols;i++){
   Point2f orig=grid.ptr<Point2f>()[i],&delta=base.ptr<Point2f>()[i];
   if(!(norm(delta)<max(w,h)*.4))return zero;
   near.clear();
   for(int j:inliers){
    Point2f r=a[j]-orig;float d=r.dot(r);if(d<260*260)near.emplace_back(d,j);
   }
   if(near.size()<6)continue;
   if(near.size()>40){nth_element(near.begin(),near.begin()+40,near.end());near.resize(40);}
   u.clear();v.clear();for(auto it:near){Point2f d=z[it.second]-pr[it.second];u.push_back(d.x);v.push_back(d.y);}
   local.ptr<Point2f>()[i]={med(u),med(v)};
  }
  Mat sep[2];split(local,sep);for(auto& ch:sep)medianBlur(ch,ch,3);merge(sep,2,local);return base+local;
 }
 void push(Mat raw,float t){
  Mat g;if(raw.size()!=Size(w,h))resize(raw,g,Size(w,h),0,0,INTER_AREA);else g=raw.clone();
  if(pass){if(count>=total.rows)throw runtime_error("frame");g=warp(g,count);}
  else times.push_back(t);
  Mat step=motion(g).reshape(2,1);
  if(count)step+=path.row(count-1);
  path.push_back(step);prev=g;count++;
 }
 void finish(){
  if(count<3||(pass&&count!=total.rows))throw runtime_error("incomplete");
  Mat corr=Mat::zeros(path.size(),path.type());
  int start=0;
  cuts.push_back(count);
  for(int end:cuts){
   if(end-start>=3)smooth(path.rowRange(start,end),sigma,pass?.5:.6).copyTo(corr.rowRange(start,end));
   start=end;
  }
  cuts.clear();
  if(pass)total+=corr/1.18f;else total=corr;
  pass++;previousPyramid.clear();prev.release();path.release();count=0;
 }
 void write(const string& dest,int rotation){
  ofstream f(dest,ios::binary);int header[]={cols,rows,total.rows,rotation};
  f.write((char*)header,16);
  for(int i=0;i<total.rows;i++){
   f.write((char*)&times[i],4);
   for(int j=0;j<cols*rows;j++){
    auto d=total.at<Point2f>(i,j);float xy[]={d.x/w,d.y/h};
    f.write((char*)xy,8);
   }
  }
  f.close();if(!f)throw runtime_error("write");
 }
};
#ifdef __ANDROID__
#include <jni.h>
#define API(name) extern "C" JNIEXPORT
API(create) jlong JNICALL Java_studio_lukris_camera_Stabilizer_create(JNIEnv*,jclass,jint w,jint h,jdouble fps){
 try{setNumThreads(2);return (jlong)new Mesh(w,h,fps);}catch(...){return 0;}
}
API(push) jboolean JNICALL Java_studio_lukris_camera_Stabilizer_push(JNIEnv*e,jclass,jlong ptr,jbyteArray bytes,jint w,jint h,jfloat t){
 if(!ptr||w<=0||h<=0||int64_t(w)*h!=e->GetArrayLength(bytes))return false;
 auto data=e->GetByteArrayElements(bytes,nullptr);if(!data)return false;
 bool ok=true;try{((Mesh*)ptr)->push(Mat(h,w,CV_8U,data),t);}catch(...){ok=false;}
 e->ReleaseByteArrayElements(bytes,data,JNI_ABORT);return ok;
}
API(finish) jboolean JNICALL Java_studio_lukris_camera_Stabilizer_finish(JNIEnv*e,jclass,jlong ptr,jstring dest,jint rot){
 try{auto m=(Mesh*)ptr;m->finish();if(dest){auto str=e->GetStringUTFChars(dest,nullptr);string path(str);e->ReleaseStringUTFChars(dest,str);m->write(path,rot);}return true;}catch(...){return false;}
}
API(drop) void JNICALL Java_studio_lukris_camera_Stabilizer_drop(JNIEnv*,jclass,jlong ptr){delete (Mesh*)ptr;}
#else
int main(int argc,char** argv){
 setNumThreads(2);int w=atoi(argv[1]),h=atoi(argv[2]);Mesh mesh(w,h,30);Mat g(h,w,CV_8U);
 for(int p=0;p<2;p++){ifstream f(argv[3],ios::binary);int i=0;while(f.read((char*)g.data,w*h))mesh.push(g,i++/30.f);mesh.finish();}
 mesh.write(argv[4],0);
}
#endif
