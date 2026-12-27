"""특별한 꽃 세 송이와 전투에서 피는 꽃의 모델. 실행: python3 blooms.py <결과 폴더>
두 배 촘촘한 픽셀이라 게임에서는 0.5배로 그린다. 앞은 -Z.
동작 open은 0초가 봉오리, 1초가 활짝 핀 모습이고, idle(4초)은 그 위에 더해서 튼다."""
import sys,os
from flowers import *
from flowers import petal as leafpetal
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'; os.makedirs(OUT,exist_ok=True); TAU=math.tau
WIDE=lambda t:min(1,.46+1.15*t)*math.sqrt(max(.1,1-max(0,(t-.7)/.36)**2.6))
BOAT=lambda t:min(1,.5+1.3*t)*max(.1,1-max(0,(t-.4)/.62)**1.7)
def loop(f,L=4,n=16): return [[round(L*i/n,3),*[round(v,2) for v in f(i/n*TAU)]] for i in range(n+1)]
def velvet(pal,rim,W,vein,seed=0,ruffle=True):
    """벨벳 꽃잎: 어두운 밑동에서 밝은 끝으로, 갈라지는 잎맥 가운데 몇 가닥만 빛난다"""
    r=random.Random(seed); cut=[r.random() for _ in range(64)]
    def q(X,t,hw,y,tot):
        d=abs(X); e=min(hw-d,tot-y); i=int(y); a=d/max(1,W/2)
        if e<1 and t>.25: return rim[1+(i+int(X+40))%2] if cut[(i*3+int(X+40))%64]>.07 else lit(rim[3])
        if e<2 and t>.35: return cl(pal,len(pal)-1.6)
        v=.3+(len(pal)-1.8)*t**.8+.5*(1-a); rib=abs((a*3.1*(1.25-.35*t)+.12*math.sin(y*.5))%1-.5)
        if d<.8 and t<.72: return vein[0][:3]+(1,.8*(1-t)) if i%5 else cl(pal,v+1.4)
        if rib<.09: return vein[0][:3]+(1,.55) if (i+int(X+40))%7==0 and t>.3 else cl(pal,v-1.5)
        if rib<.2: v+=.6
        if ruffle and t>.6 and (int(a*6)+i)%5==0: v-=.7
        return cl(pal,round(v+(.5 if cut[(int(X+40)*5+i*3)%64]>.82 else 0)))
    return q
def pearl(pal,rim,W):
    """옅은 꽃잎: 밑동의 금빛이 하얗게 풀리고 끝이 물빛으로 물든다"""
    def q(X,t,hw,y,tot):
        d=abs(X); e=min(hw-d,tot-y); k=int(X+40)*5+int(y)*3; a=d/max(1,W/2)
        if e<1 and t>.3: return rim[2 if k%4 else 3]
        n=len(pal)-1; v=t*n
        rib=abs((a*2.6*(1.3-.4*t))%1-.5); v+=(-.55 if rib<.1 else 0)+(.35 if k%11<2 else 0)
        c=cl(pal,round(v)); return pal[0][:3]+(1,.9) if d<.8 and t<.6 and int(y)%4 else lit(c) if t<.2 else c[:3]+(1,.3)
    return q
def stalk(m,h,pal,w,bends,name='s',parent='b',at=(0,0,0)):
    """마디마다 휘는 줄기. bends는 마디의 각도"""
    par=parent; L=h/len(bends); out=[]
    for i,(bx,bz) in enumerate(bends):
        g=f'{name}{i}'; m.G(g,par,(at[0],at[1]+i*L,at[2]),(bx,0,bz)); w_=max(2,w-(i>=len(bends)*.6)); m.C(g,g,(at[0]-w_/2,at[1]+i*L-.3,at[2]-w_/2),(w_,round(L+.6),w_),lambda f,X,Y,W,H: cl(pal,1.4+(X%3==0)*.9-(f in('south','west'))*.7+(.8 if (Y*3+X*2)%7==0 else 0)),.01*(i%2),share=f'{name}{w_}'); out.append(g); par=g
    return out
