"""입체 얼굴. 그림 한 장 대신 눈알, 눈동자, 눈꺼풀, 속눈썹, 눈썹, 코, 입술을 따로 만들고 뼈로 움직인다.
모든 뼈 이름은 x_로 시작한다. x_face의 크기는 늘 0.5다(몸보다 두 배 촘촘한 그림이라서).
표정은 뼈의 자세 묶음이라서 한 표정에서 다른 표정으로 부드럽게 넘어간다. EXPR 표에서 고친다."""
import math
from boxkit import *
from faces import LOOK,C,mix,clamp
#            얼굴 폭, 높이, 눈 가운데, 눈 폭, 눈 높이, 눈 위쪽, 입 자리, 눈동자 폭
SIZE=dict(grown=(30,28,6.5,9,8,12,23.6,7), kid=(30,27,6.6,9,9,12,22.8,7), baby=(30,23,6.7,9,9,6,19,7), tot=(28,20,6.5,6,7,5,15,6))
#          눈꺼풀 닫힘, 바깥쪽 들림(도)
SHAPE=dict(round=(0,0),sharp=(.02,0),soft=(.02,-4),calm=(.2,0),sly=(.2,2),fierce=(.06,3),bead=(0,0))
#   o 눈꺼풀(더함), low 아래 눈꺼풀, by 눈썹 높이, br 눈썹 기울기(안쪽이 올라가면 +), m 입 벌림, w 입 폭, c 입꼬리(왼, 오)
Z=dict(o=0,low=0,by=0,br=0,m=0,w=1,c=(.9,.9),arc=0,ouch=0,tear=0,full=None,tilt=1)
E=lambda **k: {**Z,**k}
EXPR=dict(smile=E(),calm=E(c=(.15,.15),w=.8),smirk=E(c=(.1,1.5),by=.2,br=-6,w=1.1),angry=E(o=.04,by=-.8,br=-17,m=.16,c=(-.9,-.9),w=.95),
 happy=E(full=1,arc=1,low=.5,by=1.1,br=5,m=1,w=1.2,c=(1.3,1.3)),shut=E(full=1,c=(.8,.8)),brave=E(o=.08,by=-.9,br=-15,c=(.2,.9),w=1,tilt=1.5),
 cry=E(low=.45,by=.7,br=20,m=.6,w=.72,c=(-1.1,-1.1),tear=1,tilt=-1),hurt=E(full=1,ouch=1,by=.2,br=14,m=.3,w=.8,c=(-1,-1)))
OFF=.01
# 새싹만 예전 네모 얼굴을 쓰고, 아기부터는 모두 턱이 둥근 얼굴(build_grown)이다. SC는 단계마다의 x_face 크기
SC=dict(grown=.4,kid=.467,baby=.467,tot=.5)
# ---- 다 자란 어른의 얼굴. 청소년까지와 달리 더 촘촘하고(x_face 크기 0.4), 턱이 갸름하고, 눈매가 사람마다 다르다 ----
#  눈매: 위 가장자리와 아래 가장자리(바깥쪽 → 안쪽, 줄 수), 속눈썹 꼬리(바깥으로 나간 칸마다 위로 몇 줄), 눈썹 빛깔, 눈썹 모양(바깥 → 안쪽)
EYES=dict(baby=((2,1,0,0,0,0,0,1,2),(2,1,0,0,0,0,0,1,2),(),'b05070',(2,1,0,0,0,0,1,1)), babyfire=((2,1,0,0,0,0,0,1,2),(2,1,0,0,0,0,0,1,2),(),'a04028',(1,0,0,0,0,0,1,1)), red=((1,0,0,0,0,0,0,1,2),(3,2,1,0,0,0,0,0,1),(0,-1,-2),'7c1c34',(1,0,0,0,0,1,1,2)), yellow=((3,1,0,0,0,0,0,1,2),(2,1,0,0,0,0,0,1,2),(1,0),'946024',(2,1,0,0,0,0,1,1)),
 tree=((2,1,0,0,0,0,1,1,2),(2,1,0,0,0,0,0,1,2),(1,1),'54482c',(1,0,0,0,0,0,1,1)), wither=((1,0,0,0,0,0,1,1,2),(3,1,0,0,0,0,0,1,1),(0,-1,-1),'3c2c50',(0,0,0,0,1,1,2,2)),
 rainbow=((2,1,0,0,0,0,0,1,2),(2,1,0,0,0,0,0,1,2),(1,0),'7c58a4',(2,1,0,0,0,0,0,1)), rage=((0,0,0,0,0,1,1,2,2),(3,2,1,0,0,0,0,0,1),(-1,-2,-3),'7c2834',(0,0,0,0,1,1,2,2)))
