"""하드 메두사 2차 도안: 그리스 신화의 차가운 여신. 실행: python3 hard3.py <결과 폴더> [a b c]
움직임과 금 무늬는 hard2.py의 것을 쓰고, 모습(얼굴, 머리카락, 드레스, 꼬리)만 새로 만든다.
안 셋: a 흑요석과 은, b 짙은 에메랄드와 은백, c 대리석과 백금. 머리의 뱀 h0~h11은 평소 몇 마리만 고개를 들고 나머지는 긴 머리카락처럼 흘러내린다."""
import sys; ARGS=sys.argv[:]; sys.argv=[ARGS[0]]
import hard2 as H
from hard2 import *
OUT=ARGS[1] if len(ARGS)>1 else 'out'; WHO=ARGS[2:] or ['a','b','c']
V=dict(
 a=dict(hair='06060e 10101c 1e1e32 34344e 5a5a80 a4a4d4',body='0a0a14 161624 24243a 383854 58587c 8c8cb4',belly='50506a 7c7c98 a8a8c0 d0d0e2 f4f4ff',metal='3c4050 6c7488 a4acbe d6dce8 f8fbff ffffff',dress='0c0c18 18182a 2a2a42 424262 6a6a92 a0a0c8',over='6c7084 9498ac bcc0d0 dcdfea f4f6fc ffffff',skin='a08088 ccaaae ecd0d0 fbe8e4 fff5f1 ffffff',eye='3c1490 8a44f4 cc9cff',lip='c04870',blush='f4c4c8',cr=('#c08cff','#7c34e0'),up=(2,3,8,9)),
 b=dict(hair='03140e 07281a 0c4029 15603e 2e8c5e 7cd4a4',body='04160f 082c1e 0e4630 186848 389468 80d0a4',belly='6c8078 94a89c b8ccc0 d8e8de f4fff8',metal='505c64 808e98 b0bec6 dce6ec f8fcff ffffff',dress='7c8894 a8b4be ccd6dc e6eef0 f8fcfc ffffff',over='05261a 0a3c2a 12583e 1f7c58 44a880 94dcbc',skin='a47c6c d0a48e f0ccb4 fde4d2 fff4e8 ffffff',eye='06604c 18c08c 9cffd8',lip='c84c58',blush='f8c4b0',cr=('#a0ffdc','#20c890'),up=(2,5,8,0)),
 c=dict(hair='80745c a89a7c ccc0a0 e6dcc0 f8f2de ffffff',body='8c8c94 b0b0b6 d0d0d4 e6e6e8 f6f6f6 ffffff',belly='a89468 c8b488 e0d0a8 f2e6c8 fffaec',metal='6c4c1c a47c34 d0a850 ecd080 fff0b8 ffffff',dress='5c7490 84a0bc acc8dc d0e4f0 ecf8ff ffffff',over='88888e b0b0b4 d2d2d4 eaeaea fafafa ffffff',skin='a49a98 ccc2be e6deda faf4f0 fffcfa ffffff',eye='1c64a8 48b8f4 c8f4ff',lip='c87880',blush='f0d4d4',cr=('#ffd860','#d89018'),up=(0,1,2,3,8,9)))
SL=6.; NS=7
def rampset(v):
    global HR,BD,BL,MT,DR,OV,SK,EY,C
    C=V[v]; HR,BD,BL,MT,DR,OV,SK,EY=(ramp(C[k]) for k in('hair','body','belly','metal','dress','over','skin','eye')); H.CR=tuple(rgb(q) for q in C['cr']); H.HA=None
metal=lambda x,y,z,nx,ny,nz,i,j: MT[int(clamp(0,5,round(2.6+ny*1.1+(nz<0)*.4+((i+j)%4==0)*.7-(nx!=0)*.3)))]
dim=lambda c,k=.72: lit(tuple(int(v*k) for v in c[:3]))
gem=lambda *q: dim(EY[1],.85 if (q[6]+q[7])%2==0 else .6)
skin=lambda b=3: lambda x,y,z,nx,ny,nz,i,j: SK[int(clamp(0,5,round(b+(nz<0)*.3-(nx!=0)*.3+ny*.4-(nz>0)*.4)))]
fl=lambda rp,v: rp[int(clamp(0,len(rp)-1,round(v)))]
def strand(b=2.4,seed=0,shine=77.5):
    """결이 고운 머리카락. 정수리에 윤기가 돈다"""
    def p(x,y,z,nx,ny,nz,i,j):
        u=x if nz or ny else z; k=math.floor(u+40); r=((k*37+seed*11)%7)/6-.5; w=math.floor((y if not ny else z)/5+k*.37); r2=((k*13+w*29+seed)%5)/4-.5
        return fl(HR,b+r*.9+r2*.35+(1.5*math.exp(-((y-shine-(k%2)*.7)/1.3)**2) if shine and not ny else 0)+ny*.5-(nz>0)*.25)
    return p
