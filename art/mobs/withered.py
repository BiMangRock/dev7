"""시든 클로리스 전용 스킬에 쓰는 모델: 날아가는 가시, 가시덤불, 뿌리 감옥, 하늘의 검은 꽃, 독 방울과 웅덩이, 가짜의 눈 색. 실행: python3 withered.py <결과 폴더>
클로리스와 같은 두 배 촘촘한 픽셀이다 (게임에서는 0.5배로 그린다). 가짜의 눈은 chloris.py를 먼저 실행해야 만들 수 있다."""
import sys,os,math,random
from boxkit import *
import sky
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'; os.makedirs(OUT,exist_ok=True); sky.OUT=OUT; R='rotation';P='position';S='scale'
BK=ramp('0c0e12 1a1c20 2c2c30 44403e 605850 847864'); TH=ramp('3c2a30 6a5450 a08c78 d8c8a4 fff4d4'); PK=ramp('4c0828 98104c e02c78 ff70a8 ffc4dc'); PO=ramp('2c0c44 58208c 8c38d0 c070ff ecc4ff'); GR=ramp('28400c 4c7c14 84c424 c4f454 f0ffb4')
keys=lambda *k:[list(x) for x in k]
def bark(m,base=1.6): return lambda f,x,y,w,h: cl(BK,round(base+((x*3+y*2)%7==0)*1.6-((x+y*5)%9==0)+(f=='up')*.6+m.n(.2)*.5))
def prick(m,name,parent,at,rot,L,w=2):
    """굵은 밑동에서 뾰족해지는 가시. 끝은 분홍으로 빛난다"""
    x,y,z=at; m.G(name,parent,at,rot); a,b=round(L*.5),round(L*.35)
    m.C(name+'a',name,(x-w/2,y,z-w/2),(w,a,w),lambda f,X,Y,W,H: cl(TH,round(.4+2.2*(1-Y/H)+(X%2)*.4)),0,share=f'pa{w}{a}')
    m.C(name+'b',name,(x-w/2+.5,y+a,z-w/2+.5),(w-1,b,w-1),lambda f,X,Y,W,H: cl(TH,round(2.6+1.2*(1-Y/H))),0,share=f'pb{w}{b}')
    m.C(name+'c',name,(x-.5,y+a+b-.2,z-.5),(1,2,1),lambda f,X,Y,W,H: lit(PK[3 if Y else 4]),-.1,share='pc')
def thorn():
    """꽃봉오리에서 날아가는 가시. 앞은 -Z"""
    m=Model('thorn',64,64,seed=3); m.G('root',None,(0,0,0)); m.G('t','root',(0,0,0),(-90,0,0))
    m.C('a','t',(-2,-8,-2),(4,7,4),bark(m,1.4)); m.C('b','t',(-1.5,-1,-1.5),(3,7,3),lambda f,x,y,w,h: cl(TH,round(3.2-1.8*y/h+(x%2)*.4))); m.C('c','t',(-1,6,-1),(2,5,2),lambda f,x,y,w,h: cl(TH,round(4-y*.25))); m.C('d','t',(-.5,11,-.5),(1,3,1),lambda f,x,y,w,h: lit(PK[3]))
    for i in range(4):
        a=90*i+45; r=math.radians(a); at=(-1.6*math.sin(r),-7,-1.6*math.cos(r)); m.G(f'l{i}','t',at,(-150,a,0)); m.C(f'l{i}',f'l{i}',(at[0]-2.5,-7,at[2]),(5,8,0),lambda f,x,y,w,h: cl(ramp('1c1226 32203e 4c3458 6a4c70 8c6c8c'),4-abs(x-2)-(y<2)) if abs(x-2)<=(0,1,1,2,2,2,1,1)[y] and (x+y*3)%7 else None,.05,share='l')
    m.anim=dict(idle=dict(length=.5,tracks={'root':{R:[[0,0,0,0],[.5,0,0,360]]}})); m.save(OUT)
