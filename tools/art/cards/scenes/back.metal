// The back of a card, drawn: the badge of the trade, a winged hatch with the level on it in lights. variant: the level.
#define STEP 0.66f
#define AT float2(0.0f,-0.02f)
#define TILT 0.0f
#define SIZE 1.0f
#define FAR 40.0f
#define SHADOWFAR 7.0f
#define SUN float3(-0.6100f,0.7300f,0.3080f)
#define BACK float3(0.8000f,0.1000f,-0.5916f)
#define SHADE float3(0.40f,0.40f,0.66f)
#define RIMC float3(0.62f,0.80f,1.0f)
#define YAW 0.0f
#define PITCH 0.0f
#include_hull
// 0 steel, 1 the level's colour, 2 dark works, 4 fire inside, 5 cream, 6 brass, 7 feathers, 8 numeral, 9 star
inline float numeral(float2 q,uint v){ if(v==2) q*=1.20f; float n=v==2?0.30f:0.0f; q.x=abs(q.x)-n; float d=box2(q,float2(0.155f,0.52f)); float cap=v==2?box2(float2(q.x+n-0.0f,abs(q.y)-0.54f),float2(0.64f,0.105f)):box2(float2(q.x,abs(q.y)-0.54f),float2(0.36f,0.105f)); return min(d,cap)/(v==2?1.20f:1.0f); }
inline float star(float2 q,float R){ float a=atan2(q.x,q.y),s=2*PI/5; a=abs(a-round(a/s)*s); float l=length(q); float2 p=l*float2(cos(a),sin(a)); float2 A=float2(R,0),B=0.44f*R*float2(cos(PI/5),sin(PI/5)); float2 e=normalize(B-A); return dot(p-A,float2(-e.y,e.x))*-1.0f; }
constant int F=8;
inline float3 feather(float3 a,int i,int row,thread float& len){ float t=float(i)/float(F-1); float ang=mix(-0.10f,1.22f,t)+0.05f*row; len=(row==0?1.0f:0.60f)*(1.18f+0.62f*sin(t*2.5f)); float3 q=a-float3(0.80f+0.20f*(1-t),-0.42f+1.10f*t,-0.16f-0.030f*i+0.16f*row); q.xy=rot(-ang)*q.xy; q.y+=0.10f*q.x*q.x; return q; }
inline D badge(float3 p,uint v){ D r{1e9,0,0}; float3 a=float3(abs(p.x),p.y,p.z); float rr=length(p.xy),an=atan2(p.y,p.x);
  // the hatch
  add(r,cylz(p,1.02f,0.14f,0.05f),2,2); add(r,length(float2(rr-1.02f,p.z-0.08f))-0.135f,1,1); add(r,max(abs(rr-0.865f)-0.030f,abs(p.z-0.13f)-0.05f),6,1); add(r,egg(p-float3(0,0,0.02f),float3(0.86f,0.86f,0.23f)),0,2);
  { float k=(floor(an/(2*PI)*16)+0.5f)/16*2*PI; add(r,length(p-float3(1.02f*cos(k),1.02f*sin(k),0.215f))-0.042f,6,2); } { float k=round((an-PI/4)/(PI/2))*(PI/2)+PI/4; float2 d=float2(cos(k),sin(k)); float2 q=float2(dot(p.xy,d),dot(p.xy,float2(-d.y,d.x))); add(r,box(float3(q.x-1.05f,q.y,p.z-0.12f),float3(0.21f,0.120f,0.155f),0.04f),2,2); add(r,cylz(float3(q.x-1.10f,q.y,p.z-0.26f),0.062f,0.05f,0.015f),6,2); }
  // the level, standing out in lights
  { float d=numeral(p.xy,v); add(r,max(d-0.055f,abs(p.z-0.24f)-0.075f),1,2); add(r,max(d,abs(p.z-0.29f)-0.075f),8,2); }
  // wings of plate, two rows of feathers
  if(a.x<2.75f&&p.y>-1.5f&&p.y<2.6f) for(int row=0;row<2;row++) for(int i=0;i<F;i++){ float L; float3 q=feather(a,i,row,L); float w=0.150f*(1-0.55f*sat1((q.x/L-0.72f)/0.28f)); float d=box(q-float3(L*0.5f,0,0),float3(L*0.5f,w,0.022f),0.03f)*0.8f; add(r,d,row==0?7:(i%2==0?5:5),4+i+row*F); if(row==1) add(r,length(q-float3(L*0.86f,0,0.03f))-0.030f,6,2); }
  add(r,egg(a-float3(1.02f,0.30f,0.02f),float3(0.20f,0.62f,0.16f)),1,2);
  // a star over it, a bar and its two jets under it
  add(r,max(star(p.xy-float2(0,1.44f),0.40f),abs(p.z-0.10f)-0.07f+0.14f*length(p.xy-float2(0,1.44f)))*0.8f,9,2); add(r,box(p-float3(0,1.10f,0.02f),float3(0.24f,0.12f,0.10f),0.03f),2,2);
  add(r,box(p-float3(0,-1.17f,0.02f),float3(0.62f,0.10f,0.13f),0.04f),2,2); for(int i=0;i<2;i++){ float3 e=float3(i==0?a.x-0.40f:p.x,p.y+(i==0?1.36f:1.44f),p.z-0.02f); float R=i==0?0.17f:0.21f; float l=length(e.xz),b=R*0.80f+0.32f*sat1(-e.y+0.14f)*R*1.9f; add(r,max(abs(l-b)-0.026f,abs(e.y)-0.18f)*0.82f,6,1); for(int k=0;k<2;k++){ float y=0.08f-0.13f*k; add(r,length(float2(l-(R*0.80f+0.32f*sat1(-y+0.14f)*R*1.9f)-0.026f,e.y-y))-0.022f,6,1); } add(r,max(l-b+0.02f,abs(e.y+0.02f)-0.02f),4,3); }
  return r; }
