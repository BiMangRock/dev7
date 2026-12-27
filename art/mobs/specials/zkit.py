"""특수 좀비 새 도안 공용 도구. 저장소의 art/mobs/walkkit.py 위에 둥근 몸, 관절 있는 팔다리, 마디로 이어진 옷감을 더했다.
좌표: 위 +Y, 앞 -Z, 몸의 오른쪽 +X, 1 = 1/16블록."""
import sys,os,math
sys.path.insert(0,os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
from walkkit import *
OUT=os.environ.get('OUT','/tmp/specials')
os.makedirs(OUT,exist_ok=True)
deg=math.degrees
SKN=ramp('1c2a1a 2c4026 3f5a34 547542 6d9053 8fb06c')
def wob(k,T,t,ph=0): return sn(k*TAU*t/T+ph)
# ---- 재질: (x,y,z,nx,ny,nz,i,j) → 색
def cloth(rp,base=2.6,fold=.9,k=1.0,seed=0,dark=0):
    """세로 주름. dark는 아래로 갈수록 어두워지는 정도"""
    def p(x,y,z,nx,ny,nz,i,j):
        u=(x if nz else z if nx else x+z)*k; v=base+fold*sn(u*1.25+seed+1.6*vn(u*.3+seed,y*.12))+.7*(vn(x*.7+seed,y*.35,z*.7)-.5)+ny*.6-(ny<0)*.8
        return sh(rp,v-dark*max(0,(20-y)/20),i,j)
    return p
def hide(rp,base=2.6,v_=1.5,s=.45,seed=0):
    """가죽이나 살: 얼룩"""
    return lambda x,y,z,nx,ny,nz,i,j: sh(rp,base+v_*(vn(x*s+seed,y*s,z*s+seed)-.5)*2+ny*.7+(nz<0)*.25-(nz>0)*.2,i,j)
def metal(rp,base=2.6,rim=None,top=None,bot=None,seed=0):
    """판금. top, bot 높이에 rim색 테두리를 두른다"""
    def p(x,y,z,nx,ny,nz,i,j):
        if rim and not ny and ((bot is not None and y<bot+1) or (top is not None and y>top-1)): return sh(rim,2+.6*(int(x+z)%3==0)+(nz<0)*.3,i,j)
        return sh(rp,base+ny*1.1+(nz<0)*.3+1.0*sn((x if nz else z)*.55+y*.33+seed)*.7+.6*(vn(x*.9+seed,y*.9,z*.9)-.5),i,j)
    return p
def glow(rp,base=2.2): return lambda x,y,z,nx,ny,nz,i,j: lit(sh(rp,base+ny*.6+1.2*(vn(x*.8,y*.8,z*.8)-.5),i,j))
def flat(c): return lambda *q:c
def bone(rp=BONE,base=3,k=.6): return lambda x,y,z,nx,ny,nz,i,j: sh(rp,base+ny*.7+k*2*(vn(x*.8+3,y*.6,z*.8)-.5)-(nz>0)*.3,i,j)
def pict(base,rows,pal,cx,top,face=-1):
    """base 위에 그림을 얹는다. cx는 그림 가운데의 x, top은 맨 윗줄의 y"""
    w=len(rows[0])
    def p(x,y,z,nx,ny,nz,i,j):
        if nz==face:
            a=int(math.floor((cx-x if face<0 else x-cx)+w/2)); b=int(math.floor(top-y))
            if 0<=b<len(rows) and 0<=a<w and rows[b][a]!='.':
                k=rows[b][a]; return None if k=='_' else pal[k]
        return base(x,y,z,nx,ny,nz,i,j)
    return p
import boxkit
_view=boxkit.write_view
def soft_view(path,groups,cubes,anim,tex,glow):
    # 빛나는 칸은 바탕을 어둡게 해서, 빛이 더해져도 하얗게 날아가지 않고 제 색이 남는다
    T,G_=tex.load(),glow.load()
    for y in range(tex.height):
        for x in range(tex.width):
            if G_[x,y][3]: T[x,y]=tuple(int(c*.3) for c in T[x,y][:3])+(255,)
    _view(path,groups,cubes,anim,tex,glow)
boxkit.write_view=soft_view
add3=lambda a,b:tuple(p+q for p,q in zip(a,b)); sub3=lambda a,b:tuple(p-q for p,q in zip(a,b)); dot3=lambda a,b:sum(p*q for p,q in zip(a,b))
def nrm(a): l=math.sqrt(dot3(a,a)) or 1; return tuple(q/l for q in a)
def crs(a,b): return (a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0])
def mm(A,B): return [[sum(A[i][k]*B[k][j] for k in range(3)) for j in range(3)] for i in range(3)]
def tr(A): return [list(r) for r in zip(*A)]
def tmul(A,v): return tuple(sum(A[k][i]*v[k] for k in range(3)) for i in range(3))
def basis(n,u): return tr([n,u,crs(n,u)])
def euler(r):
    a,b,c=map(rad,r); X=[[1,0,0],[0,cs(a),-sn(a)],[0,sn(a),cs(a)]]; Y=[[cs(b),0,sn(b)],[0,1,0],[-sn(b),0,cs(b)]]; Z_=[[cs(c),-sn(c),0],[sn(c),cs(c),0],[0,0,1]]; return mm(Z_,mm(Y,X))
