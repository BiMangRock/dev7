"""꽃의 여신 클로리스. 실행: python3 chloris.py <결과 폴더>
다른 몹보다 픽셀이 두 배 촘촘하다 (머리 16칸). 게임에서는 0.5배로 그리면 스티브와 같은 크기다.
계절마다 색만 다른 텍스처를 만든다: chloris_spring, chloris_summer, chloris_autumn."""
import sys,os,math
from boxkit import *
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'; os.makedirs(OUT,exist_ok=True); R='rotation';P='position';S='scale'
SEASONS=dict(
 spring=dict(hair='8e2f5c b84a7a dc7199 f096b4 fbbccd ffdfe4',petal='b03a78 d95f97 f28bb3 fbb4cc fed8e3 fff4f6',leaf='1d4a2a 2c6b38 43904a 68b45c 9bd37a cdeea4',under='c084b0 dba0c4 efc0d8 f9dcea fff2f8',big='c22a5e e34d80 f67fa4 ffb0c4 ffdbe2',eye='17553a 2fa060 7be08c d8ffc8'),
 summer=dict(hair='8a1f3e b8324e e0525c f47c6e ffa88c ffd3b0',petal='8f1450 c2246a e84585 f9749f ffa9bd ffdcdc',leaf='0f3d25 1a5c32 2a8040 46a54c 78c858 b8e878',under='e8a040 f6c25c fddc88 fff0bc fffbe6',big='c4401c ea6a24 ff983c ffc266 ffe6a4',eye='0e5a4e 1ca488 5ce8c0 d0fff0'),
 autumn=dict(hair='4c1c14 78301a a04a20 c46a2c de9048 f2bc7c',petal='6e2414 9c3c18 c8601e e48a34 f4b45c fbdc9c',leaf='46280f 6b3f16 94601e b8842c d4a848 ecd07c',under='5c3222 7e4a2e a26a42 c49062 e0b98c',big='7c1c14 a83418 d45a20 ee8a38 fabc6c',eye='7a3c08 c47414 ffb43c ffeeb0'))
HUMAN=ramp('c98a7c e2a893 f3c6ae fbdcc8 feeadb fff5ec'); GD=ramp('7a5212 b98220 e8b83e ffe07a fff6c4'); K=rgb('#3a1626')
def keys(*k): return [list(x) for x in k]
def smooth(a,b,t): t=max(0,min(1,(t-a)/(b-a))); return t*t*(3-2*t)
# 꽃잎 윤곽: t는 뿌리 0에서 끝 1, 값은 너비 비율
ROUND=lambda t: min(1,.38+.75*smooth(0,.5,t))*math.sqrt(max(0,1-max(0,(t-.62)/.38)**2.4))
POINT=lambda t: min(1,.5+.7*smooth(0,.35,t))*(1-max(0,(t-.4)/.6)**1.7)
FULL=lambda t: math.sqrt(max(0,1-max(0,(t-.8)/.2)**2.4))

SPIRIT=dict(
 spring=dict(hair='8a2a8c b84cae e27cc6 f8b0da ffdcee fffafd',petal='8a2a8c b84cae e27cc6 f8b0da ffdcee fffafd',leaf='14503c 1f6e4e 349064 5cb880 96dca0 d2f8c4',under='a884cc c4a4e0 dcc6f0 efe2fa ffffff',big='c89020 ecb83c ffd868 ffeca0 fffbe0',eye='0c5c50 14b090 6cf4c4 e4fff0',skin='5a9c84 7cbc9c a4dab6 c6f0ce e0fbe2 f4fff2'),
 summer=dict(hair='a01838 d43450 f8686c ffa088 ffd4a8 fff6dc',petal='a01838 d43450 f8686c ffa088 ffd4a8 fff6dc',leaf='0c4428 14643a 249050 4cb868 8cdc7c ccf8a0',under='e8903c f8b858 ffd884 fff0bc fffce8',big='d88c14 f8b428 ffd850 fff094 fffce0',eye='7a3c08 e08c14 ffd848 fffce0',skin='4c9068 6cb07c 94d094 bce8ac dcf8c8 f2ffe4'),
 autumn=dict(hair='581828 8c2a2c c04c2c e88038 fab860 ffe8b0',petal='581828 8c2a2c c04c2c e88038 fab860 ffe8b0',leaf='38240f 5c3c18 846024 b08838 d4b05c f0dc98',under='5c2c34 844444 ac6450 d09470 ecc8a0',big='b87010 e09820 fcc444 ffe48c fff8d8',eye='8c1c10 e0481c ffa040 fff0c0',skin='8c7448 ac9460 ccb884 e4d4a8 f4e8c8 fff8e4'),
 # 하드의 시작 겉모습 도안: 1안 밤의 여왕, 2안 여신. 뼈대는 이지와 같은 꽃의 정령이다
 night=dict(hair='0c0c34 1c1c5c 343490 5c5cc0 9490e8 d4d0ff',petal='0c0c34 1c1c5c 343490 5c5cc0 9490e8 d4d0ff',leaf='080c24 121a42 222e6c 3a4c98 6880cc acc4f8',under='343c84 5460ac 8090d0 b0c0f0 e0ecff',big='4880d0 78b4f4 b0e0ff e4f8ff ffffff',eye='182c80 2c80e0 70e8ff f0ffff',skin='4c4888 6c64ac 9088cc b0a8e4 ccc4f6 ece8ff'),
 goddess=dict(hair='b83c70 dc6898 f494b4 fcbccc ffdce0 fff4ee',petal='b83c70 dc6898 f494b4 fcbccc ffdce0 fff4ee',leaf='70501c 9c7830 c8a448 e4c870 f6e4a0 fffad8',under='d8a888 ecc8a8 f8e0c8 fef0e0 fffaf2',big='c47c10 eca428 ffcc50 ffe890 fffbd4',eye='8c4c0c d88c18 ffd850 fffbd8',skin='a88c5c ccb07c e8d4a4 f6e8c4 fdf4dc fffcf0'),
 # 각성: 체력 10%에서 정원을 태운 뒤. 1안 잿불, 2안 불꽃의 여왕
 ash=dict(hair='0c090c 1c1318 30222a 48343e 644a56 846870',petal='0c090c 1c1318 30222a 48343e 644a56 846870',leaf='0e0a0a 1e1614 34261e 543a2c 785440 a87c5c',under='220e10 4c1a14 8c3014 d05818 ff9434',big='a01c08 e84810 ff801c ffbc40 fff4a8',eye='a82808 f86810 ffb830 fff8c0',skin='4c424a 6a5c66 8a7a84 a89a9e c4b6b4 e0d4cc'),
 blaze=dict(hair='780818 b41420 e83420 fc6c24 ffa838 ffdc74',petal='780818 b41420 e83420 fc6c24 ffa838 ffdc74',leaf='58081c 901424 c82c20 f06020 ffa03c ffe08c',under='a02010 d84818 f47c28 ffac40 ffd46c',big='e46810 ffa024 ffcc40 ffec84 ffffdc',eye='700818 c01020 ff4020 fff0a0',skin='a83c34 cc5c44 e88458 f8a874 ffc894 ffe0b4'),
 # 각성 새 도안: 바싹 마른 꽃이 주인공이고, 불은 가장자리를 따라 가늘게 타들어 간다
 sear=dict(hair='2a1a16 46302a 6a4a3e 8c6a56 ae8e74 ceb498',petal='341e1c 54342e 7a5046 9e7260 be9680 dabca4',leaf='1a1812 2e2a1e 48422e 665e42 877c5a aa9e78',under='32261e 524030 766046 9a8262 bea686',big='4a3422 74583a 9c7e54 c2a678 e0cca4',eye='5a2010 c05018 f0a050 ffe0b0',skin='675a52 877870 a69688 c0b2a2 d8ccbc ebe2d4'),
 # 아기 클로리스가 자란 모습: 청소년과 성인, 꽃과 불꽃
 **{k:dict(hair='b8447c e070a0 f6a0c0 ffc4d8 ffe0ea fffafc',petal='b8447c e070a0 f6a0c0 ffc4d8 ffe0ea fffafc',leaf='1c5c48 2c8060 48a87c 78cc9c b0e8bc e4fcdc',under='eca4c4 f8c8dc ffe6ee fffafa ffffff',big='c88c20 ecb43c ffd668 ffec9c fffce0',eye='0c5c50 14b090 6cf4c4 e4fff0',skin='d8a098 f0bcb0 fccfc2 ffe0d4 ffeee4 fff8f2') for k in('teen','adult')},**{k:dict(hair='a82c18 dc5424 f88438 ffb45c ffdc94 fff6d4',petal='a82c18 dc5424 f88438 ffb45c ffdc94 fff6d4',leaf='5c1820 8c2828 b84430 dc7038 f4a454 ffdc94',under='f49848 ffc068 ffe09c fff4cc fffdf0',big='d87010 f8a020 ffd040 fff090 ffffe0',eye='7c1410 d83818 ff9038 fff0b0',skin='cc8464 e4a480 f6c09c ffd6b4 ffe8cc fff4e0') for k in('teenfire','adultfire')},
 # 하드: 체력이 0이 된 뒤 다시 일어난 시든 클로리스
 withered=dict(hair='0c0812 1c1226 32203e 4c3458 6a4c70 8c6c8c',petal='0c0812 1c1226 32203e 4c3458 6a4c70 8c6c8c',leaf='0c0e12 1a1c20 2c2c30 44403e 605850 847864',under='14101c 262030 3c3246 584a60 78687c',big='4c0828 98104c e02c78 ff70a8 ffc4dc',eye='50061c c0143c ff4468 ffc0c8',skin='4c4858 6a6474 88808e a49ca6 beb6bc d6d0d2'))

