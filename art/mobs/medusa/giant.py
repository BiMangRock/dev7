"""거대 뱀: 에메랄드의 머리 뱀들이 하나로 꼬인 모습. 실행: python3 giant.py <결과 폴더>
몸 마디 s0~s33과 머리는 저마다 뿌리 뼈라서, 화면(게임)에서 곡선을 따라 한 마디씩 놓는다. 마디의 앞은 -Z, 위는 +Y, 그리는 크기는 0.5배"""
import sys; OUT=sys.argv[1] if len(sys.argv)>1 else 'out'; sys.argv=sys.argv[:1]
from kit import *
SC=ramp('03140e 07281a 0c4029 15603e 2a885a 58b888 a8ecc4'); BE=ramp('5c7466 84a08c acc8ac d0e8c4 f0fcdc'); SV=ramp('505c64 808e98 b0bec6 dce6ec f8fcff'); PK=ramp('4c0c28 84183c bc3458 e06080 ff98a8'); FA=ramp('b0b494 dcdcc0 f8f8e4 ffffff'); EY=ramp('064c30 18c070 90ff90 f4ffb0')
fl=lambda rp,v: rp[int(clamp(0,len(rp)-1,round(v)))]
NSEG=34
def width(i): t=i/(NSEG-1); return 25+9*sm(0,.16,t)-27*sm(.38,1,t)
def scales(b=3.,big=6,band=0.):
    """겹친 마름모 비늘. 줄마다 반 칸씩 어긋나고, 등에는 밝은 무늬가 이어진다"""
    def p(x,y,z,nx,ny,nz,i,j):
        u=(y if nx else x)+60; v=z if not nz else y; r=math.floor(v/4); q=(u+(r%2)*big/2)%big; c=abs(q-big/2)/(big/2); t=(v/4)%1
        k=b+ny*.9-(ny<0)*1-(nz>0)*.5
        if c+(1-t)*.55>1.12: k-=1.7
        elif c<.4 and t<.45: k+=1.1
        if band: d=abs(x)/9+abs((z+band)%30-15)/15; k+=1.1 if .62<d<.95 and ny>0 else -.7 if d<=.62 and ny>0 else 0
        return fl(SC,k)
    return p
belly=lambda x,y,z,nx,ny,nz,i,j: fl(BE,2.6+(1 if int(z+60)%6==0 else 0)-(1.6 if int(z+60)%6==5 else 0)+(nx!=0)*-.6)
silver=lambda x,y,z,nx,ny,nz,i,j: fl(SV,2.4+ny*1.2+(nz<0)*.5+((i+j)%4==0)*.7)
horn=lambda x,y,z,nx,ny,nz,i,j: fl(FA,1.4+((i+j)%3==0)*.7+ny*.6)
s=K('giant',size=1024); B=s.B
for i in range(NSEG):
    g=s.G(f's{i}',None,(0,0,0)); w=max(6,round(width(i))); h=max(5,round(w*.8)); L=22 if w>12 else 18; e=.02*(i%3)
    B(g,-w/2,-h/2,-L/2,w,h,L,scales(3.1,6 if w>14 else 4,i*15%30+.01),e)
    if w>10:
        a=max(3,round(h*.56)); B(g,-w/2-2,-a/2+1,-L/2+1,w+4,a,L-2,scales(2.7),e); B(g,-w/2+3,h/2-1,-L/2+1,w-6,3,L-2,scales(3.7,6,i*15%30+.01),e)
        B(g,-w/2+3,-h/2-2,-L/2,w-6,4,L-1,belly,e)
        r=g+'r'; s.G(r,g,(0,h/2+1,4),(-24,0,0)); z=max(3,round(w*.2)); B(r,-z/2,h/2,-3,z,5,9,lambda x,y,z,nx,ny,nz,a,b: fl(SV,1.6+ny*1.3+(z<1)*1)); 
        for q in(-1,1): t=s.G(f'{g}f{q}',g,(q*(w/2),h/2-3,2),(-14,0,-q*34)); B(t,q*(w/2)-1.5,h/2-3,-3,3,5,8,lambda x,y,z,nx,ny,nz,a,b: fl(SC,4.6+ny*.9-(b%4==0)*1.3))
