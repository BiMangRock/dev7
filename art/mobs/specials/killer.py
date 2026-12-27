from zkit import *
def killer():
    s=Z('killer'); BU=ramp('2e2216 57432a 846640 aa8a58 c9ab76 e2cb9a'); AP=ramp('4a382f 77644f a08c70 c3b08e dccfae efe6cc'); BL=ramp('3d060d 6b0c18 98162a c22838'); EY=ramp('7d101b e8384f ff5a4a ffd0b0'); LE=ramp('140d0c 2a1a16 43291f 5f3e2b 7d563a a07650'); ST=ramp('1c1e27 363a48 565e70 7f8a9c b0bac8 e4ebf2')
    s.legs2(2.9,11.6,6.4); s.trunk(waist=11.5,chest=17,neck=24.4,shoulder=(7.6,21.6),elbow=6.4,wrist=5.2,lean=-6,hunch=-13,head=17)
    pants=cloth(LE,2,.7,seed=2); boot=hide(LE,1.7,1,.6)
    for n,x in(('right',2.9),('left',-2.9)):
        s.oct(n+'_leg',x,5.8,0,5,6.6,5,pants,sh_='th'); s.B(n+'_shin',x-2,1.6,-2,4,5.4,4,pants,0,'sn'); s.B(n+'_shin',x-2,1.4,-2,4,3,4,boot,.45,'bt'); s.B(n+'_shin',x-1.5,5,-2.8,3,2,1,metal(ST,2.4),0,'kn'); s.B(n+'_foot',x-2,0,-4.2,4,2,6.4,boot,.3,'ft'); s.B(n+'_foot',x-1.5,.2,-5,3,1.4,1,metal(ST,2.8),.2,'cap')
    lt=cloth(LE,3,.6,seed=5); sk=hide(SKN,2.9,1.3)
    # 배와 가슴: 멜빵 사이로 불룩한 배. 가슴팍은 앞으로 굽었다
    s.G('belly','body',(0,14,0)); s.lump('belly',0,10.6,-1.4,11.6,9,10,sk,2); s.oct('body',0,10.4,0,10,8,7,lt,1)
    s.lump('chest',0,16.4,.2,13,8,8,lt,1.6); s.lump('chest',0,20,2,10,5.4,6,hide(LE,2.2,1),1.4)
    # 앞치마: 가슴받이, 배, 아래 자락. 핏자국은 자락끼리 이어진다
    def stain(x,y): a=.62*vn(x*.42+3.1,y*.36+1.7)+.38*vn(x*.9+7,y*.8+2); return BL[3] if a>.72 else BL[2] if a>.61 else BL[1] if a>.57 else None
    ap=lambda x,y,z,nx,ny,nz,i,j: (stain(x,y) if nz<0 else None) or sh(AP,3+.8*(vn(x*.5,y*.4)-.5)*2+(nz<0)*.4-1.2*(abs(x)>4.4)*(nz<0),i,j)
    s.B('chest',-3.5,17.6,-4.9,7,5,1,ap,.05); s.B('belly',-4.5,11.4,-7.1,9,7.4,1,ap,.05)
    for q in(-1,1): s.G(f'st{q}','chest',(q*3,22,-4.4),(-14,0,q*-6)); s.B(f'st{q}',q*3-.7,21.6,-4.6,1.4,3.6,1,hide(LE,3.6),0,'sr')
    mk=lambda ox:(lambda X,Y,out: stain(X+ox,11.6-Y) if out else None)
    for i,(x,w) in enumerate(((3.7,4),(0,5),(-3.7,4))): s.rings.setdefault('ap',[]).append((s.strip(f'ap{i}','body',(x,11.8,-5.8+abs(x)*.22),-x*5,6,(w,w+.6),[(3.4,0),(3.2,-3),(2.8,-3)],AP,3.4,1,rag=3,mark=mk(-x),seed=i*4+1),rad(-x*5)))
    for i,(x,z,a) in enumerate(((5,1,-95),(3,4,-150),(-3,4,150),(-5,1,95))): s.rings.setdefault('bk',[]).append((s.strip(f'bk{i}','body',(x,11.6,z),a,7,(5,5.6),[(3.6,0),(3.6,-3)],LE,2.4,1,rag=3,seed=i*3+2),rad(a)))
    s.oct('body',0,10.4,-.6,11.6,2,9.6,hide(LE,1.6),1.6,.12); s.B('body',-1.6,10,-6.6,3.2,2.8,1,metal(GOLD,1.6),.1)
    # 자루 가면: 천이 늘어지고, 꿰맨 입이 벌어진다
    bu=lambda b,seed=0:(lambda x,y,z,nx,ny,nz,i,j: sh(BU,b+.9*sn((x if nz else z)*.8+seed+y*.2)*.7+(.5 if (int(x+40)+int(y))%2 else -.2)+ny*.6-(ny<0),i,j))
    def fc(x,y,z,nx,ny,nz,i,j):
        X,Y=x,y-24
        if nz<0:
            if .5<X<3.5 and 3.4<Y<6.2: return lit(EY[3] if X<2.5 else EY[2]) if X>1.5 and 4.4<Y<5.2 else lit(EY[0]) if X>1.5 and Y<4.4 else BONE[0]   # 빛나는 눈구멍
            if -3.5<X<-.5 and 3.4<Y<6.2: return BONE[0] if (int(X+20.5)+int(Y+20))%2==0 else BU[1]          # 꿰맨 눈
            if X<-.6 and Y>=6 and int(X*.7-Y+30)%4==0: return BU[1]
        return bu(3)(x,y,z,nx,ny,nz,i,j)
    s.lump('head',0,26,0,9.4,7.6,9.4,fc,1.2,.05); s.B('head',-3.5,25.2,-3,7,1.4,6,flat(BONE[0]))
    s.G('jaw','head',(0,27,1),(5,0,0)); s.oct('jaw',0,23.6,-.4,8.6,3,8.6,lambda x,y,z,nx,ny,nz,i,j: BONE[3] if nz<0 and y>25.6 and int(x+20)%2==0 and abs(x)<3 else bu(2.4,2)(x,y,z,nx,ny,nz,i,j),1)
    for x in(-2,0,2): s.B('head',x-.5,24.8,-5.1,1,2.4,.8,flat(BONE[3]) if x else flat(BONE[2]),-.2,'sti')
    s.oct('head',0,23,0,8,1.4,8,lambda x,y,z,nx,ny,nz,i,j: sh(WOOD,2+int(x+z+40)%2,i,j),1,.15)
    s.G('knot','head',(0,33.4,0),(-12,0,10)); s.B('knot',-1.5,33,-1.5,3,2,3,lambda x,y,z,nx,ny,nz,i,j: sh(WOOD,2+int(y*2)%2,i,j),.1)
    for i in range(5): s.strip(f'kt{i}','knot',(0,34.6,0),i*72+20,-38-10*(i%2),(2,3),[(2.4,0),(2,-22)],BU,3.4,0,rag=1,seed=i,up=True,share='kt')
    s.strip('rp','head',(3,23.4,-4),-20,8,(1,1),[(2.6,0),(2.4,0)],WOOD,3,1,seed=3)
    # 팔: 오른팔이 훨씬 굵다
    for n,x,a,b in(('right',7.6,6,5),('left',-7.6,4.6,4)):
        q=1 if x>0 else -1; s.lump(n+'_arm',x,18.6-.3*a,0,a,6,a,sk,1); s.oct(n+'_arm',x,14.6,0,a-1,5,a-1,sk,1); s.oct(n+'_fore',x,9.6,0,b,6,b,hide(LE,2.5,1,.7),1,.1); s.B(n+'_fore',x-b/2,13.4,-b/2,b,1.4,b,hide(LE,3.6),.4); s.hand(n,hide(LE,3,1),b-1,70)
    # 오른 어깨: 겹쳐 댄 가죽에 도살장 갈고리가 꽂혔다
    for i,(y,w) in enumerate(((20.8,8),(18.6,7.4))): s.G(f'pad{i}','right_arm',(7.6,22,0),(0,0,-10+i*7)); s.lump(f'pad{i}',8,y,0,w,3,w,hide(LE,3-i*.5,1),1)
    for i,(z,h) in enumerate(((-2.2,3),(0,4),(2.2,3))): s.G(f'sp{i}','pad0',(8.4+.3*i,23.4,z),(z*-9,0,-24)); s.B(f'sp{i}',7.9+.3*i,23,z-.5,1,h,1,metal(ST,3.4),0,'spk'); s.B(f'sp{i}',8.4+.3*i,23+h-1,z-.5,2,1,1,metal(ST,4),-.05,'spt')
    # 식칼: 이 빠진 넓은 날
    s.G('cleaver','right_hand',(7.6,8.4,0),(-8,0,0)); s.B('cleaver',6.9,7.4,-3.4,1.4,1.6,8,lambda x,y,z,nx,ny,nz,i,j: sh(WOOD,2+(int(z+20)%3==0)*-1.2+ny*.5,i,j),.1); s.B('cleaver',6.6,7,4.2,2,2.4,1.4,metal(GOLD,1.8))
    def bl(x,y,z,nx,ny,nz,i,j):
        e=y-2.4; k=-3.4-z
        if nx:
            if 9.2<k<11 and 6.2<e<8: return None
            if e<1+(1 if int(k*1.3)%5==0 else 0)*.0: return ST[5]
            if e<2.6+1.8*vn(k*.5,2): return BL[3] if vn(k*.8,e)>.5 else BL[2]
            if e<3.2: return ST[4]
        return sh(ST,2.8+ny+.8*sn(k*.7+e*.4)+(e>8.4)*1.2,i,j)
    s.B('cleaver',7.1,2.4,-13.4,1,9,10,bl); s.B('cleaver',7.1,3.4,-15.4,1,8,2,bl,-.01); s.B('cleaver',7.1,2.4,-16.4,1,2.4,3,bl,-.02); s.B('cleaver',7.1,8.4,-17.2,1,3,3,bl,-.03); s.B('cleaver',6.8,5.4,-4.4,1.6,5,1.4,metal(GOLD,1.4)); s.B('cleaver',7,11,-12,1.2,1,8,metal(ST,1.8),.1)
    # 왼손의 쇠사슬과 갈고리
    par='left_hand'; y=7.2
    for i in range(5): n=f'ch{i}'; s.G(n,par,(-7.6,y,0)); s.B(n,-7.6-(1 if i%2 else .5),y-2,-(.5 if i%2 else 1),2 if i%2 else 1,2.2,1 if i%2 else 2,lambda x,y_,z,nx,ny,nz,i_,j_: (None if i_==0 and j_==1 else sh(ST,2.6+(j_%2),i_,j_)),0,f'lk{i%2}'); par=n; y-=1.7
    s.G('hook',par,(-7.6,y+.4,0),(0,0,0)); h=metal(ST,3.2)
    s.B('hook',-8.2,y-2.6,-.6,1.2,3,1.2,h); s.B('hook',-8.2,y-4,-2.8,1.2,1.6,3.4,h); s.B('hook',-8.2,y-3.2,-3.8,1.2,2.4,1.2,h); s.B('hook',-8,y-1.2,-3.6,.9,1.4,.9,flat(BL[3]))
    # 허리에 매단 칼과 고기 갈고리
    for i,(x,z,l) in enumerate(((-6,-2.4,5),(-6.3,0,6),(-6,2.4,4.4))): n=f'kn{i}'; s.G(n,'body',(x,11.4,z),(0,0,8)); s.B(n,x-.5,8.8,z-.6,1,2.6,1.2,hide(WOOD,2.6),0,'kh'); s.B(n,x-.4,8.8-l,z-1,.8,l,2,lambda x,y,z,nx,ny,nz,i,j: sh(ST,3.4+(i==0)*1.2,i,j),0)
    # ==== 동작
    A=dict(right=(10,0,14),left=(8,0,-13))
    def common(T,k,ex=0):
        for i,q in enumerate((.3,1.4,2.2)): s.mv(f'kn{i}',lambda t,q=q:(ex*.8+6*wob(k,T,t,-q),0,4+4*wob(k,T,t,q)))
        s.mv('rp_0',lambda t:(8*wob(k,T,t),0,8*wob(1,T,t))); s.mv('rp_1',lambda t:(10*wob(k,T,t,-1),0,6*wob(1,T,t,-1)))
    def chain(T,k,a,b=0):
        for i in range(5): s.mv(f'ch{i}',lambda t,i=i:(a*(.4+.2*i)*wob(k,T,t,-i*.55)+(b if i==0 else 0),0,a*.3*wob(k,T,t,1-i*.5)))
        s.mv('hook',lambda t:(a*1.1*wob(k,T,t,-3),30*wob(1,T,t),0))
    T=3.2; s.clip('idle',T); br=lambda t:wob(1,T,t)
    s.stand((2,-2),lambda t:.6-.35*br(t),3); s.mv('body',lambda t:(1.5*br(t),2*wob(1,T,t,.7),1.5*wob(1,T,t,1))); s.mv('belly',scale=lambda t:(1+.02*br(t),1+.015*br(t),1+.05*br(t))); s.mv('chest',lambda t:(2.4*br(t),0,0)); s.mv('head',ez((0,0,0,0),(.7,2,8,9),(1.7,0,8,11),(1.95,3,-10,-7),(2.7,2,-10,-6),(3.2,0,0,0)))
    s.mv('jaw',lambda t:(3+3*wob(1,T,t,-.5),0,0)); s.mv('right_arm',lambda t:(6+2*br(t),0,12+2*br(t))); s.mv('right_fore',lambda t:(40+3*wob(1,T,t,-.6),0,-4)); s.mv('right_hand',lambda t:(-26+4*wob(1,T,t,-1),0,0)); s.mv('left_arm',lambda t:(4-3*br(t),0,-14-2*br(t))); s.mv('left_fore',lambda t:(22,0,6)); chain(T,1,9); common(T,1); s.sway('ap',T,2.5,1,push=.5); s.sway('bk',T,2.5,1,push=.5)
    # 걷기: 왼발을 끌며 묵직하게. 발을 디딜 때마다 배와 어깨가 늦게 출렁인다
    T=1.3; s.clip('walk',T,24); hit=lambda t,o:math.exp(-((t/T-o)%1)*7)*sm(0,.06,(t/T-o)%1); jol=lambda t:hit(t,0)+.6*hit(t,.5)
    s.walklegs(T,15,4,.6,lambda t:.7+1.5*hit(t,0)+.7*hit(t,.5)-.4*wob(2,T,t,-1),.9,2,lifts=(4.6,1.6))
    s.mv('root',lambda t:(0,0,3.4*wob(1,T,t,.4)),lambda t:(-.9*wob(1,T,t,.4),0,0)); s.mv('body',lambda t:(-5-3*jol(t),-9*wob(1,T,t,1.5),-3*wob(1,T,t,.4)),lambda t:(0,-1.5*hit(t,0)-.7*hit(t,.5),0)); s.mv('belly',scale=lambda t:(1+.05*jol(t-.08),1-.07*jol(t-.08),1+.06*jol(t-.08)),pos=lambda t:(0,-.7*jol(t-.1),0)); s.mv('chest',lambda t:(-3-4*jol(t-.06),-10*wob(1,T,t,1.2),-3*wob(1,T,t))); s.mv('head',lambda t:(4+6*jol(t-.14),14*wob(1,T,t,1.3),8*wob(1,T,t,-.4))); s.mv('jaw',lambda t:(4+9*jol(t-.12),0,0)); s.mv('knot',lambda t:(-12*jol(t-.16),0,8*wob(1,T,t,-1)))
    s.mv('right_arm',lambda t:(-2-20*wob(1,T,t,1.5),0,14+4*jol(t-.1))); s.mv('right_fore',lambda t:(42-10*wob(1,T,t,.9),0,-4)); s.mv('right_hand',lambda t:(-24+8*wob(1,T,t,.4),0,0)); s.mv('left_arm',lambda t:(2+24*wob(1,T,t,1.5),0,-15-5*jol(t-.1))); s.mv('left_fore',lambda t:(24+12*wob(1,T,t,.8),0,5)); chain(T,1,26,-8); common(T,2,-6); s.sway('ap',T,4,2,drag=8); s.sway('bk',T,4,2,drag=12)
    # 내려찍기: .8초에 정점, .95초에 바닥
    T=1.9; s.clip('slash',T,28); K=lambda *k:ez(*k)
    s.stand((K((0,2),(.5,-4),(.8,-5),(.93,7),(1.4,7),(1.9,2)) and (lambda t,f=K((0,2),(.5,-4),(.8,-5),(.93,7),(1.4,7),(1.9,2)):f(t)[0]),(lambda t,f=K((0,-2),(.5,2),(.8,3),(.93,-6),(1.4,-6),(1.9,-2)):f(t)[0])),lambda t,f=K((0,.6),(.5,1.2),(.78,.3),(.95,3.2),(1.05,2.6),(1.4,2.6),(1.9,.6)):f(t)[0],3)
    s.mv('root',pos=K((0,0,0,0),(.5,0,0,2),(.8,0,.5,2.5),(.93,0,0,-5),(1.4,0,0,-5),(1.9,0,0,0))); s.mv('body',K((0,0,0,0),(.5,14,-16,0),(.8,19,-20,0),(.95,-30,12,0),(1.1,-24,11,0),(1.4,-25,10,0),(1.9,0,0,0)),K((0,0,0,0),(.8,0,0,0),(.95,0,-3,0),(1.4,0,-2.6,0),(1.9,0,0,0)))
    s.mv('chest',K((0,0,0,0),(.55,12,-10,0),(.82,16,-12,0),(.97,-16,12,0),(1.12,-10,10,0),(1.4,-11,8,0),(1.9,0,0,0))); s.mv('head',K((0,0,0,0),(.5,-12,20,0),(.8,-16,24,0),(1,26,-16,0),(1.4,20,-14,6),(1.9,0,0,0))); s.mv('jaw',K((0,3,0,0),(.5,6,0,0),(.8,16,0,0),(.95,2,0,0),(1.3,12,0,0),(1.9,3,0,0)))
    s.mv('belly',scale=K((0,1,1,1),(.8,.96,1.06,.98),(1,1.09,.88,1.1),(1.14,.97,1.05,.98),(1.3,1.02,.98,1.02),(1.5,1,1,1)))
    s.mv('right_arm',K((0,6,0,12),(.5,150,0,10),(.8,172,0,6),(.94,52,-14,0),(1.1,44,-14,0),(1.4,42,-12,0),(1.9,6,0,12))); s.mv('right_fore',K((0,40,0,-4),(.5,60,0,0),(.8,78,0,0),(.93,12,0,0),(1.4,14,0,0),(1.9,40,0,-4))); s.mv('right_hand',K((0,-26,0,0),(.5,0,0,0),(.8,16,0,0),(.94,-28,0,0),(1.4,-26,0,0),(1.9,-26,0,0)))
    s.mv('left_arm',K((0,4,0,-14),(.5,60,10,-20),(.8,66,10,-24),(.95,-44,0,-26),(1.4,-36,0,-24),(1.9,4,0,-14))); s.mv('left_fore',K((0,22,0,6),(.8,30,0,6),(1,40,0,6),(1.9,22,0,6)))
    ch=K((0,0),(.5,-24),(.8,-30),(1,60),(1.2,30),(1.4,40),(1.7,-8),(1.9,0))
    for i in range(5): s.mv(f'ch{i}',lambda t,i=i:(ch(t-.05*i)[0]*.45,0,0))
    dr=K((0,0),(.5,-6),(.8,-8),(.98,34),(1.15,8),(1.4,10),(1.9,0)); s.sway('ap',T,2,2,drag=lambda t:-dr(t)[0]*.4,lift=lambda t:abs(dr(t)[0])*.5); s.sway('bk',T,2,2,drag=lambda t:dr(t)[0],lift=lambda t:abs(dr(t)[0])*.3); common(T,2)
    # 제물 부르기: 갈고리를 머리 위로 돌리다 땅에 박고(.95) 잡아당긴다
    T=2.4; s.clip('offering',T,24); sp=lambda t:K((0,0),(.35,.3),(.95,2.25),(2.4,2.25))(t)[0]
    s.stand((lambda t,f=K((0,2),(.8,-3),(1,6),(1.35,6),(1.7,1),(2.4,2)):f(t)[0],lambda t,f=K((0,-2),(.8,1),(1,-5),(1.35,-5),(1.7,-6),(2.4,-2)):f(t)[0]),lambda t,f=K((0,.6),(.8,.6),(1,2.4),(1.35,2.4),(1.65,3),(2.4,.6)):f(t)[0],3)
    s.mv('body',K((0,0,0,0),(.6,10,14,0),(.9,14,18,0),(1.05,-20,-14,0),(1.35,-20,-12,0),(1.65,14,16,0),(1.95,8,10,0),(2.4,0,0,0))); s.mv('chest',K((0,0,0,0),(.9,8,10,0),(1.05,-10,-10,0),(1.35,-10,-8,0),(1.65,10,12,0),(2.4,0,0,0))); s.mv('head',K((0,0,0,0),(.7,-10,-14,0),(1.05,14,14,0),(1.35,10,14,0),(1.65,-14,-18,0),(2.4,0,0,0))); s.mv('jaw',K((0,3,0,0),(.9,14,0,0),(1.3,3,0,0),(1.7,18,0,0),(2.4,3,0,0)))
    s.mv('left_arm',K((0,4,0,-14),(.4,150,0,-22),(.88,160,0,-18),(1.02,62,0,-6),(1.35,60,0,-6),(1.65,20,0,-34),(1.95,26,0,-28),(2.4,4,0,-14))); s.mv('left_fore',K((0,22,0,6),(.4,30,0,0),(.88,36,0,0),(1.02,6,0,0),(1.35,8,0,0),(1.65,80,0,0),(2.4,22,0,6))); s.mv('left_hand',lambda t,f=K((0,0),(.4,1),(.9,1),(1,0),(2.4,0)):(0,f(t)[0]*0,0))
    w=K((0,0),(.35,1),(.88,1),(1.02,0),(2.4,0)); st=K((0,1),(.9,1),(1.02,2.6),(1.35,2.6),(1.65,1.3),(2,1),(2.4,1))
    for i in range(5): s.mv(f'ch{i}',lambda t,i=i:((w(t)[0]*(70 if i==0 else 12)*cs(TAU*sp(t)-i*.35)),0,w(t)[0]*(70 if i==0 else 12)*sn(TAU*sp(t)-i*.35)),scale=(lambda t:(1,st(t)[0],1)) if i==0 else None)
    s.mv('hook',lambda t:(0,0,0)); s.mv('right_arm',K((0,6,0,12),(.9,-14,0,20),(1.05,20,0,24),(1.65,-20,0,20),(2.4,6,0,12))); s.mv('right_fore',lambda t:(40,0,-4)); s.mv('right_hand',lambda t:(-26,0,0)); s.mv('belly',scale=K((0,1,1,1),(1.35,1,1,1),(1.65,1.05,.94,1.06),(2,1,1,1))); s.sway('ap',T,3,2,push=.6); s.sway('bk',T,3,2,push=.6); common(T,2)
    # ---- 궁극기 피의 축제: 웅크렸다가 일어서며 포효하고, 갈고리를 머리 위로 크게 돌린다(1.5초에 시작)
    T=3.4; s.clip('feast',T,26); up=lambda t:sm(.55,1.35,t)*(1-sm(2.7,3.35,t)); lo=lambda t:sm(0,.4,t)*(1-sm(.5,.95,t)); shk=lambda t:up(t)*sm(1.2,1.5,t)*(1-sm(2.4,2.8,t))
    s.stand((lambda t:2-5*up(t),lambda t:-2+4*up(t)),lambda t:.6+3*lo(t)+.5*up(t),7); s.mv('body',lambda t:(-26*lo(t)+13*up(t)+1.6*shk(t)*wob(22,T,t),4*wob(2,T,t)*up(t),0)); s.mv('chest',lambda t:(-14*lo(t)+12*up(t),0,2*shk(t)*wob(19,T,t))); s.mv('head',lambda t:(-10*lo(t)+24*up(t),0,5*shk(t)*wob(17,T,t))); s.mv('jaw',lambda t:(3+30*up(t)*sm(1.1,1.4,t),0,0)); s.mv('belly',scale=lambda t:(1-.05*lo(t)+.12*shk(t)*(.6+.4*wob(8,T,t)),1+.04*lo(t),1+.12*shk(t)))
    s.mv('right_arm',lambda t:(6+44*lo(t)+134*up(t),-20*lo(t),12+30*up(t))); s.mv('right_fore',lambda t:(40+40*lo(t)-26*up(t),0,-4)); s.mv('right_hand',lambda t:(-26+20*up(t),0,0)); s.mv('left_arm',lambda t:(4+50*lo(t)+146*up(t),20*lo(t),-14-20*up(t))); s.mv('left_fore',lambda t:(22+60*lo(t),0,6))
    sp=lambda t:4.4*sm(.4,3,t); wh=lambda t:sm(.6,1.1,t)*(1-sm(2.6,3.1,t))
    for i in range(5): s.mv(f'ch{i}',lambda t,i=i:(wh(t)*(82 if i==0 else 9)*cs(TAU*sp(t)-i*.35),0,wh(t)*(82 if i==0 else 9)*sn(TAU*sp(t)-i*.35)),scale=(lambda t:(1,1+1.5*wh(t),1)) if i==0 else None)
    s.sway('ap',T,5,4,push=.4,lift=lambda t:14*up(t)); s.sway('bk',T,5,4,push=.4,lift=lambda t:14*up(t)); common(T,4)
    # ---- 제물 부르기: 왼손을 땅으로 뻗어 움켜쥐고 떨다가(1.0초) 홱 끌어 올린다. 제물이 땅에서 튀어나온다
    T=1.7; s.clip('call',T,26); g=lambda t:sm(0,.35,t)*(1-sm(.94,1.08,t)); r=lambda t:sm(.94,1.1,t)*(1-sm(1.3,1.68,t)); q=lambda t:g(t)*sm(.35,.6,t)*wob(20,T,t)
    s.stand((lambda t:2+2*g(t),lambda t:-2-3*g(t)),lambda t:.6+2.4*g(t),5); s.mv('body',lambda t:(-20*g(t)+12*r(t),-10*g(t)+12*r(t),0)); s.mv('chest',lambda t:(-10*g(t)+10*r(t)+1.4*q(t),-8*g(t)+8*r(t),0)); s.mv('head',lambda t:(14*g(t)+10*r(t),10*g(t),3*q(t))); s.mv('jaw',lambda t:(3+8*g(t)+26*r(t),0,0)); s.mv('belly',scale=lambda t:(1+.05*r(t),1-.05*r(t),1+.06*r(t)))
    s.mv('left_arm',lambda t:(4+62*g(t)+138*r(t)+3*q(t),0,-14-6*r(t))); s.mv('left_fore',lambda t:(22-12*g(t)+34*r(t)+4*q(t),0,6)); s.mv('right_arm',lambda t:(6-34*g(t)+20*r(t),0,12+20*g(t)+14*r(t))); s.mv('right_fore',lambda t:(40,0,-4)); s.mv('right_hand',lambda t:(-26,0,0)); chain(T,2,14); s.sway('ap',T,3,2,push=.5,drag=lambda t:16*r(t)); s.sway('bk',T,3,2,push=.5,drag=lambda t:16*r(t)); common(T,2)
    # ---- 피 냄새: 코를 들고 킁킁거리다가 상대 쪽으로 홱 돌아본다(.95초)
    T=1.5; s.clip('scent',T,26); u=lambda t:sm(.05,.25,t)*(1-sm(.85,.97,t)); f=lambda t:sm(.9,1.02,t)*(1-sm(1.3,1.5,t)); s.stand((2,-2),lambda t:.6+2.4*f(t),4); s.mv('body',lambda t:(6*u(t)-20*f(t),0,0)); s.mv('chest',lambda t:(6*u(t)+3*u(t)*wob(6,T,t)-8*f(t),0,0)); s.mv('head',lambda t:(18*u(t)+6*u(t)*wob(6,T,t,.6)+22*f(t),30*u(t)*wob(1,.9,t),10*u(t)*wob(1,.9,t,1))); s.mv('jaw',lambda t:(3+5*u(t)*wob(6,T,t)+28*f(t),0,0)); s.mv('right_arm',lambda t:(6-50*f(t),0,12+20*f(t))); s.mv('right_fore',lambda t:(40+20*f(t),0,-4)); s.mv('right_hand',lambda t:(-26,0,0)); s.mv('left_arm',lambda t:(4+30*u(t)+50*f(t),0,-14-10*f(t))); s.mv('left_fore',lambda t:(22+50*u(t),0,6)); chain(T,2,14); s.sway('ap',T,3,2,push=.5,drag=lambda t:14*f(t)); s.sway('bk',T,3,2,push=.5,drag=lambda t:14*f(t)); common(T,2)
    # ---- 사냥 달리기: 몸을 숙이고 성큼성큼 쫓는다. 식칼은 뒤로 치켜든다
    T=.8; s.clip('hunt',T,30); s.walklegs(T,22,6,.44,lambda t:1.2-1.2*wob(2,T,t,-1),.8,3); s.mv('root',lambda t:(0,0,3*wob(1,T,t,.4))); s.mv('body',lambda t:(-24,-9*wob(1,T,t,1.5),0),lambda t:(0,-1+1.1*wob(2,T,t,-1),0)); s.mv('belly',scale=lambda t:(1+.04*wob(2,T,t),1-.07*wob(2,T,t),1+.05*wob(2,T,t))); s.mv('chest',lambda t:(-8+4*wob(2,T,t),8*wob(1,T,t,1.2),0)); s.mv('head',lambda t:(30-4*wob(2,T,t,-.6),0,6*wob(1,T,t))); s.mv('jaw',lambda t:(18+6*wob(2,T,t),0,0))
    s.mv('right_arm',lambda t:(-46-10*wob(1,T,t,1.5),0,34)); s.mv('right_fore',lambda t:(66,0,-4)); s.mv('right_hand',lambda t:(10,0,0)); s.mv('left_arm',lambda t:(66+20*wob(1,T,t,1.5),0,-12)); s.mv('left_fore',lambda t:(26,0,4)); chain(T,1,34,-34); common(T,2,-14); s.sway('ap',T,6,2,drag=18); s.sway('bk',T,6,2,drag=26)
    s.save()
if __name__=='__main__': killer()
