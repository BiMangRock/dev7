"""보스와 특수 좀비의 드롭템 모델: 망자의 왕관, 잭의 가면, 메두사의 눈, 꽃의 날개, 좀비 영혼 다섯, 보스 증표. 실행: python3 drops.py <결과 폴더>
모두 두 배 촘촘하다 (게임에서는 0.5배). 왕관의 원점은 머리 꼭대기, 가면의 원점은 목, 날개의 원점은 몸통의 허리다."""
import sys,os,math
from boxkit import *
from jack import RD,BU,PL,IV,GO,PORC,K,FIRE,FACES
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'; os.makedirs(OUT,exist_ok=True); R='rotation';P='position';S='scale'
sn=math.sin; cs=math.cos; TAU=2*math.pi; rad=math.radians
BN=ramp('4a4038 7d7663 a8a088 d2cdb8 ece8d6 ffffff'); SOUL=ramp('0c4a6c 1c86b4 38c4ec 7df0ff d8fcff ffffff'); ZB=ramp('1c2c18 2f4a28 45693a 5f8a4e 7fae66 a4cc88')
SNK=ramp('06281f 0c4030 14604a 1f8463 38ac80 7ad8a8'); LIME=ramp('2c5c08 5c9c14 96dc28 c8ff50 f0ffb0 ffffff'); PINK=ramp('7c1c54 b83c80 e86cac ff9ccc ffcce4 fff0f8'); MINT=ramp('1c5c44 2f9a6c 6cd4a0 b4f4cc eafff0'); LEAF=ramp('163c22 24582f 3a7c40 5ca452 8ccc70 c4eca0')
DARK=rgb('#140a1c')
wv=lambda L,fn,n=12:[[round(q*L/n,3)]+[round(v,2) for v in fn(TAU*q/n)] for q in range(n+1)]
shade=lambda m,rp,b=2.8:lambda f,x,y,w,h: cl(rp,round(b+SH[f]*.6+(.7 if y==0 and f not in('up','down') else 0)-(.8 if y==h-1 and h>2 and f not in('up','down') else 0)-(.6 if x==w-1 and w>2 else 0)+m.n(.14)*.6))
glowy=lambda rp,b=2.4:lambda f,x,y,w,h: lit(cl(rp,round(b+(1 if 0<x<w-1 and 0<y<h-1 else 0)+((x*3+y*5)%7==0)*.8)))

