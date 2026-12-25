"""신화 무기 3종(기본, 각성), 생활 도구 4종, 신들의 모루, 저승문, 도구를 드는 사람, 가축. 실행: python3 gear.py <결과 폴더>
무기와 도구는 손이 (0,0,0), 위쪽이 +Y, 날이 향하는 쪽이 -Z다."""
import sys,os,math
from boxkit import *
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'; os.makedirs(OUT,exist_ok=True); R='rotation';P='position';S='scale'
pi=math.pi; sin,cos,hyp=math.sin,math.cos,math.hypot
GD=ramp('4a2a08 94601a dc9c2a ffd866 fff6c4'); Z=ramp('a8691a e89a12 ffd92e fff7b0 ffffff'); WH=ramp('5a6a8a 93a3bf c8d4e6 eef4fb ffffff'); BL=ramp('10204a 1f3f86 3f74d0 7fb4ff'); SKY=ramp('1f3f86 3f9cf0 9ad4ff ffffff')
CY=ramp('0d3b4d 14607f 2fb4d6 7df0ff eaffff'); BK=ramp('08070d 14121e 24202f 3a3448 575068 7d7590'); LF=ramp('17401c 2c6b2e 4d9a42 86c866 c4ec9a'); VI=ramp('10260c 2c6b1a 7bd63a c8ff5a fbffd8')
SN=ramp('0c1f14 17402a 256b38 4a9c3c 8fd050 d2f08a'); BZ=ramp('2a1808 5a3516 8f5c26 c08a40 e6bd72'); MS=ramp('1c3a2c 2f5a42 4c8260 74a97e a2cda0 cfe9c4'); PK=ramp('7a1846 c23a78 ff6fae ffb3d4 fff0f7'); WN=ramp('2a0a38 5a1a6e 9a34a8 d85fd0 ffb0f0'); GR=ramp('24103f 43206e 6b38a8 9a63d8 cda6f5')
MB=ramp('8a8598 b0abbc cfcbd8 e6e3ec fbfafd'); IR=ramp('14151d 22242f 353846 4d5162 6d7286 979cb0'); WT=ramp('7a4a10 b87a1c e8b23a ffd868 fff2b8')
def shape(m,g,tag,fn,ys,qs,thick,axis='x',off=0,infl=0):
    """그림을 두께 있는 상자로: axis='x'면 옆에서 본 (y,z) 그림, 'z'면 앞에서 본 (y,x) 그림. 같은 줄은 하나로 합친다"""
    c={(y,q):fn(y+.5,q+.5) for y in range(*ys) for q in range(*qs)}; rows={}
    for y in range(*ys):
        r=[];q=qs[0]
        while q<qs[1]:
            if c[y,q] is None: q+=1; continue
            a=q
            while q<qs[1] and c[y,q] is not None: q+=1
            r.append((a,q))
        rows[y]=r
    done=set(); n=0
    for y in range(*ys):
        for run in rows[y]:
            if (y,run) in done: continue
            t=y
            while t<ys[1] and run in rows[t]: done.add((t,run)); t+=1
            a,b=run; w=b-a;h=t-y
            def paint(f,i,j,W,H,y=y,t=t,a=a,b=b):
                Y=t-1-j if f not in('up','down') else (t-1 if f=='up' else y)
                if axis=='x': q=(b-1-i if f=='east' else a+i if f=='west' else a if f=='north' else b-1 if f=='south' else b-1-j)
                else: q=(b-1-i if f in('north','up','down') else a+i if f=='south' else b-1 if f=='east' else a)
                k=c[Y,q]; return k
            m.C(f'{tag}{n}',g,(off-thick/2,y,a) if axis=='x' else (a,y,off-thick/2),(thick,h,w) if axis=='x' else (w,h,thick),paint,infl); n+=1
    return n
def spin(L,ax,n=1): v=[0,0,0]; v[ax]=360*n; return {R:[[0,0,0,0],[L/2,*[q/2 for q in v]],[L,*v]]}
def sway(L,a,ax=0,ph=0,k=1,ch=R,base=(0,0,0)):
    o=[]
    for i in range(9): v=list(base); v[ax]+=round(a*sin(2*pi*(i/8*k)+ph),2); o.append([L*i/8,*v])
    return {ch:o}
def const(ch,*v): return {ch:[[0,*v],[1,*v]]}
def tile(ks,L):
    """짧은 움직임을 전체 길이만큼 되풀이한다"""
    l=ks[-1][0]; return ks if l>=L-1e-6 or l<=1 and all(k[1:]==ks[0][1:] for k in ks) else [[round(k[0]+i*l,3),*k[1:]] for i in range(round(L/l)) for k in ks[(1 if i else 0):]]
def finish(m,L,tracks,extra=None):
    tracks={b:{c:tile(k,L) for c,k in tr.items()} for b,tr in tracks.items()}
    m.anim=dict(loop=dict(length=L,tracks=tracks),idle=dict(length=L,tracks=tracks)); m.anim.update(extra or {}); m.save(OUT)
def item(name,tip,w=256,h=256,seed=7):
    m=Model(name,w,h,seed); m.G('root',None,(0,0,0)); m.G('tip','root',tip); return m
glow=lambda rp,b=2:(lambda f,x,y,w,h: lit(cl(rp,b+(x+y)%2+(f=='up')*.6)))
def wing(m,g,tag,side,span,y0,big):
    """깃털 날개: 손잡이 위에서 앞뒤로 펼친다"""
    for i in range(3 if not big else 4):
        n=f'{tag}{i}'; L=span-i*2; m.G(n,g,(0,y0-i*1.6,side*2),(-side*(50-i*22+(16 if big else 0)),0,0))
        def fe(f,x,y,w,h,L=L): return cl(WH,3.6-(y%2)*.9-(1.2 if (x if f=='west' else w-1-x)>L*.7 and f in('east','west') else 0)) if f in('east','west') else WH[2]
        m.C(n,n,(-.5,y0-i*1.6-1,2 if side>0 else -2-L),(1,2,L),fe,.12-i*.03)
def zeus(aw):
    m=item('zeus_sword'+('_25' if aw else ''),(0,42 if aw else 34,0)); T=42 if aw else 34; tr={}
    B=lambda n,y,h,w,d,p,i=0: m.C(n,'root',(-w/2,y,-d/2),(w,h,d),p,i)
    B('handle',-4,8,2,2,m.bar(BL,2,2)); B('pommel',-7,3,3,3,m.plate(GD,2.6,rivet=False)); B('pgem',-8,2,2,2,m.gem(SKY),-.1); B('guard',4,3,3,6,m.plate(GD,2.8,rivet=False),.1); B('gem',4,3,4,2,m.gem(SKY),0)
    for s in(1,-1): wing(m,'root','w'+('a' if s>0 else 'b'),s,11 if aw else 7,6,aw); tr.update({f'w{"a" if s>0 else "b"}{i}':sway(6 if aw else 4,5,0,s*(i*.6)) for i in range(4 if aw else 3)})
    # 번개처럼 꺾인 날: 네 번 꺾이고 꺾이는 곳마다 가시가 선다
    K=[(7,-1.5),(16,3.2),(17,-3),(26,2.6),(27,-2.4),(T,.6)]
    def cen(y):
        for (a,p),(b,q) in zip(K,K[1:]):
            if a<=y<=b: return p+(q-p)*(y-a)/(b-a)
        return 0
    W=3.7 if aw else 3.0
    def hw(y): return W*(1-max(0,(y-T+9)/9)**1.4*.95)*(1 if y>9 else .85)
    def edge(y,z):
        d=abs(z-cen(y)); w=hw(y)
        spike=any(0<=(y-a)<4 and s*(z-cen(y))>0 and d<w+(4-(y-a))*.8 for a,s in((13.5,1),(24,1)) )
        if d<w or spike: return GD[2] if d>w-.9 and not spike else lit(Z[2]) if d>w-1.7 or spike else lit(Z[3])
    def core(y,z):
        d=abs(z-cen(y)-.2*sin(y)); w=hw(y)
        if y<T-5 and d<w-1.7: return lit(Z[4])
    shape(m,'root','bl',edge,(7,T),(-9,9),1); shape(m,'root','co',core,(8,T),(-4,4),2)
    if aw:   # 각성: 태양 고리와 떠다니는 번개 조각
        m.G('halo','root',(0,12,0))
        for i in range(12):
            m.G(f'hs{i}','halo',(0,12,0),(i*30,0,0)); m.C(f'hs{i}',f'hs{i}',(-.5,23,-1.5),(1,1,3),glow(Z,1),0,'hs')
            if i%2==0: m.C(f'hr{i}',f'hs{i}',(-.5,24.5,-.5),(1,3,1),glow(Z,2),0,'hr')
        tr['halo']=spin(6,0)
        for i,(y,z) in enumerate(((20,9),(28,-9),(35,8),(38,-6))):
            n=f'sh{i}'; m.G(n,'root',(0,y,z),(20*(-1)**i,0,0)); m.C(n,n,(-.5,y-2,z-1),(1,4,2),glow(Z,2)); m.C(n+'t',n,(-.5,y+2,z-(1 if i%2 else 0)),(1,2,1),glow(Z,3)); tr[n]={**sway(3,1.6,1,i*1.5,ch=P)}
    finish(m,6 if aw else 4,tr)
