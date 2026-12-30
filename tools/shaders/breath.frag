// A soft light that swells and settles six times a minute, the pace of slow breathing (4 s in, 6 s out).
void main(){vec2 p=uv();float t=fract(T*6.)*10.;float b=t<4.?.5-.5*cos(3.14159265*t/4.):.5+.5*cos(3.14159265*(t-4.)/6.);
 float r=length(p),hue=.5+.5*sin(TAU*T);
 vec3 c=mix(hex(0x050818),hex(0x15123f),smoothstep(-.6,.6,p.y+.5*n2(p*.7,5.,2)));c+=hex(0x1d3f86)*.40*smoothstep(-.35,.75,n2(p*.8,7.,3))+hex(0x5a2a80)*.35*smoothstep(-.2,.8,n2(p*.7,8.,2));
 vec3 inn=mix(hex(0xffb38a),hex(0xffc8d8),hue),mid=mix(hex(0xe0609a),hex(0x9a6cff),hue),far=mix(hex(0x4a5cff),hex(0x28b8d8),hue);
 float R=.115+.125*b;float soft=1.+.10*n2(p*1.6,11.,6);float x=r/R*soft;
 c+=far*exp(-pow(x/2.6,2.))*(.16+.22*b)+mid*exp(-pow(x/1.55,2.))*(.30+.28*b)+inn*exp(-pow(x/.92,2.6))*(.50+.38*b);
 for(int i=0;i<4;i++){float f=float(i);float rr=R*(1.55+.62*f*(.55+.45*b));float w=.010+.013*f+.018*b;c+=mix(mid,far,f/3.)*exp(-pow((r-rr)/w,2.))*(.07-.013*f)*(.25+.75*b);}
 show(c*(1.-.35*dot(p,p)));}
