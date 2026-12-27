"""시든 클로리스 스킬의 새 모델. 실행: python3 wither2.py <결과 폴더>
클로리스와 같은 두 배 촘촘한 픽셀이다 (게임에서는 0.5배로 그린다). 앞은 -Z."""
import sys,os,math,random
from boxkit import *
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'; os.makedirs(OUT,exist_ok=True); R='rotation';P='position';S='scale'
BK=ramp('0c0a12 1a1622 2a2432 40384a 5c5264 80748a'); PT=ramp('0e0814 23132c 3a2042 573058 7c4a78 a8749c'); TH=ramp('3a2230 6c4a58 a88490 dcc4b8 fff2e0')
PK=ramp('4c0828 98104c e02c78 ff70a8 ffd0e0'); PO=ramp('2c0c44 58208c 8c38d0 c070ff ecc4ff'); EM=ramp('3c0c04 8c2408 e85810 ffa030 fff0b0'); YE=ramp('4c3408 a07818 e8c040 ffe888 fffbe0'); MI=ramp('24104c 5030a0 8c60e8 c0a0ff f0e8ff')
sm=lambda a,b,x:(lambda k:k*k*(3-2*k))(max(0,min(1,(x-a)/(b-a))))
def keys(*k): return [list(x) for x in k]
def bark(m,base=1.7):
    """나뭇결이 세로로 흐르고 군데군데 갈라져 속의 분홍이 비친다"""
    def p(f,x,y,w,h):
        if f in('up','down'): return cl(BK,base+1)
        g=math.sin(x*2.1+math.sin(y*.45)*1.3); k=(x*7+y*3)%23
        if k==0 and 1<y<h-2: return lit(PK[2])
        return cl(BK,round(base+g*.9+(.8 if x==0 else 0)-(.7 if x==w-1 else 0)+m.n(.12)*.5))
    return p
def prick(m,name,parent,at,rot,L,w=2):
    x,y,z=at; m.G(name,parent,at,rot); a,b=round(L*.5),round(L*.35)
    m.C(name+'a',name,(x-w/2,y,z-w/2),(w,a,w),lambda f,X,Y,W,H: cl(TH,round(.2+2.2*(1-Y/H)+(X%2)*.4)),0,share=f'pa{w}{a}')
    m.C(name+'b',name,(x-w/2+.5,y+a,z-w/2+.5),(w-1,b,w-1),lambda f,X,Y,W,H: cl(TH,round(2.6+1.2*(1-Y/H))),0,share=f'pb{w}{b}')
    m.C(name+'c',name,(x-.5,y+a+b-.2,z-.5),(1,2,1),lambda f,X,Y,W,H: lit(PK[3 if Y else 4]),-.1,share='pc')
def leaf(W,tot,pal,vein,rag=3,seed=0,point=.5,rim=True,quiet=False):
    """꽃잎 한 장의 그림: 잎맥이 밑동에서 부챗살로 퍼지고, 가장자리는 마르고 찢어졌다. (x: 가운데에서 -W/2~W/2, t: 밑동 0 ~ 끝 1)"""
    r=random.Random(seed); cut=[r.uniform(0,1) for _ in range(64)]
    def q(X,t):
        hw=W/2*min(1,.5+.75*sm(0,.42,t))*math.sqrt(max(0,1-max(0,(t-point)/(1-point))**2.2)); d=abs(X); i=int(t*tot); 
        edge=hw-d-(rag*.5*cut[(i*3+(X>0)*17)%64]**2 if t>.25 else 0)
        if edge<0: return None
        # 해진 구멍
        if t>.45 and math.sin(X*.8+seed)*math.sin(t*tot*.42+seed*2)>.93 and edge>2: return None
        if edge<1: return lit(vein[2]) if rim and t>.3 and cut[(i+9)%64]>.35 else pal[0]
        if edge<2.1: return pal[1]
        a=d/max(1,hw); 
        if quiet: return cl(pal,round(.6+3.6*t*t+1.3*(1-a)-(abs((a*2.6+t*.9)%1-.5)<.1)*1.1))   # 작은 꽃은 잎맥 대신 명암으로만
        if d<.8 and t<.86: return lit(vein[2 if t<.6 else 1])
        rib=abs((a*3.2+t*.9)%1-.5)          # 가운데 맥에서 비스듬히 갈라지는 잔맥
        if rib<.07+.05*(1-t) and .1<t<.9: return lit(vein[1]) if (i+int(d))%3 else pal[1]
        return cl(pal,round(1.2+2.4*t+1.1*(1-a)-(rib>.36)*.7+(((X*5+i*3)%7)<1)*.6))
    return q