def hades(aw):
    T=34; m=item('hades_scythe'+('_25' if aw else ''),(0,T-12,-26)); tr={}; m.G('neck','root',(0,T,0)); bone=m.plain(BONE,3.2,.3)
    def shaft(y,z):
        c=1.1*sin(y*.16); d=z-c
        if abs(d)<1.05: 
            if int(y)%9 in(0,): return GD[2]
            return cl(BK,3.2-(d>0)*1.2+m.n(.3)*.7)
    shape(m,'root','sf',shaft,(-20,T),(-3,3),2); m.C('butt','root',(-1,-24,-1.5),(2,4,3),m.plain(GD,2.2,.2),.1); m.C('spike','root',(-.5,-27,-.5),(1,3,1),glow(CY,2))
    for y in(-6,8): m.C(f'wrap{y}','root',(-1.5,y,-2),(3,3,4),m.bar(ramp('0d2b3a 14506a 1f7f9a 35b4cc'),1.8,2),-.1)
    # 날: 두 원 사이의 초승달. 안쪽 날이 푸르게 빛난다
    Ro,Ri=(25,23) if not aw else (30,27); oy,oz=(T+4-Ro+1,-1); iy,iz=(oy-7.5,oz+3.2)
    def blade(y,z):
        a=hyp(y-oy,z-oz); b=hyp(y-iy,z-iz)
        if a>Ro or b<Ri or z>2: return None
        if y<oy-3: return None
        e=b-Ri; o=Ro-a
        if e<1.3: return lit(CY[4])
        if e<2.4: return lit(CY[3])
        if e<3.4: return CY[1]
        if aw and 5<e and o>2 and int(z)%7 in(0,1) : return lit(CY[2])
        return cl(BK,4 if o<1 else 2.6-(e<4.6)*.8+m.n(.2)*.6)
    lo=int(-Ro-3); shape(m,'neck','bd',blade,(int(oy-4),int(oy+Ro)+1),(lo,3),1); shape(m,'neck','bk',lambda y,z: (lambda k:k if k and len(k)==3 and Ro-hyp(y-oy,z-oz)>1.2 and hyp(y-iy,z-iz)-Ri>3.4 else None)(blade(y,z)),(int(oy),int(oy+Ro)+1),(lo,3),2)
    # 이음매의 해골
    sk=m.on(bone,'west',["........"]*8,{}); eye=lit(CY[3])
    rows=["bbbbbbb","bbbbbbb","kkkbkkk","kekbkek","kkbkbkk","bbbbbbb",".kbkbk."]; pal=dict(b=BONE[4],k=BONE[0],e=eye)
    def skl(f,x,y,w,h):
        if f in('east','west') and y<7 and x<7: 
            k=rows[y][x]; return pal[k] if k!='.' else BONE[2]
        return bone(f,x,y,w,h)
    m.C('skull','neck',(-2.5,T-4,-3.5),(5,7,7),skl,.1)
    for s in(1,-1):
        n='hornr' if s>0 else 'hornl'; m.G(n,'neck',(s*2,T+2,1),(-20,0,-s*34)); m.C(n,n,(s*2-1,T+2,0),(2,5 if not aw else 7,2),m.plate(BK,3,rivet=False)); m.C(n+'t',n,(s*2-.5,T+(7 if not aw else 9),.5),(1,3,1),glow(CY,2))
    # 뒤쪽 깃 모양 칼날
    def back(y,z):
        t=(z-2)/(10 if not aw else 15); 
        if 0<=t<1 and abs(y-(T+t*(5 if not aw else 9)))<(3.2)*(1-t)+.3: return lit(CY[3]) if y-(T+t*5)<-1*(1-t)*2 else cl(BK,3)
    shape(m,'neck','bc',back,(T-4,T+12),(2,18),1)
    # 사슬
    for i in range(5):
        n=f'ch{i}'; y=T-6-i*3; m.G(n,'root' if i==0 else f'ch{i-1}',(0,y,3.5)); m.C(n,n,(-.5 if i%2 else -1,y-3,3 if i%2 else 3.5),(1 if i%2 else 2,3,2 if i%2 else 1),m.plain(STEEL,3,.2),-.1); tr[n]=sway(4,7,0,i*.7)
    m.C('chg','ch4',(-1,T-24,3),(2,3,2),glow(CY,2),0)
    if aw:
        for i in range(5):  # 날 등의 푸른 불꽃 가시
            a=-.15-i*.27; y=oy+cos(a)*Ro; z=oz+sin(a)*Ro; n=f'fl{i}'; m.G(n,'neck',(0,y,z),(-math.degrees(-a)*1,0,0)); m.C(n,n,(-.5,y-1,z-1.5),(1,5-i%2*1,3),glow(CY,1)); m.C(n+'t',n,(-.5,y+4-i%2,z-.5),(1,3,1),glow(CY,3)); tr[n]={S:[[0,1,1,1],[.5,1,1.25,1],[1,1,.85,1],[1.5,1,1.2,1],[2,1,1,1]]}
        m.G('crown','neck',(0,T+4,0))
        for i,x in enumerate((-2,0,2)): m.C(f'cr{i}','crown',(x-.5,T+3,-3.8),(1,3+(x==0)*2,1),m.plain(GD,2.8,.2),.1)
    finish(m,4,tr)