# ============================================================ 망자의 왕관
SKULL=["..bbbbbb..",".bbbbbbbb.","bbbbbbbbbb","bkkkbbkkkb","bkcCbbCckb","bkccbbcckb","bbkkbbkkbb","bbbbkkbbbb","bkbkbbkbkb","bkbkbbkbkb"]
def crown(lv):
    m=Model(f'crown_{lv}',256,128,seed=31); C=m.C; G=m.G; G('root',None,(0,0,0)); G('cr','root',(0,0,0)); tr={}
    # 금테: 아래위로 밝은 줄, 사이에 이빨 무늬
    def band(f,x,y,w,h):
        if f in('up','down'): return cl(GOLD if False else GO,1.6)
        if y in(0,h-1): return cl(GO,3+(x%5==1)-(y==h-1)*1.4)
        if x%4==1 and y in(2,3): return lit(SOUL[3]) if lv>=10 and y==2 else cl(BN,3.4 if y==2 else 2)
        return cl(GO,1.7+(x%4==3)*.6)
    for n,o,z in(('bn',(-10,-3,-10),(20,6,2)),('bs',(-10,-3,8),(20,6,2)),('be',(8,-3,-8),(2,6,16)),('bw',(-10,-3,-8),(2,6,16))): C(n,'cr',o,z,band)
    # 손가락뼈 가시
    k=0
    for s in range(4):
        for i in range(4 if s%2 else 5):
            u=-8+i*4 if s%2==0 else -6+i*4; at=((u,3,-9),(9,3,u),(u,3,9),(-9,3,u))[s]
            if s==0 and i in(1,2,3): continue
            g=f'fb{k}'; H=(7,10,8,11,7)[(i+s)%5]; out=((-7,0,0),(0,0,-7),(7,0,0),(0,0,7))[s]; G(g,'cr',at,out)
            C(g,g,(at[0]-1.5,3,at[2]-1.5),(3,H-3,3),lambda f,x,y,w,h: cl(BN,round((1.4 if y==h-1 else 3.4 if y==0 else 2.8)+SH[f]*.6-(x==2)*.6)),0,share=f'fb{H}'); C(g+'t',g,(at[0]-1,H-.5,at[2]-1),(2,4,2),glowy(SOUL,2.2) if lv>=25 else shade(m,BN,3.2),0,share='fbt'); k+=1
    # 앞의 해골: 금테를 물고 있다
    G('sk','cr',(0,2,-10)); base=lambda f,x,y,w,h: cl(BN,round(3.4+SH[f]*.7-(y>h-3)*.7+(y==0)*.6+m.n(.12)*.5))
    pal=dict(b=None,k=DARK,c=lit(SOUL[3]),C=lit(SOUL[5]))
    def face(f,x,y,w,h):
        if f!='north': return base(f,x,y,w,h)
        c=SKULL[y][x]; return None if c=='.' and y>7 else base(f,x,y,w,h) if c in'.b' else pal[c]
    C('sk','sk',(-5,-1,-15),(10,10,6),face); C('sk_top','sk',(-4,9,-14),(8,2,5),base)
    # 해골 이마의 금관 장식과 보석
    C('sk_g','sk',(-5,7,-15.4),(10,2,2),shade(m,GO,2.8)); C('sk_gem','sk',(-1.5,7,-16.4),(3,4,2),glowy(SOUL,2.6))
    if lv>=10:
        # 뿔 세 마디씩, 마디 사이에 금고리
        for s,q in((1,'r'),(-1,'l')):
            G(f'h{q}0','cr',(s*9,1,-3),(0,0,-s*62)); par=f'h{q}0'; y=1
            for i,(H,W,bend) in enumerate(((8,6,0),(8,5,34),(8,4,26),(6,2,16))):
                if i: G(f'h{q}{i}',par,(s*9,y,-3),(-6,0,s*bend)); par=f'h{q}{i}'
                C(par,par,(s*9-W/2,y-.5,-3-W/2),(W,H+1,W),lambda f,x,yy,w,h,i=i: cl(BN,round(3.6-.5*(3-i)*.6+SH[f]*.6-(yy%4==3)*1.1+(i==3)*.8)),0,share=f'hn{i}')
                if i<3: C(par+'g',par,(s*9-W/2-.5,y+H-2,-3-W/2-.5),(W+1,2,W+1),shade(m,GO,2.8),0,share=f'hg{i}')
                y+=H
        # 옆과 뒤에 박힌 영혼석
        for i,(x,z) in enumerate(((10,3),(-10,3),(4,10),(-4,10))): C(f'gem{i}','cr',(x-(1.2 if abs(x)==10 else 1.5),-1.5,z-(1.5 if abs(x)==10 else 1.2)),((2.4,3,3) if abs(x)==10 else (3,3,2.4)) and (3,3,3),glowy(SOUL,2.4),0,share='gm')
    if lv>=25:
        # 등 뒤로 부채처럼 뻗은 좀비 손: 망자의 왕의 등에 있는 손과 같다
        for i in range(7):
            a=-66+22*i; at=(0,2,9); g=f'arm{i}'; G(g,'cr',at,(12,0,a)); L=15 if i%2 else 12
            C(g,g,(-1.5,8,8),(3,L-4,3),lambda f,x,y,w,h,L=L: cl(RD,round(1.6+SH[f]*.4+(x==1)*.8)) if y>h-5 else cl(BN,3+(x==0)*.6) if y>h-6 else cl(ZB,round(2.6+SH[f]*.6+m.n(.2)*.6)),0,share=f'am{L}')
            G(g+'h',g,(0,L+4,9.5)); C(g+'h',g+'h',(-2.5,L+3.5,8),(5,5,3),shade(m,ZB,3),0,share='hd')
            for j in range(3): G(f'{g}f{j}',g+'h',(-2+j*2,L+8.5,9.5),(-14,0,(1-j)*14)); C(f'{g}f{j}',f'{g}f{j}',(-2.7+j*2,L+8,8.8),(1.4 and 1,5,1),lambda f,x,y,w,h: IV[4] if y==0 else cl(ZB,3.2-(y%2)*.6),.2,share='fg')
            C(g+'th',g+'h',(2.5,L+4.5,8.8),(3,1,1),shade(m,ZB,3),.2,share='tb')
            tr[g]={R:wv(3,lambda u,i=i:(4*sn(u+i),0,3*sn(u*1+i*1.3)))}; tr[g+'h']={R:wv(3,lambda u,i=i:(14*sn(2*u+i*2),0,8*sn(u+i)))}
        # 주위를 도는 작은 영혼 셋
        G('orb','cr',(0,8,0)); tr['orb']={R:[[0,0,0,0],[3,0,360,0]]}
        for i in range(3):
            a=rad(120*i); x,z=19*sn(a),19*cs(a); G(f'o{i}','orb',(x,8,z),(0,120*i,0)); tr[f'o{i}']={P:wv(3,lambda u,i=i:(0,2.4*sn(2*u+i*2),0))}
            C(f'o{i}',f'o{i}',(x-2.5,6,z-2.5),(5,5,5),lambda f,x,y,w,h: DARK if y in(1,2) and x in(1,3) and f in('south','north','east','west') else DARK if y==4 and x==2 and f not in('up','down') else lit(SOUL[4]),0,share='og'); C(f'o{i}t',f'o{i}',(x-1.5,10.5,z-1.5),(3,3,3),glowy(SOUL,2.4),0,share='ot')
    tr['sk']={R:wv(3,lambda u:(2*sn(u),0,0))}
    m.anim=dict(idle=dict(length=3,tracks=tr)); m.save(OUT)

