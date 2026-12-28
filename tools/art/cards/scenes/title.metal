// The name of the game, built like one of its ships: letters cut from sheet metal and bolted to pipes, an engine behind and a cannon ahead.
// variant: 0 with the plate that hangs under it, 1 without.
#define STEP 0.80f
#define FAR 30.0f
#define SHADOWFAR 1.6f
#define SUN float3(-0.6210f,0.7011f,0.3505f)
#define BACK float3(0.80f,0.30f,-0.52f)
#define SHADE float3(0.46f,0.32f,0.52f)
#define RIMC float3(0.80f,0.88f,1.0f)
#define VIEW 5.12f
#define ROLL -0.060f
#define PITCH 0.27f
#define YAW -0.12f
#define LETTERS 13
#define PLATE float3(0.05f,-2.06f,0.30f)
enum { RIM, FACE, SIDE, BACKING, STEEL, BRASS, COIL, GREEN, CREAM, CHAIN, BOLT, PURPLE, DARK };
struct D { float d; int m; };
inline void add(thread D& a,float d,int m){ if(d<a.d) a=D{d,m}; }
inline float3 held(float3 p){ p.xy=rot(ROLL)*p.xy; p.yz=rot(PITCH)*p.yz; p.xz=rot(YAW)*p.xz; return p; }
inline float2 seen(float3 q){ q.xz=q.xz*rot(YAW); q.yz=q.yz*rot(PITCH); q.xy=q.xy*rot(ROLL); return (q.xy-float2(0,0.06f))/VIEW; }
inline float slab(float d2,float z,float h,float e){ float2 d=float2(d2,abs(z)-h)+e; return min(max(d.x,d.y),0.0f)+length(max(d,0.0f))-e; }

// The letters, two high and cut with straight edges. None of them comes from a font.
inline float eight(float2 p,float2 h,float cut){ float2 a=abs(p); return max(box2(p,h),(a.x+a.y-h.x-h.y+cut)*0.7071f); }
inline float from(float2 p,float x0,float y0,float x1,float y1){ return box2(p-0.5f*float2(x0+x1,y0+y1),0.5f*float2(x1-x0,y1-y0)); }
inline float bar(float2 p,float2 a,float2 b,float w){ float2 d=normalize(b-a),q=p-a; return abs(q.x*d.y-q.y*d.x)-w; }
inline float wide(int c){ return c=='G'||c=='O'||c=='U'||c=='D'||c=='T'?0.68f:c=='A'?0.80f:c=='L'||c=='E'?0.58f:c=='X'||c=='Y'||c=='V'?0.74f:c=='R'?0.70f:c=='C'?0.66f:c=='K'?0.74f:c=='W'?1.02f:c=='N'?0.72f:c=='I'?0.25f:0.30f; }
inline float glyph(float2 p,int c){ float w=wide(c),x=abs(p.x),tall=abs(p.y)-1;
  switch(c){
  case 'G': return min(max(max(eight(p,float2(w,1),0.32f),-eight(p,float2(0.19f,0.52f),0.12f)),-from(p,0,0.06f,1,0.46f)),from(p,0.06f,-0.36f,w,0.06f));
  case 'C': return max(max(eight(p,float2(w,1),0.32f),-eight(p,float2(0.18f,0.52f),0.12f)),-from(p,0,-0.26f,1,0.26f));
  case 'O': return max(eight(p,float2(w,1),0.32f),-eight(p,float2(0.19f,0.52f),0.12f));
  case 'D': return max(max(box2(p,float2(w,1)),(p.x+abs(p.y)-w-1+0.42f)*0.7071f),-max(from(p,-0.20f,-0.54f,0.19f,0.54f),(p.x+abs(p.y)-0.60f)*0.7071f));
  case 'U': return max(max(box2(p,float2(w,1)),(x-p.y-w-1+0.32f)*0.7071f),-from(p,-0.19f,-0.50f,0.19f,2));
  case 'A': { float in=(x-(0.12f-0.22f*p.y))*0.976f; return max(max(max((x-(0.58f-0.22f*p.y))*0.976f,tall),(x+p.y-1.22f)*0.7071f),-max(in,min(p.y+0.64f,-0.22f-p.y))); }
  case 'L': return max(min(from(p,-w,-1,-0.08f,1),from(p,-w,-1,w,-0.50f)),eight(p,float2(w,1),0.14f));
  case 'E': return max(min(min(from(p,-w,-1,-0.08f,1),from(p,-w,-0.21f,0.46f,0.21f)),min(from(p,-w,-1,w,-0.55f),from(p,-w,0.55f,w,1))),eight(p,float2(w,1),0.14f));
  case 'T': return max(min(from(p,-0.26f,-1,0.26f,1),from(p,-w,0.50f,w,1)),eight(p,float2(w,1),0.14f));
  case 'I': return box2(p,float2(w,1));
  case 'R': { float loop=max(max(from(p,-w,-0.22f,0.66f,1),(p.x+abs(p.y-0.39f)-1.03f)*0.7071f),-from(p,-0.20f,0.20f,0.18f,0.58f)); float leg=max(bar(p,float2(0.06f,-0.10f),float2(0.46f,-1.10f),0.25f),max(p.y,-1-p.y)); return min(min(from(p,-w,-1,-0.20f,1),loop),leg); }
  case 'K': { float up=max(bar(p,float2(-0.24f,-0.16f),float2(0.52f,1.10f),0.25f),-0.30f-p.y),low=max(bar(p,float2(-0.10f,0.16f),float2(0.52f,-1.10f),0.25f),p.y-0.30f); return max(min(from(p,-w,-1,-0.24f,1),max(min(up,low),-w-p.x)),tall); }
  case 'X': return max(bar(float2(x,abs(p.y)),float2(0),float2(0.50f,1.10f),0.27f),tall);
  case 'Y': return max(min(max(bar(float2(x,p.y),float2(0,-0.10f),float2(0.50f,1.10f),0.25f),-0.30f-p.y),max(x-0.26f,p.y-0.10f)),tall);
  case 'V': return max(max(bar(float2(x,p.y),float2(0.04f,-1),float2(0.50f,1.10f),0.24f),tall),-1-p.y);
  case 'W': { float2 q=float2(x,p.y); return max(min(bar(q,float2(0.46f,-1),float2(0.82f,1.10f),0.20f),max(bar(q,float2(0.46f,-1),float2(0.04f,0.70f),0.19f),p.y-0.62f)),tall); }
  case 'N': return max(min(x>0.48f-1?abs(x-0.48f)-0.24f:1e3f,bar(p,float2(-0.48f,0.90f),float2(0.48f,-0.90f),0.25f)),max(tall,x-w)); }
  return 1e3f; }

