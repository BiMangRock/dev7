"""만든 모델과 그림을 모드에 넣는다. 실행: python3 export.py <결과 폴더>
먼저 necromancer.py, mobs.py, myth.py나 gorgon.py, statues.py를 같은 결과 폴더로 실행해 둔다. 폴더에 있는 것만 넣는다."""
import glob,json,os,re,shutil,sys
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'
ASSETS=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../../src/main/resources/assets/levelzombies')
NAMES=('necromancer healer killer commander trident storm_trident horseman skeleton_horse trident_projectile storm_trident_projectile raider_arrow '
       +' '.join('armor_grade%d'%i for i in range(1,6))+' '+' '.join('myth_'+n for n in 'aion aphrodite apollo chronos hades midas nyx poseidon titan zeus'.split())
       +' medusa_hard head_snake statue_hunter statue_bride statue_groom statue_veteran relic stone_soldier stone_golem stone_boar medusa_tear').split()
# 몸을 감싸는 빛을 입히지 않는, 떠 있거나 얇은 것
BARE=re.compile('orb|spark|mote|plus|halo|arc|fan|bolt|flag|banner|pole|crossbar|string|arrow')
def tidy(v):
    if isinstance(v,float): return int(v) if v==int(v) else round(v,3)
    if isinstance(v,(list,tuple)): return [tidy(x) for x in v]
    return {k:tidy(x) for k,x in v.items()} if isinstance(v,dict) else v
for name in NAMES:
    if not os.path.exists(f'{OUT}/{name}.json'): continue
    m=json.load(open(f'{OUT}/{name}.json'))
    for key in('tex','glow'): m.pop(key,None)
    for c in m['cubes']:
        if BARE.search(c['group']): c['bare']=True
    # 없는 뼈를 움직이는 동작(신부의 다리)은 게임에서 오류가 난다
    bones={g['name'] for g in m['groups']}
    for clip in m['anim'].values(): clip['tracks']={b:t for b,t in clip['tracks'].items() if b in bones}
    json.dump(tidy(m),open(f'{ASSETS}/mob_models/{name}.json','w'),separators=(',',':'))
    # _glow는 빛나는 곳, _stone, _chip1~4, _crack1~4는 석상의 모습
    for png in glob.glob(f'{OUT}/{name}.png')+glob.glob(f'{OUT}/{name}_*.png'):
        if not png.endswith('_icon.png'): shutil.copyfile(png,f'{ASSETS}/textures/entity/{os.path.basename(png)}')
