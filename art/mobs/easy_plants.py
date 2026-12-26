"""이지의 뿌리박힌 식물 일곱 가지 새 도안. 식물 모양은 지키면서 하는 일이 겉모습에 보이게 한다.
동작: sleep(잠든 씨앗) · grow(자라남) · idle(기다림) · warn(쓰기 직전 예고) · act(스킬). 실행: python3 easy_plants.py <결과 폴더> [이름...]"""
import sys
import walkkit, plants
walkkit.BAY=((0,0),(0,0))
from walkkit import *
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'
LF=ramp('123a24 1c5630 2f7a3c 4ea248 82c860 bce88a e6f8c0'); BK=ramp('2a1810 44291a 64422a 876040 ac8456 d0ac7c'); GD=ramp('a86410 dc9820 fcc83c ffe884 fffbd8')
smo=lambda rp,v: sh(rp,v,0,0); polar=lambda r,a:(-r*sn(rad(a)),-r*cs(rad(a)))
def shade(x,y,z,c,r,ry=None):
    """둥근 몸의 자리에 따른 명암 0~1. 왼쪽 위 앞에서 빛이 온다"""
    ry=ry or r; a,b,d=(x-c[0])/r,(y-c[1])/ry,(z-c[2])/r; m=math.sqrt(a*a+b*b+d*d) or 1; return clamp(0,1,.5+.5*(-.35*-a*-1+.78*b-.5*d)/m)
class E(W):
    def __init__(s,name,seed=5):
        super().__init__(name,seed); s.m.name='easy_'+name; s.key=name
        s.m.groups.insert(1,dict(name='plant',parent='root',pivot=(0,0,0),rot=(0,0,0))); next(g for g in s.m.groups if g['name']=='b')['parent']='plant'
    def save(s,out):
        """씨앗을 넣고, 2초 떨다가 식물이 솟는 동작을 더한다. 씨앗은 지금 게임의 것과 같다"""
        q=plants.Plant(s.key).m; own=[g for g in q.groups if g['name'] not in('root','plant')]; s.m.groups+=own; names={g['name'] for g in own}; s.m.cubes+=[c for c in q.cubes if c['group'] in names]
        hid=lambda L:{S:[[0,.01,.01,.01],[L,.01,.01,.01]]}; G=3; idle=s.clips['idle']['tracks']; still={b:{c:[[0,*k[0][1:]],[G,*k[0][1:]]] for c,k in t.items()} for b,t in idle.items()}
        for c in s.clips.values(): c['tracks']['seed']=hid(c['length'])
        shake=[[0,0,0,0]]+[[round(k*.1,2),0,0,(2+k*.55)*(1 if k%2 else -1)] for k in range(1,20)]+[[2,0,0,0],[G,0,0,0]]
        s.clips['sleep']=dict(length=3,tracks={'plant':hid(3),'seed':{S:[[0,1,1,1],[1.5,1.05,.95,1.05],[3,1,1,1]]}})
        s.clips['grow']=dict(length=G,tracks={**still,'seed':{R:shake,S:[[0,1,1,1],[1.6,1.2,1.2,1.2],[1.95,1.4,1.15,1.4],[2.1,.01,.01,.01],[G,.01,.01,.01]]},'plant':{S:[[0,.01,.01,.01],[1.95,.01,.01,.01],[2.25,.8,1.18,.8],[2.45,1.08,.94,1.08],[2.65,1,1,1],[G,1,1,1]]}})
        super().save(out)
    def B(s,g,x,y,z,w,h,d,fn,infl=0,share=None):
        """상자 크기를 정수로 맞춘다. 모자란 폭은 살짝 부풀려 메운다"""
        q=[max(0 if k==0 else 1,int(k+.5)) for k in(w,h,d)]; super().B(g,x+(w-q[0])/2,y,z+(d-q[2])/2,*q,fn,infl,share)
    def blade(s,n,parent,at,rot,W_,segs,*a,**k): return super().blade(n,parent,at,rot,int(round(W_)),[(max(1,int(round(q[0]))),)+tuple(q[1:]) for q in segs],*a,**k)
    def orb(s,g,c,r,fn,ry=None,n=7,infl=0):
        """여러 층을 쌓은 매끈한 공"""
        ry=ry or r; ys=[round(-ry+2*ry*k/n) for k in range(n+1)]
        for a,b in zip(ys,ys[1:]):
            m=(a+b)/2/ry; q=r*math.sqrt(max(.05,1-m*m*.94))
            for u,v in((1,.6),(.6,1),(.84,.84)): w,d=2*max(1,round(q*u)),2*max(1,round(q*v)); s.B(g,c[0]-w/2,c[1]+a,c[2]-d/2,w,b-a,d,fn,infl+.01*(u<1))
    def heart(s,g,c,k,cols,share):
        """속이 찬 입체 하트. k는 한 칸의 크기"""
        H=['.oo.oo.','oppoppo','opwpppo','opppppo','.opppo.','..opo..','...o...']
        for lay,(zz,dd,skip) in enumerate(((-k*.75,1.5*k,'.'),(-k*1.4,2.8*k,'.o'))):
            for y0,row in enumerate(H):
                runs=[]
                for q,v in enumerate(row):
                    if v in skip: continue
                    if runs and runs[-1][1]==q: runs[-1][1]=q+1
                    else: runs.append([q,q+1])
                for a,b in runs:
                    def fn(x,y,z,nx,ny,nz,i,j,row=row,y0=y0): 
                        q=int(clamp(0,6,math.floor((x-c[0])/k+3.5))); q=6-q if nz<0 else q; v=row[q] if row[q] not in skip else 'p'; return cols['e'] if ny<0 or (not nz and v!='w') else cols[v]
                    s.B(g,c[0]+(a-3.5)*k,c[1]+(3-y0)*k,c[2]+zz,round((b-a)*k),k,round(dd),fn,0,f'{share}{lay}{y0}{a}')
