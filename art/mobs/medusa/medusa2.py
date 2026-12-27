"""일반 메두사 새 도안. 실행: python3 medusa2.py <결과 폴더>
원래 신전의 무녀였던 모습이 남아 있다: 살구빛 얼굴, 라일락빛 옷, 머리카락처럼 흘러내리는 뱀.
머리의 뱀은 h0~h8. 깨어난 뱀은 고개를 들고, 자는 뱀은 머리카락처럼 늘어진다. 꼬리는 멈추면 똬리를 틀고 가면 풀린다."""
from kit import *
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'
SN=ramp('0a2a20 125038 1c7c46 38a850 74d058 b8f078 ecffc0'); BE=ramp('a8804c d0a866 ecd092 fbecc0 fffbe4'); SKN=ramp('9c5c50 cc8a70 eeb492 fcd4b4 ffeeda fffaf0'); LI=ramp('4c3480 6c4cac 9474d0 bca0ec dccaff f6eeff'); PU=ramp('260e4c 40187c 6028ac 8844d4 b47cf0 dcb8ff'); GD=ramp('6c3c0c a86818 e09c28 ffd050 fff0a8'); EY=ramp('3c9c1c 8cec38 d4ff64 fcffdc'); K0=rgb('#1a0f24')
s=K('medusa'); B=s.B; G=s.G
# ---- 칠
def scaly(rp,b,x,y,i,j,big=3):
    """어긋나게 겹친 비늘. x는 몸을 가로지르는 자리, y는 몸을 따라가는 자리"""
    r=math.floor(y/big); q=(x+(r%2)*2)%4; k=(y/big)%1; return sh(rp,b+(.8 if k>.6 and 1<=q<3 else 0)-(1.1 if q<1 else .5 if k<.34 else 0),i,j)
def skin(b=3.1): return lambda x,y,z,nx,ny,nz,i,j: SKN[int(clamp(0,5,round(b+(nz<0)*.35-(nx!=0)*.35+ny*.5-(nz>0)*.4)))]
def cloth(rp,b=3,f=1.25,hem=None,gold=1):
    def p(x,y,z,nx,ny,nz,i,j):
        a=math.atan2(x,-z)*7
        if hem is not None and y<hem+gold: return GD[3 if int(a*1.5)%3 else 2]
        return sh(rp,b+f*sn(a*1.9+sn(y*.16)*.8)+(nz<0)*.35-(nx!=0)*.25+ny*.6-(ny<0)*1.5,i,j)
    return p
gold=lambda x,y,z,nx,ny,nz,i,j: GD[int(clamp(0,4,round(2.3+ny*1.2+(nz<0)*.5+((i+j)%3==0)*.8-(nx!=0)*.3)))]
gem=lambda *q: lit(EY[3 if (q[6]+q[7])==0 else 2 if q[6]==0 else 1])
# ---- 꼬리: 허리에서 내려와 땅에 닿고 뒤로 이어지는 마디들
NT=23; TL=[7.6]*NT; TW_=[12.5,13,13,13,13,12.6,12.2,11.8,11.4,11,10.4,9.8,9.2,8.6,8,7.4,6.8,6.2,5.6,5,4.4,4,3.4]; HIP=34.
def tpaint(yc,w,z0):
    def p(x,y,z,nx,ny,nz,i,j):
        u=z-z0; v=abs(x) if ny>0 else w*.5+max(0,yc+w*.42-y)
        if ny<0 or v>w*.5+w*.5: return sh(BE,3.1-(1 if int(math.floor(u))%4==0 else 0)+(.4 if int(math.floor(u))%4==1 else 0)-abs(x)/w*2,i,j)
        d=abs((u%15.2)-7.6)/7.6+v/(w*.78)      # 등의 마름모 무늬
        if d<.62: return scaly(LI,1.4 if d<.3 else .5,x if ny>0 else y,u,0,0)
        if d<.86: return sh(SN,5.4,i,j)
        return scaly(SN,2.8-(nx!=0)*.2-v/w*.7,x if ny>0 else y,u,i,j)
    return p
def dirs(P): return [nrm(b-a) for a,b in zip(P,P[1:])]
def tframes(P):
    out=[]; M=np.eye(3)
    for d in dirs(P):
        u=np.array([0,1,.6]); u=nrm(u-d*np.dot(u,d)); A=np.stack([np.cross(u,d),u,d],1); out.append(euler(M.T@A)); M=A
    return out
def drop(h,bend=6,end=8): x,y,z=h; return [h,(x*.9,y*.72,z-bend*.7),(x*.5,y*.42,z*.6-bend),(x*.2,y*.2+1.5,z*.3-bend*.2),(0,6,end)]
def coil(t,L,h=(0,HIP,0),lift=0,tight=0,k=1):
    P=drop(h,5,6); w=lambda ph:sn(TAU*k*t/L+ph)
    for q in range(1,27):
        u=q/26; a=.25+u*TAU*1.27; r=7+12.5*sm(0,.2,u)+5.5*sm(.55,1,u)-2.5*tight+.5*w(-u*9); y=6.2-4*u+max(0,u-.86)*(58+lift)*(1+.12*w(0))
        P.append((r*sn(a)*1.04,y,1+r*cs(a)))
    return along(spline(P,260),TL)
