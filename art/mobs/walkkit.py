"""걷는 식물 공용 도구. 칠을 상자 면이 아니라 3차원 자리로 정해서, 여러 상자를 겹친 둥근 몸에도 무늬가 이어진다.
움직임은 촘촘한 함수로 만들고(직선 보간), 다리는 발이 땅에서 미끄러지지 않게 관절 각도를 거꾸로 푼다."""
import math,random,os
from boxkit import *
sn,cs,pi=math.sin,math.cos,math.pi; TAU=2*pi; rad=math.radians; dgr=math.degrees
R='rotation';P='position';S='scale'
clamp=lambda a,b,v:max(a,min(b,v)); lerp=lambda a,b,t:a+(b-a)*t
sm=lambda a,b,t:(lambda q:q*q*(3-2*q))(clamp(0,1,(t-a)/(b-a)))
def h3(x,y,z): v=sn(x*127.1+y*311.7+z*74.7)*43758.5453; return v-math.floor(v)
def vn(x,y,z=0):
    """부드러운 잡음 0~1"""
    X,Y,Z=map(math.floor,(x,y,z)); a,b,c=(q*q*(3-2*q) for q in(x-X,y-Y,z-Z)); return sum(h3(X+i,Y+j,Z+k)*(a if i else 1-a)*(b if j else 1-b)*(c if k else 1-c) for i in(0,1) for j in(0,1) for k in(0,1))
