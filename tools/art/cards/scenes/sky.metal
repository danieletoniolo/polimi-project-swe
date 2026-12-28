// Where the screens are. variant: 0 the way out, with trucks on it; 1 the yard, by a world with rings; 2 open space, over a world
// item, in the first: where a truck is, how large, which way it goes in degrees clockwise from the right, and its colour in the fraction: .0 red .1 yellow .2 green .3 blue
#define STEP 0.62f
#define FAR 60.0f
#define SHADOWFAR 3.0f
#define SUN normalize(float3(-0.52f,0.62f,0.58f))
#define BACK float3(0.85f,0.10f,-0.51f)
#define SHADE float3(0.36f,0.30f,0.60f)
#define RIMC float3(0.80f,0.88f,1.0f)
#define VIEW 1.0f
#if VARIANT==0
#include_truck
#else
enum { BEAM, PLATE, LAMP, BOX };
struct D { float d; int m; };
inline void add(thread D& a,float d,int m){ if(d<a.d) a=D{d,m}; }
#endif
#if VARIANT==1
// the yard: arms of scaffolding that a ship is built between, a long way off
inline float truss(float3 p,float len,float w){ float x=clamp(p.x,-len,len); float3 q=float3(p.x-x,abs(p.y),abs(p.z)); float rail=length(float3(q.x,q.y-w,q.z-w))-0.0050f; float c=w*2; float k=clamp(round(p.x/c),-floor(len/c),floor(len/c)); float3 r=float3(p.x-k*c,p.y,p.z); float ring=max(max(abs(r.x)-0.0045f,max(abs(r.y),abs(r.z))-w-0.004f),-(max(abs(r.y),abs(r.z))-w+0.005f)); float dg=1e9; { float u=clamp(p.x,-len,len)/c; float f=(fract(u)-0.5f)*c; float s=(int(floor(u))&1)?1.0f:-1.0f; float2 v=float2(f,p.y*s); dg=max(abs(v.x-v.y)*0.7071f-0.0036f,max(abs(abs(p.z)-w)-0.004f,max(abs(p.y)-w,abs(p.x)-len))); } return min(rail,min(ring,dg)); }
inline float3 yard(float3 p){ p-=float3(0.63f,0.32f,0); p.xy=rot(0.13f)*p.xy; p.xz=rot(-0.62f)*p.xz; p.yz=rot(0.34f)*p.yz; return p/0.42f; }
inline D scene(float3 p){ D r{1e9,0}; p=yard(p); if(length(p)>1.1f) return D{(length(p)-0.9f)*0.42f,0}; float3 a=float3(p.xy,abs(p.z));
  for(int k=-1;k<=1;k++) add(r,truss(float3(a.x-0.0f,p.y-0.0f,a.z-0.26f)-float3(0,0.20f*k,0),0.62f,0.026f),BEAM); for(int k=-2;k<=2;k++){ float3 q=float3(p.y,p.x-0.27f*k,a.z-0.26f); add(r,truss(q,0.24f,0.022f),BEAM); add(r,truss(float3(p.z,p.x-0.27f*k,p.y+0.235f),0.26f,0.022f),BEAM); }
  // where they live and work, and a crane
  add(r,cylx(p-float3(-0.80f,0,0),0.120f,0.130f,0.02f),PLATE); add(r,cylx(p-float3(-0.80f,0,0),0.150f,0.022f,0.01f),PLATE+20); add(r,cylx(p-float3(-0.965f,0,0),0.080f,0.040f,0.01f),PLATE+20); add(r,length(p-float3(-1.01f,0,0))-0.052f,LAMP); add(r,box(p-float3(0.70f,0,0),float3(0.060f,0.15f,0.30f),0.02f),PLATE);
  add(r,truss(float3(p.z,p.x-0.13f,p.y-0.262f),0.30f,0.018f),PLATE+20); add(r,box(p-float3(0.13f,0.215f,0.06f),float3(0.030f,0.018f,0.030f),0.006f),BOX); add(r,capsule(p,float3(0.13f,0.20f,0.06f),float3(0.13f,0.08f,0.06f),0.0035f),BEAM);
  // a truck half way through being built
  add(r,box(p-float3(0.02f,-0.03f,0),float3(0.26f,0.075f,0.100f),0.02f),BOX+20); add(r,box(p-float3(0.36f,-0.03f,0),float3(0.070f,0.060f,0.085f),0.03f),BOX+40); add(r,cylx(a-float3(-0.27f,-0.04f,0.135f),0.040f,0.10f,0.01f),PLATE+20); for(int k=-1;k<=2;k++) add(r,length(a-float3(0.27f*k-0.0f,0.245f,0.26f))-0.016f,LAMP+20*(k&1)); r.d*=0.42f; return r; }