def briar():
    """가시가 떨어진 자리에 잠시 남는 덤불. 밟으면 아프고 느려진다"""
    m=Model('briar',128,128,seed=4); m.G('root',None,(0,0,0)); m.G('b','root',(0,0,0)); r=random.Random(8); n=0
    for i in range(6):
        a=60*i+r.uniform(-12,12); t=math.radians(a); d=11+i%3*2; at=(-d*math.sin(t),-2,-d*math.cos(t)); par='b'; y=-2
        for j,(l,q) in enumerate(((7,16),(7,-46),(8,-50),(7,-36))):
            k=f'v{i}'+(f'_{j+1}' if j else ''); m.G(k,par,(at[0],y,at[2]),(q,a+100+i%2*26,0) if j==0 else (q,0,6)); m.C(k,k,(at[0]-1.5,y-.4,at[2]-1.5),(3,l+1,3),bark(m),.1*(1-j*.4),share=f'v{l}')
            for s in(-1,1): prick(m,f'p{n}',k,(at[0]+s,y+l*.5+s,at[2]),(8*s,90*(j%2),-s*68),6); n+=1
            par=k; y+=l
    for i in range(7): t=math.radians(51.4*i+20); d=4+i%3*3; prick(m,f'g{i}','b',(-d*math.sin(t),-1,-d*math.cos(t)),(-14,51.4*i+20,0),11+i%3*2)
    m.anim=dict(grow=dict(length=1,tracks={'b':{S:keys((0,.01,.01,.01),(.2,1.1,.5,1.1),(.4,.95,1.15,.95),(.55,1,1,1),(1,1,1,1))}}),idle=dict(length=2,tracks={'b':{S:keys((0,1,1,1),(1,1.02,.97,1.02),(2,1,1,1))}})); m.save(OUT)
def rootcage():
    """발밑에서 솟아 사람을 가두는 마른 뿌리. crack은 솟기 1초 전의 갈라진 땅"""
    m=Model('rootcage',128,128,seed=5); m.G('root',None,(0,0,0)); m.G('ground','root',(0,0,0)); an={}; n=0
    def crack(f,x,y,w,h):
        X=x+.5-w/2; Y=y+.5-h/2; d=math.hypot(X,Y)
        if f!='up' or d>20: return None
        a=math.degrees(math.atan2(Y,X))%360; g=min(abs(((a+9*math.sin(d*.8+k))-51.4*k+180)%360-180)*math.pi/180*d for k in range(7)); ring=abs(d-11-1.4*math.sin(a*.14))
        if g<.8 or ring<.7: return lit(PK[2 if d>12 else 3])
        if g<1.8 or ring<1.7: return BK[0]
        return None
    m.C('crack','ground',(-20,.1,-20),(40,0,40),crack)
    for i in range(7):
        a=51.4*i; t=math.radians(a); at=(-15*math.sin(t),-3,-15*math.cos(t)); par='root'; y=-3; w=5
        for j,(l,q) in enumerate(((17,-10),(15,26),(12,30),(9,34))):
            k=f'r{i}'+(f'_{j+1}' if j else ''); m.G(k,par,(at[0],y,at[2]),(q,a+180,0) if j==0 else (-q,0,(5 if i%2 else -5))); m.C(k,k,(at[0]-w/2,y-.4,at[2]-w/2),(w,l+1,w),bark(m,1.8),0,share=f'r{w}')
            for s in(-1,1):
                if (i+j+s)%3: prick(m,f'p{n}',k,(at[0]+s*(w/2-.6),y+l*.55+s*2,at[2]),(0,0,-s*64),7); n+=1
            if j<3: prick(m,f'o{i}{j}',k,(at[0],y+l*.7,at[2]+w/2-.6),(64,0,0),6)
            par=k; y+=l; w-=1
        d=.05*(i%3); an[f'r{i}']={P:keys((0,0,-54,0),(d+.01,0,-54,0),(d+.22,0,6,0),(d+.34,0,0,0),(1,0,0,0))}
        for j,q in((2,-24),(3,-30)): an[f'r{i}_{j}']={R:keys((0,-q,0,0),(d+.2,-q,0,0),(d+.42,3,0,0),(d+.5,0,0,0),(1,0,0,0))}
    hid={f'r{i}':{S:keys((0,.01,.01,.01),(1,.01,.01,.01))} for i in range(7)}
    m.anim=dict(crack=dict(length=1,tracks={**hid,'ground':{S:keys((0,.1,1,.1),(.7,1,1,1),(1,1.05,1,1.05))}}),rise=dict(length=1,tracks=an),
        idle=dict(length=1,tracks={f'r{i}_3':{R:keys((0,0,0,0),(.5,4 if i%2 else -4,0,0),(1,0,0,0))} for i in range(7)})); m.save(OUT)
def darkflower():
    """하늘 꽃이 검게 시든 모습. 가운데에 독이 고여 있다"""
    old=sky.PK,sky.GD,sky.LF; sky.PK=ramp('0c0812 24162e 40284c 5e4268 846484'); sky.GD=ramp('58208c 8c38d0 c070ff ecc4ff'); sky.LF=BK
    M=sky.Model; sky.Model=lambda n,*a,**k: M('darkflower',*a,**k); sky.skyflower(); sky.Model=M; sky.PK,sky.GD,sky.LF=old
