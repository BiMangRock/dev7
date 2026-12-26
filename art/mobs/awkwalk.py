"""각성 상태의 걷는 식물 일곱 가지. 평소 식물의 뼈대와 걸음을 쓰되 겉을 뜯어내고 새로 붙인다.
주인공은 바싹 마른 식물이고, 불씨는 틈과 찢긴 가장자리에서만 숨 쉰다. 실행: python3 awkwalk.py <결과 폴더> <이름>"""
import sys,re
OUT,NAME=sys.argv[1],sys.argv[2]; sys.argv=[sys.argv[0],OUT]
import walkkit, boxkit
from walkkit import *
EMB=ramp('7c1c08 c8440c f87c1c ffb03c ffe08c'); COAL=ramp('0e0c0e 1a1618 282224 3a3030 504440 6c5e56'); STR=ramp('2a1c10 46301a 6a4a26 8e6a38 b08c50 d0b078 e8d4a4'); BARK=ramp('1a120e 2e2018 48342a 665040 86705c a8947c c8b8a0')
ASHG=ramp('2c2826 46403c 645c54 868074 aaa498 ccc8bc e8e6dc'); ROSE=ramp('2e1a1c 4c2c2e 704446 946460 b48c80 d0b0a0 e8d4c4'); BONE=ramp('5a4a3a 8c7a60 b8a684 d8caa8 ece2c8 f8f4e4'); OLV=ramp('1a180e 302c18 4a4424 686034 887e4a a89e68 c8c090')
def rs(rp,n): return [rp[round(i*(len(rp)-1)/max(1,n-1))] for i in range(n)]
def put(dst,rp): dst[:]=rs(rp,len(dst))
_B=W.B; _save=W.save
def fracB(s,g,x,y,z,w,h,d,fn,infl=0,share=None):
    q=[max(0 if k==0 else 1,int(k+.5)) for k in(w,h,d)]
    infl+=min(w-q[0],d-q[2])/2 if w!=q[0] or d!=q[2] else 0; x+=(w-q[0])/2; z+=(d-q[2])/2; w,h,d=q
    _B(s,g,x,y,z,w,h,d,fn,infl,share)
W.B=fracB
_bl=W.blade
def blade(s,n,parent,at,rot,W_,segs,*a,**k): return _bl(s,n,parent,at,rot,int(round(W_)),[(max(1,int(round(q[0]))),)+tuple(q[1:]) for q in segs],*a,**k)
W.blade=blade
def kids(s,pat):
    out={g['name'] for g in s.m.groups if re.fullmatch(pat,g['name'])}
    for g in s.m.groups:
        if g['parent'] in out: out.add(g['name'])
    return out
def kill(s,pat,deep=True):
    k=kids(s,pat) if deep else {g['name'] for g in s.m.groups if re.fullmatch(pat,g['name'])}; s.m.cubes=[c for c in s.m.cubes if c['group'] not in k]
def grp(s,n): return next(g for g in s.m.groups if g['name']==n)
def tilt(s,n,*r): g=grp(s,n); g['rot']=tuple(a+b for a,b in zip(g['rot'],r))
def move(s,pat,dy):
    k=kids(s,pat)
    for g in s.m.groups:
        if g['name'] in k: p=g['pivot']; g['pivot']=(p[0],p[1]+dy,p[2])
    for c in s.m.cubes:
        if c['group'] in k: o=c['org']; c['org']=(o[0],o[1]+dy,o[2])
def burn(s,pat,edge=.5,hole=0,crack=.018,deep=None,seed=0,swap=None):
    """겉에 세월을 입힌다: 얇은 잎은 가장자리가 타들어 가고 구멍이 나고, 덩어리에는 불씨 틈이 간다"""
    for n,c in enumerate(s.m.cubes):
        if not re.fullmatch(pat,c['group']): continue
        p0,o,sz=c['paint'],c['org'],c['size']; flat=0 in sz; sd=seed+(hash_(c['share']) if c['share'] else n)%97
        def p(f,i,j,w,h,p0=p0,o=o,sz=sz,flat=flat,sd=sd):
            q=p0(f,i,j,w,h)
            if q is None: return None
            i2=w-1-i if f=='south' else i
            if flat:
                if hole and vn(i2*.42+sd,j*.3,sd)>1-hole: return None
                gone=lambda a,b: 0<=a<w and 0<=b<h and (p0(f,a,b,w,h) is None or hole and vn((w-1-a if f=='south' else a)*.42+sd,b*.3,sd)>1-hole)
                if edge and any(gone(i+a,j+b) for a,b in((1,0),(-1,0),(0,1),(0,-1))):
                    r=vn(i2*.5+sd,j*.35)*.75+.25*h3(i2,j,sd%7)   # 가장자리는 거의 검게 타고, 드문드문 불씨가 남는다
                    if r<edge*.2: return lit(EMB[2])
                    return COAL[2] if r<.5 else tuple(int(v*.6) for v in q[:3])
                if len(q)==4: return lit(EMB[2])
                return q
            x,y,z=o; W_,H,D=sz; a,b,d=(x+i,y+h-j,z) if f in('north','south') else (x,y+h-j,z+i) if f in('east','west') else (x+i,y,z+j)
            if len(q)==4: return q
            if swap: q=swap(q)
            e=abs(vn(a*.17+sd*.1+5,b*.12,d*.17)-.5)
            if crack and e<crack: return lit(EMB[2 if e<crack*.5 else 1])
            if crack and e<crack*2.2: return COAL[1]
            if deep and sum(q[:3])<deep and vn(a*.13,b*.1,d*.13)>.42: return lit(EMB[1 if vn(a*.6,b*.5,d*.5)<.6 else 2])
            return q
        c['paint']=p
hash_=lambda t: sum(ord(k)*(i+3) for i,k in enumerate(str(t)))
def wd(rp,base=2.4,sd=0,tip=None):
    def f(x,y,z,nx,ny,nz,i,j):
        u=(x if nz else z)+2*vn(y*.1+sd,sd); return sh(rp,base+.9*sn(u*1.7+sd)+1.2*vn(x*.4+sd,y*.12,z*.4)-.6+.5*ny,i,j) if not(tip and y>tip) else lit(EMB[2])
    return f
def spine(s,n,par,at,rot,l,w,rp,bend=14,hot=True):
    """세 마디로 가늘어지는 휜 가시"""
    x,y,z=at; p=par; h=l/3
    for k in range(3):
        g=s.G(f'{n}_{k}',p,(x,y+h*k,z),rot if k==0 else (bend,0,0)); r=max(.6,w*(1-.33*k)); s.B(g,x-r/2,y+h*k-.4,z-r/2,r,h+.5,r,(lambda *a: lit(EMB[2 if a[7]%2 else 3])) if hot and k==2 else wd(rp,1.8+k*.9,k)); p=g
    return f'{n}_0'
def twig(s,n,par,at,rot,l,w,dep,rp=BARK,sd=0):
    """잎이 다 떨어진 마른 가지. 갈라질수록 가늘고 비뚤다"""
    x,y,z=at; a=s.G(n,par,at,rot); h=l*.55; s.B(a,x-w/2,y-1,z-w/2,w,h+1,w,wd(rp,2.2,sd)); b=s.G(n+'k',a,(x,y+h,z),(14*sn(sd*2.3+dep),0,20*cs(sd*1.7+dep))); w2=max(1,w-1); s.B(b,x-w2/2,y+h-.6,z-w2/2,w2,l-h+.6,w2,wd(rp,2.6,sd+1)); e=(x,y+l,z)
    if dep<=0: 
        s.B(b,x-.5,y+l-.6,z-.5,1,2.4,1,lambda *q: lit(EMB[2])) if sd%3==0 else None; return
    for q,(r1,t,m) in enumerate(((34,1,.72),(-42,.62,.6),(20,.3,.42))[:3 if dep>1 else 2]): twig(s,f'{n}{q}',b if t>.55 else a,(x,y+l*t,z),(22*sn(sd+q*2),40*q,r1+10*sn(sd*3+q)),l*m,max(1,w-1.4),dep-1,rp,sd*3+q+1)
def over(s,fn):
    for name,c in s.clips.items(): s.cur=c; s.L=c['length']; s.n=max(10,round(s.L*14)); fn(name,s.L)
def sway(s,bones,a=1):
    def go(name,T):
        k=max(1,round(T/2.4))*(2 if name=='walk' else 1)
        for i,nn in enumerate(bones):
            for j,b in enumerate(nn): s.mv(b,lambda t,i=i,j=j: (a*(2+2.4*j)*sn(k*TAU*t/T-j*.8+i*.9),0,a*(1+1.2*j)*sn(k*TAU*t/T-j*.7+i*1.7)))
    over(s,go)
