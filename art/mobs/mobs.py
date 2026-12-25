"""특수 좀비 6종 + 해골 말. 실행: python3 mobs.py <결과 폴더>"""
import math,sys,os
from boxkit import *
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'; os.makedirs(OUT,exist_ok=True)
R='rotation';P='position';S='scale'
def hold(*k): return [list(x) for x in k]
def wave(L,a,b=(0,0,0)): return [[0,*b],[L/2,*a],[L,*b]]

def face(eye,mouth='teeth'):
    """8x8 좀비 얼굴. 투구나 두건 그림자 때문에 위쪽이 어둡다"""
    pal=dict(a=SKIN[0],b=SKIN[1],c=SKIN[2],d=SKIN[3],k=BONE[0],y=lit(eye[2]),w=lit(eye[3]),t=BONE[4],u=BONE[3])
    return ["aaaaaaaa","abbbbbba","bccbbccb","bkkcckkb","bywccwyb","ccdbbdcc"]+(["cktktktc","bctutucb"] if mouth=='teeth' else ["ckcccckc","bckkkkcb"]),pal
def biped(m,rarm,larm,lean=0,leg=None,boot=None,sleeve=None,head=(4,0,0),eye=None,mouth='teeth',armskin=2.6):
    """몸통, 머리, 팔, 다리 뼈대. 머리와 팔은 몸통을 따라 움직인다"""
    m.G('root',None,(0,0,0)); m.G('body','root',(0,12,0),(lean,0,0)); m.G('head','body',(0,24,0),head)
    m.G('right_arm','body',(6,22,0),rarm); m.G('left_arm','body',(-6,22,0),larm)
    rows,pal=face(eye,mouth); skin=m.plain(SKIN,1.8,.4)
    m.C('head','head',(-4,24,-4),(8,8,8),m.on(skin,'north',rows,pal))
    for s,x in(('right',4),('left',-8)):
        m.C(s+'_arm',s+'_arm',(x,12,-2),(4,12,4),m.plain(SKIN,armskin,.5))
        if sleeve: m.C(s+'_sleeve',s+'_arm',(x,16,-2),(4,8,4),sleeve,.4)
    if leg:
        for s,x in(('right',0),('left',-4)):
            m.G(s+'_leg','root',(x+2,12,0)); m.C(s+'_leg',s+'_leg',(x,0,-2),(4,12,4),leg)
            if boot: m.C(s+'_boot',s+'_leg',(x,0,-2),(4,5,4),boot,.35)
def robe(m,front,back,side,w=10,parent='root',drop=11):
    """허리에서 갈라진 치마 네 장: 걸을 때 다리를 따라 벌어진다"""
    h=w/2;y=12-drop
    for k,o,s,piv,r,p in[('skirt_front',(-h,y,-3),(w,drop,1),(0,12,-2.5),(5,0,0),front),('skirt_back',(-h,y,2),(w,drop,1),(0,12,2.5),(-5,0,0),back),
        ('skirt_right',(h-1,y,-3),(1,drop,6),(h-.5,12,0),(0,0,5),side),('skirt_left',(-h,y,-3),(1,drop,6),(-h+.5,12,0),(0,0,-5),side)]: m.G(k,parent,piv,r); m.C(k,k,o,s,p)
