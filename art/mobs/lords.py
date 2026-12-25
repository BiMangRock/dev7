"""망자의 군주 네 모습: 삼두 좀비, 시체 거미, 뼈 거인, 망자의 왕. 실행: python3 lords.py <결과 폴더>
좀비를 이어 붙인 자리는 모두 하늘색 영혼 실로 꿰매져 있다. 좌표는 boxkit과 같다."""
import sys,os
from boxkit import *
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'; os.makedirs(OUT,exist_ok=True)
R='rotation';P='position';S='scale';Z0=(0,0,0)
SOUL=ramp('14607f 2fb4d6 7df0ff eaffff'); TEAL=ramp('0b2f36 0f4b52 176a70 229088 3cb0a4'); INDIGO=ramp('17163a 25235a 34337a 474797 6462b8')
BROWN=ramp('2a1a14 472d20 69452f 8a5f42 a97f5c'); WINE=ramp('2d0d18 4c1626 6f2136 8f3146 b04c60'); FLESH=ramp('2b0f1c 4e1a2c 742a3c 9a4250 b9626a')
SHOE=ramp('1c1c22 2f2f38 44444f 5c5c69'); CLOTH=ramp('150b26 24133f 371c5e 4b2a7e 6540a3 8a63c9'); AQUA=ramp('0f3f45 1f6f70 3aa79c 7fe0cc d8fff4'); HEAL=ramp('1d6b3a 3fbf5f 9bf58a efffd9')
SHIRTS=[TEAL,WINE,BROWN,TEAL]
k=BONE[0]
FACES=[ # 숨이 붙은 얼굴 셋: 이를 드러냄, 벌린 입, 한쪽 눈
 ["aaaaaaaa","abbbbbba","bccbbccb","bkkcckkb","bywccwyb","ccdbbdcc","cktktktc","bctutucb"],
 ["abbbbbba","bccbbccb","bkkcckkb","bywccwyb","cckbbkcc","cktktktc","ckkkkkkc","cutktukc"],
 ["aaaabbbb","abbbccbb","bccbbkkb","bbrcckkb","brrccwyb","ccrbbdcc","cckkkkdc","cctktkcc"],
 ["aaabbbaa","abbbbbba","bccbbccb","bkkcckkb","bkkcckkb","ccdbbdcc","cckkkkcc","ccktukcc"]] # 넷째는 잠든 얼굴
FP=dict(a=SKIN[0],b=SKIN[1],c=SKIN[2],d=SKIN[3],k=k,y=lit(SOUL[2]),w=lit(SOUL[3]),t=BONE[4],u=BONE[3],r=FLESH[2])

def skin(m,b=2.4,v=.5): return m.plain(SKIN,b,v)
def shirt(m,rp,rag=2,seed=0): return m.cloth(rp,2.9,rag=rag,fold=.8,seed=seed)
def arm(m,rp,cut=6,b=2.6):
    """위쪽은 찢어진 소매, 아래는 살"""
    c=[cut,cut+1,cut-1,cut+2,cut]
    return lambda f,x,y,w,h: cl(rp,2.8+SH[f]*.6+FOLD[(x*2+3)%12]*.5+m.n(.15)*.5-(y==c[(x+OFF[f])%5]-1)) if y<c[(x+OFF[f])%5] else cl(SKIN,b+SH[f]*.6+m.n(.5)-(y==h-1)*.6)
def leg(m,rp=INDIGO,shoe=3): return lambda f,x,y,w,h: cl(SHOE,2+SH[f]*.6+(y==h-shoe)) if y>=h-shoe or f=='down' else cl(rp,2.4+SH[f]*.6+FOLD[(x*2+1)%12]*.5+m.n(.15)*.5)
def bone(m,b=3.4): return lambda f,x,y,w,h: cl(BONE,max(1,b+SH[f]*.5+m.n(.2)*.6+(.6 if y in(0,h-1) else 0)-(.5 if x==w-1 else 0)))
def flesh(m,b=2): return lambda f,x,y,w,h: cl(FLESH,b+SH[f]*.6+(1 if (x*3+y*5)%11==0 else 0)+m.n(.4))
def limb(m,rp,a,b): # 소매, 살, 드러난 뼈가 이어지는 긴 팔
    A,B,C=arm(m,rp,a),bone(m,3),skin(m,2.6)
    return lambda f,x,y,w,h: A(f,x,y,w,h) if y<b or f=='up' else B(f,x,y,w,h) if y<h-5 and x in range(1,w-1) else FLESH[2] if y<h-5 else C(f,x,y,w,h)
def seam(base,xs=(),ys=()):
    """영혼 실로 꿰맨 자국"""
    def p(f,x,y,w,h):
        q=base(f,x,y,w,h)
        if q is None or f in('up','down'): return q
        if any((x==a and y%3!=2) or (abs(x-a)==1 and y%3==1) for a in xs) and f in('north','south'): return lit(SOUL[2 if x in xs else 1])
        if any((y==a and x%3!=2) or (abs(y-a)==1 and x%3==1) for a in ys): return lit(SOUL[2 if y in ys else 1])
        return q
    return p
def hand(m,name,group,x,y,z,s=1,c=5,sh=None):
    """손바닥과 손가락 셋. y는 손목 높이"""
    m.C(name,group,(x-c/2,y-3,z-c/2),(c,3,c),skin(m,2.8),share='palm')
    for i in(-1,0,1): m.C(f'{name}_f{i}',group,(x+i*(c/2-.5)-.5,y-6,z-c/2),(1,3,2),skin(m,3.2,.2),share='finger')
def head(m,name,group,c,face=0,infl=0,jaw=False):
    x,y,z=c; m.C(name,group,(x-4,y-4,z-4),(8,8,8),m.on(skin(m,1.9),'north',FACES[face],FP),infl,share='head%d'%face)
def corpse(m,name,parent,p,rot,v=0,arms=((60,0,20),(30,0,-25)),hr=(-20,0,10),face=3):
    """허리 위만 남은 좀비. p는 허리 자리"""
    x,y,z=p; rp=SHIRTS[v]; m.G(name,parent,p,rot)
    m.C(name+'_body',name,(x-4,y,z-2),(8,11,4),shirt(m,rp,3,v),share='cb%d'%v)
    m.G(name+'_head',name,(x,y+11,z),hr); head(m,name+'_head',name+'_head',(x,y+15,z),face)
    for s,sg,r in(('r',1,arms[0]),('l',-1,arms[1])):
        g=f'{name}_{s}'; m.G(g,name,(x+sg*6,y+9,z),r); m.C(g,g,(x+sg*6-2,y-1,z-2),(4,12,4),arm(m,rp),share='ca%d'%v)
def neckhead(m,n,parent,p,rot,back,face,infl=.3):
    """늘어나는 목: 등뼈 세 마디가 겹쳐 있다가 달려들 때 펴진다"""
    x,y,z=p; q=parent
    for i in range(3):
        g=f'{n}_n{i}'; m.G(g,q,(x,y+i*2,z),rot if i==0 else (0,0,0)); q=g
        m.C(g,g,(x-2,y+i*2-1,z-2),(4,4,4),lambda f,X,Y,w,h: cl(BONE,3.6-(Y in(1,3))*1.6+SH[f]*.4) if Y%2==0 or X in(1,2) else FLESH[2],[.6,.3,0][i],share='neck')
    m.G(n,q,(x,y+6,z),back); head(m,n,n,(x,y+10,z-.5),face,infl); return (x,y+10,z-.5)
def spider_leg(m,n,parent,hip,s,yaw,up,L1,b,rp,foot,z2=4,alt=None):
    """몸에서 위로 꺾였다가 땅으로 내려오는 다리. foot이면 바지 입은 다리, 아니면 팔"""
    import math
    x,y,z=hip; ky=y-L1*math.cos(math.radians(up)); L2=round((ky-(0 if foot else 5))/math.cos(math.radians(b)))
    m.G(n+'_h',parent,hip,(0,yaw*s,0)); m.G(n+'_u',n+'_h',hip,(0,0,up*s)); w=z2
    m.C(n+'_u',n+'_u',(x-w/2,y-L1,z-w/2),(w,L1,w),leg(m,rp,0) if foot else arm(m,rp,8),share=n[:-1]+'u')
    m.G(n+'_l',n+'_u',(x,y-L1,z),(0,0,(b-up)*s))
    m.C(n+'_k',n+'_l',(x-w/2-.5,y-L1-2,z-w/2-.5),(w+1,4,w+1),flesh(m,2.4) if foot else seam(flesh(m,2.4),(),(2,)),share='knee%d%d'%(w,foot))
    kp=(x,y-L1,z); b_=n+'_l'
    if alt:
        b_=f'n_{alt}_{n}'; q=f'q_{alt}_{n}'; m.G(b_,n+'_l',kp); T=round(ky/math.cos(math.radians(b)))
        if alt=='trident': # 삼지창 다리: 끝이 아래를 본다
            m.G(q,n+'_l',(x,y-L1-T+4,z)); a=lambda f,X,Y,w,h: cl(AQUA,2+SH[f]*.5+(Y%5==2)-(Y%5==3))
            m.C(q,q,(x-1,y-L1-T+7,z-1),(2,T-7,2),a,.2,share='tl%d'%T); m.C(q+'c',q,(x-4.5,y-L1-T+6,z-1),(9,2,2),a,share='tlc')
            for i in(-4,0,4): m.C(f'{q}{i}',q,(x+i-.5,y-L1-T-1,z-.5),(1,7,1),lambda f,X,Y,w,h: AQUA[4 if Y>3 else 3],.2,share='tlp')
        elif alt=='killer': m.G(q,n+'_l',kp); m.C(q+'b',q,(x-1,y-L1-T,z-3),(2,T,6),bladep,share='kl%d'%T)
        else: m.G(q,n+'_l',kp); horse_leg(m,q,x,y-L1,z,T,w)
    m.C(n+'_l',b_,(x-w/2,y-L1-L2,z-w/2),(w,L2,w),leg(m,rp) if foot else limb(m,rp,3,6),share=n[:-1]+'l')
    if not foot: hand(m,n+'_hand',b_,x,y-L1-L2+1,z)
def tri(m,n,parent,p,rot):
    """재료: 등에 꽂힌 삼지창 (끝이 박혀 있고 자루가 튀어나온다)"""
    x,y,z=p; m.G(n,parent,p,rot); a=lambda f,X,Y,w,h: cl(AQUA,2+SH[f]*.5+(Y%5==2)+(Y%5==3)*-1)
    m.C(n+'_s',n,(x-.5,y+1,z-.5),(1,24,1),a,.25,share='ts'); m.C(n+'_c',n,(x-3.5,y+2,z-.5),(7,1,1),a,.2,share='tc')
    for i in(-3,3): m.C(f'{n}_p{i}',n,(x+i-.5,y-4,z-.5),(1,6,1),lambda f,X,Y,w,h: AQUA[4 if Y>3 else 3],.1,share='tp')
