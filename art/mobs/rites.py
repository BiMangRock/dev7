"""죄인(플레이어), 속죄의 제단, 불사의 토템, 큰 종, 결백의 파편, 죽인 동물들의 영혼. 실행: python3 rites.py <결과 폴더>
사람, 토템, 제단, 영혼은 보통 크기다."""
import sys
from dawn import *
SKN=ramp('8a5a3c b07a54 cc9670 e0b08a'); BRN=ramp('2a160c 442612 5e381c 7a4c28'); NE=ramp('16121a 282228 3c343a 544a50 74686c 9c8e8c'); ENC=ramp('5a2c8c 8c4cd0 c08cff'); DI=ramp('18585c 2ca0a0 58dcd0 b4fff0'); BL=ramp('14503c 1c7454 2c9c70 5cc498'); K=rgb('#0c0810')
def key(ks): return [list(k) for k in ks]
def sinner():
    """네더라이트로 온몸을 감싸고 토템을 쥔 플레이어"""
    m=Model('sinner',256,128,seed=3); G=m.G; C=m.C; G('root',None,Z); G('body','root',(0,12,0)); G('head','body',(0,24,0))
    face=["hhhhhhhh","hhhhhhhh","hssssssh","ssssssss","swbssbws","sssddsss","ssdmmdss","ssssssss"]
    C('head','head',(-4,24,-4),(8,8,8),m.on(lambda f,x,y,w,h: cl(BRN,1.6+m.n(.3)*.6) if f in('up','south') or f in('east','west') and y<4 else cl(SKN,2.4),'north',face,dict(h=BRN[2],s=SKN[3],d=SKN[1],w=rgb('#ffffff'),b=rgb('#3a5ac0'),m=rgb('#8c4434'))))
    def ne(b=2.6,cutout=None):
        def p(f,x,y,w,h):
            if cutout and cutout(f,x,y,w,h): return None
            if (x*5+y*3+OFF[f])%19==0: return lit(ENC[1+(x+y)%2])   # 마법부여의 보랏빛
            return cl(NE,round(b+SH[f]*.8+(y==0)*1.2-(y==h-1)*.8+m.n(.2)*.6))
        return p
    C('helm','head',(-4,24,-4),(8,8,8),ne(2.8,lambda f,x,y,w,h: f=='down' or f=='north' and y>2 and 1<=x<=6 or f in('east','west') and y>5),.7); C('torso','body',(-4,12,-2),(8,12,4),lambda f,x,y,w,h: cl(BL,2)); C('plate','body',(-4,13,-2),(8,11,4),m.on(ne(2.6),'north',["...yy...","..y..y.."],dict(y=NE[5]),0,4),.7); C('belt','body',(-4,11.5,-2),(8,2,4),lambda f,x,y,w,h: cl(GO,2.4) if f=='north' and x in(3,4) else NE[1],.5)
    for s,n in((1,'right'),(-1,'left')):
        G(n+'_arm','body',(s*6,22,0)); x=4 if s>0 else -8; C(n+'_arm',n+'_arm',(x,12,-2),(4,12,4),lambda f,x,y,w,h: cl(BL,2) if y<4 and f!='down' else cl(SKN,2.4),share='arm'); C(n+'_pd',n+'_arm',(x,18,-2),(4,6,4),ne(2.9),.8,share='pd')
        G(n+'_leg','root',(s*2,12,0)); x=0 if s>0 else -4; C(n+'_leg',n+'_leg',(x,5,-2),(4,7,4),ne(2.2),.25,share='leg'); C(n+'_boot',n+'_leg',(x,0,-2),(4,5,4),ne(2.7),.55,share='boot')
    G('sword','right_arm',(6,13,0),(-80,0,0)); C('sw1','sword',(5.5,8,-.5),(1,5,1),lambda *a: BRN[2]); C('sw2','sword',(3.5,13,-1),(5,1,2),lambda f,x,y,w,h: NE[3]); C('sw3','sword',(5,14,-.5),(2,15,1),lambda f,x,y,w,h: None if y==0 and x==0 else lit(ENC[2]) if (y*3+x)%7==0 else cl(NE,4+x*.9))
    G('totem_','left_arm',(-6,12,-2)); totem_box(C,'totem_',(-6,10,-4),1)
    # 활: 팔을 앞으로 들면 활대가 위아래로 선다. 화살은 겨눌 때만 보인다
    G('bow_','left_arm',(-6,11,0)); bw=lambda f,x,y,w,h: cl(BRN,2+SH[f]*.5+m.n(.2)*.5)
    for i,(o,z) in enumerate((((-6.5,9.5,-3),(1,2,6)),((-6.5,10.5,-8),(1,1,5)),((-6.5,10.5,3),(1,1,5)),((-6.5,11.5,-12),(1,1,5)),((-6.5,11.5,7),(1,1,5)))): C(f'bw{i}','bow_',o,z,bw)
    C('bws','bow_',(-6.5,12.6,-12),(1,1,24),lambda *a: rgb('#f0ece4'),-.35)
    G('arw_','bow_',(-6,11,0)); C('ar1','arw_',(-6.5,3,-.5),(1,16,1),lambda *a: BRN[3],-.2); C('ar2','arw_',(-7,1,-1),(2,3,2),lambda f,x,y,w,h: rgb('#dfe5ee')); C('ar3','arw_',(-7.5,17,-.5),(3,3,1),lambda *a: rgb('#ffffff'))
    # 방패: 팔을 앞으로 들면 앞을 가린다
    G('guard_','left_arm',(-6,11,0)); C('gd','guard_',(-12,9,-11),(12,1,22),lambda f,x,y,w,h: cl(NE,4) if f in('up','down') and(x in(0,w-1) or y in(0,h-1)) else lit(ENC[1]) if f=='down' and abs(x-5.5)+abs(y-10.5)<3 else cl(BRN,2.4-(x%4==3)+m.n(.2)*.6)); C('gh','guard_',(-7,10,-3),(2,2,6),lambda *a: BRN[1])
    w=lambda L,fn,n=8:{R:wv(L,fn,n)}; run=lambda L,a:dict(right_leg=w(L,lambda u:(a*sn(u),0,0)),left_leg=w(L,lambda u:(-a*sn(u),0,0)))
    kn=dict(right_leg=[(0,0,0)]*2,left_leg=[(0,0,0)]*2)
    def an(n,L,**t): m.anim[n]=dict(length=L,tracks=t)
    an('idle',3,right_arm=w(3,lambda u:(8+2*sn(u),0,3)),left_arm=w(3,lambda u:(12-2*sn(u),0,-3)),head=w(3,lambda u:(0,5*sn(u),0)),body=w(3,lambda u:(-1+sn(u),0,0)))
    an('walk',.7,**run(.7,40),right_arm=w(.7,lambda u:(-36*sn(u)+10,0,2)),left_arm=w(.7,lambda u:(36*sn(u),0,-2)),body=w(.7,lambda u:(-4,4*sn(u),0)))
    an('heavy',1.8,**run(1.8,20),right_arm=w(1.8,lambda u:(10-10*sn(u),0,8)),left_arm=w(1.8,lambda u:(10+10*sn(u),0,-8)),body={R:wv(1.8,lambda u:(-24+3*sn(2*u),0,4*sn(u))),P:wv(1.8,lambda u:(0,-.6+.5*sn(2*u),0))},head=w(1.8,lambda u:(-8+4*sn(2*u),0,-3*sn(u))))
    an('hit',.6,right_arm={R:key(((0,30,0,0),(.2,150,0,10),(.34,46,-24,0),(.6,30,0,0)))},body={R:key(((0,0,0,0),(.2,0,-14,0),(.34,-6,16,0),(.6,0,0,0)))},left_arm={R:key(((0,10,0,0),(.2,-14,0,-10),(.34,24,0,-6),(.6,10,0,0)))})
    an('shove',.7,right_arm={R:key(((0,20,0,0),(.2,40,0,10),(.34,96,0,-6),(.46,94,0,-6),(.7,20,0,0)))},left_arm={R:key(((0,20,0,0),(.2,40,0,-10),(.34,96,0,6),(.46,94,0,6),(.7,20,0,0)))},body={R:key(((0,0,0,0),(.2,10,0,0),(.34,-18,0,0),(.46,-16,0,0),(.7,0,0,0)))})
    an('hurt',.5,body={R:key(((0,0,0,0),(.1,22,0,8),(.5,0,0,0)))},right_arm={R:key(((0,10,0,0),(.1,-20,0,40),(.5,10,0,0)))},left_arm={R:key(((0,0,0,0),(.1,-20,0,-40),(.5,0,0,0)))})
    # 붙들려 발버둥친다
    an('bound',.8,right_arm=w(.8,lambda u:(20+16*sn(u),0,30+12*sn(2*u))),left_arm=w(.8,lambda u:(20-16*sn(u),0,-30+12*sn(2*u+1))),body=w(.8,lambda u:(-6+5*sn(2*u),10*sn(u),6*sn(u))),head=w(.8,lambda u:(10*sn(u),14*sn(u+1),0)),**run(.8,12))
    # 웅크리고 고개 숙이기 (Shift)
    an('sneak',3,right_arm=w(3,lambda u:(-10+sn(u),0,4)),left_arm=w(3,lambda u:(-10-sn(u),0,-4)),body={R:wv(3,lambda u:(-30+sn(u),0,0)),P:wv(3,lambda u:(0,-1.6,3))},head=w(3,lambda u:(-22+1.5*sn(u),0,0)),right_leg={P:wv(3,lambda u:(0,-.2,3))},left_leg={P:wv(3,lambda u:(0,-.2,3))})
    # 무릎 꿇고 엎드리기
    an('kneel',3,right_arm=w(3,lambda u:(62+sn(u),-20,0)),left_arm=w(3,lambda u:(62+sn(u),20,0)),body={R:wv(3,lambda u:(-34+1.2*sn(u),0,0)),P:wv(3,lambda u:(0,-8.5,2))},head=w(3,lambda u:(-24+sn(u),0,0)),right_leg={R:wv(3,lambda u:(-86,0,3)),P:wv(3,lambda u:(0,-9.4,1))},left_leg={R:wv(3,lambda u:(-86,0,-3)),P:wv(3,lambda u:(0,-9.4,1))})
    # 두 손으로 검을 제단에 꽂는다 / 뽑아 든다
    an('plant',1,right_arm={R:key(((0,20,0,0),(.4,164,-10,0),(.62,60,-24,0),(1,56,-24,0)))},left_arm={R:key(((0,10,0,0),(.4,164,10,0),(.62,60,24,0),(1,56,24,0)))},body={R:key(((0,0,0,0),(.4,12,0,0),(.62,-26,0,0),(1,-24,0,0)))})
    an('raise',2,right_arm=w(2,lambda u:(168+3*sn(u),0,8)),left_arm=w(2,lambda u:(20,0,-20)),head=w(2,lambda u:(16,0,0)),body=w(2,lambda u:(6,0,0)))
    # 눈부심: 팔로 얼굴을 가린다
    an('shield',2,right_arm=w(2,lambda u:(118+3*sn(u),-34,0)),left_arm=w(2,lambda u:(96+3*sn(u),30,0)),body=w(2,lambda u:(12+2*sn(u),0,0)),head=w(2,lambda u:(-16,14,0)),right_leg=w(2,lambda u:(-16,0,0)),left_leg=w(2,lambda u:(16,0,0)))
    # 활 겨누기 / 방패 들기 / 되받아치기 / 뛰어넘기 / 미끄러지기
    an('aim',2,left_arm=w(2,lambda u:(90+sn(u),-34,0)),right_arm=w(2,lambda u:(84+sn(u),-34,26)),body=w(2,lambda u:(0,34+sn(u),0)),head=w(2,lambda u:(0,-32,0)),right_leg=w(2,lambda u:(-14,0,2)),left_leg=w(2,lambda u:(14,0,-2)))
    an('guard',1.6,left_arm=w(1.6,lambda u:(82+2*sn(u),26,0)),right_arm=w(1.6,lambda u:(10,0,16)),body={R:wv(1.6,lambda u:(-8,-10+sn(u),0)),P:wv(1.6,lambda u:(0,-.8,0))},head=w(1.6,lambda u:(4,10,0)),right_leg=w(1.6,lambda u:(-20,0,3)),left_leg=w(1.6,lambda u:(20,0,-3)))
    an('parry',.7,left_arm={R:key(((0,82,26,0),(.1,66,60,0),(.24,104,-30,0),(.42,100,-26,0),(.7,82,26,0)))},right_arm={R:key(((0,10,0,16),(.24,-24,0,34),(.7,10,0,16)))},body={R:key(((0,-8,-10,0),(.1,0,-24,0),(.24,-16,26,0),(.42,-14,22,0),(.7,-8,-10,0)))},right_leg={R:key(((0,-20,0,3),(.7,-20,0,3)))},left_leg={R:key(((0,20,0,-3),(.24,34,0,-3),(.7,20,0,-3)))})
    an('jump',.7,right_arm=w(.7,lambda u:(-30,0,42)),left_arm=w(.7,lambda u:(-30,0,-42)),body=w(.7,lambda u:(-10,0,0)),right_leg=w(.7,lambda u:(54,0,4)),left_leg=w(.7,lambda u:(30,0,-4)))
    an('slide',.8,right_arm=w(.8,lambda u:(-34,0,36)),left_arm=w(.8,lambda u:(-20,0,-40)),body={R:wv(.8,lambda u:(52+sn(u),0,0)),P:wv(.8,lambda u:(0,-9,0))},head=w(.8,lambda u:(-36,0,0)),right_leg={R:wv(.8,lambda u:(84,0,3)),P:wv(.8,lambda u:(0,-9,0))},left_leg={R:wv(.8,lambda u:(72,0,-3)),P:wv(.8,lambda u:(0,-9,0))})
    m.save(OUT)
