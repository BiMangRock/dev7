"""꽃을 먹고 자란 아기 클로리스: 어린이(teen_*), 청소년(adult_*), 다 자란 어른(grown_*) 여섯 가지. 실행: python3 bloomlings.py <결과 폴더> [이름 ...]
종류: red 장미 전사, yellow 해바라기 치유사, tree 나무 수호자, wither 삐뚤어진 아이, rainbow 무지개, rage 화난 여신"""
import sys
_a=sys.argv; OUT=_a[1] if len(_a)>1 else 'out'; ONLY=_a[2:]; sys.argv=[_a[0],OUT]
import charm as CM
from charm import *
import face3d as F3
SLIM=lambda t:min(1,.4+.9*sm(0,.4,t))*(1-max(0,(t-.45)/.55)**1.9)
def mixr(a,b,k): return [tuple(int(lerp(p,q,k)) for p,q in zip(a[int(i*(len(a)-1)/6+.5)],b[int(i*(len(b)-1)/6+.5)])) for i in range(7)]
ROSE=ramp('4c0818 84102c b81c3c e03854 f8687c ffa4ac ffdcd8'); ROSD=ramp('2c0612 4c0a1c 74142c a02440 c83c54 e86c78 f8a4a4')
SUN=ramp('a05c0c d08414 f4b020 ffd03c ffe468 fff0a0 fffbdc'); HONEY=ramp('8c5818 b87c28 dca040 f4c460 ffdc88 ffecb4 fff8dc'); CREAM=ramp('d8b080 ecd0a0 f8e4bc fff0d4 fff8e6 fffcf2 ffffff'); SEED=ramp('2c180c 4c2c14 6c4420 8c5c2c b08040')
BARK=ramp('2c1c14 463022 644630 846244 a4825c c4a67c e0caa4'); RINGS=ramp('9c7444 b89058 d4b078 e8cc98 f4e2bc'); MOSS=ramp('1c4420 2c6428 448834 64ac44 8ccc5c b8e484 e4f8b8'); BLOS=ramp('d88ca4 f0b4c4 fcd4dc fff0f2 ffffff')
BLACK=ramp('100c16 1e1828 32283e 4a3c58 685476 8c7498 b89cbc'); HAG=ramp('5c1450 981c74 d8389c ff6cc4 ffc0ec'); DRY=ramp('241c1c 3c302c 5c4a3e 7c6654 a08870 c4ac8c')
WHITE=ramp('b8a0c8 d4c0e0 e8d8f0 f6ecfa fff8ff ffffff ffffff'); STL=ramp('6c5864 988490 c0b0bc e0d4dc f4eef4 ffffff ffffff'); BLOOD=ramp('2c0410 5c0818 940c20 cc1828 f03c3c ff8070 ffd0b8'); SNOW=ramp('a08c98 c4b4bc e0d4d8 f2eaec fffafa ffffff ffffff'); NIGHT=ramp('12060c 220a14 380e1c 541426 7c2034 a83844 d86c68')
HUE=[ramp(q) for q in('b02840 e04058 fc6878 ff94a0 ffc0c4 ffe0e0 fff4f4','c85c14 f07c24 ff9c48 ffb878 ffd4a8 ffe8d0 fff6ec','c89410 f0b820 ffd848 ffe880 fff4b4 fffad8 fffff0','2c8c44 48b058 70d078 9ce89c c4f8c0 e0fee0 f4fff4','2878c8 4898e8 74b8fc a0d4ff c8e8ff e4f4ff f6fcff','7844c0 9864e0 b88cf4 d0b0fc e6d4ff f4ecff fcf8ff')]
SKS=dict(pink=ramp('d88c90 f4b4b0 ffd4c8 ffe8dc fff6ee'),cream=ramp('d49c78 f0c09c ffdcbc ffecd4 fff8ea'),wood=ramp('a87c58 c89c74 e4c09c f6dcbc fff0d8'),ash=ramp('8c7c98 b0a0b8 d0c4d4 e8e0ea faf4fa'),snow=ramp('d8a0a4 f0c4c4 fce0dc fff0ec fffaf8'))
#        꽃잎, 짙은 꽃잎, 머리, 잎과 옷, 쇠붙이, 살, 눈(D,M,L), 눈썹
KIND=dict(
 red=(ROSE,ROSD,ROSE,CO,GD,'pink',('7c1028','e83858','ffb0a8'),'4a0c1c'), yellow=(SUN,HONEY,HONEY,MOSS,GD,'cream',('7c4410','e09020','ffe488'),'5c3410'),
 tree=(MOSS,BARK,MOSS,BARK,RINGS,'wood',('1c5c34','44a850','c8f080'),'3c2416'), wither=(BLACK,DRY,BLACK,BLACK,HAG,'ash',('8c1468','f040b0','ffb8ec'),'180c20'),
 rainbow=(WHITE,WHITE,mixr(P2,WHITE,.6),WHITE,GD,'pink',('4c48b0','40a8e8','a8ffd8'),'5c3c78'), rage=(BLOOD,NIGHT,SNOW,NIGHT,GD,'snow',('a00818','ff2020','ffc060'),'3c0610'))
FACE=dict(
 smile=[".KKKK....KKKK.","KSWDD....WDDSK",".SDDM....DDMS.",".SMML....MMLS.","ppp........ppp",".....m..m.....","......mm......"],
 calm=[".KKKK....KKKK.","KSWDD....WDDSK",".SDDM....DDMS.",".SMML....MMLS.","ppp........ppp","......mm......","..............",],
 happy=["..............","..KK......KK..",".K..K....K..K.","K............K","ppp.mmmmmm.ppp",".....nnnn.....","......nn......"],
 angry=["KKK........KKK",".KKKK....KKKK.",".SWDM....WDMS.",".SMML....MMLS.","..............",".....mmmm.....","....m....m...."],
 brave=["KKK........KKK",".KKKK....KKKK.",".SWDM....WDMS.",".SMML....MMLS.","pp..........pp","......mmm.....",".............."],
 smirk=["..............","KKKKK....KKKKK",".SWDM....WDMS.",".SMML....MMLS.","..........mpp.",".....mmmmmm...",".......w......"],
 cry=["..KKK....KKK..","KKWDW....WDWKK",".SDWM....DWMS.",".TMLT....TMLT.",".TTp.mmmm.pTT.",".T...nnnn...T.",".T....nn....T."])
BASEF=dict(red='smile',yellow='smile',tree='calm',wither='smirk',rainbow='smile',rage='angry')
HEADS={0:.76,1:.74}
# 몸을 꽃 몬스터로: 줄기 몸, 덩굴 팔과 잎 손, 뿌리 발, 잎 귀
#   어린이와 청소년의 얼굴빛, 그늘, 볼. 어른 얼굴은 face3d.py의 LOOK을 그대로 쓴다
MSK=dict(red=('e4f4c4','a4cc88','ff8ca0'),yellow=('fbf0b4','d4c070','ff9c70'),tree=('e6d0a0','b4925c','e08c60'),wither=('d2c4e2','9484b0','c060b4'),rainbow=('dcf6ee','a0d0d4','ff9cc0'),rage=('fbd0c0','d8887c','f04c50'))
#   줄기, 배, 잎
MST=dict(red=('143c24 1f5c30 2f7c3c 4c9c48 74bc5c a8dc84 dcf4b8','','143c24 1f5c30 2f7c3c 4c9c48 74bc5c a8dc84 dcf4b8'),
 yellow=('4c6418 6c8420 8ca42c acc040 ccd85c e4ec8c f8f8c8','a87010 d09820 f0bc34 ffd454 ffe484 fff0b0 fffbe0','3c6c20 548c28 70ac34 90c848 b4dc6c d8f09c f4ffd0'),
 tree=('2c1c14 463022 644630 846244 a4825c c4a67c e0caa4','6c4c30 8c6844 b08c5c ccac78 e0c898 f0e0b8 fff4dc','1c4420 2c6428 448834 64ac44 8ccc5c b8e484 e4f8b8'),
 wither=('141018 221a2e 362a48 4c3c64 685484 8c78a8 b8a8cc','48104c 701878 a42494 d440b0 f470cc ffa8e4 ffd8f4','18121e 2a2038 3e3054 584474 9c3c94 d85cb8 ff9cdc'),
 rainbow=('5ca0a4 7cc0bc 9cdccc b8ecdc d0f8e8 e8fff4 ffffff','','68b8a0 88d0b0 a4e4c0 c0f4d0 d8ffe0 ecfff0 ffffff'),
 rage=('2c0410 4c0816 700e1e 941826 b82c34 dc5450 f89880','8c4c10 b87418 dca030 f8c850 ffe080 fff0b0 fffbe0','3c0612 640c1c 94142a c02838 e44c4c ff8068 ffc0a0'))