def toeul(M): return [round(deg(math.atan2(M[2][1],M[2][2])),2),round(deg(math.asin(clamp(-1,1,-M[2][0]))),2),round(deg(math.atan2(M[1][0],M[0][0])),2)]
class Z(W):
    def __init__(s,name,seed=5):
        s.m=Model('new_'+name,256,512,seed=seed); s.clips={}; s.k=0; s.piv={}; s.rings={}; s.legs=None
        s.G('root',None,(0,0,0))
    # ---- 모양
    def B(s,g,x,y,z,w,h,d,fn,infl=0,share=None):
        """소수 크기도 받는다. 그림 칸은 반올림하고 모자란 만큼 부풀린다(가장 작은 차이로)"""
        q=[max(1,int(k+.5)) if k>0 else 0 for k in(w,h,d)]; W.B(s,g,x+(w-q[0])/2,y+(h-q[1])/2,z+(d-q[2])/2,*q,fn,infl,share)
    def oct(s,g,cx,y,cz,w,h,d,fn,cut=1,infl=0,sh_=None):
        """모서리를 깎은 기둥: 상자 둘을 엇갈려 겹친다"""
        s.B(g,cx-w/2,y,cz-d/2+cut,w,h,d-2*cut,fn,infl,sh_ and sh_+'a'); s.B(g,cx-w/2+cut,y,cz-d/2,w-2*cut,h,d,fn,infl+.013,sh_ and sh_+'b')
    def lump(s,g,cx,y,cz,w,h,d,fn,cut=1,infl=0,sh_=None):
        """위아래까지 둥근 덩어리: 상자 셋"""
        s.B(g,cx-w/2,y+cut,cz-d/2+cut,w,h-2*cut,d-2*cut,fn,infl,sh_ and sh_+'a'); s.B(g,cx-w/2+cut,y+cut,cz-d/2,w-2*cut,h-2*cut,d,fn,infl+.013,sh_ and sh_+'b'); s.B(g,cx-w/2+cut,y,cz-d/2+cut,w-2*cut,h,d-2*cut,fn,infl+.026,sh_ and sh_+'c')
    def strip(s,n,parent,at,yaw,tilt,ws,segs,rp,base=2.6,th=1,rag=0,trim=None,mark=None,seed=0,side=None,roll=0,fold=.8,share=None,lining=None,up=False,point=False):
        """마디로 이어진 천. at에서 아래로 늘어지고 yaw 쪽이 겉이다. ws=(위 너비, 아래 너비), segs=[(길이, 굽음)]. mark(X,Y,겉인가)는 덧그림"""
        segs=[(max(1,int(q[0]+.5)),q[1]) for q in segs]; x,y,z=at; L=sum(q[0] for q in segs); par=parent; off=0; out=[]
        cut=[0 if not rag else int(rag*h3(c*3.7+seed,seed*1.3,c)**1.3+.4) for c in range(64)]
        for j,(l,bend) in enumerate(segs):
            nn=f'{n}_{j}'; w=max(1,round(lerp(ws[0],ws[1],(off+l/2)/L))); yy=y+off if up else y-off; s.G(nn,par,(x,yy,z),(tilt,yaw,roll) if j==0 else (bend,0,0)); o0=off; ex=1 if j and th else 0
            def fn(f,i,jj,w_,h_,o0=o0,w=w,ex=ex,l=l):
                row=o0+((h_-1-jj) if up else jj)-ex
                if f in('up','down'): row=o0 if (f=='up')!=up else o0+l-1
                if row<0 and f not in('north','south'): row=0
                X=(i if f!='south' else w_-1-i)-(w-1)/2 if f in('north','south','up','down') else (w-1)/2*(-1 if f=='east' else 1)
                c=int(X+32); dep=L-1-row
                if rag and dep<cut[c%64]: return None
                if point and abs(X)>(w/2+.1)*min(1,(dep+.8)/(L*(point if point is not True else .45))): return None
                out_=f=='north' or (f!='south' and True)
                if mark and f in('north','south'):
                    m_=mark(X,row,f=='north')
                    if m_ is not None: return m_
                if trim and dep-cut[c%64]<1+(rag==0)*0: return sh(trim,2.2+(f=='north')*.4+(c%3==0)*.5,i,jj)
                if side and abs(X)>w/2-1: return sh(side,2+(row%3==0)*.7,i,jj)
                if rag and dep==cut[c%64]: return sh(rp,base-1.6,i,jj)
                R_=lining if lining and f=='south' else rp
                return sh(R_,base+fold*sn(X*1.45+seed+.8*vn(row*.15,seed))+.6*(vn(X*.6+seed,row*.25)-.5)-.9*row/L+(f=='north')*.2-(f=='south')*.7-(f=='down')*1,i,jj)
            s.k+=1; s.m.C(f'c{s.k}',nn,(x-w/2,(yy-ex if up else yy-l),z-th/2),(w,l+ex,th),fn,-.012*j-(.0 if th else 0),share and f'{share}{j}'); par=nn; off+=l; out.append(nn)
        return out
    def ring(s,n,parent,y,rx,rz,cnt,ws,segs,rp,tilt=8,start=0,cz=0,skip=(),each=None,**kw):
        """몸을 둘러싼 치마: 천 여러 가닥"""
        L=[]
        for i in range(cnt):
            if i in skip: continue
            a=start+360/cnt*i; q=rad(a); k=dict(kw); k.update(each(i,a) if each else {})
            L.append((s.strip(f'{n}{i}',parent,(-rx*sn(q),y,cz-rz*cs(q)),a,tilt,k.pop('ws',ws),k.pop('segs',segs),k.pop('rp',rp),seed=k.pop('seed',i*2.3),**k),q))
        s.rings[n]=L; return L
    # ---- 뼈대
    def legs2(s,hipx,hip,knee,cz=0,ankle=1.6):
        s.leg=(hipx,hip,knee,ankle); 
        for q,n in((1,'right'),(-1,'left')): s.G(n+'_leg','root',(q*hipx,hip,cz)); s.G(n+'_shin',n+'_leg',(q*hipx,knee,cz)); s.G(n+'_foot',n+'_shin',(q*hipx,ankle,cz))
    def trunk(s,waist=12,chest=17.5,neck=24,shoulder=(6,22),elbow=6,lean=0,hunch=0,head=0,armz=0,wrist=5):
        """허리에서 도는 body, 그 위의 chest, 머리와 팔. 게임이 찾는 뼈 이름은 그대로 둔다"""
        s.G('body','root',(0,waist,0),(lean,0,0)); s.G('chest','body',(0,chest,0),(hunch,0,0)); s.G('head','chest',(0,neck,0),(head,0,0)); s.arm={}
        for q,n in((1,'right'),(-1,'left')):
            sx,sy=shoulder; s.G(n+'_arm','chest',(q*sx,sy,armz)); s.G(n+'_fore',n+'_arm',(q*sx,sy-elbow,armz)); s.G(n+'_hand',n+'_fore',(q*sx,sy-elbow-wrist,armz)); s.arm[n]=(q*sx,sy,elbow,wrist)
    def face(s,g,cx,y,z,eye,teeth=True,w=8,rp=SKN,dark=0):
        """입체 얼굴: 눈두덩, 광대, 코, 벌어지는 턱. (cx,y,z)는 머리 아랫면 가운데"""
        sk=lambda b:hide(rp,b-dark,1.2,.6)
        s.B(g,cx-w/2,y+2,z-4,w,6,8,sk(2.6)); s.B(g,cx-w/2+.5,y+1,z-3,w-1,1,6,flat(BONE[0]))
        def fr(x,y_,z_,nx,ny,nz,i,j):
            X=abs(x-cx); Y=y_-y
            if nz<0:
                if 1<X<3.2 and 3.8<Y<6: return lit(sh(eye,2.6 if X<2.1 and Y<5 else 1.7,i,j)) if Y<5 else BONE[0]
                if X<1 and Y<4 and Y>2.9: return BONE[0]
                if teeth and Y<3 and X<3: return sh(BONE,3+int(x+20)%2-(Y<2),i,j)
            return sk(2.8)(x,y_,z_,nx,ny,nz,i,j)
        s.B(g,cx-w/2+.5,y+2,z-4.5,w-1,5,1,fr); s.B(g,cx-w/2+.2,y+6,z-5,w-.4,1,2,sk(3.6))
        for q in(-1,1): s.B(g,cx+q*2.7-1,y+3,z-5,2,1,1,sk(4),0,'ck')
        s.G('jaw',g,(cx,y+2,z),(4,0,0)); s.B('jaw',cx-w/2+.6,y-.2,z-4.3,w-1.2,2,7,lambda x,y_,z_,nx,ny,nz,i,j: sh(BONE,3+int(x+20)%2,i,j) if nz<0 and y_>y+.8 and abs(x-cx)<2.6 and teeth else sk(2.4)(x,y_,z_,nx,ny,nz,i,j))
    def hand(s,n,fn,w=3.4,curl=30):
        """손바닥과 갈라진 손가락"""
        x,sy,e,r=s.arm[n]; y=sy-e-r; z=s.piv[n+'_hand'][2]; s.B(n+'_hand',x-w/2,y-2,z-w/2,w,2.4,w,fn); q=1 if x>0 else -1
        s.G(n+'_fing',n+'_hand',(x,y-2,z-w/2+.6),(curl,0,0)); s.B(n+'_fing',x-w/2,y-4,z-w/2,w,2,1,fn); s.G(n+'_thumb',n+'_hand',(x-q*w/2,y-1,z-.4),(0,0,q*-28 if False else q*14)); s.B(n+'_thumb',x-q*w/2-.5,y-3,z-.9,1,2,1,fn)
    # ---- 움직임
    def walklegs(s,T,stride,lift,duty=.56,drop=lambda t:.5,toe=1,wide=0,off=(0,.5),lifts=None):
        hx,hip,knee,ank=s.leg; l1,l2=hip-knee,knee-ank; s.thigh={}
        for (n,q),o,li in zip((('right',1),('left',-1)),off,lifts or (lift,lift)):
            g=lambda t,o=o,li=li: step(t/T+o,stride,li,duty)
            A=lambda t,g=g: ik(g(t)[0],hip-ank-drop(t)-g(t)[1],l1,l2,1)
            def ft(t,o=o,A=A):
                p=(t/T+o)%1; r=(16*(1-sm(0,.12,p))-30*sm(duty-.16,duty,p)) if p<duty else lerp(-30,16,sm(0,1,(p-duty)/(1-duty))); return -A(t)[1]+r*toe
            s.mv(n+'_leg',lambda t,A=A,q=q:(A(t)[0],0,q*wide)); s.mv(n+'_shin',lambda t,A=A:(A(t)[1]-A(t)[0],0,0)); s.mv(n+'_foot',lambda t,ft=ft,q=q:(ft(t),0,-q*wide)); s.thigh[n]=lambda t,A=A:A(t)[0]
    def stand(s,F=(0,0),drop=lambda t:.4,wide=0,lift=(0,0)):
        """두 발을 디딘 채 몸만 오르내린다. F는 발의 앞뒤 자리(오른발, 왼발), 함수도 된다"""
        hx,hip,knee,ank=s.leg; l1,l2=hip-knee,knee-ank; s.thigh={}
        for (n,q),f,li in zip((('right',1),('left',-1)),F,lift):
            f_=f if callable(f) else (lambda t,f=f:f); l_=li if callable(li) else (lambda t,li=li:li); A=lambda t,f_=f_,l_=l_: ik(f_(t),hip-ank-drop(t)-l_(t),l1,l2,1)
            s.mv(n+'_leg',lambda t,A=A,q=q:(A(t)[0],0,q*wide)); s.mv(n+'_shin',lambda t,A=A:(A(t)[1]-A(t)[0],0,0)); s.mv(n+'_foot',lambda t,A=A,q=q:(-A(t)[1],0,-q*wide)); s.thigh[n]=lambda t,A=A:A(t)[0]
    def sway(s,ring,T,amp=5,k=2,drag=0,push=.9,lag=.8,lift=0,spread=3):
        """치마: 다리가 밀면 벌어지고, 움직임에 끌려 뒤로 날리고, 아래 마디일수록 늦게 따라온다. drag, lift는 함수도 된다"""
        dr=drag if callable(drag) else (lambda t:drag); lf=lift if callable(lift) else (lambda t:lift); th=getattr(s,'thigh',None)
        for names,a in s.rings[ring]:
            def leg(t,a=a):
                if not th or not push: return 0
                f=0
                for n,q in(('right',1),('left',-1)):
                    near=.55+.45*max(-1,min(1,-sn(a)*q*1.4)); v=th[n](t); f=max(f,near*(v*cs(a) if True else 0))
                return max(0,f)*push
            for j,nn in enumerate(names):
                s.mv(nn,(lambda t,a=a,leg=leg,j=j: ((leg(t)-(dr(t)*cs(a) if cs(a)<0 else dr(t)*cs(a)*.35)+lf(t) if j==0 else -leg(t)*.42/(len(names)-1)-dr(t)*cs(a)*.4*(cs(a)<0)+lf(t)*.35)+amp*(.5+.35*j)*wob(k,T,t,-j*lag+a*spread),0,amp*.35*wob(k/2 if k%2==0 else k,T,t,-j*lag+a*2))))
    def flow(s,names,T,base=0,amp=6,k=2,ph=0,lag=.9,side=.4,grow=.35,first=1):
        """꼬리나 띠: 뒤로 흐르며 물결친다"""
        b_=base if callable(base) else (lambda t:base)
        for j,nn in enumerate(names): s.mv(nn,(lambda t,j=j: (b_(t)*(first if j==0 else 1/max(1,len(names)-1)*.4)+amp*(.6+grow*j)*wob(k,T,t,ph-j*lag),0,amp*side*wob(max(1,k-1),T,t,ph*1.7-j*lag))))
    def reach(s,n,P,pole=(0,-1,.3),D=None,body=None,chest=None):
        """손을 P에 두도록 어깨와 팔꿈치 각도를 거꾸로 푼다. P와 손의 방향 D(도, x y z)는 허리를 돌리기 전의 몸 기준이고, body와 chest는 그때의 몸 각도다"""
        x,sy,l1,l2=s.arm[n]; S=(x,sy,s.piv[n+'_arm'][2]); T=s.L; N=s.n; rest={g['name']:g['rot'] for g in s.m.groups}; keys=[[],[],[]]; pb,pc=s.piv['body'],s.piv['chest']; zero=lambda t:(0,0,0)
        for q in range(N+1):
            t=T*q/N; Rb=euler(add3(rest['body'],(body or zero)(t))); Rc=euler(add3(rest['chest'],(chest or zero)(t))); p=P(t) if callable(P) else P
            p=add3(tmul(Rb,sub3(p,pb)),pb); p=add3(tmul(Rc,sub3(p,pc)),pc); v=sub3(p,S); d=clamp(abs(l1-l2)+.3,l1+l2-.03,math.sqrt(dot3(v,v))); u1=nrm(v); b=pi-math.acos(clamp(-1,1,(l1*l1+l2*l2-d*d)/(2*l1*l2)))
            u0=nrm((0,-l1-l2*cs(b),-l2*sn(b))); po=tmul(Rc,tmul(Rb,pole(t) if callable(pole) else pole)); n1=nrm(crs(po,u1)); A=basis(n1,u1); B=basis((1,0,0),u0); R_=mm(A,tr(B)); keys[0].append([round(t,3)]+toeul(R_)); keys[1].append([round(t,3),round(deg(b),2),0,0])
            if D: F=mm(R_,euler((deg(b),0,0))); W_=mm(tr(Rc),mm(tr(Rb),euler(D(t) if callable(D) else D))); keys[2].append([round(t,3)]+toeul(mm(tr(F),W_)))
        for k,bn in zip(keys,('_arm','_fore','_hand')):
            if not k: continue
            for a,b_ in zip(k,k[1:]):
                for c in(1,3):
                    while b_[c]-a[c]>180: b_[c]-=360
                    while b_[c]-a[c]<-180: b_[c]+=360
            s.cur['tracks'].setdefault(n+bn,{})[R]=k
    def save(s):
        # 움직이지 않는 뼈의 값은 한 번만 적는다
        for c in s.clips.values():
            for t in c['tracks'].values():
                for ch,ks in t.items():
                    if all(k[1:]==ks[0][1:] for k in ks): t[ch]=ks[:1]
        s.m.anim=s.clips; s.m.save(OUT); print('  상자',len(s.m.cubes),'뼈',len(s.m.groups))