def pleat(rp,b=3.1,n=9,f=1.05):
    return lambda x,y,z,nx,ny,nz,i,j: fl(rp,b+f*sn(math.atan2(x,-z)*n+sn(y*.12)*.6)+(nz<0)*.3-(nx!=0)*.2+ny*.5-(ny<0)*1.4)
def sleek(rp,b,u,v,i,j):
    r=math.floor(v/3); q=(u+(r%2)*2)%4; t=(v/3)%1; return sh(rp,b+(.55 if t>.6 and 1<=q<3 else 0)-(.6 if q<1 and t<.7 else 0),i,j)
def body():
    global pan,ov,man,lk
    s=H.s; B=s.B; G=s.G; s.crack=True; H.tn=[]; H.rt=[]
    def tpaint(yc,w):
        def p(x,y,z,nx,ny,nz,i,j):
            v=abs(x) if ny>0 else w*.5+max(0,yc+w*.42-y)
            if ny<0 or v>w: return sh(BL,2.7-(.8 if int(math.floor(z))%4==0 else 0)-abs(x)/w*1.6,i,j)
            d=abs((z%16.8)-8.4)/8.4+v/(w*.7)
            if abs(d-.62)<.075: return MT[3]
            if d<.5: return sleek(BD,3.7,x if ny>0 else y,z,i,j)
            if v>w*.82: return sleek(BD,3.6,y,z,i,j)
            return sleek(BD,2.6-(nx!=0)*.2-v/w*.4,x if ny>0 else y,z,i,j)
        return p
    REST=tframes(coil(0,4)); par='b'; z=0.
    for i in range(NT):
        n=f'tail{i}'; w=TW_[i]*.92; G(n,par,(0,HIP,z),REST[i]); yc=HIP; p=tpaint(yc,w); l=TL[i]+3; W1=2*round(w/2); h2=round(w*.26)
        B(n,-W1/2,yc-h2,z-1.5,W1,2*h2,round(l),p); q=2*round(w*.4); B(n,-q/2,yc-round(w*.4),z-1.5,q,2*round(w*.4),round(l),p,.04); q=max(2,2*round(w*.26)); B(n,-q/2,yc-round(w*.46),z-1.5,q,2*round(w*.46),round(l),p,.02)
        if i in(9,16,21): B(n,-W1/2,yc-h2,z+3,W1,2*h2,1,metal,.6); B(n,-round(w*.4),yc-round(w*.42),z+3,2*round(w*.4),2*round(w*.42),1,metal,.55); B(n,-1,yc+round(w*.42),z+2.4,2,1,2,gem,.2)
        par=n; z+=TL[i]; H.tn.append(n)
    for i in range(4): n=G(f'rat{i}',par,(0,HIP,z-1)); w=(4,4,3,3)[i]; B(n,-w/2,HIP-w/2,z-1,w,w,2,metal,.1); par=n; H.rt.append(n); z+=2.3
    G('st0',par,(0,HIP,z),(-12,0,0))                              # 꼬리 끝: 창날처럼 가는 잎
    def bl(x,y,z_,nx,ny,nz,i,j,z=z):
        if not nx: return None
        u=(z_-z)/14; v=y-HIP; h=3.1*sn(pi*min(1,u*.8+.16))**.8*(1-max(0,u-.55)/.45); return None if abs(v)>h+.25 else MT[5 if abs(v)<.6 else 4 if v>0 else 3]
    B('st0',-.5,HIP-3.5,z-.6,1,7,14,bl)
    # ---- 몸
    G('up','b',(0,HIP,0)); G('hips','up',(0,HIP,0)); pl=pleat(DR); B('hips',-6,39,-4,12,7,8,pl); B('hips',-5,39,-5,10,7,10,pl,.02); G('body','up',(0,46,0),(-4,0,0))
    def scal(x,y,z,nx,ny,nz,i,j):       # 허리를 조이는 가는 비늘 갑옷
        u=x if nz or ny else z; r=math.floor(y/2); q=(u+(r%2))%2; return MT[4 if q<1 and y%2>=1 else 3 if q<1 else 2]
    B('body',-5,45,-3,10,6,6,pl,.1); B('body',-4,45,-4,8,6,8,pl,.05); B('body',-5,48,-3,10,4,6,scal,.4); B('body',-4,48,-4,8,4,8,scal,.35)
    G('chest','body',(0,53,0),(4,0,0))
    def nk(x,y,z,nx,ny,nz,i,j):
        e=y-(56.4+abs(x)*.7)
        if e>0 and z<3: return skin(3.1)(x,y,z,nx,ny,nz,i,j)
        return MT[4] if e>-1 and nz<0 else pl(x,y,z,nx,ny,nz,i,j)
    B('chest',-6,52,-3,12,8,7,nk,.05); B('chest',-5,52,-5,10,6,9,nk,.05); B('chest',-6.5,58,-3,13,4,6,nk); B('chest',-5,57,-4,10,5,8,nk,.06)
    B('chest',-6,51.4,-4,12,1,8,metal,.35); B('chest',-1,51,-5.2,2,2,1,gem,.15)
    # 어깨에서 비스듬히 두른 겉옷
    G('sashg','chest',(-5,61,-5),(0,0,38)); B('sashg',-8,44,-5.6,6,18,1,lambda x,y,z,nx,ny,nz,i,j: MT[3] if (nz and i in(0,5)) else fl(OV,2.9+sn(i*1.7+j*.12)*1),.05); B('chest',-7,60,-4,6,3,8,pleat(OV),.3); B('chest',-6,60.4,-5.2,3,3,1,metal,.1); B('chest',-5,61.4,-5.6,1,1,1,gem,.1)
    B('chest',4,61,-2,3,2,4,metal,.15)
    # 치마: 발치까지 떨어지는 주름. 오른쪽이 트여 비늘이 보인다
    pan=[]; r0=5.6; N=10; seg=(9,10,9)
    def panel(nn,a,y0,r,w,seg,rp,t,hem,seed,bow=0):
        x,zz=sn(rad(a))*r,-cs(rad(a))*r*.86; p='hips'; off=0; tot=sum(seg); out=[]
        for j,L_ in enumerate(seg):
            q=nn if j==0 else f'{nn}_{j}'; G(q,p,(x,y0-off,zz),(t+(41*max(0,cs(rad(a)))**2),-a,0) if j==0 else ((-7-14*max(0,cs(rad(a)))**2),0,0)); ww=w+j*(1 if seg==(9,10,9) else 0)
            def fn(f,ii,jj,W_,H_,o=off):
                y=o+jj; X=ii+.5-W_/2; e=tot-hem-abs(X)*bow
                if y>e: return None
                if y>e-2 and y<=e-1: return MT[3 if ii%2 else 4]
                return fl(rp,3.1+1.15*math.cos(ii*2.1+seed*1.3)-(f=='south')*.7-(ii in(0,W_-1))*.4)
            s.k+=1; s.m.C(f'c{s.k}',q,(x-ww/2,y0-off-L_,zz-.1),(ww,L_+(1 if j else 0),0),fn,.02,None); p=q; off+=L_; out.append(q)
        return out
    for i in range(N):
        a=360/N*i
        pan.append((panel(f'sk{i}',a,45,r0,5,seg,DR,13,15 if a==36 else 0,i),a,0))
    for i,a in enumerate((-20,-55,-90,-125,-160,-195,-230)): pan.append((panel(f'ov{i}',a,46,6.4,5,(8,8),OV,17,(3,1,0,0,1,2,5)[i],i+3,.3),a,1))
    B('hips',-6,45,-4,12,1,8,metal,.5); B('hips',-5,45,-5,10,1,10,metal,.5); B('hips',-1,44,-6.2,2,3,1,gem,.2)
    # 등 뒤로 흐르는 긴 망토
    man=[]; G('mant','chest',(0,60.5,4.4),(-9,0,0))
    for k in range(5): 
        q=k-2; man.append((s.chain(f'man{k}','mant',(q*2.7,60.5,4.6+abs(q)*-.3),[(12,0,q*3),(12,-3,q*1),(11,-3,0),(10,-6,0)],[5,6,7,7],lambda x,y,z,nx,ny,nz,i,j,k=k: MT[3 if i%2 else 4] if 17<y<18.4 else None if y<16 else fl(OV,2.8+1.1*math.cos(i*1.9+k*1.4)-(nz<0)*.8),d=0),q))
    # ---- 어깨와 팔: 손끝에서 비늘이 팔꿈치까지 기어오른다
    def armp(x,y,z,nx,ny,nz,i,j):
        e=43+3*sn(math.atan2(x-math.copysign(9,x),z)*2)+(vn(x*.5,y*.5,z*.5)-.5)*5; return sleek(BD,3.2+(nz<0)*.4,i,y,i,j) if y<e else skin(3.1)(x,y,z,nx,ny,nz,i,j)
    for sd,q in(('right',1),('left',-1)):
        X=q*8.2; a=G(sd+'_arm','chest',(q*7,60,0),(0,0,q*7)); B(a,X-2,48.6,-2,4,12,4,armp); 
        for k,(y,o) in enumerate(((56,0),(55,1),(54,2))): B(a,X-2,y,-2,4,1,4,lambda x,y,z,nx,ny,nz,i,j,o=o: metal(x,y,z,nx,ny,nz,i,j) if (i+o*2+(nx!=0)*3+(nz>0)*5)%8<6 else None,.45)
        B(a,X-1,56.4,-3,2,2,1,metal,.0)
        if q<0:     # 왼쪽 어깨에만 얹은 비늘 어깨받이
            for k,(w,l_,rz) in enumerate(((7,7,-6),(6,6,16))):
                g=G(f'{sd}_p{k}',a,(q*5.4,62.6-k*2.2,0),(0,0,-q*(rz+14)))
                def lame(x,y,z,nx,ny,nz,i,j,l_=l_,w=w):
                    u=-x-5.4; e=l_-(abs(z)/(w/2))**2*2.4
                    if not ny: return MT[2] if nz and u<l_-2.6 else None
                    return None if u>e else MT[4] if u>e-1 else MT[3 if (int(u)+int(z+9))%2 else 2]
                B(g,-5.4-l_,62-k*2.2,-w/2,l_,1,w,lame,.05)
        f=G(sd+'_fore',a,(X,49.2,0),(18,0,0)); B(f,X-2,37.6,-2,4,12,4,armp,.05); B(f,X-2,38.6,-2,4,1,4,metal,.35)
        h=G(sd+'_hand',f,(X,37.6,0)); B(h,X-1.5,34.4,-2,3,4,4,lambda x,y,z,nx,ny,nz,i,j: sleek(BD,3.4,i,y,i,j),.02)
        for k in range(4):
            z0=-2.1+k*1.1; n=G(f'{sd}_f{k}',h,(X,34.8,z0+.5),(0,0,-q*(6+3*(k%2)))); B(n,X-.5,32,z0,1,3,1,lambda x,y,z,nx,ny,nz,i,j: BD[4],.03,'fg'); n2=G(f'{sd}_c{k}',n,(X,32.2,z0+.5),(0,0,-q*12)); B(n2,X-.5,28.6,z0,1,4,1,lambda x,y,z,nx,ny,nz,i,j: BD[4] if j==0 else MT[3 if j<3 else 4],-.04,'cl')
        n=G(f'{sd}_f4',h,(X,36.4,-2),(42,0,0)); B(n,X-.5,33,-2.8,1,4,1,lambda x,y,z,nx,ny,nz,i,j: MT[4] if j>1 else BD[4],.03,'fh')
    # ---- 얼굴
    G('neck','chest',(0,61.5,0),(6,0,0)); B('neck',-2.5,60.5,-2.5,5,7,5,skin(2.4)); B('neck',-2.5,63.4,-2.5,5,1,5,metal,.25); B('neck',-.5,62,-3.4,1,2,1,gem,.1)
    s.crack=False; G('head','neck',(0,66.5,0),(-2,0,0)); v=H.VAR
    half=["cccccccc"]*4+["cchhhccc","cccccccc","kkkkkkcc","ckwDDDcc","ccwDMDcc","ccwMNMcc","ccwLLLcc","cpppcccs","cccccccc","ccccccqt","dccccccs"]
    pal=dict(c=SK[3],s=SK[2],d=SK[2],h=HR[3] if v!='c' else HR[0],k=rgb('#1c1420') if v!='c' else rgb('#54483c'),w=rgb('#ffffff'),D=EY[0],M=dim(EY[1]),N=dim(EY[1]),L=EY[2],p=rgb('#'+C['blush']),q=rgb('#'+C['lip']),t=tuple(int(a*.8) for a in rgb('#'+C['lip'])))
    def face(x,y,z,nx,ny,nz,i,j):
        if nz<0:
            k=half[j][int(7-math.floor(abs(x)))]
            if j==7 and int(math.floor(x)) in(3,-4): return rgb('#ffffff')       # 눈망울의 반짝임
            if H.LEVEL and k in'cpsd' and x<0 and (j,int(-x)) in(((11,7),(12,6),(13,6),(14,5))+(((12,5),(11,1),(6,2),(5,1),(4,1),(12,2),(13,3)) if H.LEVEL>1 else ())): return lit(H.CR[0])
            return pal[k]
        if v=='c' and abs(vn(x*.16,y*.16,z*.16)-.5)<.02: return SK[1]
        return SK[1] if ny<0 else SK[2]
    B('head',-8,67,-8,16,15,15,face); B('head',-5,66,-7,10,1,9,lambda x,y,z,nx,ny,nz,i,j: SK[2] if nz<0 else SK[1])
    G('lids','head',(0,72.6,-8)); lid=("cccccccc","cccccccc","cccccccc","kccccccc","ckkkkkcc")
    B('lids',-8,71,-8.35,16,5,1,lambda x,y,z,nx,ny,nz,i,j: (lambda k: pal[k])(lid[j][int(7-math.floor(abs(x)))]) if nz<0 and 1.9<abs(x)<7.9 else None,0)
    # 머리카락 덮개와 앞머리
    def low(x,seed=0):
        a=abs(x); n=((int(math.floor(x))*5)%3)*.5
        if a>7: return 60
        if v=='a': return 81.6-a**1.28*.62-n*.6                       # 가운데 가르마, 긴 커튼
        if v=='b': return (80.4-(3-x)*.62 if x<3 else 80.4-(x-3)*1.7)-n   # 옆으로 넘긴 앞머리
        return 81-a*.72-n*.5
    hp=strand(2.6)
    def cap(x,y,z,nx,ny,nz,i,j):
        if ny<0: return None
        if nz<0 and y<low(x): return None
        if nx and z<-5 and y<62: return None
        if not nz and nx and y<68 and z<-3: return None
        return HR[1] if ny>0 and abs(x-(3 if v=='b' else 0))<.6 and z<2 and v!='c' else hp(x,y,z,nx,ny,nz,i,j)
    B('head',-8,65,-8,16,18,16,cap,.8); B('head',-7,83,-6,14,1,13,strand(2.9,3,0),.6)
    for k,(x,w,h_,rz) in enumerate(dict(a=((6.6,3,9,5),(-6.6,3,9,-5),(4.4,3,6,16),(-4.4,3,6,-16)),b=((6.4,3,9,6),(-6.2,4,9,-8),(-2.6,4,6,-20),(.6,4,5,-32)),c=((6.6,3,7,5),(-6.6,3,7,-5),(4,3,5,24),(-4,3,5,-24)))[v]):
        G(f'bg{k}','head',(x,81.4,-9),(3,0,rz)); B(f'bg{k}',x-w/2,81.4-h_,-9.7,w,h_,1,lambda X,y,z,nx,ny,nz,i,j,x=x,h_=h_,w=w: None if y<81.4-h_+2 and abs(X-x)>w/2-1+(y-(81.4-h_))*.0 else strand(2.8,k)(X,y,z,nx,ny,nz,i,j),.05*k)
    # 옆과 뒤의 긴 머리. 끝이 가늘어진다
    lk=[]; L3=dict(a=1,b=1.05,c=.5)[v]
    spec=[(7.9,79,-5.6,2,4,(9,9,8),(3,3,2)),(8,79,-1.4,-3,6,(10,9,8),(4,4,3)),(7,80,5.4,-8,5,(11,10,9),(5,5,4)),(2.6,80,7.4,-8,1,(12,11,10),(6,6,5))]
    for i,(x,y,z,rx,rz,sg,w) in enumerate(spec):
        for q in(1,-1):
            if v=='b': rz_=rz*q-4
            else: rz_=rz*q
            wv_=12 if v=='b' else 4
            lk.append((s.chain(f'lk{i}{"r" if q>0 else "l"}_','head',(q*x,y,z),[(round(l*(L3 if i else max(.8,L3))),(-6 if j==1 else 9 if j==2 else 0),(wv_ if j==1 else -wv_*1.6 if j==2 else 0)*q) for j,l in enumerate(sg)],w,strand(2.5+(i==0)*.3,i*3+(q>0),0),(rx,0,rz_),d=None if i<1 else [3,3,3][0]),i,q))
    if v=='c':      # 뒤로 틀어 올린 머리
        G('bun','head',(0,79,9)); s.ball('bun',(0,79,10.5),5.2,strand(3,5,81)); B('bun',-5,76,6.6,10,6,2,metal,.0)
    # 얇은 머리 장식
    if v=='a':
        B('head',-9,78.8,-9,18,1,18,metal,.12);
        B('head',-7,75,-9.2,14,4,1,lambda x,y,z,nx,ny,nz,i,j: MT[4 if i%2 else 3] if nz and int(y-75)==int(abs(x)*.55) else None,-.2); B('head',-.5,74,-9.4,1,2,1,gem,.12)        # 이마로 늘어진 은사슬
    elif v=='b':
        B('head',-9,79,-9,18,1,18,metal,.1)
        for q in(1,-1):
            for k in range(7):
                a=rad(16+k*19); x,zz=q*sn(a)*9.6,-cs(a)*9.6; s.blade(f'lf{k}{q}','head',(x,79.4+k*.25,zz),(-14,-math.degrees(math.atan2(x,-zz)),-q*(80-(k%2)*34)),4,[(6,0)],MT,POINT,'petal',True,2.4,4.2,.05,share=f'lf{q}')
    else:
        for y in(78.6,81): B('head',-9,y,-9,18,1,18,metal,.1)
        for q in(-1,0,1): B('head',q*4-.5,79.6,-9.6,1,2,1,gem if q==0 else metal,.1)
    for q in(1,-1): B('head',q*8.5-.5,67.4,-3.4,1,3,1,metal,-.05); B('head',q*8.5-.5,66,-3.4,1,1,1,gem,.15)
    snakes(); s.crack=False
