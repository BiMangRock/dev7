"""좀비 도안의 모델과 그림. 앞은 -Z, +X가 몸의 오른쪽."""
import json,base64,io,random,math
from PIL import Image
import pathlib
A=str(pathlib.Path(__file__).resolve().parents[2]/'1.20.1/src/main/resources/assets/levelzombies')+'/'
H=lambda s:[tuple(int(c[i:i+2],16) for i in(0,2,4)) for c in s.split()]
BONE=H('4a4238 8f866e b9b095 dcd5bd f6f2e2')
def b64(im):
    b=io.BytesIO();im.save(b,'PNG');return 'data:image/png;base64,'+base64.b64encode(b.getvalue()).decode()
PIV=dict(head=(0,24,0),body=(0,12,0),right_arm=(6,22,0),left_arm=(-6,22,0),right_leg=(2,12,0),left_leg=(-2,12,0))
BASE=dict(head=((-4,24,-4),(8,8,8),(0,0)),body=((-4,12,-2),(8,12,4),(16,16)),right_arm=((4,12,-2),(4,12,4),(40,16)),left_arm=((-8,12,-2),(4,12,4),(32,48)),
 right_leg=((0,0,-2),(4,12,4),(0,16)),left_leg=((-4,0,-2),(4,12,4),(16,48)))
def rect(uv,size,f):
    u,v=uv;w,h,d=size
    return dict(right=(u,v+d,d,h),left=(u+d+w,v+d,d,h),up=(u+d,v,w,d),down=(u+d+w,v,w,d),back=(u+2*d+w,v+d,w,h),front=(u+d,v+d,w,h))[f]
