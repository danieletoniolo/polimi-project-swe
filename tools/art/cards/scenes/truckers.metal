// The four who fly, each leaning out of a porthole of their colour.
// variant: 0 red, a beard under a cap; 1 yellow, a robot with a beacon; 2 green, a lizard on the radio; 3 blue, a pilot with goggles
// 4 is the icon of the game: the red one again, nearer, in a frame of the same sheet metal as the title
#if VARIANT==4
#undef VARIANT
#define VARIANT 0
#define ICON
#endif
#define STEP 0.62f
#define FAR 30.0f
#define SHADOWFAR 5.0f
#define SUN float3(-0.5080f,0.7112f,0.4861f)
#define BACK float3(0.85f,0.10f,-0.51f)
#define SHADE float3(0.44f,0.34f,0.58f)
#define RIMC float3(0.80f,0.88f,1.0f)
#define VIEW 1.35f
#define HOLE float2(0,-0.16f)
#define RADIUS 1.03f
#define RIM 0.145f
// what something is made of; what follows the last is told apart only by the line around it
enum { SKIN, COAT, LINING, WHITE, DARK, METAL, GOLD, HAIR, CAP, PANEL, GLASS, LIGHT, SPIKE, BELLY, STRAP, LIPS, IRIS };
struct D { float d; int m; };
inline void add(thread D& a,float d,int m){ if(d<a.d) a=D{d,m}; }
inline float egg3(float3 p,float3 r){ float a=length(p/r),b=length(p/(r*r)); return a*(a-1)/max(b,1e-4f); }
inline float horn(float3 p,float3 a,float3 b,float r){ float3 pa=p-a,ba=b-a; float h=sat1(dot(pa,ba)/dot(ba,ba)); return (length(pa-ba*h)-r*(1-0.92f*h))*0.85f; }
inline float3 side(float3 p){ return float3(abs(p.x),p.yz); }
// from the page to the head, which looks a little to one side
inline float3 head(float3 p){
#if VARIANT==0
  p-=float3(0.02f,0.20f,0.05f); p.xy=rot(0.05f)*p.xy; p.xz=rot(0.34f)*p.xz; p.yz=rot(0.06f)*p.yz;
#elif VARIANT==1
  p-=float3(0,0.17f,0.05f); p.xy=rot(-0.07f)*p.xy; p.xz=rot(-0.36f)*p.xz; p.yz=rot(-0.04f)*p.yz;
#elif VARIANT==2
  p-=float3(-0.04f,0.20f,0.0f); p.xy=rot(0.06f)*p.xy; p.xz=rot(0.52f)*p.xz; p.yz=rot(-0.05f)*p.yz;
#else
  p-=float3(0,0.16f,0.05f); p.xy=rot(-0.08f)*p.xy; p.xz=rot(-0.34f)*p.xz; p.yz=rot(0.03f)*p.yz;
#endif
  return p; }