def chin(j,CH=None):
    "얼굴 판의 반 폭. 광대 아래부터 턱 끝까지 갸름하게 모인다"
    CH=CH or CHIN['grown']
    for a,(j0,h0) in enumerate(CH[:-1]):
        j1,h1=CH[a+1]
        if j<=j1: return h0+(h1-h0)*max(0,(j-j0)/(j1-j0))
    return CH[-1][1]
# 어릴수록 볼이 통통하고 턱이 짧다
CHIN=dict(grown=((0,15),(16,15),(19,14),(22,12.2),(25,8.6),(27,5)),kid=((0,15),(17,15),(20,14),(22.5,11.8),(24.5,8.8),(26,6)),baby=((0,15),(13,15),(16,14.2),(18.5,12.4),(20.5,9.6),(22,6.8)))
def build_grown(s,parent,who,at,names,hair,size='grown'):
    W,H,ex,ew,eh,ey,my,iw=SIZE[size]; CH=CHIN[size]; skin,shade,cheek,brow,iris,lip,shape=LOOK[who]; skin,shade,cheek,brow,lip=map(C,(skin,shade,cheek,brow,lip)); D,M,L,G=map(C,iris); ax,ay,az=at; top,bot,wing,bc,bs=EYES[who]; bc=C(bc)
    s.face=(who,size,at); ROOT='x_face'; s.G(ROOT,parent,at)
    def bone(n,x,y,f,par=ROOT): s.G('x_'+n,par,(ax+x,ay-y,az-f)); return 'x_'+n
    def box(b,x,y,f,w,h,d,fn,share=None): s.k+=1; s.m.C(f'face{s.k}',b,(ax+x-w/2,ay-y-h,az-f-d),(w,h,d),fn,0,share)
    front=lambda fn:(lambda f,i,j,w,h: fn(i,j,w,h) if f=='north' else None)
    dark=mix(brow,D,.2); warm=mix(shade,cheek,.4); white=(255,255,255)
    def inside(a,j):   # 눈 안쪽인가. a는 가운데에서 잰 거리
        c=int(math.floor(ex+ew/2-a)); r=j-ey
        return 0<=c<ew and top[c]<=r<eh-bot[c]
    def plate(f,i,j,w,h):
        if f!='north': return None
        X=w/2-i-.5; a=abs(X); hw=chin(j,CH)
        if a>hw or inside(a,j): return None
        c=mix(skin,shade,.12*max(0,(8-j)/8)); e=hw-a
        if j>CH[1][0]: c=mix(c,shade,.34 if e<1 else .14 if e<2.2 else 0)
        if j>=H-2: c=mix(c,shade,.2)
        r=math.hypot((a-ex-2.6)/4.2,(j-my+2.4)/2)
        if r<1: c=mix(c,cheek,(.5 if who!='wither' else .34)*(1-r**1.6))
        if any(inside(a+u,j+v) for u,v in((0,-1),(1,0),(-1,0))): c=mix(c,warm,.42)
        if inside(a,j+1) or inside(a,j+2): c=mix(c,warm,.5)       # 눈두덩
        if j==my+3 and a<1.6: c=mix(c,shade,.3)                     # 아랫입술 밑 그늘
        k=j-int(ey+eh)
        if who=='rage' and abs(a-ex-1.4)<.6 and 1<=k<4: return lit(C(('ffc860','e82028','e82028')[k-1]))
        if who=='rage' and abs(X)+abs(j-ey+5.5)*.7<1.7: return lit(C('ff3040' if j>ey-7 else 'ff9080'))
        if who=='wither' and (X,k) in((-9.5,1),(-9.5,3),(-8.5,2),(-10.5,2)): return lit(C('e84cac'))
        if who=='rainbow' and a in(ex+2,ex+4) and k==1+(a>ex+3): return lit(C('ffe890' if a<ex+3 else '90e0ff'))
        if who=='tree' and (a,k) in((ex+1,2),(ex+3,1),(ex+3,3)): return mix(c,C('b87850'),.45)
        if who=='yellow' and (X,j) ==(-5.5,my-.6): return c
        return c
    box(ROOT,0,0,-.14,W,H,1,plate)
    nz=bone('nose',0,ey+eh,1); box(nz,0,ey+eh-1,.5,2,2,1,lambda f,i,j,w,h: mix(shade,cheek,.35) if f=='down' else mix(skin,white,.4) if f=='up' or f=='north' and j==0 else mix(skin,warm,.38 if f=='north' else .3))
    def eye(q,n):
        x=q*ex; out=lambda i,w:(i if q>0 else w-1-i)
        def ball(i,j,w,h):
            c=mix(white,mix(shade,D,.4),(.62,.36,.14)[j] if j<3 else .03); return lit(c) if j>2 else c
        box(ROOT,x,ey,.08,ew,eh,0,front(ball),'gb')
        ir=bone('iris_'+n,x,ey+eh/2,.3)
        def irs(i,j,w,h):
            X=abs(i+.5-w/2); Y=abs(j+.5-h/2)
            if (X/(w/2))**2.6+(Y/(h/2))**2.6>1.02: return None
            rim=(X+1)/(w/2)>1.13 or ((X+.6)/(w/2))**2.6+((Y+.8)/(h/2))**2.6>1.1; v=(j+.5)/h
            g=mix(mix(D,(0,0,0),.25),M,v/.5) if v<.5 else mix(M,L,(v-.5)/.35) if v<.85 else mix(L,G,.45)
            if rim: return mix(g,D,.62)
            if X<1.1 and .3<v<.68: return mix(D,(6,2,8),.6)
            if j==h-2 and X<2: return lit(mix(L,G,.6))
            return lit(g) if v>.5 else g
        box(ir,x,ey,.22,iw,eh,0,front(irs),'gi')
        def gl(i,j,w,h):
            if (i,j) in((0,1),(1,0),(1,1),(0,0),(0,2)): return lit(white)
            if (i,j)==(4,4): return lit(mix(G,white,.5))
            if who=='rainbow' and (i,j)==(4,3): return lit(C('ff9cd8'))
        box(ir,x,ey+1.5,.4,5,6,0,front(gl),'gg')
        li=bone('lid_'+n,x,ey,1); box(li,x,ey-.4,.42,ew+1,eh,1,lambda f,i,j,w,h: mix(warm,D,.06) if f=='down' or j==h-1 else mix(skin,warm,.12+.26*j/h) if f in('north','up') else None,'gl')
        la=bone('lash_'+n,x,ey+1,1)
        def lash(i,j,w,h):
            c=out(i,w)-3; r=j-4
            if c<0: k=-c-1; return dark if k<len(wing) and r in((top[0]+wing[k],) if k else (top[0]+wing[0],top[0]+wing[0]+1)) else None
            if c>=ew: return None
            t=top[c]
            if r==t-1: return dark if c<ew-2 else None
            if r==t: return mix(dark,M,.16 if 2<c<7 else 0) if c<ew-2 else None
            if r==t+1 and c<2: return dark
            return None
        box(la,x+q*1.5,ey-4,1.5,ew+3,9,0,front(lash),'gh'+n)
        lo=bone('low_'+n,x,ey+eh,1); box(lo,x+q*1.5,ey+eh-3,.3,6,3,0,front(lambda i,j,w,h: mix(brow,warm,.45) if out(i,w)<5 and j==2-(bot[out(i,w)] if out(i,w)<ew else 0) and out(i,w)>0 else None),'go'+n)
        bb=bone('brow_'+n,x,ey-3,1.5); box(bb,x+q*.6,ey-5.4,1.1 if who=='wither' and q>0 else 3.1,8,4,0,front(lambda i,j,w,h: (bc if 0<out(i,w)<7 else mix(bc,skin,.35)) if bs[out(i,w)]<=j<=bs[out(i,w)]+(1 if 3<=out(i,w)<7 else 0) else None),'gw'+n)
        ar=bone('arc_'+n,x,ey+eh/2,1.6); AR=["...KKKKK...",".KKKKKKKKK.","KKK.....KK.","KK........K"]; box(ar,x+q*.6,ey+eh/2-1.4,1.62,11,4,0,front(lambda i,j,w,h: dark if AR[j][out(i,w)]=='K' else None),'ga'+n)
        if 'hurt' in names: ou=bone('ouch_'+n,x,ey+eh/2,1.6); OU=["KK......",".KKK....","....KKK.",".KKK....","KK......"]; box(ou,x,ey+eh/2-2,1.64,8,5,0,front(lambda i,j,w,h: dark if OU[j][out(i,w)]=='K' else None),'gu'+n)
        if 'cry' in names: te=bone('tear_'+n,x+q*1.6,ey+eh,1.6); box(te,x+q*1.6,ey+eh-.6,.9,2,6,1,lambda f,i,j,w,h: lit(C('c8f0ff' if (i+j)%4==0 or j==h-1 else '68bcf8')),'gt')
    eye(1,'r'); eye(-1,'l')
    # 입: 윗입술은 짙고 가운데가 살짝 파였고, 아랫입술은 밝고 도톰하다
    mi=bone('mouth',0,my,1); inn=mix(lip,(30,0,14),.7)
    box(mi,0,my,1.06,6,4,0,front(lambda i,j,w,h: None if j==3 and i in(0,w-1) else lit((252,248,244)) if j==0 else mix(cheek,(240,90,110),.6) if j>=2 and 0<i<w-1 else inn))
    ul=bone('lipu',0,my,1); box(ul,0,my-1,.3,4,1,1,lambda f,i,j,w,h: mix(lip,(40,0,16),.32) if f=='down' else lip)
    lo=bone('lipd',0,my,1); box(lo,0,my,.4,4,1,1,lambda f,i,j,w,h: mix(mix(lip,(255,190,190),.6),skin,.3) if f=='up' or f=='north' and i in(1,2) else mix(mix(lip,(255,170,176),.45),skin,.35))
    for q,n in((1,'r'),(-1,'l')): c=bone('corner_'+n,q*2.5,my,1); box(c,q*2.5,my-1,.25,1,1,1,lambda *k: mix(lip,(60,0,24),.18),'gc')
    if who in FR: fringe(s,who,box,ROOT,hair,size)
