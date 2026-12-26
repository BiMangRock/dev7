"""클로리스와 식물, 수면가루 주머니를 모드에 넣는다. 실행: python3 export_chloris.py <결과 폴더>
먼저 chloris.py, plants.py, powders.py, sky.py, easy_plants.py, fxtree.py, fxflower.py를 같은 결과 폴더로 실행하고,
fxmodels.py, withered.py, thorngrow.py, gown.py, vine2.py, charm.py, spirit.py, `walkers.py <결과 폴더> poison melon sun trap`,
`sprout.py <결과 폴더> husk`와 `sprout.py <결과 폴더> stalk`도 실행해 둔다.
이펙트 그림은 이 폴더의 chloris_fx.png를 잘라 쓴다."""
import json,os,shutil,sys
import chloris_moves
from PIL import Image
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'
HERE=os.path.dirname(os.path.abspath(__file__))
ASSETS=os.path.join(HERE,'../../src/main/resources/assets/levelzombies')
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
def fight(m):
    """클로리스의 새 근접 동작을 넣고, 아직 쓰지 않는 각성의 동작은 뺀다"""
    for k in('blow','reach'): m['anim'].pop(k,None)
    return chloris_moves.add(m)
def model(name,to,change=lambda m:m):
    m=change(json.load(open(f'{OUT}/{name}.json')))
    for key in('tex','glow'): m.pop(key,None)
    json.dump(m,open(f'{ASSETS}/mob_models/{to}.json','w'),separators=(',',':'))
POWDERS=('sleep','tickle','ember','mirage')
model('chloris2','chloris',fight)
for s in('spring','summer','autumn'): shine(f'chloris2_{s}',f'chloris_{s}',SHINE)
for name in[f'plant_{p}' for p in('vine','poison','charm','melon','tree','sun','trap')]+[f'pouch_{p}' for p in POWDERS]:
    model(name,name)
    for end in('','_glow'): shutil.copyfile(f'{OUT}/{name}{end}.png',f'{TEX}/{name}{end}.png')
for p in POWDERS: shutil.copyfile(f'{OUT}/powder_{p}.png',f'{TEX}/powder_{p}.png')
# 하드에서 쓰는 것
for name,to in(('chloris3','chloris_withered'),('blackseed','black_flower_seed'))+tuple((n,n) for n in('seed_vine_poison','seed_charm_trap','seed_sun_melon')):
    model(name,to,fight if name=='chloris3' else lambda m:m); shine(name,to,SHINE if name=='chloris3' else 0)
shutil.copyfile(f'{OUT}/blackseed_icon.png',f'{ASSETS}/textures/item/black_flower_seed.png')
# 꽃 숲에서 날 때 쓰는 것. 아래에서 올려다보므로 더 밝게 한다.
for name,to,much in(('wings','chloris_wings',.3),('bloom','chloris_bloom',.5),('skyflower','chloris_sky_flower',.6)):
    model(name,to); shine(name,to,much)
# 이지의 뿌리박힌 식물
def slim(m):
    """움직이지 않는 뼈의 키를 하나로 줄이고 숫자를 짧게 한다"""
    for c in m['anim'].values():
        for t in c['tracks'].values():
            for part,keys in t.items():
                keys=[[round(k[0],4)]+[round(v,2) for v in k[1:]] for k in keys]
                t[part]=[keys[0]] if all(k[1:]==keys[0][1:] for k in keys) else keys
    for g in m['groups']: g['pivot']=[round(v,3) for v in g['pivot']]; g['rot']=[round(v,2) for v in g['rot']]
    for c in m['cubes']: c['org']=[round(v,3) for v in c['org']]; c['infl']=round(c['infl'],3)
    return m