# ============================================================ 잭의 가면
def mask(lv):
    m=Model(f'mask_{lv}',256,128,seed=32); C=m.C; G=m.G; top=lv>=25; G('root',None,(0,0,0)); G('mk','root',(0,8,-8)); tr={}
    acc=lambda X: RD if X>0 else BU; rows=FACES['hard' if top else 'grin']
    glow={'Y':lit(FIRE[4] if top else GO[3]),'W':lit(rgb('#fffbe8')),'R':lit(RD[3]),'e':lit(FIRE[3])}
    porc=lambda f,x,y,w,h,X: cl(PORC,round(3.7+SH[f]*.6+m.n(.05)*.4-(x==w-1)*.8-(y==h-1)*.6))
    crack=[8,8,7,7,8,9,8,8,7,8,8,7]    # 가운데 금: 금으로 때운 자국, 25레벨에는 빛이 샌다
    def plate(off):
        def p(f,x,y,w,h):
            X=7.5-(x+off) if f in('north','up','down') else 7.5 if f=='east' else -7.5 if f=='west' else (x+off-7.5)
            if f=='south': return cl(PL,1.6)
            if f!='north': return porc(f,x,y,w,h,X)
            c=(rows[y]+'c'*16)[x+off]
            if x+off==crack[y] and y<11: return lit(FIRE[3]) if top else cl(GO,3.4)
            if c=='a': return cl(acc(X),2.6)
            if c in glow: return glow[c]
            if c in'km': return DARK
            # 반은 빨강 물, 반은 파랑 물이 든 이마
            if y<2: return cl(acc(X),round(2.6+(y==0)*.8))
            return porc(f,x,y,w,h,X)
        return p
    C('mid','mk',(-6,4,-11),(12,12,2),plate(2)); C('sr','mk',(6,4,-10.2),(2,12,3),plate(0)); C('sl','mk',(-8,4,-10.2),(2,12,3),plate(14))
    C('nose','mk',(-2,7,-14),(4,4,4),lambda f,x,y,w,h: cl(RD if f=='east' or f in('north','up','down') and x<2 else BU,round(3+SH[f]*.6+(2 if f=='north' and (x,y)==(1,0) else 0))))
    C('teeth','mk',(-5,2.4,-10.8),(10,2,2),lambda f,x,y,w,h: cl(GO if x in(2,7) else IV,round((3.8 if x%2 else 2.9)-y*.4)))
    C('mouth','mk',(-6,0,-9.4),(12,5,1),lambda f,x,y,w,h: rgb('#2a0614'))
    G('jaw','mk',(0,3,-7)); C('jaw','jaw',(-6,-1.5,-11),(12,4,3),lambda f,x,y,w,h: rgb('#2a0614') if f=='up' else DARK if f=='north' and y==0 and x in(0,11) else cl(RD if x<6 else BU,2.6) if f=='north' and y>1 and 4<=x<=7 else porc(f,x,y,w,h,0))
    C('teeth2','jaw',(-5,1.6,-10.9),(10,2,2),lambda f,x,y,w,h: cl(GO if x==5 else IV,round((3 if x%2 else 3.8)-(1-y)*.4)),-.05)
    # 금테와 이마의 카드 무늬 보석
    C('rim','mk',(-8,15.4,-10.6),(16,2,3),lambda f,x,y,w,h: cl(GO,round(2.6+SH[f]*.5+(x%3==1)*1)),.1); C('gem','mk',(-1.5,14.6,-12.2),(3,4,2),glowy(FIRE if top else ramp('40208a 6c38cc a068ff d0a8ff f6ecff ffffff'),2.6))
    # 방울 달린 뿔 두 개, 25레벨에는 검정 뿔이 하나 더 솟는다
    H=[('r',5,-30,RD),('l',-5,30,BU)]+([('b',0,0,ramp('08080e 1a1a28 2e2e42 4c4c6c 7070a0 a8a8d0'))] if top else [])
    for q,x0,rot,rp in H:
        par='mk'; y=16; sgn=-1 if x0>0 else 1 if x0<0 else 0
        for i,(L,W,b) in enumerate(((7,5,rot),(7,4,sgn*30),(6,3,sgn*42))):
            g=f'h{q}{i}'; G(g,par,(x0,y,-8.5),(-10 if q=='b' and i==0 else 14 if q=='b' else 0,0,b)); par=g
            C(g,g,(x0-W/2,y-.6,-8.5-W/2),(W,L+1,W),lambda f,x,yy,w,h,rp=rp,i=i: cl(GO,3) if yy==h-1 and i else cl(rp if (i+0)%2==0 else IV if q!='b' else ramp('40208a 6c38cc a068ff d0a8ff f6ecff ffffff'),round(2.7+SH[f]*.6-(x==w-1)*.6+m.n(.12)*.5)),0,share=f'h{q}{i}'); y+=L
            tr[g]={R:wv(2.4,lambda u,i=i,s=sgn or 1:(3*sn(u+i),0,s*4*sn(u-i*.8)))}
        G(f'h{q}bell',par,(x0,y,-8.5)); C(f'h{q}bell',f'h{q}bell',(x0-2,y-1,-10.5),(4,4,4),glowy(FIRE,3) if top else (lambda f,x,y,w,h: DARK if f not in('up','down') and y==2 and 0<x<3 else cl(GO,round(3+SH[f]*.5+(x==1 and y==0)*1.4))),0,share='bell')
        if top: C(f'h{q}fl',f'h{q}bell',(x0-1,y+2.6,-9.5),(2,4,2),glowy(FIRE,3.4),0,share='fl')
    # 머리에 매는 끈
    for s in(1,-1): C(f'st{s}','mk',(s*8.4-.5,8,-8),(1,2,17),lambda f,x,y,w,h: cl(PL,2+(x%4==0))) 
    C('stb','mk',(-8.4,8,8.2),(17,2,1),lambda f,x,y,w,h: cl(GO,3) if 7<=x<=9 else cl(PL,2+(x%4==0)))
    tr['jaw']={R:wv(2.4,lambda u:(-3-3*sn(2*u),0,0))}
    m.anim=dict(idle=dict(length=2.4,tracks=tr),laugh=dict(length=.5,tracks=dict(tr and {k:{R:wv(.5,lambda u,s=(1 if 'l' in k else -1):(6*sn(u),0,s*8*sn(u)))} for k in tr if k!='jaw'},jaw={R:wv(.5,lambda u:(-14-14*sn(u),0,0))},mk={R:wv(.5,lambda u:(5*sn(u),0,3*sn(u)))}))); m.save(OUT)

# ============================================================ 메두사의 눈
def ballpos(org,size,c):
    W,H,D=size
    return lambda f,x,y,w,h:tuple(a-b for a,b in zip({'north':(org[0]+W-1-x+.5,org[1]+H-1-y+.5,org[2]),'south':(org[0]+x+.5,org[1]+H-1-y+.5,org[2]+D),'east':(org[0]+W,org[1]+H-1-y+.5,org[2]+D-1-x+.5),'west':(org[0],org[1]+H-1-y+.5,org[2]+x+.5),'up':(org[0]+W-1-x+.5,org[1]+H,org[2]+D-1-y+.5),'down':(org[0]+W-1-x+.5,org[1],org[2]+D-1-y+.5)}[f],c))
