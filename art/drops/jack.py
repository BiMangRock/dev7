"""미친 광대 잭. 실행: python3 jack.py <결과 폴더>
깜짝 상자 인형이라 목이 용수철이고, 등에 태엽 손잡이가 있다. 픽셀이 두 배 촘촘하다 (게임에서는 0.5배로 그린다).
얼굴은 두 안: jack은 1안(이를 드러낸 나무 인형 턱), jack2는 2안(매끈한 도자기 얼굴). 안마다 텍스처만 다섯: jack_red, jack_blue(본체의 모자 색), jack_laugh(빨강 잭), jack_weep(파랑 잭), jack_mad(광폭화).
검정 분신은 jack_black(텍스처만). 하드의 잭은 jackh, 앙코르의 거대 잭은 jackg로 따로 저장한다 (얼굴 1안 바탕)."""
import sys,os,math
from boxkit import *
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'; os.makedirs(OUT,exist_ok=True); R='rotation';P='position';S='scale'
sn=math.sin; TAU=2*math.pi
RD=ramp('4a0614 84101e c01f2c e8443c ff8a66 ffc8a4'); BU=ramp('0c1c54 163a94 2464cc 3f94ee 7cc6ff c8ecff')
PL=ramp('120a1c 22122f 351d47 4c2b62 6c4384 9268a8'); IV=ramp('8c7a68 b8a68c dccdae f2e8cc fff8e4 ffffff')
GO=ramp('5c3206 9c600c d8961c f8c838 ffe880 fffbd0'); PK=ramp('a83c74 d8609c f48cbc ffb4d4 ffd8e8 fff0f6'); SK=ramp('3c70a8 5c9cd0 84c4ec acdcf8 d0f0ff f0fcff')
PORC=ramp('8c8090 b4a8b0 d8ccca f0e6dc fcf6ec ffffff'); ST=ramp('24222c 484856 74788a a4acbc d4dce6 ffffff'); K=rgb('#140a1c')
VARIANTS=('red','blue','laugh','weep','mad')
FIRE=ramp('a01c08 e0440c ff8420 ffb830 ffe470 fffbd8')
# 색을 통째로 바꾸는 모습: 옷 색, PL, GO, IV, PK, SK, PORC, K 순서
PALS=dict(black=(ramp('08080e 12121c 1e1e2c 2e2e42 4c4c6c 9090bc'),ramp('5c5c70 84849c acacc0 d0d0e0 ececf6 ffffff'),ramp('1e0c40 40208a 6c38cc a068ff d0a8ff f6ecff'),ramp('4a4a58 787888 a8a8b8 d4d4e0 f0f0f8 ffffff'),ramp('4c4c60 74748c a0a0b8 ccccdc ececf4 ffffff'),ramp('14141e 20202e 303044 464660 6c6c8c a0a0c0'),ramp('06060a 0c0c14 16161f 22222e 343446 585874'),rgb('#f4f0ff')),
 hard=(ramp('2c0410 5a0a1c 921426 c8202c f0503c ffa070'),ramp('08060c 14101c 221a2e 342842 4c3c5c 6c587c'),GO,ramp('4c2c28 80584c b49480 dcc8ac f2e4cc fff6e4'),FIRE,FIRE,ramp('5c5058 8c7c80 b8a8a4 dccfc4 f0e6d8 fffaf0'),K))
# 얼굴 위쪽 16x12. x=0은 잭의 오른쪽 (보는 사람의 왼쪽)
FACES=dict(
 grin=["cccccccccccccccc","cccccccccccccccc","ccccaccccckkkccc","cccaaacccckcckkc","cckkkkkcccccccck","ckkYYkkccckkkkkc","ckkYWkkcckkYYkkc","cckkkkkcckkYWkkc","cccaaacccckkkkcc","mccacccccccccccm","mmcccccccccccckm","cmmkkkkkkkkkkmmc"],
 laugh=["cccccccccccccccc","cccccccccccccccc","cccccccccccccccc","ccckkccccccckkcc","cckYYkccccckYYkc"[:16],"ckYccYkccckYccYk","ckccccYcccYcccck","cccccccccccccccc","caaccccccccccaac","maaaccccccccaaam","mmcccccccccccckm","cmmkkkkkkkkkkmmc"],
 weep=["cccccccccccccccc","cccccccccccccccc","ccccckccccckcccc","ccckkcccccckkccc","cckccccccccccckc","ckkkkkccccckkkkk"[:16],"ckYWYkccccckYWYk"[:16],"cckkkccccccckkkc"[:16],"ccTTcccccccccTTc","ccTTcccccccccTTc","cccTcccccccccTcc","ccccckkkkkkccccc"],
 hard=["cccceccccccccccc","cccceecccccccccc","kkkcceccccccckkk","ckkkkcecccckkkkc","cckkkkkcckkkkkcc","ckYYYYkcckkkkkkc","ckYWWYkckkkRRkkk","cckYYkkckkkRRkkk","ccckkkcccckkkkkc","mccccccccccekkcm","mmccccccccceccmm","cmmkkkkkkkkkkmmc"],
 mad=["ccccccccxccccccc","ccccccccxccccccc","ckkcccccxxccckkc","cckkkccccxcckkcc","cckkkkkcxxccccck","ckRRRRkcxcckkkkc","ckRWWRkcxckBBBBk","ckkRRkkxxckBWWBk","cckkkkcxccckkkkc","mccacccxccccTTcm","mmccccxxccccTTkm","cmmkkkkxkkkkkmmc"])
# 2안: 턱까지 이어진 매끈한 도자기 얼굴 16x16. 아래 네 줄은 움직이는 턱이다. t와 u는 이, p는 볼
FACES2=dict(
 grin=["cccccccccccccccc","cccccccccccccccc","ccccaccccccacccc","cccaaaccccaaaccc","cccaaaccccaaaccc","cckkkkcccckkkkcc","cckWYkcccckYWkcc","cckYYkcccckYYkcc","ccckkcccccckkccc","ckccaccccccaccck","ckkcaccccccaccKk".replace("K","k"),"cckktututututkcc","ccccktututukcccc","ccccckkkkkkccccc","cccccccccccccccc","dccccccccccccccd"],
 laugh=["cccccccccccccccc","cccccccccccccccc","ccccaccccccacccc","cccaaaccccaaaccc","cccckkcccckkcccc","ccckRRkcckRRkccc","cckRcckcckccRkcc","ckkccccccccccckk","ccpppccccccpppcc","kkpppccccccpppkk","kkkccccccccccckk","cktututututututk","cckutututututukc","ccckkutututukkcc","ccccckkkkkkccccc","dccccccccccccccd"],
 weep=["cccccccccccccccc","cccccccccccccccc","cccccccccccccccc","cccckkcccckkcccc","cckkcccccccckkcc","cckkkkcccckkkkcc","ckYYWYkcckYWYYkc","ckYYYYkcckYYYYkc","cckTTkcccckTTkcc","cccTTccccccTTccc","cccTTccccccTTccc","ccccTcccccccTccc","cccccckkkkcccccc","ccTcckcccckccccc","ccccccccccccTccc","dccccccccccccccd"],
 mad=["ccccccccxccccccc","cccccccxxccccccc","ckkcccccxcccckkc","cckkkcccxxckkkcc","ccckkkcccxckkccc","cckkkkkccxkkkkkc","ckRRRRkcxxkBBBBk","ckRWWRkcxckBWWBk","ckRRRRkcxckBBBBk","kckkkkccxxkTTkck","kkcacccccxcTTckk","kktkutktkutkutkk","ckuktuktuktuktkc","cckktkutktkutkcc","cccckkkkxkkkkccc","dcccccccxxcccccd"])
