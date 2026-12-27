"""하드 메두사 새 도안: 뱀의 여왕. 실행: python3 hard2.py <결과 폴더>
일반 메두사(medusa2.py)가 끝까지 저주받은 모습이다. 등 뒤로 코브라의 목덜미가 펼쳐지고 머리의 뱀은 열두 마리 모두 코브라다.
금(crack)은 텍스처 세 장으로 나눈다: hard, hard_1(체력 2/3 아래), hard_2(1/3 아래). 자리는 셋이 같다.
뱀은 h0~h11이고 크기를 0으로 하면 그루터기가 드러난다. 동작 이름과 길이는 게임의 medusa_hard와 같다."""
from kit import *
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'
SN=ramp('04141a 08282e 0e4446 166a62 249a82 5cd0a4 c0ffd8'); BE=ramp('5c4424 947040 c8a462 ecd49a fff4cc'); SK=ramp('68707c a0b0b0 d0dccc f2f2e2 fffcf0 ffffff')
WI=ramp('22040e 480818 781028 ac1c38 dc3c50 ff8c84'); GD=ramp('4a2404 8a4c0c cc8018 f8b830 ffe070 fffad0'); EY=ramp('b86808 ffb818 ffe858 ffffdc'); BZ=ramp('1a1420 2c2434 44384c 645468 94849c'); K0=rgb('#0a0c14'); CR=(rgb('#f0a020'),rgb('#c86c0c'))
ST=ramp('2e3234 474c4c 636966 82887f a3a89c c6c9ba e2e3d4')
LEVEL=0; DY=8; HIP=42.
CELL=8.5
@lru_cache(None)
def seedp(a,b,c): r=random.Random(a*7919+b*104729+c*1299709); return a+r.random(),b+r.random(),c+r.random(),r.random()
def cell(x,y,z):
    x,y,z=x/CELL,y/CELL,z/CELL; X,Y,Z=math.floor(x),math.floor(y),math.floor(z); best=None
    for a in(-1,0,1):
        for b in(-1,0,1):
            for c in(-1,0,1):
                p=seedp(X+a,Y+b,Z+c); d=(p[0]-x)**2+(p[1]-y)**2+(p[2]-z)**2
                if best is None or d<best[0]: best=(d,(X+a,Y+b,Z+c),p[3])
    return best
def cracked(x,y,z,n):
    """그 픽셀에 금이 지나가나. n은 면의 방향"""
    a=cell(x,y,z); lim=(0,.52,.8)[LEVEL]-(.16 if z>14 else 0)
    if vn(x*.045+3,y*.045,z*.045+7)*1.15>lim+.1: return False
    for d in((1,0,0),(0,1,0),(0,0,1)):
        if abs(n[0])*d[0] or abs(n[1])*d[1] or abs(n[2])*d[2]: continue
        b=cell(x+d[0],y+d[1],z+d[2])
        if b[1]!=a[1]: return (a[2]*7+b[2]*5)%1<(.62 if LEVEL==1 else .85)
    return False
class Q(K):
    crack=False
    def B(s,g,x,y,z,w,h,d,fn,infl=0,share=None):
        if s.crack and LEVEL and share is None:
            f0=fn
            def fn(X,Y,Z,nx,ny,nz,i,j):
                c=f0(X,Y,Z,nx,ny,nz,i,j)
                return lit(CR[(i+j)%3>0]) if c is not None and cracked(X,Y,Z,(nx,ny,nz)) else c
        super().B(g,x,y,z,w,h,d,fn,infl,share)
def make(level):
    global LEVEL,s
    LEVEL=level; s=Q('hard',size=1024); body(); return s
def scaly(rp,b,x,y,i,j,big=3):
    r=math.floor(y/big); q=(x+(r%2)*2)%4; k=(y/big)%1; return sh(rp,b+(1 if k>.6 and 1<=q<3 else 0)-(1.1 if q<1 else .5 if k<.34 else 0),i,j)
def mail(rp,b,edge=None,w=6,h=5):
    """비늘 갑옷: 아래가 뾰족한 미늘이 어긋나게 겹친다"""
    def p(x,y,z,nx,ny,nz,i,j):
        u=x if nz or ny else z; r=math.floor(y/h); q=(u+(r%2)*w/2)%w; t=(y/h)%1; c=abs(q-w/2)/(w/2); e=t-c*.55
        if e<0: return sh(rp,b-2,i,j)
        if e<.22 and edge: return edge[3 if q<w/2 else 2]
        return sh(rp,b+1.5*(1-t)+(q<w/2)*.35+(nz<0)*.3-(nx!=0)*.2,i,j)
    return p
def cloth(rp,b=3,f=1.25):
    return lambda x,y,z,nx,ny,nz,i,j: sh(rp,b+f*sn(math.atan2(x,-z)*13+sn(y*.16)*.8)+(nz<0)*.35-(nx!=0)*.25+ny*.6-(ny<0)*1.5,i,j)
skin=lambda b=3: lambda x,y,z,nx,ny,nz,i,j: SK[int(clamp(0,5,round(b+(nz<0)*.35-(nx!=0)*.35+ny*.5-(nz>0)*.4)))]
gold=lambda x,y,z,nx,ny,nz,i,j: GD[int(clamp(0,5,round(2.4+ny*1.2+(nz<0)*.5+((i+j)%3==0)*.8-(nx!=0)*.3)))]
gem=lambda *q: lit(EY[3 if (q[6]+q[7])==0 else 2 if q[6]==0 else 1])
NT=26; TL=[8.4]*NT; TW_=[14,15,15.6,16,16,16,15.6,15.2,14.8,14.2,13.6,13,12.4,11.8,11,10.4,9.6,9,8.2,7.6,6.8,6.2,5.6,5,4.4,4]
def dirs(P): return [nrm(b-a) for a,b in zip(P,P[1:])]
def tframes(P):
    out=[]; M=np.eye(3)
    for d in dirs(P):
        u=np.array([0,1,.6]); u=nrm(u-d*np.dot(u,d)); A=np.stack([np.cross(u,d),u,d],1); out.append(euler(M.T@A)); M=A
    return out
def drop(h,bend=6,end=8): x,y,z=h; return [h,(x*.9,y*.74,z-bend*.8),(x*.5,y*.44,z*.6-bend),(x*.2,y*.2+1.5,z*.3-bend*.2),(0,7.5,end)]
def coil(t,L,h=(0,HIP,0),lift=0,tight=0,k=1):
    P=drop(h,6,7); w=lambda ph:sn(TAU*k*t/L+ph)
    for q in range(1,31):
        u=q/30; a=.25+u*TAU*1.22; r=9+14*sm(0,.2,u)+7*sm(.5,1,u)-3*tight+.6*w(-u*9); y=7.8-5*u+max(0,u-.84)*(120+lift)*(1+.12*w(0))
        P.append((r*sn(a)*1.04,y,1+r*cs(a)))
    return along(spline(P,280),TL)
def slither(t,L,h=(0,HIP,0),lam=88,A=17):
    P=drop(h,5,10)
    for q in range(1,26):
        z=10+q*7.6; e=sm(6,60,z)*A; P.append((e*sn(TAU*(z/lam-t/L)),7.6-5*q/25,z))
    return along(spline(P,280),TL)
half=["sssssss","sssssss","sbbssss","sssbbss","sTTTsss","TTTTTss","LLLLLLs","sLwYkYs","ssdGkGs","gsssdsn","cgsssss","ccgssrr","scssssm","scssssx"]
def face(x,y,z,nx,ny,nz,i,j):
    if nz<0:
        k=half[j][int(6-math.floor(abs(x)))]
        if x>0 and (j,int(x)) in((9,3),(10,3),(12,3)): return lit(GD[4])            # 금빛 눈물 자국
        if LEVEL and x<0 and (j,int(-x)) in((((0,3),(1,4),(2,4),(3,5),(4,6))+(((9,6),(10,5),(11,5),(12,4),(13,4),(11,6),(1,2)) if LEVEL>1 else ()))): return lit(CR[0])
        return dict(s=SK[3],b=SN[1],T=SN[4],L=K0,w=lit(rgb('#fff8d8')),G=lit(EY[1]),Y=lit(EY[2]),k=K0,d=SK[2],n=SK[2],g=GD[3],c=SN[4],r=WI[3],m=WI[2],x=SK[2])[k]
    if ny<0: return SK[1]
    if nx and z<1.5+(y-74)*-.35 and y<79: return SK[2] if (int(y)*3+int(z))%6 else SN[4]
    return scaly(SN,2.7,i,j,i,j)