inline float strands(float3 h,float n,float s){ return 0.022f*sin(atan2(h.x,h.z+0.25f)*n+6*gn(h*2.1f+s)+h.y*3.5f); }
#ifdef ICON
#define EDGE 0.150f
#define NEAR 1.09f
#define MIDDLE float2(0,0.06f)
inline float frame(float2 p){ return box2(p-MIDDLE,float2(1.05f-0.32f))-0.32f; }
#endif
inline D scene(float3 p){ D r{1e9,0}; float3 a=side(p),h=head(p),b=side(h);
  // the coat, the same cut for whoever has shoulders
  float body=smin(egg3(p-float3(0,-1.18f,-0.08f),float3(0.80f,0.62f,0.46f)),egg3(a-float3(0.66f,-1.02f,-0.08f),float3(0.36f,0.34f,0.34f)),0.22f);
#if VARIANT==0
  body-=0.05f; r=D{body,COAT}; add(r,box(p-float3(0,-1.25f,0.44f),float3(0.030f,0.36f,0.05f),0.015f),METAL);
  { float3 q=p-float3(0,-0.60f,0.04f); q.yz=rot(-0.35f)*q.yz; add(r,length(float2(length(q.xz*float2(0.80f,1))-0.42f,(q.y+0.06f)*0.8f))-0.155f+0.022f*gn(p*9),LINING); }
  float skull=smin(egg3(h-float3(0,0.06f,0),float3(0.49f,0.54f,0.50f)),egg3(h-float3(0,-0.22f,0.06f),float3(0.42f,0.34f,0.42f)),0.14f);
  skull=smin(skull,egg3(b-float3(0.24f,-0.10f,0.38f),float3(0.15f,0.11f,0.12f)),0.08f); add(r,skull,SKIN); add(r,egg3(h-float3(0,-0.075f,0.56f),float3(0.135f,0.120f,0.130f)),SPIKE); add(r,egg3(b-float3(0.51f,0.00f,-0.02f),float3(0.08f,0.14f,0.09f)),SKIN);
  // the beard is locks laid over one another, longer in the middle, in front of the collar
  { float d=egg3(h-float3(0,-0.40f,0.10f),float3(0.47f,0.36f,0.42f)); d=smin(d,egg3(b-float3(0.455f,-0.02f,0.03f),float3(0.085f,0.30f,0.16f)),0.10f);
    for(int i=0;i<11;i++){ float t=(float(i)-5)/5,u=t*1.45f,row=float(i&1); float3 o=float3(0.42f*sin(u),-0.42f-0.10f*row,0.10f+0.40f*cos(u)*(1-0.12f*row)); float len=(0.46f-0.24f*t*t)*(0.86f+0.28f*h33(int3(i,3,9)).x); float3 e=o+float3(0.10f*sin(u)+0.05f*(h33(int3(i,5,9)).x-0.5f),-len,0.06f+0.04f*row); float3 q=h; q.x+=0.030f*sin((h.y+0.3f)*9+float(i)*1.7f); d=smin(d,horn(q,o,e,0.150f),0.045f); }
    d=smax(d,-egg3(h-float3(0,-0.02f,0.52f),float3(0.355f,0.27f,0.40f)),0.05f); add(r,(d+0.010f*gn(h*float3(16,3,16)))*0.8f,HAIR); }
  { float3 q=b; q.y+=0.045f*sin(b.x*9.0f); add(r,(horn(q,float3(0.075f,-0.215f,0.57f),float3(0.42f,-0.235f,0.44f),0.115f)+0.008f*gn(h*float3(5,22,5)))*0.8f,HAIR+20); } add(r,egg3(h-float3(0.02f,-0.345f,0.53f),float3(0.150f,0.055f,0.06f)),DARK);
  add(r,(capsule(b,float3(0.09f,0.185f,0.50f),float3(0.32f,0.200f,0.40f),0.050f)+0.4f*strands(h,40,3))*0.8f,HAIR+20);
  { float crown=egg3(h-float3(0,0.26f,-0.02f),float3(0.565f,0.60f,0.580f)); crown=smax(crown,0.25f-h.y,0.05f); add(r,crown,CAP); add(r,egg3(h-float3(0,0.865f,-0.02f),float3(0.075f,0.035f,0.075f)),CAP+20);
    float3 q=h-float3(0,0.30f,0.46f); q.y+=0.55f*q.x*q.x-0.26f*q.z; float peak=max(abs(q.y)-0.030f,(length(q.xz/float2(0.53f,0.50f))-1)*0.44f)-0.012f; add(r,peak*0.75f,CAP+20); }
  { float3 q=h-float3(0.12f,-0.375f,0.58f); add(r,capsule(q,float3(0),float3(0.27f,0.035f,0.22f),0.019f),GOLD); }
#elif VARIANT==1
  { float chest=box(p-float3(0,-1.16f,-0.05f),float3(0.66f,0.56f,0.40f),0.20f); r=D{chest,COAT}; add(r,length(a-float3(0.80f,-0.90f,-0.05f))-0.290f,METAL); add(r,max(length(a-float3(0.80f,-0.88f,-0.05f))-0.335f,-(a.y+0.86f)),COAT+20); }
  add(r,box(p-float3(0.28f,-1.00f,0.36f),float3(0.17f,0.11f,0.04f),0.03f),DARK); for(int i=0;i<3;i++) add(r,length(p-float3(0.18f+0.10f*i,-1.00f,0.405f))-0.034f,LIGHT+20*i);
  { float y=clamp(round((p.y+0.52f)/0.105f),-1.0f,1.0f); add(r,length(float2(length(p.xz)-0.26f,p.y+0.52f-y*0.105f))-0.060f,METAL); add(r,cyly(p-float3(0,-0.52f,0),0.25f,0.20f,0.01f),DARK); }
  float skull=box(h-float3(0,0.12f,0),float3(0.56f,0.44f,0.46f),0.17f); skull=smin(skull,box(h-float3(0,-0.24f,0.05f),float3(0.42f,0.18f,0.40f),0.10f),0.06f); add(r,skull,CAP);
  add(r,box(h-float3(0,0.36f,0),float3(0.585f,0.045f,0.485f),0.04f),METAL); 
  { float3 q=b-float3(0.255f,0.13f,0.48f); add(r,max(cylz(q,0.225f,0.12f,0.03f),0.165f-length(q.xy)),METAL+20); add(r,length(q-float3(0,0,-0.12f))-0.205f,GLASS); add(r,max(box(q-float3(0,0.17f,0.075f),float3(0.255f,0.07f,0.10f),0.03f),-9.0f),CAP+20); }
  { float3 q=h-float3(0,-0.25f,0.44f); add(r,box(q,float3(0.27f,0.095f,0.06f),0.03f),DARK); float x=clamp(round(q.x/0.088f),-2.0f,2.0f); add(r,box(q-float3(x*0.088f,0,0.045f),float3(0.022f,0.105f,0.03f),0.012f),METAL+20); }
  add(r,cylx(b-float3(0.60f,0.10f,0),0.150f,0.07f,0.03f),METAL); add(r,cylx(b-float3(0.68f,0.10f,0),0.085f,0.05f,0.02f),GOLD); add(r,capsule(h,float3(0.69f,0.14f,0),float3(0.80f,0.74f,-0.05f),0.022f),METAL); add(r,length(h-float3(0.805f,0.78f,-0.05f))-0.062f,GOLD);
  { float3 q=h-float3(-0.10f,0.58f,0); add(r,cyly(q,0.225f,0.050f,0.02f),DARK); float lamp=smax(cyly(q-float3(0,0.14f,0),0.170f,0.14f,0.05f),length(q-float3(0,0.08f,0))-0.235f,0.04f); add(r,lamp,LIGHT); }
#elif VARIANT==2
  body-=0.02f; r=D{body,COAT}; add(r,box(p-float3(0,-1.25f,0.42f),float3(0.026f,0.36f,0.05f),0.015f),METAL);
  add(r,smin(capsule(p,float3(0,-1.0f,-0.02f),float3(-0.02f,-0.10f,-0.05f),0.300f),egg3(p-float3(0,-0.62f,0.16f),float3(0.30f,0.26f,0.22f)),0.1f),SKIN);
  { float3 q=p-float3(0,-0.665f,0.03f); q.yz=rot(-0.30f)*q.yz; float an=atan2(q.x,q.z); add(r,length(float2(length(q.xz*float2(0.92f,1))-0.355f,(q.y+0.02f*sin(an*5))*0.72f))-0.105f-0.014f*sin(an*7+q.y*16),STRAP);
    float3 t=p-float3(0,-0.76f,0.40f); t.yz=rot(0.16f)*t.yz; float bib=max(max(abs(t.x)-0.36f*(1+t.y/0.46f),t.y-0.06f),abs(t.z-0.035f*sin(t.x*17)+0.35f*t.x*t.x)-0.030f)-0.018f; add(r,bib*0.7f,STRAP+20); }
  float skull=egg3(h-float3(0,0.13f,-0.06f),float3(0.50f,0.46f,0.50f)); skull=smin(skull,egg3(h-float3(0,-0.10f,0.42f),float3(0.38f,0.235f,0.50f)),0.20f); skull=smin(skull,egg3(b-float3(0.30f,0.35f,0.12f),float3(0.21f,0.20f,0.22f)),0.10f); add(r,skull,SKIN);
  add(r,egg3(h-float3(0,-0.255f,0.32f),float3(0.36f,0.165f,0.50f)),BELLY);
  { float3 q=b-float3(0.325f,0.385f,0.215f); add(r,length(q)-0.185f,WHITE); float lid=max(length(q)-0.212f,-(q.y*0.86f+q.z*0.36f-0.055f)); add(r,lid,SKIN+20); }
  for(int i=0;i<5;i++){ float t=-0.35f+0.62f*i; float3 o=float3(0,0.12f+0.42f*cos(t),-0.08f-0.42f*sin(t)); if(i>0) add(r,horn(h,o,float3(0,0.12f+(0.78f-0.05f*i)*cos(t-0.12f),-0.08f-(0.78f-0.05f*i)*sin(t+0.25f)),0.125f),SPIKE+20*(i&1)); } add(r,horn(h,float3(0,0.52f,0.10f),float3(0,0.86f,0.02f),0.115f),SPIKE);
  // on the radio
  { float3 q=h-float3(0,0.12f,-0.10f); add(r,max(abs(length(q.xy*float2(1,0.96f))-0.560f)-0.022f,max(abs(q.z)-0.060f,-q.y))-0.010f,METAL); add(r,cylx(b-float3(0.545f,0.06f,-0.10f),0.185f,0.075f,0.035f),DARK); add(r,cylx(b-float3(0.625f,0.06f,-0.10f),0.120f,0.030f,0.02f),GOLD); float3 u=float3(-h.x,h.yz); add(r,capsule(u,float3(0.60f,-0.04f,-0.02f),float3(0.52f,-0.32f,0.52f),0.022f),METAL); add(r,egg3(u-float3(0.44f,-0.335f,0.66f),float3(0.085f,0.070f,0.110f)),DARK+20); }
#else
  r=D{body,COAT}; add(r,box(p-float3(0,-1.25f,0.40f),float3(0.026f,0.36f,0.05f),0.015f),METAL); add(r,capsule(p,float3(0,-0.80f,-0.02f),float3(0,-0.20f,0.0f),0.170f),SKIN);
  { float3 q=p-float3(0,-0.665f,0.02f); q.yz=rot(-0.42f)*q.yz; add(r,length(float2(length(q.xz*float2(0.84f,1))-0.40f,q.y*0.72f))-0.150f+0.030f*gn(p*8)+0.012f*gn(p*19),LINING); }
  // hair behind, tied under the scarf
  { float3 c=h-float3(0,0.10f,-0.30f); float puff=egg3(c,float3(0.66f,0.56f,0.44f)); puff=smin(puff,egg3(b-float3(0.52f,-0.20f,-0.20f),float3(0.24f,0.32f,0.26f)),0.12f); float3 v=cells(h*5.6f+2); add(r,(puff+0.11f*(v.x-0.40f))*0.62f,HAIR); }
  float skull=smin(egg3(h-float3(0,0.12f,0),float3(0.435f,0.48f,0.45f)),egg3(h-float3(0,-0.20f,0.10f),float3(0.300f,0.285f,0.33f)),0.17f); skull=smin(skull,egg3(b-float3(0.20f,-0.095f,0.31f),float3(0.13f,0.10f,0.11f)),0.09f); skull=smin(skull,smin(capsule(h,float3(0,0.05f,0.44f),float3(0,-0.055f,0.505f),0.035f),egg3(h-float3(0,-0.075f,0.49f),float3(0.075f,0.050f,0.060f)),0.04f),0.05f); add(r,skull,SKIN);
  add(r,egg3(b-float3(0.440f,-0.02f,0.0f),float3(0.06f,0.11f,0.07f)),SKIN); { float3 q=b-float3(0.465f,-0.225f,0.04f); add(r,length(float2(length(q.xy)-0.090f,q.z))-0.024f,GOLD); }
  { float cloth=egg3(h-float3(0,0.20f,-0.04f),float3(0.500f,0.500f,0.520f)); cloth=smax(cloth,0.285f-h.y+0.20f*(h.z-0.3f)*step(h.z,0.3f)+0.12f*h.x*h.x,0.03f); add(r,cloth,CAP); float3 k=h-float3(0.50f,0.40f,-0.12f); add(r,egg3(k,float3(0.10f,0.10f,0.10f)),CAP+20); add(r,horn(k,float3(0.02f,0,0),float3(0.36f,0.20f,-0.05f),0.105f),CAP); add(r,horn(k,float3(0.02f,0,0),float3(0.38f,-0.12f,0.0f),0.105f),CAP+20); }
  { float band=max(abs(length((h.xz+float2(0,0.03f))/float2(0.505f,0.545f))-1)*0.5f-0.022f,abs(h.y-0.44f+0.10f*(h.z-0.4f))-0.055f)-0.010f; add(r,band*0.8f,STRAP); float3 q=b-float3(0.205f,0.485f,0.455f); q.yz=rot(-0.36f)*q.yz; q.xz=rot(0.30f)*q.xz; add(r,max(cylz(q,0.200f,0.070f,0.025f),0.140f-length(q.xy)),METAL); add(r,length(q-float3(0,0,-0.15f))-0.215f,GLASS); add(r,box(h-float3(0,0.475f,0.53f),float3(0.05f,0.028f,0.03f),0.015f),METAL+20); }
#endif
  // the porthole ends what is below, not what leans out of it
#ifdef ICON
  r.d=max(r.d,min(frame(p.xy)+EDGE,-0.10f-p.y)); return r; }
