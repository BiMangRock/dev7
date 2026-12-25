"""미친 광대 잭의 소품: 깜짝 상자, 포션, 카드, 룰렛, 폭탄, 선물, 닭, 사람, 서커스 천막. 실행: python3 circus.py <결과 폴더>
사람과 닭은 보통 크기, 나머지는 두 배 촘촘하다 (게임에서는 0.5배). 천막은 블록 목록(tent.json)이다."""
import sys,os,math,json
from boxkit import *
from jack import RD,BU,PL,IV,GO,PK,PORC,ST,K
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'; os.makedirs(OUT,exist_ok=True); R='rotation';P='position';S='scale'; sn=math.sin; TAU=2*math.pi
OAK=ramp('3a2410 5c3c1a 84592a a67a3c c49a54 dcb874'); IRON=ramp('3c3c44 6c6c76 a0a0aa d0d0d8 f4f4f8')
GRN=ramp('184c14 2c8424 58c03c a0ec6c e0ffc0'); SLO=ramp('2c3c5c 4c6490 7c98c4 b0c8e8 e4f2ff'); HRM=ramp('3c0410 800c1c c81c28 f45c4c ffc0a8'); WEK=ramp('28242c 4c4654 787080 a8a0b0 dcd4e4'); HEA=ramp('a02c70 e04c9c ff84c0 ffbce0 fff0fa'); GLS=ramp('7890a4 a8c0d0 d8ecf4 ffffff')
wv=lambda L,fn,n=8:[[round(q*L/n,3)]+[round(c,2) for c in fn(TAU*q/n)] for q in range(n+1)]
def rot(**b): return {k:{R:[list(q) for q in v]} for k,v in b.items()}
def merge(*ts):
    o={}
    for t in ts:
        for b,c in t.items(): o[b]={**o.get(b,{}),**c}
    return o
def finish(m,variant,first):
    """모양이 같은 색깔 변형: 첫 번째만 모델을 쓰고 나머지는 텍스처만 쓴다"""
    n=m.name; m.name=f'{n}_{variant}'; m.save(OUT)
    if first: os.replace(f'{OUT}/{m.name}.json',f'{OUT}/{n}.json')
    else: os.remove(f'{OUT}/{m.name}.json')
POTIONS=dict( # 색, 병에 그린 무늬 (색을 못 가려도 알 수 있게)
 poison=(GRN,[".####.","#.##.#","######",".####.",".#..#.","......"]),slow=(SLO,["#....#",".#..#.","..##..","..##..",".#..#.","#....#"]),harm=(HRM,["##..##","######",".####.",".####.","######","##..##"]),
 weak=(WEK,["..##..","..##..","######",".####.","..##..","......"]),heal=(HEA,[".#..#.","######","######",".####.","..##..","......"]))
def potion(k,first):
    rp,ic=POTIONS[k]; m=Model('potion',64,64,seed=4); m.G('root',None,(0,0,0)); m.G('fl','root',(0,7,0))
    def liq(f,x,y,w,h):
        if f=='north' and w==8 and h==8 and 1<=x<=6 and 1<=y<=6 and ic[y-1][x-1]=='#': return lit(rp[4])
        if f not in('up','down') and x==1 and y in(1,2): return GLS[3]
        return lit(rp[2]) if (x*3+y*5)%11==0 else cl(rp,round(2.4+SH[f]*.5-(y>h-3)*.8))
    m.C('a','fl',(-4,2,-5),(8,8,10),liq); m.C('b','fl',(-5,2,-4),(10,8,8),liq); m.C('c','fl',(-4,1,-4),(8,10,8),lambda f,x,y,w,h: GLS[1] if y==0 else cl(rp,1.4))
    m.C('neck','fl',(-2,11,-2),(4,3,4),lambda f,x,y,w,h: cl(GLS,2.2-(x==w-1)*1.2)); m.C('lip','fl',(-3,13,-3),(6,1,6),lambda f,x,y,w,h: GLS[2]); m.C('cork','fl',(-1.5,14,-1.5),(3,3,3),lambda f,x,y,w,h: cl(OAK,3+SH[f]*.5+m.n(.4)))
    m.anim=dict(idle=dict(length=1,tracks={})); finish(m,k,first)
