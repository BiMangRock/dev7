"""솟는 나무 기둥(rootpost), 하늘에서 떨어지는 꽃송이 세 가지(fallflower0~2), 꽃잎 칼날(petalblade, petalblade2). 실행: python3 fxtree.py <결과 폴더>"""
import spirit
from spirit import *
def post():
    s=W('x',5); s.m.name='rootpost'; s.G('up','b',(0,0,0)); L=[]
    for k in range(4):
        a0=90*k
        for j in range(9):
            a=a0+j*30; q=j/8; rr=7.5-5*q+1.2*sn(j*1.3+k); x,z=-rr*sn(rad(a)),-rr*cs(rad(a)); w=8-j//2 if j<7 else 4-(j-7); y=-6+j*11; n=s.G(f'r{k}_{j}','up',(x,y,z),(5,a,-15)); s.B(n,x-w/2,y-1,z-w/2,w,13,w,wood(DW if j<2 else WD,2.2+j*.12,sd=k+j*.3,moss=.3 if j<6 else 0),.02*((k+j)%3))
    for i,(y,a,l) in enumerate(((36,20,16),(52,140,18),(62,260,15),(74,60,14),(82,190,13),(88,320,12))):
        x,z=-3*sn(rad(a)),-3*cs(rad(a)); g=s.G(f'b{i}','up',(x,y,z),(-52,a,0)); s.B(g,x-1.5,y,z-1.5,3,l//2+1,3,wood(WD,2.8,sd=i)); h=s.G(f'c{i}',g,(x,y+l//2,z),(26,0,18)); s.B(h,x-1,y+l//2,z-1,2,l-l//2+1,2,wood(PW,2.4,sd=i))
        for m in range(4): L.append((s.blade(f'l{i}_{m}',h,(x,y+l-1-m,z),(-46+m*8,90*m+i*20,0),7,((6,0),(5,-22)),LV,POINT,'leaf',share='pl'),i+m))
        if i%2: bloom(s,f'f{i}',h,(x,y+l,z-1),(20,0,0),((5,5,5,14),(5,3,3,46)),1,'pf',BL)
    for m in range(7): a=360/7*m; L.append((s.blade(f'tp{m}','up',(-2*sn(rad(a)),92,-2*cs(rad(a))),(-40-(m%2)*24,a,0),9,((8,0),(7,-18),(4,-20)),LV,POINT,'leaf',share='tp'),m))
    for m in range(5): y=20+m*13; a=72*m*2; s.B(s.G(f'g{m}','up',(-6*sn(rad(a))*(1-m*.12),y,-6*cs(rad(a))*(1-m*.12)),(0,a,0)),-6*sn(rad(a))*(1-m*.12)-1.5,y,-6*cs(rad(a))*(1-m*.12)-2.5,3,4,3,lambda *q: lit(GO[3]),0,'kn')
    for i in range(6): a=60*i+10; x,z=-9*sn(rad(a)),-9*cs(rad(a)); g=s.G(f'gr{i}','b',(x,0,z),(-58,a,0)); s.B(g,x-2.5,-3,z-2.5,5,12,5,wood(DW,2.4,sd=i)); h=s.G(f'gs{i}',g,(x,9,z),(-42,0,0)); s.B(h,x-1.5,8,z-1.5,3,10,3,wood(DW,2.9,sd=i))
    H=118; up=lambda t:-H*(1-(1.07*sm(0,.4,t)-.07*sm(.4,.66,t)))
    s.clip('rise',.8,30); s.mv('up',lambda t:(0,60*(1-sm(0,.5,t)),0),lambda t:(0,up(t),0)); [s.mv(f'gr{i}',scale=lambda t:max(.01,sm(0,.2,t))) for i in range(6)]
    for nn,k in L: s.mv(nn[0],lambda t:(-50*(1-sm(.25,.75,t)),0,0),scale=lambda t:max(.01,1.15*sm(.2,.6,t)-.15*sm(.6,.8,t)))
    s.clip('idle',3,8); [s.mv(b,lambda t,k=k,j=j:(3*(1+j)*sn(TAU*t/3+k-j*.7),0,0)) for nn,k in L for j,b in enumerate(nn)]
    s.clip('sink',.9,20); s.mv('up',lambda t:(0,-50*t,0),lambda t:(0,-H*sm(0,.9,t),0)); [s.mv(f'gr{i}',scale=lambda t:max(.01,1-sm(.5,.9,t))) for i in range(6)]; s.save(OUT)
def fall():
    for v,(a,b,c) in enumerate(((P1,P2,GO),(BL,ramp('e890b8 ffc0d8 ffe0ec fff4f8 ffffff'),GO),(ramp('b04c10 e8861c ffb430 ffd868 fff0a8 fffce0'),ramp('e8861c ffb430 ffd868 fff0a8 fffce0'),ramp('7c2c0c b84c14 e87c24 ffb050 ffe0a0')))):
        s=W('x',v); s.m.name=f'fallflower{v}'; s.G('fl','b',(0,0,0)); nn=[]
        for k,(n,w,segs,t) in enumerate(((7,11,((7,0),(7,12)),-74),(7,9,((6,0),(6,10)),-52),(5,7,((5,0),(4,6)),-28))):
            for i in range(n): d=360/n*i+k*24; nn.append((petal(s,f'p{k}_{i}','fl',(-1.6*sn(rad(d)),k*.8,-1.6*cs(rad(d))),(t,d,0),w,segs,a if k==0 else b,ROUND if v!=2 else TEAR,.6+k*.4,5+k*.3,True,.04,f'p{k}',dew=k==0),k+i))
        s.B('fl',-2.5,0,-2.5,5,5,5,lambda *q:lit(smo(c,2.4+(q[6]+q[7])%2))); s.B('fl',-1.5,5,-1.5,3,2,3,lambda *q:lit(smo(c,3.6)))
        for i in range(5): d=72*i+30; s.blade(f'l{i}','fl',(-1.5*sn(rad(d)),-1,-1.5*cs(rad(d))),(-104,d,0),6,((6,0),(5,18)),CO,POINT,'leaf',share='fl')
        s.B('fl',-1,-9,-1,2,9,2,lambda *q: smo(CO,2.4))
        s.clip('fall',1,16); [s.mv(b,lambda t,k=k,j=j:(12+8*j+5*sn(TAU*t+k),0,0)) for q,k in nn for j,b in enumerate(q)]; s.clip('land',.5,24); [s.mv(b,lambda t,j=j:((12+8*j)*(1-sm(0,.12,t))-18*sm(0,.14,t)+10*sm(.14,.4,t),0,0)) for q,k in nn for j,b in enumerate(q)]; s.save(OUT)
def blade():
    """벚꽃잎처럼 넓고 끝이 살짝 파인 큰 꽃잎. 가운데와 양옆을 나눠 오목하게 휜다"""
    for v,(rp,vein,gr) in enumerate(((ramp('d84c88 f078a8 fc9cc0 ffbcd4 ffd6e4 ffeaf1 fffafc'),ramp('e4689c f894b8 ffb4cc'),CO),(ramp('2c0c20 4c1634 6c2448 8c3860 a8587c c484a0 dcb0c0'),ramp('1c0814 3c1028 5c1c3c'),ramp('14100c 241c18 382c24 50403a')))):
        s=W('x',9); s.m.name='petalblade'+('2' if v else ''); y=0; par='b'; L=44; HW=17
        def paint(X,Y):
            t=Y/L; hw=HW*min(1,.16+1.02*sm(-.05,.66,t))*math.sqrt(max(0,1-max(0,(t-.6)/.4)**2.1)); e=hw-abs(X)
            if t>.86: e=min(e,abs(X)*1.15-(t-.86)*L*1.25+1.2)      # 끝의 부드러운 홈
            if v: e-=1.1*vn(X*.45+3,Y*.4)+(1.3 if vn(X*.2,Y*.2+7)>.72 else 0)
            if e<=0: return None
            q=.1+4.3*sm(0,.95,t)+1.5*(abs(X)/max(1,hw))**2.4
            a=X/max(1,hw); near=min(abs(a-c-(.05*sn(t*6+c*9)))*hw for c in(-.72,-.46,-.22,0,.22,.46,.72))
            if near<.5 and t<.72 and e>2.5 and (t<.3 or abs(a)<.6): return smo(vein,.8+2.4*t) if t<.34 else smo(rp,q-.8)
            if e<1.1: return smo(rp,q-1.6 if not v else q+1.6)
            return smo(rp,q)
        for j,(l,bend) in enumerate(((8,-10),(9,9),(9,12),(9,10),(9,-16))):
            n=s.G(f's{j}',par,(0,y,0),(bend,0,0)); cup=16
            for nm,x0,w,ry in(('m',-6,12,0),('r',6,12,cup),('l',-18,12,-cup)):
                g=n if nm=='m' else s.G(f's{j}{nm}',n,(6 if nm=='r' else -6,y,0),(0,ry,0))
                s.k+=1; s.m.C(f'c{s.k}',g,(x0,y,0),(w,l,0),(lambda f,i,jj,W_,h,o=y,x0=x0,w=w: paint(x0+w-i-.5 if f=='north' else x0+i+.5,o+h-1-jj+.5)),.02,f'pb{j}{nm}')
            par=n; y+=l
        s.B('b',-1.5,-5,-1.5,3,7,3,lambda *q: smo(gr,1.6+q[1]%2*.5)); [s.blade(f'cx{i}','b',(0,0,0),(28,72*i,0),6,((8,0),),gr,POINT,'leaf',share='cx') for i in range(5)]
        s.clip('idle',2,12); [s.mv(f's{j}',lambda t,j=j:(2.5*sn(TAU*t/2-j*.7),0,1.5*sn(TAU*t/2-j*.5))) for j in range(1,5)]; s.save(OUT)
if __name__=='__main__': post(); fall(); blade()
