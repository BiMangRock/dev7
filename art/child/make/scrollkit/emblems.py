"""보스 여섯의 문양과 핏빛 개화의 문양. 한 벌의 그림을 하늘의 큰 문양(sign_*)과 주문서의 돋을새김이 함께 쓴다.
좌표는 가운데가 (0, 0), x는 오른쪽, y는 위쪽, 대략 -36~36. 조각마다 두께와 앞뒤 자리(z가 클수록 앞), 움직이는 뼈가 있다."""
import sys,os,math
import numpy as np
from PIL import Image,ImageDraw
from boxkit import *
R='rotation';P='position';S='scale'; TAU=math.tau; sin,cos,pi=math.sin,math.cos,math.pi
def ell(cx,cy,rx,ry,rot=0,a0=0,a1=360,n=40):
    q=math.radians(rot); return [(cx+rx*cos(math.radians(a))*cos(q)-ry*sin(math.radians(a))*sin(q),cy+rx*cos(math.radians(a))*sin(q)+ry*sin(math.radians(a))*cos(q)) for a in [a0+(a1-a0)*i/n for i in range(n+1)]]
def tube(pts,w):
    """점을 잇는 굵은 선. w는 0~1에서의 굵기"""
    L=[];Q=[];n=len(pts)-1
    for i,(x,y) in enumerate(pts):
        a,b=pts[max(0,i-1)],pts[min(n,i+1)]; dx,dy=b[0]-a[0],b[1]-a[1]; l=math.hypot(dx,dy) or 1; h=(w(i/n) if callable(w) else w)/2; L.append((x-dy/l*h,y+dx/l*h)); Q.append((x+dy/l*h,y-dx/l*h))
    return L+Q[::-1]
def bez(p,n=14): 
    out=[]
    for i in range(n+1):
        t=i/n; q=[tuple(v) for v in p]
        while len(q)>1: q=[((1-t)*a[0]+t*b[0],(1-t)*a[1]+t*b[1]) for a,b in zip(q,q[1:])]
        out.append(q[0])
    return out
def pet(cx,cy,ang,L,W,notch=0,point=.0):
    """밑동이 (cx, cy)이고 ang(위가 0, 오른쪽이 +) 쪽으로 뻗는 꽃잎"""
    a=math.radians(ang); out=[]
    for s in(1,-1):
        seq=[]
        for i in range(17):
            t=i/16; w=W/2*(math.sin(min(1,t*1.18)*pi*.62)/math.sin(pi*.62*1) if t<.7 else math.sqrt(max(0,1-((t-.62)/.38)**(2.4-point))))*(.35+.65*min(1,t*2.2)); y=L*(t if t<.99 else 1-notch); seq.append((s*w,y))
        out+=seq if s==1 else seq[::-1]
    return [(cx+x*cos(a)+y*sin(a),cy-x*sin(a)+y*cos(a)) for x,y in out]
mir=lambda p:[(-x,y) for x,y in p]
class Art:
    def __init__(s,key,half=36): s.key=key; s.half=half; s.parts=[]; s.bones=[('b',None,(0,0))]
    def bone(s,n,at,parent='b'): s.bones.append((n,parent,at)); return n
    def add(s,polys,pal,z=0,d=3,bone='b',base=2.4,line=True,pat=None,holes=(),grad=.9,glow=1,small=True,name=None):
        polys=[polys] if isinstance(polys[0],tuple) else polys; s.parts.append(dict(polys=polys,pal=ramp(pal) if isinstance(pal,str) else pal,z=z,d=d,bone=bone,base=base,line=line,pat=pat,holes=[holes] if holes and isinstance(holes[0],tuple) else holes,grad=grad,glow=glow,small=small,name=name or f'p{len(s.parts)}'))
    def both(s,poly,pal,z=0,d=3,bones=('b','b'),pal2=None,**k):
        poly=[poly] if isinstance(poly[0],tuple) else poly; s.add(poly,pal,z,d,bones[0],**k); s.add([mir(p) for p in poly],pal2 or pal,z,d,bones[1],**k)
    def raster(s,p,scale=1):
        """조각 하나를 점 그림으로. 돌려주는 값은 (가림판, 색 배열)"""
        N=int(2*s.half*scale); K=6; im=Image.new('L',(N*K,N*K)); g=ImageDraw.Draw(im); f=lambda q:[((x+s.half)*scale*K,(s.half-y)*scale*K) for x,y in q]
        for q in p['polys']: g.polygon(f(q),fill=255)
        for q in p['holes']: g.polygon(f(q),fill=0)
        M=np.array(im.resize((N,N),Image.BOX))>118
        from scipy.ndimage import distance_transform_edt as edt
        D=edt(np.pad(M,1))[1:-1,1:-1]; gy,gx=np.gradient(D); pal=p['pal']; ys=np.where(M.any(1))[0]; C={}
        if not len(ys): return M,C
        y0,y1=ys[0],ys[-1]+1; rn=random.Random(len(s.key)+N)
        for j,i in zip(*np.where(M)):
            x=(i+.5)/scale-s.half; y=s.half-(j+.5)/scale; d=D[j,i]; e=max(0,1-(d-1)/(3.2*scale)); v=p['base']+(gx[j,i]*.8+gy[j,i]*1.3)*e+p['grad']*(.5-(j-y0)/(y1-y0))*1.4+(.3 if rn.random()<.1 else 0)
            if p['line'] and d<1.01 and (scale>.7 or D.max()>2.4): v=(0 if gx[j,i]+gy[j,i]<.05 else 1) if scale>.7 else 1.2
            c=None
            if p['pat']: c=p['pat'](x,y,d/scale,v)
            C[(int(i),int(j))]=c if isinstance(c,tuple) else cl(pal,round(v if c is None else c))
        return M,C
