"""여명 교단의 모델, 그림, 이펙트 그림, 예배당을 모드에 넣는다. 실행: python3 export_dawn.py <결과 폴더>
먼저 dawn.py, flock.py, rites.py, hall.py를 이 차례대로 같은 결과 폴더로 실행해 둔다."""
import json,math,os,re,sys
from PIL import Image
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'
RES=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../../1.20.1/src/main/resources')
ASSETS=f'{RES}/assets/levelzombies'; TEX=f'{ASSETS}/textures/entity'
# 게임은 옆면을 어둡게 그려서 하얀 옷이 잿빛이 된다. 제 색을 이만큼 더해 은은하게 빛나게 한다.
SHINE=.07
# 빛나는 곳은 바탕과 빛이 더해져 하얗게 날아가지 않게 둘로 나눈다.
BASE,GLOW=.48,.5
def skin(name,to,much=SHINE):
    base=Image.open(f'{OUT}/{name}.png').convert('RGBA'); glow=Image.open(f'{OUT}/{name}_glow.png').convert('RGBA')
    a,b=base.load(),glow.load()
    # 깃털에 하나씩 뚫린 구멍은 게임에서 검은 점으로 보이므로 옆의 색으로 메운다.
    around=lambda x,y: [(x-1,y),(x+1,y),(x,y-1),(x,y+1)]
    for x,y in [(x,y) for y in range(1,base.height-1) for x in range(1,base.width-1) if not a[x,y][3] and all(a[q][3] for q in around(x,y))]: a[x,y]=a[x-1,y]; b[x,y]=b[x-1,y]
    for y in range(base.height):
        for x in range(base.width):
            if not a[x,y][3]: continue
            if b[x,y][3]: a[x,y]=tuple(int(v*BASE) for v in a[x,y][:3])+(a[x,y][3],); b[x,y]=tuple(int(v*GLOW) for v in b[x,y][:3])+(b[x,y][3],)
            else: b[x,y]=tuple(int(v*much) for v in a[x,y][:3])+(255,)
    base.save(f'{TEX}/{to}.png'); glow.save(f'{TEX}/{to}_glow.png')
def model(name,to,change=None):
    m=json.load(open(f'{OUT}/{name}.json'))
    if change: change(m)
    for key in('tex','glow'): m.pop(key,None)
    m['smooth']=True
    for c in m['cubes']: c['org']=[round(v,3) for v in c['org']]
    json.dump(m,open(f'{ASSETS}/mob_models/{to}.json','w'),separators=(',',':'))
# ---- 신의 날갯짓: 0.8초에 맞는 gust와, 오므렸던 날개를 한 번에 활짝 펴는 dawn ----
def flaps(m):
    A=m['anim']; copy=lambda n,L: dict(length=L,tracks={k:v for k,v in A[n]['tracks'].items() if not re.match(r'(w[abc][lr]|body$|fig$)',k)})
    def wings(T,f):
        for n,w in enumerate(('wa','wb','wc')):
            for j in range(3):
                for s,d in(('r',1),('l',-1)): T[w+s+('','2','3')[j]]=dict(rotation=[[round(t,3),x,round(y*d,2),round(z*d,2)] for t,x,y,z in f(n,j)])
    def flap(n,j):
        d=n*.035+j*.045
        if j: return [(0,0,0,0),(.5+d,0,-13,7-3*j),(.66+d,0,-15,7-3*j),(.8+d,0,27-j*2,-4),(1.08+d,0,21,-2),(2,0,0,0)]
        return [(0,0,0,0),(.46+d,0,-44+n*6,26-n*13),(.64+d,0,-49+n*6,29-n*14),(.8+d,0,76-n*5,-9+n*9),(1.06+d,0,60-n*4,-7+n*7),(2,0,0,0)]
    g=A['gust']=copy('beat',2); wings(g['tracks'],flap)
    g['tracks'].update(body=dict(rotation=[[0,-2,0,0],[.48,17,0,0],[.66,20,0,0],[.82,-24,0,0],[1.1,-16,0,0],[2,-2,0,0]]),fig=dict(position=[[0,0,3,0],[.6,0,13,7],[.82,0,5,-12],[1.15,0,3,-7],[2,0,3,0]]))
    o=A['dawn']=copy('genesis',4); wings(o['tracks'],lambda n,j: [(0,0,0,0),(.3+j*.06,0,-12,8),(.7,0,-6,4),(3,0,-5,4),(4,0,0,0)] if j else [(0,0,0,0),(.22+n*.04,0,-40,30-n*15),(.6,0,-24,20-n*11),(3,0,-20,22-n*12),(4,0,0,0)])
    o['tracks'].update(body=dict(rotation=[[0,10,0,0],[.25,21,0,0],[.9,14,0,0],[3,12,0,0],[4,10,0,0]]),fig=dict(position=[[0,0,4,0],[.3,0,12,0],[3,0,8,0],[4,0,4,0]]))
