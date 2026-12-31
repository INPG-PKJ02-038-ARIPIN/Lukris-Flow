#include <algorithm>
#include <array>
#include <cmath>
#include <vector>
#include <cstdio>
#include <cstdint>
using namespace std;
struct Image{
 int w,h;vector<float>d;
 Image(int w,int h):w(w),h(h),d(w*h){}
 float at(float x,float y)const{
  int i=x,j=y;float a=x-i,b=y-j;const float*p=&d[j*w+i];
  return (1-b)*(p[0]+a*(p[1]-p[0]))+b*(p[w]+a*(p[w+1]-p[w]));
 }
};
using Pyramid=vector<Image>;
Pyramid makeP(Image&& im){
 Pyramid p;p.reserve(3);p.push_back(move(im));
 for(int l=1;l<3;l++){
  auto&a=p.back();p.emplace_back(a.w/2,a.h/2);auto&b=p.back();
  for(int y=0;y<b.h;y++)for(int x=0;x<b.w;x++){
   int j=2*y*a.w+2*x;b.d[y*b.w+x]=(a.d[j]+a.d[j+1]+a.d[j+a.w]+a.d[j+a.w+1])*.25f;
  }
 }return p;
}
struct Pt{float x,y;double X=0,Z=0;int id=0;float score=0;};
bool flow(const Pyramid&a,const Pyramid&b,const Pt&p,Pt&q,const Pt*seed=nullptr){
 float dx=seed?(seed->x-p.x)*.5f:0,dy=seed?(seed->y-p.y)*.5f:0;
 for(int l=seed?0:2;l>=0;l--){
  auto&I=a[l];auto&J=b[l];float x=p.x/(1<<l),y=p.y/(1<<l);dx*=2;dy*=2;
  auto safe=[&](float u,float v){return u>=6&&v>=6&&u<I.w-6&&v<I.h-6;};
  if(!safe(x,y)){if(!l)return false;continue;}
  // Four adjacent pixels per SIMD lane group, with a scalar ninth column.
  using Lane=float __attribute__((vector_size(16)));
  auto load=[](const float*src){Lane v;__builtin_memcpy(&v,src,16);return v;};
  auto sum=[](Lane q){return (q[0]+q[1])+(q[2]+q[3]);};
  float patch[121],tail[9],tx[9],ty[9],A=0,B=0,C=0;
  Lane t[18],gx[18],gy[18],aa{},bb{},cc{};
  int ix=x,iy=y;float ax=x-ix,ay=y-iy;
  for(int j=-5;j<=5;j++){
   auto u=&I.d[(iy+j)*I.w+ix-5];
   for(int n=0;n<11;n++)patch[(j+5)*11+n]=(1-ay)*((1-ax)*u[n]+ax*u[n+1])+ay*((1-ax)*u[n+I.w]+ax*u[n+I.w+1]);
  }
  for(int j=0;j<9;j++){
   auto src=patch+12+11*j;
   for(int k=0;k<2;k++,src+=4){
    int n=2*j+k;t[n]=load(src);
    Lane r=gx[n]=(load(src+1)-load(src-1))*.5f,s=gy[n]=(load(src+11)-load(src-11))*.5f;
    aa+=r*r;bb+=r*s;cc+=s*s;
   }
   tail[j]=*src;float r=tx[j]=(src[1]-src[-1])*.5f,s=ty[j]=(src[11]-src[-11])*.5f;
   A+=r*r;B+=r*s;C+=s*s;
  }
  A+=sum(aa);B+=sum(bb);C+=sum(cc);
  float det=A*C-B*B;if(det<1){if(!l)return false;continue;}
  for(int it=0;it<9;it++){
   float u=x+dx,v=y+dy;if(!safe(u,v)){if(!l)return false;break;}
   int i=u,j=v;float a=u-i,b=v-j,e=0,f=0,err=0;
   Lane ex{},ey{},errors{};
   for(int row=0;row<9;row++){
    auto src=&J.d[(j+row-4)*J.w+i-4];
    for(int k=0;k<2;k++,src+=4){
     int n=2*row+k;
     Lane z=t[n]-((1-b)*((1-a)*load(src)+a*load(src+1))+b*((1-a)*load(src+J.w)+a*load(src+J.w+1)));
     ex+=z*gx[n];ey+=z*gy[n];if(!l)errors+=z<0?-z:z;
    }
    float z=tail[row]-((1-b)*((1-a)*src[0]+a*src[1])+b*((1-a)*src[J.w]+a*src[J.w+1]));
    e+=z*tx[row];f+=z*ty[row];err+=abs(z);
   }
   e+=sum(ex);f+=sum(ey);
   float h=(C*e-B*f)/det,k=(A*f-B*e)/det;dx+=h;dy+=k;
   if(h*h+k*k<.0001f||it==8){if(!l&&err+sum(errors)>81*20)return false;break;}
  }
 }q=p;q.x+=dx;q.y+=dy;return q.x>5&&q.y>5&&q.x<a[0].w-5&&q.y<a[0].h-5;
}
using V=array<double,6>;
struct Rot{
 double m[9];
 Rot(V v){
  double x=v[0],y=v[1],z=v[2],r=sqrt(x*x+y*y+z*z),c=cos(r),s=r<1e-9?1:sin(r)/r,k=r<1e-9?.5:(1-c)/(r*r);
  double a[]={c+x*x*k,x*y*k-z*s,x*z*k+y*s,y*x*k+z*s,c+y*y*k,y*z*k-x*s,z*x*k-y*s,z*y*k+x*s,c+z*z*k};copy(a,a+9,m);
 }
};
double median(vector<double> v){if(v.empty())return 0;auto p=v.begin()+v.size()/2;nth_element(v.begin(),p,v.end());return *p;}
struct Tracker{
 int w,h,id=0;double F,hx,hy,h0,x0;bool extended=false;V v{},prev{};Pyramid last;vector<Pt> pts,far,scene;
 Tracker(int w,int h,double x,double y):w(w),h(h),F(max(w,h)*.75),hx(x*w),hy(y*h){
  h0=hy;x0=hx;v[0]=atan((h*.5-hy)/F);v[1]=atan((hx-w*.5)/F);prev=v;
 }
 void fill(const Image&I){
  vector<Pt> cand;cand.reserve((w/12+1)*(h/12+1));auto&d=I.d;
  for(int y=6;y<h-6;y+=12)for(int x=6;x<w-6;x+=12){
   Pt best{};for(int j=y;j<min(y+12,h-6);j+=2)for(int i=x;i<min(x+12,w-6);i+=2){
    float a=0,b=0,c=0;
    for(int t=-1;t<=1;t++)for(int u=-1;u<=1;u++){
     int m=(j+t)*w+i+u;float r=d[m+1]-d[m-1],s=d[m+w]-d[m-w];a+=r*r;b+=r*s;c+=s*s;
    }
    float f=(a*c-b*b)/(a+c+1);if(f>best.score){best.x=i;best.y=j;best.score=f;}
   }if(best.score>110)cand.push_back(best);
  }
  sort(cand.begin(),cand.end(),[](Pt a,Pt b){return a.score>b.score;});
  Rot R(v);auto m=R.m;far.clear();
  // Additional non-ground observations. Never use them in the road pose fit.
  bool used[10][10]={};
  for(auto p:scene)used[int(p.y*10/h)][int(p.x*10/w)]=true;
  for(auto p:cand){
   if(scene.size()>=60)break;
   if(p.y>h*.83||used[int(p.y*10/h)][int(p.x*10/w)])continue;
   used[int(p.y*10/h)][int(p.x*10/w)]=true;
   p.id=-(++id);scene.push_back(p);
  }
  // Only examine nearby occupied cells. Keep the original candidate ordering.
  const int stride=w/10+3;
  vector<int> head(stride*(h/10+3),-1),next;next.reserve(330);
  auto cell=[&](Pt p){return (1+int(p.y)/10)*stride+1+int(p.x)/10;};
  auto insert=[&](Pt p){int c=cell(p);next.push_back(head[c]);head[c]=int(next.size())-1;};
  for(auto p:pts)insert(p);
  for(auto p:cand){
   if(far.size()==32&&pts.size()>=330)break;
   if(far.size()<32&&abs(p.x-hx)<w*.24&&abs(p.y-hy)<h*.065)far.push_back(p);
   if(pts.size()>=330||p.y<hy+h*(extended?.11:.075))continue;
   bool ok=true;
   for(int y=-1;y<=1&&ok;y++)for(int x=-1;x<=1&&ok;x++)
    for(int j=head[cell(p)+y*stride+x];j>=0;j=next[j])
     if(abs(p.x-pts[j].x)<10&&abs(p.y-pts[j].y)<10){ok=false;break;}
   if(!ok)continue;
   double a=(p.x-w*.5)/F,b=(p.y-h*.5)/F,D=a*m[1]+b*m[4]+m[7],r=(1.5-v[4])/D;
   if(!(r>0&&r<16))continue;
   p.X=v[3]+r*(a*m[0]+b*m[3]+m[6]);p.Z=v[5]+r*(a*m[2]+b*m[5]+m[8]);p.id=++id;insert(p);pts.push_back(p);
  }
 }
 array<double,2> residual(const Pt&p,const V&u,const Rot&R){
  auto m=R.m;double a=p.X-u[3],b=1.5-u[4],c=p.Z-u[5],k=F/max(.1,m[6]*a+m[7]*b+m[8]*c);
  return {k*(m[0]*a+m[1]*b+m[2]*c)+w*.5-p.x,k*(m[3]*a+m[4]*b+m[5]*c)+h*.5-p.y};
 }
 void fit(V prior){
  double sigma[]={.035,.035,.025,.16,.14,.22};if(extended){sigma[0]=.003;sigma[1]=.005;sigma[2]=.004;sigma[4]=.004;}
  for(int it=0;it<6;it++){
   double H[6][7]={};Rot R(v);vector<Rot> rs;rs.reserve(3);V test[3];
   for(int i=0;i<3;i++){test[i]=v;test[i][i]+=1e-6;rs.emplace_back(test[i]);}
   for(auto&p:pts){
    auto r=residual(p,v,R);double wt=1/(1+(r[0]*r[0]+r[1]*r[1])/6.25),J[6][2];
    for(int i=0;i<3;i++){auto z=residual(p,test[i],rs[i]);for(int d=0;d<2;d++)J[i][d]=(z[d]-r[d])*1e6;}
    // Analytic camera translation Jacobian.
    auto m=R.m;
    double depth=m[6]*(p.X-v[3])+m[7]*(1.5-v[4])+m[8]*(p.Z-v[5]);
    double inv=1/max(.1,depth);
    for(int i=0;i<3;i++){
     double dz=depth>.1?m[6+i]:0;
     J[i+3][0]=inv*((p.x+r[0]-w*.5)*dz-F*m[i]);
     J[i+3][1]=inv*((p.y+r[1]-h*.5)*dz-F*m[3+i]);
    }
    for(int i=0;i<6;i++){
     for(int j=i;j<6;j++)H[i][j]+=wt*(J[i][0]*J[j][0]+J[i][1]*J[j][1]);
     H[i][6]-=wt*(J[i][0]*r[0]+J[i][1]*r[1]);
    }
   }
   for(int i=1;i<6;i++)for(int j=0;j<i;j++)H[i][j]=H[j][i];
   for(int i=0;i<6;i++){double t=pts.size()/(25*sigma[i]*sigma[i]);H[i][i]+=t;H[i][6]+=t*(prior[i]-v[i]);}
   for(int i=0;i<6;i++){
    double t=H[i][i];for(int j=i;j<7;j++)H[i][j]/=t;
    for(int k=0;k<6;k++)if(i!=k){double z=H[k][i];for(int j=i;j<7;j++)H[k][j]-=z*H[i][j];}
   }
   double mag=0;for(int i=0;i<6;i++){double z=clamp(H[i][6],-.12,.12);v[i]+=z;mag+=z*z;}if(mag<1e-9)break;
  }
 }
 vector<float> run(Image&& img,int frame,bool save){
  vector<Pt> movedFar;movedFar.reserve(far.size());Pyramid now=makeP(move(img));double error=0;int good=0;
  if(!last.empty()){
   vector<double> dx,dy;Pt q{},r{};
   for(auto&p:far)if(flow(last,now,p,q)){movedFar.push_back(q);dx.push_back(q.x-p.x);dy.push_back(q.y-p.y);}
   if(dx.size()>6&&!extended){hx+=median(dx);hy+=median(dy);}else if(dx.size()>6){hx=x0+.92*(hx-x0)+median(dx);hy=h0+.92*(hy-h0)+median(dy);}
   vector<Pt> keep;keep.reserve(pts.size());
   for(auto&p:pts)if(flow(last,now,p,q)&&flow(now,last,q,r,&p)&&hypot(r.x-p.x,r.y-p.y)<.55)keep.push_back(q);
   pts.swap(keep);
   size_t n=0;
   // Predict with previous displacement. Only restart the pyramid on loss.
   for(auto p:scene){
    Pt seed=p;seed.x+=p.X;seed.y+=p.Z;
    if(flow(last,now,p,q,&seed)||flow(last,now,p,q)){
     q.X=q.x-p.x;q.Z=q.y-p.y;scene[n++]=q;
    }
   }
   scene.resize(n);
   if(pts.size()>=10){
    V old=v,prior={atan((h*.5-hy)/F),atan((hx-w*.5)/F),extended?0:v[2],2*v[3]-prev[3],0,2*v[5]-prev[5]};
    fit(prior);Rot R(v);vector<double> e;e.reserve(pts.size());
    for(auto&p:pts){auto z=residual(p,v,R);e.push_back(hypot(z[0],z[1]));}
    double lim=clamp(2.4*median(e),1.45,8.0);keep.clear();
    for(size_t j=0;j<pts.size();j++)if(e[j]<=lim)keep.push_back(pts[j]);
    pts.swap(keep);good=pts.size();if(good>=8)fit(prior);else v=old;prev=old;
    R=Rot(v);e.clear();for(auto&p:pts){auto z=residual(p,v,R);e.push_back(hypot(z[0],z[1]));}error=median(e);
   }
  }
  if(extended&&frame>0&&frame%16<2){
   v[0]=clamp(v[0],atan((h*.5-hy)/F)-.03,atan((h*.5-hy)/F)+.03);
   v[1]=clamp(v[1],atan((hx-w*.5)/F)-.04,atan((hx-w*.5)/F)+.04);
   v[2]=clamp(v[2],-.035,.035);
   Rot rotation(v);auto m=rotation.m;
   vector<Pt> retained;
   for(auto p:pts){
    if(p.y<hy+h*.11)continue;
    double a=(p.x-w*.5)/F,b=(p.y-h*.5)/F,D=a*m[1]+b*m[4]+m[7],r=(1.5-v[4])/D;
    if(!(r>0&&r<16))continue;
    p.X=v[3]+r*(a*m[0]+b*m[3]+m[6]);p.Z=v[5]+r*(a*m[2]+b*m[5]+m[8]);retained.push_back(p);
   }
   pts.swap(retained);far.clear();
  }
  if(pts.size()<264||far.empty())fill(now[0]);else far.swap(movedFar);
  last=move(now);vector<float> result;result.reserve(9+(save?5*(pts.size()+scene.size()):0));result.insert(result.end(),{(float)frame,(float)error,(float)good});
  for(double z:v)result.push_back(z);
  if(save)for(auto&p:pts)result.insert(result.end(),{(float)p.X,(float)p.Z,(float)p.id,p.x,p.y});
  if(save)for(auto&p:scene){
   float y=last[0].at(p.x,p.y);
   result.insert(result.end(),{0.f,y,(float)p.id,p.x,p.y});
  }
  return result;
 }
};
#include <cstring>
// All supported Android ABIs use little-endian IEEE754. Never serialize pointers or padding.
vector<uint8_t> saveTrack(const Tracker&t){
 vector<uint8_t>b;b.reserve(160+32*(t.pts.size()+t.far.size()));
 auto add=[&](auto a){auto p=(uint8_t*)&a;b.insert(b.end(),p,p+sizeof a);};
 add(7301);add(t.w);add(t.h);add(t.id);add(t.hx);add(t.hy);
 for(double x:t.v)add(x);
 for(double x:t.prev)add(x);
 for(auto list:{&t.pts,&t.far,&t.scene}){
  add((int)list->size());
  for(auto p:*list){add(p.x);add(p.y);add(p.X);add(p.Z);add(p.id);add(p.score);}
 }
 return b;
}
bool loadTrack(Tracker&t,const vector<uint8_t>&b){
 size_t off=0;
 auto read=[&](auto&x){
  if(off+sizeof x>b.size())return false;
  memcpy(&x,b.data()+off,sizeof x);off+=sizeof x;return isfinite(double(x))&&abs(double(x))<1e10;
 };
 Tracker a=t;
 int ver,w,h;
 if(!read(ver)||(ver!=6001&&ver!=7301)||!read(w)||w!=t.w||!read(h)||h!=t.h||!read(a.id)||a.id<0||a.id>1000000000||!read(a.hx)||!read(a.hy))return false;
 for(auto&v:a.v)if(!read(v))return false;
 for(auto&v:a.prev)if(!read(v))return false;
 for(auto list:{&a.pts,&a.far,&a.scene}){
  if(list==&a.scene&&ver==6001)break;
  int n;if(!read(n)||n<0||n>330)return false;
  list->resize(n);
  for(auto&p:*list)if(!read(p.x)||!read(p.y)||!read(p.X)||!read(p.Z)||!read(p.id)||!read(p.score)||p.x<0||p.y<0||p.x>=w||p.y>=h)return false;
 }
 if(off!=b.size())return false;
 t=move(a);return true;
}