GLS=ramp('86b4e6 a8d0f6 cce8ff ecf8ff ffffff')
def glasses():
    """빛의 반사 스킬에 쓰는 것들: 떠 있는 거울, 도는 프리즘 기둥, 육각 거울"""
    gd=lambda f,x,y,w,h: cl(GO,round(3+SH[f]*.5+((x+y)%4==1)*.8)); gl=lambda f,x,y,w,h: cl(GO,2.4)
    m=Model('mirror',256,128,seed=8); m.G('root',None,Z); m.G('s','root',(0,24,0))
    pane=lambda f,x,y,w,h: lit(cl(GLS,1+((x+y)%19 in(0,1,2))*2+((x+y)%19==5)*1.4+(y<h*.35)*.7+m.n(.1)*.5)) if f in('north','south') else GO[3]
    m.C('pane','s',(-10,8,-.5),(20,32,1),pane)
    for i,(o,z) in enumerate((((-12,6,-1.5),(3,36,3)),((9,6,-1.5),(3,36,3)),((-9,6,-1.5),(18,3,3)),((-9,39,-1.5),(18,3,3)),((-6,42,-1),(12,3,2)),((-2,45,-1),(4,5,2)),((-3,2,-1),(6,4,2)))): m.C(f'f{i}','s',o,z,gd)
    m.C('sun','s',(-3,40,-2.5),(6,6,1),lambda f,x,y,w,h: lit(GO[5]) if 0<x<5 and 0<y<5 else GO[2])
    fe=lambda f,x,y,w,h: None if y>h-1-(x%2)*2 else lit(cl(WH,4-(y>h*.7)*1+(x==0)))
    for sg in(-1,1):
        for i,(y,a,L) in enumerate(((36,58,18),(30,84,15),(24,108,12))): n=f'w{sg}{i}'; m.G(n,'s',(sg*11,y,0),(0,0,sg*(180-a))); m.C(n,n,(sg*11-2,y-L,-.5),(4,L,1),fe,share=f'w{i}')
    m.anim=dict(idle=dict(length=1,tracks={})); m.save(OUT)
    # 프리즘 기둥: 단은 서 있고 위쪽 수정과 황금 화살표만 돈다
    m=Model('prism',256,128,seed=8); m.G('root',None,Z); mb=lambda b:(lambda f,x,y,w,h: cl(WH,round(b+SH[f]*.6-((x*3+y*5)%17==0))))
    for n,o,z,p in(('a',(-11,0,-11),(22,3,22),mb(3.6)),('b',(-7,3,-7),(14,10,14),mb(4.1)),('c',(-9,13,-9),(18,3,18),gd)): m.C(n,'root',o,z,p)
    m.G('s','root',(0,16,0)); m.C('ring','s',(-6,16,-6),(12,2,12),gd); m.C('ptr','s',(-2,16,-15),(4,2,9),lambda f,x,y,w,h: lit(GO[5]) if f=='up' else GO[4]); m.C('tip','s',(-1,16,-18),(2,2,3),lambda *a: lit(GO[5]))
    cr=lambda f,x,y,w,h: lit(cl(GLS,1.4+(x in(1,2))*2+(x==w-1)*-1+(f=='north')*.6+(y<3)+m.n(.15)*.5))
    m.C('k0','s',(-5,18,-5),(10,24,10),cr); m.C('k2','s',(-3,42,-3),(6,6,6),cr); m.C('k3','s',(-1,48,-1),(2,5,2),cr)
    m.G('d','s',(0,18,0),(0,45,0)); m.C('k1','d',(-5,20,-5),(10,20,10),cr)
    for sg in(-1,1): m.C(f'h{sg}','s',(sg*8-1,16,-1),(2,28,2),gd,share='h')
    m.C('hb','s',(-9,44,-1),(18,2,2),gd); m.anim=dict(idle=dict(length=1,tracks={})); m.save(OUT)
    # 심판경: 황금 테를 두른 육각 거울
    m=Model('hexa',256,128,seed=8); m.G('root',None,Z); m.G('s','root',(0,28,0))
    def hx(f,x,y,w,h):
        if f not in('north','south'): return None
        a,b=abs(x-27.5),abs(y-24.5); d=max(b/24.5,(a*.866+b*.5)/24.5)
        if d>1: return None
        if d>.9: return cl(GO,3+((x+y)%5==0)*1.5)
        if .8<d<.84: return lit(GO[5])
        if min(b,abs(a*.866-b*.5),abs(a*.866+b*.5))<.55 or .4<d<.45: return lit(GO[4])
        return lit(cl(GLS,1.2+((x+y)%23 in(0,1,2,3))*2+(1-d)*1.2))
    m.C('h','s',(-28,3,-1),(56,50,2),hx); m.C('g','s',(-4,24,-2.5),(8,8,5),lambda f,x,y,w,h: lit(GO[5]) if 1<=x<w-1 and 1<=y<h-1 else GO[3])
    m.anim=dict(idle=dict(length=1,tracks={})); m.save(OUT)
