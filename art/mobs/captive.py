"""보스에게 잡힌 떠돌이 상인과 클로리스의 꽃봉오리. 실행: python3 captive.py <결과 폴더>
한 모델 안에 겉모습 조각(두건, 하얀 두건, 머리 꽃, 덩굴, 표정)이 다 들어 있고, 뼈를 켜고 꺼서 상황마다 모습을 바꾼다. 픽셀은 두 배 촘촘하다 (게임에서는 0.5배)."""
from statues import *
import statues
VS=ramp('7c4c3c a06a54 c48c70 dca888 ecc4a4'); NAVY=ramp('141a3c 1f2a5c 2c3c80 3c52a4 5470c4 7c98dc'); GOLD_=ramp('6a3c0c a86c1c dca034 f8cc58 fff0a0'); PLUM=ramp('4a1430 7c2448 b03c60 dc6480')
WHT=ramp('8c86a4 b8b0c4 dcd4dc f4eeec fffcf6 ffffff'); LEAF=ramp('1c4024 2c6030 448840 68b050 98d468'); PINK=ramp('7c1848 b8306c e0588c f488b0 fcb8d0 ffe4ee'); PACK=ramp('2c1a14 4c2e20 704630 94623c b88450 d8a870'); BLANK=ramp('6c2424 a03834 cc5844 e88c60'); EM=ramp('0c5c34 14944c 2cd070 8cf8ac e4ffec')
K=rgb('#2a1a1c'); W_=rgb('#fbf8f0'); GR=rgb('#3c9c5c'); BR=ramp('38221a 543426')
FACE=dict(
 ok=  {9:'...bbb....bbb...',10:'..bbbb....bbbb..',11:'...wgk....kgw...',12:'...wgk....kgw...',17:'...m........m...',18:'....mm....mm....'},
 fear={7:'....bb....bb....',8:'..bbb......bbb..',10:'..wwww....wwww..',11:'..wgkw....wkgw..',12:'..wgkw....wkgw..',13:'..wwww....wwww..',16:'...mmm....mmm...',17:'...mMM....MMm...',18:'....mm....mm....'},
 doll={8:'..bb........bb..',10:'...PPP....PPP...',11:'..PpwPP..PPwpP..',12:'..PpPPP..PPPpP..',13:'...PPP....PPP...',14:'.rrr........rrr.',15:'.rrr........rrr.',16:'..m..........m..',17:'...m.m....m.m...',18:'....mmm..mmm....'},
 pray={9:'...bbb....bbb...',10:'..b..........b..',12:'..kk.k....k.kk..',13:'...kkk....kkk...',14:'...Y........Y...',15:'...Y........Y...',16:'...y........y...',18:'.....mm..mm.....'},
 sleep={9:'...bbb....bbb...',12:'..kk.k....k.kk..',13:'...kkk....kkk...',18:'.....mm..mm.....'},
 joy= {8:'...bbb....bbb...',9:'..b..........b..',11:'...kkk....kkk...',12:'..k...k..k...k..',14:'.rr..........rr.',16:'..mmmm....mmmm..',17:'...mWW....WWm...',18:'....mmm..mmm....'})
FP=dict(b=BR[0],w=W_,g=GR,k=K,m=rgb('#6c3430'),M=rgb('#3c1418'),P=lit(rgb('#ff4c98')),p=lit(rgb('#ffa8cc')),r=rgb('#f08c98'),Y=lit(rgb('#ffe48c')),y=lit(rgb('#fff8d8')),W=W_)
TRIM=GOLD_
def villager():
    """마을 주민: 떠돌이 상인과 같은 뼈대와 동작을 쓰고, 두건과 등짐 대신 갈색 옷과 밀짚모자를 입는다"""
    global NAVY,PLUM,TRIM
    keep=NAVY,PLUM,TRIM; NAVY=ramp('4a3020 65462e 80603e 987650 b09064 ccae84'); PLUM=ramp('3a4a26 56703a 74924e 98b46c'); TRIM=ramp('3c2414 5c3c22 85603a b08a58 d8b884')
    trader('captive_villager',True); NAVY,PLUM,TRIM=keep
