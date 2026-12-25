"""메두사 좀비와 작은 뱀. 실행: python3 medusa.py <결과 폴더>
머리의 뱀 9마리는 h0~h8 묶음이다. 체력이 줄면 3, 6, 9마리가 차례로 깨어난다 (snakes_3, snakes_6, snakes_9 동작)."""
import sys,os,math
from boxkit import *
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'; os.makedirs(OUT,exist_ok=True); R='rotation';P='position';S='scale'
SN=ramp('0c1f14 17402a 256b38 4a9c3c 8fd050 d2f08a'); BE=ramp('6b5a2e a08a48 cdb96e ece0a4 fbf6d2'); GD=ramp('4a2a08 94601a dc9c2a ffd866 fff6c4'); PU=ramp('170b26 2c1546 482468 6b3a90 9560bc c89ae0'); EY=ramp('2c6b1a 7bd63a c8ff5a fbffd8')
SK=ramp('1c3a2c 2f5a42 4c8260 74a97e a2cda0 cfe9c4'); K=rgb('#0a1410')
def keys(*k): return [list(x) for x in k]
def scales(m,b,belly=None):
    """어긋난 비늘과 등의 마름모 무늬. belly를 주면 앞면은 가로 줄 배"""
    def p(f,x,y,w,h):
        if belly and f==belly: return cl(BE,2.6-(y%2)*1.1-(x in(0,w-1))*.8+m.n(.15)*.4)
        d=(abs((x%6)-2.5)+abs((y%6)-2.5))
        i=b+SH[f]*.6+(.9 if (x+(y//2)%2*1)%2==0 and y%2==0 else -.3)
        if f in('up','south','east','west') and w>3 and 1.9<d<3.1: i-=1.5
        return cl(SN,i+m.n(.1)*.5)
    return p
def snake_head(f,x,y,w,h):
    if f=='down': return BE[3]
    if f=='north': return K if y==h-1 and x==w//2 else cl(SN,3.4-(y==h-1)*.8)
    if f=='up': return cl(SN,4.2 if (x+y)%2 else 3) 
    return cl(BE,2.4) if y==h-1 else cl(SN,3.6)
eyec=lambda f,x,y,w,h: lit(rgb('#ffe23d')) if f!='south' else None

# 머리 뱀: 자리, 깨어난 각도(1, 2, 3마디), 잠든 각도. 앞 = -Z, x각도 +는 뒤로, z각도 +는 왼쪽으로 기운다
HAIR=[((0,31.5,-2.5),[(14,0,0),(-34,0,0),(-62,0,0)],None),
 ((3,31.5,-2),[(18,0,-30),(-30,0,16),(-62,-14,0)],None),((-3,31.5,-2),[(18,0,30),(-30,0,-16),(-62,14,0)],None),
 ((4,31,1),[(26,0,-62),(-30,0,34),(-66,-24,0)],[(16,0,-104),(-6,0,-56),(-8,0,-14)]),((-4,31,1),[(26,0,62),(-30,0,-34),(-66,24,0)],[(16,0,104),(-6,0,56),(-8,0,14)]),((0,32,2.5),[(34,0,0),(-40,0,0),(-66,0,0)],[(112,0,8),(46,0,0),(12,0,0)]),
 ((4,28.5,2),[(20,0,-94),(-34,0,44),(-60,-30,0)],[(34,0,-122),(0,0,-46),(-10,0,-8)]),((-4,28.5,2),[(20,0,94),(-34,0,-44),(-60,30,0)],[(34,0,122),(0,0,46),(-10,0,8)]),((0,29,4),[(62,0,0),(-52,0,0),(-74,0,0)],[(142,0,-10),(30,0,0),(4,0,0)])]
def hair(m):
    a=scales(m,2.8)
    for i,(o,w,_) in enumerate(HAIR):
        x,y,z=o; n='h%d'%i; sc=1
        m.G(n,'head',o,w[0]); m.C(n+'_a',n,(x-1.5,y-1,z-1.5),(3,6,3),a,.05,share='ha'); m.G(n+'_2',n,(x,y+4.6,z),w[1]); m.C(n+'_b',n+'_2',(x-1,y+4,z-1),(2,5,2),a,.3,share='hb')
        m.G(n+'_3',n+'_2',(x,y+8.6,z),w[2]); m.C(n+'_c',n+'_3',(x-1,y+8,z-1),(2,4,2),a,.12,share='hc')
        # 머리는 마디 끝에서 위(진행 방향)를 본다
        m.C(n+'_head',n+'_3',(x-1.5,y+11.4,z-1),(3,4,2),lambda f,x,y,w,h: (K if y==0 and x==1 else cl(BE,3.4-(y%2)*1.2-(x!=1)*.5)) if f=='north' else K if f=='up' and x==1 else cl(SN,4.4 if (x+y)%2 else 3.2) if f!='down' else SN[2],.2,share='hh')
        m.G(n+'_eye',n+'_3',(x,y+13.5,z)); 
        for s in(-1,1): m.C(n+'_eye%d'%(s+1),n+'_eye',(x+s*1.5-.5,y+13,z-.2),(1,1,1),eyec,.12,share='he')
        m.C(n+'_tongue',n+'_eye',(x-.5,y+15.4,z-.4),(1,2,1),lambda f,x,y,w,h: rgb('#e8384f') if f in('north','south') else None,-.1,share='ht')
def snakes(n,L=2.4,amp=1,mode=None):
    """n마리는 깨어 흔들리고 나머지는 늘어져 숨만 쉰다. mode: rise=모두 치켜들기, strike=앞으로 내뻗기"""
    tr={}
    for i,(o,w,sl) in enumerate(HAIR):
        N='h%d'%i; f=i*1.3; aw=i<n
        for j,b in enumerate((N,N+'_2',N+'_3')):
            ks=[]
            for q in range(9):
                t=q*L/8; u=2*math.pi*q/8
                if aw: v=[4*amp*math.sin(u+f+j),0,(7+3*j)*amp*math.sin(u+f+j*1.1)]
                else: v=[sl[j][c]-w[j][c]+(1.5*math.sin(u+f) if c==0 else 0) for c in range(3)]
                ks.append([round(t,3)]+[round(c,2) for c in v])
            tr[b]={R:ks}
        tr[N+'_eye']={S:keys((0,1,1,1),(L,1,1,1)) if aw else keys((0,.01,.01,.01),(L,.01,.01,.01))}
    return tr
def raised(t0,t1,t2,mode='rise'):
    """모든 뱀이 고개를 든다: t0에 다 들고, t1까지 버티고, t2에 돌아온다"""
    tr={}
    for i,(o,w,sl) in enumerate(HAIR):
        N='h%d'%i; s=1 if o[0]>0 else -1 if o[0]<0 else 0; T=[(-10-6*(i//3),0,-s*(16+13*(i//3))),(-20,0,0),(-58,0,0)] if mode=='rise' else [(-82+4*(i//3),0,-s*(10+12*(i//3))),(-14,0,0),(-10,0,0)]
        for j,b in enumerate((N,N+'_2',N+'_3')):
            d=[T[j][c]-w[j][c] for c in range(3)]; ks=[[0,0,0,0],[t0,*d]]; t=t0
            while t+.12<t1: t=round(t+.12,3); z=2.5*math.sin(t*40+i); ks.append([t,d[0]+z,d[1],d[2]+z])
            tr[b]={R:ks+[[t1,*d],[t2,0,0,0]]}
        tr[N+'_eye']={S:keys((0,1,1,1),(t0,1.5,1.5,1.5),(t1,1.5,1.5,1.5),(t2,1,1,1))}
    return tr
TAIL=[((0,6,1),(0,0,0)),((0,3,6),(0,24,0)),((0,2.5,14),(0,40,0)),((0,2,22),(0,48,0)),((0,1.5,29),(0,50,0)),((0,1,36),(0,46,0))]
def tailwave(L,amp,n=1,base=0):
    return {'tail%d'%j:{R:[[round(q*L/8,3),0,round(amp*(.5+.16*j)*math.sin(2*math.pi*n*q/8-j*1.05),2)+base*(TAIL[j][1][1]) if j else 0,0] for q in range(9)]} for j in range(6)}
def medusa():
    m=Model('medusa',128,128,seed=4); sc=scales(m,2.8); gl=lambda r,b=2:(lambda f,x,y,w,h: lit(cl(r,b+(x+y)%2*.7)))
    m.G('root',None,(0,0,0)); m.G('body','root',(0,12,0),(-3,0,0)); m.G('head','body',(0,24,0),(3,0,0)); m.G('right_arm','body',(6,22,0),(52,-10,-6)); m.G('left_arm','body',(-6,22,0),(34,10,8))
    skin=m.plain(SK,2.8,.35); face=["scccccsc","ccsccccc","dddccddd","cedccdec","cyvccvyc","ccccccsc","ccdkkdcc","sccddccs"]
    m.C('head','head',(-4,24,-4),(8,8,8),m.on(skin,'north',face,dict(s=SN[3],c=SK[3],d=SK[1],e=K,y=lit(EY[2]),v=lit(EY[3]),k=rgb('#5a1230'))))
    # 이마의 금 머리띠와 보석, 볼의 비늘
    m.C('diadem','head',(-4,29.6,-4),(8,2,8),m.plate(GD,2.4,rivet=False),.55); m.C('diadem_gem','head',(-1,29.6,-5.4),(2,2,1),m.gem(ramp('2c6b1a 7bd63a c8ff5a fbffd8')),.15)
    for s in(-1,1): m.C('ear%d'%(s+1),'head',(s*4.7-.5,24.5,-1),(1,3,1),m.gem(GD),.05,share='ear')
    hair(m)
    # 몸통: 보랏빛 옷, 금 목장식, 뱀 허리띠
    m.C('torso','body',(-4,12,-2),(8,12,4),m.cloth(PU,2.8,fold=.9),.1); col=["gggggggg","gdgddgdg",".gdggdg.","..gyyg..","...gg..."]
    m.C('collar','body',(-4,18,-2),(8,6,4),m.on(lambda f,x,y,w,h: cl(GD,2.4+(x%2)*.8) if y<1 or f=='up' else None,'north',col,dict(g=GD[2],d=GD[1],y=lit(EY[2]))),.5)
    m.C('belt','body',(-4,11,-2),(8,2,4),m.plate(GD,2.2,rivet=False),.7); m.C('belt_eye','body',(-1.5,10.8,-3.6),(3,3,1),m.on(m.plain(GD,2.6,.1),'north',["ggg","yky","ggg"],dict(g=GD[3],y=lit(EY[2]),k=K)),.1)
    for k,z,r in(('sash_front',-3,(7,0,0)),('sash_back',2.4,(-14,0,0))): m.G(k,'body',(0,12,z+.5),r); m.C(k,k,(-3,3,z),(6,9,1),m.cloth(PU,3.2,rag=2,trim=GD,seed=3 if z<0 else 6))
    for s,q in(('right',1),('left',-1)):
        x=4 if q==1 else -8; m.C(s+'_arm',s+'_arm',(x,12,-2),(4,12,4),lambda f,X,y,w,h: cl(SN,2.6+(X+y)%2*.8) if y>7+(X%2) else skin(f,X,y,w,h),share='arm')
        m.C(s+'_shoulder',s+'_arm',(x,20,-2),(4,4,4),m.cloth(PU,3,rag=2,trim=GD,seed=2),.45,share='sho')
        for i,y in enumerate((18,16.8,15.6)): m.C(f'{s}_coil{i}',s+'_arm',(x,y,-2),(4,1,4),m.plain(GD,2.8 if i%2 else 2.2,.2),.35,share='coil')   # 팔을 감은 금 뱀
        for i in range(3): m.C(f'{s}_claw{i}',s+'_arm',(x+.2+i*1.3,10.6,-2),(1,2,1),m.plain(BONE,3.4,.1),-.05,share='claw')
    # 꼬리: 허리 아래는 뱀
    m.G('tail0','root',(0,12,0),(0,0,0)); m.C('tail0','tail0',(-4,5,-2.5),(8,7,5),scales(m,2.8,'north'),.15); m.C('tail0b','tail0',(-4,0,-3),(8,6,8),scales(m,2.6,'north'),.1)
    sz=[None,(8,6,8),(7,5,8),(6,4,8),(5,3,7),(3,2,7)]; par='tail0'; z=5
    for j in range(1,6):
        w,h,d=sz[j]; m.G('tail%d'%j,par,(0,h/2,z-1),(0,TAIL[j][1][1],0)); m.C('tail%d'%j,'tail%d'%j,(-w/2,0,z-1.4),(w,h,d+1),scales(m,2.7),0); par='tail%d'%j; z+=d
    m.C('tail_tip',par,(-1,0,z-1),(2,2,4),m.plate(GD,2.4,rivet=False)); m.C('tail_tip2',par,(-.5,.5,z+3),(1,1,2),m.plain(GD,3.2,.1))
    sway=lambda L,a:{'body':{R:keys((0,0,-a,a*.6),(L/2,0,a,-a*.6),(L,0,-a,a*.6))}}
    zero=lambda *ks:{b:{R:keys(*ks)} for b in('tail1','tail2')}
    m.anim=dict(idle=dict(length=3,tracks={**sway(3,4),**tailwave(3,7),'head':{R:keys((0,2,8,0),(1.5,0,-8,0),(3,2,8,0))},'right_arm':{R:keys((0,0,0,0),(1.5,10,0,5),(3,0,0,0))},'left_arm':{R:keys((0,8,0,0),(1.5,0,0,-5),(3,8,0,0))}}),
      walk=dict(length=1.4,tracks={'body':{R:keys((0,-6,-9,4),(.7,-6,9,-4),(1.4,-6,-9,4))},'head':{R:keys((0,4,7,0),(.7,4,-7,0),(1.4,4,7,0))},'root':{P:keys((0,-1.6,0,0),(.7,1.6,0,0),(1.4,-1.6,0,0))},**{f'tail{j}':{R:[[round(q*1.4/8,3),0,round(-TAIL[j][1][1]+(18+5*j)*math.sin(2*math.pi*q/8-j*1.1),2),0] for q in range(9)]} for j in range(1,6)},'sash_front':{R:keys((0,10,0,-6),(.7,10,0,6),(1.4,10,0,-6))},'right_arm':{R:keys((0,-8,0,0),(.7,12,0,6),(1.4,-8,0,0))},'left_arm':{R:keys((0,12,0,0),(.7,-8,0,-6),(1.4,12,0,0))}}))
    # 석화의 시선: 뱀이 모두 일어서고 두 팔을 벌린 뒤, 고개를 내밀며 눈빛을 쏜다
    m.anim['gaze_ready']=dict(length=2,tracks={**raised(.35,1.99,2),'right_arm':{R:keys((0,0,0,0),(.4,22,0,72),(2,26,0,76))},'left_arm':{R:keys((0,0,0,0),(.4,40,0,-72),(2,44,0,-76))},'body':{R:keys((0,0,0,0),(.4,12,0,0),(2,14,0,0))},'head':{R:keys((0,0,0,0),(.4,10,0,0),(2,-14,0,0))},'root':{P:keys((0,0,0,0),(.5,0,2,1),(2,0,2.4,1.5))}})
    for b in m.anim['gaze_ready']['tracks'].values():   # 준비가 끝난 자세 그대로 발동으로 이어진다
        for ch,ks in b.items():
            if len(ks)>4 or (len(ks)==4 and ks[-1][1:]!=ks[-2][1:]): v=ks[-2][1:]; ks[:]=[k for k in ks if k[0]<1.85]+[[1.9,*v],[2,*v]]
    rz=raised(.01,2.6,3.2); 
    for b,t in rz.items(): 
        for ch,ks in t.items(): ks[0]=[0]+ks[1][1:]
    m.anim['gaze']=dict(length=3.2,tracks={**rz,'right_arm':{R:keys((0,26,0,76),(.15,66,0,34),(2.6,66,0,34),(3.2,0,0,0))},'left_arm':{R:keys((0,44,0,-76),(.15,84,0,-34),(2.6,84,0,-34),(3.2,0,0,0))},'body':{R:keys((0,14,0,0),(.15,-14,0,0),(2.6,-14,0,0),(3.2,0,0,0))},'head':{R:keys((0,-14,0,0),(.15,12,0,0),(2.6,12,0,0),(3.2,0,0,0))},'root':{P:keys((0,0,2.4,1.5),(.15,0,1,-3),(2.6,0,1,-3),(3.2,0,0,0))}})
    # 독사의 포옹: 깨어난 뱀이 앞으로 뻗어 문다
    st=raised(.1,.24,.6,'strike'); em={}
    for b,t in st.items():
        if b[1] in '012' : em[b]=t
        if b in('h0','h1','h2'): em[b]={**t,S:keys((0,1,1,1),(.06,1,1,1),(.12,1.1,1.5,1.1),(.24,1.1,1.5,1.1),(.6,1,1,1))}
    m.anim['bite']=dict(length=.8,tracks={**em,'body':{R:keys((0,0,0,0),(.05,8,0,0),(.13,-10,0,0),(.8,0,0,0))}})
    # 뱀 풀기: 팔을 치켜들었다가 바닥으로 뿌린다
    rl=dict(length=2.2,tracks={'right_arm':{R:keys((0,0,0,0),(.45,100,0,14),(.8,106,0,14),(1,-22,0,20),(1.6,-18,0,20),(2.2,0,0,0))},'left_arm':{R:keys((0,0,0,0),(.45,118,0,-14),(.8,124,0,-14),(1,-4,0,-20),(1.6,0,0,-20),(2.2,0,0,0))},'body':{R:keys((0,0,0,0),(.45,12,0,0),(.8,14,0,0),(1,-34,0,0),(1.6,-30,0,0),(2.2,0,0,0))},'head':{R:keys((0,0,0,0),(.8,6,0,0),(1,26,0,0),(1.6,24,0,0),(2.2,0,0,0))}})
    m.anim['release']=rl; m.anim['release_ready']=make_ready(rl,.8,1)
    # 허물벗기: 몸을 움츠려 비틀다가 뒤로 미끄러진다
    m.anim['molt']=dict(length=1.9,tracks={'body':{R:keys((0,0,0,0),(.4,-24,-20,0),(.55,-24,20,0),(.7,-24,-20,0),(.9,-8,0,0),(1.5,-10,0,0),(1.9,0,0,0))},'right_arm':{R:keys((0,0,0,0),(.4,30,50,0),(.7,30,50,0),(.9,-60,0,30),(1.5,-50,0,30),(1.9,0,0,0))},'left_arm':{R:keys((0,0,0,0),(.4,50,-50,0),(.7,50,-50,0),(.9,-44,0,-30),(1.5,-34,0,-30),(1.9,0,0,0))},**{f'tail{j}':{R:keys((0,0,0,0),(.7,0,10,0),(.9,0,-TAIL[j][1][1]+20,0),(1.2,0,-TAIL[j][1][1]-20,0),(1.5,0,-TAIL[j][1][1]+20,0),(1.9,0,0,0))} for j in range(1,6)}})
    for n in(3,6,9): m.anim['snakes_%d'%n]=dict(length=2.4,tracks=snakes(n,amp={3:.8,6:1,9:1.35}[n]))
    m.save(OUT)

# ============================================================ 작은 뱀: 가운데(root)에서 앞으로 목, 뒤로 꼬리
def small():
    m=Model('snake',64,64,seed=9); L=3; m.G('root',None,(0,1.5,0)); sc=scales(m,3)
    def body(b): 
        def p(f,x,y,w,h):
            if f=='down': return cl(BE,2.4+(y%2))
            if f=='up': return cl(SN,1.2 if (y%3==1 and x in(0,w-1)) or (y%3==0 and 0<x<w-1) else 3.6)
            return cl(BE,2) if y==h-1 else cl(SN,b+(x%2)*.8-(y==0)*.4)
        return p
    par='root'
    for i in range(1,4): m.G('n%d'%i,par,(0,1.5,-L*(i-1))); par='n%d'%i; m.C(par,par,(-1.5,0,-L*i-.2),(3,3 if i==1 else 2,L),body(3),0 if i==1 else .15,share='n%d'%min(i,2))
    m.G('head',par,(0,1.5,-9)); m.C('head','head',(-2,.2,-13),(4,2,4),snake_head,.1); m.C('snout','head',(-1,.2,-14.4),(2,2,2),snake_head,-.05)
    for s in(-1,1): m.C('eye%d'%(s+1),'head',(s*1.7-.5,1.6,-12),(1,1,1),eyec,-.08,share='eye')
    m.G('jaw','head',(0,.4,-9.5)); m.C('jaw','jaw',(-1.5,-.7,-13.6),(3,1,4),lambda f,x,y,w,h: rgb('#b8324a') if f=='up' else BE[2]); 
    m.G('fangs','head',(0,1,-13)); 
    for s in(-1,1): m.C('fang%d'%(s+1),'fangs',(s*.9-.5,-1,-14),(1,2,1),m.plain(BONE,4.4,0),-.25,share='fang')
    m.G('tongue','head',(0,.8,-14)); m.C('tongue','tongue',(-1,.4,-17.4),(2,1,3),lambda f,x,y,w,h: (rgb('#ff5a6e') if y>0 or f=='down' else rgb('#ff5a6e')) if f in('up','down') and (x==0 or y in(1,)) else None,0)
    par='root'
    for i in range(1,8):
        w,h=((3,3),(3,3),(3,3),(3,2),(2,2),(2,2),(1,1))[i-1]; m.G('t%d'%i,par,(0,1.5,L*(i-1))); par='t%d'%i; m.C(par,par,(-w/2,0,L*(i-1)-.2),(w,h,L+(i==7)),body(3),.05,share='t%d%d'%(w,h))
    off={'fangs':{S:keys((0,1,.01,1),(9,1,.01,1))}}; flick=lambda T:{S:keys((0,1,1,.01),(T*.5,1,1,.01),(T*.55,1,1,1),(T*.62,1,1,.6),(T*.7,1,1,1),(T*.78,1,1,.01),(T,1,1,.01)),R:keys((0,0,0,0),(T*.58,14,0,0),(T*.66,-14,0,0),(T,0,0,0))}
    wv=lambda T,a,up=0,n=8:{**{'t%d'%j:{R:[[round(q*T/n,3),0,round(a*math.sin(2*math.pi*q/n-j*.95),2),0] for q in range(n+1)]} for j in range(1,8)},**{'n%d'%j:{R:[[round(q*T/n,3),up if j==1 else 0,round(-a*.75*math.sin(2*math.pi*q/n+j*.95-.4),2),0] for q in range(n+1)]} for j in range(1,4)}}
    up=dict(n1=44,n2=22,n3=-24,head=-42)     # 고개를 든 자세
    I=wv(3,14); 
    for b,v in up.items(): I[b]={R:keys((0,v,-6,0),(1.5,v+4,6,0),(3,v,-6,0))}
    m.anim=dict(idle=dict(length=3,tracks={**I,'tongue':flick(3),**off}),
      walk=dict(length=.8,tracks={**wv(.8,34),'head':{R:[[q*.1,10,round(26*math.sin(2*math.pi*q/8+3.4),2),0] for q in range(9)]},'n1':{R:[[q*.1,6,round(-24*math.sin(2*math.pi*q/8+.5),2),0] for q in range(9)]},'tongue':flick(.8),**off}),
      bite=dict(length=1,tracks={**{b:{R:keys((0,v,0,0),(.32,v+(10 if b in('n1','n2') else -10),0,0),(.42,(24 if b=='n1' else -8 if b in('n2','n3') else 8),0,0),(.6,(20 if b=='n1' else -6 if b in('n2','n3') else 8),0,0),(1,v,0,0))} for b,v in up.items()},'root':{P:keys((0,0,0,0),(.32,0,0,3),(.42,0,2,-7),(.6,0,1,-7),(1,0,0,0))},'jaw':{R:keys((0,0,0,0),(.3,-52,0,0),(.42,-58,0,0),(.48,-6,0,0),(1,0,0,0))},'fangs':{S:keys((0,1,.01,1),(.28,1,1.2,1),(.6,1,1.2,1),(.8,1,.01,1),(1,1,.01,1))},'tongue':{S:keys((0,1,1,.01),(1,1,1,.01))},**{'t%d'%j:{R:keys((0,0,24*(-1)**j,0),(.32,0,34*(-1)**j,0),(.42,0,8*(-1)**j,0),(1,0,24*(-1)**j,0))} for j in range(1,8)}}))
    # 발에 감기: 한 바퀴를 돌아 고리가 된다. 0.5초에 다 감고 조였다 풀었다 한다
    a=32; c={}
    for j in range(1,4): c['n%d'%j]={R:keys((0,0,0,0),(.5,2,a,0),(1,2,a+4,0),(1.5,2,a,0))}
    for j in range(1,8): c['t%d'%j]={R:keys((0,0,0,0),(.5,3,-a,0),(1,3,-a-4,0),(1.5,3,-a,0))}
    c['head']={R:keys((0,0,0,0),(.5,24,20,0),(1,30,14,0),(1.5,24,20,0))}; c['tongue']=flick(1.5); c.update(off)
    m.anim['coil']=dict(length=1.5,tracks=c); h={b:{ch:[[round(k[0]-.5,3),*k[1:]] for k in ks if k[0]>=.5] for ch,ks in t.items() if ch==R and b!='tongue'} for b,t in c.items() if b!='fangs'}; h={b:t for b,t in h.items() if t}; h.update(off); h['tongue']=flick(1)
    m.anim['coil_hold']=dict(length=1,tracks=h); m.save(OUT)
if __name__=='__main__': medusa(); small()
