"""돌이 된 뱀이 휘감은 종유석. 실행: python3 stalactite.py <결과 폴더>
끝(y=0)이 아래다. 32칸 = 1블록. spike: 통째로 매달리거나 떨어지는 모습, shard1~4: 깨졌을 때 튀는 조각"""
from snakes import *
ST=ramp('1b2224 2c3436 434d4c 5f6964 7f897f a2aa9b c7cbb8 e6e8d6'); WET=ramp('24403a 3f6a5c 6fa08c b4d8c4'); n=vnoise(41); n2=vnoise(57); r=random.Random(5)
def rock(H0,seed=0,top=0):
    """H0: 상자 아래쪽의 높이. 세로로 흘러내린 물결, 층마다 어두운 턱, 초록빛 금, 위쪽 이끼"""
    def p(f,x,y,w,h):
        if f in('up','down'): return cl(ST,(5 if f=='up' else 1.6)+(n(x*.4+seed,y*.4)-.5)*2-(min(x,y,w-1-x,h-1-y)==0)*1)
        Y=H0+h-1-y; o=dict(north=0,east=7,south=13,west=21)[f]+seed*5; e=abs(x-w/2+.5)/(w/2)
        v=n(x*.75+o,Y*.07); i=4.4+(v-.5)*4.6-e*1.5-(y==h-1)*1.7+(y==0)*1.3-(f=='west')*.7+(n2(x*.9+o,Y*.5)-.5)*1.2
        c=n2(x*.22+o,Y*.11+3)
        if abs(c-.5)<.015 and h>5 and 0<x<w-1: return lit(CRK[1 if n(x+o,Y)>.45 else 0])
        if top and y<3+6*n(x*.5+o,2) and n2(x*.6+o,y*.4)>.3: return cl(MO,1.4+n(x,y)*2)
        if Y<20 and v>.62: return cl(WET,1+Y%3*.6+v)
        return cl(ST,i)
    return p
m=Model('stalactite',256,512,5); m.G('spike',None,(0,0,0)); m.G('turn','spike',(0,0,0),(0,45,0))
# 가운데 기둥: 층마다 조금씩 어긋나고, 45도 돌린 상자를 겹쳐 여덟모로 만든다
T=[(2,7),(4,8),(6,9),(9,9),(12,10),(15,10),(19,11),(24,10),(30,9),(38,9)]; y=0; jx=jz=0; Y=[]
for k,(w,h) in enumerate(T):
    a=(0,0) if k<1 else (r.choice([-1,0,1]),r.choice([-1,0,1])) if k<7 else (0,0); w2=max(1,round(w*.92))
    m.C('core%d'%k,'spike',(a[0]-w/2,y,a[1]-w/2),(w,h+1,w),rock(y,k,k>7)); 
    if w>5: m.C('oct%d'%k,'turn',(a[0]-w2/2,y+1,a[1]-w2/2),(w2,h,w2),rock(y,k+20,k>7),-.05)
    Y.append((y,w)); y+=h
TOP=y; wid=lambda q:float(np.interp(q,[a for a,_ in Y]+[TOP],[w for _,w in Y]+[40]))
# 곁가지 종유석: 길이와 굵기가 제각각
for i,(a,d,l,w) in enumerate(((20,20,46,9),(80,21,28,7),(140,20,54,10),(205,21,26,7),(262,20,48,9),(320,21,32,8))):
    cx,cz=d*sin(a),d*cos(a); base=TOP-7; seg=((.42,1),(.33,.62),(.25,.3)); q=base; m.G('side%d'%i,'spike',(cx,base,cz),(6*cos(a),a%40-20,-6*sin(a)))
    for j,(fl,fw) in enumerate(seg): hh=max(3,round(l*fl)); ww=max(1,round(w*fw)); q-=hh; m.C('side%d_%d'%(i,j),'side%d'%i,(cx-ww/2,q,cz-ww/2),(ww,hh+1,ww),rock(q,i*3+j+40,0))
