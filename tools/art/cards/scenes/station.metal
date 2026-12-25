// The abandoned station, drawn: a truck stop nobody stops at any more. items: one per crate left behind, x its colour.
#define STEP 0.62f
#define AT float2(0.13f,-0.06f)
#define TILT 0.13f
#define SIZE 0.99f
#define FAR 40.0f
#define SHADOWFAR 7.0f
#define SUN float3(-0.3420f,0.7100f,0.6156f)
#define BACK float3(0.8000f,0.1000f,-0.5916f)
#define SHADE float3(0.42f,0.36f,0.56f)
#define RIMC float3(1.0f,0.78f,0.50f)
#define YAW 0.50f
#define PITCH 0.40f
#include_hull
// 0 steel, 1 red, 2 dark works, 3 window, 5 cream, 6 brass, 8 awning, 9 sign, 10 solar, 11 lamp, 16 deck, 17 door, 20-23 crates
#define SIGNAT float3(-0.98f,0,-0.42f)
#define DINER float3(0.22f,0.47f,-0.42f)
inline float3 toSign(float3 p){ float3 r=onShip(float3(1,0,0)); float2 u=normalize(r.xz); float3 q=p-SIGNAT; float3 s=float3(dot(q.xz,u),q.y,dot(q.xz,float2(-u.y,u.x))); if(dot(float2(-u.y,u.x),onShip(float3(0,0,1)).xz)<0) s.z=-s.z; s.xy=rot(-0.13f)*s.xy; return s; }
inline float arrow(float2 q){ float d=box2(q-float2(-0.02f,1.98f),float2(0.50f,0.085f)); d=min(d,box2(q-float2(0.50f,1.62f),float2(0.085f,0.44f))); d=max(d,-(0.72f*(q.x-0.02f)+0.72f*(q.y-1.98f)-0.40f-0.045f)*-1.0f-9.0f); float2 t=q-float2(0.50f,0.98f); d=min(d,max(abs(t.x)*0.80f-t.y*0.60f-0.02f,t.y-0.26f)); return d; }
constant float3 STACK[4]={float3(0.10f,0,0.74f),float3(-0.24f,0,0.86f),float3(-0.04f,1,0.80f),float3(-0.52f,0,0.66f)};
inline float bite(float3 p){ float2 q=p.xz-float2(1.28f,0.86f); float th=atan2(q.y,q.x); return (length(q)-0.42f-0.12f*(saw(th*1.9f)-0.5f)-0.07f*(saw(th*4.3f)-0.5f))*0.60f; }
inline D ship(float3 p,constant Params& P,device const float4* it){ D r{1e9,0,0}; float3 a=float3(p.x,p.y,abs(p.z)); float rr=length(p.xz),an=atan2(p.z,p.x);
  // the platform, a bite out of its edge
  if(p.y<0.40f){ float bt=bite(p); add(r,max(max(rr-1.46f,abs(p.y)-0.075f),-bt),16,2); add(r,max(max(abs(rr-1.47f)-0.060f,abs(p.y)-0.120f),-bt-0.02f),1,2); add(r,max(max(rr-1.40f,abs(p.y+0.12f)-0.055f),-bt-0.10f),2,2); float k=clamp(round(an*12/(2*PI)),-6.0f,6.0f)*2*PI/12; float2 d=float2(cos(k),sin(k)); float al=dot(p.xz,d),ac=dot(p.xz,float2(-d.y,d.x)); add(r,max(box(float3(al-0.78f,p.y+0.17f,ac),float3(0.70f,0.060f,0.040f),0.01f),-bt-0.14f),2,2); add(r,max(length(float3(al-1.47f,p.y-0.135f,ac))-0.045f,-bt-0.03f),11,2);
    // underneath: a drum, a funnel, tanks, and the mast it hangs its aerials on
    add(r,cyly(p-float3(0,-0.38f,0),0.74f,0.20f,0.04f),0,1); add(r,max(abs(rr-0.75f)-0.03f,abs(abs(p.y+0.38f)-0.13f)-0.028f)*0.9f,1,1); float fr=0.62f+0.50f*(p.y+0.58f); add(r,max(rr-fr,max(p.y+0.56f,-1.28f-p.y))*0.86f,5,1); add(r,max(abs(rr-fr)-0.028f,abs(p.y+0.90f)-0.045f)*0.85f,2,1);
    for(int i=0;i<3;i++){ float t=float(i)*2.094f+1.15f; float3 c=p-float3(0.62f*cos(t),-0.80f,0.62f*sin(t)); add(r,length(c)-0.235f,i==1?5:6,2); add(r,max(abs(length(c.xz)-0.24f)-0.022f,abs(c.y)-0.030f)*0.9f,2,2); add(r,capsule(p,float3(0.62f*cos(t),-0.60f,0.62f*sin(t)),float3(0.40f*cos(t),-0.52f,0.40f*sin(t)),0.05f),2,2); }
    add(r,capsule(p,float3(0,-1.25f,0),float3(0.03f,-2.02f,0),0.050f),2,2); add(r,cyly(p-float3(0,-1.38f,0),0.17f,0.07f,0.02f),1,2); add(r,capsule(p,float3(-0.26f,-1.62f,0),float3(0.26f,-1.66f,0),0.022f),2,2); add(r,capsule(p,float3(-0.15f,-1.82f,0),float3(0.17f,-1.80f,0),0.018f),2,2); add(r,length(p-float3(0.03f,-2.07f,0))-0.060f,11,2); add(r,capsule(p,float3(0.26f,-1.66f,0),float3(0.30f,-1.90f,0.04f),0.012f),6,2); }
  // solar wings: one whole, one snapped
  { float3 s=p-float3(2.06f,0.04f,-0.10f); add(r,capsule(p,float3(1.40f,-0.02f,-0.05f),float3(1.86f,0.03f,-0.10f),0.038f),2,2); s.yz=rot(0.85f)*s.yz; add(r,box(s,float3(0.31f,0.022f,0.56f),0.012f),10,2); add(r,box(float3(s.x,s.y+0.03f,abs(s.z)-0.28f),float3(0.33f,0.018f,0.020f),0.006f),2,2);
    float3 t=p-float3(-1.94f,-0.10f,0.02f); add(r,capsule(p,float3(-1.40f,-0.02f,0),float3(-1.72f,-0.04f,0.02f),0.038f),2,2); t.xy=rot(0.42f)*t.xy; t.yz=rot(0.85f)*t.yz; float jag=t.z*0.8f+t.x*0.5f-0.10f+0.12f*(saw(t.x*4.5f)-0.5f); add(r,max(box(t,float3(0.29f,0.022f,0.52f),0.012f),jag)*0.85f,10,2); float3 w=p-float3(-2.22f,-0.62f,0.34f); w.xy=rot(1.1f)*w.xy; w.yz=rot(0.3f)*w.yz; add(r,max(box(w,float3(0.17f,0.020f,0.20f),0.01f),w.x+w.z*0.6f-0.12f)*0.85f,10,2); }
  // the diner
  { float3 b=p-DINER; float w=box(b,float3(0.66f,0.36f,0.40f),0.14f); if(w<0.5f){ add(r,w,5,0); add(r,shell(w,0.030f,abs(b.y+0.27f)-0.085f),1,0); add(r,shell(w,0.022f,max(abs(b.y-0.055f)-0.150f,max(b.x-0.60f,-0.14f-b.x))),3,0); add(r,shell(w,0.045f,abs(b.y+0.115f)-0.022f),6,0);
      add(r,box(b-float3(-0.38f,-0.10f,0.40f),float3(0.135f,0.250f,0.030f),0.02f),2,2); add(r,box(b-float3(-0.38f,-0.10f,0.425f),float3(0.100f,0.215f,0.025f),0.01f),17,2); }
    float roof=box(b-float3(0,0.40f,0),float3(0.80f,0.062f,0.54f),0.055f); add(r,roof,1,2); add(r,box(b-float3(0,0.475f,0),float3(0.66f,0.030f,0.42f),0.03f),5,2); add(r,cyly(b-float3(0.40f,0.56f,-0.10f),0.105f,0.085f,0.02f),0,2); add(r,cyly(b-float3(0.40f,0.68f,-0.10f),0.140f,0.022f,0.01f),2,2); add(r,box(b-float3(-0.02f,0.55f,0.14f),float3(0.15f,0.070f,0.11f),0.02f),2,2);
    // awning, one end down
    float3 aw=b-float3(0.24f,0.235f,0.565f); aw.xy=rot(0.10f)*aw.xy; aw.yz=rot(0.42f)*aw.yz; float sc=0.030f*(1-saw(aw.x*4.2f)); add(r,max(box(aw,float3(0.47f,0.014f,0.19f),0.008f),aw.z-0.15f-sc)*0.9f,8,2); add(r,capsule(b,float3(0.66f,0.10f,0.72f),float3(0.66f,-0.38f,0.74f),0.018f),2,2);
    // dish that points at nothing
    float3 d=b-float3(-0.38f,0.80f,-0.06f); add(r,capsule(b,float3(-0.38f,0.44f,-0.06f),float3(-0.38f,0.78f,-0.06f),0.030f),2,2); d.xy=rot(-0.55f)*d.xy; d.yz=rot(-0.75f)*d.yz; float3 c=d-float3(0,0.42f,0); float s=max(abs(length(c)-0.46f)-0.015f,d.y-0.13f); s=max(s,-(length(d-float3(0.24f,0.08f,0.10f))-0.12f)); add(r,s*0.9f,0,2); add(r,capsule(d,float3(0),float3(0.02f,0.36f,0),0.016f),2,2); add(r,length(d-float3(0.02f,0.37f,0))-0.042f,1,2); }
  // the sign, half its bulbs gone
  { float3 s=toSign(p); add(r,capsule(s,float3(0.14f,-0.10f,-0.05f),float3(0.14f,2.0f,-0.05f),0.036f),2,2); add(r,capsule(s,float3(-0.20f,-0.05f,-0.05f),float3(-0.20f,1.9f,-0.05f),0.036f),2,2); for(int i=0;i<3;i++) add(r,capsule(s,float3(-0.20f,0.25f+0.34f*i,-0.05f),float3(0.14f,0.42f+0.34f*i,-0.05f),0.016f),2,2); if(abs(s.z)<0.4f){ add(r,max(arrow(s.xy),abs(s.z-0.04f)-0.050f),9,2); add(r,max(length(s.xy-float2(-0.06f,1.50f))-0.345f,abs(s.z-0.02f)-0.060f),5,3); add(r,max(abs(length(s.xy-float2(-0.06f,1.50f))-0.345f)-0.030f,abs(s.z-0.02f)-0.085f),1,2); } }
  // two pumps, one with its hose on the ground
  for(int i=0;i<2;i++){ float3 b=p-float3(0.98f-0.34f*i,0.26f,0.36f+0.20f*i); b.xz=rot(0.12f-0.3f*i)*b.xz; if(i==1) b.xy=rot(0.10f)*b.xy; add(r,box(b,float3(0.105f,0.20f,0.080f),0.03f),1,2); add(r,box(b-float3(0,0.07f,0.075f),float3(0.075f,0.070f,0.012f),0.006f),18,2); add(r,length(b-float3(0,0.275f,0))-0.085f,5,2); add(r,capsule(b,float3(0.12f,0.06f,0),float3(0.17f,-0.08f,0.05f),0.018f),2,2); add(r,capsule(b,float3(0.17f,-0.08f,0.05f),float3(0.10f,-0.165f,0.15f),0.018f),2,2); add(r,capsule(b,float3(0.10f,-0.165f,0.15f),float3(i==0?0.12f:-0.12f,i==0?0.04f:-0.17f,i==0?0.02f:0.28f),0.018f),2,2); }
  // what was left behind
  for(uint i=0;i<min(P.count,4u);i++){ float3 o=p-float3(STACK[i].x,0.075f+0.135f+0.262f*STACK[i].y,STACK[i].z); o.xz=rot(0.35f*sin(float(i)*2.3f+0.4f))*o.xz; add(r,crateShape(o,0.285f),20+int(it[i].x),4); }
  // and what has come loose
  for(int i=0;i<9;i++){ float3 h=h33(int3(i,31,7)),g=h33(int3(i,32,7)); float3 c=float3(1.25f+0.9f*h.x,-0.35f-0.9f*h.y,0.75f+0.6f*h.z); if(i>5) c=float3(-1.2f-0.6f*h.x,-1.1f+0.5f*h.y,0.5f); float3 q=p-c; q.xy=rot(g.x*6)*q.xy; q.yz=rot(g.y*6)*q.yz; add(r,max(box(q,float3(0.04f+0.09f*g.z,0.014f,0.04f+0.07f*g.x),0.006f),(q.x*0.7f+q.z*0.7f)-0.05f),i%3==0?1:i%3==1?0:2,2); }
  return r; }
