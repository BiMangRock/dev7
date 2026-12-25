"""여명 교단의 신도 여섯과 신의 저울, 빛의 창. 실행: python3 flock.py <결과 폴더>
신도는 이미 죄를 씻은 영혼이라 눈물을 흘리며 죄인을 달랜다. 픽셀이 두 배 촘촘하다 (게임에서는 0.5배)."""
import sys
from dawn import *
from dawn import feather as fea
RED_=ramp('4a0c18 8a1c28 c03838 e06050 f09880'); NAV=ramp('141a38 24305c 3c4c84 6478b0 9cb0dc'); WOO=ramp('2c1a10 4c3018 704a28 98683c c09058'); SIL=ramp('5c6078 8c94ac bcc4d4 e4e8f0 ffffff'); FLM=ramp('ff9c2c ffc848 ffec90 fffce0')
APR=ramp('c86c3c e89050 fcb878 ffdca8 fff2dc'); RSE=ramp('b04c6c d87490 f0a0b4 fccdd4 fff0f0')
KINDS=dict(candle=APR,choir=RSE,knight=GO,bell=WOO,confessor=NAV,martyr=RED_)
def person(k):
    m=Model(k,256,256,seed=31); G=m.G; AC=KINDS[k]; kn=k=='knight'
    def C(name,g,org,size,paint,infl=0,share=None):
        m.C(name,g,org,size,paint,infl,share)
    wh=lambda b=3.6,k=4:(lambda f,x,y,w,h: cl(WH,round(b+SH[f]*.7-((x+OFF[f])%k==k-1)*.8+((x+OFF[f])%k==1)*.4)))
    go=lambda b=2.8:(lambda f,x,y,w,h: cl(GO,round(b+SH[f]*.6+(y==0)*.9-(y==h-1 and h>1)*.8+m.n(.12)*.5)))
    ac=lambda b=2.4,rp=None:(lambda f,x,y,w,h: cl(rp or AC,round(b+SH[f]*.6-((x+OFF[f])%3==2)*.6+m.n(.1)*.5)))
    G('root',None,Z); G('fig','root',Z); W=26
    # 다리와 신발
    for s,n in((1,'right'),(-1,'left')):
        x=s*3.5; G(n+'_leg','fig',(x,W,0)); C(n+'_leg',n+'_leg',(x-2.5,3,-2.5),(5,W-3,5),m.plate(SIL,2.6,GO,False) if kn else wh(2.4)); C(n+'_foot',n+'_leg',(x-3,0,-5),(6,4,8),m.plate(SIL,3,GO,False) if kn else ac(1.6,WOO))
    G('body','fig',(0,W,0)); G('skirt','fig',(0,W+1,0))
    # 치맛자락 여덟 장
    LS=(11,8) if kn else (12,11)
    for i in range(8):
        a=45*i+22.5; at=(-4.6*sn(rad(a)),W+1,-3.6*cs(rad(a))); par='skirt'; x,y,z=at; front=i in(0,7)
        for j,l in enumerate(LS):
            w=(7,9)[j]; n=f'sk{i}_{j}'; G(n,par,(x,y,z),(11,a,0) if j==0 else (2,0,0))
            def p(f,x,y,w,h,j=j,front=front):
                if j and y>=h-3: return cl(GO,3+(x%2)*.8) if y==h-3 else cl(AC,2.6+(x%3==1)*.6) if y<h-1 or x%2 else None
                if x in(0,w-1) and front: return cl(GO,3)
                return cl(WH,round(3.9-(x%3==2)*.9-(f=='south')*1-(j==0)*.2))
            C(n,n,(x-w/2,y-l,z-.5),(w,l,1),trim(p,1) if j else p,0,share=f'sk{j}{front}'); par=n; y-=l
    # 몸통
    C('torso','body',(-6,W,-3.5),(12,17,7),m.on(m.plate(SIL,3,GO),'north',SUN,dict(g=GO[3],Y=lit(GO[5])),2,3) if kn else wh(3.7)); C('belt','body',(-6,W,-3.5),(12,3,7),go(2.6) if k!='martyr' else ac(2.4),.4)
    if not kn: # 앞에 늘어진 띠
        for s in(-1,1): 
            if k!='martyr': C(f'stl{s+1}','body',(s*3.5-1.5,W+2,-4.2),(3,15,1),lambda f,x,y,w,h: cl(GO,3) if y in(0,h-1) else lit(GO[4]) if x==1 and y%5==2 else cl(AC,2.6-(x==2)*.6),.05,share='stl')
        for i in range(10): a=36*i+18; at=(-3.4*sn(rad(a)),W+17.5,-2.8*cs(rad(a))); n=f'cp{i}'; G(n,'body',at,(48,a,0)); C(n,n,(at[0]-3.5,at[1]-(10 if k=='choir' else 8),at[2]-.5),(7,10 if k=='choir' else 8,1),trim(lambda f,x,y,w,h: None if k=='choir' and y==h-1 and x%2 else cl(GO,3.4) if y>=h-2 else cl(AC if k in('confessor','choir') else WH,(2.8 if k in('confessor','choir') else 3.9)-(x%3==2)*.8),0),.05,share='cp')
    # 머리: 두건과 해가 그려진 눈가리개
    HY=W+18; G('head','body',(0,HY,0))
    face=["ssssssssssss","ssssssssssss","bbbbbbbbbbbb","bbbbbggbbbbb"[:12],"bbbbgYYgbbbb","bbbbbggbbbbb","bbbbbbbbbbbb","ssssssssssss","sssssnnsssss","ssssssssssss","ssssmmmmssss","ssssssssssss"]
    face[7]='sTssssssssTs'; face[8]='sTsssnnsssTs'; face[9]='ssssssssssTs' # 눈가리개 밑으로 흐르는 눈물
    pf=dict(s=SKIN_[2],n=SKIN_[1],m=ROSE,b=WH[4],g=GO[3],Y=lit(GO[4]),T=lit(rgb('#8cd4ff')))
    def hd(f,x,y,w,h):
        if f=='north': return pf[face[y][x]]
        if f in('east','west') and 2<=y<=6: return cl(WH,4.2)
        return pf['s'] if f!='up' else cl(HAIR,2)
    C('skull','head',(-6,HY,-6),(12,12,11),hd)
    G('mouth','head',(0,HY+1.5,-6)); C('mouth','mouth',(-1,HY+.5,-6.2),(2,2,1),lambda f,x,y,w,h: rgb('#6a2430'),.02)
    if kn: # 날개 달린 투구
        helm=lambda f,x,y,w,h: (cl(GO,3.4) if x in(6,7) or y==h-1 else cl(SIL,round(3+SH[f]*.5+(y==0)))) if f!='north' or y<5 else (lit(FLM[2]) if y in(6,7) and 2<=x<=11 and x not in(6,7) else cl(SIL,3.2-(y%3==2)) if x not in(6,7) else cl(GO,3.4))
        C('helm','head',(-7,HY-1,-7),(14,15,13),helm)
        for s in(-1,1): G(f'hw{s+1}','head',(s*7,HY+9,0),(-20,0,s*18)); [C(f'hw{s+1}{q}',f'hw{s+1}',(s*7-.5,HY+8+q*1.5,-1+q*3.4),(1,13-q*3,4),lambda f,x,y,w,h: lit(cl(FEA,4-y/h*0-(y<2)*1.4)) if not(y==0 and x==w-1) else None,share=f'hw{q}') for q in range(3)]
        C('crest','head',(-1,HY+13,-6),(2,5,13),go(3.2))
    elif k=='confessor': # 챙 넓은 모자와 고해소 격자 가리개
        C('brim','head',(-10,HY+11,-10),(20,2,19),lambda f,x,y,w,h: cl(GO,3) if f not in('up','down') else cl(AC,1.8+((x+y)%5==0)),0); C('crown','head',(-6,HY+13,-6),(12,6,11),lambda f,x,y,w,h: cl(GO,3.4) if y>=h-2 and f!='up' else cl(AC,2.2+SH[f]*.5))
        C('grille','head',(-7,HY-3,-7.4),(14,14,1),lambda f,x,y,w,h: cl(GO,3.4) if x in(0,w-1) or y in(0,h-1) else cl(GO,2.6) if (x+y)%4==0 or (x-y)%4==0 else None,0)
        for s in(-1,1): G(f'tas{s+1}','head',(s*9,HY+11,-3)); C(f'tas{s+1}',f'tas{s+1}',(s*9-1,HY-3,-4),(2,14,2),lambda f,x,y,w,h: lit(GO[4]) if y%5==4 else cl(AC,2.8),0,share='tas')
        C('hback','head',(-6.5,HY-1,2),(13,12,4),wh(3.4),.1)
    else:
        hood=lambda f,x,y,w,h: cl(GO,3.4) if f=='north' else cl(WH,round(4+SH[f]*.6-((x+OFF[f])%4==3)*.8))
        C('hd_t','head',(-7,HY+11,-7),(14,3,13),hood); C('hd_b','head',(-7,HY-2,4),(14,14,2),hood); [C(f'hd_s{s+1}','head',(5.6 if s>0 else -7.6,HY-2,-6.4),(2,14,12),hood) for s in(-1,1)]
        C('hd_p','head',(-4,HY+13,-2),(8,3,8),wh(3.6))
    # 팔
    for s,n in((1,'right'),(-1,'left')):
        x=s*8.5; AY=W+15; G(n+'_arm','body',(x,AY,0),(0,0,s*5)); C(n+'_up',n+'_arm',(x-3,AY-9,-3),(6,11,6),m.plate(SIL,3,GO,False) if kn else wh(3.6,3),.1)
        if kn: C(n+'_pd',n+'_arm',(x-4.5,AY-2,-4.5),(9,6,9),m.plate(GO,2.8,None,False),.2)
        G(n+'_fore',n+'_arm',(x,AY-9,0)); C(n+'_fo',n+'_fore',(x-3.5,AY-17,-3.5),(7,9,7),m.plate(SIL,3,GO,False) if kn else (lambda f,i,j,w,h: cl(GO,3.4) if j==h-1 else cl(AC,2.6) if j>=h-3 else cl(WH,round(3.9-(i%3==2)*.8)))); G(n+'_hand',n+'_fore',(x,AY-18,0)); C(n+'_hand',n+'_hand',(x-2,AY-21,-2),(4,5,4),(lambda f,i,j,w,h: cl(SIL,3)) if kn else (lambda f,i,j,w,h: cl(SKIN_,2+SH[f]*.4)))
    rx,lx,hy=8.5,-8.5,W+15-19
    def flame(nm,g,at,s=1):
        x,y,z=at; G(nm,g,(x,y,z)); [C(f'{nm}{q}',nm,(x-w/2,y+o,z-w/2),(w,l,w),lambda f,i,j,W_,h,q=q: lit(FLM[min(3,1+q+(j>h//2))]),share=f'fl{q}{s}') for q,(w,l,o) in enumerate(((3*s,4*s,0),(1*s,3*s,4*s-1)))]
    # ---- 종류마다 다른 물건
    if k=='candle':
        for i in range(5): a=72*i; at=(6.6*sn(rad(a)),HY+13.5,-.5-6*cs(rad(a))); C(f'cc{i}','head',(at[0]-1,at[1],at[2]-1),(2,5,2),wh(4.2),share='cc'); flame(f'cf{i}','head',(at[0],at[1]+5,at[2]))
        C('ccr','head',(-7.5,HY+12,-7.5),(15,2,14),go(3),.1)
        G('item','right_hand',(rx,hy,0)); C('pole','item',(rx-1,hy-18,-1),(2,42,2),go(3)); C('arm','item',(rx-7,hy+22,-1),(14,2,2),go(3.2)); 
        for i,(o,l) in enumerate(((-7,7),(-1.5,11),(4,7))): C(f'cd{i}','item',(rx+o,hy+24,-1.5),(3,l,3),wh(4.2),share=f'cd{l}'); flame(f'if{i}','item',(rx+o+1.5,hy+24+l,0),1)
    if k=='choir':
        G('item','left_hand',(lx,hy,0),(-90,0,0)); 
        for s in(-1,1): G(f'pg{s+1}','item',(lx+4,hy+1,0),(0,s*14,0)); C(f'pg{s+1}',f'pg{s+1}',(lx+4 if s>0 else lx-5,hy-6,-1),(9,13,2),lambda f,x,y,w,h: cl(AC,2) if f=='south' else cl(GO,3) if x in(0,w-1) or y in(0,h-1) else lit(GO[2]) if y%3==1 and x%4!=3 else cl(WH,4.6),share='pg')
    if kn:
        G('shield','left_fore',(lx-4,hy+8,0)); SH_=lambda f,x,y,w,h: None if abs(x-(w-1)/2)>w/2-max(0,y-h*.62)*.95 or f=='down' else cl(GO,3.4) if x in(0,1,w-1,w-2) or y<2 or abs(x-(w-1)/2)>w/2-2.2-max(0,y-h*.62)*.95 else lit(GO[5] if SUN[(y-8)//2][(x-4)//2]=='Y' else GO[4]) if f=='north' and 4<=x<18 and 8<=y<22 and SUN[(y-8)//2][(x-4)//2]!='.' else cl(SIL,3.4+(abs(x-w/2)<1))
        C('shield','shield',(lx-11,hy-10,-7),(22,34,2),trim(SH_,14),0)
        G('sword','right_hand',(rx,hy,0),(-90,0,0)); C('hilt','sword',(rx-1,hy-6,-1),(2,12,2),ac(2,WOO)); C('pom','sword',(rx-2,hy-9,-2),(4,4,4),go(3)); C('guard','sword',(rx-8,hy+6,-1.5),(16,3,3),go(3.2)); C('blade','sword',(rx-3,hy+9,-.5),(6,44,1),lambda f,x,y,w,h: None if f=='up' or y<3 and abs(x-2.5)>y+.6 else lit(FLM[3]) if x in(2,3) else cl(SIL,3.6-(x>3)*.8))
    if k=='bell':
        G('item','right_hand',(rx,hy,0)); C('pole','item',(rx-1.5,hy-22,-1.5),(3,62,3),ac(2.4,WOO)); C('hook','item',(rx-1.5,hy+37,-15),(3,3,16),ac(2.4,WOO)); C('cap_','item',(rx-2,hy+40,-2),(4,3,4),go(3.2)); bx,by,bz=rx,hy+37,-12; G('gong','item',(bx,by,bz)); bl=lambda b,dn=0:(lambda f,x,y,w,h: cl(GO,round(b+SH[f]*.5+(x==1)*1.2-(x>w-3)*.8+(y==h-1)*.8)) if f!='down' else GO[0])
        C('g0','gong',(bx-1,by-3,bz-1),(2,3,2),go(3)); C('g1','gong',(bx-4,by-8,bz-4),(8,5,8),bl(3)); C('g2','gong',(bx-5,by-15,bz-5),(10,7,10),m.on(bl(2.9),'north',SUN,dict(g=GO[4],Y=lit(GO[5])),1,0)); C('g3','gong',(bx-7,by-18,bz-7),(14,3,14),bl(3.2)); G('clap','gong',(bx,by-6,bz)); C('clap','clap',(bx-1.5,by-21,bz-1.5),(3,5,3),go(2.4))
    if k=='confessor':
        G('item','right_hand',(rx,hy,0)); G('ch','item',(rx,hy-1,0)); [C(f'ch{q}','ch',(rx-.5,hy-4-q*3,-.5),(1,3,1),go(2.4+q%2),share=f'ch{q%2}') for q in range(4)]; C('cs1','ch',(rx-3,hy-20,-3),(6,6,6),lambda f,x,y,w,h: lit(FLM[2]) if f not in('up','down') and 1<=x<=4 and x%2 and 1<=y<=4 else cl(GO,3+SH[f]*.5)); C('cs2','ch',(rx-2,hy-14,-2),(4,2,4),go(3.2)); C('cs3','ch',(rx-2,hy-22,-2),(4,2,4),go(2.6))
        G('item2','left_hand',(lx,hy,0),(-90,0,0)); C('tome','item2',(lx-1,hy-6,-6),(3,12,10),lambda f,x,y,w,h: cl(WH,4) if f in('up','down','south') else cl(GO,3) if x in(0,w-1) and y in(0,h-1) else cl(AC,2.4))
    if k=='martyr':
        for i in range(8): a=45*i; at=(-7*sn(rad(a)),HY+12.5,-.5-6.6*cs(rad(a))); G(f'tr{i}','head',at,(-34,a,0)); C(f'tr{i}',f'tr{i}',(at[0]-1,at[1],at[2]-1),(2,7,2),lambda f,x,y,w,h: lit(GO[5]) if y==0 else cl(GO,2.8+SH[f]*.4),share='tr')
        C('trb','head',(-7.5,HY+11,-7.5),(15,2,14),ac(2),.1); G('heart','body',(0,W+10,-5)); C('heart','heart',(-3,W+7,-8),(6,6,5),lambda f,x,y,w,h: lit(FLM[3 if 0<x<w-1 and 0<y<h-1 else 1]))
        for x in(-4,-1,2): C(f'cg{x}','body',(x+.0,W+5,-9),(1,11,1),go(3.2),share='cg')
        for y in(4,15): C(f'cgb{y}','body',(-5,W+y,-9),(10,1,6),go(3),share='cgb')
        for s in(-1,1): G(f'sash{s+1}','body',(s*2.5,W+1,-5)); C(f'sash{s+1}',f'sash{s+1}',(s*2.5-2,W-15,-5.5),(4,16,1),trim(lambda f,x,y,w,h: None if y>h-1-x else cl(AC,2.6-(x==3)*.8),1),share='sash')
    # ================================ 움직임
    names={g['name'] for g in m.groups}
    HOLD=dict(candle=dict(right_arm=(34,0,8),right_fore=(56,0,0),right_hand=(-90,0,0),left_arm=(30,0,-4),left_fore=(60,0,20)),choir=dict(right_arm=(30,-10,4),right_fore=(76,0,-24),left_arm=(30,10,-4),left_fore=(66,0,10),left_hand=(-10,0,0)),
      knight=dict(right_arm=(26,0,8),right_fore=(40,0,0),right_hand=(-30,0,0),left_arm=(40,0,-6),left_fore=(50,0,0),left_hand=Z),
      bell=dict(right_arm=(30,0,6),right_fore=(60,0,0),right_hand=(-90,0,0),left_arm=(34,0,0),left_fore=(70,0,26)),confessor=dict(right_arm=(40,0,10),right_fore=(50,0,0),right_hand=(-90,0,0),left_arm=(24,0,-4),left_fore=(74,0,18)),martyr=dict(right_arm=(14,0,24),right_fore=(30,0,0),left_arm=(14,0,-24),left_fore=(30,0,0)))[k]
    def soft(L,a=1,k_=1,back=0):
        t={f'sk{i}_{j}':{R:wv(L,lambda u:(a*(1.4+j*1.6)*sn(k_*u-j*.9-i*.78)-back*cs(rad(45*i+22.5)),0,0))} for i in range(8) for j in range(2)}
        for g in names:
            if g[:2] in('cf','if') and g[2:].isdigit(): t[g]={S:wv(L,lambda u:(1+.12*sn(3*k_*u+len(t)),1+.22*sn(4*k_*u+len(t)),1+.12*sn(3*k_*u+len(t))),16)}
            if g.startswith(('tas','sash')): t[g]={R:wv(L,lambda u:(a*4*sn(k_*u+len(t)),0,a*3*sn(k_*u)))}
        t['mouth']={S:[[0,.9,.4,1],[L,.9,.4,1]]}
        if k=='bell': t['gong']={R:wv(L,lambda u:(0,0,a*4*sn(k_*u)))}; t['clap']={R:wv(L,lambda u:(0,0,-a*8*sn(k_*u-.6)))}
        if k=='confessor': t['ch']={R:wv(L,lambda u:(a*7*sn(k_*u),0,a*5*sn(k_*u+1)))}
        if k=='martyr': t['heart']={S:wv(L,lambda u:(1+.1*sn(2*k_*u),)*3)}
        return t
    def anim(name,L,*tr):
        t={}
        for q in tr:
            for b,c in q.items():
                if b in names: t[b]={**t.get(b,{}),**c}
        if kn and 'left_arm' in t and R in t['left_arm']:
            A,F=t['left_arm'][R],t['left_fore'][R]; n=max(2,len(A)); t['shield']={R:[[a[0],-a[1]-sample(F,a[0])[0],0,8] for a in A]}
        m.anim[name]=dict(length=L,tracks=t)
    def sway(L,amp=1,**b): return {q:{R:wv(L,lambda u:tuple(c+amp*1.6*sn(u+i*.8+j*1.3)*(0 if q.endswith('hand') else 1) for j,c in enumerate(v)))} for i,(q,v) in enumerate(b.items())}
    def keys(T,**b): return {q:{R:[[t,*v] for t,v in zip(T,vs)]} for q,vs in b.items()}
    H=HOLD; full=lambda **o:{**dict(body=Z,head=(-2,0,0),right_hand=Z,left_hand=Z),**H,**o}
    anim('idle',3,soft(3),sway(3,1,**full()),{'fig':{P:wv(3,lambda u:(0,.3*sn(u)-.3,0))}})
    L=1; leg=lambda L,a:{'right_leg':{R:wv(L,lambda u:(a*sn(u),0,0))},'left_leg':{R:wv(L,lambda u:(-a*sn(u),0,0))}}
    anim('walk',L,soft(L,1.6,1,7),sway(L,2,**full(body=(-5,0,0),head=(4,0,0))),leg(L,28),{'fig':{P:wv(L,lambda u:(0,abs(sn(u))*1.2,0),16)}})
    knee={'right_leg':{R:[[0,-72,0,4],[3,-72,0,4]]},'left_leg':{R:[[0,-72,0,-4],[3,-72,0,-4]]}}; down=lambda L,y:{'fig':{P:wv(L,lambda u:(0,y+.4*sn(u),0))}}
    clasp=dict(right_arm=(44,-26,0),right_fore=(84,0,-20),left_arm=(44,26,0),left_fore=(84,0,20))
    anim('pray',3,soft(3,.6),sway(3,.8,**{**full(body=(-6,0,0),head=(-14,0,0)),**({} if k in('candle','bell','knight','choir') else clasp)}),knee,down(3,-17))
    # 종류마다 하는 일
    if k=='candle': anim('act',1.6,soft(1.6,1.4),keys((0,.4,.62,.85,1.6),body=[Z,(8,-16,0),(-12,14,0),(-8,8,0),Z],right_arm=[H['right_arm'],(120,0,20),(84,0,0),(70,0,0),H['right_arm']],right_fore=[H['right_fore'],(40,0,0),(10,0,0),(20,0,0),H['right_fore']],right_hand=[(-90,0,0),(-60,0,0),(-50,0,0),(-60,0,0),(-90,0,0)],left_arm=[H['left_arm'],(40,0,-40),(10,0,-30),(10,0,-20),H['left_arm']],left_fore=[H['left_fore'],(30,0,0),(20,0,0),(30,0,0),H['left_fore']],head=[Z,(6,0,0),(-4,0,0),Z,Z]))
    elif k=='choir':
        anim('act',2.4,soft(2.4,1.2),sway(2.4,2.4,**full(body=(4,0,0),head=(14,0,0))),{'mouth':{S:wv(2.4,lambda u:(1.6+.4*sn(2*u),1.7+.7*sn(3*u),1),12)},'body':{R:wv(2.4,lambda u:(4,0,5*sn(u)))}})
    elif kn:
        g=dict(body=(-8,18,0),head=(0,-14,0),right_arm=(20,0,20),right_fore=(50,0,0),right_hand=(-30,0,0),left_arm=(78,16,0),left_fore=(14,0,0)); anim('act',2,soft(2,.6),sway(2,.7,**g),{'right_leg':{R:[[0,-20,0,4],[2,-20,0,4]]},'left_leg':{R:[[0,22,0,-6],[2,22,0,-6]]},'fig':{P:[[0,0,-2,0],[2,0,-2,0]]}})
        T=(0,.5,.72,.9,1.5); A_=dict(right_arm=(44,-22,0),right_fore=(40,0,-14),left_arm=(44,26,0),left_fore=(40,0,34))
        anim('swing',1.5,soft(1.5,2),keys(T,body=[Z,(14,-34,0),(-16,30,0),(-14,36,0),Z],head=[Z,(0,26,0),(0,-20,0),(0,-20,0),Z],right_arm=[A_['right_arm'],(150,-10,20),(60,-20,0),(40,-26,0),A_['right_arm']],left_arm=[A_['left_arm'],(150,30,10),(60,34,0),(40,30,0),A_['left_arm']],right_fore=[A_['right_fore'],(50,0,-10),(4,0,-10),(10,0,-10),A_['right_fore']],left_fore=[A_['left_fore'],(50,0,30),(10,0,30),(16,0,30),A_['left_fore']],right_hand=[Z,(20,0,0),(-30,0,0),(-40,0,0),Z],right_leg=[Z,(-16,0,0),(26,0,0),(26,0,0),Z],left_leg=[Z,(16,0,0),(-24,0,0),(-24,0,0),Z]))
    elif k=='bell': anim('act',1.6,soft(1.6,1),sway(1.6,1,**full(body=(4,0,0))),{'gong':{R:wv(1.6,lambda u:(0,0,30*sn(u)),12)},'clap':{R:wv(1.6,lambda u:(0,0,-44*sn(u-.5)),12)},'right_arm':{R:wv(1.6,lambda u:(H['right_arm'][0]+4*sn(u),0,6+6*sn(u)))}})
    elif k=='confessor': anim('act',2,soft(2,1),sway(2,1,**full(right_arm=(84,0,10),right_fore=(20,0,0),right_hand=(-104,0,0),head=(4,0,0))),{'ch':{R:wv(2,lambda u:(34*sn(u),0,8*sn(2*u)),12)}})
    else: anim('act',1.2,soft(1.2,2.4,2),sway(1.2,3,**full(body=(12,0,0),head=(24,0,0),right_arm=(20,0,84),left_arm=(20,0,-84),right_fore=(10,0,0),left_fore=(10,0,0))),{'heart':{S:wv(1.2,lambda u:(1.25+.18*sn(2*u),)*3)}})
    anim('hurt',.5,soft(.5,2),keys((0,.1,.5),body=[Z,(18,0,6),Z],head=[Z,(16,0,0),Z],**{q:[v,(v[0]*.5,0,(36 if q[0]=='r' else -36) if 'arm' in q else 0),v] for q,v in H.items() if not q.endswith('hand')}))
    # 두 팔을 벌려 죄인을 붙든다 / 밀려나 주저앉는다
    anim('embrace',2,soft(2,1),sway(2,1.6,**full(body=(-12,0,0),head=(10,0,6),right_arm=(78,14,8),left_arm=(78,-14,-8),right_fore=(26,0,-16),left_fore=(26,0,16),**({'right_hand':(-90,0,0)} if k in('candle','bell','confessor') else {}))))
    anim('pushed',1.6,soft(1.6,2),keys((0,.16,.5,1.1,1.6),body=[Z,(24,0,6),(14,0,0),(4,0,0),Z],head=[Z,(18,0,0),(-10,0,0),(-6,0,0),Z],**{q:[v,(v[0]*.6,0,(40 if q[0]=='r' else -40) if 'arm' in q else 0),(v[0]*.8,0,(20 if q[0]=='r' else -20) if 'arm' in q else 0),v,v] for q,v in H.items() if not q.endswith('hand')}),{'right_leg':{R:[[0,0,0,0],[.16,-24,0,0],[.5,18,0,0],[1.1,0,0,0],[1.6,0,0,0]]},'left_leg':{R:[[0,0,0,0],[.16,14,0,0],[.5,-20,0,0],[1.1,0,0,0],[1.6,0,0,0]]}})
    fl=full(body=(0,0,0),head=(-10,0,0),right_arm=(20,0,60),left_arm=(20,0,-60),right_fore=(20,0,0),left_fore=(20,0,0),right_hand=Z)
    anim('lie',3,soft(3,.1),sway(3,.1,**fl),{'fig':{R:[[0,84,0,0],[3,84,0,0]],P:[[0,0,4,0],[3,0,4,0]]}})
    anim('float',2,soft(2,2,1,0),sway(2,2,**full(body=(8,0,0),head=(18,0,0),**({} if k in('candle','bell') else dict(right_arm=(20,0,60),left_arm=(20,0,-60))))),{'right_leg':{R:[[0,-14,0,2],[2,-14,0,2]]},'left_leg':{R:[[0,-24,0,-2],[2,-24,0,-2]]}})
    m.save(OUT)
def props():
    m=Model('spear',128,64,seed=6); m.G('root',None,Z); m.G('sp','root',Z) # 창끝이 -Z를 향한다
    m.C('sh','sp',(-1,-1,-14),(2,2,44),lambda f,x,y,w,h: lit(cl(GO,4+(x+y)%2*.6))); m.C('gd','sp',(-5,-.5,-15),(10,1,4),lambda f,x,y,w,h: lit(GO[3+(x%2)])); m.C('gd2','sp',(-.5,-5,-15),(1,10,4),lambda f,x,y,w,h: lit(GO[3+(y%2)]))
    m.C('h1','sp',(-3,-.5,-26),(6,1,12),lambda f,x,y,w,h: lit(GO[5]) if f in('up','down') and 1<x<4 else lit(GO[4])); m.C('h2','sp',(-1.5,-.5,-34),(3,1,8),lambda f,x,y,w,h: lit(GO[5])); m.C('h3','sp',(-.5,-2,-30),(1,4,14),lambda f,x,y,w,h: lit(GO[5]))
    m.anim=dict(idle=dict(length=1,tracks={})); m.save(OUT)
    m=Model('scales',256,256,seed=6); g=lambda b=2.8:(lambda f,x,y,w,h: cl(GO,round(b+SH[f]*.6+(y==0)*.8-(y==h-1 and h>1)*.7+((x+y)%9==0)*.8))); m.G('root',None,Z); m.G('beam','root',(0,96,0))
    m.C('post','root',(-2,14,-2),(4,84,4),lambda f,x,y,w,h: lit(GO[4]) if y%16==3 and x in(1,2) else cl(GO,2.8+SH[f]*.5)); 
    for i,(r,y) in enumerate(((14,0),(10,4),(6,8))): m.C(f'base{i}','root',(-r,y,-r),(2*r,4,2*r),g(2.8))
    m.C('bar','beam',(-42,95,-1.5),(84,4,3),lambda f,x,y,w,h: lit(GO[5]) if x%14==6 and y in(1,2) and f in('north','south') else cl(GO,3+SH[f]*.6-(y==h-1)*.8)); m.C('hub','beam',(-5,92,-3),(10,10,6),m.on(g(3),'north',SUN,dict(g=lit(GO[4]),Y=lit(GO[5])),1,1))
    for s in(-1,1): m.G(f'hw{s+1}','root',(0,104,0),(0,0,s*66)); [m.G(f'hw{s+1}{q}',f'hw{s+1}',(0,104,q*.2),(0,0,-s*(q-1)*24)) or m.C(f'hw{s+1}{q}',f'hw{s+1}{q}',(-4,82-6*(q==1),q*.2),(8,24+6*(q==1),0),fea(m,1,24+6*(q==1),8,FEA),0,share=f'hf{q==1}') for q in range(3)]
    m.C('eye','root',(-3,102,-3),(6,6,6),m.gem(GO+[GO[5]]))
    for s,n in((1,'r'),(-1,'l')):
        x=s*40; m.G('pan_'+n,'beam',(x,96,0)); 
        for q,(dx,dz) in enumerate(((-10,-10),(10,-10),(-10,10),(10,10))): m.G(f'c{n}{q}','pan_'+n,(x,96,0),(math.degrees(math.atan2(-dz,40)),0,math.degrees(math.atan2(dx,40)))); m.C(f'c{n}{q}',f'c{n}{q}',(x-.5,53.5,-.5),(1,43,1),lambda f,x,y,w,h: cl(GO,2.4+(y%3==0)*1.6),share='chain')
        m.C('p1'+n,'pan_'+n,(x-13,52,-13),(26,3,26),lambda f,x,y,w,h: cl(GO,3.4 if (x in(0,w-1) or y in(0,h-1)) else 1.8+((x-12.5)**2+(y-12.5)**2<60)*.8) if f in('up','down') else cl(GO,3+(x%4==0)),share='p1'); m.C('p2'+n,'pan_'+n,(x-8,49,-8),(16,3,16),g(2.4),share='p2')
    m.anim=dict(idle=dict(length=1,tracks={})); m.save(OUT)
if __name__=='__main__':
    for k in KINDS: person(k)
    props()
