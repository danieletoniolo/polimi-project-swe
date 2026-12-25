// Stardust, drawn: a piece of ship with its pipes open to a golden storm, and the storm going in.
#define STEP 0.66f
#define AT float2(0.05f,0.10f)
#define TILT -0.12f
#define SIZE 1.12f
#define FAR 40.0f
#define SHADOWFAR 7.0f
#define SUN float3(-0.3420f,0.7100f,0.6156f)
#define BACK float3(0.8000f,0.1000f,-0.5916f)
#define SHADE float3(0.46f,0.38f,0.60f)
#define RIMC float3(1.0f,0.82f,0.30f)
#define YAW 0.42f
#define PITCH 0.30f
#include_hull
// 0 steel, 1 red, 2 dark works, 3 glass, 5 cream, 6 brass, 10 pipe, 14 dust heap, 15 inside a pipe
constant float3 MOUTH[6]={float3(1.62f,0.02f,0),float3(0.24f,1.50f,0),float3(-0.24f,1.50f,0),float3(-1.62f,0.40f,0),float3(-1.62f,0.0f,0),float3(-1.62f,-0.40f,0)};
constant float3 LOOK[6]={float3(1,0,0),float3(0,1,0),float3(0,1,0),float3(-1,0,0),float3(-1,0,0),float3(-1,0,0)};
inline D ship(float3 p){ D r{1e9,0,0}; float b=box(p,float3(0.92f,0.86f,0.52f),0.17f); add(r,b,0,2); if(b<0.3f){ add(r,shell(b,0.050f,-(max(abs(p.x)-0.70f,abs(p.y)-0.64f))),5,2); add(r,box(p-float3(0,0,0.53f),float3(0.66f,0.60f,0.030f),0.05f),0,2); }
  // round hatch with a wheel, a gauge, small pipes
  { float3 h=p-float3(-0.16f,-0.04f,0.60f); float rr=length(h.xy); add(r,max(abs(rr-0.40f)-0.065f,abs(h.z)-0.065f),1,2); add(r,egg(h,float3(0.37f,0.37f,0.13f)),3,2); add(r,max(abs(rr-0.345f)-0.020f,abs(h.z)-0.10f),6,2);
    float an=atan2(h.y,h.x); float k=(floor(an/(2*PI)*8)+0.5f)/8*2*PI; add(r,length(h-float3(0.40f*cos(k),0.40f*sin(k),0.07f))-0.036f,6,2);
    float3 g=p-float3(0.47f,0.36f,0.57f); add(r,cylz(g,0.135f,0.06f,0.02f),6,2); add(r,cylz(g-float3(0,0,0.045f),0.105f,0.03f,0.01f),16,2);
    for(int i=0;i<3;i++){ float y=0.02f-0.12f*i; add(r,capsule(p,float3(0.34f,y,0.60f),float3(0.62f-0.05f*i,y,0.60f),0.036f),i==1?1:10,2); add(r,capsule(p,float3(0.62f-0.05f*i,y,0.60f),float3(0.62f-0.05f*i,-0.52f,0.58f),0.036f),i==1?1:10,2); } }
  // the open pipes: one ahead, two above, three behind, as on the tiles
  for(int i=0;i<6;i++){ float3 q=p-MOUTH[i]; float al=dot(q,LOOK[i]); float3 sd=q-LOOK[i]*al; float rr=length(sd); float R=i==0?0.215f:0.155f; if(max(rr-0.4f,abs(al+0.4f)-0.7f)>0.3f){ r.d=min(r.d,max(rr-0.4f,abs(al+0.4f)-0.7f)); continue; } float len=0.80f; add(r,max(max(rr-R,0.0f-1.0f),max(al,-al-len)),10,1); r.d=max(r.d,-max(rr-R+0.050f,-al-0.30f)); add(r,max(rr-R+0.045f,abs(al+0.29f)-0.02f),15,1);
    add(r,max(max(rr-R-0.070f,R-0.045f-rr),abs(al+0.045f)-0.045f),6,1); add(r,max(max(rr-R-0.050f,R-0.02f-rr),abs(al+0.50f)-0.050f),2,1); float3 t1=abs(LOOK[i].x)>0.5f?float3(0,1,0):float3(1,0,0),t2=float3(0,0,1); float an=atan2(dot(sd,t2),dot(sd,t1)); float k=(floor(an/(2*PI)*6)+0.5f)/6*2*PI; add(r,length(q-(t1*cos(k)+t2*sin(k))*(R+0.036f)-LOOK[i]*0.01f)-0.024f,2,1);
    // dust caked round each mouth
    float heap=length((q-float3(0,-R*0.75f,0.03f)+LOOK[i]*0.06f)*float3(1,1.25f,1))-R*0.62f; heap+=0.05f*gn(p*9)+0.03f*gn(p*19); add(r,heap*0.75f,14,2); }
  // and settled on top
  { float3 q=p-float3(0.55f,0.86f,0.05f); float d=egg(q,float3(0.40f,0.13f,0.40f))+0.05f*gn(p*8)+0.02f*gn(p*19); add(r,d*0.75f,14,2); q=p-float3(-0.70f,0.84f,0.10f); d=egg(q,float3(0.24f,0.10f,0.34f))+0.05f*gn(p*8); add(r,d*0.75f,14,2); }
  // grains the size of a fist
  for(int i=0;i<16;i++){ float3 h=h33(int3(i,41,7)),g=h33(int3(i,42,7)); float a=float(i)*2.4f; float R=1.75f+0.65f*h.x; float3 c=float3(R*cos(a),R*0.95f*sin(a)+0.15f,0.4f*h.y+0.3f); float s=0.045f+0.075f*h.z*h.z; float3 q=p-c; float b=length(q)-s*1.4f; if(b>0.1f){ r.d=min(r.d,b); continue; } q.xy=rot(g.x*6)*q.xy; q.yz=rot(g.y*6)*q.yz; q=abs(q); add(r,(max(dot(q,float3(0.62f,0.55f,0.56f)),q.y*1.25f)-s*0.62f)*0.8f,17,2); }
  return r; }
