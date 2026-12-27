from zkit import *
RD=ramp('2a0710 5c0e1c 961a2a c43038 e4544a f88a6c'); GO=ramp('5a3308 a8691a e8a92c ffe07a fff2b8'); FU=ramp('1a100c 33211a 553a2a 7b5840 a37d5e c49c78'); LE=ramp('120c0c 2a1a18 452a22 63402f 86593f a9795a'); BN=ramp('3a3228 7d7663 aaa28a d2cdb8 f4f1e4 ffffff'); EM=ramp('8c1020 e03030 ff6a3a ffb060 fff0b0')
def rider():
    s=Z('horseman'); RU=ramp('2e0d0a 5a1c13 8e3420 bd5530 e08a4e f6b878'); EY=[RD[1],rgb('#ff3a2a'),rgb('#ff8a5a'),rgb('#ffe0a0')]
    s.legs2(2.4,12,6.2); s.trunk(waist=12,chest=17.4,neck=24.2,shoulder=(6,22),elbow=5.8,wrist=5.2,lean=0,hunch=-4,head=4)
    lam=lambda b:(lambda x,y,z,nx,ny,nz,i,j: sh(RU,b+ny*.6+(1.1 if int(y+40)%3==2 else -1.1 if int(y+40)%3==0 else 0)-(int(x+z+40)%3==0)*.6,i,j) if int(y+40)%3 or int(x+z+40)%3 else GO[1])
    fur=lambda b:(lambda x,y,z,nx,ny,nz,i,j: sh(FU,b+ny*.7+2.4*(vn(x*1.1+3,y*1.3,z*1.1)-.5)+(h3(x,y,z)-.5)*1.1,i,j)); lt=hide(LE,2.6,1); co=cloth(LE,2.6,.7)
    for n,x in(('right',2.4),('left',-2.4)): s.oct(n+'_leg',x,5.8,0,4.4,6.8,4.6,co,1,0,'th'); s.oct(n+'_shin',x,1,0,3.8,5.6,4,hide(LE,2,1),.8,0,'sn'); s.oct(n+'_shin',x,4.4,0,4.6,1.4,4.8,fur(3),1,.1,'sf'); s.B(n+'_foot',x-1.8,0,-3.2,3.6,2,5.4,hide(LE,1.8),.05,'ft'); s.B(n+'_foot',x-1,1,-4.4,2,1.6,1.4,hide(LE,2.4),0,'fu')
    s.oct('body',0,11.4,0,8,7,5.4,lam(2.6),1); s.lump('chest',0,16.6,0,10,7.4,6.8,lam(3),1.4); s.oct('body',0,11.2,0,8.8,1.8,6.2,lt,1,.1); s.lump('body',0,10.6,-3.4,3,2.8,1.4,metal(GO,2.2),.8)
    s.B('chest',-.6,17,-4,1.2,5,1,metal(GO,1.6)); s.lump('chest',0,18.6,-4,3.4,3.4,1.4,metal(GO,2.4),.8)
    # 두루마기 자락: 안장 양옆으로 덮인다
    s.rings['co']=[(s.strip(f'co{i}','body',(3.9*q,11.8,z),q*-90+dz,18,(4,5),[(4,0),(4,-6),(3,-6)],RU,2.8,1,trim=GO,rag=0,seed=i,lining=LE),rad(q*-90+dz)) for i,(q,z,dz) in enumerate(((1,-1.6,8),(1,2.4,-14),(-1,-1.6,-8),(-1,2.4,14)))]
    # 목도리: 두 갈래가 길게 휘날린다
    s.oct('chest',0,22,0,9,2.6,7.4,cloth(RD,3.2,.8),1.4,.1); s.lump('chest',-2.4,21.4,3.4,3,3,2.4,cloth(RD,3.4,.6),.8)
    sc=[s.strip(f'sc{i}','chest',(-2.6+i*1.4,22.6,4),180-16*i,48+i*10,(3.4,2.4),[(4,0),(5,-6),(5,-5),(4,-4)][:4-i],RD,3.2+.3*i,1,rag=4,seed=i*5+1) for i in range(2)]
    # 털모자: 불룩한 털 챙, 금 뾰족탑, 귀덮개, 술
    s.face('head',0,24.4,0,EY,True,7.4); s.oct('head',0,24.6,2,8.4,6,5,fur(2.2),1.2); s.lump('head',0,30,0,11,3.4,11,fur(3),1.4,.05); s.lump('head',0,32.6,0,8.6,3,8.6,lam(3),1.6); s.oct('head',0,35,0,5,1.6,5,metal(GO,2),1); s.B('head',-1,36.4,-1,2,1.6,2,metal(GO,2.6)); s.B('head',-.5,38,-.5,1,3,1,metal(GO,3.2))
    for i in range(8): s.strip(f'tf{i}','head',(-4.6*sn(rad(45*i)),32.6,-4.6*cs(rad(45*i))),45*i,-54,(3,2),[(2,0)],FU,3.6,0,rag=1,up=True,share=f'tf{i%2}')
    s.lump('head',0,30.2,-5.4,3.4,3,1.6,metal(GO,2.2),.8); s.B('head',-.5,31.2,-6.8,1,1,1,glow(EM,1.6))
    fl=[]
    for q in(-1,1): fl.append(s.strip(f'ef{q}','head',(q*4.6,30.4,0),q*-90,6,(4,3),[(4,0),(3,-6)],FU,3,1,rag=1,share='ef'))
    ts=s.strip('ts','head',(0,37.6,.6),180,30,(2,2),[(3,0),(3,-10),(3,-10)],RD,3.6,1,rag=2)
    for n,x in(('right',6),('left',-6)):
        q=1 if x>0 else -1; s.lump(n+'_arm',x,15.8,0,4,7,4.2,co,1,0,'ua'); s.oct(n+'_fore',x,10.8,0,3.8,5.6,4,co,.8,0,'fa'); s.oct(n+'_fore',x,11.2,0,4.4,3.4,4.6,lt,1,.05,'br'); s.oct(n+'_fore',x,14.2,0,4.6,.9,4.8,metal(GO,2),1,0,'bg'); s.hand(n,hide(SKN,3,1),3.2,60)
        for i,(y,w) in enumerate(((20.4,6),(18.2,5.8))): k=s.G(f'pd{i}{n}',n+'_arm',(q*4.4,22,0),(0,0,q*(14-6*i))); s.lump(k,x+q*.5,y,0,w,3,w+.4,lam(3.2-.4*i),1,0,f'pd{i}')
    # 활: 세 마디로 휜 뿔활. 시위와 화살이 따라 당겨진다
    X,Y,Zb=-6,9.4,0; bw=lambda x,y,z,nx,ny,nz,i,j: sh(WOOD if int(y*1.3+60)%6 else GO,2.2+ny*.4+(nz<0)*.5,i,j); s.G('bow','left_hand',(X,Y,Zb),(-90,0,0)); s.B('bow',X-.8,Y-2.4,Zb-.8,1.6,4.8,1.6,lt)
    for q in(-1,1):
        par='bow'; y=Y+q*2; z=Zb
        for i,(l,a,w) in enumerate(((4.4,-18,1.5),(4,44,1.2),(2.6,-58,1))): k=s.G(f'lb{q}{i}',par,(X,y,z),(q*-a*-1,0,0)); s.B(k,X-w/2,min(y,y+q*l)-.2,z-w/2,w,l+.4,w,bw,0,f'lb{i}'); par=k; y+=q*l
        s.lump(par,X,y-1 if q>0 else y-.6,z,1.8,1.6,1.8,metal(GO,2.4),.4,0,'lt')
    TZ,TY=2.2,9.4   # 시위가 걸린 자리(활에서 뒤로, 위아래로)
    for q in(-1,1): s.G(f'str{q}','bow',(X,Y+q*TY,Zb+TZ)); s.B(f'str{q}',X-.5,min(Y,Y+q*TY),Zb+TZ-.5,1,TY,1,flat(BN[4]),-.34,'str')
    s.G('arrow','bow',(X,Y,Zb+TZ)); s.B('arrow',X-.5,Y-.5,Zb+TZ-14,1,1,14,lambda x,y,z,nx,ny,nz,i,j: sh(WOOD,3,i,j),-.2); s.B('arrow',X-1,Y-.5,Zb+TZ-16,2,1,2.4,metal(BN,3)); 
    for r in(0,90): g=s.G(f'ft{r}','arrow',(X,Y,Zb+TZ),(0,0,r+45)); s.B(g,X-1.4,Y,Zb+TZ-3.4,2.8,0,3.4,lambda *a: sh(RD,3.4+(a[7]%2),a[6],a[7]),0,'fe')
    # 화살통
    s.G('quiver','chest',(2,18,4.4),(6,0,-26)); s.oct('quiver',2,11.6,5.4,4,10,4,lambda x,y,z,nx,ny,nz,i,j: sh(GO,2.2,i,j) if y>20.4 or y<12.6 else lt(x,y,z,nx,ny,nz,i,j),.8)
    for i,(x,z,h) in enumerate(((1,4.6,3),(2.8,4.8,4),(2,6.2,3.4),(1,6.2,4.2))): g=s.G(f'qa{i}','quiver',(x,18,z)); s.B(g,x-.5,21,z-.5,1,h,1,hide(WOOD,3),-.2,'qa'); s.B(g,x-1,21+h,z-.4,2,2.4,.8,lambda *a: sh(RD,3.4,a[6],a[7]),0,'qf'); s.B(g,x-.4,21+h,z-1,.8,2.4,2,lambda *a: sh(RD,3,a[6],a[7]),0,'qg')
    s.B('chest',-4.6,16.6,-3.8,9,1,1,lt) if False else None
    # ==== 동작
    K=ez; H=lambda *k:(lambda f:(lambda t:f(t)[0]))(ez(*k))
    def seat(up=lambda t:0,w=lambda t:0):
        for q,n in((1,'right'),(-1,'left')): s.mv(n+'_leg',lambda t,q=q:(50-20*up(t)+w(t),0,q*(34-4*up(t)))); s.mv(n+'_shin',lambda t,q=q:(-60+26*up(t)-w(t)*1.4,0,q*-26)); s.mv(n+'_foot',lambda t:(8,0,0))
    def string(d,has=lambda t:1):
        for q in(-1,1): s.mv(f'str{q}',lambda t,q=q:(q*-deg(math.atan2(max(0,d(t)),TY)),0,0),scale=lambda t:(1,math.hypot(TY,max(0,d(t)))/TY,1)); s.mv(f'lb{q}0',lambda t,q=q:(q*1.1*max(0,d(t)),0,0)); 
        s.mv('arrow',pos=lambda t:(0,0,max(0,d(t))),scale=lambda t:1 if has(t) else .02)
    def wind(T,k,b,a,l=.9):
        for i,f in enumerate(sc): s.flow(f,T,b if i==0 else (lambda t:(b(t) if callable(b) else b)*.8),a,k,i*1.3,l,.6,.3)
        s.flow(ts,T,b if not callable(b) else (lambda t:b(t)*.7),a*.8,k,2,.8)
        for f,q in zip(fl,(-1,1)): s.flow(f,T,0,a*.6,k,q)
        for i in range(4): s.mv(f'qa{i}',lambda t,i=i:(1.6*wob(k,T,t,i*1.7),0,1.6*wob(k,T,t,i)),lambda t,i=i:(0,.4*a/8*wob(k,T,t,i*1.1),0))
    z0=lambda t:0
    T=3.2; br=lambda t:wob(1,T,t); s.clip('idle',T); seat(); B_=lambda t:(1.2*br(t),0,0); C_=lambda t:(2*wob(1,T,t,-.4),0,0); s.mv('body',B_); s.mv('chest',C_); s.mv('head',K((0,0,-14,0),(1.1,0,-12,0),(1.6,-2,16,4),(2.7,0,14,3),(3.2,0,-14,0))); s.mv('jaw',lambda t:(4,0,0)); s.reach('left',lambda t:(-9.5,15+.4*br(t),-6.4),(-1,-.4,.6),lambda t:(56,18,14),B_,C_); s.reach('right',lambda t:(2.4,14.4+.3*br(t),-7.4),(1,-.3,.5),None,B_,C_); string(z0,lambda t:0); wind(T,1,8,6); s.sway('co',T,2,1,push=0)
    # 달리기: 말의 등에 맞춰 허리로 받아 낸다
    T=.8; s.clip('walk',T,30); seat(lambda t:.35+.25*wob(1,T,t,1)); s.mv('root',pos=lambda t:(0,1+.9*wob(1,T,t,.6),0)); B_=lambda t:(-17+5*wob(1,T,t,2),0,0); C_=lambda t:(-4-5*wob(1,T,t,1.4),0,0); s.mv('body',B_); s.mv('chest',C_); s.mv('head',lambda t:(19+2*wob(1,T,t,.4),0,0)); s.mv('jaw',lambda t:(7,0,0)); s.reach('left',lambda t:(-10,17+.8*wob(1,T,t,1),-8),(-1,-.4,.6),lambda t:(70,16,10),B_,C_); s.reach('right',lambda t:(2.2,16+.7*wob(1,T,t,2),-10.4),(1,-.3,.5),None,B_,C_); string(z0,lambda t:0); wind(T,1,36,10,1.1); s.sway('co',T,6,1,push=0,lift=8)
    # 연속 사격: .49초부터 .24초마다 한 발씩 여덟 발
    for nm,legs in(("volley",lambda w:seat(lambda t:.5*w(t))),("foot_volley",lambda w:s.stand((5,-5),lambda t:1.6,9))):   # 말 위에서, 땅에 서서
        T=2.6; s.clip(nm,T,40); w=lambda t:sm(0,.3,t)*(1-sm(2.25,2.6,t)); shots=[.49+.24*i for i in range(8)]; DR=8.6
        def d(t):
            if t<.49: return DR*sm(.16,.4,t)
            if t>=shots[-1]: return 0
            p=(t-.49)%.24; return DR*sm(.09,.21,p)
        has=lambda t: (.14<t<shots[-1]) and (t<.49 or (t-.49)%.24>.07)
        kick=lambda t:sum(math.exp(-(t-q)*16)*sm(0,.02,t-q) for q in shots if t>=q)
        B_=lambda t:(3*w(t)+1.2*kick(t),-36*w(t),0); C_=lambda t:(2*w(t)+2*kick(t),-22*w(t),0); legs(w); s.mv('body',B_); s.mv('chest',C_); s.mv('head',lambda t:(-3*w(t),56*w(t),-6*w(t))); s.mv('jaw',lambda t:(4+8*kick(t),0,0))
        BP=lambda t:tuple(lerp(a,b,w(t)) for a,b in zip((-9.5,15,-6.4),(-1.6,23.4,-13.6))); s.reach('left',BP,(-.6,-1,.2),lambda t:tuple(lerp(a,b,w(t)) for a,b in zip((56,18,14),(90,0,8*w(t)))),B_,C_)
        def RP(t):
            full=(-1.2,23.4,-13.6+TZ+d(t)+1); e=0 if t<.49 else (lambda p:sm(0,.04,p)*(1-sm(.05,.1,p)))((t-.49)%.24) if t<shots[-1] else sm(0,.2,t-shots[-1]); full=(full[0]+4*e*(t<shots[-1]),full[1]+.6*e,(full[2] if t<.49 else lerp(full[2],-2,e))); k=sm(0,.18,t)*(1-sm(2.25,2.6,t)); return tuple(lerp(a,b,k) for a,b in zip((2.4,14.4,-7.4),full))
        s.reach('right',RP,(1,.15,.7),None,B_,C_); string(d,has); wind(T,3,20,8); s.sway('co',T,3,3,push=0,lift=3)
    # 돌격: 말이 앞발을 드는 동안 뒤로 버티며 활을 치켜들고, 1.1초에 몸을 낮춰 내닫는다
    T=2.6; s.clip('charge',T,28); g=lambda t:sm(1.08,1.3,t)*(1-sm(2.25,2.6,t)); r=lambda t:sm(.1,.45,t)*(1-sm(1.05,1.22,t)); B_=lambda t:(-30*r(t)-32*g(t)+4*g(t)*sn(TAU*t/.42),0,0); C_=lambda t:(-8*r(t)-8*g(t),0,0); seat(lambda t:.9*max(r(t),g(t))); s.mv('root',pos=lambda t:(0,1.6*r(t)+2*g(t)+.7*g(t)*sn(TAU*t/.42),0)); s.mv('body',B_); s.mv('chest',C_); s.mv('head',lambda t:(26*r(t)*.4+36*g(t),0,0)); s.mv('jaw',lambda t:(4+24*max(r(t)*sm(.4,.6,t),g(t)*.8),0,0))
    mix3=lambda a,b,c:(lambda t:tuple(p+(q-p)*r(t)+(u-p)*g(t) for p,q,u in zip(a,b,c))); s.reach('left',mix3((-9.5,15,-6.4),(-11,31,-6),(-12,20,-6)),(-1,-.4,.6),mix3((56,18,14),(100,20,24),(30,10,60)),B_,C_); s.reach('right',mix3((2.4,14.4,-7.4),(2.4,17,-10),(2.2,17,-12)),(1,-.3,.5),None,B_,C_); string(z0,lambda t:0); wind(T,6,lambda t:-10*r(t)+46*g(t)+8,9,1.1); s.sway('co',T,6,6,push=0,lift=lambda t:16*g(t))
    # ---- 궁극기 유령 기마대: 등자를 딛고 일어서 활을 치켜들고 유령들을 부른 뒤, 1.5초에 앞을 가리키며 함께 내닫는다
    T=3.2; s.clip('cavalry',T,28); c=lambda t:sm(.05,.35,t)*(1-sm(1.35,1.52,t)); g=lambda t:sm(1.42,1.62,t)*(1-sm(2.9,3.2,t)); B_=lambda t:(6*c(t)-34*g(t)+4*g(t)*sn(TAU*t/.42),34*c(t)*sn(TAU*(t-.1)/1.5),0); C_=lambda t:(8*c(t)-8*g(t),18*c(t)*sn(TAU*(t-.1)/1.5),0); seat(lambda t:1.5*c(t)+.9*g(t)); s.mv('root',pos=lambda t:(0,4*c(t)+2*g(t)+.7*g(t)*sn(TAU*t/.42),0)); s.mv('body',B_); s.mv('chest',C_); s.mv('head',lambda t:(6*c(t)+38*g(t),20*c(t)*sn(TAU*(t-.1)/1.5),0)); s.mv('jaw',lambda t:(4+22*max(c(t)*sm(.3,.5,t),.8*g(t)),0,0))
    mx=lambda a,b,d:(lambda t:tuple(p+(q-p)*c(t)+(u-p)*g(t) for p,q,u in zip(a,b,d))); s.reach('left',mx((-9.5,15,-6.4),(-9,34,-2),(-7,24,-11)),(-1,-.4,.6),mx((56,18,14),(110,30*0,20),(84,0,30)),B_,C_); s.reach('right',mx((2.4,14.4,-7.4),(9,33,0),(2.2,17,-12)),(1,-.3,.5),None,B_,C_); string(lambda t:0,lambda t:0); wind(T,6,lambda t:10*c(t)+46*g(t)+8,10,1.1); s.sway('co',T,6,6,push=0,lift=lambda t:6*c(t)+16*g(t))
    # ---- 광포화: 말에서 굴러떨어져(.75초) 일어나 울부짖는다(1.5초)
    T=2.5; s.clip('fall',T,30); q0=lambda t:sm(.04,.74,t); cr=lambda t:sm(.3,.76,t)*(1-sm(1.05,1.4,t)); ro=lambda t:sm(1.25,1.5,t)*(1-sm(2.1,2.5,t)); tq=lambda t:sm(0,.4,t)*(1-sm(.55,.8,t)); CY_=16
    def arc(t): a_=rad(-360*q0(t)); return (0,CY_-CY_*cs(a_)+10*(1-sm(.2,.74,t))+13*sn(pi*q0(t)),-CY_*sn(a_)-24*q0(t)*0)
    s.mv('root',lambda t:(-360*q0(t),0,0),arc); s.stand((lambda t:3+4*cr(t),lambda t:-3-3*cr(t)),lambda t:.8+4.4*cr(t)+3*tq(t)+.8*ro(t),8); s.mv('body',lambda t:(-30*cr(t)-20*tq(t)+16*ro(t)+1.4*ro(t)*wob(18,T,t),0,0)); s.mv('chest',lambda t:(-14*cr(t)+14*ro(t),0,0)); s.mv('head',lambda t:(14*cr(t)+22*ro(t),0,4*ro(t)*wob(16,T,t))); s.mv('jaw',lambda t:(4+32*ro(t),0,0))
    for q,n in((1,'right'),(-1,'left')): s.mv(n+'_arm',lambda t,q=q:(30+30*tq(t)+(24 if q>0 else 0)*cr(t)-46*ro(t),0,q*(16+20*cr(t)+44*ro(t)))); s.mv(n+'_fore',lambda t,q=q:(50+20*tq(t)-10*ro(t),0,0))
    string(lambda t:0,lambda t:0); wind(T,4,lambda t:10+20*tq(t)-20*ro(t),10); s.sway('co',T,5,4,push=.4,lift=lambda t:20*ro(t))
    # 땅에 서 있기와 걷기: 몸을 숙이고 거칠게 숨 쉰다
    T=1.8; s.clip('stand',T); br=lambda t:wob(1,T,t); s.stand((4,-4),lambda t:1.4-.6*br(t),8); B_=lambda t:(-9+3*br(t),0,0); C_=lambda t:(-6+4*wob(1,T,t,-.5),0,0); s.mv('body',B_); s.mv('chest',C_); s.mv('head',lambda t:(12-3*br(t),0,2*wob(2,T,t))); s.mv('jaw',lambda t:(12+8*br(t),0,0)); s.reach('left',lambda t:(-9.5,15+.6*br(t),-7),(-1,-.4,.6),lambda t:(56,18,14),B_,C_); s.reach('right',lambda t:(5,14+.6*br(t),-7),(1,-.3,.5),None,B_,C_); string(lambda t:0,lambda t:0); wind(T,1,4,8); s.sway('co',T,3,1,push=.6)
    T=.8; s.clip('foot_walk',T,30); s.walklegs(T,19,4.4,.5,lambda t:1.2-.7*wob(2,T,t,-1),.9,4); s.mv('root',lambda t:(0,0,2*wob(1,T,t,.4))); B_=lambda t:(-17,-8*wob(1,T,t,1.5),0); C_=lambda t:(-6+2*wob(2,T,t),8*wob(1,T,t,1.2),0); s.mv('body',B_,lambda t:(0,-.8+.7*wob(2,T,t,-1),0)); s.mv('chest',C_); s.mv('head',lambda t:(20,0,0)); s.mv('jaw',lambda t:(14+4*wob(2,T,t),0,0)); s.reach('left',lambda t:(-10,17+wob(2,T,t),-7),(-1,-.4,.6),lambda t:(66,16,10),B_,C_); s.mv('right_arm',lambda t:(10-34*wob(1,T,t,1.5),0,16)); s.mv('right_fore',lambda t:(64,0,0)); string(lambda t:0,lambda t:0); wind(T,2,30,10,1.1); s.sway('co',T,5,2,drag=12)
    s.save()
