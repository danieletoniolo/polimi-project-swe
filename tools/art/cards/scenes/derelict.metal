// The abandoned ship, drawn: a liner from better days, its tail torn off and its side open.
#define STEP 0.60f
#define AT float2(-0.17f,0.02f)
#define TILT -0.46f
#define SIZE 0.94f
#define FAR 40.0f
#define SHADOWFAR 7.0f
#define SUN float3(-0.3420f,0.7100f,0.6156f)
#define BACK float3(0.8000f,0.1000f,-0.5916f)
#define SHADE float3(0.36f,0.40f,0.60f)
#define RIMC float3(0.62f,0.88f,1.0f)
#define YAW 0.62f
#define PITCH 0.16f
#include_hull
// 0 livery, 1 red, 2 dark works, 3 glass, 5 cream, 6 brass, 9 inside, 11 emergency lamp, 12 copper, 13 paper, 14 bunk, 15 cup
inline float fus(float3 p){ float m=length(float2(length(p.yz)-0.0f,max(abs(p.x)-1.05f,0.0f)*0.62f))-0.64f; return m*0.92f; }
#define HOLE float2(0.28f,0.88f)
inline float hole(float3 p){ float2 q=float2(p.x-HOLE.x,(atan2(p.z,p.y)-HOLE.y-0.42f)*0.64f); float th=atan2(q.y,q.x); float j=0.17f*(saw(th*1.75f+0.3f)-0.5f)+0.10f*(saw(th*4.1f)-0.5f)+0.06f*gn(float3(q*5,2)); return (length(q/float2(0.86f,0.46f))-1-j)*0.32f; }
inline float cutAt(float3 p){ float an=atan2(p.z,p.y); return -1.12f+0.14f*(saw(an*1.3f+0.2f)-0.5f)*2+0.07f*(saw(an*3.7f)-0.5f)*2; }
inline float3 toTail(float3 p){ float3 q=p-float3(-0.74f,-0.26f,0.02f); q.x+=1.12f; q.xy=rot(-0.30f)*q.xy; q.xz=rot(0.10f)*q.xz; q.x-=1.12f; return q; }
inline void body(thread D& r,float3 p,bool tail){ float f=fus(p),cut=(p.x-cutAt(p))*0.62f; float side=tail?cut:-cut; if(max(f,side)>0.35f){ add(r,max(f,side),0,0); return; }
  float cavity=max(f+0.060f,tail?-1.62f-p.x:p.x-1.18f); float h=max(max(f,side),-cavity); if(!tail) h=max(h,-max(hole(p),-(f+0.30f))); add(r,h,f<-0.030f?9:0,0);
  // ribs and decks, bare where the skin has gone
  float ins=max(f+0.045f,side+0.02f); float k=clamp(round(p.x/0.29f),tail?-6.0f:-3.0f,tail?-4.0f:4.0f); add(r,max(max(abs(f+0.075f)-0.030f,abs(p.x-k*0.29f)-0.022f),max(side-0.10f,tail?-9.0f:p.z-0.10f-0.16f*h11(k+5.5f))),2,0);
  add(r,max(ins,abs(p.y+0.20f)-0.022f),14,2); add(r,max(ins,abs(p.y-0.22f)-0.020f),14,2); }