inline float map(float3 p,constant Params& P,device const float4* it){ float3 q=toShip(p); float b=length(q-float3(0,0.1f,0))-2.75f; if(b>0.5f) return b*SIZE; return ship(q).d*SIZE; }
inline Flat surface(float3 wp,float3 wn,constant Params& P,device const float4* it){ float3 p=toShip(wp); D r=ship(p); Flat f; f.bright=0; f.emi=0; f.metal=0; f.ink=0; f.id=r.m; float2 k=float2(1,-1)*0.006f; float3 n=normalize(k.xyy*ship(p+k.xyy).d+k.yyx*ship(p+k.yyx).d+k.yxy*ship(p+k.yxy).d+k.xxx*ship(p+k.xxx).d); float3 a=abs(n); float edge=sat1((ship(p-n*0.045f).d+0.045f)/0.045f*1.1f-0.25f); float2 uv=a.y>max(a.x,a.z)*1.05f?p.xz+float2(0,3):a.z>a.x?p.xy:p.zy+float2(5,0);
  // everything that looks up or into the wind is dusted
  float du=n.y*0.75f+0.5f*gn(p*4)+0.35f*gn(p*11);
  if(r.m==0) plates(f,uv,p,n,edge,Paint{hex(0x97A5BE),hex(0x8492AD),hex(0x74819D),hex(0xE4ECF8),hex(0x76839E),hex(0xFFFFFF),0.8f,0.4f},float2(0.44f,0.24f));
  else if(r.m==1) plates(f,uv,p,n,edge,VARIANT==1?Paint{hex(0x2F9AA0),hex(0x288A92),hex(0x227882),hex(0xA8F2EC),hex(0x76839E),hex(0xE4ECF8),0.6f,0.8f}:Paint{hex(0xC8402A),hex(0xB83422),hex(0xA42C1E),hex(0xFF9470),hex(0x76839E),hex(0xE4ECF8),0.6f,0.8f},float2(0.50f,0.40f));
  else if(r.m==5) plates(f,uv,p,n,edge,VARIANT==1?Paint{hex(0xB8C4CC),hex(0xA8B6C0),hex(0x98A6B2),hex(0xF4FBFF),hex(0x76839E),hex(0xE4ECF8),0.8f,0.8f}:Paint{hex(0xDCCBA0),hex(0xCFBE92),hex(0xC0AE82),hex(0xFFF6DA),hex(0x76839E),hex(0xE4ECF8),0.8f,0.8f},float2(0.42f,0.42f));
  else if(r.m==2) works(f,uv);
  else if(r.m==3){ float3 h=p-float3(-0.16f,-0.04f,0.60f); float g=h.y+0.4f*h.x*-1; f.emi=g>0.16f?hex(0xBFF4EA):g>-0.02f?hex(0x4FB4B8):hex(0x1E6478); float2 q=float2(dot(h,onShip(float3(1,0,0))),dot(h,onShip(float3(0,1,0)))); int m=crew((q-float2(0,0.05f))/0.36f); if(m==1) f.emi=float3(1); if(m==5||m==6) f.emi=hex(0xF28A24); if(m==2) f.emi=hex(0x2A1C30); if(m==4) f.emi=float3(1.1f); if(m==3) f.ink=1; f.base=f.lit=f.emi; }
  else if(r.m==6){ f.base=hex(0xC98630); f.lit=hex(0xFFE59A); f.metal=0.65f; }
  else if(r.m==10){ f.base=hex(0x9AA8C2); f.lit=float3(1); f.metal=0.70f; if(gn(p*7)>0.42f){ f.base=hex(0x9A5E34); f.metal=0.2f; } }
  else if(r.m==14){ f.base=hex(0xE8A81E); f.lit=hex(0xFFEE9A); f.bright=0.8f; float g=gn(p*24); if(g>0.42f) f.ink=0.75f; else if(g<-0.46f){ f.emi=hex(0xFFFBD8); f.base=f.lit=f.emi; } }
  else if(r.m==15){ f.emi=gn(p*9)>0.0f?hex(0xFFC83A):hex(0xD87A14); f.base=f.lit=f.emi; }
  else if(r.m==16){ float3 g=p-float3(0.47f,0.36f,0.57f); f.base=hex(0xF6F0DC); f.lit=float3(1); f.bright=0.7f; float an=atan2(g.y,g.x),rr=length(g.xy); if(rr>0.070f&&rr<0.092f&&an>-0.8f&&an<0.6f){ f.base=hex(0xD8362A); f.lit=hex(0xFF7A5A); } if(rr>0.066f&&abs(fract(an*1.9f)-0.5f)<0.09f) f.ink=1; float2 nd=float2(cos(-0.35f),sin(-0.35f)); if(abs(dot(g.xy,float2(-nd.y,nd.x)))<0.010f&&dot(g.xy,nd)>-0.02f&&rr<0.085f) f.ink=1; if(rr<0.018f) f.ink=1; }
  else { f.base=hex(0xF0B42A); f.lit=hex(0xFFF6B8); f.bright=0.8f; }
  if(du>0.62f&&r.m!=14&&r.m!=17&&r.m!=3&&r.m!=15&&r.m!=16){ f.base=du<0.66f?hex(0xB87414):hex(0xEDB02A); f.lit=hex(0xFFF0A0); f.metal=0; f.ink*=0.3f; f.bright=0.6f; }
  return f; }