def rects(M):
    """가림판을 되도록 큰 네모로 나눈다"""
    M=M.copy(); out=[]; H,W=M.shape
    while M.any():
        best=(0,)
        hist=np.zeros(W,int)
        for j in range(H):
            hist=np.where(M[j],hist+1,0); st=[]
            for i in range(W+1):
                h=hist[i] if i<W else 0; s0=i
                while st and st[-1][1]>=h: s0,hh=st.pop(); a=hh*(i-s0); best=max(best,(a,s0,j-hh+1,i-s0,hh))
                st.append((s0,h))
        _,x,y,w,h=map(int,best); M[y:y+h,x:x+w]=False; out.append((x,y,w,h))
    return out

GOLD6='5c2c08 a8620c e09a1c ffc940 ffe88c fffbdc'
def holy():
    a=Art('holy'); PANES=['a01838 d83050 ff5868 ff98a0','a85010 e88020 ffa840 ffd488','988010 d8b820 ffe050 fff4a8','207838 38a850 70d878 b8f4b0','1c50a0 3080e0 60b0ff b0dcff','5828a0 8450d8 b080ff dcc4ff','a02878 d848a8 ff80cc ffc0e8']
    # 색유리 햇살 일곱: 길이가 서로 다르다
    for i in range(7):
        q=-78+26*i; L=(25,28,30,31,30,28,25)[i]; w=5.6; r=math.radians(q); u,v=(sin(r),cos(r)),(cos(r),-sin(r)); o=(0,-10); p=lambda k,s:(o[0]+u[0]*k+v[0]*s,o[1]+u[1]*k+v[1]*s); b=a.bone(f'ray{i}',o)
        a.add([p(14,-w*.35),p(L+8,-w),p(L+11.5,0),p(L+8,w),p(14,w*.35)],PANES[i],-3,2,b,base=1.9,pat=lambda x,y,d,v_,r=r:0 if abs((x*sin(r)+(y+10)*cos(r))%11-5.5)<.5 else None)
    # 날개: 깃 세 겹
    for s in(0,1):
        b=a.bone(f'wing{s}',((9 if s else -9),-6)); m_=(lambda p:p) if s else mir
        for l,(n,L0,z,pal) in enumerate(((6,24,0,'a87830 d8b468 f4e0a8 fffaf0 ffffff'),(5,17,1.6,'b88838 e8c878 fff0c8 ffffff ffffff'),(4,11,3.2,'c89840 ffe09c fff8e0 ffffff ffffff'))):
            for j in range(n): q=36+j*(19-l); a.add(m_(pet(7+j*.8,-3-j*1.4,q,L0*(1.12-.07*j),6.4-l*.7,0,.5)),pal,z+.24*j,2,b,base=2.6,grad=.3)
    a.add(ell(0,-6,11.5,17),GOLD6,3,5,holes=ell(0,-6,7.6,12.8),base=3); a.add(ell(0,-6,8.4,13.6),'5c9cd8 90ccf8 c8ecff f4fcff ffffff',2.6,3,base=2.6,line=False,grad=1.6)
    a.add([[(-1.5,-16),(1.5,-16),(1.5,4),(-1.5,4)],[(-5.2,-4.6),(5.2,-4.6),(5.2,-1.6),(-5.2,-1.6)]],GOLD6,6.2,2,base=4)
    for x,y,r_ in((0,11.6,3.2),(0,-23.4,2.6),(-11.2,-6,2),(11.2,-6,2)): a.add([(x,y+r_*1.3),(x+r_,y),(x,y-r_*1.3),(x-r_,y)],'a01838 f04060 ff90a0 ffffff',7,3,base=1.8)
    a.add([(-14,-27),(-9,-24),(9,-24),(14,-27),(9,-30),(0,-32),(-9,-30)],GOLD6,3.4,4,base=3)
    def act(m): pass
    a.moves=lambda t,k: {**{f'ray{i}':{S:(1,1+.09*sin(t*TAU*2+i*1.4)+.12*k,1)} for i in range(7)},'wing0':{R:(0,-14*sin(t*TAU)-10*k,-7*sin(t*TAU)-12*k)},'wing1':{R:(0,14*sin(t*TAU)+10*k,7*sin(t*TAU)+12*k)}}
    return a