def petal(m,name,parent,at,yaw,segs,W,q,cup=22,infl=.05,share=None):
    """마디가 휘고 양옆이 안으로 오목한 꽃잎. segs는 (길이, 처음 각도). 각도가 -면 바깥으로 벌어진다"""
    x0,y0,z0=at; tot=sum(s[0] for s in segs); y=0; par=parent; a=round(W/4)*2; side=(W-a)//2; names=[]
    for j,(L,ang) in enumerate(segs):
        nm=name if j==0 else f'{name}_{j+1}'; m.G(nm,par,(x0,y0+y,z0),(ang,yaw if j==0 else 0,0)); names.append(nm)
        def mid(f,X,Y,w,h,y=y,L=L):
            X=w-1-X if f=='south' else X; return q(X+.5-w/2,(y+L-Y-.5)/tot)
        # north 면에서 그림의 왼쪽은 +X다
        m.C(nm+'c',nm,(x0-a/2,y0+y,z0),(a,L+(j<len(segs)-1),0),lambda f,X,Y,w,h,mid=mid,j=j: mid(f,X,Y-(j<len(segs)-1),w,h) if Y>=(j<len(segs)-1) else mid(f,X,0,w,h),infl-.02*j,share and f'{share}c{j}')
        for s in(-1,1):
            k=f'{nm}{"r" if s>0 else "l"}'; m.G(k,nm,(x0+s*a/2,y0+y,z0),(0,s*cup,0))
            def edge(f,X,Y,w,h,y=y,L=L,s=s):
                X=w-1-X if f=='north' else X   # X가 커질수록 +X 쪽
                v=X+.5+a/2 if s>0 else -(w-X-.5)-a/2
                return q(v,(y+L-Y-.5)/tot)
            m.C(k,k,(x0+(a/2 if s>0 else -a/2-side),y0+y,z0),(side,L,0),edge,infl-.02*j,share and f'{share}{s}{j}')
        par=nm; y+=L
    return names

def bud():
    """가시 꽃봉오리. 겹친 검은 꽃잎 다섯 장(p0~p4)과 속꽃잎이 몸을 감싼다. 뜯을 때마다 바깥 꽃잎이 한 장씩 떨어진다"""
    m=Model('wither_bud',512,512,seed=3); m.G('root',None,(0,0,0)); m.G('b','root',(0,0,0)); cl_,bu,id_={},{},{}
    q=leaf(46,104,PT,PK,3,2,.52); iq=leaf(40,92,ramp('0a0610 180c20 281634 3c2048 583060'),PK,2,5,.55,False)
    for lay,(n,rad,W,segs,qq,off) in enumerate(((5,17,46,((30,-34),(30,16),(26,20),(18,18)),q,0),(5,11,40,((30,-24),(28,14),(20,18),(14,16)),iq,36))):
        for i in range(n):
            a=72*i+off; r=math.radians(a); nm=('p' if lay==0 else 'i')+str(i); at=(-rad*math.sin(r),1,-rad*math.cos(r)); ns=petal(m,nm,'b',at,a,segs,W,qq,28,.05,share=f'q{lay}')
            d=.05*i
            for j,g in enumerate(ns):
                far=(-62,-22,-14,-10)[j]
                cl_[g]={R:keys((0,far,0,0),(.25+d,far*.9,0,0),(.75+d,4,0,0),(.95+d,0,0,0),(1.2,0,0,0))}; bu[g]={R:keys((0,0,0,0),(.12,9,0,0),(.3,(-70,-34,-26,-18)[j],0,0),(.55,(-58,-26,-18,-12)[j],0,0),(.8,(-62,-28,-20,-14)[j],0,0))}
                id_[g]={R:keys((0,0,0,0),(1,-1.6,0,0),(2,0,0,0))}
            if lay==0:
                for j,(dx,y) in enumerate(((-7,12),(7,21),(0,6))): prick(m,f't{i}{j}',ns[0],(at[0]+dx,1+y,at[2]-.4),(-78,0,-dx*3),11,3)
                for j,(dx,y) in enumerate(((-8,40),(6,50))): prick(m,f'u{i}{j}',ns[1],(at[0]+dx,1+y,at[2]-.4),(-66,0,-dx*3),10,3)
                prick(m,f'v{i}',ns[2],(at[0],1+72,at[2]-.4),(-52,0,0),9,2)
    # 밑동을 감는 가시 뿌리
    for i in range(10):
        a=36*i+8; r=math.radians(a); at=(-18*math.sin(r),-3,-18*math.cos(r)); par='b'; y=-3
        for j,(L,x) in enumerate(((13,-58),(12,-30),(10,38),(8,30))): k=f'r{i}_{j}'; w=5-j; m.G(k,par,(at[0],y,at[2]),(x,a+(i%2*24-12) if j==0 else 0,0)); m.C(k,k,(at[0]-w/2,y-.4,at[2]-w/2),(w,L+1,w),bark(m),0,share=f'r{w}'); par=k; y+=L
        prick(m,f'rp{i}',f'r{i}_1',(at[0],-3+18,at[2]-1),(-60,0,0),8,2)
    cl_['b']={S:keys((0,.2,.05,.2),(.35,1.05,.7,1.05),(.8,1,1.04,1),(1,1,1,1))}; bu['b']={S:keys((0,1,1,1),(.12,.9,1.08,.9),(.3,1.12,1,1.12),(.6,1,1,1))}; id_['b']={S:keys((0,1,1,1),(1,1.03,.985,1.03),(2,1,1,1))}
    m.anim=dict(close=dict(length=1.2,tracks=cl_),idle=dict(length=2,tracks=id_),burst=dict(length=.8,tracks=bu)); m.save(OUT)