SUIT=dict(heart=(RD[2],[".##.##.","#######","#######","#######",".#####.","..###..","...#..."]),spade=(PL[1],["...#...","..###..",".#####.","#######","#######",".#.#.#.","..###.."]),joker=(None,None))
JK=["r..p..b","rr.p.bb","rrrpbbb",".rrpbb.",".ggggg.",".wkwkw.","..www..","..kkk.."]
def card(k,first):
    m=Model('card',64,64,seed=4); m.G('root',None,(0,0,0)); m.G('cd','root',(0,8,0)); col,ic=SUIT[k]
    def p(f,x,y,w,h):
        if f not in('north','south'): return cl(IV if k!='joker' else GO,3)
        if f=='south': return cl(PL,2+((x+y)%3==0)*2) if 0<x<w-1 and 0<y<h-1 else IV[4]
        if k=='joker':
            if x in(0,w-1) or y in(0,h-1): return lit(GO[3])
            j,i=y-3,x-2
            if 0<=j<8 and 0<=i<7: c=JK[j][i]; q=dict(r=RD[3],b=BU[3],p=PL[4],g=GO[3],w=IV[5],k=K).get(c); return q or PL[1]
            return PL[1]
        if (x,y) in((1,1),(1,2),(w-2,h-2),(w-2,h-3)): return col
        j,i=y-4,x-2; return col if 0<=j<7 and 0<=i<7 and ic[j][i]=='#' else IV[4]
    m.C('cd','cd',(-5.5,1,-.5),(11,15,1),p); m.anim=dict(idle=dict(length=1,tracks={})); finish(m,k,first)
