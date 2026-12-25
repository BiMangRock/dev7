"""클로리스의 꽃가루 네 가지: 던지는 주머니 모델과 구름 알갱이 그림. 실행: python3 powders.py <결과 폴더>
주머니는 두 배 촘촘하다 (게임에서는 0.5배로 그린다). 알갱이 그림은 16x16 네 칸: 큰 뭉치, 작은 뭉치, 무늬, 티끌."""
import sys,os,math
from boxkit import *
from PIL import Image
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'; os.makedirs(OUT,exist_ok=True); R='rotation';P='position';S='scale'
LF=ramp('1d4a2a 2c6b38 43904a 68b45c 9bd37a cdeea4')
# 이름: 주머니 색(어두움에서 밝음), 꽃잎 색, 무늬 색, 주머니 앞뒤의 무늬 10x9
KINDS=dict(
 sleep=('1c2c74 2f4cae 4f78dc 84aaf6 c4dcff','2a3c8c 5a7ce0 a4c4ff e8f2ff','fff6c0',['..........','...###....','..###.....','.###......','.###......','.####..#..','..######..','...####...','..........']),
 tickle=('a8681c dc9c24 f8c83c ffe47c fff6c4','c4447c f078a8 ffaccc ffe4f0','ff5c94',['.......#..','......##..','....####..','...####...','..#####...','..####....','..##......','.#........','..........']),
 ember=('6c1c0c a8340c e46414 ff9c34 ffd484','8c2008 e04c10 ff8c2c ffe08c','fff08c',['....#.....','....##....','...###....','..####.#..','..######..','.###.####.','.##...###.','..##.###..','..........']),
 mirage=('34145c 5c2494 8c44cc bc80f0 e8ccff','54208c a050e0 d49cff f8ecff','9cfff0',['..........','...####...','.##....##.','##..##..##','#..####..#','##..##..##','.##....##.','...####...','..........']))
