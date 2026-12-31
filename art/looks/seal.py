"""봉인의 몸. f0~f3은 레벨에 따라 서는 부적 깃발."""
import math
def seal(A,BASE,FACES,rect,wrapbox,H):
    SK='16282c 28444a 416068 5f828a 86a6a8 b0c8c4 d6e2d8';NV='070b18 0e1630 172548 223664 324c86 4c6ca8';GO='4a2c08 7e5414 b4842a dcb044 f8d878 fff0b4';CN='14171e 282e3a 424b5a 626e80 8894a6 b4bece dce4ee';BK='07070c 101018 1b1b28 2a2a3c 3e3e54';RD='4c0810 7e1018 b01c22 dc3830 ff6c50';DK='050508 09090f'
    z=A('seal',SK,NV,NV,71,sleeve=20,cuff=20,hem=-3)
    for g in('right_leg','left_leg'):z.cubes=[c for c in z.cubes if c['name']!=g]
    B=lambda o,q,p=SK,**k:z.block('head',o,q,p,**k)
    # 얼굴: 눈썹뼈, 꺼진 눈, 광대, 송곳니
    for f,y in(('front',0),('right',0),('left',0),('back',0)):z.pat('head',f,0,0,['kkkkkkkk']*2,dict(k='101018'))
    z.pat('head','front',0,3,['.kkkkkk.','kkkkkkkk','.kk..kk.'],dict(k='0a1418'))
    B((-3.9,28.6,-4.7),(7.8,1.4,1.4),dark=.3);B((-.7,25.9,-5),(1.4,2.8,1.2));
    for s in(1,-1):
        b=z.bone('head',(s*2.4,28.6,-4.8),(0,0,s*-12));z.block(b,(s*2.5-1.5,28,-5.3),(3,.8,1),SK,dark=-.6)
        B((s*2.5-.75,26.9,-4.5),(1.5,1.1,.7),'d8a010 ffd840 fff4b0',glow=True);B((s*2.9-1.1,25.2,-4.8),(2.2,1.3,1.2),dark=-.3);B((s*3.7-.4,24.2,-4.2),(.8,3,3),dark=.7)
        z.spike('head',(s*1.7,25,-4.9),(180,0,0),2.6,.8,'e8dcb8 fff8e0 ffffff',n=2)
    B((-2.4,24.2,-4.5),(4.8,1.1,.8),DK,fade=0);B((-2.7,23,-4.6),(5.4,1.4,2.4),dark=.2)
    # 모자: 위로 말린 챙, 붉은 술, 금 장식
    B((-5,30.6,-5),(10,1.3,10),BK)
    for rot,o,q in(((-24,0,0),(-5.9,31,-5.6),(11.8,3,.9)),((24,0,0),(-5.9,31,4.7),(11.8,3,.9)),((0,0,-24),(4.7,31,-5.6),(.9,3,11.2)),((0,0,24),(-5.6,31,-5.6),(.9,3,11.2))):
        b=z.bone('head',(o[0]+q[0]/2,31,o[2]+q[2]/2),rot);z.block(b,o,q,BK,dark=-.3);z.block(b,(o[0]-.1,33.8,o[2]-.1),(q[0]+.2,.7,q[2]+.2),GO)
    B((-4,31.6,-4),(8,2,8),RD);B((-3.2,33.4,-3.2),(6.4,1.6,6.4),RD);B((-2.1,34.8,-2.1),(4.2,1.4,4.2),RD);B((-1.4,36,-1.4),(2.8,.9,2.8),GO);B((-.9,36.8,-.9),(1.8,1.8,1.8),'d02818 ff5030 ffb080',glow=True);z.spike('head',(0,38.4,0),(0,0,0),2.4,.9,GO,n=2)
    for i in range(14):
        a=i*math.tau/14;x,k=3.9*math.cos(a),3.9*math.sin(a);b=z.bone('head',(x,34,k),(-16*math.sin(a),0,-16*math.cos(a)));z.block(b,(x-.45,31.4+(i%3)*.4,k-.45),(.9,2.4,.9),RD,dark=-.5*(i%2))
    for s in(1,-1):
        b=z.bone('head',(s*5.4,31,-2.6),(0,0,0),'tas%d'%(s>0));x=s*5.6
        z.block(b,(x-.3,28.6,-2.9),(.6,2.4,.6),GO);z.block(b,(x-.8,26.8,-3.4),(1.6,1.7,1.6),'0c5a50 189080 50d0b0');z.block(b,(x-.6,26,-3.2),(1.2,.8,1.2),GO);z.block(b,(x-.7,20.6,-3.3),(1.4,5.4,1.4),RD,fade=2.2)
    def tag(g,p,rot,w=3.4,h=7.4,name=None,seed=0):
        """촘촘한 그림의 부적. 1칸을 3점으로 나눈다."""
        b=z.bone(g,p,rot,name);x,y,k=p;W,h2=round(w*3),round(h*3);D=1
        if z.at[0]+2*(W+D)>128:z.at=[0,z.at[1]+z.at[2],0]
        u,v=z.at[0],z.at[1];z.at[0]+=2*(W+D);z.at[2]=max(z.at[2],h2+D);assert v+h2+D<=z.im.height
        P=H('c08a20 dcae38 f0cc58 fae290');I=H('c01a14')[0]
        for f in FACES:
            X,Y,fw,fh=rect((u,v),(W,h2,D),f)
            for j in range(fh):
                for i in range(fw):
                    c=P[max(0,min(3,2+(1 if (i*7+j*3+seed)%11==0 else 0)-(1 if j>fh-4 or i in(0,fw-1) else 0)))]
                    if f in('front','back') and fw>5:
                        m=fw//2;d=i-m;t=j-7;ink=(i in(1,fw-2) and 1<=j<=fh-2) or j in(1,fh-2) and 1<=i<=fw-2
                        if 3<=j<=5:ink|=abs(d)<=2 and (j!=4 or abs(d)!=1)                    # 위의 도장
                        if 0<=t<fh-11:
                            ink|=d==0 and t%6!=3
                            wv=round(math.sin((t+seed*2)*.95)*(fw/2-2.6));ink|=d==wv or (t%6==1 and abs(d)<=abs(wv))
                            ink|=t%6==4 and abs(d)<=fw//2-3 and d!=0
                        if ink:c=I
                    z.set(X+i,Y+j,c)
        z.cubes.append(dict(name='t%d'%len(z.cubes),group=b,org=[x-w/2,y-h,k-.12],size=[w,h,.24],infl=0,uv=[u,v],px=[W,h2,D]));return b
    tag('head',(0,31,-6.3),(6,0,0),3,8.2,'tag0',1)
    # 옷: 금테 두른 남색 관복
    z.block('body',(-4.4,12,-2.5),(8.8,12,5),NV);z.block('body',(-3.2,22.8,-3.1),(6.4,1.7,6.2),GO,dark=.3)
    for s in(1,-1):
        b=z.bone('body',(s*3,24,0),(0,0,-s*12));z.block(b,(s*4.8-3.2,22,-3.4),(6.4,2.4,6.8),NV,dark=-.8);z.block(b,(s*5-3.3,21.3,-3.6),(6.6,.9,7.2),GO)
    for k,(rx,rz,L0,c,tr) in enumerate(((4.3,2.7,11.6,RD,None),(4.8,3.1,10.8,NV,GO))):
        for i in range(10):
            a=(i+.5*k)*math.tau/10+.15;x,q=rx*math.cos(a),rz*math.sin(a);b=z.bone('body',(x,13,q),(-15*math.sin(a),0,-15*math.cos(a)),('in%d' if not k else 'hem%d')%i);fx=abs(math.cos(a))>.75;w=3.4;sx,sz=((.9,w) if fx else (w,.9))
            z.block(b,(x-sx/2,13-L0,q-sz/2),(sx,L0,sz),c,fade=2)
            if tr:z.block(b,(x-sx/2-.1,13-L0,q-sz/2-.1),(sx+.2,.9,sz+.2),tr);z.block(b,(x-sx/2-.05,13-L0+1.8,q-sz/2-.05),(sx+.1,.5,sz+.1),tr,dark=.8)
    z.block('body',(-3.6,1,-2.2),(7.2,11.4,4.4),NV,dark=1);z.block('body',(-4.8,11.6,-3.1),(9.6,1.7,6.2),CN);z.block('body',(-5,12.1,-3.2),(10,.6,6.4),GO)
    # 고리가 보이는 사슬
    def chain(g,pts,s=1):
        for i,(a,b) in enumerate(zip(pts,pts[1:])):
            d=[b[j]-a[j] for j in range(3)];L=math.sqrt(sum(v*v for v in d))or .1;e=[v/L for v in d];n=z.bone(g,a,(math.degrees(math.asin(max(-1,min(1,e[2])))),0,math.degrees(math.atan2(-e[0],e[1]))));l=L*1.3;y=a[1]-L*.15;t=.5*s;o=.62*s
            for m in(1,-1):
                if i%2:z.block(n,(a[0]+m*o-t/2,y,a[2]-t/2),(t,l,t),CN,dark=-.2)
                else:z.block(n,(a[0]-t/2,y,a[2]+m*o-t/2),(t,l,t),CN,dark=-.2)
            for yy in(y,y+l-t):
                q=(o*2+t,t,t) if i%2 else (t,t,o*2+t);z.block(n,(a[0]-q[0]/2,yy,a[2]-q[2]/2),q,CN,dark=-.8)
    def line(p,q,n,bow=0):return [tuple(p[j]+(q[j]-p[j])*i/n+(-bow*math.sin(math.pi*i/n) if j==2 else 0) for j in range(3)) for i in range(n+1)]
    for s in(1,-1):
        chain('body',line((s*5,23.4,-3.7),(s*2.4,19.4,-4.4),3),1.2);chain('body',line((s*5.1,12.6,-3.4),(s*2.6,15.4,-4.4),2),1.2);chain('body',line((s*4.6,23,3.4),(-s*4.6,13,3.4),8,-.5),1.2)
    # 가슴의 큰 자물쇠
    b=z.bone('body',(0,20,-4),(0,0,0),'lock')
    for s in(1,-1):z.block(b,(s*2-.65,19.4,-5.8),(1.3,2.8,1.3),CN,dark=-.4)
    z.block(b,(-2.65,21.6,-5.8),(5.3,1.3,1.3),CN,dark=-.8)
    z.block(b,(-3.7,13.6,-6.4),(7.4,6.2,2.6),GO);z.block(b,(-4,19,-6.7),(8,1,3.1),GO,dark=-1);z.block(b,(-4,13.2,-6.7),(8,1,3.1),GO,dark=.6);z.block(b,(-2.5,14.6,-6.8),(5,4,.7),'2a1806 40260a 5a3810')
    for s in(1,-1):
        for y in(14.6,17.8):z.block(b,(s*3.1-.4,y,-6.8),(.8,.8,.6),CN,dark=-1)
    z.block(b,(-.95,16.5,-7),(1.9,1.7,.5),'e03010 ff7028 ffd070',glow=True);z.block(b,(-.45,14.9,-7),(.9,1.8,.5),'e03010 ff7028 ffd070',glow=True)
    # 팔: 앞으로 뻗으면 넓은 소매가 아래로 늘어진다
    for s,g in((1,'right_arm'),(-1,'left_arm')):
        x=s*6;z.block(g,(x-2.4,15,-2.4),(4.8,9,4.8),NV);z.block(g,(x-2.8,12.9,-2.8),(5.6,3.4,6.4),NV,dark=-.3)
        for i,(y,h,d) in enumerate(((12.9,3.2,3.4),(12.9,2.4,6),(12.9,1.6,8.4))):z.block(g,(x-2.7+i*.1,y,3.4+(0 if i==0 else [0,3,5.6][i])),(5.4-i*.2,h+2.6-i*1.2,2.9),NV,dark=.3*i)
        z.block(g,(x-3,12.2,-3),(6,.9,6.6),GO);z.block(g,(x-2.9,12.2,3.4),(5.8,.9,8.6),GO);z.block(g,(x-2.3,12,-2.2),(4.6,.5,12.6),RD,dark=.8)
        z.block(g,(x-1.7,10,-1.6),(3.4,2.4,3),SK);z.block(g,(x-2.2,11,-2.1),(4.4,1.3,4),CN,dark=-.4)
        for i in range(4):z.spike(g,(x-1.35+i*.9,10.4,-1),(184,0,(i-1.5)*4),4.8,.85,'5f828a 86a6a8 b0c8c4 e8e4c8 fff8e0',taper=.3)
        q=z.bone(g,(x,11.6,1.8),(-84,0,0),'hang%d'%(s>0));chain(q,[(x,11.6-i*1.45,1.8) for i in range(7)],1.1);z.block(q,(x-1.3,.8,.5),(2.6,2.6,2.6),CN)
    for i,(p,rt) in enumerate((((3.6,12,-4.1),(10,0,-7)),((-3.6,12,-4.1),(10,0,7)))):tag('body',p,rt,2.8,7.2,'tag%d'%(i+1),i+2)
    for i,(p,rt) in enumerate((((2.6,20,4),(-6,180,4)),((-2.6,17,4),(-6,180,-5)))):tag('body',p,rt,3,7,'tag%d'%(i+3),i+4)
    # 등에 꽂은 부적 깃발
    for i,(s,a,L) in enumerate(((1,30,21),(-1,30,21),(1,58,18),(-1,58,18))):
        p=(s*2,20,3.6);b=z.bone('body',p,(12,0,-s*a),'f%d'%i);z.block(b,(p[0]-.45,20,3.2),(.9,L,.9),'3a1c10 5e3018 864a24');z.spike(b,(p[0],20+L,3.6),(0,0,0),2.6,1.4,GO,n=2);z.block(b,(p[0]-.8,19+L,2.9),(1.6,1,1.5),GO)
        z.block(b,(p[0]-(0 if s>0 else 5.4),18.4+L,3.2),(5.4,.6,.6),GO,dark=.4);t=tag(b,(p[0]+s*2.9,18.4+L,3.5),(0,0,0),4.6,10.6,'fl%d'%i,i+7);z.block(t,(p[0]+s*2.9-2.4,7.3+L,3.1),(4.8,.7,.8),RD)
    return z
