"""메두사의 돌 부하 셋: 골렘, 멧돼지, 병사. 실행: python3 stone.py <결과 폴더> [이름...]
몸은 조각(piece)으로 나뉘어 있고 틈에서 초록빛이 샌다. 조각마다 묶음이 있어서 걸을 때 떨어졌다 붙고, 죽으면 하나씩 무너진다.
동작: statue wake idle walk attack break"""
from kit import *
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'
MB=ramp('34383a 5a5e5c 84867e aaa99c ccc9b8 e6e2d0 faf6e8'); BS=ramp('1a1e22 30363a 4a5254 687270 8a948c acb4a6 ced4c2'); SD=ramp('2c2620 4c4034 6e5e4a 928068 b4a284 d2c2a0 eee2c4')
MO=ramp('1c3a18 30581e 4c7c28 74a438 a4cc54'); GL=ramp('0c5c24 1c8c34 38bc40 b4f468'); glow=lambda i:lit(GL[int(clamp(0,3,i))])
@lru_cache(None)
def cell(X,Y,Z,sd): r=random.Random(hash((X,Y,Z,sd))); return X+r.random(),Y+r.random(),Z+r.random(),r.random()
@lru_cache(None)
def wor(x,y,z,sd):
    """가장 가까운 조각까지의 거리 둘과 그 조각의 번호"""
    A=[(9,0)]*2; X,Y,Z=(math.floor(v-.5) for v in(x,y,z))
    for i in(0,1):
        for j in(0,1):
            for k in(0,1): c=cell(X+i,Y+j,Z+k,sd); A.append((math.dist((x,y,z),c[:3]),c[3]))
    A.sort(); return A[0][0],A[1][0],A[0][1],A[1][1]
class Stone(K):
    def __init__(s,name,rp,seed,moss=.2,cs_=9,light=.22): super().__init__(name,seed); s.rp=rp; s.sd=seed; s.moss=moss; s.cz=cs_; s.lt=light; s.pc=[]; s.rnd=random.Random(seed); s.fl=[]
    def mat(s,b=3,moss=None,light=None,rp=None,plain=False):
        """깨진 돌: 3차원 자리로 금을 그어서 이어진 상자들 위로 금이 지나간다"""
        rp=rp or s.rp; mo=s.moss if moss is None else moss; lt=s.lt if light is None else light
        def p(x,y,z,nx,ny,nz,i,j):
            # 옆 픽셀과 조각이 다르면 그 사이가 금이다. 그래서 금은 어디서나 한 픽셀이다
            at=lambda X,Y,Z:wor(round(X/s.cz+.2*sn(Y*.5),3),round(Y/s.cz+.2*sn(X*.45+Z*.4),3),round(Z/s.cz+.2*sn(Y*.6),3),s.sd)[2]
            A,B_=((0,1,0),(0,0,1)) if nx else ((1,0,0),(0,0,1)) if ny else ((1,0,0),(0,1,0)); u=at(x,y,z); e=9
            for d in(() if plain else (A,B_)):
                v=at(x+d[0],y+d[1],z+d[2])
                if v!=u: return glow(2.4 if (i+j)%3 else 3) if (u*7+v*7)%1<lt else rp[1]
                v=at(x-d[0],y-d[1],z-d[2])
                if v!=u: e=2 if (u*7+v*7)%1>=lt else 0
            if e==0: return rp[2]
            n=vn(x*.33+9,y*.33,z*.33)
            if n+ny*.16>1-mo and ny>=0: return sh(MO,1.4+2.6*(n-.5)+ny*1.2,i,j)
            return sh(rp,b+(u-.5)*1.1+ny*.95+(nz<0)*.3-(nx!=0)*.25-(nz>0)*.2+(vn(x*.7,y*.7,z*.7)-.5)*1.7+(.8 if e<2.5 else 0),i,j)
        return p
    def J(s,n,p,at): return s.G(n,p,at)
    def P(s,n,joint,c,rot=(0,0,0),w=1.):
        """무너질 때 따로 떨어지는 조각"""
        s.G(n,joint,c,rot); s.pc.append((n,joint,c,rot,w)); return n
    def rock(s,g,c,r,fn=None,n=4,tilt=24,seed=0):
        """기울기가 저마다 다른 상자를 겹쳐 모난 바윗덩이를 만든다"""
        fn=fn or s.mat(); q=random.Random(s.sd*31+seed); e=lambda v:max(2,2*round(v))
        sh_=((.98,.7,.7),(.72,.98,.72),(.7,.72,.98),(.84,.84,.84),(.6,.9,.9),(.9,.6,.88))
        for k in range(n):
            a=s.G(f'{g}_r{k}',g,c,tuple(q.uniform(-tilt,tilt) if k else q.uniform(-4,4) for _ in range(3))); w,h,d=(e(r[v]*sh_[k][v]) for v in range(3)); s.B(a,c[0]-w/2,c[1]-h/2,c[2]-d/2,w,h,d,fn,.02*k)
    def shard(s,g,n,at,rot,l,w,fn=None,d=None):
        """끝이 뾰족한 돌 조각"""
        fn=fn or s.mat(3.6); x,y,z=at; a=s.G(n,g,at,rot); d=d or w; y0=y
        for k,(f,v) in enumerate(((.42,1),(.3,.72),(.2,.46),(.14,.24))): h=max(1,round(l*f)); W1=max(1,round(w*v)); D1=max(1,round(d*v)); s.B(a,x-W1/2,y0-(.2 if k else 0),z-D1/2,W1,h,D1,fn,.01*k); y0+=h
        return a
    def core(s,g,c,r,n=2):
        for k in range(n): a=s.G(f'{g}_c{k}_{len(s.piv)}',g,c,(33*k,45*k,28*k)); w=2*round(r); s.B(a,c[0]-w/2,c[1]-w/2,c[2]-w/2,w,w,w,lambda x,y,z,nx,ny,nz,i,j: glow(1.2+(ny>0)+1.3*((i*3+j*5)%7<2)),0,f'co{w}')
    def tuft(s,g,at,seed=0,n=5):
        q=random.Random(seed)
        for k in range(n): s.blade(f'{g}_tf{seed}_{k}',g,(at[0]+q.uniform(-2.5,2.5),at[1]-.5,at[2]+q.uniform(-2,2)),(q.uniform(-34,34),q.uniform(0,180),q.uniform(-34,34)),3,[(q.choice((4,5,6)),0)],MO,POINT,'leaf',True,1,4,share=f'tf{k%3}')
    def chips(s,L):
        """몸 둘레에 떠 있다가 떨어지고 다시 떠오르는 부스러기. L=[(붙은 자리, 크기)]"""
        for k,(c,w) in enumerate(L):
            g=s.G(f'ch{k}','b',c,(s.rnd.uniform(-40,40),s.rnd.uniform(0,90),s.rnd.uniform(-40,40))); s.B(g,c[0]-w/2,c[1]-w/2,c[2]-w/2,w,max(1,w-1),w,s.mat(3.4,light=0),0,f'chip{w}_{k%2}'); s.fl.append((g,c,w))
    def fly(s,k=1,amp=1,fall=1.):
        """부스러기의 움직임. 한 바퀴에 k번 떨어진다"""
        for i,(g,c,w) in enumerate(s.fl):
            def f(t,i=i,c=c,w=w):
                u=(t/s.L*k+i*.381)%1; o=1.5+i%3
                if u<.5 or not fall: return (0,sn(TAU*t/s.L*k+i)*1.2*amp,0),1
                v=(u-.5)/.5; h=c[1]-w/2
                if v<.4: q=(v/.4)**2; return (c[0]*.18*q*o*.4,-h*q,c[2]*.12*q),1
                if v<.52: q=(v-.4)/.12; return (c[0]*.18*o*.4,-h+3*sn(pi*q),c[2]*.12),1
                q=sm(.6,1,v); return ((c[0]*.18*o*.4)*(1-q),-h*(1-q),c[2]*.12*(1-q)),1-.6*sn(pi*q)
            s.mv(g,lambda t,i=i:(90*sn(TAU*t/s.L*k+i)*.5,(360*((t/s.L*k+i*.381)%1)),40*sn(TAU*t/s.L*k+i*2)),lambda t,f=f:f(t)[0],lambda t,f=f:max(.01,f(t)[1]))
    def quake(s,amp,ph=0):
        """조각들이 틈을 벌렸다 좁힌다. amp(t)는 벌어지는 거리"""
        for i,(n,j,c,r,w) in enumerate(s.pc):
            o=s.piv[j]; d=nrm((c[0]-o[0]+.01*i,c[1]-o[1],c[2]-o[2])); s.mv(n,pos=lambda t,d=d,i=i:tuple(d[q]*amp(t,i) for q in range(3)))
    def collapse(s,joints,start,L=2.6,order=None):
        """무너지기: 관절은 바로 서고, 조각은 위에서부터 시차를 두고 떨어져 한 번 튕긴다"""
        s.clip('break',L,20); q=random.Random(s.sd)
        for j,(r0,p0) in joints.items(): s.mv(j,lambda t,r0=r0:tuple(v*(1-sm(.1,.5,t))+(3*sn(t*60)*(t<.5) if any(r0) or j=='body' else 0)*.5 for v in r0),(lambda t,p0=p0:tuple(v*(1-sm(.1,.5,t)) for v in p0)) if any(p0) else None)
        top=max(c[1] for _,_,c,_,_ in s.pc)
        for i,(n,j,c,r,w) in enumerate(s.pc):
            t0=.35+.75*(1-c[1]/top)+q.uniform(0,.2); h=c[1]-w; T=math.sqrt(2*max(1,h)/420); a=math.atan2(c[0]+q.uniform(-6,6),c[2]+q.uniform(-6,6)); v=q.uniform(10,22)+abs(c[0])*.4; spin=(q.choice((-1,1))*q.choice((80,95,170)),q.uniform(-60,60),q.choice((-1,1))*q.choice((20,75,90)))
            if n.startswith('cp'): spin=(-78,0,q.uniform(-20,20)); h=c[1]-2; v=4
            def f(t,t0=t0,T=T,h=h,a=a,v=v):
                u=t-t0
                if u<0: return 0,0,0,0
                k=min(1,u/T); B2=.26; b=clamp(0,1,(u-T)/B2) if u>T else 0; d=v*(T*k+.16*b); return sn(a)*d,(-h*k*k if u<T else -h+(3.4*4*b*(1-b))),cs(a)*d,(k*.8+.2*b)
            s.mv(n,lambda t,f=f,sp=spin:tuple(x*f(t)[3] for x in sp),lambda t,f=f:f(t)[:3])
        for g,c,w in s.fl: s.mv(g,scale=lambda t:max(.01,1-sm(0,.3,t)))
        for e in s.eyes_: s.mv(e,scale=lambda t:max(.01,1-sm(.3,.5,t)))
        for e in s.cores: s.mv(e,scale=lambda t:max(.01,(1+.5*sm(0,.35,t))*(1-sm(.4,.62,t))))
    eyes_=(); cores=()
    def eyeon(s,a=None):
        for e in s.eyes_: s.mv(e,scale=(lambda t:.01) if a is None else (lambda t:1. if t>a+.35 else (1. if (t>a and t<a+.1) or (t>a+.2) else .01)))
        for e in s.cores: s.mv(e,scale=(lambda t:.01) if a is None else (lambda t:max(.01,sm(a,a+.5,t)*(1+.25*sn(t*9)*(1-sm(a+1,a+1.6,t))))))
