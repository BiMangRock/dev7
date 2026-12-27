"""도안에 쓰는 꽃 모델 묶음: 작약, 불씨 꽃, 검은 장미, 들꽃 세 가지, 가시덩굴 마디, 나비 고치. 실행: python3 flowers.py <결과 폴더>
나비 이동의 꽃(moth_flower.py)과 같은 방식이다. 꽃잎은 두께가 있는 상자를 층층이 쌓고, 마디마다 휘며, 잎맥과 테두리 무늬가 있다.
동작 open은 0이 봉오리, 1이 활짝 핀 모습이다."""
import sys,os,math,random
from boxkit import *
from wither2 import BK,TH,PK,sm,keys
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'; R='rotation';S='scale';P='position'
GR=ramp('123c28 1c5c38 2c8048 58ac60 98d880'); DG=ramp('1c1c1c 34302c 4c443c 6c6050 8c7c64'); GD=ramp('8c5418 d08c28 f8c040 ffe488 fffbe0'); EM=ramp('b02c08 f06010 ffa030 ffe080 fffae0'); TWIG=ramp('14101c 241a30 382a44 544058 78607c')
cosr=lambda a:math.cos(math.radians(a)); sinr=lambda a:math.sin(math.radians(a))

# ---- 꽃잎의 모양 (0 밑동 ~ 1 끝의 폭 비율) ----
ROUND=lambda t:min(1,.4+1.2*t)*math.sqrt(max(.06,1-max(0,(t-.62)/.42)**2.4))
POINT=lambda t:min(1,.42+1.7*t)*max(.12,1-max(0,(t-.42)/.6)**1.5)
SPOON=lambda t:min(1,.34+.9*t)*math.sqrt(max(.1,1-max(0,(t-.78)/.26)**2.5))
# ---- 꽃잎의 그림. hw는 그 높이의 반폭 ----
def silk(pal,rim,W,seed=0,glow=False,ribs=3.2):
    """생생한 꽃잎: 짙은 밑동, 옅은 끝, 부챗살 잎맥, 테두리"""
    L=lit if glow else (lambda c:c)
    def q(X,t,hw,y,tot):
        e=min(hw-abs(X),tot-y); a=X/max(1,W/2)
        if e<1 and t>.28: return L(rim[2 if (int(y)+int(X+40))%4 else 3])
        if e<2 and t>.4: return cl(pal,1+2*t)
        v=.4+(len(pal)-1.5)*t**.75+.6*(1-abs(a)); rib=abs((a*ribs*(1.3-.4*t))%1-.5)
        if abs(X)<.8 and t<.85: return cl(pal,v-1.6)
        if rib<.1: v-=1.3
        elif rib<.2: v+=.6
        return cl(pal,round(v+(.45 if (int(X+40)*5+int(y)*3)%11<2 else 0)))
    return q
def char(pal,W,seed,hot):
    """숯이 된 꽃잎: 갈라진 금을 따라 불씨가 번진다. hot이 아니면 식은 재"""
    rn=random.Random(seed); cut=[rn.random() for _ in range(64)]
    def q(X,t,hw,y,tot):
        i,j=int(X+40),int(y); e=min(hw-abs(X),tot-y); k=abs(math.sin(X*.75+math.sin(y*.55+seed)*1.5)); k2=abs(math.sin(y*.62+math.sin(X*.8+seed)*1.2))
        if e<1: return (lit(EM[3 if cut[(i*3+j)%64]>.7 else 2]) if hot else pal[4]) if t>.25 else pal[1]
        if e<2: return (lit(EM[1]) if hot else pal[3]) if t>.3 and cut[(i+j*5)%64]>.25 else pal[1]
        if min(k,k2)<.1: return (lit(EM[min(4,int(1+2.6*t+cut[(i*7+j)%64]))]) if hot else pal[0])
        if abs(X)<.8: return lit(EM[2]) if hot else pal[1]
        return cl(pal,1+1.6*t+cut[(i*5+j*11)%64]*.9)
    return q
