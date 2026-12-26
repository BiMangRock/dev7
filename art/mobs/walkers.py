"""하드 클로리스의 걷는 식물 도안 (다시 그린 판). 실행: python3 walkers.py <결과 폴더> [이름...]
클로리스와 같은 두 배 촘촘한 픽셀이다 (0.5배로 그린다). 앞은 -Z. 동작: idle(서 있기), walk(걸음), act(식물마다의 스킬)"""
import sys
from walkkit import *
OUT=sys.argv[1] if len(sys.argv)>1 else 'out'; os.makedirs(OUT,exist_ok=True)
LEAF=ramp('0f3524 17502c 247038 3d9446 68b854 a0d870 d8f4a8'); STEM=ramp('16402a 22603a 34844a 58a85c 8ccc78 c0e8a0'); GOLDL=ramp('8c5410 c88418 f4b82c ffdc5c fff4b0')
DARK=rgb('#120c14'); WHITE=rgb('#ffffff')
def eyes(rows,pal,x0,y1):
    """얼굴 그림을 앞면의 자리에 얹는다. x0은 그림 왼쪽 끝(+X 쪽), y1은 위쪽 끝"""
    def f(x,y): i=int(math.floor(x0-x)); j=int(math.floor(y1-y)); k=rows[j][i] if 0<=j<len(rows) and 0<=i<len(rows[0]) else '.'; return None if k=='.' else pal[k]
    return f

def vine():
    s=W('vine'); VN=ramp('0c2c22 13452c 1f6636 338844 5cb052 98d468 d4f49c'); BL=ramp('6c8c3c 98b850 c4dc78 e8f4ac fbffdc'); EY=lit(rgb('#ffd83c')); EY2=lit(rgb('#fff6b0')); MO=ramp('3c0818 74102c b82844 e85c68 ffa0a0')
    def hide(yc,rx,along):
        """꼬인 두 가닥 덩굴 비늘. along은 몸을 따라가는 방향"""
        def f(x,y,z,nx,ny,nz,i,j):
            u=z if along=='z' else y; a=math.atan2(x,(y-yc) if along=='z' else -(z-yc)); bel=(ny<0 or (along=='z' and y-yc<-rx*.45)) if along=='z' else (nz<0 and abs(x)<rx*.62)
            if bel: return sh(BL,1+1.6*(1-abs(x)/max(1,rx))+(-1.1 if int(math.floor(u))%3==0 else .5),i,j)
            v=sn(2*a+u*.42); e=abs(v); q=1.2+2.7*e+(.7 if ny>0 or (along=='y' and nz>0 and 0) else 0)
            if e<.2: q=.3
            elif int(math.floor(u+a*3))%3==0: q-=.6
            if along=='z' and y-yc<0: q-=.6
            return sh(VN,q,i,j)
        return f
    N=18; WD=[11,12,12,13,13,13,12,12,11,11,10,9,8,7,6,5,4,3]; par='b'; z=2
    s.G('hub','b',(0,6,2))
    for i,w in enumerate(WD):
        n=f's{i}'; y0=max(2,w*.45); s.G(n,par if i else 'hub',(0,6-(6-y0)*min(1,i/N*1.2),z)); yc=w*.45
        s.B(n,-w/2,0,z-1.5,w,max(2,round(w*.8)),8,hide(yc,w/2,'z')); 
        if w>4: s.B(n,-w/2+1.5,-.4 if 0 else 0,z-1.5,w-3,max(2,round(w*.8))+2,8,hide(yc,w/2,'z'),.02)
        t=round(w*.8)
        if i%2==0 and w>4: s.blade(f'{n}d',n,(0,t+1,z+2),(38,0,0),5 if w>8 else 4,[(5 if w>8 else 4,0),(4,16)],LEAF,POINT,share='dorA' if w>8 else 'dorB')
        if i%3==1 and w>5:
            for q in(-1,1): s.blade(f'{n}l{q+1}',n,(q*(w/2-.5),t-2,z+2),(-14,-q*68,-q*52),6,[(6,0),(6,-20)],LEAF,POINT,share='sideL')
        if i in(3,8,12): s.flower(f'{n}f',n,(2.4 if i%2 else -2.4,t+2.4,z+3),(76,20*i,0),[(5,4,4,18),(5,3,3,46)],ramp('e8a0b8 f8c4d4 ffe0e8 fff4f6 ffffff'),GOLDL,share='sf')
        par=n; z+=5
    # 목
    par='hub'; y=5; zc=2; NL=[(8,24,12),(7,2,12),(7,-10,11),(7,-14,10),(6,-12,9)]
    for i,(l,a,w) in enumerate(NL):
        n=f'n{i}'; s.G(n,par,(0,y,zc),(a,0,0)); s.B(n,-w/2,y-1,zc-w/2,w,l+2,w,hide(zc,w/2,'y'),.02*(i%2)); s.B(n,-w/2+1.5,y-1,zc-w/2-1,w-3,l+2,w+2,hide(zc,w/2,'y')); par=n; y+=l
    # 겹잎 후드: 가운데 잎에 눈 무늬
    HD=ramp('1a5a30 2c7c3c 4aa048 7cc85c b8e87c e8fcb4')
    for q in(-1,1):
        for i,(bn,yy,a,w,L,b) in enumerate((('n4',33,38,11,(9,7),2.6),('n4',30,66,14,(12,8),2),('n3',27,90,15,(13,8),1.4),('n3',23,114,13,(11,7),1),('n2',19,136,11,(9,6),.8))):
            z0=zc+b; g=s.G(f'hd{q+1}{i}z',bn,(q*3,yy,z0),(0,q*10,-q*a)); s.blade(f'hd{q+1}{i}',g,(q*3,yy+1,z0),(4,0,0),w,[(L[0],0),(L[1],-14)],HD,ROUND,share=f'hd{i}')
            if i in(1,2,3): m0=(q*3,yy+L[0]-1,z0-.5); s.B(f'hd{q+1}{i}',m0[0]-2,m0[1]-1,z0-.6,4,4,0,lambda x,y_,z_,nx,ny,nz,i_,j_: None if (i_ in(0,3) and j_ in(0,3)) else lit(rgb('#ffe860')) if i_ in(1,2) and j_ in(1,2) else rgb('#7c1834'),0,'spot')
    # 머리
    hy=y; s.G('head',par,(0,hy,zc),(10,0,0)); s.G('jaw','head',(0,hy+3,zc))
    def skull(x,y,z,nx,ny,nz,i,j):
        if ny<0: return sh(MO,2,i,j)
        v=2.2+1.2*(ny>0)+1.1*(1-min(1,abs(x)/7))*(ny>0)+.8*vn(x*.4,y*.4,z*.4)-(1.4 if abs(abs(x)-3.4)<.6 and ny>0 and z>-8 else 0)
        if nz<0 and z<-15 and abs(abs(x)-1.6)<.6 and abs(y-(hy+7.5))<.6: return DARK
        return sh(VN,v-(.8 if y<hy+4 else 0),i,j)
    s.B('head',-6,hy+3,zc-9,12,7,13,skull); s.B('head',-7,hy+3,zc-6,14,5,9,skull); s.B('head',-4.5,hy+9,zc-7,9,2,10,skull); s.B('head',-4.5,hy+3,zc-16,9,5,8,skull); s.B('head',-3.5,hy+7,zc-14,7,2,7,skull); s.B('head',-3.5,hy+3,zc-18,7,4,3,skull)
    jw=lambda x,y,z,nx,ny,nz,i,j: sh(MO,1.6+(int(z)%2)*.8,i,j) if ny>0 else sh(BL,1.6+(int(math.floor(z))%3!=0)*.9,i,j)
    s.B('jaw',-5.5,hy,zc-9,11,3,12,jw); s.B('jaw',-4,hy,zc-17,8,2,9,jw)
    tooth=lambda x,y,z,nx,ny,nz,i,j: rgb('#fffbe8') if j<3 else rgb('#dfe8a8')
    for q in(-1,1):
        s.G(f'brow{q}','head',(q*5,hy+9,zc-6),(-6,0,q*20)); s.B(f'brow{q}',q*5-2,hy+8.6,zc-11,4,2,9,skull)
        s.B('head',(5.3 if q>0 else -7.3),hy+5.6,zc-9.4,2,3,4,lambda x,y,z,nx,ny,nz,i,j: DARK if (abs(z-(zc-7.9))<.6 and nx) or (nz<0 and i==(0 if q<0 else 1) and 0) else EY2 if y>hy+8 else EY)
        s.G(f'fg{q}','head',(q*3.2,hy+4,zc-15.5),(-10,0,0)); s.B(f'fg{q}',q*3.2-1,hy-2,zc-16.5,2,6,2,tooth,-.15,'fang'); s.B(f'fg{q}',q*3.2-.5,hy-5,zc-15.8,1,4,1,tooth,0,'fangt')
        for t in(0,1): s.B('jaw',q*(3.4+t*.9)-.5,hy+1.6,zc-14+t*4,1,3,1,tooth,0,'tt')
        for i,(a,b,L) in enumerate(((30,24,9),(46,40,8),(62,58,6))): s.blade(f'hn{q}{i}','head',(q*(3.4+i*1.4),hy+10-i*1.6,zc+1),(a,0,-q*b),4,[(L,0),(L-2,18)],LEAF,POINT,share=f'hn{i}')
    s.G('tg','jaw',(0,hy+2.4,zc-13)); tc=lambda *a: lit(rgb('#ff5c8c')) if a[6]%2 else lit(rgb('#ff80a8')); s.B('tg',-.5,hy+2,zc-21,1,1,8,tc); s.G('tg2','tg',(0,hy+2.4,zc-21)); s.B('tg2',-.5,hy+2,zc-24,1,1,3,tc)
    for q in(-1,1): s.G(f'tf{q}','tg2',(0,hy+2.4,zc-24),(0,-q*24,0)); s.B(f'tf{q}',-.5,hy+2,zc-28,1,1,4,tc,0,'tf')
    # 움직임: 몸의 각도가 물결이 되어 머리에서 꼬리로 흐른다
    def body(yaw,pit=lambda i,t:0):
        for i in range(N): s.mv(f's{i}',lambda t,i=i:(pit(i,t),yaw(i,t)-(yaw(i-1,t) if i else 0),0))
    curl=lambda i:-max(0,i-13)*2.6
    T=2; s.clip('walk',T,24); A=lambda i: 16+34*sm(0,9,i); body(lambda i,t:A(i)*sn(i*.52-TAU*t/T),lambda i,t:curl(i)+(1.5*sn(i*.9-TAU*t/T*2) if i>12 else 0))
    s.mv('b',pos=lambda t:(2.6*sn(TAU*t/T+.9),0,0)); NP=(-1.5,-1.9,-2.3,-2.7,-3.1)
    for i in range(5): s.mv(f'n{i}',lambda t,i=i:(2.2*sn(2*TAU*t/T-i*.7),2.5*sn(TAU*t/T-i*.5),4.6*sn(TAU*t/T-i*.55)))
    flick=lambda per:(lambda t:(1,1,clamp(.02,1,1.4*sn(pi*((t%per)/per*2.2)) if t%per<per/2.2 else .02)))
    s.mv('head',lambda t:(-4*sn(2*TAU*t/T-3),-9*sn(TAU*t/T-1),-15*sn(TAU*t/T-1.4))); s.mv('jaw',lambda t:(-3-3*sn(TAU*t/T),0,0)); s.mv('tg',lambda t:(0,10*sn(TAU*t/T*3),0),scale=flick(1))
    for q in(-1,1): 
        for i in range(5): s.mv(f'hd{q+1}{i}',lambda t,i=i,q=q:(5*sn(TAU*t/T-i*.6),0,q*3*sn(TAU*t/T*2-i*.5)))
    T=5; coil=lambda i: (26,)[0]; s.clip('idle',T,12); acc=[0]; [acc.append(acc[-1]+12+22*(i/N)**1.1) for i in range(1,N)]
    body(lambda i,t: acc[i]+5*sn(TAU*t/T-i*.4),lambda i,t:curl(i)*.6)
    for i in range(5): s.mv(f'n{i}',lambda t,i=i:(3*sn(TAU*t/T-i*.6),3*sn(TAU*t/T-i*.5),6*sn(TAU*t/T-i*.6)))
    s.mv('head',lambda t:(-3*sn(TAU*t/T-2),-8*sn(TAU*t/T-1),-17*sn(TAU*t/T-1.5))); s.mv('jaw',lambda t:(-4-4*sn(TAU*t/T*2),0,0)); s.mv('tg',lambda t:(0,12*sn(TAU*t/T*7),0),scale=flick(1.25))
    for q in(-1,1):
        for i in range(5): s.mv(f'hd{q+1}{i}',lambda t,i=i,q=q:(4*sn(TAU*t/T*2-i*.6),0,0))
    s.clip('act',2.2,24); c=ez((0,0),(.7,1),(.86,-.55),(1.15,-.45),(1.8,0),(2.2,0)); open_=ez((0,0),(.66,-20),(.78,-62),(.9,-4),(1.1,-10),(1.6,0),(2.2,0))
    body(lambda i,t:acc[i]*(.55+.45*clamp(-.2,1,c(t)[0]))+3*sn(t*5-i*.5),lambda i,t:curl(i)*.6)
    s.mv('b',pos=lambda t:(0,0,ez((0,0),(.7,8),(.86,-20),(1.15,-19),(2.2,0))(t)[0]))
    for i,(a,b) in enumerate(((14,-44),(8,-26),(0,-6),(-8,10),(-6,20))): s.mv(f'n{i}',lambda t,a=a,b=b:(max(0,c(t)[0])*a+max(0,-c(t)[0]/.55)*b,0,2*sn(t*22)*(t<.7)))
    s.mv('head',lambda t:(max(0,c(t)[0])*-14+max(0,-c(t)[0]/.55)*42,0,0)); s.mv('jaw',lambda t:(open_(t)[0],0,0)); s.mv('tg',scale=lambda t:(1,1,.02))
    for q in(-1,1):
        for i in range(5): s.mv(f'hd{q+1}{i}',lambda t,i=i:(0,0,0),scale=lambda t:1+.22*max(0,c(t)[0]))
    s.save(OUT)

