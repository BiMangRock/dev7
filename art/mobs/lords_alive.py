"""망자의 군주의 살아 움직이는 몸. lords.py를 그대로 쓰고, 따로 움직일 관절과 몇 가지 부품만 더한다.
실행: python3 lords_alive.py <결과 폴더>   (lords.py와 boxkit.py가 같은 폴더에 있어야 한다)
더한 것: 모든 머리의 턱(_jaw)과 눈꺼풀(_lid), 손가락(_g0~2), 팔꿈치(_f), 무릎과 발목,
         몸에서 뻗는 작은 팔(gr), 살을 밀고 나오는 얼굴(pf), 너덜거리는 천(rg), 끊어진 영혼 실(th)"""
import os,sys
HERE=os.path.dirname(os.path.abspath(__file__)); src=open(HERE+'/lords.py').read()
def sub(a,b,n=1):
    global src
    assert src.count(a)>=1,('못 찾음',a[:60]); src=src.replace(a,b) if n==0 else src.replace(a,b,n)
sub("three();spider();giant();king();rider()","")
sub("alive(m); m.save(OUT)","extra(m); alive(m); m.save(OUT)",0)
# 삼두 좀비의 다리: 통짜에서 허벅지, 정강이, 발로
sub("m.C(s+'_leg',b,(x-3.5,0,-3.5),(7,17,7),seam(leg(m,rp,4),(),(7,)))","knee(m,s,b,x,rp)")
sub("m.C(s+'_toe',b,(x-3.5,0,-6),(7,3,3),m.plain(SHOE,2.4,.2),share='toe')","")
# 왕좌 뒤의 팔: 팔꿈치가 굽는다
sub("m.C(g,g,(x-2,y-n+6,10),(4,n-6,4),limb(m,SHIRTS[i%4],5,8),share='fan%d%d'%(i%4,n)); hand(m,g+'_h',g,x,y-n+7,12)","fanarm(m,g,x,y,n,i)")
exec(compile(src,'lords.py','exec'))

EYES=[(1,-1),(1,-1),(-1,),(1,-1)]          # 눈꺼풀이 덮는 눈. 셋째 얼굴은 한쪽 눈뿐이다
OPEN=dict(enumerate(FACES)); OPEN[3]=["aaabbbaa","abbbbbba","bccbbccb","bkkcckkb","bywccwyb","ccdbbdcc","cckkkkcc","ccktukcc"]
def head(m,name,group,c,face=0,infl=0,jaw=False):
    x,y,z=c; full=m.on(skin(m,1.9),'north',OPEN[face],FP); inside=lambda f,X,Y,w,h: FLESH[2] if 2<X<w-3 and Y<h-2 else FLESH[0]
    top=lambda f,X,Y,w,h: (BONE[4] if X%2 and Y==0 else k) if f=='down' else full(f,X,Y,w,8 if f not in('up','down') else h)
    low=lambda f,X,Y,w,h: inside(f,X,Y,w,h) if f=='up' else full(f,X,Y+6,w,8) if f!='down' else full(f,X,Y,w,h)
    m.C(name,group,(x-4,y-2,z-4),(8,6,8),top,infl,share='headT%d'%face); j=name+'_jaw'; m.G(j,group,(x,y-1.5,z+2.5)); m.C(j,j,(x-4,y-4,z-4),(8,2,8),low,infl-.06 if infl else 0,share='headJ%d'%face)
    m.C(j+'t',j,(x-3,y-2,z-3.6),(6,1,1),lambda f,X,Y,w,h: BONE[4] if X%2==0 else k,infl*.5,share='headL'); m.C(name+'_teeth',group,(x-3,y-3,z-3.8),(6,1,1),lambda f,X,Y,w,h: BONE[4] if X%2 else k,infl*.5,share='headU')
    l=name+'_lid'; m.G(l,group,(x,y+1,z-4))
    for e in EYES[face]: m.C(f'{l}{e}',l,(x+e*2-1,y-1,z-4.12-infl),(2,2,1),lambda f,X,Y,w,h: SKIN[1 if Y==h-1 else 2],.04,share='lid')