def body():
    global hn,pan,sc,tn,rt,ribs,plates,HA
    B=s.B; G=s.G; s.crack=True
    def tpaint(yc,w):
        def p(x,y,z,nx,ny,nz,i,j):
            v=abs(x) if ny>0 else w*.5+max(0,yc+w*.42-y)
            if ny<0 or v>w: return sh(BE,2.6-(1.1 if int(math.floor(z))%4==0 else 0)+(.5 if int(math.floor(z))%4==1 else 0)-abs(x)/w*2,i,j)
            d=abs((z%16.8)-8.4)/8.4+v/(w*.8)
            if d<.5: return scaly(WI,1.9 if d<.26 else 1.1,x if ny>0 else y,z,0,0)
            if d<.68: return GD[2 if (i+j)%3 else 3]
            return scaly(SN,2.7-(nx!=0)*.2-v/w*.6,x if ny>0 else y,z,i,j,4)
        return p
    # ---- 꼬리: 굵은 몸에 등판 갑옷과 가시
    REST=tframes(coil(0,4)); par='b'; z=0.; tn=[]
    for i in range(NT):
        n=f'tail{i}'; w=TW_[i]; G(n,par,(0,HIP,z),REST[i]); yc=HIP; p=tpaint(yc,w); l=TL[i]+3; W1=2*round(w/2); h2=round(w*.26)
        B(n,-W1/2,yc-h2,z-1.5,W1,2*h2,round(l),p); q=2*round(w*.4); B(n,-q/2,yc-round(w*.4),z-1.5,q,2*round(w*.4),round(l),p,.04); q=max(2,2*round(w*.26)); B(n,-q/2,yc-round(w*.46),z-1.5,q,2*round(w*.46),round(l),p,.02)
        if 4<i<NT-2:   # 등판: 뒤쪽이 들린 갑옷 비늘과 갈고리 가시
            top=yc+round(w*.46); g=G(f'pl{i}',n,(0,top,z),(9,0,0)); pw=max(3,round(w*.5)); pw+=pw%2
            B(g,-pw/2,top-.6,z-1,pw,2,9,lambda x,y,z_,nx,ny,nz,a,b,pw=pw,z=z: (GD[3] if ny>0 and (abs(x)>pw/2-1 or b==0) else sh(BZ,3.2-abs(x)*.25+(b%3==0)*-.8,a,b)) ,0,f'pl{pw}')
            hh=(9 if i<16 else 7 if i<21 else 5)
            def spike(x,y,z_,nx,ny,nz,a,b,hh=hh,z0=z,y0=top+1):
                if not nx: return None
                u=(z_-z0); v=y-y0; back=v*.75                      # 뒤로 휜 삼각형
                return None if u<back+(v/hh)**2*1.5 or u>back+(hh-v)*.62+.6 else GD[4] if v>hh-2.2 else sh(WI,1.6+v/hh*3,a,b)
            if i%2 or i>16: B(g,-.5,top+1,z,1,hh,hh+3,spike,0,f'spk{hh}')
        if i in(8,15,20): B(n,-W1/2,yc-h2-1,z+2,W1,2*h2+2,3,gold,.7); B(n,-round(w*.4),yc-round(w*.44),z+2,2*round(w*.4),2*round(w*.44),3,gold,.7)
        par=n; z+=TL[i]; tn.append(n)
    rt=[]
    for i in range(4): n=G(f'rat{i}',par,(0,HIP,z-1)); w=(6,6,5,4)[i]; B(n,-w/2,HIP-w/2,z-1,w,w,2,lambda x,y,z,nx,ny,nz,i,j: GD[int(clamp(0,5,2.6+ny-(nz!=0)))],.25); B(n,-w/2+.5,HIP-w/2+.5,z+.8,w-1,w-1,1,lambda *q:WI[0]); par=n; rt.append(n); z+=2.7
    for k,(a,b_,L_) in enumerate(((0,0,13),(0,120,9),(0,240,9))):     # 꼬리 끝의 금 칼날 셋
        g=G(f'st{k}',par,(0,HIP,z),(0,0,b_)); g2=G(f'st{k}b',g,(0,HIP,z),(-16 if k else -8,0,0))
        def bl(x,y,z_,nx,ny,nz,i,j,L_=L_,z=z):
            if not nx: return None
            u=z_-z; v=y-HIP; c=2.5*sn(u/L_*2.4); return None if abs(v-c)>2.4*max(0,1-u/L_)**.7+.2 else GD[5 if v>c+.8 else 3 if u<L_*.6 else 4]
        B(g2,-.5,HIP-2,z,1,7,L_,bl,.0)
    # ---- 몸: 비늘 갑옷
    G('up','b',(0,HIP,0)); G('hips','up',(0,HIP,0)); ml=mail(SN,1.9,GD); wc=mail(WI,1.7,GD,5,4)
    B('hips',-7,39,-4,14,7,8,ml); B('hips',-6,39,-5,12,7,10,ml,.02); G('body','up',(0,46,0),(-4,0,0))
    def bell(x,y,z,nx,ny,nz,i,j): return sh(BE,3-(1.2 if int(y)%3==0 else 0)-abs(x)*.2,i,j) if nz<0 and abs(x)<2.6 else ml(x,y,z,nx,ny,nz,i,j)
    B('body',-5,45,-3,10,5,6,bell,.1); B('body',-4,45,-4,8,5,8,bell,.05); B('body',-5,49,-3,10,5,6,bell,.3); B('body',-4,49,-4,8,5,8,bell,.2)
    G('chest','body',(0,53,0),(4,0,0))
    def nk(x,y,z,nx,ny,nz,i,j):
        e=y-(55.6+abs(x)*.95)
        if nz<=0 and z<0 and e>0 and abs(x)<5: return skin(3.1)(x,y,z,nx,ny,nz,i,j)
        return GD[4] if nz<0 and e>-1.1 and abs(x)<6 else wc(x,y,z,nx,ny,nz,i,j)
    B('chest',-6,53,-3,12,7,7,nk,.05); B('chest',-5,53,-5,10,6,9,nk,.05); B('chest',-7,58,-3,14,5,6,nk); B('chest',-6,57,-4,12,6,8,nk,.06)
    B('chest',-6,51.2,-4,12,2,8,gold,.4); B('chest',-1.5,50.4,-5.3,3,4,1,gold,.2); B('chest',-.5,51,-6,1,3,1,gem,.2)
    for q in(1,-1):                                            # 갈비를 감싼 금 뱀 장식
        for k in range(3): B('body',q*(3.4-k*.2)-1.5,49.6-k*1.8,-4.7,3,1,1,gold,.1)
    # 골반 갑옷 치마와 찢긴 천. 앞은 배 비늘이 보이게 벌어진다
    pan=[]
    for ring,(n,w,l,t,rp,r,y0) in enumerate(((8,8,(11,12),12,WI,6.2,45.4),(9,7,(8,),24,SN,7,46.2))):
        for i in range(n):
            a=360/n*(i+.5 if ring==0 else i); x,zz=sn(rad(a))*r,-cs(rad(a))*r*.84; nn=f'sk{ring}_{i}'; off=0; p='hips'; tot=sum(l); r_=random.Random(i+9); cut=[r_.choice([0,1,3,4,6]) for _ in range(w)]
            for j,L_ in enumerate(l):
                q=nn if j==0 else nn+'_1'; G(q,p,(x,y0-off,zz),(t+(30*max(0,cs(rad(a)))**2 if ring==0 else 0),-a,0) if j==0 else (-9,0,0))
                def fn(f,ii,jj,W_,H_,o=off,ring=ring,tot=tot,w=w,cut=cut,i=i):
                    y=o+jj; X=abs(ii+.5-W_/2)
                    if ring:                                    # 뾰족한 갑옷 조각
                        hw=w/2 if y<3 else w/2*(1-(y-3)/(tot-2.6)); 
                        return None if X>hw else GD[3 if ii<W_/2 else 2] if X>hw-1 or y==0 else lit(EY[1]) if X<.6 and y==2 else sh(SN,2.2+(ii<W_/2)*.8+(X<.6)*1.2-(f=='south')*1.2,ii,jj)
                    if y>=tot-cut[ii]: return None
                    if y>=tot-cut[ii]-1: return GD[2]
                    return sh(WI,2.6+1.2*math.cos(X*1.9+i)-(f=='south')*1.2-y*.04,ii,jj)
                s.k+=1; s.m.C(f'c{s.k}',q,(x-w/2,y0-off-L_,zz-(.5 if ring else 0)),(w,L_,1 if ring else 0),fn,.03,f'sk{ring}_{j}' if ring else None); p=q; off+=L_
            pan.append((nn,a,ring))
    B('hips',-7,44.6,-4,14,2,8,gold,.5); B('hips',-6,44.6,-5,12,2,10,gold,.5); B('hips',-2,43.6,-6.6,4,4,1,lambda x,y,z,nx,ny,nz,i,j: None if nz and (i in(0,3) and j in(0,3)) else gold(x,y,z,nx,ny,nz,i,j),.3); B('hips',-1,44.6,-7.3,2,2,1,gem,.2)
    tb=s.chain('tab','hips',(0,44.6,-7.4),[(9,48,0),(9,-24,0),(8,-20,0)],8,lambda x,y,z,nx,ny,nz,i,j: None if y<19.6+abs(x)*1.5 else GD[4] if y<21+abs(x)*1.5 else GD[3] if i in(0,7) else (lambda e: lit(EY[1]) if e<.9 else GD[3] if e<1.8 else sh(WI,2.6+.9*math.cos(x*1.3)-(int(y)%9==0)*.8,i,j))(math.hypot(x,(y%9)-4.5)),d=1); s.tb=tb
    # 허리에 매단 돌 얼굴: 돌이 된 이들의 가면
    msk=["_2333_","234443","304403","344243","234432","_3003_","__22__"]
    for k,(x,yy) in enumerate(((6.6,43.6),(-6.8,43))): G(f'msk{k}','hips',(x,yy,-5),(16,-34 if x>0 else 34,(-1)**k*8)); B(f'msk{k}',x-3,yy-8,-7.4,6,7,2,lambda X,y,z,nx,ny,nz,i,j: (None if msk[j][i]=='_' else ST[int(msk[j][i])+1] if msk[j][i]!='0' else ST[0]) if nz<0 else ST[3] if not nz and 1<=j<5 else None,.05,'msk'); B(f'msk{k}',x-.5,yy-1.4,-6.6,1,2,1,gold)
    # ---- 어깨: 위로 치켜 올라간 미늘 세 겹과 송곳니
    armp=lambda g0: (lambda x,y,z,nx,ny,nz,i,j: scaly(SN,3+(nz<0)*.4-(nx!=0)*.2,i,y,i,j) if y<g0+(vn(x*.5,y*.5,z*.5)-.5)*6 else skin(3)(x,y,z,nx,ny,nz,i,j))
    for sd,q in(('right',1),('left',-1)):
        X=q*8.8; a=G(sd+'_arm','chest',(q*7.4,60.6,0),(0,0,q*8)); ap=armp(57); B(a,X-2.5,57.4,-2.5,5,5,5,ap,.2); B(a,X-2,48.6,-2,4,12,4,ap,.15)
        for k,(w,l_,rz) in enumerate(((9,9,-26),(8,8,-2),(7,7,22))):
            g=G(f'{sd}_p{k}',a,(q*6.4,63.4-k*2.2,0),(0,0,q*-(rz+14)))
            def lame(x,y,z,nx,ny,nz,i,j,l_=l_,q=q,w=w):
                u=(x*q-6.4); 
                if ny or nz: 
                    e=abs(z)/(w/2) if ny else 0
                    if ny and u>l_-1.5-e*e*3.2+1.4: return None
                    if ny and (u>l_-3-e*e*3.2+1.4 or abs(z)>w/2-1): return GD[4 if ny>0 else 2]
                    return sh(SN,2.4+(ny>0)*1.1+(int(u)%3==0)*-.9,i,j) if ny else GD[2] if u<l_-3.4 else None
                return None
            B(g,6.4 if q>0 else -6.4-l_,62.6-k*2.2,-w/2,l_,2,w,lame,.02)
            for m_ in((0,) if k!=1 else (-2,2)): B(g,q*(l_+3.6)-1,64-k*2.2,m_-.5,2,(5,3,2)[k],1,lambda x,y,z,nx,ny,nz,i,j,q=q: GD[4] if j<2 else BE[3],-.05)
        for k,y in enumerate((55.4,54.2,53)): B(a,X-2,y,-2,4,1,4,gold,.6-.05*k)
        f=G(sd+'_fore',a,(X,49.2,0),(18,0,0)); fp=mail(SN,2.4,GD,4,4); B(f,X-2,37.4,-2,4,12,4,fp,.25); B(f,X-2,44,-2,4,3,4,gold,.7); B(f,X-2,37.6,-2,4,2,4,gold,.7)
        for k in range(3): g=G(f'{sd}_bl{k}',f,(X+q*2,46-k*2.6,.5),(0,0,q*(-26-k*4))); B(g,X+q*2-.5,46-k*2.6-1,-.5,1,8-k*1,3,lambda x,y,z,nx,ny,nz,i,j,H=8-k: None if nx and (i if nx<0 else 2-i)<0 or (nx and (z+.5)>3*(1-(H-1-j)/H)+.6) else GD[4] if j<2 else sh(WI,2+(H-j)*.3,i,j),0)       # 팔뚝의 갈고리 날
        h=G(sd+'_hand',f,(X,37.4,0)); B(h,X-1.5,33.8,-2.5,3,4,5,lambda x,y,z,nx,ny,nz,i,j: scaly(SN,3.2,i,y,i,j),.12)
        for k in range(4):   # 두 마디 손가락과 긴 금 발톱
            z0=-2.6+k*1.4; n=G(f'{sd}_f{k}',h,(X,34.2,z0+.5),(0,0,-q*(6+3*(k%2)))); B(n,X-.5,30.6,z0,1,4,1,lambda x,y,z,nx,ny,nz,i,j: SN[4 if j%2 else 3],.08,'fg'); n2=G(f'{sd}_c{k}',n,(X,30.8,z0+.5),(0,0,-q*16)); B(n2,X-.5,25.6,z0,1,5,1,lambda x,y,z,nx,ny,nz,i,j: GD[int(clamp(2,5,2+j*.8))],0,'cl')
        n=G(f'{sd}_f4',h,(X,36,-2.4),(42,0,0)); B(n,X-.5,31.6,-3.2,1,5,1,lambda x,y,z,nx,ny,nz,i,j: GD[4] if j>1 else SN[4],.05,'fh')
    # ---- 코브라의 목덜미: 등에서 부챗살처럼 펼쳐지는 막. 살마다 따로 움직인다
    G('hood','chest',(0,58,6),(-8,0,0)); ribs=[]
    RB=((53,17,-24),(57,25,-9),(61.5,31,6),(66,33,21),(70.5,31,37),(74.5,26,53),(77.5,19,70))
    for k,(y,L_,rz) in enumerate(RB):
        for q in(1,-1):
            zz=7.2+k*.16; g=G(f'rib{k}{"r" if q>0 else "l"}','hood',(q*2,y,zz),(0,q*-20,q*rz)); H_=12
            def mem(x,yy,z,nx,ny,nz,i,j,L_=L_,q=q,y=y,k=k):
                u=x*q-2; v=y+1-yy                             # v: 살에서 아래로 내려간 거리
                if not nz: return None
                e=L_-1.6-4.6*sn(pi*clamp(0,1,v/10))
                if u>e or u<0: return None
                if v<1.2: return GD[4]
                if u>e-1.3: return GD[3]
                t=u/L_
                if 1:
                    c=(u-L_*.62)**2/(L_*.05)**2/9+(v-6)**2/9
                    if k in(2,3,4) and c<1: return lit(EY[2]) if c<.16 else K0 if c<.45 else GD[3]
                    return sh(WI,1.1+3.2*t+.7*sn(u*.9+v*.5)-(int(v)%4==0)*.7,i,j)
            B(g,2 if q>0 else -2-L_,y-H_+1,zz,L_,H_,0,mem)
            B(g,2 if q>0 else -2-L_+2,y-.4,zz-.7,L_-2,1,1,lambda x,yy,z,nx,ny,nz,i,j,L_=L_,q=q: GD[int(clamp(1,5,1.6+(x*q)/L_*2.6))],.12)
            B(g,q*(L_+.5)-1.5,y-.4,zz-.7,3,1,1,lambda *a: GD[5],-.05); ribs.append((g,k,q))
    for k in range(7): B('hood',-3,52+k*4,6,6,4,3,lambda x,y,z,nx,ny,nz,i,j: scaly(SN,2.6,i,y,i,j) if nz>=0 else sh(WI,1.4,i,j),.1*(k%2)+.05)
    for k in range(5): g=G(f'hs{k}','hood',(0,53+k*4.6,9),(-34,0,0)); B(g,-.5,53+k*4.6,8.6,1,2+k%2*2+3,3,lambda x,y,z,nx,ny,nz,i,j: None if nx and (j*.5<(i if nx<0 else 2-i)-1.2 and 0) else GD[4] if j<2 else WI[3],0)
    # ---- 얼굴
    G('neck','chest',(0,61.5,0),(6,0,0)); B('neck',-2.5,61,-2.5,5,6,5,lambda x,y,z,nx,ny,nz,i,j: SK[2] if nz<0 else scaly(SN,3,i,y,i,j)); B('neck',-3,61,-3,6,2,6,gold,.35); B('neck',-3,64,-3,6,1,6,gold,.1); B('neck',-1,60.6,-4.2,2,2,1,gem,.2)
    s.crack=False
    G('head','neck',(0,66.5,0),(-2,0,0)); B('head',-7,68,-7,14,14,13,face); B('head',-6,67,-7,12,1,11,lambda x,y,z,nx,ny,nz,i,j:SK[3] if nz<0 and abs(x)<5.1 else SK[2]); B('head',-4,66,-6.8,8,1,9,lambda x,y,z,nx,ny,nz,i,j:SK[2] if nz<0 else SK[1])
    B('head',-1,70.6,-7.7,2,2,1,lambda x,y,z,nx,ny,nz,i,j:SK[4] if j==0 else SK[3] if nz<0 else SK[2],-.12)
    G('lids','head',(0,74.6,-7)); lid=("sTTTTss","TssssTs","LTsssss","sLLLLLs","ssgsgss")     # 감은 눈: 청록 그늘과 처진 속눈썹
    B('lids',-7,73,-7.4,14,5,1,lambda x,y,z,nx,ny,nz,i,j: dict(s=None if j in(0,4) else SK[3],T=SN[4],L=K0,g=GD[3])[lid[j][int(6-math.floor(abs(x)))]] if nz<0 else None,.02)
    # 금 왕관: 뾰족한 살이 부채처럼 솟고 하나는 부러졌다
    B('head',-7,78.4,-7,14,3,13,gold,.6); B('head',-2.5,76.6,-8.4,5,5,1,lambda x,y,z,nx,ny,nz,i,j: None if (i in(0,4) and j in(0,4)) else gold(x,y,z,nx,ny,nz,i,j),.1)
    B('head',-1.5,77.6,-9.2,3,3,1,lambda x,y,z,nx,ny,nz,i,j: K0 if nz<0 and i==1 else lit(EY[2 if (i+j)%2 else 3]),.15)
    for k,(x,L_,rz) in enumerate(((0,13,0),(3.6,11,-9),(-3.6,11,9),(6.4,9,-22),(-6.4,4,22))): s.blade(f'cr{k}','head',(x,80.6,-7.9+abs(x)*.12),(-7,0,rz),5 if k==0 else 4,[(L_,0)],GD,(lambda t:1) if k==4 else POINT,'petal',True,1.6,4,.1)
    for q in(1,-1):
        g=G(f'ear{q}','head',(q*7,73,0),(0,q*-24,q*16))         # 귀 자리의 지느러미
        B(g,7 if q>0 else -17,68.6,0,10,9,0,lambda x,y,z,nx,ny,nz,i,j,q=q: (lambda u,v: None if abs(v)>4.4-u*.42 or (u>5 and int(v*2+u)%3==0) else GD[4] if u>8 else sh(WI if int(v+9)%3==0 else SN,2.6+u*.2,i,j))(x*q-7,y-73.1) if nz else None)
        B('head',q*7.6-.5,65.6,-2,1,5,2,gold,.15); B('head',q*7.6-.5,64,-1.5,1,2,1,gem,.15)
    B('head',-7,80.4,-6,14,3,12,lambda x,y,z,nx,ny,nz,i,j: scaly(SN,2.4+ny*.6,i,j,i,j),.35); B('head',-6,82,-4,12,2,10,lambda x,y,z,nx,ny,nz,i,j: scaly(SN,2.6+ny*.6,i,j,i,j),.2)
    global lk; lk=[]
    for i,(x,y,z,rx,rz,sg_,w) in enumerate(((7.2,80,-5.2,-3,12,((7,0,0),(7,0,-10),(6,-4,-16),(5,-10,-8)),3),(7.8,80,-1,2,10,((8,0,0),(8,0,-8),(7,8,-6),(6,-20,4)),4),(6.6,80,4,14,8,((9,0,0),(9,-10,-6),(9,2,2)),5))):
        for q in(1,-1): lk.append((s.chain(f'lk{i}{"r" if q>0 else "l"}_','head',(q*x,y,z),[(l,a,q*b*(-1 if j else 1)*(1 if j==0 else -1)) for j,(l,a,b) in enumerate(sg_)],[w,w,w-1,max(2,w-2)][:len(sg_)],lambda x,y,z,nx,ny,nz,i,j: scaly(SN,2.8+(nz<0)*.5-(nx!=0)*.2,i,y,i,j),(rx,0,q*rz)),i,q))
    snakes(); s.crack=False
