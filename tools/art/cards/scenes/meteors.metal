// Rocks coming in, each from the side the card says. item: x, y, size, side (0 N, 1 E, 2 S, 3 W; from 4 on the same, but straight)
// u0: 1 and a bit, for one picture of a film: the bit is how far round it is
#define STEP 0.70f
#define FAR 40.0f
#define SHADOWFAR 6.0f
#define SUN float3(-0.5570f,0.6034f,0.5706f)
#define BACK float3(0.7200f,-0.4200f,-0.5520f)
#define SHADE float3(0.30f,0.21f,0.42f)
#define RIMC float3(1.0f,0.50f,0.14f)
inline float2 way(float s){ int k=int(s+0.5f); if(k>3) return k==4?float2(0,-1):k==5?float2(-1,0):k==6?float2(0,1):float2(1,0); return normalize(k==0?float2(0.16f,-1):k==1?float2(-1,-0.20f):k==2?float2(-0.16f,1):float2(1,-0.20f)); }
inline float3 turn(float3 q,float s){ q.xy=rot(s*2.1f)*q.xy; q.yz=rot(s*1.3f)*q.yz; return q; }
// a rock is a ball somebody has knocked flat pieces off, then dropped things on
inline float rock(float3 p,float R,float s,thread float& pit){ pit=9; p/=R; float d=length(p)-1; if(d>0.6f) return (d-0.34f)*R; float3 q=turn(p,s); q.y*=1.0f+0.16f*sin(s*5); float3 o=float3(s*7.3f,s*2.9f,s*4.7f); d=length(q)-1.02f+0.16f*gn(q*1.15f+o); for(int i=0;i<15;i++){ float3 h=h33(int3(i,int(s*10),5))*2-1; d=smax(d,dot(q,normalize(h))-0.80f-0.13f*h33(int3(i,int(s*10),6)).x,0.05f); } float3 n=normalize(q);
  for(int i=0;i<9;i++){ float3 h=normalize(h33(int3(i,int(s*10),15))*2-1); float r=0.13f+0.26f*pow(h33(int3(i,int(s*10),16)).x,1.6f); float a=length(n-h)/r; if(a<1.5f){ d+=r*0.42f*(a<1?(1-a*a):0.0f)-r*0.11f*exp(-pow((a-1.08f)*5.5f,2.0f)); pit=min(pit,abs(a-1)*r); } } d+=0.016f*gn(q*7+o); return d*R*0.80f; }
inline float all(float3 p,constant Params& P,device const float4* it,thread int& who,thread float& pit){ float d=1e9; who=-1; for(uint i=0;i<P.count;i++){ float4 q=it[i]; float3 c=float3(q.xy,0); float b=length(p-c)-q.z*1.35f; if(b<d){ float k=9,e=b>q.z*0.5f?b:rock(p-c,q.z,float(i)*1.7f+float(P.seed),k); if(e<d){d=e;who=int(i);pit=k;} } }
  if(P.alpha==0) for(int i=0;i<18;i++){ float3 h=h33(int3(i,int(P.seed),77)),g=h33(int3(i,int(P.seed),78)); float3 c=float3((h.x-0.5f)*7.6f,(h.y-0.5f)*11,-3-4*h.z); float R=0.07f+0.30f*g.x*g.x*g.x; bool off=false; for(uint j=0;j<P.count;j++){ float2 h2=it[j].xy,t=-way(it[j].w)*it[j].z*4.3f; float u=sat1(dot(c.xy-h2,t)/dot(t,t)); off=off||length(c.xy-h2-t*u)<R*1.3f+it[j].z*1.35f; } if(off) continue; // clear of the ones that count, and of their tails
    float b=length(p-c)-R*1.35f; if(b<d){ float k=9,e=b>R*0.5f?b:rock(p-c,R,g.y*30,k); if(e<d){d=e;who=100+i;pit=k;} } } return d; }