def fern(s,n,r=9,l=15,w=7,t=-64,rp=LF,share='gl',hi=4.6):
    for i in range(n): a=360/n*i+17; x,z=polar(r*.3,a); s.blade(f'{share}{i}','b',(x,.5,z),(t+7*(i%2),a,0),w,[(l*.5,0),(l*.5,-24)],rp,POINT,'leaf',True,.8,hi,share=f'{share}')
def stem(rp,seed=0): return lambda x,y,z,nx,ny,nz,i,j: smo(rp,2.1+(nz<0)*.9-(nx>0)*.8+ny-(.9 if int(math.floor(y+seed))%6==0 else 0))

def vine():
    """올가미 덩굴: 매듭진 밑동에서 고리 모양으로 말린 덩굴손들이 일어나 바닥을 더듬는다"""
    s=E('vine'); TH=ramp('7c1434 c8285c ff6a90 ffc0d0'); V=ramp('0e3420 185030 2a743a 48a044 84cc58 c8f088'); s.G('kn','b',(0,3,0))
    # 매듭: 굵은 덩굴이 두 겹으로 감긴 밑동
    for k,(r,y,w) in enumerate(((9,1,5),(6.6,5,5),(4,9,4))):
        for i in range(8): a=45*i+k*20; x,z=polar(r,a); g=s.G(f'k{k}_{i}','kn',(x,y+w/2,z),(0,a+90,10 if k<2 else 24)); L=max(4,round(r*.95)); s.B(g,x-w/2,y,z-L/2,w,w,L,lambda x_,y_,z_,nx,ny,nz,i_,j_: smo(V,1.7+ny*1.3+(nz<0)*.3-(.9 if (i_+j_)%5==0 else 0)),.02*(i%2),f'kn{k}')
    arms=[]
    for i in range(6):
        a=60*i+(30 if 0 else 0); x,z=polar(6,a); big=i%2==0; n=f'v{i}_'; seg=[(11,0,0),(10,16,0),(9,20,0),(8,18,0),(6,12,0)] if big else [(8,0,0),(7,20,0),(6,26,0),(5,20,0)]
        bones=s.chain(n,'kn',(x,5,z),seg,[4,4,3,3,2] if big else [3,3,3,2],lambda x_,y_,z_,nx,ny,nz,i_,j_: smo(V,2+(nz<0)*.6+ny-(nx>0)*.6-(.9 if int(math.floor(y_))%5==0 else 0)),(-66 if big else -72,a,0),False); tip=(x,5+sum(q[0] for q in seg),z)
        # 끝의 올가미: 여덟 마디를 이어 만든 고리
        R_=7 if big else 4; lp=s.G(f'lp{i}',bones[-1],tip,(-4,24 if big else 0,0)); bones.append(lp); side=2*R_*math.tan(pi/8); L=max(3,round(side+1))
        for q in range(8): g=s.G(f'lp{i}_{q}',lp,(tip[0],tip[1]+R_,tip[2]),(0,0,45*q)); s.B(g,tip[0]-L/2,tip[1]-1,tip[2]-1,L,2,2,lambda x_,y_,z_,nx,ny,nz,i_,j_: lit(V[5]) if ny>0 and i_%3==1 else smo(V,3+ny),.02*(q%2),f'lp{big}')
        for q in range(3 if big else 2): 
            b=bones[q+1]; yy=5+sum(k[0] for k in seg[:q+1])+3; sg=1 if q%2 else -1
            t=s.G(f'th{i}{q}',b,(x+sg*1.4,yy,z),(0,0,-sg*62)); s.B(t,x+sg*1.4-.5,yy,z-.5,1,4,1,lambda *u: TH[2] if u[7]<2 else TH[1],0,'th')
            s.blade(f'lv{i}{q}',b,(x-sg*1.2,yy-1,z),(-30,sg*70,sg*40),6,[(7,0)],V,POINT,'leaf',True,1.4,4.8,share='vl')
        arms.append((bones,i,big))
    fern(s,8,9,20,7,-78,V)
    def mo(T,k,up,amp=1,hit=lambda t:0):
        for bones,i,big in arms:
            for j,b in enumerate(bones): s.mv(b,lambda t,i=i,j=j:((up(t)*(26 if j==0 else 5 if j<4 else -8)-hit(t)*(8 if j==0 else 17))+amp*(3+1.6*j)*sn(k*TAU*t/T-j*.7+i*1.1),(amp*9*sn(k*TAU*t/T+i*2) if j==0 else 0),amp*(1.5+1.3*j)*sn(k*TAU*t/T-j*.8+i*1.9)),scale=(lambda t: 1+.35*max(0,up(t))) if b.startswith('lp') else None)
        s.mv('kn',scale=lambda t:(1+.05*sn(k*TAU*t/T),1-.05*sn(k*TAU*t/T)-.25*hit(t),1+.05*sn(k*TAU*t/T)))
    s.clip('idle',4.8,10); mo(4.8,1,lambda t:0); T=1; s.clip('warn',T); mo(T,4,lambda t:sm(0,.5,t),.6); T=3; s.clip('act',T); mo(T,3,lambda t:1-sm(0,.14,t),.4,lambda t:sm(.02,.2,t)*(1-sm(2.4,2.95,t))); s.save(OUT)