def build(season,spirit=False):
    sear=season=='sear'; dead=season=='withered'; night=season=='night'; god=season=='goddess'; ash=season in('ash','sear'); blz=season=='blaze'; fire=ash or blz; gr=season in('teen','adult','teenfire','adultfire'); teen=season[:4]=='teen'; hot=season[-4:]=='fire'; look=night or god or fire or gr; flap={}
    c=(SPIRIT if spirit else SEASONS)[season]; SK=ramp(c['skin']) if spirit else HUMAN; HR,PE,LF,UN,BG,EY=(ramp(c[k]) for k in('hair','petal','leaf','under','big','eye'))
    EM=ramp('5a1c0c a83c14 e0681e f0983c ffd088') if sear else BG; dr=dead or sear
    m=Model('grown_'+season if gr else 'awake_'+season if fire else 'hard_'+season if look else 'chloris3' if dead else 'chloris2' if spirit else 'chloris',256,512 if look else 256,seed=11); G=m.G; C=m.C
    # ------------------------------------------------ 재질
    def leafy(rp,W,L,off,up,shape,kind='petal',lo=1.2,hi=4.2):
        """꽃잎이나 잎 한 장. 여러 마디로 나뉘어도 무늬가 이어진다"""
        def p(f,x,y,w,h):
            y2=(h-1-y) if up else y; t=(off+y2+.5)/L; d=abs(x+.5-w/2); hw=shape(t)*W/2
            if dr:   # 가장자리가 뜯기고 벌레 먹은 구멍이 난다
                hw-=((x*5+y2*3)%7<3)*1.1+((y2//2*5+(x>w/2)*3)%6<2)*1.5*(t>.3)
                if t>.35 and (x*7+y2*11+int(W))%23==0: return None
            if d>hw: return None
            e=hw-d; i=lo+(hi-lo)*smooth(0,.85,t)
            if kind=='petal':
                i+=.45*(1-d/(W/2)); 
                if t<.5 and (x*2+1-w)%5==0: i-=.7                     # 뿌리 쪽의 결
                if e<1 or t>.94: i=hi-1.5                             # 진한 테두리
                elif e<2: i+=.5
            else:
                if d<=.6: i=hi+.8
                elif int(d+y2)%4==0: i-=1                             # 잎맥
                if e<1: i-=.9
            if sear:   # 마른 결 → 그을린 띠 → 가는 불씨 선 → 재. 불씨는 몇 군데에서만 이어진다
                if kind=='petal':
                    T0=.70 if W>8 else .78; q=t+.07*math.sin(x*1.7+W+L)+.05*math.sin(x*.7+L*2); seg=(int(x*.45)+int(W)+int(L)*3+int(off))%5
                    if q>T0+.2: return rgb('#241a18') if (x+y2)%3 else rgb('#4a403c')
                    if q>T0+.14: return lit(EM[2 if seg<2 else 1]) if seg<3 else rgb('#1c1412')
                    if q>T0+.03: return cl(rp,0) if q>T0+.09 else cl(rp,1)
                    v=1.6+2.2*t+(.6 if d<W*.16 else 0)-(1.1 if int(d*1.1+y2*.35)%3==0 else 0)-(1.2 if e<1 else 0)
                    if d<=.6: v+=.9
                    if (x*13+y2*29+int(W)*7)*(x*3+y2*5+11)%97<4: v-=1.6     # 검버섯
                    return cl(rp,round(v-(.5 if f=='south' else 0)))
                if t>.55 and e<1 and (y2*3+x+int(W))%4==0: return lit(EM[1])
                return cl(rp,round(i-.3))
            if ash and kind=='petal' and rp is not BG:            # 끝에서부터 타들어 가는 숯. 속에는 가는 금이 비친다
                T0=.62 if W>8 else .74; bite=.09*math.sin(x*1.9+W)+.06*math.sin(x*.8+L); q=t+bite*(d<hw*.8)+.16*max(0,1-e/3)
                if q>T0+.34 or (t>.45 and e<1): return lit(EM[3 if q>T0+.4 else 2])
                if q>T0+.27 or (t>.3 and e<1): return lit(EM[1])
                if q>T0+.16: return cl(rp,0)
                if W>8 and .12<t<.6 and abs(d-(t*W*.36+math.sin(y2*.9)*.7))<.5 and (y2*7+int(W))%4: return lit(EM[0 if t>.4 else 1])
                return cl(rp,round(min(3.6,1+2.6*t+(.5 if d<W*.18 else 0)-(1 if e<1 else 0))))
            if blz and kind=='petal' and rp is not BG:            # 뿌리는 검붉고 끝만 금빛인 불길
                v=.3+3.1*t+.5*math.sin(d*1.9-y2*.55)*t+(.5 if d<hw*.4 else 0)
                if t>.84: return lit(EM[2 if e>1 else 1])
                if e<1.2: return lit(PE[4] if t>.5 else PE[3])
                return lit(cl(PE,round(v+.4))) if t>.6 else cl(PE,round(v))
            if fire and kind!='petal' and (d<=.6 or (ash and e<1 and t>.6)): return lit(EM[2 if t>.4 else 1])
            if f=='south': i-=.45
            if night and kind=='petal' and t>.25 and (x*13+y2*29+int(W)*7)*(x*3+y2*5+11)%97<2: return lit(EM[4])
            if god and kind=='petal' and e<1 and rp is not BG and shape is ROUND: return cl(BG,1.6+(y2%3==0))
            return cl(rp,round(i+m.n(.06)*.4))
        return p
    def hairp(L,off=0,tip=0,seed=0,ring=None):
        r=random.Random(seed); ph=[r.choice([0,.5,1,-.6,-1,.3]) for _ in range(80)]; cut=[r.choice([0,1,2,3]) for _ in range(80)]
        def p(f,x,y,w,h):
            if f=='up' or f=='down': return cl(HR,1.6+ph[x%80]*.5)
            if tip and h-1-y<cut[x+OFF[f]*5]*tip/3: return None
            o=x+OFF[f]*5; t=(off+y)/L; i=2.1+1.9*t+ph[o]*.75+(-.5 if x in(0,w-1) else 0)-(f=='south')*.1
            if ring and ring[0]<=y+(abs(x-w/2)/5)<=ring[1]: i+=1.3
            return cl(HR,round(i+m.n(.05)*.4))
        return p
    def skin(f,x,y,w,h): return cl(SK,3.4+dict(west=-.6,down=-1.4,south=-.3).get(f,0)-(.7 if x==w-1 and f in('north','south') else 0)+(.5 if x in(1,2) and w>3 else 0))
    def leafscale(b,trim=None):
        """잎을 비늘처럼 겹친 윗옷"""
        def p(f,x,y,w,h):
            if trim and f not in('up','down') and y==trim: return cl(GD,2.2+(x%3==0)*1.2)
            col=x+OFF[f]*3; row=y//4; q=(col+(row%2)*2)%4; yy=y%4
            i=b+(1.2 if q==1 else .3 if q in(0,2) else -.6)-(yy==3)*1.3+(yy==0)*.5+SH[f]*.35
            return cl(LF,round(i))
        return p
    def under(s):
        def p(f,x,y,w,h):
            if f=='up': return UN[1]
            if f=='down': return cl(UN,0)
            return cl(UN,round(1.6+FOLD[(x+OFF[f]+s)%12]*.9+1.2*y/h))
        return p
    gem=lambda rp:(lambda f,x,y,w,h: lit(cl(rp,2.4 if (x+y)%2 else 3.2)))
    # 작은 꽃 그림
    FL={'daisy':(["_ww_w","wwyww","_yYyw","wwyww","w_ww_"],dict(w=rgb('#ffffff'),y=rgb('#f6c431'),Y=rgb('#e09a1c'))),
        'corn':(["b_b_b","_BBB_","bBcBb","_BBB_","b_b_b"],dict(b=rgb('#6f8cf0'),B=rgb('#4664d8'),c=rgb('#2c3c9c'))),
        'rose':(["_ppp_","pPPpp","pPcPp","ppPPp","_ppp_"],dict(p=BG[3],P=BG[1],c=BG[0])),
        'butter':(["_yy__","yyYyy","yYoYy","yyYyy","__yy_"],dict(y=rgb('#ffe45e'),Y=rgb('#f8c22c'),o=rgb('#d98818'))),
        'violet':(["_v_v_","vvVvv","_VyV_","vvVvv","_v_v_"],dict(v=rgb('#c79cf4'),V=rgb('#9a64dc'),y=rgb('#ffe45e')))}
    if season=='autumn':
        T={'daisy':'#f3dcae','corn':'#a8562c','butter':'#e8a83c','violet':'#8c4a54'}
        for k,h in T.items(): FL[k]=(FL[k][0],{q:(tuple(int((a*.35+b*.65)) for a,b in zip(v,rgb(h)))) for q,v in FL[k][1].items()})
    def flower(name,parent,at,rot,kind,s=0):
        rows,pal=FL[kind]; x,y,z=at; G(name,parent,at,rot)
        C(name,name,(x-2.5,y-2.5,z-.2),(5,5,0),lambda f,i,j,w,h: None if rows[j][i]=='_' else pal[rows[j][i]],.06+s*.3,share='fl_'+kind)
        C(name+'_c',name,(x-.5,y-.5,z-1),(1,1,1),lambda f,i,j,w,h: rgb('#f0b428') if kind!='corn' else rgb('#8fa8ff'),.1+s,share='flc_'+('b' if kind=='corn' else 'a'))
    def petal(name,parent,at,rot,W,segs,paintrp,shape,up=False,kind='petal',share=None,infl=.1,lo=1.2,hi=4.2):
        """마디가 이어진 꽃잎. segs=[(길이, 더 굽는 각도)]. 앞(-Z)을 보고 자란다"""
        x,y,z=at; L=sum(s[0] for s in segs); off=0; par=parent
        for j,(l,a) in enumerate(segs):
            n=name if j==0 else f'{name}_{j+1}'; yy=y+off if up else y-off
            G(n,par,(x,yy,z),rot if j==0 else (a,0,0)); C(n,n,(x-W/2,yy if up else yy-l,z),(W,l,0),leafy(paintrp,W,L,off,up,shape,kind,lo,hi),infl-j*.03,share=share and f'{share}{j}'); par=n; off+=l
    ring=lambda r,psi,y,cz=0:(-r*math.sin(math.radians(psi)),y,cz-r*math.cos(math.radians(psi)))
    # ------------------------------------------------ 뼈대
    G('root',None,(0,0,0)); G('fig','root',(0,0,0)); G('body','fig',(0,28,0)); G('head','body',(0,48,0))
    # ------------------------------------------------ 머리: 얼굴 16x16
    face=["cccccccccccccccc"]*5+["cchhhcccccchhhcc","cccccccccccccccc","ckkkkkcccckkkkkc","ccwDHwccccwDHwcc","ccwMLwccccwMLwcc","ccwLLwccccwLLwcc","cpppcccsscccpppc","ccccccccccccccCc".replace("C","c"),"ccccccqttqcccccc","cccccccqqccccccc","dccccccccccccccd"]
    if spirit: face=["cccccccccccccccc"]*3+["cccccccggccccccc","cccccccggccccccc","ccccccccgccccccc","kkcccccccccccckk","ckkkkcccccckkkkc","ccDMMkcccckMMDcc","ccDMLHccccHLMDcc","gccDLLccccLLDccg","cgccccccccccccgc","ccgcccccccccvgcc".replace("v","c"),"cccccccttccccccc","cccccccccccccccc","dccccccccccccccd"]
    if dead:   # 금이 간 얼굴, 검은 눈물 자국, 다문 입
        face=["cccccccccccccccc","ccccccccccccgccc","cccccccccccgcccc","ccccccccccggcccc","cccccccccgcccccc","cccccccccccccccc","cckkccccccccckcc","ckkkkcccccckkkkc","cckMMkcccckMMkcc","ccDMLkcccckLMDcc","ccDLLcccccccLLDc"[:16],"cckccccccccccgcc","cckcccccccckgccc","ccckccctttcccccc","gccccccccccccccc","dgccccccccccckcd"]
    if ash: face=["ccccccccccgccccc","cccccccccggccccc","cgcccccccgcccccc","ccgccccccggccccc","ccggcccccgcccccc","cccccccccccccccc","kkccccccccccccck","kkkkccccccccckkk","ckkkkkcccckkkkkc","ckDMLkcccckLMDkc","ccDLHkcccckHLDcc","ccgcccccccccccgc","cggcccccccccgggc","cgccccctttcccgcc","cccccccccccccccc","dgcccccccccccccd"]
    if blz: face=["ccccccckkccccccc","cccccccggccccccc","ccccccgkkgcccccc","ccccccgggccccccc","ccccccccgccccccc","cccccccccccccccc","kkcccccccccccckk","kkkkcccccccckkkk","ckkMkkcccckkMkkc","ccDMHLkcckLHMDcc","gccDLLccccLLDccg","ggccccccccccccgg","cgcccccccccccccg","cccccccttccccccc","cccccccccccccccc","dccccccccccccccd"]
    C('head','head',(-8,48,-8),(16,16,16),m.on(skin,'north',face,dict(c=SK[4],s=SK[3],d=SK[2],h=HR[1],k=LF[0] if spirit else K,w=rgb('#ffffff'),D=EY[0],H=rgb('#ffffff')+(1,),M=lit(EY[1]),L=lit(EY[2]),p=rgb('#fccdc0'),q=rgb('#f0a098'),t=rgb('#b03c78' if spirit else '#c43a58'),g=lit(EM[2] if fire else LF[4]))))
    G('lids','head',(0,56,-8)); 
    for s in(-1,1): C(f'lid{s+1}','lids',(2 if s>0 else -6,53,-8.25),(4,3,1),lambda f,x,y,w,h: (LF[0] if spirit else K) if y==h-1 and f=='north' else SK[4] if y else SK[3],share='lid')
    if not spirit:
        # 머리카락: 덮개, 앞머리, 옆머리, 등으로 흐르는 긴 머리
        bang=[15,12,7,6,5,5,5,4,4,5,5,5,6,7,12,15]
        cap=hairp(26,0,0,3,ring=(5,6.6)); 
        def capp(f,x,y,w,h):
            if f=='down': return None
            if f=='north' and y>=bang[x]: return None
            if f in('east','west') and y>=13 and (x if f=='west' else w-1-x)>10: return None
            if f=='up': return cl(HR,2.4+((x*7)%5-2)*.35-(x==8)*1.2+(y<6)*.5)
            return cap(f,x,y,w,h)
        C('hair_cap','head',(-8,48,-8),(16,16,16),capp,.9)
        for i,(x,w,h,rz) in enumerate(((5.2,4,5,-7),(1.7,4,5,-5),(-1.9,4,4,6),(-5.4,4,5,8))):
            G(f'bang{i}','head',(x,62.5,-9),(4,0,rz)); C(f'bang{i}',f'bang{i}',(x-w/2,62.5-h,-9.9),(w,h,1),(lambda sh:lambda f,X,y,W,H: None if f in('north','south') and y>=H-2 and not (1<=X<=W-2 if y==H-2 else X==(1 if sh<0 else 2)) or (f in('east','west') and y>H-3) else hairp(20,2,0,9)(f,X,y,W,H))(rz),.1+i*.04)
        for s in(-1,1):
            n='lock_r' if s>0 else 'lock_l'; x=s*8.3
            G(n,'head',(x,57,-6.5),(3,0,s*4)); C(n,n,(x-1.5,43,-8.2),(3,14,3),hairp(32,4,0,21),.25,share='lk1'); G(n+'_2',n,(x,43.5,-6.7),(-4,0,-s*3)); C(n+'_2',n+'_2',(x-1.5,32,-8.2),(3,12,3),hairp(32,18,4,21),0,share='lk2')
        BK=[(-6.8,-.4,9),(-3.4,.7,4),(0,1.2,0),(3.4,.7,-4),(6.8,-.4,-9)]
        for i,(x,dz,rz) in enumerate(BK):
            n=f'hair{i}'; z=6.4+dz; G(n,'head',(x,60,z+1.5),(-4,0,-rz*.6)); C(n,n,(x-2.5,45,z),(5,15,3),hairp(48,4,0,30+i),.3+.06*(i%2),share=None)
            G(n+'_2',n,(x,45.5,z+1.5),(-9,0,-rz*1.1)); C(n+'_2',n+'_2',(x-2.5,32,z),(5,14,3),hairp(48,18,0,30+i),.12+.06*(i%2)); G(n+'_3',n+'_2',(x,32.5,z+1.5),(13,0,rz*2.3)); C(n+'_3',n+'_3',(x-2,19,z+.5),(4,14,2),hairp(48,32,5,30+i),.12+.05*(i%2))
        for i,(b,at,k) in enumerate((('hair1_2',(-3.3,42,11),'daisy'),('hair3_2',(3.6,36,11),'violet'),('hair2_2',(0,45,11.2),'rose'),('hair4_2',(6.6,41,10),'butter'),('hair0_3',(-6.6,29,10),'corn'))): flower(f'hairfl{i}',b,at,(0,180,15*i),k)
        # 화관과 머리 옆의 큰 꽃
        C('wreath','head',(-8,61.6,-8),(16,2,16),lambda f,x,y,w,h: None if f in('up','down') else cl(LF,1.4+((x+y*2+OFF[f])%4)*.6),1.5)
        kinds=['rose','daisy','corn','butter','violet','daisy']; 
        for i in range(14):
            a=i*360/14+13; u=math.radians(a); q=10/max(abs(math.sin(u)),abs(math.cos(u))); q=min(q,11.6); at=(-q*math.sin(u),63.2+(i%2)*.7,-q*math.cos(u))
            if 262<a<325: continue
            flower(f'cr{i}','head',at,(24,a,i*20%40-20),kinds[i%6],.12*(i%3))
        for i in range(10):
            a=i*36+4; u=math.radians(a); q=min(9.8/max(abs(math.sin(u)),abs(math.cos(u))),11.2); petal(f'crl{i}','head',(-q*math.sin(u),62.6,-q*math.cos(u)),(-34 if i%2 else 14,a,40 if i%2 else -40),4,[(6,0)],LF,POINT,True,'leaf','crl',.1)
        B0=(9.4,61.5,-8.6); G('bigfl','head',B0,(4,-30,0))
        for k,(n,W,L,t) in enumerate(((6,6,7,-12),(5,5,5,-34),(4,3,3,-58))):
            for i in range(n):
                nm=f'bf{k}_{i}'; r=360/n*i+k*30; G(nm+'z','bigfl',(B0[0],B0[1],B0[2]-k*.7),(0,0,r)); petal(nm,nm+'z',(B0[0],B0[1]+.6,B0[2]-k*.7),(t,0,0),W,[(L,0)],BG,ROUND,True,'petal',f'bf{k}',.12,.4,3.8)
        C('bf_c','bigfl',(B0[0]-1.5,B0[1]-1.5,B0[2]-3.2),(3,3,2),gem(GD))
        for i,r in enumerate((-75,-125,-170)): G(f'bfl{i}z','bigfl',(B0[0],B0[1],B0[2]+.6),(0,0,r)); petal(f'bfl{i}',f'bfl{i}z',(B0[0],B0[1]+3,B0[2]+.6),(8,0,0),6,[(11,0)],LF,POINT,True,'leaf','bfl',.12)
    else:
        # 2안: 머리카락 대신 꽃잎. 얼굴이 활짝 핀 꽃의 한가운데에 있다
        line=[13,9,6,4,3,2,1,1,1,1,2,3,4,6,9,13]
        C('scalp','head',(-8,48,-8),(16,16,16),lambda f,x,y,w,h: None if f=='down' or (f=='north' and y>=line[x]) else cl(HR,round((1.2 if f!='up' else 2.4)+(1.4 if (x*3+y)%7==0 else 0)+1.6*y/16)),.5)
        G('halo','head',(0,57,6))
        CER=lambda t: min(1,.42+.7*smooth(0,.4,t))*(1-max(0,(t-.45)/.55)**2.1); SOFT=lambda t: ROUND(t); FLM=lambda t:(min(1,.45+.8*smooth(0,.35,t))*(1-max(0,(t-.36)/.64)**1.25))*(1+.13*math.sin(t*17)); HSH=CER if night or gr and hot else SOFT if god else FLM if blz else ROUND
        HL=((9,12,(11,8),34,7.6,0),(8,9,(8,6),14,6.4,.5)) if teen else ((13,12,(15,11),30,8,0),(12,10,(12,8),16,6.8,.5),(11,8,(8,6),2,5.6,0)) if gr else ((11,13,(17,13),24,8,0),(11,11,(13,9),8,6.4,.5),(10,8,(9,7),-2,5.2,0)) if ash else ((15,11,(20,20),26,8.4,0),(13,11,(16,14),12,6.8,.5),(11,8,(10,8),0,5.4,0)) if blz else ((13,9,(17,16),30,7.8,0),(12,9,(15,12),14,6.6,.5),(11,7,(11,8),0,5.4,0)) if night else ((13,12,(18,13),26,8,0),(12,11,(14,10),12,6.6,.5),(11,9,(9,8),0,5.4,0)) if god else ((9,13,(15,11),20,7.2,0),(8,11,(12,8),4,5.6,.5))
        for k,(n,W,L,t,z,off_) in enumerate(HL):
            for i in range(n):
                roll=(i-(n-1)/2)*((300 if k<2 else 290)/n if look else 31 if k==0 else 32)+dr*((i*37+k*11)%13-6); nm=f'halo{k}_{i}'; G(nm+'z','halo',(0,57,z),(0,0,roll)); petal(nm,nm+'z',(0,61,z),(t+dr*((i*29)%31),0,0),W,[(L[0],0),(L[1]-dr*(i%3)*2,-20+dr*(50 if i%2 else 10))],(PE,UN,BG)[k] if night else (PE,UN,PE)[k] if god or gr else (PE,PE,BG)[k] if blz else (PE,PE,UN)[k] if ash else PE,HSH,True,'petal',f'halo{k}'+(str(i) if dr else ''),.12+.02*(i%2),(0,.6,1)[k],((3.2,3.1,4.2)[k] if night else (3.4,4.4,4.6)[k] if god else 3.7 if k==0 else 3.3))
        # 이마에서 양옆으로 빗어 넘긴 꽃잎
        # 정수리를 덮는 꽃잎 봉오리
        for k,(n,r,W,L,t,o) in enumerate(((8,3,9,9,106,0),(8,1.2,8,8,97,22.5))):
            for i in range(n):
                a=360/n*i+o; q=ring(r,a,66.2+.7*k); petal(f'top{k}_{i}','head',q,(-t,a,0),W,[(L,0)],PE,ROUND,True,'petal',f'tp{k}',.08,.8,3.8)
        for s_ in(-1,1):
            for j,(x,rz,L,W) in enumerate(((1.6,58,11,7),(4.6,38,12,7),(7.4,14,13,6))): petal(f'fr{j}{s_+1}','head',(s_*x,64.6-j*.5,-8.7-.25*j),(6,0,s_*rz),W,[(L,0)],PE,ROUND,False,'petal',f'fr{j}',.1,.8,3.8)
            n='lock_r' if s_>0 else 'lock_l'; petal(n,'head',(s_*9,58,-5.5),(6,-s_*30,s_*7),6,[(15,0),(14,-8)],PE,ROUND,False,'petal','lk',.12,.8,4.2)
            for j,z_ in enumerate((-2.6,3.4)): petal(f'side{j}{s_+1}','head',(s_*(8.8+.2*j),64,z_),(5,-s_*90,0),9,[(10,0),(9,-6)],PE,ROUND,False,'petal','sd',.1,.4,3.6)
            # 잎 모양의 긴 귀, 빛나는 꽃술 더듬이
            G(f'ear{s_+1}','head',(s_*8,56,-2),(0,0,-s_*64)); petal(f'earl{s_+1}',f'ear{s_+1}',(s_*8,56,-2),(-6,s_*20,0),6,[(13,0)],LF,POINT,True,'leaf','ear',.14)
            par='head'; y=64
            for j,(l,q) in enumerate(((7,(-14,0,-s_*22)),(6,(-22,0,-s_*8)),(5,(-34,0,-s_*4)))):
                n=f'ant{s_+1}_{j}'; G(n,par,(s_*3,y,-6),q); C(n,n,(s_*3-.5,y-.3,-6.5),(1,l+1,1),m.plain(BG,1.6+j*.6,.2),.05,share=f'ant{l}'); par=n; y+=l
            C(f'ant{s_+1}_tip',par,(s_*3-1.5,y-.5,-7.5),(3,3,3),gem(BG),0,share='tip')
        for i,(x,z,ry) in enumerate(((-6.5,7,14),(-3.2,8.4,7),(0,9.2,0),(3.2,8.4,-7),(6.5,7,-14))):
            n=f'hair{i}'; petal(n,'head',(x,60,z),(9,180+ry*1.6,0),10,[(16,0),(15,-6),(14,14)],PE,ROUND,False,'petal','hr',.12+.03*(i%2),.2,4)
        if dead or ash:   # 검은 가시관
            for i in range(9):
                a=40*i; n=f'th{i}'; at=ring(9.6,a,63); G(n,'head',at,(-24-(i*17)%20,a,(i*23)%30-15)); C(n,n,(at[0]-1,62,at[2]-1),(2,6,2),lambda f,x,y,w,h: cl(LF,1+(y<2)*2),0,share='th0'); G(n+'_2',n,(at[0],68,at[2]),(-14,0,0)); C(n+'_2',n+'_2',(at[0]-.5,67.6,at[2]-.5),(1,5+i%3,1),lambda f,x,y,w,h: lit(EM[2]) if y<2 else LF[2],0,share=f'th1{i%3}')
        G('forehead','head',(0,61.5,-9),(8,0,0))
        for i in range(5): G(f'fh{i}z','forehead',(0,61.5,-9),(0,0,72*i)); petal(f'fh{i}',f'fh{i}z',(0,62,-9),(-22,0,0),3,[(4,0)],BG,ROUND,True,'petal','fh',.08,1,4)
        C('fh_c','forehead',(-1,60.5,-10.2),(2,2,1),gem(EY))
    # ------------------------------------------------ 몸: 잎 윗옷
    C('neck','body',(-2.5,46,-2.5),(5,3,5),skin)
    neck=[2,2,2,3,3,4,4,4,4,3,3,2,2,2]
    ls=leafscale(2.6)
    def chest(f,x,y,w,h):
        if f=='up': return skin(f,x,y,w,h)
        if gr: return cl(GD,2.2+(x%2)) if y==0 or y==5 and f=='north' and x in(6,7) else ls(f,x,y,w,h)
        if f=='north':
            if y<neck[x]: return SK[2] if y==1 and x in(4,5,8,9) else SK[4]
            if y==neck[x]: return cl(GD,2.4+(x%2))
        elif y<2: return skin(f,x,y,w,h)
        elif y==2: return cl(GD,2+(x%2))
        return ls(f,x,y,w,h)
    C('chest','body',(-7,36,-4),(14,12,8),chest)
    # 가슴선: 윗옷에 덮인 한 덩어리의 완만한 굴곡
    G('bust','body',(0,44.2,-3.6),(24,0,0)); (lambda *a:None) if gr else 0
    if not gr: C('bust','bust',(-6,37.8,-4.4),(12,6,4),lambda f,x,y,w,h: cl(GD,2.4+(x%2)) if f=='north' and y==0 else cl(LF,round(3-(y>3)*.9+(.8 if (x+(y//3)*2)%4==1 else 0)-(y%3==2)*.7-(.8 if x in(0,w-1) else 0)-(.7 if x in(5,6) and y>1 else 0)+SH[f]*.35)),.1)
    if spirit:
        for i in range(8): a=45*i; petal(f'cup{i}','body',ring(5,a,31,0),(-7 if i%4 else -4,a,0),6,[(13,0)],LF,POINT,True,'leaf','cup',.12,.6,4.2)
    C('waist','body',(-5,28,-3.5),(10,9,7),m.on(leafscale(2),'north',["....gg....","...g..g...","....gg....","...g..g...","....gg....","...g..g...","....gg....","...g..g...","....gg...."],dict(g=GD[3])),.15)
    C('brooch','body',(-1,43.6,-5.6),(2,2,1),gem(EY),.1)
    for s in(-1,1): petal(f'col{s+1}','body',(s*2.2,45.6,-4.6),(10,-s*14,s*66),4,[(7,0)],PE,ROUND,False,'petal','col',.15)
    C('hips','body',(-6.5,23,-4.5),(13,6,9),under(0),.1); C('belt','body',(-5.5,27,-4),(11,2,8),lambda f,x,y,w,h: cl(GD,1.6+((x+y)%3)*.8),.5)
    G('beltfl','body',(0,28,-5.2),(-4,0,0))
    for i in range(6): G(f'bt{i}z','beltfl',(0,28,-5.2),(0,0,60*i)); petal(f'bt{i}',f'bt{i}z',(0,28.5,-5.2),(18,0,0),4,[(5,0)],BG,ROUND,True,'petal','bt',.1,.6,3.8)
    C('beltfl_c','beltfl',(-1,27,-6.6),(2,2,1),gem(GD),.1)
    # 치마: 뒤집은 꽃송이. 속치마, 긴 꽃잎 여덟 장, 짧은 꽃잎 여덟 장, 꽃받침 잎
    G('skirt','body',(0,28,0)); 
    if spirit: C('skirt_in','skirt',(-6,8,-5),(12,17,10),under(2)); SKS,OVS=[(14,0),(13,-4)],[(11,0),(11,-10)]
    else: C('skirt_in','skirt',(-7.5,-1,-6),(15,26,12),under(2)); C('skirt_in2','skirt',(-8.5,-4,-7),(17,14,14),under(5)); SKS,OVS=[(17,0),(16,6)],[(12,0),(12,8)]
    for i in range(8):
        a=22.5+45*i; petal(f'sk{i}','skirt',ring(5.6,a,27),(26 if spirit else 17,a,0),13,SKS,UN,ROUND,False,'petal','sk',.1,1.2,3.6)
    for i in range(8):
        a=45*i; petal(f'ov{i}','skirt',ring(6,a,28),(42 if spirit else 28,a,0),13,OVS,PE,ROUND,False,'petal','ov',.1,1,3.9)
    for i in range(8):
        a=22.5+45*i; petal(f'se{i}','skirt',ring(6.4,a,28.6),(46,a,0),5,[(9,0)],LF,POINT,False,'leaf','se',.1)
    if gr:
        for i in range(8): a=45*i+22; petal(f'cap{i}','body',ring(4.4,a,47.6),(74 if i in(0,7) else 58,a,0),7,[(6,0),(5,-26)],PE if i%2 else UN,ROUND,False,'petal','cap',.12,1.4,4.6)   # 꽃잎 어깨 망토
    if look and not teen:   # 치마 밑단을 한 겹 더, 뒤로는 뿌리 위에 끌리는 꽃잎 옷자락
        for i in range(10): a=36*i; petal(f'hem{i}','skirt',ring(5.4,a,24),(19,a,0),12,[(13,0),(12,10)],PE if night or fire or gr else BG,FLM if blz else POINT if night or fire else ROUND,False,'petal','hem',.08,.8 if night else 1.6,3.8)
        for i,a in enumerate((180,158,202)): petal(f'train{i}','skirt',ring(6.4,a,27),(34,a,0),18,[(14,0),(12,6),(13,26),(12,10),(10,-16)] if not gr else [(14,0),(14,-14),(13,-8),(12,8),(11,16)],PE if night or fire else UN,FLM if blz else ROUND,False,'petal','trn',.14-.03*(i>0),.8,4.2)
    if not spirit:
      for i,(a,k) in enumerate(((22.5,'daisy'),(-67.5,'corn'),(112.5,'violet'),(157.5,'butter'),(-157.5,'daisy'))): flower(f'skfl{i}',f'sk{int((a%360-22.5)//45)}_2',(ring(5.6,a,27)[0],3,ring(5.6,a,27)[2]-.7),(0,0,0),k)
    # 다리: 잎 장화와 감긴 덩굴
    if spirit:
        # 다리 대신 꼬인 줄기와 땅을 기는 뿌리 여덟 가닥
        twist=lambda f,x,y,w,h: lit(EM[1+(y%3==0)]) if fire and (x*2+y+OFF[f]*2)%(37 if sear else 11)==0 else cl(LF,round(1+((x+y+OFF[f]*2)%5<2)*1.3+m.n(.2)*.5))
        if not gr or teen: C('trunk','fig',(-4.5,4,-4.5),(9,24,9),twist); C('trunk2','fig',(-6,4,-6),(12,8,12),twist)
        G('roots','fig',(0,6,0))
        if gr and not teen:   # 아래로 갈수록 가늘어지는 겹꽃잎 꼬리와 나풀거리는 리본 덩굴
            for k,(n_,y_,W_,sg,t_,rp) in enumerate(((9,20,12,[(13,0),(12,-8)],19,UN),(8,12,11,[(12,0),(12,-6)],14,PE),(7,3,10,[(11,0),(11,-5)],11,UN),(6,-7,8,[(10,0),(12,-4)],8,PE),(5,-18,6,[(9,0),(12,2)],6,UN))):
                for i in range(n_): a=360/n_*i+k*19; n=f'tl{k}_{i}'; petal(n,'roots',ring(5-.8*k,a,y_),(t_,a,0),W_,sg,rp,POINT if hot else ROUND,False,'petal',f'tl{k}',.08,1.2,4.6); flap[n]=(2+k*.8,0,1.5,-k*.7+i*.5)
            C('tailc','roots',(-2,-18,-2),(4,44,4),twist)
            for i in range(6):
                a=60*i+30; n=f'rb{i}'; petal(n,'roots',ring(5.5,a,20),(58,a,0),4,[(14,0),(14,-26),(13,-22),(12,-6),(11,30)],LF if i%2 else PE,lambda t:(.75+.25*math.sin(t*9))*(1-max(0,(t-.75)/.25)**2),False,'petal','rb',.06,1.6,4.8)
                for j in range(5): flap[n+(f'_{j+1}' if j else '')]=(4+2*j,0,3+j,-j*.8+i)
                at=ring(5.5,a,20); G(f'rf{i}',n+'_5',(at[0],-44,at[2]),(0,0,0))
                for j in range(5): G(f'rf{i}{j}z',f'rf{i}',(at[0],-44,at[2]),(0,0,72*j)); petal(f'rf{i}{j}',f'rf{i}{j}z',(at[0],-43.4,at[2]),(-14,0,0),4,[(5,0)],PE if i%2 else UN,ROUND,True,'petal','rf',.08,1.4,4.6)
                C(f'rfc{i}',f'rf{i}',(at[0]-1,-45,at[2]-1.6),(2,2,2),gem(BG),0,share='rfc')
        for i in range(0 if gr and not teen else 8):
            a=45*i+22.5; at=ring(4.5,a,9); par='roots'; y=9; L_=1+.12*(i%3-1)
            for j,(l,q,w) in enumerate(((8,-126,4),(7,24,3),(6,30,2)) if gr else ((10,-122,5),(10,20,4),(9,16,3),(8,34,3),(6,44,2))):
                n=f'root{i}'+(f'_{j+1}' if j else ''); G(n,par,(at[0],y,at[2]),(q,a,0) if j==0 else (q*L_,0,(8 if i%2 else -8) if j>1 else 0)); C(n,n,(at[0]-w/2,y-.5,at[2]-w/2),(w,l+1,w),twist,0,share=f'rt{j}'); par=n; y+=l
                if j in(1,3): petal(n+'l',n,(at[0],y-4,at[2]),(-52,90 if (i+j)%2 else -90,0),5,[(8,0)],LF,POINT,True,'leaf','rl',.08)
            if i%2==0 or look:
                for k in range(5): petal(f'root{i}b{k}',par,(at[0],y,at[2]),(-40,72*k,0),4,[(5,0)],BG,ROUND,True,'petal','rb',.08,.8,3.8)
        G('orbit','fig',(0,34,0))
        for i in range(7): u=i*360/7; C(f'orb{i}','orbit',(27*math.sin(math.radians(u))-1,22+(i*17)%38,27*math.cos(math.radians(u))-1),(2,2,2),gem(BG if i%2 else EY),0,share=f'orb{i%2}')
    else:
      for s,n in((1,'right_leg'),(-1,'left_leg')):
          G(n,'fig',(s*3.4,33,0)); C(n,n,(s*3.4-2.5,0,-2.5),(5,33,5),lambda f,x,y,w,h: cl(LF,round(2.4+(x%2)*.7-(y==h-1))) if y>=22+(x%2)*2 or f=='down' else LF[3] if (x+y+OFF[f]*5)%9==0 else skin(f,x,y,w,h),share='leg')
          C(n+'_toe',n,(s*3.4-2.5,0,-4.5),(5,3,2),m.plain(LF,2.6,.2),share='toe'); flower(n+'_fl',n,(s*3.4,7,-3),(0,0,0),'daisy')
    # 팔: 어깨 꽃잎, 팔꿈치, 덩굴, 손목의 잎
    for s,n in((1,'right_arm'),(-1,'left_arm')):
        x=s*9.2; G(n,'body',(x,45.5,0),(4,0,s*9)); C(n,n,(x-2.5,34,-2.5),(5,13,5),skin,share='ua'); f=n[:-4]+'_fore'
        G(f,n,(x,34.5,0),(18,0,-s*4)); vine=lambda f_,X,y,w,h: LF[3] if (X+OFF[f_]*5+y*2)%13 in(0,1) and f_ not in('up','down') else LF[4] if (X+OFF[f_]*5+y*2)%13==2 and y%3==0 else None
        C(f,f,(x-2.5,22,-2.5),(5,13,5),(lambda f_,X,y,w,h: cl(LF,round(4.6-y*.24+((X+y)%4==0)*-.8)) if y>1 else skin(f_,X,y,w,h)) if spirit else skin,-.12,share='fa'); C(f+'_vine',f,(x-2.5,23,-2.5),(5,12,5),vine,.35,share='fv')
        for i in range(5): petal(f'{n}_sl{i}',n,(x+(-1.6*math.sin(math.radians(72*i))),47.2,-1.6*math.cos(math.radians(72*i))),(52,72*i+(0 if s>0 else 36),0),7,[(5,0),(6 if spirit else 5,-26)],LF if spirit else PE,POINT if spirit else ROUND,False,'leaf' if spirit else 'petal','sl',.1,1,3.9)
        for i in range(4): petal(f'{f}_cf{i}',f,(x-2.5*math.sin(math.pi/2*i),27,-2.5*math.cos(math.pi/2*i)),(150,90*i,0),5,[(6,0)],LF,POINT,False,'leaf','cf',.1)
    # 등 뒤의 꽃잎 날개
    G('wings','body',(0,41,5))
    if night:      # 달나방 날개: 눈알 무늬가 빛난다
        wx=lambda f,x,w:(w-1-x) if f=='north' else x
        def upper(s,W=40,H=44):
            def p(f,x,y,w,h):
                X=wx(f,x,w) if s>0 else w-1-wx(f,x,w); u=X/w; top=17*(1-u)**1.6; bot=32+11*math.sin(u*2.6); 
                if u>.8: q=(u-.8)/.2; bot-=26*q*q; top+=5*q*q
                if y<top or y>bot: return None
                e=min(y-top,bot-y,w-1-X); d=math.hypot(X-25,y-20)
                if d<6.4: return lit(EM[4]) if 3<d<4.4 else PE[0] if d<=3 and (abs(X-25)>.6 or y>21) else lit(EM[1]) if d<=3 else cl(PE,1)
                if y-top<2.6: return cl(PE,1+(X%3==0)*2)
                if e<1.4: return cl(BG,2)
                i=.8+3*u-(int((math.atan2(y-28,X+3)+2)*13)%3==0)*.9; return lit(EM[3]) if (X*13+y*29)*(X*3+y*5+11)%97<2 else cl(UN if u>.4 else PE,round(i if u>.4 else 1.4+3*u))
            return p
        def lower(s):
            def p(f,x,y,w,h):
                X=wx(f,x,w) if s>0 else w-1-wx(f,x,w); t=y/h; hw=10*(1-smooth(.1,.62,t))+2+2.4*smooth(.8,.95,t); d=abs(X-10-5*math.sin(t*3.4))
                if d>hw or (t>.95 and d>2): return None
                if hw-d<1.2: return cl(BG,2)
                q=math.hypot(X-11,y-13)
                return (lit(EM[4]) if q>2 else PE[0]) if q<4 else cl(UN,round(.4+3*t-(X%4==0)*.8))
            return p
        for s in(-1,1):
            G(f'mu{s}','wings',(s,43,5.4),(0,-s*24,0)); C(f'mu{s}',f'mu{s}',(s if s>0 else -1-40,18,5.4),(40,44,0),upper(s),.05); G(f'ml{s}','wings',(s,36,6),(0,-s*32,s*10)); C(f'ml{s}',f'ml{s}',(s if s>0 else -1-22,-10,6),(22,48,0),lower(s),.05); flap[f'mu{s}']=(0,s*11,0,0); flap[f'ml{s}']=(0,s*9,0,-.5)
        # 두 더듬이 사이에 떠 있는 초승달, 검은 장미와 은빛 가시로 된 관
        def moon(f,x,y,w,h):
            if f not in('north','south'): return None
            X=x-w/2+.5; Y=h/2-.5-y; q=math.hypot(X,Y); q2=math.hypot(X,Y-4)
            return None if q>w/2 or q2<w/2-2.4 else lit(rgb('#fff6c4') if (x*5+y*3)%7 else rgb('#ffe48c'))
        G('moon','head',(0,91,-3)); C('moon','moon',(-11,80,-3.5),(22,22,1),moon); flap['moon']=(0,0,7,0)
        BRS=ramp('0a0818 1c1434 34245c 58408c 8468b8')
        for i in range(9):
            a=-88+22*i; q=ring(9.8,a,65.6,.5); G(f'spk{i}','head',q,(-14,a,0)); h=(5,7,6,9,8,9,6,7,5)[i]; C(f'spk{i}',f'spk{i}',(q[0]-.5,q[1],q[2]-.5),(1,h,1),lambda f,x,y,w,h: lit(EM[3]) if y<2 else cl(UN,1.6+y*.1),0,share=f'spk{h}')
            G(f'cr{i}','head',q,(10,a,i*17))
            for k,(n_,W_,L_,t_) in enumerate(((5,5,4,14),(4,3,3,44))):
                for j in range(n_): G(f'cr{i}{k}{j}z',f'cr{i}',(q[0],q[1],q[2]-k*.4),(0,0,360/n_*j+k*30)); petal(f'cr{i}{k}{j}',f'cr{i}{k}{j}z',(q[0],q[1]+.4,q[2]-k*.4),(t_,0,0),W_,[(L_,0)],BRS,ROUND,True,'rose',f'crp{k}',.08,.8,3.8)
    if gr:
        def lepi(s,W,H,top):   # 꽃잎으로 된 나비 날개. 금빛 잎맥, 물방울 무늬, 짙은 테두리
            def p(f,x,y,w,h):
                X=((w-1-x) if f=='north' else x) if s>0 else (x if f=='north' else w-1-x); u=X/w; v=y/h
                if top: a=.50*(1-u)**1.25+.26*max(0,(u-.84)/.16)**2; b=.60+.20*math.sin(u*2.3)-.46*max(0,(u-.70)/.30)**1.8
                else: a=.02+.22*max(0,(u-.55)/.45)**2; b=.50+.48*math.sin(min(1,u*1.25+.12)*2.4)-.75*max(0,(u-.62)/.38)**1.7
                scal=.022*math.sin(X*1.05); a+=scal; b+=scal
                if v<a or v>b or X>w-1.2: return None
                e=min((v-a)*h,(b-v)*h,w-X); cx,cy=(0,.54) if top else (0,.12); an=math.atan2(v-cy,(u-cx)*1.1+.05); vein=abs(math.sin(an*(6.5 if top else 5.5)))<.11
                if e<1.1: return cl(PE,1)
                if e<2.4: return cl(PE,2 if (X+y)%3 else 1)
                for (dx,dy,q_) in (((.80,.21,3.1),(.84,.42,2.5),(.74,.60,2.1),(.58,.30,1.9)) if top else ((.60,.30,2.8),(.56,.58,2.3),(.40,.76,1.8))):
                    d=math.hypot((u-dx)*w,(v-dy)*h)
                    if d<q_-1.2: return lit(BG[4])
                    if d<q_: return lit(BG[2])
                if vein and u>.1: return cl(BG,3) if u<.62 else cl(PE,4)
                q=math.hypot(u,(v-cy)*1.1); i=5.2-3.6*q+.35*((X+y*2)%5==0); return cl(UN,round(i)) if q<.36 else cl(PE,round(i+.6))
            return p
        for s in(-1,1):
            W1,H1,W2,H2=(26,27,18,24) if teen else (48,54,32,44)
            G(f'mu{s}','wings',(s,43,5.4),(0,-s*22,s*(6 if teen else 10))); C(f'mu{s}',f'mu{s}',(s if s>0 else -1-W1,43-H1*.42,5.4),(W1,H1,0),lepi(s,W1,H1,1),.05); G(f'ml{s}','wings',(s,38,6),(0,-s*32,-s*8)); C(f'ml{s}',f'ml{s}',(s if s>0 else -1-W2,38-H2*.86,6),(W2,H2,0),lepi(s,W2,H2,0),.05); flap[f'mu{s}']=(0,s*(20 if teen else 24),0,0); flap[f'ml{s}']=(0,s*(16 if teen else 20),0,-.6)
        FN=(-66,-48) if teen else tuple(range(-80,81,20))
        for i,a in enumerate(FN):   # 화관
            q=ring(10,a,66,.5); G(f'cr{i}','head',q,(12,a,i*17)); big=1.6 if teen and i==0 else 1.25 if abs(a)<5 else 1
            for k,(n_,W_,L_,t_) in enumerate(((6,5,5,12),(5,3,3,40))):
                for j in range(n_): G(f'cr{i}{k}{j}z',f'cr{i}',(q[0],q[1],q[2]-k*.4),(0,0,360/n_*j+k*30)); petal(f'cr{i}{k}{j}',f'cr{i}{k}{j}z',(q[0],q[1]+.4,q[2]-k*.4),(t_,0,0),round(W_*big),[(round(L_*big),0)],(BG if teen or i%2 else UN),SOFT,True,'petal',f'crp{k}{(teen or i%2)*1}{big}',.08,1.4,4.4)
            C(f'cr{i}c',f'cr{i}',(q[0]-1,q[1]-1,q[2]-2),(2,2,2),gem(EY if teen or i%2 else BG),0,share=f'crc{(teen or i%2)*1}')
        for i in range(12): a=30*i+8; petal(f'lau{i}','head',ring(9.6,a,64.6),(-12,a,-34 if a<180 else 34),4,[(8,0)],LF,POINT,True,'leaf','lau',.1,1.6,4.4)
    if god:        # 해무리: 금빛 고리와 햇살. 여섯 쌍의 꽃잎 날개
        def sunp(f,x,y,w,h):
            if f not in('north','south'): return None
            X=x-w/2+.5; Y=y-h/2+.5; q=math.hypot(X,Y); A=math.degrees(math.atan2(X,Y)); a=min(A%30,30-A%30)
            if 17<=q<19.4: return lit(EM[2] if q>18.2 else BG[3])
            if 19.4<=q<19.4+(9 if int((A+195)//30)%2 else 5)*(1-a/(4.4 if q<23 else 3)): return lit(EM[4] if a<1.6 else BG[3])
        G('sunr','head',(0,59,4.4)); C('sunr','sunr',(-29,30,4.4),(58,58,0),sunp); flap['sunr']=(0,0,'spin',0)
        for s in(-1,1):
            for i,(r_,W,L_) in enumerate(((66,12,42),(84,13,42),(101,12,38),(118,11,33),(135,10,28),(151,9,22))):
                n=f'gw{s+1}{i}'; G(n+'z','wings',(s*1.5,43,5.4+i*.45),(0,-s*22,-s*r_)); petal(n,n+'z',(s*1.5,46,5.4+i*.45),(8,0,0),W,[(L_//2,0),(L_//2,-10)],UN if i%2 else PE,ROUND,True,'petal',f'gwf{i}',.1,1.2,4.6); flap[n]=(4,0,0,-i*.5)
        for i in range(12): a=30*i+8; petal(f'lau{i}','head',ring(9.6,a,64.6),(-12,a,-34 if a<180 else 34),4,[(8,0)],BG,POINT,True,'leaf','lau',.1,1,3.4)
        for i in range(9):
            a=-80+20*i; q=ring(10,a,66,.5); G(f'cr{i}','head',q,(12,a,i*17))
            for k,(n_,W_,L_,t_) in enumerate(((6,5,5,12),(5,3,3,40))):
                for j in range(n_): G(f'cr{i}{k}{j}z',f'cr{i}',(q[0],q[1],q[2]-k*.4),(0,0,360/n_*j+k*30)); petal(f'cr{i}{k}{j}',f'cr{i}{k}{j}z',(q[0],q[1]+.4,q[2]-k*.4),(t_,0,0),W_,[(L_,0)],UN if i%2 else PE,SOFT,True,'petal',f'crp{k}{i%2}',.08,1.4,4.4)
            C(f'cr{i}c',f'cr{i}',(q[0]-1,q[1]-1,q[2]-2),(2,2,2),gem(BG),0,share='crc')
    if fire:       # 불타는 꽃잎 날개. 깃마다 끝이 타오른다
        WG=((52,12,34),(72,14,42),(93,14,44),(114,13,38),(136,12,30)) if ash else ((40,12,38),(60,14,50),(80,15,54),(100,14,48),(120,13,38),(141,11,28))
        for s in(-1,1):
            for i,(r_,W,L_) in enumerate(WG):
                n=f'fw{s+1}{i}'; G(n+'z','wings',(s*1.5,43,5.4+i*.45),(0,-s*24,-s*r_)); petal(n,n+'z',(s*1.5,46,5.4+i*.45),(8,0,0),W,[(L_//2,0),(L_//2,(-14,26,-30,34,-20)[i] if sear else -14)],PE,FLM if blz else ROUND,True,'petal',f'fwf{i}',.1,.6,4.8); flap[n]=(5,0,0,-i*.5)
                q=.55*L_; petal(n+'t',n,(s*1.5,46+L_*.18,5.1+i*.45),(4,0,0),5,[(int(q),0)],BG,FLM,True,'petal',f'fwt{i}',.06,0,2) if blz else None
        for i in range(11 if blz else 7):   # 머리 위에서 타오르는 불꽃 관
            nn=11 if blz else 7; a=(-90+180/(nn-1)*i); q=ring(9.4,a,65,.5); L_=(9,13,10,16,13,20,13,16,10,13,9)[i] if blz else (6,9,8,12,8,9,6)[i]; petal(f'fc{i}','head',q,(-10,a,0),6 if blz else 5,[(L_//2,0),(L_-L_//2,10)],PE,POINT if sear else FLM,True,'petal',f'fc{L_}',.08,.2,4); flap[f'fc{i}']=(7,0,5,i*1.7)
    for s in(-1,1):
        if look: break
        for i,(r,W,a,b) in enumerate(((112,13,17,17),(136,13,18,18),(160,11,16,16)) if spirit else ((38,14,13,13),(76,14,12,12),(116,11,9,9))):
            n=f'wing{"r" if s>0 else "l"}{i}'; G(n+'z','wings',(0,41,5+i*.5),(0,0,-s*r)); petal(n,n+'z',(0,43,5+i*.5),(20,0,0),W,[(a,0),(b,-9)],LF if spirit else PE,ROUND,True,'leaf' if spirit else 'petal',f'wing{i}',.1,.8,4)
    # 치마 뒤에서 솟은 덩굴 네 줄기
    VN=[(-7,150),(7,-150),(-9,110),(9,-110)]
    for i,(x,a) in enumerate(() if gr else VN):
        par='fig'; at=(-x*.9,3,6 if i<2 else 3); bend=[(-62,),(34,),(30,),(26,),(-40,)]
        for j in range(5):
            n=f'vine{i}'+(f'_{j+1}' if j else ''); y=at[1]+j*8; G(n,par,(at[0],y,at[2]),(-66,a,0) if j==0 else (bend[j][0],0,0)); w=2 if j<4 else 1
            C(n,n,(at[0]-w/2,y-.4,at[2]-w/2),(w,9,w),lambda f,X,Y,W_,H: cl(LF,round(1.4+(X%2)*.9+(Y%4==0)*.9)),.15 if j<2 else 0,share=f'vn{w}'); par=n
            if j in(1,2,3): petal(n+'l',n,(at[0],y+4,at[2]),(-60,90 if j%2 else -90,0),4,[(6,0)],LF,POINT,True,'leaf','vl',.08)
        for k in range(4): petal(f'vine{i}b{k}',par,(at[0],at[1]+40,at[2]),(-24,90*k,0),4,[(5,0)],BG,ROUND,True,'petal','vb',.1,.6,3.8)
    # ------------------------------------------------ 위장: 땅에 핀 거대한 꽃
    G('bloom','root',(0,0,0))
    for i in range(7): a=360/7*i; petal(f'bl{i}','bloom',ring(7,a,1),(-70,a,0),16,[(16,0),(16,-8)],LF,POINT,True,'leaf','bl',.1)
    for i in range(8): a=45*i; petal(f'bo{i}','bloom',ring(6,a,2),(-52,a,0),22,[(17,0),(16,14),(12,-22)],PE,ROUND,True,'petal','bo',.1,.6,4.8)
    for i in range(6): a=60*i+20; petal(f'bi{i}','bloom',ring(5,a,2),(-24,a,0),20,[(15,0),(14,28),(11,30)],PE,ROUND,True,'petal','bi',.1,0,3.8)
    G('bud','root',(0,0,0))
    for i in range(5): a=72*i+36; petal(f'bud{i}','bud',ring(11,a,0),(-34,a,0),32,[(26,0),(26,32),(22,24),(22,36)],PE,lambda t:min(1,.62+.5*smooth(0,.35,t))*math.sqrt(max(0,1-max(0,(t-.55)/.45)**2)),True,'petal','bud',.12+.03*i,.4,3.9)
    # 채찍: 오른팔에서 뻗는 덩굴
    par='right_fore'
    for j in range(9):
        n=f'whip{j}'; y=22-j*9; x=9.2; G(n,par,(x,y,0),(0,0,0)); w=2 if j<8 else 1; C(n,n,(x-w/2,y-9.4,-w/2),(w,10,w),lambda f,X,Y,W_,H: cl(LF,round(1.6+(X%2)*.9+(Y%4==0)*.9)),.35-j*.03,share=f'wh{w}'); par=n
        if j%2: petal(n+'l',n,(x,y-4,0),(-60,90 if j%4==1 else -90,0),4,[(6,0)],LF,POINT,True,'leaf','vl',.08)
    # 키가 크고 늘씬하게: 허리 위를 8칸 올린다 (다리와 치마는 그만큼 길게 그렸다)
    up={'body'}
    for g in m.groups:
        if g['parent'] in up: up.add(g['name'])
    for g in m.groups:
        if g['name'] in up: x,y,z=g['pivot']; g['pivot']=(x,y+8,z)
    for q in m.cubes:
        if q['group'] in up: x,y,z=q['org']; q['org']=(x,y+8,z)
    # ------------------------------------------------ 움직임
    sn=math.sin; TAU=2*math.pi
    def wave(L,fn,n=8): return [[round(q*L/n,3)]+[round(v,2) for v in fn(TAU*q/n)] for q in range(n+1)]
    def soft(L,a=1,back=0,k=1):
        """머리카락, 치마, 날개, 덩굴의 흔들림. back은 뒤로 날리는 정도"""
        t={}
        for i in range(5):
            for j,s in enumerate(('','_2','_3')): t[f'hair{i}{s}']={R:wave(L,lambda u:(-back*(1-.2*j)+a*(1.4+j)*sn(k*u-j*.9+i*.4),0,a*(1.2+j*1.3)*sn(k*u-j*.8+i*.5)))}
        for s,o in(('r',0),('l',1.2)):
            for j in(0,1): t['lock_'+s+('_2' if j else '')]={R:wave(L,lambda u:(a*2*sn(k*u+o-j)-back*.3,0,a*(1.5+j)*sn(k*u+o-j*.9)))}
        for p,q,w in(('sk',8,1.6),('ov',8,2.2),('se',8,1.5)):
            for i in range(q):
                t[f'{p}{i}']={R:wave(L,lambda u:(a*w*sn(k*u-i*.8),0,0))}
                if p!='se': t[f'{p}{i}_2']={R:wave(L,lambda u:(a*w*1.8*sn(k*u-i*.8-.9),0,0))}
        for s in'rl':
            for i in range(3): t[f'wing{s}{i}']={R:wave(L,lambda u:(a*(3+i)*sn(k*u-i*.6)+back*.5,0,0))}; t[f'wing{s}{i}_2']={R:wave(L,lambda u:(a*4*sn(k*u-i*.6-1),0,0))}
        for i in range(4):
            for j in range(5): t[f'vine{i}'+(f'_{j+1}' if j else '')]={R:wave(L,lambda u:(a*(2+j)*sn(k*u+i*1.6-j*.8),0,a*(2+j*1.5)*sn(k*u+i-j*.7+1)))}
        return t
    off=lambda L:{S:keys((0,.01,.01,.01),(L,.01,.01,.01))}; on=lambda L:{S:keys((0,1,1,1),(L,1,1,1))}
    def anim(name,L,tr,bloom=None,lids=None,bud=None):
        names={g['name'] for g in m.groups}; tr={**tr}
        if spirit:
            amp=14 if name=='walk' else 4
            for i in range(8):
                for j in range(5): tr[f'root{i}'+(f'_{j+1}' if j else '')]={R:wave(L,lambda u:(amp*(.35+.2*j)*math.sin(u-j*.8+i*2.4),0,amp*(.3+.25*j)*math.sin(u-j*.9+i*1.7)))}
            tr['orbit']={R:[[round(q*L/8,3),0,q*45,0] for q in range(9)]}
            for k,n in(((0,13),(1,12),(2,11)) if look else ((0,9),(1,8))):
                for i in range(n): tr[f'halo{k}_{i}']={R:wave(L,lambda u:(2.4*math.sin(u-i*.7+k),0,0))}; tr[f'halo{k}_{i}_2']={R:wave(L,lambda u:(4*math.sin(u-i*.7+k-1),0,0))}
            for q in(0,2):
                for j in range(3): tr[f'ant{q}_{j}']={R:wave(L,lambda u:(4*math.sin(u-j*.7+q),0,3*math.sin(u-j*.6)))}
        for b,(rx,ry,rz,ph) in flap.items():
            f=round(L/2.4) or 1
            if gr and b[:2] in('mu','ml'): f=round(L/(.55 if name=='fly' else 1))
            tr[b]={R:[[0,0,0,0],[L,0,0,30]]} if rz=='spin' else {R:wave(L,lambda u:(rx*math.sin(u+ph),ry*math.sin(f*u+ph),rz*math.sin(u)),16 if f<3 else f*8)}
        if look:
            for i in range(10): tr[f'hem{i}']={R:wave(L,lambda u:(1.6*math.sin(u-i*.7),0,0))}
            for i in range(3): tr[f'train{i}']={R:wave(L,lambda u:(math.sin(u+i),0,0))}
        tr={b:t for b,t in tr.items() if b in names}
        m.anim[name]=dict(length=L,tracks={**tr,'bloom':bloom or off(L),'lids':lids or off(L),'bud':bud or off(L),'whip0':tr.get('whip0') or off(L)})
    blink=lambda L,*ts:{S:[[0,.01,.01,.01]]+[k for t in ts for k in([t-.07,1,.01,1],[t,1,1,1],[t+.06,1,1,1],[t+.13,1,.01,1],[t+.14,.01,.01,.01])]+[[L,.01,.01,.01]]}
    L=4
    anim('idle',L,{**soft(L),'body':{R:wave(L,lambda u:(1*sn(u),0,1.2*sn(u))),P:wave(L,lambda u:(0,.35*sn(2*u),0))},'head':{R:wave(L,lambda u:(1.5*sn(u+1)-1,5*sn(u),3+2*sn(u+.6)))},
      'right_arm':{R:wave(L,lambda u:(10+3*sn(u),0,7+2*sn(u+.5)))},'right_fore':{R:wave(L,lambda u:(42+4*sn(u-.6),0,-10))},'left_arm':{R:wave(L,lambda u:(3*sn(u+2),0,-6-2*sn(u+1)))},'left_fore':{R:wave(L,lambda u:(8+4*sn(u+1.2),0,0))}},lids=blink(L,1.3,3.3))
    L=1.4
    anim('walk',L,{**soft(L,1.2,8),'body':{R:wave(L,lambda u:(-3,3*sn(u),1.6*sn(u))),P:wave(L,lambda u:(0,.6*sn(2*u+1.5),0))},'head':{R:wave(L,lambda u:(2,-3*sn(u),1.5*sn(u+1)))},'right_leg':{R:wave(L,lambda u:(20*sn(u),0,0))},'left_leg':{R:wave(L,lambda u:(-20*sn(u),0,0))},
      'right_arm':{R:wave(L,lambda u:(-18*sn(u),0,5))},'left_arm':{R:wave(L,lambda u:(18*sn(u),0,-5))},'right_fore':{R:wave(L,lambda u:(12-8*sn(u-.5),0,0))},'left_fore':{R:wave(L,lambda u:(12+8*sn(u-.5),0,0))}})
    def pose(L,times,poses,base=None):
        """times 순간마다 poses[뼈]=[각도...]"""
        t=base or {}
        for b,vs in poses.items(): t[b]={R:[[q,*v] for q,v in zip(times,vs)]}
        return t
    Z=(0,0,0); T=(0,.55,1,3.7,4.4)
    # 솟아올리기: 두 팔을 아래에서 하늘로 들어 올린다
    rs=pose(4.4,T,dict(right_arm=[Z,(14,0,14),(158,0,-24),(164,0,-28),Z],left_arm=[Z,(14,0,-14),(158,0,24),(164,0,28),Z],right_fore=[Z,(30,0,0),(4,0,0),(6,0,0),Z],left_fore=[Z,(30,0,0),(4,0,0),(6,0,0),Z],body=[Z,(-14,0,0),(8,0,0),(9,0,0),Z],head=[Z,(-14,0,0),(16,0,0),(17,0,0),Z]),soft(4.4,1.6))
    for i in range(4):
        rs[f'vine{i}']={R:keys((0,0,0,0),(.55,-14,0,0),(1,46,0,0),(3.7,48,0,0),(4.4,0,0,0))}; rs[f'vine{i}_5']={R:keys((0,0,0,0),(1,30,0,0),(3.7,30,0,0),(4.4,0,0,0))}
    for s in'rl':
        for i in range(3): rs[f'wing{s}{i}']={R:keys((0,0,0,0),(.55,24,0,0),(1,-14,0,0),(3.7,-10,0,0),(4.4,0,0,0))}
    rs['fig']={P:keys((0,0,0,0),(.55,0,0,0),(1,0,5,0),(3.7,0,6,0),(4.4,0,0,0))}; anim('raise',4.4,rs)
    # 흩뿌리기: 한 팔을 가슴 앞에서 바깥으로 크게 휘두르며 돈다
    T=(0,.45,.8,1.3,1.8)
    sw=pose(1.8,T,dict(right_arm=[Z,(74,-34,-10),(70,40,34),(60,46,38),Z],right_fore=[Z,(58,0,-20),(2,0,0),(6,0,0),Z],left_arm=[Z,(-20,0,-14),(-30,0,-34),(-24,0,-30),Z],body=[Z,(0,34,0),(-6,-30,0),(-4,-24,0),Z],head=[Z,(0,-22,0),(2,18,0),(2,14,0),Z]),soft(1.8,1.8))
    anim('throw',1.8,sw)
    # 재 불기: 손바닥을 입 앞에 받치고, 숨을 들이쉰 뒤 길게 분다
    T=(0,.7,1.2,1.55,2.7,3.4); UP=(58,0,-6); FO=(66,0,-34)
    anim('blow',3.4,pose(3.4,T,dict(right_arm=[Z,UP,(62,0,-6),(56,0,-6),(56,0,-6),Z],right_fore=[Z,FO,(70,0,-34),FO,FO,Z],left_arm=[Z,(-14,0,-22),(-20,0,-30),(-26,0,-40),(-26,0,-40),Z],body=[Z,(2,0,0),(9,0,0),(-9,0,0),(-10,0,0),Z],head=[Z,(-8,0,0),(12,0,0),(-12,0,0),(-10,0,0),Z]),soft(3.4,1.8)))
    # 다가가기: 두 팔을 벌리고 미끄러지듯 온다
    anim('reach',2,{**soft(2,1.4),'right_arm':{R:wave(2,lambda u:(58+3*sn(u),0,44))},'left_arm':{R:wave(2,lambda u:(58+3*sn(u+1),0,-44))},'right_fore':{R:wave(2,lambda u:(16+5*sn(u-.7),0,0))},'left_fore':{R:wave(2,lambda u:(16+5*sn(u+.3),0,0))},'body':{R:wave(2,lambda u:(-6,2*sn(u),0))},'head':{R:wave(2,lambda u:(-7,0,3*sn(u)))}})
    if gr:
        # 기뻐하기: 두 팔을 올리고 한 바퀴 돈다. 날기: 몸을 앞으로 기울이고 꽃잎 꼬리를 뒤로 흘린다
        T=(0,.45,1,1.8,2.4); q=soft(2.4,2.2); q=pose(2.4,T,dict(right_arm=[Z,(20,0,20),(150,0,-18),(150,0,-26),Z],left_arm=[Z,(20,0,-20),(150,0,18),(150,0,26),Z],right_fore=[Z,(34,0,0),(10,0,0),(14,0,0),Z],left_fore=[Z,(34,0,0),(10,0,0),(14,0,0),Z],head=[Z,(-8,0,0),(10,0,6),(10,0,-6),Z]),q); q['fig']={R:keys((0,0,0,0),(.45,0,-20,0),(1.7,0,380,0),(2,0,360,0),(2.4,0,360,0)),P:keys((0,0,0,0),(.45,0,-2,0),(1.05,0,11,0),(1.75,0,4,0),(2.1,0,0,0),(2.4,0,0,0))}; anim('cheer',2.4,q,lids={S:keys((0,.01,.01,.01),(.6,.01,.01,.01),(.66,1,1,1),(1.8,1,1,1),(1.86,.01,.01,.01),(2.4,.01,.01,.01))})
        L=2.2; q=soft(L,2,16); q.update({'fig':{R:wave(L,lambda u:(-34+2*sn(u),0,4*sn(u))),P:wave(L,lambda u:(0,2.5*sn(2*u),0))},'head':{R:wave(L,lambda u:(26,2*sn(u),0))},'right_arm':{R:wave(L,lambda u:(-30+4*sn(u),0,26+4*sn(u)))},'left_arm':{R:wave(L,lambda u:(-30+4*sn(u+1),0,-26-4*sn(u+1)))},'right_fore':{R:wave(L,lambda u:(8,0,0))},'left_fore':{R:wave(L,lambda u:(8,0,0))}}); anim('fly',L,q)
    # 꽃인 척하기, 피어나기, 꽃으로 돌아가기
    sleep=dict(right_arm=(52,0,-6),left_arm=(52,0,6),right_fore=(74,0,-24),left_fore=(74,0,24),head=(-20,0,0),body=(-6,0,0))
    L=4; br={}
    for i in range(8): br[f'bo{i}']={R:wave(L,lambda u:(2.4*sn(u-i*.5),0,0))}; br[f'bo{i}_3']={R:wave(L,lambda u:(4*sn(u-i*.5-1),0,0))}
    for i in range(6): br[f'bi{i}']={R:wave(L,lambda u:(1.2*sn(u),0,0))}
    for i in range(7): br[f'bl{i}']={R:wave(L,lambda u:(2*sn(u+i),0,0))}
    small={S:keys((0,.3,.3,.3),(L,.3,.3,.3))}
    anim('disguise',L,{**br,'fig':small,**{b:{R:keys((0,*v),(L,*v))} for b,v in sleep.items()}},on(L),on(L))
    def opening(L,rev):
        k=lambda *ks: keys(*ks) if not rev else [[round(L-q[0],3),*q[1:]] for q in reversed(ks)]
        t=soft(L,1.3)
        for i in range(6): t[f'bi{i}']={R:k((0,0,0,0),(.5,8,0,0),(1.1,-52,0,0),(2.5,-58,0,0),(L,-58,0,0))}; t[f'bi{i}_2']={R:k((0,0,0,0),(1.1,-30,0,0),(L,-30,0,0))}; t[f'bi{i}_3']={R:k((0,0,0,0),(1.2,-26,0,0),(L,-26,0,0))}
        for i in range(8): t[f'bo{i}']={R:k((0,0,0,0),(.5,8,0,0),(1.1,-28,0,0),(L,-32,0,0))}
        t['fig']={S:k((0,.3,.3,.3),(.6,.3,.3,.3),(1.6,1,1,1),(L,1,1,1)),R:k((0,0,-200,0),(.6,0,-200,0),(1.8,0,0,0),(L,0,0,0)),P:k((0,0,0,0),(.6,0,0,0),(1.5,0,9,0),(2.4,0,0,0),(L,0,0,0))}
        W=dict(right_arm=(80,62,0),left_arm=(80,-62,0),right_fore=(6,0,0),left_fore=(6,0,0),head=(12,0,0),body=(5,0,0))
        for b,v in sleep.items(): t[b]={R:k((0,*v),(1,*v),(1.8,*W[b]),(2.5,*W[b]),(L,0,0,0))}
        anim('hide' if rev else 'bloom',L,t,{S:k((0,1,1,1),(2.5,1,1,1),(L-.1,.01,.01,.01),(L,.01,.01,.01))},{S:k((0,1,1,1),(1.7,1,1,1),(1.85,1,.01,1),(1.9,.01,.01,.01),(L,.01,.01,.01))})
    # 꽃봉오리 방어: 큰 꽃잎 다섯 장이 솟아 온몸을 감싼 뒤 확 피면서 밀쳐 낸다
    hug=dict(right_arm=(58,0,-8),left_arm=(58,0,8),right_fore=(70,0,-24),left_fore=(70,0,24),head=(-12,0,0))
    def fold(g,T,v): g['wings']=g['halo']=g['roots']={S:[[q,x,x,x] for q,x in zip(T,v)]}
    L=4.4; g=soft(L,1.1); T=(0,.35,.9,3,3.25,3.9,L); OPEN=(-44,-20,-16,-10)
    for i in range(5):
        for j,op in enumerate(OPEN):
            hold=[[q,2.2*sn(q*7+i) if j==0 else 0,0,0] for q in(1.2,1.6,2,2.4,2.7)]
            g[f'bud{i}'+(f'_{j+1}' if j else '')]={R:[[0,op,0,0],[.35,op,0,0],[.9,0,0,0]]+hold+[[2.95,8 if j==0 else 3,0,0],[3.2,op*1.2,0,0],[L,op*1.2,0,0]]}
    pose(L,T,{**{b:[Z,Z,v,v,(84,58 if b=='right_arm' else -58,0) if 'arm' in b else (6,0,0),(40,30 if b=='right_arm' else -30,0) if 'arm' in b else Z,Z] for b,v in hug.items()}},g); fold(g,T,(1,.8,.5,.5,1.15,1,1))
    duck=lambda *ks:{S:[[q,v,v,v] for q,v in ks]}; g['fig']=duck((0,1),(.8,.86),(2.95,.86),(3.25,1),(L,1))
    BUD=lambda ks:{S:[[q,v,v,v] for q,v in ks]}
    anim('guard',L,g,bud=BUD(((0,.01),(.15,.5),(.7,1),(3,1),(3.2,1.12),(3.6,1.05),(3.95,.01),(L,.01))))
    # 꽃봉오리가 뜯겼을 때: 다섯 장이 차례로 떨어지고 비틀거린다
    L=6.4; g=soft(L,1,0,2)
    for i in range(5):
        t0=.7+.5*i; g[f'bud{i}']={R:keys((0,0,0,0),(t0-.12,0,0,0),(t0-.05,5,0,4),(t0,-4,0,-4),(t0+.12,-30,0,8),(t0+.6,-62,0,20),(L,-62,0,20)),S:keys((0,1,1,1),(t0+.35,1,1,1),(t0+.7,.01,.01,.01),(L,.01,.01,.01))}
    T=(0,2.7,3.1,3.6,4.2,4.8,5.6,L); h=hug
    pose(L,T,dict(right_arm=[h['right_arm']]*2+[(40,0,40),(-10,0,24),(-4,0,14),(-14,0,26),(0,0,10),Z],left_arm=[h['left_arm']]*2+[(60,0,-50),(-16,0,-20),(-6,0,-30),(-12,0,-16),(0,0,-8),Z],right_fore=[h['right_fore']]*2+[(10,0,0),(4,0,0),(8,0,0),(4,0,0),(4,0,0),Z],left_fore=[h['left_fore']]*2+[(10,0,0),(4,0,0),(8,0,0),(4,0,0),(4,0,0),Z],
      head=[h['head']]*2+[(18,0,0),(-26,8,12),(-26,-8,-12),(-26,8,10),(-14,0,0),Z],body=[Z,Z,(12,0,0),(-16,0,7),(-16,0,-7),(-15,0,6),(-8,0,0),Z]),g); fold(g,T,(.5,.5,.9,.8,.8,.8,1,1))
    g['fig']=duck((0,.86),(2.6,.86),(3.1,1),(L,1)); anim('guard_break',L,g,bud=on(L),lids={S:keys((0,.01,.01,.01),(3.1,.01,.01,.01),(3.2,1,.45,1),(5.4,1,.45,1),(5.6,.01,.01,.01),(L,.01,.01,.01))})
    # 덩굴 채찍: 팔을 뒤로 젖혔다가 앞을 가로로 크게 휩쓴다
    L=1.9; T=(0,.5,.6,.72,.85,1,1.35,L); g=soft(L,1.5)
    pose(L,T,dict(right_arm=[Z,(80,70,0),(84,60,0),(86,20,0),(86,-20,0),(84,-52,0),(60,-50,0),Z],right_fore=[Z,(34,0,0),(20,0,0),(4,0,0),(2,0,0),(4,0,0),(20,0,0),Z],left_arm=[Z,(-14,0,-26),(-14,0,-26),(-24,0,-34),(-30,0,-36),(-30,0,-34),(-14,0,-16),Z],body=[Z,(0,-34,0),(0,-24,0),(-6,0,0),(-8,24,0),(-8,38,0),(-4,24,0),Z],head=[Z,(0,28,0),(0,20,0),(4,0,0),(4,-18,0),(4,-28,0),(2,-14,0),Z]),g)
    for j in range(9):
        lag=(24,17,12,0,-9,-15,-11,0); g[f'whip{j}']={R:[[q,(16 if k<2 else -1 if 2<k<6 else -9),0,v*(1 if j else .5)] for k,(q,v) in enumerate(zip(T,lag))]}
    g['whip0'][S]=keys((0,.01,.01,.01),(.25,.01,.01,.01),(.6,1,.6,1),(.72,1,1,1),(1.15,1,1,1),(1.5,.01,.01,.01),(L,.01,.01,.01)); anim('whip',L,g)
    # 꽃잎 회전: 치마가 활짝 펼쳐지며 두 바퀴 돈다
    L=2; T=(0,.4,.7,1.4,1.7,L); g=soft(L,1)
    for p,v in(('sk',15),('ov',42),('se',18)):
        for i in range(8): g[f'{p}{i}']={R:[[q,x*v,0,0] for q,x in zip(T,(0,-.15,1,1,.25,0))]}
    for i in range(5):
        for j,q_ in enumerate(('','_2','_3')): g[f'hair{i}{q_}']={R:[[q,-x*(26-6*j),0,-x*8] for q,x in zip(T,(0,0,1,1,.3,0))]}
    pose(L,T,dict(right_arm=[Z,(30,0,-20),(10,0,72),(10,0,76),(6,0,30),Z],left_arm=[Z,(30,0,20),(10,0,-72),(10,0,-76),(6,0,-30),Z],right_fore=[Z,(60,0,-20),(6,0,0),(6,0,0),(10,0,0),Z],left_fore=[Z,(60,0,20),(6,0,0),(6,0,0),(10,0,0),Z],head=[Z,(-12,0,0),(6,0,0),(6,0,0),Z,Z]),g)
    g['fig']={R:keys((0,0,0,0),(.4,0,-30,0),(1.6,0,720,0),(L,0,720,0)),P:keys((0,0,0,0),(.4,0,-1,0),(.75,0,5,0),(1.35,0,5,0),(1.6,0,0,0),(L,0,0,0))}; anim('spin',L,g)
    # 뿌리 딛기: 한 발을 들었다가 구른다
    L=3; T=(0,.5,.62,.75,2.3,L); g=soft(L,1.4)
    pose(L,T,dict(right_leg=[Z,(40,0,0),(10,0,0),(6,0,0),(4,0,0),Z],left_leg=[Z,(-6,0,0),(-6,0,0),(-6,0,0),(-3,0,0),Z],body=[Z,(8,0,-5),(-14,0,0),(-16,0,0),(-8,0,0),Z],head=[Z,(4,0,3),(-12,0,0),(-14,0,0),(-6,0,0),Z],right_arm=[Z,(20,0,50),(-10,0,30),(-6,0,26),(0,0,10),Z],left_arm=[Z,(20,0,-50),(-10,0,-30),(-6,0,-26),(0,0,-10),Z]),g)
    for i in range(8):
        a=22.5+45*i; f=max(0,math.cos(math.radians(a))); g[f'sk{i}']={R:keys((0,0,0,0),(.5,24*f,0,0),(.64,12,0,0),(.9,6,0,0),(L,0,0,0))}; a=45*i; f=max(0,math.cos(math.radians(a))); g[f'ov{i}']={R:keys((0,0,0,0),(.5,22*f,0,0),(.64,16,0,0),(.9,6,0,0),(L,0,0,0))}
    g['fig']={P:keys((0,0,0,0),(.5,0,3,0),(.62,0,-.5,0),(.8,0,0,0),(L,0,0,0))}; anim('stomp',L,g)
    if dead or fire:   # 식물의 생명력을 빨아들이기: 몸을 젖히고 두 팔을 넓게 벌려 끌어당긴다
        L=3; g=soft(L,2.2,0,2)
        g.update({'body':{R:wave(L,lambda u:(14+3*sn(2*u),0,0))},'head':{R:wave(L,lambda u:(20+3*sn(2*u+1),4*sn(u),0))},'right_arm':{R:wave(L,lambda u:(64+6*sn(2*u),0,58+4*sn(u)))},'left_arm':{R:wave(L,lambda u:(64+6*sn(2*u),0,-58-4*sn(u)))},'right_fore':{R:wave(L,lambda u:(30+8*sn(2*u),0,0))},'left_fore':{R:wave(L,lambda u:(30+8*sn(2*u),0,0))},'fig':{P:wave(L,lambda u:(0,5+1.4*sn(2*u),0))}}); anim('drain',L,g)
    opening(3.4,False); opening(3.4,True)
    if gr:
        for k in list(m.anim):
            if k not in('idle','walk','cheer','fly','throw','raise'): del m.anim[k]
            else: v=1.24 if teen else 1.08; m.anim[k]['tracks'].setdefault('head',{})[S]=keys((0,v,v,v),(m.anim[k]['length'],v,v,v))
    m.save(OUT)
    return m
if __name__=='__main__':
    if 'grown' in sys.argv: [build(k,True) for k in('teen','teenfire','adult','adultfire')]; sys.exit()
    if 'sear' in sys.argv: build('sear',True); sys.exit()
    build('ash',True); build('blaze',True); build('sear',True)
    if 'awake' in sys.argv: sys.exit()
    build('withered',True); build('night',True); build('goddess',True)
    for name,spirit in(('chloris',False),('chloris2',True)):
        for s in('autumn','summer','spring'):
            m=build(s,spirit); m.tex.save(f'{OUT}/{name}_{s}.png'); m.glow.save(f'{OUT}/{name}_{s}_glow.png')
            if s!='spring': write_bbmodel(f'{OUT}/{name}_{s}.bbmodel',f'{name}_{s}',m.groups,m.cubes,m.anim,m.tex)
        for f in(f'{name}.png',f'{name}_glow.png'): os.remove(f'{OUT}/{f}')
