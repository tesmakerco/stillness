// The music and the bells: 48 kHz stereo, made from maths, with a long hall reverb worked out exactly round the loop.
// gcc -O3 -march=native -ffast-math -fopenmp music.c -lm -o music && ./music OUTDIR [NAME]   (raw s24le stereo 48000)
#include <complex.h>
#include <math.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#define SR 48000
#define LOG 23
#define M (1<<LOG)               // 174.76 s: every loop is this long, so the reverb can wrap round it exactly
#define LEN (M/(double)SR)
#define TAU 6.283185307179586
typedef float complex C;
static float D[2][M],W[2][M];    // dry and to-the-hall
static unsigned long long s;
static double rnd(void){s^=s<<13;s^=s>>7;s^=s<<17;return (s>>11)/9007199254740992.0;}
static double rr(double a,double b){return a+(b-a)*rnd();}
static double hz(double m){return 440*pow(2,(m-69)/12);}
static double q(double f){return round(f*LEN)/LEN;} // a whole number of cycles in the loop
static void fft(C*x,int inv){
 static C*tw;if(!tw){tw=malloc(sizeof(C)*M/2);for(int i=0;i<M/2;i++)tw[i]=cexp(-I*TAU*i/M);}
 for(int i=1,j=0;i<M;i++){int b=M>>1;for(;j&b;b>>=1)j^=b;j^=b;if(i<j){C t=x[i];x[i]=x[j];x[j]=t;}}
 for(int n=2;n<=M;n<<=1){int h=n/2,st=M/n;
  #pragma omp parallel for if(M/n>64)
  for(int i=0;i<M;i+=n)for(int k=0;k<h;k++){C w=tw[k*st];if(inv)w=conjf(w);C a=x[i+k],b=x[i+k+h]*w;x[i+k]=a+b;x[i+k+h]=a-b;}}
 if(inv)for(int i=0;i<M;i++)x[i]/=M;}
// a hall: smooth noise that dies away, treble first, different in each ear
static void hall(double secs,double bright,double wet){
 C*x=malloc(sizeof(C)*M),*h=malloc(sizeof(C)*M);
 for(int c=0;c<2;c++){unsigned long long keep=s;s=0x9E3779B97F4A7C15ULL*(c+3);memset(h,0,sizeof(C)*M);int n=secs*1.6*SR;double z1=0,z2=0,e=0;
  for(int i=0;i<n;i++){double t=i/(double)SR,cut=bright*exp(-t*1.5/secs)+500,a=1-exp(-TAU*cut/SR),v=rnd()*2-1;z1+=a*(v-z1);z2+=a*(z1-z2);double env=exp(-6.9*t/secs)*(t<.035?t/.035:1)*(i>n-4800?(n-i)/4800.:1);double y=z2*env/sqrt(a);h[(i+(int)(.018*SR))%M]=y;e+=y*y;}
  s=keep;e=1/sqrt(e);for(int i=0;i<M;i++){h[i]*=e;x[i]=W[c][i]*.8f+W[1-c][i]*.2f;}
  fft(h,0);fft(x,0);for(int i=0;i<M;i++){double f=(i<M/2?i:M-i)/LEN;x[i]*=h[i]*(float)(f<20?0:1/(1+pow(110/f,3)));}fft(x,1);
  for(int i=0;i<M;i++)D[c][i]+=wet*crealf(x[i]);}
 free(x);free(h);}
static inline void put(long i,double v,double pan,double send){i%=M;if(i<0)i+=M;float a=v*cos(pan*M_PI/2),b=v*sin(pan*M_PI/2);D[0][i]+=a;D[1][i]+=b;W[0][i]+=a*send;W[1][i]+=b*send;}
static double sm(double x){x=x<0?0:x>1?1:x;return x*x*x*(x*(x*6-15)+10);}
// strings-like pad: seven slightly detuned voices, each opening and closing its tone
static void pad(double t0,double len,double att,double rel,double m,double g,double bright,double send){double f=hz(m);long o=t0*SR,n=(len+rel)*SR;
 for(int v=0;v<7;v++){double fd=f*(1+(v-3)*.00125+rr(-.0002,.0002)),pan=.08+.84*v/6.,dr=rr(.05,.13),dp=rnd()*TAU,ph[14];int H=0;for(int h=1;h<=14&&fd*h<9000;h++)ph[H++]=rnd()*TAU;
  for(int h=1;h<=H;h++){double w=TAU*fd*h/SR,a=ph[h-1];double complex r=cexp(I*w),z=cexp(I*a);
   for(long i=0;i<n;i++){if(!(i&63)){}double t=i/(double)SR;static double amp;if(!(i&63)){double e=sm(t/att)*(t>len?1-sm((t-len)/rel):1);double open=bright*(.55+.45*sin(TAU*dr*t+dp))*(.35+.65*sm(t/(len*.55)))*(t>len*.6?1-.5*sm((t-len*.6)/(len*.4+rel)):1);amp=e*pow(h,-1.05)*exp(-(h-1)/(.35+open));if(amp<1e-6&&i>att*SR)amp=0;}
    static double sl;if(!i)sl=0;sl+=.004*(amp-sl);put(o+i,g*sl*cimag(z)/7*2.2,pan,send);z*=r;if(!(i&1023))z/=cabs(z);}}}}
