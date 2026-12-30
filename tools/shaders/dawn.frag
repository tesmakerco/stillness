// Mist drifting between mountains at first light.
float rg(float x,float s,int o){float a=.5,v=0.;for(int i=0;i<o;i++){v+=a*(1.-abs(gn(vec3(x,s+float(i)*7.7,.5),ivec3(0))*1.7));x=x*2.03+3.1;a*=.47;}return v;}
void main(){vec2 p=uv();vec2 sun=vec2(.24,.115);float d=length((p-sun)*vec2(1.,1.15));
 vec3 c=mix(hex(0xffc391),hex(0xe58a8c),smoothstep(0.,.20,p.y));c=mix(c,hex(0x7a6bab),smoothstep(.12,.36,p.y));c=mix(c,hex(0x2d3a78),smoothstep(.28,.62,p.y));c*=.62;
 c+=hex(0xffb070)*exp(-d*4.2)*.75+hex(0xffe2b0)*exp(-d*14.)*1.0;c=mix(c,vec3(2.2,1.75,1.25),smoothstep(.0455,.0435,d)*.9);
 float cl=fb(vec2(p.x*1.1,p.y*5.5),50.,3,5);c+=mix(hex(0xff9d80),hex(0xffd0a8),exp(-d*3.))*smoothstep(-.02,.42,cl)*smoothstep(.05,.3,p.y)*.30;
 for(int i=0;i<7;i++){float f=float(i),k=f/6.;float base=.075-.082*f-.016*f*k;float h=base+(.10+.13*k)*(rg(p.x*(1.25+.22*f)+f*13.7,f*3.3,7)-.52);
  float e=1./size.y;float m=smoothstep(h+e,h-e,p.y);vec3 far=mix(hex(0xd98f92),hex(0xffb98c),exp(-abs(p.x-sun.x)*2.2)),near=hex(0x0d1630);vec3 g=mix(far*.55,near*.8,pow(k,.62));
  float depth=h-p.y;float ds=max(depth,0.);g=mix(g,far*mix(.62,.20,k),(1.-exp(-ds*(9.-3.*k)))*mix(.85,.45,k));c=mix(c,g,m);
  float mist=smoothstep(-.28,.5,gn(vec3(p.x*1.5+T*6.,p.y*6.+f*5.,f*2.),ivec3(6,0,0))*.7+gn(vec3(p.x*3.+T*12.,p.y*11.+f*3.,f*2.+9.),ivec3(12,0,0))*.42+gn(vec3(p.x*7.+T*28.,p.y*20.,f+20.),ivec3(28,0,0))*.2);
  float band=exp(-pow((p.y-(base-.055-.02*f*k))/(.045+.018*f),2.));c=mix(c,mix(far*.80,hex(0x8d86b8)*.42,k),mist*band*.62*(1.-.35*k));}
 show(c*(1.03-.30*dot(p,p)));}