def poison():
    """독주머니 풀: 빵빵한 독주머니 세 개와, 부풀면 벌어지는 주둥이, 뚝뚝 떨어지는 독"""
    s=E('poison'); PU=ramp('1c0a34 34145c 5a2490 8a3cc8 bc6cec e0a8ff f8e4ff'); LM=ramp('4c8c1c 8cd43c c8ff6c f4ffc8'); DL=ramp('0e2820 163c2c 24583a 3a7c46 62a452 a4d47c'); sacs=[]; dr=[]
    for k,(a,r,l,R_) in enumerate(((12,3,13,10),(128,7,8,8),(238,7,4,7))):
        x,z=polar(r,a); lean=(-10 if k else -4,a,0); g=s.G(f'st{k}','b',(x,0,z),lean); s.B(g,x-2,0,z-2,4,l+4,4,stem(DL,k)); c=(x,l+R_+1,z); h=s.G(f'sc{k}',g,(x,l+2,z),(0,0,(0,9,-9)[k]))
        def skin(px,y,pz,nx,ny,nz,i,j,c=c,R_=R_,k=k):
            v=shade(px,y,pz,c,R_); a=math.atan2(px-c[0],pz-c[2]); t=(y-c[1])/R_
            for q in range(10):   # 속에서 비치는 독 방울
                aq=q*2.4+k; tq=-.5+((q*.37+k*.2)%1)*1.05; d=math.hypot(sn((a-aq)/2)*2*R_*.8,(t-tq)*R_); rr=1.4+(q%3)*.7
                if d<rr*.6: return lit(LM[3])
                if d<rr: return lit(LM[2])
                if d<rr+.7: return PU[5]
            if abs(sn(a*3.5))<.13 and t<.4: return smo(PU,1+3*v)
            return smo(PU,.7+4.6*v)
        s.orb(h,c,R_,skin,R_*.96); top=c[1]+R_*.9
        nk=s.G(f'nk{k}',h,(x,top,z)); s.B(nk,x-3,top-1,z-3,6,4,6,lambda px,y,pz,nx,ny,nz,i,j: (lit(LM[2]) if abs(px-x)<2 and abs(pz-z)<2 else PU[1]) if ny>0 else smo(PU,2.4+ny+(nz<0)*.8))
        for i in range(8): b=45*i; dx,dz=polar(2.4,b); s.blade(f'nr{k}{i}',nk,(x+dx,top+2,z+dz),(-34,b,0),5,[(3,0),(3,-34)],PU,ROUND,'petal',True,2,5.4,share='nr')
        for i in range(5): b=72*i+10; dx,dz=polar(R_*.5,b); s.blade(f'cl{k}{i}',h,(x+dx,l+1,z+dz),(-52,b,0),7,[(5,0),(5,38)],DL,POINT,'leaf',True,1.4,4.6,share='cl')
        for i in range(3):   # 배에서 흘러내리는 독
            b=120*i+40; dx,dz=polar(R_*.82,b); y0=c[1]-R_*.35; n=s.G(f'dp{k}{i}',h,(x+dx,y0,z+dz)); L=(6,4,8)[i]; s.B(n,x+dx-1,y0-L,z+dz-1,2,L,2,lambda px,y,pz,nx,ny,nz,i_,j_,L=L: lit(LM[2]) if j_>=L-2 else lit(LM[1]),0,f'dp{L}'); d=s.G(f'dq{k}{i}','b',(0,0,0)); s.B(d,-1,-1.5,-1,2,3,2,lambda *q: lit(LM[2+(q[7]<1)]),0,'dq'); wx,wz=x+dx*1.12,z+dz*1.12; dr.append((d,wx,y0-L,wz,(k*3+i)/9))
        sacs.append((f'sc{k}',f'nk{k}',f'st{k}',k))
    fern(s,9,8,24,9,-60,DL); 
    for i in range(5):   # 독에 젖어 시든 바닥의 웅덩이
        x,z=polar(9+i%2*5,72*i+20); w=6+i%3*2; s.B('b',x-w/2,.1+i*.05,z-w/2,w,0,w-2,lambda px,y,pz,nx,ny,nz,i_,j_: None if (i_ in(0,w-1) and j_ in(0,w-3)) else lit(LM[2]) if (i_*3+j_)%7==0 else lit(LM[0]))
    def mo(T,k,f,puff=lambda t:0,open_=lambda t:0,rate=1):
        for g,n,st,i in sacs: q=lambda t,i=i:f(t)+.045*sn(k*TAU*t/T+i*1.9); s.mv(g,lambda t,i=i:(3*sn(k*TAU*t/T+i),0,4*sn(k*TAU*t/T+i*2)),scale=lambda t,q=q:(1+q(t),1+q(t)*.8-.35*puff(t),1+q(t))); s.mv(n,scale=lambda t:(1+.7*open_(t),1+.3*open_(t),1+.7*open_(t)))
        for d,x,y,z,o in dr: u=lambda t,o=o:(t/T*rate+o)%1; s.mv(d,pos=lambda t,x=x,y=y,z=z,u=u:(x,max(1.2,y-y*max(0,(u(t)-.5)/.4)**2),z),scale=lambda t,u=u: max(.01,(sm(.1,.5,u(t)) if u(t)<.9 else 1-(u(t)-.9)*10)))
    s.clip('idle',4,10); mo(4,2,lambda t:0,rate=2); s.clip('warn',1.2); mo(1.2,5,lambda t:.38*sm(0,1.1,t),open_=lambda t:-.5*sm(0,1,t)); T=3.2; s.clip('act',T); mo(T,4,lambda t:.38*(1-sm(0,.12,t))-.16*sm(.05,.2,t)*(1-sm(1.6,3,t)),lambda t:sm(0,.12,t)*(1-sm(.2,.9,t)),lambda t:sm(0,.1,t)*(1-sm(2,3,t))); s.save(OUT)