// felt piano: stretched partials, two strings each, soft hammer
static void piano(double t0,double m,double vel,double pan,double send){double f=hz(m),len=fmin(14,3.2+900/f*2.2);long o=t0*SR,n=len*SR;double B=.00018*pow(2,(m-48)/14.);
 for(int h=1;h<=16;h++){double fh=f*h*sqrt(1+B*h*h);if(fh>7500)break;double strike=fabs(sin(M_PI*h*.118))/.36;if(strike>1)strike=1;double a=vel*strike*exp(-(h-1)*(.62-.30*vel))*pow(h,-.35),k1=(.55+f*.0022)*(1+.30*(h-1)),k2=k1*.22;
  for(int st=0;st<2;st++){double w=TAU*fh*(1+(st?.00032:-.00032)*(1+.1*h))/SR;double complex r=cexp(I*w),z=cexp(I*rnd()*TAU);double at=.006+.010*(1-vel);
   double d1=exp(-k1/SR),d2=exp(-k2/SR),e1=.72,e2=.28;for(long i=0;i<n;i++){double en=i<at*SR?sm(i/(at*SR)):1;if(n-i<9600)en*=(n-i)/9600.;put(o+i,.5*a*en*(e1+e2)*cimag(z),pan+(st?.06:-.06),send);z*=r;e1*=d1;e2*=d2;}}}
 double y=0,y2=0;for(int i=0;i<.09*SR;i++){double v=rnd()*2-1;y+=.035*(v-y);y2+=.035*(y-y2);put(o+i,y2*vel*1.1*exp(-i/(.018*SR)),pan,send*.5);}}
static void bowl(double t0,double f,double g,double pan,double len,double send){static const double R[7]={1,2.76,5.18,8.16,11.6,15.4,19.6},A[7]={1,.42,.20,.085,.04,.02,.01};long o=t0*SR,n=len*SR;
 for(int h=0;h<7;h++){if(f*R[h]>12000)break;double k=(4.6+h*3.4)/len,beat=.18+.22*h;for(int st=-1;st<=1;st+=2){double complex r=cexp(I*TAU*(f*R[h]+st*beat/2)/SR),z=cexp(I*rnd()*TAU);double e=1,d=exp(-k/SR),at=.012+.02/(h+1);
  for(long i=0;i<n;i++){double en=i<at*SR?sm(i/(at*SR)):1;if(n-i<14400)en*=(n-i)/14400.;put(o+i,g*A[h]*(st<0?.62:.38)*e*en*cimag(z),pan+st*.05*(h+1),send);z*=r;e*=d;}}}}
