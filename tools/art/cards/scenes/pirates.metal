// The pirates' ship, drawn: a fat old hauler somebody has armed. x is ahead, y up, z to the side; both sides alike.
#define STEP 0.66f
#define AT float2(-0.17f,-0.18f)
#define TILT 0.20f
#define SIZE 0.95f
#define FAR 40.0f
#define SHADOWFAR 7.0f
#define SUN float3(-0.3420f,0.7100f,0.6156f)
#define BACK float3(0.8000f,0.1000f,-0.5916f)
#define SHADE float3(0.46f,0.37f,0.66f)
#define RIMC float3(0.95f,0.40f,0.98f)
#define YAW 0.80f
#define PITCH 0.17f
#include_hull
// 0 steel, 1 red armour, 2 dark works, 3 glass, 4 fire inside, 5 cream plate, 6 brass, 7 coil, 8 flag, 9 mouth
inline float hull(float3 p){ float belly=egg(p-float3(0.25f,-0.06f,0),float3(1.62f,0.80f,0.74f)); float head=egg(p-float3(1.22f,0.02f,0),float3(0.92f,0.74f,0.70f)); float3 t=p-float3(-0.2f,0.04f,0); float h=sat1(-t.x/1.7f); float tail=(length(t-float3(-1.7f*h,0.14f*h,0))-mix(0.66f,0.47f,h)); float d=smin(smin(belly,head,0.35f),tail,0.40f); return smax(d,-p.y-0.74f,0.10f); }
inline D ship(float3 p){ D r{1e9,0,0}; float3 a=float3(p.x,p.y,abs(p.z)); float h=hull(p); add(r,h,0,0); float round_=atan2(a.z,p.y+0.05f);
  if(h<0.35f){
    // the face: a cream helmet pulled low over the glass, and a jaw like a bear trap
    float brow=-0.02f+0.50f*a.z*a.z+0.10f*(1.9f-p.x); add(r,shell(h,0.105f,max(1.02f+0.20f*p.y-p.x,brow+0.13f-p.y)),5,0);
    add(r,shell(h,0.140f,max(max(1.10f+0.20f*p.y-p.x,brow+0.085f-p.y),p.y-brow-0.185f)),1,0);
    add(r,shell(h,0.025f,max(1.20f-p.x,max(p.y-brow-0.16f,brow-0.13f-p.y))),3,0);
    float ang=atan2(a.z,p.x-0.62f); float lip=-0.27f+0.16f*a.z; float jr=0.86f-0.25f*p.y-p.x; add(r,shell(h,0.125f,max(jr,p.y-lip)),0,0); add(r,shell(h,0.150f,max(jr,abs(p.y-lip+0.035f)-0.045f)),2,0);
    float tk=ang*3.9f+0.5f,tid=floor(tk),tl=(0.17f+0.12f*h11(tid+2.7f))*step(ang,1.30f); float tooth=(p.y-lip)-tl*(1-abs(fract(tk)-0.5f)*2.15f); add(r,shell(h,0.105f-0.10f*max(p.y-lip,0.0f),max(max(jr,tooth*0.36f),lip-0.05f-p.y)),5,3);
    // a crest of plates down the middle of the helmet
    { float cx=(p.x-0.62f)/0.21f; float ci=clamp(floor(cx),0.0f,4.0f); float u=cx-ci; float hh=0.15f+0.030f*ci-0.012f*ci*ci; add(r,max(max(h-0.10f-hh*(1-u*0.95f),0.02f-h),max(abs(p.z)-0.032f*(1.2f-u*0.4f),max(-u,u-0.96f)*0.21f))*0.55f,1,2); }
    add(r,shell(h,0.012f,max(1.02f-p.x,max(p.y-brow+0.10f,-0.56f-p.y))),9,0);
    // hoops that hold the plating on
    add(r,shell(h,0.065f,abs(p.x-0.72f+0.16f*p.y)-0.165f),1,0); add(r,shell(h,0.085f,abs(abs(p.x-0.72f+0.16f*p.y)-0.165f)-0.028f),2,0);
    add(r,shell(h,0.050f,abs(p.x+0.78f)-0.055f),2,0); add(r,shell(h,0.060f,abs(p.x+1.42f)-0.075f),1,0);
    // a patch nobody bothered to paint
    float2 pa=float2(p.x+0.42f,(round_-0.62f)*0.72f); pa=rot(0.16f)*pa; add(r,shell(h,0.030f,box2(pa,float2(0.21f,0.13f))),5,0); }
  // keel and its works
  { float3 k=p-float3(-0.05f,-0.76f,0); float ke=box(k,float3(1.05f,0.10f,0.26f),0.05f); add(r,ke,2,2); for(int i=0;i<3;i++) add(r,capsule(a,float3(0.7f-0.5f*i,-0.84f,0.12f),float3(0.35f-0.5f*i,-0.84f,0.12f),0.055f),i==1?6:2,2); }
  // deckhouse at the stern: a cabin with a rounded roof and a lit gallery
  { float3 c=p-float3(-1.30f,0.80f,0); float lean=c.x+0.18f*c.y; float cab=box(float3(lean,c.y,c.z),float3(0.46f,0.30f,0.36f),0.09f); add(r,cab,0,2); float roof=max(egg(float3(lean,c.y-0.20f,c.z),float3(0.62f,0.27f,0.50f)),0.17f-c.y)*0.9f; add(r,roof,1,2); add(r,box(float3(lean-0.02f,c.y+0.19f,c.z),float3(0.56f,0.030f,0.46f),0.02f),2,2);
    for(int i=0;i<4;i++) add(r,capsule(float3(lean,c.y,abs(c.z)),float3(-0.50f+0.33f*i,-0.19f,0.44f),float3(-0.50f+0.33f*i,-0.02f,0.44f),0.013f),6,2); add(r,capsule(float3(lean,c.y,abs(c.z)),float3(-0.52f,-0.02f,0.44f),float3(0.52f,-0.02f,0.44f),0.016f),6,2);
    add(r,barrel(float3(c.y-0.52f,c.x+0.22f,abs(c.z)-0.16f),0.070f,0.20f),2,2); add(r,barrel(float3(c.y-0.70f,c.x+0.22f,abs(c.z)-0.16f),0.092f,0.045f),6,2); }
  // mast, crow's nest and the flag, which has seen better days
  { float3 m=p-float3(-0.30f,0.62f,0); add(r,capsule(m,float3(0),float3(-0.12f,1.52f,0),0.032f),2,2); add(r,capsule(m,float3(0.12f,0.0f,0.22f),float3(-0.06f,0.80f,0),0.013f),2,2); add(r,capsule(m,float3(0.12f,0.0f,-0.22f),float3(-0.06f,0.80f,0),0.013f),2,2); float3 n=m-float3(-0.045f,0.52f,0); float nr=length(n.xz); add(r,max(abs(nr-0.14f-0.10f*n.y)-0.016f,abs(n.y)-0.090f)*0.9f,1,2); add(r,length(m-float3(-0.12f,1.56f,0))-0.055f,6,2);
    float3 f=m-float3(-0.11f,1.17f,0); f.xz=rot(0.50f)*f.xz; float u=-f.x; float wave=0.075f*sin(u*6.0f+0.4f)*sat1(u*2.4f); float fy=f.y+0.10f*u*u+0.035f*sin(u*6.0f+1.4f); float torn=u-1.00f+0.16f*saw(fy*4.1f+0.2f)+0.05f*gn(float3(fy*9,3,1)); float fl=max(max(abs(f.z-wave)-0.012f,abs(fy)-0.315f+0.020f*gn(float3(u*7,2,5))),max(-u,torn)*0.70f)*0.62f; fl=max(fl,-(length(float2(u-0.80f,fy+0.20f))-0.036f)*0.62f); fl=max(fl,-(length(float2(u-0.17f,fy-0.22f))-0.028f)*0.62f); add(r,fl,8,2); }
  // engines: two barrels on stubby arms
  { float3 e=a-float3(-1.34f,-0.14f,0.92f); add(r,box(a-float3(-1.22f,-0.08f,0.60f),float3(0.42f,0.10f,0.26f),0.04f),2,2); float er=0.40f-0.10f*pow(abs((e.x+0.02f)/0.86f),2.4f); float en=max(length(e.yz)-er,abs(e.x)-0.72f)*0.84f; add(r,en,1,1); float rr=length(e.yz);
    for(int i=0;i<3;i++){ float x=0.46f-0.46f*i; add(r,max(rr-(0.40f-0.10f*pow(abs((x+0.02f)/0.86f),2.4f))-0.035f,abs(e.x-x)-0.050f)*0.9f,i==1?5:2,1); }
    add(r,egg(e-float3(0.70f,0,0),float3(0.20f,0.25f,0.25f)),6,1); add(r,length(e-float3(0.90f,0,0))-0.055f,2,2);
    float3 z=e-float3(-0.92f,0,0); float zr=0.30f+0.42f*sat1(-z.x+0.16f)*0.45f; add(r,max(abs(length(z.yz)-zr)-0.026f,abs(z.x)-0.22f)*0.85f,6,1); for(int i=0;i<3;i++){ float x=0.10f-0.13f*i; add(r,length(float2(length(z.yz)-(0.30f+0.19f*sat1(-x+0.16f))-0.030f,z.x-x))-0.024f,6,1); } add(r,max(length(z.yz)-0.27f,abs(z.x-0.05f)-0.02f),4,2);
    // a fin on top of each, cut like an axe
    float3 f=e-float3(-0.20f,0.52f,0.06f); f.x+=0.75f*f.y; float fin=max(abs(f.z)-0.030f,max(abs(f.x)-0.30f+0.42f*f.y,max(-f.y-0.2f,f.y-0.34f-0.25f*f.x)))*0.70f; add(r,fin,1,2); }
  // guns: one on each shoulder, a long one under the chin
  if(VARIANT!=1){ float3 g=a-float3(0.16f,0.56f,0.56f); add(r,length(g)-0.205f,0,2); add(r,max(length(g)-0.235f,abs(dot(g,float3(-0.94f,0.34f,0)))-0.045f),1,2); float3 q=g; q.xy=rot(0.02f)*q.xy; q.xz=rot(-0.10f)*q.xz; float3 b=float3(q.x,q.y-0.02f,abs(q.z)-0.085f); add(r,barrel(b-float3(0.46f,0,0),0.042f,0.34f),6,2); add(r,barrel(b-float3(0.78f,0,0),0.062f,0.065f),2,2); float cx=clamp(round((b.x-0.42f)/0.085f),-2.0f,2.0f); add(r,length(float2(length(b.yz)-0.056f,b.x-0.42f-cx*0.085f))-0.019f,7,2); }
  {  float3 c=p-float3(0.95f,-0.86f,0); add(r,box(c,float3(0.30f,0.13f,0.16f),0.05f),1,2); add(r,barrel(c-float3(0.66f,-0.02f,0),0.062f,0.42f),6,2); add(r,barrel(c-float3(1.10f,-0.02f,0),0.092f,0.085f),2,2); float kx=clamp(round((c.x-0.60f)/0.11f),-2.0f,2.0f); add(r,length(float2(length(c.yz+float2(0.02f,0))-0.078f,c.x-0.60f-kx*0.11f))-0.026f,7,2); }
  // the anchor, hung where it can be reached
  { float zz=0.80f; float3 n=a-float3(0.70f,-0.18f,zz); n.yz=rot(0.16f)*n.yz; float an=capsule(n,float3(0,0.20f,0),float3(0,-0.26f,0),0.028f); an=min(an,capsule(n,float3(-0.11f,0.12f,0),float3(0.11f,0.12f,0),0.022f)); float2 ar=n.xy-float2(0,-0.08f); float ring=length(float2(length(ar)-0.19f,n.z))-0.029f; an=min(an,max(ring,ar.y+0.055f)); an=min(an,length(float2(length(n.xy-float2(0,0.25f))-0.050f,n.z))-0.016f); add(r,an,2,2); for(int i=0;i<4;i++) add(r,length(float2(length((n.xy-float2(0.008f*i,0.335f+0.072f*i))*float2(1.4f,1))-0.032f,n.z+0.010f*i))-0.012f,2,2); }
  return r; }