# 머리
H=s.G('head',None,(0,0,0)); sk=scales(3.3,5)
B(H,-17,-3,-14,34,17,26,sk); B(H,-14,12,-16,28,5,26,scales(4.1,6,.01)); B(H,-14,-2,-34,28,13,22,sk,-.02); B(H,-10.5,-2,-46,21,9,14,scales(3.7,5)); B(H,-9,6,-43,18,4,16,scales(4.2,5)); B(H,-20,-4,-8,40,13,16,scales(2.6,5))
for q in(-1,1):
    b=s.G(f'brow{q}',H,(q*13,12,-14),(-13,0,-q*14)); B(b,q*14-6,7.5,-30,12,5,24,silver); B(b,q*13-3,14,-10,6,4,12,silver,-.1)
    B(H,q*16-2.5,2,-24.6,5,8,11,lambda x,y,z,nx,ny,nz,i,j: lit(rgb('#c4d818' if y<5.5 else '#7cc010')) if nz<0 and abs(x*q-14.2)>.6 else SC[0],0); B(H,q*17-1.5,3,-25,3,5,10,lambda x,y,z,nx,ny,nz,i,j: lit(rgb('#c4d818' if y<5.5 else '#7cc010')) if nz<0 else rgb('#04140c') if abs(z+20)<.8 else lit(rgb('#c4d818' if y<5 else '#7cc010' if y<7 else '#2c6c10')) if abs(z+20)<4 else rgb('#0c4029'),.1)
    B(H,q*6-1.5,4,-46.6,3,3,2,lambda *a: SC[0])
    for k,(x,y,z,l,rx,ry) in enumerate(((11,14,6,22,-26,14),(17,7,8,18,-8,30),(17,-1,8,14,10,34))):
        c=s.G(f'horn{q}{k}',H,(q*x,y,z),(rx,q*ry,0)); B(c,q*x-3,y-3,z-2,6,6,round(l*.55),horn); B(c,q*x-2,y-2,z+l*.5,4,4,round(l*.4),horn); B(c,q*x-1,y-1,z+l*.86,2,2,round(l*.3),horn)
    B(H,q*8-2,-13,-43,4,12,5,horn); B(H,q*8-1,-18,-42,2,6,3,horn); 
    for k,z in enumerate((-35,-29,-23)): B(H,q*12-1,-7,z,2,6-k,3,horn)
for x in(-4,0,4): B(H,x-1,-5,-46,2,4,2,horn)
B(H,-12,-4,-42,24,2,44,lambda x,y,z,nx,ny,nz,i,j: fl(PK,2.4+(int(z)%5==0)*1-(abs(x)<1)*1.2)); B(H,-12,-8,0,24,10,8,lambda *a: PK[0])
J=s.G('jaw',H,(0,-4,6)); B(J,-15,-12,-14,30,8,22,scales(2.6,5)); B(J,-12,-11,-34,24,6,22,scales(3,5)); B(J,-9,-11,-43,18,5,11,scales(3.4,5)); B(J,-12,-14,-36,24,3,40,belly); B(J,-10.5,-6,-40,21,2,42,lambda x,y,z,nx,ny,nz,i,j: fl(PK,2.8-(int(z)%6==0)*1.1))
for q in(-1,1):
    B(J,q*7-1.5,-5,-41,3,8,4,horn)
    for k,z in enumerate((-33,-27,-21)): B(J,q*10-1,-5,z,2,5-k,3,horn)
T=s.G('tongue',J,(0,-4,-22)); B(T,-2,-4.5,-46,4,1,26,lambda x,y,z,nx,ny,nz,i,j: fl(PK,3.4+(j%5==0)*.8)); 
for q in(-1,1): f=s.G(f'fork{q}',T,(q*1,-4,-46),(0,q*18,0)); B(f,q*1-1,-4.5,-56,2,1,11,lambda *a: PK[3])
# 갈기: 꼬인 머리 뱀들이 목둘레에서 고개를 든다
for k in range(9):
    a=(k-4)*24; x,y=16*sn(rad(a)),4+13*cs(rad(a)); g=s.G(f'm{k}',H,(x,y,10),(38,0,-a)); p=g
    for j in range(4): 
        n=g if j==0 else s.G(f'm{k}_{j}',p,(x,y+7*j,10),(-15,0,0)); w=(5,5,4,4)[j]; B(n,x-w/2,y+7*j-1,10-w/2,w,9,w,lambda X,Y,Z,nx,ny,nz,i,j,x=x: fl(SC,3.2+(abs(X-x)<1)*1.2-(int(Y)%5==0)*1.3),.03*(j%2)); p=n
    t=s.G(f'm{k}_h',p,(x,y+28,10),(-52,0,0)); B(t,x-3.5,y+27,4,7,5,8,lambda X,Y,Z,nx,ny,nz,i,j: fl(SC,3.8+ny*1)); B(t,x-2.5,y+27,-1,5,3,6,lambda X,Y,Z,nx,ny,nz,i,j: fl(SC,4.2+ny*.8))
    for q in(-1,1): B(t,x+q*3-.5,y+29,5,1,2,3,lambda *a: lit(EY[2]),.12); B(t,x+q*1.5-.5,y+24,-.5,1,3,1,horn)
s.clip('idle',3,8); s.mv('tongue',lambda t:(6*sn(TAU*t),10*sn(TAU*2*t/3),0))
for k in range(9):
    for j in range(1,4): s.mv(f'm{k}_{j}',lambda t,k=k,j=j:(9*sn(TAU*t/1.5+k-j*.8),0,9*sn(TAU*t/3+k*2-j*.7)))
s.save(OUT)
