"""신화 좀비의 장식 11종, 메두사의 석상, 등급별 갑옷 5종. 좀비의 머리, 몸통, 팔, 다리에 그대로 붙는다.
실행: python3 myth.py <결과 폴더>"""
import sys,os,math
from boxkit import *
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'; os.makedirs(OUT,exist_ok=True); R='rotation';P='position';S='scale'
BASE=dict(head=(0,24,0),body=(0,12,0),right_arm=(6,22,0),left_arm=(-6,22,0),right_leg=(2,12,0),left_leg=(-2,12,0))
def M(name,parts=('head','body'),w=128,h=128):
    m=Model(name,w,h)
    for p in parts: m.G(p,None,BASE[p])
    return m
Z=ramp('a8691a e89a12 ffd92e fff7b0 ffffff');SN=ramp('0f2412 1f4a22 2f8f3a 6fcf4a c8f58a');CY=ramp('0d3b4d 14607f 2fb4d6 7df0ff eaffff');BK=ramp('08070d 14121e 24202f 3a3448 575068');TE=ramp('071f27 17606a 2a8c8c 57bfae a6ecd0')
PK=ramp('7a1846 c23a78 ff6fae ffb3d4 fff0f7');RO=ramp('5e0f22 981b36 d63a56 ff7488');LF=ramp('17401c 2c6b2e 4d9a42 86c866');NI=ramp('090716 151030 251b52 3d2f7e 6a55b8 b9a8f0');SUN=ramp('a84a10 f08a18 ffc62e ffec8a ffffff');ST=ramp('1f1d22 35323a 504c55 6e6a72 8f8b92 b4b0b5');LV=ramp('7a1a08 e0480e ff9a1e ffe07a');GD=ramp('5a3308 a8691a e8a92c ffe07a fffbe0')
glow=lambda rp,b=2:(lambda f,x,y,w,h: lit(cl(rp,b+(x+y)%2+(f=='up')*.6)))
def ring(m,g,c,r,n,size,paint,axis='z',name='r'):
    """네모 조각으로 만든 고리"""
    for i in range(n):
        a=2*math.pi*i/n; u,v=math.sin(a)*r,math.cos(a)*r; p=(c[0]+u,c[1]+v,c[2]) if axis=='z' else (c[0]+u,c[1],c[2]+v)
        m.C(f'{name}{i}',g,tuple(round(p[k]-size[k]/2,2) for k in range(3)),size,paint,share=name)
def spin(L,ax,n=1): v=[0,0,0]; v[ax]=360*n; return {R:[[0,0,0,0],[L/2,*[q/2 for q in v]],[L,*v]]}
def zeus():
    m=M('myth_zeus'); g=glow(Z); m.C('band','head',(-4,30,-4),(8,2,8),m.plate(GD,2,rivet=False),.8)
    for i,(x,h) in enumerate(((-4,3),(-1.5,5),(1,5),(3.5,3))): m.G('b%d'%i,'head',(x+.5,32,-4),(8,0,(x+.2)*-5)); m.C('ba%d'%i,'b%d'%i,(x-.5,32,-5),(2,2,1),g,share='za'); m.C('bb%d'%i,'b%d'%i,(x+.3,34,-5),(1,h-1,1),g,share='zb%d'%h)
    m.G('halo','head',(0,31,7)); ring(m,'halo',(0,31,7),10,12,(3,2,1),glow(Z,1),name='h')
    for i in range(6):
        a=i*60; m.G('ray%d'%i,'halo',(0,31,7),(0,0,a)); m.C('ray%da'%i,'ray%d'%i,(-.5,42,6.5),(2,2,1),g,share='zr'); m.C('ray%db'%i,'ray%d'%i,(-1.2,44,6.5),(1,3,1),g,share='zs')
    for s,q in(('r',1),('l',-1)): m.C('pad_'+s,'body',(4 if q==1 else -9,22,-3),(5,3,6),m.cloth(ramp('4a5270 717b9c a3acc8 d5dcee ffffff'),2.4,fold=.3),.3)
    m.anim=dict(loop=dict(length=4,tracks={'halo':spin(4,2)})); m.save(OUT)
