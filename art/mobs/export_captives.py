"""보스에게 잡힌 상인과 주민, 꽃봉오리를 모드에 넣는다. 실행: python3 export_captives.py <결과 폴더>
먼저 captive.py를 같은 결과 폴더로 실행해 둔다."""
import json,os,sys
from PIL import Image
OUT=sys.argv[1]
ASSETS=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../../1.20.1/src/main/resources/assets/levelzombies'); TEX=f'{ASSETS}/textures/entity'
# 빛나는 곳은 바탕과 빛이 더해져 하얗게 날아가지 않게 둘로 나눈다.
BASE,GLOW=.5,.55
def model(name):
    m=json.load(open(f'{OUT}/{name}.json'))
    for key in('tex','glow'): m.pop(key,None)
    m['smooth']=True
    for g in m['groups']: g['pivot']=[round(v,3) for v in g['pivot']]; g['rot']=[round(v,2) for v in g['rot']]
    for c in m['cubes']: c['org']=[round(v,3) for v in c['org']]; c['infl']=round(c['infl'],3)
    for clip in m['anim'].values():
        for track in clip['tracks'].values():
            for part,keys in track.items(): track[part]=[[round(v,3) for v in key] for key in keys]
    json.dump(m,open(f'{ASSETS}/mob_models/{name}.json','w'),separators=(',',':'))
def skin(name,glows=True):
    base=Image.open(f'{OUT}/{name}.png').convert('RGBA')
    if glows:
        glow=Image.open(f'{OUT}/{name}_glow.png').convert('RGBA'); a,b=base.load(),glow.load()
        for y in range(base.height):
            for x in range(base.width):
                if a[x,y][3] and b[x,y][3]: a[x,y]=tuple(int(v*BASE) for v in a[x,y][:3])+(a[x,y][3],); b[x,y]=tuple(int(v*GLOW) for v in b[x,y][:3])+(255,)
        glow.save(f'{TEX}/{name}_glow.png')
    base.save(f'{TEX}/{name}.png')
model('chloris_bud'); skin('chloris_bud')
for who in('captive_trader','captive_villager'):
    model(who); skin(who)
    for k in(1,2,3): skin(f'{who}_crack{k}')
    for name in('stone','chip1','chip2'): skin(f'{who}_{name}',False)
