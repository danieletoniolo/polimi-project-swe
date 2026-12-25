// What every ship shares: how it is turned to the page, and how its plating is drawn.
// The scene defines AT, TILT, SIZE, YAW and PITCH.
inline float3 toShip(float3 p){ p-=float3(AT,0); p.xy=rot(TILT)*p.xy; p.yz=rot(-PITCH)*p.yz; p.xz=rot(YAW)*p.xz; p.x=-p.x; return p/SIZE; }
inline float2 proj(float3 s){ float3 v=s*SIZE; v.x=-v.x; v.xz=v.xz*rot(YAW); v.yz=v.yz*rot(-PITCH); v.xy=v.xy*rot(TILT); v+=float3(AT,0); return v.xy/(12-v.z)/0.225f; }
inline float seam(float3 p,float3 s,float id,thread float& who){ float3 q=p/s; float row=floor(q.y); q.x+=h13(int3(int(row),int(id),3))*0.9f; float3 c=floor(q); float big=h33(int3(floor(c*0.5f))+int(id)*3).z; if(big>0.55f){ s*=2; q=p/s; c=floor(q); } float3 f=q-c; who=h33(int3(c)+int(id)).y; float3 e=min(f,1-f)*s; return min(e.x,e.y); }
struct D { float d; int m; int part; }; // part: 0 the round hull, 1 an engine, 2 anything with corners
inline void add(thread D& a,float d,int m,int part){ if(d<a.d) a=D{d,m,part}; }
inline float egg(float3 p,float3 r){ float k0=length(p/r),k1=length(p/(r*r)); return k0*(k0-1)/max(k1,1e-4f); }
inline float shell(float h,float lift,float region){ return max(max(h-lift,-(h+0.05f)),region)*0.85f; }
inline float saw(float x){ return abs(fract(x)-0.5f)*2; }
inline float barrel(float3 p,float r,float h){ return cylx(p,r,h,0.006f); }
inline float round_of(float3 p){ return atan2(abs(p.z),p.y+0.05f); }
// a direction on the page, seen from the ship
inline float3 onShip(float3 v){ return normalize(toShip(v)-toShip(float3(0))); }
struct Paint { float3 a,b,c,lit,bare,bareLit; float rust,wear; };
// plates of uneven size with their seams, rivets, rust, scratches and worn corners. edge: how sharp the corner is here, 0..1
inline void plates(thread Flat& f,float2 uv,float3 p,float3 n,float edge,Paint k,float2 size){ float who,who2; float s1=seam(float3(uv,0.5f),float3(size,1),1,who),s2=seam(float3(uv+7,0.5f),float3(size*0.45f,1),2,who2); float n1=fbm(p*2.4f,4),n3=gn(p*13); float gap=0.0042f+0.0040f*gn(float3(uv*5,1)),broke=step(-0.10f,gn(float3(uv*2.7f,7)));
  f.base=(who>0.62f?k.a:who>0.26f?k.b:k.c)*(0.93f+0.14f*who2); f.lit=k.lit; float worn=n3*0.8f+n1*0.9f; float lim=0.95f-0.38f*k.wear; bool chip=worn>lim||edge+0.45f*n3>1.02f-0.42f*k.wear; if(chip){ f.base=k.bare; f.lit=k.bareLit; } else if(abs(worn-lim+0.02f)<0.018f) f.ink=max(f.ink,0.5f);
  f.ink=max(f.ink,0.92f*(1-ss(gap,gap+0.0035f,s1))); f.ink=max(f.ink,0.60f*broke*step(0.62f,who2)*(1-ss(0.0016f,0.0040f,s2))); if(s1>gap+0.0035f&&s1<gap+0.012f) f.base=mix(f.base,f.lit,0.40f);
  float2 pitch=float2(size.x*0.25f,size.y); float2 rv=(fract(uv/pitch)-float2(0.5f,0.10f))*pitch; float rd=length(rv); if(who>0.45f){ f.ink=max(f.ink,0.9f*step(abs(rd-0.0135f),0.0038f)); if(rd<0.0095f) f.base=f.lit; }
  float run=gn(float3(uv.x*15,uv.y*2.0f,2))+0.75f*n1,lo=0.95f-0.45f*k.rust; if(run>lo&&n.y<0.75f){ f.base=mix(f.base,mix(hex(0xB4602A),hex(0x7A3416),ss(lo+0.10f,lo+0.11f,run)),0.88f); f.lit=mix(f.lit,hex(0xE89A58),0.8f); if(run<lo+0.012f) f.ink=max(f.ink,0.45f*broke); }
  float sc=gn(float3(uv.x*5+uv.y*9,uv.y*34-uv.x*10,4)); if(sc>0.60f&&sc<0.66f) f.ink=max(f.ink,0.55f); }