def medusa(aw):
    m=item('medusa_shield'+('_25' if aw else ''),(0,0,-8)); g='root'; tr={}; RR=13 if aw else 11.5; q=int(RR+1)
    def disc(y,x):
        d=hyp(x,y); a=math.atan2(x,y)
        if d>RR: return None
        if d>RR-1.1: return GD[1] if y<0 else GD[3]
        if d>RR-3.2: return GD[3] if int((a+pi)*RR*.62)%3==0 else GD[2]   # 뇌문 띠
        if d>RR-4.2: return GD[0]
        k=(int((a+pi)*6+d*.55)+int(d/2))%2; return cl(SN,2.6+k*.9-(y<-4)*.6+(y>4)*.5)
    shape(m,g,'ds',disc,(-q,q),(-q,q),2,'z',0); shape(m,g,'rm',lambda y,x:(disc(y,x) if hyp(x,y)>RR-3.2 else None),(-q,q),(-q,q),2,'z',-1)
    m.C('strap',g,(-1,-4,1),(2,8,2),m.bar(LEATHER,2.4))
    for i in range(8):  # 테두리 장식 못
        a=i*pi/4+pi/8; x,y=sin(a)*(RR-1),cos(a)*(RR-1); m.C(f'st{i}',g,(round(x-1),round(y-1),-3),(2,2,1),m.gem(VI) if aw else m.plate(GD,3.2,rivet=False),.1,'st')
        if aw: m.G(f'sp{i}',g,(0,0,0),(0,0,-i*45)); m.C(f'sp{i}',f'sp{i}',(-1,RR-.5,-1),(2,3,2),m.plain(GD,2.8,.2),0,'sp'); m.C(f'sq{i}',f'sp{i}',(-.5,RR+2.5,-.5),(1,2,1),m.plain(GD,3.6,.2),0,'sq')
    # 메두사의 얼굴
    m.G('face',g,(0,0,-2)); K=rgb('#0a1410'); fc=m.plain(MS,2.8,.25)
    m.C('head','face',(-4,-6,-6),(8,11,5),m.on(fc,'north',["........","b.b..b.b",".bbbbbb.","bkkbbkkb","bkkbbkkb","........","...dd...","..d..d..",".kkkkkk.",".ktkktk.","..kkkk.."],dict(b=MS[1],k=K,d=MS[1],t=(244,241,228))),0)
    m.C('brow','face',(-4,1,-7),(8,1,2),m.plain(MS,1.6,.2),.1); m.C('nose','face',(-1,-3,-7),(2,4,1),m.plain(MS,3.6,.2)); m.C('chin','face',(-2,-7,-6),(4,2,4),m.plain(MS,2.2,.2))
    for s in(1,-1): m.C(f'fang{s}','face',(s*2-.5,-5,-6.8),(1,2,1),lambda f,x,y,w,h: BONE[4],-.1,'fg')
    m.G('eyes','face',(0,-1.5,-6)); 
    for s in(1,-1): m.C(f'eye{s}','eyes',(s*2-1,-1,-6.7),(2,2,1),lambda f,x,y,w,h: lit(VI[4] if (x+y)%2 else VI[3]),.1,'ey')
    m.G('lid','face',(0,1,-6)); 
    for s in(1,-1): m.C(f'lid{s}','lid',(s*2-1,-1,-7),(2,2,1),lambda f,x,y,w,h: MS[1] if y==1 else MS[3],.35,'ld')
    m.C('diadem','face',(-4,3,-6),(8,2,5),m.plate(GD,2.8,rivet=False),.35); m.C('dgem','face',(-1,3,-7),(2,2,1),m.gem(VI),.2)
    # 뱀 머리카락
    N=9 if aw else 7; sc=lambda f,x,y,w,h: cl(SN,3+SH[f]*.4+((x+y)%2)*.9)
    for i in range(N):
        a=(i-(N-1)/2)*(26 if aw else 31); b=f's{i}'; r=math.radians(a); x,y=sin(r)*4.5,cos(r)*3+3; m.G(b,'face',(x,y,-4),(18,0,-a)); L1=5 if aw else 4
        m.C(b+'a',b,(x-1,y-1,-5),(2,L1+1,2),sc,.25,'sa'); m.G(b+'2',b,(x,y+L1,-4),(34,0,24*(-1)**i)); m.C(b+'b',b+'2',(x-1,y+L1-.3,-5),(2,4,2),sc,.05,'sb')
        m.G(b+'3',b+'2',(x,y+L1+3.5,-4),(38,0,-30*(-1)**i)); m.C(b+'h',b+'3',(x-1.5,y+L1+3,-5.2),(3,3,2),lambda f,x,y,w,h: cl(SN,4.2 if (x+y)%2 else 3.2),.1,'sh'); 
        m.C(b+'e',b+'3',(x-1.5,y+L1+4.6,-5.5),(3,1,1),lambda f,x,y,w,h: (lit(rgb('#ffe23d')) if x!=1 else SN[2]) if f=='north' else None,.12,'se'); m.C(b+'t',b+'3',(x-.5,y+L1+5.8,-4.7),(1,2,1),lambda f,x,y,w,h: rgb('#e8384f') if f in('north','south') else None,-.1,'st2')
        for j,(k,am) in enumerate((('',7),('2',12),('3',12))): tr[b+k]=sway(3,am,2,i*1.3+j)
    shut={**tr,'lid':const(S,1,1,1),'eyes':const(S,.01,.01,.01)}; wide={}
    for k,v in tr.items(): wide[k]={R:[[t*.5,q[0]-14 if k[-1] not in'23' or len(k)==2 else q[0],q[1],q[2]*1.6] for t,*q in v[R]]}
    op=dict(length=3,tracks={**{k:v for k,v in tr.items()},'lid':{S:[[0,1,1,1],[.35,1,.02,1],[2.6,1,.02,1],[3,1,1,1]]},'eyes':{S:[[0,.01,.01,.01],[.1,1,.2,1],[.35,1.15,1.15,1.15],[2.6,1.15,1.15,1.15],[2.9,.01,.01,.01],[3,.01,.01,.01]]}})
    opened=dict(length=1.5,tracks={**wide,'lid':const(S,1,.02,1),'eyes':const(S,1.15,1.15,1.15)})
    finish(m,3,{**tr,'lid':const(S,1,.02,1),'eyes':const(S,1,1,1)} if aw else shut,dict(open=op,opened=opened))
def pan():
    m=item('pan_sickle',(0,22,-6)); tr={}; bark=ramp('2a1a10 4a2f1a 70492a 9a6c40 c49660')
    shape(m,'root','sf',lambda y,z: cl(bark,2.6-(z>0)*.9+m.n(.4)*.6) if abs(z-.8*sin(y*.4))<1.1 else None,(-9,9),(-3,3),2)
    for i,y in enumerate((-7,-2,3)): m.C(f'vn{i}','root',(-1.5,y,-1.5),(3,1,3),m.plain(LF,2.4,.4),.05,'vn'); m.G(f'lf{i}','root',(1,y,1),(0,30*i,-50)); m.C(f'lf{i}',f'lf{i}',(1,y,0),(3,1,2),m.plain(LF,3,.4),-.2,'lf')
    # 낫 날: 잎맥이 있는 초록 은빛 초승달
    ro,ri=12,10.2; oy,oz=18,-3
    def bl(y,z):
        a=hyp(y-oy,z-oz); b=hyp(y-oy-1.5,z-oz+4)
        if a>ro or b<ri or z<-13: return None
        ang=math.atan2(z-oz,y-oy)
        if ang<-1.9 and y<oy: return None
        e=b-ri
        return lit(LF[4]) if e<.9 else cl(ramp('2f6b48 5fa87a 9ad4a8 d2f2d6 f6fff4'),3.4-e*.35-(int(ang*9)%3==0)*1.1)
    shape(m,'root','bd',bl,(5,31),(-16,10),1)
    # 염소 뿔과 팬파이프
    for s in(1,-1):
        n=f'hn{s}'; m.G(n,'root',(s*1.5,8,1),(-30,0,-s*52)); m.C(n+'a',n,(s*1.5-1,8,0),(2,4,2),m.bar(BONE,2.6,2),.1,'ha'); m.G(n+'2',n,(s*1.5,12,1),(-46,0,s*20)); m.C(n+'b',n+'2',(s*1.5-1,11.5,0),(2,3,2),m.bar(BONE,3,2),-.15,'hb'); m.G(n+'3',n+'2',(s*1.5,14,1),(-50,0,s*10)); m.C(n+'c',n+'3',(s*1.5-.5,13.8,.5),(1,3,1),m.plain(BONE,3.6,.2),0,'hc')
    m.G('pipes','root',(0,5,3.5),(12,0,0)); reed=ramp('6b4a1a a87c30 d8b050 f4d888')
    for i in range(5): h=9-i; m.C(f'pp{i}','pipes',(-1,5-h/2-2+i*.5,2.5+i*2),(2,h,2),lambda f,x,y,w,h: reed[0] if f=='up' and 0 else cl(reed,2.6-(x%2)*.8-(y==1)*1+(f in('east','west'))*.3),0)
    m.C('band','pipes',(-1,4,2.5),(2,1,10),m.plain(ramp('5a1a1a 8f2c24 c44a34'),1.4,.2),.2); tr['pipes']=sway(3,4,0)
    finish(m,3,tr)
