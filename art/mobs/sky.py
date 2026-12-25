"""꽃 숲의 클로리스가 날아오를 때 쓰는 모델: 큰 나비 날개, 주위를 도는 꽃, 하늘에 피는 큰 꽃. 실행: python3 sky.py <결과 폴더>
클로리스와 같은 두 배 촘촘한 픽셀이다. 날개는 클로리스의 body 뼈에 붙는다."""
import sys,os,math
from boxkit import *
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'; os.makedirs(OUT,exist_ok=True); R='rotation';P='position';S='scale'
PK=ramp('8c2460 d84c94 f78cc0 ffc0dc fff0f6'); MT=ramp('1c5c44 2f9a6c 6cd4a0 b4f4cc eafff0'); GD=ramp('a86c14 e8b02c ffe07c fffbe0'); LF=ramp('1d4a2a 2c6b38 43904a 68b45c 9bd37a cdeea4')
sn=math.sin; TAU=2*math.pi
smooth=lambda a,b,t:(lambda k:k*k*(3-2*k))(max(0,min(1,(t-a)/(b-a))))
wv=lambda L,fn,n=12:[[round(q*L/n,3)]+[round(v,2) for v in fn(TAU*q/n)] for q in range(n+1)]
def wings():
    m=Model('wings',256,256,seed=11); m.G('root',None,(0,0,0))
    # 날개 하나 = 꽃잎 몇 장이 겹친 모양. (방향 각도, 길이, 너비)
    UP=((62,58,24),(38,56,24),(12,44,20)); LOW=((-22,38,20),(-48,40,18))
    def paint(lobes,W,H,ax,ay):
        def p(f,x,y,w,h):
            if f=='south': x=w-1-x
            X=x+.5-ax; Y=(h-1-y)+.5-ay; best=None
            for a,L,wd in lobes:
                r=math.radians(a); u=X*math.cos(r)+Y*math.sin(r); v=-X*math.sin(r)+Y*math.cos(r); t=u/L
                if not 0<=t<=1: continue
                hw=wd/2*min(1,.18+1.25*smooth(0,.62,t))*math.sqrt(max(0,1-max(0,(t-.68)/.32)**2.2)); e=hw-abs(v)
                if e<0: continue
                if best is None or e>best[0]: best=(e,t,v,hw,L)
            if best is None: return None
            e,t,v,hw,L=best
            if e<1.1 or t>.965: return cl(PK,1)
            if abs(v)<.6 and t<.9: return lit(GD[2])
            if abs(abs(v)-hw*.5)<.5 and .25<t<.82: return lit(MT[3])
            d=math.hypot((t-.78)*L,v)
            if d<2.2: return lit(GD[3])
            if d<4: return cl(PK,.6)
            return cl(MT,1.2+3*t+m.n(.12)*.5) if t<.5 else cl(PK,2+2.4*(t-.45)+m.n(.12)*.5)
        return p
    for s,side in((1,'r'),(-1,'l')):
        for name,lobes,W,H,ax,ay in(('up',UP,58,62,0,6),('low',LOW,40,42,0,38)):
            n=f'fly_{name}_{side}'; m.G(n,'root',(s*2,44,7),(0,-s*12,0)); base=paint(lobes,W,H,ax,ay)
            fn=(lambda f,x,y,w,h,b=base: b(f,w-1-x,y,w,h)) if s>0 else base
            m.C(n,n,(2 if s>0 else -2-W,44-ay,7),(W,H,0),fn,.02)
    m.anim=dict(fly=dict(length=1.2,tracks={f'fly_{a}_{b}':{R:wv(1.2,lambda u,s=(1 if b=='r' else -1),k=(0 if a=='up' else .7): (4*sn(u-k),s*(26*sn(u-k)-4),s*5*sn(u-k)))} for a in('up','low') for b in 'rl'})); m.save(OUT)