# ---------- 섞인 좀비의 부품. 뼈 이름의 머리글이 보이는 때를 정한다:
#   p_종류_ = 섞이면 보이고 3마리부터 커진다, q_종류_ = 섞이면 보인다 (크기 그대로), n_종류_ = 섞이면 숨는다, h번호_종류 = 그 순위 머리의 쓰개
KINDS=['trident','storm','healer','killer','horse','commander']
NAVY=ramp('070b1e 121a3d 1f2e66 33499a 5a78d0'); VOLT=ramp('a8691a e89a12 ffd92e fff7b0 ffffff'); CORAL=ramp('6b1d2a b03a3f ea6a55 ffb08a'); WHITE=ramp('57506a 8b8596 bdb7b6 ddd7ca f3eedf'); BURLAP=ramp('2e2216 5c4729 8a6d42 b08f5c cdb07c'); FUR=ramp('1a100c 33211a 553a2a 7b5840 a37d5e')
def storm(m,n,parent,p,rot,L=12):
    """위로 선 번개 삼지창"""
    x,y,z=p; m.G(n,parent,p,rot); g=lambda f,X,Y,w,h: lit(cl(VOLT,3 if (X+Y)%3==0 else 2))
    m.C(n+'_s',n,(x-1,y,z-1),(2,L,2),m.plain(NAVY,2.6,.3),share='ss%d'%L); m.C(n+'_c',n,(x-4,y+L,z-1),(8,2,2),g,share='sc')
    for i in(-3.5,0,3.5): m.C(f'{n}_t{i}',n,(x+i-.5,y+L+2,z-.5),(1,6 if i else 8,1),g,.2,share='st%d'%(6 if i else 8))
