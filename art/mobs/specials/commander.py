from zkit import *
def commander():
    s=Z('commander'); ST=ramp('171a26 2c3346 475270 6c7a98 9aa8c0 d2dcea'); GO=ramp('5a3308 a8691a e8a92c ffe07a fff2b8'); RD=ramp('2a0710 560c1a 8c1626 bc2432 e04a44 f88068'); EY=ramp('7d101b e8384f ff7a4a ffe0a0'); DK=ramp('100c10 221a20 3a2c30 54403c'); BN=ramp('3a3228 7d7663 b0a88c d8d2ba f4f1e4 ffffff')
    s.legs2(2.3,12,6.4); s.trunk(waist=12,chest=17.6,neck=24.6,shoulder=(7,22.4),elbow=6,wrist=5.2,lean=0,hunch=2,head=2)
    ar=metal(ST,2.4); gt=metal(GO,2.1); mail=lambda x,y,z,nx,ny,nz,i,j: sh(DK,1.4+((int(x+40)+int(y))%2)*1.3+ny*.5,i,j)
    for n,x in(('right',2.3),('left',-2.3)):
        q=1 if x>0 else -1; s.oct(n+'_leg',x,6,0,4.6,6.4,4.8,mail,1,0,'th'); s.B(n+'_leg',x-2,7,-3,4,4.6,1.4,metal(ST,2.8,GO,None,7),.05,'cu'); s.oct(n+'_shin',x,1.6,0,4,4.8,4.4,ar,1,.05,'sn'); s.lump(n+'_shin',x,5,-1.6,4,2.8,3,gt,1,0,'kn'); s.B(n+'_shin',x-.5,2,-3,1,4,1,gt,-.05,'gr'); s.B(n+'_foot',x-2,0,-2.4,4,2,4.6,ar,.15,'ft'); s.B(n+'_foot',x-1.5,0,-4.4,3,1.4,2,metal(ST,3),.1,'fu')
    # 몸통: 가운데가 솟은 흉갑, 황금 사자 얼굴, 층층이 내려오는 허리 판
    s.oct('body',0,11.4,0,8,6.6,5.6,mail,1); s.oct('body',0,12.6,0,8.6,1.6,6.2,metal(ST,2.4),1,.1); s.oct('body',0,14.6,0,9,1.6,6.6,metal(ST,2.7),1,.1); s.lump('chest',0,16.6,0,11,7.4,7,ar,1.4); s.B('chest',-3,17.6,-4.3,6,5.4,1.4,metal(ST,3),0); 
    s.G('lion','chest',(0,20.4,-4.6),(-6,0,0)); s.lump('lion',0,18.4,-5,5,4.4,2,gt,1); s.B('lion',-1,17.6,-6.6,2,1.8,1.4,metal(GO,2.8)); 
    for q in(-1,1): s.B('lion',q*1.5-.5,20.6,-6.4,1,1,.6,glow(EY,2.4),-.05,'le'); s.strip(f'mn{q}','lion',(q*2.4,22,-5),0,-10,(2,1),[(4,0)],GO,2.4,1,point=True,roll=q*24,share='mn')
    s.B('lion',-1.5,16.6,-5.8,3,1.2,1,gt); s.oct('chest',0,22.8,0,8,2.6,6.6,metal(ST,3,GO,None,22.8),1,.1); s.oct('body',0,11,0,9.4,2,7,hide(DK,2),1.2,.1); s.lump('body',0,10.4,-3.6,3.4,3,1.6,gt,1)
    # 갑옷 치마: 앞뒤는 붉은 천, 옆은 판
    def tas(i,a):
        f=abs(((a+180)%360)-180)
        if f<20: return dict(ws=(4,5),segs=[(3,0),(3,-2),(3,-3)],rag=2,trim=GO,rp=RD,base=3)
        if f>160: return dict(ws=(4,5),segs=[(3,0),(3,-2),(3,-3)],rag=3,rp=RD,base=2.4)
        return dict(ws=(4.4,4.6),segs=[(4,0),(3,4)],trim=GO,rp=ST,base=2.7,fold=.3)
    s.ring('sk','body',11.6,4.4,3.2,8,(4,5),[(4,0),(4,0)],ST,8,each=tas)
    # 뿔 투구: 얼굴 틈에서 눈이 탄다. 뿔은 네 마디로 휘고, 붉은 갈기가 등까지 내려온다
    s.face('head',0,24.4,0,EY,True,7.4,dark=.4)
    s.lump('head',0,29.8,.2,10,5.4,10,metal(ST,2.8),1.2); s.B('head',-5.1,29.7,-5.3,10.2,1.4,10.4,gt,.05); s.B('head',-.6,26.6,-5.6,1.2,4,1.2,gt,-.05); s.B('head',-3.8,24.2,3,7.6,5,2,ar)
    for q in(-1,1): s.G(f'ck{q}','head',(q*4.6,28,-1),(0,0,q*4)); s.B(f'ck{q}',q*4.6-.7,23.6,-4.8,1.4,5,6.4,metal(ST,2.6,GO,None,23.6),0,'chk')
    for q,n in((1,'right'),(-1,'left')):
        par='head'; px,py=q*4.8,32.2; s.G('hb'+n,'head',(px,py,-.4)); s.oct('hb'+n,q*5.6,30.6,-.4,2.4,3.2,3.4,gt,.8,0,'hr')
        for i,(l,w,a) in enumerate(((4.4,3,-76),(4.2,2.5,38),(4,1.9,30),(3.4,1.2,16))): k=f'horn{i}_{n}'; s.G(k,par,(px,py,-.4),(-6 if i else 0,0,q*a)); s.B(k,px-w/2,py-.5,-.4-w/2,w,l+.8,w,bone(BN,2.4+.7*i),0,f'ho{i}'); par=k; py+=l
    s.B('head',-1,34.6,-4.4,2,1.4,9.4,gt); mane=[]
    for i,(z,t) in enumerate(((-3.4,-22),(-.4,-48),(2.4,-78),(4.6,-112))): mane.append(s.strip(f'pl{i}','head',(0,35.4,z),180,t,(3,2),[(3,0),(3,-26),(3,-20)][:2 if i<1 else 3],RD,3.6,1,rag=2,up=True,seed=i))
    # 어깨: 세 겹 견갑
    for q,n in((1,'right'),(-1,'left')):
        x=q*7
        for i,(y,w) in enumerate(((21.4,7),(19,6.6),(16.8,6))): k=f'pa{i}_{n}'; s.G(k,n+'_arm',(q*5.4,22.6,0),(0,0,q*(12-5*i))); s.lump(k,x+q*(.8-.2*i),y,0,w,3.2-.3*i,w+.6,metal(ST,3-.3*i,GO,None,y+1 if i else None),1.2,0,f'pa{i}')
        s.G('ps'+n,'pa0_'+n,(x+q*.8,24.4,0),(0,0,q*-20)); s.B('ps'+n,x+q*.8-1,24,-1,2,2,2,gt,0,'ps0'); s.B('ps'+n,x+q*.8-.5,26,-.5,1,3,1,metal(GO,3),0,'ps1')
        s.oct(n+'_arm',x,16,0,4.2,6,4.4,mail,1,0,'ua'); s.oct(n+'_fore',x,11.4,0,4.4,5.4,4.6,ar,1,0,'fa'); s.B(n+'_fore',x-2.6,15,-2.6,5.2,1.2,5.2,gt,0,'el'); s.B(n+'_fore',x-2.6,11.2,-2.6,5.2,1,5.2,gt,0,'wr'); s.hand(n,metal(ST,2.2),3.6,60)
    # 찢어진 망토
    s.rings['cp']=[(s.strip(f'cp{i}','chest',(x,23.6,3.6-abs(x)*.08),180-x*3,9,(3.6,5),[(5,0),(5,-2),(5,-3),(4,-4)],RD,2.7,1,rag=5,seed=i*3+2,side=GO if i in(0,3) else None,lining=DK),pi) for i,x in enumerate((5,1.7,-1.7,-5))]
    for q in(-1,1): s.lump('chest',q*5,22.6,2.8,2.6,2.6,2.4,gt,.8,0,'cl')
    # 등의 군기: 두 폭 천이 바람에 물결친다
    s.G('banner','chest',(0,17,5),(-7,0,0)); wd=lambda x,y,z,nx,ny,nz,i,j: sh(WOOD,2+(int(y+x+40)%7==0)*-1.3+(nx>0)*.6,i,j); s.B('banner',-.7,13,4.4,1.4,41,1.4,wd); s.B('banner',-7.5,50.4,4,15,1.4,1.4,wd); s.lump('banner',0,53.6,5.1,3,2.4,3,gt,1); s.B('banner',-.5,56,4.6,1,3,1,metal(GO,3))
    for q in(-1,1): s.lump('banner',q*7.8,49.9,4.7,2,2.4,2.4,gt,.6,0,'bk')
    # 문장: 뿔 달린 해골 왕관
    em=["............","..g......g..",".gg......gg.",".ggg....ggg.","..ggggggggg.".replace('ggggggggg.','gggggggg..'),"...gggggg...","..gggggggg..","..gkkggkkg..","..gkkggkkg..","..ggggwggg..".replace('w','k'),"...gggggg...","...gkgkgg...".replace('gkgkgg','gkgkgk'),"............",".....gg.....","....gggg....",".....gg....."]
    def mk(ox):
        def m(X,Y,o):
            a=int(math.floor(X+ox+6)); b=int(Y)-1
            if not o: a=11-a
            if 0<=b<len(em) and 0<=a<12 and em[b][a]!='.': return GO[3 if (a+b)%3 else 2] if em[b][a]=='g' else RD[0]
        return m
    fl=[]
    for i,x in enumerate((3,-3)): fl.append(s.strip(f'flag{i}','banner',(x,50.4,4.2),0,4,(6,6),[(5,0),(5,0),(4,0),(4,0)],RD,3.2,1,rag=5,mark=mk(-x),seed=i*4,side=None))
    # 전투 뿔피리
    X=7; s.G('warhorn','right_hand',(X,10.6,-1),(0,0,0)); s.B('warhorn',X-.8,9.8,0,1.6,1.6,2.4,gt); s.G('wh1','warhorn',(X,10.6,0),(-16,0,0)); s.B('wh1',X-1.2,9.4,-3.4,2.4,2.4,3.6,bone(BN,2.6)); s.G('wh2','wh1',(X,10.6,-3.2),(-20,0,0)); s.B('wh2',X-1.7,8.9,-6.4,3.4,3.4,3.6,bone(BN,3.2)); s.B('wh2',X-1.9,8.7,-5.2,3.8,3.8,1,gt); s.G('wh3','wh2',(X,10.6,-6.2),(-22,0,0)); s.B('wh3',X-2.4,8.2,-9.6,4.8,4.8,3.8,lambda x,y,z,nx,ny,nz,i,j: (flat(BONE[0])() if nz<0 and 0<i<4 and 0<j<4 else sh(GO,2.4,i,j)) if nz<0 or z<-8.8 else bone(BN,3.6)(x,y,z,nx,ny,nz,i,j))
    # ==== 동작
    def flag(T,a=8,k=2,b=0):
        b_=b if callable(b) else (lambda t:b)
        for i,f in enumerate(fl):
            for j,n in enumerate(f): s.mv(n,lambda t,i=i,j=j:((b_(t) if j==0 else -b_(t)*.15)+a*(.5+.4*j)*wob(k,T,t,-j*1.1-i*.7),0,a*.2*wob(k,T,t,-j-i)))
        for i,f in enumerate(mane): s.flow(f,T,-3,6,k,i*.5,.8,.6)
    K=ez; T=3.4; br=lambda t:wob(1,T,t); s.clip('idle',T); s.stand((1.6,-1.6),lambda t:.3-.2*br(t),4); s.mv('body',lambda t:(1.6,0,0)); s.mv('chest',lambda t:(2.4+2.2*br(t),0,0)); s.mv('head',ez((0,0,-22,0),(1.2,2,-20,0),(1.7,-3,18,0),(2.8,1,20,0),(3.4,0,-22,0)))
    s.mv('right_arm',lambda t:(10+2*br(t),0,10+2*br(t))); s.mv('right_fore',lambda t:(46+2*br(t),-14,0)); s.mv('right_hand',lambda t:(-10,0,0)); s.mv('left_arm',lambda t:(-16+2*br(t),0,-36-2*br(t))); s.mv('left_fore',lambda t:(30,0,66)); s.mv('banner',lambda t:(-1.5*wob(1,T,t,1),0,1.5*wob(1,T,t))); flag(T); s.sway('sk',T,2,1,push=.6); s.sway('cp',T,3.5,1,push=0)
    # 행진: 무릎을 높이 들고 발을 굴러 디딘다. 깃발이 박자마다 휘청인다
    T=1.1; s.clip('walk',T,24); hit=lambda t:sum(math.exp(-((t/T-o)%1)*9)*sm(0,.05,(t/T-o)%1) for o in(0,.5)); s.walklegs(T,18,5.4,.55,lambda t:.4+1.1*hit(t)-.4*wob(2,T,t,-1),.8,1); s.mv('root',lambda t:(0,0,1.6*wob(1,T,t,.4))); s.mv('body',lambda t:(-1,-8*wob(1,T,t,1.5),0),lambda t:(0,-1.1*hit(t),0)); s.mv('chest',lambda t:(3-2.4*hit(t-.05),4*wob(1,T,t,1.3),0)); s.mv('head',lambda t:(-2+3*hit(t-.12),5*wob(1,T,t,1.5),0))
    for q,n in((1,'right'),(-1,'left')): s.mv(n+'_arm',lambda t,q=q:(8-q*30*wob(1,T,t,1.5),0,q*(12+3*hit(t-.08)))); s.mv(n+'_fore',lambda t,q=q:(44-q*16*wob(1,T,t,1.1),0,0)); s.mv('pa0_'+n,lambda t,q=q:(0,0,q*5*hit(t-.1))); s.mv('pa1_'+n,lambda t,q=q:(0,0,q*8*hit(t-.14))); s.mv('pa2_'+n,lambda t,q=q:(0,0,q*10*hit(t-.18)))
    s.mv('right_hand',lambda t:(-20,0,0)); s.mv('banner',lambda t:(-3-3*hit(t-.1),0,4*wob(1,T,t,-.3))); flag(T,10,2,-14); s.sway('sk',T,3,2,drag=6); s.sway('cp',T,6,2,push=0,drag=lambda t:14+5*wob(2,T,t))
    # 진군 나팔: .6초부터 불고, 2.1초에 앞을 가리킨다
    T=3; s.clip('rally',T,22); bl=lambda t:sm(.55,.7,t)*(1-sm(1.75,1.9,t)); pt=lambda t:sm(1.9,2.12,t)*(1-sm(2.6,3,t))
    s.stand((lambda t:1.6-4*pt(t),lambda t:-1.6+0*pt(t)-3*bl(t)*0+8*pt(t)),lambda t:.3+1.1*pt(t),4); s.mv('body',K((0,1.6,0,0),(.45,10,0,0),(.62,12,0,0),(1.8,9,0,0),(2.12,-12,-20,0),(2.6,-11,-19,0),(3,1.6,0,0))); s.mv('chest',lambda t,f=K((0,2.4,0,0),(.4,12,0,0),(.6,16,0,0),(1.2,9,0,0),(1.8,2,0,0),(2.12,-5,-12,0),(2.6,-5,-12,0),(3,2.4,0,0)):(f(t)[0]+1.2*bl(t)*wob(18,T,t),f(t)[1],0)); s.mv('head',K((0,0,-22,0),(.5,8,0,0),(.7,14,0,0),(1.8,10,0,0),(2.12,10,28,0),(2.6,10,28,0),(3,0,-22,0)))
    s.mv('right_arm',K((0,10,0,10),(.5,92,30,0),(1.8,94,30,0),(2.15,-20,0,34),(2.6,-18,0,34),(3,10,0,10))); s.mv('right_fore',K((0,46,-14,0),(.5,68,26,0),(1.8,68,26,0),(2.15,50,0,0),(2.6,50,0,0),(3,46,-14,0))); s.mv('right_hand',K((0,-10,0,0),(.5,-164,-10,0),(1.8,-166,-10,0),(2.15,-20,0,0),(3,-10,0,0)))
    s.mv('left_arm',K((0,-16,0,-36),(.6,-10,0,-46),(1.75,-14,0,-48),(1.95,130,0,-20),(2.14,104,-20,-2),(2.6,106,-20,-2),(3,-16,0,-36))); s.mv('left_fore',K((0,30,0,66),(1.75,34,0,66),(1.95,30,0,10),(2.14,2,0,0),(2.6,2,0,0),(3,30,0,66))); s.mv('left_fing',K((0,0,0,0),(1.9,0,0,0),(2.14,-56,0,0),(2.6,-56,0,0),(3,0,0,0)))
    s.mv('banner',lambda t:(-2*bl(t)*wob(9,T,t),0,3*pt(t)*wob(3,T,t)),scale=lambda t:1+.1*bl(t)+.06*pt(t)); flag(T,9,4,lambda t:26*bl(t)-24*pt(t)); s.mv('wh3',scale=lambda t:1+.16*bl(t)*(.6+.4*wob(9,T,t))); s.sway('sk',T,2.5,3,push=.7); s.sway('cp',T,5,4,push=0,drag=lambda t:16*bl(t)+22*pt(t))
    # ---- 궁극기 총공격 명령: 등의 깃발을 뽑아 들고 휘두르다가, 1.5초에 앞으로 내지른다
    T=3.5; s.clip('assault',T,28); BP=K((0,0,0,0),(.26,0,0,0),(.6,9,9,-13),(1.24,9,11,-12),(1.5,8,2,-20),(2.55,8,2,-20),(2.95,5,12,-6),(3.3,0,0,0),(3.5,0,0,0)); wv=lambda t:sm(.5,.68,t)*(1-sm(1.2,1.36,t)); th=lambda t:sm(1.3,1.5,t)*(1-sm(2.5,2.85,t)); hold=lambda t:sm(.12,.26,t)*(1-sm(3.2,3.42,t))
    BR_=lambda t:(-64*th(t)+10*wv(t)+3*th(t)*wob(8,T,t),0,30*wv(t)*sn(TAU*(t-.5)/.72)); GY=H_=K((0,31),(.28,31),(.6,20),(1.24,18),(1.5,20),(2.55,20),(2.95,24),(3.25,31),(3.5,31)); s.mv('banner',BR_,BP); flag(T,12,6,lambda t:-30*wv(t)*cs(TAU*(t-.5)/.72)+34*th(t))
    B_=lambda t:(8*wv(t)-20*th(t),-22*th(t),0); C_=lambda t:(8*wv(t)-6*th(t),-10*th(t),0); s.stand((lambda t:1.6-9*th(t),lambda t:-1.6+11*th(t)),lambda t:.3+2.8*th(t),4); s.mv('root',pos=lambda t:(0,0,-5*th(t))); s.mv('body',B_); s.mv('chest',C_); s.mv('head',lambda t:(6*wv(t)+18*th(t),-22*(1-sm(0,.3,t))-22*sm(3.1,3.5,t)+30*th(t),0))
    def grip(t):   # 깃대에서 손이 쥐는 자리. 깃발의 움직임을 그대로 따라간다
        r=euler(add3((-7,0,0),BR_(t))); v=(0,GY(t)[0]-17,.1); return add3(add3((0,17,5),BP(t)),tuple(sum(r[i][k]*v[k] for k in range(3)) for i in range(3)))
    rest=(9,12.6,-5); s.reach('right',lambda t:tuple(lerp(a,b,hold(t)) for a,b in zip(rest,grip(t))),(1,-.5,.4),lambda t:(-10+40*hold(t)-50*th(t),0,0)); s.mv('warhorn',scale=lambda t:1-.99*sm(.05,.2,t)*(1-sm(3.3,3.45,t)))
    s.mv('left_arm',lambda t:(-16*(1-wv(t))*(1-th(t))+126*wv(t)+118*th(t),-14*th(t),-36+18*wv(t)+30*th(t))); s.mv('left_fore',lambda t:(30*(1-th(t)),0,66*(1-wv(t))*(1-th(t)))); s.mv('left_fing',lambda t:(-56*th(t),0,0)); s.sway('sk',T,3,3,push=.7,drag=lambda t:14*th(t)); s.sway('cp',T,6,4,push=0,drag=lambda t:14*wv(t)+34*th(t))
    # ---- 복수 명령: 깃발을 땅에 꽂고(.7초) 붙든 채 무릎을 꿇는다. 꽂은 깃발은 화면에서 따로 그린다
    T=2.8; s.clip('avenge',T,24); h=lambda t:sm(0,.12,t)*(1-sm(.12,.4,t)); g=lambda t:sm(.3,.66,t); k_=lambda t:sm(.75,1.25,t); e=lambda t:sm(1.9,2.7,t); s.mv('banner',lambda t:(0,0,0),scale=lambda t:1-.99*sm(.4,.5,t)); flag(T,6,2); s.stand((lambda t:-5*g(t),lambda t:5*g(t)),lambda t:.3+2*g(t)+3.6*k_(t),4); B_=lambda t:(16*h(t)-10*g(t)-6*k_(t)-10*e(t),0,0); C_=lambda t:(-6*g(t)-6*k_(t)-10*e(t),0,0); s.mv('body',B_,lambda t:(0,-5.4*k_(t),0)); s.mv('chest',C_); s.mv('head',lambda t:(14*h(t)+10*g(t)-24*k_(t)-10*e(t),0,0)); s.mv('warhorn',scale=lambda t:1-.99*sm(.2,.35,t))
    s.reach('right',K((0,9,12.6,-5),(.4,6,32,-6),(.66,1.6,24,-13),(1.2,1.6,24,-13),(2.8,1.6,20,-13)),(1,-.5,.4),None,B_,C_); s.reach('left',K((0,-9,13,-2),(.45,-4,24,-8),(.66,-1.4,18,-13),(2.8,-1.4,15,-13)),(-1,-.5,.4),None,B_,C_); s.sway('sk',T,2,2,push=.8); s.sway('cp',T,4,2,push=0,drag=lambda t:8*g(t))
    s.save()
if __name__=='__main__': commander()
