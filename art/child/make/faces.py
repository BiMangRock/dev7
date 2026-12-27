"""아기 클로리스의 얼굴. 몸보다 두 배 촘촘한 그림(28x20)을 그려서 얼굴 뼈를 0.5배로 줄여 붙인다.
make(모습, 표정) → 20줄 28칸의 색(None은 비움). 미리 보기: python3 faces.py 결과.png"""
from boxkit import *
import math
clamp=lambda a,b,v: max(a,min(b,v))
W_,H_=28,20
mix=lambda a,b,k: tuple(int(a[i]+(b[i]-a[i])*k) for i in range(3))
C=lambda q: tuple(int(q[i:i+2],16) for i in(0,2,4))
#        살, 살 그늘, 볼, 눈썹, 눈동자(위, 가운데, 아래, 맨 아래 빛), 입, 눈 모양
LOOK=dict(
 red=('fff0e6','f0b8ac','ff8c98','4a0c1c',('5c0820','b81848','f8588c','ffc0cc'),'b03850','sharp'),
 yellow=('fff4e2','ecc49c','ffa088','5c3410',('5c2c08','b86c10','f8b828','fff0a0'),'b85440','soft'),
 tree=('faead0','d8b08c','f0a078','3c2416',('0c3c28','1c7c48','58c060','d4f898'),'a05444','calm'),
 wither=('f2eef6','b8a8c4','c888c0','180c20',('3c0834','981c74','f048b8','ffc8f0'),'7c1c5c','sly'),
 rainbow=('fff2ea','f0c0bc','ffa0b4','5c3c78',('4c2c98','4c78e8','48d0e8','c8ffd8'),'c05078','round'),
 rage=('fff4f0','e8b4b0','f06868','3c0610',('480008','b80c14','ff4820','ffd868'),'980c20','fierce'),
 baby=('fff0ea','f0bcb8','ff94a8','5a1838',('0c4c44','1c8c74','48d0a8','c8ffe0'),'b83c58','round'),
 babyfire=('ffeedc','f0b490','ff8458','4a0c18',('6c0c08','c83010','ff8c28','ffe48c'),'b03020','round'),
 tot=('c4f0b0','84cc88','ff94ac','1c4030',('0c3c30','1c7c58','48c890','c8ffd8'),'a83c50','bead'),
 totfire=('ffd8b0','f0a068','ff7850','4a0c18',('5c0c08','b42810','ff8428','ffe08c'),'a82c20','bead'))
# 왼쪽 눈(10칸x10줄). K 속눈썹, k 옅은 속눈썹, c 쌍꺼풀, R 눈동자 테두리, I 눈동자, P 동공, W 흰자, s 흰자 그늘
EYE=dict(
 round=["...KKKKK..",".KKKKKKKK.","KKsRRRRRKK",".KsRIIIIRK","..WRIPPIRs","..WRIPPIRW","..WRIPPIRW","..WRIIIIRW","...RIIIIR.","....kkkk.."],
 sharp=["K..KKKKK..","KKKKKKKKK.",".KKsRRRRKK","..KRIIIIRK","..WRIPPIRs","..WRIPPIRW","..WRIPPIRW","...RIIIIR.","....RIIR..",".....kk..."],
 soft=["...KKKKK..","..KKKKKKK.",".KKRRRRRKK","KKsRIIIIRK","KKWRIPPIRs",".KWRIPPIRW","..WRIPPIRW","..WRIIIIRW","...RIIIIR.","...kkkkk.."],
 calm=["...ccccc..","..........","..KKKKKKK.",".KKKKKKKKK","KKsRIPPIRK","..WRIPPIRs","..WRIPPIRW","..WRIIIIRW","...RIIIIR.","....kkkk.."],
 sly=["..cccccc..","K.........","KKKKKKKKKK",".KKKKKKKKK","..sRIPPIRs","..WRIPPIRW","..WRIPPIRW","...RIIIIR.","....RIIR..",".....kk..."],
 bead=["...KKKK...","..KKKKKK..",".KRRRRRRK.",".KRIPPIRK.",".KRIPPIRK.",".KRIPPIRK.",".KRIIIIRK.",".KIIIIIIK.","..KIIIIK..","...KKKK..."],
 fierce=["KK........","KKKKK.....",".KKKKKKK..","..KRRKKKKK","..WRIPPRKK","..WRIPPIRs","..WRIPPIRW","...RIIIIR.","....RIIR..",".....kk..."],
 brave=["KK........","KKKKKK....",".KKKKKKKK.","..sRRRKKKK","..WRIPPIRK","..WRIPPIRs","..WRIPPIRW","..WRIIIIRW","...RIIIR..","....kkk..."],
 weep=["..........","....KKKKK.",".KKKKKKKKK","KKsRRRRRKK","..WRIPPIRs","..WRIPPIRW","..WRIPPIRW","..WLIIIILW","..WLLLLLLW","...kkkkkk."],
 arc=["..........","..........","...KKKK...",".KKKKKKKK.","KKK....KKK","KK......KK","..........","..........","..........",".........."],
 shut=["..........","..........","..........","..........","K........K","KK......KK",".KKKKKKKK.","..KKKKKK..",".k..k...k.",".........."],
 ouch=["..........","..........","KKK.......",".KKKKK....","....KKKKK.",".KKKKK....","KKK.......","..........","..........",".........."])