# ---- 최종 단계의 신: 구한 신도의 수(0~6)마다 색이 다르다. 아무도 못 구하면 피에 잠기고, 모두 구하면 거의 하얗다 ----
FEATHER=[[(214,70,62),(186,36,44),(124,14,34),(66,6,26),(24,3,16)],[(255,190,140),(238,112,68),(206,50,40),(158,20,36),(78,8,34)],[(255,238,200),(255,182,92),(244,96,48),(204,34,40),(120,14,44)],[(255,244,208),(255,208,116),(255,152,58),(240,102,42),(194,54,44)],[(255,250,226),(255,228,146),(255,192,84),(246,148,50),(216,98,46)],[(255,253,240),(255,242,194),(255,222,136),(255,198,94),(238,162,72)],[(255,255,252),(255,252,236),(255,246,218),(255,234,178),(255,212,120)]]
def stain():
    hs=lambda n:(lambda s:s-math.floor(s))(math.sin(n*127.1+11.7)*43758.5453); mix=lambda a,b,t:a+(b-a)*t; clamp=lambda v:max(0,min(1,v))
    cubes=json.load(open(f'{OUT}/titan.json'))['cubes']
    for part in('','_glow'):
        src=Image.open(f'{OUT}/titan{part}.png').convert('RGBA'); own={}
        for c in cubes:
            (w,h,d),(u,v)=c['size'],c['uv']; r=(re.match('w[abc][lr]_[fcb]',c['name']),v+d,h)
            for y in range(max(0,int(v+d-8)),min(src.height,int(v+d+h))):
                for x in range(int(u),min(src.width,int(u+2*(w+d)))): own[x,y]=r
        for n in range(7):
            im=src.copy(); p=im.load()
            for y in range(im.height):
                for x in range(im.width):
                    R,G,B,al=p[x,y]
                    if al<8: continue
                    r=own.get((x,y)); L=(R*.3+G*.59+B*.11)/255; v=clamp((y-r[1])/max(1,r[2])) if r else 0; wing=r and r[0]; noise=hs(x*13+y*7)-.5
                    if wing: q=v+noise*.22+(hs(x*3+7)-.5)*.2; c=[a*(.8+.25*L) for a in FEATHER[n][0 if q<.15 else 1 if q<.32 else 2 if q<.52 else 3 if q<.78 else 4]]
                    else:
                        if (R-B)/max(1,R)>.32: c=[130+125*L,34+140*L*L,22+50*L*L]
                        else: k=math.floor(clamp((v+noise*.3-.3)/.7)*4)/4; c=[mix(252,214,k)*L,mix(232,70,k)*L,mix(206,62,k)*L]
                        if n>2: c=[mix(a,b,(n-2)/4) for a,b in zip(c,(R,G,B))]
                        if n<2: c=[a*mix(1,b,.5 if n else 1) for a,b in zip(c,(.6,.42,.52))]
                    p[x,y]=tuple(max(0,min(255,int(a))) for a in c)+(al,)
            im.save(f'{OUT}/titan_{n}{part}.png')
stain()
model('priest','dawn_priest'); model('titan','dawn_titan',flaps); skin('titan','dawn_titan')
for v in range(7): skin(f'titan_{v}',f'dawn_titan_{v}')
for v in('calm','open','crack'): skin(f'priest_{v}',f'dawn_priest_{v}')
for name in 'candle choir knight bell confessor martyr spear scales altar bigbell mirror prism hexa shard soul_sheep soul_cow soul_pig soul_chicken soul_zombie booth relic blade arch'.split(): model(name,f'dawn_{name}'); skin(name,f'dawn_{name}')
for v in('blue','red'): skin(f'arch_{v}',f'dawn_arch_{v}')
for name in 'candle choir knight bell confessor martyr'.split(): model(f'gear_{name}',f'dawn_gear_{name}')