def slither(t,L,h=(0,HIP,0),lam=74,A=13):
    """땅에 찍힌 물결을 그대로 따라간다. 한 바퀴에 lam만큼 나아간다"""
    P=drop(h,4,9); 
    for q in range(1,22):
        z=9+q*7.2; e=sm(6,58,z)*A; P.append((e*sn(TAU*(z/lam-t/L)),6-3.6*q/21,z))
    return along(spline(P,260),TL)
REST=tframes(coil(0,4)); par='b'; z=0.; tn=[]
for i in range(NT):
    n=f'tail{i}'; w=TW_[i]; G(n,par,(0,HIP,z),REST[i]); yc=HIP; p=tpaint(yc,w,0); l=TL[i]+2.6; W1=2*round(w/2); 
    B(n,-W1/2,yc-round(w*.26),z-1.3,W1,2*round(w*.26),round(l),p); q=2*round(w*.4); B(n,-q/2,yc-round(w*.4),z-1.3,q,2*round(w*.4),round(l),p,.04); q=max(2,2*round(w*.26)); B(n,-q/2,yc-round(w*.46),z-1.3,q,2*round(w*.46),round(l),p,.02)
    if i in(9,16): B(n,-W1/2-.0,yc-round(w*.3),z+2,W1,2*round(w*.3),2,gold,.7); B(n,-round(w*.4),yc-round(w*.42),z+2,2*round(w*.4),2*round(w*.42),2,gold,.6)
    par=n; z+=TL[i]; tn.append(n)
rt=[]     # 방울: 시선을 쏘기 전에 떤다
for i in range(5): n=G(f'rat{i}',par,(0,HIP,z-1)); w=(5,5,4,4,2)[i]; B(n,-w/2,HIP-w/2,z-1,w,w,2,lambda x,y,z,nx,ny,nz,i,j: BE[int(clamp(0,4,3+ny-(nz!=0)))],.25); B(n,-w/2+.5,HIP-w/2+.5,z+.8,w-1,w-1,1,lambda *q:BE[0]); par=n; rt.append(n); z+=2.5
# ---- 몸
G('up','b',(0,HIP,0)); G('hips','up',(0,HIP,0)); lil=cloth(LI,3.3)
B('hips',-6,32,-4,12,6,8,lil); B('hips',-5,32,-5,10,6,10,lil,.02); G('body','up',(0,38,0),(-4,0,0))
B('body',-5,37,-3,10,5,6,lil,.1); B('body',-4,37,-4,8,5,8,lil,.05); B('body',-5,41,-3,10,5,6,lil,.3); B('body',-4,41,-4,8,5,8,lil,.2)
G('chest','body',(0,45,0),(4,0,0)); B('chest',-6,45,-3,12,7,7,lil,.05); B('chest',-5,45,-5,10,6,9,lil,.05)
def neckline(x,y,z,nx,ny,nz,i,j):
    if y>51.8-(x+6)*.16+(nz>0)*1.2: return skin(3.2)(x,y,z,nx,ny,nz,i,j)
    return GD[3] if y>50.8-(x+6)*.16+(nz>0)*1.2 else lil(x,y,z,nx,ny,nz,i,j)
B('chest',-7,50,-3,14,4,6,neckline); B('chest',-6,49,-4,12,5,8,neckline,.06)
B('chest',-6,43.2,-4,12,2,8,gold,.35); B('chest',-1.5,42.6,-5.2,3,3,1,gem,.1)      # 허리끈
def sash(x,y,z,nx,ny,nz,i,j): k=j+i*.0; return GD[3] if i in(0,) or (nz and i==4) else sh(PU,3+sn(j*1.3+i)*.8,i,j)
sg=G('sashg','chest',(5,53,-5),(0,0,-39)); B('sashg',2.5,37,-5.7,5,17,1,sash,.05)         # 어깨에서 허리로 두른 띠
B('chest',2,52,-4,6,3,8,cloth(PU,3),.35); B('chest',3.5,53.5,-5,3,3,1,gold,.1); B('chest',4.5,54.5,-5.4,1,1,1,gem)
# 등으로 흘러내리는 천
sc=s.chain('shawl','chest',(5,53,4.6),[(9,-14,6),(9,6,0),(9,6,0),(9,6,0)],[9,10,11,11],lambda x,y,z,nx,ny,nz,i,j: GD[3] if (i==0 or i>=9) and nz else sh(PU,2.8+1.1*sn(i*1.35+.6),i,j),d=1)
# 치마: 허리에서 겹겹이 내려오는 주름 천
pan=[]
for ring,(n,w,l,t,rp,r) in enumerate(((9,9,(8,8),-154,PU,5.2),(9,8,(6,6),-146,LI,5.6))):
    for i in range(n):
        a=360/n*i+(20 if ring else 0); x,zz=sn(rad(a))*r,-cs(rad(a))*r*.86; nn=f'sk{ring}_{i}'; off=0; p='hips'
        for j,L_ in enumerate(l):
            q=nn if j==0 else nn+'_1'; G(q,p,(x,37.5-off-ring*-.6,zz),((14+ring*7) if j==0 else -9,-a,0) if j==0 else (-9,0,0)); tot=sum(l)
            def fn(f,ii,jj,W_,H_,o=off,rp=rp,ring=ring,tot=tot,w=w):
                y=o+jj; hw=w/2-(.8 if y<2 else 0); X=abs(ii+.5-W_/2); e=y-(tot-2.2+X*X*-.09)
                if X>hw or e>1.4: return None
                if e>.2: return GD[3 if ii%2 else 2]
                return sh(rp,(3 if ring else 2.7)+1.2*math.cos(X*1.7)-(f=='south')*1.4+y*.03,ii,jj)
            s.k+=1; s.m.C(f'c{s.k}',q,(x-w/2,37.5-off-L_+ring*.6,zz),(w,L_,0),fn,.03,f'sk{ring}_{j}'); p=q; off+=L_
        pan.append((nn,a,ring))