inline float map(float3 p,constant Params& P,device const float4* it){ float3 q=toShip(p); float b=length(q-float3(-0.05f,0.40f,0))-2.80f; if(b>0.5f) return b*SIZE; return ship(q).d*SIZE; }
// the crew's mark: a skull over two crossed wrenches. Returns 1 for bone, 2 for the dark of the holes, 0 for nothing
inline int mark(float2 q){ float2 s=float2(abs(q.x),q.y); float cr=length((s-float2(0,0.20f))*float2(1,1.08f))-0.56f; float jaw=box2(s-float2(0,-0.36f),float2(0.31f,0.20f))-0.05f; float head=min(cr,jaw);
  if(head<0){ float2 e=s-float2(0.235f,0.08f); e=rot(0.30f)*e; if(length(e*float2(1,1.12f))<0.165f) return 2; if(s.x<0.075f*(1-(q.y+0.16f)/0.17f)*0.9f&&q.y>-0.17f&&q.y<0.0f) return 2; if(q.y<-0.30f&&abs(fract(s.x/0.155f)-0.5f)*0.155f>0.062f) return 2; if(abs(q.y+0.40f)<0.016f) return 2; if(abs(q.x-0.16f+0.10f*sin(q.y*19))<0.017f&&q.y>0.42f) return 2; return 1; } if(head<0.075f) return 2;
  float2 w=float2(abs(q.x),q.y+0.10f); if(q.x<0) w=w; float2 d=normalize(float2(0.80f,0.60f)); float al=dot(w,d),ac=dot(w,float2(-d.y,d.x)); float2 w2=float2(abs(q.x),-(q.y+0.10f)); float al2=dot(w2,d),ac2=dot(w2,float2(-d.y,d.x)); for(int k=0;k<2;k++){ float x=k?al2:al,y=k?ac2:ac; float bar=max(abs(y)-0.080f,x-0.94f); float end=length(float2(x-1.02f,y))-0.205f; end=max(end,-(max(abs(y)-0.080f,1.03f-x))); float t=min(bar,end); if(t<0) return 1; if(t<0.055f) return 2; } return 0; }