def persephone():
    m=item('persephone_staff',(0,33,0)); tr={}; vine=ramp('20381c 35602a 5a8f3c 86bc58 b8e08a')
    for k in(0,1):  # 두 줄기가 꼬여 올라간다
        prev=None
        for i in range(12):
            y=-20+i*3.6; a=i*.9+k*pi; x,z=cos(a)*1.1,sin(a)*1.1; m.C(f'v{k}_{i}','root',(round(x-1,2),y,round(z-1,2)),(2,4,2),m.plain(vine if k else ramp('3a2417 5f3d22 865a32 ad7f4c'),2.4,.4),0,f'v{k}{i%2}')
    for i,(y,a) in enumerate(((-12,20),(-3,150),(9,260),(16,60))): n=f'lf{i}'; m.G(n,'root',(0,y,0),(0,a,35)); m.C(n,n,(1,y,-1.5),(4,1,3),m.plain(vine,3.2,.4),-.2,'lf')
    # 꽃 고리와 가운데 큰 꽃
    m.G('ring','root',(0,31,0)); 
    for i in range(14):
        a=i*360/14; n=f'r{i}'; m.G(n,'ring',(0,31,0),(a,0,0)); m.C(n,n,(-1,37.5,-2),(2,2,4),m.plain(vine,2+(i%2),.4),0,f'rg{i%2}')
        if i%2==0 : c=[PK,ramp('8a5a10 e8a820 ffe066 fff8d0'),ramp('4a3aa0 7a6ae8 b0a4ff ece8ff')][i//2%3]; m.C(n+'f',n,(-1.5,38.6,-1.5),(3,2,3),lambda f,x,y,w,h,c=c: c[1] if f!='up' and y==1 else cl(c,2.4+(x+y)%2),.15); m.C(n+'c',n,(-.5,40.4,-.5),(1,1,1),lambda f,x,y,w,h: lit(rgb('#ffe066')),.1,'fc')
    m.G('bloom','root',(0,30,0),(-58,0,0)); m.C('heart','bloom',(-1.5,29,-1.5),(3,4,3),glow(ramp('e89a12 ffd92e fff7b0 ffffff'),1))
    for r_,(n0,tilt,L) in enumerate(((5,48,5),(5,82,6))):
        for i in range(n0):
            n=f'p{r_}{i}'; m.G(n,'bloom',(0,29,0),(tilt,i*72+r_*36,0)); 
            def pet(f,x,y,w,h,r_=r_): return None if h>2 and y==0 and x in(0,w-1) else (lit(PK[3]) if y<2 else cl(PK,2.6-r_*.7+(x in(1,2))*.6))
            m.C(n,n,(-2,29,-.5),(4,L,1),pet,0,f'pt{r_}'); tr[n]=sway(3,5,0,i)
    tr['ring']=sway(6,5,0)
    finish(m,6,tr)
def demeter():
    m=item('demeter_staff',(0,34,0)); tr={}
    m.C('shaft','root',(-1,-20,-1),(2,42,2),m.bar(GD,2.4,9)); m.C('foot','root',(-1.5,-22,-1.5),(3,3,3),m.plate(GD,2,rivet=False),.1)
    for y in(-8,7): m.C(f'rb{y}','root',(-1.5,y,-1.5),(3,2,3),m.plain(LF,2.4,.3),.1,'rb')
    m.C('knot','root',(-2,20,-2),(4,3,4),m.plain(ramp('6b2417 a8402a d8683c f0986a'),1.8,.3),.1)
    for s in(1,-1): n=f'bow{s}'; m.G(n,'root',(0,21,s*2),(s*-60,0,0)); m.C(n,n,(-1,20,s*2-(.5)),(2,6,1),m.plain(ramp('6b2417 a8402a d8683c f0986a'),2,.3),0,'bow')
    def ear(f,x,y,w,h): return lit(WT[4]) if y%3==0 and x==0 else cl(WT,2.6+((x+y)%2)*.8-(y%3==2)*.8)
    ks=[(0,0,16)]+[(16,a*60,14) for a in range(6)]+[(34,a*60+30,12) for a in range(6)]
    for i,(t,a,L) in enumerate(ks):
        n=f'e{i}'; m.G(n,'root',(0,21,0),(t,a,0)); m.C(n+'s',n,(-.5,22,-.5),(1,L-7,1),m.plain(WT,1.6,.3),0,f'es{L}'); m.C(n,n,(-1,14+L,-1),(2,8,2),ear,.15,'er'); m.C(n+'t',n,(-.5,22+L,-.5),(1,3,1),m.plain(WT,3.4,.2),0,'et'); tr[n]=sway(4,3,0,i)
    # 태양 고리
    m.G('sun','root',(0,33,0))
    for i in range(16): n=f'o{i}'; m.G(n,'sun',(0,33,0),(i*22.5,0,0)); m.C(n,n,(-.5,44,-2.2),(1,1,4),glow(WT,2),0,'on'); (i%4==0) and m.C(n+'r',n,(-.5,45.5,-.5),(1,3,1),glow(WT,3),0,'or')
    tr['sun']=spin(8,0); finish(m,8,tr)
def dionysus():
    m=item('dionysus_cup',(0,12,0),128,128); tr={}; p=m.plate(GD,2.7,rivet=False); B=lambda n,w,y,h,pt,i=0: m.C(n,'root',(-w/2,y,-w/2),(w,h,w),pt,i)
    B('foot',6,-6,1,p); B('foot2',4,-5,1,p); B('stem',2,-4,6,m.bar(GD,2.6,3),.1); B('knob',3,-2,2,m.gem(GR),.1); B('b0',6,2,2,p)
    def bowl(f,x,y,w,h):
        if f=='up': return None if 1<=x<w-1 and 1<=y<h-1 else GD[4]
        if y==0: return GD[4]
        if y==h-1: return GD[1]
        v=(x*3+y*2)%7
        return GR[3] if v==0 and 1<y<h-2 else LF[2] if v==1 and 1<y<h-2 else cl(GD,2.6-(x==w-1)*.8+(x==1)*.8-(y>h-3)*.6)
    B('bowl',10,4,8,bowl); m.G('wine','root',(0,10.6,0)); m.C('wine','wine',(-4,10,-4),(8,1,8),lambda f,x,y,w,h: lit(cl(WN,2.2+((x*2+y*3)%5==0)*1.5)) if f=='up' else None)
    for s in(1,-1): m.C(f'h{s}a','root',(-.5,9,s*7-1 if s>0 else -8+0),(1,1,2),p,.2,'h1'); m.C(f'h{s}b','root',(-.5,5,s*7.5-.5),(1,5,1),p,.2,'h2'); m.C(f'h{s}c','root',(-.5,4,s*6-1),(1,1,2),p,.2,'h3')
    m.G('grapes','root',(5,10,0),(0,0,-8))
    for i,(x,y,z) in enumerate(((0,0,-1.6),(0,0,1.6),(1.2,-.6,0),(0,-2.4,-1),(0,-2.4,1.2),(1.1,-3,0),(0,-4.8,0))): m.C(f'g{i}','grapes',(4.4+x,8+y,z-1),(2,2,2),lambda f,x,y,w,h: GR[4] if (x,y)==(0,0) else cl(GR,3-(y==1)*1.6-(x==1)*.5),.1,'gp')
    m.C('gl','grapes',(4.5,10.4,-2),(2,1,4),m.plain(LF,2.8,.4),.1); tr['grapes']=sway(3,6,2); tr['wine']={P:[[0,0,0,0],[1.5,0,.4,0],[3,0,0,0]]}
    finish(m,3,tr)
# ============================================================ 신들의 모루
def anvil():
    m=Model('gods_anvil',256,256); m.G('root',None,(0,0,0)); mb=m.plate(MB,2.8,GD,rivet=False)
    m.C('step1','root',(-16,0,-12),(32,3,24),m.plate(MB,2.2,rivet=False)); m.C('step2','root',(-13,3,-9),(26,3,18),mb)
    KEY=["kkkk.kkkk.","k..k.k..k.","k.kk.k.kk.","k....k...."]
    m.C('waist','root',(-7,6,-5),(14,6,10),m.plate(IR,2.4,GD))
    for sx in(1,-1):
        for sz in(1,-1): m.C(f'col{sx}{sz}','root',(sx*10.5-1.5,6,sz*6.5-1.5),(3,7,3),lambda f,x,y,w,h: GD[3] if y in(0,h-1) else MB[4 if x%2==0 else 1],0,'col')
    # 옆면에 신들의 문양이 새겨진 몸통
    SY=dict(bolt=["...yy",'..yy.','.yyyy','..yy.','.yy..'],skull=['.ccc.','ccccc','c.c.c','ccccc','.c.c.'],eye=['.ggg.','g...g','g.g.g','g...g','.ggg.'],flower=['.p.p.','ppyPp'.lower(),'.pyp.','..n..','.nn..'])
    pl=dict(y=lit(Z[2]),c=lit(CY[3]),g=lit(VI[2]),p=lit(PK[2]),n=lit(LF[3])); body=m.plate(IR,3,GD,rivet=False)
    def side(f,x,y,w,h):
        if f in('north','south'):
            for i,k in enumerate(('bolt','skull','eye','flower')):
                u=x-(2+i*7); v=y-1
                if 0<=u<5 and 0<=v<5 and SY[k][v][u]!='.': return pl[SY[k][v][u]]
        return body(f,x,y,w,h)
    def top(f,x,y,w,h):
        if f=='up':
            e=min(x,y,w-1-x,h-1-y); d=hyp(x-w/2+.5,(y-h/2+.5)*1.3)
            return GD[3] if e==0 else GD[1] if e==1 else lit(GD[3]) if 4<d<5 else IR[5 if (x+y)%5 else 4]
        return body(f,x,y,w,h)
    m.C('belly','root',(-14,12,-6),(28,7,12),side); m.C('top','root',(-15,19,-7),(30,3,14),top)
    m.C('horn1','root',(15,17,-4),(5,4,8),m.plate(IR,3.4,rivet=False)); m.C('horn2','root',(20,18,-2.5),(4,3,5),m.plate(IR,3.8,rivet=False)); m.C('horn3','root',(24,19,-1),(3,2,2),m.plain(GD,3,.2)); m.C('heel','root',(-19,18,-5),(4,4,10),m.plate(IR,3.2,GD,rivet=False))
    # 떠 있는 황금 망치. 앞쪽(-Z)에서 내려친다
    m.G('hammer','root',(12,34,0),(0,0,20)); m.C('hs','hammer',(11,31,-1),(16,2,2),m.bar(BL,2,2)); m.C('hk','hammer',(26,30.5,-1.5),(3,3,3),m.plate(GD,2.8,rivet=False)); m.C('hh','hammer',(3,26,-4),(9,12,8),m.plate(GD,2.8,rivet=False)); m.C('hh2','hammer',(3,24,-4),(9,3,8),m.plate(IR,4,rivet=False),.3); m.C('hh3','hammer',(3,37,-4),(9,3,8),m.plate(IR,4,rivet=False),.3); m.C('hb','hammer',(5,30,-4.6),(5,4,9),m.gem(Z),.05)
    # 둘레를 도는 별 조각 넷
    m.G('orbs','root',(0,30,0))
    for i,c in enumerate((Z,CY,VI,PK)): a=i*pi/2; x,z=sin(a)*24,cos(a)*24; n=f'orb{i}'; m.G(n,'orbs',(x,30,z),(0,0,45)); m.C(n,n,(x-1.5,28.5,z-1.5),(3,3,3),glow(c,2)); 
    hov={'orbs':spin(8,1),**{f'orb{i}':sway(4,2,1,i*1.6,ch=P) for i in range(4)}}
    def hits(ts,L):
        k=[[0,0,0,0]]; q=[[0,0,0,0]]
        for t in ts: k+= [[t-.28,6,12,0],[t-.2,6,13,0],[t,-7.5,-4,0],[t+.07,-7.5,-3,0]]; q+=[[t-.28,0,0,-38],[t-.2,0,0,-42],[t,0,0,-20],[t+.07,0,0,-16]]
        return {R:q+[[ts[-1]+.7,0,0,0],[L,0,0,0]],P:k+[[ts[-1]+.7,0,0,0],[L,0,0,0]]}
    m.anim=dict(idle=dict(length=8,tracks={**hov,'hammer':{**sway(4,1.6,1,0,ch=P)}}),strike=dict(length=8,tracks={**hov,'hammer':hits((1,1.8,2.8),8)}),once=dict(length=8,tracks={**hov,'hammer':hits((1.6,),8)}))
    m.anim['idle']['tracks']['hammer'][P]=[[i/2,0,round(1.6*sin(i*pi/4),2),0] for i in range(17)]; m.save(OUT)
def gate():
    m=Model('hades_gate',256,256); m.G('root',None,(0,0,0)); bk=m.plate(BK,2.8,rivet=False); bone=m.plain(BONE,3.2,.3)
    m.C('base','root',(-30,0,-7),(60,4,14),bk)
    for s in(1,-1):
        x=s*24; m.C(f'pil{s}','root',(x-5,4,-5),(10,50,10),lambda f,x,y,w,h: lit(CY[2]) if x==w//2 and f=='north' and y%8<5 else cl(BK,3-(y%8==7)*1.6-(x==w-1)*.8+m.n(.2)*.6),0,'pil'); m.C(f'cap{s}','root',(x-6,54,-6),(12,4,12),m.plate(BK,3.4,GD,rivet=False),0,'cap')
        m.C(f'sk{s}','root',(x-3.5,58,-3.5),(7,7,7),m.on(bone,'north',["bbbbbbb","bbbbbbb","kkkbkkk","kekbkek","kkbkbkk","bbbbbbb",".kbkbk."],dict(b=BONE[4],k=BONE[0],e=lit(CY[3]))),0,'sk')
        n='door'+('r' if s>0 else 'l'); m.G(n,'root',(s*19,4,0)); 
        def door(f,x,y,w,h,s=s):
            u=x if (s>0)==(f=='north') else w-1-x
            if f in('north','south'):
                if u in(0,w-1) or y in(0,h-1): return GD[1]
                if y in(14,32) : return BK[5]
                if w-7<u<w-2 and 20<y<26: return GD[3 if y<23 else 2]
                if hyp(u-9,y-7)<3.4 and hyp(u-9,y-7)>1.6: return lit(CY[2])
                return cl(BK,2.4-(u%5==0)*1.4+m.n(.2)*.5)
            return BK[2]
        m.C(n,n,(0 if s>0 else -19,4,-1.5),(19,48,3),door)
    m.C('lintel','root',(-19,52,-5),(38,8,10),m.plate(BK,3,GD)); m.C('big','root',(-6,54,-8),(12,11,8),m.on(bone,'north',["..bbbbbbbb..",".bbbbbbbbbb.","bbbbbbbbbbbb","bkkkbbbbkkkb","kkeekbbkeekk","kkeekbbkeekk","bkkkbkkbkkkb","bbbbbkkbbbbb",".bbbbbbbbbb.",".bkbkbbkbkb.",".bkbkbbkbkb."],dict(b=BONE[4],k=BONE[0],e=lit(CY[3]))))
    for s in(1,-1): m.G(f'hr{s}','root',(s*6,62,-4),(0,0,-s*50)); m.C(f'hr{s}',f'hr{s}',(s*6-1.5,62,-5.5),(3,10,3),m.bar(BONE,2.2,3),0,'hr'); m.G(f'hq{s}',f'hr{s}',(s*6,71,-4),(0,0,s*50)); m.C(f'hq{s}',f'hq{s}',(s*6-1,71,-5),(2,8,2),m.bar(BONE,3,3),0,'hq')
    m.C('void','root',(-19,4,1),(38,48,1),lambda f,x,y,w,h: lit(cl(CY,1.2+1.6*(hyp(x-w/2,(y-h/2)*.8)<9)+sin(math.atan2(y-h/2,x-w/2)*3+hyp(x-w/2,y-h/2)*.45)*1.1)))
    o=lambda a:{'doorr':{R:[[0,0,0,0],[.15,0,-6,0],[.7,0,-a,0],[1,0,-a,0]]},'doorl':{R:[[0,0,0,0],[.15,0,6,0],[.7,0,a,0],[1,0,a,0]]}}
    q=lambda a:{'doorr':const(R,0,-a,0),'doorl':const(R,0,a,0)}
    m.anim=dict(idle=dict(length=1,tracks=q(0)),open=dict(length=1,tracks=o(105)),opened=dict(length=1,tracks=q(105)),close=dict(length=1,tracks={'doorr':{R:[[0,0,-105,0],[.5,0,0,0],[1,0,0,0]]},'doorl':{R:[[0,0,105,0],[.5,0,0,0],[1,0,0,0]]}})); m.save(OUT)
# ============================================================ 도구를 드는 사람: 물건마다 자세가 다르다
IVORY=ramp('8a8478 b3ac9c d6d0c0 eeeadd ffffff')
BASE=dict(  # 뼈: 기본 각도
 zeus=dict(right_arm=(24,0,6),hand=(-72,0,0),left_arm=(-6,0,-5)), hades=dict(right_arm=(48,-14,0),hand=(-58,0,8),roll=(0,38,0),left_arm=(56,34,0),body=(0,-8,0),head=(0,8,0)),
 medusa=dict(left_arm=(40,46,0),off=(-40,-6,0),right_arm=(6,0,6),hand=(-60,0,0)), pan=dict(right_arm=(26,0,6),hand=(-60,0,0),left_arm=(-4,0,-5)),
 persephone=dict(right_arm=(40,-6,4),hand=(-42,0,0),left_arm=(-4,0,-5)),demeter=dict(right_arm=(40,-6,4),hand=(-42,0,0),left_arm=(-4,0,-5)),dionysus=dict(right_arm=(58,10,0),hand=(-58,-10,0),left_arm=(-4,0,-5)))
def hero(key):
    m=Model('hero_'+key,64,64); base=BASE[key]; HAIR=ramp('2a1a10 47301c 654628 84603a'); SKN=ramp('8a5a40 b98463 d8a27c edbd96 f8d2b0'); PN=ramp('3a2c24 54402f 725a42 947858')
    for n,p,pv in(('root',None,(0,0,0)),('body','root',(0,12,0)),('head','body',(0,24,0)),('right_arm','body',(6,22,0)),('left_arm','body',(-6,22,0)),('right_leg','root',(2,12,0)),('left_leg','root',(-2,12,0)),('hand','right_arm',(6,12.5,0)),('roll','hand',(6,12.5,0)),('off','left_arm',(-6,13,-1))): m.G(n,p,pv)
    sk=m.plain(SKN,2.4,.3); K=BONE[0]; ey=dict(k=K,w=BONE[4],b=rgb('#3b6fd0'),n=rgb('#b98463'),m=rgb('#8a4a3a'),g=GD[3],l=LF[2])
    hd=lambda f,x,y,w,h: cl(HAIR,2+m.n(.4)*.6) if f=='up' or y<(2 if f=='north' else 5) else sk(f,x,y,w,h)
    m.C('head','head',(-4,24,-4),(8,8,8),m.on(hd,'north',["........","........","........","........",".wb..bw.","...nn...","..mmmm..","........"],ey)); m.C('wreath','head',(-4,29,-4),(8,1,8),lambda f,x,y,w,h: None if f in('up','down') else GD[3 if x%2 else 2],.4)
    m.C('torso','body',(-4,12,-2),(8,12,4),m.cloth(IVORY,2.8,trim=GD,fold=.7)); m.C('sash','body',(-4,12,-2),(8,12,4),lambda f,x,y,w,h: cl(RED,2.4+(x%2)*.5) if (f=='north' and abs((w-1-x)-(11-y)*.62)<1.3) or (f=='south' and abs(x-(11-y)*.62)<1.3) else GD[2] if f not in('up','down') and y==9 else None,.25)
    for s,q in(('right',1),('left',-1)):
        m.C(s+'_arm',s+'_arm',(4 if q==1 else -8,12,-2),(4,12,4),lambda f,x,y,w,h: cl(IVORY,2.6) if y<3 and f!='down' else GD[2] if y in(3,9) and f!='down' else sk(f,x,y,w,h),0,'arm'); m.C(s+'_leg',s+'_leg',(0 if q==1 else -4,0,-2),(4,12,4),lambda f,x,y,w,h: cl(IVORY,2.4-(x%2)*.5) if y<4 else PN[1 if x%2 else 2] if y>8 or y%2==0 and y>5 else sk(f,x,y,w,h),0,'leg')
    def clip(L,**tr):
        T={}
        for b in set(base)|set(tr):
            v=tr.get(b); o=base.get(b,(0,0,0)); T[b]=v if isinstance(v,dict) else {R:[[k[0],*(o if len(k)==1 else k[1:])] for k in v]} if v else const(R,*o)
        if key=='dionysus': T['roll']={**T.get('roll',{}),S:[[0,.66,.66,.66],[L,.66,.66,.66]]}   # 잔은 손에 맞게 줄여 든다
        return dict(length=L,tracks=T)
    def add(b,L,a): o=base.get(b,(0,0,0)); return [(0,*o),(L/2,o[0]+a[0],o[1]+a[1],o[2]+a[2]),(L,*o)]
    legs=lambda L,a:dict(right_leg=[(0,a,0,0),(L/2,-a,0,0),(L,a,0,0)],left_leg=[(0,-a,0,0),(L/2,a,0,0),(L,-a,0,0)])
    A=m.anim; A['idle']=clip(2.4,right_arm=add('right_arm',2.4,(3,0,1)),left_arm=add('left_arm',2.4,(2,0,-1)),head=add('head',2.4,(2,0,0)))
    A['walk']=clip(.7,right_arm=add('right_arm',.7,(9,0,0)),left_arm=add('left_arm',.7,(-9 if base['left_arm'][0]>20 else 32,0,0)),**legs(.7,36))
    st=dict(right_leg=[(0,),(.2,-22,0,0),(9,-22,0,0)],left_leg=[(0,),(.2,18,0,0),(9,18,0,0)])
    if key=='zeus':
        A['swing']=clip(.8,right_arm=[(0,),(.22,150,0,-12),(.3,158,0,-12),(.42,34,0,18),(.58,26,0,18),(.8,)],hand=[(0,),(.22,-60,0,0),(.3,-50,0,0),(.42,-112,0,0),(.58,-112,0,0),(.8,)],body=[(0,0,0,0),(.28,8,-20,0),(.42,-14,18,0),(.58,-12,16,0),(.8,0,0,0)])
        A['swing2']=clip(.8,right_arm=[(0,),(.24,82,62,0),(.3,82,68,0),(.44,78,-62,0),(.6,72,-66,0),(.8,)],hand=[(0,),(.24,-160,0,0),(.44,-172,0,0),(.6,-165,0,0),(.8,)],roll=[(0,0,0,0),(.24,0,-90,0),(.6,0,-90,0),(.8,0,0,0)],body=[(0,0,0,0),(.3,0,30,0),(.44,-6,-28,0),(.6,-6,-28,0),(.8,0,0,0)])
        A['dash']=clip(2,right_arm=[(0,),(.5,-34,0,20),(.7,-40,0,20),(.8,100,0,0),(1.2,96,0,0),(1.7,),(2,)],hand=[(0,),(.5,-90,0,0),(.7,-90,0,0),(.8,-180,0,0),(1.2,-180,0,0),(1.7,),(2,)],body=[(0,0,0,0),(.5,-26,-12,0),(.8,-30,20,0),(1.2,-24,14,0),(1.7,0,0,0),(2,0,0,0)],head=[(0,0,0,0),(.5,22,10,0),(1.2,20,-10,0),(1.7,0,0,0),(2,0,0,0)],right_leg=[(0,0,0,0),(.5,-36,0,0),(.8,-50,0,0),(1.2,-40,0,0),(1.7,0,0,0),(2,0,0,0)],left_leg=[(0,0,0,0),(.5,30,0,0),(.8,46,0,0),(1.2,36,0,0),(1.7,0,0,0),(2,0,0,0)])
        A['raise']=clip(12,right_arm=[(0,),(.6,20,0,20),(1.1,172,0,-4),(9,172,0,-4),(9.6,),(12,)],hand=[(0,),(1.1,-172,0,0),(9,-172,0,0),(9.6,),(12,)],head=[(0,0,0,0),(1.1,24,0,0),(9,24,0,0),(9.6,0,0,0),(12,0,0,0)],left_arm=[(0,),(1.1,-20,0,-34),(9,-20,0,-34),(9.6,),(12,)])
    if key=='hades':
        A['swing']=clip(1.1,right_arm=[(0,),(.34,82,-78,0),(.42,84,-84,0),(.62,80,70,0),(.8,78,76,0),(1.1,)],hand=[(0,),(.34,-172,0,0),(.8,-172,0,0),(1.1,)],roll=[(0,0,38,0),(.34,0,88,0),(.8,0,88,0),(1.1,0,38,0)],left_arm=[(0,),(.4,80,-20,0),(.62,80,60,0),(.8,78,62,0),(1.1,)],body=[(0,0,-8,0),(.42,0,-42,0),(.62,-8,44,0),(.8,-8,46,0),(1.1,0,-8,0)],head=[(0,0,8,0),(.42,0,40,0),(.62,6,-36,0),(.8,6,-36,0),(1.1,0,8,0)],**{k:[(0,0,0,0),(.4,v,0,0),(.8,v,0,0),(1.1,0,0,0)] for k,v in(('right_leg',-20),('left_leg',22))})
        A['shoot']=clip(2,right_arm=[(0,),(.5,130,-20,0),(.7,136,-20,0),(.85,86,0,0),(1.4,84,0,0),(2,)],hand=[(0,),(.5,-120,0,0),(.85,-150,0,0),(1.4,-150,0,0),(2,)],left_arm=[(0,),(.5,60,30,0),(.85,96,6,0),(1.4,94,6,0),(2,)],body=[(0,0,-8,0),(.6,8,-14,0),(.85,-14,10,0),(1.4,-12,8,0),(2,0,-8,0)])
        A['plant']=clip(12,right_arm=[(0,),(.6,150,-10,0),(.85,154,-10,0),(1,62,-4,0),(11,60,-4,0),(12,)],hand=[(0,),(.6,-150,0,0),(1,-62,0,0),(11,-60,0,0),(12,)],left_arm=[(0,),(.6,140,20,0),(1,70,40,0),(1.8,150,0,-20),(3,150,0,-20),(3.6,56,34,0),(12,)],body=[(0,0,-8,0),(.7,10,-8,0),(1,-20,0,0),(1.6,-6,0,0),(12,0,-8,0)])
        A['endure']=clip(3,right_arm=[(0,),(.3,20,-10,10),(.8,20,-10,10),(1.3,168,0,0),(2.2,168,0,0),(3,)],hand=[(0,),(.8,-30,0,0),(1.3,-168,0,0),(2.2,-168,0,0),(3,)],body=[(0,0,-8,0),(.25,-22,0,0),(.8,-25,0,0),(1.3,8,0,0),(2.2,6,0,0),(3,0,-8,0)],head=[(0,0,8,0),(.25,-10,0,0),(.8,-12,0,0),(1.3,10,0,0),(3,0,8,0)],right_leg=[(0,0,0,0),(.3,-30,0,0),(.8,-30,0,0),(1.3,0,0,0),(3,0,0,0)],left_leg=[(0,0,0,0),(.3,30,0,0),(.8,30,0,0),(1.3,0,0,0),(3,0,0,0)])
    if key=='medusa':
        up=(78,16,0); of=(-78,-16,0); B0=dict(right_leg=[(0,-14,0,0),(9,-14,0,0)],left_leg=[(0,16,0,0),(9,16,0,0)])
        A['block']=clip(6,left_arm=[(0,),(.2,*up),(6,*up)],off=[(0,),(.2,*of),(6,*of)],body=[(0,0,0,0),(.2,-8,-10,0),(6,-8,-10,0)],head=[(0,0,0,0),(.2,6,8,0),(6,6,8,0)],right_leg=[(0,0,0,0),(.2,-14,0,0),(6,-14,0,0)],left_leg=[(0,0,0,0),(.2,16,0,0),(6,16,0,0)])
        A['hold']=clip(1.2,left_arm=[(0,*up),(.6,80,16,0),(1.2,*up)],off=[(0,*of),(.6,-80,-16,0),(1.2,*of)],body=[(0,-8,-10,0),(1.2,-8,-10,0)],head=[(0,6,8,0),(1.2,6,8,0)],**B0)
        A['swing']=clip(.8,left_arm=[(0,),(.24,40,-60,0),(.4,92,24,0),(.55,90,24,0),(.8,)],off=[(0,),(.24,-40,30,0),(.4,-92,-24,0),(.55,-90,-24,0),(.8,)],body=[(0,0,0,0),(.24,0,34,0),(.4,-14,-26,0),(.55,-12,-24,0),(.8,0,0,0)])
        A['slam']=clip(6,left_arm=[(0,*up),(.4,150,10,0),(.6,154,10,0),(.75,52,14,0),(4.6,52,14,0),(5.2,),(6,)],off=[(0,*of),(.4,-130,0,0),(.75,-34,-14,0),(4.6,-34,-14,0),(5.2,),(6,)],body=[(0,-8,-10,0),(.5,12,-6,0),(.75,-26,-6,0),(4.6,-24,-6,0),(5.2,0,0,0),(6,0,0,0)],head=[(0,6,8,0),(.75,22,6,0),(4.6,22,6,0),(5.2,0,0,0),(6,0,0,0)],right_leg=[(0,-14,0,0),(.75,-34,0,0),(4.6,-34,0,0),(5.2,0,0,0),(6,0,0,0)],left_leg=[(0,16,0,0),(.75,38,0,0),(4.6,38,0,0),(5.2,0,0,0),(6,0,0,0)])
    if key=='pan':
        A['swing']=clip(.8,right_arm=[(0,),(.24,82,-52,0),(.42,78,58,0),(.58,76,62,0),(.8,)],hand=[(0,),(.24,-165,0,0),(.58,-165,0,0),(.8,)],roll=[(0,0,0,0),(.24,0,88,0),(.58,0,88,0),(.8,0,0,0)],body=[(0,0,0,0),(.24,0,-26,0),(.42,-6,26,0),(.8,0,0,0)])
        A['cast']=clip(6,right_arm=[(0,),(.5,96,34,0),(1.5,100,36,0),(1.8,164,0,-6),(2.6,160,0,-6),(3.2,),(6,)],hand=[(0,),(.5,-120,0,0),(1.5,-124,0,0),(1.8,-164,0,0),(2.6,-160,0,0),(3.2,),(6,)],left_arm=[(0,),(.5,92,-30,0),(1.5,96,-32,0),(1.8,30,0,-60),(2.6,30,0,-60),(3.2,),(6,)],head=[(0,0,0,0),(.5,-10,0,0),(1.5,-6,0,0),(1.8,16,0,0),(3.2,0,0,0),(6,0,0,0)],body=[(0,0,0,0),(.8,0,0,4),(1.2,0,0,-4),(1.6,0,0,0),(6,0,0,0)])
    if key in('persephone','demeter'):
        A['swing']=clip(.8,right_arm=[(0,),(.24,120,-6,0),(.42,60,0,0),(.8,)],hand=[(0,),(.24,-100,0,0),(.42,-120,0,0),(.8,)],body=[(0,0,0,0),(.24,8,0,0),(.42,-12,0,0),(.8,0,0,0)])
        A['cast']=clip(8,right_arm=[(0,),(.6,128,-4,4),(.9,132,-4,4),(1.05,56,-4,4),(1.6,54,-4,4),(3.5,54,-4,4),(4.2,),(8,)],hand=[(0,),(.6,-130,0,0),(1.05,-56,0,0),(3.5,-54,0,0),(4.2,),(8,)],left_arm=[(0,),(.6,20,0,-40),(1.05,10,0,-30),(1.7,110,0,-50),(3.4,112,0,-52),(4.2,),(8,)],head=[(0,0,0,0),(.6,14,0,0),(1.05,-12,0,0),(1.8,12,0,0),(4.2,0,0,0),(8,0,0,0)],body=[(0,0,0,0),(.8,6,0,0),(1.05,-10,0,0),(1.8,0,0,0),(8,0,0,0)])
    if key=='dionysus':
        A['swing']=clip(.8,right_arm=[(0,),(.3,120,10,0),(.5,122,10,0),(.8,)],hand=[(0,),(.3,-120,-10,0),(.5,-122,-10,0),(.8,)])
        up=(136,4,0); A['cast']=clip(8,right_arm=[(0,),(.5,104,34,0),(.9,112,36,0),(1.6,114,36,0),(2,150,-14,0),(6.6,150,-14,0),(7.2,),(8,)],hand=[(0,),(.5,-96,0,0),(.9,-52,0,0),(1.6,-44,0,0),(2,-150,0,0),(6.6,-150,0,0),(7.2,),(8,)],head=[(0,0,0,0),(.9,24,0,0),(1.6,28,0,0),(2,6,0,0),(8,0,0,0)],left_arm=[(0,),(1.7,)]+[(2+i*.5,70,0,-70 if i%2 else -30) for i in range(9)]+[(7,),(8,)],body=[(0,0,0,0),(1.7,0,0,0)]+[(2+i*.5,0,0,9*(-1)**i) for i in range(9)]+[(7,0,0,0),(8,0,0,0)],right_leg=[(0,0,0,0),(1.8,0,0,0)]+[(2+i*.5,34*(i%2),0,0) for i in range(9)]+[(7,0,0,0),(8,0,0,0)],left_leg=[(0,0,0,0),(1.8,0,0,0)]+[(2+i*.5,34*((i+1)%2),0,0) for i in range(9)]+[(7,0,0,0),(8,0,0,0)])
    m.save(OUT)
# ============================================================ 가축
def walkleg(L,a): return {n:{R:[[0,s*a,0,0],[L/2,-s*a,0,0],[L,s*a,0,0]]} for n,s in(('right_leg',1),('left_leg',-1),('back_right',-1),('back_left',1))}
def beasts():
    K=BONE[0]
    def quad(name,body,bw,bh,bl,leg,legc,extra):
        m=Model('d_'+name,128,64); m.G('root',None,(0,0,0)); m.G('body','root',(0,leg,0)); m.G('head','body',(0,leg+bh-2,-bl/2)); m.C('body','body',(-bw/2,leg,-bl/2),(bw,bh,bl),body(m))
        for n,x,z in(('right_leg',1,-1),('left_leg',-1,-1),('back_right',1,1),('back_left',-1,1)): X=x*(bw/2-2);Zz=z*(bl/2-2.5); m.G(n,'root',(X,leg,Zz)); m.C(n,n,(X-1.5,0,Zz-1.5),(3,leg,3),legc(m),0,'leg')
        extra(m); m.anim=dict(idle=dict(length=2,tracks={'head':{R:[[0,0,0,0],[1,8,0,0],[2,0,0,0]]}}),walk=dict(length=.6,tracks=walkleg(.6,30))); m.save(OUT)
    BR=ramp('2a1a14 45301f 5f432c 7a5a3e 94765a'); W=ramp('a8a4a0 c8c5c0 e2dfda f4f2ee ffffff')
    def cow(m): 
        import random; r=random.Random(4); sp=[(r.uniform(0,18),r.uniform(0,11),r.uniform(1.5,3.4)) for _ in range(6)]; b=m.plain(BR,2,.3)
        return lambda f,x,y,w,h: cl(W,2.6) if any(hyp(x-a,y-c)<d for a,c,d in sp) else b(f,x,y,w,h)
    def cowh(m):
        m.C('head','head',(-4,16,-14),(8,8,6),m.on(m.plain(BR,2,.3),'north',["...ww...","...ww...","kw.ww.wk","...ww...","..pppp..","..pkkp..","..pppp..","........"],dict(w=W[3],k=K,p=rgb('#d8a8a0'))))
        for s in(1,-1): m.C(f'h{s}','head',(s*4.5-.5,22,-12),(1,3,1),m.plain(BONE,3,.2),.1,'h')
    quad('cow',cow,12,10,18,10,lambda m:m.plain(BR,1.8,.3),cowh)
    wool=lambda m:(lambda f,x,y,w,h: cl(W,2.6+((x//2+y//2)%2)*.8+SH[f]*.4+m.n(.3)*.4)); fc=ramp('8a7a6c b0a090 cfc0b0 e6dace')
    quad('sheep',wool,10,9,14,9,lambda m:m.plain(fc,1.8,.2),lambda m:(m.C('head','head',(-3,15,-13),(6,6,7),m.on(m.plain(fc,2.4,.2),'north',["......","......","kw..wk","......","..pp..","......"],dict(k=K,w=W[4],p=rgb('#d89a94')))),m.C('wool','head',(-3,18,-11.5),(6,4,6),wool(m),.6)))
    GT=ramp('9a948a c0bbb0 dedad0 f2efe8 ffffff')
    def goath(m):
        m.C('head','head',(-2.5,17,-13),(5,7,8),m.on(m.plain(GT,2.6,.2),'north',[".....",".....","k...k",".....",".ppp.",".kpk.","....."],dict(k=K,p=rgb('#c8a8a0'))),0); m.C('beard','head',(-1,12.5,-12),(2,5,1),m.plain(GT,1.6,.3))
        for s in(1,-1): m.G(f'hr{s}','head',(s*1.5,24,-7),(34,0,0)); m.C(f'hr{s}',f'hr{s}',(s*1.5-1,23,-8),(2,6,2),m.bar(BONE,1.6,3),0,'hr'); m.C(f'er{s}','head',(s*3.5-1,20,-7),(2,1,2),m.plain(GT,1.8,.2),0,'er')
    quad('goat',lambda m:m.plain(GT,2.6,.3),8,10,14,9,lambda m:m.plain(GT,1.8,.3),goath)
    m=Model('d_chicken',64,64); m.G('root',None,(0,0,0)); m.G('body','root',(0,5,0)); m.G('head','body',(0,10,-3)); w=m.plain(W,2.8,.2); y=m.plain(GD,2.6,.1); m.C('body','body',(-3,5,-4),(6,6,8),w); m.C('head','head',(-2,9,-6),(4,6,3),m.on(w,'north',["....","k..k"],dict(k=K))); m.C('beak','head',(-2,11,-8),(4,2,2),y); m.C('wat','head',(-1,9,-7),(2,2,1),m.plain(RED,3,.1))
    for s,q in(('right',1),('left',-1)): m.G(s+'_leg','root',(q*1.5,5,0)); m.C(s+'_leg',s+'_leg',(q*1.5-.5,0,-.5),(1,5,1),y,0,'leg'); m.G(s+'_wing','body',(q*3,10,0)); m.C(s+'_wing',s+'_wing',(3 if q==1 else -4,6,-3),(1,4,6),w,0,'wing')
    m.anim=dict(idle=dict(length=1,tracks={'head':{R:[[0,0,0,0],[.5,12,0,0],[1,0,0,0]]}}),walk=dict(length=.4,tracks={**walkleg(.4,34),'right_wing':{R:[[0,0,0,0],[.2,0,0,50],[.4,0,0,0]]},'left_wing':{R:[[0,0,0,0],[.2,0,0,-50],[.4,0,0,0]]}})); 
    for a in m.anim.values(): a['tracks']={k:v for k,v in a['tracks'].items() if 'back' not in k}
    m.save(OUT)
if __name__=='__main__':
    for a in(0,1): zeus(a); hades(a); medusa(a)
    pan(); persephone(); demeter(); dionysus(); anvil(); gate(); beasts()
    for k in BASE: hero(k)