MOUTH=dict(
 smile=["m....m",".mmmm.","..ss.."], calm=[".mmmmm..","..sss..."], tiny=["m..mm..m",".mm..mm."],
 happy=["mmmmmmmm","moWWWWom",".mnnnnm.","..mnnm.."], brave=[".......m","mmmmmmm.",".sssss.."], fang=["..mmmm..",".mW...m.","..sss..."],
 sly=["........m",".......mm","mmmmmmmm.","..W.sss.."], cry=["..mm..",".moom.","monnom",".mmmm."], ouch=[".mm..mm.","m..mm..m"])
#         눈, 입, 눈썹(안쪽이 올라감 +, 내려감 -), 눈물
EXPR=dict(smile=(None,'smile',0,0),calm=(None,'calm',0,0),smirk=(None,'sly',-1,0),angry=(None,'fang',-2,0),happy=('arc','happy',1,0),shut=('shut','smile',0,0),brave=('brave','brave',-2,0),cry=('weep','cry',2,1),hurt=('ouch','ouch',2,0))
def make(who,expr,drop=0,close=0):
    """drop: 아래로 내리는 줄 수. close: 두 눈을 가운데로 모으는 칸 수"""
    skin,shade,cheek,brow,iris,lip,shape=LOOK[who]; skin,shade,cheek,brow,lip=map(C,(skin,shade,cheek,brow,lip)); D,M,L,G=map(C,iris)
    e,mo,bw,tear=EXPR[expr]; e=e or shape
    if who[:3] in('bab','tot') and expr=='smile': mo='tiny'
    if e=='brave' and shape=='fierce': e='fierce'
    A=[[None]*W_ for _ in range(H_)]; Y=4+drop
    def put(x,y,c,glow=0,k=1):
        if 0<=x<W_ and 0<=y<H_:
            if k<1: c=mix((A[y][x] or skin)[:3],c,k)
            A[y][x]=lit(tuple(c)) if glow else tuple(c)[:3]
    # 볼: 가운데가 짙고 가장자리로 옅어지는 붉은빛
    for y in range(H_):
        for x in range(W_):
            for q in(0,1):
                cx=5+close if q==0 else W_-6-close; r=math.hypot((x-cx)/4.2,(y-(Y+10.4))/2.3)
                if r<1: put(x,y,cheek,0,.6*(1-r*r)+.1)
    # 앞머리 그늘과 턱 그늘
    for x in range(W_ if shape!='bead' else 0):
        for y in range(0,Y-1+(x*7%5<2)): put(x,y,shade,0,.42)
        d=min(x,W_-1-x)
        for y in range(H_-3,H_):
            if d<(y-(H_-4))*1.1-.4: put(x,y,shade,0,.55)
    if shape!='bead': put(13,Y+9,shade,0,.75); put(14,Y+9,shade,0,.5)
    # 눈
    rows=EYE[e]; top=next(j for j,r in enumerate(rows) if 'R' in r) if any('R' in r for r in rows) else 0
    for q in(0,1):
        x0=1+close if q==0 else W_-11-close
        if who=='wither' and expr=='smirk' and q==0: pass
        for j,r in enumerate(rows):
            for i,ch in enumerate(r):
                x=x0+(i if q==0 else 9-i); y=Y+j
                if ch=='.': continue
                v=clamp(0,1,(j-top)/6.); g=mix(D,M,v/.4) if v<.4 else mix(M,L,(v-.4)/.45) if v<.85 else mix(L,G,(v-.85)/.15*.7)
                if ch=='K': put(x,y,mix(brow,D,.25) if j>1 and i in(0,9) else brow)
                elif ch=='k': put(x,y,brow,0,.4)
                elif ch=='c': put(x,y,shade,0,.9)
                elif ch=='W': put(x,y,(255,255,255),1)
                elif ch=='s': put(x,y,mix((255,255,255),mix(shade,D,.2),.45))
                elif ch=='R': put(x,y,mix(g,D,.62))
                elif ch=='P': put(x,y,mix(D,(10,4,12),.45) if v<.62 else mix(g,D,.45))
                elif ch=='I': put(x,y,g,v>.45)
                elif ch=='L': put(x,y,mix(G,(200,240,255),.55),1)
        if any('R' in r for r in rows):   # 반짝임은 두 눈 모두 같은 쪽에
            hx=x0+(3 if e=='bead' else 4 if q==0 else 2); hy=Y+top+1+(e in('fierce','brave','sly'))
            for a,b in((0,0),(1,0),(0,1),(1,1))+(((0,2),) if e in('round','soft','weep') else ()): put(hx+a,hy+b,(255,255,255),1)
            put(hx+3,Y+7-(e in('sharp','fierce','sly')),(255,255,255),1); put(hx+2,Y+7,G,1)
            if who=='rainbow': put(hx+3,hy+2,C('ff9cd8'),1); put(hx+2,hy+4,C('ffe878'),1)
    # 눈썹
    for q in(0,1):
        for i in range(7):
            x=(3+close+i) if q==0 else W_-4-close-i; y=Y-2-round(bw*(i-3)/5) - (0 if 0<i<6 else 0)
            if 0<=y<Y+3 and e not in('fierce','brave') and shape!='bead': put(x,y,mix(brow,cheek,.25),0,.9 if 0<i<6 else .5)
    # 입
    for j,r in enumerate(MOUTH[mo]):
        for i,ch in enumerate(r):
            x=W_//2-len(r)//2+i; y=Y+11+j-(len(MOUTH[mo])>3)
            if ch=='m': put(x,y,lip)
            elif ch=='o': put(x,y,mix(lip,(40,0,20),.6))
            elif ch=='n': put(x,y,mix(cheek,(255,120,140),.5))
            elif ch=='W': put(x,y,(255,255,255))
            elif ch=='s': put(x,y,shade,0,.6)
    # 모습마다 다른 작은 무늬
    if who=='rage':
        for q in(0,1):
            x=5 if q==0 else 22
            for j,c in enumerate(('e01828','e01828','ffc860')): put(x,Y+10+j,C(c),1)
            put(x+(-1 if q==0 else 1),Y+10,C('e01828'),1)
    if who=='wither':
        for x,y in((22,10),(21,11),(22,11),(23,11),(22,12)): put(x,Y+y,C('d8389c'),1)
    if who=='rainbow':
        for x,y,c in((3,10,'fff0a0'),(24,10,'a8e8ff')): put(x,Y+y,C(c),1)
    if tear:   # 눈물 줄기와 방울
        T1,T2=C('58b4f8'),C('b8e8ff')
        for q in(0,1):
            for j in range(9,15):
                x=(4+close+(j>11)*-1) if q==0 else W_-5-close+(j>11); put(x,Y+j,T1); put(x+(1 if q==0 else -1),Y+j,T2 if j%3 else T1)
    return A