BASE=(PL,GO,IV,PK,SK,PORC,K)
def build(v,style=1):
    m=Model({1:'jack',2:'jack2',3:'jackh',4:'jackg'}[style],256,256,seed=21); G=m.G; C0=m.C
    red=lambda x: v in('red','laugh') or v=='mad' and x>=0
    acc=lambda x: RD if red(x) else BU
    PL,GO,IV,PK,SK,PORC,K=BASE
    if v in PALS: AC,PL,GO,IV,PK,SK,PORC,K=PALS[v]; acc=lambda x: AC
    hard=v=='hard'; giant=style==4; NK=14 if giant else 5
    def C(name,g,org,size,paint,infl=0,share=None):
        """칠하는 함수에 몸 전체 기준의 x좌표를 함께 넘긴다"""
        x0,W=org[0],size[0]
        C0(name,g,org,size,lambda f,x,y,w,h:paint(f,x,y,w,h,x0+W-1-x+.5 if f in('north','up','down') else x0+x+.5 if f=='south' else x0+W-.1 if f=='east' else x0+.1),infl,share and share+('' if v!='mad' or True else ''))
    lightc=lambda x: IV if v in('red','blue') else (acc(x) if v!='mad' else acc(x)); darkc=lambda x: PL
    def harl(b=0,sz=4):
        """마름모 무늬. 만나는 점에 금색 못"""
        def p(f,x,y,w,h,X):
            if f in('up','down'): return cl(PL,1.5+(f=='up'))
            q=abs((x+.5-w/2+3)%6-3); on=q/3+abs((y+.5)%8-4)/4<1
            i=(2.9 if on else 2)+b+SH[f]*.7+m.n(.14)*.5-(.9 if x==w-1 else 0)+(.5 if x==1 else 0)
            if q>2 and y%8 in(0,7): return cl(GO,3)
            rp=lightc(X) if on else PL
            return cl(rp,round(i))
        return p
    def solid(rp,b,var=.16): 
        return lambda f,x,y,w,h,X: cl(rp(X) if callable(rp) else rp,round(b+SH[f]*.75+m.n(var)*.6+(.6 if y==0 and f not in('up','down') else 0)-(.8 if h>2 and y==h-1 and f not in('up','down') else 0)))
    def stripe(n,b=2.4,vert=False,alt=None):
        return lambda f,x,y,w,h,X: cl(((alt or PL) if ((x+OFF[f]*w if vert else y)//n)%2 else lightc(X)),round(b+.5+SH[f]*.7-(.7 if x==w-1 else 0)+m.n(.1)*.5))
    def bell(name,g,at,s=4):
        x,y,z=at; C(name,g,(x-s/2,y-s/2,z-s/2),(s,s,s),lambda f,i,j,w,h,X: K if f not in('up','down') and (j==h-2 and 0<i<w-1 if s>2 else False) else cl(GO,round(2.6+SH[f]*.5+(1.4 if i==1 and j<=1 else 0)-(j==h-1)*.9)),0,share=f'bell{s}')
    def pom(name,g,at,s=4,rp=None):
        x,y,z=at; q=lambda f,i,j,w,h,X: cl(rp or acc(X),round(2.9+SH[f]*.5+((i*3+j*5)%4==0)*.9-((i+j*2)%5==0)*.9))
        C(name,g,(x-s/2,y-s/2,z-s/2),(s,s,s),q); C(name+'b',g,(x-s/2+1,y-s/2-.6,z-s/2+1),(s-2,s+1,s-2),q); C(name+'c',g,(x-s/2+1,y-s/2+1,z-s/2-.6),(s-2,s-2,s+1),q)
    G('root',None,(0,0,0)); G('fig','root',(0,0,0)); HIP=32
    # ---- 다리: 짧은 호박 바지, 줄무늬 스타킹, 코가 말린 신발
    for s,n in((1,'right'),(-1,'left')) if not giant else ():
        x=s*4.6; G(n+'_leg','fig',(x,HIP,0)); C(n+'_puff',n+'_leg',(x-4.5,HIP-10,-5),(9,10,10),lambda f,i,j,w,h,X:cl(acc(X) if (i//2)%2 else lightc(X) if v in('red','blue') else PL,round(2.7+SH[f]*.7-(j>7)*.8+(j<2)*.3)),.2)
        C(n+'_cuff',n+'_leg',(x-3.5,HIP-12,-4),(7,2,8),solid(GO,2.4)); C(n+'_thigh',n+'_leg',(x-2.5,17,-2.5),(5,8,5),stripe(2))
        G(n+'_shin',n+'_leg',(x,18,0)); C(n+'_shin',n+'_shin',(x-2.5,3,-2.5),(5,15,5),stripe(2),-.1)
        G(n+'_foot',n+'_shin',(x,4,0)); C(n+'_foot',n+'_foot',(x-3.5,0,-7),(7,5,11),lambda f,i,j,w,h,X: PL[1] if j==h-1 and f not in('up','down') or f=='down' else cl(acc(X),round(2.6+SH[f]*.5+(j==0)*.8)))
        G(n+'_toe',n+'_foot',(x,2.5,-6.5),(24,0,0)); C(n+'_toe',n+'_toe',(x-3,0,-13),(6,5,7),lambda f,i,j,w,h,X: PL[1] if f=='down' else cl(IV if v in('red','blue') else acc(X),round(2.8+SH[f]*.5+(j==0)*.6)))
        G(n+'_tip',n+'_toe',(x,2.5,-12.5),(48,0,0)); C(n+'_tip',n+'_tip',(x-1.5,.5,-17),(3,3,5),solid(acc,2.6)); bell(n+'_tipbell',n+'_tip',(x,2,-18.5),4)
    # ---- 몸통
    G('body','fig',(0,HIP,0))
    C('hips','body',(-7,HIP-2,-4.5),(14,5,9),solid(PL,2.2)); C('waist','body',(-6,HIP+2,-4),(12,7,8),harl()); C('chest','body',(-7.5,HIP+8,-4.5),(15,9,9),harl(.2))
    C('belt','body',(-6.5,HIP+1,-4.5),(13,2,9),lambda f,x,y,w,h,X: cl(GO,2+(x%3==0)*1.2),.5)
    # 열쇠 구멍이 있는 상자 자물쇠 모양 버클
    C('buckle','body',(-2.5,HIP-.5,-6),(5,5,1),m.on(lambda f,x,y,w,h: cl(GO,3+(y==0)-(y==h-1)*1.4),'north',[".....","..k..",".kkk.","..k.."],dict(k=K)) and (lambda f,x,y,w,h,X: K if f=='north' and (x,y) in((2,1),(1,2),(2,2),(3,2),(2,3)) else cl(GO,3+(y==0)-(y==h-1)*1.4)),.1)
    for i in range(3): pom(f'pom{i}','body',(0,HIP+7+i*4,-5.4),3)
    # 태엽 손잡이
    G('key','body',(0,HIP+11,4.5)); C('key_shaft','key',(-1,HIP+10,4.5),(2,2,6),solid(GO,2.4))
    C('key_mid','key',(-2,HIP+9,9.4),(4,4,3),solid(GO,2.8))
    for s in(-1,1): C(f'key_w{s+1}','key',(2 if s>0 else -10,HIP+6.5,9.9),(8,9,2),lambda f,x,y,w,h,X: PL[0] if f in('north','south') and 2<=x<=5 and 2<=y<=6 else None if f in('north','south') and (x in(0,w-1) and y in(0,h-1)) else cl(GO,round(2.9+SH[f]*.4+(y==0)*.9-(y==h-1)*.9)),share='kw')
    # 끝이 뾰족한 옷자락 여덟 장과 방울
    ring=lambda r,a,y:(-r*math.sin(math.radians(a)),y,-r*.75*math.cos(math.radians(a)))
    for i in range(8):
        a=45*i+22.5; at=ring(6.6,a,HIP+1.5); n=f'tail{i}'; L=13 if i%2 else 10; G(n,'body',at,(34,a,0)); sx=at[0]
        C(n,n,(at[0]-3.5,at[1]-L,at[2]),(7,L,0),lambda f,x,y,w,h,X,i=i,sx=sx: None if abs(x-3)>3.4*(1 if y<h*.35 else (h-y)/(h*.65)) else cl(GO,3) if abs(x-3)>3.4*(1 if y<h*.35 else (h-y)/(h*.65))-1 else cl(acc(sx) if i%2 else PL if v not in('red','blue') else IV,round(2.6-(f=='south')*.6+(x==2)*.5)),.1)
        bell(n+'b',n,(at[0],at[1]-L-1,at[2]),3)
    # 주름 옷깃 두 겹
    G('ruff','body',(0,HIP+17,0))
    for q,(n_,W,L,t,rp) in enumerate(((12,7,9,98,0),(10,6,7,72,1))):
        for i in range(n_):
            a=360/n_*i+q*18; at=ring(3.6,a,HIP+16.6+q*1.3); n=f'ruff{q}_{i}'; G(n,'ruff',at,(-t+(10 if i%2 else 0),a,0)); sx=at[0]
            C(n,n,(at[0]-W/2,at[1],at[2]),(W,L,0),lambda f,x,y,w,h,X,q=q,sx=sx: None if (x in(0,w-1) and y<2) else cl(acc(sx),2+(x%2)) if y<2 else cl(IV,round(3.6-(x%2)*1.3-(f=='south')*.6-(y>h-3)*1)) if q==0 else cl(acc(sx) if v in('red','blue') else IV,round(3.2-(x%2)*1.2)),.1)
    # ---- 거대 잭은 다리 대신 굵은 용수철로 상자에 이어진다
    if giant:
        for i in range(12):
            y=HIP-4-i*3; G(f'coil{i}','fig',(0,y,0),(6 if i%2 else -6,0,7 if i%2 else -7))
            for k,(o,z) in enumerate((((-7,y,-7),(14,2,2)),((-7,y,5),(14,2,2)),((-7,y,-5),(2,2,10)),((5,y,-5),(2,2,10)))): C(f'coil{i}_{k}',f'coil{i}',o,z,lambda f,x,y_,w,h,X: cl(ST,round(2.8+SH[f]*.6+((x+y_)%5==1)*1.2)),0,share=f'co{k//2}')
    # ---- 하드: 등 뒤로 길게 늘어진 단장 외투 자락
    if style>2:
        for s in(-1,1): G(f'coat{s+1}','body',(s*4,HIP+4,5),(-10,0,s*7)); C(f'coat{s+1}',f'coat{s+1}',(s*4-4.5,HIP-22,5),(9,26,1),lambda f,x,y,w,h,X: None if y>h-1-abs(x-w/2+.5)*1.1 else cl(GO,3) if x in(0,w-1) or y>h-3-abs(x-w/2+.5)*1.1 else cl(PL if f=='south' else acc(X),round(2.6+(x%3==1)*.6-(y>15)*.6)))
    # ---- 용수철 목
    par='body'
    for i in range(NK):
        n=f'neck{i}'; y=HIP+17+i*(1.1 if giant else 1.5); G(n,par,(0,y,0)); G(n+'r',n,(0,y,0),(6 if i%2 else -6,0,9 if i%2 else -9)); par=n; q=n+'r'
        for k,(o,z) in enumerate((((-3.5,y-.7,-3.5),(7,1,1)),((-3.5,y-.7,2.5),(7,1,1)),((-3.5,y-.7,-2.5),(1,1,5)),((2.5,y-.7,-2.5),(1,1,5))) if not giant else (((-5,y-.7,-5),(10,2,2)),((-5,y-.7,3),(10,2,2)),((-5,y-.7,-3),(2,2,6)),((3,y-.7,-3),(2,2,6)))): C(f'{n}_{k}',q,o,z,lambda f,x,y_,w,h,X: cl(ST,round(3+SH[f]*.6+((x+y_)%4==1)*1.2)),.15,share=f'sp{k//2}')
        C(f'{n}_up',q,(-3.5 if i%2 else 2.5,y-.5,-3.5 if i%4<2 else 2.5),(1,9 if giant else 5,1),lambda f,x,y_,w,h,X: cl(ST,round(2.4+(y_%2)*1.4)),.4 if giant else .1,share='spu')
    # ---- 머리: 도자기 가면, 따로 움직이는 턱
    HY=HIP+(33 if giant else 24); G('head',par,(0,HY,0))
    fkey={'laugh':'laugh','weep':'weep','mad':'mad','hard':'hard'}.get(v,'grin'); face=(FACES if style!=2 else FACES2)[fkey]
    assert all(len(q)==16 for q in face),(fkey,[len(q) for q in face])
    pal=dict(c=None,k=K,m=K,Y=lit(GO[3] if v!='laugh' else RD[3]) if v!='weep' else lit(BU[4] if style!=2 else BU[2]),W=lit(rgb('#fffbe8')),R=lit(RD[3]),B=lit(BU[3]),T=lit(BU[4]),x=K,e=lit(FIRE[2]))
    if hard: pal['Y']=lit(FIRE[3])
    def skin(f,x,y,w,h,X):
        # 하드: 가면에 금이 가고 그 사이로 불빛이 샌다
        if hard and h>8 and f in('east','west') and y<9 and x==5+[0,1,1,2,3,3,2,3,4][y]: return lit(FIRE[2])
        return cl(PORC,round(3.7+SH[f]*.6+m.n(.05)*.4-(x==w-1)*.8-(f!='north' and y>h-3)*.6))
    PAL2=dict(t=IV[4],u=IV[2],p=rgb('#ffa8a0'),d=PORC[2]) if style==2 else {}
    def headp(f,x,y,w,h,X):
        if f=='north':
            k=(face[y]+'c'*16)[x]
            if k=='a': return cl(acc(X),2.4)
            if k in PAL2: return PAL2[k]
            if k!='c': return pal[k]
            if style!=2 and y==10 and 3<=x<=12 and fkey!='weep': return cl(PORC,2)
        return skin(f,x,y,w,h,X)
    C('skull','head',(-8,HY+4,-8),(16,12,16),headp)
    # 윗니는 어금니처럼 앞으로 살짝 나온다
    tooth=lambda up:(lambda f,x,y,w,h,X: (K if x in(2,7) and not up else None) if fkey=='weep' and not (3<=x<=6) else cl(GO if (x*7+y)%11==0 else IV,round((3.6 if x%2 else 2.8)-(y if up else h-1-y)*.4)) if f in('north','down','up') else IV[2])
    if style!=2:
        C('teeth_up','head',(-5,HY+2.4,-8.1),(10,2,2),tooth(True),0)
        C('mouth','head',(-6,HY+1,-6.8),(12,4,12),lambda f,x,y,w,h,X: rgb('#2a0614') if f=='north' else PL[0],-.1)
        C('nose','head',(-2,HY+7,-11),(4,4,4),lambda f,x,y,w,h,X: cl(acc(X) if v!='mad' else (RD if X>0 else BU),round(2.8+SH[f]*.6+(2 if f=='north' and (x,y)==(1,1) else 0))),0)
        C('nape','head',(-7,HY-1,4),(14,5,4),skin)
        G('jaw','head',(0,HY+3,3))
        def jawp(f,x,y,w,h,X):
            if f=='up': return rgb('#2a0614')
            if f=='north':
                if fkey=='weep': 
                    if y==0 and x in(3,10) or y==1 and x in(2,11): return K
                elif y==0 and (x<2 or x>11): return K
                elif y==1 and 1<=x<=12: return cl(PORC,2)
                if y>=h-2 and 5<=x<=8: return cl(acc(X),2.6)
                if fkey=='mad' and x==7+(y%2): return K
            return skin(f,x,y,w,h,X)
        C('jaw','jaw',(-7,HY-1,-7.6),(14,4,12),jawp); C('teeth_dn','jaw',(-5,HY+2,-7.9),(10,2,2),tooth(False),-.05)
    else:
        C('mouth','head',(-5,HY+.6,-6.6),(10,4,11),lambda f,x,y,w,h,X: rgb('#c03048') if f=='north' and y==3 and 2<=x<=7 else rgb('#2a0614'),-.1)
        C('nose','head',(-1.5,HY+7.3,-10.6),(3,3,3),lambda f,x,y,w,h,X: cl((RD if X>0 else BU) if v=='mad' else acc(X),round(3+SH[f]*.6+(2 if f=='north' and (x,y)==(0,0) else 0))),.25)
        C('nape','head',(-8,HY,4),(16,4,4),skin); G('jaw','head',(0,HY+3.5,3.5))
        def jawp(f,x,y,w,h,X):
            if f=='up' and 3<=x<=12: return rgb('#2a0614')
            if f=='north':
                k=face[12+y][x]
                if k in PAL2: return PAL2[k]
                if k!='c': return pal[k]
            return skin(f,x,y,w,h,X)
        C('jaw','jaw',(-8,HY,-8),(16,4,12),jawp)
    # 솜사탕 머리: 한쪽은 분홍, 한쪽은 하늘색
    for s in(-1,1):
        rp=PK if s>0 else SK; n='tuft_r' if s>0 else 'tuft_l'; G(n,'head',(s*8,HY+9,1)); fz=lambda f,x,y,w,h,X,rp=rp: (lit if hard else tuple)(cl(rp,round(2.6+SH[f]*.4+1.2*sn(x*1.7+y*.9)*.8+m.n(.3)*.6+(y<2)*.8)))
        for i,(dx,dy,dz,q) in enumerate(((3,1,0,7),(5.5,4,3,6),(5,-3,2,6),(2.6,-1,6,7),(8,0,2,4))): C(f'{n}{i}',n,(s*(8+dx)-q/2,HY+8+dy-q/2,1+dz-q/2),(q,q,q),fz)
    # ---- 모자: 뿔 셋
    hatp=lambda f,x,y,w,h,X: cl(acc(X),round(2.7+SH[f]*.6+m.n(.12)*.5+(.6 if (x+OFF[f])%6==1 else 0)))
    C('cap','head',(-8,HY+(13 if style!=2 else 14),-8),(16,5 if style!=2 else 4,16),hatp,.9)
    zig=[3,2,1,0,0,1,2,3]
    C('brim','head',(-8,HY+(11.6 if style!=2 else 12.6),-8),(16,5,16),lambda f,x,y,w,h,X: None if f in('up','down') or y>1+(3-zig[(x+4)%8]) else cl(PL,round(2.4+(y==0)*.8)) if hard and y!=1+(3-zig[(x+4)%8]) else cl(GO,round(3.4-(y==1+(3-zig[(x+4)%8]))*(0 if hard else 1.2)+(y==0)*.6)),1.3)
    def horn(name,at,rot,segs,side):
        par='head'; x,y,z=at; r=rot
        if style>2: segs=tuple((l+2,w,b) for l,w,b in segs)
        for j,(l,w,b) in enumerate(segs):
            n=f'{name}{j}'; G(n,par,(x,y,z),r); C(n,n,(x-w/2,y-1,z-w/2),(w,l+2,w),lambda f,i,k,W,H,X,j=j: cl(PL if (j%2) and v in('red','blue') and False else (acc(side if side else (1 if X>x else -1)) if j%2==0 or v in('red','blue') else PL),round(2.7+SH[f]*.6+(.6 if i==1 else 0)-(i==W-1)*.7+m.n(.1)*.5)),share=None); par=n; y+=l; r=b
        G(name+'bell',par,(x,y,z))
        if not hard: bell(name+'bell',name+'bell',(x,y+2,z),5); return
        # 하드: 방울 대신 뿔 끝이 불탄다
        for k,(q,o,l) in enumerate(((7,-1,6),(5,4,5),(3,8,5))): C(f'{name}fl{k}',name+'bell',(x-q/2,y+o,z-q/2),(q,l,q),lambda f,i,j,w,h,X,k=k: lit(cl(FIRE,round(2+k*.4+(1.8 if 0<i<w-1 else 0)-(j<1)+m.n(.4)))),0,share=f'fl{k}')
    horn('hr',(4.5,HY+17,0),(0,0,-34),((8,8,(0,0,-34)),(8,7,(0,0,-38)),(7,5,(0,0,-30)),(6,3,0)),1)
    horn('hl',(-4.5,HY+17,0),(0,0,34),((8,8,(0,0,34)),(8,7,(0,0,38)),(7,5,(0,0,30)),(6,3,0)),-1)
    horn('hb',(0,HY+17,2),(14,0,0),((8,8,(28,0,0)),(8,6,(38,0,0)),(7,5,(34,0,0)),(6,3,0)),0)
    # ---- 팔: 부푼 소매, 긴 팔뚝, 커다란 장갑
    for s,n in((1,'right'),(-1,'left')):
        x=s*9.5; AY=HIP+15; G(n+'_arm','body',(x,AY,0),(0,0,s*10)); C(n+'_sleeve',n+'_arm',(x-4,AY-6,-4),(8,8,8),lambda f,i,j,w,h,X: cl(acc(X) if (i//2)%2 else (IV if v in('red','blue') else PL),round(2.7+SH[f]*.7-(j>5)*.8)),.2)
        if style>2:
            C(n+'_epa',n+'_arm',(x-5,AY+1.5,-5),(10,3,10),lambda f,i,j,w,h,X: cl(GO,round(2.7+SH[f]*.6+((i+j)%3==0)*.8)),.3); C(n+'_fringe',n+'_arm',(x-5,AY-2.5,-5),(10,4,10),lambda f,i,j,w,h,X: None if f in('up','down') or i%2 else cl(GO,3-j*.5),.5)
        C(n+'_sband',n+'_arm',(x-2.5,AY-8,-2.5),(5,2,5),solid(GO,2.6),.3); C(n+'_upper',n+'_arm',(x-2,AY-15,-2),(4,9,4),stripe(2)); G(n+'_fore',n+'_arm',(x,AY-14.5,0),(8,0,0))
        C(n+'_fore',n+'_fore',(x-2,AY-26,-2),(4,12,4),stripe(2),.1)
        for i in range(6): a=60*i; q=(x-1.6*sn(math.radians(a)),AY-23,-1.6*math.cos(math.radians(a))); G(f'{n}_cf{i}',n+'_fore',q,(60,a,0)); C(f'{n}_cf{i}',f'{n}_cf{i}',(q[0]-2.5,q[1]-5,q[2]),(5,5,0),lambda f,i_,j,w,h,X: cl(acc(s) ,2.6) if j==h-1 else cl(IV,round(3.6-(i_%2)*1.2)),.05)
        G(n+'_hand',n+'_fore',(x,AY-26,0)); gl=lambda f,i,j,w,h,X: cl(IV,round(3.9+SH[f]*.6-(i==w-1)*.7)); C(n+'_hand',n+'_hand',(x-3,AY-31,-3),(6,6,6),gl)
        for i in range(3): G(f'{n}_fg{i}',n+'_hand',(x-2+i*2,AY-31,-1),(14,0,(i-1)*7)); C(f'{n}_fg{i}',f'{n}_fg{i}',(x-3+i*2,AY-35,-2),(2,5,2),gl,0,share='fg')
        G(n+'_thumb',n+'_hand',(x-s*3,AY-28,-1),(20,0,-s*34)); C(n+'_thumb',n+'_thumb',(x-s*3-1,AY-32,-2),(2,4,2),gl,.05,share='fg2')
    # ================================================= 움직임
    names={g['name'] for g in m.groups}
    wv=lambda L,fn,n=8:[[round(q*L/n,3)]+[round(c,2) for c in fn(TAU*q/n)] for q in range(n+1)]
    def soft(L,a=1,k=1,lift=0):
        """뿔, 옷자락, 솜사탕 머리의 흔들림. lift는 돌 때 들리는 각도"""
        t={}
        for b,o in(('hr',0),('hl',1.4),('hb',.7)):
            for j in range(4): t[f'{b}{j}']={R:wv(L,lambda u:(a*(1.5+j)*sn(k*u+o-j*.8),0,a*(2+j*1.4)*sn(k*u+o-j*.8+.6)+(lift*(.3+.12*j)*(1 if b=='hr' else -1 if b=='hl' else 0))))}
            t[b+'bell']={R:wv(L,lambda u:(a*6*sn(k*u+o-3),0,a*7*sn(k*u+o-3)))}
        if giant:
            for q,k_ in(('right_arm',1.4),('left_arm',1.4),('head',1.2)): t[q]={S:[[0,k_,k_,k_],[9,k_,k_,k_]]}
        for i in(0,2):
            if style>2: t[f'coat{i}']={R:wv(L,lambda u:(-a*4-a*4*sn(k*u+i*.4)-lift,0,a*2*sn(k*u)))}
        for i in range(8): t[f'tail{i}']={R:wv(L,lambda u:(a*3*sn(k*u-i*.8)+lift,0,0))}
        for q,o in(('r',0),('l',2)): t['tuft_'+q]={R:wv(L,lambda u:(a*2*sn(k*u+o),0,a*2*sn(k*u+o+1)))}
        return t
    def neck(keys):
        """keys: (시각, 늘어난 길이, 앞뒤 굽힘, 옆 굽힘) 다섯 마디에 나눠 준다"""
        return {f'neck{i}':{P:[[t,0,e/NK,0] for t,e,bx,bz in keys],R:[[t,bx/NK,0,bz/NK] for t,e,bx,bz in keys]} for i in range(NK)}
    def anim(name,L,*tr):
        t={}
        for q in tr:
            for b,c in q.items(): assert b in names,b; t[b]={**t.get(b,{}),**c}
        m.anim[name]=dict(length=L,tracks=t)
    def pose(T,**b): return {k:{R:[[t,*q] for t,q in zip(T,vs)]} for k,vs in b.items()}
    def move(b,*ks): return {b:{P:[list(k) for k in ks]}}
    def size(b,*ks): return {b:{S:[[k[0],k[1],k[-1] if len(k)>2 else k[1],k[1]] for k in ks]}}
    def turn(b,*ks): return {b:{R:[list(k) for k in ks]}}
    Z=(0,0,0)
    fist=lambda T,hs:{f'{s}_fg{i}':{R:[[t,h,0,0] for t,h in zip(T,hs)]} for s in('right','left') for i in range(3)}
    if giant:
        rest=dict(right_arm=(38,0,26),left_arm=(38,0,-26),right_fore=(40,0,0),left_fore=(40,0,0))
        # 가만히: 상자에서 솟은 채 커다란 몸이 용수철 위에서 흔들린다
        L=4; anim('idle',L,soft(L),neck([(0,14,-14,16),(1,24,-20,0),(2,14,-14,-16),(3,24,-20,0),(4,14,-14,16)]),{'fig':{P:wv(L,lambda u:(0,2+2*sn(2*u),0)),R:wv(L,lambda u:(-3,0,4*sn(u)))},'body':{R:wv(L,lambda u:(-6,6*sn(u),0))},'head':{R:wv(L,lambda u:(16+3*sn(2*u),0,7*sn(u+1)))},'jaw':{R:wv(L,lambda u:(-12-10*sn(2*u),0,0))},
          'right_arm':{R:wv(L,lambda u:(38+6*sn(u),0,30))},'left_arm':{R:wv(L,lambda u:(38-6*sn(u),0,-30))},'right_fore':{R:wv(L,lambda u:(44+8*sn(u),0,0))},'left_fore':{R:wv(L,lambda u:(44-8*sn(u),0,0))},'key':{R:[[0,0,0,0],[L,0,0,-90]]}})
        # 튀어나오기: 상자에서 천장까지 솟구쳤다가 출렁이며 자리를 잡는다
        T=(0,.3,.7,1.2,1.8,2.6); anim('pop',2.6,soft(2.6,3),neck([(0,0,0,0),(.3,50,0,0),(.5,6,0,14),(.8,46,-8,-14),(1.1,10,-10,10),(1.6,30,-16,-6),(2.6,14,-14,16)]),pose(T,right_arm=[(170,0,0),(168,0,16),(30,0,110),(20,0,96),(30,0,60),(38,0,30)],left_arm=[(170,0,0),(168,0,-16),(30,0,-110),(20,0,-96),(30,0,-60),(38,0,-30)],right_fore=[Z,Z,(10,0,0),(16,0,0),(30,0,0),(44,0,0)],left_fore=[Z,Z,(10,0,0),(16,0,0),(30,0,0),(44,0,0)],jaw=[Z,(-40,0,0),(-40,0,0),(-34,0,0),(-40,0,0),(-12,0,0)],head=[Z,(20,0,0),(10,0,0),(14,0,0),(20,0,0),(16,0,0)],body=[Z,Z,(8,0,0),(-10,0,0),(-4,0,0),(-6,0,0)]),{'fig':{P:[[0,0,-70,0],[.3,0,22,0],[.5,0,-8,0],[.8,0,10,0],[1.2,0,-2,0],[2.6,0,2,0]],S:[[0,.6,.6,.6],[.3,.9,1.15,.9],[.5,1.1,.9,1.1],[.8,1,1,1],[2.6,1,1,1]]}})
        # 두 손 내려치기: 1.1초에 바닥에 닿는다
        T=(0,.5,.95,1.1,1.7,2.4); anim('slam',2.4,soft(2.4,2),neck([(0,14,-14,0),(.5,4,16,0),(.95,2,20,0),(1.1,30,-40,0),(1.7,22,-30,0),(2.4,14,-14,16)]),pose(T,body=[(-6,0,0),(18,0,0),(24,0,0),(-52,0,0),(-48,0,0),(-6,0,0)],right_arm=[(38,0,30),(150,0,20),(168,0,14),(70,0,6),(70,0,6),(38,0,30)],left_arm=[(38,0,-30),(150,0,-20),(168,0,-14),(70,0,-6),(70,0,-6),(38,0,-30)],right_fore=[(44,0,0),(30,0,0),(30,0,0),(0,0,0),(4,0,0),(44,0,0)],left_fore=[(44,0,0),(30,0,0),(30,0,0),(0,0,0),(4,0,0),(44,0,0)],head=[(16,0,0),(6,0,0),(4,0,0),(60,0,0),(50,0,0),(16,0,0)],jaw=[(-12,0,0),(-4,0,0),(-4,0,0),(-40,0,0),(-24,0,0),(-12,0,0)]),{'fig':{P:[[0,0,2,0],[.5,0,10,0],[.95,0,14,0],[1.1,0,-2,0],[2.4,0,2,0]]},**fist((0,.5,2.4),(0,60,0))})
        # 물어뜯기: 1초에 목이 끝까지 늘어나 머리가 바닥에 박히고, 4초까지 못 뺀다
        n=12; T=(0,.75,1,1.2,4,4.5,5); anim('lunge',5,soft(5,2),neck([(0,14,-14,0),(.75,0,26,0),(1,88,-85,0),(1.2,84,-85,0)]+[(round(1.4+i*.2,2),84+3*(-1)**i,-85,5*(-1)**i) for i in range(n+1)]+[(4,84,-85,0),(4.5,0,10,0),(5,14,-14,16)]),pose(T,body=[(-6,0,0),(24,0,0),(-72,0,0),(-72,0,0),(-72,0,0),(14,0,0),(-6,0,0)],head=[(16,0,0),(-10,0,0),(60,0,0),(66,0,0),(66,0,0),(0,0,0),(16,0,0)],right_arm=[(38,0,30),(-30,0,50),(20,0,60),(70,0,50),(70,0,50),(20,0,40),(38,0,30)],left_arm=[(38,0,-30),(-30,0,-50),(20,0,-60),(70,0,-50),(70,0,-50),(20,0,-40),(38,0,-30)]),{'jaw':{R:[[0,-12,0,0],[.75,-44,0,0],[1,-46,0,0],[1.12,-2,0,0]]+[[round(1.4+i*.2,2),-12 if i%2 else -2,0,0] for i in range(n+1)]+[[4.5,-4,0,0],[5,-12,0,0]]},'fig':{P:[[0,0,2,0],[.75,0,-4,0],[1,0,4,0],[4,0,4,0],[4.5,0,0,0],[5,0,2,0]]}})
        m.save(OUT); return m
    # 가만히: 고개가 용수철에서 까딱거리고, 가끔 고개를 홱 꺾는다
    L=4
    anim('idle',L,soft(L),neck([(0,2,-2,6),(1,3.5,3,-4),(2,2,-2,-10),(2.5,2.5,0,-12),(2.62,3,0,34),(3.4,3,0,34),(3.55,2,0,4),(4,2,-2,6)]),{'body':{R:wv(L,lambda u:(-3+1.5*sn(u),4*sn(u),2*sn(u))),P:wv(L,lambda u:(0,.5*sn(2*u)-.5,0))},'head':{R:wv(L,lambda u:(2*sn(2*u),6*sn(u),4*sn(u+1)))},'jaw':{R:wv(L,lambda u:(-3-3*sn(2*u),0,0))},
      'right_arm':{R:wv(L,lambda u:(8+4*sn(u),0,10+3*sn(u)))},'left_arm':{R:wv(L,lambda u:(8-4*sn(u),0,-10-3*sn(u+1)))},'right_fore':{R:wv(L,lambda u:(46+6*sn(u-.6),0,-14))},'left_fore':{R:wv(L,lambda u:(46+6*sn(u+1),0,14))},
      'right_hand':{R:wv(L,lambda u:(8*sn(2*u),0,-10))},'left_hand':{R:wv(L,lambda u:(8*sn(2*u+1),0,10))},'right_leg':{R:[[0,4,0,6],[L,4,0,6]]},'left_leg':{R:[[0,4,0,-6],[L,4,0,-6]]},'right_shin':{R:[[0,-8,0,-3],[L,-8,0,-3]]},'left_shin':{R:[[0,-8,0,3],[L,-8,0,3]]},'right_foot':{R:[[0,4,0,-3],[L,4,0,-3]]},'left_foot':{R:[[0,4,0,3],[L,4,0,3]]},'key':{R:[[0,0,0,0],[L,0,0,-90]]}})
    # 걷기: 무릎을 높이 드는 우스꽝스러운 행진
    L=1.2; hi=lambda u:max(0,sn(u))
    anim('walk',L,soft(L,2),neck([(0,2,0,8),(.3,5,-4,0),(.6,2,0,-8),(.9,5,-4,0),(1.2,2,0,8)]),{'body':{R:wv(L,lambda u:(6,8*sn(u),4*sn(u))),P:wv(L,lambda u:(0,1.4*abs(sn(u)),0),12)},'head':{R:wv(L,lambda u:(-4,-8*sn(u),0))},'jaw':{R:wv(L,lambda u:(-8-6*sn(2*u),0,0))},
      'right_leg':{R:wv(L,lambda u:(18*math.cos(u)+48*hi(u),0,2),12)},'left_leg':{R:wv(L,lambda u:(-18*math.cos(u)+48*hi(u+math.pi),0,-2),12)},'right_shin':{R:wv(L,lambda u:(-68*hi(u)-4,0,0),12)},'left_shin':{R:wv(L,lambda u:(-68*hi(u+math.pi)-4,0,0),12)},
      'right_arm':{R:wv(L,lambda u:(-42*sn(u),0,12))},'left_arm':{R:wv(L,lambda u:(42*sn(u),0,-12))},'right_fore':{R:wv(L,lambda u:(40-20*sn(u),0,0))},'left_fore':{R:wv(L,lambda u:(40+20*sn(u),0,0))},'key':{R:[[0,0,0,0],[L,0,0,-90]]}})
    # 인사: 천막 한가운데서 깊숙이 절한다
    T=(0,.5,1,1.7,2.3,3)
    anim('bow',3,soft(3,1.6),neck([(0,2,0,0),(.5,3,6,0),(1,1,-10,0),(1.7,1,-10,0),(2.1,14,0,0),(2.35,3,0,10),(2.6,7,0,-6),(3,2,0,0)]),pose(T,body=[Z,(8,0,0),(-62,0,0),(-62,0,0),(8,0,0),Z],head=[Z,(4,0,0),(-10,0,0),(-10,20,0),(6,0,0),Z],jaw=[(-2,0,0),(-6,0,0),(-2,0,0),(-2,0,0),(-28,0,0),(-3,0,0)],right_arm=[Z,(40,0,60),(64,-40,0),(64,-40,0),(20,0,90),(8,0,10)],left_arm=[Z,(-10,0,-50),(-60,0,-40),(-60,0,-40),(20,0,-90),(8,0,-10)],right_fore=[(40,0,0),(20,0,0),(80,0,0),(80,0,0),(10,0,0),(46,0,0)],left_fore=[(40,0,0),(10,0,0),(10,0,0),(10,0,0),(10,0,0),(46,0,0)],right_leg=[Z,Z,(60,0,0),(60,0,0),Z,Z][:1]*6,left_leg=[Z,Z,(-16,0,-4),(-16,0,-4),Z,Z]))
    # 웃기: 배를 잡고 몸을 젖히며 턱이 덜컥덜컥
    L=1.6; ha=lambda u:abs(sn(4*u/2))
    anim('laugh',L,soft(L,2.4,2),neck([(i*.2,3+(5 if i%2 else 0),10,6*(-1)**i) for i in range(9)]),{'body':{R:wv(L,lambda u:(14+4*sn(4*u),3*sn(u),0),16),P:wv(L,lambda u:(0,-abs(sn(2*u)),0),16)},'head':{R:wv(L,lambda u:(14+5*sn(4*u),0,10*sn(u)),16)},'jaw':{R:wv(L,lambda u:(-22-14*sn(4*u),0,0),32)},
      'right_arm':{R:wv(L,lambda u:(34+4*sn(4*u),0,4),16)},'left_arm':{R:wv(L,lambda u:(34+4*sn(4*u+1),0,-4),16)},'right_fore':{R:wv(L,lambda u:(74,0,-44))},'left_fore':{R:wv(L,lambda u:(74,0,44))}})
    # 저글링 (되풀이)
    L=1.2
    anim('juggle',L,soft(L,1.4),neck([(0,3,10,-10),(.3,5,12,0),(.6,3,10,10),(.9,5,12,0),(1.2,3,10,-10)]),{'body':{R:wv(L,lambda u:(3,5*sn(u),3*sn(u)))},'head':{R:wv(L,lambda u:(8,0,8*sn(u)))},'jaw':{R:wv(L,lambda u:(-10-6*sn(2*u),0,0))},
      'right_arm':{R:wv(L,lambda u:(28+10*sn(2*u),0,16+7*math.cos(2*u)),16)},'left_arm':{R:wv(L,lambda u:(28-10*sn(2*u),0,-16+7*math.cos(2*u)),16)},'right_fore':{R:wv(L,lambda u:(66+14*sn(2*u),0,-4),16)},'left_fore':{R:wv(L,lambda u:(66-14*sn(2*u),0,4),16)},
      'right_leg':{R:wv(L,lambda u:(10*sn(u),0,8))},'left_leg':{R:wv(L,lambda u:(-10*sn(u),0,-8))},'right_shin':{R:wv(L,lambda u:(-14+10*sn(u),0,0))},'left_shin':{R:wv(L,lambda u:(-14-10*sn(u),0,0))}})
    # 던지기: 두 팔을 번갈아 앞으로
    T=(0,.18,.34,.5,.66,.9); 
    anim('throw',.9,soft(.9,2),neck([(0,3,0,0),(.18,1,14,0),(.34,9,-26,0),(.5,2,8,0),(.66,9,-26,0),(.9,2,0,0)]),pose(T,body=[Z,(6,-24,0),(-12,22,0),(6,24,0),(-12,-22,0),Z],right_arm=[(30,0,10),(168,0,10),(62,-10,0),(30,0,10),(20,0,10),(10,0,10)],right_fore=[(60,0,0),(50,0,0),(4,0,0),(40,0,0),(46,0,0),(46,0,0)],left_arm=[(30,0,-10),(20,0,-10),(30,0,-10),(168,0,-10),(62,10,0),(10,0,-10)],left_fore=[(60,0,0),(40,0,0),(50,0,0),(50,0,0),(4,0,0),(46,0,0)],jaw=[(-6,0,0),(-4,0,0),(-28,0,0),(-6,0,0),(-28,0,0),(-4,0,0)]))
    # 카드: 가슴 앞에 부채처럼 펼쳤다가 팔을 휘둘러 뿌린다
    T=(0,.4,1,1.18,1.6,2)
    anim('cards',2,soft(2,1.8),neck([(0,2,0,0),(.4,3,4,16),(1,3,4,18),(1.18,9,-14,-14),(1.6,4,0,0),(2,2,0,0)]),pose(T,body=[Z,(-4,-34,0),(-6,-42,0),(-8,40,0),(-4,30,0),Z],head=[Z,(0,28,0),(0,34,0),(0,-30,0),(0,-20,0),Z],right_arm=[(10,0,10),(70,-20,0),(74,-28,0),(82,50,20),(60,44,26),(10,0,10)],right_fore=[(46,0,0),(70,0,-40),(84,0,-50),(2,0,0),(6,0,0),(46,0,0)],left_arm=[(10,0,-10),(20,0,-40),(24,0,-46),(-30,0,-50),(-10,0,-30),(10,0,-10)],left_fore=[(46,0,0),(80,0,30),(80,0,30),(10,0,0),(20,0,0),(46,0,0)],jaw=[(-3,0,0),(-3,0,0),(-4,0,0),(-26,0,0),(-14,0,0),(-3,0,0)],right_leg=[Z,(14,0,8),(16,0,8),(-12,0,8),(-8,0,6),Z],left_leg=[Z,(-14,0,-8),(-16,0,-8),(18,0,-8),(12,0,-6),Z],left_shin=[Z,(-10,0,0),(-10,0,0),(-20,0,0),(-16,0,0),Z]))
    # 사라지기 / 나타나기: 상자 속으로 접히듯 납작해졌다가 튀어나온다
    anim('vanish',1,soft(1,2),neck([(0,2,0,0),(.45,-1,0,0),(1,-3,0,0)]),pose((0,.35,.6,1),right_arm=[(10,0,10),(150,0,20),(60,0,-20),(60,0,-20)],left_arm=[(10,0,-10),(150,0,-20),(60,0,20),(60,0,20)],head=[Z,(10,0,0),(-10,0,0),(-10,0,0)],jaw=[Z,(-26,0,0),Z,Z]),{'fig':{S:[[0,1,1,1],[.35,1.08,.92,1.08],[.6,1.25,.5,1.25],[.78,.01,.01,.01],[1,.01,.01,.01]],R:[[0,0,0,0],[.35,0,0,0],[.78,0,360,0],[1,0,360,0]]}})
    anim('appear',1.1,soft(1.1,3),neck([(0,0,0,0),(.2,22,0,0),(.38,4,0,16),(.56,13,0,-10),(.74,3,0,6),(1.1,2,0,0)]),pose((0,.2,.6,1.1),right_arm=[(60,0,0),(30,0,120),(20,0,96),(10,0,10)],left_arm=[(60,0,0),(30,0,-120),(20,0,-96),(10,0,-10)],right_fore=[(60,0,0),(0,0,0),(10,0,0),(46,0,0)],left_fore=[(60,0,0),(0,0,0),(10,0,0),(46,0,0)],jaw=[Z,(-36,0,0),(-30,0,0),(-3,0,0)]),{'fig':{S:[[0,.4,.05,.4],[.18,.85,1.2,.85],[.32,1.08,.92,1.08],[.46,1,1,1],[1.1,1,1,1]]}})
    # 모자 던지기: 자기 모자를 툭 치고 손가락으로 튕긴다
    T=(0,.4,.6,.8,1.1,1.6)
    anim('hat',1.6,soft(1.6,1.6),neck([(0,2,0,0),(.4,1,0,-14),(.6,8,0,-10),(.8,8,-10,0),(1.1,3,0,0),(1.6,2,0,0)]),pose(T,body=[Z,(4,-16,-4),(4,-18,-4),(-8,24,0),(-4,16,0),Z],right_arm=[(10,0,10),(150,0,30),(160,0,30),(84,0,0),(70,0,6),(10,0,10)],right_fore=[(46,0,0),(50,0,-60),(60,0,-60),(2,0,0),(6,0,0),(46,0,0)],left_arm=[(10,0,-10),(20,0,-50),(20,0,-50),(-20,0,-30),(-10,0,-20),(10,0,-10)],left_fore=[(46,0,0),(90,0,50),(90,0,50),(20,0,0),(30,0,0),(46,0,0)],jaw=[(-3,0,0),(-6,0,0),(-24,0,0),(-20,0,0),(-8,0,0),(-3,0,0)]))
    # 궁극기 1: 등의 태엽이 드르륵 감기며 몸을 웅크린다
    n=14; anim('wind',1.6,soft(1.6,.6),neck([(0,2,0,0),(.4,0,-8,0)]+[(round(.5+i*.08,2),-1,-8,5*(-1)**i) for i in range(n)]),pose((0,.4,1.5,1.6),body=[Z,(-16,-30,0),(-20,-56,0),(-10,0,0)],head=[Z,(-4,20,0),(-6,40,0),Z],right_arm=[(10,0,10),(60,0,-20),(70,0,-30),(90,0,60)],left_arm=[(10,0,-10),(60,0,20),(70,0,30),(90,0,-60)],right_fore=[(46,0,0),(90,0,-30),(100,0,-40),(10,0,0)],left_fore=[(46,0,0),(90,0,30),(100,0,40),(10,0,0)],jaw=[(-3,0,0),(-2,0,0),(-2,0,0),(-34,0,0)],right_leg=[Z,(46,0,10),(52,0,12),(10,0,8)],left_leg=[Z,(46,0,-10),(52,0,-12),(10,0,-8)],right_shin=[Z,(-84,0,0),(-94,0,0),(-14,0,0)],left_shin=[Z,(-84,0,0),(-94,0,0),(-14,0,0)],right_foot=[Z,(38,0,0),(42,0,0),(4,0,0)],left_foot=[Z,(38,0,0),(42,0,0),(4,0,0)]),{'fig':{P:[[0,0,0,0],[.4,0,-6,0],[1.5,0,-8,0],[1.6,0,0,0]]},'key':{R:[[0,0,0,0],[.3,0,0,0],[1.6,0,0,1080]]}})
    # 궁극기 2: 한 발로 팽이처럼 돌면서 연사 (0.5초에 한 바퀴)
    L=.5; anim('spin',L,soft(L,1.2,1,38),neck([(0,7,0,8),(.125,9,8,0),(.25,7,0,-8),(.375,9,-8,0),(.5,7,0,8)]),{'fig':{R:[[0,0,0,0],[L,0,360,0]],P:wv(L,lambda u:(0,1.5+sn(2*u),0))},'body':{R:[[0,-4,0,4],[L,-4,0,4]]},'jaw':{R:wv(L,lambda u:(-30-6*sn(2*u),0,0))},
      'right_arm':{R:wv(L,lambda u:(16*sn(u),0,84+10*sn(u)))},'left_arm':{R:wv(L,lambda u:(-16*sn(u),0,-84+10*sn(u)))},'right_fore':{R:wv(L,lambda u:(14+14*sn(2*u),0,0))},'left_fore':{R:wv(L,lambda u:(14-14*sn(2*u),0,0))},'right_leg':{R:[[0,0,0,0],[L,0,0,0]]},'left_leg':{R:[[0,64,0,-20],[L,64,0,-20]]},'left_shin':{R:[[0,-104,0,0],[L,-104,0,0]]},'key':{R:[[0,0,0,0],[L,0,0,-360]]}})
    # 궁극기 3: 태엽이 다 풀려 털썩 주저앉는다. 목 용수철이 축 늘어진다
    sit=dict(right_leg=(84,0,16),left_leg=(84,0,-16),right_shin=(-10,0,0),left_shin=(-10,0,0),right_foot=(8,0,0),left_foot=(8,0,0),body=(-14,0,0),right_arm=(12,0,14),left_arm=(12,0,-14),right_fore=(16,0,0),left_fore=(16,0,0))
    st={b:{R:[[0,0,0,0],[.35,*(c*.3 for c in q)],[.7,*q],[4,*q],[4.35,*(c*.3 for c in q)],[4.8,0,0,0]]} for b,q in sit.items()}
    st['body'][R]=[[0,0,0,0],[.35,10,0,8],[.7,-14,0,0]]+[[round(1+i*.5,2),-14+(4 if i%2 else -2),0,0] for i in range(6)]+[[4,-14,0,0],[4.35,-20,0,0],[4.8,0,0,0]]
    anim('tired',4.8,soft(4.8,.7),st,neck([(0,8,0,20),(.35,10,0,-26),(.7,2,-20,0),(.9,11,-24,44),(1.5,8,-10,-36),(2.2,10,-24,-46),(3,8,-10,34),(3.8,9,-20,40),(4.1,1,0,0),(4.35,14,0,0),(4.6,3,0,0),(4.8,2,0,0)]),pose((0,.7,.9,1.5,2.2,3,3.8,4.1,4.8),head=[Z,(-8,0,0),(-2,0,14),(2,0,-12),(-4,0,-14),(2,0,12),(-2,0,10),Z,Z],jaw=[(-10,0,0),(-10,0,0),(-26,0,0),(-14,0,0),(-28,0,0),(-14,0,0),(-26,0,0),(-4,0,0),(-3,0,0)]),{'fig':{P:[[0,0,0,0],[.35,0,-3,0],[.7,0,-25,0],[4,0,-25,0],[4.35,0,-10,0],[4.8,0,0,0]]},'key':{R:[[0,0,0,0],[1.4,0,0,-200],[4.8,0,0,-200]]}})
    # 갈라지기: 몸을 떨다가 양쪽으로 찢어지듯 팔을 벌린다
    n=16; anim('split',2.4,soft(2.4,1.8,3),neck([(0,2,0,0)]+[(round(.4+i*.1,2),3+i*.7,0,14*(-1)**i) for i in range(n)]+[(2.4,16,0,0)]),pose((0,.5,1.6,2,2.4),body=[Z,(-14,0,0),(-18,0,0),(14,0,0),(14,0,0)],right_arm=[(10,0,10),(120,0,-20),(126,0,-24),(20,0,100),(20,0,104)],left_arm=[(10,0,-10),(120,0,20),(126,0,24),(20,0,-100),(20,0,-104)],right_fore=[(46,0,0),(60,0,-20),(64,0,-24),(6,0,0),(4,0,0)],left_fore=[(46,0,0),(60,0,20),(64,0,24),(6,0,0),(4,0,0)],jaw=[(-3,0,0),(-10,0,0),(-14,0,0),(-38,0,0),(-38,0,0)]))
    # 광폭화 (되풀이): 앞으로 구부리고 목을 길게 뺀 채 부들부들 떤다
    L=1.6; anim('mad',L,soft(L,2,2),neck([(0,14,-34,10),(.4,17,-30,-8),(.8,14,-36,-12),(.9,15,-34,30),(1.2,16,-32,28),(1.3,14,-34,0),(1.6,14,-34,10)]),{'body':{R:wv(L,lambda u:(-26+3*sn(2*u),6*sn(u),0))},'head':{R:wv(L,lambda u:(50+5*sn(3*u),8*sn(u),0),16)},'jaw':{R:wv(L,lambda u:(-24-10*sn(4*u),0,0),24)},
      'right_arm':{R:wv(L,lambda u:(50+8*sn(2*u),0,34))},'left_arm':{R:wv(L,lambda u:(50-8*sn(2*u),0,-34))},'right_fore':{R:wv(L,lambda u:(40+8*sn(3*u),0,0),16)},'left_fore':{R:wv(L,lambda u:(40-8*sn(3*u),0,0),16)},'right_leg':{R:[[0,30,0,12],[L,30,0,12]]},'left_leg':{R:[[0,30,0,-12],[L,30,0,-12]]},'right_shin':{R:[[0,-44,0,-6],[L,-44,0,-6]]},'left_shin':{R:[[0,-44,0,6],[L,-44,0,6]]},'right_foot':{R:[[0,14,0,-6],[L,14,0,-6]]},'left_foot':{R:[[0,14,0,6],[L,14,0,6]]},'fig':{P:[[0,0,-3,0],[L,0,-3,0]]},'key':{R:[[0,0,0,0],[L,0,0,-720]]}})
    # 룰렛 돌리기: 옆의 판을 두 손으로 힘껏 내려 돌리고 결과를 가리킨다
    T=(0,.4,.65,1,1.4)
    anim('pull',1.4,soft(1.4,1.6),neck([(0,2,0,0),(.4,8,6,0),(.65,1,-10,0),(1,6,0,0),(1.4,2,0,0)]),pose(T,body=[Z,(8,0,-4),(-20,0,10),(-6,0,4),Z],left_arm=[(10,0,-10),(20,0,-150),(30,0,-50),(20,0,-40),(10,0,-10)],left_fore=[(46,0,0),(10,0,0),(4,0,0),(20,0,0),(46,0,0)],right_arm=[(10,0,10),(20,0,40),(-30,0,40),(10,0,30),(10,0,10)],jaw=[(-3,0,0),(-10,0,0),(-24,0,0),(-10,0,0),(-3,0,0)]))
    L=1.6; anim('cheer',L,soft(L,2,2),neck([(0,4,0,14),(.4,11,0,0),(.8,4,0,-14),(1.2,11,0,0),(1.6,4,0,14)]),{'body':{R:wv(L,lambda u:(4,0,5*sn(u))),P:wv(L,lambda u:(0,2*abs(sn(2*u)),0),16)},'jaw':{R:wv(L,lambda u:(-22-10*sn(4*u),0,0),24)},'right_arm':{R:wv(L,lambda u:(20,0,140+16*sn(2*u)))},'left_arm':{R:wv(L,lambda u:(20,0,-140+16*sn(2*u)))}})
    # 맞고 비틀거리기, 쓰러지기: 태엽이 풀려 상자 속으로 접혀 들어간다
    anim('hurt',.6,soft(.6,2.4),neck([(0,2,0,0),(.1,10,30,16),(.3,5,-16,-14),(.6,2,0,0)]),pose((0,.1,.6),body=[Z,(16,0,0),Z],right_arm=[(10,0,10),(-20,0,40),(10,0,10)],left_arm=[(10,0,-10),(-20,0,-40),(10,0,-10)]))
    m.save(OUT if v in('red','hard') else '/tmp/jk'); return m
if __name__=='__main__':
    os.makedirs('/tmp/jk',exist_ok=True); looks={}
    for style in(1,2):
        ms=looks[style]={v:build(v,style) for v in VARIANTS}; n=ms['red'].name
        uv=[[c['uv'] for c in ms[v].cubes] for v in VARIANTS]; assert all(u==uv[0] for u in uv),'텍스처마다 자리가 다르다'
        for v,m in ms.items():
            m.tex.save(f'{OUT}/{n}_{v}.png'); m.glow.save(f'{OUT}/{n}_{v}_glow.png')
            write_bbmodel(f'{OUT}/{n}_{v}.bbmodel',n,m.groups,m.cubes,m.anim,m.tex)
        for f in('.bbmodel','.png','_glow.png'): os.remove(f'{OUT}/{n}{f}')
    # 하드: 검정 분신은 텍스처만, 하드 잭과 거대 잭은 모델도 따로
    m=build('black'); assert [c['uv'] for c in m.cubes]==[c['uv'] for c in looks[1]['red'].cubes]
    for n,m in(('jack_black',m),('jackh_hard',build('hard',3)),('jackg_hard',build('hard',4))):
        m.tex.save(f'{OUT}/{n}.png'); m.glow.save(f'{OUT}/{n}_glow.png'); write_bbmodel(f'{OUT}/{n}.bbmodel',n,m.groups,m.cubes,m.anim,m.tex)
        for f in('.bbmodel','.png','_glow.png'):
            if m.name!='jack' : os.remove(f'{OUT}/{m.name}{f}')
    ms=looks[1]
    # 사람이 쓰게 되는 모자: 잭의 모자만 떼어 낸다. 텍스처는 jack_red, jack_blue를 같이 쓴다
    m=ms['red']; gs=[dict(g,parent='root' if g['parent']=='head' else g['parent']) for g in m.groups if g['name'][:2] in('hr','hl','hb')]; py=next(g['pivot'][1] for g in m.groups if g['name']=='head'); names={g['name'] for g in gs}
    cs=[dict(c,group=c['group'] if c['group'] in names else 'root') for c in m.cubes if c['group'] in names or c['name'] in('cap','brim')]
    gs=[dict(name='root',parent=None,pivot=(0,py,0),rot=(0,0,0))]+gs; an={'idle':dict(length=4,tracks={b:t for b,t in m.anim['idle']['tracks'].items() if b in names})}
    write_view(f'{OUT}/hat.json',gs,cs,an,m.tex,m.glow)
    for v in('red','blue'): write_bbmodel(f'{OUT}/hat_{v}.bbmodel','hat',gs,cs,an,ms[v].tex)
