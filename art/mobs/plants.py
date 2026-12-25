"""클로리스의 씨앗 일곱 가지와 자라난 식물, 크기를 비교할 사람. 실행: python3 plants.py <결과 폴더>
식물은 클로리스처럼 두 배 촘촘하다 (게임에서는 0.5배로 그린다). 동작: sleep(잠든 씨앗), grow(2초 뒤 자라남), idle(다 자란 모습)."""
import sys,os,math
from boxkit import *
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'; os.makedirs(OUT,exist_ok=True); R='rotation';P='position';S='scale'
LF=ramp('1d4a2a 2c6b38 43904a 68b45c 9bd37a cdeea4'); GD=ramp('9a6414 e0a020 ffd040 fff0a0')
sn,cs,TAU=math.sin,math.cos,2*math.pi
smooth=lambda a,b,t:(lambda k:k*k*(3-2*k))(max(0,min(1,(t-a)/(b-a))))
ROUND=lambda t: min(1,.38+.75*smooth(0,.5,t))*math.sqrt(max(0,1-max(0,(t-.62)/.38)**2.4))
POINT=lambda t: min(1,.5+.7*smooth(0,.35,t))*(1-max(0,(t-.4)/.6)**1.7)
SEEDS=dict(vine='1c5a2a 2f8f3e 56c850 b4f58a',poison='3c1660 6c2ca4 a050e0 dca4ff',charm='9c2460 e04c90 ff86b8 ffd0e4',melon='9c3c08 e06c14 ff9c34 ffd48c',tree='3c2010 6c3f1e 9c6432 d09a5c',sun='9a6c08 e0a814 ffd83c fff4a0',trap='6c0c14 b81c24 f04038 ff9880')
class Plant:
    def __init__(s,name):
        s.m=m=Model('plant_'+name,256,256,seed=5); s.k=ramp(SEEDS[name]); s.idle={}; s.grow={}; k=s.k
        m.G('root',None,(0,0,0)); m.G('seed','root',(0,0,0)); m.G('plant','root',(0,0,0))
        # 씨앗: 통통한 몸, 빛나는 줄, 떡잎 두 장
        shell=lambda f,x,y,w,h: lit(k[3]) if f not in('up','down') and x in(w//2-1,w//2) and 1<y<h-1 else cl(k,1.6-(y==h-1)+(y<2)*.8+m.n(.2)*.4)
        m.C('seed_a','seed',(-4,1,-4),(8,8,8),shell); m.C('seed_b','seed',(-5,2,-3),(10,5,6),shell); m.C('seed_c','seed',(-3,2,-5),(6,5,10),shell); m.C('seed_d','seed',(-2,8,-2),(4,3,4),m.plain(k,2.4,.2)); m.C('seed_e','seed',(-3,0,-3),(6,2,6),m.plain(k,.8,.2))
        for q in(-1,1): s.leaf(f'sl{q+1}','seed',(0,11,0),(-52,90*q,0),5,[(7,0)],LF,POINT,'leaf')
    def leaf(s,name,parent,at,rot,W,segs,rp,shape,kind='petal',lo=.6,hi=None,infl=.1,share=None):
        x,y,z=at; L=sum(q[0] for q in segs); off=0; par=parent; hi=len(rp)-1.4 if hi is None else hi; m=s.m
        for j,(l,a) in enumerate(segs):
            def p(f,X,Y,w,h,off=off):
                y2=h-1-Y; t=(off+y2+.5)/L; d=abs(X+.5-w/2); hw=shape(t)*W/2
                if d>hw: return None
                i=lo+(hi-lo)*smooth(0,.85,t)
                if kind=='leaf': i=hi+.8 if d<=.6 else i-(int(d+y2)%4==0)-(hw-d<1)*.9
                else: i=hi-1.4 if hw-d<1 or t>.95 else i+.4*(1-d/W)
                return cl(rp,round(i-(f=='south')*.4+m.n(.06)*.4))
            n=name if j==0 else f'{name}_{j+1}'; m.G(n,par,(x,y+off,z),rot if j==0 else (a,0,0)); m.C(n,n,(x-W/2,y+off,z),(W,l,0),p,infl,share=share and f'{share}{j}'); par=n; off+=l
        return par
    def stem(s,name,parent,at,rot,segs,w=3,rp=LF,share='st'):
        """마디가 이어진 줄기. 마지막 마디 이름과 끝 위치를 돌려준다"""
        x,y,z=at; par=parent; off=0; m=s.m
        for j,(l,a) in enumerate(segs):
            n=name if j==0 else f'{name}_{j+1}'; m.G(n,par,(x,y+off,z),rot if j==0 else a); m.C(n,n,(x-w/2,y+off-.4,z-w/2),(w,l+1,w),lambda f,X,Y,W,H: cl(rp,round(1.3+(X%2)*.9+(Y%5==0)*.9)),.1*(1-j*.2),share=f'{share}{w}_{l}'); par=n; off+=l
        return par,(x,y+off,z)
    def mote(s,name,size,pal,keysP,keysS,parent='plant',lit_=True):
        m=s.m; m.G(name,parent,(0,0,0)); m.C(name,name,tuple(-v/2 for v in size),size,lambda f,x,y,w,h:(lit if lit_ else lambda c:c)(cl(pal,2+(x+y)%2)),share='mote%d%d%d'%size); s.idle[name]={P:keysP,S:keysS}
    def rise(s,n,pal,L,rad,h,size=(2,2,2),y0=4,seed=1):
        """빛 알갱이가 떠오른다"""
        r=random.Random(seed)
        for i in range(n):
            a=r.random()*TAU; d=rad*(.4+.6*r.random()); f=r.random(); ks=[];ss=[]
            for q in range(13):
                u=(q/12+f)%1; t=round(q*L/12,3); v=max(.01,sn(u*math.pi)); 
                if q and (q-1)/12+f<1<=q/12+f and u<1/12: ks.append([round(t-.02,3),d*cs(a),y0+h,d*sn(a)]); ss.append([round(t-.02,3),.01,.01,.01])
                ks.append([t,round(d*cs(a+u),2),round(y0+h*u,2),round(d*sn(a+u),2)]); ss.append([t,v,v,v])
            s.mote(f'm{i}',size,pal,ks,ss)
    def wave(s,b,L,fn,n=8): s.idle[b]={R:[[round(q*L/n,3)]+[round(v,2) for v in fn(TAU*q/n)] for q in range(n+1)]}
    def save(s,L,G=3):
        """2초 동안 씨앗이 떨다가 식물이 솟는다"""
        hid=lambda L:{S:[[0,.01,.01,.01],[L,.01,.01,.01]]}; m=s.m
        shake=[[0,0,0,0]]+[[round(q*.1,2),0,0,(2+q*.55)*(1 if q%2 else -1)] for q in range(1,20)]+[[2,0,0,0],[G,0,0,0]]
        m.anim['sleep']=dict(length=3,tracks={'plant':hid(3),'seed':{S:[[0,1,1,1],[1.5,1.05,.95,1.05],[3,1,1,1]]}})
        m.anim['grow']=dict(length=G,tracks={**{b:{c:[[0,*k[0][1:]],[G,*k[0][1:]]] for c,k in t.items()} for b,t in s.idle.items()},**s.grow,'seed':{R:shake,S:[[0,1,1,1],[1.6,1.2,1.2,1.2],[1.95,1.4,1.15,1.4],[2.1,.01,.01,.01],[G,.01,.01,.01]]},'plant':{S:[[0,.01,.01,.01],[1.95,.01,.01,.01],[2.25,.8,1.18,.8],[2.45,1.08,.94,1.08],[2.65,1,1,1],[G,1,1,1]]}})
        m.anim['idle']=dict(length=L,tracks={**s.idle,'seed':hid(L)}); m.save(OUT)

def vine():
    p=Plant('vine')
    for i in range(6):
        a=60*i; r=math.radians(a); at=(-15*sn(r),0,-15*cs(r)); n=f'v{i}'
        e,q=p.stem(n,'plant',at,(-14,a+34,0),[(12,0),(12,(38,0,-16)),(11,(30,0,-34)),(10,(22,0,-46)),(8,(20,0,-50))],3)
        for j in range(1,5): p.leaf(f'{n}l{j}',n+(f'_{j+1}' if j else ''),(at[0],at[1]+12*j+4,at[2]),(-60,90 if j%2 else -90,0),5,[(8,0)],LF,POINT,'leaf',share='vl')
        for j in range(5): p.wave(n+(f'_{j+1}' if j else ''),1.6,lambda u,j=j,i=i:((3+j)*sn(u+i),0,(2+j)*sn(u+i*1.4)))
    for i in range(8): p.leaf(f'g{i}','plant',(0,0,0),(-72,45*i+20,0),7,[(18,0)],LF,POINT,'leaf',share='gl')
    p.save(1.6)
def poison():
    p=Plant('poison'); m=p.m; PU=ramp('2c1048 4c1c78 7a34b0 a860dc d8a4ff f4e0ff'); DL=ramp('10281c 1c4430 2c6440 488a4c 74b458 b4dc78')
    for i in range(8): p.leaf(f'g{i}','plant',(0,0,0),(-58 if i%2 else -36,45*i,0),9,[(15,0),(13,-24)],DL,POINT,'leaf',share='gl')
    for i,(a,l,b) in enumerate(((10,(17,15,9),30),(130,(15,13,8),34),(250,(14,11,8),38),(190,(11,9,7),44),(70,(10,8,6),50))):
        r=math.radians(a); at=(-3*sn(r),2,-3*cs(r)); e,q=p.stem(f's{i}','plant',at,(-14-i*4,a,0),[(l[0],0),(l[1],(-b*.8,0,0)),(l[2],(-b*1.7,0,0))],3 if i<3 else 2,DL)
        for k in range(5): p.leaf(f'b{i}_{k}',e,q,(-26,72*k,0),9,[(8,0),(7,-18)],PU,ROUND,share='bell')
        m.C(f'b{i}_c',e,(q[0]-1.5,q[1]+4,q[2]-1.5),(3,5,3),m.gem(ramp('4c8c1c 8cd43c c8ff6c f4ffc8')),share='core'); p.wave(f's{i}',3,lambda u,i=i:(3*sn(u+i),0,3*cs(u+i)))
    p.rise(16,ramp('5c2490 8c48c8 b878ec e0b4ff'),3,34,26,(4,4,4)); p.save(3)
def charm():
    p=Plant('charm'); m=p.m; PK=ramp('b02c70 e05898 f88cb8 ffb8d4 ffdcea fff6fa')
    for i in range(6): p.leaf(f'g{i}','plant',(0,0,0),(-58,60*i,0),10,[(13,0),(11,-20)],LF,POINT,'leaf',share='gl')
    e,q=p.stem('s','plant',(0,0,0),(-4,0,0),[(16,0),(16,(4,0,0)),(12,(14,0,0))],3)
    for j,a in enumerate((90,-90)): p.leaf(f'sl{j}x','s_2',(0,18+j*6,0),(-52,a,0),8,[(14,0)],LF,POINT,'leaf',share='sl')
    m.G('head',e,q,(-40,0,0))
    for i in range(6): p.leaf(f'a{i}','head',q,(-66,60*i,0),14,[(11,0),(11,-16)],PK,ROUND,share='pa')
    for i in range(6): p.leaf(f'b{i}','head',q,(-34,60*i+30,0),11,[(9,0),(8,-10)],PK,ROUND,hi=5,share='pb')
    for i in range(5): r=TAU*i/5; m.G(f'st{i}','head',q,(-16,72*i,0)); m.C(f'st{i}',f'st{i}',(q[0]-.5,q[1],q[2]-.5),(1,11,1),m.plain(PK,4,.1),share='sta'); m.C(f'sg{i}',f'st{i}',(q[0]-1,q[1]+11,q[2]-1),(2,2,2),m.gem(GD),share='stg')
    p.wave('s',2.4,lambda u:(0,0,5*sn(u))); p.wave('head',2.4,lambda u:(5*sn(2*u),0,6*sn(u-.6)))
    for i in range(6): p.wave(f'a{i}',2.4,lambda u,i=i:(6*sn(u*2+i),0,0))
    # 떠오르는 하트
    h=["_pp_pp_","pwpppp_"[:6]+"p","ppppppp","_ppppp_","__ppp__","___p___"]
    r=random.Random(3)
    for i in range(7):
        n=f'h{i}'; a=TAU*i/7; m.G(n,'plant',(0,0,0)); m.C(n,n,(-3.5,-3,0),(7,6,0),lambda f,x,y,w,H: None if h[y][x]=='_' else lit(PK[5] if h[y][x]=='w' else PK[1]),.12,share='heart'); ks=[];ss=[]
        for q_ in range(13):
            u=(q_/12+i/7)%1; t=round(q_*2.4/12,3); v=max(.01,sn(u*math.pi)*1.1)
            ks.append([t,round((8+22*u)*cs(a),2),round(44+26*u,2),round((8+22*u)*sn(a),2)]); ss.append([t,v,v,v])
        p.idle[n]={P:ks,S:ss}
    p.save(2.4)
def melon():
    p=Plant('melon'); m=p.m; MG=ramp('1c4a1c 2c6e28 4a9638 7cbc4c a8d868'); RD=ramp('a81c28 dc3440 f85c5c ff9c8c')
    def rind(f,x,y,w,h):
        o=(x+(y//3)%2+(f in('east','west'))*2)%6 if f not in('up','down') else (x+y)%6
        return cl(MG,round((3.4 if o in(0,1) else 1.4)+m.n(.3)*.5-(y==h-1)*.6+(f=='up')*.4))
    for i in range(5): p.leaf(f'g{i}','plant',(0,0,0),(-72,72*i+30,0),13,[(13,0),(12,-8)],LF,ROUND,'leaf',share='gl')
    e,q=p.stem('s','plant',(14,0,8),(-6,60,0),[(12,0),(10,(40,0,0)),(9,(44,0,0))],3); m.G('fruit','plant',(0,0,0)); m.C('fruit','fruit',(-12,0,-12),(24,24,24),rind); m.C('knob','fruit',(-2,24,-2),(4,3,4),m.plain(LF,2,.2))
    # 부풀다가 터져 조각 여덟 개와 씨가 튄다
    p.idle['fruit']={S:[[0,1,1,1],[.4,1.12,.96,1.12],[.7,1.04,1.06,1.04],[1.1,1.22,1.08,1.22],[1.4,1.14,1.2,1.14],[1.75,1.42,1.3,1.42],[1.85,1.55,1.4,1.55],[1.9,.01,.01,.01],[3.3,.01,.01,.01],[3.6,1,1,1],[4,1,1,1]]}
    for i in range(18):
        a=TAU*i/18*5; big=i<8; d=34+(i%3)*9; n=f'c{i}'; m.G(n,'plant',(0,0,0)); sz=(8,8,5) if big else (2,3,1)
        m.C(n,n,tuple(-v/2 for v in sz),sz,(lambda f,x,y,w,h: cl(MG,3 if x%3 else 1.4) if f=='north' else rgb('#3a1410') if (x*3+y*5)%11==0 else cl(RD,2 if y<h-1 else 3)) if big else (lambda f,x,y,w,h: rgb('#2a100c')),share='ch%d'%big)
        ks=[[0,0,12,0],[1.88,0,12,0]]+[[round(1.88+.12*q,2),round(d*cs(a)*q/6,1),round(12+(16+i%4*5)*sn(q/6*math.pi)-10*q/6,1),round(d*sn(a)*q/6,1)] for q in range(1,7)]; ks+=[[4,*ks[-1][1:]]]
        p.idle[n]={P:ks,R:[[0,0,0,0],[1.88,0,0,0],[2.6,200+i*20,90,40*i%90],[4,200+i*20,90,40*i%90]],S:[[0,.01,.01,.01],[1.87,.01,.01,.01],[1.9,1,1,1],[3.1,1,1,1],[3.4,.01,.01,.01],[4,.01,.01,.01]]}
    p.save(4)
def tree():
    p=Plant('tree'); m=p.m; BK=ramp('2c1810 46281a 64402a 86593a a97a52'); GR=ramp('1c5a2c 2f7c38 4a9e44 74bf56 a6da74'); 
    bark=lambda f,x,y,w,h: cl(BK,round(1.6+FOLD[(x*2+OFF.get(f,0))%12]*.9+(((x*5+y)%9)==0)*-1+m.n(.2)*.5)) if f not in('up','down') else BK[3]
    def lv(f,x,y,w,h):
        v=m.r.random()
        if f not in('up','down') and y>=h-3 and (x*7+OFF[f])%5<y-h+4: return None
        return rgb('#ffc4dc') if v<.05 else rgb('#fff0f6') if v<.075 else cl(GR,round(2+SH[f]*.5+m.r.choice([-1,-.4,0,.4,1])*1.1))
    m.G('t1','plant',(0,0,0)); m.C('t1','t1',(-7,0,-7),(14,34,14),bark); m.G('t2','t1',(0,34,0)); m.C('t2','t2',(-6,33,-6),(12,30,12),bark)
    for i in range(6):
        a=60*i+15; m.G(f'r{i}','plant',(0,0,0),(0,a,0)); m.G(f'r{i}b',f'r{i}',(0,8,-6),(-28,0,0)); m.C(f'r{i}',f'r{i}b',(-2.5,3,-24),(5,5,19),bark,share='root')
    for i,(x,y,z) in enumerate(((0,66,0),(18,50,4),(-18,52,-4),(4,48,-18),(-4,51,18))): m.G(f'l{i}','t2',(0,60,0)); m.C(f'l{i}',f'l{i}',(x-15,y,z-15),(30,22,30),lv,.05*i,share='leafb'); p.wave(f'l{i}',4,lambda u,i=i:(1.2*sn(u+i),0,1.2*sn(u+i*1.7)))
    p.save(4)
def sun():
    p=Plant('sun'); m=p.m; Y=ramp('a86408 dc9410 f8bc20 ffd94a ffee8c fffbd0'); BR=ramp('3a1c0c 5c3014 804820 a86a34')
    for i in range(5): p.leaf(f'g{i}','plant',(0,0,0),(-66,72*i,0),9,[(15,0)],LF,POINT,'leaf',share='gl')
    e,q=p.stem('s','plant',(0,0,0),(0,0,0),[(18,0),(18,(3,0,0)),(18,(5,0,0))],4)
    for j in range(4): p.leaf(f'l{j}','s'+('_2' if j<2 else '_3'),(0,20+j*8,0),(-52,90 if j%2 else -90,0),10,[(9,0),(8,-24)],LF,ROUND,'leaf',share='sl')
    m.G('head',e,(q[0],q[1]+1,q[2]),(16,0,0)); hx,hy,hz=q[0],q[1]+1,q[2]-3
    for k in range(2):
        for i in range(12): n=f'p{k}_{i}'; m.G(n+'z','head',(hx,hy,hz+k*.8),(0,0,30*i+15*k)); p.leaf(n,n+'z',(hx,hy+6,hz+k*.8),(-14 if k==0 else 6,0,0),6,[(10+k*2,0)],Y,POINT,lo=1.4,hi=4.2,share=f'sp{k}')
    seed_=lambda f,x,y,w,h: cl(BR,round((x+y)%2*1.4+.6)) if max(abs(x+.5-w/2),abs(y+.5-h/2))>2.6 or f!='north' else lit(Y[4 if (x+y)%2 else 3])
    m.C('disc','head',(hx-7,hy-7,hz-1.5),(14,14,4),seed_); m.C('disc2','head',(hx-5,hy-5,hz-2.6),(10,10,2),seed_); m.C('back','head',(hx-4,hy-4,hz+2),(8,8,3),m.plain(LF,2,.3))
    p.wave('s',3,lambda u:(0,0,3*sn(u))); p.wave('head',3,lambda u:(6*sn(u),14*sn(u+1),0)); p.idle['head'][S]=[[0,1,1,1],[.4,1.1,1.1,1.1],[.8,1,1,1],[1.5,1,1,1],[1.9,1.1,1.1,1.1],[2.3,1,1,1],[3,1,1,1]]
    p.rise(16,ramp('e0a820 ffd840 fff080 ffffd8'),3,22,48,(2,2,2),y0=14); p.save(3)
def trap():
    p=Plant('trap'); m=p.m; IN=ramp('6c0c1c a01828 d02c38 f0585c ff9890'); OUTC=ramp('1c4a24 2f7434 4c9c40 80c454 b8e47c')
    for i in range(6): p.leaf(f'g{i}','plant',(0,0,0),(-74,60*i+30,0),11,[(17,0),(12,-6)],LF,POINT,'leaf',share='gl')
    m.C('base','plant',(-10,0,-6),(20,5,12),m.plain(OUTC,1.8,.3))
    def lobe(top):
        def q(f,x,y,w,h):
            if top and f in('north','south') and (x<1+max(0,2-y) or x>=w-1-max(0,2-y)): return None
            if f=='south': return lit(IN[4]) if (x*5+y*7)%23==0 else cl(IN,round(1.8+(y/h)*.8*(1 if top else -.2)+m.n(.2)*.6+(abs(x-w/2)<2)))
            return cl(OUTC,round(2.2+m.n(.25)*.7-(x%8==0)*.8))
        return q
    # 두 잎이 몸을 덥석 문다. 잎의 안쪽(남쪽 면)이 서로 마주 본다
    for s_,a in((0,0),(1,180)):
        n=f'j{s_}'; m.G(n+'y','plant',(0,3,0),(0,a,0)); m.G(n,n+'y',(0,3,-4),(0,0,0)); m.C(n,n,(-19,3,-6),(38,20,2),lobe(0),share='lo0'); m.G(n+'_2',n,(0,22,-5),(24,0,0)); m.C(n+'_2',n+'_2',(-19,22,-6),(38,18,2),lobe(1),.05,share='lo1')
        for i in range(8): x=-16.6+i*4.75; m.G(f'{n}t{i}',n+'_2',(x,39,-5),(36,0,0)); m.C(f'{n}t{i}',f'{n}t{i}',(x-1,39,-6),(2,9,2),lambda f,x,y,w,h: rgb('#fff6dc') if y<7 else rgb('#c8dc84'),share='tooth')
    T=(0,.5,.62,.72,.9,1.1,1.3,2.6,3.2,3.6); op,sh=-62,-10
    for s_ in(0,1):
        p.idle[f'j{s_}']={R:[[t,v,0,0] for t,v in zip(T,(op,op-6,-20,sh+6,sh-5,sh+3,sh,sh-2,op,op))]}; p.idle[f'j{s_}_2']={R:[[t,v,0,0] for t,v in zip(T,(-14,-20,0,6,0,4,2,2,-14,-14))]}
    p.save(3.6)
def legs():
    """하드의 식물이 뿌리를 뽑고 걸을 때 쓰는 다리. 어느 식물이든 밑에 붙인다"""
    m=Model('rootlegs',64,64,seed=9); BR=ramp('2c1a10 4c301c 6e4a2c 946a42'); m.G('root',None,(0,0,0)); t={}
    m.C('clod','root',(-5,8,-5),(10,4,10),lambda f,x,y,w,h: cl(BR,1+(x*3+y*5)%4*.5)); m.C('clod2','root',(-3,6,-3),(6,3,6),lambda f,x,y,w,h: cl(BR,(x+y)%3*.7))
    for i in range(6):
        a=60*i+30; r=math.radians(a); at=(-4*math.sin(r),9,-4*math.cos(r)); n=f'g{i}'; m.G(n+'y','root',at,(0,a,0)); m.G(n,n+'y',at,(-68,0,0)); m.C(n,n,(at[0]-1.5,8.5,at[2]-1.5),(3,9,3),lambda f,x,y,w,h: cl(BR,1+(y+x)%3*.8),.1,share='g'); m.G(n+'_2',n,(at[0],17,at[2]),(-88,0,0)); m.C(n+'_2',n+'_2',(at[0]-1,16.5,at[2]-1),(2,11,2),lambda f,x,y,w,h: cl(BR,.6+(y+x)%3*.8),0,share='g2')
        o=i%2*math.pi; w=lambda fn:[[round(q*.6/8,3)]+[round(v,2) for v in fn(TAU*q/8)] for q in range(9)]
        t[n]={R:w(lambda u:(14*max(0,sn(u+o)),0,0))}; t[n+'y']={R:w(lambda u:(0,18*cs(u+o)*(1 if a<180 else -1),0))}
    m.anim=dict(walk=dict(length=.6,tracks=t),idle=dict(length=1,tracks={})); m.save(OUT)
def mixed():
    """하드의 두 색 씨앗. 왼쪽 반과 오른쪽 반의 색이 다르고, 두 식물이 함께 자란다"""
    for a,b in(('vine','poison'),('charm','trap'),('sun','melon')):
        m=Model(f'seed_{a}_{b}',64,64,seed=5); A,B=ramp(SEEDS[a]),ramp(SEEDS[b]); m.G('root',None,(0,0,0)); m.G('seed','root',(0,0,0))
        def shell(f,x,y,w,h):
            side={'west':1,'east':0}.get(f); right=(x>=w/2) if side is None else side
            if f=='north' or f=='up' or f=='down' : right=x>=w/2+(y%3==0)-(y%3==1)
            if f=='south': right=x<w/2+(y%3==0)-(y%3==1)
            k=A if right else B
            return lit(k[3]) if f not in('up','down') and x in(w//2-1,w//2) and 1<y<h-1 else cl(k,1.6-(y==h-1)+(y<2)*.8+m.n(.2)*.4)
        m.C('a','seed',(-4,1,-4),(8,8,8),shell); m.C('b','seed',(-5,2,-3),(10,5,6),shell); m.C('c','seed',(-3,2,-5),(6,5,10),shell); m.C('d','seed',(-2,8,-2),(4,3,4),shell); m.C('e','seed',(-3,0,-3),(6,2,6),shell)
        for q in(-1,1): m.G(f'l{q+1}','seed',(0,11,0),(-52,90*q,0)); m.C(f'l{q+1}',f'l{q+1}',(-2.5,11,0),(5,7,0),lambda f,x,y,w,h: cl(LF,3+(x==2)) if abs(x-2)<=(0,1,2,2,2,1,0)[y] else None,.1,share='l')
        m.anim=dict(idle=dict(length=1.6,tracks={'seed':{S:[[0,1,1,1],[.8,1.08,.94,1.08],[1.6,1,1,1]],R:[[0,0,0,-4],[.8,0,0,4],[1.6,0,0,-4]]}})); m.save(OUT)
def black():
    """이지를 잡으면 주는 검은 꽃씨. 심으면 하드가 피어난다"""
    BK=ramp('08060c 16101e 2a1e36 443052 644a70'); RD=ramp('4c0828 b0145c ff3c8c ffb0d4'); m=Model('blackseed',64,64,seed=8); m.G('root',None,(0,0,0)); m.G('seed','root',(0,8,0)); an={}
    def sh(f,x,y,w,h):
        if f not in('up','down') and (x*5+y*3+w)%11 in(0,) or (f in('north','south') and x-w//2 in(-1,0) and y%4!=1 and y>1): return lit(RD[2])
        return cl(BK,round(2.6-2.2*y/max(1,h)+m.n(.3)))
    m.C('a','seed',(-5,2,-5),(10,10,10),sh); m.C('b','seed',(-6,4,-3.5),(12,6,7),sh); m.C('c','seed',(-3.5,4,-6),(7,6,12),sh); m.C('d','seed',(-3,11,-3),(6,3,6),sh); m.C('tip','seed',(-1,13.5,-1),(2,4,2),lambda f,x,y,w,h: lit(RD[3]) if y<2 else BK[2]); m.C('e','seed',(-3,0,-3),(6,3,6),sh)
    for i in range(6):
        a=60*i; r=math.radians(a); at=(-3*math.sin(r),10,-3*math.cos(r)); m.G(f'p{i}','seed',at,(-58-(i%2)*24,a,0)); m.C(f'p{i}',f'p{i}',(at[0]-3,10,at[2]),(6,10,0),lambda f,x,y,w,h: None if abs(x-2.5)>(1,2,2.6,3,3,3,3,2.6,2,1)[y] or (x*3+y*5)%13==0 else cl(RD,.4) if abs(x-2.5)<.6 else cl(BK,3.6-y*.25),.08,share='p'); an[f'p{i}']={R:[[0,0,0,0],[1.5,6,0,0],[3,0,0,0]]}
    an['seed']={P:[[0,0,0,0],[1.5,0,1.6,0],[3,0,0,0]],R:[[0,0,0,0],[3,0,360,0]]}; m.anim=dict(idle=dict(length=3,tracks=an)); m.save(OUT)
    # 가방 안의 그림
    from PIL import Image
    im=Image.new('RGBA',(16,16)); px={'k':'0e0914','d':'241a30','m':'443052','l':'644a70','r':'b0145c','p':'ff3c8c','w':'ffb0d4'}
    for y,row in enumerate(['.......w........','..k....p....k...','..kmk..r..kmk...','...kmk.k.kmk....','.kk.kmkmkmk.kk..','.klmkkmlmkkmlk..','..kkkddmddkkk...','...kdmmpmmdk....','..kdmlmpmdmdk...','..kmlmmrmmpdk...','..kmmpmpmmddk...','..kdmmmpmrmdk...','...kdpmrmddk....','....kddpddk.....','.....kkkkk......','................']):
        for x,c in enumerate(row):
            if c!='.': im.putpixel((x,y),tuple(int(px[c][i:i+2],16) for i in(0,2,4))+(255,))
    im.save(f'{OUT}/blackseed_icon.png')
def steve():
    """크기 비교용 사람 (이쪽은 보통 픽셀 크기)"""
    m=Model('person',64,64,seed=3); SKN=ramp('8a5a3c b07a54 cc9670 e0b08a'); BL=ramp('7a4a10 b4761c dc9a30 f0bc58'); NV=ramp('1c2444 2a3868 3c5090 5a72b4'); BRN=ramp('2a160c 442612 5e381c 7a4c28')
    m.G('root',None,(0,0,0)); m.G('body','root',(0,12,0)); m.G('head','body',(0,24,0))
    face=["hhhhhhhh","hhhhhhhh","hsssssss"[:7]+"h","ssssssss","swbssbws","sssddsss","ssdmmdss","ssssssss"]
    m.C('head','head',(-4,24,-4),(8,8,8),m.on(lambda f,x,y,w,h: cl(BRN,1.6+m.n(.3)*.6) if f in('up','south') or f in('east','west') and y<4 else cl(SKN,2.4),'north',face,dict(h=BRN[2],s=SKN[3],d=SKN[1],w=rgb('#ffffff'),b=rgb('#3a5ac0'),m=rgb('#8c4434'))))
    m.C('torso','body',(-4,12,-2),(8,12,4),m.cloth(BL,1.8,fold=.6))
    for s,n in((1,'right'),(-1,'left')):
        m.G(n+'_arm','body',(s*6,22,0)); m.C(n+'_arm',n+'_arm',(4 if s>0 else -8,12,-2),(4,12,4),lambda f,x,y,w,h: cl(BL,2) if y<4 and f!='down' else cl(SKN,2.4),share='arm'); m.G(n+'_leg','root',(s*2,12,0)); m.C(n+'_leg',n+'_leg',(0 if s>0 else -4,0,-2),(4,12,4),lambda f,x,y,w,h: rgb('#4a4a54') if y>8 or f=='down' else cl(NV,1.8+(x%2)*.4),share='leg')
    w=lambda L,fn,n=8:{R:[[round(q*L/n,3)]+[round(v,2) for v in fn(TAU*q/n)] for q in range(n+1)]}
    m.anim=dict(idle=dict(length=3,tracks=dict(right_arm=w(3,lambda u:(2*sn(u),0,3)),left_arm=w(3,lambda u:(-2*sn(u),0,-3)),head=w(3,lambda u:(0,6*sn(u),0)))),
      walk=dict(length=.9,tracks=dict(right_arm=w(.9,lambda u:(-34*sn(u),0,0)),left_arm=w(.9,lambda u:(34*sn(u),0,0)),right_leg=w(.9,lambda u:(34*sn(u),0,0)),left_leg=w(.9,lambda u:(-34*sn(u),0,0)))),
      charmed=dict(length=1.2,tracks=dict(right_arm=w(1.2,lambda u:(82+6*sn(u),0,0)),left_arm=w(1.2,lambda u:(82-6*sn(u),0,0)),right_leg=w(1.2,lambda u:(22*sn(u),0,0)),left_leg=w(1.2,lambda u:(-22*sn(u),0,0)),head=w(1.2,lambda u:(6,0,10*sn(u))))),
      struggle=dict(length=.8,tracks=dict(right_arm=w(.8,lambda u:(120+30*sn(u),0,-14)),left_arm=w(.8,lambda u:(120-30*sn(u),0,14)),body=w(.8,lambda u:(0,10*sn(u),7*sn(u+1))),head=w(.8,lambda u:(10,16*sn(u),0)))),
      sick=dict(length=1.6,tracks=dict(right_arm=w(1.6,lambda u:(46+4*sn(u),-20,0)),left_arm=w(1.6,lambda u:(46+4*sn(u),20,0)),body=w(1.6,lambda u:(-18+3*sn(u),0,4*sn(u))),head=w(1.6,lambda u:(-16,0,0)))))
    # 꽃가루에 걸렸을 때: 꾸벅꾸벅 졸다가 쓰러지기, 재채기하며 폴짝, 횃불 들기, 때리기
    kf=lambda *ks:[list(k) for k in ks]
    m.anim['doze']=dict(length=6,tracks=dict(root={R:kf((0,0,0,0),(2.6,0,0,0),(3.1,88,0,0),(3.2,84,0,0),(3.3,88,0,0),(6,88,0,0)),P:kf((0,0,0,0),(2.6,0,0,0),(3.1,0,2,0),(6,0,2,0))},head={R:kf((0,0,0,0),(.8,-26,0,4),(1,-6,0,0),(1.8,-32,0,-6),(2,-10,0,0),(2.6,-36,0,0),(3.2,0,0,0),(4.4,0,0,3),(6,0,0,0))},right_arm={R:kf((0,0,0,0),(2.6,6,0,0),(3.2,0,0,24),(6,0,0,24))},left_arm={R:kf((0,0,0,0),(2.6,6,0,0),(3.2,0,0,-24),(6,0,0,-24))}))
    m.anim['sneeze']=dict(length=1.6,tracks=dict(root={P:kf((0,0,0,0),(.62,0,0,0),(.86,0,9,3),(1.12,0,0,5),(1.22,0,0,5),(1.6,0,0,0))},head={R:kf((0,0,0,0),(.55,30,0,0),(.68,-34,0,0),(1.1,-20,0,0),(1.6,0,0,0))},body={R:kf((0,0,0,0),(.55,12,0,0),(.68,-26,0,0),(1.1,-10,0,0),(1.6,0,0,0))},right_arm={R:kf((0,20,0,0),(.55,120,-30,0),(.68,132,-34,0),(1.1,40,0,60),(1.6,20,0,0))},left_arm={R:kf((0,20,0,0),(.55,40,0,-30),(.68,20,0,-60),(1.1,30,0,-70),(1.6,20,0,0))},right_leg={R:kf((0,0,0,0),(.62,0,0,0),(.86,-24,0,10),(1.12,0,0,0),(1.6,0,0,0))},left_leg={R:kf((0,0,0,0),(.62,0,0,0),(.86,28,0,-10),(1.12,0,0,0),(1.6,0,0,0))}))
    m.anim['torch']=dict(length=2,tracks=dict(right_arm={R:kf((0,70,0,0),(1,76,0,0),(2,70,0,0))},left_arm={R:kf((0,2,0,-3),(1,-2,0,-3),(2,2,0,-3))}))
    m.anim['hit']=dict(length=1,tracks=dict(right_arm={R:kf((0,20,0,0),(.35,130,0,0),(.55,50,-20,0),(1,20,0,0))},body={R:kf((0,0,0,0),(.35,0,-14,0),(.55,-6,16,0),(1,0,0,0))}))
    m.save(OUT)
if __name__=='__main__': [f() for f in(vine,poison,charm,melon,tree,sun,trap,steve,legs,mixed,black)]
