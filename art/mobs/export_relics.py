"""유물, 좀비 영혼, 증표의 모델과 아이템 그림, 가면이 부르는 잭을 모드에 넣는다.
실행: python3 export_relics.py <드롭템 도안 폴더> <잭 도안 폴더>
드롭템 도안은 drops.py, 잭 도안은 잭의 도안 코드가 만든다. 모두 두 배 크기로 그려져 있어 게임에서는 절반으로 줄여 그린다."""
import json,os,shutil,sys
DROPS,JACK=sys.argv[1:3]
ASSETS=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../../1.20.1/src/main/resources/assets/levelzombies')
MODELS={n:n for n in 'crown_1 crown_10 crown_25 mask_1 mask_25 flower_wings soul_healer soul_killer soul_trident soul_horse soul_chief'.split()}|{'eye':'medusa_eye','token':'boss_token'}
ICONS={'crown':'dead_crown','mask':'jack_mask','eye':'medusa_eye','wings':'flower_wings','token':'boss_token'}|{f'soul_{n}':f'soul_{n}' for n in 'healer killer trident horse chief'.split()}
# 모델: (넣을 이름, {입힐 그림: 그림 파일})
CLOWN={'jack.json':('relic_jack',{'red':'jack_red','blue':'jack_blue','black':'hard/jack_black'}),
       'hard/jackg.json':('relic_jackg',{'':'hard/jackg_hard'}),
       'props/trickbox.json':('relic_trickbox',{'':'props/trickbox_chest'}),
       'props/potion.json':('relic_potion',{n:f'props/potion_{n}' for n in 'poison slow harm weak'.split()}),
       'props/card.json':('relic_card',{n:f'props/card_{n}' for n in 'heart spade joker'.split()})}
def tidy(v):
    if isinstance(v,float): return int(v) if v==int(v) else round(v,3)
    if isinstance(v,(list,tuple)): return [tidy(x) for x in v]
    return {k:tidy(x) for k,x in v.items()} if isinstance(v,dict) else v
def model(path,name):
    m=json.load(open(path))
    for key in('tex','glow'): m.pop(key,None)
    bones={g['name'] for g in m['groups']}
    for clip in m['anim'].values(): clip['tracks']={b:t for b,t in clip['tracks'].items() if b in bones}
    json.dump(tidy(m),open(f'{ASSETS}/mob_models/{name}.json','w'),separators=(',',':'))
def skin(path,name):
    for end in('','_glow'): shutil.copyfile(f'{path}{end}.png',f'{ASSETS}/textures/entity/{name}{end}.png')
def write(path,value): open(f'{ASSETS}/models/item/{path}.json','w').write(json.dumps(value,indent=2)+'\n')
for source,name in MODELS.items():
    model(f'{DROPS}/{source}.json',name); skin(f'{DROPS}/{source}',name)
for source,(name,skins) in CLOWN.items():
    model(f'{JACK}/{source}',name)
    for one,path in skins.items(): skin(f'{JACK}/{path}',f'{name}_{one}' if one else name)
for source,name in ICONS.items():
    shutil.copyfile(f'{DROPS}/icons/icon_{source}.png',f'{ASSETS}/textures/item/{name}.png')
    icon={'parent':f'levelzombies:item/{name}_icon'}
    write(f'{name}_icon',{'parent':'item/generated','textures':{'layer0':f'levelzombies:item/{name}'}})
    # 머리에 쓴 것은 걸친 모습을 따로 그린다.
    write(name,{'parent':'forge:item/default','loader':'forge:separate_transforms','gui_light':'front','base':{'parent':'levelzombies:item/held_model'},
                'perspectives':{p:icon for p in('gui','ground','fixed')}})