def leaves(m,tr,spec,pal,parent='b',shape=POINT,LL=7,W=10,share='lf',vein=None):
    """줄기 잎. spec은 (높이, 방향, 처음 기울기, 휘는 정도)"""
    paint=vein or (lambda X,t,hw,y,tot: cl(pal,(4 if abs(X)<.8 else 2.4+1.2*t+(abs(((abs(X)-y*.8)*.45)%1-.5)<.14)*1.1-(hw-abs(X)<1)*1.6)))
    for i,(y,a,t0,b) in enumerate(spec):
        ns=leafpetal(m,f'{share}{i}',parent,(0,y,0),a,3,LL,W,shape,paint,share,depth=1,cup=1)
        for n_,x in zip(ns,(t0,b,b)): g=next(q for q in m.groups if q['name']==n_); g['rot']=(x,g['rot'][1],0)
def filaments(m,tr,parent,c,n,rad,pal,tip,L=6,shut=4,op=(-80,10,30,34),off=0,key='fl',drop=True):
    """길게 휘어 올라가는 꽃술. 끝에 이슬이 달린다"""
    for i in range(n):
        a=360/n*i+off; par=parent; x,z=c[0]-rad*sinr(a),c[2]-rad*cosr(a); y=c[1]
        for j in range(4):
            g=f'{key}{i}_{j}'; m.G(g,par,(x,y,z),(0,a if j==0 else 0,0)); m.C(g,g,(x-.5,y,z-.5),(1,L,1),lambda f,X,Y,W,H,j=j: cl(pal,1.2+j*.8+(Y%3==0)*.5),0,share=f'{key}{j}'); par=g; y+=L
            tr[g]={R:keys((0,-shut if j==0 else 0,0,0),(.25,-shut if j==0 else 0,0,0),(1,op[j]+3*math.sin(i*2.1+j),0,4*math.sin(i*1.7) if j==0 else 0))}
        m.C(f'{key}{i}t',par,(x-1,y-.5,z-1),(2,3,2),lambda f,X,Y,W,H: lit(tip[3 if f=='up' or X+Y==0 else 2 if Y<2 else 1]),0,share=key+'t')
        if drop and i%2==0: m.C(f'{key}{i}d',par,(x-.5,y+2.4,z-.5),(1,2,1),lambda f,X,Y,W,H: lit(tip[1]),0,share=key+'d')

# ==== 핏빛 꽃 ====
BL=ramp('22030e 38051a 5c0820 860e28 b01830 d02c3c e85450'); BI=ramp('38040f 6c081e 9c1028 c81e34 e83c40 ff7058'); BR=ramp('4c0616 d83440 f05c54 ff9878'); BV=ramp('ff4a3c ffa060'); BS=ramp('180a10 2c121a 441c24 602a30 84403c'); BG=ramp('ff3040 ff7048 ffb850 ffe890 fffbe0'); GL=ramp('1c1014 32181c 4c2424 6c3430 9c5040')
def blood(name='flower_blood',head=False):
    m=Model(name,512,512,seed=4); m.G('b',None,(0,0,0)); tr={}; idle={}; hy=0 if head else 30; par='b'
    if not head:
        ss=stalk(m,30,BS,4,[(0,0),(3,2),(-4,-3),(-2,2),(4,-1)]); par=ss[-1]
        leaves(m,tr,[(3,20,-58,-20),(5,140,-50,-24),(4,262,-62,-18),(11,80,-40,-26),(13,205,-44,-26)],GL,LL=8,W=12)
        for i in range(3): a=i*120+50; g=f'dp{i}'; m.G(g,'b',(0,0,0),(0,a,0)); m.C(g,g,(-2,0,-17-i*3),(4,1,3),lambda f,X,Y,W,H: lit(BI[3]) if f=='up' and X==1 else BI[2],0,share='pud')
    c=(0,hy,0); m.G('h',par,c); m.C('cal','h',(-3,hy-3,-3),(6,4,6),lambda f,X,Y,W,H: cl(BS,2+(X+Y)%2),0)
    ring(m,tr,'k','h',(0,hy-1,0),6,3,18,3,5,7,POINT,lambda X,t,hw,y,tot: cl(GL,1+3*t+(abs(X)<.8)),(30,8,0),(118,140,150),depth=1,cup=0)
    # 바깥에서 안으로 네 겹. 바깥 꽃잎은 뒤로 크게 젖혀져 물결친다
    ring(m,tr,'o','h',c,7,4.4,0,4,8,19,WIDE,velvet(BL,BR,19,BV,1),(30,2,-24,-44),(70,96,112,96),0,split=True)
    ring(m,tr,'q','h',(0,hy+.6,0),7,4,26,4,7,16,WIDE,velvet(BL[1:],BR,16,BV,2),(26,0,-22,-40),(52,72,84,66),.05,split=True)
    ring(m,tr,'m','h',(0,hy+1,0),6,3.4,12,3,7,14,ROUND,velvet(BI,BR,14,BV,3),(20,-4,-34),(34,46,34),.1,split=True)
    ring(m,tr,'i','h',(0,hy+1.4,0),5,2.8,40,3,6,11,ROUND,velvet(BI,BR,11,BV,5),(14,-8,-30),(20,24,4),.16)
    # 심장: 두근거리는 붉은 씨방
    m.G('hrt','h',(0,hy+6,0)); 
    for i in(0,1,2): r=(3,4,3)[i]; m.G(f'hr{i}','hrt',(0,hy+6,0),(0,45*(i%2),0)); m.C(f'hr{i}',f'hr{i}',(-r,hy+3+i*3,-r),(2*r,4,2*r),lambda f,X,Y,W,H,i=i: lit(BG[3 if (X*2+Y*3+i)%7==0 else 1 if (X+Y)%3 else 0]) if (X*3+Y*2+i)%5<3 else BL[3],.02*i)
    filaments(m,tr,'h',(0,hy+3,0),11,2.6,ramp('a01428 e03040 ff6450 ffa468'),BG,L=11,off=8)
    beat=lambda u:(lambda s:(s,s*1.04,s))(1+.16*max(0,math.sin(u*4))**6+.1*max(0,math.sin(u*4-.9))**8)
    idle['hrt']={S:loop(beat,n=48)}; idle['h']={R:loop(lambda u:(2.4*math.sin(u),0,2*math.sin(u+1)))}
    for i in range(7): idle[f'o{i}_2']={R:loop(lambda u,i=i:(4*math.sin(u*2+i*.9),0,0))}; idle[f'o{i}_3']={R:loop(lambda u,i=i:(7*math.sin(u*2+i*.9-.8),0,0))}
    for i in range(11): idle[f'fl{i}_1']={R:loop(lambda u,i=i:(4*math.sin(u+i*1.3),0,3*math.sin(u+i)))}; idle[f'fl{i}_3']={R:loop(lambda u,i=i:(6*math.sin(u*2+i*1.3),0,0))}
    m.anim=dict(open=dict(length=1,tracks=tr),idle=dict(length=4,tracks=idle)); m.save(OUT)

