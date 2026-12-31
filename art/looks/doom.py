"""사망 선고의 몸. 등급이 아니라 레벨에 따라 m3*, m5* 뼈가 켜진다."""
import math
def doom(A,BASE,FACES,rect):
    BO='3a3230 6a5c50 9c8c76 c4b698 e2d8bc f6f0dc';CL='0b0a12 15141f 211f2f 302e44 434159 5a5874';RD='2a060a 4a0c12 741620 a02430 c83a42';IR='14161c 252931 3c424d 5a626f 828c99 b4bec8 e4eaee';BR='3a2208 6a4416 a06c24 d09a3c f4cc6c ffeeb0';DK='050407 08060a 0c0a10'
    EM=(120,44,6);z=A('doom','2a2728 423d3e 605959 827a75 a49a90',CL,CL,67,sleeve=5)
    for g in('right_arm','left_arm','right_leg','left_leg'):z.cubes=[c for c in z.cubes if c['name']!=g]
    for f in FACES:z.pat('head',f,0,0,['kkkkkkkk']*8,dict(k='08060a'))
    # ---- 해골: 이마, 눈썹뼈, 광대, 이빨을 따로 쌓는다
    B=lambda o,q,p=BO,**k:z.block('head',o,q,p,**k)
    B((-3.5,28.4,-5.2),(7,3.4,2.4),fade=.8);B((-3,31.2,-4.9),(6,1,2),dark=-.6);B((-3.7,25.9,-4.9),(7.4,2.8,1.4),DK,fade=0);B((-3.8,27.4,-4.6),(.9,2.6,2),dark=.5);B((2.9,27.4,-4.6),(.9,2.6,2),dark=.5)
    B((-.65,26.4,-5.4),(1.3,2.6,1.4));B((-.55,25.5,-5.55),(1.1,1.2,.5),DK,fade=0)
    for s in(1,-1):
        b=z.bone('head',(s*2,28.6,-5.4),(0,0,s*-15));z.block(b,(s*2-1.7,28.2,-5.9),(3.4,1,1.4),BO,dark=-.8)
        b=z.bone('head',(s*2.8,25.8,-5),(0,0,s*18));z.block(b,(s*2.8-1.1,25.2,-5.6),(2.2,1.2,1.6),BO)
        B((s*1.95-.6,27,-5.3),(1.2,1,.6),'e02a10 ff6a20 ffc860',glow=True)
    B((-2.6,24.4,-5.1),(5.2,1.2,1.4),dark=.4);B((-2.4,22.4,-4.7),(4.8,2.2,.6),DK,fade=0)
    for i in range(6):B((-2.45+i*.84,23.4+(.2 if i in(0,5) else 0),-5.3),(.66,1.3,.7),'c4b698 e2d8bc fffaea',fade=1)
    b=z.bone('head',(0,24.4,-2.5),(0,0,0),'jaw');z.block(b,(-2.5,21.2,-5),(5,1.1,2.6),BO,dark=.3);z.block(b,(-1.5,20.6,-5.2),(3,.8,1.6),BO)
    for i in range(5):z.block(b,(-1.95+i*.84,22.2,-5.1),(.62,.9,.6),'c4b698 e2d8bc fffaea')
    for s in(1,-1):z.block(b,(s*2.6-.5,21.6,-4.6),(1,3.4,1.6),BO,dark=.6)
    # ---- 두건: 앞은 넓게 벌어지고 뒤로 늘어진다
    for s in(1,-1):
        b=z.bone('head',(s*4,32,0),(0,0,s*7));z.block(b,(s*4.7-.9,21.8,-5),(1.8,10.6,10),CL);z.block(b,(s*4.7-1.05,21.6,-6.1),(2.1,10.8,1.3),RD,fade=1.2)
    B((-5,31.6,-5.2),(10,1.7,10.4),CL);B((-5.2,31.3,-6.2),(10.4,1.9,1.3),RD,dark=-.4);B((-4.6,22,3.9),(9.2,10,1.6),CL);B((-1.4,32.8,-6.4),(2.8,1.2,1.4),RD,dark=-.6)
    B((-4,33,-4),(8,2,8.6),CL);B((-2.9,34.8,-2.2),(5.8,1.8,7.4),CL);B((-1.9,36,.4),(3.8,1.8,5.8),CL);z.spike('head',(0,36.4,4.6),(112,0,0),7,3,CL)
    # ---- 어깨 망토, 가슴, 로브
    for s in(1,-1):
        b=z.bone('body',(s*3,24,0),(0,0,-s*14));z.block(b,(s*4.6-3,22.6,-3.6),(6,2,7.4),CL,dark=-.7);z.block(b,(s*5-3,20.4,-3.9),(6,2.4,8),CL);z.block(b,(s*5-3.1,19.8,-4.05),(6.2,.8,8.3),RD)
        for i in range(4):z.block(b,(s*5-2.8+i*1.5,18.4-(i%2)*1.1,-3.9),(1.2,1.6+(i%2)*1.1,.6),CL,dark=.4);z.block(b,(s*5-2.8+i*1.5,18.2-((i+1)%2)*1.2,3.5),(1.2,1.8+((i+1)%2)*1.2,.6),CL,dark=.4)
    for x,y,q in((0,23.6,2.8),(0,21.4,3.2),(0,19.2,3.2)):z.block('body',(x-.9,y-1,q),(1.8,1.6,1.2),BO,dark=.4)
    z.pat('body','front',0,0,['kkkkkkkk']*12,dict(k='08060a'))
    for i,y in enumerate((21.8,19.4,17,14.8)):
        w=4.3-.25*(i==3)
        for s in(1,-1):z.rope('body',[(s*(w-.1),y+.5,-1.2),(s*(w+.1),y+.2,-3.4),(s*(w-.8),y-.3,-4.9)],1,BO)
    # 모래시계. sandT는 줄고 sandB는 는다.
    z.block('body',(-3,21.6,-6.5),(6,1.2,4.6),BR);z.block('body',(-2.3,22.6,-5.9),(4.6,.7,3.4),BR,dark=-.6);z.block('body',(-3,11.4,-6.5),(6,1.2,4.6),BR);z.block('body',(-2.3,10.8,-5.9),(4.6,.7,3.4),BR,dark=.6)
    for s in(1,-1):
        z.block('body',(s*2.55-.35,12.5,-6.2),(.7,9.2,.7),BR,fade=.4);z.block('body',(s*2.55-.5,16.6,-6.35),(1,1,1),BR,dark=-.8)
    GL='241a18 3a2a24 584038';z.block('body',(-1.9,18.4,-5.2),(3.8,3.2,2.2),GL);z.block('body',(-1,16.4,-4.9),(2,2.2,1.6),GL);z.block('body',(-1.9,12.6,-5.2),(3.8,4,2.2),GL)
    SA='b04a0c d8761a f4a030 ffcc60 ffeaa0'
    b=z.bone('body',(0,18.2,-4.5),(0,0,0),'sandT');z.block(b,(-1.65,18.2,-5.7),(3.3,2.6,2.4),SA,glow=EM);z.block(b,(-.9,17.3,-5.5),(1.8,1,2),SA,glow=EM)
    b=z.bone('body',(0,12.6,-4.5),(0,0,0),'sandB');z.block(b,(-1.65,12.6,-5.7),(3.3,1.5,2.4),SA,glow=EM);z.block(b,(-1,14,-5.5),(2,1,2),SA,glow=EM);z.block(b,(-.45,14.9,-5.3),(.9,.8,1.4),SA,glow=EM)
    z.block('body',(-.2,14,-5.6),(.4,3.6,.5),'ffcc60 ffeaa0',glow=True)
    z.block('body',(-3.9,1,-2.4),(7.8,11.4,5),CL,dark=.9)
    for k,(rx,rz,L0,n,c) in enumerate(((4.5,2.9,10.6,10,RD),(4.9,3.2,9.6,10,CL))):
        for i in range(n):
            a=(i+.5*k)*math.tau/n+.15;x,q=rx*math.cos(a),rz*math.sin(a)
            if k and q<-2.2 and abs(x)<2.6:continue
            b=z.bone('body',(x,13,q),(-17*math.sin(a),-math.degrees(a)+90 if False else 0,17*math.cos(a)*-1),('in%d' if not k else 'hem%d')%i);L=L0+[.6,-1.4,1,-.4,0][i%5];w=3.3 if k else 3
            fx=abs(math.cos(a))>.75;sx,sz=((.9,w) if fx else (w,.9))
            z.block(b,(x-sx/2,13-L*.72,q-sz/2),(sx,L*.72,sz),c,fade=2.2)
            for j,(o,ln) in enumerate(((-.32,.3),(0,.18),(.34,.27))):
                o*=w;ox,oz=((0,o) if fx else (o,0));ww=w*.27;ax,az=((.7,ww) if fx else (ww,.7));z.block(b,(x+ox-ax/2,13-L*(.7+ln),q+oz-az/2),(ax,L*ln,az),c,dark=.5)
    z.block('body',(-4.7,11.9,-3),(9.4,1.3,6.2),'1c100a 30200f 4a3218');z.block('body',(-4.8,12.3,-3.1),(9.6,.5,6.4),BR)
    # ---- 팔: 넓은 소매에서 나온 뼈손
    for s,g in((1,'right_arm'),(-1,'left_arm')):
        x=s*6;z.block(g,(x-2.3,18.4,-2.4),(4.6,5.8,4.8),CL);z.block(g,(x-2.7,15.4,-2.8),(5.4,3.6,5.8),CL,dark=-.2);z.block(g,(x-2.85,14.8,-2.95),(5.7,.8,6.1),RD,dark=-.4);z.block(g,(x-2.2,14.6,-2.2),(4.4,.5,4.6),DK)
        for i in range(3):z.block(g,(x-2.4+i*1.7,12.9-(i%2)*.9,2.1),(1.3,2.2+(i%2)*.9,.7),CL,dark=.5)
        z.block(g,(x-1.2,12.2,-.8),(.9,3.4,1.4),BO);z.block(g,(x+.3,12.2,-.8),(.9,3.4,1.4),BO);z.block(g,(x-1.6,10.8,-1.2),(3.2,1.7,2.2),BO)
        for i in range(4):
            fxx=x-1.3+i*.87
            if s>0:z.block(g,(fxx-.33,9.4,-1.5),(.66,1.7,.8),BO);z.block(g,(fxx-.33,8.9,-1.5),(.66,.7,2.4),BO)
            else:z.spike(g,(fxx,11.2,-.6),(188+(i%2)*6,0,(i-1.5)*7),4.8,.8,BO,taper=.3)
    # ---- 낫: 오른손이 쥐고 세운다
    sc=z.bone('body',(6,17,-9.4),(0,0,0),'scythe');X,Q=6,-9.4
    for i,(y,h) in enumerate(((1,9),(9.6,9.6),(18.8,9.6),(28,11))):z.block(sc,(X-.6+[0,.25,-.15,0][i],y,Q-.6),(1.2,h,1.2),'1c100a 36200f 543418 74502a')
    for y in(9.2,18.6,27.8):z.block(sc,(X-.85,y,Q-.85),(1.7,1,1.7),BR)
    z.spike(sc,(X,1.4,Q),(180,0,0),2.6,1.3,IR,n=2)
    z.block(sc,(X-1.5,37.2,Q-1.5),(3,3.4,3),IR);z.block(sc,(X-1.7,38,Q-1.7),(3.4,1,3.4),BR);z.spike(sc,(X,40.2,Q),(0,0,4),4.2,1.6,IR);z.spike(sc,(X-1,39,Q),(0,0,78),5,1.9,IR)
    z.block(sc,(X-.9,38.9,Q-1.9),(1.8,1.6,.7),BO,mark={(0,1):'08060a',(1,1):'08060a'})
    p=(X+.8,39,Q);par=sc
    for i,(L,w) in enumerate(((3.6,5.4),(3.6,5.4),(3.4,5),(3.2,4.3),(3,3.5),(2.8,2.6),(2.4,1.6),(1.8,.8))):
        c=z.bone(par,p,(0,0,-76 if i==0 else -11.5));t,k,q=p
        z.block(c,(t-w*.45,k-.3,q-.45),(w*.62,L+.7,.9),IR,dark=1.1,fade=.3);z.block(c,(t+w*.15,k-.3,q-.3),(w*.3,L+.7,.6),IR,dark=-1,fade=.2);z.block(c,(t+w*.43,k-.3,q-.18),(.45,L+.6,.36),'ffffff f4f8fa',glow=(110,20,16))
        z.block(c,(t-w*.45-.35,k-.3,q-.6),(.6,L+.7,1.2),IR,dark=.3)
        if i in(1,2,3,4):z.block(c,(t-w*.12,k+.8,q-.62),(.6,L*.55,1.24),'e01c1c ff5030',glow=True)
        p=(t,k+L,q);par=c
    for i,(L,r) in enumerate(((9,-10),(7,8))):
        b=z.bone(sc,(X-1,36.6,Q),(6,0,-r),'rib%d'%i);z.block(b,(X-1.5-i,36.6-L,Q+.9),(1.5,L,.4),RD,fade=2.4)
    # ---- 레벨 3: 쇠 가시관과 해골 견장
    b=z.bone('head',(0,32,0),(0,0,0),'m3a');z.block(b,(-5.5,32.6,-6.6),(11,1.3,1.4),IR);z.block(b,(-5.7,32.6,-5.4),(1.3,1.3,10.4),IR);z.block(b,(4.4,32.6,-5.4),(1.3,1.3,10.4),IR)
    for x,L,a in((-4.8,5.4,16),(-2.4,4.2,7),(0,7.6,0),(2.4,4.2,-7),(4.8,5.4,-16)):z.spike(b,(x,33.6,-5.9),(-8,0,a),L,1.5,IR)
    z.block(b,(-.8,32.5,-7.1),(1.6,1.6,.8),'c01818 ff4030 ffb090',glow=True)
    for s,nm in((1,'m3b'),(-1,'m3c')):
        b=z.bone('body',(s*7,24,0),(0,-s*28,-s*12),nm);x=s*7.4;z.block(b,(x-2.4,23.6,-3),(4.8,3.6,4.8),BO);z.block(b,(x-1.8,22.2,-3.2),(3.6,1.6,3),BO,dark=.4)
        for e in(-1,1):z.block(b,(x+e*1.15-.7,24.6,-3.25),(1.4,1.3,.5),DK,fade=0);z.block(b,(x+e*1.15-.3,24.9,-3.4),(.6,.6,.4),'e02a10 ff8a40',glow=True)
        for i in range(4):z.block(b,(x-1.5+i*.8,21.8,-3.4),(.6,.9,.6),'e2d8bc fffaea')
        z.spike(b,(x+s*1.4,26.6,-.6),(0,0,-s*34),6,1.7,IR);z.spike(b,(x+s*.2,27,.6),(14,0,-s*10),4.4,1.4,IR)
    # ---- 레벨 5: 등에서 솟은 갈비뼈 날개
    for s in(1,-1):
        for i,(L,a) in enumerate(((27,50),(25,74),(21,98))):
            b=z.bone('body',(s*2.4,21.6-i*2.6,3),(22,0,-s*(a-34)),'m5%s%d'%('r' if s>0 else 'l',i));par=b;p=(s*2.4,21.6-i*2.6,3)
            for j in range(4):
                c=par if j==0 else z.bone(par,p,(0,0,-s*17));w=2.6-.45*j;l=L*(.3-.035*j);z.block(c,(p[0]-w/2,p[1]-.2,p[2]-w/2),(w,l+.4,w),BO,dark=-.2*j)
                if j<3:z.block(c,(p[0]+(0 if s>0 else -3.6),p[1],p[2]+.1),(3.6,l*.95,.5),RD,dark=.8,fade=2)
                p=(p[0],p[1]+l,p[2]);par=c
            z.spike(par,p,(0,0,-s*10),2.4,.8,BO,n=2)
    return z