# ---- 다 자란 어른의 얼굴(24x22). 눈이 가늘고 길며, 속눈썹이 바깥으로 뻗고, 입술에 색이 있다 ----
GW,GH=24,22
EYEG=dict(
 round=["...KKKK.",".KKKKKKK","KKsRRRRK","K.WRPPRs","..WRPPRW","..WRIIRW","...RIIR.","....kk.."],
 sharp=["K..KKKK.","KKKKKKKK",".KKRRRRK","..WRPPRs","..WRPPRW","...RIIR.","....kk..","........"],
 soft=["..ccccc.","..KKKKK.",".KKKKKKK","KKsRPPRK","K.WRPPRW","..WRIIRW","...RIIR.","...kkk.."],
 calm=["..cccc..","........",".KKKKKK.","KKKKKKKK","K.sRPPRs","..WRPPRW","...RIIR.","....kk.."],
 sly=["..ccccc.","K.......","KKKKKKKK",".KKKKKKK","..sRPPRs","..WRPPRW","...RIIR.","....kk.."],
 fierce=["KK......","KKKK....",".KKKKKK.","..sRRKKK","..WRPPRK","..WRPPRW","...RIIR.","....kk.."],
 brave=["KK......","KKKKK...",".KKKKKKK","..sRRRKK","..WRPPRs","..WRPPRW","...RIIR.","....kk.."],
 weep=["........","....KKK.",".KKKKKKK","KKsRPPRK","..WRPPRW","..WLIILW","..LLLLLL","...kkkk."],
 arc=["........","........","...KKK..",".KKKKKKK","KK....KK","K.......","........","........"],
 shut=["........","........","........","K.......","KK....KK",".KKKKKK.",".k.kk.k.","........"],
 ouch=["........","KK......",".KKKK...","...KKKK.",".KKKK...","KK......","........","........"])
