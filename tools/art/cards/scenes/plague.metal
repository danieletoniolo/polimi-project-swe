// The epidemic, drawn: two cabins joined by a glass tube, and what is walking through it.
#define STEP 0.60f
#define AT float2(0.0f,0.16f)
#define TILT -0.52f
#define SIZE 1.10f
#define FAR 40.0f
#define SHADOWFAR 7.0f
#define SUN float3(-0.3420f,0.7100f,0.6156f)
#define BACK float3(0.8000f,0.1000f,-0.5916f)
#define SHADE float3(0.44f,0.40f,0.60f)
#define RIMC float3(0.80f,1.0f,0.30f)
#define YAW 0.24f
#define PITCH 0.14f
#include_hull
// 0 steel, 1 orange, 2 dark works, 5 cream, 6 brass, 10 cabin glass, 11 lamp, 12 tube glass, 13 germ
constant int G=9;
constant float4 GERM[9]={float4(0.10f,1.18f,0.45f,0.34f),float4(-0.55f,-1.22f,0.55f,0.30f),float4(1.95f,-0.95f,0.40f,0.19f),float4(-1.85f,1.12f,0.30f,0.21f),float4(0.92f,-1.02f,0.70f,0.15f),float4(-0.62f,1.45f,0.10f,0.14f),float4(1.02f,1.40f,0.20f,0.12f),float4(-2.25f,-0.92f,0.30f,0.13f),float4(0.35f,-1.62f,0.30f,0.12f)};
inline float germ(float3 q){ float l=length(q); if(l>1.7f) return l-1.45f; float b=l-0.80f+0.045f*gn(q*3); float3 a=abs(q); const float g=1.618f,m=1/1.902f; float3 v[3]={float3(0,1,g)*m,float3(1,g,0)*m,float3(g,0,1)*m}; for(int i=0;i<3;i++){ float3 d=q-(v[i]*sign(q))*0.0f; float t=dot(a,v[i]); float3 e=a-v[i]*t; float st=max(length(e)-0.075f,max(t-1.10f,-t)); float kn=length(a-v[i]*1.12f)-0.165f; b=min(b,min(st,kn)); (void)d; } return b*0.9f; }
inline float3 toGerm(float3 p,int i){ float3 q=(p-GERM[i].xyz)/GERM[i].w; float t=float(i)*1.7f; q.xy=rot(t)*q.xy; q.yz=rot(t*0.6f)*q.yz; return q; }
inline D ship(float3 p){ D r{1e9,0,0};
  for(int s=-1;s<=1;s+=2){ float3 c=p-float3(1.36f*s,0,0); float l=length(c); float R=0.86f; if(l>1.7f){ r.d=min(r.d,l-1.5f); continue; }
    float b=l-R; float3 w=c; float win=length(c.xy)-0.60f; add(r,max(b,-max(win,-c.z)),5,0); add(r,max(b+0.035f,win-0.02f),10,3); float fr=length(float2(length(c.xy)-0.625f,c.z-0.585f)); add(r,fr-0.068f,1,2); { float an=atan2(c.y,c.x); float k=(floor(an/(2*PI)*10)+0.5f)/10*2*PI; add(r,length(c-float3(0.625f*cos(k),0.625f*sin(k),0.650f))-0.034f,6,2); }
    add(r,max(abs(length(c.yz)-0.0f),0.0f)+9.0f,0,0); add(r,shell(b,0.045f,abs(c.z+0.02f)-0.070f),2,0); add(r,shell(b,0.075f,max(max(abs(c.y)-0.16f,abs(c.x+0.0f*s)-0.24f),0.30f-abs(c.y)-9.0f)-0.0f+(c.z>0?9.0f:0.0f)),0,0);
    // a ring where the tube goes in, a lamp, a vent, an aerial
    add(r,max(abs(length(c.yz)-0.36f)-0.075f,abs(c.x+0.80f*s)-0.085f),1,2); add(r,max(abs(length(c.yz)-0.36f)-0.095f,abs(c.x+0.70f*s)-0.030f),2,2); add(r,cyly(c-float3(0.18f*s,0.84f,0),0.17f,0.10f,0.03f),0,2); add(r,egg(c-float3(0.18f*s,0.98f,0),float3(0.12f,0.11f,0.12f)),11,2); add(r,capsule(c,float3(-0.20f*s,0.78f,-0.1f),float3(-0.30f*s,1.36f,-0.1f),0.018f),2,2); add(r,length(c-float3(-0.30f*s,1.38f,-0.1f))-0.045f,6,2);
    add(r,cylx(c-float3(0.90f*s,0,0),0.26f,0.10f,0.03f),2,2); add(r,cylx(c-float3(1.03f*s,0,0),0.34f,0.045f,0.02f),6,2); for(int k=0;k<3;k++){ float t=float(k)*2.094f+0.5f; float3 o=float3(0.62f*s+0.0f,-0.62f,0); (void)t; add(r,capsule(c,o+float3(-0.16f*s*k,-0.06f*k,0.10f),o+float3(-0.16f*s*k,-0.32f-0.04f*k,0.10f),0.040f),k==1?6:2,2); } }
  // the tube between them
  { float rr=length(p.yz); add(r,max(rr-0.285f,abs(p.x)-0.60f),12,3); for(int i=0;i<3;i++) add(r,max(abs(rr-0.295f)-0.032f,abs(p.x-0.30f+0.30f*i)-0.030f),6,2); }
  for(int i=0;i<G;i++){ float s=GERM[i].w; float b=length(p-GERM[i].xyz)-1.45f*s; if(b>0.15f){ r.d=min(r.d,b); continue; } add(r,germ(toGerm(p,i))*s,13,4+i); }
  return r; }