def trader(name='captive_trader',plain=False):
    m=Model(name,256,256,seed=77); G=m.G; C=m.C; sk=skinp(m,VS)
    robe=m.cloth(NAVY,2.7,seed=3); 
    G('root',None,(0,0,0)); G('body','root',(0,24,0)); G('head','body',(0,48,0))
    def headp(f,x,y,w,h):
        if f=='north' and y>15 and (x<2 or x>w-3): return cl(VS,2)
        return sk(f,x,y,w,h)
    C('head','head',(-8,48,-8),(16,20,16),headp); C('nose','head',(-2,46,-12),(4,8,4),lambda f,x,y,w,h:cl(VS,2.6+SH[f]*.5-(y==h-1)*.8+(f=='north' and x in(1,2) and y<5)*.8))
    for n,rows in FACE.items():
        g='face_'+n; G(g,'head',(0,58,-8)); C(g,g,(-8,48,-8.15),(16,20,0),(lambda rows:lambda f,x,y,w,h:FP.get(rows.get(y,'.'*16)[x]) if f=='north' else None)(rows))
    # --- 떠돌이 상인의 남색 두건: 금테, 이마에 에메랄드
    G('hood','head',(0,58,0))
    def hoodp(f,x,y,w,h):
        e=OFF[f]
        if f=='north':
            if y<5: return cl(GOLD_,2.4+(x%3==0)*.9) if y==4 else cl(NAVY,3.4-(y<1)*-.8)
            if x<2 or x>w-3: return cl(GOLD_,2.2+(y%3==0)) if x in(1,w-2) else cl(NAVY,2.8)
            return None
        if f=='down': return None
        if y>h-3 and f!='up': return cl(GOLD_,2.2+((x+e)%4==0)*1.2) if y==h-2 else cl(NAVY,1.4)
        return cl(NAVY,2.7+FOLD[(x+e*4)%12]*.8+(f=='up')*.8+m.n(.1)*.4)
    C('hood','hood',(-8,48,-8),(16,20,16),hoodp,1); C('hood_gem','hood',(-2,63,-10.2),(4,4,2),lambda f,x,y,w,h:cl(GOLD_,2.6) if (x in(0,w-1) and y in(0,h-1)) else cl(EM,2+(x+y<3)*1.3))
    G('hood_tail','hood',(0,66,8),(-24,0,0)); tail=m.cloth(NAVY,2.5,trim=GOLD_,seed=6); C('hood_tail','hood_tail',(-5,54,7),(10,13,5),lambda f,x,y,w,h:cl(NAVY,1.9+(x%3==0)*.4) if f=='down' else tail(f,x,y,w,h),.2)
    # --- 여명 교단의 하얀 두건: 끝이 뾰족하고, 이마에 해
    G('cowl','head',(0,58,0)); sun={(7,2),(8,2),(4,4),(11,4),(7,4),(8,4),(6,5),(7,5),(8,5),(9,5),(3,5),(12,5),(5,6),(6,6),(7,6),(8,6),(9,6),(10,6)}
    def cowlp(f,x,y,w,h):
        if f=='down': return None
        if f=='north':
            if y>7 and 2<=x<w-2: return None
            if (x,y) in sun: return lit(GOLD_[3])
            if y==7 or (x in(1,w-2) and y>7): return cl(GOLD_,2.6+((x+y)%3==0))
            return cl(WHT,3.4-(y>7)*.6)
        if y==h-2 and f!='up': return cl(GOLD_,2.4+(x%4==0))
        return cl(WHT,3+FOLD[(x+OFF[f]*4)%12]*.8+(f=='up')*.6)
    C('cowl','cowl',(-8,48,-8),(16,20,16),cowlp,1.4)
    for j,(w,h,d,y,z,a) in enumerate(((13,5,14,68.4,0,18),(7,6,8,72,0,40))): G('cowl_tip%d'%j,'cowl' if j==0 else 'cowl_tip%d'%(j-1),(0,y,0),(a*.6,0,0)); C('cowl_tip%d'%j,'cowl_tip%d'%j,(-w/2,y,-d/2+2.5),(w,h,d),lambda f,x,y,w,h:cl(WHT,3.8+FOLD[(x+OFF[f]*3)%12]*.5+(f=='up')*.5) if f!='down' else None,.5)
    # 어깨를 덮는 하얀 망토 (몸에 붙는다)
    G('mantle','body',(0,48,0)); C('mantle','mantle',(-16,33,-6),(32,16,12),lambda f,x,y,w,h:None if f=='down' else cl(GOLD_,2.6+(x%3==0)*.8) if f!='up' and y==h-2 else cl(WHT,3.2+FOLD[(x+OFF[f]*3)%12]*.8-(y==h-1)*1.2),.9)
    C('mantle_sun','mantle',(-3,39,-7.6),(6,6,1),lambda f,x,y,w,h:lit(cl(GOLD_,3.2+(1<x<4 and 1<y<4))) if (x in(2,3) or y in(2,3) or 0<x<5 and 0<y<5) else None)
    # --- 몸: 남색 로브, 자주색 안감이 앞에 보이고 금 허리띠
    def coat(f,x,y,w,h):
        if f=='north':
            a=abs(x-7.5)
            if y in(17,18,19): return cl(PLUM,1.6+(y==17)+(x%4==0)*.5) if a>2 else cl(TRIM,2.4+(y==17)*1.4)
            if a<2.6: return cl(PLUM,2.2+(a<1)*.6-(y%6==5)*.8)
            if a<3.8: return cl(TRIM,2.4+(y%3==0)*.9)
            if y==9 and 5<a<7: return cl(TRIM,3)
        elif f in('south','east','west') and y in(17,18,19): return cl(PLUM,1.4+(y==17))
        return robe(f,x,y,w,h)
    C('torso','body',(-8,24,-6),(16,24,12),coat,.3); C('collar','body',(-7,45.5,-7.4),(14,4,14),lambda f,x,y,w,h:cl(PLUM,2.2+(x%3==0)*.6) if y else cl(TRIM,2.8),.2)
    C('pouch','body',(4.5,20,-9),(6,7,4),lambda f,x,y,w,h:cl(EM,3) if f=='north' and y in(3,) and x in(2,3) else cl(PACK,3+SH[f]*.5+(y<2)*.8-(y==2)*1.4+m.n(.2)*.4))
    # --- 등짐: 가죽 가방, 둘둘 만 담요, 등불과 냄비
    G('pack','body',(0,40,6)); pk=lambda f,x,y,w,h:cl(PACK,2.8+SH[f]*.6-(x in(0,w-1) or y==h-1)*1+(y==0)*.8+m.n(.2)*.5)
    def bag(f,x,y,w,h):
        if f=='south':
            if x in(4,5,w-6,w-5): return cl(PACK,1.2) if y!=11 else GOLD_[3]
            if y<8: return cl(PACK,3.8-(y==7)*1.6+m.n(.2)*.4)
        return pk(f,x,y,w,h)
    C('bag','pack',(-9,26,6.4),(18,20,9),bag); C('bag_pocket','pack',(-6,27,15.4),(12,8,3),pk,share=None)
    def roll(f,x,y,w,h):
        if f in('east','west'): return cl(BLANK,3 if max(abs(x-(w-1)/2),abs(y-(h-1)/2)) in(2.5,.5) else 1.2)
        return cl(PACK,1) if x in(5,6,w-7,w-6) else cl(BLANK,2.2+(x%8 in(2,3))*1.2+(f=='up')*.4) if x%8 not in(6,) else GOLD_[2]
    C('blanket','pack',(-12,46.4,8),(24,6,6),roll,.4)
    for x in(-7,5): C('strap%d'%x,'pack',(x,28,-6.8),(2,20,1),lambda f,x,y,w,h:cl(PACK,2+(x==0)*.8),share='strap')
    G('lamp','pack',(-11,34,11)); C('lamp_top','lamp',(-13,33,9),(4,2,4),lambda f,x,y,w,h:cl(IRON,2.4)); C('lamp','lamp',(-13,28,9),(4,5,4),lambda f,x,y,w,h:lit(cl(GOLD_,3+(x in(1,2)))) if 0<x<w-1 or y in(1,2,3) and x%3 else cl(IRON,1.6),.1); C('lamp_base','lamp',(-13,26.6,9),(4,1,4),lambda f,x,y,w,h:cl(IRON,2),.3)
    C('pan','pack',(9,29,8),(2,8,8),lambda f,x,y,w,h:cl(IRON,1.4+(f in('east','west') and 0<x<w-1 and 0<y<h-1)*1.1+(y==0)))
    # --- 팔다리: 넓은 소매
    def slv(f,x,y,w,h): return cl(TRIM,2.4+((x+OFF[f])%3==0)) if h==26 and y in(18,19) else cl(PLUM,1.4) if h==26 and y==20 else robe(f,x,y,w,h)
    for s,q in(('right',1),('left',-1)):
        x=8 if q>0 else -16; g=s+'_arm'; f_=s+'_fore'; l=s+'_leg'; k=s+'_shin'
        G(g,'body',(q*12,46,0)); C(g,g,(x,36,-4),(8,12,8),lambda f,X,y,w,h:robe(f,X,y,w,26),.25,share='arm'); G(f_,g,(q*12,36.5,0)); C(f_,f_,(x,24,-4),(8,13,8),sk,-.4,share='hand'); C(f_+'_sleeve',f_,(x,28.5,-4),(8,8,8),lambda f,X,y,w,h:None if f=='down' and 1<X<6 and 1<y<6 else slv(f,X,y+13,w,26),.75,share='sleeve')
        G(l,'root',(q*4,24,0)); C(l,l,(0 if q>0 else -8,12,-4),(8,12,8),lambda f,X,y,w,h:cl(PANT,2),share='leg'); G(k,l,(q*4,12.5,0)); C(k,k,(0 if q>0 else -8,0,-4),(8,13,8),lambda f,X,y,w,h:cl(PACK,3-(y==h-1)*1.6+(y==6)*1.2-(y==7)*1.2) if y>5 else cl(PANT,2.4+FOLD[X%12]*.5),.1,share='shin')
        def skirt(f,X,y,w,h,q=q):
            if f=='north' and X==(0 if q<0 else w-1): return cl(TRIM,2.4+(y%3==0)*.8)
            if y in(h-3,h-2) and f not in('up','down'): return cl(TRIM,2.6+((X+OFF[f])%3==0)*.9) if y==h-3 else cl(PLUM,1.8)
            return robe(f,X,y,w,h)
        C(s+'_skirt',l,(0 if q>0 else -8,9,-6),(8,16,12),skirt,.55,share=s+'_skirt')
    for s,q in(('right',1),('left',-1)):
        x=8 if q>0 else -16; wh=lambda f,X,y,w,h:cl(WHT,3.2+FOLD[(X+OFF[f]*3)%12]*.8)
        G(s+'_arm_wh',s+'_arm',(q*12,46,0)); C(s+'_arm_wh',s+'_arm_wh',(x,35,-4),(8,13,8),wh,1,share='awh'); G(s+'_fore_wh',s+'_fore',(q*12,36.5,0)); C(s+'_fore_wh',s+'_fore_wh',(x,27.5,-4),(8,10,8),lambda f,X,y,w,h:None if f=='down' and 0<X<7 and 0<y<7 else cl(GOLD_,2.6+(X%3==0)*.8) if y==h-2 and f!='up' else wh(f,X,y,w,h),1.5,share='fwh')
    # --- 꽃 인형: 머리 위의 큰 꽃, 꽃잎 목도리, 온몸을 감은 덩굴
    G('blossom','head',(0,68,0),(-46,0,8)); C('stem','blossom',(-1.5,67,-1.5),(3,9,3),lambda f,x,y,w,h:cl(LEAF,2.4+(x==1)-(y%4==3)))
    for i in range(7):
        a=360/7*i; g='pt%d'%i; G(g,'blossom',(0,76,0),(0,a,0)); G(g+'a',g,(0,76,-2),(-62,0,0))
        def pet(f,x,y,w,h,tip):
            if f in('east','west','down') : return None if tip else PINK[2]
            c=(w-1)/2; d=abs(x-c); half=(w/2 if not tip else w/2*math.sqrt(max(0,1-((h-1-y)/(h+.2))**2)))
            if d>half: return None
            t=((h-1-y)+(0 if not tip else 8))/16
            return cl(PINK,1.6+t*3.2-(d<.6 and t<.8)*.9+(d>half-1.1)*.5+(f=='south')*.3)
        C(g+'a',g+'a',(-5,75.5,-2.5),(10,8,1),lambda f,x,y,w,h:pet(f,x,y,w,h,0),share='pa'); G(g+'b',g+'a',(0,83,-2),(-26,0,0)); C(g+'b',g+'b',(-5,83,-2.5),(10,8,1),lambda f,x,y,w,h:pet(f,x,y,w,h,1),share='pb')
    for i in range(5): G('in%d'%i,'blossom',(0,76,0),(0,72*i+20,0)); G('in%da'%i,'in%d'%i,(0,76,-1),(-34,0,0)); C('in%da'%i,'in%da'%i,(-3,75.5,-1.5),(6,8,1),lambda f,x,y,w,h:None if f in('east','west') or y==0 and x in(0,5) else cl(PINK,4.8-(y>4)*1.2),share='inp')
    C('pollen','blossom',(-3,76,-3),(6,4,6),lambda f,x,y,w,h:lit(cl(GOLD_,2.6+((x+y)%2)*1.2)))
    G('vines','body',(0,40,0))
    for i in range(10): G('nk%d'%i,'vines',(0,47.5,0),(0,36*i,0)); G('nk%da'%i,'nk%d'%i,(0,47.5,-8),(-104,0,0)); C('nk%da'%i,'nk%da'%i,(-3.5,47,-8.5),(7,9,1),lambda f,x,y,w,h:None if f in('east','west') or y==0 and x not in(2,3,4) or y==1 and x in(0,6) else cl(PINK,4.6-y*.35-(x==3)*.5),share='nk')
    vine=lambda f,x,y,w,h:cl(LEAF,2.2+((x+y)%5==0)*1.3-(y==h-1)*.8)
    for j,(y,r) in enumerate(((40,12),(33,-14),(26,10))): G('vn%d'%j,'vines',(0,y,0),(0,0,r)); C('vn%d'%j,'vn%d'%j,(-9,y-1,-7),(18,2,14),vine,.5,share='vn')
    for j,(x,y) in enumerate(((-6,41),(5,37),(-3,31),(6,28),(1,43))): G('lf%d'%j,'vines',(x,y,-7.6),(-30,20*(-1)**j,40*(-1)**j)); C('lf%d'%j,'lf%d'%j,(x-2,y,-8),(4,6,0),lambda f,x,y,w,h:None if (x in(0,3) and y in(0,5)) else cl(LEAF,3-(x==1)*.9+(y<2)*.6),share='lf')
    for s,q in(('right',1),('left',-1)):
        for part,y in(('arm',40),('fore',30),('leg',17),('shin',5)):
            g=f'{s}_{part}_vine'; X=q*12 if part in('arm','fore') else q*4; G(g,f'{s}_{part}',(X,y,0),(0,0,16*q)); C(g,g,(X-5,y-1,-5 if part!='leg' else -7),(10,2,10 if part!='leg' else 14),vine,.35,share='lv'+str(part=='leg'))
    # ================= 자세와 동작 =================
    F_=F; Z0={}
    st=F_(right_arm=(4,0,5),left_arm=(4,0,-5),right_fore=(10,0,0),left_fore=(10,0,0)); br={**st,'body':(-2,0,0),'head':(-2,0,0),'right_arm':(6,0,7),'left_arm':(6,0,-7)}
    fa=F_(body=(14,-10,2),head=(-4,-10,-7),right_arm=(74,0,-24),right_fore=(62,0,0),left_arm=(98,0,30),left_fore=(44,0,0),right_leg=(-16,0,4),left_leg=(22,0,-3),left_shin=(-20,0,0),pos=(0,-.6,1))   # 두 팔로 얼굴을 가린다
    fb=F_(body=(-20,18,0),head=(8,46,0),right_arm=(108,0,14),right_fore=(8,0,0),left_arm=(-46,0,-14),left_fore=(40,0,0),right_leg=(46,0,0),right_shin=(-22,0,0),left_leg=(-34,0,0),left_shin=(-30,0,0),pos=(0,-3,0))   # 달아나며 뒤를 돌아본다
    fc=F_(body=(-24,0,0),head=(20,12,6),right_arm=(140,0,-34),right_fore=(30,0,-74),left_arm=(140,0,34),left_fore=(30,0,74),right_leg=(34,0,6),left_leg=(34,0,-6),right_shin=(-112,0,0),left_shin=(-112,0,0),pos=(0,-11,2))   # 웅크려 머리를 감싼다
    kn=F_(body=(-6,0,0),head=(-10,0,0),right_arm=(40,40,0),right_fore=(72,0,0),left_arm=(40,-40,0),left_fore=(72,0,0),right_leg=(6,0,3),left_leg=(6,0,-3),right_shin=(-94,0,0),left_shin=(-94,0,0),pos=(0,-8.6,0))
    kn2={**kn,'body':(-11,0,0),'head':(-15,0,0)}
    cu=F_(body=(-6,0,3),head=(-8,6,9),right_arm=(30,44,0),right_fore=(66,0,0),left_arm=(26,-44,0),left_fore=(74,0,0),right_leg=(12,0,0),right_shin=(-22,0,0),left_leg=(6,0,0),left_shin=(-14,0,0),pos=(0,-.5,0))
    dl=lambda s:F_(body=(-6,6*s,7*s),head=(-8,-8*s,16*s),right_arm=(20,0,58+14*s),right_fore=(4,0,-64-10*s),left_arm=(20,0,-58+14*s),left_fore=(4,0,64-10*s),right_leg=(4+4*s,0,6),left_leg=(4-4*s,0,-6),right_shin=(-10,0,0),left_shin=(-10,0,0))   # 줄에 매달린 인형처럼
    dw=lambda s:{**dl(s),'right_leg':(28*s,0,4),'left_leg':(-28*s,0,-4),'right_shin':(-30 if s<0 else -4,0,0),'left_shin':(-30 if s>0 else -4,0,0)}
    dh=lambda s:F_(body=(4,0,4*s),head=(14,0,8*s),right_arm=(118+6*s,0,24),right_fore=(16,0,0),left_arm=(118-6*s,0,-24),left_fore=(16,0,0),right_leg=(2,0,5),left_leg=(2,0,-5))
    wk=lambda s:F_(body=(-4,4*s,0),head=(2,-3*s,0),right_leg=(28*s,0,0),left_leg=(-28*s,0,0),right_shin=(-26 if s<0 else -4,0,0),left_shin=(-26 if s>0 else -4,0,0),right_arm=(-24*s,0,5),left_arm=(24*s,0,-5),right_fore=(18,0,0),left_fore=(18,0,0))
    rn=lambda s:F_(body=(-18,6*s,0),head=(10,-4*s,0),right_leg=(50*s,0,0),left_leg=(-50*s,0,0),right_shin=(-66 if s<0 else -16,0,0),left_shin=(-66 if s>0 else -16,0,0),right_arm=(-50*s+20,0,8),left_arm=(50*s+20,0,-8),right_fore=(70,0,0),left_fore=(70,0,0))
    dz=lambda s:F_(body=(-22,0,3*s),head=(-14,8*s,6*s),right_arm=(84,0,-18),right_fore=(92,0,-26),left_arm=(16,0,-14),left_fore=(20,0,0),right_leg=(68,0,3),right_shin=(-70,0,0),left_leg=(-4,0,-3),left_shin=(-86,0,0),pos=(0,-9,0))
    bow=F_(body=(-46,0,0),head=(-18,0,0),right_arm=(30,40,0),right_fore=(60,0,0),left_arm=(30,-40,0),left_fore=(60,0,0))
    t0=F_(body=(-4,-22,0),head=(0,18,0),right_arm=(-34,0,16),right_fore=(50,0,0),left_arm=(20,0,-10),left_fore=(20,0,0),right_leg=(-8,0,0),left_leg=(10,0,0)); t1=F_(body=(-14,26,0),head=(6,-20,0),right_arm=(104,0,4),right_fore=(6,0,0),left_arm=(-10,0,-12),left_fore=(20,0,0),right_leg=(12,0,0),left_leg=(-12,0,0))
    wv=lambda s:F_(body=(0,0,2),head=(6,0,-6),right_arm=(20,0,150),right_fore=(0,0,26*s),left_arm=(6,0,-6),left_fore=(12,0,0))
    ly=F_(body=(0,0,0),head=(-4,30,0),right_arm=(10,0,40),right_fore=(20,0,0),left_arm=(6,0,-26),left_fore=(30,0,0),right_leg=(8,0,8),left_leg=(-4,0,-6),right_shin=(-20,0,0))
    ly_root={P:keys((0,0,6,14),(3,0,6,14)),R:keys((0,-90,0,0),(3,-90,0,0))}
    loop=lambda L,f,**e:track(L,[(0,f(1)),(L/2,f(-1)),(L,f(1))],**e); hold=lambda p:track(2,[(0,p),(2,p)])
    m.anim=dict(idle=track(3,[(0,st),(1.5,br),(3,st)]),walk=loop(1,wk),run=loop(.5,rn),fear_a=hold(fa),fear_b=hold(fb),fear_c=hold(fc),asleep=track(4,[(0,cu),(2,{**cu,'head':(-12,6,11),'body':(-8,0,4)}),(4,cu)]),pray=track(3,[(0,kn),(1.5,kn2),(3,kn)]),
        doll=loop(3,dl),doll_walk=loop(1.4,dw),doll_heal=loop(2,dh),dizzy=loop(1.6,dz),bow=hold(bow),throw=track(1.2,[(0,st),(.45,t0),(.65,t1),(.85,t1),(1.2,st)]),wave=loop(.5,wv),faint=dict(length=3,tracks={**track(3,[(0,ly),(1.5,{**ly,'body':(1.5,0,0)}),(3,ly)])['tracks'],'root':ly_root}))
    if plain:   # 두건과 등짐을 떼고 밀짚모자를 씌운다
        off={'hood','hood_tail','pack','lamp'}; m.cubes=[c for c in m.cubes if c['group'] not in off]; m.groups=[g for g in m.groups if g['name'] not in off]
        STRAW=ramp('8c6420 b8882c dcb044 f0d070 fce8a0'); weave=lambda f,x,y,w,h:cl(STRAW,2.5+((x//2+y//2)%2)*.9+SH[f]*.4+m.n(.2)*.4)
        G('straw','head',(0,66,0),(4,0,3)); C('straw_brim','straw',(-14,65,-14),(28,1,28),lambda f,x,y,w,h:None if f in('up','down') and math.hypot(x-13.5,y-13.5)>14.6 or f not in('up','down') and not 8<x<19 else weave(f,x,y,w,h),.2); C('straw_top','straw',(-7,66,-7),(14,6,14),lambda f,x,y,w,h:cl(RED,2.4) if f not in('up','down') and y>h-3 else weave(f,x,y,w,h),.3)
    m.save(OUT)
    # ================= 돌 그림: 멀쩡한 돌, 금 1~3 (메두사의 초록빛이 샌다), 깨지는 단계 1~2 =================
    stone=stone_of(m,9,.07); W,H=m.tex.size; src0=m.tex.load(); sp=stone.load()
    for y in range(H):
        for x in range(W):
            c=sp[x,y]
            if c[3]: sp[x,y]=tuple(int(v+max(0,205-v)*.42) for v in c[:3])+(255,)
    for c in m.cubes:
        if c['name'].startswith('face_') or c['name'].endswith('_wh'):
            u,v=c['uv']; w,h,d=c['size']
            for y in range(v,v+h+d):
                for x in range(u,u+2*(w+d)):
                    if src0[x,y][3]: l=sum(src0[x,y][:3])/765; sp[x,y]=(ST[0] if l<.45 else ST[-1])+(255,)
    src=m.tex.load(); s0=stone.load(); r=random.Random(5); pts=[(r.random()*W,r.random()*H,r.random()) for _ in range(W*H//62)]; near={}
    for y in range(H):
        for x in range(W):
            if src[x,y][3]: d=sorted(((px-x)**2+(py-y)**2,i) for i,(px,py,_) in enumerate(pts) if abs(px-x)<16 and abs(py-y)<16)[:2]; near[x,y]=(d[0][1],d[1][1] if len(d)>1 else -1,(d[1][0]**.5 if len(d)>1 else 9)-d[0][0]**.5)
    G1=[(60,120,30),(150,230,60),(230,255,150)]
    for k in(1,2,3):
        im=stone.copy(); d=im.load(); gl=Image.new('RGBA',(W,H)); q=gl.load(); lim=[0,.1,.28,.62][k]
        for(x,y),(a,b,e) in near.items():
            if b<0 or math.dist(pts[a][:2],pts[b][:2])<6: continue
            hh=((a*b)*7919%1000)/1000; 
            if hh<lim and e<.8: c=G1[2 if e<.35 else 1]; d[x,y]=c+(255,); q[x,y]=c+(255,)
            elif hh<lim and e<2.2: d[x,y]=ST[0]+(255,)
        im.save(f'{OUT}/{m.name}_crack{k}.png'); gl.save(f'{OUT}/{m.name}_crack{k}_glow.png')
    for k in(1,2):
        im=stone.copy(); d=im.load(); lim=[0,.3,.66][k]
        for(x,y),(a,b,e) in near.items():
            if pts[a][2]<lim: d[x,y]=src[x,y] if not(e<1.1 and b>=0 and pts[b][2]>=lim) else ST[0]+(255,)
        im.save(f'{OUT}/{m.name}_chip{k}.png')
def bud():
    """꽃봉오리: 꽃잎 두 겹이 상인을 감싼다. open 동작의 0초는 닫힘, 1초는 활짝"""
    m=Model('chloris_bud',256,256,seed=12); G=m.G; C=m.C; G('root',None,(0,0,0)); tr={}; L=17
    shut=[52,22,2,-20,-42,-26]; wide=[84,66,80,94,112,132]; wd=[24,38,42,38,27,15]
    def petp(j,part,tw):
        def p(f,x,y,w,h):
            if f in('up','down'): return cl(PINK,2) if j<4 else None
            if f in('east','west') : return cl(PINK,2.4) if j<4 else None
            gx=(x if f=='north' else w-1-x); off={'c':0,'r':1,'l':-1}[part]; u=(gx-(w-1)/2)/w*.4+off*.36   # 꽃잎 너비에서의 자리 -.5~.5
            v=(j+(h-1-y)/(h-1))/6
            if j>3:
                k=(j-4+(h-1-y)/(h-1))/2
                if abs(u)>.56*(1-k**2)+.02: return None
            i=.9+v*3.6-(abs(u)<.035)*.9-(abs(abs(u)-.2-.06*v)<.02 and v<.8)*.6+(abs(u)>.41)*1.3-(abs(u)<.2)*.5+(f=='south')*.5+m.n(.14)*.4
            if v<.16: return cl(LEAF,2+v*9)
            return cl(PINK,i)
        return p
    for lay,(n,k,off) in enumerate(((6,1,0),(6,.86,30))):
        for i in range(n):
            b='p%d_%d'%(lay,i); G(b,'root',(0,5,0),(0,off+60*i,0)); par=b; y=5
            for j in range(6):
                g=b+'s%d'%j; l=L*k; prev=0 if j==0 else shut[j-1]; pv=0 if j==0 else wide[j-1]; a=-(shut[j]-prev); o=-(wide[j]-pv)
                G(g,par,(0,y,-7*k if j==0 else -7*k),(a,0,0)); W=wd[j]*k; c=round(W*.42); s=round(W*.32); z=-7*k-1; h=round(l+2)
                C(g,g,(-c/2,y-.5,z),(c,h,2),petp(j,'c',W),share=f'{lay}{j}c')
                for q,nm in((1,'r'),(-1,'l')): G(g+nm,g,(q*c/2,y,z+1),(0,-26*q,0)); C(g+nm,g+nm,(c/2-.4 if q>0 else -c/2-s+.4,y-.5,z),(s,h,2),petp(j,nm,W),share=f'{lay}{j}{nm}')
                tr[g]={R:keys((0,0,0,0),(1,o-a,0,0))}; par=g; y+=l
    # 꼭대기의 비틀린 꽃술, 받침잎, 바닥을 움켜쥔 뿌리
    for i in range(6):
        b='sp%d'%i; G(b,'root',(0,3,0),(0,60*i+14,0)); par=b; y=3
        for j,(sh,op) in enumerate(((58,88),(22,96),(24,110))):
            g=b+'s%d'%j; a=-(sh-(0 if j==0 else [58,22,24][j-1])); o=-(op-(0 if j==0 else [88,96,110][j-1])); G(g,par,(0,y,-9),(a,0,0)); w=[13,11,7][j]
            C(g,g,(-w/2,y,-10.4),(w,13,1),lambda f,x,y,w,h,j=j:None if (j==2 and f in('north','south') and abs(x-(w-1)/2)>(y+1)*.42) or f in('east','west') and j==2 else cl(LEAF,2.2+(1-y/h)*1.1-(abs(x-(w-1)/2)<.6)*1.1+(x in(0,w-1))*.5),share='sp%d'%j); tr[g]={R:keys((0,0,0,0),(1,(o-a)*.6,0,0))}; par=g; y+=12.4
    r=random.Random(4)
    for i in range(9):
        b='rt%d'%i; G(b,'root',(0,6,0),(0,40*i+r.random()*16,0)); par=b; z=-8
        for j in range(5):
            g=b+'s%d'%j; t=6-j; G(g,par,(0,5,z),([24,-16,-4,-4,0][j],(r.random()-.5)*56,0)); C(g,g,(-t/2,5-t/2,z-11),(t,t,12),lambda f,x,y,w,h:cl(LEAF,1.3+((x*3+y)%7==0)*1.2+(f=='up')*.9+(f=='down')*-.6),share='rt%d'%j)
            if j in(1,3): G(g+'t',g,(0,5+t/2,z-5),(0,0,30*(-1)**i)); C(g+'t',g+'t',(-.5,5+t/2,z-6),(1,4,2),lambda f,x,y,w,h:cl(PINK,3-(y>1)*2),share='th')
            z-=10.5
    m.anim=dict(idle=dict(length=2,tracks={'root':{R:keys((0,0,0,0),(2,0,0,0))}}),open=dict(length=1,tracks=tr)); m.save(OUT)
if __name__=='__main__': trader(); villager(); bud()
