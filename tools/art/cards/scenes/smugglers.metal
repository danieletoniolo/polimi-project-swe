// The smugglers' ship, drawn: a long-haul truck, overloaded, with the tarpaulin tied down in a hurry.
#define STEP 0.66f
#define AT float2(0.06f,-0.20f)
#define TILT 0.10f
#define SIZE 0.90f
#define FAR 40.0f
#define SHADOWFAR 7.0f
#define SUN float3(-0.3420f,0.7100f,0.6156f)
#define BACK float3(0.8000f,0.1000f,-0.5916f)
#define SHADE float3(0.46f,0.37f,0.66f)
#define RIMC float3(0.95f,0.40f,0.98f)
#define YAW 0.74f
#define PITCH 0.24f
#include_hull
// 0 steel, 1 orange cab, 2 dark works, 3 glass, 4 fire inside, 5 cream, 6 brass, 7 coil, 8 tarpaulin, 9 rope, 10 chrome, 11 lamp, 12-15 crates
inline float cabin(float3 p){ float3 q=p-float3(1.58f,0.12f,0); float x=q.x+0.30f*max(q.y-0.10f,0.0f); return box(float3(x,q.y,q.z),float3(0.52f,0.66f,0.66f),0.17f); }
constant float S=0.56f;
inline int colour(int3 c){ float h=h33(c+int3(3,9,2)).x; return h<0.27f?12:h<0.54f?13:h<0.78f?14:15; }
inline bool there(int3 c){ if(c.x<0||c.x>4||c.z<0||c.z>1||c.y<0||c.y>2) return false; if(c.y==2) return (c.x==1&&c.z==1)||(c.x==2); return true; }
inline float tarp(float3 p){ float3 q=p-float3(-1.42f,0.44f,0); float n=0.030f*sin(q.x*9+q.y*4)+0.028f*gn(q*3.2f)+0.018f*sin(q.z*11+q.x*3); float d=box(q,float3(0.86f,0.70f-0.10f*q.x*q.x,0.66f),0.20f)+n; float hem=-0.38f+0.13f*saw(q.x*1.5f+q.z*1.2f)+0.05f*gn(q*5); return max(d,hem-q.y)*0.72f; }
inline D ship(float3 p){ D r{1e9,0,0}; float3 a=float3(p.x,p.y,abs(p.z));
  { float c=cabin(p); add(r,c,1,0); if(c<0.30f){ float3 q=p-float3(1.58f,0.12f,0);
      add(r,shell(c,0.030f,max(max(0.18f-q.y,q.y-0.50f),max(0.02f-q.x,-1.0f))),3,0); add(r,shell(c,0.075f,max(abs(q.y-0.56f)-0.055f,-0.10f-q.x)),5,0); add(r,shell(c,0.045f,max(abs(q.y-0.03f)-0.050f,-q.x-0.45f)),5,0);
      // the grille and what holds it
      add(r,shell(c,0.040f,max(max(abs(a.z)-0.37f,abs(q.y+0.26f)-0.19f),-q.x)),2,0); float bar=clamp(round(a.z/0.092f),0.0f,3.0f); add(r,capsule(float3(q.x-0.555f,q.y,a.z-bar*0.092f),float3(0,-0.43f,0),float3(0,-0.09f,0),0.024f),10,2); }
    add(r,box(p-float3(2.10f,-0.50f,0),float3(0.13f,0.115f,0.80f),0.05f),10,2); for(int i=0;i<2;i++) add(r,capsule(a,float3(2.24f,-0.52f,0.30f+0.26f*i),float3(2.40f,-0.40f,0.30f+0.26f*i),0.035f),5,2);
    float3 l=a-float3(2.08f,-0.20f,0.52f); add(r,barrel(l,0.150f,0.085f),10,2); add(r,egg(l-float3(0.07f,0,0),float3(0.075f,0.120f,0.120f)),11,2);
    // roof: a rack of lamps, two horns
    for(int i=0;i<3;i++) add(r,egg(a-float3(1.86f-0.02f*i,0.845f,0.02f+0.20f*i),float3(0.080f,0.062f,0.070f)),11,2);
    float3 hn=a-float3(1.42f,0.90f,0.40f); add(r,(length(hn.yz)-0.030f-0.075f*pow(sat1((hn.x+0.05f)/0.40f),3.0f))*0.8f>abs(hn.x-0.05f)-0.32f?(length(hn.yz)-0.030f-0.075f*pow(sat1((hn.x+0.05f)/0.40f),3.0f))*0.8f:abs(hn.x-0.05f)-0.32f,6,2);
    // mirrors, on long arms
    add(r,capsule(a,float3(1.86f,0.44f,0.66f),float3(1.98f,0.40f,0.92f),0.022f),2,2); add(r,box(a-float3(1.97f,0.26f,0.94f),float3(0.035f,0.19f,0.085f),0.025f),10,2);
    // chimneys
    float3 ch=a-float3(0.90f,0.55f,0.60f); add(r,cyly(ch,0.082f,0.78f,0.01f),10,2); add(r,max(cyly(ch-float3(0,0.05f,0),0.108f,0.40f,0.01f),0.0f-1.0f),2,2); add(r,cyly(ch-float3(0,0.76f,0),0.100f,0.050f,0.01f),2,2); }
  // the bed, and what hangs under it
  add(r,box(p-float3(-0.62f,-0.42f,0),float3(1.90f,0.075f,0.66f),0.02f),0,2); add(r,box(p-float3(-0.50f,-0.58f,0),float3(1.95f,0.11f,0.34f),0.03f),2,2);
  { float3 t=a-float3(0.42f,-0.68f,0.52f); add(r,barrel(t,0.205f,0.40f)-0.02f,10,2); add(r,max(abs(length(t.yz)-0.235f)-0.018f,abs(abs(t.x)-0.22f)-0.035f)*0.9f,2,2); }
  // crates, stacked by eye
  { float3 q=p-float3(-2.42f,-0.34f,-S); float3 c=clamp(floor(q/S),float3(0),float3(4,2,1)); for(int dz=0;dz<=1;dz++)for(int dy=0;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){ int3 k=int3(int(c.x)+dx,int(c.y)-dy,int(c.z)-dz); if(!there(k)) continue; float3 h=h33(k)-0.5f; float3 o=q-(float3(k)+0.5f)*S; o.xz=rot(h.y*0.16f)*o.xz; o.x+=h.x*0.05f; float b=box(o,float3(S*0.465f),0.025f); float3 e=abs(o); float m1=max(e.x,max(e.y,e.z)),m3=min(e.x,min(e.y,e.z)),m2=e.x+e.y+e.z-m1-m3; b=max(b,-max(m2-S*0.330f,S*0.435f-m1)); add(r,b,colour(k),4); } }
  // tarpaulin and ropes
  { float t=tarp(p); add(r,t,8,0); if(t<0.12f){ add(r,max(t-0.030f,abs(p.x+1.02f+0.10f*p.y)-0.030f)*0.8f,9,0); add(r,max(t-0.030f,abs(p.x+1.72f-0.06f*p.y)-0.030f)*0.8f,9,0); } add(r,capsule(a,float3(-1.03f,0.16f,0.70f),float3(-1.12f,-0.40f,0.70f),0.022f),9,2); add(r,capsule(a,float3(-1.71f,0.16f,0.70f),float3(-1.66f,-0.40f,0.70f),0.022f),9,2); }
  // engines
  { float3 e=a-float3(-1.55f,-0.72f,0.70f); add(r,max(length(e.yz)-0.31f+0.10f*pow(abs(e.x)/0.6f,2.5f),abs(e.x)-0.58f)*0.86f,1,1); for(int i=0;i<2;i++) add(r,max(abs(length(e.yz)-0.30f)-0.045f,abs(e.x-0.24f+0.48f*i)-0.045f)*0.9f,i==0?5:2,1); add(r,egg(e-float3(0.56f,0,0),float3(0.17f,0.19f,0.19f)),10,1); float3 z=e-float3(-0.74f,0,0); add(r,max(abs(length(z.yz)-0.245f-0.20f*sat1(-z.x+0.14f))-0.024f,abs(z.x)-0.18f)*0.85f,6,1); add(r,max(length(z.yz)-0.22f,abs(z.x-0.05f)-0.02f),4,2); }
  // a gun, badly hidden behind the cab
  { const float G=VARIANT==1?0.62f:1.0f; float3 g=(p-float3(0.86f,VARIANT==1?0.86f:0.98f,0))/G; float was=r.d; r.d/=G; add(r,max(length(g)-0.21f,-g.y-0.10f),0,2); add(r,cyly(g-float3(0,-0.30f,0),0.10f,0.30f,0.02f),2,2); float3 b=g-float3(0,0.05f,0); b.xy=rot(-0.10f)*b.xy; add(r,barrel(b-float3(0.42f,0,0),0.055f,0.32f),6,2); add(r,barrel(b-float3(0.76f,0,0),0.082f,0.070f),2,2); float k=clamp(round((b.x-0.42f)/0.10f),-2.0f,2.0f); add(r,length(float2(length(b.yz)-0.072f,b.x-0.42f-k*0.10f))-0.024f,7,2); r.d=min(r.d*G,was); }
  return r; }