def rose(name='black_rose',pal=PT,vein=PK,stem=True,scale=1):
    """가시 줄기 끝에 핀 검은 장미. 돌진 길과 가시 울타리에 핀다"""
    m=Model(name,256,256,seed=9); m.G('root',None,(0,0,0)); m.G('b','root',(0,0,0)); g,w={},{}; par='b'; y=-2
    for j,(L,x,z) in enumerate(((10,8,5),(9,-12,-8),(8,-6,6))):
        k=f's{j}'; m.G(k,par,(0,y,0),(x,30*j,z)); m.C(k,k,(-1.5,y-.3,-1.5),(3,L+1,3),bark(m),0,share='s'); prick(m,f'sp{j}',k,(1,y+5,0),(0,60*j,-62),6)
        if j==1:
            for s in(-1,1): m.G(f'l{s+1}',k,(0,y+3,0),(-58,90*s+20,0)); m.C(f'l{s+1}',f'l{s+1}',(-4,y+3,0),(8,13,0),lambda f,X,Y,W,H: None if abs(X-3.5)>4.2*math.sin(math.pi*min(1,(Y+1.5)/H)**.8) else BK[4] if abs(X-3.5)<1 else cl(BK,1.6+(X+Y)%4*.4),.05,share='lf')
        par=k; y+=L
    m.G('head',par,(0,y,0),(-14,0,0))
    for lay,(n,rad,W,segs,off,pt) in enumerate(((5,2,18,((8,-78),(9,-14)),0,.5),(5,1.6,16,((8,-52),(8,-6)),36,.55),(4,1.2,12,((7,-28),(7,10)),20,.55),(3,.8,9,((6,-10),(5,18)),50,.6))):
        q=leaf(W,sum(s[0] for s in segs),pal,vein,1.4,lay+3,pt,True,True)
        for i in range(n):
            a=360/n*i+off; r=math.radians(a); nm=f'q{lay}{i}'; ns=petal(m,nm,'head',(-rad*math.sin(r),y+lay*.6,-rad*math.cos(r)),a,segs,W,q,20,.04,share=f'q{lay}')
            shut=-segs[0][1]+6; g[nm]={R:keys((0,shut,0,0),(.4,shut,0,0),(.72,-10,0,0),(.9,0,0,0),(1,0,0,0))}; w[nm]={R:keys((0,0,0,0),(.8,-34+lay*6,0,0))}
    m.C('eye','head',(-1.5,y+3,-1.5),(3,6,3),lambda f,X,Y,W,H: lit(vein[3 if (X+Y)%2 else 2]))
    g['b']={S:keys((0,.01,.01,.01),(.2,.8,.7,.8),(.45,1,1.12,1),(.6,1,1,1),(1,1,1,1))}; w['b']={S:keys((0,1,1,1),(.4,1.05,.8,1.05),(.8,.7,.01,.7))}
    m.anim=dict(grow=dict(length=1,tracks=g),idle=dict(length=2,tracks={'s1':{R:keys((0,0,0,0),(1,2,0,2),(2,0,0,0))}}),wither=dict(length=.8,tracks=w)); m.save(OUT)

