// Sunlight falling through deep water.
float cau(vec2 p){vec2 w=vec2(n2(p*.8,1.,10),n2(p*.8,2.,10));float a=abs(n2(p*1.3+w*.8,3.,10)),b=abs(n2(p*2.1-w*.9,4.,12));return exp(-a*9.)*.7+exp(-b*10.)*.4;}
void main(){vec2 p=uv();vec2 o=vec2(-.18,.95);vec2 d=p-o;float an=atan(d.x,-d.y),r=length(d);
 vec3 c=mix(hex(0x02101f),hex(0x0b6f8c),smoothstep(-.62,.62,p.y+.10*n2(p*.9,9.,4)));c+=hex(0x5fd8d8)*exp(-r*2.3)*1.15;
 float s=0.;for(int i=0;i<4;i++){float f=float(i);float n=n2(vec2(an*(5.+f*5.5),f*3.+r*.12),12.+f,6+i*2);s+=smoothstep(-.10,.75,n)/(1.+f*.55);}
 float fall=exp(-r*1.15)*smoothstep(1.35,.1,abs(an));c+=mix(hex(0x8ff0e0),hex(0x3fb6d8),smoothstep(.1,1.3,r))*s*fall*.85;
 float up=smoothstep(.12,.52,p.y);vec2 q=vec2(p.x/(1.15-p.y*1.0),1./(1.15-p.y))*2.4;c+=hex(0xbffcf0)*cau(q)*up*up*.42;
 float pt=0.;for(int L=0;L<3;L++){float f=float(L),sc=5.+f*5.;vec2 g=p*sc;g.x+=.35*sin(TAU*(T*3.)+f*2.+g.y*.35);g.y-=T*float(6*(L+1));ivec2 i=ivec2(floor(g));int wy=md(i.y,6*(L+1));vec3 h=h3(ivec3(i.x,wy,40+L));if(h.z>.55){vec2 e=fract(g)-.25-.5*h.xy;float rr=(.020+.05*h.x*h.x)*(1.+f*.2);pt+=smoothstep(rr,rr*.1,length(e))*(.20+.5*h.y)*(.6+.4*sin(TAU*(T*float(4+int(h.x*5.))+h.y)));}}
 c+=hex(0xc8fff2)*pt*.22*(.25+fall*2.2);show(c*(1.05-.40*dot(p,p)));}
