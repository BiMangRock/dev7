"""메두사와 돌 부하 새 도안의 공용 도구. 저장소의 art/mobs/walkkit.py 위에서 돈다. 앞은 -Z, 게임에서는 0.5배로 그린다."""
import sys,os,math,random
sys.path.insert(0,os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
import numpy as np
from functools import lru_cache
from walkkit import *
def nrm(v): v=np.array(v,float); return v/(np.linalg.norm(v) or 1)
def euler(M): return dgr(math.atan2(M[2,1],M[2,2])),dgr(-math.asin(clamp(-1,1,M[2,0]))),dgr(math.atan2(M[1,0],M[0,0]))
def arc(a,b):
    """a를 b로 옮기는 가장 짧은 회전"""
    v=np.cross(a,b); c=float(np.dot(a,b)); K=np.array([[0,-v[2],v[1]],[v[2],0,-v[0]],[-v[1],v[0],0]]); return np.eye(3)+K+K@K/(1+c) if c>-.9995 else np.diag([1.,-1.,-1.])
def spline(P,n):
    """점들을 지나는 부드러운 곡선 위의 n+1개 점"""
    P=[np.array(p,float) for p in P]; P=[2*P[0]-P[1]]+P+[2*P[-1]-P[-2]]; m=len(P)-3; out=[]
    for i in range(n+1):
        u=i/n*m; k=min(m-1,int(u)); t=u-k; a,b,c,d=P[k:k+4]; out.append(.5*(2*b+(c-a)*t+(2*a-5*b+4*c-d)*t*t+(3*b-a-3*c+d)*t**3))
    return out
def along(pts,lens):
    """곡선을 마디 길이대로 자른 점"""
    out=[pts[0]]; k=0
    for L in lens:
        p=out[-1]
        while k<len(pts)-1 and np.linalg.norm(pts[k+1]-p)<L: k+=1
        if k>=len(pts)-1: out.append(p+nrm(pts[-1]-pts[-3])*L); continue
        a,b=pts[k],pts[k+1]; lo,hi=0,1
        for _ in range(12):
            q=(lo+hi)/2
            if np.linalg.norm(a+(b-a)*q-p)<L: lo=q
            else: hi=q
        out.append(a+(b-a)*hi)
    return out
def near(v,r): return v-360*round((v-r)/360)
class K(W):
    def __init__(s,name,seed=5,size=512):
        super().__init__(name,seed); s.m.name='new_'+name; from PIL import Image
        s.m.tex=Image.new('RGBA',(size,size)); s.m.glow=Image.new('RGBA',(size,size)); s.rot={}
    def G(s,n,p,at,rot=(0,0,0)):
        if hasattr(s,'rot'): s.rot[n]=tuple(rot)
        return super().G(n,p,at,rot)
    def track(s,b,ch,fn):
        t=s.cur['tracks'].setdefault(b,{}); t[ch]=[[round(s.L*q/s.n,3)]+[round(float(v),2) for v in fn(s.L*q/s.n)] for q in range(s.n+1)]
    def frames(s,names,fn):
        """fn(t)가 돌려주는 마디별 (x,y,z) 각도를 쉬는 각도와의 차이로 적는다"""
        prev=[s.rot[n] for n in names]; rows=[[] for _ in names]
        for q in range(s.n+1):
            t=s.L*q/s.n
            for k,a in enumerate(fn(t)):
                v=tuple(near(a[c],prev[k][c]) for c in range(3)); prev[k]=v; r=s.rot[names[k]]; rows[k].append([round(t,3)]+[round(v[c]-r[c],1) for c in range(3)])
        for n,r in zip(names,rows): s.cur['tracks'].setdefault(n,{})[R]=r
