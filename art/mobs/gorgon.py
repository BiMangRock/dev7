"""메두사 하드 모드: 메두사와 떨어져 나온 머리 뱀. 실행: python3 gorgon.py <결과 폴더>
클로리스와 같이 픽셀이 두 배 촘촘하다 (머리 16칸). 게임에서는 0.5배로 그린다.
머리의 뱀은 h0~h11 묶음 12개이고, 묶음 크기를 0으로 하면 떨어져 나간 자리(그루터기)가 드러난다."""
import sys,os,math
import numpy as np
from boxkit import *
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'; os.makedirs(OUT,exist_ok=True); R='rotation';P='position';S='scale'
SN=ramp('061216 0c2628 123f3c 1a6150 2f9068 6cc890 c4f4b8'); BE=ramp('5a4426 8c6c3a bc9a58 dfc88a f6ebc0'); GD=ramp('4a2a08 8a5516 cf8e24 f8c84e fff2b0')
WI=ramp('1e0512 3e0a22 681434 962444 c84460 ee8088'); SK=ramp('4e6a62 749084 9cb8a4 c0d6bc dcebd0 f2f8e6'); FL=ramp('3a0612 7a1224 b82a34 e8645c'); K=rgb('#0a1214')
EY=ramp('3a8a1c 8ee03c d8ff6a fbffe0'); RY=ramp('8a1408 f0441c ffb03a fff0b0'); ST=ramp('2e3234 474c4c 636966 82887f a3a89c c6c9ba e2e3d4'); MO=ramp('2e4420 48682c 6c8e3c')
def keys(*k): return [list(x) for x in k]
smooth=lambda a,b,t:(lambda t:t*t*(3-2*t))(max(0,min(1,(t-a)/(b-a))))