static void air(double lo,double hi,double g){for(int c=0;c<2;c++){double a=1-exp(-TAU*hi/SR),b=1-exp(-TAU*lo/SR),y=0,y2=0,l=0;float*n=malloc(4l*M);for(int i=0;i<M;i++)n[i]=rnd()*2-1;for(int p=0;p<2;p++)for(int i=0;i<M;i++){y+=a*(n[i]-y);y2+=a*(y-y2);l+=b*(y2-l);if(p){double t=i/(double)SR;D[c][i]+=g*(y2-l)*(.6+.4*sin(TAU*q(.045)*t+c*1.3));}}free(n);}}
static void start(int seed){memset(D,0,sizeof D);memset(W,0,sizeof W);s=88172645463325252ULL^((unsigned long long)seed*0x9E3779B97F4A7C15ULL);for(int i=0;i<20;i++)rnd();}
static void save(const char*dir,const char*name,double lufsish,long n){double e=0,pk=0;for(int c=0;c<2;c++){double m=0;for(long i=0;i<n;i++)m+=D[c][i];m/=n;for(long i=0;i<n;i++){D[c][i]-=m;e+=D[c][i]*D[c][i];pk=fmax(pk,fabs(D[c][i]));}}
 double g=pow(10,lufsish/20)/sqrt(e/(2.*n));if(pk*g>.89)g=.89/pk;char p[600];snprintf(p,600,"%s/%s.raw",dir,name);FILE*f=fopen(p,"wb");
 for(long i=0;i<n;i++)for(int c=0;c<2;c++){int v=lrint(D[c][i]*g*8388607+rnd()-rnd());unsigned char b[3]={v,v>>8,v>>16};fwrite(b,3,1,f);}fclose(f);printf("%s %.0fs level %.1f dB peak %.1f dB\n",name,n/(double)SR,20*log10(g*sqrt(e/(2.*n))),20*log10(pk*g));}