#  앞머리 가닥: (뿌리 x, 끝 x, 폭, 끝 줄, 층). 층 0은 뒤, 1은 앞. +x가 몸의 오른쪽
FR=dict(red=[(5,-15,7,13,0),(4,-11,7,10.5,0),(6,14,7,13,0),(5,9,6,9.5,0),(5,-7,7,9,1),(5,-1.6,6,8,1),(6,3.6,4,7,1),(6,12,5,10,1),(4,-13,5,12,1)],
 yellow=[(1,-14,7,15,0),(-1,14,7,15,0),(1,-9.5,7,10,0),(-1,9.5,7,10,0),(.6,-5,5,7,1),(-.6,5,5,7,1),(1,-12.5,6,12.5,1),(-1,12.5,6,12.5,1)],
 tree=[(2,-14,7,14,0),(-2,14,7,14,0),(2,-8.5,6,10,0),(-2,8.5,6,10,0),(0,0,5,9.5,1),(1,-4.4,5,8.5,1),(-1,4.4,5,8.5,1),(3,-12,5,11,1),(-3,12,5,11,1)],
 wither=[(-2,-1,9,8,0),(2,8,10,14,0),(-3,14,8,25,0),(-3,9.5,8,23,0),(-4,5,8,20,0),(-4,-14,7,14,0),(-3,11.5,6,22,1),(-3,7,7,24,1),(-4,2.4,6,15,1),(-5,-9,6,9.5,1),(-5,-4,5,8.5,1)],
 rainbow=[(-13,-13.5,7,13,0),(-8,-8.6,7,10,0),(-3,-3,7,9.5,0),(3,3,7,9.5,0),(8,8.6,7,10,0),(13,13.5,7,13,0),(-10,-11,5,11,1),(-5,-5.8,5,9,1),(0,0,5,8.8,1),(5,5.8,5,9,1),(10,11,5,11,1)],
 rage=[(1,-14,7,17,0),(-1,14,7,17,0),(1,-10.5,7,11,0),(-1,10.5,7,11,0),(.4,-7,6,7,1),(-.4,7,6,7,1),(1,-13,5,14,1),(-1,13,5,14,1)])