#else
  r.d=max(r.d,min(length(p.xy-HOLE)-RADIUS,HOLE.y+0.12f-p.y)); return r; }
#endif
inline float map(float3 p,constant Params& P,device const float4* it){ return scene(p).d; }

#if VARIANT==0
#define TONE hex(0xDC2A22)
#define PALE hex(0xFF7E62)
#define DEEP hex(0x7E1220)
#elif VARIANT==1
#define TONE hex(0xF6B41C)
#define PALE hex(0xFFEB8C)
#define DEEP hex(0xA8620E)
#elif VARIANT==2
#define TONE hex(0x2C9E40)
#define PALE hex(0x96EC7E)
#define DEEP hex(0x12502C)
#else
#define TONE hex(0x2478DE)
#define PALE hex(0x86CCFF)
#define DEEP hex(0x14357E)
#endif

// an eye as a pen does it: e is from its middle, x growing away from the nose
inline bool eye(thread Flat& f,float2 e,float2 r,float look,float3 iris,float lid){ float k=length(e/r); if(k>1||e.y>lid*r.y+0.25f*e.x) return false; f.bright=1; f.metal=0; f.ink=0; float2 q=e-float2(look,-0.004f); float i=length(q); f.base=f.lit=hex(0xFFFBEE); f.id=WHITE+60; if(i<r.y*0.86f){ f.base=f.lit=iris; f.id=IRIS+60; } if(i<r.y*0.46f) f.base=f.lit=INK; if(length(q-float2(-0.30f,0.36f)*r.y)<r.y*0.24f) f.base=f.lit=float3(1); f.emi=max(f.base,float3(0.03f)); return true; }
inline void rubbed(thread Flat& f,float3 p,float3 n,float amount){ float w=gn(p*11)*0.7f+fbm(p*3,3); if(w>0.62f-0.3f*amount){ f.base=hex(0xAAB4CC); f.lit=float3(1); } else if(w>0.585f-0.3f*amount) f.ink=max(f.ink,0.7f); }
inline Flat surface(float3 p,float3 n,constant Params& P,device const float4* it){ D r=scene(p); Flat f; f.bright=0.35f; f.emi=0; f.metal=0; f.ink=0; f.id=r.m; int m=r.m%20; float3 h=head(p),b=side(h); float n1=fbm(p*3,3),n3=gn(p*11);
  if(m==COAT){ f.base=TONE; f.lit=PALE; f.bright=0.3f; if(n1>0.24f) f.base=mix(TONE,DEEP,0.35f);
#if VARIANT==1
    if(abs(abs(p.x)-0.52f)<0.012f&&p.y<-0.70f) f.ink=0.8f; if(p.y<-0.98f&&p.x<0.02f&&p.x>-0.46f&&p.z>0){ bool s=fract((p.x+p.y)*4.4f)<0.5f; if(s) f.base=hex(0x2A2234); if(s) f.lit=hex(0x6A5E80); if(p.y>-1.0f||p.x>0.0f||p.x<-0.44f) f.ink=0.85f; } else rubbed(f,p,n,0.35f);
#else
    float2 a=float2(abs(p.x),p.y); float s=abs(a.x-0.42f-0.20f*sin((a.y+0.5f)*2.2f)); if(s<0.010f&&p.z>0) f.ink=0.8f; if(abs(s-0.030f)<0.006f&&fract(p.y*13)<0.6f&&p.z>0) f.ink=0.6f;
    float2 c=p.xy-float2(-0.545f,-0.86f); if(p.z>0){ float k=length(c)-0.115f; if(k<0){ f.base=hex(0xF6EBCB); f.lit=float3(1); f.id=PANEL+40; float id; float g=atan2(c.x,c.y),q=length(c); (void)id; if(q<0.070f+0.026f*cos(g*5)) f.base=f.lit=VARIANT==2?hex(0xF08A1E):TONE; } }
    float fold=gn(float3(p.x*4+p.y*2,p.y*7,p.z*4)); if(abs(fold-0.36f)<0.022f) f.ink=max(f.ink,0.55f);
#endif
  }
  else if(m==LINING){ f.base=hex(0xEAD9B4); f.lit=float3(1.0f,0.98f,0.90f); f.bright=0.6f; float3 v=cells(p*9.0f); if(v.y-v.x<0.055f&&n3>-0.15f) f.ink=0.55f;
  }
  else if(m==METAL){ f.base=hex(0xA9B4CC); f.lit=float3(1); f.metal=0.45f; if(VARIANT!=1&&abs(p.x)<0.04f&&p.y<-0.5f){ f.metal=0; f.ink=fract(p.y*17)<0.4f?0.8f:0.0f; } }
  else if(m==GOLD){ f.base=hex(0xE9A021); f.lit=hex(0xFFEFA6); f.bright=0.6f; }
  else if(m==DARK){ f.base=hex(0x2C2440); f.lit=hex(0x6E6496); f.bright=0.2f; if(VARIANT==2&&r.m>20&&fract(h.z*22)<0.28f) f.ink=0.9f; }
  else if(m==STRAP){ f.base=hex(0x7A4326); f.lit=hex(0xD08A54);
#if VARIANT==2
    f.base=hex(0xE2621C); f.lit=hex(0xFFBE66); f.bright=0.4f; float2 g=p.xy*8.5f; g.x+=0.5f*fmod(abs(floor(g.y)),2.0f); g=fract(g)-0.5f; if(length(g)<0.20f){ f.base=hex(0xFFF1CF); f.lit=float3(1); }
#endif
  }
  else if(m==GLASS){ float e=n.y*0.8f-n.x*0.5f+0.06f*gn(p*3);
#if VARIANT==1
    float2 q=b.xy-float2(0.255f,0.13f); float l=length(q); f.base=f.lit=l<0.055f?hex(0xFFFDE8):l<0.105f?hex(0x7DF4FF):l<0.130f?hex(0x1E9FD0):hex(0x123A5C); if(length(float2(h.x-sign(h.x)*0.255f+0.070f,h.y-0.205f))<0.030f) f.base=f.lit=float3(1); f.emi=f.base;
#else
    f.base=e>0.42f?hex(0xFFD978):e>0.02f?hex(0xF08A2C):hex(0x8E3420); f.lit=f.base; if(abs(e-0.62f)<0.09f) f.base=f.lit=float3(1,0.98f,0.88f); f.emi=f.base;
#endif
  }
  else if(m==LIGHT){ if(r.m==LIGHT){ float e=dot(n,normalize(float3(-0.35f,0.35f,0.87f))); f.emi=e>0.90f?hex(0xFFFBD8):e>0.62f?hex(0xFFD24A):hex(0xFF8A14); if(VARIANT==1&&abs(fract(p.x*9)-0.5f)<0.05f) f.emi=hex(0xE86A08); } else f.emi=r.m==LIGHT+20?hex(0xFF5A44):hex(0x6CF08A); }
#if VARIANT==0
  else if(m==HAIR){ f.base=hex(0xC2541A); f.lit=hex(0xFFB45C); if(r.m>20){ f.base=hex(0xAA4414); } float s=gn(float3(atan2(h.x,h.z+0.25f)*8+0.5f*sin(h.y*8),h.y*1.8f,2)); if(abs(s-0.10f)<0.020f&&n1>-0.12f) f.ink=0.6f; }
  else if(m==CAP){ f.base=TONE; f.lit=PALE; if(r.m==CAP){ float x=h.x,y=h.y; if(h.z>0.05f&&abs(x)<0.335f-0.25f*(y-0.3f)){ f.base=hex(0xF6EBCB); f.lit=float3(1); f.bright=0.6f; f.id=PANEL+40; float2 c=float2(x,y-0.565f); float g=atan2(c.x,c.y),q=length(c); if(q<0.158f){ f.base=f.lit=TONE; f.id=PANEL+60; } if(q<0.078f+0.030f*cos(g*5)){ f.base=f.lit=hex(0xFFE27A); f.id=PANEL+80; } } else { float2 g=fract(float2(atan2(h.x,h.z)*9,h.y*17))-0.5f; if(length(g)<0.17f) f.ink=0.55f; } if(h.y<0.290f) f.ink=0.9f; } else { float3 q=h-float3(0,0.30f,0.46f); float e=length(q.xz/float2(0.53f,0.50f)); if(abs(e-0.88f)<0.014f||abs(e-0.76f)<0.014f) f.ink=0.7f; if(n.y<0) f.base*=0.6f; } }
  else if(m==SKIN||m==SPIKE){ f.base=hex(0xE79C72); f.lit=hex(0xFFDCB4); f.bright=0.55f; if(m==SPIKE){ f.base=hex(0xE07A5A); f.id=SKIN; } if(length(b.xy-float2(0.27f,-0.10f))<0.105f&&h.z>0.2f) f.base=hex(0xDE7456); if(h.z>0.2f) eye(f,float2(b.x-0.205f,h.y-0.075f),float2(0.098f,0.082f),h.x>0?0.022f:-0.022f,hex(0x3B7A54),0.70f); float2 q=float2(b.x-0.20f,h.y+0.030f); if(h.z>0.2f&&abs(length(q)-0.105f)<0.008f&&q.y<-0.062f) f.ink=0.7f; }
#elif VARIANT==1
  else if(m==CAP){ f.base=TONE; f.lit=PALE; f.bright=0.45f; if(r.m==CAP){ if(abs(abs(h.x)-0.46f)<0.010f&&h.y<0.28f) f.ink=0.7f; float2 q=float2(b.x-0.50f,h.y-0.24f); if(length(q)<0.026f) f.ink=0.8f; q=float2(b.x-0.50f,h.y+0.02f); if(length(q)<0.026f) f.ink=0.8f; if(h.y<-0.115f&&h.y>-0.140f) f.ink=0.75f; } rubbed(f,h*1.2f,n,0.55f); }
#elif VARIANT==2
  else if(m==WHITE){ f.base=hex(0xFFE99A); f.lit=float3(1,0.98f,0.86f); f.bright=0.8f; float3 q=b-float3(0.325f,0.385f,0.215f); float3 g=normalize(float3(h.x>0?0.10f:-0.30f,-0.02f,0.93f)); if(h.x<0) g.x=-0.30f*-1; float c=dot(normalize(q),normalize(float3(h.x>0?0.02f:0.34f,0.02f,0.90f))); (void)g; if(c>0.885f){ f.base=f.lit=hex(0xF2781A); f.id=IRIS+40; } float2 u=normalize(q).xy-normalize(float3(h.x>0?0.02f:0.34f,0.02f,0.90f)).xy; if(length(u*float2(2.6f,1))<0.40f) f.base=f.lit=INK; if(length(u-float2(-0.16f,0.20f))<0.085f) f.base=f.lit=float3(1); f.emi=max(f.base,float3(0.03f)); }
  else if(m==SPIKE){ f.base=hex(0xF08A1E); f.lit=hex(0xFFDC7C); f.bright=0.5f; if(fract(length(h-float3(0,0.12f,-0.08f))*17)<0.22f) f.ink=0.45f; }
  else if(m==BELLY){ f.base=hex(0xE6E08A); f.lit=hex(0xFFFFD2); f.bright=0.6f; }
  else if(m==SKIN){ f.base=hex(0x6CC63C); f.lit=hex(0xD2FA86); f.bright=0.5f; float3 v=cells(h*float3(5.2f,5.2f,5.2f)); if(h.y>-0.02f&&r.m==SKIN){ if(v.x<0.26f&&v.z>0.35f) f.base=hex(0x3C9A34); else if(abs(v.x-0.27f)<0.016f&&v.z>0.35f) f.ink=0.6f; } if(r.m>20) f.base=hex(0x4FAE38); if(p.y<-0.2f&&p.z>0.05f&&abs(p.x+0.01f)<0.17f+0.02f*sin(p.y*16)){ f.base=hex(0xE6E08A); f.lit=hex(0xFFFFD2); f.id=BELLY+40; if(fract(p.y*8)<0.14f) f.ink=0.6f; } float2 q=float2(b.x-0.115f,h.y-0.005f); if(h.z>0.7f&&length(q*float2(1,1.5f))<0.034f) f.ink=1; }
#else
  else if(m==HAIR){ f.base=hex(0x4A2450); f.lit=hex(0xA868B4); float3 v=cells(h*5.6f+2); if(v.x>0.30f&&v.x<0.345f&&n3>-0.2f) f.ink=0.7f; if(v.y-v.x<0.07f) f.ink=0.85f; }
  else if(m==CAP){ f.base=TONE; f.lit=PALE; float2 g=float2(atan2(h.x,h.z+0.2f)*2.7f,h.y*3.4f); g.x+=0.5f*fmod(abs(floor(g.y)),2.0f); g=fract(g)-0.5f; if(length(g)<0.21f&&r.m==CAP){ f.base=f.lit=hex(0xF4F8FF); f.bright=0.7f; } if(h.y<0.335f-0.12f*(0.4f-h.z)*step(h.z,0.3f)&&h.z>0.1f&&n.z>0.2f&&h.y<0.32f) f.ink=0.5f; }
  else if(m==SKIN){ f.base=hex(0xB0693E); f.lit=hex(0xF4BC84); f.bright=0.5f; if(length(b.xy-float2(0.235f,-0.085f))<0.090f&&h.z>0.15f) f.base=hex(0xB85A3E);
    if(h.z>0.12f){ float2 e=float2(b.x-0.180f,h.y-0.085f); if(!eye(f,e,float2(0.100f,0.082f),h.x>0?-0.024f:0.024f,hex(0x2F8E86),0.74f)){ float k=length(e/float2(0.100f,0.082f)); if((k<1.30f&&e.y>0.018f)||(e.x>0.07f&&e.x<0.165f&&abs(e.y-0.050f-0.45f*(e.x-0.07f))<0.020f*(1-(e.x-0.07f)/0.10f))){ f.base=f.lit=INK; f.emi=float3(0.021f,0.02f,0.03f); f.id=DARK+60; }
        float2 w=e-float2(0.005f,0.150f-0.75f*e.x*e.x); if(abs(w.y)<0.024f*(1.1f-abs(w.x)*5)&&abs(w.x)<0.125f){ f.base=f.lit=hex(0x3A1A3C); f.emi=float3(0.03f,0.018f,0.035f); f.id=DARK+80; } }
      // half a smile, higher on one side
      float2 q=float2(h.x,h.y+0.262f-0.10f*h.x-1.5f*h.x*h.x); if(h.z>0.2f&&abs(q.x)<0.145f){ float up=0.040f*(1-pow(abs(q.x)/0.145f,2.0f))*(1+0.35f*cos(q.x*28)),lo=0.052f*(1-pow(abs(q.x)/0.125f,2.0f)); if(q.y<up&&q.y>-lo){ f.base=q.y>0?hex(0xA8283E):hex(0xD2405A); f.lit=hex(0xFF9AA8); f.id=LIPS+60; if(abs(q.y)<0.009f) f.ink=1; } if(abs(abs(q.x)-0.140f)<0.012f&&abs(q.y)<0.022f) f.ink=1; } 
      if(length(h.xy-float2(0.215f,-0.225f))<0.014f) f.ink=0.9f; } }
#endif
  else { f.base=hex(0xDDE5F2); f.lit=float3(1); }
  return f; }