def trick(k,first):
    """깜짝 상자. chest는 진짜 상자인 척하는 모습, gift는 잡으면 얻는 알록달록한 모습"""
    m=Model('trickbox',256,128,seed=9); G=m.G; C=m.C; gift=k=='gift'
    G('root',None,(0,0,0)); G('box','root',(0,0,0)); G('lid','box',(0,20,14)); G('crank','box',(14,10,0))
    def shell(lid):
        def p(f,x,y,w,h):
            X,Y,W,H=x//2,y//2,w//2,h//2; e=X in(0,W-1) or Y in(0,H-1)
            if f==('down' if lid else 'up'): return OAK[0] if not e or gift else cl(OAK,1)
            if gift:
                if e: return cl(GO,round(2.6+SH[f]*.4+(Y==0)*.6))
                if f!='up' and not lid and abs(X-W/2+.5)/3.5+abs(Y-H/2+.5)/4.5<1: return cl(RD if (X<W/2)==(f!='south') else BU,2.6+SH[f]*.4)
                return cl(PL if (X//2)%2 else IV,round(2.6+SH[f]*.5))
            if e: return cl(OAK,round(.8+SH[f]*.3))
            return cl(OAK,round(2.7+SH[f]*.6+[0,.7,-.5,.3][(Y*2 if f not in('up',) else X)%4]+((X*7+Y*13)%9==0)*-.8))
        return p
    C('base','box',(-14,0,-14),(28,20,28),shell(0)); C('lid','lid',(-14,20,-14),(28,8,28),shell(1)); C('latch','lid',(-2,16,-16),(4,8,2),lambda f,x,y,w,h: cl(GO if gift else IRON,round(2.6+SH[f]*.5-(y>5)*.8+(y<2)*.6)))
    q=lambda fn:(lambda f,x,y,w,h: fn(f,x,y,w,h) if gift else None)
    C('cr1','crank',(14,9,-1),(3,2,2),q(lambda f,x,y,w,h: cl(GO,2))); C('cr2','crank',(16,9,-1),(2,8,2),q(lambda f,x,y,w,h: cl(GO,3+SH[f]*.4))); C('cr3','crank',(17,15,-1),(5,3,3),q(lambda f,x,y,w,h: cl(RD,3+SH[f]*.4)))
    # 용수철 인형: 이빨만 가득한 작은 광대
    G('pup','box',(0,6,0)); par='pup'
    for i in range(6):
        n=f'sp{i}'; y=6+i; G(n,par,(0,y,0)); G(n+'r',n,(0,y,0),(8 if i%2 else -8,0,10 if i%2 else -10)); par=n
        for j,(o,z) in enumerate((((-4,y,-4),(8,1,1)),((-4,y,3),(8,1,1)),((-4,y,-3),(1,1,6)),((3,y,-3),(1,1,6)))): C(f'{n}{j}',n+'r',o,z,lambda f,x,Y,w,h: cl(ST,round(3+((x+Y)%4==1)*1.4+SH[f]*.6)),.2,share=f'sq{j//2}')
        C(n+'u',n+'r',(-4 if i%2 else 3,y,-4 if i%4<2 else 3),(1,8,1),lambda f,x,Y,w,h: cl(ST,2.4+(Y%2)*1.4),.1,share='squ')
    G('ph','sp5',(0,12,0)); G('pj','ph',(0,15,5))
    F=["cccccccccccc","ckkcccccckkc","ckkkcccckkkc","ckRRkcckRRkc","ckkkkcckkkkc","cccccccccccc","kckckckckckc"]
    C('ph','ph',(-6,15,-6),(12,7,12),lambda f,x,y,w,h: (lit(RD[3]) if F[y][x]=='R' else K if F[y][x]=='k' else IV[4] if y==6 else PORC[4]) if f=='north' else rgb('#4a0614') if f=='down' else cl(PORC,round(3.4+SH[f]*.6)))
    C('pj','pj',(-6,11,-6),(12,4,12),lambda f,x,y,w,h: (K if x%2==0 and y==0 else IV[4] if y==0 else PORC[4]) if f=='north' else rgb('#4a0614') if f=='up' else cl(PORC,round(3.2+SH[f]*.6)))
    C('pn','ph',(-1.5,16.5,-8.5),(3,3,3),lambda f,x,y,w,h: cl(RD,3+SH[f]*.5)); C('pc','ph',(-6,21,-6),(12,3,12),lambda f,x,y,w,h: cl(RD if x<w/2 else BU,2.6+SH[f]*.5) if f!='south' else cl(BU if x<w/2 else RD,2.4),.5)
    for s in(-1,1):
        x=s*4; par='ph'; y=23; a=(0,0,-s*38)
        for j,(l,w) in enumerate(((7,6),(7,4))): n=f'ph{s+1}{j}'; G(n,par,(x,y,0),a); C(n,n,(x-w/2,y-1,-w/2),(w,l+1,w),lambda f,X,Y,W,H,s=s: cl(RD if s>0 else BU,round(2.7+SH[f]*.6)),0); par=n; y+=l; a=(0,0,-s*56)
        C(f'pb{s}',par,(x-2,y-1,-2),(4,4,4),lambda f,X,Y,W,H: cl(GO,3+SH[f]*.5),0,share='pb')
        # 하얀 장갑 두 손: 용수철 팔
        G(f'pa{s+1}','sp3',(s*3,10,0),(0,0,0)); C(f'pa{s+1}',f'pa{s+1}',(s*3-1,0,-1),(2,10,2),lambda f,X,Y,W,H: cl(ST,2+(Y%2)*2),0,share='pa'); C(f'pg{s+1}',f'pa{s+1}',(s*3-2.5,-5,-2.5),(5,6,5),lambda f,X,Y,W,H: cl(IV,round(3.8+SH[f]*.5-(Y>3 and X%2)*1.6)),0,share='pg')
    def up(ks): return merge({f'sp{i}':{P:[[t,0,e/6,0] for t,e,bx,bz in ks],R:[[t,bx/6,0,bz/6] for t,e,bx,bz in ks]} for i in range(6)})
    hid={'pup':{S:[[0,.01,.01,.01],[9,.01,.01,.01]]}}; Z0=[0,0,0,0]
    A=m.anim; A['still']=dict(length=2,tracks=hid)
    A['rattle']=dict(length=2.4,tracks=merge(hid,{'lid':{R:[Z0,[.9,0,0,0]]+[[round(1+i*.08,2),-5 if i%2 else 0,0,0] for i in range(8)]+[[1.7,0,0,0],[2.4,0,0,0]]},'box':{R:[Z0,[.9,0,0,0]]+[[round(1+i*.08,2),0,0,2.2*(-1)**i] for i in range(8)]+[[1.7,0,0,0],[2.4,0,0,0]],P:[Z0,[.9,0,0,0],[1.1,0,1.6,0],[1.25,0,0,0],[1.45,0,1.4,0],[1.6,0,0,0],[2.4,0,0,0]]}}))
    A['pop']=dict(length=2.6,tracks=merge({'pup':{S:[[0,.01,.01,.01],[.05,.7,.7,.7],[.2,1,1,1],[2.25,1,1,1],[2.4,.01,.01,.01],[2.6,.01,.01,.01]]}},up([(0,0,0,0),(.18,46,0,0),(.34,26,-14,14),(.5,40,6,-14),(.7,32,-10,10),(1,38,-20,-14),(1.4,34,-18,16),(1.8,38,-20,-12),(2.1,34,-10,0),(2.35,0,0,0),(2.6,0,0,0)]),{'lid':{R:[Z0,[.12,-128,0,0],[.3,-108,0,0],[2.3,-108,0,0],[2.5,0,0,0],[2.6,0,0,0]]},'pj':{R:[Z0,[.18,44,0,0]]+[[round(.4+i*.2,2),44 if i%2 else 14,0,0] for i in range(9)]+[[2.6,0,0,0]]},'ph':{R:[Z0,[.3,14,0,0],[1.8,18,0,0],[2.6,0,0,0]]},
      'pa2':{R:[Z0,[.18,20,0,150],[.7,60,0,70],[1.2,96,0,30],[1.6,70,0,60],[2,90,0,30],[2.3,0,0,0],[2.6,0,0,0]]},'pa0':{R:[Z0,[.18,20,0,-150],[.7,96,0,-30],[1.2,60,0,-70],[1.6,96,0,-30],[2,70,0,-60],[2.3,0,0,0],[2.6,0,0,0]]}}))
    A['idle']=A['rattle']; finish(m,k,first)
IC=dict(bomb=["......yy..",".....w..y.","...kkw....","..kkkkk...",".kkwkkkk..",".kwkkkkk..",".kkkkkkk..","..kkkkk...","...kkk....",".........."],heart=["..........",".rr...rr..","rprr.rrrr.","rrrrrrrrr.","rrrrrrrrr.",".rrrrrrr..","..rrrrr...","...rrr....","....r.....",".........."],
 chicken=["...www....","..wwwww...","..wkwkw...","..wyyyw...","..wyyyw...","..wwrww...",".wwwwwww..",".wwwwwww..","..wwwww...","..y...y..."],gift=[".rr...rr..",".r.r.r.r..","..rrrrr...","ggggrgggg.","ggggrgggg.",".rrrrrrr..",".gggrggg..",".gggrggg..",".gggrggg..",".........."])
ORDER=['bomb','heart','chicken','gift']*2
def wheel():
    m=Model('roulette',256,128,seed=5); G=m.G; C=m.C; G('root',None,(0,0,0)); CY=42; G('disk','root',(0,CY,0))
    ink=dict(y=lit(GO[4]),w=IV[5],k=K,r=RD[3],p=RD[5],g=GRN[2]); seg=[RD[2],IV[4],BU[2],GO[3]]*2
    def face(f,x,y,w,h):
        if f not in('north','south'): return None
        X=(w/2-x-.5)*(1 if f=='north' else -1); Y=h/2-y-.5; r=math.hypot(X,Y)
        if r>32: return None
        if r>29.5: return cl(GO,2+(int(math.degrees(math.atan2(Y,X))/6)%2))
        # 각도 0 = 맨 위, 앞에서 볼 때 시계 방향
        a=(math.degrees(math.atan2(-X,Y))+22.5)%360; i=int(a//45); d=a%45-22.5
        if f=='south': return cl(PL,2+i%2)
        if r<5: return GO[2]
        if min(d+22.5,22.5-d)*math.pi/180*r<.8: return K
        th=math.radians(i*45); u=-X*math.cos(th)-Y*math.sin(th); v=-X*math.sin(th)+Y*math.cos(th); ii,jj=math.floor(u+4.5),math.floor(26.5-v)
        if 0<=ii<10 and 0<=jj<10:
            c=IC[ORDER[i]][jj][ii]
            if c!='.': return ink[c]
        return seg[i]
    C('disk','disk',(-32,CY-32,-1.5),(64,64,3),face)
    for i in range(8): a=math.radians(45*i+22.5); C(f'peg{i}','disk',(-31*sn(a)-1.5,CY+31*math.cos(a)-1.5,-4.5),(3,3,3),lambda f,x,y,w,h: lit(GO[4]),0,share='peg')
    C('hub','disk',(-4,CY-4,-5),(8,8,4),lambda f,x,y,w,h: cl(GO,round(3+SH[f]*.5+(2<x<5 and 2<y<5)*1.4)))
    wd=lambda f,x,y,w,h: cl(PL,round(2.4+SH[f]*.7+((x+y*3)%7==0)*.8))
    for s in(-1,1): G(f'post{s+1}','root',(s*6,CY,5),(0,0,s*24)); C(f'post{s+1}',f'post{s+1}',(s*6-2.5,-4,3),(5,CY+6,5),wd,share='post')
    C('foot','root',(-30,0,-7),(60,5,18),lambda f,x,y,w,h: cl(GO,3) if y==0 and f!='up' else cl(RD if (x//5)%2 else IV,round(2.6+SH[f]*.6)))
    # 결과를 가리키는 바늘: 웃는 광대 손
    G('needle','root',(0,CY+40,-3)); C('needle_b','needle',(-4,CY+36,-4),(8,7,5),lambda f,x,y,w,h: cl(IV,round(3.8+SH[f]*.6-(x%3==2)*.8))); C('needle','needle',(-1.5,CY+28,-4),(3,8,4),lambda f,x,y,w,h: cl(IV,round(3.9+SH[f]*.6))); C('needle_c','needle',(-5,CY+42,-4.5),(10,4,6),lambda f,x,y,w,h: cl(RD if x%4<2 else IV,2.6+SH[f]*.6))
    C('bar','root',(-1.5,CY,3),(3,CY,2),wd)
    m.anim=dict(idle=dict(length=1,tracks={})); m.save(OUT)
def bomb():
    m=Model('bomb',64,64,seed=5); m.G('root',None,(0,0,0)); m.G('b','root',(0,6,0)); BK=ramp('08080c 16161e 282834 44445a 8888a8')
    q=lambda f,x,y,w,h: BK[4] if (x,y) in((2,2),(3,2),(2,3)) else (lit(rgb('#fff6c0')) if False else None) or cl(BK,round(2+SH[f]*.5-(y>h-3)*.8))
    def fc(f,x,y,w,h):
        g=["........",".r....r.","..r..r..","........",".rrrrrr.",".r.rr.r.","..rrrr..","........"]
        return lit(RD[3]) if f=='north' and w==8 and g[y][x]=='r' else q(f,x,y,w,h)
    m.C('a','b',(-4,2,-6),(8,8,12),fc); m.C('b','b',(-6,2,-4),(12,8,8),q); m.C('c','b',(-4,0,-4),(8,12,8),q); m.C('d','b',(-2,12,-2),(4,2,4),lambda f,x,y,w,h: IRON[1]); m.G('fz','b',(0,14,0),(0,0,-24)); m.C('e','fz',(-.5,13,-.5),(1,5,1),lambda f,x,y,w,h: OAK[4]); m.C('f','fz',(-1.5,17,-1.5),(3,3,3),lambda f,x,y,w,h: lit(GO[4] if (x+y)%2 else rgb('#ff9c34')))
    m.anim=dict(idle=dict(length=1,tracks={})); m.save(OUT)
def gift():
    m=Model('gift',128,64,seed=5); m.G('root',None,(0,0,0)); m.G('b','root',(0,0,0)); m.G('l','root',(0,12,0))
    rb=lambda f,x,y,w,h: cl(GO,round(3+SH[f]*.5)) if abs(x+.5-w/2)<2 or f in('up',) and abs(y+.5-h/2)<2 else cl(GRN,round(1.6+SH[f]*.4+((x+y)%6==0)*1.4))
    m.C('b','b',(-8,0,-8),(16,12,16),rb); m.C('l','l',(-9,12,-9),(18,4,18),rb)
    for s in(-1,1): m.G(f'r{s}','l',(0,16,0),(0,0,s*38)); m.C(f'r{s}',f'r{s}',(-2 if s<0 else -2,16,-1.5),(4,8,3),lambda f,x,y,w,h: None if f in('north','south') and x in(1,2) and 1<y<6 else cl(GO,3+SH[f]*.5),share='bow')
    m.anim=dict(idle=dict(length=1,tracks={}),open=dict(length=1,tracks=dict(l={P:[[0,0,0,0],[.25,0,10,0],[.6,14,4,4],[1,18,-12,6]],R:[[0,0,0,0],[.25,0,0,-30],[1,0,0,-176]]}))); m.save(OUT)
def chicken():
    m=Model('chicken',64,32,seed=5); W=lambda f,x,y,w,h: cl(IV,round(4.2+SH[f]*.6-((x*3+y*5)%7==0)*.8)); Y=lambda f,x,y,w,h: cl(GO,2.6)
    m.G('root',None,(0,0,0)); m.G('body','root',(0,8,0)); m.G('head','body',(0,10,-4)); m.C('body','body',(-3,5,-4),(6,6,8),W); m.C('head','head',(-2,10,-6),(4,6,3),lambda f,x,y,w,h: K if f in('east','west') and (x,y)==(1,1) or f=='north' and y==1 and x in(0,3) else W(f,x,y,w,h))
    m.C('beak','head',(-2,12,-8),(4,2,2),Y); m.C('wat','head',(-1,10,-7),(2,2,2),lambda f,x,y,w,h: RD[2])
    for s,n in((1,'right'),(-1,'left')): m.G(n+'_wing','body',(s*3,11,0)); m.C(n+'_wing',n+'_wing',(3 if s>0 else -4,6,-3),(1,5,6),W,share='w'); m.G(n+'_leg','root',(s*1.5,5,0)); m.C(n+'_leg',n+'_leg',(s*1.5-.5,0,-.5),(1,5,1),Y,share='l'); m.C(n+'_ft',n+'_leg',(s*1.5-1.5,0,-2.5),(3,1,3),Y,-.2,share='ft')
    L=.4; m.anim=dict(idle=dict(length=L,tracks=dict(right_leg={R:wv(L,lambda u:(40*sn(u),0,0))},left_leg={R:wv(L,lambda u:(-40*sn(u),0,0))},right_wing={R:wv(L,lambda u:(0,0,45+40*sn(2*u)),16)},left_wing={R:wv(L,lambda u:(0,0,-45-40*sn(2*u)),16)},head={P:wv(L,lambda u:(0,0,-.8*sn(2*u)))}))); m.save(OUT)
def person(zombie=False):
    """비교용 사람. 검, 활, 방패 없이 맨손으로도 쓴다"""
    m=Model('zombie' if zombie else 'person',64,64,seed=3); SKN=ramp('8a5a3c b07a54 cc9670 e0b08a'); BL=ramp('14503c 1c7454 2c9c70 5cc498'); NV=ramp('2c2620 443a30 5c5044 7a6c5c'); BRN=ramp('2a160c 442612 5e381c 7a4c28')
    if zombie: SKN=ramp('26401e 3c6030 568244 74a05c'); BL=ramp('123c4c 1c5a6c 2c7c8c 4ca4ac'); NV=ramp('201c44 302c68 443e88 5c56a4'); BRN=SKN
    m.G('root',None,(0,0,0)); m.G('body','root',(0,12,0)); m.G('head','body',(0,24,0))
    face=["hhhhhhhh","hhhhhhhh","hssssssh","ssssssss","swbssbws","sssddsss","ssdmmdss","ssssssss"]
    m.C('head','head',(-4,24,-4),(8,8,8),m.on(lambda f,x,y,w,h: cl(BRN,1.6+m.n(.3)*.6) if f in('up','south') or f in('east','west') and y<4 else cl(SKN,2.4),'north',face,dict(h=BRN[2],s=SKN[3],d=SKN[1],w=K if zombie else rgb('#ffffff'),b=K if zombie else rgb('#3a5ac0'),m=SKN[0] if zombie else rgb('#8c4434'))))
    m.C('torso','body',(-4,12,-2),(8,12,4),m.cloth(BL,1.8,fold=.6))
    for s,n in((1,'right'),(-1,'left')):
        m.G(n+'_arm','body',(s*6,22,0)); m.C(n+'_arm',n+'_arm',(4 if s>0 else -8,12,-2),(4,12,4),lambda f,x,y,w,h: cl(BL,2) if y<4 and f!='down' else cl(SKN,2.4),share='arm'); m.G(n+'_leg','root',(s*2,12,0)); m.C(n+'_leg',n+'_leg',(0 if s>0 else -4,0,-2),(4,12,4),lambda f,x,y,w,h: rgb('#3a3430') if y>8 or f=='down' else cl(NV,1.8+(x%2)*.4),share='leg')
    m.G('sword','right_arm',(6,13,0),(-80,0,0)); DI=ramp('4c5460 8c98a4 c4ccd4 f4f8fc')
    m.C('sw1','sword',(5.5,12,-.5),(1,4,1),lambda f,x,y,w,h: OAK[2]); m.C('sw2','sword',(4,16,-.5),(4,1,1),lambda f,x,y,w,h: DI[0]); m.C('sw3','sword',(5,17,-.5),(2,12,1),lambda f,x,y,w,h: DI[3 if x else 2] if y or x else None)
    m.G('bow','left_arm',(-6,12,-1)); 
    for i,(y,z,h_) in enumerate(((9,-3,7),(15,-2,4),(6,-2,4),(18,0,3),(4,0,3))): m.C(f'bw{i}','bow',(-6.5,y-.5,z),(1,h_,1),lambda f,x,y_,w,h: OAK[3])
    m.C('bws','bow',(-6.5,5,1),(1,15,0),lambda f,x,y,w,h: IV[4])
    w=lambda L,fn,n=8:{R:wv(L,fn,n)}; kf=lambda *ks:[list(k) for k in ks]
    run=lambda L,a:dict(right_leg=w(L,lambda u:(a*sn(u),0,0)),left_leg=w(L,lambda u:(-a*sn(u),0,0)))
    m.anim=dict(idle=dict(length=3,tracks=dict(right_arm=w(3,lambda u:(8+2*sn(u),0,3)),left_arm=w(3,lambda u:(-2*sn(u),0,-3)),head=w(3,lambda u:(0,6*sn(u),0)))),
      walk=dict(length=.7,tracks=dict(run(.7,40),right_arm=w(.7,lambda u:(-36*sn(u)+10,0,0)),left_arm=w(.7,lambda u:(36*sn(u),0,0)))),
      # 공포: 두 팔을 번쩍 들고 몸이 멋대로 달아난다
      flee=dict(length=.45,tracks=dict(run(.45,56),right_arm=w(.45,lambda u:(168+16*sn(2*u),0,14)),left_arm=w(.45,lambda u:(168-16*sn(2*u),0,-14)),body=w(.45,lambda u:(-8,0,5*sn(u))),head=w(.45,lambda u:(16,12*sn(u),0)))),
      hit=dict(length=.6,tracks=dict(right_arm={R:kf((0,30,0,0),(.2,150,0,10),(.34,46,-24,0),(.6,30,0,0))},body={R:kf((0,0,0,0),(.2,0,-14,0),(.34,-6,16,0),(.6,0,0,0))})),
      shoot=dict(length=1.6,tracks=dict(left_arm={R:kf((0,90,0,0),(1.6,90,0,0))},right_arm={R:kf((0,84,-34,0),(.9,88,-20,0),(1.02,88,-20,0),(1.06,70,-34,0),(1.6,84,-34,0))},body={R:kf((0,0,0,0),(1.6,0,0,0))})),
      hurt=dict(length=.5,tracks=dict(body={R:kf((0,0,0,0),(.1,22,0,8),(.5,0,0,0))},right_arm={R:kf((0,10,0,0),(.1,-20,0,40),(.5,10,0,0))},left_arm={R:kf((0,0,0,0),(.1,-20,0,-40),(.5,0,0,0))})),
      reach=dict(length=1,tracks=dict(right_arm=w(1,lambda u:(70+4*sn(u),0,0)),left_arm=w(1,lambda u:(70-4*sn(u),0,0)),body=w(1,lambda u:(-14,0,0)))),
      cheer=dict(length=.6,tracks=dict(right_arm=w(.6,lambda u:(170,0,14+10*sn(u))),left_arm=w(.6,lambda u:(170,0,-14+10*sn(u))),root={P:wv(.6,lambda u:(0,3*abs(sn(u/2)),0))})))
    m.save(OUT)
def tent():
    """안쪽 지름 24칸의 줄무늬 천막. [x, y, z, 종류]. 입구는 -Z쪽"""
    B={}; col=lambda x,z: 'red' if int(((math.degrees(math.atan2(x,z))+360+11.25)%360)//22.5)%2 else 'white'
    RNG=range(-16,17)
    for x in RNG:
        for z in RNG:
            r=math.hypot(x,z)
            if r<12.5: B[x,-1,z]='sand' if r<8.6 else 'path'
            if 8.6<=r<9.5 and not(abs(x)<2 and z<0): B[x,0,z]='curb'
            if 12.5<=r<13.5:
                for y in range(-1,7): B[x,y,z]='door' if abs(x)<=1 and z<0 and 0<=y<4 else ('gold' if abs(x)<=2 and z<0 and 0<=y<=4 else col(x,z))
            if 13.5<=r<14.5 and col(x,z)=='red' or 13.5<=r<14.3: B[x,6,z]='gold'
            if 13.5<=r<14.5 and col(x,z)=='white': B[x,5,z]='gold'
            for k in range(10):
                o=14.2-1.45*k; i=o-2.1
                if i<=r<o: B[x,7+k,z]=col(x,z)
    for y in range(16,20): B[0,y,0]='gold'
    for y,xs in((19,(1,2,3)),(18,(1,2,3)),(17,(1,2))):
        for x in xs: B[x,y,0]='blue' if y==18 else 'red'
    # 관객석: 나무 계단과 호박 관객
    for x in RNG:
        for z in RNG:
            r=math.hypot(x,z)
            if 11.2<=r<12.5 and not(abs(x)<3 and z<0):
                B[x,0,z]='plank'
                if (x*3+z*5)%3==0: B[x,1,z]='pumpkin'
    json.dump([[*k,v] for k,v in sorted(B.items())],open(f'{OUT}/tent.json','w'),separators=(',',':')); print('tent',len(B),'blocks')
if __name__=='__main__':
    for i,k in enumerate(POTIONS): potion(k,i==0)
    for i,k in enumerate(SUIT): card(k,i==0)
    trick('chest',True); trick('gift',False); wheel(); bomb(); gift(); chicken(); person(); person(True); tent()