def eye():
    """지름 18의 눈알을 금빛 뱀 두 마리가 감싼다. 눈꺼풀은 따로 움직인다. 원점은 손잡이 아래"""
    m=Model('eye',256,256,seed=33); C=m.C; G=m.G; CY=30; c=(0,CY,0); G('root',None,(0,0,0)); G('all','root',c); G('ball','all',c); tr={}
    def iris(org,size):
        q=ballpos(org,size,c)
        def p(f,x,y,w,h):
            X,Y,Z=q(f,x,y,w,h); r=math.hypot(X,Y)
            if Z<0:
                if abs(X)<1.1*(1-abs(Y)/6.4)+.2 and abs(Y)<6: return DARK
                if r<2.6: return lit(LIME[4])
                if r<4.6: return lit(cl(LIME,3-(int(math.degrees(math.atan2(Y,X))/15)%2)*.9))
                if r<5.8: return lit(LIME[1])
                if r<6.6: return cl(SNK,.6)
            v=(math.degrees(math.atan2(Y,X))%60)
            if Z<2 and r<10 and abs(v-30-6*sn(r*1.6))<5 : return rgb('#8cbc74')
            return cl(ramp('8ca890 b4ccb0 d4e4cc eaf4e0 f8fcf0'),round(3.2+SH[f]*.6-(r>8)*.6+m.n(.05)*.4))
        return p
    k=0
    for d in((7.5,4.5,3),(7.5,3,4.5),(4.5,7.5,3),(3,7.5,4.5),(4.5,3,7.5),(3,4.5,7.5),(6,6,3.5),(6,3.5,6),(3.5,6,6),(8.5,2.5,2.5),(2.5,8.5,2.5),(2.5,2.5,8.5)):
        d=tuple(q*1.06 for q in d); z=tuple(max(1,round(2*q)) for q in d); o=tuple(c[i]-z[i]/2 for i in range(3)); C(f'b{k}','ball',o,z,iris(o,z)); k+=1
    # 눈꺼풀: 비늘 무늬 반쪽 껍질
    sc=lambda f,x,y,w,h: cl(SNK,round(2.4+SH[f]*.6+((x+y*2)%4==0)*1.1-((x+y)%5==0)*.8))
    edge=lambda f,x,y,w,h: cl(GO,round(3+SH[f]*.5+(x%3==1)*.8))
    for s,n in((1,'lid_u'),(-1,'lid_d')):
        G(n,'all',c,(s*0,0,0))
        for i,(w,h,z0,z1) in enumerate(((14,4,-10,6),(18,4,-7,6),(8,4,-11,6))):
            y=(7.2,5.4,6.4)[i]; C(f'{n}{i}',n,(-w/2,CY+(y if s>0 else -y-h),z0),(w,h,z1-z0),sc,0,share=f'{n[-1]}{i}l')
        C(n+'e',n,(-6,CY+(5.6 if s>0 else -7.6),-11.2),(12,2,3),edge); 
    # 감싸는 뱀 두 마리: 고리 모양 몸, 머리는 위에서 서로 바라본다
    for s,q,rp in((1,'r',SNK),(-1,'l',SNK)):
        par='all'
        for i in range(8):
            a=-84+22*i; A=rad(a); r=14; at=(s*r*cs(A),CY+r*sn(A),0); W=4.4-(0 if i<6 else .4); g=f's{q}{i}'; G(g,'all',at,(0,0,s*a)); 
            C(g,g,(at[0]-2.5,at[1]-3.2,-2.5),(5,7,5),lambda f,x,y,w,h: cl(GO,round(2.6+SH[f]*.5+(y%2)*.8)) if (f=='east' if s<0 else f=='west') else cl(SNK,round(2.7+SH[f]*.6+((x+y)%4==0)*1.2-((x-y)%5==0)*.9)),0,share='sb'+q)
        G(f'nk{q}','all',(s*5,CY+13,0),(0,0,-s*24)); C(f'nk{q}',f'nk{q}',(s*5-2,CY+12,-2.5),(4,9,4),lambda f,x,y,w,h: cl(GO,2.8) if f=='north' else cl(SNK,round(2.8+SH[f]*.6+((x+y)%3==0)*.9)),0,share='nk'); G(f'hd{q}',f'nk{q}',(s*5,CY+20,0),(10,-s*16,s*10)); hd=(s*5-3.5,CY+18.5,-8)
        C(f'hd{q}',f'hd{q}',hd,(7,5,11),lambda f,x,y,w,h: lit(LIME[4]) if f in('east','west') and y in(1,2) and x in((7,6) if f=='east' else (3,4)) else DARK if f=='north' and y==3 and x in(1,5) else cl(GO,3) if f=='up' and 1<x<4 and y<4 else cl(SNK,round(3+SH[f]*.6+((x+y)%3==0)*.8)),0,share='sh')
        G(f'jw{q}',f'hd{q}',(s*5,CY+18.5,0),(-16,0,0)); C(f'jw{q}',f'jw{q}',(s*5-3,CY+16.6,-7.5),(6,2,9),shade(m,GO,2.6),0,share='sj'); C(f'tg{q}',f'jw{q}',(s*5-.5,CY+18.4,-12),(1,1,6),lambda f,x,y,w,h: RD[3],-.2,share='tg')
        for t in(-1,1): C(f'fg{q}{t}',f'hd{q}',(s*5+t*2.4-.5,CY+16.2,-7.6),(1,3,1),lambda f,x,y,w,h: IV[5],0,share='fgg')
        tr[f'hd{q}']={R:wv(3,lambda u,s=s:(6*sn(u),s*8*sn(2*u),0))}; tr[f'jw{q}']={R:wv(3,lambda u,s=s:(-8-8*max(0,sn(2*u+s)),0,0))}
    # 손잡이: 두 꼬리가 꼬여 내려간다
    for s,q in((1,'r'),(-1,'l')):
        for i in range(6):
            y=CY-16-i*3; a=s*90+i*52; x,z=2*sn(rad(a)),2*cs(rad(a)); g=f't{q}{i}'; W=5-i//3; G(g,'all',(x,y,z),(0,a,18)); C(g,g,(x-W/2,y-3,z-W/2),(W,5,W),lambda f,X,Y,w,h,s=s: cl(SNK if s>0 else GO,round(2.6+SH[f]*.6+((X+Y)%3==0)*.9)),0,share=f'tl{q}{W}')
    C('knob','all',(-3,-6+0,-3),(6,5,6),shade(m,GO,2.8)); C('kn2','all',(-1.5,-8,-1.5),(3,3,3),glowy(LIME,2.4))
    op=lambda ks:[list(q) for q in ks]
    tr['ball']={R:op([(0,0,0,0),(.6,0,0,0),(.8,0,14,0),(1.5,0,14,0),(1.7,4,-14,0),(2.4,4,-14,0),(2.6,0,0,0),(3,0,0,0)])}
    # 눈을 깜빡인다
    tr['lid_u']={R:op([(0,8,0,0),(2.62,8,0,0),(2.72,-40,0,0),(2.84,8,0,0),(3,8,0,0)])}; tr['lid_d']={R:op([(0,-8,0,0),(2.62,-8,0,0),(2.72,40,0,0),(2.84,-8,0,0),(3,-8,0,0)])}
    wide=dict(tr); wide['lid_u']={R:[[0,26,0,0],[1,26,0,0]]}; wide['lid_d']={R:[[0,-26,0,0],[1,-26,0,0]]}; wide['ball']={}; shut=dict(tr); shut['lid_u']={R:[[0,-42,0,0],[1,-42,0,0]]}; shut['lid_d']={R:[[0,42,0,0],[1,42,0,0]]}; shut['ball']={}
    m.anim=dict(idle=dict(length=3,tracks=tr),gaze=dict(length=3,tracks=wide),shut=dict(length=3,tracks=shut)); m.save(OUT)