# ---- 팔: 손끝에서 비늘이 기어오른다
def armp(y0,g):   # g: 비늘이 덮는 높이
    def p(x,y,z,nx,ny,nz,i,j):
        e=g+1.6*sn(math.atan2(x-math.copysign(9,x),z)*2+1)+(vn(x*.5,y*.5,z*.5)-.5)*5
        return scaly(SN,3.2+(nz<0)*.4-(nx!=0)*.2,i,y,i,j) if y<e else (sh(SN,5,i,j) if y<e+.8 else skin(3.2)(x,y,z,nx,ny,nz,i,j))
    return p
for sd,q in(('right',1),('left',-1)):
    X=q*8.6; a=G(sd+'_arm','chest',(q*7.2,52.4,0),(0,0,q*7)); ap=armp(0,34); B(a,X-2.5,49.4,-2.5,5,5,5,ap if q<0 else cloth(PU,3),.3); B(a,X-2,41,-2,4,11,4,ap); 
    for k,y in enumerate((47.6,46.4,45.2)): B(a,X-2,y,-2,4,1,4,gold,.55-.05*k)
    B(a,X-1.5,48.2,-3.6,3,2,2,gold,-.1); B(a,X-.5,48.6,-4,1,1,1,gem,.1)           # 뱀 모양 팔찌
    f=G(sd+'_fore',a,(X,41.4,0),(18,0,0)); B(f,X-2,30.5,-2,4,11,4,ap,.08); B(f,X-2,31.5,-2,4,2,4,gold,.5)
    h=G(sd+'_hand',f,(X,30.6,0)); B(h,X-1.5,27.4,-2,3,4,4,lambda x,y,z,nx,ny,nz,i,j: scaly(SN,3.4,i,y,i,j),.12)
    for k in range(4):
        z0=-2.1+k*1.1; n=G(f'{sd}_f{k}',h,(X,27.8,z0+.5),(0,0,-q*(8+3*(k%2)))); B(n,X-.5,24.4,z0,1,4,1,lambda x,y,z,nx,ny,nz,i,j: (GD[3] if y<25.6 else SN[4 if j%2 else 3]),.02,'fg')
    n=G(f'{sd}_f4',h,(X,29.6,-2),(38,0,0)); B(n,X-.5,26.8,-2.8,1,3,1,lambda x,y,z,nx,ny,nz,i,j: GD[3] if y<27.6 else SN[4],.05,'fh')
# ---- 얼굴
G('neck','chest',(0,53.5,0),(6,0,0)); B('neck',-2.5,53,-2.5,5,6,5,lambda x,y,z,nx,ny,nz,i,j: SKN[2] if nz<0 else scaly(SN,3,i,y,i,j)); B('neck',-3,53.6,-3,6,1,6,gold,.2)
G('head','neck',(0,58.5,0),(-2,0,0))
half=["sssssss","sssssss","ssshhhh","sssbbbs","sbbssss","sssssss","LLLLLss","LwGkGss","swYkYss","ssdYdss","cppsssn","gcpssss","ssssomm","csssser"]
pal=dict(s=SKN[3],h=SKN[4],b=rgb('#4a5a34'),L=K0,w=lit(rgb('#fbffe8')),y=lit(EY[2]),G=lit(rgb('#58d024')),Y=lit(rgb('#ccff5c')),o=rgb('#eca488'),e=rgb('#f4b8a0'),r=rgb('#e87890'),k=K0,d=rgb('#d89478'),p=rgb('#fbb09c'),n=rgb('#e8a486'),m=rgb('#c03c68'),c=SN[5],g=SN[4])
def face(x,y,z,nx,ny,nz,i,j):
    if nz<0: k=half[j][int(6-math.floor(abs(x)))]; return pal['L'] if False else pal[k]
    if ny<0: return SKN[1]
    if nx and z<1.5+(y-66)*-.35 and y<71: return SKN[2] if (int(y)*3+int(z))%7 else SN[4]
    return scaly(SN,2.7,i,j,i,j)