def fringe(s,who,box,ROOT,hair,size='grown'):
    "앞머리 두 겹과 볼을 감싸는 옆머리. hair(가닥 번호) → 빛깔 일곱 단계"
    UP=5; q_=lambda rp,v: rp[int(clamp(0,len(rp)-1,round(v)))]
    def art(locks,W_,x0,lo):
        def fn(f,i,j,w,h):
            if f!='north': return None   # 두께가 없어서 앞면만 칠한다
            X=w/2-i-.5+x0; best=None
            for n,(a,b,wd,e) in locks:
                t=(j+.5)/(e+UP)
                if t>1: continue
                c=a+(b-a)*(t**.72); hw=wd/2*min(1,.75+t)*max(0,1-max(0,(t-.45)/.55)**1.7)+.25; d=(X-c)/hw
                if abs(d)<=1: best=(n,t,d,hw)
            if not best: return None
            n,t,d,hw=best; v=lo+2.5*bump(t,.34,.2)+.7*(1-t)+.4*t; 
            if d*hw>hw-1: v-=1.5
            elif d*hw<-hw+1: v+=.5
            elif abs(d)<.22 and int(j*.7+n*3)%5: v-=.55
            if t<.12: v-=.8
            return q_(hair(n),v)
        return fn
    L=[(n,(a,b,wd,e)) for n,(a,b,wd,e,k) in enumerate(FR[who]) if k==0]; box(ROOT,0,-UP,1.9,34,UP+26,0,art(L,34,0,1.5))
    L=[(n,(a,b,wd,e)) for n,(a,b,wd,e,k) in enumerate(FR[who]) if k==1]; box(ROOT,0,-UP,2.9,34,UP+26,0,art(L,34,0,2.2))
    for q in(-1,1):   # 옆머리: 얼굴 가장자리를 덮고 턱 밑에서 안으로 말린다
        ln={'yellow':35,'rage':38,'rainbow':36,'red':31,'tree':32,'wither':33}[who]-(0 if size=='grown' else 9)
        box(ROOT,q*15,-UP+2,2.4,10,UP+ln,0,art([(20+q,(q*15.5,q*14.4,6,ln-2)),(23+q,(q*15,q*16.6,5,ln-9))],10,q*15,2))