inline void works(thread Flat& f,float2 uv){ float who; float s=seam(float3(uv+7,0.5f),float3(0.21f,0.125f,1),2,who); f.base=hex(0x4A5472)*(0.9f+0.2f*who); f.lit=hex(0xA2AECB); f.ink=0.8f*step(-0.10f,gn(float3(uv*2.7f,7)))*(1-ss(0.003f,0.006f,s)); }
// the head of somebody in a space helmet: 1 white, 2 visor, 3 line, 4 eyes and glint, 5 suit, 6 rim of the visor
inline int crew(float2 q){ // hands first: they are pressed on the glass
  float2 hd=float2(abs(q.x)-0.74f,q.y+0.34f-0.10f*sign(q.x)); float ha=min(length(hd)-0.13f,min(box2(hd-float2(0,0.13f),float2(0.022f,0.09f))-0.035f,min(box2(rot(0.5f)*hd-float2(0,0.12f),float2(0.020f,0.08f))-0.035f,box2(rot(-0.5f)*hd-float2(0,0.12f),float2(0.020f,0.08f))-0.035f))); if(ha<0) return 1; if(ha<0.055f) return 3;
  float r=length(q),h=r-0.50f; if(h<0.055f&&h>0) return 3; if(h<0){ float2 v=q-float2(-0.06f,-0.03f); float vi=box2(v,float2(0.19f,0.08f))-0.17f; if(vi<-0.075f){ if(length(v-float2(-0.16f,0.09f))<0.055f) return 4; float2 e=float2(abs(v.x)-0.105f,v.y-0.01f); if(length(e*float2(1.3f,1))<0.060f) return 4; return 2; } if(vi<0) return 6; if(vi<0.035f) return 3; return 1; }
  float2 b=q-float2(0,-0.98f); float s=box2(b,float2(0.32f,0.30f))-0.22f; if(s<0) return s>-0.06f?3:abs(b.x)<0.05f?1:5; float2 ar=float2(abs(q.x),q.y); float am=box2(rot(-0.5f)*(ar-float2(0.62f,-0.62f)),float2(0.10f,0.20f))-0.05f; if(am<0) return am>-0.055f?3:5; return 0; }
inline void openCamera(float2 uv,thread float3& ro,thread float3& rd){ ro=float3(0,0,12); rd=normalize(float3(uv*0.225f,-1)); }
inline float3 violet(float2 uv,float seed){ float3 c=wash(uv,seed,hex(0x120A33),hex(0x2C1560),hex(0x5B2391),hex(0xA445BC),hex(0xF29AD8),float2(-0.9f,1.5f),0.03f); return max(c,dots(uv,seed,0.8f)*step(lum(c),0.12f)); }
// a cargo crate: c is the place on it, -0.5..0.5 each way, k its colour (0 red, 1 yellow, 2 green, 3 blue)
inline void crateFace(thread Flat& f,float3 c,float3 a,int k,float3 p){ float3 b=k==0?hex(0xD8362A):k==1?hex(0xF0B022):k==2?hex(0x3FAE46):hex(0x2F84E0),l=k==0?hex(0xFF9276):k==1?hex(0xFFEB96):k==2?hex(0xA6F292):hex(0x9AD6FF); f.base=b; f.lit=l; float2 w=a.y>max(a.x,a.z)?c.xz:a.z>a.x?c.xy:c.zy; float m=max(abs(w.x),abs(w.y)); if(m<0.32f){ f.base*=0.80f; float sl=abs(fract(w.x*7.2f)-0.5f); if(sl>0.455f) f.ink=0.85f; if(abs(m-0.31f)<0.012f) f.ink=0.9f; float dg=abs(w.x-w.y)*0.7071f; if(dg<0.060f){ f.base=b; f.ink=0; } if(abs(dg-0.060f)<0.011f) f.ink=0.95f; } else { float2 co=abs(w)-0.41f; if(abs(length(co)-0.026f)<0.009f) f.ink=0.9f; } if(gn(p*13)>0.42f) f.base=mix(f.base,hex(0x7A4A2A),0.6f); }
inline float crateShape(float3 o,float s){ float b=box(o,float3(s*0.465f),0.025f); float3 e=abs(o); float m1=max(e.x,max(e.y,e.z)),m3=min(e.x,min(e.y,e.z)),m2=e.x+e.y+e.z-m1-m3; return max(b,-max(m2-s*0.330f,s*0.435f-m1)); }
