"""여명 교단의 새 싸움에 쓰는 것들: 고해소, 신의 심장이 든 유물, 날개 달린 거울, 단두대의 칼날, 물려받은 장비.
실행: python3 hall.py <결과 폴더>. 물려받은 장비는 flock.py의 결과를 읽으므로 그 뒤에 돌린다. 모두 보통 크기다."""
import sys,re,json
from dawn import *
hsh=lambda n:(lambda s:s-math.floor(s))(math.sin(n*127.1+11.7)*43758.5453)
still=dict(idle=dict(length=1,tracks={}))
RUBY=[rgb('#'+c) for c in 'ff2448 ff7a30 ffd040 ff4ca8 a448ff 3a58f0'.split()]
def pick(*a): a=[rgb(c) for c in a]; return a
TEX=dict(
 wood=lambda m:(lambda f,x,y,w,h: rgb('#2c1a20') if x%5==4 else rgb('#6c4438') if x%5==0 else m.r.choice(pick('#5a362e','#543230','#603c32'))),
 dark=lambda m:(lambda f,x,y,w,h: rgb('#3c2428') if x in(0,w-1) or y in(0,h-1) else rgb('#7c5040') if 3<abs(x-w/2+.5)+abs(y%14-6.5)<5 else m.r.choice(pick('#4a2c2a','#46282a','#502f2c'))),
 gold=lambda m:(lambda f,x,y,w,h: rgb('#ffe49c') if y==0 and h>2 else rgb('#9c5c18') if y==h-1 and h>3 else rgb('#ffd46c') if (x+y)%6==0 else m.r.choice(pick('#d89a34','#e2aa42'))),
 stone=lambda m:(lambda f,x,y,w,h: rgb('#a898a4') if y==h-1 and h>2 else m.r.choice(pick('#dccfcc','#e6dad4','#d4c6c6'))),
 cloth=lambda m:(lambda f,x,y,w,h: rgb('#e2aa42') if y>h-3 else rgb(('#4c1c50','#6c2c6c','#8c3c84','#6c2c6c')[x%4])),
 roof=lambda m:(lambda f,x,y,w,h: rgb('#28203c') if (x+y//5%2*4)%8==7 or y%5==4 else m.r.choice(pick('#4c3f6c','#544876','#463a64'))))
def put(m,group,kind,rows):
    """가운데 자리와 크기로 적은 상자들. 1보다 얇은 것은 1로 하고 부풀림으로 맞춘다"""
    p=TEX[kind](m)
    for x,y,z,w,h,d in rows:
        s=[max(1,round(q)) for q in(w,h,d)]; infl=max(-.4,min(0,min((q-r)/2 for q,r in zip((w,h,d),s))))
        m.C(f'{group}_{kind}{len(m.cubes)}',group,(x-s[0]/2,y-s[1]/2,z-s[2]/2),tuple(s),p,infl,share=f'{kind}')
def booth():
    """문이 앞(-Z)을 본다. 폭 44, 깊이 34, 처마 높이 52, 십자가 끝 96"""
    m=Model('booth',512,512,seed=5); G=m.G; G('root',None,Z)
    put(m,'root','wood',[(-19,27,0,4,50,30),(19,27,0,4,50,30),(0,27,14,40,50,3),(0,52,0,44,4,34),(-13.5,24,-14,3,44,3),(13.5,24,-14,3,44,3),(0,57,-15.6,30,8,2),(0,64,-15.4,18,7,2)])
    put(m,'root','dark',[(-21.3,26,0,1,34,20),(21.3,26,0,1,34,20),(-17,27,-14.6,5,40,1.4),(17,27,-14.6,5,40,1.4)])
    put(m,'root','stone',[(0,1.5,0,50,3,40),(0,.8,-23,34,1.6,8)])
    put(m,'root','gold',[(s*21,27,z,3,52,3) for s in(-1,1) for z in(-16,15)]+[(0,47.5,-16,29,2,2.4)]+[(s*13.6,24,-16,1.6,46,2) for s in(-1,1)]+[(s*21,57,-16,4,8,4) for s in(-1,1)]+[(s*21,63,-16,2,5,2) for s in(-1,1)]+[(0,88,-14,2.6,18,2.6),(0,90,-14,11,2.6,2.6),(0,54.4,-18.2,46,2,2)])
    for s in(-1,1): G(f'gb{s}','root',(s*13,66,-18.4),(0,0,-s*30)); put(m,f'gb{s}','gold',[(s*13,66,-18.4,32,2,2)])
    put(m,'root','roof',[(0,55.5+i*3,0,48-i*5,3,37-i*.6) for i in range(9)])
    put(m,'root','cloth',[(-10,40,-13,7,14,1.4),(10,40,-13,7,14,1.4),(0,45,-13,26,5,1.4)])
    # 안: 비었을 때는 어둡고, 구한 신도가 들어가면 촛불빛이 가득하다
    G('empty','root',Z); m.C('in0','empty',(-17,3,11),(34,44,1),lambda f,x,y,w,h: rgb('#1c1020'))
    G('lit','root',Z); m.C('in1','lit',(-17,3,10.8),(34,44,1),lambda f,x,y,w,h: lit(rgb(('#ffc860','#ffd88c','#ffb84c')[int(hsh(x*7+y*3)*3)])))
    def rose(bright):
        def p(f,x,y,w,h):
            if f!='north': return None
            a,b=x-11.5,y-11.5; d=math.hypot(a,b); t=(math.atan2(a,b)/TAU+1)*8%1
            if d>11.7: return None
            c=rgb('#ffe49c') if d>10.6 or abs(d-4)<.6 or d>4 and abs(t-.5)>.5-.5/d else rgb('#fff0b0') if d<4 else RUBY[int((math.atan2(a,b)/TAU+1)*8+.001)%6]
            return lit(c) if bright else tuple(int(q*.42) for q in c)
        return p
    m.C('rose0','empty',(-12,51,-18.8),(24,24,0),rose(0)); m.C('rose1','lit',(-12,51,-18.9),(24,24,0),rose(1))
    for s in(-1,1):
        m.C(f'cd{s}','root',(s*21-1,65.5,-17),(2,3,2),lambda *a: rgb('#fff2e0'),share='cd')
        m.C(f'fl{s}','lit',(s*21-1,68.5,-17),(2,4,2),lambda f,x,y,w,h: lit(rgb('#fff0a0' if y<2 else '#ffb03c')),share='fl')
    # 문: 경첩은 왼쪽. 위쪽은 십자 격자창
    G('door','root',(-12,3,-15.4)); A=lambda r:[(-12+q[0],3+q[1],-15.4+q[2],*q[3:]) for q in r]
    put(m,'door','wood',A([(12,13,0,24,22,2.4),(2,33,0,4,20,2.4),(22,33,0,4,20,2.4),(12,43,0,24,3,2.4)]))
    put(m,'door','gold',A([(12,24.5,-.6,24,1.8,2.4),(12,13,-1.4,13,1.6,1),(12,13,-1.4,1.6,16,1),(21,22,-2.4,2.4,2.4,2.4),(12,33.5,0,1.2,17,1.4),(12,33.5,0,16,1.2,1.4)]))
    m.C('lattice','door',(-8,27,-15.4),(16,18,0),lambda f,x,y,w,h: (rgb('#e2aa42') if (x+y)%5==0 or (x-y)%5==0 else None) if f in('north','south') else None)
    # 싸움이 시작되기 전에는 쇠사슬과 자물쇠로 잠겨 있다
    G('chain','root',(0,22,-18.4))
    def link(f,x,y,w,h):
        if f not in('north','south'): return None
        for d in(1,-1):
            t=(x-w/2+.5)*d/13; g=h/2-.5+13*t; q=(x if d>0 else w-1-x)
            if abs(y-g)<1.7 and -1<=t<=1: return rgb('#ffd870') if (q//2)%2 else rgb('#c8902c')
        return None
    m.C('links','chain',(-13,11,-18.6),(26,28,0),link)
    m.C('lock','chain',(-4,19,-20),(8,7,3),lambda f,x,y,w,h: rgb('#4c2c18') if f=='north' and x in(3,4) and 1<y<6 else rgb('#f0b844') if (x+y)%5 else rgb('#ffd870'))
    m.C('bow','chain',(-3.5,26,-19),(7,5,1),lambda f,x,y,w,h: None if f in('north','south') and 1<x<5 and y>1 else rgb('#e8dcd0'))
    m.anim=still; m.save(OUT)
def relic():
    m=Model('relic',256,128,seed=5); m.G('root',None,Z)
    put(m,'root','stone',[(0,2,0,30,4,30),(0,6,0,22,4,22),(0,15,0,12,14,12),(0,23.5,0,20,3,20)]); put(m,'root','gold',[(0,9,0,14,2,14),(0,21,0,15,2,15),(0,25.6,0,16,1.4,16)])
    m.G('cage','root',(0,26,0)); put(m,'cage','gold',[(a*6.6,36,b*6.6,1.4,20,1.4) for a in(-1,1) for b in(-1,1)]+[(0,46.6,0,16,1.6,16),(0,49,0,10,3,10),(0,52,0,5,3,5),(0,57,0,1.6,8,1.6),(0,58,0,6,1.6,1.6)])
    # 유리는 모서리의 빛줄기만 보인다
    m.C('glass','cage',(-6,27,-6),(12,19,12),lambda f,x,y,w,h: None if f in('up','down') else lit(rgb('#bfe4ff')) if x in(1,2) and 2<y<12 or (x+y) in(w+3,) else None)
    m.anim=still; m.save(OUT)
def edge(x,y):
    """거울 안쪽 테두리까지의 거리. 0보다 작으면 유리다"""
    x=abs(x); return math.hypot(x+11,y-34)-22 if y>34 else math.hypot(x,y-18)-11 if y<18 else x-11
def frame(x,y):
    X=abs(x); d=edge(x,y); s=math.hypot(x,y-60); t=(math.atan2(x,y-60)/TAU*12+24)%1; ray=5.2+4.6*(1-abs(t if t<.5 else 1-t)*2.6); q=math.hypot(x,y-.5)
    if s<3: return '#ff98a8' if s<1.4 else '#e02c50'
    if s<5.2: return '#ffe49c'
    if s<ray and y>57: return '#f4b840'
    if y>66 and (X<1 and y<78 or 72<y<74 and X<4): return '#ffe08c'
    if q<2.6: return '#c0dcff' if X+abs(y-1)<1.4 else '#3c78e8'
    if q<4.2: return '#ffe49c'
    if y<-3 and X<2.6+(y+3)*.55: return '#e0a03c'
    if 0<=d<1: return '#8c5a24'
    if 1<=d<2.8: return '#f0b844' if (y//2+(x>0))%4 else '#ffe08c'
    if 2.8<=d<3.6: return '#a86c28'
    if 3.6<=d<5: return '#ffd470'
    for f in(10,24,38,50):
        a=rad(f); r=math.hypot(X+11-28.4*cs(a),y-34-28.4*sn(a))
        if r<2.2: return '#fff0c0' if r<1 else '#e8a838'
    for a,b,r in((17,27,2.6),(17.4,20.6,2),(14.6,9.4,2.4),(10,5,2)):
        if math.hypot(X-a,y-b)<r: return '#8c5a24' if math.hypot(X-a,y-b)<r*.45 else '#f0b844'
def arch(name,deep,sky,hot,gold):
    """날개 달린 고딕 거울. 눈(eye)은 쏘기 직전에만 보인다"""
    m=Model(name,256,256,seed=8); G=m.G; C=m.C; G('root',None,Z); G('s','root',(0,30,0)); mixc=lambda a,b,k: tuple(int(a[i]+(b[i]-a[i])*k) for i in range(3)); deep,sky,hot,gold=map(rgb,(deep,sky,hot,gold))
    def fr(f,x,y,w,h):
        c=frame(x-w/2+.5,78-y) if f in('north','south') else None
        return tuple(int(a*b/255) for a,b in zip(rgb(c),gold)) if c else None
    C('frame','s',(-24,-8,-2),(48,87,4),fr)
    def pane(f,x,y,w,h):
        X,Y=x-w/2+.5,57-y
        if f!='north' or edge(X,Y)>.4: return None
        r=math.hypot(X,Y-26); a=math.atan2(X,Y-26); c=mixc(sky,deep,max(0,min(1,(Y-7)/46))**.7)
        if (0.5+.5*cs(a*12))**6*max(0,1-abs(r-14)/14)>.45: c=mixc(c,hot,.3)
        # 멀리 비친 신: 후광과 여섯 날개
        g=abs(X)<2.2 and 14<Y<34 or math.hypot(X,Y-36)<3 or 5<math.hypot(X,Y-37)<6.2 or 0<abs(X)-1.5<9 and any(abs(Y-(k+abs(X)*s))<1.5-abs(X)*.08 for k,s in((28,.9),(25,.1),(21,-.7)))
        if g: c=mixc(c,(255,250,232),.7)
        if (X+Y*.8)%64<3 or 5<(X+Y*.8)%64<6: c=mixc(c,(255,255,255),.35)
        return lit(c)
    C('glass','s',(-12,-7,-1),(24,65,0),pane)
    G('eye','s',(0,26,-1.4))
    def eye(f,x,y,w,h):
        if f!='north': return None
        X,Y=(x-10)/10.6,(y-9)/10.6; lid=.82*max(0,1-X*X)**.75
        if abs(Y)<lid: r=math.hypot(X,Y); return lit((255,255,255) if r<.14 or abs(X)<.05 and r<.36 else deep if .36<r<.44 else hot if r<.4 else (255,250,238))
        return lit(hot) if abs(Y)<lid+.13 or abs(Y)<lid+.36 and x%4==2 else None
    C('eye','eye',(-10,17,-1.6),(21,19,0),eye)
    for s,n in((1,'wr'),(-1,'wl')):
        G(n,'s',(s*12.5,33,1.5))
        for row,(cnt,L,W,a0,st,oz) in enumerate(((8,25,8,-34,14,0),(7,16,7,-40,16,-.8),(6,9,6,-36,18,-1.7))):
            for i in range(cnt):
                l=round(L-(abs(i-5)*1.6 if row==0 else abs(i-4) if row==1 else 0)); a=a0+i*st; g=f'{n}{row}_{i}'; at=(s*(12.5+i*.4),33+i*1.1,1.5+oz-i*.1)
                G(g,n,at,(0,0,s*(a+90))); tint=(FEA if row else FEA)
                C(g,g,(at[0]-W/2,at[1]-l,at[2]),(W,l,0),(lambda q:(lambda f,x,y,w,h: (lambda c: c and lit(tuple(int(u*v/255) for u,v in zip(c[:3],mixc(gold,(255,255,255),.5)))))(q(f,x,y,w,h))))(feather(m,i,l,W,tint)),share=f'f{row}{l}')
    m.anim=still; m.save(OUT)
def blade():
    """단두대의 칼날: 위아래가 뾰족한 스테인드글라스. 장미창과 물결 납틀, 금 테두리와 날개 장식"""
    m=Model('blade',256,128,seed=8); m.G('root',None,Z); BH=96
    bw=lambda y:(lambda t:16*(t/.66)**.86 if t<.66 else 16*cs((t-.66)/.34*math.pi/2)**.62)(max(0,min(1,y/BH)))
    def p(f,X,Y,w,h):
        if f not in('north','south'): return None
        x=X-w/2+.5; y=109.5-Y; a=abs(x)
        if y>BH: return GO[4] if a<1 or 104<y<107 and a<4 or math.hypot(x,y-99)<2.6 else None
        W=bw(y); e=W-a
        if e<0:
            # 어깨의 금빛 날개
            for j in range(4):
                an=.3+j*.27; ox=a-bw(63+j*3.6)+1.5; oy=y-63-j*3.6; u=(ox*cs(an)+oy*sn(an))/(13-j*1.4); v=-ox*sn(an)+oy*cs(an)
                if 0<u<1 and -1.9+u*2.4<v<1.9-u*1.2: return lit(GO[4]) if v>.6 else GO[3]
            return None
        ry=y-66; rr=math.hypot(x,ry); th=math.atan2(x,ry); pet=rr<10.4; wave=y+a*1.5+1.6*sn(a*.7)
        lead=(abs(rr-10)<.8 or abs(rr-3.4)<.55 or rr>3.4 and abs((th/TAU*8+8)%1-.5)*rr*.78>rr*.39-.45) if pet else wave%10<.95 or a<.5 and y<54 or abs(a-W*.52)<.45 and y<56
        if e<2.2 and y<63: return lit((255,255,255))
        if e<1.7 and y>=63: return lit(GO[4])
        if lead: return GO[4]
        cell=40+int(th/TAU*8+8.5)%8 if pet else int(wave//10)*4+(x>0)+(a>W*.52)*2; k=.75+.35*hsh(cell*7+X*3+Y*7)
        return lit(tuple(min(255,int(q*k)) for q in GLASS_[int(hsh(cell*13+3)*7)]))
    m.C('b','root',(-30,0,-1),(60,110,2),p); m.anim=still; m.save(OUT)
GLASS_=[rgb('#'+c) for c in '5a3cf0 c02cc8 f0a820 2c50e0 8c2ce8 18a878 e07818'.split()]
KEEP=dict(candle=lambda c:re.match(r'^(item|if\d)$',c['group']),knight=lambda c:c['group']=='shield',bell=lambda c:re.match('^(item|gong|clap)$',c['group']),choir=lambda c:re.match('^pg',c['group']),confessor=lambda c:c['group']=='item2',martyr=lambda c:re.match('^tr',c['name']))
def gear():
    """신도가 들고 있던 것만 남긴 모델. 그림은 신도의 것을 그대로 쓴다"""
    for k,want in KEEP.items():
        v=json.load(open(f'{OUT}/{k}.json')); cubes=[c for c in v['cubes'] if want(c)]; ps={g['name']:g for g in v['groups']}
        used={c['group'] for c in cubes}; lo=[min(c['org'][i] for c in cubes) for i in range(3)]; hi=[max(c['org'][i]+c['size'][i] for c in cubes) for i in range(3)]; mid=[(a+b)/2 for a,b in zip(lo,hi)]
        shift=lambda q:[round(a-b,3) for a,b in zip(q,mid)]
        groups=[dict(name='root',parent=None,pivot=[0,0,0],rot=[0,0,0])]+[dict(name=g,parent='root',pivot=shift(ps[g]['pivot']),rot=ps[g]['rot'] if g!='item2' else [0,0,0]) for g in ps if g in used]
        json.dump(dict(tw=v['tw'],th=v['th'],groups=groups,cubes=[dict(c,org=shift(c['org'])) for c in cubes],anim=still),open(f'{OUT}/gear_{k}.json','w'))
if __name__=='__main__':
    booth(); relic(); blade(); gear()
    arch('arch','#2c3878','#a8c8f0','#ffd060','#ffffff'); arch('arch_blue','#0c1c54','#3c78d8','#6cb8ff','#c8dcff'); arch('arch_red','#3c0a1c','#b8303c','#ff6448','#e89a90')