B('head',-7,60,-7,14,14,13,face); B('head',-6,59,-7,12,1,11,lambda x,y,z,nx,ny,nz,i,j:SKN[3] if nz<0 and abs(x)<5.1 else SKN[2],.0); B('head',-4,58,-6.8,8,1,9,lambda x,y,z,nx,ny,nz,i,j:SKN[2] if nz<0 else SKN[1],.0)
B('head',-1,63,-7.7,2,2,1,lambda x,y,z,nx,ny,nz,i,j:SKN[4] if j==0 else SKN[3] if nz<0 else SKN[2],-.12)        # 코
G('lids','head',(0,68,-7)); 
for q in(1,-1): B('lids',-1.5+q*3.5-1.5+.0,64,-7.35,4 if 0 else 4,4,1,lambda x,y,z,nx,ny,nz,i,j: SKN[3] if j<3 else K0,.02)
# 금빛 머리띠와 월계 잎
B('head',-7,70.4,-7,14,2,13,gold,.45); B('head',-1.5,69.8,-8.4,3,3,1,gem,.15); B('head',-2.5,69,-8,5,5,1,lambda x,y,z,nx,ny,nz,i,j: None if (i in(0,4) and j in(0,4)) else gold(x,y,z,nx,ny,nz,i,j),0)
for q in(1,-1):
    for k in range(3): s.blade(f'lf{k}{q}','head',(q*(2.8+k*1.9),71.4,-7.9),(8,0,-q*(58+k*6)),3,[(5,0)],GD,POINT,'leaf',True,2,4.2,share='lf')
    B('head',q*7.4-.5,60.4,-2,1,3,2,gold,.1); B('head',q*7.4-.5,59.2,-1.5,1,1,1,gem,.15)
# 머리 뒤와 옆을 덮는 가는 뱀 다발. 얼굴 둘레는 비워 둔다
B('head',-7,72,-6,14,3,12,lambda x,y,z,nx,ny,nz,i,j: scaly(SN,2.6+ny*.6,i,j,i,j),.35); B('head',-6,74,-4,12,2,10,lambda x,y,z,nx,ny,nz,i,j: scaly(SN,2.8+ny*.6,i,j,i,j),.2)
lk=[]
for i,(x,y,z,rx,rz,sg_,w) in enumerate(((7.2,73,-5.4,-4,14,((6,0,0),(6,0,-12),(5,-4,-16),(4,-10,-10)),3),(7.8,73,-1.6,2,12,((7,0,0),(7,0,-10),(6,8,-6),(5,-20,4)),4),(7.4,73,2.6,12,12,((7,0,0),(8,-2,-8),(7,6,0),(6,-14,6)),4),(5,73,6.4,20,8,((8,0,0),(8,-12,-6),(8,2,2),(7,-10,4)),5),(1.6,73.6,7,22,0,((8,0,0),(9,-14,0),(9,0,0),(8,-10,0)),5))):
    for q in(1,-1): lk.append((s.chain(f'lk{i}{"r" if q>0 else "l"}_','head',(q*x,y,z),[(l,a if z<5 else a,q*b*(-1 if j else 1)*(1 if j==0 else -1)) for j,(l,a,b) in enumerate(sg_)],[w,w,w-1,max(2,w-2)],lambda x,y,z,nx,ny,nz,i,j: scaly(SN,3.1+(nz<0)*.4-(nx!=0)*.2,i,y,i,j),(rx,0,q*rz)),i,q))
# ---- 머리의 뱀 아홉
SL=5.2; NS=6
AW=[((0,75,-2),[(0,82,1),(0,88,-3),(0,88,-10)],(0,-.25,-1)),((4.5,75,-2),[(8,82,0),(13,85,-4),(12.5,83,-11)],(.12,-.3,-1)),((7,73,1),[(14,78,4),(20,79,-1),(20,75,-8)],(.3,-.3,-1)),((7,68,3),[(15,69,7),(22,66,3),(22,62,-5)],(.35,-.1,-1)),((3.5,74,6),[(6,83,12),(12,90,9),(11,91,1)],(.25,-.2,-1))]
SP=[None,None,[(12,71,2),(13.5,61,-1),(12,52,-5),(9,47,-8)],[(12,63,7),(14,53,7),(12,45,5),(15,42,1)],[(5,69,12),(6.5,57,12),(4,47,11),(8,41,11)]]
mr=lambda v:(-v[0],v[1],v[2]); HA=[(*AW[0],SP[0])]
for a,p in list(zip(AW,SP))[1:]: HA+=[(*a,p),(mr(a[0]),[mr(v) for v in a[1]],mr(a[2]),p and [mr(v) for v in p])]
RI=[]; BI=[]
for o,p,f,_ in HA:
    d=1 if o[0]>0 else -1 if o[0]<0 else 0; a=abs(o[0]); low=o[1]<72
    RI.append(([(o[0]+d*(6 if low else a*.7),o[1]+9-3*low,o[2]+3),(o[0]+d*(12 if low else a*1.5),o[1]+19-3*low,o[2]+3),(o[0]+d*(12 if low else a*1.7),o[1]+26-4*low,o[2]-3)],(-d*.1,-.35,-1)))
    BI.append(([(o[0]*1.3+d*3,o[1]+4,o[2]-8),(o[0]*1.25+d*3,o[1]+1,o[2]-18),(o[0]*.9+d*2,o[1]-8,o[2]-30)],(-d*.15,-.3,-1)))
def pose(i,m):
    o,a,f,p=HA[i]; 
    if m=='A': return [o]+a,f
    if m=='S': return ([o]+p,(p[-1][0]*.05,-.25,-1)) if p else ([o]+a,f)
    q=(RI if m=='R' else BI)[i]; return [o]+q[0],q[1]