#ifdef ICON
inline void camera(float2 uv,constant Params& P,thread float3& ro,thread float3& rd){ ro=float3(uv*NEAR+MIDDLE,12); rd=float3(0,0,-1); }
inline float4 under(float2 uv,constant Params& P,device const float4* it){ float2 q=uv*NEAR+MIDDLE; float d=frame(q),line=0.024f; if(d>0) return 0; if(d>-line||abs(d+EDGE)<line*0.6f) return float4(INK,1);
  if(d>-EDGE){ // sheet metal: which way each side of it looks, a bright edge, and its rivets
    float2 n=normalize(float2(frame(q+float2(0.004f,0))-frame(q-float2(0.004f,0)),frame(q+float2(0,0.004f))-frame(q-float2(0,0.004f)))+1e-5f); float l=dot(n,float2(-0.58f,0.81f))+0.12f*gn(float3(q*3,1)); float3 c=l>0.45f?hex(0xFFDC5A):l>-0.45f?hex(0xFBA41A):hex(0xDE6A12); float u=-d/EDGE; if(u<0.36f) c=l>-0.2f?hex(0xFFF1A8):hex(0xFFB63A); if(abs(u-0.36f)<0.035f) c=INK;
    float2 a=abs(q-MIDDLE); float2 b=a.x>a.y?a:a.yx; float at=clamp(round(b.y/0.30f),0.0f,2.0f)*0.30f; float2 v=(a.x>a.y?float2(b.x-0.955f,b.y-at):float2(b.y-at,b.x-0.955f)); float k=length(v); if(k<0.036f) c=k>0.024f?INK:dot(v*sign(q-MIDDLE),float2(-0.7f,0.7f))>0.0f?hex(0xFFF6CC):hex(0xB85E10); return float4(c,1); }
  float3 c=wash(uv*1.1f,23,hex(0x120A33),hex(0x2C1560),hex(0x5B2391),hex(0xA445BC),hex(0xF29AD8),float2(-0.9f,1.5f),0.06f); c=max(c,dots(uv*1.4f,5,0.55f)); if(d>-EDGE-0.055f&&q.y>MIDDLE.y-0.2f) c*=0.45f; return float4(c,1); }