#elif VARIANT==2
inline D scene(float3 p){ return D{1e3,0}; }
#endif
#if VARIANT==0
inline float3 local(float3 p,float4 t){ return truck((p-float3(t.xy,0))/t.z,floor(t.w)); }
inline D trucks(float3 p,constant Params& P,device const float4* it,thread int& who){ D r{1e9,0}; who=0; for(uint i=0;i<P.count;i++){ float4 t=it[i]; float b=length(p-float3(t.xy,0))-t.z*1.7f; D e{b+0.15f*t.z,0}; if(b<0){ e=scene(local(p,t)); e.d*=t.z; } if(e.d<r.d){ r=e; who=int(i); } } return r; }
inline float map(float3 p,constant Params& P,device const float4* it){ int w; return min(trucks(p,P,it,w).d,50.0f); }
inline Flat surface(float3 p,float3 n,constant Params& P,device const float4* it){ int w; trucks(p,P,it,w); float4 t=it[w]; int k=int(round(fract(t.w)*10)); float3 tone=k==0?hex(0xE2281E):k==1?hex(0xF8BC1E):k==2?hex(0x2EAA44):hex(0x2680EA),pale=k==0?hex(0xFF6248):k==1?hex(0xFFE66E):k==2?hex(0x78E066):hex(0x66BCFF),deep=k==0?hex(0x8E1420):k==1?hex(0xB06A10):k==2?hex(0x14592E):hex(0x163A8A); Flat f=paint((p-float3(t.xy,0))/t.z,n,floor(t.w),tone,pale,deep); f.id+=w*200; return f; }
#else
inline float map(float3 p,constant Params& P,device const float4* it){ return scene(p).d; }
inline Flat surface(float3 p,float3 n,constant Params& P,device const float4* it){ D r=scene(p); Flat f; f.bright=0.4f; f.emi=0; f.metal=0; f.ink=0; f.id=r.m;
#if VARIANT==1
  int m=r.m%20; float3 q=yard(p); if(m==BEAM){ f.base=hex(0x6C82B8); f.lit=hex(0xC4D6F8); } else if(m==PLATE){ f.base=r.m==PLATE?hex(0x7E90BE):hex(0xE09A2C); f.lit=r.m==PLATE?hex(0xDCE8FF):hex(0xFFE092); if(r.m==PLATE&&q.x<-0.6f){ float a=atan2(q.z,q.y)*3; if(abs(fract(q.x*13)-0.5f)<0.20f&&abs(fract(a)-0.5f)<0.28f) f.emi=hex(0xFFE28A); } } else if(m==LAMP) f.emi=r.m==LAMP?hex(0xFFC24A):hex(0xFF5A48); else { f.base=r.m==BOX?hex(0xE09A2C):r.m==BOX+20?hex(0xB8402E):hex(0xD84A34); f.lit=r.m==BOX?hex(0xFFE092):hex(0xFF8E6C); if(r.m==BOX+20&&abs(fract(q.x*14)-0.5f)<0.07f) f.ink=0.8f; }
  if(m==PLATE&&q.x>0.5f){ float2 e=abs(fract(float2(q.y*9,q.z*7))-0.5f); if(max(e.x,e.y)>0.465f) f.ink=0.75f; if(abs(q.z)>0.24f){ bool k=fract((q.y+q.x)*16)<0.5f; f.base=k?hex(0xE8A422):hex(0x2A2A4A); f.lit=k?hex(0xFFE08A):hex(0x50527A); f.ink=0; } }
  // far away, and seen through what is in between
  f.base=mix(f.base*0.62f,hex(0x24458C),0.34f); f.lit=mix(f.lit*0.62f,hex(0x3A66B4),0.34f);
#endif
  return f; }