C0=np.array([0,58.5,0])
def solve(i,mix,wig=1,ph=0.,amp=1):
    """mix: [(자세, 몫)] → 마디 각도 여섯과 머리 각도"""
    P=None; F=np.zeros(3)
    for m,w in mix:
        if w<=0: continue
        c,f=pose(i,m); c=np.array(spline(c,NS)); P=c*w if P is None else P+c*w; F=F+nrm(f)*w
    M=np.eye(3); out=[]
    for j in range(NS):
        d=nrm(P[j+1]-P[j]); k=.09*wig*(1+j*.55); d=nrm(d+np.array([sn(ph-j*1.05)*k,sn(ph*2-j)*k*.25,cs(ph-j*.9+1)*k*.6])); r=arc(np.array([0,1.,0]),M.T@d); out.append(euler(r)); M=M@r
    zz=-nrm(F+np.array([.22*sn(ph*1+i),.12*sn(ph*2+i),0])*wig); up=np.array([0,1.,0]); xx=nrm(np.cross(up,zz)); yy=np.cross(zz,xx); out.append(euler(M.T@np.stack([xx,yy,zz],1))); return out
hn=[]
def sbody(x,y,z,nx,ny,nz,i,j): return sh(BE,2.7-(.9 if int(y)%3==0 else 0),0,0) if nz<0 and abs(x-sbody.c)<1.1 else (LI[2] if int(y)%8<2 and nz>=0 else scaly(SN,3.4-(nx!=0)*.2,i,y,i,j))
def shead(c,ty):
    def p(x,y,z,nx,ny,nz,i,j):
        if ny<0: return BE[2]
        if nx: a=z-c[2]; return SN[5 if (int(a)+j)%3==0 else 4] if y>ty+.4 else BE[2]
        if nz<0: return SN[4]
        return SN[2] if (abs(x-c[0])<.9 and i%2 and j%3==0) else SN[5 if abs(x-c[0])>1 else 4]
    return p
for i,(o,_,_,_) in enumerate(HA):
    r=solve(i,[('A',1)],0); x,y,z=o; p='head'; names=[]; sbody.c=x
    for j in range(NS):
        n=f'h{i}' if j==0 else f'h{i}_{j+1}'; G(n,p,(x,y+SL*j,z),r[j]); w=(5,5,4,4,4,3)[j]; c=x
        def fn(X,Y,Z,nx,ny,nz,a,b,c=c): sbody.c=c; return sbody(X,Y,Z,nx,ny,nz,a,b)
        B(n,x-w/2,y+SL*j-.8,z-w/2,w,7,w,fn,.03*(j%2)); names.append(n); p=n
    ty=y+SL*NS; h=G(f'h{i}_head',p,(x,ty,z),r[NS]); names.append(h); q=shead(o,ty)
    B(h,x-2.5,ty-1,z-4,5,3,6,q,.08); B(h,x-1.5,ty-1,z-7,3,2,3,q); B(h,x-2,ty+1.4,z-3.4,4,1,4,q)
    G(f'h{i}_eye',h,(x,ty+1,z-3))
    for e in(-1,1): B(f'h{i}_eye',x+e*2.4-.5,ty+.4,z-3.6,1,1,2,lambda X,Y,Z,nx,ny,nz,a,b: lit(rgb('#fff3a0')) if a==0 else lit(rgb('#ffb81c')),.16,'hey')
    k=G(f'h{i}_jaw',h,(x,ty-1,z+1),(-4,0,0)); B(k,x-2,ty-2,z-6,4,1,7,lambda X,Y,Z,nx,ny,nz,a,b: rgb('#d83860') if ny>0 else BE[2],0,'hj')
    k=G(f'h{i}_tg',h,(x,ty-1,z-5)); s.k+=1; s.m.C(f'c{s.k}',k,(x-1,ty-.7,z-12),(2,0,6),lambda f,a,b,w,h_: rgb('#ff3c6c') if f in('up','down') and ((b if f=='down' else b)>1 or a==0) else None,0,'htg')
    hn.append(names)
def hair(mix,k=1,wig=lambda t:1,jaw=lambda t,i:0,only=None):
    """mix(t,i) → [(자세, 몫)]"""
    for i in range(9):
        ph=lambda t,i=i: TAU*k*t/s.L+i*2.1
        s.frames(hn[i],lambda t,i=i: solve(i,mix(t,i),wig(t),ph(t)))
        s.mv(f'h{i}_jaw',lambda t,i=i:(-jaw(t,i),0,0)); s.mv(f'h{i}_tg',lambda t,i=i:(6*sn(t*40+i),12*sn(TAU*3*t/s.L+i),0),scale=lambda t,i=i:(1,1,max(.01,sm(.75,.95,sn(TAU*(2*k)*t/s.L+i*1.9)))))
        s.mv(f'h{i}_eye',scale=lambda t,i=i: (lambda q:(1,1,1) if q<.5 else (1,.01,.01))(sum(w for m,w in mix(t,i) if m=='S')))