inline void camera(float2 uv,constant Params& P,thread float3& ro,thread float3& rd){ openCamera(uv,ro,rd); }
// the storm: arms of dust wound round the ship, in flat ochres, with the grain drawn on
inline float arm(float2 d,float s){ float r=length(d),a=atan2(d.y,d.x); float t=a*2+log(max(r,0.02f))*3.4f+s; float w=0.55f*gn(float3(d*2.2f,s))+0.28f*gn(float3(d*5.0f,s+3)); return sin(t+w*2.4f)+0.55f*w; }
inline float4 under(float2 uv,constant Params& P,device const float4* it){ float s=float(P.seed); float2 d=(uv-float2(0.02f,0.08f))*float2(1,0.92f); d=rot(0.35f)*d; d.y*=1.35f; float r=length(d); float v=arm(d,s),up=arm(d+0.05f*rot(0.35f)*float2(-0.5f,0.85f),s); float fade=ss(1.9f,0.5f,r); float h=v*0.55f+0.5f*fade-0.18f; float3 c=wash(uv,s,hex(0x17100E),hex(0x33230F),hex(0x5E4114),hex(0x9A6E1C),hex(0xE8BC4A),float2(-0.9f,1.5f),-0.05f);
  if(h>0.0f) c=hex(0x6E4A12); if(h>0.14f) c=hex(0xA06C16); if(h>0.32f) c=hex(0xCE921E); if(h>0.52f) c=hex(0xEDB634); if(h>0.70f) c=hex(0xFFDE70); if(h>0.14f&&up<v-0.10f) c=mix(c,hex(0xFFE890),0.35f); if(h>0&&h<0.016f) c=INK*2;
  // grain, strewn along the arms
  for(int k=0;k<3;k++){ float q=k==0?26.0f:k==1?46.0f:15.0f; float2 g=uv*q; int2 i=int2(floor(g)); for(int y=-1;y<=1;y++)for(int x=-1;x<=1;x++){ int2 j=i+int2(x,y); float3 e=h33(int3(j,k+60)); if(e.z>0.30f+0.35f*sat1(h)) continue; float2 o=(g-float2(j)-e.xy)/q; float3 e2=h33(int3(j,k+80)); float R=(k==0?0.0065f:k==1?0.0034f:0.011f)*(0.6f+0.8f*e2.x); float l=length(o); if(k==2){ float ray=max(abs(o.x)*0.14f+abs(o.y),abs(o.x)+abs(o.y)*0.14f); l=min(abs(o.x)*6+abs(o.y),abs(o.x)+abs(o.y)*6); if(e2.y>0.35f) continue; if(l<0.030f) c=hex(0xFFFBE0); } else if(l<R) c=e2.y<0.5f?hex(0xFFF2B0):e2.y<0.8f?hex(0xFFC83A):hex(0x7A4C10); } }
  return float4(c,1); }
