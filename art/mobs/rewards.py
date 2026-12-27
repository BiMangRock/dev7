"""여명 보스의 일반 보상: 여명의 날개(구한 신도 1~5명)와 여섯 촛불. 실행: python3 rewards.py <결과 폴더>
픽셀이 두 배 촘촘하다 (게임에서는 0.5배로 그린다). 날개의 기준점은 사람의 발밑, 촛대의 기준점은 쥐는 손이다."""
import sys
from dawn import *
from PIL import Image
ASH=ramp('1e1826 342c40 4c4258 685c72 857a8c'); EMB=ramp('c8481c ff8c3c ffcf74')
PEARL=ramp('b4a4bc dccfdc f2eaec fcf8f4 ffffff')
def quill(m,L,W,white):
    """깃털 한 장. white=0 재투성이, 1 새하얀 깃털. 그 사이는 끝에서부터 재가 묻어 있다"""
    def p(f,x,y,w,h):
        if f in('up','down','east','west'): return None
        c=(w-1)/2; d=abs(x-c); t=y/(h-1); half=w/2*(min(1,.62+t*.9) if t<.72 else math.sqrt(max(0,1-((t-.72)/.29)**2)))
        if d>half-.01 or d>1 and (y*3+x)%17==0 and t>.35: return None
        edge=white*1.08+((x*5)%3-1)*.05; rim=d>half-1.2
        if white<1 and t>edge:
            if white>0 and t<edge+.07: return lit(EMB[1+(x%2)])
            return cl(ASH,round(2.6-1.2*t-(.9 if rim else 0)+(1 if d<.6 else 0)+m.n(.2)*.6))
        if white>=1 and t>.86: return lit(GO[4 if rim else 5])
        if d<.6: return lit(GO[5]) if white>=1 else PEARL[4]
        if white>=1 and not rim and y%5!=4: return lit(cl(PEARL,3.4+(f=='south')*.7-(x+y)%2*.6))
        return cl(PEARL,round(3.7-(1.3 if rim else 0)-(f=='north')*.5-(y%5==4)*.7+m.n(.14)*.5))
    return p