def fallen():
    a=Art('fallen'); F='180408 480a14 8c1420 cc2830 f85848'; rn=random.Random(5)
    # 부서져 떨어지는 후광
    for i in range(7):
        q0=-104+31*i+rn.uniform(-3,3); r0,r1=26,31.5; pts=[(r1*sin(math.radians(q0+k*23/6)),4+r1*cos(math.radians(q0+k*23/6))) for k in range(7)]+[(r0*sin(math.radians(q0+k*23/6)),4+r0*cos(math.radians(q0+k*23/6))) for k in range(6,-1,-1)]
        q=math.radians(q0+11); off=(0,1.6,0,2.6,.6,0,2)[i]; pts=[(x+sin(q)*off,y+cos(q)*off) for x,y in pts]; a.add(pts,'3c1808 7c3810 b86020 e89840 ffd080',-3,3,a.bone(f'halo{i}',(28*sin(q),4+28*cos(q))),base=2.4)
    # 아래로 꺾인 해진 날개 세 쌍
    for s in(0,1):
        m_=(lambda p:p) if s else mir
        for w,(y0,q0,n,L) in enumerate(((8,62,5,25),(1,98,5,27),(-7,132,4,22))):
            b=a.bone(f'wing{s}{w}',((6 if s else -6),y0))
            for j in range(n): 
                if (w,j)==(1,3) and s: continue
                a.add(m_(pet(6+j*1.2,y0-j*.8,q0+j*11-(4 if s else 0),L*(1.06-.09*j)*(1 if (j+w+s)%4 else .78),6.2,.12 if (j+w)%2 else 0,.7)),F,-1+w*1.4+.22*j,2,b,base=2.3,grad=.2,pat=lambda x,y,d,v:(4 if 1.05<d<1.9 and (int(x*2)+int(y))%7==0 else None))
    # 금 간 심장
    hrt=[(16*sin(t)**3*.86,(13*cos(t)-5*cos(2*t)-2*cos(3*t)-cos(4*t))*.86-1) for t in [i/48*TAU for i in range(49)]]
    crack=lambda x:-1.5+3.2*sin(x*1.1)+.35*x
    a.bone('heart',(0,0)); a.add(hrt,'2c0408 780c18 c01c28 f03c38 ff7c60 ffc8a0',5,6,'heart',base=2.6,pat=lambda x,y,d,v:lit((255,226,150)) if abs(x-(2.4*sin(y*.62)+.12*y))<.8 and y>-11 else lit((255,150,70)) if abs(x-(2.4*sin(y*.62)+.12*y))<1.7 and y>-11 else (4 if abs(y-3-x*.7+sin(x))<.5 and x>2 else None))
    a.add([[(-9.5,12),(-6.5,24),(-3,15.5),(0,28),(3,15.5),(6.5,22),(5.4,17),(9.5,12)]],'3c1808 8c4410 d08028 ffc058 fff0b0',4,4,'heart',base=2.6)
    for i,(x,L) in enumerate(((-7,7),(-2.6,13),(2.4,9),(6.4,5))): b=a.bone(f'drip{i}',(x,-9)); a.add([(x-1.3,-9),(x+1.3,-9),(x+1.1,-13-L),(x+1.9,-15-L),(x,-18-L),(x-1.9,-15-L),(x-1.1,-13-L)],'48040c 900c1c d82030 ff6050 ffc0a0',4,3,b,base=2.4)
    a.moves=lambda t,k:{**{f'halo{i}':{P:(0,1.6*sin(t*TAU+i*1.9),0),R:(0,0,5*sin(t*TAU+i*2.3))} for i in range(7)},**{f'wing{s}{w}':{R:(0,(1 if s else -1)*8*sin(t*TAU-w*.6),(1 if s else -1)*(5*sin(t*TAU-w*.6)+16*k))} for s in(0,1) for w in range(3)},**{f'drip{i}':{S:(1,.7+.5*((t*2+i*.27)%1),1)} for i in range(4)},'heart':{S:(1+.07*max(0,sin(t*TAU*4))**4+.14*k,)*3}}
    return a
def stone():
    a=Art('stone'); G='0c2c1c 185034 2c8450 54b868 98e080 dcffb0'; SK='6c4838 b88468 e8b890 ffd8b0 fff0d0'; ST='383c3c 5c6260 848a86 aab0a8 d0d4ca f0f2e8'
    # 뱀 아홉: 부채처럼 펼쳐지고 저마다 다른 쪽을 본다
    for i in range(9):
        q=-104+26*i; L=(18,21,22,22,23,22,22,21,18)[i]; r=math.radians(q); sd=1 if i%2 else -1; u=(sin(r),cos(r)); v=(cos(r),-sin(r)); o=(u[0]*11,4+u[1]*9); at=lambda k,s:(o[0]+u[0]*k+v[0]*s,o[1]+u[1]*k+v[1]*s)
        path=bez([at(-3,0),at(L*.35,7*sd),at(L*.62,-8*sd),at(L*.86,1*sd)],18); b=a.bone(f'sn{i}',o); h=a.bone(f'sh{i}',path[-1],b); z=-2+.5*(i%3)
        a.add(tube(path,lambda t:7.4-2.4*t),G,z,3,b,base=2.3,grad=.2,pat=lambda x,y,d,v_,o=o:(v_+1 if int(math.hypot(x-o[0],y-o[1]))%4==0 and d>1 else None))
        e=path[-1]; d_=(e[0]-path[-3][0],e[1]-path[-3][1]); l=math.hypot(*d_); d_=(d_[0]/l,d_[1]/l); n_=(d_[1],-d_[0]); hp=lambda k,s:(e[0]+d_[0]*k+n_[0]*s,e[1]+d_[1]*k+n_[1]*s)
        a.add([hp(-1.5,-2.2),hp(1.5,-4.3),hp(4.6,-3.4),hp(6.8,-1.6),hp(6.8,1.6),hp(4.6,3.4),hp(1.5,4.3),hp(-1.5,2.2)],G,z+1.4,4,h,base=3); a.add([ell(*hp(3,-1.8),.8,.8),ell(*hp(3,1.8),.8,.8)],'ffd040 ffe890',z+4.8,1,h,line=False,base=1,small=False)
        a.add([hp(6.4,-.5),hp(9,-.5),hp(10.4,-1.6),hp(9.8,0),hp(10.4,1.6),hp(9,.5),hp(6.4,.5)],'c02040 ff4860 ff90a0',z+1.6,1,h,line=False,base=1,small=False)
    # 얼굴: 오른쪽 아래부터 돌이 되어 간다
    first=len(a.parts); fb=len(a.bones)
    a.add(ell(0,-3,14.5,17),G,-1,3,base=1.2,grad=.4)
    face=[(-9.4,8),(-10,0),(-8.6,-9),(-4.6,-16),(0,-18.6),(4.6,-16),(8.6,-9),(10,0),(9.4,8),(0,11)]
    turn_=lambda x,y:x*.8-y*.55+1.6*sin(y*.8)+1.2*sin(x*1.3)
    def skin(x,y,d,v):
        k=turn_(x,y); STR,SKR=ramp(ST),ramp(SK)
        if abs(k-3)<.7: return lit((190,255,120))
        if k<3: 
            if abs(abs(x)-6)<1.7 and -7<y<-4: return cl(SKR,2)[:3]
            return cl(SKR,v+.5 if d>1.1 else 0)
        if abs(x-6-1.4*sin(y))<.5 or abs(y+10-sin(x*1.5))<.5: return STR[0]
        return cl(STR,v)
    a.add(face,SK,3,5,base=2.5,grad=.5,pat=skin)
    lock=lambda x,y,d,v:v-1.3 if abs((x*.42+.5*sin(y*.35))%1-.5)<.14 else v
    a.both([bez([(-1,10.6),(-13,10),(-13,2),(-12,-6),(-18,-16),(-13,-25)],16)+bez([(-10,-23),(-8.6,-12),(-8.8,-3),(-7.4,5),(-1,7.4)],16)],G,4,3,base=2.6,pat=lock)
    a.add([[(-1.1,-2),(1.1,-2),(1.8,-7.4),(-1.8,-7.4)]],'a87058 d8a080 ffd8b8',8,1.4,line=False,base=1.3); a.add([(-2.9,-11.4),(-1,-10.4),(0,-11),(1,-10.4),(2.9,-11.4),(0,-13.6)],'6c1428 b02c44 e85c70',8,1.4,base=1.2)
    for s in(-1,1): 
        b=a.bone(f'eye{s+1}',(s*4.6,-1.4)); a.add([(s*1.6,-1.8),(s*3.4,.9),(s*6.4,1.4),(s*8.4,.6),(s*7.4,-2.4),(s*4.4,-3.4)],'0c2814 e8ffd0 ffffff ffffff',8.2,1,b,base=2,grad=0); a.add([(s*3.9,1.1),(s*5.9,1.3),(s*5.8,-3),(s*4,-3)],'1c7830 60f050 d0ff80',9.4,1,b,base=1.4,line=False); a.add([(s*4.5,.9),(s*5.3,.9),(s*5.3,-2.8),(s*4.5,-2.8)],'04140a',10.2,.8,b,base=0,line=False,small=False)
        a.add([(s*2,1),(s*3.6,2),(s*6.8,2.5),(s*9.4,2.6),(s*7,1.7),(s*3.6,1)],'10301c 1c4c2c',9,1,base=.6,line=False)
    # 금빛 월계관
    for s in(-1,1):
        for j in range(5): a.add(pet(s*(2+j*2.2),7.4+.7*j-.16*j*j,s*(58-9*j),6,3.2,0,.8),GOLD6,8+.2*j,2,base=3,grad=.2)
    a.add([(0,12.4),(2.6,9),(0,5.6),(-2.6,9)],'5828a0 9858f0 d0a8ff ffffff',10,3,base=1.8)
    K_=1.2; oy=-5
    for p in a.parts[first:]:
        p['polys']=[[(x*K_,y*K_+oy) for x,y in q] for q in p['polys']]
        if p['pat']: p['pat']=lambda x,y,d,v,f=p['pat']:f(x/K_,(y-oy)/K_,d,v)
    a.bones[fb:]=[(n,q,(x*K_,y*K_+oy)) for n,q,(x,y) in a.bones[fb:]]
    a.moves=lambda t,k:{**{f'sn{i}':{R:(9*sin(t*TAU+i*1.7),0,7*sin(t*TAU*(1+i%2)+i*2.1)*(1-.5*k)+(i-4)*2.4*k)} for i in range(9)},**{f'sh{i}':{R:(0,0,12*sin(t*TAU*2+i*1.3))} for i in range(9)},**{f'eye{e}':{S:(1,(.12 if .46<t<.5 and not k else 1)+.35*k,1)} for e in(0,2)}}
    return a