MOUTHG=dict(smile=["m....m",".mmmm.","..ll.."],calm=[".mmmm.","..ll.."],happy=["mmmmmm","mWWWWm",".mnnm.","..ll.."],brave=[".....m","mmmmm.",".lll.."],fang=[".mmmm.","mW..Wm","..ll.."],sly=["......m","mmmmmm.","..lll.."],cry=[".mm.","mnnm","mllm"],ouch=[".mm.m.","m..m.."])
def make_g(who,expr):
    skin,shade,cheek,brow,iris,lip,shape=LOOK[who]; skin,shade,cheek,brow,lip=map(C,(skin,shade,cheek,brow,lip)); D,M,L,G=map(C,iris)
    e,mo,bw,tear=EXPR[expr]; e=e or shape; e='fierce' if e=='brave' and shape=='fierce' else e
    A=[[None]*GW for _ in range(GH)]; Y=6
    def put(x,y,c,glow=0,k=1):
        if 0<=x<GW and 0<=y<GH:
            if k<1: c=mix((A[y][x] or skin)[:3],c,k)
            A[y][x]=lit(tuple(c)) if glow else tuple(c)[:3]
    for y in range(GH):
        for x in range(GW):
            for cx in(4.5,GW-5.5):
                r=math.hypot((x-cx)/3.6,(y-(Y+8.6))/1.7)
                if r<1: put(x,y,cheek,0,.42*(1-r*r)+.05)
    for x in range(GW):   # 앞머리 그늘, 갸름한 턱선
        for y in range(0,3+(x*7%5<2)): put(x,y,shade,0,.4)
        d=min(x,GW-1-x)
        for y in range(GH-6,GH):
            if d<(y-(GH-7))*.8-.6: put(x,y,shade,0,.6)
    put(11,Y+8,shade,0,.55); put(12,Y+9,shade,0,.9); put(11,Y+9,shade,0,.7)
    rows=EYEG[e]; top=next((j for j,r in enumerate(rows) if 'R' in r),0); op=any('R' in r for r in rows)
    for q in(0,1):
        X=lambda i: 2+i if q==0 else GW-3-i
        for j,r in enumerate(rows):
            for i,ch in enumerate(r):
                x,y=X(i),Y+j; v=clamp(0,1,.12+(j-top)/3.6); g=mix(D,M,v/.4) if v<.4 else mix(M,L,(v-.4)/.6)
                if ch=='K': put(x,y,brow)
                elif ch=='k': put(x,y,brow,0,.35)
                elif ch=='c': put(x,y,shade,0,.95)
                elif ch=='W': put(x,y,(255,255,255),1)
                elif ch=='s': put(x,y,mix((255,255,255),shade,.5))
                elif ch=='R': put(x,y,mix(g,D,.6))
                elif ch=='P': put(x,y,mix(D,M,.2) if v<.5 else mix(g,D,.3))
                elif ch=='I': put(x,y,mix(g,G,.35),1)
                elif ch=='L': put(x,y,mix(G,(200,240,255),.55),1)
        if op:
            hy=Y+next(j for j,r in enumerate(rows) if 'P' in r); hx=X(4 if q==0 else 5); put(hx,hy,(255,255,255),1); put(hx,hy+1,(255,255,255),1); put(X(5 if q==0 else 4),hy+2,G,1)
            if who=='rainbow': put(hx+1,hy+1,C('ff9cd8'),1)
        for i in range(7):   # 가늘고 긴 눈썹
            y=Y-2-round(bw*(i-3)/4)+(1 if i==0 else 0)
            if e not in('fierce','brave'): put(X(i),y,mix(brow,cheek,.2),0,.85 if i>1 else .5)
            else: put(X(i),Y-3+round(i*.45),brow,0,.8)
    red_=mix(lip,cheek,.35); M_=MOUTHG[mo]
    for j,r in enumerate(M_):
        for i,ch in enumerate(r):
            x=GW//2-len(r)//2+i; y=Y+11+j-(len(M_)>3)
            c=dict(m=lip,l=mix(red_,(255,190,190),.3),n=mix(cheek,(255,120,140),.5),W=(255,255,255)).get(ch)
            if c: put(x,y,c)
    if who=='rage':
        for x in(4,19): [put(x,Y+9+j,C(c),1) for j,c in enumerate(('e01828','e01828','ffc860'))]
    if who=='wither':
        put(17,Y+11,brow)   # 입가의 점
        for x,y in((19,8),(18,9),(20,9),(19,10),(19,9)): put(x,Y+y,C('d8389c'),1)
    if who=='rainbow':
        for x,c in((3,'fff0a0'),(20,'a8e8ff')): put(x,Y+8,C(c),1)
    if who=='tree':
        for x in(11,12): put(x,Y-3,C('8ccc5c'),1)
        put(11,Y-4,C('d4f898'),1)
    if tear:
        for q in(0,1):
            for j in range(7,13): x=4 if q==0 else GW-5; put(x,Y+j,C('58b4f8')); put(x+(1 if q==0 else -1),Y+j,C('b8e8ff'))
    return A