# ---- 머리의 코브라 열둘
SL=6.4; NS=5
mr=lambda v:(-v[0],v[1],v[2])
# 자리, 평소, 노한 때, 문 때의 (지나는 점, 얼굴 방향)
CE=[((0,82,-2),([(0,91,2),(0,99,-1),(0,100,-11)],(0,-.3,-1)),([(0,93,4),(0,106,3),(0,112,-8)],(0,-.35,-1))),((0,82,5),([(0,94,9),(0,106,9),(0,112,0)],(0,-.2,-1)),([(0,96,12),(0,112,15),(0,124,6)],(0,-.3,-1)))]
PR=[((4.6,82,-2),([(10,90,1),(15,95,-3),(14,93,-13)],(.12,-.3,-1)),([(11,92,3),(19,102,1),(20,105,-10)],(-.05,-.35,-1))),((7,80,1),([(15,86,5),(24,89,2),(26,85,-7)],(.25,-.25,-1)),([(16,87,7),(27,95,6),(32,97,-5)],(-.1,-.3,-1))),
    ((7,76,2),([(16,77,6),(25,74,3),(28,69,-6)],(.3,-.1,-1)),([(17,79,7),(28,82,5),(36,80,-5)],(-.1,-.15,-1))),((4.6,82,5),([(10,92,10),(18,101,10),(21,104,1)],(.2,-.2,-1)),([(11,94,12),(21,107,14),(28,115,4)],(-.05,-.3,-1))),((6,72,3),([(14,69,6),(21,61,2),(22,54,-7)],(.25,.05,-1)),([(15,70,7),(26,68,4),(32,62,-7)],(-.1,0,-1)))]
