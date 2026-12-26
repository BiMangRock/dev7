"""이펙트 새 도안에 쓰는 모델: 바닥에 남는 가시(thornpatch2)와 뿌리 줄 한 토막(rootlink), 감는 넝쿨, 뿌리 기둥, 하트. 실행: python3 fxmodels.py <결과 폴더>"""
import sys
from math import floor
from walkkit import *
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'
BK=ramp('0a0812 18121e 2a2030 40323f 5a4656 7c6872'); TH=ramp('3c2434 6c4854 a87c7c dcb89c f8e4c0 fffff0'); PK=ramp('5c0830 a81458 f03884 ff80b4 ffd0e4'); RT=ramp('1c0818 38102c 581c40 802c58 b04c78')
def bark(x,y,z,nx,ny,nz,i,j):
    g=abs(((x if nz else z)+y*.5+2*vn(y*.25,x*.25,z*.25))%3.6-1.8)
    return lit(sh(PK,1.8+2*vn(y*.3,1),i,j)) if g<.35 and vn(y*.2,x*.3+3,z*.3)>.55 else sh(BK,.8+g*1.4+1.3*vn(x*.35,y*.35,z*.35),i,j)
def patch():
    s=W('x',3); s.m.name='thornpatch2'; s.G('up','b',(0,0,0)); tr={}
    for n,(a,d,lean,L,w) in enumerate(((0,0,4,25,5),(35,7,-22,19,4),(105,8,-30,15,4),(160,7,-20,21,4),(215,8,-34,14,3),(262,7,-24,18,4),(318,8,-32,16,3))):
        x,z=-d*sn(rad(a)),-d*cs(rad(a)); g=s.G(f's{n}','up',(x,-1,z),(lean,a,0)); b=lambda f:(lambda x_,y_,z_,nx,ny,nz,i,j: sh(TH,f+(y_%7)*.16+(.5 if nx>0 or nz<0 else -.3)-(1.2 if int(y_)%5==0 else 0),i,j))
        s.B(g,x-w/2-1,-2,z-w/2-1,w+2,5,w+2,bark,.03*n); s.B(g,x-w/2,2,z-w/2,w,round(L*.3),w,b(.7)); y=2+round(L*.3)
        k=s.G(f's{n}k','s%d'%n,(x,y,z),(20,0,0)); q=max(2,w-1); s.B(k,x-q/2,y-1,z-q/2,q,round(L*.32)+1,q,b(1.7)); y+=round(L*.32)
        m=s.G(f's{n}m',k,(x,y,z),(26,0,0)); q=max(1,w-2.); q=int(q); s.B(m,x-q/2,y-1,z-q/2,q,round(L*.22)+1,q,b(2.8)); y+=round(L*.22); s.B(m,x-.5,y-1,z-.5,1,4,1,lambda *r: lit(PK[3+(r[7]<2)]))
        tr[f's{n}']=n
    for i in range(6): a=60*i+15; x,z=-9*sn(rad(a)),-9*cs(rad(a)); s.ball('up',(x,.4,z),3,bark,2,3,.02*i)
    for i in range(5): a=72*i; s.blade(f'l{i}','up',(-10*sn(rad(a)),1,-10*cs(rad(a))),(-62,a,0),5,[(5,0),(4,-24)],ramp('180c20 34183c 542c5c 80488c b47cbc'),POINT,'torn',share='lf')
    ups=lambda t,d: 0 if t<d else 1.25*sm(d,d+.16,t)-.25*sm(d+.16,d+.34,t)
    s.clip('grow',.8,24); [s.mv(f's{n}',scale=lambda t,n=n:(max(.01,min(1,ups(t,n*.035))),max(.01,ups(t,n*.035)),max(.01,min(1,ups(t,n*.035))))) for n in range(7)]
    for i in range(5): s.mv(f'l{i}',scale=lambda t:(max(.01,sm(.3,.7,t)),)*3)
    s.clip('idle',3,8); [s.mv(f's{n}',rot=lambda t,n=n:(1.6*sn(TAU*t/3+n),0,1.2*sn(TAU*t/3+n*2))) for n in range(7)]
    s.save(OUT)