def wings(n):
    m=Model(f'dawn_wings_{n}',512,256,seed=20+n); G=m.G; C=m.C; G('root',None,Z); G('bk','root',(0,34,5)); K=.55+.08*n; sets=[]
    gold=lambda b=2.8:(lambda f,x,y,w,h: cl(GO,round(b+SH[f]*.6+(.9 if y==0 else 0)-(.8 if y==h-1 and h>1 else 0)+m.n(.12)*.5)))
    def wing(pre,s,at,k,tilt,z0):
        ox,oy,oz=at; q=lambda x,y,z=0:(ox+s*x*k,oy+y*k,oz+z); pts=[(0,0),(15,17),(34,25)]; names=[pre,pre+'2',pre+'3']; par='bk'; sets.append((pre,s))
        for g,pt in zip(names,pts): G(g,par,q(*pt),(0,-s*16,s*tilt) if g==pre else Z); par=g
        def fe(i,own,x,y,th,L,W,z,pos,c=0):
            L=round(L*k); W=max(5,round(W*k)); wt=max(0,min(1,(n/5-pos*.8)/.2)); wt=round(wt*4)/4; g=f'{pre}_{"c" if c else "f"}{i}'; a=q(x,y,z); G(g,own,a,(0,0,s*th)); C(g,g,(a[0]-W/2,a[1]-L,a[2]),(W,L,0),quill(m,L,W,wt),0,share=f'{L}_{W}_{wt}')
        i=0
        for j in range(8): u=j/7; fe(i,names[2],34+3*(1-u),25+2*(1-u),132-70*u,48-12*u-(j==0)*8,9,.5+i*.14,1-.35*u); i+=1
        for j in range(7): u=(j+.5)/7; fe(i,names[1],34-19*u,25-8*u,58-30*u,35-6*u,9,.5+i*.14,.62-.32*u); i+=1
        for j in range(5): u=(j+.5)/5; fe(i,names[0],15-15*u,17-17*u,26-22*u,28-8*u,9,.5+i*.14,.28-.28*u); i+=1
        for j in range(12):
            u=j/11; own=names[2] if u<.3 else names[1] if u<.65 else names[0]
            x,y=(36-6*u/.3,25) if u<.3 else (30-15*(u-.3)/.35,23.5-6*(u-.3)/.35) if u<.65 else (15-14*(u-.65)/.35,17-16*(u-.65)/.35)
            fe(j,own,x,y,118-108*u,19-5*u,8,-.6-j*.1,.9*(1-u),1)
        for g0,a,b in((names[0],pts[0],pts[1]),(names[1],pts[1],pts[2])):
            L=math.hypot(b[0]-a[0],b[1]-a[1])*k; th=math.degrees(math.atan2(b[0]-a[0],b[1]-a[1])); g=g0+'_b'; o=q(*a); G(g,g0,o,(0,0,-s*th)); L=round(L)+1; C(g,g,(o[0]-1.5,o[1]-1,o[2]-2.2),(3,L,3),gold(3.2),.1,share=f'wb{L}')
        o=q(*pts[1]); C(pre+'_j',names[1],(o[0]-2.5,o[1]-2.5,o[2]-3),(5,5,4),lambda f,x,y,w,h: lit(GO[5]) if f in('north','south') and 1<=x<=3 and 1<=y<=3 else cl(GO,3+SH[f]*.5),share='wj')
    for s in(1,-1):
        c='r' if s>0 else 'l'; wing('wa'+c,s,(s*3,41,8),K,0,8)
        if n>=3: wing('wb'+c,s,(s*4,36,10),K*(.5+.06*(n-3)),-58,10)
    # 등의 해 고리: 구한 신도 수만큼 보석에 불이 들어온다
    def disc(f,x,y,w,h):
        if f not in('north','south'): return None
        a=x-(w-1)/2;b=y-(h-1)/2;d=math.hypot(a,b);t=math.atan2(a,b)/TAU*10%1;e=abs(t-.5)*2
        if d<5.2: return cl(GO,3.6 if d<4 else 1.6)
        if 5.2<=d<=7.4: return cl(GO,4 if d<6.4 else 3)
        return cl(GO,3.4-(d-7)/3) if d<7.4+(w/2-7.4)*(1-e*1.2) else None
    C('disc','bk',(-10.5,27.5,12.2),(21,21,0),disc); C('hub','bk',(-6,32,5),(12,12,7),gold(2.6)); C('sun','bk',(-3,35,10.5),(6,6,3),m.gem(GO+[GO[5]]) if n==5 else lambda f,x,y,w,h: lit(GO[4]) if 0<x<w-1 and 0<y<h-1 else cl(GO,3))
    for i in range(5):
        a=rad(-90+45*i); x,y=8.4*sn(a),38+8.4*cs(a); on=i<n; C(f'gem{i}','bk',(x-1.5,y-1.5,11.5),(3,3,2),(lambda f,x,y,w,h: lit(GO[5] if x==1 and y==1 else GO[4])) if on else (lambda f,x,y,w,h: cl(ASH,1+(x==1 and y==1)*2)),0,share=f'gem{on}')
    # 어깨끈과 가슴 장식
    st=lambda f,x,y,w,h: cl(GO,3.2) if x in(0,w-1) and f in('north','south') else cl(PEARL,round(3.4+SH[f]*.4-(y%6==5)))
    for s in(1,-1):
        C(f'sf{s}','bk',(s*9.5-2,26,-5.4),(4,22,1),st,0,share='sf'); C(f'st{s}','bk',(s*9.5-2,48,-5.4),(4,1,11),st,0,share='st'); C(f'sb{s}','bk',(s*9.5-2,28,4.4),(4,20,1),st,0,share='sb')
    C('belt','bk',(-8.5,31,-5.2),(17,3,1),st); C('br','bk',(-3.5,29,-6.4),(7,7,2),lambda f,x,y,w,h: lit(GO[5]) if f=='north' and SUN[y][x]!='.' else cl(GO,2.8+SH[f]*.5))
    if n==5:
        G('halo','bk',(0,66,11)); 
        def ring(f,x,y,w,h):
            if f not in('north','south'): return None
            a=x-(w-1)/2;b=y-(h-1)/2;d=math.hypot(a,b);t=math.atan2(a,b)/TAU*12%1;e=abs(t-.5)*2
            if 12<=d<=14.2: return lit(GO[4 if d<13 else 5])
            return lit(GO[4]) if 14.2<d<14.2+(w/2-14.2)*(1-e*1.4) else None
        C('halo','halo',(-20,46,11),(40,40,0),ring)
    # ---- 움직임: 값은 (앞으로 모으기, 들어 올리기)
    F1,F2,F3=(1,.8,.62),(.55,.5,.4),(.5,.42,.3)
    def pos_(keys,L):
        t={}
        for pre,s in sets:
            low=pre[1]=='b'
            for seg,am in(('',(1,1)),('2',(.5,.6)),('3',(.55,.6))):
                d=dict([('',0),('2',.04),('3',.08)])[seg]+low*.03; t[pre+seg]={R:[[round(min(L,a+(d if 0<a<L else 0)),3),0,round(s*yw*am[0],1),round(s*up*am[1]*(.7 if low else 1),1)] for a,yw,up in keys]}
        return t
    def loop(L,yw,ay,up,au,k=1):
        t={}
        for pre,s in sets:
            low=pre[1]=='b'; o=.6*low
            for seg,am,ph in(('',1,0),('2',.6,.7),('3',.65,1.4)): t[pre+seg]={R:wv(L,lambda u:(0,s*(yw*am+ay*am*sn(k*u-o-ph)),s*(up*am+au*am*sn(k*u-o-ph))),12)}
        return t
    ha={'halo':{R:[[0,0,0,0],[4,0,0,60]]}} if n==5 else {}; an=m.anim; REST=(-22,-22)
    an['idle']=dict(length=4,tracks={**loop(4,-22,4,-22,3.5),**ha}); an['spread']=dict(length=3,tracks=loop(3,-4,5,2,4)); an['fold']=dict(length=4,tracks=loop(4,-40,2,-52,2))
    an['fly']=dict(length=.8,tracks=loop(.8,-2,10,2,26))
    an['gust']=dict(length=2.2,tracks=pos_([(0,*REST),(.55,-46,16),(.72,30,2),(.84,66,-8),(1.1,44,-8),(1.7,-10,-14),(2.2,*REST)],2.2))
    an['slam']=dict(length=5.2,tracks=pos_([(0,*REST),(.42,-20,34),(.66,22,-34),(.92,-16,30),(1.14,20,-32),(1.4,-14,28),(1.62,16,-24),(1.95,-6,12),(2.5,-2,4),(3.0,-10,22),(3.16,-34,30),(3.34,-52,-58),(3.5,-46,-50),(3.62,26,10),(3.95,10,0),(5.2,*REST)],5.2))
    m.save(OUT)
