"""보스 전용 주문서 일곱 장(여섯 보스와 핏빛 개화)과 주문서의 재. 실행: python3 scrolls.py <결과 폴더>
scroll_<이름>_<확률>: 확률마다 모양은 같고 테두리 그림만 다르다. open은 0초가 말린 모습, 1초가 펼친 모습. 게임에서는 0.5배, 앞은 -Z."""
import sys,os
from blooms import *
from blooms import loop,leaves
from emblems import ARTS,flat,rects,GOLD6
import numpy as np
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'; os.makedirs(OUT,exist_ok=True)
W,N,LS=46,9,6; H=N*LS; TOP=H+8; EM_=40
curve=lambda y:2.4*math.sin(y/H*TAU*.95+.3)
TRIM={100:(ramp('3c2010 6c4020 9c6434 c48c50 e4b878'),0),60:(ramp('50586c 8490a8 b8c4d8 e4ecf8 ffffff'),0),10:(ramp('9c5408 e09018 ffc83c ffe88c ffffe0'),1)}
hs=lambda *a:(lambda v:v-math.floor(v))(math.sin(sum(q*k for q,k in zip(a,(127.1,311.7,74.7))))*43758.5453)
def paper(kind):
    """종이의 바탕 그림. (열, 줄) -> 색. None이면 찢어진 자리"""
    P=dict(holy='c8a060 e4c890 f4e2b8 fcf2d8 fffcf0',fallen='14060a 28101a 3c1420 541c28 702830',stone='4c5450 6c746e 888f86 a2a89e bcc2b6',bloom='5c9048 8cb868 b4d88c d2ecb0 ecfad4',jest='30144c 4c2074 68309c 8444bc a868d8',wraith='0c1428 18243e 243456 32466c 486088',blood='1c040a 38081a 560e20 74142a 942034',memory='6c84c8 98b0e4 c0d4f8 e0ecff f8fcff')
    pal=ramp(P[kind])
    def q(i,j):
        x,y=i-W/2+.5,j; e=min(i,W-1-i); n=hs(i,j); v=2.6+(n<.14)*-.8+(n>.9)*.6-(e<2)*.9-(j<3 or j>H-4)*1.1+.35*math.sin(j*.33+math.sin(i*.4))
        if kind in('fallen','wraith','blood') and e<(3.4 if kind!='blood' else 2)*hs(j//2,i>W/2)-.5: return None
        if kind=='wraith' and j>H-9 and hs(i//2,3)*9>H-j: return None
        if kind=='fallen':
            k=abs(math.sin(i*.42+2.2*math.sin(j*.21))+math.sin(j*.37+1.7*math.sin(i*.19)));
            if k<.07: return lit((255,110,40)) if n<.5 else (150,36,20)
            if k<.16: return pal[0]
        if kind=='stone':
            if (j%13==0) or (i+(j//13)*11)%23==0: return pal[0]
            if j%13==1 or (i+(j//13)*11)%23==1: v+=1
            if hs(i//3,j//3)>.86: return (84,132,72) if n<.6 else (112,160,88)
        if kind=='bloom':
            k=abs(((abs(x)+j*.9)*.13)%1-.5); 
            if abs(x)<1: v+=1.4
            elif k<.06: v-=1.3
        if kind=='jest':
            a,b=(i+j)//8,(i-j+400)//8; v=3.2 if (a+b)%2 else 1.4
            if (i+j)%8==0 or (i-j+400)%8==0: v-=.8
        if kind=='wraith' and (i*3+j)%7==0: v+=.6
        if kind=='blood':
            r_=((i+(j//9%2)*6)%12-5.5); t=j%9; edge=abs(r_)*.9+max(0,t-3)*.9; v=1.2+t*.32
            if abs(edge-6.4)<.8: v=4.2
        if kind in('holy','bloom','memory') and 5<=i<W-5 and 6<=j<H-6:   # 문양이 또렷하도록 짙은 바탕을 깐다
            D=ramp('342c6c 503c88 7c4c98 b0649c dc8494 f4b088') if kind=='holy' else ramp('5c6cc8 4858b4 3c469c 343684 2c2a6c 241e54') if kind=='memory' else ramp('5c9c58 4a8a50 3c7848 306844 28583c 204a34'); k=(j-6)/(H-12)*5+(hs(i,j)-.5)*.9
            if kind=='bloom' and abs(((abs(x)+j*.9)*.13)%1-.5)<.07: k-=.9
            return cl(D,round(k))
        if kind=='holy' and hs(i//2,j)>.93: v-=.7
        return cl(pal,round(v))
    return q
def cyl(m,name,g,c,L,r,paint,infl=0):
    """팔각 막대. 길이는 X 방향"""
    x,y,z=c; k=max(1,round(r*.42)); 
    for i,(h,d) in enumerate(((r,k),(k,r),(round(r*.78),round(r*.78)))): m.C(f'{name}{i}',g,(x-L/2,y-h,z-d),(L,2*h,2*d),paint,infl+.03*(i==2))
def build(kind,tier):
    tr={}; idle={}; T,TG=TRIM[tier]; tl=(lambda c:c[:3]+(1,.55)) if TG else (lambda c:c); m=Model(f'scroll_{kind}_{tier}',512,512,seed=11); m.G('b',None,(0,0,0))
    pap=paper(kind); art=flat(ARTS[kind](),EM_/72,False); ox,oy=(W-EM_)//2,(H-EM_)//2
    # 종이 띠 아홉. 저마다 따로 움직여서 말리고 펴지고 물결친다
    for s in range(N):
        y1=TOP-s*LS; za,zb=curve(s*LS),curve((s+1)*LS); g=f'p{s}'; ang=math.degrees(math.atan2(zb-za,LS)); m.G(g,'b',(0,y1,za),(-ang,0,0)); cut=np.zeros((LS,W),bool)
        def front(X,Y,s=s):
            j=s*LS+min(LS-1,Y); c=pap(X,j)
            if c is None: return None
            e=min(X-3,W-4-X,j-4,H-5-j)
            if e in(0,1) and not(kind in('fallen','wraith') and hs(X//3,j//3,2)<.13):
                k=(X+j)%6; v=(3 if e==0 else 1.4)+(1 if k==0 else -.6 if k==3 else 0); return tl(cl(T,v))
            if e==2 and tier==10 and (X+j)%4==0: return tl(T[3])
            return c
        m.C(g,g,(-W/2,y1-LS-.35,za),(W,LS+1,1),lambda f,X,Y,w,h,front=front:(lambda c:None if c is None else c if f=='north' else tuple(int(v*(.72 if f=='south' else .85)) for v in c[:3]))(front(X if f=='north' else W-1-X if f=='south' else X if w==W else 0,Y)))
        # 돋을새김: 문양을 높이 셋으로 나눠 붙인다
        lv={k:(c,min(3,1+int(max(0,z+1)/4))) for k,(c,z) in art.items()}
        for h_ in(1,2,3):
            M=np.zeros((LS,W),bool)
            for (i,j),(c,l) in lv.items():
                J=j+oy-s*LS
                if l==h_ and 0<=J<LS: M[J,i+ox]=True
            for n_,(x,y,w,h) in enumerate(rects(M)):
                def emb(f,X,Y,w_,hh,x=x,y=y,w=w,h=h,s=s):
                    i=x+(X if f=='north' else w-1-X if f=='south' else 0 if f=='west' else w-1 if f=='east' else X); j=y+(Y if f in('north','south','east','west') else 0 if f=='up' else h-1); c=lv[(min(x+w-1,i)-ox,min(y+h-1,j)+s*LS-oy)][0]; return tuple(int(v*(1 if f=='north' else .74)) for v in c[:3])+((1,.12) if f=='north' else ())
                m.C(f'{g}e{h_}{n_}',g,(W/2-x-w,y1-y-h,za-h_*.8),(w,h,1),emb,.003*(n_%3)+.05*(h_>1))
        t0=.06+s*.085; up=H*0+s*LS; tr[g]={P:keys((0,0,up-1,-za),(t0,0,up-1,-za),(min(1,t0+.14),0,0,0),(1,0,0,0)) if t0+.14<1 else keys((0,0,up-1,-za),(t0,0,up-1,-za),(1,0,0,0)),S:keys((0,.94,.02,.02),(t0,.94,.02,.02),(min(1,t0+.12),1,1,1),(1.001,1,1,1))}
        idle[g]={P:loop(lambda u,s=s:(0,0,1.1*(s/N)*math.sin(u-s*.55)),n=24),R:loop(lambda u,s=s:(2.6*(s/N)*math.cos(u-s*.55),0,0),n=24)}
    # 축 둘
    ROD=dict(holy='8c5c18 c88c28 f0bc48 ffe08c fffbe0',fallen='100810 20121c 34202c 4c303c 68444c',stone='123c28 1f6440 389458 62bc70 a0e494',bloom='3c2414 5c3a20 7c5434 a07448 c89c68',jest='',wraith='6c6454 a49c84 cfc7ac ece6d0 fffcf0',blood='140609 28101a 40182a 5c2438 803448',memory='3c2c50 5c4478 80609c a484c0 ccb0e0'); rp=ramp(ROD[kind]) if ROD[kind] else None
    def rod(f,X,Y,w,h):
        if kind=='jest': return (rgb('#fff8f4') if ((X+Y)//4)%2 else rgb('#e02c44')) if f!='down' else (rgb('#c8b8c8') if ((X+Y)//4)%2 else rgb('#8c1428'))
        v=2+(f=='up')*1.2-(f=='down')*1.4+(Y==0)*.8
        if kind=='stone': v+=(.9 if (X+Y*2)%6<2 else -.5)
        elif kind in('bloom','blood','memory'): v+=.8*math.sin(X*.7+Y*2.1)
        elif kind=='wraith': v+=-1.2 if hs(X//2,Y)>.88 else 0
        elif kind=='holy': v+=(-1 if X%9==0 else .8 if X%9==1 else 0)
        elif hs(X,Y)>.9: return lit((220,60,30))
        return cl(rp,round(v))
    m.G('top','b',(0,TOP+3,0)); m.G('bot','b',(0,8-3,0)); yt,yb=TOP+3,5
    for g,y in(('top',yt),('bot',yb)):
        cyl(m,g+'r',g,(0,y,0),W+4,3,rod)
        for s in(-1,1):   # 확률을 알려 주는 마개
            for i,(x,L,r_) in enumerate(((W/2+3,2,5),(W/2+5.5,3,4),(W/2+8,2,5))): cyl(m,f'{g}c{s}{i}',g,(s*x,y,0),L,r_,lambda f,X,Y,w,h,i=i: tl(cl(T,2.4+(f=='up')-(f=='down')*1.6+(Y==0)*.8-((X+Y)%3==0)*.5-(i==1)*.8)),.01*i)
            m.G(f'{g}g{s}',g,(s*(W/2+11),y,0),(45,0,0)); m.C(f'{g}g{s}',f'{g}g{s}',(s*(W/2+10.5)-1.5,y-2,-2),(3,4,4),lambda f,X,Y,w,h: None if tier==100 else lit(dict(holy=(255,240,170),fallen=(255,70,40),stone=(120,255,140),bloom=(255,150,200),jest=(200,120,255),wraith=(110,240,255),blood=(255,50,60),memory=(150,210,255))[kind]) if tier==10 and (X+Y)%3 else cl(T,3))
    # 10%에만: 위 가운데의 보석 장식
    only=lambda p:(lambda *a:p(*a) if tier==10 else None)
    for i,(w,h,y) in enumerate(((14,2,0),(8,3,2),(4,3,5))): m.C(f'fin{i}','top',(-w/2,yt+3+y,-2),(w,h,4),only(lambda f,X,Y,w_,h_: tl(cl(T,2+(f=='up')+(X%3==0)))))
    # 말린 두루마리: 펴질수록 가늘어진다
    m.G('roll','bot',(0,yb,0)); cyl(m,'roll','roll',(0,yb,0),W-2,6,lambda f,X,Y,w,h:(lambda c:c[:3] if c else None)(pap(max(4,min(W-5,X+1)),(Y*3+14)%H) if f not in('east','west') else cl(ramp('6c5a44 a08c6c d0bc98'),(X+Y)%3)))
    tr['roll']={S:keys((0,1,1,1),(1,1,.36,.36))}; tr['bot']={P:keys((0,0,H-7,0),(.06,0,H-7,0),(.86,0,-1.4,0),(1,0,0,0))}; idle['bot']={P:loop(lambda u:(0,0,1.2*math.sin(u-N*.55)),n=24),R:loop(lambda u:(5*math.sin(u-N*.55-.6),0,0),n=24)}; idle['top']={R:loop(lambda u:(0,0,.8*math.sin(u)))}
    deco(m,kind,tr,idle,yt,yb); m.anim=dict(open=dict(length=1,tracks=tr),idle=dict(length=4,tracks=idle)); m.save(OUT)
def blade(m,name,parent,at,rot,segs,Wd,prof,paint,share,bend,depth=1,LL=7,cup=0):
    ns=leafpetal(m,name,parent,at,0,segs,LL,Wd,prof,paint,share,depth=depth,cup=cup); q={g['name']:g for g in m.groups}
    for j,n in enumerate(ns): q[n]['rot']=rot if j==0 else bend
    return ns
def deco(m,kind,tr,idle,yt,yb):
    X0=W/2+9
    if kind in('holy','fallen'):
        A=ramp('b89050 e8cc90 fff4d8 ffffff ffffff') if kind=='holy' else ramp('14060a 34101a 641824 9c2430 dc4038'); q=lambda X,t,hw,y,tot:(lambda c:c[:3]+(1,.2) if kind=='holy' else c)(cl(A,.6+3.4*t-(abs(X)<.8)*.9-(int(y)%3==0)*.5)) if min(hw-abs(X),tot-y)>=1 else (A[1] if kind=='holy' else lit((230,60,40)))
        for s in(0,1):
            sg=1 if s else -1; m.G(f'wg{s}','top',(sg*(W/2+2),yt+2,1)); idle[f'wg{s}']={R:loop(lambda u,sg=sg:(0,sg*10*math.sin(u*2),sg*6*math.sin(u*2)))}
            for l in(0,1):
                for j in range(6-l):
                    L=(3,3,3,2,2,2)[j]; 
                    if kind=='fallen' and (j+s+l)%4==1: L=1
                    a=(28+j*15 if kind=='holy' else 78+j*15); blade(m,f'f{s}{l}{j}',f'wg{s}',(sg*(W/2+2+j*.8),yt+2-j*.5,1+l*1.2+j*.25),(6,180,-sg*a),L,5,SPOON,q,f'ft{L}{l}',(4,0,sg*(-7 if kind=='holy' else 8)),LL=6 if l==0 else 4)
        if kind=='holy':
            for i,c in enumerate(('ff5868','ffa840','ffe050','70d878','60b0ff','b080ff','ff80cc')): x=(i-3)*7; g=f'gl{i}'; m.G(g,'bot',(x,yb-3,0)); m.C(g+'s',g,(x-.5,yb-7,-.5),(1,4,1),lambda *a:GD[1],0,share='gls'); m.C(g,g,(x-1.5,yb-12,-1),(3,5,2),lambda f,X,Y,w,h,c=c: lit(tuple(min(255,int(v*(1.12-.12*Y))) for v in rgb('#'+c))),0); idle[g]={R:loop(lambda u,i=i:(7*math.sin(u*2+i),0,7*math.sin(u+i)))}
        else: drips(m,idle,yb,ramp('48040c 900c1c d82030 ff6050'),9)
    if kind=='stone':
        SN=ramp('123c28 1f6440 389458 62bc70 a0e494')
        for g,y,d in(('top',yt,1),('bot',yb,-1)):
            for s in(-1,1):
                par=g; at=[s*(X0+1),y,0]; q0=90 if s<0 else -90
                for j in range(6):
                    b=f'{g}s{s}{j}'; m.G(b,par,tuple(at),(0,0,q0-s*-1*30*d*0) if j==0 else (14*math.sin(j*2),0,-s*d*-34 if j<5 else -s*d*20)); w=6-j//2
                    m.C(b,b,(at[0]-w/2,at[1],at[2]-w/2),(w,6,w),lambda f,X,Y,w_,h_: cl(SN,2+(.9 if (X+Y*2)%5<2 else -.4)+(f=='up')) if f!='north' or 1 else None,.02*(j%2),share=f'sk{w}'); at[1]+=5; par=b
                    if j: idle[b]={R:loop(lambda u,j=j,s=s:(5*math.sin(u*2+j*.8),0,6*math.sin(u-j*.7+s)))}
                h=b+'h'; m.G(h,par,tuple(at),(0,0,0)); x,yy=at[0],at[1]; m.C(h,h,(x-3.5,yy,-3),(7,6,6),lambda f,X,Y,w_,h_: lit((255,216,70)) if (f in('north','south') and X in(1,5) and Y in(2,3)) else cl(SN,3-(Y>3)*.8+(X%3==0)*.5)); m.C(h+'n',h,(x-2.5,yy+5.6,-2),(5,3,4),lambda f,X,Y,w_,h_: cl(SN,3.4-(Y==2)*1.4)); m.C(h+'t',h,(x-.5,yy+8,-.5),(1,4,1),lambda f,X,Y,w_,h_: rgb('#ff4860'))
    if kind in('bloom','blood','memory'):
        red=kind=='blood'; pk=BI if red else ramp('9c2860 cc4488 f070ac ff9cc8 ffc8e0 ffe8f0'); rm=BR if red else ramp('b03870 ffc4dc ffe4f0 ffffff'); vn=BV if red else ramp('ff70b0 ffd8a0'); lf=GL if red else GR
        if kind=='memory': pk=ramp('1c3478 2448a0 3464c8 4c84e4 6ca4f4 90c0fc'); rm=ramp('2448a0 90c0fc b8dcff d8ecff'); vn=ramp('5c98f0 ffe8a0')
        leaf=lambda X,t,hw,y,tot: cl(lf,(4 if abs(X)<.8 else 1.6+2*t-(hw-abs(X)<1)))
        for i,(x,g,y,sz) in enumerate(((-W/2-1,'top',yt+2,1),(W/2+1,'top',yt+2,1),(W/2,'bot',yb,.7),(-W/2,'bot',yb,.7))):
            h=f'bh{i}'; m.G(h,g,(x,y,-4),(-68,0,0)); n0=len(m.groups)
            ring(m,{},f'bo{i}',h,(x,y,-4),6,1.6,i*9,2 if sz<1 else 3,5,9,WIDE,velvet(pk,rm,9,vn,1),(0,)*3,(0,)*3,split=True); ring(m,{},f'bi{i}',h,(x,y+.6,-4),5,1.4,30,2,4,6,ROUND,velvet(pk[1:],rm,6,vn,2),(0,)*3,(0,)*3)
            for q in m.groups[n0:]: a=q['name'].split('_'); q['rot']=((-74,-6,-10)[int(a[1])] if a[0].startswith('bo') else (-40,-4)[int(a[1])],q['rot'][1],0)
            if red and sz==1: filaments(m,{},h,(x,y+1,-4),7,1,ramp('a01428 e03040 ff6450 ffa468'),BG,L=5,key=f'fl{i}'); 
            if red and sz==1:
                for q in m.groups:
                    if q['name'].startswith(f'fl{i}'): j=int(q['name'][-1]); q['rot']=((-64,8,26,30)[j],q['rot'][1],0)
            m.C(h+'c',h,(x-1.5,y+1,-5.5),(3,3,3),lambda f,X,Y,w,h_: lit((GG if not red else BG)[2+(X+Y)%2]))
        for s in(-1,1):
            for j in range(7):
                y=TOP-3-j*7.4; g=f'p{min(N-1,int((TOP-y)//LS))}'; blade(m,f'vl{s}{j}',g,(s*(W/2-1),y,curve(TOP-y)-1),(-24,0,-s*(70 if j%2 else 118)),2,7,POINT,leaf,'vl',(24,0,0),LL=5)
        if red: drips(m,idle,yb,ramp('48040c 900c1c d82030 ff6050'),6)
    if kind=='jest':
        for i in range(9):
            x=(i-4)*5.4; g=f'fg{i}'; c=('e02c44','3464e4','ffc83c')[i%3]; m.G(g,'bot',(x,yb-3,0)); 
            for j,w in enumerate((6,4,2)): m.C(f'{g}{j}',g,(x-w/2,yb-3-(j+1)*3,-.5),(w,3,1),lambda f,X,Y,w_,h_,c=c: tuple(int(v*(1 if (X+Y)%4 else .8)) for v in rgb('#'+c)),0)
            m.C(g+'b',g,(x-1.5,yb-14,-1.5),(3,3,3),lambda f,X,Y,w_,h_: cl(ramp(GOLD6),3+(f=='up')-(Y==2)),0,share='bl'); idle[g]={R:loop(lambda u,i=i:(9*math.sin(u*2-i*.7),0,3*math.sin(u+i)))}
        for s in(-1,1):
            par='top'; at=[s*(W/2-6),yt+3,0]; pal=ramp('4c0814 98142c dc2840 ff5860') if s<0 else ramp('0c1850 1c3498 3464e4 68a0ff')
            for j,w in enumerate((10,9,7,5,4)): b=f'hn{s}{j}'; m.G(b,par,tuple(at),(0,0,-s*(20 if j==0 else 30))); m.C(b,b,(at[0]-w/2,at[1]-1,-w/2+.5),(w,7,w-1),lambda f,X,Y,w_,h_,pal=pal: cl(pal,2+(1 if ((X//3)+(Y//3))%2 else 0)-(f in('south','east'))*.6),.02*(j%2)); at[1]+=5; par=b; idle[b]={R:loop(lambda u,j=j:(3*math.sin(u*2-j*.6),0,4*math.sin(u*2-j*.6)))}
            b=f'hb{s}'; m.G(b,par,tuple(at)); x,y=at[0],at[1]; [m.C(f'{b}{i}',b,(x-r,y-1+o,-d),(2*r,2*h,2*d),lambda f,X,Y,w_,h_: cl(ramp(GOLD6),3+(f=='up')-(Y>3)),0) for i,(r,h,d,o) in enumerate(((3,2,3,1),(2,3,2,0)))]
    if kind=='wraith':
        for g,y in(('top',yt),('bot',yb)):
            for s in(-1,1):   # 축 끝의 작은 해골
                x=s*(X0+6); k=f'{g}k{s}'; m.G(k,g,(x,y,0),(0,s*-18,0)); m.C(k,k,(x-4,y-3,-4),(8,7,8),lambda f,X,Y,w_,h_: lit((90,236,250)) if f=='north' and Y in(3,4) and X in(1,2,5,6) and not(X in(1,6) and Y==3) else (24,18,36) if f=='north' and Y==5 and X in(3,4) else cl(BONE[1:],2+(f=='up')-(Y>5)*.8+(hs(X,Y)>.8)*-.7)); m.C(k+'j',k,(x-3,y-6,-3.6),(6,3,6),lambda f,X,Y,w_,h_: (24,18,36) if f=='north' and X%2==0 and Y<2 else cl(BONE[1:],1.6))
        for s in(-1,1):   # 가장자리를 꿰맨 푸른 실
            for j in range(8):
                y=TOP-5-j*6; g=f'p{min(N-1,int((TOP-y)//LS))}'; b=f'th{s}{j}'; z=curve(TOP-y)-1; m.G(b,g,(s*(W/2-1),y,z),(0,0,s*(24 if j%2 else -24))); m.C(b,b,(s*(W/2-1)-3,y-.5,z-.4),(6,1,2),lambda f,X,Y,w_,h_: lit((110,240,255) if X%3 else (210,255,255)),0,share='thr')
        for i in range(5):
            x=(i-2)*10; g=f'ws{i}'; L=5+(i*3)%4; m.G(g,'bot',(x,yb-3,0)); m.C(g+'s',g,(x-.5,yb-3-L,-.5),(1,L,1),lambda *a: lit((64,200,230)),0); [m.C(f'{g}w{j}',g,(x-r,yb-3-L-o,-r),(2*r,h,2*r),lambda f,X,Y,w_,h_,j=j: lit(((40,170,220),(110,235,255),(225,255,255))[(X+Y+j)%3]),0) for j,(r,h,o) in enumerate(((1,2,1),(2,3,4),(1,2,6)))]; idle[g]={R:loop(lambda u,i=i:(10*math.sin(u+i),0,10*math.sin(u+i*1.6)))}
def drips(m,idle,yb,pal,n):
    for i in range(n):
        x=(i-(n-1)/2)*W/n+math.sin(i*5)*1.5; L=4+(i*5)%7; g=f'dr{i}'; m.G(g,'bot',(x,yb-3,0)); m.C(g,g,(x-1,yb-3-L,-1),(2,L,2),lambda f,X,Y,w_,h_: cl(pal,1+2*Y/h_),0); m.C(g+'d',g,(x-1.5,yb-6-L,-1.5),(3,3,3),lambda f,X,Y,w_,h_: lit(pal[3]) if (X,Y)==(0,0) else pal[2],0,share='drp'); idle[g]={S:loop(lambda u,i=i:(1,1+.35*math.sin(u*2+i*1.7),1))}
def ash():
    """주문서의 재: 타다 남은 두루마리 한 끝이 재 더미에 꽂혀 있다"""
    m=Model('ash',256,256,seed=5); m.G('b',None,(0,0,0)); rn=random.Random(8); A=ramp('1c1a20 34323a 504e56 74727a 9c9aa0 c4c2c4'); em=lambda p:(lambda f,X,Y,w,h: lit((255,120,40)) if hs(X,Y,w)>.965 else p(f,X,Y,w,h))
    for i in range(46):
        a=rn.uniform(0,TAU); d=16*rn.random()**.6; s=rn.choice((2,3,4,5)); hh=max(1,round((1-d/17)*9)); x,z=d*math.sin(a),d*math.cos(a); g=f'a{i}'; m.G(g,'b',(x,0,z),(rn.uniform(-14,14),rn.uniform(0,90),rn.uniform(-14,14))); v=rn.uniform(1.4,3.4); m.C(g,g,(x-s/2-1,-.5,z-s/2-1),(s+2,hh,s+2),em(lambda f,X,Y,w,h,v=v: cl(A,v+(f=='up')*1.1-(Y>h/2)*.6+(hs(X,Y,v)>.8)*.8-(hs(X,Y,v)<.12))),0)
    # 타다 남은 종이: 윗부분에 테두리와 붉게 타는 가장자리
    PA=ramp('241c1c 58463c a48c68 d8c498 f0e0b8'); prof=(7,8,9,9,8,8,6,5,3)
    for s,(rot,x0) in enumerate((((-16,14,10),-3),((-10,-34,-16),7))):
        m.G(f'q{s}','b',(x0,2,0),rot)
        for j,w in enumerate(prof[:9-3*s]):
            top=9-3*s-1-j
            def pp(f,X,Y,w_,h_,j=j,top=top,s=s):
                k=hs(X//2,j,s); 
                if top==0 and k<.4 and Y==0: return None
                if top==0 or (top==1 and k<.5) : return lit((255,140,50)) if k>.55 and top==0 else PA[0]
                if top<3 and k<.6: return PA[1]
                if X in(2,w_-3): return (172,120,52)
                return cl(PA,3+(k>.8)-(X in(0,w_-1))*1.4) if (X*3+j*5)%11 else PA[1]
            m.C(f'q{s}{j}',f'q{s}',(x0-w,2+j*2.4,.5*math.sin(j*.9)-.5),(2*w,3,1),pp,.01*(j%2))
    m.G('rd','b',(9,2,-9),(0,38,-12)); cyl(m,'rd','rd',(9,3,-9),18,2,lambda f,X,Y,w,h: lit((255,120,40)) if X>w-3 and (X+Y)%2 else ramp('1c1210 382420 5c4030')[min(2,(X+Y)%3)] if X>w-8 else cl(ramp('5c3a20 7c5434 a07448'),1+(f=='up')))
    for i in range(9):
        a=i*2.4; r=7+i; g=f'fl{i}'; y=8+i*2.6; m.G(g,'b',(r*math.sin(a),y,r*math.cos(a)),(20*i,30*i,0)); m.C(g,g,(r*math.sin(a)-1,y,r*math.cos(a)-1),(2+i%2,1,2),lambda f,X,Y,w,h,i=i: lit((255,150,60)) if i%3==0 else A[2+i%3],0)
    m.anim=dict(idle=dict(length=4,tracks={f'fl{i}':{P:loop(lambda u,i=i:(2*math.sin(u+i),1.6*math.sin(u*2+i),2*math.cos(u+i))),R:loop(lambda u,i=i:(30*math.sin(u+i),40*math.sin(u),0))} for i in range(9)})); m.save(OUT)
if __name__=='__main__':
    K=sys.argv[2:]
    for k in K or ARTS: 
        if k!='ash': [build(k,t) for t in(100,60,10)]
    if not K or 'ash' in K: ash()
