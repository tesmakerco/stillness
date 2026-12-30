// Draws a looping scene on this machine's GPU, offscreen, 16 bits a channel, to stdout as rgb48le.
// gcc -O2 render.c -lEGL -lGLESv2 -o render && ./render SHADER.frag WIDTH HEIGHT FRAMES [FIRST COUNT STEP]
#include <EGL/egl.h>
#include <EGL/eglext.h>
#include <GLES3/gl32.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
static char *slurp(const char *p){FILE*f=fopen(p,"rb");if(!f){perror(p);exit(1);}char*b=calloc(1,1<<20);if(!fread(b,1,(1<<20)-1,f))exit(1);fclose(f);return b;}
static GLuint sh(GLenum t,const char**s,int n){GLuint o=glCreateShader(t);glShaderSource(o,n,s,0);glCompileShader(o);GLint k;glGetShaderiv(o,GL_COMPILE_STATUS,&k);if(!k){char l[8000];glGetShaderInfoLog(o,8000,0,l);fprintf(stderr,"%s\n",l);exit(1);}return o;}
int main(int c,char**v){
 if(c<5)return 2;
 int w=atoi(v[2]),h=atoi(v[3]),n=atoi(v[4]),first=c>5?atoi(v[5]):0,count=c>6?atoi(v[6]):n,step=c>7?atoi(v[7]):1;
 EGLDisplay d=eglGetPlatformDisplay(EGL_PLATFORM_SURFACELESS_MESA,EGL_DEFAULT_DISPLAY,0);eglInitialize(d,0,0);eglBindAPI(EGL_OPENGL_ES_API);
 EGLint ca[]={EGL_SURFACE_TYPE,EGL_PBUFFER_BIT,EGL_RENDERABLE_TYPE,EGL_OPENGL_ES3_BIT,EGL_NONE};EGLConfig cf=0;EGLint nc=0;eglChooseConfig(d,ca,&cf,1,&nc);
 EGLint xa[]={EGL_CONTEXT_MAJOR_VERSION,3,EGL_CONTEXT_MINOR_VERSION,2,EGL_NONE};EGLContext x=eglCreateContext(d,nc?cf:EGL_NO_CONFIG_KHR,EGL_NO_CONTEXT,xa);
 if(!x||!eglMakeCurrent(d,EGL_NO_SURFACE,EGL_NO_SURFACE,x)){fprintf(stderr,"no GPU context\n");return 1;}
 fprintf(stderr,"%s\n",glGetString(GL_RENDERER));
 char dir[512];snprintf(dir,512,"%s",v[1]);char*q=strrchr(dir,'/');snprintf(q?q+1:dir,64,"common.glsl");
 const char*vs="#version 320 es\nvoid main(){gl_Position=vec4(vec2((gl_VertexID<<1)&2,gl_VertexID&2)*2.-1.,0,1);}";
 const char*fs[]={slurp(dir),slurp(v[1])};GLuint p=glCreateProgram();glAttachShader(p,sh(GL_VERTEX_SHADER,&vs,1));glAttachShader(p,sh(GL_FRAGMENT_SHADER,fs,2));glLinkProgram(p);glUseProgram(p);
 GLuint t,f,a;glGenVertexArrays(1,&a);glBindVertexArray(a);glGenTextures(1,&t);glBindTexture(GL_TEXTURE_2D,t);glTexStorage2D(GL_TEXTURE_2D,1,GL_RGBA32F,w,h);glGenFramebuffers(1,&f);glBindFramebuffer(GL_FRAMEBUFFER,f);glFramebufferTexture2D(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,t,0);
 if(glCheckFramebufferStatus(GL_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE){fprintf(stderr,"no float target\n");return 1;}
 glViewport(0,0,w,h);glUniform2f(glGetUniformLocation(p,"size"),w,h);GLint ut=glGetUniformLocation(p,"T"),uf=glGetUniformLocation(p,"frame");
 float*px=malloc(16l*w*h);unsigned short*o=malloc(6l*w*h);glEnable(GL_SCISSOR_TEST);
 for(int k=0;k<count;k++){int i=first+k*step;glUniform1f(ut,(i%n)/(float)n);glUniform1i(uf,i);
  for(int y=0;y<h;y+=h/8+1){glScissor(0,y,w,h/8+1);glDrawArrays(GL_TRIANGLES,0,3);glFlush();} // small pieces keep the desktop smooth
  glReadPixels(0,0,w,h,GL_RGBA,GL_FLOAT,px);
  #pragma omp parallel for
  for(int y=0;y<h;y++)for(int xx=0;xx<w;xx++)for(int z=0;z<3;z++){float e=px[4l*((long)(h-1-y)*w+xx)+z];o[3l*((long)y*w+xx)+z]=e<=0?0:e>=1?65535:(unsigned short)(e*65535+.5f);}
  fwrite(o,6,(long)w*h,stdout);}
 return glGetError();}