def petal(m,name,parent,at,yaw,segs,L,W,prof,q,share,depth=2,cup=1,rows=2,split=False,pivot_tilt=0):
    x0,y0,z0=at; tot=segs*L; par=parent; out=[]; half=L/rows
    for j in range(segs):
        g=f'{name}_{j}'; m.G(g,par,(x0,y0+j*L,z0),(0,yaw if j==0 else 0,0)); out.append(g); par=g
        for h in range(rows):
            y=j*L+h*half; t=(y+half/2)/tot; w=max(2,2*round(W/2*prof(t))); last=j==segs-1 and h==rows-1; side=0 if w<8 or not cup else max(2,2*round(w/8)); mid=w-2*side; H=int(half)+(0 if last else 1)
            def face(cx,cw,y=y,H=H,w=w):
                def p(f,X,Y,fw,fh):
                    if f in('up','down','east','west'): c=q(w/2-2.6 if w>5 else 0,min(.9,(y+H/2)/tot),w/2,y+H/2,tot+4); return tuple(int(k*(.6 if depth==1 else .88)) for k in c[:3])
                    X=fw-1-X if f=='north' else X; T=y+H-Y-.5; c=q(cx-cw/2+X+.5,min(.995,T/tot),w/2,min(tot-.3,T),tot); return c if f=='south' or len(c)==4 else tuple(int(k*.74) for k in c)
                return p
            parts=[(0,mid,0)]+([(-(mid+side)/2,side,cup),((mid+side)/2,side,cup)] if side else [])
            if last and split and w>=8: parts=[(-w/4-.5,w//2-1,0),(w/4+.5,w//2-1,0)]
            for i,(cx,cw,dz) in enumerate(parts): m.C(f'{g}{h}{i}',g,(x0+cx-cw/2,y0+y,z0-depth/2+dz),(int(cw),H,depth),face(cx,cw),.02*(h+1)-.03*(j%2),share=f'{share}{j}{h}{i}')
    return out
def ring(m,tr,key,parent,c,n,rad,off,segs,L,W,prof,q,shut,opened,late=0,**kw):
    """꽃잎을 둘러 세우고 open 동작을 만든다. 각도는 똑바로 선 데서 바깥으로 벌어진 정도이고, 마디마다 잇달아 휜다"""
    d=lambda s,j:-(s[j]-(s[j-1] if j else 0))
    for i in range(n):
        a=360/n*i+off; wob=5*math.sin(i*2.3+len(key)); ns=petal(m,f'{key}{i}',parent,(c[0]-rad*sinr(a),c[1],c[2]-rad*cosr(a)),a,segs,L,W,prof,q,key,**kw)
        for j,g in enumerate(ns): s,o=d(shut,j),d(opened,j)-(wob if j==0 else wob*.5); tr[g]={R:keys((0,s,0,12 if j==0 else 0),(late,s,0,12 if j==0 else 0),(min(1,late+.75),o-4,0,0),(1,o,0,0))}
def stem(m,h,pal,w=3,leaves=2,thorn=False,LW=9,LL=9):
    m.C('stem','b',(-w/2,0,-w/2),(w,h,w),lambda f,X,Y,W,H: cl(pal,1.2+(X%3==0)+(.7 if (Y*3+X)%7==0 else 0)+(f=='south')*.6),0)
    vein=lambda X,t,hw,y,tot: cl(pal,(3 if abs(X)<.8 else 2+(abs(((abs(X)-y*.8)*.5)%1-.5)<.16)*1-(hw-abs(X)<1)*1.2))
    for i in range(leaves):
        ns=petal(m,f'lf{i}','b',(0,2+i*3,0),i*150+35,3,LL-LL%2 if LL%2==0 else LL-1,LW,POINT,vein,'lf',depth=1,cup=0)
        for g,x in zip(ns,(-52,-24,-22)): k=next(q for q in m.groups if q['name']==g); k['rot']=(x,k['rot'][1],0)
    if thorn:
        for i in range(4): a=i*100; m.G(f'th{i}','b',(0,3+i*(h-5)/4,0),(-62,a,0)); m.C(f'th{i}',f'th{i}',(-.5,3+i*(h-5)/4,-.5),(1,5,1),lambda f,X,Y,W,H: cl(TH,4-Y),0,share='th')
def stamens(m,tr,parent,c,n,rad,h,pal,rod,tilt=26,glow=True):
    for i in range(n):
        a=360/n*i+9; hh=h+i%3*2; g=f'sm{i}'; at=(c[0]-rad*sinr(a),c[1],c[2]-rad*cosr(a)); m.G(g,parent,at,(0,a,0)); m.C(g,g,(at[0]-.5,at[1],at[2]-.5),(1,hh,1),lambda f,X,Y,w,h_: rod,0,share=f'sm{hh}'); m.C(g+'h',g,(at[0]-1,at[1]+hh-.5,at[2]-1),(2,2,2),lambda f,X,Y,w,h_: (lit if glow else lambda q:q)(pal[4 if f=='up' else 3 if (X+Y)%2 else 2]),0,share='smh'); tr[g]={R:keys((0,-3,0,0),(.5,-3,0,0),(1,-tilt-i%2*10,0,0)),S:keys((0,.6,.3,.6),(.45,.6,.3,.6),(.9,1,1,1),(1,1,1,1))}
def seed(m,parent,c,r,h,pal,glow=True): 
    for i in(0,1): m.G(f'sd{i}',parent,c,(0,45*i,0)); m.C(f'sd{i}',f'sd{i}',(c[0]-r+i,c[1]-1,c[2]-r+i),(2*(r-i),h-i,2*(r-i)),lambda f,X,Y,W,H: (lit(pal[3]) if glow else pal[3]) if f=='up' and (X*2+Y*3)%5==0 else pal[2] if (X+Y)%2 else pal[1],0)

def peony(name='peony',pal='982458 c03874 dc5890 f07ca8 f8a0bc fcc4d0 ffe4e4',inn='a82c60 d04c80 ec78a0 fca4bc ffccd4 ffeee8'):
    A,B=ramp(pal),ramp(inn); m=Model(name,256,256,seed=2); m.G('b',None,(0,0,0)); tr={}; stem(m,16,GR,3,3); c=(0,17,0); m.G('h','b',c); seed(m,'h',c,4,4,GD)
    vein=lambda X,t,hw,y,tot: cl(GR,1+2*t+(abs(X)<.8))
    ring(m,tr,'s','h',(0,16,0),5,3,20,2,6,6,POINT,vein,(48,20),(112,128),depth=1,cup=0)
    ring(m,tr,'o','h',c,7,4,0,3,8,16,ROUND,silk(A,GD,16),(36,2,-40),(70,86,70),0,split=True)
    ring(m,tr,'m','h',(0,18,0),6,3.6,28,3,6,13,ROUND,silk(A,GD,13),(28,0,-36),(42,56,40),.08,split=True)
    ring(m,tr,'i','h',(0,18.5,0),5,2.6,10,2,7,10,ROUND,silk(B,GD,10),(18,-14),(20,18),.15)
    stamens(m,tr,'h',(0,19,0),8,2.4,7,GD,B[3]); m.anim=dict(open=dict(length=1,tracks=tr)); m.save(OUT)
def ember(name,hot):
    CH=ramp('181214 2c2022 443234 604848 807068') if hot else ramp('2c2828 443c3c 605654 80746c a09488'); m=Model(name,256,256,seed=5); m.G('b',None,(0,0,0)); tr={}; stem(m,16,DG,3,2,True,8,7 if 0 else 8); c=(0,17,0); m.G('h','b',c); seed(m,'h',c,4,6,EM if hot else CH,hot)
    ring(m,tr,'s','h',(0,16,0),6,3,10,2,6,5,POINT,char(CH,5,9,False),(50,20),(118,140),depth=1,cup=0)
    ring(m,tr,'o','h',c,8,4,0,3,9,12,POINT,char(CH,12,1,hot),(36,4,-38),(68,80,54))
    ring(m,tr,'m','h',(0,18,0),7,3.4,24,3,7,10,POINT,char(CH,10,4,hot),(26,0,-34),(40,50,26),.08)
    ring(m,tr,'i','h',(0,18.5,0),5,2.4,8,2,7,7,POINT,char(CH,7,7,hot),(16,-16),(18,8),.15)
    stamens(m,tr,'h',(0,20,0),7,2.2,8,EM if hot else CH,EM[1] if hot else CH[2],24,hot); m.anim=dict(open=dict(length=1,tracks=tr)); m.save(OUT)
def rose():
    A=ramp('100816 22102c 3a1a40 5c2854 84386c b04c84'); B=ramp('3c0c2c 6c1844 a02860 d84480 ff78a8 ffc0d4'); G=ramp('8c1848 e02c70 ff5c98 ffb0cc'); m=Model('rose_dark',256,256,seed=8); m.G('b',None,(0,0,0)); tr={}; c=(0,2,0); m.G('h','b',c); seed(m,'h',c,3,4,B)
    ring(m,tr,'s','h',(0,1,0),5,2.4,16,2,6,5,POINT,lambda X,t,hw,y,tot: cl(TWIG,1+3*t+(abs(X)<.8)),(50,20),(116,136),depth=1,cup=0)
    ring(m,tr,'o','h',c,6,3.4,0,3,7,14,ROUND,silk(A,G,14,0,True),(38,4,-42),(72,92,96))
    ring(m,tr,'m','h',(0,2.6,0),5,3,30,3,6,12,ROUND,silk(A,G,12,0,True),(28,0,-38),(46,66,72),.08)
    ring(m,tr,'i','h',(0,3.2,0),4,2.2,12,2,8,9,ROUND,silk(B,G,9,0,True),(20,-12),(24,34),.12)
    ring(m,tr,'c','h',(0,3.6,0),3,1.4,40,2,7,6,ROUND,silk(B,G,6,0,True),(8,-10),(10,6),.2)
    m.anim=dict(open=dict(length=1,tracks=tr)); m.save(OUT)
WILD=dict(pink=('a83468 d85c8c f48cb0 ffb8cc ffe0e4',GD,0),white=('b89c98 dcc8bc f0e4d8 fcf6ee ffffff',GD,0),gold=('a85c14 d88c20 f4b434 ffd864 fff0b0',ramp('4c2010 74381c a05c2c cc8c40 f0bc60'),0),violet=('50309c 7c54cc a480ec ccb0ff ece0ff',GD,0),
    blue=('1450a0 1c78dc 34a0f8 5cc4ff 98e8ff',ramp('80a0c0 b0d8f0 e0f8ff ffffff ffffff'),1),rosy=('8c1c9c c030bc ec50dc ff7ce4 ffb4f0',ramp('c08040 ffc060 ffe890 fff8d0 ffffff'),1),iris=('4028a8 6440dc 8860ff ac88ff d4bcff',ramp('b06090 f090c0 ffc4e4 ffecf8 ffffff'),1),mint=('28a080 4cd8ac 88f4d0 b8ffe8 e8fff8',GD,1),snow=('7890a8 a8c4d8 d4ecf8 f0fcff ffffff',GD,1))
def wild(kind,skin):
    """들꽃. 얼굴이 앞쪽 하늘을 본다. daisy는 여덟 장, lily는 뾰족한 여섯 장, cup은 두 겹의 둥근 꽃"""
    pal,core,glow=WILD[skin]; A=ramp(pal); g=ramp('142850 20487c 2c70a0 50a0c0 90d8e0') if glow else GR; m=Model(f'{kind}_{skin}',128,128,seed=3); m.G('b',None,(0,0,0)); tr={}; m.C('stem','b',(-1,0,-1),(2,30,2),lambda f,X,Y,W,H: cl(g,1+(X==0)+(Y%6==0)*.8),0)
    for i in(0,1):
        ns=petal(m,f'lf{i}','b',(0,5+i*8,0),i*170+60,2,6,5,POINT,lambda X,t,hw,y,tot: cl(g,2+(abs(X)<.8)-(hw-abs(X)<1)),'lf',depth=1,cup=0,rows=1)
        for n_,x in zip(ns,(-46,-30)): k=next(q for q in m.groups if q['name']==n_); k['rot']=(x,k['rot'][1],0)
    c=(0,30,0); m.G('h','b',c,(42,0,0)); rim=[A[0],A[1],A[-2],A[-1]] if glow else [A[0],A[1],A[-1],A[-1]]
    if kind=='daisy': ring(m,tr,'o','h',c,8,2.5,0,2,6,6,SPOON,silk(A,rim,6,0,glow,2),(26,-8),(80,74),cup=0); seed(m,'h',c,3,4,core,glow)
    if kind=='lily': ring(m,tr,'o','h',c,6,1.6,0,3,5,7,POINT,silk(A,rim,7,0,glow,2),(20,8,-10),(48,78,112),cup=0,rows=1); stamens(m,tr,'h',c,4,.8,6,core,A[3],22,bool(glow))
    if kind=='cup': ring(m,tr,'o','h',c,5,2,0,2,6,9,ROUND,silk(A,rim,9,0,glow,2),(28,-10),(66,58),rows=2); ring(m,tr,'i','h',(0,30.5,0),4,1.4,40,1,7,7,ROUND,silk(A[1:],rim,7,0,glow,2),(4,),(24,),cup=0,rows=2); seed(m,'h',(0,31,0),2,4,core,glow)
    m.anim=dict(open=dict(length=1,tracks=tr)); m.save(OUT)
def vine(name,pal,glow,th):
    """가시덩굴 한 마디. +Z로 10칸. 굵은 결이 비스듬히 감기고 홈 하나에서만 속빛이 비친다"""
    pal=ramp(pal); G=ramp(glow); m=Model(name,64,64,seed=4); m.G('b',None,(0,0,0))
    def p(f,X,Y,W,H):
        if f in('north','south'): return pal[1]
        a,b=(X,Y) if f in('up','down') else (Y,X); k=(a+b*(1 if f in('up','east') else -1))%10
        return lit(G[1]) if k==0 else cl(pal,(3 if k in(1,2) else 2 if k<7 else 1)+(f=='up')-(f=='down'))
    m.C('v','b',(-2.5,-2.5,-.5),(5,5,11),p,0); m.G('r','b',(0,0,0),(0,0,45)); m.C('w','r',(-2,-2,1.5),(4,4,7),lambda f,X,Y,W,H: cl(pal,2+(f=='up')),0,share='w')
    for i,(a,z) in enumerate(((25,3),(205,8))): m.G(f't{i}','b',(0,0,z),(-22,0,a)); m.C(f't{i}',f't{i}',(-1,2,z-1),(2,3,2),lambda f,X,Y,W,H: cl(ramp(th),2-Y),0,share='t'); m.C(f'u{i}',f't{i}',(-.5,5,z-.5),(1,2,1),lambda f,X,Y,W,H: cl(ramp(th),3-Y),0,share='u')
    m.anim={}; m.save(OUT)
def cocoon(name,pal,glow):
    """나비 고치. 겹겹이 말린 마른 잎 껍질 두 쪽이고, 벌어진 틈으로 속빛이 샌다. burst에서 벌어지며 튄다"""
    pal=ramp(pal); G=ramp(glow); m=Model(name,256,128,seed=6); m.G('b',None,(0,0,0)); tr={}; y=0
    for s in(-1,1): m.G(f'h{s+1}','b',(s*3,0,0))
    for j,(w,h,d) in enumerate(((4,4,8),(7,4,14),(9,6,18),(10,8,20),(9,6,18),(8,4,14),(6,4,10),(4,4,6))):
        def p(f,X,Y,W,H,j=j,y0=y+h):
            if f in('up','down'): return pal[2 if f=='up' else 0]
            Yy=y0-Y; X=X if f in('north','east') else W-1-X; k=(Yy+X//2)%9   # 실이 비스듬히 감긴다
            if k==0: return pal[5]
            if k==8: return pal[0]
            u=abs(X-W/2+.5)/(W/2+.01); return pal[1] if abs((u*2.2+Yy*.05)%1-.5)<.09 and W>6 else cl(pal,1.7+Yy*.045+(1-u)*1.1)
        for s in(-1,1): m.C(f'c{j}{s+1}',f'h{s+1}',(.6 if s>0 else -w-.6,y,-d/2),(w,h+(j<7),d),p,.12*((j+1)%2),share=f'c{j}')
        m.C(f'g{j}','b',(-1,y,-d/2-.0+1),(2,h,d-2),lambda f,X,Y,W,H: lit(G[2 if Y%5 else 3]),0,share=f'g{j}'); y+=h
    for i in range(4): s=-1 if i%2 else 1; yy=9+i//2*13; m.G(f't{i}',f'h{s+1}',(s*9,yy,0),(0,0,-s*68)); m.C(f't{i}',f't{i}',(s*9-1,yy,-1),(2,5,2),lambda f,X,Y,W,H: cl(TH,3-Y*.6),0,share='t'); m.C(f'u{i}',f't{i}',(s*9-.5,yy+5,-.5),(1,3,1),lambda f,X,Y,W,H: cl(TH,4-Y*.5),0,share='u')
    for s in(-1,1): tr[f'h{s+1}']={R:keys((0,0,0,0),(1,0,0,-s*105)),P:keys((0,0,0,0),(.4,s*14,16,0),(1,s*30,-6,0)),S:keys((0,1,1,1),(.5,1,1,1),(1,.05,.05,.05))}
    m.anim=dict(burst=dict(length=1,tracks=tr)); m.save(OUT)
FIELD=[('lily','pink'),('daisy','white'),('daisy','gold'),('cup','violet'),('lily','blue'),('cup','rosy'),('daisy','iris'),('lily','mint'),('daisy','snow')]
if __name__=='__main__':
    peony(); ember('ember_lit',True); ember('ember_ash',False); rose()
    for k,s in FIELD: wild(k,s)
    vine('vine_dark','140c1c 281834 3c264c 543664 6c4a7c','6c1038 a81c50 e03c74','4c3448 7c6470 b8a0a0 e4d0c8'); vine('vine_hot','4c0820 7c1030 ac1c40 d83454 f45c70','ff3c60 ff90a0 ffd0c8','843040 c86c70 f0b4a8 ffe0d4')
    cocoon('cocoon_dark','1c1024 342040 4c305c 644478 80609c a888c0','5c1844 8c2860 c04484 f080b0'); cocoon('cocoon_hot','34102c 5c1c44 84285c a83870 cc5488 f090b0','c02460 ff3c78 ff70a0 ffd8e4')