HA=list(CE)
for o,a,b in PR: HA+=[(o,a,b),(mr(o),([mr(v) for v in a[0]],mr(a[1])),([mr(v) for v in b[0]],mr(b[1])))]
def pose(i,m):
    o,a,b=HA[i]; d=1 if o[0]>0 else -1 if o[0]<0 else 0
    if m=='A': return [o]+a[0],a[1]
    if m=='R': return [o]+b[0],b[1]
    if m=='D':                # 힘없이 늘어진다
        e=d or (1 if i==0 else -1); f=-5 if i%4<2 else 2; X=abs(o[0])
        return [o,(e*(10+X*.6),o[1]+3,o[2]+f*.4),(e*(13+X*.8),o[1]-10,o[2]+f-2),(e*(10+X*.8),o[1]-24+(i%3)*2,o[2]+f-3)],(e*.1,-1,-.5)
    return [o,(o[0]*1.35+d*3,o[1]+6,o[2]-8),(o[0]*1.3+d*3,o[1]+2,o[2]-20),(o[0]*.8+d*2,o[1]-9,o[2]-34)],(-d*.15,-.3,-1)
def solve(i,mix,wig=1,ph=0.):
    P=None; F=np.zeros(3)
    for m,w in mix:
        if w<=0: continue
        c,f=pose(i,m); c=np.array(spline(c,NS)); P=c*w if P is None else P+c*w; F=F+nrm(f)*w
    M=np.eye(3); out=[]
    for j in range(NS):
        d=nrm(P[j+1]-P[j]); k=.09*wig*(1+j*.55); d=nrm(d+np.array([sn(ph-j*1.05)*k,sn(ph*2-j)*k*.25,cs(ph-j*.9+1)*k*.6])); r=arc(np.array([0,1.,0]),M.T@d); out.append(euler(r)); M=M@r
    zz=-nrm(F+np.array([.22*sn(ph+i),.12*sn(ph*2+i),0])*wig); up=np.array([0,1.,0]) if abs(zz[1])<.93 else np.array([0,0,-1.]); xx=nrm(np.cross(up,zz)); yy=np.cross(zz,xx); out.append(euler(M.T@np.stack([xx,yy,zz],1))); return out
