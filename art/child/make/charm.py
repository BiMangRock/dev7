"""이쁜 꽃 무희 (다시 만든 모델). 실행: python3 charm.py <결과 폴더>
점무늬를 없앤 매끈한 꽃잎 칠, 종 모양으로 흐르는 긴 꽃잎 드레스, 큰 눈, 길게 물결치는 꽃잎 머리, 얇은 나비 날개.
동작: walk(왈츠) · idle(쉬기) · act(홀리기: 인사 → 한 바퀴 돌기 → 손 키스)"""
import sys
import walkkit
walkkit.BAY=((0,0),(0,0))   # 이 모델은 색 단계를 점무늬 없이 또렷하게 나눈다
from walkers import *
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'
P1=ramp('9c1c5c cc3878 ec5c98 fc88b4 ffb0cc ffd0e0 fff0f5'); P2=ramp('b03070 dc5490 f884b0 ffacca ffcfe0 ffe8f0 fffafc'); RIM=ramp('c43c7c e86ca0 f490b8'); HR=ramp('8c1c60 b83478 dc5494 f47cb0 ffa8cc ffd0e4'); SK=ramp('e09ca4 f8c4c0 ffdcd4 ffeae2 fff6f0'); CO=ramp('0c3c34 185c48 2c8460 54b07c 98dca4 dcf8d0'); GD=ramp('a86410 dc9820 fcc83c ffe884 fffbd8')
smo=lambda rp,v: sh(rp,v,0,0)
def petal(s,n,parent,at,rot,W_,segs,rp,shape=ROUND,lo=.6,hi=5.6,up=True,infl=.04,share=None,rim=True,dew=False,vein=True,strands=False):
    """안쪽이 짙고 끝으로 갈수록 희어지는 꽃잎. 분홍 테두리와 옅은 결이 있다"""
    x,y,z=at; L=sum(q[0] for q in segs); off=0; par=parent; names=[]; RM=RIM
    for j,q in enumerate(segs):
        l=q[0]; nn=n if j==0 else f'{n}_{j}'; yy=y+off if up else y-off; s.G(nn,par,(x,yy,z),rot if j==0 else (q[1],0,q[2] if len(q)>2 else 0))
        def fn(f,i,jj,w,h,o0=off):
            y2=(h-1-jj) if up else jj; t=(o0+y2+.5)/L; X=(i+.5-w/2)*(1 if f=='north' else -1); d=abs(X); hw=shape(t)*W_/2
            if d>hw: return None
            v=lo+(hi-lo)*t**.85
            if rim and (hw-d<1 or t>1-1.1/L) and t>.12: return smo(RM,2.6*t+(-.5 if f=='south' else .2))
            if dew and t>.8 and d<.8 and int(o0+y2)%3==0: return lit(GD[4])
            if vein and W_>5: v+=.55 if d<.8 else -.55*(1-t*.7) if abs(d-hw*.5)<.5 else 0
            if strands:   # 가늘게 흐르는 머릿결과 가장자리 그늘
                v+=1.1*sn(X*2.1+(o0+y2)*.16)+(.9 if .2<t<.34 and abs(X*2-1)<w-3 else 0)-(1.2 if hw-d<1 else 0)+(1 if t>.86 else 0)
            return smo(rp,v-(.6 if f=='south' else 0))
        s.k+=1; s.m.C(f'c{s.k}',nn,(x-W_/2,yy if up else yy-l,z),(W_,l,0),fn,infl-j*.012,share and f'{share}{j}'); par=nn; off+=l; names.append(nn)
    return names
def bloom(s,n,parent,at,rot,rings,cs_=2,share='bl',rp=P2):
    s.G(n,parent,at,rot); x,y,z=at
    for k,(q,w,l,t) in enumerate(rings):
        for i in range(q): a=s.G(f'{n}z{k}_{i}',n,(x,y,z-k*.4),(0,0,360/q*i+k*180/q)); petal(s,f'{n}p{k}_{i}',a,(x,y+cs_*.3,z-k*.4),(t,0,0),w,[(l,0)],rp,ROUND,.8+k*.3,5.4,True,.03,f'{share}{k}',l>4)
    s.B(n,x-cs_/2,y-cs_/2,z-cs_*.9,cs_,cs_,cs_,lambda *q:lit(GD[3+(q[6]+q[7])%2]),0,share+'c')
