from zkit import *
from trident import fork
def storm():
    s=Z('storm_trident'); N=ramp('0a0f26 141f48 223474 35509e 5478cc 8cb0f0'); YE=ramp('a8691a e89a12 ffc81e ffe75a fff6b0'); CD=ramp('262c42 3e4866 5c6a8c 8290b0 aebad0 dce4f0'); WD=ramp('1a1430 302858 4a3f80 6a5cb0')
    s.legs2(1.9,12,6.8); s.trunk(waist=12,chest=17.6,neck=24.6,shoulder=(5.8,22.4),elbow=6,wrist=5.2,lean=-2,hunch=-3,head=6)
    ar=metal(N,2.8); cl_=cloth(N,2.8,.8); gt=metal(YE,1.4); zz=lambda f=1: None
    for n,x in(('right',1.9),('left',-1.9)): s.oct(n+'_leg',x,6.2,0,4,6.4,4.2,cl_,.8,0,'th'); s.oct(n+'_shin',x,1.4,0,3.4,5.6,3.6,ar,.7,0,'sn'); s.B(n+'_shin',x-1.9,5.4,-2.2,3.8,1,4.2,gt,0,'kb'); s.B(n+'_foot',x-1.5,0,-3,3,1.8,4.8,ar,.05,'ft'); s.B(n+'_foot',x-.5,1.6,-3.4,1,1,4,glow(YE,1.6),-.1,'fz')
    bolt=["...yy","..yy.",".yyyy","...yy","..yy.",".yy..",".y..."]
    s.oct('body',0,11.4,0,7.6,7,5.2,cl_,1); s.lump('chest',0,16.8,0,9.8,7,6.6,pict(ar,bolt,dict(y=lit(YE[2])),0,23.6),1.2); s.oct('body',0,11,0,8.4,1.8,6,gt,1,.1); s.lump('body',0,10.4,-3.4,3,3,1.4,glow(YE,2),.8)
    s.oct('chest',0,22.6,0,8,1.8,6.4,metal(N,3.4,YE,None,22.6),1)
    # 얼굴과 투구: 번개 왕관이 눈썹 위로 솟는다
    s.face('head',0,24.6,0,YE,True,7.4,dark=.3); s.lump('head',0,30.2,.4,9.4,5,9.6,ar,1.4); s.B('head',-4.7,24.6,1,9.4,6,4,ar); s.oct('head',0,30.2,0,9.8,1.5,9.8,gt,1,.05)
    gl=lambda b=2:glow(YE,b); bo=[]
    for i,(x,z,k,a,p) in enumerate(((0,-4.6,1,0,8),(3.4,-3.4,.8,-18,4),(-3.4,-3.4,.8,18,4),(4.8,.6,.65,-30,-6),(-4.8,.6,.65,30,-6))):
        n=s.G(f'bolt{i}','head',(x,31.4,z),(p,0,a)); q=1 if x>=0 else -1; h=3 if k>.7 else 2.2; s.B(n,x-q*.4-1,31.4,z-.5,2,h,1,gl(1.6),0,f'ba{h}'); s.B(n,x+q*.5-1.2,31.4+h-.6,z-.5,2.4,1.4,1,gl(2),.02,'bb'); s.B(n,x+q*.8-.5,32+h,z-.5,1,h,1,gl(2.8),0,f'bc{h}'); bo.append(n)
    # 어깨 위 먹구름: 둥근 덩이가 저마다 부풀었다 줄어든다
    cf=lambda b:(lambda x,y,z,nx,ny,nz,i,j: sh(CD,b+ny*1.1+1.1*(vn(x*.5+3,y*.6,z*.5)-.5)*2-(ny<0)*.6,i,j)); pf=[]
    def puff(n,p,c,r,b,sh_): s.G(n,p,c); s.lump(n,c[0],c[1]-r*.8,c[2],2*r,1.6*r,2*r,cf(b),max(1,round(r*.4)),0,sh_); pf.append(n)
    sp=[]
    for q,n in((1,'right'),(-1,'left')):
        s.G('cloud_'+n,'chest',(q*7,23.6,0))
        for i,(x,y,z,r,b) in enumerate(((7,23.6,-.4,3.2,2.4),(9.6,22.8,1.4,2.3,2),(5.6,25.2,1.6,2.2,3.2))): puff(f'cl{n}{i}','cloud_'+n,(q*x,y,z),r,b,f'cp{i}')
        k=s.G('spark_'+n,'cloud_'+n,(q*8.6,21.4,-2),(0,0,q*8)); s.B(k,q*8.6-.5,18.6,-2.5,1,3,1,gl(2),0,'s1'); s.B(k,q*9.2-1,17.8,-2.5,2,1,1,gl(2.4),0,'s2'); s.B(k,q*9.6-.5,15,-2.5,1,3,1,gl(2.8),0,'s1'); sp.append(k)
    # 발밑의 번개 구름: 이걸 타고 떠다닌다
    s.G('ride','root',(0,-1.4,.6)); 
    for i in range(7): a=TAU*i/7; r=4.6 if i%2 else 5.4; puff(f'rd{i}','ride',(r*sn(a),-1.2+.5*(i%3),.6-r*cs(a)),(2.8,2.4,3)[i%3],(1.6,2.2,2.6)[i%3],f'rp{i%3}')
    puff('rdc','ride',(0,-.8,.6),3.6,2,None)
    zp=[]
    for i,(x,z,a) in enumerate(((4,-2.4,20),(-3.4,3,-20),(-4,-2.6,70))): k=s.G(f'rz{i}','ride',(x,-2.6,z),(0,a,0)); s.B(k,x-.5,-5.4,z-.5,1,3,1,gl(2),0,'s1'); s.B(k,x-.2,-5.8,z-.5,2,1,1,gl(2.4),0,'s2'); s.B(k,x+.8,-8.2,z-.5,1,3,1,gl(2.8),0,'s1'); zp.append(k)
    # 옷자락: 번개 무늬 밑단
    zig=lambda X,Y,o: None
    def ev(i,a): return dict(trim=YE,base=3 if i%2 else 2.5,seed=i*2.1,rag=2 if i%2 else 0)
    s.ring('rb','body',11.8,3.6,2.6,8,(3.6,5),[(4,0),(3,-3),(3,-4)],N,10,each=ev)
    s.rings['cp']=[(s.strip(f'cp{i}','chest',(x,22.8,3.2),180-x*4,10,(3.6,5),[(5,0),(5,-3),(4,-4),(4,-5)],WD,2.4,1,rag=5,seed=i*3+1,lining=N,mark=lambda X,Y,o,i=i: lit(YE[2]) if o and abs(X-(1.4 if (Y//3)%2 else -1.2)-(0))<.6+(Y%3==0)*1.4 and 2<Y<14 and i==1 else None),pi) for i,x in enumerate((3.4,0,-3.4))]
    # 팔
    for n,x in(('right',5.8),('left',-5.8)): s.lump(n+'_arm',x,16,0,4,7.2,4.4,cl_,1,0,'ua'); s.oct(n+'_fore',x,11,0,3.8,5.8,4,ar,.8,0,'fa'); s.oct(n+'_fore',x,14,0,4.6,1.2,4.8,gt,1,0,'fg'); s.oct(n+'_fore',x,11,0,4.6,1.2,4.8,gt,1,0,'fg'); s.hand(n,hide(SKN,2.8,1),3.2,50)
    # 등 뒤에서 도는 삼지창 다섯 자루
    DKB=ramp('141f48 223474 35509e 5478cc'); s.G('fan','chest',(0,22,7),(6,0,0)); fs=[]
    for i in range(5):
        a=(i-2)*36; g=s.G(f'fan{i}','fan',(0,22,7+.12*i),(0,0,a)); k=s.G(f'fd{i}',g,(0,34,7+.12*i),(90,0,0)); fork(s,k,0,34,7+.12*i,11,YE,DKB,f'f{i}_',True,4,2.4,'fn',True); fs.append((g,k,a))
    s.G('spear','right_hand',(5.8,9.6,-.4)); s.G('sp2','spear',(5.8,9.6,-.4)); fork(s,'sp2',5.8,9.6,-.4,19,YE,DKB,'tp',True,12)
    # 왼손의 번개 구슬
    s.G('orb','left_hand',(-5.8,5,-2)); s.lump('orb',-5.8,3.2,-2,3.6,3.6,3.6,gl(2.6),1); s.G('arcs','left_hand',(-5.8,5,-2))
    for i in range(4): a=TAU*i/4; k=s.G(f'ac{i}','arcs',(-5.8+3.2*cs(a),5,-2+3.2*sn(a)),(0,-deg(a),(-1)**i*24)); s.B(k,-5.8+3.2*cs(a)-.5,3.6,-2+3.2*sn(a)-.5,1,3,1,gl(2.4),-.05,'s1')
    # ==== 동작
    fl_=lambda t,T,p:(lambda q: 1 if q<.10 or .16<q<.22 else .02)((t/T+p)%1)
    def sky(T,k=1,amp=1,rate=1.2):
        for i,n in enumerate(pf): s.mv(n,pos=lambda t,i=i:(.4*wob(k,T,t,i*2),.6*wob(k,T,t,i*1.3),0),scale=lambda t,i=i:1+.1*amp*wob(k,T,t,i*1.9))
        for i,n in enumerate(sp+zp): s.mv(n,scale=lambda t,i=i:(1,fl_(t,T/max(1,round(T*rate)),i*.37),1))
        for i,n in enumerate(bo): s.mv(n,(lambda t,i=i:(0,0,2*wob(k,T,t,i))),scale=lambda t,i=i:(1,1+.14*amp*wob(3*k,T,t,i*2.1),1))
        s.mv('arcs',lambda t:(0,-360*2*k*t/T,0))
    K=ez; H=lambda *k:(lambda f:(lambda t:f(t)[0]))(ez(*k)); UP=5.4
    def ride(T,f,sw=1,tw=1): s.mv('ride',lambda t:(0,-360*tw*t/T,0),lambda t:(0,4.6+f(t)*.4,0))
    def hang(T,k=1,b=0,a=4):
        for q,n in((1,'right'),(-1,'left')): s.mv(n+'_leg',lambda t,q=q:(8*(q>0)+b+a*wob(k,T,t,q),0,q*2)); s.mv(n+'_shin',lambda t,q=q:(-14-(12 if q>0 else 0)+b*.6+a*wob(k,T,t,q-.8),0,0)); s.mv(n+'_foot',lambda t:(-16,0,0))
        s.thigh=None
    T=3.4; f=lambda t:1.1*wob(1,T,t); s.clip('idle',T); s.mv('root',pos=lambda t:(0,0,0)); s.mv('body',lambda t:(1.5*wob(1,T,t,1),2*wob(1,T,t,.4),1.6*wob(1,T,t,.7)),lambda t:(0,UP+f(t),0)); hang(T)
    lgp=lambda f:[s.mv(n+'_leg',pos=lambda t:(0,UP+f(t),0)) for n in('right','left')]; lgp(f); ride(T,f)
    s.mv('chest',lambda t:(2*wob(1,T,t,-.4),0,0)); s.mv('head',lambda t:(2*wob(1,T,t,-1),8*wob(1,T,t,2),3*wob(1,T,t))); s.mv('jaw',lambda t:(4+3*wob(1,T,t),0,0)); s.mv('right_arm',lambda t:(18+3*wob(1,T,t),0,20)); s.mv('right_fore',lambda t:(56,0,-8)); s.mv('right_hand',lambda t:(12,0,-6)); s.mv('left_arm',lambda t:(36+4*wob(1,T,t,1),0,-16)); s.mv('left_fore',lambda t:(60+4*wob(1,T,t,.4),0,10)); s.mv('left_fing',lambda t:(-30,0,0)); s.mv('orb',lambda t:(0,360*t/T,0),scale=lambda t:1+.1*wob(3,T,t))
    s.mv('fan',lambda t:(0,0,6*wob(1,T,t)),lambda t:(0,1*wob(1,T,t,-.6),0)); [s.mv(k,lambda t,i=i:(3*wob(1,T,t,i),0,0),lambda t,i=i:(0,.9*wob(1,T,t,i*1.2),0)) for i,(g,k,a) in enumerate(fs)]; sky(T); s.sway('rb',T,4,1,push=0); s.sway('cp',T,5,1,push=0)
    # 걷기: 걷지 않고 구름을 타고 미끄러진다. 몸은 앞으로 기울고 옷자락과 창이 뒤로 쏠린다
    T=1.6; f=lambda t:1.2*wob(1,T,t); s.clip('walk',T,20); s.mv('root',lambda t:(0,0,4*wob(1,T,t,.6))); s.mv('body',lambda t:(-15+2*wob(1,T,t,1),4*wob(1,T,t,.6),0),lambda t:(0,UP+f(t),0)); hang(T,1,-14,6); lgp(f); ride(T,f)
    s.mv('chest',lambda t:(-3+3*wob(1,T,t,-.4),0,0)); s.mv('head',lambda t:(16-2*wob(1,T,t),0,0)); s.mv('jaw',lambda t:(6,0,0)); s.mv('right_arm',lambda t:(6+6*wob(1,T,t),0,24)); s.mv('right_fore',lambda t:(40,0,-8)); s.mv('right_hand',lambda t:(-10-6*wob(1,T,t),0,-6)); s.mv('left_arm',lambda t:(44+6*wob(1,T,t,1),0,-18)); s.mv('left_fore',lambda t:(50,0,10)); s.mv('left_fing',lambda t:(-30,0,0)); s.mv('orb',lambda t:(0,360*t/T,0),scale=lambda t:1+.1*wob(2,T,t))
    s.mv('fan',lambda t:(-10,0,360/5*0+7*wob(1,T,t)),lambda t:(0,wob(1,T,t,-.6),1)); [s.mv(k,lambda t,i=i:(5*wob(1,T,t,i),0,0),lambda t,i=i:(0,1.1*wob(1,T,t,i*1.2),0)) for i,(g,k,a) in enumerate(fs)]; sky(T,1,1,1.8); s.sway('rb',T,6,2,push=0,drag=22); s.sway('cp',T,7,2,push=0,drag=14)
    # 폭풍 창: 다섯 자루가 앞으로 돌아 나와 겨누고, .85초부터 .13초마다 한 자루씩 날아간다
    T=2.9; up=H((0,0),(.6,1),(1.6,1),(2.7,0),(2.9,0)); f=lambda t:3*up(t)+.8*wob(2,T,t); s.clip('storm',T,26); s.mv('root',pos=lambda t:(0,0,0)); s.mv('body',K((0,0,0,0),(.6,14,0,0),(.82,15,0,0),(1,-10,0,0),(1.6,-9,0,0),(2.7,0,0,0),(2.9,0,0,0)),lambda t:(0,UP+f(t),0)); hang(T,2,0,5); lgp(f); ride(T,f,1,2)
    s.mv('chest',K((0,0,0,0),(.6,8,0,0),(.82,9,0,0),(1,-6,0,0),(1.6,-5,0,0),(2.9,0,0,0))); s.mv('head',K((0,0,0,0),(.6,-14,0,0),(1,10,0,0),(1.6,8,0,0),(2.9,0,0,0))); s.mv('jaw',K((0,4,0,0),(.6,8,0,0),(.9,26,0,0),(1.6,20,0,0),(2.9,4,0,0)))
    s.mv('right_arm',K((0,18,0,20),(.6,40,0,60),(1,24,0,46),(1.6,24,0,46),(2.9,18,0,20))); s.mv('right_fore',lambda t:(56,0,-8)); s.mv('right_hand',lambda t:(12,0,-6)); s.mv('left_arm',K((0,36,0,-16),(.6,152,0,-22),(.82,156,0,-22),(.98,92,0,-6),(1.6,92,0,-6),(2.9,36,0,-16))); s.mv('left_fore',K((0,60,0,10),(.6,14,0,0),(1,2,0,0),(1.6,4,0,0),(2.9,60,0,10))); s.mv('left_fing',lambda t:(-30-20*up(t),0,0)); s.mv('orb',lambda t:(0,1080*t/T,0),scale=K((0,1,1,1),(.8,2.2,2.2,2.2),(1,1.4,1.4,1.4),(1.6,1.2,1.2,1.2),(2.9,1,1,1)))
    s.mv('fan',lambda t:(0,0,0),lambda t:(0,3*up(t),0))
    for i,(g,k,a) in enumerate(fs):
        t0=.85+.13*i; e=sm(.12+.04*i,.55+.04*i,0); aim=lambda t,i=i:sm(.15+.03*i,.62+.03*i,t)*(t<2.15)
        s.mv(k,(lambda t,i=i,aim=aim,a=a:(-90*0-84*aim(t),0,-a*0)),lambda t,i=i,aim=aim:(0,3*aim(t),-6*aim(t)),lambda t,t0=t0: 1 if t<t0 else .02 if t<2.2 else sm(2.2,2.7,t)*.98+.02)
        s.mv(g,lambda t,aim=aim,a=a:(0,0,-a*.28*aim(t)+14*aim(t)*sn(TAU*t/T*0)))
    sky(T,2,1.6,2.6); s.sway('rb',T,6,3,push=0,lift=lambda t:12*up(t)); s.sway('cp',T,7,3,push=0,drag=lambda t:16*up(t))
    # ---- 궁극기 폭풍의 눈: 높이 떠올라 다섯 자루를 바퀴처럼 돌리다가, .95초에 한꺼번에 내리꽂는다
    T=3.4; up=H((0,0),(.7,1),(.9,1),(1.05,.35),(1.7,.8),(2.6,.8),(3.4,0)); wh=lambda t:sm(.1,.8,t); hr=lambda t:sm(.88,1.02,t)*(1-sm(1.4,1.8,t)); cd=lambda t:sm(1.6,1.95,t)*(1-sm(2.7,3.2,t)); rs=lambda t:sm(.1,.6,t)*(1-sm(.88,1,t)); f=lambda t:10*up(t)+.8*wob(2,T,t); s.clip('eye',T,30); s.mv('root',pos=lambda t:(0,0,0)); s.mv('body',lambda t:(14*rs(t)-26*hr(t)+8*cd(t),0,0),lambda t:(0,UP+f(t),0)); hang(T,2,0,6); lgp(f); ride(T,f,1,3)
    s.mv('chest',lambda t:(12*rs(t)-14*hr(t)+6*cd(t),0,0)); s.mv('head',lambda t:(-8*rs(t)+22*hr(t)-4*cd(t),0,0)); s.mv('jaw',lambda t:(4+10*rs(t)+26*hr(t)+14*cd(t),0,0)); s.mv('right_arm',lambda t:(18+130*rs(t)+50*hr(t)+110*cd(t),0,20+20*rs(t)+34*cd(t))); s.mv('right_fore',lambda t:(56-40*rs(t)-40*hr(t)-30*cd(t),0,-8)); s.mv('right_hand',lambda t:(12,0,-6)); s.mv('left_arm',lambda t:(36+120*rs(t)+24*hr(t)+96*cd(t),0,-16-20*rs(t)-34*cd(t))); s.mv('left_fore',lambda t:(60-46*rs(t)-50*hr(t)-36*cd(t),0,10)); s.mv('left_fing',lambda t:(-30-20*cd(t),0,0)); s.mv('orb',lambda t:(0,1440*t/T,0),scale=lambda t:1+1.2*rs(t)+.9*cd(t))
    gone=lambda t:sm(.95,1,t)*(1-sm(2.7,3.2,t)); s.mv('fan',lambda t:(0,0,-720*sm(.05,1.05,t)),lambda t:(0,4*rs(t),0))
    for i,(g,k,a) in enumerate(fs): s.mv(k,lambda t:(0,0,0),lambda t:(0,5*rs(t),0),lambda t:1-.98*gone(t))
    sky(T,3,2,3); s.sway('rb',T,7,4,push=0,lift=lambda t:16*up(t)); s.sway('cp',T,8,4,push=0,drag=lambda t:20*up(t))
    s.save()
if __name__=='__main__': storm()