def ragged(s,n,par,at,rot,w,segs,rp,share=None,lo=.8,hi=4.6): return s.blade(n,par,at,rot,w,segs,rp,lambda t:POINT(t)*.5+.5*(1-t**5),'torn',True,lo,hi,share=share)

def vine(s):
    kill(s,r'hd\d.*|s\d+d|s\d+f|s\d+l\d|hn.*')
    for i in range(0,15,2):   # 등줄기의 큰 가시. 뒤로 갈수록 작아진다
        w=[11,12,12,13,13,13,12,12,11,11,10,9,8,7,6][i]; t=round(w*.8); z=2+5*i; spine(s,f'th{i}',f's{i}',(0,t,z+1),(42,0,0),17-.62*i,3.6-.12*i,HID,16,False)
        for q in(-1,1): s.blade(f'lv{i}{q}',f's{i}',(q*(w/2-1),t-1,z+2),(-14,-q*70,-q*80),8,[(7,0),(7-.3*i,-30)],HID,POINT,'leaf',True,.4,4.4,share=f'lv{i}')   # 비늘처럼 포개진 마른 잎
    ribs=[]
    for q in(-1,1):   # 찢겨 살만 남은 후드
        for i,(bn,yy,a,l) in enumerate((('n4',38,26,20),('n4',36,50,25),('n4',33,74,26),('n3',29,97,24),('n3',26,118,19),('n2',22,138,13))):
            p=bn; x,z=q*3,3.4; h=l/3
            for k in range(3): g=s.G(f'hb{q}{i}_{k}',p,(x,yy+h*k,z),(-8,0,-q*a) if k==0 else (-13,0,q*7)); r=2.4-.7*k; s.B(g,x-r/2,yy+h*k-.5,z-r/2,r,h+.8,r,(lambda *a_: lit(EMB[2])) if 0 else wd(STR,2+k*.8,i,yy+l-1.4)); p=g
            ribs.append([f'hb{q}{i}_0'])
            if i<5:   # 넓게 펼친 마른 잎 후드
                s.blade(f'hw{q}{i}',f'hb{q}{i}_0',(x,yy-1,z+.4+i*.35),(-4,0,-q*5),17-i%2*2,[(11,0),(10,-12),(5,-18)],WINE,lambda t:min(1,.42+.9*sm(0,.5,t))*math.sqrt(max(0,1-max(0,(t-.55)/.45)**2.4)),'leaf',True,.8,4.8,share=f'hw{i%2}')
        s.G(f'eye{q}',f'hb{q}1_0',(q*3,36,3.4)); disc(s,f'eye{q}',q*3,52,2.2,9,lambda d,a,b: lit(EMB[3 if d<1.4 else 2]) if d<2.2 else COAL[0] if d<3.4 else HID[4] if d<4.6 else None)
    for i,(rx,rz,l) in enumerate(((52,0,15),(40,30,13),(40,-30,13),(64,58,11),(64,-58,11),(30,14,8),(30,-14,8))): spine(s,f'cr{i}','head',(-rz*.08,49,-2+abs(rz)*.03),(rx,0,-rz),l,3,HID,-12,False)
    burn(s,r'head|jaw|brow.*',crack=0); burn(s,r'hw.*',.3,.05); sway(s,ribs,.7)
def poison(s):
    kill(s,r'cap|fr\d+.*|bb\d',False); kill(s,r'fr\d+.*')
    INK=ramp('0c0a0c 181416 2a2224 443a38 6c6058'); SHG=ramp('2c241e 463a30 645648 847460 a4947c c4b69c')
    def bell(x,y,z,nx,ny,nz,i,j):
        r=math.hypot(x,z); a=math.atan2(x,-z)%TAU; t=(y-26)/37
        if ny<0: return lit(EMB[2 if r<9 else 1]) if int(a*20)%3==0 and r>3 else INK[0]
        m=.30+.16*sn(a*3+1)+.1*sn(a*7)+.12*(vn(a*4,y*.3)-.5)            # 먹물처럼 녹아 내린 아래쪽
        if t<m-.13: return sh(INK,.6+1.6*vn(a*6,y*.2)+(.8 if int(a*18)%3==0 else 0),i,j)
        if t<m-.05: return INK[2]
        if t<m: return INK[1]
        k=(y+3*vn(a*5,1))%5; c=int(a*10+int(y/5)*.5*2)
        if k<1.3 and vn(c*1.7,int(y/5))>.34: return sh(BARK,1.6+k,i,j)     # 들뜬 비늘
        return sh(SHG,1.6+3*t+1.2*vn(a*4,y*.2)-(1 if k>4 else 0),i,j)
    for r,h,y in((13.5,4,25),(15,5,28),(15.4,6,32),(14.8,6,37),(13.4,6,42),(11.4,5,47),(9,5,51),(6.4,4,55),(3.6,3,58)):
        for a,b in((1,.62),(.62,1),(.84,.84)): w,d=2*round(r*a),2*round(r*b); s.B('cap',-w/2,y,-d/2,w,h,d,bell,.01*(a!=1))
    curl=[]
    for i in range(16):   # 바깥으로 말려 올라간 가장자리
        a=22.5*i; r=14.4; curl.append(s.blade(f'cu{i}','cap',(-r*sn(rad(a)),28,-r*cs(rad(a))),(-152+9*(i%2)+(14 if i in(0,1,15) else 0),a,0),9-(i%3==0),[(4,0),(4,44),(3,52),(2+i%2,40)],INK,ROUND,'leaf',True,.6,3.8,share=f'cu{i%2}{i%3==0}'))
        if 0: k=s.G(f'sg{i}','cap',(-13.6*sn(rad(a)),36+(i*7)%13,-13.6*cs(rad(a)))); s.blade(f'sh{i}',k,(-12.8*sn(rad(a))*(1-((i*7)%13)*.022),36+(i*7)%13,-12.8*cs(rad(a))*(1-((i*7)%13)*.022)),(-128,a,0),5,[(4,0),(3,30)],BARK,POINT,'torn',True,1.4,5,share='shg')
    for k,(n,r,y,l,W_,t) in enumerate(((13,14.6,36,11,9,-158),(12,13.4,43,11,9,-153),(10,11,50,11,9,-146),(7,7.6,56,10,8,-134),(5,3.6,60,8,7,-116))):   # 솔방울처럼 겹겹이 내려오는 갓 비늘
        for i in range(n): a=360/n*i+k*17; s.blade(f'pn{k}_{i}','cap',(-r*sn(rad(a)),y,-r*cs(rad(a))),(t+5*sn(i*2.4+k),a,6*sn(i*3.7)),W_,[(l*.55,0),(l*.45,20)],(SHG,HID,SHG,HID,SHG)[k],ROUND,'petal',True,3.6,.6,share=f'pn{k}')
    ink=[]
    for i in range(11): a=33*i+16; r=14.8; x,z=-r*sn(rad(a)),-r*cs(rad(a)); l=(5,9,6,12,7,10,5,8,11,6,9)[i]; ink.append(s.chain(f'ik{i}_','cap',(x,28,z),[(l*.5,0,0),(l*.35,0,0)],[2,1],lambda *q: sh(INK,.8+q[6],0,0))); g=s.G(f'ib{i}',f'ik{i}_1',(x,28-l*.85,z)); s.B(g,x-1,25.4-l*.85,z-1,2,3,2,lambda *q: lit(EMB[2]) if q[7]==1 and q[6]==0 else INK[1])
    kill(s,r'dr\d.*|dp\d'); s.B('cap',-3,60.4,-3,6,1.4,6,lambda x,y,z,nx,ny,nz,i,j: lit(EMB[3-int(min(2,math.hypot(x,z)))]) if ny>0 and math.hypot(x,z)<2.6 else COAL[1]); move(s,'cap',5); tilt(s,'cap',5,0,7)
    
    for c in s.m.cubes:   # 튀어나오는 포자는 불씨가 아니라 가장자리만 달아오른 재
        if re.fullmatch(r'mo\d+',c['group']): c['paint']=lambda f,i,j,w,h: ASHG[1+int(h3(i,j,3)*3)] if f=='up' else lit(EMB[1]) if j==h-1 and h3(i,j,1)>.5 else COAL[1+int(h3(i,j,2)*3)]
    burn(s,r'vl.*',.2,.12); burn(s,r'bod',crack=.012); sway(s,curl,.6); sway(s,ink,1.4)