inline D ship(float3 p){ D r{1e9,0,0}; float3 t=toTail(p); body(r,p,false); body(r,t,true); float f=fus(p),ft=fus(t);
  // nose: a cockpit with a cracked wrap-round window, a cream cap, trim along the flanks
  if(f<0.3f&&p.x>0.7f){ add(r,shell(f,0.045f,1.86f-p.x),1,0); add(r,shell(f,0.020f,max(max(1.22f-p.x,p.x-1.62f),max(0.10f-p.y,p.y-0.42f))),3,0); add(r,shell(f,0.050f,max(max(1.17f-p.x,p.x-1.67f),abs(abs(p.y-0.26f)-0.185f)-0.028f)),5,0); }
  // rings on the skin
  add(r,shell(f,0.040f,max(abs(p.x-1.08f)-0.035f,-1.0f)),2,0); add(r,shell(ft,0.045f,abs(t.x+1.46f)-0.055f),1,0);
  // what is left of the cabin: a bunk, a locker, a lamp still on
  add(r,box(p-float3(0.62f,-0.11f,-0.02f),float3(0.28f,0.055f,0.17f),0.02f),13,2); add(r,box(p-float3(0.80f,-0.030f,-0.02f),float3(0.075f,0.045f,0.13f),0.02f),5,2); add(r,box(p-float3(-0.26f,-0.01f,-0.10f),float3(0.13f,0.17f,0.11f),0.015f),1,2); add(r,box(p-float3(0.10f,-0.33f,0.10f),float3(0.15f,0.11f,0.14f),0.015f),6,2); add(r,length(p-float3(0.22f,0.155f,0.02f))-0.052f,11,2); add(r,capsule(p,float3(0.22f,0.20f,0.02f),float3(0.22f,0.17f,0.02f),0.030f),2,2);
  // skin peeled back round the wound
  for(int i=0;i<11;i++){ float3 h=h33(int3(i,5,3)); float th=float(i)/11*2*PI+0.3f*h.x; float2 e=float2(cos(th)*0.84f,sin(th)*0.45f); float an=HOLE.y+0.42f+e.y/0.64f; float3 n=float3(0,cos(an),sin(an)),b=float3(HOLE.x+e.x,n.y*0.62f,n.z*0.62f); float3 o=normalize(n*1.0f+float3(cos(th),0,0)*0.55f+float3(0,-sin(an),cos(an))*sin(th)*0.55f)*(0.12f+0.17f*h.y); float3 q=p-b; float k=sat1(dot(q,o)/dot(o,o)); float3 s=normalize(cross(o,n)); float across=dot(q-o*k,s),up=length(q-o*k-s*across); add(r,max(abs(across)-0.090f*(1-k)-0.004f,up-0.014f)*0.75f,0,2); }
  // cables that still hold the tail
  for(int i=0;i<5;i++){ float3 h=h33(int3(i,8,1)); float an=float(i)*1.25f+0.3f; float3 a=float3(-0.95f,0.46f*cos(an),0.46f*sin(an)),b=float3(-2.06f,0.42f*cos(an+0.4f)-0.34f,0.42f*sin(an+0.4f)); float u=sat1((a.x-p.x)/(a.x-b.x)); float3 c=mix(a,b,u); c.y-=(0.10f+0.22f*h.x)*4*u*(1-u); c.z+=0.10f*(h.y-0.3f)*4*u*(1-u); add(r,(length(p-c)-0.026f-0.016f*h.z)*0.62f,i%2==0?12:2,2); }
  // fins and a dead engine on the tail; one of the three is a stump
  { float an=atan2(t.z,t.y); for(int i=0;i<3;i++){ float a0=float(i)*2.094f+0.35f; float2 d=float2(cos(a0),sin(a0)); float al=dot(t.yz,d),ac=dot(t.yz,float2(-d.y,d.x)); float len=i==2?0.80f:1.32f; float x=t.x+1.55f+0.62f*(al-0.4f); float fin=max(abs(ac)-0.045f*(1.3f-al*0.5f),max(max(abs(x)-0.40f+0.16f*al,al-len+(i==2?0.12f*saw(x*5):0.0f)),-al))*0.66f; add(r,fin,1,2); if(i!=2) add(r,capsule(float3(t.x,al,ac),float3(-2.30f,1.28f,0),float3(-1.86f,1.28f,0),0.055f),5,2); }
    float3 z=t-float3(-2.02f,0,0); float zr=0.24f+0.42f*sat1(-z.x+0.20f)*0.55f; add(r,max(abs(length(z.yz)-zr)-0.024f,abs(z.x)-0.26f)*0.84f,6,1); add(r,max(length(z.yz)-0.22f,abs(z.x-0.14f)-0.02f),2,2); for(int i=0;i<2;i++) add(r,length(float2(length(z.yz)-(0.24f+0.23f*sat1(-(0.02f-0.16f*i)+0.20f))-0.026f,z.x-0.02f+0.16f*i))-0.022f,6,1); }
  // a dish that lost its aim
  { float3 d=p-float3(1.00f,0.98f,-0.10f); add(r,capsule(p,float3(1.00f,0.55f,-0.10f),float3(1.00f,0.90f,-0.10f),0.026f),2,2); d.xy=rot(0.75f)*d.xy; d.yz=rot(-0.5f)*d.yz; float3 c=d-float3(0,0.34f,0); float s=max(abs(length(c)-0.38f)-0.014f,d.y-0.10f); s=max(s,-(length(d-float3(-0.20f,0.05f,0.12f))-0.10f)); add(r,s*0.9f,5,2); add(r,capsule(d,float3(0,0,0),float3(0.02f,0.30f,0),0.014f),2,2); add(r,length(d-float3(0.02f,0.31f,0))-0.035f,1,2); }
  // things that floated out
  for(int i=0;i<13;i++){ float3 h=h33(int3(i,21,7)),g=h33(int3(i,22,7)); float3 c=float3(-1.5f+2.6f*h.x,-1.35f+0.95f*h.y+(i%3==0?2.1f:0.0f),0.55f+0.7f*h.z); if(i<4) c=float3(-0.10f+0.34f*i,-0.62f-0.20f*h.y,1.00f+0.2f*h.z); float3 q=p-c; float b=length(q)-0.24f; if(b>0.15f){ add(r,b,2,2); r.d=min(r.d,b); continue; } q.xy=rot(g.x*6)*q.xy; q.yz=rot(g.y*6)*q.yz; if(i==1){ float cr=length(q.xz); add(r,max(max(cr-0.075f,abs(q.y)-0.085f),-max(cr-0.058f,-0.06f-q.y)),15,2); add(r,length(float2(length((q.xy-float2(0.09f,0)))-0.045f,q.z))-0.013f,15,2); } else if(i<8&&i%2==0){ add(r,(box(q-float3(0,0.05f*sin(q.x*14),0),float3(0.095f,0.006f,0.13f),0.004f))*0.7f,16,2); } else add(r,max(box(q,float3(0.05f+0.09f*g.z,0.014f,0.05f+0.07f*g.x),0.006f),(q.x*0.7f+q.z*0.7f)-0.05f),i%2==0?0:1,2); }
  return r; }
