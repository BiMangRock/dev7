from zkit import *
def healer():
    s=Z('healer'); W_=ramp('5c5a78 8f8fae b9b8cc dad8e2 f2f0ec ffffff'); GR=ramp('1d6b3a 34b45c 78f08e b8ffc4 f4fff4'); T_=ramp('0a2a20 12463a 1c6650 309070 5cc094'); GO=ramp('6a4410 b87c1c f0b42c ffe07a fff6c8'); PK=ramp('8d1f55 e23b86 ff6fae ffd3e6'); LE=ramp('1c100c 3a221a 5c3826 805438')
    s.legs2(1.9,12,6.6); s.trunk(waist=12,chest=17.8,neck=24.8,shoulder=(5.4,22.6),elbow=6,wrist=5.2,lean=0,hunch=-2,head=3)
    rb=cloth(W_,3.8,.8); gt=metal(GO,2.2); gc=cloth(T_,2.6,.7)
    for n,x in(('right',1.9),('left',-1.9)): s.B(n+'_leg',x-1.5,6,-1.5,3,6,3,gc,0,'th'); s.B(n+'_shin',x-1.5,1,-1.5,3,6,3,gc,0,'sh'); s.B(n+'_foot',x-1.5,0,-3.2,3,1.8,4.8,gt,0,'ft')
    s.oct('body',0,11.4,0,7.6,7,5.2,rb,1); s.lump('chest',0,17,0,9,7,6,rb,1); s.oct('body',0,11.2,0,8.6,1.6,6.2,gt,1,.1); s.lump('body',0,10.6,-3.4,2.6,2.8,1.4,glow(GR,2.4),.8)
    s.oct('chest',0,21.6,0,10.4,2,7.4,gc,1.4,.05); s.oct('chest',0,21,0,10.8,.9,7.8,gt,1.4); s.oct('chest',0,23,0,7,1.8,5.6,rb,1)
    # 영대: 앞뒤로 늘어진 초록 띠에 빛나는 십자
    cr=[".yy.","yyyy","yyyy",".yy."]
    def mk(Y0):
        def m(X,Y,o):
            a=int(X+2); b=Y-Y0
            return lit(GR[3 if 0<a<3 else 2]) if o and 0<=b<4 and 0<=a<4 and cr[b][a]=='y' else None
        return m
    st=[s.strip(f'st{i}','chest',(0,22,z),y,4,(4,5),[(4,0),(4,0),(5,0),(4,0)],T_,2.8,1,side=GO,trim=GO,mark=mk(8) if i==0 else mk(3)) for i,(z,y) in enumerate(((-4.1,0),))]
    s.ring('rb','body',12,3.6,2.5,10,(3.4,5.4),[(4,0),(4,-2),(4,-3)],W_,9,each=lambda i,a:dict(trim=GO,base=4.1 if i%2 else 3.4,seed=i*1.7))
    # 얼굴: 온화하게 감은 듯 뜬 눈, 앞머리 천
    s.face('head',0,24.8,0,GR,False,7.4); s.B('head',-1.5,26.4,-5,3,1,1,flat(BONE[0]),-.2)
    # 주교관: 앞뒤로 갈라져 뾰족하게 솟는다
    hw=lambda b:(lambda x,y,z,nx,ny,nz,i,j: sh(W_,b+ny*.6-(abs(x)>3)*.5+.5*(vn(x,y,z)-.5),i,j)); s.oct('head',0,30.6,0,9,2,9,gt,1.2,.05); s.oct('head',0,32,0,8.2,2.4,8.2,hw(4),1.2)
    for q,n in((-1,'f'),(1,'b')):
        s.G('mt'+n,'head',(0,34,q*2.4),(q*7,0,0)); s.B('mt'+n,-3.8,33.4,q*2.6-1.3,7.6,4,2.6,pict(hw(4.2),["..yy..","yyyyyy","yyyyyy","..yy.."],dict(y=lit(GR[2])),0,37.4,q),0); s.B('mt'+n,-2.6,37,q*2.6-1.1,5.2,2.4,2.2,hw(4.2)); s.B('mt'+n,-1.4,39,q*2.6-.8,2.8,2,1.6,gt); s.B('mt'+n,-.5,41,q*2.6-.5,1,1.4,1,gt)
    vl=[(s.strip(f'vl{i}','head',(x,31.4,4.4-abs(x)*.25),180-x*9,12,(3.6,4.4),[(4,0),(4,-4),(4,-4)],W_,3.8,1,trim=GO,seed=i),pi) for i,x in enumerate((3,0,-3))]; s.rings['vl']=vl
    for q in(-1,1): s.strip(f'lp{q}','head',(q*4.6,31,-1),q*-90,4,(2,2),[(4,0),(4,0)],T_,3,1,trim=GO,share='lp')
    # 머리 뒤 후광: 천천히 도는 빛살 고리
    s.G('halo','head',(0,33,6.6),(-6,0,0)); hl=lambda b:(lambda x,y,z,nx,ny,nz,i,j: lit(sh(ramp('f0b43c ffd95a fff2b0 ffffff'),b+(j==0)*.8,i,j)))
    s.G('hl','halo',(0,33,6.6))
    for i in range(12):
        a=30*i; g=s.G(f'hr{i}','hl',(0,33,6.6),(0,0,a)); s.B(g,-2.4,41.6,6.1,4.8,1.6,1,hl(1),.0+.01*(i%2),f'hr'); 
        if i%2==0: s.B(g,-.5,43.6,6.1,1,3.6 if i%4==0 else 2.4,1,hl(2),0,f'hq{i%4}')
    # 팔: 넓은 소매
    for n,x in(('right',5.4),('left',-5.4)):
        s.lump(n+'_arm',x,16.2,0,4.4,7.2,4.6,rb,1,0,'ua'); s.oct(n+'_fore',x,13,0,4.4,4.4,4.6,rb,1,0,'fa'); s.oct(n+'_fore',x,10.8,0,5.8,3,5.8,rb,1,0,'fc'); s.oct(n+'_fore',x,10.2,0,6.2,1,6.2,gt,1,0,'fg'); s.strip(n[0]+'dr',n+'_fore',(x,11.4,2.4),180,58,(4.6,3),[(3,0),(3,0)],W_,3.4,1,trim=GO,share='dr'); s.hand(n,hide(SKN,3,1),3,40)
    # 등: 두 갈래 붕대 띠가 날개처럼 떠다닌다
    bd=[]
    for q in(-1,1): bd.append((q,s.strip(f'bd{q}','chest',(q*2.4,21.4,3.4),180-q*26,40,(3,2),[(6,0),(6,-7),(6,-7),(5,-6),(4,-6)],W_,4.2,0,trim=GR,seed=q,mark=lambda X,Y,o: lit(GR[2]) if Y%7==3 and abs(X)<1 else None)))
    # 약상자와 둥근 약병
    s.G('pack','chest',(0,16,3.2)); wd=lambda x,y,z,nx,ny,nz,i,j: sh(GO,2.2,i,j) if nz>0 and (y>17.4 or y<13.4) and abs(x)<9 and int(y)%4==1 else hide(LE,2,1)(x,y,z,nx,ny,nz,i,j)
    s.lump('pack',0,12.6,5.6,8.4,5.6,5,wd,1); s.B('pack',-1,14,7.8,2,2,1,glow(GR,2.6))
    for i,(x,z,rp) in enumerate(((-2.8,5.4,PK),(0,6.2,GR),(2.8,5.4,PK))):
        n=f'bt{i}'; s.G(n,'pack',(x,18,z)); s.lump(n,x,17.8,z,2.6,3,2.6,glow(rp,1.8),.7); s.B(n,x-.5,20.6,z-.5,1,1.4,1,hide(LE,3)); 
    # 향로: 사슬 끝에서 크게 흔들리며 초록 연기를 낸다
    X=5.4; s.G('censer','right_hand',(X,9.4,-1)); s.B('censer',X-.5,5.6,-1.5,1,4,1,lambda x,y,z,nx,ny,nz,i,j: sh(GO,1.4+(j%2)*1.6,i,j)); s.G('lamp','censer',(X,5.8,-1)); s.B('lamp',X-1,4.6,-2,2,1.4,2,gt); s.oct('lamp',X,3.6,-1,4,1.2,4,gt,1); s.lump('lamp',X,-.4,-1,5,4.4,5,lambda x,y,z,nx,ny,nz,i,j: sh(GO,2+ny,i,j) if ny or int(x*2+z*2+40)%5==0 or y<.4 else lit(sh(GR,2.4+.8*vn(x,y,z),i,j)),1); s.B('lamp',X-1,-1.4,-2,2,1.2,2,gt)
    # 치유 십자
    s.G('plus','left_hand',(-5.4,5,-3)); g=lambda x,y,z,nx,ny,nz,i,j: lit(GR[4] if nz and abs(x+5.4)<1 or (nz and abs(y-5)<1) else GR[2] if ny>=0 else GR[1]); s.B('plus',-6.6,1.4,-4,2.4,7.2,2,g); s.B('plus',-9,3.8,-4,7.2,2.4,2,g,-.02)
    s.G('motes','plus',(-5.4,5,-3))
    for i in range(4): a=TAU*i/4; n=f'mo{i}'; s.G(n,'motes',(-5.4+5.6*cs(a),5+(-1)**i*1.6,-3+5.6*sn(a))); s.B(n,-5.4+5.6*cs(a)-.5,4.5+(-1)**i*1.6,-3.5+5.6*sn(a),1,1,1,glow(GR,3),0,'mo')
    # ==== 동작
    def air(T,k=1,hs=1,sc=lambda t:1,b=0,hr=30):
        s.mv('hl',lambda t:(0,0,hr*t/T*hs*(2 if hr==30 else 1)),scale=lambda t:(sc(t),sc(t),1)); s.mv('motes',lambda t:(0,360*k*t/T,0))
        b_=b if callable(b) else (lambda t:b)
        for q,L in bd:
            for j,n in enumerate(L): s.mv(n,lambda t,j=j,q=q:((b_(t) if j==0 else -b_(t)*.1)+(8+3*j)*wob(k,T,t,-j*.9+q*.4),0,q*(5+2*j)*wob(k,T,t,1-j*.8)))
        for i in range(3): s.mv(f'bt{i}',lambda t,i=i:(3*wob(2*k,T,t,i),0,5*wob(2*k,T,t,i*2)))
        for q in(-1,1): s.flow([f'lp{q}_0',f'lp{q}_1'],T,0,4,k,q)
        for q in 'rl': s.flow([f'{q}dr_0',f'{q}dr_1'],T,-4,7,k,q=='r')
    K=ez; T=3.6; br=lambda t:wob(1,T,t); s.clip('idle',T); s.stand((0,0)); s.mv('body',lambda t:(1.4*br(t),0,1.4*wob(1,T,t,1))); s.mv('chest',lambda t:(2*wob(1,T,t,-.4),3*wob(1,T,t,.5),1.6*wob(1,T,t,.5))); s.mv('head',lambda t:(3*wob(1,T,t,-1),4*wob(1,T,t,.9),7*wob(1,T,t,.2))); s.mv('halo',pos=lambda t:(0,.7*br(t),0))
    s.mv('right_arm',lambda t:(14+2*br(t),0,8)); s.mv('right_fore',lambda t:(62+2*br(t),0,-6)); s.mv('right_hand',lambda t:(-20,0,0)); s.mv('censer',lambda t:(-60+4*wob(1,T,t,1),0,14*wob(1,T,t))); s.mv('lamp',lambda t:(0,0,10*wob(1,T,t,-.7))); s.mv('left_arm',lambda t:(26+3*wob(1,T,t,1),6,-6)); s.mv('left_fore',lambda t:(66+4*wob(1,T,t,.5),8,6)); s.mv('left_hand',lambda t:(0,0,0)); s.mv('plus',lambda t:(-92,360*t/T,0),lambda t:(0,.8*wob(1,T,t,.4),-1)); air(T); s.sway('rb',T,2.4,1); s.sway('vl',T,3,1,push=0); s.flow(st[0],T,0,2.5,1)
    # 걷기: 종종걸음에 몸은 거의 흔들리지 않고, 향로만 좌우로 크게 그네를 탄다
    T=1.6; s.clip('walk',T,20); s.leg=(1.9,12,6.6,1.6); s.walklegs(T/2,9,2.2,.6,lambda t:.4,.5,0); s.mv('body',lambda t:(-3,4*wob(1,T,t),2*wob(1,T,t,.6)),lambda t:(0,.35*wob(4,T,t),0)); s.mv('chest',lambda t:(-1,-3*wob(1,T,t),-1.5*wob(1,T,t,.6))); s.mv('head',lambda t:(3,-2*wob(1,T,t),6*wob(1,T,t,-.6))); s.mv('halo',lambda t:(-4,0,3*wob(1,T,t,-1.2)))
    s.mv('right_arm',lambda t:(24+4*wob(1,T,t),0,14+7*wob(1,T,t))); s.mv('right_fore',lambda t:(58,0,-4+8*wob(1,T,t,-.2))); s.mv('right_hand',lambda t:(-20,0,0)); s.mv('censer',lambda t:(-56,0,42*wob(1,T,t,-.7))); s.mv('lamp',lambda t:(0,0,24*wob(1,T,t,-1.3))); s.mv('left_arm',lambda t:(32,6,-8)); s.mv('left_fore',lambda t:(66+4*wob(2,T,t),8,6)); s.mv('left_hand',lambda t:(0,0,0)); s.mv('plus',lambda t:(-94,360*t/T,0),lambda t:(0,.6*wob(2,T,t),-1)); air(T,1,1,lambda t:1,16); s.sway('rb',T,3,2,drag=11); s.sway('vl',T,5,2,push=0,drag=13); s.flow(st[0],T,-3,4,2)
    # 치유: 십자를 하늘로 들어 모으고(.7~1.2) 1.3초에 환자에게 보낸다
    T=2.8; s.clip('heal',T,22); up=lambda t:sm(.1,.7,t)*(1-sm(1.9,2.7,t)); s.stand((0,0),lambda t:.4-2.6*up(t)); s.mv('root',pos=lambda t:(0,2.6*up(t)+.5*up(t)*wob(3,T,t),0))
    s.mv('body',K((0,0,0,0),(.65,11,0,0),(1.15,13,0,0),(1.35,-9,0,0),(1.9,-6,0,0),(2.8,0,0,0))); s.mv('chest',K((0,0,0,0),(.65,9,0,0),(1.15,11,0,0),(1.35,-6,0,0),(1.9,-4,0,0),(2.8,0,0,0))); s.mv('head',K((0,0,0,0),(.65,10,0,0),(1.15,12,0,0),(1.4,-2,0,0),(2.8,0,0,0))); s.mv('halo',pos=lambda t:(0,1.6*up(t),0))
    s.mv('right_arm',K((0,14,0,8),(.65,120,0,40),(1.15,126,0,44),(1.4,70,0,30),(1.9,60,0,26),(2.8,14,0,8))); s.mv('right_fore',K((0,62,0,-6),(.65,30,0,-10),(1.9,24,0,-10),(2.8,62,0,-6))); s.mv('right_hand',lambda t:(-20,0,0)); s.mv('censer',lambda t,f=K((0,-60),(.65,-170),(1.15,-172),(1.4,-52),(1.9,-58),(2.8,-60)):(f(t)[0]+14*up(t)*wob(3,T,t),0,14*wob(2,T,t)))
    s.mv('left_arm',K((0,26,6,-6),(.65,138,0,-26),(1.15,146,0,-26),(1.33,82,0,-4),(1.9,80,0,-4),(2.8,26,6,-6))); s.mv('left_fore',K((0,66,8,6),(.65,20,0,8),(1.15,16,0,8),(1.33,4,0,0),(1.9,8,0,0),(2.8,66,8,6))); s.mv('left_hand',lambda t:(0,0,0)); s.mv('left_fing',K((0,0,0,0),(.6,-36,0,0),(1.9,-40,0,0),(2.8,0,0,0)))
    s.mv('plus',lambda t,f=K((0,-92),(.65,-176),(1.15,-182),(1.33,-80),(2,-84),(2.8,-92)):(f(t)[0],1080*sm(0,2.8,t),0),lambda t,f=K((0,0),(.7,-3),(1.2,-5),(1.32,0),(2.8,0)):(0,f(t)[0],-1),K((0,1,1,1),(.7,1.5,1.5,1.5),(1.2,2.1,2.1,2.1),(1.3,2.3,2.3,2.3),(1.42,.02,.02,.02),(2.1,.02,.02,.02),(2.6,1,1,1),(2.8,1,1,1))); air(T,2,4,lambda t:1+.34*up(t),lambda t:-26*up(t)); s.sway('rb',T,4,3,push=0,lift=lambda t:9*up(t)); s.sway('vl',T,4,3,push=0,lift=lambda t:16*up(t)); s.flow(st[0],T,lambda t:8*up(t),4,3)
    # ---- 궁극기 부활의 빛: 향로를 크게 돌리며 기도하고, 후광을 벗어 보낸 뒤(.9초) 두 팔로 일으킨다(2초)
    T=3.7; s.clip('revive',T,24); q0=lambda t:sm(0,.4,t)*(1-sm(1.3,1.8,t)); up=lambda t:sm(1.35,2,t)*(1-sm(2.8,3.6,t)); s.stand((lambda t:-3*q0(t),lambda t:4*q0(t)),lambda t:.4+3.6*q0(t)-2.2*up(t)); s.mv('root',pos=lambda t:(0,3*up(t)+.5*up(t)*wob(3,T,t),0)); s.mv('body',lambda t:(-14*q0(t)+10*up(t),0,0)); s.mv('chest',lambda t:(-10*q0(t)+10*up(t),0,0)); s.mv('head',lambda t:(-16*q0(t)+16*up(t),0,0))
    s.mv('halo',scale=lambda t:1-.99*sm(.7,.95,t)*(1-sm(3.1,3.5,t)),pos=lambda t:(0,3*sm(.4,.9,t),0)); sg=lambda t:TAU*2*sm(.1,1.5,t)
    s.mv('right_arm',lambda t:(14+44*q0(t)+118*up(t),0,8+20*q0(t)+26*up(t))); s.mv('right_fore',lambda t:(62-30*q0(t)-40*up(t),0,-6)); s.mv('right_hand',lambda t:(-20,0,0)); s.mv('censer',lambda t:(-60+70*q0(t)*cs(sg(t))-90*up(t),0,60*q0(t)*sn(sg(t))+10*wob(3,T,t))); s.mv('left_arm',lambda t:(26+40*q0(t)+128*up(t),6+20*q0(t),-6-24*up(t))); s.mv('left_fore',lambda t:(66+26*q0(t)-46*up(t),8,6)); s.mv('left_hand',lambda t:(0,0,0)); s.mv('left_fing',lambda t:(-36*up(t),0,0)); s.mv('plus',lambda t:(-92-86*up(t),720*sm(0,T,t),0),lambda t:(0,-4*up(t),-1),lambda t:1+.4*q0(t)+1.1*up(t)); air(T,2,3,lambda t:1,lambda t:-22*up(t)); s.sway('rb',T,4,3,push=0,lift=lambda t:14*up(t)); s.sway('vl',T,4,3,push=0,lift=lambda t:18*up(t)); s.flow(st[0],T,lambda t:10*up(t),4,3)
    # ---- 마지막 기도: 무릎을 꿇고 두 손을 모은다. 후광이 떠올라 퍼지고(1.2초) 몸은 스러진다(2.2초부터)
    T=3; s.clip('prayer',T,24); h=lambda t:sm(0,.12,t)*(1-sm(.12,.5,t)); k_=lambda t:sm(.25,.8,t); e=lambda t:sm(2.1,2.9,t); s.stand((lambda t:-5*k_(t),lambda t:3*k_(t)),lambda t:.4+5.4*k_(t)); s.mv('body',lambda t:(18*h(t)-8*k_(t)-34*e(t),0,0),lambda t:(0,-5*k_(t),0)); s.mv('chest',lambda t:(12*h(t)-8*k_(t)-16*e(t),0,0)); s.mv('head',lambda t:(16*h(t)-20*k_(t)-10*e(t),0,0))
    s.mv('halo',lambda t:(-80*sm(.8,1.2,t),0,0),lambda t:(0,12*sm(.7,1.25,t),0),lambda t:(1+.5*sm(.7,1.2,t))*(1-.99*sm(1.2,1.3,t))); 
    for q,n in((1,'right'),(-1,'left')): s.mv(n+'_arm',lambda t,q=q:(20+30*k_(t)-30*e(t),q*34*k_(t),q*(8+30*h(t)-8*k_(t)))); s.mv(n+'_fore',lambda t,q=q:(62+36*k_(t)-50*e(t),0,q*-6)); s.mv(n+'_hand',lambda t:(20*k_(t),0,0))
    s.mv('censer',lambda t:(-60-30*k_(t),0,10*wob(2,T,t))); s.mv('plus',lambda t:(-92,360*t/T,0),scale=lambda t:1-.98*sm(.3,.6,t)); air(T,2); s.mv('halo',lambda t:(-80*sm(.8,1.2,t),0,0)); s.sway('rb',T,3,2,push=0,lift=lambda t:14*k_(t)); s.sway('vl',T,3,2,push=0); s.flow(st[0],T,lambda t:20*k_(t),3,2)
    s.save()
if __name__=='__main__': healer()