def charm(s):
    kill(s,r'rb\d+|ht\d')   # 손의 긴 리본은 없애고, 하트를 크고 도톰하게
    H=['.oo.oo.','oppoppo','opwpppo','opppppo','.opppo.','..opo..','...o...']; HC=dict(o=rgb('#6c0a1c'),p=lit(rgb('#ff2e4c')),w=lit(rgb('#ffe4e0')))
    for i in range(8):
        for q,(z,d) in enumerate(((-1,2),(-1.6,3.2))): 
            for row in range(7):
                a=[k for k in range(7) if H[row][k]!='.' and (q==0 or H[row][k]!='o')]
                runs=[]; 
                for k in a: runs[-1].append(k) if runs and runs[-1][-1]==k-1 else runs.append([k])
                for u in runs: s.B(f'ht{i}',-3.5+u[0],2.5-row,z,len(u),1,d,lambda x,y,z_,nx,ny,nz,i_,j_,row=row,q=q: (lambda k: HC[H[row][k] if nz<0 else 'o' if q==0 and H[row][k]=='o' else 'p'] if H[row][k]!='.' else HC['p'])(int(clamp(0,6,math.floor(x+3.5)))),share=None)
    s.keep=r'ht\d'
    WG=ramp('1e1614 3a2c26 5e4a40 8a7464 b4a08c dccdb8')
    def wing(top,q):
        def f(x,y,z,nx,ny,nz,i,j):   # 맥만 남은 나방 날개
            u=abs(x); v=(y-46) if top else (45-y); a=math.atan2(v,u); r=math.hypot(u,v); R_=(32-13*abs(a-.72)**1.4*1.5-2.6*abs(sn(a*7))) if top else (22+8*math.exp(-((a-1.12)/.15)**2)-7*abs(a-.75)-2*abs(sn(a*8)))
            if v<-1.5 or r>R_: return None
            t=r/R_; e=R_-r
            if e<1.2: return lit(EMB[2 if vn(a*9,1)>.5 else 1]) if vn(a*7,3)>.38 else WG[0]
            if abs(((a*5.2+.12)%1)-.12)*r/5.2<.75: return smo(WG,1.6+2.2*(1-t))
            if abs(t-.62)*R_<.7 or abs(t-.34)*R_<.6: return smo(WG,2)
            h=vn(u*.2+3*top,v*.2,2)
            if h>.36: return smo(WG,3.6+1.4*vn(u*.6,v*.6)) if math.hypot(u-15,v-12)>3.4 else lit(EMB[3 if math.hypot(u-15,v-12)<1.6 else 1])
            return WG[0] if h>.32 else None
        return f
    kill(s,r'wa-?1|wb-?1',False)
    for q in(-1,1): s.B(f'wa{q}',0 if q>0 else -32,44,3,32,32,0,wing(True,q)); s.B(f'wb{q}',0 if q>0 else -30,15,3.6,30,31,0,wing(False,q))
    vl=[]; LACE=ramp('3a3230 645854 8e8078 b4a89c d4cabc ece6da')
    for i,(a,l) in enumerate(((62,.8),(92,1),(122,1.1),(152,1.2),(180,1.25),(208,1.2),(238,1.1),(268,1),(298,.8))):   # 머리에서 등으로 흐르는 해진 레이스 베일
        x,z=-6.6*sn(rad(a)),-6*cs(rad(a))+1; vl.append(s.blade(f've{i}','hd',(x,70,z),(-156,a,0),9,[(12*l,0),(12*l,-3),(11*l,5),(9*l,14)],LACE,lambda t: min(1,.55+t*.5)*(1 if t<.9 else .8),'petal',True,1.4,4.6,share=f've{l}'))
    s.B('hd',-7.6,69.4,-5.6,15.2,2,14,lambda x,y,z,nx,ny,nz,i,j: smo(LACE,2.6+(i%2)*.9-ny))
    for i,a in enumerate((-66,-40,-14,14,40,66)): spine(s,f'tc{i}','hd',(6.6*sn(rad(a)),70.4,-5.8*cs(rad(a))+1),(-22,-a,-a*.3),6+2.6*cs(rad(a*1.3)),1.5,BARK,-10)   # 가시관
    tr=[]
    for i in range(9): a=100+20*i; x,z=-3.4*sn(rad(a)),-3.4*cs(rad(a)); tr.append(ragged(s,f'tr{i}','hip',(x,40,z),(-150-5*(i%2),a,0),10,[(13,0),(13,5),(11,10),(8,20)],WINE if i%2 else ROSE,f'tr{i%2}',4.4,.6))   # 뒤로 끌리는 자락
    burn(s,r've.*',.2,.12); burn(s,r'tr\d.*',.3,.08); burn(s,r'sk[0-4]_.*',.3,.04); burn(s,r'rb\d+',.3,.1); burn(s,r'h[bstu].*',.1,0); burn(s,r'hatp.*|crp.*|cr\dp.*|sk5.*|cf.*|sl.*',.4); burn(s,r'hd|to|fa.|ua.',crack=.008); sway(s,vl,.8); sway(s,tr,.7); over(s,lambda n,T:[s.mv(f'w{c}{q}',scale=lambda t:1.4) for c in 'ab' for q in(-1,1)]); over(s,lambda n,T:[s.mv(f'ht{i}',scale=lambda t,i=i:max(.01,(1.15+.35*(i%3))*sn(pi*((t/T+i/8)%1))**.6*(1+.14*max(0,sn(TAU*t/T*max(1,round(T/.8))+i))**4))) for i in range(8)])
def melon(s):
    cy,RC=16,15; faceF=next(c['paint'] for c in s.m.cubes if c['group']=='ball' and c['size'][0]==2*round(RC*.64)); FC=[c for c in s.m.cubes if c['group']=='ball' and max(c['size'])>8]
    jag=lambda a: cy+4+4.2*sn(a*4+1)*sn(a*2.3)+2.6*vn(a*5,2)
    for c in FC:
        p0,o,sz=c['paint'],c['org'],c['size']
        def p(f,i,j,w,h,p0=p0,o=o):
            x,z=(o[0]+w-i-.5,o[2]) if f=='north' else (o[0]+i+.5,-o[2]) if f=='south' else ((-1 if f=='west' else 1)*abs(o[0]),o[2]+(i+.5 if f=='west' else w-i-.5)) if f in('east','west') else (o[0]+w-i-.5,o[2]+h-j-.5)
            y=o[1]+h-j-.5 if f not in('up','down') else o[1]+(sz[1] if f=='up' else 0)
            if y>jag(math.atan2(x,z)): return None
            q=p0(f,i,j,w,h)
            if q and len(q)<4 and f not in('up','down') and y>jag(math.atan2(x,z))-1.6: return lit(EMB[1])
            return q
        c['paint']=p
    kill(s,r'cl\d.*|fz\d|sp|st\d|td.*|bw.*'); kill(s,r'glo',False)
    s.G('core','ball',(0,cy+3,0)); coal=lambda x,y,z,nx,ny,nz,i,j: (lambda e: lit(EMB[4 if e<.012 else 3 if e<.03 else 2]) if e<.1 else COAL[0] if e<.13 else sh(COAL,1.4+3*vn(x*.5,y*.5,z*.5),i,j))(abs(vn(x*.24+3,y*.24,z*.24)-.5))
    for a,b,c in((1,.32,.32),(.32,1,.32),(.32,.32,1),(.92,.46,.3),(.92,.3,.46),(.46,.92,.3),(.3,.92,.46),(.46,.3,.92),(.3,.46,.92),(.8,.56,.46),(.8,.46,.56),(.56,.8,.46),(.46,.8,.56),(.56,.46,.8),(.46,.56,.8),(.64,.64,.64)): w,h,d=(2*round(12.6*q) for q in(a,b,c)); s.B('core',-w/2,cy-h/2,-d/2,w,h,d,coal,.004*len(s.m.cubes)%.05)
    rr=random.Random(4)
    for i in range(13): a=rr.random()*TAU; d=9*math.sqrt(rr.random()); w=rr.choice((4,5,6)); g=s.G(f'cb{i}','core',(d*cs(a),cy+9.5-d*.35,d*sn(a)),(rr.random()*50-25,a*57,rr.random()*50-25)); P0=grp(s,g)['pivot']; s.B(g,P0[0]-w/2,P0[1]-w/2,P0[2]-w/2,w,w-1,w,lambda x,y,z,nx,ny,nz,i,j: lit(EMB[2+(i+j)%2]) if i in(0,) and nz or vn(x*.6,y*.6,z*.6)>.68 else sh(COAL,2+ny+vn(x,y,z)*2,i,j))
    RIN=ramp('16150e 2a281a 454028 686038 8c8450 b0a670')
    fs=[]; s.G('orbit','ball',(0,cy+13,0))
    for i in range(6):   # 깨져 나간 껍질이 떨어지지 않고 둘레를 떠돈다
        a=60*i; r=17+2*(i%2); y=cy+17+(i%3)*4; x,z=-r*sn(rad(a)),-r*cs(rad(a)); g=s.G(f'fs{i}','orbit',(x,y,z),(-20,a,16*sn(i*2.2))); w,h=(9,7,10,6,9,7)[i],(8,6,9,8,7,6)[i]; fs.append(g)
        for u,(W2,H2) in enumerate(((w,h-4),(w-3,h-2),(w-6,h))):
            if W2>0: s.B(g,x-W2/2,y-H2/2,z-1.5-.01*u,W2,H2,2,lambda X,Y,Z,nx,ny,nz,i_,j_,x=x: sh(WINE,3+1.4*vn(X*.4,Y*.4),i_,j_) if nz>0 else lit(EMB[2]) if ny<0 else sh(WINE,2.5,i_,j_) if ny or nx else RIN[4 if int(abs(X-x)+.5)%4<2 else 2])
    for i in range(11):   # 벌어져 뒤로 말린 껍질 조각
        a=360/11*i+9; r=12.6; x,z=-r*sn(rad(a)),-r*cs(rad(a)); l=(7,10,6,9,11,6,9,6,10,8,9)[i]; y=cy+3; p=s.G(f'sd{i}','ball',(x,y,z),(0,a,0)); 
        for k in range(3): g=s.G(f'sd{i}_{k}',p,(x,y+l/3*k,z),(-20 if k==0 else -30,0,0)); w=(7,5,3)[k]; s.B(g,x-w/2,y+l/3*k-.6,z-1,w,l/3+1,2,lambda X,Y,Z,nx,ny,nz,i_,j_,k=k: lit(EMB[2 if vn(X*.6,Y*.4)>.5 else 1]) if (nz>0 and abs(vn(X*.4,Y*.3,i)-.5)<.12) or (k==2 and j_<1) else sh(ROSE,1+2*vn(X*.4,Y*.3),i_,j_) if nz>0 else sh(RIN,1.6+1.5*sn(X*2)+vn(X*.4,Y*.2),i_,j_)); p=g
    for i in range(5): a=72*i+20; ragged(s,f'dl{i}','ball',(-13*sn(rad(a)),cy-7,-13*cs(rad(a))),(-104,a,0),6,[(5,0),(6,40)],STR,'dl')
    burn(s,r'dl.*',.3,.1)
    def go(n,T):
        s.mv('core',scale=lambda t:1+.025*sn(TAU*t/T*max(2,round(T*1.5)))); s.mv('orbit',lambda t:(0,360*t/T,0))
        for i,g in enumerate(fs): s.mv(g,lambda t,i=i:(14*sn(TAU*t/T+i),0,10*sn(TAU*t/T+i*2)),lambda t,i=i:(0,1.6*sn(TAU*t/T*2+i*1.7),0))
    over(s,go)