def bump(x,c,w): return math.exp(-((x-c)/w)**2)
def build(s,parent,who,size,at,names,hair=None):
    """at: 얼굴 위쪽 가운데, 머리 상자의 앞면"""
    if size!='tot': return build_grown(s,parent,who,at,names,hair,size)
    W,H,ex,ew,eh,ey,my,iw=SIZE[size]; skin,shade,cheek,brow,iris,lip,shape=LOOK[who]; skin,shade,cheek,brow,lip=map(C,(skin,shade,cheek,brow,lip)); D,M,L,G=map(C,iris); ax,ay,az=at
    big=size=='grown'; s.face=(who,size,at); ROOT='x_face'; s.G(ROOT,parent,at)
    def bone(n,x,y,f,par=ROOT): s.G('x_'+n,par,(ax+x,ay-y,az-f)); return 'x_'+n
    def box(b,x,y,f,w,h,d,fn,share=None,infl=0): s.k+=1; s.m.C(f'face{s.k}',b,(ax+x-w/2,ay-y-h,az-f-d),(w,h,d),fn,infl,share)
    dark=mix(brow,(0,0,0),.12); lids=mix(shade,cheek,.35 if big else .15); hi=mix(skin,(255,255,255),.5)
    # 얼굴 판: 눈자리가 뚫려 있어서 눈이 안쪽으로 들어가 보인다
    def plate(f,i,j,w,h):
        if f!='north': return shade if f=='down' else mix(skin,shade,.35)
        X=w/2-i-.5; a=abs(X); 
        if abs(a-ex)<ew/2 and ey<=j<ey+eh: return None
        d=w/2-a; cut=(j-(H-(5 if big else 3)))*(.8 if big else .7)
        if d<cut: return None
        c=skin
        if j<ey-2+(i*7%5<2): c=mix(c,shade,.4)
        if d<cut+1.2 or j==H-1: c=mix(c,shade,.55)
        r=math.hypot((a-ex-.8)/(3.4 if big else 4),(j-(ey+eh+1.6))/(1.6 if big else 2.2))
        if r<1: c=mix(c,cheek,(.4 if big else .62)*(1-r*r)+.06)
        if abs(a-ex)<ew/2+.6 and j==ey+eh: c=mix(c,shade,.55)            # 눈 아래 그늘
        if abs(a-(ex-ew/2-.5))<.6 and ey-1<=j<ey+3: c=mix(c,shade,.5)    # 콧대 옆 그늘
        if who=='rage' and abs(a-ex-1)<.6 and 0<=j-(ey+eh+1)<3: return lit(C(('e01828','e01828','ffc860')[j-(ey+eh+1)]))
        if who=='wither' and abs(X+ex+1)+abs(j-(ey+eh+2.5))<1.6: return lit(C('d8389c'))
        if who=='wither' and big and X==-4.5 and j==my-1: return brow
        if who=='rainbow' and abs(a-ex-3)<.6 and j==ey+eh+2: return lit(C('fff0a0' if X>0 else 'a8e8ff'))
        if who=='tree' and a<1 and j in(1,2): return lit(C('8ccc5c' if j==2 else 'd4f898'))
        return c
    box(ROOT,0,0,-.14,W,H,1,plate)
    # 코: 위는 밝고 콧방울 아래는 그늘
    nz=bone('nose',0,ey+eh,1); box(nz,0,ey+eh-(1 if big else 0),.6,2,2 if big else 1,1,lambda f,i,j,w,h: mix(shade,cheek,.2) if f=='down' else hi if f=='up' or j==0 and f=='north' else mix(skin,shade,.45 if f in('east','west') else .2))
    for q,n in((1,'r'),(-1,'l')):
        x=q*ex; out=lambda i,w,q=q:(i if q>0 else w-1-i)    # 0이 바깥쪽
        # 눈알
        def ball(f,i,j,w,h):
            if f!='north': return None
            if shape=='bead': return mix(D,(8,20,16),.4)
            c=mix((255,255,255),mix(shade,D,.35),(.62,.3,.1)[j] if j<3 else .06 if j<h-1 else .25); return lit(c) if j>2 else c
        box(ROOT,x,ey,.08,ew,eh,0,ball,'eb')
        # 눈동자: 테두리, 위에서 아래로 밝아지는 빛깔, 세로 동공
        ir=bone('iris_'+n,x,ey+eh/2,.3); ih=eh-(0 if size in('kid','baby') else 1)
        def irs(f,i,j,w,h):
            if f!='north': return None
            e=min(i,w-1-i); v=(j+.5)/h
            if e==0 and j in(0,h-1): return None
            g=mix(D,M,v/.45) if v<.45 else mix(M,L,(v-.45)/.4) if v<.85 else mix(L,G,.5)
            if e==0 or j==0: return mix(g,D,.6)
            if j==h-1: return lit(mix(g,G,.4))
            if abs(i+.5-w/2)<(1.1 if w%2==0 else .6) and .25<v<.72: return mix(D,(6,2,8),.55)
            return lit(g) if v>.5 else g
        box(ir,x,ey+(eh-ih)/2+(.5 if ih<eh else 0),.22,iw,ih,0,irs,'ir')
        def gl(f,i,j,w,h):
            if f!='north': return None
            if (j<2 and i<2 and not(i==1 and j==1 and big)) : return lit((255,255,255))
            if i==w-1 and j==h-1: return lit(G)
            if who=='rainbow' and i==w-1 and j==h-2: return lit(C('ff9cd8'))
        box(ir,x-.5,ey+1.6,.38,4,5 if size!='tot' else 4,0,gl,'gl')
        # 위 눈꺼풀: 위쪽에 붙어서 아래로 늘어난다
        li=bone('lid_'+n,x,ey,1); box(li,x,ey,.5,ew+1,eh,1,lambda f,i,j,w,h: mix(lids,shade,.4) if f=='down' or j==h-1 else mix(skin,lids,.45+.5*j/h),'li')
        # 속눈썹: 굵은 줄, 바깥으로 뻗은 끝
        la=bone('lash_'+n,x,ey+.5,1); lw=lambda f,i,j,w,h: mix(dark,D,.3) if f in('up',) or j==0 and f=='north' and 0<out(i,w)<w-2 and False else dark
        box(la,x-q*.5*(size!='tot'),ey-1.2,.5,ew,2,2,lambda f,i,j,w,h: None if (f in('north','south') and j==0 or f=='up') and not 1<=i<w-1-(w>6) else None if f in('east','west') and j==0 else dark,'lb'+n)
        if size!='tot':
            box(la,x+q*(ew/2-.1),ey-.1,.55,2,2,2,lambda f,i,j,w,h: None if f=='north' and j==1 and out(i,w)==1 else dark,'fk'+n); box(la,x+q*(ew/2+1.3),ey-.7,.6,1,1,2,lw,'fj')
        lo=bone('low_'+n,x,ey+eh,1); box(lo,x,ey+eh-.3,.3,ew-1,1,1,lambda f,i,j,w,h: mix(skin,mix(shade,brow,.3),.5 if f=='up' else .32),'lo')
        if size!='tot': bb=bone('brow_'+n,x,ey-3,1.5); box(bb,x,ey-3-(0 if big else .6),1,ew,1,1,lambda f,i,j,w,h: mix(brow,mix(cheek,skin,.3),.3 if 0<i<w-1 else .5),'bw')
        # 웃어서 휜 눈과 찡그린 눈은 눈꺼풀 위에 붙는다
        ar=bone('arc_'+n,x,ey+eh/2,1.6)
        AR=["..KKKKK..",".KKKKKKK.","KKK...KKK","K.......K"] if ew==8 else ["..KKKK..",".KKKKKK.","KK....KK","K......K"]
        if big: AR=["..KKKK..",".KKKKKK.","KK....K.","K......."]
        if size=='tot': AR=["..KK..",".K..K.","K....K"]
        box(ar,x,ey+eh/2-1.6,1.62,len(AR[0]),len(AR),0,lambda f,i,j,w,h: dark if f=='north' and AR[j][out(i,w)]=='K' else None)
        if 'hurt' in names:
            ou=bone('ouch_'+n,x,ey+eh/2,1.6); OU=["KK....","..KK..","....KK","..KK..","KK...."]; box(ou,x,ey+eh/2-2,1.64,6,5,0,lambda f,i,j,w,h: dark if f=='north' and OU[j][out(i,w)]=='K' else None)
        if 'cry' in names:
            te=bone('tear_'+n,x+q*1.4,ey+eh,1.6); box(te,x+q*1.4,ey+eh-.2,1.05,2,H-ey-eh,1,lambda f,i,j,w,h: lit(C('b8e8ff' if (i+j)%4==0 or j==h-1 else '58b4f8')),'te')
    # 입: 안쪽, 이, 혀, 위아래 입술, 두 입꼬리
    lw=(4 if big else 4); lp=mix(lip,cheek,.25 if big else .05); inn=mix(lip,(30,0,14),.7); mi=bone('mouth',0,my,1)
    box(mi,0,my,1.06,lw+2,4,0,lambda f,i,j,w,h: None if f!='north' or (j==3 and i in(0,w-1)) else lit((250,246,240)) if j==0 else mix(cheek,(240,90,110),.6) if j>=2 and 0<i<w-1 else inn)
    ul=bone('lipu',0,my,1); box(ul,0,my-.6,.6,lw,1,1,lambda f,i,j,w,h: mix(lip,(0,0,0),.12) if f=='down' else lip)
    lo=bone('lipd',0,my,1); box(lo,0,my+.3,.55,lw-(1 if big else 2),1,1,lambda f,i,j,w,h: mix(lp,(255,220,220),.45) if f=='up' or f=='north' and i==1 else mix(lp,skin,0 if big else .5))
    for q,n in((1,'r'),(-1,'l')): c=bone('corner_'+n,q*(lw/2+.5),my,1); box(c,q*(lw/2+.4),my-.5,.4,1,1,1,lambda *k: mix(lip,skin,.2),'co')