static int want(int c,char**v,const char*n){return c<3||!strcmp(v[2],n);}
int main(int c,char**v){const char*d=v[1];const double bar=LEN/16; // 16 chords of 10.9 s
 static const int ch[16][5]={{38,57,62,66,69},{38,57,61,66,69},{35,57,62,66,69},{35,54,62,66,71},{43,55,62,66,71},{43,57,62,66,71},{45,57,61,64,69},{45,57,62,64,69},{42,57,61,66,69},{42,57,61,64,69},{35,57,62,66,71},{35,57,62,66,69},{40,55,62,66,71},{40,55,59,62,66},{45,57,62,64,71},{45,57,61,64,69}};
 if(want(c,v,"warm_pads")){start(1);for(int i=0;i<16;i++){double t=i*bar;pad(t,bar,3.5,5.5,ch[i][0]-(ch[i][0]>40?12:0),.55,.5,.25);for(int k=1;k<5;k++)pad(t+(k-1)*.5,bar,4,6,ch[i][k],.36,2.2,.8);if(i%2)pad(t+2,bar*.6,4,5,ch[i][4]+12,.10,1.2,1.4);if(i%4==2)bowl(t+4.2,hz(ch[i][3]+12),.05,.3+.1*(i/4),12,1.6);}air(500,5000,.05);hall(6.5,7000,.62);save(d,"warm_pads",-20,M);}
 if(want(c,v,"soft_piano")){start(2);static const int mel[8][6]={{78,76,74,69,71,69},{74,73,69,66,69,71},{71,74,78,76,74,71},{73,71,69,64,69,71},{81,78,76,73,74,76},{74,71,69,66,69,66},{67,71,74,73,71,69},{69,71,73,76,74,73}};
  for(int i=0;i<16;i++){double t=i*bar,b=bar/8;piano(t+rr(0,.02),ch[i][0],.50,.44,.7);piano(t+b*1+rr(-.02,.04),ch[i][1],.30,.40,.8);piano(t+b*2+rr(-.02,.04),ch[i][2],.32,.46,.8);piano(t+b*3+rr(-.02,.04),ch[i][3],.30,.52,.8);piano(t+b*4+rr(-.01,.03),ch[i][0]+12,.33,.44,.8);piano(t+b*5+rr(-.02,.04),ch[i][2],.27,.48,.8);piano(t+b*6+rr(-.02,.04),ch[i][3],.25,.54,.8);
   const int*m=mel[i/2]+(i%2)*3;static const double at[3]={2.5,4.5,6.5};for(int k=0;k<3;k++)piano(t+b*at[k]+rr(-.03,.05),m[k],(k==0?.44:.36)+rr(-.03,.03),.60,1.1);
   for(int k=1;k<4;k++)pad(t,bar,4,6,ch[i][k],.085,1.0,1.3);}
  hall(5,6500,.50);save(d,"soft_piano",-21,M);}
 if(want(c,v,"singing_bowls")){start(3);static const double f[]={146.83,220,110,164.81,146.83,246.94,123.47,185,110,220};double t=.2;for(int i=0;i<16;i++){bowl(t,f[i%10],.62,.28+.44*(i%2),30,.8);if(i%3==2)bowl(t+4.8,f[(i+3)%10]*2,.16,.75-.5*(i%2),22,1.2);t+=LEN/16+(i<15?rr(-.8,.8):0);}
  for(int i=0;i<4;i++){pad(i*LEN/4,LEN/4,12,14,38,.12,.4,.6);pad(i*LEN/4,LEN/4,12,14,45,.10,.5,.8);}hall(7.5,7500,.55);save(d,"singing_bowls",-21,M);}
 if(want(c,v,"deep_drone")){start(4);for(int i=0;i<4;i++){double t=i*LEN/4,l=LEN/4;pad(t,l,14,16,26,.7,.5,.2);pad(t+3,l,14,16,33,.6,.9,.4);pad(t+5,l,14,16,38,.5,1.4,.6);pad(t+9,l,14,16,i%2?45:42,.3,1.8,.9);pad(t+15,l*.7,14,16,i%2?57:54,.13,1.2,1.4);pad(t+22,l*.5,10,14,i%2?64:62,.06,1.0,1.8);}air(150,900,.35);hall(8,4500,.6);save(d,"deep_drone",-19,M);}
 if(want(c,v,"night_drift")){start(5);static const int n[8][4]={{33,52,57,59},{33,52,57,60},{29,53,57,60},{29,53,57,64},{36,52,55,60},{36,52,55,59},{31,50,55,59},{31,50,57,59}};static const int m[8]={76,72,69,72,71,67,71,69};
  for(int i=0;i<8;i++){double t=i*bar*2;pad(t,bar*2,8,10,n[i][0],.55,.35,.25);for(int k=1;k<4;k++)pad(t+k*1.2,bar*2,8,10,n[i][k]-0,.32,.75,.9);piano(t+6,m[i]-12,.22,.55,1.6);if(i%2==0)piano(t+14.5,m[(i+1)%8]-12,.18,.45,1.6);}air(120,700,.30);hall(8.5,3000,.75);for(int e=0;e<2;e++){double y=0;for(int p=0;p<2;p++)for(int i=0;i<M;i++){double x=D[e][i];y+=(1-exp(-TAU*1500/SR))*(x-y);if(p)D[e][i]=y;}}save(d,"night_drift",-22,M);}
 if(want(c,v,"morning_light")){start(6);static const int n[8][5]={{43,59,62,67,71},{47,59,62,66,71},{48,60,64,67,71},{50,57,62,66,69},{40,59,64,67,71},{48,60,64,67,74},{45,60,64,67,72},{50,60,62,66,69}};
  static const int m[8][8]={{74,79,83,81,79,74,76,79},{78,79,74,71,74,78,79,81},{79,76,72,76,79,83,84,83},{81,78,74,78,81,86,83,81},{79,76,71,76,79,83,81,79},{84,83,79,76,79,81,83,86},{84,81,76,79,81,84,83,81},{81,78,74,76,78,81,83,86}};
  for(int i=0;i<16;i++){int k=i%8;double t=i*bar,b=bar/16;pad(t,bar,2.5,4.5,n[k][0],.42,.9,.3);for(int j=1;j<5;j++)pad(t+j*.25,bar,3,5,n[k][j],.24,2.8,.8);piano(t,n[k][0],.45,.44,.6);
   static const int up[8]={1,2,3,4,3,2,4,3};for(int j=0;j<16;j++)if(j%2==0||i>=8)piano(t+j*b+rr(-.012,.02),n[k][up[j%8]]+(j>7&&i>=4?12:0),.20+.05*(j%4==0)+rr(0,.04),.35+.03*(j%8),.8);
   for(int j=0;j<8;j++)if(i>=8||j%2==0)piano(t+(j*2+1)*b+rr(-.02,.03),m[k][j],.38+rr(-.04,.05),.62,1.0);if(i%2==0)bowl(t+b*3,hz(m[k][2]+12),.035,.8,8,1.6);}
  air(1500,9000,.05);hall(4.2,10000,.45);save(d,"morning_light",-20,M);}
 if(want(c,v,"chime")){start(7);for(int i=0;i<3;i++){double t=.05+i*5.6;bowl(t,392,.55+.1*i,.45,13+i*3,.9);bowl(t+.004,196,.30,.55,14+i*3,.7);bowl(t+.01,587.33,.16+.03*i,.62,10+i*2,1.1);}hall(6,9000,.5);save(d,"chime",-14,32l*SR);}
 return 0;}