# 돌이 된 뱀: 위에서 아래로 두 바퀴 감고 내려와 입을 벌린다
SN=26; P=[]
for i in range(SN+1): u=i/SN; q=76-46*u; a=40+690*u; R=wid(q)*.5+1.2; P.append((R*sin(a),q,R*cos(a)))
H_=[3]
def scale(f,x,y,w,h): return cl(BE,3-(y%3==2)*1.4) if f=='down' else (ST if n(x*.5+9,y*.5+H_[0])>.56 else TL)[int(max(0,min(5,3.1+SH[f]*.9+((x+y)%2)*.9-(y==h-1)*1.3+(n(x*.8,y*.8)-.5)*2)))]
for i in range(SN):
    a,b=np.array(P[i]),np.array(P[i+1]); v=b-a; L=np.linalg.norm(v); yaw=math.atan2(-v[0],-v[2])/rad; pit=math.asin(v[1]/L)/rad; w=3+round(3*math.sin(math.pi*min(1,(i+2)/SN*1.02))**.7) if i<SN-1 else 5
    g='coil%d'%i; m.G(g,'spike',tuple(map(float,a)),(pit,yaw,0)); m.C(g,g,(a[0]-w/2,a[1]-w/2,a[2]-math.ceil(L)-1),(w,w,math.ceil(L)+2),scale,.08*(i%2),share='coil')
a,b=np.array(P[-2]),np.array(P[-1]); v=b-a; yaw=math.atan2(-v[0],-v[2])/rad; e=P[-1]
m.G('snake_head','spike',tuple(map(float,e)),(-16,yaw+16,0)); X,Yy,Z=e
def hd(f,x,y,w,h):
    if f in('east','west') and y in(1,2) and fr(f,x,w) in(4,5): return lit(YE[2]) if y==1 or fr(f,x,w)==4 else K
    return cl(TL,3.4+SH[f]*.8+((x+y)%2)*.7-(y==h-1)*1)
m.C('hd','snake_head',(X-4,Yy-2,Z-9),(8,5,10),hd); m.C('snout','snake_head',(X-3,Yy-2,Z-13),(6,4,4),scale); m.G('sjaw','snake_head',(X,Yy-2,Z-1),(-26,0,0)); m.C('sjaw','sjaw',(X-3,Yy-4,Z-11),(6,2,10),lambda f,x,y,w,h:cl(FL,2) if f=='up' else cl(BE,2.4))
for s in(-1,1): m.C('sf%d'%s,'snake_head',(X+s*2-.5,Yy-5,Z-12),(1,3,1),m.plain(BONE,4.4,0),0,share='sf')
# 초록 수정
for i,(a,q,w,h) in enumerate(((60,TOP-14,4,13),(75,TOP-12,3,9),(185,TOP-13,4,11),(300,TOP-12,3,12),(312,TOP-10,3,8))):
    R=wid(q)*.5+3; x,z=R*sin(a),R*cos(a); g='gem%d'%i; m.G(g,'spike',(x,q+8,z),(-24*cos(a),i*17,24*sin(a))); m.C(g,g,(x-w/2,q+8-h,z-w/2),(w,h,w),lambda f,x_,y_,w_,h_:lit(cl(LM,4.6-y_/h_*2+(x_==0)*.8-(f=='west')*1)),0); m.C(g+'t',g,(x-(w-2)/2,q+8-h-3,z-(w-2)/2),(max(1,w-2),3,max(1,w-2)),lambda f,x_,y_,w_,h_:lit(LM[5]),0)
# 조각: 따로 놓인 네 가지 (화면에서는 하나씩 떼어 쓴다)
for i,B in enumerate((((9,11,8),(6,9,5),(3,6,3)),((12,7,9),(8,6,10)),((5,14,5),(3,8,2)),((7,6,7),(4,5,4)))):
    g='shard%d'%(i+1); m.G(g,None,(0,0,0)); q=-sum(b[1] for b in B)/2
    for j,(w,h,d) in enumerate(reversed(B)): m.C(g+'_%d'%j,g,(-w/2+(j%2),q,-d/2),(w,h+1,d),rock(30+i*9+j*4,60+i*4+j,0)); q+=h
import sys; m.save(sys.argv[1]); print('높이',TOP)