def hand(m,name,group,x,y,z,s=1,c=5,sh=None):
    m.C(name,group,(x-c/2,y-3,z-c/2),(c,3,c),skin(m,2.8),share='palm')
    for i in(-1,0,1):
        g=f'{name}_g{i+1}'; X=x+i*(c/2-.6); m.G(g,group,(X,y-2.5,z-c/2+1.2)); m.C(g,g,(X-.5,y-6.2,z-c/2),(1,4,2),skin(m,3.2,.2),.12,share='finger')
def corpse(m,name,parent,p,rot,v=0,arms=((60,0,20),(30,0,-25)),hr=(-20,0,10),face=3):
    x,y,z=p; rp=SHIRTS[v]; m.G(name,parent,p,rot); m.C(name+'_body',name,(x-4,y,z-2),(8,11,4),shirt(m,rp,3,v),share='cb%d'%v)
    m.G(name+'_head',name,(x,y+11,z),hr); head(m,name+'_head',name+'_head',(x,y+15,z),face)
    for s,sg,r in(('r',1,arms[0]),('l',-1,arms[1])): bendarm(m,f'{name}_{s}',name,(x+sg*6,y+9,z),r,rp,v)
def bendarm(m,g,parent,p,r,rp,v,w=4):
    """소매, 팔꿈치, 살, 손가락"""
    x,y,z=p; m.G(g,parent,p,r); m.C(g,g,(x-w/2,y-5,z-w/2),(w,7,w),arm(m,rp,5),share='bu%d%d'%(v,w)); m.G(g+'_f',g,(x,y-4.5,z),(16,0,0)); m.C(g+'_f',g+'_f',(x-w/2+.5,y-10,z-w/2+.5),(w-1,6,w-1),skin(m,2.6),.15,share='bf%d'%w); hand(m,g+'_h',g+'_f',x,y-9.5,z,c=w-1)
def fanarm(m,g,x,y,n,i):
    a,b=(n-6)//2+1,(n-6)-(n-6)//2; L=arm(m,SHIRTS[i%4],5)
    m.C(g,g,(x-2,y+0-a,10),(4,a,4),L,share='fu%d%d'%(i%4,a)); q=g+'_f'; m.G(q,g,(x,y-a+.5,12)); m.C(q+'k',q,(x-2.5,y-a-1.5,9.5),(5,4,5),flesh(m,2.4),share='fk')
    m.C(q,q,(x-1.5,y-a-b,10.5),(3,b,3),lambda f,X,Y,w,h: BONE[3] if 2<Y<h-3 and X==1 else FLESH[2] if 2<Y<h-3 else cl(SKIN,2.6+m.n(.4)),.2,share='fl%d'%b); hand(m,g+'_h',q,x,y-n+7,12)
def knee(m,s,b,x,rp):
    P=seam(leg(m,rp,0),(),(5,)); m.C(s+'_leg',b,(x-3.5,8,-3.5),(7,10,7),P); q=s+'_shin'; m.G(q,b,(x,8.5,0)); m.C(q,q,(x-3,2,-3),(6,8,6),leg(m,rp,0),.15)
    m.C(q+'k',q,(x-2,6.5,-4),(4,4,2),flesh(m,2.4),share='kneecap'); f=s+'_foot'; m.G(f,q,(x,3,0)); m.C(f,f,(x-3.5,0,-3.5),(7,4,7),m.plain(SHOE,2.2,.2),share='fo'); m.C(f+'t',f,(x-3.5,0,-6.5),(7,3,4),m.plain(SHOE,2.6,.2),-.05,share='toe')
def neckhead(m,n,parent,p,rot,back,face,infl=.3):
    """늘어나도 틈이 벌어지지 않게 마디를 길게 한 목"""
    x,y,z=p; q=parent; bn=lambda f,X,Y,w,h: cl(BONE,3.6-(Y%4 in(1,3))*1.6+SH[f]*.4) if Y%2==0 or X in(1,2) else FLESH[2]
    for i in range(3): g=f'{n}_n{i}'; m.G(g,q,(x,y+i*2,z),rot if i==0 else (0,0,0)); q=g; m.C(g,g,(x-2,y+i*2-4,z-2),(4,7,4),bn,[.6,.3,0][i],share='neck')
    m.G(n,q,(x,y+6,z),back); head(m,n,n,(x,y+10,z-.5),face,infl); return (x,y+10,z-.5)