def link():
    s=W('x',4); s.m.name='rootlink'; s.B('b',-2,-2,-9,4,4,18,lambda x,y,z,nx,ny,nz,i,j: lit(sh(PK,2.6,i,j)) if abs(((x+y+z*.55)%7)-3.5)<.4 else sh(RT,1.1+1.5*vn(x*.5,y*.5,z*.25)+(ny>0)*.9-(ny<0)*.6,i,j))
    s.B('b',-3,-1,-9,6,2,18,lambda x,y,z,nx,ny,nz,i,j: sh(RT,.7+1.6*vn(x*.4,y*.4+3,z*.3)+(ny>0)*.6,i,j)); s.B('b',-1,-3,-9,2,6,18,lambda x,y,z,nx,ny,nz,i,j: sh(RT,1+1.6*vn(x*.4,y*.4+5,z*.3)+(ny>0)*.8,i,j))
    for n,(z,a) in enumerate(((-6,20),(0,140),(5,260))): g=s.G(f't{n}','b',(0,0,z),(0,0,a)); s.B(g,-1,2,z-1,2,3,2,lambda *q: sh(TH,2,q[6],q[7])); s.B(g,-.5,5,z-.5,1,2,1,lambda *q: lit(PK[3]))
    s.clip('idle',1,2); s.mv('b',rot=lambda t:(0,0,0)); s.save(OUT)
VN=ramp('0c2c22 13452c 1f6636 338844 5cb052 98d468 d4f49c'); LF=ramp('0f3524 17502c 247038 3d9446 68b854 a0d870 d8f4a8'); WD=ramp('24160e 3a2616 543a22 745434 98744c c09c6c'); MS=ramp('1c4024 2c6030 48883c 74b04c b0d870')
def coil():
    """발에서 가슴까지 두 가닥이 감아 오르는 넝쿨. grow로 차례로 감기고 idle로 조이고 snap으로 끊어진다"""
    s=W('x',8); s.m.name='vinecoil'; seg=[]; vn_=lambda k:(lambda x,y,z,nx,ny,nz,i,j: sh(VN,1.6+1.3*ny+1.4*vn(x*.4+k,y*.5,z*.5)+(1.2 if (i+j)%5==0 else 0),i,j))
    for h in(0,1):
        for i in range(24):
            q=i/23; a=h*180+(1 if h==0 else -1)*i*37; r=14.5-2.5*q; y=1+46*q; x,z=-r*sn(rad(a)),-r*cs(rad(a)); w=4 if i<14 else 3; n=s.G(f'c{h}_{i}','b',(x,y,z),(0,a,(1 if h==0 else -1)*-12)); s.B(n,x-6,y-w/2,z-w/2,12,w,w,vn_(i),.02*(i%3)); seg.append((n,h,i))
            if i%3==1: s.blade(f'k{h}_{i}',n,(x,y+1,z-1),(-58,0,28 if i%2 else -28),6,[(5,0),(4,-22)],LF,POINT,'leaf',share='kl')
            if i%5==3: s.flower(f'f{h}_{i}',n,(x,y,z-2.4),(0,0,0),[(5,3,3,24)],ramp('8c1c58 e868a0 ffc4dc ffffff'),ramp('8c5410 c88418 f4b82c ffdc5c fff4b0'),cs_=1,share='kf')
    for i in range(7): a=TAU*i/7; s.blade(f'g{i}','b',(-13*sn(a),0,-13*cs(a)),(-70,dgr(a),0),8,[(6,0),(6,-20)],LF,POINT,'leaf',share='gl')
    s.clip('grow',1,24); [s.mv(n,scale=lambda t,i=i:(lambda q:(max(.01,q),max(.01,q),max(.01,q)))(1.18*sm(i*.032,i*.032+.14,t)-.18*sm(i*.032+.14,i*.032+.26,t))) for n,h,i in seg]; [s.mv(f'g{i}',scale=lambda t:max(.01,sm(0,.25,t))) for i in range(7)]
    s.clip('idle',.8,16); [s.mv(n,rot=lambda t,i=i:(0,0,2.5*sn(TAU*t/.8-i*.4)),scale=lambda t,i=i:1+.05*sn(TAU*t/.8-i*.3)) for n,h,i in seg]
    s.clip('snap',.7,24); [s.mv(n,rot=lambda t,i=i,h=h:(120*t*(i%3-1),0,160*t*(1 if h else -1)),pos=lambda t,i=i:(0,18*t-60*t*t if i>4 else 0,-30*t),scale=lambda t:max(.01,1-sm(.3,.7,t))) for n,h,i in seg]; [s.mv(f'g{i}',scale=lambda t:max(.01,1-sm(.4,.7,t))) for i in range(7)]
    s.save(OUT)