# ---- 머리카락 뱀 열둘
mr=lambda v:(-v[0],v[1],v[2])
ORG=[(0,82,-3),(0,82,5)]+[q for a in((4.2,82,-1),(7.4,79,-3),(7.6,78,2),(4,82,4.5),(6,76,7)) for q in(a,mr(a))]
FAN=(4,-4,20,-20,64,-64,92,-92,42,-42,116,-116)
# 에메랄드는 스물넷: 사이사이에서 열둘이 더 난다
ORG+=[q for a in((2.2,82.6,1.5),(5.9,81,-3.2),(7.9,77,.5),(5.4,80.5,3.4),(7.6,73.5,5),(2.6,80,7)) for q in(a,mr(a))]; FAN+=(12,-12,31,-31,53,-53,78,-78,104,-104,132,-132)
_c1=((3,8,3),(9,14,5),(13,21,2),(9,26,-5),(11,21,-13)); _c2=((8,3,3),(17,4,5),(24,9,3),(23,15,-4),(24,11,-12))
MORE={13:(_c1,(.5,1.15,0)),12:(_c1,(.75,.95,3)),14:(_c1,(1.25,.78,0)),15:(_c2,(.8,1.35,0)),16:(_c2,(1.05,.7,1)),17:(_c2,(1.15,.95,-1)),20:(_c2,(1.1,-.2,-2)),21:(_c2,(1,.15,-3))}
def pts(i,m):
    o=ORG[i]; d=1 if o[0]>0 else -1 if o[0]<0 else (1 if i==0 else -1); v=H.VAR; th=rad(FAN[i]); u,c=sn(th),cs(th)
    if m=='A':
        if i in C['up']:
            if v=='c': e=(1,.82)[i//2%2]; r=(0,9,19,23,18); return [o]+[(o[0]+u*r[k]*1.25*e+(d*3 if i>7 else 0)*k*.6,o[1]+c*r[k]*e+2*(k<3),o[2]+(4,5,0,-9)[k-1]) for k in range(1,5)],(-u*.2,-.35,-1)
            if v=='b': q={2:0,5:1,8:2,0:3}[i]; return [o]+[(o[0]+a,o[1]+b,o[2]+c) for a,b,c in (((4,8,3),(11,12,5),(12,19,3),(7,22,-4),(8,17,-12)),((-7,4,4),(-16,5,5),(-21,11,3),(-18,16,-4),(-17,11,-12)),((8,5,4),(18,6,5),(22,13,3),(19,18,-4),(18,13,-12)),((-4,8,3),(-9,13,5),(-8,20,3),(-3,23,-4),(-4,18,-12)))[q]],(-.1*d,-.25,-1)
            q=i>3; h=(0,3,-2,5)[i%4]; return [o,(o[0]+d*(3+5*q),o[1]+7-2*q,o[2]+4),(o[0]+d*(10+9*q),o[1]+11+h*.4,o[2]+5),(o[0]+d*(9+13*q),o[1]+19-7*q+h,o[2]+2),(o[0]+d*(4+13*q),o[1]+22-6*q+h,o[2]-5),(o[0]+d*(6+11*q),o[1]+17-6*q+h,o[2]-13)],(-d*.12,-.25,-1)
        if i in MORE: 
            q,(a,b,c)=MORE[i]; return [o]+[(o[0]+d*x*a,o[1]+y*b,o[2]+z+c) for x,y,z in q],(d*.12,-.25,-1)
        m='D'
    if m=='D' and i>11:                               # 에메랄드의 덤 머리: 뒤와 옆을 겹겹이 채운다
        e=(i-12)//2; w=(5,13,16.5,9,19,3)[e]; return [o,(d*(w*.62+1),o[1]-3,(8,3,3,9,6,11)[e]),(d*(w*.85+2),66,(13.5,6,2,14,8,14.5)[e]),(d*(w*1.02+1),53-e,(15,9,4.5,14,10,16)[e]),(d*(w*1.2+2),42-e*1.4,(13,8,3,14,9,15)[e])],(d*.6,.05,-.7)
    if m=='D':
        w=2.6 if v=='b' else 1.2
        if i in(4,5) or (i in(6,7) and v!='c'):       # 앞으로 넘어와 가슴께에서 고개를 드는 가닥
            e=1.5 if i in(6,7) else 0; return [o,(d*(9.4+e*1.6),o[1]-7,-6+e*2),(d*(9.4+e*2+w),62,-8+e*2),(d*(8+e*2.4),52,-8.6+e*2),(d*(11+e*3),44,-13+e*2)],(d*.25,-.15,-1)
        X=abs(o[0]) if i>1 else 1.4; top=o[1]; sp=1.25 if v!='c' else 1.1
        return [o,(d*X*1.15,top+(1 if i<4 or i in(8,9) else -4),9+i%3),(d*(X*1.35+w),67,12.6),(d*(X*1.5*sp),53,12.4),(d*(X*1.9*sp+3),43,10+(i%4)*.8)],(d*.7,.1,-.7)
    if m=='R':
        k=1+(.12 if i%4<2 else 0)-(.26 if i>11 else 0); return [o,(o[0]+u*11*k,o[1]+c*11*k+1,o[2]+4),(o[0]+u*23*k,o[1]+c*22*k,o[2]+5),(o[0]+u*31*k,o[1]+c*29*k+1,o[2]),(o[0]+u*30*k,o[1]+c*28*k-1,o[2]-10)],(-u*.12,-.3-.1*c,-1)
    dd=0 if i<2 else d; return [o,(o[0]*1.3+dd*4,o[1]+5,o[2]-7),(o[0]*1.35+dd*4,o[1]+3,o[2]-18),(o[0]*1.1+dd*2,o[1]-4,o[2]-30),(o[0]*.6+dd,o[1]-13,o[2]-40)],(-dd*.12,-.3,-1)
def solve(i,mix,wig=1,ph=0.):
    P=None; F=np.zeros(3)
    for m,w in mix:
        if w<=0: continue
        c,f=pts(i,m); c=np.array(along(spline(c,60),[SL]*NS)); P=c*w if P is None else P+c*w; F=F+nrm(f)*w
    M=np.eye(3); out=[]
    for j in range(NS):
        d=nrm(P[j+1]-P[j]); k=.055*wig*(1+j*.45); d=nrm(d+np.array([sn(ph-j*.8)*k,sn(ph*2-j)*k*.2,cs(ph-j*.7+1)*k*.5])); r=arc(np.array([0,1.,0]),M.T@d); out.append(euler(r)); M=M@r
    zz=-nrm(F+np.array([.18*sn(ph+i),.1*sn(ph*2+i),0])*wig); up=np.array([0,1.,0]) if abs(zz[1])<.93 else np.array([0,0,-1.]); xx=nrm(np.cross(up,zz)); yy=np.cross(zz,xx); out.append(euler(M.T@np.stack([xx,yy,zz],1))); return out
def snakes():
    s=H.s; H.hn=[]; B=s.B; G=s.G
    for i,o in enumerate(ORG[:H.NH]):
        r=solve(i,[('A',1)],0); x,y,z=o; p='head'; names=[]
        for j in range(NS):
            n=f'h{i}' if j==0 else f'h{i}_{j+1}'; G(n,p,(x,y+SL*j,z),r[j]); w=(4,4,4,4,3,3,3)[j]
            def fn(X,Y,Z,nx,ny,nz,a,b,x=x,w=w,j=j,z=z): 
                u=abs(X-x) if nz else abs(Z-z); return fl(HR,2.5+(u<1)*1+(j>4)*.4-(int(Y)%6==0)*.9-(nz>0)*.1)
            B(n,x-w/2,y+SL*j-.8,z-w/2,w,8,w,fn,.04*(j%2)); names.append(n); p=n
        ty=y+SL*NS; h=G(f'h{i}_head',p,(x,ty,z),r[NS]); names.append(h)
        def hd(X,Y,Z,nx,ny,nz,a,b,x=x,ty=ty): return HR[1] if ny<0 else HR[5 if ny>0 and abs(X-x)<.6 else 4 if ny>0 or Y>ty+.5 else 3]
        B(h,x-2.5,ty-1,z-3.4,5,3,5,hd,-.05); B(h,x-1.5,ty-1,z-6.2,3,2,3,hd,.12); B(h,x-1.5,ty+1.6,z-3,3,1,4,hd,-.1); B(h,x-1.5,ty+.2,z-3.6,3,1,1,metal,.2)
        G(f'h{i}_eye',h,(x,ty+1,z-3))
        for e in(-1,1): B(f'h{i}_eye',x+e*2.3-.5,ty+.4,z-3.2,1,1,2,lambda X,Y,Z,nx,ny,nz,a,b: lit(EY[2 if a==0 else 1]),.12,'hey'); B(h,x+e*1-.5,ty-2,z-6,1,2,1,lambda *a: rgb('#ffffff'),-.2,'fng')
        k=G(f'h{i}_jaw',h,(x,ty-1,z+.6),(-3,0,0)); B(k,x-1.5,ty-1.8,z-6,3,1,6,lambda X,Y,Z,nx,ny,nz,a,b: rgb('#d04068') if ny>0 else HR[2],0,'hj')
        k=G(f'h{i}_tg',h,(x,ty-1,z-5.4)); s.k+=1; s.m.C(f'c{s.k}',k,(x-1,ty-.7,z-11),(2,0,5),lambda f,a,b,w,h_: rgb('#ff5c80') if f in('up','down') and (b>1 or a==0) else None,0,'htg'); H.hn.append(names)
def hair(mix,k=1,wig=lambda t:1,jaw=lambda t,i:0,flare=None,hide=None):
    s=H.s
    for i in range(H.NH):
        ph=lambda t,i=i: TAU*k*t/s.L+i*2.1
        s.frames(H.hn[i],lambda t,i=i: solve(i,mix(t,i),wig(t),ph(t)))
        s.mv(f'h{i}_jaw',lambda t,i=i:(-jaw(t,i)*1.1,0,0)); s.mv(f'h{i}_tg',lambda t,i=i:(6*sn(t*40+i),12*sn(TAU*3*t/s.L+i),0),scale=lambda t,i=i:(1,1,max(.01,sm(.75,.95,sn(TAU*(2*k)*t/s.L+i*1.9)))))
        s.mv(f'h{i}_eye',scale=lambda t,i=i: (lambda q:(1,1,1) if q<.6 else (1,.01,.01))(sum(w for m,w in mix(t,i) if m=='D')))
        if hide and i in hide: s.mv(f'h{i}',scale=lambda t,i=i: hide[i](t))
    if hide and len(hide)==H.NH:
        for ch,i,q in lk: s.mv(ch[1],scale=lambda t:(1,.4,1)); s.mv(ch[2],scale=lambda t:(1,.4,1))
def wing(open_,k=1,shake=lambda t:0,amp=1):
    """망토. open_이 .82면 조용히 늘어지고, 커질수록 바람을 맞아 펼쳐진다"""
    s=H.s
    for ch,q in man:
        for j,n in enumerate(ch): s.mv(n,lambda t,j=j,q=q:((-max(-.4,open_(t)-.8)*(70,28,6,-20)[j])+amp*(1.5+j)*sn(TAU*k*t/s.L-j*.8+q*.5),0,(q*max(-.2,open_(t)-.8)*(26,8,2,0)[j])+amp*(.6+j*.5)*sn(TAU*k*t/s.L-j*.8+1+q)))
def soft(k=1,amp=1,back=lambda t:0):
    s=H.s
    for ch,a,ring in pan:
        for j,n in enumerate(ch): s.mv(n,lambda t,a=a,ring=ring,j=j:((back(t)*-7*cs(rad(a))*(j==0)+amp*(2,3,4)[j]*sn(TAU*k*t/s.L-rad(a)-ring*.6-j)),0,amp*1.1*sn(TAU*k*t/s.L+rad(a))))
    for ch,i,q in lk:
        for j,n in enumerate(ch): s.mv(n,lambda t,i=i,j=j,q=q:(-back(t)*(8 if i>1 else 4)*(1 if j<2 else .5)+amp*(1+j*1.2)*sn(TAU*k*t/s.L-j*.9+i*1.3),0,amp*(.7+j*1.1)*sn(TAU*k*t/s.L-j*.9+i*1.7+q)))
for n in('body','hair','wing','soft','solve'): setattr(H,n,globals()[n])
_drop=H.drop; H.drop=lambda h,bend=6,end=8: _drop(h,bend*.3,end)      # 드레스 안에서 허리를 곧게 세운다
def make(v,lv,name):
    H.VAR=v; H.LEVEL=lv; H.NH=24 if v=='b' else 12; H.FALL=(2,3,0,8,13,14,17,20) if v=='b' else (2,3,0); rampset(v); H.s=H.Q('hard',size=1024); H.s.m.name=name; body(); return H.s
if __name__=='__main__':
    import tempfile,shutil,gorgon; os.makedirs(OUT,exist_ok=True)
    for v in WHO:
        for lv in(1,2):
            d=tempfile.mkdtemp(); s=make(v,lv,'x'); s.clip('idle',1); s.save(d); [shutil.copy(f'{d}/x{g}.png',f'{OUT}/new_hard_{v}_{lv}{g}.png') for g in('','_glow')]; shutil.rmtree(d)
        s=make(v,0,f'new_hard_{v}'); anim(); import skills; skills.skills(); s.save(OUT); gorgon.OUT=OUT; gorgon.stone_of(s.m,5,.02)