def cage():
    """장미 감옥. 굵은 뿌리 여섯이 꼬이며 솟아 머리 위에서 맞물리고, 꼭대기에 검은 장미가 닫힌다.
    둘레의 분홍 봉오리 셋(h0~h2)은 남은 횟수다. 한 번 때릴 때마다 하나씩 터진다"""
    m=Model('rose_cage',512,512,seed=5); m.G('root',None,(0,0,0)); an,out,idl={},{},{}; n=0
    for i in range(6):
        a=60*i+30; t=math.radians(a); at=(-25*math.sin(t),-4,-25*math.cos(t)); par='root'; y=-4; w=7
        for j,(L,x,z) in enumerate(((16,-16,0),(16,14,12),(15,14,-12),(14,16,10),(13,26,-6),(9,22,0))):
            k=f'r{i}'+(f'_{j+1}' if j else ''); m.G(k,par,(at[0],y,at[2]),(x,a if j==0 else 0,z if i%2 else -z)); ww=max(3,w-j*.8); ww=round(ww)
            m.C(k,k,(at[0]-ww/2,y-.5,at[2]-ww/2),(ww,L+1,ww),bark(m,1.9),0,share=f'r{ww}{L}')
            # 겉을 감는 가는 덩굴
            m.G(k+'w',k,(at[0],y+L*.5,at[2]),(0,0,42 if (i+j)%2 else -42)); m.C(k+'w',k+'w',(at[0]-ww/2-3,y+L*.5-1,at[2]-ww/2-1),(ww+6,2,2),lambda f,X,Y,W,H: cl(TH,1+(X%3==0))if f!='north' or X%4 else lit(PK[2]),0,share=f'w{ww}')
            for s in(-1,1):
                if (i+j+s)%3: prick(m,f'p{n}',k,(at[0]+s*(ww/2-.8),y+L*.55+s*2,at[2]-1),(-26,0,-s*62),9,3); n+=1
            par=k; y+=L
        d=.03*(i%3); an[f'r{i}']={P:keys((0,0,-92,0),(d+.01,0,-92,0),(d+.2,0,5,0),(d+.32,0,0,0),(1,0,0,0))}; out[f'r{i}']={R:keys((0,0,0,0),(.12,6,0,0),(.6,-58,0,0)),P:keys((0,0,0,0),(.2,0,2,0),(.6,0,-34,0))}
        for j in(3,4,5,6): an[f'r{i}_{j}']={R:keys((0,-22,0,0),(d+.18,-22,0,0),(d+.4,4,0,0),(d+.5,0,0,0),(1,0,0,0))}
        idl[f'r{i}_5']={R:keys((0,0,0,0),(.5,2.5 if i%2 else -2.5,0,0),(1,0,0,0))}
    m.G('top','root',(0,72,0)); m.G('tf','top',(0,72,0))
    for lay,(k,W,segs,off) in enumerate(((6,20,((9,-82),(11,-20)),0),(5,17,((9,-54),(9,-8)),30),(4,13,((8,-28),(8,12)),10),(3,9,((7,-8),(5,20)),40))):
        q=leaf(W,sum(s[0] for s in segs),PT,PK,1.6,lay+1,.52,True,True)
        for i in range(k):
            a=360/k*i+off; r=math.radians(a); nm=f'q{lay}{i}'; petal(m,nm,'tf',(-2*math.sin(r),72+lay*.6,-2*math.cos(r)),a,segs,W,q,20,.04,share=f'q{lay}')
            sh=-segs[0][1]+8; an[nm]={R:keys((0,sh,0,0),(.42,sh,0,0),(.72,-12,0,0),(.88,0,0,0),(1,0,0,0))}; out[nm]={R:keys((0,0,0,0),(.6,-40,0,0))}
    an['top']={S:keys((0,.01,.01,.01),(.3,.01,.01,.01),(.45,1.1,1.1,1.1),(.55,1,1,1),(1,1,1,1))}; out['top']={S:keys((0,1,1,1),(.15,1.15,1.15,1.15),(.6,.01,.01,.01))}
    for i in range(3):
        a=120*i; r=math.radians(a); at=(-29*math.sin(r),38,-29*math.cos(r)); m.G(f'h{i}','root',at,(-20,a,0)); x,y,z=at
        m.C(f'h{i}s',f'h{i}',(x-1,y-10,z+1),(2,12,2),bark(m),0,share='hs'); m.C(f'h{i}a',f'h{i}',(x-4,y-3,z-4),(8,8,8),lambda f,X,Y,W,H: lit(PK[3 if (X+Y)%5==0 else 2]) if Y<5 else lit(PK[1]),0,share='ha'); m.C(f'h{i}b',f'h{i}',(x-2.5,y+4,z-2.5),(5,4,5),lambda f,X,Y,W,H: lit(PK[3]),0,share='hb'); m.C(f'h{i}c',f'h{i}',(x-1,y+7,z-1),(2,3,2),lambda f,X,Y,W,H: lit(PK[4]),0,share='hc')
        for k in range(4): m.G(f'h{i}l{k}',f'h{i}',(x,y-4,z),(-34,90*k+45,0)); m.C(f'h{i}l{k}',f'h{i}l{k}',(x-3,y-4,z-2.6),(6,9,0),lambda f,X,Y,W,H: None if abs(X-2.5)>(0,1,2,3,3,3,3,2,1)[Y] else cl(BK,1+(8-Y)*.4),.05,share='hl')
        an[f'h{i}']={S:keys((0,.01,.01,.01),(.5+.1*i,.01,.01,.01),(.66+.1*i,1.3,1.3,1.3),(.78+.1*i,1,1,1),(1,1,1,1))}; out[f'h{i}']={S:keys((0,1,1,1),(.2,.01,.01,.01),(.6,.01,.01,.01))}; idl[f'h{i}']={S:keys((0,1,1,1),(.25,1.12,1.12,1.12),(.5,1,1,1),(.75,1.12,1.12,1.12),(1,1,1,1))}
    m.anim=dict(rise=dict(length=1,tracks=an),idle=dict(length=1,tracks=idl),out=dict(length=.6,tracks=out)); m.save(OUT)

