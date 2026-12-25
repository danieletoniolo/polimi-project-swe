// Open space, drawn: your own old banger from behind, with everything it has.
#define STEP 0.62f
#define AT float2(-0.16f,-0.42f)
#define TILT -0.26f
#define SIZE 1.06f
#define FAR 40.0f
#define SHADOWFAR 7.0f
#define SUN float3(-0.3420f,0.7100f,0.6156f)
#define BACK float3(0.7000f,0.5000f,-0.5099f)
#define SHADE float3(0.40f,0.40f,0.72f)
#define RIMC float3(0.62f,0.92f,1.0f)
#define YAW 3.98f
#define PITCH 0.26f
#include_hull
// 0 steel, 1 yellow, 2 dark works, 3 glass, 4 fire inside, 5 cream, 6 brass, 9 tyre, 10 chrome, 11 lamp, 12 plate, 20-23 crates
constant float3 JET[3]={float3(-1.62f,-0.02f,0),float3(-1.42f,-0.16f,0.66f),float3(-1.42f,-0.16f,-0.66f)};
inline float shellOf(float3 p){ float b=box(p-float3(-0.10f,0,0),float3(1.12f,0.40f,0.56f),0.30f),n=egg(p-float3(0.95f,-0.04f,0),float3(0.95f,0.36f,0.46f)); return smin(b,n,0.35f); }
inline D ship(float3 p){ D r{1e9,0,0}; float3 a=float3(p.x,p.y,abs(p.z)); float h=shellOf(p); add(r,h,1,0); if(h<0.3f){ add(r,shell(h,0.045f,abs(p.y+0.13f)-0.045f),10,0); add(r,shell(h,0.035f,max(p.y+0.24f,-1.0f)),2,0); add(r,shell(h,0.035f,abs(p.x+0.86f)-0.050f),5,0); }
  // cabin with a back window, a rack on the roof and what is tied to it
  { float3 c=p-float3(0.18f,0.50f,0); float k=box(float3(c.x+0.25f*c.y,c.y,c.z),float3(0.50f,0.26f,0.42f),0.14f); add(r,k,1,0); if(k<0.2f){ add(r,shell(k,0.025f,max(max(abs(c.y-0.02f)-0.135f,abs(c.z)-0.30f),c.x+0.10f)),3,2); add(r,shell(k,0.025f,max(abs(c.y-0.02f)-0.135f,abs(c.x+0.02f)-0.26f)),3,2); add(r,shell(k,0.045f,max(abs(abs(c.y-0.02f)-0.165f)-0.022f,c.x+0.05f)),10,2); }
    for(int i=0;i<2;i++) add(r,capsule(float3(c.x,c.y,abs(c.z)),float3(-0.42f+0.70f*i,0.24f,0.36f),float3(-0.42f+0.70f*i,0.33f,0.36f),0.020f),2,2); add(r,capsule(float3(c.x,c.y,abs(c.z)),float3(-0.52f,0.33f,0.36f),float3(0.40f,0.33f,0.36f),0.024f),10,2); float bar=clamp(round(c.x/0.2f),-2.0f,1.0f); add(r,capsule(c,float3(bar*0.2f,0.33f,-0.36f),float3(bar*0.2f,0.33f,0.36f),0.018f),10,2);
    float3 o=c-float3(-0.22f,0.53f,0.13f); o.xz=rot(0.18f)*o.xz; add(r,crateShape(o,0.36f),20,4); o=c-float3(0.12f,0.49f,-0.16f); o.xz=rot(-0.25f)*o.xz; add(r,crateShape(o,0.29f),23,5); add(r,barrel(float3(c.x,c.y,c.z)-float3(0.0f,0.42f,0.33f),0.085f,0.42f)-0.01f,5,2); add(r,capsule(c,float3(-0.24f,0.70f,-0.10f),float3(-0.24f,0.32f,-0.37f),0.014f),5,2); add(r,capsule(c,float3(-0.24f,0.72f,0.30f),float3(-0.24f,0.32f,0.40f),0.014f),5,2); }
  // tail fins with lamps, a spoiler, a spare wheel, a number plate
  { float3 t=a-float3(-0.92f,0.46f,0.50f); t.x+=0.55f*t.y; t.z-=0.30f*t.y; add(r,box(t,float3(0.30f-0.22f*sat1(t.y+0.2f),0.30f,0.035f),0.02f)*0.8f,1,2); add(r,egg(a-float3(-1.16f,0.36f,0.47f),float3(0.13f,0.075f,0.075f)),11,2); add(r,box(p-float3(-1.10f,0.80f,0),float3(0.17f,0.026f,0.66f),0.02f),1,2); add(r,box(p-float3(-1.24f,0.835f,0),float3(0.024f,0.040f,0.66f),0.01f),5,2);
    float3 w=p-float3(-1.20f,0.30f,0.0f); float wr=length(w.yz); add(r,length(float2(wr-0.17f,w.x))-0.075f,9,2); add(r,max(wr-0.12f,abs(w.x)-0.05f),10,2); add(r,box(p-float3(-1.16f,-0.42f,0),float3(0.12f,0.075f,0.60f),0.04f),10,2); add(r,box(a-float3(-1.29f,-0.42f,0.30f),float3(0.015f,0.060f,0.13f),0.01f),12,2); }
  // three jets, no two bought together
  for(int i=0;i<3;i++){ float3 e=p-JET[i]; float R=i==0?0.30f:0.235f; float rr=length(e.yz); if(i>0){ add(r,max(rr-R-0.05f+0.10f*sat1(e.x-0.3f),abs(e.x-0.62f)-0.44f)*0.88f,i==1?5:0,1); add(r,max(abs(rr-R-0.05f)-0.030f,abs(abs(e.x-0.62f)-0.26f)-0.040f)*0.9f,2,1); add(r,capsule(p,float3(-0.85f,-0.16f,JET[i].z),float3(-0.80f,-0.06f,JET[i].z*0.62f),0.10f),2,2); add(r,egg(e-float3(1.10f,0,0),float3(0.26f,R*0.9f,R*0.9f)),6,1); } else add(r,max(rr-0.26f,abs(e.x-0.46f)-0.20f),2,1);
    float bell=R*0.80f+0.46f*sat1(-e.x+0.22f)*R*1.5f; add(r,max(abs(rr-bell)-0.026f,abs(e.x)-0.24f)*0.80f,i==2?0:6,1); for(int k=0;k<3;k++){ float x=0.14f-0.14f*k; add(r,length(float2(rr-(R*0.80f+0.46f*sat1(-x+0.22f)*R*1.5f)-0.026f,e.x-x))-0.022f,i==2?0:6,1); } add(r,max(rr-bell+0.02f,abs(e.x+0.06f)-0.02f),4,3); }
  add(r,capsule(p,float3(0.55f,0.70f,0.36f),float3(0.40f,1.50f,0.42f),0.012f),2,2); add(r,length(p-float3(0.40f,1.51f,0.42f))-0.035f,11,2); { float3 fl=p-float3(0.42f,1.36f,0.42f); float u=-fl.x; float w=max(max(abs(fl.z-0.03f*sin(u*14))-0.008f,abs(fl.y)-0.09f*(1-u/0.42f)),max(-u,u-0.42f))*0.6f; add(r,w,8,2); }
  return r; }
