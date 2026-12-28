// The little truck each player goes round the route with, seen from above and behind like the route.
// variant: 0 red, 1 yellow, 2 green, 3 blue. item: which way it goes on the page, in degrees clockwise from the right
#define STEP 0.62f
#define FAR 30.0f
#define SHADOWFAR 5.0f
#define SUN float3(-0.5080f,0.7112f,0.4861f)
#define BACK float3(0.85f,0.10f,-0.51f)
#define SHADE float3(0.44f,0.34f,0.58f)
#define RIMC float3(0.80f,0.88f,1.0f)
#define VIEW 1.30f
// how much the route is flattened, as in Track.java
#define FLAT 0.72f
#if VARIANT==0
#define TONE hex(0xE2281E)
#define PALE hex(0xFF6248)
#define DEEP hex(0x8E1420)
#elif VARIANT==1
#define TONE hex(0xF8BC1E)
#define PALE hex(0xFFE66E)
#define DEEP hex(0xB06A10)
#elif VARIANT==2
#define TONE hex(0x2EAA44)
#define PALE hex(0x78E066)
#define DEEP hex(0x14592E)
#else
#define TONE hex(0x2680EA)
#define PALE hex(0x66BCFF)
#define DEEP hex(0x163A8A)
#endif
enum { PAINT, CHASSIS, METAL, GLASS, FLAME, LAMP, STRIPE, DARK };
struct D { float d; int m; };
inline void add(thread D& a,float d,int m){ if(d<a.d) a=D{d,m}; }
inline float horn(float3 p,float3 a,float3 b,float r){ float3 pa=p-a,ba=b-a; float h=sat1(dot(pa,ba)/dot(ba,ba)); return (length(pa-ba*h)-r*(1-0.90f*h))*0.85f; }
// from the page to the truck: x ahead, y up, z to its right
inline float3 truck(float3 p,float degrees){ float up=sqrt(1-FLAT*FLAT); float3 g=float3(p.x,p.y*up+p.z*FLAT,p.y*FLAT-p.z*up); float a=degrees*PI/180; float2 d=normalize(float2(cos(a),-sin(a)/FLAT)); return float3(g.x*d.x+g.z*d.y,g.y,g.x*d.y-g.z*d.x); }
inline D scene(float3 q){ D r{1e9,0}; q.y+=0.10f; q/=1.06f; q.x-=0.15f; float3 b=float3(q.xy,abs(q.z));
  // the cab, with its nose cut down and a window all round
  float cab=box(q-float3(0.56f,0.20f,0),float3(0.33f,0.29f,0.37f),0.12f); cab=smax(cab,dot(q-float3(0.80f,0.30f,0),normalize(float3(0.80f,0.60f,0)))-0.045f,0.05f); r=D{cab,PAINT};
  add(r,box(q-float3(0.72f,-0.05f,0),float3(0.25f,0.085f,0.42f),0.05f),METAL); add(r,length(b-float3(0.955f,0.00f,0.27f))-0.085f,LAMP); add(r,box(q-float3(0.50f,0.50f,0),float3(0.05f,0.05f,0.20f),0.03f),LAMP+20);
  // what it pulls
  add(r,box(q-float3(-0.28f,-0.09f,0),float3(0.72f,0.075f,0.30f),0.04f),CHASSIS); float load=box(q-float3(-0.33f,0.22f,0),float3(0.45f,0.27f,0.39f),0.05f); load+=0.020f*ss(0.25f,0.45f,abs(fract(q.x*5.6f)-0.5f)); add(r,load,PAINT+20); for(int i=0;i<2;i++) add(r,box(q-float3(i?0.10f:-0.76f,0.22f,0),float3(0.045f,0.300f,0.420f),0.03f),METAL);
  // wings, engines and what comes out of them
  { float3 w=b-float3(-0.42f,0.02f,0.56f); w.x+=0.55f*(b.z-0.40f); add(r,box(w,float3(0.24f,0.035f,0.24f),0.03f),PAINT+40); }
  add(r,cylx(b-float3(-0.60f,0.02f,0.62f),0.170f,0.30f,0.06f),METAL+20); add(r,max(cylx(b-float3(-0.94f,0.02f,0.62f),0.205f,0.09f,0.03f),0.140f-length(b.yz-float2(0.02f,0.62f))),CHASSIS+20); add(r,length((b-float3(-0.30f,0.02f,0.62f))*float3(0.8f,1,1))-0.150f,PAINT+60);
  add(r,horn(b,float3(-0.96f,0.02f,0.62f),float3(-1.30f,0.02f,0.62f),0.135f),FLAME); r.d*=1.06f; return r; }