# ---- 이펙트 그림: 겹쳐 그릴수록 밝아지므로 바탕이 검다 ----
FX=f'{ASSETS}/textures/effect'
def hsh(n): s=math.sin(n*127.1+11.7)*43758.5453; return s-math.floor(s)
def paint(name,w,h,f):
    im=Image.new('RGBA',(w,h)); p=im.load()
    for y in range(h):
        for x in range(w):
            v=f(x,y); p[x,y]=v if isinstance(v,tuple) else (int(255*min(1,v)),)*3+(255,)
    im.save(f'{FX}/{name}.png')
def soft(x,y): return math.floor(255*max(0,1-math.hypot(x-15.5,y-15.5)/15.5)**1.8/8)*8/255
def seal(x,y):
    a,b=x-63.5,y-63.5; d=math.hypot(a,b); t=math.atan2(a,b)/math.pi/2+.5; f=lambda q: abs(t*q%1-.5)*2
    if 60.4<d<63: return 1
    if 54<d<55.5: return .85
    if 41<d<42.4: return .8
    if 44<d<52 and int(t*48)%2==0 and hsh(int(t*48)*7+int(d/2.1))>.42: return .9
    if 17<d<41 and f(12)>.56+(d-17)/24*.44 and f(12)<.66+(d-17)/24*.4: return .85
    if 14.5<d<16.6: return 1
    if d<8: return .9
    return .13+.08*(d/63) if d<63 else 0
def streak(x,y): return (.45+.55*hsh(x*3))*min(1,y/26)*(1 if hsh(x*11+(y>>2))>.1 else .7)
def feather(x,y):
    d=abs(x-3.5); t=y/23; h=1.4+t*3 if t<.75 else 3.6*math.sqrt(max(0,1-((t-.75)/.27)**2))
    if d>h or y<4 and d>1: return (0,0,0,0)
    return ((255,255,255) if d<1 else (255,216,136) if y>17 else (255,244,208))+(255,)
