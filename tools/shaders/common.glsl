#version 320 es
precision highp float; precision highp int;
uniform vec2 size; uniform float T; uniform int frame; // T runs 0 to 1 over one loop
out vec4 color;
const float TAU=6.28318530718;
uvec3 pcg(uvec3 v){v=v*1664525u+1013904223u;v.x+=v.y*v.z;v.y+=v.z*v.x;v.z+=v.x*v.y;v^=v>>16u;v.x+=v.y*v.z;v.y+=v.z*v.x;v.z+=v.x*v.y;return v;}
vec3 h3(ivec3 p){return vec3(pcg(uvec3(p+32768)))/4294967295.;}
float h1(int a,int b){return h3(ivec3(a,b,77)).x;}
int md(int a,int m){return (a+m*4096)%m;} // % is undefined for negative numbers
ivec3 wrap(ivec3 i,ivec3 P){return ivec3(P.x>0?md(i.x,P.x):i.x,P.y>0?md(i.y,P.y):i.y,P.z>0?md(i.z,P.z):i.z);}
// smooth noise, about -1 to 1, that repeats every P cells on each axis where P is not 0
float gn(vec3 p,ivec3 P){ivec3 i=ivec3(floor(p));vec3 f=fract(p),u=f*f*f*(f*(f*6.-15.)+10.);float r=0.;
 for(int k=0;k<8;k++){ivec3 o=ivec3(k&1,(k>>1)&1,(k>>2)&1);vec3 g=normalize(h3(wrap(i+o,P))*2.-1.+1e-4);vec3 w=mix(1.-u,u,vec3(o));r+=dot(g,f-vec3(o))*w.x*w.y*w.z;}return r*1.5;}
float n2(vec2 p,float seed,int turns){return gn(vec3(p+seed*17.3,T*float(turns)),ivec3(0,0,turns));}
float fb(vec2 p,float seed,int turns,int oct){float s=0.,a=.5;for(int i=0;i<oct;i++){s+=a*n2(p,seed+float(i)*3.1,turns);p=mat2(1.6,1.2,-1.2,1.6)*p;a*=.5;}return s;}
vec3 lin(vec3 c){return pow(c,vec3(2.2));}
vec3 hex(int h){return lin(vec3((h>>16)&255,(h>>8)&255,h&255)/255.);}
vec3 tone(vec3 x){x=max(x,0.);return clamp(x*(2.51*x+.03)/(x*(2.43*x+.59)+.14),0.,1.);}
// light in, screen values out, with a trace of noise so slow gradients never show steps
void show(vec3 c){c=pow(tone(c),vec3(1./2.2));vec3 r=h3(ivec3(ivec2(gl_FragCoord.xy),frame)),s=h3(ivec3(ivec2(gl_FragCoord.xy),frame+9999));color=vec4(c+(r-s)*.0022,1);}
vec2 uv(){return (gl_FragCoord.xy-.5*size)/size.y;}