def bark(BK,MS,moss=.5,seed=0,glow=None):
    """굵은 골과 이끼가 있는 나무껍질"""
    def f(x,y,z,nx,ny,nz,i,j):
        u=(x if nz else z if nx else x+z*.6)+3*vn(y*.09+seed,seed*3.1)*2; g=abs((u*.9)%6-3); n=vn(x*.16+seed,y*.12,z*.16)
        if ny>0 and n>1-moss*1.35: return sh(MS,1.2+3*vn(x*.4,z*.4,seed),i,j)
        k=vn(x*.22+9,y*.05,z*.22+seed)
        if not ny and k>1-moss*.62 and vn(x*.7,z*.7,y*.18)>.42: return sh(MS,.8+2.6*vn(x*.5,y*.5,z*.5),i,j)
        if ny: r=math.hypot(x*.7,z*.7); return sh(BK,2.4+1.2*sn(r*2),i,j)
        if glow and g<.75 and vn(x*.12+4,y*.1,z*.12)>.6: return lit(sh(glow,1+2*n,i,j))
        return sh(BK,.4+g*.95+1.3*n-(1.2 if (int(y+u*.4)%9==0 and g>1) else 0),i,j)
    return f
def tuft(s,n,parent,c,r,rp,bl=None,k=0):
    """잎 뭉치: 가장자리가 삐죽한 상자 셋"""
    s.G(n,parent,c,(0,k*31%50-25,k*17%20-10))
    def f(x,y,z,nx,ny,nz,i,j):
        dx,dy,dz=(x-c[0])/r,(y-c[1])/(r*.72),(z-c[2])/r; d=math.sqrt(dx*dx+dy*dy+dz*dz); q=h3(i*1.3+k,j*1.7,nx*3+ny*5+nz*7)
        if d>1.05+.28*q or q<.05: return None
        if bl and q>.94: return bl[int(q*1000)%len(bl)]
        return sh(rp,1.6+1.9*dy+1.6*vn(x*.45,y*.45,z*.45)-.9*(q<.3)+.8*(ny>0),i,j)
    for a,b,e in((1,.62,.72),(.72,.62,1),(.78,.76,.78)): w,h,d=(2*round(r*a),2*round(r*.72*b*1.2),2*round(r*e)); s.B(n,c[0]-w/2,c[1]-h/2,c[2]-d/2,w,h,d,f)

