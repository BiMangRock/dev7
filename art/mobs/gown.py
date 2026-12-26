"""회전 방어막 드레스. 실행: python3 gown.py <결과 폴더>  → gown(기본), gown_goddess(꽃의 여신), gown_dark(시든), gown_ash(잿불)
허리(y=36)에서 이어진 열여섯 폭 주름치마가 종처럼 늘어져 있다가, 한 바퀴 돌 때 우산처럼 활짝 펼쳐진다.
낱장 꽃잎을 휘두르는 꽃잎 베기와 달리, 폭과 폭이 이어진 한 벌의 옷이다. 동작: idle(늘어뜨림) · twirl(한 바퀴)"""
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
Q=16; LEN=(8,10,10,10,9); TOT=sum(LEN); Y0=36.5; R0=4.2
L_=lambda *c:[lit(rgb(x)) for x in c]
STY=dict(
 gown=dict(out=ramp('a02c68 cc4884 e468a0 f08cb8 f4acc8 f8cadc fce6ee'),inn=ramp('7c1c58 b03478 e0609c fca0c4'),vine=ramp('1c6c48 2c9c60 6cd08c'),trim=ramp('c43c7c f490b8 ffd8e8'),gem=L_('#fcc83c','#fff0a0'),fl=ramp('f8a0c4 ffd0e0 fffafc'),torn=0,over=ramp('186048 2c8c5c 5cb878 a8e0a0')),
 gown_goddess=dict(out=ramp('b8648c d890a8 ecb0bc f0c8c8 f2dcd0 f4e8d8 fcf4e8'),inn=ramp('b06a28 e0a044 fcd078 fff0b8'),vine=ramp('b07818 e8b030 ffe070'),trim=ramp('b87c1c f0bc3c fff0a0'),gem=L_('#ffd850','#fffbe0'),fl=ramp('fcb8cc ffe0e8 ffffff'),torn=0,over=ramp('a87020 dca030 fcd468 fff4b8')),
 gown_dark=dict(out=ramp('140c1c 281a34 3e2a4e 584068 745a84 9478a0 b498bc'),inn=ramp('38081c 6c1034 a81c50 e04078'),vine=ramp('3a3028 6a5a44 9c8a68'),trim=ramp('5c1038 a02058 e04c88'),gem=L_('#ff3c78','#ffb0cc'),fl=ramp('5c1c3c a03060 d8689c'),torn=1,over=ramp('1c1420 3a2c40 5c4a60 8a7488')),
 gown_ash=dict(out=ramp('121014 221c22 382e34 504248 6c5a5c 8c7874 b09c90'),inn=ramp('2a1410 4a2018 7a3018 b04c1c'),vine=ramp('4a3424 7c5a38 b08c58'),trim=ramp('3a2420 6a4030 9c6848'),gem=L_('#ff8c28','#ffd080'),fl=ramp('8a7460 b8a488 e0d0b4'),torn=2,over=ramp('241a16 463428 6c5440 9c8060')))