inline float map(float3 p,constant Params& P,device const float4* it){ float3 q=toShip(p); float b=length(q-float3(-0.05f,0.25f,0))-2.05f; if(b>0.5f) return b*SIZE; return ship(q).d*SIZE; }
inline Flat surface(float3 wp,float3 wn,constant Params& P,device const float4* it){ float3 p=toShip(wp); D r=ship(p); Flat f; f.bright=0; f.emi=0; f.metal=0; f.ink=0; f.id=r.m+(r.part==4?30:r.part==5?31:0); float2 k=float2(1,-1)*0.006f; float3 n=normalize(k.xyy*ship(p+k.xyy).d+k.yyx*ship(p+k.yyx).d+k.yxy*ship(p+k.yxy).d+k.xxx*ship(p+k.xxx).d); float3 a=abs(n); float edge=sat1((ship(p-n*0.045f).d+0.045f)/0.045f*1.1f-0.25f); float2 uv=a.y>max(a.x,a.z)*1.05f?p.xz+float2(0,3):a.z>a.x?p.xy:p.zy+float2(5,0);
  Paint steel{hex(0x97A5BE),hex(0x8492AD),hex(0x74819D),hex(0xE4ECF8),hex(0x76839E),hex(0xE4ECF8),0.8f,0.5f},yellow{hex(0xF4B428),hex(0xEAA61E),hex(0xDC9616),hex(0xFFF0A0),hex(0x8492AD),hex(0xE4ECF8),0.55f,0.80f},cream{hex(0xE6D8B8),hex(0xDACBA8),hex(0xCCBC98),hex(0xFFFAE8),hex(0x8492AD),hex(0xE4ECF8),0.5f,0.7f}; if(VARIANT==1){ yellow.a=hex(0xE2542E); yellow.b=hex(0xD44826); yellow.c=hex(0xC23C1E); yellow.lit=hex(0xFFB08C); } if(VARIANT==2){ yellow.a=hex(0x2F9AA0); yellow.b=hex(0x288A92); yellow.c=hex(0x227882); yellow.lit=hex(0xA8F2EC); } if(VARIANT==3){ yellow.a=hex(0x3C9450); yellow.b=hex(0x348646); yellow.c=hex(0x2C783C); yellow.lit=hex(0xAEEBA6); } if(VARIANT==4){ yellow.a=hex(0xE8E2D2); yellow.b=hex(0xDAD2C0); yellow.c=hex(0xC8C0AE); yellow.lit=hex(0xFFFFFF); } if(VARIANT==5){ yellow.a=hex(0x8A4A9E); yellow.b=hex(0x7C408E); yellow.c=hex(0x6C367E); yellow.lit=hex(0xE2AEF2); } if(VARIANT==6){ yellow.a=hex(0x2F6FC0); yellow.b=hex(0x2862AE); yellow.c=hex(0x22569A); yellow.lit=hex(0x9CD0FF); }
  if(r.m==0) plates(f,uv,p,n,edge,steel,float2(0.40f,0.24f));
  else if(r.m==1){ plates(f,uv,p,n,edge,yellow,float2(0.62f,0.42f)); // chequers along the side, as on any cab
    if(r.part==0&&a.z>0.5f&&p.y>-0.02f&&p.y<0.14f&&p.x<0.9f){ float2 q=floor(float2(p.x,p.y+0.02f)/0.08f); bool b=fmod(abs(q.x+q.y),2.0f)<1; f.base=b?hex(0x2A2236):hex(0xF2E8CC); f.lit=b?hex(0x5E5478):float3(1); f.ink=0; } }
  else if(r.m==2) works(f,uv);
  else if(r.m==3){ float g=fract((p.y*1.8f+p.z*0.9f+p.x*0.5f)*1.5f); f.emi=g>0.80f?hex(0xF0FFFF):g>0.55f?hex(0x86D8F4):hex(0x1E5E8E); if(a.x>0.6f){ float2 h=float2(abs(p.z)-0.14f,p.y-0.47f); if(min(length(h)-0.075f,max(length(h-float2(0,-0.20f))-0.13f,-9.0f))<0) f.ink=1; } f.base=f.lit=f.emi; }
  else if(r.m==4){ f.emi=hex(0xFFF6C8); f.base=f.lit=f.emi; }
  else if(r.m==5) plates(f,uv,p,n,edge,cream,float2(0.60f,0.40f));
  else if(r.m==6){ f.base=hex(0xC98630); f.lit=hex(0xFFE59A); f.metal=0.65f; }
  else if(r.m==8){ f.base=hex(0xD8362A); f.lit=hex(0xFF9276); }
  else if(r.m==9){ f.base=hex(0x2C2838); f.lit=hex(0x6A6484); float t=atan2(p.y-0.30f,p.z)*9; if(abs(fract(t)-0.5f)<0.12f&&length(p.yz-float2(0.30f,0))>0.19f) f.ink=0.8f; }
  else if(r.m==10){ f.base=hex(0xA9B6D0); f.lit=float3(1); f.metal=0.8f; }
  else if(r.m==11){ f.emi=dot(n,onShip(float3(-0.4f,0.6f,0.7f)))>0.6f?hex(0xFFC8B0):hex(0xFF3A22); f.base=f.lit=f.emi; }
  else if(r.m==12){ f.base=hex(0xF6F0DC); f.lit=float3(1); f.bright=0.6f; float2 q=float2((p.z-(p.z>0?0.30f:-0.30f))/0.13f,(p.y+0.42f)/0.06f); if(max(abs(q.x)-0.86f,abs(q.y)-0.74f)>0) f.base=hex(0xD8362A); float c=floor((q.x+0.8f)/0.32f); float2 g=float2(fract((q.x+0.8f)/0.32f)-0.5f,q.y); float3 h=h33(int3(int(c),p.z>0?1:2,5)); if(abs(q.x)<0.78f&&abs(g.x)<0.32f&&abs(g.y)<0.48f&&(abs(g.x)>0.14f||abs(g.y-(h.x-0.5f)*0.5f)<0.14f||h.y>0.7f)) f.ink=1; }
  else { int c=r.m-20; float3 o; float t; float s; if(r.part==4){ o=p-float3(0.18f,0.50f,0)-float3(-0.22f,0.53f,0.13f); t=0.18f; s=0.36f; } else { o=p-float3(0.18f,0.50f,0)-float3(0.12f,0.49f,-0.16f); t=-0.25f; s=0.29f; } o.xz=rot(t)*o.xz; float3 m=n; m.xz=rot(t)*m.xz; crateFace(f,o/s,abs(m),c,p); }
  return f; }
