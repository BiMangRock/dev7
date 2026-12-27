"""꽃 수레 상점. 두 배 촘촘한 픽셀이라 0.5배로 그린다. 앞은 -Z이고 상인은 수레 뒤(+Z)에 선다. 실행: python3 flowercart.py <결과 폴더>"""
import sys; from bloomlings import *
O=sys.argv[1]
WD=ramp('3c2414 5a3820 785030 98683c b8864c d8a868 f0cc90'); BLU=ramp('2850a0 3c74cc 589cec 88c0fc b8dcff e0f2ff'); CRM=ramp('a89474 ccbc98 e8dcbc f8f0d8 fffaec ffffff'); EMR=ramp('0c5c34 14944c 2cd070 8cf8ac e4fff0')
PKS=ramp('b03070 dc5490 f884b0 ffacca ffcfe0 ffe8f0'); SKY=ramp('2c5cc0 4484e4 64a8fc 94ccff c8e6ff f4fbff'); VIO=ramp('6c50c0 9478e4 bca4ff d8c8ff f0e8ff ffffff'); POT=ramp('6c2c18 943c20 bc5830 d87c48 f0a070')
def plank(L=0,ax='x'):
    def f(x,y,z,nx,ny,nz,i,j):
        u,v=(x,y+z*.001 if ny==0 else z) if ax=='x' else (y,x+z); r=int(v//6); return smo(WD,2.7+ny*.9-(v%6<1)*1.6+((r*7)%3-1)*.35+(math.sin(u*.35+r*2)+math.sin(u*.13+r))*.35)
    return f
s=W('x',5); s.m.name='flowercart'; PX=plank(); PY=plank(ax='y')
# 몸통: 널빤지 계산대와 두꺼운 윗판
s.B('b',-44,20,-18,88,26,30,PX); s.B('b',-48,46,-22,96,4,38,PX); s.B('b',-46,18,-20,92,3,34,lambda x,y,z,nx,ny,nz,i,j: smo(WD,1.4+ny+(int(x)%9==0)))
for x in(-46,42): s.B('b',x,18,-20,4,29,4,PY); s.B('b',x,18,11,4,86,4,PY); s.B('b',x,49,-20,4,57,4,PY)
for x in(-15,15): s.B('b',x-2,20,-19,4,26,2,PY,.1)
# 앞판 세 칸의 꽃 조각
for k,(x,rp) in enumerate(((-30,PKS),(0,SKY),(30,VIO))): s.flower(f'fr{k}','b',(x,33,-18.4),(0,0,0),((5,8,8,-14),(5,5,5,-34)),rp,GD,cs_=4,share=f'fr{k}')
# 바퀴 둘: 여덟 조각 테와 바퀴살
for q in(-1,1):
    w=s.G(f'wh{q}','b',(q*50,17,-2)); 
    for i in range(8):
        n=s.G(f'wh{q}r{i}',w,(q*50,17,-2),(45*i,0,0)); s.B(n,q*50-2,17+13,-2-7,4,4,14,lambda x,y,z,nx,ny,nz,i,j: smo(WD,2+abs(nx)*.8+(j==0)*1.4),.01*(i%2),share='rim')
        if i<4: s.B(n,q*50-1,17-14,-3,2,28,2,lambda *k: smo(WD,3.2),.01*i,share='spk')
    s.B(w,q*50-3,14,-5,6,6,6,lambda x,y,z,nx,ny,nz,i,j: smo(GD,2.6+ny+(i+j)%2*.6))
# 뒤쪽 선반: 말린 주문서가 꽂힌 칸
s.B('b',-42,50,12,20,34,2,PX); s.B('b',22,50,12,20,34,2,PX)
for sx in(-32,32):
    for l in range(3): s.B('b',sx-10,50+l*12,4,20,2,9,PX,.02)
    for l in range(3):
        for k in range(3):
            rp=(PKS,SKY,VIO,CRM,MOSS)[(l*3+k+(sx>0)*2)%5]; x=sx-6+k*6; s.B('b',x-2,52+l*12,2,4,4,10,lambda x_,y_,z_,nx,ny,nz,i,j,rp=rp: smo(CRM,3-((i+j)%2)*1.4) if abs(nz) else smo(rp,3+ny-(int(z_)%5==0)*1.4),.03*(k%2),share=f'sc{(l*3+k+(sx>0)*2)%5}')
# 지붕: 줄무늬 천 여덟 폭, 끝은 물결 모양 자락
for i in range(8):
    x=-52+13*i; rp=BLU if i%2==0 else CRM; g=s.G(f'aw{i}','b',(x+6.5,108,14),(-13,0,0)); cl_=lambda a,b,c,nx,ny,nz,u,v,rp=rp: smo(rp,(2.2 if rp is BLU else 3)+ny*.3-(u in(0,12))*.6-(v%9==0)*.5)
    s.B(g,x,107,-30,13,2,46,cl_,.02*(i%2),share=f'aw{i%2}'); h=s.G(f'awf{i}',g,(x+6.5,108,-30),(13,0,0)); s.B(h,x,99,-31,13,9,1,lambda a,b,c,nx,ny,nz,u,v,rp=rp: None if v>5 and abs(u-6)>(6,5,3)[min(2,v-6)] else smo(rp,3.4-v*.16-(v==5 or u in(0,12))*.6),.02*(i%2),share=f'af{i%2}')
s.B('b',-52,103,11,104,4,5,PX,.05)
# 지붕 앞의 물망초 꽃줄과 덩굴
for i in range(9):
    x=-48+12*i; h=f'awf{min(7,i)}'; s.flower(f'gl{i}',h,(x,107-(i%2)*2,-32.6),(0,0,i*17),((5,5,5,-24),),(SKY,PKS,VIO)[i%3],GD,cs_=2,share=f'gl{i%3}')
    if i<8: s.blade(f'gv{i}',h,(x+6,107,-32),(-24,0,150+60*(i%2)),4,((6,0),),MOSS,ROUND,'leaf',True,share='gv')
# 화분 두 개
for q,rps in((-1,(PKS,CRM,PKS,VIO)),(1,(SKY,VIO,SKY,CRM))):
    x=q*36; s.B('b',x-6,50,-18,12,8,11,lambda a,b,c,nx,ny,nz,i,j: smo(POT,2+ny*1.5+(j<2)*1.2-(i%5==0)*.3)); s.B('b',x-7,57,-19,14,3,13,lambda a,b,c,nx,ny,nz,i,j: smo(ramp('38241a 4c3424 64462e'),1) if ny>0 and 1<i<12 and 1<j<11 else smo(POT,3+ny))
    for i,rp in enumerate(rps):
        a=i*1.7+q; c=s.G(f'pt{q}{i}','b',(x+3*math.sin(a),58,-12+3*math.cos(a)),(14*math.cos(a)-8,0,-16*math.sin(a))); px,py,pz=s.piv[c]; l=9+4*(i%3); s.B(c,px-.5,58,pz-.5,1,l,1,lambda *k: smo(MOSS,3)); s.flower(f'pf{q}{i}',c,(px,58+l,pz-.4),(34,0,0),((5,6,6,-16),(5,4,4,-40)),rp,GD,cs_=2,share='pf%d'%[id(PKS),id(CRM),id(VIO),id(SKY)].index(id(rp))); s.blade(f'pl{q}{i}',c,(px,62,pz),(-50,i*90,0),4,((6,0),(3,-20)),MOSS,ROUND,'leaf',True,share='pl')
# 에메랄드가 그려진 간판과 등불
sg=s.G('sign','b',(-30,99,-26)); [s.B(sg,-30+d-.5,95,-26.5,1,5,1,lambda *k: smo(GD,2)) for d in(-7,7)]; s.B(sg,-41,81,-27,22,15,2,lambda x,y,z,nx,ny,nz,i,j: smo(WD,1.4 if nz and (i in(0,21) or j in(0,14)) else 4.4-(j%5==0)*.8),.02)
for w,h,d in((4,10,0),(8,6,.3)): s.B(sg,-30-w/2,88.5-h/2,-29-d,w,h,2,lambda x,y,z,nx,ny,nz,i,j: lit(smo(EMR,2.4+(i-j)*.35+(j==0))))
lp=s.G('lamp','b',(32,99,-26)); s.B(lp,31.5,94,-26.5,1,6,1,lambda *k: smo(GD,2)); s.B(lp,28,93,-30,8,2,8,lambda x,y,z,nx,ny,nz,i,j: smo(GD,2+ny)); s.B(lp,29,84,-29,6,9,6,lambda x,y,z,nx,ny,nz,i,j: smo(GD,2) if i in(0,5) else lit((255,226,140) if 2<j<7 else (255,190,90))); s.B(lp,28,82,-30,8,2,8,lambda x,y,z,nx,ny,nz,i,j: smo(GD,3+ny))
s.clip('idle',4,12)
w=lambda k:(lambda t:sn(rad(90*t+k*40))) 
s.mv('sign',lambda t:(4*w(0)(t),0,0)); s.mv('lamp',lambda t:(-5*w(2)(t),0,3*w(4)(t)))
for i in range(8): s.mv(f'awf{i}',lambda t,i=i:(6*w(i*1.4)(t),0,0))
for q in(-1,1):
    for i in range(4): s.mv(f'pt{q}{i}',lambda t,i=i,q=q:(3*w(i*2+q)(t),0,3*w(i*2+q+2)(t)))
s.save(O)