# ============================================================ 꽃의 날개
smooth=lambda a,b,t:(lambda k:k*k*(3-2*k))(max(0,min(1,(t-a)/(b-a))))
def wings():
    """클로리스의 날개를 사람 크기로. 금테를 두르고, 등에 큰 꽃 매듭과 덩굴 끈이 있다"""
    m=Model('flower_wings',256,256,seed=34); C=m.C; G=m.G; G('root',None,(0,0,0)); G('bk','root',(0,16,4)); an={}; tr={}
    UP=((66,40,17),(44,42,18),(20,36,16)); LOW=((-14,27,15),(-40,31,14),(-62,25,11))
    def paint(lobes,ax,ay):
        def p(f,x,y,w,h):
            if f=='south': x=w-1-x
            X=x+.5-ax; Y=(h-1-y)+.5-ay; best=None
            for n,(a,L,wd) in enumerate(lobes):
                r=rad(a); u=X*cs(r)+Y*sn(r); v=-X*sn(r)+Y*cs(r); t=u/L
                if not 0<=t<=1: continue
                hw=wd/2*min(1,.2+1.2*smooth(0,.6,t))*math.sqrt(max(0,1-max(0,(t-.66)/.34)**2.2)); e=hw-abs(v)
                if e>=0 and (best is None or e>best[0]): best=(e,t,v,hw,L,n)
            if best is None: return None
            e,t,v,hw,L,n=best
            if e<1.05 or t>.965: return cl(GO,3.2)
            if e<2: return cl(PINK,1)
            if abs(v)<.6 and t<.86: return lit(MINT[4])
            d=math.hypot((t-.76)*L,v)
            if d<1.6: return lit(GO[5])
            if d<3: return cl(PINK,.4)
            if abs(abs(v)-hw*.5)<.5 and .22<t<.7: return cl(MINT,2.4)
            return cl(MINT,1.2+3.4*t+m.n(.12)*.5) if t<.42 else cl(PINK,round(1.6+3.4*(t-.3)+m.n(.12)*.5))
        return p
    for s,q in((1,'r'),(-1,'l')):
        for name,lobes,W,H,ay in(('up',UP,44,46,4),('low',LOW,32,34,30)):
            g=f'{name}_{q}'; G(g,'bk',(s*2,16,5.5),(0,-s*14,0)); b=paint(lobes,0,ay); fn=(lambda f,x,y,w,h,b=b: b(f,w-1-x,y,w,h)) if s>0 else b
            C(g,g,(2 if s>0 else -2-W,16-ay,5.5),(W,H,0),fn,.02)
    # 등 가운데 꽃 매듭
    for i in range(7): a=360/7*i; r=rad(a); at=(1.5*sn(r),16+1.5*cs(r),6.5); G(f'p{i}','bk',at,(24,0,-a)); C(f'p{i}',f'p{i}',(at[0]-3,at[1],6.5),(6,8,0),lambda f,x,y,w,h: None if (x in(0,5) and y in(0,1,7)) or y==0 and x in(1,4) else lit(GO[3]) if x in(2,3) and y>4 else cl(PINK,round(4.4-(x in(0,5))*1.2-y*.25-(f=='north')*.8)),.05,share='pt')
    C('core','bk',(-2.5,13.5,6),(5,5,3),glowy(GO,3)); C('leaf','bk',(-5,8,4.4),(10,14,1),lambda f,x,y,w,h: None if abs(x-4.5)>5.2*sn(math.pi*(y+1.5)/(h+1.5)) else cl(LEAF,3+(abs(x-4.5)<1)))
    # 앞으로 넘어오는 덩굴 어깨끈
    vine=lambda f,x,y,w,h: cl(PINK,4) if (x*3+y*5)%11==0 else cl(LEAF,round(2.6+SH[f]*.5+((x+y)%3==0)))
    for s in(1,-1): C(f'sf{s}','bk',(s*5-1,3,-5),(2,21,1),vine,0,share='sv'); C(f'st{s}','bk',(s*5-1,23.6,-5),(2,1,10),vine,0,share='su'); C(f'sb{s}','bk',(s*5-1,3,4),(2,21,1),vine,0,share='sv')
    C('bf','bk',(-8.6,3,-5.2),(17,2,1),vine); C('bd','bk',(-2,14,-5.6),(4,4,1),lambda f,x,y,w,h: lit(GO[4]) if 0<x<3 and 0<y<3 else cl(PINK,3.6)); C('bf2','bk',(-4,15,-5.3),(8,2,1),vine)
    # 늘어진 꽃 덩굴 두 줄
    for s,q in((1,'r'),(-1,'l')):
        par='bk'
        for i in range(4):
            y=10-i*6; g=f'v{q}{i}'; G(g,par,(s*3,y,6),(8 if i==0 else 4,0,s*(5 if i==0 else 2))); par=g; C(g,g,(s*3-1,y-6,5.5),(2,6,1),vine,0,share='vn'); tr[g]={R:wv(2.4,lambda u,i=i,s=s:(5*sn(u-i*.7),0,s*4*sn(u-i*.7+1)))}
            C(g+'f',g,(s*3-2,y-6.5,4.6),(4,3,3),lambda f,x,y,w,h: lit(GO[4]) if f=='south' and x in(1,2) and y==1 else cl(PINK,round(3.6+SH[f]*.6-(x in(0,3))*.8)),-.2,share='vf')
    fl=lambda L,a,b:{f'{n}_{q}':{R:wv(L,lambda u,s=(1 if q=='r' else -1),k=(0 if n=='up' else .6): (3*sn(u-k),s*(a*sn(u-k)+b),s*5*sn(u-k)))} for n in('up','low') for q in 'rl'}
    m.anim=dict(idle=dict(length=2.4,tracks={**fl(2.4,6,-34),**tr}),fly=dict(length=.8,tracks={**fl(.8,30,4),**tr}),glide=dict(length=2.4,tracks={**fl(2.4,4,8),**tr})); m.save(OUT)