def pane(x,y):
    a,b=x-11.5,y-11.5; d=math.hypot(a,b); lead=x<1 or y<1 or x>22 or y>22 or abs(d-8)<.7 or d>8 and(abs(a-b)<.8 or abs(a+b)<.8) or d<8 and(abs(a)<.6 or abs(b)<.6)
    v=70 if lead else int(190+65*hsh(x//3*7+y//3*13)); return (v,v,v,255)
for name,w,h,f in(('dawn_soft',32,32,soft),('dawn_seal',128,128,seal),('dawn_streak',32,64,streak),('dawn_feather',8,24,feather),('dawn_pane',24,24,pane),('dawn_white',4,4,lambda x,y:1)): paint(name,w,h,f)

# ---- 구름 위의 버려진 예배당: 블록 종류마다 x, y, z를 이어 적는다. 발을 딛는 칸이 y=0, 해 창은 남쪽(+Z)에 있다 ----
W=16; M={}; seed=[9]
def rn(): seed[0]=seed[0]*16807%2147483647; return seed[0]/2147483647
def h1(n): s=math.sin(n*91.7+3.1)*43758.5; return s-math.floor(s)
def put(x,y,z,kind): M[x,y,z]=kind
wall=lambda n: 'cracked' if h1(n)<.14 else 'mossy' if h1(n*3)<.12 else 'brick'
for x in range(-W,W+1):
    for z in range(-W,W+1):
        d=math.hypot(x,z)/W; e=max(abs(x),abs(z))/W
        if d>1.28 or e>.95 and h1(x*31+z)<.3: continue
        k=h1(x*17+z*29); put(x,-1,z,'carpet' if abs(x)<2 else 'trim' if abs(x)==2 else 'cracked' if k<.07 else 'mossy' if k<.14 and abs(x)>6 else 'floor')
        # 아래로 갈수록 좁아지는 바위와 그 밑의 구름
        depth=int((1.3-d)*7+2*h1(x*5+z*11))
        for y in range(-2,-2-depth,-1): put(x,y,z,'brick' if y==-2 else 'rock')
        for y in range(-3-depth,-1-depth): M.setdefault((x,y,z),'cloud')
for x in range(-W-5,W+6):
    for z in range(-W-5,W+6):
        d=math.hypot(x,z)
        if d>W*.8 and d<W+3+4*h1(int(math.atan2(x,z)*5)+40) and h1(x//2*7+z//2*13)>.25: M.setdefault((x,-5,z),'cloud'); d<W+3 and M.setdefault((x,-4,z),'cloud')
for x in range(-7,8):
    for z in range(9,14):
        put(x,0,z,'gold' if abs(x)==7 or z==9 else 'marble')
        if z>10 and abs(x)<6: put(x,1,z,'gold' if z==11 or abs(x)==5 else 'marble')
CY=10.5
for x in range(-W,W+1):
    top=21-int(abs(x)*.55)-int(h1(x*3)*(5 if abs(x)>7 else 1.4))
    for y in range(top):
        d=math.hypot(x,y-CY)
        if d<6.4:
            t=(math.atan2(x,y-CY)/math.pi+1)*8; f=abs(t%1-.5)*2
            put(x,y,14,'glass_white' if d<1.6 else 'glass_yellow' if d<3 else ('glass_yellow' if f<.55 else 'glass_orange') if d<4.6 else 'glass_pink' if int(t*2)%2 else 'glass_magenta'); continue
        if abs(abs(x)-11.5)<1.2 and 2<y<10-abs(abs(x)-11.5): put(x,y,14,('glass_yellow','glass_orange','glass_pink','glass_magenta')[int(h1(x*7+y*3)*4)]); continue
        put(x,y,14,'gold' if d<7.6 else 'marble' if y==0 else wall(x*3+y*7))
for s in(-1,1):
    for z in range(-W+1,14):
        top=8 if z>9 else 1+int(h1(z*5+s)*3.4)
        for y in range(top):
            if h1(z+y*9+s*4)>.1: put(s*W,y,z,wall(z*3+y*5+s))
    for z,H in((-11,9),(-4,13 if s>0 else 5),(4,7 if s>0 else 13),(10,14)):
        X=s*12
        for y in range(H): put(X,y,z,'pillar')
        for a in(-1,0,1):
            for b in(-1,0,1):
                put(X+a,0,z+b,'marble')
                if H>8: put(X+a,H,z+b,'marble' if abs(a)+abs(b)==2 else 'gold')
        if H<8: put(X,H,z,'marble')
# 갈비뼈처럼 남은 천장 아치
for z in(10,4):
    for i in range(61):
        a=i/60*math.pi; x=round(-math.cos(a)*12); y=14+round(math.sin(a)*6)
        if z==4 and x>-4: continue
        put(x,y,z,'marble')
# 양옆의 여섯 자리는 고해소가 서므로 비워 둔다
booths=lambda x,z: 7<abs(x)<13 and min(abs(z-6),abs(z),abs(z+6))<3
for x,z,n in((8,-13,3),(-8,-13,3),(-5,-14,2),(5,-14,2)):
    for i in range(n): put(x+i-1,0,z,'pew')
for x,z in((-8,8),(8,8),(-14,-5),(14,-8),(-14,1),(14,1),(-13,-13),(13,-13),(-13,8),(13,8)): put(x,0,z,'lamp'); put(x,1,z,'candle')
for i in range(40):
    x=int((rn()-.5)*2*(W-1)); z=int((rn()-.5)*2*(W-2))
    if (abs(x)>9 or z<-13) and (x,-1,z) in M and (x,0,z) not in M and not booths(x,z): put(x,0,z,('rubble','moss','rubble','candle')[i%4])
for x in(-6,-5,-3,3,5,6): put(x,1 if abs(x)==6 else 2,12,'candle')
# 보이지 않는 빛. 좀비가 생기지 않게 한다
for x in(-9,0,9):
    for z in(-9,0,7): M.setdefault((x,6,z),'light')
chapel={}
for(x,y,z),kind in M.items(): chapel.setdefault(kind,[]).extend((x,y,z))
os.makedirs(f'{RES}/data/levelzombies/dawn',exist_ok=True)
json.dump(chapel,open(f'{RES}/data/levelzombies/dawn/chapel.json','w'),separators=(',',':'))
print(len(M),'blocks',{k:len(v)//3 for k,v in chapel.items()}, min(k[1] for k in M),max(k[1] for k in M))
