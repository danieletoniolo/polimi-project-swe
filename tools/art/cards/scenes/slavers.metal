// The slavers' ship, drawn: a scorpion of steel that carries its catch in glass on its back.
#define STEP 0.62f
#define AT float2(0.15f,-0.30f)
#define TILT 0.12f
#define SIZE 0.88f
#define FAR 40.0f
#define SHADOWFAR 7.0f
#define SUN float3(-0.3420f,0.7100f,0.6156f)
#define BACK float3(0.8000f,0.1000f,-0.5916f)
#define SHADE float3(0.42f,0.38f,0.66f)
#define RIMC float3(0.70f,1.0f,0.35f)
#define YAW 0.78f
#define PITCH 0.30f
#include_hull
// 0 petrol steel, 1 ochre shell, 2 dark works, 3 eyes, 4 fire inside, 5 bone, 6 brass, 7 coil, 10 glass
constant float3 CELL[3]={float3(0.60f,0.36f,0.40f),float3(-0.20f,0.44f,0.50f),float3(-1.04f,0.38f,0.42f)};
constant float3 TAIL[7]={float3(-1.50f,0.10f,0.50f),float3(-1.95f,0.40f,0.46f),float3(-2.20f,0.86f,0.42f),float3(-2.20f,1.36f,0.385f),float3(-1.94f,1.80f,0.355f),float3(-1.50f,2.06f,0.330f),float3(-0.98f,2.08f,0.340f)};
inline float hull(float3 p){ float b=egg(p-float3(-0.25f,0,0),float3(1.55f,0.46f,0.82f)),h=egg(p-float3(1.22f,-0.04f,0),float3(0.80f,0.36f,0.56f)); return smin(b,h,0.30f); }
inline float pincer(float3 q,float R,float side){ // one circle bitten by another: thick at the root, a point at the tip
  float2 c=float2(q.x,q.y*side); float d=max(length(c-float2(R,0))-R,R*0.84f-length(c-float2(R*1.13f,-R*0.24f))); d=max(d,-c.y-0.03f); float th=R*0.32f*(1-0.86f*sat1((q.x-R*0.7f)/(1.3f*R))); return max(d,abs(q.z)-th)*0.8f; }
