// The hourglass a ship is built against. u0: how much of the sand has gone through, 0..1
#define STEP 0.70f
#define FAR 30.0f
#define SHADOWFAR 0.34f
#define SUN float3(-0.5080f,0.7112f,0.4861f)
#define BACK float3(0.85f,0.10f,-0.51f)
#define SHADE float3(0.44f,0.34f,0.58f)
#define RIMC float3(0.80f,0.88f,1.0f)
#define VIEW 1.02f
#define TILT 0.24f
#define TALL 1.06f
enum { BRASS, STEEL, SAND, STREAM, CLAMP };
struct D { float d; int m; };
inline void add(thread D& a,float d,int m){ if(d<a.d) a=D{d,m}; }
inline float3 held(float3 p){ p.yz=rot(-TILT)*p.yz; return p; }
// how wide the glass is inside, at that height: two bulbs and a neck
inline float bulb(float y){ float a=abs(y)/TALL; return 0.050f+0.50f*ss(0.02f,0.66f,a)-0.10f*ss(0.72f,1.0f,a); }
// the sand that is left lies in a funnel, what has fallen is a heap
inline float above(float r,float f){ return 0.10f+0.74f*pow(1-f,0.62f)-0.16f*ss(0,0.05f,f)*(1-r/0.55f); }
inline float below(float r,float f){ return -TALL+0.80f*pow(f,0.72f)-0.42f*r*ss(0,0.10f,f)*(1-0.45f*f); }
inline D scene(float3 q,float f){ D r{1e9,0}; float R=length(q.xz); float3 m=float3(q.x,abs(q.y),q.z);
  add(r,cyly(m-float3(0,1.225f,0),0.80f,0.070f,0.022f),BRASS); add(r,cyly(m-float3(0,1.115f,0),0.66f,0.060f,0.014f),STEEL); add(r,cyly(m-float3(0,1.315f,0),0.54f,0.030f,0.014f),STEEL+20);
  for(int k=0;k<8;k++){ float a=(float(k)+0.5f)*PI/4; add(r,cyly(m-float3(cos(a)*0.67f,1.300f,sin(a)*0.67f),0.045f,0.018f,0.010f),STEEL+40); }
  // the two pipes that hold it together
  float3 c=float3(abs(q.x)-0.70f,q.y,q.z); add(r,cyly(c,0.062f,1.16f,0.004f),STEEL); add(r,cyly(float3(c.x,abs(c.y)-0.96f,c.z),0.100f,0.070f,0.016f),BRASS+20); add(r,cyly(c,0.098f,0.060f,0.016f),BRASS+20);
  add(r,box(float3(abs(q.x)-0.38f,q.y,q.z),float3(0.30f,0.030f,0.040f),0.012f),STEEL+20); add(r,cyly(q,0.120f,0.052f,0.016f),CLAMP);
  float in=(R-bulb(q.y)+0.030f)*0.72f; if(f<0.999f) add(r,max(in,max(q.y-above(R,f),0.02f-q.y)*0.80f),SAND); if(f>0.001f) add(r,max(in,max(max(q.y-below(R,f),q.y+0.02f),-TALL-q.y)*0.80f),SAND);
  if(f>0.001f&&f<0.999f) add(r,max(R-0.024f-0.006f*sin(q.y*40),max(q.y-0.10f,below(0,f)-q.y)),STREAM);
  return r; }
inline float map(float3 p,constant Params& P,device const float4* it){ return scene(held(p),P.u0).d; }
inline Flat surface(float3 p,float3 n,constant Params& P,device const float4* it){ float3 q=held(p),m=held(n); D r=scene(q,P.u0); Flat f; f.bright=0.25f; f.emi=0; f.metal=0; f.ink=0; f.id=r.m; int k=r.m%20; float n1=fbm(q*5,3),n3=gn(q*27);
  if(k==BRASS){ f.base=hex(0xD08A1C); f.lit=hex(0xFFE07A); f.metal=0.35f; if(n1>0.24f) f.base=hex(0xA8661A); if(r.m==BRASS&&abs(m.y)<0.5f){ float a=atan2(q.z,q.x)*9/PI; if(abs(fract(a)-0.5f)>0.44f) f.ink=0.8f; } if(n3>0.56f&&n3<0.62f) f.ink=max(f.ink,0.5f); }
  else if(k==STEEL){ f.base=hex(0x8490B8); f.lit=hex(0xE2EAFC); f.metal=0.40f; if(r.m==STEEL&&abs(q.x)>0.6f&&abs(abs(q.y)-0.50f)<0.015f) f.ink=0.8f; }
  else if(k==CLAMP){ bool st=fract((q.y+atan2(q.z,q.x)*0.20f)*9)<0.5f; f.base=st?hex(0xF2AE22):hex(0x2A2244); f.lit=st?hex(0xFFE68A):hex(0x5E5488); }
  else { f.base=hex(0xF29A1E); f.lit=hex(0xFFD85E); f.bright=1; if(n1>0.14f) f.base=hex(0xE07E16); float g=gn(q*38); if(g>0.50f) f.ink=0.55f; if(g<-0.52f) f.base=f.lit=hex(0xFFF2B0); if(k==STREAM){ f.base=f.lit=hex(0xFFE48A); f.ink=0; } }
  return f; }
inline void camera(float2 uv,constant Params& P,thread float3& ro,thread float3& rd){ ro=float3(uv*VIEW,12); rd=float3(0,0,-1); }
// the glass is drawn on the page: what is behind it, and then what shines on it
inline float2 pane(float2 uv){ float y=uv.y*VIEW/cos(TILT); return float2(abs(y)<TALL?abs(uv.x*VIEW)-bulb(y)-0.012f:1,y); }
inline float4 under(float2 uv,constant Params& P,device const float4* it){ float2 g=pane(uv); if(g.x>0) return 0; float x=uv.x*VIEW; return float4(g.x>-0.075f&&x>0?hex(0x3A3A86):g.x>-0.05f?hex(0x5A64B8):hex(0x15123A),1); }
inline float4 front(float2 uv,float4 c,float dep,constant Params& P,device const float4* it){ float2 g=pane(uv); if(dep<11.45f) return c; float x=uv.x*VIEW,a=abs(g.y)/TALL; if(abs(g.x)<0.020f){ return float4(INK,1); } if(g.x<0){
    // the light of the window, bent along each bulb
    float in=-g.x; if(x<0&&in>0.075f&&in<0.135f&&a>0.40f&&a<0.80f) return float4(mix(c.rgb,float3(1),0.88f),1); if(x<0&&in>0.075f&&in<0.130f&&a>0.86f&&a<0.92f) return float4(mix(c.rgb,float3(1),0.80f),1); if(x>0&&in>0.050f&&in<0.080f&&a>0.34f&&a<0.90f) return float4(mix(c.rgb,hex(0xBFD8FF),0.55f),1); }
  return c; }