#else
inline void camera(float2 uv,constant Params& P,thread float3& ro,thread float3& rd){ ro=float3(uv*VIEW,12); rd=float3(0,0,-1); }
// the porthole: night inside, lit in the colour of who is there, and a ring with its bolts
inline float4 under(float2 uv,constant Params& P,device const float4* it){ float2 q=uv*VIEW-HOLE; float r=length(q),out=RADIUS+RIM; if(r>out) return 0; float line=0.026f; if(r>out-line||abs(r-RADIUS)<line*0.5f) return float4(INK,1); float2 d=q/max(r,1e-3f); float l=dot(d,normalize(float2(-0.58f,0.81f)));
  if(r>RADIUS){ float u=(r-RADIUS)/RIM; float side=l*(u-0.45f)*2.0f; float3 c=TONE; if(side>0.16f+0.10f*gn(float3(q*3,1))) c=PALE; if(side<-0.20f+0.10f*gn(float3(q*3,4))) c=mix(TONE,DEEP,0.75f); float a=atan2(q.y,q.x)/(2*PI)*12; float2 b=float2((fract(a)-0.5f)*2*PI*(RADIUS+RIM*0.45f)/12,r-RADIUS-RIM*0.45f); float e=length(b); if(e<0.040f) c=e>0.026f?INK:(b.x-b.y<0?float3(1.0f,0.97f,0.9f):PALE); return float4(c,1); }
  float g=length(q-float2(-0.30f,0.42f))+0.16f*gn(float3(q*2.1f,3)); float3 c=DEEP*0.50f; if(g<1.12f) c=DEEP; if(g<0.84f) c=mix(DEEP,TONE,0.45f); if(g<0.58f) c=mix(DEEP,TONE,0.85f); float st=hatch(uv*360,0.55f,0.85f,7.0f); if(g>1.0f) c=mix(c,INK,0.35f*st); float shade=ss(RADIUS-0.13f,RADIUS-0.11f,r)*step(0.1f,l); c*=1-0.45f*shade; return float4(c,1); }
#endif
inline float4 front(float2 uv,float4 c,float dep,constant Params& P,device const float4* it){ return c; }
