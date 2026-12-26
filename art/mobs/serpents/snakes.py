"""자라는 뱀 4단계 (둘째 판). 실행: python3 snakes.py <결과 폴더>
몸통은 마디마다 상자 3개를 겹쳐 둥글게 만들고, 무늬는 몸 전체를 감싸는 좌표로 칠해 마디 사이가 이어진다.
자세는 '몸의 위치 s에서 어느 쪽을 보는가'로 적는다: 목은 0(가운데)~1(머리), 꼬리는 0(가운데)~1(끝)."""
from grow import *
JAW2=lambda *k:JAW(*[(t,a*.8) for t,a in k])
def pts(*p):
    xs=[a for a,_ in p]; ys=[b for _,b in p]; return lambda s: float(np.interp(s,xs,ys))
def vnoise(seed):
    r=random.Random(seed); g=[[r.random() for _ in range(64)] for _ in range(64)]
    def f(a,b):
        i,j=math.floor(a),math.floor(b); u,v=a-i,b-j; u=u*u*(3-2*u); v=v*v*(3-2*v); q=lambda x,y:g[x%64][y%64]
        return (q(i,j)*(1-u)+q(i+1,j)*u)*(1-v)+(q(i,j+1)*(1-u)+q(i+1,j+1)*u)*v
    return f
