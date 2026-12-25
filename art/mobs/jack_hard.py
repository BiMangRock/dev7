"""미친 광대 잭 하드의 소품: 불타는 고리, 서커스 공, 거울, 인형 줄을 쥔 손, 찢어진 초대장. 실행: python3 jack_hard.py <결과 폴더>
공만 보통 크기, 나머지는 두 배 촘촘하다 (게임에서는 0.5배)."""
import sys,os,math
from boxkit import *
from jack import RD,BU,PL,IV,GO,ST,K,FIRE
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'; os.makedirs(OUT,exist_ok=True); sn=math.sin; cs=math.cos
still=dict(idle=dict(length=1,tracks={}))
def hoop():
    """바깥 반지름 48 (게임에서 1.5칸). 불꽃은 입자로 그린다"""
    m=Model('hoop',128,64,seed=3); m.G('root',None,(0,0,0)); m.G('ring','root',(0,48,0)); n=20; r=45
    for i in range(n):
        a=360/n*i; g=f's{i}'; A=math.radians(a); at=(-r*sn(A),48+r*cs(A),0); m.G(g,'ring',at,(0,0,a)); q=i%2
        m.C(g,g,(at[0]-7.5,at[1]-3,-3),(15,6,6),lambda f,x,y,w,h,q=q: cl(GO,3) if x in(0,w-1) else cl(RD if q else IV,round(2.8+SH[f]*.6)),0,share=f'h{q}')
        m.C(g+'f',g,(at[0]-2,at[1]+2.5,-2),(4,4,4),lambda f,x,y,w,h: lit(cl(FIRE,3+(x+y)%2)),0,share='hf')
    m.anim=still; m.save(OUT)
