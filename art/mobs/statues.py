"""석상 정원의 사람들과 돌 병사, 메두사의 눈물. 실행: python3 statues.py <결과 폴더>
사람은 원래 색 텍스처와 돌 텍스처(_stone), 캘 때마다 벗겨지는 단계(_chip1~4),
풀어 줄 수 없는 석상에 금이 가는 단계(_crack1~4)를 같이 만든다. 픽셀은 두 배 촘촘하다."""
from gorgon import *
HOOD=ramp('16241a 26402a 3a5c36 547c46 7a9c5a'); CLOTH=ramp('3a2616 5c3e22 80582e a47840 c49a58'); PANT=ramp('1e1a22 322c36 4a4250 645a68'); FACE1=ramp('8a5a42 b47c5a d49c74 ecbc92 f8d4b0'); FACE2=ramp('b07c6c d8a48e f0c4ac fcdcc8 fff0e2'); FACE3=ramp('7e5240 a87458 c8947098'[:-2]+' deb08a ecc8a4')
WHITE=ramp('8c8aa8 b8b6cc dcdae8 f2f0f8 ffffff'); BLACK=ramp('0e0c16 1c1a28 2e2c3e 46445a 646278'); IRON=ramp('23272e 3e4650 626e7a 8c9aa4 b8c4ca e2ecee'); GREY=ramp('6a6864 928f88 b6b2a8 d4d0c4 ece8dc'); HAIRB=ramp('24120e 40221a 623626 865038'); ROSE=ramp('6a1430 a8284c dc5474 f898a8 ffd2d6')
def skinp(m,rp): return lambda f,x,y,w,h:cl(rp,2.9+SH[f]*.5-(y==h-1)*.4+m.n(.12)*.35)
def hairside(rp,line,seed=0):
    return lambda f,x,y,w,h:cl(rp,1.6+FOLD[(x+OFF[f]*5+seed)%12]*.8+(.7 if y<2 or f=='up' else 0))
def human(m,skin,face,pal,hair,shirt,sleeve,pants,boot,hairline=8,arm=8,hand=5,skirt=False):
    """머리 16, 몸 16x24x8, 팔다리는 관절에서 나뉜다. face는 왼쪽 반이거나 전체"""
    G=m.G; C=m.C; sk=skinp(m,skin); face=[r if len(r)==16 else r+r[::-1] for r in face]
    G('root',None,(0,0,0)); G('body','root',(0,24,0)); G('head','body',(0,48,0)); hs=hairside(hair,hairline)
    def side(f,x,y,w,h):
        if f in('up','south'): return hs(f,x,y,w,h)
        if f=='down': return cl(skin,1.4)
        a=x if f=='west' else w-1-x; return sk(f,x,y,w,h) if a<7 and y>4 or y>hairline+3 else hs(f,x,y,w,h)
    C('head','head',(-8,48,-8),(16,16,16),m.on(side,'north',face,pal)); C('torso','body',(-8,24,-4),(16,24,8),shirt)
    for s,q in(('right',1),('left',-1)):
        x=8 if q>0 else -8-arm; g=s+'_arm'; f_=s+'_fore'
        def fore(f,X,y,w,h): return sk(f,X,y,w,h) if y>=h-hand else sleeve(f,X,y+12,w,24)
        G(g,'body',(q*(8+arm/2),46,0)); C(g,g,(x,36,-4),(arm,12,8),lambda f,X,y,w,h:sleeve(f,X,y,w,24),share='arm'); G(f_,g,(q*(8+arm/2),36.5,0)); C(f_,f_,(x,24,-4),(arm,13,8),fore,-.05,share='fore')
        if not skirt:
            l=s+'_leg'; k=s+'_shin'; G(l,'root',(q*4,24,0)); C(l,l,(0 if q>0 else -8,12,-4),(8,12,8),lambda f,X,y,w,h:pants(f,X,y,w,24),share='leg'); G(k,l,(q*4,12.5,0)); C(k,k,(0 if q>0 else -8,0,-4),(8,13,8),lambda f,X,y,w,h:boot(f,X,y-5,w,h-5) if y>=5 else pants(f,X,y+12,w,24),-.05,share='shin')
def F(**b):
    """자세 하나: 뼈 이름=(x,y,z)"""
    return b
def track(L,seq,**extra):
    """seq: [(시각, 자세)]. 빠진 뼈는 0도"""
    B={b for _,p in seq for b in p}; tr={}
    for b in B:
        if b=='pos': tr.setdefault('root',{})[P]=[[t,*p.get(b,(0,0,0))] for t,p in seq]
        else: tr.setdefault(b,{})[R]=[[t,*p.get(b,(0,0,0))] for t,p in seq]
    for b,v in extra.items(): tr.setdefault(b,{}).update(v)
    return dict(length=L,tracks=tr)
def mixp(a,b,k): return {n:tuple(a.get(n,(0,0,0))[c]*(1-k)+b.get(n,(0,0,0))[c]*k for c in range(3)) for n in {*a,*b}}
def people_anim(m,stat,talk1,talk2,stand):
    """statue=굳은 자세, free=풀려나 휘청이다 일어섬, talk=사연을 들려줌"""
    shiver=lambda p,d:{**p,'body':tuple(v+e for v,e in zip(p.get('body',(0,0,0)),(0,d,d*.4)))}
    slump=mixp(stat,stand,.6); slump={**slump,'body':(-34,0,0),'head':(-16,0,0),'pos':(0,-3,0),'right_leg':(22,0,3),'left_leg':(10,0,-3),'right_shin':(-44,0,0),'left_shin':(-30,0,0)}
    m.anim=dict(statue=track(2,[(0,stat),(2,stat)]),
      free=track(3,[(0,stat),(.12,shiver(stat,3)),(.24,shiver(stat,-3)),(.36,shiver(stat,3)),(.5,stat),(1,slump),(1.7,{**slump,'body':(-28,0,0)}),(2.5,stand),(3,stand)]),
      talk=track(4,[(0,stand),(.7,talk1),(1.5,mixp(talk1,stand,.2)),(2.3,talk2),(3.1,mixp(talk2,stand,.2)),(4,stand)]))
    m.anim['idle']=m.anim['statue']