inline float map(float3 p,constant Params& P,device const float4* it){ float3 q=toShip(p); float b=length(q-float3(-0.35f,0.0f,0))-3.05f; if(b>0.5f) return b*SIZE; return ship(q).d*SIZE; }
inline Flat surface(float3 wp,float3 wn,constant Params& P,device const float4* it){ float3 p=toShip(wp); D r=ship(p); Flat f; f.bright=0; f.emi=0; f.metal=0; f.ink=0; f.id=r.m; float2 k=float2(1,-1)*0.006f; float3 n=normalize(k.xyy*ship(p+k.xyy).d+k.yyx*ship(p+k.yyx).d+k.yxy*ship(p+k.yxy).d+k.xxx*ship(p+k.xxx).d); float3 a=abs(n); float edge=sat1((ship(p-n*0.045f).d+0.045f)/0.045f*1.1f-0.25f); float3 q=p; bool tail=p.x<-1.0f&&fus(toTail(p))<fus(p)+0.02f; if(tail) q=toTail(p); float an=atan2(q.z,q.y); float n3=gn(p*13);
  float2 uv=r.part==0?float2(q.x+0.02f,abs(an)*0.62f):r.part==1?float2(q.x+5,an*0.30f):a.y>max(a.x,a.z)*1.05f?p.xz+float2(0,3):a.z>a.x?p.xy:p.zy+float2(5,0);
  Paint cream{hex(0xCFCDBE),hex(0xC1C0B2),hex(0xAFB0A6),hex(0xFBFAEE),hex(0x7C889C),hex(0xCBD6E6),1.15f,0.95f},teal{hex(0x3F8890),hex(0x397C86),hex(0x316E7A),hex(0xA6E4E0),hex(0x7C889C),hex(0xCBD6E6),1.1f,1.0f},red{hex(0xB23A2C),hex(0xA43226),hex(0x902A22),hex(0xF08A6A),hex(0x7C889C),hex(0xCBD6E6),1.0f,1.05f}; if(VARIANT==1){ red.a=hex(0x3A7A6A); red.b=hex(0x326E60); red.c=hex(0x2A6054); red.lit=hex(0x9CE0C8); } if(VARIANT==2){ red.a=hex(0xC87A2A); red.b=hex(0xBA6E22); red.c=hex(0xA8621C); red.lit=hex(0xFFC888); } if(VARIANT==3){ red.a=hex(0x7A3A6A); red.b=hex(0x6E3260); red.c=hex(0x602A54); red.lit=hex(0xDC98CC); } if(VARIANT==1){ teal.a=hex(0xB8862E); teal.b=hex(0xAA7A28); teal.c=hex(0x986A20); teal.lit=hex(0xFFDC92); } if(VARIANT==2){ teal.a=hex(0x5A6EA8); teal.b=hex(0x50639A); teal.c=hex(0x46588A); teal.lit=hex(0xB8CCFF); } if(VARIANT==3){ teal.a=hex(0x5E8A4A); teal.b=hex(0x547E42); teal.c=hex(0x486E38); teal.lit=hex(0xC2EBA2); }
  // near the wound everything is burnt
  float burn=0; if(r.part==0&&!tail) burn=1-ss(0.0f,0.060f,hole(p)+0.018f*gn(float3(uv*9,3))); burn=max(burn,1-ss(0.02f,0.16f,abs(q.x-cutAt(q))+0.05f*gn(float3(uv*8,3))));
  if(r.m==0){ bool low=q.y<-0.16f&&r.part==0; bool band=abs(q.y+0.11f)<0.050f&&r.part==0; plates(f,uv,p,n,edge,band?red:low?teal:cream,float2(0.52f,0.27f)); if(r.part==0&&abs(abs(q.y+0.11f)-0.050f)<0.006f) f.ink=0.9f;
    // portholes, all dark but one
    if(r.part==0&&q.y>-0.02f&&q.y<0.36f){ float px=q.x/0.27f; float id=floor(px); float2 o=float2((fract(px)-0.5f)*0.27f,(an-1.27f)*0.64f); float rr=length(o); if(rr<0.074f&&q.x<1.0f){ f.ink=0; if(rr>0.056f){ f.base=hex(0xC98630); f.lit=hex(0xFFE59A); } else { bool on=int(id)==-3; f.emi=on?(o.y<0.012f?hex(0xFFE58A):hex(0xFFB53A)):float3(0); f.base=hex(0x14202E); f.lit=hex(0x3E5A70); if(o.x-o.y>0.030f&&o.x-o.y<0.048f) f.base=f.lit=hex(0x7FA6B8); } if(abs(rr-0.056f)<0.007f||rr>0.066f) f.ink=1; } } }
  else if(r.m==1) plates(f,uv,p,n,edge,red,float2(0.44f,0.30f));
  else if(r.m==2) works(f,uv);
  else if(r.m==3){ float g=fract((p.x*0.9f+p.y*1.4f)*1.6f); f.base=g>0.70f?hex(0x3F6B80):hex(0x18303F); f.lit=hex(0x8FC3D2); float2 c=float2(p.x-1.45f,p.y-0.24f); float rd=length(c),t=atan2(c.y,c.x); float ray=abs(fract(t*1.43f+0.05f*gn(float3(rd*20,1,1)))-0.5f); if(p.z>0&&rd<0.24f&&ray*rd<0.0065f+0.002f) f.ink=1; if(p.z>0&&(abs(rd-0.07f-0.012f*saw(t*1.43f))<0.0045f||abs(rd-0.145f-0.02f*saw(t*1.43f+0.3f))<0.0045f)) f.ink=1; if(p.z>0&&rd<0.030f) f.ink=1; if(abs(fract(p.x*4.4f)-0.5f)>0.462f) f.ink=1; }
  else if(r.m==5) plates(f,uv,p,n,edge,cream,float2(0.60f,0.60f));
  else if(r.m==6){ f.base=hex(0x9A6A34); f.lit=hex(0xE9BE78); f.metal=0.55f; if(n3>0.15f) f.base=hex(0x6E4426); }
  else if(r.m==9||r.m==14){ float lamp=length(p-float3(0.22f,0.13f,0.02f)); float g=lamp+0.10f*gn(p*6); bool dn=r.m==14; f.base=dn?hex(0x5B5266):hex(0x3B3950); f.lit=dn?hex(0x9A8CA0):hex(0x5E5C78); if(!tail&&p.x>-0.75f){ if(g<0.34f){ f.base=hex(0xD8563A); f.lit=hex(0xFFB07A); } else if(g<0.62f){ f.base=hex(0x8E3436); f.lit=hex(0xD8684E); } else if(g<0.92f){ f.base=hex(0x552B42); f.lit=hex(0x8A4658); } } if(!dn){ float2 w=float2(p.x/0.29f,an*0.62f/0.20f); float2 c=abs(fract(w)-0.5f); if(c.y>0.47f) f.ink=0.8f; if(h33(int3(floor(float3(w,1)))).x>0.7f&&max(c.x,c.y)<0.30f){ f.base*=0.6f; if(max(c.x,c.y)>0.25f) f.ink=0.9f; } } else if(abs(fract(p.x*9)-0.5f)>0.45f) f.ink=0.6f; }
  else if(r.m==11){ f.emi=hex(0xFFD0A0); f.base=f.lit=f.emi; }
  else if(r.m==12){ f.base=hex(0xC8642E); f.lit=hex(0xFFB888); if(fract((p.x+p.y)*14)<0.16f) f.ink=0.8f; }
  else if(r.m==13){ f.base=hex(0x4E7F9A); f.lit=hex(0xA8D4E6); if(abs(fract((p.x+p.z)*11)-0.5f)<0.10f) f.base=hex(0xD8DDD0); }
  else if(r.m==15){ f.base=hex(0xD8453A); f.lit=hex(0xFFB29A); if(abs(p.y)<9&&gn(p*20)>0.5f) f.base=hex(0xF0E8D8); }
  else { f.base=hex(0xE9E4D2); f.lit=float3(1); f.bright=0.8f; if(abs(fract((p.x*0.7f+p.y)*34)-0.5f)<0.10f) f.ink=0.45f; }
  if(burn>0.35f&&r.m<2){ f.base=mix(f.base,burn>0.80f?hex(0x1E1A26):hex(0x5A4038),0.86f); f.lit=mix(f.lit,hex(0x7A6A72),0.75f); }
  return f; }
