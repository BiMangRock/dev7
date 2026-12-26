"""숲의 정령 (나무 거인을 다시 만든 모델). 실행: python3 spirit.py <결과 폴더>
사슴 얼굴의 흰 나무 가면, 등불이 달린 큰 사슴뿔, 갈비 가지 속 황금 심장, 겹겹의 잎 망토. 동작: walk · idle · act(두 손을 들어 뿌리를 깨운다)"""
import sys
import charm
from charm import *
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'
WD=ramp('241814 443028 6c4e3e 987458 c49e78 e4c89e f8e8c8'); PW=ramp('6c5240 a08466 cdb28c ecd8b4 fbf0d8 fffcf0'); DW=ramp('140e10 281a1a 442c26 684638 8c6450'); LV=ramp('082c28 10483a 1c6848 34905a 66b86c a8dc84 e0f8b0'); AU=LV; GO=ramp('b0660c f0a01c ffd040 fff08c fffde0'); BL=ramp('b84c84 f08cb4 ffc0d8 ffe8f2 ffffff')
def wood(rp=WD,base=2.7,fr=.9,moss=0,sd=0):
    """세로로 길게 흐르는 나뭇결. 점무늬 없이 굵은 띠로 나눈다"""
    def f(x,y,z,nx,ny,nz,i,j):
        u=(x if nz else z if nx else math.hypot(x,z))+1.6*sn(y*.09+sd)+2.2*vn(y*.06+sd,sd*2.3); g=sn(u*1.55)*fr+.7*(vn(u*.5+sd,y*.05,sd)-.5)*2
        if moss and ny>=0 and vn(x*.16+sd,y*.11,z*.16)>1-moss*(1.5 if ny>0 else .7): return smo(LV,2.4+2*vn(x*.4,y*.4,z*.4)+(ny>0))
        return smo(rp,base+g+.7*(nz<0)-.7*(ny<0)-.35*(nx!=0)+.8*(ny>0)-(1.3 if g<-.95*fr else 0))
    return f
def limb(s,g,x,z,pts,fn,ez_=1.0):
    """위에서 아래로 가늘어지는 팔다리. pts=[(높이, 반지름)]"""
    for k,((y0,r0),(y1,r1)) in enumerate(zip(pts,pts[1:])):
        top,bot=max(y0,y1),min(y0,y1); r=(r0+r1)/2; a=max(1,round(r*2)); b=max(1,round(r*1.45)); h=top-bot; s.B(g,x-a/2,bot-.5,z-b*ez_/2,a,h+1,max(1,round(b*ez_)),fn,.01*(k%3)); s.B(g,x-b/2,bot-.5,z-a*ez_/2,b,h+1,max(1,round(a*ez_)),fn,.01*(k%3)+.01)
