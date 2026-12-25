"""클로리스와 식물, 수면가루 주머니를 모드에 넣는다. 실행: python3 export_chloris.py <결과 폴더>
먼저 chloris.py, plants.py, powders.py, sky.py를 같은 결과 폴더로 실행해 둔다."""
import json,os,shutil,sys
from PIL import Image
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'
ASSETS=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../../src/main/resources/assets/levelzombies')
TEX=f'{ASSETS}/textures/entity'
# 게임은 옆면을 어둡게 그려서 얼굴과 꽃잎이 잿빛이 된다. 제 색을 이만큼 더해 은은하게 빛나게 한다.
SHINE=.18
def shine(name,to,much):
    base=Image.open(f'{OUT}/{name}.png').convert('RGBA'); glow=Image.open(f'{OUT}/{name}_glow.png').convert('RGBA')
    base.save(f'{TEX}/{to}.png'); a,b=base.load(),glow.load()
    for y in range(base.height):
        for x in range(base.width):
            if a[x,y][3] and not b[x,y][3]: b[x,y]=tuple(int(v*much) for v in a[x,y][:3])+(255,)
    glow.save(f'{TEX}/{to}_glow.png')
def model(name,to):
    m=json.load(open(f'{OUT}/{name}.json'))
    for key in('tex','glow'): m.pop(key,None)
    json.dump(m,open(f'{ASSETS}/mob_models/{to}.json','w'),separators=(',',':'))
POWDERS=('sleep','tickle','ember','mirage')
model('chloris2','chloris')
for s in('spring','summer','autumn'): shine(f'chloris2_{s}',f'chloris_{s}',SHINE)
for name in[f'plant_{p}' for p in('vine','poison','charm','melon','tree','sun','trap')]+[f'pouch_{p}' for p in POWDERS]:
    model(name,name)
    for end in('','_glow'): shutil.copyfile(f'{OUT}/{name}{end}.png',f'{TEX}/{name}{end}.png')
for p in POWDERS: shutil.copyfile(f'{OUT}/powder_{p}.png',f'{TEX}/powder_{p}.png')
# 하드에서 쓰는 것
for name,to in(('chloris3','chloris_withered'),('rootlegs','plant_legs'),('blackseed','black_flower_seed'))+tuple((n,n) for n in('seed_vine_poison','seed_charm_trap','seed_sun_melon')):
    model(name,to); shine(name,to,SHINE if name=='chloris3' else 0)
shutil.copyfile(f'{OUT}/blackseed_icon.png',f'{ASSETS}/textures/item/black_flower_seed.png')
# 꽃 숲에서 날 때 쓰는 것. 아래에서 올려다보므로 더 밝게 한다.
for name,to,much in(('wings','chloris_wings',.3),('bloom','chloris_bloom',.5),('skyflower','chloris_sky_flower',.6)):
    model(name,to); shine(name,to,much)