// where each stands: the letter, its middle, how large, and how it is turned. The last one is coming off
struct Letter { int c; float2 at; float size; float turn; };
constant Letter NAME[LETTERS]={ {'G',float2(-2.97f,1.40f),0.78f,0.030f},{'A',float2(-1.735f,1.45f),0.78f,-0.015f},{'L',float2(-0.555f,1.41f),0.78f,0.018f},{'A',float2(0.53f,1.46f),0.78f,0.010f},{'X',float2(1.76f,1.41f),0.78f,-0.030f},{'Y',float2(2.93f,1.46f),0.78f,0.022f},
  {'T',float2(-3.74f,-0.36f),0.84f,0.022f},{'R',float2(-2.475f,-0.40f),0.84f,-0.014f},{'U',float2(-1.19f,-0.36f),0.84f,0.012f},{'C',float2(0.05f,-0.41f),0.84f,-0.018f},{'K',float2(1.345f,-0.36f),0.84f,0.014f},{'E',float2(2.52f,-0.40f),0.84f,-0.010f},{'R',float2(3.86f,-0.60f),0.84f,-0.215f} };
inline float2 local(float2 q,int i){ return rot(-NAME[i].turn)*(q-NAME[i].at)/NAME[i].size; }
inline float link(float3 p,float L,float R,float r){ p.y-=clamp(p.y,-L,L); return length(float2(length(p.xy)-R,p.z))-r; }
inline D scene(float3 q){ D r{1e9,0};
  for(int i=0;i<LETTERS;i++){ float s=NAME[i].size; float2 l=local(q.xy,i); float z=q.z-(i==LETTERS-1?0.10f+0.10f*l.x:0); float reach=max(box2(l,float2(wide(NAME[i].c),1))*s-0.12f,abs(z)-0.50f); if(reach>0.35f){ if(reach<r.d) r.d=min(r.d,reach); continue; }
    float g=glyph(l,NAME[i].c)*s; int id=20*(i+1);
    add(r,slab(g,z-0.02f,0.30f,0.02f),SIDE+id); add(r,max(slab(abs(g+0.040f)-0.040f,z-0.36f,0.060f,0.016f),g),RIM+id); add(r,slab(g+0.06f,z-0.32f,0.030f,0.004f),FACE+id); add(r,slab(g-0.075f,z+0.30f,0.075f,0.022f),BACKING+id); }
  // what they are bolted to
  float3 a=q-float3(0,1.52f,-0.50f),b=q-float3(0,-0.28f,-0.50f);
  add(r,cylx(a-float3(-0.10f,0,0),0.130f,4.02f,0.02f),STEEL); add(r,cylx(b,0.140f,4.42f,0.02f),STEEL); add(r,cylx(float3(abs(b.x)-4.34f,b.yz),0.200f,0.080f,0.03f),BRASS);
  float3 v=float3(abs(q.x+0.05f)-2.36f,q.y-0.62f,q.z+0.52f); add(r,cyly(v,0.110f,0.98f,0.02f),STEEL+20); add(r,cyly(v-float3(0,-0.02f,0),0.170f,0.070f,0.03f),BRASS);
  // the engine, blowing to the left
  float3 e=q-float3(-3.86f,1.52f,-0.30f); if(length(e)<1.6f){ float t=sat1((0.10f-e.x)/0.62f); float R=0.17f+0.15f*t-0.05f*sin(t*PI*5)*sin(t*PI*5); add(r,(max(length(e.yz)-R,abs(e.x+0.21f)-0.31f))*0.7f,BRASS+40); add(r,max(cylx(e+float3(0.52f,0,0),0.350f,0.050f,0.02f),-cylx(e+float3(0.58f,0,0),0.270f,0.07f,0.0f)),BRASS+60); add(r,cylx(e-float3(0.20f,0,0),0.255f,0.090f,0.03f),STEEL+40); add(r,cylx(e-float3(0.32f,0,0),0.200f,0.060f,0.02f),GREEN); }
  else add(r,length(e)-1.2f,BRASS+40);
  // the cannon, aimed to the right
  float3 c=q-float3(3.86f,1.56f,-0.30f); if(length(c-float3(0.4f,0,0))<1.6f){ add(r,cylx(c,0.260f,0.110f,0.04f),STEEL+60); add(r,cylx(c-float3(0.15f,0,0),0.210f,0.060f,0.02f),GREEN+20); float t=sat1((c.x-0.20f)/0.66f); float saw1=abs(fract(t*5)-0.5f)*2; add(r,max(length(c.yz)-(0.185f-0.095f*t+0.050f*saw1),abs(c.x-0.53f)-0.33f)*0.62f,PURPLE); add(r,length(c-float3(0.93f,0,0))-0.085f,BRASS+80); }
  else add(r,length(c-float3(0.4f,0,0))-1.2f,PURPLE);
  // the bolt the last letter has lost
  float3 o=(q-float3(4.52f,0.66f,0.40f))/1.25f; if(length(o)<0.5f){ o.xy=rot(0.6f)*o.xy; o.yz=rot(0.7f)*o.yz; float2 h=abs(o.xz); add(r,max(max(h.x*0.866f+h.y*0.5f,h.y)-0.105f,abs(o.y-0.09f)-0.045f)*1.25f,BOLT); add(r,cyly(o+float3(0,0.06f,0),0.048f,0.130f,0.01f)*1.25f,BOLT+20); } else add(r,length(o)-0.3f,BOLT);
#if VARIANT==0
  float3 p=q-PLATE; float under=max(abs(p.x)-3.1f,max(p.y-0.95f,-p.y-0.55f)); if(under<0.35f){ float3 w=p; w.xy=rot(0.030f)*w.xy; add(r,slab(eight(w.xy,float2(2.86f,0.355f),0.13f),w.z,0.045f,0.012f),STEEL+80); add(r,slab(eight(w.xy,float2(2.79f,0.290f),0.10f),w.z-0.030f,0.040f,0.010f),CREAM);
    float3 k=float3(abs(w.x)-2.62f,w.y,w.z-0.075f); add(r,cylz(k,0.062f,0.022f,0.012f),BOLT+40);
    for(int n=0;n<4;n++){ float3 h=float3(abs(p.x)-2.30f,p.y-0.36f-float(n)*0.150f,p.z+0.02f+0.02f*float(n)); if(n%2) h.xz=h.zx; add(r,link(h,0.045f,0.062f,0.027f),CHAIN+20*(n%2)); } }
  else add(r,under-0.05f,CREAM);
#endif
  return r; }
