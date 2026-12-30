// Renders the light scenes. Every motion has a whole number of cycles per loop, so the last frame meets the first.
// gcc -O3 -march=native -ffast-math -fopenmp scenes.c -lm -o scenes && ./scenes NAME | ffmpeg -f rawvideo -pix_fmt rgb24 -s 1920x1080 -r 30 -i - ...
#include <math.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#define W 1920
#define H 1080
#define F 720
#define T 24.f
#define TAU 6.2831853f
static unsigned char out[H][W][3];
static float hs(int x,int y){unsigned n=x*374761393u+y*668265263u;n=(n^(n>>13))*1274126177u;return ((n^(n>>16))&0xffffff)/16777216.f;}
static float vn(float x,float y){int i=floorf(x),j=floorf(y);x-=i;y-=j;x=x*x*(3-2*x);y=y*y*(3-2*y);float a=hs(i,j),b=hs(i+1,j),c=hs(i,j+1),d=hs(i+1,j+1);return a+(b-a)*x+(c-a)*y+(a-b-c+d)*x*y;}
static float fbm(float x,float y,int o){float s=0,a=.5;while(o--){s+=a*vn(x,y);x=x*2.03f+17;y=y*2.03f+9;a*=.5f;}return s;}
static float ss(float a,float b,float x){x=(x-a)/(b-a);x=x<0?0:x>1?1:x;return x*x*(3-2*x);}
typedef struct{float r,g,b;}C;
static C mix(C a,C b,float t){return (C){a.r+(b.r-a.r)*t,a.g+(b.g-a.g)*t,a.b+(b.b-a.b)*t};}
static void put(int x,int y,C c,int f){float*v=&c.r;for(int k=0;k<3;k++){float q=v[k];q=q<0?0:q;q=q*(2.51f*q+.03f)/(q*(2.43f*q+.59f)+.14f);q=powf(q,1/2.2f)*255+hs(x+f*131+k*37,y+f*57)-.5f+(hs(x*3+f*17+k,y*5+f)-.5f);out[y][x][k]=q<0?0:q>255?255:(int)(q+.5f);}}
#define NW 90
static float kx[NW],kz[NW],am[NW],om[NW],ph[NW];
static C sky(float ex,float ey,float sx,float sy){ // direction angles: ex sideways, ey up
 C c=mix((C){1.0f,.36f,.12f},(C){.30f,.13f,.24f},ss(0,.22f,ey));c=mix(c,(C){.035f,.05f,.13f},ss(.12f,.62f,ey));
 float d=sqrtf((ex-sx)*(ex-sx)+(ey-sy)*(ey-sy));float g=expf(-d*3.4f)*.9f+expf(-d*11)*1.6f;c.r+=g*1.0f;c.g+=g*.46f;c.b+=g*.14f;return c;}
