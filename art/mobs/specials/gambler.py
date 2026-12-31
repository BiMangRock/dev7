"""도박사: 가죽 주사위 통을 든 좀비. 몸과 동작을 만들어 두 버전의 리소스로 옮긴다.
쓰는 법: python3 art/mobs/specials/gambler.py
좌표: 위 +Y, 앞 -Z, 몸의 오른쪽 +X, 1 = 1/16블록. cup은 주사위 통, cd0~cd2는 통 속의 주사위, t0~t7은 코트 자락."""
import json,math,os,random,sys
from PIL import Image
sys.path.insert(0,os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
from walkkit import clamp,ez,ik,sm,step
ROOT=os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
OUT=[os.path.join(ROOT,v,'src/main/resources/assets/levelzombies') for v in('1.20.1','1.18.2')]
H=lambda s:[tuple(int(c[i:i+2],16) for i in(0,2,4)) for c in s.split()]
PIV=dict(head=(0,24,0),body=(0,12,0),right_arm=(6,22,0),left_arm=(-6,22,0),right_leg=(2,12,0),left_leg=(-2,12,0))
BASE=dict(head=((-4,24,-4),(8,8,8),(0,0)),body=((-4,12,-2),(8,12,4),(16,16)),right_arm=((4,12,-2),(4,12,4),(40,16)),left_arm=((-8,12,-2),(4,12,4),(32,48)),
 right_leg=((0,0,-2),(4,12,4),(0,16)),left_leg=((-4,0,-2),(4,12,4),(16,48)))
FACES='right left up down back front'.split()
LIT=dict(up=1.1,front=.35,right=-.35,left=-.35,back=0,down=-1.8)
def rect(uv,size,f):
    u,v=uv;w,h,d=size
    return dict(right=(u,v+d,d,h),left=(u+d+w,v+d,d,h),up=(u+d,v,w,d),down=(u+d+w,v,w,d),back=(u+2*d+w,v+d,w,h),front=(u+d,v+d,w,h))[f]
def vn(x,y,s):
    h=lambda a,b:(math.sin(a*127.1+b*311.7+s*74.7)*43758.5453)%1
    i,j=math.floor(x),math.floor(y);u,v=x-i,y-j;u,v=u*u*(3-2*u),v*v*(3-2*v)
    return (h(i,j)*(1-u)+h(i+1,j)*u)*(1-v)+(h(i,j+1)*(1-u)+h(i+1,j+1)*u)*v
def pick(p,k): return p[max(0,min(len(p)-1,int(math.floor(k))))]
class Body:
    def __init__(s,skin,shirt,pants,seed=11,sleeve=4,hem=1,cuff=9):
        s.r=random.Random(seed);s.im=Image.new('RGBA',(128,512));s.gl=Image.new('RGBA',(128,512));s.at=[0,64,0];s.skin,s.shirt,s.pants=H(skin),H(shirt),H(pants);s.cubes=[];s.groups=[]
        for p,(o,z,uv) in BASE.items():
            s.cubes.append(dict(name=p,group=p,org=list(o),size=list(z),infl=0,uv=list(uv)))
            for i,f in enumerate(FACES):
                X,Y,w,h=rect(uv,z,f)
                for y in range(h):
                    for x in range(w):
                        n=vn(x*.5+i*9,y*.42,seed+len(p))*2.2-1.1+vn(x*1.3+i*5,y*1.3,seed)*.9-.45
                        side=f not in('up','down');e=-.7 if side and x in(0,w-1) else 0;g=.9-1.9*y/max(1,h-1) if side else 0
                        t=s.skin;jag=round(vn(x*.9+i*7,3,seed)*2.4)
                        if p=='body':
                            t=s.shirt
                            if side and y>=h-hem-jag+1:t=s.skin;g-=1.2
                            elif side and x in(2,5) and y>3:e-=.55       # 옷 주름
                            if f=='front' and y==0 and 2<=x<=5:t=s.skin;g-=1.4
                        if 'arm' in p and (f=='up' or side and y<sleeve+jag-1):
                            t=s.shirt
                            if side and y==sleeve+jag-2:e-=1
                        elif 'arm' in p and side and y<sleeve+jag:e-=1.3   # 소매 그늘
                        if 'leg' in p:
                            t=s.pants
                            if f=='down' or side and y>cuff+jag-1:t=s.skin
                            elif side and y in(5,6):e+=.5
                        s.set(X+x,Y+y,pick(t,len(t)/2+LIT[f]+n+g+e))
        for x in range(8):s.sh('head','front',x,3,-1)
    def set(s,x,y,c,glow=None):
        s.im.putpixel((x,y),c+(255,))
        if glow:s.gl.putpixel((x,y),(glow if isinstance(glow,tuple) else c)+(255,))
    def sh(s,p,f,x,y,k):
        X,Y,w,h=rect(BASE[p][2],BASE[p][1],f);c=s.im.getpixel((X+x,Y+y))[:3];m=1+.22*k
        s.im.putpixel((X+x,Y+y),tuple(max(0,min(255,int(v*m))) for v in c)+(255,))
    def block(s,g,o,z,pal,glow=False,infl=0,dark=0,mark=None,fade=1.6):
        pal=H(pal) if isinstance(pal,str) else pal;w,h,d=[max(1,math.ceil(v-.01)) for v in z];W,HH=2*(w+d),h+d
        if s.at[0]+W>128:s.at=[0,s.at[1]+s.at[2],0]
        u,v=s.at[0],s.at[1];s.at[0]+=W;s.at[2]=max(s.at[2],HH);assert v+HH<=s.im.height,v+HH;sd=len(s.cubes)
        for i,f in enumerate(FACES):
            X,Y,fw,fh=rect((u,v),(w,h,d),f)
            for y in range(fh):
                for x in range(fw):
                    k=len(pal)/2+LIT[f]*.9-dark+(vn(x*.7+i*3,y*.7,sd)-.5)*1.7+((.5-(y+.5)/fh)*fade if f not in('up','down') else 0)
                    c=pick(pal,k)
                    if mark and f=='front' and (x,y) in mark:c=H(mark[(x,y)])[0]
                    s.set(X+x,Y+y,c,glow)
        s.cubes.append(dict(name='x%d'%sd,group=g,org=[round(q,3) for q in o],size=[round(q,3) for q in z],infl=infl,uv=[u,v]));return s
    def bone(s,parent,piv,rot=(0,0,0),name=None):
        n=name or 'r%d'%len(s.groups);s.groups.append(dict(name=n,parent=parent,pivot=list(piv),rot=list(rot)));return n
    def spike(s,parent,p,rot,L,w,pal,n=3,tip=None,taper=.36):
        g=s.bone(parent,p,rot);y=0
        for i in range(n):
            q=w*(1-taper*i*(3/n));l=L*[.42,.33,.25][i] if n==3 else L/n
            s.block(g,(p[0]-q/2,p[1]+y,p[2]-q/2),(q,l,q),tip if tip and i==n-1 else pal,glow=bool(tip) and i==n-1,dark=-.5*i);y+=l
        return g
    def px(s,p,f,x,y,c):
        X,Y,w,h=rect(BASE[p][2],BASE[p][1],f)
        if 0<=x<w and 0<=y<h:s.im.putpixel((X+x,Y+y),H(c)[0]+(255,))
    def pat(s,p,f,x,y,rows,pal):
        for j,r in enumerate(rows):
            for i,ch in enumerate(r):
                if ch in pal:s.px(p,f,x+i,y+j,pal[ch])
def gambler():
    SK='141e16 24332a 3a4e3c 54694c 738a60 96ac7c bccb9e';EM='03100c 071f17 0c3125 124836 1a614a 278264 3aa680'
    BK='07070b 0e0e15 181722 242231 353245';GO='4a2c08 7e5414 b4842a dcb044 f8d878 fff0b4';IV='8c7c5e b5a582 d6caa8 eee6cc fffaea'
    VE='1a0e06 301a0a 4a2a10 68401a 8a5a28';LE='1e0e08 34190e 4e2816 6c3a20 8a4e2c';GEM='0a5a34 10784a 189858';PT='0a0a10 14131c 1f1d2a 2b2839 3a364a'
    z=Body(SK,EM,PT,83,sleeve=20,hem=-3,cuff=20);r=z.r
    B=lambda o,q,p=SK,**k:z.block('head',o,q,p,**k)
    # 얼굴: 처진 볼, 매부리코, 금니를 드러낸 웃음
    z.pat('head','front',0,3,['.kkkkkk.','kkkkkkkk','.kk..kk.'],dict(k='0b120d'))
    for f in('right','left','back'):z.pat('head',f,0,1,['kkkkkkkk','kkkkkkkk','k.kkkk.k'],dict(k='14121a'))
    B((-3.9,28.5,-4.8),(7.8,1.2,1.5),dark=.5);B((-.75,26.6,-5.1),(1.5,2.3,1.4));B((-1,25.9,-5.6),(2,1.2,1.7),dark=-.6)
    for s in(1,-1):
        B((s*3.1-1,25.3,-4.9),(2,1.5,1.4),dark=-.6);B((s*3.8-.4,23.8,-4.2),(.8,3.4,3.4),dark=.6)
        b=z.bone('head',(s*2.4,28.9,-5),(0,0,s*(14 if s>0 else -8)));z.block(b,(s*2.4-1.7,28.6,-5.4),(3.4,.9,1),BK)
        for i in range(3):z.block('head',(s*4.1-.45,26.4-i*1.1,-3+i*.3),(.9,1.6,2.6-i*.5),BK)
    B((1.7,27,-4.6),(1.6,1.1,.7),'a86808 c88810 e0a820',glow=True)
    # 왼쪽 눈에 박힌 주사위와 금테
    e=z.bone('head',(-2.4,27.6,-4.6),(0,0,14),'eye');P=(-2.4,27.6)
    z.block(e,(P[0]-1.75,P[1]-1.75,-5.3),(3.5,3.5,1.4),GO);z.block(e,(P[0]-1.3,P[1]-1.3,-6.4),(2.6,2.6,2.4),IV,fade=.4);z.block(e,(P[0]-.5,P[1]-.5,-6.65),(1,1,.5),'a01008 c01c10 d83018',glow=True)
    B((-3,23.9,-4.7),(6,1.9,.9),'0a0508 160a0e',fade=0)
    for j,y in enumerate((24.95,24)):
        for i in range(6):z.block('head',(-2.85+i*.97,y+(.12 if i in(0,5) else 0),-5.05),(.8,.85,.8),GO if (i,j) in((1,0),(4,0),(3,1)) else 'c8b88c e8dcb4 fff6dc')
    B((-3.2,22.9,-4.7),(6.4,1.1,2.6),dark=.1);z.spike('head',(0,23.4,-4.6),(168,0,0),3.2,1.7,BK,n=2)
    c=z.bone('head',(2.6,24.7,-5),(8,-24,0),'cigar');z.block(c,(2.2,24.3,-8.6),(1,1,3.8),'3a1e10 5a3018 7a4626');z.block(c,(2.1,24.2,-6.6),(1.2,1.2,.6),GO);z.block(c,(2.15,24.25,-9.2),(1.1,1.1,.8),'b83408 d85010 f07820',glow=True)
    # 챙 넓은 모자. 비스듬히 눌러썼다
    h=z.bone('head',(0,31,0),(5,0,-7),'hat')
    z.block(h,(-6.2,30.6,-6.9),(12.4,1,13.4),BK);z.block(h,(-6.3,30.45,-7),(12.6,.45,13.6),EM,dark=-.6)
    for s in(1,-1):
        b=z.bone(h,(s*6,30.8,0),(0,0,s*28));z.block(b,(s*7.3-1.4,30.5,-6.4),(2.8,1,12.4),BK,dark=-.4);z.block(b,(s*8.8-.35,30.4,-6.5),(.7,1.2,12.6),GO)
    z.block(h,(-6.2,30.5,-7.3),(12.4,1.2,.6),GO);z.block(h,(-6.2,30.5,6.4),(12.4,1.2,.6),GO)
    z.block(h,(-4.4,31.5,-4.4),(8.8,2,8.8),EM,dark=-.4);z.block(h,(-4.5,32.1,-4.5),(9,.5,9),GO)
    z.block(h,(-4.2,33.4,-4.2),(8.4,3,8.4),BK);z.block(h,(-3.9,36.2,-3.8),(3.4,1.5,7.6),BK,dark=-.4);z.block(h,(.5,36.2,-3.8),(3.4,1.5,7.6),BK,dark=-.4);z.block(h,(-3.6,36,3),(7.2,1.4,.9),BK)
    d=z.bone(h,(3.2,33,-4.8),(0,0,18));z.block(d,(1.9,31.6,-5.7),(2.7,2.7,1.8),IV,fade=.4)
    for x,y in((2.25,33.4),(3.6,33.4),(2.25,32),(3.6,32),(2.92,32.7)):z.block(d,(x,y,-5.9),(.6,.6,.3),'0c0a10')
    for i,(L,a) in enumerate(((9.5,-34),(7.6,-52))):
        b=z.bone(h,(-4.2,32.6,1+i),(20,0,-a),'fe%d'%i)
        for j in range(5):z.block(b,(-4.2-.95+.1*j,32.6+j*L/5,.7+i),(1.9-.28*j,L/5+.1,.6),EM if j<4 else GO,dark=-1-.4*j)
    # 셔츠, 금실 조끼, 나비넥타이
    z.block('body',(-2.5,17.5,-2.6),(5,6.6,.9),IV);z.block('body',(-4.3,12,-2.4),(8.6,9,4.8),VE)
    for s in(1,-1):
        b=z.bone('body',(s*2,22,-2.6),(0,0,s*13));z.block(b,(s*3.1-1.35,13.4,-3.2),(2.7,8.4,1),VE,dark=-.8);z.block(b,(s*1.85-.25,13.4,-3.35),(.5,8.4,.6),GO)
        for y in(14.6,17,19.4):z.block(b,(s*3.2-.4,y,-3.4),(.8,.8,.5),GO)
        z.block('body',(s*1.9-1.2,22,-4),(2.4,1.9,1.4),EM,dark=-1.6);z.block('body',(s*2.8-.5,21.7,-3.9),(1,2.5,1.2),EM,dark=-1)
    z.block('body',(-.65,22.2,-4.3),(1.3,1.4,1),GO);z.block('body',(-4.5,11.6,-2.8),(9,1.4,5.6),BK);z.block('body',(-1.3,11.4,-3.4),(2.6,1.9,.9),GO)
    for i in range(6):z.block('body',(-3+i*.95,14.6-1.25*math.sin(i/5*math.pi),-4),(.75,.55,.5),GO,dark=-.8)
    w=z.bone('body',(-3.2,14,-3.8),(0,0,8),'watch');z.block(w,(-4.3,11.6,-4.2),(2.2,2.4,.8),GO);z.block(w,(-3.8,12.1,-4.4),(1.2,1.4,.4),'f4ecd4 fffaea')
    # 코트: 금테 두른 깃과 검은 털목도리
    z.block('body',(-4.7,12,1.2),(9.4,12,2),EM)
    for s in(1,-1):
        z.block('body',(s*4.5-.55,11.8,-2.9),(1.1,12,5.6),EM,dark=-.3)
        b=z.bone('body',(s*4,22,-3),(0,s*20,s*5));z.block(b,(s*4.3-1.3,12.6,-3.9),(2.6,9.6,.9),EM,dark=-1);z.block(b,(s*3.1-.25,12.6,-4.05),(.5,9.6,.8),GO)
        b=z.bone('body',(s*3,24,0),(0,0,-s*10));z.block(b,(s*4.9-3,21.9,-3.3),(6,2.6,6.6),EM,dark=-.7);z.block(b,(s*5.1-3.1,21.2,-3.5),(6.2,.8,7),GO)
        for i in range(6):z.block(b,(s*7.4-.35,19.7,-2.9+i),(.7,1.7,.7),GO,dark=-.5*(i%2))
    for k in range(2):
        for i in range(18):
            a=math.radians(-150+300*(i+.5*k)/17);x,q=(5.6-k*.9)*math.sin(a),(3.9-k*.6)*math.cos(a);b=z.bone('body',(x,23,q),(26*math.cos(a)+r.uniform(-9,9),math.degrees(a),-28*math.sin(a)+r.uniform(-9,9)));L=2.7+r.random()*1.3
            z.block(b,(x-.95,22.2+k,q-.8),(1.9,L,1.6),BK,dark=-.5-k*.5)
    # 자락: 앞이 열리고 뒤로 길게 흐른다
    for i in range(8):
        a=math.radians(-118+236*i/7);x,q=4.6*math.sin(a),2.7*math.cos(a);L=11.4 if abs(i-3.5)<2 else 10.4;g=z.bone('body',(x,12.6,q),(-13*math.cos(a),math.degrees(a),17*math.sin(a)),'t%d'%i)
        z.block(g,(x-1.75,12.8-L,q-.45),(3.5,L,.9),EM,fade=2.2,dark=-.1*(i%2));z.block(g,(x-1.85,12.5-L,q-.55),(3.7,1,1.1),GO);z.block(g,(x-1.8,14.3-L,q-.5),(3.6,.45,1),GO,dark=.6)
        if i in(0,7):z.block(g,(x-(1.9 if i else -1.3),12.8-L,q-.55),(.6,L,1.1),GO)
    # 바지와 구두
    for s,g in((1,'right_leg'),(-1,'left_leg')):
        x=s*2
        for q in(-1.1,.9):z.block(g,(x+q-.1,3,-2.15),(.25,9,.3),GO,dark=1.4)
        z.block(g,(x-2.15,2,-2.2),(4.3,2,4.4),IV);z.block(g,(x-2.2,0,-3.6),(4.4,2,5.8),BK);z.block(g,(x-2.25,0,-4.3),(4.5,1.6,1.5),GO);z.block(g,(x-2.25,-.05,-3.7),(4.5,.5,6),BK,dark=1)
    # 팔: 넓은 소매, 셔츠 끝, 반지
    for s,g in((1,'right_arm'),(-1,'left_arm')):
        x=s*6;z.block(g,(x-2.4,15,-2.4),(4.8,8.6,4.8),EM);z.block(g,(x-2.45,19,-2.45),(4.9,.7,4.9),GO,dark=.4);z.block(g,(x-2.8,13.2,-2.8),(5.6,3.2,5.6),EM,dark=-.6);z.block(g,(x-2.95,13,-2.95),(5.9,.8,5.9),GO);z.block(g,(x-2.95,15.8,-2.95),(5.9,.5,5.9),GO,dark=.4)
        z.block(g,(x-2.2,12.1,-2.2),(4.4,1.2,4.4),IV);z.block(g,(x-1.8,9.6,-1.7),(3.6,2.8,3.2),SK)
        for i in range(4):
            f=z.bone(g,(x-1.4+i*.93,9.9,-.6),(-14 if s<0 else -62,0,(i-1.5)*(9 if s<0 else 2)));q=x-1.4+i*.93;z.block(f,(q-.42,7.4,-1),(.84,2.7,.9),SK,dark=-.4);z.block(f,(q-.36,6.2,-1),(.72,1.4,.8),'2a2a22 4a4a3a');
            if i in(0,2):z.block(f,(q-.55,8.5,-1.15),(1.1,.7,1.2),GO)
            if i==2:z.block(f,(q-.4,8.4,-1.5),(.8,.8,.6),GEM,glow=True)
        t=z.bone(g,(x-s*1.8,11,-.8),(-30,0,-s*42));z.block(t,(x-s*1.8-.45,8.4,-1.3),(.9,2.8,1),SK)
    # 가죽 주사위 통
    c=z.bone('right_arm',(6,9.6,-2.6),(-90,0,0),'cup');X,Y,K=6,9.6,-2.6
    z.block(c,(X-2.5,Y-3.4,K-2.5),(5,.9,5),GO);z.block(c,(X-2.2,Y-2.6,K-2.2),(4.4,1,4.4),'0a0503 160a06')
    for i in range(8):
        a=i*45;b=z.bone(c,(X,Y,K),(0,a,0));w=z.bone(b,(X,Y-3,K-2.2),(-13,0,0))
        z.block(w,(X-1.25,Y-3,K-2.6),(2.5,7.4,.8),LE,dark=-.35*(i%2));z.block(w,(X-1.6,Y+3.9,K-2.85),(3.2,1.1,1.2),GO);z.block(b,(X-1.2,Y-3.5,K-2.9),(2.4,1,1.1),GO)
        if i%2==0:
            for u,v in((-.55,-1),(.55,-1),(0,.3),(-.55,1.6),(.55,1.6)):z.block(w,(X+u-.33,Y+v-.33,K-2.8),(.66,.66,.4),GO)
    for i,(x,y,k,a,sz) in enumerate(((-1.5,4.7,-.9,24,3),(1.7,4.9,.5,-32,3),(-.1,6.6,1,50,2.8))):
        b=z.bone(c,(X+x,Y+y,K+k),(a,a*1.4,a*.5),'cd%d'%i);h=sz/2;z.block(b,(X+x-h,Y+y-h,K+k-h),(sz,sz,sz),IV,fade=.4)
        for u,v in((-.7,-.7),(0,0),(.7,.7)):
            for q in(1,-1):z.block(b,(X+x+u-.3,Y+y+v-.3,K+k+q*h-.12),(.6,.6,.24),'0c0a10');z.block(b,(X+x+q*h-.12,Y+y+u-.3,K+k-v-.3),(.24,.6,.6),'0c0a10')
        z.block(b,(X+x-.5,Y+y+h-.12,K+k-.5),(1,.24,1),'a01818 c02020')
    # 등짐: 칩 기둥을 꽂는 나무 틀
    z.block('body',(-3.6,14.6,3.2),(7.2,6.4,1.6),LE);z.block('body',(-3.8,20.6,3),(7.6,.8,2),GO);z.block('body',(-3.8,14.2,3),(7.6,.8,2),GO)
    return z
# ---- 관절 ----
KNEE,ELBOW=6,17
class Part:
    """상자 하나. 면마다 0~1의 자리에서 색을 찾는다."""
    def __init__(s,z,c):
        s.group,s.org,s.size,s.infl=c['group'],list(c['org']),list(c['size']),c['infl'];w,h,d=[max(1,math.ceil(v-.01)) for v in s.size];s.faces={}
        for f in FACES:
            X,Y,fw,fh=rect(c['uv'],(w,h,d),f);s.faces[f]=[[(z.im.getpixel((X+x,Y+y)),z.gl.getpixel((X+x,Y+y))) for x in range(fw)] for y in range(fh)]
    def cut(s,y,group):
        """y보다 아래를 떼어 group에 붙인다."""
        low=Part.__new__(Part);low.group,low.infl=group,s.infl;low.org=list(s.org);low.size=[s.size[0],y-s.org[1],s.size[2]];low.faces=dict(s.faces);top=s.size[1]-low.size[1]
        for f in('right','left','back','front'):
            rows=s.faces[f];n=max(1,min(len(rows)-1,round(len(rows)*top/s.size[1])));s.faces[f],low.faces[f]=rows[:n],rows[n:]
        # 관절이 굽을 때 벌어진 틈이 보이지 않게 조금 겹친다.
        s.org=[s.org[0],y-.6,s.org[2]];s.size=[s.size[0],top+.6,s.size[2]];low.infl-=.02;return low
def jointed(z):
    parts=[Part(z,c) for c in z.cubes];groups=[dict(name='root',parent=None,pivot=[0,0,0],rot=[0,0,0])]
    G=lambda n,p,at:groups.append(dict(name=n,parent=p,pivot=list(at),rot=[0,0,0]))
    G('body','root',(0,12,0));G('chest','body',(0,13.5,0));G('head','chest',PIV['head'])
    for s,x in(('right',1),('left',-1)):
        G(s+'_arm','chest',(6*x,22,0));G(s+'_fore',s+'_arm',(6*x,ELBOW,0));G(s+'_leg','root',(2*x,12,0));G(s+'_shin',s+'_leg',(2*x,KNEE,0))
    for g in z.groups:
        p=g['parent']
        if p=='body' and not g['name'][0]=='t':p='chest'
        if p in('right_arm','left_arm') and g['pivot'][1]<ELBOW:p=p.split('_')[0]+'_fore'
        groups.append(dict(g,parent=p))
    for c in list(parts):
        y,h=c.org[1],c.size[1]
        if c.group=='body' and y+h/2>13:c.group='chest'
        for limb,at,low in(('_leg',KNEE,'_shin'),('_arm',ELBOW,'_fore')):
            if not c.group.endswith(limb):continue
            under=c.group.split('_')[0]+low
            if y+h<=at+.8:c.group=under
            elif y<at-.8:parts.append(c.cut(at,under))
    return groups,parts
def bake(groups,parts,tw=128):
    """상자마다 게임이 그림을 읽는 자리에 다시 칠한다. 크기가 딱 떨어지지 않는 상자도 빈 점이 비치지 않는다."""
    cells=[];x=y=row=0
    for c in sorted(parts,key=lambda c:-(c.size[1]+c.size[2])):
        w,h,d=c.size;W,HH=math.ceil(2*(w+d)-1e-6),math.ceil(h+d-1e-6)
        if x+W>tw:x=0;y+=row;row=0
        cells.append((c,x,y,W,HH));x+=W;row=max(row,HH)
    th=next(v for v in(64,128,192,256,320,384) if v>=y+row);im=Image.new('RGBA',(tw,th));gl=Image.new('RGBA',(tw,th));cubes=[]
    for c,u,v,W,HH in cells:
        w,h,d=c.size
        for f in FACES:
            X,Y,fw,fh=rect((u,v),(w,h,d),f);src=c.faces[f]
            for py in range(math.floor(Y+1e-6),min(v+HH,math.ceil(Y+fh-1e-6))):
                for px in range(math.floor(X+1e-6),min(u+W,math.ceil(X+fw-1e-6))):
                    if im.getpixel((px,py))[3] and not(X<=px+.5<X+fw and Y<=py+.5<Y+fh):continue
                    a=src[int(clamp(0,len(src)-1,(py+.5-Y)/fh*len(src)))];p,q=a[int(clamp(0,len(a)-1,(px+.5-X)/fw*len(a)))]
                    im.putpixel((px,py),p);gl.putpixel((px,py),q)
        cubes.append(dict(name='c%d'%len(cubes),group=c.group,org=[round(q,3) for q in c.org],size=[round(q,3) for q in c.size],infl=round(c.infl,3),uv=[u,v]))
    return dict(tw=tw,th=th,groups=groups,cubes=cubes),im,gl
# ---- 동작 ----
sn,cs,TAU=math.sin,math.cos,math.tau
STRIDE,DUTY=14,.58
class Moves:
    def __init__(s):s.clips={}
    def clip(s,name,length,fps=20):
        s.now=dict(length=length,linear=True,tracks={});s.clips[name]=s.now;s.L=length;s.n=max(8,round(length*fps))
    def mv(s,bone,rot=None,pos=None,scale=None):
        t=s.now['tracks'].setdefault(bone,{})
        for ch,fn in(('rotation',rot),('position',pos),('scale',scale)):
            if fn is None:continue
            keys=[[round(s.L*i/s.n,3)]+[round(v,2) for v in fn(s.L*i/s.n)] for i in range(s.n+1)];t[ch]=keys[:1] if all(k[1:]==keys[0][1:] for k in keys) else keys
def cloth(m,T,k=1,amp=4,lift=0):
    w=lambda t,p=0:sn(k*TAU*t/T+p)
    for i in range(8):m.mv('t%d'%i,lambda t,i=i:(-lift-amp*(1+w(t,i*1.1)),0,3*w(t,i+1.6)))
    for i in(0,1):m.mv('fe%d'%i,lambda t,i=i:(6*w(t,i),0,3.4*w(t,i)))
    m.mv('watch',lambda t:(0,0,9*w(t)));m.mv('hat',lambda t:(1.2*w(t),0,0));m.mv('cigar',lambda t:(3.4*w(t),0,0))
def moves():
    m=Moves()
    # 통을 까딱이며 노려본다
    T=4;m.clip('idle',T,12);w=lambda t,k=1,p=0:sn(k*TAU*t/T+p);cloth(m,T)
    m.mv('body',lambda t:(0,2*w(t),0),lambda t:(0,.25*w(t,2),0));m.mv('chest',lambda t:(1.4*w(t,2),0,1.2*w(t)));m.mv('head',lambda t:(2*w(t,2,1),6*w(t),3*w(t,1,.6)))
    m.mv('right_arm',lambda t:(44+3*w(t,2),-11,0));m.mv('right_fore',lambda t:(33+4*w(t,2,.8),0,0));m.mv('left_arm',lambda t:(34-3*w(t,2),24,6));m.mv('left_fore',lambda t:(46-4*w(t,2,.6),8,0))
    m.mv('cup',lambda t:(4*w(t,2),0,7*w(t,1,.4)))
    for s,x in(('right',1),('left',-1)):m.mv(s+'_leg',lambda t:(-2 if x>0 else 3,0,1.6*x));m.mv(s+'_shin',lambda t:(-1,0,0))
    # 느긋하게 어깨를 흔드는 걸음
    T=1.4;m.clip('walk',T,24);w=lambda t,k=1,p=0:sn(k*TAU*t/T+p);cloth(m,T,2,5,8);drop=lambda t:.5+.45*w(t,2,.6)
    m.mv('root',None,lambda t:(.35*w(t,1,.6),-drop(t),0));m.mv('body',lambda t:(-3,7*w(t,1,1.4),2*w(t,1,.6)));m.mv('chest',lambda t:(-3+1.5*w(t,2),-10*w(t,1,1.4),-2.5*w(t,1,.6)));m.mv('head',lambda t:(3+2*w(t,2,1),5*w(t,1,1.4),1.5*w(t)))
    m.mv('right_arm',lambda t:(42-9*w(t,1,1.4),-11,2));m.mv('right_fore',lambda t:(33+5*w(t,2),0,0));m.mv('left_arm',lambda t:(26+13*w(t,1,1.4),16,-4));m.mv('left_fore',lambda t:(44+7*w(t,2,1),0,0));m.mv('cup',lambda t:(4*w(t,2,1),0,5*w(t)))
    for s,x,o in(('right',1,0),('left',-1,.5)):
        def leg(t,o=o):
            f,up=step(t/T+o,STRIDE,3.2,DUTY);return ik(f,12-drop(t)-up,6,6)
        m.mv(s+'_leg',lambda t,leg=leg:(leg(t)[0],0,1*x));m.mv(s+'_shin',lambda t,leg=leg:(leg(t)[1]-leg(t)[0],0,0))
    # 귀 옆에서 흔들다가 1초에 던진다
    T=2.1;m.clip('roll',T,30);sh=lambda t:sm(0,.2,t)*(1-sm(.78,.88,t));th=lambda t:sm(.84,1,t)*(1-sm(1.35,1.85,t));j=lambda t:sh(t)*sn(t*TAU*5.5);cloth(m,T,2,5,4)
    m.mv('body',lambda t:(3*sh(t)-9*th(t),-9*sh(t)+16*th(t),0));m.mv('chest',lambda t:(4*sh(t)-10*th(t)+1.5*j(t),-10*sh(t)+18*th(t),0));m.mv('head',lambda t:(-4*sh(t)+6*th(t),-10*sh(t)-16*th(t),8*sh(t)+2*j(t)))
    m.mv('right_arm',lambda t:(44+54*sh(t)+22*th(t)+5*j(t),-11+4*sh(t)+10*th(t),-10*sh(t)));m.mv('right_fore',lambda t:(33+32*sh(t)-26*th(t)+15*j(t),0,0));m.mv('cup',lambda t:(-18*sh(t)-66*th(t)+22*j(t),0,16*j(t)))
    m.mv('left_arm',lambda t:(34-14*sh(t)-22*th(t),24+8*sh(t),6-24*th(t)));m.mv('left_fore',lambda t:(46+22*sh(t)-20*th(t),8,0))
    for i in range(3):m.mv('cd%d'%i,lambda t,i=i:(55*sh(t)*sn(t*31+i),55*sh(t)*cs(t*27+i),0),lambda t,i=i:(0,1.6*sh(t)*abs(sn(t*17+i*2)),0),lambda t:(max(.01,1-sm(.9,.97,t)+sm(1.75,1.95,t)),)*3)
    for s,x in(('right',1),('left',-1)):m.mv(s+'_leg',lambda t:(-2+10*th(t) if x>0 else 3-9*th(t),0,2*x));m.mv(s+'_shin',lambda t:(-1-8*th(t) if x>0 else -1-6*th(t),0,0))
    return m.clips
def main():
    data,skin,glow=bake(*jointed(gambler()));data['anim']=moves()
    for out in OUT:
        with open(f'{out}/mob_models/gambler.json','w') as file:json.dump(data,file,separators=(',',':'))
        skin.save(f'{out}/textures/entity/gambler.png',optimize=True);glow.save(f'{out}/textures/entity/gambler_glow.png',optimize=True)
    print(len(data['cubes']),'cubes',data['th'],'high, stride',STRIDE/DUTY)
if __name__=='__main__':main()
