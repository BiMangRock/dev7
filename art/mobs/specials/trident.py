from zkit import *
def fork(s,g,X,Y,Z_,L,rp,sp,tag,glowing=False,back=13,w=3.2,share='fk',plain=False):
    """앞(-Z)을 겨눈 삼지창. 손은 (X,Y,Z_), 끝까지 L. 미늘이 달린 세 갈래"""
    hd=glow(rp,2.4) if glowing else metal(rp,3.2); sh_=lambda k:share+k
    s.B(g,X-.6,Y-.6,Z_-L+9,1.2,1.2,L-9+back,lambda x,y,z,nx,ny,nz,i,j: sh(sp,2+(int(z+60)%5==0)*-1.3+ny*.5,i,j),0,sh_('s')); s.lump(g,X,Y-1.2,Z_-L+7.6,2.4,2.4,3,hd,.6,0,sh_('k'))
    s.B(g,X-w-.6,Y-.6,Z_-L+6.4,2*w+1.2,1.2,1.4,hd,0,sh_('c')); s.B(g,X-.6,Y-.6,Z_-L,1.2,1.2,7,hd,0,sh_('m')); plain or s.B(g,X-1.2,Y-.5,Z_-L+2,2.4,1,1.2,hd,0,sh_('b'))
    for q in(-1,1): s.G(f'{tag}{q}',g,(X+q*w,Y,Z_-L+6.6),(0,q*7,0)); s.B(f'{tag}{q}',X+q*w-.5,Y-.5,Z_-L+1.4,1,1,5.6,hd,0,sh_('p')); plain or s.B(f'{tag}{q}',X+q*(w+.5)-.5,Y-.4,Z_-L+2.8,1,.8,1.2,hd,-.05,sh_('q'))
def fan(s,n,parent,at,axis,cnt,spread,L,rp,start=0,w=2.4,tip=None):
    """부챗살 지느러미. axis x면 위로 선 볏, y면 옆으로 펼친 귀"""
    out=[]
    for i in range(cnt):
        a=start+(i-(cnt-1)/2)*spread; k=s.G(f'{n}{i}',parent,at,(a,0,0)); l=L[i] if isinstance(L,(list,tuple)) else L; x,y,z=at
        def fn(X,Y,Z__,nx,ny,nz,ii,j,l=l):
            t=(Y-y)/l; d=abs(Z__-z)
            if nx and d>w/2*(1.15-t*.75)+.2: return None
            return sh(rp,3.4-1.6*(d<.6)-1.2*t+(t>.85)*1.4,ii,j)
        s.B(k,x-.5 if False else x,y,z-w/2,0,l,w,fn); s.B(k,x-.4,y,z-.4,.8,l+.6,.8,lambda *q: sh(rp,2.8,q[6],q[7]),-.12); out.append(k)
    return out
