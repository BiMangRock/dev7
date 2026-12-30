"""자라는 뱀, 종유석, 돌이 된 풀과 나무의 모델과 그림을 모드에 넣는다. 실행: python3 export_serpents.py <결과 폴더>
먼저 이 폴더에서 PYTHONPATH=.. 로 snakes.py와 stalactite.py를 같은 결과 폴더로 실행해 둔다."""
import json,math,os,random,shutil,sys
from PIL import Image
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'
RES=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../../../1.20.1/src/main/resources'); ASSETS=f'{RES}/assets/levelzombies'
def tidy(v):
    if isinstance(v,float): return int(v) if v==int(v) else round(v,3)
    if isinstance(v,(list,tuple)): return [tidy(x) for x in v]
    return {k:tidy(x) for k,x in v.items()} if isinstance(v,dict) else v
# 게임에서 쓰는 동작만 넣는다. 달리고 겨누는 자세는 게임이 그때그때 만든다.
CLIPS={'snake_1_baby':'idle bite','snake_2_viper':'idle bite','snake_3_cobra':'idle bite cast coil3','snake_4_giant':'idle','stalactite':'','stalactite_broken':''}
for name,clips in CLIPS.items():
    m=json.load(open(f'{OUT}/{name}.json'))
    for key in('tex','glow'): m.pop(key,None)
    m['anim']={k:v for k,v in m['anim'].items() if k in clips.split()}
    bones={g['name'] for g in m['groups']}
    for clip in m['anim'].values(): clip['tracks']={b:t for b,t in clip['tracks'].items() if b in bones}
    json.dump(tidy(m),open(f'{ASSETS}/mob_models/{name}.json','w'),separators=(',',':'))
    for png in('',"_glow"): shutil.copyfile(f'{OUT}/{name}{png}.png',f'{ASSETS}/textures/entity/{name}{png}.png')

# ---- 떨어질 자리 표시: 바깥 고리와, 차오르는 속 ----
rn=random.Random(5)
def ring(name,rim,a,b):
    n=48; edge=Image.new('RGBA',(n,n)); fill=Image.new('RGBA',(n,n)); c=n/2-.5
    hexed=lambda h,al: tuple(int(h[i:i+2],16) for i in(1,3,5))+(al,)
    for y in range(n):
        for x in range(n):
            d=math.hypot(x-c,y-c)/c+math.sin(math.atan2(y-c,x-c)*5)*.035
            if .88<d<1: edge.putpixel((x,y),hexed(rim,255))
            if d<.97: fill.putpixel((x,y),hexed(rn.choice((a,b)),215))
    for kind,im in(('rim',edge),('fill',fill)): im.save(f'{ASSETS}/textures/fx/mark_{name}_{kind}.png'); sprites[f'mark_{name}_{kind}']=[n,n,1]
FX=f'{ASSETS}/fx/sprites.json'; sprites=json.load(open(FX))
ring('stone','#ff9d2e','#8a5a22','#a06a2a'); ring('shade','#1a1d1c','#23282a','#2c3234'); ring('venom','#d8ff6a','#7fbf2a','#96d636')
# 바위를 뜯거나 뱀이 드나든 구멍, 독니가 꽂힌 자리의 독 웅덩이
def round_(name,n,rows):
    dice=random.Random(4); im=Image.new('RGBA',(n,n)); c=n/2-.5
    for x in range(n):
        for y in range(n):
            d=math.hypot(x-c,y-c)/c+math.sin(math.atan2(y-c,x-c)*5)*.07
            h=next((dice.choice(colors) for edge,colors in rows if d<edge),None)
            if h: im.putpixel((x,y),tuple(int(h[i:i+2],16) for i in(1,3,5))+(255,))
    im.save(f'{ASSETS}/textures/fx/{name}.png'); sprites[name]=[n,n,1]