inline float map(float3 p,constant Params& P,device const float4* it){ int w; float k; return all(p,P,it,w,k); }
inline Flat surface(float3 p,float3 n,constant Params& P,device const float4* it){ int w; float pit; all(p,P,it,w,pit); Flat f; f.bright=0; f.emi=0; f.metal=0; f.ink=0; f.id=w; bool hero=w<100; float s=hero?float(w)*1.7f+float(P.seed):float(w); float3 c=hero?float3(it[w].xy,0):p; float R=hero?it[w].z:0.4f; float3 q=hero?turn((p-c)/R,s):p*3;
  float tone=gn(q*1.7f+s); f.base=tone>0.12f?hex(0xA9714E):tone>-0.2f?hex(0x8F5A3F):hex(0x7A4A38); f.lit=hex(0xF0BE8C); float sp=gn(q*9+s); if(sp>0.42f) f.base=hex(0x5E382E); if(sp<-0.45f) f.base=hex(0xC08A62);
  if(!hero){ f.base*=float3(0.50f,0.42f,0.62f); f.lit*=float3(0.52f,0.42f,0.52f); return f; }
  // cracks: drawn as a pen would, thick to thin, glowing on the side that burns
  float3 k=q*1.75f+0.22f*float3(gn(q*4+s),gn(q*4+3+s),gn(q*4+7+s)); float3 cc=cells(k+s*3); float cr=cc.y-cc.x; float2 dir=way(it[w].w); float front=dot((p-c).xy/R,dir)*0.80f+(p-c).z/R*0.28f; float hot=ss(0.02f,0.62f,front+0.20f*gn(q*2.3f)); float wid=(0.020f+0.115f*hot)*(0.45f+0.75f*sat1(gn(q*2.6f+9)+0.62f));
  if(cr<wid){ if(hot>0.10f){ float z=cr/wid; f.emi=z<0.32f&&hot>0.45f?hex(0xFFF3B0):z<0.62f?hex(0xFFB52A):hex(0xF0480E); f.base=f.emi; f.lit=f.emi; } else f.ink=0.92f; } else if(cr<wid+0.022f*(0.5f+hot)) f.ink=0.9f; else if(hot>0.35f&&cr<wid+0.10f*hot){ f.base=mix(f.base,hex(0xC23A10),0.62f); }
  if(pit<0.012f) f.ink=max(f.ink,0.8f*step(-0.3f,gn(q*5)));
  // short strokes that follow the form
  float3 hq=q*float3(5,5,5)+s; float st=gn(float3(hq.x*0.7f+hq.y*0.4f,hq.y*3.4f,hq.z*1.2f)); if(st>0.50f&&st<0.565f&&f.ink<0.1f&&lum(f.emi)<0.01f) f.ink=0.75f; return f; }
#define VIEW 3.0f
inline void camera(float2 uv,constant Params& P,thread float3& ro,thread float3& rd){ ro=float3(uv*VIEW,12); rd=float3(0,0,-1); }
#include_worlds
inline float4 sky(float2 uv,constant Params& P){ if(P.alpha>0) return 0; float2 sun=float2(-1.0f,1.6f); float3 c=wash(uv,float(P.seed)+2,hex(0x1A0B24),hex(0x47192E),hex(0x8A3424),hex(0xD96A22),hex(0xFFC45A),sun,0.00f); c=max(c,dots(uv,float(P.seed),0.7f)*step(lum(c),0.035f));
  float4 w=world(uv,float2(0.95f,-2.75f),1.85f,1,float(P.seed),normalize(float3(-0.55f,0.66f,0.10f)),P); c=mix(c,w.rgb*float3(0.86f,0.66f,0.60f),w.a);
  return float4(c,1); }
// on its own, with no sky behind, a rock has a shorter tail: it is the rock that has to be seen
inline float4 under(float2 uv,constant Params& P,device const float4* it){ float4 o=sky(uv,P); float3 c=o.rgb; float solid=o.a,tail=P.alpha>0?1.9f:4.3f,t=max(P.u0-1,0.0f); if(P.u0>0) tail=2.7f;
  for(uint i=0;i<P.count;i++){ float2 h=it[i].xy/VIEW,d=way(it[i].w); float R=it[i].z/VIEW; float4 f=flame(uv,h+d*R*0.12f,h-d*R*tail,R*1.20f,float(i)*2.3f+float(P.seed),0,t); c=mix(c,f.rgb,f.a); solid=max(solid,f.a);
    for(int k=0;k<14;k++){ float3 g=h33(int3(k,int(i),int(P.seed)+3)); float far=P.alpha>0?0.9f:4.2f,small=1; if(P.u0>0){ g.x=fract(g.x+t); far=1.9f; small=sin(PI*g.x); } float2 e=h-d*R*(1.4f+far*g.x)+float2(-d.y,d.x)*R*(g.y-0.5f)*(1.0f+2.4f*g.x); float r=R*(0.03f+0.07f*g.z*g.z)*small; float2 z=uv-e; float al=dot(z,d),ac=dot(z,float2(-d.y,d.x)); float m=length(float2(al*0.45f,ac)); if(m<r+0.0035f*small){ c=INK; solid=1; } if(m<r) c=hex(0xFF7A14); if(m<r*0.55f) c=hex(0xFFE27A); } } return float4(c,solid); }
// the air burning in front of the rock wraps round its edge
inline float4 front(float2 uv,float4 c,float dep,constant Params& P,device const float4* it){ for(uint i=0;i<P.count;i++){ float2 d=way(it[i].w),q=uv-it[i].xy/VIEW; float R=it[i].z/VIEW; float a=dot(q,d)/R,b=dot(q,float2(-d.y,d.x))/R; float r=length(float2(a,b)); float ang=atan2(b,a); float t=max(P.u0-1,0.0f); float n=0.10f*lap(float3(ang*3.2f,float(i),1),float3(0,0,1),t)+0.07f*lap(float3(ang*8.0f,float(i),4),float3(0,0,2),t); float in=1.12f+n*0.5f,wd=(0.24f+n)*pow(max(cos(ang*0.62f),0.0f),1.5f); if(abs(ang)<2.3f&&r>in&&r<in+wd){ float h=(r-in)/wd; c.rgb=h<0.30f?hex(0xFFF0A0):h<0.60f?hex(0xFFB020):h<0.88f?hex(0xF0500E):hex(0x6A1408); c.a=1; } } return c; }