inline D ship(float3 p){ D r{1e9,0,0}; float3 a=float3(p.x,p.y,abs(p.z)); float h=hull(p); add(r,h,0,0);
  if(h<0.32f){ // ochre shells that overlap down the back like a carapace, and a hood over the eyes
    for(int i=0;i<4;i++){ float x=0.95f-0.62f*i; add(r,shell(h,0.050f+0.055f*sat1((p.x-x+0.50f)/0.5f),max(abs(p.x-x+0.24f+0.22f*a.z*a.z)-0.255f,0.02f+0.10f*saw(p.x*1.6f)-p.y)),1,0); }
    add(r,shell(h,0.11f,max(1.02f-p.x+0.25f*a.z,0.06f+0.42f*a.z-0.12f*(p.x-1.2f)-p.y)),1,0);
    add(r,shell(h,0.075f,abs(p.y+0.10f)-0.035f),2,0); }
  // eyes: three to a side, slits
  for(int i=0;i<3;i++){ float3 e=a-float3(1.80f-0.24f*i,0.055f+0.085f*i,0.27f+0.105f*i); e.xy=rot(0.35f)*e.xy; add(r,egg(e,float3(0.185f-0.022f*i,0.078f,0.11f)),3,2); }
  // mandibles
  { float3 m=a-float3(1.90f,-0.20f,0.16f); add(r,capsule(m,float3(0),float3(0.24f,-0.10f,0.05f),0.070f),2,2); float3 t=m-float3(0.24f,-0.10f,0.05f); float k=sat1(dot(t,normalize(float3(0.55f,-0.75f,-0.30f)))/0.26f); add(r,(length(t-normalize(float3(0.55f,-0.75f,-0.30f))*0.26f*k)-0.070f*(1-k)-0.006f)*0.8f,5,2); }
  // cells
  for(int i=(VARIANT==1?1:0);i<3;i++){ float3 c=p-float3(CELL[i].x,CELL[i].y,0); float R=CELL[i].z; add(r,cyly(c-float3(0,-0.03f,0),R+0.075f,0.075f,0.03f),2,2); add(r,cyly(c-float3(0,0.055f,0),R+0.045f,0.040f,0.02f),6,2); add(r,max(length(c*float3(1,0.92f,1))-R,-c.y),10,2);
    float an=atan2(c.z,c.x)/(2*PI)*5+0.60f; float k=(floor(an)-0.10f)/5*2*PI; float2 dir=float2(cos(k),sin(k)); float al=dot(c.xz,dir),ac=dot(c.xz,float2(-dir.y,dir.x)); add(r,max(length(float2(length(float2(al,c.y*0.92f))-R-0.018f,ac))-0.021f,-c.y)*0.85f,2,2); add(r,cyly(c-float3(0,R*1.09f,0),0.095f,0.040f,0.015f),6,2); }
  // the tail, and the gun it ends in
  for(int i=0;i<7;i++){ float3 c=p-float3(TAIL[i].xy,0); float R=TAIL[i].z; float2 to=i<6?normalize(TAIL[i+1].xy-TAIL[i].xy):float2(0.98f,-0.17f); float3 q=float3(dot(c.xy,to),dot(c.xy,float2(-to.y,to.x)),c.z); if(i<6){ float cap=egg(q-float3(-R*0.12f,0,0),float3(R*0.98f,R*0.86f,R*0.92f)); add(r,max(cap,-q.x-R*0.42f),1,3); add(r,capsule(p,float3(TAIL[i].xy,0),float3(TAIL[i+1].xy,0),R*0.60f),2,2); float3 g=q-float3(-R*0.10f,R*0.78f,0); float k=sat1(g.y/0.26f); add(r,max(length(float2(g.x+0.14f*k,g.z))-0.085f*(1-k)-0.004f,max(-g.y-0.05f,g.y-0.26f))*0.75f,5,2); }
    else { add(r,egg(q,float3(0.40f,0.31f,0.31f)),0,3); add(r,max(abs(length(q.yz)-0.27f)-0.05f,abs(q.x-0.16f)-0.055f)*0.9f,1,2); q.x-=0.06f; if(VARIANT==1){ float k=sat1((q.x-0.20f)/0.86f); float2 o=float2(q.y+0.42f*k*k,q.z); add(r,max(length(o)-0.200f*(1-k)-0.006f,max(0.10f-q.x,q.x-1.06f))*0.70f,5,2); continue; }
      add(r,barrel(q-float3(0.46f,0,0),0.085f,0.30f),6,2); add(r,barrel(q-float3(0.80f,0,0),0.115f,0.085f),2,2); float k=clamp(round((q.x-0.44f)/0.115f),-2.0f,2.0f); add(r,length(float2(length(q.yz)-0.108f,q.x-0.44f-k*0.115f))-0.034f,7,2); } }
  // arms and claws
  { float3 s=float3(0.80f,-0.16f,0.52f),e=float3(0.98f,-0.50f,1.08f),w=float3(1.40f,-0.40f,1.20f); add(r,length(a-s)-0.20f,2,2); add(r,capsule(a,s,e,0.115f),0,2); add(r,length(a-e)-0.185f,1,2); add(r,length(a-e-float3(0,0,0.15f))-0.075f,6,2); add(r,capsule(a,e,w,0.105f),2,2);
    float3 q=a-w; q.xy=rot(0.12f)*q.xy; add(r,egg(q-float3(0.12f,0,0),float3(0.40f,0.33f,0.23f)),1,2); float3 u=q-float3(0.24f,0.08f,0); u.xy=rot(-0.10f)*u.xy; add(r,pincer(u,0.47f,1),1,2); float3 l=q-float3(0.24f,-0.08f,0); l.xy=rot(0.16f)*l.xy; add(r,pincer(l,0.39f,-1),0,2); }
  // engines under the back, and blades for legs
  { float3 e=a-float3(-1.42f,-0.30f,0.46f); add(r,max(length(e.yz)-0.27f+0.09f*sat1(e.x),abs(e.x)-0.50f)*0.88f,0,1); add(r,max(abs(length(e.yz)-0.285f)-0.03f,abs(e.x+0.02f)-0.055f)*0.9f,6,1); float3 z=e-float3(-0.60f,0,0); add(r,max(abs(length(z.yz)-0.25f-0.22f*sat1(-z.x+0.1f))-0.024f,abs(z.x)-0.16f)*0.85f,6,1); add(r,max(length(z.yz)-0.23f,abs(z.x-0.05f)-0.02f),4,2);
    for(int i=0;i<3;i++){ float x=0.30f-0.56f*i; float3 h0=float3(x,-0.10f,0.62f),kn=float3(x-0.26f,0.10f,1.16f),ft=float3(x-0.70f,-0.72f,1.30f); add(r,capsule(a,h0,kn,0.075f),2,2); add(r,length(a-kn)-0.105f,1,2); float3 v=ft-kn; float k=sat1(dot(a-kn,v)/dot(v,v)); add(r,(length(a-kn-v*k)-0.092f*(1-0.93f*k))*0.85f,0,2); } }
  return r; }