def venom():
    """독 방울과 바닥에 튄 독"""
    m=Model('venom',64,64,seed=6); m.G('root',None,(0,0,0)); m.G('d','root',(0,0,0)); 
    def g(f,x,y,w,h): return lit(PO[4]) if f=='north' and x==1 and 0<y<4 else lit(PO[1 if y==h-1 and h>3 or f=='down' else 2 if (x*3+y*5)%7 else 3])
    m.C('a','d',(-3,-3,-3),(6,5,6),g); m.C('a2','d',(-2,-4,-2),(4,7,4),g); m.C('b','d',(-1.5,2,-1.5),(3,3,3),g); m.C('c','d',(-.5,5,-.5),(1,3,1),lambda f,x,y,w,h: lit(PO[3]))
    m.anim=dict(idle=dict(length=.6,tracks={'d':{S:keys((0,1,1,1),(.3,.88,1.15,.88),(.6,1,1,1))}})); m.save(OUT)
def thornpatch():
    """클로리스가 지나간 자리에 남는 가시 한 무더기"""
    global TH; old=TH; TH=ramp('1c1226 3a2438 6e4458 b88a8c f4dccc')
    m=Model('thornpatch',64,64,seed=9); m.G('root',None,(0,0,0)); m.G('b','root',(0,0,0)); an={}
    m.C('knot','b',(-4,-1,-4),(8,3,8),bark(m,1.8))
    for i,(L,t) in enumerate(((30,4),(21,30),(24,26),(19,34),(23,28))):
        a=90*i+20; r=math.radians(a); d=0 if i==0 else 4; prick(m,f't{i}','b',(-d*math.sin(r),-1,-d*math.cos(r)),(-t,a,0),L,4 if i==0 else 3)
    m.anim=dict(grow=dict(length=.6,tracks={'b':{S:keys((0,.6,.01,.6),(.12,.8,1.3,.8),(.25,1.05,.9,1.05),(.36,1,1,1),(.6,1,1,1))}}),idle=dict(length=1,tracks={})); m.save(OUT); TH=old
def darkwings():
    """시든 클로리스의 날개. 가장자리가 해지고 구멍이 났다"""
    old=sky.PK,sky.GD,sky.MT,sky.Model; sky.PK=ramp('0c0812 24162e 40284c 5e4268 846484'); sky.MT=ramp('14101c 262030 3a2c44 e02c78 ff70a8'); sky.GD=ramp('4c0828 98104c e02c78 ff70a8')
    def make(n,*a,**k):
        m=old[3]('darkwings',*a,**k); C=m.C
        def cut(name,g,org,size,paint,infl=0,share=None):
            def q(f,x,y,w,h):
                v=paint(f,x,y,w,h); X=w-1-x if f=='south' else x
                near=any(paint(f,x+i,y+j,w,h) is None for i in(-2,0,2) for j in(-2,0,2) if 0<=x+i<w and 0<=y+j<h)
                return None if v is None or (near and (X*5+y*3)%11<5) or math.sin(X*.55+1)*math.sin(y*.5)>.86 else v
            C(name,g,org,size,q,infl,share)
        m.C=cut; return m
    sky.Model=make; sky.wings(); sky.PK,sky.GD,sky.MT,sky.Model=old
def fake_eyes():
    """가짜 시든 클로리스의 눈: 분홍 대신 청록으로 빛난다"""
    old={rgb('#'+a):rgb('#'+b) for a,b in zip('c0143c ff4468 ffc0c8'.split(),'1488a0 4ce8e0 d0fff8'.split())}
    # 얼굴 앞면에서만 바꾼다. 머리의 다른 빛은 그대로 둔다
    M=json.load(open(f'{OUT}/chloris3.json')); u,v=next(c['uv'] for c in M['cubes'] if c['name']=='head'); n=0
    for f in('chloris3','chloris3_glow'):
        im=Image.open(f'{OUT}/{f}.png').convert('RGBA')
        for y in range(v+16,v+32):
            for x in range(u+16,u+32):
                q=im.getpixel((x,y))
                if q[3] and q[:3] in old: im.putpixel((x,y),old[q[:3]]+(255,)); n+=1
        im.save(f'{OUT}/{f.replace("chloris3","chloris3_fake")}.png')
    assert n,'눈 색을 찾지 못함'; print('fake eyes',n)
if __name__=='__main__': thorn(); briar(); rootcage(); darkflower(); venom(); thornpatch(); darkwings(); fake_eyes()