TOT=["..gggg..",".gggggg.",".gkggkg.",".ggkkgg.","gGggggGg","g.gYYg.g","..gYYg..","..gggg..","..gggg..","...gg..."]
def totem_box(C,g,at,k):
    x,y,z=at; pal=dict(g=GO[3],G=GO[2],k=rgb('#3c7c4c'),Y=lit(GO[5])); C('tt',g,(x-4,y-5,z-1),(8,10,2),lambda f,i,j,w,h: (pal[TOT[j][i]] if TOT[j][i]!='.' else None) if f in('north','south') else None if f in('up','down') or f in('east','west') and TOT[j][0 if f=='east' else 7]=='.' else GO[2],-.4)
def props():
    m=Model('totem',64,64,seed=4); m.G('root',None,Z); m.G('t','root',(0,6,0)); totem_box(m.C,'t',(0,6,0),1); m.anim=dict(idle=dict(length=1,tracks={})); m.save(OUT)
    # 속죄의 제단: 흰 돌단, 위에 검을 꽂는 홈, 앞에는 무릎 꿇는 방석
    m=Model('altar',256,128,seed=6); m.G('root',None,Z); mb=lambda b=3.9:(lambda f,x,y,w,h: cl(WH,round(b+SH[f]*.6-((x*3+y*5)%17==0)*1))); gd=lambda f,x,y,w,h: cl(GO,round(3+SH[f]*.5+(x%4==1)*.8))
    for n,o,z,p in(('s0',(-18,0,-12),(36,3,28),mb(3.4)),('s1',(-14,3,-6),(28,3,20),mb(3.7)),('b',(-10,6,-2),(20,13,12),m.on(mb(4),'north',SUN,dict(g=lit(GO[3]),Y=lit(GO[5])),6,3)),('t0',(-12,19,-4),(24,2,16),gd),('t1',(-12,21,-4),(24,2,16),mb(4.4)),('cu',(-7,3,-11),(14,2,5),lambda f,x,y,w,h: cl(DAWN,4-(f!='up')+(x in(0,w-1))*-2))): m.C(n,'root',o,z,p)
    m.C('slot','root',(-3,23,2),(6,1,4),lambda f,x,y,w,h: lit(GO[5]) if f=='up' and 0<x<w-1 and 0<y<h-1 else cl(GO,3))
    for s in(-1,1): m.C(f'pl{s}','root',(s*11-1.5,6,-3.5),(3,13,3),gd); m.C(f'cd{s}','root',(s*9-1,23,6),(2,5,2),mb(4.4)); m.C(f'cf{s}','root',(s*9-1,28,6),(2,3,2),lambda f,x,y,w,h: lit(GO[5] if y>0 else GO[4]))
    m.G('sword','root',(0,24,4)); m.C('b0','sword',(-1,24,3.5),(2,9,1),lambda f,x,y,w,h: lit(ENC[2]) if (y*3+x)%7==0 else cl(NE,4+x*.9)); m.C('b1','sword',(-2.5,33,3),(5,1,2),lambda *a: NE[3]); m.C('b2','sword',(-.5,34,3.5),(1,5,1),lambda *a: BRN[2])
    m.anim=dict(idle=dict(length=1,tracks={})); m.save(OUT)
    # 대성당의 종 (두 배 촘촘)
    m=Model('bigbell',256,128,seed=6); m.G('root',None,Z); m.G('sw','root',(0,70,0)); G_=lambda b=2.9:(lambda f,x,y,w,h: cl(GO,round(b+SH[f]*.5+(x in(2,3))*1.3-(x>w-4)*.8-(y==h-1)*.7+(y==0)*.6)))
    for n,o,z,b in(('h',(-3,64,-3),(6,8,6),3),('a',(-9,54,-9),(18,10,18),3),('b',(-12,36,-12),(24,18,24),2.9),('d',(-15,26,-15),(30,10,30),2.9),('e',(-19,21,-19),(38,5,38),3.3)): m.C(n,'sw',o,z,m.on(G_(b),'north',["....g....","..g.g.g..","...ggg...",".gggYggg.","ggYYYYYgg",".gggYggg.","...ggg...","..g.g.g..","....g...."],dict(g=lit(GO[4]),Y=lit(GO[5])),7,4) if n=='b' else G_(b))
    m.G('cl','sw',(0,40,0)); m.C('cl','cl',(-3,13,-3),(6,10,6),G_(2.2)); m.anim=dict(idle=dict(length=1,tracks={})); m.save(OUT)
    # 결백의 파편: 신의 눈물이 굳은 순백의 조각
    m=Model('shard',64,64,seed=6); IC=ramp('a8c8f0 cfe2fb eaf4ff ffffff'); m.G('root',None,Z); m.G('s','root',(0,12,0),(0,0,8)); ic=lambda f,x,y,w,h: lit(cl(IC,1.5+(x>w/2)*.9+(f=='north')*.6+(y==0)+m.n(.35)*.8))
    for i,(o,z) in enumerate((((-3,4,-2),(6,14,4)),((-2,1,-1.5),(4,20,3)),((-1,-2,-1),(2,27,2)),((-4,8,-1),(8,6,2)))): m.C(f's{i}','s',o,z,ic)
    for i,(x,y,r) in enumerate(((-8,8,20),(7,14,-24),(6,3,30))): m.G(f'c{i}','root',(x,y,0),(0,0,r)); m.C(f'c{i}',f'c{i}',(x-1,y-3,-1),(2,6,2),ic,share='c')
    m.anim=dict(idle=dict(length=1,tracks={})); m.save(OUT)