def heart(m,n,parent,p,rot=Z0,s=8):
    """초록빛으로 뛰는 심장과 금빛 테"""
    x,y,z=p; m.G(n,parent,p,rot); g=lambda f,X,Y,w,h: lit(cl(HEAL,3 if min(X,Y,w-1-X,h-1-Y)>=2 else 2 if (X+Y)%3 else 1)); G=m.plain(GOLD,2.4,.2)
    m.C(n+'_a',n,(x-s/2,y-s/2,z-s/2),(s,s,s),g,share='ht%d'%s); a=s/2+1
    for i,(o,q) in enumerate((((-a,a,-1),(s+2,1,2)),((-a,-a-1,-1),(s+2,1,2)),((a,-a,-1),(1,s+2,2)),((-a-1,-a,-1),(1,s+2,2)))): m.C(f'{n}_r{i}',n,(x+o[0],y+o[1],z+o[2]),q,G,share='hr%d%d'%(s,i//2))
    for i,(o,q) in enumerate((((-1,-3,-s/2-1),(2,6,1)),((-3,-1,-s/2-1),(6,2,1)))): m.C(f'{n}_x{i}',n,(x+o[0],y+o[1],z+o[2]),q,lambda f,X,Y,w,h:lit(HEAL[3]),share='hx%d'%i)
def bladep(f,x,y,w,h):
    if f in('up','down'): return STEEL[4]
    if f in('north','south'): return STEEL[5] if f=='north' else STEEL[3]
    X=x if f=='west' else w-1-x      # 앞쪽 날이 0이다
    if y>=h-2 and X>1: return None
    return (RED[2] if (y*7+X)%5<2 else STEEL[5]) if X==0 else RED[1] if X==1 and (y*5)%7<3 else cl(STEEL,3+(X==2)+(y%6==0))
def blade(m,n,parent,p,rot,L=18):
    """아래로 뻗은 피 묻은 칼날. 날은 앞(-Z)을 본다"""
    x,y,z=p; m.G(n,parent,p,rot); m.C(n+'_b',n,(x-.5,y-L,z-4),(1,L,7),bladep,.15,share='bl%d'%L); m.C(n+'_g',n,(x-2,y-2,z-3),(4,3,5),m.plain(LEATHER,2.6,.3),share='bg')
def horse_head(m,n,parent,p,rot,neck=8):
    x,y,z=p; b=bone(m,3.2); m.G(n,parent,p,rot); m.C(n+'_n',n,(x-2,y,z-2),(4,neck,5),lambda f,X,Y,w,h: FUR[1] if f=='south' and X in(1,2) else b(f,X,Y,w,h) if Y%3 else BONE[1],share='hn')
    q=n+'_h'; Y=y+neck; m.G(q,n,(x,Y,z),(14,0,0)); eye=lambda f,X,Yy,w,h: lit(RED[4]) if f in('east','west') and Yy==2 and (X if f=='west' else w-1-X) in(3,4) else b(f,X,Yy,w,h)
    m.C(q,q,(x-2.5,Y-2,z-5),(5,6,8),eye,share='hq'); m.C(q+'s',q,(x-2,Y-2,z-11),(4,4,6),lambda f,X,Yy,w,h: k if f=='north' and Yy==1 and X in(0,3) else (BONE[4] if X%2 else k) if f in('east','west','north') and Yy==3 else b(f,X,Yy,w,h),share='hs')
    m.C(q+'p',q,(x-3,Y+2,z-6),(6,3,4),m.plate(STEEL,3,GOLD,False),share='hp'); m.C(q+'c',q,(x-.5,Y+5,z-5),(1,4,1),m.plain(GOLD,2.6,.1),.2,share='hk')
    for sg in(1,-1): m.C(f'{q}e{sg}',q,(x+sg*2-.5,Y+4,z+1),(1,3,1),b,.2,share='he')
def horse_leg(m,g,x,y,z,L,w=4):
    m.C(g+'_a',g,(x-w/2,y-L+6,z-w/2),(w,L-6,w),lambda f,X,Y,W,h: cl(STEEL,3+SH[f]*.6+(Y==3)*2) if Y<4 else cl(BONE,3.4+SH[f]*.5-(Y%5==4)*1.4),share='ga%d%d'%(L,w)); m.C(g+'_b',g,(x-w/2,y-L+3,z-w/2),(w,3,w),bone(m,3.8),.5,share='gb%d'%w); m.C(g+'_c',g,(x-w/2-.5,y-L,z-w/2-1),(w+1,3,w+2),m.plain(SHOE,.8,.3),share='gc%d'%w)
FLAG=["gggggggggggg","g..........g","g.g......g.g","g.gg....gg.g","g..gggggg..g","g..gkggkg..g","g..gggggg..g","g...gkkg...g","g....gg....g","g..........g","g....gg....g","g...gggg...g","gg...gg...gg","_ggg....ggg_","__ggg_gggg__","____g__g____"]
def banner(m,n,parent,p,rot,L=26):
    """찢어진 지휘관 깃발"""
    x,y,z=p; m.G(n,parent,p,rot); c=m.cloth(RED,3,fold=.8); e=dict(g=GOLD[2],k=RED[0]); t=m.on(m.on(c,'north',FLAG,e),'south',FLAG,e)
    m.C(n+'_p',n,(x-.5,y,z-.5),(1,L,1),m.bar(WOOD,2.6),.3,share='fp'); m.C(n+'_x',n,(x-7.5,y+L-3,z-1.5),(15,1,1),m.bar(WOOD,2.8),.2,share='fx'); m.C(n+'_t',n,(x-1,y+L,z-1),(2,4,2),m.plain(GOLD,2.6,.1),share='ft')
    m.G(n+'_flag',n,(x,y+L-3,z-1),(5,0,0)); m.C(n+'_flag',n+'_flag',(x-6,y+L-19,z-2),(12,16,1),t,share='ff')
def hats(m,slot,bn,c):
    """한 머리에 여섯 가지 쓰개를 모두 달아 두고 하나만 보인다"""
    x,y,z=c; g=lambda kd: f'h{slot}_{kd}'
    for kd in KINDS: m.G(g(kd),bn,c)
    def shell_(rp,b,trim):
        def p(f,X,Y,w,h):
            if f=='down' or (f=='north' and 1<=X<=w-2 and Y>=2): return None
            return cl(trim,2+(X+Y)%3/2) if f=='north' else cl(rp,b+SH[f]*.7+FOLD[(X*2+Y)%12]*.4)
        return p
    q=g('trident'); m.C(q,q,(x-5,y-4,z-5),(10,9,10),shell_(AQUA,1.4,CORAL),.4,share='xt'); m.C(q+'f',q,(x-.5,y+5,z-5),(1,6,10),lambda f,X,Y,w,h: None if f in('east','west') and Y<abs(X-5)*.8 else cl(CORAL,1+X%2),.1,share='xtf')
    q=g('storm'); m.C(q,q,(x-5,y+2,z-5),(10,3,10),lambda f,X,Y,w,h: cl(NAVY,2.4+SH[f]*.6) if Y==0 or f in('up','down') else cl(GOLD,2+(X%3==1)),.4,share='xs')
    for i,(a,H) in enumerate(((-4,5),(-1,8),(2,5))):
        m.C(f'{q}{i}',q,(x+a,y+5,z-5.4),(2,H,1),lambda f,X,Y,w,h: None if (Y//2+X)%2 and Y<h-2 and f in('north','south') else lit(VOLT[2+(Y%3==0)]),share='xsb%d'%H)
    q=g('healer'); plus=["..yy..","yyyyyy","yyyyyy","..yy.."]; m.C(q,q,(x-4,y+2,z-4),(8,2,8),m.plain(GOLD,2,.2),.9,share='xh'); m.C(q+'a',q,(x-4,y+4,z-4),(8,6,8),m.on(m.plain(WHITE,3.6,.3),'north',plus,dict(y=lit(HEAL[2])),1,1),.5,share='xha'); m.C(q+'b',q,(x-3,y+10,z-3),(6,3,6),m.plain(WHITE,3.8,.3),.3,share='xhb')
    q=g('killer'); sack=["bbabbbab","babbabbb","bkkkbbbb","bkekbkbk","bkkkbbkb","bbbbbkbk","kskskssk","bbabbabb"]; m.C(q,q,(x-4,y-4,z-4),(8,8,8),m.on(m.plain(BURLAP,2.6,.5),'north',sack,dict(a=BURLAP[1],b=BURLAP[3],k=k,e=lit(RED[4]),s=BONE[3])),1,share='xk'); m.C(q+'k',q,(x-2,y+5,z-2),(4,2,4),m.plain(BURLAP,3,.5),share='xkk'); m.C(q+'t',q,(x-3,y+7,z-3),(6,2,6),m.plain(BURLAP,3.4,.5),share='xkt')
    q=g('horse'); m.C(q,q,(x-4,y+2,z-4),(8,4,8),lambda f,X,Y,w,h: cl(FUR,2.2+SH[f]*.6+m.n(.9)*.8),1.1,share='xo'); m.C(q+'t',q,(x-3,y+6,z-3),(6,3,6),lambda f,X,Y,w,h: cl(BROWN,2.6+SH[f]*.6-(Y%2)),.3,share='xot'); m.C(q+'s',q,(x-.5,y+9,z-.5),(1,4,1),m.plain(GOLD,2.6,.1),.2,share='xos')
    q=g('commander'); m.C(q,q,(x-5,y-4,z-5),(10,9,10),shell_(STEEL,3,GOLD),.4,share='xc'); m.C(q+'r',q,(x-1,y+5,z-5),(2,2,10),m.plain(GOLD,2,.2),.2,share='xcr')
    for sg in(1,-1): m.C(f'{q}{sg}a',q,(x+sg*7-2,y+1,z-1),(4,3,3),bone(m,2.6),share='xca'); m.C(f'{q}{sg}b',q,(x+sg*8.5-1,y+3,z-.5),(2,7,2),bone(m,3.6),share='xcb')
def anim(m,name,L,**tr): m.anim[name]=dict(length=L,tracks={b:{c:[list(q) for q in ks] for c,ks in t.items()} for b,t in tr.items()})
def wave(L,a,n=1,ph=0): # 기본 자세를 중심으로 앞뒤로 흔들린다
    out=[];N=4*n
    for i in range(N+1):
        s=[0,1,0,-1][(i+ph)%4]; out.append([round(L*i/N,3),*(q*s for q in a)])
    return out
Z=(0,0,0)
def seq(*k): return [list(q) for q in k]
def lunge(m,L,names,t0,amt,down=0):
    """목이 뻗어 물고 돌아온다. t0: 물리는 순간들"""
    out={}
    for n,t in zip(names,t0):
        a=max(0,t-.45)
        for i in range(3):
            tr={P:seq((0,0,0,0),(a,0,0,0),(t-.15,0,-1 if i else 0,0),(t,0,amt if i else amt/2,0),(t+.25,0,amt if i else amt/2,0),(t+.7,0,0,0),(L,0,0,0))}
            if i==0: tr[R]=seq((0,0,0,0),(a,0,0,0),(t-.15,14,0,0),(t,-62+down,0,0),(t+.25,-62+down,0,0),(t+.7,0,0,0),(L,0,0,0))
            out[f'{n}_n{i}']=tr
        out[n]={R:seq((0,0,0,0),(a,0,0,0),(t-.15,20,0,0),(t,58-down,0,0),(t+.12,48-down,0,12),(t+.25,58-down,0,-12),(t+.7,0,0,0),(L,0,0,0))}
    return out

# ============================================================ 3마리: 삼두 좀비
def bites(L,plan,amt):
    """plan: {목: [물리는 순간들]}. 여러 번 연달아 문다"""
    out={}
    for n,ts in plan.items():
        P0=[[0,0,0,0]];R0=[[0,0,0,0]];H=[[0,0,0,0]]
        for t in ts:
            P0+=[[t-.3,0,0,0],[t,0,amt,0],[t+.1,0,amt,0],[t+.35,0,0,0]]; R0+=[[t-.3,0,0,0],[t-.13,14,0,0],[t,-62,0,0],[t+.1,-62,0,0],[t+.35,0,0,0]]; H+=[[t-.3,0,0,0],[t-.13,20,0,0],[t,58,0,0],[t+.1,50,0,14],[t+.35,0,0,0]]
        for i in range(3): out[f'{n}_n{i}']={P:P0+[[L,0,0,0]]}|({R:R0+[[L,0,0,0]]} if i==0 else {})
        out[n]={R:H+[[L,0,0,0]]}
    return out
def run(L,a,b,A,n,ph): # a초부터 b초까지 n번 달린다
    return [[0,0,0,0],[a,0,0,0]]+[[round(a+(b-a)*i/(n*2),3),A*(1 if (i+ph)%2 else -1),0,0] for i in range(1,n*2)]+[[b,0,0,0],[L,0,0,0]]
def alive(m,T=3):
    """심장은 뛰고 깃발은 펄럭이고 말 머리는 끄덕인다: 가만히와 걷기에 더한다"""
    for a in('idle','walk'):
        L=m.anim[a]['length']; t=m.anim[a]['tracks']; N=8
        for g in m.groups:
            n=g['name']
            if '_healer_' in n and n[0] in 'pq' and 'halo' not in n: t[n]={S:[[round(L*i/N,3),*([1+.18*(i%2)]*3)] for i in range(N+1)]}
            if n.endswith('_flag'): t[n]={R:wave(L,(9,0,0),2)}
            if n.startswith('p_horse') and n.endswith('_h'): t[n]={R:wave(L,(10,0,0),1,1)}
def three():
    m=Model('lord3',256,256,3)
    m.G('root',None,Z); m.G('body','root',(0,16,0),(-8,0,0))
    for s,x,rp in(('right',5,INDIGO),('left',-5,BROWN)):
        m.G(s+'_leg','root',(x,17,0),(0,-6 if x>0 else 6,0)); b='n_horse_'+s; m.G(b,s+'_leg',(x,17,0)); m.C(s+'_leg',b,(x-3.5,0,-3.5),(7,17,7),seam(leg(m,rp,4),(),(7,)))
        q='q_horse_'+s; m.G(q,s+'_leg',(x,17,0)); horse_leg(m,q,x,17,0,17,6)
        m.C(s+'_toe',b,(x-3.5,0,-6),(7,3,3),m.plain(SHOE,2.4,.2),share='toe')
    parts=[WINE,TEAL,BROWN]; ps=[shirt(m,q,0,i) for i,q in enumerate(parts)]
    def tor(f,x,y,w,h):
        i=min(2,x*3//w) if w>12 else (0 if f=='east' else 2)
        if f=='north' and 8<=x<=11 and 9<=y<=14: return (BONE[4 if x in(8,11) else 3] if y%2 else k)       # 드러난 갈비뼈
        if f=='north' and 7<=x<=12 and 8<=y<=15 and (x+y)%3: return FLESH[2]
        return ps[i](f,x,y,w,h)
    m.C('torso','body',(-9,16,-5),(18,18,10),seam(tor,(5,13)),.2)
    m.C('hump','body',(-10,28,-3),(20,8,11),seam(shirt(m,TEAL,0,4),(6,14)),.1)
    m.C('belt','body',(-9,15,-5),(18,3,10),m.on(m.plain(LEATHER,2,.2),'north',["..k..","kkskk","..k.."],dict(k=BONE[3],s=lit(SOUL[2])),6),.5)
    for i,(x,rp) in enumerate(((7,WINE),(-7,BROWN))): # 허리에 매달린 세 번째 좀비의 다리
        if i: m.G('spare','body',(-9.5,19,2),(12,0,-14)); m.C('spare','spare',(-11.5,9,0),(4,10,4),leg(m,INDIGO))
    hats(m,0,'head',neckhead(m,'head','body',(0,33,-3),(-6,0,0),(12,0,0),1,.6))
    hats(m,1,'head_r',neckhead(m,'head_r','body',(7.5,33,-2),(0,-34,-34),(8,0,16),0,.1)); hats(m,2,'head_l',neckhead(m,'head_l','body',(-7.5,33,-2),(0,34,34),(8,0,-16),2,.1))
    for s,sg,rp,r in(('right',1,WINE,(38,0,14)),('left',-1,BROWN,(62,0,-10))):
        x=sg*12.5; m.G(s+'_arm','body',(x,33,1),r); m.C(s+'_shoulder',s+'_arm',(x-4,27,-3),(8,8,8),seam(shirt(m,rp,2,3),(),(4,)),.2)
        m.C(s+'_arm',s+'_arm',(x-3,17,-2),(6,13,6),arm(m,rp,3)); m.G(s+'_fore',s+'_arm',(x,18,1),(26,0,0)); m.C(s+'_fore',s+'_fore',(x-3.5,7,-2.5),(7,12,7),seam(skin(m,2.6),(),(4,)))
        hand(m,s+'_hand',s+'_fore',x,8,1,c=7)
    m.G('third_arm','body',(2,35,6),(150,-14,8)); m.C('third_arm','third_arm',(0,24,4),(4,12,4),arm(m,TEAL)); m.G('third_fore','third_arm',(2,25,6),(-70,0,0)); m.C('third_fore','third_fore',(.5,15,4.5),(3,11,3),bone(m)); m.G('n_killer_hand','third_fore',(2,16,6)); hand(m,'third_hand','n_killer_hand',2,16,6)
    tri(m,'p_trident_1','body',(7,34,6),(38,0,-22)); tri(m,'p_trident_2','body',(-7,33,6),(46,0,26))
    storm(m,'p_storm_1','body',(12,35,2),(12,0,-38)); storm(m,'p_storm_2','body',(-12,35,2),(12,0,38)); storm(m,'p_storm_3','body',(0,34,7),(16,0,0),18)
    heart(m,'p_healer_1','body',(0,24,-5),(0,0,0),6)
    blade(m,'p_killer_1','third_fore',(2,17,6),(0,0,0),20); blade(m,'p_killer_2','right_fore',(16.5,12,1),(-18,0,8),16); blade(m,'p_killer_3','left_fore',(-16.5,12,1),(-18,0,-8),16)
    m.G('p_horse_1','body',(0,17,5),(-28,0,0)); m.C('p_horse_1','p_horse_1',(-2,4,5),(4,14,2),m.cloth(FUR,2.4,rag=4,seed=8)); banner(m,'p_commander_1','body',(0,32,8),(10,0,0),32)
    m.C('p_commander_1b','p_commander_1',(-3,30,6),(6,4,4),m.plain(LEATHER,2.4,.2))
    for s,sg in(('right',1),('left',-1)): g='q_commander_'+s; m.G(g,s+'_arm',(sg*12.5,33,1)); m.C(g,g,(sg*12.5-4.5,30,-3.5),(9,6,9),m.plate(STEEL,3,GOLD),.3,share='pau')
    m.G('q_normal_1','right_arm',(12.5,33,1)); m.C('q_normal_1','q_normal_1',(8,30,-3.5),(9,6,9),m.plate(STEEL,2.6),.3); m.G('q_normal_2','body',(0,24,0)); m.C('q_normal_2','q_normal_2',(-9,18,-6),(6,9,2),m.plate(STEEL,3))
    N=['head','head_r','head_l']
    sway={n+'_n0':{R:wave(3,(4,0,3),1,i)} for i,n in enumerate(N)}|{n:{R:wave(3,(3,8,4),1,i+1)} for i,n in enumerate(N)}
    anim(m,'idle',3,body={R:wave(3,(1.5,0,1))},right_arm={R:wave(3,(5,0,0))},left_arm={R:wave(3,(5,0,0),1,2)},third_fore={R:wave(3,(16,0,10),2)},spare={R:wave(3,(8,0,0))},**sway)
    anim(m,'walk',1.4,right_leg={R:wave(1.4,(26,0,0),1,1)},left_leg={R:wave(1.4,(26,0,0),1,3)},root={P:wave(1.4,(0,.7,0),2),R:wave(1.4,(0,0,4),1,1)},body={R:wave(1.4,(3,4,0),1,1)},right_arm={R:wave(1.4,(14,0,0),1,3)},left_arm={R:wave(1.4,(14,0,0),1,1)},spare={R:wave(1.4,(24,0,0))},third_fore={R:wave(1.4,(20,0,0),2)},**{n:{R:wave(1.4,(5,0,6),1,i)} for i,n in enumerate(N)})
    anim(m,'bite',2.6,body={R:seq((0,0,0,0),(.6,16,0,0),(.8,-10,0,0),(1.2,-10,0,0),(1.9,0,0,0),(2.6,0,0,0))},right_arm={R:seq((0,0,0,0),(.6,-50,0,40),(1.2,-50,0,40),(2,0,0,0),(2.6,0,0,0))},left_arm={R:seq((0,0,0,0),(.6,-70,0,-40),(1.2,-70,0,-40),(2,0,0,0),(2.6,0,0,0))},**lunge(m,2.6,N,(.9,.9,.9),9))
    anim(m,'smash',2,body={R:seq((0,0,0,0),(.6,18,0,0),(.8,20,0,0),(.95,-28,0,0),(1.3,-28,0,0),(2,0,0,0))},right_arm={R:seq((0,0,0,0),(.6,110,0,0),(.8,114,0,0),(.95,6,0,-10),(1.3,6,0,-10),(2,0,0,0))},left_arm={R:seq((0,0,0,0),(.6,86,0,0),(.8,90,0,0),(.95,-18,0,10),(1.3,-18,0,10),(2,0,0,0))},third_arm={R:seq((0,0,0,0),(.8,40,0,0),(.95,-90,0,0),(1.3,-90,0,0),(2,0,0,0))},root={P:seq((0,0,0,0),(.8,0,0,3),(.95,0,-1,-5),(1.3,0,-1,-5),(2,0,0,0))})
    # ---- 섞인 좀비가 정하는 스킬
    snap=lambda *t:[[0,0,0,0]]+[q for x in t for q in([x-.22,18,0,0],[x,-20,0,0],[x+.14,-12,0,0])]+[[t[-1]+.6,0,0,0],[2.6,0,0,0]]
    anim(m,'spit',2.6,body={R:snap(.9,1.35)},**{n+'_n0':{R:snap(.9,1.35)} for n in N},right_arm={R:seq((0,0,0,0),(.6,-50,0,36),(1.5,-50,0,36),(2.1,0,0,0),(2.6,0,0,0))},left_arm={R:seq((0,0,0,0),(.6,-74,0,-36),(1.5,-74,0,-36),(2.1,0,0,0),(2.6,0,0,0))})
    anim(m,'breath',3.4,body={R:seq((0,0,0,0),(.5,14,0,0),(.8,-8,44,0),(2.5,-8,-44,0),(3,0,0,0),(3.4,0,0,0))},**{n+'_n0':{R:seq((0,0,0,0),(.5,20,0,0),(.8,-26,0,0),(2.5,-26,0,0),(3,0,0,0),(3.4,0,0,0))} for n in N},right_arm={R:seq((0,0,0,0),(.6,-60,0,40),(2.6,-60,0,40),(3.4,0,0,0))},left_arm={R:seq((0,0,0,0),(.6,-80,0,-40),(2.6,-80,0,-40),(3.4,0,0,0))})
    up=seq((0,0,0,0),(.6,0,5,0),(2.4,0,5,0),(3,0,0,0),(3.2,0,0,0))
    anim(m,'mend',3.2,**bites(3.2,{'head':[1,2],'head_r':[1.45,2.3]},8),**{f'head_l_n{i}':{P:up} for i in(1,2)},head_l_n0={R:seq((0,0,0,0),(.6,10,0,-26),(2.4,10,0,-26),(3,0,0,0),(3.2,0,0,0))},head_l={R:seq((0,0,0,0),(.6,16,0,-8),(2.4,22,0,-8),(3,0,0,0),(3.2,0,0,0))})
    anim(m,'frenzy',3.2,**bites(3.2,{'head':[.6,1.85],'head_r':[1.15,2.12],'head_l':[1.55,2.34]},9),body={R:seq((0,0,0,0),(.6,-8,0,0),(1.15,-10,-10,0),(1.55,-12,10,0),(1.85,-14,0,0),(2.12,-16,-10,0),(2.34,-18,10,0),(2.8,0,0,0),(3.2,0,0,0))},right_arm={R:run(3.2,.5,2.6,34,4,0)},left_arm={R:run(3.2,.5,2.6,34,4,1)})
    anim(m,'gallop',3,body={R:seq((0,0,0,0),(.5,14,0,0),(.8,-24,0,0),(2,-24,0,0),(2.4,0,0,0),(3,0,0,0))},right_leg={R:run(3,.6,2.2,44,5,0)},left_leg={R:run(3,.6,2.2,44,5,1)},right_arm={R:seq((0,0,0,0),(.8,-80,0,16),(2,-80,0,16),(2.6,0,0,0),(3,0,0,0))},left_arm={R:seq((0,0,0,0),(.8,-100,0,-16),(2,-100,0,-16),(2.6,0,0,0),(3,0,0,0))})
    anim(m,'roar',3,body={R:seq((0,0,0,0),(.6,-12,0,0),(.9,16,0,0),(2,16,0,0),(2.6,0,0,0),(3,0,0,0))},**{n:{R:seq((0,0,0,0),(.9,22,0,0),(1.2,26,0,6),(1.4,22,0,-6),(1.7,26,0,6),(2,20,0,0),(2.6,0,0,0),(3,0,0,0))} for n in N},right_arm={R:seq((0,0,0,0),(.9,10,0,56),(2,10,0,56),(2.6,0,0,0),(3,0,0,0))},left_arm={R:seq((0,0,0,0),(.9,-10,0,-56),(2,-10,0,-56),(2.6,0,0,0),(3,0,0,0))})
    alive(m); m.save(OUT)

# ============================================================ 6마리: 시체 거미
def spider():
    m=Model('lord6',256,256,6); m.G('root',None,Z); m.G('body','root',(0,14,0))
    m.C('chest','body',(-8,10,-12),(16,9,15),seam(shirt(m,TEAL,0,2),(5,11)),.2)
    m.C('belly','body',(-6,8,-10),(12,3,20),lambda f,x,y,w,h: BONE[3] if f=='down' and y%3==0 else cl(FLESH,1.6+m.n(.4)))
    m.G('abdomen','body',(0,14,3),(12,0,0))
    sh=[shirt(m,q,0,i+2) for i,q in enumerate((WINE,BROWN,INDIGO))]
    m.C('abdomen','abdomen',(-10,9,3),(20,13,18),seam(lambda f,x,y,w,h: sh[(x*3//w+(f in('east','west')))%3](f,x,y,w,h),(6,13),(6,)),.2)
    m.C('rump','abdomen',(-7,11,20),(14,9,5),seam(flesh(m,2.2),(7,)),.1)
    # 앞머리: 가운데는 거꾸로 매달렸다
    m.G('neck','body',(0,14,-12),(-6,0,0)); m.C('neck','neck',(-3,11,-15),(6,6,5),flesh(m)); m.G('head','neck',(0,14,-19),(0,0,180)); head(m,'head','head',(0,14,-19),1,.7)
    for s,sg,f in(('r',1,0),('l',-1,2)): m.G('head_'+s,'body',(sg*7,16,-11),(-8,-34*sg,-24*sg)); head(m,'head_'+s,'head_'+s,(sg*8,19,-14),f)
    for s,sg in(('r',1),('l',-1)): # 입 옆에서 꿈틀대는 두 손
        m.G('claw_'+s,'neck',(sg*5,11,-14),(62,0,sg*-10)); b='n_killer_claw_'+s; m.G(b,'claw_'+s,(sg*5,11,-14)); m.C('claw_'+s,b,(sg*5-1.5,3,-15.5),(3,9,3),arm(m,BROWN,3),share='claw'); hand(m,'chand_'+s,b,sg*5,4,-14); blade(m,'p_killer_claw_'+s,'claw_'+s,(sg*7,10,-14),(-8,sg*-14,0),14)
    corpse(m,'rider1','abdomen',(4,20,8),(-10,-24,-22),1,((110,0,30),(20,0,-30)),(16,0,12),0)
    corpse(m,'rider2','abdomen',(-5,20,15),(28,150,12),2,((60,0,20),(130,0,-20)),(-10,0,-10),3)
    m.G('ribs','abdomen',(0,22,20),(26,0,0))
    for i in range(3):
        for sg in(1,-1): g=f'rib{i}{sg}'; m.G(g,'ribs',(sg*2,21,12+i*5),(0,0,sg*-28)); m.C(g,g,(sg*2-1,19,11+i*5),(2,9,2),bone(m),share='rib')
    # 여덟 다리: 팔 넷, 다리 넷
    legs=[(42,8,0),(14,2,1),(-14,3,0),(-44,9,1)]
    for i,(yaw,dz,ft) in enumerate(legs):
        for s,sg in(('r',1),('l',-1)): spider_leg(m,f'leg{i}{s}','body',(sg*7.5,14,[-9,-3,3,9][i]),sg,yaw,[128,118,120,130][i],15,[20,14,14,22][i],[TEAL,INDIGO,WINE,BROWN][i],bool(ft),4,['trident','horse','killer','horse'][i])
    tri(m,'p_trident_1','abdomen',(7,21,17),(34,0,-34)); tri(m,'p_trident_2','abdomen',(-8,20,7),(8,0,36))
    for i,(x,z,a,b) in enumerate(((9,6,-10,-52),(-9,6,-10,52),(6,19,34,-26),(-6,19,34,26),(0,3,-24,0))): storm(m,f'p_storm_{i}','abdomen',(x,20,z),(a,0,b))
    heart(m,'p_healer_1','body',(0,20,-6),(-50,0,0),8); heart(m,'p_healer_2','abdomen',(0,16,25),(0,180,0),6)
    banner(m,'p_commander_1','abdomen',(0,21,12),(2,0,0),34); m.G('q_commander_1','body',(0,18,-5)); m.C('q_commander_1','q_commander_1',(-8.5,16,-13),(17,4,14),m.plate(STEEL,3,GOLD),.3)
    horse_head(m,'p_horse_1','body',(0,18,-10),(-30,0,0),9)
    m.G('q_normal_1','body',(0,18,-5)); m.C('q_normal_1','q_normal_1',(-8.5,15,-11),(12,5,9),m.plate(STEEL,2.6),.3)
    L=lambda i,s:f'leg{i}{s}'
    def gait(T,yaw,lift):
        o={}
        for i in range(4):
            for s,sg in(('r',1),('l',-1)):
                ph=0 if (i+(s=='l'))%2 else 2
                o[L(i,s)+'_h']={R:wave(T,(0,yaw*sg,0),1,ph)}; o[L(i,s)+'_u']={R:[[t,0,0,max(0,q)*sg] for t,_,_,q in wave(T,(0,0,lift),1,ph+1)]}
        return o
    twitch={'head':{R:seq((0,0,0,0),(.9,0,0,0),(1,0,0,26),(1.2,0,0,-18),(1.35,0,0,0),(3,0,0,0))},'head_r':{R:wave(3,(6,10,0))},'head_l':{R:wave(3,(6,10,0),1,1)},'rider1':{R:wave(3,(8,0,8))},'rider1_r':{R:wave(3,(24,0,0),2)},'rider2_l':{R:wave(3,(20,0,10))},'claw_r':{R:wave(3,(18,0,0),3)},'claw_l':{R:wave(3,(18,0,0),3,2)}}
    anim(m,'idle',3,body={P:wave(3,(0,.8,0))},abdomen={R:wave(3,(3,0,2))},**{L(i,s)+'_u':{R:wave(3,(0,0,2.5),1,i)} for i in range(4) for s in 'rl'},**twitch)
    T=.7; tw={b:{R:wave(T,(12,0,8),1,i)} for i,b in enumerate(('rider1','rider2','head_r','head_l'))}
    anim(m,'walk',T,body={P:wave(T,(0,.9,0),2),R:wave(T,(0,3,2))},abdomen={R:wave(T,(4,5,0))},**gait(T,24,16),**tw,claw_r={R:wave(T,(24,0,0))},claw_l={R:wave(T,(24,0,0),1,2)})
    up={};tuck={}
    for i in range(4):
        for s,sg in(('r',1),('l',-1)):
            f=1 if i<2 else -1
            up[L(i,s)+'_u']={R:seq((0,0,0,0),(.6,0,0,14*sg),(.85,0,0,16*sg),(1,0,0,-24*sg),(1.35,0,0,24*sg),(1.6,0,0,-4*sg),(1.8,0,0,10*sg),(2.6,0,0,0))}
            up[L(i,s)+'_h']={R:seq((0,0,0,0),(.85,0,0,0),(1.05,0,-26*sg,0),(1.4,0,30*f*sg,0),(1.6,0,0,0),(2.6,0,0,0))}
    anim(m,'pounce',2.6,body={P:seq((0,0,0,0),(.6,0,-5,4),(.85,0,-6,5),(1,0,3,0),(1.6,0,-2,0),(1.8,0,-4,0),(2.6,0,0,0)),R:seq((0,0,0,0),(.85,-6,0,0),(1.05,24,0,0),(1.4,-8,0,0),(1.6,-12,0,0),(2.6,0,0,0))},neck={R:seq((0,0,0,0),(1.4,20,0,0),(1.62,-20,0,0),(1.8,14,0,0),(2,-20,0,0),(2.6,0,0,0))},claw_r={R:seq((0,0,0,0),(1.1,60,0,0),(1.6,-20,0,0),(2.6,0,0,0))},claw_l={R:seq((0,0,0,0),(1.1,60,0,0),(1.6,-20,0,0),(2.6,0,0,0))},rider1={R:seq((0,0,0,0),(1.1,40,0,0),(1.6,-30,0,0),(2.6,0,0,0))},**up)
    # ---- 섞인 좀비가 정하는 스킬
    fr={}
    for s_,sg in(('r',1),('l',-1)): fr['leg0'+s_+'_u']={R:seq((0,0,0,0),(.75,0,0,44*sg),(.88,0,0,46*sg),(1,0,0,-16*sg),(1.7,0,0,-16*sg),(2.2,0,0,0),(2.6,0,0,0))}; fr['leg0'+s_+'_h']={R:seq((0,0,0,0),(.75,0,30*sg,0),(1.7,0,34*sg,0),(2.2,0,0,0),(2.6,0,0,0))}
    anim(m,'pin',2.6,body={R:seq((0,0,0,0),(.75,16,0,0),(1,-14,0,0),(1.7,-14,0,0),(2.2,0,0,0),(2.6,0,0,0)),P:seq((0,0,0,0),(.75,0,4,4),(1,0,-1,-10),(1.7,0,-1,-10),(2.2,0,0,0),(2.6,0,0,0))},neck={R:seq((0,0,0,0),(1,10,0,0),(1.2,-20,0,0),(1.4,14,0,0),(1.6,-20,0,0),(2.2,0,0,0),(2.6,0,0,0))},**fr)
    hg={}
    for i in range(4):
        for s_,sg in(('r',1),('l',-1)): hg[L(i,s_)+'_u']={R:wave(2,(0,0,4),1,i)}; hg[L(i,s_)+'_l']={R:[[0,0,0,-46*sg],[1,0,0,-54*sg],[2,0,0,-46*sg]]}
    anim(m,'hang',2,**hg)
    beat=seq((0,1,1,1),(.6,1,1,1),(.8,1.28,1.2,1.28),(1,1,1,1),(1.25,1.28,1.2,1.28),(1.45,1,1,1),(1.7,1.28,1.2,1.28),(1.9,1,1,1),(3.2,1,1,1))
    anim(m,'lay',3.2,body={P:seq((0,0,0,0),(.5,0,-4,0),(2,0,-4,0),(2.6,0,0,0),(3.2,0,0,0))},abdomen={S:beat,R:seq((0,0,0,0),(.5,14,0,0),(2,14,0,0),(2.6,0,0,0),(3.2,0,0,0))},**{L(i,s_)+'_u':{R:seq((0,0,0,0),(.5,0,0,12*sg),(2,0,0,12*sg),(2.6,0,0,0),(3.2,0,0,0))} for i in range(4) for s_,sg in(('r',1),('l',-1))})
    alive(m); m.save(OUT)

# ============================================================ 9마리: 뼈 거인
SKULL=["..aaaaaaaaaa..","aaaaaaaaaaaaaa","aabaaaaaaaabaa","akkkkaaaakkkka","kkyykkaakkyykk","kkywkkaakkwykk","akkkkaaaakkkka","baaaakaakaaaab","bbaaakaakaaabb",".baaaaaaaaaab.","ctktktktktktkc"]
KP=dict(a=BONE[4],b=BONE[3],c=BONE[2],k=k,y=lit(SOUL[2]),w=lit(SOUL[3]),t=BONE[4])
def big_skull(m,n,parent,p,rot=Z,horns=False):
    """머리 자리 p는 턱관절"""
    x,y,z=p; m.G(n,parent,p,rot); b=bone(m,3.2)
    def sk(f,X,Y,w,h):
        if f=='north': return KP.get(SKULL[Y][X],BONE[3]) if SKULL[Y][X]!='a' or (X*5+Y*3)%7 else BONE[3]
        if f in('east','west') and Y>8 and (X>=4 if f=='west' else X<=w-5): return BONE[1]
        return b(f,X,Y,w,h)
    m.C(n,n,(x-7,y+1,z-9),(14,11,12),sk)
    m.G(n+'_jaw',n,(x,y+2,z+1),(6,0,0)); m.C(n+'_jaw',n+'_jaw',(x-6,y-2,z-8.5),(12,4,9),lambda f,X,Y,w,h: (BONE[4] if X%2 else k) if f=='north' and Y==0 else k if f=='up' else cl(BONE,3-(Y>1)*.8+SH[f]*.4))
    if horns: # 왕: 금관과 휘어진 큰 뿔
        m.C(n+'_band',n,(x-7,y+10,z-9),(14,3,12),lambda f,X,Y,w,h: None if f in('north','south','east','west') and Y==0 and X%3==1 else lit(SOUL[2]) if f=='north' and X in(6,7) and Y==1 else cl(GOLD,2.4+SH[f]*.6-(Y==2)),.5)
        for s,sg in(('r',1),('l',-1)):
            q=n;X=x+sg*7;Y=y+8
            for i,(L,w,r) in enumerate(((8,4,-74),(8,3,40),(7,2,36))):
                g=f'{n}_horn{s}{i}'; m.G(g,q,(X,Y,z-3),(0,0,r*sg)); m.C(g,g,(X-w/2,Y-(1 if i else 0),z-3-w/2),(w,L+1,w),bone(m,[2.4,3,3.8][i]),share='hn%d'%i); q=g;Y+=L
        return
    for i,(a,h,r) in enumerate(((5,5,-26),(2.5,7,-10),(-2.5,7,10),(-5,5,26))): # 뼈 왕관
        g=f'{n}_spike{i}'; m.G(g,n,(x+a,y+11,z-6),(8,0,r)); m.C(g,g,(x+a-1,y+11,z-7),(2,h,2),bone(m,3.8),share='sp%d'%h)
def fist(m,n,group,c,s=1):
    """머리 세 개를 뭉친 주먹"""
    x,y,z=c; m.C(n,group,(x-5.5,y-9,z-5.5),(11,10,11),seam(flesh(m,2),(5,),(5,)),share='fist')
    for i,(a,b,d,r,f) in enumerate(((2.5,-4,-4,(20,-20,14),3),(-3,-6,-3,(10,30,-20),3),(0,-5,4.5,(0,180,10),2))):
        g=f'{n}_h{i}'; m.G(g,group,(x+a,y+b,z+d),r); head(m,g,g,(x+a,y+b,z+d),f)
def big_arm(m,s,parent,p,r,fr,L1=17,L2=17,vis=True):
    x,y,z=p; m.G(s+'_arm',parent,p,r); m.C(s+'_arm',s+'_arm',(x-2.5,y-L1,z-2.5),(5,L1,5),bone(m),share='ua'); m.C(s+'_meat',s+'_arm',(x-3.5,y-9,z-3.5),(7,10,7),seam(arm(m,WINE if x>0 else BROWN,7),(),(5,)),.2)
    m.G(s+'_fore',s+'_arm',(x,y-L1,z),fr); m.C(s+'_elbow',s+'_fore',(x-3.5,y-L1-3,z-3.5),(7,6,7),bone(m,3),share='el')
    for i in(-1,1): m.C(f'{s}_fore{i}',s+'_fore',(x+i*2-1.5,y-L1-L2,z-1.5),(3,L2,3),bone(m),share='fa')
    m.C(s+'_wrap',s+'_fore',(x-4,y-L1-13,z-3),(8,5,6),seam(flesh(m),(),(2,)),share='wr'); m.G(s+'_fist',s+'_fore',(x,y-L1-L2,z)); fist(m,s+'_fist',s+'_fist',(x,y-L1-L2,z))
def ribcage(m,parent,y0,w=11):
    """갈비 다섯 쌍. 안이 비어 영혼 심장이 보인다"""
    for i in range(5):
        y=y0+i*4; d=[-2,-1,0,0,-1][i]; W=w+d
        for sg in(1,-1):
            m.C(f'rs{i}{sg}',parent,(sg*W-(2 if sg>0 else 0),y,-8),(2,2,14),bone(m),share='rs')
            m.C(f'rf{i}{sg}',parent,((W-8 if sg>0 else -W)+0,y-1,-9),(8,2,2),bone(m),share='rf')
        m.C(f'rb{i}',parent,(-9,y,5),(18,2,2),bone(m,3),share='rb')
def giant():
    m=Model('lord9',256,256,9); m.G('root',None,Z); m.G('hips','root',(0,28,0))
    m.C('pelvis','hips',(-9,26,-4),(18,5,8),bone(m,3)); m.C('loin','hips',(-8,22,-5),(16,8,10),m.cloth(INDIGO,2.6,rag=4,seed=4),.2)
    for s,sg,rp in(('right',1,INDIGO),('left',-1,BROWN)):
        x=sg*8; m.G(s+'_leg','hips',(x,28,0),(8,-8*sg,4*sg)); m.C(s+'_thigh',s+'_leg',(x-2.5,13,-2.5),(5,15,5),bone(m),share='th'); m.C(s+'_pants',s+'_leg',(x-4,17,-4),(8,11,8),seam(m.cloth(rp,2.5,rag=3,seed=3),(),(5,)),.1)
        m.G(s+'_shin',s+'_leg',(x,14,0),(-14,0,-4*sg)); m.C(s+'_knee',s+'_shin',(x-3.5,11,-4),(7,6,7),bone(m,3.6),share='kn'); m.C(s+'_shin',s+'_shin',(x-2.5,2,-2),(5,10,5),bone(m,3),share='shn')
        m.G(s+'_foot',s+'_shin',(x,2,0),(6,0,0)); q='q_horse_'+s; m.G(q,s+'_foot',(x,2,0)); m.C(q,q,(x-5,-2,-6),(10,6,11),m.plain(SHOE,1,.4),share='hoof'); m.C(q+'r',q,(x-4.5,4,-5),(9,3,9),m.plate(STEEL,3,GOLD,False),share='hoofr'); b='n_horse_'+s; m.G(b,s+'_foot',(x,2,0)); m.C(s+'_foot',b,(x-4.5,-1,-8),(9,4,12),seam(flesh(m,2.3),(4,)),share='ft')
        for i in(-1,0,1): m.C(f'{s}_toe{i}',b,(x+i*3-1,-1,-10),(2,2,3),bone(m,3.6),share='to')
    m.G('spine','hips',(0,30,0),(-5,0,0)); m.C('spine','spine',(-2.5,29,0),(5,12,5),lambda f,x,y,w,h: cl(BONE,3.6-(y%3==2)*2+SH[f]*.5))
    m.G('chest','spine',(0,39,1),(-6,0,0)); ribcage(m,'chest',40); m.C('back','chest',(-2.5,38,4),(5,22,5),lambda f,x,y,w,h: cl(BONE,3.4-(y%3==2)*2+SH[f]*.5)); m.C('sternum','chest',(-1.5,42,-10),(3,15,2),bone(m,3.8))
    # 갈비뼈 속에 갇힌 영혼 심장
    m.G('core','chest',(0,48,-1)); so=lambda f,x,y,w,h: lit(cl(SOUL,3 if min(x,y,w-1-x,h-1-y)>=2 else 2 if (x+y)%3 else 1))
    m.G('n_healer_core','core',(0,48,-1)); m.C('core','n_healer_core',(-4,44,-5),(8,8,8),so); m.G('core2','n_healer_core',(0,48,-1),(0,45,45)); m.C('core2','core2',(-3,45,-4),(6,6,6),so); heart(m,'q_healer_core','core',(0,48,-1),Z0,10)
    m.C('collar','chest',(-13,58,-6),(26,6,12),seam(lambda f,x,y,w,h: (sa if x*2<w else sb)(f,x,y,w,h),(6,13,19)),.2); sa=shirt(m,TEAL,2,1); sb=shirt(m,WINE,2,2)
    m.C('neck','chest',(-3,62,-5),(6,6,6),bone(m,2.6))
    big_skull(m,'head','chest',(0,65,-5),(10,0,0))
    # 어깨에 뭉친 좀비들
    m.G('n_horse_c','chest',(12,60,3)); corpse(m,'c1','n_horse_c',(12,60,3),(-8,-20,-42),1,((40,0,20),(120,0,-10)),(10,0,20),0); corpse(m,'c2','chest',(-12,60,3),(-4,24,44),2,((130,0,10),(30,0,-26)),(6,0,-16),2)
    corpse(m,'c3','chest',(5,54,9),(64,160,0),0,((60,0,30),(40,0,-20)),(-30,0,10),3); corpse(m,'c4','chest',(-6,48,9),(100,190,10),3,((50,0,20),(20,0,-40)),(-40,0,-10),3)
    for s,sg in(('right',1),('left',-1)):
        m.C(s+'_pad','chest',(sg*16-5,54,-5),(10,9,10),seam(flesh(m,2.2),(5,),(4,)),.1,share='pad'); big_arm(m,s,'chest',(sg*18,58,0),(14 if sg>0 else 22,0,12*sg),(26,0,-8*sg))
    tri(m,'p_trident_1','chest',(9,60,9),(44,0,-20)); tri(m,'p_trident_2','chest',(-9,62,8),(40,0,24)); tri(m,'p_trident_3','left_fore',(-22,34,0),(0,0,70))
    for i,(x,a) in enumerate(((13,-46),(7,-22),(-7,22),(-13,46))): storm(m,f'p_storm_{i}','chest',(x,62,5),(10,0,a),16)
    m.G('p_healer_halo','head',(0,72,5)); hl=m.plain(GOLD,2.6,.3)
    for i,(o,q) in enumerate((((-8,11,0),(16,2,1)),((-8,-13,0),(16,2,1)),((11,-8,0),(2,16,1)),((-13,-8,0),(2,16,1)),((8,8,0),(4,4,1)),((-12,8,0),(4,4,1)),((8,-12,0),(4,4,1)),((-12,-12,0),(4,4,1)))): m.C(f'halo{i}','p_healer_halo',(o[0],72+o[1],5),q,lambda f,x,y,w,h:lit(cl(VOLT,2+(x+y)%2)),share='halo%d%d'%q[:2])
    for s,sg in(('right',1),('left',-1)):
        blade(m,'p_killer_'+s,s+'_fore',(sg*22,40,0),(-24,0,sg*10),26); g='q_commander_'+s; m.G(g,'chest',(sg*16,60,0)); m.C(g,g,(sg*16-6,59,-6),(12,7,12),m.plate(STEEL,3,GOLD),.3,share='pau'); m.C(g+'s',g,(sg*16-1,66,-1),(2,5,2),m.plain(GOLD,2.4,.1),share='paus')
    horse_head(m,'p_horse_1','chest',(15,60,-1),(-18,-24,-24),12); banner(m,'p_commander_1','chest',(0,58,11),(12,0,0),44)
    m.G('q_normal_1','chest',(0,50,0)); m.C('q_normal_1','q_normal_1',(11,58,-6),(11,6,12),m.plate(STEEL,2.6),.3); m.C('q_normal_2','q_normal_1',(-12,52,-11),(9,8,2),m.plate(STEEL,3))
    live={'c1':{R:wave(3,(6,0,6))},'c1_l':{R:wave(3,(24,0,0),2)},'c2':{R:wave(3,(5,0,6),1,1)},'c2_r':{R:wave(3,(26,0,0),2,1)},'c3_r':{R:wave(3,(20,0,0))},'c4_l':{R:wave(3,(16,0,14))},'core':{R:seq((0,0,0,0),(3,0,180,0)),S:[[round(i*.375,3),*([1+.16*(i%2)]*3)] for i in range(9)]}}
    anim(m,'idle',3,chest={R:wave(3,(2,0,1)),P:wave(3,(0,.6,0))},head={R:wave(3,(3,8,2),1,1)},head_jaw={R:wave(3,(-6,0,0),1,3)},right_arm={R:wave(3,(5,0,2))},left_arm={R:wave(3,(5,0,-2),1,1)},**live)
    T=1.8; sl=dict(core={R:seq((0,0,0,0),(T,0,180,0))},c1={R:wave(T,(12,0,8))},c2={R:wave(T,(12,0,8),1,1)})
    anim(m,'walk',T,root={P:wave(T,(0,1,0),2),R:wave(T,(0,0,4),1,1)},hips={R:wave(T,(0,6,0),1,1)},right_leg={R:wave(T,(28,0,0),1,1)},left_leg={R:wave(T,(28,0,0),1,3)},right_shin={R:seq((0,0,0,0),(T*.5,-6,0,0),(T*.75,-40,0,0),(T,0,0,0))},left_shin={R:seq((0,-6,0,0),(T*.25,-40,0,0),(T*.5,0,0,0),(T,-6,0,0))},spine={R:wave(T,(2,-10,0),1,1)},right_arm={R:wave(T,(24,0,0),1,3)},left_arm={R:wave(T,(24,0,0),1,1)},head={R:wave(T,(3,6,0),1,1)},**sl)
    q=lambda a,b,c=Z: seq((0,0,0,0),(.8,*a),(1.05,*a),(1.2,*b),(1.75,*b),(2.8,0,0,0))
    anim(m,'slam',2.8,spine={R:q((16,0,0),(-34,0,0))},chest={R:q((12,0,0),(-24,0,0))},head={R:q((14,0,0),(34,0,0))},head_jaw={R:q((-24,0,0),(-10,0,0))},right_arm={R:q((140,0,-6),(42,0,-14))},left_arm={R:q((132,0,6),(34,0,14))},right_fore={R:q((24,0,0),(-24,0,0))},left_fore={R:q((24,0,0),(-24,0,0))},
        hips={P:q((0,1,2),(0,-6,-2))},right_leg={R:q(Z,(34,0,0))},left_leg={R:q(Z,(34,0,0))},right_shin={R:q(Z,(-42,0,0))},left_shin={R:q(Z,(-42,0,0))},right_foot={R:q(Z,(8,0,0))},left_foot={R:q(Z,(8,0,0))},core={S:seq((0,1,1,1),(1.05,1.6,1.6,1.6),(1.2,1,1,1),(2.8,1,1,1))},c1={R:q((20,0,0),(-30,0,0))},c2={R:q((20,0,0),(-30,0,0))})
    # 왼팔을 뜯어(.9초) 던지고(1.6초) 새로 자라난다(2.6~3.2초)
    anim(m,'throw',3.6,left_arm={R:seq((0,0,0,0),(.5,30,0,14),(.9,40,0,26),(3.6,0,0,0)),S:seq((0,1,1,1),(.89,1,1,1),(.9,0,0,0),(2.5,0,0,0),(2.75,.35,.6,.35),(3.1,1.12,1.1,1.12),(3.3,1,1,1),(3.6,1,1,1))},
        right_arm={R:seq((0,0,0,0),(.5,46,-20,-52),(.75,44,-20,-56),(.9,50,0,10),(1.35,150,0,14),(1.45,152,0,14),(1.6,60,0,-10),(2,30,0,-14),(3,0,0,0),(3.6,0,0,0))},right_fore={R:seq((0,0,0,0),(.5,20,0,0),(1.35,30,0,0),(1.6,-20,0,0),(3,0,0,0),(3.6,0,0,0))},
        spine={R:seq((0,0,0,0),(.75,-4,16,0),(.9,2,-22,0),(1.4,14,-30,0),(1.6,-18,26,0),(2,-14,22,0),(3,0,0,0),(3.6,0,0,0))},head={R:seq((0,0,0,0),(.6,6,20,0),(1,4,14,0),(1.4,-6,26,0),(1.6,10,-18,0),(2.4,0,0,0),(2.8,0,34,0),(3.6,0,0,0))},head_jaw={R:seq((0,0,0,0),(.9,-26,0,0),(1.3,0,0,0),(1.6,-26,0,0),(2.2,0,0,0),(3.6,0,0,0))},
        right_leg={R:seq((0,0,0,0),(1.4,-14,0,0),(1.6,22,0,0),(2,22,0,0),(3,0,0,0),(3.6,0,0,0))},left_leg={R:seq((0,0,0,0),(1.4,14,0,0),(1.6,-16,0,0),(2,-16,0,0),(3,0,0,0),(3.6,0,0,0))},core={S:seq((0,1,1,1),(2.4,1,1,1),(2.7,1.5,1.5,1.5),(3.3,1,1,1),(3.6,1,1,1))})
    # ---- 섞인 좀비가 정하는 스킬
    h=lambda *k: seq((0,0,0,0),*k)
    anim(m,'hurl',2.8,right_arm={R:h((.6,120,0,20),(.95,156,0,14),(1.05,156,0,14),(1.2,58,0,-10),(1.6,30,0,-14),(2.4,0,0,0),(2.8,0,0,0))},right_fore={R:h((.95,34,0,0),(1.2,-20,0,0),(2.4,0,0,0),(2.8,0,0,0))},left_arm={R:h((.9,60,0,-20),(1.2,-30,0,-10),(2.4,0,0,0),(2.8,0,0,0))},spine={R:h((.95,14,-34,0),(1.05,16,-36,0),(1.2,-20,28,0),(1.6,-14,22,0),(2.4,0,0,0),(2.8,0,0,0))},head={R:h((.95,-6,30,0),(1.2,12,-20,0),(2.4,0,0,0),(2.8,0,0,0))},head_jaw={R:h((1,-24,0,0),(1.6,0,0,0),(2.8,0,0,0))},right_leg={R:h((1,-16,0,0),(1.2,24,0,0),(1.6,24,0,0),(2.4,0,0,0),(2.8,0,0,0))},left_leg={R:h((1,14,0,0),(1.2,-18,0,0),(1.6,-18,0,0),(2.4,0,0,0),(2.8,0,0,0))})
    anim(m,'plant',3.4,right_arm={R:h((.7,134,0,-8),(.85,138,0,-8),(1,44,0,-14),(1.6,40,0,-14),(2.3,0,0,0),(3.4,0,0,0))},right_fore={R:h((.7,20,0,0),(1,-20,0,0),(1.6,-20,0,0),(2.3,0,0,0),(3.4,0,0,0))},spine={R:h((.7,14,-10,0),(1,-24,12,0),(1.6,-22,12,0),(2.3,6,0,0),(2.8,6,0,0),(3.4,0,0,0))},head={R:h((.7,12,0,0),(1,16,0,0),(2.3,14,0,0),(2.8,14,0,0),(3.4,0,0,0))},head_jaw={R:h((2.1,0,0,0),(2.3,-28,0,0),(2.8,-26,0,0),(3.4,0,0,0))},left_arm={R:h((2,0,0,0),(2.3,20,0,-50),(2.8,20,0,-50),(3.4,0,0,0))},right_leg={R:h((1,22,0,0),(1.6,22,0,0),(2.3,0,0,0),(3.4,0,0,0))},right_shin={R:h((1,-26,0,0),(1.6,-26,0,0),(2.3,0,0,0),(3.4,0,0,0))})
    anim(m,'gather',3.4,right_arm={R:h((.6,30,0,70),(2.4,36,0,74),(3,0,0,0),(3.4,0,0,0))},left_arm={R:h((.6,24,0,-70),(2.4,30,0,-74),(3,0,0,0),(3.4,0,0,0))},spine={R:h((.6,10,0,0),(2.4,12,0,0),(3,0,0,0),(3.4,0,0,0))},head={R:h((.6,24,0,0),(2.4,26,0,0),(3,0,0,0),(3.4,0,0,0))},head_jaw={R:h((.6,-26,0,0),(2.4,-26,0,0),(3,0,0,0),(3.4,0,0,0))},core={S:seq((0,1,1,1),(.6,1.2,1.2,1.2),(2.4,1.7,1.7,1.7),(3,1,1,1),(3.4,1,1,1))})
    anim(m,'whirl',3.2,right_arm={R:h((.6,6,0,64),(2.5,6,0,68),(2.9,0,0,0),(3.2,0,0,0))},left_arm={R:h((.6,-2,0,-64),(2.5,-2,0,-68),(2.9,0,0,0),(3.2,0,0,0))},right_fore={R:h((.6,-26,0,8),(2.5,-26,0,8),(2.9,0,0,0),(3.2,0,0,0))},left_fore={R:h((.6,-26,0,-8),(2.5,-26,0,-8),(2.9,0,0,0),(3.2,0,0,0))},spine={R:h((.6,0,-30,0),(2.5,0,1080,0),(3.2,0,1080,0))},root={P:h((.6,0,-1,0),(2.5,0,-1,0),(3.2,0,0,0))},head_jaw={R:h((.6,-20,0,0),(2.5,-20,0,0),(3,0,0,0),(3.2,0,0,0))})
    anim(m,'charge',3,spine={R:h((.6,12,0,0),(.9,-30,34,0),(2.1,-30,34,0),(2.6,0,0,0),(3,0,0,0))},head={R:h((.9,26,-26,0),(2.1,26,-26,0),(2.6,0,0,0),(3,0,0,0))},right_leg={R:run(3,.7,2.3,42,4,0)},left_leg={R:run(3,.7,2.3,42,4,1)},right_arm={R:h((.9,40,0,-30),(2.1,40,0,-30),(2.6,0,0,0),(3,0,0,0))},left_arm={R:run(3,.7,2.3,46,4,0)},root={P:h((.9,0,-2,0),(2.1,0,-2,0),(2.6,0,0,0),(3,0,0,0))})
    alive(m); m.save(OUT)
    # ---- 따로 나타나는 것들
    t=Model('bone_trident',128,64,4); t.G('root',None,Z); b=bone(t,3.2); t.C('s1','root',(-1.5,-1.5,-6),(3,3,30),b); t.C('s2','root',(-1.5,-1.5,24),(3,3,20),b); t.C('c','root',(-9,-2,-9),(18,4,4),b); t.C('w','root',(-2,-2,-4),(4,4,5),seam(flesh(t),(2,)),.4)
    for i in(-8,0,8): t.C(f'p{i}','root',(i-1.5,-1.5,-26 if not i else -21),(3,3,18 if not i else 13),b); t.C(f'q{i}','root',(i-.5,-.5,-31 if not i else -26),(1,1,5),lambda f,x,y,w,hh:lit(SOUL[2]),.2,share='q')
    t.save(OUT)
    t=Model('lord_skull',64,64,5); t.G('root',None,Z); big_skull(t,'skull','root',(0,-6,3)); green=lambda f,x,y,w,hh: lit(HEAL[2+(x+y)%2]); t.C('fire','skull',(-5,-3,-5),(10,3,9),green,-.5); anim(t,'spit',1,skull_jaw={R:seq((0,0,0,0),(.35,-34,0,0),(.6,-34,0,0),(1,0,0,0))}); t.save(OUT)
    t=Model('soul_bell',128,128,6); t.G('root',None,Z); t.G('bell','root',(0,34,0)); gg=lambda f,x,y,w,hh: lit(SOUL[2]) if (x+y*2)%11==0 and 0<y<hh-1 else cl(GOLD,1.5+SH[f]*.7+(y==hh-1)-(y==0)*.4+(x%7==2)*.6)
    t.C('top','bell',(-5,28,-5),(10,5,10),gg); t.C('mid','bell',(-9,14,-9),(18,14,18),gg); t.C('low','bell',(-12,6,-12),(24,8,24),gg); t.C('yoke','bell',(-2,33,-2),(4,6,4),b); t.G('clap','bell',(0,20,0)); t.C('clap','clap',(-3,0,-3),(6,8,6),bone(t,3)); k0=seq((0,0,0,0),(.12,0,0,20),(.45,0,0,-14),(.75,0,0,7),(1,0,0,0))
    anim(t,'ring',1,bell={R:k0},clap={R:[[q[0],0,0,-q[3]*2] for q in k0]}); t.save(OUT)
    t=Model('cocoon',64,64,7); t.G('root',None,Z); w=lambda f,x,y,w_,hh: lit(HEAL[2]) if (x*3+y*5)%13==0 else cl(WHITE,3.4+SH[f]*.5-((x+y)%4==0)*1.6); t.C('a','root',(-6,3,-5),(12,24,10),w); t.C('b','root',(-4,0,-4),(8,3,8),w); t.C('c','root',(-4,27,-4),(8,4,8),w); t.save(OUT)
    t=Model('bone_rod',64,64,8); t.G('root',None,Z); t.C('a','root',(-2,0,-2),(4,30,4),bone(t,3)); storm(t,'fork','root',(0,28,0),Z,4); t.save(OUT)
    t=Model('war_banner',128,64,9); t.G('root',None,Z); banner(t,'p','root',(0,0,0),Z,52); t.C('foot','root',(-3,0,-3),(6,4,6),bone(t,3)); anim(t,'idle',2,p_flag={R:wave(2,(9,0,0),2)}); t.save(OUT)
    # 던진 팔 (투사체)
    a=Model('lord_arm',128,128,9); a.G('root',None,Z); big_arm(a,'left','root',(0,20,0),Z,(24,0,0)); a.save(OUT)
    # 땅에서 솟는 손
    h=Model('grave_hand',64,64,2); h.G('root',None,Z); h.G('arm','root',Z,(0,0,180)); h.C('arm','arm',(-2,-14,-2),(4,16,4),arm(h,TEAL,0)); h.G('palm','arm',(0,-14,0),(16,0,0)); hand(h,'hand','palm',0,-13,0); h.C('ring','arm',(-2.5,-9,-2.5),(5,1,5),lambda f,x,y,w,hh:lit(SOUL[1+(x%2)]),.1)
    anim(h,'grab',1,arm={R:wave(1,(8,0,10))},palm={R:wave(1,(24,0,0),2)}); h.save(OUT)

# ============================================================ 12마리: 망자의 왕 (네크로맨서는 seat 뼈에 앉는다)
def king():
    m=Model('lord12',256,256,12); m.G('root',None,Z); m.G('body','root',(0,20,0)); sh=[shirt(m,q,0,i) for i,q in enumerate((TEAL,WINE,BROWN,INDIGO))]
    pat=lambda f,x,y,w,h: sh[(x*3//w+(y>h//2)+{'east':1,'west':2,'south':3}.get(f,0))%4](f,x,y,w,h)
    gold=lambda f,x,y,w,h: cl(GOLD,2+SH[f]*.7-(y==h-1 and h>1)+(x%5==1)*.8)
    m.C('base','body',(-17,16,-15),(34,11,32),seam(pat,(8,17,25),(5,)),.2); m.C('under','body',(-13,12,-11),(26,5,25),flesh(m,1.5)); m.C('step','body',(-12,17,-20),(24,6,6),seam(pat,(12,)),.1)
    # 앉는 자리
    m.C('seat','body',(-10,27,-11),(20,3,18),m.cloth(CLOTH,3.6,trim=GOLD),.1); m.C('seat_trim','body',(-11,26,-12),(22,2,20),gold,.1)
    # 등받이: 엉긴 몸통과 얼굴
    m.G('back','body',(0,28,9),(6,0,0)); m.C('back','back',(-12,27,8),(24,32,6),seam(pat,(6,17),(11,22)),.2); m.C('cushion','back',(-7,29,6.5),(14,22,2),m.cloth(CLOTH,3.2,trim=GOLD,seed=4))
    for i,(x,h) in enumerate(((-13.5,30),(10.5,30))): m.C('post%d'%i,'back',(x,27,7),(3,h,8),bone(m),.2,share='post')
    for i,(x,y,r,f) in enumerate(((-9.5,54,14,0),(9.5,54,-14,2),(-10,42,-10,3),(10,43,12,3))): g='bf%d'%i; m.G(g,'back',(x,y,8),(4,0,r)); head(m,g,g,(x,y,6.5),f)
    big_skull(m,'crown','back',(0,58,9),(4,0,0),True)
    # 등 뒤로 부챗살처럼 뻗은 팔
    for i in range(8):
        a=[-84,-62,-41,-21,21,41,62,84][i]; g='fan%d'%i; n=22 if i in(0,7) else 25; y=[44,49,54,57,57,54,49,44][i]; x=-(a>0)*9+(a<0)*9
        m.G(g,'back',(x,y,12),(180,0,a)); m.C(g,g,(x-2,y-n+6,10),(4,n-6,4),limb(m,SHIRTS[i%4],5,8),share='fan%d%d'%(i%4,n)); hand(m,g+'_h',g,x,y-n+7,12)
    # 팔걸이: 엎드린 좀비
    for s,sg,v in(('r',1,1),('l',-1,2)):
        m.C('rest_'+s,'body',(sg*13-3,27,-9),(6,8,18),seam(sh[v],(),(4,)),.1); m.C('restg_'+s,'body',(sg*13-3,35,-10),(6,1,18),gold,.3,share='rg'); m.G('rest_head_'+s,'body',(sg*13,32,-11),(-6,0,0)); head(m,'rest_head_'+s,'rest_head_'+s,(sg*13,32,-12),3 if sg>0 else 0,.2)
    m.G('seat','body',(0,30,0))
    # 앞의 세 머리, 두 거대한 팔, 여섯 다리: 앞선 세 모습이 모두 들어 있다
    hats(m,0,'head',neckhead(m,'head','body',(0,19,-17),(-52,0,0),(56,0,0),1,.6)); hats(m,1,'head_r',neckhead(m,'head_r','body',(9,21,-15),(-46,-36,0),(48,0,-8),0,.2)); hats(m,2,'head_l',neckhead(m,'head_l','body',(-9,21,-15),(-46,36,0),(48,0,8),2,.2))
    for s,sg in(('right',1),('left',-1)):
        m.C(s+'_pad','body',(sg*20-5,25,-3),(10,10,10),seam(flesh(m,2.2),(5,),(4,)),.2,share='pad'); big_arm(m,s,'body',(sg*23,33,2),(22,0,40*sg),(34,0,-44*sg),16,16)
    for i,(yaw,z,ft) in enumerate(((40,-10,1),(0,1,0),(-40,12,1))):
        for s,sg in(('r',1),('l',-1)): spider_leg(m,f'leg{i}{s}','body',(sg*15,17,z),sg,yaw,122,15,16,[INDIGO,TEAL,BROWN][i],bool(ft),5,['horse','killer','horse'][i])
    corpse(m,'c1','body',(12,18,17),(70,168,0),0,((60,0,30),(20,0,-20)),(-30,0,0),3); corpse(m,'c2','body',(-11,19,17),(80,195,0),1,((30,0,30),(70,0,-20)),(-30,0,0),0)
    for i,a in enumerate((-72,-51,-31,31,51,72)): x=(1 if a<0 else -1)*9; tri(m,f'p_trident_{i}','back',(x,[46,51,55,55,51,46][i],15),(0,0,a))
    for i,(x,a) in enumerate(((12,-14),(5,-5),(-5,5),(-12,14))): storm(m,f'p_storm_{i}','back',(x,58 if abs(x)>9 else 66,14),(6,0,a),[14,20,20,14][i])
    heart(m,'p_healer_1','body',(20,31,-5),Z0,8); heart(m,'p_healer_2','body',(-20,31,-5),Z0,8)
    for s,sg in(('right',1),('left',-1)): blade(m,'p_killer_'+s,s+'_fore',(sg*27,18,2),(-24,0,sg*10),20)
    horse_head(m,'p_horse_1','body',(15,24,-14),(-34,-22,-10),12); horse_head(m,'p_horse_2','body',(-15,24,-14),(-34,22,10),12)
    banner(m,'p_commander_1','back',(17,50,13),(6,-10,-16),36); banner(m,'p_commander_2','back',(-17,50,13),(6,10,16),36)
    m.G('q_normal_1','body',(0,20,0)); m.C('q_normal_1','q_normal_1',(-16,22,-16),(9,6,2),m.plate(STEEL,2.8)); m.C('q_normal_2','q_normal_1',(8,19,-16),(8,7,2),m.plate(STEEL,3))
    N=['head','head_r','head_l']
    fan=lambda T,a,n=1:{'fan%d'%i:{R:wave(T,(a,0,a*.8),n,i)} for i in range(8)}
    sway={n+'_n0':{R:wave(3,(5,3,0),1,i)} for i,n in enumerate(N)}|{n:{R:wave(3,(4,8,6),1,i+1)} for i,n in enumerate(N)}
    legs=lambda T,yaw,lift:{**{f'leg{i}{s}_h':{R:wave(T,(0,yaw*sg,0),1,0 if (i+(sg<0))%2 else 2)} for i in range(3) for s,sg in(('r',1),('l',-1))},**{f'leg{i}{s}_u':{R:[[t,0,0,max(0,q)*sg] for t,_,_,q in wave(T,(0,0,lift),1,1 if (i+(sg<0))%2 else 3)]} for i in range(3) for s,sg in(('r',1),('l',-1))}}
    base=dict(rest_head_l={R:wave(3,(4,10,6))},c1_r={R:wave(3,(20,0,0),2)},c2={R:wave(3,(5,0,8))},bf0={R:wave(3,(0,8,8))},bf1={R:wave(3,(0,8,8),1,1)})
    anim(m,'idle',3,body={P:wave(3,(0,.7,0))},right_arm={R:wave(3,(4,0,3))},left_arm={R:wave(3,(4,0,-3))},crown_jaw={R:wave(3,(-5,0,0),1,3)},**fan(3,5),**sway,**base)
    T=1.2; anim(m,'walk',T,body={P:wave(T,(0,1,0),2),R:wave(T,(0,0,2.5))},right_arm={R:wave(T,(16,0,0),1,1)},left_arm={R:wave(T,(16,0,0),1,3)},**fan(T,7),**legs(T,20,16),**{n:{R:wave(T,(8,0,8),1,i)} for i,n in enumerate(N)})
    # ---- 왕의 전용 스킬
    anim(m,'command',3.6,right_arm={R:seq((0,0,0,0),(.6,96,0,-26),(.8,104,0,-30),(2.6,100,0,-30),(3.2,0,0,0),(3.6,0,0,0))},right_fore={R:seq((0,0,0,0),(.6,0,0,20),(.8,-34,0,36),(2.6,-34,0,36),(3.2,0,0,0),(3.6,0,0,0))},left_arm={R:seq((0,0,0,0),(.8,-10,0,-16),(2.6,-10,0,-16),(3.2,0,0,0),(3.6,0,0,0))},crown={R:seq((0,0,0,0),(.8,-12,0,0),(2.6,-10,0,0),(3.6,0,0,0))},crown_jaw={R:seq((0,0,0,0),(.8,-26,0,0),(1.4,-6,0,0),(3.6,0,0,0))},**fan(3.6,6,2))
    anim(m,'cannon',4.4,crown_jaw={R:seq((0,0,0,0),(.5,-30,0,0),(2.8,-26,0,0),(3.6,0,0,0),(4.4,0,0,0))},**{'fan%d'%i:{R:seq((0,0,0,0),(.6,0,0,14*(1 if i>3 else -1)),(2.8,0,0,18*(1 if i>3 else -1)),(3.6,0,0,0),(4.4,0,0,0))} for i in range(8)},**sway)
    toll=[[0,0]]+[q for t_ in(.8,1.7,2.6) for q in([t_-.3,-1],[t_,1],[t_+.3,0])]+[[4.4,0]]
    anim(m,'toll',4.4,crown={R:[[t_,-a*9,0,0] for t_,a in toll]},right_arm={R:[[t_,(a>0)*16,0,(a<0)*14] for t_,a in toll]},left_arm={R:[[t_,(a>0)*16,0,(a<0)*-14] for t_,a in toll]},body={P:[[t_,0,-a*1.6,0] for t_,a in toll]},**{'fan%d'%i:{R:[[t_,a*10,0,0] for t_,a in toll]} for i in range(8)})
    alive(m); m.save(OUT)

def rider():
    """네크로맨서가 왕좌에 앉은 자세. 모델은 그대로 두고 동작만 덧붙인다"""
    n=json.load(open(OUT+'/necromancer.json')); A=n['anim']
    sit={'right_leg':(84,-10,0),'left_leg':(84,10,0),'skirt_front':(72,0,0),'skirt_back':(-12,0,0),'skirt_right':(20,0,6),'skirt_left':(20,0,-6),'cape':(8,0,0)}
    for new,old in(('sit','idle'),('sit_cast','summon')):
        t={b:dict(v) for b,v in A[old]['tracks'].items() if b!='cape'}
        for b,r in sit.items(): t.setdefault(b,{})[R]=[[0,*r],[A[old]['length'],*r]]
        A[new]=dict(length=A[old]['length'],tracks=t)
    t={b:dict(v) for b,v in A['sit']['tracks'].items()}; h=lambda *q: seq((0,0,0,0),(.6,*q),(2.6,*q),(3.6,0,0,0))
    t['right_arm']={R:h(38,0,0)}; t['staff']={R:h(-104,0,0)}; t['head']={R:h(-6,0,0)}; t['left_arm']={R:h(20,0,0)}; t['orb']={S:seq((0,1,1,1),(.6,1.8,1.8,1.8),(2.6,1.8,1.8,1.8),(3.6,1,1,1))}
    for b,r in sit.items(): t[b]={R:[[0,*r],[3.6,*r]]}
    A['sit_point']=dict(length=3.6,tracks=t)
    json.dump(n,open(OUT+'/necromancer.json','w'),separators=(',',':'))
three();spider();giant();king();rider()
