"""자라는 뱀 4단계와 석화 시험용 몹 4종. 실행: python3 grow.py <결과 폴더>
32칸 = 1블록 (게임에서는 0.5배로 그린다). 뱀은 가운데(root)에서 앞으로 목 n1.., 뒤로 꼬리 t1.. 이 이어진다."""
from gorgon import *
rad=math.pi/180; sin=lambda d:math.sin(d*rad); cos=lambda d:math.cos(d*rad)
LM=ramp('2a4a10 4a7a1c 78b02c a8dc48 d4f47c f2ffc0'); EM=ramp('07150c 0f2c18 1b5230 2f8048 58b060 a4dc84'); TL=ramp('061216 0c2628 123f3c 1a6150 2f9068 6cc890 c4f4b8')
RK=ramp('1c2426 30383a 4a5250 666e68 868d82 a8ada0 cfd2c2'); YE=ramp('8a5a08 e8a818 ffe04a fffbd0'); CRK=ramp('5a8a1c a8e03c e8ff8a')
ZS=ramp('1c3320 2f5232 477347 639258 86b070'); TE=ramp('0c2c34 14464e 1f646a 2f8284 4ca09a'); JN=ramp('14183a 222a5c 34407e 4c5a9c'); CR=ramp('123a14 1f5c20 35862f 58ac48 8ccc74 c0e8a8'); SP=ramp('0c0a0c 1a1518 2a2226 3c3234 544648'); BN=ramp('3a3a38 6c6c66 9a9a92 c0c0b6 deded4 f4f4ec')
fr=lambda f,x,w: x if f=='west' else w-1-x      # 옆면에서 앞쪽부터 센 칸
along=lambda f,x,y,w,h: h-1-y if f in('up','down') else fr(f,x,w)
def belly(f,x,y,w,h,p=3): return cl(BE,3-(y%p==p-1)*1.5-(x in(0,w-1))*.6)

# ---------------------------------------------------------------- 뼈 사슬의 각도: 마디마다 절대 방향(좌우, 위아래)을 적으면 부모 기준 각도로 바꾼다
fm=lambda y,p: ry(y*rad)@rx(p*rad)
def euler(R,prev):
    y=-math.asin(max(-1,min(1,R[2,0]))); a=[math.atan2(R[2,1],R[2,2]),y,math.atan2(R[1,0],R[0,0])]; b=[a[0]+math.pi,math.pi-y,a[2]+math.pi]; best=None
    for c in(a,b):
        c=[v/rad for v in c]; c=[near(v,q) for v,q in zip(c,prev)]; e=sum(abs(v-q) for v,q in zip(c,prev))
        if best is None or e<best[0]: best=(e,c)
    return best[1]
class Snake(Model):
    def chain(s,L,H,neck,tail,paint,over=1):
        """neck, tail: 마디마다 (너비, 높이). paint(i, 앞쪽인가) -> 재질"""
        s.L,s.H,s.nn,s.nt=L,H,len(neck),len(tail); s.G('root',None,(0,H,0)); par='root'
        for i,(w,h) in enumerate(neck,1): n='n%d'%i; s.G(n,par,(0,H,-L*(i-1))); par=n; s.C(n,n,(-w/2,0,-L*i-over),(w,h,int(L+over*2)),paint(i,1),.12*(i%2),share='n%d'%(i%2))
        s.G('head',par,(0,H,-L*len(neck))); par='root'
        for i,(w,h) in enumerate(tail,1): n='t%d'%i; s.G(n,par,(0,H,L*(i-1))); par=n; s.C(n,n,(-w/2,0,L*(i-1)-over),(w,h,int(L+over*2)),paint(i,0),.12*(i%2)+.05,share='t%d'%(i%2))
    def bake(s,name,T,f,step=.05,**extra):
        """f(t) -> dict(neck=[(yaw,pitch)], head=(yaw,pitch), tail=[(yaw,pitch)], root=(x,y,z), roll=각도)"""
        n=max(1,round(T/step)); tr={}; prev={}
        def put(b,ch,t,v,nd=2): tr.setdefault(b,{}).setdefault(ch,[]).append([round(t,3),*[round(float(q),nd) for q in v]])
        for q in range(n+1):
            t=T*q/n; d=f(t); put('root',P,t,d.get('root',(0,0,0)))
            for names,dirs in((['n%d'%i for i in range(1,s.nn+1)]+['head'],list(d['neck'])+[d['head']]),(['t%d'%i for i in range(1,s.nt+1)],d['tail'])):
                R0=np.eye(3)
                for b,(y,p) in zip(names,dirs): R1=fm(y,p); prev[b]=euler(R0.T@R1,prev.get(b,[0,0,0])); put(b,R,t,prev[b]); R0=R1
        for b,c in extra.items(): tr.setdefault(b,{}).update(c)
        s.anim[name]=dict(length=T,tracks=tr)
    def follow(s,path,s0,plane=False):
        """몸이 길 path(s)를 그대로 따라간다. plane이면 앞뒤로 넘어가는 활꼴"""
        def d(a,b):
            v=np.array(path(b))-np.array(path(a)); v=v/np.linalg.norm(v)
            return (0,math.atan2(v[1],-v[2])/rad) if plane else (math.atan2(-v[0],-v[2])/rad,math.asin(v[1])/rad)
        p=np.array(path(s0)); nk=[d(s0+(i-1)*s.L,s0+i*s.L) for i in range(1,s.nn+1)]
        return dict(root=(p[0],p[1]-s.H,p[2]),neck=nk,head=d(s0+s.nn*s.L,s0+s.nn*s.L+s.L),tail=[d(s0-j*s.L,s0-(j-1)*s.L) for j in range(1,s.nt+1)])
