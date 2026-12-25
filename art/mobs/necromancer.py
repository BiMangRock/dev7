"""네크로맨서 좀비: 상자 모델 + 픽셀 텍스처 생성기.
좌표는 Blockbench와 같다 (Y가 위, 앞은 -Z, 1칸 = 1픽셀). 결과: model.json, texture.png, glow.png, .bbmodel"""
import json,base64,io,uuid,random,sys
from PIL import Image
OUT=sys.argv[1] if len(sys.argv)>1 else '.'
TW,TH=128,128
rgb=lambda h:tuple(int(h[i:i+2],16) for i in (1,3,5))
CLOTH=[rgb(c) for c in('#150b26','#24133f','#371c5e','#4b2a7e','#6540a3','#8a63c9')]
GOLD=[rgb(c) for c in('#5a3308','#a8691a','#e8a92c','#ffe07a')]
BONE=[rgb(c) for c in('#1d1430','#7d7663','#9d967f','#d2cdb8','#f4f1e4')]
SKIN=[rgb(c) for c in('#22331f','#36512f','#4a6e3e','#5f8a4e','#79a563')]
WOOD=[rgb(c) for c in('#21130f','#3a2419','#573826','#7a5438')]
CYAN=[rgb(c) for c in('#14607f','#2fb4d6','#7df0ff','#eaffff')]
tex=Image.new('RGBA',(TW,TH)); glow=Image.new('RGBA',(TW,TH))
rnd=random.Random(7)
groups=[];cubes=[]
def G(name,parent,pivot,rot=(0,0,0)): groups.append(dict(name=name,parent=parent,pivot=pivot,rot=rot))
# 텍스처 자리 배정: 높이가 큰 것부터 줄에 채운다
def C(name,group,org,size,paint,infl=0): cubes.append(dict(name=name,group=group,org=org,size=size,infl=infl,paint=paint))
def pack():
    x=y=row=0
    for c in sorted(cubes,key=lambda c:-(c['size'][1]+c['size'][2])):
        w,h,d=c['size'];W=2*(w+d);H=h+d
        if x+W>TW:x=0;y+=row;row=0
        assert y+H<=TH,('텍스처가 가득 참',c['name'])
        c['uv']=(x,y);x+=W;row=max(row,H)
def faces(c):
    w,h,d=c['size'];u,v=c['uv']
    return dict(east=(u,v+d,d,h),north=(u+d,v+d,w,h),west=(u+d+w,v+d,d,h),south=(u+2*d+w,v+d,w,h),up=(u+d,v,w,d),down=(u+d+w,v,w,d))
def paintall():
    for c in cubes:
        for f,(u,v,w,h) in faces(c).items():
            for y in range(h):
                for x in range(w):
                    p=c['paint'](f,x,y,w,h)
                    if p is None: continue
                    g=len(p)==4; p=p[:3]
                    tex.putpixel((u+x,v+y),p+(255,))
                    if g: glow.putpixel((u+x,v+y),p+(255,))
lit=lambda c:c+(1,)
cl=lambda ramp,i:ramp[max(0,min(len(ramp)-1,int(i)))]
SH=dict(north=0,south=0,east=0,west=-.4,up=1,down=-2)
def n(p=.18): r=rnd.random(); return -1 if r<p/2 else 1 if r>1-p/2 else 0
# --- 천: 세로 주름, 위는 밝고 아래는 어둡게
FOLD=[0,.5,1,0,-1,-.3,.6,0,-.9,.3,1,-.6]
def cloth(base=2.6,rag=0,trim=False,fold=1,seed=0):
    r=random.Random(seed);cut=[r.choice([0,0,1,2,rag]) for _ in range(40)] if rag else [0]*40
    def p(f,x,y,w,h):
        if f in('up','down'): return cl(CLOTH,base+SH[f]*.8+n(.15)*.6)
        o={'east':0,'north':3,'west':5,'south':2}[f]
        dep=h-1-y
        if rag and dep<cut[(x+o*3)%40]: return None
        if trim and dep==cut[(x+o*3)%40]+1 : return cl(GOLD,2 if f in('north','up') else 1)
        i=base+FOLD[(x+o+seed)%12]*fold*(.45+.55*y/max(1,h-1))+SH[f]+.5-1.0*y/max(1,h-1)+n(.12)*.5
        if rag and dep==cut[(x+o*3)%40]: i=0
        return cl(CLOTH,i)
    return p
