"""스킬 이펙트 그림: 바닥 표시, 입자, 판, 겉빛. 프레임은 가로로 나란히. 실행: python3 effects.py <결과 폴더>"""
import sys,os,math,random,json
from boxkit import ramp,rgb,b64
from PIL import Image
OUT=sys.argv[1] if len(sys.argv)>1 else 'fx'; os.makedirs(OUT,exist_ok=True)
FX={}
CY=ramp('0d3b4d 14607f 2fb4d6 7df0ff eaffff'); GR=ramp('0f3d22 1d6b3a 3fbf5f 9bf58a efffd9'); RD=ramp('3d060d 7d101b c92a35 ff5a4a ffd0b0'); GO=ramp('5a3308 a8691a e8a92c ffe07a fffbe0')
TE=ramp('071f27 17606a 2ad0c0 7dfff0 f0ffff'); YE=ramp('6b4413 e89a12 ffd92e fff7b0 ffffff'); PK=ramp('4a0c2c a81d62 ff6fae ffb3d4 fff0f7'); PU=ramp('150b26 371c5e 6540a3 a57be0 ead9ff'); BLU=ramp('10264f 2659a8 4a9cf0 9ad4ff f0faff')
GY=ramp('2b2a33 55535f 8b8896 c4c0c8 efecee'); DU=ramp('3a2c22 5f4a38 8a7058 b89c7c dcc6a4')
class P:
    """작은 픽셀 캔버스"""
    def __init__(s,w,h): s.w,s.h=w,h; s.im=Image.new('RGBA',(w,h)); s.px=s.im.load()
    def set(s,x,y,c,a=255):
        x,y=int(x),int(y)
        if 0<=x<s.w and 0<=y<s.h and a>=s.px[x,y][3]*0.999: s.px[x,y]=c+(int(a),)
    def line(s,x0,y0,x1,y1,c,a=255):
        n=int(max(abs(x1-x0),abs(y1-y0)))+1
        for i in range(n+1): s.set(x0+(x1-x0)*i/n,y0+(y1-y0)*i/n,c,a)
    def art(s,rows,pal,ox=0,oy=0):
        for y,r in enumerate(rows):
            for x,k in enumerate(r):
                if k in pal: s.set(ox+x,oy+y,pal[k])
def add(name,frames,kind): 
    w,h=frames[0].w,frames[0].h; im=Image.new('RGBA',(w*len(frames),h))
    for i,f in enumerate(frames): im.paste(f.im,(i*w,0))
    im.save(f'{OUT}/{name}.png'); FX[name]=dict(w=w,h=h,n=len(frames),kind=kind,src=b64(im))
def polar(p,f):
    for y in range(p.h):
        for x in range(p.w):
            dx,dy=x-p.w/2+.5,y-p.h/2+.5; f(x,y,math.hypot(dx,dy),math.atan2(dx,-dy)%(2*math.pi))