def push(m,n,parent,p,ry,face,rx=0):
    """살을 밀고 나오는 얼굴. p는 얼굴이 다 나왔을 때의 자리, 뼈의 +Z로 물러나면 숨는다"""
    m.G(n,parent,p,(rx,ry,0)); head(m,n,n,p,face); x,y,z=p; m.C(n+'_c',n,(x-4.5,y-4.5,z+1),(9,9,5),flesh(m,2.2),share='collar')
def rag(m,n,parent,p,w,rp,segs=3,ry=0):
    x,y,z=p; q=parent
    for j in range(segs):
        g=f'{n}_{j}'; m.G(g,q,(x,y-j*4,z),(0,ry,0) if j==0 else (0,0,0)); m.C(g,g,(x-w/2,y-j*4-4,z-.5),(w,4,1),m.cloth(rp,2.7-j*.3,rag=2 if j==segs-1 else 0,seed=j+3),-.1 if j%2 else 0,share=f'rag{w}{j}{rp[1]}'); q=g
def thread(m,n,parent,p,segs=4):
    x,y,z=p; q=parent
    for j in range(segs): g=f'{n}_{j}'; m.G(g,q,(x,y-j*3,z)); m.C(g,g,(x-.5,y-j*3-3,z-.5),(1,3,1),lambda f,X,Y,w,h: lit(SOUL[1+(Y+j)%2]),-.18,share='thr%d'%(j%2)); q=g
def grope(m,i,parent,p,r,v): bendarm(m,f'gr{i}',parent,p,r,SHIRTS[v],v,4)
def extra(m):
    n=m.name
    if n=='lord3':
        grope(m,0,'body',(8,25,4),(-50,0,46),2); grope(m,1,'body',(-7,21,-4),(64,0,-26),0); grope(m,2,'body',(-5,33,7),(-128,20,-10),1)
        push(m,'pf0','body',(-1,25,6.5),180,1); push(m,'pf1','body',(5.2,21,-6.4),-12,0)
        for i,(x,z,w,r,ry) in enumerate(((8,-5.8,4,BROWN,0),(-7,-5.8,5,WINE,0),(5,5.8,6,TEAL,0),(-5,5.8,5,BROWN,0))): rag(m,f'rg{i}','body',(x,16,z),w,r,3,ry)
        for i,p in enumerate(((13,18,-3),(-9.6,28,-4),(3,17,6.4))): thread(m,f'th{i}','right_fore' if i==0 else 'body',p)
    if n=='lord6':
        grope(m,0,'abdomen',(10,18,9),(20,0,104),0); grope(m,1,'abdomen',(-10,17,14),(10,0,-100),2); grope(m,2,'abdomen',(6,21,20),(-140,0,20),1); grope(m,3,'body',(6,12,-10),(56,0,24),2)
        push(m,'pf0','abdomen',(-11.4,15.5,8),90,0); push(m,'pf1','abdomen',(0,16,26),180,1); push(m,'pf2','abdomen',(11.4,15.5,16),-90,1)
        for i,(x,z,ry) in enumerate(((9.6,6,90),(-9.6,18,90),(5,21,0),(-6,-11.5,0))): rag(m,f'rg{i}','abdomen' if i<3 else 'body',(x,10,z),5,[WINE,BROWN,INDIGO,TEAL][i],2,ry)
        for i,p in enumerate(((3,9,12),(-5,9,18),(2,9,-10))): thread(m,f'th{i}','abdomen' if i<2 else 'body',p,3)
    if n=='lord9':
        grope(m,0,'chest',(5,45,0),(74,-14,0),0); grope(m,1,'chest',(-5,52,0),(88,16,0),2); grope(m,2,'chest',(8,50,2),(10,0,78),1); grope(m,3,'chest',(-8,46,3),(-60,0,-60),0); grope(m,4,'hips',(6,26,4),(-46,0,20),2)
        push(m,'pf0','chest',(-15.5,59,-5.6),12,1); push(m,'pf1','chest',(6,61,7),180,0)
        for i,(x,z,w) in enumerate(((5,-5.4,6),(-5,-5.4,5),(4,5.4,6),(-5,5.4,6))): rag(m,f'rg{i}','hips',(x,23,z),w,[INDIGO,BROWN,WINE,INDIGO][i],4)
        rag(m,'rg4','right_fore',(21,28,-3.4),4,WINE,3); rag(m,'rg5','left_fore',(-21,28,3.4),4,TEAL,3)
        for i,p in enumerate(((8,57,-6.5),(-3,41,-9),(2,39,5))): thread(m,f'th{i}','chest',p)
    if n=='lord12':
        grope(m,0,'body',(17,24,8),(16,0,96),1); grope(m,1,'body',(-17,23,4),(20,0,-98),2); grope(m,2,'body',(15,18,-15),(70,-30,0),0); grope(m,3,'body',(-15,19,-15),(66,30,0),1); grope(m,4,'body',(3,24,17),(-76,0,10),3); grope(m,5,'back',(6,36,14),(-70,0,20),2)
        push(m,'pf0','body',(18.4,21,11),-90,1); push(m,'pf1','body',(-18.4,21,12),90,0); push(m,'pf2','back',(-1,42,15.4),180,1); push(m,'pf3','body',(0,20.5,18.4),180,2)
        for i,(x,z,ry) in enumerate(((16,-13,0),(-16,-13,0),(17.4,-4,90),(-17.4,-5,90),(9,17.5,0),(-9,17.5,0))): rag(m,f'rg{i}','body',(x,17,z),6,[CLOTH,CLOTH,WINE,BROWN,INDIGO,TEAL][i],3,ry)
        for i,p in enumerate(((6,14,-16),(-7,14,-15),(12,26,-16),(-12,26,-16))): thread(m,f'th{i}','body',p)