def tree(s):
    kill(s,r'rob\d.*|mt\d.*|cp\d.*|sf\d.*|kl.*|el[lr].*|sp[lr].*|mn\d.*|mz\d_\d+|an-?1_\dl.*|an-?1_\du?l\d.*|an-?1_\df.*|an-?1_\ds|tp.*|tf.*|er.*')
    kill(s,r'an1_4'); s.B('an1_3',-0+4.5-1,146,-2,2,5,2,wd(BONE,3)); 
    for q,n in((-1,'l'),(1,'r')):
        for i,(dx,rx,rz,l) in enumerate(((0,-6,34,26),(3,28,62,20),(-3,34,8,18))): twig(s,f'sb{n}{i}','sh'+n,(q*(17+dx),88,3+i*2),(rx,0,-q*rz),l,4-.6*i,2,BARK,i*2+(q>0)+1)
        twig(s,f'el{n}','fa'+n,(q*18,62,5),(62,0,-q*10),12,2,1,BARK,5+q); twig(s,f'kn_{n}','kn'+n,(q*7.5,30,-3),(-58,0,q*20),9,2,1,BARK,7+q)
    for i,(x,rz,rx,l) in enumerate(((-9,40,38,30),(0,4,50,34),(9,-38,38,28),(-5,72,60,22),(6,-74,58,24))): twig(s,f'bk{i}','ch',(x,86-abs(rz)*.12,8),(rx,0,rz),l,4.6,2,BARK,i+2)   # 등에서 뻗은 앙상한 가지
    MOS=ramp('2a2620 443e34 645c4c 888068 aca488 ccc6ac'); ms=[]
    for i,(p,x,y,z,ry,L) in enumerate((('ch',-14,84,-6,-20,3),('ch',14,84,-6,20,3),('ch',-16,82,8,-150,4),('ch',-6,86,9,180,4),('ch',5,86,9,180,4),('ch',15,82,8,150,4),('ch',-9,88,-5,-24,4),('ch',9,88,-5,24,4),('ch',-17,88,-2,-60,4),('ch',17,88,-2,60,4),('fal',-18,50,2,-90,3),('far',18,50,2,90,3),('hip',-7,56,-4,-30,3),('hip',7,56,-4,30,3),('hip',-8,56,4,-140,4),('hip',0,57,6,180,4),('hip',8,56,4,140,4),('ual',-18,70,2,-90,3),('uar',18,70,2,90,3))): ms.append(ragged(s,f'mo_{i}',p,(x,y,z),(-172,ry,0),9 if L>3 else 7,[(11,0),(10,4),(9,6),(8,8)][:L],MOS if i%3 else ROSE,f'ms{L}{i%3>0}',.4,4.4))
    lf=[ragged(s,f'la{i}',p,at,(-150,i*70,0),6,[(5,0),(5,20)],STR,'la') for i,(p,at) in enumerate((('bk1k',(0,86+18,8)),('sbl0',(-17,98,3)),('sbr1',(20,96,5)),('an-1_4',(-4.5,150,-1))))]
    burn(s,r'mo_.*',.2,.1)
    for i,(p,x,y,z,ry,L) in enumerate((('ch',-15,88,3,-118,46),('ch',-10,90,8,-150,54),('ch',0,91,10,180,60),('ch',10,90,8,150,54),('ch',15,88,3,118,46),('ch',-5,88,10,-168,40),('ch',6,88,10,166,40))): ms.append(s.blade(f'ck{i}',p,(x,y,z+(i>4)*2),(-168,ry,0),17,[(L*.25,0),(L*.25,3),(L*.25,5),(L*.25,8)],(HID,WINE)[i%2],lambda t:min(1,.7+.6*t)*(1 if t<.82 else 1-1.5*(t-.82)),'torn',True,4.6,.6,share=f'ck{i%2}{L}'))   # 마른 잎을 이어 붙인 긴 망토
    pods=[]
    for i,(p,at) in enumerate((('bk0k',(-9,96,8)),('bk2k',(9,96,8)),('sbl0',(-20,96,3)),('sbr0',(20,96,3)))):   # 가지에 매달린 불씨 꼬투리
        x,y,z=at; pods.append(s.chain(f'pd{i}_',p,at,[(4,0,0),(3,0,0)],[1,1],lambda *q: COAL[2])); g=s.G(f'pb{i}',f'pd{i}_1',(x,y-7,z)); s.ball(g,(x,y-9.5,z),3,lambda X,Y,Z,nx,ny,nz,i_,j_: COAL[1] if i_%3==1 or ny>0 else lit(EMB[2 if Y<y-9 else 3]))
    sway(s,pods,2); burn(s,r'la\d.*',.6,.1); burn(s,r'hd|mz|jw',crack=.01); burn(s,r'ch|tor|ua.|sh.',crack=.012); sway(s,ms,.8); sway(s,lf,2)