inline void camera(float2 uv,constant Params& P,thread float3& ro,thread float3& rd){ openCamera(uv,ro,rd); }
#define EYE float2(0.42f,0.72f)
inline float4 under(float2 uv,constant Params& P,device const float4* it){ float2 d=uv-EYE; float r=length(d),a=atan2(d.y,d.x); float w=0.05f*gn(float3(a*5,r*2,1))+0.03f*gn(float3(a*14,r*3,4)); float v=r*(1+w*2.2f); float3 c=v<0.10f?hex(0xF4FFFF):v<0.17f?hex(0xB4ECFF):v<0.27f?hex(0x5CB8F4):v<0.42f?hex(0x2E7ADA):v<0.62f?hex(0x1C50B0):v<0.95f?hex(0x143684):v<1.45f?hex(0x0E2460):hex(0x0A1844);
  // everything runs away from one point, in strokes that widen
  for(int k=0;k<4;k++){ float N=k==0?16:k==1?34:k==2?70:120; float u=a/(2*PI)*N+k*0.37f; float id=floor(u); float2 g=float2(fract(u)-0.5f,r); float3 h=h33(int3(int(id),k,int(P.seed))),h2=h33(int3(int(id),k,int(P.seed)+5)); if(h.x>0.72f) continue; float s0=0.16f+1.5f*h.y,L=0.22f+0.75f*h.z*(k<2?1.3f:0.8f); float x=(r-s0)/L; if(x<0||x>1) continue; float width=(k==0?0.13f:k==1?0.15f:0.20f)*(0.5f+0.8f*h2.x)*sqrt(x)*(1-pow(x,7.0f)); float y=abs(g.x+(h2.y-0.5f)*0.4f); if(y<width){ float3 t=h2.z<0.30f?hex(0xFFFFFF):h2.z<0.62f?hex(0x8CDCFF):h2.z<0.86f?hex(0x3E8EEA):hex(0xFFE9A0); c=y<width*0.55f?t:mix(t,c,0.45f); } }
  return float4(c,1); }
inline float4 front(float2 uv,float4 c,float dep,constant Params& P,device const float4* it){ float turn=abs(onShip(float3(0,0,1)).x); for(int i=2;i>=0;i--){ float3 j=JET[i]; float R=(i==0?0.30f:0.235f)*1.10f*SIZE/2.7f; float2 a=proj(j+float3(-0.23f,0,0)),b=proj(j+float3(i==0?-2.9f:-2.2f,0,0)),d=normalize(b-a),q=uv-a; float x=dot(q,d),y=dot(q,float2(-d.y,d.x)); if(x<0&&length(float2(x/turn,y))>R) continue; float4 f=flame(uv,a-d*0.02f,b,R,float(i)*3+5,0); if(x<0&&f.a<=0) f=float4(hex(0xFFC62E),1); if(f.a>0) c=float4(f.rgb,2); } return c; }
