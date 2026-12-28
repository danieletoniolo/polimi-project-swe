// The route: a ring of road built in space, with a screen in the middle of it, seen from above and behind.
// variant: how many steps there are in a lap. Track.java puts things on it with the same numbers.
#define STEP 0.80f
#define FAR 20.0f
#define SHADOWFAR 1.2f
#define SUN float3(-0.5080f,0.7112f,0.4861f)
#define BACK float3(0.85f,0.10f,-0.51f)
#define SHADE float3(0.40f,0.32f,0.58f)
#define RIMC float3(0.80f,0.88f,1.0f)
// the radius of the middle of the road is 1: how much of it is seen, how far the eye is, how flat it looks and where the first step is
#define VIEW 1.205f
#define MIDDLE -0.155f
#define EYE 6.0f
#define FLAT 0.68f
#define FIRST 213.0f
#define ARROW 0.090f
enum { DECK, STEEL, SCREEN, SKIRT, PAD, LAMP, POST, RIB };
struct D { float d; int m; };
inline void add(thread D& a,float d,int m){ if(d<a.d) a=D{d,m}; }
// from the page to the road: x right, y up, z away
inline float3 ground(float3 p){ float up=sqrt(1-FLAT*FLAT); return float3(p.x,p.y*up+p.z*FLAT,p.y*FLAT-p.z*up); }
// how many steps on from the first a place is, clockwise
inline float lapped(float3 g){ float a=atan2(-g.z,g.x)*180/PI-FIRST; return fract(a/360+2)*float(VARIANT); }
inline float arrow(float2 q){ q.y=abs(q.y); q/=ARROW; float2 n=normalize(float2(0.92f,0.90f)); float a=dot(q-float2(0.95f,0),n),b=-dot(q,n); return max(max(a,b),q.y-0.92f)*ARROW; }
inline D scene(float3 g){ D r{1e9,0}; float R=length(g.xz),h=g.y,s=lapped(g),turn=2*PI/float(VARIANT); float2 q=float2((s-round(s))*turn,R-1); float pad=arrow(q);
  float deck=box2(float2(R-1,h+0.035f),float2(0.128f,0.035f)); deck=max(deck,-max(pad,-0.020f-h)); add(r,deck,DECK); add(r,box2(float2(R-1,h+0.045f),float2(0.110f,0.030f)),PAD); add(r,max(abs(pad-0.003f)-0.0042f,abs(h)-0.0075f),STEEL+20);
  // the two rims, in lengths bolted together
  float len=(fract(s+0.5f)-0.5f)*turn*R,joint=turn*R*0.5f-abs(len); float2 o=float2(R-1.146f,h-0.004f),i=float2(R-0.858f,h-0.004f); float band=0.007f*step(joint,0.026f); add(r,min(box2(o,float2(0.016f,0.030f)+band),box2(i,float2(0.014f,0.026f)+band))-0.006f,STEEL);
  // what is under it, which shows on the side near the eye
  add(r,box2(float2(R-1.080f,h+0.090f),float2(0.062f,0.032f))-0.008f,SKIRT); add(r,box2(float2(R-1.02f,h+0.120f),float2(0.050f,0.020f))-0.006f,SKIRT+20); float rib=max(box2(float2(R-1.105f,h+0.080f),float2(0.052f,0.052f)),abs(joint)-0.016f); add(r,rib-0.005f,RIB); { float2 l=float2(len,h+0.086f); add(r,max(box2(l,float2(turn*0.24f,0.013f)),abs(R-1.145f)-0.012f)-0.004f,LAMP); }
  // the screen, sunk below the road
  add(r,max(R-0.86f,abs(h+0.075f)-0.020f),SCREEN); add(r,box2(float2(R-0.842f,h+0.052f),float2(0.012f,0.012f))-0.004f,STEEL+40);
  // the posts of the line where a lap begins
  { float a=(FIRST-0.5f*360/float(VARIANT))*PI/180; float2 d=float2(cos(a),-sin(a)); for(int k=0;k<2;k++){ float2 c=d*(k?1.146f:0.858f); float3 w=float3(g.x-c.x,h,g.z-c.y); add(r,cyly(w-float3(0,0.055f,0),0.021f,0.060f,0.006f),POST); add(r,length(w-float3(0,0.135f,0))-0.027f,LAMP+20); } }
  return r; }