def snakes():
    global hn; hn=[]; B=s.B; G=s.G; RY=ramp('c02010 ff5a20 ffc040 fff4b8')
    for i,(o,_,_) in enumerate(HA):
        r=solve(i,[('A',1)],0); x,y,z=o; p='head'; names=[]; big=i<2
        B('head',x-3,y-1.5,z-3,6,2,6,lambda X,Y,Z,nx,ny,nz,a,b: (WI[3 if math.hypot(a-2.5,b-2.5)<1.6 else 2]) if ny>0 else SN[1],-.1,'stump')
        for j in range(NS):
            n=f'h{i}' if j==0 else f'h{i}_{j+1}'; G(n,p,(x,y+SL*j,z),r[j]); w=(7,6,6,5,5)[j]
            def fn(X,Y,Z,nx,ny,nz,a,b,x=x,w=w): return sh(BE,2.9-(1.2 if int(Y)%3==0 else 0),0,0) if nz<0 and abs(X-x)<w*.3 else (GD[2] if int(Y)%9==0 and nz>0 else scaly(SN,3.1-(nx!=0)*.2+(nz<0)*.3,a,Y,a,b))
            B(n,x-w/2,y+SL*j-1,z-w/2,w,9,w,fn,.03*(j%2)); names.append(n); p=n
        # 목덜미: 앞은 배 비늘, 뒤는 눈 무늬
        yh=y+SL*(NS-1)-3; G(f'h{i}_hood',p,(x,yh+4,z))
        def hp(X,Y,Z,nx,ny,nz,a,b,x=x,yh=yh):
            if not nz: return GD[2] if 0 else None
            t=(Y-yh)/11; c=abs(X-x); hw=7*max(0,sn(pi*clamp(0,1,.12+.86*t**.8)))**.62
            if c>hw: return None
            if hw-c<1.1: return GD[3]
            if nz<0: return sh(BE,3-(int(Y)%3==0)*1.1,a,b) if c<2.6 else WI[2 if (a+b)%3 else 3]
            e=math.hypot(c-3,(Y-yh-6.4)); return lit(RY[2]) if e<.9 else K0 if e<1.9 else GD[3] if e<2.7 else scaly(SN,2.8,a,Y,a,b)
        B(f'h{i}_hood',x-7,yh,z+1.2,14,11,1,hp,-.2)
        ty=y+SL*NS; h=G(f'h{i}_head',p,(x,ty,z),r[NS]); names.append(h)
        def hd(X,Y,Z,nx,ny,nz,a,b,x=x,ty=ty,z=z):
            if ny<0: return BE[1]
            if nx: return SN[5 if (int(Z-z)+b)%3==0 else 4] if Y>ty+.6 else BE[3]
            if nz<0: return SN[4]
            return GD[3] if abs(X-x)<.9 and b%3==0 else SN[5 if abs(X-x)>1.6 else 3]
        B(h,x-3.5,ty-1,z-4.5,7,4,8,hd,.05); B(h,x-2.5,ty-1,z-8.5,5,3,4,hd,.02); B(h,x-2.5,ty+2.4,z-4,5,1,6,hd,.05); B(h,x-1.5,ty-1,z-9.6,3,2,1,lambda X,Y,Z,nx,ny,nz,a,b: K0 if nz<0 and b==0 and a!=1 else SN[5],.0)
        for e in(-1,1):
            g=G(f'h{i}_b{e}',h,(x+e*3,ty+3,z-2),(26,0,-e*18)); B(g,x+e*3-.5,ty+2.2,z-5,1,1,4,gold,.15,'brw'); B(g,x+e*3-.5,ty+2.4,z-1,1,1,4,lambda *a:GD[4],-.1,'hrn')          # 치켜 올라간 눈썹 뼈와 뿔
            B(h,x+e*1.8-.5,ty-3.2,z-8.4,1,3,1,lambda *a: rgb('#fffbe8'),0,'fng')
        G(f'h{i}_eye',h,(x,ty+1,z-4))
        for e in(-1,1): B(f'h{i}_eye',x+e*3.3-.5,ty+.6,z-4.4,1,2,3,lambda X,Y,Z,nx,ny,nz,a,b: K0 if nx and a==1 else lit(RY[1 if b else 2]),.18,'hey')
        k=G(f'h{i}_jaw',h,(x,ty-1,z+1),(-6,0,0)); B(k,x-2.5,ty-2,z-8,5,1,9,lambda X,Y,Z,nx,ny,nz,a,b: rgb('#c82848') if ny>0 else BE[2],0,'hj')
        k=G(f'h{i}_tg',h,(x,ty-1,z-7)); s.k+=1; s.m.C(f'c{s.k}',k,(x-1,ty-.7,z-15),(2,0,7),lambda f,a,b,w,h_: rgb('#ff3c5c') if f in('up','down') and (b>1 or a==0) else None,0,'htg')
        hn.append(names)
        if big: s.big=1
NH=12; FALL=(2,3,0)      # 머리 뱀의 수와, 한 번에 떨어지는 뱀
# ---- 움직임 도구
def hair(mix,k=1,wig=lambda t:1,jaw=lambda t,i:0,flare=lambda t,i:.55,hide=None):
    for i in range(12):
        ph=lambda t,i=i: TAU*k*t/s.L+i*2.1
        s.frames(hn[i],lambda t,i=i: solve(i,mix(t,i),wig(t),ph(t)))
        s.mv(f'h{i}_jaw',lambda t,i=i:(-jaw(t,i),0,0)); s.mv(f'h{i}_tg',lambda t,i=i:(6*sn(t*40+i),12*sn(TAU*3*t/s.L+i),0),scale=lambda t,i=i:(1,1,max(.01,sm(.75,.95,sn(TAU*(2*k)*t/s.L+i*1.9)))))
        s.mv(f'h{i}_hood',scale=lambda t,i=i:(flare(t,i),.7+.3*min(1,flare(t,i)),1))
        s.mv(f'h{i}_eye',scale=lambda t,i=i: (lambda q:(1,1,1) if q<.6 else (1,.01,.01))(sum(w for m,w in mix(t,i) if m=='D')))
        if hide and i in hide: s.mv(f'h{i}',scale=lambda t,i=i: hide[i](t))
def wing(open_,k=1,shake=lambda t:0,amp=1):
    """목덜미 막. open_ 0은 뒤로 접힘, 1은 활짝"""
    for g,j,q in ribs: s.mv(g,lambda t,j=j,q=q:(0,q*(-62*(1-open_(t))+14*open_(t)+amp*3.5*sn(TAU*k*t/s.L-j*.7)+shake(t)*4*sn(t*64+j)),q*((j-3)*-9*(1-open_(t))+amp*1.6*sn(TAU*k*t/s.L-j*.7+1))))
def soft(k=1,amp=1,back=lambda t:0):
    for n,a,ring in pan:
        s.mv(n,lambda t,a=a,ring=ring:((back(t)*-9*cs(rad(a))+amp*3.2*sn(TAU*k*t/s.L-rad(a)-ring*.6))*(.6 if ring else 1),0,amp*1.6*sn(TAU*k*t/s.L+rad(a))))
        if not ring: s.mv(n+'_1',lambda t,a=a:(amp*6*sn(TAU*k*t/s.L-rad(a)-1.3),0,0))
    for j,n in enumerate(s.tb): s.mv(n,lambda t,j=j:(back(t)*(-8,-4,3)[j]+amp*(2+j*2)*sn(TAU*k*t/s.L-j*.9),0,amp*(1+j)*sn(TAU*k*t/s.L-j*.7+1)))
    for ch,i,q in lk:
        for j,n in enumerate(ch): s.mv(n,lambda t,i=i,j=j,q=q:(-back(t)*(9 if i>1 else 5)*(1 if j<2 else .5)+amp*(1.4+j*1.5)*sn(TAU*k*t/s.L-j*.9+i*1.3),0,amp*(1+j*1.4)*sn(TAU*k*t/s.L-j*.9+i*1.7+q)))
def lids(f): s.mv('lids',scale=lambda t:(1,f(t),1) if f(t)>.05 else (.01,.01,.01))
def blink(*at): lids(lambda t:1 if any(abs(t-a)<.09 for a in at) else 0)
def rattle(on):
    for j,n in enumerate(rt): s.mv(n,lambda t,j=j:(0,on(t)*9*sn(t*70+j),on(t)*6*sn(t*60)))
def fing(open_):
    for sd,q in(('right',1),('left',-1)):
        for k in range(4): s.mv(f'{sd}_f{k}',lambda t,k=k,q=q:(open_(t)*(k-1.5)*-10,0,q*(-24*(1-open_(t))+16*open_(t))+3*sn(TAU*t/s.L*2+k))); s.mv(f'{sd}_c{k}',lambda t,q=q:(0,0,q*(-16*(1-open_(t))-6)))