def pose(s,J,fn):
    """fn(t) → {관절: 각도}, 'pos'는 몸 전체의 자리"""
    ks=set()
    for q in range(9): ks|=set(fn(s.L*q/8))
    for k in ks:
        if k=='pos': s.mv('b',pos=lambda t:fn(t).get('pos',(0,0,0)))
        else: s.mv(k,lambda t,k=k:tuple(fn(t).get(k,(0,0,0))))
def seq(*ks):
    """(시각, {관절: 각도})를 부드럽게 잇는다"""
    al={b for _,p in ks for b in p}
    def f(t):
        for (a,p),(b,q) in zip(ks,ks[1:]):
            if t<=b: u=sm(a,b,t); return {n:tuple(lerp(x,y,u) for x,y in zip(p.get(n,(0,0,0)),q.get(n,(0,0,0)))) for n in al}
        return {n:tuple(ks[-1][1].get(n,(0,0,0))) for n in al}
    return f
def two(f,**k):
    """좌우 대칭 관절: 이름 앞의 r_, l_"""
    return k
def legs(s,t,T,stride,lift,l1,l2,hip,k=1,duty=.62,foot=True,bob=0,ph=(0,.5),names=(('r_leg','r_shin','r_foot'),('l_leg','l_shin','l_foot'))):
    """발이 땅에서 미끄러지지 않게 다리 각도를 푼다"""
    o={}
    for (a,b,c),h in zip(names,ph): F,H=step(t/T+h,stride,lift,duty); x,y=ik(F,hip+bob-H,l1,l2,k); p=(t/T+h)%1; o[a]=(x,0,0); o[b]=(y-x,0,0); o[c]=(-y+(-26*sm(duty-.12,duty,p)*(1-sm(duty,duty+.2,p))+14*sm(duty+.2,.97,p)*(1-sm(.97,1,p)) if foot else 0),0,0)
    return o