inline float map(float3 p,constant Params& P,device const float4* it){ return scene(held(p)).d; }

constant int WORDS[17]={'W','R','E','C','K',' ','O','N',' ','D','E','L','I','V','E','R','Y'};
inline float motto(float2 p){ float full=0; for(int i=0;i<17;i++) full+=2*wide(WORDS[i])+(i?0.20f:0.0f); float s=5.0f/full,x=-0.5f*full,d=1e3f; p/=s; for(int i=0;i<17;i++){ float w=wide(WORDS[i]); d=min(d,glyph(p-float2(x+w,0),WORDS[i])); x+=2*w+0.20f; } return d*s; }
inline Flat surface(float3 p,float3 n,constant Params& P,device const float4* it){ float3 q=held(p),m=held(n+p)-q; D r=scene(q); Flat f; f.bright=0.35f; f.emi=0; f.metal=0; f.ink=0; f.id=r.m; int k=r.m%20,i=r.m/20-1; float n1=fbm(q*2.6f,3),n3=gn(q*13);
  if(k<=BACKING){ float2 l=local(q.xy,i); float3 h=h33(int3(i,5,9)); float y=l.y+0.10f*gn(float3(l*2.2f,i));
    if(k==FACE){ f.base=y>0.42f?hex(0xFFC629):y>-0.38f?hex(0xFBA41A):hex(0xF08014); f.lit=y>0.42f?hex(0xFFDC5A):y>-0.38f?hex(0xFFB938):hex(0xFF9634); f.bright=0.8f;
      // each is made of a few sheets, and one of them is newer or older than the others
      float cut=l.y-(h.x-0.5f)*0.9f-(l.x>(h.y-0.5f)*0.5f?0.16f:0.0f); if(abs(cut)<0.014f||(abs(l.x-(h.y-0.5f)*0.5f)<0.012f&&cut>-0.16f&&cut<0.16f)) f.ink=0.85f; if(cut>0&&h.z>0.55f) f.base*=float3(1.0f,0.90f,0.72f); 
      float2 c=(floor(l/0.26f)+0.5f)*0.26f; float at=glyph(c,NAME[i].c); float d=length(l-c); if(at<-0.12f&&at>-0.235f&&d<0.050f){ f.ink=d>0.034f?0.9f:0; f.base=f.lit=dot(l-c,float2(-0.7f,0.7f))>0.004f?hex(0xFFF3C0):hex(0xC2670F); }
      if(n1>0.27f&&n3>-0.05f){ f.base=hex(0x9A5A24); f.lit=hex(0xD08A3C); if(n1<0.285f) f.ink=0.7f; } }
    else if(k==RIM){ f.base=y>0.30f?hex(0xFFD040):hex(0xFBAA22); f.lit=hex(0xFFF4B4); f.bright=0.8f; if(n1>0.22f&&n3>0.12f){ f.base=hex(0x7C86AC); f.lit=hex(0xDCE4F8); } }
    else if(k==SIDE){ f.base=hex(0xA8400E); f.lit=hex(0xE87A22); if(abs(fract((l.x+l.y)*3.2f)-0.5f)>0.475f) f.ink=0.6f; if(n1>0.20f) f.base=hex(0x7E2E10); }
    else { f.base=hex(0x4C5684); f.lit=hex(0x98A6D6); f.metal=0.25f; } }
  else if(k==STEEL){ f.base=hex(0x8490B8); f.lit=hex(0xE2EAFC); f.metal=0.45f; float a=r.m==STEEL+20?q.y:q.x; if(abs(fract(a*1.3f)-0.5f)>0.485f) f.ink=0.8f; }
  else if(k==BRASS||k==COIL){ f.base=hex(0xC8801E); f.lit=hex(0xFFD870); f.metal=0.45f; if(n1>0.22f) f.base=hex(0xA05E18); }
  else if(k==GREEN){ f.base=hex(0x2FA63C); f.lit=hex(0xA6F27A); f.bright=0.8f; }
  else if(k==PURPLE){ f.base=hex(0xC026B4); f.lit=hex(0xFF9AEE); f.bright=0.6f; }
  else if(k==CREAM){ f.base=hex(0xE9DFC2); f.lit=hex(0xFFF9E4); f.bright=0.9f; float2 w=rot(0.030f)*(q.xy-PLATE.xy); if(m.z>0.6f){ float t=motto(w); if(t<0){ f.base=f.lit=hex(0x2A2150); f.bright=0; } if(abs(eight(w,float2(2.79f,0.290f),0.10f)+0.045f)<0.007f) f.ink=0.75f; if(t>0.02f&&n1>0.30f){ f.base=hex(0xC98A4A); f.lit=hex(0xE0B070); } if(t>0.015f&&n3>0.60f&&n3<0.64f) f.ink=0.5f; } }
  else if(k==CHAIN){ f.base=hex(0x9AA6CC); f.lit=hex(0xF0F4FF); f.metal=0.3f; }
  else { f.base=hex(0x7C88B4); f.lit=hex(0xF0F4FF); f.metal=0.35f; if(r.m==BOLT+20&&abs(fract(q.y*14+q.x*8)-0.5f)<0.2f) f.ink=0.7f; if(r.m==BOLT+40){ float2 w=rot(0.030f)*(q.xy-PLATE.xy); w.x=abs(w.x)-2.62f; if(abs(w.x+w.y)<0.014f) f.ink=0.9f; } }
  return f; }
inline void camera(float2 uv,constant Params& P,thread float3& ro,thread float3& rd){ ro=float3(uv*VIEW+float2(0,0.06f),14); rd=float3(0,0,-1); }
inline float4 under(float2 uv,constant Params& P,device const float4* it){ return flame(uv,seen(float3(-4.36f,1.52f,-0.30f)),seen(float3(-5.02f,1.50f,-0.30f)),0.058f,3.7f,0); }
inline float4 front(float2 uv,float4 c,float dep,constant Params& P,device const float4* it){ return c; }