def plain(ramp,base,var=.3):
    return lambda f,x,y,w,h: cl(ramp,base+SH[f]*.7+n(var)-(.8 if y==h-1 and h>2 else 0))
def grid(rows,pal): return lambda x,y: pal[rows[y][x]] if rows[y][x]!='.' else None
# --- 얼굴
S=dict(a=SKIN[0],b=SKIN[1],c=SKIN[2],d=SKIN[3],e=SKIN[4],k=BONE[0],y=lit(CYAN[2]),w=lit(CYAN[3]),t=BONE[4],u=BONE[3],v=BONE[2])
FACE=grid(["aaaaaaaa","abbbbbba","bccbbccb","bkkcckkb","bywccwyb","ccdbbdcc","cktktktc","bctutucb"],S)
def head(f,x,y,w,h):
    if f=='north': return FACE(x,y)
    return cl(SKIN,1.5+SH[f]*.6+n(.4)-(y>5))
# --- 두건: 앞이 뚫린 상자, 안쪽이 보인다
def hood(f,x,y,w,h):
    if f=='north':
        inside=(1<=x<=w-2 and y>=2) and not (y==2 and x in(1,w-2))
        if inside: return None
        edge=(y==1 and 2<=x<=w-3) or (x in(0,w-1) and y>=3) or (y==2 and x in(1,w-2))
        return cl(GOLD,2 if (x+y)%3 else 3) if edge else cl(CLOTH,4-(y>5)+n(.1))
    if f=='down': return None
    if f=='up': return cl(CLOTH,3.6+(1 if x in(4,5) else 0)-(y<3)*.8+n(.15))
    front=(x==w-1 if f=='east' else x==0 if f=='west' else False)
    if front and y>0: return cl(GOLD,1+(y%3>0))
    return cl(CLOTH,3.2+FOLD[(x+y//3)%12]*.7+SH[f]-1.5*y/h+n(.12)*.5)
def tip(b): return lambda f,x,y,w,h: cl(CLOTH,b+SH[f]*.7-(y==h-1)*.8+(x==w//2)*.5+n(.1))
# --- 몸통: 가운데 어두운 천과 금실, 갈비뼈 무늬
def torso(f,x,y,w,h):
    if f=='north':
        if x in(2,5): return cl(GOLD,2-(y>6))
        if x in(3,4):
            if y in(6,8): return BONE[3]
            return cl(CLOTH,.6+(y<5)*.5)
        if y in(5,7,9) : return BONE[3] if x in(1,6) else BONE[2]
        return cl(CLOTH,2.6-(y%2==0)*.9)
    return cloth(2.8)(f,x,y,w,h)
def mantle(f,x,y,w,h):
    if f in('up','down'): return cl(CLOTH,4+SH[f]*.5-.5+n(.15)*.6)
    if y==h-1: return None if (x%3==2) else cl(GOLD,1+(x%3==0))
    if y==h-2: return cl(GOLD,2+(x%3==1))
    return cl(CLOTH,3.8+FOLD[(x*2)%12]*.5+SH[f]-y*.4)
# --- 해골 (아이콘의 하데스 해골과 같은 색)
BP=dict(a=BONE[4],b=BONE[3],c=BONE[2],k=BONE[0],y=lit(CYAN[2]),w=lit(CYAN[3]),d=BONE[1])
SK=grid(["aaaaab","aaaaab","kkaakk","ywaawy","kkakkk","bakkab"],BP)
def skull(f,x,y,w,h):
    if f=='north': return SK(x,y)
    if f=='up': return BONE[4] if rnd.random()>.2 else BONE[3]
    if f=='down': return BONE[1]
    if y>=4 and f!='south' and (x==(w-2 if f=='east' else 1)): return BONE[1]
    return cl(BONE,4-(y>2)-(f in('west','south'))*.6-(y>4)+n(.12)*.5)
def jaw(f,x,y,w,h):
    if f=='north' and y==0: return BONE[4] if x%2==0 else BONE[0]
    return cl(BONE,3-(y>0)+SH[f]*.6)
BR=grid(["aaab","kaka","aaab",".kb."],BP|{'k':BONE[0]})
def brooch(f,x,y,w,h):
    if f=='north': return BR(x,y)
    if f!='up' and y==3: return None
    return cl(BONE,3+SH[f]*.6)
def horn(f,x,y,w,h): return cl(BONE,(4 if y<h/2 else 2.6)+SH[f]*.4+n(.2)*.5)
def wood(f,x,y,w,h):
    if f in('up','down'): return WOOD[1]
    return cl(WOOD,(2.4 if f in('north','east') else 1.3)+(-1 if y%7==3 else 0)+(1 if y%7==4 else 0)+n(.2)*.6)
def gold(f,x,y,w,h): return cl(GOLD,2+SH[f]*.8-(y==h-1 and h>1)+(x==0 and y==0))
def belt(f,x,y,w,h):
    if f=='north' and x in(3,4): return cl(GOLD,3-y)
    return cl(WOOD,2-y+SH[f]*.5+(x%3==0)*.6)
def soul(f,x,y,w,h):
    e=min(x,y,w-1-x,h-1-y); return lit(CYAN[3 if e>=1 else 2 if (x+y)%2 else 1])
def spark(f,x,y,w,h): return lit(CYAN[2 if f in('up','north','east') else 1])
def book(f,x,y,w,h):
    if f in('up','down'): return BONE[3] if 0<y<h-1 else CLOTH[1]
    if f in('north','south'): return BONE[3-(y%2)] if f=='north' else rgb('#5c1430')
    if x in(0,w-1) and y in(0,h-1): return GOLD[2]
    if f=='east' and x in(1,2) and y in(2,3): return lit(CYAN[2 if x==1 else 1])
    return rgb('#7d1d3f') if y<h-2 else rgb('#5c1430')
RUNE=[".yyyy.","yyyyyy","y.yy.y","y.yy.y","yyyyyy","yy..yy",".yyyy.",".y..y.","......","......"]
_cape=cloth(2.5,rag=4,trim=False,seed=5)
def cape(f,x,y,w,h):
    p=_cape(f,x,y,w,h)
    if f=='south' and p and 2<=x<=7 and 4<=y<14 and RUNE[y-4][x-2]=='y': return lit(CYAN[2 if y==4 else 1])
    if f=='south' and p and x in(0,w-1): return cl(GOLD,1+(y%3>0))
    return p
def fpanel(f,x,y,w,h):
    p=_fp(f,x,y,w,h)
    if f=='north' and p:
        if x in(3,6): return cl(GOLD,2-(y>5))
        if x in(4,5): return cl(CLOTH,.8+(y%4==0))
    return p
_fp=cloth(2.8,rag=3,seed=1)

G('root',None,(0,0,0))
G('body','root',(0,24,0))
C('torso','body',(-4,12,-2),(8,12,4),torso,.25)
C('mantle','body',(-6,20,-4),(12,4,8),mantle,.2)
C('brooch','body',(-2,19,-5),(4,4,1),brooch)
C('belt','body',(-4,11,-2),(8,2,4),belt,.7)
G('book','body',(-5,12,0),(0,0,-6)); C('book','book',(-7,7,-2),(2,5,4),book)
G('cape','body',(0,23,3.5),(-7,0,0)); C('cape','cape',(-5,3,3.5),(10,20,1),cape)
for k,o,s,piv,r,p in[('skirt_front',(-5,1,-3),(10,11,1),(0,12,-2.5),(5,0,0),fpanel),('skirt_back',(-5,1,2),(10,11,1),(0,12,2.5),(-5,0,0),cloth(2.2,rag=3,seed=2)),
    ('skirt_right',(4,1,-3),(1,11,6),(4.5,12,0),(0,0,5),cloth(2.6,rag=3,seed=3)),('skirt_left',(-5,1,-3),(1,11,6),(-4.5,12,0),(0,0,-5),cloth(2.6,rag=3,seed=4))]:
    G(k,'body',piv,r); C(k,k,o,s,p)
G('head','root',(0,24,0),(4,0,0))
C('head','head',(-4,24,-4),(8,8,8),head)
C('hood','head',(-5,23,-6),(10,10,11),hood)
G('hood_tip','head',(0,32,3),(-24,0,0)); C('hood_tip','hood_tip',(-3,27,3),(6,6,4),tip(3.2))
G('hood_tail','hood_tip',(0,31,7),(-28,0,0)); C('hood_tail','hood_tail',(-2,28,6),(4,3,4),tip(2.8))
G('right_arm','root',(6,22,0),(48,-6,9)); G('left_arm','root',(-6,22,0),(72,14,0))
for s,x in(('right',4),('left',-8)):
    C(s+'_arm',s+'_arm',(x,12,-2),(4,12,4),plain(SKIN,2.6,.5))
    C(s+'_sleeve',s+'_arm',(x,16,-2),(4,8,4),cloth(3,seed=6),.4)
    C(s+'_cuff',s+'_arm',(x-1,14,-3),(6,5,6),cloth(3,rag=2,trim=True,seed=8))
for s,x in(('right',0),('left',-4)):
    G(s+'_leg','root',(x+2,12,0)); C(s+'_leg',s+'_leg',(x,0,-2),(4,12,4),lambda f,x,y,w,h: cl(SKIN,2+SH[f]*.6+n(.5)) if y<7 else cl(WOOD,1.6+SH[f]*.6-(y==11)+(y==7)))
# 지팡이: 손(6,13)에서 팔 기울기를 되돌려 세운다
G('staff','right_arm',(6,13,-1),(-46,0,-6))
C('staff_low','staff',(5.5,-1,-1.5),(1,17,1),wood,.25)
C('staff_high','staff',(5.5,16,-1.5),(1,13,1),wood,.25)
C('grip','staff',(5,20,-2),(2,2,2),gold); C('collar','staff',(4.5,27,-2.5),(3,1,3),gold,.1); C('ferrule','staff',(5,-2,-2),(2,2,2),gold)
G('staff_skull','staff',(6,28,-1)); C('staff_skull','staff_skull',(3,29,-4),(6,6,6),skull); C('jaw','staff_skull',(4,28,-4),(4,2,3),jaw,-.1)
for s,x,sg in(('r',9,1),('l',2,-1)):
    G('horn_'+s,'staff_skull',(x+.5,33,-1),(0,0,-40*sg)); C('horn_'+s,'horn_'+s,(x,33,-2),(1,4,2),horn,.15)
    G('horn_tip_'+s,'horn_'+s,(x+.5,37,-1),(0,0,55*sg)); C('horn_tip_'+s,'horn_tip_'+s,(x,37,-1.5),(1,3,1),horn)
# 왼손 위의 영혼불
G('orb','left_arm',(-6,7,-1),(0,45,0)); C('orb','orb',(-7.5,5.5,-2.5),(3,3,3),soul)
G('sparks','left_arm',(-6,7,-1))
for i,(a,b,c) in enumerate([(3,1,0),(-3,-1,1),(0,2,-3),(1,-2,3)]): C('spark%d'%i,'sparks',(-6.5+a,6.5+b,-1.5+c),(1,1,1),spark)
pack();paintall()

# 동작: 키프레임 [초, x, y, z] (기본 자세에 더하는 각도/위치)
R='rotation';P='position'
ANIM=dict(
 idle=dict(length=3,tracks={'body':{P:[[0,0,0,0],[1.5,0,-.3,0],[3,0,0,0]]},'head':{R:[[0,0,0,0],[1.5,3,4,0],[3,0,0,0]],P:[[0,0,0,0],[1.5,0,-.3,0],[3,0,0,0]]},
  'right_arm':{R:[[0,0,0,0],[1.5,-3,0,0],[3,0,0,0]]},'staff':{R:[[0,0,0,0],[1.5,3,0,0],[3,0,0,0]]},'left_arm':{R:[[0,0,0,0],[1.5,5,0,-3],[3,0,0,0]]},
  'cape':{R:[[0,0,0,0],[1.5,-3,0,0],[3,0,0,0]]},'orb':{R:[[0,0,0,0],[1.5,0,180,0],[3,0,360,0]]},'sparks':{R:[[0,0,0,0],[1.5,0,-180,0],[3,0,-360,0]]}}),
 walk=dict(length=1.2,tracks={'right_leg':{R:[[0,24,0,0],[.6,-24,0,0],[1.2,24,0,0]]},'left_leg':{R:[[0,-24,0,0],[.6,24,0,0],[1.2,-24,0,0]]},
  'skirt_front':{R:[[0,17,0,0],[.3,2,0,0],[.6,17,0,0],[.9,2,0,0],[1.2,17,0,0]]},'skirt_back':{R:[[0,-17,0,0],[.3,-2,0,0],[.6,-17,0,0],[.9,-2,0,0],[1.2,-17,0,0]]},
  'root':{P:[[0,0,-.6,0],[.3,0,0,0],[.6,0,-.6,0],[.9,0,0,0],[1.2,0,-.6,0]],R:[[0,0,0,1.5],[.6,0,0,-1.5],[1.2,0,0,1.5]]},
  'cape':{R:[[0,-14,0,0],[.3,-19,0,0],[.6,-14,0,0],[.9,-19,0,0],[1.2,-14,0,0]]},'right_arm':{R:[[0,-6,0,0],[.6,6,0,0],[1.2,-6,0,0]]},'staff':{R:[[0,6,0,0],[.6,-6,0,0],[1.2,6,0,0]]},
  'left_arm':{R:[[0,5,0,0],[.6,-5,0,0],[1.2,5,0,0]]},'orb':{R:[[0,0,0,0],[1.2,0,180,0]]},'sparks':{R:[[0,0,0,0],[1.2,0,-360,0]]}}),
 summon=dict(length=2.6,tracks={'right_arm':{R:[[0,0,0,0],[.7,75,0,0],[1.1,75,0,0],[1.3,-8,0,0],[2,-8,0,0],[2.6,0,0,0]]},'staff':{R:[[0,0,0,0],[.7,-70,0,0],[1.1,-70,0,0],[1.3,8,0,0],[2,8,0,0],[2.6,0,0,0]]},
  'left_arm':{R:[[0,0,0,0],[.7,-45,0,-25],[1.1,-45,0,-25],[1.3,70,0,-10],[2,75,0,-10],[2.6,0,0,0]]},'head':{R:[[0,0,0,0],[.7,16,0,0],[1.1,16,0,0],[1.3,-14,0,0],[2,-12,0,0],[2.6,0,0,0]]},
  'cape':{R:[[0,0,0,0],[.7,0,0,0],[1.3,-30,0,0],[2,-12,0,0],[2.6,0,0,0]]},'orb':{R:[[0,0,0,0],[2.6,0,720,0]],'scale':[[0,1,1,1],[.7,.3,.3,.3],[1.3,2.2,2.2,2.2],[2,1.8,1.8,1.8],[2.6,1,1,1]]},
  'sparks':{R:[[0,0,0,0],[2.6,0,-1080,0]],'scale':[[0,1,1,1],[1.3,1.9,1.9,1.9],[2,1.7,1.7,1.7],[2.6,1,1,1]]}}))

from boxkit import write_bbmodel,write_view,make_ready
ANIM['summon_ready']=make_ready(ANIM['summon'],.7,2)
tex=tex.crop((0,0,TW,TH));tex.save(OUT+'/necromancer.png');glow.save(OUT+'/necromancer_glow.png')
write_bbmodel(OUT+'/necromancer.bbmodel','necromancer',groups,cubes,ANIM,tex)
write_view(OUT+'/necromancer.json',groups,cubes,ANIM,tex,glow)
print('necromancer',len(cubes),'cubes',len(groups),'groups')