inline float map(float3 p,constant Params& P,device const float4* it){ float3 q=toShip(p); float b=length(q)-2.95f; if(b>0.5f) return b*SIZE; return ship(q).d*SIZE; }
// a face, of sorts: 1 white of the eye, 2 line, 3 mouth
inline int face(float2 q,int mood){ for(int s=-1;s<=1;s+=2){ float2 e=q-float2(0.27f*s,0.14f); float R=s<0?0.23f:0.19f; float l=length(e); float lid=e.y-(0.10f-0.55f*e.x*s*(mood%2==0?-1.0f:0.6f)); if(l<R+0.045f&&lid<0.045f){ if(l>R||lid>0) return 2; if(length(e-float2(0.03f,-0.05f))<R*0.42f) return length(e-float2(0.0f,-0.01f))<R*0.13f?1:2; return 1; } } float2 m=q-float2(0.02f,-0.34f); float y=m.y-0.35f*m.x*m.x*2.0f+0.06f; if(abs(m.x)<0.30f){ float op=0.13f*(1-pow(m.x/0.30f,2.0f)); if(y>-op&&y<op*0.35f){ if(y>-op*0.05f-0.02f&&fract(m.x*7.5f)<0.5f&&y>-0.045f) return 1; return 3; } if(y>-op-0.040f&&y<op*0.35f+0.040f) return 2; } return 0; }
// somebody who should be in bed: 1 white, 2 skin, 3 line, 4 white of the glass, 5 suit, 6 rim, 7 red, 8 flush
inline int sick(float2 q,int who){ float2 th=q-float2(0.12f,-0.24f); th=rot(who?-0.5f:0.45f)*th; if(who) th.x=-th.x; float bar=max(abs(th.y)-0.036f,abs(th.x-0.22f)-0.22f),bulb=length(th-float2(0.47f,0))-0.065f; if(bulb<0) return bulb>-0.022f?3:7; if(bar<0) return bar>-0.014f?3:(abs(th.y)<0.013f?7:4); int m=crew(q); if(m!=2&&m!=4) return m; float2 v=q-float2(-0.06f,-0.03f); for(int s=-1;s<=1;s+=2){ float2 e=v-float2(0.115f*s,0.03f); float l=length(e),a=atan2(e.y,e.x); if(who==0){ if(l<0.092f&&fract(a/(2*PI)+l*17)<0.42f) return 3; } else { if(l<0.080f&&(abs(e.x-e.y)<0.026f||abs(e.x+e.y)<0.026f)) return 3; } if(length(v-float2(0.20f*s,-0.09f))<0.045f) return 8; } float2 mo=v-float2(0,-0.115f); if(abs(mo.x)<0.10f&&abs(mo.y-0.018f*sin(mo.x*60))<0.013f) return 3; return 2; }
inline Flat surface(float3 wp,float3 wn,constant Params& P,device const float4* it){ float3 p=toShip(wp); D r=ship(p); Flat f; f.bright=0; f.emi=0; f.metal=0; f.ink=0; f.id=r.m; float2 k=float2(1,-1)*0.006f; float3 n=normalize(k.xyy*ship(p+k.xyy).d+k.yyx*ship(p+k.yyx).d+k.yxy*ship(p+k.yxy).d+k.xxx*ship(p+k.xxx).d); float3 a=abs(n); float edge=sat1((ship(p-n*0.045f).d+0.045f)/0.045f*1.1f-0.25f); float2 uv=a.y>max(a.x,a.z)*1.05f?p.xz+float2(0,3):a.z>a.x?p.xy:p.zy+float2(5,0); float3 X=onShip(float3(1,0,0)),Y=onShip(float3(0,1,0)),Z=onShip(float3(0,0,1)); int s=p.x>0?1:-1;
  if(r.part==0){ float3 c=p-float3(1.36f*s,0,0); uv=float2(atan2(c.x,c.z)*0.80f+3*s,asin(clamp(c.y/length(c),-1.0f,1.0f))*0.86f); }
  if(r.m==0) plates(f,uv,p,n,edge,Paint{hex(0x97A5BE),hex(0x8492AD),hex(0x74819D),hex(0xE4ECF8),hex(0x76839E),hex(0xFFFFFF),0.6f,0.4f},float2(0.40f,0.24f));
  else if(r.m==1) plates(f,uv,p,n,edge,Paint{hex(0xE8842A),hex(0xDC7420),hex(0xCC6618),hex(0xFFC884),hex(0x76839E),hex(0xE4ECF8),0.4f,0.7f},float2(0.30f,0.40f));
  else if(r.m==5) plates(f,uv,p,n,edge,Paint{hex(0xE4DCC4),hex(0xD8CFB6),hex(0xC8BFA6),hex(0xFFFDF0),hex(0x76839E),hex(0xE4ECF8),0.55f,0.6f},float2(0.46f,0.30f));
  else if(r.m==2) works(f,uv);
  else if(r.m==6){ f.base=hex(0xC98630); f.lit=hex(0xFFE59A); f.metal=0.65f; }
  else if(r.m==11){ f.emi=dot(n,onShip(float3(-0.4f,0.6f,0.7f)))>0.6f?hex(0xFFD0B8):hex(0xFF4A26); f.base=f.lit=f.emi; }
  else if(r.m==10){ float3 c=p-float3(1.36f*s,0,0); float2 q=float2(dot(c,X),dot(c,Y))-float2(dot(float3(0,0,0.70f),X),dot(float3(0,0,0.70f),Y)); q/=0.56f; int who=s>0?0:1; float g=q.y-0.25f*q.x; f.emi=g>0.55f?hex(0xD8E27A):g>0.10f?hex(0xA8BE4A):hex(0x6E8A34); float2 w=q-float2(0,0.14f); w=rot(who?0.12f:-0.10f)*w; int m=sick(w/0.98f,who); if(m==1||m==4) f.emi=q.x<0.25f?float3(1):hex(0xC4D6DC); if(m==2) f.emi=w.y>0.02f?hex(0xC4E07A):hex(0x9CC454); if(m==5) f.emi=hex(0xF08A2E); if(m==6) f.emi=hex(0xF28A24); if(m==7) f.emi=hex(0xE8301E); if(m==8) f.emi=hex(0xE88A5A); if(m==3) f.ink=1; float gl=abs(length(q-float2(0.06f,-0.02f))-0.86f); if(gl<0.040f&&q.x<-0.30f&&q.y>0.24f){ f.emi=float3(1.05f); f.ink=0; } f.base=f.lit=f.emi; }
  else if(r.m==12){ float y=dot(p,Y); f.emi=y>0.13f?hex(0xE6F2A0):y>-0.06f?hex(0xB4CC58):hex(0x7E9A3A); for(int i=0;i<4;i++){ float2 c=float2(p.x-0.46f+0.31f*i,p.y-0.05f*sin(i*2.4f)-0.02f); c.x=-c.x; float R=0.125f+0.02f*(i%2); float2 e=c/R; float l=length(e),an=atan2(e.y,e.x); float kn=length(float2(l-1.18f,(fract(an/(2*PI)*7+0.3f*i)-0.5f)*0.90f)); float b=min(l-0.86f,min(kn-0.17f,max(abs((fract(an/(2*PI)*7+0.3f*i)-0.5f)*0.90f*l)-0.07f,l-1.15f))); if(b<0.11f){ f.ink=0; if(b>0){ f.emi=INK; f.ink=1; } else { f.emi=e.y>0.25f?hex(0xB8F04A):hex(0x5CB82A); int m=face(e/0.95f,i); if(m==1) f.emi=float3(1); if(m==2) f.ink=1; if(m==3) f.emi=hex(0x5A1430); } } } if(y>0.20f&&y<0.235f) f.emi=float3(1.05f); f.base=f.lit=f.emi; }
  else { int i=r.part-4; float3 c=(p-GERM[i].xyz)/GERM[i].w; float2 q=float2(dot(c,X),dot(c,Y)); q=rot(0.25f*sin(float(i)*2.1f))*q; bool body=length(c)<0.93f; int hue=i%3; f.base=hue==0?hex(0x5FB82C):hue==1?hex(0xA6C22A):hex(0x3FA85A); f.lit=hue==0?hex(0xD2FF7A):hue==1?hex(0xF4FF9A):hex(0xAEF6B0); if(!body){ f.base*=float3(0.80f,0.78f,0.7f); } if(gn(c*4+float(i))>0.40f) f.base*=0.72f; if(body&&dot(c,Z)>0){ int m=face(q/0.86f,i); if(m==1){ f.emi=float3(1); f.base=f.lit=f.emi; } if(m==2) f.ink=1; if(m==3){ f.base=hex(0x5A1430); f.lit=hex(0x8A2A4A); } } }
  return f; }
inline void camera(float2 uv,constant Params& P,thread float3& ro,thread float3& rd){ openCamera(uv,ro,rd); }
inline float4 under(float2 uv,constant Params& P,device const float4* it){ float s=float(P.seed); float3 c=wash(uv,s,hex(0x12140C),hex(0x2A3012),hex(0x4C5A18),hex(0x8A9C2A),hex(0xE2EA78),float2(-0.9f,1.5f),0.0f); c=max(c,dots(uv,s,0.9f)*step(lum(c),0.10f)); return float4(c,1); }
inline float4 front(float2 uv,float4 c,float dep,constant Params& P,device const float4* it){ return c; }