inline float map(float3 p,constant Params& P,device const float4* it){ return badge(toShip(p),P.variant).d*SIZE; }
inline Flat surface(float3 wp,float3 wn,constant Params& P,device const float4* it){ uint v=P.variant; float3 p=toShip(wp); D r=badge(p,v); Flat f; f.bright=0; f.emi=0; f.metal=0; f.ink=0; f.id=r.m+(r.part>3?r.part*20:0); float2 k=float2(1,-1)*0.005f; float3 n=normalize(k.xyy*badge(p+k.xyy,v).d+k.yyx*badge(p+k.yyx,v).d+k.yxy*badge(p+k.yxy,v).d+k.xxx*badge(p+k.xxx,v).d); float3 a=abs(n); float edge=sat1((badge(p-n*0.045f,v).d+0.045f)/0.045f*1.1f-0.25f); float2 uv=a.z>0.5f?p.xy:a.y>a.x?p.xz+float2(0,3):p.zy+float2(5,0); float rr=length(p.xy);
  Paint lead=v==2?Paint{hex(0x8A3FD0),hex(0x7C36C0),hex(0x6C2EAA),hex(0xE2B0FF),hex(0x8A94AE),hex(0xF0F4FF),0.2f,0.7f}:Paint{hex(0x2A78D8),hex(0x246CC6),hex(0x1E5CAE),hex(0xA4DCFF),hex(0x8A94AE),hex(0xF0F4FF),0.2f,0.7f};
  if(r.m==0) { uv=float2(atan2(p.y,p.x)*0.62f,rr); plates(f,uv,p,n,edge,Paint{hex(0x55607E),hex(0x4C5674),hex(0x434C68),hex(0xB4C0DA),hex(0x8A94AE),hex(0xE4ECF8),0.35f,0.4f},float2(0.42f,0.26f)); }
  else if(r.m==1){ if(rr>0.85f&&rr<1.2f&&r.part==1) uv=float2(atan2(p.y,p.x)*1.02f,p.z); plates(f,uv,p,n,edge,lead,float2(0.40f,0.34f)); }
  else if(r.m==2) works(f,uv);
  else if(r.m==4){ f.emi=hex(0xFFF6C8); f.base=f.lit=f.emi; }
  else if(r.m==5||r.m==7){ int id=r.part-4; int row=id/F; float L; float3 q=feather(float3(abs(p.x),p.yz),id%F,row,L); float3 h=h33(int3(id,p.x>0?1:2,3)); Paint w=r.m==5?lead:Paint{hex(0xC2CCE2),hex(0xB0BBD4),hex(0x9EAAC6),hex(0xFFFFFF),hex(0x76839E),hex(0xFFFFFF),0.35f,0.35f}; w.wear=0.05f; plates(f,float2(q.x+h.x*3,q.y+h.y*3),p,n,0,w,float2(0.52f,0.40f)); if(q.x>L*0.93f){ f.base=hex(0x9AA6C0); f.lit=float3(1); } f.base*=0.90f+0.18f*h.z; if(abs(q.y)<0.007f&&q.x<L*0.90f) f.ink=max(f.ink,0.75f); }
  else if(r.m==6){ f.base=hex(0xC98630); f.lit=hex(0xFFE59A); f.metal=0.65f; }
  else if(r.m==9){ float2 q=p.xy-float2(0,1.44f); f.base=hex(0xF2AE22); f.lit=hex(0xFFF0A0); f.bright=0.6f; float t=atan2(q.x,q.y)/(2*PI)*10; if(abs(fract(t+0.5f)-0.5f)<0.035f/max(length(q),0.05f)*0.35f) f.ink=0.8f; if(fmod(floor(t)+20,2.0f)<1) f.base=hex(0xD48A18); }
  else { f.base=hex(0xF1E6CC); f.lit=float3(1); f.bright=0.6f; float d=numeral(p.xy,v); if(n.z>0.6f){ if(abs(d+0.040f)<0.0060f) f.ink=0.75f; // bulbs down the middle of every stroke, and along the bars
      float2 b=p.xy*(v==2?1.20f:1.0f); float N=v==2?0.30f:0.0f; float2 q=float2(abs(b.x)-N,abs(b.y)); float2 c; float id; if(q.y>0.44f){ float s=0.158f; id=round(b.x/s); float lim=v==2?3.0f:1.0f; id=clamp(id,-lim,lim); c=float2(b.x-id*s,q.y-0.54f); id+=40; } else { float s=0.170f; id=clamp(round(b.y/s),-2.0f,2.0f); c=float2(q.x,b.y-id*s); id+=20; } float l=length(c); if(l<0.060f){ f.emi=l<0.030f?hex(0xFFFCE6):l<0.050f?hex(0xFFD84E):hex(0xF09A1E); f.base=f.lit=f.emi; f.ink=0; } if(abs(l-0.060f)<0.0085f) f.ink=1; } if(gn(p*9)>0.50f&&length(f.emi)<0.1f) f.base=hex(0xC9A878); }
  return f; }