def shell(rp,base,trim,m,nose=False):
    """앞이 뚫린 투구나 두건 (10칸 너비)"""
    def p(f,x,y,w,h):
        if f=='down': return None
        if f=='north':
            if 1<=x<=w-2 and y>=2 and not(nose and x in(w//2-1,w//2) and y<6): return None
            if nose and x in(0,w-1) and y>1: return cl(STEEL,4-(y>6))
            if y==1 or (x in(0,w-1) and y>1) or (nose and y>1): return cl(trim,2+(x+y)%3/2)
            return cl(rp,base+1)
        front=x==(w-1 if f=='east' else 0) and f in('east','west')
        if front and y>0: return cl(trim,1+(y%3>0))
        return cl(rp,base+SH[f]*.8+(1 if y==0 else 0)-1.4*y/h+(.6 if x==w//2 else 0)+m.n(.12)*.6)
    return p
LEGWALK=lambda L,a:{'right_leg':{R:[[0,a,0,0],[L/2,-a,0,0],[L,a,0,0]]},'left_leg':{R:[[0,-a,0,0],[L/2,a,0,0],[L,-a,0,0]]}}
def skirtwalk(L,a,k=2): 
    f=lambda s:[[0,s*a,0,0],[L/4,s*k,0,0],[L/2,s*a,0,0],[3*L/4,s*k,0,0],[L,s*a,0,0]]
    return {'skirt_front':{R:f(1)},'skirt_back':{R:f(-1)}}
def bob(L,h=.6,roll=1.5): return {'root':{P:[[0,0,-h,0],[L/4,0,0,0],[L/2,0,-h,0],[3*L/4,0,0,0],[L,0,-h,0]],R:[[0,0,0,roll],[L/2,0,0,-roll],[L,0,0,roll]]}}

def skill(m,name,src,t0,L):
    a=m.anim.pop(src); m.anim[name+'_ready']=make_ready(a,t0,L); m.anim[name]=a; m.skills=getattr(m,'skills',{}); m.skills[name]=t0

# ============================================================ 힐러
def healer():
    m=Model('healer');W=ramp('57506a 8b8596 bdb7b6 ddd7ca f3eedf ffffff');GR=ramp('1d6b3a 3fbf5f 9bf58a efffd9');T=ramp('0e2f22 17493a 216650 338a68 5cb58a')
    PK=ramp('8d1f55 e23b86 ff6fae ffd3e6')
    robe_=m.cloth(W,3.6,fold=.8,trim=GOLD)
    biped(m,(62,-4,5),(78,16,0),sleeve=m.cloth(W,3.8,fold=.7,seed=6),leg=m.plain(T,1.6,.4),eye=GR,mouth='smile',armskin=3)
    stole=["gddg","gddg","gddg","gyyg","yyyy","gyyg","gddg","gddg","gddg","gddg","gddg","gddg"];sp=dict(g=GOLD[2],d=T[2],y=lit(GR[2]))
    m.C('torso','body',(-4,12,-2),(8,12,4),m.on(m.cloth(W,3.6,fold=.8),'north',stole,sp,2),.3)
    m.C('collar','body',(-5,21,-3),(10,3,6),m.cloth(T,3,trim=GOLD),.3)
    m.C('belt','body',(-4,11,-2),(8,2,4),m.plain(GOLD,1.8,.2),.7)
    fr=["gddddg"]*3+["gdyydg","gyyyyg","gdyydg"]+["gddddg"]*4+["gggggg"]
    robe(m,m.on(robe_,'north',fr,sp,2),robe_,robe_)
    # 높은 사제 모자와 뒤로 늘어진 천
    m.G('hat','head',(0,31,0))
    m.C('hat_band','hat',(-4,30,-4),(8,2,8),m.plain(GOLD,2,.2),.8)
    plus=["..yy..","yyyyyy","yyyyyy","..yy.."]
    m.C('hat_low','hat',(-4,32,-4),(8,5,8),m.on(m.cloth(W,4,fold=.4),'north',plus,dict(y=lit(GR[2])),1,0),.5)
    m.C('hat_mid','hat',(-3,37,-3),(6,3,6),m.cloth(W,4.2,fold=.4),.4); m.C('hat_top','hat',(-1.5,40,-1.5),(3,2,3),m.plain(GOLD,2.4,.2),.2)
    m.G('veil','head',(0,31,4.5),(-6,0,0)); m.C('veil','veil',(-5,21,4.5),(10,10,1),m.cloth(W,3.6,trim=GOLD,seed=3))
    # 머리 뒤 후광
    m.G('halo','head',(0,33,7)); hl=lambda f,x,y,w,h:lit(cl(ramp('e8a92c ffd95a fff2b0'),1+(y==0)-(y==h-1 and h>1)+(f=='up')*.6))
    for i,(x,y,w,h) in enumerate([(-5,42,10,2),(-5,22,10,2),(-11,28,2,10),(9,28,2,10),(-8,40,3,2),(5,40,3,2),(-8,24,3,2),(5,24,3,2),(-10,38,2,2),(8,38,2,2),(-10,26,2,2),(8,26,2,2)]):
        m.C('halo%d'%i,'halo',(x,y,6.5),(w,h,1),hl,share='halo')
    # 약병을 담은 등짐
    m.G('pack','body',(0,14,3)); m.C('pack','pack',(-4,12,2.5),(8,7,5),m.on(m.bar(WOOD,2.2,4),'south',["gggggggg","........","...gg...","...gg..."],dict(g=GOLD[2])))
    for i,(x,rp) in enumerate(((-3.5,PK),(-1,GR),(1.5,PK))):
        m.C('bottle%d'%i,'pack',(x,19,4),(2,3,2),(lambda rp:lambda f,x,y,w,h: lit(cl(rp,1+(x==0)+(y==0))))(rp)); m.C('cork%d'%i,'pack',(x+.5,22,4.5),(1,1,1),m.plain(WOOD,3,0),share='cork')
    # 오른손: 초록 불이 든 향로
    m.G('censer','right_arm',(6,12.5,0),(-62,0,-5)); ch=lambda f,x,y,w,h:cl(GOLD,1+(y%2)*1.4)
    m.C('chain','censer',(5.5,6,-.5),(1,7,1),ch); m.C('lamp_top','censer',(4.5,5,-1.5),(3,1,3),m.plain(GOLD,2,.1),.2)
    win=lambda f,x,y,w,h: cl(GOLD,1.6+SH[f]*.5) if f in('up','down') or x in(0,w-1) else lit(cl(GR,3 if 0<y<h-1 and x==2 else 2))
    m.C('lamp','censer',(3.5,1,-2.5),(5,4,5),win); m.C('lamp_foot','censer',(4.5,0,-1.5),(3,1,3),m.plain(GOLD,1.6,.1),.2)
    # 왼손: 떠 있는 치유 십자
    m.G('plus','left_arm',(-6,5,-1),(-78,0,0)); g=lambda f,x,y,w,h: lit(cl(GR,3 if f in('north','south') and (0<x<w-1 and 0<y<h-1 or w==2 and y in(2,3)) else 2 if f!='down' else 1))
    m.C('plus_v','plus',(-7,2,-2),(2,6,2),g); m.C('plus_r','plus',(-5,4,-2),(2,2,2),g,share='pl'); m.C('plus_l','plus',(-9,4,-2),(2,2,2),g,share='pl')
    m.G('motes','left_arm',(-6,5,-1),(-78,0,0))
    for i,(a,b,c) in enumerate([(4,1,0),(-4,-2,2),(0,4,-4),(1,-4,3)]): m.C('mote%d'%i,'motes',(-6.5+a,4.5+b,-1.5+c),(1,1,1),lambda f,x,y,w,h:lit(GR[2]),share='mote')
    spin=lambda L,n:{R:[[0,0,0,0],[L,0,360*n,0]]}
    m.anim=dict(idle=dict(length=3,tracks={'body':{R:wave(3,(1.5,0,0))},'head':{R:wave(3,(3,-3,0))},'left_arm':{R:wave(3,(5,0,0))},'plus':{R:[[0,0,0,0],[3,0,360,0]],P:wave(3,(0,1,0))},'motes':spin(3,-1),'censer':{R:[[0,0,0,-7],[1.5,0,0,7],[3,0,0,-7]]},'halo':{P:wave(3,(0,.6,0))},'veil':{R:wave(3,(-4,0,0))}}),
      walk=dict(length=1.2,tracks={**LEGWALK(1.2,22),**skirtwalk(1.2,16),**bob(1.2),'censer':{R:[[0,18,0,0],[.6,-18,0,0],[1.2,18,0,0]]},'veil':{R:[[0,-10,0,0],[.6,-16,0,0],[1.2,-10,0,0]]},'plus':spin(1.2,1),'motes':spin(1.2,-1)}),
      act=dict(length=2.8,tracks={'left_arm':{R:hold((0,0,0,0),(.7,70,-10,0),(1.9,75,-10,0),(2.8,0,0,0))},'right_arm':{R:hold((0,0,0,0),(.7,65,0,10),(1.9,70,0,10),(2.8,0,0,0))},'censer':{R:hold((0,0,0,0),(.7,-65,0,-10),(1.9,-70,0,-10),(2.8,0,0,0))},
        'head':{R:hold((0,0,0,0),(.7,14,0,0),(1.9,16,0,0),(2.8,0,0,0))},'plus':{R:hold((0,0,0,0),(.7,-70,180,0),(1.9,-75,540,0),(2.8,0,720,0)),S:hold((0,1,1,1),(.7,1.4,1.4,1.4),(1.3,2.6,2.6,2.6),(1.9,2.2,2.2,2.2),(2.8,1,1,1))},
        'motes':{R:hold((0,0,0,0),(2.8,0,-1080,0)),S:hold((0,1,1,1),(1.3,2.4,2.4,2.4),(1.9,2.6,2.6,2.6),(2.8,1,1,1))},'halo':{S:hold((0,1,1,1),(1.3,1.25,1.25,1),(1.9,1.2,1.2,1),(2.8,1,1,1))}}))
    skill(m,'heal','act',.7,2)
    m.save(OUT)

# ============================================================ 살인자
def killer():
    m=Model('killer');BU=ramp('2e2216 5c4729 8a6d42 b08f5c cdb07c');AP=ramp('3d2f2a 6b5a4a 97836a b9a685 d6c7a6');BL=ramp('3d060d 7d101b b81f2c');EY=ramp('7d101b e8384f ff5a5a ffd0c0')
    biped(m,(38,-4,8),(18,0,-10),lean=-9,leg=m.cloth(LEATHER,2,fold=.7),boot=m.plate(LEATHER,1.6,rivet=False),head=(12,0,0),eye=EY,armskin=2.8)
    m.r.seed(3)
    # 삼베 자루 가면: 한쪽 눈만 빛난다
    sack=["bbabbbab","babbabbb","bkkkbbbb","bkekbkbk","bkkkbbkb","bbbbbkbk","kskskssk","bbabbabb"]
    m.C('sack','head',(-4,24,-4),(8,8,8),m.on(m.cloth(BU,2.6,fold=.8),'north',sack,dict(a=BU[1],b=BU[3],k=BONE[0],e=lit(EY[2]),s=BONE[3])),.6)
    m.C('rope','head',(-5,23,-5),(10,1,10),m.bar(WOOD,2.6,3),.1); m.G('knot','head',(0,32,0),(0,0,14)); m.C('knot','knot',(-2,32.5,-2),(4,2,4),m.cloth(BU,3)); m.C('knot_top','knot',(-2.5,34.5,-2.5),(5,2,5),m.cloth(BU,3.4,rag=1),0)
    m.C('torso','body',(-4,12,-2),(8,11,4),m.cloth(LEATHER,2.8,fold=.6),.7); m.C('belly','body',(-5,12,-4),(10,7,6),m.cloth(LEATHER,2.6,fold=.5),.1)
    splat=["..........","...rr.....","..rrqr....","...rr..r..",".....r.rr.","....rr.q..",".rr....r..","..r.......","..q.......",".........."]
    apron=m.plain(AP,3,.35); ap=m.on(apron,'north',splat,dict(r=BL[2],q=BL[1]),0,0)
    m.C('bib','body',(-3,18,-4),(6,5,1),m.on(apron,'north',["......",".rr...","rrqr..",".r..r.","....q."],dict(r=BL[2],q=BL[1])),.25)
    m.C('apron_belly','body',(-5,12,-5),(10,7,1),ap,.15)
    m.G('apron','body',(0,12,-4.5),(8,0,0)); m.C('apron','apron',(-5,3,-5),(10,9,1),m.on(m.cloth(AP,3,rag=2,fold=.6),'north',splat[1:],dict(r=BL[2],q=BL[1])))
    m.C('belt','body',(-5,11,-4),(10,2,6),m.on(m.plain(LEATHER,1.6,.2),'north',["....gg....","....gg...."],dict(g=GOLD[2])),.45)
    for s,x in(('right',4),('left',-8)):
        m.C(s+'_strap',s+'_arm',(x,20,-2),(4,4,4),m.cloth(LEATHER,3,rag=1),.45); m.C(s+'_glove',s+'_arm',(x,12,-2),(4,5,4),m.plate(LEATHER,2.6,rivet=False),.35)
    # 허리의 작은 칼 두 자루
    for i,z in enumerate((-2.5,.5)):
        m.C('knife%d'%i,'body',(-6.6,6,z),(1,5,2),m.plate(STEEL,4,rivet=False),share='kn'); m.C('hilt%d'%i,'body',(-6.6,11,z+.5),(1,3,1),m.plain(WOOD,2.6,.2),.1,share='kh')
    # 커다란 식칼
    m.G('cleaver','right_arm',(6,13,0),(-14,0,-8))
    m.C('handle','cleaver',(5.5,12,-6),(1,2,9),m.bar(WOOD,2.4,3),.2); m.C('pommel','cleaver',(5,11.5,3),(2,3,1),m.plain(GOLD,1.6,.1))
    def blade(f,x,y,w,h):
        if f in('up','down'): return cl(STEEL,4 if f=='up' else 5)
        if f in('north','south'): return STEEL[4]
        X=x if f=='east' else w-1-x   # 0 = 손잡이 쪽
        X=w-1-x if f=='west' else x
        fr=X if f=='east' else X      # east 면의 왼쪽은 뒤(손잡이)
        if fr in(w-3,w-4) and y in(1,2): return None
        if y>=h-2: return BL[2] if (x*7+y)%5<2 else STEEL[5]
        if y==h-3: return BL[1] if (x*5)%7<3 else STEEL[4]
        return cl(STEEL,3+(y==0)+m.n(.15))
    m.C('blade','cleaver',(5.5,8,-19),(1,8,13),blade)
    # 왼손 갈고리
    m.G('hook','left_arm',(-6,12.5,0),(-18,0,10)); m.C('hook_chain','hook',(-6.5,6,-.5),(1,7,1),lambda f,x,y,w,h:cl(STEEL,2+(y%2)*2))
    st=m.plain(STEEL,3.6,.2); m.C('hook_v','hook',(-6.5,1,.5),(1,5,1),st,.1); m.C('hook_b','hook',(-6.5,0,-3.5),(1,1,5),st,.1); m.C('hook_t','hook',(-6.5,1,-3.5),(1,3,1),lambda f,x,y,w,h:BL[2] if y==0 else STEEL[5],.1)
    m.anim=dict(idle=dict(length=2.6,tracks={'body':{R:wave(2.6,(-3,0,0))},'head':{R:hold((0,0,0,0),(.8,0,0,9),(1.6,3,0,9),(2.6,0,0,0))},'right_arm':{R:wave(2.6,(5,0,2))},'hook':{R:[[0,8,0,0],[1.3,-8,0,0],[2.6,8,0,0]]}}),
      walk=dict(length=1,tracks={**LEGWALK(1,30),**bob(1,.8,3),'apron':{R:[[0,24,0,0],[.25,4,0,0],[.5,24,0,0],[.75,4,0,0],[1,24,0,0]]},'left_arm':{R:[[0,22,0,0],[.5,-22,0,0],[1,22,0,0]]},'right_arm':{R:[[0,-10,0,0],[.5,10,0,0],[1,-10,0,0]]},'hook':{R:[[0,-20,0,0],[.5,20,0,0],[1,-20,0,0]]}}),
      act=dict(length=1.8,tracks={'right_arm':{R:hold((0,0,0,0),(.55,130,0,0),(.8,135,0,0),(.95,10,0,0),(1.3,4,0,0),(1.8,0,0,0))},'body':{R:hold((0,0,0,0),(.55,14,-18,0),(.8,16,-20,0),(.95,-20,14,0),(1.3,-20,14,0),(1.8,0,0,0))},'left_arm':{R:hold((0,0,0,0),(.55,40,0,-10),(.95,-30,0,-10),(1.8,0,0,0))},
        'root':{P:hold((0,0,0,0),(.8,0,0,2),(.95,0,-1,-4),(1.3,0,-1,-4),(1.8,0,0,0))},'right_leg':{R:hold((0,0,0,0),(.95,-24,0,0),(1.3,-24,0,0),(1.8,0,0,0))},'left_leg':{R:hold((0,0,0,0),(.95,26,0,0),(1.3,26,0,0),(1.8,0,0,0))},'apron':{R:hold((0,0,0,0),(.95,50,0,0),(1.3,50,0,0),(1.8,0,0,0))}}))
    m.anim['offering']=dict(length=2.2,tracks={'left_arm':{R:hold((0,0,0,0),(.5,150,0,-6),(.9,155,0,-6),(1.05,50,0,-4),(1.7,46,0,-4),(2.2,0,0,0))},'hook':{R:hold((0,0,0,0),(.5,-150,0,0),(.9,-150,0,0),(1.05,-40,0,0),(1.7,-40,0,0),(2.2,0,0,0))},'body':{R:hold((0,0,0,0),(.5,14,10,0),(.9,16,10,0),(1.05,-12,-10,0),(1.7,-10,-8,0),(2.2,0,0,0))},'head':{R:hold((0,0,0,0),(.5,12,0,0),(.9,14,0,0),(1.05,4,0,0),(2.2,0,0,0))}})
    skill(m,'slash','act',.8,.8); skill(m,'offering','offering',.9,1)
    m.save(OUT)

# ============================================================ 지휘관
def commander():
    m=Model('commander',128,160);EY=ramp('7d101b e8384f ff7a4a ffe0a0')
    pl=m.plate(STEEL,2.6,GOLD)
    biped(m,(28,0,10),(20,0,-22),leg=m.plate(STEEL,2,rivet=False),boot=m.plate(STEEL,2.6,GOLD),eye=EY)
    emblem=["g......g","gg.gg.gg",".gggggg.",".gkggkg.",".gggggg.","..gkkg..","...gg..."];ep=dict(g=GOLD[3],k=RED[0])
    m.C('torso','body',(-4,12,-2),(8,12,4),m.on(pl,'north',emblem,dict(g=GOLD[2],k=STEEL[0]),0,2),.7)
    m.C('gorget','body',(-4,22,-3),(8,3,6),m.plate(STEEL,3,GOLD,False),.5); m.C('belt','body',(-4,11,-2),(8,2,4),m.on(m.plain(LEATHER,1.8,.2),'north',["...gg...","...gg..."],dict(g=GOLD[3])),.95)
    red=m.cloth(RED,2.6,trim=GOLD); robe(m,m.on(red,'north',["gggggggggg"[:10]]+["....gg...."]*2+["..gg..gg.."],dict(g=GOLD[2])),red,m.plate(STEEL,2.4,GOLD),drop=9)
    # 뿔 투구
    m.C('helmet','head',(-5,24,-5),(10,9,10),shell(STEEL,3,GOLD,m,True)); m.C('ridge','head',(-1,33,-5),(2,1,10),m.plain(GOLD,2,.2),.1)
    horn=lambda b:lambda f,x,y,w,h:cl(BONE,b+SH[f]*.4+m.n(.25)*.5)
    for s,q in(('right',1),('left',-1)):
        X=lambda a,w:a if q==1 else -a-w
        m.G('horn_'+s,'head',(q*5,30,-1),(0,0,q*8)); m.C('horn_a_'+s,'horn_'+s,(X(4.5,5),28.5,-2.5),(5,3,3),horn(2.4),share='ha'); m.C('horn_ring_'+s,'horn_'+s,(X(5,1),28.5,-2.5),(1,3,3),m.plain(GOLD,2.4,.1),.3,share='hr')
        m.G('horn2_'+s,'horn_'+s,(q*9,30,-1),(-10,0,q*-14)); m.C('horn_b_'+s,'horn2_'+s,(X(8,2),30,-2),(2,6,2),horn(3.2),.2,share='hb')
        m.G('horn3_'+s,'horn2_'+s,(q*9,36,-1),(-14,0,q*20)); m.C('horn_c_'+s,'horn3_'+s,(X(8.5,1),35.5,-1.5),(1,4,1),horn(4),.2,share='hc')
        x=4 if q==1 else -8
        m.C('pauldron_'+s,s+'_arm',(x-1,20,-3),(6,5,6),m.plate(STEEL,3.2,GOLD),.2); m.C('pauldron2_'+s,s+'_arm',(x-.5,17,-2.5),(5,3,5),m.plate(STEEL,2.6,GOLD,False),.1)
        m.C('spike_'+s,s+'_arm',(x+1.5,25,-.5),(1,3,1),m.plain(GOLD,2.4,.1),.2,share='sp'); m.C('gauntlet_'+s,s+'_arm',(x,12,-2),(4,5,4),m.plate(STEEL,3,GOLD,False),.45)
    # 망토와 등에 멘 깃발
    m.G('cape','body',(0,23,3.5),(-8,0,0)); m.C('cape','cape',(-6,4,3.5),(12,19,1),m.cloth(RED,2.2,rag=2,trim=GOLD,seed=5))
    m.G('banner','body',(0,16,5.5),(-5,0,0)); m.C('pole','banner',(-.5,12,5),(1,41,1),m.bar(WOOD,2.4),.25); m.C('pole_tip','banner',(-1,53,4.5),(2,3,2),m.plain(GOLD,2.4,.1)); m.C('pole_tip2','banner',(-.5,56,5),(1,2,1),m.plain(GOLD,3,.1))
    m.C('crossbar','banner',(-7.5,50,4),(15,1,1),m.bar(WOOD,2.8),.2)
    fl=m.cloth(RED,3,fold=.8);flag=["gggggggggggg","g..........g","g.g......g.g","g.gg....gg.g","g..gggggg..g","g..gkggkg..g","g..gggggg..g","g...gkkg...g","g....gg....g"]
    fl2=["g..........g","g....gg....g","g...gggg...g","g....gg....g","g..........g","gg........gg","_ggg....ggg_","__ggg__ggg__","____g__g____"]
    both=lambda b,rows,pal: m.on(m.on(b,'north',rows,pal),'south',rows,pal)
    e2=dict(g=GOLD[2],k=RED[0])
    m.G('flag','banner',(0,50,4.5)); m.C('flag','flag',(-6,41,4),(12,9,1),both(fl,flag,e2)); m.G('flag2','flag',(0,41,4.5)); m.C('flag2','flag2',(-6,32,4),(12,9,1),both(fl,fl2,e2))
    # 전투 뿔피리: 넓은 쪽이 앞을 본다
    m.G('warhorn','right_arm',(6,12.5,-1),(-20,0,-10)); m.C('wh1','warhorn',(5,11.5,-3),(2,2,4),horn(3),.1); m.C('wh2','warhorn',(4.5,11.8,-6),(3,3,3),horn(3.4),.1); m.C('wh3','warhorn',(4,12.3,-9),(4,4,3),m.on(horn(3.8),'north',["gggg","gkkg","gkkg","gggg"],dict(g=GOLD[2],k=BONE[0])),.2); m.C('wh4','warhorn',(5.5,12,1),(1,1,2),m.plain(GOLD,2,.1),.1)
    m.anim=dict(idle=dict(length=3,tracks={'body':{R:wave(3,(1.5,0,0))},'head':{R:hold((0,0,-10,0),(1.5,0,10,0),(3,0,-10,0))},'cape':{R:wave(3,(-5,0,0))},'flag':{R:[[0,7,0,0],[1.5,1,0,0],[3,7,0,0]]},'flag2':{R:[[0,-4,0,0],[1.5,9,0,0],[3,-4,0,0]]},'right_arm':{R:wave(3,(3,0,0))}}),
      walk=dict(length=1.2,tracks={**LEGWALK(1.2,24),**skirtwalk(1.2,18),**bob(1.2,.7,2),'cape':{R:[[0,-14,0,0],[.6,-20,0,0],[1.2,-14,0,0]]},'banner':{R:[[0,-4,0,-2],[.6,-4,0,2],[1.2,-4,0,-2]]},'flag':{R:[[0,4,0,0],[.6,11,0,0],[1.2,4,0,0]]},'flag2':{R:[[0,-3,0,0],[.3,12,0,0],[.6,-3,0,0],[.9,12,0,0],[1.2,-3,0,0]]},'left_arm':{R:[[0,16,0,0],[.6,-16,0,0],[1.2,16,0,0]]},'right_arm':{R:[[0,-10,0,0],[.6,10,0,0],[1.2,-10,0,0]]}}),
      act=dict(length=3,tracks={'right_arm':{R:hold((0,0,0,0),(.6,78,38,0),(1.8,82,38,0),(2.3,0,0,0),(3,0,0,0))},'warhorn':{R:hold((0,0,0,0),(.6,-62,-38,0),(1.8,-60,-38,0),(2.3,0,0,0),(3,0,0,0))},'head':{R:hold((0,0,0,0),(.6,8,0,0),(1.8,14,0,0),(2.3,0,0,0),(3,0,0,0))},
        'left_arm':{R:hold((0,0,0,0),(1.6,0,0,0),(2.1,75,0,20),(2.6,75,0,20),(3,0,0,0))},'body':{R:hold((0,0,0,0),(.6,8,0,0),(1.8,10,0,0),(2.1,-6,12,0),(2.6,-6,12,0),(3,0,0,0))},'cape':{R:hold((0,0,0,0),(.8,-24,0,0),(1.8,-28,0,0),(3,0,0,0))},
        'flag':{R:hold((0,7,0,0),(.8,24,0,0),(1.2,12,0,0),(1.6,26,0,0),(2.2,12,0,0),(3,7,0,0))},'flag2':{R:hold((0,-4,0,0),(.8,14,0,0),(1.2,-10,0,0),(1.6,16,0,0),(2.2,-8,0,0),(3,-4,0,0))},'banner':{S:hold((0,1,1,1),(.8,1.12,1.12,1.12),(1.8,1.12,1.12,1.12),(3,1,1,1))}}))
    skill(m,'rally','act',.6,1)
    m.save(OUT)

def trident(m,g,cx,cy,cz,axis,rp,shaft,L,tag,glow=False):
    """삼지창. axis z: 끝이 앞(-Z), y: 끝이 위"""
    def head(f,x,y,w,h):
        c=cl(rp,2.4+SH[f]*.5+(x+y)%3*.4); return lit(c) if glow else c
    def tip(f,x,y,w,h):
        far=(y<=1 if axis=='y' else (f in('north','up') and y>=h-1) or f=='north'); c=cl(rp,3.4 if far else 2.4); return lit(c) if glow else c
    def B(n,a,w,z0,l,p,i=0):   # a: 옆 위치, z0: 손에서 끝 쪽으로의 거리
        o=(cx+a-w/2,cy-.5,cz-z0-l) if axis=='z' else (cx+a-w/2,cy+z0,cz-.5); m.C(tag+n,g,o,(w,1,l) if axis=='z' else (w,l,1),p,i,share='tri'+axis+n[:2])
    F=L-13
    B('s1',0,1,-13,13,m.bar(shaft,2.2,5),.1); B('s2',0,1,0,F,m.bar(shaft,2.4,5),.1); B('cb',0,5,F,1,head,.15); B('m',0,1,F+1,7,tip,.1); B('pa',2.5,1,F,6,tip); B('pb',-2.5,1,F,6,tip)
    B('kn',0,2,F-3,1,head,.15)

# ============================================================ 삼지창
def trident_mob():
    m=Model('trident');TE=ramp('071f27 0f3b45 17606a 2a8c8c 57bfae a6ecd0');CO=ramp('6b1d2a b03a3f ea6a55 ffb08a');KE=ramp('10240f 1e3f1a 35652a 55903d');EY=ramp('17606a 2ad0c0 7dfff0 f0ffff')
    def scale(b):
        def p(f,x,y,w,h):
            if f in('up','down'): return cl(TE,b+SH[f]*.7+m.n(.2)*.5)
            s=(x+(y//2%2)*1)%3; return cl(TE,b+SH[f]+(1 if y%2==0 and s==1 else -1 if y%2==1 and s==0 else 0)-.8*y/h)
        return p
    biped(m,(168,-8,10),(80,12,0),lean=0,leg=scale(2.2),boot=m.plate(TE,2,CO,False),eye=EY)
    m.C('torso','body',(-4,12,-2),(8,12,4),scale(3),.5)
    m.C('collar','body',(-5,21,-3),(10,3,6),m.plate(TE,3,CO,False),.2)
    m.C('belt','body',(-4,11,-2),(8,2,4),m.plain(KE,2,.4),.8); sh=["..aa..",".abba.","abaaba","abaaba",".aaaa."]
    m.C('shell','body',(-3,10,-4),(6,5,1),lambda f,x,y,w,h:(cl(CO,{'.':0,'a':3,'b':1.6}[sh[y][x]]) if sh[y][x]!='.' else None) if f in('north','south') else None if (f=='up' and x not in(2,3)) or y in(0,4) else cl(CO,1.5))
    robe(m,m.cloth(KE,2.2,rag=5,seed=2),m.cloth(KE,1.8,rag=5,seed=4),m.cloth(KE,2,rag=5,seed=7),drop=8)
    # 지느러미 투구
    m.C('helmet','head',(-5,24,-5),(10,9,10),shell(TE,3.2,CO,m))
    def fin(f,x,y,w,h):
        if f in('north','south','up','down'): return cl(CO,2) if f!='down' else None
        top=[3,1,2,0,1,0,2,1,3,2,4][min(10,x if f=='east' else w-1-x)]
        if h<7: top=[0,1,0,2][(x if f=='east' else w-1-x)%4]
        if y<top: return None
        return cl(CO,2.8-(x%2)*1.2-y*.12)
    m.C('crest','head',(-.5,33,-4),(1,7,11),lambda f,x,y,w,h:None if f=='up' or (f in('north','south') and y<3) else fin(f,x,y,w,h))
    for s,q in(('right',1),('left',-1)):
        m.G('fin_'+s,'head',(q*5,29,0),(0,q*28,0)); m.C('fin_'+s,'fin_'+s,(5 if q==1 else -6,26,0),(1,6,5),lambda f,x,y,w,h:None if f in('north','south','up','down') else fin(f,x,y,w,h))
        x=4 if q==1 else -8; m.C('bracer_'+s,s+'_arm',(x,13,-2),(4,5,4),m.plate(TE,3,CO,False),.4); m.C('sleeve_'+s,s+'_arm',(x,19,-2),(4,5,4),scale(3),.4)
    # 왼쪽 어깨의 소라
    sw=["aaaaaa","abbbba","abaaba","abcaba","abbbba","aaaaaa"]; m.C('conch','left_arm',(-9,20,-3),(6,6,6),lambda f,x,y,w,h: cl(CO,{'a':3,'b':1.5,'c':0}[sw[y][x]]+SH[f]*.4) if f in('west','east') else cl(CO,2.6-(y%2)),.1)
    m.G('spear','right_arm',(6,12.5,0),(-172,4,-8)); trident(m,'spear',6,12.5,0,'z',TE,WOOD,24,'t_')
    m.anim=dict(idle=dict(length=2.6,tracks={'body':{R:wave(2.6,(2,-3,0))},'right_arm':{R:wave(2.6,(6,0,0))},'spear':{R:wave(2.6,(-6,0,0))},'left_arm':{R:wave(2.6,(-4,0,0))},'head':{R:wave(2.6,(0,3,0))}}),
      walk=dict(length=1,tracks={**LEGWALK(1,28),**skirtwalk(1,20),**bob(1,.7,2),'left_arm':{R:[[0,8,0,0],[.5,-8,0,0],[1,8,0,0]]}}),
      act=dict(length=2.2,tracks={'body':{R:hold((0,0,0,0),(.6,12,-24,0),(.8,12,-24,0),(.95,-16,22,0),(1.4,-12,16,0),(2.2,0,0,0))},'right_arm':{R:hold((0,0,0,0),(.6,40,0,0),(.8,40,0,0),(.95,-100,0,0),(1.4,-110,0,0),(2.2,0,0,0))},'spear':{R:hold((0,0,0,0),(.6,-50,22,0),(.8,-50,22,0),(.95,120,-20,0),(1.4,120,-20,0),(1.5,0,0,0),(2.2,0,0,0)),S:hold((0,1,1,1),(.94,1,1,1),(.95,.01,.01,.01),(1.8,.01,.01,.01),(2,1,1,1),(2.2,1,1,1))},
                  'left_arm':{R:hold((0,0,0,0),(.6,10,0,0),(.95,-90,0,-10),(1.4,-80,0,-10),(2.2,0,0,0))},'left_leg':{R:hold((0,0,0,0),(.6,18,0,0),(.95,26,0,0),(1.4,24,0,0),(2.2,0,0,0))},'right_leg':{R:hold((0,0,0,0),(.6,-14,0,0),(.95,-26,0,0),(1.4,-24,0,0),(2.2,0,0,0))},'skirt_front':{R:hold((0,0,0,0),(.95,18,0,0),(1.4,16,0,0),(2.2,0,0,0))},'skirt_back':{R:hold((0,0,0,0),(.95,-18,0,0),(1.4,-16,0,0),(2.2,0,0,0))}}))
    skill(m,'throw','act',.8,.9)
    m.save(OUT)

# ============================================================ 폭풍 삼지창
def storm():
    m=Model('storm_trident',128,160);N=ramp('070b1e 121a3d 1f2e66 33499a 5a78d0 9db8f5');Z=ramp('a8691a e89a12 ffd92e fff7b0 ffffff');CD=ramp('2b3046 4a5270 717b9c a3acc8 d5dcee');YE=Z[1:]
    biped(m,(50,-6,9),(72,14,0),leg=m.plate(N,2,rivet=False),boot=m.plate(N,2.6,Z,False),sleeve=m.cloth(N,3,fold=.7),eye=[Z[0],Z[1],Z[2],Z[3]])
    bolt=["....yy..","...yy...","..yyyy..","....yy..","...yy...","..yy....","..y....."]
    m.C('torso','body',(-4,12,-2),(8,12,4),m.on(m.plate(N,2.8),'north',bolt,dict(y=lit(Z[2])),0,2),.5); m.C('belt','body',(-4,11,-2),(8,2,4),m.plain(Z,1.4,.3),.8)
    zig=lambda f,x,y,w,h:lit(Z[2]) if f!='up' and h-1-y==[1,2,3,2][x%4] else None
    def hem(seed,b=2.6):
        c=m.cloth(N,b,rag=1,seed=seed); return lambda f,x,y,w,h: (c(f,x,y,w,h) and zig(f,x,y,w,h)) or c(f,x,y,w,h)
    robe(m,hem(1),hem(2),hem(3))
    # 번개 왕관
    m.C('helmet','head',(-5,24,-5),(10,9,10),shell(N,3,Z,m)); m.C('crown','head',(-5,31,-5),(10,2,10),lambda f,x,y,w,h: cl(N,3.2+m.n(.2)) if f=='up' and 0<x<w-1 and 0<y<h-1 else cl(Z,2-y+(x%3==1)*.6+SH[f]*.3),.3)
    gl=lambda f,x,y,w,h:lit(cl(Z,2+(y==0)+(f=='up')))
    for i,(x,t,a) in enumerate(((0,1,0),(3.5,.8,-14),(-3.5,.8,14))):
        m.G('bolt%d'%i,'head',(x,33,-4),(8,0,a)); m.C('bolt%da'%i,'bolt%d'%i,(x-1,33,-4.5),(2,3,1),gl,share='ba'); m.C('bolt%db'%i,'bolt%d'%i,(x-.2,35,-4.5),(2,2,1),gl,.05,share='bb'); m.C('bolt%dc'%i,'bolt%d'%i,(x-.6,37,-4.5),(1,1 if i else 4,1),gl,share='bc')
    # 어깨 위 먹구름
    def cloud(f,x,y,w,h):
        if (x in(0,w-1)) and (y in(0,h-1)) and f not in('up','down'): return None
        return cl(CD,2.2+SH[f]*.9-y*.5+m.n(.4)*.6)
    for s,q in(('right',1),('left',-1)):
        x=lambda a,w:a if q==1 else -a-w
        m.G('cloud_'+s,'body',(q*8,24,0)); m.C('cloud_a_'+s,'cloud_'+s,(x(5,7),22.5,-4),(7,4,8),cloud); m.C('cloud_b_'+s,'cloud_'+s,(x(6,5),25,-2),(5,3,5),cloud); m.C('cloud_c_'+s,'cloud_'+s,(x(8,4),21.5,-1),(4,3,4),cloud)
        m.G('spark_'+s,'cloud_'+s,(q*10,21,-2),(0,0,q*10)); m.C('spark_a_'+s,'spark_'+s,(x(9.5,1),18.5,-2.5),(1,4,1),gl,share='sa'); m.C('spark_b_'+s,'spark_'+s,(x(10.2,1),16,-2.5),(1,3,1),gl,share='sb')
    # 등 뒤에 부채꼴로 뜬 삼지창 다섯 자루
    m.G('fan','body',(0,20,6))
    for i in range(5):
        a=(i-2)*34; m.G('fan%d'%i,'fan',(0,20,6+i*.05),(0,0,a)); trident(m,'fan%d'%i,0,33,6+i*.05,'y',Z,N,18,'f%d_'%i,True)
    m.G('spear','right_arm',(6,12.5,-1),(-48,0,-7)); trident(m,'spear',6,13,-1,'y',Z,N,28,'t_',True)
    m.G('orb','left_arm',(-6,7,-1),(0,45,0)); m.C('orb','orb',(-7.5,5.5,-2.5),(3,3,3),m.gem(YE)); m.G('arcs','left_arm',(-6,7,-1))
    for i,(a,b,c) in enumerate([(3,0,0),(-3,1,0),(0,-1,-3),(0,2,3)]): m.C('arc%d'%i,'arcs',(-6.5+a,6+b,-1.5+c),(1,2,1),gl,share='arc')
    spin=lambda L,n:{R:[[0,0,0,0],[L,0,360*n,0]]}; flick=lambda L:{S:[[0,1,1,1],[L*.4,1,1.3,1],[L*.45,.01,.01,.01],[L*.6,.01,.01,.01],[L*.65,1,1.2,1],[L,1,1,1]]}
    fan={'fan%d'%i:{R:hold((0,0,0,0),(.5,0,0,-(i-2)*34),(.85+i*.08,0,0,-(i-2)*34),(2.2,0,0,-(i-2)*34),(2.8,0,0,0))} for i in range(5)}
    # 던지기: 부채가 한 자루씩 앞을 겨누고 날아갔다가 돌아온다
    for i in range(5):
        a=(i-2)*34;t0=.86+i*.05; fan['fan%d'%i]={R:hold((0,0,0,0),(.5,0,0,0),(.8,-90,(i-2)*20,-a),(2.2,-90,(i-2)*20,-a),(2.25,0,0,0),(2.8,0,0,0)),
          P:hold((0,0,0,0),(.5,0,2,0),(.8,(i-2)*-5,8,0),(2.2,(i-2)*-5,8,0),(2.25,0,0,0),(2.8,0,0,0)),S:hold((0,1,1,1),(t0,1,1,1),(t0+.01,.01,.01,.01),(2.25,.01,.01,.01),(2.8,1,1,1))}
    m.anim=dict(idle=dict(length=3,tracks={'body':{R:wave(3,(2,0,0)),P:wave(3,(0,.4,0))},'fan':{R:[[0,0,0,-4],[1.5,0,0,4],[3,0,0,-4]],P:wave(3,(0,1,0))},'left_arm':{R:wave(3,(5,0,0))},'orb':spin(3,1),'arcs':spin(3,-2),'spark_right':flick(3),'spark_left':flick(1.5) and {S:[[0,.01,.01,.01],[.6,.01,.01,.01],[.7,1,1.3,1],[1.7,1,1,1],[1.8,.01,.01,.01],[3,.01,.01,.01]]},'cloud_right':{P:wave(3,(0,.7,0))},'cloud_left':{P:wave(3,(0,.5,.4))}}),
      walk=dict(length=1.2,tracks={**LEGWALK(1.2,24),**skirtwalk(1.2,17),**bob(1.2),'fan':{R:[[0,-8,0,-3],[.6,-8,0,3],[1.2,-8,0,-3]]},'orb':spin(1.2,1),'arcs':spin(1.2,-1),'spark_right':flick(1.2),'right_arm':{R:[[0,-6,0,0],[.6,6,0,0],[1.2,-6,0,0]]},'spear':{R:[[0,6,0,0],[.6,-6,0,0],[1.2,6,0,0]]}}),
      act=dict(length=2.8,tracks={**fan,'left_arm':{R:hold((0,0,0,0),(.6,85,0,-12),(.85,85,0,-12),(1.05,5,0,0),(1.9,5,0,0),(2.8,0,0,0))},'body':{R:hold((0,0,0,0),(.6,10,0,0),(.85,10,0,0),(1.05,-12,0,0),(1.9,-10,0,0),(2.8,0,0,0))},'orb':{R:hold((0,0,0,0),(2.8,0,1080,0)),S:hold((0,1,1,1),(.8,2,2,2),(1.1,.6,.6,.6),(2.8,1,1,1))},'arcs':{R:hold((0,0,0,0),(2.8,0,-1440,0)),S:hold((0,1,1,1),(.8,2,2,2),(1.1,1,1,1),(2.8,1,1,1))},'spark_right':flick(2.8)}))
    skill(m,'storm','act',.85,1.1)
    m.save(OUT)

# ============================================================ 기마병 (사람)과 해골 말
def horseman():
    m=Model('horseman');FU=ramp('1a100c 33211a 553a2a 7b5840 a37d5e');RU=ramp('2e0d0a 5a1c13 8e3420 bd5530 e08a4e');EY=RED[1:]
    lam=lambda b:lambda f,x,y,w,h: cl(RU,b+SH[f]*.8+(1 if y%3==0 else -1.2 if y%3==2 else 0)-(x%3==2)*.6) if f in('up','down') or y%3!=2 or x%3 else GOLD[1]
    biped(m,(84,34,0),(88,-10,0),sleeve=m.cloth(LEATHER,3,fold=.7),eye=[EY[0],EY[2],rgb('#ff6a4a'),rgb('#ffe0a0')])
    m.C('torso','body',(-4,12,-2),(8,12,4),lam(2.8),.5); m.C('belt','body',(-4,11,-2),(8,2,4),m.on(m.plain(LEATHER,1.8,.2),'north',["...gg...","...gg..."],dict(g=GOLD[2])),.8)
    m.C('scarf','body',(-4,22,-3),(8,3,6),m.cloth(RED,3,fold=.8),.6); m.G('scarf_tail','body',(-2,23,3.5),(-38,0,-6)); m.C('scarf_tail','scarf_tail',(-4,12,3),(4,11,1),m.cloth(RED,2.8,rag=3,seed=2))
    fur=lambda b:lambda f,x,y,w,h: cl(FU,b+SH[f]*.6+m.n(.9)*.8+((x+y)%3==0)*.6)
    m.C('hat_brim','head',(-4,30,-4),(8,3,8),fur(2.4),1.1); m.C('hat','head',(-4,33,-4),(8,2,8),lam(2.8),.3); m.C('hat_top','head',(-2,35,-2),(4,2,4),m.plate(GOLD,1.8,rivet=False)); m.C('hat_spike','head',(-.5,37,-.5),(1,3,1),m.plain(GOLD,2.6,.1),.15)
    for s,x in(('right',4),('left',-6)): m.C('flap_'+s,'head',(x if s=='right' else -5.5,24,-2),(1 if s=='right' else 1,6,4),fur(2),.3)
    m.G('tassel','head',(0,36,1),(-30,0,0)); m.C('tassel','tassel',(-1,30,2.5),(2,7,1),m.cloth(RED,3,rag=2,seed=3))
    for s,x in(('right',4),('left',-8)): m.C('shoulder_'+s,s+'_arm',(x-.5,20,-2.5),(5,4,5),lam(3),.2); m.C('bracer_'+s,s+'_arm',(x,13,-2),(4,4,4),m.plate(LEATHER,3,GOLD,False),.4)
    # 안장에 앉은 다리: 허벅지는 옆으로, 정강이는 아래로
    for s,q in(('right',1),('left',-1)):
        x=0 if q==1 else -4
        m.G(s+'_leg','root',(q*2,12,0),(24,0,q*66)); m.C(s+'_thigh',s+'_leg',(x,5,-2),(4,8,4),m.cloth(LEATHER,2.4,fold=.6),.1); m.G(s+'_shin',s+'_leg',(q*2,6,0),(-30,0,q*-62)); m.C(s+'_shin',s+'_shin',(x,-1,-2),(4,8,4),m.plate(LEATHER,2,GOLD,False),.2)
        m.C(s+'_foot',s+'_shin',(x,-1,-4),(4,3,2),m.plate(LEATHER,1.6,rivet=False),.2)
    # 활: 왼손, 화살통: 등
    m.G('bow','left_arm',(-6,11.5,0),(-88,10,0)); bw=m.bar(WOOD,2.8,5); m.C('grip','bow',(-6.5,9,-.5),(1,5,1),m.plain(LEATHER,3,.2),.25)
    for s,q in(('up',1),('dn',-1)):
        y=lambda a,h:11.5+a if q==1 else 11.5-a-h
        m.G('limb_'+s,'bow',(-6,11.5+q*2.5,0),(q*22,0,0)); m.C('limb_'+s,'limb_'+s,(-6.5,y(2,8),-.5),(1,8,1),bw,.1); m.G('limb2_'+s,'limb_'+s,(-6,11.5+q*10,0),(q*-42,0,0)); m.C('limb2_'+s,'limb2_'+s,(-6.5,y(9.5,3),-.5),(1,3,1),m.plain(GOLD,2.2,.2),.1)
    # 시위 (두 가닥)와 화살
    wh=lambda f,x,y,w,h:BONE[4]
    for s,q in(('up',1),('dn',-1)):
        m.G('string_'+s,'bow',(-6,11.5,8.5),(q*-30,0,0)); m.C('string_'+s,'string_'+s,(-6.5,11.5 if q==1 else .5,8),(1,11,1),wh,-.35)
    m.G('arrow','bow',(-6,11.5,8)); m.C('arrow','arrow',(-6.5,11,-6),(1,1,14),m.bar(WOOD,3.4,9),-.2); m.C('arrow_tip','arrow',(-7,10.5,-8),(2,2,2),m.plain(STEEL,4.4,.2),-.3); m.C('fletch','arrow',(-7,10.5,6),(2,2,2),m.plain(RED,3,.2),-.1)
    m.G('quiver','body',(0,18,4),(0,0,-28)); m.C('quiver','quiver',(-2,11,3),(4,10,3),m.plate(LEATHER,3,GOLD))
    for i,(x,z) in enumerate(((-1.6,3.3),(0,4.4),(.8,3.2))): m.C('q%d'%i,'quiver',(x,21,z),(1,2,1),wh,-.1,share='qs'); m.C('qf%d'%i,'quiver',(x-.5,23,z-.5),(2,2,2),m.plain(RED,3,.4),-.2,share='qf')
    pull=[];T=.24
    for i in range(8): pull+=[[.4+i*T,0,0,0],[.46+i*T,-4,-26,0],[.6+i*T,0,0,0]]
    vis=[[0,1,1,1]]+[k for i in range(8) for k in([.49+i*T,1,1,1],[.5+i*T,.01,.01,.01],[.55+i*T,.01,.01,.01],[.6+i*T,1,1,1])]+[[2.6,1,1,1]]
    sway=lambda L,a:{'scarf_tail':{R:wave(L,(a,0,4))},'tassel':{R:wave(L,(a*.7,0,0))}}
    m.anim=dict(idle=dict(length=3,tracks={'body':{R:wave(3,(1.5,0,0))},'head':{R:hold((0,0,-6,0),(1.5,0,6,0),(3,0,-6,0))},**sway(3,-10)}),
      walk=dict(length=.7,tracks={'body':{R:[[0,-14,0,0],[.35,-6,0,0],[.7,-14,0,0]]},'scarf_tail':{R:[[0,-30,0,0],[.35,-42,0,6],[.7,-30,0,0]]},'tassel':{R:[[0,-30,0,0],[.35,-44,0,0],[.7,-30,0,0]]}}),
      act=dict(length=2.6,tracks={'arrow':{S:vis},'right_arm':{R:[[0,0,0,0]]+pull+[[2.6,0,0,0]]},'body':{R:hold((0,0,0,0),(.4,4,0,0),(2.3,4,0,0),(2.6,0,0,0))},**sway(2.6,-16)}),
      charge=dict(length=2.6,tracks={'body':{R:hold((0,0,0,0),(.45,-26,0,0),(1.1,-26,0,0),(1.4,-20,0,0),(2.2,-20,0,0),(2.6,0,0,0))},'scarf_tail':{R:hold((0,0,0,0),(.45,10,0,0),(1.1,10,0,0),(1.5,-45,0,0),(2.2,-40,0,0),(2.6,0,0,0))}}))
    L_={'right_leg':(-24,0,-66),'left_leg':(-24,0,66),'right_shin':(30,0,62),'left_shin':(30,0,-62)}
    legs=lambda L,f:{b:{R:[[t,v[0]+f(b,t),v[1],v[2]] for t in(0,L/4,L/2,3*L/4,L)]} for b,v in L_.items()}
    import math
    # 말을 잃고 땅에 선 자세와 걷기
    m.anim['stand']=dict(length=2,tracks={**legs(2,lambda b,t:0),**sway(2,-10)})
    m.anim['foot_walk']=dict(length=1,tracks={**legs(1,lambda b,t:0 if 'shin' in b else (26 if b[0]=='r' else -26)*math.cos(t*math.pi*2)),**sway(1,-20)})
    skill(m,'volley','act',.4,.6); skill(m,'charge','charge',1.1,1.1)
    m.save(OUT)

def horse():
    m=Model('skeleton_horse',128,160);EY=RED;SP=ramp('0b0a12 1c1828 2f2940 463d5e')
    bone=lambda b:lambda f,x,y,w,h: cl(BONE,b+SH[f]*.6-(y==h-1)*.8+(x==0)*.5+m.n(.2)*.6)
    m.G('root',None,(0,0,0)); m.G('horse_body','root',(0,18,0)); m.G('saddle','horse_body',(0,23,0))
    def ribs(f,x,y,w,h):
        if f=='up': return cl(BONE,2.8+m.n(.3)*.5) if 3<=x<=6 or y%3==1 else None
        if f=='down': return BONE[2] if y%3==1 and x not in(4,5) else None
        if f in('north','south'): return None
        return cl(BONE,3.6-y*.22-(f=='west')*.4) if (x+y//4)%3==1 and y<h-1+(x%2) else None
    m.C('ribs','horse_body',(-4,13,-9),(8,9,17),ribs); m.C('spine','horse_body',(-1,21,-10),(2,2,20),lambda f,x,y,w,h: cl(BONE,3.2+SH[f]*.6-(max(x,y)%2)*1.1))
    m.C('soul','horse_body',(-1.5,15,-6),(3,3,3),m.gem(RED[1:]))
    m.C('chest','horse_body',(-3.5,13,-11),(7,8,3),bone(3)); m.C('pelvis','horse_body',(-4,16,7),(8,6,4),bone(3))
    # 목, 머리, 갈기
    m.G('neck','horse_body',(0,20,-9),(-32,0,0)); m.C('neck','neck',(-1.5,18,-11),(3,13,4),lambda f,x,y,w,h:cl(BONE,3.4+SH[f]*.5-(y%3==2)*1.4)); m.C('mane','neck',(-.5,19,-7),(1,14,3),m.cloth(SP,2.4,fold=1.2),.1); m.C('neck_plate','neck',(-2,20,-12),(4,9,4),m.plate(STEEL,3.4,GOLD),.4)
    m.G('horse_head','neck',(0,30,-9),(4,0,0)); hf=lambda f,x,y,w,h: cl(BONE,3.6+SH[f]*.5-(y==h-1)*.8+m.n(.15)*.6)
    eye=lambda flip:["......","..kkk.","..kek.","..kkk.","......"]
    m.C('skull','horse_head',(-2.5,29,-15),(5,5,7),lambda f,x,y,w,h: (lit(EY[4]) if (x if f=='east' else w-1-x)==3 and y==2 else BONE[0]) if f in('east','west') and 2<=(x if f=='east' else w-1-x)<=4 and 1<=y<=3 else hf(f,x,y,w,h))
    m.C('muzzle','horse_head',(-2,29.5,-20),(4,3,5),lambda f,x,y,w,h: BONE[0] if (f=='north' and x in(0,3) and y==1) else BONE[0] if f in('east','west') and y==2 and x%2 else hf(f,x,y,w,h)); m.G('horse_jaw','horse_head',(0,29,-10),(-8,0,0)); m.C('jaw','horse_jaw',(-1.5,28,-19),(3,1,9),bone(2.6))
    m.C('chamfron','horse_head',(-2,33.5,-17),(4,1,8),m.plate(STEEL,4,GOLD,False),.35); m.C('chamfron_front','horse_head',(-1.5,32,-20.5),(3,1,4),m.plate(STEEL,3.6,rivet=False),.3); m.C('spike','horse_head',(-.5,34.5,-15),(1,5,1),m.plain(GOLD,2.4,.2),.2)
    for x in(-2.5,1.5): m.C('ear%d'%(x>0),'horse_head',(x,34,-9.5),(1,3,2),bone(3.2),share='ear')
    m.G('tail','horse_body',(0,21,11),(28,0,0)); m.C('tail','tail',(-1.5,9,10.5),(3,12,2),m.cloth(SP,2.4,rag=4,fold=1.2))
    # 갑옷과 안장
    st=m.plate(STEEL,3.2,GOLD); m.C('peytral','horse_body',(-5,14,-12),(10,8,4),st,.1); m.C('crupper','horse_body',(-5,18,5),(10,5,7),st,.1)
    m.C('blanket','horse_body',(-5,22,-6),(10,1,11),m.cloth(RED,3),.3)
    for s,x in(('r',5),('l',-6)): m.C('drape_'+s,'horse_body',(x,14,-5),(1,9,9),m.cloth(RED,2.6,trim=GOLD),.1)
    m.C('seat','horse_body',(-4,23,-4),(8,1,8),m.plain(LEATHER,3,.3),.1); m.C('cantle','horse_body',(-4,24,3),(8,2,1),m.plain(LEATHER,3.4,.2),.1); m.C('pommel','horse_body',(-1,24,-5),(2,2,1),m.plain(GOLD,2,.1))
    # 다리
    for n,x,z in(('front_right',3,-9),('front_left',-3,-9),('back_right',3,8),('back_left',-3,8)):
        m.G(n,'horse_body',(x,15,z)); m.C(n+'_up',n,(x-1.5,8,z-1.5),(3,8,3),bone(3.2),share='lu'); k=n+'_low'; m.G(k,n,(x,8,z)); m.C(n+'_knee',k,(x-1.5,7,z-1.5),(3,2,3),bone(3.8),.15,share='kn'); m.C(k,k,(x-1,2,z-1),(2,5,2),bone(3),share='ll'); m.C(n+'_hoof',k,(x-1.5,0,z-1.5),(3,2,3),m.plain(SP,2,.3),.1,share='hf')
    legs=lambda L,ph,a:[[0,a*ph[0],0,0],[L/4,a*ph[1],0,0],[L/2,a*ph[2],0,0],[3*L/4,a*ph[3],0,0],[L,a*ph[0],0,0]]
    F1,F2,B1,B2=(1,.2,-1,-.1),(.6,1,-.4,-1),(-1,.1,1,-.2),(-.5,-1,.7,.9); K=lambda L,p,a:[[0,-a*p[0],0,0],[L/4,-a*p[1],0,0],[L/2,-a*p[2],0,0],[3*L/4,-a*p[3],0,0],[L,-a*p[0],0,0]]
    G_=.7; gal={'front_right':{R:legs(G_,F1,42)},'front_left':{R:legs(G_,F2,42)},'back_right':{R:legs(G_,B1,38)},'back_left':{R:legs(G_,B2,38)},'front_right_low':{R:K(G_,(.1,1,.5,1),55)},'front_left_low':{R:K(G_,(1,.1,1,.5),55)},'back_right_low':{R:K(G_,(.3,1,.2,.8),40)},'back_left_low':{R:K(G_,(.9,.3,1,.2),40)},
       'horse_body':{R:[[0,5,0,0],[G_/2,-5,0,0],[G_,5,0,0]],P:[[0,0,1.5,0],[G_/2,0,-.5,0],[G_,0,1.5,0]]},'neck':{R:[[0,-14,0,0],[G_/2,-4,0,0],[G_,-14,0,0]]},'tail':{R:[[0,34,0,0],[G_/2,48,0,0],[G_,34,0,0]]}}
    rear={'horse_body':{R:hold((0,0,0,0),(.45,38,0,0),(1.1,40,0,0),(1.4,-6,0,0),(1.6,4,0,0),(1.9,-5,0,0),(2.2,4,0,0),(2.6,0,0,0)),P:hold((0,0,0,0),(.45,0,6.5,3),(1.1,0,6.5,3),(1.4,0,0,-6),(2.2,0,.5,-8),(2.6,0,0,0))},
       'back_right':{R:hold((0,0,0,0),(.45,-38,0,0),(1.1,-40,0,0),(1.4,-30,0,0),(1.7,34,0,0),(2,-30,0,0),(2.3,20,0,0),(2.6,0,0,0))},'back_left':{R:hold((0,0,0,0),(.45,-38,0,0),(1.1,-40,0,0),(1.4,-20,0,0),(1.7,34,0,0),(2,-20,0,0),(2.3,20,0,0),(2.6,0,0,0))},
       'front_right':{R:hold((0,0,0,0),(.45,40,0,0),(.75,62,0,0),(1.1,40,0,0),(1.4,46,0,0),(1.7,-36,0,0),(2,44,0,0),(2.3,-20,0,0),(2.6,0,0,0))},'front_left':{R:hold((0,0,0,0),(.45,62,0,0),(.75,38,0,0),(1.1,62,0,0),(1.4,36,0,0),(1.7,-40,0,0),(2,36,0,0),(2.3,-20,0,0),(2.6,0,0,0))},
       'front_right_low':{R:hold((0,0,0,0),(.45,-80,0,0),(1.1,-80,0,0),(1.4,-10,0,0),(1.7,-40,0,0),(2,-10,0,0),(2.6,0,0,0))},'front_left_low':{R:hold((0,0,0,0),(.45,-80,0,0),(1.1,-80,0,0),(1.4,-10,0,0),(1.7,-40,0,0),(2,-10,0,0),(2.6,0,0,0))},
       'neck':{R:hold((0,0,0,0),(.45,14,0,0),(1.1,14,0,0),(1.4,-26,0,0),(2.2,-24,0,0),(2.6,0,0,0))},'horse_jaw':{R:hold((0,0,0,0),(.45,-18,0,0),(1.1,-18,0,0),(1.4,0,0,0),(2.6,0,0,0))},'tail':{R:hold((0,0,0,0),(1.1,-20,0,0),(1.5,45,0,0),(2.2,45,0,0),(2.6,0,0,0))}}
    still={'neck':{R:wave(3,(-4,0,0))},'tail':{R:[[0,0,0,-6],[1.5,0,0,6],[3,0,0,-6]]},'horse_head':{R:wave(3,(5,0,0))}}
    m.anim=dict(idle=dict(length=3,tracks=still),walk=dict(length=G_,tracks=gal),act=dict(length=2.6,tracks={'neck':{R:wave(2.6,(-5,0,0))},'tail':{R:[[0,0,0,-6],[1.3,0,0,6],[2.6,0,0,-6]]}}),charge=dict(length=2.6,tracks=rear))
    skill(m,'volley','act',.4,.6); skill(m,'charge','charge',1.1,1.1)
    m.save(OUT)

# ============================================================ 투사체 (앞은 -Z, 원점이 촉에 가깝다)
def projectiles():
    TE=ramp('071f27 0f3b45 17606a 2a8c8c 57bfae a6ecd0');N=ramp('070b1e 121a3d 1f2e66 33499a 5a78d0 9db8f5');Z=ramp('a8691a e89a12 ffd92e fff7b0 ffffff')
    m=Model('trident_projectile',64,64); m.G('root',None,(0,0,0)); trident(m,'root',0,0,18,'z',TE,WOOD,24,'t_'); m.save(OUT)
    m=Model('storm_trident_projectile',64,64); m.G('root',None,(0,0,0)); trident(m,'root',0,0,18,'z',Z,N,24,'t_',True); m.G('ring','root',(0,0,0))
    for i,(x,y) in enumerate(((3,3),(-4,3),(3,-4),(-4,-4))): m.C('arc%d'%i,'ring',(x,y,2),(1,1,4),lambda f,x,y,w,h:lit(Z[2+(x+y)%2]),share='arc')
    m.anim=dict(fly=dict(length=.4,tracks={'ring':{R:[[0,0,0,0],[.2,0,0,45],[.4,0,0,90]]}})); m.save(OUT)
    m=Model('raider_arrow',64,32); m.G('root',None,(0,0,0)); m.C('shaft','root',(-.5,-.5,-2),(1,1,14),m.bar(WOOD,3.4,9)); m.C('tip','root',(-1,-1,-4),(2,2,2),m.plain(STEEL,4.4,.2)); m.C('tip2','root',(-.5,-.5,-5.5),(1,1,2),m.plain(STEEL,5,.1))
    m.C('fletch_v','root',(-.5,-1.5,8),(1,3,4),m.plain(RED,3,.4)); m.C('fletch_h','root',(-1.5,-.5,8),(3,1,4),m.plain(RED,3,.4)); m.save(OUT)

# ============================================================ 응급 토템: 돌받침, 금빛 얼굴 기둥, 떠 있는 초록 보석과 고리
def healing_totem():
    m=Model('healing_totem',64,64); m.G('root',None,(0,0,0)); ST=ramp('2b2a33 45434f 63616f 85838f a9a7b2'); EM=ramp('0f3d22 1d6b3a 3fbf5f 9bf58a efffd9'); st=m.plain(ST,2.4,.5); gd=m.plate(GOLD,2.2,rivet=False)
    m.C('base','root',(-5,0,-5),(10,2,10),st); m.C('step','root',(-4,2,-4),(8,1,8),gd)
    face=["g.gggg.g","gggggggg","gkkggkkg","gkeggekg","gkkggkkg","gggkkggg","ggkggkgg","gkgkkgkg","ggkkkkgg"]
    m.C('post','root',(-3,3,-3),(6,11,6),m.on(gd,'north',[r[1:7] for r in face],dict(g=GOLD[2],k=GOLD[0],e=lit(EM[3])),0,1)); m.C('brow','root',(-4,13,-4),(8,2,8),gd)
    for s,q in(('r',1),('l',-1)): m.G('wing_'+s,'root',(q*3,10,0),(0,0,q*-18)); m.C('wing_'+s,'wing_'+s,(3 if q==1 else -8,7,-1),(5,5,2),m.plain(GOLD,2,.5),share='wing')
    m.G('gem','root',(0,20,0)); m.C('gem','gem',(-1.5,17,-1.5),(3,6,3),m.gem(EM)); m.C('gem2','gem',(-2.5,18.5,-2.5),(5,3,5),m.gem(EM))
    m.G('halo','root',(0,20,0))
    for i in range(12): a=i/12*2*math.pi; m.C('h%d'%i,'halo',(math.sin(a)*7-1,19.5,math.cos(a)*7-1),(2,1,2),lambda f,x,y,w,h: lit(GOLD[3]),share='h')
    turn=lambda q: {R:[[0,0,0,0],[2,0,q*180,0],[4,0,q*360,0]]}
    m.anim=dict(loop=dict(length=4,tracks={'gem':{**turn(1),P:[[0,0,0,0],[1,0,1.2,0],[2,0,0,0],[3,0,1.2,0],[4,0,0,0]]},'halo':turn(-1)})); m.save(OUT)

# ============================================================ 장면에 세울 연습 상대 (모드에 넣을 것이 아니다)
def dummies():
    def body(name,skin,shirt,pants,rows,pal,arm,hair=None):
        m=Model('d_'+name,64,64); m.G('root',None,(0,0,0)); m.G('body','root',(0,12,0)); m.G('head','body',(0,24,0)); sk=m.plain(skin,2.4,.3); hd=sk
        if hair: hd=lambda f,x,y,w,h: cl(hair,2+m.n(.4)*.6) if f=='up' or y<(2 if f=='north' else 5) else sk(f,x,y,w,h)
        m.C('head','head',(-4,24,-4),(8,8,8),m.on(hd,'north',rows,pal)); m.C('torso','body',(-4,12,-2),(8,12,4),m.cloth(shirt,2.6,fold=.7))
        for s,q in(('right',1),('left',-1)):
            m.G(s+'_arm','body',(q*6,22,0),(arm,0,0)); m.C(s+'_arm',s+'_arm',(4 if q==1 else -8,12,-2),(4,12,4),lambda f,x,y,w,h:(shirt[2] if y<5 and f!='down' else sk(f,x,y,w,h)),share='arm')
            m.G(s+'_leg','root',(q*2,12,0)); m.C(s+'_leg',s+'_leg',(0 if q==1 else -4,0,-2),(4,12,4),m.cloth(pants,2.4,fold=.6),share='leg')
        m.anim=dict(idle=dict(length=2,tracks={'body':{R:wave(2,(2,0,0))}}),walk=dict(length=.7,tracks=LEGWALK(.7,36))); return m
    K=BONE[0]; ey=dict(k=K,w=BONE[4],b=rgb('#3b6fd0'),n=rgb('#b98463'),m=rgb('#8a4a3a'))
    r_,p_=face([K]*4,'smile'); p_.update(y=K,w=K); body('zombie',SKIN,ramp('123a3a 1b5252 26706c 348f86 4bb0a2'),ramp('1c1c40 2a2a5c 3a3a7a 4c4c98'),r_,p_,82).save(OUT)
    pl=body('player',ramp('8a5a40 b98463 d8a27c edbd96 f8d2b0'),ramp('6a2a12 9a4418 cc6a24 ea9040 ffb768'),ramp('22303c 32485a 466478 5f8298'),["........","........","........","........",".wb..bw.","...nn...","..mmmm..","........"],ey,0,ramp('2a1a10 47301c 654628 84603a'))
    pl.anim['slow']=dict(length=2.8,tracks=LEGWALK(2.8,30)); pl.anim['swing']=dict(length=.9,tracks={'right_arm':{R:hold((0,0,0,0),(.3,150,0,-10),(.42,158,0,-10),(.55,20,0,14),(.7,14,0,14),(.9,0,0,0))},'body':{R:hold((0,0,0,0),(.4,6,-16,0),(.55,-12,16,0),(.7,-10,14,0),(.9,0,0,0))}}); pl.save(OUT)
    m=Model('d_shield',64,64); m.G('root',None,(0,0,0)); m.C('board','root',(-6,-11,-.5),(12,22,1),m.on(m.plate(WOOD,2.6,STEEL),'north',["............"]*6+["....gggg....","...gggggg...","...gg..gg...","...gg..gg...","...gggggg...","....gggg...."],dict(g=GOLD[2]))); m.C('grip','root',(-1,-3,.5),(2,6,4),m.bar(WOOD,2)); m.anim=dict(idle=dict(length=1,tracks={'root':{R:hold((0,0,0,0),(1,0,0,0))}})); m.save(OUT)
    m=Model('d_villager',64,64);SK=ramp('8a5a40 a9755a c48f70 d8a88a e6bea2');RB=ramp('2a1a12 45301f 5f452e 7a5c3f 957553'); m.G('root',None,(0,0,0)); m.G('body','root',(0,12,0)); m.G('head','body',(0,24,0)); sk=m.plain(SK,2.6,.2)
    m.C('head','head',(-4,24,-4),(8,10,8),m.on(sk,'north',["........"]*3+[".kkkkkk.",".wg..gw."]+["........"]*2+["..mmmm.."],dict(k=RB[0],w=BONE[4],g=rgb('#2f8f3a'),m=rgb('#8a4a3a')))); m.C('nose','head',(-1,23,-6),(2,4,2),sk); m.C('robe','body',(-4,6,-3),(8,18,6),m.cloth(RB,2.8,rag=0,fold=.8),.3); m.C('arms','body',(-6,16,-6),(12,4,4),m.cloth(RB,3.2,fold=.4))
    for s,q in(('right',1),('left',-1)): m.G(s+'_leg','root',(q*2,12,0)); m.C(s+'_leg',s+'_leg',(0 if q==1 else -4,0,-2),(4,8,4),m.plain(RB,1.6,.2),share='leg')
    m.anim=dict(idle=dict(length=1.2,tracks={'head':{R:hold((0,0,-14,0),(.6,0,14,0),(1.2,0,-14,0))}}),walk=dict(length=.7,tracks=LEGWALK(.7,30))); m.save(OUT)
    m=Model('d_pig',64,64);PG=ramp('a35a5a c97a78 e79c98 f6b6b0 ffd0ca'); m.G('root',None,(0,0,0)); m.G('body','root',(0,10,0)); m.G('head','body',(0,12,-6)); pk=m.plain(PG,2.6,.25)
    m.C('body','body',(-5,6,-8),(10,8,16),pk); m.C('head','head',(-4,8,-14),(8,8,8),m.on(pk,'north',["........"]*3+["kw....wk"],dict(k=K,w=BONE[4]))); m.C('snout','head',(-2,9,-15),(4,3,1),m.on(m.plain(PG,1.8,.1),'north',["....","k..k"],dict(k=PG[0])))
    for n,x,z in(('right_leg',1,-7),('left_leg',-5,-7),('back_right',1,3),('back_left',-5,3)): m.G(n,'root',(x+2,6,z+2)); m.C(n,n,(x,0,z),(4,6,4),pk,share='leg')
    m.anim=dict(idle=dict(length=2,tracks={'head':{R:wave(2,(6,0,0))}}),walk=dict(length=.6,tracks=LEGWALK(.6,30))); m.save(OUT)
    m=Model('d_golem',128,128);IR=ramp('5e5a54 86807a a9a39b c8c2b9 e0dad0 f0ebe2'); m.G('root',None,(0,0,0)); m.G('body','root',(0,16,0)); m.G('head','body',(0,33,-2)); ir=m.plain(IR,2.8,.25)
    m.C('chest','body',(-9,21,-6),(18,12,11),m.on(ir,'north',["......"]*4+["..g..."," gg...".replace(' ','.'),"...g..","...gg.","....g."],dict(g=rgb('#4f8a3c')),2)); m.C('waist','body',(-4.5,16,-3),(9,5,6),ir); m.C('head','head',(-4,33,-7.5),(8,10,8),m.on(ir,'north',["........"]*4+[".kk..kk.",".rk..kr."],dict(k=IR[0],r=rgb('#c22d24')))); m.C('nose','head',(-1,32,-9.5),(2,4,2),ir)
    for s,q in(('right',1),('left',-1)): m.G(s+'_arm','body',(q*11,31,0)); m.C(s+'_arm',s+'_arm',(9 if q==1 else -13,3,-3),(4,30,6),ir,share='arm'); m.G(s+'_leg','root',(q*4,16,0)); m.C(s+'_leg',s+'_leg',(1.5 if q==1 else -7.5,0,-3),(6,16,5),ir,share='leg')
    m.anim=dict(idle=dict(length=2,tracks={'head':{R:hold((0,0,-8,0),(1,0,8,0),(2,0,-8,0))}}),walk=dict(length=1,tracks=LEGWALK(1,26))); m.save(OUT)

healer();killer();commander();trident_mob();storm();horseman();horse();projectiles();healing_totem();dummies()