round_('hole',32,[(.6,['#0e0c0a']),(.78,['#23201c']),(.95,['#474c4c','#636966','#3a3f40'])])
round_('poison_pool',24,[(.8,['#8ecb30','#a8e03c','#79b526']),(.92,['#4f7f1c'])])
open(FX,'w').write('{\n'+',\n'.join(f'  "{k}": {json.dumps(v)}' for k,v in sprites.items())+'\n}\n')

# ---- 돌이 된 풀과 나무 ----
B=f'{ASSETS}/textures/block'; os.makedirs(B,exist_ok=True)
ROCK=[tuple(int(h[i:i+2],16) for i in(1,3,5)) for h in('#2e3234','#474c4c','#636966','#82887f','#a3a89c','#c6c9ba')]; MOSS=[tuple(int(h[i:i+2],16) for i in(1,3,5)) for h in('#48682c','#6c8e3c')]
def paint(name,f):
    im=Image.new('RGBA',(16,16))
    for y in range(16):
        for x in range(16):
            v=f(x,y)
            if v: im.putpixel((x,y),v+(255,))
    im.save(f'{B}/{name}.png')
cols=[rn.choice((1,2,3,3,2,4)) for _ in range(16)]
paint('petrified_log',lambda x,y: ROCK[0] if (x in(4,11) and (y+x)%7<4) or (x in(5,12) and (y+x)%7==4) else MOSS[1] if rn.random()<.04 else ROCK[max(1,min(5,cols[x]+rn.choice((-1,0,0,0))))])
paint('petrified_log_top',lambda x,y: ROCK[2] if max(abs(x-7.5),abs(y-7.5))>6.6 else ROCK[(4,3)[int(math.hypot(x-7.5,y-7.5)*.9)%2]])
leaf=[[rn.random() for _ in range(16)] for _ in range(16)]
paint('petrified_leaves',lambda x,y: None if leaf[y][x]<.16 else ROCK[1] if leaf[y][x]<.34 else ROCK[2] if leaf[y][x]<.62 else ROCK[3] if leaf[y][x]<.9 else ROCK[4])
blade={}
for i in range(9):
    x=1+int(i*1.7); h=5+rn.randrange(9); lean=rn.choice((-1,0,1))
    for k in range(h): blade[(max(0,min(15,x+(lean if k>h*.6 else 0))),15-k)]=ROCK[4 if k==h-1 else 3 if k>h*.4 else 2]
paint('petrified_plant',lambda x,y: blade.get((x,y)))
def put(path,v): p=f'{RES}/{path}'; os.makedirs(os.path.dirname(p),exist_ok=True); json.dump(v,open(p,'w'),indent=2)
S='assets/levelzombies/'
put(S+'models/block/petrified_log.json',{"parent":"block/cube_column","textures":{"end":"levelzombies:block/petrified_log_top","side":"levelzombies:block/petrified_log"}})
put(S+'models/block/petrified_leaves.json',{"parent":"block/cube_all","textures":{"all":"levelzombies:block/petrified_leaves"}})
put(S+'models/block/petrified_plant.json',{"parent":"block/cross","textures":{"cross":"levelzombies:block/petrified_plant"}})
put(S+'blockstates/petrified_log.json',{"variants":{"axis=x":{"model":"levelzombies:block/petrified_log","x":90,"y":90},"axis=y":{"model":"levelzombies:block/petrified_log"},"axis=z":{"model":"levelzombies:block/petrified_log","x":90}}})
for n in('leaves','plant'): put(S+f'blockstates/petrified_{n}.json',{"variants":{"":{"model":f"levelzombies:block/petrified_{n}"}}})
put('data/levelzombies/loot_tables/blocks/petrified_log.json',{"type":"minecraft:block","pools":[{"rolls":1,"entries":[{"type":"minecraft:item","name":"minecraft:cobblestone"}],"conditions":[{"condition":"minecraft:survives_explosion"}]}]})