def pose(who,size,e):
    """표정 → {뼈: (회전, 자리, 크기)}"""
    W,H,ex,ew,eh,ey,my,iw=SIZE[size]; q=EXPR[e]; o0,tl=SHAPE[LOOK[who][6]]; o=q['full'] if q['full'] is not None else o0+q['o']; o=clamp(0,1,o); tl=(tl if tl>9 else min(0,tl)-3) if size=='tot' else tl; k=q['tilt']; t=(10 if k==1.5 else -9 if k<0 else tl)*(1-o*.9); on=lambda v:max(OFF,v); P={'x_face':((0,0,0),(0,0,0),(SC[size],)*3)}; hid=q['arc'] or q['ouch']; m=q['m']; big=size!='tot'
    for n,s in(('r',1),('l',-1)):
        c=q['c'][0 if s>0 else 1]
        P['x_iris_'+n]=((0,0,0),(0,0,0),(1,1,1)); P['x_lid_'+n]=((0,0,s*t),(0,0,0),(1,max(.07,o),1)); P['x_lash_'+n]=((0,0,s*t),(0,-max(0,o-.02)*(eh-.1),0),(1,1-1.7*max(0,(o-.5)*2) if size!='tot' else 1,1) if not hid else (OFF,)*3)
        P['x_low_'+n]=((0,0,0),(0,q['low']*2,0),(1,1+q['low'],1)); P['x_arc_'+n]=((0,0,0),(0,0,0),(on(q['arc']),)*3); P['x_corner_'+n]=((0,0,0),(s*((q['w']-1)*2+.0),c*.55-m*.4*(c<0),0),(1,1+.5*(abs(c)>.5),1))
        if size!='tot': P['x_brow_'+n]=((0,0,-s*(q['br']+(4 if q['br']>-5 else 0))),(0,q['by'],0),(1,1,1))
        if e in EXPR: P['x_ouch_'+n]=((0,0,0),(0,0,0),(on(q['ouch']),)*3); P['x_tear_'+n]=((0,0,0),(0,0,0),(on(q['tear']),)*3)
    P['x_mouth']=((0,0,0),(0,0,0),(q['w'],on(m*.85),1)); P['x_lipu']=((0,0,0),(0,.35*m,0),(q['w'],1,1)); P['x_lipd']=((0,0,0),(0,-3.1*m,0),(q['w'],1,1))
    if big:
        f=1.3
        for b in P:
            if b[2:].split('_')[0] in('brow','lipd'): r,p_,z=P[b]; P[b]=(tuple(v*.6 for v in r) if 'brow' in b else r,tuple(v*f for v in p_),z)
        P['x_lipu']=((0,0,0),(0,-.45*m,0),(q['w'],1,1))
        for n,s in(('r',1),('l',-1)): c=q['c'][0 if s>0 else 1]; P['x_low_'+n]=((0,0,0),(0,q['low'],0),(1,1,1)); P['x_corner_'+n]=((0,0,0),(s*((q['w']-1)*2.5),(.55 if c<1.2 else 1)*min(1,c)*(1-m) if c>0 else 1.1*c-m*1.2,0),(1,1,1))
    return P