# ------------------------------------------------------------ 여섯 촛불
FC=dict(candle=ramp('2c9c4c 58d868 a8ffa0 f4ffe8'),choir=ramp('d84c88 ff88b4 ffc0d8 fff4fa'),knight=ramp('e08c18 ffc038 ffe88c fffce0'),bell=ramp('2c6cd0 58a4ff a4d8ff f0faff'),confessor=ramp('7440c8 a87cf8 d4b8ff f8f0ff'),martyr=ramp('b81c2c f04848 ff9c84 fff0e4'))
ORDER='candle choir knight bell confessor martyr'.split()
def candles():
    m=Model('six_candles',256,128,seed=41); G=m.G; C=m.C; G('root',None,Z); gold=lambda b=2.8:(lambda f,x,y,w,h: cl(GO,round(b+SH[f]*.6+(.9 if y==0 else 0)-(.8 if y==h-1 and h>1 else 0)+m.n(.12)*.5)))
    wax=lambda f,x,y,w,h: cl(PEARL,round(3.9+SH[f]*.4-(f in('west','south'))*.6-(y>h-3)*.6+((x*3+y)%7==0)*.5-(y<2)*(x%2)*.4))
    C('stem','root',(-1,-13,-1),(2,30,2),gold(2.8)); C('grip','root',(-1.5,-5,-1.5),(3,10,3),lambda f,x,y,w,h: cl(WH,round(3.8+SH[f]*.5-((x+y)%3==0)*1.4)),.1)
    for j,(y,w,h) in enumerate(((-16,3,3),(-13.5,5,2),(5,5,2),(8,4,2),(12,6,3))): C(f'k{j}','root',(-w/2,y,-w/2),(w,h,w),gold(3.1))
    G('ring','root',(0,14,0)); C('orb','ring',(-3,17,-3),(6,6,6),m.gem(GO+[GO[5]])); C('cup','ring',(-3.5,15,-3.5),(7,2,7),gold(3.2)); an={}
    def sun(f,x,y,w,h):
        a=x-(w-1)/2;b=y-(h-1)/2;d=math.hypot(a,b);t=math.atan2(a,b)/TAU*8%1;e=abs(t-.5)*2
        return None if f not in('north','south') else lit(GO[5]) if 4.6<=d<=6 else cl(GO,3.6) if 6<d<6+(w/2-6)*(1-e*1.3) else None
    C('sr','ring',(-9.5,18.5,0),(19,19,0),sun)
    C('post','ring',(-.5,22,-.5),(1,6,1),gold(3.4))
    for i,k in enumerate(ORDER):
        rp=FC[k]; A=60*i+30; at=(-11*sn(rad(A)),14,-11*cs(rad(A))); G(f'a{i}','ring',(0,14,0),(0,A,0)); hi=(i%2)*2
        C(f'arm{i}',f'a{i}',(-1,12.5,-11),(2,2,10),gold(3),0,share='arm'); C(f'curl{i}',f'a{i}',(-1,14,-12),(2,3+hi,2),gold(3),0,share=f'curl{hi}'); C(f'drop{i}',f'a{i}',(-1,9.6,-10),(2,3,2),(lambda f,x,y,w,h,rp=rp: lit(rp[2 if y else 1])),-.1)
        y=17+hi; C(f'dish{i}',f'a{i}',(-3,y,-14),(6,1,6),gold(3.4),0,share='dish'); C(f'band{i}',f'a{i}',(-2,y+1,-13),(4,2,4),(lambda f,x,y,w,h,rp=rp: cl(rp,1+(y==0)*.8+SH[f]*.3)),.05); C(f'wax{i}',f'a{i}',(-1.5,y+3,-12.5),(3,7,3),wax,0,share='wax')
        g=f'fl{i}'; G(g,f'a{i}',(0,y+10,-11)); C(g+'a',g,(-1.5,y+10.4,-12.5),(3,4,3),(lambda f,x,y,w,h,rp=rp: lit(cl(rp,3 if y>=h-1 else 2 if x==1 else 1))),0); C(g+'b',g,(-.75,y+13.6,-11.75),(2,3,2),(lambda f,x,y,w,h,rp=rp: lit(cl(rp,2-(y==0)))),-.25)
        an[g]={S:wv(1.2,lambda u,i=i:(1+.08*sn(2*u+i),1+.16*sn(3*u+i*1.7),1+.08*sn(2*u+i))),R:wv(1.2,lambda u,i=i:(5*sn(2*u+i*2),0,5*sn(u+i)))}
    m.anim=dict(idle=dict(length=1.2,tracks=an),turn=dict(length=6,tracks={**{k:v for k,v in an.items()},'ring':{R:[[0,0,0,0],[6,0,360,0]]}})); m.save(OUT)