// what goes down each pipe, in front
inline float4 front(float2 uv,float4 c,float dep,constant Params& P,device const float4* it){ for(int i=0;i<6;i++){ float R=i==0?0.215f:0.155f; float2 a=proj(MOUTH[i]-LOOK[i]*0.05f),b=proj(MOUTH[i]+LOOK[i]*0.62f); float2 d=b-a; float L=length(d); d/=L; float2 q=uv-a; float x=dot(q,d)/L; float side=dot(q,float2(-d.y,d.x)); side-=0.10f*x*x*(i%2==0?1.0f:-1.0f); float w=mix(R*0.70f,R*2.1f,sat1(x))*SIZE/2.7f; if(x<0.02f||x>1.0f||abs(side)>w) continue; for(int k=0;k<26;k++){ float3 h=h33(int3(k,i,91)); float xx=0.05f+0.93f*h.x; float2 o=float2((x-xx)*L,side-(h.y*2-1)*mix(R*0.62f,R*1.9f,xx)*SIZE/2.7f); float s=0.0045f+0.0085f*h.z*xx+0.003f; float l=length(o*float2(0.45f,1)); if(l<s+0.0035f){ c=float4(l<s?(h.z>0.5f?hex(0xFFF0A0):hex(0xFFC030)):INK,2); } } } return c; }