def spirit():
    s=W('tree',21); po=lambda r,a,x=0,z=0:(x-r*sn(rad(a)),z-r*cs(rad(a))); soft_=[]; lf=lambda n,par,at,rot,w,segs,rp=LV,shape=POINT,lo=.6,hi=4.8,share=None,k=0,a=1: soft_.append((s.blade(n,par,at,rot,w,segs,rp,shape,'leaf',True,lo,hi,share=share),k,a))
    s.G('hip','b',(0,56,0)); limb(s,'hip',0,0,((60,7),(53,9),(48,7)),wood(WD,2.4,sd=1),.85)
    # 다리: 사슴처럼 가늘고, 발은 땅을 움켜쥔 뿌리
    for q,n in((-1,'l'),(1,'r')):
        x=q*7.5; s.G('th'+n,'b',(x,54,0)); limb(s,'th'+n,x,0,((56,6),(46,6),(38,4.8),(29,3.8)),wood(WD,2.5,sd=2+q)); s.G('kn'+n,'th'+n,(x,30,0)); limb(s,'kn'+n,x,0,((31,4.2),(22,3.2),(12,2.8),(4,3.6)),wood(WD,2,sd=4+q)); s.blade('kl'+n,'kn'+n,(x,33,-3),(-150,0,0),7,[(6,0),(5,14)],LV,POINT,'leaf',share='kl')
        s.G('ft'+n,'kn'+n,(x,6,0)); limb(s,'ft'+n,x,0,((7,3.8),(1,5)),wood(DW,2.6,sd=6+q))
        for i,(a,L) in enumerate(((-38,8),(-12,11),(14,11),(42,8),(150,7),(210,7))): ax,az=po(3,a*q,x,0); g=s.G(f'rt{n}{i}','ft'+n,(ax,3,az),(8,a*q,0)); s.B(g,ax-2,1,az-L,4,4,L+2,wood(DW,2.4,sd=i),.01*i); h=s.G(f'ru{n}{i}',g,(ax,3,az-L),(-14,0,0)); s.B(h,ax-1,1.4,az-L-6,2,2,7,wood(DW,3,sd=i))
    # 몸통: 잘록한 허리에서 가슴으로 벌어지고, 갈비 가지 속에 황금 심장이 빛난다
    s.G('tor','hip',(0,60,0)); limb(s,'tor',0,0,((70,5.6),(64,5.4),(58,6.6)),wood(WD,2.5,sd=8)); 
    for k in range(5): a=72*k+18; ax,az=po(5,a); g=s.G(f'tw{k}','tor',(ax,57,az),(-6,a,-14)); s.B(g,ax-1.5,56,az-1.5,3,17,3,wood(WD,3.4,sd=k))
    s.G('ch','tor',(0,70,0)); s.B('ch',-10,69,1,20,20,8,wood(WD,2.2,moss=.2,sd=11)); s.B('ch',-13,77,-1,26,13,9,wood(WD,2.4,moss=.25,sd=12)); s.B('ch',-8,68,-2,16,4,8,wood(WD,2.6,sd=13)); s.B('ch',-7,71,.5,14,15,1,lambda x,y,z,*q: lit(smo(GO,2.6-math.hypot(x,y-79)*.42)) if math.hypot(x,y-79)<7 else smo(DW,.4))
    s.G('heart','ch',(0,79,-3)); s.ball('heart',(0,79,-3),4,lambda x,y,z,nx,ny,nz,i,j: lit(smo(GO,4.6-math.hypot(x,y-79)*.62-(nz>=0)*.8)))
    for k,(y0,w) in enumerate(((73,8),(78,10),(83,11))):
        for q in(-1,1): s.G(f'rb{k}{q}','ch',(q*w,y0,1),(0,q*8,q*(10-6*k))); s.B(f'rb{k}{q}',q*w-1,y0-1,-7,2,2,9,wood(PW,3,sd=k)); s.G(f'rc{k}{q}',f'rb{k}{q}',(q*w,y0,-6),(0,0,-q*10)); s.B(f'rc{k}{q}',(q*w-(w-2 if q>0 else 0)),y0-1,-8,w-2,2,2,wood(PW,3.4,sd=k+3))
    limb(s,'ch',0,-2,((92,5),(86,8)),wood(WD,2.8,sd=14))
    # 허리의 긴 잎자락
    for k,(n,w,segs,t,r) in enumerate(((9,10,((14,0),(12,5),(9,12)),-166,7),(9,9,((9,0),(8,8),(6,16)),-150,7))):
        for i in range(n): a=360/n*i+20*k+20; ax,az=po(r,a); lf(f'rob{k}_{i}','hip',(ax,57+k*2,az),(t+(6 if abs((a+180)%360-180)<30 else 0),a,0),w,segs,LV,POINT,.2+.7*k,4.2+.8*k,f'rob{k}',i+k)
    # 어깨의 잎 망토와 등 뒤로 흐르는 긴 자락, 그 사이의 흰 꽃
    for k,(n,w,segs,t,r,y) in enumerate(((13,11,((11,0),(10,10),(7,18)),-138,11,88),(12,10,((9,0),(8,9),(5,18)),-118,9,90.5),(10,8,((7,0),(6,12)),-98,6,92.5))):
        for i in range(n):
            a=360/n*i+14*k; d=(a+180)%360-180
            if abs(d)<(40,34,26)[k]: continue
            ax,az=po(r,a); lf(f'mt{k}_{i}','ch',(ax*1.35,y,az*.8+2),(t,a,0),w,segs,LV,POINT,.1+.7*k,3.8+.8*k,f'mt{k}',i+k,.7)
    for i,(x,L) in enumerate(((-14,3),(-7,4),(0,4),(7,4),(14,3))): lf(f'cp{i}','ch',(x,88,9+(i%2)),(-174,180-x*1.1,0),13,((17,0),(16,5),(14,6),(10,14))[:L],LV,POINT,0,4,f'cp{L}',i,1.3)
    for i,(x,z,ry) in enumerate(((-15,-5,20),(15,-5,-20),(-20,3,70),(19,4,-70),(-10,-8,10))): bloom(s,f'sf{i}','ch',(x,91-(i%2)*2,z),(24,ry,0),((6,5,5,16),(5,4,3,46)),2,'sfl',BL)
    # 가는 팔과 긴 손가락
    for q,n in((-1,'l'),(1,'r')):
        X=q*18; s.G('sh'+n,'ch',(q*15,86,2)); s.ball('sh'+n,(q*17,85,2),6,wood(WD,2.6,moss=.5,sd=20+q)); s.G('ua'+n,'sh'+n,(X,84,2),(4,0,q*7)); limb(s,'ua'+n,X,2,((86,4.4),(76,3.8),(62,3)),wood(WD,2.6,sd=22+q)); s.G('fa'+n,'ua'+n,(X,63,2),(18,0,-q*5)); limb(s,'fa'+n,X,2,((64,3.4),(54,3.8),(44,2.8),(36,2.2)),wood(WD,2.4,sd=24+q))
        for i in range(5): a=72*i; ax,az=po(2,a,X,2); lf(f'el{n}{i}','fa'+n,(ax,60,az),(-152,a,0),7,((8,0),(7,14),(4,16)),LV,POINT,.4,4.6,'el',i)
        lf('sp'+n,'fa'+n,(X,62,5),(-38,180,0),6,((8,0),(6,-10)),LV,POINT,.6,4.4,'sp',1)
        s.G('ha'+n,'fa'+n,(X,37,2),(-6,0,0)); s.B('ha'+n,X-3,31,-.5,6,7,5,wood(WD,2.8,sd=26))
        for i,(dx,dz,ry) in enumerate(((-2.6,-.6,-q*0),(0,-1,0),(2.6,-.6,0),(-q*3.4,1,q*70))): at=(X+dx,32,2+dz); s.G(f'fg{n}{i}y','ha'+n,at,(0,ry,0)); s.G(f'fg{n}{i}',f'fg{n}{i}y',at,(-12,0,dx*2)); s.B(f'fg{n}{i}',at[0]-1,23,at[2]-1,2,10,2,wood(WD,3.2,sd=i)); s.G(f'fg{n}{i}t',f'fg{n}{i}',(at[0],24,at[2]),(30,0,0)); s.B(f'fg{n}{i}t',at[0]-.5,14,at[2]-.5,1,10,1,lambda *a:smo(PW,3.4))
        lights=[]
    # 머리: 사슴 얼굴의 흰 나무 가면
    s.G('nk','ch',(0,90,-1),(-10,0,0)); limb(s,'nk',0,-1,((104,4),(96,4.6),(88,6)),wood(WD,2.4,sd=30)); s.G('hd','nk',(0,102,-2),(14,0,0)); mask=lambda x,y,z,nx,ny,nz,i,j: smo(PW,3.5+.5*(nz<0)-.8*(nx!=0)-1.1*(ny<0)+(.5 if ny>0 else 0)+.55*sn(abs(x)*1.9+y*.25)*(abs(x)>1)-.4*(y<100))
    def brow(x,y,z,nx,ny,nz,i,j):
        ax=abs(x)
        if nz<0:
            u,v=ax-5.1,y-109; v-=u*.38       # 위로 치켜 올라간 눈
            if abs(v)<1.25-.12*abs(u) and abs(u)<2.4: return lit(rgb('#fffbd0') if abs(v)<.55 and abs(u)<1.3 else GO[2])
            if abs(v)<2.4 and abs(u)<3.3: return rgb('#1c1210')
            t=math.hypot(x*1.25,(y-114)*.8)
            if ax<.6 and 111<y<117 or 1.4<t<2.4: return lit(GO[3])
        return mask(x,y,z,nx,ny,nz,i,j)
    s.B('hd',-7.5,103,-9,15,13,12,brow); s.B('hd',-6.5,102,-8,13,16,10,mask,-.03); [s.B(s.G(f'bw{q}','hd',(q*5,112,-9),(0,0,q*20)),q*5-4,111.2,-10.5,8,2,3,mask) for q in(-1,1)]
    s.G('mz','hd',(0,104,-9),(20,0,0)); s.B('mz',-3,98,-14,6,7,7,mask); s.B('mz',-2.5,97.5,-18,5,5,6,mask,.01); s.B('mz',-2,99.4,-19.4,4,3,2,lambda x,y,z,nx,ny,nz,i,j: smo(DW,1.2+(ny>0)*1.6+(nz<0 and abs(x)<.6)*.8)); s.B('mz',-1,104,-12,2,2,5,mask,.05)
    s.G('jw','hd',(0,101,-8),(12,0,0)); s.B('jw',-2.5,96,-15,5,3,9,lambda *a: smo(PW,2.2+a[4]*.6))
    for i in range(7): x=-3+i; L=(7,10,13,15,13,10,7)[i]; lf(f'bd{i}','jw',(x,97,-12-abs(3-i)*-.8),(176,0,(i-3)*3),4,((L//2,0),(L-L//2,-4),(4,-6)),LV,POINT,1,5.6,f'bd{L}',i,1.4)
    # 갈기: 얼굴을 두른 잎, 잎 귀
    for k,(n,w,segs,t) in enumerate(((13,8,((9,0),(8,-12),(4,-20)),-64),(11,7,((7,0),(6,-14)),-40))):
        for i in range(n): a=-128+256/(n-1)*i; g=s.G(f'mz{k}_{i}','hd',(0,108,1-k*2),(0,0,-a)); lf(f'mn{k}_{i}',g,(0,114.5-k,1-k*2),(-t*.55+7*(i%2),0,0),w-(i%2)*2,segs,LV,POINT,.2+k*.8,3.6+k*.7,f'mn{k}',i,.6)
    ears=[]
    for q in(-1,1): ears.append((s.blade(f'er{q}','hd',(q*7.6,109,-2),(8,q*24,-q*74),6,[(6,0),(6,-10,0)],LV,TEAR,'leaf',share='er'),q))
    # 사슴뿔: 하프처럼 벌어졌다 모이는 줄기, 위로 솟은 가지, 끝마다 꽃과 금빛 등불
    lan=[]
    for q in(-1,1):
        par='hd'; x,y,z=q*4.5,114,-1; W_=(5,5,4,4,3,3,2); L_=(9,11,12,12,11,9,8); RZ=(-46,-14,4,24,22,20,14); RX=(16,6,2,-6,-10,-8,-6)
        for j in range(7):
            n=f'an{q}_{j}'; s.G(n,par,(x,y,z),(RX[j],0,q*RZ[j])); w=W_[j]; s.B(n,x-w/2,y-1,z-w/2,w,L_[j]+2,w,wood(WD,2.2+j*.45,sd=j+q*7,moss=.35 if j<3 else 0)); 
            if j in(1,2,3,4):
                m=s.G(n+'t',n,(x,y+L_[j]*.55,z),(-34 if j%2 else -20,0,-q*(18+8*j))); l=(12,16,14,11)[j-1]; s.B(m,x-1.5,y+L_[j]*.55-1,z-1.5,3,l//2+1,3,wood(WD,3+j*.3,sd=j)); m2=s.G(n+'u',m,(x,y+L_[j]*.55+l//2,z),(12,0,q*22)); s.B(m2,x-1,y+L_[j]*.55+l//2-1,z-1,2,l-l//2+1,2,wood(PW,2.4,sd=j)); tip=(x,y+L_[j]*.55+l,z)
                for i in range(3): a=120*i+j*40; lf(f'{n}l{i}',m2,(tip[0],tip[1]-1-i,tip[2]),(-44+i*14,a,0),5,((4,0),(4,-20)),LV,POINT,1.4,5.6,'al',i+j,.8)
                if j in(2,4): bloom(s,n+'f',m2,(tip[0],tip[1],tip[2]-.8),(20,0,0),((5,5,4,14),(5,3,3,46)),1,'af',BL)
            if j in(2,3,4,5):   # 실에 매달린 등불
                g=s.G(n+'s',n,(x,y+3,z),(-sum(RX[:j+1])-14,0,-q*sum(RZ[:j+1]))); H=6+j%2*4; s.B(g,x-.5,y+3-H,z-.5,1,H,1,lambda *a: smo(GO,1)); s.B(g,x-2,y-2-H,z-2,4,5,4,lambda x_,y_,z_,nx,ny,nz,i,jj: smo(LV,3) if ny>0 else lit(GO[4 if 0<jj<4 and 0<i<3 else 3]),0,'lan'); s.B(g,x-1,y-3-H,z-1,2,1,2,lambda *a: smo(GO,1.4),0,'lanb'); lan.append((g,j+q))
            par=n; y+=L_[j]
        for i in range(4): lf(f'tp{q}{i}',par,(x,y-2,z),(-40+i*8,90*i,0),6,((5,0),(4,-20)),LV,POINT,1.4,5.6,'tp',i,.8)
        bloom(s,f'tf{q}',par,(x,y,z-1),(24,0,0),((6,5,5,12),(5,4,4,44)),2,'tf',BL)
    go=motes(s,18,GO,34,120,1,4,2)
    LL=(24,24.5)
    def limbs(fL,fR,drop):
        for n,f in(('l',fL),('r',fR)): A=lambda t,f=f:ik(f(t)[0],48.5-drop(t)-f(t)[1],*LL,1); s.mv('th'+n,lambda t,A=A:(A(t)[0],0,0)); s.mv('kn'+n,lambda t,A=A:(A(t)[1]-A(t)[0],0,0)); s.mv('ft'+n,lambda t,A=A,f=f:(-A(t)[1]+f(t)[1]*1.8,0,0))
    def soft(T,a,k=1):
        for nn,i,m in soft_:
            for j,b in enumerate(nn): s.mv(b,lambda t,i=i,j=j,m=m:(a*m*(1+2.2*j)*sn(k*TAU*t/T-j*.8+i*.9),0,a*m*(.6+1.1*j)*sn(k*TAU*t/T-j*.7+i*1.7)))
        for g,i in lan: s.mv(g,lambda t,i=i:(a*5*sn(k*TAU*t/T+i),0,a*6*sn(k*TAU*t/T+i*1.7)))
        for nn,q in ears: s.mv(nn[0],lambda t,q=q:(0,0,q*(4*sn(TAU*t/T*2)+9*max(0,sn(TAU*t/T*3+q))**6)))
        go(1)
    beat=lambda T,n:(lambda t:(lambda u:1+.16*max(0,sn(u*pi*3))*(u<.67)*(1-.4*(u>.33)))((t*n/T)%1))
    # 걷기: 천천히, 체중이 실릴 때 몸이 가라앉고 뿔과 망토가 늦게 따라온다
    T=3.6; s.clip('walk',T,16); D=.62; ST=30; f=lambda o:(lambda t:step(t/T+o,ST,10,D)); land=lambda t:sum(math.exp(-((t/T-o)%1)*9)*sn(min(1,((t/T-o)%1)*14)*pi/2) for o in(0,.5)); drop=lambda t:3+1.6*land(t)-1.2*cs(2*TAU*t/T+1.2); limbs(f(0),f(.5),drop)
    s.mv('b',pos=lambda t:(-2.4*sn(TAU*t/T+.2),0,0)); s.mv('hip',lambda t:(0,7*cs(TAU*t/T),-2.4*sn(TAU*t/T+.2)),lambda t:(0,-drop(t),0)); s.mv('tor',lambda t:(-5-2*land(t),-6*cs(TAU*t/T),2*sn(TAU*t/T+.2))); s.mv('ch',lambda t:(-3-1.5*land(t),-8*cs(TAU*t/T-.25),1.6*sn(TAU*t/T))); s.mv('nk',lambda t:(5+2*land(t-.12),5*cs(TAU*t/T-.3),0)); s.mv('hd',lambda t:(4-3*land(t-.2),5*cs(TAU*t/T-.5),-1.6*sn(TAU*t/T-.4)))
    for q,n in((-1,'l'),(1,'r')): o=0 if q<0 else pi; s.mv('ua'+n,lambda t,o=o,q=q:(-22*cs(TAU*t/T+o-.35),0,q*(4+2*land(t)))); s.mv('fa'+n,lambda t,o=o:(12-11*cs(TAU*t/T+o-.8),0,0)); s.mv('ha'+n,lambda t,o=o:(-9*cs(TAU*t/T+o-1.2),0,0))
    s.mv('heart',scale=beat(T,3)); soft(T,1.5)
    T=5; s.clip('idle',T,10); br=lambda t:sn(TAU*t/T); limbs(lambda t:(3,0),lambda t:(-5,0),lambda t:2.4+.7*br(t)); s.mv('hip',pos=lambda t:(0,-2.4-.7*br(t),0)); s.mv('ch',lambda t:(1.4*br(t),0,0)); s.mv('nk',lambda t:(2*br(t-.4),7*sn(TAU*t/T-.6),0)); s.mv('hd',lambda t:(2-1.5*br(t),7*sn(TAU*t/T-.9),4*sn(TAU*t/T-1.2))); s.mv('heart',scale=beat(T,4)); soft(T,1)
    for q,n in((-1,'l'),(1,'r')): s.mv('ua'+n,lambda t,q=q:(6+3*br(t-.3),0,q*(6+1.5*br(t)))); s.mv('fa'+n,lambda t:(14+4*br(t-.6),0,0)); s.mv('ha'+n,lambda t:(-8+5*br(t-1),0,0))
    # 솟아 올리기: 몸을 낮춰 손끝을 땅에 가까이 대었다가, 두 손을 천천히 들어 올린다
    T=3.2; s.clip('act',T,20); e=ez((0,0),(.7,-1),(.85,-1),(1.35,1),(2.4,1),(T,0)); dn=lambda t:max(0,-e(t)[0]); up=lambda t:max(0,e(t)[0]); cr=lambda t:2.4+9*dn(t); limbs(lambda t:(3+5*dn(t),0),lambda t:(-5-5*dn(t),0),cr); s.mv('hip',pos=lambda t:(0,-cr(t),0)); s.mv('tor',lambda t:(-24*dn(t)+6*up(t),0,0)); s.mv('ch',lambda t:(-16*dn(t)+7*up(t),0,.6*sn(t*26)*(1.3<t<2.3))); s.mv('nk',lambda t:(16*dn(t)+4*up(t),0,0)); s.mv('hd',lambda t:(10*dn(t)+9*up(t),0,0)); s.mv('jw',lambda t:(-14*up(t),0,0))
    for q,n in((-1,'l'),(1,'r')): s.mv('ua'+n,lambda t,q=q:(34*dn(t)+96*up(t),0,q*(8+10*dn(t)-40*up(t)))); s.mv('fa'+n,lambda t,q=q:(14+4*dn(t)+34*up(t),0,-q*8*up(t))); s.mv('ha'+n,lambda t:(-8+30*up(t),0,0))
    for n in'lr':
        for i in range(4): s.mv(f'fg{n}{i}t',lambda t:(-34*up(t)+14*dn(t),0,0)); s.mv(f'fg{n}{i}',lambda t,i=i:(-10*up(t),0,(i-1)*7*up(t)*(i<3)))
    s.mv('heart',scale=lambda t:1+.6*up(t)+.1*sn(t*20)*up(t)); soft(T,2,1); s.save(OUT)
if __name__=='__main__': spirit()