def bloom():
    a=Art('bloom'); A='7c1c4c b83878 e864a4 ff94c4 ffc4dc fff0f4'; B='a02c60 d8508c ff84b4 ffb4d0 ffe0ea ffffff'; L='123c28 1f6438 389850 6cc868 b8f098'
    # 덩굴이 좌우로 감겨 받침이 된다
    for s in(0,1):
        m_=(lambda p:p) if s else mir; b=a.bone(f'vine{s}',((4 if s else -4),-16))
        a.add(m_(tube(bez([(1,-20),(14,-34),(30,-26),(33,-10),(27,2),(19,-1),(20,-9)],26),lambda t:3.8-2*t)),L,-3,3,b,base=2)
        for (x,y,q,l,w) in((13,-27,150,12,7),(25,-26,120,12,7),(32,-13,70,12,7),(30,0,20,12,6),(20,-28,40,9,6)): a.add(m_(pet(x,y,q,l,w,0,.8)),L,-2,2,b,base=2.6,grad=.3,pat=lambda x,y,d,v:v+1 if d>2.2 else None)
        a.add(m_(ell(20,-9,3.4,3.4)),A,-1,3,b,base=3)
    # 큰 꽃잎 다섯: 끝이 하트처럼 갈라진 날개 모양이라 나비를 닮았다
    for i,(q,l,w) in enumerate(((-58,33,25),(58,33,25),(0,31,23),(-122,25,21),(122,25,21))):
        r=math.radians(q); b=a.bone(f'big{i}',(0,-2))
        def vein(x,y,d,v,r=r):
            k=x*cos(r)-(y+2)*sin(r); m=x*sin(r)+(y+2)*cos(r)
            if m<6: return v-1.4
            if d<2.1 and d>1.1: return 5
            f=abs((math.atan2(k,m)*7.6)%1-.5); return v-1.2 if f<.1 else v+m*.035-.5
        a.add(pet(0,-2,q,l,w,.16),A,(0,0,.8,1.6,1.6)[i],2,b,base=2.6,grad=.5,pat=vein)
    for i in range(6): q=i*60+30; b=a.bone(f'mid{i}',(0,-2)); a.add(pet(0,-2,q,16.5,11.5,.1),B,3.6+.2*(i%2),2,b,base=2.7,grad=.4,pat=lambda x,y,d,v:5 if 1.1<d<1.9 else v-1 if math.hypot(x,y+2)<7 else None)
    for i in range(5): q=i*72; a.add(pet(0,-2,q,9.6,7.4,.08),'b84878 f088b0 ffc0d4 fff0f4 ffffff',6+.2*(i%2),2,a.bone(f'in{i}',(0,-2)),base=2.6,grad=.3)
    a.add(ell(0,-2,4,4),GOLD6,8,4,base=3.4,pat=lambda x,y,d,v:2 if (int(x+40)+int(y+40))%3==0 else None)
    for s in(-1,1):
        a.add(tube(bez([(s*1,1),(s*4,18),(s*9,24),(s*12,30)],14),1.6),GOLD6,-1,2,a.bone(f'ant{s+1}',(0,0)),base=3,line=False); a.add(ell(s*12,30.6,2.4,2.4),GOLD6,-.6,3,f'ant{s+1}',base=4)
    a.moves=lambda t,k:{**{f'big{i}':{R:((0,0,6,0,0)[i]*sin(t*TAU),(-1,1,0,-1,1)[i]*(14*sin(t*TAU*(2 if k else 1)-(i>2)*.6)+18*k),0),S:(1+.04*sin(t*TAU+i),)*3} for i in range(5)},**{f'mid{i}':{S:(1+.06*sin(t*TAU*2+i)+.16*k,)*3} for i in range(6)},**{f'vine{s}':{R:(0,0,(1 if s else -1)*3*sin(t*TAU+1))} for s in(0,1)},**{f'ant{s}':{R:(0,0,5*sin(t*TAU*2+s))} for s in(0,2)}}
    return a