smooth=lambda a,b,t:(lambda k:k*k*(3-2*k))(max(0,min(1,(t-a)/(b-a))))
def pouch(name):
    body,pet,ink,rows=KINDS[name]; k=ramp(body); pk=ramp(pet); g=lit(rgb('#'+ink)); m=Model('pouch_'+name,128,128,seed=7)
    m.G('root',None,(0,0,0)); m.G('bag','root',(0,9,0)); m.G('ruff','bag',(0,16,0))
    def skin(f,x,y,w,h):
        if f in('north','south') and w==10 and h==10:
            r=y; c=x
            if 0<=r<9 and 0<=c<10 and rows[r][c]=='#': return g
        return cl(k,round(3.1-2.3*y/max(1,h)-(abs(x+.5-w/2)>w/2-1.4)*.7+m.n(.25)*.8)) if f not in('up','down') else cl(k,3 if f=='up' else .6)
    m.C('bag_a','bag',(-5,2,-7),(10,10,14),skin); m.C('bag_b','bag',(-7,2,-5),(14,10,10),skin); m.C('bag_c','bag',(-6,1,-6),(12,12,12),skin)
    m.C('bag_d','bag',(-4.5,0,-4.5),(9,15,9),lambda f,x,y,w,h: cl(k,round(3.6-2.8*y/h)))
    m.C('tie','bag',(-3.5,15,-3.5),(7,2,7),lambda f,x,y,w,h: cl(LF,1+(x+y)%3),.3)
    # 입구에 벌어진 꽃잎 두 겹
    for q,(n,W,L,t) in enumerate(((7,7,9,50),(5,6,8,20))):
        for i in range(n):
            a=360/n*i+q*36; r=math.radians(a); n_=f'r{q}_{i}'; at=(-2.4*math.sin(r),16.5,-2.4*math.cos(r)); m.G(n_,'ruff',at,(-t,a,0))
            def p(f,X,Y,w,h,W=W):
                y=h-1-Y; T=(y+.5)/h; hw=(min(1,.45+.7*smooth(0,.5,T))*math.sqrt(max(0,1-max(0,(T-.6)/.4)**2.4)))*W/2
                return None if abs(X+.5-w/2)>hw else cl(pk,round((0 if hw-abs(X+.5-w/2)<1 or T>.9 else .8+2.4*T)))
            m.C(n_,n_,(at[0]-W/2,16.5,at[2]),(W,L,0),p,.1,share=f'ruff{q}')
    # 묶은 자리에서 늘어진 넝쿨과 잎
    for s in(-1,1):
        m.G(f'v{s+1}','bag',(s*3.5,16,-3.6),(8,0,s*14)); m.C(f'v{s+1}',f'v{s+1}',(s*3.5-.5,8,-4.1),(1,8,1),lambda f,x,y,w,h: cl(LF,1.6+y%3)); m.C(f'vl{s+1}',f'v{s+1}',(s*3.5-2,4,-3.7),(4,5,0),lambda f,x,y,w,h: cl(LF,2.4+(x in(1,2))) if abs(x-1.5)<(1,2,2,2,1)[y] else None,.05,share='vl')
    if name=='ember':   # 갈라진 틈으로 불빛이 샌다
        for s in(-1,1): m.C(f'crack{s+1}','bag',(s*7.2-.5,2,-4),(1,9,8),lambda f,x,y,w,h: g if f in('east','west') and (x*3+y*2)%7==0 else None)
    if name=='tickle':  # 솜털
        for i in range(8): a=math.radians(45*i+20); m.G(f'fz{i}','bag',(-7*math.sin(a),7,-7*math.cos(a)),(0,45*i+20,0)); m.C(f'fz{i}',f'fz{i}',(-7*math.sin(a)-2.5,4,-7*math.cos(a)-1.4),(5,6,0),lambda f,x,y,w,h: rgb('#fffbe8') if (x+y)%2==0 and abs(x-2)+abs(y-2.5)<3.4 else None,.05,share='fz')
    if name=='sleep':   # 달 장식
        m.G('moon','bag',(0,30,0)); m.C('moon','moon',(-3,27,-.5),(6,6,1),lambda f,x,y,w,h: g if f not in('north','south') or ['.####.','##....','##....','##....','##...#','.####.'][y][x if f=='north' else w-1-x]=='#' else None)
    if name=='mirage':  # 똑같이 생긴 작은 주머니 둘이 겹쳐 떠다닌다
        for s in(-1,1): m.G(f'tw{s+1}','root',(s*14,14,2)); m.C(f'tw{s+1}',f'tw{s+1}',(s*14-3,11,-1),(6,6,6),lambda f,x,y,w,h: g if f=='north' and y in(2,3) and x in(2,3) else cl(k,3.4-y*.4) if (x+y)%2==0 else None,share='tw')
    TAU=2*math.pi; wv=lambda L,fn,n=12:[[round(q*L/n,3)]+[round(v,2) for v in fn(TAU*q/n)] for q in range(n+1)]
    sn=math.sin; idle={'root':{R:wv(3,lambda u:(0,10*sn(u),0)),P:wv(3,lambda u:(0,1.2*sn(u),0))},'bag':{R:wv(3,lambda u:(3*sn(u),0,5*sn(u+1)))},'ruff':{S:wv(3,lambda u:(1+.06*sn(u),1,1+.06*sn(u)))}}
    if name=='mirage':
        for s in(-1,1): idle[f'tw{s+1}']={P:wv(3,lambda u:(s*1.5*sn(u),2*sn(u+s),0))}
    if name=='sleep': idle['moon']={R:wv(3,lambda u:(0,40*sn(u),0)),P:wv(3,lambda u:(0,sn(u+2),0))}
    m.anim=dict(idle=dict(length=3,tracks=idle),fly=dict(length=.8,tracks={'bag':{R:[[0,0,0,0],[.8,-360,0,0]]},'ruff':{S:[[0,1.15,1,1.15],[.8,1.15,1,1.15]]}})); m.save(OUT)
    # 구름 알갱이
    im=Image.new('RGBA',(64,16)); hx=lambda c,a=255: tuple(int(255*v) if isinstance(v,float) else int(v) for v in c[:3])+(a,)
    px=lambda c,a=255: tuple(int(c[i:i+2],16) for i in(0,2,4))+(a,)
    cs=body.split(); import random; rnd=random.Random(name)
    for ox,r in((0,7.4),(16,5)):
        blobs=[(8+rnd.uniform(-2.4,2.4)*r/7,8+rnd.uniform(-2.4,2.4)*r/7,r*rnd.uniform(.5,.72)) for _ in range(6)]
        for y in range(16):
            for x in range(16):
                d=max((q[2]-math.hypot(x+.5-q[0],y+.5-q[1])) for q in blobs)
                if d>0: im.putpixel((ox+x,y),px(cs[4] if d>2 and y<8 else cs[3] if d>1 else cs[2],190 if d>1 else 120))
    for y,row in enumerate(rows):
        for x,c in enumerate(row):
            if c=='#': im.putpixel((32+3+x,3+y),px(ink))
    for x,y in((7,6),(6,7),(7,7),(8,7),(7,8)): im.putpixel((48+x,y),px(cs[4] if (x,y)!=(7,7) else 'ffffff'))
    im.save(f'{OUT}/powder_{name}.png')
if __name__=='__main__': [pouch(n) for n in KINDS]