def lift():
    """발밑에서 솟아 사람을 들어 올리는 뿌리 기둥"""
    s=W('x',6); s.m.name='rootlift'; s.G('up','b',(0,0,0)); H=80
    bk=lambda k:(lambda x,y,z,nx,ny,nz,i,j: sh(MS,1.6+2*vn(x*.3,y*.3,z*.3)+ny,i,j) if vn(x*.13+k,y*.09,z*.13)>.62 else sh(WD,.5+abs(((x if nz else z)+y*.35+2*vn(y*.15,x*.2,k))%4-2)*1.3+1.1*vn(x*.3,y*.2,z*.3)+(ny>0),i,j))
    for k in range(6):
        par='up'; a0=60*k; r=9; y=-6
        for j in range(8):
            a=a0+j*26; q=j/7; rr=9-2.5*sn(q*pi)+3*q*q; x,z=-rr*sn(rad(a)),-rr*cs(rad(a)); w=8-(j//3); n=s.G(f'r{k}_{j}','up',(x,y,z),(4,a,-16)); s.B(n,x-w/2,y-1,z-w/2,w,13,w,bk(k),.03*((k+j)%3)); y+=11
    s.ball('up',(0,H-1,0),13,bk(9),4,13)
    for i in range(12): a=30*i; x,z=-11*sn(rad(a)),-11*cs(rad(a)); s.blade(f'l{i}','up',(x,H+1,z),(-(74+(i%2)*14),a,0),9,[(7,0),(7,-16),(4,-20)],LF,POINT,'leaf',share='pl')
    for i in range(7): a=TAU*i/7+.2; g=s.G(f'gr{i}','b',(-13*sn(a),0,-13*cs(a)),(-52,dgr(a),0)); s.B(g,-13*sn(a)-2.5,-3,-13*cs(a)-2.5,5,13,5,bk(i)); h=s.G(f'gs{i}',g,(-13*sn(a),10,-13*cs(a)),(-40,0,0)); s.B(h,-13*sn(a)-1.5,9,-13*cs(a)-1.5,3,10,3,bk(i))
    up=lambda t: -94*(1-(1.08*sm(0,.34,t)-.08*sm(.34,.6,t)))
    s.clip('rise',.8,30); s.mv('up',pos=lambda t:(0,up(t),0)); [s.mv(f'gr{i}',scale=lambda t:max(.01,sm(0,.2,t))) for i in range(7)]
    s.clip('idle',2,12); [s.mv(f'l{i}',rot=lambda t,i=i:(4*sn(TAU*t/2+i),0,0)) for i in range(12)]
    s.clip('sink',.9,20); s.mv('up',rot=lambda t:(0,40*t,0),pos=lambda t:(0,-94*sm(0,.9,t),0)); [s.mv(f'gr{i}',scale=lambda t:max(.01,1-sm(.5,.9,t))) for i in range(7)]
    s.save(OUT)
def heart():
    """이쁜꽃이 날려 보내는 도톰한 하트"""
    s=W('x',7); s.m.name='heart'; HP=ramp('5c0418 a80c34 e82850 ff5c7c ff94a8 ffe0e0'); rows=['.oo.oo.','oppoppo','opwpppo','opppppo','.opppo.','..opo..','...o...']; at=lambda x,y: rows[y][x] if 0<=y<7 and 0<=x<7 else '.'
    def skin(x,y,z,nx,ny,nz,i,j):
        k=at(int(floor(x/2+3.5)),int(floor(3.5-y/2))); return lit(HP[5]) if k=='w' and nz else sh(HP,(.3 if k=='o' else 2.6)+(y+7)*.09-(.5 if not nz else 0),i,j)
    for y in range(7):
        for want,deep in(('op',2),('pw',4)):
            x=0
            while x<7:
                n=x
                while n<7 and at(n,y) in want+'w' and at(n,y)!='.': n+=1
                if n>x: s.B('b',x*2-7,5-y*2,-deep/2,(n-x)*2,2,deep,skin); x=n
                else: x+=1
    s.clip('idle',1,2); s.mv('b',rot=lambda t:(0,0,0)); s.save(OUT)
patch(); link(); coil(); lift(); heart()
