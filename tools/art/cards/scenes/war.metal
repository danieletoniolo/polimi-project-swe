// The combat zone, drawn: a cruiser going up while the small ones fight round it.
#define STEP 0.62f
#define AT float2(0.05f,0.92f)
#define TILT 0.24f
#define SIZE 1.00f
#define FAR 40.0f
#define SHADOWFAR 7.0f
#define SUN float3(-0.3420f,0.7100f,0.6156f)
#define BACK float3(0.8000f,0.1000f,-0.5916f)
#define SHADE float3(0.40f,0.30f,0.52f)
#define RIMC float3(1.0f,0.55f,0.22f)
#define YAW 0.60f
#define PITCH 0.22f
#include_hull
// 0 grey, 1 red, 2 dark works, 3 glass, 4 fire inside, 5 cream, 6 brass, 7 coil, 8 teal, 9 torn inside
constant int N=VARIANT==1?2:4;
constant float4 WHERE[4]={float4(0.75f,-1.22f,1.75f,0.60f),float4(-1.66f,-0.92f,1.55f,0.48f),float4(2.15f,1.12f,-0.30f,0.42f),float4(-1.35f,1.25f,0.60f,0.36f)};
constant float3 TURN[4]={float3(0.25f,-0.30f,0.45f),float3(3.55f,0.35f,-0.50f),float3(0.05f,0.20f,-0.35f),float3(2.75f,-0.20f,0.40f)};
inline float3 toSmall(float3 p,int i){ float3 q=p-WHERE[i].xyz; q.xz=rot(TURN[i].x)*q.xz; q.xy=rot(TURN[i].y)*q.xy; q.yz=rot(TURN[i].z)*q.yz; return q/WHERE[i].w; }
// a fighter, nose along x, unit long
inline D small(float3 p){ D r{1e9,0,0}; float3 a=float3(p.x,p.y,abs(p.z)); float b=egg(p-float3(0.05f,0,0),float3(0.95f,0.20f,0.21f)); add(r,b,5,0); add(r,shell(b,0.030f,0.55f-p.x),1,0); add(r,egg(p-float3(0.18f,0.15f,0),float3(0.30f,0.15f,0.13f)),3,2);
  float3 w=a-float3(-0.18f,-0.02f,0.42f); w.x+=0.40f*w.z; add(r,box(w,float3(0.27f-0.16f*sat1(w.z+0.3f),0.030f,0.38f),0.02f)*0.85f,1,2); add(r,barrel(a-float3(-0.05f,-0.02f,0.80f),0.055f,0.26f),2,2); add(r,barrel(a-float3(0.34f,-0.02f,0.80f),0.026f,0.20f),6,2); float3 t=p-float3(-0.62f,0.25f,0); t.x+=0.6f*t.y; add(r,box(t,float3(0.16f,0.18f,0.025f),0.015f)*0.85f,1,2);
  add(r,barrel(a-float3(-0.72f,0,0.15f),0.125f,0.20f),2,2); add(r,max(abs(length(a.yz-float2(0,0.15f))-0.12f)-0.02f,abs(p.x+0.95f)-0.06f),6,2); add(r,max(length(a.yz-float2(0,0.15f))-0.10f,abs(p.x+0.92f)-0.02f),4,2); return r; }
