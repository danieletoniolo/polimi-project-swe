// The little truck each player goes round the route with, seen from above and behind like the route.
// variant: 0 red, 1 yellow, 2 green, 3 blue. item: which way it goes on the page, in degrees clockwise from the right
#define STEP 0.62f
#define FAR 30.0f
#define SHADOWFAR 5.0f
#define SUN float3(-0.5080f,0.7112f,0.4861f)
#define BACK float3(0.85f,0.10f,-0.51f)
#define SHADE float3(0.44f,0.34f,0.58f)
#define RIMC float3(0.80f,0.88f,1.0f)
#define VIEW 1.30f
#if VARIANT==0
#define TONE hex(0xE2281E)
#define PALE hex(0xFF6248)
#define DEEP hex(0x8E1420)
#elif VARIANT==1
#define TONE hex(0xF8BC1E)
#define PALE hex(0xFFE66E)
#define DEEP hex(0xB06A10)
#elif VARIANT==2
#define TONE hex(0x2EAA44)
#define PALE hex(0x78E066)
#define DEEP hex(0x14592E)
#else
#define TONE hex(0x2680EA)
#define PALE hex(0x66BCFF)
#define DEEP hex(0x163A8A)
#endif
#include_truck
inline float map(float3 p,constant Params& P,device const float4* it){ return scene(truck(p,it[0].x)).d; }
inline Flat surface(float3 p,float3 n,constant Params& P,device const float4* it){ return paint(p,n,it[0].x,TONE,PALE,DEEP); }
inline void camera(float2 uv,constant Params& P,thread float3& ro,thread float3& rd){ ro=float3(uv*VIEW,12); rd=float3(0,0,-1); }
inline float4 under(float2 uv,constant Params& P,device const float4* it){ return 0; }
inline float4 front(float2 uv,float4 c,float dep,constant Params& P,device const float4* it){ return c; }