def charm():
    """하트 꽃: 꽃잎 다섯 장이 모두 하트 모양이고 한가운데 빛나는 하트가 뛴다. 줄기에는 하트 잎"""
    s=E('charm'); PK=ramp('a01c5c d4407c f47cac ffacca ffd2e2 fff0f6'); CO=ramp('0e3c2c 1a5c40 2f8658 5ab47c a0dca0 dcf8d0'); HC=dict(o=lit(rgb('#e02860')),p=lit(rgb('#ff4880')),w=lit(rgb('#ffffff')),e=rgb('#a81848'))
    def hpetal(n,par,at,rot,wd_,segs,rp,share,lo,hi,rim):
        x,y,z=at; L=sum(q[0] for q in segs); off=0; p=par
        for j,(l,b) in enumerate(segs):
            nn=n if j==0 else f'{n}_{j}'; s.G(nn,p,(x,y+off,z),rot if j==0 else (b,0,0))
            def fn(f,i,jj,w,h,o0=off):
                t=(o0+h-1-jj+.5)/L; X=abs(i+.5-w/2); hw=wd_/2*min(1,.16+1.12*t/.62)*(1 if t<.62 else math.sqrt(max(0,1-((t-.62)/.42)**2)))
                notch=1-.3*max(0,1-X/(wd_*.2))   # 위쪽 가운데가 패인 하트
                if X>hw or t>notch: return None
                if hw-X<1.1 or notch-t<1.2/L: return smo(rp,rim)
                v=lo+(hi-lo)*t**.8-(.7 if f=='south' else 0)+(.5 if X<.8 else 0)
                return smo(rp,v)
            s.k+=1; s.m.C(f'c{s.k}',nn,(x-wd_/2,y+off,z),(wd_,l,0),fn,.04-j*.01,f'{share}{j}'); p=nn; off+=l
        return n
    bones=s.chain('sm','b',(0,0,0),[(16,0,0),(15,5,0),(12,10,0)],[4,3,3],stem(CO),(-7,0,0),False); q=(0,43,0)
    for j,(a,y,b) in enumerate(((78,12,0),(-82,20,1),(100,30,1))): hpetal(f'hl{j}',bones[b],(0,y,0),(-56,a,0),12,((7,0),(7,-26)),CO,'hl',1,4.2,1)
    s.G('hd',bones[-1],q,(-64,0,0)); pet=[]
    for k,(n,w,l,t,z) in enumerate(((4,20,(10,10),-78,0),(4,12,(6,6),-52,1.4))):
        for i in range(n): pet.append((hpetal(f'p{k}_{i}','hd',(0,43+z,0),(t,90*i+45*(k%2)+0,0),w,((l[0],0),(l[1],-14 if k==0 else -8)),PK,f'pt{k}',(1.2,1.6,2)[k],4.9,.9),k,i))
    s.B('hd',-3,42,-3,6,3,6,stem(CO)); s.G('ht','hd',(0,48,0),(64,0,0)); s.heart('ht',(0,50,-2),2,HC,'hc')
    for i in range(6): a=60*i+30; g=s.G(f'an{i}','hd',(0,44,0),(-30,a,0)); s.B(g,-.5,44,-.5,1,11,1,lambda *z:PK[4],0,'an'); s.B(g,-1,54.5,-1,2,2,2,lambda *z:lit(GD[3]),0,'ag')
    hs=[]
    for i in range(6): g=s.G(f'fh{i}','plant',(0,0,0)); s.heart(g,(0,0,0),1,HC,'fh'); hs.append(g)
    fern(s,8,6,17,8,-62,CO)
    beat=lambda t,T,k:1+.16*max(0,sn(k*TAU*t/T))**3+.1*max(0,sn(k*TAU*t/T-.9))**3
    def mo(T,k,b,open_=lambda t:0,nod=lambda t:0,flow=1,amp=1):
        for j,n in enumerate(bones): s.mv(n,lambda t,j=j:(nod(t)*.4+amp*1.5*sn(k*TAU*t/T-j),0,amp*(2+j)*sn(k*TAU*t/T-j*.6)))
        s.mv('hd',lambda t:(nod(t)+amp*3*sn(2*k*TAU*t/T),0,amp*6*sn(k*TAU*t/T-1.4))); s.mv('ht',scale=lambda t:beat(t,T,b))
        for n,kk,i in pet: s.mv(n,lambda t,kk=kk,i=i:(open_(t)*(1.2-.2*kk)+amp*3*sn(k*2*TAU*t/T+i*1.3+kk),0,0))
        for i,g in enumerate(hs): u=lambda t,i=i:(t/T*flow+i/6)%1; s.mv(g,lambda t,i=i:(0,24*sn(TAU*t/T+i),12*sn(TAU*t/T*2+i)),lambda t,u=u,i=i:((12+16*u(t))*cs(i*1.05+u(t)*3),40+34*u(t),(12+16*u(t))*sn(i*1.05+u(t)*3)),lambda t,u=u:max(.01,.95*sn(pi*u(t))))
    s.clip('idle',4,10); mo(4,1,4); s.clip('warn',1.2); mo(1.2,1,4,lambda t:46*sm(0,.8,t),lambda t:16*sm(0,.8,t),1,.5); T=3; s.clip('act',T); mo(T,1,6,lambda t:46*(1-sm(0,.16,t))-12*sm(.05,.2,t)*(1-sm(.6,2.6,t)),lambda t:16*(1-sm(0,.16,t))-30*sm(.02,.2,t)*(1-sm(.5,2.6,t)),1,.8); s.save(OUT)