# ------------------------------------------------------------ 몰살 보상: 붉은 여명의 심장, 금 간 제단의 검 (e=강화 0~3)
CRI=ramp('3c0610 7c0c18 c41c20 f04430 ff8858 ffd8a8'); STO=ramp('7c7088 a89cb0 cfc4cf e8e0e2 faf6f2'); DGO=ramp('3c1c10 74381a b46a28 e8a040 ffdc88')
def heart(e):
    """새벽을 삼킨 심장. 금빛 우리에 갇혀 뛰고, 강화할수록 붉은 깃털이 늘고 우리가 벌어진다"""
    m=Model(f'heart_{e}',128,128,seed=50+e); G=m.G; C=m.C; G('root',None,Z); G('h','root',(0,10,0)); an={}
    dg=lambda b=2.4:(lambda f,x,y,w,h: cl(DGO,round(b+SH[f]*.6+(y==0)*.8+m.n(.12)*.5)))
    fl=lambda f,x,y,w,h: lit(cl(CRI,round(2.7+SH[f]*.5+((x*3+y*5)%7==0)*1.3-(y>h-3)*.8-(x in(0,w-1))*.5)))
    G('beat','h',(0,10,0))
    for s in(1,-1): C(f'lobe{s}','beat',(-7 if s<0 else 0,10,-4),(7,7,8),fl,0); C(f'top{s}','beat',(-6 if s<0 else 1,17,-3),(5,2,6),fl)
    C('mid','beat',(-5.5,6,-3.5),(11,4,7),fl); C('low','beat',(-3.5,3,-2.5),(7,3,5),fl); C('tip','beat',(-1.5,1,-1.5),(3,2,3),fl)
    C('eye','beat',(-2.5,9.5,-5),(5,5,1),lambda f,x,y,w,h: lit(CRI[5]) if (x,y)!=(0,0) and (x,y)!=(4,0) and (x,y)!=(0,4) and (x,y)!=(4,4) else lit(CRI[4])); C('eyeb','beat',(-2.5,9.5,4),(5,5,1),lambda f,x,y,w,h: lit(CRI[5]))
    for i,(x,z) in enumerate(((3,-1),(-3,1))): C(f'vein{i}','beat',(x-1,19,z-1),(2,4+i,2),lambda f,a,y,w,h: cl(CRI,1.6+(y<1)*1.6))
    # 금빛 우리: 금살 넷
    for i in range(4):
        A=90*i+45; g=f'c{i}'; op_=6+e*7; G(g,'h',(0,-1,0),(0,A,0)); G(g+'b',g,(0,-1,-3),(op_,0,0)); C(g+'a',g+'b',(-1,-1,-9),(2,2,7),dg(3),0,share='ca'); C(g+'b',g+'b',(-1,-1,-10.5),(2,13,2),dg(2.6),0,share='cb'); C(g+'c',g+'b',(-.5,12,-10),(1,5,1),dg(3.6),0,share='cc')
    C('base','h',(-3,-3,-3),(6,3,6),dg(2.6)); C('knob','h',(-1.5,-6,-1.5),(3,3,3),lambda f,x,y,w,h: lit(CRI[4]))
    for i in range((0,2,4,6)[e]):
        s=1 if i%2==0 else -1; r=i//2; g=f'w{i}'; G(g,'h',(s*6,13-r*3,4),(0,-s*20,s*(128-r*34))); L=22-r*3; C(g,g,(s*6-3.5,13-r*3-L,4+r*.2),(7,L,0),lambda f,x,y,w,h,L=L: None if f not in('north','south') or abs(x-3)>(1.2+2.6*min(1,y/6) if y<L*.7 else 3.6*math.sqrt(max(0,1-((y-L*.7)/(L*.32))**2))) else lit(CRI[5]) if x==3 else lit(cl(CRI,round(3.6-abs(x-3)*.6-(y/L)*1.2))),0,share=f'w{L}')
        an[g]={R:wv(2,lambda u,s=s,r=r:(0,s*8*sn(u-r*.6),s*7*sn(u-r*.6)))}
    if e==3:
        def ring(f,x,y,w,h):
            a=x-(w-1)/2;b=y-(h-1)/2;d=math.hypot(a,b);t=math.atan2(a,b)/TAU*12%1;q=abs(t-.5)*2
            return None if f not in('north','south') else lit(CRI[5]) if 13<=d<=14.6 else lit(CRI[3]) if 14.6<d<14.6+5*(1-q*1.3) else None
        G('halo','h',(0,10,6)); C('halo','halo',(-20,-10,6),(40,40,0),ring); an['halo']={R:[[0,0,0,0],[2,0,0,30]]}
    B=[[0,1,1,1],[.12,1.16,1.12,1.2],[.26,.97,.98,.97],[.4,1.1,1.08,1.13],[.6,1,1,1],[1,1,1,1]]; an['beat']={S:B+[[t+1,a,b,c] for t,a,b,c in B[1:]]}; an['h']={P:wv(2,lambda u:(0,sn(u),0))}
    m.anim=dict(idle=dict(length=2,tracks=an)); m.save(OUT)