SKULL=["..kkkkkk..",".kkkkkkkk.","kkkkkkkkkk","kk..kk..kk","k...kk...k","kk..kk..kk","kkkk..kkkk",".kkkkkkkk.","..k.kk.k..","..k.kk.k.."]
PLUS=["...kkkk...","...kkkk...","...kkkk...","kkkkkkkkkk","kkkkkkkkkk","kkkkkkkkkk","kkkkkkkkkk","...kkkk...","...kkkk...","...kkkk..."]
DROP=["....kk....","....kk....","...kkkk...","..kkkkkk..","..kkkkkk..",".kkkkkkkk.",".k.kkkkkk.",".k..kkkkk.","..kkkkkk..","...kkkk..."]
HORN=["k........k","kk......kk","kkk....kkk",".kkkkkkkk.",".kkkkkkkk.",".k..kk..k.",".kkkkkkkk.","..kk..kk..","..kkkkkk..","...kkkk..."]
BOLT=[".....kkkk.","....kkkk..","...kkkk...","..kkkkkkk.","..kkkkkk..","....kkk...","...kkk....","..kkk.....","..kk......",".k........"]
HEART=[".kkk..kkk.","kkkkkkkkkk","kkkkkkkkkk","kkkkkkkkkk","kkkkkkkkkk",".kkkkkkkk.","..kkkkkk..","...kkkk...","....kk....",".........."]
SUN=["....kk....",".k..kk..k.","..k....k..","...kkkk...","kk.kkkk.kk","kk.kkkk.kk","...kkkk...","..k....k..",".k..kk..k.","....kk...."]
SWORD=["........kk",".......kkk","......kkk.",".....kkk..","k...kkk...","kk.kkk....",".kkkk.....","..kk......",".kkkk.....","kk..kk...."]
def circle(name,C,S,emblem,star,glyphs=16,seed=1):
    """마법진: 바깥 두 줄, 사이의 글자, 별 모양 선, 가운데 문양"""
    p=P(S,S);R=S/2;r=random.Random(seed)
    def f(x,y,d,a):
        if d>R: return
        e=R-d
        if e<1.3: p.set(x,y,C[3])
        elif e<2.3: p.set(x,y,C[1],200)
        elif abs(e-8)<.7: p.set(x,y,C[2])
        else: p.set(x,y,C[1] if e<8 else C[0],95 if e<8 else 70+40*(d/R))
    polar(p,f); rr=R-9
    if star:
        n,k=star; pt=[(R-.5+rr*math.sin(2*math.pi*i/n),R-.5-rr*math.cos(2*math.pi*i/n)) for i in range(n)]
        for i in range(n): p.line(*pt[i],*pt[(i+k)%n],C[2])
        for x,y in pt:
            for a,b in((0,0),(1,0),(0,1),(-1,0),(0,-1)): p.set(x+a,y+b,C[4])
    for i in range(glyphs):
        a=2*math.pi*(i+.5)/glyphs; cx,cy=R-.5+(R-5)*math.sin(a),R-.5-(R-5)*math.cos(a); m=[r.random()<.62 for _ in range(6)]
        for j,on in enumerate(m):
            if on: p.set(round(cx)+(-1 if j%2 else 1)*(1 if j<4 else 0),round(cy)+j//2-1,C[4 if j%3==0 else 3])
    if emblem and S>=96: emblem=[''.join(k*2 for k in row) for row in emblem for _ in(0,1)]
    if emblem:
        q=len(emblem); o=int(R-q/2); 
        for y in range(-1,q+1):
            for x in range(-1,q+1):
                if any(0<=y+b<q and 0<=x+a<q and emblem[y+b][x+a]=='k' for a,b in((0,0),(1,0),(-1,0),(0,1),(0,-1))): p.px[o+x,o+y]=C[0]+(235,)
        for y,row in enumerate(emblem):
            for x,k in enumerate(row):
                if k=='k': p.px[o+x,o+y]=(C[4] if y<q*.4 else C[3])+(255,)
    add(name,[p],'바닥')
circle('circle_necro',CY,64,SKULL,(5,2),seed=2); circle('circle_soul',CY,36,SKULL,None,10,3); circle('circle_overlord',PU,96,SKULL,(6,2),24,4)
circle('circle_heal',GR,64,PLUS,(8,3),seed=5); circle('circle_revive',GO,64,SUN,(8,2),seed=6)
circle('circle_blood',RD,64,DROP,(5,2),seed=7); circle('circle_feast',RD,128,DROP,(7,3),32,8); circle('circle_command',RD,128,HORN,(4,1),32,9); circle('circle_assault',RD,64,SWORD,(4,1),seed=10)
circle('circle_storm',YE,96,BOLT,(6,2),24,11); circle('circle_charm',PK,128,HEART,(5,2),32,12); circle('circle_invuln',GO,64,SUN,(6,2),16,13)
# 도착 지점: 안쪽 표적은 그대로, 바깥 괄호가 줄어들어 겹치는 순간 맞는다
for n,C in(('teal',TE),('yellow',YE),('red',RD)):
    p=P(32,32)
    def f(x,y,d,a):
        if 13.6<d<=15.4: p.set(x,y,C[3])
        elif 12.4<d<=13.6: p.set(x,y,C[1],220)
        elif d<=12.4: p.set(x,y,C[1],80+(60 if int(d)%4==0 else 0))
        if d<3.2: p.set(x,y,C[4] if d<1.7 else C[2])
    polar(p,f)
    for i in range(6,11): 
        for q in(15,16):
            for a,b in((i,q),(31-i,q),(q,i),(q,31-i)): p.px[a,b]=C[3]+(255,)
    add('target_'+n,[p],'바닥'); p=P(48,48)
    for i in range(12):
        for w in range(3):
            c=C[[1,4,2][w]]
            for a,b in((i,w),(w,i)):
                for q in((a,b),(47-a,b),(a,47-b),(47-a,47-b)): p.set(*q,c)
    add('bracket_'+n,[p],'바닥'); p=P(8,16)
    for y in range(16):
        for x in range(8):
            if y<10: 
                e=x in(0,7) or y in(0,9); p.set(x,y,C[1] if e else C[3],255 if not e else 200)
    add('aim_'+n,[p],'바닥')
def lane(name,C,w=48):
    p=P(w,16)
    for y in range(16):
        for x in range(w):
            e=min(x,w-1-x); p.set(x,y,C[1],85)
            if e==0: p.set(x,y,C[4])
            elif e<3: p.set(x,y,C[2 if e==1 else 1],230)
            elif e>5 and (y-abs(x-w/2+.5)*.55)%16<4.5: p.px[x,y]=C[3 if (y-abs(x-w/2+.5)*.55)%16<2.5 else 2]+(210,)
    add(name,[p],'바닥')
lane('lane_red',RD); lane('lane_ghost',CY,32)
def cone(name,C,deg,S=96):
    p=P(S,S);H=math.radians(deg/2);RR=min(S,S/2/math.sin(H))
    for y in range(S):
        for x in range(S):
            dx,dy=x-S/2+.5,S-y-.5; d=math.hypot(dx,dy); a=abs(math.atan2(dx,dy))
            if d>RR-1 or a>H or d<6: continue
            edge=(H-a)*d
            if edge<1.4 or d>RR-2.6: p.set(x,y,C[4 if d>RR-2.6 else 3])
            elif edge<2.6: p.set(x,y,C[1],220)
            elif int(d)%16<2: p.set(x,y,C[3],190)
            else: p.set(x,y,C[1],70+45*d/S)
    add(name,[p],'바닥')
cone('cone_storm',YE,60); cone('cone_slash',RD,100,64)
def ring(name,C,S=64):
    fs=[]
    for i in range(6):
        p=P(S,S);R=S/2*(.3+.14*i);t=5.5-i*.8
        polar(p,lambda x,y,d,a: p.set(x,y,C[4 if R-d<1.2 else 3 if R-d<t*.5 else 2 if R-d<t*.8 else 1],255 if R-d<t*.8 else 150) if 0<=R-d<t and not(i>3 and (int(a*9)+i)%(9-i)==0) else None); fs.append(p)
    add(name,fs,'바닥')
for n,C in(('green',GR),('red',RD),('yellow',YE),('cyan',CY),('gold',GO),('pink',PK),('dust',DU),('teal',TE)): ring('ring_'+n,C)
def splat(name,C,S,seed,arms):
    p=P(S,S);r=random.Random(seed);L=[r.uniform(.45,1) for _ in range(arms)]
    def f(x,y,d,a):
        i=a/(2*math.pi)*arms; q=abs(i%1-.5)*2; R=S/2*(L[int(i)%arms]*(1-q*.62)+.05)
        if d<R: p.set(x,y,C[0 if d<R*.55 else 1 if d<R*.8 else 2],235)
    polar(p,f); add(name,[p],'바닥')
splat('scorch',ramp('0e0b12 241c26 5f3a22'),48,3,11); splat('crack',ramp('17120f 2f2620 4a3c32'),48,5,9); splat('puddle',ramp('1d7f8a 2ab0b4 a6ecd0'),48,8,14); splat('blood_pool',ramp('4a0810 7d101b b81f2c'),48,9,12)
# --- 입자
def spr(name,seq,C):
    fs=[]
    for rows in seq: p=P(len(rows[0]),len(rows)); p.art(rows,{'0':C[0],'1':C[1],'2':C[2],'3':C[3],'4':C[4]}); fs.append(p)
    add(name,fs,'입자')
pl=lambda a,b:["........","...11...","...%s%s..."%(a,a),".1%s%s%s%s1."%(a,b,b,a),".1%s%s%s%s1."%(a,b,b,a),"...%s%s..."%(a,a),"...11...","........"]
sm=["........","........","...22...","..2332..","..2332..","...22...","........","........"]; dot=["........","........","........","...33...","...33...","........","........","........"]
for n,C in(('heal',GR),('gold',GO)): spr('plus_'+n,[dot,sm,pl(3,4),pl(3,4),pl(2,3),sm],C)
star=["....4....","....4....","...434...","..43334..","444333444","..43334..","...434...","....4....","....4...."]; st2=[".........","....3....","....4....","...444...",".3444443.","...444...","....4....","....3....","........."]; st3=["."*9]*3+["....2....","...343...","....2...."]+["."*9]*3
for n,C in(('gold',GO),('green',GR),('cyan',CY),('yellow',YE),('pink',PK)): spr('spark_'+n,[st3,st2,star,st2,st3],C)
def flame(name,C,n=6,S=16):
    fs=[]
    for i in range(n):
        p=P(S,S);r=random.Random(i*7+1)
        for y in range(S):
            h=(S-1-y)/(S-1); w=S*.42*(1-h)**.85*min(1,h*3.5+.45); cx=S/2-.5+math.sin(h*5+i*2*math.pi/n)*2.6*h
            for x in range(S):
                d=abs(x-cx)/max(w,.01)
                if d<=1: p.set(x,y,C[4 if d<.35 and h<.42 else 3 if d<.62 and h<.62 else 2 if d<.85 else 1])
        fs.append(p)
    add(name,fs,'입자')
flame('soul_flame',CY); flame('rage_flame',RD); 
def soul():
    fs=[]
    for i in range(4):
        p=P(12,16); 
        rows=["....3333....","..33444433..",".3444444443.",".34004400443"[:12],".34004400443"[:12],".3444444443.",".3444004443.","..34444443..","...344443...","....3443....","....333.....","...233......","..223.......","..22........","...2........","............"]
        for y,row in enumerate(rows):
            for x,k in enumerate(row):
                if k!='.': p.set(x+(round(math.sin(i*math.pi/2+y*.7)*1.1) if y>8 else 0),y,CY[int(k)],235 if y<9 else 190)
        fs.append(p)
    add('soul',fs,'입자')
soul()
def puff(name,C,n=6,S=16):
    fs=[]
    for i in range(n):
        p=P(S,S);r=random.Random(4); B=[(r.uniform(-3,3),r.uniform(-3,3),r.uniform(2.4,4.2)) for _ in range(5)]
        for x0,y0,q in B:
            q=q*(1+.18*i)*(1 if i<3 else 1-(i-2)*.26)
            for y in range(S):
                for x in range(S):
                    a,b=x-S/2+.5-x0*(1+.2*i),y-S/2+.5-y0*(1+.2*i)
                    if math.hypot(a,b)<q: p.set(x,y,C[3 if a+b<-q*.5 else 2 if a+b<q*.5 else 1])
        fs.append(p)
    add(name,fs,'입자')
puff('dust',DU); puff('smoke',ramp('15131a 2b2830 45414d 625d6b 8a8492')); puff('cloud',ramp('1b2033 2b3046 4a5270 717b9c a3acc8')); puff('mist',TE); puff('poison',ramp('16240f 2f5a22 4f9a34 86cf4e c8f58a'))
def drops(name,C):
    a=["........","...33...","...33...","..3443..","..2342..","..2222..","...11...","........"]; b=["........","........","...33...","..2432..","..2222..","...11...","........","........"]; c=["........"]*5+["..2332..",".122221.","........"]
    spr(name,[a,b,c],C)
drops('blood_drop',RD); drops('water_drop',TE)
hr=lambda:[".33..33.","34433443","34444443","34444443",".344443.","..3443..","...33...","........"]; hs=["........","..3.3...",".34343..",".34443..","..343...","...3....","........","........"]
spr('heart',[hs,hr(),hr(),hr(),hs],PK)
ar=["...33...","..3443..",".344443.","34433443","33.44.33","...44...","...33...","...22..."]; spr('arrow_up',[ar,["........"]+ar[:7],ar],RD)
spr('impact',[[r.replace('4','4') for r in ["."*16]*6+["......3443......",".....344443.....",".....344443.....","......3443......"]+["."*16]*6],
  ["."*16]*2+["...3...44...3...","....3..44..3....",".....344443.....","......4444......","..3444444444443.","..3444444444443.","......4444......",".....344443.....","....3..44..3....","...3...44...3..."]+["."*16]*4,
  ["2......33......2",".3.....33.....3.","..3....33....3..","................","................","................","................","333..........333","333..........333","................","................","................","..3....33....3..",".3.....33.....3.","2......33......2","................"]],YE)
sl=["..11111111..",".1333333331.","133444444331","134433344431"]; 
def bubbles():
    # 머리 위 경고
    w=["....1111....","...133331...","...134431...","...134431...","...134431...","...134431...","...133331...","....1331....","....1111....","...133331...","...134431...","....1111...."]
    spr('warn',[w,["............"]+w[:11]],YE); spr('warn_red',[w,["............"]+w[:11]],RD)
    a=["...33..33...","...33..33...","...33..33...","33333..33333","33333..33333","............","............","33333..33333","33333..33333","...33..33...","...33..33...","...33..33..."]; q=[x.replace('33333','.3333').replace('3333.','3333.') for x in a]; spr('anger',[[x.replace('3','2') for x in a],a],RD)
    z=["............",".4444...44..",".444....4...","..44..44444.",".4444...44..","....4..4....","............"]
    spr('swirl_slow',[["..2222..",".2....2.","2..33..2","2.3..3.2","2.3....2",".2.333..","..2.....","...222.."],["..222...",".2...2..","2..3..2.","2.3.3..2","2..3.3.2",".2...32.","..2.32..","....2..."]],GY)
bubbles()
add_link=["..2333..",".23..32.","23....32","2......2","2......2","23....32",".23..32.","..3332.."]; spr('chain',[add_link,[r[::-1] for r in add_link]],CY)
# --- 판 (번개, 베기, 빛기둥, 보호막)
def bolts(name,C):
    fs=[]
    for i in range(3):
        p=P(32,96);r=random.Random(20+i)
        def walk(x,y,end,w):
            while y<end:
                nx=max(4,min(27,x+r.randint(-7,7)));ny=min(end,y+r.randint(6,12))
                n=int(max(abs(nx-x),ny-y))+1
                for k in range(n+1):
                    X=x+(nx-x)*k/n;Y=y+(ny-y)*k/n
                    for q in range(-w-1,w+2): p.set(X+q,Y,C[4] if abs(q)<w else C[3] if abs(q)==w else C[2],255 if abs(q)<=w else 170)
                x,y=nx,ny
                if w>1 and r.random()<.35: walk(x,y,min(end,y+r.randint(14,26)),0)
                if y>=end-1: break
        walk(16,0,96,2); fs.append(p)
    add(name,fs,'판')
bolts('bolt',YE)
def slash(name,C,S=48):
    fs=[]
    for i in range(6):
        p=P(S,S); a0=-1.9+min(i,3)*.35; a1=-1.9+(i+1)*.95
        def f(x,y,d,a):
            a=(a+math.pi)%(2*math.pi)-math.pi
            if i>3: lo=a0+(i-3)*.8
            else: lo=a0
            if lo<a<min(a1,1.9):
                k=(a-lo)/max(.01,min(a1,1.9)-lo); w=9*math.sin(math.pi*min(1,k*.55+.45*k*k+.02))*(1 if i<4 else .6)
                e=S/2-1-d
                if 0<=e<w: p.set(x,y,C[4 if e<w*.35 else 3 if e<w*.65 else 2])
        polar(p,f); fs.append(p)
    add(name,fs,'판')
slash('slash_red',RD); slash('slash_gold',YE)
def pillar(name,C):
    p=P(32,32);r=random.Random(3);col=[r.random() for _ in range(32)];off=[r.randrange(32) for _ in range(32)];ln=[r.randint(8,26) for _ in range(32)]
    for x in range(32):
        e=1-abs(x-15.5)/16
        for y in range(32):
            on=(y+off[x])%32<ln[x]; a=e**.7*(210 if on else 90); p.set(x,y,C[4 if e>.8 and on else 3 if e>.45 and on else 2],a)
    add(name,[p],'판')
for n,C in(('cyan',CY),('green',GR),('gold',GO),('red',RD),('purple',PU),('pink',PK)): pillar('pillar_'+n,C)
def shield(name,C,crack=False):
    """육각 무늬 보호막 공: 0-3 빛이 흐름, 4 맞음, 5-7 깨짐"""
    S=64;fs=[]
    for i in range(8):
        p=P(S,S);R=S/2-1
        def f(x,y,d,a):
            if d>R: return
            hx=x/8.; hy=y/7.; row=int(hy); u=((x+(4 if row%2 else 0))%8); v=y%7; line=(v==0 and 2<=u<=6) or (u in(0,) and 2<=v<=5) or (v==1 and u in(1,7)) 
            e=R-d; al=60+150*max(0,1-e/12); c=C[1]
            band=(x+y-i*22)%88<12 if i<4 else False
            if e<1.6: c,al=C[4],255
            elif e<3: c,al=C[3],235
            elif line: c,al=C[3 if band or i==4 else 2],230 if band or i==4 else 150
            elif band: al+=60; c=C[2]
            if i==4 and math.hypot(x-S*.36,y-S*.42)<11: c,al=C[4],240
            if i>=5:
                k=(hash((row,int((x+(4 if row%2 else 0))//8)))%97)/97.
                if k<(i-4)*.3: return
                x=x+(x-S/2)*(i-4)*.08; y=y+(y-S/2)*(i-4)*.08
            p.set(x,y,c,min(255,al))
        polar(p,f); fs.append(p)
    add(name,fs,'판')
shield('shield_blue',BLU); shield('shield_gold',GO); shield('shield_heart',PK)
# --- 몸을 감싸는 겉빛: 조금 부풀린 몸 위로 흘러가는 32x32 이어지는 무늬
def aura(name,C,kind):
    p=P(32,32);r=random.Random(6)
    for y in range(32):
        for x in range(32):
            t=2*math.pi/32
            if kind=='rage': v=math.sin(x*t*2+1.5*math.sin(y*t))+math.sin((y+x)*t+2*math.sin(x*t*2)); q=(v+2)/4
            elif kind=='shield': 
                row=y//8;u=(x+(4 if row%2 else 0))%8;q=1 if y%8==0 or u==0 else .25
            else: q=1 if (x+y)%16<2 else .7 if (x+y)%16<4 else .35 if (x-y)%16<1 else .2
            i=4 if q>.9 else 3 if q>.72 else 2 if q>.5 else 1
            p.set(x,y,C[i],[0,40,110,190,235][i])
    add(name,[p],'겉빛')
aura('aura_rage',ramp('3d060d 8d0c14 d9161c ff2a1c ff7a3a'),'rage'); aura('aura_shield',BLU,'shield'); aura('aura_overheal',GO,'shield'); aura('aura_invuln',GO,'gleam')
# --- 메두사: 눈 문양, 시선, 돌이 되는 겉면, 독 중첩
VI=ramp('10260c 2c6b1a 7bd63a c8ff5a fbffd8'); ST=ramp('3a383e 57545c 77747b 98959b bab7bb'); PO=ramp('16240f 2f5a22 4f9a34 86cf4e c8f58a')
EYE=["....kk....","..kkkkkk..",".kk....kk.","kk..kk..kk","k..kkkk..k","k..kkkk..k","kk..kk..kk",".kk....kk.","..kkkkkk..","....kk...."]; SNAKE=["..kkkk....",".kk..kk...",".kk.......","..kkkk....","....kkk...","......kk..",".kk...kk..",".kkkkkk.k.","..kkkk.kk.","........kk"]
circle('circle_gaze',VI,64,EYE,(8,3),seed=31); circle('circle_snake',PO,64,SNAKE,(6,2),seed=32); cone('cone_gaze',VI,60); ring('ring_lime',VI); ring('ring_stone',ST); lane('lane_gaze',VI,32)
spr('gaze_wave',[["..3333333333..",".3..........3.","3..44444444..3",".3..........3.","..3333333333.."],[".33333333333..",".3.44444444.3.","3..4......4..3",".3.44444444.3.","..3333333333.."]],VI)
def stone(name,k):
    p=P(32,32); r=random.Random(12); seeds=[(r.randrange(32),r.randrange(32),r.random()) for _ in range(26)]
    for y in range(32):
        for x in range(32):
            D=sorted((min(abs(x-a),32-abs(x-a))+min(abs(y-b),32-abs(y-b)),i) for i,(a,b,_) in enumerate(seeds)); i=D[0][1]
            if (i*7%26)/26>=k: continue
            e=D[1][0]-D[0][0]<=0; n=r.random(); p.set(x,y,ST[0] if e and k>.5 else ST[int(1.6+seeds[i][2]*1.6+(n>.85)-(n<.15))])
    add(name,[p],'겉면')
for n,k in(('stone_1',.36),('stone_2',.7),('stone_3',1.1)): stone(n,k)
ch=[["..3333..",".333322.","33332221","33322221",".3222211","..22111.","...11...","........"],["........","..333...",".33322..",".332221.","..22211.","...11...","........","........"]]; spr('stone_chip',[ch[0],ch[0],ch[1],ch[1]],ST)
drops('venom_drop',PO)
def stacks():
    fs=[]; fang=[".33.33.",".33.33.","..3.3..","..3.3..",".......","..444..","..444.."]; dr=["...3...","..343..","..343..",".34443.",".34443.","..333..","......."]
    for n in range(1,6):
        p=P(45,9)
        for i in range(5):
            for y in range(9):
                for x in range(9): p.set(i*9+x,y,PO[0],230) if 0<x<8 or 0<y<8 else None
            for y,row in enumerate(dr):
                for x,k in enumerate(row):
                    if k!='.': p.px[i*9+1+x,1+y]=(PO[int(k)] if i<n else PO[1])+(255,)
        fs.append(p)
    add('poison_stack',fs,'판')
stacks()
fg=["............","..33....33..",".3443..3443.",".3443..3443.",".3443..3443.","..343..343..","..343..343..","...3....3...","...3....3...","............"]; spr('bite',[["............"]*3+fg[:7],fg,fg,[r.replace('4','2').replace('3','2') for r in fg]],PO)
# --- 성장: 레벨업, 승급, 진화
STAR5=["....kk....","....kk....","...kkkk...","kkkkkkkkkk",".kkkkkkkk.","..kkkkkk..","..kkkkkk..",".kkkkkkkk.",".kkk..kkk.",".k......k."]; EVO=["....kk....","...kkkk...","..kkkkkk..",".kk.kk.kk.","....kk....","....kk....",".kk.kk.kk.","kkkk..kkkk",".kk....kk.",".........."]
UP=["....kk....","...kkkk...","..kkkkkk..",".kkkkkkkk.","kkkkkkkkkk","...kkkk...","...kkkk...","...kkkk...","...kkkk...","...kkkk..."]
circle('circle_level',GO,64,UP,None,12,41); circle('circle_promote',GO,96,STAR5,(5,2),24,42); circle('circle_evolve',PU,96,EVO,(6,2),24,43); ring('ring_purple',PU); shield('shield_purple',PU)
us=[["...33...","..3443..",".344443.","33444433","...44...","...44...","...33...","...22..."]]; spr('arrow_gold',[us[0],["........"]+us[0][:7],us[0]],GO); PIE=ramp('2a0f50 7a3bd0 b57cff e2c8ff ffffff'); spr('spark_purple',[st3,st2,star,st2,st3],PIE)
aura('aura_enchant',ramp('1c0b33 3d1a6e 7a3bd0 b57cff ecd8ff'),'gleam')
p=P(32,32); polar(p,lambda x,y,d,a: p.set(x,y,PIE[2 if d<9 else 1],int(190*(1-d/16)**1.4/1)//24*24) if d<15.5 else None); add('glow_purple',[p],'판')
# 신화 능력
circle('circle_zeus',YE,64,BOLT,(5,2),seed=51); circle('circle_hades',ramp('08070d 14607f 2fb4d6 7df0ff eaffff'),64,SKULL,(6,2),seed=52); flame('black_flame',ramp('08070d 100d18 1c1828 2fb4d6 a8f4ff')); flame('sun_flame',ramp('6b1a04 c8480c ff9a1e ffd84a fffbe0'))
lane('lane_wave',TE,44); spr('coin',[['..333...','.34443..','.34343..','.34343..','.34443..','..333...','........','........'],['...3....','..343...','..343...','..343...','..343...','...3....','........','........']],GO); lane('lane_sun',ramp('7a2a08 e8780c ffc62e ffec8a ffffff'),32)
p=P(32,16); SB=ramp('ff7a1a ff9a1e ffc62e ffec8a ffffff')
for y in range(16):
    for x in range(32):
        d=abs(x-15.5)+(1.5 if (y*3+x)%16<4 else 0); p.set(x,y,SB[4 if d<3.5 else 3 if d<6 else 2 if d<9.5 else 1 if d<12.5 else 0],[255,250,225,150,70][0 if d<3.5 else 1 if d<6 else 2 if d<9.5 else 3 if d<12.5 else 4])
add('beam_sun',[p],'판')
p=P(128,128)
def clock(x,y,d,a):
    C=ramp('1d1430 5a4bd0 8a7cff c5bcff f4f0ff'); h=a/(2*math.pi)*12; m=a/(2*math.pi)*60; near=abs(h-round(h))
    if d>63: return
    if d>61.4: p.set(x,y,C[4]); return
    if 57<d<58.2 or 40<d<41: p.set(x,y,C[2]); return
    if d>58 and abs(m-round(m))*d*.105<.55: p.set(x,y,C[3]); return
    if 44<d<56 and near*d*.52<(2 if round(h)%3==0 else 1): p.set(x,y,C[4 if round(h)%3==0 else 3]); return
    p.set(x,y,C[1 if d<40 else 0],70+int(d*.5))
polar(p,clock); add('circle_clock',[p],'바닥')
def hand(n,L,w):
    p=P(128,128)
    for y in range(64-L,68):
        for x in range(64-w,64+w): p.set(x,y,(255,255,255) if x<64 else (197,188,255))
    for i in range(w+3): p.line(64-(w+3-i),64-L+i-2+3,63+(w+3-i),64-L+i-2+3,(255,255,255)) if False else p.line(64-i,64-L-(w+3)+i,63+i,64-L-(w+3)+i,(255,255,255))
    add(n,[p],'바닥')
hand('clock_hour',26,2); hand('clock_minute',44,1)
fs=[]
for i in range(4):
    p=P(48,32)
    for x in range(48):
        top=9+3*math.sin(x*.35+i*math.pi/2)+2*math.sin(x*.8-i*math.pi/2)+abs(x-23.5)*.16
        for y in range(32):
            if y<top: continue
            e=y-top; p.set(x,y,TE[4] if e<2.5 or (e<5 and (x*7+y*3+i*5)%5<2) else TE[3] if (y+int(3*math.sin(x*.3+i)))%7==0 else TE[2] if e<13 else TE[1],235)
    fs.append(p)
add('wave',fs,'판')
p=P(32,32); r=random.Random(5)
for q in range(4):
    x,y=r.randrange(32),0
    for y in range(32): 
        c=q*8+round(3*math.sin(y*math.pi/16*(1+q%2)+q)+ (1 if y%4<2 else -1)); p.px[c%32,y]=YE[4]+(235,); p.px[(c+1)%32,y]=YE[2]+(150,)
add('aura_bolt',[p],'겉빛')
fr=["....4...........","....43..........",".....43...4.....","......44.43.....",".......444......","........3.44....","...........44...","............4...","............43..","............44..",".............4..","................"]; spr('arc',[fr,[x[::-1] for x in fr]],YE)
# 별 다섯 칸짜리 별 하나씩 (등급마다 색이 다르다)
SR=["...kkk...","...kwk...","kkkkwkkkk","kwwwyyyok",".kwyyyok.","..kyyyk..",".kyykyok.",".kokkkok.",".kk...kk."]
for i,(w,y,o) in enumerate((('ffd9a0','c98a4a','7a4a20'),('ffffff','c4cad6','7a8296'),('f0ffff','4fe0d0','17807a'),('fff6c4','ffc62e','a8691a'),('ffffff','d49cff','7a3bd0'))):
    p=P(9,9); p.art(SR,dict(k=rgb('#140e1e'),w=rgb('#'+w),y=rgb('#'+y),o=rgb('#'+o))); add('star_%d'%(i+1),[p],'별')
p=P(9,9); p.art(SR,dict(k=rgb('#140e1e'),w=rgb('#3a3448'),y=rgb('#3a3448'),o=rgb('#2a2438'))); add('star_0',[p],'별')
# 화면 글자 (게임과 같은 도트 글꼴)와 능력 아이콘
from PIL import ImageFont,ImageDraw
FT=ImageFont.truetype('/usr/share/fonts/opentype/unifont/unifont_jp.otf',16)
def text(name,t,c,edge='#140e1e'):
    w=int(FT.getlength(t)); im=Image.new('L',(w+4,20)); d=ImageDraw.Draw(im); d.fontmode='1'; d.text((1,1),t,font=FT,fill=255); a=im.load(); p=P(w+3,18); E=rgb(edge); c=ramp(c)
    for y in range(18):
        for x in range(w+3):
            if a[x,y]: p.set(x,y,c[0 if y<9 else -1])
            elif any(0<=x+i<w+4 and 0<=y+j<20 and a[x+i,y+j] for i in(-1,0,1) for j in(-1,0,1)): p.set(x,y,E)
    add('tx_'+name,[p],'글자')
for n,t,c in(('necro','네크로맨서','7df0ff'),('medusa','메두사','c8ff5a'),('zombie','좀비','ffffff'),('lv4','Lv.4','ffffff'),('lv5','Lv.5','ffe07a'),('lv15','Lv.15','ffe07a'),('lv25','Lv.25','ecd8ff'),('levelup','레벨 업!','fffbe0 ffd866'),('promote','승급!','fffbe0 ffc62e'),('evolve','진화!','f6ecff c08aff'),('hpplus','최대 체력 1.5배','ffb0a0'),('stone30','30%','c4c0c8'),('stone60','60%','c4c0c8'),('stone100','석화!','efecee')): text(n,t,c)
for n,f in(('blaze','blaze'),('skull','hades'),('eye','medusa'),('bolt','zeus'),('drop','vamp')):
    q=Image.open('/mnt/project-files/icons/%s.png'%f).convert('RGBA'); p=P(16,16); p.im=q; add('ic_'+n,[p],'아이콘')
def big(name,ic):
    q=Image.open('/mnt/project-files/icons/%s.png'%ic).convert('RGBA'); p=P(24,24)
    for y in range(24):
        for x in range(24):
            e=min(x,y,23-x,23-y)
            if (x in(0,23)) and (y in(0,23)): continue
            p.set(x,y,(PU[0],GO[3],GO[1],PU[0])[e] if e<4 else PU[1])
    for x,y in((11,0),(12,0),(11,1),(12,1),(0,11),(0,12),(23,11),(23,12),(11,23),(12,23)): p.px[x,y]=PU[4]+(255,)
    p.im.paste(q,(4,4),q); add(name,[p],'아이콘')
big('ic_blaze2','blaze')
MO=["..kkkk..",".kwyk...","kwyk....","kwyk....","kwyyk..k","kyyyykyk",".kyyyyk.","..kkkk.."]; p=P(8,8); p.art(MO,dict(k=rgb('#150b26'),w=rgb('#ffffff'),y=rgb('#c4a8ff'))); add('ic_moon',[p],'아이콘')
# 보스 체력바 틀: 안쪽 칸은 x 20~180, y 9~16
def boss(name,M,D,icon,seed):
    p=P(200,26); r=random.Random(seed)
    for y in range(5,21):
        for x in range(12,188):
            e=min(x-12,187-x,y-5,20-y)
            if e==0 and (x in(12,187)) and y in(5,20): continue
            if e<4 or x<20 or x>179: p.set(x,y,D[0] if e==0 else (M[3] if y<9 else M[2] if y<13 else M[1]) if e==1 else (M[2] if y<13 else M[1]) if e==2 else D[0])
            else: p.set(x,y,D[1])
    for x in range(28,176,12): p.set(x,6,M[4]); p.set(x,19,M[1])
    q=Image.open('/mnt/project-files/icons/%s.png'%icon).convert('RGBA')
    for ox in(0,180):
        for y in range(3,23):
            for x in range(20):
                d=max(abs(x-9.5),abs(y-12.5)); 
                if d<10 and abs(x-9.5)+abs(y-12.5)<17: p.px[ox+x,y]=((D[0] if d>9 else M[3] if d>8 and y<12 else M[1] if d>8 else D[1]))+(255,)
        f=q if ox==0 else q.transpose(0); p.im.paste(f,(ox+2,5),f); 
    add(name,[p],'화면')
boss('boss_necro',ramp('2a2433 5a4f66 9d967f d2cdb8 f4f1e4'),ramp('0b0712 1b1028'),'hades',1); boss('boss_medusa',ramp('3a2408 94601a dc9c2a ffd866 fff6c4'),ramp('08120a 12231a'),'medusa',2)
# 기본, 중급, 상급 능력과 장비 마법부여
FI=ramp('4a1204 a8330a ff7a1a ffc64a fff6c8'); WH=ramp('5a6b7a 8fa3b4 c4d4e0 e8f2f8 ffffff'); IC=ramp('1c3f6e 3f86c4 7cc8f4 c4ecff ffffff')
FLAME=["....k.....","....kk....","..k.kkk...","..kkkkk.k.",".kkkkkkkk.",".kkk.kkkk.","kkk...kkkk","kkk.k..kkk",".kkkkkkkk.","..kkkkkk.."]; SPIRAL=["..kkkkk...",".k.....k..","k..kkk..k.","k.k...k..k","k.k.k.k..k","k.k.kk...k","k..k....k.",".k..kkkk..","..k.......","...kkkkk.."]; HAND=["....k.....",".k..k..k..",".k..k..k.k",".k..k..k.k",".kkkkkkk.k",".kkkkkkkkk","kkkkkkkkk.","kkkkkkkk..",".kkkkkk...","..kkkk...."]
circle('circle_blast',FI,64,FLAME,(8,3),seed=61); circle('circle_pull',PU,128,SPIRAL,(7,2),32,62); circle('circle_summon',PO,48,HAND,None,12,63); circle('circle_totem',GO,96,PLUS,(8,3),24,64)
ring('ring_fire',FI); ring('ring_blue',BLU); ring('ring_white',WH); splat('frost_floor',ramp('3f86c4 7cc8f4 e4f8ff'),48,13,12)
for n,C in(('blue',IC),('white',WH)): spr('spark_'+n,[st3,st2,star,st2,st3],C)
spr('snow',[["....4....",".4..3..4.","..4.3.4..","...434...","433343334","...434...","..4.3.4..",".4..3..4.","....4...."],[".........","...4.4...","....3....",".4..3..4.","..33433..",".4..3..4.","....3....","...4.4...","........."]],IC)
spr('ice_shard',[["...44...","...43...","..4433..","..4332..","..4332..",".443322.",".433322.",".433221.",".433221.","..3321..","..3221..","...21..."]],IC)
spr('thorn',[["...4....","...43...","...43...","..4432..","..4332..","..4332..",".443322.",".433322.",".433221.","44332211","43322211","33222111"]],ramp('1f1408 4a3116 7d5626 b88a48 ecd09a'))
def gust():
    fs=[]
    for i in range(5):
        p=P(24,12)
        for q,(y0,l,o) in enumerate(((3,17,0),(6,21,3),(9,14,5))):
            for x in range(l):
                k=x/l
                if k<i*.24-.25 or k>i*.3+.3: continue
                y=y0+math.sin(k*4+q)*1.2-(3*(k-.8)*4 if k>.8 and q!=1 else 0); p.set(o+x,y,WH[4 if q==1 else 3],235); p.set(o+x,y+1,WH[1],120)
        fs.append(p)
    add('gust',fs,'입자')
gust()
def orb():
    fs=[]
    for i in range(4):
        p=P(16,16)
        def f(x,y,d,a):
            w=6.6+math.sin(a*3+i*math.pi/2)*.9
            if d<w: p.set(x,y,PIE[4 if d<2.4 else 3 if d<3.8 else 2 if d<5.4 else 1],255 if d<5.4 else 200)
            elif d<7.8 and (int(a*4)+i)%4==0: p.set(x,y,PIE[3],170)
        polar(p,f); fs.append(p)
    add('orb',fs,'입자')
orb()
def fear():
    """어둠 속에서 뜨이는 눈"""
    fs=[]
    for i,o in enumerate((.12,.5,1,1,.6)):
        p=P(32,20)
        def f(x,y,d,a):
            dx,dy=(x-15.5)/15.5,(y-9.5)/(9.5*o); e=abs(dy)+dx*dx
            if e<1: 
                c=RD[1]
                q=math.hypot((x-15.5),(y-9.5)*.9)
                if q<6.4: c=RD[2 if q>4.6 else 3]
                if abs(x-15.5)<1.6 and abs(y-9.5)<7*o: c=(8,4,10)
                p.set(x,y,c)
            elif e<1.35: p.set(x,y,(14,6,16),235)
        polar(p,f); fs.append(p)
    add('fear_eye',fs,'판')
fear()
sk=[".33333..","3444443.","4004004.","4004004.",".44044..",".34343..",".3.3.3..","........"]; spr('hex_skull',[["........"]+sk[:7],sk],ramp('150b26 371c5e 8a5bd0 c49cf4 f4ecff'))
spr('arrow_down',[us[0][::-1],(["........"]+us[0][:7])[::-1]],PU); spr('smoke_dark',[["."*8]]*0 or [["..222...",".23322..","2332222.","2322221.","2222211.",".222211.","..1111..","........"],["........","..222...",".22221..",".22211..","..2111..","...11...","........","........"]],ramp('15131a 2b2830 45414d 625d6b 8a8492'))
spr('guard',[["2222222222","2443443342","2433333332","2433443332","2434444332","2333443322",".23333332.",".23333322.","..233322..","...2222..."]],BLU)
json.dump(FX,open(f'{OUT}/effects.json','w'),separators=(',',':'),ensure_ascii=False); print(len(FX),'textures',os.path.getsize(f'{OUT}/effects.json'))
# 전체 그림 한 장
S=3;W=1980;x=y=10;row=0;sh=Image.new('RGB',(W,2600),'#2a2b30')
for n,d in FX.items():
    im=Image.open(f'{OUT}/{n}.png'); im=im.resize((im.width*S if im.width<200 else im.width*2,im.height*S if im.width<200 else im.height*2),0)
    if x+im.width>W-10: x=10;y+=row+10;row=0
    sh.paste(im,(x,y),im);x+=im.width+10;row=max(row,im.height)
sh.crop((0,0,W,y+row+10)).save('fxsheet.png')