class Serpent(Snake):
    def skin(s,W,Hh,l0,D,col,gum=0):
        """상자의 한 점을 몸 둘레 각도 th(0 등 ~ 180 배), 좌우 sg, 길이 l로 바꿔 col(th, sg, l, 둘레 거리)에 넘긴다"""
        def paint(bw,bh):
            def p(f,x,y,w,h):
                if gum and f=='down': return cl(FL,1.6-(abs(x-w/2+.5)>w/2-2)*.8+(y%3==0)*.3)
                if f in('up','down'): cx=x-w/2+.5; cy=bh/2*(1 if f=='up' else -1); l=l0+(h-1-y)
                elif f in('east','west'): cx=bw/2*(1 if f=='east' else -1); cy=h/2-y-.5; l=l0+fr(f,x,w)
                else: cx=x-w/2+.5; cy=h/2-y-.5; l=l0
                th=math.degrees(math.atan2(abs(cx)/(W/2),cy/(Hh/2))); return col(th,1 if cx>0 else -1,l,math.radians(th)*(W+Hh)/4)
            return p
        return paint
    def tube(s,name,group,z0,D,W,Hh,yc,col,l0,infl=0,gum=0):
        """둥근 토막: 넓고 낮은 상자, 중간 상자, 좁고 높은 상자"""
        I=lambda v,m=1:max(m,int(round(v))); layers=[(W,Hh)] if W<4 else [(I(W),I(Hh*.5)),(I(W*.6),I(Hh))] if W<9 else [(I(W),I(Hh*.46)),(I(W*.8),I(Hh*.78)),(I(W*.5),I(Hh))]
        for k,(w,h) in enumerate(layers): s.C(f'{name}_{k}',group,(-w/2,yc-h/2,z0),(I(w),I(h),D),s.skin(W,Hh,l0,D,col,gum)(w,h),infl-k*.02)
    def body(s,L,nn,nt,R,col,flat=.92,over=1):
        """R(u): 머리 쪽 0 ~ 꼬리 끝 1에서의 굵기(너비)"""
        s.L,s.nn,s.nt=L,nn,nt; n=nn+nt; W=lambda k:R((k+.5)/n); hh=lambda k:W(k)*flat; s.H=hh(nn)/2; s.G('root',None,(0,s.H,0)); par='root'
        for i in range(1,nn+1): k=nn-i; g='n%d'%i; s.G(g,par,(0,s.H,-L*(i-1))); par=g; s.tube(g,g,-L*i-over,L+2*over,max(1,W(k)),max(1,hh(k)),s.H,col,k*L,.1*(i%2))
        s.G('head',par,(0,s.H,-L*nn)); par='root'
        for j in range(1,nt+1): k=nn+j-1; g='t%d'%j; s.G(g,par,(0,s.H,L*(j-1))); par=g; s.tube(g,g,L*(j-1)-over,L+2*over,max(1,round(W(k))),max(1,round(hh(k))),s.H,col,k*L,.1*(j%2)+.04)
        # 가늘어지는 만큼 아래로 기울여 꼬리가 땅에 붙게 한다
        r=[hh(nn+j)/2 for j in range(nt)]; s.sag=[0]+[math.degrees(math.asin(max(0,min(.9,(r[j-1]-r[j])/L)))) for j in range(1,nt)]; s.z=-L*nn
    def pose(s,ny,np_,hd,ty,tp=None,root=(0,0,0),join=.42):
        """좌우각 ny, 위아래각 np_ (목), 꼬리 ty, tp. 목은 꼬리가 향하던 쪽에서 부드럽게 이어진다"""
        tl=[(ty((j+.5)/s.nt),(tp((j+.5)/s.nt) if tp else 0)+s.sag[j]) for j in range(s.nt)]; y0,p0=ty(0),tp(0) if tp else 0; nk=[]
        for i in range(s.nn): u=(i+.6)/s.nn; k=sm(0,join,u); nk.append((y0+(ny(u)-y0)*k,p0+(np_(u)-p0)*k))
        return dict(neck=nk,head=hd,tail=tl,root=root)
    def head(s,slices,col,jaw,jcol):
        """slices: (앞뒤 길이, 너비, 높이, 가운데 높이). 목 쪽부터 코끝까지"""
        z=s.z+1; s.G('jaw','head',(0,s.H-slices[0][2]*.18,s.z)); k=0
        for d,w,h,yc in slices: s.tube('hd%d'%k,'head',z-d,d+(1 if k else 0),w,h,s.H+yc,col(k,w,h),0,0,k>0); z-=d; k+=1
        s.nose=z; z=s.z-1; k=0
        for d,w,h,yc in jaw:
            def p(f,x,y,w_,h_,k=k,last=k==len(jaw)-1): return cl(FL,1.5-(x in(0,w_-1))*1.2+(abs(x-w_/2+.5)<w_/6)*.5) if f=='up' else jcol(f,x,y,w_,h_)
            s.C('jaw%d'%k,'jaw',(-w/2,s.H+yc-h,z-d),(w,h,d),p); z-=d; k+=1
        s.jz=z
    def tongue(s,w,n,y):
        s.G('tongue','jaw',(0,s.H+y,s.jz+2)); fk=max(2,n//3)
        s.C('tongue','tongue',(-w/2,s.H+y,s.jz+2-n),(w,0,n),lambda f,x,yy,w_,h_:rgb('#e8304a') if f in('up','down') and ((yy if f=='up' else h_-1-yy)>=fk and abs(x-w_/2+.5)<w_/4+.3 or (yy if f=='up' else h_-1-yy)<fk and x in(0,w_-1)) else None)
    def slither(s,T,lam,amp,name='walk',nod=3,**kw):
        """진짜 뱀처럼 몸 전체가 머리가 지나간 길을 그대로 따라간다. 땅에서 미끄러지지 않는 속도를 돌려준다"""
        L=s.L; ph=lambda d,t:amp*math.sin(2*math.pi*(t/T-d/lam)); N=400; v=lam/T; xs=[0]; zs=[0]
        for i in range(N): a=ph(0,(i+.5)*T/N)*rad; xs.append(xs[-1]-math.sin(a)*v*T/N); zs.append(zs[-1]-math.cos(a)*v*T/N)
        mx=sum(xs)/len(xs); V=-zs[-1]/T
        def f(t):
            i=min(N,round(t/T*N)); nk=[]
            for q in range(s.nn): u=(q+.5)/s.nn; nk.append((ph(-(q+.5)*L,t)*(1-.45*u**2),nod*math.sin(math.pi*min(1,u*1.15))*1.6-(u>.8)*nod*.6))
            return dict(neck=nk,head=(ph(-s.nn*L,t)*.18,-1),tail=[(ph((j+.5)*L,t),s.sag[j]) for j in range(s.nt)],root=(xs[i]-mx,0,zs[i]+V*t))
        s.bake(name,T,f,min(.06,T/16),**kw); print(s.name,'기어가는 속도',round(V/32,3),'블록/초')
def eye(m,x,y,z,w,h,iris,slit=1,big=0):
    """옆으로 튀어나온 눈. 눈동자는 따로 된 얇은 상자(pupil0, pupil2)라서 상대를 따라 움직인다. 앞에서도 보인다"""
    for sd in(-1,1):
        def p(f,a,b,w_,h_):
            if f in('east','west'):
                if not slit: return lit(cl(iris,3-b*1.2/h_))
                return lit(cl(iris,3-b*2.2/h_))
            if not slit: return LM[3]
            return cl(iris,0)
        X=x*sd; t=1+big; m.C('eye%d'%(sd+1),'head',(X-(t if sd<0 else 0)+(0),y,z),(t,h,w),p,0)
        pw=(2 if w%2==0 else 1) if slit else 2; ph=h if slit else 2; g='pupil%d'%(sd+1); m.G(g,'head',(X,y,z))
        m.C(g,g,(X+(t-1 if sd>0 else -t),y+(h-ph)/2,z+(w-pw)/2),(1,ph,pw),lambda f,a,b,w_,h_:lit((255,255,255)) if not slit and b==0 and f in('east','west') and fr(f,a,w_)==0 else K,.12)

# ================================================================ 1. 새끼 뱀
def baby():
    m=Serpent('snake_1_baby',128,64,seed=3); n1=vnoise(5)
    def col(th,sg,l,a):
        if th>118: return cl(BE,3.4-(int(l)%2)*.7)
        if th>100: return cl(LM,4.6)
        sp=(l%7-3)**2+(a-0)**2*1.6<4.2 or ((l+3.5)%7-3)**2+(a-3.4)**2*2<1.6
        return cl(LM,1.9 if sp else 3.7-th/90*.9+((l+a)%2<1)*.3)
    m.body(3,5,11,pts((0,3.2),(.15,3.4),(.4,4.4),(.6,4),(.85,2.2),(1,1)),col)
    def hc(k,w,h):
        def c(th,sg,l,a): return cl(BE,3.6) if th>112 else cl(LM,4.4-th/90*.9)
        return c
    m.head([(2,5,4,.5),(2,7,5,.8),(3,7,5,.8),(1,5,4,.4),(1,3,3,.1)],hc,[(3,6,1,-1.2),(3,5,1,-1.1),(1,3,1,-1)],lambda f,x,y,w,h:BE[3])
    eye(m,2.3,m.H-.2,m.z-5.6,3,3,YE,0,1); m.C('nos','head',(-1.5,m.H+.4,m.nose-.1),(3,1,1),lambda f,x,y,w,h:K if f=='north' and x in(0,2) else LM[4]); m.tongue(2,5,-.9)
    for sd in(-1,1): m.C('fang%d'%(sd+1),'head',(sd*1.2-.5,m.H-1.9,m.nose+1.2),(1,1,1),m.plain(BONE,4.4,0),-.15,share='fang')
    ty=lambda t:(lambda s:52*math.sin(5.6*s+.5+.15*math.sin(2*math.pi*t/2.4))*(1-.2*s))
    up=lambda e=0:pts((0,2),(.15,18),(.32,56+e),(.55,84+e),(.8,58),(1,18))
    I=lambda t:m.pose(lambda s:7*s*math.sin(2*math.pi*t/2.4),up(5*math.sin(2*math.pi*t/2.4)),(10*math.sin(2*math.pi*t/2.4),-4+4*math.sin(4*math.pi*t/2.4)),ty(t))
    m.bake('idle',2.4,I,.08,tongue=tong(2.4,.5,1.5),jaw=JAW2((0,0),(2.4,0))); m.slither(.62,26,46,tongue=tong(.62,.08),jaw=JAW2((0,0),(.62,0)))
    q=I(0); back=m.pose(lambda s:0,pts((0,10),(.2,70),(.5,128),(.8,96),(1,30)),(0,16),lambda s:66*math.sin(6.4*s+.5),root=(0,0,2.5)); go=m.pose(lambda s:0,pts((0,6),(.3,30),(.7,16),(1,4)),(0,14),lambda s:14*math.sin(5*s),root=(0,1,-14)); shut=dict(go,head=(0,-8))
    def bite(t): return mixp(mixp(mixp(mixp(q,back,sm(0,.3,t)),go,sm(.36,.45,t)),shut,sm(.45,.52,t)),q,sm(.62,1.1,t))
    m.bake('bite',1.2,bite,.03,jaw=JAW2((0,0),(.3,16),(.43,62),(.47,62),(.52,0),(1.2,0)),tongue=H((0,1,1,.01),(1.2,1,1,.01))); m.save(OUT)

# ================================================================ 2. 독사
def viper():
    m=Serpent('snake_2_viper',256,128,seed=4); n=vnoise(8)
    def col(th,sg,l,a):
        if th>124: return cl(BE,3.1-(int(l)%3==2)*1.3)
        z=abs((l%14)-7)-3.5; c=abs(sg*a-z*.95); sc=((int(l)+int(a+20))%2)*.55
        if th<78:
            if c<1.7: return cl(EM,.5)
            if c<2.7: return cl(LM,3.6)
        if th>86 and ((l+4)%14-7)**2+(a-7.2)**2*2.2<7: return cl(EM,.8)
        return cl(EM,4.2-th/90*1.1+sc+(n(l*.3,a*.3)-.5)*.8)
    m.body(5,6,17,pts((0,5),(.1,4.6),(.22,6),(.5,8),(.7,7),(.9,3.2),(1,1)),col)
    def hc(k,w,h):
        def c(th,sg,l,a):
            if th>108: return cl(BE,3-(k%2)*.4)
            if 74<th<=92 and k<4: return EM[0]
            if th<40 and abs(a-(4-k)*.9)<.7: return EM[0]
            return cl(EM,4.6-th/90*1.2+((k+int(a))%2)*.4)
        return c
    m.head([(3,7,5,.4),(3,11,6,.8),(3,12,7,1),(3,10,6,.9),(3,8,5,.5),(2,6,4,.2),(1,4,3,0)],hc,[(5,9,2,-1.6),(5,8,2,-1.5),(4,6,1,-1.5),(1,4,1,-1.5)],lambda f,x,y,w,h:cl(BE,2.8+(x%2)*.4))
    eye(m,5,m.H+1,m.z-10.6,3,2,YE)
    for sd in(-1,1):
        g='brow%d'%(sd+1); m.G(g,'head',(sd*4.6,m.H+3.6,m.z-7),(-9,sd*12,0)); m.C(g,g,(sd*4.6-1.5,m.H+2.8,m.z-11.5),(3,1,5),m.plain(EM,1.3,.1),0,share='brow')
        m.C('fang%d'%(sd+1),'head',(sd*2.1-.5,m.H-4.4,m.nose+2.2),(1,4,1),m.plain(BONE,4.4,0),.12,share='fang')
    m.C('nos','head',(-2.5,m.H+.6,m.nose-.1),(5,1,1),lambda f,x,y,w,h:K if f=='north' and x in(1,3) else EM[3]); m.tongue(3,9,-1.3)
    T=2.8; sw=lambda t:math.sin(2*math.pi*t/T)
    ty=lambda t:(lambda s:74*math.sin(7.4*s+.7+.12*sw(t))*(1-.35*s))
    I=lambda t:m.pose(lambda s:26*math.sin(math.pi*2*s)*(1-s)+7*s*sw(t),pts((0,2),(.15,14),(.35,56),(.6,82+3*sw(t)),(.8,48),(1,8)),(6*sw(t),-6),ty(t))
    m.bake('idle',T,I,.08,tongue=tong(T,.6,1.8),jaw=JAW2((0,0),(T,0))); m.slither(.8,58,48,nod=4,tongue=tong(.8,.2),jaw=JAW2((0,0),(.8,0)))
    q=I(0); tight=lambda k=1:m.pose(lambda s:58*math.sin(2*math.pi*s)*(1-s*.5),pts((0,6),(.25,58),(.5,112),(.8,84),(1,26)),(0,10),lambda s:92*math.sin(9*s+.8)*(1-.3*s),root=(0,0,7))
    B=tight(); go=m.pose(lambda s:0,pts((0,8),(.35,26),(.75,12),(1,4)),(0,20),lambda s:26*math.sin(6*s+.4),root=(0,1,-22)); shut=dict(go,head=(0,-10)); tug=dict(go,head=(14,-14),root=(0,0,-15))
    def bite(t): return mixp(mixp(mixp(mixp(mixp(q,B,sm(0,.42,t)),go,sm(.5,.58,t)),shut,sm(.58,.65,t)),tug,sm(.7,.9,t)),q,sm(1,1.6,t))
    m.bake('bite',1.7,bite,.03,jaw=JAW2((0,0),(.42,14),(.55,74),(.6,74),(.66,8),(.95,8),(1.2,0),(1.7,0)),tongue=H((0,1,1,.01),(1.7,1,1,.01)))
    TT=2.7; D=104
    def leap(t):
        v=max(0,min(1,(t-.7)/.5)); y=4*44*v*(1-v); an=math.atan2(44*4*(1-2*v),D)/rad; w=lambda s:20*math.sin(5*s-t*13)*(1-v*.5)
        fly=m.pose(lambda s:w(-s*.4)*(1-s),pts((0,an+4),(.5,an),(1,an*.5+2)),(0,an*.3+20),w,lambda s:an+(1-2*v)*22*s+6*math.sin(5*s-t*10),(0,y,8-D*v),.3)
        land=m.pose(lambda s:12*math.sin(6*s),pts((0,4),(.4,-6),(1,0)),(0,0),lambda s:46*math.sin(6.5*s-2*t),root=(0,0,-D-6-5*sm(1.2,1.5,t)),join=.3); end=dict(q,root=(0,0,-D))
        if t<.7: return mixp(q,B,sm(0,.5,t))
        if t<1.2: return mixp(dict(B,root=(0,0,8)),fly,sm(.7,.82,t))
        return mixp(mixp(fly,land,sm(1.2,1.32,t)),end,sm(1.6,2.3,t))
    m.bake('jump',TT,leap,.03,jaw=JAW2((0,0),(.55,16),(.85,72),(1.14,76),(1.22,4),(1.6,4),(TT,0)),tongue=H((0,1,1,.01),(TT,1,1,.01))); m.save(OUT)

# ================================================================ 3. 코브라: 목 마디마다 갈비가 달려 목을 따라 휘는 후드
HW=[0,18,30,38,41,39,32,22,13]      # 머리 바로 아래부터의 후드 너비
def cobra():
    m=Serpent('snake_3_cobra',512,256,seed=5); n=vnoise(12); L=7
    def col(th,sg,l,a):
        if th>122:
            if l<88: return cl(BE,3.5-(int(l)%5==4)*1.8-(int(l)%5==0)*-.4)
            return cl(BE,2.8-(int(l)%5==4)*1.4)
        b=(l+a*.55)%27
        if l>72 and b<4.2: return cl(GD,2.9-(b<1)*1.4-(b>3.2)*1.2-th/90*.4)
        if l>72 and b<5.4: return TL[0]
        r=int(l)//3; k=(a+(r%2)*2)%4; j=int(l)%3
        return cl(TL,3.5-th/90*1.1+(1 if j==0 and 1<=k<3 else -.9 if j==2 or k<1 else .1)+(n(l*.12,a*.2)-.5)*1.2)
    m.body(L,11,20,pts((0,9),(.1,9),(.3,12),(.5,13),(.68,11),(.88,5.5),(1,1.4)),col)
    for i in range(1,12):
        r=11-i; w=HW[r] if r<len(HW) else 0
        if w<12: continue
        w0=HW[r-1] if r else 0; w1=HW[r+1] if r+1<len(HW) else 0
        def rib(f,x,y,w_,h_,r=r):
            if f not in('up','down'):return TL[1]
            ll=(h_-1-y); u=ll/h_; hw=(HW[r]+(HW[max(0,r-1)]-HW[r])*max(0,.5-u)+(HW[min(8,r+1)]-HW[r])*max(0,u-.5))/2; c=abs(x+.5-w_/2); gl=r*L+ll
            if c>hw: return None
            if hw-c<1.3: return GD[2 if int(gl)%4 else 1]
            if hw-c<2.6: return TL[0]
            if f=='down': return cl(WI,3.3-(c/hw)*1.5-(int(gl+c*.5)%4==3)*1.2) if c>5 else cl(BE,3.4-(int(gl)%5==4)*1.6)
            d=math.hypot(c-9.5,(gl-28)*.9); return lit(RY[3]) if d<1.4 else lit(RY[1]) if d<2.9 else K if d<4.3 else cl(GD,2.6) if d<5.8 else cl(TL,3.2-(c/hw)*1.3+((int(gl)//2+int(c)//2)%2)*.8)
        g='hood%d'%i; m.G(g,'n%d'%i,(0,m.H,-L*(i-1))); m.C(g,g,(-w/2,m.H-.4,-L*i-.5),(w,2,L+1),rib,.03*(i%2))
    def hc(k,w,h):
        def c(th,sg,l,a):
            if th>110: return cl(BE,3-(k%2)*.5)
            if th<16 or 34<th<44 and k in(1,2,3): return cl(GD,2.5)
            if 80<th<98: return TL[1]
            return cl(TL,4.2-th/90*1+((k+int(a/2))%2)*.7)
        return c
    m.head([(3,10,8,.2),(4,14,9,.6),(4,15,10,.9),(4,13,9,.8),(4,10,7,.3),(2,8,6,0),(1,5,4,-.2)],hc,[(7,12,3,-2.4),(7,10,2,-2.3),(4,8,2,-2.2),(2,5,1,-2.2)],lambda f,x,y,w,h:cl(BE,2.8+(x%3==0)*.5))
    eye(m,6.4,m.H+.6,m.z-13.4,4,3,RY)
    for sd in(-1,1):
        g='brow%d'%(sd+1); m.G(g,'head',(sd*6,m.H+4.4,m.z-9),(-9,sd*12,0)); m.C(g,g,(sd*6-1.5,m.H+3.4,m.z-15),(3,2,7),m.plate(GD,2.6,rivet=False),-.1,share='brow')
        m.C('fang%d'%(sd+1),'head',(sd*2.9-.5,m.H-7,m.nose+2.6),(1,5,1),m.plain(BONE,4.4,0),.3,share='fang')
    m.C('nos','head',(-3,m.H+.8,m.nose-.1),(6,1,1),lambda f,x,y,w,h:K if f=='north' and x in(1,4) else TL[4]); m.tongue(3,14,-2)
    HB=['hood%d'%i for i in range(1,12) if any(g['name']=='hood%d'%i for g in m.groups)]; hood=lambda *k:{b:{S:keys(*[(t,v,1,1) for t,v in k])} for b in HB}
    T=3.2; sw=lambda t:math.sin(2*math.pi*t/T); coil=pts((0,44),(.25,140),(.5,232),(.75,304),(1,372))
    I=lambda t:m.pose(lambda s:7*s*sw(t),pts((0,2),(.15,38),(.32,86),(.6,97+2*sw(t)),(.82,78),(1,30)),(5*sw(t),-7),lambda s:coil(s)+3*math.sin(2*math.pi*t/T-s*5))
    m.bake('idle',T,I,.08,tongue=tong(T,.7,2.2),jaw=JAW2((0,0),(T,0)),**hood((0,1),(T/2,1.07),(T,1))); m.slither(1,92,46,nod=9,tongue=tong(1,.3),jaw=JAW2((0,0),(1,0)),**hood((0,.34),(1,.34)))
    q=I(0); back=m.pose(lambda s:0,pts((0,4),(.15,50),(.35,112),(.6,124),(.82,96),(1,44)),(0,8),coil,root=(0,0,5)); go=m.pose(lambda s:0,pts((0,4),(.2,44),(.5,34),(.8,8),(1,-10)),(0,8),coil,root=(0,0,-20)); shut=dict(go,head=(0,-22)); rip=dict(go,head=(-18,-30),root=(0,0,-14))
    def bite(t): return mixp(mixp(mixp(mixp(mixp(q,back,sm(0,.5,t)),go,sm(.6,.7,t)),shut,sm(.7,.77,t)),rip,sm(.85,1.05,t)),q,sm(1.2,1.95,t))
    m.bake('bite',2,bite,.03,jaw=JAW2((0,0),(.5,12),(.67,76),(.71,76),(.78,6),(1.1,6),(1.4,0),(2,0)),tongue=H((0,1,1,.01),(2,1,1,.01)),**hood((0,1),(.5,1.22),(.72,.7),(1.2,.8),(2,1)))
    shoot=m.pose(lambda s:0,pts((0,4),(.18,46),(.45,66),(.75,52),(1,24)),(0,16),coil,root=(0,0,-7))
    def spit(t):          # 0.5초에 젖히고, 1.25초까지 떨며 겨누다가 쏜다
        d=mixp(mixp(mixp(q,back,sm(0,.5,t)),shoot,sm(1.2,1.3,t)),q,sm(2.1,2.9,t)); w=1.8*math.sin(t*46)*(.6<t<1.2); d['neck']=[(y+w*i/11,p) for i,(y,p) in enumerate(d['neck'])]; return d
    m.bake('spit',3.2,spit,.04,jaw=JAW2((0,0),(.5,10),(1.1,24),(1.25,66),(1.7,56),(2.1,0),(3.2,0)),tongue=H((0,1,1,.01),(3.2,1,1,.01)),**hood((0,1),(.5,1.28),(1.2,1.34),(1.4,1.1),(3.2,1)))
    r=19.5; TURN=2*math.pi*r
    def helix(sq):
        def g(a):
            if a<0: return (r*sq,m.H,-a)
            return (r*sq*math.cos(a/r),m.H+a/TURN*13.5,-r*sq*math.sin(a/r))
        return g
    def wind(t):
        k=sm(0,1.5,t); d=m.follow(helix(1-.07*max(0,math.sin((t-1.5)*4.2))*(t>1.5)),-90+270*k); N=len(d['neck']); y=d['neck'][-1][0]
        d['neck']=[(a,p+(52*sm(.55,1,(i+1)/N)*k)) for i,(a,p) in enumerate(d['neck'])]; b=sm(2,2.12,t)*(1-sm(2.5,2.8,t)); d['head']=(y+40*k+18*b,-4+6*math.sin(t*3)-12*b); d['tail']=[(a,p+s_) for (a,p),s_ in zip(d['tail'],m.sag)]; return d
    m.bake('coil',4,wind,.05,jaw=JAW2((0,0),(1.4,0),(1.95,66),(2.1,66),(2.18,10),(2.6,10),(3,30),(4,0)),tongue=tong(4,3.2),**hood((0,.34),(1.4,.34),(1.9,.7),(3.4,.7),(4,.34))); 
    # ---- 2안. 이동하며 독 뿌리기: 고개를 들고 후드를 편 채 꼬리로만 미끄러진다. 윗몸은 옆(TW도)의 사람을 계속 바라본다
    TW=-88; TG=.87; lam,amp=92,36; ph=lambda d,t:amp*math.sin(2*math.pi*(t/TG-d/lam)); N=200; v=lam/TG; xs=[0]; zs=[0]
    for i in range(N): a=ph(0,(i+.5)*TG/N)*rad; xs.append(xs[-1]-math.sin(a)*v*TG/N); zs.append(zs[-1]-math.cos(a)*v*TG/N)
    mx=sum(xs)/len(xs); V=-zs[-1]/TG
    def ride(t,pit,hd,tw=0):
        i=min(N,round(t/TG*N))%(N+1); w=math.sin(2*math.pi*t/TG)
        return dict(neck=[(ph(0,t)*(1-sm(0,.4,u))+(TW+tw)*sm(.05,.62,u)+3*w*u,pit(u)*sm(0,.3,u)) for u in((k+.6)/m.nn for k in range(m.nn))],head=(TW+tw+2*w,hd),tail=[(ph((j+.5)*L,t),m.sag[j]) for j in range(m.nt)],root=(xs[i]-mx,0,zs[i]+V*t))
    tall=pts((0,10),(.15,44),(.34,90),(.6,97),(.82,76),(1,28)); m.bake('glide',TG,lambda t:ride(t,tall,-7),.0435,jaw=JAW2((0,4),(TG,4)),**hood((0,1.06),(TG,1.06))); print('2안 이동 속도',round(V,2),'칸/초')
    lean=pts((0,10),(.15,50),(.34,106),(.6,118),(.82,98),(1,48)); snap=pts((0,10),(.15,40),(.34,66),(.6,62),(.82,40),(1,4)); G=lambda p,h:ride(0,p,h)
    def cast(t): return mixp(mixp(mixp(G(tall,-7),G(lean,12),sm(0,.34,t)),G(snap,10),sm(.4,.49,t)),G(tall,-7),sm(.56,.9,t))
    m.bake('cast',.9,cast,.03,jaw=JAW2((0,4),(.34,22),(.46,70),(.6,54),(.78,4),(.9,4)),**hood((0,1.06),(.34,1.3),(.5,1.1),(.9,1.06)))
    for b in list(m.anim['cast']['tracks']):
        if b=='root' or b[0]=='t' and b[1:].isdigit(): del m.anim['cast']['tracks'][b]          # 윗몸만 덮어쓴다
    # ---- 2안. 감기: 꼬리를 올가미처럼 말아 올려 두 번 조여 보인 뒤, 낮게 달려들어 감는다
    Z0=-128
    def lasso(t):
        g=sm(.1,.7,t); pul=22*max(0,math.sin((t-.6)*9))*(t>.6); sway=(5+11*g)*math.sin(t*7.5)
        d=m.pose(lambda s:sway*s,pts((0,4),(.15,44),(.34,100),(.6,110),(.82,88),(1,34)),(sway*.5,-6),lambda s:30*math.sin(4*s)*(1-g*.4),lambda s:-(300+pul)*g*sm(.3,1,s)*(.4+.6*s)); p=helix(1)(Z0); d['root']=(p[0],p[1]-m.H,p[2]); return d
    def wind2(t):
        if t>=2.75: return wind(t-1.25)
        e=max(0,min(1,(t-1.3)/1.45)); e=e*e*(3-2*e)*.6+e*.4; k=sm(.45,1,e); d=m.follow(helix(1),Z0+(180-Z0+2)*e); Nn=len(d['neck']); y=d['neck'][-1][0]; wv=lambda i:16*math.sin(i*.75-t*12)*(1-sm(.3,.7,e))
        d['neck']=[(a+wv(-i)*.5,p+52*sm(.55,1,(i+1)/Nn)*k+10*(1-k)*(i in(1,2))-10*(1-k)*(i in(7,8))) for i,(a,p) in enumerate(d['neck'])]; d['head']=(y+40*k,-4+6*math.sin(1.5*3)*k); d['tail']=[(a+wv(j),p+s_) for j,((a,p),s_) in enumerate(zip(d['tail'],m.sag))]
        return mixp(lasso(t),d,sm(1.15,1.45,t))
    m.bake('coil2',5.2,wind2,.05,jaw=JAW2((0,0),(.8,18),(1.25,34),(1.6,20),(2.6,6),(3.2,66),(3.35,66),(3.43,10),(3.85,10),(4.25,30),(5.2,0)),tongue=tong(5.2,.3,4.5),**hood((0,1),(.7,1.34),(1.1,1.34),(1.5,.34),(2.65,.34),(3.15,.7),(4.65,.7),(5.2,.5)))
    # ---- 3안. 감기: 후드를 확 펴고 울부짖은 뒤, 사람 둘레를 소용돌이처럼 돌며 좁혀 들어가 뛰어 감는다
    FI=np.linspace(-9.2,0,900); RR=r+10*FI**2/(np.abs(FI)+1.2); PX=RR*np.cos(FI); PZ=-RR*np.sin(FI); AL=np.concatenate([[0],np.cumsum(np.hypot(np.diff(PX),np.diff(PZ)))]); AL-=AL[-1]
    def spiral(a):
        if a>=0: return helix(1)(a)
        if a<AL[0]: f=FI[0]; return (PX[0]-(AL[0]-a)*-math.sin(f),m.H,PZ[0]-(AL[0]-a)*-math.cos(f))
        u=(a+175)/165; return (float(np.interp(a,AL,PX)),m.H+(26*4*u*(1-u) if 0<u<1 else 0),float(np.interp(a,AL,PZ)))
    A0=float(AL[0])+165; crouch=pts((0,6),(.15,40),(.34,70),(.6,60),(.82,36),(1,8)); roar=pts((0,8),(.15,54),(.34,110),(.6,126),(.82,100),(1,46)); glideup=pts((0,8),(.15,34),(.34,66),(.6,70),(.82,46),(1,10))
    def wind3(t):
        if t>=2.4: return wind(t-.9)
        e=max(0,(t-.62)/1.78); e=e*e*(1.6-.6*e); a=A0-16*sm(0,.2,t)*(1-sm(.5,.7,t))+(182-A0)*e; k=sm(-90,180,a); d=m.follow(spiral,a); N=len(d['neck']); y=d['neck'][-1][0]
        c1=sm(0,.18,t); c2=sm(.2,.34,t); c3=sm(.55,.75,t); up=1-sm(-230,-120,a); shake=5*math.sin(t*52)*(.34<t<.6)
        d['neck']=[(yw+(40*((i+1)/N))*up+shake*(i/N),p_+52*sm(.55,1,(i+1)/N)*k+up*((crouch(u)*c1*(1-c2)+roar(u)*c2*(1-c3)+glideup(u)*max(1-c1,c3)))) for i,(yw,p_) in enumerate(d['neck']) for u in((i+.6)/N,)]
        d['head']=(y+40*k+62*up,(16*c2*(1-c3)-6)*up+(-4+6*math.sin(4.5))*k); d['tail']=[(q_,p_+s_-(34*sm(.45,1,(j+1)/m.nt)*c2*(1-c3))) for j,((q_,p_),s_) in enumerate(zip(d['tail'],m.sag))]; return d
    m.bake('coil3',4.9,wind3,.035,jaw=JAW2((0,0),(.2,8),(.34,78),(.58,70),(.75,22),(1.9,30),(2.3,6),(2.85,66),(3,66),(3.08,10),(3.5,10),(3.9,30),(4.9,0)),tongue=H((0,1,1,.01),(4.9,1,1,.01)),**hood((0,1),(.18,.55),(.32,1.5),(.58,1.45),(.8,1.1),(1.7,1.1),(2.15,.34),(2.8,.7),(4.3,.7),(4.9,.5)))
    m.save(OUT)

# ================================================================ 4. 거대 뱀
def giant():
    m=Serpent('snake_4_giant',1024,512,seed=6); n=vnoise(20); n2=vnoise(31); L=12
    def rock(th,sg,l,a,moss=1,glow=1):
        r=int(l//6); a2=sg*a+(r%2)*4+400; c=int(a2//8); u=a2%8; j=l%6; v=(c*37+r*91)%17/17; edge=abs(u-4)*.8+max(0,j-2.5)*1.0
        i=3.6-th/90*.9+v*1.1+(1 if j<1 else 0)-(1.9 if edge>4.4 else 0)+(n(l*.1,a*.1+9)-.5)*1.2
        if glow and edge>4.6 and n2(l*.09,sg*a*.12+20)>.6: return lit(CRK[1 if n(l*.6,a*.6)>.5 else 0])
        if moss and th<96 and n(l*.07+5,sg*a*.11+30)>.6+th*.0016: return cl(MO,1.3+(j<1)*.6+n2(l*.7,a*.7)*.9)
        return cl(TL,1.6) if edge>5.2 else cl(RK,i)
    def col(th,sg,l,a):
        if th>120: return cl(BE,1.9-(int(l)%6==5)*1.4+(int(l)%6==0)*.5-(th<128)*.7)
        return rock(th,sg,l,a)
    R=pts((0,19),(.08,18),(.25,23),(.45,27),(.62,25),(.8,17),(.93,8),(1,2)); m.body(L,12,24,R,col,.92,2)
    bone=lambda b:lambda f,x,y,w,h:cl(RK,b+(1 if y==0 else 0)-(h-1-y<2)*.8+m.n(.2)*.4)
    # 등 가시: 앞은 낮고 뒤로 누운 돌 지느러미. 몸이 굵은 곳일수록 크다
    for i in range(36):
        if i%2 or i>30: continue
        g,z=('n%d'%(12-i),-L*(12-i)) if i<12 else ('t%d'%(i-11),L*(i-12)); W=R((i+.5)/36); top=m.H+W*.46; k=W/27*(1 if i>1 else .6)
        for q,(dz,d,h,w) in enumerate(((1,12,4,4),(5,11,4,3),(9,9,4,2),(13,6,3,1))):
            h=max(1,round(h*k)); m.C(f'spine{i}_{q}',g,(-w/2,top-1+sum(max(1,round(4*k)) for _ in range(q)),z+dz),(w,h,max(3,round(d*k))),bone(3.2+q*.6),0,share=f'sp{q}')
    def hc(k,w,h):
        def c(th,sg,l,a):
            if th>108: return cl(BE,2-(k%2)*.7)
            if 84<th<=100: return cl(RK,1)
            if th<62 and n(k*1.7+3,sg*a*.16+12)>.64: return cl(MO,1.5+n2(k*3,a)*1)
            return cl(RK,4.5-th/90*1.2-((int(a)+k*3)%9==0)*1.7+(n(k*2.1,a*.4)-.5)*1.2)
        return c
    m.head([(5,22,17,.5),(6,30,20,1.6),(7,34,22,2.4),(6,31,20,2.2),(6,26,17,1.2),(6,22,14,.2),(5,18,12,-.5),(3,13,9,-1),(1,8,6,-1.4)],hc,[(12,28,6,-5),(12,24,5,-4.6),(10,19,4,-4.4),(6,14,3,-4.2)],lambda f,x,y,w,h:cl(RK,3-(y==h-1)*1.2-(x%7==0)*1) if f!='down' else cl(BE,1.8-(y%5==4)))
    eye(m,13.7,m.H+2.4,m.z-24.5,8,6,YE,1,1)
    for sd in(-1,1):
        g='brow%d'%(sd+1); m.G(g,'head',(sd*13,m.H+11,m.z-14),(-7,sd*13,0)); m.C(g,g,(sd*13-4,m.H+7.5,m.z-29),(8,4,17),bone(4),0,share='brow'); m.C(g+'b',g,(sd*13-3,m.H+11,m.z-23),(6,2,12),bone(4.6),0,share='browb')
        par='head'; px,py,pz=sd*10,m.H+10,m.z-7
        for q,(w,d,ax,ay) in enumerate(((9,11,14,20),(8,11,-14,6),(6,11,-18,-4),(5,10,-20,-10),(3,9,-20,-12),(2,7,-16,-10))):     # 뒤로 휘어 올라가는 뿔
            h='horn%d_%d'%(sd+1,q); m.G(h,par,(px,py,pz),(ax,sd*ay,0)); m.C(h,h,(px-w/2,py-w/2,pz-1),(w,w,d+2),lambda f,x,y,w_,h_,q=q:cl(BONE,1.8+q*.45-((h_-1-y if f in('up','down') else fr(f,x,w_))%4==3)*1.1+(f=='up')*.6),0,share='horn%d'%q); par=h; pz+=d
        for q,(z,h,x) in enumerate(((-12,5,11.5),(-20,6,9.6),(-27,5,7.6))): m.C('tooth%d_%d'%(sd+1,q),'head',(sd*x-1,m.H-6-h,m.z+z-4),(2,h,2),m.plain(BONE,4,.2),.1,share='tooth%d'%q); 
        m.C('fang%d'%(sd+1),'head',(sd*5.6-1.5,m.H-16,m.nose+4),(3,11,3),m.plain(BONE,4.2,.1),0,share='fang'); m.C('fangt%d'%(sd+1),'head',(sd*5.6-.5,m.H-19,m.nose+5),(1,4,1),m.plain(BONE,4.4,0),.2,share='fangt')
        m.C('low%d'%(sd+1),'jaw',(sd*7-1,m.H-5,m.jz+4),(2,7,2),m.plain(BONE,3.8,.2),.1,share='low')
    m.C('nos','head',(-5,m.H+.6,m.nose+1),(10,3,3),lambda f,x,y,w,h:K if f=='north' and x in(1,2,7,8) and y<2 else RK[4]); m.tongue(5,30,-4)
    T=4; sw=lambda t:math.sin(2*math.pi*t/T); coil=pts((0,50),(.2,122),(.4,200),(.6,268),(.8,326),(1,390))
    I=lambda t:m.pose(lambda s:6*s*sw(t),pts((0,2),(.14,34),(.34,84),(.56,100+2*sw(t)),(.78,84),(.92,48),(1,24)),(5*sw(t),-9),lambda s:coil(s)+2.5*math.sin(2*math.pi*t/T-s*5))
    m.bake('idle',T,I,.1,tongue=tong(T,1,2.8),jaw=JAW2((0,3),(2,8),(T,3))); m.slither(1.7,205,42,nod=9,tongue=tong(1.7,.5),jaw=JAW2((0,4),(1.7,4)))
    q=I(0); dig=m.pose(lambda s:0,pts((0,4),(.18,56),(.4,44),(.65,-8),(1,-52)),(0,-40),coil,root=(0,0,-14)); lift=m.pose(lambda s:0,pts((0,4),(.14,40),(.34,88),(.56,102),(.78,88),(1,40)),(0,8),coil)
    cock=m.pose(lambda s:0,pts((0,4),(.14,50),(.34,112),(.56,130),(.78,118),(1,74)),(0,40),coil,root=(0,0,16)); whip=m.pose(lambda s:0,pts((0,4),(.18,52),(.42,62),(.7,40),(1,2)),(0,-14),coil,root=(0,0,-22))
    def throw(t):          # 0.8초에 바위를 물고, 들어 올려 2.4초까지 뒤로 젖혀 겨눈 뒤 던진다
        d=mixp(mixp(mixp(mixp(mixp(q,dig,sm(0,.75,t)),lift,sm(.95,1.6,t)),cock,sm(1.6,2.1,t)),whip,sm(2.4,2.62,t)),q,sm(3,4,t)); w=.8*math.sin(t*40)*(2.1<t<2.4)+2*math.sin(t*34)*(.8<t<1.05); d['neck']=[(y+w*i/12,p) for i,(y,p) in enumerate(d['neck'])]; return d
    m.bake('throw',4.4,throw,.05,jaw=JAW2((0,3),(.5,52),(.72,56),(.85,34),(2.44,34),(2.54,60),(3,30),(3.5,3),(4.4,3)),tongue=H((0,1,1,.01),(4.4,1,1,.01)))
    A=74
    def arc(a):
        if a<0: return (0,a,A)
        k=a/A
        return (0,A*1.15*math.sin(k),A*math.cos(k)) if k<math.pi else (0,-(a-math.pi*A),-A)
    nh=L*12+44; tl=L*24; TB=3.6
    def burst(t):
        u=sm(.7,3.3,t)*.35+max(0,min(1,(t-.7)/2.5))*.65; return m.follow(arc,-nh-20+(math.pi*A+tl+nh+60)*u,True)
    m.bake('burst',TB,burst,.04,jaw=JAW2((0,0),(.75,46),(1.25,54),(1.55,4),(TB,0)),tongue=H((0,1,1,.01),(TB,1,1,.01)))
    wind=m.pose(pts((0,10),(.5,22),(1,-8)),pts((0,4),(.14,32),(.4,72),(.7,82),(1,40)),(0,-4),lambda s:44+66*s,lambda s:-16*sm(.3,1,s)); out=m.pose(pts((0,-14),(.5,-28),(1,-4)),pts((0,4),(.14,30),(.4,66),(.7,74),(1,34)),(0,-6),lambda s:252-30*s)
    def sweep(t):          # 1.2초 동안 꼬리를 뒤로 감아 들고 끝을 떨다가, 바닥에 붙여 앞을 쓸고, 그대로 돌며 다시 똬리를 튼다
        d=mixp(q,wind,sm(0,.9,t)); g=mixp(d,out,sm(1.25,1.95,t)); g['tail']=[(a[0]+(b[0]-a[0])*sm(1.25+.2*j/24,1.85+.3*j/24,t)+3*(j/24)**2*math.sin(t*44)*(.7<t<1.2),a[1]+(b[1]-a[1])*sm(1.2,1.4,t)) for j,(a,b) in enumerate(zip(d['tail'],out['tail']))]
        end=dict(q,tail=[(y+360,p) for y,p in q['tail']]); return mixp(g,end,sm(2.4,4.1,t))
    x=0
    for ti in range(120,240):
        t=ti/100; d=sweep(t); px=pz=0; best=None
        for (yw,_) in d['tail']:
            nx,nz=px+L*sin(yw),pz+L*cos(yw)
            if nz<0 and px*nx<=0 and px!=nx: best=pz
            px,pz=nx,nz
        if best is not None and best<-120: print('꼬리가 앞을 지나는 때',t,round(best))
    m.bake('sweep',4.2,sweep,.05,jaw=JAW2((0,3),(1,34),(1.9,34),(2.5,3),(4.2,3)),tongue=H((0,1,1,.01),(4.2,1,1,.01))); 
    def quake(t):          # 몸을 높이 세웠다가 머리로 땅을 내리찍는다
        d=mixp(mixp(mixp(q,cock,sm(0,.62,t)),dig,sm(.74,.88,t)),q,sm(1.5,2.6,t)); w=1.6*math.sin(t*44)*(.45<t<.72)+2.4*math.sin(t*50)*max(0,1-abs(t-.95)*6); d['neck']=[(y+w*i/12,p) for i,(y,p) in enumerate(d['neck'])]; return d
    m.bake('quake',5.4,quake,.04,jaw=JAW2((0,3),(.5,56),(.74,60),(.88,8),(1.4,8),(1.9,50),(2.8,40),(3.4,3),(5.4,3)),tongue=H((0,1,1,.01),(5.4,1,1,.01))); m.save(OUT)
if __name__=='__main__':
    for f in(baby,viper,cobra,giant): f()