def medusa():
    m=M('myth_medusa'); sk=lambda f,x,y,w,h: cl(SN,2.4+SH[f]*.5+(1 if (x+y)%3==0 else 0)-(y%4==3)*.8); tr={}
    hd=lambda f,x,y,w,h: lit(rgb('#ffe23d')) if f in('east','west') and y==0 and (x if f=='east' else w-1-x)==w-2 else rgb('#e8384f') if f=='north' and y==h-1 and x==1 else cl(SN,3.2+SH[f]*.5)
    spots=[(-3,32,-3,18,-22),(0,32.5,-3.5,30,0),(3,32,-3,18,22),(-4,31,1,-8,-52),(4,31,1,-8,52),(-2.5,32.5,1,-24,-18),(2.5,32.5,1,-24,18),(-4,29,-1,8,-80),(4,29,-1,8,80),(0,32,3.5,-55,0),(-3,30,4,-75,-25),(3,30,4,-75,25)]
    for i,(x,y,z,a,b) in enumerate(spots):
        n='s%d'%i; m.G(n,'head',(x,y,z),(a,0,b)); m.C(n+'a',n,(x-1,y-1,z-1),(2,5,2),sk,.1,share='sa'); m.G(n+'2',n,(x,y+4,z),(a*.4-12,0,b*.3)); m.C(n+'b',n+'2',(x-1,y+3.5,z-1),(2,4,2),sk,-.05,share='sb')
        m.G(n+'3',n+'2',(x,y+7.5,z),(62,0,0)); m.C(n+'c',n+'3',(x-1.5,y+6.5,z-1.5),(3,4,2),sk,.1,share='sc'); m.C(n+'h',n+'3',(x-1.5,y+10.3,z-1.7),(3,2,3),hd,.1,share='sh'); f=i*.7
        for k,(am,ph) in enumerate(((10,0),(16,1.1),(14,2.2))): tr[n+['','2','3'][k]]={R:[[t,am*.6*math.sin(t*math.pi+f+ph),0,am*math.cos(t*math.pi+f+ph)] for t in(0,.25,.5,.75,1,1.25,1.5,1.75,2)]}
    m.C('eyes','head',(-4,27,-4),(8,1,1),lambda f,x,y,w,h: lit(rgb('#d8ff6a')) if f=='north' and x in(1,2,5,6) else None,.25)
    m.C('scales','body',(-4,12,-2),(8,12,4),lambda f,x,y,w,h: cl(SN,1.6+((x+y//2)%2)*1.2+SH[f]*.5) if f not in('up','down') else None,.35); m.C('collar','body',(-4,22,-2),(8,2,4),m.plate(GD,2.4,rivet=False),.9)
    m.anim=dict(loop=dict(length=2,tracks=tr)); m.save(OUT)
def hades():
    m=M('myth_hades'); b=m.plate(BK,2.4); bone=m.plain(BONE,3.4,.3)
    m.C('helm','head',(-4,28,-4),(8,4,8),b,.9); m.C('brow','head',(-4,29,-5.2),(8,1,1),m.plain(GD,1.6,.2),.3)
    for s,q in(('r',1),('l',-1)):
        x=lambda a,w:a if q==1 else -a-w
        m.G('horn_'+s,'head',(q*4,32,0),(-14,0,q*-26)); m.C('h1'+s,'horn_'+s,(x(3,2),31,-1),(2,6,2),b,.1,share='h1'); m.G('horn2_'+s,'horn_'+s,(q*4,37,0),(-10,0,q*34)); m.C('h2'+s,'horn2_'+s,(x(3.5,1),36.5,-.5),(1,6,1),glow(CY,1),.1,share='h2')
        m.C('skull_'+s,'body',(x(4.5,5),21,-2.5),(5,5,5),m.on(bone,'north',["bbbbb","kkbkk","kebek","bbkbb",".b.b."],dict(b=BONE[4],k=BONE[0],e=lit(CY[3]))),.1)
    m.G('cape','body',(0,23,2.5),(-10,0,0)); m.C('cape','cape',(-6,2,2.5),(12,21,1),m.cloth(BK,2,rag=5,seed=3)); m.C('chain','body',(-4,20,-3.2),(8,1,1),lambda f,x,y,w,h: STEEL[4 if x%2 else 2],.1); m.C('gem','body',(-1.5,18,-3.6),(3,3,1),glow(CY,2))
    m.anim=dict(loop=dict(length=3,tracks={'cape':{R:[[0,-6,0,0],[1.5,-14,0,0],[3,-6,0,0]]}})); m.save(OUT)
def poseidon():
    m=M('myth_poseidon'); co=ramp('6b1d2a b03a3f ea6a55 ffb08a'); m.C('band','head',(-4,30,-4),(8,2,8),m.plate(TE,3,rivet=False),.8)
    for i,(x,h) in enumerate(((-4,3),(-2.2,5),(-.5,7),(1.2,5),(3,3))): m.C('p%d'%i,'head',(x,32,-5),(1,h,1),glow(CY,2) if i==2 else m.plain(co,2.4,.3),.1); 
    m.C('tipl','head',(-1.5,36,-5),(3,1,1),glow(CY,2))
    W=lambda f,x,y,w,h: lit(cl(CY,1.4+(x+y)%3*.8)); 
    for n,y,r,sz,k,t in(('w1',14,11,(4,2,2),14,-1),('w2',26,13,(3,1,2),18,1)): m.G(n,'body',(0,y,0),(12*t,0,8*t)); ring(m,n,(0,y,0),r,k,sz,W,'y',n)
    m.C('fin','body',(-.5,13,2),(1,11,4),lambda f,x,y,w,h:None if f in('south','up') else cl(co,2.6-(y%2)-x*.2) if y>=(x if f=='west' else w-1-x) else None)
    m.anim=dict(loop=dict(length=4,tracks={'w1':spin(4,1),'w2':spin(4,1,-1)})); m.save(OUT)
def midas():
    m=M('myth_midas',('head','body','right_arm')); g=lambda f,x,y,w,h: cl(GD,2.2+SH[f]*.6+(1.4 if (x+y*2)%7==0 else 0)-(y==h-1)*.8)
    m.C('crown','head',(-4,31,-4),(8,2,8),g,.9)
    for i,(x,z) in enumerate(((-4.5,-5),(-.5,-5),(3.5,-5),(-4.5,4),(3.5,4),(-.5,4))): m.C('c%d'%i,'head',(x,33.5,z),(1,3,1),g,.2,share='cp')
    for i,(x,c) in enumerate(((-3,'#e8384f'),(-.5,'#3fbf5f'),(2,'#4a9cf0'))): m.C('j%d'%i,'head',(x,31.6,-5.5),(1,1,1),(lambda c:lambda f,x,y,w,h:lit(rgb(c)))(c),.25)
    m.C('hand','right_arm',(4,12,-2),(4,12,4),g,.35); m.C('ringg','right_arm',(4,15,-2),(4,1,4),glow(GD,2),.7); m.C('chain','body',(-4,20,-2),(8,2,4),g,.6); m.C('medal','body',(-1.5,16.5,-3.6),(3,4,1),m.on(g,'north',[".g.","gkg","ggg",".g."],dict(g=GD[3],k=GD[0])))
    co=lambda f,x,y,w,h: lit(GD[3 if 0<x<w-1 and 0<y<h-1 else 2]) if f in('north','south') else GD[1]
    m.G('orbit','body',(0,18,0)); tr={'orbit':spin(5,1)}
    for i in range(6):
        a=i/6*2*math.pi; x,z=math.sin(a)*14,math.cos(a)*14; m.G('coin%d'%i,'orbit',(x,18+(i%2)*6,z)); m.C('coin%d'%i,'coin%d'%i,(x-1.5,16.5+(i%2)*6,z-.5),(3,3,1),co,share='coin'); tr['coin%d'%i]=spin(5,1,3)
    m.anim=dict(loop=dict(length=5,tracks=tr)); m.save(OUT)
def chronos():
    m=M('myth_chronos'); br=ramp('2e1a10 5e3a1c 9a6a2e d0a050 f3d890'); m.G('clock','body',(0,24,6)); fc=lambda f,x,y,w,h: rgb('#e9dfc4') if f=='north' or f=='south' else br[1]
    for i,(x,y,w,h) in enumerate(((-6,15,12,18),(-9,18,3,12),(6,18,3,12))): m.C('face%d'%i,'clock',(x,y,5.5),(w,h,1),(lambda i:lambda f,x,y,w,h: cl(ramp('8a7a5a b8a67e d8c89e efe4c4'),2.2+m.n(.2)*.6) if f in('north','south') else br[1])(i))
    ring(m,'clock',(0,24,5.8),10.5,20,(4,3,2),m.plate(br,3,rivet=False),name='rim')
    for i in range(12): a=i/12*2*math.pi; m.C('t%d'%i,'clock',(math.sin(a)*8-.5,24+math.cos(a)*8-.5,6.6),(1,1,1),m.plain(br,.5,0),share='tick')
    for n,l,w in(('hour',5,1.6),('minute',8,1)): m.G(n,'clock',(0,24,7.5)); m.C(n,n,(-.5,24,7),(1,l,1),glow(ramp('5a4bd0 8a7cff c5bcff ffffff'),1),(w-1)/2)
    m.C('hub','clock',(-1,23,7),(2,2,2),m.plain(GD,2.6,0)); gear=m.plate(br,2.8,rivet=False); tr={'hour':spin(6,2,-1),'minute':spin(6,2,-6)}
    for s,x,y,r,k in(('g1',8,33,3.5,8),('g2',-9,14,3,8)):
        m.G(s,'body',(x,y,4.5)); m.C(s+'c',s,(x-r+.5,y-r+.5,4),(int(2*r)-1,int(2*r)-1,1),gear); ring(m,s,(x,y,4.5),r+.6,k,(2,2,1),gear,name=s+'t'); tr[s]=spin(6,2,1 if s=='g1' else -1)
    m.C('hood','head',(-4,30,-4),(8,2,8),m.cloth(NI,3,fold=.6),.9); m.C('goggle','head',(-4,27,-5),(8,2,1),lambda f,x,y,w,h: lit(rgb('#c5bcff')) if f=='north' and x in(1,2,5,6) else cl(br,2.4),.2)
    m.anim=dict(loop=dict(length=6,tracks=tr)); m.save(OUT)
def nyx():
    m=M('myth_nyx',h=160); tr={}; star=lambda b:lambda f,x,y,w,h: lit(NI[5]) if m.r.random()<.05 else cl(NI,b+SH[f]*.4-y*.06+m.n(.2)*.5)
    for s,q in(('r',1),('l',-1)):
        x=lambda a,w:a if q==1 else -a-w
        def fe(k):
            b=star(k); return lambda f,X,y,w,h: None if f in('north','south') and h-1-y<[3,0,2,5,1,4][X%6]*.7 else b(f,X,y,w,h)
        m.G('w1'+s,'body',(q*2,22,3),(0,q*28,q*14)); m.C('w1'+s,'w1'+s,(x(2,10),11,3),(10,14,1),fe(2.4)); m.G('w2'+s,'w1'+s,(q*12,23,3),(0,q*-22,q*18)); m.C('w2'+s,'w2'+s,(x(12,12),8,3),(12,16,1),fe(3)); m.C('bone'+s,'w1'+s,(x(2,10),24,2.5),(10,2,2),star(3.6),share='wb')
        tr['w1'+s]={R:[[0,0,q*10,0],[.6,0,q*-22,0],[1.2,0,q*10,0]]}; tr['w2'+s]={R:[[0,0,q*14,0],[.6,0,q*-26,0],[1.2,0,q*14,0]]}
    m.G('moon','head',(0,33,7),(0,0,-20)); mo=glow(ramp('8a7cff b9a8f0 ece4ff ffffff'),1)
    for i in range(15):
        a=math.radians(30+i*300/14); r=9; w=1+2.4*math.sin(math.pi*i/14); sz=max(1,round(w)); m.C('m%d'%i,'moon',(math.sin(a)*(r+1-w/2)-sz/2-.5,33+math.cos(a)*(r+1-w/2)-sz/2,6.5),(sz+1,sz+1,1),mo,share='m%d'%sz)
    m.C('hood','head',(-4,24,-4),(8,8,8),lambda f,x,y,w,h: None if f=='down' or (f=='north' and 0<x<w-1 and y>1) else star(2.4)(f,x,y,w,h),.8); m.C('robe','body',(-4,10,-2),(8,14,4),star(2),.5)
    m.anim=dict(loop=dict(length=1.2,tracks=tr)); m.save(OUT)
def aphrodite():
    m=M('myth_aphrodite'); m.C('vine','head',(-4,30,-4),(8,1,8),m.plain(LF,2,.6),.8); rose=lambda f,x,y,w,h: cl(RO,2.4+SH[f]*.3+((x+y)%2)*.9-(x in(0,w-1) and y in(0,h-1)))
    for i,(x,z) in enumerate(((-4,-6),(-1,-6.4),(2,-6),(4.2,-2),(4.2,2),(-6.2,-2),(-6.2,2),(-1,4.4))): m.C('ro%d'%i,'head',(x,30,z),(2,2,2),rose,.25 if i%2 else .5,share='rose')
    m.G('halo','head',(0,36,7)); hp=[(0,-9)]; 
    for k in range(26):
        t=k/26*2*math.pi; x=.62*16*math.sin(t)**3; y=.62*(13*math.cos(t)-5*math.cos(2*t)-2*math.cos(3*t)-math.cos(4*t)); m.C('h%d'%k,'halo',(round(x,2)-1,35+round(y,2)-1,6.5),(2,2,1),glow(PK,2),share='hh')
    for s,q in(('r',1),('l',-1)):
        m.G('wing'+s,'body',(q*2,21,2.5),(0,q*30,q*18)); wf=lambda f,X,y,w,h: None if f in('north','south') and h-1-y<(X*2%5) else cl(ramp('c87a9a eeb0c8 ffd6e4 fff4f8 ffffff'),3+SH[f]*.4-y*.12-(X%2)*.5); m.C('wing'+s,'wing'+s,(2 if q==1 else -11,15,2.5),(9,9,1),wf)
    m.C('sash','body',(-4,12,-2),(8,3,4),m.cloth(PK,2.8,fold=.6),.5)
    m.anim=dict(loop=dict(length=2,tracks={'halo':{S:[[0,1,1,1],[.3,1.12,1.12,1],[.6,1,1,1],[.9,1.08,1.08,1],[2,1,1,1]]},'wingr':{R:[[0,0,0,0],[1,0,-18,0],[2,0,0,0]]},'wingl':{R:[[0,0,0,0],[1,0,18,0],[2,0,0,0]]}})); m.save(OUT)
def apollo():
    m=M('myth_apollo'); g=glow(SUN,2); m.G('sun','head',(0,31,7)); ring(m,'sun',(0,31,7),9,16,(3,3,1),glow(SUN,1),name='disc')
    for i in range(12): m.G('ray%d'%i,'sun',(0,31,7),(0,0,i*30)); m.C('ra%d'%i,'ray%d'%i,(-1,42,6.5),(2,3 if i%2 else 5,1),g,share='r%d'%(i%2)); m.C('rb%d'%i,'ray%d'%i,(-.5,45 if i%2 else 47,6.5),(1,2 if i%2 else 3,1),glow(SUN,1),share='q%d'%(i%2))
    for s,q in(('r',1),('l',-1)):
        for i in range(5): z=-4.5+i*2; m.G(f'l{s}{i}','head',(q*4.6,29.5+(i%2)*.4,z),(0,0,q*-24)); m.C(f'l{s}{i}',f'l{s}{i}',(4 if q==1 else -5,29,z-1),(1,3,2),m.plain(GD,2.4,.4),share='leaf')
    m.C('eyes','head',(-4,27,-4),(8,1,1),lambda f,x,y,w,h: lit(SUN[3]) if f=='north' and x in(1,2,5,6) else None,.25); m.C('sash','body',(-4,12,-2),(8,12,4),lambda f,x,y,w,h: cl(GD,2+(x%2)) if f in('north','south') and abs(x-y*.7)<1.4 else None,.4); m.C('sunmark','body',(-1.5,17,-3.4),(3,3,1),g)
    m.anim=dict(loop=dict(length=8,tracks={'sun':spin(8,2)})); m.save(OUT)
def titan():
    m=M('myth_titan',('head','body','right_arm','left_arm')); 
    def rock(f,x,y,w,h):
        c=(x*5+y*3+(x//3)*7+(y//4)*5)%13; return lit(cl(LV,1+(x+y)%2)) if c==0 or (c==5 and y%3==0) else cl(ST,2.6+SH[f]*.7+m.n(.5)*.7-(y==h-1)*.7)
    m.C('brow','head',(-4,29,-4),(8,3,8),rock,.8); 
    for i,(x,z,h) in enumerate(((-4,-3,3),(-1,-4,5),(2,-3,4),(3,1,3),(-3,2,4))): m.C('sp%d'%i,'head',(x,32.5,z),(2,h,2),rock,.1)
    for s,q in(('right',1),('left',-1)): x=4 if q==1 else -8; m.C('pad_'+s,s+'_arm',(x-1,20,-3),(6,6,6),rock,.3); m.C('pad2_'+s,s+'_arm',(x if q==1 else x+1,26,-1),(3,3,3),rock,.1); m.C('fist_'+s,s+'_arm',(x,11,-2),(4,6,4),rock,.8)
    m.C('chest','body',(-4,14,-2),(8,9,4),rock,.8); tr={}
    m.G('orbit','body',(0,20,0)); tr['orbit']=spin(7,1)
    for i in range(7): a=i/7*2*math.pi; x,z,y=math.sin(a)*17,math.cos(a)*17,10+(i*5)%17; s=2+i%3; m.G('rk%d'%i,'orbit',(x,y,z)); m.C('rk%d'%i,'rk%d'%i,(x-s/2,y-s/2,z-s/2),(s,s,s),rock,share='rk%d'%s); tr['rk%d'%i]={R:[[0,0,0,0],[3.5,90,45,0],[7,180,90,0]],P:[[0,0,0,0],[1.75,0,2,0],[3.5,0,0,0],[5.25,0,-2,0],[7,0,0,0]]}
    m.anim=dict(loop=dict(length=7,tracks=tr)); m.save(OUT)
def aion():
    m=M('myth_aion'); A=ramp('2a1a5e 5a4bd0 a58cff e0d4ff ffffff'); g=glow(GD,2); m.G('z1','body',(0,18,0),(68,0,20)); ring(m,'z1',(0,18,0),17,24,(4,2,1),glow(GD,1),name='z1'); m.G('z2','body',(0,18,0),(70,0,-24)); ring(m,'z2',(0,18,0),14,20,(4,1,1),glow(A,1),name='z2')
    for i in range(12): a=i/12*2*math.pi; m.C('sig%d'%i,'z1',(math.sin(a)*17-1,18+math.cos(a)*17-1,-1),(2,2,2),glow(A,2),share='sig')
    m.G('inf','head',(0,40,0))
    for i in range(22): t=i/22*2*math.pi; d=1+math.sin(t)**2; m.C('i%d'%i,'inf',(8*math.cos(t)/d-1,40+9*math.sin(t)*math.cos(t)/d-1,-.5),(2,2,1),glow(A,2),share='ii')
    m.G('glass','body',(0,18,-4)); w=m.plate(GD,2.4,rivet=False); m.C('g1','glass',(-2,20,-4.6),(4,1,2),w,.1,share='gw'); m.C('g2','glass',(-2,14,-4.6),(4,1,2),w,.1,share='gw'); m.C('s1','glass',(-1.5,18,-4.1),(3,2,1),glow(A,1)); m.C('s2','glass',(-.5,17,-4.1),(1,1,1),glow(GD,2)); m.C('s3','glass',(-1.5,15,-4.1),(3,2,1),glow(GD,1))
    m.C('hood','head',(-4,30,-4),(8,2,8),m.cloth(A,1.4,fold=.6),.8)
    m.anim=dict(loop=dict(length=6,tracks={'z1':spin(6,2),'z2':spin(6,2,-1),'inf':{**spin(6,1),P:[[0,0,0,0],[1.5,0,1,0],[3,0,0,0],[4.5,0,1,0],[6,0,0,0]]},'glass':{R:[[0,0,0,0],[2.6,0,0,0],[3,0,0,180],[5.6,0,0,180],[6,0,0,360]]}})); m.save(OUT)

# ============================================================ 등급별 갑옷. 텍스처 배치는 게임의 갑옷 그림과 같다 (64x32 두 장)
def armor():
    L=ramp('2a1710 4d2c1b 74452a 9c6640 c48f60 e6bf8e');D=ramp('0b3a42 13666c 1fa3a0 3fd8c8 8ff5e2 e6fffa');N=ramp('0e0b0f 1f1a20 332c34 4c434d 6b5f6b 928492');I=ramp('3a3d47 636877 8d93a3 b4bac7 dadee6 ffffff')
    EV=ramp('1c0b33 3d1a6e 7a3bd0 b57cff ecd8ff');sets=[(1,'가죽',L,L,'stitch'),(2,'철',I,STEEL,'rivet'),(3,'다이아',D,TE,'facet'),(4,'네더라이트',N,GD,'inlay'),(5,'마법부여',N,EV,'rune')]
    for g,ko,A,B,kind in sets:
        def tex(part):
            def p(f,x,y,w,h):
                b=2.7+SH[f]*.7+(1 if y==0 else 0)-(1 if y==h-1 else 0)+(.5 if x==1 else 0)-(.5 if x==w-1 else 0)
                if part=='head':
                    if f=='down': return None
                    if f=='north' and (y>=6 and 1<=x<=6 or y in(4,5) and x in(1,2,3,4,5,6) and not(x in(3,4) and g>=2)): return None
                    if f in('east','west') and y==7: return None
                    if f=='south' and y==7: return None
                if part=='arm' and f=='down' and g<4: return None
                if part=='boot' and y<7: return None
                if part=='leg' and y>=9: return None
                c=cl(A,b); e=min(x,w-1-x,y,h-1-y)
                if kind=='stitch':
                    if part=='body' and f=='north' and (x-y)%7==0: return cl(A,1)
                    if e==0 and (x+y)%2: return cl(A,4.4)
                    if part=='body' and f=='north' and y==9: return A[0] if x not in(3,4) else GOLD[2]
                if kind=='rivet':
                    if (x in(1,w-2) and y in(1,h-2)): return A[5]
                    if part=='body' and f in('north','south') and (y in(5,9)): return cl(A,1)
                    if part=='head' and f=='north' and x in(3,4) and y>=3: return A[4]
                    if part in('arm','leg') and y%4==3: return cl(A,1)
                if kind=='facet':
                    if (x+y)%5==0: c=cl(A,b+1.4)
                    if (x-y)%6==0: c=cl(A,b-1)
                    if part=='body' and f=='north':
                        d=abs(x-3.5)+abs(y-4)
                        if d<=2.6: return lit(A[5 if d<1.6 else 4])
                    if part=='head' and f=='north' and y==2 and x in(3,4): return lit(A[5])
                    if e==0 and part!='head': return cl(B,3)
                if kind=='inlay':
                    if e==0 and (part!='head' or y<2): return cl(B,2+(x+y)%3*.4)
                    if part=='body' and f=='north' and (abs(x-3.5)+y in(4.5,8.5)): return B[2]
                    if part in('arm','leg') and y%5==2: return B[1]
                    if part=='head' and f=='north' and y==2: return B[3 if x in(3,4) else 2]
                if kind=='rune':
                    R_=["..x..x..",".x.xx.x.","x..xx..x",".x.xx.x.","..xxxx..","...xx...",".x.xx.x.","x..xx..x",".x....x.","..x..x..","...xx...","........"]
                    if part=='body' and f in('north','south') and R_[y][x]=='x': return lit(B[4 if x in(3,4) else 3])
                    if part=='head' and f in('north','east','west','south') and y==2: return lit(B[3+(x in(3,4))])
                    if part=='head' and f=='up' and (abs(x-3.5)+abs(y-3.5) in(3,)): return lit(B[3])
                    if part in('arm','leg','boot') and (y%6==1 and x in(1,2) or y%6==2 and x in(0,3)): return lit(B[2+(x>1)])
                    if e==0: return cl(EV,1+(x+y)%4*.35)
                return c
            return p
        m=Model(f'armor_grade{g}',64,64)
        for k,v in BASE.items(): m.G(k,None,v)
        def C(n,gr,o,s,p,infl,uv): m.C(n,gr,o,s,p,infl,share=n.split('_')[-1]); m.cubes[-1]['fixed']=uv
        C('helmet','head',(-4,24,-4),(8,8,8),tex('head'),1,(0,0)); C('chest','body',(-4,12,-2),(8,12,4),tex('body'),1.01,(16,16)); C('waist','body',(-4,12,-2),(8,12,4),(lambda q:lambda f,x,y,w,h:q(f,x,y,w,h) if y>=7 or f=='down' else None)(tex('leg2')),.5,(16,48))
        for s,q in(('right',1),('left',-1)):
            C(s+'_arm',s+'_arm',(4 if q==1 else -8,12,-2),(4,12,4),(lambda t:lambda f,x,y,w,h:t(f,x,y,w,h) if y<6 or g>=4 and y>=8 else None)(tex('arm')),1,(40,16)); C(s+'_leg',s+'_leg',(0 if q==1 else -4,0,-2),(4,12,4),tex('leg'),.5,(0,48)); C(s+'_boot',s+'_leg',(0 if q==1 else -4,0,-2),(4,12,4),tex('boot'),1,(0,16))
        def H(n,gr,o,s,p,i=0): m.C(n,gr,o,s,p,i,share=n[:-1]); 
        if g>=3:   # 등급이 오를수록 어깨와 투구에 장식이 붙는다 (추가 상자)
            rp={3:A,4:B,5:EV}[g]; gl=glow(EV,2) if g==5 else m.plate(rp,3,rivet=False)
            m.C('crest','head',(-.5,33,-5),(1,2 if g==3 else 3,8 if g==3 else 10),gl); m.cubes[-1]['fixed']=(0,32)
            for s,q in(('right',1),('left',-1)): x=4 if q==1 else -8; m.C('sh_'+s,s+'_arm',(x-(0 if q==1 else 1),23.5,-3),(5,2,6),m.plate(A,3.4,B if g>3 else None),.2,share='sh'); m.cubes[-1]['fixed']=(32,0)
            if g>=4:
                for s,q in(('right',1),('left',-1)): m.C('spk_'+s,s+'_arm',(6 if q==1 else -7,25.5,-1),(1,3 if g==4 else 5,2),gl,.1,share='spk'); m.cubes[-1]['fixed']=(56,0)
        m.anim={}; m.save(OUT)
    # 게임에서 쓰는 두 장짜리 배치로도 저장: 1번은 투구, 흉갑, 장화 / 2번은 바지
    for g in range(1,6):
        for sfx in('','_glow'):
            t=Image.open(f'{OUT}/armor_grade{g}{sfx}.png'); a=t.crop((0,0,64,32)).copy(); b=Image.new('RGBA',(64,32)); b.paste(t.crop((0,48,64,64)),(0,16)); 
            for x0 in range(32,64):
                for y0 in range(0,16): a.putpixel((x0,y0),(0,0,0,0))
            a.save(f'{OUT}/grade{g}_layer_1{sfx}.png'); b.save(f'{OUT}/grade{g}_layer_2{sfx}.png')
if __name__=='__main__':
    for f in(zeus,medusa,hades,poseidon,midas,chronos,nyx,aphrodite,apollo,titan,aion,armor): f()