inline float map(float3 p,constant Params& P,device const float4* it){ return scene(ground(p)).d; }
inline Flat surface(float3 p,float3 n,constant Params& P,device const float4* it){ float3 g=ground(p); D r=scene(g); Flat f; f.bright=0.25f; f.emi=0; f.metal=0; f.ink=0; f.id=r.m; int m=r.m%20; float R=length(g.xz),h=g.y,s=lapped(g),turn=2*PI/float(VARIANT); float len=(fract(s+0.5f)-0.5f)*turn*R,joint=turn*R*0.5f-abs(len); float n1=fbm(g*7,3),n3=gn(g*31); float up=ground(n).y;
  if(m==DECK){ float who=h33(int3(int(floor(s)),R>1?1:0,4)).x; f.lit=who>0.6f?hex(0x4C4488):who>0.25f?hex(0x443C7C):hex(0x3D3670); if(n1>0.20f) f.lit*=0.88f; f.base=f.lit*0.72f; if(up>0.7f){ if(joint<0.0035f) f.ink=0.95f; float e=abs(abs(R-1)-0.112f); if(e<0.0022f) f.ink=0.6f; float2 b=float2(joint-0.016f,abs(R-1)-0.092f); if(length(b)<0.0062f) f.ink=0.85f; if(length(b-float2(-0.001f,-0.001f))<0.0034f){ f.ink=0; f.base=f.lit=hex(0x9C94DC); } if(n3>0.60f&&n3<0.66f) f.ink=max(f.ink,0.5f);
      // the line, chequered
      float l=(s>float(VARIANT)-1?s-float(VARIANT)+0.5f:s+0.5f)*turn; if(abs(l)<0.032f){ int c=int(floor(l/0.032f))+int(floor((R-0.872f)/0.032f)); f.base=c&1?hex(0x221A3E):hex(0xF4F0FF); f.lit=c&1?hex(0x4A4070):float3(1); f.id=DECK+60; f.ink=0; } } }
  else if(m==PAD){ float2 q=float2((s-round(s))*turn,R-1); f.base=hex(0x1A143E); f.lit=hex(0x231B50); float gl=q.x*0.8f+q.y; if(gl>-0.012f&&gl<0.012f) f.base=f.lit=hex(0x372D78); f.bright=1; }
  else if(m==STEEL){ f.base=hex(0x8490B8); f.lit=hex(0xD2DCF6); f.metal=0.25f; if(r.m==STEEL&&joint<0.026f&&abs(joint-0.013f)<0.0035f) f.ink=0.75f; if(r.m==STEEL&&joint>0.027f&&n1>0.26f){ f.base=hex(0x7480A6); } if(r.m==STEEL+20){ f.base=hex(0x6E66AE); f.lit=hex(0x9A92DA); f.metal=0; } }
  else if(m==SCREEN){ float2 v=float2(g.x,g.z); float a=atan2(v.y,v.x); f.base=hex(0x0E0B2C); f.bright=1; if(R<0.60f) f.base=hex(0x0B0924); float k=min(min(abs(R-0.60f),abs(R-0.32f)),abs(R-0.79f)); float sp=abs(fract(a/(2*PI)*12+0.5f)-0.5f)*2*PI/12*R; if(k<0.0030f||(sp<0.0026f&&R>0.32f&&R<0.79f)) f.base=hex(0x272058); float t=abs(fract(a/(2*PI)*72+0.5f)-0.5f)*2*PI/72*R; if(R>0.79f&&t<0.0030f) f.base=hex(0x4A3FA0);
    // where the light of the sky falls on the glass
    float gl=g.x*0.62f-g.z; if(R<0.835f&&R>0.79f-0.0f*gl&&gl<-0.78f) f.base=hex(0x3B3280); f.lit=f.base; f.emi=max(f.base,float3(0.0015f)); if(R>0.835f) f.ink=0.9f; }
  else if(m==SKIRT){ f.base=r.m==SKIRT?hex(0x59649A):hex(0x3A4270); f.lit=hex(0xA6B4E0); if(n1>0.24f) f.base=hex(0x7A5A62); if(r.m!=SKIRT&&fract(len*32)<0.28f) f.ink=0.8f; if(n3>0.58f&&n3<0.64f) f.ink=0.55f; }
  else if(m==RIB){ bool st=fract((h+len*1.3f)*17)<0.5f; f.base=st?hex(0xF2AE22):hex(0x2A2244); f.lit=st?hex(0xFFE68A):hex(0x5E5488); f.bright=0.4f; if(int(floor(s))%3!=0){ f.base=hex(0x8794BC); f.lit=hex(0xE8EEFF); } }
  else if(m==LAMP) f.emi=r.m!=LAMP?hex(0xFF5A3C):int(floor(s+0.5f))%2==0?hex(0xFFC94A):hex(0x79E4FF);
  else { f.base=hex(0xE9A021); f.lit=hex(0xFFEFA6); if(fract(h*22)<0.4f) f.base=hex(0x2A2244); }
  return f; }
inline void camera(float2 uv,constant Params& P,thread float3& ro,thread float3& rd){ ro=float3(0,0,EYE); rd=normalize(float3(uv*VIEW+float2(0,MIDDLE),0)-ro); }
inline float4 under(float2 uv,constant Params& P,device const float4* it){ return 0; }
inline float4 front(float2 uv,float4 c,float dep,constant Params& P,device const float4* it){ return c; }
