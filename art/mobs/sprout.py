"""재의 새싹(ashsprout, 용암을 준 ashsprout2), 아기 클로리스(baby), 불꽃 아기 클로리스(babyfire), 숯이 된 땅 한 칸(ashsoil),
그리고 불타는 판(emberthorn, emberlink, emberflower, burn_melon ...). 실행: python3 sprout.py <결과 폴더>"""
import json,base64,io,colorsys
import charm as CM
from charm import *
SIL=ramp('3c4650 687884 98a8b0 c4d0d4 e4ecec ffffff'); EMB=ramp('8c1c08 d84810 ff8420 ffbc40 fff0a0'); CH=ramp('0c0a0c 1a1618 2a2426 3e3536 584a48'); FP=ramp('780818 b41420 e83420 fc6c24 ffa838 ffdc74'); 
BS=ramp('d88c90 f4b4b0 ffd4c8 ffe8dc fff6ee'); BF=ramp('b85038 e07c50 f8a874 ffc894 ffe4b8')
def charwood(x,y,z,nx,ny,nz,i,j):
    v=1.2+2*vn(x*.35,y*.35,z*.35)+ny*.6; c=abs(vn(x*.22+9,y*.22,z*.22)-.5)
    return lit(EMB[1 if c>.012 else 2]) if c<.026 else sh(CH,v,i,j)
def leafs(s,n,par,at,rot,w,segs):
    """은빛 잎. 끝만 불씨처럼 빛난다"""
    x,y,z=at; L=sum(q[0] for q in segs); off=0; out=[]
    for j,(l,b) in enumerate(segs):
        nn=f'{n}_{j}'; s.G(nn,par,(x,y+off,z),rot if j==0 else (b,0,0)); par=nn
        def fn(f,i,jj,W_,H,o=off):
            t=(o+H-1-jj+.5)/L; X=(i+.5-W_/2)*(1 if f=='north' else -1); hw=POINT(t)*W_/2; e=hw-abs(X)
            if e<0: return None
            if t>.8 or (t>.62 and e<1): return lit(EMB[2 if t<.9 else 3])
            if abs(X)<.6: return SIL[5]
            return smo(SIL,1.4+2.6*t+(.7 if X<0 else 0)-(1 if e<1 else 0)-(.8 if int(abs(X)+o+H-jj)%4==0 else 0))
        s.k+=1; s.m.C(f'c{s.k}',nn,(x-w/2,y+off,z),(w,l,0),fn,.03,f'lf{w}{L}{j}'); off+=l; out.append(nn)
    return out
DT=ramp('3c2414 5c3820 7c5030 98683c b08850')
def dirt(x,y,z,nx,ny,nz,i,j): return smo(CO,1.6+1.8*vn(x*.4,z*.4)) if ny>0 and vn(x*.3+5,z*.3)>.5 else sh(DT,1.2+2.2*vn(x*.4,y*.4,z*.4)+ny*.6,i,j)
def sprout(fire):
    global SIL,EMB; keep=(SIL,EMB)
    if not fire: SIL,EMB=CO,ramp('dc9820 fcc83c ffb4cc ffd4e4 fff4f8')
    CM.RIM=ramp('fc6c24 ffa838 ffdc74') if fire else RIM
    s=W('x',4); s.m.name='ashsprout'+('2' if fire else ''); s.G('soil','b',(0,0,0)); 
    for i,(x,z,w,h) in enumerate(((0,0,14,3),(-7,3,8,2),(6,-4,9,2),(5,6,7,2),(-5,-6,8,2),(0,0,9,4))): s.B('soil',x-w/2,-1,z-w/2,w,h+1,w,charwood if fire else dirt,.02*i)
    st=s.G('st0','b',(0,3,0)); par='st0'; ys=[3,9,15,21]
    for j in range(4):
        n='st0' if j==0 else s.G(f'st{j}',par,(0,ys[j],0)); w=3 if j<2 else 2; s.B(n,-w/2,ys[j]-.4,-w/2,w,7,w,lambda x,y,z,nx,ny,nz,i,jj: lit(EMB[1]) if (int(y*1.3)+int(x+z))%7==0 else smo(SIL,1.2+(y%3)*.5+nx*.5),.01*j); par=n
    lv=[]
    for i in range(2): lv.append((leafs(s,f'a{i}','st1',(0,8.5,0),(-52,180*i+90,0),7,((6,0),(6,-26))),0))
    for i in range(3): lv.append((leafs(s,f'e{i}','st2',(0,14,0),(-58,120*i+20,0),8,((7,0),(8,-28))),1))
    for i in range(4): lv.append((leafs(s,f'k{i}','st3',(0,22,0),(-66,90*i+45,0),7,((6,0),(6,-20))),2))
    s.G('bud','st3',(0,27,0)); ps=[]
    if fire: A,B=ramp('780818 b41420 e83420 fc6c24 ffa838 ffdc74 fff4b0'),EMB
    else: A,B=P2,RIM
    for k,(m,w,sg,lo) in enumerate(((5,10,((6,0),(6,24),(5,34)),.6),(5,9,((6,0),(5,20),(4,30)),1.4))):
        for i in range(m): a=72*i+36*k; ps.append((petal(s,f'p{k}_{i}','bud',(-2.4*sn(rad(a))*(1-.3*k),27.2+k*.6,-2.4*cs(rad(a))*(1-.3*k)),(-38+k*8,a,0),w,sg,A,ROUND,lo,5.6,True,.04,f'bp{k}'),k,i))
    s.B('bud',-2,27,-2,4,3,4,lambda *q: smo(SIL,2))
    for i in range(4): leafs(s,f'q{i}','bud',(0,27,0),(-70,90*i,0),5,((5,0),(4,30)))
    if fire: s.B('bud',-1.5,30,-1.5,3,8,3,lambda x,y,z,*q: lit(EMB[2+int(y)%3]))
    st_=lambda a,b,lo,hi: (lambda t: max(.01,lo+(hi-lo)*(1.08*sm(a,b,t)-.08*sm(b,b+.3,t))))
    L=8; s.clip('grow',L,20)
    s.mv('soil',scale=lambda t:max(.01,sm(0,.5,t)))
    s.mv('st0',lambda t:(3*sn(t*2),0,4*sn(t*1.6)),scale=lambda t:st_(.6,1.4,0,.42)(t)+st_(2.6,3.4,0,.28)(t)+st_(4.6,5.4,0,.3)(t))
    for j,(a,b) in enumerate(((.8,1.5),(2.7,3.4),(4.7,5.4))): s.mv(f'st{j+1}',lambda t,j=j:(2*sn(t*2-j),0,3*sn(t*1.6-j)),scale=st_(a,b,0,1))
    s.mv('bud',scale=st_(5,5.9,0,1)); 
    for nn,k in lv: a=(1,2.8,4.9)[k]; s.mv(nn[0],lambda t,a=a:(40*(1-sm(a,a+.7,t))+3*sn(t*2.4+k),0,0),scale=st_(a,a+.6,0,1))
    def bloomed(t0):
        for nn,k,i in ps:
            for j,b in enumerate(nn): s.mv(b,lambda t,j=j,k=k,i=i:((-46+k*16 if j==0 else -30)*(1.12*sm(t0,t0+.45,t)-.12*sm(t0+.45,t0+.8,t))+2*sn(t*3+i),0,0))
    bloomed(6.9); s.clip('open',4,12); bloomed(-1); s.clip('idle',4,8); [s.mv(f'st{j}',lambda t,j=j:(2*sn(TAU*t/4-j),0,3*sn(TAU*t/4-j*.6))) for j in range(4)]; [s.mv(nn[0],lambda t,k=k:(4*sn(TAU*t/4+k),0,0)) for nn,k in lv]
    s.save(OUT)
    SIL,EMB=keep
