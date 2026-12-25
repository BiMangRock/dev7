"""여명 교단: 교주(priest)와 얼굴 없는 빛의 거신(titan). 실행: python3 dawn.py <결과 폴더>
좌표는 boxkit과 같다. 픽셀이 두 배 촘촘하다 (게임에서는 교주 0.5배, 거신 1배로 그린다).
priest_calm은 눈 감은 가면, priest_open은 눈 뜬 가면, priest_crack은 금이 가 빛이 새는 가면 (텍스처만 다르다)."""
import sys,os,math
from boxkit import *
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'; os.makedirs(OUT,exist_ok=True); R='rotation';P='position';S='scale'
sn=math.sin; cs=math.cos; TAU=2*math.pi; rad=math.radians
WH=ramp('6f6a8c a39cb8 d3cbd8 f1ebe8 fffaf0 ffffff'); GO=ramp('6a3a0c a8661a dc9a2a f8c64c ffe88c fffbd8')
HAIR=ramp('9c7850 c8a878 e8d0a0 f8ecc8 fffbe8'); SKIN_=ramp('b08a7c d8b4a0 f4dccb fff0e4')
DAWN=ramp('fffaf0 fff2dc ffe2b8 ffc894 fca684 ec8088 c86894'); LIGHT=ramp('fffdf6 fff6dc ffeab4 ffd97c f8c048 e8a028'); GLOW=ramp('d8a868 efc888 fae0b0 fff2d4 fffdf4')
FEA=ramp('d8a04c ffcf74 ffe6a4 fff6d8 ffffff'); ROSE=rgb('#d88880'); INK=rgb('#7a4a1c'); 
wv=lambda L,fn,n=8:[[round(q*L/n,3)]+[round(c,2) for c in fn(TAU*q/n)] for q in range(n+1)]
Z=(0,0,0)
SUN=["...g...",".g.g.g.","..ggg..","gggYggg","..ggg..",".g.g.g.","...g..."]
MASK=dict(
 calm=["cccccccccccccc","cccccccccccccc","ccccccggcccccc","ccccggYYggcccc","ccccccggcccccc","cccccccccccccc","ckcccccccccckc"[:14],"cckcckcckcckcc","ccckkcccckkccc","cccccccccccccc","cccgccsscccgcc"[:14],"cccgccsscccgcc"[:14],"ccccccccccccgc".replace("g","c"),"cccccmmmmccccc","cccccccccccccc"],
 open=["cccccccccccccc","cccccccccccccc","ccccccYYcccccc","ccccYYYYYYcccc","ccccccYYcccccc","cccccccccccccc","cckkkccccckkkc"[:14],"ccYYYYccYYYYcc","ccYWWYccYWWYcc","cccYYccccYYccc","cccgccsscccgcc"[:14],"cccgccsscccgcc"[:14],"cccccccccccccc","cccccmmmmccccc","cccccccccccccc"],
 crack=["ccccccccYccccc","cccccccYWccccc","ccccccggYccccc","ccccggYYYYcccc","ccccccggcYcccc","ccccccccccYYcc","ckcccccccYcYck","cckcckcckYcYcc","ccckkcccckYccc","ccccccccccYccc","cccgccsscYWYcc","ccYgccssYYcYcc","cYccccccYccccc","ccYccmmmmYcccc","ccccccccYccccc"])
def trim(p,cut):
    '''끝이 뾰족한 판: 오려 낸 자리의 옆면과 밑면을 그리지 않는다'''
    return lambda f,x,y,w,h: None if f=='down' or f in('east','west') and y>h-1-cut else p(f,x,y,w,h)
def feather(m,k,L,W,rp,soft=0):
    """빛의 깃털 한 장: 뿌리는 희고 끝으로 갈수록 금빛, 가운데 깃대"""
    def p(f,x,y,w,h):
        if f in('up','down','east','west'): return None
        c=(w-1)/2; d=abs(x-c); t=y/(h-1); half=w/2*(min(1,.62+t*.9) if t<.72 else math.sqrt(max(0,1-((t-.72)/.29)**2)))
        if d>half-.01: return None
        if d>1 and (y*3+int(x))%17==0 and t>.35: return None
        i=3.9-2.1*max(0,t-.35)/.65-(.9 if d>half-1.2 else 0)+(.8 if d<.6 else 0)+m.n(.16)*.4
        return lit(cl(rp,round(i)))
    return p
