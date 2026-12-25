#include <metal_stdlib>
using namespace metal;
struct Params { uint w,h,seed,count,variant,alpha,ss,pad; float line,glow,hatch,u0; };
#define PI 3.14159265f
inline uint3 pcg3(uint3 v){ v=v*1664525u+1013904223u; v.x+=v.y*v.z; v.y+=v.z*v.x; v.z+=v.x*v.y; v^=v>>16u; v.x+=v.y*v.z; v.y+=v.z*v.x; v.z+=v.x*v.y; return v; }
struct Rng { uint3 s; float next(){ s=pcg3(s+uint3(1u,7u,13u)); return float(s.x>>8)/16777216.0f; } float2 two(){ s=pcg3(s+uint3(1u,7u,13u)); return float2(s.xy>>8)/16777216.0f; } };
inline float3 h33(int3 i){ return float3(pcg3(uint3(i+int3(32768)))>>8)/16777216.0f; }
inline float h13(int3 i){ return h33(i).x; }
inline float h11(float x){ return h33(int3(int(x*131.0f),7,3)).x; }
inline float3 h31(float x){ return h33(int3(int(floor(x*17.0f+0.5f)),11,5)); }
inline float sat1(float x){ return clamp(x,0.0f,1.0f); }
inline float ss(float a,float b,float x){ return smoothstep(a,b,x); }
inline float gn(float3 p){ float3 f=floor(p); int3 i=int3(f); f=p-f; float3 u=f*f*f*(f*(f*6-15)+10);
  #define G(a,b,c) dot(h33(i+int3(a,b,c))*2-1, f-float3(a,b,c))
  return 1.15f*mix(mix(mix(G(0,0,0),G(1,0,0),u.x),mix(G(0,1,0),G(1,1,0),u.x),u.y),mix(mix(G(0,0,1),G(1,0,1),u.x),mix(G(0,1,1),G(1,1,1),u.x),u.y),u.z); }
inline float fbm(float3 p,int o){ float a=0.5f,s=0; for(int i=0;i<o;i++){ s+=a*gn(p); p=p*2.03f+float3(17.1f,3.7f,9.2f); a*=0.5f; } return s; }
inline float ridged(float3 p,int o){ float a=0.5f,s=0,w=1; for(int i=0;i<o;i++){ float n=1-abs(gn(p))*1.6f; n*=n; n*=w; w=sat1(n*1.6f); s+=a*n; p=p*2.07f+float3(5.3f,11.1f,2.9f); a*=0.5f; } return s; }
// nearest two cell centres, and who the nearest is
inline float3 cells(float3 p){ float3 fl=floor(p); int3 i=int3(fl); float3 f=p-fl; float a=9,b=9,id=0; for(int z=-1;z<=1;z++)for(int y=-1;y<=1;y++)for(int x=-1;x<=1;x++){ int3 c=int3(x,y,z); float3 h=h33(i+c); float3 r=float3(c)+h-f; float d=dot(r,r); if(d<a){b=a;a=d;id=fract(h.x*7.13f+h.y*3.7f);} else if(d<b) b=d; } return float3(sqrt(a),sqrt(b),id); }
inline float2x2 rot(float a){ float c=cos(a),s=sin(a); return float2x2(c,s,-s,c); }
inline float smin(float a,float b,float k){ float h=max(k-abs(a-b),0.0f)/k; return min(a,b)-h*h*k*0.25f; }
inline float smax(float a,float b,float k){ return -smin(-a,-b,k); }
inline float box(float3 p,float3 b,float r){ float3 q=abs(p)-b+r; return length(max(q,0.0f))+min(max(q.x,max(q.y,q.z)),0.0f)-r; }
inline float box2(float2 p,float2 b){ float2 q=abs(p)-b; return length(max(q,0.0f))+min(max(q.x,q.y),0.0f); }
inline float cylz(float3 p,float r,float h,float e){ float2 d=float2(length(p.xy)-r,abs(p.z)-h)+e; return min(max(d.x,d.y),0.0f)+length(max(d,0.0f))-e; }
inline float cylx(float3 p,float r,float h,float e){ return cylz(p.zyx,r,h,e); }
inline float cyly(float3 p,float r,float h,float e){ return cylz(p.xzy,r,h,e); }
inline float capsule(float3 p,float3 a,float3 b,float r){ float3 pa=p-a,ba=b-a; return length(pa-ba*sat1(dot(pa,ba)/dot(ba,ba)))-r; }
inline float torusy(float3 p,float R,float r){ return length(float2(length(p.xz)-R,p.y))-r; }
inline void basis(float3 n,thread float3& t,thread float3& b){ float s=n.z>=0?1.0f:-1.0f; float a=-1/(s+n.z),c=n.x*n.y*a; t=float3(1+s*n.x*n.x*a,s*c,-s*n.x); b=float3(c,s+n.y*n.y*a,-n.y); }
inline float lum(float3 c){ return dot(c,float3(0.2126f,0.7152f,0.0722f)); }
// how hot something looks: 0 dark, 1 white
inline float3 heat(float x){ x=max(x,0.0f); return float3(3.2f*pow(x,1.0f), 1.55f*pow(x,2.0f), 0.75f*pow(x,4.2f)); }
inline float3 hex(uint c){ float3 s=float3((c>>16)&255u,(c>>8)&255u,c&255u)/255.0f; return pow(s,2.2f); }
struct Mat { float3 alb; float rough; float metal; float3 emi; };
struct Vol { float3 add; float keep; float cover; };
struct Light { float3 dir; float3 col; float size; };
// stars: a few bright, many faint, none on a grid
inline float3 stars(float3 rd,float amount){ float3 c=0; for(int k=0;k<4;k++){ float s=70.0f*pow(1.75f,float(k)); float3 q=rd*s; int3 i=int3(floor(q)); float3 h=h33(i+k*57); if(h.x<0.055f*amount){ float3 ctr=(float3(i)+0.25f+0.5f*h33(i+int3(91))); float d=length(q-ctr); float b=pow(h.y,7.0f)*7+0.22f; c+=b*exp(-d*d*(k==0?34.0f:16.0f))*mix(float3(1,0.72f,0.5f),float3(0.62f,0.78f,1.25f),h.z); } } return c; }
