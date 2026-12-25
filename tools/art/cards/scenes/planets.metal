// item: x, y, radius, kind
#define STEP 1.0f
#define FAR 1.0f
#define SHADOWFAR 1.0f
#define SUN float3(-0.5970f,0.6250f,0.5030f)
#define BACK float3(0.7f,0.1f,-0.7f)
#define SHADE float3(0.3f)
#define RIMC float3(1)
inline float map(float3 p,constant Params& P,device const float4* it){ return 9; }
inline Flat surface(float3 p,float3 n,constant Params& P,device const float4* it){ Flat f; f.id=0; return f; }
inline void camera(float2 uv,constant Params& P,thread float3& ro,thread float3& rd){ ro=0; rd=float3(0,0,-1); }
#include_worlds
inline float4 under(float2 uv,constant Params& P,device const float4* it){ float3 c=wash(uv,float(P.seed),hex(0x071A20),hex(0x0D3338),hex(0x14594F),hex(0x2C9470),hex(0xB6F09A),float2(-1.0f,1.6f),0.0f); c=max(c,dots(uv,float(P.seed),0.9f)*step(lum(c),0.03f)); for(uint i=0;i<P.count;i++){ float4 q=it[i]; float4 w=world(uv,q.xy,q.z,int(q.w),float(P.seed)+float(i)*1.31f,SUN,P); c=mix(c,w.rgb,w.a); } return float4(c,1); }
inline float4 front(float2 uv,float4 c,float dep,constant Params& P,device const float4* it){ return c; }
