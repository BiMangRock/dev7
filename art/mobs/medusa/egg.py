"""뱀 알: 가죽 같은 껍질에 초록 얼룩과 빛나는 핏줄. 윗부분 네 쪽(p0~p3)이 꽃잎처럼 벌어진다. 실행: python3 egg.py <결과 폴더>"""
import sys; OUT=sys.argv[1] if len(sys.argv)>1 else 'out'; sys.argv=sys.argv[:1]
from kit import *
SH=ramp('2c5844 4c8064 74a884 9ccca0 c8e8c0'); BL=ramp('0c4029 15603e 2a885a'); VN=ramp('1c9c68 50f0a8 d0ffe0'); fl=lambda rp,v: rp[int(clamp(0,len(rp)-1,round(v)))]
def shell(x,y,z,nx,ny,nz,i,j):
    a=math.atan2(x,-z); u=a*5; v=y; b=sn(u*1.1+sn(v*.35)*1.4)+sn(v*.42+u*.8+1.3); e=abs(((u+2.2*sn(v*.33)+20)%5.2)-2.6)
    if e<.42 and y<31: return lit(fl(VN,.4+(y<14)*.8))
    if b>1.15: return fl(BL,1+(b>1.6)*-1+(ny>0))
    return fl(SH,1.5+y/16+ny*.7-(nz>0)*.4+((int(x*3+y*5+z*7))%4==0)*.5-(.9 if .85<b<1.15 else 0))
inn=lambda x,y,z,nx,ny,nz,i,j: lit(fl(VN,((i*3+j*5)%4==0)+(y>10)))
s=K('egg',size=512); B=s.B; b=s.G('base',None,(0,0,0))
for y,h,w in((0,4,16),(4,5,22),(9,7,26)): B(b,-w/2,y,-w/2+4,w,h,w-8,shell); B(b,-w/2+4,y,-w/2,w-8,h,w,shell,.02)
c=s.G('core',b,(0,6,0)); B(c,-10,6,-8,20,11,16,inn); B(c,-8,6,-10,16,11,20,inn,.01)
for k,(q,r) in enumerate(((1,1),(1,-1),(-1,1),(-1,-1))):
    g=s.G(f'p{k}',b,(q*10,16,r*10))
    for y,h,w in((16,7,25),(23,5,20),(28,4,14),(32,3,8)):
        f=w/2; c=max(2,round(w*.16)); X=lambda a,l:a if q>0 else -a-l; Z=lambda a,l:a if r>0 else -a-l; W=math.ceil(f)
        B(g,X(0,W),y,Z(0,W-c),W,h,W-c,shell); B(g,X(0,W-c),y,Z(0,W),W-c,h,W,shell,.02)
s.clip('idle',1.2,10); s.mv('base',lambda t:(2.2*sn(TAU*t/1.2),0,2.6*sn(TAU*t/.6+1)))
def op(t): return sm(0,.35,t)*1.15-.15*sm(.35,.6,t)
s.clip('hatch',.8,24)
for k,(q,r) in enumerate(((1,1),(1,-1),(-1,1),(-1,-1))): s.mv(f'p{k}',lambda t,q=q,r=r:(r*72*op(t),0,-q*72*op(t)))
s.save(OUT)