# ================================================================ 쪼개진 종유석: 같은 모양을 여덟 덩어리로 나눈다. 속은 막 깨진 밝은 돌과 빛나는 초록 심
b=Model('stalactite_broken',256,512,6)
def inner(H0,seed,face_u):
    """막 깨진 면. face_u: 가운데 심이 있는 쪽이 그림의 왼쪽이면 0, 오른쪽이면 1"""
    def p(f,x,y,w,h):
        Y=H0+h-1-y; d=(x if face_u else w-1-x) if False else min(x,w-1-x); v=n(x*.5+seed,Y*.35)
        if v>.7 and n2(x*.7,Y*.3+seed)>.42: return lit(CRK[1 if v<.8 else 2])
        return cl(ST,5.3+(v-.5)*4+((x+Y)%5==0)*-1.2)
    return p
def quarter(H0,seed,top,W,sx,sz):
    o=rock(H0,seed,top); q=inner(H0,seed,0)
    def p(f,x,y,w,h):
        if f in('up','down'): return o(f,x,y,w,h)
        out=(f=='east' and sx>0) or (f=='west' and sx<0) or (f=='south' and sz>0) or (f=='north' and sz<0)
        return o(f,x+(W-w if (sx>0)==(sz>0) else 0),y,W,h) if out else q(f,x,y,w,h)
    return p
BAND=((0,4),(4,7),(7,10)); Q=((1,1),(1,-1),(-1,1),(-1,-1)); ys=[a for a,_ in Y]+[TOP]
def owner(q,a):
    """높이 q, 각도 a인 자리가 들어가는 덩어리"""
    if q<ys[4]: return 'chunk0'
    sx=1 if sin(a)>=0 else -1; sz=1 if cos(a)>=0 else -1
    if q<ys[7]: return 'chunk1' if (sx,sz)==(1,1) else 'chunk2' if (sx,sz)==(1,-1) else 'chunk3'
    return 'chunk%d'%(4+Q.index((sx,sz)))
C0={'chunk0':(0,ys[4]/2,0)}
for i,(sx,sz) in enumerate(((1,1),(1,-1),(-1,0))): C0['chunk%d'%(1+i)]=(sx*4,(ys[4]+ys[7])/2,sz*4)
for i,(sx,sz) in enumerate(Q): C0['chunk%d'%(4+i)]=(sx*9,(ys[7]+TOP)/2,sz*9)
for g,c in C0.items(): b.G(g,None,tuple(map(float,c)))
for k,(w,h) in enumerate(T):
    y0=ys[k]; tp=k>7
    if k<4: b.C('b%d'%k,'chunk0',(-w/2,y0,-w/2),(w,h+(k<3),w),rock(y0,k,0)); continue
    hw=(w+1)//2
    for (sx,sz) in Q:
        if k<7 and sx<0:
            if sz>0: b.C('b%d_l'%k,'chunk3',(-hw,y0,-hw),(hw,h+(k<6),2*hw),quarter(y0,k,tp,2*hw,-1,0))
            continue
        b.C('b%d_%d%d'%(k,sx,sz),owner(y0+1,math.atan2(sx,sz)/rad),(0 if sx>0 else -hw,y0,0 if sz>0 else -hw),(hw,h+(k not in(6,9)),hw),quarter(y0,k,tp,2*hw,sx,sz))
gd={g['name']:g for g in m.groups}
def root_of(g):
    while gd[g]['parent']!='spike': g=gd[g]['parent']
    return g
keep=[c for c in m.cubes if c['group'][:4] in('side','coil','gem0','gem1','gem2','gem3','gem4','snak','sjaw')]; used={c['group'] for c in keep}
for g in m.groups:
    if g['name'] not in used: continue
    px,py,pz=g['pivot']; par=g['parent'] if g['parent']!='spike' else owner(py-(3 if g['name'][:4]!='side' else 0),math.atan2(px,pz)/rad)
    b.G(g['name'],par,g['pivot'],g['rot'])
for c in keep: b.C(c['name'],c['group'],c['org'],c['size'],c['paint'],c['infl'],c['share'])
b.save(sys.argv[1])