inline void camera(float2 uv,constant Params& P,thread float3& ro,thread float3& rd){ openCamera(uv,ro,rd); }
inline float4 under(float2 uv,constant Params& P,device const float4* it){ float s=float(P.seed); bool two=P.variant==2; float3 c=two?wash(uv,s,hex(0x140A30),hex(0x34186A),hex(0x6A2AA6),hex(0xB65AD8),hex(0xF6B0F0),float2(-0.9f,1.5f),0.04f):wash(uv,s,hex(0x081230),hex(0x12306E),hex(0x1E58B0),hex(0x4C9CE4),hex(0xB8ECFF),float2(-0.9f,1.5f),0.04f);
  // rays from behind the badge
  float2 d=uv-float2(0,-0.02f); float an=atan2(d.y,d.x)+0.006f*gn(float3(d*9,s)),l=length(d); float ray=abs(fract(an/(2*PI)*24)-0.5f)*2; if(ray>0.52f) c=mix(c,two?hex(0xE08CFF):hex(0x7CCBFF),l<0.92f?0.34f:l<1.32f?0.20f:0.10f); if(abs(ray-0.52f)<0.020f/max(l,0.2f)*0.5f) c=mix(c,INK,0.45f); c=max(c,dots(uv,s,0.9f)*step(lum(c),0.12f));
  for(int i=-1;i<=1;i++){ float4 f=flame(uv,proj(float3(0.40f*i,-1.46f-(i==0?0.09f:0.0f),0)),proj(float3(0.40f*i,i==0?-3.35f:-2.75f,0)),i==0?0.105f:0.082f,float(i)+6,two?1:0); if(f.a>0) c=f.rgb; } return float4(c,1); }
inline float4 front(float2 uv,float4 c,float dep,constant Params& P,device const float4* it){ return c; }