def bloom():
    """클로리스 주위를 돌다가 날아가는 꽃. 꽃길에 피는 꽃도 이것이다"""
    m=Model('bloom',128,128,seed=12); m.G('root',None,(0,0,0)); m.G('fl','root',(0,0,0))
    def pt(rp,W,L):
        def p(f,X,Y,w,h):
            t=(h-1-Y+.5)/h; hw=W/2*min(1,.4+.8*smooth(0,.5,t))*math.sqrt(max(0,1-max(0,(t-.6)/.4)**2.4)); d=abs(X+.5-w/2)
            return None if d>hw else lit(GD[2]) if d<=.6 and t<.6 else cl(rp,round(.8 if hw-d<1 or t>.92 else 1.6+2.6*t))
        return p
    for q,(n,W,L,t) in enumerate(((6,9,12,74),(5,7,9,40))):
        for i in range(n): a=360/n*i+q*30; r=math.radians(a); at=(-2*math.sin(r),0,-2*math.cos(r)); m.G(f'p{q}_{i}','fl',at,(-t,a,0)); m.C(f'p{q}_{i}',f'p{q}_{i}',(at[0]-W/2,0,at[2]),(W,L,0),pt(PK,W,L),.1,share=f'p{q}')
    m.C('core','fl',(-2.5,0,-2.5),(5,5,5),lambda f,x,y,w,h: lit(GD[2+(x+y)%2])); m.C('core2','fl',(-1.5,4,-1.5),(3,3,3),lambda f,x,y,w,h: lit(GD[3]))
    for i in range(3): m.G(f'l{i}','fl',(0,-1,0),(-100,120*i+20,0)); m.C(f'l{i}',f'l{i}',(-2.5,-1,0),(5,11,0),lambda f,x,y,w,h: cl(LF,3-(x in(0,4))) if abs(x-2)<=(0,1,1,2,2,2,2,2,1,1,0)[y] else None,.08,share='lf')
    m.anim=dict(idle=dict(length=2,tracks={'fl':{R:[[0,0,0,0],[2,0,360,0]]}})); m.save(OUT)
def skyflower():
    """하늘에서 아래를 보고 피는 큰 꽃. 벌어지면서 가운데가 빛난다"""
    m=Model('skyflower',256,256,seed=13); m.G('root',None,(0,0,0)); m.G('fl','root',(0,0,0)); an={}
    def pt(W,L,off,tot,hi):
        def p(f,X,Y,w,h):
            t=(off+Y+.5)/tot; hw=W/2*min(1,.45+.7*smooth(0,.45,t))*math.sqrt(max(0,1-max(0,(t-.6)/.4)**2.4)); d=abs(X+.5-w/2)
            return None if d>hw else cl(PK,1) if hw-d<1.2 or t>.96 else lit(GD[2]) if d<.7 and t<.75 else cl(PK,round(1.4+hi*t+m.n(.1)*.4))
        return p
    for q,(n,W,seg,cl_,op) in enumerate(((8,30,(24,24),12,82),(8,26,(20,18),6,58),(6,18,(14,12),2,34))):
        for i in range(n):
            a=360/n*i+q*22.5; r=math.radians(a); at=(-6*math.sin(r),0,-6*math.cos(r)); y=0; par='fl'
            for j,L in enumerate(seg):
                nm=f's{q}_{i}'+('_2' if j else ''); m.G(nm,par,(at[0],-y,at[2]),(0,a,0) if j==0 else (0,0,0)); m.C(nm,nm,(at[0]-W/2,-y-L,at[2]),(W,L,0),pt(W,L,y,sum(seg),3),.1-.03*j,share=f's{q}{j}'); par=nm; y+=L
                an[nm]={R:[[0,(cl_ if j==0 else -26),0,0],[1.6,(op if j==0 else 14),0,0],[2.2,(op-6 if j==0 else 8),0,0],[3,(op-3 if j==0 else 10),0,0]]}
    m.C('heart','fl',(-7,-9,-7),(14,10,14),lambda f,x,y,w,h: lit(GD[2+(x+y)%2])); m.C('heart2','fl',(-4,-13,-4),(8,5,8),lambda f,x,y,w,h: lit(GD[3]))
    for i in range(6): r=math.radians(60*i); m.G(f'le{i}','fl',(0,2,0),(80,60*i+15,0)); m.C(f'le{i}',f'le{i}',(-8,-34,0),(16,34,0),lambda f,x,y,w,h: None if abs(x+.5-8)>8*math.sin(math.pi*min(1,(y+3)/h)**.8) else cl(LF,4 if abs(x-7.5)<1 else 2+(x+y)%5*.3),.05,share='le')
    m.anim=dict(open=dict(length=3,tracks=an)); m.save(OUT)
if __name__=='__main__': wings(); bloom(); skyflower()