def chips(m,stone,seed):
    """곡괭이로 1~4번 캔 모습: 돌이 덩어리째 벗겨져 원래 색이 드러난다. 큰 덩어리부터, 가장자리는 어둡게"""
    r=random.Random(seed); W,H=m.tex.size; src=m.tex.load(); st=stone.load(); pts=[(r.random()*W,r.random()*H,r.random()) for _ in range(W*H//46)]
    own={}
    for y in range(H):
        for x in range(W):
            if src[x,y][3]: own[x,y]=min(((px-x)**2+(py-y)**2,v) for px,py,v in pts)[1]
    for k in range(1,5):
        im=stone.copy(); d=im.load(); lim=[0,.1,.26,.46,.7][k]
        for(x,y),v in own.items():
            if v<lim: d[x,y]=src[x,y]
            elif any(own.get((x+a,y+b),1)<lim for a,b in((1,0),(-1,0),(0,1),(0,-1))): d[x,y]=ST[0]+(255,)
        im.save(f'{OUT}/{m.name}_chip{k}.png')

E1=dict(d=None)
def cracks(m,stone,seed,name='crack'):
    """너무 오래된 석상을 1~4번 캔 모습: 색은 드러나지 않고 검은 금만 깊어진다"""
    r=random.Random(seed); W,H=stone.size; cur=stone.copy(); d=cur.load()
    for k in range(1,5):
        for _ in range(26*W*H//(256*64)):
            x,y=r.randrange(W),r.randrange(H); v=r.choice([(1,1),(1,-1),(0,1),(1,0)])
            for q in range(r.randint(6,13)):
                if 0<=x<W and 0<=y<H and d[x,y][3]: d[x,y]=rgb('#16191a')+(255,)
                x+=v[0] if r.random()<.75 else r.choice([-1,1]); y+=v[1] if r.random()<.75 else 1
        cur.save(f'{OUT}/{m.name}_{name}{k}.png')
GONE={S:keys((0,.01,.01,.01),(3,.01,.01,.01))}
def crumble(m,stat):
    """부서지기: 금이 가며 떨다가 팔, 머리, 몸 순서로 무너진다"""
    has={g['name'] for g in m.groups}; at=lambda b:stat.get(b,(0,0,0)); bx,by,bz=at('body')
    fall=lambda t,p0,p1,r:{P:keys((0,0,0,0),(t,0,0,0),(t+.45,*p1),(t+.55,p1[0],p1[1]+1.5,p1[2]),(t+.65,*p1),(3,*p1)),R:keys((0,*p0),(t,*p0),(t+.45,*r),(3,*r))}
    shake=lambda y,z:{**stat,'body':(bx,by+y,bz+z)}; down={**stat,'body':(78,by,bz+14)}
    a=track(3,[(0,stat),(.1,shake(3,1)),(.2,shake(-3,-1)),(.3,shake(3,1)),(.5,stat),(1.3,stat),(1.75,down),(3,down)]); T=a['tracks']
    T.update(right_arm=fall(.5,at('right_arm'),(8,-42,-6),(10,40,84)),left_arm=fall(.75,at('left_arm'),(-10,-42,-4),(20,-30,-88)),head=fall(1,at('head'),(3,-46,-16),(60,40,70)))
    T['body'][P]=keys((0,0,0,0),(1.3,0,0,0),(1.75,0,-20,4),(3,0,-20,4))
    for b,s in(('right_leg',1),('left_leg',-1)):
        if b in has: p=at(b); T[b]={R:keys((0,*p),(1.35,*p),(1.8,s*85,s*22,s*10),(3,s*85,s*22,s*10)),P:keys((0,0,0,0),(1.35,0,0,0),(1.8,s*6,-20,-2 if s>0 else 4),(3,s*6,-20,-2 if s>0 else 4))}
    if 'skirt' in has: T['skirt']={S:keys((0,1,1,1),(1.35,1,1,1),(1.8,1.15,.3,1.15),(3,1.15,.3,1.15)),P:keys((0,0,0,0),(1.35,0,0,0),(1.8,0,-18,0),(3,0,-18,0))}
    m.anim['crumble']=a

def hunter():
    m=Model('statue_hunter',256,128,seed=21); C=m.C; G=m.G
    face=["aaaaaaaa","aaaaaaaa","aaaasaaa","aassssss","sssssssh","ssbbbbss","sbbsssss","sswwwwss","sswkekwn"[:8],"sswkkwss","ssssssdn","sssssssn","tuttssdd","uttttttt","tutmmmmm","ttuttmmm"]
    pal=dict(a=HAIRB[1],s=FACE1[3],h=FACE1[4],b=HAIRB[0],w=rgb('#fdf6ec'),k=rgb('#1c2a1a'),e=rgb('#5a9a44'),n=FACE1[2],d=FACE1[1],t=HAIRB[2],u=HAIRB[1],m=rgb('#4a1418'))
    tun=m.cloth(CLOTH,3,trim=None,seed=2); 
    def shirt(f,x,y,w,h):
        if y in(17,18): return cl(LEATHER,2+(y==17)+(x%5==0)) if not(f=='north' and x in(7,8)) else GD[3]
        if f=='north' and abs((x-y*.8)-1)<1.3 and y<17: return LEATHER[3 if (x+y)%3 else 4]
        return tun(f,x,y,w,h)
    human(m,FACE1,face,pal,HAIRB,shirt,m.cloth(HOOD,3,seed=4),m.cloth(PANT,2.2,seed=5),lambda f,x,y,w,h:cl(LEATHER,3+(y==0)*1.4-(y==h-1)*1.5+m.n(.1)))
    # 두건과 망토
    def hood(f,x,y,w,h):
        if f=='north': return None if 2<=x<w-2 and y>2 else cl(HOOD,3.4-(y>2)*1.2)
        if f=='down': return None
        return cl(HOOD,2.6+FOLD[(x+OFF[f]*4)%12]*.7+(f=='up')*.6)
    C('hood','head',(-8,48,-8),(16,16,16),hood,.9); C('hood_tip','head',(-4,58,8),(8,6,4),m.cloth(HOOD,2.6),.2)
    C('mantle','body',(-8,40,-4),(16,8,8),lambda f,x,y,w,h:None if h-1-y<(x*5%4) or f=='down' else cl(HOOD,3.2+FOLD[x%12]*.6-(h-1-y==(x*5%4))*1.6),1.1)
    G('cape','body',(0,46,5)); C('cape','cape',(-8,18,5.3),(16,28,0),m.cloth(HOOD,2.6,rag=4,seed=8))
    # 화살통과 활
    G('quiver','body',(0,36,7),(0,0,24)); C('quiver','quiver',(-3,28,6),(6,16,5),m.plate(LEATHER,3,rim=GD,rivet=False)); 
    for i,(x,z) in enumerate(((-2,7),(0,8.5),(1.5,6.8))): C('arrow%d'%i,'quiver',(x,44,z),(1,6,1),lambda f,x,y,w,h:RED[4] if y<4 else WOOD[3],.15,share='arrow')
    G('bow','right_fore',(12,26,-2),(90,0,0)); 
    C('bow_mid','bow',(11,20,-3),(2,12,2),m.bar(WOOD,2.6))
    for i,(y,z,r) in enumerate(((31,-3,28),(21,-3,-28))): G('bowl%d'%i,'bow',(12,y,-2),(r,0,0)); C('bowl%d'%i,'bowl%d'%i,(11,y if i==0 else y-12,-3),(2,12,2),m.bar(WOOD,2.2),-.1,share='limb')
    C('string','bow',(12,11,4),(0,30,1),lambda f,x,y,w,h:rgb('#f0ead8') if f in('east','west') else None)
    # 돌아보다 팔로 눈을 가린 순간에 굳었다
    stat=F(body=(6,-18,0),head=(4,-26,6),left_arm=(98,0,18),left_fore=(28,0,46),right_arm=(-14,0,22),right_fore=(20,0,0),right_leg=(24,0,4),left_leg=(-22,0,-6),right_shin=(-12,0,0),left_shin=(-18,0,0),pos=(0,-1.6,0))
    stand=F(right_arm=(4,0,6),left_arm=(0,0,-6),left_fore=(12,0,0),right_fore=(14,0,0))
    people_anim(m,stat,{**stand,'left_arm':(60,0,-8),'left_fore':(78,0,20),'head':(-6,8,0)},{**stand,'left_arm':(74,0,-14),'left_fore':(16,0,0),'head':(4,-12,0),'body':(-4,0,0)},stand)
    crumble(m,stat); m.save(OUT); st=stone_of(m,21,.07); chips(m,st,1); cracks(m,st,11)

def bride():
    m=Model('statue_bride',256,128,seed=22); C=m.C; G=m.G
    face=["aaaaaaaa","aaaaaaaa","aaaaaaaa","aaaaaaas","aaaaasss","aasssbbs","aassbbss","asslllls","asswkkws","asswekws","assswwss","sspssssn","spppsssn","ssssssss","sssssmrr","ssssssmr"]
    pal=dict(a=HAIRB[2],s=FACE2[3],b=HAIRB[1],l=HAIRB[0],w=rgb('#ffffff'),k=rgb('#24304e'),e=rgb('#5c86d8'),n=FACE2[2],p=rgb('#f4a8a0'),m=rgb('#b83a50'),r=rgb('#7a1c34'))
    dress=m.cloth(WHITE,3.1,seed=3,fold=.7)
    def shirt(f,x,y,w,h):
        if y<5 and f=='north' and abs(x-7.5)<6.5-y*.9: return cl(FACE2,3)
        if y in(4,5) and f!='down' and x%3==0: return ROSE[4]
        if y in(20,21,22) : return cl(ROSE,3+(y==20)*.8)
        if f=='north' and x in(7,8) and y>6: return GD[3] if y%4==0 else WHITE[2]
        return dress(f,x,y,w,h)
    lace=lambda f,x,y,w,h: cl(WHITE,3.4) if (y%3 or x%3) else FACE2[3]
    human(m,FACE2,face,pal,HAIRB,shirt,lace,None,None,arm=6,hand=6,skirt=True,hairline=12)
    # 치마: 겹겹이 넓어지고 끝은 레이스
    G('skirt','root',(0,26,0))
    for i in range(6):
        w,d,y,h=17+2*i,10+2*i,(21,16.5,12,8,4,0)[i],(5,5,5,5,5,5)[i]
        C('skirt%d'%i,'skirt',(-w/2,y,-d/2),(w,h,d),(lambda i:lambda f,x,y,w,h:None if f=='down' else (None if i==5 and y==h-1 and x%4==3 else ROSE[4] if i in(2,5) and y==h-2 and x%2 else cl(WHITE,3.3+FOLD[int((x+.5-w/2)*17/w+24)%12]*.75+(i in(2,5) and y>=h-3)*.6)) if f!='up' else WHITE[3])(i))
    C('hairback','head',(-7,38,5),(14,12,4),lambda f,x,y,w,h:None if h-1-y<(x*3%4) else hairside(HAIRB,0)(f,x,y,w,h),.1)
    for i,(x,y) in enumerate(((-7.5,62),(-4,63.4),(0,64),(4,63.4),(7.5,62))): C('rose%d'%i,'head',(x-2,y-1,-7.5),(4,3,4),lambda f,x,y,w,h:cl(ROSE,2.6+((x+y)%2)*1.2+(f=='up')),share='rose')
    G('veil','head',(0,64,3),(-6,0,0)); C('veil','veil',(-10,36,9),(20,28,0),lambda f,x,y,w,h:None if (h-1-y<(x*7%3)) or (y>6 and x%4==1 and y%4==2) else cl(WHITE,3.6+FOLD[x%12]*.6-(x in(0,w-1))*1.4)); C('veil_top','veil',(-9,63.5,-2),(18,1,12),lambda f,x,y,w,h:cl(WHITE,3.3+(x%5==0)*.6))
    for s in(-1,1): C('veil_s%d'%(s+1),'veil',(s*9.6,44,-1),(0,20,10),lambda f,x,y,w,h:None if f not in('east','west') or h-1-y<x*5%4 else cl(WHITE,3.2+(x%4==0)*.7),share='vs')
    # 부케를 왼손에
    G('bouquet','left_fore',(-11,25,-3),(-96,0,0)); C('stems','bouquet',(-12.5,18,-4.5),(3,7,3),m.bar(HOOD,3)); C('ribbon','bouquet',(-13,22,-5),(4,2,4),m.plain(ROSE,3.4),.1)
    for i,(x,y,z) in enumerate(((-14,25,-6),(-10.5,25.5,-6.5),(-13.5,26,-2.5),(-10,25,-2.8),(-12,27.5,-4.6))): C('bloom%d'%i,'bouquet',(x-1.5,y,z-.5),(4,3,4),(lambda i:lambda f,x,y,w,h:(cl(ROSE,2.6+((x+y)%2)*1.3) if i%2 else cl(WHITE,3+((x+y)%2)*1.2)) if (x+y)%5 or f=='up' else HOOD[3])(i),share='bl%d'%(i%2))
    stat=F(body=(-8,14,0),head=(10,12,-4),right_arm=(84,0,10),right_fore=(8,0,0),left_arm=(30,0,14),left_fore=(74,0,24),veil=(-16,0,0))
    stand=F(left_arm=(24,0,8),left_fore=(56,0,20),right_arm=(6,0,8),right_fore=(10,0,0))
    people_anim(m,stat,{**stand,'right_arm':(52,0,-8),'right_fore':(88,0,-26),'head':(-12,-10,0),'veil':(8,0,0)},{**stand,'right_arm':(70,30,10),'right_fore':(6,0,0),'head':(0,26,0),'body':(0,8,0)},stand)
    crumble(m,stat); m.save(OUT); st=stone_of(m,22,.04); chips(m,st,2); cracks(m,st,12)

def groom():
    m=Model('statue_groom',256,128,seed=23); C=m.C; G=m.G
    face=["aaaaaaaa","aaaaaaaa","aaaaaaaa","aaaasaaa","aasssssa","assbbbss","asbbssss","ssssllls","ssswkkws","ssswkkws","sssswwss","sssssssn","sssssssn","ssssmmmm","ssssmrrr","sssssmmm"]
    pal=dict(a=BLACK[1],s=FACE2[3],b=BLACK[0],l=BLACK[0],w=rgb('#ffffff'),k=rgb('#2e2016'),n=FACE2[2],m=rgb('#8a3a3a'),r=rgb('#4a1418'))
    suit=m.cloth(BLACK,2.4,seed=6,fold=.6)
    def shirt(f,x,y,w,h):
        a=abs(x-7.5)
        if f=='north' and y<13:
            if a<4.6-y*.36: return ROSE[2] if y in(1,2,3) and a<2.6-(y==2)*1.6 else WHITE[4 if a>1 or y%4 else 1]
            if a<6-y*.36: return BLACK[4]
        if f=='north' and 7<=y<=9 and 11<=x<=13: return ROSE[3]
        if f=='north' and x in(7,) and y in(15,18): return GD[3]
        return suit(f,x,y,w,h)
    human(m,FACE2,face,pal,BLACK,shirt,lambda f,x,y,w,h:WHITE[4] if y in(17,18) else suit(f,x,y,w,h),m.cloth(BLACK,1.9,seed=2,fold=.5),lambda f,x,y,w,h:cl(LEATHER,2.2+(y==0)*1.5),hairline=9)
    C('fringe','head',(-8,58,-8),(16,6,16),lambda f,x,y,w,h:None if f=='down' or (h-1-y<(x*3%4) and f=='north') else hairside(BLACK,0,3)(f,x,y,w,h),.6)
    for s in(1,-1): G('tailcoat%d'%(s+1),'body',(s*4,25,4),(-6,0,s*3)); C('tailcoat%d'%(s+1),'tailcoat%d'%(s+1),(0 if s>0 else -8,8,4.2),(8,17,1),suit,.1,share='tc')
    # 세월에 부러진 왼팔의 단면, 갈라진 자국을 메운 이끼와 버섯
    C('break','left_arm',(-16,35,-4),(8,2,8),lambda f,x,y,w,h:cl(ST,1+(x*3+y*5)%4),-.4); C('moss1','body',(-9,43,-5),(9,5,6),lambda f,x,y,w,h:None if h-1-y<(x*5%4) or f=='down' else cl(HOOD,2.6+(x+y)%2),.2); C('moss2','head',(-1,61,-9),(10,4,10),lambda f,x,y,w,h:None if h-1-y<(x*5%3) or f=='down' else cl(HOOD,2.8+(x*y)%2),.3)
    # 신부 앞을 막아서며 두 팔을 벌렸다
    stat=F(body=(4,-10,0),head=(4,8,0),right_arm=(24,0,76),right_fore=(18,0,0),left_arm=(30,0,-62),right_leg=(18,0,8),left_leg=(-20,0,-10),pos=(0,-1.4,0))
    m.anim=dict(statue=track(2,[(0,stat),(2,stat)],left_fore=GONE))
    crumble(m,stat); m.anim['crumble']['tracks']['left_fore']=GONE; m.anim['idle']=m.anim['statue']; m.save(OUT)
    # 너무 오래된 석상: 캘수록 검은 금만 깊어진다
    cracks(m,stone_of(m,23,.2),5,'chip')

def veteran():
    m=Model('statue_veteran',256,128,seed=24); C=m.C; G=m.G
    face=["ssssssss","sshsssss","ssssssdd","sdddssss","sscccccc"[:8],"sggggggs","gggssggs","ssssssss","ssllllls","sswkwwss"[:8],"ssddddss","sdssssnn","gggggggn","ggGggGgg","gGggGggg","GgggggGg"]
    face=[r+r[::-1] for r in face]; 
    for y,row in((7,"kkkkkkkk"),(8,"kkkkkkks"),(9,"kkkkkkss"),(10,"skkkksss")): face[y]=row+face[y][8:]          # 안대
    pal=dict(s=FACE3[2],h=FACE3[3],d=FACE3[1],c=FACE3[1],g=GREY[3],G=GREY[1],l=FACE3[0],w=rgb('#f2ecdc'),k=rgb('#1a1418'),n=FACE3[1])
    mailp=lambda f,x,y,w,h:cl(IRON,2.2+((x+y)%2)*1.1+SH[f]*.4)
    def shirt(f,x,y,w,h):
        if y<14 and f!='down': return cl(IRON,3.2+(y==0)-(y==13)*1.4-(abs(x-7.5)<.6)*.9+(x in(2,3))*.6-(f=='south')*.4+m.n(.1)) if not(y==6 and x in(4,5,6,7,8,9)) else IRON[1]
        if y in(17,18): return cl(LEATHER,3+(y==17)) if x not in(7,8) or f!='north' else GD[2]
        return mailp(f,x,y,w,h)
    human(m,FACE3,face,pal,GREY,shirt,mailp,m.cloth(WI,2.2,seed=5),lambda f,x,y,w,h:cl(IRON,2.8+(y==0)*1.5-(y==h-1)),hairline=5)
    G('beard','head',(0,52,-8),(4,0,0)); C('beard','beard',(-6,42,-10),(12,11,3),lambda f,x,y,w,h:None if h-1-y<abs(x-5.5)*1.1-1 else cl(GREY,3+FOLD[(x*2)%12]*1.1-(y==0)*.4),.1); C('stache','head',(-5,52,-9.6),(10,3,2),lambda f,x,y,w,h:None if y==2 and 3<x<6 else cl(GREY,3.6-(x%3==0)*.8),.1)
    for s in(1,-1): C('pauld%d'%(s+1),('right' if s>0 else 'left')+'_arm',(7.5 if s>0 else -16.5,41,-4.5),(9,7,9),m.plate(IRON,3,rim=GD),.3,share='pa')
    G('cloak','body',(0,47,4.6)); C('cloak','cloak',(-9,10,5.4),(18,37,0),m.cloth(WI,2.6,rag=5,seed=3)); C('clasp','body',(-8,45,-4),(16,3,8),m.cloth(WI,3,trim=GD),.9)
    # 땅에 짚은 칼
    G('sword','body',(0,24,-13)); C('blade','sword',(-1.5,-.5,-13.5),(3,24,1),lambda f,x,y,w,h:IRON[5 if x==0 else 2 if x==1 else 4] if (y+x*3)%13 else IRON[1]); C('guard','sword',(-5,23,-14.5),(10,2,3),m.plate(GD,2.2,rivet=False)); C('grip','sword',(-1,25,-14),(2,7,2),m.bar(LEATHER,3,3)); C('pommel','sword',(-1.5,32,-14.5),(3,2,3),m.gem(GD)) 
    # 두 손을 칼자루에 얹고 고개를 숙인 채, 피하지 않고 굳었다
    stat=F(head=(-14,0,0),right_arm=(46,0,-24),right_fore=(16,0,-22),left_arm=(46,0,24),left_fore=(16,0,22))
    stand=F(right_arm=(46,0,-24),right_fore=(16,0,-22),left_arm=(4,0,-6),left_fore=(14,0,0))
    people_anim(m,stat,{**stand,'left_arm':(40,0,10),'left_fore':(70,0,30),'head':(-6,10,0)},{**stand,'left_arm':(58,0,-24),'left_fore':(20,0,0),'head':(10,-18,0)},stand)
    # 풀려날 때 칼은 짚은 채로 있다: 숙이지 않고 무릎만 살짝 굽힌다
    for ks in(m.anim['free']['tracks']['body'][R],): ks[:]=[[k[0],0,k[2]*.5,k[3]] for k in ks]
    for b in('right_leg','left_leg','right_shin','left_shin'): m.anim['free']['tracks'].pop(b,0)
    m.anim['free']['tracks'].pop('root',0); crumble(m,stat); m.save(OUT); st=stone_of(m,24,.09); chips(m,st,3); cracks(m,st,13)

# ---------------------------------------------------------------- 돌 병사: 석화된 상대가 일어난 것
GL=rgb('#b8ff5a'); 
def rock(m,b=3,moss=.1,crack=2,seed=1):
    """깨진 돌 표면. 갈라진 틈으로 메두사의 초록빛이 샌다"""
    r=random.Random(seed); cr=set()
    for _ in range(crack):                       # 길게 이어지는 금
        x,y=r.randrange(24),r.randrange(26); dx=r.choice([-1,1])
        for q in range(r.randint(9,15)):
            cr.add((x%24,y%26)); x,y=(x,y+1) if r.random()<.6 else (x+dx,y)
    g=[[r.random() for _ in range(12)] for _ in range(12)]
    def p(f,x,y,w,h):
        X=(x+OFF[f]*5)%24; Y=y%26
        if (X,Y) in cr and f not in('up','down'): return lit(GL if (X+Y)%3 else rgb('#eaffb0'))
        if any((X+a,Y+c) in cr for a,c in((1,0),(-1,0),(0,1),(0,-1))) and f not in('up','down'): return ST[0]
        a=g[Y//3%12][X//3%12]; mo=moss*(3 if f=='up' else 1)
        if a<mo and (x+y)%4: return cl(MO,1+m.n(.5)+(f=='up')*.6)
        return cl(ST,b+SH[f]*.6+(y==0)*.9-(y==h-1)*.9-(x==w-1)*.4+(.5-a)*.9+m.n(.12)*.6)
    return p
def soldier():
    m=Model('stone_soldier',256,128,seed=31); C=m.C; G=m.G; rk=rock(m,3,.08,2,seed=3); dark=rock(m,2,.04,0,seed=4)
    G('root',None,(0,0,0)); G('body','root',(0,24,0)); G('head','body',(0,48,0))
    helm=["1122222222222211","1223333333333221","1233344444433321","1233333443333321","1222222332222221","1000002332000001","100ee003300ee001","100eee0330eee001","1100002332000011","1222202332022221","1223200330023221","1223300330033221","0123300330033210","0123300330033210","0012300000032100","__12300__003210_"]
    C('head','head',(-8,48,-8),(16,16,16),lambda f,x,y,w,h:(lambda k:None if k=='_' else ST[0] if k in'0e' else ST[int(k)+1])(helm[y][x]) if f=='north' else rk(f,x,y,w,h),.4)
    G('eyes','head',(0,57,-6)); C('eyes','eyes',(-8,55,-8.6),(16,4,0),lambda f,x,y,w,h:lit(GL if y!=1 else rgb('#f4ffd8')) if f=='north' and helm[y+5][x]=='e' else None)      # 깨어날 때만 켜지는 눈
    for i,(z,h) in enumerate(((-8,6),(-3,8),(2,8),(7,5))): C('crest%d'%i,'head',(-1.5,64.2,z),(3,h-(i==3)*2,5),lambda f,x,y,w,h:None if y==0 and x==1 and f!='up' else cl(ST,2.2+(y%2)*.9+(x==0)*.4),.1*(i%2))
    def chest(f,x,y,w,h):
        if f=='north' and 3<=y<16:
            a=abs(x-7.5); 
            if y in(8,) and a<6.5 or (a<.6 and y>4) or (y==12 and a<4): return ST[1]
        return rk(f,x,y,w,h)
    C('torso','body',(-8,24,-4),(16,24,8),chest,.2); C('belt','body',(-8,26,-4),(16,3,8),m.plate(ST,1.6),.7)
    for i in range(5): G('strip%d'%i,'body',(-6.4+i*3.2,26,-4.6),(4,0,0)); C('strip%d'%i,'strip%d'%i,(-8+i*3.2,17-(i==3)*-3,-5.2),(3,9-(i==3)*3,1),lambda f,x,y,w,h:ST[5] if y==h-2 and x==1 else cl(ST,3-(x==2)),share='st%d'%(i==3))
    for s,q in(('right',1),('left',-1)):
        x=8 if q>0 else -16; a=s+'_arm'; f_=s+'_fore'; l=s+'_leg'; k=s+'_shin'
        G(a,'body',(q*12,46,0)); C(a,a,(x,36,-4),(8,12,8),dark,share='arm'); C(s+'_pauld',a,(x-.5,42,-4.5),(9,6,9),rk,.4,share='pau'); G(f_,a,(q*12,36.5,0)); C(f_,f_,(x,24,-4),(8,13,8),rk,-.05,share='fore')
        G(l,'root',(q*4,24,0)); C(l,l,(0 if q>0 else -8,12,-4),(8,12,8),dark,share='leg'); G(k,l,(q*4,12.5,0)); C(k,k,(0 if q>0 else -8,0,-4),(8,13,8),rk,.15,share='shin'); C(k+'_knee',k,(1 if q>0 else -7,10,-5.4),(6,5,2),m.plate(ST,3.4),share='knee')
    # 부러진 창과 뱀 문양의 둥근 방패
    G('spear','right_fore',(12,26,-1),(-90,0,0)); C('shaft','spear',(11,0,-2),(2,50,2),lambda f,x,y,w,h:cl(ST,2+(y%9==0)*1.4+(x==0)*.6)); C('tip','spear',(9.5,49,-1.6),(5,11,1),lambda f,x,y,w,h:None if abs(x-2)>(y+1)*.5 or (y>8 and x!=2) or (x==4 and y in(4,5)) else lit(GL) if x==2 and 3<y<8 else cl(ST,4.6-(x>2)))
    G('shield','left_fore',(-17,30,0),(0,0,0))
    em=["_____444444_____","___4422222244___","__422333333224__","_42333333333324_","_4233ggggg33324_","42333g333gg33324","4233333333g33324","423333gggg333324","42333g3333333324","42333gg3333g3324","423333ggggg33324","_4233333333332__","_4223333333322__","__42233333322___","___44222222_____","_____4444_______"]
    C('shield','shield',(-18.5,22,-8),(2,16,16),lambda f,x,y,w,h:(lambda k:None if k=='_' else lit(GL) if k=='g' else ST[int(k)])(em[y][x]) if f in('east','west') else (lambda t:ST[2] if t else None)(y in(0,h-1)) )
    IDLE=F(right_arm=(18,0,6),right_fore=(14,0,0),left_arm=(24,0,-8),left_fore=(44,0,14),spear=(58,0,0),right_leg=(8,0,3),left_leg=(-10,0,-3),body=(-2,6,0))
    off={'eyes':{S:keys((0,.01,.01,.01),(9,.01,.01,.01))}}; on=lambda a:{'eyes':{S:keys((0,.01,.01,.01),(a,.01,.01,.01),(a+.02,1,1,1),(a+.2,1,.4,1),(a+.3,1,1,1),(9,1,1,1))}}
    scare=F(body=(8,-14,0),head=(8,-18,6),left_arm=(96,0,16),left_fore=(30,0,40),right_arm=(-10,0,26),right_fore=(10,0,0),spear=(30,0,0),right_leg=(18,0,4),left_leg=(-20,0,-4),pos=(0,-1,0))
    sh=lambda p,d:{**p,'body':tuple(a+b for a,b in zip(p['body'],(0,d,d*.5))),'head':tuple(a+b for a,b in zip(p.get('head',(0,0,0)),(0,-d,d)))}
    kneel={**IDLE,'body':(-30,0,0),'head':(-10,0,0),'right_leg':(60,0,0),'right_shin':(-90,0,0),'left_leg':(-30,0,0),'left_shin':(-50,0,0),'pos':(0,-9,0)}
    W=lambda s:F(body=(-8,8*s,0),head=(6,-6*s,0),right_leg=(30*s,0,0),left_leg=(-30*s,0,0),right_shin=(-8 if s>0 else -26,0,0),left_shin=(-26 if s>0 else -8,0,0),right_arm=(10-14*s,0,8),right_fore=(20,0,0),spear=(56+14*s,0,0),left_arm=(34+6*s,0,-4),left_fore=(50,0,14))
    m.anim=dict(statue=track(2,[(0,scare),(2,scare)],**off),
      wake=track(3,[(0,scare),(.6,scare),(.7,sh(scare,3)),(.8,sh(scare,-3)),(.9,sh(scare,4)),(1,sh(scare,-4)),(1.1,scare),(1.6,kneel),(2,kneel),(2.7,IDLE),(3,IDLE)],**on(.6)),
      idle=track(3,[(0,IDLE),(1.5,{**IDLE,'body':(-6,-2,0),'head':(4,8,0),'right_arm':(22,0,8)}),(3,IDLE)]),
      walk=track(1.2,[(0,W(1)),(.3,{**W(0),'pos':(0,1.4,0)}),(.6,W(-1)),(.9,{**W(0),'pos':(0,1.4,0)}),(1.2,W(1))]),
      attack=track(1.4,[(0,IDLE),(.5,{**IDLE,'body':(4,-40,0),'head':(0,36,0),'right_arm':(-46,0,16),'right_fore':(80,0,0),'spear':(54,0,0)}),(.66,{**IDLE,'body':(-18,34,0),'head':(10,-30,0),'right_arm':(74,0,0),'right_fore':(4,0,0),'spear':(10,0,0),'right_leg':(-26,0,0),'left_leg':(34,0,0),'left_shin':(-24,0,0),'pos':(0,-3,-7)}),(.9,{**IDLE,'body':(-16,30,0),'head':(8,-26,0),'right_arm':(72,0,0),'right_fore':(4,0,0),'spear':(12,0,0),'right_leg':(-26,0,0),'left_leg':(34,0,0),'left_shin':(-24,0,0),'pos':(0,-3,-7)}),(1.4,IDLE)]),
      guard=track(2,[(0,IDLE),(.3,g:={**IDLE,'body':(-14,-24,0),'head':(4,22,0),'left_arm':(62,30,20),'left_fore':(40,0,30),'right_arm':(-10,0,10),'right_leg':(-20,0,0),'left_leg':(26,0,0),'left_shin':(-30,0,0),'pos':(0,-2.6,0)}),(1.6,g),(2,IDLE)]))
    fall=lambda t,p0,p1,r:{P:keys((0,0,0,0),(t,0,0,0),(t+.4,*p1),(t+.5,p1[0],p1[1]+2,p1[2]),(t+.6,*p1),(2.6,*p1)),R:keys((0,*p0),(t,*p0),(t+.4,*r),(2.6,*r))}
    a=track(2.6,[(0,IDLE),(.2,sh(IDLE,5)),(.35,sh(IDLE,-5)),(.5,IDLE),(1.1,IDLE),(1.5,{**IDLE,'body':(-80,6,10)}),(2.6,{**IDLE,'body':(-80,6,10)})],eyes={S:keys((0,1,1,1),(.9,1,1,1),(1,.01,.01,.01),(2.6,.01,.01,.01))})
    a['tracks'].update(left_arm=fall(.4,IDLE['left_arm'],(-8,-42,-6),(80,-20,-20)),head=fall(.6,(0,0,0),(5,-46,-15),(70,-40,60)),right_leg={R:keys((0,8,0,3),(1.1,8,0,3),(1.5,84,16,4),(2.6,84,16,4)),P:keys((0,0,0,0),(1.1,0,0,0),(1.5,5,-20,2),(2.6,5,-20,2))},left_leg={R:keys((0,-10,0,-3),(1.1,-10,0,-3),(1.5,-84,-20,-4),(2.6,-84,-20,-4)),P:keys((0,0,0,0),(1.1,0,0,0),(1.5,-5,-20,4),(2.6,-5,-20,4))}); a['tracks']['body'][P]=keys((0,0,0,0),(1.1,0,0,0),(1.5,0,-20,0),(2.6,0,-20,0)); a['tracks']['right_arm']={R:keys((0,18,0,6),(1.1,18,0,6),(1.5,70,0,30),(2.6,70,0,30))}
    m.anim['break']=a; m.save(OUT)

def golem():
    """돌 골렘: 석화된 철 골렘이 일어난 것. 한쪽 주먹이 더 크다"""
    m=Model('stone_golem',256,256,seed=32); C=m.C; G=m.G; rk=rock(m,3.1,.1,2,seed=8); dk=rock(m,2.2,.05,1,seed=9)
    G('root',None,(0,0,0)); G('body','root',(0,34,0)); G('head','body',(0,68,-6))
    face=["3344444444444433"]*2+["3334444444444333","2222222222222222","1111112222111111","10ee01222210ee01","10ee012332102e01"[:16],"1111122332211111","3332222332222333","3333222332223333","3333333333333333","2333333333333332","2221112211122122","2333333333333332","1222222222222221","1111111111111111"]
    C('head','head',(-8,64,-16),(16,18,16),lambda f,x,y,w,h:(ST[0] if face[max(0,y-2)][x] in'0e' else ST[int(face[max(0,y-2)][x])+1]) if f=='north' else rk(f,x,y,w,h)); C('nose','head',(-2,64,-19.5),(4,9,4),rk); C('browr','head',(-9,76,-17.2),(18,3,4),dk,.1)
    G('eyes','head',(0,75,-12)); C('eyes','eyes',(-8,73,-16.3),(16,3,0),lambda f,x,y,w,h:lit(GL if y else rgb('#f4ffd8')) if f=='north' and x in(2,3,12,13) and y<2 else None)
    C('chest','body',(-18,42,-11),(36,26,22),rk); C('waist','body',(-10,32,-7),(20,11,14),dk)
    for i,(x,y,z,w,h) in enumerate(((8,67,-4,9,6),(-16,67,-2,7,9),(-8,67,4,6,5))): C('crag%d'%i,'body',(x,y,z),(w,h,8),rk,.1)
    C('vine','body',(-18.4,40,-11.6),(14,24,1),lambda f,x,y,w,h:cl(MO,1.4+(y%3==0)) if f=='north' and abs(x-6-3*math.sin(y*.5))<1.6 and (x+y)%6 else None)
    for s,q in(('right',1),('left',-1)):
        x=18 if q>0 else -27; b=2 if q>0 else 0; g=s+'_arm'; f_=s+'_fore'; l=s+'_leg'
        G(g,'body',(q*22,62,0)); C(g,g,(x,44,-6),(9,23,12),dk); G(f_,g,(q*22.5,45,0)); C(f_,f_,(x-b,16-b*2,-7-b),(9+b*2,30+b*2,14+b*2),rk)
        G(l,'root',(q*7,32,0)); C(l,l,(1 if q>0 else -13,0,-6),(12,32,12),dk,share='gleg'); C(l+'_foot',l,(0 if q>0 else -14,0,-8),(14,9,15),rk,share='gfoot')
    I=F(right_arm=(6,0,5),right_fore=(12,0,0),left_arm=(4,0,-5),left_fore=(12,0,0),body=(-6,0,0),head=(6,0,0)); fr=F(body=(6,12,0),head=(-4,-16,0),right_arm=(60,0,10),right_fore=(40,0,-10),left_arm=(-10,0,-20),left_fore=(20,0,0),right_leg=(12,0,0),left_leg=(-12,0,0))
    off={'eyes':{S:keys((0,.01,.01,.01),(9,.01,.01,.01))}}; sk=lambda d:{**fr,'body':(6,12+d,d*.4),'head':(-4,-16-d,d)}
    W=lambda s:F(body=(-8,9*s,3*s),head=(8,-7*s,-3*s),right_leg=(26*s,0,0),left_leg=(-26*s,0,0),right_arm=(6-24*s,0,6),left_arm=(6+24*s,0,-6),right_fore=(16,0,0),left_fore=(16,0,0))
    U=F(body=(16,0,0),head=(-2,0,0),right_arm=(160,0,-4),left_arm=(160,0,4),right_fore=(20,0,0),left_fore=(20,0,0)); Dn=F(body=(-42,0,0),head=(26,0,0),right_arm=(66,0,-6),left_arm=(66,0,6),right_fore=(-10,0,0),left_fore=(-10,0,0),right_leg=(8,0,0),left_leg=(8,0,0),pos=(0,-2,0))
    m.anim=dict(statue=track(2,[(0,fr),(2,fr)],**off),wake=track(3,[(0,fr),(.6,fr),(.7,sk(3)),(.8,sk(-3)),(.9,sk(4)),(1,sk(-4)),(1.2,fr),(1.8,{**I,'body':(-24,0,0),'head':(-10,0,0)}),(2.5,{**I,'body':(4,0,0),'head':(14,0,0),'right_arm':(-6,0,30),'left_arm':(-6,0,-30)}),(3,I)],eyes={S:keys((0,.01,.01,.01),(.6,.01,.01,.01),(.62,1,1,1),(.8,1,.4,1),(.9,1,1,1),(3,1,1,1))}),
      idle=track(3,[(0,I),(1.5,{**I,'body':(-10,0,0),'head':(10,8,0),'right_arm':(12,0,8),'left_arm':(10,0,-8)}),(3,I)]),walk=track(1.6,[(0,W(1)),(.4,{**W(0),'pos':(0,1.4,0)}),(.8,W(-1)),(1.2,{**W(0),'pos':(0,1.4,0)}),(1.6,W(1))]),attack=track(1.8,[(0,I),(.7,U),(.85,U),(1,Dn),(1.3,Dn),(1.8,I)]))
    m.save(OUT)

def boar():
    """돌 멧돼지: 석화된 돼지가 일어난 것. 등에 돌이 솟고 엄니가 났다"""
    m=Model('stone_boar',128,128,seed=33); C=m.C; G=m.G; rk=rock(m,3.2,.1,2,seed=12); dk=rock(m,2.4,.03,0,seed=13)
    G('root',None,(0,0,0)); G('body','root',(0,14,0)); C('body','body',(-10,11,-15),(20,17,32),rk); C('hump','body',(-8,25,-13),(16,6,17),rk,.2)
    for i,(z,h) in enumerate(((-12,5),(-6,8),(0,6),(6,4))): G('ridge%d'%i,'body',(0,29,z),(-18,0,0)); C('ridge%d'%i,'ridge%d'%i,(-2,28-(z>3)*2,z),(4,h,4),lambda f,x,y,w,h:cl(ST,4.6-y*.4-(x>1)*.8),share='rd%d'%h)
    G('head','body',(0,20,-14)); C('head','head',(-8,12,-28),(16,16,14),lambda f,x,y,w,h:ST[0] if f=='north' and y in(6,7) and x in(1,2,3,12,13,14) else rk(f,x,y,w,h)); C('snout','head',(-4,13,-32),(8,6,5),lambda f,x,y,w,h:ST[0] if f=='north' and y in(2,3) and x in(1,2,5,6) else dk(f,x,y,w,h))
    G('eyes','head',(0,21,-22)); C('eyes','eyes',(-8,20,-28.3),(16,2,0),lambda f,x,y,w,h:lit(GL if y else rgb('#f4ffd8')) if f=='north' and x in(2,3,12,13) else None)
    for s in(-1,1):
        G('tusk%d'%(s+1),'head',(s*5,14,-30),(-20,0,-s*16)); C('tusk%d'%(s+1),'tusk%d'%(s+1),(s*5-1,13,-31.5),(2,7,2),lambda f,x,y,w,h:cl(ST,6-y*.25),share='tusk'); C('ear%d'%(s+1),'head',(s*7.5-2,26,-20),(4,5,2),dk,share='ear')
        for z,n in((-11,'f'),(10,'b')): G('leg_%s%d'%(n,s+1),'root',(s*6,13,z)); C('leg_%s%d'%(n,s+1),'leg_%s%d'%(n,s+1),(s*6-4,0,z-4),(8,13,8),dk,share='bleg')
    L=lambda a,b:dict(leg_f0=(a,0,0),leg_b2=(a,0,0),leg_f2=(b,0,0),leg_b0=(b,0,0)); fr={**L(16,-16),'head':(18,24,0)}; off={'eyes':{S:keys((0,.01,.01,.01),(9,.01,.01,.01))}}; sk=lambda d:{**fr,'body':(0,d,d)}
    m.anim=dict(statue=track(2,[(0,fr),(2,fr)],**off),wake=track(2.6,[(0,fr),(.6,fr),(.7,sk(4)),(.8,sk(-4)),(.9,sk(5)),(1,sk(-5)),(1.2,fr),(1.7,{'head':(-26,0,0)}),(2.1,{'head':(20,0,0),'body':(4,0,0)}),(2.6,{})],eyes={S:keys((0,.01,.01,.01),(.6,.01,.01,.01),(.62,1,1,1),(.8,1,.4,1),(.9,1,1,1),(2.6,1,1,1))}),
      idle=track(2.4,[(0,F(head=(0,0,0))),(.8,F(head=(-10,14,0))),(1.6,F(head=(-6,-12,0))),(2.4,F(head=(0,0,0)))]),walk=track(.8,[(0,{**L(30,-30),'head':(-6,4,0)}),(.4,{**L(-30,30),'head':(-6,-4,0),'pos':(0,0,0)}),(.8,{**L(30,-30),'head':(-6,4,0)})]),
      attack=track(1.6,[(0,{}),(.3,{'head':(-24,0,0),'leg_f0':(30,0,0),'pos':(0,0,4)}),(.45,{'head':(-24,0,0),'leg_f0':(-24,0,0),'pos':(0,0,5)}),(.6,{'head':(-24,0,0),'leg_f0':(30,0,0),'pos':(0,0,6)}),(.8,{**L(-40,40),'head':(-26,0,0),'pos':(0,2,-12)}),(.95,{**L(30,-30),'head':(34,0,0),'body':(10,0,0),'pos':(0,1,-20)}),(1.2,{'head':(20,0,0),'pos':(0,0,-20)}),(1.6,{})]))
    m.save(OUT)

def tear():
    """메두사의 눈물: 눈물 모양 수정 속에 세로 눈동자, 돌이 된 뱀이 받친다"""
    m=Model('medusa_tear',64,64,seed=41); C=m.C; G=m.G; T=ramp('0f5a5c 1c9c94 4ce0c4 a4fff0 f0fffb'); G('root',None,(0,0,0)); G('drop','root',(0,8,0)); G('coil','root',(0,2,0))
    gl=lambda b:(lambda f,x,y,w,h:lit(cl(T,b+(x==0)*1.1-(x==w-1)*.9-(y==h-1)*.8+(f=='up')*.8)))
    for i,(w,y,h) in enumerate(((5,2,1),(7,3,1),(8,4,5),(7,9,2),(6,11,1),(5,12,2),(4,14,1),(3,15,2),(2,17,2),(1,19,2))):
        C('d%d'%i,'drop',(-w/2,y,-w/2),(w,h,w),gl(1.9+i*.17))
    C('slit','drop',(-3,4.5,-4.4),(6,6,1),lambda f,x,y,w,h:(lambda e:None if e>2.7 else rgb('#062020') if abs(x-2.5)<1 and 0<y<5 else lit(EY[2] if e<2 else GD[3]))(abs(x-2.5)+abs(y-2.5)*.6) if f=='north' else None)
    for i in range(8):
        a=i*45; q=math.radians(a); G('c%d'%i,'coil',(0,0,0),(0,a,0)); C('c%d'%i,'c%d'%i,(-2.5,.4+i*.35,-6.4),(5,2 if i<6 else 1,2),lambda f,x,y,w,h:cl(ST,3+(x%2)*.8-(y>0)*.8),share='c%d'%(i<6))
    G('sh','coil',(0,3,-5.4),(0,0,0)); C('sh','sh',(1,2.6,-8.4),(4,2,4),lambda f,x,y,w,h:lit(GL) if f in('north','west','east') and y==0 and x==1 else cl(ST,4),.1)
    m.anim=dict(idle=dict(length=4,tracks={'root':{P:keys((0,0,0,0),(1,0,.8,0),(2,0,0,0),(3,0,.8,0),(4,0,0,0)),R:keys((0,0,0,0),(4,0,360,0))},'drop':{S:keys((0,1,1,1),(1,1.05,1.05,1.05),(2,1,1,1),(3,1.05,1.05,1.05),(4,1,1,1))}}))
    m.save(OUT)
    icon=["_______dd_______","_______dhd______","______dahd______","______dabhd_____","_____daabbd_____","_____dabbbhd____","____daabbbbd____","____dabykybd____","____dabykybhd___","____dabykybbd___","_s__daabybbbd_s_","_ssgdaaabbbdsSs_","_sSSddaaaaddSSs_","__sSSSddddSSSs__","___ssSSSSSSss___","_____ssssss_____"]
    pal=dict(d=T[0],a=T[1],b=T[2],h=T[4],y=EY[2],k=rgb('#062020'),s=ST[1],S=ST[3],g=GL); im=Image.new('RGBA',(16,16))
    for y,row in enumerate(icon):
        for x,k in enumerate(row):
            if k!='_': im.putpixel((x,y),pal[k]+(255,))
    im.save(f'{OUT}/medusa_tear_icon.png')
def relic():
    """약혼자 석상이 부서지며 남긴 것: 반지 상자와 짧은 쪽지"""
    m=Model('relic',64,64,seed=42); C=m.C; G=m.G; G('root',None,(0,0,0)); C('box','root',(-4,0,-4),(8,4,8),m.plate(WI,2.6,rim=GD)); G('lid','root',(0,4,4),(70,0,0)); C('lid','lid',(-4,4,-4),(8,3,8),m.plate(WI,3,rim=GD)); C('pad','root',(-3,3.2,-3),(6,1,6),m.plain(WHITE,3.4),.1)
    for i,(x,y,w,h) in enumerate(((-2,4,1,3),(1,4,1,3),(-1,7,2,1))): C('r%d'%i,'root',(x,y,-.5),(w,h,1),lambda f,x,y,w,h:lit(GD[3]),0)
    C('gem','root',(-1,8,-1),(2,2,2),m.gem(ramp('2c86c8 6cc8f8 c4f0ff ffffff')))
    G('note','root',(12,0,-2),(0,24,0)); C('note','note',(6,.4,-9),(12,0,14),lambda f,x,y,w,h:None if (x,y) in((0,0),(11,13),(11,12),(10,13)) else rgb('#7a5a3a') if y in(3,5,7,9) and 1<x<(10 if y<9 else 6) else rgb('#e8d8ac') if (x*y)%7 else rgb('#d4bc84'))
    m.anim=dict(idle=dict(length=2,tracks={})); m.save(OUT)
def player():
    """크기 비교와 방패 반사를 보여 주는 사람"""
    m=Model('player',256,128,seed=51); C=m.C; G=m.G; TL=ramp('0c4a50 14707a 1f98a0 48bcc0 84dcd8')
    face=["aaaaaaaa","aaaaaaaa","aaaaaaaa","aaasasss","aassssss","aasbbbss","asssssss","ssswwkes"[:8],"ssswwkes","ssssssss","sssssssn","sssssstt","ssssttnn","sssttmmm","sssttttt","ssssttts"]
    human(m,FACE1,face,dict(a=HAIRB[1],s=FACE1[3],b=HAIRB[0],w=rgb('#ffffff'),k=rgb('#3a4ab8'),e=rgb('#22307c'),n=FACE1[2],t=HAIRB[2],m=rgb('#7a3430')),HAIRB,m.cloth(TL,2.8,seed=3),m.cloth(TL,2.8,seed=5),m.cloth(ramp('1c2258 2a3380 3c48a4 5662c0'),2,seed=2),lambda f,x,y,w,h:cl(PANT,3),hand=12)
    G('shield','left_fore',(-12,24,0),(-90,0,0)); C('shield','shield',(-18,12,-2),(12,24,2),lambda f,x,y,w,h:cl(IRON,3.6-(x==w-1)-(y==h-1)) if x in(0,w-1) or y in(0,h-1) else cl(WOOD,2.4+(x%4==0)*-1+m.n(.2)*.5) if f!='north' or abs(x-5.5)+abs(y-11.5)>4 else cl(IRON,4.5-abs(x-5.5)*.5))
    st=F(right_arm=(2,0,4),left_arm=(6,0,-6),left_fore=(20,0,0)); g=F(left_arm=(70,0,22),left_fore=(20,0,0),body=(-4,0,0),right_arm=(-14,0,8),right_leg=(-14,0,0),left_leg=(16,0,0))
    m.anim=dict(idle=track(2,[(0,st),(2,st)]),guard=track(2,[(0,g),(1,{**g,'body':(-6,0,0)}),(2,g)])); m.save(OUT)
if __name__=='__main__': player(); hunter(); bride(); groom(); veteran(); soldier(); golem(); boar(); tear(); relic()
