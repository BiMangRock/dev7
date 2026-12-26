"""각성한 클로리스(잿불의 클로리스)와 그 식물, 시든 꽃, 감싸는 잎을 모드에 넣는다. 실행: python3 export_ashen.py <결과 폴더>
먼저 chloris.py, gown.py, vine2.py, withered.py, fxmodels.py와 `awkwalk.py <결과 폴더> <이름>`, `sprout.py <결과 폴더> husk|spike|garden|bigleaf|stalk|fly|sear`를
같은 결과 폴더로 실행해 둔다. 모델 파일 안에 든 그림을 꺼내 쓴다."""
import base64,colorsys,io,json,os,sys
OUT=sys.argv[1]
sys.argv=[sys.argv[0],OUT]
import chloris_moves,sprout
from PIL import Image
HERE=os.path.dirname(os.path.abspath(__file__)); ASSETS=os.path.join(HERE,'../../src/main/resources/assets/levelzombies'); TEX=f'{ASSETS}/textures/entity'
SHINE=.18
def slim(m):
    """움직이지 않는 뼈의 키를 하나로 줄이고 숫자를 짧게 한다"""
    for c in m['anim'].values():
        if 'linear' in c: c['linear']=bool(c['linear'])
        for t in c['tracks'].values():
            for part,keys in t.items():
                keys=[[round(k[0],4)]+[round(v,2) for v in k[1:]] for k in keys]
                t[part]=[keys[0]] if all(k[1:]==keys[0][1:] for k in keys) else keys
    for g in m['groups']: g['pivot']=[round(v,3) for v in g['pivot']]; g['rot']=[round(v,2) for v in g['rot']]
    for c in m['cubes']: c['org']=[round(v,3) for v in c['org']]; c['infl']=round(c['infl'],3)
    return m
def picture(uri): return Image.open(io.BytesIO(base64.b64decode(uri.split(',')[1])) if uri.startswith('data:') else f'{OUT}/{uri}').convert('RGBA')
def skin(m,to,much=0,paint=None):
    base,glow=picture(m['tex']),picture(m['glow']); a,b=base.load(),glow.load()
    for y in range(base.height):
        for x in range(base.width):
            if a[x,y][3]==0: continue
            if paint:
                a[x,y]=paint(a[x,y])
                if b[x,y][3]: b[x,y]=paint(b[x,y])
            if much and not b[x,y][3]: b[x,y]=tuple(int(v*much) for v in a[x,y][:3])+(255,)
    base.save(f'{TEX}/{to}.png'); glow.save(f'{TEX}/{to}_glow.png')
def load(name): return json.load(open(f'{OUT}/{name}.json'))
def model(name,to,much=0,change=lambda m:m,paint=None):
    m=load(name); skin(m,to,much,paint); m=slim(change(m))
    for key in('tex','glow'): m.pop(key,None)
    json.dump(m,open(f'{ASSETS}/mob_models/{to}.json','w'),separators=(',',':'))
def fight(m):
    for k in('blow','reach'): m['anim'].pop(k,None)
    return chloris_moves.add(m)
def white(p):
    """우유 대신 어둠을 걷어 주는 하얀 꽃. 분홍 꽃잎만 하얗게 바꾼다"""
    h,s,v=colorsys.rgb_to_hsv(*[c/255 for c in p[:3]])
    if .18<h<.5: return p
    lum=(.3*p[0]+.59*p[1]+.11*p[2])/255; k=max(0,min(1,(lum-.35)/.5))
    lo,hi=(118,124,150),(244,243,236)   # 겹친 꽃잎의 속은 푸른 그늘, 가장자리는 크림색
    return tuple(int(a+(b-a)*k) for a,b in zip(lo,hi))+(p[3],)
CHAR={(255,188,64):(74,52,42),(255,168,60):(56,40,34),(255,224,136):(104,72,54),(255,232,132):(255,176,84),(240,108,28):(196,84,30),(64,52,44):(214,96,32),(36,28,24):(30,21,18),(184,52,16):(120,48,24)}
def char(p):
    """노란 껍질을 숯처럼 어둡게, 검은 줄무늬를 그 틈의 잔불로 바꾼다"""
    return CHAR.get(p[:3],p[:3])+(p[3],)
def dry(name,to,ramp):
    """이펙트 그림을 밝기만 남기고 마른 잎 색으로 칠한다. ramp는 어두운 색부터 밝은 색까지"""
    im=Image.open(f'{ASSETS}/textures/fx/{name}.png').convert('RGBA'); px=im.load()
    lum=[max(px[x,y][:3])*.6+px[x,y][1]*.4 for y in range(im.height) for x in range(im.width) if px[x,y][3]]; lo,hi=min(lum),max(lum)
    for y in range(im.height):
        for x in range(im.width):
            c=px[x,y]
            if c[3]:
                k=((max(c[:3])*.6+c[1]*.4)-lo)/(hi-lo)*(len(ramp)-1); i=min(int(k),len(ramp)-2); f=k-i
                px[x,y]=tuple(int(ramp[i][j]+(ramp[i+1][j]-ramp[i][j])*f) for j in range(3))+(c[3],)
    im.save(f'{ASSETS}/textures/fx/{to}.png'); path=f'{ASSETS}/fx/sprites.json'; all=json.load(open(path)); all[to]=all[name]; SPRITES(path,all)
def SPRITES(path,all):
    with open(path,'w') as f: f.write('{\n'+',\n'.join(f'  {json.dumps(k)}: {json.dumps(v)}' for k,v in all.items())+'\n}\n')
if __name__=='__main__':
    dry('bloom_leaf','bloom_dry_leaf',[(44,28,22),(104,68,44),(168,118,74),(222,180,122)])
    dry('bloom_petal','bloom_dry_petal',[(70,34,26),(142,84,60),(204,150,108),(240,212,166)])
    dry('bloom_crack','bloom_dry_crack',[(22,15,12),(44,28,20),(78,46,28),(122,64,32)])
    for src,dst in(('darkwings','dry_wings'),('petalblade2','dry_blade'),('petalblade','dry_petal')): sprout.sear(src,dst)
    model('awake_sear','chloris_ashen',SHINE,fight)
    model('gown_ash','chloris_gown_ash',SHINE)
    for name,to,much in(('husk','chloris_husk',.1),('spike','chloris_quill',.1),('deadbloom','chloris_dead_bloom',.12),('bigleaf','chloris_big_leaf',.12),('dry_flower','chloris_dry_flower',.15),('emberfly','chloris_ash_fly',.1),('blacksun','chloris_black_sun',.1),('corona','chloris_corona',0),('stalk2','chloris_stalk_ash',.12)): model(name,to,much)
    model('twinseed2','chloris_twin_seed_ash',.25,paint=char)
    model('gflower','chloris_white_flower',.1,paint=white)
    # 모델은 같고 그림만 다른 것
    for name,to,much in(('deadbloom2','chloris_dead_bloom_hot',.35),('dry_thorn','chloris_thorn_vines_ash',.1),('dry_link','chloris_lash_ash',0),('dry_blade','chloris_petal_ash',.2),('dry_wings','chloris_ash_wings',.15),('dry_post','root_pillar_ash',0),('dry_coil','vine_coil_ash',0)): skin(load(name),to,much)
    for p in('vine','poison','charm','melon','tree','sun','trap'): model(f'awk_{p}',f'grim_{p}',.1)