inline float map(float3 p,constant Params& P,device const float4* it){ return scene(truck(p,it[0].x)).d; }
inline Flat surface(float3 p,float3 n,constant Params& P,device const float4* it){ float3 q=truck(p,it[0].x); D r=scene(q); Flat f; f.bright=0.35f; f.emi=0; f.metal=0; f.ink=0; f.id=r.m; int m=r.m%20; float3 v=truck(n,it[0].x); q.y+=0.10f; q/=1.06f; q.x-=0.15f; float wear=gn(q*9)*0.7f+fbm(q*3,3);
  if(m==PAINT){ f.base=TONE; f.lit=PALE; f.bright=0.45f;
    if(r.m==PAINT){ // the windows
      bool ahead=v.x>0.55f&&v.y>0.15f&&abs(q.z)<0.30f,beside=abs(v.z)>0.7f&&q.x>0.45f&&q.x<0.74f&&q.y>0.20f&&q.y<0.40f; if((ahead&&q.y>0.17f&&q.y<0.455f)||beside){ float e=q.y*3+q.z*1.4f; f.base=f.lit=e>1.10f&&e<1.35f?hex(0xF4FEFF):e>0.80f?hex(0x86E2FF):hex(0x2C86C8); f.emi=f.base; f.id=GLASS+40; if(ahead&&abs(q.z)<0.014f) f.ink=1; } else if(v.y>0.8f&&abs(abs(q.z)-0.15f)<0.045f){ f.base=hex(0xF6F0E0); f.lit=float3(1); f.id=STRIPE+40; } }
    if(r.m==PAINT+20){ if(v.y>0.7f&&abs(q.z)<0.10f){ f.base=hex(0xF6F0E0); f.lit=float3(1); f.id=STRIPE+60; } else if(abs(abs(fract(q.x*5.6f)-0.5f)-0.32f)<0.05f) f.ink=0.55f; }
    if(r.m==PAINT+40&&abs(q.z)>0.70f){ f.base=hex(0xF6F0E0); f.lit=float3(1); f.id=STRIPE+80; }
    if(f.id==r.m&&wear>0.62f){ f.base=mix(DEEP,TONE,0.4f); } }
  else if(r.m==METAL&&v.x<-0.7f&&q.x<-0.7f&&abs(q.z)<0.33f&&q.y>-0.01f&&q.y<0.45f){ // the doors at the back
    f.base=TONE; f.lit=PALE; f.bright=0.45f; f.id=PAINT+80; if(abs(q.z)<0.016f) f.ink=1; if(abs(abs(q.z)-0.09f)<0.022f&&abs(q.y-0.20f)<0.10f){ f.base=hex(0xF6F0E0); f.lit=float3(1); } }
  else if(m==CHASSIS){ f.base=hex(0x4A5472); f.lit=hex(0xAAB6D4); }
  else if(m==METAL){ f.base=hex(0xAEB9D0); f.lit=float3(1); f.metal=0.25f; if(r.m>20&&abs(fract(q.x*7)-0.5f)<0.09f) f.ink=0.7f; }
  else if(m==LAMP) f.emi=r.m==LAMP?hex(0xFFF6C0):hex(0xFFA02A);
  else if(m==FLAME){ float u=(-0.98f-q.x)/0.36f; f.emi=u<0.30f?hex(0xFFFBE0):u<0.62f?hex(0xFFD23C):hex(0xFF7A16); }
  return f; }
inline void camera(float2 uv,constant Params& P,thread float3& ro,thread float3& rd){ ro=float3(uv*VIEW,12); rd=float3(0,0,-1); }
inline float4 under(float2 uv,constant Params& P,device const float4* it){ return 0; }
inline float4 front(float2 uv,float4 c,float dep,constant Params& P,device const float4* it){ return c; }