def melon():
    """폭탄 수박: 둥글고 묵직한 몸에 금이 가 붉은 속이 비치고, 도화선처럼 말린 꼭지 끝에 불꽃이 탄다"""
    s=E('melon'); MG=ramp('0c2c18 143e20 22602c 3a8a38 6cb84c a8dc70 e0f8b0'); RD=ramp('6c0c18 a81c28 e03840 ff6c5c ffb48c'); c=(0,14,0); R_=15; s.G('fruit','b',(0,0,0)); FI=ramp('c8340c ff7c1c ffc848 fff4b0')
    def crack(a,t,s_=0):   # 옆구리를 지그재그로 가르는 금
        best=9
        for q in range(3):
            a0=q*TAU/3+.3; y0=-.05+.2*(q%2) 
            zz=a0+.13*(abs(((t+1)*1.7)%1-.5)*4-1); d=abs((a-zz+pi)%TAU-pi)*R_*math.sqrt(max(.1,1-t*t)); best=min(best,d+max(0,abs(t-y0)-.5)*9)
        return best
    def rind(x,y,z,nx,ny,nz,i,j,cr=True):
        a=math.atan2(x,-z); t=(y-c[1])/R_; v=shade(x,y,z,c,R_); d=crack(a,t) if cr else 9
        if d<.5: return lit(RD[4])
        if d<1.05: return lit(RD[2])
        if d<1.7: return RD[0]
        if ny>0 and math.hypot(x,z)<4: return LF[1]
        w=abs(((a*8/TAU+.1*sn(t*9+a*3))%1)-.5); return smo(MG,(3.2 if w<.17 else .5)+2.7*v)
    s.orb('fruit',c,R_,rind,14.4,9)
    fz=s.chain('fz','fruit',(0,27,0),[(4,0,0),(5,34,0),(5,40,10),(4,-30,20),(4,-50,10)],[4,3,2,2,2],lambda x,y,z,nx,ny,nz,i,j: smo(BK if j%3 else LF,3+(nz<0)*.8),(0,40,0),False)
    e=(0,49,0); s.G('sp',fz[-1],e); s.B('sp',-1.5,47.5,-1.5,3,3,3,lambda *q:lit(FI[3])); 
    for i in range(6): g=s.G(f'sp{i}','sp',e,(60*i,37*i,60*i)); s.blade(f'sf{i}',g,e,(0,0,0),3,[(6,0)],FI,POINT,'glow',True,3,3.4,share='sf')
    for i in range(4): a=(40,130,215,310)[i]; g=s.G(f'lf{i}','fruit',(0,27,0),(-74,a,0)); s.blade(f'll{i}',g,(0,28,0),(0,0,0),10,[(8,0),(7,-26)],LF,ROUND,'leaf',True,1,4.8,share='ll')
    ch=[]
    for i in range(16):
        g=s.G(f'ch{i}','b',(0,0,0)); big=i<8
        if big: s.B(g,-5,-4,-3,10,8,2,lambda x,y,z,nx,ny,nz,i_,j_: smo(MG,3.6 if i_%4<1 else 1.8),0,'c1'); s.B(g,-5,-4,-1,10,8,1,lambda *q:smo(MG,6),0,'c2'); s.B(g,-4,-3,0,8,6,4,lambda x,y,z,nx,ny,nz,i_,j_: rgb('#3a1010') if (i_*3+j_*5)%11==0 else smo(RD,2.6+ny*.6),0,'c3')
        else: s.B(g,-1,-1.5,-.5,2,3,1,lambda *q: rgb('#2a100c'),0,'c4')
        ch.append((g,i,big))
    def mo(T,k,f,vis=lambda t:1,ex=lambda t:-1,sp=3):
        s.mv('fruit',lambda t:(0,0,(1+14*max(0,f(t)))*sn(k*TAU*t/T)*(.6+f(t))),scale=lambda t:(lambda q:(q*(1+f(t)*1.0+.02*sn(k*TAU*t/T)),q*(1+f(t)*.7-.03*sn(k*TAU*t/T)),q*(1+f(t)*1.0)))(max(.01,vis(t))))
        for j,b in enumerate(fz): s.mv(b,lambda t,j=j:(3*sn(k*TAU*t/T-j),0,3*sn(k*TAU*t/T-j*.6)))
        s.mv('sp',lambda t:(0,360*t/T,180*t/T),scale=lambda t:1+.35*sn(sp*TAU*t/T)+f(t)*1.6)
        for g,i,big in ch: u=lambda t:ex(t); a=i*2.4; d=36+i%4*9; s.mv(g,lambda t,i=i,u=u:(max(0,u(t))*(300+30*i),40*i,max(0,u(t))*200),lambda t,a=a,d=d,u=u,i=i:(d*cs(a)*min(1,max(0,u(t))),max(2,14+(70+i%5*12)*max(0,u(t))-(84+i%5*12)*max(0,u(t))**2),d*sn(a)*min(1,max(0,u(t)))),lambda t,u=u:.01 if u(t)<=0 else max(.01,1-sm(1.5,2,u(t))))
    s.clip('idle',3,10); mo(3,1,lambda t:0,sp=9); s.clip('warn',1.8,20); mo(1.8,9,lambda t:.42*(t/1.8)**1.4+.05*sn(t*t*14)*(t/1.8),sp=14); T=3.2; s.clip('act',T); mo(T,1,lambda t:.42,lambda t:1-sm(0,.05,t),lambda t:t/1.1); s.save(OUT)