#endif
inline void camera(float2 uv,constant Params& P,thread float3& ro,thread float3& rd){ ro=float3(uv*VIEW,12); rd=float3(0,0,-1); }
#include_worlds
// a ring round a world, as an ellipse of bands. far: only the half behind the world, or only the one in front
inline float4 ring(float2 uv,float2 at,float R,float tilt,float flat_,bool behind,float3 sun){ float2 d=rot(tilt)*((uv-at)/R); if((d.y>0)!=behind) return 0; float r=length(float2(d.x,d.y/flat_)); if(r<1.28f||r>2.26f) return 0; float b=(r-1.28f)/0.98f; float px=0.0036f/R; float c=b*7+0.25f*gn(float3(b*9,1,3)); int k=int(floor(c)); float f=fract(c); float3 pal[4]={hex(0xE8C48A),hex(0xB98A62),hex(0xF6DEAE),hex(0x8E6A62)}; float3 o=pal[k&3]; float a=k==3?0.0f:1.0f; if(f<px*7*2.2f||b<px*2.2f||b>1-px*2.2f) { o=INK; a=0.9f; } else if(fract(c*4+0.3f*gn(float3(d*4,2)))<0.16f) o*=0.80f;
  // the shadow the world casts on it
  float2 s=normalize(sun.xy); float2 e=uv-at; float al=dot(e,-s)/R,ac=dot(e,float2(-s.y,s.x))/R; if(al>0&&abs(ac)<0.98f) o=mix(o,INK,0.80f); return float4(o,a); }
inline float4 under(float2 uv,constant Params& P,device const float4* it){ float s=float(P.seed); float3 c;
#if VARIANT==0
  float2 sun=float2(0.10f,0.12f); c=wash(uv*1.15f,s,hex(0x0B0A2C),hex(0x1C1858),hex(0x3A2A8E),hex(0x8A4AC0),hex(0xFFB07A),sun+float2(0,0.9f),-0.02f); c=max(c,dots(uv*1.5f,s,0.8f)*step(lum(c),0.06f));
  float4 w=world(uv,float2(-0.90f,-0.44f),0.46f,1,4,SUN,P,0.07f); c=mix(c,w.rgb*float3(0.86f,0.80f,0.90f),w.a); w=world(uv,float2(0.70f,0.47f),0.085f,3,7,SUN,P); c=mix(c,w.rgb,w.a);
#elif VARIANT==1
  c=wash(uv*1.10f,s,hex(0x060A26),hex(0x0E1C4E),hex(0x1C3C86),hex(0x3E78C8),hex(0xA8DCFF),float2(0.75f,1.2f),-0.06f); c=max(c,dots(uv*1.5f,s,0.8f)*step(lum(c),0.06f));
  float2 at=float2(-0.88f,-0.12f); float R=0.42f; float3 sun=normalize(float3(0.62f,0.55f,0.40f)); float3 dim=float3(0.44f,0.39f,0.58f); float4 g=ring(uv,at,R,0.30f,0.20f,true,sun); c=mix(c,g.rgb*dim,g.a); float4 w=world(uv,at,R,1,3,sun,P,0.07f); c=mix(c,w.rgb*dim,w.a); g=ring(uv,at,R,0.30f,0.20f,false,sun); c=mix(c,g.rgb*dim,g.a);
#else
  c=wash(uv*1.05f,s,hex(0x0D0829),hex(0x241150),hex(0x4C1E84),hex(0x9A3CB4),hex(0xF6A8DE),float2(-0.70f,0.95f),0.03f); c=max(c,dots(uv*1.5f,s,0.8f)*step(lum(c),0.06f));
  float4 w=world(uv,float2(0.06f,-2.40f),2.00f,3,5,normalize(float3(-0.30f,0.34f,-0.89f)),P,0.022f); { float r=length(uv-float2(0.06f,-2.40f))/2.00f; if(r<1) w.rgb*=r>0.9935f+0.0012f*gn(float3(uv*9,3))?float3(0.90f,0.86f,1.0f):r>0.984f+0.003f*gn(float3(uv*7,5))?float3(0.42f,0.36f,0.66f):float3(0.17f,0.13f,0.34f); } c=mix(c,w.rgb,w.a); w=world(uv,float2(0.385f,0.500f),0.056f,0,2,normalize(float3(-0.62f,0.52f,0.45f)),P); c=mix(c,w.rgb*0.8f,w.a);
#endif
  return float4(c,1); }
inline float4 front(float2 uv,float4 c,float dep,constant Params& P,device const float4* it){ return c; }