for p in('vine','poison','charm','melon','tree','sun','trap'): model(f'easy_{p}',f'easy_{p}',slim); shine(f'easy_{p}',f'easy_{p}',0)
# 하드의 꽃의 여신, 걸어 다니는 식물, 꽃잎 드레스
model('hard_goddess','chloris_goddess',lambda m:slim(fight(m))); shine('hard_goddess','chloris_goddess',SHINE)
for p in('vine','poison','charm','melon','tree','sun','trap'): model(f'walker_{p}',f'walker_{p}',slim); shine(f'walker_{p}',f'walker_{p}',.1)
for name,to in(('gown_goddess','chloris_gown'),('gown_dark','chloris_gown_dark')): model(name,to,slim); shine(name,to,SHINE)
for name,to in(('vinecoil','vine_coil'),('rootlift','root_pillar'),('heart','chloris_heart'),('thornpatch2','chloris_thorns')): model(name,to,slim); shine(name,to,.5 if name=='heart' else 0)
def flat(m):
    """크게 그리는 꽃잎의 옆면이 선으로 보이지 않게 얇게 편다"""
    for c in m['cubes']:
        if 0 in c['size']: c['infl']=-1
    return slim(m)
# 시든 클로리스의 스킬에 쓰는 것
for name,to in(('thorn','chloris_thorn'),('thorngrow','chloris_thorn_vines'),('briar','chloris_briar'),('rootcage','chloris_cage'),('darkflower','chloris_dark_flower'),('venom','chloris_venom'),('darkwings','chloris_dark_wings'),('rootlink','chloris_root_link')): model(name,to,flat if name=='darkflower' else slim); shine(name,to,.1)
for tail in('','_glow'): shutil.copyfile(f'{OUT}/chloris3_fake{tail}.png',f'{TEX}/chloris_withered_fake{tail}.png')
# 근접 공격과 추격에 쓰는 것
for name,to,much in(('petalblade','chloris_petal',.35),('petalblade2','chloris_petal_dark',.2),('slamflower','chloris_slam_flower',.2),('whiplink','chloris_lash',0),('stalk','chloris_stalk',.12),('twinseed','chloris_twin_seed',.2)):
    model(name,to,slim); shine(name,to,much)
sheet=Image.open(f'{HERE}/chloris_fx.png').convert('RGBA'); at=json.load(open(f'{HERE}/chloris_fx.json')); FX=f'{ASSETS}/fx/sprites.json'; sprites=json.load(open(FX))
for n,(x,y,w,h,c) in at.items():
    im=Image.new('RGBA',(w*c,h))
    for i in range(c): im.paste(sheet.crop((x+i*(w+2),y,x+i*(w+2)+w,y+h)),(i*w,0))
    im.save(f'{ASSETS}/textures/fx/bloom_{n}.png'); sprites[f'bloom_{n}']=[w,h,c]
open(FX,'w').write('{\n'+',\n'.join(f'  "{k}": {json.dumps(v)}' for k,v in sprites.items())+'\n}\n')
# 크게 늘여 그리는 빛은 계단이 보이지 않게 매끈한 그림으로 바꾸고 흐리게 늘린다. 게임은 옅은 투명도를 잘라 내므로 밝기로 옅어진다
glow=Image.new('RGBA',(64,64)); p=glow.load()
for y in range(64):
    for x in range(64):
        k=min(1,max(0,(((x-31.5)**2+(y-31.5)**2)**.5/32-.1)/.88)); v=round(225*(1-k*k*(3-2*k))); p[x,y]=(v,v,v,255)
glow.save(f'{ASSETS}/textures/fx/bloom_glow.png'); sprites['bloom_glow']=[64,64,1]
json.dump({'texture':{'blur':True}},open(f'{ASSETS}/textures/fx/bloom_glow.png.mcmeta','w'))
open(FX,'w').write('{\n'+',\n'.join(f'  "{k}": {json.dumps(v)}' for k,v in sprites.items())+'\n}\n')

# 시든 클로리스의 채찍. 초록 넝쿨을 마른 자줏빛으로 물들인다
DRY=[(24,12,30),(52,28,54),(84,46,78),(122,72,104),(176,128,142),(240,214,200)]
def dry(p):
    if not p[3]: return p
    k=min(.999,(p[0]*.3+p[1]*.59+p[2]*.11)/235)*(len(DRY)-1); i=int(k); return tuple(int(a+(b-a)*(k-i)) for a,b in zip(DRY[i],DRY[i+1]))+(255,)
for end in('','_glow'):
    im=Image.open(f'{TEX}/chloris_lash{end}.png').convert('RGBA'); px=im.load()
    for y in range(im.height):
        for x in range(im.width):
            if end=='': px[x,y]=dry(px[x,y])
    im.save(f'{TEX}/chloris_lash_dark{end}.png')