inline float wedge(float3 p){ float t=sat1((p.x+2.3f)/4.7f); float h=mix(0.44f,0.20f,t*t),w=mix(0.62f,0.16f,t*t*0.9f); float2 q=float2(p.y,abs(p.z)); float d=max(box2(q,float2(h,w)),(abs(q.x)+q.y-(h+w)*0.74f)*0.7071f); return max(d,abs(p.x-0.05f)-2.35f)*0.9f; }
inline float wound(float3 p){ float2 q=p.xy-float2(-0.50f,0.05f); float th=atan2(q.y,q.x); return (length(q/float2(0.62f,0.60f))-1-0.24f*(saw(th*1.9f)-0.5f)-0.13f*(saw(th*4.7f)-0.5f))*0.36f; }
inline D ship(float3 p){ D r{1e9,0,0}; float3 a=float3(p.x,p.y,abs(p.z)); float h=wedge(p); float hw=max(h,-max(wound(p),-(h+0.34f))); add(r,hw,h<-0.03f?9:0,0); { float k=clamp(round((p.x+0.5f)/0.17f),-3.0f,3.0f); add(r,max(max(abs(h+0.10f)-0.035f,abs(p.x+0.5f-k*0.17f)-0.020f),wound(p)-0.05f),2,2); add(r,max(max(h+0.05f,abs(p.y-0.02f)-0.018f),wound(p)-0.05f),2,2); }
  add(r,max(shell(h,0.040f,max(abs(p.x-1.50f)-0.22f,-1.0f)),-9.0f),1,0); add(r,shell(h,0.040f,abs(p.x+1.72f)-0.10f),1,0); add(r,box(p-float3(-0.2f,-0.50f,0),float3(1.60f,0.10f,0.22f),0.03f),2,2);
  // bridge in steps, aerials
  { float3 b=p-float3(-1.18f,0.60f,0); add(r,box(b,float3(0.46f,0.20f,0.34f),0.03f),0,2); add(r,box(b-float3(-0.05f,0.28f,0),float3(0.30f,0.14f,0.25f),0.03f),0,2); add(r,box(b-float3(0.02f,0.33f,0),float3(0.27f,0.035f,0.26f),0.01f),3,2); add(r,box(b-float3(-0.08f,0.47f,0),float3(0.32f,0.030f,0.29f),0.01f),1,2); add(r,capsule(b,float3(-0.14f,0.45f,0),float3(-0.20f,1.02f,0),0.020f),2,2); add(r,capsule(b,float3(-0.30f,0.82f,0),float3(-0.06f,0.80f,0),0.014f),2,2); }
  // turrets down the back, and one each side
  for(int i=0;i<4;i++){ float3 g=i<2?p-float3(0.62f+0.72f*i,0.42f-0.10f*i,0):a-float3(-0.25f-1.05f*(i-2)+1.0f,0.02f,0.52f-0.10f*(3-i)); if(i>=2) g=a-float3(i==2?0.55f:-1.45f,0.0f,i==2?0.50f:0.66f); float R=i==0?0.20f:0.165f; add(r,max(length(g*float3(1,1.2f,1))-R,i<2?-g.y-0.05f:-1.0f)*0.85f,0,2); float3 b=float3(g.x,g.y-0.05f-0.16f*g.x*(i<2?1.0f:0.2f),abs(g.z)-0.062f); add(r,barrel(b-float3(R+0.20f,0,0),0.030f,0.24f),6,2); add(r,barrel(b-float3(R+0.42f,0,0),0.044f,0.045f),2,2); }
  // engines
  for(int i=0;i<2;i++){ float3 e=a-float3(-2.35f,-0.05f+0.0f*i,0.32f); add(r,max(abs(length(e.yz)-0.20f-0.16f*sat1(-e.x+0.1f))-0.028f,abs(e.x)-0.20f)*0.85f,6,1); add(r,max(length(e.yz)-0.18f,abs(e.x-0.08f)-0.02f),4,2); }
  for(int i=0;i<N;i++){ float3 q=toSmall(p,i); float s=WHERE[i].w,b=(length(q)-1.15f)*s; if(b>0.12f){ if(b<r.d) r.d=b; continue; } D k=small(q); if(k.d*s<r.d){ r=k; r.d*=s; if(i%2==1&&r.m==1) r.m=8; r.part=k.part+4*(i+1); } }
  return r; }
inline float map(float3 p,constant Params& P,device const float4* it){ float3 q=toShip(p); float b=length(q-float3(0,-0.05f,0.5f))-3.05f; if(b>0.5f) return b*SIZE; return ship(q).d*SIZE; }
inline Flat surface(float3 wp,float3 wn,constant Params& P,device const float4* it){ float3 p=toShip(wp); D r=ship(p); Flat f; f.bright=0; f.emi=0; f.metal=0; f.ink=0; f.id=r.m+20*(r.part/4); float2 k=float2(1,-1)*0.006f; float3 n=normalize(k.xyy*ship(p+k.xyy).d+k.yyx*ship(p+k.yyx).d+k.yxy*ship(p+k.yxy).d+k.xxx*ship(p+k.xxx).d); float edge=sat1((ship(p-n*0.045f).d+0.045f)/0.045f*1.1f-0.25f); int who=r.part/4; float3 q=p,m=n; float s=1; if(who>0){ q=toSmall(p,who-1); s=2.2f; m.xz=rot(TURN[who-1].x)*m.xz; m.xy=rot(TURN[who-1].y)*m.xy; m.yz=rot(TURN[who-1].z)*m.yz; } float3 a=abs(m); float2 uv=a.y>max(a.x,a.z)*1.05f?q.xz+float2(0,3):a.z>a.x?q.xy:q.zy+float2(5,0); float2 sz=who>0?float2(0.62f,0.40f):float2(0.44f,0.22f);
  if(r.m==0) plates(f,uv,p,n,edge,Paint{hex(0x8C8EA6),hex(0x7C7E98),hex(0x6B6C88),hex(0xE6E2EE),hex(0x9AA2BA),hex(0xF0F2FA),0.5f,0.5f},sz);
  else if(r.m==1) plates(f,uv,p,n,edge,VARIANT==1?Paint{hex(0xD8982A),hex(0xCA8A22),hex(0xB87A1A),hex(0xFFE08A),hex(0x9AA2BA),hex(0xF0F2FA),0.3f,0.6f}:Paint{hex(0xD03A28),hex(0xBE3022),hex(0xA4281E),hex(0xFF9470),hex(0x9AA2BA),hex(0xF0F2FA),0.3f,0.6f},sz);
  else if(r.m==8) plates(f,uv,p,n,edge,Paint{hex(0x2F9AA0),hex(0x288A92),hex(0x227882),hex(0xA8F2EC),hex(0x9AA2BA),hex(0xF0F2FA),0.3f,0.6f},sz);
  else if(r.m==5) plates(f,uv,p,n,edge,Paint{hex(0xE6D8B8),hex(0xDACBA8),hex(0xCCBC98),hex(0xFFFAE8),hex(0x9AA2BA),hex(0xF0F2FA),0.3f,0.5f},sz);
  else if(r.m==2) works(f,uv);
  else if(r.m==3){ float g=fract((q.y*2.2f+q.x)*1.4f); f.emi=who>0?(g>0.72f?hex(0xF0FFF8):g>0.42f?hex(0x7DF5DC):hex(0x1E94A4)):(abs(fract(p.z*9+p.x*9)-0.5f)<0.32f?hex(0xFFD868):hex(0x4A2A20)); f.base=f.lit=f.emi; }
  else if(r.m==4){ f.emi=hex(0xFFF0B0); f.base=f.lit=f.emi; }
  else if(r.m==6){ f.base=hex(0xC98630); f.lit=hex(0xFFE59A); f.metal=0.6f; }
  else { f.base=hex(0x7A2414); f.lit=hex(0xFF7A2E); float g=gn(p*7); if(g>0.05f) f.emi=g>0.30f?hex(0xFFC23A):hex(0xF0560E); }
  if(who==0&&r.m<2){ float b=1-ss(0.0f,0.11f,wound(p)+0.03f*gn(p*8)); if(b>0.3f){ f.base=mix(f.base,hex(0x2A1C26),0.86f); f.lit=mix(f.lit,hex(0x8A4A3A),0.8f); } }
  return f; }
