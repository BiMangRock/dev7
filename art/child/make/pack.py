"""모델을 도안 화면이 읽을 파일로 줄인다. 실행: python3 pack.py <모델 폴더> <도안 페이지의 m 폴더> [이름 ...]"""
import json,sys,os,glob,io,base64
from PIL import Image
import ember
I,O=sys.argv[1]+'/',sys.argv[2]+'/'
def thin(ks,tol):
    """곧은 선 위의 키를 뺀다. 화면용 파일만 줄이고, 게임에 넣을 원본은 고르게 둔다"""
    keep=[0]; i=0
    while i<len(ks)-1:
        j=i+1
        while j+1<len(ks):
            a,b=ks[i],ks[j+1]
            if all(abs(a[n]+(b[n]-a[n])*(q[0]-a[0])/(b[0]-a[0])-q[n])<=tol for q in ks[i+1:j+1] for n in(1,2,3)): j+=1
            else: break
        keep.append(j); i=j
    return [ks[q] for q in keep]
def slim(m):
    G={g['name']:i for i,g in enumerate(m['groups'])}; f=lambda v,n=2:[round(q,n) for q in v]
    m['groups']=[[g['name'],G.get(g['parent'],-1),f(g['pivot'],3),f(g['rot'])] for g in m['groups']]
    m['cubes']=[[G[c['group']],f(c['org'],3),c['size'],round(c['infl'],3),c['uv']] for c in m['cubes']]
    for a in m['anim'].values():
        for b in list(a['tracks']):
            t=a['tracks'][b]
            for p in list(t):
                z=1 if p=='scale' else 0; ks=[[round(k[0],3)]+f(k[1:],1 if p=='rotation' else 2) for k in t[p]]
                if all(k[1:]==ks[0][1:] for k in ks): ks=ks[:1]
                if len(ks)==1 and all(abs(v-z)<.02 for v in ks[0][1:]): del t[p]; continue
                t[p]=thin(ks,.7 if p=='rotation' else .03 if p=='scale' else .06) if a.get('linear') else ks
            if not t: del a['tracks'][b]
    return m
if __name__=='__main__':
    for p in sorted(glob.glob(I+'*.json')):
        n=os.path.basename(p)[:-5]
        if sys.argv[3:] and n not in sys.argv[3:]: continue
        m=json.load(open(p)); t,g=m.pop('tex'),m.pop('glow'); skins=m.pop('skins',None) or {'flower':[t,g]}
        if n.startswith(('teen_','adult_','grown_')): skins['fire']=ember.burn(t,g,m['cubes'])
        m=slim(m); m['skins']=skins; json.dump(m,open(O+n+'.json','w'),separators=(',',':')); print(n,os.path.getsize(O+n+'.json')//1024,'KB')