def tree():
    s=W('tree'); BK=ramp('1c1210 2e1c16 48301f 684a2e 8c6842 b48c5c d4b284'); MS=ramp('1c4426 2c6430 48883c 74ac4c a8cc68 d8ec98'); GL=ramp('2ca05c 5ce484 b4ffa8 f0ffdc'); GR=ramp('16482c 22643a 388444 5ca650 8cc864 c4e88c'); BLS=(rgb('#ffe4f0'),rgb('#ffc4dc'),rgb('#fff8fc'))
    bk=lambda sd,ms=.5,g=None: bark(BK,MS,ms,sd,g); E=lit(rgb('#d8ff8c')); 
    s.G('hip','b',(0,44,2)); s.B('hip',-13,38,-7,26,11,18,bk(1)); s.B('hip',-10,36,-9,20,8,22,bk(2))
    # 다리: 뿌리가 갈라진 기둥
    for q,n in((-1,'l'),(1,'r')):
        s.G('th'+n,'b',(q*12,42,3)); s.B('th'+n,q*12-7,22,-4,14,22,14,bk(3+q)); s.B('th'+n,q*12-5,24,-6,10,16,18,bk(4+q),.02); s.G('kn'+n,'th'+n,(q*12,23,3)); s.B('kn'+n,q*12-6,5,-3,12,19,12,bk(5+q)); s.B('kn'+n,q*12-8,4,-5,16,9,16,bk(6+q,.7))
        s.G('ft'+n,'kn'+n,(q*12,5,3)); s.B('ft'+n,q*12-9,0,-7,18,6,19,bk(7+q,.8))
        for i,(a,L) in enumerate(((-34,11),(-8,13),(20,12),(48,10),(150,9),(205,9))): at=(q*12-7*sn(rad(a*q)),4,2-7*cs(rad(a*q))); g=s.G(f'rt{n}{i}','ft'+n,at,(0,a*q,0)); g2=s.G(f'rt{n}{i}a',g,at,(14,0,0)); s.B(g2,at[0]-2.5,at[1]-3,at[2]-L,5,5,L+2,bk(8+i,.4)); s.G(f'rt{n}{i}b',g2,(at[0],at[1],at[2]-L),(-8,0,0)); s.B(f'rt{n}{i}b',at[0]-1.5,at[1]-3,at[2]-L-6,3,3,7,bk(9+i,.2))
    # 몸통: 가슴 한가운데가 뚫려 심장이 빛난다
    s.G('tor','hip',(0,48,2),(-10,0,0)); s.B('tor',-11,46,-6,22,15,17,bk(12)); s.B('tor',-9,47,-8,18,12,20,bk(13),.02)
    s.G('ch','tor',(0,60,2),(-4,0,0)); s.B('ch',-21,58,-2,42,28,17,bk(14,.55)); s.B('ch',-24,66,1,48,18,14,bk(15,.8)); 
    for q in(-1,1): s.B('ch',q*14.5-7.5,58,-12,15,27,12,bk(16+q,.45,GL)); s.B('ch',q*17-5,62,-14,10,20,14,bk(18+q,.4),.02)
    s.B('ch',-8,80,-13,16,7,13,bk(19,.6)); s.B('ch',-8,54,-10,16,5,12,bk(20))
    core=lambda x,y,z,nx,ny,nz,i,j: lit(sh(GL,3.6-math.hypot(x,y-66)*.36+.8*vn(x*.5,y*.5),i,j)); s.B('ch',-7,58,-5,14,18,3,lambda x,y,z,nx,ny,nz,i,j: lit(sh(ramp('0c2c1c 145034 2ca05c'),2.4-math.hypot(x,y-66)*.14,i,j)))
    s.G('heart','ch',(0,66,-9)); s.ball('heart',(0,66,-9),6,core)
    for i,(y0,a) in enumerate(((60,16),(66,-8),(72,12))):
        for q in(-1,1): g=s.G(f'rib{i}{q}','ch',(q*8,y0,-11),(0,q*14,q*a)); s.B(g,-1 if q>0 else -8 if 0 else -9 if q<0 else 0,y0-1,-13,0+9 if 0 else 9,2,3,bk(22+i,.1)) if q<0 else s.B(g,0,y0-1,-13,9,2,3,bk(22+i,.1))
    # 어깨, 팔, 손
    for q,n in((-1,'l'),(1,'r')):
        s.G('sh'+n,'ch',(q*24,78,5),(0,0,q*6)); s.ball('sh'+n,(q*28,78,5),12,bk(30+q,.95),11,12); s.G('ua'+n,'sh'+n,(q*29,72,5),(6,0,q*5)); s.B('ua'+n,q*29-6,46,-1,12,28,12,bk(32+q,.4)); s.B('ua'+n,q*29-7.5,54,-2,15,12,14,bk(33+q,.5),.02)
        s.G('fa'+n,'ua'+n,(q*29,48,5),(22,0,-q*6)); s.B('fa'+n,q*29-8,22,-3,16,27,16,bk(34+q,.55)); s.B('fa'+n,q*29-9.5,24,-1,19,16,12,bk(35+q,.6),.02); s.B('fa'+n,q*29-7,26,-5,14,14,20,bk(36+q,.6),.01)
        s.G('ha'+n,'fa'+n,(q*29,23,5),(-8,0,0)); s.B('ha'+n,q*29-8,13,-3,16,11,15,bk(37+q,.3))
        for i,(dx,dz,ry) in enumerate(((-5.5,-3,0),(0,-4,0),(5.5,-3,0),(-q*8,6,q*80))):
            at=(q*29+dx,15,5+dz-2); g=s.G(f'fg{n}{i}y','ha'+n,at,(0,ry,0)); s.G(f'fg{n}{i}',g,at,(-16,0,0)); s.B(f'fg{n}{i}',at[0]-2.5,at[1]-9,at[2]-2.5,5,10,5,bk(40+i,.15)); s.G(f'fg{n}{i}t',f'fg{n}{i}',(at[0],at[1]-8,at[2]),(40,0,0)); s.B(f'fg{n}{i}t',at[0]-1.5,at[1]-15,at[2]-1.5,3,8,3,bk(44+i,0))
        tuft(s,'tfA'+n,'sh'+n,(q*31,91,6),13,GR,BLS,3+q); tuft(s,'tfB'+n,'sh'+n,(q*22,93,12),10,GR,BLS,6+q); tuft(s,'tfC'+n,'fa'+n,(q*37,42,7),7,GR,None,9+q)
        for i in range(3): s.chain(f'vn{n}{i}','ua'+n,(q*(24+i*5),62-i*3,-2+i*6),[(7,6,0),(7,0,0),(6,0,0)],2,lambda x,y,z,nx,ny,nz,i,j: sh(MS,1+2.4*((int(y)+i)%3>0),i,j),down=True); s.blade(f'vl{n}{i}',f'vn{n}{i}2',(q*(24+i*5),42-i*3+0,-2+i*6),(10,30,0),6,[(8,0)],LEAF,POINT,up=False,share='vl')
    # 머리: 깊은 눈두덩과 이끼 수염
    s.G('hd','ch',(0,87,-8),(12,0,0)); s.B('hd',-10,82,-20,20,17,18,bk(50,.35)); s.B('hd',-8,96,-19,16,6,16,bk(51,.8)); s.B('hd',-11.5,92,-23,23,5,9,bk(52,.7)); s.B('hd',-7.5,80,-23,15,9,6,bk(53,.2)); s.B('hd',-2.5,85,-26,5,9,6,bk(54,.1)); s.B('hd',-12,83,-15,24,8,9,bk(55,.4))
    for q in(-1,1): s.B('hd',q*6-3,88,-20.6,6,4,2,lambda x,y,z,nx,ny,nz,i,j,q=q: E if abs(x-q*5.6)<1.6 and abs(y-90)<1.1 else lit(rgb('#6cc84c')) if abs(x-q*5.6)<2.4 and abs(y-90)<1.6 else DARK)
    s.G('jw','hd',(0,82,-12)); s.B('jw',-8,76,-23,16,6,14,bk(56,.5)); s.B('hd',-6.5,81.4,-22.4,13,2,2,lambda *a:DARK)
    for i in range(9): x=-8+2*i; L=6+round(5*cs((i-4)/4*1.2)); s.blade(f'bd{i}','jw',(x,79,-23.4-(i%2)),(-6,0,(i-4)*1.6),4,[(L//2,0),(L-L//2,4),(2,4)],MS,POINT,'leaf',False,.2,3.6,share=f'bd{L}')
    for q in(-1,1): s.blade(f'mus{q}','hd',(q*3,85,-26),(6,0,q*56),5,[(7,0),(6,0,-q*30)],MS,POINT,'leaf',False,.8,4.2,share='mus')
    # 가지 뿔: 위로 갈라져 올라간다
    def horn(n,par,at,rot,l,w,dep,q):
        s.G(n,par,at,rot); s.B(n,at[0]-w/2,at[1]-1,at[2]-w/2,w,l+1,w,bk(60+dep*3,.35 if dep<2 else .15)); e=(at[0],at[1]+l,at[2])
        if dep==3:
            for k in range(5): a=72*k+l*20; s.blade(f'{n}k{k}',n,(e[0],e[1]-1-(k%2)*2,e[2]),(-50+(k%3)*14,a,0),6,[(5,0),(5,-22)],GR if k%4 else ramp('c87898 f0a8c0 ffd4e0 fff0f4'),ROUND,share=f'ank{k%4>0}')
            return
        horn(n+'a',n,e,(-10 if dep else 8,0,(-q*26 if dep==0 else q*20)),round(l*.86),max(2,w-2),dep+1,q)
        horn(n+'b',n,(at[0],at[1]+l*.62,at[2]),(-34 if dep%2 else 26,0,-q*(62 if dep==0 else 34)),round(l*.62),max(2,w-2),max(2,dep+1),q)
    for q in(-1,1): horn(f'an{q}','hd',(q*7,98,-10),(14,0,-q*34),15,6,0,q)
    tuft(s,'bkA','ch',(0,90,16),15,GR,BLS,1); tuft(s,'bkB','ch',(-13,80,19),10,GR,BLS,2); tuft(s,'bkC','ch',(13,78,19),10,GR,BLS,5)
    MC=ramp('7c2c1c b84828 e87840 ffb070 ffe0b0')
    for i,(x,z,h) in enumerate(((-17,-9,6),(-21,-6,4),(18,-8,5))): s.B('ch',x-1,84,z-1,2,h,2,lambda *a: rgb('#f0e4c8'),0,'mst'); s.B('ch',x-3,84+h,z-3,6,2,6,lambda x,y,z,nx,ny,nz,i,j: sh(MC,2+(ny>0)+1.4*((i*3+j*5)%7==0),i,j),0,'mcp'); s.B('ch',x-2,86+h,z-2,4,1,4,lambda x,y,z,nx,ny,nz,i,j: sh(MC,3,i,j),0,'mcq')
    # 움직임
    LN=[f'vn{n}{i}{j}' for n in'lr' for i in range(3) for j in range(3)]
    def limbs(fL,fR,drop,pitch=0):
        for n,f in(('l',fL),('r',fR)):
            s.mv('th'+n,lambda t,f=f:(ik(f(t)[0],37-drop(t)-f(t)[1],19,18.2,1)[0],0,0)); s.mv('kn'+n,lambda t,f=f:(lambda a:(a[1]-a[0],0,0))(ik(f(t)[0],37-drop(t)-f(t)[1],19,18.2,1))); s.mv('ft'+n,lambda t,f=f:(-ik(f(t)[0],37-drop(t)-f(t)[1],19,18.2,1)[1]+f(t)[1]*1.6,0,0))
    def soft(T,a,k=1):
        for b in LN: j=int(b[-1]); i=int(b[-2]); s.mv(b,lambda t,j=j,i=i:(a*(3+j*2)*sn(k*TAU*t/T-j*.7+i),0,a*(2+j)*sn(k*TAU*t/T-j*.6+i*2)))
        for i in range(9):
            for j,e in enumerate(('','_1','_2')): s.mv(f'bd{i}{e}',lambda t,i=i,j=j:(a*(2+2*j)*sn(k*TAU*t/T-j*.7+i*.3),0,a*1.5*sn(k*TAU*t/T-j*.6+i*.4)))
        for b in('tfAl','tfAr','tfBl','tfBr','bkA','bkB','bkC'): s.mv(b,lambda t,b=b:(a*1.6*sn(k*TAU*t/T+len(b)+ord(b[-1])),0,a*1.4*sn(k*TAU*t/T-1)))
    beat=lambda T,n:(lambda t:(lambda u:1+.2*max(0,sn(u*pi*3))*(u<.67)*(1-.4*(u>.33)))((t*n/T)%1))
    T=3.6; s.clip('walk',T,16); D=.62; ST=26; f=lambda o:(lambda t:step(t/T+o,ST,9,D)); land=lambda t:sum(math.exp(-((t/T-o)%1)*9)*sn(min(1,((t/T-o)%1)*14)*pi/2) for o in(0,.5)); drop=lambda t:2.6+1.6*land(t)-1.2*cs(2*TAU*t/T+1.2); limbs(f(0),f(.5),drop)
    s.mv('b',pos=lambda t:(-3.2*sn(TAU*t/T+.2),0,0)); s.mv('hip',lambda t:(0,6*cs(TAU*t/T),-3*sn(TAU*t/T+.2)),lambda t:(0,-drop(t),0)); s.mv('tor',lambda t:(-3-2*land(t),-5*cs(TAU*t/T),2.4*sn(TAU*t/T+.2))); s.mv('ch',lambda t:(-2-1.5*land(t),-9*cs(TAU*t/T-.25),2*sn(TAU*t/T))); s.mv('hd',lambda t:(4+3*land(t),8*cs(TAU*t/T-.3),-1.6*sn(TAU*t/T)))
    for q,n in((-1,'l'),(1,'r')): o=0 if q<0 else pi; s.mv('ua'+n,lambda t,o=o,q=q:(-20*cs(TAU*t/T+o-.35),0,q*(4+2*land(t)))); s.mv('fa'+n,lambda t,o=o:(10-9*cs(TAU*t/T+o-.8),0,0)); s.mv('ha'+n,lambda t,o=o:(-6*cs(TAU*t/T+o-1.2),0,0)); s.mv('sh'+n,lambda t,q=q:(0,0,q*2.4*land(t)))
    s.mv('heart',scale=beat(T,3)); soft(T,1.7)
    T=5; s.clip('idle',T,10); br=lambda t:sn(TAU*t/T); limbs(lambda t:(3,0),lambda t:(-4,0),lambda t:2+.7*br(t)); s.mv('hip',pos=lambda t:(0,-2-.7*br(t),0)); s.mv('ch',lambda t:(1.6*br(t),0,0)); s.mv('hd',lambda t:(2-1.5*br(t),11*sn(TAU*t/T-.6),0)); s.mv('heart',scale=beat(T,4)); soft(T,.8)
    for q,n in((-1,'l'),(1,'r')): s.mv('sh'+n,lambda t,q=q:(0,0,q*1.6*br(t))); s.mv('ua'+n,lambda t,q=q:(3*br(t-.3),0,q*3)); s.mv('fa'+n,lambda t:(4+3*br(t-.6),0,0))
    s.clip('act',3.2,18); e=ez((0,0),(.7,-.5),(1.15,1),(1.35,1.06),(2.3,1),(3.2,0)); cr=ez((0,0),(.8,9),(1.15,2),(2.3,1.5),(3.2,0)); limbs(lambda t:(4,0),lambda t:(-5,0),lambda t:2+cr(t)[0]); s.mv('hip',pos=lambda t:(0,-2-cr(t)[0],0)); s.mv('tor',lambda t:(-22*max(0,-e(t)[0]*2)+7*max(0,e(t)[0]),0,0)); s.mv('ch',lambda t:(-14*max(0,-e(t)[0]*2)+7*max(0,e(t)[0]),0,.8*sn(t*30)*(1.2<t<2.2))); s.mv('hd',lambda t:(-10*e(t)[0],0,0)); s.mv('jw',lambda t:(-20*max(0,e(t)[0]),0,0))
    for q,n in((-1,'l'),(1,'r')): s.mv('ua'+n,lambda t,q=q:(24*max(0,-e(t)[0]*2)+150*max(0,e(t)[0]),0,-q*13*max(0,e(t)[0]))); s.mv('fa'+n,lambda t:(16*max(0,-e(t)[0]*2)+18*max(0,e(t)[0]),0,0))
    for n in'lr':
        for i in range(4): s.mv(f'fg{n}{i}t',lambda t:(-44*max(0,e(t)[0]),0,0))
    s.mv('heart',scale=lambda t:1+.5*max(0,e(t)[0])); soft(3.2,2,1); s.save(OUT)

def trap():
    s=W('trap'); FU=ramp('0a1a14 122c1e 1e4428 32603a 547c44 849c54 b8bc78'); RB=ramp('1c0c10 38141c 5c1c28 8c2c34 bc4c48'); MO=ramp('24040c 580818 98142c d03440 f8706c ffb4a0'); TT=ramp('b8a878 e0d4a8 fbf6dc'); EY=lit(rgb('#fff05c')); EY2=lit(rgb('#ff9c1c')); CL=ramp('18100c 342418 5c4830 988458')
    def hide(sd=0,rib=0,yc=30):
        """거칠고 얼룩진 가죽. rib은 갈비뼈가 드러난 정도"""
        def f(x,y,z,nx,ny,nz,i,j):
            n=vn(x*.2+sd,y*.2,z*.2); h=h3(math.floor(x)*.7+sd,math.floor(y*.5),math.floor(z)*.9); v=1+2.6*n+(1.2 if ny>0 else -.9 if ny<0 else 0)-(.8 if h<.2 else 0)+(.6 if h>.88 else 0)
            if rib and nx: g=(z+(yc-y)*.35)%4.2; v+=(1.5 if g<1.4 else -1.5 if g>3 else 0)*rib
            if vn(x*.13+7,y*.13+sd,z*.13)>.66: return sh(RB,v*.8,i,j)
            return sh(FU,v,i,j)
        return f
    s.G('bod','b',(0,33,4)); s.G('che','bod',(0,33,4)); s.B('che',-7.5,20,-15,15,18,18,hide(1,1)); s.B('che',-6,18,-13,12,22,14,hide(2,1),.02); s.B('che',-5.5,23,-18,11,13,5,hide(3))
    s.G('wai','bod',(0,33,4)); s.B('wai',-5,25,2,10,11,14,hide(4,.8)); s.B('wai',-3.5,24,2,7,14,14,hide(5),.02); s.G('hip','wai',(0,33,15)); s.B('hip',-6.5,23,13,13,14,12,hide(6)); s.B('hip',-5,22,14,10,17,10,hide(7),.02)
    for i in range(9):   # 등줄기 가시와 찢어진 잎 갈기
        z=-13+i*4.4; g='che' if z<3 else 'wai' if z<14 else 'hip'; s.G(f'sp{i}',g,(0,38,z),(34+i*2,0,(i%3-1)*8)); h=(8,9,8,7,6,6,5,5,4)[i]; s.B(f'sp{i}',-1.5,37,z-1.5,3,h//2+1,3,hide(8)); s.B(f'sp{i}',-.5,37+h//2,z-.5,1,h//2+3,1,lambda x,y,z,nx,ny,nz,i,j: sh(TT,2-j*.5,i,j))
    # 목과 갈기
    s.G('nk','che',(0,32,-15),(-14,0,0)); s.B('nk',-5,25,-25,10,12,13,hide(9)); s.G('nk2','nk',(0,31,-24),(4,0,0)); s.B('nk2',-4.5,25,-32,9,11,10,hide(10))
    for k,(z0,n,l) in enumerate(((-15,11,11),(-20,10,10),(-26,9,8))):
        for i in range(n):
            a=-130+260*i/(n-1); g=s.G(f'mn{k}{i}z','che' if k==0 else 'nk',(0,31,z0),(0,0,a)); s.blade(f'mn{k}{i}',g,(0,36,z0),(42+(i*37)%17,0,0),6,[(l-l//2,0),(l//2+(i*13)%4,16)],FU if (i+k)%3 else RB,POINT,'torn',True,1,5.4,share=f'mn{k}{(i*13)%4}{(i+k)%3>0}')
    # 머리: 위아래로 갈라진 덫 주둥이
    s.G('hd','nk2',(0,30,-31),(8,0,0)); s.G('up','hd',(0,31,-31)); s.G('lo','hd',(0,29,-31))
    hy=30
    def upc(x,y,z,nx,ny,nz,i,j):
        if ny<0: return sh(MO,2.6-1.8*(z+58)/28+.9*vn(x*.4,z*.4)-(1.2 if int(math.floor(z))%4==0 else 0),i,j)
        if y<hy+2.2 and not ny: return sh(MO,2.2+.6*((i)%2),i,j)       # 붉은 잇몸
        return hide(11)(x,y,z,nx,ny,nz,i,j)
    def loc(x,y,z,nx,ny,nz,i,j):
        if ny>0: return lit(sh(MO,4.2,i,j)) if h3(math.floor(x),2,math.floor(z))>.93 else sh(MO,2.4-1.8*(z+58)/28+.9*vn(x*.4,z*.4),i,j)
        if y>hy-2.2 and not ny: return sh(MO,2+.6*(i%2),i,j)
        return hide(12)(x,y,z,nx,ny,nz,i,j)
    s.B('up',-7,hy,-40,14,9,13,upc); s.B('up',-5.5,hy+8,-38,11,3,10,hide(13)); s.B('up',-6,hy,-50,12,6,11,upc); s.B('up',-5,hy,-58,10,4,9,upc); s.B('up',-3,hy+4,-56,6,2,16,hide(14)); s.B('up',-2,hy+3,-59.5,4,3,3,lambda *a:DARK)
    s.B('lo',-6.5,hy-5,-40,13,5,12,loc); s.B('lo',-5.5,hy-4,-50,11,4,11,loc); s.B('lo',-4.5,hy-3,-57,9,3,8,loc)
    def tooth(n,g,x,y,z,l,up,rz=0,rx=0):
        s.G(n,g,(x,y,z),(rx,0,rz)); f=lambda x_,y_,z_,nx,ny,nz,i,j: sh(TT,2.4-(1.4 if (j<1 if up else j>l-3) else 0)-(nx<0)*.5,i,j); k=l//2
        s.B(n,x-1,y if up else y-k,z-1,2,k,2,f,-.05,f'ta{k}{up}'); s.B(n,x-.5,y+k-.5 if up else y-l,z-.5,1,l-k+(0 if up else 0),1,f,0,f'tb{l}{up}')
    LT=(9,5,7,4,6,8,4,5)
    for q in(-1,1):
        for i in range(8): z=-57+i*3.6; w=4.4 if z<-50 else 5.4 if z<-40 else 6.4; tooth(f'tu{q}{i}','up',q*w,hy+.6,z,LT[i],False,q*(6+i%3*5),-6); 
        for i in range(7): z=-55.4+i*3.6; w=3.8 if z<-50 else 4.8 if z<-40 else 5.8; tooth(f'tl{q}{i}','lo',q*w,hy-.6,z,(6,8,4,6,5,4,4)[i],True,-q*(8+i%3*5),6)
        # 불타는 눈 두 쌍, 눈두덩, 찢어진 귀
        for k,(x,y,z,w) in enumerate(((7,hy+5,-38,3),(6,hy+4,-44,2))): s.B('up',(x-.8 if q>0 else -x-.2),y,z,1,2,w+1,lambda x_,y_,z_,nx,ny,nz,i,j: EY if ny or j==0 else EY2,0)
        s.B('up',(4 if q>0 else -6.4),hy+5.4,-40.6,2.4 and 2,2,1,lambda x,y,z,nx,ny,nz,i,j: EY if j==0 else EY2)
        s.G(f'bw{q}','up',(q*6,hy+8,-37),(16,0,q*14)); s.B(f'bw{q}',q*6-2,hy+7,-43,4,2,9,hide(15))
        g=s.G(f'er{q}','up',(q*5,hy+10,-31),(38,0,-q*34)); s.blade(f'erl{q}',g,(q*5,hy+10,-31),(0,-q*30,0),8,[(8,0),(7,18)],FU,POINT,'torn',True,1.4,5.4,share='ear'); s.blade(f'ers{q}',g,(q*4,hy+10,-30),(-6,-q*10,q*16),5,[(8,0)],RB,POINT,'torn',True,1,4,share='ers')
    s.G('tg','lo',(0,hy+.4,-36)); TG=lambda x,y,z,nx,ny,nz,i,j: sh(MO,3.6-(1.4 if abs(x)<.8 else 0),i,j); s.B('tg',-2.5,hy-.4,-46,5,1,11,TG); s.G('tg2','tg',(0,hy+.4,-46),(-10,0,0)); s.B('tg2',-2.5,hy-.4,-54,5,1,9,TG,.02)
    DR=lambda x,y,z,nx,ny,nz,i,j: lit(rgb('#d8ff9c')) if j%3 else lit(rgb('#f8ffd8'))
    for i,(x,z,l) in enumerate(((4,-54,5),(-4.6,-48,7),(-2,-56,4),(5,-44,5))): s.chain(f'dr{i}','lo',(x,hy-2,z),[(l,0,0),(l,0,0)],[1,1],DR)
    # 다리: 앞은 팔꿈치가 뒤로, 뒤는 무릎이 앞으로
    FL=(15,13.6); HL=(14,14)
    def paw(n,g,x,y,z):
        s.G(n,g,(x,y,z)); s.B(n,x-3,0,z-6,6,3,8,hide(20)); 
        for i in(-1,0,1): s.B(n,x+i*2-.5,0,z-9,1,2,4,lambda x_,y_,z_,nx,ny,nz,i_,j: sh(CL,3-(z_-z+9)*.6,i_,j),0,'claw')
    for q,n in((-1,'l'),(1,'r')):
        x=q*7.5; s.G('sc'+n,'che',(x,37,-8)); s.B('sc'+n,x-1.5,27,-12,3,14,9,hide(21)); s.G('fu'+n,'che',(x,31,-8)); s.B('fu'+n,x-2.5,15,-11,5,17,7,hide(22)); s.G('fl'+n,'fu'+n,(x,16,-8)); s.B('fl'+n,x-2,2,-9.6,4,15,4,hide(23)); paw('fp'+n,'fl'+n,x,3,-8); s.blade('fe'+n,'fl'+n,(x,15,-5.6),(150,0,0),4,[(6,0)],FU,POINT,'torn',share='fe')
        x=q*6.5; s.G('hu'+n,'hip',(x,33,20)); s.B('hu'+n,x-3,18,15,6,17,10,hide(24)); s.G('hl'+n,'hu'+n,(x,19,20)); s.B('hl'+n,x-2,6,18,4,14,5,hide(25)); s.G('hm'+n,'hl'+n,(x,6,20)) ; s.B('hm'+n,x-1.5,-3+0,18.6,3,10,3,hide(26)); paw('hp'+n,'hm'+n,x,-3,20)
    # 꼬리: 채찍 덩굴 끝의 작은 덫
    par='hip'; z=24; TA=[(7,14,5),(7,10,4),(7,2,4),(7,-10,3),(6,-14,3),(6,-12,2)]
    for j,(l,a,w) in enumerate(TA): n=f'ta{j}'; s.G(n,par,(0,33,z),(a,0,0)); s.B(n,-w/2,33-w/2,z-.5,w,w,l+1,hide(27)); par=n; z+=l; j%2 and s.blade(f'tl{j}x',n,(0,33+w/2,z-3),(40,0,0),4,[(6,0)],FU,POINT,'torn',share='tax')
    for q in(-1,1): s.blade(f'tt{q}',par,(0,33,z),(90-q*34,0,0),8,[(5,0),(5,q*14)],MO if q<0 else FU,ROUND,'petal',share=f'tt{q}'); 
    for i in range(3): s.G(f'tts{i}',par,(i*2-2,33,z+8),(60,0,0)); s.B(f'tts{i}',i*2-2.5,33,z+7.5,1,4,1,lambda *a:TT[2],0,'tts')
    def legs(fr,hr,by=lambda t:0,pit=lambda t:0):
        for n in'lr':
            A=lambda t,n=n:ik(fr(n,t)[0],27.6+by(t)-fr(n,t)[1],*FL,-1); s.mv('fu'+n,lambda t,A=A:(A(t)[0]-pit(t),0,0)); s.mv('fl'+n,lambda t,A=A:(A(t)[1]-A(t)[0],0,0)); s.mv('fp'+n,lambda t,A=A,n=n:(-A(t)[1]-fr(n,t)[1]*5,0,0)); s.mv('sc'+n,lambda t,n=n:(fr(n,t)[0]*.9,0,0),lambda t,n=n:(0,1.4+fr(n,t)[0]*-.08+(1.6 if fr(n,t)[1]<=0 else 0),0))
            # 발뒤꿈치는 늘 뒤로 들린다: 발목을 먼저 정하고 두 마디를 푼다
            B=lambda t,n=n:ik(hr(n,t)[0]-3.2,29.8+by(t)-hr(n,t)[1]-9*.93+.4,*HL,1); mt=20; s.mv('hu'+n,lambda t,B=B:(B(t)[0]-pit(t),0,0)); s.mv('hl'+n,lambda t,B=B:(B(t)[1]-B(t)[0],0,0)); s.mv('hm'+n,lambda t,B=B:(mt-B(t)[1],0,0)); s.mv('hp'+n,lambda t,n=n:(-mt-hr(n,t)[1]*5,0,0))
    def secondary(T,k,a):
        for i in range(4): s.mv(f'dr{i}0',lambda t,i=i:(a*8*sn(k*TAU*t/T+i),0,a*5*sn(k*TAU*t/T+i*2)),scale=lambda t,i=i:(1,.7+.5*((t*k/T+i*.27)%1),1)); s.mv(f'dr{i}1',lambda t,i=i:(a*10*sn(k*TAU*t/T+i-1),0,0))
        for z_,n in enumerate((11,10,9)):
            for i in range(n): s.mv(f'mn{z_}{i}',lambda t,i=i,z_=z_:(a*5*sn(k*TAU*t/T-z_*.8+i*.5),0,0))
        for j in range(6): s.mv(f'ta{j}',lambda t,j=j:(a*3*sn(k*TAU*t/T-j*.7),(8+2*j)*sn(TAU*t/T*max(1,k//2)-j*.6),0))
    T=.72; s.clip('walk',T,40); ph=dict(l=0,r=.5); SF=30; fr=lambda n,t:step(t/T+ph[n],SF,7,.42); hr=lambda n,t:step(t/T+ph[n]+.5+.08,SF,7,.42); bob=lambda t:1.6*sn(2*TAU*t/T+.6)-1.5; legs(fr,hr,bob)
    s.mv('bod',lambda t:(2*sn(2*TAU*t/T),0,3*sn(TAU*t/T)),lambda t:(0,bob(t),0)); s.mv('che',lambda t:(0,5*sn(TAU*t/T),0)); s.mv('wai',lambda t:(3*sn(2*TAU*t/T+1),-7*sn(TAU*t/T),0)); s.mv('hip',lambda t:(0,4*sn(TAU*t/T),0)); s.mv('nk',lambda t:(-10-4*sn(2*TAU*t/T+.8),-3*sn(TAU*t/T),0)); s.mv('nk2',lambda t:(6,0,0)); s.mv('hd',lambda t:(8+4*sn(2*TAU*t/T+1.4),0,-3*sn(TAU*t/T))); s.mv('up',lambda t:(17+5*sn(2*TAU*t/T),0,0)); s.mv('lo',lambda t:(-17-7*sn(2*TAU*t/T),0,0)); s.mv('tg2',lambda t:(-20+14*sn(2*TAU*t/T),0,8*sn(TAU*t/T))); secondary(T,2,1.4)
    # 서 있을 때: 몸을 낮추고 으르렁거린다
    T=3; s.clip('idle',T,20); gr=lambda t:sn(t*52)*(.5+.5*sn(TAU*t/T)); legs(lambda n,t:((5,0) if n=='l' else (-3,0)),lambda n,t:((3,0) if n=='l' else (-4,0)),lambda t:-4.6+.5*sn(TAU*t/T)); s.mv('bod',lambda t:(-1,0,0),lambda t:(0,-4.6+.5*sn(TAU*t/T),0)); s.mv('che',scale=lambda t:(1+.025*sn(TAU*t/T*2),1+.015*sn(TAU*t/T*2),1)); s.mv('nk',lambda t:(-22+2*sn(TAU*t/T),10*sn(TAU*t/T),0)); s.mv('nk2',lambda t:(2,5*sn(TAU*t/T-.4),0)); s.mv('hd',lambda t:(20-2*sn(TAU*t/T)+.8*gr(t),5*sn(TAU*t/T-.8),4*sn(TAU*t/T-.5))); s.mv('up',lambda t:(9+3*sn(TAU*t/T)+1.2*gr(t),0,0)); s.mv('lo',lambda t:(-9-3*sn(TAU*t/T)-gr(t),0,0)); s.mv('tg2',lambda t:(-12+6*sn(TAU*t/T),0,0)); secondary(T,2,.6)
    # 웅크려 으르렁거리다 덮쳐 물고 흔든다
    s.clip('act',2.8,26); c=ez((0,0),(.9,1),(1.02,1.1),(1.3,-1),(1.5,-.5),(2.2,-.3),(2.8,0)); air=ez((0,0),(1.02,0),(1.2,13),(1.42,0),(2.8,0)); by=lambda t:-4.6-5*max(0,c(t)[0])+2*max(0,-c(t)[0]); lift=lambda t:air(t)[0]
    legs(lambda n,t:(3+12*max(0,-c(t)[0])*(lift(t)>.1)+(5 if n=='l' else -3)*(1-min(1,lift(t))),lift(t)*.25),lambda n,t:(1-14*(lift(t)/13),lift(t)*.1),by); s.mv('b',pos=lambda t:(0,lift(t),ez((0,0),(.9,9),(1.02,9),(1.42,-34),(2.2,-34),(2.8,0))(t)[0])); s.mv('bod',lambda t:(ez((0,0),(.9,-5),(1.15,16),(1.42,-8),(1.8,0),(2.8,0))(t)[0],0,0),lambda t:(0,by(t),0))
    shk=lambda t:sn((t-1.4)*26)*max(0,1-abs(t-1.75)/.4); s.mv('nk',lambda t:(-20-10*max(0,c(t)[0])+16*max(0,-c(t)[0]),12*shk(t),0)); s.mv('hd',lambda t:(18+6*max(0,c(t)[0])-10*max(0,-c(t)[0])+1.5*sn(t*50)*(t<1),0,20*shk(t))); jawk=ez((0,9),(.9,14),(1.05,22),(1.26,52),(1.38,1),(1.5,3),(2.2,2),(2.8,9)); s.mv('up',lambda t:(jawk(t)[0]+1.2*sn(t*50)*(t<1),0,0)); s.mv('lo',lambda t:(-jawk(t)[0],0,0)); s.mv('tg2',lambda t:(-12,0,0)); s.mv('tg',scale=lambda t:(1,1,.35 if 1.32<t<2.3 else 1)); secondary(2.8,6,1); s.save(OUT)

def motes(s,n,rp,r,H,T0,y0,size=2,glow=True):
    """떠오르는 알갱이. 어느 동작에서나 돌게 mote(T)로 붙인다"""
    rr=random.Random(n*7+r); q=[]
    for i in range(n): a,d=rr.random()*TAU,r*(.4+.6*rr.random()); g=s.G(f'mo{i}','root',(0,0,0)); s.B(g,-size/2,-size/2,-size/2,size,size,size,lambda *z:lit(sh(rp,2+(z[6]+z[7])%2)) if glow else sh(rp,2+(z[6]+z[7])%2),0,'mote'); q.append((a,d,i/n,rr.random()*6))
    def go(k=1,wide=1):
        for i,(a,d,p,o) in enumerate(q):
            u=lambda t,p=p:(t*k/s.L+p)%1; s.mv(f'mo{i}',lambda t,p=p:(0,360*u(t),0),lambda t,a=a,d=d,o=o,u=u:(d*wide*cs(a+u(t))+2*sn(u(t)*9+o),y0+H*u(t),d*wide*sn(a+u(t))),lambda t,u=u:max(.01,sn(pi*u(t))))
    return go
def sun():
    s=W('sun'); YL=ramp('b85c08 e08c10 f8b41c ffd23c ffe978 fffac4'); OR=ramp('a04408 d06c0c f49818 ffbc34 ffd860 ffeca0'); SK=ramp('d89040 f0b45c fcd484 ffe8b0 fff6dc'); SD=ramp('2c1408 4c240e 743c14 9c5c20 c88838'); SU=ramp('ff9c18 ffc030 ffe460 fff8b0 ffffff')
    st=lambda x,y,z,nx,ny,nz,i,j: sh(STEM,2+1.2*(nz<0)+.8*vn(x*.6,y*.3,z*.6)-(1.2 if int(math.floor(y))%6==0 else 0),i,j)
    s.G('hip','b',(0,30,0))
    LL=(13,12.5)
    for q,n in((-1,'l'),(1,'r')):
        x=q*3.6; s.G('th'+n,'b',(x,29,0)); s.B('th'+n,x-1.5,16,-1.5,3,14,3,st); s.G('kn'+n,'th'+n,(x,16.4,0)); s.B('kn'+n,x-1.5,3.6,-1.5,3,13,3,st); s.G('ft'+n,'kn'+n,(x,3.8,0)); bt=lambda x_,y,z,nx,ny,nz,i,j: sh(LEAF,2.4+ny+.8*(y>2.5),i,j); s.B('ft'+n,x-2.5,0,-5,5,3,7,bt); s.B('ft'+n,x-2,2,-2.5,4,4,5,bt)
        for a in(0,120,240): s.blade(f'an{n}{a}','ft'+n,(x-2*sn(rad(a)),5,-2*cs(rad(a))),(-38,a,0),4,[(5,0)],LEAF,POINT,share='ank')
    s.B('hip',-3.5,28,-3,7,6,6,st); s.B('hip',-3,33,-2.5,6,9,5,lambda x,y,z,nx,ny,nz,i,j: sh(LEAF,2.6+1.2*(1-abs(x)/3)-(1.2 if (int(math.floor(y))+int(abs(x)))%3==0 else 0),i,j)); s.B('hip',-4,40,-3,8,4,6,lambda x,y,z,nx,ny,nz,i,j: sh(LEAF,3+ny,i,j)); s.B('hip',-1.5,43,-1.5,3,6,3,st)
    sk=[]
    for k,(n,w,L,t,rp,shp) in enumerate(((10,11,(10,7),-150,YL,ROUND),(10,10,(8,6),-132,OR,ROUND),(8,7,(8,5),-116,LEAF,POINT))):   # 꽃잎 두 겹과 잎 한 겹의 치마
        for i in range(n): a=360/n*i+k*18; nn=s.blade(f'sk{k}_{i}','hip',(-3*sn(rad(a)),33+k*.8,-3*cs(rad(a))),(t,a,0),w,[(L[0],0),(L[1],12)],rp,shp,'petal' if k<2 else 'leaf',True,.4,4.6,share=f'sk{k}'); sk+=[(nn,i,k)]
    for i in range(6): a=60*i+30; s.blade(f'col{i}','hip',(-2.4*sn(rad(a)),43.4,-2.4*cs(rad(a))),(-104,a,0),5,[(6,0)],LEAF,POINT,share='col')
    # 얼굴: 해바라기 한가운데
    s.G('hd','hip',(0,48,0)); hy=59
    F=['..............','..............','..LLL....LLL..','.LKBK....KBKL.','..KKK....KKK..','..KeK....KeK..','..eee....eee..','PP...M..M...PP','......MM......','..............']
    fc=eyes(F,dict(L=rgb('#5c2408'),K=rgb('#4c1c0c'),B=WHITE,e=rgb('#e07818'),P=rgb('#ff9c84'),M=rgb('#c83c3c')),7,hy+5)
    def disc(x,y,z,nx,ny,nz,i,j):
        r=math.hypot(x,y-hy)
        if nz<0 and r<8.4:
            q=fc(x,y)
            if q: return q
            if r<7: return sh(SK,3.4-.18*r+(.5 if y>hy else -.2),i,j)
        a=math.atan2(x,y-hy); return sh(SD,1.4+1.7*(sn(a*13+r*2.1)*sn(a*8-r*1.7)>0)+(.9 if r>9 else 0),i,j)
    for w,h,d,o in((20,12,6,0),(12,20,6,0),(17,17,6,.3),(14,14,8,-.6)): s.B('hd',-w/2,hy-h/2,-4+o,w,h,d,disc)
    pet=[]
    for k,(n,w,L,t,rp,z,r0) in enumerate(((18,8,(12,8),14,OR,1.6,8),(18,8,(10,7),2,YL,.6,8),(16,6,(6,4),-16,YL,-.8,8.4))):
        for i in range(n): a=360/n*i+k*10; g=s.G(f'pz{k}_{i}','hd',(0,hy,z),(0,0,a)); nn=s.blade(f'pt{k}_{i}',g,(0,hy+r0,z),(t+(i*7)%5,0,0),w,[(L[0],0),(L[1],-10)],rp,POINT,'petal',True,.3+k*.4,4.8,share=f'pt{k}'); pet.append((nn,i,k))
    for i in range(9): g=s.G(f'cz{i}','hd',(0,hy,2.6),(0,0,40*i)); s.blade(f'cx{i}',g,(0,hy+7,2.6),(20,0,0),8,[(12,0)],LEAF,POINT,share='cx')
    # 갈래머리 덩굴과 꽃봉오리, 잠자리처럼 투명한 잎 날개
    for q in(-1,1):
        c=s.chain(f'br{q}','hd',(q*9,hy-6,1.5),[(6,0,q*10),(6,0,-q*4),(5,0,-q*6)],[3,3,2],lambda x,y,z,nx,ny,nz,i,j: sh(LEAF,2+1.8*((int(math.floor(y))+i)%3>0),i,j)); s.flower(f'brf{q}',c[-1],(q*9,hy-23,1),(0,0,0),[(6,4,5,30),(5,3,3,50)],YL,GOLDL,share='brf'); s.blade(f'brl{q}',c[1],(q*9,hy-13,0),(-30,-q*60,0),5,[(7,0)],LEAF,POINT,share='brl')
        for i,(a,L) in enumerate(((58,(10,8)),(96,(8,6)))): g=s.G(f'wg{q}{i}z','hip',(q*1.5,41,3),(0,q*20,-q*a)); s.blade(f'wg{q}{i}',g,(q*1.5,42,3+i),(12,0,0),9-i*2,[(L[0],0),(L[1],-10)],LEAF,TEAR,'leaf',True,2,6,share=f'wg{i}')
        n='l' if q<0 else 'r'; s.G('ua'+n,'hip',(q*4.5,42,0),(30,0,q*20)); s.B('ua'+n,q*4.5-1,32,-1,2,11,2,st); s.G('fa'+n,'ua'+n,(q*4.5,32.4,0),(46,0,-q*34)); s.B('fa'+n,q*4.5-1,22,-1,2,11,2,st); s.blade('hn'+n,'fa'+n,(q*4.5,23,0),(196,q*50,0),6,[(4,0),(4,-24)],LEAF,ROUND,share='hn'); s.blade('sl'+n,'ua'+n,(q*4.5,42,0),(-160,-q*90,0),8,[(5,0),(5,14)],LEAF,ROUND,share='slv')
    # 두 손 사이의 작은 해
    s.G('orb','hip',(0,35,-16)); oc=(0,35,-16); s.ball('orb',oc,4,lambda x,y,z,nx,ny,nz,i,j: lit(sh(SU,3.2-.4*math.hypot(x,y-35)*.6+1.2*vn(x*.4,y*.4,z*.4),i,j)))
    def cor(x,y,z,nx,ny,nz,i,j):
        r=math.hypot(x,y-35); a=(dgr(math.atan2(x,y-35))%45); a=min(a,45-a); return None if r>4+(8 if int((dgr(math.atan2(x,y-35))+22.5)//45)%2 else 4.5)*max(0,1-a/22)**1.5 or r<3 else lit(sh(SU,3.6-(r-5)*.24,i,j))
    s.G('co1','orb',oc); s.B('co1',-16,19,-16,32,32,0,cor); s.G('co2','orb',oc,(0,90,22)); s.B('co2',-16,19,-16,32,32,0,cor)
    ray=lambda x,y,z,nx,ny,nz,i,j: None if (abs(x)>5 and (int(y)+i)%3) or h3(i,j//6,2)<.18 else lit(sh(SU,3.6-abs(x)*.32,i,j)); s.G('ray','orb',oc); s.B('ray',-8,35,-16,16,70,0,ray); s.G('ray2','ray',oc,(0,90,0)); s.B('ray2',-8,35,-16,16,70,0,ray)
    # 따라다니는 꿀벌
    bee=lambda x,y,z,nx,ny,nz,i,j: rgb('#3a2010') if int(math.floor(z))%2==0 else rgb('#ffc42c')
    for i in range(2): g=s.G(f'bee{i}','root',(0,0,0)); s.B(g,-1.5,-1.5,-3,3,3,5,bee,0,'bee'); s.B(g,-1,-1,-4,2,2,1,lambda *a: rgb('#3a2010'),0,'beh'); [ (s.G(f'bw{i}{q}',g,(q*1,1.5,-.5),(0,0,q*20)),s.B(f'bw{i}{q}',(1 if q>0 else -5),1.5,-2,4,0,3,lambda *a: rgb('#f4fbff'),0,'bew')) for q in(-1,1)]
    go=motes(s,14,SU,24,58,1,14)
    def common(T,k,a):
        for nn,i,z in sk:
            for j,b in enumerate(nn): s.mv(b,lambda t,i=i,j=j,z=z:(a*(4+3*j)*sn(k*TAU*t/T-j*.8+i*.55+z),0,0))
        for nn,i,z in pet:
            for j,b in enumerate(nn): s.mv(b,lambda t,i=i,j=j,z=z:((2+2*j)*sn(TAU*t/T*max(1,k//2)+i*TAU/9-j*.7),0,0))
        for q in(-1,1):
            for j in range(3): s.mv(f'br{q}{j}',lambda t,j=j,q=q:(a*(5+3*j)*sn(k*TAU*t/T-j*.8),0,a*(4+3*j)*sn(TAU*t/T-j*.7)))
            for i in range(2): s.mv(f'wg{q}{i}',lambda t,i=i,q=q:(10*sn(TAU*t/T*max(2,k)*1-i),0,0))
        for i in range(2):
            o=i*pi; s.mv(f'bee{i}',lambda t,o=o:(0,-dgr(TAU*t/T+o),12*sn(3*TAU*t/T)),lambda t,o=o,i=i:(26*cs(TAU*t/T+o),58+10*i+4*sn(3*TAU*t/T+o),26*sn(TAU*t/T+o)))
            for q in(-1,1): s.mv(f'bw{i}{q}',lambda t,q=q:(0,0,q*40*sn(t*70)))
        s.mv('co1',lambda t:(0,0,360*t/T*round(T/3+.4)/1)); s.mv('co2',lambda t:(360*t/T*round(T/3+.4),0,0)); go(max(1,round(T/2.4)))
    hide_ray=lambda: s.mv('ray',scale=lambda t:.01)
    def legs(f,by):
        for n in'lr':
            A=lambda t,n=n:ik(f(n,t)[0],25.2+by(t)-f(n,t)[1],*LL,1); s.mv('th'+n,lambda t,A=A:(A(t)[0],0,0)); s.mv('kn'+n,lambda t,A=A:(A(t)[1]-A(t)[0],0,0)); s.mv('ft'+n,lambda t,A=A,n=n:(-A(t)[1]-f(n,t)[1]*5,0,0))
    # 총총 뛰기: 두 걸음마다 가볍게 떠오른다
    T=2.4; K=3; s.clip('walk',T,24); w=lambda t:K*t/T; ph=dict(l=0,r=.5); by=lambda t:-1.6+2.8*abs(sn(TAU*w(t)+.5))**1.2; legs(lambda n,t:step(w(t)+ph[n],18,7,.5),by); s.mv('hip',lambda t:(-5,7*sn(TAU*w(t)),4*sn(TAU*w(t))),lambda t:(0,by(t),0)); s.mv('hd',lambda t:(4+3*sn(2*TAU*w(t)-.6),-5*sn(TAU*w(t)),-8*sn(TAU*w(t)-.5))); s.mv('orb',lambda t:(0,0,0),lambda t:(0,1.8*sn(2*TAU*w(t)-1),0),lambda t:1+.06*sn(4*TAU*t/T))
    for q,n in((-1,'l'),(1,'r')): s.mv('ua'+n,lambda t,q=q:(4*sn(2*TAU*w(t)-.8),0,q*3*sn(TAU*w(t)))); 
    common(T,2*K,1.1); hide_ray()
    T=4.8; s.clip('idle',T,12); by=lambda t:-1+.8*sn(TAU*t/T*2); legs(lambda n,t:((1.5,0) if n=='l' else (-1,0)),by); s.mv('hip',lambda t:(0,4*sn(TAU*t/T),2*sn(TAU*t/T)),lambda t:(0,by(t),0)); s.mv('hd',lambda t:(2*sn(TAU*t/T*2),-4*sn(TAU*t/T),6*sn(TAU*t/T-.6))); s.mv('orb',pos=lambda t:(0,1.6*sn(TAU*t/T*2-1),0),scale=lambda t:1+.05*sn(TAU*t/T*4)); common(T,2,.7); hide_ray()
    s.clip('act',2.8,18); u=ez((0,0),(.35,-.3),(1,1),(2.1,1),(2.8,0)); U=lambda t:u(t)[0]; by=lambda t:-1.4+2*U(t) if U(t)<0 else -1.4+1.2*U(t); legs(lambda n,t:(1 if n=='l' else -1,0),by); s.mv('hip',lambda t:(6*U(t),360*sm(.4,1.9,t),0),lambda t:(0,by(t),0)); s.mv('hd',lambda t:(12*U(t),0,0)); s.mv('orb',pos=lambda t:(0,54*max(0,U(t))+4*min(0,U(t)),15*max(0,U(t))),scale=lambda t:1+.7*max(0,U(t))+.1*sn(t*14)*max(0,U(t))); s.mv('ray',scale=lambda t:(lambda q:(max(.01,q*(1+.15*sn(t*20))),max(.01,q),1))(sm(.95,1.2,t)*(1-sm(1.9,2.3,t))))
    for q,n in((-1,'l'),(1,'r')): s.mv('ua'+n,lambda t,q=q:(118*max(0,U(t)),0,-q*6*max(0,U(t)))); s.mv('fa'+n,lambda t:(-30*max(0,U(t)),0,0))
    common(2.8,4,1.4); go(3,1.4); s.save(OUT)

def charm():
    s=W('charm'); PK=ramp('8c1c58 c03c7c e868a0 fc98c0 ffc4dc ffe4ee fffafc'); PL=ramp('a8407c d468a4 f094c0 fcbcd8 ffdaea fff2f8'); SK=ramp('d08c98 ecb4b4 fcd4cc ffe8e0 fff6f0'); CO=ramp('144436 1f6048 34845c 5cac74 98d498 d0f4c0'); RI=ramp('d84888 f880b0 ffb4d0 ffe0ec ffffff'); HR=ramp('a02868 cc4c8c ec7cb0 fcaccc ffd4e4 fff0f6')
    st=lambda x,y,z,nx,ny,nz,i,j: sh(SK,2.6+.8*(nz<0)-.5*(ny<0),i,j)
    s.G('hip','b',(0,36,0)); LL=(16,14.6)
    for q,n in((-1,'l'),(1,'r')):
        x=q*2.4; s.G('th'+n,'b',(x,35,0)); s.B('th'+n,x-1.5,18.6,-1.5,3,17,3,lambda x_,y,z,nx,ny,nz,i,j: sh(PL,3+.8*((i+j)%4==0),i,j)); s.G('kn'+n,'th'+n,(x,19,0)); s.B('kn'+n,x-1.5,4,-1.5,3,15,3,lambda x_,y,z,nx,ny,nz,i,j: sh(PK,3.2,i,j) if (int(math.floor(y))+i)%5==0 and y<14 else sh(PL,3.4,i,j)); s.G('ft'+n,'kn'+n,(x,4.4,0)); s.B('ft'+n,x-1.5,1,-3,3,4,5,lambda x_,y,z,nx,ny,nz,i,j: sh(PK,3+ny,i,j)); s.B('ft'+n,x-1,0,-5,2,2,4,lambda x_,y,z,nx,ny,nz,i,j: sh(PK,2.6+ny,i,j))
        s.flower('sf'+n,'ft'+n,(x,5,-2.6),(0,0,0),[(5,3,3,30)],PL,GOLDL,cs_=1,share='shoe')
    cor=lambda x,y,z,nx,ny,nz,i,j: sh(CO,2.4+1.5*(1-abs(x)/5)+ny-(1.3 if (int(math.floor(y))+int(abs(x)*1.2))%4==0 else 0),i,j)
    s.B('hip',-4,34,-3,8,5,6,cor); s.G('to','hip',(0,38,0)); s.B('to',-3,38,-2.5,6,6,5,cor); s.B('to',-4,43,-3,8,6,6,cor); s.B('to',-3.5,48,-2.5,7,2,5,st); s.B('to',-1,49,-1,2,5,2,st)
    s.flower('br','to',(0,47.6,-3.4),(-6,0,0),[(6,3,4,20),(5,2,3,46)],PK,GOLDL,cs_=1,share='brc')
    sk=[]    # 네 겹 꽃잎 치마: 아래로 갈수록 길고 옅다
    for k,(n,w,L,t,rp) in enumerate(((12,12,(12,10,4),-148,PL),(12,12,(10,8,4),-134,PL),(10,11,(9,7,3),-118,PK),(9,9,(7,5,3),-102,PK),(9,5,(6,5),-92,CO))):
        for i in range(n): a=360/n*i+k*17; nn=s.blade(f'sk{k}_{i}','hip',(-3.2*sn(rad(a)),36.4+k*.9,-3.2*cs(rad(a))),(t,a,0),w,[(l,0 if j==0 else 10 if j==1 else 22) for j,l in enumerate(L)],rp,ROUND if k<4 else POINT,'petal' if k<4 else 'leaf',True,(1.4,1,1.2,.6,1)[k],5.4 if k>1 else 4.8,share=f'sk{k}',tip=RI if k==1 else None); sk.append((nn,i,k))
    # 머리
    s.G('hd','to',(0,53,0)); hy=59
    F=['............','............','.KKKK..KKKK.','K.VVK..KVV.K','..VBk..kBV..','..Vkk..kkV..','..VV....VV..','.PP......PP.','.....mm.....','............']
    fc=eyes(F,dict(K=rgb('#5c1840'),V=rgb('#b8307c'),B=WHITE,k=lit(rgb('#ff7cc0')),P=rgb('#ffa4b0'),m=rgb('#d8385c')),6,hy+5)
    def face(x,y,z,nx,ny,nz,i,j):
        q=fc(x,y) if nz<0 else None
        return q or sh(SK,3.3-(abs(x)>5)*.5-(y<hy-4)*.6,i,j)
    s.B('hd',-6,hy-5,-5.5,12,10,11,face); s.B('hd',-5,hy-6,-4.5,10,12,9,face,-.02)
    hair=[]    # 꽃잎 머리: 정수리에서 겹겹이 흘러내린다
    for i in range(10): a=36*i+18; s.blade(f'tp{i}','hd',(-1.4*sn(rad(a)),hy+7,-1.4*cs(rad(a))),(-112,a,0),7,[(6,0),(5,34)],HR,ROUND,'petal',True,.6,4.6,share='tp') if not (-30<((a+180)%360-180)<30) else None
    for q in(-1,1):
        for i,(x,y,z,ry,L,w) in enumerate(((3,6.6,-6.2,0,(6,4),6),(6.2,5.8,-3.6,56,(9,7,5),6),(7,5.4,.6,90,(10,8,6),7),(6,5.4,4.4,130,(12,10,8),8))): nn=s.blade(f'hr{q}{i}','hd',(q*x,hy+y,z),(8,-q*ry,q*(44 if i==0 else 6)),w,[(l,-4 if j else 0) for j,l in enumerate(L)],HR,ROUND,'petal',False,.6,5.2,share=f'hr{i}'); hair.append((nn,i+q))
    for i in range(3): nn=s.blade(f'hb{i}','hd',((i-1)*4,hy+5.6,6),(10,180-(i-1)*20,0),9,[(13,0),(12,-6),(9,14)],HR,ROUND,'petal',False,.4,5.2,share='hb'); hair.append((nn,i+3))
    for i,(x,L,rz) in enumerate(((-5,7,-18),(-2.6,4,-10),(0,4,4),(2.8,4,12),(5,7,20))): s.blade(f'bg{i}','hd',(x,hy+7,-5.4-(i%2)*.4),(12,0,rz),5,[(2,0),(L-2,-14)],HR,ROUND,'petal',False,.8,5,share=f'bg{L}')
    s.flower('hat','hd',(4.6,hy+8,-4),(38,-26,-14),[(7,8,8,8),(7,7,7,28),(6,5,5,50),(5,4,4,68)],PK,GOLDL,cs_=2,share='hat'); 
    for i,a in enumerate((70,130,190)): g=s.G(f'htz{i}','hat',(4.6,hy+8.4,-3),(0,0,-a)); s.blade(f'htl{i}',g,(4.6,hy+13,-3),(4,0,0),6,[(9,0)],CO,POINT,share='htl')
    for i,(x,z,r_) in enumerate(((-5.6,-3,20),(-6.6,1,40))): s.flower(f'hf{i}','hd',(x,hy+5.4-i,z),(18,r_,0),[(5,4,4,14),(5,3,3,44)],PL,GOLDL,cs_=1,share='hf')
    # 나비 날개
    WG=ramp('c04890 e880b8 f8b0d8 ffd8ec fff4fa')
    def wing(top,q):
        def f(x,y,z,nx,ny,nz,i,j):
            u=abs(x)/22; v=(y-(46 if top else 45))/(22 if top else -20); 
            if v<-.08: return None
            r=math.hypot(u,v); a=math.atan2(v,u); R_=(.62+.4*sn(a*1.0+.35)) if top else (.5+.34*sn(a*1.4+.2)+.05*sn(a*9))
            if r>R_: return None
            e=(R_-r)*22; 
            if e<1.6: return sh(WG,.4,i,j)
            if e<3.6 and int(a*12)%2: return lit(rgb('#fff6fb'))
            if int(a*11+r*1.5)%3==0 and int(a*22)%6==0: return sh(WG,1,i,j)
            d=math.hypot(u-.42*cs(.75),v-.42*sn(.75)*(1.2)); 
            if d<.13: return lit(rgb('#ffe88c')) if d<.07 else rgb('#d84c90')
            return sh(WG,1.4+2.8*r/R_,i,j)
        return f
    for q in(-1,1):
        s.G(f'wa{q}','to',(q*1.2,46,3.4),(0,-q*28,0)); s.B(f'wa{q}',0 if q>0 else -24,44,3.4,24,24,0,wing(True,q)); s.G(f'wb{q}','to',(q*1.2,45,3.8),(0,-q*36,0)); s.B(f'wb{q}',0 if q>0 else -20,26,3.8,20,21,0,wing(False,q))
        n='l' if q<0 else 'r'; s.G('ua'+n,'to',(q*4.6,48,0)); s.B('ua'+n,q*4.6-1,37,-1,2,12,2,st); [s.blade(f'sl{n}{i}','ua'+n,(q*4.6-1*sn(rad(72*i)),49,-1*cs(rad(72*i))),(-130,72*i,0),6,[(4,0),(4,30)],PK,ROUND,'petal',True,1,5.4,share='slv') for i in range(5)]
        s.G('fa'+n,'ua'+n,(q*4.6,37.4,0)); s.B('fa'+n,q*4.6-1,27,-1,2,11,2,st,-.05); s.B('fa'+n,q*4.6-1,24.6,-1,2,3,2,st,-.15); [s.blade(f'cf{n}{i}','fa'+n,(q*4.6-1*sn(rad(90*i)),30,-1*cs(rad(90*i))),(-60,90*i,0),4,[(4,0)],PL,ROUND,'petal',share='cuff') for i in range(4)]
    # 리듬 체조 리본
    rib=[]; par='far'; x,y=4.6,25
    for j in range(16): n=f'rb{j}'; s.G(n,par,(x,y,0)); s.B(n,x-1.5,y-4,0,3,4,0,lambda x_,y_,z,nx,ny,nz,i,jj,j=j: lit(RI[4]) if (jj+j*4)%9==0 else sh(RI,1.2+2*(i==1)+j*.05,i,jj),.03); par=n; y-=4; rib.append(n)
    H=["_pp_pp_","pwppppp","ppppppp","_ppppp_","__ppp__","___p___"]; hf=lambda c:(lambda x,y,z,nx,ny,nz,i,j: None if H[j][i]=='_' else lit(RI[4] if H[j][i]=='w' else c)); HN=8
    for i in range(HN): g=s.G(f'ht{i}','root',(0,0,0)); s.B(g,-3.5,-3,0,7,6,0,hf(rgb('#ff6ca8') if i%2 else rgb('#ff9cc8')),0,f'ht{i%2}')
    go=motes(s,10,RI,26,56,1,8,1)
    def common(T,k,a,flare=lambda t:0):
        for nn,i,z in sk:
            for j,b in enumerate(nn): s.mv(b,lambda t,i=i,j=j,z=z:((flare(t)*(1-.12*z) if j==0 else 0)+a*(2.6+2*j)*sn(k*TAU*t/T-j*.9+i*TAU/6+z*.6),0,0))
        for nn,i in hair:
            for j,b in enumerate(nn): s.mv(b,lambda t,i=i,j=j:(-flare(t)*.45*(j<2)+a*(2+2.4*j)*sn(k*TAU*t/T-j*.8+i),0,a*(1.5+1.5*j)*sn(k*TAU*t/T-j*.7+i*2)))
        for q in(-1,1): s.mv(f'wa{q}',lambda t,q=q:(0,q*(16*sn(TAU*t/T*max(2,k)*1.0)-6),0)); s.mv(f'wb{q}',lambda t,q=q:(0,q*(12*sn(TAU*t/T*max(2,k)-.6)-4),0))
        go(1)
    def ribbon(T,k,a,base=0):
        for j,b in enumerate(rib): s.mv(b,lambda t,j=j:((base if j else 0)+a*sn(k*TAU*t/T-j*.62)*(0.5+j*.05),0,a*.8*cs(k*TAU*t/T-j*.62)*(.5+j*.05)))
    def hearts(T,r=26):
        for i in range(HN): u=lambda t,i=i:(t/T+i/HN)%1; s.mv(f'ht{i}',lambda t:(0,0,8*sn(TAU*t/T*2)),lambda t,u=u,i=i:((r-6*u(t))*cs(TAU*(i*.38+u(t)*.6)),24+54*u(t),(r-6*u(t))*sn(TAU*(i*.38+u(t)*.6))),lambda t,u=u:max(.01,1.1*sn(pi*u(t))))
    def legs(f,by,yaw=None):
        for n in'lr':
            A=lambda t,n=n:ik(f(n,t)[0],30.6+by(t)-f(n,t)[1],*LL,1); s.mv('th'+n,lambda t,A=A,n=n:(A(t)[0],0,(1 if n=='r' else -1)*(f(n,t)[2] if len(f(n,t))>2 else 0))); s.mv('kn'+n,lambda t,A=A:(A(t)[1]-A(t)[0],0,0)); s.mv('ft'+n,lambda t,A=A,n=n:(-A(t)[1]*.8-f(n,t)[1]*4-8,0,0))
    # 왈츠: 한 바퀴를 부드럽게 돌며 나아간다. 한 발은 축, 한 발은 뒤로 뻗는다
    T=3.2; s.clip('walk',T,24); by=lambda t:1.4*sn(3*TAU*t/T-.6)-.6; spin=lambda t:360*(t/T-sn(TAU*t/T)/TAU*.75)
    legs(lambda n,t:(2*sn(3*TAU*t/T),1.4*max(0,sn(3*TAU*t/T))) if n=='l' else (-6-5*sn(TAU*t/T),9+5*sn(TAU*t/T-1),6),by); s.mv('b',lambda t:(0,spin(t),0)); s.mv('hip',lambda t:(0,0,4*sn(TAU*t/T)),lambda t:(0,by(t),0)); s.mv('to',lambda t:(6+3*sn(TAU*t/T),0,-8*sn(TAU*t/T-.5))); s.mv('hd',lambda t:(8,-14*sn(TAU*t/T-.9),9*sn(TAU*t/T-.8)))
    s.mv('ual',lambda t:(24,0,-104-22*sn(TAU*t/T-.4))); s.mv('fal',lambda t:(18+10*sn(TAU*t/T-.9),0,-26)); s.mv('uar',lambda t:(20,0,84+22*sn(TAU*t/T-.4))); s.mv('far',lambda t:(26+10*sn(TAU*t/T-1),0,20)); common(T,3,1.1,lambda t:9+7*sn(TAU*t/T-pi/2)); ribbon(T,2,26); hearts(T)
    T=4.8; s.clip('idle',T,14); by=lambda t:-.4+.5*sn(TAU*t/T*2); legs(lambda n,t:(0,0) if n=='l' else (-5,2.4,3),by); s.mv('hip',lambda t:(0,6*sn(TAU*t/T),3*sn(TAU*t/T)),lambda t:(0,by(t),0)); s.mv('to',lambda t:(1.5*sn(TAU*t/T*2),0,-5*sn(TAU*t/T-.4))); s.mv('hd',lambda t:(3+2*sn(TAU*t/T*2),-6*sn(TAU*t/T),8*sn(TAU*t/T-.8))); s.mv('ual',lambda t:(26+4*sn(TAU*t/T),0,-34-6*sn(TAU*t/T-.5))); s.mv('fal',lambda t:(60+6*sn(TAU*t/T-.8),0,34)); s.mv('uar',lambda t:(10,0,60+8*sn(TAU*t/T-.6))); s.mv('far',lambda t:(20,0,34+8*sn(TAU*t/T-1.1))); common(T,2,.8); ribbon(T,2,20); hearts(T)
    # 무릎 굽혀 인사한 뒤 손 키스로 큰 하트를 날린다
    s.clip('act',3,20); c=ez((0,0),(.6,1),(1,1),(1.5,0),(3,0)); k=ez((0,0),(1.1,0),(1.5,1),(1.8,1),(2.05,2),(2.5,2),(3,0)); C_=lambda t:c(t)[0]; Kx=lambda t:min(1,k(t)[0]); Ky=lambda t:max(0,k(t)[0]-1); by=lambda t:-.4-8*C_(t); legs(lambda n,t:(3*C_(t),0) if n=='l' else (-5-9*C_(t),2.4,3),by); s.mv('hip',pos=lambda t:(0,by(t),0)); s.mv('to',lambda t:(-20*C_(t)-6*Ky(t),0,0)); s.mv('hd',lambda t:(-10*C_(t)+4,0,10*Kx(t)*(1-Ky(t)))); s.mv('ual',lambda t:(26-10*C_(t)+40*Kx(t)+22*Ky(t),0,-34-40*C_(t)+20*Kx(t))); s.mv('fal',lambda t:(60-40*C_(t)+66*Kx(t)-96*Ky(t),0,34*(1-C_(t)))); s.mv('uar',lambda t:(10,0,60+30*C_(t))); s.mv('far',lambda t:(20,0,34-20*C_(t)))
    common(3,2,1,lambda t:8*C_(t)); ribbon(3,2,22); hearts(3); v=lambda t:clamp(0,1,(t-2)/.95); s.mv('ht0',pos=lambda t:(-4*v(t),58+4*sn(v(t)*9),-10-62*v(t)),scale=lambda t:.01 if t<2 or t>2.93 else .6+2.6*sm(0,.5,v(t))*(1-sm(.85,1,v(t)))); s.save(OUT)

def poison():
    s=W('poison'); PU=ramp('1c0832 381058 5c208c 8840bc b46ce0 d8a4f8 f2dcff'); FL=ramp('4c3c5c 78648c a890b8 d0bcdc ecdff2 fcf6ff'); TX=ramp('2c7c1c 54b428 8ce43c c8ff70 f4ffc4'); 
    pts=[(rad(a),rad(b),r) for a,b,r in((10,30,.2),(64,22,.15),(120,34,.2),(176,20,.16),(226,32,.21),(280,24,.16),(328,36,.14),(40,58,.17),(150,62,.18),(260,60,.18),(95,8,.11),(205,6,.11),(305,6,.12),(350,8,.1),(150,4,.09))]
    cy=33
    def cap(x,y,z,nx,ny,nz,i,j):
        r=math.hypot(x,z); a=math.atan2(x,-z)%TAU
        if ny<0: return lit(sh(TX,2.6-abs(r-9)*.24,i,j)) if int(a*15)%3==0 and r<19 else sh(FL,1.2+(int(a*15)%3)*.8-r*.04,i,j)
        el=math.atan2(max(0,y-cy),r*.78)
        for pa,pe,pr in pts:
            d=math.hypot(((a-pa+pi)%TAU-pi)*cs(el),el-pe)
            if d<pr: return lit(sh(TX,3.4-d/pr*2.4,i,j))
            if d<pr+.055: return sh(PU,.6,i,j)
        return sh(PU,1.2+3.1*sm(-.1,1.2,el)+1.1*vn(a*3,el*5)-(1.1 if y<cy+2 else 0)+.5*ny,i,j)
    F=['................','..KKKK....KKKK..','.KGGGGK..KGGGGK.','.KGWWgK..KGWWgK.','.KGWWgK..KGWWgK.','.KKgggK..KgggKK.','...KKK....KKK...','.PP....KK....PP.','....K.KggK.K....','.....KgKKgK.....']
    fc=eyes(F,dict(K=rgb('#2c1440'),G=lit(TX[2]),g=lit(TX[1]),W=lit(TX[4]),P=rgb('#c888e0')),8,26)
    def body(x,y,z,nx,ny,nz,i,j):
        q=fc(x,y) if nz<0 and abs(x)<8 else None
        return q or sh(FL,3.8-(y>27)*1.4-(y<11)*1.2+1*vn(x*.3,y*.12,z*.3)-(1 if int(x+z+99)%5==0 else 0)-.7*(ny<0),i,j)
    s.G('bod','b',(0,8,0)); s.B('bod',-8,8,-8,16,25,16,body); s.B('bod',-9.5,7,-6.5,19,12,13,body); s.B('bod',-6.5,7,-9.5,13,12,19,body); s.B('bod',-8.5,6,-8.5,17,8,17,body,-.05)
    vl=[]
    for i in range(14): a=360/14*i; vl.append(s.blade(f'vl{i}','bod',(-8*sn(rad(a)),16,-8*cs(rad(a))),(-140,a,0),7,[(5,0),(5,16)],FL,ROUND,'petal',True,.4,5,share='veil')) if not(i in(0,1,13)) else None    # 치마 같은 턱받이
    vl=[v for v in vl if v]
    s.G('cap','bod',(0,31,0))
    for r,h,y in((17,3,31),(20,4,33),(19,4,37),(17,4,41),(14,3,45),(10,3,48),(5,2,51)):
        for a,b in((1,.62),(.62,1),(.84,.84)): w,d=2*round(r*a),2*round(r*b); s.B('cap',-w/2,y,-d/2,w,h,d,cap,.01*(a!=1))
    fr=[]
    for i in range(18): a=20*i; r=18.4 if i%2 else 19.6; fr.append(s.blade(f'fr{i}','cap',(-r*sn(rad(a)),33,-r*cs(rad(a))),(-168,a,0),7,[(4,0),(3+i%3,-10)],PU,ROUND,'petal',True,1,4.8,share=f'fr{i%3}'))
    dr=[]
    for i,(a,l) in enumerate(((25,4),(70,6),(110,4),(160,6),(200,4),(250,6),(300,5),(335,4))): dr.append(s.chain(f'dr{i}','cap',(-18.6*sn(rad(a)),32,-18.6*cs(rad(a))),[(l,0,0),(l-1,0,0)],[2,1],lambda x,y,z,nx,ny,nz,i,j: lit(sh(TX,2+(i+j)%2,0,0)))); s.G(f'dp{i}',f'dr{i}1',(-18.6*sn(rad(a)),33-2*l,-18.6*cs(rad(a)))); s.B(f'dp{i}',-18.6*sn(rad(a))-1,31-2*l,-18.6*cs(rad(a))-1,2,3,2,lambda *q: lit(TX[3]),0,'drip')
    # 어깨와 갓 위에 돋은 아기 버섯
    for i,(p,x,y,z,h,r,rz) in enumerate((('cap',9,46,-7,6,4,-22),('cap',13,43,-2,4,3,-34),('cap',-12,44,5,6,4,28),('bod',-9.5,14,-4,4,3,36),('bod',9,11,3,4,3,-40))):
        g=s.G(f'bb{i}',p,(x,y,z),(0,0,rz)); s.B(g,x-1,y-1,z-1,2,h+1,2,lambda *q: sh(FL,3,q[6],q[7]),0,f'bbs{h}'); s.B(g,x-r,y+h,z-r+1,2*r,2,2*r-2,lambda x_,y_,z_,nx,ny,nz,i,j: lit(TX[3]) if (i*5+j*3)%11==0 and ny>0 else sh(PU,3+ny-(ny<0)*2,i,j),0,f'bbc{r}'); s.B(g,x-r+1,y+h,z-r,2*r-2,3,2*r,lambda x_,y_,z_,nx,ny,nz,i,j: lit(TX[3]) if (i*5+j*3)%11==4 and ny>0 else sh(PU,3.4+ny-(ny<0)*2,i,j),0,f'bbd{r}')
    for q,n in((-1,'l'),(1,'r')):
        x=q*5; s.G('lg'+n,'b',(x,9,0)); s.B('lg'+n,x-3,2,-3,6,8,6,lambda x_,y,z,nx,ny,nz,i,j: sh(FL,1.8+.8*vn(x_*.4,y*.3),i,j)); s.B('lg'+n,x-4,0,-6,8,4,10,lambda x_,y,z,nx,ny,nz,i,j: sh(PU,1.6+1.4*(ny>0)+vn(x_*.4,z*.4),i,j)); [s.B('lg'+n,x+k*2.4-1,0,-8,2,2,3,lambda x_,y,z,nx,ny,nz,i,j: sh(PU,1.4+ny,i,j),0,'toe') for k in(-1,0,1)]
        a=s.chain('ar'+n,'bod',(q*9,19,0),[(6,0,q*34),(6,14,-q*12),(4,20,-q*10)],[4,3,3],lambda x_,y,z,nx,ny,nz,i,j: sh(FL,2.4+.8*vn(x_*.4,y*.3),i,j)); [s.blade(f'fn{n}{k}',a[-1],(q*9,3.6,0),(180-20+k*24,q*90,0),3,[(4,0)],PU,ROUND,'petal',share='fng') for k in(-1,0,1)]
    go=motes(s,20,TX,26,44,1,10)
    def common(T,k,a):
        for i,v in enumerate(vl):
            for j,b in enumerate(v): s.mv(b,lambda t,i=i,j=j:(a*(3+3*j)*sn(k*TAU*t/T-j*.8+i*.5),0,0))
        for i,v in enumerate(fr):
            for j,b in enumerate(v): s.mv(b,lambda t,i=i,j=j:(a*(3+4*j)*sn(k*TAU*t/T-j*.9+i*.35),0,0))
        for i,v in enumerate(dr):
            for j,b in enumerate(v): s.mv(b,lambda t,i=i,j=j:(a*(5+4*j)*sn(k*TAU*t/T-j*.9+i),0,a*5*sn(k*TAU*t/T-j+i*2)),scale=lambda t,i=i:(1,.75+.4*((t*max(1,round(T/2))/T+i*.37)%1),1))
        for i in range(5): s.mv(f'bb{i}',lambda t,i=i:(a*4*sn(k*TAU*t/T-1+i),0,a*5*sn(k*TAU*t/T-1.4+i)))
    # 뒤뚱뒤뚱: 무게가 실린 발 쪽으로 몸이 기울고, 갓은 반 박자 늦게 따라온다
    T=1.2; s.clip('walk',T,28)
    for q,n in((-1,'l'),(1,'r')): f=lambda t,q=q:step(t/T+(0 if q<0 else .5),13,5,.56); s.mv('lg'+n,lambda t,f=f:(dgr(math.atan2(f(t)[0],10))*.55+f(t)[1]*2,0,0),lambda t,f=f:(0,f(t)[1],-f(t)[0]*.6)); s.mv(f'ar{n}0',lambda t,q=q:(q*22*sn(TAU*t/T),0,q*8*sn(2*TAU*t/T))); s.mv(f'ar{n}1',lambda t,q=q:(q*14*sn(TAU*t/T-.7),0,0))
    s.mv('bod',lambda t:(-3,7*sn(TAU*t/T),-10*sn(TAU*t/T+.35)),lambda t:(2.4*sn(TAU*t/T+.35),1.4*abs(sn(TAU*t/T+.35)),0),lambda t:(1+.025*cs(2*TAU*t/T),1-.035*cs(2*TAU*t/T),1+.025*cs(2*TAU*t/T))); s.mv('cap',lambda t:(3*sn(2*TAU*t/T-.8),-4*sn(TAU*t/T-.4),8*sn(TAU*t/T-.45)),lambda t:(0,.9*sn(2*TAU*t/T-1),0)); common(T,2,1); go(1)
    T=4; s.clip('idle',T,14); b=lambda t:sn(TAU*t/T*2); s.mv('bod',lambda t:(0,6*sn(TAU*t/T),3*sn(TAU*t/T)),scale=lambda t:(1+.02*b(t),1-.02*b(t),1+.02*b(t))); s.mv('cap',lambda t:(2*b(t-.3),-3*sn(TAU*t/T),-5*sn(TAU*t/T-.5)),lambda t:(0,.6*b(t-.4),0)); common(T,2,.7); go(2)
    for q,n in((-1,'l'),(1,'r')): s.mv(f'ar{n}0',lambda t,q=q:(8*sn(TAU*t/T+q),0,q*5*b(t)))
    s.clip('act',2.4,24); u=ez((0,0),(.7,1),(.86,-1),(1.1,.35),(1.35,-.15),(1.6,0),(2.4,0)); U=lambda t:u(t)[0]; s.mv('b',pos=lambda t:(0,ez((0,0),(.72,0),(.95,7),(1.2,0),(2.4,0))(t)[0],0)); s.mv('bod',scale=lambda t:(1+.12*U(t),1-.2*U(t),1+.12*U(t))); s.mv('cap',scale=lambda t:(1-.14*U(t),1+.08*U(t),1-.14*U(t))); common(2.4,4,1.6)
    for q,n in((-1,'l'),(1,'r')): s.mv(f'ar{n}0',lambda t,q=q:(0,0,q*(-10*max(0,U(t))+60*max(0,-U(t)))))
    for i in range(20): a=TAU*i/20*3+i; v=lambda t:sm(.8,1.5,t)*.75+.25*clamp(0,1,(t-1.2)/1.2); s.mv(f'mo{i}',pos=lambda t,a=a,i=i:(52*v(t)*cs(a)*(.6+.4*(i%3)/2),30+14*sn(v(t)*pi)*(1+i%4*.4)-8*v(t),52*v(t)*sn(a)*(.6+.4*(i%3)/2)),scale=lambda t:max(.01,2.4*sm(.78,.95,t)*(1-sm(1.7,2.35,t))))
    s.save(OUT)

def melon():
    s=W('melon'); RD=ramp('0a2c18 124424 1c6030 30843c 60ac48 9cd464 d4f49c'); FLS=ramp('7c0c20 b81c30 e43c48 ff6c68 ffa494'); HOT=ramp('e84c10 ff8c20 ffc848 fff4b0'); RC=15; cy=16
    crack=lambda a,y: abs(((a*2.2+.9*vn(a*3,y*.3)*1.6+y*.09)%1.57)-.5)<.05+.03*vn(a*9,y)
    F=['......................','.K..................K.','.KKK..............KKK.','..KKKK..........KKKK..','..KEEKKK......KKKEEK..','..KEeeEK......KEeeEK..','...KEeEK......KEeEK...','....KKK........KKK....','......................','W....................W','WWWWWWWWWWWWWWWWWWWWWW','WrTTrTTTrTTTTrTTTrTTrW','.WrTrrTrrrTTrrrTrrTrW.','.WrrrrrrsrrrrsrrrrrrW.','..WrrTrrrrrrrrrrTrrW..','..WrTTTrrTTTTrrTTTrW..','...WWTTTTTTTTTTTTWW...','.....WWWWWWWWWWWW.....']
    fc=eyes(F,dict(K=rgb('#08140c'),E=lit(HOT[1]),e=lit(HOT[3]),W=rgb('#e4f8b0'),T=rgb('#fffcf0'),r=lit(FLS[1]),s=rgb('#240810')),11,cy+11)
    def rind(x,y,z,nx,ny,nz,i,j):
        if nz<0 and z<-4:
            q=fc(x,y)
            if q: return q
        a=math.atan2(x,z); lat=(y-cy)/RC; w=sn(a*8+1.6*vn(a*4,y*.22)*2-.8)
        v=1.3+2.6*sm(.15,.75,w)+.7*vn(x*.5,y*.5,z*.5)+.9*lat-(.8 if abs(w-.2)<.12 else 0)
        if y>cy+RC-1.6: v=2.2+math.hypot(x,z)*.2
        return sh(RD,v,i,j)
    s.G('sq','b',(0,0,0)); s.G('ball','sq',(0,cy,0))
    for a,b,c in[(1,.32,.32),(.32,1,.32),(.32,.32,1),(.92,.46,.3),(.92,.3,.46),(.46,.92,.3),(.3,.92,.46),(.46,.3,.92),(.3,.46,.92),(.8,.56,.46),(.8,.46,.56),(.56,.8,.46),(.46,.8,.56),(.56,.46,.8),(.46,.56,.8),(.64,.64,.64)]: w,h,d=(2*round(RC*q) for q in(a,b,c)); s.B('ball',-w/2,cy-h/2,-d/2,w,h,d,rind)
    # 빛이 새어 나오는 금: 터지기 전에 부푼다
    def gl(x,y,z,nx,ny,nz,i,j):
        if z<0 and abs(x)<12 and y<cy+10: return None
        return lit(sh(HOT,1.4+1.6*vn(x*.5,y*.5,z*.5),i,j)) if crack(math.atan2(x,z),y) and not ny else None
    s.G('glo','ball',(0,cy,0))
    for a,b,c in[q for q in [(1,.32,.32),(.32,1,.32),(.32,.32,1),(.92,.46,.3),(.92,.3,.46),(.46,.92,.3),(.3,.92,.46),(.46,.3,.92),(.3,.46,.92),(.8,.56,.46),(.8,.46,.56),(.56,.8,.46),(.46,.8,.56),(.56,.46,.8),(.46,.56,.8),(.64,.64,.64)] if q[1]<.7]: w,h,d=(2*round(RC*q) for q in(a,b,c)); s.B('glo',-w/2,cy-h/2,-d/2,w,h,d,gl,.12)
    for q in(-1,1): s.G(f'bw{q}','ball',(q*6,cy+8,-11),(0,q*22,-q*20)); s.B(f'bw{q}',q*6-4,cy+7.4,-13.4,8,2,4,lambda x,y,z,nx,ny,nz,i,j: sh(RD,3+ny+(i%3==0),i,j))
    for i,(x,l,up) in enumerate(((-7,4,0),(-2.4,3,0),(2.4,3,0),(7,4,0),(-5,3,1),(5,3,1))): s.B('ball',x-1,cy-1-l if not up else cy-6,-round(math.sqrt(225-x*x-9))-1,2,l,2,lambda x_,y,z,nx,ny,nz,i,j: rgb('#fffdf4') if j<l-1 else rgb('#e4e0b8'),-.1)
    for i in range(6): a=60*i+15; s.blade(f'cl{i}','ball',(-2*sn(rad(a)),cy+RC-.4,-2*cs(rad(a))),(-68-(i*13)%14,a,0),7,[(6,0),(5,-26)],LEAF,POINT,share='cl')
    fz=s.chain('fz','ball',(0,cy+RC-1,0),[(5,12,0),(4,26,8),(4,34,10),(3,30,0)],[3,2,2,2],lambda x,y,z,nx,ny,nz,i,j: sh(STEM,1.4+2*((int(math.floor(y))+i)%3>0),i,j),down=False); ty=cy+RC-1+16; s.G('sp',fz[-1],(0,ty,0)); s.ball('sp',(0,ty,0),2,lambda *a: lit(HOT[3]))
    star=lambda x,y,z,nx,ny,nz,i,j: (lambda r,a: None if r>2+6*(1-min(a,45-a)/22.5)**2 else lit(sh(HOT,3.4-r*.36,i,j)))(math.hypot(x,y-ty),dgr(math.atan2(x,y-ty))%45); s.G('st1','sp',(0,ty,0)); s.B('st1',-8,ty-8,0,16,16,0,star); s.G('st2','sp',(0,ty,0),(0,90,20)); s.B('st2',-8,ty-8,0,16,16,0,star)
    for q in(-1,1):  # 도르르 말린 덩굴손
        s.chain(f'td{q}','ball',(q*3,cy+RC-1.4,1),[(5,30,-q*40),(4,0,-q*46),(4,0,-q*60),(3,0,-q*74),(2,0,-q*80)],[1]*5,lambda x,y,z,nx,ny,nz,i,j: sh(STEM,3,i,j),down=False)
    # 폭발 조각: 반달 수박, 씨, 불꽃
    def slice_(x,y,z,nx,ny,nz,i,j):
        r=math.hypot(x,y-5); 
        if nx or ny or y>5 or r>9.6: return None
        return sh(RD,2.6+2*((i//2)%2),i,j) if r>8.4 else rgb('#eafcc0') if r>7.4 else rgb('#240810') if (i*7+j*5)%17==0 and r<6.4 else sh(FLS,3.2-r*.12,i,j)
    N=22
    for i in range(N):
        g=s.G(f'x{i}','root',(0,0,0)); 
        if i<8: s.B(g,-10,-5,-1.5,20,10,0,slice_,0,'sl'); s.B(g,-10,-5,1.5,20,10,0,slice_,0,'sl'); s.B(g,-6,-4,-1.5,12,9,3,lambda x,y,z,nx,ny,nz,i,j: sh(FLS,2.6,i,j) if ny>0 else sh(RD,2,i,j) if ny<0 else None,0,'slm')
        else: s.B(g,-1.5,-1.5,-1.5,3,3,3,(lambda *a: lit(HOT[(a[6]+a[7])%2+2])) if i%2 else (lambda *a: rgb('#240810')),0,f'bit{i%2}')
    s.G('ring','root',(0,cy,0)); s.G('rg2','ring',(0,cy,0)); s.ball('rg2',(0,cy,0),16,lambda x,y,z,nx,ny,nz,i,j: lit(sh(HOT,1+3*vn(x*.3,y*.3,z*.3),i,j)) if (i+j)%2 else None)
    def base(T,glow):
        for i in range(N): s.mv(f'x{i}',scale=lambda t:.01)
        s.mv('ring',scale=lambda t:.01); s.mv('st1',lambda t:(0,0,360*t/T*max(1,round(T)))); s.mv('st2',lambda t:(0,0,-360*t/T*max(1,round(T)))); s.mv('sp',scale=lambda t:1+.25*sn(TAU*t/T*max(2,round(T*4)))+.15*sn(TAU*t/T*max(3,round(T*7)))); s.mv('glo',scale=glow)
    lag=lambda T,a,k:[s.mv(f'fz{j}',lambda t,j=j:(a*(4+3*j)*sn(k*TAU*t/T-j*.7),0,a*(3+2*j)*sn(k*TAU*t/T-j*.6+1))) for j in range(4)]+[s.mv(f'td{q}{j}',lambda t,j=j,q=q:(0,0,a*q*6*sn(k*TAU*t/T-j*.6))) for q in(-1,1) for j in range(5)]
    # 데굴데굴: 두 바퀴에 한 번 통 튀고, 닿을 때 눌린다
    T=2.4; s.clip('walk',T,28); hop=lambda t:(lambda u:(9*4*u*(1-u) if u<1 else 0))((t/T*1.0%1)/.42); sq=lambda t:(lambda p: .16*math.exp(-p*9)*cs(p*20) if p>0 else 0)((t/T%1)-.42)
    base(T,lambda t:.99); s.mv('ball',lambda t:(-360*t/T,0,0)); s.mv('sq',lambda t:(0,0,0),lambda t:(0,hop(t),0),lambda t:(1+sq(t),1-sq(t),1+sq(t))); lag(T,.8,3)
    T=3; s.clip('idle',T,16); base(T,lambda t:.99); s.mv('ball',lambda t:(3*sn(TAU*t/T*2),6*sn(TAU*t/T),9*sn(TAU*t/T))); s.mv('sq',scale=lambda t:(1+.025*sn(TAU*t/T*2),1-.03*sn(TAU*t/T*2),1+.025*sn(TAU*t/T*2))); lag(T,.8,2); [s.mv(f'bw{q}',lambda t,q=q:(0,0,-q*4*sn(TAU*t/T*2))) for q in(-1,1)]
    s.clip('act',3,24); BM=1.7; pf=lambda t:.34*sm(.1,BM,t)+.07*sn(t*t*9)*sm(.2,BM,t); gone=lambda t:.01 if BM+.06<t<2.8 else 1; base(3,lambda t:1+.035*sm(.1,BM,t)); s.mv('sq',lambda t:(0,0,3*sn(t*38)*sm(.4,BM,t)*(t<BM)),scale=lambda t:max(.01,(1+pf(t))*gone(t)) if t<2.78 else sm(2.78,3,t)); lag(3,1.4,6); [s.mv(f'bw{q}',lambda t,q=q:(0,0,-q*16*sm(.2,1,t)*(t<BM))) for q in(-1,1)]
    s.mv('ring',scale=lambda t:max(.01,(1+2.2*sm(BM,BM+.3,t))) if BM<t<BM+.24 else .01)
    for i in range(N):
        a=TAU*i/8+.3 if i<8 else TAU*i*.382; d=(40+i%3*9) if i<8 else 30+i%5*9; h=(26+i%4*7); v=lambda t:clamp(0,1.2,(t-BM)/.85); s.mv(f'x{i}',lambda t,i=i:((200+i*20)*min(1,v(t)),60*i,(120+i*30)*min(1,v(t))),lambda t,a=a,d=d,h=h:(d*(1-(1-min(1,v(t)))**2)*cs(a),max(4,cy+h*4*min(1,v(t))*(1-min(1,v(t)))-12*min(1,v(t))),d*(1-(1-min(1,v(t)))**2)*sn(a)),lambda t:.01 if t<BM else max(.01,1-sm(2.55,2.85,t)))
    s.save(OUT)
if __name__=='__main__':
    ALL=dict(vine=vine,poison=poison,charm=charm,melon=melon,tree=tree,sun=sun,trap=trap)
    for n in(sys.argv[2:] or ALL): ALL[n]()