inline void camera(float2 uv,constant Params& P,thread float3& ro,thread float3& rd){ openCamera(uv,ro,rd); }
inline float2 smallTo(int i,float3 v){ float3 q=v*WHERE[i].w; q.yz=q.yz*rot(TURN[i].z); q.xy=q.xy*rot(TURN[i].y); q.xz=q.xz*rot(TURN[i].x); return proj(q+WHERE[i].xyz); }
inline float4 under(float2 uv,constant Params& P,device const float4* it){ float s=float(P.seed); float3 c=wash(uv,s,hex(0x1A0812),hex(0x451020),hex(0x86202A),hex(0xD2482C),hex(0xFFB060),float2(-0.9f,1.5f),0.02f); c=max(c,dots(uv,s,0.8f)*step(lum(c),0.05f));
  float4 b=burst(uv,proj(float3(-0.30f,0.55f,-0.5f)),0.46f,3); c=mix(c,b.rgb,b.a); for(int k=-1;k<=1;k+=2){ float4 f=flame(uv,proj(float3(-2.5f,-0.05f,0.32f*k)),proj(float3(-3.9f,-0.05f,0.32f*k)),0.085f,float(k)+4,0); c=mix(c,f.rgb,f.a); }
  for(int i=0;i<N;i++) for(int k=-1;k<=1;k+=2){ float4 f=flame(uv,smallTo(i,float3(-0.98f,0,0.15f*k)),smallTo(i,float3(-2.0f,0,0.15f*k)),0.045f*WHERE[i].w*1.7f,float(i)+2,i%2==0?0:1); c=mix(c,f.rgb,f.a); }
  // distant fire
  for(int i=0;i<7;i++){ float3 h=h33(int3(i,4,17)); float2 a=float2(h.x*2.2f-1.1f,1.25f-1.5f*h.y),d=normalize(float2(h.z-0.5f,0.35f*(h.x-0.5f)))*0.20f; float4 l=bolt(uv,a,a+d,0.006f,i%2?hex(0xFF52D0):hex(0x6CFF7A)); c=mix(c,l.rgb,l.a); } return float4(c,1); }
inline float4 front(float2 uv,float4 c,float dep,constant Params& P,device const float4* it){ float4 b=burst(uv,proj(float3(-0.52f,0.12f,0.62f)),0.24f,11); if(b.a>0) c=float4(b.rgb,b.r>0.80f?1.0f:2.0f);
  for(int i=0;i<2;i++) for(int k=-1;k<=1;k+=2){ float2 a=smallTo(i,float3(0.75f,-0.02f,0.80f*k)),e=smallTo(i,float3(1.9f,-0.02f,0.80f*k)); float4 l=bolt(uv,a,e,0.013f,i==0?hex(0xFF3FD0):hex(0x4CFF6A)); if(l.a>0) c=l; }
  for(int i=0;i<16;i++){ float3 h=h33(int3(i,14,17)); float a=h.x*6.28f; float2 o=proj(float3(-0.52f,0.2f,0.62f))+float2(cos(a),sin(a))*(0.30f+0.42f*h.y); float2 d=rot(h.z*6)*(uv-o); float s=0.010f+0.020f*h.z; float q=max(abs(d.x)-s,abs(d.y)-s*0.6f); q=max(q,d.x*0.6f+d.y-s*0.6f); if(q<0.005f&&c.a>=0) c=float4(q<0?(i%3==0?hex(0xFFB02A):hex(0x9A90A8)):INK,1); } return c; }