#ifndef __ANDROID__
int main(){Tracker t(360,640,.61,.33);t.extended=true;vector<uint8_t>d(360*640);
 for(int i=0;fread(d.data(),1,d.size(),stdin)==d.size();i++){if(i%2&&i!=477)continue;Image a(360,640);copy(d.begin(),d.end(),a.d.begin());auto o=t.run(move(a),i,true);int n=o.size();fwrite(&n,4,1,stdout);fwrite(o.data(),4,n,stdout);}return 0;
}
#endif
#ifdef __ANDROID__
#include <jni.h>
extern "C" JNIEXPORT jbyteArray JNICALL Java_studio_lukris_camera_Scan_snapshot(JNIEnv*e,jclass,jlong ptr){
 auto b=saveTrack(*reinterpret_cast<Tracker*>(ptr));auto a=e->NewByteArray(b.size());
 if(a)e->SetByteArrayRegion(a,0,b.size(),(jbyte*)b.data());return a;
}
extern "C" JNIEXPORT jboolean JNICALL Java_studio_lukris_camera_Scan_restore(JNIEnv*e,jclass,jlong ptr,jbyteArray a){
 vector<uint8_t>b(e->GetArrayLength(a));e->GetByteArrayRegion(a,0,b.size(),(jbyte*)b.data());
 return loadTrack(*reinterpret_cast<Tracker*>(ptr),b);
}