# ==== 용서의 꽃 ====
WH=ramp('ffd98c fff0c4 fffaf0 ffffff f4fbff d8f0fc b4e0f8'); WI=ramp('ffc860 ffe4a0 fff6dc ffffff fff8f4 ffe4ec ffd0e0'); WR=ramp('88c8e8 a8dcf4 d0f0ff ffffff'); WQ=ramp('f0a8c4 ffc4d8 ffe0ec ffffff'); PAD=ramp('144038 1c5848 28785c 40a074 70c894 b0ecb8'); GG=ramp('d89020 f8bc38 ffe070 fff4b4 ffffff')
WF=dict(p=(ramp('8c1420 c82030 f04848 ff8070'),ramp('201014 382028 582c34')),d=(ramp('b8c0d0 e0e8f4 ffffff ffffff'),ramp('c88018 f8c030 ffe880')),c=(ramp('1c48a0 2c70dc 50a0ff 98d0ff'),ramp('142860 204090 3868c8')),y=(ramp('d08c10 f4bc20 ffdc48 fff4a0'),ramp('b06808 e8a010 ffd040')))
def mercy():
    m=Model('flower_mercy',512,512,seed=6); m.G('b',None,(0,0,0)); tr={}; idle={}
    # 둥근 잎 여섯: 가장자리가 들린 수련 잎
    pad=lambda X,t,hw,y,tot: cl(PAD,(4.4 if abs(X)<.8 or abs((abs(X)/max(1,y+3)*3.1)%1-.5)<.07 else 1.6+1.8*t-(min(hw-abs(X),tot-y)<1)*-1.6))
    for i in range(6):
        ns=leafpetal(m,f'pd{i}','b',(0,1.2+.5*(i%2),0),i*60+30,3,10,20,ROUND,pad,'pd',depth=1,cup=1)
        for n_,x in zip(ns,(-84,-8,14)): g=next(q for q in m.groups if q['name']==n_); g['rot']=(x,g['rot'][1],0)
    m.G('h','b',(0,5,0)); m.C('neck','b',(-3,0,-3),(6,6,6),lambda f,X,Y,W,H: cl(PAD,2+(X%2)),0); c=(0,5,0)
    ring(m,tr,'o','h',c,9,5,0,3,10,14,BOAT,pearl(WH,WR,14),(26,0,-30),(74,66,50),0)
    ring(m,tr,'q','h',(0,6,0),8,4.4,22,3,10,13,BOAT,pearl(WH,WR,13),(22,-2,-28),(54,46,30),.05)
    ring(m,tr,'m','h',(0,7,0),7,3.8,8,3,9,12,BOAT,pearl(WI,WQ,12),(16,-4,-26),(34,26,10),.1)
    ring(m,tr,'i','h',(0,8,0),5,3,30,3,7,9,BOAT,pearl(WI,WQ,9),(8,-6,-22),(17,6,-12),.16)
    # 가운데: 두 손으로 감싼 듯한 빛
    m.G('orb','h',(0,34,0))
    for i in(0,1,2): r=(2,3,2)[i]; m.G(f'or{i}','orb',(0,34,0),(0,45*(i%2),0)); m.C(f'or{i}',f'or{i}',(-r,31+i*2,-r),(2*r,2,2*r),lambda f,X,Y,W,H: lit(GG[3 if (X+Y)%3 else 2]),.02*i)
    seed(m,'h',(0,8,0),4,5,GG); stamens(m,tr,'h',(0,12,0),12,3.6,6,GG,GG[1],30)
    # 둘레의 들꽃 넷씩: 클로리스를 잠재우려고 심은 꽃들
    order='pdcypdcyd'
    for i,k in enumerate(order):
        a=i*40+12; R_=26+4*(i%2); x,z=-R_*sinr(a),-R_*cosr(a); A,B=WF[k]; h=6+(i*5)%4; g=f'w{i}'; m.G(g,'b',(x,0,z),(-14,a,0)); m.C(g+'s',g,(x-.5,0,z-.5),(1,h,1),lambda f,X,Y,W,H: cl(PAD,2+Y%2),0,share=f'ws{h}'); f_=g+'f'; m.G(f_,g,(x,h,z),(-28,0,0))
        n=8 if k=='d' else 6 if k!='p' else 5
        for layer in((0,1) if k!='d' else (0,)):
            for j in range(n):
                q=f'{g}p{layer}{j}'; m.G(q,f_,(x,h,z),(-(78-34*layer),360/n*(j+.5*layer),0)); w=2 if n>5 else 3; l=5-layer; m.C(q,q,(x-w/2,h+1,z-.5),(w,l,1),lambda f,X,Y,W,H,A=A: cl(A,3-Y*.8+(X==0)*.3),0,share=f'wp{k}{layer}')
        m.C(f_+'c',f_,(x-1.5,h+.4,z-1.5),(3,2,3),lambda f,X,Y,W,H,B=B: cl(B,2-(X+Y)%2),0,share=f'wc{k}')
        tr[f_]={S:keys((0,.2,.2,.2),(.3+.05*i,.2,.2,.2),(min(1,.6+.05*i),1.1,1.1,1.1),(1,1,1,1))}; idle[g]={R:loop(lambda u,i=i:(3*math.sin(u+i),0,3*math.sin(u+i*1.7)))}
    idle['orb']={P:loop(lambda u:(0,1.6*math.sin(u),0)),R:loop(lambda u:(0,u/TAU*180,0)),S:loop(lambda u:(1+.1*math.sin(u*2),)*3)}
    for key,n,am in(('o',9,2.4),('q',8,2),('m',7,1.6)): 
        for i in range(n): idle[f'{key}{i}_0']={R:loop(lambda u,am=am,i=i:(am*math.sin(u),0,0))}; idle[f'{key}{i}_2']={R:loop(lambda u,am=am,i=i:(am*1.6*math.sin(u-.7),0,0))}
    m.anim=dict(open=dict(length=1,tracks=tr),idle=dict(length=4,tracks=idle)); m.save(OUT)