def crust(s,par,c,R,n,rp,pre,thick=3,gap=.0,core=True):
    """갈라진 숯 껍질로 덮인 공. 판 하나하나가 따로 솟고 가라앉으며, 틈으로 안쪽 불빛이 보인다"""
    x,y,z=c; out=[]; W_=R*4.0/math.sqrt(n)*(1-gap)
    if core:
        for a,b,q in((1,.45,.45),(.45,1,.45),(.45,.45,1),(.8,.8,.45),(.8,.45,.8),(.45,.8,.8),(.68,.68,.68)):
            w,h,d=(2*max(1,round((R-thick*.7)*v)) for v in(a,b,q)); s.B(par,x-w/2,y-h/2,z-d/2,w,h,d,lambda X,Y,Z,nx,ny,nz,i,j: lit(EMB[int(clamp(1,4,1.6+3.4*vn(X*.35,Y*.35,Z*.35)))]),.003*w)
    for i in range(n):
        v=1-2*(i+.5)/n; a=i*2.39996; rr=math.sqrt(1-v*v); el=dgr(math.asin(v)); h_=h3(i,1,2); k=h3(i,3,5); up=R-thick*.5+thick*.55*(h_-.4); w=max(2,round(W_*(.86+.3*k))); hh=max(2,round(W_*(.84+.32*h_))); th=max(1,round(thick*(.8+.5*k)))
        g=s.G(f'{pre}{i}',par,c,(0,dgr(a),0)); g2=s.G(f'{pre}t{i}',g,c,(el,0,0)); g3=s.G(f'{pre}p{i}',g2,(x,y,z-up),(10*(h_-.5),10*(k-.5),40*(k-.5)))
        def plate(X,Y,Z,nx,ny,nz,a_,b_,w=w,hh=hh,k=k,h_=h_,v=v):
            if nz>0: return lit(EMB[2])
            if not nz: return lit(EMB[2]) if (Z>z-up+.2) and vn(X*.5+i,Y*.5)>.62 else sh(rp,.7+ny*.6,0,0)      # 옆면 안쪽은 달아오른다
            e=min(a_,b_,w-1-a_,hh-1-b_); base=1.7+1.5*v+1.7*(vn(X*.45+i*3,Y*.45,k*9)-.45)+(.9 if b_==0 else 0)-(1.1 if b_==hh-1 else 0)
            if abs(vn(X*.3+i*1.7,Y*.3,h_*7)-.5)<.03 and e>0: return lit(EMB[1])
            return sh(rp,base-(.5 if e==0 and b_ else 0),a_,b_)
        s.B(g3,x-w/2,y-hh/2,z-up-th/2,w,hh,th,plate); 
        if k>.62 and w>3: s.B(g3,x-w*.25,y-hh*.3,z-up-th/2-1,max(1,w*.5),max(1,hh*.55),1,plate)
        out.append((g3,v,a,h_))
    return out
def blacksun():
    s=W('x',9); s.m.name='blacksun'; s.keep='.*'; R=30; RK=ramp('0a0708 161012 241a1a 382a28 54403a 7c6256'); C=(0,0,0); s.G('all','b',C); pl=crust(s,'all',C,R,120,RK,'q',7)
    # 떨어져 나와 도는 껍질 조각
    s.G('belt','b',C,(14,0,-16)); sh_=[]
    for i in range(22):
        a=16.4*i+8*h3(i,2,2); d=R+9+9*h3(i,5,1); k=h3(i,7,3); g=s.G(f'z{i}','belt',C,(0,a,0)); g2=s.G(f'zz{i}',g,(0,(k-.5)*7,-d),(50*k,90*k,70*k)); w,h,l=(round(2+4*h3(i,4,q)) for q in(1,2,3)); s.B(g2,-w/2,(k-.5)*7-h/2,-d-l/2,w,h,l,lambda X,Y,Z,nx,ny,nz,a_,b_,i=i: lit(EMB[1+(a_+b_)%2]) if nz>0 or ny<0 and i%2 else sh(RK,2.4+ny*1.2+vn(X,Y,Z)*1.6,a_,b_)); sh_.append(g2)
    for name,T in(('idle',8),):
        s.clip(name,T,8); s.mv('all',lambda t:(0,360*t/T,0)); s.mv('belt',lambda t:(0,-360*t/T,0))
        for g,v,a,h_ in pl: s.mv(g,None,lambda t,v=v,a=a,h_=h_:(0,0,-1.5-1.5*sn(TAU*t/T*2+a*2+v*3)-(2.4*max(0,sn(TAU*t/T+h_*20))**6)))
        for i,g in enumerate(sh_): s.mv(g,lambda t,i=i:(360*t/T*(1 if i%2 else -1),0,360*t/T))
    _save(s,OUT)
def corona():
    """늘 보는 쪽을 향하는 불꽃 갈기. 안쪽은 희고 끝으로 갈수록 붉고 성기다"""
    s=W('x',9); s.m.name='corona'; fl=[]; FR=ramp('3c0a06 7c1808 c43c0c f06c18 ffa838 ffdc88 fff6d8')
    for k,(n,r_,L,w,z,b) in enumerate(((24,27,(6,5,5,4),9,3,-.8),(26,28,(4,4,3,3),7,1.6,.4),(36,29,(2,2,1),5,.4,2.4))):
        for i in range(n):
            a=360/n*i+k*7; m=1+.55*sn(i*2.7+k)+(.5 if i%6==k else 0); g=s.G(f'r{k}_{i}','b',(0,0,z),(0,0,a)); off=0; par=g; nn=[]; sg=[max(2,round(l*m)) for l in L]; tot=sum(sg)
            for j,l in enumerate(sg):
                q=s.G(f'f{k}_{i}_{j}',par,(0,r_+off,z),(0,0,0 if j==0 else (9 if i%2 else -9))); 
                def fp(f,a_,b_,w_,h_,off=off,tot=tot,k=k,i=i,b=b):
                    t=(off+h_-1-b_+.5)/tot; x=abs(a_+.5-w_/2+(1.2*sn(t*7+i))); hw=w_/2*(1-t)**.75*(.8+.35*sn(t*8+i))+.3
                    if x>hw: return None
                    c=6.3-6.2*t-1.8*x/max(1,hw)+b*.35+.8*(vn(a_*.6+i*3,(off-b_)*.3)-.5)
                    if t>.6 and vn(a_*.8+i,(off-b_)*.5,k)>1.25-t*.7: return None
                    return lit(FR[int(clamp(0,6,c))])
                s.k+=1; s.m.C(f'c{s.k}',q,(-w/2,r_+off,z),(w,l,0),fp,.02*k); par=q; off+=l; nn.append(q)
            fl.append((nn,i,k))
    T=4; s.clip('idle',T,14)
    for nn,i,k in fl:
        for j,b in enumerate(nn): s.mv(b,lambda t,i=i,j=j,k=k:(0,0,(4+5*j)*sn(TAU*t/T*(1+k%2)+i*1.9-j*.9)),None,(lambda t,i=i,k=k:(1,1+.28*sn(TAU*t/T*(2+k)+i*2.6),1)) if j==0 else None)
    _save(s,OUT)
