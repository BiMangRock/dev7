from zkit import *
def necro():
    s=Z('necromancer'); PU=ramp('0f0820 1e1038 301a56 472878 623a9c 8458c4'); GO=ramp('5a3308 a8691a e8a92c ffe07a fff2b8'); CY=ramp('0a4a66 1590b8 3ad0f0 90f2ff e8ffff'); BN=ramp('3a3228 7d7663 b0a88c d8d2ba f4f1e4 ffffff'); SK=ramp('1a2620 2c4034 425c48 5c7a5e 7c9a78 a0ba94')
    s.legs2(1.9,12,6.6); s.trunk(waist=12,chest=18,neck=25,shoulder=(5.4,22.6),elbow=6.2,wrist=5.4,lean=-3,hunch=-9,head=12)
    rb=cloth(PU,2.4,.9); 
    for n,x in(('right',1.9),('left',-1.9)): s.B(n+'_leg',x-1.5,6,-1.5,3,6,3,rb,0,'th'); s.B(n+'_shin',x-1.5,1,-1.5,3,6,3,rb,0,'sh'); s.B(n+'_foot',x-1.5,0,-3,3,1.6,4.6,hide(LEATHER,1.6),0,'ft')
    # 야윈 몸통: 갈비뼈 모양 금장식
    s.oct('body',0,11.4,0,7.4,7,5,rb,1); s.oct('chest',0,17,0,9,7,5.6,rb,1)
    s.oct('body',0,11,0,8.4,1.6,6,metal(GO,1.8),1,.1); s.G('buckle','body',(0,12,-3.4)); s.lump('buckle',0,10,-3.6,4,4,2,bone(BN,3.4),1); 
    for x in(-1,1): s.B('buckle',x-.5,11.4,-4.9,1,1,.8,glow(CY,3),-.1,'be')
    for i in range(3):
        for q in(-1,1): n=f'rib{i}{q}'; s.G(n,'chest',(q*.8,21.6-1.9*i,-3.2),(0,q*-14,q*(-14+4*i))); s.B(n,min(q*.6,q*4.2),21-1.9*i,-3.9,3.6-.4*i,1,1.2,bone(BN,3.2),-.08,f'rb{i}')
    s.B('chest',-.5,16.4,-3.8,1,6,1,bone(BN,3),0)
    # 어깨 망토: 해골 어깨 장식
    for q,n in((1,'r'),(-1,'l')):
        g=s.G('sk'+n,'chest',(q*5.6,23,0),(0,q*-30,q*-12)); s.lump(g,q*6.4,21.8,-.4,5,4.4,5,bone(BN,3.2),1,0,'ssk'); s.B(g,q*6.4-1.5,20.6,-2.6,3,1.4,2,bone(BN,2.6),0,'ssj')
        for e in(-1,1): s.B(g,q*6.4+e*1.1-.5,23,-3.1,1,1.2,.8,flat(BONE[0]),0,'sse')
        for i,(a,b) in enumerate(((60,8),(115,8))): s.strip(f'ca{n}{i}','chest',(q*(5.6-i*1.4),23,.4+i*2.6),q*-a,30-i*8,(4.6,5.6),[(4,-10),(3,-10)],PU,2.8,1,rag=2,trim=GO,seed=i+q)
    s.oct('chest',0,22.6,.6,10,2,7,cloth(PU,3,.8),1.4,.1)
    # 두건: 깊은 어둠 속에서 해골 얼굴이 내다본다. 끝은 세 마디로 꺾여 늘어진다
    s.B('head',-3.5,26.6,-3.4,7,6,6.4,bone(BN,3)); 
    def fc(x,y,z,nx,ny,nz,i,j):
        X,Y=abs(x),y-24
        if nz<0:
            if .8<X<3.2 and 3.4<Y<6.2: return lit(CY[4] if 1.4<X<2.6 and 4.2<Y<5.4 else CY[1]) if 1<X and Y<5.6 else BONE[0]
            if X<.7 and 2.4<Y<4: return BONE[0]
        return bone(BN,3.4)(x,y,z,nx,ny,nz,i,j)
    s.B('head',-3.5,26,-4.2,7,6,1,fc); s.G('jaw','head',(0,26.6,-1),(8,0,0)); s.B('jaw',-2.5,24.2,-4.2,5,2.4,4,lambda x,y,z,nx,ny,nz,i,j: (BN[4] if int(x+20.5)%2 else BONE[0]) if nz<0 and y>25.4 else bone(BN,2.8)(x,y,z,nx,ny,nz,i,j))
    hd=cloth(PU,3,.8,seed=4); gt=metal(GO,2.2)
    s.lump('head',0,24.6,2.6,10.4,9.4,7,hd,1.4); 
    for q in(-1,1): s.G(f'hs{q}','head',(q*4.6,29,-1),(0,q*8,q*-3)); s.B(f'hs{q}',q*4.8-1,24,-5.2,2,9,5.4,hd,.05,'hs'); s.B(f'hs{q}',q*4.8-.5,23.6,-6,1,9.4,1,gt,.05,'hg')
    s.G('brow','head',(0,33,-3),(-14,0,0)); s.B('brow',-4.6,32.4,-6,9.2,2,8,hd,.05); s.B('brow',-4.4,32.2,-6.8,8.8,1,1,gt,.08); s.B('brow',-1,31,-7.2,2,2.4,1,glow(CY,3))
    s.G('hood_tip','head',(0,33,4),(-34,0,0)); s.oct('hood_tip',0,31.4,5,7,5,6,hd,1); s.G('hood_tail','hood_tip',(0,35,7),(-44,0,0)); s.oct('hood_tail',0,34.4,6.6,4.6,5,4,hd,1); s.G('hood_end','hood_tail',(0,39,6.6),(-40,0,0)); s.B('hood_end',-1.4,38.4,5.2,2.8,4,2.8,hd); s.B('hood_end',-1,42,5.6,2,2,2,gt)
    # 치마와 망토: 바닥에 끌리는 누더기
    s.ring('rb','body',12,3.6,2.4,9,(4,6),[(4,0),(4,-2),(4,-3)],PU,9,start=0,each=lambda i,a:dict(trim=None if i%2 else GO,rag=4 if i%2 else 1,base=2.2 if i%2 else 2.8))
    emb=["..www..",".wwwww.","wwwwwww","wkkwkkw","wkkwkkw",".wwkww.",".wwwww.",".wkwkw."]
    def mk(ox):
        def m(X,Y,o):
            if not o: return None
            a=int(round(X*1+ox+3)); b=Y-5
            if 0<=b<8 and 0<=a<7 and emb[b][a]!='.': return lit(CY[2] if (a+b)%3 else CY[3]) if emb[b][a]=='w' else PU[0]
        return m
    s.rings['cp']=[(s.strip(f'cp{i}','chest',(x,23.4,3.4-abs(x)*.12),180-x*3.4,8,(3.4,w),[(5,-1),(5,-2),(5,-3),(5,-4)],PU,2.6,1,rag=5,mark=mk(0) if i==1 else None,side=GO if i!=1 else None,seed=i*3+1),pi) for i,(x,w) in enumerate(((3.6,5.4),(0,7),(-3.6,5.4)))]
    # 팔: 종처럼 벌어지고 끝이 늘어진 소매, 앙상한 손
    for n,x in(('right',5.4),('left',-5.4)):
        s.oct(n+'_arm',x,16,0,4,7,4.4,rb,1,0,'ua'); s.oct(n+'_fore',x,13,0,4.4,4,4.6,rb,1,0,'fa'); s.oct(n+'_fore',x,10.4,0,6,3.4,6,rb,1,0,'fc'); s.oct(n+'_fore',x,9.8,0,6.6,1,6.6,gt,1,0,'fg'); s.strip(n[0]+'dr',n+'_fore',(x,11,2.6),180,58,(5,3),[(3,0),(3,0)],PU,2.2,1,rag=2,seed=x,share='dr'); s.hand(n,bone(BN,3.2),2.6,50)
    # 지팡이: 뿔 달린 해골, 등뼈 자루
    X=5.4; s.G('staff','right_hand',(X,9.4,-.6),(0,0,0)); s.B('staff',X-.7,-6,-1.3,1.4,34,1.4,lambda x,y,z,nx,ny,nz,i,j: sh(WOOD,2+(int(y+40)%6==0)*-1.4+(nx>0)*.6,i,j))
    for i,y in enumerate((24,21.6,19.2)): s.B('staff',X-1.4,y,-2,2.8,1.2,2.8,bone(BN,3-.4*i),-.1*i,'vt')
    s.B('staff',X-1,-7,-1.6,2,2,2,metal(GO,2)); s.G('staff_skull','staff',(X,28,-.6),(6,0,0))
    s.lump('staff_skull',X,28.6,-.8,6.4,5.6,6.4,bone(BN,3.6),1); s.B('staff_skull',X-2,27.6,-4.2,4,2,3,bone(BN,3)); s.G('sjaw','staff_skull',(X,28,-1.4),(12,0,0)); s.B('sjaw',X-1.8,26.4,-4.4,3.6,1.4,3.6,bone(BN,2.6))
    for q in(-1,1):
        s.B('staff_skull',X+q*1.6-1,30.4,-4.5,2,2,1,glow(CY,2.6),-.05,'se'); par='staff_skull'; px,py=X+q*3,32.6
        for i,(l,w,a) in enumerate(((3.6,2.2,-62),(3.6,1.7,34),(3,1.2,34),(2.4,.8,22))): n=f'hn{q}{i}'; s.G(n,par,(px,py,-.6),(0,0,q*a)); s.B(n,px-w/2,py-.3,-.6-w/2,w,l+.5,w,bone(BN,3.6-i*.7),0,f'hn{i}'); par=n; py+=l
    s.G('flame','staff_skull',(X,34,-.6)); fl=lambda b:lambda x,y,z,nx,ny,nz,i,j: lit(sh(CY,b+.6*(vn(x,y*.8)-.5),i,j))
    for i,(w,h,y) in enumerate(((3,3,33.6),(2,3,36),(1,2.4,38.4))): s.G(f'fl{i}','flame' if i==0 else f'fl{i-1}',(X,y,-.6)); s.B(f'fl{i}',X-w/2,y,-.6-w/2,w,h,w,fl(1.6+i),0)
    # 왼손 위에 떠서 저절로 넘어가는 책
    s.G('book','left_hand',(-5.4,5.4,-2.4),(0,0,0)); s.G('bk','book',(-5.4,3.4,-3),(0,0,0))
    for q in(-1,1): s.G(f'bc{q}','bk',(-5.4,3.4,-3),(0,0,q*-12)); s.B(f'bc{q}',min(-5.4,-5.4+q*4),2.8,-6,4,1,6,metal(ramp('2a0a18 541230 8a2048 b83a60'),1.6),0,'bc'); s.B(f'bc{q}',min(-5.4+q*.2,-5.4+q*3.6),3.6,-5.6,3.4,1,5.2,lambda x,y,z,nx,ny,nz,i,j: lit(CY[2]) if ny>0 and j%2==1 and 0<i<3 else sh(BN,3.6-(nx!=0),i,j),0,'bp')
    s.G('leaf','bk',(-5.4,4.6,-3)); s.B('leaf',-5.4,4.6,-5.6,3.4,0,5.2,lambda x,y,z,nx,ny,nz,i,j: sh(BN,4,i,j))
    # 곁을 맴도는 작은 해골 넋 셋
    s.G('orbit','body',(0,20,0))
    for i in range(3):
        a=TAU*i/3; x,z=11*sn(a),-11*cs(a); n=f'gs{i}'; s.G(n,'orbit',(x,20,z),(0,120*i+90,0)); s.B(n,x-1.5,19,z-1.5,3,2.6,3,lambda x_,y,z_,nx,ny,nz,i_,j,z=z: lit(BONE[0] if nz<0 and j==1 and i_!=1 else sh(CY,3-(j>1),i_,j)),0,'gs'); s.B(n,x-1,18.2,z-1.4,2,1,2,glow(CY,2),0,'gj')
        for k,w in enumerate((2,1)): g=s.G(f'gt{i}{k}',n if k==0 else f'gt{i}{k-1}',(x,20,z+1.4+2*k)); s.B(g,x-w/2,20-w/2,z+1.4+2*k,w,w,2.2,glow(CY,1.6-k*.6),0,f'gt{k}')
    # ==== 동작
    def soul(T,turn=1,R0=lambda t:1,y=lambda t:0):
        s.mv('orbit',lambda t:(0,-360*turn*t/T,0),scale=lambda t:(R0(t),1,R0(t)))
        for i in range(3): s.mv(f'gs{i}',lambda t,i=i:(8*wob(2,T,t,i*2),0,0),lambda t,i=i:(0,3*wob(1,T,t,i*2.1)+y(t),0),lambda t:(1/R0(t),1,1/R0(t))); s.mv(f'gt{i}0',lambda t,i=i:(18*wob(3,T,t,i),14*wob(2,T,t,i),0)); s.mv(f'gt{i}1',lambda t,i=i:(24*wob(3,T,t,i-1),18*wob(2,T,t,i-1),0))
        for i in range(3): s.mv(f'fl{i}',lambda t,i=i:(7*wob(2,T,t,-i),0,9*wob(3,T,t,-i)),scale=lambda t,i=i:(1+.12*wob(4,T,t,i),1+.18*wob(3,T,t,i*1.7),1+.12*wob(4,T,t,i)))
        s.flow(['hood_tip','hood_tail','hood_end'],T,0,4,2,0,.9,.8); 
        for q in 'rl': s.flow([f'{q}dr_0',f'{q}dr_1'],T,-4,8,2,1.2 if q=='r' else 0)
    def book(T,n=1,open_=1): 
        s.mv('book',lambda t:(0,6*wob(1,T,t),0),lambda t:(0,.8*wob(1,T,t,1),0)); s.mv('leaf',lambda t:(0,0,(lambda p:170*sm(0,.55,p)+5)((n*t/T)%1)),scale=lambda t:(lambda p:(1 if p<.6 else .01,)*3)((n*t/T)%1))
    K=ez
    T=3.6; s.clip('idle',T); s.stand((0,0)); s.mv('body',lambda t:(1.5*wob(1,T,t),3*wob(1,T,t,.8),0),lambda t:(0,.4*wob(1,T,t),0)); s.mv('chest',lambda t:(2.4*wob(1,T,t,-.4),0,1.4*wob(1,T,t,.5))); s.mv('head',lambda t:(3*wob(1,T,t,-1),7*wob(1,T,t,2),6*wob(1,T,t,.3))); s.mv('jaw',lambda t:(5+5*wob(3,T,t)*(sn(TAU*t/T)>0),0,0)); s.mv('sjaw',lambda t:(6+8*max(0,wob(4,T,t,1))*(sn(TAU*t/T)<0),0,0)); s.mv('staff_skull',lambda t:(0,12*wob(1,T,t,1.5),6*wob(1,T,t)))
    s.mv('right_arm',lambda t:(26+2*wob(1,T,t),-6,12)); s.mv('right_fore',lambda t:(52+2*wob(1,T,t,-.6),0,-4)); s.mv('right_hand',lambda t:(-66-4*wob(1,T,t,-.3),0,-24)); s.mv('left_arm',lambda t:(34+3*wob(1,T,t,1),4,-6)); s.mv('left_fore',lambda t:(74+4*wob(1,T,t,.5),10,6)); s.mv('left_hand',lambda t:(-94-7*wob(1,T,t,.7),0,0)); soul(T); book(T,2); s.sway('rb',T,3,1); s.sway('cp',T,4,1,push=0)
    # 걷기: 발을 떼지 않고 떠서 미끄러진다. 지팡이를 짚을 때마다 앞으로 당겨 나아간다
    T=1.8; s.clip('walk',T,20); pull=lambda t:.5+.5*wob(1,T,t,-.6); s.stand((-3,-5),lambda t:-1.8,0)
    s.mv('root',pos=lambda t:(0,1.8+.8*wob(2,T,t),1.4*wob(1,T,t))); s.mv('body',lambda t:(-13-6*pull(t),6*wob(1,T,t,.4),2*wob(1,T,t))); s.mv('chest',lambda t:(-3-4*wob(1,T,t,-1),7*wob(1,T,t,.2),0)); s.mv('head',lambda t:(15+6*wob(1,T,t,-1.4),-9*wob(1,T,t,.3),4*wob(1,T,t))); s.mv('jaw',lambda t:(6+5*wob(2,T,t),0,0)); s.mv('sjaw',lambda t:(6+6*wob(2,T,t,2),0,0)); s.mv('staff_skull',lambda t:(-6*wob(1,T,t),8*wob(1,T,t,1),0))
    s.mv('right_arm',lambda t:(44+24*wob(1,T,t,1),-6,12)); s.mv('right_fore',lambda t:(46-14*wob(1,T,t,1.2),0,-4)); s.mv('right_hand',lambda t:(-64-14*wob(1,T,t,.7),0,-24)); s.mv('left_arm',lambda t:(44+5*wob(1,T,t,2),4,-8)); s.mv('left_fore',lambda t:(76+5*wob(1,T,t,1),10,6)); s.mv('left_hand',lambda t:(-94-10*wob(1,T,t,1.5),0,0)); soul(T); book(T,1); s.sway('rb',T,6,2,drag=lambda t:20+9*pull(t),push=0); s.sway('cp',T,8,2,drag=lambda t:9+8*pull(t),push=0)
    # 되살리기: 지팡이로 땅을 찍고(.7), 1.3초에 두 팔로 끌어올린다
    T=2.8; s.clip('summon',T,22); up=K((0,0),(.55,0),(.75,-1),(1.3,1),(2.1,1),(2.8,0)); s.stand((0,0),lambda t:.4-3*max(0,up(t)[0]))
    s.mv('root',pos=lambda t:(0,3.6*max(0,up(t)[0])+.4*wob(3,T,t)*max(0,up(t)[0]),0)); s.mv('body',K((0,0,0,0),(.45,9,0,0),(.7,-20,0,0),(1,-18,0,0),(1.35,14,0,0),(2.1,12,0,0),(2.8,0,0,0))); s.mv('chest',K((0,0,0,0),(.45,8,0,0),(.72,-12,0,0),(1,-10,0,0),(1.4,12,0,0),(2.1,10,0,0),(2.8,0,0,0))); s.mv('head',K((0,0,0,0),(.45,-6,0,0),(.75,20,0,0),(1,16,0,0),(1.4,-14,0,0),(2.1,-12,0,0),(2.8,0,0,0))); s.mv('jaw',K((0,5,0,0),(.7,4,0,0),(1.3,26,0,0),(2.1,22,0,0),(2.8,5,0,0))); s.mv('sjaw',K((0,6,0,0),(.7,4,0,0),(1.2,30,0,0),(2.1,26,0,0),(2.8,6,0,0)))
    s.mv('right_arm',K((0,26,-6,12),(.45,96,-6,14),(.7,48,-6,12),(1,48,-6,12),(1.35,128,0,30),(2.1,132,0,32),(2.8,26,-6,12))); s.mv('right_fore',K((0,52,0,-4),(.45,64,0,-4),(.7,34,0,-4),(1,34,0,-4),(1.35,24,0,-10),(2.1,22,0,-10),(2.8,52,0,-4))); s.mv('right_hand',K((0,-66,0,-24),(.45,-140,0,-20),(.7,-44,0,-22),(1,-46,0,-22),(1.35,-152,0,-14),(2.1,-154,0,-14),(2.8,-66,0,-24)))
    s.mv('left_arm',K((0,34,4,-6),(.45,30,0,-16),(.7,16,0,-22),(1,14,0,-22),(1.35,122,0,-32),(2.1,128,0,-34),(2.8,34,4,-6))); s.mv('left_fore',K((0,74,10,6),(.7,40,0,0),(1,40,0,0),(1.35,30,0,6),(2.1,28,0,6),(2.8,74,10,6))); s.mv('left_hand',K((0,-94,0,0),(.7,-16,0,0),(1,-16,0,0),(1.35,-168,0,0),(2.1,-172,0,0),(2.8,-94,0,0))); s.mv('left_fing',K((0,0,0,0),(1,30,0,0),(1.4,-60,0,0),(2.1,-50,0,0),(2.8,0,0,0)))
    s.mv('staff_skull',lambda t:(0,0,0)); soul(T,3,lambda t:1+.5*max(0,up(t)[0]),lambda t:7*max(0,up(t)[0])); book(T,5); fsc=K((0,1,1,1),(.7,.8,.7,.8),(1.3,1.9,2.2,1.9),(2.1,1.7,1.9,1.7),(2.8,1,1,1)); s.mv('flame',scale=fsc)
    s.sway('rb',T,5,3,push=0,drag=0,lift=lambda t:14*max(0,up(t)[0])); s.sway('cp',T,6,3,push=0,drag=lambda t:26*max(0,up(t)[0]))
    # ---- 궁극기 망자의 군주: 떠올라 두 팔로 넋을 끌어모으고(3초), 하나로 뭉쳐 일으킨다
    T=4.6; s.clip('overlord',T,22); u=lambda t:sm(.4,1.4,t)*(1-sm(3.9,4.6,t)); pull=lambda t:sm(1,2.9,t)*(1-sm(2.94,3.1,t)); hi=lambda t:sm(2.94,3.14,t)*(1-sm(3.8,4.5,t)); tr_=lambda t:pull(t)*wob(34,T,t); w=lambda t:u(t)*(1-pull(t))*(1-hi(t)); s.stand((0,0),lambda t:.4-3*u(t))
    s.mv('root',pos=lambda t:(0,7*u(t)-2.4*pull(t)+2*hi(t),0)); s.mv('body',lambda t:(8*w(t)-16*pull(t)+18*hi(t)+.8*tr_(t),0,0)); s.mv('chest',lambda t:(8*w(t)-12*pull(t)+14*hi(t),0,1.2*tr_(t))); s.mv('head',lambda t:(4*w(t)+14*pull(t)+8*hi(t),0,2.5*tr_(t))); s.mv('jaw',lambda t:(5+10*pull(t)+26*hi(t),0,0)); s.mv('sjaw',lambda t:(6+12*pull(t)+26*hi(t),0,0)); s.mv('staff_skull',lambda t:(0,0,3*tr_(t)))
    s.mv('right_arm',lambda t:(26+44*w(t)+40*pull(t)+104*hi(t),-6-4*w(t),12+46*w(t)+20*hi(t))); s.mv('right_fore',lambda t:(52-26*w(t)+6*pull(t)-30*hi(t),0,-4)); s.mv('right_hand',lambda t:(-66-18*w(t)-24*pull(t)-90*hi(t),0,-24-20*w(t)+10*pull(t))); s.mv('left_arm',lambda t:(34+26*w(t)+44*pull(t)+100*hi(t),4,-6-54*w(t)-26*hi(t))); s.mv('left_fore',lambda t:(74-60*w(t)-10*pull(t)-46*hi(t),10,6)); s.mv('left_hand',lambda t:(-94*(1-u(t))-20*pull(t)-30*hi(t),0,0)); s.mv('left_fing',lambda t:(-40*w(t)+36*pull(t)-50*hi(t),0,0))
    soul(T,5,lambda t:1+1.3*w(t)-.55*pull(t)+.9*hi(t),lambda t:6*u(t)); book(T,9); s.mv('book',scale=lambda t:1-.98*sm(.3,.7,t)*(1-sm(3.9,4.4,t))); s.mv('flame',scale=lambda t:1+.8*w(t)+1.4*pull(t)+1.8*hi(t)); s.sway('rb',T,6,5,push=0,lift=lambda t:18*w(t)+4*pull(t)+22*hi(t)); s.sway('cp',T,8,5,push=0,drag=lambda t:34*w(t)+8*pull(t)+38*hi(t))
    # ---- 희생과 영혼 수확: 부른 좀비를 끌어당겨 막고(.35초), 빠져나온 넋을 들이마신다(1.5~2.1초)
    T=2.8; s.clip('shield',T,24); d=lambda t:sm(.1,.34,t)*(1-sm(.9,1.3,t)); h=lambda t:sm(1.35,1.75,t)*(1-sm(2.3,2.8,t)); s.stand((lambda t:-5*d(t),lambda t:4*d(t)),lambda t:.4+1.6*d(t)-1.6*h(t)); s.mv('root',pos=lambda t:(0,1.6*h(t),4*d(t))); s.mv('body',lambda t:(12*d(t)+9*h(t),-24*d(t),0)); s.mv('chest',lambda t:(-10*d(t)+14*h(t),-12*d(t),0)); s.mv('head',lambda t:(-6*d(t)+16*h(t),26*d(t),3*h(t)*wob(14,T,t))); s.mv('jaw',lambda t:(5+4*d(t)+30*h(t),0,0))
    s.mv('right_arm',lambda t:(26-10*d(t),-6,12+22*d(t))); s.mv('right_fore',lambda t:(52+20*d(t),0,-4)); s.mv('right_hand',lambda t:(-66,0,-24)); s.mv('left_arm',lambda t:(34+58*d(t)+20*h(t),4-26*d(t),-6-30*h(t))); s.mv('left_fore',lambda t:(74-64*d(t),10,6)); s.mv('left_hand',lambda t:(-94+94*d(t),0,0)); s.mv('left_fing',lambda t:(50*d(t),0,0)); s.mv('book',lambda t:(0,0,0),scale=lambda t:1-.98*d(t)); s.mv('leaf',lambda t:(0,0,90)); soul(T,3,lambda t:1-.4*d(t)+.5*h(t)); s.mv('flame',scale=lambda t:1+.9*h(t)); s.sway('rb',T,4,3,push=0,drag=lambda t:-14*d(t),lift=lambda t:8*h(t)); s.sway('cp',T,5,3,push=0,drag=lambda t:22*d(t)+14*h(t))
    s.save()
if __name__=='__main__': necro()
