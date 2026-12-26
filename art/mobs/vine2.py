"""덩굴 뱀 (다시 만든 모델). 실행: python3 vine2.py <결과 폴더>  → walker_vine(각성 전), awk_vine(각성 후)
몸은 세 가닥 줄기가 새끼줄처럼 꼬인 덩굴이고, 마디마다 잎과 덩굴손이 난다. 아래쪽 잔뿌리로 땅을 짚었다 떼며 긴다.
머리는 꼬인 줄기 끝에서 벌어진 잎 봉오리다. 몸 전체가 한 줄 사슬(n5..n0 목 → hub → s0..s23 몸)이라, 머리가 지나간 길을 몸이 그대로 따라가게 할 수 있다."""
import sys
import walkkit
walkkit.BAY=((0,0),(0,0))
from walkers import *
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'
# 정수가 아닌 크기의 상자도 쓸 수 있게 한다
_B=W.B; _bl=W.blade
def fracB(s,g,x,y,z,w,h,d,fn,infl=0,share=None):
    q=[max(0 if k==0 else 1,int(k+.5)) for k in(w,h,d)]
    infl+=min(w-q[0],d-q[2])/2 if w!=q[0] or d!=q[2] else 0; x+=(w-q[0])/2; z+=(d-q[2])/2; w,h,d=q
    _B(s,g,x,y,z,w,h,d,fn,infl,share)