def drive(s,f,gaze=None):
    """f(t) → 표정 이름. 앞뒤 0.07초를 섞어 부드럽게 잇는다. gaze(t) → 눈동자가 보는 쪽(오른쪽, 위), -1에서 1"""
    who,size,_=s.face; have=set(s.piv); cache={}; D=(-.07,-.035,0,.035,.07); gz=1.2 if size!='tot' else .3
    def at(t):
        k=round(t,4)
        if k not in cache:
            ps=[pose(who,size,f(clamp(0,s.L-1e-4,t+d))) for d in D]; cache[k]={b:tuple(tuple(sum(p[b][c][i] for p in ps)/len(D) for i in range(3)) for c in range(3)) for b in ps[0]}
        return cache[k]
    for b in at(0):
        if b not in have: continue
        for c,ch in enumerate(('rotation','position','scale')):
            dflt=1. if c==2 else 0.; g=(lambda t:gaze(t)) if gaze and b.startswith('x_iris') and c==1 else None
            ks=[[round(s.L*q/s.n,3)]+[round(v,2) for v in at(s.L*q/s.n)[b][c]] for q in range(s.n+1)]
            if g: ks=[[k[0],round(k[1]-gz*g(k[0])[0],2),round(k[2]+gz*.7*g(k[0])[1],2),k[3]] for k in ks]
            if all(v==dflt for k in ks for v in k[1:]): continue
            if all(k[1:]==ks[0][1:] for k in ks): ks=[ks[0],[ks[-1][0]]+ks[0][1:]]
            s.cur['tracks'].setdefault(b,{})[ch]=ks
def moods(s,names):
    """얼굴만 바꾸는 한 장짜리 동작 mood_<표정>"""
    keep=(s.cur,s.L,s.n)
    for n in names: s.clip('mood_'+n,1,8); drive(s,lambda t,n=n:n)
    s.cur,s.L,s.n=keep
def look_around(L):
    """가만히 있을 때 눈길이 툭툭 옮겨 가는 것. 처음과 끝은 가운데"""
    K=((.0,0,0),(.24,0,0),(.27,.9,.1),(.44,.9,.1),(.47,-.7,-.2),(.62,-.7,-.2),(.65,0,.3),(.8,0,.3),(.83,0,0),(1,0,0))
    def g(t):
        u=t/L%1
        for a,b in zip(K,K[1:]):
            if u<=b[0]: k=(u-a[0])/(b[0]-a[0]); return a[1]+(b[1]-a[1])*k,a[2]+(b[2]-a[2])*k
        return 0,0
    return g