sm=smooth
def mixl(a,b,k): return [tuple(p+(q-p)*k for p,q in zip(u,v)) for u,v in zip(a,b)]
def mixp(a,b,k): return dict(root=mixl([a.get('root',(0,0,0))],[b.get('root',(0,0,0))],k)[0],neck=mixl(a['neck'],b['neck'],k),head=mixl([a['head']],[b['head']],k)[0],tail=mixl(a['tail'],b['tail'],k))
H=lambda *k:{S:keys(*k)}
def tong(T,*at):
    k=[(0,1,1,.01)]
    for a in at: k+=[(a,1,1,.01),(a+.08,1,1,1),(a+.2,1,1,.5),(a+.3,1,1,1),(a+.42,1,1,.01)]
    return H(*k,(T,1,1,.01))
JAW=lambda *k:{R:keys(*[(t,-a,0,0) for t,a in k])}
def crawl(s,T,amp,wave=48,up=8,sway=.8):
    """기어가기: 파도가 머리에서 꼬리로 흐른다"""
    def f(t):
        a=lambda q:amp*math.sin(2*math.pi*t/T+q*wave*rad); nn=s.nn
        nk=[(a(-(i))*(1-.35*i/nn),up*(i==1)+up*.6*(i==2)) for i in range(1,nn+1)]
        return dict(neck=nk,head=(a(-nn)*.15,-2),tail=[(a(j),0) for j in range(1,s.nt+1)],root=(-sway*s.L*.35*math.cos(2*math.pi*t/T),0,0))
    return f
def rear(s,pit,hp,coil,sway=6,T=3,rise=3):
    """고개를 든 자세. pit: 목 마디의 기울기, coil: 꼬리 마디의 좌우 각도"""
    def f(t):
        w=math.sin(2*math.pi*t/T); v=math.cos(2*math.pi*t/T)
        return dict(neck=[(sway*w*i/s.nn,p+rise*v*(i/s.nn)) for i,p in enumerate(pit,1)],head=(sway*.4*w,hp),tail=[(c+2.5*math.sin(2*math.pi*t/T-j*.7),0) for j,c in enumerate(coil)])
    return f

# ================================================================ 1. 새끼 뱀: 작고 연두색, 큰 눈
def baby():
    m=Snake('snake_1_baby',64,64,seed=3)
    def body(i,front):
        def p(f,x,y,w,h):
            if f=='down': return belly(f,x,y,w,h,2)
            if f=='up': return cl(LM,2 if (y+x)%4==0 and 0<x<w-1 else 3.9+m.n(.2)*.4)
            return BE[3] if y==h-1 else cl(LM,3+(along(f,x,y,w,h)%3==0)*.8)
        return p
    m.chain(4,2,[(4,3),(4,3),(3,3)],[(4,3),(4,3),(4,3),(3,2),(2,2),(1,1)],body,.5)
    def head(f,x,y,w,h):
        if f=='down': return BE[3]
        if f in('east','west'):
            a=fr(f,x,w)
            if y in(1,2) and a in(1,2): return lit(YE[3]) if(y,a)==(1,1) else K if a==1 else lit(YE[1])
            return cl(BE,3) if y==h-1 else cl(LM,3.6)
        if f=='north': return K if y==2 and x in(1,w-2) else BE[3] if y==h-1 else cl(LM,3.8)
        return cl(LM,4.6 if (x-w/2+.5)**2+(y-3)**2<2.4 else 3.6)
    z=-12; m.C('head','head',(-3,.6,z-6),(6,4,7),head)
    m.G('jaw','head',(0,.8,z)); m.C('jaw','jaw',(-2.5,-.2,z-5.6),(5,1,6),jawp); m.G('tongue','jaw',(0,.6,z-5)); m.C('tongue','tongue',(-1,.9,z-9),(2,0,4),lambda f,x,y,w,h:rgb('#ff4a60') if f in('up','down') and (y>1 or x==y%2) else None)
    for s in(-1,1): m.C('fang%d'%(s+1),'head',(s*1.5-.5,-.2,z-5.7),(1,1,1),m.plain(BONE,4.4,0),0,share='fang')
    co=[30,-30,-46,20,60,30]; up=[62,52,20]; I=rear(m,up,-8,co,9,2,4); m.bake('idle',2,I,.1,tongue=tong(2,.5,1.3),jaw=JAW((0,0),(2,0)))
    m.bake('walk',.6,crawl(m,.6,40,60),.05,tongue=tong(.6,.1),jaw=JAW((0,0),(.6,0)))
    def bite(t):
        a,b,c=sm(0,.22,t),sm(.24,.32,t),sm(.5,.9,t); q=I(0); back=dict(q,neck=[(0,80),(0,70),(0,10)],head=(0,10),root=(0,0,2)); go=dict(q,neck=[(0,24),(0,8),(0,0)],head=(0,2),root=(0,2+3*(1-c),-8)); return mixp(mixp(mixp(q,back,a),go,b),q,c)
    m.bake('bite',.9,bite,.04,jaw=JAW((0,0),(.22,48),(.32,54),(.38,0),(.9,0)),tongue=H((0,1,1,.01),(.9,1,1,.01))); m.save(OUT)