extern "C" JNIEXPORT jlong JNICALL Java_studio_lukris_camera_Scan_create(JNIEnv*,jclass,jint w,jint h,jdouble x,jdouble y,jboolean extended){
 auto t=new Tracker(w,h,x,y);t->extended=extended;return reinterpret_cast<jlong>(t);
}
extern "C" JNIEXPORT void JNICALL Java_studio_lukris_camera_Scan_drop(JNIEnv*,jclass,jlong addr){delete reinterpret_cast<Tracker*>(addr);}
extern "C" JNIEXPORT jbyteArray JNICALL Java_studio_lukris_camera_Scan_step(JNIEnv*e,jclass,jlong addr,jobject buffer,jint row,jint pixel,jint left,jint top,jint W,jint H,jint rot,jint time,jboolean save){
 auto t=reinterpret_cast<Tracker*>(addr);auto d=(uint8_t*)e->GetDirectBufferAddress(buffer);
 if(!d||left<0||top<0||row<=0||pixel<=0||W<1||H<1||int64_t(top+H-1)*row+int64_t(left+W-1)*pixel>=e->GetDirectBufferCapacity(buffer))return nullptr;
 Image img(t->w,t->h);d+=top*row+left*pixel;
 // Separable lookup keeps division and rotation out of the pixel loop.
 const bool swapAxes=rot==90||rot==270;
 auto axis=[](int n,int m,int stride,bool flip){
  vector<int> pos(n*2);
  for(int j=0;j<2*n;j++){
   int v=flip?2*n-1-j:j;
   pos[j]=int((2LL*v+1)*m/(4LL*n))*stride;
  }
  return pos;
 };
 auto xs=axis(t->w,swapAxes?H:W,swapAxes?row:pixel,rot==90||rot==180);
 auto ys=axis(t->h,swapAxes?W:H,swapAxes?pixel:row,rot==180||rot==270);
 for(int y=0;y<t->h;y++){
  const auto a=d+ys[y*2],b=d+ys[y*2+1];
  for(int x=0;x<t->w;x++){
   int i=xs[2*x],j=xs[2*x+1];
   img.d[y*t->w+x]=(a[i]+a[j]+b[i]+b[j])*.25f;
  }
 }
 if(time<0){t->last=makeP(move(img));return e->NewByteArray(0);}
 auto o=t->run(move(img),time,save);auto a=e->NewByteArray(o.size()*4);
 if(a)e->SetByteArrayRegion(a,0,o.size()*4,(const jbyte*)o.data());return a;
}
#endif