def ball():
    """반지름 18. 빨강, 하양 조각에 금색 띠와 별"""
    m=Model('ball',256,256,seed=3); R=18; m.G('root',None,(0,0,0)); m.G('ball','root',(0,R,0)); m.r.seed(3)
    def paint(org,size):
        W,H,D=size
        def p(f,x,y,w,h):
            X,Y,Z={'north':(org[0]+W-1-x+.5,org[1]+H-1-y+.5,org[2]),'south':(org[0]+x+.5,org[1]+H-1-y+.5,org[2]+D),'east':(org[0]+W,org[1]+H-1-y+.5,org[2]+D-1-x+.5),'west':(org[0],org[1]+H-1-y+.5,org[2]+x+.5),'up':(org[0]+W-1-x+.5,org[1]+H,org[2]+D-1-y+.5),'down':(org[0]+W-1-x+.5,org[1],org[2]+D-1-y+.5)}[f]
            Y-=R; r=math.sqrt(X*X+Y*Y+Z*Z); e=math.degrees(math.asin(Y/r)); a=math.degrees(math.atan2(X,Z))%360; i=2.8+SH[f]*.35+m.n(.1)*.4
            if abs(e)>62: return cl(GO,round(i+.3))
            if abs(e)<13:
                q=a%45-22.5; return cl(GO,round(i+.6)) if abs(q)/9+abs(e)/9<1 else cl(PL,round(i-.3))
            if abs(e)<17: return cl(GO,round(i))
            return cl(RD if int(a//30)%2 else IV,round(i))
        return p
    k=0
    for d in((15,9,6),(15,6,9),(9,15,6),(6,15,9),(9,6,15),(6,9,15),(12,12,7),(12,7,12),(7,12,12),(17.5,5,5),(5,17.5,5),(5,5,17.5)):
        o=(-d[0],R-d[1],-d[2]); z=tuple(int(2*q) for q in d); m.C(f'b{k}','ball',o,z,paint(o,z)); k+=1
    m.anim=still; m.save(OUT)
def mirror():
    """유리 자리는 비워 둔다 (가로 56, 세로 108, 바닥에서 10). 비친 모습은 게임이 그린다"""
    m=Model('mirror',256,256,seed=3); G=m.G; C=m.C; G('root',None,(0,0,0)); G('fr','root',(0,0,0))
    fr=lambda f,x,y,w,h: cl(GO,round(2.6+SH[f]*.6+(1 if x==1 else 0)-(1 if x==w-1 else 0))) if (y//6+x//4)%2 or f in('up','down') else cl(RD,round(2.4+SH[f]*.6))
    for s in(-1,1): C(f'side{s}','fr',(28 if s>0 else -36,6,-4),(8,116,8),fr,0,share='sd'); C(f'foot{s}','fr',(s*32-7,0,-12),(14,6,24),lambda f,x,y,w,h: cl(PL,round(2.5+SH[f]*.6+(y==0)*1)),0,share='ft'); C(f'orb{s}','fr',(s*32-6,120,-6),(12,12,12),lambda f,x,y,w,h: cl(GO,round(2.8+SH[f]*.5+(1.4 if (x in(2,3) and y in(2,3)) else 0)-(y>9)*.9)),0,share='ob')
    C('low','fr',(-28,4,-4),(56,6,8),fr); C('top','fr',(-28,118,-4),(56,8,8),fr); C('back','fr',(-29,9,2),(58,110,1),lambda f,x,y,w,h: cl(PL,round(1.8+((x+y)%8==0)*.8)))
    # 꼭대기의 웃는 가면: 반은 빨강, 반은 파랑
    g=["..kkkkkkkk..",".krrrrbbbbk.","krrrrrbbbbbk","krkkrrbbkkbk","krryrrbbybbk","krrrrrbbbbbk","kwrrrrbbbbwk","krwwwwwwwwbk",".krwkwkwkbk.","..kwwwwwwk..","...kkkkkk..."]
    d=dict(k=PL[0],r=RD[3],b=BU[3],y=lit(GO[4]),w=IV[4]); C('mask','fr',(-12,120,-7),(24,22,4),lambda f,x,y,w,h: d.get(g[y//2][x//2]) if f in('north','south') else None)
    C('maskb','fr',(-9,123,-6),(18,16,3),lambda f,x,y,w,h: PL[1])
    m.anim=still; m.save(OUT)
def hand():
    """천장에서 내려오는 커다란 흰 장갑이 십자 막대를 쥐고 있다"""
    m=Model('puppet',256,128,seed=3); G=m.G; C=m.C; G('root',None,(0,0,0)); G('bar','root',(0,2,0)); G('hand','root',(0,6,0))
    wd=lambda f,x,y,w,h: cl(GO,3) if (x if w>h else y) in(0,1,max(w,h)-1,max(w,h)-2) else cl(WOOD,round(2.2+SH[f]*.5+m.n(.3)*.6))
    C('bar1','bar',(-32,0,-2),(64,4,4),wd); C('bar2','bar',(-2,0,-24),(4,4,48),wd)
    gl=lambda f,x,y,w,h: cl(IV,round(3.9+SH[f]*.5-(x==w-1)*.6))
    C('palm','hand',(-11,8,-10),(22,14,20),gl); C('cuff','hand',(-13,22,-12),(26,6,24),lambda f,x,y,w,h: cl(IV if (x//2)%2 else GO,round(3+SH[f]*.5))); C('sleeve','hand',(-10,28,-9),(20,40,18),lambda f,x,y,w,h: cl(RD if (y//5)%2 else PL,round(2.6+SH[f]*.7)))
    for i in range(4): x=-8+i*5.4; C(f'fa{i}','hand',(x-2.5,-2,-15),(5,12,5),gl,0,share='fa'); C(f'fb{i}','hand',(x-2.5,-5,-13),(5,4,12),gl,0,share='fb')
    C('thumb','hand',(-3,-4,8),(6,14,5),gl)
    m.anim=dict(idle=dict(length=2,tracks=dict(bar=dict(rotation=[[0,0,0,-7],[.5,6,0,0],[1,0,0,7],[1.5,-6,0,0],[2,0,0,-7]])))); m.save(OUT)
def ticket():
    m=Model('ticket',128,64,seed=3); m.G('root',None,(0,0,0)); m.G('t','root',(0,12,0)); tear=[3,4,6,5,3,2,4,6,7,5,4,2,1,3,5,6,4,3,5,7,6,4,3,2,4,5]
    tent=["......r......",".....rrr.....","....rrwrr....","...rrwwwrr...","..rrwwrwwrr..",".rrwwrrrwwrr.","rrwwrrrrrwwrr","gggggggggggg.".replace('.','g'),".rwrwkkkwrwr.",".rwrwkkkwrwr.",".rwrwkkkwrwr."]
    d=dict(r=RD[2],w=IV[5],g=GO[3],k=PL[0])
    def p(f,x,y,w,h):
        if f not in('north','south'): return None
        X=x if f=='north' else w-1-x
        if X>w-1-tear[y%26]: return None
        if X>w-3-tear[y%26]: return cl(IV,2)
        if y in(0,h-1) or X==0: return cl(FIRE,1) if (X*3+y)%5 else lit(FIRE[3])
        if y in(2,h-3) or X==2: return GO[2]
        if f=='north':
            if 0<=y-7<11 and 0<=X-5<13 and tent[y-7][X-5]!='.': return d[tent[y-7][X-5]]
            if X>21 and y in(7,8,11,14,17) and (X+y)%7 and X<w-10: return PL[1]
            if X>21 and y==18 and X%3==0: return RD[2]
        return cl(IV,3-((X*5+y*3)%17==0)-((X+y*2)%23==0))
    m.C('t','t',(-22,-1,-.5),(44,26,1),p); m.anim=still; m.save(OUT)
if __name__=='__main__': hoop(); ball(); mirror(); hand(); ticket()
