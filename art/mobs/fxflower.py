"""갈라진 땅에서 피어오르는 큰 꽃(slamflower)과 채찍 한 마디(whiplink). 실행: python3 fxflower.py <결과 폴더>"""
import charm
from charm import *
def flower():
    s=W('x',7); s.m.name='slamflower'; s.G('up','b',(0,0,0)); st=lambda x,y,z,nx,ny,nz,i,j: smo(CO,1.8+ny+(nz<0)*.8+(.8 if int(math.floor(y))%4==0 else 0)); s.B('up',-2.5,-14,-2.5,5,18,5,st); P=[]
    for i in range(6): a=60*i+15; x,z=-3*sn(rad(a)),-3*cs(rad(a)); P.append((s.blade(f'lf{i}','up',(x,2,z),(-72,a,0),11,[(9,0),(8,-20),(5,-26)],CO,POINT,'leaf',True,.8,4.8,share='lf'),'l',i))
    for k,(n,w,segs,rp,lo,hi) in enumerate(((8,17,((10,0),(9,-14),(6,24)),P1,.6,4.8),(7,15,((9,0),(8,-12),(5,22)),P2,.8,5.4),(6,12,((8,0),(7,-10)),P2,1.4,5.8),(5,8,((6,0),(5,-8)),P2,2.6,6))):
        for i in range(n): a=360/n*i+k*19; r=3.4-k*.6; x,z=-r*sn(rad(a)),-r*cs(rad(a)); P.append((petal(s,f'p{k}_{i}','up',(x,4+k*.7,z),(0,a,0),w,segs,rp,ROUND,lo,hi,True,.04,f'p{k}',dew=k<2),k,i))
    s.B('up',-3,4,-3,6,5,6,lambda *q:lit(GD[2+(q[6]+q[7])%2])); s.B('up',-2,8,-2,4,3,4,lambda *q:lit(GD[3+(q[6]+q[7])%2]))
    for i in range(8): a=45*i; g=s.G(f'st{i}','up',(0,8,0),(-26-6*(i%2),a,0)); s.B(g,-.5,8,-.5,1,9,1,lambda *q:smo(GD,1.8)); s.B(g,-1,16,-1,2,2,2,lambda *q:lit(GD[4]))
    OP=(-68,-50,-31,-13)
    def pet(t,op,rise):
        for nn,k,i in P:
            if k=='l': s.mv(nn[0],lambda t,i=i:(58*(1-op(t,.1)),0,0),scale=lambda t:max(.01,op(t,0))); continue
            for j,b in enumerate(nn): s.mv(b,lambda t,j=j,k=k,i=i:((OP[k]*op(t,.03*k)-6*(1-op(t,.03*k)) if j==0 else (34 if j==1 else 6)*(1-op(t,.05+.03*k)))+1.5*sn(TAU*t/3+i)*(op(t,0)>.98),0,0))
        s.mv('up',lambda t:(0,60*(1-rise(t)),0),lambda t:(0,-34*(1-rise(t)),0))
        for i in range(8): s.mv(f'st{i}',lambda t:(24*(1-op(t,.1)),0,0),scale=lambda t:max(.01,op(t,.12)))
    s.clip('grow',1,24); pet(0,lambda t,d:1.12*sm(.2+d,.55+d,t)-.12*sm(.55+d,.85+d,t),lambda t:1.1*sm(0,.25,t)-.1*sm(.25,.5,t)); s.clip('idle',3,8); pet(0,lambda t,d:1,lambda t:1); s.clip('wither',1,16); pet(0,lambda t,d:1-.9*sm(0,.6,t),lambda t:1-1.15*sm(.35,1,t)); s.save(OUT)
def link():
    VL=ramp('0c3c34 145048 1f7050 349464 64bc84 a8e4a8'); s=W('x',4); s.m.name='whiplink'; s.B('b',-1.5,-1.5,-5,3,3,10,lambda x,y,z,nx,ny,nz,i,j: smo(VL,1.6+(ny>0)*1.2-(ny<0)*.8+(1.2 if (x+y+z)%5<1 else 0))); s.B('b',-2,-1,-5,4,2,10,lambda x,y,z,nx,ny,nz,i,j: smo(VL,1.2+(ny>0)*1.3+(.9 if (z+x)%4<1 else 0)))
    for q in(-1,1): s.blade(f'l{q}','b',(q*1.4,.6,1),(38,0,-q*62),5,[(4,0),(4,-14)],CO,POINT,'leaf',share='wl')
    s.clip('idle',1,2); s.mv('b',rot=lambda t:(0,0,0)); s.save(OUT)
flower(); link()