static void sea(int f){float t=f/(float)F*T;float sx=0,sy=.055f;
#pragma omp parallel for schedule(dynamic,8)
 for(int y=0;y<H;y++)for(int x=0;x<W;x++){float ex=(x-W/2)/(float)H*.9f,ey=(H*.44f-y)/(float)H*.9f;C c;
  if(ey>=0){c=sky(ex,ey,sx,sy);float d=sqrtf((ex-sx)*(ex-sx)+(ey-sy)*(ey-sy));float disc=1-ss(.036f,.039f,d);c.r+=disc*7;c.g+=disc*4.2f;c.b+=disc*1.8f;
   float u=TAU*t/T,cx=ex*2.2f/(ey+.16f),cy=1.2f/(ey+.16f);float n=fbm(cx+.10f*cosf(u),cy*1.6f+.10f*sinf(u),6);float cl=ss(.50f,.80f,n)*ss(.03f,.14f,ey);C lit={1.1f*expf(-d*2.2f)+.22f,.42f*expf(-d*2.4f)+.10f,.20f*expf(-d*2)+.12f};c=mix(c,lit,cl*.75f);}
  else{float dn=-ey+.0006f,z=1.6f/dn,wx=ex*z;float foot=z*z/(1.6f*H)*1.0f,footx=z/H;float gx=0,gz=0,rough=0;
   for(int i=0;i<NW;i++){float at=expf(-.5f*(kz[i]*kz[i]*foot*foot*.5f+kx[i]*kx[i]*footx*footx*.5f));float s=am[i]*sqrtf(kx[i]*kx[i]+kz[i]*kz[i]);rough+=s*s*(1-at*at)*.5f;if(at<.01f)continue;float q=cosf(kx[i]*wx+kz[i]*z-om[i]*t+ph[i])*am[i]*at;gx+=q*kx[i];gz+=q*kz[i];}
   float il=1/sqrtf(ex*ex+ey*ey+1),dx=ex*il,dy=ey*il,dz=il;float nl=1/sqrtf(gx*gx+gz*gz+1),nx=-gx*nl,ny=nl,nz=-gz*nl;float dt=dx*nx+dy*ny+dz*nz;if(dt>0)dt=-dt*.3f;float rx=dx-2*dt*nx,ry=dy-2*dt*ny,rz=dz-2*dt*nz;ry=fabsf(ry)+.004f;if(rz<.05f)rz=.05f;
   float re=rx/rz,rv=ry/rz;C s=sky(re,rv+rough*1.2f,sx,sy);float fr=.02f+.98f*powf(1+dt,5);if(fr>1)fr=1;
   float w=.0011f+rough*1.3f;float da=(re-sx)*(re-sx),db=(rv-sy)*(rv-sy);float g=expf(-da/(w*.55f+.0009f)-db/(w*6+.0012f))*(.30f/sqrtf(w*30+.02f));
   C deep={.006f,.020f,.034f};c=(C){deep.r+s.r*fr*.85f+g*2.6f*fr*3,deep.g+s.g*fr*.85f+g*1.25f*fr*3,deep.b+s.b*fr*.85f+g*.42f*fr*3};
   float hz=expf(-dn*42);c=mix(c,sky(ex,.004f,sx,sy),hz*.55f);}
  float vg=1-.35f*(((x-W/2.f)/W)*((x-W/2.f)/W)*2+((y-H/2.f)/H)*((y-H/2.f)/H)*2);vg*=.72f;c.r*=vg;c.g*=vg;c.b*=vg;put(x,y,c,f);}}
static C aur(float x,float y,float u){ // y up from the horizon
 C c=mix((C){.012f,.035f,.055f},(C){.004f,.008f,.026f},ss(0,.7f,y));
 for(int k=0;k<3;k++){float b=.13f+.10f*k+.055f*sinf(x*2.1f+k*2.1f+sinf(u+k))+.035f*sinf(x*4.7f-k+cosf(u+k*1.7f)*.9f);float h=y-b;float fx=x*9+k*31+1.3f*sinf(x*3+u+k)+.5f*sinf(u*2+k);
  float ray=.35f+.9f*powf(vn(fx*2.2f+.7f*cosf(u),k*9+.7f*sinf(u)),1.6f)+.35f*vn(fx*7,k*5+sinf(u)*1.2f+3);float pat=.35f+.65f*vn(x*1.7f+k*7+.8f*cosf(u+k),.8f*sinf(u+k)+k*3);
  float e=h<0?expf(h*34):expf(-h*(5.2f-k*.8f));float v=e*ray*pat*(.62f-.13f*k);float up=ss(0,.42f,h);c.r+=v*(.05f+.55f*up);c.g+=v*(.95f*(1-up)+.12f);c.b+=v*(.38f+.45f*up);}
 return c;}