# ==== 남겨진 꽃: 고개 숙인 드레스 ====
BABY=dict(rage=('30040e 6c0c20 a81830 dc3444 fc7864 ffd4b0','ffb050 ffd888 fff0c0 ffffff'),red=('7c1430 b8284c e85070 ff8ca0 ffc4cc ffeaea','ffb0b8 ffd8dc fff4f0 ffffff'),gold=('a86410 dc9420 fcc43c ffdf78 fff2b8 fffce8','ffc030 ffe070 fff6c0 ffffff'),wood=('24583c 388050 60b070 9cd890 d0f4b4 f4ffe4','ffb8d0 ffd8e4 fff0f4 ffffff'),
    wither=('181222 2c2238 44345a 645080 8c74ac bca4d0','7c3cb0 b070f0 e0c0ff ffffff'),all=('d05078 f08c70 f8d070 9cdc90 7cc0f4 c4a0f8','ffffff fff4f8 ffffff ffffff'))
def left(skin):
    pal,rim=map(ramp,BABY[skin]); g=ramp('1c1a24 2e2a38 443e50 645c70 8c8498') if skin=='wither' else ramp('184830 246844 38905c 60b87c 9ce0a0'); GLOW=ramp('9048e0 c890ff ecd4ff ffffff ffffff') if skin=='wither' else GG
    m=Model('flower_left_'+skin,256,256,seed=9); m.G('b',None,(0,0,0)); tr={}; idle={}
    ss=stalk(m,72,g,3,[(-12,0),(-4,2),(2,2),(8,-2),(34,-2),(48,0),(50,0),(40,0)])
    leaves(m,tr,[(1,40,-38,-22),(1,165,-46,-20),(1,285,-34,-26)],g,LL=8,W=9)
    # 작은 봉오리 하나가 곁에서 올라온다
    b=stalk(m,14,g,2,[(0,-20),(4,8),(20,10)],'t',ss[1],(0,10,0)); m.G('bud',b[-1],(0,24,0),(30,0,0))
    skirt=lambda P,W,k: (lambda X,t,hw,y,tot: rim[1+(int(X+40)+int(y))%2] if min(hw-abs(X),tot-y)<1 and t>.4 else (lambda c: c[:3]+(1,.18))(cl(P,(t*(len(P)-1.2) if skin!='all' else (t*2.2+k)%6)+(-.8 if abs((abs(X)/max(1,W/2)*2.4)%1-.5)<.12 else 0)+(.6 if abs(X)<.8 else 0))))
    ring(m,{},'bd','bud',(0,24,0),4,1.2,0,2,4,5,BOAT,skirt(pal,5,0),(10,-14),(10,-14),depth=1,cup=0)
    for i in range(4): next(q for q in m.groups if q['name']==f'bd{i}_0')['rot']=(-10,90*i,0); next(q for q in m.groups if q['name']==f'bd{i}_1')['rot']=(16,0,0)
    # 고개 숙인 꽃. 뼈 h의 +Y가 꽃이 벌어지는 쪽이다
    y=72; m.G('h',ss[-1],(0,y,0),(10,0,0)); m.C('cap','h',(-2.5,y-1,-2.5),(5,4,5),lambda f,X,Y,W,H: cl(g,2+(X%2)+(f=='down')),0)
    ring(m,tr,'k','h',(0,y+1,0),5,2.4,10,2,4,5,POINT,lambda X,t,hw,yy,tot: cl(g,1.6+2*t+(abs(X)<.8)),(24,10),(62,96),depth=1,cup=0)
    ring(m,tr,'o','h',(0,y+2,0),6,2.8,0,3,8,13,WIDE,skirt(pal,13,0),(14,0,-16),(19,21,44),0,split=True)
    ring(m,tr,'m','h',(0,y+2.4,0),6,2.4,30,3,7,10,ROUND,skirt(pal[1:] if skin!='all' else pal[2:]+pal[:2],10,2),(10,-2,-14),(18,20,40),.08)
    ring(m,tr,'i','h',(0,y+2.8,0),5,1.8,12,2,7,7,ROUND,skirt(pal[2:] if skin!='all' else pal[4:]+pal[:4],7,4),(6,-8),(10,14),.14)
    # 치맛자락 속의 이슬 빛: 물려줄 힘
    m.G('tear','h',(0,y+6,0)); m.C('th','tear',(-.5,y+4,-.5),(1,20,1),lambda f,X,Y,W,H: GLOW[1],0)
    for i,(r,h) in enumerate(((1,1),(2,3),(3,4),(2,2))): yy=y+24+sum((1,3,4,2)[:i]); m.C(f'te{i}','tear',(-r,yy,-r),(2*r,h,2*r),lambda f,X,Y,W,H: lit(GLOW[4 if X==1 and Y<2 else 3 if (X+Y)%2 else 2]),0)
    # 어깨의 리본 잎
    for q in(0,1):
        s=1 if q else -1; ns=leafpetal(m,f'rb{q}','h',(0,y+1,0),s*90,2,6,6,BOAT,lambda X,t,hw,yy,tot: rim[min(3,int(1+2*t))][:3]+(1,.25) if abs(X)>.8 else pal[2],'rb',depth=1,cup=0)
        for n_,x in zip(ns,(-96,30)): k=next(p for p in m.groups if p['name']==n_); k['rot']=(x,k['rot'][1],0)
        idle[f'rb{q}_0']={R:loop(lambda u,s=s:(8*math.sin(u*2),0,0))}
    for i in range(5): a=i*72+20; R_=11+3*(i%2); g_=f'fp{i}'; m.G(g_,'b',(0,0,0),(0,a,0)); m.C(g_,g_,(-2,.1,-R_-2),(4,1,4),lambda f,X,Y,W,H: None if X in(0,3) and Y in(0,3) and f in('up','down') else cl(pal,2+(X+Y)%3),0,share='fp')
    for j,s_ in enumerate(ss[3:]): idle[s_]={R:loop(lambda u,j=j:(2.4*math.sin(u-j*.5),0,1.6*math.sin(u-j*.5+1)))}
    idle['h']={R:loop(lambda u:(5*math.sin(u-2),0,5*math.sin(u-1)))}; idle['tear']={R:loop(lambda u:(7*math.sin(u-2.8),0,7*math.sin(u-1.8)))}
    for i in range(6): idle[f'o{i}_2']={R:loop(lambda u,i=i:(5*math.sin(u-2.6+i*.4),0,0))}
    m.anim=dict(open=dict(length=1,tracks=tr),idle=dict(length=4,tracks=idle)); m.save(OUT)