inline float map(float3 p,constant Params& P,device const float4* it){ float3 q=toShip(p); float b=length(q-float3(-0.05f,0.70f,0))-2.95f; if(b>0.5f) return b*SIZE; return ship(q).d*SIZE; }
inline Flat surface(float3 wp,float3 wn,constant Params& P,device const float4* it){ float3 p=toShip(wp); D r=ship(p); Flat f; f.bright=0; f.emi=0; f.metal=0; f.ink=0; f.id=r.m; float2 k=float2(1,-1)*0.008f; float3 n=normalize(k.xyy*ship(p+k.xyy).d+k.yyx*ship(p+k.yyx).d+k.yxy*ship(p+k.yxy).d+k.xxx*ship(p+k.xxx).d); float3 a=abs(n); float edge=sat1((ship(p-n*0.045f).d+0.045f)/0.045f*1.1f-0.25f);
  float2 uv=r.part==0?float2(p.x+0.02f,atan2(abs(p.z),p.y+0.02f)*0.62f):r.part==1?float2(p.x+5,atan2(p.y+0.30f,abs(p.z)-0.46f)*0.30f):a.y>max(a.x,a.z)*1.05f?p.xz+float2(0,3):a.z>a.x?p.xy:p.zy+float2(5,0);
  if(r.m==0){ plates(f,uv,p,n,edge,Paint{hex(0x4F8A8C),hex(0x427A80),hex(0x356870),hex(0xBFF2E4),hex(0x8E9BB4),hex(0xE4ECF8),0.75f,0.55f},float2(0.46f,0.24f)); }
  else if(r.m==1){ Paint c{hex(0xD79A2C),hex(0xC98A26),hex(0xB47620),hex(0xFFD978),hex(0x6E7A92),hex(0xD4DEEE),0.45f,0.80f}; if(VARIANT==1){ c.a=hex(0xC2583A); c.b=hex(0xB04C32); c.c=hex(0x9A3E2A); c.lit=hex(0xFFAE84); } plates(f,uv,p,n,edge,c,float2(0.62f,0.40f)); if(r.part==0){ float st=fract((p.x+abs(p.z)*0.75f)*2.9f+0.1f); if(p.x>1.05f&&p.x+abs(p.z)*0.75f<1.72f&&st<0.40f){ f.base=hex(0x33283F); f.lit=hex(0x6C5E84); } if(p.x>1.05f&&min(st,abs(st-0.40f))<0.018f&&p.x+abs(p.z)*0.75f<1.72f) f.ink=1; } }
  else if(r.m==2){ works(f,uv); f.base*=0.86f; }
  else if(r.m==3){ float3 u=onShip(float3(0,1,0)); f.emi=dot(n,u)>0.42f?hex(0xF6FFC0):dot(n,u)>-0.15f?hex(0xB8FF3A):hex(0x4FB81E); f.base=f.lit=f.emi; }
  else if(r.m==4){ f.emi=hex(0xFBFFE0); f.base=f.lit=f.emi; }
  else if(r.m==5){ f.base=hex(0xD8C79C); f.lit=hex(0xFFFBEA); f.bright=1; if(gn(p*13)>0.4f) f.base=hex(0xB99A66); }
  else if(r.m==6){ f.base=hex(0xC98630); f.lit=hex(0xFFE59A); f.metal=0.75f; }
  else if(r.m==7){ f.base=hex(0xC23ADC); f.lit=hex(0xFFC4FF); f.emi=dot(wn,SUN)>0.25f?hex(0xFFB8FF):hex(0xD944EC); }
  else { // a glass with somebody in it
    int i=0; float best=9; for(int j=0;j<3;j++){ float d=abs(length(p-float3(CELL[j].x,CELL[j].y,0))-CELL[j].z); if(d<best){best=d;i=j;} } float R=CELL[i].z; float3 c=(p-float3(CELL[i].x,CELL[i].y,0))/R; float2 q=float2(dot(c,onShip(float3(1,0,0))),dot(c,onShip(float3(0,1,0)))); float2 w=q; w=rot(i==0?0.14f:i==1?-0.10f:0.20f)*w; int m=crew((w-float2(i==1?0.04f:-0.02f,0.44f))/0.66f); float g=q.y+0.25f*q.x; f.emi=g>0.80f?hex(0xB8F060):g>0.45f?hex(0x58B838):hex(0x2A7C34); f.emi*=0.80f; if(gn(float3(q*4,float(i)))>0.42f) f.emi*=1.25f;
    if(m==1) f.emi=q.x<0.12f?hex(0xFFFFFF):hex(0xC4D6DC); if(m==5) f.emi=q.x<0.0f?hex(0xFF9A3C):hex(0xD06A20); if(m==6) f.emi=hex(0xF28A24); if(m==2) f.emi=hex(0x2A1C30); if(m==4) f.emi=hex(0xFFFFFF); if(m==3) f.ink=1;
    float gl=abs(length(q-float2(0.10f,0.02f))-0.86f); if(gl<0.040f&&q.x<-0.42f&&q.y>0.16f){ f.emi=hex(0xFBFFE8); f.ink=0; } f.base=f.lit=f.emi; }
  return f; }
inline void camera(float2 uv,constant Params& P,thread float3& ro,thread float3& rd){ openCamera(uv,ro,rd); }
inline float4 under(float2 uv,constant Params& P,device const float4* it){ float3 c=violet(uv,float(P.seed)); for(int s=-1;s<=1;s+=2){ float4 f=flame(uv,proj(float3(-2.05f,-0.30f,0.46f*s)),proj(float3(-4.6f,-0.40f,0.46f*s)),0.130f,float(s)+7,3); c=mix(c,f.rgb,f.a); } return float4(c,1); }
inline float4 front(float2 uv,float4 c,float dep,constant Params& P,device const float4* it){ return c; }