def golem():
    """돌 골렘: 무너진 신전의 거인상. 가슴이 갈라져 속의 빛이 보이고, 오른팔은 부러진 기둥이다"""
    s=Stone('golem',BS,8,.24,17,.24); M=s.mat; J=s.J; P=s.P; mk=s.mat(3.6,plain=True)
    J('body','b',(0,36,0)); J('chest','body',(0,46,0)); J('head','chest',(0,70,-7))
    # 다리: 허벅지, 정강이, 넓은 발
    for d,q in(('r',1),('l',-1)):
        x=q*9.5; J(d+'_leg','b',(x,34,0)); J(d+'_shin',d+'_leg',(x,19,0)); J(d+'_foot',d+'_shin',(x,5,0)); s.core(d+'_shin',(x,19.5,1),3.4)
        s.rock(P(d+'_p1',d+'_leg',(x,27,0),w=6),(x,27,0),(7,8,7.5),n=4,seed=q+3); s.rock(P(d+'_p2',d+'_shin',(x,12,0),w=6),(x,12,0),(6.5,7,7),n=4,seed=q+5)
        g=P(d+'_p3',d+'_shin',(x,17,-6),(-10,0,0),3); s.B(g,x-4,13,-9,8,8,4,mk); s.B(g,x-3,12,-8.6,6,10,3,mk,.02)     # 무릎 판
        g=P(d+'_p4',d+'_foot',(x,3.5,-2),w=3.5); s.B(g,x-8,0,-9,16,6,16,M(2.8)); s.B(g,x-7,5,-6,14,3,11,M(3.2))
        for k in(-1,0,1): a=s.G(f'{d}_toe{k}',g,(x+k*5,2.5,-9),(0,-k*7*1,0)); s.B(a,x+k*5-2.5,0,-13,5,5,6,mk,.05)
    # 허리와 가슴: 가슴은 두 덩이로 갈라져 있다
    s.rock(P('waist','body',(0,39,0),w=6),(0,39,0),(10,6.5,8),n=4,seed=11); s.core('chest',(0,55,-2),8,3); s.core('chest',(1,63,-3),5)
    for n,c,r,z in(('cR',(11,55,-1),(11,13,12),0),('cL',(-11,57,-1),(11,12,12.5),0)): s.rock(P(n,'chest',c,(0,0,-6 if c[0]>0 else 5),10),c,r,n=5,tilt=17,seed=int(c[0]))
    s.rock(P('bk','chest',(0,60,8),w=8),(0,60,8),(15,10,7),n=5,tilt=20,seed=17)
    for n,c,sz,ro in(('pR',(9.5,57,-12.6),(13,12,4),(-8,-9,-9)),('pL',(-9.5,59,-12.8),(13,10,4),(-8,10,8)),('ab1',(5.5,46,-9),(9,7,4),(4,-8,3)),('ab2',(-5.5,45,-9),(8,7,4),(4,8,-5))):   # 가슴과 배의 판
        g=P(n,'chest',c,ro,3); w,h,d=sz; s.B(g,c[0]-w/2,c[1]-h/2,c[2]-d/2,w,h,d,M(3.7)); s.B(g,c[0]-w/2+1,c[1]-h/2-1,c[2]-d/2+.5,w-2,h+2,d-1,M(3.3),.02)
    # 왼팔: 바위 주먹
    x=-26; J('l_arm','chest',(x,64,0)); J('l_fore','l_arm',(x-1,45,0)); s.rock(P('lsh','l_arm',(x,65,0),w=8),(x,65,0),(10,9,10),n=5,seed=21); s.core('l_arm',(x,56,0),4); s.rock(P('lup','l_arm',(x,51,0),w=6),(x,51,0),(6,6,6.5),n=4,seed=22); s.core('l_fore',(x-1,44.5,0),3.6)
    s.rock(P('lfo','l_fore',(x-1,35,0),w=8),(x-1,35,0),(8,9.5,8.5),n=5,seed=23); g=P('lfi','l_fore',(x-1,22,0),w=6); s.rock(g,(x-1,23,0),(9,6,9),n=4,seed=24)
    for k in range(4): a=s.G(f'lk{k}',g,(x-6,21,-6+k*4.2),(0,0,8)); s.B(a,x-9,15.5,-8+k*4.2,5,9,4,mk,.04); s.B(a,x-6.5,14,-8+k*4.2,7,5,4,M(3),.02)
    a=s.G('lth',g,(x+6,23,-6),(20,0,-20)); s.B(a,x+4,17,-9,4,9,5,mk)
    # 오른팔: 신전의 부러진 기둥
    x=26; J('r_arm','chest',(x,64,0)); J('r_fore','r_arm',(x+1,46,0)); s.rock(P('rsh','r_arm',(x,66,0),w=8),(x,66,0),(11,10,11),n=5,seed=31); s.core('r_arm',(x,56,0),4); s.rock(P('rup','r_arm',(x,52,0),w=6),(x,52,0),(6.5,6,7),n=4,seed=32); s.core('r_fore',(x+1,46,0),3.6)
    def col(cx,cz):
        def p(x,y,z,nx,ny,nz,i,j):
            q=wor(round(x/12,3),round(y/12,3),round(z/12,3),77); e=(q[1]-q[0])*12
            if e<1: return glow(2) if (q[2]+q[3])%1<.3 else MB[0]
            if ny: return sh(MB,3.4+ny*1.2-(1.2 if int(math.hypot(x-cx,z-cz))%4==0 else 0),i,j)
            return sh(MB,(5 if i%3==1 else 3.9 if i%3==2 else 2.4)-(nz>0)*.5-(nx!=0)*.3+(vn(x*.4,y*.4,z*.4)-.5)*1.4,i,j)
        return p
    def drum(g,cx,cy,cz,r,h,fn):
        for a in(0,45): b=s.G(f'{g}_d{a}_{round(cy)}',g,(cx,cy,cz),(0,a,0)); w=2*round(r*.92); s.B(b,cx-w/2,cy-h/2,cz-w/2,w,h,w,fn,.01+a*.0006)
    c=col(x+1,0); g=P('rc1','r_fore',(x+1,37,0),(0,0,4),8); drum(g,x+1,41,0,10,3,c); drum(g,x+1,38,0,9,4,c); drum(g,x+1,33,0,8,8,c)
    g=P('rc2','r_fore',(x+1,22,0),(3,20,-4),8); drum(g,x+1,23.5,0,8.4,11,c)
    for k in range(6): a=60*k; ax,az=polar(6,a); s.shard(g,f'rb{k}',(x+1+ax,19.5,az),(180+q_(k)*9,a,6),6+k%3*2,5,c)
    s.core('r_fore',(x+1,29,0),5)
    # 어깨의 풀과 늘어진 덩굴
    for g,at,sd in(('lsh',(-27,73,1),1),('lsh',(-31,71,-4),2),('rsh',(29,75,2),3),('bk',(4,69,9),4),('bk',(-7,69,6),5)): s.tuft(g,at,sd)
    vn_=[]
    for k,(g,at,n) in enumerate((('rsh',(31,64,-9.6),5),('rsh',(24,62,-11),3),('lsh',(-31,62,-9),4),('cL',(-16,52,-13.4),4))):
        c=s.chain(f'vi{k}_',g,at,[(4,0,(-6,6)[i%2]) for i in range(n)],[1]*n,lambda *q:MO[2+(q[7]%2)]); vn_+=[(b,i,k) for i,b in enumerate(c)]
        for i,b in enumerate(c): s.blade(f'vl{k}_{i}',b,(at[0],at[1]-4*i-1,at[2]-.6),(24,(-40,40)[i%2],(50,-50)[i%2]),4,[(4,0)],MO,ROUND,'leaf',False,1.4,4,share='vl')
    # 머리: 수염 난 거인의 얼굴. 정수리 한쪽이 깨져 나가 속이 빛난다
    hp='skull'; P(hp,'head',(0,77,-8),w=8); F=M(3.9,.05,.12); f2=M(4.6,0,0,plain=True)
    s.B(hp,-7,70,-14,14,13,13,F); s.B(hp,-8,71,-13,16,11,11,F,.02); s.B(hp,-7,82,-13,8,4,11,M(3.6,.5)); s.B(hp,-6,85,-11,5,2,8,M(3.6,.7)); s.core(hp,(4,82.5,-7),3.4)
    s.shard(hp,'crk',(6,82,-10),(10,0,-24),6,4); s.shard(hp,'crk2',(5,82,-4),(-20,30,-14),7,4)
    b=s.G('brow',hp,(0,80,-14)); 
    for q in(1,-1): a=s.G(f'br{q}',b,(q*4,79.6,-14.6),(10,q*-10,q*11)); s.B(a,q*4-4.5,78.2,-17,9,3,4,f2)
    s.B(hp,-1.5,72.6,-17.4,3,7,4,f2); s.B(hp,-2.5,72.4,-18,5,3,4,f2,-.05)                             # 코
    s.B(hp,-6.5,75.6,-14.3,5,2.0 and 3,1,lambda *q:BS[0],.1); s.B(hp,1.5,75.6,-14.3,5,3,1,lambda *q:BS[0],.1); s.G('eyes',hp,(0,77,-14)); s.eyes_=['eyes']
    for q in(1,-1): s.B('eyes',q*4-1.5,75.8,-15,3,2,1,lambda x,y,z,nx,ny,nz,i,j:glow(3 if j==0 else 2),0,'ey')
    for q in(1,-1): a=s.G(f'mu{q}',hp,(q*1,71.6,-15),(0,q*-14,q*-20)); s.B(a,q*3.5-3.5,70,-17,7,3,3,f2,.02)                          # 콧수염
    for k,(bx,l,z,rz) in enumerate(((0,11,-15.6,0),(3.6,9,-15,8),(-3.6,9,-15,-8),(6.8,7,-12.5,14),(-6.8,7,-12.5,-14),(2,8,-13,3),(-2,8,-13,-3))):   # 수염
        g=P(f'be{k}','head',(bx,69,z),(0,0,rz),2); s.B(g,bx-2,71-l,z-1.5,4,l,4,lambda x,y,z,nx,ny,nz,i,j:BS[int(clamp(1,6,round((5.2 if i%2 else 3.9)-(1.3 if j%5==4 else 0)-(nx!=0)*.7+(.6 if j%5==0 else 0))))],.02*k); s.B(g,bx-1,70-l,z-.8,2,2,2,f2)
    s.cores=[g['name'] for g in s.m.groups if '_c' in g['name'] and g['name'].split('_c')[-1][0] in '012' and any(c['share'] and c['share'].startswith('co') and c['group']==g['name'] for c in s.m.cubes)]
    s.chips([((38,58,-8),4),((-39,50,6),4),((17,76,8),3),((-14,78,10),3),((38,36,8),3),((-38,30,-8),3),((12,50,-17),3),((-20,74,-10),2)])
    vines=lambda amp:[s.mv(b,lambda t,i=i,k=k:(amp*3*sn(TAU*t/s.L-i*.7+k),0,amp*5*sn(TAU*t/s.L-i*.7+k*2))) for b,i,k in vn_]
    I=lambda t,w=1:dict(r_arm=(5+2*sn(w*t),0,7+1.5*sn(w*t+1)),l_arm=(4-2*sn(w*t),0,-8-1.5*sn(w*t+1)),r_fore=(16+3*sn(w*t-.7),0,-3),l_fore=(20+3*sn(w*t-.4),0,4),body=(-5+1.2*sn(w*t),0,1.6*sn(w*t*1)),chest=(-4+1.4*sn(w*t-.5),2*sn(w*t),0),head=(8-1.5*sn(w*t-1),-3*sn(w*t),0),r_leg=(6,0,3),r_shin=(-10,0,0),r_foot=(4,0,-3),l_leg=(6,0,-3),l_shin=(-10,0,0),l_foot=(4,0,3),pos=(0,-.4,0))
    T=4; w=TAU/T; s.clip('idle',T,10); pose(s,0,lambda t:I(t,w)); s.quake(lambda t,i:.55+.55*sn(w*t+i*1.7)); s.fly(1,1); vines(1)
    # 걷기: 어깨부터 기울이며 무겁게 내딛고, 디딜 때 조각이 덜컹 벌어졌다 붙는다
    T=1.6; s.clip('walk',T,20); w=TAU/T; hit=lambda t:max(math.exp(-7*((t/T+h)%1)*T*.62) for h in(0,.5))
    def W_(t):
        a=sn(w*t+.4); b=1.6*cs(2*w*t+.6)-1.6-1.2*hit(t); o=legs(s,t,T,26,7,15,14,29,1,.62,True,b); o['r_leg']=(o['r_leg'][0],0,2); o['l_leg']=(o['l_leg'][0],0,-2)
        return {**o,'pos':(-2.6*cs(w*t-.3),b,0),'body':(-9,-9*cs(w*t),4*cs(w*t-.3)),'chest':(-5+2*hit(t),-7*cs(w*t-.4),3*cs(w*t-.8)),'head':(13-3*hit(t),12*cs(w*t-.3),-6*cs(w*t-.7)),'r_arm':(4+24*cs(w*t-.25),0,8),'l_arm':(4-24*cs(w*t-.25),0,-10),'r_fore':(20+10*cs(w*t-.8),0,-4),'l_fore':(24-10*cs(w*t-.8),0,6)}
    pose(s,0,W_); s.quake(lambda t,i:.3+1.5*hit(t-.03*(i%4))); s.fly(1,1); vines(2)
    # 공격: 기둥 팔과 주먹을 모아 치켜들었다가 1초에 내려찍는다
    s.clip('attack',1.8,24); A0=I(0); up=dict(A0,body=(12,0,0),chest=(14,0,0),head=(-6,0,0),r_arm=(158,0,-8),l_arm=(150,0,12),r_fore=(24,0,-14),l_fore=(46,0,20),pos=(0,1.4,2),r_leg=(2,0,3),l_leg=(2,0,-3),r_shin=(-4,0,0),l_shin=(-4,0,0),r_foot=(2,0,0),l_foot=(2,0,0)); dn=dict(A0,body=(-34,0,0),chest=(-20,0,0),head=(34,0,0),r_arm=(76,0,-14),l_arm=(78,0,16),r_fore=(6,0,-6),l_fore=(8,0,10),pos=(0,-5,-3),r_leg=(38,0,4),l_leg=(38,0,-4),r_shin=(-62,0,0),l_shin=(-62,0,0),r_foot=(24,0,0),l_foot=(24,0,0))
    pose(s,0,seq((0,A0),(.55,up),(.86,dict(up,chest=(18,0,0))),(1,dn),(1.08,dict(dn,pos=(0,-3.6,-3))),(1.16,dn),(1.35,dn),(1.8,A0))); s.quake(lambda t,i:.4+1.3*sm(.3,.8,t)*(t<.95)+3.6*max(0,1-abs(t-1.06)/.14)*(.6+.4*(i%3))); s.fly(1,1,0); vines(2)
    wake_(s,dict(body=(6,12,0),chest=(4,6,0),head=(-4,-26,4),r_arm=(70,0,12),r_fore=(58,0,-34),l_arm=(-10,0,-20),l_fore=(30,0,10),r_leg=(16,0,3),r_shin=(-14,0,0),l_leg=(-10,0,-3),l_shin=(-8,0,0),l_foot=(18,0,0)),A0,3,vines)
    s.collapse({k:(v,(0,0,0)) for k,v in A0.items() if k!='pos'},0); s.save(OUT)