def jest():
    a=Art('jest'); RD='4c0814 98142c dc2840 ff5860 ffa098'; BU='0c1850 1c3498 3464e4 68a0ff b4d8ff'; W='6c5478 b8a0c0 e8dce8 ffffff ffffff'
    # 펼친 카드 다섯 장
    for i in range(5):
        q=-56+28*i; r=math.radians(q); u,v=(sin(r),cos(r)),(cos(r),-sin(r)); p=lambda k,s:(u[0]*k+v[0]*s,-8+u[1]*k+v[1]*s); c=(210,30,60) if i%2 else (40,40,70); b=a.bone(f'card{i}',(0,-8))
        a.add([p(14,-7),p(41,-7),p(43,-5.5),p(43,5.5),p(41,7),p(14,7)],'5c4870 c8b8d8 f8f4ff ffffff ffffff',-5+.6*i,1,b,base=3,grad=.2,pat=lambda x,y,d,v_,r=r,c=c:(c if (lambda k,s:abs(s+3.8)+abs(k-39)*.9<2.1 or abs(s)*1.1+abs(k-32)*.8<3.4)(x*sin(r)+(y+8)*cos(r),x*cos(r)-(y+8)*sin(r)) else None))
    # 두 색 모자의 뿔 셋, 방울
    for i,(pts,pal) in enumerate((([(-3,8),(-16,30),(-34,20),(-31,3)],RD),([(3,8),(16,30),(34,20),(31,3)],BU))):
        b=a.bone(f'horn{i}',((-6,6),(6,6))[i]); e=pts[-1]; a.add(tube(bez(pts,20),lambda t:15*(1-t)**.75+3),pal,0,4,b,base=2.3,pat=lambda x,y,d,v:None if d<1.1 else v+(1.2 if (int(x+80)//5+int(y+80)//5)%4==0 else 0)); g=a.bone(f'bell{i}',e,b); a.add(ell(e[0],e[1]-3,4,4),GOLD6,1.4,4,g,base=3.2,pat=lambda x,y,d,v,e=e:0 if abs(y-e[1]+4.6)<.6 and abs(x-e[0])<2.4 or abs(x-e[0])<.6 and -6.6<y-e[1]<-4.4 else None)
    b=a.bone('horn2',(0,10)); a.add(tube(bez([(0,8),(-1,22),(7,31),(1,34)],16),lambda t:13*(1-t)**.8+3),RD,1,4,b,base=2.4,pat=lambda x,y,d,v:cl(ramp(BU),v) if x>1.2 else None); g=a.bone('bell2',(1,34),b); a.add(ell(1,32,3.6,3.6),GOLD6,2.4,4,g,base=3.2)
    # 물결 목깃
    for i in range(9): q=-100-200*0+0; x=-20+5*i; b='b'; a.add(pet(x*.45,-17,180-(x*2.6),17,8.6,0,.6),RD if i%2 else BU,1+.3*(i%3),2,b,base=2.6,grad=.5); a.add(ell(x*.45+17*sin(math.radians(180-x*2.6)),-17+17*cos(math.radians(180-x*2.6)),1.7,1.7),GOLD6,2.6,2,b,base=3.4,small=False)
    # 가면: 반은 웃고 반은 운다
    fc=ell(0,-5,13,15.4); a.bone('face',(0,-5)); a.add(fc,W,4,5,'face',base=2.7,pat=lambda x,y,d,v:cl(ramp('343c74 8090c8 b8c8f0 dce8ff f0f8ff'),v) if x>0 and d>1 else None)
    a.add([(-13.6,6),(-10,10.6),(0,12),(10,10.6),(13.6,6),(12.6,3),(7,6.4),(0,7.4),(-7,6.4),(-12.6,3)],GOLD6,6,5,'face',base=3)
    a.add([[(-9,-1.4),(-6,2.8),(-3,-1.4),(-4.4,-1.6),(-6,.4),(-7.6,-1.6)]],'200c24',9.2,1,'face',base=0,line=False); a.add([(3,1.6),(9,2.4),(8.6,-1.6),(6,-2.8),(3.4,-1.6)],'200c24 200c24',9.2,1,'face',base=0,line=False); a.add(ell(6,.2,1.3,1.3),'60c0ff ffffff',10,1,'face',base=1,line=False)
    a.add([(-7.4,4.4),(-4.6,4.4),(-6,9)],'dc2840 ff5860',9.2,1,'face',base=1,line=False,small=False); a.add([(-7.4,-2.6),(-4.6,-2.6),(-6,-8)],'dc2840 ff5860',9.2,1,'face',base=1,line=False)
    t=a.bone('drop',(7,-3)); a.add([(7,-3),(8.8,-7.4),(7,-9.4),(5.2,-7.4)],'2050c0 50a0ff b0e4ff ffffff',9.6,1.6,t,base=1.6)
    a.add(ell(0,-6,2.7,2.7),'8c1024 e02840 ff6870 ffc0b8',9,4,'face',base=2.2)
    a.add(bez([(-10,-9.4),(-7,-17),(0,-16)],10)+[(0,-12.6)]+bez([(0,-12.6),(-5.6,-13.4),(-8.4,-8.8)],8),'3c0814 d02038 ff5868',9.2,1.4,'face',base=1.2,line=False); a.add(bez([(0,-12.6),(6,-11.6),(9,-16.4)],10)+bez([(10,-14),(6,-8.6),(0,-10.6)],8)+[(0,-16)],'0c1850 2850c0 68a0ff',9.2,1.4,'face',base=1.2,line=False)
    a.moves=lambda t,k:{**{f'horn{i}':{R:(0,0,(7*sin(t*TAU*2+i*2)+(-14,14,8)[i]*k))} for i in range(3)},**{f'bell{i}':{R:(0,0,16*sin(t*TAU*2+i*2-1))} for i in range(3)},**{f'card{i}':{R:(0,0,(i-2)*(-2.6*sin(t*TAU)-7*k))} for i in range(5)},'face':{R:(0,0,6*sin(t*TAU*2)*(1+k))},'drop':{P:(0,-5*((t*2)%1),0),S:(1-.6*((t*2)%1),)*3}}
    return a
def wraith():
    a=Art('wraith'); B='2c2838 6c6474 a8a094 d8d0b8 f4eedc ffffff'; C='0c5068 1c98b0 40dcec a8f8ff ffffff'; Z='142c1c 28502c 44783c 6ca054 a0cc78'
    # 붉은 망토와 두 손
    a.add([(-12,-2),(-24,-10),(-33,-31),(-25,-28),(-21,-34),(-14,-29),(-8,-35),(0,-30),(8,-35),(14,-29),(21,-34),(25,-28),(33,-31),(24,-10),(12,-2)],'1c0c1c 3c1424 6c1c30 9c2c40 c8505c',-5,3,a.bone('cape',(0,-6)),base=2,pat=lambda x,y,d,v:v-1 if abs((x*.32*(1-(y+2)*.012))%2-1)<.24 else None)
    for s in(0,1):
        m_=(lambda p:p) if s else mir; b=a.bone(f'arm{s}',((13 if s else -13),-12)); X=lambda x:x if s else -x
        a.add([m_(tube([(12,-13),(23,-6)],4.2)),m_(tube([(22,-6),(26,6)],3.6))],B,-1,3,b,base=2.8); a.add(m_(ell(22.6,-6,3.2,3.2)),B,-.4,4,b,base=3)
        a.add(m_(ell(26.6,8.6,4.2,3.8)),B,0,3,b,base=3)
        for j,(q,l) in enumerate(((-34,8),(-12,11),(8,11),(28,9),(74,7))): r=math.radians(q); a.add(m_(tube([(26.6+2*sin(r),9+2*cos(r)),(26.6+l*sin(r),9+l*cos(r))],2.4)),B,.6,2,b,base=3)
        # 손끝의 실이 꿰맨 머리 둘을 매단다
        h=a.bone(f'zom{s}',(X(27),6))
        for j,x in enumerate((24.4,29.6)): a.add(m_(tube(bez([(x,3),(x+2-j*3,-6),(x+(j*2-1),-15)],10),1.1)),C,1.6,1,h,base=3,line=False); hd=[(21.6,-13),(32.6,-13),(33,-24),(30,-27),(24,-27),(21.2,-24)]; a.add(m_(hd),Z if s else '2c2418 5c4c30 94805c c0a87c e0d0a4',1,5,h,base=2.5)
        a.add([m_([(23,-17),(26,-17),(26,-20),(23,-20)]),m_([(28.4,-17),(31.4,-17),(31.4,-20),(28.4,-20)])],C,5.8,1,h,base=2.4,line=False); a.add(m_([(24,-23.4),(30.6,-23.4),(30.6,-24.8),(24,-24.8)]),'140c10',5.8,1,h,base=0,line=False); a.add([m_(tube([(21.8+k*2.6,-14.2),(23.4+k*2.6,-15.8)],1)) for k in range(4)],C,5.8,1,h,base=3,line=False,small=False)
    # 해골
    sk=[(-13.6,8),(-15,0),(-13,-7),(-9.6,-9.4),(-9,-13),(9,-13),(9.6,-9.4),(13,-7),(15,0),(13.6,8),(8,14),(-8,14)]
    a.bone('skull',(0,-2)); a.add(sk,B,4,6,'skull',base=3,pat=lambda x,y,d,v:lit((90,236,250)) if abs(x-7-1.6*sin(y*.9))<.55 and 2.5<y<12 else None)
    a.add([tube([(5.4,y),(9.6,y+1)],1.2) for y in(4.4,7,9.6)],C,9.6,1,'skull',base=3,line=False)
    for s in(-1,1): a.add([(s*2.6,-1.4),(s*4,2.6),(s*9,3.6),(s*11.4,.6),(s*9.6,-3.8),(s*5,-4.4)],'0c0814 181020',9.6,1,'skull',base=.6,line=False); e=a.bone(f'eye{s+1}',(s*7,-.6),'skull'); a.add([(s*7,2.4),(s*9.4,-.6),(s*7,-3.4),(s*4.8,-.6)],C,10.2,1.4,e,base=2.6,line=False)
    a.add([(0,-4),(2.4,-8.4),(.6,-7.8),(0,-8.8),(-.6,-7.8),(-2.4,-8.4)],'0c0814',9.6,1,'skull',base=0,line=False)
    a.add([[(x,-10.4),(x+2.6,-10.4),(x+2.6,-14.2),(x,-14.2)] for x in(-7.9,-4.7,-1.5,1.7,4.9)],'5c5464 b8b0a0 f0ead4 ffffff',8.6,2,'skull',base=2.4)
    j=a.bone('jaw',(0,-13),'skull'); a.add([(-9.4,-13.6),(-10.4,-19),(-6,-23.6),(6,-23.6),(10.4,-19),(9.4,-13.6),(7,-17.4),(-7,-17.4)],B,4.6,5,j,base=2.5); a.add([[(x,-14.6),(x+2.4,-14.6),(x+2.4,-18),(x,-18)] for x in(-6,-2.8,.4,3.6)],'5c5464 b8b0a0 f0ead4 ffffff',8.4,2,j,base=2.4)
    # 왕관
    cr=a.bone('crown',(0,13),'skull'); a.add([(-14.6,11),(-16.4,25),(-10.4,18.6),(-7.4,30),(-3.6,19.6),(0,34),(3.6,19.6),(7.4,30),(10.4,18.6),(16.4,25),(14.6,11),(0,8.6)],GOLD6,6,6,cr,base=3)
    for x,y in((-10.6,14),(0,12.6),(10.6,14)): a.add([(x,y+3),(x+2.4,y),(x,y-3),(x-2.4,y)],C if x else 'a01838 f04060 ff90a0 ffffff',11.6,2,cr,base=2)
    a.moves=lambda t,k:{'jaw':{P:(0,-1.4*max(0,sin(t*TAU*2))-2.4*k,0)},'skull':{R:(0,0,3*sin(t*TAU))},'crown':{P:(0,.8*max(0,sin(t*TAU*2-.6))+2.4*k,0)},**{f'arm{s}':{R:(0,0,(1 if s else -1)*(4*sin(t*TAU+s)+9*k))} for s in(0,1)},**{f'zom{s}':{R:(0,0,9*sin(t*TAU+s*2-.8))} for s in(0,1)},**{f'eye{e}':{S:(1+.2*sin(t*TAU*4)+.5*k,)*3} for e in(0,2)},'cape':{R:(3*sin(t*TAU),0,0)}}
    return a
def blood():
    a=Art('blood'); A='28040c 5c0818 981428 d02838 f85048 ffa078'; B='48060f 90101f cc2430 f84c40 ff8c60 ffd0a0'
    for i in range(9):
        q=-120+30*i; r=math.radians(q); sd=1 if q>0 else -1 if q<0 else 0; u=(sin(r),cos(r)); L=30; e=(u[0]*L,-3+u[1]*L); c=(u[0]*L*.6-cos(r)*4*sd,-3+u[1]*L*.6+sin(r)*4*sd+6); f=a.bone(f'fil{i}',(0,-3)); a.add(tube(bez([(0,-3),c,(e[0],e[1]+3)],14),1.5),'a02028 f06040 ffb060',-3,2,f,base=1.6,line=False); a.add(ell(e[0],e[1]+3,2.2,2.6),GOLD6,-2.4,3,f,base=3.6)
    for i,(q,l,w) in enumerate(((-50,27,20),(50,27,20),(0,25,18),(-100,25,19),(100,25,19),(-150,22,17),(150,22,17))): a.add(pet(0,-3,q,l,w,.1),A,(0,0,.6,.9,.9,1.4,1.4)[i],2,a.bone(f'big{i}',(0,-3)),base=2.5,grad=.4,pat=lambda x,y,d,v:4 if 1.1<d<1.9 else v-1.2 if math.hypot(x,y+3)<8 or abs((math.atan2(x,y+3)*7)%1-.5)<.09 else None)
    for i in range(6): a.add(pet(0,-3,i*60+30,15,11,.08),B,3.6+.2*(i%2),2,a.bone(f'mid{i}',(0,-3)),base=2.5,grad=.4,pat=lambda x,y,d,v:5 if 1.1<d<1.7 else None)
    hrt=[(16*sin(t)**3*.42,(13*cos(t)-5*cos(2*t)-2*cos(3*t)-cos(4*t))*.42-3) for t in [i/40*TAU for i in range(41)]]; a.add(hrt,'48060f b01828 ff4840 ffa070 fff0c0',6.4,4,a.bone('heart',(0,-3)),base=2.8)
    for i,(x,y,L) in enumerate(((-13,-19,5),(-4,-25,7),(6,-24,4),(14,-18,7))): a.add([(x-1,y),(x+1,y),(x+1.7,y-L),(x,y-L-2.4),(x-1.7,y-L)],'48040c b01424 ff4040 ffb090',1.5,2,a.bone(f'drip{i}',(x,y)),base=1.9)
    a.moves=lambda t,k:{**{f'fil{i}':{R:(0,0,4*sin(t*TAU+i))} for i in range(9)},**{f'big{i}':{R:(0,0,2*sin(t*TAU+i)),S:(1+.05*sin(t*TAU*2+i),)*3} for i in range(7)},'heart':{S:(1+.2*max(0,sin(t*TAU*4))**4,)*3},**{f'drip{i}':{S:(1,.6+.6*((t*2+i*.3)%1),1)} for i in range(4)}}
    return a
def memory():
    """기억의 주문서: 펼친 수첩에서 피어난 물망초"""
    a=Art('memory'); PB='2c5cc0 4484e4 64a8fc 94ccff c8e6ff ffffff'; L='123c28 1f6438 389850 6cc868 b8f098'
    b=a.bone('book',(0,-20))
    a.both([(0,-33),(33,-29),(33,-7),(0,-12)],'4c2814 7c4824 a86c38 cc9450 ecc080',-4,3,(b,b),base=2.6)
    a.both([(0,-30),(30,-26),(30,-5),(16,-4),(0,-10)],'a88c60 d0b888 ecdcb0 fbf2d4 ffffff',-1.5,3,(b,b),base=3.4,pat=lambda x,y,d,v:1 if d>2.4 and int(y+60+abs(x)*-.12)%5==0 else None)
    for s in(0,1):
        m_=(lambda p:p) if s else mir; v=a.bone(f'lf{s}',((5 if s else -5),-12))
        for q,l,w in((98,22,10),(128,17,8)): a.add(m_(pet(3,-9,q,l,w,0,.8)),L,.4,2,v,base=2.8,grad=.3,pat=lambda x,y,d,v:v+1 if d>2.6 else None)
    for i in range(5):
        q=i*72; r=math.radians(q)
        def vein(x,y,d,v,r=r):
            m=x*sin(r)+(y-7)*cos(r)
            if m<8.5: return 5
            if 1.1<d<2.1: return 4
            return v+m*.03-.6
        a.add(pet(0,7,q,24,23,.06),PB,2+.3*(i%2),3,a.bone(f'big{i}',(0,7)),base=2.5,grad=.5,pat=vein)
    for i in range(5): a.add(pet(0,7,i*72+36,9,5),'e8a828 ffd860 fff4b0 ffffff',5.4,2,a.bone(f'in{i}',(0,7)),base=2)
    a.add(ell(0,7,4.6,4.6),GOLD6,7,3,base=3.6,pat=lambda x,y,d,v:1 if math.hypot(x,y-7)<1.8 else None)
    for s in(-1,1):
        c=a.bone(f'sm{s+1}',(s*26,16))
        for i in range(5): a.add(pet(s*26,16,i*72+20,8.6,8.4,.05),'6c50c0 9478e4 bca4ff e4d8ff ffffff',1,2,c,base=2.6,grad=.3)
        a.add(ell(s*26,16,2.4,2.4),GOLD6,3,2,c,base=4)
    a.moves=lambda t,k:{**{f'big{i}':{S:(1+.04*sin(t*TAU+i)+.1*k,)*3} for i in range(5)},**{f'sm{s}':{R:(0,0,8*sin(t*TAU+s))} for s in(0,2)},**{f'lf{s}':{R:(0,0,(1 if s else -1)*4*sin(t*TAU))} for s in(0,1)}}
    return a
ARTS=dict(memory=memory,holy=holy,fallen=fallen,stone=stone,bloom=bloom,jest=jest,wraith=wraith,blood=blood)
def flat(a,scale=1,small=True):
    """모든 조각을 앞에서 본 한 장. (칸 -> (색, 높이))"""
    out={}
    for p in sorted(a.parts,key=lambda p:p['z']+p['d']):
        if not small and not p['small']: continue
        for k,c in a.raster(p,scale)[1].items(): out[k]=(c,p['z']+p['d'])
    return out
def sign(key,out):
    a=ARTS[key](); m=Model('sign_'+key,512,512,seed=2); D={n:o for n,_,o in a.bones}; H=a.half
    for n,p,(x,y) in a.bones: m.G(n,p,(-x,y+H,0))   # 앞(-Z)에서 볼 때 그림의 오른쪽이 -X
    for p in a.parts:
        M,C=a.raster(p); 
        for i,(x,y,w,h) in enumerate(rects(M)):
            def paint(f,X,Y,W,h_,x=x,y=y,w=w,h=h,C=C,pal=p['pal'],g=p['glow']):
                if f in('north','south'): c=C[(x+(X if f=='north' else w-1-X),y+Y)]; k=.5 if f=='north' else .3
                else: i_=x if f=='west' else x+w-1 if f=='east' else x+(X if f=='up' else X); j_=y+Y if f in('east','west') else y if f=='up' else y+h-1; c=C[(max(x,min(x+w-1,i_)),max(y,min(y+h-1,j_)))]; k=.4 if f=='up' else .26
                return tuple(int(v*(.8 if f!='north' else 1)) for v in c[:3])+(1,k*(1 if len(c)<4 else 1.08) if k*1.08<=1 else 1)
            m.C(f'{p["name"]}_{i}',p['bone'],(H-x-w,2*H-y-h,-p['z']-p['d']),(w,h,max(1,round(p['d']))),paint,.004*(i%3))
    def track(L,n,kf):
        tr={}
        for i in range(n+1):
            t=i/n
            for b,ch in a.moves(t,kf(t)).items():
                for c,v in ch.items(): tr.setdefault(b,{}).setdefault(c,[]).append([round(t*L,3),*(round(q,3) for q in((v[0],-v[1],-v[2]) if c==R else (-v[0],v[1],-v[2]) if c==P else v))])
        return dict(length=L,tracks=tr)
    m.anim=dict(idle=track(4,32,lambda t:0),act=track(3,30,lambda t:math.sin(math.pi*min(1,t/.85))**1.4 if t<.85 else 0)); m.save(out)
if __name__=='__main__':
    OUT=sys.argv[1]; os.makedirs(OUT,exist_ok=True)
    if len(sys.argv)>2 and sys.argv[2]=='flat':
        im=Image.new('RGB',(72*7*4,72*4+38*4),(30,24,50))
        for i,k in enumerate(ARTS):
            for sc,yy in((1,0),(38/72,72)):
                for (x,y),(c,_) in flat(ARTS[k](),sc,sc==1).items(): im.paste(c[:3],((i*72+x)*4,(yy+y)*4,(i*72+x)*4+4,(yy+y)*4+4))
        im.save(OUT+'/flat.png')
    else: [sign(k,OUT) for k in (sys.argv[2:] or ARTS)]