# ============================================================ 특수 좀비의 영혼
FL=dict(healer=ramp('1c7c3c 34b85c 6cec7c a8ffac e4ffe0 ffffff'),killer=ramp('5c0818 a01428 e02c3c ff6c60 ffc4b4 ffffff'),trident=ramp('a86c08 e8a818 ffdc3c fff080 fffcd8 ffffff'),horse=ramp('1c5470 2c8cb4 54c8e4 98ecf8 e0fcff ffffff'),chief=ramp('8c2c08 d05410 ff8c24 ffc050 ffecb0 ffffff'))
FC=dict(healer=["..........","..........",".kk....kk.","k..k..k..k","..........","...k..k...","....kk....",".........."],
 killer=["..........","kk......kk",".kkk..kkk.",".kRk..kkk.",".kkk..kkk.","..........","k.k.k.k.k.",".k.k.k.k.k"],
 trident=["..........",".k......k.",".kkk..kkk.",".kWk..kWk.","..k....k..","..........","..kkkkkk..",".........."],
 horse=["..........",".kk....kk.",".kWk..kWk.",".kkk..kkk.","..........","..........","...k..k...","...k..k..."],
 chief=["kk......kk",".kkk..kkk.",".kWk..kWk.",".kkk..kkk.","..........",".kkkkkkkk.",".kwkwwkwk.",".kkkkkkkk."])
