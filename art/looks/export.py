"""등급과 능력의 몸을 두 버전의 리소스로 내보낸다. python3 art/looks/export.py"""
import json,math,pathlib,sys
sys.path.insert(0,str(pathlib.Path(__file__).parent))
from PIL import Image
from bodies import M,IM,T,BASE,vox
import base64,io
ROOT=pathlib.Path(__file__).resolve().parents[2]
OUT=[ROOT/v/'src/main/resources/assets/levelzombies' for v in('1.18.2','1.20.1')]
sin,cos,PI,TAU=math.sin,math.cos,math.pi,math.tau
ABILITIES='venom blazing frost thorns cursed vampiric explosive infectious'.split()
GRIM='adapt domain copy doom seal'.split()
LOOP=4
def pose(k,t):
    """딸린 뼈가 시각 t에 더 도는 각도(라디안)와 크기. 팔과 머리는 게임이 움직인다."""
    if k=='venom':return {f'sac{i}':(0,0,0,1+.13*sin(t*PI+i*1.3)) for i in range(5)}
    if k=='cursed':return {f'rag{n}{i}':((.1 if n=='f' else -.12)+.09*sin(t*PI+i*1.1),0,.05*sin(t*PI+i),1) for n in 'fb' for i in range(4)}
    if k=='vampiric':
        p={f'cape{i}':(.16+.12*sin(t*PI+i*.8),0,.04*sin(t*PI+i*1.4),1) for i in range(4)};p['heart']=(0,0,0,1+.22*max(0,sin(t*TAU))**4);return p
    if k=='explosive':return {'core':(0,0,0,.92+.2*(.5+.5*sin(t*TAU))**2)}
    if k=='infectious':
        p={f'ten{i}':(.14*sin(t*PI+i),0,.1*sin(t*PI+i*1.7),1) for i in range(4)};p.update({f'pu{i}':(0,0,0,1+.14*sin(t*TAU+i*1.4)) for i in range(5)})
        p.update({f'sh{i}':(.03*sin(t*PI+i),0,.03*cos(t*PI+i),1+.03*sin(t*PI+i*2)) for i in range(14)});return p
    if k=='domain':return {f'hem{i}':(.08*sin(t*PI+i),0,.08*cos(t*PI+i*1.3),1) for i in range(8)}
    if k=='doom':
        p={'jaw':(.1+.07*sin(t*PI),0,0,1)};p.update({f'rib{i}':(.16*sin(t*PI+i),0,.1*cos(t*PI+i),1) for i in range(2)})
        for i in range(10):p[f'hem{i}']=(.06*sin(t*PI+i*1.3),0,.06*cos(t*PI+i),1);p[f'in{i}']=(.04*sin(t*PI+i),0,.04*cos(t*PI+i*1.4),1)
        p.update({f'm5{s}{i}':(.05*sin(t*PI+i),0,(-1 if s=='r' else 1)*.06*sin(t*PI+i*.6),1) for s in 'rl' for i in range(3)});return p
    if k=='seal':
        p={'tag0':(-.05+.07*sin(t*PI),0,.03*sin(t*PI/2),1)};p.update({f'tag{i}':((-1 if i<3 else 1)*.07*(1+sin(t*PI+i)),0,.05*sin(t*PI+i*1.2),1) for i in range(1,5)})
        for i in range(10):p[f'hem{i}']=(.04*sin(t*PI+i*1.3),0,.04*cos(t*PI+i),1);p[f'in{i}']=(.03*sin(t*PI+i),0,.03*cos(t*PI+i),1)
        for i in range(2):p[f'hang{i}']=(.12*sin(t*PI+i*2),0,.1*cos(t*PI+i),1);p[f'tas{i}']=(.08*sin(t*PI+i),0,.1*sin(t*PI+i*2),1)
        for i in range(4):p[f'f{i}']=(.03*sin(t*PI+i),0,.03*sin(t*PI+i*2),1);p[f'fl{i}']=(.14*sin(t*PI+i*1.4),0,0,1)
        return p
    if k=='absorption':
        a=.2*sin(t*PI);p=dict(lipR=(0,-a,0,1),lipL=(0,a,0,1));p.update({f'tong{i}':(.12*sin(t*PI-i*.7),.16*sin(t*PI-i*.6),0,1) for i in range(5)});return p
    return {}
# 배의 입은 반쯤 벌리고 혀를 늘어뜨린 채로 굳힌다. 멀어서 움직이지 않을 때도 이 모습이다.
REST=dict(lipR=(0,-41,0),lipL=(0,41,0),**{f'tong{i}':(round(math.degrees(v),1),0,0) for i,v in enumerate((-.25,-.62,-.5,.1,.45))})
for m in('a_absorb','a_maw'):
    for g in M[m]['groups']:
        if g['name'] in REST:g['rot']=list(REST[g['name']])