q_=lambda k:(-1,.4,1,-.5,.8,-.9)[k%6]
polar=lambda r,a:(sn(rad(a))*r,-cs(rad(a))*r)
def wake_(s,fr,A0,T,extra=lambda a:None):
    """굳은 자세에서 눈과 틈이 켜지고, 떨다가 겉돌을 튕기며 일어선다"""
    s.clip('statue',2,4); pose(s,0,lambda t:fr); s.eyeon(); [s.mv(g,scale=lambda t:.01) for g,_,_ in s.fl]
    s.clip('wake',T,20); shake=lambda t:sm(.6,.8,t)*(1-sm(1.15,1.35,t)); k=T/3; crouch=dict(A0,body=(-30,0,0),head=(-4,0,0),pos=(0,-4,0),**({'chest':(-16,0,0),'r_leg':(34,0,4),'l_leg':(34,0,-4),'r_shin':(-56,0,0),'l_shin':(-56,0,0),'r_foot':(22,0,0),'l_foot':(22,0,0)} if 'r_leg' in A0 else {})); roar=dict(A0,body=(10,0,0),head=(-20,0,0),**({'chest':(12,0,0),'r_arm':(-24,0,40),'l_arm':(-24,0,-40)} if 'r_arm' in A0 else {}))
    f=seq((0,fr),(1.3*k,fr),(1.75*k,crouch),(2.3*k,roar),(T,A0)); j=[b for b in fr if b in('body','chest','head','r_arm','l_arm')]
    pose(s,0,lambda t:{b:tuple(v+(shake(t)*3*sn(t*57+i*2+c) if b in j else 0) for c,v in enumerate(p)) for i,(b,p) in enumerate(f(t).items())}); s.eyeon(.6)
    s.quake(lambda t,i:2.2*shake(t)*abs(sn(t*21+i))+3*max(0,1-abs(t-2.3*k)/.35)); extra(1)
    for i,(g,c,w) in enumerate(s.fl):
        t0=1.25*k+.05*i; s.mv(g,lambda t,i=i,t0=t0:(max(0,t-t0)*200,i*40,max(0,t-t0)*140),lambda t,t0=t0,c=c:(lambda u,b:(c[0]*.5*min(1,u*1.6)*(1-b),(max(-c[1]+1,26*u-150*u*u))*(1-b),c[2]*.6*min(1,u*1.6)*(1-b)))(max(0,t-t0),sm(2.3*k,T-.1,t)),lambda t,t0=t0:1. if t>t0 else .01)