def tree():
    """받침 나무: 낮고 굽은 어린 나무의 위가 넓은 쟁반처럼 펼쳐지고, 솟을 자리마다 뿌리 끝이 둥글게 돋아 있다"""
    s=E('tree'); GR=ramp('123e24 1e6030 348640 5cae4c 98d468 d0f4a0'); s.G('up','b',(0,0,0)); s.G('tr','up',(0,0,0)); 
    def bark(x,y,z,nx,ny,nz,i,j): a=math.atan2(x,-z); return smo(BK,1.9+1.2*sn(a*5+y*.22)+(nz<0)*.7-(nx>0)*.5+ny)
    # 비틀린 세 가닥 줄기. 땅속까지 이어져 있어 솟아오르면 길게 드러난다
    for k in range(3):
        for q in range(10): y=-78+9*q; a=120*k+34*q; x,z=polar(4-.18*q,a); g=s.G(f'tr{k}_{q}','tr',(x,y,z),(0,a,0)); s.B(g,x-3.5,y,z-3.5,7,10,7,bark,.02*(k+q%2))
    s.G('cp','tr',(0,12,0)); br=[]
    for i in range(8):   # 손가락처럼 오므릴 수 있는 가지
        a=45*i; x,z=polar(3,a); n=s.chain(f'br{i}_','cp',(x,10,z),[(10,0,0),(10,-22,0),(8,-6 if i%2 else 0,0)],[4,3,2],bark,(-46,a,0),False); br.append((n,i))
        s.blade(f'bl{i}',n[1],(x,24,z),(-14,0,0),13,[(9,0),(9,18)],GR,ROUND,'leaf',True,1.2,4.6,share='bl'); s.blade(f'bm{i}',n[2],(x,36,z),(8,30,0),8,[(9,0)],GR,POINT,'leaf',True,2,5,share='bm')
    # 발판: 잎이 촘촘히 덮인 납작한 쟁반
    def lv(x,y,z,nx,ny,nz,i,j):
        r=math.hypot(x,z); a=math.atan2(x,-z)
        if ny>0: 
            k=abs(((a*9/TAU+(.5 if int(r/4)%2 else 0))%1)-.5); return smo(GR,4.4-.7*(r%4<1)-1.2*(k<.05)+(.6 if r<4 else 0))
        return smo(GR,1.2+(nz<0)*.9+.8*(int(a*12)%2)-(j%3==2)*.5)
    s.G('pd','cp',(0,18,0))
    for w,d in((36,22),(22,36),(30,30)): s.B('pd',-w/2,17,-d/2,w,4,d,lv,.02*(w<30))
    for i in range(16): a=22.5*i; r=17+(i%2); x,z=polar(r*.96,a); s.blade(f'fg{i}','pd',(x,20,z),(-104-10*(i%2),a,0),9,[(6,0),(4,22)],GR,ROUND,'leaf',True,1.4,4.4,share='fg')
    for i in range(5): a=72*i+20; x,z=polar(10,a); g=s.G(f'fl{i}','pd',(x,21,z),(0,a,0)); [s.blade(f'fp{i}{q}',g,(x,21.3,z),(-62,72*q,0),3,[(3,0)],ramp('f0a0c0 ffd0e0 ffffff'),ROUND,'petal',True,.6,2.4,share='fp') for q in range(5)]; s.B(g,x-.5,21,z-.5,1,1,1,lambda *z_:lit(GD[3]),0,'fc')
    tips=[]
    for i in range(12):   # 뿌리 우리: 평소에는 땅 위로 끝만 나와 둥근 자리를 보여 준다
        a=30*i; x,z=polar(27,a); n=s.G(f'rt{i}','b',(x,0,z),(8,a,0)); 
        for q in range(4): y=-34+11*q; w=5-q; g=n if q==0 else s.G(f'rt{i}_{q}',f'rt{i}' if q==1 else f'rt{i}_{q-1}',(x,y,z),(7,0,0)); s.B(g,x-w/2,y,z-w/2,w,12,w,lambda px,y_,pz,nx,ny,nz,i_,j_,q=q: (smo(GR,3+(j_%2)) if q==3 and j_<3 else smo(BK,2+(nz<0)*.8+(j_%4==0)*-.8+ny)),0,f'rt{q}')
        tips.append((n,i))
    for i in range(6): a=60*i+30; x,z=polar(6,a); g=s.G(f'ro{i}','b',(x,3,z),(-22,a,0)); s.B(g,x-2,0,z-14,4,4,16,bark,0,'ro')
    def mo(T,k,h,cage,amp=1,sh_=lambda t:0):
        s.mv('up',pos=lambda t:(sh_(t)*.6*sn(t*60),h(t),0)); s.mv('cp',lambda t:(amp*1.4*sn(k*TAU*t/T),0,amp*1.8*sn(k*TAU*t/T+1)))
        for n,i in br: [s.mv(b,lambda t,i=i,j=j:(amp*1.6*sn(k*TAU*t/T+i-j)+cage(t)*(17 if j else 22),0,0)) for j,b in enumerate(n)]
        for n,i in tips: s.mv(n,lambda t,i=i:(amp*3*sn(k*TAU*t/T+i*1.7)+sh_(t)*7*sn(t*44+i*2),0,sh_(t)*5*sn(t*38+i)),lambda t,i=i:(0,cage(t)*30+sh_(t)*4,0))
    s.clip('idle',4,8); mo(4,1,lambda t:0,lambda t:0); s.clip('warn',1.2,20); mo(1.2,2,lambda t:-3*sm(0,1,t),lambda t:0,.5,lambda t:sm(0,.4,t)); T=5; s.clip('act',T); H_=ez((0,-3),(.12,-5),(.5,74),(.62,68),(.74,70),(4,70),(4.8,0),(5,0)); mo(T,2,lambda t:H_(t)[0],lambda t:sm(.1,.45,t)*(1-sm(4,4.7,t)),.5); s.save(OUT)