def make(name,c):
    s=W('gown',7); s.m.name=name; pl=[]; ov=[]; ro=[]; s.G('hip','b',(0,Y0,0)); T_=c['torn']; O,I=c['out'],c['inn']
    at=lambda r,a:(-r*sn(rad(a)),-r*cs(rad(a)))
    # 큰 폭 열여섯: 하나 걸러 앞뒤로 접힌 주름. 폭을 가로질러 덩굴 자수가 한 바퀴 이어진다
    for i in range(Q):
        a=360/Q*i; hi_=i%2==0; x,z=at(R0-(0 if hi_ else .5),a); par='hip'; off=0; nn=[]
        for j,l in enumerate(LEN):
            n=f'g{i}_{j}'; s.G(n,par,(x,Y0-off,z),(0,a if j==0 else 0,0)); r1=R0+(off+l)*.93; w=max(3,round(TAU*r1/Q*1.34)); r0=R0+off*.93
            def fp(f,ii,jj,w_,h_,off=off,j=j,i=i,hi_=hi_):
                y=off+jj+.5; t=y/TOT; X=(ii+.5-w_/2)*(1 if f=='north' else -1); hw=TAU*(R0+y*.93)/Q*.67; e=hw-abs(X); u=X/hw; th=(i+u*.5)/Q*TAU
                if e<0: return None
                hem=TOT-1.6-1.7*abs(sn(th*Q)) if not T_ else TOT-1-5.5*vn(th*7,3+T_)-2.5*(vn(th*31,1)>.6)      # 물결치는 밑단, 시들면 찢긴 밑단
                if y>hem: return None
                d=hem-y; vy=TOT*.6+2.6*sn(th*8); lace=TOT*.83
                if f=='south':   # 안감: 펼쳐질 때 드러나는 짙은 안쪽
                    if abs(u)<.09 or d<1: return lit(I[3])
                    return sh(I,.4+2*t+.5*cs(u*7),0,0)
                if T_==2 and d<1.1: return lit(rgb('#ff9a38')) if vn(th*40,2)>.45 else lit(rgb('#c8440c'))
                if d<1.2: return c['trim'][2]
                if d<2.2: return c['trim'][1]
                if T_ and t>.45 and vn(th*22,y*.35,T_)>.86: return None                               # 해진 구멍
                if not T_ and abs(y-lace)<.9 and int(math.floor(X+40))%3==0 and e>1: return None        # 레이스 구멍
                if abs(y-lace)>1 and abs(y-lace)<1.9: return c['trim'][1]
                if y<vy+.7 and y>vy-.7: return c['vine'][1 if y>vy else 2]
                k=(th*8/TAU*2)%1
                if abs(y-vy-(2.2 if sn(th*8)<0 else -2.2))<1.3 and .32<k<.6: return c['vine'][2 if k<.45 else 0]
                v=.5+5.2*t**.9+(.75 if hi_ else -.6)*cs(u*1.9)-(1.1 if e<1.1 else 0)+(.8 if hi_ and abs(X+hw*.3)<.7 else 0)-.5*(abs(u*3-round(u*3))<.13)
                return sh(O,v-(1.4*(1-min(1,y/7)) if j==0 else 0),0,0)
            s.k+=1; s.m.C(f'c{s.k}',n,(x-w/2,Y0-off-l,z),(w,l,0),fp,.03+.012*j+(.02 if hi_ else 0),share=f'g{i%4}{j}' if 0 else None); par=n; off+=l; nn.append(n)
        pl.append((nn,i))
        if hi_:   # 밑단의 작은 꽃과 도톰한 장식
            k=nn[4]; bx,by=x,Y0-TOT+5.6; s.flower(f'rf{i}',k,(bx,by,z-.6),(0,0,i*20),[(5,4,4,12),(5,3,3,38)],c['fl'],[g for g in c['gem']]+[c['gem'][1]],share='rf')
    # 가운데 층: 물결 끝 겉치마. 큰 폭 위에 비스듬히 얹힌다
    for i in range(12):
        a=30*i+15; x,z=at(R0+.7,a); ov.append((s.blade(f'o{i}','hip',(x,Y0+.6,z),(0,a,0),13,[(8,0),(8,0),(6,0)],O,(lambda t:min(1,.42+.62*t**.8)*math.sqrt(max(0,1-max(0,(t-.78)/.22)**2.2))),'torn' if T_ else 'petal',False,1.4,6,.05,share=f'o{i%3 if T_ else 0}'),i))
    # 허리: 잎으로 된 덧치마와 꽃 매듭
    for i in range(10): a=36*i; x,z=at(R0+1.2,a); ro.append((s.blade(f'p{i}','hip',(x,Y0+1.6,z),(0,a,0),7,[(6,0),(5,0)],c['over'],POINT,'leaf',False,.8,3.4,.05,share='p'),i))
    s.B('hip',-5.5,Y0-.6,-4.5,11,3,9,lambda x,y,z,nx,ny,nz,i,j: c['trim'][2 if j==0 else 1 if j==2 else 0] if not ny else c['trim'][0])
    s.flower('knot','hip',(0,Y0+.8,-5.4),(-12,0,0),[(6,5,6,14),(6,4,5,34),(4,3,3,56)],c['fl'],c['gem']+[c['gem'][1]],share='kn')
    for q in(-1,1):   # 등 뒤 큰 리본 잎
        s.blade(f'bw{q}','hip',(q*1.6,Y0+1.4,5.4),(-14,180,q*62),9,[(7,0),(6,-22)],O,ROUND,'petal',True,2,6,.04,share='bw')
    # ---- 움직임. 바깥으로 벌린 각도의 합이 자락의 모양이다
    HANG=(48,-9,-5,-1,4); OPEN=(62,13,9,4,-20); OH=(40,6,6); OO=(66,20,16); PH=(48,14); PO=(84,26)
    s.clip('idle',4,12); T=4
    for nn,i in pl:
        for j,b in enumerate(nn): s.mv(b,lambda t,i=i,j=j:(HANG[j]+(-3 if i%2 and j==0 else 0)+(1+.9*j)*sn(TAU*t/T-j*.8+i*TAU/Q*3),0,.7*j*sn(TAU*t/T-j*.7+i)))
    for nn,i in ov:
        for j,b in enumerate(nn): s.mv(b,lambda t,i=i,j=j:(OH[j]+(1.6+j)*sn(TAU*t/T-j*.8+i*TAU/12*2),0,0))
    for nn,i in ro:
        for j,b in enumerate(nn): s.mv(b,lambda t,i=i,j=j:(PH[j]+2*sn(TAU*t/T-j+i),0,0))
    # 한 바퀴: 몸을 반대로 살짝 감았다가 풀며 펼치고, 끝으로 갈수록 늦게 따라온다. 멈추면 자락이 앞질러 갔다가 내려앉는다
    T=1.7; s.clip('twirl',T,30); f=ez((0,0),(.16,-.18),(.46,1.1),(.62,1),(.98,.96),(1.36,-.12),(1.56,.05),(T,0)); w=ez((0,0),(.12,-.35),(.42,1),(.8,.8),(1.12,-.45),(1.4,.15),(T,0)); F_=lambda t:f(clamp(0,T,t))[0]; V=lambda t:w(clamp(0,T,t))[0]
    for nn,i in pl:
        for j,b in enumerate(nn): s.mv(b,lambda t,i=i,j=j:(lerp(HANG[j],OPEN[j],F_(t-.035*j))+(-3 if i%2 and j==0 else 0)+max(0,F_(t))*(.8+1.2*j)*sn(i*TAU/Q*3+t*9-j*.7),0,(-1.2-2.1*j)*V(t-.03*j)))
    for nn,i in ov:
        for j,b in enumerate(nn): s.mv(b,lambda t,i=i,j=j:(lerp(OH[j],OO[j],F_(t-.03*j))+max(0,F_(t))*2.4*sn(i*TAU/12*3+t*8-j),0,(-1.5-3*j)*V(t-.03*j)))
    for nn,i in ro:
        for j,b in enumerate(nn): s.mv(b,lambda t,i=i,j=j:(lerp(PH[j],PO[j],F_(t)),0,-6*j*V(t)))
    s.save(OUT)
for n,c in STY.items(): make(n,c)