#ifdef __ANDROID__
// Copy one flexible YUV plane, honoring padding and interleaved chroma.
// A small alpha mask is shared by all frames of each title.
extern "C" JNIEXPORT jboolean JNICALL Java_studio_lukris_camera_NativeMovie_plane(
 JNIEnv* e,jclass,jobject src,jint sr,jint sp,jint l,jint top,jint sw,jint sh,
 jobject dst,jint dr,jint dp,jint w,jint h,jobject mask,jint mw,jint mh,
 jint x,jint y,jint size,jint ink){
 auto s=(uint8_t*)e->GetDirectBufferAddress(src);
 auto d=(uint8_t*)e->GetDirectBufferAddress(dst);
 if(!s||!d||min({sr,sp,sw,sh,dr,dp,w,h})<1||l<0||top<0||
   (int64_t(top)+sh-1)*sr+(int64_t(l)+sw-1)*sp>=e->GetDirectBufferCapacity(src)||
   int64_t(h-1)*dr+int64_t(w-1)*dp>=e->GetDirectBufferCapacity(dst))return false;
 s+=int64_t(top)*sr+int64_t(l)*sp;
 vector<int> col(w);
 for(int i=0;i<w;++i)col[i]=int64_t(i)*sw/w*sp;
 for(int j=0;j<h;++j){
  auto row=s+int64_t(j)*sh/h*sr;
  for(int i=0;i<w;++i)d[j*dr+i*dp]=row[col[i]];
 }
 if(mask&&size>0&&size<=w*4&&mw>0&&mh>0){
  auto a=(uint8_t*)e->GetDirectBufferAddress(mask);
  if(!a||int64_t(mw)*mh>e->GetDirectBufferCapacity(mask))return false;
  int dh=max(1,mh*size/mw),left=x-size/2,up=y-dh;
  for(int j=max(0,up);j<min(y,h);j++)for(int i=max(0,left);i<min(w,left+size);i++){
   int alpha=a[(j-up)*mh/dh*mw+(i-left)*mw/size];
   auto &pixel=d[j*dr+i*dp];pixel=(pixel*(255-alpha)+ink*alpha+127)/255;
  }
 }
 return true;
}
#endif
#ifdef __ANDROID__
// Intersect a screen ray with the road once, then reproject its world position.
extern "C" JNIEXPORT void JNICALL Java_studio_lukris_camera_NativeMovie_anchor(
 JNIEnv*e,jclass,jlong ptr,jdoubleArray coord){
 auto&t=*reinterpret_cast<Tracker*>(ptr);Rot R(t.v);auto m=R.m;
 double c[6];e->GetDoubleArrayRegion(coord,0,6,c);
 if(c[2]==0){
  double a=(c[3]-.5)*t.w/t.F,b=(c[4]-.5)*t.h/t.F;
  c[2]=(1.5-t.v[4])/max(.05,a*m[1]+b*m[4]+m[7]);
  c[0]=t.v[3]+c[2]*(a*m[0]+b*m[3]+m[6]);
  c[1]=t.v[5]+c[2]*(a*m[2]+b*m[5]+m[8]);
 }
 double x=c[0]-t.v[3],y=1.5-t.v[4],z=c[1]-t.v[5],depth=m[6]*x+m[7]*y+m[8]*z;
 c[5]=0;
 if(depth>.05){
  c[3]=.5+t.F*(m[0]*x+m[1]*y+m[2]*z)/(depth*t.w);
  c[4]=.5+t.F*(m[3]*x+m[4]*y+m[5]*z)/(depth*t.h);
  c[5]=c[2]/depth;
 }
 e->SetDoubleArrayRegion(coord,0,6,c);
}
#endif