def sun():
    """치유 해바라기: 해처럼 겹겹이 뻗은 꽃잎, 볼록한 씨앗판 한가운데 빛나는 십자, 햇빛을 받아 모으는 잎 그릇"""
    s=E('sun'); Y=ramp('a85c08 dc8c10 f8b41c ffd444 ffea80 fffbd0'); BR=ramp('2c1408 4a260e 70401a 9c6028 cc9040'); HL=ramp('58b830 98f060 d8ffa0 ffffff'); bones=s.chain('sm','b',(0,0,0),[(16,0,0),(15,4,0),(14,8,0)],[5,4,4],stem(LF),(-4,0,0),False); c=(0,46,-3)
    s.G('hd',bones[-1],(0,45,0),(10,0,0)); rays=[]
    for k,(n,w,l,t,z,lo,hi) in enumerate(((14,8,15,6,1.4,.6,3.2),(14,8,13,-10,.4,1.2,4.2),(12,6,8,-34,-1.2,2,4.9))):
        for i in range(n): g=s.G(f'z{k}_{i}','hd',(0,46,z),(0,0,360/n*i+k*13)); s.blade(f'r{k}_{i}',g,(0,46+7-k*.6,z),(t,0,0),w,[(l*3//5,0),(l-l*3//5,-16)],Y,POINT,'petal',True,lo,hi,share=f'ry{k}'); rays.append((f'r{k}_{i}',k,i))
    def disc(x,y,z,nx,ny,nz,i,j):
        a,b=x,y-46; r=math.hypot(a,b)
        if nz<0:
            if min(abs(a),abs(b))<1.6 and max(abs(a),abs(b))<5.2: return lit(HL[3] if min(abs(a),abs(b))<.9 and r<4.4 else HL[2])
            if min(abs(a),abs(b))<2.7 and max(abs(a),abs(b))<6.2: return BR[0]
            q=(math.atan2(a,b)*13/TAU+r*.62)%1; return smo(BR,1.2+2.2*(q<.4)+.9*(r>7))
        return smo(BR,1.4)
    for r,z0,d in((9.4,-3,4),(8,-4.4,2),(6,-5.4,1.2)):
        for u,v in((1,.55),(.55,1),(.82,.82)): w,h=2*round(r*u),2*round(r*v); s.B('hd',-w/2,46-h/2,z0,w,h,max(1,round(d)),disc,.01*(u<1))
    s.B('hd',-5,41,1,10,10,3,stem(LF)); 
    for i in range(8): g=s.G(f'sz{i}','hd',(0,46,2.6),(0,0,45*i)); s.blade(f'se{i}',g,(0,51,2.6),(24,0,0),6,[(8,0)],LF,POINT,'leaf',True,.8,4,share='se')
    cups=[]
    for q,(a,y,b) in enumerate(((74,15,0),(-74,21,1),(110,30,1))):   # 빛을 담는 잎 그릇
        g=s.G(f'cp{q}',bones[b],(0,y,0),(-58,a,0)); s.B(g,-1,y,-1,2,8,2,stem(LF),0,'cs'); h=s.G(f'cq{q}',g,(0,y+8,0),(52,0,0)); cups.append((g,h,q))
        for i in range(5): s.blade(f'cl{q}{i}',h,(0,y+8,0),(-66,72*i,0),8,[(5,0),(4,36)],LF,ROUND,'leaf',True,1.2,4.8,share='cl')
        o=s.G(f'or{q}',h,(0,y+11,0)); s.orb(o,(0,y+11,0),3,lambda x,y_,z,nx,ny,nz,i,j: lit(HL[2] if ny<=0 else HL[3]),n=3)
    pl=[]
    for i in range(6):   # 떠오르는 초록 십자
        g=s.G(f'pl{i}','plant',(0,0,0)); s.B(g,-3,-1,-1,6,2,2,lambda *q:lit(HL[2]),0,'pa'); s.B(g,-1,-3,-1,2,6,2,lambda *q:lit(HL[2]),.02,'pb'); pl.append(g)
    fern(s,7,7,18,10,-62)
    def mo(T,k,f=lambda t:0,back=lambda t:0,amp=1,flow=1):
        for j,b in enumerate(bones): s.mv(b,lambda t,j=j:(back(t)*.4+amp*1.4*sn(k*TAU*t/T-j),0,amp*(1.6+j*.6)*sn(k*TAU*t/T-j*.6)))
        s.mv('hd',lambda t:(back(t)+amp*3*sn(k*TAU*t/T-1),0,amp*4*sn(k*TAU*t/T-1.4)),scale=lambda t:1+.12*f(t))
        for n,kk,i in rays: s.mv(n,lambda t,kk=kk,i=i:(-f(t)*(16-12*kk)+amp*3.4*sn(2*k*TAU*t/T+i*TAU/7+kk),0,0),scale=lambda t:(1,1+.22*f(t),1))
        for g,h,q in cups: s.mv(g,lambda t,q=q:(-18*f(t)+amp*3*sn(k*TAU*t/T+q*2),0,0)); s.mv(f'or{q}',scale=lambda t,q=q:max(.01,.75+.25*sn(2*k*TAU*t/T+q*2)+.7*f(t)))
        for i,g in enumerate(pl): u=lambda t,i=i:(t/T*flow+i/6)%1; s.mv(g,lambda t,i=i:(0,60*sn(TAU*t/T+i),0),lambda t,u=u,i=i:((16+8*u(t))*cs(i*1.05+u(t)*2),14+60*u(t),(16+8*u(t))*sn(i*1.05+u(t)*2)),lambda t,u=u:max(.01,.9*sn(pi*u(t))))
    s.clip('idle',4,10); mo(4,1); s.clip('warn',1.2); mo(1.2,1,lambda t:-.8*sm(0,.9,t),lambda t:26*sm(0,.9,t),.4); T=4; s.clip('act',T); mo(T,2,lambda t:-.8*(1-sm(0,.2,t))+1.8*sm(0,.25,t)*(1-sm(3.2,3.9,t)),lambda t:26*(1-sm(0,.2,t))-8*sm(0,.25,t)*(1-sm(3.2,3.9,t)),.6,2); s.save(OUT)
def trap():
    """입 벌린 파리지옥: 둥글게 오목한 두 턱과 두툼한 입술, 안으로 굽은 이빨, 젖은 혀와 떨어지는 침"""
    s=E('trap'); IN=ramp('4c0814 861424 c4283c f05060 ff8c90 ffd0cc'); OT=ramp('123a22 1e5a2e 348240 5cac4c 94d468 d0f49c'); LP=ramp('a01c34 e04860 ff8c98 ffd4d0'); TT=ramp('c8b888 f0e4bc fffbe8'); DR=ramp('8cd8c8 c8fff0 ffffff'); jaws=[]
    s.orb('b',(0,3,0),9,lambda x,y,z,nx,ny,nz,i,j: smo(OT,1+3*shade(x,y,z,(0,3,0),9)),5,4)
    N_=5; H_=[7,7,7,6,5]; Wd=[30,38,40,36,24]
    for q,a in((0,0),(1,180)):
        s.G(f'j{q}y','b',(0,4,0),(0,a,0)); par=f'j{q}y'; y=4; bs=[]
        for k in range(N_):
            g=s.G(f'j{q}_{k}',par,(0,y,-5),(0,0,0) if k==0 else (13,0,0)); w,h=Wd[k],H_[k]; w1=Wd[min(N_-1,k+1)] if k<N_-1 else 12
            def fn(x,y_,z,nx,ny,nz,i,j,k=k,w=w,h=h,w1=w1,y=y):
                hw=lerp(w,w1,(y_-y)/h)/2; t=(sum(H_[:k])+y_-y)/sum(H_)
                if nz and abs(x)>hw+.6: return None
                if nz>0:   # 안쪽: 짙은 목구멍에서 밝은 입술로
                    if (int(x+40)*5+int(y_)*7)%29==0 and t<.8: return lit(IN[5])
                    return lit(IN[4]) if hw-abs(x)<1.6 else smo(IN,.6+3*t+(.8 if abs(x)<1.2 else 0)-(.7 if int(abs(x))%7==0 else 0))
                if nz<0: return smo(OT,1.2+3*t-(.9 if int(abs(x)+t*3)%6==0 else 0)-(1 if hw-abs(x)<1 else 0))
                return smo(LP,1+t)
            s.B(g,-w/2,y,-6.5,w,h,3,fn,.02*(k%2)); bs.append(g); par=g; y+=h
            # 입술과 안으로 굽은 이빨
            for sd in(-1,1):
                if k in(1,2,3): x=sd*(w/2-1); tt=s.G(f'ts{q}{k}{sd}',g,(x,y-h/2,-4),(40,0,-sd*(62-14*k))); s.B(tt,x-1,y-h/2,-5,2,6,2,lambda *u: TT[2] if u[7]<4 else TT[1],0,'t1'); t2=s.G(f'tu{q}{k}{sd}',tt,(x,y-h/2+6,-4),(34,0,0)); s.B(t2,x-.5,y-h/2+5.6,-4.5,1,5,1,lambda *u: TT[2],0,'t2')
        s.B(par,-11,y-1,-7,22,3,4,lambda x,y_,z,nx,ny,nz,i,j: smo(LP,1.6+ny+(nz>0)*.4))
        for i in range(6): x=-9+3.6*i; L=(8,10,11,11,10,8)[i]; tt=s.G(f'tt{q}{i}',par,(x,y+1,-5),(26,0,-(x*1.4))); s.B(tt,x-1,y+1,-6,2,L*.6 if 0 else 6,2,lambda *u: TT[2] if u[7]<4 else TT[1],0,'t1'); t2=s.G(f'tw{q}{i}',tt,(x,y+7,-5),(34,0,0)); s.B(t2,x-.5,y+6.6,-5.5,1,L-5,1,lambda *u:TT[2],0,f't3{L}')
        jaws.append(bs)
    tg=s.chain('tg','b',(0,7,0),[(8,0,0),(8,30,0),(8,34,0),(6,30,0)],[7,7,6,4],lambda x,y,z,nx,ny,nz,i,j: lit(IN[5]) if (i*3+j*5)%17==0 else smo(IN,3+(nz<0)*.8-(abs(x)<.8)*1.4),(0,90,0),False,3)
    dl=[]
    for i in range(6): 
        g=s.G(f'dl{i}','b',(0,0,0)); s.B(g,-.5,-4,-.5,1,6,1,lambda *q:lit(DR[2 if q[7]<2 else 1]),0,'dl'); s.B(g,-1,-5,-1,2,3,2,lambda *q:lit(DR[2 if q[7]<1 else 1]),0,'dm'); dl.append((g,i))
    minis=[]
    for i,(a,l) in enumerate(((62,16),(118,12),(-70,14),(-122,18))):   # 곁의 작은 입들
        x,z=polar(12,a); bones=s.chain(f'mn{i}_','b',(x,1,z),[(l*.5,0,0),(l*.5,-22,0)] if 0 else [(l//2,0,0),(l//2,-26,0)],2,stem(OT),(-30,a,0),False); y=1+l//2*2
        for q in(0,1): j=s.G(f'mj{i}{q}',bones[-1],(x,y,z),(-34 if q else 34,0,0)); s.B(j,x-4,y,z-(0 if q else 1),8,7,1,lambda px,y_,pz,nx,ny,nz,i_,j_: None if j_==0 and i_ in(0,7) else (smo(IN,3) if (nz>0)==(1==0) else smo(OT,3)),0,None); [s.B(j,x-3.5+2*k,y+7,z-.5,1,3,1,lambda *u:TT[2],0,'mt') for k in range(4)]; minis.append((j,1 if q else -1,i))
    fern(s,8,8,26,12,-76,OT)
    def mo(T,k,op,amp=1,lick=1):
        for bs in jaws: [s.mv(b,lambda t,j=j:((-op(t) if j==0 else -op(t)*.02)+amp*1.4*sn(k*TAU*t/T-j*.5),0,0)) for j,b in enumerate(bs)]
        for j,b in enumerate(tg): s.mv(b,lambda t,j=j:(lick*(4+3*j)*sn(k*TAU*t/T-j*.8)-(1-op(t)/52)*24*(j>0),lick*8*sn(k*TAU*t/T*2-j) if j==0 else 0,lick*5*sn(k*TAU*t/T-j)))
        for j,q,i in minis: s.mv(j,lambda t,q=q,i=i:(-q*16*max(0,sn(k*2*TAU*t/T+i*1.6))**4*-1,0,0))
        for g,i in dl: u=lambda t,i=i:(t/T*max(1,k)+i/6)%1; sd=1 if i%2 else -1; s.mv(g,pos=lambda t,u=u,sd=sd,i=i:((i-2.5)*4.4,max(3,22-18*max(0,(u(t)-.45)/.5)**2),sd*-1*(30 if op(t)>30 else 10)),scale=lambda t,u=u:(max(.01,min(1,u(t)*4)*(1 if u(t)<.93 else .01)),max(.01,(.4+1.1*u(t))*(1 if u(t)<.93 else .01)),max(.01,min(1,u(t)*4)*(1 if u(t)<.93 else .01))))
    s.clip('idle',4,10); mo(4,1,lambda t:52); s.clip('warn',1,20); mo(1,3,lambda t:52+14*sm(0,.7,t),1.4,.4); T=4; s.clip('act',T); O=ez((0,66),(.12,-6),(.2,4),(.3,-4),(.42,-2),(3.2,-2),(3.7,52),(4,52)); mo(T,6,lambda t:O(t)[0]+(2.6*sn(t*16) if .4<t<3.1 else 0),.7,.3); s.save(OUT)
ALL=dict(vine=vine,poison=poison,charm=charm,melon=melon,tree=tree,sun=sun,trap=trap)
if __name__=='__main__':
    for n in sys.argv[2:] or ALL: ALL[n]()