inline Flat surface(float3 wp,float3 wn,constant Params& P,device const float4* it){ float3 p=toShip(wp); D r=ship(p); Flat f; f.bright=0; f.emi=0; f.metal=0; f.ink=0; f.id=r.m; float n1=fbm(p*2.4f,4),n3=gn(p*13); float2 k=float2(1,-1)*0.008f; float3 n=normalize(k.xyy*ship(p+k.xyy).d+k.yyx*ship(p+k.yyx).d+k.yxy*ship(p+k.yxy).d+k.xxx*ship(p+k.xxx).d); float3 a=abs(n);
  float2 uv; if(r.part==0) uv=float2(p.x+0.02f,atan2(abs(p.z),p.y+0.05f)*0.72f); else if(r.part==1){ float3 e=float3(p.x,p.y,abs(p.z))-float3(-1.34f,-0.14f,0.92f); uv=float2(e.x+5,atan2(e.y,e.z)*0.38f); } else uv=a.y>max(a.x,a.z)*1.05f?p.xz+float2(0,3):a.z>a.x?p.xy:p.zy+float2(5,0);
  float who,who2; float s1=seam(float3(uv,0.5f),float3(0.50f,0.25f,1),1,who),s2=seam(float3(uv+7,0.5f),float3(0.21f,0.125f,1),2,who2); float gap=0.0042f+0.0040f*gn(float3(uv*5,1)); float broke=step(-0.10f,gn(float3(uv*2.7f,7)));
  float wear=ship(p-n*0.045f).d+0.045f; float edge=sat1(wear/0.045f*1.1f-0.25f); float chip=max(step(0.62f,n3*0.8f+n1*0.9f),step(0.62f,edge+0.45f*n3)); bool plated=r.m==0||r.m==1||r.m==5;
  if(plated){ float3 b,l; if(r.m==1){ b=who>0.5f?hex(0xC22A1E):hex(0xA81F1B); l=hex(0xFF7350); if(VARIANT==1){ b=who>0.5f?hex(0xD88A22):hex(0xBE741A); l=hex(0xFFD070); } } else if(r.m==5){ b=who>0.5f?hex(0xD9C9A2):hex(0xC9B78E); l=hex(0xFFF6DC); } else { b=who>0.66f?hex(0x97A5BE):who>0.3f?hex(0x8492AD):hex(0x74819D); l=hex(0xE4ECF8); if(who<0.10f){ b=hex(0xB58A4C); l=hex(0xF2CF8A); } } f.base=b*(0.93f+0.14f*who2); f.lit=l; if(chip>0.5f&&r.m!=0){ f.base=hex(0x76839E); f.lit=hex(0xD4DEEE); }
    // black and yellow on the jaw, as on anything that bites
    float sm=1-ss(gap,gap+0.0035f,s1); f.ink=max(f.ink,0.92f*sm); f.ink=max(f.ink,0.60f*broke*step(0.62f,who2)*(1-ss(0.0016f,0.0040f,s2))); if(s1>gap+0.0035f&&s1<gap+0.012f) f.base=mix(f.base,f.lit,0.40f);
    float2 rv=(fract(uv/float2(0.125f,0.25f))-float2(0.5f,0.10f))*float2(0.125f,0.25f); float rd=length(rv); if(who>0.45f){ f.ink=max(f.ink,0.9f*step(abs(rd-0.0135f),0.0038f)); if(rd<0.0095f) f.base=f.lit; }
    // rust, in tears from the seams and in blooms where water sat
    float run=gn(float3(uv.x*15,uv.y*2.0f,2))+0.75f*n1; if(run>0.50f&&n.y<0.75f){ float deep=ss(0.60f,0.61f,run); f.base=mix(f.base,mix(hex(0xB4602A),hex(0x7A3416),deep),0.88f); f.lit=mix(f.lit,hex(0xE89A58),0.8f); if(abs(run-0.50f)<0.012f) f.ink=max(f.ink,0.45f*broke); }
    if(chip<0.5f&&abs(n3*0.8f+n1*0.9f-0.60f)<0.018f&&r.m!=0) f.ink=max(f.ink,0.5f);
    // dents and scratches: two or three short strokes together
    float sc=gn(float3(uv.x*5+uv.y*9,uv.y*34-uv.x*10,4)); if(sc>0.60f&&sc<0.66f) f.ink=max(f.ink,0.55f);
    // the mark on the flank, half worn away
    if(r.m==0&&r.part==0){ float2 q=(p.xy-float2(-0.03f,0.0f))/0.400f; q=rot(-0.06f)*q; if(abs(p.z)>0.2f){ int m=mark(q); float worn=step(gn(float3(q*5,2))+0.7f*n3,0.62f); if(m==1&&worn>0){ f.base=hex(0xE6DAB8); f.lit=hex(0xFFFDF0); f.bright=0.5f; f.ink*=0.55f; } if(m==2) f.ink=max(f.ink*0.5f,0.93f*worn); } }
    if(r.m==5&&r.part==0&&p.x>0.8f){ float2 q=float2((p.x-1.30f)/0.052f,(round_of(p)-0.80f)/0.10f); q.x+=q.y*0.18f; if(abs(q.y)<1&&q.x>-3&&q.x<2&&abs(fract(q.x)-0.5f)<0.17f){ f.base=hex(0xB8281C); f.ink=0; } if(abs(q.x+0.5f-q.y*2.3f)<0.32f&&abs(q.y)<1.05f){ f.base=hex(0xB8281C); f.ink=0; }
      float2 k=float2(p.x-1.46f,round_of(p)-0.36f); float zz=k.x*0.55f+0.035f*(saw(k.x*7)*2-1)-k.y; if(abs(k.x)<0.24f&&abs(zz)<0.013f) f.ink=1; float st=fract(k.x*15)-0.5f; if(abs(k.x)<0.22f&&abs(st)<0.12f&&abs(zz)<0.050f) f.ink=1; }
    // lit windows in the deckhouse
    if(r.part==2&&r.m==0&&p.x<-0.7f&&p.y>0.55f&&a.y<0.6f){ float2 c=a.z>a.x?float2((p.x+1.30f+0.18f*(p.y-0.80f))/0.235f,(p.y-0.83f)/0.10f):float2(p.z/0.235f,(p.y-0.83f)/0.10f); float2 g=float2(fract(c.x)-0.5f,c.y); float w=max(abs(g.x)/0.33f,max(abs(g.y)-0.0f,0.0f)); w=g.y>0.2f?length(float2(g.x/0.33f,(g.y-0.2f)/0.8f)):w; if(abs(c.x)<1.6f){ if(w<1.0f){ f.emi=g.y+g.x*1.2f>0.35f?hex(0xFFF2B0):hex(0xFFB93A); f.ink=abs(g.x)<0.035f?1.0f:0.0f; } else if(w<1.28f) f.ink=1; } } }
  else if(r.m==2){ f.base=hex(0x4A5472); f.lit=hex(0xA2AECB); f.ink=0.8f*broke*(1-ss(0.003f,0.006f,s2)); if(r.part==0){ float2 rv=(fract(uv/float2(1.0f,0.115f))-0.5f)*float2(1.0f,0.115f); if(abs(length(float2(0,rv.y))-0.016f)<0.004f) f.ink=0.8f; } }
  else if(r.m==3){ float an=atan2(abs(p.z),p.x-0.62f)*2.9f+0.5f; float top=p.y-(-0.02f+0.50f*p.z*p.z+0.10f*(1.9f-p.x)); float g=fract(an*0.5f+top*3.2f); f.emi=top>0.015f?hex(0x0E5F78):g>0.86f?hex(0xF0FFF8):g>0.60f?hex(0x7DF5DC):top<-0.075f?hex(0x9AF2C8):hex(0x22B4B8); float bar=abs(fract(an)-0.5f); if(bar>0.455f) f.ink=1;
    // somebody at the wheel, and somebody next to them
    float2 h=float2(fract(an)-0.5f,top+0.085f); float who_=floor(an); if(who_>=1&&who_<=2){ float bust=min(length(h*float2(0.30f,1))-0.052f,max(abs(h.x)-0.24f,h.y+0.030f)); if(bust<0) f.ink=1; } f.base=f.lit=f.emi; }
  else if(r.m==4){ f.emi=hex(0xFFF0B0); f.base=f.lit=f.emi; }
  else if(r.m==6){ f.base=hex(0xC98630); f.lit=hex(0xFFE59A); f.metal=0.75f; }
  else if(r.m==7){ f.base=hex(0xC23ADC); f.lit=hex(0xFFC4FF); f.emi=dot(wn,SUN)>0.25f?hex(0xFFB8FF):hex(0xD944EC); }
  else if(r.m==8){ float3 m=p-float3(-0.41f,1.79f,0); m.xz=rot(0.50f)*m.xz; float u=-m.x; float fy=m.y+0.10f*u*u+0.035f*sin(u*6.0f+1.4f); f.base=hex(0x4A3A66); f.lit=hex(0x7D68A0); f.bright=0.8f; float fold=cos(u*6.0f+0.4f); if(fold<-0.45f) f.base*=0.62f; float th=abs(fract((fy+0.3f*u)*17)-0.5f); if(th<0.05f&&gn(float3(u*4,fy*9,3))>0.18f) f.ink=0.7f; int k2=mark(float2(u-0.47f,fy+0.01f)/0.205f); if(k2==1){ f.base=hex(0xF2E8CC)*(fold<-0.45f?0.72f:1.0f); f.lit=float3(1); f.ink=0; } if(k2==2) f.ink=0.95f; }
  else { float g=saw(uv.x*9.0f); f.base=hex(0x2B1830); f.lit=hex(0x5E3450); if(g<0.34f) f.ink=1; float gl=ss(-0.62f,-0.36f,-p.y-0.62f); if(g>0.40f) f.emi=p.y<-0.20f?hex(0xFF7A1E):p.y<-0.10f?hex(0xC8300E):hex(0x5E140E); }
  return f; }