def soul(k):
    m=Model('soul_'+k,128,128,seed=35); C=m.C; G=m.G; rp=FL[k]; G('root',None,(0,0,0)); G('s','root',(0,12,0)); tr={}; ink=dict(k=DARK,W=lit(rgb('#ffffff')),R=lit(rgb('#fff0a0')),w=IV[4])
    def body(f,x,y,w,h):
        if f=='north' and FC[k][y][x]!='.': return ink[FC[k][y][x]]
        return lit(cl(rp,round((2.2 if x in(0,w-1) or y in(0,h-1) else 3)+((x*3+y*5)%11==0)*.8-(f=='down')*1+(f=='up')*.5)))
    if k!='horse': C('core','s',(-5,6,-4),(10,8,8),body)
    else:
        # 말 머리뼈 모양: 앞으로 긴 주둥이와 귀
        def hp(f,x,y,w,h):
            if f in('east','west') and y in(2,3) and (x in(4,5)): return DARK
            return lit(cl(rp,round(2.6+(y<2)*.8+SH[f]*.3+((x+y)%6==0)*.8)))
        C('core','s',(-4,6,-4),(8,9,8),hp); G('snout','s',(0,9,-3),(18,0,0)); C('snout','snout',(-3,5.5,-11),(6,6,9),lambda f,x,y,w,h: DARK if f=='north' and y==2 and x in(1,4) or f in('east','west') and y==4 and x%2==0 or f=='north' and y==4 and x%2 else lit(cl(BN if y>3 else rp,3.4+(y<1)*.8)))
        for s in(1,-1): C(f'ear{s}','s',(s*3-1,14.5,0),(2,5,2),glowy(rp,2.6),0,share='ear')
        for i in range(5): g=f'mn{i}'; G(g,'s',(0,15-i*2.4,4-(i==0)*2),(-40-i*12,0,0)); C(g,g,(-1,15-i*2.4,3-(i==0)*2),(2,7-(i==4)*2,3),glowy(rp,1.6+(i%2)*.8),0,share=f'mn{i==4}'); tr[g]={R:wv(1.6,lambda u,i=i:(10*sn(u-i*.8),0,8*sn(u-i*.8)))}
        C('bridle','s',(-4.4,9,-3),(9,1,2),shade(m,GO,3)); C('plume','s',(-1,15,-4),(2,5,2),shade(m,RD,3))
    # 아래로 갈수록 가늘어지는 꼬리
    par='s'
    for i,(W,H) in enumerate(((8,4),(6,4),(4,4),(2,4))):
        y=7-i*3.6; g=f'tl{i}'; G(g,par,(0,y,0),(0,0,0)); par=g; C(g,g,(-W/2,y-H,-W/2+.5),(W,H+1,max(2,W-1)),glowy(rp,2.4-i*.4)); tr[g]={R:wv(2,lambda u,i=i:(9*sn(u-i*.9),0,13*sn(u-i*.9+.6)))}
    # 양옆의 불꽃
    for s in(1,-1):
        for i in range(2): g=f'w{s}{i}'; at=(s*4.6,8+i*4,0); G(g,'s',at,(0,0,-s*(50-i*24))); C(g,g,(at[0]-1.5,at[1],-1.5),(3,6-i,3),glowy(rp,1.8+i*.6),0,share=f'wg{i}'); tr[g]={R:wv(1.2,lambda u,s=s,i=i:(0,0,s*12*sn(u+i*2)))}
    if k!='horse' and k!='chief' and k!='healer':
        for i,(x,z,H) in enumerate(((-3,0,5),(0,1,8),(3,0,5))): g=f'fl{i}'; G(g,'s',(x,13.5,z)); C(g,g,(x-1.5,13.5,z-1.5),(3,H,3),glowy(rp,2+(i==1)*.8),0,share=f'ff{H}'); tr[g]={R:wv(1,lambda u,i=i:(8*sn(u+i*2),0,10*sn(u+i)))}
    if k=='healer':
        cl_=lambda f,x,y,w,h: cl(IV,round(3.8+SH[f]*.7-(x==w-1)*.7)); g_=shade(m,GO,3)
        C('mit','s',(-5.5,13,-4.5),(11,2,9),g_); C('mit1','s',(-4,15,-3.5),(8,5,7),m.on(cl_,'north',["...gg...","..gggg..","..gggg..","...gg...","...gg..."],dict(g=lit(rp[2])))); C('mit2','s',(-2.5,20,-2.5),(5,2,5),cl_)
        G('halo','s',(0,24,0),(10,0,0)); tr['halo']={R:[[0,0,0,0],[4,0,360,0]]}
        for i in range(8): a=rad(45*i); at=(7*sn(a),24,7*cs(a)); G(f'ha{i}','halo',at,(0,45*i,0)); C(f'ha{i}',f'ha{i}',(at[0]-3,23.5,at[2]-.5),(6,1,1),glowy(GO,3.4),0,share='ha')
    if k=='killer':
        SA=ramp('3a2a18 5c4428 84663c a88650 c8a870'); 
        # 반쯤 벗겨진 자루 두건과 도는 식칼
        C('sack','s',(-5.5,11.5,-4.5),(11,4,9),lambda f,x,y,w,h: None if y==3 and (x*7)%5<2 else DARK if f=='north' and y==1 and x%3==1 else cl(SA,round(2.6+SH[f]*.6+m.n(.3)*.7))); C('knot','s',(-2,15,-2),(4,2,4),shade(m,SA,2.6)); 
        G('kn','s',(0,8,0)); tr['kn']={R:[[0,0,0,0],[2.4,0,-360,0]]}; G('kn1','kn',(0,8,-11),(0,0,24)); C('bl','kn1',(-3,8,-11.5),(6,8,1),lambda f,x,y,w,h: cl(RD,2.6) if y>5 or (x,y) in((1,4),(4,5),(4,4)) else cl(STEEL,round(3.4+(y<1)*1+(x==1)*.6)) ); C('hn','kn1',(1,3,-11.5),(2,5,1),shade(m,WOOD,2.4))
    if k=='trident':
        for i,(x,H) in enumerate(((-4,7),(0,10),(4,7))): C(f'pr{i}','s',(x-1,15,-4.5),(2,H,2),lambda f,X,y,w,h: lit(GO[5]) if y<2 else cl(GO,round(3+SH[f]*.6)),0,share=f'pr{H}')
        C('prb','s',(-5.5,13.4,-5),(11,2,3),shade(m,GO,2.8)); C('prg','s',(-1.5,13,-5.8),(3,3,2),glowy(BU,3))
        G('bz','s',(0,8,0)); tr['bz']={R:[[0,0,0,0],[1.6,0,360,0]]}
        for i in range(3): a=rad(120*i); x,z=10*sn(a),10*cs(a); G(f'bz{i}','bz',(x,8,z),(0,120*i,0)); C(f'bz{i}',f'bz{i}',(x-2,4,z),(4,8,0),lambda f,x,y,w,h: lit(GO[5]) if ["..kk",".kk.","kk..","kkkk","..kk",".kk.",".k..","k..."][y][x]=='k' else None,0.05,share='bz')
    if k=='chief':
        hm=lambda f,x,y,w,h: cl(GO,3) if y==h-1 else cl(STEEL,round(3+SH[f]*.6+(x==1)*.9-(x==w-1)*.7))
        C('hl','s',(-5.5,12.4,-4.5),(11,4,9),hm); C('hl2','s',(-4,16,-3.5),(8,2,7),hm); C('ns','s',(-1,9,-5),(2,4,1),shade(m,GO,3))
        for s,q in((1,'r'),(-1,'l')):
            G(f'hr{q}','s',(s*5,14,0),(0,0,-s*64)); C(f'hr{q}',f'hr{q}',(s*5-1.5,14,-1.5),(3,5,3),shade(m,BN,3),0,share='hr'); G(f'hs{q}',f'hr{q}',(s*5,18.5,0),(0,0,s*58)); C(f'hs{q}',f'hs{q}',(s*5-1,18,-1),(2,6,2),shade(m,BN,3.8),0,share='hs')
        C('pole','s',(-.5,17,2),(1,16,1),shade(m,WOOD,3)); C('tip','s',(-1.5,33,1),(3,3,3),shade(m,GO,3)); G('flag','s',(0,31,2.5)); C('flag','flag',(0,22,2.5),(11,9,0),lambda f,x,y,w,h: None if (x if f=='south' else w-1-x)>8 and 2<y<6 else cl(GO,3) if y in(0,h-1) else cl(GO,3.4) if 3<=(x if f=='south' else w-1-x)<=6 and 3<=y<=5 else cl(RD,round(2.6+(x%4==1)*.6)),.05); tr['flag']={R:wv(1.6,lambda u:(0,16*sn(u),0))}
    tr['s']={P:wv(2,lambda u:(0,1.6*sn(u),0))}
    m.anim=dict(idle=dict(length=4.8 if k=='killer' else 4 if k=='healer' else 3.2 if k=='trident' else 2 if k!='horse' else 8,tracks={b:{c:rep(ks,{'killer':4.8,'healer':4,'trident':3.2,'horse':8}.get(k,8)) for c,ks in t.items()} for b,t in tr.items()})); m.anim['idle']['length']={'killer':4.8,'healer':4,'trident':3.2}.get(k,8); m.save(OUT)