inline void camera(float2 uv,constant Params& P,thread float3& ro,thread float3& rd){ openCamera(uv,ro,rd); }
inline float4 under(float2 uv,constant Params& P,device const float4* it){ float s=float(P.seed); float3 c=wash(uv,s,hex(0x0A101C),hex(0x18283A),hex(0x2C4860),hex(0x5F8CA2),hex(0xC4E4E8),float2(-0.9f,1.5f),0.01f); c=max(c,dots(uv,s,0.9f)*step(lum(c),0.10f)); return float4(c,1); }
// where the cables end, sparks
inline float4 front(float2 uv,float4 c,float dep,constant Params& P,device const float4* it){ float2 m=proj(float3(-1.55f,-0.72f,0.30f)); float2 d=uv-m; float r=length(d),a=atan2(d.y,d.x); float k=floor(a*2.2f); float len=0.05f+0.12f*h11(k+3.7f); float u=fract(a*2.2f)-0.5f; float w=0.16f*(1-r/len); if(r<len&&abs(u)<w+0.10f) c.rgb=hex(0x0E3A5A); if(r<len&&abs(u)<w) c.rgb=r<len*0.55f?float3(1.2f):hex(0x9FE8FF); if(r<0.024f) c.rgb=float3(1.3f); for(int i=0;i<9;i++){ float3 h=h33(int3(i,3,9)); float2 e=d-float2((h.x-0.5f)*0.36f,-0.05f-0.24f*h.y); if(length(e)<0.004f+0.005f*h.z) c.rgb=hex(0xBFF2FF); } return c; }