def attach(s,bone,parent,who,expr,at,drop=0,close=0,share=None,grown=False):
    """at: 얼굴 그림 위쪽 가운데의 자리(x, y, z). 뼈를 0.5배로 줄여야 제 크기가 된다"""
    x,y,z=at; A=make_g(who,expr) if grown else make(who,expr,drop,close); W,H=(GW,GH) if grown else (W_,H_); s.G(bone,parent,at); s.k+=1
    s.m.C('face_'+bone,bone,(x-W/2,y-H,z),(W,H,0),lambda f,i,j,w,h: None if f!='north' else A[j][i],0,share)
ON,OFF=.5,.005
if __name__=='__main__':
    import sys
    from PIL import Image
    names=list(LOOK); ex=list(EXPR); S=7; im=Image.new('RGB',(len(ex)*(W_+3)*S,len(names)*(H_+2)*S),(150,190,220)); 
    for b,n in enumerate(names):
        for a,e in enumerate(ex):
            A=make(n,e,*((2,1) if n.startswith('baby') else (0,0)))
            for y in range(H_):
                for x in range(W_): im.paste((A[y][x] or C(LOOK[n][0]))[:3],((a*(W_+3)+x)*S,(b*(H_+2)+y)*S,(a*(W_+3)+x+1)*S,(b*(H_+2)+y+1)*S))
    im.save(sys.argv[1])
    if len(sys.argv)>2:   # 어른 얼굴도: python3 faces.py 아기.png 어른.png
        im=Image.new('RGB',(len(ex)*(GW+3)*S,6*(GH+2)*S),(150,190,220))
        for b,n in enumerate(names[:6]):
            for a,e in enumerate(ex):
                A=make_g(n,e)
                for y in range(GH):
                    for x in range(GW): im.paste((A[y][x] or C(LOOK[n][0]))[:3],((a*(GW+3)+x)*S,(b*(GH+2)+y)*S,(a*(GW+3)+x+1)*S,(b*(GH+2)+y+1)*S))
        im.save(sys.argv[2])
