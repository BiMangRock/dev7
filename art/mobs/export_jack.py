"""미친 광대 잭과 서커스 소품, 천막을 모드에 넣는다. 실행: python3 export_jack.py <결과 폴더>
먼저 jack.py, circus.py, jack_hard.py를 같은 결과 폴더로 실행해 둔다."""
import json,os,sys
from PIL import Image
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'
RES=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../../1.20.1/src/main/resources')
ASSETS=f'{RES}/assets/levelzombies'; TEX=f'{ASSETS}/textures/entity'
# 게임은 옆면을 어둡게 그려서 하얀 얼굴이 잿빛이 된다. 제 색을 이만큼 더해 은은하게 빛나게 한다.
SHINE=.15
def skin(name,to,much=SHINE):
    base=Image.open(f'{OUT}/{name}.png').convert('RGBA'); glow=Image.open(f'{OUT}/{name}_glow.png').convert('RGBA')
    base.save(f'{TEX}/{to}.png'); a,b=base.load(),glow.load()
    for y in range(base.height):
        for x in range(base.width):
            if a[x,y][3] and not b[x,y][3]: b[x,y]=tuple(int(v*much) for v in a[x,y][:3])+(255,)
    glow.save(f'{TEX}/{to}_glow.png')
def model(name,to):
    m=json.load(open(f'{OUT}/{name}.json'))
    for key in('tex','glow'): m.pop(key,None)
    # 키프레임을 멈추지 않고 지나가게 한다 (BoneModel이 읽는다)
    m['smooth']=True
    json.dump(m,open(f'{ASSETS}/mob_models/{to}.json','w'),separators=(',',':'))
model('jack','jack'); model('jackh','jack_hard'); model('jackg','jack_giant'); model('hat','jack_hat')
for v in('red','blue','laugh','weep','mad','black'): skin(f'jack_{v}',f'jack_{v}')
skin('jackh_hard','jack_hard'); skin('jackg_hard','jack_giant')
for name,skins in dict(potion=('poison','slow','harm','weak','heal'),card=('heart','spade','joker'),trickbox=('chest','gift')).items():
    model(name,f'jack_{name}')
    for v in skins: skin(f'{name}_{v}',f'jack_{name}_{v}',.3 if name=='potion' else SHINE)
for name in('roulette','bomb','gift','hoop','ball','mirror','puppet','ticket'): model(name,f'jack_{name}'); skin(name,f'jack_{name}')
# 천막: 블록 종류마다 x, y, z를 이어 적는다. 문은 북쪽(-Z)에 있다.
tent={}
for x,y,z,kind in json.load(open(f'{OUT}/tent.json')): tent.setdefault(kind,[]).extend((x,y,z))
os.makedirs(f'{RES}/data/levelzombies/circus',exist_ok=True)
json.dump(tent,open(f'{RES}/data/levelzombies/circus/tent.json','w'),separators=(',',':'))