wv=lambda k,ph=0: (lambda t: sn(TAU*k*t/s.L+ph))
def soft(k=1,amp=1,back=lambda t:0):
    """천, 가는 뱀 다발의 흔들림. back은 바람에 뒤로 밀리는 정도"""
    for j,n in enumerate(sc): s.mv(n,lambda t,j=j:(-back(t)*(13,9,-3,-6)[j]+amp*(2+j)*sn(TAU*k*t/s.L-j*.8),0,amp*2*sn(TAU*k*t/s.L-j*.6+1)))
    for n,a,ring in pan: s.mv(n,lambda t,a=a,ring=ring:(back(t)*-9*cs(rad(a))+amp*3.5*sn(TAU*k*t/s.L-rad(a)-ring*.6),0,amp*2*sn(TAU*k*t/s.L+rad(a)))); s.mv(n+'_1',lambda t,a=a:(amp*5*sn(TAU*k*t/s.L-rad(a)-1.3),0,0))
    for ch,i,q in lk:
        for j,n in enumerate(ch): s.mv(n,lambda t,i=i,j=j,q=q:(-back(t)*(9 if i>1 else 5)*(1 if j<2 else .5)+amp*(1.4+j*1.5)*sn(TAU*k*t/s.L-j*.9+i*1.3),0,amp*(1+j*1.4)*sn(TAU*k*t/s.L-j*.9+i*1.7+q)))
def blink(*at): s.mv('lids',scale=lambda t:(1,1,1) if any(abs(t-a)<.09 for a in at) else (1,.01,.01))
def tail(fn): s.frames(tn,lambda t:tframes(fn(t)))
def rattle(on):
    for j,n in enumerate(rt): s.mv(n,lambda t,j=j:(0,on(t)*9*sn(t*70+j),on(t)*6*sn(t*60)))
def fing(open_):
    for sd,q in(('right',1),('left',-1)):
        for k in range(4): s.mv(f'{sd}_f{k}',lambda t,k=k,q=q:(open_(t)*(k-1.5)*-9,0,q*(-26*(1-open_(t))+14*open_(t))+3*sn(TAU*t/s.L*2+k)))
# ---- 동작
# 서 있기: 똬리 위에서 숨 쉬며 천천히 몸을 돌린다
s.clip('idle',4,10); hp=lambda t:(1.3*sn(TAU*t/4),HIP+.9*sn(TAU*t/2),0); tail(lambda t:coil(t,4,hp(t)))
for n in('tail0','up'): s.mv(n,pos=lambda t:tuple(a-b for a,b in zip(hp(t),(0,HIP,0))))
s.mv('hips',lambda t:(0,5*sn(TAU*t/4),2.5*sn(TAU*t/4))); s.mv('body',lambda t:(1.6*sn(TAU*t/2),4*sn(TAU*t/4-.5),-4*sn(TAU*t/4-.3))); s.mv('chest',lambda t:(-1.5*sn(TAU*t/2-.6),3*sn(TAU*t/4-.9),-3*sn(TAU*t/4-.8))); s.mv('head',lambda t:(1.5*sn(TAU*t/2-1),-6*sn(TAU*t/4-.7),4*sn(TAU*t/4-1)))
s.mv('right_arm',lambda t:(10+4*sn(TAU*t/4),0,5+3*sn(TAU*t/2-1))); s.mv('right_fore',lambda t:(26+6*sn(TAU*t/4-.7),0,-6)); s.mv('left_arm',lambda t:(-4+4*sn(TAU*t/4+2),0,-12-3*sn(TAU*t/2))); s.mv('left_fore',lambda t:(44+6*sn(TAU*t/4+1),0,32)); s.mv('right_hand',lambda t:(-12,0,-8*sn(TAU*t/4))); s.mv('left_hand',lambda t:(-10,0,10)); fing(lambda t:.45+.2*sn(TAU*t/4)); soft(); blink(1.1,3.2); rattle(lambda t:.12)
# 기어가기: 몸을 앞으로 기울이고 물결이 꼬리로 흘러간다
s.clip('walk',1.3,20); hw=lambda t:(2.6*sn(TAU*t/1.3+.5),HIP-2+.8*sn(2*TAU*t/1.3),-3); tail(lambda t:slither(t,1.3,hw(t)))
for n in('tail0','up'): s.mv(n,pos=lambda t:tuple(a-b for a,b in zip(hw(t),(0,HIP,0))))
S=lambda ph=0:(lambda t:sn(TAU*t/1.3+ph)); a=S(.5)
s.mv('hips',lambda t:(-6,13*S(1.2)(t),6*S(.5)(t))); s.mv('body',lambda t:(-12+2*sn(2*TAU*t/1.3),-9*S(.7)(t),-8*S(.4)(t))); s.mv('chest',lambda t:(-3,-7*S(.2)(t),-5*S(0)(t))); s.mv('neck',lambda t:(10,0,3*S(0)(t))); s.mv('head',lambda t:(6,7*S(.3)(t),5*S(-.2)(t)))
s.mv('right_arm',lambda t:(-14+16*S(.6)(t),0,16+4*S()(t))); s.mv('right_fore',lambda t:(34+10*S(0)(t),0,-10)); s.mv('left_arm',lambda t:(22-16*S(.6)(t),0,-14+4*S()(t))); s.mv('left_fore',lambda t:(46-10*S(0)(t),0,14)); s.mv('right_hand',lambda t:(-20,0,0)); s.mv('left_hand',lambda t:(-24,0,0)); fing(lambda t:.6); soft(1,1.5,lambda t:1.2); blink(); rattle(lambda t:.2)
# 깨어난 뱀 3, 6, 9마리
for n in(3,6,9): s.clip(f'snakes_{n}',3.6,10); hair(lambda t,i,n=n:[('A' if i<n else 'S',1)],1 if n<9 else 2,lambda t,n=n:{3:.8,6:1,9:1.25}[n])
# 석화의 시선: 몸을 세우고 뱀이 모두 일어선 뒤, 몸을 내밀며 눈빛을 쏜다
def act(name,L,fps,H,body,chest,neck,head,ra,rf,la,lf,open_,path=None,back=lambda t:0,amp=1):
    s.clip(name,L,fps); h=lambda t:tuple(H(t)); tail((lambda t:coil(t,L,h(t),tight=0)) if path is None else path(h))
    for n in('tail0','up'): s.mv(n,pos=lambda t:tuple(a-b for a,b in zip(h(t),(0,HIP,0))))
    for b,f in dict(body=body,chest=chest,neck=neck,head=head,right_arm=ra,right_fore=rf,left_arm=la,left_fore=lf).items(): s.mv(b,(lambda t,f=f:tuple(f(t))))
    fing(open_); soft(max(1,round(L)),amp,back)