def horse():
    s=Z('skeleton_horse'); ST=ramp('171a26 2c3346 475270 6c7a98 9aa8c0 d2dcea'); MN=ramp('120c18 241a2c 3c2c42 5c4458 8a6a78'); bn=lambda b=3,k=.7:bone(BN,b,k); gt=metal(GO,2.2); ar=metal(ST,2.6)
    s.G('horse_body','root',(0,16,8)); s.G('saddle','horse_body',(0,23,0))
    # 등뼈와 비어 있는 갈비뼈, 그 안에서 타는 불씨
    for i in range(6): z=-8+3.3*i; s.lump('horse_body',0,20.2+(.4 if i in(0,5) else 0),z,2.4,2.6,2.8,bn(3.2),.6,.01*(i%2),'vt'); s.B('horse_body',-.5,22.2,z-.5,1,1.4,1.4,bn(3.8),0,'vs')
    for i in range(5):
        z=-6.4+3*i; h=(6.4,7,7,6.2,4.6)[i]
        for q in(-1,1): n=s.G(f'rb{i}{q}','horse_body',(q*.8,21.4,z),(0,0,q*62)); s.B(n,q*.8-.6,21.4-4.4,z-.6,1.2,4.6,1.4,bn(3.2),0,'ra'); m=s.G(f'rc{i}{q}',n,(q*.8,17.1,z),(0,0,q*-56)); s.B(m,q*.8-.6,17.1-h,z-.6,1.2,h+.3,1.2,bn(3),-.02,f'rc{int(h)}'); 
        if i<4: s.B('horse_body',-3.4+.25*i,11.6+.3*i,z-.7,6.8-.5*i,1.2,1.4,bn(2.6),-.03,f'rs{i}')
    s.G('ember','horse_body',(0,16.6,-1)); s.lump('ember',0,14.6,-1,4,4.2,5,glow(EM,2),1)
    for i,(z,h) in enumerate(((-2.4,2.4),(0,3),(1.6,2))): n=s.G(f'em{i}','ember',(0,17.6,z)); s.B(n,-.8,17.6,z-.8,1.6,h,1.6,glow(EM,2.8),0,f'em{h}')
    # 가슴, 골반
    s.lump('horse_body',0,13,-9.4,7.4,8,4,bn(2.8),1.4); s.lump('horse_body',0,16.4,8.6,7.4,5.8,5.4,bn(2.9),1.4)
    # 다리: 넓적다리, 정강이, 발목, 발굽 (뒷다리는 뒤로 꺾인다)
    LG={}
    for q,sd in((1,'right'),(-1,'left')):
        for fr,z,hip,kn in(('front',-9,15.4,8.6),('back',8.4,16.6,8.8)):
            n=f'{fr}_{sd}'; x=q*3; s.G(n,'horse_body',(x,hip,z)); s.G(n+'_low',n,(x,kn,z)); s.G(n+'_hoof',n+'_low',(x,2.2,z)); LG[n]=(hip,kn,2.2)
            s.oct(n,x,kn+2.4,z,3.2,hip-kn-1.4,3.8 if fr=='front' else 4.4,bn(3),.8,0,fr+'u'); s.B(n,x-1,kn,z-1,2,3.2,2,bn(2.8),0,'lu'); s.lump(n+'_low',x,kn-1.2,z,2.6,2.6,2.8,bn(3.6),.6,0,'kn'); s.B(n+'_low',x-.8,2.6,z-.8,1.6,kn-3,1.8,bn(3),0,'ll'+fr); s.lump(n+'_low',x,1.6,z,2.4,2,2.4,bn(3.4),.6,0,'fk')
            s.oct(n+'_hoof',x,0,z-.7,3,1.8,3.4,lambda x_,y,z_,nx,ny,nz,i,j: sh(MN,1.6+ny,i,j),.6,0,'hf')
            for i,a in enumerate((150,-150)): s.strip(f'hl{n}{i}',n+'_low',(x+(.6 if i==0 else -.6)*1,3.4,z+1),a,26,(2,1),[(2,0)],EM,3,0,point=True,share='hl')
    # 목과 머리: 뼈마디, 비늘 갑옷, 두개골
    s.G('neck','horse_body',(0,20,-9.4),(-40,0,0)); s.G('neck2','neck',(0,25.4,-9.4),(12,0,0)); s.G('horse_head','neck2',(0,31,-9.4),(10,0,0))
    for g,y in(('neck',19.6),('neck',22.4),('neck2',25.2),('neck2',28)): s.lump(g,0,y,-9.4,3.4,3.1,4.4,bn(3),.8,.01*(int(y)%2),'nk')
    for g,y in(('neck',19.4),('neck',21.8),('neck2',24.6),('neck2',27)): k=s.G(f'np{int(y)}',g,(0,y+3,-11.4),(10,0,0)); s.B(k,-2.6,y,-12.4,5.2,3.2,1.4,metal(ST,2.8,GO,None,y),0,'np')
    s.lump('horse_head',0,28.6,-10.6,5,5.4,6.4,bn(3.4),1); s.oct('horse_head',0,28.8,-15.4,4.2,4,5.4,bn(3.2),.8); s.lump('horse_head',0,28.4,-19,3.8,3.4,3.6,bn(3.2),.6)
    for q in(-1,1):
        s.B('horse_head',q*2.2-.5,31,-12.4,1,2,2.2,lambda *a:lit(EM[3 if a[7]==0 else 2]) if a[3] and a[6]%3!=0 else flat(BONE[0])(),.12,'ey'); s.B('horse_head',q*1.4-.4,30.2,-20.9,.8,1,.8,flat(BONE[0]),0,'nz')
        k=s.G(f'ear{q}','horse_head',(q*1.6,33.4,-8.6),(12,0,q*-12)); s.strip(f'ea{q}',k,(q*1.6,33.4,-8.6),0,0,(2,1),[(3,0)],BN,3.4,1,up=True,point=True,share='ea')
    s.G('horse_jaw','horse_head',(0,29,-9.6),(-2,0,0)); s.B('horse_jaw',-1.6,27.2,-18.6,3.2,1.2,9,bn(2.7)); s.B('horse_jaw',-1.4,28.2,-18.4,2.8,.9,4,lambda x,y,z,nx,ny,nz,i,j: BN[4] if int(z*1.5+60)%2 else BONE[0]); s.lump('horse_jaw',0,26.8,-10.6,3.8,3.4,3.4,bn(2.8),.8)
    s.B('horse_head',-2,33.4,-15.6,4,1.2,8,metal(ST,3.2),.05); s.B('horse_head',-1.5,32.4,-18.4,3,1,4,metal(ST,3)); s.B('horse_head',-2.2,33,-16,4.4,1,1,gt,.05); s.G('spike','horse_head',(0,34.4,-13),(24,0,0)); s.B('spike',-1,34,-14,2,2,2,gt); s.B('spike',-.5,36,-13.5,1,5,1,metal(GO,3.2))
    # 불씨가 섞인 갈기와 꼬리
    mn=[]
    for i,(g,y) in enumerate((('neck',20.6),('neck',23),('neck2',25.6),('neck2',28.2),('horse_head',32),('horse_head',33.6))):
        for q in(-1,1): mn.append(s.strip(f'mn{i}{q}',g,(q*.5,y,-7.2 if i<4 else -7.4+(i-5)*2),180+q*16,64,(4,2),[(3,0),(3,-8),(3,-8)],MN,2.6,0,rag=3,seed=i*2+q,mark=lambda X,Y,o,i=i: lit(EM[2 if Y<8 else 3]) if Y>=6+(int(X*3+i)%3) else None))
    tl=[s.strip(f'tl{i}','horse_body',(x,21,11.4),180+x*8,34,(3,2),[(4,0),(4,-8),(4,-8),(3,-6)],MN,2.6,1,rag=4,seed=i*3,mark=lambda X,Y,o,i=i: lit(EM[2 if Y<13 else 3]) if Y>=11+(int(X*3+i+30)%3) else None) for i,x in enumerate((-1.2,1.2))]
    # 마갑과 안장
    s.G('pey','horse_body',(0,21,-11),(8,0,0)); s.lump('pey',0,14.6,-11.8,9.4,7,3,metal(ST,2.8,GO,None,15.6),1.2); s.lump('pey',0,16.6,-13.4,3,3,1.6,gt,.6)
    for q in(-1,1): k=s.G(f'ps{q}','horse_body',(q*4.2,21,-9),(0,0,q*8)); s.lump(k,q*4.6,15.4,-8.4,2,6.6,5,metal(ST,2.6,GO,None,16.4),.6,0,'ps'); k=s.G(f'cr{q}','horse_body',(q*4,22,8),(0,0,q*10)); s.lump(k,q*4.4,16.8,8.6,2,6,6.4,metal(ST,2.6,GO,None,17.8),.6,0,'cr')
    s.lump('horse_body',0,21.4,8.6,8,2.2,6.6,metal(ST,3),1)
    s.B('horse_body',-4.4,22.4,-5.8,8.8,1.2,11,cloth(RD,3,.6),.05); s.oct('horse_body',0,23.4,-.4,7,1.2,8,hide(LE,2.6),1); s.lump('horse_body',0,23.6,4,7.4,3,1.8,hide(LE,3),.5); s.lump('horse_body',0,23.6,-5,3,3,1.8,gt,.5)
    dr=[(s.strip(f'dp{i}','horse_body',(q*4.5,23,z),q*-90,6,(5,5.6),[(4,0),(3,-4)],RD,3,1,trim=GO,seed=i*2,mark=(lambda X,Y,o: GO[2] if o and abs(X)+abs(Y-3)<2.2 else None)),rad(q*-90)) for i,(q,z) in enumerate(((1,-3),(1,2.4),(-1,-3),(-1,2.4)))]; s.rings['dp']=dr
    rn=[s.strip(f'rn{q}','horse_jaw',(q*2,28.4,-15),q*-90,-6,(1,1),[(1,0)],LE,3,1) for q in(-1,1)]
    # ==== 동작
    K=ez; H=lambda *k:(lambda f:(lambda t:f(t)[0]))(ez(*k))
    def leg(n,F,Y,drop,toe=lambda t:0):
        hip,kn,ft=LG[n]; k=1 if n[0]=='f' else -1; A=lambda t: ik(F(t),hip-ft-drop(t)-Y(t),hip-kn,kn-ft,k); s.mv(n,lambda t:(A(t)[0],0,0)); s.mv(n+'_low',lambda t:(A(t)[1]-A(t)[0],0,0)); s.mv(n+'_hoof',lambda t:(-A(t)[1]+toe(t),0,0))
    def fire(T,k,b=0,a=8,big=lambda t:1):
        for i,f in enumerate(mn): s.flow(f,T,b,a,k,i*.6,1,.5,.4)
        for i,f in enumerate(tl): s.flow(f,T,(lambda t:b(t)*.8) if callable(b) else b*.8,a,k,i,.9,.9,.4)
        s.mv('ember',scale=lambda t:big(t)*(1+.12*wob(2*k,T,t)))
        for i in range(3): s.mv(f'em{i}',lambda t,i=i:(10*wob(2*k,T,t,i),0,10*wob(k,T,t,i*2)),scale=lambda t,i=i:(1,1+.35*wob(3*k,T,t,i*2),1))
        for n in LG:
            for i in(0,1): s.mv(f'hl{n}{i}_0',lambda t,i=i:(12*wob(2*k,T,t,i*2+len(n)),0,0))
    T=3.4; br=lambda t:wob(1,T,t); s.clip('idle',T); dp=lambda t:.35-.25*br(t); paw=lambda t:sm(1.5,1.8,t)*(1-sm(2.5,2.8,t)); s.mv('horse_body',lambda t:(.6*br(t),0,0),lambda t:(0,-dp(t)*.6,0))
    for n,f in(('front_right',lambda t:-1+paw(t)*(3+3*cs(TAU*(t-1.8)/.34))),('front_left',lambda t:.6),('back_right',lambda t:-.5),('back_left',lambda t:1.6)): leg(n,f,(lambda t:paw(t)*(1.6-1.4*sn(TAU*(t-1.8)/.34))) if n=='front_right' else (lambda t:0),dp)
    s.mv('neck',lambda t:(2+3*br(t)-5*paw(t),5*wob(1,T,t,1),0)); s.mv('neck2',lambda t:(2*wob(1,T,t,-.6)-4*paw(t),4*wob(1,T,t,.6),0)); s.mv('horse_head',K((0,0,0,0),(.7,-6,0,8),(.85,4,0,-9),(1,-4,0,7),(1.2,0,0,0),(1.9,-10,0,0),(2.6,-8,0,0),(3.4,0,0,0))); s.mv('horse_jaw',H((0,0),(.8,-9),(1.1,0),(3.4,0)) and (lambda t,f=H((0,0),(.8,-9),(1.1,0),(3.4,0)):(f(t),0,0))); fire(T,1,-14,7); s.sway('dp',T,2,1,push=0)
    # 달리기: 뒷발부터 차고 나가 네 발이 모두 뜨는 습보
    T=.8; s.clip('walk',T,36); OF=dict(back_left=0,back_right=.13,front_left=.46,front_right=.6); bob=lambda t:1.5*wob(1,T,t,2.1)
    s.mv('horse_body',lambda t:(5.5*wob(1,T,t,.5),0,1*wob(1,T,t)),lambda t:(0,bob(t)+.2,0))
    for n,o in OF.items():
        st=lambda t,o=o,n=n: step(t/T+o,24,7 if n[0]=='f' else 5,.34); leg(n,lambda t,st=st,n=n:st(t)[0]+(1.5 if n[0]=='f' else -1),lambda t,st=st:st(t)[1],lambda t:1.1-bob(t)*-1*0+.2*0-0,lambda t,o=o:(lambda p:-40*sm(.3,.5,p)*(1-sm(.75,.98,p)))((t/T+o)%1))
    s.mv('neck',lambda t:(-9-9*wob(1,T,t,1.2),0,0)); s.mv('neck2',lambda t:(5+6*wob(1,T,t,.5),0,0)); s.mv('horse_head',lambda t:(12+7*wob(1,T,t,-.4),0,0)); s.mv('horse_jaw',lambda t:(-4-4*wob(1,T,t,1),0,0)); s.mv('pey',lambda t:(4*wob(1,T,t,1),0,0)); fire(T,1,22,12); s.sway('dp',T,8,1,push=0,lift=10)
    # 연속 사격 때는 달리기를 그대로 쓰고, 멈춰 서서 쏠 때만 쓰는 자세
    # 돌격: 앞발을 들고 일어섰다가(1.1초) 목을 뻗고 내닫는다
    for nm,T,r,g in(('charge',2.6,lambda t:sm(.08,.5,t)*(1-sm(1.0,1.2,t)),lambda t:sm(1.05,1.25,t)*(1-sm(2.2,2.6,t))),('cavalry',3.2,lambda t:sm(.7,1.0,t)*(1-sm(1.4,1.58,t)),lambda t:sm(1.45,1.62,t)*(1-sm(2.9,3.2,t)))):   # 유령 기마대는 더 늦게 일어선다
        s.clip(nm,T,36); C=.42; bob=lambda t:1.6*g(t)*sn(TAU*t/C+2.1)
        s.mv('horse_body',lambda t:(40*r(t)+2*r(t)*wob(9,T,t)+6*g(t)*sn(TAU*t/C+.5)-3*g(t),0,0),lambda t:(0,1.5*r(t)+bob(t)-1.6*g(t),0))
        for n,o in OF.items():
            st=lambda t,o=o: step(t/C+o,27,6,.32); q=1 if 'right' in n else -1
            if n[0]=='f': F=lambda t,st=st,q=q: .4*(1-g(t))+g(t)*(st(t)[0]+2)+r(t)*(6+3*sn(TAU*t/.4+q*1.4)); Yy=lambda t,st=st,q=q: g(t)*st(t)[1]+r(t)*(5+2.4*cs(TAU*t/.4+q*1.4)); leg(n,F,Yy,lambda t:.4+.8*g(t),lambda t:-30*r(t)-14*g(t))
            else:   # 일어설 때 뒷다리는 몸이 젖혀진 만큼 되돌려 땅을 딛는다
                hip,kn,ft=LG[n]
                def A(t,st=st,q=q): a=ik(g(t)*(st(t)[0]-1)+r(t)*(-1.5*q-1),hip-ft-.5-1.0*g(t)+1.2*r(t)*0-g(t)*st(t)[1],hip-kn,kn-ft,-1); return a[0]-40*r(t),a[1]-40*r(t)
                s.mv(n,lambda t,A=A:(A(t)[0],0,0)); s.mv(n+'_low',lambda t,A=A:(A(t)[1]-A(t)[0],0,0)); s.mv(n+'_hoof',lambda t,A=A:(-A(t)[1]-40*r(t)-16*g(t),0,0))
        s.mv('neck',lambda t:(8*r(t)-24*g(t)-5*g(t)*sn(TAU*t/C+1.2),0,0)); s.mv('neck2',lambda t:(-14*r(t)-6*g(t),0,5*r(t)*wob(8,T,t))); s.mv('horse_head',lambda t:(-20*r(t)+30*g(t),0,6*r(t)*wob(8,T,t,-1))); s.mv('horse_jaw',lambda t:(-26*r(t)*sm(.3,.5,t)-16*g(t),0,0)); fire(T,6,lambda t:-20*r(t)+30*g(t)-14*(1-g(t))*(1-r(t)),11,lambda t:1+.5*max(r(t),g(t))); s.sway('dp',T,6,6,push=0,lift=lambda t:14*g(t)+6*r(t))
    # ---- 말이 쓰러진다: 앞다리가 꺾이고 옆으로 무너진다
    T=1.6; s.clip('die',T,30); a1=lambda t:sm(0,.4,t); a2=lambda t:sm(.35,.95,t); s.mv('root',lambda t:(0,0,84*a2(t)),lambda t:(-6*a2(t),3*a2(t)+2.4*math.exp(-9*max(0,t-.95))*(t>.95)*abs(sn(16*(t-.95))),0)); s.mv('horse_body',lambda t:(-20*a1(t)*(1-a2(t)),0,0),lambda t:(0,-5*a1(t)*(1-a2(t)),0))
    for n in LG: q=1 if 'right' in n else -1; fr=n[0]=='f'; s.mv(n,lambda t,fr=fr,q=q:((46 if fr else 22)*a1(t)-(20*q+10)*a2(t)*wob(1,.5,t)*(1-sm(.9,1.5,t)),0,0)); s.mv(n+'_low',lambda t,fr=fr:((-84 if fr else 40)*a1(t)*(1-.5*a2(t)),0,0)); s.mv(n+'_hoof',lambda t:(-20*a1(t),0,0))
    s.mv('neck',lambda t:(-20*a1(t)+34*a2(t),0,10*a2(t))); s.mv('neck2',lambda t:(-14*a1(t)+20*a2(t),0,0)); s.mv('horse_head',lambda t:(20*a1(t)-20*a2(t),0,0)); s.mv('horse_jaw',lambda t:(-26*a1(t),0,0)); fire(T,2,-10,8,lambda t:1-.95*sm(.5,1.3,t)); s.sway('dp',T,4,2,push=0,lift=lambda t:14*a1(t))
    s.save()
if __name__=='__main__': rider(); horse()