# ================================================================ 2. 독사: 등에 번개 무늬, 세모난 머리. 점프한다
def viper():
    m=Snake('snake_2_viper',128,128,seed=4)
    def body(i,front):
        def p(f,x,y,w,h):
            if f=='down': return belly(f,x,y,w,h)
            l=along(f,x,y,w,h)
            if f=='up':
                z=abs(((l+4)%8)-4)-2; c=abs(x-w/2+.5-z*.7)
                return cl(EM,.4) if c<1.2 else lit(LM[4]) if c<2 and l%4==1 else cl(EM,3.6+m.n(.2)*.4)
            if y==h-1: return cl(BE,2.4)
            return cl(EM,.6) if abs((l%8)-4)<(y-1)*.8 else cl(EM,3-(y==0)*.4+((l+y)%2)*.7)
        return p
    m.chain(8,3,[(7,6),(7,6),(6,5)],[(7,6),(7,6),(7,6),(7,5),(6,5),(5,4),(4,3),(2,2)],body)
    def head(f,x,y,w,h):
        if f=='down': return BE[2]
        if f in('east','west'):
            a=fr(f,x,w)
            if y in(1,2) and a in(1,2,3): return K if a==2 else lit(YE[2 if y==1 else 1])
            if y==0 and a<6: return EM[0]
            if y==h-1: return BE[3]
            return cl(EM,.8) if y==3 and a>3 else cl(EM,3.4+((a+y)%3==0)*.7)
        if f=='up':
            c=abs(x-w/2+.5); return cl(EM,.6) if abs(c-(h-1-y)*.35)<.8 else cl(EM,4+((x+y)%3==0)*.6)
        return cl(EM,3)
    z=-24; m.C('head','head',(-5,.6,z-10),(10,6,9),head); m.C('back','head',(-6,1,z-4),(12,4,4),m.plain(EM,3),0); m.C('snout','head',(-3.5,.6,z-14),(7,4,5),snout_of(EM),0)
    for s in(-1,1): m.C('brow%d'%(s+1),'head',(s*4.2-1,6,z-9),(2,2,4),m.plain(EM,1.4),.1,share='brow'); m.C('fang%d'%(s+1),'head',(s*2.4-.5,-1.8,z-13.4),(1,3,1),m.plain(BONE,4.4,0),.1,share='fang')
    m.G('jaw','head',(0,1,z)); m.C('jaw','jaw',(-4,-.8,z-12.6),(8,2,12),jawp); m.G('tongue','jaw',(0,1,z-12)); m.C('tongue','tongue',(-1,1.3,z-19),(2,0,8),lambda f,x,y,w,h:rgb('#ff4a60') if f in('up','down') and (y>2 or x==y%2) else None)
    co=[34,-20,-62,-40,20,66,60,30]; up=[66,58,10]; I=rear(m,up,-6,co,8,2.6,4); m.bake('idle',2.6,I,.1,tongue=tong(2.6,.6,1.7),jaw=JAW((0,0),(2.6,0)))
    m.bake('walk',.8,crawl(m,.8,40,52),.05,tongue=tong(.8,.2),jaw=JAW((0,0),(.8,0)))
    # 점프: 용수철처럼 움츠렸다가 활처럼 날아가 물고, 땅에 떨어져 미끄러진다
    T=2.6; D=104
    def leap(t):
        q=I(0); tight=dict(neck=[(0,74),(0,96),(0,30)],head=(0,4),tail=[(70,0),(-78,0),(76,0),(-80,0),(70,0),(-70,0),(60,0),(30,0)],root=(0,0,10)); u=(t-.62)/.5; v=max(0,min(1,u)); y=4*46*v*(1-v); slope=math.atan2(46*4*(1-2*v),D)/rad*.9
        fly=dict(neck=[(0,slope+6),(0,slope),(0,slope-6)],head=(0,slope*.3+4),tail=[(10*math.sin(j*1.3+t*16),slope+5*j*(1-v)*.6-j*2.4*v) for j in range(1,9)],root=(0,y,10-D*v))
        land=dict(neck=[(6,10),(-6,-4),(0,0)],head=(0,2),tail=[(22*math.sin(j*1.1+t*7),0) for j in range(1,9)],root=(0,0,-D+6-6*sm(1.12,1.4,t))); end=dict(q,root=(0,0,-D))
        if t<.62: return mixp(q,tight,sm(0,.45,t))
        if t<1.12: return mixp(tight,fly,sm(.62,.7,t)) if t<.7 else fly
        return mixp(mixp(fly,land,sm(1.12,1.24,t)),end,sm(1.6,2.2,t))
    m.bake('jump',T,leap,.04,jaw=JAW((0,0),(.5,20),(.7,62),(1.1,64),(1.18,2),(T,0)),tongue=H((0,1,1,.01),(T,1,1,.01))); m.save(OUT)
def snout_of(rp): return lambda f,x,y,w,h: K if f=='north' and y==1 and x in(1,w-2) else BE[3] if f!='up' and y==h-1 else cl(rp,4 if f=='up' else 3.2)