z3=(0,0,0); RA0=(10,0,5); RF0=(26,0,-6); LA0=(-4,0,-12); LF0=(44,0,32); tr=lambda t:sn(t*46)*.9
act('gaze_ready',2,20,ez((0,0,HIP,0),(.5,0,HIP+7,3),(2,0,HIP+9,4)),lambda t:(lambda v:(v[0],0,tr(t)*sm(.6,1.8,t)))(ez((0,0),(.5,12),(2,16))(t)),ez((0,*z3),(.5,8,0,0),(2,10,0,0)),ez((0,*z3),(.5,-4,0,0),(2,-8,0,0)),ez((0,*z3),(.6,-14,0,0),(2,-20,0,0)),
    ez((0,*RA0),(.5,34,0,62),(2,30,0,78)),ez((0,*RF0),(.5,30,0,-10),(2,52,0,-30)),ez((0,*LA0),(.5,34,0,-62),(2,30,0,-78)),ez((0,*LF0),(.5,30,0,10),(2,52,0,30)),lambda t:sm(0,.5,t),amp=.7)
hair(lambda t,i:[('A' if i<6 else 'S',1-sm(.05*i*.5,.45+.05*i,t)),('R',sm(.05*i*.5,.45+.05*i,t))],3,lambda t:.8+.5*sm(.5,2,t),lambda t,i:30*sm(.7,1.4,t)); blink(); rattle(lambda t:sm(.1,.4,t))
act('gaze',2.9,20,ez((0,0,HIP+9,4),(.16,0,HIP+3,-5),(2.2,0,HIP+3,-5),(2.9,0,HIP,0)),lambda t:(lambda v:(v[0],0,tr(t)*.5*(t<2.2)))(ez((0,16),(.15,-20),(2.2,-18),(2.9,0))(t)),ez((0,10,0,0),(.15,-6,0,0),(2.2,-6,0,0),(2.9,*z3)),ez((0,-8,0,0),(.15,6,0,0),(2.2,6,0,0),(2.9,*z3)),ez((0,-20,0,0),(.15,18,0,0),(2.2,16,0,0),(2.9,*z3)),
    ez((0,30,0,78),(.15,-26,0,48),(2.2,-22,0,44),(2.9,*RA0)),ez((0,52,0,-30),(.15,22,0,-6),(2.2,22,0,-6),(2.9,*RF0)),ez((0,30,0,-78),(.15,-26,0,-48),(2.2,-22,0,-44),(2.9,*LA0)),ez((0,52,0,30),(.15,22,0,6),(2.2,22,0,6),(2.9,*LF0)),lambda t:1-sm(2.2,2.9,t)*.5,back=lambda t:1.5*sm(0,.12,t)*(1-sm(2.1,2.7,t)),amp=1.2)
hair(lambda t,i:(lambda q,e:[('R',(1-q)*(1-e)+.62*q*(1-e)),('B',.38*q*(1-e)),('A' if i<6 else 'S',e)])(sm(0,.14,t),sm(2.2,2.85,t)),4,lambda t:1.2,lambda t,i:34*(1-sm(2.1,2.5,t))); blink(); rattle(lambda t:1-sm(.1,.5,t))
# 뱀 풀기: 두 손을 치켜들어 뱀을 모으고 1초에 앞으로 뿌린다
act('release',2.2,20,ez((0,0,HIP,0),(.45,0,HIP+5,4),(.8,0,HIP+6,5),(1,0,HIP-7,-7),(1.5,0,HIP-6,-6),(2.2,0,HIP,0)),ez((0,*z3),(.45,16,0,0),(.8,20,0,0),(1,-34,0,0),(1.5,-30,0,0),(2.2,*z3)),ez((0,*z3),(.45,8,0,0),(.8,10,0,0),(1,-12,0,0),(1.5,-10,0,0),(2.2,*z3)),ez((0,*z3),(1,14,0,0),(1.5,14,0,0),(2.2,*z3)),ez((0,*z3),(.8,-4,0,0),(1,24,0,0),(1.5,22,0,0),(2.2,*z3)),
    ez((0,*RA0),(.45,128,0,22),(.8,138,0,26),(1,38,0,14),(1.5,32,0,16),(2.2,*RA0)),ez((0,*RF0),(.45,60,0,-20),(.8,72,0,-26),(1,2,0,0),(1.5,6,0,0),(2.2,*RF0)),ez((0,*LA0),(.45,136,0,-22),(.8,146,0,-26),(1,46,0,-14),(1.5,40,0,-16),(2.2,*LA0)),ez((0,*LF0),(.45,60,0,20),(.8,72,0,26),(1,2,0,0),(1.5,6,0,0),(2.2,*LF0)),ez((0,.4),(.45,0),(.85,0),(1,1),(1.6,1),(2.2,.5)) and (lambda t:ez((0,.4),(.45,0),(.85,0),(1,1),(1.6,1),(2.2,.5))(t)[0]),back=lambda t:1.4*sm(.85,1,t)*(1-sm(1.2,1.8,t)),amp=1.2)
