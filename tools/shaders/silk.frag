// Slow folds of coloured silk.
float hgt(vec2 p,out vec2 q){q=vec2(n2(p*.5,1.,2),n2(p*.5,2.,2));vec2 r=vec2(n2(p*.6+q*1.2,3.,2),n2(p*.6+q*1.2,4.,2));float a=p.x*.45+p.y*.95+q.x*1.7+r.y*.9;return .5+.5*sin(a*3.3+r.x*2.)+.16*sin(a*8.+q.y*6.)+.022*sin(a*21.+r.x*9.);}
vec3 pal(float t){t=clamp(t,0.,1.)*4.;vec3 a=hex(0x0b2a6b),b=hex(0x1f6fc4),c=hex(0x6a4fd0),d=hex(0xc9589f),e=hex(0xff9f86);return t<1.?mix(a,b,smoothstep(0.,1.,t)):t<2.?mix(b,c,smoothstep(0.,1.,t-1.)):t<3.?mix(c,d,smoothstep(0.,1.,t-2.)):mix(d,e,smoothstep(0.,1.,t-3.));}
void main(){vec2 p=uv()*1.05,q,z;float e=.004;float h=hgt(p,q),hx=hgt(p+vec2(e,0),z),hy=hgt(p+vec2(0,e),z);vec3 n=normalize(vec3(-(hx-h)/e*.15,-(hy-h)/e*.15,1.));
 vec3 L=normalize(vec3(-.45,.65,.8)),H=normalize(L+vec3(0,0,1));float df=clamp(dot(n,L),0.,1.),sp=pow(clamp(dot(n,H),0.,1.),20.),rim=pow(1.-n.z,1.5);
 float m=.42+.75*q.y+.30*p.x+.16*p.y+.12*sin(TAU*T);vec3 c=pal(m+.10*h),c2=pal(m+.32);
 vec3 l=c*(.13+1.05*df)+mix(c2,vec3(1.,.84,.80),.25)*sp*.40+c2*rim*.85;l*=.42+.70*smoothstep(-.1,1.1,h);show(l*1.05*(1.05-.40*dot(uv(),uv())));}