W.B=fracB
_bl=W.blade
def blade(s,n,parent,at,rot,W_,segs,*a,**k): return _bl(s,n,parent,at,rot,int(round(W_)),[(max(1,int(round(q[0]))),)+tuple(q[1:]) for q in segs],*a,**k)
W.B=fracB; W.blade=blade
SEG=5; N=24; NN=6
IVY=lambda t: (.62+.5*math.exp(-((t-.26)/.13)**2) if t<.42 else .66*(1-((t-.42)/.58)**1.15)+.16*math.exp(-((t-.5)/.1)**2))*(1 if t>.05 else .6)      # 세 갈래 담쟁이 잎
def ez2(*k): f=ez(*k); return lambda t:f(t)[0]
def snake(dry):
    s=W('vine',7)
    if dry:
        s.m.name='awk_vine'
        COR=[ramp('1a120e 32221a 523828 78563c a07a56 c8a47c'),ramp('1c1410 3a2a22 5e4636 866a52 ae9074 d4bc9c'),ramp('140e0c 281c18 44302a 644a3e 8a6a58 b08e78')]; LF=ramp('26150e 4a2a18 74482a 9c6a40 c09058 dcb880'); LF2=ramp('241012 4a2024 743840 985458 b87870 d8a890'); TN=ramp('4a3420 7a5a38 a8845a'); TH=ramp('2a1c16 6a4a34 b08c64 e4ccA0'.lower()); RT=ramp('3a2a20 6a5240 9a8064'); MOU=ramp('200a08 48160c 7c2c14 b85020'); EYE=[lit(rgb(c)) for c in('#c84410','#ff8c28','#ffd880','#fff6dc')]
    else:
        COR=[ramp('0e3a20 1a5a2c 2c7e38 48a448 74c45c a8e080'),ramp('1c4a18 34701e 549a2c 7cc040 a8dc60 d4f494'),ramp('3a2a16 5a4422 7c6434 9c8648 bca864 d8cc90')]; LF=ramp('0c3a22 18582c 2a7c38 48a446 7ccc5c b8ec88'); LF2=ramp('1a4c1c 2e7424 4c9c30 78c444 aae468 dcfca4'); TN=ramp('4c9030 84c848 c0ec78'); TH=ramp('6c5a24 a89a48 dcd484 fcfad0'); RT=ramp('6a5434 98805a c8b48c'); MOU=ramp('3c0c20 7c1c3c b8385c ec7090'); EYE=[lit(rgb(c)) for c in('#d88a10','#ffc428','#fff080','#fffff0')]
    def cord(k,sd,edge):
        """한 가닥. 길이 방향으로 결이 흐르고, 바깥 등이 밝고 가닥 사이 골은 어둡다"""
        rp=COR[k]
        def f(x,y,z,nx,ny,nz,i,j):
            if ny: u=x-edge[0]; side=0
            else: u=(y-edge[1])*.8+3; side=1
            w=edge[2]; e=abs(u)/max(1,w/2) if ny else 0
            v=(3.6-1.7*e**2 if ny>0 else .6) if ny else 1.5+.9*(y-edge[1]+w/2)/w
            v+=.7*sn(u*2.6+z*.16+sd)-.5*(int(math.floor(z*.5+sd*3+u*.3))%5==0)
            if dry and abs(vn(x*.45+sd,z*.22,k*7)-.5)<.025: return lit(EYE[0]) if vn(x*.5,z*.3,sd)>.55 else rp[0]
            if not dry and k==2 and vn(x*.6+sd,z*.4)>.62: v+=1.2
            return sh(rp,v,i,j)
        return f
    def rope(g,zc,yc,w,phase,sd,l=SEG,n=3):
        """마디 하나: 비스듬히 누운 세 가닥. 다음 마디에서 이어지도록 조금씩 돌아간다"""
        c=max(1,round(w*.56)); r=w*.235; tw=40
        for k in range(n):
            a=360/n*k+phase; q=s.G(f'{g}c{k}',g,(0,yc,zc),(0,-dgr(math.atan2(r*rad(tw),SEG)),a)); s.B(q,-c/2,yc+r-c/2,zc-l/2-1,c,c,l+2,cord(k,sd,(0,yc+r,c)),-.02*k)
        if w>6: h=round(w*.62); s.B(g,-h/2,yc-h/2,zc-l/2-.5,h,h,l+1,lambda *a: COR[0][0],-.05)
    leaves=[]; tend=[]; roots=[]
    def leaf(n,g,at,yaw,lift,w,L,sd,rp=None):
        """잎자루 끝에 달린 넓은 담쟁이 잎"""
        x,y,z=at; p=s.G(n,g,at,(0,yaw,0)); q=s.G(n+'s',p,at,(-lift,0,0)); l=max(2,round(L*.32)); s.B(q,x-.5,y,z-.5,1,l+1,1,lambda *a: TN[1]); nn=s.blade(n+'v',q,(x,y+l,z),(-26,0,12*sn(sd*3)),w,[(max(2,round(L*.5)),0),(max(2,round(L*.36)),-24 if not dry else -44)],rp or (LF,LF2)[sd%2],IVY,'torn' if dry and sd%3==0 else 'leaf',True,.9,4.5,share=f'{n[:2]}{w}{round(L)}{sd%2}{sd%3==0}'); leaves.append(([n+'s']+nn,sd)); return nn
    def curl(n,g,at,yaw,lift,k,sd,sz=2,rp=None):
        """돌돌 말린 덩굴손"""
        p=s.G(n,g,at,(0,yaw,0)); segs=[(sz+1,-lift,0),(sz,-18,8),(sz,-8,8)]+[(sz if j<2 else 1.4,48+7*j,6) for j in range(k)]
        x,y,z=at; par=p; out=[]
        for j,(l,rx,rz) in enumerate(segs): g_=s.G(f'{n}{j}',par,(x,y,z),(rx,0,rz)); s.B(g_,x-.5,y,z-.5,1,l+.4,1,lambda *a: (rp or TN)[1+(a[4]>0 or a[5]<0)]); par=g_; y+=l; out.append(g_)
        tend.append((out,sd)); return out
    wd=lambda i: (9,11,12,12.6,13,13,13,12.6,12,12,11.4,11,10.4,10,9.2,8.6,8,7.2,6.4,5.6,4.8,4,3,2)[i]
    s.G('hub','b',(0,6,0)); par='hub'; z=0; Y=6
    for i in range(N):
        n=f's{i}'; w=wd(i); s.G(n,par,(0,Y,z)); yc=w*.5; g=s.G(n+'y',n,(0,yc,z+SEG/2),(0,0,0))
        rope(g,z+SEG/2,yc,w,40*i,i)
        if i%2==0 and w>4.5:   # 마디: 도톰한 테와 양쪽 잎
            q=1 if i%4==0 else -1; t=yc+w*.36; k=round(w*.5)
            s.B(g,-w*.34,yc-w*.2,z+1.2,round(w*.68),round(w*.62),2,lambda x,y,z_,nx,ny,nz,a,b: sh(COR[2],2.6+ny*1.2+(a%2)*.6,a,b),.1)
            leaf(f'la{i}',g,(q*w*.34,t,z+2),-q*(64+12*sn(i)),52+8*sn(i*2),11 if w>9 else 9 if w>7 else 7,(13 if w>9 else 11 if w>7 else 8),i)
            leaf(f'lb{i}',g,(-q*w*.42,yc+w*.1,z+3),q*(98+10*sn(i*3)),78,9 if w>9 else 7,10 if w>8 else 7,i+1)
            if i%4==2: leaf(f'lc{i}',g,(0,yc+w*.46,z+2),180+24*sn(i),34,7,9,i+2)
        if i%4==1 and w>4: q=1 if i%8==1 else -1; curl(f'td{i}',g,(q*w*.3,yc+w*.4,z+3),-q*58,38,6,i)
        if i%2 and w>4:   # 땅을 짚는 잔뿌리
            for q in(-1,1):
                p=s.G(f'rt{i}{q}',n,(q*w*.36,2.6,z+2),(0,0,q*52)); s.B(p,q*w*.36-.5,-.4,z+1.5,1,3,1,lambda *a: RT[1]); p2=s.G(f'ru{i}{q}',p,(q*w*.36,-.2,z+2),(0,0,-q*34)); s.B(p2,q*w*.36-.5,-3.2,z+1.6,1,3.2,1,lambda *a: RT[2 if a[7]<1 else 1]); s.B(p2,q*w*.36-.5+q,-2.4,z+2.4,1,2,1,lambda *a: RT[0]); roots.append((f'rt{i}{q}',i,q))
        if dry and i%3==0 and w>4:   # 굽은 마른 가시
            for q in(-1,1):
                p=g; x,y0,z0=q*w*.26,yc+w*.38,z+2.5; l=2.4+w*.16
                for j in range(3): p=s.G(f'th{i}{q}{j}',p,(x,y0+l*j,z0),(34,0,-q*34) if j==0 else (16,0,0)); r=(2,1.5,1)[j]; s.B(p,x-r/2,y0+l*j-.4,z0-r/2,r,l+.5,r,lambda *a,j=j: TH[min(3,j+1)])
        if not dry and i in(5,11,16): s.flower(f'fl{i}',g,((-1)**i*w*.22,yc+w*.5+1.2,z+3),(66,30*i,0),[(5,4,5,14),(5,3,3,44)],ramp('c86c98 e898b8 f8c0d4 ffe0ea fffafc'),ramp('d89420 fcc83c ffec90'),share='fl')
        par=n; z+=SEG
    for q in(-1,0,1): curl(f'tt{q}',par,(q*.6,1.2,z-1),180-q*34,78 if q else 86,5 if q else 7,q+9)
    # 목: hub에서 앞(-Z)으로 뻗고, 앞 마디부터 조금씩 치켜든다
    par='hub'; z=1; NW=(12,11.4,10.6,10,9.6,9.4); NL=6; PIT=(34,26,18,-4,-24,-30)
    for i in range(NN):
        n=f'n{i}'; s.G(n,par,(0,Y,z),(PIT[i],0,0)); w=NW[i]; g=s.G(n+'y',n,(0,Y,z-NL/2)); rope(g,z-NL/2,Y,w,-40*i-20,i+30,NL)
        if i in(0,2,4): q=1 if i%4==0 else -1; leaf(f'nl{i}',g,(q*w*.36,Y+w*.3,z-3),-q*76,50,9,11,i); leaf(f'nm{i}',g,(-q*w*.4,Y+w*.1,z-3),q*96,64,9,10,i+1)
        if i in(1,3): curl(f'nt{i}',g,((i-2)*w*.32,Y+w*.36,z-3),-(i-2)*70,44,6,i)
        par=n; z-=NL
    # 머리: 줄기 끝에서 벌어진 잎 봉오리. 위턱과 아래턱이 두꺼운 잎이고, 안쪽은 꽃 속처럼 짙다
    s.G('head',par,(0,Y,z),(-18,0,0)); hz=z; s.G('jaw','head',(0,Y-1,hz-1),(0,0,0))
    vein=lambda x,z_,w: abs(x)<.6 or abs((abs(x)*1.1+(z_-hz)*.9)%4)<.9
    def up_(x,y,z_,nx,ny,nz,i,j):
        if ny<0: return sh(MOU,1.4+1.4*(1-abs(x)/6)+.6*(int(z_)%3==0),i,j)
        t=(hz-z_)/21; v=2.1+1.5*t-abs(x)*.12+(.9 if ny>0 else -.4); 
        return sh(LF2 if not dry else LF,v+(1.1 if ny>0 and vein(x,z_,1) else 0)-(1 if nz>0 else 0),i,j)
    for w,h,d,y0,zf in((12,4,8,Y+2,-9),(14,4,8,Y+1,-11),(12,4,5,Y+1,-15),(9,4,4,Y+1,-18),(5,3,3,Y+1.4,-21),(9,3,9,Y+5,-12),(5,2,8,Y+7,-11),(2,2,3,Y+1,-23)): s.B('head',-w/2,y0,hz+zf,w,h,d,up_,.003*w)
    rope('head',hz-2,Y+1.4,10,-260,50,7)
    def lo_(x,y,z_,nx,ny,nz,i,j):
        if ny>0: return sh(MOU,1.2+1.6*(1-abs(x)/5)+.6*(int(z_)%3==0),i,j)
        return sh(LF,2.2+(hz-z_)/20+(.8 if vein(x,z_,1) and ny<0 else 0)+(.6 if ny==0 else -.6),i,j)
    for w,h,d,y0,zf in((11,3,8,Y-3,-9),(12,2,6,Y-2.4,-13),(9,2,5,Y-2.2,-17),(5,2,3,Y-2,-20)): s.B('jaw',-w/2,y0,hz+zf,w,h,d,lo_,.003*w)
    for q in(-1,1):   # 눈: 잎눈썹 아래 깊이 든 호박빛 꽃눈
        s.B('head',q*6.2-1,Y+2.6,hz-12.4,2,4,5,lambda x,y,z_,nx,ny,nz,i,j: COR[0][0])
        s.B('head',q*6.6-1,Y+3.2,hz-11.8,2,3,4,lambda x,y,z_,nx,ny,nz,i,j: (COR[0][0] if abs(z_-(hz-10))<.6 else EYE[2] if y>Y+5 else EYE[1] if y>Y+4 else EYE[0]) if nx else EYE[1])
        br=s.blade(f'br{q}','head',(q*5.6,Y+6.6,hz-6),(-74,-q*16,-q*22),7,[(5,0),(5,-14)],LF,POINT,'leaf',True,1.2,4.6,share='br')
        for k,(zz,l) in enumerate(((-19,5),(-15.5,3),(-13,3))):   # 가시 이빨
            s.B('head',q*(2.6+k*1.3)-.5,Y+1-l,hz+zz,1.4 if k==0 else 1,l+.6,1.4 if k==0 else 1,lambda x,y,z_,nx,ny,nz,i,j: TH[min(3,1+j)],0); 
            if k: s.B('jaw',q*(2.1+k*1.3)-.5,Y-.6,hz+zz-1.4,1,2.4,1,lambda *a: TH[min(3,3-a[7])])
    # 목덜미를 두른 잎 갈기: 두 겹, 뒤로 젖혀진다
    mane=[]
    for k,(m,r,t,w,L) in enumerate(((9,5.2,104,11,(6,6,3)),(8,4.4,82,9,(5,5,2)))):
        for i in range(m):
            a=360/m*i+k*22; 
            if 150<a%360<210 and k==0: continue
            g=s.G(f'mz{k}{i}','head',(0,Y+1.5,hz-1.5-k*2.4),(0,0,a)); mane.append((s.blade(f'mn{k}{i}',g,(0,Y+1.5+r,hz-1.5-k*2.4),(t-46,0,6*sn(i*5)),w,[(L[0],0),(L[1],-12),(L[2],-26)],(LF,LF2)[(i+k)%2],IVY if i%2 else TEAR,'torn' if dry and i%3==0 else 'leaf',True,.7,4.7,share=f'mn{k}{i%2}{i%3==0}'),i,k))
    for q in(-1,1): curl(f'hr{q}','head',(q*3,Y+8,hz-5),-q*24,-18,7,q+3,2.6)   # 이마에서 솟은 덩굴손 더듬이
    s.G('tg','jaw',(0,Y+.6,hz-15),(0,0,0)); tg=curl('tk','tg',(0,Y+.4,hz-15),0,88,5,2,2.4,ramp('7c1c3c d84870 ff98b0') if not dry else ramp('7c2c14 c8501c ffa040'))
    # ---- 움직임
    def common(T,k,a=1):
        for nn,i in leaves:
            for j,b in enumerate(nn): s.mv(b,lambda t,i=i,j=j:(a*(3+2*j)*sn(k*TAU*t/T-i*.7-j*.8),0,a*(2.4+1.6*j)*sn(k*TAU*t/T-i*.9-j*.6+1)))
        for nn,i in tend:
            for j,b in enumerate(nn): s.mv(b,lambda t,i=i,j=j:(a*(1.4+.8*j)*sn(k*TAU*t/T-i-j*.5),0,a*3*sn(k*TAU*t/T-i*1.3-j*.4)*(j<3)))
        for nn,i,z_ in mane:
            for j,b in enumerate(nn): s.mv(b,lambda t,i=i,j=j,z_=z_:(a*(2.5+2*j)*sn(k*TAU*t/T-i*.8-j*.7+z_),0,a*2*sn(k*TAU*t/T+i)))
    def body(yaw,pit=lambda i,t:0): 
        for i in range(N): s.mv(f's{i}',lambda t,i=i:(pit(i,t),yaw(i,t)-(yaw(i-1,t) if i else 0),0))
    def neck(p,y=lambda i,t:0,r_=lambda i,t:0):
        for i in range(NN): s.mv(f'n{i}',lambda t,i=i:(p(i,t),y(i,t),r_(i,t)))
    # 기어가기: 머리가 그린 물결을 몸이 같은 자리에서 그대로 지나간다 (미끄러짐 없음). 한 바퀴에 60칸(모델 단위)
    T=2; s.clip('walk',T,24); K=TAU*SEG/60; TH_=38; yw=lambda s_,t:TH_*sn(K*s_+TAU*t/T)
    body(lambda i,t:-yw(-i-.5,t)+0); s.mv('b',lambda t:(0,0,0),lambda t:(-9.4*cs(TAU*t/T)*.62,0,0))
    neck(lambda i,t:2.4*sn(2*TAU*t/T-i*.6),lambda i,t:-yw((i+.7)*.9,t)*.26*(1-i*.1),lambda i,t:3*sn(TAU*t/T+i*.5)); s.mv('head',lambda t:(-3*sn(2*TAU*t/T-2.4),16*sn(TAU*t/T+K*5),-7*sn(TAU*t/T+1.6))); s.mv('jaw',lambda t:(-4-3*sn(TAU*t/T),0,0))
    for g,i,q in roots: ph=lambda t,i=i,q=q:TAU*t/T*2-i*.9+(q>0)*pi; s.mv(g,lambda t,ph=ph,q=q:(24*cs(ph(t)),0,-q*26*max(0,sn(ph(t)))))
    common(T,2,1.2)
    T=5; s.clip('idle',T,12); acc=[0]; [acc.append(acc[-1]+11+19*(i/N)**1.2) for i in range(1,N)]
    body(lambda i,t:acc[i]+3.4*sn(TAU*t/T-i*.4)); neck(lambda i,t:(10,8,4,-4,-8,-10)[i]+2.6*sn(TAU*t/T-i*.6),lambda i,t:3*sn(TAU*t/T-i*.5),lambda i,t:3*sn(TAU*t/T-i*.6)); s.mv('head',lambda t:(-3*sn(TAU*t/T-2),-9*sn(TAU*t/T-1),-10*sn(TAU*t/T-1.5))); s.mv('jaw',lambda t:(-5-4*sn(TAU*t/T*2),0,0)); common(T,2)
    # 덮치기: 0~.7 몸을 당겨 말며 목을 뒤로 젖히고, .7~.86 튕기듯 뻗어 문다
    T=2.2; s.clip('act',T,24); c=ez2((0,0),(.62,1),(.72,1.06),(.86,-1),(1.15,-.85),(1.8,0),(T,0)); up=lambda t:max(0,c(t)); go=lambda t:max(0,-c(t)); jw=ez2((0,-5),(.6,-18),(.8,-58),(.9,-6),(1.1,-14),(1.6,-5),(T,-5))
    body(lambda i,t:acc[i]*(1+.1*up(t)-.42*go(t))+2.4*sn(t*5.7-i*.5)*(1-go(t))); s.mv('b',None,lambda t:(0,0,9*up(t)-15*go(t)))
    A=(26,20,8,-14,-26,-12); Z=(-26,-30,-24,-4,10,20); base=(10,8,4,-4,-8,-10)
    neck(lambda i,t:base[i]*(1-up(t)-go(t))+(base[i]+A[i])*up(t)+(base[i]+Z[i])*go(t),lambda i,t:1.4*sn(t*26-i)*up(t)); s.mv('head',lambda t:(-6*up(t)+26*go(t),0,0)); s.mv('jaw',lambda t:(jw(t),0,0)); common(T,3,1)
    for nn,i,z_ in mane: s.mv(nn[0],lambda t:(-20*up(t)+24*go(t),0,0))
    s.save(OUT)
if __name__=='__main__': snake(False); snake(True)