SOUL=ramp('9cc4f0 c4def8 e4f1ff ffffff')
def ghost(name,parts,legs,fl=1):
    """순백의 영혼. 다리 끝은 흩어진다"""
    m=Model('soul_'+name,128,128,seed=9); m.G('root',None,Z); m.G('fig','root',Z); so=lambda f,x,y,w,h: lit(cl(SOUL,round(2.3+SH[f]*.5+m.n(.3)*.7+(y==0)*.5)))
    for n,g,o,z,eyes in parts:
        if g not in[q['name'] for q in m.groups]: m.G(g,'fig',(o[0]+z[0]/2,o[1]+(z[1]/2 if g=='head' else z[1]),o[2]+(z[2] if g=='head' else z[2]/2)))
        m.C(n,g,o,z,(lambda f,x,y,w,h,eyes=eyes: lit(rgb('#5a86c8')) if f=='north' and (x,y) in eyes else so(f,x,y,w,h)))
    for i,(x,z,h,w) in enumerate(legs): m.G(f'leg{i}','fig',(x,h,z)); m.C(f'leg{i}',f'leg{i}',(x-w/2,0,z-w/2),(w,h,w),lambda f,x,y,w,h: None if f=='down' or y>h*.45 and (x*5+y*7)%4<(y-h*.45)/h*7 else so(f,x,y,w,h),share='leg')
    t={'fig':{P:wv(3,lambda u:(0,3+1.6*sn(u),0)),R:wv(3,lambda u:(3*sn(u),0,3*sn(u+1)))},'head':{R:wv(3,lambda u:(-6+5*sn(u),0,0))}}
    for i in range(len(legs)): t[f'leg{i}']={R:wv(3,lambda u:(10*sn(u+i*1.6),0,0))}
    m.anim=dict(idle=dict(length=3,tracks={k:v for k,v in t.items() if k in{g['name'] for g in m.groups}})); m.save(OUT)