# ==== 적의 몸에 피는 꽃 ====
def mark(skin):
    red=skin=='red'; A,R_,V_=(BI,BR,BV) if red else (ramp('9c2860 cc4488 f070ac ff9cc8 ffc8e0 ffe8f0'),ramp('b03870 ffc4dc ffe4f0 ffffff'),ramp('ff70b0 ffd8a0'))
    m=Model('mark_'+skin,256,256,seed=3); m.G('b',None,(0,0,0)); tr={}
    ring(m,tr,'k','b',(0,0,0),5,1.6,18,2,4,4,POINT,lambda X,t,hw,y,tot: cl(GL if red else GR,1.5+2*t),(40,20),(96,116),depth=1,cup=0)
    ring(m,tr,'o','b',(0,0,0),6,2,0,3,5,10,WIDE,velvet(A,R_,10,V_,1),(26,0,-30),(66,78,82),0,split=True)
    ring(m,tr,'m','b',(0,.6,0),5,1.8,30,2,6,8,ROUND,velvet(A[1:],R_,8,V_,2),(16,-14),(40,40),.1)
    ring(m,tr,'i','b',(0,1,0),4,1.2,10,2,4,5,ROUND,velvet(A[1:],R_,5,V_,3),(8,-10),(16,6),.2)
    seed(m,'b',(0,1,0),2,4,BG if red else GD); m.anim=dict(open=dict(length=1,tracks=tr)); m.save(OUT)
if __name__=='__main__':
    blood(); blood('burst_blood',True); mercy(); [left(k) for k in BABY]; mark('red'); mark('pink')
    # 흩날리는 꽃잎 세 가지: 흰 바탕이라 장면에서 색을 입힌다
    for k,(L_,W_,sp) in enumerate(((5,9,True),(4,10,False),(6,7,True))):
        m=Model('petal_'+'abc'[k],64,64,seed=k); m.G('b',None,(0,0,0)); g=ramp('9c9ca4 c8c8cc e6e6e8 f8f8f8 ffffff'); n0=len(m.groups)
        leafpetal(m,'p','b',(0,-L_*1.5,0),0,3,L_ if L_%2==0 else L_+1,W_,(WIDE,ROUND,BOAT)[k],lambda X,t,hw,y,tot: cl(g,1+3.2*t-(abs((abs(X)/max(1,hw)*1.8)%1-.5)<.14)*.9+(abs(X)<.8)*.6),'p',depth=1,cup=1,split=sp)
        for q,x in zip(m.groups[n0:],(-14,20,24)): q['rot']=(x,0,6)
        m.save(OUT)