def boar():
    """돌 멧돼지: 등에 돌 가시가 곤두선 큰 몸. 갈라진 틈으로 속불이 보이고, 굽은 엄니가 앞으로 뻗는다"""
    s=Stone('boar',SD,14,.2,14,.26); M=s.mat; J=s.J; P=s.P; J('body','b',(0,20,2)); J('front','body',(0,21,-2)); J('head','front',(0,22,-17))
    s.core('body',(0,20,3),7,3); s.core('front',(0,20,-13),6)
    s.rock(P('ch','front',(0,20,-9),w=9),(0,20,-9),(11.5,11.5,9.5),n=5,tilt=18,seed=1); s.rock(P('hu','front',(0,28,-7),w=6),(0,28,-7),(9,7,9),n=5,tilt=20,seed=2); s.rock(P('ru','body',(0,19,14),w=8),(0,19,14),(10.5,9.5,8.5),n=5,tilt=18,seed=4)
    for q in(1,-1): s.rock(P(f'ri{q}','body',(q*7,20,3.5),(0,0,q*8),5),(q*7,20,3.5),(5,9,6),n=4,tilt=14,seed=6+q); g=P(f'pl{q}','front',(q*10.6,22,-9),(0,q*8,q*-14),3); s.B(g,q*10.6-2,15,-15,4,13,12,M(3.7)); s.B(g,q*10.6-1.5,14,-13.5,3,16,9,M(3.4),.02)
    s.rock(P('sp','body',(0,27,5),w=4),(0,27,5),(7,4,7),n=4,tilt=14,seed=9)
    mn=[]       # 등줄기의 돌 가시
    for k in range(9):
        z=-16+k*4.1; h=(12,16,19,18,16,14,12,10,8)[k]; y=(30,33,34,33.4,31,29.6,28.6,27.4,26)[k]
        for q in((0,) if k%2==0 else (1,-1)): n=s.shard('hu' if k<4 else 'sp' if k<6 else 'ru',f'mn{k}_{q}',(q*3.4,y-3-abs(q)*1.4,z),(34+k*4,q*-12,q*-20),h-abs(q)*2,6 if q==0 else 5,M(4.8,.02,0,plain=True),4); mn.append((n,k,q))
    # 다리
    leg=[]
    for d,z,l in(('f',-9,1),('b',13,-1)):
        for q in(1,-1):
            x=q*7; n=f'{d}{"r" if q>0 else "l"}'; J(n+'_leg','b',(x,16,z)); J(n+'_shin',n+'_leg',(x,9,z)); J(n+'_foot',n+'_shin',(x,2.6,z)); s.rock(P(n+'1',n+'_leg',(x,13,z),w=4),(x,13,z),(4.6,5.6,5),n=4,tilt=16,seed=z+q); g=P(n+'2',n+'_shin',(x,6,z),w=2); s.B(g,x-2.5,2.4,z-2.5,5,8,5,M(3)); s.B(g,x-3,5,z-2,6,4,4,M(3.4),.02); g=P(n+'3',n+'_foot',(x,1.5,z),w=1.5)
            for e in(1,-1): s.B(g,x+e*1.6-1.5,0,z-4,3,3,6,M(1.6,0,0),.03); leg.append(n)
    # 머리: 주둥이로 갈수록 좁아진다
    hd=P('sk','head',(0,20,-23),w=6); F=M(3.6,.08,.3); s.B(hd,-6,14,-27,12,12,11,F); s.B(hd,-7,16,-25,14,9,9,F,.02); s.B(hd,-5,24,-25,10,3,8,F,.03); s.B(hd,-4.5,14,-31,9,8,5,M(3.8,0,.2)); s.B(hd,-3.5,14.4,-35,7,6,5,M(3.9,0,.2)); s.B(hd,-3.5,14.4,-36.4,7,6,2,lambda x,y,z,nx,ny,nz,i,j: SD[0] if nz<0 and j in(2,3) and i in(1,5) else SD[5 if j==0 else 4],.02)
    j=J('jaw','head',(0,14.5,-22)); g=P('jw','jaw',(0,13,-27),w=2); s.B(g,-3.5,11.6,-33,7,3,11,M(2.6,0,.1))
    s.G('eyes',hd,(0,22,-27)); s.eyes_=['eyes']
    for q in(1,-1):
        a=s.G(f'br{q}',hd,(q*4,24.6,-27),(6,q*-12,q*16)); s.B(a,q*4-3.5,23.8,-28.4,7,2,3,M(4.8,0,0,plain=True)); s.B(hd,q*4-1.5,20,-27.4,3,3,1,lambda *z:SD[0]); s.B('eyes',q*4.2-1.5,20.2,-28,3,2,1,lambda x,y,z,nx,ny,nz,i,j:glow(3 if j==0 else 2),.1,'ey')
        s.shard(hd,f'ea{q}',(q*6,25,-19),(24,q*-30,q*-46),(10 if q>0 else 6),6,M(3.4,plain=True),2)
        # 휘어 올라간 엄니. 왼쪽은 끝이 부러졌다
        p=P(f'tu{q}','head',(q*4.4,15.5,-31),(62,q*-34,0),2); y=15.5
        for k,(l,a) in enumerate(((6,0),(6,-30),(5,-34),(5,-30))[:4 if q>0 else 3]):
            n=s.G(f'tk{q}{k}',p,(q*4.4,y,-31),(a,0,0)); w=(4,3,3,2)[k]; s.B(n,q*4.4-w/2,y-.4,-31-w/2,w,l+1,w,lambda x,y,z,nx,ny,nz,i,j:MB[int(clamp(2,6,round(5.4+(nz<0)*.5-(nx!=0)*.5-(j%4==3)*1.3)))]); p=n; y+=l
    tl=s.chain('ta','ru',(0,22,21),[(4,40,0),(4,-20,0),(3,-20,0)],[3,2,2],M(3.4,0,0)); s.tuft('ru',(4,28,14),1); s.tuft('hu',(-6,32,-9),2); s.tuft('ch',(-8,30,-12),3,4)
    s.cores=[c['group'] for c in s.m.cubes if c['share'] and c['share'].startswith('co')]
    s.chips([((15,30,-4),3),((-16,27,8),3),((8,38,8),3),((-7,40,-6),2),((14,14,14),2),((-14,15,-16),2)])
    NM=[(n+'_leg',n+'_shin',n+'_foot') for n in('fr','fl','br','bl')]
    def L4(t,T,st,lf,b,ph,duty): return legs(s,t,T,st,lf,7.2,7.6,13.4,1,duty,True,b,ph,NM)
    def stand(b=0): return L4(0,1,.01,0,b,(.3,.3,.3,.3),.6)
    tail=lambda k,a:[s.mv(n,lambda t,j=j:(a*8*sn(TAU*k*t/s.L*2-j),0,a*22*sn(TAU*k*t/s.L-j*.7))) for j,n in enumerate(tl)]
    mane=lambda f:[s.mv(n,lambda t,k=k,q=q:(-f(t-.02*k),0,-q*f(t-.02*k)*.4)) for n,k,q in mn]
    A0={**stand(),'head':(-4,0,0),'jaw':(0,0,0)}
    T=3; w=TAU/T; s.clip('idle',T,12); pose(s,0,lambda t:{**stand(.35*sn(w*t)),'pos':(0,.35*sn(w*t),0),'body':(0,0,1.2*sn(w*t)),'front':(1.5*sn(w*t),0,0),'head':(-4+5*sn(2*w*t),9*sn(w*t),4*sn(w*t+1)),'jaw':(4+3*sn(3*w*t),0,0)}); s.quake(lambda t,i:.4+.4*sn(w*t+i*1.7)); mane(lambda t:5*sn(w*t)); tail(2,1); s.fly(1,.7)
    # 걷기: 어깨를 들썩이며 총총 달린다
    T=.72; s.clip('walk',T,28); w=TAU/T
    def W_(t): b=1.1*sn(2*w*t+.4)-.7; return {**L4(t,T,17,5,b,(0,.5,.5,0),.5),'pos':(0,b,0),'body':(2.6*sn(2*w*t+1),3*sn(w*t),3*sn(w*t+.5)),'front':(3*sn(2*w*t),5*sn(w*t+.8),0),'head':(-6+6*sn(2*w*t-.9),-7*sn(w*t+.4),3*sn(w*t)),'jaw':(5+5*sn(2*w*t),0,0)}
    pose(s,0,W_); s.quake(lambda t,i:.35+.7*max(0,sn(2*w*t+i*.9))); mane(lambda t:9*sn(2*w*t)); tail(1,1); s.fly(1,.7)
    # 공격: 앞발로 땅을 두 번 긁고, 몸을 낮췄다가 튀어 나가 엄니로 쳐올린다 (0.95초)
    s.clip('attack',1.6,30); Q=ez((0,0,0,0,0,0),(.3,0,-2.4,4,-12,-20),(.62,0,-3,6,-14,-24),(.78,0,1.4,-9,2,-30),(.92,0,-1,-21,-8,-34),(1.02,0,1.6,-24,12,36),(1.2,0,0,-23,4,14),(1.6,0,0,0,0,0))
    def At(t):
        _,b,z,bx,hx=Q(t); paw=(sn(clamp(0,1,(t-.12)/.22)*pi) + sn(clamp(0,1,(t-.38)/.22)*pi)); run=sm(.62,.7,t)*(1-sm(.95,1.1,t)); o=stand(b); g=L4(t,.34,26,6,b,(0,.12,.5,.62),.45); o={k:tuple(lerp(x,y,run) for x,y in zip(o[k],g[k])) for k in o}
        if paw>.01: F,H=8*paw*cs((t%.26)/.26*pi),5*paw; x,y=ik(F,13.4+b-H,7.2,7.6,1); o['fr_leg'],o['fr_shin'],o['fr_foot']=(x,0,0),(y-x,0,0),(-y-20*paw,0,0)
        return {**o,'pos':(0,b,z),'body':(bx*.6,0,0),'front':(bx*.5,0,0),'head':(hx,0,0),'jaw':(18*sm(.6,.75,t)*(1-sm(1.1,1.5,t)),0,0)}
    pose(s,0,At); s.quake(lambda t,i:.4+2.6*max(0,1-abs(t-1)/.12)); mane(lambda t:-26*sm(.1,.4,t)*(1-sm(1.2,1.6,t))+3*sn(t*60)*sm(.2,.5,t)*(t<.8)); tail(2,1.4); s.fly(1,1,0)
    fr={**stand(),'body':(0,0,0),'front':(4,-8,0),'head':(22,30,-6),'jaw':(26,0,0)}; o=L4(.2,1,14,0,0,(0,.4,.4,0),.7); fr.update({k:v for k,v in o.items()})
    wake_(s,fr,A0,2.6,lambda a:(mane(lambda t:-24*sm(1.1,1.8,t)*(1-sm(2.1,2.6,t))),tail(2,sm(0,1,1)*.6))); s.collapse({k:(v,(0,0,0)) for k,v in A0.items()},0); s.save(OUT)