FACES='right left up down back front'.split()
class Z:
    def __init__(s,name,skin,shirt,pants,seed=1,shorts=()):
        s.name=name;s.r=random.Random(seed);TH=512 if name[:2]=='a_' else 128;s.im=Image.new('RGBA',(128,TH));s.gl=Image.new('RGBA',(128,TH));s.cubes=[];s.at=[0,64,0]
        s.skin,s.shirt,s.pants=H(skin),H(shirt),H(pants)
        for p in BASE:
            for f in FACES:
                x0,y0,w,h=rect(BASE[p][2],BASE[p][1],f)
                for y in range(h):
                    for x in range(w):
                        t=s.skin
                        if p=='body': t=s.shirt
                        if 'arm' in p and (f=='up' or f not in('down',) and y<4+(x*7+len(f))%2): t=s.shirt
                        if 'leg' in p: t=s.pants
                        if 'leg' in p and (f=='down' or f!='up' and y>9+(x+len(f))%2): t=s.skin
                        k=s.r.choice([1,1,2,2,2,3])-(1 if f=='down' or (y==h-1 and f!='up') else 0)
                        s.im.putpixel((x0+x,y0+y),t[max(0,min(len(t)-1,k))]+(255,))
        for p,(o,z,uv) in BASE.items(): s.cubes.append(dict(name=p,group=p,org=list(o),size=list(z),infl=0,uv=list(uv)))
        for x,y in[(0,0),(1,0),(6,0),(7,0),(0,1),(7,1)]:s.px('head','front',x,y,s.skin[0])
        s.eyes('101010','101010');s.pat('head','front',2,6,['kkkk'],dict(k=s.skin[0]));s.pat('head','front',3,5,['kk'],dict(k=s.skin[1]))
    def px(s,p,f,x,y,c,glow=False):
        if isinstance(c,str):c=H(c)[0]
        X,Y,w,h=rect(BASE[p][2],BASE[p][1],f)
        if 0<=x<w and 0<=y<h:
            s.im.putpixel((X+x,Y+y),c+(255,))
            if glow:s.gl.putpixel((X+x,Y+y),c+(255,))
    def pat(s,p,f,x,y,rows,pal,glow=''):
        for j,r in enumerate(rows):
            for i,ch in enumerate(r):
                if ch in pal:s.px(p,f,x+i,y+j,pal[ch],ch in glow)
    def eyes(s,a,b,glow=False):
        for x,c in((1,a),(2,a),(5,b),(6,b)):s.px('head','front',x,4,c,glow)
    def cube(s,g,o,z,pal,infl=0,glow=False,mark=None):
        pal=H(pal) if isinstance(pal,str) else pal
        w,h,d=[max(1,math.ceil(v)) for v in z];W,HH=2*(w+d),h+d
        if s.at[0]+W>128:s.at[0]=0;s.at[1]+=s.at[2];s.at[2]=0
        u,v=s.at[0],s.at[1];s.at[0]+=W;s.at[2]=max(s.at[2],HH);assert v+HH<=128,s.name
        for f in FACES:
            x0,y0,fw,fh=rect((u,v),(w,h,d),f)
            for y in range(fh):
                for x in range(fw):
                    k=len(pal)//2+s.r.choice([-1,0,0,1])+(1 if f=='up' else -1 if f=='down' else 0);c=pal[max(0,min(len(pal)-1,k))]
                    if mark and f=='front' and (x,y) in mark:c=H(mark[(x,y)])[0]
                    s.im.putpixel((x0+x,y0+y),c+(255,))
                    if glow:s.gl.putpixel((x0+x,y0+y),c+(255,))
        s.cubes.append(dict(name='x%d'%len(s.cubes),group=g,org=list(o),size=list(z),infl=infl,uv=[u,v]));return s
    def bonearm(s,side='right'):
        """팔꿈치 아래 살이 없는 팔"""
        g=side+'_arm';s.cubes=[c for c in s.cubes if c['name']!=g];x=4 if side=='right' else -8
        s.cubes.append(dict(name=g,group=g,org=[x,18,-2],size=[4,6,4],infl=0,uv=list(BASE[g][2])))
        s.cube(g,(x+.6,13.5,-1),(1,5,2),BONE);s.cube(g,(x+2.4,13.5,-1),(1,5,2),BONE);s.cube(g,(x+.5,11.5,-1.5),(3,2,3),BONE)
        for i in range(3):s.cube(g,(x+.4+i*1.15,9.8,-1.6),(.8,2,1),BONE)
    def ribs(s,rows=7):
        s.pat('body','front',1,2,['kkkkkk','bbkkbb','kkbbkk','bbkkbb','kkbbkk','bbkkbb','rkbbkr'][:rows],dict(k='1c1016',b=BONE[3],r='5c1a24'))
    def jaw(s,pal=BONE):s.cube('head',(-3,23.2,-5.3),(6,2,2),pal,mark={(0,0):'2a1418',(2,0):'2a1418',(4,0):'2a1418'})
    def eye3(s,c,out=.25,side=0):
        for x in(1,-3):s.cube('head',(x,27,-4-out),(2,1,.6),c,glow=True)
        if side:
            s.cube('head',(3,27.2,-4.5),(side,.8,.5),c,glow=True);s.cube('head',(-3-side,27.2,-4.5),(side,.8,.5),c,glow=True)
    def done(s):
        gs=[dict(name=k,parent=None,pivot=list(v),rot=[0,0,0]) for k,v in PIV.items()]
        return dict(tw=128,th=128,groups=gs,cubes=s.cubes)
GREEN='2c4722 45692f 557e3b 638e46 739e55';SH='0b5a60 12777d 178a90 1f9ba0 35adb0';PA='25235c 2f2d74 393789 454299 524fa8'
M={};T={}
def add(z):
    M[z.name]=z.done();T[z.name]=b64(z.im)
    if z.gl.getbbox():T[z.name+'_glow']=b64(z.gl)
    IM[z.name]=z.im