hair(lambda t,i:(lambda r,b:[('A' if i<6 else 'S',1-r-b),('R',r),('B',b)])(.8*sm(.1,.6,t)*(1-sm(.86,1,t)),.7*sm(.86,1.02,t)*(1-sm(1.3,2,t))),3,lambda t:1,lambda t,i:24*sm(.86,1,t)*(1-sm(1.2,1.5,t))); blink(); rattle(lambda t:.3)
# 허물벗기: 몸을 비틀다 0.7초에 허물에서 미끄러져 나와 물러난다
act('molt',1.9,20,lambda t:(lambda v:(4*sn(t*21)*sm(0,.2,t)*(1-sm(.6,.75,t)),v[0],v[1]))(ez((0,HIP,0),(.4,HIP-8,0),(.7,HIP-3,0),(.95,HIP-13,4),(1.4,HIP-8,2),(1.9,HIP,0))(t)),lambda t:(ez((0,0),(.4,-26),(.7,14),(.95,-24),(1.4,-12),(1.9,0))(t)[0],22*sn(t*21)*(1-sm(.6,.75,t))*sm(0,.2,t),0),lambda t:(0,-14*sn(t*21)*(1-sm(.6,.75,t))*sm(0,.2,t),0),lambda t:(ez((0,0),(.4,-10),(.95,16),(1.9,0))(t)[0],0,0),lambda t:(ez((0,0),(.4,-16),(.95,16),(1.9,0))(t)[0],0,0),
    ez((0,*RA0),(.4,40,30,-14),(.65,40,30,-14),(.9,-40,0,54),(1.4,-20,0,40),(1.9,*RA0)),ez((0,*RF0),(.4,96,0,-50),(.65,96,0,-50),(.9,24,0,0),(1.9,*RF0)),ez((0,*LA0),(.4,40,-30,14),(.65,40,-30,14),(.9,-40,0,-54),(1.4,-20,0,-40),(1.9,*LA0)),ez((0,*LF0),(.4,96,0,50),(.65,96,0,50),(.9,24,0,0),(1.9,*LF0)),lambda t:sm(.7,.9,t),back=lambda t:-1.6*sm(.7,.85,t)*(1-sm(1.2,1.7,t)),amp=1.4,
    path=lambda h:(lambda t:(lambda q,A,C:[a*(1-q)+c*q for a,c in zip(A,C)])(sm(.62,.85,t)*(1-sm(1.3,1.9,t)),coil(t,1.9,h(t)),slither(-t,.95,h(t),A=15))))
hair(lambda t,i:(lambda r:[('A' if i<6 else 'S',1-r),('B',r)])(.45*sm(.65,.85,t)*(1-sm(1.1,1.7,t))),3,lambda t:1.5); blink(.2,.45,.5); rattle(lambda t:.4)
# 독사의 포옹: 깨어난 뱀이 0.15초에 앞으로 뻗어 문다
for N in(3,6,9):
    act(f'bite_{N}',.8,30,ez((0,0,HIP,0),(.07,0,HIP+1,2),(.15,0,HIP-1,-5),(.8,0,HIP,0)),ez((0,*z3),(.07,8,0,0),(.15,-14,0,0),(.8,*z3)),ez((0,*z3),(.8,*z3)),ez((0,*z3),(.8,*z3)),ez((0,*z3),(.07,-4,0,0),(.15,10,0,0),(.8,*z3)),ez((0,*RA0),(.15,-20,0,26),(.8,*RA0)),ez((0,*RF0),(.8,*RF0)),ez((0,*LA0),(.15,-20,0,-26),(.8,*LA0)),ez((0,*LF0),(.8,*LF0)),lambda t:.7,back=lambda t:sm(.07,.15,t)*(1-sm(.3,.8,t)))
    hair(lambda t,i,N=N:(lambda b:[('A' if i<N else 'S',1-b),('B',b)])(sm(.05,.14,t)*(1-sm(.28,.75,t)) if i<N else 0),1,lambda t:.4,lambda t,i:42*sm(0,.09,t)*(1-sm(.13,.17,t))); blink(); rattle(lambda t:0)
    for i in range(N): s.mv(f'h{i}',scale=lambda t,i=i:(1,1+(.5+.08*(i%3))*sm(.05,.14,t)*(1-sm(.26,.6,t)),1))
os.makedirs(OUT,exist_ok=True); s.save(OUT)