def at_hip(h):
    for n in('tail0','up'): s.mv(n,pos=lambda t:tuple(a-b for a,b in zip(h(t),(0,HIP,0))))
def tail(fn): s.frames(tn,lambda t:tframes(fn(t)))
z3=(0,0,0); RA0=(16,0,14); RF0=(34,0,-10); LA0=(4,0,-24); LF0=(62,0,22); tr=lambda t:sn(t*46)*.9
def act(name,L,fps,H,body,chest,neck,head,ra,rf,la,lf,open_,w=lambda t:.82,path=None,back=lambda t:0,amp=1,shake=lambda t:0):
    s.clip(name,L,fps); h=lambda t:tuple(H(t)); tail((lambda t:coil(t,L,h(t))) if path is None else path(h)); at_hip(h)
    for b,f in dict(body=body,chest=chest,neck=neck,head=head,right_arm=ra,right_fore=rf,left_arm=la,left_fore=lf).items(): s.mv(b,(lambda t,f=f:tuple(f(t))))
    fing(open_); soft(max(1,round(L)),amp,back); wing(w,max(1,round(L/2)),shake)
def anim():
    # 서 있기: 똬리 위에서 천천히 몸을 돌리며 손가락을 하나씩 움직인다
    s.clip('idle',4,10); hp=lambda t:(1.4*sn(TAU*t/4),HIP+1*sn(TAU*t/2),0); tail(lambda t:coil(t,4,hp(t))); at_hip(hp); S=lambda k,p=0:(lambda t:sn(TAU*k*t/4+p))
    s.mv('hips',lambda t:(0,5*S(1)(t),2.5*S(1)(t))); s.mv('body',lambda t:(3+1.6*S(2)(t),4*S(1,-.5)(t),-4*S(1,-.3)(t))); s.mv('chest',lambda t:(-1.5*S(2,-.6)(t),3*S(1,-.9)(t),-3*S(1,-.8)(t))); s.mv('head',lambda t:(-3+1.5*S(2,-1)(t),-6*S(1,-.7)(t),4*S(1,-1)(t)))
    s.mv('right_arm',lambda t:(RA0[0]+4*S(1)(t),0,RA0[2]+3*S(2,-1)(t))); s.mv('right_fore',lambda t:(RF0[0]+6*S(1,-.7)(t),0,RF0[2])); s.mv('left_arm',lambda t:(LA0[0]+4*S(1,2)(t),0,LA0[2]-3*S(2)(t))); s.mv('left_fore',lambda t:(LF0[0]+6*S(1,1)(t),0,LF0[2])); s.mv('right_hand',lambda t:(-12,0,-8*S(1)(t))); s.mv('left_hand',lambda t:(-10,0,10)); fing(lambda t:.55+.25*S(1)(t)); soft(); blink(2.6); rattle(lambda t:.12)
    # 기어가기
    L=1.5; S=lambda ph=0:(lambda t:sn(TAU*t/L+ph)); s.clip('walk',L,20); hw=lambda t:(3*S(.5)(t),HIP-3+.9*sn(2*TAU*t/L),-4); tail(lambda t:slither(t,L,hw(t))); at_hip(hw)
    s.mv('hips',lambda t:(-8,14*S(1.2)(t),6*S(.5)(t))); s.mv('body',lambda t:(-14+2*sn(2*TAU*t/L),-9*S(.7)(t),-8*S(.4)(t))); s.mv('chest',lambda t:(-4,-7*S(.2)(t),-5*S(0)(t))); s.mv('neck',lambda t:(12,0,3*S(0)(t))); s.mv('head',lambda t:(8,6*S(.3)(t),5*S(-.2)(t)))
    s.mv('right_arm',lambda t:(-20+14*S(.6)(t),0,34+4*S()(t))); s.mv('right_fore',lambda t:(52+10*S(0)(t),0,-6)); s.mv('left_arm',lambda t:(-20-14*S(.6)(t),0,-34+4*S()(t))); s.mv('left_fore',lambda t:(52-10*S(0)(t),0,6)); s.mv('right_hand',lambda t:(-26,0,0)); s.mv('left_hand',lambda t:(-26,0,0)); fing(lambda t:.9); soft(1,1.4,lambda t:1.2); blink(); rattle(lambda t:.2)
    # 체력 단계마다 뱀과 목덜미. 셋째 단계는 모두 곤두서서 이를 드러낸다
    for n in(1,2,3):
        s.clip(f'snakes_{n}',3.6,10); f=(0,.5,1)[n-1]; hair(lambda t,i:[('A',1-f*(.75+.25*sn(TAU*t/3.6+i))),('R',f*(.75+.25*sn(TAU*t/3.6+i)))],(1,1,2)[n-1],lambda t:(.8,1.1,1.5)[n-1],lambda t,i:(0,10*max(0,sn(TAU*t/3.6*2+i)),26+10*sn(TAU*t/3.6*2+i))[n-1],lambda t,i:(.5,.85,1.15)[n-1]+.06*sn(TAU*t/1.8+i)); wing(lambda t:(.82,.95,1.12)[n-1],1 if n<3 else 2,(lambda t:0) if n<3 else (lambda t:.25))
        if n>1: s.mv('body',lambda t:(-5*(n-1)+(n-2)*1.2*sn(TAU*t/.9),0,0)); s.mv('head',lambda t:(6*(n-1),0,0)); s.mv('right_arm',lambda t:(-4*(n-1),0,12*(n-1))); s.mv('left_arm',lambda t:(-4*(n-1),0,-12*(n-1)))
    rest=lambda t,i:[('A',1)]
    # 할퀴기: 오른손을 크게 치켜들었다가 몸째로 긋는다. 0.55초에 닿는다
    act('claw',1.3,24,ez((0,0,HIP,0),(.36,-2,HIP+4,6),(.55,2,HIP-3,-10),(.75,2,HIP-3,-10),(1.3,0,HIP,0)),ez((0,*z3),(.36,8,-34,6),(.55,-22,36,-8),(.75,-20,32,-8),(1.3,*z3)),ez((0,*z3),(.36,4,-14,0),(.55,-8,16,0),(.75,-8,14,0),(1.3,*z3)),ez((0,*z3),(1.3,*z3)),ez((0,*z3),(.36,-4,40,0),(.55,18,-34,0),(.75,16,-30,0),(1.3,*z3)),
        ez((0,*RA0),(.36,60,0,104),(.55,72,0,-10),(.75,50,0,-26),(1.3,*RA0)),ez((0,*RF0),(.36,50,0,-20),(.55,6,0,0),(.75,12,0,0),(1.3,*RF0)),ez((0,*LA0),(.36,30,0,-20),(.55,-34,0,-50),(.75,-30,0,-46),(1.3,*LA0)),ez((0,*LF0),(.55,40,0,10),(1.3,*LF0)),lambda t:1-.4*sm(.8,1.3,t),lambda t:.82+.3*bump_(t,.05,.36,.7,1.2),back=lambda t:1.3*bump_(t,.4,.55,.7,1.1))
    hair(lambda t,i:(lambda r,b:[('A',1-r-b),('R',r),('B',b)])(.8*sm(.05,.34,t)*(1-sm(.42,.54,t)),.35*sm(.42,.54,t)*(1-sm(.75,1.2,t))),2,lambda t:.7,lambda t,i:26*bump_(t,.3,.5,.7,1),lambda t,i:.5+.6*bump_(t,.05,.34,.7,1.2)); blink(); rattle(lambda t:.2)
    # 석화의 시선: 0~2초 준비, 2~4.2초 발동. 목덜미가 한껏 펼쳐지고 뱀이 모두 입을 벌린다
    act('gaze',4.9,16,ez((0,0,HIP,0),(.6,0,HIP+7,5),(1.95,0,HIP+10,7),(2.15,0,HIP+2,-8),(4.2,0,HIP+2,-8),(4.9,0,HIP,0)),lambda t:(lambda v:(v[0],0,tr(t)*sm(.6,1.8,t)*(1-sm(4,4.3,t))))(ez((0,0),(.6,12),(1.95,18),(2.14,-22),(4.2,-20),(4.9,0))(t)),ez((0,*z3),(.6,8,0,0),(1.95,12,0,0),(2.14,-8,0,0),(4.2,-8,0,0),(4.9,*z3)),ez((0,*z3),(.6,-4,0,0),(1.95,-8,0,0),(2.14,8,0,0),(4.2,8,0,0),(4.9,*z3)),ez((0,*z3),(.6,-12,0,0),(1.95,-18,0,0),(2.14,20,0,0),(4.2,18,0,0),(4.9,*z3)),
        ez((0,*RA0),(.6,20,0,84),(1.95,16,0,104),(2.14,-30,0,62),(4.2,-26,0,58),(4.9,*RA0)),ez((0,*RF0),(.6,46,0,-20),(1.95,72,0,-36),(2.14,26,0,-6),(4.2,26,0,-6),(4.9,*RF0)),ez((0,*LA0),(.6,20,0,-84),(1.95,16,0,-104),(2.14,-30,0,-62),(4.2,-26,0,-58),(4.9,*LA0)),ez((0,*LF0),(.6,46,0,20),(1.95,72,0,36),(2.14,26,0,6),(4.2,26,0,6),(4.9,*LF0)),lambda t:sm(0,.5,t)*(1-.45*sm(4.2,4.9,t)),lambda t:.82+.36*sm(.05,.7,t)*(1-sm(4.1,4.8,t)),back=lambda t:1.6*bump_(t,2,2.14,4.1,4.6),shake=lambda t:sm(1,1.9,t)*(1-sm(4,4.3,t)))
    hair(lambda t,i:(lambda r,q:[('A',1-r),('R',r*(1-.3*q)),('B',r*.3*q)])(sm(.03*i,.5+.03*i,t)*(1-sm(4.1,4.8,t)),sm(2,2.14,t)),4,lambda t:.8+.5*sm(.5,2,t),lambda t,i:36*sm(.6,1.4,t)*(1-sm(4,4.5,t)),lambda t,i:.5+.8*sm(.1+.03*i,.6,t)*(1-sm(4.1,4.8,t))); blink(); rattle(lambda t:sm(.1,.4,t)*(1-sm(2,2.4,t)))
    # 눈 감기: 목덜미가 접히고 뱀이 모두 늘어진다. 고개를 돌리고 손짓으로 부른다
    w1=lambda t:sm(0,.5,t)*(1-sm(3.4,4,t))
    act('shut',4,12,lambda t:(0,HIP-3*w1(t),2*w1(t)),lambda t:(8*w1(t),10*w1(t),-5*w1(t)),lambda t:(2*w1(t),6*w1(t),0),lambda t:(0,0,4*w1(t)),lambda t:(-10*w1(t)+3*w1(t)*sn(TAU*t/2),-24*w1(t),9*w1(t)),
        ez((0,*RA0),(.5,66,0,8),(3.4,66,0,8),(4,*RA0)),lambda t:(lambda v:(v[0]+w1(t)*10*sn(TAU*t/1),0,v[1]))(ez((0,34,-10),(.5,46,-20),(3.4,46,-20),(4,34,-10))(t)),ez((0,*LA0),(.5,-14,0,-14),(3.4,-14,0,-14),(4,*LA0)),ez((0,*LF0),(.5,30,0,40),(3.4,30,0,40),(4,*LF0)),lambda t:.55-.3*w1(t)*(.5+.5*sn(TAU*t)),lambda t:.82-.82*w1(t),amp=.7)
    hair(lambda t,i:(lambda r:[('A',1-r),('D',r)])(sm(.02*i,.42+.03*i,t)*(1-sm(3.4,3.95,t))),1,lambda t:.6,lambda t,i:0,lambda t,i:.5-.4*sm(.1,.45,t)*(1-sm(3.4,3.95,t))); lids(lambda t:1 if .42<t<3.48 else .6 if .36<t<3.54 else 0); rattle(lambda t:0)
    # 반사당함: 놀라 손으로 얼굴을 가리려다 굳는다
    s.clip('stone',3,2); hc=lambda t:(0,HIP+2,6); tail(lambda t:coil(0,3,hc(t))); at_hip(hc); [s.mv(b,lambda t,v=v:v) for b,v in dict(body=(16,18,4),chest=(6,8,0),neck=(-4,0,0),head=(-10,-26,-8),right_arm=(92,0,-6),right_fore=(62,0,-34),left_arm=(44,0,-58),left_fore=(40,0,20)).items()]; fing(lambda t:1); wing(lambda t:1.1,1,amp=0); hair(lambda t,i:[('R',1)],1,lambda t:0,lambda t,i:36,lambda t,i:1.2); lids(lambda t:0)
    # 물기
    act('bite',1,24,ez((0,0,HIP,0),(.18,0,HIP+2,4),(.32,0,HIP-2,-8),(.5,0,HIP-2,-7),(1,0,HIP,0)),ez((0,*z3),(.18,10,0,0),(.32,-20,0,0),(.5,-18,0,0),(1,*z3)),ez((0,*z3),(1,*z3)),ez((0,*z3),(1,*z3)),ez((0,*z3),(.18,-6,0,0),(.32,14,0,0),(.5,12,0,0),(1,*z3)),ez((0,*RA0),(.32,-26,0,40),(1,*RA0)),ez((0,*RF0),(1,*RF0)),ez((0,*LA0),(.32,-26,0,-40),(1,*LA0)),ez((0,*LF0),(1,*LF0)),lambda t:.9,lambda t:.82+.3*bump_(t,0,.18,.5,1),back=lambda t:bump_(t,.18,.32,.5,.9))
    hair(lambda t,i:(lambda r,b:[('A',1-r-b),('R',r),('B',b)])(.6*sm(0,.16,t)*(1-sm(.2,.31,t)),sm(.2,.31,t)*(1-sm(.5,.95,t))),1,lambda t:.4,lambda t,i:46*sm(0,.16,t)*(1-sm(.3,.38,t)),lambda t,i:.5+.7*bump_(t,0,.18,.5,1)); blink(); rattle(lambda t:0)
    for i in range(NH): s.mv(f'h{i}',scale=lambda t,i=i:(1,1+(.42+.08*(i%3))*sm(.2,.31,t)*(1-sm(.48,.85,t)),1))
    # 뱀 떨어뜨리기: 머리를 크게 휘두르면 0.75초에 뱀 셋(2, 3, 0번)이 뽑혀 날아간다
    out={i:(lambda t:(1,1+.35*sm(.5,.74,t),1) if t<.76 else (.01,.01,.01)) for i in FALL}
    act('shed',2.4,20,ez((0,0,HIP,0),(.42,-4,HIP+5,7),(.76,3,HIP-3,-7),(1.1,2,HIP-3,-6),(1.8,0,HIP,0),(2.4,0,HIP,0)),ez((0,*z3),(.42,22,26,8),(.76,-24,-22,-8),(1.1,-20,-16,-6),(1.8,*z3),(2.4,*z3)),ez((0,*z3),(.42,8,8,0),(.76,-10,-8,0),(1.8,*z3),(2.4,*z3)),ez((0,*z3),(.42,-10,8,0),(.76,14,-8,0),(1.8,*z3),(2.4,*z3)),ez((0,*z3),(.42,-26,30,12),(.76,24,-34,-14),(1.1,18,-26,-10),(1.8,*z3),(2.4,*z3)),
        ez((0,*RA0),(.42,150,0,24),(.76,40,0,60),(1.1,36,0,50),(1.8,*RA0),(2.4,*RA0)),ez((0,*RF0),(.42,70,0,-20),(.76,8,0,0),(1.8,*RF0),(2.4,*RF0)),ez((0,*LA0),(.42,-20,0,-50),(.76,-40,0,-60),(1.8,*LA0),(2.4,*LA0)),ez((0,*LF0),(.76,30,0,0),(1.8,*LF0),(2.4,*LF0)),lambda t:1-.4*sm(1.2,2,t),lambda t:.82+.3*bump_(t,.05,.42,.9,1.8),back=lambda t:1.5*bump_(t,.55,.76,1,1.5))
    hair(lambda t,i:(lambda r,b:[('A',1-r-b),('R',r),('B',b)])(sm(.02,.4,t)*(1-sm(.55,.74,t)),.7*sm(.55,.74,t)*(1-sm(1,1.7,t))),2,lambda t:.8,lambda t,i:40*bump_(t,.2,.5,.9,1.4),lambda t,i:.5+.6*bump_(t,.05,.4,.9,1.6),out); blink(); rattle(lambda t:.4)
    # 다시 자라기: 그루터기에서 가느다란 새끼가 비집고 나와 굵어진다
    s.clip('regrow',3,12); g=lambda t:max(.01,ez((0,.01),(.4,.01),(.9,.34),(1.2,.27),(1.8,.66),(2.1,.58),(2.6,1.06),(3,1))(t)[0]); hair(rest,1,lambda t:1,hide={i:(lambda t:(g(t),)*3) for i in FALL})
    # 빈 머리: 머리를 감싸 쥐고 비틀거린다. 목덜미는 찢긴 깃발처럼 처진다
    S=lambda p=0,k=1:(lambda t:sn(TAU*k*t/2.4+p))
    act('bald',2.4,14,lambda t:(5*S()(t),HIP-9+1.5*S(0,2)(t),-2),lambda t:(-22+4*S(0,2)(t),-8*S()(t),8*S(.4)(t)),lambda t:(-10,0,4*S()(t)),lambda t:(-6,0,0),lambda t:(-10,-14*S(.3)(t),-8*S(.2)(t)),lambda t:(126+4*S(1)(t),0,-8),lambda t:(74+4*S()(t),0,-40),lambda t:(130+4*S(2)(t),0,8),lambda t:(74+4*S(2)(t),0,40),lambda t:.35+.2*S(0,2)(t),lambda t:.12+.08*S(0,2)(t),amp=1.6)
    hair(rest,1,lambda t:0,hide={i:(lambda t:(.01,)*3) for i in range(NH)}); lids(lambda t:.8 if t<1.9 else 0); rattle(lambda t:.1)
    # 뱀 풀기
    act('release',2.2,20,ez((0,0,HIP,0),(.5,0,HIP+7,5),(.85,0,HIP+8,6),(1.05,0,HIP-7,-8),(1.5,0,HIP-6,-7),(2.2,0,HIP,0)),ez((0,*z3),(.5,18,0,0),(.85,22,0,0),(1.05,-34,0,0),(1.5,-30,0,0),(2.2,*z3)),ez((0,*z3),(.85,10,0,0),(1.05,-12,0,0),(1.5,-10,0,0),(2.2,*z3)),ez((0,*z3),(1.05,14,0,0),(1.5,14,0,0),(2.2,*z3)),ez((0,*z3),(.85,-6,0,0),(1.05,24,0,0),(1.5,22,0,0),(2.2,*z3)),
        ez((0,*RA0),(.5,128,0,34),(.85,140,0,38),(1.05,40,0,22),(1.5,34,0,24),(2.2,*RA0)),ez((0,*RF0),(.5,60,0,-20),(.85,72,0,-26),(1.05,2,0,0),(1.5,6,0,0),(2.2,*RF0)),ez((0,*LA0),(.5,136,0,-34),(.85,146,0,-38),(1.05,48,0,-22),(1.5,42,0,-24),(2.2,*LA0)),ez((0,*LF0),(.5,60,0,20),(.85,72,0,26),(1.05,2,0,0),(1.5,6,0,0),(2.2,*LF0)),lambda t:sm(.9,1.05,t)*.6+.4,lambda t:.82+.3*bump_(t,.05,.5,1.5,2.1),back=lambda t:1.5*bump_(t,.9,1.05,1.3,1.9))
    hair(lambda t,i:(lambda r,b:[('A',1-r-b),('R',r),('B',b)])(sm(.1,.6,t)*(1-sm(.88,1.04,t)),.7*sm(.88,1.04,t)*(1-sm(1.4,2.1,t))),2,lambda t:1,lambda t,i:28*bump_(t,.86,1.02,1.3,1.6),lambda t,i:.5+.6*bump_(t,.1,.5,1.5,2.1)); blink(); rattle(lambda t:.3)
    # 허물벗기: 0.7초에 미끄러져 나와 물러난다
    act('molt',1.9,20,lambda t:(lambda v:(4*sn(t*21)*sm(0,.2,t)*(1-sm(.6,.75,t)),v[0],v[1]))(ez((0,HIP,0),(.4,HIP-9,0),(.7,HIP-3,0),(.95,HIP-14,4),(1.4,HIP-8,2),(1.9,HIP,0))(t)),lambda t:(ez((0,0),(.4,-26),(.7,14),(.95,-24),(1.4,-12),(1.9,0))(t)[0],22*sn(t*21)*(1-sm(.6,.75,t))*sm(0,.2,t),0),lambda t:(0,-14*sn(t*21)*(1-sm(.6,.75,t))*sm(0,.2,t),0),lambda t:(ez((0,0),(.4,-10),(.95,16),(1.9,0))(t)[0],0,0),lambda t:(ez((0,0),(.4,-16),(.95,16),(1.9,0))(t)[0],0,0),
        ez((0,*RA0),(.4,40,30,-14),(.65,40,30,-14),(.9,-40,0,60),(1.4,-20,0,44),(1.9,*RA0)),ez((0,*RF0),(.4,96,0,-50),(.65,96,0,-50),(.9,24,0,0),(1.9,*RF0)),ez((0,*LA0),(.4,40,-30,14),(.65,40,-30,14),(.9,-40,0,-60),(1.4,-20,0,-44),(1.9,*LA0)),ez((0,*LF0),(.4,96,0,50),(.65,96,0,50),(.9,24,0,0),(1.9,*LF0)),lambda t:sm(.7,.9,t),lambda t:.82-.7*sm(0,.4,t)*(1-sm(.7,.9,t))+.3*bump_(t,.7,.9,1.3,1.9),
        path=lambda h:(lambda t:(lambda q,A,C:[a*(1-q)+c*q for a,c in zip(A,C)])(sm(.62,.85,t)*(1-sm(1.3,1.9,t)),coil(t,1.9,h(t)),slither(-t,.95,h(t),A=17))),back=lambda t:-1.6*bump_(t,.7,.85,1.2,1.7),amp=1.4)
    hair(lambda t,i:(lambda r:[('A',1-r),('B',r)])(.45*bump_(t,.65,.85,1.1,1.7)),3,lambda t:1.5); blink(.2,.45); rattle(lambda t:.4)
    # 나타나기: 눈을 감고 맴돌며 솟아올라, 목덜미를 펼치고 눈을 뜬다
    act('rise',4,14,ez((0,0,HIP,0),(2.1,0,HIP,0),(2.7,0,HIP+8,4),(3.3,0,HIP+7,3),(4,0,HIP,0)),ez((0,8,0,0),(2.1,8,0,0),(2.7,14,0,0),(3.3,10,0,0),(4,*z3)),ez((0,*z3),(4,*z3)),ez((0,-8,0,0),(2.1,-8,0,0),(2.7,0,0,0),(4,*z3)),ez((0,-16,0,0),(2.1,-16,0,0),(2.7,8,0,0),(3.3,6,0,0),(4,*z3)),
        ez((0,62,0,-14),(2.1,62,0,-14),(2.75,24,0,92),(3.3,24,0,86),(4,*RA0)),ez((0,100,0,-44),(2.1,100,0,-44),(2.75,40,0,-16),(4,*RF0)),ez((0,62,0,14),(2.1,62,0,14),(2.75,24,0,-92),(3.3,24,0,-86),(4,*LA0)),ez((0,100,0,44),(2.1,100,0,44),(2.75,40,0,16),(4,*LF0)),lambda t:.2+.8*sm(2.2,2.7,t),lambda t:.0+1.15*sm(2.2,2.75,t)*(1-sm(3.3,4,t))+.82*sm(3.3,4,t),shake=lambda t:bump_(t,2.3,2.6,3,3.4))
    s.mv('root',lambda t:(0,ez((0,110),(2.1,0),(4,0))(t)[0],0),pos=lambda t:(0,ez((0,-128),(.25,-118),(2.1,0),(4,0))(t)[0],0))
    hair(lambda t,i:(lambda u,e:[('D',1-u),('R',u*(1-e)),('A',u*e)])(sm(2.1+.03*i,2.6+.02*i,t),sm(3.2,4,t)),2,lambda t:.6,lambda t,i:34*bump_(t,2.4,2.7,3.1,3.6),lambda t,i:.1+1.1*sm(2.2,2.7,t)*(1-sm(3.2,4,t))+.4*sm(3.2,4,t)); lids(lambda t:1 if t<2.5 else .5 if t<2.62 else 0); rattle(lambda t:sm(2.2,2.4,t))
def bump_(t,a,b,c,d): return sm(a,b,t)*(1-sm(c,d,t))
if __name__=='__main__':
    os.makedirs(OUT,exist_ok=True)
    for lv in(1,2):
        make(lv); import tempfile,shutil; d=tempfile.mkdtemp(); s.clip('idle',1); s.save(d); [shutil.copy(f'{d}/new_hard{g}.png',f'{OUT}/new_hard_{lv}{g}.png') for g in('','_glow')]; shutil.rmtree(d)
    make(0); anim(); s.save(OUT)
    import gorgon; gorgon.OUT=OUT; gorgon.stone_of(s.m,5,.02)     # 돌이 된 모습의 텍스처: new_hard_stone.png