def sun(s):
    """해가 가려진 순간의 해바라기: 검은 얼굴 둘레로 가는 빛의 고리, 겹겹이 처진 마른 꽃잎, 바닥까지 끌리는 잎 로브"""
    kill(s,r'wg.*|bee\d|bw.*|br-?1.*|brl.*|col.*|pz\d_.*|cz\d|sk\d_.*|mo\d+|sl[lr]|an[lr]\d+'); kill(s,r'hd|orb|co[12]|ray2?',False)
    GO=ramp('1e100a 3e2212 66401e 8e6030 b08448 cfa968'); DK=ramp('140b0a 2a1512 44241c 623828 805038 a07050'); HIDG=ramp('1c0f0a 3a2012 5c361c 80522a a4743c c89c58'); s.keep=r'ec.*|or.*|co.*|ey.*|rm\d+|sd\d+'
    BR=lambda t:min(1,.5+.75*sm(0,.4,t))*math.sqrt(max(0,1-max(0,(t-.5)/.5)**2.2))
    # 활처럼 휘어 고개 숙인 목
    move(s,'hd',18); p='hip'; y=46
    for k,(l,r_,w) in enumerate(((8,16,4.4),(6,-24,4),(5,-34,4),(4,-26,3.4))):
        g=s.G(f'ar_{k}',p,(0,y,0),(r_,0,(4,-7,5,3)[k])); s.B(g,-w/2,y-.8,-w/2,w,l+1.2,w,wd(OLV,2,k)); s.B(g,-w/2-.5,y-.6,-w/2-.5,w+1,1.2,w+1,wd(OLV,3.4,k+1))
        for q in(-1,1):
            if k<3: s.blade(f'nl{k}{q}',g,(q*w*.4,y+2,0),(-64+14*k,-q*(70+30*k),0),6,[(5,0),(5,-34)],DK,POINT,'leaf',True,.8,4.6,share=f'nl{k}')
        p=g; y+=l
    grp(s,'hd')['parent']=p; tilt(s,'hd',30,0,5); hy=59+18; pt=[]
    # 뒤통수: 둥근 꽃받침
    s.ball('hd',(0,hy,0),9,lambda x,y,z,nx,ny,nz,i,j: sh(DK,1+1.6*vn(x*.3,y*.3,z*.3),i,j),9,4)
    for i in range(12): g=s.G(f'sc{i}','hd',(0,hy,3),(0,0,30*i+9)); s.blade(f'sb{i}',g,(0,hy+3,3.4),(34-6*(i%2),0,0),9,[(7,0),(7,-26)],OLV,POINT,'leaf',True,.8,4.6,share='sb')
    # 꽃잎 네 겹. 아래쪽일수록 힘없이 처진다
    for k,(n,w,L,t,rp,z,r0,lo,hi) in enumerate(((13,12,(12,12),16,DK,2,7,.6,4.6),(14,11,(11,10),2,GO,1,7.4,.4,3.6),(13,10,(9,8),-14,GO,-.4,7.8,1,4.6),(12,7,(5,4),-12,GO,-1.4,9.4,1.6,5))):
        for i in range(n):
            a=360/n*i+k*11; low=(1-cs(rad(a)))/2; g=s.G(f'pz{k}_{i}n','hd',(0,hy,z),(0,0,a+3*sn(i*4.1))); e=(i*7+k*3)%5; nn=s.blade(f'qt{k}_{i}',g,(0,hy+r0,z),(t-10*low+3*sn(i*2.7),0,3*sn(i*5)),w-(e==0),[(L[0],0),(L[1]-(e==1)*2,-16-24*low-6*(e==2))],rp,BR,'leaf',True,lo,hi,share=f'qt{k}{e in(0,)}{e==1}'); pt.append((nn,i,k))
    # 얼굴: 볼록하게 솟은 씨앗 밭. 씨가 나선으로 박혀 있고, 눈과 입 자리는 깊이 패어 안쪽 불빛이 비친다
    BLK=ramp('070405 100a0a 1a1210 2a1c18'); SDS=ramp('120a08 26170f 40281a 603e26 8a6036 b88a50'); s.G('ecl','hd',(0,hy,-3)); dome=lambda r_:5.4*math.sqrt(max(0,1-(r_/14.4)**2)); s.keep+='|ek.*'
    for w,h,d in((26,10,4),(10,26,4),(20,18,4),(18,20,4),(16,16,7)): s.B('ecl',-w/2,hy-h/2,-3-d/2-(1 if d==7 else 0),w,h,d,lambda x,y,z,nx,ny,nz,i,j: sh(BLK,.6+1.3*vn(x*.4,y*.4),0,0),.003*w)
    eye=lambda x,y,q,g=0:(lambda u,v:(u/(4.3+g))**2+(v/(2.1+g*.8))**2)((x-q*5.6)*cs(.34)+(y-1.6)*q*sn(.34),-(x-q*5.6)*q*sn(.34)+(y-1.6)*cs(.34))
    mouth=lambda x,y,g=0: abs(x)<6.4+g and abs(y+5.9-.07*x*x+.4*(int(x+19)%2))<1.5+g
    n=230
    for i in range(n):
        r_=13.2*math.sqrt((i+.6)/n); a=i*2.39996; x,y_=r_*sn(a),r_*cs(a)
        if min(eye(x,y_,-1),eye(x,y_,1))<1.05 or mouth(x,y_): continue
        rim=min(eye(x,y_,-1,1.3),eye(x,y_,1,1.3))<1; brow=rim and y_>1.6+.35*(abs(x)-5.6); z=-3.6-dome(r_)-(1.2 if brow else .3 if rim else 0); h_=h3(i,3,1); g=s.G(f'ek{i}','ecl',(x,hy+y_,z),(y_*2.4,-x*2.4,-dgr(a)))
        w=2 if r_>3 else 1
        s.B(g,x-w/2,hy+y_-1,z,w,2,3,lambda X,Y,Z,nx,ny,nz,a_,b_,r_=r_,h_=h_,rim=rim,brow=brow: (lit(EMB[1]) if rim and not brow and ny*sn(1)>0 else SDS[int(clamp(0,5,1.5+y_*.085-abs(x)*.03+h_*1.3+(1 if b_==0 and nz<0 else 0)+(1.2 if ny>0 else 0)-(1.2 if ny<0 else 0)+(1.2 if brow else -.9 if rim else 0)))]),0,None)
    for q in(-1,1):   # 눈두덩 깊숙이 박힌 불빛. 가운데가 가장 밝고 가장자리로 갈수록 붉게 식는다
        g=s.G(f'ey{q}','ecl',(q*5.6,hy+1.6,-7),(0,0,q*19))
        def iris(x,y,z,nx,ny,nz,i,j,q=q):
            d=math.hypot((x-q*5.2)*.6,(y-hy-1.6)*1.05); return lit(EMB[4 if d<.9 else 3 if d<1.6 else 2 if d<2.2 else 1])
        s.B(g,q*5.6-4,hy+1.6,-8.2,8,1,1,iris); s.B(g,q*5.6-3,hy+.6,-8.2,6,1,1,iris); s.B(g,q*5.6-2,hy-.4,-8.1,4,1,1,iris); s.B(g,q*5.2-1,hy+.8,-8.8,2,2,1,lambda *a: lit(rgb('#fff0c0')))
    for i in range(-6,7): yy=hy-5.9+.07*i*i-.4*(int(i+19)%2); s.B('ecl',i-.5,yy-.5-(i%2)*.5,-8.5+.045*i*i,1,1+(i%2),2,lambda *a,i=i: lit(EMB[3 if abs(i)<2 else 2 if abs(i)<5 else 1]))
    # 얼굴 테: 뒤에서 새어 나오는 가는 빛과 그 위로 겹친 뾰족한 속잎
    for i in range(36): g=s.G(f'ecr{i}','ecl',(0,hy,-3),(0,0,10*i)); s.B(g,-1.5,hy+13,-4.2,3,1,1,lambda *a: lit(EMB[3]),0,'ecr')
    fl=[]
    for i in range(24):
        g=s.G(f'eb{i}','ecl',(0,hy,-3),(0,0,15*i+4)); fl.append(s.blade(f'br{i}',g,(0,hy+12.4,-4.4-(i%2)*.5),(-8-10*(i%2)+5*sn(i*3),0,4*sn(i*5)),5-(i%3==0),[(4+i%3,0),(3,22)],(GO,HIDG)[i%2],POINT,'leaf',True,.6,5,share=f'br{i%2}{i%3}')[0])
    # 치마: 잘록한 허리에서 종처럼 퍼졌다가 끝이 말려 올라가는 잎. 층마다, 잎마다 길이와 너비가 다르다
    ck=[]; SER=lambda t:BR(t)*(1-.2*((t*7)%1)*(t>.25)); WN2=ramp('1a0c0e 34181a 542a2a 74423c 966052 b88a72')
    def skirt(k,n,y0,r_,W0,L0,var,bend,rp,lo,hi,off,gapA=0,back=0,sty='leaf'):
        for i in range(n):
            a=360/n*i+off+5*sn(i*3.7+k); d=(a+180)%360-180
            if abs(d)<gapA: continue
            m=h3(i,k,4); bk=(1-cs(rad(a)))/2; l=L0*(1-var/2+var*m)*(1+back*bk**2); w=round(W0*(.82+.36*h3(i,k,8))); f=(.26,.26,.26,.22)
            ck.append(s.blade(f'ck{k}_{i}','hip',(-r_*sn(rad(a)),y0,-r_*cs(rad(a))),(bend[0]+5*sn(i*2.3),a,6*sn(i*4.7)),w,[(max(2,l*f[j]),0 if j==0 else bend[j]+(5*sn(i*3+j)),0 if j==0 else 4*sn(i*5+j)) for j in range(4)],rp,SER if k in(1,2) else BR,sty,True,lo,hi,share=f'ck{k}{w}{round(l)}'))
    skirt(0,12,35,2.4,12,36,.12,(-148,-18,4,20),DK,.2,2.6,8,0,.12)            # 어두운 속치마
    skirt(1,11,37,2.8,12,33,.42,(-132,-24,0,40),WN2,.4,4.4,0,20,.34)          # 앞이 갈라지고 뒤가 끌리는 긴 자락
    skirt(2,9,39.5,3,11,21,.5,(-116,-34,-4,50),GO,.2,4,14,14)                  # 황금빛 마른 잎
    skirt(3,8,41,3,7,11,.4,(-104,-44,10,60),HIDG,.6,4.8,30)                    # 허리의 짧은 잎
    for i in range(7): a=rad(-60+20*i); ck.append(s.blade(f'cu{i}','hip',(-3.2*sn(a)*1,41,-3.2*cs(a)),(-158+6*(i%2),-60+20*i,0),3,[(5+(i*5)%4,0),(5,8),(4,14)],OLV,POINT,'leaf',True,1.5,5,share=f'cu{i%2}{(i*5)%4}'))   # 허리에서 늘어진 가는 덩굴 끝
    CS=lambda x,y,z,nx,ny,nz,i,j: sh(WN2,3.6+ny,i,j) if (int(y)+int(abs(x)+.5))%4==0 else sh(DK,1.6+1.3*(1-abs(x)/4)+(.8 if nz<0 else 0),i,j)
    s.B('hip',-3,38,-2.6,6,7,5,CS); s.B('hip',-3.6,43.4,-3,7,3,6,CS); s.B('hip',-3.4,40.4,-3,7,1,6,lambda *a: sh(GO,3+a[6]%2,0,0))
    s.G('gem','hip',(0,41,-3.4),(0,0,45)); s.B('gem',-1.5,39.5,-4.2,3,3,1,lambda x,y,z,nx,ny,nz,i,j: lit(EMB[3 if i==1 and j==1 else 2]) if nz<0 else GO[2]); s.keep+='|gem'
    for k,(n,y0,L0,t,rp,w) in enumerate(((9,46.4,13,-138,WN2,9),(8,47.4,9,-116,GO,8))):   # 어깨 덮개
        for i in range(n): a=360/n*i+k*20; l=L0*(.8+.4*h3(i,k,2)); ck.append(s.blade(f'mt{k}_{i}','hip',(-2*sn(rad(a)),y0,-2*cs(rad(a))),(t+5*sn(i*3),a,5*sn(i*4)),w,[(l*.4,0),(l*.35,-16),(l*.25,34)],rp,SER,'leaf',True,.4,4.6,share=f'mt{k}{round(l)}'))
    for q,n in((-1,'l'),(1,'r')):   # 넓은 소매
        for i,a in enumerate((q*90,q*30,q*150,-q*90)): ck.append(s.blade(f'sv{n}{i}','fa'+n,(q*4.5-1.2*sn(rad(a)),30,-1.2*cs(rad(a))),(-160,a,0),8,[(5,0),(6,18)],(WINE,DK)[i%2],BR,'leaf',True,.4,4,share=f'sv{i%2}'))
        s.blade('sp'+n,'ua'+n,(q*4.5,43,0),(-128,-q*90,0),12,[(6,0),(6,-26)],GO,BR,'leaf',True,.4,4.4,share='spl')
    # 두 손 사이의 검은 해: 둥근 알과 맞물려 도는 두 고리
    oc=(0,35,-16)
    crust(s,'orb',oc,5.4,34,ramp('0a0708 161012 241a1a 382a28 54403a 7c6256'),'orp',2)
    for m,R_,n in(('co1',7.4,20),('co2',9.4,26)):
        for i in range(n):
            if (i%(n//2))<(3 if m=='co2' else 0): continue
            g=s.G(f'{m}s{i}',m,oc,(0,0,360/n*i)); s.B(g,-1.3,35+R_-.5,-16.5,2.6,1,1,lambda *a,m=m: lit(EMB[3 if m=='co1' else 2]),0,m+'s')
            if m=='co1' and i%5==0: s.B(g,-.5,35+R_+.4,-16.4,1,3,.8,lambda *a: lit(EMB[2]),0,'co1t')
    burn(s,r'qt[01]_.*',.22,0); burn(s,r'ck[012]_.*',.3,.02)
    for g in s.m.groups:
        if g['name'].startswith('sp') and g['name'] in('spl','spr'): pass
    def go(n,T):
        k=max(1,round(T/2.4)); f=2 if n=='walk' else 1
        s.mv('ar_1',lambda t:(2.4*sn(TAU*t/T*k),0,2*sn(TAU*t/T))); s.mv('ar_2',lambda t:(3*sn(TAU*t/T*k-.7),0,2*sn(TAU*t/T-.7))); s.mv('ecl',scale=lambda t:1+.025*sn(TAU*t/T*2*k))
        for i,g in enumerate(fl): s.mv(g,lambda t,i=i:(6*sn(TAU*t/T*k+i*1.3),0,0))
        for nn,i,z in pt:
            for j,b in enumerate(nn): s.mv(b,lambda t,i=i,j=j,z=z:((1.4+2.4*j)*sn(TAU*t/T*k+i*.7-j*.8+z),0,0))
        for i,nn in enumerate(ck):
            for j,b in enumerate(nn): s.mv(b,lambda t,i=i,j=j:(f*(1.2+1.8*j)*sn(f*k*TAU*t/T-j*.8+i*1.1),0,1.2*sn(f*k*TAU*t/T+i)))
        if n=='act': s.mv('orb',pos=lambda t:(0,54*sm(.35,1,t),15*sm(.35,1,t)),scale=lambda t:max(.01,(1+.5*sm(.3,.8,t))*(1-sm(.82,1.02,t))+sm(2.35,2.7,t))) 
        for e in(1,-1): s.mv(f'ey{e}',scale=lambda t:(1,max(.12,1-1.1*math.exp(-((t-T*.62)/.07)**2)),1))
    over(s,go)
def trap(s):
    FU,RB=M['FU'],M['RB']; kill(s,r'che|wai|hip|nk',False); kill(s,r'mn\d.*'); bn=lambda sd: wd(BONE,2.4,sd); HD_=ramp('1a1412 2e2420 48382e 665040 86705a')
    seg=lambda z:'che' if z<2 else 'wai' if z<14 else 'hip'
    for i in range(12): z=-15+i*3.6; w=4 if i%2 else 3.4; s.B(seg(z),-w/2,33.4,z-1.2,w,3.6,2.8,bn(i)); s.B(seg(z),-3.4,34.4,z-.5,6.8,1,1,bn(i))
    for i,(z,l,o) in enumerate(((-13,1.05,56),(-9.4,1.14,62),(-5.8,1.16,64),(-2.2,1.1,62),(1.4,1,58),(4.8,.84,54),(8,.62,50))):   # 드러난 갈비
        for q in(-1,1):
            c=s.chain(f'ri{i}{q}_',seg(z),(q*1.4,35,z),[(7*l,8,q*o),(7*l,2,-q*24),(5.4*l,0,-q*42),(3.4*l,0,-q*40)],[2,2,1.6,1.4],bn(i))
    s.B('che',-1.5,17.4,-15,3,2,13,bn(3)); s.G('emc','che',(0,27,-6)); s.ball('emc',(0,27,-6),4.4,lambda x,y,z,nx,ny,nz,i,j: (lambda e: lit(EMB[3 if e<.05 else 2]) if e<.13 else sh(COAL,1+3*vn(x,y,z),i,j))(abs(vn(x*.3,y*.3,z*.3)-.5)))
    for k,(x,y,z,w,h,d) in enumerate(((-4.5,28,14,9,8,8),(-3,25,16,6,6,7))): s.B('hip',x,y,z,w,h,d,wd(HD_,2,k+4))
    for q in(-1,1): s.B('hip',q*4-1.2,27,15,2.4,11,6,bn(q+2)); s.B('nk',q*2.4-1,27,-24,2,3,10,wd(HD_,2,q+3))
    for i in range(4): s.B('nk',-2,29.4,-17-i*2.8,4,4,2.4,bn(i+5)); spine(s,f'ns{i}','nk',(0,33,-17-i*2.8),(30,0,0),6,1.6,STR,12,False)
    tt=[]
    for i,(p,x,y,z,ry,L,w) in enumerate((('che',-6,37,-11,-96,3,10),('che',6,37,-9,84,3,10),('che',-6,37,-3,-84,2,8),('wai',5.4,36.6,3,96,3,9),('wai',-5,36.6,9,-90,2,8),('hip',5,37,17,88,3,9),('hip',-5,37,20,-94,3,9),('nk',-4,34,-19,-100,2,7),('nk',4,34,-22,84,2,7),('che',-3,18.6,-8,-90,2,6),('che',3,18.6,-4,90,2,6))): tt.append(ragged(s,f'tt_{i}',p,(x*.7,y,z),(-140 if y>30 else -176,ry,0),w,[(7,0),(7,-26 if y>30 else 0),(6,-8)][:L],(ROSE,STR,OLV)[i%3],f'tx{w}{L}{i%3}',.3,4))   # 뼈에 걸린 마른 가죽
    for k,(n,l,z,t) in enumerate(((14,27,-11,62),(13,23,-14,46),(11,17,-17,30))):   # 목을 두른 마른 잎 갈기
        for i in range(n):
            a=360/n*i+k*13
            if abs((a%360)-180)<30: continue
            g=s.G(f'mg{k}_{i}','nk',(0,29,z),(0,0,a)); tt.append(s.blade(f'mk{k}_{i}',g,(0,32.4,z),(t+6*sn(i*2.6),0,5*sn(i*4)),11-k,[(l*.5,0),(l*.5,16)],(WINE,HID,WINE)[k],POINT,'leaf',True,.5,4.6,share=f'mk{k}'))
    for q in(-1,1): 
        for i in range(0): spine(s,f'mz{q}{i}','nk',(q*2.4,33,-15-i*3),(40,0,-q*(40+14*(i%2))),9-i,1.5,STR,12,False)
    key={c:i for i,c in enumerate(FU)}; kr={c:i for i,c in enumerate(RB)}
    burn(s,r'up|lo|bw.*',crack=.006,swap=lambda q: rs(BONE,len(FU))[key[q]] if q in key else rs(BONE,len(RB))[max(0,kr[q]-1)] if q in kr else q)
    burn(s,r'fu.|hu.|hm.',crack=.007); burn(s,r'tt_.*|er[ls].*|fe.*',.5,.2); sway(s,tt,1)
    over(s,lambda n,T: s.mv('emc',scale=lambda t:1+.13*sn(TAU*t/T*max(1,round(T*1.4)))))

def calm(s,k=.55,top=1.16,low=.72,need=3):
    """자잘한 점을 가라앉힌다: 이웃 칸과 섞어 결을 크게 만들고, 외톨이 불씨는 숯으로 돌리고, 위는 밝고 아래는 어둡게 해 덩어리가 보이게 한다"""
    ys=[c['org'][1] for c in s.m.cubes]; Y0,Y1=min(ys),max(c['org'][1]+c['size'][1] for c in s.m.cubes)
    for c in s.m.cubes:
        if re.fullmatch(getattr(s,'keep','-'),c['group']): continue
        p0,o,sz=c['paint'],c['org'],c['size']; memo={}
        def P(f,i,j,w,h,p0=p0,memo=memo):
            q=(f,i,j,w,h)
            if q not in memo: memo[q]=p0(f,i,j,w,h) if 0<=i<w and 0<=j<h else None
            return memo[q]
        def p(f,i,j,w,h,P=P,o=o,sz=sz):
            q=P(f,i,j,w,h)
            if q is None: return None
            N=[P(f,i+a,j+b,w,h) for a in(-1,0,1) for b in(-1,0,1) if a or b]; N=[n for n in N if n]
            if len(q)==4:
                if sum(len(n)==4 for n in N)>=min(need,len(N)) or w*h<=8: return q
                M_=[n for n in N if len(n)<4]; q=tuple(sum(n[e] for n in M_)//len(M_) for e in range(3)) if M_ else COAL[2]
            M_=[n for n in N if len(n)<4]
            if M_: q=tuple(q[e]*(1-k)+k*sum(n[e] for n in M_)/len(M_) for e in range(3))
            v=1. if f in('up',) else .84 if f=='down' else 1.08-.2*j/max(1,h-1) if h>4 else 1.
            t=(o[1]+sz[1]*(1-j/max(1,h)) if f not in('up','down') else o[1])
            v*=low+(top-low)*sm(Y0-4,Y0+(Y1-Y0)*.8,t)
            return tuple(int(clamp(0,255,round(z*v/3)*3)) for z in q)
        c['paint']=p
def disc(s,g,x,y,z,n,fn):
    s.B(g,x-n/2,y-n/2,z,n,n,1,lambda X,Y,Z,nx,ny,nz,i,j: fn(math.hypot(X-x,Y-y),X-x,Y-y) if nz else None)
HID=ramp('2a1c16 4a3024 6c4a34 8e6a48 b08c60 ccac7c'); WINE=ramp('22120f 3e201f 5c312e 7a4840 98665a b48a78')

# 재질 바꾸기: 원래 함수가 쓰는 색 띠를 마른 색으로 갈아 끼운다
if NAME=='blacksun': blacksun(); corona(); sys.exit()
MOD=dict(vine=vine,poison=poison,charm=charm,melon=melon,tree=tree,sun=sun,trap=trap)[NAME]; M={}
if NAME in('charm','tree'):
    import charm as CH; walkkit_src=CH
    from charm import smo
    put(CH.LEAF,STR); put(CH.GOLDL,EMB)
    if NAME=='charm':
        for a,b in((CH.P1,ramp('2a1618 4a2a2c 6c4242 8c5e58 a87e74 c4a294 dcc4b4')),(CH.P2,ramp('46302e 6c4e48 907068 b09488 ccb6a8 e2d2c4 f2e8dc')),(CH.RIM,ramp('5c3028 a04820 e87820')),(CH.HR,ramp('2c2422 4a3e3a 6c5e56 90827a b4a89c d4cabe')),(CH.SK,ramp('8c7a72 b4a298 d0c2b6 e4dacf f2ece4')),(CH.CO,ramp('16100e 2c201c 463430 665048 8a7262 b09a84')),(CH.GD,EMB)): put(a,b)
        SW={'#e83c98':'#ff8a28','#ff9cd0':'#ffd080','#8c1c6c':'#4a1c10','#b02878':'#8c3410','#4c1038':'#1e1412','#ffa8b0':'#c89c8c','#d84870':'#7c4038','#ff5c9c':'#c8440c','#ff94c0':'#6c4442','#d83478':'#3a2422'}; CH.rgb=lambda h: rgb(SW.get(h,h)); CH.ramp=lambda t: ramp(t); FN=CH.charm
    else:
        import spirit as SP
        for a,b in((SP.WD,BARK),(SP.PW,ASHG),(SP.DW,COAL),(SP.LV,ramp('2a2620 443e34 645c4c 888068 aca488 ccc6ac e4e0cc')),(SP.GO,EMB),(SP.BL,ROSE)): put(a,b)
        SP.rgb=lambda h: rgb({'#fffbd0':'#ffe08c','#1c1210':'#0e0a0a'}.get(h,h)); FN=SP.spirit
else:
    import walkers as WK
    put(WK.LEAF,STR); put(WK.STEM,OLV); put(WK.GOLDL,EMB)
    T={'0c2c22':('VN',ramp('100c0a 2a2014 463620 685230 8c7446 b09a68 d0be90')),'6c8c3c':('BL',ramp('5c4c3c 847260 ac9a84 ccbca4 e6dcc8')),'3c0818':('MO',ramp('140808 34100c 6c200c b8480c f08c28')),
       '1c0832':('PU',ramp('100c0e 221a1c 3a2e2e 584846 7c6a64 a4948a c8bcb0')),'4c3c5c':('FL',ramp('3c342e 5e544c 847a70 aca296 cec6ba e8e2d8')),'2c7c1c':('TX',EMB),
       '0a2c18':('RD',ramp('16150e 2c2a1a 484628 6a6438 8c844c aca068 ccc490')),'7c0c20':('FLS',EMB),'e84c10':('HOT',ramp('c8440c f87c1c ffb03c ffe08c')),
       'b85c08':('YL',ramp('241610 402818 5e3c20 7e562c 9c743e bc9860')),'a04408':('OR',ramp('140e0c 261a16 3c2a22 563e30 745840 947a5c')),'d89040':('SK',ramp('3a2c20 584430 7a6044 9c8260 bca684')),'2c1408':('SD',ramp('0c0908 1a1310 2c201a 443228 604a3a')),'ff9c18':('SU',ramp('3c0c08 7c1c08 c8440c f87c1c ffc060')),
       '0a1a14':('FU',ramp('14100e 281e1a 3e3028 5a483a 786450 98846c b8a68c')),'1c0c10':('RB',ramp('1c0e0c 341a16 502c24 704234 906050')),'24040c':('MO2',ramp('140808 2c0e0a 54180c 98300c e06818 ffb050')),'b8a878':('TT',ramp('a89878 d4c8a8 f4eede')),'18100c':('CL',ramp('100c0a 241a14 40301f 645038'))}
    def rmp(t):
        k=t.split()[0]; n=len(t.split())
        if k in T: r=rs(T[k][1],n); M[T[k][0]]=r; return r
        return ramp(t)
    WK.ramp=rmp; SW={'#ffd83c':'#ff9428','#fff6b0':'#ffe08c','#ff5c8c':'#f87c1c','#ff80a8':'#ffb03c','#7c1834':'#2a1410','#2c1440':'#14100e','#c888e0':'#a08c80','#08140c':'#0c0a0a','#e4f8b0':'#1a1412','#fffcf0':'#2a221c','#5c2408':'#120c0a','#4c1c0c':'#1a100c','#ff9c84':'#5c4030','#c83c3c':'#c8440c','#e07818':'#f87c1c','#ffffff':'#ffe08c','#fff05c':'#ffc850','#d8ff9c':'#f87c1c','#f8ffd8':'#ffb03c','#eafcc0':'#8a7050','#ff9c1c':'#f87c1c'}; WK.rgb=lambda h: rgb(SW.get(h,h)); FN=getattr(WK,NAME)
def save(s,out):
    MOD(s); calm(s); done={None}; todo=list(s.m.groups); out_=[]
    while todo:   # 부모가 늘 앞에 오게 다시 줄 세운다
        nx=[g for g in todo if g['parent'] in done]; out_+=nx; done|={g['name'] for g in nx}; todo=[g for g in todo if g['name'] not in done]
    s.m.groups[:]=out_; s.m.name='awk_'+NAME; _save(s,out)
W.save=save; FN()