def build(v):
    titan=v=='titan'; m=Model('titan' if titan else 'priest',512 if titan else 256,512,seed=11); G=m.G; C=m.C; GR=LIGHT if titan else DAWN; TOT=52
    m.name='titan' if titan else 'priest_'+v
    if titan:
        def C(name,g,org,size,paint,infl=0,share=None):
            """거신: 온몸이 빛이다. 금색 장식만 형태를 남긴다"""
            def q(f,x,y,w,h):
                c=paint(f,x,y,w,h)
                if c is None or len(c)==4: return c
                if c[0]-c[2]>70: return lit(c)
                return lit(cl(GLOW,round((c[0]*.3+c[1]*.59+c[2]*.11)/255*4.3)))
            m.C(name,g,org,size,q,infl,share)
    ring=lambda r,a,y,q=.82:(-r*sn(rad(a)),y,-r*q*cs(rad(a)))
    gold=lambda b=2.8:(lambda f,x,y,w,h: cl(GO,round(b+SH[f]*.6+(.9 if y==0 else 0)-(.8 if y==h-1 and h>1 else 0)+m.n(.12)*.5)))
    white=lambda b=3.6,k=5:(lambda f,x,y,w,h: cl(WH,round(b+SH[f]*.7+(.5 if (x+OFF[f])%k==1 else -.7 if (x+OFF[f])%k==k-1 else 0)-(.6 if y>h-2 and h>4 else 0))))
    G('root',None,Z); G('fig','root',(0,0,0)); W=58
    G('body','fig',(0,W,0)); G('robe','fig',(0,W,0))
    # ---- 속 예복: 위는 희고 아래로 갈수록 새벽빛 (대천사는 보랏빛)
    segs=((8,18),(11,17),(14,17)); y0=[0,18,35]
    def dawnp(j,odd):
        def p(f,x,y,w,h):
            if f in('up','down'): return cl(WH,2)
            t=(y0[j]+y)/TOT; last=j==2
            if last:
                cut=abs(x-(w-1)/2)*.55
                if y>h-1-cut: return None
                if y>h-2-cut: return cl(GO,3.4)
            q=max(0,(t-.25)/.75)*6+((x+y)%2)*.5+(.9 if x in(0,w-1) else 0)+(f=='south')*.8-(.6 if x in(w//2,w//2-1) else 0)
            c=cl(GR,q); 
            if last and y in(4,5) and (x+y+odd)%4==0: return lit(GO[4])
            return lit(c) if t>.8 else c
        return p
    for i in range(10):
        a=36*i+18; at=ring(5.2,a,W+1); par='robe'; x,y,z=at
        for j,(w,l) in enumerate(segs):
            n=f'sk{i}_{j}'; G(n,par,(x,y,z),(9,a,0) if j==0 else (3+j*2,0,0)); C(n,n,(x-w/2,y-l,z-.5),(w,l,1),trim(dawnp(j,i%2),4) if j==2 else dawnp(j,i%2),0,share=f'sk{j}{i%2}'); par=n; y-=l
    # ---- 겉 예복: 앞이 트인 흰 옷자락에 금색 테두리와 해 무늬, 뒤는 길게 끌린다
    def coatp(j,w0,back):
        def p(f,x,y,w,h):
            if f in('up','down'): return cl(WH,2.5)
            if j==2:
                cut=abs(x-(w-1)/2)*.8
                if y>h-1-cut: return None
                if y>h-3-cut: return cl(GO,3.6-(y>h-2-cut)*1)
            if x in(0,w-1): return cl(GO,3+(y%4==0))
            if j==2 and f!='south':
                a,b=x-(w-7)//2,y-3
                if 0<=a<7 and 0<=b<7 and SUN[b][a]!='.': return lit(GO[5]) if SUN[b][a]=='Y' else cl(GO,3)
            if j==1 and f!='south' and abs(x-(w-1)/2)<1 and y%5<3: return cl(GO,3)
            if f=='south': return cl(GR,2.4+(x%3==0))
            return cl(WH,round(3.9-(x%4==3)*.9+(x%4==1)*.4-(y/h)*.3))
        return p
    for i,a in enumerate(range(52,309,32)):
        back=abs(a-180)<50; at=ring(7,a,W+2); par='robe'; x,y,z=at
        for j,(w,l) in enumerate(((9,18),(13,18),(16,24 if back else 17))):
            n=f'ct{i}_{j}'; G(n,par,(x,y,z),(12,a,0) if j==0 else (4+(4 if back else 1)*j,0,0)); C(n,n,(x-w/2,y-l,z-.5),(w,l,1),trim(coatp(j,w,back),6) if j==2 else coatp(j,w,back),.05,share=f'ct{j}{back}'); par=n; y-=l
    # ---- 앞에 늘어진 금색 띠
    def stole(j):
        def p(f,x,y,w,h):
            if j==2 and y>h-1-abs(x-3.5)*1: return None
            if x in(0,w-1) or j==2 and y>h-3-abs(x-3.5)*1: return cl(GO,4)
            a,b=x,y-4
            if 0<=a-0<8 and 0<=b<7 and a<7 and SUN[b][min(6,a)]!='.' and f=='north': return lit(GO[5])
            return cl(GO,round(2.2+(x%2)*.5-(f=='south')*1+((x+y)%4==0)*.7))
        return p
    x,y,z=(0,W,-7.2); par='robe'
    for j,l in enumerate((17,17,14)): n=f'st{j}'; G(n,par,(x,y,z),(13,0,0) if j==0 else (4+j*2,0,0)); C(n,n,(-4,y-l,z-.5),(8,l,1),trim(stole(j),4) if j==2 else stole(j),.1); par=n; y-=l
    # ---- 몸통
    C('hips','robe',(-6.5,W-4,-5),(13,7,10),white(3.4)); C('waist','body',(-5.5,W,-4),(11,8,8),white(3.5,4)); C('belt','body',(-6,W+1,-4.5),(12,4,9),lambda f,x,y,w,h: cl(GO,round(2.8+SH[f]*.5+(x%3==1)*.8-(y==h-1))),.2)
    if titan: # 거신: 해가 새겨진 흰 갑옷
        C('chest','body',(-8,W+8,-5.5),(16,12,11),m.on(m.plate(WH,3.6,GO),'north',SUN,dict(g=GO[3],Y=lit(GO[5])),4,2)); C('fauld','body',(-7.5,W+4,-5.5),(15,5,11),m.plate(GO,2.7),.1)
    else: C('chest','body',(-7.5,W+8,-5),(15,11,10),white(3.7))
    C('buckle','body',(-3.5,W-1,-6),(7,7,1),lambda f,x,y,w,h: None if f in('north','south') and x in(0,w-1) and y in(0,h-1) else lit(GO[5]) if 2<=x<=4 and 2<=y<=4 else cl(GO,3+(y==0)-(y==h-1)))
    # ---- 어깨 망토 두 겹
    def cape(j):
        def p(f,x,y,w,h):
            if f in('up','down'): return cl(GO,3)
            if j==1 and y>h-1-(abs(x-(w-1)/2)*.6): return None
            if y>=h-2-(abs(x-(w-1)/2)*.6 if j else 0) and j: return lit(GO[4]) if y%2 else cl(GO,3)
            if x==0: return cl(GO,3)
            return cl(WH,round(4-(x%3==2)*.8+(j==0 and y<2)*.8-(f=='south')*1.2))
        return p
    for i in range(12):
        a=30*i+15; k=.5+.5*abs(sn(rad(a))); at=ring(4,a,W+19.5,.9); n=f'cp{i}'; l=round(7+4*k); G(n,'body',at,(60-4*k,a,0)); C(n,n,(at[0]-4,at[1]-l,at[2]-.5),(8,l,1),cape(0),.05,share=f'cp{l}')
        G(n+'b',n,(at[0],at[1]-l,at[2]),(-34-10*k,0,0)); C(n+'b',n+'b',(at[0]-4.5,at[1]-l-9,at[2]-.5),(9,9,1),trim(cape(1),3),.05,share='cpb')
    C('collar','body',(-4.5,W+18,-4.5),(9,3,9),gold(3),.2); C('gem','body',(-2,W+15,-8),(4,4,2),m.gem(GO),.1)
    # ---- 머리: 눈을 감은 하얀 가면
    HY=W+21; G('head','body',(0,HY,0)); face=['c'*14]*15 if titan else MASK[v]; assert all(len(r)==14 for r in face) and len(face)==15,[len(r) for r in face]
    pal=dict(g=cl(GO,3),k=INK,s=WH[2],m=ROSE,Y=lit(GO[4]),W=lit(GO[5]),)
    def mask(f,x,y,w,h):
        if titan: return lit(cl(GLOW,round(4.4-(math.hypot((x-6.5)/7,(y-7)/8)**2)*1.3))) if f=='north' else lit(GLOW[2]) # 얼굴이 없다: 매끈한 빛뿐
        if f=='north':
            k=face[y][x]
            if k!='c': return pal[k]
            return lit(rgb('#fff6ea') if 0<x<w-1 and 1<y<h-1 else WH[3])
        return cl(WH,3.6+SH[f]*.6)
    C('mask','head',(-7,HY,-7),(14,15,13),mask); C('chin','head',(-4,HY-1,-6.5),(8,2,6),white(3)); titan or C('nose','head',(-1,HY+4,-8),(2,4,1),lambda f,x,y,w,h: cl(WH,4.4 if f=='north' else 2.6))
    # 베일
    vp=lambda f,x,y,w,h: cl(GO,3.4+(x%3==0)) if f=='north' else cl(WH,round(4+SH[f]*.6-((x+OFF[f])%4==3)*.8))
    C('veil_t','head',(-8,HY+13,-8),(16,3,16),vp,.2); 
    for s in(-1,1): C(f'veil_s{s+1}','head',(6.6 if s>0 else -8.6,HY-1,-7),(2,15,15),vp,.1)
    C('veil_b','head',(-8,HY-1,6),(16,15,2),white(3.8,4),.1)
    x,y,z=0,HY+3,8; par='head'
    def veil(j): return lambda f,x,y,w,h: None if j==2 and y>h-1-abs(x-(w-1)/2)*.8 else cl(GO,3.6) if x in(0,w-1) or j==2 and y>h-3-abs(x-(w-1)/2)*.8 else cl(WH,round(4.2-(x%4==3)*1-(f=='north')*1))
    for j,(w,l) in enumerate(((16,14),(18,14),(18,16))): n=f'vl{j}'; G(n,par,(0,y,z),(8,0,0) if j==0 else Z); C(n,n,(-w/2,y-l,z-.5),(w,l,1),trim(veil(j),7) if j==2 else veil(j)); par=n; y-=l
    # 뾰족한 관
    MIT=lambda f,x,y,w,h: None
    def mitre(f,x,y,w,h):
        c=(w-1)/2; half=w/2*math.sqrt(max(0,min(1,(y+1.2)/(h*.8))))
        if f in('east','west','up','down'): return None
        if abs(x-c)>half: return None
        if abs(x-c)>half-1.2 or y>h-3: return cl(GO,3.6-(f=='south')*.8)
        a,b=x-(w-7)//2,y-6
        if f=='north' and 0<=a<7 and 0<=b<7 and SUN[b][a]!='.': return lit(GO[5]) if SUN[b][a]=='Y' else cl(GO,3)
        return lit(rgb('#fff4e6')) if f=='north' else cl(WH,3)
    for i in range(12 if titan else 0):
        a=30*i; at=ring(7.6,a,HY+15,1); l=(15,9)[i%2]+(5 if i==0 else 0); G(f'cr{i}','head',at,(-22,a,0)); C(f'cr{i}',f'cr{i}',(at[0]-1.5,at[1],at[2]-.5),(3,l,1),lambda f,x,y,w,h: None if y<2 and x!=1 else lit(GO[5]) if x==1 else lit(GO[4]),share=f'cr{l}')
    for q,(z,t) in enumerate(() if titan else ((-7.6,-8),(4,12))): G(f'mt{q}','head',(0,HY+15,z),(t,0,0)); C(f'mt{q}',f'mt{q}',(-7.5,HY+15,z),(15,17,0),mitre,.1,share='mitre')
    if not titan: C('cap','head',(-5.5,HY+15,-6),(11,9,9),white(3.4,4)); C('cap2','head',(-3.5,HY+23,-4),(7,4,6),white(3.6,4))
    # 옆머리: 가면 옆으로 흐르는 연한 금발
    for s in(-1,1):
        for q,(dx,dz,ls) in enumerate(((6.4,-8,(11,10,9)),(8.4,-5.5,(10,9,7)))):
            x,y,z=s*dx,HY+11,dz; par='head'
            for j,l in enumerate(ls):
                n=f'lk{"r" if s>0 else "l"}{q}_{j}'; G(n,par,(x,y,z)); w=3; C(n,n,(x-1.5,y-l,z-1),(3,l,2),lambda f,i,k,w,h,j=j: None if j==2 and k>h-1-(i!=1)*3 else cl(HAIR,round(3+(i==1)*.8-(i==2)*.9+SH[f]*.5-(k%7==5)*.7)),.05 if j else .15,share=f'lk{l}{j}'); par=n; y-=l
    # ---- 후광: 서로 반대로 도는 해 고리 두 겹
    hz=12; hy=HY+9; G('halo','head',(0,hy,hz)); G('halo1','halo',(0,hy,hz)); G('halo2','halo',(0,hy,hz-2))
    N=60 if titan else 52
    def sunring(R0,R1,teeth,rp,inner=0):
        def p(f,x,y,w,h):
            if f not in('north','south'): return None
            a=x-(w-1)/2;b=y-(h-1)/2;d=math.hypot(a,b);t=math.atan2(a,b)/TAU*teeth%1; e=abs(t-.5)*2
            if R0<=d<=R1: return lit(cl(rp,3+(d>R1-1.2)*1+(d<R0+1)*1-((int(t*4))==0)*.8))
            if d>R1 and d<R1+(w/2-R1)*(1-e*1.25): return lit(cl(rp,4-(d-R1)/5))
            if inner and inner<d<R0 and e<.16: return lit(cl(rp,3))
            if inner and inner-1.2<d<=inner: return lit(cl(rp,4))
            return None
        return p
    C('halo1','halo1',(-N/2,hy-N/2,hz),(N,N,0),sunring(N*.36,N*.36+3,16,GO,N*.3)); n2=40; C('halo2','halo2',(-n2/2,hy-n2/2,hz-2),(n2,n2,0),sunring(12,13.6,8,FEA,0))
    for i in range(8):
        a=45*i; r=N*.36+1.5; at=(r*sn(rad(a)),hy+r*cs(rad(a)),hz); n=f'ray{i}'; G(n,'halo1',at,(0,0,-a)); l=(16 if i%2==0 else 10)+(8 if titan else 0)
        C(n,n,(at[0]-1.5,at[1]-2,hz-1),(3,l,2),lambda f,x,y,w,h: None if y<2 and x!=1 and f in('north','south') else lit(GO[5]) if x==1 and y>2 else cl(GO,3+SH[f]*.4),share=f'ray{l}'); C(n+'d',n,(at[0]-2.5,at[1]-2.5,hz-1.5),(5,5,3),lambda f,x,y,w,h: lit(GO[5]) if 0<x<w-1 and 0<y<h-1 and f in('north','south') else cl(GO,3+SH[f]*.5),0,share='rayd')
    # ---- 팔: 넓은 소매, 늘어진 소맷자락, 흰 장갑
    for s,n in((1,'right'),(-1,'left')):
        x=s*9.5; AY=W+17; G(n+'_arm','body',(x,AY,0),(0,0,s*8)); C(n+'_sh',n+'_arm',(x-4,AY-5,-4),(8,7,8),white(3.8,4),.2); C(n+'_up',n+'_arm',(x-3,AY-14,-3),(6,10,6),white(3.6,3))
        if titan:
            for q in range(3): C(f'{n}_pd{q}',n+'_arm',(x-5+s*q,AY-1-q*3,-5+q*.5),(10-q,4,10-q),m.plate(GO if q%2 else WH,3.2,GO,False),.3)
        G(n+'_fore',n+'_arm',(x,AY-13.5,0)); C(n+'_fo',n+'_fore',(x-3.5,AY-20,-3.5),(7,8,7),white(3.8,3))
        def cuff(f,i,j,w,h):
            if f=='down': return cl(GR,3)
            if f=='up': return WH[4]
            if j>=h-2: return cl(GO,3.4+(i%3==0)*.8)
            return cl(WH,round(4.1-(i%4==3)*.9))
        C(n+'_cuff',n+'_fore',(x-5,AY-27,-5),(10,8,10),cuff)
        par=n+'_fore'; y=AY-26
        for j,l in enumerate((10,11)): q=f'{n}_dr{j}'; G(q,par,(x,y,4)); C(q,q,(x-4.5,y-l,3.5),(9,l,1),lambda f,i,k,w,h,j=j: None if j and k>h-1-abs(i-4) else cl(GO,3.6) if i in(0,w-1) or j and k>h-3-abs(i-4) else cl(GR,1+k/4+j*2) if f=='north' else cl(WH,4-(i%3==2)),share=f'dr{j}'); par=q; y-=l
        G(n+'_hand',n+'_fore',(x,AY-26,0)); gl=lambda f,i,j,w,h: cl(WH,round(4.4+SH[f]*.6-(i==w-1)*.6-(j==h-1)*.5)); C(n+'_hand',n+'_hand',(x-2,AY-32,-2.5),(4,6,5),gl); C(n+'_rg',n+'_hand',(x-2,AY-28,-2.5),(4,1,5),gold(3.4),.3)
        for i in range(3): G(f'{n}_fg{i}',n+'_hand',(x,AY-32,-1.5+i*1.6)); C(f'{n}_fg{i}',f'{n}_fg{i}',(x-1,AY-37,-2.5+i*1.6),(2,6,2),gl,-.15,share='fg')
        G(n+'_thumb',n+'_hand',(x,AY-29,-2.5),(28,0,0)); C(n+'_thumb',n+'_thumb',(x-1,AY-33,-3.5),(2,4,2),gl,0,share='th')
    # ---- 날개
    wings=[]
    def wing(pre,s,at,k,tilt,rp):
        ox,oy,oz=at; q=lambda x,y,z=0:(ox+s*x*k,oy+y*k,oz+z)
        pts=[(0,0),(15,17),(34,25)]; names=[pre,pre+'2',pre+'3']; par='body'; wings.append((pre,s))
        for n,pt in zip(names,pts): G(n,par,q(*pt),(0,-s*16,s*tilt) if n==pre else Z); par=n
        def fe(i,own,x,y,th,L,W,z,cover=0):
            L=round(L*k); W=max(5,round(W*k)); n=f'{pre}_{"c" if cover else "f"}{i}'; a=q(x,y,z); G(n,own,a,(0,0,s*th)); C(n,n,(a[0]-W/2,a[1]-L,a[2]),(W,L,0),feather(m,k,L,W,rp),0,share=f'fe{L}{W}')
        i=0
        for j in range(8): u=j/7; fe(i,names[2],34+3*(1-u),25+2*(1-u),132-70*u,48-12*u-(j==0)*8,9,.5+i*.14); i+=1
        for j in range(7): u=(j+.5)/7; fe(i,names[1],34-19*u,25-8*u,58-30*u,35-6*u,9,.5+i*.14); i+=1
        for j in range(5): u=(j+.5)/5; fe(i,names[0],15-15*u,17-17*u,26-22*u,28-8*u,9,.5+i*.14); i+=1
        for j in range(12):
            u=j/11; own=names[2] if u<.3 else names[1] if u<.65 else names[0]
            x,y=(36-6*u/.3,25) if u<.3 else (30-15*(u-.3)/.35,23.5-6*(u-.3)/.35) if u<.65 else (15-14*(u-.65)/.35,17-16*(u-.65)/.35)
            fe(j,own,x,y,118-108*u,19-5*u,8,-.6-j*.1,1)
        for n,a,b in((names[0],pts[0],pts[1]),(names[1],pts[1],pts[2])):
            L=math.hypot(b[0]-a[0],b[1]-a[1])*k; th=math.degrees(math.atan2(b[0]-a[0],b[1]-a[1])); g=n+'_b'; o=q(*a); G(g,n,o,(0,0,-s*th)); L=round(L)+1; C(g,g,(o[0]-1.5,o[1]-1,o[2]-2.2),(3,L,3),gold(3.2),.1,share=f'wb{L}')
        o=q(*pts[1]); C(pre+'_j',names[1],(o[0]-2.5,o[1]-2.5,o[2]-3),(5,5,4),lambda f,x,y,w,h: lit(GO[5]) if f=='north' and 1<=x<=3 and 1<=y<=3 else cl(GO,3+SH[f]*.5),share='wj')
    for s in(1,-1):
        c='r' if s>0 else 'l'
        if titan: wing('wa'+c,s,(s*4,W+16,8),1.3,10,FEA); wing('wb'+c,s,(s*5,W+11,9.5),1.1,-34,FEA); wing('wc'+c,s,(s*4,W+6,11),.95,-74,FEA)
        else: wing('wa'+c,s,(s*4,W+14,8),1,0,FEA)
    # ---- 떠 있는 지팡이 (거신은 들지 않는다)
    if not titan:
        sx,sy,sz=22,52,-8; G('staff','fig',(sx,sy,sz)); C('sh','staff',(sx-1,sy-42,sz-1),(2,72,2),lambda f,x,y,w,h: cl(GO,round(3+SH[f]*.5+(y%12==0)*1-(y%12==1))) if y%24<8 or y>h-5 else cl(WH,round(3.8+SH[f]*.6)),.2); C('tip','staff',(sx-1.5,sy-46,sz-1.5),(3,5,3),gold(3))
        ty=sy+42; C('orb','staff',(sx-3,ty-3,sz-3),(6,6,6),m.gem(GO+[GO[5]])); C('neck','staff',(sx-2,ty-13,sz-2),(4,3,4),gold(3.2),.2)
        C('sr','staff',(sx-12,ty-12,sz),(24,24,0),sunring(7.4,9,8,GO,0))
        for s in(-1,1): G(f'sw{s+1}','staff',(sx+s*2,ty-10,sz),(0,0,s*58)); C(f'sw{s+1}',f'sw{s+1}',(sx+s*2-3,ty-24,sz),(6,14,0),feather(m,1,14,6,FEA),0,share='sw')
    motion(m,titan,wings); m.save(OUT); return m
def motion(m,titan,wings):
    names={g['name'] for g in m.groups}
    def spread(L,fold=0,flap=1,wrap=0,k=1):
        """날개. fold 0=활짝 1=접음, wrap=몸을 감쌈, k=한 바퀴 동안 날갯짓 횟수"""
        t={}
        for pre,s in wings:
            q='abc'.index(pre[1]); o=q*.7; F=fold*(1,.8,.5)[q]
            t[pre]={R:wv(L,lambda u:(0,s*(flap*7*sn(k*u-o)-F*26+wrap*(74+q*6)),s*(flap*6*sn(k*u-o)-F*40-wrap*(4,-22,-46)[q])),12)}
            t[pre+'2']={R:wv(L,lambda u:(0,s*(flap*4*sn(k*u-o-.7)+wrap*48),s*(flap*5*sn(k*u-o-.7)-F*34)),12)}
            t[pre+'3']={R:wv(L,lambda u:(0,s*(flap*5*sn(k*u-o-1.4)+wrap*34),s*(flap*7*sn(k*u-o-1.4)-F*30)),12)}
        return t
    def soft(L,a=1,k=1,flare=0,back=0):
        """옷자락, 베일, 머리카락, 소맷자락의 물결. flare=부풀기, back=뒤로 쓸림"""
        t={}
        for i in range(10):
            A=36*i+18; f=cs(rad(A)); 
            for j in range(3): t[f'sk{i}_{j}']={R:wv(L,lambda u:(a*(1+j*1.3)*sn(k*u-j*.9-i*.63)+flare*(1.4-.3*j)-back*f*(1 if j==0 else .5),0,a*(.5+j*.5)*sn(k*u-j*.9+i)))}
        for i,A in enumerate(range(52,309,32)):
            f=cs(rad(A))
            for j in range(3): t[f'ct{i}_{j}']={R:wv(L,lambda u:(a*(1+j*1.8)*sn(k*u-j-i*.7)+flare*(1.8-.3*j)-back*f*(1.2 if j==0 else .7),0,a*(.6+j*.7)*sn(k*u-j+i)))}
        for j in range(3): t[f'st{j}']={R:wv(L,lambda u:(a*(1+j)*sn(k*u-j)+flare*(1.2-.2*j)-back*(1 if j==0 else .5),0,a*j*sn(k*u-j)))}; t[f'vl{j}']={R:wv(L,lambda u:(a*(-1-j*2)*sn(k*u-j*.9)-back*.6-flare*.6,0,a*(1+j)*sn(k*u-j)))}
        for c,s in(('r',1),('l',-1)):
            for q in(0,1):
                for j in range(3): t[f'lk{c}{q}_{j}']={R:wv(L,lambda u:(a*(1+j*2)*sn(k*u-j*.9-q)-back*.5,0,s*flare*.6+a*(1+j*1.5)*sn(k*u-j*.9+q)))}
        for n in('right','left'):
            for j in(0,1): t[f'{n}_dr{j}']={R:wv(L,lambda u:(-6-a*(3+j*3)*sn(k*u-j)-back*.5,0,0))}
        t['halo']={R:wv(L,lambda u:(2*sn(k*u),0,0))}; t['halo1']={R:[[0,0,0,0],[L,0,0,45]]}; t['halo2']={R:[[0,0,0,0],[L,0,0,-45]]}
        t['staff']={P:wv(L,lambda u:(0,1.6*sn(k*u+1),0)),R:wv(L,lambda u:(2*sn(k*u),0,2*sn(k*u+1)-3))}
        return t
    def anim(name,L,*tr):
        t={}
        for q in tr:
            for b,c in q.items():
                if titan and b=='staff': continue
                assert b in names,b; t[b]={**t.get(b,{}),**c}
        m.anim[name]=dict(length=L,tracks=t)
    def sway(L,amp=1,**b):
        """자세 하나를 숨 쉬듯 되풀이한다"""
        t={}
        for i,(k,q) in enumerate(b.items()): t[k]={R:wv(L,lambda u:tuple(c+amp*(2 if 'arm' in k or 'fore' in k else 1.2)*sn(u+i*.8+j*1.3) for j,c in enumerate(q)))}
        return t
    def keys(T,**b): return {k:{R:[[t,*q] for t,q in zip(T,vs)]} for k,vs in b.items()}
    lift=lambda L,y,a=1:{'fig':{P:wv(L,lambda u:(0,y+a*sn(u),0))}}
    curl=lambda x,L:{f'{s}_fg{i}':{R:[[0,x+i*4,0,0],[L,x+i*4,0,0]]} for s in('right','left') for i in range(3)}
    st=lambda T,P_,R_:{'staff':{P:[[t,*q] for t,q in zip(T,P_)],R:[[t,*q] for t,q in zip(T,R_)]}}
    L=4
    calm=dict(body=(-2,0,0),head=(-3,0,0),right_arm=(20,0,20),left_arm=(20,0,-20),right_fore=(46,0,-6),left_fore=(46,0,6),right_hand=(18,0,0),left_hand=(18,0,0))
    anim('idle',L,soft(L),spread(L,.12),sway(L,**calm),lift(L,3,2),curl(10,L))
    anim('glide',2.4,soft(2.4,1.6,1,0,16),spread(2.4,.3,1.3),sway(2.4,1,**{**calm,'body':(-12,0,0),'head':(8,0,0),'right_arm':(-14,0,26),'left_arm':(-14,0,-26),'right_fore':(24,0,0),'left_fore':(24,0,0)}),lift(2.4,4,1.4),curl(6,2.4))
    # 심판: 손을 모았다가 하늘로 높이 든다. 지팡이가 머리 위로 떠오른다
    T=(0,.35,.75,1.1)
    up=dict(body=(6,0,0),head=(20,0,0),right_arm=(162,0,26),left_arm=(56,0,-46),right_fore=(8,0,0),left_fore=(24,0,0),right_hand=(0,0,0),left_hand=(-20,0,0))
    anim('judge',1.1,soft(1.1,1.6,1,3),spread(1.1,.05,1.2),keys(T,body=[(-2,0,0),(-14,-8,0),(9,4,0),up['body']],head=[(-3,0,0),(-14,0,0),(24,0,0),up['head']],right_arm=[(20,0,20),(34,0,-8),(172,0,16),up['right_arm']],left_arm=[(20,0,-20),(34,0,8),(58,0,-50),up['left_arm']],right_fore=[(46,0,-6),(84,0,-20),(2,0,0),up['right_fore']],left_fore=[(46,0,6),(84,0,20),(18,0,0),up['left_fore']],right_hand=[(18,0,0),(10,0,0),Z,Z],left_hand=[(18,0,0),(10,0,0),(-20,0,0),(-20,0,0)]),st(T,[(0,0,0),(-4,-8,0),(-6,26,2),(-7,24,2)],[(0,0,-3),(0,0,6),(-4,0,0),Z]),{'fig':{P:[[0,0,3,0],[.35,0,-1,0],[.75,0,10,0],[1.1,0,8,0]]}})
    stv=lambda L,x,y,z=0,rz=0,rx=0:{'staff':{P:wv(L,lambda u:(x,y+1.6*sn(u),z)),R:wv(L,lambda u:(rx+2*sn(u),0,rz))}}
    anim('judging',L,soft(L,1.5,1,3),spread(L,0,1.2),sway(L,**up),lift(L,8,1.5),stv(L,-7,24,2))
    # 빛의 창: 두 팔을 활짝 폈다가 (spears) 한 자루마다 앞으로 뻗는다 (fling)
    wide=dict(body=(3,0,0),head=(6,0,0),right_arm=(30,0,78),left_arm=(30,0,-78),right_fore=(16,0,0),left_fore=(16,0,0),right_hand=(-26,0,0),left_hand=(-26,0,0))
    anim('spears',2.8,soft(2.8,1.5,1,3),spread(2.8,0,1),sway(2.8,**wide),lift(2.8,7,1.2),curl(4,2.8))
    T=(0,.14,.28,.42,.56,.7,.84); A=(50,0,60); B=(96,0,4); C_=(24,0,44)
    anim('fling',.84,soft(.84,1.6,1,2),spread(.84,.04,.8),keys(T,body=[(2,16,0),(-4,-6,0),(0,-18,0),(2,-16,0),(-4,6,0),(0,18,0),(2,16,0)],head=[(2,-14,0),(-2,4,0),(0,16,0),(2,14,0),(-2,-4,0),(0,-16,0),(2,-14,0)],right_arm=[A,B,(80,0,16),C_,(24,0,54),(36,0,58),A],left_arm=[(24,0,-44),(24,0,-54),(36,0,-58),(50,0,-60),(96,0,-4),(80,0,-16),(24,0,-44)],right_fore=[(50,0,0),(4,0,0),(8,0,0),(30,0,0),(40,0,0),(50,0,0),(50,0,0)],left_fore=[(30,0,0),(40,0,0),(50,0,0),(50,0,0),(4,0,0),(8,0,0),(30,0,0)]),lift(.84,7,.6))
    # 성가: 지휘하듯 두 손을 천천히 젓는다
    anim('chant',3.2,soft(3.2,1.4),spread(3.2,.08,1),{'body':{R:wv(3.2,lambda u:(2,5*sn(u),2*sn(u)))},'head':{R:wv(3.2,lambda u:(6+3*sn(2*u),8*sn(u),0))},'right_arm':{R:wv(3.2,lambda u:(66+20*sn(2*u),0,24+16*sn(u)))},'left_arm':{R:wv(3.2,lambda u:(66+20*sn(2*u),0,-24+16*sn(u)))},'right_fore':{R:wv(3.2,lambda u:(40+16*sn(2*u-.8),0,0))},'left_fore':{R:wv(3.2,lambda u:(40+16*sn(2*u-.8),0,0))},'right_hand':{R:wv(3.2,lambda u:(20*sn(2*u-1.5),0,0))},'left_hand':{R:wv(3.2,lambda u:(20*sn(2*u-1.5),0,0))}},lift(3.2,5,2))
    # 저울: 두 손바닥을 양옆으로 들어 올려 무게를 단다
    anim('weigh',3,soft(3,1),spread(3,0,.8),{'body':{R:wv(3,lambda u:(4,0,5*sn(u)))},'head':{R:wv(3,lambda u:(4,0,-7*sn(u)))},'right_arm':{R:wv(3,lambda u:(34,0,66+16*sn(u)))},'left_arm':{R:wv(3,lambda u:(34,0,-66+16*sn(u)))},'right_fore':{R:wv(3,lambda u:(50,0,-10))},'left_fore':{R:wv(3,lambda u:(50,0,10))},'right_hand':{R:wv(3,lambda u:(40,0,0))},'left_hand':{R:wv(3,lambda u:(40,0,0))}},lift(3,6,1),stv(3,0,8,8))
    # 기도: 무릎을 꿇듯 낮아져 두 손을 모은다
    pr=dict(body=(-8,0,0),head=(-12,0,0),right_arm=(56,-26,0),left_arm=(56,26,0),right_fore=(74,0,-26),left_fore=(74,0,26),right_hand=(6,0,8),left_hand=(6,0,-8))
    anim('pray',L,soft(L,.9,1,4),spread(L,.3,.6),sway(L,.5,**pr),lift(L,-4,.8),stv(L,-2,4,-10))
    # 축복: 한 손을 가슴에 얹었다가 앞으로 내민다
    bl=dict(body=(-6,-16,0),head=(0,14,0),right_arm=(92,0,6),left_arm=(30,20,0),right_fore=(8,0,0),left_fore=(98,0,34),right_hand=(-30,0,0),left_hand=(0,0,0)); T=(0,.4,.75,1.1)
    anim('bless',1.1,soft(1.1,1.4),spread(1.1,.08,1),keys(T,body=[(-2,0,0),(2,18,0),(-8,-20,0),bl['body']],head=[(-3,0,0),(-8,-10,0),(2,16,0),bl['head']],right_arm=[(20,0,20),(40,-24,10),(98,0,4),bl['right_arm']],left_arm=[(20,0,-20),(30,20,0),(30,20,0),bl['left_arm']],right_fore=[(46,0,-6),(110,0,-30),(0,0,0),bl['right_fore']],left_fore=[(46,0,6),(98,0,34),(98,0,34),bl['left_fore']],right_hand=[(18,0,0),(20,0,0),(-34,0,0),bl['right_hand']]),lift(1.1,3,0))
    anim('blessing',L,soft(L,1.3),spread(L,.05,1),sway(L,.7,**bl),lift(L,3,2))
    # 창세의 빛: 높이 떠서 온몸을 편다
    anim('genesis',L,soft(L,2.2,1,12),spread(L,-.12,1.2),sway(L,.8,body=(10,0,0),head=(26,0,0),right_arm=(20,0,104),left_arm=(20,0,-104),right_fore=(12,0,0),left_fore=(12,0,0),right_hand=(-20,0,0),left_hand=(-20,0,0)),lift(L,4,3),stv(L,-22,50,14),curl(0,L))
    # 지침: 힘이 빠져 내려앉고 날개가 처진다
    anim('tired',3,soft(3,.7,1,7),spread(3,.95,.5),{'body':{R:wv(3,lambda u:(-24+3*sn(u),0,3))},'head':{R:wv(3,lambda u:(-20+4*sn(u-.6),0,-5))},'right_arm':{R:wv(3,lambda u:(34,0,8))},'left_arm':{R:wv(3,lambda u:(26,0,-6))},'right_fore':{R:wv(3,lambda u:(16,0,0))},'left_fore':{R:wv(3,lambda u:(40,0,20))}},lift(3,-9,1),stv(3,4,-14,-8,-24,-8))
    T=(0,.1,.28,.6); anim('hurt',.6,soft(.6,2,1,4),spread(.6,.4,.6),keys(T,body=[Z,(18,8,4),(8,4,2),(-2,0,0)],head=[Z,(22,-8,0),(6,-4,0),(-3,0,0)],right_arm=[(20,0,20),(10,0,66),(30,0,40),(20,0,20)],left_arm=[(20,0,-20),(10,0,-66),(30,0,-40),(20,0,-20)],right_fore=[(46,0,0),(20,0,0),(40,0,0),(46,0,-6)],left_fore=[(46,0,0),(20,0,0),(40,0,0),(46,0,6)]),lift(.6,2,1))
    # 오만의 무게: 손바닥을 아래로 천천히 내리누른다
    pd=dict(body=(-5,-8,0),head=(-10,6,0),right_arm=(66,0,10),left_arm=(24,0,-24),right_fore=(16,0,0),left_fore=(40,0,8),right_hand=(76,0,0),left_hand=(10,0,0))
    T=(0,.5,1.1,1.6); anim('press',1.6,soft(1.6,1),spread(1.6,.05,.8),keys(T,body=[(-2,0,0),(5,8,0),(-6,-10,0),pd['body']],head=[(-3,0,0),(6,-4,0),(-12,8,0),pd['head']],right_arm=[(20,0,20),(128,0,16),(62,0,8),pd['right_arm']],left_arm=[(20,0,-20),(22,0,-28),(24,0,-24),pd['left_arm']],right_fore=[(46,0,-6),(34,0,0),(12,0,0),pd['right_fore']],left_fore=[(46,0,6),(40,0,8),(40,0,8),pd['left_fore']],right_hand=[(18,0,0),(40,0,0),(80,0,0),pd['right_hand']]),lift(1.6,5,0)); anim('pressing',L,soft(L,1),spread(L,.05,.8),sway(L,.8,**pd),lift(L,5,1.5))
    # 불사의 파기: 한 손가락으로 죄인을 가리킨다
    pt=dict(body=(-3,-22,0),head=(-4,20,0),right_arm=(92,0,2),left_arm=(16,0,-30),right_fore=(2,0,0),left_fore=(30,0,0),right_hand=Z,left_hand=(10,0,0)); one={**{f'right_fg{i}':{R:[[0,0 if i==1 else 84,0,0],[9,0 if i==1 else 84,0,0]]} for i in range(3)}}
    T=(0,.45,.75,1); anim('point',1,soft(1,1.4),spread(1,.02,.9),keys(T,body=[(-2,0,0),(2,14,0),(-4,-26,0),pt['body']],head=[(-3,0,0),(0,-10,0),(-5,22,0),pt['head']],right_arm=[(20,0,20),(70,0,60),(96,0,0),pt['right_arm']],left_arm=[(20,0,-20),(16,0,-30),(16,0,-30),pt['left_arm']],right_fore=[(46,0,-6),(70,0,0),(0,0,0),pt['right_fore']],left_fore=[(46,0,6),(30,0,0),(30,0,0),pt['left_fore']]),one,lift(1,4,0)); anim('pointing',L,soft(L,1.1),spread(L,.02,.9),sway(L,.6,**pt),one,lift(L,4,1.5))
    # 가면을 벗는다: 두 손을 얼굴로 가져가 천천히 양옆으로 연다
    T=(0,.9,1.5,2.4); anim('unmask',2.4,soft(2.4,1,1,5),spread(2.4,.2,.6),keys(T,body=[(10,0,0),(-6,0,0),(-6,0,0),(12,0,0)],head=[(34,0,0),(-10,0,0),(-10,0,0),(28,0,0)],right_arm=[(14,0,34),(112,-30,0),(112,-28,0),(40,0,88)],left_arm=[(14,0,-34),(112,30,0),(112,28,0),(40,0,-88)],right_fore=[(30,0,0),(62,0,-20),(62,0,-20),(12,0,0)],left_fore=[(30,0,0),(62,0,20),(62,0,20),(12,0,0)]),lift(2.4,2,0))
    # 쓰러짐: 하늘을 우러르며 무릎 꿇는다
    anim('fallen',3,soft(3,.6,1,8),spread(3,.7,.3),sway(3,.8,body=(10,0,0),head=(34,0,0),right_arm=(14,0,34),left_arm=(14,0,-34),right_fore=(30,0,0),left_fore=(30,0,0),right_hand=(30,0,0),left_hand=(30,0,0)),lift(3,-11,.6),stv(3,6,-20,-6,-40,-10))
    if titan:
        anim('cocoon',3,soft(3,.6),spread(3,0,.3,1),sway(3,.6,**pr),lift(3,4,1.5))
        # 여섯 날개를 몸 앞으로 모았다가 활짝 친다
        T=(0,.45,.62,.8,1.2); t={}
        for pre,s in wings:
            q='abc'.index(pre[1]); d=q*.04
            t[pre]={R:[[0,0,0,0],[.42+d,0,-s*34,s*14],[.6+d,0,s*52,-s*10],[.8+d,0,s*24,-s*6],[1.3,0,0,0]]}; t[pre+'2']={R:[[0,0,0,0],[.45+d,0,-s*18,s*8],[.64+d,0,s*26,0],[1.3,0,0,0]]}; t[pre+'3']={R:[[0,0,0,0],[.5+d,0,-s*20,s*8],[.7+d,0,s*34,0],[1.3,0,0,0]]}
        anim('beat',1.3,soft(1.3,2,1,5),spread(1.3),t,keys((0,.45,.62,.85,1.3),body=[(-2,0,0),(16,0,0),(-16,0,0),(-8,0,0),(-2,0,0)],head=[(-3,0,0),(6,0,0),(10,0,0),(2,0,0),(-3,0,0)],right_arm=[(20,0,20),(-20,0,64),(70,0,30),(50,0,30),(20,0,20)],left_arm=[(20,0,-20),(-20,0,-64),(70,0,-30),(50,0,-30),(20,0,-20)]),{'fig':{P:[[0,0,3,0],[.45,0,12,0],[.62,0,6,0],[1.3,0,3,0]]}})
if __name__=='__main__':
    for v in('calm','open','crack'): build(v); os.replace(f'{OUT}/priest_{v}.json',f'{OUT}/priest.json')
    build('titan')
