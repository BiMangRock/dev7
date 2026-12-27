"""게임에 있는 떠돌이 상인을 도안에 쓸 크기로 줄인다. 실행: python3 trader_page.py ../out ../page/m"""
import json,base64,sys,os,pack
H=os.path.dirname(os.path.abspath(__file__))+'/src/'
b=lambda p:'data:image/png;base64,'+base64.b64encode(open(H+p,'rb').read()).decode()
m=json.load(open(H+'captive_trader.json')); drop=('cowl','mantle','blossom','pt','in','vines','nk','vn','lf')
G={g['name']:g for g in m['groups']}
def bad(n):
    while n:
        if n.startswith(drop) or n.endswith(('_wh','_vine')) or n in('face_fear','face_doll','face_pray','face_sleep'): return True
        n=G[n]['parent']
    return False
m['cubes']=[c for c in m['cubes'] if not bad(c['group'])]; m['groups']=[g for g in m['groups'] if not bad(g['name'])]; N={g['name'] for g in m['groups']}
m['anim']={k:v for k,v in m['anim'].items() if k in('idle','walk','bow','throw','wave')}
for a in m['anim'].values(): a['tracks']={k:v for k,v in a['tracks'].items() if k in N}
m=pack.slim(m); m['skins']={'trader':[b('captive_trader.png'),b('captive_trader_glow.png')]}; json.dump(m,open(sys.argv[2]+'/trader.json','w'),separators=(',',':')); print('trader',len(m['cubes']))
