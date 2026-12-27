"""기술에 쓰는 꽃 모델 셋. 실행: python3 flowerbits.py <결과 폴더>
sunbloom: 자라는 해바라기(grow 0초는 싹, 1초는 활짝). suncore: 하늘에 뜨는 해꽃(spin). blossom: 색을 입혀 쓰는 하얀 꽃"""
import sys; O=sys.argv[1]; sys.argv=[sys.argv[0],O]
from bloomlings import *
E=lambda a,b,t: sm(a,b,t)
def seeds(w,n=1.2):
    return lambda f,i,j,W_,H: None if f in('north','south') and math.hypot(i+.5-w/2,j+.5-w/2)>w/2+.2 else lit(smo(GD,3)) if f=='north' and math.hypot(i+.5-w/2,j+.5-w/2)<n else smo(SEED,1.2+((i*3+j*5)%4)*.8+(math.hypot(i+.5-w/2,j+.5-w/2)>w/2-1)*.8)
CM.RIM=ramp('d08410 f0ac20 ffd048'); s=W('x',5); s.m.name='sunbloom'; st=s.chain('st','b',(0,0,0),((8,4,0),(8,-6,0),(7,-10,0)),2,lambda x,y,z,nx,ny,nz,i,j: smo(MOSS,1.8+ny+(int(y)%4==0)*.8),down=False)
lf=[]
for k,(y,a,par) in enumerate(((3,70,st[0]),(5,-80,st[0]),(11,40,st[1]),(13,-130,st[1]))): lf.append(s.blade(f'lf{k}',par,(0,y,0),(-58,a,0),6,((5,0),(5,-34)),MOSS,ROUND,'leaf',True,share='lf'))
s.G('hd',st[-1],(0,23,0),(24,0,0)); pt=[]
for k,(m,z0,w,sg,rp) in enumerate(((13,.4,5,((6,0),(3,-16)),SUN),(13,-.3,5,((5,0),(2,-20)),HONEY),(8,-1,4,((4,0),),ramp('a84808 d07010 f09018 ffac30 ffc458 ffdc88 fff0c0')))):
    for i in range(m): s.G(f'p{k}{i}z','hd',(0,23,z0),(0,0,360/m*(i+.5*k))); pt.append((petal(s,f'p{k}{i}',f'p{k}{i}z',(0,25.6-k*.4,z0),(0,0,0),w,sg,rp,ROUND if k<2 else POINT,1,4.1,True,.03,f'p{k}'),k,i))
s.k+=1; s.m.C('sd','hd',(-3.5,19.5,-2),(7,7,2),seeds(7)); s.B('hd',-2,21,.4,4,4,1,lambda *k: smo(MOSS,2.4))
s.clip('grow',1,24); s.mv('b',None,None,lambda t:(.3+.7*E(0,.4,t),max(.02,E(0,.55,t)*1.0+.12*bmp(.3,.5,.5,.8,t)),.3+.7*E(0,.4,t))); s.mv('hd',lambda t:(-40*(1-E(.3,.8,t)),0,0),None,lambda t:(.35+.65*E(.25,.7,t),)*3)
for nn,k,i in pt: [s.mv(b,lambda t,k=k,i=i,j=j:(((-78 if j==0 else -20)*(1-E(.38+.08*k+.012*i,.72+.08*k+.012*i,t))+(8+10*k if j==0 else 0))*-1*(-1),0,0)) for j,b in enumerate(nn)]
for k,nn in enumerate(lf): s.mv(nn[0],lambda t,k=k:(52*(1-E(.15+.1*k,.5+.1*k,t)),0,0))
s.save(O)
s=W('x',5); s.m.name='suncore'; CM.RIM=ramp('e89818 ffc838 ffe070'); L_=[]
for k,(m,r,z0,w,sg,rp,sh,tl) in enumerate(((16,9,1.6,6,((9,0),(8,-10)),ramp('d08414 f4a820 ffc030 ffd860 ffec98 fffbdc ffffff'),POINT,4),(16,7.4,.6,6,((7,0),(5,-14)),SUN,ROUND,10),(12,5.6,-.4,5,((5,0),(3,-22)),ramp('c86008 f08c18 ffac30 ffc850 ffe080 fff0b8 ffffff'),ROUND,18),(9,4,-1.4,4,((4,0),),HONEY,POINT,30))):
    s.G(f'l{k}','b',(0,0,0))
    for i in range(m): s.G(f'p{k}{i}z',f'l{k}',(0,0,z0),(0,0,360/m*(i+.5*(k%2)))); petal(s,f'p{k}{i}',f'p{k}{i}z',(0,r,z0),(tl,0,0),w,sg,rp,sh,1.2,4.3,True,.03,f'p{k}'); 
s.k+=1; s.m.C('sd','b',(-5,-5,-3),(10,10,4),seeds(10,2.4)); s.clip('spin',6,16); s.mv('l0',lambda t:(0,0,45*t/6)); s.mv('l1',lambda t:(0,0,-45*t/6)); s.mv('l2',lambda t:(0,0,60*t/6)); s.mv('l3',lambda t:(0,0,-80*t/6)); s.save(O)
s=W('x',3); s.m.name='blossom'; WH=ramp('a8a8a8 bcbcbc d0d0d0 e4e4e4 f4f4f4 ffffff ffffff'); CM.RIM=ramp('e0e0e0 f4f4f4 ffffff')
for k,(l,t,w) in enumerate(((4,-62,4),(3,-34,3))):
    for i in range(5): s.G(f'p{k}{i}z','b',(0,0,0),(0,72*i+36*k,0)); petal(s,f'p{k}{i}',f'p{k}{i}z',(0,.3*k,-.4),(t,0,0),w,((l,0),),WH,ROUND,1.2,5.6,True,.02,f'p{k}')
s.B('b',-1,0,-1,2,2,2,lambda *k: lit((255,255,255))); s.clip('idle',1); s.mv('b',lambda t:(0,0,0)); s.save(O)