IM={}
z=Z('g0',GREEN,SH,PA);add(z)
# ---- 등급 ----
z=Z('g1','2c4420 48692e 587d39 668d44 7a9c55',SH,PA,2)
z.pat('head','front',4,1,['..r','.r.','rr.','r..'],dict(r='7a1f28'));z.pat('head','front',0,5,['rr','.r'],dict(r='6d1c25'));z.eyes('c9c46a','101010')
z.pat('body','front',1,4,['..kk','.kss','ks..'],dict(k='0a4045',s='557e3b'));z.pat('head','front',2,6,['kwkw'],dict(k='2a1418',w='dcd5bd'))
for a in('right_arm','left_arm'):z.pat(a,'front',0,7,['r.r','r.r','.r.'],dict(r='7a1f28'))
add(z)
z=Z('g2','26382a 3d5740 4d6b4d 5c7c5b 6f8f6c','2a3b4c 364b5f 41586e 4d667d 5e788f','2a2630 35303d 413b4a 4d4657 5b5366',3)
z.eyes('ffd23c','ffd23c',True);z.pat('head','front',0,2,['.......s','sssssss.'],dict(s='1b1218'));z.pat('head','front',1,1,['w.w.w.'],dict(w='c9bfae'));z.pat('head','front',1,3,['w.w.w.'],dict(w='c9bfae'))
z.pat('head','front',4,5,['.rrr','rbrr','bkbr'],dict(r='6d1c25',b=BONE[3],k='1c1016'));z.pat('body','front',2,3,['rkkr','bbkb','kkbb','rbbr'],dict(r='5c1a24',k='1c1016',b=BONE[2]))
z.cube('head',(-3.6,24,-4.5),(4,1.4,1),BONE);add(z)
z=Z('g3','1a3c42 285660 346a72 427d84 589499','20303a 2a3f4b 344d5b 3f5b6b 4c6b7c','1c2230 262d3e 30384c 3b445a 47516a',4)
z.ribs();z.bonearm();z.jaw();z.eye3('38e0d8 7ffff4 d8fffa');z.pat('head','front',0,0,['kkkkkkkk','kkkkkkkk'],dict(k='17343a'));z.pat('head','front',1,3,['kkkkkk','kk..kk','.k..k.'],dict(k='0d1f24'))
z.pat('head','front',3,5,['kk'],dict(k='0d1f24'));add(z)
z=Z('g4','141012 231c1e 32292b 40363a 52474a','1b1416 281e20 34292b 413437 4f4043','151113 211b1e 2c2529 383035 453c42',5)
z.ribs();z.bonearm();z.bonearm('left');z.jaw();z.eye3('ff8a1c ffc04a fff0b0',side=1.6)
CR=dict(o='ff7a18',y='ffd060');z.pat('head','front',0,0,['..o...o.','.oy...o.','o.......','kkk..kkk','k.k..k.k','.o.kk.o.','..o..y..'],dict(CR,k='0c0809'),'oy')
for f in('right','left'):
    z.pat('head',f,1,1,['o...','oo.o','.yo.','..o.','.oo.'],CR,'oy')
    for l in('right_leg','left_leg'):z.pat(l,f,0,2,['o..','oy.','.o.','.oo','..o'],CR,'oy')