def trident():
    s=Z('trident'); TE=ramp('0a2a34 124650 1e6a70 329494 5cc4b4 a8f0d8'); BE=ramp('3a5a50 6a8f7c 9cc0a0 cfe6c4'); CO=ramp('6b1d2a a83a3f e0604f f88a6c ffc09c'); KE=ramp('10260f 20421c 386a2a 58943c 86bc58'); EY=ramp('17606a 2ad0c0 7dfff0 f0ffff'); BR=ramp('241c10 4c3a1e 7a6030 a8894a d8bc78'); PE=ramp('8d8fae c8cfe0 f4f6ff ffffff')
    s.legs2(2.3,11.4,6); s.trunk(waist=11.6,chest=17,neck=24,shoulder=(6.2,22),elbow=6.2,wrist=5.2,lean=-10,hunch=-14,head=22)
    def scale(b=2.8,belly=True):
        def p(x,y,z,nx,ny,nz,i,j):
            if belly and nz<0 and abs(x)<2.4 and z<0: return sh(BE,1.8+(int(y)%2)*.8,i,j)
            u=int(math.floor((x if nz else z if nx else x+z)+40)); v=int(math.floor(y)); r=(u+(v//2%2)*2)%4
            return sh(TE,b+ny*.6+(1 if v%2==0 and r in(1,2) else -1 if v%2 and r==3 else 0)+.6*(vn(x*.4,y*.4,z*.4)-.5),i,j)
        return p
    sc=scale(); lg=scale(2.6,False)
    for n,x in(('right',2.3),('left',-2.3)):
        q=1 if x>0 else -1; s.lump(n+'_leg',x,5.4,0,4.6,6.8,4.8,lg,1,0,'th'); s.oct(n+'_shin',x,1.4,0,3.4,5.2,3.6,lg,.7,0,'sn')
        s.B(n+'_foot',x-1.8,0,-3,3.6,1.6,4.6,lg,0,'ft')
        for i in(-1,0,1): s.G(f'to{n}{i}',n+'_foot',(x+i*1.2,.6,-2.6),(0,-i*13,0)); s.B(f'to{n}{i}',x+i*1.3-.8,0,-6.4,1.6,1,4,lambda x_,y,z,nx,ny,nz,ii,j: sh(CO,2.8+ny*.6-(z>-3.4),ii,j),-.02*abs(i),'to')
        s.G('cf'+n,n+'_shin',(x,4.6,1.6),(-28,0,0)); s.strip('cg'+n,'cf'+n,(x,4.6,1.6),180,120,(1,1),[(3,0)],CO,3,1,share='cg')
    # 몸통: 비늘 등, 밝은 배, 갈빗대 아가미, 소라 어깨, 그물
    s.lump('body',0,10.6,0,8,8,6,sc,1.2); s.lump('chest',0,16.2,.3,10.4,8,7.4,sc,1.6)
    for q in(-1,1):
        for i in range(3): s.B('chest',q*4.9-.6,17.6+1.5*i,-2.6,1.2,.8,3.4,flat(CO[1]) if i%2 else flat(CO[2]),-.02,'gl')
    bk=fan(s,'df','chest',(0,22,3.4),'x',4,26,(3.6,4.6,4.4,3.4),CO,-66)
    # 머리: 물고기처럼 튀어나온 턱과 부챗살 볏, 귀 지느러미
    s.face('head',0,24,0,EY,True,7.6); s.lump('head',0,29,.4,8.8,4.4,9,sc,1.4,.05); s.B('head',-3.9,28.9,-4.8,7.8,1.2,1.4,metal(CO,2.6)); 
    for i,x in enumerate((-3,-1,1,3)): s.B('jaw',x-.4,25.6,-4.7,.8,1.8 if i in(0,3) else 1.2,.8,flat(BONE[4]),-.1,'fg')
    cr=fan(s,'cr','head',(0,31.4,.6),'x',7,23,(5,6.4,7.4,7.6,7,6,4.6),CO,-22,3)
    er=[]
    for q in(-1,1):
        s.G(f'er{q}','head',(q*4,28.6,1),(0,q*30,q*-70)); er.append(f'er{q}'); fan(s,f'ef{q}',f'er{q}',(q*4,28.6,1),'x',4,24,(4,5.4,5,3.6),CO,-34,2.2)
    # 등불: 이마에서 늘어진 초롱
    ch=[]; par='head'; y,z=33,-3.6
    for i,(l,a) in enumerate(((4,-28),(3,-44),(2.4,-52))): n=f'lu{i}'; s.G(n,par,(0,y,z),(-a*-1 if False else a*-1*-1,0,0)); s.B(n,-.4,y,z-.4,.8,l+.4,.8,lg,-.05); par=n; y+=l; ch.append(n)
    s.G('bulb',par,(0,y,z)); s.lump('bulb',0,y-.6,z,2.4,2.4,2.4,glow(ramp('1ea89c 48e8d0 b0fff0 f4ffff'),2),.6)
    # 팔: 팔뚝 지느러미, 물갈퀴 손
    for n,x in(('right',6.2),('left',-6.2)):
        q=1 if x>0 else -1; s.lump(n+'_arm',x,15.4,0,4.2,7.6,4.4,lg,1,0,'ua'); s.oct(n+'_fore',x,10.6,0,3.8,5.8,4,lg,.8,0,'fa'); s.oct(n+'_fore',x,11,0,4.4,1.2,4.6,metal(CO,2.4),.8,0,'br'); s.oct(n+'_fore',x,14,0,4.4,1.2,4.6,metal(CO,2.4),.8,0,'br'); s.hand(n,lambda *a: sh(CO,2.4+a[4]*.6,a[6],a[7]),3.2,40)
        s.G('ff'+n,n+'_fore',(x+q*1.6,12.6,.6),(0,q*24,q*-62)); fan(s,'fr'+n,'ff'+n,(x+q*1.6,12.6,.6),'x',3,22,(3.6,4.4,3.4),CO,-26,2.2)
    # 왼 어깨의 소라와 진주
    s.G('conch','left_arm',(-6.4,22,0),(0,0,16)); cn=lambda x,y,z,nx,ny,nz,i,j: sh(CO,3+ny*.6+(1 if int(math.hypot(y-22,z)*1.1)%2 else -1)*(abs(nx)>0)*.9,i,j); s.lump('conch',-7,19.6,0,5.6,5,6.6,cn,1.2); s.lump('conch',-9.6,20.4,0,2.4,3.4,4.4,cn,.8); s.B('conch',-11.4,21.2,-1,1.4,1.8,2,cn)
    for i,a in enumerate((-50,0,50)): s.G(f'cs{i}','conch',(-7,23.6,0),(a,0,14)); s.B(f'cs{i}',-7.5,24.4,-.5,1,3,1,metal(CO,3.6),0,'cs')
    s.G('pearl','chest',(0,20.6,-3.6)); s.lump('pearl',0,19.2,-4.4,3,3,2.4,lambda *a: sh(PE,1.6+a[4]+(a[5]<0)*.6,a[6],a[7]),.8); s.oct('chest',0,21.6,0,8.6,1.2,7.6,lambda x,y,z,nx,ny,nz,i,j: sh(BR,1.6+(int(x+z+40)%2)*1.4,i,j),1.4,.05)
    s.oct('body',0,11,0,8.6,1.8,6.6,lambda x,y,z,nx,ny,nz,i,j: sh(BR,1.6+(int(x+z+40)%2)*1.4,i,j),1.2,.1)
    s.G('shell','body',(0,12.4,-3.6),(8,0,0)); 
    for i in range(5): a=(i-2)*26; s.G(f'sh{i}','shell',(0,9.6,-3.9),(0,0,a)); s.B(f'sh{i}',-.7,9.6,-4.4-.1*(i%2),1.4,3.6,1,lambda x,y,z,nx,ny,nz,i_,j,i=i: sh(CO,3.4-(y<10.6)-(i%2)*.6,i_,j),0,'sl')
    # 해초 치마, 꼬리
    s.ring('kp','body',11.6,3.8,2.8,9,(2,3),[(3,0),(3,-4),(3,-5)],KE,10,skip=(),each=lambda i,a:dict(base=3.2 if i%2 else 2.3,rag=5,ws=(3,3) if i%2 else (2,3),seed=i*3.1,th=1 if i%2 else 0))
    par='body'; y,z=13,2.6; tl=[]
    for i,(l,w,h) in enumerate(((5,5,5),(5,4,4),(5,3,3),(4.4,2,2.2))):
        n=f'tl{i}'; s.G(n,par,(0,y,z),(-32 if i==0 else (10,14,12)[i-1],0,0)); (s.oct if i<3 else (lambda g,cx,y_,cz,w,h_,d,fn,cut=1: s.B(g,cx-w/2,y_,cz-d/2,w,h_,d,fn)))(n,0,y-h/2,z+l/2,w,h,l+1,lg,.8); 
        if i<3: s.G(f'td{i}',n,(0,y+h/2-.4,z+1),(24,0,0)); s.B(f'td{i}',0,y+h/2-.4,z+.6,0,3.4-.5*i,3.6,lambda x,y_,z_,nx,ny,nz,ii,j: None if j<(3-ii)//1 and ii<3 and j<2 else sh(CO,3-(ii%2)*1.2,ii,j))
        par=n; z+=l; tl.append(n)
    fl=[]
    for q in(-1,1):
        n=f'fk{q}'; s.G(n,par,(0,y,z-.6),(q*-34,0,0)); s.B(n,0,y-1.4,z-.6,0,3,7,lambda x,y_,z_,nx,ny,nz,ii,j,z0=z,y0=y: None if nx and abs(y_-y0)>.6+(z_-z0+.6)*.24+.4 else sh(CO,3.2-(int(abs(y_-y0)*2)%2)*1.1-(z_-z0)*.06,ii,j)); s.B(n,-.4,y-.4,z-.6,.8,.8,6,lambda *a:sh(CO,2.4,a[6],a[7])); fl.append(n)
    # 삼지창
    s.G('spear','right_hand',(6.2,9.4,-.4)); fork(s,'spear',6.2,9.4,-.4,20,ramp('0a3a40 1c6a6c 38a09a 78d8c8 c8fff0'),BR,'tp')
    # ==== 동작
    def fins(T,k=1,a=6,f=lambda t:0):
        for i,n in enumerate(cr): s.mv(n,lambda t,i=i:((i-3)*(3*f(t)+1.4*wob(k,T,t))-2*wob(k,T,t,-i*.4),0,3*wob(k,T,t,-i*.6)))
        for i,n in enumerate(bk): s.mv(n,lambda t,i=i:((i-1.5)*4*f(t)+3*wob(k,T,t,-i*.6),0,4*wob(k,T,t,-i*.6-1)))
        for e,q in zip(er,(-1,1)): s.mv(e,lambda t,q=q:(0,q*(12*wob(k,T,t,1)-20*f(t)),q*(-8*wob(k,T,t)-14*f(t))))
        for i,n in enumerate(ch): s.mv(n,lambda t,i=i:(a*.9*wob(k,T,t,-i*.7),0,a*.8*wob(1,T,t,-i*.7)))
    def tail(T,k=1,a=16,b=lambda t:0,v=5):
        for i,n in enumerate(tl): s.mv(n,lambda t,i=i:(b(t)*(1 if i==0 else -.35)+v*wob(k,T,t,-i*.8),a*(.6+.35*i)*wob(1,T,t,-i*.8),0))
        for q,n in zip((-1,1),fl): s.mv(n,lambda t,q=q:(q*6*wob(2,T,t),a*.9*wob(1,T,t,-3.6),0))
    K=ez; H=lambda *k:(lambda f:(lambda t:f(t)[0]))(ez(*k))
    T=2.8; br=lambda t:wob(1,T,t); s.clip('idle',T); s.stand((3,-3),lambda t:1.4-.4*br(t),6); s.mv('body',lambda t:(2*br(t),3*wob(1,T,t,.7),0)); s.mv('chest',lambda t:(3*wob(1,T,t,-.5),4*wob(1,T,t,.5),0)); s.mv('head',K((0,0,0,0),(.8,-3,12,-6),(1.1,2,12,-7),(1.6,-2,-12,8),(2.1,2,-13,7),(2.8,0,0,0))); s.mv('jaw',lambda t:(4+4*wob(2,T,t),0,0))
    ROLL=-26
    hold=lambda T,k,a:(lambda t:(9+.5*wob(k,T,t,1),28+a*wob(k,T,t),1.5+a*wob(k,T,t,.8))); s.reach('right',hold(T,1,.5),(1,-.2,.6),lambda t:(8+3*br(t),6,0),lambda t:(2*br(t),3*wob(1,T,t,.7),0),lambda t:(3*wob(1,T,t,-.5),4*wob(1,T,t,.5),0)); s.mv('spear',lambda t:(0,0,0)); s.mv('left_arm',lambda t:(30+4*wob(1,T,t,1),0,-20)); s.mv('left_fore',lambda t:(58+6*wob(1,T,t,.4),0,8)); s.mv('left_fing',lambda t:(-10+16*wob(1,T,t,.2),0,0)); fins(T); tail(T); s.sway('kp',T,3,1,push=.7)
    # 걷기: 몸을 낮추고 살금살금, 상체와 꼬리가 물속처럼 번갈아 굽이친다
    T=1; s.clip('walk',T,26); s.walklegs(T,19,3.6,.56,lambda t:1.7-.6*wob(2,T,t,-1),.9,4); s.mv('root',lambda t:(0,0,2*wob(1,T,t,.4))); s.mv('body',lambda t:(-10,-12*wob(1,T,t,1.5),-3*wob(1,T,t,.4)),lambda t:(0,-1.3+.5*wob(2,T,t,-1),0)); s.mv('chest',lambda t:(-5+2*wob(2,T,t),13*wob(1,T,t,1.1),4*wob(1,T,t))); s.mv('head',lambda t:(16-2*wob(2,T,t,-.5),-2*wob(1,T,t,1.2),-3*wob(1,T,t))); s.mv('jaw',lambda t:(6+4*wob(2,T,t),0,0))
    s.reach('right',hold(T,2,.6),(1,-.2,.6),lambda t:(6+4*wob(2,T,t),4,0),lambda t:(-10,-12*wob(1,T,t,1.5),-3*wob(1,T,t,.4)),lambda t:(-5+2*wob(2,T,t),13*wob(1,T,t,1.1),4*wob(1,T,t))); s.mv('left_arm',lambda t:(26+26*wob(1,T,t,1.5),0,-20)); s.mv('left_fore',lambda t:(56+14*wob(1,T,t,.8),0,8)); fins(T,2,8,lambda t:-.6); tail(T,1,24,lambda t:12); s.sway('kp',T,4,2,drag=10)
    # 던지기: 몸을 활처럼 젖혔다가 .8초에 놓는다. 창은 2초에 손으로 돌아온다
    T=2.3; s.clip('throw',T,28); s.stand((H((0,3),(.35,-4),(.72,-6),(.88,5),(1.3,5),(2.3,3)),H((0,-3),(.35,4),(.72,6),(.88,-6),(1.3,-6),(2.3,-3))),H((0,1.4),(.5,1.2),(.7,.8),(.9,3),(1.3,2.7),(2.3,1.4)),5)
    s.mv('root',pos=K((0,0,0,0),(.6,0,0,3),(.76,0,0,3),(.9,0,0,-4),(1.3,0,0,-4),(2.3,0,0,0))); s.mv('body',K((0,0,0,0),(.4,16,-22,0),(.72,22,-28,0),(.9,-22,22,0),(1.3,-18,18,0),(2.3,0,0,0))); s.mv('chest',K((0,0,0,0),(.4,14,-18,0),(.74,22,-24,0),(.92,-14,24,0),(1.3,-10,18,0),(2.3,0,0,0))); s.mv('head',K((0,0,0,0),(.4,-20,34,0),(.74,-30,44,0),(.92,18,-34,0),(1.3,14,-28,0),(2.3,0,0,0))); s.mv('jaw',K((0,4,0,0),(.7,8,0,0),(.86,30,0,0),(1.3,20,0,0),(2.3,4,0,0)))
    BD=K((0,0,0,0),(.4,16,-22,0),(.72,22,-28,0),(.9,-22,22,0),(1.3,-18,18,0),(2.3,0,0,0)); CD=K((0,0,0,0),(.4,14,-18,0),(.74,22,-24,0),(.92,-14,24,0),(1.3,-10,18,0),(2.3,0,0,0))
    s.reach('right',K((0,9,28,1.5),(.4,9,28,7),(.72,8.5,28.5,9.5),(.81,5.5,31,-4),(.9,1,20,-14),(1.25,-3,11,-9),(1.9,8,22,-4),(2.3,9,28,1.5)),(1,-.2,.6),K((0,8,6,0),(.4,4,4,0),(.72,2,0,0),(.82,0,0,0),(.92,-60,0,0),(1.3,-70,0,0),(1.95,20,6,0),(2.3,8,6,0)),BD,CD); s.mv('spear',scale=K((0,1,1,1),(.8,1,1,1),(.81,.02,.02,.02),(1.9,.02,.02,.02),(1.96,1,1,1),(2.3,1,1,1)))
    s.mv('left_arm',K((0,30,0,-20),(.35,84,-10,-20),(.72,96,-14,-16),(.9,-20,0,-40),(1.3,-14,0,-36),(2.3,30,0,-20))); s.mv('left_fore',K((0,58,0,8),(.72,10,0,0),(.9,50,0,0),(1.3,46,0,0),(2.3,58,0,8))); s.mv('left_fing',K((0,0,0,0),(.5,-40,0,0),(.8,-40,0,0),(1,20,0,0),(2.3,0,0,0))); fins(T,2,10,H((0,0),(.5,1),(.8,1.2),(1,-1),(1.4,-.4),(2.3,0))); tail(T,2,12,H((0,0),(.5,20),(.75,28),(.95,-26),(1.3,-16),(2.3,0))); s.sway('kp',T,3,2,drag=H((0,0),(.7,-10),(.95,30),(1.2,8),(2.3,0)))
    # ---- 궁극기 폭풍의 눈: 뛰어올라 몸을 활처럼 젖히고, .92초에 땅으로 내리꽂는다. 내려서서는 폭풍을 부리듯 손을 젓는다
    T=3.2; s.clip('eye',T,30); c=lambda t:sm(0,.26,t)*(1-sm(.28,.42,t)); air=lambda t:sm(.3,.72,t)*(1-sm(.9,1.24,t)); bend=lambda t:sm(.4,.78,t)*(1-sm(.84,.96,t)); hr=lambda t:sm(.86,.98,t)*(1-sm(1.35,1.7,t)); la=lambda t:sm(1.16,1.26,t)*(1-sm(1.4,1.75,t)); cd=lambda t:sm(1.6,1.9,t)*(1-sm(2.6,3.05,t))
    s.stand((lambda t:3-6*bend(t)+4*la(t),lambda t:-3-7*bend(t)-4*la(t)),lambda t:1.4+3.4*c(t)+3.6*la(t)-.6*air(t),6); s.mv('root',pos=lambda t:(0,19*air(t),-3*air(t))); B_=lambda t:(-16*c(t)+24*bend(t)-30*hr(t)-10*la(t)+6*cd(t),4*cd(t)*wob(3,T,t),0); C_=lambda t:(-8*c(t)+24*bend(t)-22*hr(t)+4*cd(t),0,0); s.mv('body',B_); s.mv('chest',C_); s.mv('head',lambda t:(12*c(t)-24*bend(t)+26*hr(t)-4*cd(t),0,0)); s.mv('jaw',lambda t:(4+26*hr(t)+14*cd(t),0,0))
    s.reach('right',K((0,9,28,1.5),(.3,9,24,3),(.76,4,35,9),(.86,3,36,-2),(.98,2,16,-12),(1.5,7,16,-6),(2.6,8,20,-4),(3.2,9,28,1.5)),(1,-.2,.6),K((0,8,6,0),(.4,20,4,0),(.78,-30,0,0),(.86,-50,0,0),(.96,-70,0,0),(1.6,-40,0,0),(2.8,0,4,0),(3.2,8,6,0)),B_,C_); s.mv('spear',scale=K((0,1,1,1),(.9,1,1,1),(.92,.02,.02,.02),(2.86,.02,.02,.02),(2.96,1,1,1),(3.2,1,1,1)))
    s.mv('left_arm',lambda t:(30+110*bend(t)+20*c(t)-40*hr(t)+110*cd(t),0,-20-10*hr(t)+30*cd(t)*cs(TAU*t/.8))); s.mv('left_fore',lambda t:(58-40*bend(t)-34*cd(t)+16*cd(t)*sn(TAU*t/.8),0,8)); s.mv('left_fing',lambda t:(-30*bend(t)-40*cd(t),0,0)); fins(T,3,10,lambda t:1.2*bend(t)-1*hr(t)+.8*cd(t)); tail(T,3,14,lambda t:30*bend(t)-24*hr(t)); s.sway('kp',T,4,3,drag=lambda t:-16*bend(t)+20*hr(t))
    s.save()
if __name__=='__main__': trident()