def gloom():
    """하늘을 덮는 검은 꽃. 아래를 보고 피며, 가운데 고인 독에서 수술이 늘어진다"""
    m=Model('gloom_flower',512,512,seed=13); m.G('root',None,(0,0,0)); m.G('fl','root',(0,0,0),(180,0,0)); an,idl={},{}
    for lay,(n,rad,W,segs,off,op) in enumerate(((8,9,44,((26,-80),(28,-6),(18,16)),0,1),(8,8,34,((22,-60),(20,-8),(12,16)),22.5,1),(6,6,24,((16,-38),(14,-4),(8,16)),10,1),(5,4,14,((10,-16),(9,16)),0,1))):
        q=leaf(W,sum(s[0] for s in segs),PT if lay<2 else ramp('140a24 2c1444 4a2468 6c3a90 9860b8 c898e0'),PK if lay<2 else PO,3 if lay<2 else 1.5,lay*3+1,.5)
        for i in range(n):
            a=360/n*i+off; r=math.radians(a); nm=f'q{lay}{i}'; ns=petal(m,nm,'fl',(-rad*math.sin(r),lay*1.6,-rad*math.cos(r)),a,segs,W,q,16,.05,share=f'q{lay}'); d=.06*(3-lay)+.02*(i%3)
            for j,g in enumerate(ns): sh=(-segs[0][1]+4) if j==0 else 10; an[g]={R:keys((0,sh,0,0),(.2+d,sh,0,0),(.8+d,-9 if j==0 else -4,0,0),(1.1+d,0,0,0),(1.5,0,0,0))}
            idl[ns[0]]={R:keys((0,0,0,0),(1+.12*(i%4),-3,0,0),(3,0,0,0))}
    pool=lambda f,x,y,w,h: lit(PO[4]) if (x*5+y*3)%17==0 else lit(PO[2+((x+y//2)%4==0)])
    m.C('heart','fl',(-9,0,-9),(18,7,18),pool); m.C('heart2','fl',(-6,6,-6),(12,4,12),pool); m.C('heart3','fl',(-3,9,-3),(6,4,6),lambda f,x,y,w,h: lit(PO[3+(x+y)%2]))
    for i in range(8):
        a=45*i+20; r=math.radians(a); at=(-5*math.sin(r),8,-5*math.cos(r)); par='fl'; y=8
        for j,L in enumerate((10,9)): k=f'st{i}_{j}'; m.G(k,par,(at[0],y,at[2]),(-24 if j==0 else 16,a if j==0 else 0,0)); m.C(k,k,(at[0]-1,y-.3,at[2]-1),(2,L+1,2),lambda f,x,Y,w,h: cl(PO,1+(h-Y)*.12),0,share='st'); par=k; y+=L
        m.C(f'an{i}',par,(at[0]-2,y,at[2]-2),(4,5,4),lambda f,x,Y,w,h: lit(PO[3 if Y>1 else 4]),0,share='an'); idl[f'st{i}_0']={R:keys((0,0,0,0),(.75+.1*(i%5),5,0,0),(3,0,0,0))}
    # 꽃 가장자리에서 늘어지는 가시덩굴
    for i in range(8):
        a=45*i+4; r=math.radians(a); at=(-40*math.sin(r),-3,-40*math.cos(r)); par='fl'; y=-3
        for j,L in enumerate((13,12,11,9)[:3+i%2]):
            k=f'v{i}_{j}'; w=4-j if j<3 else 2; m.G(k,par,(at[0],y,at[2]),((8,-10,8,-8)[j],a if j==0 else 0,(5,-9,10,-8)[j]*(1 if i%2 else -1))); m.C(k,k,(at[0]-w/2,y-.4,at[2]-w/2),(w,L+1,w),bark(m),0,share=f'v{w}{L}'); prick(m,f'vp{i}{j}',k,(at[0],y+6,at[2]),(0,90*j,-64),7); par=k; y+=L
        an[f'v{i}_0']={S:keys((0,.01,.01,.01),(.6,.01,.01,.01),(1.2,1,1.05,1),(1.5,1,1,1))}; idl[f'v{i}_0']={R:keys((0,0,0,0),(1.5,0,0,5),(3,0,0,0))}
    # 뒤쪽 꽃받침: 위로 뻗은 가시 왕관
    for i in range(10): a=36*i; r=math.radians(a); prick(m,f'k{i}','fl',(-9*math.sin(r),0,-9*math.cos(r)),(-118,a,0),30 if i%2 else 22,5)
    an['fl']={S:keys((0,.05,.05,.05),(.35,.7,1,.7),(.9,1,1,1),(1.5,1,1,1))}
    m.anim=dict(open=dict(length=1.5,tracks=an),idle=dict(length=3,tracks=idl)); m.save(OUT)

def heart():
    """뿌리 착취로 모은 생명이 고이는 심장 꽃. 클로리스의 등 뒤에서 뛴다"""
    m=Model('heart_bloom',256,256,seed=6); m.G('root',None,(0,0,0)); m.G('b','root',(0,0,0)); m.G('h','b',(0,0,0)); idl={}
    flesh=lambda f,x,y,w,h: lit(PK[4]) if (x*3+y*5)%19==0 else lit(PK[3]) if (x+y*2)%7==0 else lit(PK[2]) if (x*2+y)%5 else lit(PK[1])
    for k,o,s in(('a',(-8,-6,-7),(16,13,14)),('b',(-10,0,-5),(8,10,10)),('c',(2,0,-5),(8,9,10)),('d',(-5.5,-11,-5),(11,6,10)),('e',(-3,-15,-3),(6,5,6))): m.C(k,'h',o,s,flesh)
    for i in range(6):
        a=60*i; r=math.radians(a); at=(-8*math.sin(r),-13,-8*math.cos(r)); par='b'; y=-13
        for j,(L,x) in enumerate(((11,-34),(10,26),(9,26),(7,18))): k=f'c{i}_{j}'; w=(4,3,3,2)[j]; m.G(k,par,(at[0],y,at[2]),(x,a if j==0 else 0,6)); m.C(k,k,(at[0]-w/2,y-.4,at[2]-w/2),(w,L+1,w),bark(m),0,share=f'c{w}{L}'); par=k; y+=L
        prick(m,f'cp{i}',f'c{i}_1',(at[0],-13+15,at[2]-1),(-64,0,0),8)
    q=leaf(22,28,PT,PK,2,4,.5)
    for i in range(7): a=360/7*i+12; r=math.radians(a); petal(m,f'q{i}','b',(-5*math.sin(r),-15,-5*math.cos(r)),a,((13,-84),(15,-18)),22,q,18,.05,share='q')
    m.anim=dict(idle=dict(length=.8,tracks={'h':{S:keys((0,1,1,1),(.1,1.2,1.12,1.2),(.24,1.02,1,1.02),(.34,1.12,1.07,1.12),(.5,1,1,1),(.8,1,1,1))}})); m.save(OUT)

def drill():
    """3연속 돌진: 앞으로 뾰족하게 모인 검은 꽃잎과 가시의 창. 돌면서 몸을 감싼다"""
    m=Model('thorn_lance',256,256,seed=8); m.G('root',None,(0,0,0)); m.G('t','root',(0,0,0),(-90,0,0)); an={}
    for lay,(n,rad,y0,W,segs,off) in enumerate(((3,3,34,16,((22,3),(22,3)),0),(5,13,8,24,((26,8),(24,14)),20),(6,24,-26,30,((28,10),(26,16)),0))):
        m.G(f'g{lay}','t',(0,0,0)); q=leaf(W,sum(s[0] for s in segs),PT,PK,2.4,lay+2,.4); 
        for i in range(n):
            a=360/n*i+off; r=math.radians(a); nm=f'q{lay}{i}'; at=(-rad*math.sin(r),y0,-rad*math.cos(r)); petal(m,nm,f'g{lay}',at,a+14,segs,W,q,24,.05,share=f'q{lay}')
            prick(m,f't{lay}{i}',nm,(at[0],y0+9,at[2]-.4),(-40,0,0),13,4)
        an[f'g{lay}']={R:[[0,0,0,0],[.5,0,360*(1 if lay%2 else -1),0]]}
    prick(m,'tip','g0',(0,62,0),(0,0,0),34,7)
    m.anim=dict(idle=dict(length=.5,tracks=an)); m.save(OUT)

def pods():
    """포자 돌풍의 세 꽃. 멀리서도 모양만으로 무슨 가루인지 안다: 솜털 공은 간질, 꽈리 등불은 불씨, 눈동자 꽃은 환각"""
    def base(name,pal,seed):
        m=Model(name,256,256,seed=seed); m.G('root',None,(0,0,0)); m.G('b','root',(0,0,0)); par='b'; y=-2
        for j,(L,x) in enumerate(((13,14),(12,-8),(10,-12))): k=f's{j}'; m.G(k,par,(0,y,0),(x,0,0)); m.C(k,k,(-2,y-.3,-2),(4,L+1,4) if j<2 else (3,L+1,3),bark(m),0,share=f's{j}'); prick(m,f'p{j}',k,(1.4,y+6,0),(0,80*j,-60),7); par=k; y+=L
        for i in range(5): m.G(f'l{i}','b',(0,1,0),(-68,72*i,0)); m.C(f'l{i}',f'l{i}',(-5,1,0),(10,19,0),lambda f,X,Y,W,H: None if abs(X-4.5)>5.2*math.sin(math.pi*min(1,(Y+1.5)/H)**.8) else lit(pal[1]) if abs(X-4.5)<1 else cl(BK,1.2+(X+Y)%4*.5),.05,share='l')
        m.G('head',par,(0,y,0),(-10,0,0)); return m,y
    g=dict(length=1,tracks={'b':{S:keys((0,.01,.01,.01),(.2,.9,.7,.9),(.45,1,1.12,1),(.6,1,1,1),(1,1,1,1))},'head':{S:keys((0,.2,.2,.2),(.35,.3,.3,.3),(.6,1.2,1.2,1.2),(.75,1,1,1),(1,1,1,1))}}); idl=dict(length=1.2,tracks={'head':{S:keys((0,1,1,1),(.3,1.12,.92,1.12),(.6,.95,1.08,.95),(1.2,1,1,1))}})
    m,y=base('pod_tickle',YE,4); r=random.Random(3)
    m.C('c','head',(-3,y+7,-3),(6,6,6),lambda f,X,Y,W,H: lit(YE[2+(X+Y)%2]))
    for i in range(40):
        z=1-2*(i+.5)/40; a=i*137.5; tilt=math.degrees(math.acos(z)); m.G(f'z{i}','head',(0,y+10,0),(-tilt,a,0)); m.C(f'z{i}',f'z{i}',(-.5,y+13,-.5),(1,8,1),lambda f,X,Y,W,H: cl(YE,2+(H-Y)*.2),0,share='z'); m.C(f'y{i}',f'z{i}',(-3.5,y+18,0),(7,6,0),lambda f,X,Y,W,H: lit(YE[4 if Y<2 else 3]) if (X+Y)%2==0 and abs(X-3)+Y*.7<4.6 or X==3 else None,.02,share='y')
    m.anim=dict(grow=g,idle=idl); m.save(OUT)
    m,y=base('pod_ember',EM,5); m.C('c','head',(-4,y+4,-4),(8,10,8),lambda f,X,Y,W,H: lit(EM[4 if (X+Y)%3 else 3]))
    def lamp(X,t):
        hw=8*math.sin(math.pi*min(1,t*.92+.06))**.7; d=abs(X)
        return None if d>hw+.4 else lit(EM[3]) if d<.9 or hw-d<1 else lit(EM[2]) if (int(d*2)+int(t*18))%4==0 else (EM[1] if d>3 and int(t*20+d)%5==0 else None) if .22<t<.8 else EM[1]
    for i in range(6): petal(m,f'q{i}','head',(-3*math.sin(math.radians(60*i)),y,-3*math.cos(math.radians(60*i))),60*i,((10,-52),(10,34),(8,36)),16,lamp,24,.05,share='q')
    m.anim=dict(grow=g,idle=idl); m.save(OUT)
    m,y=base('pod_mirage',MI,6); m.groups[-1]['rot']=(-42,0,0)
    q=leaf(18,26,ramp('100828 241050 402080 6038b0 8c60d8 b890f8'),MI,1.5,7,.45)
    for i in range(7): a=360/7*i; petal(m,f'q{i}','head',(-3*math.sin(math.radians(a)),y+2,-3*math.cos(math.radians(a))),a,((12,-74),(14,-10)),18,q,18,.05,share='q')
    m.G('eye','head',(0,y+4,0)); 
    def eye(f,X,Y,W,H):
        d=math.hypot(X+.5-W/2,Y+.5-H/2)
        return lit(MI[4]) if f!='up' else BK[0] if abs(X+.5-W/2)<1.2 and d<5 else lit(MI[3]) if d<4.4 else lit(MI[2]) if d<5.4 else lit((255,255,255))
    m.C('e','eye',(-6,y+3,-6),(12,7,12),eye); m.C('e2','eye',(-4.5,y+4.4,-4.5),(9,7,9),lambda f,X,Y,W,H: eye(f,X+1.5,Y+1.5,12,12) if f=='up' else lit(MI[4]))
    m.anim=dict(grow=g,idle=idl); m.save(OUT)

def wheel():
    """불타는 돌진: 등 뒤에서 도는 가시 바퀴. 긁는 동안 가시가 하나씩 달아오른다"""
    m=Model('ember_wheel',256,256,seed=7); m.G('root',None,(0,0,0)); m.G('w','root',(0,0,0))
    hot=lambda f,x,y,w,h: lit(EM[4]) if y<h*.25 else lit(EM[3]) if (x+y)%3==0 or y<h*.5 else lit(EM[2]) if (x*3+y)%4 else EM[1]
    for i in range(12):
        a=30*i; m.G(f's{i}','w',(0,0,0),(0,0,a)); m.C(f's{i}',f's{i}',(-7,20,-2),(14,5,4),lambda f,x,y,w,h: lit(EM[2]) if (x*5+y*3)%9==0 else cl(BK,1.4+(y==0)*2+(x%4==0)),0,share='s')
        L=17 if i%2 else 25; m.C(f'a{i}',f's{i}',(-3,24,-1.5),(6,round(L*.4),3),lambda f,x,y,w,h: cl(BK,1+(x==1)*2) if (x+y*2)%6 else lit(EM[2]),0,share=f'a{L}'); m.C(f'b{i}',f's{i}',(-2,24+round(L*.4),-1),(4,round(L*.35),2),hot,0,share=f'b{L}'); m.C(f'c{i}',f's{i}',(-1,24+round(L*.75),-.5),(2,round(L*.3),1),hot,0,share=f'c{L}')
    q=leaf(12,16,ramp('2a0a06 5c1808 9c3410 d86018 ffa040 ffd890'),EM,1.2,3,.5)
    for i in range(8): petal(m,f'q{i}','w',(0,0,0),0,((8,0),(8,-16)),12,q,14,.04,share='q'); m.groups[[g['name'] for g in m.groups].index(f'q{i}')]['rot']=(-10,0,45*i)
    m.C('eye','w',(-4,-4,-3),(8,8,5),hot)
    m.anim=dict(idle=dict(length=2,tracks={'w':{R:[[0,0,0,0],[2,0,0,360]]}})); m.save(OUT)
if __name__=='__main__': bud(); rose(); cage(); gloom(); heart(); drill(); pods(); wheel()