inline void camera(float2 uv,constant Params& P,thread float3& ro,thread float3& rd){ ro=float3(0,0,12); rd=normalize(float3(uv*0.225f,-1)); }
inline float4 under(float2 uv,constant Params& P,device const float4* it){ float2 sun=float2(-0.9f,1.5f); float3 c=wash(uv,float(P.seed),hex(0x120A33),hex(0x2C1560),hex(0x5B2391),hex(0xA445BC),hex(0xF29AD8),sun,0.03f); c=max(c,dots(uv,float(P.seed),0.8f)*step(lum(c),0.12f));
  for(int s=-1;s<=1;s+=2){ float2 a=proj(float3(-2.30f,-0.14f,0.92f*s)),b=proj(float3(-5.2f,-0.05f,0.92f*s)); float4 f=flame(uv,a,b,0.165f,float(s)+4,0); c=mix(c,f.rgb,f.a); } return float4(c,1); }
inline float4 front(float2 uv,float4 c,float dep,constant Params& P,device const float4* it){ float2 m=proj(float3(2.40f,-0.88f,0)); float2 d=uv-m; float r=length(d),a=atan2(d.y,d.x); float ray=0.060f+0.060f*pow(abs(cos(a*3+0.4f)),9.0f)+0.024f*pow(abs(sin(a*5)),12.0f); if(r<ray+0.008f) c.rgb=hex(0x5A0A6A); if(r<ray) c.rgb=hex(0xFF62F2); if(r<ray*0.72f) c.rgb=hex(0xFFC2FF); if(r<ray*0.46f) c.rgb=float3(1.3f); return c; }