static float ridge(float x){return .055f+.085f*fbm(x*1.7f+4,2.5f,6)*1.6f-.035f;}
static float trees(float x){float b=.012f+.022f*vn(x*3,8);for(int l=0;l<2;l++){float s=l?61:37;float i=floorf(x*s),q=x*s-i;float h=(.028f+.05f*hs((int)i,l+5))*(.55f+.45f*vn(x*2.3f,l+3));float w=fabsf(q-.5f)*2;float t=h*(1-w)*(.86f+.14f*sinf((1-w)*34));if(t>b)b=b>t?b:t;}return b;}
static void aurora(int f){float u=TAU*f/F;
#pragma omp parallel for schedule(dynamic,8)
 for(int y=0;y<H;y++)for(int x=0;x<W;x++){float X=(x-W/2.f)/H,Y=(H*.70f-y)/H;C c;float ax=X,ay=Y;int wat=Y<0;float dim=1;
  if(wat){float d=-Y;ay=d*1.05f;float z=.05f/(d+.012f);float a=0;for(int i=0;i<5;i++){int m=1+i;a+=sinf(z*(60+38*i)+X*(9+7*i)*(i&1?1:-1)+u*m*2+i*1.3f)/(1+i);}a*=.0035f+.010f*d;ax+=a*.8f;ay+=a*2.2f;if(ay<0)ay=-ay;dim=.62f-.5f*d;}
  float hill=ridge(ax),tr=trees(ax);c=aur(ax,ay,u);if(!wat){int gx=x/3,gy=y/3;float r=hs(gx,gy+999);if(r>.9972f){float tw=.65f+.35f*sinf(u*(3+(int)(hs(gx,gy)*6))+r*9999);float b=(r-.9972f)/.0028f;b=b*b*b*1.1f*tw*ss(.05f,.3f,ay);c.r+=b*.9f;c.g+=b*.95f;c.b+=b;}}
  float px=wat?.004f:.0012f;float hm=1-ss(hill-px,hill+px,ay);c=mix(c,(C){.006f,.016f,.022f},hm);if(hm>0){c.g+=.012f*hm*ay*6;}float tm=1-ss(tr-px,tr+px,ay);c=mix(c,(C){.0015f,.004f,.006f},tm);
  c.r*=dim;c.g*=dim;c.b*=dim;float mist=expf(-fabsf(Y)*70)*(.4f+.6f*vn(X*3+cosf(u)*.5f,sinf(u)*.5f));c.r+=mist*.008f;c.g+=mist*.030f;c.b+=mist*.030f;c.r*=.42f;c.g*=.36f;c.b*=.42f;put(x,y,c,f);}}
static void glow(int f){float u=TAU*f/F;enum{O=46};float ox[O],oy[O],r[O],a[O];C col[O];
 for(int i=0;i<O;i++){float d=hs(i,1);ox[i]=(hs(i,2)-.5f)*2.0f+.05f*sinf(u+hs(i,3)*TAU)+.02f*sinf(2*u+hs(i,9)*TAU);oy[i]=(hs(i,4)-.5f)*1.1f+.05f*cosf(u+hs(i,5)*TAU);r[i]=.025f+.13f*d*d;a[i]=(.05f+.22f*(1-d))*(.55f+.45f*sinf(u*(1+i%3)+hs(i,6)*TAU));float w=hs(i,7);col[i]=mix((C){1,.50f,.16f},(C){1,.78f,.46f},w);if(i%9==0)col[i]=(C){.95f,.38f,.30f};}
#pragma omp parallel for schedule(dynamic,8)
 for(int y=0;y<H;y++)for(int x=0;x<W;x++){float X=(x-W/2.f)/H,Y=(y-H/2.f)/H;float n=fbm(X*1.1f+.35f*cosf(u)+5,Y*1.1f+.35f*sinf(u)+5,4);float sh=expf(-((X+.55f)*(X+.55f)*.8f+(Y+.45f)*(Y+.45f)*1.4f));C c={.020f+.34f*sh*n*1.6f+.05f*n,.010f+.14f*sh*n*1.6f+.017f*n,.012f+.045f*sh*n*1.4f+.012f*n};
  for(int i=0;i<O;i++){float d=sqrtf((X-ox[i])*(X-ox[i])+(Y-oy[i])*(Y-oy[i]));if(d>r[i]*1.25f)continue;float e=.0035f+r[i]*.10f;float m=(1-ss(r[i]-e,r[i]+e,d))*(.72f+.45f*powf(d/r[i],4))*a[i];c.r+=col[i].r*m;c.g+=col[i].g*m;c.b+=col[i].b*m;}
  put(x,y,c,f);}}
int main(int c,char**v){int from=c>2?atoi(v[2]):0,to=c>3?atoi(v[3]):F;for(int i=0;i<NW;i++){float l=6.5f*powf(.018f,i/(float)(NW-1)),k=TAU/l,a=(hs(i,11)-.5f)*2.3f;kx[i]=k*sinf(a);kz[i]=-k*cosf(a);am[i]=.0135f*powf(l,1.12f)*(.5f+hs(i,12))*.42f;float w=sqrtf(9.81f*k)*.62f;om[i]=roundf(w*T/TAU)*TAU/T;ph[i]=hs(i,13)*TAU;}
 for(int f=from;f<to;f++){if(!strcmp(v[1],"sea"))sea(f);else if(!strcmp(v[1],"aurora"))aurora(f);else glow(f);fwrite(out,1,sizeof out,stdout);}return 0;}