# ================================================================ 3. 코브라: 펼친 목, 금빛 띠. 독을 뱉고 몸으로 감는다
def cobra():
    m=Snake('snake_3_cobra',256,256,seed=5); sc=scales(m,3)
    def body(i,front):
        def p(f,x,y,w,h):
            l=along(f,x,y,w,h)
            if f=='down': return belly(f,x,y,w,h,4)
            if i%2==0 and l in(5,6,7): return cl(GD,2.6-(l==7)*1.2+(l==5)*.6)
            if i%2==0 and l in(4,8): return TL[0]
            if f!='up' and y>=h-2: return cl(BE,2.6-(l%4==3)*1.2)
            return sc(f,x,y,w,h)
        return p
    L=12; m.chain(L,5,[(12,11),(11,10),(10,10),(9,9),(9,8)],[(12,11),(12,11),(12,10),(11,10),(10,9),(9,8),(7,7),(5,5),(3,3)],body,1.5)
    def hood(f,x,y,w,h):
        if f not in('up','down'): return None
        if f=='up': y=h-1-y                          # y=0이 머리 쪽
        else: y=y
        c=abs(x+.5-w/2); t=(y+.5)/h; hw=(w/2)*min(1,math.sin(math.pi*min(1,.16+.84*t**.8))**.55); 
        if c>hw: return None
        if hw-c<1.2: return GD[1]
        if hw-c<2.4: return TL[0]
        if f=='down':
            if c<5: return cl(BE,3.3-(y%4==3)*1.6)
            return cl(WI,2.6+(int(c+y*.7)%4==0)*1.1)
        d=math.hypot((c-9),(y-h*.42)*1.0); return lit(RY[3]) if d<1.3 else lit(RY[1]) if d<2.6 else K if d<4 else cl(GD,2.4) if d<5.4 else cl(TL,2.6+((x//2+y//2)%3==0)*1)
    m.G('hood','n4',(0,5,-42)); m.C('hood','hood',(-21,4.6,-62),(42,0,34),hood)
    def head(f,x,y,w,h):
        if f=='down': return BE[2]
        if f in('east','west'):
            a=fr(f,x,w)
            if y in(2,3,4) and a in(3,4,5,6): return K if a==4 and y>2 else lit(RY[3 if y==2 else 2 if y==3 else 1])
            if y in(1,) and a<9: return GD[2]
            if y>=h-2: return cl(BE,2.6+(a%3==0)*.6)
            return cl(TL,3.6+((a//2+y//2)%2)*.8)
        if f=='up': c=abs(x-w/2+.5); return cl(GD,2.8) if c<1 or abs(c-(h-1-y)*.45)<.7 else cl(TL,3.7+((x+y)%4==0)*.8)
        return cl(TL,3.2)
    z=-60; m.C('head','head',(-7,1,z-14),(14,9,15),head); m.C('snout','head',(-5,1.2,z-20),(10,6,7),snout_of(TL),0)
    for s in(-1,1): m.C('brow%d'%(s+1),'head',(s*6-1.5,9,z-13),(3,2,8),m.plate(GD,2.6,rivet=False),0,share='brow'); m.C('fang%d'%(s+1),'head',(s*3.4-1,-3.4,z-19.4),(2,5,2),m.plain(BONE,4.4,0),-.2,share='fang')
    m.G('jaw','head',(0,1.6,z)); m.C('jaw','jaw',(-5.5,-1.4,z-18.5),(11,3,18),jawp); m.G('tongue','jaw',(0,1.6,z-17)); m.C('tongue','tongue',(-1.5,1.9,z-29),(3,0,13),lambda f,x,y,w,h:rgb('#ff4a60') if f in('up','down') and (y>4 or x!=1) else None)
    co=[62,104,146,184,218,250,278,300,316]; up=[74,86,88,82,70]; I=rear(m,up,-6,co,7,3,3); hd=H((0,1,1,1),(1.5,1.08,1,1),(3,1,1,1))
    m.bake('idle',3,I,.1,tongue=tong(3,.7,2.1),jaw=JAW((0,0),(3,0)),hood=hd)
    m.bake('walk',1,crawl(m,1,38,44,14),.05,tongue=tong(1,.3),jaw=JAW((0,0),(1,0)),hood=H((0,.3,1,1),(1,.3,1,1)))
    def spit(t):
        q=I(0); a,b,c=sm(0,.6,t),sm(.66,.78,t),sm(1.3,2,t); w=1.6*math.sin(t*50)*(.3<t<.66); back=dict(q,neck=[(w,84),(w,104),(0,112),(0,100),(0,84)],head=(0,22),root=(0,0,3)); go=dict(q,neck=[(0,62),(0,64),(0,58),(0,48),(0,34)],head=(0,2),root=(0,0,-6)); return mixp(mixp(mixp(q,back,a),go,b),q,c)
    m.bake('spit',2.4,spit,.05,jaw=JAW((0,0),(.5,14),(.7,58),(1.2,54),(1.5,0),(2.4,0)),tongue=H((0,1,1,.01),(2.4,1,1,.01)),hood=H((0,1,1,1),(.6,1.3,1,1),(.8,1.15,1,1),(2.4,1,1,1)))
    # 감기: 바닥에서 나선을 그리며 사람을 타고 오른다. 길의 가운데가 사람
    r=19; TURN=2*math.pi*r
    def helix(sq):
        def g(q):
            if q<0: return (r*sq+(1-1)*0, 5, -q)                 # 들어오는 길: 뒤에서 곧게
            a=q/r; return (r*sq*math.cos(a),5+q/TURN*13,-r*sq*math.sin(a))
        return g
    def coil(t):
        k=sm(0,1.5,t); q=-90+272*k+3*math.sin(t*5)*(t>1.5); d=m.follow(helix(1-.06*max(0,math.sin((t-1.5)*4))*(t>1.5)),q-60*0); y=d['neck'][4][0]; d['neck'][3]=(d['neck'][3][0],4+22*k); d['neck'][4]=(y,4+54*k); d['head']=(y+34*k,-4+6*math.sin(t*3)); return d
    m.bake('coil',4,coil,.05,jaw=JAW((0,0),(1.4,0),(1.8,34),(3.6,34),(4,0)),tongue=tong(4,2,2.8),hood=H((0,.3,1,1),(4,.3,1,1))); m.save(OUT)

# ================================================================ 4. 거대 뱀: 돌 비늘과 뿔, 노란 눈. 돌 땅을 파고들어 솟구친다
def giant():
    m=Snake('snake_4_giant',512,256,seed=6); L=22
    def slab(seed,moss=1):
        r=random.Random(seed); g=[[r.random() for _ in range(40)] for _ in range(40)]
        def p(f,x,y,w,h):
            if f=='down': return cl(BE,1.6-(y%5==4)*1.2+(y%5==0)*.6) if 2<x<w-3 else cl(TL,2)
            row=y//6; o=(row%2)*4; q=(x+o)%8; j=y%6; v=g[row%40][((x+o)//8+OFF[f]*3)%40]
            if j==5 or q==7: return lit(CRK[1+(x+y)%2]) if v<.13 else cl(TL,1.2+(j==5)*.3)
            if moss and f!='down' and v>.76-(f=='up')*.16 and r.random()<.85: return cl(MO,1.2+(j<2)*.9+r.random()*.6)
            return cl(RK,2.6+v*1.5+SH[f]*.4+(j==0)*1.1+(q==0)*.5-(j==4)*.9-(q==6)*.6+m.n(.12)*.4)
        return p
    paints=[slab(11),slab(12)]
    m.chain(L,11,[(24,22),(24,22),(23,21),(22,20),(21,19),(20,18)],[(24,22),(25,23),(25,23),(25,22),(24,21),(22,20),(20,18),(17,15),(14,12),(10,9),(7,6)],lambda i,front:paints[i%2],3)
    ridge=m.plate(RK,4,rivet=False)
    for b,i,h,sg in[('n%d'%i,i,22-max(0,i-2),-1) for i in range(1,7)]+[('t%d'%i,i,[22,23,23,22,21,20,18,15][i-1],1) for i in range(1,9)]:
        z=(-L*i if sg<0 else L*(i-1)); k=.7+.3*sin(i*40) if sg<0 else max(.35,1-i*.08); a=round(3+5*k); m.C('spine_'+b,b,(-2,h-1,z+3),(4,a,16),ridge,0,share='sp'); m.C('spineb_'+b,b,(-1.5,h-2+a,z+9),(3,round(3+5*k),10),ridge,0,share='sq'); m.C('spinec_'+b,b,(-1,h-4+a+round(3+5*k),z+15),(2,round(2+4*k),6),m.plate(RK,5,rivet=False),0,share='sr')
    def head(f,x,y,w,h):
        if f in('east','west'):
            a=fr(f,x,w)
            if 5<=y<=9 and 7<=a<=13:
                if y in(5,9) and a in(7,13): return K
                return K if a==10 else lit(cl(YE,3.2-abs(a-10)*.55-(y-5)*.12))
            if 4<=y<=10 and 6<=a<=14: return K
            if y>=h-3: return cl(BE,1.8+(a%4==0)*.8-(y==h-1)*.6)
        return hs(f,x,y,w,h)
    def hs(f,x,y,w,h):          # 머리는 큰 돌판: 가운데 등줄과 이끼
        c=abs(x-w/2+.5)
        if f=='up': return lit(CRK[1]) if 5<c<6 and 3<y<h-3 and y%7<4 else cl(MO,1.4+m.n(.5)) if (x*7+y*3)//11%5==0 and y<h-6 else cl(RK,4.4-(c>w/2-2)*1.4-((y+int(c))%8==0)*1.6+m.n(.2)*.5)
        if f=='down': return cl(BE,1.8-(y%5==4))
        return cl(RK,3.6+SH[f]*.4+(y==0)-(y>h-3)*1.4-((x+y//5*6)%12==0)*1.7-(y%5==4)*.8+m.n(.2)*.5)
    z=-L*6; m.C('head','head',(-17,1,z-28),(34,19,30),head); m.C('snout','head',(-13,1.5,z-42),(26,13,15),lambda f,x,y,w,h: K if f=='north' and y in(3,4) and x in(4,5,w-5,w-6) else hs(f,x,y,w,h))
    m.C('nose','head',(-3,13,z-41),(6,5,12),ridge)
    for s in(-1,1):
        m.C('brow%d'%(s+1),'head',(s*14.5-4,18,z-27),(8,5,17),ridge,0,share='brow'); m.C('cheek%d'%(s+1),'head',(s*17.5-2.5,3,z-8),(5,10,12),ridge,0,share='cheek')
        g='horn%d'%(s+1); m.G(g,'head',(s*12,18,z-6),(-6,s*22,0)); m.C(g,g,(s*12-4,14,z-8),(8,8,20),m.bar(BONE,2.4,5),0,share='h1'); m.G(g+'b',g,(s*12,18,z+11),(-20,-s*8,0)); m.C(g+'b',g+'b',(s*12-3,15,z+10),(6,6,16),m.bar(BONE,3,5),0,share='h2'); m.G(g+'c',g+'b',(s*12,18,z+25),(-22,-s*8,0)); m.C(g+'c',g+'c',(s*12-2,16.5,z+24),(4,4,12),m.bar(BONE,3.8,5),0,share='h3')
        m.C('fang%d'%(s+1),'head',(s*9-2,-7,z-40),(4,10,4),m.plain(BONE,4,.2),0,share='fang'); m.C('tooth%d'%(s+1),'head',(s*14.5-1.5,-3,z-24),(3,5,3),m.plain(BONE,3.6,.2),0,share='tooth')
    m.G('jaw','head',(0,3,z)); m.C('jaw','jaw',(-14.5,-4,z-40),(29,6,40),lambda f,x,y,w,h: jawp(f,x,y,w,h) if f=='up' else hs(f,x,y,w,h)); 
    for s in(-1,1): m.C('low%d'%(s+1),'jaw',(s*11.5-1.5,1,z-39),(3,7,3),m.plain(BONE,3.6,.2),0,share='low')
    m.G('tongue','jaw',(0,3,z-34)); m.C('tongue','tongue',(-3,3.4,z-62),(6,0,30),lambda f,x,y,w,h:rgb('#ff4a60') if f in('up','down') and (y>9 or x not in(2,3)) else None)
    co=[58,98,136,172,206,238,268,296,322,346,368]; up=[72,86,92,84,66,40]; I=rear(m,up,-8,co,6,4,2.5)
    m.bake('idle',4,I,.1,tongue=tong(4,1,2.8),jaw=JAW((0,3),(2,7),(4,3)))
    m.bake('walk',1.6,crawl(m,1.6,32,40,14),.08,tongue=tong(1.6,.5),jaw=JAW((0,4),(1.6,4)))
    # 솟구치기: 땅속에서 수직으로 튀어나와 활처럼 넘어가 다시 땅속으로 들어간다. 길은 반원(반지름 A)과 그 양끝의 곧은 땅속 길
    A=74
    def arc(q):
        if q<0: return (0,q,A)
        a=q/A
        if a<math.pi: return (0,A*1.15*math.sin(a),A*math.cos(a))
        return (0,-(q-math.pi*A),-A)
    n6=L*6+42; T=3.6
    def burst(t):
        u=sm(.7,3.3,t)*.35+max(0,min(1,(t-.7)/2.5))*.65; return m.follow(arc,-n6-20+(math.pi*A+L*11+n6+60)*u,True)
    m.bake('burst',T,burst,.04,jaw=JAW((0,0),(.75,40),(1.25,46),(1.6,4),(T,0)),tongue=H((0,1,1,.01),(T,1,1,.01)))
    # 꼬리 휩쓸기: 똬리를 풀며 꼬리가 앞을 쓸고 지나간다
    def sweep(t):
        q=I(0); a,b,c=sm(0,.7,t),sm(.75,1.35,t),sm(1.8,2.8,t); back=dict(neck=[(-14,60),(-20,76),(-20,86),(-14,80),(-6,60),(0,30)],head=(0,-4),tail=[(120+j*13,0) for j in range(11)],root=(0,0,0)); go=dict(neck=[(14,56),(20,70),(20,80),(14,74),(6,56),(0,26)],head=(0,-4),tail=[(250-j*4,0) for j in range(11)],root=(0,0,0))
        d=mixp(q,back,a); g=mixp(d,go,b); lag=[sm(.75+.018*j,1.32+.03*j,t) for j in range(11)]; g['tail']=[(d['tail'][j][0]+(go['tail'][j][0]-d['tail'][j][0])*lag[j],0) for j in range(11)]; return mixp(g,q,c)
    m.bake('sweep',3,sweep,.05,jaw=JAW((0,3),(.7,30),(1.4,30),(2,3),(3,3)),tongue=H((0,1,1,.01),(3,1,1,.01))); m.save(OUT)

# ================================================================ 석화를 보여 줄 몹. 원본 마크 그림은 쓰지 않고 새로 칠했다
def walk(T,a,n,t0=0,arms=0):
    d={}
    for sd,k in(('right',1),('left',-1)):
        d[sd+'_leg']=[(t0+T*i/2,k*a*(1 if i%2 else -1),0,0) for i in range(n+1)]; d[sd+'_shin']=[(t0+T*i/2,-(34 if (i%2)==(k<0) else 4),0,0) for i in range(n+1)]
        if arms: d[sd+'_arm']=[(t0+T*i/2,-k*arms*(1 if i%2 else -1),0,0) for i in range(n+1)]
    return d
def human(m,aw,lw,pa,pl,torso,head,bx=16):
    m.G('root',None,(0,0,0)); m.G('body','root',(0,24,0)); m.G('head','body',(0,48,0)); m.C('head','head',(-8,48,-8),(16,16,16),head); m.C('torso','body',(-8,24,-4),(16,24,8),torso)
    for sd,s in(('right',1),('left',-1)):
        x=s*(8+aw/2); m.G(sd+'_arm','body',(x,46,0)); m.C(sd+'_arm',sd+'_arm',(x-aw/2,36,-aw/2),(aw,12,aw),pa(0),share='arm'); m.G(sd+'_fore',sd+'_arm',(x,36.5,0)); m.C(sd+'_fore',sd+'_fore',(x-aw/2,24,-aw/2),(aw,13,aw),pa(1),-.05,share='fore')
        x=s*4; m.G(sd+'_leg','root',(x,24,0)); m.C(sd+'_leg',sd+'_leg',(x-lw/2,12,-lw/2),(lw,12,lw),pl(0),share='leg'); m.G(sd+'_shin',sd+'_leg',(x,12.5,0)); m.C(sd+'_shin',sd+'_shin',(x-lw/2,0,-lw/2),(lw,13,lw),pl(1),-.05,share='shin')
rot=lambda d:{b:{R:keys(*k)} for b,k in d.items()}
def skeleton():
    m=Model('mob_skeleton',256,64,seed=21); bo=m.plain(BN,3.4,.4)
    limb=lambda k:lambda f,x,y,w,h: cl(BN,3.6-(x==w-1)*1.2+(x==0)*.5-(y==(h-1 if not k else 0))*1.3+m.n(.2)*.5)
    def torso(f,x,y,w,h):
        if f in('up','down'): return cl(BN,3)
        if f in('north','south') and w/2-2<=x<w/2+2: return cl(BN,3.6-(y%4==3)*1.8)
        if y<15: return cl(BN,3.8-(x in(0,w-1))) if y%4<2 else rgb('#2a2b2a')
        return cl(BN,3.2-(y%5==4)) if y>19 else rgb('#2a2b2a')
    def head(f,x,y,w,h):
        if f=='north':
            if 6<=y<=9 and (2<=x<=5 or 10<=x<=13): return rgb('#17181a') if (y,x) not in((6,2),(6,13)) else BN[1]
            if y in(10,11) and x in(7,8): return rgb('#17181a')
            if y==13 and 2<=x<=13: return rgb('#2c2d2d') if x%2 else BN[3]
            if y==12 and 2<=x<=13: return BN[1]
        return cl(BN,4+SH[f]*.6-(y==h-1)*1.2+m.n(.24)*.6)
    human(m,4,4,limb,limb,torso,head)
    x=-10; m.G('bow','left_fore',(x,25,0),(-90,0,0)); wd=m.bar(WOOD,2.6,4)      # 팔을 앞으로 뻗으면 활이 똑바로 선다
    m.C('grip','bow',(x-1,19,-3),(2,12,3),wd)
    for s,n in((1,'up'),(-1,'dn')): m.G('limb_'+n,'bow',(x,25+s*6,-1.5),(s*24,0,0)); m.C('limb_'+n,'limb_'+n,(x-1,25+(6 if s>0 else -17),-2.5),(2,11,2),wd,0,share='lb'); m.G('str_'+n,'bow',(x,25+s*16.4,3),(0,0,0)); m.C('str_'+n,'str_'+n,(x-.5,25+(0 if s>0 else -16.4),2.5),(1,16,1),m.plain(BN,4.4,.1),-.28,share='st')
    m.G('arrow','bow',(x,25,3)); m.C('shaft','arrow',(x-.5,24.5,-15),(1,1,18),m.plain(WOOD,3),0); m.C('tip','arrow',(x-1,24,-18),(2,2,3),m.plain(STEEL,4)); m.C('fl','arrow',(x-1.5,24.5,0),(3,1,3),m.plain(BN,5))
    d=walk(.8,30,3); legs={b:k+[(1.5,14 if 'right' in b else -16,0,0) if 'leg' in b else (1.5,-8,0,0),(3,14 if 'right' in b else -16,0,0) if 'leg' in b else (3,-8,0,0),(4,*k[0][1:])] for b,k in d.items()}; p=20
    m.anim=dict(act=dict(length=4,tracks={**rot(legs),**rot(dict(left_arm=[(0,24,0,0),(.6,34,0,0),(1.2,30,0,0),(1.6,88,-8,0),(2.6,90,-8,0),(2.72,96,-6,0),(3.2,80,0,0),(4,24,0,0)],right_arm=[(0,-20,0,0),(.6,20,0,0),(1.2,0,0,0),(1.6,86,34,0),(2.4,80,-14,0),(2.6,80,-16,0),(2.74,70,-46,0),(3.3,30,0,0),(4,-20,0,0)],right_fore=[(0,6,0,0),(1.2,6,0,0),(1.6,20,34,0),(2.4,16,96,0),(2.6,16,98,0),(2.74,20,60,0),(3.3,6,0,0),(4,6,0,0)],head=[(0,0,0,0),(.8,0,10,3),(1.5,0,0,0),(2.4,2,-4,-7),(2.7,2,-4,-7),(3.4,0,6,0),(4,0,0,0)],body=[(0,3,4,0),(.6,3,-4,0),(1.2,3,2,0),(1.6,0,-10,0),(2.6,-3,-12,0),(2.74,-6,-10,0),(3.4,2,0,0),(4,3,4,0)],
        str_up=[(0,0,0,0),(1.6,0,0,0),(2.4,-34,0,0),(2.6,-36,0,0),(2.66,5,0,0),(2.76,0,0,0),(4,0,0,0)],str_dn=[(0,0,0,0),(1.6,0,0,0),(2.4,34,0,0),(2.6,36,0,0),(2.66,-5,0,0),(2.76,0,0,0),(4,0,0,0)])),'arrow':{S:keys((0,.01,.01,.01),(1.45,.01,.01,.01),(1.55,1,1,1),(2.62,1,1,1),(2.63,.01,.01,.01),(4,.01,.01,.01)),P:keys((0,0,0,0),(1.6,0,0,0),(2.4,0,0,9),(2.6,0,0,9.6),(2.62,0,0,0),(4,0,0,0))}})); m.anim['idle']=m.anim['act']; m.save(OUT)
def zombie():
    m=Model('mob_zombie',256,64,seed=22); sk=m.plain(ZS,2.8,.35); sh=m.cloth(TE,2.6,rag=2,seed=4); pt=m.cloth(JN,2,rag=2,seed=6)
    def head(f,x,y,w,h):
        if f=='north':
            if 7<=y<=9 and (2<=x<=5 or 10<=x<=13): return lit(rgb('#c02418')) if y==8 and x in(4,11) else rgb('#101512')
            if y==6 and (1<=x<=6 or 9<=x<=14): return ZS[0]
            if y in(10,11) and 6<=x<=9: return ZS[1]
            if y in(13,14) and 4<=x<=11: return BN[4] if y==13 and x in(5,8,10) else rgb('#20100f')
        if f in('south','east','west','up') and y<3+(x*7%3) and f!='up': return ZS[0]
        return cl(ZS,3+SH[f]*.5+m.n(.35)*.7) if f!='up' else cl(ZS,1+m.n(.4)*.6)
    arm=lambda k:(lambda f,x,y,w,h: sk(f,x,y,w,h) if k or y>8+(x*5%3) else sh(f,x,y,w,40) or sk(f,x,y,w,h))
    leg=lambda k:(lambda f,x,y,w,h: sk(f,x,y,w,h) if k and y>7+(x*5%4) else (pt(f,x,y,w,40) or sk(f,x,y,w,h)))
    human(m,8,8,arm,leg,lambda f,x,y,w,h: sk(f,x,y,w,h) if f=='north' and 9<x<13 and 13<y<17 else (sh(f,x,y,w,60) or sk(f,x,y,w,h)),head)
    m.anim=dict(act=dict(length=4,tracks=rot(dict(**walk(1,34,8),body=[(0,8,6,0),(.5,8,-6,3),(1,8,6,0),(1.5,8,-6,-3),(2,-8,0,0),(2.35,-12,0,0),(2.6,30,0,0),(3,22,4,0),(3.5,8,-6,0),(4,8,6,0)],head=[(0,-6,-8,8),(1,-4,8,-6),(2,-10,0,0),(2.4,-4,0,0),(2.6,-26,0,10),(3.2,-18,0,12),(4,-6,-8,8)],
        right_arm=[(0,76,4,0),(.5,88,-4,0),(1,72,4,0),(1.6,86,0,0),(2.3,164,0,-12),(2.6,58,-8,0),(3.1,62,-8,0),(4,76,4,0)],left_arm=[(0,90,4,0),(.5,74,-4,0),(1,90,4,0),(1.6,78,0,0),(2.3,156,0,12),(2.6,70,8,0),(3.1,62,8,0),(4,90,4,0)],right_fore=[(0,8,0,0),(2.3,30,0,0),(2.6,4,0,0),(4,8,0,0)],left_fore=[(0,14,0,0),(2.3,26,0,0),(2.6,6,0,0),(4,14,0,0)])))); m.anim['idle']=m.anim['act']; m.save(OUT)
def creeper():
    m=Model('mob_creeper',256,64,seed=23); r=random.Random(4)
    def sk(f,x,y,w,h): return cl(CR,2.6+r.choice([-1.2,-.5,0,0,.6,1.3,2.2])*(.6 if (x//2+y//2)%2 else 1)+SH[f]*.35)
    FACE=['................','................','................','................','..KKKK....KKKK..','..KKKK....KKKK..','..KKKK....KKKK..','..KKKK....KKKK..','......KKKK......','......KKKK......','....KKKKKKKK....','....KKKKKKKK....','....KKKKKKKK....','....KK....KK....','....KK....KK....','................']
    m.G('root',None,(0,0,0)); m.G('body','root',(0,12,0)); m.G('head','body',(0,36,0)); m.C('head','head',(-8,36,-8),(16,16,16),m.on(sk,'north',FACE,{'K':rgb('#0c140c')})); m.C('torso','body',(-8,12,-4),(16,24,8),sk)
    for a,x in(('r',4),('l',-4)):
        for b,z in(('f',-8),('b',8)): n=f'leg_{a}{b}'; m.G(n,'root',(x,12,z/2)); m.C(n,n,(x-4,0,z-4),(8,12,8),lambda f,x,y,w,h: CR[0] if f=='north' and y>h-4 and x%3==1 else sk(f,x,y,w,h),-.02,share='leg')
    st=lambda k:[(0,24*k,0,0),(.4,-24*k,0,0),(.8,24*k,0,0),(1.2,-24*k,0,0),(1.6,0,0,0),(3.5,0,0,0),(4,24*k,0,0)]
    jit=[(2+.08*i,1.04+.016*i+(.02 if i%2 else 0),.98+.009*i,1.04+.016*i+(.02 if i%2 else 0)) for i in range(18)]
    m.anim=dict(act=dict(length=4,tracks={**rot(dict(leg_rf=st(1),leg_lb=st(1),leg_lf=st(-1),leg_rb=st(-1),head=[(0,0,-8,0),(.8,0,8,0),(1.6,0,0,0),(2.4,-10,0,6),(3.3,-14,0,-6),(4,0,-8,0)])),'body':{S:keys((0,1,1,1),(1.8,1,1,1),*jit,(3.6,1,1,1),(4,1,1,1)),R:keys((0,0,0,2),(.4,0,0,-2),(.8,0,0,2),(1.2,0,0,-2),(1.6,0,0,0),(4,0,0,2))}})); m.anim['idle']=m.anim['act']; m.save(OUT)
def spider():
    m=Model('mob_spider',256,128,seed=24); r=random.Random(5)
    def sk(f,x,y,w,h): return cl(SP,2.2+r.choice([-.8,0,0,.5,1.1])+SH[f]*.4)
    def head(f,x,y,w,h):
        if f=='north':
            if (5<=y<=7 and (3<=x<=5 or 10<=x<=12)) or (y in(3,4) and x in(1,14)) or (y in(9,10) and x in(6,9)): return lit(rgb('#ff5a48' if y in(5,3,9) else '#c81e1e'))
        return sk(f,x,y,w,h)
    m.G('root',None,(0,18,0)); m.G('body','root',(0,18,4)); m.C('thorax','body',(-6,12,-6),(12,12,12),sk); m.G('head','body',(0,18,-6)); m.C('head','head',(-8,10,-22),(16,16,16),head); 
    for s in(-1,1): m.C('fang%d'%(s+1),'head',(s*4-1.5,6,-23),(3,6,3),m.plain(SP,3.6,.3),share='fg')
    def ab(f,x,y,w,h):
        if f=='up' and abs(x-w/2+.5)<(2 if (y//3)%3 else 5) and 4<y<h-4: return cl(RED,2.6)
        return sk(f,x,y,w,h)
    m.G('abd','body',(0,20,6)); m.C('abd','abd',(-10,11,6),(20,16,24),ab); L={}
    for s,sd in((1,'r'),(-1,'l')):
        for i in range(4):
            n=f'{sd}{i}'; yaw=[48,16,-16,-48][i]*s; m.G(n,'body',(s*5,17,-6+i*4),(0,yaw,s*28)); m.C(n,n,(s*5-(0 if s>0 else 20),15.5,-7.5+i*4),(20,3,3),sk,0,share='lg'); m.G(n+'b',n,(s*24,17,-6+i*4),(0,0,-s*72)); m.C(n+'b',n+'b',(s*24-(1 if s>0 else 23),15.5,-7.5+i*4),(24,3,3),sk,-.15,share='lh')
            k=1 if (i+(s>0))%2 else -1; L[n]=[(q*.2,0,(14 if (q%2)^(k>0) else -14),(10*s if (q%2)^(k>0) else 0)) for q in range(9)]+[(1.9,0,0,-14*s),(2.1,0,[30,10,-10,-30][i]*s,16*s),(2.5,0,[36,14,-20,-40][i]*s,30*s),(2.75,0,0,-14*s),(3,0,0,0),(4,*[0,(-14 if k>0 else 14),0])]; L[n+'b']=[(0,0,0,0),(1.9,0,0,-12*s),(2.1,0,0,24*s),(2.5,0,0,34*s),(2.75,0,0,-10*s),(3,0,0,0),(4,0,0,0)]
    tr=rot(L); tr['body']={R:keys((0,0,0,0),(1.7,0,0,0),(1.9,8,0,0),(2.1,26,0,0),(2.35,0,0,0),(2.6,-22,0,0),(2.75,-4,0,0),(3,0,0,0),(4,0,0,0)),P:keys((0,0,0,0),(1.6,0,0,0),(1.9,0,-6,6),(2,0,2,0),(2.2,0,30,-14),(2.38,0,38,-26),(2.55,0,26,-38),(2.74,0,-5,-48),(3,0,0,-48),(4,0,0,0))}; tr['abd']={R:keys((0,0,0,0),(.8,4,0,0),(1.9,-10,0,0),(2.3,-24,0,0),(2.74,6,0,0),(4,0,0,0))}; tr['head']={R:keys((0,0,8,0),(1,0,-8,0),(1.9,-6,0,0),(2.2,-18,0,0),(2.74,8,0,0),(4,0,8,0))}
    m.anim=dict(act=dict(length=4,tracks=tr)); m.anim['idle']=m.anim['act']; m.save(OUT)
if __name__=='__main__':
    for f in(baby,viper,cobra,giant,skeleton,zombie,creeper,spider): f()