def ghosts():
    L4=lambda x,z,h,w=4:[(x,z,h,w),(-x,z,h,w),(x,-z,h,w),(-x,-z,h,w)]
    ghost('sheep',[('b','bd',(-6,11,-8),(12,12,16),()),('h','head',(-3,17,-14),(6,6,8),((0,2),(5,2)))],L4(3,5,12)); ghost('cow',[('b','bd',(-6,11,-9),(12,10,18),()),('h','head',(-4,16,-15),(8,8,6),((0,3),(7,3))),('o1','head',(-6,22,-12),(2,3,1),()),('o2','head',(4,22,-12),(2,3,1),())],L4(4,6,12))
    ghost('pig',[('b','bd',(-5,6,-8),(10,8,16),()),('h','head',(-4,8,-14),(8,8,8),((0,3),(7,3))),('n','head',(-2,9,-15),(4,3,1),((0,1),(3,1)))],L4(3,5,6)); ghost('chicken',[('b','bd',(-3,5,-4),(6,6,8),()),('h','head',(-2,9,-6),(4,6,3),((0,2),(3,2))),('k','head',(-2,11,-8),(4,2,2),()),('w1','bd',(3,7,-3),(1,4,6),()),('w2','bd',(-4,7,-3),(1,4,6),())],[(1.5,0,5,1),(-1.5,0,5,1)])
    ghost('zombie',[('h','head',(-4,24,-4),(8,8,8),((1,4),(2,4),(5,4),(6,4))),('b','bd',(-4,12,-2),(8,12,4),()),('a1','bd',(4,18,-10),(4,4,12),()),('a2','bd',(-8,18,-10),(4,4,12),())],[(2,0,12,4),(-2,0,12,4)])
if __name__=='__main__': sinner(); props(); glasses(); ghosts()