BAY=((-.18,.18),(.3,-.3))
def sh(rp,v,i=0,j=0): return rp[int(clamp(0,len(rp)-1,math.floor(v+.5+BAY[j%2][i%2]*.9)))]
def bright(c,k): return tuple(int(clamp(0,255,q*k)) for q in c[:3])+c[3:]
ROUND=lambda t: min(1,.36+.8*sm(0,.5,t))*math.sqrt(max(0,1-max(0,(t-.6)/.4)**2.3))
POINT=lambda t: min(1,.45+.75*sm(0,.38,t))*(1-max(0,(t-.4)/.6)**1.6)
TEAR=lambda t: min(1,.25+.95*sm(0,.62,t))*math.sqrt(max(0,1-max(0,(t-.72)/.28)**2))
HEART=lambda t: ROUND(t)
class W:
    def __init__(s,name,seed=5):
        s.m=Model('walker_'+name,512,512,seed=seed); s.clips={}; s.k=0; s.piv={}; s.G('root',None,(0,0,0)); s.G('b','root',(0,0,0))
    def G(s,n,p,at,rot=(0,0,0)): s.piv[n]=at; s.m.G(n,p,at,rot); return n
    def B(s,g,x,y,z,w,h,d,fn,infl=0,share=None):
        """fn(x,y,z,nx,ny,nz,i,j) → 색. 자리는 모델 좌표"""
        def p(f,i,j,W_,H_):
            if f=='north': q=(x+w-i-.5,y+h-j-.5,z,0,0,-1)
            elif f=='south': q=(x+i+.5,y+h-j-.5,z+d,0,0,1)
            elif f=='east': q=(x+w,y+h-j-.5,z+d-i-.5,1,0,0)
            elif f=='west': q=(x,y+h-j-.5,z+i+.5,-1,0,0)
            else: q=(x+w-i-.5,y+(h if f=='up' else 0),z+d-j-.5,0,1 if f=='up' else -1,0)
            return fn(*q,i,j)
        s.k+=1; s.m.C(f'c{s.k}',g,(x,y,z),(w,h,d),p,infl,share)
    def ball(s,g,c,r,fn,ry=None,rz=None,infl=0):
        """상자 넷을 겹친 둥근 덩어리"""
        ry=ry or r; rz=rz or r; e=lambda v:max(1,round(v))
        for a,b,q in((.72,.72,1),(.72,1,.72),(1,.72,.72),(.88,.88,.88)): w,h,d=(2*e(r*a),2*e(ry*b),2*e(rz*q)); s.B(g,c[0]-w/2,c[1]-h/2,c[2]-d/2,w,h,d,fn,infl)
    def blade(s,n,parent,at,rot,W_,segs,rp,shape=POINT,style='leaf',up=True,lo=1,hi=4.5,infl=.05,share=None,tip=None):
        """마디가 이어진 잎이나 꽃잎. segs=[(길이, 더 굽는 각도[, 옆 각도])]"""
        x,y,z=at; L=sum(q[0] for q in segs); off=0; par=parent; names=[]
        for j,q in enumerate(segs):
            l=q[0]; nn=n if j==0 else f'{n}_{j}'; yy=y+off if up else y-off; s.G(nn,par,(x,yy,z),rot if j==0 else (q[1],0,q[2] if len(q)>2 else 0)); o0=off
            def fn(f,i,jj,w,h,o0=o0):
                y2=(h-1-jj) if up else jj; t=(o0+y2+.5)/L; X=(i+.5-w/2)*(1 if f=='north' else -1); d=abs(X); hw=shape(t)*W_/2
                if style=='torn': hw-=1.3*((y2*5+(X>0)*3)%7<3)+1.2*((y2//2*3+(X>0))%5<1)*(t>.3)
                if d>hw: return None
                e=hw-d; v=lo+(hi-lo)*sm(-.1,.95,t)
                if style in('leaf','torn'):
                    if d<.7 and W_>3: v=hi+.6
                    else: v+=(.45 if X<0 else -.35)-(1.1 if int(d*.9+o0+y2)%4==0 else 0)-(.8 if e<1 else 0)
                else:
                    k=math.cos(X/max(1,hw)*pi*1.5); v+=.35*k-(.9*(1-t) if int(abs(X)+.5)%3==0 else 0)
                    if e<1: v=hi-1.1+.8*t
                    elif e<2 and t>.5: v+=.5
                if f=='south': v-=.6
                c=sh(tip if tip and t>.8 else rp,v,i,jj)
                return lit(c) if style=='glow' and v>hi-1.2 else c
            s.k+=1; s.m.C(f'c{s.k}',nn,(x-W_/2,yy if up else yy-l,z),(W_,l,0),fn,infl-j*.015,share and f'{share}{j}'); par=nn; off+=l; names.append(nn)
        return names
    def flower(s,n,parent,at,rot,rings,rp,core,shape=ROUND,style='petal',cs_=2,share='fl'):
        """겹꽃. rings=[(장수, 너비, 길이, 젖힌 각도)]. 앞(-Z)을 본다"""
        s.G(n,parent,at,rot); x,y,z=at; out=[]
        for k,(q,w_,l,t) in enumerate(rings):
            for i in range(q):
                a=s.G(f'{n}z{k}_{i}',n,(x,y,z-k*.5),(0,0,360/q*i+k*180/q)); out.append(s.blade(f'{n}p{k}_{i}',a,(x,y+cs_*.35,z-k*.5),(t,0,0),w_,[(l,0)] if l<9 else [(l-l//2,0),(l//2,-12)],rp,shape,style,True,.3+k*.5,4.6,.04,f'{share}{k}'))
        if core: s.B(n,x-cs_/2,y-cs_/2,z-cs_*.8,cs_,cs_,cs_,lambda *q:lit(sh(core,2.4+(q[6]+q[7])%2,0,0)),0,share+'c')
        return out
    def chain(s,n,parent,at,segs,w_,fn,rot0=(0,0,0),down=True,d=None):
        """매달린 끈이나 덩굴. segs=[(길이, rx, rz)]"""
        x,y,z=at; par=parent; out=[]
        for j,(l,rx,rz) in enumerate(segs):
            nn=f'{n}{j}'; s.G(nn,par,(x,y,z),(rx+(rot0[0] if j==0 else 0),rot0[1] if j==0 else 0,rz+(rot0[2] if j==0 else 0))); ww=w_[j] if isinstance(w_,(list,tuple)) else w_; dd=ww if d is None else d
            s.B(nn,x-ww/2,y-l if down else y,z-dd/2,ww,l+(0 if dd==0 else 1),dd,fn,.02*(j%2)); par=nn; y+=-l if down else l; out.append(nn)
        return out
    # --- 움직임
    def clip(s,name,L,fps=16): s.cur=dict(length=L,linear=True,tracks={}); s.clips[name]=s.cur; s.L=L; s.n=max(8,round(L*fps))
    def mv(s,b,rot=None,pos=None,scale=None):
        t=s.cur['tracks'].setdefault(b,{})
        for ch,fn in((R,rot),(P,pos),(S,scale)):
            if fn is None: continue
            t[ch]=[[round(s.L*q/s.n,3)]+[round(v,2) for v in (lambda r:r if isinstance(r,tuple) else (r,)*3)(fn(s.L*q/s.n))] for q in range(s.n+1)]
    def save(s,out):
        s.m.anim=s.clips; s.m.save(out)
def ez(*ks):
    """(시각, 값...)을 부드럽게 잇는 함수"""
    def f(t):
        for a,b in zip(ks,ks[1:]):
            if t<=b[0]: q=sm(a[0],b[0],t); return tuple(lerp(u,v,q) for u,v in zip(a[1:],b[1:]))
        return tuple(ks[-1][1:])
    return f
def ik(F,D,l1,l2,k=1):
    """엉덩이에서 앞으로 F, 아래로 D만큼 떨어진 발. k=1은 무릎이 앞, -1은 뒤. (첫 마디, 둘째 마디) 세운 각도"""
    d=clamp(abs(l1-l2)+.2,l1+l2-.05,math.hypot(F,D)); ph=math.atan2(F,D); a=math.acos(clamp(-1,1,(l1*l1+d*d-l2*l2)/(2*l1*d))); g=math.acos(clamp(-1,1,(l1*l1+l2*l2-d*d)/(2*l1*l2))); t1=ph+a*k; return dgr(t1),dgr(t1-k*(pi-g))
def step(p,stride,lift,duty=.6):
    """걸음 한 바퀴에서 발의 앞뒤 자리와 높이"""
    p%=1
    if p<duty: return stride*(.5-p/duty),0
    q=(p-duty)/(1-duty); return stride*(-.5+q*q*(3-2*q)),lift*sn(pi*q)