def soldier():
    """돌 병사: 대리석 조각상. 투구 절반이 깨져 잔잔한 얼굴이 드러났고, 왼팔은 떨어진 채 빛으로 이어져 있다"""
    s=Stone('soldier',MB,5,.1,15,.24); M=s.mat; J=s.J; P=s.P; F=M(4.4,.02,.2); D=M(3.2,0,0,plain=True); BZ=ramp('14302c 24544a 3a7c6a 5ca48c 90ccb0 c8ecd4')     # BZ: 녹슨 청동
    bz=lambda b=3,rim=None:(lambda x,y,z,nx,ny,nz,i,j: BZ[int(clamp(0,5,round(b+ny*.9+(nz<0)*.4-(nx!=0)*.4+(vn(x*.5,y*.5,z*.5)-.5)*2.6)))])
    J('body','b',(0,32,0)); J('chest','body',(0,40,0)); J('head','chest',(0,56,0))
    for d,q in(('r',1),('l',-1)):
        x=q*3.8; J(d+'_leg','b',(x,31,0)); J(d+'_shin',d+'_leg',(x,17,0)); J(d+'_foot',d+'_shin',(x,3.4,0))
        g=P(d+'t',d+'_leg',(x,24,0),w=3); s.B(g,x-3,17,-3,6,14,6,F); s.B(g,x-3.5,21,-2.5,7,9,5,F,.02); s.B(g,x-2.5,21,-3.6,5,9,7,F,.01)
        g=P(d+'s',d+'_shin',(x,10,0),w=3); s.B(g,x-2.5,3,-2.5,5,14,5,F); s.B(g,x-2,8,-2,4,7,5,F,.1); s.B(g,x-3,4,-3.6,6,11,4,bz(3.2),.05); s.B(g,x-2.5,14,-4.2,5,4,4,bz(4),.05); s.B(g,x-.5,5,-4.2,1,9,1,bz(4.4))
        g=P(d+'f',d+'_foot',(x,1.6,-1),w=1.6); s.B(g,x-3,0,-6,6,2,10,D); s.B(g,x-2.5,1.4,-3,5,2,6,F); s.B(g,x-3,1.6,-1,6,1,2,bz(3),.1)
        for k in(-1,0,1): s.B(g,x+k*1.9-.9,1,-7,2,2,3,D,-.08)
    s.core('body',(0,38.5,0),3); s.core('chest',(-7,53,0),2.6)
    g=P('pel','body',(0,34,0),w=4); s.B(g,-6,30,-3.5,12,6,7,F); s.B(g,-5,30,-4.2,10,6,9,F,.02); s.B(g,-6.5,35,-4,13,2,8,bz(3),.1); s.B(g,-1.5,34.4,-5,3,3,1,lambda *q:glow(2 if (q[6]+q[7])%2 else 1),.1)
    # 두 겹의 가죽 갈래 치마
    st=[]
    for ring,(n,l,r) in enumerate(((11,9,6.2),(10,12,5.4))):
        for i in range(n):
            a=360/n*i+ring*17
            if (ring,i) in((0,3),(0,8)): continue
            x,z=polar(r,a); z*=.78; k=s.G(f'st{ring}_{i}','pel',(x,35,z),(9+ring*-3,-a,0)); s.B(k,x-1.5,35-l,z-.5,3,l,1,lambda X,Y,Z,nx,ny,nz,ii,jj,l=l,ring=ring: BZ[4] if jj==l-2 and ii==1 else MB[int(clamp(1,6,round((4.4 if ring==0 else 3)-(jj==l-1)*1.4-(ii==2)*.7+(jj==0)*.8)))],.02*ring,f'st{ring}{i%3}'); st.append((k,a,ring))
    # 근육 갑옷
    g=P('to','chest',(0,47,0),w=5); s.B(g,-5.5,39,-3.5,11,5,7,F); s.B(g,-7,43,-4,14,9,8,F); s.B(g,-6,44,-5,12,8,10,F,.02); s.B(g,-7.5,50,-3.5,15,4,7,F,.03); s.B(g,-3,53,-3,6,3,6,F)
    for q in(1,-1):
        a=s.G(f'pe{q}',g,(q*3.4,49,-5),(4,q*-9,q*4)); s.B(a,q*3.4-3,46.4,-6.4,6,5,3,M(4.8,0,.1)); s.B(a,q*3.4-2.5,45.8,-6,5,1,2,D)
        for k in range(3): s.B(g,q*1.7-1.5,43.4-k*2.2,-5.2+k*.3,3,2,2,M(4.6,0,0),-.08)
    s.B(g,-3,50.5,-6.2,6,3,1,lambda x,y,z,nx,ny,nz,i,j: None if j==2 and i in(0,5) else bz(4)(x,y,z,nx,ny,nz,i,j),.05); s.B(g,-.5,51,-6.8,1,1,1,lambda *q:glow(3),.2)
    # 팔
    for d,q in(('r',1),('l',-1)):
        x=q*10; J(d+'_arm','chest',(x,52,0)); J(d+'_fore',d+'_arm',(x,41,0)); g=P(d+'u',d+'_arm',(x,47,0),w=2.4); s.B(g,x-2.5,41 if q>0 else 44,-2.5,5,11 if q>0 else 8,5,F); s.B(g,x-3,45,-2,6,5,4,F,.02)
        g=P(d+'p',d+'_arm',(x,52,0),(0,0,-q*10),3); s.B(g,x-4,50,-4,8,5,8,bz(3.4)); s.B(g,x-3,54,-3,6,2,6,bz(4)); s.B(g,x-4.5,48.4,-4.5,9,2,9,bz(2.6)); s.B(g,x+q*1-4.0,46.8,-4,8,2,8,bz(3))
        y0=0 if q>0 else -1.5; g=P(d+'a',d+'_fore',(x,36,0),w=2.4); s.B(g,x-2,30,-2,4,11+int(y0),4,F); s.B(g,x-2.5,32,-2.5,5,7,5,bz(3)); s.B(g,x-3,37.6,-3,6,1,6,bz(4.2)); s.B(g,x-1.5,26,-2.5,3,4,5,M(4.2,0,0,plain=True),.05); s.B(g,x-q*1.8-1,26.5,-3,2,3,2,F)
        if q<0: s.core(d+'_arm',(x,42.6,0),2.4); s.shard(d+'_arm','lb',(x,44.6,0),(180,0,0),4,4,F)
    # 창과 방패
    j=J('spear','r_fore',(10,28,-1)); g=P('sph','spear',(10,28,-1),w=1); s.B(g,9.2,2,-1.8,2,30,2,bz(2.4)); s.B(g,9.2,32,-1.8,2,26,2,bz(2.4)); s.B(g,8.7,31,-2.3,3,2,3,bz(4.2)); s.B(g,8.7,56,-2.3,3,3,3,bz(4.4)); s.B(g,8.7,1,-2.3,3,3,3,bz(4.4))
    for k,(w,h) in enumerate(((3,2),(5,3),(5,3),(4,2),(3,3),(1,3))): y=59+sum((2,3,3,2,3,3)[:k]); s.B(g,10.2-w/2,y,-1.8,w,h,2,lambda x,y,z,nx,ny,nz,i,j: glow(2) if abs(x-10.2)<.6 and nz else MB[5 if x<10 else 4],.01)
    J('shield','l_fore',(-13,34,0)); g=P('shd','shield',(-13.4,34,0),w=8); snake=["......gg....","....gggGg...","...gg..gg...","...gg.......","....gggg....","......ggg...",".......gg...","..gg...gg...","..ggggggg...","....ggg....."]
    def face(x,y,z,nx,ny,nz,i,j):
        r=math.hypot(y-34,z); bad=(y-34)*.8-z*.6      # 오른쪽 위가 깨져 나갔다
        if r>11.2 or (bad>7.4+1.4*sn(z*1.7+y)): return None
        if nx<0:
            a=int(math.floor(z+6)); b=int(math.floor(39-y))
            if r>9: return bz(4.4)(x,y,z,-0,0,-1,i,j)
            if 0<=b<10 and 0<=a<12 and snake[b][a]!='.': return glow(2 if snake[b][a]=='g' else 3)
            if bad>5.6+1.4*sn(z*1.7+y): return MB[1]
            return bz(2.3)(x,y,z,0,0,-1,i,j)
        return D(x,y,z,nx,ny,nz,i,j)
    for k,(x0,r) in enumerate(((-15,11),(-14,11),(-16,8),(-16.6,4))): s.B(g,x0,34-r,-r,1,2*r,2*r,face,.0)
    # 돌이 된 망토: 주름진 판이 이어진다
    cp=[]
    for k in range(4):
        x=-6+k*4; c=s.chain(f'cp{k}_','chest',(x,53.5,4.8+.4*(k%2)),[(10,-12,(3-2*k)*.8),(10,5,0),(10,5,0),((8,5,9,6)[k],4,0)],[5,5,5,4],lambda X,Y,Z,nx,ny,nz,i,j,k=k: MB[0] if (i+j*2+k)%17==0 else sh(MB,2.9+1.2*math.cos((i+k)*1.9)-(nz<0)*1.2-(j%9==8)*.6,i,j),d=2); cp+=[(n,j,k) for j,n in enumerate(c)]; s.pc.append((c[0],'chest',(x,53.5,4.8),s.rot[c[0]],3))
    # 머리: 조각상의 얼굴
    h=P('hd','head',(0,63,0),w=6); fc=["ssssssssssss","ssssssssssss","hhhhssshhhhh"[:12],"bbbbbssbbbbb","dkkkddddkkkd","dkkkdnhdkkkd","sdddsnhsddds","sssssnhsssss","ssssdnndssss","ssssssssssss","sssmmmmmmsss","ssssdddds"+"sss"]; pl=dict(s=MB[5],h=MB[6],b=MB[4],k=MB[1],d=MB[3],n=MB[4],m=MB[2])
    s.B(h,-6,57,-6,12,12,12,lambda x,y,z,nx,ny,nz,i,j: pl[fc[j][i]] if nz<0 else F(x,y,z,nx,ny,nz,i,j)); s.B(h,-4.5,56,-5.8,9,1,9,F); s.B(h,-1,61,-7,2,4,1,lambda *q:MB[6 if q[6]==0 else 5],.02)
    for k,(x,y,z) in enumerate(((-5,68.5,-6.4),(-2.4,69,-6.8),(-6.4,65.6,-3),(-6.6,62,0),(-6.4,66,1),(-3,69.6,-3),(0,69,-6.9),(-6.5,60,3.4))): a=s.G(f'cu{k}',h,(x,y,z),(20*k,33*k,15*k)); s.B(a,x-2,y-2,z-2,4,4,4,lambda x,y,z,nx,ny,nz,i,j:MB[int(clamp(2,6,round(4.6+ny*.8-(1.6 if (i in(0,3))==(j in(0,3)) else 0))))],0,'cu')       # 깨진 쪽의 곱슬머리
    s.G('eyes',h,(0,64,-6)); s.eyes_=['eyes']; 
    for q in(1,-1): s.B('eyes',q*3.5-1.5,63,-6.5,3,2,1,lambda x,y,z,nx,ny,nz,i,j:glow(3 if i==1 else 2),0,'ey')
    hm=P('hel','head',(1,66,0),w=5); H=bz(3)
    def edge(x,y,z,nx,ny,nz,i,j):      # 왼쪽 앞이 들쭉날쭉 깨진 투구
        if x<-1.5+1.7*sn(y*1.3+z*.9)-(z>1)*5: return None
        if nz<0 and z<-6 and y<67: return (None if (x>1 and x<6 and 62.4<y<65.6) or (x<1.6 and y<66.4) else BZ[5] if (61.6<y<66.4 and x<6.6) and (y<62.6 or y>65.4 or x<2.4) else H(x,y,z,nx,ny,nz,i,j))
        return H(x,y,z,nx,ny,nz,i,j)
    s.B(hm,-7,57,-7,14,14,14,edge,.15); s.B(hm,-6,70.6,-6,12,2,12,edge,.1); s.B(hm,-4,72,-5,8,1,10,edge)
    for k in range(7):       # 볏. 앞쪽 하나는 부러져 짧다
        a=-62+k*24; y,z=69+cs(rad(a))*4.4,sn(rad(a))*6.4; n=s.G(f'cr{k}',hm,(0,y,z),(a*1.05,0,0)); l=(3,7,8,8,8,7,6)[k]; s.B(n,-1.5,y,z-2,3,l,4,lambda x,y,z,nx,ny,nz,i,j,l=l: None if j==0 and ny==0 and i%2 else sh(BZ if j>l-3 else MB,(3.6 if i%2 else 4.8)-j*.12-(nx!=0)*.4,0,0),.02*(k%2),None)
    s.cores=[c['group'] for c in s.m.cubes if c['share'] and c['share'].startswith('co')]
    s.tuft(d+'p',(-10,56,0),1,4); s.tuft('to',(5,54,4),2,3)
    s.chips([((-15,44,-4),2),((-14,50,5),2),((14,60,5),2),((-9,70,3),2),((11,38,-7),2),((-6,30,-9),2),((-12,64,-7),3)])
    cape=lambda f,amp:[s.mv(n,lambda t,j=j,k=k:(-f(t)*(11,3,-4,-6)[j]+amp*(1.5+j)*sn(TAU*t/s.L*max(1,round(s.L/1.4))-j*.8+k*.5),0,amp*1.4*sn(TAU*t/s.L-j+k))) for n,j,k in cp]
    skirt=lambda f,amp:[s.mv(k,lambda t,a=a:(f(t)*-10*cs(rad(a))+amp*4*sn(TAU*t/s.L*max(1,round(s.L/1.4))-rad(a)),0,0)) for k,a,r in st]
    LG=lambda t,T,st_,lf,b,ph=(0,.5),d=.6:legs(s,t,T,st_,lf,14,13.6,27.6,1,d,True,b,ph)
    def I(t,w=1): return dict(r_leg=(12,0,4),r_shin=(-13,0,0),r_foot=(1,0,-4),l_leg=(-5,0,-3),l_shin=(-9,0,0),l_foot=(14,0,3),pos=(0,-.6,0),body=(0,7,0),chest=(-1+1.4*sn(w*t),5,1.2*sn(w*t)),head=(1-1.5*sn(w*t-.7),-12+4*sn(w*t),-3),r_arm=(22+2*sn(w*t),0,27),r_fore=(34,0,2),spear=(-54-2*sn(w*t),0,-24),l_arm=(20+2*sn(w*t+1),0,-14),l_fore=(48+3*sn(w*t+.6),0,16),shield=(-14,-28,0))
    T=4; s.clip('idle',T,10); pose(s,0,lambda t:I(t,TAU/T)); s.quake(lambda t,i:.25+.3*sn(TAU*t/T+i*1.7)); s.fly(1,.8); cape(lambda t:0,1); skirt(lambda t:0,.6)
    T=1.1; s.clip('walk',T,24); w=TAU/T
    def W_(t): b=.9*sn(2*w*t+.6)-1.3; o=LG(t,T,21,6,b); c=cs(w*t-.2); return {**o,'pos':(-.9*c,b,0),'body':(-6,-9*c,2.4*c),'chest':(-7+1.5*sn(2*w*t),12*c,-2*c),'head':(11-1.5*sn(2*w*t),-4*c,0),'r_arm':(16+16*c,0,12),'r_fore':(48+6*c,0,2),'spear':(-62-20*c,0,-8),'l_arm':(28-10*c,0,-12),'l_fore':(56,0,16),'shield':(-20,-34,0)}
    pose(s,0,W_); s.quake(lambda t,i:.2+.7*max(0,sn(2*w*t+i*.8))); s.fly(1,.8); cape(lambda t:1.5,1.6); skirt(lambda t:.5,2)
    # 찌르기: 방패 뒤로 몸을 비틀었다가 앞발을 내디디며 창을 뻗는다 (0.65초)
    A0=I(0); s.clip('attack',1.4,30); bk=dict(A0,body=(2,-26,0),chest=(4,-24,0),head=(-2,48,0),r_arm=(-34,0,24),r_fore=(96,0,-4),spear=(-160,0,6),l_arm=(66,-20,-6),l_fore=(26,0,20),shield=(0,-60,0),pos=(0,-2.4,4),r_leg=(-8,0,4),r_shin=(-24,0,0),r_foot=(30,0,0),l_leg=(26,0,-3),l_shin=(-32,0,0),l_foot=(8,0,0))
    th=dict(A0,body=(-20,18,0),chest=(-14,28,0),head=(24,-42,0),r_arm=(92,0,-10),r_fore=(6,0,0),spear=(-157,0,0),l_arm=(-20,0,-34),l_fore=(40,0,0),shield=(0,-20,0),pos=(0,-6,-10),r_leg=(-34,0,3),r_shin=(-26,0,0),r_foot=(36,0,0),l_leg=(62,0,-3),l_shin=(-58,0,0),l_foot=(-2,0,0))
    pose(s,0,seq((0,A0),(.42,bk),(.53,bk),(.65,th),(.88,dict(th,pos=(0,-5.6,-9.4))),(1.4,A0))); s.quake(lambda t,i:.25+1.4*max(0,1-abs(t-.68)/.1)); s.fly(1,.8,0); cape(lambda t:2.2*sm(.5,.66,t)*(1-sm(.8,1.3,t)),1.4); skirt(lambda t:1.4*sm(.5,.66,t)*(1-sm(.8,1.3,t)),1)
    # 창 던지기: 몸을 젖히며 창을 어깨 위로 메고, 왼발을 크게 내디디며 던진다 (0.95초에 손을 떠난다). 빈손에서 빛과 함께 새 창이 자란다
    s.clip('throw',2.8,30); up=dict(A0,body=(9,-26,0),chest=(11,-26,0),head=(-16,46,0),r_arm=(150,0,-24),r_fore=(74,0,0),spear=(-326,0,24),l_arm=(82,-10,-8),l_fore=(14,0,8),shield=(0,-60,0),pos=(0,-2.6,5),r_leg=(-6,0,4),r_shin=(-34,0,0),r_foot=(30,0,0),l_leg=(30,0,-3),l_shin=(-24,0,0),l_foot=(-14,0,0))
    st_=dict(up,body=(2,-20,0),chest=(12,-24,0),r_arm=(158,0,-22),pos=(0,-3.4,-3),r_leg=(-26,0,4),r_shin=(-26,0,0),r_foot=(46,0,0),l_leg=(50,0,-3),l_shin=(-34,0,0),l_foot=(-16,0,0))
    go=dict(A0,body=(-16,14,0),chest=(-16,24,0),head=(24,-36,0),r_arm=(146,0,-14),r_fore=(8,0,0),spear=(-212,0,14),l_arm=(-26,0,-30),l_fore=(46,0,0),shield=(0,-20,0),pos=(0,-6,-10),r_leg=(-38,0,3),r_shin=(-22,0,0),r_foot=(40,0,0),l_leg=(58,0,-3),l_shin=(-54,0,0),l_foot=(-2,0,0))
    ft=dict(go,body=(-26,26,0),chest=(-22,30,0),head=(38,-48,0),r_arm=(52,0,-26),r_fore=(24,0,0),spear=(-100,0,16),pos=(0,-6.6,-12),r_leg=(-34,0,3),r_shin=(-34,0,0),l_leg=(70,0,-3),l_shin=(-60,0,0))
    call=dict(A0,body=(0,-6,0),chest=(0,-6,0),head=(-10,18,0),r_arm=(58,0,18),r_fore=(28,0,0),spear=(-86,0,-18),shield=(-14,-34,0))
    pose(s,0,seq((0,A0),(.5,up),(.68,up),(.86,st_),(.96,go),(1.16,ft),(1.36,ft),(1.8,call),(2.4,call),(2.8,A0)))
    s.mv('sph',scale=lambda t:(1,1,1) if t<.95 else (.001,.001,.001) if t<1.86 else (.25+.75*sm(1.86,2.05,t),max(.02,sm(1.86,2.36,t)),.25+.75*sm(1.86,2.05,t)))
    k=s.cur['tracks']['sph'][S]; q=next(i for i,v in enumerate(k) if v[0]>=.95); k[q:q]=[[.949,1,1,1],[.95,0,0,0]]       # 손을 떠나는 순간에 한 번에 사라진다
    s.quake(lambda t,i:.25+1.2*max(0,1-abs(t-.98)/.12)+.5*sm(1.8,2,t)*(1-sm(2.2,2.5,t))); s.fly(1,.8,0); cape(lambda t:-.7*sm(.1,.5,t)*(1-sm(.7,.86,t))+2.4*sm(.84,1,t)*(1-sm(1.2,1.8,t)),1.4); skirt(lambda t:1.4*sm(.8,.96,t)*(1-sm(1.3,1.8,t)),1)
    fr=dict(I(0),body=(8,-12,0),chest=(8,-10,0),head=(2,-22,8),l_arm=(104,0,20),l_fore=(40,0,44),r_arm=(-14,0,24),r_fore=(20,0,0),spear=(-20,0,-10),r_leg=(20,0,4),r_shin=(-10,0,0),r_foot=(-10,0,0),l_leg=(-22,0,-4),l_shin=(-14,0,0),l_foot=(30,0,0),pos=(0,-1.6,0))
    wake_(s,fr,A0,3,lambda a:(cape(lambda t:.6*sm(2,2.4,t)*(1-sm(2.5,3,t)),.5),skirt(lambda t:0,.4))); s.collapse({k:(v,(0,0,0)) for k,v in A0.items() if k!='pos'},0); s.save(OUT)
if __name__=='__main__':
    os.makedirs(OUT,exist_ok=True); [globals()[n]() for n in(sys.argv[2:] or('golem','boar','soldier'))]