inline float map(float3 p,constant Params& P,device const float4* it){ float3 q=toShip(p); float b=length(q-float3(0,0.05f,0))-2.75f; if(b>0.5f) return b*SIZE; return ship(q,P,it).d*SIZE; }
inline Flat surface(float3 wp,float3 wn,constant Params& P,device const float4* it){ float3 p=toShip(wp); D r=ship(p,P,it); Flat f; f.bright=0; f.emi=0; f.metal=0; f.ink=0; f.id=r.m; float2 k=float2(1,-1)*0.006f; float3 n=normalize(k.xyy*ship(p+k.xyy,P,it).d+k.yyx*ship(p+k.yyx,P,it).d+k.yxy*ship(p+k.yxy,P,it).d+k.xxx*ship(p+k.xxx,P,it).d); float3 a=abs(n); float edge=sat1((ship(p-n*0.045f,P,it).d+0.045f)/0.045f*1.1f-0.25f); float n3=gn(p*13);
  float2 uv=r.part==1?float2(atan2(p.z,p.x)*0.70f,p.y):a.y>max(a.x,a.z)*1.05f?p.xz+float2(0,3):a.z>a.x?p.xy:p.zy+float2(5,0);
  Paint steel{hex(0xA79C90),hex(0x988D84),hex(0x867C76),hex(0xF4EADC),hex(0x6E6A78),hex(0xC8C6D2),1.25f,0.8f},cream{hex(0xDCC9A0),hex(0xD0BC92),hex(0xBFAA82),hex(0xFFF4D6),hex(0x857C78),hex(0xD6D2CE),1.15f,0.95f},red{hex(0xC0402C),hex(0xB03626),hex(0x9A2E22),hex(0xFF9A72),hex(0x8E8480),hex(0xE0DAD2),1.0f,1.0f}; if(VARIANT==1){ red.a=hex(0x2F9AA0); red.b=hex(0x288A92); red.c=hex(0x227882); red.lit=hex(0xA8F2EC); } if(VARIANT==2){ red.a=hex(0xD8982A); red.b=hex(0xCA8A22); red.c=hex(0xB87A1A); red.lit=hex(0xFFE08A); } if(VARIANT==3){ red.a=hex(0x3C9450); red.b=hex(0x348646); red.c=hex(0x2C783C); red.lit=hex(0xAEEBA6); }
  if(r.m==0) plates(f,uv,p,n,edge,steel,float2(0.40f,0.24f));
  else if(r.m==1) plates(f,uv,p,n,edge,red,float2(0.44f,0.30f));
  else if(r.m==2){ works(f,uv); f.base=mix(f.base,hex(0x4E4650),0.5f); }
  else if(r.m==16){ plates(f,uv,p,n,edge,Paint{hex(0x8E8580),hex(0x837A78),hex(0x776E70),hex(0xD8CCBC),hex(0x5E5A68),hex(0xA8A4B0),0.6f,0.6f},float2(0.42f,0.42f)); if(a.y>0.7f){ float rr=length(p.xz-float2(0.05f,0.35f)); if(abs(rr-0.92f)<0.030f&&n3<0.30f&&p.z>0.05f){ f.base=hex(0xF0C23A); f.lit=hex(0xFFF0A0); f.ink*=0.3f; } float st=fract((atan2(p.z,p.x))*7.0f); float R=length(p.xz); if(R>1.24f&&R<1.38f&&n3<0.42f){ bool y=st<0.5f; f.base=y?hex(0xE8B530):hex(0x2E2836); f.lit=y?hex(0xFFEFA0):hex(0x5E5468); } } }
  else if(r.m==3){ float g=fract((p.x*0.8f+p.y*1.5f)*1.7f); f.base=g>0.76f?hex(0x4E6A74):hex(0x1C2A34); f.lit=hex(0x8FB4B8); float3 b=p-DINER; float u=b.x/0.185f+0.3f; if(abs(fract(u)-0.5f)>0.45f&&a.z>0.5f) f.ink=1; float id=floor(u); if(a.z>0.5f&&id==1){ f.emi=b.y>0.12f?hex(0xFFE9A0):hex(0xFFC04A); float2 c=float2((fract(u)-0.5f)*0.185f,b.y+0.030f); if(box2(c,float2(0.040f,0.030f))<0.012f||abs(length(c-float2(0.052f,0))-0.022f)<0.008f||c.y<-0.045f) f.ink=1; f.base=f.lit=f.emi; } if(a.z>0.5f&&id==2){ float2 c=float2((fract(u)-0.5f)*0.185f,b.y-0.05f); float t=atan2(c.y,c.x),rd=length(c); if(abs(fract(t*1.11f+0.1f)-0.5f)*rd<0.006f||abs(rd-0.05f-0.01f*saw(t*1.11f))<0.004f) f.ink=1; } }
  else if(r.m==5&&r.part==3){ // on the sign: a cup, steaming
    float3 s=toSign(p); float2 q=(s.xy-float2(-0.06f,1.50f))/0.345f; f.base=hex(0xEBD9AC); f.lit=hex(0xFFF7DC); if(s.z>0){ float cup=max(abs(q.x+0.06f)-0.36f+0.10f*(-q.y),abs(q.y+0.22f)-0.30f); float ear=abs(length((q-float2(0.36f,-0.16f))*float2(1,1.1f))-0.17f)-0.050f; float d=min(cup,max(ear,-(q.x-0.28f))); float sau=max(abs(q.x)-0.56f,abs(q.y+0.60f)-0.045f); float steam=9; for(int i=0;i<3;i++){ float x=q.x+0.26f-0.20f*i+0.055f*sin(q.y*13+i); steam=min(steam,max(abs(x)-0.030f,abs(q.y-0.36f)-0.17f+0.05f*(i%2))); } d=min(d,min(sau,steam)); if(d<0){ f.base=steam<0?hex(0x8E5A3A):hex(0xB8372A); f.lit=steam<0?hex(0xB88660):hex(0xF07A5A); } if(abs(d)<0.022f) f.ink=1; if(max(abs(q.x+0.06f)-0.24f,abs(q.y+0.02f)-0.03f)<0&&cup<0){ f.base=hex(0x5A2A1A); f.lit=hex(0x8A4A2A); } } if(n3*0.8f+gn(p*4)>0.42f){ f.base=hex(0x9A5A34); f.lit=hex(0xD89A66); } }
  else if(r.m==5) plates(f,uv,p,n,edge,cream,float2(0.60f,0.36f));
  else if(r.m==6){ f.base=hex(0xA87038); f.lit=hex(0xF2C884); f.metal=0.55f; if(n3>0.25f) f.base=hex(0x7C4A28); }
  else if(r.m==8){ float st=fract((p.x-DINER.x)*5.2f); bool w=st<0.5f; f.base=w?hex(0xE6D6B4):red.b; f.lit=w?hex(0xFFF8E4):red.lit; if(min(st,min(abs(st-0.5f),1-st))<0.030f) f.ink=0.8f; }
  else if(r.m==9){ float3 s=toSign(p); f.base=hex(0xC23C2C); f.lit=hex(0xFF8E68); if(s.z>0.05f){ float d=arrow(s.xy); if(abs(d+0.020f)<0.0065f) f.ink=0.9f; // bulbs run along the arrow
      float2 q=s.xy; float along=q.y>1.90f?q.x:0.50f+(1.98f-q.y); float2 c; float id; if(q.y>1.895f&&q.x<0.44f){ id=round(q.x/0.115f); c=float2(q.x-id*0.115f,q.y-1.98f); } else { id=round((1.98f-q.y)/0.115f); c=float2(q.x-0.50f,1.98f-q.y-id*0.115f); id+=20; } if(id<27){ float rd=length(c); bool on=h11(id*1.7f+2.0f)>0.52f; if(rd<0.036f){ f.ink=0; if(on){ f.emi=rd<0.020f?hex(0xFFFBE0):hex(0xFFD45A); f.base=f.lit=f.emi; } else { f.base=hex(0x4A3A40); f.lit=hex(0x8A7A78); } } if(abs(rd-0.036f)<0.0075f) f.ink=1; } } if(n3>0.40f){ f.base=mix(f.base,hex(0x7A4A2A),0.7f); } }
  else if(r.m==10){ f.base=hex(0x28507E); f.lit=hex(0x7EC0EA); float2 q=float2(p.x,p.z+p.y*0.6f)*9.5f; float2 c=abs(fract(q)-0.5f); if(max(c.x,c.y)>0.45f) f.ink=0.85f; float3 h=h33(int3(floor(float3(q,2)))); if(h.x>0.82f){ f.base=hex(0x16243A); f.lit=hex(0x3A5878); } else if(h.x<0.2f) f.base=hex(0x3C6EA2); }
  else if(r.m==11){ bool on=h33(int3(floor(p*5))).x>0.45f||p.y<-1.5f; if(on){ f.emi=p.y<-1.5f?hex(0xFF5A3A):hex(0xFFD868); f.base=f.lit=f.emi; } else { f.base=hex(0x6A5A50); f.lit=hex(0xB8A890); } }
  else if(r.m==17){ f.base=hex(0x241C2A); f.lit=hex(0x4A3C50); if(p.y-DINER.y<-0.02f&&p.x-DINER.x>-0.40f) f.base=hex(0x5A3A2A); }
  else if(r.m==18){ f.base=hex(0x1E2A2A); f.lit=hex(0x6E9A8A); if(abs(fract(p.y*26)-0.5f)<0.14f&&p.x>0.8f) f.emi=hex(0x9AE86A); }
  else { int i=0; float best=9; for(uint j=0;j<min(P.count,4u);j++){ float3 o=p-float3(STACK[j].x,0.21f+0.262f*STACK[j].y,STACK[j].z); float d=max(abs(o.x),max(abs(o.y),abs(o.z))); if(d<best){best=d;i=int(j);} } float3 o=p-float3(STACK[i].x,0.21f+0.262f*STACK[i].y,STACK[i].z); float t=0.35f*sin(float(i)*2.3f+0.4f); o.xz=rot(t)*o.xz; float3 m=n; m.xz=rot(t)*m.xz; crateFace(f,o/0.285f,abs(m),r.m-20,p); }
  return f; }
inline void camera(float2 uv,constant Params& P,thread float3& ro,thread float3& rd){ openCamera(uv,ro,rd); }
inline float4 under(float2 uv,constant Params& P,device const float4* it){ float s=float(P.seed); float3 c=wash(uv,s,hex(0x140D12),hex(0x33231F),hex(0x5E4232),hex(0xA67C52),hex(0xF0D2A0),float2(-0.9f,1.5f),0.01f); c=max(c,dots(uv,s,0.9f)*step(lum(c),0.10f)); return float4(c,1); }
inline float4 front(float2 uv,float4 c,float dep,constant Params& P,device const float4* it){ return c; }