z.pat('body','back',1,2,['o....o','oo..oo','.oyyo.','..yo..','.oo...'],CR,'oy')
z.cube('head',(2.6,32.6,-2),(1.6,3,1.6),'2a1f22 3a2b2e 4a383b');z.cube('head',(-4.2,32.6,-2),(1.6,3,1.6),'2a1f22 3a2b2e 4a383b');z.cube('head',(3,35.4,-1.8),(1,1.6,1),'ff8a1c ffc04a',glow=True);z.cube('head',(-4,35.4,-1.8),(1,1.6,1),'ff8a1c ffc04a',glow=True);add(z)
z=Z('g5','1a1024 2a1a3a 38244d 48305f 5c4076','150c1e 20132e 2b1b3d 37244c 452f5e','120b1a 1b1127 251934 312243 3f2e54',6)
z.ribs();z.bonearm();z.bonearm('left');z.jaw(H('6b5a86 9c89ba c6b6de e8dcf8 ffffff'));z.eye3('b04cff d890ff ffffff',side=4)
CP=dict(o='a848ff',y='f0c8ff');z.pat('head','front',0,0,['b.o..o.b','bbo..obb','bbyoobbb','kkk..kkk','kkkbbkkk','bbbkkbbb','bkbbbbkb'],dict(CP,b='b9a8d0',k='0c0612'),'oy')
for f in('right','left'):z.pat('head',f,1,1,['o...','oo.o','.yo.','..o.','.oo.'],CP,'oy')
for y,w in((21,5),(17.5,6),(14,4.5)):z.cube('body',(-.75,y,3),(1.5,1.5,w),'6b5a86 9c89ba c6b6de')
for x,k in((3.2,1),(-5.2,-1)):z.cube('head',(x,31.5,-1),(2,5,2),'3a2850 4c3568 5f4581');z.cube('head',(x+.4+k*.8,36,-.6),(1.2,3.4,1.2),'9c89ba c6b6de');z.cube('head',(x+.6+k*1.6,39,-.4),(.8,1.6,.8),'c060ff f0c8ff',glow=True)
add(z)
# ---- 능력 ----
from abilities import build
for z in build(Z,H,BASE,FACES,rect,BONE):add(z)
from grim import make
for z in make(H,BASE,FACES,rect):add(z)
# ---- 모드 파일 그대로 ----
def mod(n):
    d=json.load(open(A+f'mob_models/{n}.json'));M[n]={k:d[k] for k in('tw','th','groups')};M[n]['cubes']=[{k:c[k] for k in('name','group','org','size','infl','uv')} for c in d['cubes']]
    IM[n]=Image.open(A+f'textures/entity/{n}.png').convert('RGBA')
    for s in('','_glow'):T[n+s]='data:image/png;base64,'+base64.b64encode(open(A+f'textures/entity/{n}{s}.png','rb').read()).decode()
for g in range(1,6):mod(f'armor_grade{g}')
mod('myth_hades');mod('myth_poseidon')
# ---- 조각으로 나눈 몸 ----
def turn(d,g,p):
    G={x['name']:x for x in d['groups']};g=G[g]
    while g:
        a,b,c=[math.radians(v) for v in g['rot']];x,y,z=[p[i]-g['pivot'][i] for i in range(3)]
        y,z=y*math.cos(a)-z*math.sin(a),y*math.sin(a)+z*math.cos(a);x,z=x*math.cos(b)+z*math.sin(b),-x*math.sin(b)+z*math.cos(b);x,y=x*math.cos(c)-y*math.sin(c),x*math.sin(c)+y*math.cos(c)
        p=[x+g['pivot'][0],y+g['pivot'][1],z+g['pivot'][2]];g=G.get(g['parent'])
    return p
def vox(n,only=None):
    out={};d=M[n];im=IM[n]
    for c in (d['cubes'][::-1] if n=='a_blazing' else d['cubes']):
        if 'px' in c or min(c['size'])<(.3 if n=='a_blazing' else 1.2):continue
        G={x['name']:x['parent'] for x in d['groups']};root=c['group']
        while G[root]:root=G[root]
        w,h,dd=[max(1,round(v)) for v in c['size']];o=c['org'];e=c['infl'];ow,oh,od=c['size']
        for f in FACES:
            x0,y0,fw,fh=rect(c['uv'],(w,h,dd),f)
            for y in range(0,fh,2):
                for x in range(0,fw,2):
                    p=im.getpixel((x0+min(x+1,fw-1),y0+min(y+1,fh-1)))
                    if p[3]<128:continue
                    a=min(1,(x+1)/fw);b=min(1,(y+1)/fh);L=lambda k,v:o[k]-e+v*([ow,oh,od][k]+2*e)
                    q=dict(front=(L(0,1-a),L(1,1-b),L(2,0)+1),back=(L(0,a),L(1,1-b),L(2,1)-1),right=(L(0,1)-1,L(1,1-b),L(2,1-a)),left=(L(0,0)+1,L(1,1-b),L(2,a)),up=(L(0,1-a),L(1,1)-1,L(2,1-b)),down=(L(0,1-a),L(1,0)+1,L(2,b)))[f]
                    q=[round(v,1) for v in turn(d,c['group'],q)];out.setdefault(tuple(round(v) for v in q),[-q[0],q[1],-q[2],'%02x%02x%02x'%p[:3],root])
    return list(out.values())
