"""날개 돌진 뒤 남은 가시가 몇 초 뒤 크게 자라는 모습. 실행: python3 thorngrow.py <결과 폴더>
동작: warn(땅이 갈라지고 작은 가시가 떤다) → grow(솟아 휘감긴다) → idle(길을 막는다) → wither(시들어 무너진다)"""
import sys
from walkkit import *
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'
BK=ramp('0a0812 18121e 2a2030 40323f 4e3e4c 6c5a62'); TH=ramp('4c3440 7c5c60 b89488 e8d0ac fffae0'); PK=ramp('5c0830 a81458 f03884 ff80b4 ffd0e4'); RS=ramp('0c0614 201028 3c1c40 64305c 94507c c884a4')
def build():
    s=W('x',9); s.m.name='thorngrow'; s.G('gr','root',(0,0,0)); s.G('sm','root',(0,0,0)); th=[0]
    def bk(x,y,z,nx,ny,nz,i,j):
        g=abs(((x if nz else z)+y*.55+2*vn(y*.2,x*.2,z*.2))%4.4-2.2)
        if g<.45 and vn(y*.14,x*.2+3,z*.2)>.5: return lit(sh(PK,1.4+2*vn(y*.3,1),i,j))
        return sh(BK,.6+g*1.2+1.2*vn(x*.3,y*.3,z*.3),i,j)
    def thorn(par,at,rot,L,w=3):
        n=s.G(f't{th[0]}',par,at,rot); th[0]+=1; x,y,z=at; a=round(L*.45); b=round(L*.35); f=lambda k:(lambda x_,y_,z_,nx,ny,nz,i,j: sh(TH,k+1.8*(y_-y)/L*1.6-(nx<0)*.4,i,j))
        s.B(n,x-w/2,y-1,z-w/2,w,a+1,w,f(0),0,f'th{L}{w}a'); m=s.G(n+'k',n,(x,y+a,z),(16,0,0)); s.B(m,x-(w-1)/2,y+a-.5,z-(w-1)/2,w-1,b,w-1,f(.6),0,f'th{L}{w}b'); s.B(m,x-.5,y+a+b-1,z-.5,1,L-a-b+1,1,lambda *q: lit(PK[4 if q[7]==0 else 3]),0,f'th{L}{w}c')
    def crack(x,y,z,nx,ny,nz,i,j):
        d=math.hypot(x,z); a=math.atan2(x,z)
        if ny<1 or d>21: return None
        g=min(abs(((a+.22*sn(d*.6+k*2)-TAU/7*k+pi)%TAU)-pi)*d for k in range(7)); lim=1.2*(1-d/22)+.5
        return lit(sh(PK,3.4-d*.12,i,j)) if g<lim else BK[0] if g<lim+1 else None
    s.G('cr','gr',(0,0,0)); s.B('cr',-22,.15,-22,44,0+1,44,lambda *q: crack(*q),-.0) if 0 else s.B('cr',-22,-.7,-22,44,1,44,crack)
    for i in range(5): a=72*i+20; d=0 if i==0 else 5; thorn('sm',(-d*sn(rad(a)),-1,-d*cs(rad(a))),(-(4,28,24,32,26)[i],a,0),(26,18,20,16,19)[i],3)
    V=[]   # 큰 가시덩굴 다섯 줄기: 서로 감으며 솟아 끝이 바깥으로 갈고리처럼 휜다
    for v,(a,n,bend,w0) in enumerate(((10,8,(-6,10,-4,8,-14,-26,-34,-30),9),(82,7,(-30,22,16,-6,-24,-34,-36),8),(154,7,(-34,26,12,-10,-26,-30,-30),7),(226,7,(-28,18,18,-2,-28,-36,-30),8),(298,6,(-38,26,14,-16,-34,-36),7))):
        d=0 if v==0 else 7; x,z=-d*sn(rad(a)),-d*cs(rad(a)); par='b'; y=-3; seg=[]
        for j in range(n):
            w=max(2,round(w0*(1-j/n*.8))); l=13-j if v==0 else 11-j//2; m=s.G(f'v{v}_{j}',par,(x,y,z),(bend[j],a if j==0 else 24,0)); s.B(m,x-w/2,y-1,z-w/2,w,l+2,w,bk,.02*(j%2)); 
            if w>4: s.B(m,x-w/2+1,y-1,z-w/2-1,w-2,l+1,w+2,bk)
            for k in range(1+(j%2==0)): thorn(m,(x,y+3+k*l/2,z),(0,170*k+137*j,-(62+k*8)),max(9,19-j),3 if w>4 else 2)
            seg.append(m); par=m; y+=l
        thorn(par,(x,y-1,z),(0,0,0),12,2); V.append(seg)
        if v in(0,1,3): m=seg[-3]; s.flower(f'ro{v}',m,(x,y-14,z-3),(10,0,0),[(6,8,8,12),(6,6,6,34),(5,4,4,58)],RS,PK,cs_=2,share='ro')
    names=['cr','sm']+[q for S_ in V for q in S_]
    def pose(c,up):   # up(줄기, 마디, t): 0~1 자란 정도
        for v,seg in enumerate(V):
            for j,q in enumerate(seg):
                u=lambda t,v=v,j=j: up(v,j,t)
                s.mv(q,lambda t,u=u,v=v,j=j:(-(1-u(t))*30+2*sn(t*TAU/3+v-j*.6)*(j>1),(1-u(t))*60,1.6*sn(t*TAU/3+v*2-j*.5)*(j>1)),scale=(lambda t,u=u:(max(.01,min(1,u(t)*1.5)),max(.01,u(t)),max(.01,min(1,u(t)*1.5)))) if j==0 else (lambda t,u=u: max(.3,min(1.0,.3+.7*u(t)))))
    s.clip('warn',1,24); pose(0,lambda *a:.0); s.mv('cr',scale=lambda t:(max(.02,sm(0,.8,t)*(1+.05*sn(t*40))),1,max(.02,sm(0,.8,t)*(1+.05*sn(t*40))))); s.mv('sm',lambda t:(3*sn(t*47)*t,0,3*sn(t*53+1)*t))
    ov=lambda u:0 if u<=0 else 1 if u>=1 else 1-(1-u)**3*cs(u*6)
    s.clip('grow',1.2,30); pose(0,lambda v,j,t: ov((t-.05*v-.055*j)/.5)); s.mv('sm',scale=lambda t:max(.01,1-t*5)); s.mv('cr',scale=lambda t:(1+.25*sm(0,.3,t),1,1+.25*sm(0,.3,t)))
    s.clip('idle',3,14); pose(0,lambda *a:1); s.mv('sm',scale=lambda t:.01); s.mv('cr',scale=lambda t:(1.25,1,1.25))
    s.clip('wither',1.4,20)
    for v,seg in enumerate(V):
        for j,q in enumerate(seg): d=lambda t,v=v:sm(.04*v,.9+.04*v,t); s.mv(q,lambda t,d=d,j=j:(-d(t)*(34 if j==0 else 16),0,0),scale=(lambda t,d=d:(max(.01,1-.6*d(t)-.4*sm(1,1.4,t)),max(.01,1-.4*d(t)-.6*sm(1,1.4,t)),max(.01,1-.6*d(t)-.4*sm(1,1.4,t)))) if j==0 else None)
    s.mv('sm',scale=lambda t:.01); s.mv('cr',scale=lambda t:(max(.01,1.25*(1-sm(.6,1.4,t))),1,max(.01,1.25*(1-sm(.6,1.4,t))))); s.save(OUT)
build()