def baby(fire,stage=2):
    CM.RIM=ramp('fc6c24 ffa838 ffdc74') if fire else RIM
    """머리가 큰 꽃봉오리 새싹. 몸은 작은 봉오리, 발은 뿌리 끝, 손은 잎"""
    s=W('x',6); s.m.name='baby'+('fire' if fire else '')+('' if stage==2 else str(stage))
    SKN=BF if fire else BS; HD=ramp('780818 b41420 e83420 fc6c24 ffa838 ffdc74 fff4b0') if fire else P2; HD2=ramp('b41420 e83420 fc6c24 ffa838 ffdc74 fff4b0') if fire else P1; LV=ramp('58081c 901424 c82c20 f06020 ffa03c ffe08c') if fire else CO; RM=EMB
    FLM=lambda t:(min(1,.5+.7*sm(0,.4,t))*(1-max(0,(t-.45)/.55)**1.5)); PS=FLM if fire else ROUND
    skn=lambda x,y,z,nx,ny,nz,i,j: smo(SKN,3+ny*.8-abs(nx)*.5+(.5 if nz<0 else -.4))
    s.G('body','b',(0,5,0)); s.ball('body',(0,9,0),5,lambda x,y,z,nx,ny,nz,i,j: smo(LV,2.4+ny+(y-9)*.12-(int(x+20)%3==0)*.7),5)
    for i in range(6): a=60*i; petal(s,f'sk{i}','body',(-3.6*sn(rad(a)),10,-3.6*cs(rad(a))),(40,a,0),8,((5,0),(4,-14)),HD,PS,1,5.4,False,.05,'sk')
    for i in range(6): a=60*i+30; s.blade(f'cl{i}','body',(-3*sn(rad(a)),13.6,-3*cs(rad(a))),(62,a,0),5,((5,0),),LV,POINT,'leaf',False,share='cl')
    for q in(-1,1):
        s.G(f'ft{q}','b',(q*2.6,5,0)); s.B(f'ft{q}',q*2.6-1.5,1,-1.5,3,5,3,lambda x,y,z,*k: smo(LV,1.4+(y%2)*.6)); s.B(f'ft{q}',q*2.6-2,0,-3.5,4,2,5,lambda x,y,z,nx,ny,nz,*k: smo(LV,2+ny*.8),.05)
        s.G(f'ar{q}','body',(q*4.4,12.4,0),(0,0,q*34)); s.B(f'ar{q}',q*4.4-1,7.6,-1,2,5,2,lambda *k: smo(LV,2.4)); s.blade(f'hd{q}',f'ar{q}',(q*4.4,7.8,0),(10,0,0),5,((5,0),),LV,POINT,'leaf',False,share='hn')
    if stage>2:    # 더 자라면 긴 겹치마와 잎 망토
        for i in range(8): a=45*i+22; petal(s,f'su{i}','body',(-3.4*sn(rad(a)),9.4,-3.4*cs(rad(a))),(26,a,0),8,((5,0),(5,-8)),HD2,PS,1.4,5.6,False,.04,'su')
        s.G('belt','body',(0,11,0)); s.B('belt',-5,10,-5,10,2,10,lambda x,y,z,*k: smo(EMB if fire else GD,2.2+(int(x+z)%3==0)),.05)
        for q in(-1,1): s.blade(f'cp{q}','body',(q*2.4,14,4.6),(18,q*150,0),8,((6,0),(6,6),(5,-20)),LV,ROUND,'leaf',False,share='cp')
    s.G('head','body',(0,14,0)); s.B('head',-7,14,-6.5,14,13,13,skn); s.B('head',-6,13.4,-5.5,12,14,11,skn,.02); s.B('head',-7.5,15,-5.5,15,10,11,skn,-.1)
    face=["."*14]*5+["..kkk....kkk..",".kwwDk..kwwDk.",".kwDMk..kwDMk.","..DML....DML..","..MLw....MLw..","pp...m..m...pp",".p....mm....p.","."*14]
    pal=dict(k=rgb('#4a0c18' if fire else '#5a1838'),D=rgb('#c01c10' if fire else '#1c7c64'),M=lit(rgb('#f86018' if fire else '#34b890')),L=lit(rgb('#ffd060' if fire else '#9cf4cc')),w=lit(rgb('#ffffff')),p=rgb('#f86838' if fire else '#ff9cb0'),m=rgb('#b03040'),r=rgb('#e8607c'))
    s.k+=1; s.m.C('face','head',(-7,14,-6.7),(14,13,0),lambda f,i,j,w,h: None if f!='north' or face[j][i]=='.' else pal[face[j][i]],.05)
    s.G('lids','head',(0,20,-6.8)); s.k+=1; s.m.C('lid','lids',(-6,17,-6.95),(12,5,0),lambda f,i,j,w,h: None if f!='north' or 5<=i<7 or i in(0,4,7,11) and j in(0,4) else (pal['k'] if j==3 else SKN[4]),.06)
    hp=[]   # 머리를 감싼 꽃잎 모자
    rr=lambda a,q=1: q*min(6.9/max(abs(sn(rad(a))),abs(cs(rad(a)))),8.2)
    for k,(m,y,q,t,w,sg,o) in enumerate(((8,24.6,1,-10,10,((6,0),(5,30),(5,4)),0) if stage<3 else (10,25.4,1,-50-6*(stage>3),9,((5,0),(5,-8),(3,-24)),0),(8,25,.93,-8,10,((6,0),(5,36),(5,36)),22.5),(9,23.8,1,-82,6,((3,0),(3,-22)),20))):
        for i in range(m):
            a=360/m*i+o
            if k==2 and (a%360<50 or a%360>310): continue
            hp.append((petal(s,f'h{k}_{i}','head',(-rr(a,q)*sn(rad(a)),y+(2 if min(a%360,360-a%360)<30 and k<2 else 0),-rr(a,q)*cs(rad(a))),(t,a,0),w,sg,HD if k!=1 else HD2,PS,.8+.5*(k==2),5.6,True,.04+.01*(i%2),f'hp{k}'),k,i))
    for i in range(5): a=-60+30*i; hp.append((petal(s,f'fr{i}','head',(-rr(a)*sn(rad(a)),27.2,-rr(a)*cs(rad(a))),(14,a,(i-2)*6),7,((3,0),(3 if i in(1,2,3) else 5,-6)),HD,PS,1.4,5.4,False,.05,f'fr{i in(1,2,3)}'),3,i))
    for q in(-1,1):
        for m_,a in enumerate((47,68)): hp.append((petal(s,f'lk{q}{m_}','head',(-rr(a)*sn(rad(a*q)),26.6,-rr(a)*cs(rad(a))),(4,a*q,0),6,((7,0),(5+m_*2,-10)),HD,PS,1.2,5.4,False,.07+.03*m_,f'lk{m_}'),4,m_))
    for i in range(12): a=180-110+20*i; hp.append((petal(s,f'bk{i}','head',(-rr(a)*sn(rad(a)),25.4,-rr(a)*cs(rad(a))),(8,a,0),8,((8,0),(6 if 2<i<9 else 4,-18)),HD2 if i%2 else HD,PS,.8,5.4,False,.04+.02*(i%2),f'bk{2<i<9}'),4,i))
    if stage>2:    # 머리 옆의 큰 꽃
        s.G('sf','head',(7.6,24,-5.4),(4,-38,0))
        for k_,(m,w_,l_,t_) in enumerate(((6,6,6,-14),(5,4,4,-44))):
            for i in range(m): s.G(f'sf{k_}{i}z','sf',(7.6,24,-5.4-k_*.5),(0,0,360/m*i+k_*30)); petal(s,f'sf{k_}{i}',f'sf{k_}{i}z',(7.6,24.4,-5.4-k_*.5),(t_,0,0),w_,((l_,0),),HD2 if fire else ramp('dc9820 fcc83c ffe07c fff0b4 fffbe4'),PS,1+k_,5,True,.04,f'sf{k_}')
        s.B('sf',6.6,23,-7.4,2,2,2,lambda *k: lit(smo(EMB if fire else GD,3)))
    if stage>3:    # 작은 꽃 여왕: 꽃 후광, 금빛 관, 꽃잎 날개
        s.G('halo','head',(0,23,6))
        for k_,(m,w_,L_,z) in enumerate(((13,9,((8,0),(8,-14)),7.6),(12,7,((7,0),(5,-14)),6.8))):
            for i in range(m):
                a=(i-(m-1)/2)*(292/m); s.G(f'ha{k_}{i}z','halo',(0,23,z),(0,0,a)); hp.append((petal(s,f'ha{k_}{i}',f'ha{k_}{i}z',(0,29,z),(20-10*k_,0,0),w_,L_,(HD,HD2)[k_],PS,.8+.7*k_,5.8,True,.04+.02*(i%2),f'ha{k_}'),5+k_,i))
        for i in range(7): a=-72+24*i; h=(3,4,5,7,5,4,3)[i]; s.G(f'cw{i}','head',(-7.4*sn(rad(a)),28.5,-7.4*cs(rad(a))),(-14,a,0)); s.B(f'cw{i}',-7.4*sn(rad(a))-1,28,-7.4*cs(rad(a))-1,2,h,1,lambda x,y,z,*k: lit(smo(EMB if fire else GD,2+(y-28)*.35)),.02*(i%2)); s.B(f'cw{i}',-7.4*sn(rad(a))-.5,28+h,-7.4*cs(rad(a))-1,1,2,1,lambda *k: lit(rgb('#fff6c8')),.1,'cwt')
        for q in(-1,1):
            for i,(ro,L_) in enumerate(((50,13),(84,15),(118,12))): s.G(f'wg{q}{i}z','body',(q*2,12.5,4.8+i*.3),(0,-q*24,-q*ro)); hp.append((petal(s,f'wg{q}{i}',f'wg{q}{i}z',(q*2,14,4.8+i*.3),(8,0,0),8,((L_//2,0),(L_-L_//2,-14)),HD if i%2 else HD2,PS,1,5.8,True,.04,f'wg{i}'),7,i*2))
    s.G('spr','head',(0,33,0)); s.B('spr',-1,33,-1,2,7,2,lambda x,y,z,*k: smo(LV,2+y%2)); sp=[s.blade(f'sl{q}','spr',(0,38.5,0),(-46,90*q,0),7,((5,0),(5,-34)),LV,ROUND,'leaf',share='sl') for q in(-1,1)]
    if fire: [petal(s,f'fl{i}','spr',(0,38,0),(-12,90*i,0),6,((5,0),(5,14)),EMB,FLM,0,4,True,.04,'fl') for i in range(4)]
    s.B('spr',-1.5,38.5,-1.5,3,3,3,lambda *k: lit(smo(EMB if fire else GO if 'GO' in globals() else GD,2.4+(k[6]+k[7])%2)))
    def life(L,a=1,n=1):
        w=TAU*n/L
        for nn,k,i in hp: [s.mv(b,lambda t,j=j,k=k,i=i:(a*(2+1.5*j)*sn(w*t+i*.8+k-j),0,0)) for j,b in enumerate(nn)]
        s.mv('spr',lambda t:(a*7*sn(w*t-1),0,a*8*sn(w*t-.5))); [s.mv(q[0],lambda t:(a*8*sn(w*t-1.6),0,0)) for q in sp]; [s.mv(f'sk{i}',lambda t,i=i:(a*4*sn(w*t+i),0,0)) for i in range(6)]
    wink=lambda *ts:(lambda t:(1,max(.01,max(sm(q-.08,q,t)*(1-sm(q+.06,q+.14,t)) for q in ts)),1))
    L=3; s.clip('idle',L,20); life(L); s.mv('body',lambda t:(0,0,2*sn(TAU*t/L)),lambda t:(0,.5*sn(TAU*2*t/L),0),lambda t:(1+.02*sn(TAU*2*t/L),1-.03*sn(TAU*2*t/L),1+.02*sn(TAU*2*t/L))); s.mv('head',lambda t:(3*sn(TAU*t/L),0,7*sn(TAU*t/L-.4))); s.mv('lids',scale=wink(1.1,2.6)); [s.mv(f'ar{q}',lambda t,q=q:(6*sn(TAU*t/L),0,q*8*sn(TAU*2*t/L-.6))) for q in(-1,1)]
    L=.6; s.clip('walk',L,40); life(L,1.6); hop=lambda t:abs(sn(TAU*t/L)); s.mv('b',lambda t:(0,0,8*cs(TAU*t/L)),lambda t:(0,3.4*hop(t),0)); s.mv('body',scale=lambda t:(1.06-.1*hop(t),.92+.13*hop(t),1.06-.1*hop(t))); s.mv('head',lambda t:(4-6*hop(t),0,-7*cs(TAU*t/L))); s.mv('lids',scale=lambda t:.01)
    for q in(-1,1): s.mv(f'ft{q}',lambda t,q=q:(q*42*sn(TAU*t/L),0,0)); s.mv(f'ar{q}',lambda t,q=q:(0,0,q*(44+18*hop(t))))
    L=2.4; s.clip('cheer',L,30); life(L,1.6,2); J=lambda t: sn(pi*clamp(0,1,(t-.5)/.6))+.7*sn(pi*clamp(0,1,(t-1.15)/.5)); s.mv('b',lambda t:(0,360*sm(.5,1.65,t),0),lambda t:(0,9*J(t)-1.4*sm(.1,.45,t)*(1-sm(.45,.55,t)),0)); s.mv('body',scale=lambda t:(lambda q:(1+.14*q,1-.18*q,1+.14*q))(sm(.1,.42,t)*(1-sm(.46,.56,t))+.6*sm(1.62,1.7,t)*(1-sm(1.7,1.95,t)))); s.mv('head',lambda t:(-14*sm(.4,.7,t)*(1-sm(1.7,2.1,t)),0,0)); s.mv('lids',scale=lambda t:(1,max(.01,sm(.5,.6,t)*(1-sm(1.7,1.8,t))),1)); [s.mv(f'ar{q}',lambda t,q=q:(0,0,q*110*sm(.3,.6,t)*(1-sm(1.8,2.2,t))+q*14*sn(t*22)*sm(.5,.7,t)*(1-sm(1.7,1.9,t)))) for q in(-1,1)]
    L=1.3; s.clip('throw',L,40); life(L,1.6); W1=lambda t: sm(0,.4,t)*(1-sm(.42,.56,t)); W2=lambda t: sm(.42,.56,t)*(1-sm(.8,1.2,t)); s.mv('body',lambda t:(-16*W1(t)+20*W2(t),-24*W1(t)+16*W2(t),0),lambda t:(0,2.4*W2(t),0)); s.mv('ar1',lambda t:(-60*W1(t)+110*W2(t),0,60*W1(t)+10*W2(t))); s.mv('ar-1',lambda t:(30*W1(t)-30*W2(t),0,-30*W2(t))); s.mv('head',lambda t:(-6*W1(t)+4*W2(t),14*W1(t),0)); s.mv('lids',scale=lambda t:(1,max(.01,.5*W1(t)),1))
    s.save(OUT)
def small(fire,kind):
    """tot: 땅에서 막 나온 새싹 단계. bud: 지쳐서 꽃봉오리로 돌아가 쉬는 모습"""
    CM.RIM=ramp('fc6c24 ffa838 ffdc74') if fire else RIM; s=W('x',8); s.m.name=kind+('fire' if fire else ''); HD=ramp('780818 b41420 e83420 fc6c24 ffa838 ffdc74 fff4b0') if fire else P2; LV=ramp('58081c 901424 c82c20 f06020 ffa03c ffe08c') if fire else CO; BD=BF if fire else ramp('5cb070 84cc88 a8e4a0 cdf4bc ecffdc'); dk=rgb('#4a0c18' if fire else '#1c4030'); PS=TEAR if fire else ROUND; hp=[]; bud=kind=='bud'
    for q in(-1,1): s.G(f'ft{q}','b',(q*3,3,0)); s.B(f'ft{q}',q*3-2,0,-3.5,4,3,5,lambda x,y,z,nx,ny,nz,*k: smo(LV,1.6+ny*.8))
    s.G('body','b',(0,2,0)); s.ball('body',(0,8,0),7,lambda x,y,z,nx,ny,nz,i,j: smo(HD,1+(y-1)*.22) if bud else smo(BD,2.6+ny*.9+(y-8)*.12-abs(nx)*.4),6)
    face=["............","............","............",".kk......kk.","..kkk..kkk..","............",".pp..mm..pp.","............"] if bud else ["............",".kkk....kkk.",".kwk....kwk.",".kkL....kkL.",".kLL....kLL.","pp...mm...pp","............","............"]
    pal=dict(k=dk,w=lit(rgb('#ffffff')),L=lit(rgb('#ffb040' if fire else '#7ce8b4')),p=rgb('#f86838' if fire else '#ff9cb0'),m=rgb('#b03040')); s.k+=1; s.m.C('face','body',(-6,4,-7.2),(12,8,0),lambda f,i,j,w,h: None if f!='north' or face[j][i]=='.' else pal[face[j][i]],.05)
    if bud:
        for k_,(m,rr,w,lo) in enumerate(((7,6.4,9,1),(6,5.2,9,1.8))):
            for i in range(m):
                a=360/m*i+k_*26; front=min(a%360,360-a%360)<34 and k_==0
                hp.append((petal(s,f'b{k_}{i}','body',(-rr*sn(rad(a)),1.6+(10 if front else 0),-rr*cs(rad(a))),(-14 if not front else 16,a,0),w,((6,0),(6,16),(6,34)) if not front else ((5,14),(4,30)),HD,PS,lo+(1.4 if front else 0),5.6,True,.05,f'b{k_}{front}'),k_,i))
        top=20
    else: top=14
    s.G('spr','body',(0,top,0)); s.B('spr',-1,top-1,-1,2,5,2,lambda x,y,z,*k: smo(LV,2+y%2)); sp=[s.blade(f'sl{q}','spr',(0,top+3.5,0),(-50,90*q,0),8,((5,0),(6,-34)),LV,ROUND,'leaf',share='sl') for q in(-1,1)]
    if not bud: s.ball('spr',(0,top+6,0),2.6,lambda x,y,z,nx,ny,nz,i,j: smo(HD,2+(y-top-3)*.6),3)
    def life(L,a,n=1):
        w=TAU*n/L; s.mv('spr',lambda t:(a*6*sn(w*t-1),0,a*9*sn(w*t-.5))); [s.mv(q[0],lambda t:(a*9*sn(w*t-1.6),0,0)) for q in sp]; [s.mv(nn[0],lambda t,i=i:(a*2*sn(w*t+i),0,0)) for nn,k,i in hp]
    L=3; s.clip('idle',L,20); life(L,1); s.mv('body',lambda t:(0,0,3*sn(TAU*t/L)),None,lambda t:(1+.05*sn(TAU*t/L),1-.05*sn(TAU*t/L),1+.05*sn(TAU*t/L)))
    L=.6; s.clip('walk',L,40); life(L,1.4); hop=lambda t:abs(sn(TAU*t/L)); s.mv('b',lambda t:(0,0,10*cs(TAU*t/L)),lambda t:(0,3*hop(t),0)); s.mv('body',scale=lambda t:(1.08-.12*hop(t),.9+.16*hop(t),1.08-.12*hop(t))); [s.mv(f'ft{q}',lambda t,q=q:(q*36*sn(TAU*t/L),0,0)) for q in(-1,1)]
    s.save(OUT)
def grown(fire,adult):
    """청소년과 성인. 꽃의 정령 모습 그대로 키가 자라고 꽃이 더 핀다. 성인은 발 대신 뿌리가 늘어지고 꽃잎 날개로 떠다닌다"""
    CM.RIM=ramp('fc6c24 ffa838 ffdc74') if fire else RIM; s=W('x',11); s.m.name=('adult' if adult else 'teen')+('fire' if fire else '')
    SKN=BF if fire else BS; HD=ramp('780818 b41420 e83420 fc6c24 ffa838 ffdc74 fff4b0') if fire else P2; HD2=ramp('b41420 e83420 fc6c24 ffa838 ffdc74 fff4b0') if fire else P1; LV=ramp('58081c 901424 c82c20 f06020 ffa03c ffe08c') if fire else CO; MT=EMB if fire else GD
    FLM=lambda t:(min(1,.5+.7*sm(0,.4,t))*(1-max(0,(t-.45)/.55)**1.5)); PS=FLM if fire else ROUND; hp=[]; w0=lambda a: rad(a)
    HY,TH,HW=(38,14,10) if adult else (20,11,11)   # 허리 높이, 몸통 길이, 머리 너비
    skn=lambda x,y,z,nx,ny,nz,i,j: smo(SKN,3+ny*.8-abs(nx)*.5+(.5 if nz<0 else -.4)); lv=lambda x,y,z,nx,ny,nz,i,j: smo(LV,2.2+ny*.8+(y-HY)*.1-(int(x+z+40)%3==0)*.7)
    s.G('body','b',(0,HY,0)); bw=8 if adult else 7
    s.B('body',-bw//2+(1 if bw%2 else 0)*.5,HY-1,-3,bw,TH-5,6,lv); s.B('body',-bw/2-.5,HY+TH-7,-3,bw+1,7,6,lv,.05); s.B('body',-bw/2-1,HY-2,-3.5,bw+2,3,7,lambda x,y,z,*k: smo(MT,2.2+(int(x+z)%3==0)),.05)
    ty=HY+TH
    for i in range(8): a=45*i+22; s.blade(f'cl{i}','body',(-3.2*sn(w0(a)),ty,-2.8*cs(w0(a))),(58,a,0),6,((5,0),(4,-24)),LV,POINT,'leaf',False,share='cl')   # 잎 어깨 덮개
    for i in range(6): a=60*i; s.blade(f'co{i}','body',(-2.2*sn(w0(a)),ty-1,-2.2*cs(w0(a))),(-16,a,0),4,((4,0),),LV,POINT,'leaf',True,share='co')
    rings=((10,30,9,((10,0),(12,-9),(9,-12)),HD,2.8),(10,40,9,((8,0),(10,-12)),HD2,3.2),(8,54,8,((6,0),(6,-16)),HD,3.4)) if adult else ((9,26,8,((8,0),(6,-10)),HD,2.8),(8,44,8,((6,0),(5,-16)),HD2,3.2))
    for k,(m,t,w,sg,rp,r0) in enumerate(rings):
        for i in range(m): a=360/m*i+k*18; hp.append((petal(s,f'sk{k}_{i}','body',(-r0*sn(w0(a)),HY-.5+k*.4,-r0*cs(w0(a))),(t,a,0),w,sg,rp,PS,1+.3*k,5.6,False,.04+.01*(i%2),f'sk{k}'),k,i))
    rt=[]
    if adult:   # 치마 아래로 늘어진 뿌리
        for i in range(7): a=360/7*i; rt.append((s.chain(f'rt{i}_','body',(-2.4*sn(w0(a))*(i>0),HY-14,-2.4*cs(w0(a))*(i>0)),((8,8,0),(8,-10,6*(i%3-1)),(7,-12,8*(i%2*2-1)),(6,14,0)),(3,2,2,1),lambda x,y,z,nx,ny,nz,ii,j: lit(smo(MT,3)) if int(y)%7==0 else smo(LV,1.4+(int(y)%3==0)*.8),(6,a,0)),i))
        s.B('body',-2.5,HY-15,-2.5,5,15,5,lv)
    else:
        for q in(-1,1): s.G(f'ft{q}','b',(q*2.4,HY,0)); s.B(f'ft{q}',q*2.4-1.5,2,-1.5,3,HY-2,3,lambda x,y,z,*k: smo(LV,1.4+(int(y)%4==0)*.9)); s.B(f'ft{q}',q*2.4-2,0,-4,4,3,6,lambda x,y,z,nx,ny,nz,*k: smo(LV,2+ny*.8),.05)
    AL=(8,8) if adult else (6,6); ax=bw/2+1
    for q in(-1,1):
        s.G(f'ar{q}','body',(q*ax,ty-1.5,0),(0,0,q*16)); s.B(f'ar{q}',q*ax-1,ty-1-AL[0],-1.5,2,AL[0],3,lv)
        for i in range(4): a=90*i+45; petal(s,f'sl{q}{i}',f'ar{q}',(q*ax-1.2*sn(w0(a)),ty-1,-1.2*cs(w0(a))),(28,a,0),5,((AL[0]-1,0),),HD2,PS,1.4,5.4,False,.05,'slv')
        s.G(f'fo{q}',f'ar{q}',(q*ax,ty-1-AL[0],0),(14,0,0)); s.B(f'fo{q}',q*ax-1,ty-1-AL[0]-AL[1],-1,2,AL[1],2,lambda x,y,z,*k: smo(LV,2.6+(int(y)%3==0)*.6),.02)
        for i in range(3): s.blade(f'hd{q}{i}',f'fo{q}',(q*ax,ty-AL[0]-AL[1]-.6,0),((14,0,-10)[i],(0,120,240)[i],0),4,((5,0),),LV,POINT,'leaf',False,share='hn')
    # 머리
    h=HW; hy=ty+1; s.G('head','body',(0,ty,0)); H2=h/2; s.B('head',-1,ty-1,-1,2,3,2,skn); s.B('head',-H2,hy,-H2+.5,h,h,h-1,skn); s.B('head',-H2+1,hy-.6,-H2+1,h-2,h+1,h-2,skn,.02)
    face=["."*10]*3+["kkk....kkk","kwD....wDk",".DM....DM.",".ML....ML.",".p......p.","....mm....","."*10] if adult else ["."*11]*3+[".kkk...kkk.","kwwD...wwDk","kwDM...wDMk",".DML...DML.",".ML.....ML.","p...m.m...p",".....m.....","."*11]
    pal=dict(k=rgb('#4a0c18' if fire else '#5a1838'),D=rgb('#c01c10' if fire else '#1c7c64'),M=lit(rgb('#f86018' if fire else '#34b890')),L=lit(rgb('#ffd060' if fire else '#9cf4cc')),w=lit(rgb('#ffffff')),p=rgb('#f86838' if fire else '#ff9cb0'),m=rgb('#b03040'))
    s.k+=1; s.m.C('face','head',(-H2,hy,-H2+.3),(h,h,0),lambda f,i,j,w,h_: None if f!='north' or face[j][i]=='.' else pal[face[j][i]],.05)
    s.G('lids','head',(0,hy+h-3,-H2)); s.k+=1; s.m.C('lid','lids',(-H2,hy+h-8,-H2+.1),(h,5,0),lambda f,i,j,w,h_: None if f!='north' or abs(i+.5-h/2)<(2 if adult else 1.5) or abs(i+.5-h/2)>h/2-.4 else (pal['k'] if j==3 else SKN[4]),.06)
    rr=lambda a,q=1: q*min((H2+.4)/max(abs(sn(w0(a))),abs(cs(w0(a)))),H2+1.4); top=hy+h
    back=((9,0),(9,-10),(8,-8)) if adult else ((7,0),(7,-14))
    for i in range(11): a=180-105+21*i; hp.append((petal(s,f'bk{i}','head',(-rr(a)*sn(w0(a)),top-1,-rr(a)*cs(w0(a))),(9,a,0),7,back,HD2 if i%2 else HD,PS,.8,5.4,False,.04+.02*(i%2),f'bk{i%2}'),4,i))
    for i in range(5): a=-56+28*i; hp.append((petal(s,f'fr{i}','head',(-rr(a)*sn(w0(a)),top+.6,-rr(a)*cs(w0(a))),(12,a,(i-2)*7),6,((3,0),(1 if i in(1,2,3) else 5,-6)),HD,PS,1.4,5.4,False,.05,f'fr{i in(1,2,3)}'),3,i))
    for q in(-1,1): hp.append((petal(s,f'lk{q}','head',(-rr(58)*sn(w0(58*q)),top-.4,-rr(58)*cs(w0(58))),(4,58*q,0),5,((9,0),(9 if adult else 6,-8)),HD,PS,1.2,5.4,False,.08,'lk'),4,q+1))
    for k,(m,t,w,sg,rp) in enumerate(((10,-8,7,((4,0),(5,40)),HD),(8,-4,7,((4,0),(4,44)),HD2))):   # 정수리를 덮는 꽃잎
        for i in range(m): a=360/m*i+k*20; hp.append((petal(s,f'cp{k}_{i}','head',(-rr(a,.96)*sn(w0(a)),top-1.4,-rr(a,.96)*cs(w0(a))),(t,a,0),w,sg,rp,PS,1,5.6,True,.03+.01*(i%2),f'cp{k}'),k,i))
    if adult:   # 활짝 핀 꽃 후광과 관
        s.G('halo','head',(0,hy+h*.6,H2))
        for k_,(m,w_,L_,z) in enumerate(((13,8,((8,0),(9,-14)),H2+2),(12,7,((7,0),(5,-16)),H2+1))):
            for i in range(m): a=(i-(m-1)/2)*(300/m); s.G(f'ha{k_}{i}z','halo',(0,hy+h*.6,z),(0,0,a)); hp.append((petal(s,f'ha{k_}{i}',f'ha{k_}{i}z',(0,hy+h*.6+5,z),(22-10*k_,0,0),w_,L_,(HD,HD2)[k_],PS,.8+.7*k_,5.8,True,.04+.02*(i%2),f'ha{k_}'),5+k_,i))
        for i in range(7): a=-66+22*i; c=(2,3,4,6,4,3,2)[i]; s.G(f'cw{i}','head',(-rr(a)*sn(w0(a)),top+1,-rr(a)*cs(w0(a))),(-12,a,0)); s.B(f'cw{i}',-rr(a)*sn(w0(a))-.5,top+1,-rr(a)*cs(w0(a))-.8,1,c,1,lambda x,y,z,*k: lit(smo(MT,2+(y-top)*.35)))
    else:       # 반쯤 벌어진 꽃 머리장식
        s.G('sf','head',(H2,top-1,-3),(0,-50,0))
        for i in range(7): s.G(f'sf{i}z','sf',(H2,top-1,-3.6),(0,0,360/7*i)); petal(s,f'sf{i}',f'sf{i}z',(H2,top-.6,-3.6),(-22,0,0),5,((6,0),),HD2 if fire else ramp('dc9820 fcc83c ffe07c fff0b4 fffbe4'),PS,1.4,5,True,.04,'sf')
        s.B('sf',H2-1,top-2,-5,2,2,2,lambda *k: lit(smo(MT,3)))
    s.G('spr','head',(0,top+1.6,0)); s.B('spr',-1,top+1.6,-1,2,4,2,lambda x,y,z,*k: smo(LV,2+y%2)); sp=[s.blade(f'spl{q}','spr',(0,top+5,0),(-46,90*q,0),6,((4,0),(5,-34)),LV,ROUND,'leaf',share='spl') for q in(-1,1)]
    # 날개
    WG=((52,11,((10,0),(11,-10),(9,-14))),(84,12,((11,0),(12,-10),(9,-14))),(118,10,((9,0),(9,-10),(7,-14))),(146,8,((7,0),(8,-12)))) if adult else ((58,7,((6,0),(7,-12))),(98,7,((6,0),(6,-12))))
    for q in(-1,1):
        s.G(f'wr{q}','body',(q*1.5,ty-3,3.4))
        for i,(ro,w_,L_) in enumerate(WG): s.G(f'wg{q}{i}z',f'wr{q}',(q*1.5,ty-3,3.6+i*.4),(0,-q*20,-q*ro)); hp.append((petal(s,f'wg{q}{i}',f'wg{q}{i}z',(q*1.5,ty-1,3.6+i*.4),(8,0,0),w_,L_,HD if i%2 else HD2,PS,.8,5.8,True,.04,f'wg{i}'),7,i*2))
    def life(L,a=1,n=1):
        w=TAU*n/L
        for nn,k,i in hp: [s.mv(b,lambda t,j=j,k=k,i=i:(a*(1.6+1.3*j)*sn(w*t+i*.8+k-j),0,0)) for j,b in enumerate(nn)]
        for nn,i in rt: [s.mv(b,lambda t,j=j,i=i:(a*(3+2.5*j)*sn(w*t+i-j*.8),0,a*(2+2*j)*sn(w*t+i*1.7-j*.8))) for j,b in enumerate(nn)]
        s.mv('spr',lambda t:(a*6*sn(w*t-1),0,a*7*sn(w*t-.5))); [s.mv(q[0],lambda t:(a*8*sn(w*t-1.6),0,0)) for q in sp]
    wink=lambda *ts:(lambda t:(1,max(.01,max(sm(q-.08,q,t)*(1-sm(q+.06,q+.14,t)) for q in ts)),1))
    beat=lambda L,n,a,c=0: [s.mv(f'wr{q}',lambda t,q=q:(0,q*(c+a*sn(TAU*n*t/L)),0)) for q in(-1,1)]
    arms=lambda f,g: [(s.mv(f'ar{q}',lambda t,q=q:(lambda v:(v[0],0,q*v[1]))(f(t))),s.mv(f'fo{q}',lambda t,q=q:(g(t),0,0))) for q in(-1,1)]
    L=3; s.clip('idle',L,20); life(L); beat(L,3 if adult else 1,16 if adult else 7,4); arms(lambda t:(10+4*sn(TAU*t/L),(16 if adult else 8)+4*sn(TAU*t/L+1)),lambda t:18+5*sn(TAU*t/L)); s.mv('b',None,lambda t:(0,(2.4 if adult else .3)*sn(TAU*t/L),0)); s.mv('head',lambda t:(2*sn(TAU*t/L),0,4*sn(TAU*t/L-.4))); s.mv('lids',scale=wink(1.2,2.7))
    if adult:
        L=1.6; s.clip('fly',L,30); life(L,1.7); beat(L,2,34,10); arms(lambda t:(-26+4*sn(TAU*t/L),30+5*sn(TAU*t/L)),lambda t:12); s.mv('b',lambda t:(-26+2*sn(TAU*t/L),0,3*sn(TAU*t/L)),lambda t:(0,2.4*sn(TAU*2*t/L-1),0)); s.mv('head',lambda t:(20,0,0)); s.mv('lids',scale=lambda t:.01)
    else:
        L=.8; s.clip('walk',L,36); life(L,1.3); beat(L,1,8); s.mv('b',lambda t:(0,3*sn(TAU*t/L),0),lambda t:(0,1.2*abs(sn(TAU*t/L)),0)); s.mv('lids',scale=lambda t:.01)
        for q in(-1,1): s.mv(f'ft{q}',lambda t,q=q:(q*30*sn(TAU*t/L),0,0)); s.mv(f'ar{q}',lambda t,q=q:(-q*24*sn(TAU*t/L),0,q*6)); s.mv(f'fo{q}',lambda t:(20,0,0))
    L=2.4; s.clip('cheer',L,30); life(L,1.6,2); beat(L,4,26,8); K=lambda t: sm(.1,.6,t)*(1-sm(1.8,2.3,t)); s.mv('b',lambda t:(0,360*sm(.4,1.8,t),0),lambda t:(0,(9 if adult else 6)*sn(pi*clamp(0,1,(t-.3)/1.6)),0)); arms(lambda t:(10+20*K(t),12+116*K(t)),lambda t:16*(1-K(t))); s.mv('lids',scale=lambda t:max(.01,K(t)))
    L=1.6; s.clip('throw',L,36); life(L,1.4); beat(L,3,24,6); W1=lambda t: sm(0,.45,t)*(1-sm(.5,.65,t)); W2=lambda t: sm(.5,.65,t)*(1-sm(1.1,1.5,t)); s.mv('body',lambda t:(8*W1(t)-10*W2(t),-26*W1(t)+16*W2(t),0)); s.mv('ar1',lambda t:(10-40*W1(t)+84*W2(t),0,14+50*W1(t)-6*W2(t))); s.mv('fo1',lambda t:(18+60*W1(t)-14*W2(t),0,0)); s.mv('ar-1',lambda t:(8,0,-14-20*W2(t))); s.mv('fo-1',lambda t:(18,0,0)); s.mv('lids',scale=lambda t:.01)
    s.save(OUT)
def fly():
    """불씨 나비: 숯처럼 검은 날개에 불씨 무늬가 빛난다. 두 날개는 등에서 접힌다"""
    s=W('x',9); s.m.name='emberfly'
    def wing(X,Z):   # X: 몸에서 바깥으로, Z: 앞(-)에서 뒤(+)로. 색이 없으면 None
        up=((X-7.5)/7.6)**2+((Z+4-(X-7)*-.28)/5.4)**2; lo=((X-5)/5.4)**2+((Z-5.5-(X-5)*.25)/4.6)**2; q=min(up,lo)
        if q>1: return None
        ey=min(math.hypot(X-10,Z+5.4),math.hypot(X-6.2,Z-6.6)); an=math.atan2(Z if up<lo else Z-5,X); vein=abs(math.sin(an*5.2))<.24
        if ey<1.2: return lit(EMB[4])
        if ey<2.3: return lit(EMB[2])
        if q>.8: return lit(EMB[1 if (int(X)+int(Z))%3 else 2])
        if vein or q<.12: return lit(EMB[2 if X<7 else 1])
        return CH[2+(int(X)+int(Z))%2] if q<.6 else CH[1]
    s.G('body','b',(0,6,0)); s.ball('body',(0,6,-3),2,lambda x,y,z,nx,ny,nz,i,j: CH[3 if ny>0 else 2],2,3); s.B('body',-1,5,0,2,2,8,lambda x,y,z,nx,ny,nz,i,j: lit(EMB[2 if z<6 else 3]) if int(z)%3==1 else CH[2])
    s.B('body',-2,6,-7,1,1,1,lambda *q: lit(EMB[4])); s.B('body',1,6,-7,1,1,1,lambda *q: lit(EMB[4]))
    for q in(-1,1):
        s.G(f'an{q}','body',(q*1,7,-6),(-38,-24*q,0)); s.B(f'an{q}',q*1-.5,7,-6,1,6,0,lambda x,y,z,*k: lit(EMB[4]) if y>12 else CH[3])
        s.G(f'w{q}','body',(q*1,7,0)); s.k+=1
        def fn(f,i,j,w,h,q=q):
            if f not in('up','down'): return None
            x=(w-i-.5) if f=='up' else (w-i-.5); X=x if q>0 else w-x; return wing(X,(h-j-.5 if f=='up' else h-j-.5)-10)
        s.m.C(f'c{s.k}',f'w{q}',(1 if q>0 else -17,7,-10),(16,0,21),fn,.02)
    for n,L,lo,hi in(('fly',.36,-34,62),('rest',2.4,30,74)):
        s.clip(n,L,40 if L<1 else 14); [s.mv(f'w{q}',lambda t,q=q:(0,0,q*(lo+(hi-lo)*(.5+.5*cs(TAU*t/L))))) for q in(-1,1)]; s.mv('b',lambda t:(6*sn(TAU*t/L),0,0),lambda t:(0,-1.6*cs(TAU*t/L),0))
    s.save(OUT)
def burn(src,dst):
    """있던 모델을 숯과 불씨 빛깔로 바꾼다. 밝은 칸은 불씨가 되어 빛난다"""
    m=json.load(open(f'{OUT}/{src}.json')); from PIL import Image as I
    im=lambda q: I.open(f'{OUT}/{q}' if not q.startswith('data:') else io.BytesIO(base64.b64decode(q.split(',')[1]))).convert('RGBA'); t=im(m['tex']); g=im(m['glow']); P,Q=t.load(),g.load()
    for y in range(t.height):
        for x in range(t.width):
            r,gg,b,a=P[x,y]
            if not a: continue
            l=(r*.35+gg*.5+b*.15)/255; n=vn(x*.3,y*.3); k=l+.35*(n-.5)
            if Q[x,y][3] or k>.66: c=EMB[min(4,int(max(0,(k-.45))*9))]; Q[x,y]=c[:3]+(255,)
            elif k>.56: c=EMB[0]; Q[x,y]=c[:3]+(255,)
            else: c=CH[min(4,int(k*8))]; Q[x,y]=(0,0,0,0)
            P[x,y]=c[:3]+(a,)
    def uri(i): o=io.BytesIO(); i.save(o,'PNG'); return 'data:image/png;base64,'+base64.b64encode(o.getvalue()).decode()
    m['tex'],m['glow']=uri(t),uri(g); json.dump(m,open(f'{OUT}/{dst}.json','w'),separators=(',',':'))
def husk(spring=0):
    """잿더미에서 솟는 큰 줄기. 겹겹의 잎집이 위에서부터 갈라져 열리고, 안쪽 꽃잎이 뒤따라 벌어진다"""
    s=W('x',12); s.m.name='husk'+('spring' if spring else ''); BK=CO if spring else ramp('1a1713 332e24 4e483a 6c6450 8e8468 b2a888'); INN=ramp('5c2c84 8a48b4 c470d0 f090d0 ffb8dc ffe4f0') if spring else ramp('4a1410 802418 b84420 e07030 f8a048 ffd488'); GL=ramp('8a48b4 d068d8 ff90cc ffc8e4 fff0f8') if spring else EMB
    s.G('mound','b',(0,0,0)); [s.B('mound',x-w/2,-1,z-w/2,w,h+1,w,dirt if spring else charwood,.02*i) for i,(x,z,w,h) in enumerate(((0,0,26,4),(-13,6,14,3),(12,-7,15,3),(9,12,13,2),(-10,-11,14,2)))]
    lay=[]
    for k,(m,r,w,sg,rp,cl) in enumerate(((6,9,14,(18,18,17,15,12),BK,(10,-4,-9,-11,-9)),(6,8,13,(17,17,16,14,11),BK,(9,-4,-9,-11,-9)),(5,6,12,(16,16,14,12),INN,(8,-5,-10,-13)))):
        for i in range(m):
            a=360/m*i+(30 if k==1 else 14 if k==2 else 0); x,z=-r*sn(rad(a)),-r*cs(rad(a)); par='b'; y=2+k; L=sum(sg); off=0; names=[]
            for j,l in enumerate(sg):
                n=s.G(f'h{k}_{i}_{j}',par,(x,y,z),(-cl[0],a,0) if j==0 else (-cl[j],0,0))
                def fn(f,ii,jj,W_,H,o=off,k=k,i=i,L=L):
                    yy=H-1-jj+.5; t=(o+yy)/L; X=ii+.5-W_/2; hw=W_/2*min(1,1.12*math.sqrt(max(0,1-max(0,(t-.45)/.55)**2.2))); d=abs(X)
                    if d>hw: return None
                    e=hw-d; ins=f=='south'   # 안쪽 면은 따뜻하게 빛난다
                    if k==2: v=1+3.6*t+(.8 if d<1 else 0)-(1 if int(d*1.2+yy*.3)%3==0 else 0)-(1 if e<1 else 0); return lit(cl_(INN,v)) if e<1.2 and t>.55 else cl_(INN,v)
                    if ins: v=.6+2.6*t+(int(d+yy*.2)%3==0)*-.8; return cl_(INN,v)
                    if e<1.1 and vn(t*9+i*3,k*5+.3)>.42: return lit(GL[1 if t<.6 else 2])
                    if d<.6 and vn(t*14+i,3)>.6: return lit(GL[1])
                    return cl_(BK,1.4+2.6*t+(.9 if d<1 else 0)-(1.1 if int(d*1.1+vn(yy*.2,i)*2)%3==0 else 0)-(.8 if e<1 else 0))
                s.k+=1; s.m.C(f'c{s.k}',n,(x-w/2,y,z),(w,l,0),fn,.05-.012*j); par=n; y+=l; off+=l; names.append(n)
            lay.append((names,k,i))
    L=3; s.clip('grow',L,24); g=lambda t: 1.06*sm(0,2.4,t)-.06*sm(2.4,3,t); s.mv('b',lambda t:(2.5*sn(t*5)*(1-sm(2,3,t)),40*(1-sm(0,2.6,t)),2.5*sn(t*4+1)*(1-sm(2,3,t))),scale=lambda t:(max(.01,g(t)**.7),max(.01,g(t)),max(.01,g(t)**.7)) if t>.02 else .01); s.mv('mound',scale=lambda t:1)
    OPN=((62,26,20,16,14),(48,24,20,18,18),(40,22,20,16)); 
    def opened(f):
        for names,k,i in lay:
            for j,n in enumerate(names): s.mv(n,lambda t,j=j,k=k,i=i:(-OPN[k][j]*f(t,j,k,i),0,0))
    def peel(t,j,k,i): a=k*.42+(4-j)*.14+(i*2%6)*.05; q=sm(a,a+1.15,t); return q+.07*sn(pi*clamp(0,1,(t-a-1.05)/.5))
    L=3.6; s.clip('open',L,30); opened(peel); L=4; s.clip('idle',L,10); opened(lambda t,j,k,i:1+.025*sn(TAU*t/4+i+j*.6)); s.save(OUT)
def stalk(fire):
    """튤립처럼 굵고 긴 줄기와 넓은 잎. 꼭대기의 큰 꽃봉오리가 열리면 그 안에서 클로리스가 나온다"""
    s=W('x',14); s.m.name='stalk'+('2' if fire else '')
    ST=ramp('2c241c 4c3e2c 6c5a3e 8c7850 ac9868') if fire else ramp('1c5030 2c7840 44a050 70c868 a8e88c'); LF=ramp('2c2018 4c3824 705434 947448 b89860 d8bc84') if fire else ramp('1c5438 2c7c48 48a45c 74c470 a4e08c d0f8b4')
    PA=ramp('3c1410 7c2414 b8401c e86c28 fca048 ffd488') if fire else ramp('5c2494 9440bc d058b8 f47cb4 ffa8bc ffd8c8'); PI=ramp('5c1c10 a83818 e06428 fc9840 ffc870 fff0b8') if fire else ramp('8c48c0 c468cc f088c4 ffa8cc ffccdc fff0ec')
    s.G('mound','b',(0,0,0)); [s.B('mound',x-w/2,-1,z-w/2,w,h+1,w,charwood if fire else dirt,.02*i) for i,(x,z,w,h) in enumerate(((0,0,18,3),(-9,5,10,2),(9,-5,11,2),(6,9,9,2),(-7,-8,10,1)))]
    s.G('rise','b',(0,0,0)); par='rise'; y=0; N=6; bend=((0,5),(0,-3),(2,-4),(-2,-3),(1,3),(-1,2)); st=[]
    def bark(x,y,z,nx,ny,nz,i,j):
        v=1.5+y*.014+(.8 if int(x*1.3+z*1.7+9)%3==0 else 0)-(.7 if int(x+z*2+12)%5==0 else 0)+nx*.4+vn(x*.4,y*.08,z*.4)*.6
        return lit(EMB[2]) if fire and abs(vn(x*.25+3,y*.09,z*.25)-.5)<.025 else sh(ST,v,i,j)
    for j in range(N):
        n=s.G(f'st{j}',par,(0,y,0),(bend[j][0],0,bend[j][1])); w=9-j*.0 if j<2 else 8 if j<4 else 7; w=int(w); s.B(n,-w/2,y-1,-w/2+1,w,18,w-2,bark,.0); s.B(n,-w/2+1,y-1,-w/2,w-2,18,w,bark,.0); st.append(n); par=n; y+=16
    lv=[]
    for i,(a,W_,sg,t0) in enumerate(((60,18,(20,18,16,14),9),(190,16,(18,16,14,10),13),(310,14,(15,13,11,8),18))):
        L=sum(sg); p='b'; yy=1; off=0; nm=[]; x,z=-5*sn(rad(a)),-5*cs(rad(a))
        for j,l in enumerate(sg):
            n=s.G(f'lf{i}_{j}',p,(x,yy,z),(-t0,a,0) if j==0 else (-(2,6,13)[j-1],0,0))
            def fn(f,ii,jj,w,H,o=off,L=L,W_=W_,i=i):
                q=(o+H-1-jj+.5)/L; X=ii+.5-w/2; hw=W_/2*(min(1,.42+1.5*q)*math.sqrt(max(0,1-max(0,(q-.4)/.6)**1.9))); d=abs(X)
                if d>hw: return None
                e=hw-d; v=1.3+2.2*q+(.9 if d<1 else 0)-(.9 if int(d*.9+.3)%3==1 else 0)+(.35 if X<0 else -.25)
                if e<1: return lit(EMB[2 if q>.5 else 1]) if fire and vn(q*8+i,3)>.45 else cl_(LF,v+1)
                return cl_(LF,v)
            s.k+=1; s.m.C(f'c{s.k}',n,(x-W_/2,yy,z),(W_,l,0),fn,.03+.01*j); p=n; yy+=l; off+=l; nm.append(n)
        lv.append(nm)
    top=y; s.G('bud',par,(0,top,0)); s.ball('bud',(0,top+1,0),6,lambda x,y,z,nx,ny,nz,i,j: sh(ST,2.4+ny*.6,i,j),4)
    ps=[]; CL=((46,-26,-15,-11),(44,-24,-16,-13))
    for k in (0,1):
        for i in range(3):
            a=120*i+60*k; rr=2.5-k*.8; x,z=-rr*sn(rad(a)),-rr*cs(rad(a)); p='bud'; sg=(14,14,12,10); L=50; yy=top+2+k; off=0; W_=28-2*k; nm=[]
            for j,l in enumerate(sg):
                n=s.G(f'p{k}{i}_{j}',p,(x,yy,z),(-CL[k][0],a,0) if j==0 else (-CL[k][j],0,0))
                def fn(f,ii,jj,w,H,o=off,k=k,i=i,W_=W_,L=L):
                    q=(o+H-1-jj+.5)/L; X=ii+.5-w/2; hw=W_/2*min(1,.34+1.75*q)*math.sqrt(max(0,1-max(0,(q-.5)/.5)**2.3)); d=abs(X)
                    if d>hw: return None
                    e=hw-d; ins=f=='south'; R=PI if ins or k else PA
                    v=.5+3.1*q+1.5*(d/max(1,hw))**3+(.5 if d<1.2 else 0)-(.7 if int(d*.8+vn(q*3,i)*1.5)%3==0 else 0)
                    if e<1.2 and q>.25: return lit(cl_(EMB if fire else PI,(3 if q>.6 else 2) if fire else 5))
                    if fire and not ins and abs(vn(X*.2+i*7,q*9)-.5)<.03: return lit(EMB[2])
                    return cl_(R,v)
                s.k+=1; s.m.C(f'c{s.k}',n,(x-W_/2,yy,z),(W_,l,0),fn,.04-.008*j); p=n; yy+=l; off+=l; nm.append(n)
            ps.append((nm,k,i))
    for i in range(6): s.blade(f'an{i}','bud',(0,top+3,0),(-12,60*i,0),3,((9,0),(8,4)),EMB if fire else GD,ROUND,'petal',True)
    H=104; sway=lambda j,t,a=1:(a*1.0*sn(TAU*t/4+j*.7),0,a*1.3*sn(TAU*t/4+j*.5+1)); OP=((40,22,16,14),(26,18,14,12))
    def leaves(f):
        for i,nm in enumerate(lv):
            s.mv(nm[0],lambda t,i=i:(24*(1-f(t,i)),0,0),scale=lambda t,i=i:max(.01,f(t,i))); [s.mv(n,lambda t,i=i,j=j:(16*(1-f(t,i))-1.5*sn(TAU*t/4+i+j),0,0)) for j,n in enumerate(nm[1:])]
    def petals(f):
        for nm,k,i in ps: [s.mv(n,lambda t,j=j,k=k,i=i:(-OP[k][j]*f(t,j,k,i),0,0)) for j,n in enumerate(nm)]
    L=3; s.clip('grow',L,24); s.mv('rise',pos=lambda t:(0,-(H+40)*(1-sm(0,2.2,t)) ,0)); [s.mv(n,lambda t,j=j:(7*sn(t*6-j*.8)*(1-sm(1.6,3,t)),0,8*sn(t*5-j*.7+1)*(1-sm(1.6,3,t)))) for j,n in enumerate(st)]
    s.mv('bud',scale=lambda t:.3+.7*sm(.9,2.9,t)+.06*sn(pi*clamp(0,1,(t-2.5)/.5))); leaves(lambda t,i:sm(.5+.3*i,2.1+.3*i,t)); petals(lambda t,j,k,i:-.16*(1-sm(1.5,3,t)))
    L=3; s.clip('open',L,30); petals(lambda t,j,k,i:sm(.1+k*.45+(3-j)*.12+i*.08,1.5+k*.45+(3-j)*.12+i*.08,t)+.06*sn(pi*clamp(0,1,(t-1.5-k*.45)/.7))); [s.mv(n,lambda t,j=j:sway(j,t)) for j,n in enumerate(st)]; leaves(lambda t,i:1)
    L=4; s.clip('idle',L,12); petals(lambda t,j,k,i:1+.03*sn(TAU*t/4+i*2+j*.5)); [s.mv(n,lambda t,j=j:sway(j,t)) for j,n in enumerate(st)]; leaves(lambda t,i:1); s.save(OUT)
DRY=ramp('2a1a12 4e3422 765238 9c7450 bc9870 d8c09c'); PET=ramp('2c1a1c 54303a 7c4a50 a06c68 c09488 dcc0ac'); BLK=ramp('0e0b0c 1e191a 322a2a 4a3e3a 685648 8a7460')
_B=W.B
def fracB(s,g,x,y,z,w,h,d,fn,infl=0,share=None):
    """소수 크기의 상자는 정수 칸으로 그리고 살짝 부풀리거나 줄여 맞춘다"""
    q=[max(1,int(k+.5)) for k in(w,h,d)]
    if q!=[w,h,d]: infl+=(min(w-q[0],d-q[2]) if w!=q[0] or d!=q[2] else 0)/2; x+=(w-q[0])/2; z+=(d-q[2])/2; w,h,d=q
    _B(s,g,x,y,z,w,h,d,fn,infl,share)
W.B=fracB
def spike(fire):
    """등 뒤에 돋는 큰 가시. 휘고 비틀린 여덟 마디. 나뭇결과 세로로 갈라진 틈, 들뜬 껍질, 곁가시, 뜯긴 잔뿌리, 감긴 마른 덩굴. 뾰족한 쪽이 +Y"""
    s=W('x',21); s.m.name='spike2' if fire else 'spike'; R=ramp('0c0a0c 181416 262022 38302e 50443e 6c5c50') if fire else ramp('24140f 40261a 604030 84604a a88466 ccac88'); VN=ramp('2c2a18 4c4828 706a3c 968c54') if not fire else CH
    segs=((8,9.4,0),(9,8.6,5),(9,7.6,4),(9,6.4,-6),(9,5.2,-6),(8,4,-5),(7,2.8,-4),(6,1.6,-3)); L=sum(q[0] for q in segs)
    def bark(par0,l,y0):
        def fn(x,y,z,nx,ny,nz,i,j):
            t=y/L; a=math.atan2(z,x)*3.2+y*.07; g=vn(a*1.9+20,y*.09); f=abs(vn(a*1.1+4,y*.055+7)-.5)
            if t>.93: return lit(EMB[2 if t<.96 else 3])
            if f<.022+.03*t: return lit(EMB[2 if f<.012+.02*t else 1])       # 틈 깊은 곳의 불씨
            if f<.05+.03*t: return R[0]                                          # 틈의 그늘
            v=1.0+2.9*g+.9*t+nx*.5+ny*.5-(1.1 if y-y0<1.2 and y0>1 else 0)+(.9 if 1.2<=y-y0<2.2 else 0)
            return sh(R,v,i,j)
        return fn
    par='b'; y=0
    for k,(l,w,b) in enumerate(segs):
        n=s.G(f's{k}',par,(0,y,0),(b,13,0)); f=bark(par,l,y); s.B(n,-w/2,y-.8,-w/2,w,l+.8,w,f,.01*k)
        if w>3: e=s.G(f'e{k}',n,(0,y,0),(0,45,0)); ww=w*.86; s.B(e,-ww/2,y-.6,-ww/2,ww,l+.6,ww,f,.004*k)
        if 1<=k<=5:   # 들뜬 껍질 조각과 휜 곁가시
            for a in range(2):
                q=s.G(f'p{k}{a}',n,(0,y+1.5+a*3,0),(0,a*180+k*77,0)); h=s.G(f'pp{k}{a}',q,(0,y+1.5+a*3,-w*.55),(-17-5*a,0,8*(1-2*a)))
                s.B(h,-w*.28,y+1.5+a*3,-w*.55-.6,max(2,w*.56),5,.8,lambda x,yy,z,nx,ny,nz,i,j,y1=y+6+a*3: None if yy>y1-1.2 and int(x*2+9)%2 else sh(R,3.2+nz*-.8+vn(x,yy*.3)*1.4,i,j))
            q=s.G(f't{k}',n,(0,y+4,0),(0,k*137+40,0)); u=s.G(f'u{k}',q,(0,y+4,-w*.45),(-62,0,0)); ln=7-k*.7; s.B(u,-1.3,y+3.4,-w*.45-1.3,2.6,ln*.55,2.6,lambda x,yy,z,nx,ny,nz,i,j: sh(R,2.6+nx*.6,i,j))
            u2=s.G(f'v{k}',u,(0,y+3.4+ln*.5,-w*.45),(24,0,0)); s.B(u2,-.7,y+3.2+ln*.5,-w*.45-.7,1.4,ln*.6,1.4,lambda x,yy,z,nx,ny,nz,i,j,y1=y+3.4+ln: lit(EMB[2]) if yy>y1-1 else sh(R,4,i,j))
        par=n; y+=l
    for i in range(9):   # 뜯겨 나온 잔뿌리
        a=i*40+7*(i%3); q=s.G(f'r{i}','b',(0,1,0),(0,a,0)); u=s.G(f'rr{i}',q,(0,1,-3.4),(-128-14*(i%3),0,10*sn(i))); s.B(u,-.6,1,-4,1.2,5+i%3*2,1.2,lambda x,yy,z,nx,ny,nz,i,j: sh(R,2.2+nx,i,j)); w_=s.G(f'rx{i}',u,(0,6+i%3*2,-3.4),(38,0,20*sn(i*2))); s.B(w_,-.4,5.6+i%3*2,-3.8,.8,4,.8,lambda x,yy,z,nx,ny,nz,i,j: sh(R,3.4,i,j))
    for i in range(15):   # 가시를 감고 오른 마른 덩굴
        yy=5+i*2.1; r=5.6-yy*.055; q=s.G(f'c{i}','b' if yy<8 else f's{1 if yy<17 else 2 if yy<26 else 3}',(0,yy,0),(0,i*41,0)); h=s.G(f'cc{i}',q,(0,yy,-r),(0,0,62)); s.B(h,-.7,yy-2.3,-r-.7,1.4,4.8,1.4,lambda x,y_,z,nx,ny,nz,a,b: sh(VN,1.4+ny*.8+nx*.4,a,b))
        if i in(3,8,12): s.blade(f'lf{i}',q,(0,yy,-r-.4),(-58,20,14),5,((4,0),(4,38),(2,30)),R[1:] if fire else ramp('4c3418 74501f 9c7434 c09c54 dcc488'),POINT,'torn',True)
    s.clip('idle',2,16); s.mv('b',lambda t:(.8*sn(TAU*t/2),0,.8*cs(TAU*t/2))); s.save(OUT)
def deadbloom(fire):
    """가시가 박힌 자리에서 피는 시든 꽃. 고개를 숙이고 있고, 주름진 꽃잎이 하나씩 떨어지며 바스러진다"""
    s=W('x',24); s.m.name='deadbloom2' if fire else 'deadbloom'
    ST=ramp('1c1816 302826 463a34 60524a') if fire else ramp('221c10 3a301c 544628 706038 8c7c4c'); LF=ramp('181214 2c2224 443634 5e4c44 7a6456') if fire else ramp('28180c 422a16 5e4222 7c5a30 987444 b0905c')
    A=ramp('1c0e10 38181a 5a2420 86321e b8501e e08438') if fire else ramp('2a1416 482428 683838 865048 a26c58 ba8c70'); B=ramp('100c0e 221a1c 362a2a 54403a 7a5a4a') if fire else ramp('20120c 3a2214 563820 74502f 926c42 ac885a')
    s.G('base','b',(0,0,0))
    for i in range(7):   # 뿌리가 땅을 비집고 나온다
        q=s.G(f'k{i}','base',(0,0,0),(0,i*51+8,0)); u=s.G(f'kk{i}',q,(0,.6,-1),(-74-6*(i%2),0,0)); l=6+i%3*2; s.B(u,-.9,0,-1.8,1.8,l,1.8,lambda x,y,z,nx,ny,nz,a,b: sh(ST,1.3+nx*.5+vn(x,y)*1.2,a,b))
    par='base'; y=0; st=[]
    for j,(l,b,c,w) in enumerate(((9,-7,5,3.4),(9,8,-9,3),(9,6,6,2.7),(8,-24,2,2.4),(6,-46,0,2.2),(5,-50,0,2.2))):   # 목이 앞으로 꺾인 줄기
        n=s.G(f't{j}',par,(0,y,0),(b,0,c)); s.B(n,-w/2,y-.5,-w/2,w,l+.8,w,lambda x,yy,z,nx,ny,nz,a,b,j=j: lit(EMB[1]) if fire and abs(vn(x*.8+z*.8+4,yy*.14)-.5)<.03 else sh(ST,1.1+nx*.6+2*vn(x*1.3+z,yy*.12)-(1 if int(yy)%7==0 else 0),a,b),.01*j); st.append(n)
        if j<4: q=s.G(f'h{j}',n,(0,y+4,0),(0,j*140,0)); u=s.G(f'hh{j}',q,(0,y+4,-w/2),(-60,0,0)); s.B(u,-.6,y+4,-w/2-.6,1.2,3.4,1.2,lambda x,yy,z,nx,ny,nz,a,b: sh(ST,3.4,a,b))
        par=n; y+=l
    lv=[s.blade(f'l{i}',f't{1 if i<3 else 2}',(0,10+i*2.4 if i<3 else 20,0),(-64-8*(i%2),128*i+30,0),7-i%2,((5,0),(6,-44),(5,-40),(3,30)),LF,POINT,'torn',True) for i in range(4)]
    s.G('head',par,(0,y,0),(-8,0,0)); s.ball('head',(0,y+1,0),2.8,lambda x,yy,z,nx,ny,nz,i,j: sh(ST,1.6+ny+vn(x,z)*1.2,i,j),4); ps=[]
    for i in range(6): s.blade(f'sp{i}','head',(0,y+1,0),(-118-9*(i%2),60*i+15,0),4,((4,0),(4,-24)),LF,POINT,'torn',True)
    CR=lambda t: ROUND(t)*(.82+.18*sn(t*17))
    for k,(m,w,sg,t0,RR) in enumerate(((8,10,((6,0),(6,-20),(5,-26),(3,40)),-82,B),(7,9,((5,0),(6,-10),(4,-28),(2,44)),-56,A),(5,7,((5,0),(4,6),(3,-20)),-28,A))):
        for i in range(m):
            if k==0 and i==5: continue   # 이미 한 장은 떨어졌다
            ps.append((s.blade(f'f{k}{i}','head',(0,y+2+k*.7,0),(t0+7*sn(i*2.3+k),360/m*i+k*23+6*sn(i*4),8*sn(i*3.1)),w-(i%3==1),sg,RR,CR,'petal',True,.3+k*.4,4.1,tip=B if RR is A else LF)[0],k,i,t0))
    s.ball('head',(0,y+4,0),2.7,lambda x,yy,z,nx,ny,nz,i,j: lit(EMB[2 if (i*3+j)%5 else 3]) if (i+j*2)%4==0 else sh(ramp('180e0a 30201a 4c3426 6c4c34'),1.2+ny+(i+j)%2,i,j),3)
    # 땅에서 비집고 나와 고개를 들었다가 떨구며 핀다
    s.clip('grow',2.2,24); s.mv('base',lambda t:(6*sn(t*7)*(1-sm(.4,1.9,t)),70*(1-sm(0,1.5,t)),0),scale=lambda t:max(.01,sm(0,1.2,t)))
    for j,n in enumerate(st): s.mv(n,lambda t,j=j:((26 if j>2 else 10)*(1-sm(.9+.08*j,1.7+.08*j,t))+(4*sn((t-1.7)*14)*(1-sm(1.7,2.2,t)) if t>1.7 else 0),0,0))
    s.mv('head',scale=lambda t:max(.05,.2+.8*sm(.5,1.3,t)))
    for n,k,i,t0 in ps: s.mv(n,lambda t,k=k,i=i,t0=t0:((-6-t0)*(1-sm(.85+k*.14+i*.03,1.6+k*.14+i*.03,t)),0,0))
    s.clip('idle',4,12); [s.mv(n,lambda t,j=j:(1.6*sn(TAU*t/4-j*.5),0,1.6*sn(TAU*t/4-j*.4+1))) for j,n in enumerate(st)]
    for n,k,i,t0 in ps: s.mv(n,lambda t,k=k,i=i:(4*sn(TAU*t/4+k+i),0,3*sn(TAU*t/2+i)))
    # 만개: 숙였던 고개를 들고 꽃잎을 활짝 젖힌다
    s.clip('open',1.6,20); [s.mv(n,lambda t,j=j:((0,-6,-4,20,40,44)[j]*sm(.05*j,.9+.05*j,t)+2*sn(t*9+j)*sm(.9,1.1,t)*(1-sm(1.2,1.6,t)),0,0)) for j,n in enumerate(st)]
    for n,q,i,t0 in ps: s.mv(n,lambda t,q=q,i=i:((-10,-24,-26)[q]*sm(.6+.03*i,1.2+.03*i,t),0,0))
    # 꽃잎이 차례로 꺾여 떨어지고, 줄기가 주저앉아 가루가 된다
    LW=3; s.clip('wither',LW,20); OR=sorted(range(len(ps)),key=lambda q:(ps[q][1],(ps[q][2]*5)%8))
    for r,q in enumerate(OR):
        n,k,i,t0=ps[q]; a=.05+r*.092; s.mv(n,lambda t,a=a:(-46*sm(a,a+.3,t),0,0),scale=lambda t,a=a:max(.01,1-sm(a+.26,a+.32,t)))
    for j,n in enumerate(st): s.mv(n,lambda t,j=j:((-10-6*(j>2))*sm(1.4+.05*j,2.5,t),0,7*sn(j*2)*sm(1.5,2.6,t)))
    s.mv('head',lambda t:(-20*sm(1.2,2.2,t),0,0),scale=lambda t:max(.01,1-sm(2.1,2.6,t))); s.mv('base',scale=lambda t:max(.01,1-sm(2.3,2.95,t)))
    s.save(OUT)
def wilt(fire):
    """정원을 에워싸고 선 커다란 마른 꽃잎. rise로 솟고, crumble로 끝부터 말리며 무너진다"""
    s=W('x',22); s.m.name='wilt2' if fire else 'wilt'; A,I=(BLK,ramp('3c1410 74200f b43c14 e06a20 f8a040 ffd880')) if fire else (PET,ramp('4c2c34 7c4c50 a87470 c89c8c e0c4ac f0e0c8'))
    segs=((14,-8),(16,-4),(16,6),(14,12),(12,18)); L=72; W_=46; par='b'; y=0; nm=[]; off=0
    for j,(l,b) in enumerate(segs):
        n=s.G(f'w{j}',par,(0,y,0),(b,0,0))
        for side in(-1,0,1):   # 세 폭으로 나눠 가운데가 우묵하게 휜다
            w=16; x0=side*15; g=s.G(f'w{j}_{side+1}',n,(side*7.5,y,0),(0,-side*24,0))
            def fn(f,ii,jj,wd,H,o=off,x0=x0,L=L,fire=fire):
                t=(o+H-1-jj+.5)/L; X=x0+(ii+.5-wd/2)*(1 if f=='south' else -1); hw=W_/2*min(1,.45+1.5*t)*math.sqrt(max(0,1-max(0,(t-.55)/.45)**2.2)); hw+=1.6*sn(t*40+x0)-1.2*(vn(t*14,x0*.3+(X>0)*7)>.62)*3; d=abs(X); e=hw-d
                if e<0: return None
                if t>.25 and vn(X*.22+9,t*11)>.80: return None
                R=I if f=='south' else A; vein=min(abs(X-k*(4+13*t)) for k in(-1.4,-.7,0,.7,1.4))
                if e<1.3: return lit(EMB[2 if vn(t*17,X*.2)>.45 else 1])
                if e<3.2: return BLK[1]
                if abs(vn(X*.16+4,t*9)-.5)<(.03 if fire else .012): return lit(EMB[2])
                return cl_(R,1.0+2.7*t+(1.1 if vein<.7 else 0)-(.7 if vn(X*.3,t*20)>.6 else 0))
            s.k+=1; s.m.C(f'c{s.k}',g,(side*7.5+side*0-w/2+side*7.5,y,0),(w,l,0),fn,.02)
        nm.append(n); par=n; y+=l; off+=l
    L2=1.8; s.clip('rise',L2,24); s.mv('b',pos=lambda t:(0,-80*(1-sm(0,1.2,t)),0)); [s.mv(n,lambda t,j=j:((44 if j else 0)*(1-sm(.5+.1*j,1.4+.1*j,t))*.7-3*sn(pi*clamp(0,1,(t-1.2)/.6)),0,0)) for j,n in enumerate(nm)]
    s.clip('idle',4,10); [s.mv(n,lambda t,j=j:(1.6*sn(TAU*t/4-j*.6),0,.8*sn(TAU*t/4-j*.4+1))) for j,n in enumerate(nm)]
    s.clip('crumble',1.6,24); [s.mv(n,lambda t,j=j:((62 if j else 38)*sm(.15*(4-j),.75+.15*(4-j),t),0,8*sn(j*2.1)*sm(.2,1.2,t)),scale=lambda t,j=j:max(.02,1-(.55 if j else .98)*sm(.45+(.1*(4-j) if j else .4),1.1+(.1*(4-j) if j else .45),t))) for j,n in enumerate(nm)]
    s.save(OUT)
def gflower(fire):
    """회복할 때 둘레에 돋는 꽃. 마른 줄기 위의 겹꽃이고 가운데에 불씨가 숨 쉰다"""
    s=W('x',23); s.m.name='gflower2' if fire else 'gflower'; R=ramp('5c1410 98240f d84814 f88024 ffb850 ffe8a0') if fire else ramp('6c3040 a04c5c cc7478 e89c90 f8c4a8 fff0d8')
    s.G('stem','b',(0,0,0)); p='stem'; y=0; st=[]
    for j,(b,c) in enumerate(((6,3),(-8,-4),(5,5))): n=s.G(f't{j}',p,(0,y,0),(b,0,c)); s.B(n,-1.5,y-.5,-1.5,3,9,3,lambda x,y,z,nx,ny,nz,i,jj: sh(ramp('2c3420 46502c 667040 8c9058'),1.2+nx*.5+(int(y)%4==0),i,jj),.01*j); st.append(n); p=n; y+=8
    lf=[s.blade(f'l{i}','stem',(0,2,0),(-46,130*i+20,0),8,((7,0),(8,-20),(6,-16)),ramp('2c3420 46502c 667040 8c9058 b0a868 d0c890'),POINT,'leaf',True) for i in range(3)]
    h=s.G('head',p,(0,y,0),(-14,0,0)); ps=[]
    for k,(m,w,sg,t0) in enumerate(((7,11,((6,0),(7,-14),(4,-18)),-78),(6,9,((5,0),(6,-12),(3,-14)),-50),(5,7,((5,0),(5,-8)),-26))):
        for i in range(m): ps.append((s.blade(f'f{k}{i}','head',(0,y+k*.7,0),(t0,360/m*i+k*26,0),w,sg,R,ROUND,'petal',True,.6+k*.5,4.9),k,t0))
    s.ball('head',(0,y+2.5,0),2.6,lambda x,y,z,nx,ny,nz,i,j: lit(EMB[3 if (i+j)%2 else 2]),3)
    s.clip('grow',2,24); s.mv('stem',lambda t:(10*sn(t*5)*(1-sm(.6,2,t)),120*(1-sm(0,1.4,t)),0),scale=lambda t:max(.01,sm(0,1.1,t)+.08*sn(pi*clamp(0,1,(t-.9)/.4)))); s.mv('head',scale=lambda t:max(.05,.25+.75*sm(.6,1.5,t)))
    for b,k,t0 in ps: n=b[0] if isinstance(b,(list,tuple)) else b; s.mv(n,lambda t,k=k,t0=t0:((-8-t0)*(1-sm(.8+k*.12,1.7+k*.12,t)),0,0))
    s.clip('idle',4,12); [s.mv(n,lambda t,j=j:(2.5*sn(TAU*t/4-j*.6),0,2*sn(TAU*t/4-j*.5+1))) for j,n in enumerate(st)]
    for b,k,t0 in ps: n=b[0] if isinstance(b,(list,tuple)) else b; s.mv(n,lambda t,k=k:(3*sn(TAU*t/4+k),0,0))
    s.save(OUT)
def bigleaf(fire):
    """싸움터를 감싸는 거대한 잎. close의 시간이 오므라든 정도다. 가장자리에 파리지옥 같은 가시가 있고 안쪽은 붉다"""
    s=W('x',24); s.m.name='bigleaf2' if fire else 'bigleaf'; A,I=(BLK,ramp('2c0a0c 58120e 8c2410 c44414 f08028 ffc868')) if fire else (ramp('2c2a18 484626 686438 8a8048 aa9a60 ccbc84'),ramp('3c1418 642028 8c3438 b0504c cc7864 e8ac88'))
    N=9; l=19; L=N*l; W_=92; par='b'; y=0; nm=[]; OPENA=(-34,-3,-4,-5,-6,-6,-6,-6,-6); SHUT=(-3,9,12,14,14,14,14,13,10)
    hwf=lambda t: W_/2*min(1,.62+.9*t)*math.sqrt(max(0,1-max(0,(t-.42)/.58)**2.1))
    for j in range(N):
        n=s.G(f'w{j}',par,(0,y,0),(0,0,0)); o=j*l
        for side in(-1,0,1):
            w=32; g=s.G(f'w{j}_{side+1}',n,(side*15,y,0),(0,-side*20,0)); cx=side*30
            def fn(f,ii,jj,wd,H,o=o,cx=cx):
                t=(o+H-1-jj+.5)/L; X=cx+(ii+.5-wd/2)*(1 if f=='south' else -1); hw=hwf(t)+1.5*sn(t*60)-(2.5 if vn(t*22,3+(X>0)*7)>.7 else 0); d=abs(X); e=hw-d
                if e<0: return None
                ins=f=='south'; R=I if ins else A; rib=abs((o+H-1-jj)-d*.62)%13
                if e<1.5: return lit(EMB[2 if vn(t*25,X*.1)>.5 else 1]) if (fire or vn(t*12,X*.05+3)>.5) else cl_(R,.4)
                if d<2.2: return cl_(R,4.4-(d>1.2)) if not(ins and vn(t*19,1)>.6) else lit(EMB[1])
                if rib<1.2: return lit(EMB[1]) if vn(t*14,d*.08)>(.52 if fire else .74) else cl_(R,3.8)
                if fire and abs(vn(X*.1,t*13)-.5)<.02: return lit(EMB[2])
                return cl_(R,1.2+1.7*t+(.8 if rib<4 else 0)-(.6 if rib>9 else 0)+(vn(X*.16,t*24)-.5)*2.2-(1 if e<4 else 0))
            s.k+=1; s.m.C(f'c{s.k}',g,(cx-w/2,y,0),(w,l,0),fn,.02)
        if j>1:
            for sd in(-1,1):
                for q in(0,1):
                    t=(o+4+q*9)/L; hw=hwf(t); x0=sd*(hw*.93); z0=abs(x0)*.22
                    if hw<8: continue
                    g=s.G(f't{j}{sd+1}{q}',n,(x0,y+4+q*9,z0),(62,0,-sd*30)); s.B(g,x0-1.5,y+4+q*9,z0-1.5,3,9,3,lambda x,y,z,*k: cl_(ramp('5c4a30 8c7850 bca878 e4d8b0'),1.5+k[0]*.5)); s.B(g,x0-1,y+13+q*9,z0-1,2,6,2,lambda x,y,z,*k: cl_(ramp('8c7850 bca878 e4d8b0 fff4d8'),2+k[0]*.5)); s.B(g,x0-.5,y+19+q*9,z0-.5,1,4,1,lambda *k: lit(EMB[2]))
        nm.append(n); par=n; y+=l
    s.clip('close',10,8); [s.mv(n,lambda t,j=j:(OPENA[j]+(SHUT[j]-OPENA[j])*sm(0,1,clamp(0,1,t/10*1.18-.02*j)) ,0,0)) for j,n in enumerate(nm)]; s.save(OUT)
def twinseed(fire):
    """던지는 씨앗. 분홍과 보라가 나선으로 섞이고 가운데가 빛난다. 불씨 판은 숯과 주황"""
    s=W('x',13); s.m.name='twinseed'+('2' if fire else ''); A,B=(ramp('241c18 40342c 645040 8c7058'),ramp('b83410 f06c1c ffa83c ffe088')) if fire else (ramp('b8387c ee70ac ffa8cc ffe0ee'),ramp('4c2488 7c48c4 ac80ec dcc0ff'))
    def fn(x,y,z,nx,ny,nz,i,j):
        q=(math.atan2(x,z)/TAU*2+y*.13)%1; e=min(abs(q-.5),q,1-q); rp=A if q<.5 else B; c=cl_(rp,1.5+ny*.7+(y-5)*.12); return lit(cl_(EMB if fire else GD,3)) if e<.045 else lit(c) if (q>=.5)==bool(fire) and fire else c
    s.G('core','b',(0,6,0)); s.ball('core',(0,6,0),4,fn,6); s.B('core',-1,11,-1,2,3,2,lambda *k: lit(GD[3])); [s.blade(f'w{q}','core',(0,12.5,0),(-40,120*q,0),4,((4,0),(4,-24)),A,ROUND,'petal',True) for q in range(3)]
    s.clip('idle',1,24); s.mv('core',lambda t:(0,360*t,0),scale=lambda t:1+.06*sn(TAU*t)); s.save(OUT)
cl_=lambda r,v: r[int(clamp(0,len(r)-1,round(v)))]
DP=ramp('241814 3e2a22 5e4234 80604a a48266 c8ac8a'); DL=ramp('1c1a12 302c1e 4a442e 6a6244 8a8060 aca27e')
def sear(src,dst):
    """바싹 마른 식물로 바꾼다. 붉거나 밝은 곳은 마른 꽃잎색, 나머지는 마른 줄기색. 불씨는 뜯긴 가장자리에 드문드문 남는다"""
    from PIL import Image as I
    m=json.load(open(f'{OUT}/{src}.json')); im=lambda q: I.open(f'{OUT}/{q}' if not q.startswith('data:') else io.BytesIO(base64.b64decode(q.split(',')[1]))).convert('RGBA'); t=im(m['tex']); g=im(m['glow']); P,Q=t.load(),g.load(); A={(x,y) for y in range(t.height) for x in range(t.width) if P[x,y][3]}
    new={}
    for x,y in A:
        r_,gg,b,a=P[x,y]; l=(r_*.35+gg*.5+b*.15)/255; n=vn(x*.35,y*.35); edge=sum((x+i,y+j) not in A for i,j in((1,0),(-1,0),(0,1),(0,-1))); red=r_>gg*1.05
        rp=DP if red or Q[x,y][3] else DL; v=1+3.6*l+.9*(n-.5)-(1.3 if edge else 0)
        if Q[x,y][3]: v=2+2*n
        c=rp[int(clamp(0,5,round(v)))]; gl=0
        if edge and vn(x*.16+7,y*.16)>.66: c=EMB[1 if n<.6 else 2]; gl=255
        elif edge and vn(x*.16+7,y*.16)>.56: c=rgb('#1c1412')
        new[x,y]=(c[:3]+(a,),gl)
    for k,(c,gl) in new.items(): P[k]=c; Q[k]=c[:3]+(255,) if gl else (0,0,0,0)
    uri=lambda i:(lambda o:(i.save(o,'PNG'),'data:image/png;base64,'+base64.b64encode(o.getvalue()).decode())[1])(io.BytesIO()); m['tex'],m['glow']=uri(t),uri(g); json.dump(m,open(f'{OUT}/{dst}.json','w'),separators=(',',':'))
SEARS=(('thorngrow','dry_thorn'),('whiplink','dry_link'),('fallflower0','dry_flower'),('vinecoil','dry_coil'),('rootpost','dry_post'),('emberfly','dry_fly'))
if __name__=='__main__':
    if 'sear' in sys.argv: [sear(*q) for q in SEARS]; sys.exit()
    if 'husk' in sys.argv: husk(); husk(1); twinseed(0); twinseed(1); sys.exit()
    if 'spike' in sys.argv: [f(q) for q in(0,1) for f in(spike,deadbloom)]; sys.exit()
    if 'garden' in sys.argv: [f(q) for q in(0,1) for f in(spike,wilt,gflower)]; sys.exit()
    if 'bigleaf' in sys.argv: bigleaf(0); bigleaf(1); sys.exit()
    if 'stalk' in sys.argv: stalk(0); stalk(1); sys.exit()
    if 'fly' in sys.argv: fly(); sys.exit()
    if 'grown' in sys.argv: [grown(f,a) for f in(0,1) for a in(0,1)]; sys.exit()
    sprout(0); sprout(1)
    for f in(0,1):
        for st in(2,3,4): baby(f,st)
        small(f,'tot'); small(f,'bud'); grown(f,0); grown(f,1)
    fly()
    if 'baby' in sys.argv: sys.exit()
    for a,b in(('thorngrow','emberthorn'),('whiplink','emberlink'),('fallflower0','emberflower'),('walker_melon','burn_melon'),('walker_trap','burn_trap'),('walker_vine','burn_vine')): burn(a,b)