def kid(kind,A):
    PT,PD,HAIR,CL,MT,sk,eye,brow=KIND[kind]; G=A==2; name=('teen_','adult_','grown_')[A]+kind; s=W('x',11); s.m.name=name; mon=True
    soft=lambda r,k=.2 if kind=='tree' else .42: r if A else mixr(P2,r,1-k)
    PT_,HR_=soft(PT),soft(HAIR); PD_=soft(PD,.3); SKN=SKS[sk]; hp=[]; ch=[]
    if mon and not G: lo_,hi_=MSK[kind][1],MSK[kind][0]; q_=lambda k:'%02x%02x%02x'%tuple(min(255,int(lerp(int(lo_[i:i+2],16),int(hi_[i:i+2],16),k))) for i in(0,2,4)); SKN=ramp(' '.join(q_(k) for k in(-.6,0,.55,1,1.15)))
    STEM,BELLY,LEAF=(ramp(q or MST[kind][0]) for q in MST[kind]); FOOT=dict(wither=DRY,rage=NIGHT,rainbow=WHITE).get(kind,BARK)
    def stem(x,y,z,nx,ny,nz,i,j):   # 결이 있는 줄기. 아래로 갈수록 뿌리 빛깔
        v=2.4+ny*.9-(.6 if nx else 0)+(.9 if int(x*1.5+z*1.5+40)%3==0 else 0)+1.1*(vn(x*.8+z*.7,y*.35)-.5)
        
        if y<3+2*vn(x*.9+z,3): return smo(FOOT,v+.4)
        return smo(mixr(STEM,HUE[int(y*.45+(x>0)*3)%6],.62),v+.6) if kind=='rainbow' else smo(STEM,v)
    CM.RIM=dict(red=ramp('b02040 e85870 f89098'),yellow=ramp('e09818 ffc838 ffe88c'),tree=ramp('4c8c38 88c454 d0f090'),wither=ramp('981c74 685476 1e1828'),rainbow=ramp('c8a8e0 e8d0f8 ffffff'),rage=ramp('ff6048 ffc070 fff0c0'))[kind]
    HY,TH,HW,HH,HD=(34,17,12,12,10) if G else (22,11,14,12,12) if A else (13,8,14,12,12); ty=HY+TH; hy=ty+(1.6 if G else .5); top=hy+HH; pol=lambda r,a:(-r*sn(rad(a)),-r*cs(rad(a)))
    def P(n,par,at,rot,w,sg,rp,sh_=ROUND,lo=.8,hi=5.4,up=True,infl=.04,share=None,k=0,i=0,**o): r=petal(s,n,par,at,rot,w,sg,rp,sh_,lo,hi,up,infl,share and share,**o); hp.append((r,k,i)); return r
    def free(n,par,at,rot,w,sg,col,shape=ROUND,up=True,infl=.04,share=None,k=0,i=0):
        """col(t, X, e, 뒷면) → 색. t는 밑동 0에서 끝 1, X는 가운데서 옆으로, e는 가장자리까지"""
        x,y,z=at; L=sum(q[0] for q in sg); off=0; p=par; out=[]
        for j,(l,b) in enumerate(sg):
            nn=n if j==0 else f'{n}_{j}'; yy=y+off if up else y-off; s.G(nn,p,(x,yy,z),rot if j==0 else (b,0,0))
            def fn(f,ii,jj,W_,H,o=off):
                t=(o+((H-1-jj) if up else jj)+.5)/L; X=(ii+.5-W_/2)*(1 if f=='north' else -1); hw=shape(t)*w/2; e=hw-abs(X); return None if e<0 else col(t,X,e,f=='south')
            s.k+=1; s.m.C(f'c{s.k}',nn,(x-w/2,yy if up else yy-l,z),(w,l,0),fn,infl-j*.012,share and f'{share}{j}'); p=nn; off+=l; out.append(nn)
        hp.append((out,k,i)); return out
    def posy(n,par,at,rot,z,rp,core,m=5):
        """작은 꽃 한 송이: 판 하나와 꽃술"""
        s.G(n,par,at,rot); x,y,zz=at
        def fn(f,i,j,w,h):
            X,Y=i+.5-w/2,j+.5-h/2; r=math.hypot(X,Y)/(z/2); a=math.atan2(Y,X); q=.72+.28*cs(a*m)
            if r>q: return None
            return smo(rp,.9+3.2*r-(1.2 if r>q-.2 and r<q-.08 else 0))
        s.k+=1; s.m.C(f'c{s.k}',n,(x-z/2,y-z/2,zz),(z,z,0),fn,.02,f'po{n[:2]}{rp[2]}'); s.B(n,x-1,y-1,zz-1,2,2,2,lambda *q:lit(smo(core,3+(q[6]+q[7])%2)),0,f'pc{core[2]}')
    def rosy(n,par,at,rot,rings,rp,core=None):
        """앞(-Z)을 보는 겹꽃"""
        s.G(n,par,at,rot); x,y,z=at
        for k,(m,w,l,t) in enumerate(rings):
            for i in range(m): a=s.G(f'{n}z{k}{i}',n,(x,y,z-k*.5),(0,0,360/m*i+k*180/m)); petal(s,f'{n}p{k}{i}',a,(x,y+.6,z-k*.5),(t,0,0),w,[(l,0)],rp,ROUND,1+k*.4,5.4,True,.03,f'{n[:2]}{k}{rp[2]}')
        s.B(n,x-1,y-1,z-2-len(rings)*.4,2,2,2,lambda *q:lit(smo(core,3)) if core else smo(rp,1),0,'rc'+n[:2])
    skn=lambda x,y,z,nx,ny,nz,i,j: smo(SKN,3+ny*.8-abs(nx)*.5+(.5 if nz<0 else -.4))
    # ---- 몸통, 팔, 다리 ----
    bw=8 if G else 6 if mon else dict(tree=9).get(kind,7); s.G('body','b',(0,HY,0))
    def bod(x,y,z,nx,ny,nz,i,j):
        if mon: return stem(x,y,z,nx,ny,nz,i,j) if abs(x)>1.6 or nz>=0 else smo(HUE[int(clamp(0,5,(y-HY)/TH*6))],2.4) if kind=='rainbow' else smo(BELLY,(4.4 if kind=='red' else 3.4)+ny-(1.2 if int(y-HY+abs(x))%3==0 else 0))
        if kind=='red': return smo(MT,3) if nz<0 and abs(abs(x)-abs(y-HY)*.35-.6)<.6 else smo(CL,1.6+ny+(y-HY)*.16+(.8 if nz<0 and abs(x)<1.6 else 0))
        if kind=='yellow': return smo(CREAM,2.6+ny+nz*-.5-(1.4 if int(x+20)%3==0 else 0)) if y>HY+TH*.5 or abs(x)<1.5 else smo(CL,2.2+ny+(int(x+20)%2)*.6)
        if kind=='tree': return smo(BARK,1.6+ny*1.2+2.2*vn(x*.9+3,y*.22,z*.9)-(1.2 if int(x*1.5+20)%4==0 else 0))
        if kind=='wither': return smo(HAG,2) if nz<0 and abs(abs(x)-((y*1.0)%4)*.7)<.5 and abs(x)<3 else smo(BLACK,1.4+ny+(int(x+20)%3==0)*.8)
        if kind=='rainbow': return smo(WHITE,2.8+ny-nz*.4) if abs(x)>1.4 or nz>=0 else smo(HUE[int(clamp(0,5,(y-HY)/TH*6))],2)
        return smo(GD,2.6) if nz<0 and (abs(x)<.6 or int(y-HY)%5==4) else smo(NIGHT,2+ny+(int(x+20)%3==0)*.8+(y-HY)*.12)
    if G:   # 넓은 골반, 잘록한 허리, 가슴까지 옷이 다 덮는 어른 몸통
        def gown(x,y,z,nx,ny,nz,i,j):
            q=y-HY; ax_=abs(x); f=nz<0; sh=(1-q/TH)*.5+ny*.8-(.5 if nx else 0)
            if mon and (q<5 or q>TH-1.6): return stem(x,y,z,nx,ny,nz,i,j)
            if q>TH-1.6 and kind in('red','rainbow','yellow') and ax_<3.4: return skn(x,y,z,nx,ny,nz,i,j)
            if kind=='red':   # 장미 잎 갑옷: 금테가 가슴 아래로 모인다
                if f and abs(ax_-(q-6)*.42)<.55 and q>6: return smo(MT,3)
                if f and q<7 and ax_<.6: return smo(MT,2.6)
                return smo(ROSD,2.6+sh+(1 if q>9 and f else 0)) if q>8.6 and ax_<(q-6)*.42 else smo(CL,2+sh+(int(q)%3==0)*.7)
            if kind=='yellow':
                if f and q>7 and abs(ax_-3+(q-7)*.14)<.55: return smo(MT,3)
                return smo(CREAM,3+sh-(1.1 if int(x*1.1+20)%3==0 else 0)) if q>4 else smo(SUN,2.2+sh)
            if kind=='tree': return smo(MOSS,3+sh) if q>7 and abs((q-7)-ax_*1.1-3)<.7 else smo(BARK,2+sh+2.2*vn(x*.9+3,y*.2,z*.9)-(1.1 if int(x*1.4+20)%4==0 else 0))
            if kind=='wither': return smo(HAG,2) if f and ax_<2.2 and abs(ax_-(q%3)*.8)<.5 and q<13 else smo(BLACK,1.4+sh+(int(x+20)%3==0)*.8)
            if kind=='rainbow': return smo(HUE[int(clamp(0,5,(q-1)/14*6))],2.4) if f and abs(ax_-1.7+(q-6)*(-.08))<.55 else smo(WHITE,3+sh)
            return smo(GD,2.8) if f and(ax_<.6 or abs(ax_-abs(q-9)*.5-.8)<.5 and 4<q<14) else smo(NIGHT,2.2+sh+(int(x+20)%3==0)*.7)
        s.B('body',-4.5,HY-3,-3.5,9,5,7,gown); s.B('body',-3,HY+1.6,-2.5,6,6,5,gown); s.B('body',-4,HY+7,-2.5,8,10,5,gown)
        s.G('bu','body',(0,HY+9.4,-2.4),(15,0,0)); s.B('bu',-3.5,HY+9.4,-4.1,7,5,3,gown,.1)
        s.B('body',-3.5,HY+2.4,-3,7,2,6,lambda x,y,z,nx,ny,nz,i,j: lit(smo(HAG,3)) if kind=='wither' and abs(x)<1 and nz<0 else smo(MT if kind!='wither' else DRY,2.4+(int(x+z+30)%3==0)+ny),.05); s.B('body',-1.5,ty-1,-1.5,3,3,3,stem)
    else:
        if mon: s.B('body',-3,HY+TH//2,-2.5,6,TH-TH//2,5,bod); s.B('body',-4,HY-1,-4,8,TH//2+2,8,bod)   # 아래가 통통한 씨방 몸
        else: s.B('body',-bw/2,HY-1,-3,bw,TH,6,bod)
        s.B('body',-bw/2-.5,HY-2,-3.5,bw+1,3,7,lambda x,y,z,*k: smo(MT,2.2+(int(x+z+30)%3==0)) if y<HY+.4 or kind!='tree' else smo(MOSS,2+(int(x+z+30)%2)),.03); s.B('body',-1.5,ty-1.5,-1.5,3,3,3,skn)
    AL=8 if G else 5 if A else 4; aw=4 if kind=='tree' and not G else 3; ax=bw/2+aw/2-.3
    def slv(x,y,z,nx,ny,nz,i,j): return skn(x,y,z,nx,ny,nz,i,j) if kind in('red','rage','yellow') and y<ty-3-G*2 else bod(x,y,z,nx,ny,0,i,j)
    def glo(x,y,z,nx,ny,nz,i,j):
        q=y-(ty-1-2*AL)
        if q<1.8 and kind!='tree': return skn(x,y,z,nx,ny,nz,i,j) if kind!='wither' else smo(BLACK,1.4+ny)
        if kind=='wither': return smo(HAG if int(y)%3==0 else BLACK,1.6)
        if kind=='tree': return smo(BARK,2+ny+2*vn(x*.9,y*.3,z*.9))
        return smo(MT,3) if q>AL-1.2 else smo(dict(red=CL,yellow=CREAM,rainbow=WHITE,rage=NIGHT)[kind],2.4+ny-nz*.4)
    for q in(-1,1):
        if mon:   # 덩굴 팔과 잎사귀 손
            s.G(f'ar{q}','body',(q*ax,ty-1.4,0),(0,0,q*12)); s.B(f'ar{q}',q*ax-1,ty-1-AL,-1,2,AL,2,stem); s.G(f'fo{q}',f'ar{q}',(q*ax,ty-1-AL,0),(10,0,0)); s.B(f'fo{q}',q*ax-1.5,ty-2*AL,-1.5,3,AL-1,3,stem,.1)
            for u,(a,l) in enumerate(((-34,4),(0,5),(34,4))): s.blade(f'hn{q}{u}',f'fo{q}',(q*ax,ty-2*AL+.6,-.6+.5*(u%2)),(8,0,a),4,((l,0),),LEAF,POINT,'leaf',False,2,5.6,share=f'hn{l}')
            s.blade(f'al{q}',f'fo{q}',(q*ax+q*1.4,ty-1-AL,0),(0,q*90,-20*q),4,((5,0),),LEAF,POINT,'leaf',True,2,5.6,share='al'); continue
        s.G(f'ar{q}','body',(q*ax,ty-1.4,0),(0,0,q*12)); s.B(f'ar{q}',q*ax-aw/2,ty-1-AL,-aw/2,aw,AL+.5 if False else AL,aw,slv)
        s.G(f'fo{q}',f'ar{q}',(q*ax,ty-1-AL,0),(10,0,0)); s.B(f'fo{q}',q*ax-aw/2,ty-1-2*AL,-aw/2,aw,AL,aw,glo,.12)
    ground=kind not in('wither','rage') or not A or G
    LGN=HY-1
    if ground:
        for q in(-1,1):
            lw=4 if kind=='tree' and not G else 3; lx=q*(2.2 if G else 2.6 if kind=='tree' else 1.9)
            def leg(x,y,z,nx,ny,nz,i,j):
                if kind=='red': return smo(MT,3) if abs(y-LGN*.62)<.8 else smo(CL,1.8+ny-nz*.5) if y<LGN*.62 else skn(x,y,z,nx,ny,nz,i,j)
                if kind=='tree': return smo(BARK,1.6+ny+2.2*vn(x*.8,y*.25,z*.8))
                if kind=='wither': return smo(HAG if int(y)%4<2 else BLACK,1.4+ny)
                if kind=='yellow': return smo(BARK,3+ny) if y<3.4 else smo(CREAM,3-nz*.4)
                if kind=='rainbow': return smo(HUE[int(y*.6)%6],2.6+ny) if y<LGN*.8 else skn(x,y,z,nx,ny,nz,i,j)
                return smo(NIGHT,2+ny) if y>2 else smo(GD,2.6)
            if mon:   # 줄기 다리와 갈라진 뿌리 발
                h1=LGN//2; s.G(f'lg{q}','b',(lx,LGN,0)); s.B(f'lg{q}',lx-1,h1,-1,2,LGN-h1,2,stem); s.G(f'kn{q}',f'lg{q}',(lx,h1,0)); s.B(f'kn{q}',lx-1.5,1,-1.5,3,h1-1,3,stem,.05)
                for u,(a,l) in enumerate(((0,4),(52*q,3),(-46*q,3),(180,3))): s.G(f'to{q}{u}',f'kn{q}',(lx,1,0),(9,a,0)); s.B(f'to{q}{u}',lx-1,0,-1-l,2,2,l,stem,-.02*u)
                continue
            h1=LGN//2; s.G(f'lg{q}','b',(lx,LGN,0)); s.B(f'lg{q}',lx-lw/2,h1,-lw/2,lw,LGN-h1,lw,leg,-.1); s.G(f'kn{q}',f'lg{q}',(lx,h1,0)); s.B(f'kn{q}',lx-lw/2,0,-lw/2,lw,h1,lw,leg,.05); s.B(f'kn{q}',lx-lw/2,0,-lw/2-2,lw,2,3,leg,.08)
    else:   # 발 대신 늘어진 뿌리 꼬리
        for i in range(5 if kind=='rage' else 4):
            a=72*i+20; x,z=pol(1.6,a); R_=BLOOD if kind=='rage' else DRY
            ch.append((s.chain(f'rt{i}_','body',(x,HY-3,z),((6,10,0),(6,-8,8*(i%2*2-1)),(5,-12,-6*(i%2*2-1))),(3,2,1),lambda x,y,z,nx,ny,nz,ii,j: lit(smo(MT,3)) if int(y)%6==0 else smo(R_,1.6+ny+(int(y)%3==0)*.7),(6,a,0)),i))
    # ---- 치마 ----
    B0=HY+.2
    def rag(rp):
        def f(t,X,e,b):
            if t>.62 and vn(X*.9+7,t*9)>.60: return None
            return lit(smo(HAG,1.6+t)) if t>.8 and e<1 else smo(rp,.8+4*t-(1 if int(abs(X)*1.2)%3==1 else 0)-(.5 if b else 0))
        return f
    if G:   # 발목까지 흐르는 긴 드레스. (장수, 벌어짐, 폭, 마디, 색, 앞을 비우는 각도)
        COL=lambda i,m,k: HUE[int(i*6/m+k*3)%6]
        LAY=dict(red=((10,13,9,((10,0),(10,-4),(8,4),(5,12)),PD_,30),(9,28,8,((8,0),(8,-10),(5,8)),PT_,34),(8,50,7,((5,0),(4,-16)),PT_,0)),
         yellow=((10,12,8,((11,0),(11,-3),(9,0)),mixr(CREAM,SUN,.12),0),(10,27,7,((8,0),(8,-10)),PT_,0),(9,48,5,((5,0),(4,-16)),HONEY,0)),
         tree=((10,14,9,((10,0),(10,-4),(8,4)),PT_,0),),
         wither=((10,12,8,((11,0),(10,-4),(8,4)),PT_,0),(9,28,8,((9,0),(8,-10)),mixr(BLACK,HAG,.22),0),(7,50,6,((5,0),(3,-16)),mixr(BLACK,HAG,.45),0)),
         rainbow=((12,13,8,((11,0),(11,-3),(9,4)),None,0),(10,29,8,((8,0),(8,-9)),WHITE,0),(9,48,6,((5,0),(4,-14)),None,0)),
         rage=((10,14,9,((11,0),(10,-3),(9,2),(6,16)),NIGHT,26),(9,27,9,((9,0),(9,-8),(6,12)),BLOOD,38),(8,50,7,((5,0),(4,-16)),BLOOD,0)))[kind]
        for k,(m,t,w,sg,rp,op) in enumerate(LAY):
            for i in range(m):
                a=360/m*(i+(.5 if op else k*.5)); r_=4.1-k*.3; at=(pol(r_,a)[0],B0+.4+k*1.1,pol(r_,a)[1]*.86); sg2=sg
                if min(a,360-a)<op: sg2=sg[:1] if k==0 else sg[:1]
                if op and k<2 and len(sg2)>1 and min(a,360-a)<90: sg2=sg[:-1]
                sh=f'sk{k}{len(sg2)}'
                if kind=='wither': l=(i*5%4)-1; free(f'sk{k}{i}','body',at,(t+3*sn(i*2.4),a,0),w,(*sg2[:-1],(sg2[-1][0]+l,sg2[-1][1])),rag(rp),ROUND,False,.04+.01*(i%2),f'{sh}{l+1}',k,i)
                else: P(f'sk{k}{i}','body',at,(t,a,0),w,sg2,rp or COL(i,m,k),ROUND,(1.2,1.2,1.4)[k] if kind!='rage' else .6+.4*k,5.4 if kind!='red' else 4.8,False,.04+.01*(i%2),f'{sh}{int(i*6/m+k*3)%6 if rp is None else ""}',k,i,rim=kind in('red','yellow') or kind=='rage' and k==1)
        if kind=='yellow':
            for i in range(6): a=60*i+30; hp.append((s.blade(f'sl{i}','body',(pol(3.6,a)[0],B0+3,pol(3.6,a)[1]),(58,a,0),4,((6,0),),MOSS,POINT,'leaf',False,share='sl'),3,i))
        if kind=='tree':
            def slab(t,X,e,b): return smo(MOSS,3+t) if t>.86 and int(X+9)%3 else smo(BARK,1.6+2.6*vn(X*.7+5,t*3)+(1 if e<1 else 0)-(1 if int(abs(X)*1.3)%3==2 else 0))
            for i in range(8): a=45*i+22; free(f'sk1{i}','body',(pol(4,a)[0],B0+1.4,pol(4,a)[1]),(27,a,0),6,((9,0),(6,-8)),slab,lambda t:1 if t<.85 else .8,False,.05,'sk1',1,i)
            for i in range(8): a=45*i; hp.append((s.blade(f'sk2{i}','body',(pol(3.6,a)[0],B0+2.4,pol(3.6,a)[1]),(50,a,0),5,((6,0),),MOSS,POINT,'leaf',False,share='sk2'),2,i))
            for i,a in enumerate((-36,0,36)): posy(f'sq{i}','body',(pol(5.6,a)[0],B0+1.4,pol(5.6,a)[1]),(-18,a,0),5,BLOS,GD)
    elif kind=='red':
        for k,(m,t,w,sg,rp) in enumerate(((8,18,8,((7,0),(6,-6)),PD_),(7,38,9,((6,0),(6,-14)),PT_),(6,58,7,((4,0),(4,-18)),PT_)) if A else ((7,24,7,((4,0),(4,-6)),PD_),(7,46,7,((4,0),(3,-14)),PT_))):
            for i in range(m):
                a=360/m*(i+.5); 
                P(f'sk{k}{i}','body',(*pol(3.2,a)[:1],B0+k*.3,pol(3.2,a)[1]),(t+(12 if min(a,360-a)<50 else 0),a,0),w,sg,rp,ROUND,.6+.3*k,4.5 if A else 5,False,.04,f'sk{k}',k,i)
    elif kind=='yellow':
        for k,(m,t,w,sg,rp) in enumerate(((9,34,8,((7,0),(6,-20)),mixr(CREAM,SUN,.12)),(9,48,7,((5,0),(5,-22)),PT_)) if A else ((8,34,7,((4,0),(4,-20)),mixr(CREAM,P2,.25)),(8,52,6,((4,0),(2,-20)),PT_))):
            for i in range(m): a=360/m*i+k*20; P(f'sk{k}{i}','body',(pol(3,a)[0],B0+k*.5,pol(3,a)[1]),(t,a,0),w,sg,rp,ROUND,1.4,5.6,False,.04+.01*(i%2),f'sk{k}',k,i)
        for i in range(6): a=60*i+30; hp.append((s.blade(f'sl{i}','body',(pol(3.2,a)[0],B0+1,pol(3.2,a)[1]),(62,a,0),4,((5,0),),MOSS,POINT,'leaf',False,share='sl'),3,i))
    elif kind=='tree':
        def slab(t,X,e,b): return smo(MOSS,3+t) if t>.86 and int(X+9)%3 else smo(BARK,1.4+2.6*vn(X*.7+5,t*3)+(1 if e<1 else 0)-(1 if int(abs(X)*1.3)%3==2 else 0))
        for i in range(8 if A else 7): a=45*i+22 if A else 360/7*i; hp.append((s.blade(f'sk0{i}','body',(pol(3.6,a)[0],B0,pol(3.6,a)[1]),(26,a,0),7,((6,0),(4,-10)) if A else ((4,0),(3,-10)),soft(MOSS),POINT,'leaf',False,share='sk0'),0,i))
        for i in range(6): a=60*i; free(f'sk1{i}','body',(pol(4.2,a)[0],B0+.6,pol(4.2,a)[1]),(38,a,0),6,((7,0),) if A else ((5,0),),slab,lambda t:1 if t<.8 else .8,False,.05,'sk1',1,i)
    elif kind=='wither':
        for k,(m,t,w,sg,rp) in enumerate(((8,30,8,((7,0),(6,-12)),PT_),(7,50,7,((5,0),(4,-20)),mixr(BLACK,HAG,.35))) if A else ((8,34,7,((4,0),(4,-12)),PT_),(7,54,6,((4,0),(2,-16)),mixr(BLACK,HAG,.35)))):
            for i in range(m): a=360/m*i+k*20; l2=((sg[0][0]+(i*5%3)-1,0),sg[1]); free(f'sk{k}{i}','body',(pol(3.2,a)[0],B0+k*.5,pol(3.2,a)[1]),(t+4*sn(i*2.4),a,0),w,l2,rag(rp),ROUND,False,.04+.01*(i%2),f'sk{k}{i%3}',k,i)
    elif kind=='rainbow':
        for k,(m,t,w,sg) in enumerate(((12,30,7,((7,0),(6,-14))),(12,54,6,((5,0),(4,-20)))) if A else ((9,34,7,((4,0),(4,-14))),(9,56,5,((4,0),(2,-16))))):
            for i in range(m): a=360/m*i+k*15; c=int(i*6/m+k*3)%6; P(f'sk{k}{i}','body',(pol(3,a)[0],B0+k*.5,pol(3,a)[1]),(t,a,0),w,sg,HUE[c] if A else mixr(P2,HUE[c],.7),ROUND,1.2,5.6,False,.04+.01*(i%2),f'sk{k}{c}',k,i,rim=False)
    else:
        for k,(m,t,w,sg,rp) in enumerate(((9,20,8,((8,0),(8,-6),(6,16)),NIGHT),(8,38,9,((8,0),(8,-14)),BLOOD),(7,58,7,((5,0),(4,-20)),BLOOD)) if A else ((8,30,7,((4,0),(4,-8)),PD_),(7,52,7,((4,0),(3,-16)),PT_))):
            for i in range(m): a=360/m*i+k*20; P(f'sk{k}{i}','body',(pol(3.2,a)[0],B0+k*.4,pol(3.2,a)[1]),(t,a,0),w,sg,rp,ROUND,.6+.2*k,5,False,.04+.01*(i%2),f'sk{k}',k,i,rim=k==1 or not A)
    # ---- 어깨와 가슴 ----
    for q in(-1,1):
        at=(q*(ax+.2),ty-.2,0); g=f'ar{q}'
        if kind=='red':
            for k,(m,w,l,t) in enumerate(((5,6,5,52),(5,5,4,84)) if A else ((5,5,3,60),)):
                for i in range(m): a=72*i+36*k; P(f'sh{q}{k}{i}',g,(at[0]+pol(.8,a)[0],at[1]+.9*k,pol(.8,a)[1]),(t,a,0),w,((l,0),),PT_,ROUND,1.2,5.4,False,.04,f'sh{k}',5,i)
            if A: s.B(g,at[0]-1.5,at[1]+.2,-1.5,3,2,3,lambda x,y,z,nx,ny,*k: smo(ROSE,1.4+ny*2))
        elif kind in('yellow','rainbow','rage'):
            for i in range(4): a=90*i+45; P(f'sh{q}{i}',g,(at[0]+pol(1,a)[0],at[1],pol(1,a)[1]),(38,a,0),5,((4,0),),HUE[(i+(q>0)*3)%6] if kind=='rainbow' else CREAM if kind=='yellow' else PT_,ROUND,1.8,5.6,False,.05,f'sh{(i+(q>0)*3)%6 if kind=="rainbow" else 0}',5,i)
        elif kind=='tree':
            def stump(x,y,z,nx,ny,nz,i,j,c=at): return smo(RINGS,1.2+2.4*(math.hypot(x-c[0],z)*.9%1.6>.7)) if ny>0 else smo(BARK,1.4+2.4*vn(x*.8+z*.8,y*.2)-(1 if int(x*1.3+z+30)%3==0 else 0))
            w=7 if A else 5; s.G(f'st{q}',g,at,(0,0,q*-16)); s.B(f'st{q}',at[0]-w/2,at[1]-2.4,-w/2,w,4,w,stump); s.B(f'st{q}',at[0]-w/2-.5,at[1]+.6,-w/2-.5,w+1,1,w+1,lambda x,y,z,nx,ny,nz,i,j: None if ny>0 and max(abs(x-at[0]),abs(z))<w/2-1.4 else smo(MOSS,2.4+ny+(int(x*1.7+z*2.3+50)%3==0)),.02)
            if A: posy(f'ps{q}',f'st{q}',(at[0]+q*1.4,at[1]+2,-w/2-.6),(-20,-q*20,0),5,BLOS,GD)
        else:
            for i in range(4): a=90*i+45; free(f'sh{q}{i}',g,(at[0]+pol(1,a)[0],at[1],pol(1,a)[1]),(44+8*sn(i),a,0),5,((5,0),),rag(PT_),ROUND,False,.05,'sh',5,i)
            if q<0 and A:   # 한쪽만 길게 늘어진 소매
                for i in range(4): a=90*i; free(f'sv{i}',f'fo{q}',(q*ax+pol(1.4,a)[0],ty-2-AL,pol(1.4,a)[1]),(10,a,0),5,((7,0),),rag(PT_),lambda t:.8+.2*t,False,.05,'sv',5,i)
    if G and kind in('yellow','rainbow','rage'):   # 손목에서 넓게 퍼지는 소매
        for q in(-1,1):
            for i in range(4): a=90*i+45; P(f'sv{q}{i}',f'fo{q}',(q*ax+pol(1.6,a)[0],ty-2-AL,pol(1.6,a)[1]),(17,a,0),5,((7,0),),dict(yellow=CREAM,rainbow=HUE[(i+(q>0)*3)%6],rage=BLOOD)[kind],ROUND,1.4,5.4,False,.05,f'sv{(i+(q>0)*3)%6 if kind=="rainbow" else 0}',5,i)
    if kind=='yellow': 
        for i in range(8): a=45*i; hp.append((s.blade(f'co{i}','body',(pol(2,a)[0],ty-.6,pol(2,a)[1]),(68,a,0),4,((4,0),),MOSS,POINT,'leaf',False,share='co'),5,i))
    if kind=='rage':
        for i in range(7): a=-84+28*i+180; P(f'co{i}','body',(pol(2.6,a)[0],ty-2,pol(2.6,a)[1]),(-24,a,0),5,((6,0),(3,-16)) if A else ((5,0),),PT_,ROUND,.6,5.2,True,.04,'co',5,i)
    if kind=='rainbow' and A:
        for q in(-1,1): ch.append((s.chain(f'rb{q}_','body',(q*2.4,HY+1,3.4),((6,14,q*14),(6,-6,q*4),(6,-8,-q*6),(5,10,0)),(3,3,3,2),lambda x,y,z,nx,ny,nz,i,j: smo(HUE[int(y+40)//2%6],2.6),d=0),q+1)); 
        posy('bw','body',(0,HY+1,-4),(0,0,0),7,HUE[4],GD,6)
    # ---- 머리 ----
    s.G('head','body',(0,ty,0)); (s.B('head',-HW/2,hy+4,-HD/2,HW,8,HD,skn,-.02),s.B('head',-4.5,hy+2,-HD/2,9,3,HD-1,skn,-.04),s.B('head',-2.5,hy+.3,-HD/2,5,2,HD-3,skn,-.06)) if G else (s.B('head',-HW/2,hy+4.6,-HD/2,HW,HH-5,HD,skn,-.02),s.B('head',-6,hy+2.4,-HD/2,12,3,HD-1,skn,-.04),s.B('head',-4,hy+.4,-HD/2,8,3,HD-3,skn,-.06))
    fc={}
    pal=dict(K=rgb('#'+brow),D=lit(rgb('#'+eye[0])) if kind in('rage','wither') else rgb('#'+eye[0]),M=lit(rgb('#'+eye[1])),L=lit(rgb('#'+eye[2])),W=lit(rgb('#ffffff')),S=rgb('#fff4f4'),w=rgb('#ffffff'),p=rgb('#ff9cac') if kind!='wither' else rgb('#c088b4'),m=rgb('#c04860'),n=rgb('#f88c98'),T=lit(rgb('#8cd8ff')))
    if kind=='tree': pal['p']=rgb('#e89c78')
    base=BASEF[kind]
    ns=tuple(dict.fromkeys((base,'happy','shut','brave' if base!='angry' else 'smile','cry','hurt'))); fc=dict.fromkeys(ns,1); F3.build(s,'head',kind,'grown' if G else 'kid',(0,hy+(11 if G else 12),-HD/2),ns,lambda i:(mixr(HAIR,HUE[i%6],.85) if kind=='rainbow' else HR_))
    def capc(f,i,j,w,h):
        x=i+.5-w/2; v=2.6+1.1*sn(x*1.9)+.5*sn(x*.7+1)
        if f=='north' and j>1+(int(abs(x)*1.1)%3==0)+(abs(x)>HW/2-1.5)*(5 if G else 2): return None
        if f in('east','west'):
            b=i if f=='east' else w-1-i   # 뒤에서 앞으로
            if b>5 and j>3+(12-b)*.9: return None
        if f=='down': return None
        if kind=='rainbow': return smo(mixr(HAIR,HUE[int((x+w/2)/w*6)%6],.5 if A else .3),v)
        if kind=='tree': v+=(int(x*2+j*3)%5==0)*1.2
        return smo(HR_,v-(j/h)*1.1)
    s.k+=1; s.m.C('cap','head',(-HW/2,hy,-HD/2),(HW,HH,HD),capc,.5)
    rr=lambda a,q=1: q*min((HW/2+.6)/max(abs(sn(rad(a)))*1.0,abs(cs(rad(a)))*1.12),HW/2+1.8); hat=lambda a,y,q=1:(-rr(a,q)*sn(rad(a)),y,-rr(a,q)*cs(rad(a)))
    leafhair=kind=='tree'; HS=POINT if leafhair else ROUND; hue=lambda i: mixr(HAIR,HUE[i%6],.85 if A else .55) if kind=='rainbow' else HR_ 
    tint=lambda i: f'{i%6}' if kind=='rainbow' else ''
    # 앞머리
    fr=((-68,9),(-36,3),(-10,2),(20,3),(62,8)) if G else ((-52,5),(-27,4),(0,3),(27,4),(52,5))
    fr=()   # 앞머리는 face3d.fringe가 만든다
    for i,(a,l) in enumerate(fr):
        if kind=='wither' and a<=-27: l=(12 if a<-40 else 10) if G else 8 if a<-40 else 9   # 한쪽 눈을 가린다
        P(f'fr{i}','head',hat(a,top+.7),(10,a,(i-2)*6),7,((l,0),),hue(i),HS,1.6,5.2,False,.06+.02*(i%2),f'fr{l}{tint(i)}',3,i,rim=False)
    LOCK=dict(red=((5,0),(4,-8)),yellow=((6,0),(6,6)),tree=((5,0),(3,-10)),wither=((6,0),(4,-10)),rainbow=((6,0),(7,-6)),rage=((7,0),(8,-6)))[kind]
    if G: LOCK=dict(red=((8,0),(7,-6),(5,8)),yellow=((9,0),(9,-4),(7,10)),tree=((8,0),(8,-6)),wither=((9,0),(8,-8)),rainbow=((9,0),(9,-4),(8,8)),rage=((10,0),(10,-4),(8,6)))[kind]
    if not A: LOCK=((5,0),(3,-10))
    if G: s.G('lockw','head',(0,top-1,0))   # 날 때 긴 머리를 뒤로 날리는 뼈
    bud=mon and not G and kind!='tree'   # 사람 머리카락 대신 얼굴을 감싸는 장미 꽃잎 두건
    for q in() if bud else(-1,1): P(f'lk{q}','lockw' if G else 'head',hat(66*q,top-.6),(5,66*q,0),5,LOCK,hue(1 if q<0 else 4),HS,1.2,5.4,False,.09,'lk'+tint(1 if q<0 else 4),4,q+1,rim=kind=='rage')
    BK=dict(red=(7,((6,0),(5,-10))),yellow=(8,((8,0),(8,-6),(5,16))),tree=(8,((6,0),(5,-16))),wither=(8,((7,0),(7,-10))),rainbow=(9,((8,0),(9,-6),(7,14))),rage=(9,((7,0),(9,14),(8,16))))[kind]
    if G: BK=dict(red=(8,((8,0),(9,-8),(7,8))),yellow=(9,((9,0),(10,-6),(10,2),(8,14))),tree=(9,((9,0),(10,-6),(9,2),(6,10))),wither=(9,((9,0),(10,-6),(10,0))),rainbow=(10,((10,0),(11,-5),(11,0),(9,6),(7,16))),rage=(10,((10,0),(12,-4),(12,0),(10,4),(8,16))))[kind]
    if not A: BK=(7,((6,0),(6,-10)))
    m,sg=BK
    if bud and kind!='rage':   # 네모난 뒤통수를 덮는 꽃받침
        for i in range(6): s.G(f'cx{i}z','head',(0,hy+6,HD/2+.9),(0,0,60*i+30)); hp.append((s.blade(f'cx{i}',f'cx{i}z',(0,hy+6,HD/2+.9+.12*(i%2)),(9,0,0),7,((9,0),),LEAF,ROUND,'leaf',True,1.4,5,share='cx'),5,i))
        s.B('head',-1.5,hy+4.5,HD/2+.6,3,3,2,lambda *k: smo(STEM,3))
    if bud and kind not in('yellow','rage'):
        HC=dict(red=(ROSD,PT_,ROSE),wither=(BLACK,mixr(BLACK,HAG,.25),mixr(BLACK,HAG,.45))).get(kind)
        s.G('hood','head',(0,hy+6,0),(-4,0,0))
        for k,(m_,w,l,t,z,r) in enumerate(((9,10,11 if A else 9,-6,4.6,5),(9,9,9 if A else 7,-26,2.4,5.6),(9,8,6 if A else 5,-46,-.6,6.2))):
            for i in range(m_): a=360/m_*(i+.5*(k%2)); s.G(f'hz{k}{i}','hood',(0,hy+6,z),(0,0,a)); petal(s,f'hd{k}{i}',f'hz{k}{i}',(0,hy+6+r,z),(t,0,0),w,((l,0),),mixr(P2 if not A else WHITE,HUE[(i+k*2)%6],.8) if kind=='rainbow' else soft(HC[k]) if kind=='wither' else HC[k] if A else PT_,ROUND,.8+.6*k,5.2,True,.04+.01*(i%2),f'hd{k}'+(str((i+k*2)%6) if kind=='rainbow' else '')); hp.append(([f'hd{k}{i}'],3+k,i))
    for i in range(0 if bud else m):
        a=180-88+176/(m-1)*i
        if kind=='wither': free(f'bk{i}','lockw' if G else 'head',hat(a,top-1),(8+6*sn(i*2),a,0),8,(*sg[:-1],(sg[-1][0]+(i*3%4)-1,sg[-1][1])),rag(HR_),ROUND,False,.05+.02*(i%2),f'bk{i%2}{i*3%4}',4,i)
        else: P(f'bk{i}','lockw' if G else 'head',hat(a,top-1),(10,a,0),7,sg,hue(i),HS,1,5.4,False,.05+.02*(i%2),'bk'+tint(i),4,i,rim=kind in('rage',))
    # ---- 저마다의 머리 장식 ----
    if kind=='red':
        rosy('ro','head',(HW/2+.8,top-1.5,-3),(-8,-52,0),((6,6,5,-16),(5,5,4,-38),(3,4,3,-62)) if A else ((5,5,4,-20),(4,4,3,-50)),ROSE)
        for q in(-1,1): hp.append((s.blade(f'rl{q}','ro',(HW/2+.8,top-1.5,-2.6),(-12,0,120+q*34),4,((6,0),),CO,POINT,'leaf',True,share='rl'),5,q))
        # 높이 묶은 꽃잎 머리
        s.G('tail','lockw' if G else 'head',(0,top-.5,5),(10,0,0))
        for i in range(0 if bud else 5 if A else 3): a=180+(i-2 if A else i-1)*17; P(f'tl{i}','tail',(pol(1,a)[0],top,5+pol(1,a)[1]),(-46-7*(i%2),a,0),7,((7,0),(10,-74),(12,-42),(12,-2),(10,4),(7,14)) if G else ((6,0),(8,-62),(8,-36),(7,16)) if A else ((5,0),(5,-60)),ROSE if A else PT_,ROUND,1,5.4,True,.05+.01*i,'tl',6,i)
        if not bud: s.B('tail',-1.5,top-.4,3.6,3,2,3,lambda *k: smo(GD,2.6))
        if A and not bud:
            for i in range(5): a=-50+25*i; c=(1,2,4,2,1)[i]; s.G(f'cw{i}','head',hat(a,top),(-8,a,0)); s.B(f'cw{i}',hat(a,top)[0]-1,top-.5,hat(a,top)[2]-.6,2,c+1,1,lambda x,y,z,*k: (lit(smo(GD,3)) if y>top+c-.6 else smo(GD,1.6+(y-top)*.3)) if G else lit(smo(GD,2.4+(y-top)*.4)))
    if kind=='yellow':
        # 얼굴을 두르는 해바라기 관
        zc=1.2; s.G('halo','head',(0,hy+6,zc),(-5,0,0)); n1=12 if A else 10; OR=ramp('a84808 d07010 f09018 ffac30 ffc458 ffdc88 fff0c0')
        for k in range(2 if A else 1):
            for i in range(n1):
                a=(i+.5*k)*360/n1
                if 158<a<202: continue
                r_=8.6 if 40<a<140 or 220<a<320 else 7.6; s.G(f'ha{k}{i}z','halo',(0,hy+6,zc+k*.8),(0,0,a)); P(f'ha{k}{i}',f'ha{k}{i}z',(0,hy+6+r_,zc+k*.8),(8-14*k,0,0),7 if k==0 else 6,((6,0),(4,-22)) if A and k==0 else ((9,0),) if A else ((5,0),),(SUN if A else soft(SUN,.6)) if k==0 else OR,SLIM if k else POINT,1.4,4.8,True,.04+.012*(i%2),f'ha{k}',7+k,i,rim=False)
        def seeds(f,i,j,w,h):
            if f in('north','south'):
                X,Y=i+.5-w/2,j+.5-h/2; rq=math.hypot(X,Y); return None if rq>w/2+.3 else smo(SEED,1+((i*3+j*5)%4)*.8+(1 if rq>w/2-1 else 0))
            q=i if f in('up','down') else j; return smo(SEED,2) if w*.3<q<w*.7 else None
        s.k+=1; s.m.C('disc','halo',(-10,hy-4,zc-.6),(20,20,2),seeds,.02)
        posy('ps','head',(-HW/2-.8,top-2.4,-4),(0,50,0),6,BLOS,GD)
        if A:
            for q in(-1,1): s.G(f'bl{q}','head',(q*6,hy-.4,-4.6)); s.B(f'bl{q}',q*6-1,hy-1.4,-5.6,2,2,2,lambda *k: lit(smo(GD,3)))
    if kind=='tree':
        def bk_(x,y,z,nx,ny,nz,i,j): return smo(BARK,2+ny+2.2*vn(x*1.1+z,y*.4,z)-(.8 if int(y*1.2)%4==0 else 0))
        s.B('head',-HW/2-.5,top-2.6,-HD/2-.8,HW+1,2,HD+1,bk_,.15)
        for q in(-1,1):
            s.G(f'an{q}','head',(q*5,top-.5,0),(0,0,-q*34)); s.B(f'an{q}',q*5-1.5,top-1,-1.5,3,7 if A else 5,3,bk_)
            y1=top+(5.6 if A else 3.6); s.G(f'an{q}b',f'an{q}',(q*5,y1,0),(-8,0,q*30)); s.B(f'an{q}b',q*5-1,y1,-1,2,8 if A else 4,2,bk_)
            s.G(f'an{q}c',f'an{q}',(q*5,top+3,0),(-10,0,-q*44)); s.B(f'an{q}c',q*5-1,top+3,-1,2,6 if A else 4,2,bk_)
            tips=[(f'an{q}b',y1+(8 if A else 4)),(f'an{q}c',top+(9 if A else 7))]
            if A: s.G(f'an{q}d',f'an{q}b',(q*5,y1+4,0),(0,0,q*42)); s.B(f'an{q}d',q*5-.5,y1+4,-.5,1,5,1,bk_)
            for j,(g,y) in enumerate(tips):
                w=4; s.G(f'lb{q}{j}',g,(q*5,y,0),(0,20*q,-q*8)); s.B(f'lb{q}{j}',q*5-w/2,y-2,-w/2,w,w-1,w,lambda x,y,z,nx,ny,nz,i,j: smo(soft(MOSS),2+ny*1.3+2*vn(x*.9,y*.9,z*.9)))
                for l_ in range(6 if A else 4): a=l_*(60 if A else 90)+20*j; hp.append((s.blade(f'le{q}{j}{l_}',f'lb{q}{j}',(q*5+pol(1.4,a)[0],y,pol(1.4,a)[1]),(-62-14*(l_%2),a,0),4,((5,0),),soft(MOSS),POINT,'leaf',True,1.4,4,share='le'),5,l_))
                if A or j==0: posy(f'bp{q}{j}',f'lb{q}{j}',(q*5+q*.8,y+.6,-w/2-.4),(-14,0,0),5,BLOS,GD)
    if kind=='wither':
        # 삐딱하게 눌러쓴 시든 장미 봉오리. 끝이 축 늘어진다
        s.G('hat','head',(-2.4,top-.6,0),(4,-18,20 if A else 12)); 
        for i in range(8): a=45*i; free(f'hb{i}','hat',(-2.4+pol(5,a)[0],top+.4,pol(5,a)[1]),(-104+9*sn(i*2.3),a,0),7,((5,0),(3,-26)) if A else ((4,0),),rag(BLACK if i%2 else mixr(BLACK,HAG,.3)),ROUND,True,.04+.01*(i%2),f'hb{i%2}',5,i)
        y=top; par='hat'; hc=[]
        for j,(w,l,rx,rz) in enumerate(((10,4,0,0),(8,4,4,14),(6,4,8,30),(4,4,10,40),(2,4,6,30)) if A else ((9,3,0,0),(7,3,4,14),(4,3,8,34))):
            g=s.G(f'hc{j}',par,(-2.4,y,0),(rx,0,rz)); s.B(g,-2.4-w/2,y-.4,-w/2,w,l+1,w,lambda x,yy,z,nx,ny,nz,i,jj,j=j: lit(smo(HAG,2.6)) if j==0 and yy<top+1.6 and int(x+z+30)%4 else smo(BLACK,1.2+ny*.8+1.2*(sn((x+z)*1.4+yy*.9)>.3)+.3*j),.03*(j%2)); hc.append(g); par=g; y+=l
        rosy('hr',hc[-1],(-2.4,y+.4,0),(-90,0,0),((5,4,4,-30),(4,3,3,-60)),mixr(BLACK,HAG,.5),HAG); ch.append((hc[1:],3))
        # 심술궂은 덩굴 꼬리
        if A: tl=s.chain('dt','body',(0,HY,3),((6,-70,0),(6,40,14),(6,50,14),(5,44,10)),(2,2,1,1),lambda x,y,z,nx,ny,nz,i,j: smo(DRY,1.6+(int(y)%3==0)+ny)); ch.append((tl,1)); e=s.m.groups[-1]['pivot']; rosy('dr',tl[-1],(e[0],e[1]-5,e[2]),(90,0,0),((5,4,3,-30),),mixr(BLACK,HAG,.5),HAG)
    if kind=='rainbow':
        for i in range(7): a=-96+32*i; c=i%6; h=hat(a,top+.6,1.02); posy(f'cr{i}','head',h,(-24,a,0),6 if i%2 else 7,HUE[c],GD if c!=2 else BLOS)
        if A:
            for i in range(6): a=180-75+30*i; h=hat(a,top-.4,.9); hp.append((s.blade(f'cl{i}','head',h,(-62,a,0),4,((5,0),),CO,POINT,'leaf',True,share='cl'),5,i))
    if kind=='rage':
        for i in range(7 if A else 5): a=(-72+24*i) if A else (-50+25*i); c=((2,3,5,7,5,3,2) if A else (1,2,4,2,1))[i]; h=hat(a,top,1.02); s.G(f'cw{i}','head',h,(-10,a,0)); s.B(f'cw{i}',h[0]-1,top-1,h[2]-.6,2,c+1,1,lambda x,y,z,*k: (smo(GD,1.5+(y-top)*.25) if G else lit(smo(GD,2+(y-top)*.35))) if y<top+c-1 else lit(rgb('#ff3040')))
        # 뒤에 피어난 핏빛 꽃
        s.G('halo','head' if not A else 'body',(0,hy+6,6)); RG=((9,11,((9,0),(9,-10),(6,-14)),24),(8,8,((8,0),(6,-14)),14)) if A else ((7,7,((7,0),(4,-14)),20),)
        for k,(m,w,sg,t) in enumerate(RG):
            for i in range(m): a=(i-(m-1)/2)*(268/m); s.G(f'ha{k}{i}z','halo',(0,hy+6,6+1.4-k*.8),(0,0,a)); P(f'ha{k}{i}',f'ha{k}{i}z',(0,hy+10,6+1.4-k*.8),(t,0,0),w,sg,BLOOD if A else PT_,ROUND,.5+k*.8,4.6+k*.5,True,.04+.02*(i%2),f'ha{k}',7+k,i)
    if mon:   # 옆으로 뻗은 잎 귀와 머리 꼭대기의 떡잎
        for q in(-1,1): hp.append((s.blade(f'er{q}','head',(q*(HW/2-.2),hy+HH*.62,.6),(-14,0,-q*98),7,((6,0),(6 if A else 4,-8,q*16)),LEAF,POINT,'leaf',True,2,5.8,share='er'),5,q))
        L_=7 if G else 5 if A else 4; vt=s.chain('vt','body',(0,HY,2.6),((L_,-62,0),(L_,-18,8),(L_,-34,-8),(L_,-26,0)),(2,2,2,1),stem,(0,0,0)); ch.append((vt,0))
        e=vt[-1]; TE=(0,HY-4*L_,2.6)
        if kind=='tree':
            for i in range(5): hp.append((s.blade(f'vr{i}',e,TE,(-28,72*i,0),6,((4,0),(4,-14)),LEAF,ROUND,'leaf',False,share='vr'),5,i))
            posy('vp',e,(0,TE[1]-1.5,TE[2]),(90,0,0),6,BLOS,GD)
        elif kind=='yellow': rosy('vr',e,TE,(90,0,0),((9,4,5,-6),(8,3,4,-30)),SUN,SEED)
        elif kind=='rainbow':
            s.G('vr',e,TE,(90,0,0))
            for i in range(6): s.G(f'vr{i}z','vr',TE,(0,0,60*i)); petal(s,f'vr{i}',f'vr{i}z',(0,TE[1]+.6,TE[2]),(-14,0,0),5,((5,0),),HUE[i],ROUND,1.4,5.4,True,.03+.01*(i%2),f'vr{i}')
            s.B('vr',-1.5,TE[1]-1.5,TE[2]-2,3,3,3,lambda *q:lit(smo(GD,4)))
        else: rosy('vr',e,TE,(90,0,0),((5,5,4,-20),(4,4,3,-50)),dict(red=ROSE,wither=mixr(BLACK,HAG,.4),rage=BLOOD)[kind],HAG if kind=='wither' else None)
        if A<2:
            for q in(-1,1): hp.append((s.blade(f'sp{q}','head',(0,top,0),(-10,0,-q*38),5,((4,0),(4,-8,-q*26)),LEAF,ROUND,'leaf',True,2,5.8,share='sp'),5,q))
    # ---- 날개. 청소년은 작은 싹 날개 ----
    WG=dict(red=((38,6,((9,0),(9,-8),(7,-12))),(74,6,((8,0),(8,-8),(6,-12))),(112,5,((6,0),(6,-10)))),yellow=((58,10,((7,0),(8,-10))),(108,8,((5,0),(6,-12)))),tree=((46,10,((8,0),(9,-10),(6,-12))),(92,10,((7,0),(8,-10),(5,-12)))),wither=((50,11,((9,0),(9,-6),(6,-10))),(98,9,((7,0),(8,-8)))),rainbow=((48,13,((9,0),(10,-8),(8,-10))),(112,11,((7,0),(9,-10)))),rage=())[kind] if A else ((62,6,((5,0),(5,-10))),(100,5,((4,0),(3,-10))))
    if G: WG=tuple((ro,w+2,tuple((round(l*1.4),b) for l,b in sg)) for ro,w,sg in WG)
    def wing(i):
        if kind=='tree': return lambda t,X,e,b: smo(MOSS if A else soft(MOSS),5.4) if abs(X)<.7 else smo(soft(MOSS),1.4+3.2*t+(.5 if X<0 else 0)-(1.1 if int(abs(X)*.9+t*22)%4==0 else 0)-(.8 if e<1 else 0))
        if kind=='wither': return lambda t,X,e,b: None if t>.3 and vn(X*.55+i*9+4,t*7)>.70 or t>.82 and vn(X*1.3,t*30)>.45 else lit(smo(HAG,2+t)) if t>.3 and e<1 or abs(math.hypot(X-1,(t-.62)*16)-2.2)<.7 else smo(BLACK,.8+3.4*t+(1.4 if abs(X)<.7 or abs(abs(X)-t*4)<.45 else 0))
        if kind=='rainbow': return lambda t,X,e,b: smo(WHITE,5) if e<1 else lit(rgb('#fffbe0')) if math.hypot(X,(t-.72)*18)<1.5 else smo(HUE[int(clamp(0,5,t*6.6-.4+abs(X)*.09))],2.4+1.6*(e<2.4)+(.9 if abs(X)<.6 or abs(abs(X)-t*4.4)<.4 else 0))
        if kind=='yellow': return lambda t,X,e,b: smo(SUN,3) if e<1 else smo(CREAM,3+2*t-(1.6 if abs(X)<.6 or abs(abs(X)-t*4)<.45 else 0))
        return lambda t,X,e,b: smo(CM.RIM,1+2*t) if e<1 and t>.1 else smo(PT_,.8+4*t+(.8 if abs(X)<.6 else 0)-(.7 if int(abs(X)*1.1+.4)%3==1 else 0))
    wb=(ty-(4 if G else 2),3.4)
    for q in(-1,1):
        s.G(f'wr{q}','body',(q*1.4,*wb))
        for i,(ro,w,sg) in enumerate(WG):
            if kind=='wither' and A and q>0 and i==0: sg=((11,0),(6,-6)) if G else ((8,0),(5,-6)); 
            s.G(f'wg{q}{i}z',f'wr{q}',(q*1.4,wb[0],wb[1]+.2+i*.4),(0,-q*20,-q*ro)); free(f'wg{q}{i}',f'wg{q}{i}z',(q*1.4,wb[0]+1.4,wb[1]+.2+i*.4),(8,0,0),w,sg,wing(i),dict(red=SLIM,tree=POINT).get(kind,ROUND),True,.04,f'wg{i}{len(sg)}{q if kind=="wither" else 0}',9,i*2)
    # ---- 손에 든 것 ----
    hand=lambda q:(q*ax,ty-2*AL,0); hx,hyy,_=hand(1)
    if A and kind in('red','yellow','wither','rainbow'):
        s.G('wp','fo1',(hx,hyy,0),(-80,0,0))
        if kind=='red':
            s.B('wp',hx-1,hyy-5,-1,2,6,2,lambda x,y,z,*k: smo(CO,1.6+(int(y)%2)))
            for i in range(6): a=60*i; petal(s,f'hg{i}','wp',(hx+pol(.8,a)[0],hyy+1,pol(.8,a)[1]),(-66,a,0),4,((4,0),),ROSE,ROUND,1.4,5.4,True,.03,'hg')
            def bl(f,i,j,w,h):
                t=(h-1-j+.5)/h; X=abs(i+.5-w/2); hw=(2.4 if t<.16 else 1.9 if t<.8 else 1.9*(1-(t-.8)/.2)+.35); 
                if f not in('north','south'): return smo(SNOW,3)
                return None if X>hw else lit(rgb('#ff8c9c')) if X<.6 and t<.86 else smo(CO,3) if t<.16 else smo(STL,2.4+2*t+(X>1))
            s.k+=1; s.m.C('blade','wp',(hx-2,hyy+1.4,-.5),(4,27 if G else 19,1),bl,-.1)
        if kind=='yellow':
            hy0,hyy=hyy,hyy+(9 if G else 0); s.B('wp',hx-1,hy0-(16 if G else 11),-1,2,hyy-hy0+(31 if G else 26),2,lambda x,y,z,nx,ny,nz,i,j: smo(MOSS,1.8+(int(y+40)%5==0)*1.4+ny)); hp.append((s.blade('wl1','wp',(hx,hyy+5,0),(-50,90,0),5,((4,0),(4,-30)),MOSS,ROUND,'leaf',True,share='wl'),6,1)); hp.append((s.blade('wl2','wp',(hx,hyy+8,0),(-50,-90,0),5,((4,0),(4,-30)),MOSS,ROUND,'leaf',True,share='wl'),6,2))
            s.G('sf','wp',(hx,hyy+18,0),(-12,0,0))
            for i in range(12): s.G(f'sf{i}z','sf',(hx,hyy+18,-.6),(0,0,30*i)); petal(s,f'sf{i}',f'sf{i}z',(hx,hyy+20.4,-.6+.3*(i%2)),(-10-6*(i%2),0,0),4,((6,0),),SUN,SLIM,1.4,5.2,True,.03,'sf',False)
            s.k+=1; s.m.C('sfd','sf',(hx-3.5,hyy+14.5,-1.6),(7,7,2),lambda f,i,j,w,h: None if f in('north','south') and math.hypot(i-3,j-3)>3.7 else lit(smo(GD,3)) if f=='north' and math.hypot(i-3,j-3)<1.2 else smo(SEED,1.4+((i*3+j*5)%4)*.7))
        if kind=='wither':
            par='wp'; y=hyy-(13 if G else 9)
            for j,(l,r) in enumerate(((14,0),(14,6),(10,-10)) if G else ((10,0),(10,6),(8,-10))): g=s.G(f'wh{j}',par,(hx,y,0),(r if j else 0,0,0)); s.B(g,hx-1,y,-1,2,l+1,2,lambda x,y,z,nx,ny,nz,i,j: smo(DRY,1.6+ny+2*vn(x+z,y*.4)),.02*(j%2)); par=g; y+=l
            for i,(yy,a) in enumerate(((hyy-3,40),(hyy+6,200))): hp.append((s.blade(f'wl{i}',f'wh{0 if i==0 else 1}',(hx,yy,0),(-50,a,0),4,((5,0),),DRY,POINT,'torn',True),6,i))
            # 검은 꽃잎 석 장이 이어진 낫날
            y0_=y-1
            s.G('sb',par,(hx,y-1,0),(-84,0,0)); rosy('sr',par,(hx+1.2,y-1,0),(0,-90,0),((5,4,3,-24),(4,3,2,-54)),mixr(BLACK,HAG,.5),HAG)
            p='sb'; yy=y-1
            for j,(l,w) in enumerate(((12,9),(10,7),(9,5)) if G else ((9,7),(8,6),(7,4))):
                g=s.G(f'sb{j}',p,(hx,yy,0),(0 if j==0 else -26,0,0))
                def fn(f,i,jj,D,h,j=j,w=w):
                    if f not in('east','west'): return None
                    t=(j*8+h-1-jj)/24; X=(i if f=='east' else D-1-i); lim=w*(1-.55*(jj<1)-.0); return lit(smo(HAG,2+t*2)) if X>=D-1 else smo(BLACK,2+2*t+(X%2)*.8)
                s.k+=1; s.m.C(f'sbc{j}',g,(hx,yy-.3,-w/2),(0,l+1,w),fn,.03); p=g; yy+=l
        if kind=='rainbow':
            hyy+=6*G; s.B('wp',hx-.5,hyy-4-6*G,-.5,1,15+6*G,1,lambda x,y,z,*k: smo(WHITE,4) if int(y+40)%4 else smo(GD,3),.1); s.G('sf','wp',(hx,hyy+13,0))
            for i in range(6): s.G(f'sf{i}z','sf',(hx,hyy+13,0),(0,0,60*i)); petal(s,f'sf{i}',f'sf{i}z',(hx,hyy+14,0),(-8,0,0),4,((6,0),),HUE[i],TEAR,1.6,5.6,True,.03,f'sf{i}',False)
            s.B('sf',hx-1.5,hyy+11.5,-1.5,3,3,3,lambda *k: lit(smo(GD,4)))
    if kind=='tree':
        lx=-ax; w=17 if G else 15 if A else 9; h=23 if G else 17 if A else 10; cy=ty-2-AL*1.7; zf=-aw/2-2.2; s.G('sd','fo-1',(lx,cy,zf+1.6))
        def shd(f,i,j,W_,H):
            if f in('north','south'):
                X,Y=(i+.5-W_/2)/(W_/2),(j+.5-H/2)/(H/2); r=math.hypot(X,Y*(1 if Y<0 else .96)); 
                if r>1.02: return None
                if r>.84: return smo(BARK,1.6+2.2*vn(i*.7,j*.7))
                a=.5*math.hypot(X*W_/2,Y*H/2)+.5*max(abs(X*W_/2),abs(Y*H/2))+.6; heart=abs(X*W_/2)+abs(Y*H/2+.4)
                if f=='north' and A and vn(X*3+7,Y*3+2)>.72: return smo(MOSS,3)
                return smo(RINGS,1.2+2.6*(a%2.4>1.2))
            q=i if f in('up','down') else j; Q=W_ if f in('up','down') else H; return smo(BARK,2) if Q*.3<q+.5<Q*.7 else None
        s.k+=1; s.m.C('shield','sd',(lx-w/2+.5 if w%2 else lx-w/2,cy-h/2,zf),(w,h,2),shd,.02)
        if A:
            hp.append((s.blade('sv1','sd',(lx-1,cy+6,zf-.4),(-30,0,40),5,((4,0),(3,-30)),MOSS,ROUND,'leaf',True,share='sv'),6,1)); hp.append((s.blade('sv2','sd',(lx+1,cy+6,zf-.4),(-30,0,-30),5,((4,0),(3,-30)),MOSS,ROUND,'leaf',True,share='sv'),6,2)); posy('sp','sd',(lx,cy+5.4,zf-.8),(0,0,0),7,BLOS,GD)
    # ---- 어른 뒤에 솜씨가 늘 때마다 더해지는 꾸밈. r1 숙련, r2 달인, r3 명인. 아직 안 된 것은 그 뼈의 크기를 0으로 둔다 ----
    if G:
        s.G('r1','body',(0,ty,0)); by=HY+10
        gilt=lambda rp:(lambda t,X,e,b: lit(smo(MT if kind!='wither' else HAG,3)) if e<1 and t>.12 else smo(rp,1.2+3.4*t+(.8 if abs(X)<.6 else 0)))
        if kind=='red':   # 왼쪽 어깨에 걸친 꽃잎 망토
            for i,(x,z,a) in enumerate(((-5.6,-2.6,40),(-7.2,.6,88),(-5.4,3.4,140))): free(f'r1c{i}','r1',(x,ty+.6,z),(26-5*i,a,0),8,((8,0),(9,-10),(6,-8)),gilt(ROSD),ROUND,False,.05,'r1c',7,i)
        if kind=='yellow':
            for q in(-1,1): rosy(f'r1s{q}','r1',(q*(ax+1.4),ty+1,-2.6),(8,-q*26,0),((8,4,5,-10),),HONEY,SEED)
        if kind=='tree':
            for q in(-1,1):
                s.G(f'r1b{q}','r1',(q*(ax+.6),ty+.6,0),(0,0,-q*14)); s.B(f'r1b{q}',q*(ax+.6)-3,ty-.6,-3,6,4,6,lambda x,y,z,nx,ny,nz,i,j: smo(MOSS,2+ny*1.3+2*vn(x*.9,y*.9,z*.9)))
                for j in range(3): free(f'r1l{q}{j}',f'r1b{q}',(q*(ax+2.4),ty+1,-2+2*j),(0,0,-q*(96+10*j)),5,((6,0),),lambda t,X,e,b: smo(MOSS,2+3*t),POINT,True,.03,'r1l',7,j)
                posy(f'r1p{q}',f'r1b{q}',(q*(ax+.6),ty+2,-3.5),(-16,0,0),5,BLOS,GD)
        if kind=='wither':   # 목 뒤로 선 검은 꽃잎 깃
            for i in range(5): a=(i-2)*36; free(f'r1c{i}','r1',(4.4*sn(rad(a)),ty-.4,3*cs(rad(a))),(40,a,0),8,((8,0),(7,14)),gilt(BLACK),ROUND,True,.04,'r1c',7,i)
        if kind=='rainbow':   # 허리 뒤로 날리는 여섯 빛깔 띠
            for i in range(6): free(f'r1c{i}','r1',((i-2.5)*2,HY+3,2.6),(16,0,(i-2.5)*17),3,((10,0),(10,-8),(9,6)),lambda t,X,e,b,i=i: smo(HUE[i],2+2.6*t),SLIM if 0 else ROUND,False,.03,f'r1c{i}',7,i)
        if kind=='rage':
            for q in(-1,1):
                for j in range(3): free(f'r1c{q}{j}','r1',(q*(ax-1+j*.4),ty+1.8-j*1.6,-1.4-j*.3),(0,0,-q*(62+24*j)),8,((9,0),(5,0)),gilt(BLOOD),ROUND,True,.05,'r1c',7,j)
        if kind=='yellow':   # 해바라기 관 바깥의 긴 햇살
            s.G('r2','head',(0,hy+6,3.4))
            for i in range(9): a=(i-4)*30; s.G(f'r2z{i}','r2',(0,hy+6,3.4),(0,0,a)); free(f'r2r{i}',f'r2z{i}',(0,hy+15,3.4),(8,0,0),4,((9 if i%2==0 else 6,0),),lambda t,X,e,b: lit(smo(GD,3)) if e<1 else smo(SUN,3+2*t),POINT,True,.03,f'r2r{i%2}',7,i)
        if kind=='tree':   # 뿔이 한 겹 더 자라 우듬지가 된다
            s.G('r2','head',(0,top,1)); 
            for i,a in enumerate((-46,-16,16,46)):
                l=9 if abs(a)>20 else 13; s.G(f'r2t{i}','r2',(a*.09,top-1,1.6),(12,0,-a*.7)); s.B(f'r2t{i}',a*.09-1,top-1,.6,2,l,2,lambda x,y,z,nx,ny,nz,i,j: smo(BARK,2+ny+2*vn(x+z,y*.4)))
                s.B(f'r2t{i}',a*.09-3,top-2+l,-1.4,6,5,6,lambda x,y,z,nx,ny,nz,i,j: smo(MOSS,2+ny*1.3+2.2*vn(x*.9,y*.9,z*.9))); posy(f'r2p{i}',f'r2t{i}',(a*.09,top+l+.6,-1.9),(0,0,0),5,BLOS,GD)
        if kind=='wither':   # 낫의 뒤쪽에 돋은 둘째 날
            s.G('r2',par,(hx,y0_,0),(84,0,0)); q_='r2'; yy=y0_
            for j,(l,w) in enumerate(((10,7),(8,5))):
                g=s.G(f'r2b{j}',q_,(hx,yy,0),(26 if j else 0,0,0))
                def fn(f,i,jj,D,h,w=w): return None if f not in('east','west') else lit(smo(HAG,3)) if (D-1-i if f=='east' else i)>=D-1 else smo(BLACK,2+(i%2)*.8)
                s.k+=1; s.m.C(f'r2c{j}',g,(hx,yy-.3,-w/2),(0,l+1,w),fn,.03); q_=g; yy+=l
        if kind=='rainbow':   # 머리 위에 떠서 도는 여섯 꽃
            s.G('r2','head',(0,top+7,0))
            for i in range(6): a=60*i; h=(pol(11,a)[0],top+7,pol(11,a)[1]); posy(f'r2f{i}','r2',h,(-20,a,0),6,HUE[i],GD if i!=2 else BLOS)
        if kind=='rage':   # 높이 솟은 금빛 관
            s.G('r2','head',(0,top,0))
            for i in range(5): a=(i-2)*30; c=(7,10,14,10,7)[i]; h=(pol(5.4,a)[0],top,pol(5.4,a)[1]-.6); s.G(f'r2c{i}','r2',h,(-8,a,0)); s.B(f'r2c{i}',h[0]-1.5,top-1,h[2]-.5,3,c-3,1,lambda x,y,z,*k: smo(GD,1.5+(y-top)*.16)); s.B(f'r2c{i}',h[0]-.5,top-1+c-3,h[2]-.5,1,3,1,lambda *k: lit(rgb('#ff3040')))
        s.G('r3','body',(0,by,8))
        N_,st,d0=dict(red=(6,40,17),yellow=(9,30,19),tree=(6,44,17),wither=(6,42,14),rainbow=(6,46,16),rage=(8,32,23))[kind]
        for i in range(N_):
            a=(i-(N_-1)/2)*st; z=8+.25*(i%2); y=by+d0; s.G(f'r3z{i}','r3',(0,by,z),(0,0,a)); m_=1-abs(a)/260
            if kind=='red': rosesword(s,f'r3b{i}',f'r3z{i}',(0,y,z),(6,0,0),20); hp.append(([f'r3b{i}'],7,i))
            elif kind=='tree':
                s.G(f'r3b{i}',f'r3z{i}',(0,y-6,z),(8,0,0)); s.B(f'r3b{i}',-1,y-6,z-1,2,18,2,lambda x,yy,z,nx,ny,nz,i,j: smo(BARK,2+ny+2*vn(x+z,yy*.4)))
                for j,(yy,r) in enumerate(((y+4,46),(y+7,-46),(y+11,0))): free(f'r3l{i}{j}',f'r3b{i}',(0,yy,z-.5),(-8,0,r),9 if j==2 else 7,((9 if j==2 else 7,0),),lambda t,X,e,b: smo(MOSS,4.6) if abs(X)<.6 else smo(MOSS,1.4+3*t-(.8 if int(abs(X)+t*14)%3==0 else 0)),POINT,True,.03,f'r3l{j//2}',7,j)
                posy(f'r3p{i}',f'r3b{i}',(0,y+11,z-1.6),(0,0,0),5,BLOS,GD)
            else:
                rp=dict(yellow=SUN,wither=BLACK,rage=BLOOD).get(kind) or HUE[i]; w,sg=dict(yellow=(6,((13,0),(10,-8))),wither=(9,((13,0),(11,-16),(8,-22))),rainbow=(12,((13,0),(12,-10))),rage=(9,((12,0),(11,-12))))[kind]
                free(f'r3b{i}',f'r3z{i}',(0,y,z),(10,0,0),w,sg,gilt(rp) if kind!='rainbow' else (lambda t,X,e,b,rp=rp: lit(smo(WHITE,5)) if e<1 else smo(rp,1.6+3.2*t+(.8 if abs(X)<.6 else 0))),POINT if kind in('yellow','wither') else ROUND,True,.04,f'r3b{i if kind=="rainbow" else 0}',7,i)
        if kind=='red':   # 달인이 왼손에 드는 둘째 장미 검
            s.G('r2','fo-1',(-hx,ty-2*AL,0),(-80,0,0)); rosesword(s,'r2s','r2',(-hx,ty-2*AL-5,0),(0,0,0),24)
    clips(s,kind,A,hp,ch,fc,base,ground)
    if A in HEADS:
        for n_,cl_ in s.clips.items():
            if not n_.startswith('mood_'): cl_['tracks'].setdefault('head',{})['scale']=[[0]+[HEADS[A]]*3,[cl_['length']]+[HEADS[A]]*3]
    s.save(OUT)
# 어린이와 청소년은 머리를 줄여 몸과 어울리게 한다. 모든 동작의 head 크기에 들어 있다
def rosesword(s,n,par,at,rot,L=17):
    """장미 검 한 자루. at은 자루 끝, 칼끝은 위를 본다"""
    x,y,z=at; s.G(n,par,at,rot); s.B(n,x-1,y,z-1,2,6,2,lambda x,y,z,*k: smo(CO,1.6+(int(y)%2)))
    for i in range(4): a=90*i; petal(s,f'{n}g{i}',n,(x-.8*sn(rad(a)),y+6,z-.8*cs(rad(a))),(-66,a,0),4,((4,0),),ROSE,ROUND,1.4,5.4,True,.03,'hg2')
    def bl(f,i,j,w,h):
        t=(h-1-j+.5)/h; X=abs(i+.5-w/2); hw=2.4 if t<.16 else 1.9 if t<.8 else 1.9*(1-(t-.8)/.2)+.35
        if f not in('north','south'): return smo(SNOW,3)
        return None if X>hw else lit(rgb('#ff8c9c')) if X<.6 and t<.86 else smo(CO,3) if t<.16 else smo(STL,2.4+2*t+(X>1))
    s.k+=1; s.m.C(f'c{s.k}',n,(x-2,y+6.4,z-.5),(4,L,1),bl,-.1)
def rot3(x,y,z):
    a,b,c=map(rad,(x,y,z)); X=[[1,0,0],[0,cs(a),-sn(a)],[0,sn(a),cs(a)]]; Y=[[cs(b),0,sn(b)],[0,1,0],[-sn(b),0,cs(b)]]; Z=[[cs(c),-sn(c),0],[sn(c),cs(c),0],[0,0,1]]; return mm(Z,mm(Y,X))
def mm(a,b): return [[sum(a[i][k]*b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]
def wrist(arm,want,rest,prev):
    """arm: (위팔 x,y,z, 아래팔 x) 전체 각도. want: 몸 기준으로 바라는 방향. 손목의 움직임 각도를 돌려준다"""
    A=mm(rot3(*arm[:3]),rot3(arm[3],0,0)); T=[list(q) for q in zip(*A)]; M=mm(T,rot3(*want)); b=math.asin(clamp(-1,1,-M[2][0])); a=math.atan2(M[2][1],M[2][2]); c=math.atan2(M[1][0],M[0][0]); e=[dgr(a),dgr(b),dgr(c)]; best=None
    for q in(e,[e[0]+180,180-e[1],e[2]+180]):
        v=[q[i]-rest[i] for i in range(3)]; v=[v[i]-360*round((v[i]-prev[i])/360) for i in range(3)]; d=sum(abs(v[i]-prev[i]) for i in range(3))
        if best is None or d<best[0]: best=(d,v)
    return tuple(best[1])
AIM=dict(red=(-138,0,26),yellow=(-4,0,-20),wither=(14,0,-26),rainbow=(-24,0,-46))
def clips(s,kind,A,hp,ch,fc,base,ground):
    G=A==2; fps=16; FL=6 if G else 4 if A else 0; EL=104 if G else 72; alt='smile' if base=='angry' else 'brave'
    def face(f,gaze=None): F3.drive(s,f,gaze)
    blink=lambda *ts,n=None:(lambda t: 'shut' if any(q<t<q+.2 for q in ts) else n or base)
    def life(L,a=1,n=1,lift=0,sp=None):
        w=TAU*n/L
        for nn,k,i in hp:
            for j,b in enumerate(nn[:3]):
                if j and k in(3,5): continue
                amp=(.35 if k in(7,8) else 1)*a*(1.4+1.3*j); u=-lift*(1 if j==0 else .6) if k in(4,6) else lift*.5*(k<3)*(j==0)
                if G: amp*=.6 if j else .8
                z=(1,.8,.5)[k] if k<3 and sp and G else 0   # 앉을 때 긴 치마를 바닥 위로 펼친다
                s.mv(b,lambda t,j=j,k=k,i=i,amp=amp,u=u,z=z:(u+(z*sp(t)*(1 if j==0 else -.12) if z else 0)+amp*sn(w*t+i*.9+k-j),0,0))
        if G: s.mv('r3',lambda t:(0,0,2.4*sn(w*t)),lambda t:(0,.9*sn(w*t+1),0))
        if G and kind=='rainbow': s.mv('r2',lambda t:(0,60*t/L,0))
        for nn,i in ch: [s.mv(b,lambda t,j=j,i=i:(a*(2.5+2*j)*sn(w*t+i-j*.8),0,a*(2+2*j)*sn(w*t+i*1.7-j*.8))) for j,b in enumerate(nn)]
    def beat(L,n,a,c=0): [s.mv(f'wr{q}',lambda t,q=q:(0,q*(c+a*sn(TAU*n*t/L)),0)) for q in(-1,1)]
    REST=dict(red=((4,20,20),(4,8,14)),yellow=((24,44,58),(12,10,20)),tree=((10,8,22),(22,26,40)),wither=((26,26,92),(6,10,14)),rainbow=((26,42,46),(8,16,16)),rage=((8,26,16),(8,26,16)))[kind]
    if not A: REST=((8,8,16),)*2 if kind!='tree' else ((8,8,16),(28,10,48))
    def arms(r=None,l=None,wp=None,rw=None):
        """손마다 (앞으로 x, 벌림 z, 팔꿈치[, 옆으로 y])"""
        for q,f,b in((1,r,REST[0]),(-1,l,REST[1])):
            g=(lambda t,f=f,b=b:(tuple(f(t))+(0,))[:4] if f else (b[0]+2.5*sn(TAU*t/s.L+(q>0)),b[1]+2.5*sn(TAU*t/s.L+1),b[2]+3*sn(TAU*t/s.L),0))
            s.mv(f'ar{q}',lambda t,g=g,q=q:(g(t)[0],q*g(t)[3],q*g(t)[1])); s.mv(f'fo{q}',lambda t,g=g:(g(t)[2],0,0))
            hold=q>0 and A and kind in AIM; sh=q<0 and kind=='tree'
            if q<0 and G and kind=='red':
                w2=rw or (lambda t:(-138,0,-26)); m2=[(0,0,0)]
                def f3(t,g=g,w2=w2,m2=m2): v=g(t); m2[0]=wrist((v[0],-v[3],-(v[1]+12),v[2]+10),tuple(w2(t))[:3],(-80,0,0),m2[0]); return m2[0]
                s.mv('r2',f3)
            if hold or sh:
                w=wp or (lambda t:AIM[kind]) if hold else rw or (lambda t:(0,12,0)); mem=[(0,0,0)]
                def f2(t,g=g,q=q,w=w,mem=mem,rest=(-80,0,0) if hold else (0,0,0)): v=g(t); mem[0]=wrist((v[0],q*v[3],q*(v[1]+12),v[2]+10),tuple(w(t))[:3],rest,mem[0]); return mem[0]
                s.mv('wp' if hold else 'sd',f2)
    def legs(f=None):
        if not ground: return
        for q in(-1,1): g=f or (lambda t,q:(10+4*sn(TAU*t/s.L+q),16+5*sn(TAU*t/s.L+q)) if A else (0,0)); s.mv(f'lg{q}',lambda t,q=q,g=g:(g(t,q)[0],0,0)); s.mv(f'kn{q}',lambda t,q=q,g=g:(-g(t,q)[1],0,0))
    def base_(rot=None,pos=None): s.mv('b',rot,(lambda t:(lambda p:(p[0],p[1]+FL+(1.4*sn(TAU*t/s.L*2) if A else 0),p[2]))(pos(t) if pos else (0,0,0))))
    E=ez
    L=3; s.clip('idle',L,fps); life(L); beat(L,3 if A else 1,13 if A else 7,6); arms(); legs(); base_(); s.mv('body',lambda t:(0,0,1.5*sn(TAU*t/L)),None,lambda t:(1+.012*sn(TAU*t/L*2),1-.02*sn(TAU*t/L*2),1)); s.mv('head',lambda t:(2*sn(TAU*t/L),(5 if kind=='wither' else 0)*sn(TAU*t/L),(9 if kind=='wither' else 0)+4*sn(TAU*t/L-.4))); face(blink(1.2,2.6),F3.look_around(L))
    L=.8; s.clip('walk',L,32); life(L,1.3,1,6); G and s.mv('lockw',lambda t:(-15+2*sn(TAU*t/L),0,0)); beat(L,2 if A else 1,20 if A else 9,6); base_(None,lambda t:(0,1.3*abs(sn(TAU*t/L)),0)); s.mv('head',lambda t:(0,0,3*sn(TAU*t/L))); face(lambda t:base)
    if A: s.mv('body',lambda t:(-14,0,0)); legs(lambda t,q:(-14+6*sn(TAU*t/L+q),24)); arms()
    else: s.mv('body',lambda t:(-4,4*sn(TAU*t/L),0)); legs(lambda t,q:(q*34*sn(TAU*t/L),26*max(0,cs(TAU*t/L)*q))); arms(lambda t:(-26*sn(TAU*t/L),8,22),(lambda t:(26*sn(TAU*t/L),8,22)) if kind!='tree' else None)
    if A:
        L=1.6; s.clip('fly',L,20); life(L,1.6,1,16); G and s.mv('lockw',lambda t:(-36+3*sn(TAU*t/L),0,0)); beat(L,3,32,10); s.mv('body',lambda t:(-38+2*sn(TAU*t/L),0,3*sn(TAU*t/L))); s.mv('head',lambda t:(32,0,0)); legs(lambda t,q:(-22+8*sn(TAU*t/L+q),18)); arms(None if kind!='rage' else (lambda t:(-30,34,10)),lambda t:(-24,26,10)) if kind!='tree' else arms(lambda t:(-24,26,10)); base_(); face(lambda t:base)
    # 먹기: 두 손으로 받아 입으로 가져가고, 오물거리고, 활짝 웃는다
    L=2.8; s.clip('eat',L,fps); life(L,1.2,2); beat(L,4,14 if A else 9,6); K=lambda t: bmp(.0,.5,1.9,2.3,t); chew=lambda t: bmp(.6,.7,1.7,1.8,t)*sn(t*22)
    arms(lambda t:(lerp(REST[0][0],62,K(t)),lerp(REST[0][1],-20,K(t)),lerp(REST[0][2],EL,K(t))),lambda t:(lerp(REST[1][0],62,K(t)),lerp(REST[1][1],-20,K(t)),lerp(REST[1][2],EL,K(t))),lambda t:ezv(AIM[kind],(-150,0,40),K(t))); legs(); base_(None,lambda t:(0,2.4*max(0,sn((t-1.9)*8))*sm(1.8,1.9,t)*(1-sm(2.6,2.75,t)),0)); s.mv('head',lambda t:(-10*bmp(.3,.6,1.6,1.9,t)+5*chew(t)+8*bmp(1.9,2.1,2.5,2.7,t),0,3*chew(t))); s.mv('body',scale=lambda t:(1+.03*chew(t),1-.04*chew(t),1+.03*chew(t))); face(lambda t:'happy' if .6<t<2.6 else base,lambda t:(0,-1.1*bmp(0,.2,.5,.6,t)))
    L=2.4; s.clip('cheer',L,20); life(L,1.6,2); beat(L,5,26 if A else 14,8); K=lambda t: bmp(.1,.5,1.8,2.2,t); base_(lambda t:(0,360*sm(.4,1.7,t),0),lambda t:(0,(11 if A else 8)*sn(pi*clamp(0,1,(t-.35)/1.4)),0)); arms(lambda t:(lerp(REST[0][0],10,K(t)),lerp(REST[0][1],128,K(t)),lerp(REST[0][2],14,K(t))),lambda t:(lerp(REST[1][0],10,K(t)),lerp(REST[1][1],128,K(t)),lerp(REST[1][2],14,K(t))),lambda t:ezv(AIM[kind],(0,0,-20),K(t)),lambda t:(0,12,0)); legs(lambda t,q:(20*K(t),40*K(t)*(q>0))); s.mv('head',lambda t:(8*K(t),0,0)); face(lambda t:'happy' if .3<t<2.1 else base)
    # 겁먹고 웅크리기: 머리를 감싸고 떤다
    L=1.6; s.clip('hide',L,32); life(L,.7,2,0,lambda t:45); beat(L,1,2,-26); tr=lambda t: sn(TAU*t/L*13); base_(lambda t:(0,0,1.2*tr(t)),lambda t:(.35*tr(t),-FL-(12.4 if G else 5 if A and ground else 3)+(0 if ground else 2),0)); s.mv('body',lambda t:(-26+1.5*sn(TAU*t/L*2),0,0),None,lambda t:(1+.02*sn(TAU*t/L*2),.96-.02*sn(TAU*t/L*2),1)); s.mv('head',lambda t:(14,3*sn(TAU*t/L),2*tr(t))); arms(lambda t:(124+3*tr(t),-6,44),lambda t:(124-3*tr(t),-6,44),lambda t:(-92,-60,0),lambda t:(20,40,0)); legs(lambda t,q:(62 if A else 50,104 if A else 80)); face(lambda t:'cry',lambda t:(.5*sn(TAU*t/L),.5))
    L=.5; s.clip('hurt',L,50); life(L,3,1); beat(L,1,20,-10); K=lambda t: bmp(0,.08,.2,.5,t); base_(lambda t:(16*K(t),0,6*K(t)),lambda t:(0,2*K(t),0)); s.mv('head',lambda t:(18*K(t),0,-10*K(t))); arms(lambda t:(REST[0][0]+20*K(t),REST[0][1]+46*K(t),REST[0][2]),lambda t:(REST[1][0]+20*K(t),REST[1][1]+46*K(t),REST[1][2])); legs(); face(lambda t:'hurt' if t<.42 else base)
    # 죽음: 비틀거리다 무릎을 꿇고, 주인을 올려다보며 웃고, 옆으로 눕는다
    L=4; s.clip('die',L,fps); life(L,.6,2,0,lambda t:47*sm(.5,1.1,t)*(1-.7*sm(2.7,3.5,t))); beat(L,1,2,-20); D1,D2=lambda t: sm(.5,1.1,t),lambda t: sm(2.7,3.5,t); Y0=lambda t:-FL*sm(.2,.9,t)*1.0
    base_(lambda t:(0,0,6*sn(t*6)*(1-D1(t))+82*D2(t)),lambda t:((-22 if G else 4)*D2(t),Y0(t)-(14 if G else 8 if A and ground else 4)*D1(t)+(17 if G else 7 if A else 6)*D2(t),0)); s.mv('body',lambda t:(-18*D1(t)+10*sm(1.4,1.9,t),0,0)); s.mv('head',lambda t:(-20*D1(t)+42*bmp(1.4,1.9,2.6,3.1,t),0,10*D2(t))); arms(lambda t:(lerp(REST[0][0],30,D1(t))+26*bmp(1.6,2.1,2.5,2.9,t),lerp(REST[0][1],8,D1(t)),lerp(REST[0][2],20,D1(t))),lambda t:(lerp(REST[1][0],24,D1(t)),lerp(REST[1][1],10,D1(t)),lerp(REST[1][2],26,D1(t))),lambda t:ezv(AIM[kind],(-92,-50,0),D1(t))); legs(lambda t,q:((58 if A else 40)*D1(t)*(1-.5*D2(t)),(112 if A else 90)*D1(t)*(1-.4*D2(t)))); face(lambda t:'cry' if t<1.7 else ('smile' if 'smile' in fc else 'happy') if t<2.6 else 'shut')
    F3.moods(s,('cry','happy'))
    atk(s,kind,A,life,beat,arms,legs,base_,face,REST,base,alt)
    if kind=='wither':   # 삐쳐서 돌아앉기
        L=3; s.clip('sulk',L,fps); life(L,.8,1,0,lambda t:46); beat(L,1,4,-16); base_(None,lambda t:(0,-FL-(20 if G else 1 if A else 4),0)); s.mv('body',lambda t:(-6,0,0)); s.mv('head',lambda t:(-10-3*sn(TAU*t/L),34,-8+(6 if 1.2<t<1.4 else 0))); arms(lambda t:(46,-34,84),lambda t:(46,-34,84),lambda t:(-88,-80,0)); legs(lambda t,q:(84,30)); face(lambda t:'happy' if 1<t<1.9 else 'smirk',lambda t:(.9*(1-bmp(.9,1,1.8,1.9,t)),.1))
def flow(*ks):
    """(시각, 값...)을 멈추지 않고 이어 지나가는 함수. 되돌아가는 자리에서만 잠깐 선다"""
    n=len(ks); m=[]
    for c in range(1,len(ks[0])):
        d=[(ks[i+1][c]-ks[i][c])/(ks[i+1][0]-ks[i][0]) for i in range(n-1)]; m.append([0]+[0 if d[i-1]*d[i]<=0 else 2*d[i-1]*d[i]/(d[i-1]+d[i]) for i in range(1,n-1)]+[0])
    def f(t):
        t=clamp(ks[0][0],ks[-1][0],t); i=0
        while i<n-2 and t>ks[i+1][0]: i+=1
        h=ks[i+1][0]-ks[i][0]; u=(t-ks[i][0])/h; a,b,p,q=2*u**3-3*u*u+1,-2*u**3+3*u*u,u**3-2*u*u+u,u**3-u*u
        return tuple(a*ks[i][c+1]+b*ks[i+1][c+1]+h*(p*m[c][i]+q*m[c][i+1]) for c in range(len(ks[0])-1))
    return f
def ezv(a,b,k): return tuple(lerp(p,q,k) for p,q in zip(a,b))
def bmp(a,b,c,d,t): return sm(a,b,t)*(1-sm(c,d,t))
ATK=dict(red=2.8,yellow=3,tree=3,wither=3.2,rainbow=3.2,rage=3.4)
def atk(s,kind,A,life,beat,arms,legs,base_,face,REST,base,alt):
    L=ATK[kind]; s.clip('atk',L,40 if kind=='red' or A and kind in('yellow','rainbow') else 24); life(L,1.5,3,6); beat(L,6,24 if A else 12,8); r0,l0=REST; Z=lambda *k: ez(*k); back=lambda r:(r[0],r[1],r[2],0); aim=AIM.get(kind)
    if kind=='red':   # 칼을 끌어당겨 힘을 모으고, 내디디며 가로 베기, 발을 바꿔 되받아 베기, 돌며 뛰어올라 내려찍기
        G=A==2; FL=6 if G else 4 if A else 0; k=1.75 if G else 1; f=k if A else .8; r,l=back(r0),back(l0); lo=lambda v:-FL-v*f
        yaw=flow((0,0),(.3,-50),(.42,-62),(.56,8),(.66,50),(.78,60),(.88,48),(.98,-16),(1.08,-56),(1.2,-42),(1.34,-20),(1.6,0),(2.8,0)); spin=lambda t:360*sm(1.3,1.8,t); vel=lambda t:(yaw(min(L,t+.03))[0]+spin(min(L,t+.03))-yaw(max(0,t-.03))[0]-spin(max(0,t-.03)))/.06
        jump=flow((0,0),(.3,lo(1.5)),(.42,lo(2.4)),(.56,lo(3)),(.78,lo(2.6)),(.88,lo(1.6)),(.98,lo(3)),(1.12,lo(3.2)),(1.34,lo(6.6)),(1.44,0),(1.6,16*f),(1.74,20*f),(1.8,18*f),(1.92,lo(6.8)),(2,lo(7.6)),(2.3,lo(7)),(2.62,-2),(2.8,0)); vup=lambda t:(jump(min(L,t+.03))[0]-jump(max(0,t-.03))[0])/.06
        life(L,1.2,3,4,lambda t:clamp(0,40,abs(vel(t))*.055)+30*bmp(1.2,1.34,1.38,1.5,t)+42*bmp(1.86,1.96,2.3,2.6,t)+clamp(0,34,-vup(t)*.12))
        arms(flow((0,*r),(.3,60,34,84,-60),(.42,64,40,94,-74),(.56,88,4,6,16),(.66,84,-6,10,72),(.78,80,-8,34,86),(.88,96,10,52,56),(.98,92,14,4,-16),(1.08,88,26,8,-64),(1.2,40,40,40,-60),(1.34,6,30,20,-20),(1.6,166,12,36,0),(1.8,176,6,52,0),(1.92,62,-2,0,8),(2.02,44,-2,4,12),(2.32,40,0,10,12),(2.55,66,34,46,-10),(2.8,*r)),
             flow((0,*l),(.3,74,-14,64,34),(.42,76,-18,70,40),(.56,-30,56,30,0),(.78,-24,48,54,0),(.98,36,66,20,0),(1.12,10,82,16,0),(1.34,-34,40,20,0),(1.6,150,6,56,0),(1.8,162,-6,66,0),(1.92,58,-12,20,0),(2.02,40,-6,30,0),(2.3,-20,52,30,0),(2.8,*l)),
             flow((0,*aim),(.3,-62,-126,0),(.42,-60,-146,0),(.56,-92,6,0),(.66,-96,76,0),(.78,-84,122,0),(.88,-62,112,0),(.98,-98,-14,0),(1.08,-104,-98,0),(1.2,-124,-128,0),(1.34,-150,-120,0),(1.6,34,0,0),(1.8,66,0,0),(1.92,-70,0,0),(2.02,-73,0,0),(2.3,-80,0,0),(2.62,-430,0,16),(2.8,aim[0]-360,aim[1],aim[2])))
        lean=flow((0,0),(.3,-8),(.42,-14),(.56,-20),(.78,-12),(.88,-6),(.98,-18),(1.12,-16),(1.34,-34),(1.6,10),(1.8,24),(1.92,-42),(2.02,-50),(2.3,-42),(2.62,4),(2.8,0)); hit=lambda t:bmp(1.88,1.94,1.98,2.2,t)
        s.mv('body',lambda t:(lean(t)[0]+1.2*sn(t*40)*hit(t),yaw(t)[0],-5*sm(.1,.4,t)*(1-sm(.46,.56,t))+5*bmp(.5,.62,.78,.92,t)),None,lambda t:(1+.05*hit(t),1-.09*hit(t)+.05*bmp(1.4,1.55,1.7,1.85,t),1+.05*hit(t)))
        base_(lambda t:(0,spin(t),0),lambda t:(0,jump(t)[0],-7*f*bmp(.44,.56,1,1.3,t)-6*f*bmp(1.78,1.92,2.3,2.7,t)))
        s.mv('head',lambda t:(-.62*lean(t)[0]-8*bmp(1.96,2.05,2.2,2.4,t),clamp(-52,52,-.8*yaw(t)[0]),.05*yaw(t)[0]))
        LR=flow((0,10,16),(.42,-14,34),(.56,-40,18),(.8,-38,20),(.98,50,46),(1.12,50,48),(1.34,62,106),(1.46,-6,16),(1.6,74,112),(1.8,44,104),(1.92,-8,86),(2.3,-8,86),(2.6,6,24),(2.8,10,16)); LL=flow((0,10,16),(.42,52,52),(.56,48,44),(.8,46,42),(.98,-38,18),(1.12,-38,20),(1.34,62,106),(1.46,0,10),(1.6,26,84),(1.8,-22,78),(1.92,78,82),(2.3,78,82),(2.6,16,28),(2.8,10,16))
        legs(lambda t,q:(LR if q>0 else LL)(t)); wc=flow((0,6),(.3,-18),(.42,-28),(.56,26),(.78,8),(.98,24),(1.12,10),(1.34,-44),(1.5,44),(1.66,-6),(1.8,-26),(1.92,46),(2.1,20),(2.8,6))
        for q in(-1,1): s.mv(f'wr{q}',lambda t,q=q:(0,q*(wc(t)[0]+3*sn(t*30)),-q*10*bmp(1.4,1.6,1.8,1.95,t)))
        drag=lambda t:(clamp(-16,34,-vup(t)*.11)*-1-6*hit(t),0,clamp(-30,30,vel(t)*.04)); late=lambda t:drag(max(0,t-.06))
        if G: s.mv('lockw',late)
        s.mv('tail',late if not G else lambda t:tuple(.6*v for v in drag(max(0,t-.12))))
        face(lambda t:'brave' if .08<t<2.45 else 'happy' if 2.45<=t<2.75 else base,lambda t:(clamp(-1,1,-yaw(t)[0]*.012),-.4*bmp(1.7,1.8,1.95,2.2,t)))
    elif kind=='yellow' and A: staffdance(s,A==2,life,arms,legs,base_,face,REST,base,aim,'atk')
    elif kind=='rainbow' and A: wanddance(s,A==2,life,arms,legs,base_,face,REST,base,aim,'atk')
    elif kind=='yellow':
        arms(Z((0,*back(r0)),(.6,120,16,30,0),(1.5,130,20,20,0),(1.72,50,6,40,0),(2.4,50,6,40,0),(3,*back(r0))),Z((0,*back(l0)),(.6,100,40,20,0),(1.5,60,96,10,0),(1.72,70,60,10,0),(2.4,70,56,16,0),(3,*back(l0))),Z((0,*aim),(.6,0,0,-14),(1.5,0,0,-14),(1.72,-4,0,0),(2.4,-4,0,0),(3,*aim))); s.mv('body',Z((0,0,0,0),(.6,8,0,0),(1.72,-8,0,0),(2.4,-4,0,0),(3,0,0,0))); base_(Z((0,0,0,0),(.5,0,0,0),(1.6,0,360,0),(3,0,360,0)),Z((0,0,0,0),(.8,0,7,0),(1.5,0,8,0),(1.72,0,0,0),(3,0,0,0))); s.mv('head',Z((0,0,0,0),(.6,12,0,0),(1.5,10,0,0),(1.72,-6,0,0),(2.4,0,0,6),(3,0,0,0))); legs(lambda t,q:(10,24)); face(lambda t:'happy' if .4<t<2.6 else base)
    elif kind=='tree':
        arms(Z((0,*back(r0)),(.35,40,20,60,0),(1.4,30,24,80,0),(1.7,-30,40,30,0),(2.2,-20,30,30,0),(3,*back(r0))),Z((0,*back(l0)),(.35,70,-14,20,0),(.88,72,-14,20,0),(.96,50,-10,50,0),(1.2,66,-14,26,0),(1.45,40,10,70,30),(1.7,92,-14,0,0),(2.2,86,-12,6,0),(3,*back(l0))),rw=Z((0,0,12,0),(.35,8,-6,0),(.96,20,0,0),(1.2,8,-6,0),(1.45,0,30,0),(1.7,14,-10,0),(2.2,10,-6,0),(3,0,12,0))); s.mv('body',Z((0,0,0,0),(.35,-14,10,0),(.88,-16,10,0),(.96,2,6,0),(1.2,-12,10,0),(1.45,8,-20,0),(1.7,-32,30,0),(2.2,-24,24,0),(3,0,0,0))); base_(None,Z((0,0,0,0),(.35,0,-4 if A else -1,0),(1.4,0,-4 if A else -1,0),(1.6,0,3,0),(1.75,0,-3 if A else 0,0),(3,0,0,0))); s.mv('head',Z((0,0,0,0),(.35,10,-8,0),(.96,-8,-4,0),(1.45,-4,14,0),(1.7,20,-20,0),(3,0,0,0))); legs(lambda t,q:(q*20*bmp(.1,.35,2.3,2.8,t)+6,20)); face(lambda t:'brave' if .1<t<2.5 else base)
    elif kind=='wither':
        gig=lambda t: bmp(0,.1,.6,.7,t)+bmp(2.3,2.4,3,3.1,t)
        f=Z((0,*back(r0)),(.6,30,14,96,0),(.95,150,40,40,-30),(1.12,80,-4,8,50),(1.4,50,0,10,70),(1.9,*back(r0)),(3.2,*back(r0))); g=Z((0,*back(l0)),(.3,96,-30,76,0),(.6,96,-30,76,0),(.95,10,60,20,0),(1.6,-30,70,40,0),(1.9,140,30,50,0),(2.08,70,6,4,0),(2.4,96,-30,76,0),(3,96,-30,76,0),(3.2,*back(l0)))
        arms(f,g,Z((0,*aim),(.6,*aim),(.95,20,-40,-30),(1.12,-92,30,0),(1.4,-100,90,0),(1.9,*aim),(3.2,*aim))); s.mv('body',lambda t:(lambda v:(v[0]+3*gig(t)*sn(t*34),v[1],v[2]))(Z((0,0,0,0),(.95,10,-40,0),(1.12,-22,40,0),(1.4,-18,50,0),(1.9,8,-24,0),(2.08,-18,26,0),(2.4,0,0,0),(3.2,0,0,0))(t))); base_(Z((0,0,0,0),(.8,0,0,0),(1.25,0,360,0),(3.2,0,360,0)),lambda t:(0,1.2*gig(t)*abs(sn(t*17)),0)); s.mv('head',lambda t:(-8+10*gig(t)+3*gig(t)*sn(t*34),0,-10+16*bmp(1.4,1.7,2.2,2.6,t))); legs(lambda t,q:(10+q*8,20)); face(lambda t:'happy' if t<.7 or 2.3<t<3 else 'brave' if .8<t<2.2 else base)
    elif kind=='rainbow':
        sw=lambda t,a,d: (sm(a-.3,a-.08,t)-2*sm(a-.08,a+.08,t)+sm(a+.1,a+.4,t))*d
        arms(lambda t:(lerp(r0[0],78,bmp(0,.25,2.7,3.1,t))-26*(sw(t,.6,1)+sw(t,1.3,1)+sw(t,2,1))+40*bmp(2.2,2.4,2.5,2.7,t),r0[1],lerp(r0[2],24,bmp(0,.25,2.7,3.1,t)),-34*(sw(t,.6,1)-sw(t,1.3,1)+sw(t,2,1))),lambda t:(l0[0]-20*bmp(0,.3,2.7,3.1,t),l0[1]+44*bmp(0,.3,2.7,3.1,t),l0[2]),lambda t:ezv(aim,(-62-20*bmp(2.2,2.4,2.5,2.7,t),50*(sw(t,.6,1)-sw(t,1.3,1)+sw(t,2,1)),0),bmp(0,.25,2.7,3.1,t))); s.mv('body',lambda t:(-6*bmp(0,.3,2.7,3.1,t),18*(sw(t,.6,1)-sw(t,1.3,1)+sw(t,2,1)),0)); base_(Z((0,0,0,0),(2.15,0,0,0),(2.75,0,360,0),(3.2,0,360,0)),lambda t:(0,3*abs(sn(t*3.2)),0)); s.mv('head',lambda t:(0,0,8*sn(t*4.4))); legs(lambda t,q:(12+q*8,26)); face(lambda t:'happy' if t>2.1 and t<3 else base)
    else:
        arms(Z((0,*back(r0)),(.6,20,20,110,0),(.95,20,24,110,0),(1.1,-20,110,6,0),(1.4,150,30,40,0),(1.6,70,0,6,40),(2,40,60,30,0),(2.5,130,50,40,0),(2.75,80,-10,6,0),(3,76,-6,8,0),(3.4,*back(r0))),Z((0,*back(l0)),(.6,20,20,110,0),(.95,20,24,110,0),(1.1,-20,110,6,0),(1.7,20,70,30,0),(2,150,30,40,0),(2.2,70,0,6,40),(2.5,130,50,40,0),(2.75,80,-10,6,0),(3,76,-6,8,0),(3.4,*back(l0)))); s.mv('body',Z((0,0,0,0),(.6,-22,0,0),(.95,-24,0,0),(1.1,14,0,0),(1.4,6,-20,0),(1.6,-14,24,0),(2,6,20,0),(2.2,-14,-24,0),(2.5,14,0,0),(2.75,-20,0,0),(3.4,0,0,0))); base_(None,Z((0,0,0,0),(.95,0,3,0),(1.1,0,9,0),(2.6,0,9,0),(3.4,0,0,0))); s.mv('head',Z((0,0,0,0),(.6,-22,0,0),(.95,-24,0,0),(1.1,16,0,0),(1.5,4,0,0),(2.75,10,0,0),(3.4,0,0,0))); legs(lambda t,q:(8,20)); face(lambda t:'angry')
    if A==2 and kind=='yellow': [staffdance(s,True,life,arms,legs,base_,face,REST,base,aim,n) for n in('ray','sunrise')]
    if A==2 and kind=='rainbow': [wanddance(s,True,life,arms,legs,base_,face,REST,base,aim,n) for n in('bridge','rain')]
    if A==0: youngarts(s,kind,life,arms,legs,base_,face,REST,base)
    if A==2: taughtarts(s,life,arms,legs,base_,face,REST,base,aim)
    if kind=='red' and A==2: swordarts(s,life,arms,legs,base_,face,REST,base,6)
def dance(s,G,life,arms,legs,base_,face,REST,aim,L,r,l,wp,yaw,spin,jump,lean,lr,ll,wing,mood,roll=((0,0),)):
    """열쇠 자세를 멈추지 않고 잇는 춤 동작. 머리카락, 치마, 날개는 몸이 도는 빠르기를 따라 늦게 끌린다.
    r, l: (시각, 앞으로, 벌림, 팔꿈치, 옆으로). wp: 든 것이 향하는 쪽. jump: +는 뜬 높이, -는 무릎을 굽힌 깊이. spin: (도, 시작, 끝)의 묶음"""
    f,FL=(1.75,6) if G else (1,4); Q=lambda ks,z:flow((0,*z),*ks,(L,*z)); J=Q([(t,v*f if v>0 else -FL+v*f if v<0 else 0) for t,v in jump],(0,)); Y=Q(yaw,(0,)); N=Q(lean,(0,)); O=Q(roll,(0,)) if len(roll)>1 else lambda t:(0,); sp=lambda t:sum(d*sm(a,b,t) for d,a,b in spin)
    ds=lambda g,t:(g(min(L,t+.03))-g(max(0,t-.03)))/.06; vel=lambda t:ds(lambda u:Y(u)[0]+sp(u),t); vup=lambda t:ds(lambda u:J(u)[0],t); low=lambda t:clamp(0,34,-(J(t)[0]+FL)*3.2)
    life(L,1.4,3,3,lambda t:clamp(0,44,abs(vel(t))*.05)+low(t)+clamp(0,26,-vup(t)*.12)); arms(Q(r,(*REST[0],0)),Q(l,(*REST[1],0)),Q(wp,aim))
    s.mv('body',lambda t:(N(t)[0],Y(t)[0],O(t)[0])); base_(lambda t:(0,sp(t),0),lambda t:(0,J(t)[0],0)); s.mv('head',lambda t:(-.6*N(t)[0],clamp(-46,46,-.7*Y(t)[0]),-.5*O(t)[0]+3*sn(t*5)*bmp(.2,.5,L-.5,L-.1,t)))
    A_,B_=Q(lr,(10,16)),Q(ll,(10,16)); legs(lambda t,q:(A_ if q>0 else B_)(t)); W_=Q(wing,(6,))
    for q in(-1,1): s.mv(f'wr{q}',lambda t,q=q:(0,q*(W_(t)[0]+5*sn(t*24)),-q*6*bmp(.5,.8,L-1,L-.5,t)))
    if G: d=lambda t:(clamp(-34,20,vup(t)*.11),0,clamp(-32,32,vel(t)*.045)); s.mv('lockw',lambda t:d(max(0,t-.07)))
    face(mood)
def staffdance(s,G,life,arms,legs,base_,face,REST,base,aim,n):
    """해바라기 지팡이 춤. atk: 머리 위로 돌리며 떠올랐다가 1.72에 바닥을 짚는다. ray: 1.3 1.75 2.2에 겨눈다. sunrise: 1.5에 해가 뜨고 2.1 2.5 2.9에 겨눈다"""
    D=lambda *a,**k: dance(s,G,life,arms,legs,base_,face,REST,aim,*a,**k)
    if n=='atk':
        D(3,((.3,70,30,60,-20),(.55,120,40,30,0),(.8,165,16,20,0),(1.3,170,10,16,0),(1.55,150,20,30,0),(1.72,58,4,34,0),(2.1,56,4,36,0),(2.55,60,34,30,0)),((.3,40,50,40,0),(.55,20,90,10,0),(1,10,100,10,0),(1.35,60,96,14,0),(1.55,150,30,20,0),(1.72,58,-6,40,0),(2,58,-4,42,0),(2.35,140,60,8,0),(2.65,90,70,12,0)),
          ((.3,-70,-100,0),(.55,-88,-40,0),(1.4,-88,860,0),(1.55,-40,980,0),(1.72,-4,1080,0),(2.1,-4,1080,0),(2.55,-4,1080,-10),(2.99,-4,1080,-20)),((.3,-34),(.55,24),(.9,0),(1.5,-16),(1.72,0)),((360,.5,1.42),),((.3,-1.5),(.55,3),(1,12),(1.4,13),(1.72,-3.6),(2,-2.8),(2.45,3),(2.75,1)),((.3,-10),(.8,9),(1.4,15),(1.72,-26),(2.05,-18),(2.45,10)),
          ((.3,30,40),(.8,56,96),(1.4,34,70),(1.72,64,98),(2.05,62,94),(2.5,14,30)),((.3,-10,30),(.8,-14,34),(1.4,-20,60),(1.72,-26,64),(2.05,-24,60),(2.5,6,30)),((.3,-16),(.6,30),(1.3,-8),(1.72,38),(2.2,10),(2.5,26)),lambda t:'shut' if .75<t<1.35 else 'happy' if 1.8<t<2.75 else base)
    if n=='ray':
        s.clip('ray',3.2,40); D(3.2,((.3,60,30,70,0),(.7,172,10,10,0),(1.1,165,20,30,0),(1.3,96,6,6,10),(1.52,152,30,40,0),(1.75,96,0,6,-10),(1.97,162,30,30,0),(2.2,92,-4,4,0),(2.45,90,0,6,0),(2.8,40,40,30,0)),((.3,50,20,60,0),(.7,20,96,10,0),(1.1,40,90,20,0),(1.3,-20,70,20,0),(1.52,20,90,20,0),(1.75,-10,86,12,0),(1.97,30,96,10,0),(2.2,-34,56,20,0),(2.6,-10,50,20,0)),
          ((.3,-40,-60,0),(.7,0,0,0),(1.1,18,0,0),(1.3,-76,10,0),(1.52,12,-20,0),(1.75,-76,-16,0),(1.97,16,10,0),(2.2,-82,0,0),(2.45,-80,0,0),(2.8,-20,0,-14)),((.3,-24),(.7,-10),(1.1,-34),(1.3,24),(1.52,42),(1.75,-22),(1.97,-38),(2.2,20),(2.7,0)),((360,.35,.95),),((.3,-2),(.7,8),(1.1,9),(1.3,-1.6),(1.52,4),(1.75,-1.6),(1.97,9),(2.2,-3.4),(2.5,-2.4),(2.8,1)),((.3,-12),(.7,10),(1.1,14),(1.3,-20),(1.52,6),(1.75,-20),(1.97,12),(2.2,-30),(2.5,-20),(2.8,2)),
          ((.7,40,80),(1.3,-22,20),(1.75,46,50),(1.97,30,60),(2.2,-34,20),(2.5,-30,20)),((.7,-10,40),(1.3,44,48),(1.75,-24,20),(1.97,-10,40),(2.2,58,60),(2.5,54,58)),((.7,30),(1.1,-10),(1.3,30),(1.52,-6),(1.75,30),(1.97,-12),(2.2,40),(2.6,8)),lambda t:'brave' if 1<t<2.4 else 'happy' if 2.4<=t<3 else base)
    if n=='sunrise':
        s.clip('sunrise',3.8,40); D(3.8,((.5,54,-12,92,0),(.8,80,10,70,0),(1.3,168,14,10,0),(1.7,160,40,8,0),(1.95,166,20,20,0),(2.1,100,12,6,0),(2.32,160,30,20,0),(2.5,98,4,6,8),(2.72,160,30,20,0),(2.9,96,-4,4,0),(3.1,92,0,6,0),(3.45,40,40,30,0)),((.5,54,-12,92,0),(.8,80,10,70,0),(1.3,168,14,10,0),(1.7,70,100,6,0),(2.1,50,96,10,0),(2.5,60,104,8,0),(2.9,40,96,10,0),(3.4,10,50,20,0)),
          ((.5,-50,0,40),(.8,-30,0,20),(1.3,0,0,-4),(1.7,0,0,-14),(1.95,14,0,0),(2.1,-62,6,0),(2.32,10,0,0),(2.5,-62,-10,0),(2.72,10,0,0),(2.9,-68,0,0),(3.1,-66,0,0),(3.45,-10,0,-18)),((.5,-14),(1.3,0),(1.95,-24),(2.1,18),(2.32,-20),(2.5,20),(2.72,-24),(2.9,22),(3.4,0)),((360,.6,1.55),),((.5,-5),(.8,2),(1.3,15),(1.7,17),(2.1,15),(2.5,17),(2.9,14),(3.3,4),(3.55,-1)),((.5,-34),(.8,-10),(1.3,14),(1.7,12),(2.1,-8),(2.32,8),(2.5,-8),(2.72,8),(2.9,-14),(3.4,0)),
          ((.5,66,100),(.8,40,70),(1.3,30,70),(2,20,60),(2.9,28,66),(3.4,16,30)),((.5,64,96),(.8,20,40),(1.3,-12,30),(2,-16,36),(2.9,-20,40),(3.4,4,20)),((.5,-40),(.8,34),(1.3,6),(1.7,30),(2.1,4),(2.5,28),(2.9,4),(3.3,20)),lambda t:'shut' if .2<t<1.1 else 'happy' if 1.4<t<2 or t>3 and t<3.6 else 'brave' if 2<=t<=3 else base)
def wanddance(s,G,life,arms,legs,base_,face,REST,base,aim,n):
    """무지개 요술봉 춤. atk: .6 빨강, 1.3 노랑, 2 초록, 2.55에 모두 터진다. bridge: .55부터 1.5까지 크게 휘둘러 무지개를 놓는다. rain: 돌며 솟아올라 1.35에 꽃비를 뿌린다"""
    D=lambda *a,**k: dance(s,G,life,arms,legs,base_,face,REST,aim,*a,**k)
    if n=='atk':
        D(3.2,((.36,70,50,60,-60),(.6,92,10,6,30),(.85,80,-6,20,66),(1.05,120,30,40,20),(1.3,156,30,8,-10),(1.6,70,80,16,-20),(1.8,56,40,70,-64),(2,88,10,8,40),(2.2,70,0,40,60),(2.38,36,20,70,0),(2.55,174,20,2,0),(2.85,160,44,8,0)),((.36,20,50,40,0),(.6,-30,60,20,0),(.85,-10,80,14,0),(1.05,20,96,12,0),(1.3,40,110,6,0),(1.6,20,70,30,0),(1.8,30,40,50,0),(2,-28,64,20,0),(2.2,-10,80,20,0),(2.38,36,20,70,0),(2.55,150,60,6,0),(2.85,130,76,8,0)),
          ((.36,-50,-120,0),(.6,-88,0,0),(.85,-80,100,0),(1.05,-20,60,0),(1.3,-24,0,-16),(1.6,-80,-80,0),(1.8,-70,-130,0),(2,-90,10,0),(2.2,-90,90,0),(2.38,-120,30,0),(2.55,0,0,0),(2.85,8,0,-12)),((.36,-46),(.6,10),(.85,46),(1.05,16),(1.3,0),(1.6,-20),(1.8,-50),(2,12),(2.2,46),(2.38,8),(2.55,0)),((360,.92,1.55),(360,2.32,2.85)),((.36,-1.2),(.6,-2.2),(.85,-1),(1.05,5),(1.35,11),(1.7,-1),(2,-2.4),(2.36,-5),(2.58,14),(2.85,12)),((.36,-6),(.6,-20),(.85,-12),(1.3,12),(1.8,-8),(2,-20),(2.38,-30),(2.55,15),(2.85,9)),
          ((.36,-10,30),(.6,-36,18),(.85,-34,18),(1.3,50,96),(1.7,40,40),(2,-36,18),(2.38,58,100),(2.6,-10,40),(2.85,40,90)),((.36,48,50),(.6,46,44),(.85,44,42),(1.3,-16,30),(1.7,-10,30),(2,46,44),(2.38,56,98),(2.6,-14,20),(2.85,-18,24)),((.36,-20),(.6,26),(1.05,-10),(1.35,34),(1.8,-16),(2,26),(2.38,-40),(2.58,44),(2.85,6)),lambda t:'brave' if .1<t<2.3 else 'happy' if 2.4<t<3.05 else base)
    if n=='bridge':
        s.clip('bridge',3.2,40); D(3.2,((.5,20,64,20,-30),(.8,84,92,6,0),(1.12,174,30,4,0),(1.5,120,-30,8,30),(1.75,96,-30,24,44),(2.2,36,60,24,0),(2.7,30,60,26,0)),((.5,30,30,60,0),(.8,0,60,20,0),(1.12,-10,90,8,0),(1.5,-16,96,10,0),(1.75,-16,80,14,0),(2.2,16,56,26,0),(2.7,12,56,26,0)),((.5,0,0,-116),(.8,0,0,-64),(1.12,0,0,0),(1.5,0,0,84),(1.75,0,0,112),(2.2,-20,0,-70),(2.7,-20,0,-60)),((.5,-34),(1.12,0),(1.5,34),(1.75,42),(2.2,0),(2.7,0)),(),((.5,-4),(.8,3),(1.12,12),(1.5,5),(1.75,2),(2.3,-4.6),(2.65,-3.6)),((.5,-14),(1.12,12),(1.5,0),(1.75,-4),(2.3,-26),(2.65,-20)),
          ((.5,60,90),(1.12,-14,20),(1.5,-20,30),(2.3,-30,70),(2.65,-28,66)),((.5,20,60),(1.12,40,90),(1.5,30,60),(2.3,50,80),(2.65,48,76)),((.5,-30),(1.12,36),(1.5,-4),(2.3,40),(2.7,20)),lambda t:'happy' if 1.5<t<2.95 else base,roll=((.5,-16),(1.12,0),(1.5,16),(1.75,18),(2.2,0),(2.7,0)))
    if n=='rain':
        s.clip('rain',3.6,40); D(3.6,((.4,40,-6,90,0),(.65,150,20,20,0),(1.15,176,8,4,0),(1.35,120,60,10,0),(1.6,60,100,6,0),(2,80,96,8,0),(2.4,60,100,8,0),(2.85,20,70,14,0),(3.15,34,20,60,0)),((.4,40,-6,90,0),(.65,120,50,20,0),(1.15,170,12,6,0),(1.35,120,60,10,0),(1.6,60,100,6,0),(2,80,96,8,0),(2.4,60,100,8,0),(2.85,20,70,14,0),(3.15,-10,50,20,0)),((.4,-110,30,0),(.65,-20,0,0),(1.15,0,0,0),(1.35,-30,0,-50),(1.6,0,0,-88),(2,0,0,-70),(2.4,0,0,-88),(2.85,-20,0,-70),(3.15,-60,0,-30)),((.4,-20),(.8,0)),((1080,.42,1.36),),((.4,-5),(.65,6),(1.15,22),(1.4,24),(2,21),(2.4,20),(2.9,3),(3.1,-3)),((.4,-32),(.7,4),(1.15,12),(1.5,10),(2.4,8),(3.1,-24)),
          ((.4,66,100),(.7,10,30),(1.15,4,14),(1.6,30,80),(2.4,34,84),(3.1,-24,50)),((.4,64,98),(.7,-8,14),(1.15,-6,10),(1.6,-14,24),(2.4,-16,28),(3.1,44,66)),((.4,-40),(.65,40),(1.15,-14),(1.4,40),(2,10),(2.4,34),(3,6)),lambda t:'shut' if .5<t<1.25 else 'happy' if 1.35<t<3.4 else base)
def youngarts(s,kind,life,arms,legs,base_,face,REST,base):
    """어린이의 첫 기술 trick(1.8초, 효과가 나가는 때 .75). 장미와 핏빛은 빙글 돌아 날리고, 나머지는 두 손에 모아 들어 올린다"""
    r,l=(*REST[0],0),(*REST[1],0); L=1.8; s.clip('trick',L,30); spin_=kind in('red','rage')
    if spin_:
        yw=flow((0,0),(.34,-58),(.75,20),(1.1,34),(1.8,0)); sp=lambda t:720*sm(.36,.86,t); up=flow((0,0),(.34,-1.6),(.6,6),(.86,0),(1,-1.4),(1.8,0)); life(L,1.4,3,2,lambda t:30*bmp(.36,.55,.85,1.1,t))
        arms(flow((0,*r),(.34,50,40,60,-50),(.5,0,88,6,0),(.72,10,80,8,0),(.86,92,0,2,0),(1.2,92,0,4,0),(1.8,*r)),flow((0,*l),(.34,30,50,60,0),(.5,0,88,6,0),(.72,0,80,8,0),(.9,-24,50,20,0),(1.2,-24,50,20,0),(1.8,*l)))
        s.mv('body',lambda t:(-12*bmp(.1,.34,.5,.7,t)-10*bmp(.75,.9,1.2,1.6,t),yw(t)[0],0)); base_(lambda t:(0,sp(t),0),lambda t:(0,up(t)[0],0)); s.mv('head',lambda t:(4*bmp(.75,.9,1.2,1.6,t),-.7*yw(t)[0],0)); legs(lambda t,q:(q*26*bmp(.7,.88,1.2,1.6,t),40*bmp(.4,.55,.7,.86,t)*(q>0)))
    else:
        up=flow((0,0),(.42,-2.6),(.72,7),(1,0),(1.12,-1.2),(1.8,0)); life(L,1.4,3,2,lambda t:16*bmp(.45,.65,.95,1.2,t)); g=lambda b:flow((0,*b),(.3,66,-16,70,0),(.45,54,-18,84,0),(.72,158,24,6,0),(1.15,150,34,10,0),(1.8,*b)); arms(g(r),g(l))
        s.mv('body',lambda t:(-20*bmp(.1,.42,.5,.68,t)+10*bmp(.6,.75,1.1,1.5,t),0,0),None,lambda t:(1+.06*bmp(.2,.42,.46,.6,t),1-.1*bmp(.2,.42,.46,.6,t)+.05*bmp(.5,.68,.8,1,t),1+.06*bmp(.2,.42,.46,.6,t))); base_(None,lambda t:(0,up(t)[0],0)); s.mv('head',lambda t:(14*bmp(.55,.75,1.15,1.5,t)-10*bmp(.1,.4,.48,.6,t),0,0)); legs(lambda t,q:(10*q*bmp(.5,.7,.8,1,t),30*bmp(.5,.7,.8,1,t)))
    for q in(-1,1): s.mv(f'wr{q}',lambda t,q=q:(0,q*(6+18*sn(t*26)*bmp(.3,.5,1,1.4,t)),0))
    face(lambda t:'brave' if .08<t<.95 and base!='angry' else 'happy' if .95<=t<1.65 else base)
def taughtarts(s,life,arms,legs,base_,face,REST,base,aim):
    """배운 기술에 쓰는 동작. read: 주문서를 올려다보고 1.9에 깨닫는다. cast: .8에 두 손을 앞으로 내민다. call: .85에 두 손을 하늘로 든다. bow: .95까지 활을 당기고 1.2에 놓는다"""
    hold=aim or (0,0,0); D=lambda n,L,*a,**k: (s.clip(n,L,32),dance(s,True,life,arms,legs,base_,face,REST,hold,L,*a,**k))
    up=(-14,0,-14) if aim else (0,0,0); same=lambda *k:(k,k)
    r=((.35,58,20,64,0),(1,64,22,58,0),(1.5,60,20,66,0),(1.75,40,14,96,0),(2.05,164,34,8,0),(2.5,156,40,10,0))
    D('read',3,r,r,((.4,*up),(2.5,*up)),((.6,-4),(1.2,5),(1.7,0),(2.05,0)),((360,1.78,2.3),),((.5,.6),(1.2,1.4),(1.72,-3),(2.05,9),(2.4,8),(2.8,-.6)),((.4,9),(1.4,12),(1.75,-16),(2.05,12),(2.5,8)),((1.72,50,90),(2.05,-6,20),(2.5,30,70)),((1.72,48,88),(2.05,-14,30),(2.5,-10,30)),((1.6,8),(1.8,-26),(2.05,38),(2.5,20)),lambda t:'open' if False else 'happy' if 1.9<t<2.8 else 'smile' if base!='angry' else base)
    r=((.3,40,-8,104,0),(.55,30,6,124,0),(.8,92,6,2,0),(1.3,94,8,4,0),(1.7,70,30,30,0)); D('cast',2.4,r,r,((.5,*up),(.8,-60 if aim else 0,0,0),(1.3,-58 if aim else 0,0,0),(1.8,*up)),((.5,-10),(.8,4),(1.3,0)),(),((.5,-3.6),(.8,3),(1.3,2),(1.8,-.6)),((.5,10),(.8,-20),(1.3,-17),(1.8,0)),((.5,46,80),(.8,-24,20),(1.3,-22,24)),((.5,20,50),(.8,40,44),(1.3,36,44)),((.5,-24),(.8,36),(1.3,14)),lambda t:'brave' if .1<t<1.5 and base!='angry' else 'happy' if 1.6<t<2.2 else base)
    r=((.4,36,10,110,0),(.85,170,22,6,0),(1.6,162,40,10,0),(2.1,70,80,16,0)); D('call',2.8,r,r,((.4,*up),(.85,*up),(1.6,*up)),((.4,-8),(.85,4)),((360,.42,1.05),),((.4,-4.4),(.85,13),(1.6,12),(2.4,-.6)),((.4,-22),(.85,16),(1.6,12),(2.3,-4)),((.4,62,96),(.85,-10,14),(1.6,30,74)),((.4,60,94),(.85,-16,24),(1.6,-14,28)),((.4,-34),(.85,40),(1.6,12),(2.1,26)),lambda t:'shut' if .2<t<.7 else 'happy' if .85<t<2.4 else base)
    D('bow',2.4,((.35,84,-22,8,0),(.95,72,58,112,0),(1.18,72,60,116,0),(1.27,60,86,60,0),(1.6,60,60,40,0)),((.35,90,4,2,0),(1.18,91,4,0,0),(1.5,88,6,4,0)),((.4,*hold),(1.6,*hold)),((.35,6),(.95,-16),(1.18,-17),(1.3,-4)),(),((.35,-1),(.95,2),(1.18,2),(1.3,.4),(1.8,0)),((.95,5),(1.18,6),(1.3,-6),(1.7,0)),((.95,-14,20),(1.3,-20,24)),((.95,30,40),(1.3,26,36)),((.95,-10),(1.18,-14),(1.3,30),(1.7,6)),lambda t:'brave' if .1<t<1.4 and base!='angry' else 'happy' if 1.5<t<2.2 else base)
    for n,L in(('read',3),('bow',2.4)):   # 두 손이 비어야 하는 동작에서는 든 것을 잠깐 감춘다
        s.cur=s.clips[n]; s.L=L; s.n=round(L*32)
        for q in(('wp',) if aim else ('sd',) if 'sd' in s.piv else ()): s.mv(q,None,None,lambda t,L=L:(max(.001,1-bmp(0,.18,L-.22,L,t)),)*3)
def swordarts(s,life,arms,legs,base_,face,REST,base,FL):
    """달인의 쌍검 춤 dual(맞는 때 .42 .72 1.4 1.95 2.35), 명인의 만개 검무 bloom(칼이 떠나는 때 1.3, 꽂히는 때 1.75부터)"""
    r0,l0=REST; aim=(-138,0,26); mir=lambda k:(k[0],k[1],-k[2],-k[3]); lo=lambda v:-FL-v*1.75
    r=(*r0,0); l=(*l0,0); L=3.4; s.clip('dual',L,40)
    yaw=flow((0,0),(.28,-52),(.42,8),(.56,56),(.72,-8),(.9,-56),(1.15,0),(1.4,0),(1.62,-30),(2.55,0),(3.4,0)); spin=lambda t:720*sm(1.62,2.55,t)
    vel=lambda t:(yaw(min(L,t+.03))[0]+spin(min(L,t+.03))-yaw(max(0,t-.03))[0]-spin(max(0,t-.03)))/.06
    jump=flow((0,0),(.28,lo(2)),(.42,lo(3)),(.72,lo(2.6)),(.95,lo(3.4)),(1.15,8),(1.26,9),(1.4,lo(4)),(1.62,lo(5)),(1.8,4),(2.1,12),(2.4,4),(2.62,lo(6.6)),(2.95,lo(5.6)),(3.4,0))
    vup=lambda t:(jump(min(L,t+.03))[0]-jump(max(0,t-.03))[0])/.06
    life(L,1.2,3,4,lambda t:clamp(0,46,abs(vel(t))*.05)+34*bmp(2.5,2.64,2.9,3.2,t)+clamp(0,30,-vup(t)*.12))
    hi,ho=(150,26,40,0),(0,86,8,0)
    arms(flow((0,*r),(.28,64,40,94,-74),(.42,88,4,6,16),(.56,80,-8,34,86),(.72,60,24,60,40),(.9,60,44,60,0),(1.15,*hi),(1.4,74,-10,8,18),(1.62,40,60,30,0),(1.8,*ho),(2.4,*ho),(2.66,-30,44,16,0),(2.95,-30,44,16,0),(3.4,*r)),
         flow((0,*l),(.28,-20,50,40,0),(.42,20,50,60,0),(.56,64,40,94,-74),(.72,88,4,6,16),(.9,80,-8,34,86),(1.15,*hi),(1.4,74,-10,8,18),(1.62,40,60,30,0),(1.8,*ho),(2.4,*ho),(2.66,-30,44,16,0),(2.95,-30,44,16,0),(3.4,*l)),
         flow((0,*aim),(.28,-60,-146,0),(.42,-92,6,0),(.56,-84,122,0),(.72,-90,60,0),(.9,-60,-40,0),(1.15,20,-30,-10),(1.4,-78,38,0),(1.62,-90,-40,0),(1.8,-90,-92,0),(2.4,-90,-92,0),(2.66,-112,-150,0),(2.95,-112,-150,0),(3.4,*aim)),
         flow((0,-138,0,-26),(.28,-110,60,0),(.42,-80,120,0),(.56,-60,146,0),(.72,-92,-6,0),(.9,-84,-122,0),(1.15,20,30,10),(1.4,-78,-38,0),(1.62,-90,40,0),(1.8,-90,92,0),(2.4,-90,92,0),(2.66,-112,150,0),(2.95,-112,150,0),(3.4,-138,0,-26)))
    lean=flow((0,0),(.28,-10),(.42,-20),(.72,-20),(.95,-6),(1.15,16),(1.4,-36),(1.62,-14),(1.8,0),(2.4,0),(2.64,-34),(2.95,-28),(3.4,0)); s.mv('body',lambda t:(lean(t)[0],yaw(t)[0],0)); base_(lambda t:(0,spin(t),0),lambda t:(0,jump(t)[0],-6*bmp(.3,.42,.8,1.1,t)-7*bmp(1.26,1.4,1.7,2,t)))
    s.mv('head',lambda t:(-.6*lean(t)[0],clamp(-52,52,-.8*yaw(t)[0]),0))
    A_=flow((0,10,16),(.28,-14,34),(.42,-40,18),(.56,-38,20),(.72,50,46),(.9,50,48),(1.15,70,110),(1.4,50,60),(1.62,40,60),(1.8,14,40),(2.4,14,60),(2.64,-10,92),(2.95,-10,92),(3.4,10,16)); B_=flow((0,10,16),(.28,52,52),(.42,48,44),(.56,46,42),(.72,-38,18),(.9,-38,18),(1.15,40,100),(1.4,-34,30),(1.62,-20,30),(1.8,-10,30),(2.4,-10,30),(2.64,84,96),(2.95,84,96),(3.4,10,16)); legs(lambda t,q:(A_ if q>0 else B_)(t))
    for q in(-1,1): s.mv(f'wr{q}',lambda t,q=q:(0,q*(6+30*bmp(.9,1.1,1.2,1.4,t)-24*bmp(1.6,1.8,2.4,2.6,t)+34*bmp(2.55,2.7,2.9,3.2,t)+3*sn(t*30)),0))
    drag=lambda t:(clamp(-34,16,vup(t)*.11),0,clamp(-34,34,vel(t)*.04)); s.mv('lockw',lambda t:drag(max(0,t-.06))); s.mv('tail',lambda t:tuple(.6*v for v in drag(max(0,t-.12))))
    face(lambda t:'brave' if .08<t<3 else 'happy' if t<3.3 else base,lambda t:(clamp(-1,1,-yaw(t)[0]*.012),0))
    # 칼을 높이 들어 꽃잎 칼날을 띄우고, 앞으로 겨누면 한꺼번에 날아간다
    L=3.4; s.clip('bloom',L,40); yw=flow((0,0),(.35,-20),(.7,-34),(1.12,-40),(1.3,16),(1.9,20),(2.5,10),(3.4,0)); up=flow((0,0),(.3,-9),(.7,9),(1.12,11),(1.3,-4),(1.9,-3),(2.6,-2),(3.4,0)); life(L,1.6,3,8,lambda t:24*bmp(.3,.6,1.1,1.5,t)); 
    arms(flow((0,*r),(.35,40,30,60,0),(.7,166,10,8,0),(1.12,172,8,14,0),(1.3,90,0,2,6),(1.9,88,0,4,8),(2.5,30,50,20,0),(3.4,*r)),flow((0,*l),(.35,50,20,60,0),(.7,20,80,20,0),(1.12,10,96,20,0),(1.3,-30,60,20,0),(1.9,-26,56,24,0),(2.5,10,40,20,0),(3.4,*l)),
         flow((0,*aim),(.35,-90,-60,0),(.7,4,0,0),(1.12,14,0,0),(1.3,-90,0,0),(1.9,-88,4,0),(2.5,-104,-90,0),(3.4,*aim)),flow((0,-138,0,-26),(.7,-90,92,0),(1.12,-80,96,0),(1.3,-110,150,0),(1.9,-110,150,0),(3.4,-138,0,-26)))
    ln=flow((0,0),(.35,-14),(.7,8),(1.12,14),(1.3,-20),(1.9,-16),(2.6,0),(3.4,0)); s.mv('body',lambda t:(ln(t)[0],yw(t)[0],0)); base_(None,lambda t:(0,up(t)[0],-6*bmp(1.12,1.3,2,2.8,t))); s.mv('head',lambda t:(-.5*ln(t)[0]+14*bmp(.4,.7,1.1,1.25,t),-.8*yw(t)[0],0)); legs(lambda t,q:(10+q*26*bmp(.3,.6,2,2.8,t),16+40*bmp(.3,.6,2,2.8,t)*(q>0)))
    for q in(-1,1): s.mv(f'wr{q}',lambda t,q=q:(0,q*(8+30*bmp(.3,.65,1.15,1.35,t)+5*sn(t*24)),0))
    s.mv('lockw',lambda t:(-20*bmp(1.15,1.4,2,2.8,t)+10*bmp(.4,.7,1.1,1.3,t),0,0)); face(lambda t:'brave' if .1<t<2.3 else 'happy' if t<3.1 else base)
if __name__=='__main__':
    import os; os.makedirs(OUT,exist_ok=True)
    for k in KIND:
        for a in(2,1,0):
            n=('teen_','adult_','grown_')[a]+k
            if ONLY and n not in ONLY and k not in ONLY: continue
            look=F3.LOOK[k]
            if a<2: F3.LOOK[k]=(*MSK[k],*look[3:])
            kid(k,a); F3.LOOK[k]=look