# ---------------------------------------------------------------- 재질
def scales(m,b=2.8,belly=None,rp=None):
    """기왓장처럼 겹친 비늘. belly를 주면 그 면은 가로로 긴 배 비늘"""
    rp=rp or SN
    def p(f,x,y,w,h):
        if belly and f==belly:
            if 2<=x<w-2: return cl(BE,3.3-(y%4==3)*1.9-(y%4==2)*.5+(y%4==0)*.5-(abs(x-w/2+.5)>w/2-4)*.7+m.n(.1)*.3)
        r=y//3; q=(x+(r%2)*2)%4; j=y%3
        i=b+SH[f]*.5+(1.0 if j==0 and q in(1,2) else .2 if j==1 and q in(1,2) else -.9 if j==2 and q in(1,2) else -1.2 if q==3 and j<2 else -.1)
        if ((x//4+r)*7+(x//4)*3)%11==0: i+=.8
        return cl(rp,i+m.n(.08)*.4)
    return p
def fin(rp,n=3):
    def p(f,x,y,w,h):
        if f not in('east','west'): return None
        k=(x%n)/n; return cl(rp,1.2+(h-1-y)*.9) if h-1-y<=(h-1)*(1-k) else None
    return p
def shead(f,x,y,w,h):          # 머리 뱀의 머리: 옆면 눈이 붉게 빛난다
    if f=='down': return BE[2]
    if f in('east','west'):
        a=x if f=='west' else w-1-x             # 앞쪽부터 센 칸
        if y in(1,2) and a in(2,3): return lit(RY[3 if (y==1 and a==2) else 2])
        if y==0 and a in(1,2,3,4): return SN[1]
        if y==h-1: return BE[2+(a%2)]
        return cl(SN,3.6+((a+y)%3==0)*.9)
    if f=='up': 
        c=abs(x-w/2+.5); return cl(SN,5 if c<1 and y>1 else 2 if (c>1.4 and y%3==1) else 3.8)
    return cl(SN,3+(y==0))
def snout(f,x,y,w,h):
    if f=='north' and y==1 and x in(0,w-1): return K
    return BE[3] if f!='up' and y==h-1 else cl(SN,4.3 if f=='up' else 3.6)
def jawp(f,x,y,w,h): return cl(FL,2.6-(x in(0,w-1))) if f=='up' else cl(BE,2.6+(x%2)*.6)
def hoodp(f,x,y,w,h):          # 펼친 목: 앞은 배 비늘, 뒤는 눈 무늬
    c=abs(x+.5-w/2); t=(y+.5)/h; hw=w/2*math.sin(math.pi*min(1,.18+.8*(1-t)**.75))**.6
    if c>hw: return None
    if hw-c<1: return SN[1]
    if f=='north': return cl(BE,3.2-(y%3==2)*1.4-(c>w/2-3)*.8) if c<w/2-2 else SN[3]
    d=math.hypot(c-2.5,y-h*.42); return lit(RY[2]) if d<1 else K if d<2 else GD[2] if d<2.9 else cl(SN,3+(x+y)%2*.7)

# ---------------------------------------------------------------- 머리 뱀의 자세: 마디의 방향으로 적고 각도는 계산한다
def rx(a): c,s=math.cos(a),math.sin(a); return np.array([[1,0,0],[0,c,-s],[0,s,c]])
def ry(a): c,s=math.cos(a),math.sin(a); return np.array([[c,0,s],[0,1,0],[-s,0,c]])
def rz(a): c,s=math.cos(a),math.sin(a); return np.array([[c,-s,0],[s,c,0],[0,0,1]])
D=math.degrees; nrm=lambda v:np.array(v,float)/np.linalg.norm(v)
def angles(dirs,face):
    """마디 셋의 방향과 머리가 보는 방향 -> 각 마디의 (x,y,z) 각도"""
    M=np.eye(3); out=[]
    for d in dirs:
        q=M.T@nrm(d); x=math.asin(max(-1,min(1,q[2]))); z=math.atan2(-q[0],q[1]); out.append((D(x),0,D(z))); M=M@rz(z)@rx(x)
    zz=-nrm(face); up=np.array([0,1,0]) if abs(zz[1])<.9 else np.array([0,0,-1]); xx=nrm(np.cross(up,zz)); yy=np.cross(zz,xx); Q=M.T@np.stack([xx,yy,zz],1)
    out.append((D(math.atan2(Q[2,1],Q[2,2])),D(-math.asin(max(-1,min(1,Q[2,0])))),D(math.atan2(Q[1,0],Q[0,0])))); return out
# 자리, 평소 마디 방향 셋, 얼굴 방향. 오른쪽(+X)만 적고 왼쪽은 뒤집는다
BASE=[((0,75.5,-4),[(0,1,.3),(0,.95,-.45),(0,.5,-1)],(0,-.3,-1)),((0,76,3),[(0,1,.35),(0,1,.1),(0,.8,-.75)],(0,-.12,-1))]
PAIR=[((5,75.5,-3),[(.5,1,.1),(.4,.95,-.5),(.15,.3,-1)],(.25,-.3,-1)),((7,74,1),[(1,.75,.1),(.75,.9,-.2),(.3,.55,-.9)],(.4,-.1,-1)),((5,75,6),[(.55,1,.55),(.5,1,.2),(.5,.7,-.6)],(.75,0,-1)),
      ((7.5,68,3),[(1,.15,.2),(.75,-.7,-.1),(.3,-.6,-.9)],(.45,.15,-1)),((4,70,7),[(.45,.5,1),(.7,-.6,.7),(.5,-1,.1)],(.8,-.1,.5))]
mir=lambda v:(-v[0],v[1],v[2])
HAIR=BASE+[q for a in PAIR for q in(a,(mir(a[0]),[mir(d) for d in a[1]],mir(a[2])))]
LEN=(9,8,7); REST=[angles(d,f) for _,d,f in HAIR]
def side(i): x=HAIR[i][0][0]; return 1 if x>0 else -1 if x<0 else 0
def target(mode,i):
    (x,y,z),d,f=HAIR[i]; s=side(i); a=abs(x)/7.5; c=(-.35 if i==0 else .35)
    if mode=='rest': return REST[i]
    if mode=='rise':  # 고개를 번쩍 든다
        b=(z+4)/11; low=y<72; return angles([(s*(1.6 if low else .95*a),.6 if low else 1,.35*b),(s*(1.1 if low else .7*a),1,.15*b),(s*.35*a,1,-.2)],(s*.3*a,-.12,-1))
    if mode=='droop': # 축 늘어져 얼굴 옆으로 내려온다
        k=s or (1 if i==0 else -1); o=.9 if s else .75; fz=-.5 if z<0 else .7; return angles([(k*o,.35,fz*.6),(k*.55,-1,fz*.35),(k*.06,-1,-.05)],(k*.25,-1,-.55))
    if mode=='bite': return angles([(s*.3*a,.8,-.9),(s*.1*a,.0,-1),(0,-.25,-1)],(-s*.12,-.25,-1)) if i<6 else REST[i]
def near(v,r): return v-360*round((v-r)/360)
def hair(m):
    a=scales(m,3); C=m.C; G=m.G
    for i,(o,_,_) in enumerate(HAIR):
        x,y,z=o; n='h%d'%i; r=REST[i]; L1,L2,L3=LEN; y0=y-2
        C('stump%d'%i,'head',(x-2.5,y-1.5,z-2.5),(5,2,5),lambda f,x,y,w,h:cl(FL,3-(abs(x-2)+abs(y-2))*.6) if f=='up' else SN[2] if y==0 else SN[1],-.1,share='stump')
        G(n,'head',o,r[0]); C(n+'_a',n,(x-2.5,y-1,z-2.5),(5,L1+1,5),a,.12,share='ha')
        G(n+'_2',n,(x,y+L1,z),r[1]); C(n+'_b',n+'_2',(x-2.5,y+L1-1.5,z-2.5),(5,L2+1,5),a,-.1,share='hb')
        t=y+L1+L2; G(n+'_3',n+'_2',(x,t,z),r[2]); C(n+'_c',n+'_3',(x-2,t-1.5,z-2),(4,L3+1,4),a,.08,share='hc')
        G(n+'_hood',n+'_3',(x,t+1,z)); C(n+'_hood',n+'_hood',(x-6,t-1,z+.5),(12,10,0),hoodp,share='hood')
        t+=L3; G(n+'_head',n+'_3',(x,t,z),r[3]); C(n+'_h',n+'_head',(x-3,t-1.5,z-6),(6,4,8),shead,.1,share='hh'); C(n+'_sn',n+'_head',(x-2,t-1.4,z-9),(4,3,3),snout,0,share='hs')
        G(n+'_jaw',n+'_head',(x,t-1.5,z+1)); C(n+'_j',n+'_jaw',(x-2.5,t-2.6,z-8.5),(5,1,9),jawp,0,share='hj')
        C(n+'_t',n+'_jaw',(x-1,t-1.5,z-13),(2,0,7),lambda f,x,y,w,h:rgb('#ff4a60') if f in('up','down') and (y>2 if f=='up' else y>2) or (f in('up','down') and y<3 and x==y%2) else None,0,share='ht')
BONES=('','_2','_3','_head')
def snk(L,seq,wig=1,step=.15,speed=1,jaw=None,hood=None,hide=None,only=None):
    """seq: [(시각, 자세)]. 자세 사이를 부드럽게 잇고 흔들림을 더한다. hide: {번호: [(시각, 크기)]}"""
    tr={}; n=max(2,round(L/step)); w=2*math.pi*max(1,round(L/3*speed))/L
    for i in range(12):
        T=[(t,target(p,i)) for t,p in seq]
        for j,b in enumerate(BONES):
            ks=[]
            for q in range(n+1):
                t=L*q/n; k=0
                while k<len(T)-2 and t>T[k+1][0]: k+=1
                A,B=T[k],T[min(k+1,len(T)-1)]; u=smooth(A[0],B[0],t) if B[0]>A[0] else 0; r=REST[i][j]
                v=[(near(A[1][j][c],r[c])-r[c])*(1-u)+(near(B[1][j][c],r[c])-r[c])*u for c in range(3)]; ph=i*1.7-j*.8
                if j<3: v[0]+=wig*4*math.sin(w*t+ph); v[2]+=wig*6*math.sin(w*t+ph*1.3+1)
                else: v[1]+=wig*9*math.sin(w*t+ph)
                ks.append([round(t,3)]+[round(c,1) for c in v])
            tr[f'h{i}{b}']={R:ks}
        if jaw: tr[f'h{i}_jaw']={R:[[t,-a,0,0] for t,a in jaw]}
        tr[f'h{i}_hood']={S:[[t,a,1,1] for t,a in(hood or [(0,.35),(L,.35)])]}
        if hide and i in hide: tr[f'h{i}'][S]=[[t,a,a,a] for t,a in hide[i]]
    return tr

# ---------------------------------------------------------------- 메두사
TW=(14,14,13,13,12,12,11,10,9,8,7,6,5,4); TH=(11,11,10,10,9,9,8,8,7,6,6,5,4,3); TY=(12,40,46,34,30,30,30,30,29,28,18,-10,-26,-30); TL=11
def tail(L,amp=2.4,n=8,straight=0,sp=1,ks=None):
    return {'tail%d'%j:{R:[[round(q*L/n,3),0,round(-TY[j]*straight+amp*(.5+.09*j)*math.sin(2*math.pi*sp*q/n-j*.75),2),0] for q in range(n+1)]} for j in range(14)}
def medusa():
    m=Model('medusa_hard',256,256,seed=4); G=m.G; C=m.C; sc=scales(m,2.8)
    G('root',None,(0,0,0)); G('trunk','root',(0,0,0)); G('hips','root',(0,33,0)); G('body','root',(0,33,0),(-4,0,0)); G('chest','body',(0,43,0)); G('head','chest',(0,60,0),(4,0,0))
    # 얼굴: 반쪽만 그리고 뒤집는다. 한쪽 눈에서 빛나는 눈물이 흐른 자국이 있다
    half=["ssssssss","sssssccc","ssscccch","sscccchh","sbbccccc","ccbbbccc","cccbbbcc","clllllcc","llyykyyc","clyvkvyc","ccdyyydc","sccddccd","scccccdd","ssccccrr","scccccfr","sscccccq"]
    face=[r+r[::-1] for r in half]; 
    for y,x in((11,11),(12,11),(12,12),(13,12),(14,12),(15,12)): face[y]=face[y][:x]+'t'+face[y][x+1:]
    pal=dict(s=SN[4],c=SK[3],h=SK[4],b=SN[0],l=K,g=GD[2],w=lit(EY[1]),y=lit(EY[2]),e=lit(EY[2]),v=lit(EY[3]),k=K,d=SK[2],r=rgb('#7a1230'),f=rgb('#fffdf0'),q=SK[1],t=lit(rgb('#7dffd8')))
    def headp(f,x,y,w,h):
        if f in('up','south'): return sc(f,x,y,w,h)
        if f in('east','west'):
            a=x if f=='west' else w-1-x
            return cl(SK,3-(a>5)*.5+m.n(.1)*.4) if a+max(0,8-y)*.9<8+(y%3==0) else sc(f,x,y,w,h)
        return cl(SK,1.5)
    C('head','head',(-8,60,-8),(16,16,16),m.on(headp,'north',face,pal))
    G('lids','head',(0,67,-5))      # 감은 눈: 금빛 눈꺼풀과 긴 속눈썹. 떠 있을 때는 크기를 0으로 한다
    lid=["________","________","_ddddd__","gGGGGGG_","_gGgGgGc","_cccccc_","lllllll_"]; lid=[r+r[::-1] for r in lid]
    C('lids','lids',(-8,65,-8.35),(16,7,0),lambda f,x,y,w,h:dict(_=None,g=GD[2],G=GD[3],d=GD[1],c=SK[3],l=K)[lid[y][x]] if f=='north' else None)
    C('neck','chest',(-3,56,-3),(6,6,6),lambda f,x,y,w,h:cl(SK,2.3+m.n(.1)*.4) if f=='north' else sc(f,x,y,w,h))
    # 왕관: 눈 모양 보석과 뾰족한 금 가시 (하나는 부러졌다)
    C('crown','head',(-8,70.5,-8),(16,3,16),m.plate(GD,2.5,rivet=False),.7)
    gem=["___yy___","__yGGy__","_yGvvGy_","yGvkkvGy","_yGvvGy_","__yGGy__","___yy___"]
    C('crown_eye','head',(-4,69,-10),(8,7,1),lambda f,x,y,w,h:(lambda k:None if k=='_' else dict(y=GD[3],G=lit(EY[1]),v=lit(EY[3]),k=K)[k])(gem[y][x]) if f in('north','south') else None,.05)
    for i,(x,h,b) in enumerate(((5.5,8,0),(-5.5,8,0),(8.2,6,0),(-8.2,3,1))):
        G('spike%d'%i,'head',(x,73,-7.5),(8,0,-14*(1 if x>0 else -1))); C('spike%d'%i,'spike%d'%i,(x-1,73,-8.5),(2,h,2),lambda f,X,y,w,H,b=b:cl(GD,3.6-y*.35-(b and y==0)*2-(X==1)*.6),share='sp%d'%h)
    for s in(1,-1):                 # 지느러미 귀와 금 귀걸이
        G('ear%d'%(s+1),'head',(s*8,67,-1),(0,-s*28,s*-12)); C('ear%d'%(s+1),'ear%d'%(s+1),(s*8+(0 if s>0 else -9),63,-1),(9,8,0),lambda f,x,y,w,h,s=s:(lambda a:None if abs(y-3.5+a*.3)>4.4-a*.45 or (a>4 and (y+a)%3==0) else cl(SN,4.6 if y%2 else 2.8) if a<8 else WI[4])((x if (s>0)==(f=='south') else w-1-x)) if f in('north','south') else None)
        C('ring%d'%(s+1),'head',(s*8.6-.5,59.5,-2),(1,4,2),m.gem(GD),.1,share='ring')
    hair(m)
    # 몸통: 포도주빛 비늘 갑옷, 금 장식
    mail=scales(m,2.9,rp=WI); skin=m.plain(SK,2.8,.25)
    def chest(f,x,y,w,h):
        if f=='north' and y<4 and abs(x-w/2+.5)<6-y*1.2: return cl(SK,3-(y==3)*.8)
        if f=='up': return cl(SK,2.6)
        return mail(f,x,y,w,h)
    C('chest','chest',(-8,45,-4.5),(16,13,9),chest,.1); C('waist','body',(-6,33,-3.5),(12,14,7),lambda f,x,y,w,h:cl(BE,3.2-(y%4==3)*1.8) if f=='north' and 4<=x<w-4 else mail(f,x,y,w,h))
    for s in(-1,1): C('bust%d'%s,'chest',(s*3.8-3.5,48,-6.4),(7,6,3),lambda f,x,y,w,h:cl(GD,3.4-y*.35-(x in(0,w-1))*.8+(x==3 and y==2)) if f!='up' else GD[3],.0,share='bust')
    neckl=["gggggggggggggggg","gdgdgdgyygdgdgdg","_gdgdggyyggdgdg_","__g_g_gddg_g_g__","______gyyg______","_______gg_______"]
    C('collar','chest',(-8,53.5,-4.5),(16,6,9),lambda f,x,y,w,h:(lambda k:None if k=='_' else dict(g=GD[3],d=GD[1],y=lit(EY[1]))[k])(neckl[y][x]) if f=='north' else cl(GD,2.4+(x%2)*.8) if (y<2 or f=='up') else None,.7)
    C('belt','hips',(-7,31.5,-5),(14,5,10),m.plate(GD,2.3,rim=GD),.8); C('belt_gem','hips',(-3,31,-7.2),(6,6,2),lambda f,x,y,w,h:lit(cl(EY,3.4-math.hypot(x-2.5,y-2.5))) if f=='north' and math.hypot(x-2.5,y-2.5)<2.2 and x not in(-1,) else GD[2+(x+y)%2],.1)
    def drape(sd,L,W,rag=1):
        r=random.Random(sd); cut=[r.choice([0,1,3,5])*rag for _ in range(W)]
        def p(f,x,y,w,h):
            if f not in('north','south') or h-1-y<cut[x]: return None
            if x in(0,w-1) or (rag and h-1-y==cut[x]): return cl(GD,2.2+(y%3==0))
            if abs(x-w/2+.5)<2 and 4<y<L-6: return GD[3] if (y+int(abs(x-w/2+.5)))%5==0 else WI[2]
            return cl(WI,3+FOLD[(x+sd)%12]*.9-y/h)
        return p
    G('drape_f','hips',(0,33,-6),(3,0,0)); C('drape_f','drape_f',(-5,11,-6.3),(10,22,0),drape(3,22,10))
    for s in(1,-1): G('drape%d'%(s+1),'hips',(s*7,33,0),(0,-90*s,0)); G('drape%db'%(s+1),'drape%d'%(s+1),(s*7,33,0),(12,0,0)); C('drape%d'%(s+1),'drape%db'%(s+1),(s*7-4,16,-1),(8,17,0),drape(7,17,8),share='dr')
    G('cape','chest',(0,57,5.2),(-14,0,0)); C('cape','cape',(-10,36,5.4),(20,21,0),drape(5,99,20,0)); G('cape2','cape',(0,36.5,5.4),(-10,0,0)); C('cape2','cape2',(-10,18,5.4),(20,20,0),drape(5,99,20))
    # 팔: 팔꿈치 아래는 비늘, 손끝은 긴 발톱
    for s,q in(('right',1),('left',-1)):
        x=8.2 if q>0 else -14.2; a=s+'_arm'; f_=s+'_fore'
        G(a,'chest',(q*9,56,0),(16,0,q*14)); C(a,a,(x,44,-3.5),(6,14,7),lambda f,X,y,w,h:sc(f,X,y,w,h) if y>8+(X*5%4) else skin(f,X,y,w,h),share='arm')
        G(f_,a,(q*11.2,45,0),(52,0,0)); C(f_,f_,(x,33,-3.5),(6,13,7),sc,.15,share='fore'); C(s+'_cuff',f_,(x,39,-3.5),(6,4,7),m.plate(GD,2.6),.7,share='cuff')
        G(s+'_hand',f_,(q*11.2,33,0),(-12,0,0)); C(s+'_palm',s+'_hand',(x+.5,29,-2.5),(5,5,5),sc,0,share='palm')
        for i in range(4): C(f'{s}_claw{i}',s+'_hand',(x+.2+(i*1.6 if i<3 else (5 if q<0 else -.4)),24.5 if i<3 else 27,-2.4 if i<3 else 1),(1,6,2) if i<3 else (1,4,2),lambda f,X,y,w,h:cl(GD,3.6-y*.5) if y>2 else SN[2],.05,share='claw%d'%(i==3))
        for i,y in enumerate((52,50,48)): C(f'{s}_coil{i}',a,(x,y-.5,-3.5),(6,1,7),m.plain(GD,2.9 if i%2 else 2.1,.2),.5,share='coil')
    # 오른쪽 어깨는 금 비늘, 왼쪽 어깨는 돌이 된 희생자의 얼굴
    G('pauldron','right_arm',(11,58,0),(0,0,10)); C('pauldron','pauldron',(6.6,53,-5),(9,6,10),m.plate(GD,2.5,rim=WI),.2); 
    for i in range(3): C('pspike%d'%i,'pauldron',(9+i*2.2,58.6,-1+(i%2)*-2),(2,5-i,2),m.plain(BONE,3.4,.1),share='ps%d'%i)
    mask=["1233333321","2344444432","3400440043","3410440143","3444224443","2343223432","2340000432","1240110421","_12000021_","__122221__"]
    G('mask','left_arm',(-11,58,0),(0,-24,-12)); C('mask','mask',(-16.5,50.5,-6),(10,10,10),lambda f,x,y,w,h:(None if mask[y][x]=='_' else cl(ST,int(mask[y][x])+m.n(.1)*.5)) if f=='north' else None if y>7 and f!='up' else MO[1+(x+y)%2] if f=='up' and (x*5+y*3)%7<3 else cl(ST,2.6+m.n(.3)*.8),.1)
    # 꼬리: 몸을 받치고 한 바퀴 휘감은 거대한 뱀
    C('trunk1','trunk',(-8,21,-5.5),(16,13,11),scales(m,2.8,'north'),0); C('trunk2','trunk',(-8,10,-6),(16,12,13),scales(m,2.8,'north'),.4); C('trunk3','trunk',(-9,0,-7),(18,11,17),scales(m,2.6,'north'),.2)
    par='trunk'; z=7
    for j in range(14):
        n='tail%d'%j; w,h=TW[j],TH[j]; G(n,par,(0,h/2,z),(0,TY[j],0)); par=n; o=.12*(j%2)
        C(n,n,(-w/2,0,z-2),(w,h,TL+3),scales(m,2.8),o); 
        if h>4: C(n+'_fin',n,(0,h-.2,z),(0,4 if h>7 else 3,9),fin(WI,3),share='fin%d'%(h>7))
        if j%4==2: C(n+'_band',n,(-w/2,0,z+3),(w,h,3),m.plate(GD,2.4,rivet=False),.5)
        z+=TL
    G('tip',par,(0,2,z)); C('tip','tip',(-1.5,0,z-1),(3,3,6),m.plate(GD,2.5,rivet=False),.3); C('tip2','tip',(0,-2,z+4),(0,7,10),lambda f,x,y,w,h:(lambda a:None if abs(y-3)>3.4-abs(a-3)*.55 else cl(GD,4-abs(y-3)*.7))(x if f=='west' else w-1-x) if f in('east','west') else None)
    # ------------------------------------------------------------ 동작
    OPEN={'lids':{S:keys((0,.01,.01,.01),(99,.01,.01,.01))}}; A=lambda L,*tr,lids=OPEN,**b:dict(length=L,tracks={**{k:v for t in tr for k,v in t.items()},**lids,**{k:(v if isinstance(v,dict) else {R:keys(*v)}) for k,v in b.items()}})
    breathe=dict(chest=[(0,0,-3,0),(1.5,-2,3,0),(3,0,-3,0)],cape2=[(0,0,0,0),(1.5,-7,0,0),(3,0,0,0)],drape_f=[(0,0,0,0),(1.5,5,0,2),(3,0,0,0)])
    blink={'lids':{S:keys((0,.01,.01,.01),(2.2,.01,.01,.01),(2.22,1,1,1),(2.32,1,1,1),(2.34,.01,.01,.01),(3,.01,.01,.01))}}
    m.anim=dict(
     idle=A(3,snk(3,[(0,'rest'),(3,'rest')]),tail(3),lids=blink,**breathe,body=[(0,0,-4,1),(1.5,0,4,-1),(3,0,-4,1)],head=[(0,2,7,0),(1.5,0,-7,0),(3,2,7,0)],right_fore=[(0,0,0,0),(1.5,10,0,0),(3,0,0,0)],left_fore=[(0,9,0,0),(1.5,0,0,0),(3,9,0,0)],right_hand=[(0,0,0,0),(1.5,14,0,0),(3,0,0,0)]),
     walk=A(1.6,snk(1.6,[(0,'rest'),(1.6,'rest')],1.2,speed=1.9),tail(1.6,26,8,1),body=[(0,-10,-9,4),(.8,-10,9,-4),(1.6,-10,-9,4)],head=[(0,8,6,0),(.8,8,-6,0),(1.6,8,6,0)],root={P:keys((0,-3,0,0),(.8,3,0,0),(1.6,-3,0,0))},right_arm=[(0,-14,0,4),(.8,10,0,10),(1.6,-14,0,4)],left_arm=[(0,10,0,-10),(.8,-14,0,-4),(1.6,10,0,-10)],cape=[(0,-12,0,3),(.8,-12,0,-3),(1.6,-12,0,3)],cape2=[(0,-16,0,0),(.4,-8,0,0),(.8,-16,0,0),(1.2,-8,0,0),(1.6,-16,0,0)],drape_f=[(0,16,0,-5),(.8,16,0,5),(1.6,16,0,-5)]),
     claw=A(1.3,snk(1.3,[(0,'rest'),(.35,'rise'),(.55,'bite'),(1.3,'rest')],.5,.1),tail(1.3,3),body=[(0,0,0,0),(.38,10,-32,0),(.55,-22,34,0),(.75,-20,30,0),(1.3,0,0,0)],head=[(0,0,0,0),(.38,0,26,0),(.55,14,-26,0),(1.3,0,0,0)],right_arm=[(0,0,0,0),(.38,60,0,66),(.55,58,0,-22),(.75,46,0,-26),(1.3,0,0,0)],right_fore=[(0,0,0,0),(.38,24,0,0),(.55,-34,0,0),(.75,-30,0,0),(1.3,0,0,0)],left_arm=[(0,0,0,0),(.38,10,0,-10),(.55,-30,0,-20),(1.3,0,0,0)],root={P:keys((0,0,0,0),(.38,0,0,4),(.55,0,0,-8),(.75,0,0,-8),(1.3,0,0,0))}),
     # 뱀이 고개를 든 시선: 지금은 방패 반사가 통한다. 0~2초 준비, 2~4초 발동
     gaze=A(4.6,snk(4.6,[(0,'rest'),(.5,'rise'),(4,'rise'),(4.6,'rest')],.45,.15,3,jaw=[(0,0),(.5,30),(4,34),(4.6,0)],hood=[(0,.35),(.5,1.15),(4,1.15),(4.6,.35)]),tail(4.6,2),body=[(0,0,0,0),(.6,10,0,0),(1.9,12,0,0),(2.1,-14,0,0),(4,-14,0,0),(4.6,0,0,0)],head=[(0,0,0,0),(.6,8,0,0),(1.9,10,0,0),(2.1,10,0,0),(4,10,0,0),(4.6,0,0,0)],right_arm=[(0,0,0,0),(.6,30,0,58),(1.9,34,0,62),(2.1,6,0,40),(4,6,0,40),(4.6,0,0,0)],left_arm=[(0,0,0,0),(.6,30,0,-58),(1.9,34,0,-62),(2.1,6,0,-40),(4,6,0,-40),(4.6,0,0,0)],right_fore=[(0,0,0,0),(.6,30,0,0),(2.1,-20,0,0),(4,-20,0,0),(4.6,0,0,0)],left_fore=[(0,0,0,0),(.6,30,0,0),(2.1,-20,0,0),(4,-20,0,0),(4.6,0,0,0)],root={P:keys((0,0,0,0),(.6,0,3,3),(1.9,0,4,3),(2.1,0,0,-4),(4,0,0,-4),(4.6,0,0,0))}),
     # 눈 감기: 뱀이 모두 늘어지고 눈꺼풀이 닫힌다. 방패를 들어도 반사되지 않는다
     shut=A(4,snk(4,[(0,'rest'),(.45,'droop'),(3.4,'droop'),(4,'rest')],.35,.15,1,hood=[(0,.35),(.4,.05),(3.4,.05),(4,.35)]),tail(4,1.6),lids={'lids':{S:keys((0,.01,.01,.01),(.38,.01,.01,.01),(.4,1,.6,1),(.5,1,1,1),(3.4,1,1,1),(3.5,1,.6,1),(3.52,.01,.01,.01),(4,.01,.01,.01))}},body=[(0,0,0,0),(.5,-6,8,0),(3.4,-6,8,0),(4,0,0,0)],head=[(0,0,0,0),(.5,-8,-14,5),(1.9,-10,-10,3),(3.4,-8,-14,5),(4,0,0,0)],right_arm=[(0,0,0,0),(.5,34,0,-22),(3.4,34,0,-22),(4,0,0,0)],right_fore=[(0,0,0,0),(.5,44,0,-30),(1.9,48,0,-30),(3.4,44,0,-30),(4,0,0,0)],left_arm=[(0,0,0,0),(.5,22,0,22),(3.4,22,0,22),(4,0,0,0)],left_fore=[(0,0,0,0),(.5,36,0,34),(1.9,40,0,34),(3.4,36,0,34),(4,0,0,0)]),
     # 반사당함: 고개 든 자세 그대로 돌이 된다 (돌 텍스처를 쓴다)
     stone=A(3,snk(3,[(0,'rise'),(3,'rise')],0,1.5,jaw=[(0,34),(3,34)],hood=[(0,1.15),(3,1.15)]),body=[(0,4,14,3),(3,4,14,3)],head=[(0,6,-18,-6),(3,6,-18,-6)],right_arm=[(0,70,0,10),(3,70,0,10)],right_fore=[(0,44,0,-20),(3,44,0,-20)],left_arm=[(0,40,0,-34),(3,40,0,-34)],left_fore=[(0,30,0,0),(3,30,0,0)]),
     bite=A(1,snk(1,[(0,'rest'),(.18,'rise'),(.32,'bite'),(.5,'bite'),(1,'rest')],.3,.08,jaw=[(0,0),(.18,46),(.32,50),(.4,4),(1,0)],hood=[(0,.35),(.18,1),(.5,1),(1,.35)]),tail(1,2),body=[(0,0,0,0),(.18,10,0,0),(.32,-20,0,0),(.5,-18,0,0),(1,0,0,0)],head=[(0,0,0,0),(.18,6,0,0),(.32,-6,0,0),(1,0,0,0)]),
     # 뱀 떨어짐: 머리를 휘두르면 h2(오른쪽 앞)가 뽑혀 나가고, 빈자리에서 새 뱀이 자란다
     shed=A(2.4,snk(2.4,[(0,'rest'),(.5,'rise'),(.8,'droop'),(1.5,'rest'),(2.4,'rest')],.7,.12,hide={2:[(0,1),(.74,1),(.78,.01),(2.4,.01)]}),tail(2.4,3),head=[(0,0,0,0),(.3,-20,26,10),(.55,10,34,14),(.8,-6,-40,-16),(1.1,-4,-30,-10),(1.7,0,0,0),(2.4,0,0,0)],body=[(0,0,0,0),(.4,-10,16,0),(.8,-4,-20,0),(1.7,0,0,0),(2.4,0,0,0)],right_arm=[(0,0,0,0),(.3,60,0,20),(.8,20,0,60),(1.7,0,0,0),(2.4,0,0,0)],right_fore=[(0,0,0,0),(.3,60,0,0),(.8,0,0,0),(2.4,0,0,0)],left_arm=[(0,0,0,0),(.8,20,0,-50),(1.7,0,0,0),(2.4,0,0,0)]),
     regrow=A(3,snk(3,[(0,'rest'),(3,'rest')],1,hide={2:[(0,.01),(.5,.01),(.9,.32),(1.3,.26),(1.8,.62),(2.1,.56),(2.6,1.06),(3,1)]}),tail(3),**breathe,head=[(0,0,0,0),(1.5,0,-14,0),(3,0,0,0)]),
     # 빈 머리: 뱀이 모두 죽어 그루터기만 남았다. 머리를 감싸 쥐고 비틀거린다
     bald=A(2.4,snk(2.4,[(0,'rest'),(2.4,'rest')],0,1.2,hide={i:[(0,.01),(2.4,.01)] for i in range(12)}),tail(2.4,3),lids={'lids':{S:keys((0,1,.55,1),(1.2,1,.8,1),(2.4,1,.55,1))}},body=[(0,-20,-6,5),(.6,-24,0,0),(1.2,-20,6,-5),(1.8,-24,0,0),(2.4,-20,-6,5)],head=[(0,-14,-10,-5),(1.2,-14,10,5),(2.4,-14,-10,-5)],right_arm=[(0,96,0,2),(1.2,102,0,2),(2.4,96,0,2)],right_fore=[(0,56,0,-34),(1.2,60,0,-34),(2.4,56,0,-34)],left_arm=[(0,102,0,-2),(1.2,96,0,-2),(2.4,102,0,-2)],left_fore=[(0,60,0,34),(1.2,56,0,34),(2.4,60,0,34)],root={P:keys((0,-1.5,0,0),(1.2,1.5,0,0),(2.4,-1.5,0,0))}),
     release=A(2.2,snk(2.2,[(0,'rest'),(.5,'rise'),(.9,'rise'),(1.1,'bite'),(1.6,'bite'),(2.2,'rest')],.5,.12),tail(2.2,2),right_arm=[(0,0,0,0),(.5,130,0,-46),(.9,136,0,-46),(1.1,10,0,26),(1.6,12,0,26),(2.2,0,0,0)],left_arm=[(0,0,0,0),(.5,130,0,46),(.9,136,0,46),(1.1,10,0,-26),(1.6,12,0,-26),(2.2,0,0,0)],right_fore=[(0,0,0,0),(.5,-44,0,0),(.9,-44,0,0),(1.1,-36,0,0),(1.6,-34,0,0),(2.2,0,0,0)],left_fore=[(0,0,0,0),(.5,-44,0,0),(.9,-44,0,0),(1.1,-36,0,0),(1.6,-34,0,0),(2.2,0,0,0)],body=[(0,0,0,0),(.5,12,0,0),(.9,14,0,0),(1.1,-34,0,0),(1.6,-30,0,0),(2.2,0,0,0)],head=[(0,0,0,0),(.9,4,0,0),(1.1,24,0,0),(1.6,22,0,0),(2.2,0,0,0)]),
     # 나타나기: 늪 물속에서 눈을 감고 솟아오른 뒤 눈을 뜬다
     rise=A(4,snk(4,[(0,'droop'),(2.1,'droop'),(2.8,'rise'),(3.3,'rise'),(4,'rest')],.4,.15,hood=[(0,.05),(2.1,.05),(2.8,1.1),(3.3,1.1),(4,.35)]),tail(4,2),lids={'lids':{S:keys((0,1,1,1),(2.5,1,1,1),(2.62,1,.6,1),(2.64,.01,.01,.01),(4,.01,.01,.01))}},root={P:keys((0,0,-116,0),(.3,0,-104,0),(2.1,0,0,0),(4,0,0,0)),R:keys((0,0,80,0),(2.1,0,0,0),(4,0,0,0))},body=[(0,-10,0,0),(2.1,-10,0,0),(2.8,12,0,0),(3.3,10,0,0),(4,0,0,0)],head=[(0,-16,0,0),(2.1,-16,0,0),(2.7,8,0,0),(3.3,6,0,0),(4,0,0,0)],right_arm=[(0,20,0,-22),(2.1,20,0,-22),(2.8,30,0,70),(3.3,30,0,66),(4,0,0,0)],left_arm=[(0,20,0,22),(2.1,20,0,22),(2.8,30,0,-70),(3.3,30,0,-66),(4,0,0,0)],right_fore=[(0,50,0,-34),(2.1,50,0,-34),(2.8,10,0,0),(4,0,0,0)],left_fore=[(0,50,0,34),(2.1,50,0,34),(2.8,10,0,0),(4,0,0,0)]))
    m.save(OUT); stone_of(m,5)

def stone_of(m,seed,moss=.05):
    """같은 자리의 돌 텍스처를 만든다: 밝기만 남기고 이끼와 실금을 얹는다"""
    r=random.Random(seed); src=m.tex.load(); W,H=m.tex.size; im=Image.new('RGBA',(W,H)); d=im.load(); g=[[r.random() for _ in range(W//4+2)] for _ in range(H//4+2)]
    lum=lambda p:(p[0]*.35+p[1]*.5+p[2]*.15)/255; q=sorted(lum(src[x,y]) for y in range(H) for x in range(W) if src[x,y][3]); lo,hi=q[len(q)//20],q[-len(q)//20-1]
    for y in range(H):
        for x in range(W):
            p=src[x,y]
            if not p[3]: continue
            l=max(0,min(1,(lum(p)-lo)/(hi-lo))); i=1.7+l**.8*4.2+r.choice([-.4,0,0,0,0,.3]); a=g[y//4][x//4]
            d[x,y]=(cl(MO,1+l*2) if a<moss and r.random()<.75 else cl(ST,i))+(255,)
    im.save(f'{OUT}/{m.name}_stone.png'); return im

# ---------------------------------------------------------------- 떨어져 나온 머리 뱀. 체력 30. 작은 뱀보다 크고, 목을 펼치고, 꼬리 대신 뜯긴 자국이 있다
def headsnake():
    m=Model('head_snake',128,128,seed=9); G=m.G; C=m.C; L=7; G('root',None,(0,3,0)); sc=scales(m,3)
    def body(f,x,y,w,h):
        if f=='down': return cl(BE,2.6-(y%3==2)*1.2)
        if f in('east','west') and y==h-1: return cl(BE,2)
        return sc(f,x,y,w,h)
    par='root'
    for i in range(1,4): n='n%d'%i; G(n,par,(0,3,-L*(i-1))); par=n; C(n,n,(-3+(i==3)*.5,0,-L*i-.5),(6-(i==3),6-(i>1),L+1),body,.1*(i%2),share='n%d'%i)
    G('hood','n3',(0,3,-17)); C('hood','hood',(-8,2.6,-21),(16,0,13),lambda f,x,y,w,h:hoodp('south' if f=='up' else 'north',x,(y if f=='up' else y),w,h) if f in('up','down') else None)
    G('head',par,(0,3,-21)); C('head','head',(-4,.8,-30),(8,5,10),lambda f,x,y,w,h:shead(f,x,y,w,h),.1); C('snout','head',(-3,.9,-33),(6,3,4),snout,0)
    for s in(-1,1): C('brow%d'%(s+1),'head',(s*3.6-1,5,-29),(2,2,4),m.plate(GD,2.6,rivet=False),-.2,share='brow')
    G('jaw','head',(0,1,-22)); C('jaw','jaw',(-3.5,-.6,-32.5),(7,1,11),jawp); G('tongue','jaw',(0,.6,-30)); C('tongue','tongue',(-1,.7,-37),(2,0,7),lambda f,x,y,w,h:rgb('#ff4a60') if f in('up','down') and (y>2 or x==y%2) else None)
    for s in(-1,1): C('fang%d'%(s+1),'head',(s*2-.5,-1.6,-32.6),(1,3,1),m.plain(BONE,4.4,0),.05,share='fang')
    par='root'
    for i in range(1,8):
        w=6 if i<6 else 5; n='t%d'%i; G(n,par,(0,3,L*(i-1))); par=n; C(n,n,(-w/2,0,L*(i-1)-.5),(w,w-(w>5),L+1),body,.12*(i%2),share='t%d'%w)
    C('torn','t7',(-2,.5,L*7),(4,4,2),lambda f,x,y,w,h:cl(FL,3-(x in(0,w-1) or y in(0,h-1))*1.2),0)            # 머리에서 뜯긴 자국
    for i,(x,y,z) in enumerate(((-2,.6,2),(1,2.6,3),(0,0,2))): C('shred%d'%i,'t7',(x,y,L*7+1),(1,1,z),m.plain(FL,2.2,.3),.05)
    wv=lambda T,a,n=8:{**{'t%d'%j:{R:[[round(q*T/n,3),0,round(a*math.sin(2*math.pi*q/n-j*.95),2),0] for q in range(n+1)]} for j in range(1,8)},**{'n%d'%j:{R:[[round(q*T/n,3),0,round(-a*.7*math.sin(2*math.pi*q/n+j*.95-.4),2),0] for q in range(n+1)]} for j in range(1,4)}}
    up=dict(n1=48,n2=24,n3=-4,head=-64); H=lambda *k:{S:keys(*k)}; I=wv(3,15); fl={'tongue':H((0,1,1,.01),(1.5,1,1,.01),(1.6,1,1,1),(1.75,1,1,.5),(1.9,1,1,1),(2.1,1,1,.01),(3,1,1,.01))}
    for b,v in up.items(): I[b]={R:keys((0,v,-7,0),(1.5,v+4,7,0),(3,v,-7,0))}
    hz=lambda j:26*(-1)**j
    m.anim=dict(idle=dict(length=3,tracks={**I,**fl,'hood':H((0,1,1,1),(1.5,1.12,1,1),(3,1,1,1))}),
     walk=dict(length=.9,tracks={**wv(.9,34),'n1':{R:[[round(q*.1125,3),14,round(-22*math.sin(2*math.pi*q/8+.5),2),0] for q in range(9)]},'head':{R:[[round(q*.1125,3),-12,round(24*math.sin(2*math.pi*q/8+3.4),2),0] for q in range(9)]},'hood':H((0,.45,1,1),(.9,.45,1,1)),'tongue':H((0,1,1,.01),(.4,1,1,1),(.6,1,1,.01),(.9,1,1,.01))}),
     bite=dict(length=1.1,tracks={**{b:{R:keys((0,v,0,0),(.36,v+(12 if b in('n1','n2') else -12),0,0),(.46,dict(n1=26,n2=-8,n3=-10,head=6)[b],0,0),(.64,dict(n1=22,n2=-6,n3=-8,head=4)[b],0,0),(1.1,v,0,0))} for b,v in up.items()},'root':{P:keys((0,0,0,0),(.36,0,0,6),(.46,0,5,-15),(.64,0,0,-15),(1.1,0,0,0))},'jaw':{R:keys((0,0,0,0),(.34,-50,0,0),(.46,-58,0,0),(.53,-4,0,0),(1.1,0,0,0))},'tongue':H((0,1,1,.01),(1.1,1,1,.01)),'hood':H((0,1,1,1),(.36,1.25,1,1),(.6,.5,1,1),(1.1,1,1,1)),**{'t%d'%j:{R:keys((0,0,hz(j),0),(.36,0,hz(j)*1.4,0),(.46,0,hz(j)*.3,0),(1.1,0,hz(j),0))} for j in range(1,8)}}),
     # 머리에서 떨어지기: 날아와 바닥에 부딪히고, 꿈틀거리다 고개를 든다
     drop=dict(length=2.6,tracks={'root':{P:keys((0,-14,74,30),(.12,-12,80,24),(.55,-4,0,6),(.68,-3,8,4),(.82,-2,0,2),(1.2,0,0,0),(2.6,0,0,0)),R:keys((0,-50,60,0),(.3,-90,20,80),(.55,0,0,178),(.68,0,0,150),(.82,0,0,170),(1.05,0,0,60),(1.2,0,0,0),(2.6,0,0,0))},**{b:{R:keys((0,-10,20,0),(.3,20,-24,0),(.55,0,24,0),(.82,6,-26,0),(1.05,0,24,0),(1.3,0,-16,0),(1.9,v+8,0,0),(2.2,v,0,0),(2.6,v,0,0))} for b,v in up.items()},**{'t%d'%j:{R:keys((0,14,10,0),(.3,-16,-14,0),(.55,0,18*(-1)**j,0),(.82,0,-22*(-1)**j,0),(1.05,0,24*(-1)**j,0),(1.3,0,-20*(-1)**j,0),(1.9,0,hz(j),0),(2.6,0,hz(j),0))} for j in range(1,8)},'hood':H((0,.3,1,1),(1.6,.3,1,1),(2,1.3,1,1),(2.6,1,1,1)),'jaw':{R:keys((0,-20,0,0),(1.5,0,0,0),(1.95,-44,0,0),(2.3,-40,0,0),(2.6,0,0,0))},'tongue':H((0,1,1,.01),(2.6,1,1,.01))}),
     die=dict(length=2,tracks={'root':{P:keys((0,0,0,0),(.5,0,5,0),(.8,0,0,0),(2,0,0,0)),R:keys((0,0,0,0),(.4,0,0,40),(.8,0,0,178),(2,0,0,180))},**{b:{R:keys((0,v,0,0),(.3,v+20,10,0),(.8,-4,14,0),(1.1,6,10,0),(1.4,0,12,0),(2,0,12,0))} for b,v in up.items()},**{'t%d'%j:{R:keys((0,0,hz(j),0),(.4,8,-hz(j),0),(.8,-8,hz(j),0),(1.1,5,hz(j)*.7,0),(1.4,0,hz(j)*.8,0),(2,0,hz(j)*.8,0))} for j in range(1,8)},'hood':H((0,1,1,1),(.8,.4,1,1),(2,.3,1,1)),'jaw':{R:keys((0,0,0,0),(.4,-50,0,0),(.9,-24,0,0),(2,-22,0,0))},'tongue':H((0,1,1,.01),(.8,1,1,.01),(1.1,1,1,1),(2,1,1,1))}))
    m.save(OUT)
if __name__=='__main__': medusa(); headsnake()