def rep(ks,L):
    """짧은 되풀이를 L초로 늘린다. 태엽처럼 도는 것은 바퀴 수를 늘린다"""
    T=ks[-1][0]; n=max(1,round(L/T))
    if len(ks)==2 and ks[0][1:]!=ks[1][1:]: return [ks[0],[L]+[v*n for v in ks[1][1:]]]
    f=L/(T*n); return [[round((k[0]+i*T)*f,3)]+k[1:] for i in range(n) for k in ks[:-1]]+[[L]+ks[-1][1:]]

# ============================================================ 보스 증표
SIGN={(0,1):["........","#..##..#","##.##.##","########","########","#k#kk#k#","########","........"],(1,1):["........","..####..",".##kk##.","###kk###","###kk###",".##kk##.","..####..","........"],
 (0,0):["..#..#..",".######.","..####..","###kk###","###kk###","..####..",".######.","..#..#.."],(1,0):["##....##","###..###","..####..",".######.",".#k##k#.",".######.",".kkkkkk.","..####.."]}
def token():
    """지름 28의 두꺼운 금화. 앞은 왕관 쓴 해골, 뒤는 네 보스의 문양"""
    m=Model('token',128,128,seed=36); C=m.C; G=m.G; G('root',None,(0,0,0)); G('t','root',(0,16,0)); c=(0,16,0)
    F=["....g..g..g.....","....gg.gg.gg....","....gggggggg....","....gRggBggR....","................","....bbbbbbbb....","...bbbbbbbbbb...","...bkkkbbkkkb...","...bkCkbbkCkb...","...bkkkbbkkkb...","...bbbbkkbbbb...","....bbbbbbbb....","....bkbkkbkb....","....b.b..b.b...."]
    def pt(org,size):
        q=ballpos(org,size,c)
        def p(f,x,y,w,h):
            X,Y,Z=q(f,x,y,w,h); r=math.hypot(X,Y)
            if f not in('north','south'): return cl(GO,round(2.4+SH[f]*.6+((x if f in('up','down') else y)%2)*.9))
            if r>13.6 : return cl(GO,2+(int(math.degrees(math.atan2(Y,X))/9)%2)*1.2)
            if r>11.6: return cl(GO,3.6 if Y-X*(1 if f=='north' else -1)>0 else 2)
            i=int((-X if f=='north' else X)+8); j=int(7.5-Y)
            if f=='north':
                k=F[j][i] if 0<=j<len(F) and 0<=i<16 else '.'
                d=dict(g=GO[4],R=lit(RD[3]),B=lit(SOUL[3]),b=cl(BN,4 if j<8 else 3),k=DARK,C=lit(SOUL[4])).get(k)
                if d: return d
                return cl(PL,1.6+((i+j)%4==0)*.7)
            # 뒷면: 네 조각. 왕관, 뱀 눈, 꽃, 광대
            if abs(X)<.9 or abs(Y)<.9: return cl(GO,3)
            sx,sy=(X<0)==(f=='south'),Y>0; bg={(0,1):SOUL,(1,1):LIME,(0,0):PINK,(1,0):RD}[sx,sy]; q_=SIGN[sx,sy]; ii=int((-X if f=='north' else X)-(5.2 if (-X if f=='north' else X)>0 else -5.2)+4); jj=int(4-(Y-(5.2 if Y>0 else -5.2)))
            c_=q_[jj][ii] if 0<=jj<8 and 0<=ii<8 else '.'; return lit(cl(bg,3.4)) if c_=='#' else DARK if c_=='k' else cl(bg,.4)
        return p
    for i,(w,h) in enumerate(((28,12),(26,18),(22,22),(18,26),(12,28))): o=(-w/2,16-h/2,-2); z=(w,h,4); C(f'd{i}','t',o,z,pt(o,z),-.02*i)
    # 매달린 보라 리본
    C('ring','t',(-2,29,-1),(4,4,2),lambda f,x,y,w,h: None if f in('north','south') and 0<x<3 and 0<y<3 else cl(GO,3)); 
    for s in(1,-1): G(f'rb{s}','t',(0,33,0),(0,0,s*16)); C(f'rb{s}',f'rb{s}',(-2.5,32,-.5+s*.2),(5,11,1),lambda f,x,y,w,h: cl(GO,3.2) if x in(0,4) else cl(ramp('2c1450 4a2484 6c38bc 9058e0 b88cff'),round(2.4+SH[f]*.5+(y%4==0)*.7)),0,share='rb')
    m.anim=dict(idle=dict(length=4,tracks=dict(t={R:[[0,0,0,0],[4,0,360,0]]}))); m.save(OUT)

if __name__=='__main__':
    for v in(1,10,25): crown(v)
    mask(1); mask(25); eye(); wings()
    for k in FL: soul(k)
    token()