def zombie(v):
    """합쳐지기 전과 떨어져 나온 뒤의 좀비"""
    m=Model(f'zom{v}',128,128,20+v); rp=SHIRTS[v]; m.G('root',None,Z); m.G('body','root',(0,12,0)); m.C('body','body',(-4,12,-2),(8,12,4),shirt(m,rp,2,v)); m.G('head','body',(0,24,0)); head(m,'head','head',(0,28,0),v%3)
    for s,sg in(('r',1),('l',-1)):
        bendarm(m,'arm_'+s,'body',(sg*6,22,0),Z,rp,v); g='leg_'+s; m.G(g,'root',(sg*2,12,0)); m.C(g,g,(sg*2-2,5,-2),(4,7,4),leg(m,[INDIGO,BROWN,INDIGO,TEAL][v],0),share='zl'); q=g+'_f'; m.G(q,g,(sg*2,6,0)); m.C(q,q,(sg*2-2,0,-2),(4,6,4),leg(m,[INDIGO,BROWN,INDIGO,TEAL][v],2),share='zs')
    m.save(OUT)
three();spider();giant();king()
for v in range(4): zombie(v)
# ---------- 합쳐지는 장면에만 나오는 것
def mound(name,R,H,k,seed):
    """시체 더미: 뒤엉킨 몸통, 얼굴, 팔다리. 아래부터 차례로 불어난다 (h0, h1, ...)"""
    import math; r=random.Random(seed); m=Model(name,256,512,seed); m.G('root',None,Z)
    for i in range(k):
        u=i/(k-1); a=i*2.4+r.random()*.5; q=R*(1-u)**.62*(.85+.25*r.random()); y=H*u*.92; g=f'h{i}'; x,z=q*math.sin(a),q*math.cos(a); v=i%4; yaw=math.degrees(a)+180+r.uniform(-25,25)
        m.G(g,'root',(x,y,z),(r.uniform(-55,-20)*(1-u*.7),yaw,r.uniform(-40,40))); W,h,D=[(12,13,9),(10,15,8),(14,10,10),(11,12,11)][i%4]
        m.C(g,g,(x-W/2,y-h*.6,z-D/2),(W,h,D),seam(shirt(m,SHIRTS[v],0,i) if i%3 else flesh(m,2.2),(W//2,)),r.uniform(0,.8),share=f'mo{v}{i%3==0}')
        if i%2==0: m.G(g+'_head',g,(x,y+h*.35,z-D/2),(r.uniform(-20,25),r.uniform(-30,30),r.uniform(-50,50))); head(m,g+'_head',g+'_head',(x,y+h*.35+3,z-D/2-1),i//2%4)
        else: bendarm(m,g+'_a',g,(x,y+h*.2,z-D/2),(r.uniform(70,130),r.uniform(-40,40),r.uniform(-30,30)),SHIRTS[v],v)
        s=1 if i%4<2 else -1; q=g+'_l'; m.G(q,g,(x+s*W/2,y,z),(r.uniform(-40,60),0,s*r.uniform(50,120))); m.C(q,q,(x+s*W/2-2,y-10,z-2),(4,12,4),leg(m,[INDIGO,BROWN][i%2],3),share='mol%d'%(i%2))
    m.G('core','root',(0,0,0))
    for i,(w,h,a) in enumerate(((1.1,.42,12),(.8,.6,50),(.5,.76,28))): m.G(f'core{i}','core',(0,0,0),(0,a,0)); m.C(f'core{i}',f'core{i}',(-R*w/2,0,-R*w/2),(round(R*w),round(H*h),round(R*w)),flesh(m,1.2))
    m.save(OUT)
def bonehand():
    """땅에서 솟아 좀비를 움켜쥐는 커다란 해골 손. 손바닥은 앞(-Z)을 본다"""
    m=Model('bonehand',128,64,31); m.G('root',None,Z); b=bone(m,3.3)
    for i in(-1,1): m.C(f'arm{i}','root',(i*2.6-1.5,-34,-1.5),(3,38,3),b,share='bha')
    m.C('wrist','root',(-5,2,-2.5),(10,4,5),seam(bone(m,2.8),(5,)),share='bhw'); m.G('palm','root',(0,5,0))
    for i in range(4): x=(i-1.5)*3.3; m.C(f'mc{i}','palm',(x-1,5,-1+(i in(0,3))*-.6),(2,8,2),b,.15,share='bhm'); finger(m,f'f{i}','palm',x,13,-0.4,[6,7,7,5][i],(i-1.5)*-7,b)
    m.G('thumb','palm',(6,6,-1),(0,0,-58)); finger(m,'t','thumb',6,6,-1,6,0,b); m.save(OUT)
def finger(m,n,parent,x,y,z,L,sp,b):
    q=parent
    for j,(l,w) in enumerate(((L,2),(L-1,2),(4,1))):
        g=f'{n}_{j}'; m.G(g,q,(x,y,z),(0,0,sp) if j==0 else Z); q=g; m.C(g,g,(x-w/2,y,z-w/2),(w,l,w),b if j<2 else bone(m,4),0,share=f'bhf{l}{w}')
        if j<2: m.C(g+'k',g,(x-1.5,y-1,z-1.5),(3,2,3),bone(m,3.7),-.1,share='bhk')
        y+=l
mound('mound_s',15,22,11,41); mound('mound_l',27,40,22,42); bonehand()

# ---- 살이 벗겨진 뼈와 말라붙은 더미의 그림 ----
import numpy as np
from PIL import Image
def recolor(name,suffix,paint):
    a=np.asarray(Image.open(f'{OUT}/{name}.png').convert('RGBA')).astype(np.float32)/255; lum=a[...,:3]@np.array([.3,.55,.15],np.float32)
    rgb=paint(lum[...,None]); Image.fromarray((np.concatenate([np.clip(rgb,0,1),a[...,3:]],-1)*255+.5).astype(np.uint8)).save(f'{OUT}/{name}_{suffix}.png')
def blend(lo,hi,k): return np.array(lo,np.float32)*(1-k)+np.array(hi,np.float32)*k
def bone(l): k=np.clip((l-.04)/.46,0,1); return blend((.42,.37,.31),(1,.97,.88),k*k*(3-2*k))
for name in 'lord3 lord6 lord9 lord12 zom0 zom1 zom2 zom3'.split(): recolor(name,'bone',bone)
for name in('mound_s','mound_l'): recolor(name,'dry',lambda l: blend((.2,.19,.18),(.78,.74,.66),l))