def clip(k,names):
    tracks={};n=LOOP*8
    for i in range(n+1):
        t=i/8
        for b,(x,y,z,s) in pose(k,t).items():
            if b not in names:continue
            a=tracks.setdefault(b,dict(rotation=[],scale=[]))
            a['rotation'].append([round(t,3)]+[round(math.degrees(v),2) for v in(x,y,z)]);a['scale'].append([round(t,3)]+[round(s,3)]*3)
    for a in tracks.values():
        if all(not any(r[1:]) for r in a['rotation']):del a['rotation']
        if all(r[1]==1 for r in a['scale']):del a['scale']
    return dict(loop=dict(length=LOOP,linear=True,tracks=tracks)) if tracks else {}
def top(m,g,stop=None):
    par={x['name']:x['parent'] for x in m['groups']}
    while par[g] and g!=stop:g=par[g]
    return g
def need(k,m,g):
    """이 뼈가 보이기 시작하는 단계. 적응은 굳은 정도, 사망 선고와 봉인은 레벨이다."""
    par={x['name']:x['parent'] for x in m['groups']}
    while g:
        if k=='adapt' and g[:2]=='pl':return int(g[2:])//2+1
        if k=='doom' and g[:2] in('m3','m5'):return int(g[1])
        if k=='seal' and g in('f0','f1','f2','f3'):return 3 if g<'f2' else 5
        g=par[g]
    return 0
def limb(k,roots):
    """복사 좀비가 두르는 다른 능력의 팔다리. 제 몸 위에 덧입도록 조금 부풀린다."""
    m=M['a_'+k];n='c_'+k;M[n]=dict(m,groups=[g for g in m['groups'] if top(m,g['name']) in roots],cubes=[dict(c,infl=c['infl']+(.35 if c.get('name') in BASE else .12)) for c in m['cubes'] if top(m,c['group']) in roots])
    IM[n]=IM['a_'+k];T[n+'_glow']=T.get('a_'+k+'_glow');body(n,'copy_'+k,k)
def body(src,name,k=None):
    m=M[src];used={c['group'] for c in m['cubes']};par={g['name']:g['parent'] for g in m['groups']}
    for g in list(used):
        while par[g]:g=par[g];used.add(g)
    d=dict(tw=m['tw'],th=m['th'],groups=[g for g in m['groups'] if g['name'] in used],cubes=[dict(c) for c in m['cubes']])
    for c in d['cubes']:
        n=need(k,m,c['group'])
        if n:c['need']=n
    # 밑그림의 빈 아래쪽은 잘라 낸다.
    low=max(c['uv'][1]+sum(c['px'][1:] if 'px' in c else [math.ceil(v-.01) for v in c['size'][1:]]) for c in d['cubes']);th=next(h for h in(64,128,192,256,320,384,448,512) if h>=low);d['th']=th
    d['anim']=clip(k,used) if k else {}
    skin=IM[src].crop((0,0,d['tw'],th));g=T.get(src+'_glow');glow=Image.open(io.BytesIO(base64.b64decode(g.split(',')[1]))).convert('RGBA').crop((0,0,d['tw'],th)) if g else Image.new('RGBA',skin.size)
    for o in OUT:
        (o/'mob_models'/f'{name}.json').write_text(json.dumps(d,separators=(',',':')));skin.save(o/'textures/entity'/f'{name}.png',optimize=True);glow.save(o/'textures/entity'/f'{name}_glow.png',optimize=True)
    print(name,len(d['cubes']),th)
def pieces(src,name):
    """몸을 2칸짜리 조각으로 나눈 것. 앞은 +Z이고, 팔은 게임의 좀비처럼 앞으로 들려 있다."""
    flat=[]
    for x,y,z,c,root in vox(src):
        if 'arm' in root:
            a=1.4;v,w=y-22,z;y,z=22+v*cos(a)+w*sin(a),-v*sin(a)+w*cos(a)
        flat+=[round(x*10),round(y*10),round(z*10),int(c,16)]
    for o in OUT:
        (o/'voxels').mkdir(exist_ok=True);(o/'voxels'/f'{name}.json').write_text(json.dumps(flat,separators=(',',':')))
    print('voxels',name,len(flat)//4)
for g in range(1,6):body(f'g{g}',f'zombie_grade{g}');pieces(f'armor_grade{g}',f'armor_grade{g}')
for k in ABILITIES:body('a_'+k,'zombie_'+k,k)
for k in GRIM:body('a_'+k,'zombie_'+k,k);pieces('a_'+k,k)
for k,r in dict(frost=['right_arm'],blazing=['left_arm'],cursed=['head'],vampiric=['body'],infectious=['right_leg','left_leg']).items():limb(k,r)
body('a_absorb','zombie_absorption','absorption');body('a_maw','zombie_maw','absorption')
pieces('g5','grade5')
for k in('frost','blazing','venom','cursed'):pieces('a_'+k,k)
pieces('a_absorb','absorption')
