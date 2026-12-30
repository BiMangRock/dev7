"""여명 보상(날개, 촛대, 심장, 검, 여신의 조각)의 모델과 아이템 그림을 모드에 넣는다. 실행: python3 export_rewards.py <모델 폴더> <도안 페이지 폴더>
모델 폴더는 rewards.py가 만든 그림이, 도안 페이지 폴더는 화면용 JSON이 있는 곳이다. 두 배 크기로 그려져 있어 게임에서는 절반으로 줄여 그린다."""
import json,os,shutil,sys
from PIL import Image
ART,PAGE=sys.argv[1:3]
ASSETS=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../../1.20.1/src/main/resources/assets/levelzombies')
# (화면용 JSON, 그림, 넣을 이름)
MODELS=[(f'wings_{n}',f'dawn_wings_{n}',f'dawn_wings_{n}') for n in range(1,6)]+[('candles','six_candles','six_candles')]+[(f'heart_{n}',f'heart_{n}',f'red_heart_{n}') for n in range(4)]+[(f'sword_{n}',f'sword_{n}',f'cracked_sword_{n}') for n in range(4)]+[('shard','goddess_shard','goddess_shard')]
# 신의 모델과 같은 까닭으로 옆면이 어두워지는 만큼 제 색을 더하고, 빛나는 곳은 바탕과 빛으로 나눈다.
SHINE,BASE,GLOW=.07,.48,.5
def tidy(v):
    if isinstance(v,float): return int(v) if v==int(v) else round(v,3)
    if isinstance(v,(list,tuple)): return [tidy(x) for x in v]
    return {k:tidy(x) for k,x in v.items()} if isinstance(v,dict) else v
def model(source,name):
    m=json.load(open(f'{PAGE}/{source}.json'))
    for key in('tex','glow'): m.pop(key,None)
    m['smooth']=True; bones={g['name'] for g in m['groups']}
    for clip in m['anim'].values(): clip['tracks']={b:t for b,t in clip['tracks'].items() if b in bones}
    json.dump(tidy(m),open(f'{ASSETS}/mob_models/{name}.json','w'),separators=(',',':'))
def skin(source,name):
    base=Image.open(f'{ART}/{source}.png').convert('RGBA'); glow=Image.open(f'{ART}/{source}_glow.png').convert('RGBA'); a,b=base.load(),glow.load()
    for y in range(base.height):
        for x in range(base.width):
            if not a[x,y][3]: continue
            if b[x,y][3]: a[x,y]=tuple(int(v*BASE) for v in a[x,y][:3])+(a[x,y][3],); b[x,y]=tuple(int(v*GLOW) for v in b[x,y][:3])+(b[x,y][3],)
            else: b[x,y]=tuple(int(v*SHINE) for v in a[x,y][:3])+(255,)
    base.save(f'{ASSETS}/textures/entity/{name}.png'); glow.save(f'{ASSETS}/textures/entity/{name}_glow.png')
def write(path,value): open(f'{ASSETS}/models/item/{path}.json','w').write(json.dumps(value,indent=2)+'\n')
def held(icon,**more):
    flat={'parent':f'levelzombies:item/{icon}_icon'}
    return {'parent':'forge:item/default','loader':'forge:separate_transforms','gui_light':'front','base':{'parent':'levelzombies:item/held_model'},'perspectives':{p:flat for p in('gui','ground','fixed')},**more}
def icon(source,name):
    shutil.copyfile(f'{ART}/icon_{source}.png',f'{ASSETS}/textures/item/{name}.png')
    write(f'{name}_icon',{'parent':'item/generated','textures':{'layer0':f'levelzombies:item/{name}'}})
for source,art,name in MODELS: model(source,name); skin(art,name)
for source,name in(('candles','six_candles'),('heart','red_heart'),('sword','cracked_sword')): icon(source,name); write(name,held(name))
# 날개는 구한 신도의 수마다 그림이 다르다.
for n in range(1,6): icon(f'wings_{n}',f'dawn_wings_{n}'); write(f'dawn_wings_{n}',held(f'dawn_wings_{n}'))
write('dawn_wings',held('dawn_wings_1',overrides=[{'predicate':{'levelzombies:saved':n/10},'model':f'levelzombies:item/dawn_wings_{n}'} for n in range(2,6)]))
shutil.copyfile(f'{ART}/icon_shard.png',f'{ASSETS}/textures/item/goddess_shard.png'); write('goddess_shard',{'parent':'item/generated','textures':{'layer0':'levelzombies:item/goddess_shard'}})
# ---- 모루의 창: 별 붙이는 창에서 별과 막대 자리를 지우고 글이 들어갈 판을 놓는다 ----
# 탭 넷을 좁혀 다섯을 놓는다. 별 창의 첫째 탭이 꺼진 모습, 둘째 탭이 켜진 모습이다. 이미 다섯이면 다시 하지 않는다.
GUI=f'{ASSETS}/textures/gui/gods_anvil_'; star=Image.open(GUI+'star.png').convert('RGBA'); EDGE=[round(i*272/5) for i in range(6)]
if not os.path.exists(GUI+'dawn.png'): # 탭을 다섯으로 나누는 일은 한 번만 한다
    im=Image.open(f'{ASSETS}/textures/gui/gods_anvil_star.png').convert('RGBA'); p=im.load(); BACK=p[100,60]
    def box(x,y,w,h,c):
        for i in range(x,x+w):
            for j in range(y,y+h): p[i,j]=c
    def copy(x,y,w,h,X,Y): im.paste(im.crop((x,y,x+w,y+h)),(X,Y))
    gear=im.crop((18,62,88,132)); button=im.crop((150,148,230,171)); slot=im.crop((18,146,40,168))
    box(12,38,248,136,BACK); im.paste(gear,(18,44))
    im.paste(button,(18,148)); im.paste(button,(104,148)); im.paste(button.resize((66,23),0),(190,148))
    for x in(18,104): im.paste(slot,(x,122))
    im.save(f'{ASSETS}/textures/gui/gods_anvil_dawn.png')
    off,on=star.crop((0,0,68,28)),star.crop((68,0,136,28))
    def narrow(tab,w): out=Image.new('RGBA',(w,28)); out.paste(tab.crop((0,0,w//2,28)),(0,0)); out.paste(tab.crop((68-(w-w//2),0,68,28)),(w//2,0)); return out
    middle=star.crop((160,24,161,28))
    for k,name in enumerate(('craft','star','potential','repair','dawn')):
        im=Image.open(f'{GUI}{name}.png').convert('RGBA'); left,right=star.crop((0,24,8,28)),star.crop((264,24,272,28))
        for x in range(8,264): im.paste(star.crop((144+x%8,24,145+x%8,28)),(x,24))
        im.paste(left,(0,24)); im.paste(right,(264,24)); im.paste(Image.new('RGBA',(272,24)),(0,0))
        for i in range(5):
            tab=narrow(on if i==k else off,EDGE[i+1]-EDGE[i]); im.paste(tab if i==k else tab.crop((0,0,tab.width,24)),(EDGE[i],0))
        im.save(f'{GUI}{name}.png')
