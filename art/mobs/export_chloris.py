"""클로리스와 식물, 수면가루 주머니를 모드에 넣는다. 실행: python3 export_chloris.py <결과 폴더>
먼저 chloris.py, plants.py, powders.py를 같은 결과 폴더로 실행해 둔다."""
import json,os,shutil,sys
from PIL import Image
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'
ASSETS=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../../src/main/resources/assets/levelzombies')
TEX=f'{ASSETS}/textures/entity'
# 게임은 옆면을 어둡게 그려서 얼굴과 꽃잎이 잿빛이 된다. 제 색을 이만큼 더해 은은하게 빛나게 한다.
SHINE=.18
def model(name,to):
    m=json.load(open(f'{OUT}/{name}.json'))
    for key in('tex','glow'): m.pop(key,None)
    json.dump(m,open(f'{ASSETS}/mob_models/{to}.json','w'),separators=(',',':'))
model('chloris2','chloris')
for s in('spring','summer','autumn'):
    base=Image.open(f'{OUT}/chloris2_{s}.png').convert('RGBA'); glow=Image.open(f'{OUT}/chloris2_{s}_glow.png').convert('RGBA')
    base.save(f'{TEX}/chloris_{s}.png')
    a,b=base.load(),glow.load()
    for y in range(base.height):
        for x in range(base.width):
            if a[x,y][3] and not b[x,y][3]: b[x,y]=tuple(int(v*SHINE) for v in a[x,y][:3])+(255,)
    glow.save(f'{TEX}/chloris_{s}_glow.png')
for name in[f'plant_{p}' for p in('vine','poison','charm','melon','tree','sun','trap')]+['pouch_sleep']:
    model(name,name)
    for end in('','_glow'): shutil.copyfile(f'{OUT}/{name}{end}.png',f'{TEX}/{name}{end}.png')