def sword(e):
    """천지개벽 때 제단에 꽂던 검. 흰 돌날에 붉은 금이 가 있고, 강화할수록 금이 번지고 날이 갈라져 빛이 샌다. 기준점은 쥐는 손"""
    m=Model(f'sword_{e}',128,128,seed=60+e); G=m.G; C=m.C; G('root',None,Z); an={}
    dg=lambda b=2.6:(lambda f,x,y,w,h: cl(GO,round(b+SH[f]*.6+(y==0)*.8-(y==h-1 and h>1)*.7+m.n(.12)*.5)))
    H=62; r=__import__('random').Random(5); path=[]; x=5
    for y in range(H): x=max(2,min(8,x+r.choice((-1,0,0,1)))); path.append(x)
    br={}
    for y0,d in((8,1),(17,-1),(27,1),(36,-1),(46,1),(54,-1)):
        for j in range(5): br[(path[y0]+d*(j+1),y0+j//2+j%2)]=y0
    reach=(20,34,48,62)[e]
    def blade(f,x,y,w,h):
        yy=h-1-y # 자루에서부터의 높이
        if f in('north','south'):
            X=x if f=='north' else w-1-x; tip=h-1-y; half=5.5 if tip<H-9 else 5.5*(H-tip)/9; d=abs(X-5)
            if d>half: return None
            k=yy<reach
            if k and path[yy]==X: return lit(CRI[5] if e>1 else CRI[4])
            if k and (X,yy) in br: return lit(CRI[3])
            if k and e>1 and abs(path[yy]-X)==1: return lit(CRI[3])
            if d>half-1.1: return cl(STO,4.4)
            if X==5: return cl(STO,1.4)
            return cl(STO,round(2.7+(X<5)*.7+m.n(.2)*.6-(y%11==0)*.7))
        if f in('east','west'): return cl(STO,3.4 if yy<H-9 else 9) if yy<H-9 else None
        return cl(STO,3)
    C('blade','root',(-5.5,9,-1),(11,H,2),blade); C('spine','root',(-1.5,9,-1.6),(3,H-16,3),lambda f,x,y,w,h: lit(CRI[4]) if h-1-y<reach-14 and (y*7+x)%5<2+(e>1) else cl(STO,2.4+SH[f]*.4))
    C('grip','root',(-1.5,-9,-1.5),(3,14,3),lambda f,x,y,w,h: cl(CRI,1.3+((x+y)%4==0)*1.2+SH[f]*.3)); C('pom','root',(-2.5,-14,-2.5),(5,5,5),dg(3)); C('pomg','root',(-1.5,-13,-3),(3,3,6),lambda f,x,y,w,h: lit(CRI[4]))
    # 손막이: 갈라진 반쪽 해
    C('guard','root',(-10,5,-2.5),(20,4,5),dg(2.8)); C('eye','root',(-3,4.5,-3.2),(6,5,6),lambda f,x,y,w,h: lit(CRI[5 if 1<x<w-2 and 0<y<h-1 else 4]) if 0<x<w-1 else cl(GO,3))
    for i,a in enumerate((-78,-52,52,78)): g=f'ray{i}'; G(g,'root',(0,7,0),(0,0,-a)); l=(17,13)[abs(a)==52]; C(g,g,(-1.5,12,-1),(3,l-6,2),lambda f,x,y,w,h: None if y<2 and x!=1 and f in('north','south') else cl(GO,3.4+SH[f]*.5),0,share=f'ray{l}')
    # 떨어져 나와 떠도는 돌 조각
    for i in range(e*3):
        s=1 if i%2 else -1; y=18+i*5.4; g=f'p{i}'; at=(s*(8.5+(i%3)),y,0); G(g,'root',at,(0,20*i,s*18)); q=2+(i%2); C(g,g,(at[0]-q/2,y-q/2,-1),(q,q+1,2),lambda f,x,y,w,h: lit(CRI[4]) if (x+y)%3==0 else cl(STO,3+SH[f]*.5),0,share=f'p{q}'); an[g]={P:wv(2.4,lambda u,i=i,s=s:(s*1.2*sn(u+i),1.6*sn(u+i*1.3),0)),R:wv(2.4,lambda u,i=i:(0,14*sn(u+i),8*sn(u+i)))}
    if e==3:
        def ring(f,x,y,w,h):
            a=x-(w-1)/2;b=y-(h-1)/2;d=math.hypot(a,b); return None if f not in('up','down') else lit(CRI[4]) if 11<=d<=12.4 or 9<d<11 and int(math.atan2(a,b)/TAU*24+24)%3==0 else None
        G('hoop','root',(0,24,0),(8,0,0)); C('hoop','hoop',(-13,24,-13),(26,0,26),ring); an['hoop']={R:[[0,0,0,0],[2.4,0,120,0]],P:wv(2.4,lambda u:(0,2*sn(u),0))}
    if not an: an['ray0']={R:[[0,0,0,0],[1,0,0,0]]}
    m.anim=dict(idle=dict(length=2.4,tracks=an)); m.save(OUT)
# ------------------------------------------------------------ 여신의 조각: 여명이 떨어뜨리는 깨진 프리즘
GLS=[ramp('8c0c38 d82058 ff4c7c ffa4bc fff0f4'),ramp('94380c e46c18 ffa038 ffd48c fff8e4'),ramp('34208c 5c3cd8 8c70ff c4b4ff f6f4ff')]
def goddess():
    m=Model('goddess_shard',128,128,seed=77); G=m.G; C=m.C; G('root',None,Z); G('s','root',(0,8,0),(0,0,-10)); dg=lambda b=2.8:(lambda f,x,y,w,h: cl(GO,round(b+SH[f]*.6+(y==0)*.8-(y==h-1 and h>1)*.6)))
    FT=dict(north=3,east=2,west=1,south=2,up=3.6,down=1)
    def facet(rp,seam=0):
        """한 면이 한 빛깔인 색유리: 빛나는 모서리와 비스듬한 반사 한 줄, 아래로 갈수록 짙다"""
        def p(f,x,y,w,h):
            if f in('up','down'): return lit(cl(rp,FT[f]))
            if seam and (y-abs(x-(w-1)/2)*.9)%seam<.9 and y>1: return cl(GO,4)
            if x==0: return lit(cl(rp,FT[f]+1.4))
            if w>3 and (x+y)%13 in(4,5): return lit(cl(rp,FT[f]+1))
            return lit(cl(rp,FT[f]+(.5 if y<h*.4 else -.4)-(x==w-1)*.7))
        return p
    def crystal(n,x,z,w,h,rx,rz,rp,seam=0):
        """모서리가 앞을 보게 45도 돌린 기둥 위로 끝이 뾰족해진다"""
        G(n,'s',(x,9,z),(rx,0,rz)); G(n+'t',n,(x,9,z),(0,45,0)); y=9
        for k,(ww,hh) in enumerate(((w,h),(w-1.4,2),(w-3,2),(w-4.4,2))):
            if ww<.8: break
            q=max(1,round(ww)); C(f'{n}{k}',n+'t',(x-ww/2,y,z-ww/2),(q,hh,q),facet(rp,seam if k==0 else 0),(ww-q)/2 if ww<q else 0); y+=hh
    crystal('a',0,0,6,13,0,0,GLS[0],8); crystal('b',4.4,-1.4,4,7,-8,-24,GLS[1]); crystal('c',-4.2,-1,5,8,-6,22,GLS[2],7); crystal('d',1.4,-4,3,3,-26,-8,GLS[0]); crystal('e',-1.5,3.6,4,6,20,8,GLS[1])
    # 깨진 밑동을 금테가 붙들고 있다
    C('band','s',(-6,7,-5),(12,3,10),dg(3)); C('sun','s',(-2.5,6,-6),(5,5,1),lambda f,x,y,w,h: lit(GO[5]) if f=='north' and (x,y) in((2,1),(1,2),(2,2),(3,2),(2,3)) else cl(GO,3.4 if f=='north' and (x+y)%2==0 else 2.4)); 
    for k,(x,w,h) in enumerate(((-4,4,4),(0,4,6),(3.6,3,3))): C(f'low{k}','s',(x-w/2,7-h,-2),(w,h,4),facet(GLS[(2,0,1)[k]])); C(f'lo{k}','s',(x-1,5.4-h,-1),(2,2,2),facet(GLS[(2,0,1)[k]]))
    an={'s':{P:wv(3,lambda u:(0,1.2*sn(u),0)),R:wv(3,lambda u:(4*sn(u),0,3*sn(u+1)))}}
    for i,(x,y,z,q) in enumerate(((9,18,-2,3),(-10,14,2,2),(7,3,4,2),(-7,24,-1,3),(3,30,2,2))):
        g=f'f{i}'; G(g,'root',(x,y,z),(0,30*i,40*i)); C(g,g,(x-q/2,y-q/2,z-.5),(q,q+1,1),lambda f,a,b,w,h,i=i: lit(GLS[i%3][3 if a==0 else 2])); an[g]={P:wv(3,lambda u,i=i:(1.5*sn(u+i),2*sn(u+i*1.4),1.5*cs(u+i))),R:[[0,0,0,0],[3,0,360*(1 if i%2 else -1),0]]}
    m.anim=dict(idle=dict(length=3,tracks=an)); m.save(OUT)
# ------------------------------------------------------------ 아이콘 16x16
def icons():
    C_=dict(k='2a1c34',g='f8c64c',G='a8661a',y='ffe88c',w='ffffff',p='d4c8d6',q='ece4e6',a='685c72',A='342c40',o='ff8c3c',W='fffbd8',c='58d868',h='ff88b4',b='58a4ff',v='a87cf8',r='f04848',R='a01424',n='ffc038',I='ff5cc0')
    half=["kk......","ktkk....","kwttkk..",".kssttkk","kttsssts",".kwtttsg","ktsssttg",".kwtttsG","..kssttk","..kwtssk","...kktk.",".....k.."]
    def wing(n):
        order=[]; rows=[list(r) for r in half]
        cells=sorted([(x+ (12-y)*.35,x,y) for y,r in enumerate(rows) for x,c in enumerate(r) if c in'tsw'],reverse=True); W=round(len(cells)*n/5)
        for i,(_,x,y) in enumerate(cells):
            c=rows[y][x]; rows[y][x]=('w' if c in'tw' else 'q') if i<W else 'o' if i<W+3 else ('a' if c=='t' else 'A')
        if n==5:
            for x,y in((1,1),(1,2),(1,4),(2,5),(1,6),(2,7),(3,9)): rows[y][x]='y'
        R_=[''.join(r)+''.join(reversed(r)) for r in rows]; return ['.'*16]*2+R_+['.'*16]*2
    I={f'wings_{n}':wing(n) for n in range(1,6)}
    I['candles']=["..k...k..k...k..",".kck.khkknk.kbk.",".kck.khkknk.kbk.",".kwk.kwkkwk.kwk.",".kwkkkwwwwkkkwk.","kvkwkkwggwkkwkrk","kvkwkgyWWygkwkrk","kwkgkgyWWygkgkwk","kwkgggkggkgggkwk","kgggkkkggkkkgggk",".kkggggyyggggkk.","...kkkkggkkkk...","......kwpk......","......kwpk......",".....kgggGk.....",".....kkkkkk....."]
    I['heart']=["...k........k...","..krk.kkkk.krk..","..krrkRrrRkrrk..",".k.kRrkrrkrRk.k.","kgkkrrrrrrrrkkgk","kgkrrooRrrrrrkgk","kGkroyyorrrrRkGk","kgkroyyorrrrRkgk","kgkrrooRrrrRRkgk","kGgkRrrrrrRRkgGk",".kGgkRrrrRRkgGk.","..kGgkRrRRkgGk..","...kGgkRRkgGk...","....kGgkkgGk....",".....kGggGk.....","......kkkk......"]
    I['sword']=["............kkk.","...........kwwpk","..........kwqrwk","....k....kwqrqpk","........kwqorwk.",".......kwqrowk..",".k....kwqrowk...","..kk.kwqorwk....","..kgkkqorwk..k..","...kgkrrwk......","...kkygGk.......","....kroygk......","...kRkkGggk.....",".kkRk..kkGk.....","kgyk.....kk.....","kGgk............"]
    I['shard']=["......k.........",".....khk........","....khhrk....k..","....khrrk...kwk.",".k..khrrk...kok.","kwk.khrRk..kwok.","kpk.khrRk.kwok..","kvpkkhrRkkwok...",".kvpkhrRkwook...",".kvpkhrRkook....","..kggygyggGk....","..kGgywyggGk....","...kkgyGkkk.....","...kvkrRkok.....","....k.kRk.k.....",".......k........"]
    S_=Image.new('RGBA',(9*140,140),(110,100,130,255))
    for i,(n,r) in enumerate(I.items()):
        im=Image.new('RGBA',(16,16)); assert len(r)==16 and all(len(q)==16 for q in r),(n,[len(q) for q in r])
        for y,q in enumerate(r):
            for x,c in enumerate(q):
                if c!='.': im.putpixel((x,y),rgb('#'+C_[c])+(255,))
        im.save(f'{OUT}/icon_{n}.png'); q=im.resize((128,128),0); S_.paste(q,(i*140+6,6),q)
    S_.save(f'{OUT}/_icons.png')
if __name__=='__main__':
    for n in range(1,6): wings(n)
    for e in range(4): heart(e); sword(e)
    goddess(); candles(); icons()