def charm():
    s=W('charm',11); polar=lambda r,a:(-r*sn(rad(a)),-r*cs(rad(a)))
    skin=lambda x,y,z,nx,ny,nz,i,j: smo(SK,3+(nz<0)*.4-(ny<0)*1.2-(nx!=0)*.5)
    s.G('hip','b',(0,38,0)); LL=(16,14.6)
    # 다리는 매끈한 분홍 줄기, 발끝은 꽃봉오리 구두
    for q,n in((-1,'l'),(1,'r')):
        x=q*2.4; stem=lambda x_,y,z,nx,ny,nz,i,j: smo(P2,2.4+(nz<0)*1+ny-.5*(int(math.floor(y))%6==0))
        s.G('th'+n,'b',(x,35,0)); s.B('th'+n,x-1.5,18.6,-1.5,3,17,3,stem); s.G('kn'+n,'th'+n,(x,19,0)); s.B('kn'+n,x-1.5,7,-1.5,3,12,3,stem); s.B('kn'+n,x-1,4,-1,2,4,2,stem); s.G('ft'+n,'kn'+n,(x,4.4,0)); s.B('ft'+n,x-1.5,1,-2.5,3,3,4,lambda x_,y,z,nx,ny,nz,i,j: smo(P1,1.8+ny+(nz<0))); s.B('ft'+n,x-1,0,-5.5,2,2,4,lambda x_,y,z,nx,ny,nz,i,j: smo(P1,1.4+ny)); 
        for i in range(4): petal(s,f'an{n}{i}','ft'+n,(x+polar(1.2,90*i+45)[0],4,polar(1.2,90*i+45)[1]),(-38,90*i+45,0),4,[(4,0)],P2,TEAR,2,5,True,.03,'an')
    # 가는 허리와 잎으로 감싼 몸통
    cor=lambda x,y,z,nx,ny,nz,i,j: lit(GD[3]) if nz<0 and abs(x)<.6 and int(math.floor(y))%3==0 else smo(CO,1.3+1.9*max(0,1-abs(x)/4.5)*(nz<0)+.8*(ny>0)+(.8 if abs((abs(x)*1.3+y)%4-2)<.5 else 0))
    s.B('hip',-3.5,36,-3,7,4,6,cor); s.G('to','hip',(0,40,0)); s.B('to',-2.5,39,-2,5,5,4,cor); s.B('to',-3.5,43,-2.5,7,5,5,cor); s.B('to',-3.5,48,-2,7,2,4,skin); s.B('to',-1,49.5,-1,2,5,2,skin)
    for i in range(8): a=45*i+22; x,z=polar(2.9,a); petal(s,f'co{i}','to',(x*1.25,47,z),(-34,a,0),5,[(4,0),(2,-30)],P2,ROUND,1.6,5.4,True,.03,'co')
    bloom(s,'br','to',(0,47,-3.4),(-10,0,0),((5,3,4,34),(5,2,3,58)),1,'br')
    # 드레스: 짙은 속치마에서 흰 겉치마까지, 종 모양으로 흐르고 끝이 살짝 말려 올라간다
    sk=[]
    for k,(n,w,segs,t,rp,lo,hi) in enumerate(((10,12,((12,0),(11,5),(8,14)),-164,P1,.4,3.6),(10,13,((11,0),(10,7),(6,20)),-154,P2,1,5.6),(10,11,((9,0),(8,9),(5,24)),-141,P2,.6,5.7),(8,10,((7,0),(6,11),(4,28)),-127,P2,.2,5.4),(8,7,((5,0),(4,18)),-112,P1,.2,4))):
        for i in range(n): a=360/n*i+k*18; x,z=polar(2.4+k*.15,a); sk.append((petal(s,f'sk{k}_{i}','hip',(x,37+k*.8,z),(t,a,0),w,segs,rp,ROUND,lo,hi,True,.05,f'sk{k}',dew=k in(1,3)),i,k))
    for i in range(8): a=45*i; x,z=polar(2.8,a); sk.append((s.blade(f'sk5_{i}','hip',(x,41,z),(-128,a,0),4,[(5,0),(4,26)],CO,POINT,'leaf',True,1,4.4,share='sk5'),i,5))
    # 얼굴: 큰 눈, 긴 속눈썹, 볼의 홍조
    s.G('hd','to',(0,54,0)); hy=60
    F=['..............',
       '..............',
       '.KKKK....KKKK.',
       'KKdddK..KdddKK',
       '..dWpk..kpWd..',
       '..dppk..kppd..',
       '..kbbk..kbbk..',
       '...bb....bb...',
       '.RR........RR.',
       '......mm......',
       '..............','..............']
    fc=eyes(F,dict(K=rgb('#4c1038'),d=rgb('#8c1c6c'),W=lit(rgb('#ffffff')),p=lit(rgb('#e83c98')),k=rgb('#b02878'),b=lit(rgb('#ff9cd0')),R=rgb('#ffa8b0'),m=rgb('#d84870')),7,hy+6)
    def face(x,y,z,nx,ny,nz,i,j): return (fc(x,y) if nz<0 else None) or smo(SK,3.3-(abs(x)>6)*.8-(y<hy-5)*.7-(nx!=0)*.5)
    s.B('hd',-7,hy-5,-6,14,11,12,face); s.B('hd',-6,hy-6,-5,12,12,10,lambda *q: smo(SK,2.2),-.02); s.B('hd',-7,hy-6,-5.94,14,0+1,0+1,lambda x,y,z,nx,ny,nz,i,j: smo(SK,2.4) if abs(x)<5 else None,-.02)
    # 머리카락: 결이 흐르는 정수리, 가르마 앞머리, 허리까지 물결치는 꽃잎 가닥
    strand=lambda x,y,z,nx,ny,nz,i,j: smo(HR,2.2+1.5*max(0,(y-hy)/9)+.9*sn((x if nz else z)*1.5+y*.18)-(.8 if ny<0 else 0)) 
    s.B('hd',-8,hy+3,-6.5,16,5,14,lambda x,y,z,nx,ny,nz,i,j: None if ny<0 or (nz<0 and y<hy+4+abs(x)*.0) else strand(x,y,z,nx,ny,nz,i,j)); s.B('hd',-7,hy+7,-5.5,14,3,12,strand); s.B('hd',-5,hy+9,-4,10,2,9,strand); s.B('hd',-8,hy-7,-1,16,11,9,lambda x,y,z,nx,ny,nz,i,j: None if ny>0 or nz<0 else strand(x,y,z,nx,ny,nz,i,j)); s.B('hd',-7,hy-9,1,14,16,8,strand)
    hair=[]; LK=lambda t: min(1,.7+.5*sm(0,.3,t))*(1-.75*max(0,(t-.72)/.28)**1.6)
    def lock(n,at,rot,w,segs,share,k,lo=1,hi=4.8): hair.append((petal(s,n,'hd',at,rot,w,segs,HR,LK,lo,hi,False,.04,share,False,vein=False,strands=True),k))
    for i,(x,L,rz,w) in enumerate(((-5.4,8,-14,5),(-2.6,5,-24,5),(1.2,4,16,5),(4.2,6,16,5),(6.6,9,8,4))): s.G(f'bz{i}','hd',(x,hy+8,-6.4)); hair.append((petal(s,f'bg{i}',f'bz{i}',(x,hy+8,-6.5-.12*i),(6,0,rz),w,((3,0),(L-3,-8)),HR,LK,2.2,4.6,False,.03,f'bg{L}{w}',False,vein=False,strands=True),i*.7))
    for q in(-1,1):
        lock(f'hs{q}',(q*7,hy+4,-5),(4,-q*18,q*5),4,((9,0),(10,-3),(9,4),(7,8)),'hs',q); lock(f'ht_{q}',(q*8,hy+3,-1),(2,-q*70,q*4),6,((11,0),(11,-4),(10,5),(7,9)),'hq',q+1); lock(f'hu{q}',(q*7.4,hy+3,4),(4,-q*112,q*3),7,((12,0),(12,-4),(11,6),(8,12)),'hu',q+2)
    for i in range(3): lock(f'hb{i}',((i-1)*5,hy+4,8.4+(i==1)*.5),(5,180-(i-1)*14,0),8,((13,0),(13,-4),(12,6),(9,14)),'hb',i+3)
    # 꽃관: 작은 꽃을 이은 띠와 한쪽의 큰 작약, 금빛 수술 더듬이
    for i,a in enumerate((-62,-31,0,31,62)): x=7.2*sn(rad(a)); bloom(s,f'cr{i}','hd',(x,hy+9.4-abs(a)*.02,-6.6*cs(rad(a))+.6),(16,-a,0),((5,4,3,16),(5,2,2,48)),1,'cr',P2 if i%2 else P1)
    bloom(s,'hat','hd',(-7.8,hy+9.4,-1),(24,52,8),((7,6,6,10),(6,5,5,34),(5,4,4,60)),2,'hat')
    for i,a in enumerate((-15,-75,-140)): g=s.G(f'hz{i}','hat',(-7.8,hy+9.4,-.6),(0,0,-a)); s.blade(f'hl{i}',g,(-7.8,hy+12.6,-.4),(8,0,0),5,[(7,0)],CO,POINT,share='hl')
    ant=[]
    for q in(-1,1): ant.append((s.chain(f'at{q}','hd',(q*2.6,hy+10,-3),[(5,0,0),(5,16,-q*14),(4,22,-q*20),(3,30,-q*26)],[1,1,1,2],lambda *z:lit(GD[4]) if z[1]>hy+24 else smo(GD,1.8),(18,0,-q*20),False) or [f'at{q}'],q))
    # 날개: 위는 크고 뾰족하게, 아래는 꼬리가 달린 나비 날개
    WG=ramp('a02c78 dc5ca0 f898c8 ffc4e0 ffe4f2 fffafd')
    def wing(top,q):
        def f(x,y,z,nx,ny,nz,i,j):
            u=abs(x); v=(y-46) if top else (45-y); a=math.atan2(v,u); r=math.hypot(u,v)
            R_=(32-13*abs(a-.72)**1.4*1.5-1.0*sn(a*14)) if top else (22+7*math.exp(-((a-1.12)/.17)**2)-7*abs(a-.75)+1.0*sn(a*12))
            if v<-1.5 or r>R_: return None
            t=r/R_; e=R_-r
            if e<1.3: return smo(WG,.1)
            if e<4: return lit(WG[5]) if int(a*16)%3==0 and 1.8<e<3.6 else smo(WG,1.1)
            if abs(((a*5.2+.12)%1)-.12)*r/5.2<.62: return smo(WG,3.4-2.2*t)      # 부챗살 맥
            d=abs(t-.6); 
            if d*R_<.6 and int(a*5.2+.12)%2==0: return smo(WG,2.4)
            return smo(WG,5.4-3.2*t+(.4 if a>.8 else 0))
        return f
    for q in(-1,1):
        s.G(f'wa{q}','to',(q*1.2,46,3),(0,-q*24,0)); s.B(f'wa{q}',0 if q>0 else -32,44,3,32,32,0,wing(True,q)); s.G(f'wb{q}','to',(q*1.2,45,3.6),(0,-q*32,0)); s.B(f'wb{q}',0 if q>0 else -30,15,3.6,30,31,0,wing(False,q))
        n='l' if q<0 else 'r'; X=q*4.4; s.G('ua'+n,'to',(X,49,0)); s.B('ua'+n,X-1,38,-1,2,12,2,skin)
        for i in range(5): a=72*i+36; x,z=polar(.8,a); petal(s,f'sl{n}{i}','ua'+n,(X+x,50.4,z),(-128,a,0),5,[(4,0),(3,26)],P2,ROUND,1.4,5.2,True,.03,'slv')
        s.G('fa'+n,'ua'+n,(X,38.4,0)); s.B('fa'+n,X-1,28,-1,2,11,2,skin,-.05); s.B('fa'+n,X-1,25.4,-1,2,3,2,skin,-.18)
        for i in range(6): a=60*i; x,z=polar(.9,a); petal(s,f'cf{n}{i}','fa'+n,(X+x,33,z),(-158,a,0),4,[(5,0),(4,22)],P2,ROUND,1,5.4,True,.03,'cuf')   # 나팔꽃 소매
    # 둘레를 도는 하트: 속이 찬 입체. 테두리는 짙은 산호색, 볼록한 면은 두 겹으로 솟고 왼쪽 위가 빛난다
    H=['.oo.oo.','oppoppo','opwpppo','opppppo','.opppo.','..opo..','...o...']; HN=6
    for i in range(HN):
        g=s.G(f'ht{i}','root',(0,0,0))
        def hf(x,y,z,nx,ny,nz,i_,j_,big=False):
            a,b=int(3.5-x if nz>0 else x+3.5),int(3.5-y); a=min(6,max(0,a)); b=min(6,max(0,b)); k=H[b][a]
            if k=='.': return None
            if big and k=='o': return None
            if not nz: return lit(rgb('#b81c48')) if ny<=0 else lit(rgb('#ff7898'))
            return lit(rgb({'o':'#d02858','p':'#ff4c78' if b<4 else '#f43868','w':'#ffffff'}[k]))
        for y0,row in enumerate(H):
            x0=row.find('o'); x1=row.rfind('o')+1
            spans=[(x0,x1)] if y0 else [(1,3),(4,6)]
            for a,b in spans: s.B(g,a-3.5,2.5-y0,-1,b-a,1,2,hf,0,f'hta{y0}{a}'); 
            if row.count('p')+row.count('w'):
                xs=[k for k,v in enumerate(row) if v in 'pw']; runs=[]; 
                for k in xs:
                    if runs and runs[-1][1]==k: runs[-1][1]=k+1
                    else: runs.append([k,k+1])
                for a,b in runs: s.B(g,a-3.5,2.5-y0,-1.6,b-a,1,3.2 if 0 else 3,lambda *z: hf(*z,big=True),0,f'htb{y0}{a}')
    go=motes(s,14,GD,24,58,1,6,1)
    # ---- 움직임 ----
    def common(T,k,a,flare=lambda t:0,flap=2):
        for nn,i,z in sk:
            for j,b in enumerate(nn): s.mv(b,lambda t,i=i,j=j,z=z:((flare(t)*(1-.1*abs(z-1)) if j==0 else flare(t)*.35)+a*(1.6+2.2*j)*sn(k*TAU*t/T-j*.9+i*TAU/5+z*.6),0,a*.8*j*sn(k*TAU*t/T-j+i)))
        for nn,i in hair:
            for j,b in enumerate(nn): s.mv(b,lambda t,i=i,j=j,nn=nn:(-flare(t)*.5*(j<2)*(len(nn)>2)+a*(1+2.6*j)*sn(k*TAU*t/T-j*.8+i)*(1 if len(nn)>2 else .35),0,a*(.6+1.7*j)*sn(k*TAU*t/T-j*.7+i*2)*(1 if len(nn)>2 else .35)))
        for q in(-1,1): fl=max(flap,k); s.mv(f'wa{q}',lambda t,q=q:(0,q*(20*sn(TAU*t/T*fl)-8),q*3*sn(TAU*t/T*fl-.5))); s.mv(f'wb{q}',lambda t,q=q:(0,q*(15*sn(TAU*t/T*fl-.7)-6),0))
        for nn,q in ant: [s.mv(b,lambda t,j=j,q=q:(3*sn(TAU*t/T*2-j*.8),0,q*2.5*sn(TAU*t/T*2-j))) for j,b in enumerate(nn)]
        go(1)
    def hearts(T,r=25):
        for i in range(HN): u=lambda t,i=i:(t/T+i/HN)%1; s.mv(f'ht{i}',lambda t,i=i:(0,TAU*0+30*sn(TAU*t/T+i),10*sn(TAU*t/T*2+i)),lambda t,u=u,i=i:((r-7*u(t))*cs(TAU*(i*.38+u(t)*.6)),24+56*u(t),(r-7*u(t))*sn(TAU*(i*.38+u(t)*.6))),lambda t,u=u,i=i:max(.01,(.85+.45*(i%3)/2)*sn(pi*u(t))))
    def legs(f,by):
        for n in'lr': A=lambda t,n=n:ik(f(n,t)[0],30.6+by(t)-f(n,t)[1],*LL,1); s.mv('th'+n,lambda t,A=A,n=n:(A(t)[0],0,(1 if n=='r' else -1)*(f(n,t)[2] if len(f(n,t))>2 else 0))); s.mv('kn'+n,lambda t,A=A:(A(t)[1]-A(t)[0],0,0)); s.mv('ft'+n,lambda t,A=A,n=n:(-A(t)[1]*.8-f(n,t)[1]*4-12,0,0))
    # 왈츠: 하나 둘 셋에 맞춰 솟고 가라앉으며 돈다. 몸, 머리, 팔, 치마 순서로 조금씩 늦게 따라온다
    T=3.6; s.clip('walk',T,24); by=lambda t:1.5*sn(3*TAU*t/T-.6)-.6; spin=lambda t:360*(t/T-sn(TAU*t/T)/TAU*.7)
    legs(lambda n,t:(2*sn(3*TAU*t/T),1.4*max(0,sn(3*TAU*t/T))) if n=='l' else (-6-5*sn(TAU*t/T),9+5*sn(TAU*t/T-1),6),by); s.mv('b',lambda t:(0,spin(t),0)); s.mv('hip',lambda t:(0,0,4*sn(TAU*t/T)),lambda t:(0,by(t),0)); s.mv('to',lambda t:(5+3*sn(TAU*t/T),0,-9*sn(TAU*t/T-.5))); s.mv('hd',lambda t:(7,-16*sn(TAU*t/T-.9),10*sn(TAU*t/T-.8)))
    s.mv('ual',lambda t:(24,0,-108-20*sn(TAU*t/T-.4))); s.mv('fal',lambda t:(16+12*sn(TAU*t/T-.9),0,-24-8*sn(TAU*t/T-1.2))); s.mv('uar',lambda t:(20,0,88+22*sn(TAU*t/T-.4))); s.mv('far',lambda t:(24+12*sn(TAU*t/T-1),0,18)); common(T,3,1,lambda t:7+6*sn(TAU*t/T-pi/2)); hearts(T)
    T=4.8; s.clip('idle',T,14); by=lambda t:-.4+.5*sn(TAU*t/T*2); legs(lambda n,t:(0,0) if n=='l' else (-5,2.4,3),by); s.mv('hip',lambda t:(0,7*sn(TAU*t/T),3*sn(TAU*t/T)),lambda t:(0,by(t),0)); s.mv('to',lambda t:(1.5*sn(TAU*t/T*2),0,-5*sn(TAU*t/T-.4))); s.mv('hd',lambda t:(3+2*sn(TAU*t/T*2),-6*sn(TAU*t/T),8*sn(TAU*t/T-.8))); s.mv('ual',lambda t:(18+4*sn(TAU*t/T),0,-40-6*sn(TAU*t/T-.5))); s.mv('fal',lambda t:(26+6*sn(TAU*t/T-.8),0,-24+8*sn(TAU*t/T-1))); s.mv('uar',lambda t:(12,0,64+8*sn(TAU*t/T-.6))); s.mv('far',lambda t:(20,0,30+8*sn(TAU*t/T-1.1))); common(T,2,.75); hearts(T)
    # 홀리기: 0~0.7 인사, 0.7~1.7 한 바퀴, 1.7~2.2 손끝을 입술에, 2.3 손을 뻗으며 하트를 날린다
    T=3.8; s.clip('act',T,24); c=ez((0,0),(.45,1),(.65,1),(1,0),(T,0)); sp=lambda t:360*sm(.65,1.75,t); wd=ez((0,0),(.6,0),(1,1),(1.5,1),(1.85,0),(T,0)); k=ez((0,0),(1.6,0),(2,1),(2.2,1),(2.42,2),(3,2),(T,0)); C_=lambda t:c(t)[0]; D_=lambda t:wd(t)[0]; Kx=lambda t:min(1,k(t)[0]); Ky=lambda t:max(0,k(t)[0]-1); KA=lambda t:Kx(t)*(1-Ky(t)); by=lambda t:-.4-7*C_(t)+2.4*D_(t)
    legs(lambda n,t:(3*C_(t),0) if n=='l' else (-5-8*C_(t),2.4+5*D_(t),3+4*D_(t)),by); s.mv('b',lambda t:(0,sp(t),0)); s.mv('hip',pos=lambda t:(0,by(t),0)); s.mv('to',lambda t:(-18*C_(t)-7*Ky(t)+5*D_(t),0,0)); s.mv('hd',lambda t:(-10*C_(t)+4*KA(t)+3,0,9*KA(t)+5*Ky(t)))
    s.mv('ual',lambda t:(18-10*C_(t)+42*KA(t)+62*Ky(t),0,-40-36*C_(t)-60*D_(t)+34*KA(t)+26*Ky(t))); s.mv('fal',lambda t:(26-10*C_(t)+92*KA(t)-16*Ky(t),0,-24*(1-Kx(t))+30*KA(t))); s.mv('uar',lambda t:(12,0,64+26*C_(t)+40*D_(t)-14*Ky(t))); s.mv('far',lambda t:(20,0,30-18*C_(t)))
    common(T,4,1,lambda t:6*C_(t)+17*D_(t)); hearts(T); v=lambda t:clamp(0,1,(t-2.36)/1.2)
    s.mv('ht0',lambda t:(0,0,8*sn(v(t)*14)),lambda t:(-4*(1-v(t)),58+4*sn(v(t)*8)-16*v(t)**2,-14-70*v(t)),lambda t:.01 if t<2.36 or t>3.54 else (.5+1.9*sm(0,.4,v(t)))*(1-sm(.9,1,v(t)))+.12*sn(t*16)); s.save(OUT)
if __name__=='__main__': charm()