inline float map(float3 p,constant Params& P,device const float4* it){ float3 q=toShip(p); float b=length(q-float3(-0.10f,0.20f,0))-2.72f; if(b>0.5f) return b*SIZE; return ship(q).d*SIZE; }
inline Flat surface(float3 wp,float3 wn,constant Params& P,device const float4* it){ float3 p=toShip(wp); D r=ship(p); Flat f; f.bright=0; f.emi=0; f.metal=0; f.ink=0; f.id=r.m; float2 k=float2(1,-1)*0.006f; float3 n=normalize(k.xyy*ship(p+k.xyy).d+k.yyx*ship(p+k.yyx).d+k.yxy*ship(p+k.yxy).d+k.xxx*ship(p+k.xxx).d); float3 a=abs(n); float edge=sat1((ship(p-n*0.045f).d+0.045f)/0.045f*1.1f-0.25f); float n3=gn(p*13);
  float2 uv=r.part==1?float2(p.x+5,atan2(p.y+0.72f,abs(p.z)-0.70f)*0.32f):a.y>max(a.x,a.z)*1.05f?p.xz+float2(0,3):a.z>a.x?p.xy:p.zy+float2(5,0);
  Paint steel{hex(0x97A5BE),hex(0x8492AD),hex(0x74819D),hex(0xE4ECF8),hex(0x97A5BE),hex(0xFFFFFF),1.0f,0.2f};
  if(r.m==0) plates(f,uv,p,n,edge,steel,float2(0.50f,0.25f));
  else if(r.m==1){ plates(f,uv,p,n,edge,VARIANT==1?Paint{hex(0x3A9AA6),hex(0x328C9A),hex(0x2A7C8A),hex(0xB0F2EC),hex(0x8492AD),hex(0xE4ECF8),0.55f,0.85f}:Paint{hex(0xE07A22),hex(0xD66E1C),hex(0xC86018),hex(0xFFC070),hex(0x8492AD),hex(0xE4ECF8),0.55f,0.85f},float2(0.60f,0.42f)); if(r.part==0&&p.y<-0.02f&&a.z>0.6f){ // a door, a step and a name somebody has scratched out
      float2 d=p.xy-float2(1.50f,-0.16f); float o=box2(d,float2(0.27f,0.24f)); if(abs(o)<0.008f) f.ink=1; if(box2(d-float2(-0.17f,0.10f),float2(0.045f,0.012f))<0) f.ink=1; float sc=gn(float3(d.x*26,d.y*5,3)); if(box2(d-float2(0.02f,-0.04f),float2(0.17f,0.060f))<0){ f.base=hex(0x2C8C96); f.lit=hex(0x8FE8E4); if(sc>0.05f) f.base=hex(0xC9D2E2); if(sc>0.0f&&sc<0.06f) f.ink=0.8f; } } }
  else if(r.m==2){ works(f,uv); }
  else if(r.m==3){ float g=fract((p.y*1.5f+p.x*0.6f-p.z*0.6f)*1.3f); f.emi=p.y>0.555f?hex(0x0E5F78):g>0.84f?hex(0xF0FFF8):g>0.62f?hex(0x7DF5DC):hex(0x22A0B0); if(abs(p.z)<0.018f&&p.x>1.9f) f.ink=1; if(abs(p.x-1.74f)<0.022f&&a.z>0.6f) f.ink=1;
    // the driver, hat down to the nose, and a dog
    float2 h=a.z>0.6f?float2(p.x-1.93f,p.y-0.40f):float2(-(p.z-0.28f),p.y-0.40f); float man=min(min(length(h-float2(0,-0.02f))-0.085f,max(abs(h.x)-0.135f,abs(h.y-0.035f)-0.014f)),min(box2(h-float2(0,0.075f),float2(0.075f,0.045f)),max(length(h-float2(0,-0.22f))-0.155f,-0.3f))); if(man<0&&(a.z>0.6f||p.z>0)) f.ink=1; float2 dg=float2(-(p.z+0.28f),p.y-0.33f); float dog=min(length(dg*float2(1,0.9f))-0.080f,min(length((dg-float2(-0.075f,0.06f))*float2(1.4f,0.8f))-0.045f,length((dg-float2(0.075f,0.06f))*float2(1.4f,0.8f))-0.045f)); if(a.z<=0.6f&&dog<0) f.ink=1; f.base=f.lit=f.emi; }
  else if(r.m==4){ f.emi=hex(0xFFF0B0); f.base=f.lit=f.emi; }
  else if(r.m==5){ plates(f,uv,p,n,edge,Paint{hex(0xE2D3AC),hex(0xD6C69C),hex(0xC9B78E),hex(0xFFF9E4),hex(0x8492AD),hex(0xE4ECF8),0.5f,0.6f},float2(0.60f,0.60f)); }
  else if(r.m==6){ f.base=hex(0xC98630); f.lit=hex(0xFFE59A); f.metal=0.75f; }
  else if(r.m==7){ f.base=hex(0xC23ADC); f.lit=hex(0xFFC4FF); f.emi=dot(wn,SUN)>0.25f?hex(0xFFB8FF):hex(0xD944EC); }
  else if(r.m==8){ float3 q=p-float3(-1.42f,0.44f,0); f.base=hex(0x8A6440); f.lit=hex(0xD9B27C); float fold=gn(float3(q.x*5+q.y*1.5f,q.y*1.4f,q.z*5)); if(fold<-0.24f) f.base=hex(0x6B4A30); if(abs(fold+0.24f)<0.020f) f.ink=0.75f; if(abs(fold-0.33f)<0.012f) f.ink=0.6f; float2 pq=q.xy-float2(0.42f,0.12f); pq=rot(0.2f)*pq; float o=box2(pq,float2(0.17f,0.13f)); if(q.z>0.3f){ if(o<0){ f.base=hex(0x4E7F86); f.lit=hex(0x9ED0D2); f.ink=0; } if(abs(o)<0.008f) f.ink=1; if(abs(o+0.030f)<0.006f&&fract((pq.x+pq.y)*17)<0.55f) f.ink=0.9f; }
    }
  else if(r.m==9){ f.base=hex(0xE0C084); f.lit=hex(0xFFF0C4); float tw=fract((p.x*0.6f+p.y+p.z)*16); if(tw<0.24f) f.ink=0.85f; }
  else if(r.m==10){ f.base=hex(0xA9B6D0); f.lit=float3(1); f.metal=0.85f; }
  else if(r.m==11){ f.emi=dot(n,onShip(float3(-0.4f,0.6f,0.7f)))>0.55f?hex(0xFFFFFF):hex(0xFFE27A); f.base=f.lit=f.emi; }
  else { float3 b=r.m==12?hex(0xD8362A):r.m==13?hex(0xF0B022):r.m==14?hex(0x3FAE46):hex(0x2F84E0),l=r.m==12?hex(0xFF9276):r.m==13?hex(0xFFEB96):r.m==14?hex(0xA6F292):hex(0x9AD6FF); f.base=b*(0.92f+0.16f*h33(int3(floor(float3(uv*8,1)))).x); f.lit=l; float3 q=(p-float3(-2.42f,-0.34f,-S))/S; float3 c=fract(q)-0.5f; float2 w=a.y>max(a.x,a.z)?c.xz:a.z>a.x?c.xy:c.zy; float m=max(abs(w.x),abs(w.y)); if(m<0.32f){ f.base*=0.80f; float sl=abs(fract(w.x*7.2f)-0.5f); if(sl>0.455f) f.ink=0.85f; if(abs(m-0.31f)<0.012f) f.ink=0.9f; float dg=abs(w.x-w.y)*0.7071f; if(dg<0.060f){ f.base=b; f.ink=0; } if(abs(dg-0.060f)<0.011f) f.ink=0.95f; } else { float2 co=abs(w)-0.41f; if(abs(length(co)-0.026f)<0.009f) f.ink=0.9f; } if(n3>0.42f){ f.base=mix(f.base,hex(0x7A4A2A),0.6f); } }
  return f; }
inline void camera(float2 uv,constant Params& P,thread float3& ro,thread float3& rd){ openCamera(uv,ro,rd); }
inline float4 under(float2 uv,constant Params& P,device const float4* it){ float3 c=violet(uv,float(P.seed)); for(int s=-1;s<=1;s+=2){ float4 f=flame(uv,proj(float3(-2.32f,-0.72f,0.70f*s)),proj(float3(-4.9f,-0.70f,0.70f*s)),0.130f,float(s)+4,0); c=mix(c,f.rgb,f.a); } return float4(c,1); }
inline float4 front(float2 uv,float4 c,float dep,constant Params& P,device const float4* it){ return c; }
