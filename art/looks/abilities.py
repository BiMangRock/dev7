"""능력이 드러나는 몸 여덟. skins.py가 불러 쓴다."""
import math
def build(Z,H,BASE,FACES,rect,BONE):
    def vn(x,y,s):
        h=lambda a,b:(math.sin(a*127.1+b*311.7+s*74.7)*43758.5453)%1
        i,j=math.floor(x),math.floor(y);u,v=x-i,y-j;u,v=u*u*(3-2*u),v*v*(3-2*v)
        return (h(i,j)*(1-u)+h(i+1,j)*u)*(1-v)+(h(i,j+1)*(1-u)+h(i+1,j+1)*u)*v
    def pick(p,k): return p[max(0,min(len(p)-1,int(math.floor(k))))]
    LIT=dict(up=1.1,front=.35,right=-.35,left=-.35,back=0,down=-1.8)
    class A(Z):
        def __init__(s,n,skin,shirt,pants,seed=11,sleeve=4,hem=1,cuff=9):
            super().__init__('a_'+n,skin,shirt,pants,seed);s.cubes=[];s.groups=[];s.sd=seed
            for p,(o,z,uv) in BASE.items():
                s.cubes.append(dict(name=p,group=p,org=list(o),size=list(z),infl=0,uv=list(uv)))
                for i,f in enumerate(FACES):
                    X,Y,w,h=rect(uv,z,f)
                    for y in range(h):
                        for x in range(w):
                            n=vn(x*.5+i*9,y*.42,seed+len(p))*2.2-1.1+vn(x*1.3+i*5,y*1.3,seed)*.9-.45
                            side=f not in('up','down');e=-.7 if side and x in(0,w-1) else 0;g=.9-1.9*y/max(1,h-1) if side else 0
                            t=s.skin;jag=round(vn(x*.9+i*7,3,seed)*2.4)
                            if p=='body':
                                t=s.shirt
                                if side and y>=h-hem-jag+1:t=s.skin;g-=1.2
                                elif side and x in(2,5) and y>3:e-=.55       # 옷 주름
                                if f=='front' and y==0 and 2<=x<=5:t=s.skin;g-=1.4
                            if 'arm' in p and (f=='up' or side and y<sleeve+jag-1):
                                t=s.shirt
                                if side and y==sleeve+jag-2:e-=1
                            elif 'arm' in p and side and y<sleeve+jag:e-=1.3   # 소매 그늘
                            if 'leg' in p:
                                t=s.pants
                                if f=='down' or side and y>cuff+jag-1:t=s.skin
                                elif side and y in(5,6):e+=.5
                            s.set(X+x,Y+y,pick(t,len(t)/2+LIT[f]+n+g+e))
            for x in range(8):s.sh('head','front',x,3,-1)
        def set(s,x,y,c,glow=None):
            s.im.putpixel((x,y),c+(255,))
            if glow:s.gl.putpixel((x,y),(glow if isinstance(glow,tuple) else c)+(255,))
        def sh(s,p,f,x,y,k):
            X,Y,w,h=rect(BASE[p][2],BASE[p][1],f);c=s.im.getpixel((X+x,Y+y))[:3];m=1+.22*k
            s.im.putpixel((X+x,Y+y),tuple(max(0,min(255,int(v*m))) for v in c)+(255,))
        def face(s,rows,pal,glow=''):s.pat('head','front',0,0,rows,{k:v for k,v in pal.items()},glow)
        def veins(s,p,f,pts,core,mid,edge):
            """어두운 테두리 안에 밝은 심이 흐르는 핏줄"""
            pts=set(pts)
            for x,y in list(pts):
                for d in(1,-1):
                    if (x+d,y+1) in pts and (x+d,y) not in pts and (x,y+1) not in pts:pts.add((x,y+1))
            for x,y in pts:
                for dx,dy in((1,0),(-1,0),(0,1),(0,-1)):
                    if (x+dx,y+dy) not in pts:s.px(p,f,x+dx,y+dy,edge)
            X,Y,w,h=rect(BASE[p][2],BASE[p][1],f)
            for x,y in pts:
                if 0<=x<w and 0<=y<h:
                    n=sum((x+a,y+b) in pts for a,b in((1,0),(-1,0),(0,1),(0,-1)));c=H(core if n>=3 else mid)[0];s.set(X+x,Y+y,c,tuple(int(v*.38) for v in c))
        def block(s,g,o,z,pal,glow=False,infl=0,dark=0,mark=None,fade=1.6):
            pal=H(pal) if isinstance(pal,str) else pal;w,h,d=[max(1,math.ceil(v-.01)) for v in z];W,HH=2*(w+d),h+d
            if s.at[0]+W>128:s.at=[0,s.at[1]+s.at[2],0]
            u,v=s.at[0],s.at[1];s.at[0]+=W;s.at[2]=max(s.at[2],HH);assert v+HH<=s.im.height,(s.name,v+HH);sd=len(s.cubes)
            for i,f in enumerate(FACES):
                X,Y,fw,fh=rect((u,v),(w,h,d),f)
                for y in range(fh):
                    for x in range(fw):
                        k=len(pal)/2+LIT[f]*.9-dark+(vn(x*.7+i*3,y*.7,sd)-.5)*1.7+((.5-(y+.5)/fh)*fade if f not in('up','down') else 0)
                        c=pick(pal,k)
                        if mark and f=='front' and (x,y) in mark:c=H(mark[(x,y)])[0]
                        s.set(X+x,Y+y,c,glow)
            s.cubes.append(dict(name='x%d'%sd,group=g,org=[round(q,3) for q in o],size=[round(q,3) for q in z],infl=infl,uv=[u,v]));return s
        def bone(s,parent,piv,rot=(0,0,0),name=None):
            n=name or 'r%d'%len(s.groups);s.groups.append(dict(name=n,parent=parent,pivot=list(piv),rot=list(rot)));return n
        def spike(s,parent,p,rot,L,w,pal,n=3,tip=None,taper=.36):
            g=s.bone(parent,p,rot);y=0
            for i in range(n):
                q=w*(1-taper*i*(3/n));l=L*[.42,.33,.25][i] if n==3 else L/n
                s.block(g,(p[0]-q/2,p[1]+y,p[2]-q/2),(q,l,q),tip if tip and i==n-1 else pal,glow=bool(tip) and i==n-1,dark=-.5*i);y+=l
            return g
        def rope(s,parent,pts,w,pal):
            for a,b in zip(pts,pts[1:]):
                d=[b[i]-a[i] for i in range(3)];L=math.sqrt(sum(v*v for v in d));e=[v/L for v in d]
                g=s.bone(parent,a,(math.degrees(math.asin(e[2])),0,math.degrees(math.atan2(-e[0],e[1]))));s.block(g,(a[0]-w/2,a[1]-.15,a[2]-w/2),(w,L+.3,w),pal)
        def done(s):
            d=super().done();d['th']=s.im.height;d['groups']+=s.groups;return d
    def wrapbox(cx,cz,hx,hz,y0,y1,turns,n,off=0):
        out=[]
        for i in range(n+1):
            a=off+i/n*turns*math.tau;c,q=math.cos(a),math.sin(a);k=1/max(abs(c),abs(q))**.75;out.append((cx+c*hx*k*.92,y0+(y1-y0)*i/n,cz+q*hz*k*.92))
        return out
    out=[]
    # ============ 맹독: 부푼 독샘과 목에서 팔로 뻗는 핏줄
    z=A('venom','16241c 20352a 2c4a37 3a6044 4b7650 618c5b 7ba268','101c22 172830 20363f 2b464f 38575f 4a6a70','14141c 1c1d28 262836 323546 404457',3)
    C,MI,E='c8ff70','5cc824','143c16'
    z.face(['........','..n..n..','.nn..nn.','nddnnddn','deeddeed','.dd..dd.','.kkkkkk.','..kttk..'],dict(n='20352a',d='101a14',e='d8ff5a',k='0a0f0c',t='8dff2e'),'et')
    z.veins('head','front',[(0,2),(1,1),(1,0),(7,1),(6,0),(0,5),(0,6)],C,MI,E)
    for f in('right','left'):z.veins('head',f,[(1,7),(1,6),(2,5),(2,4),(3,3),(4,3),(5,2),(3,5),(4,6)],C,MI,E)
    z.veins('body','front',[(3,1),(4,1),(3,2),(4,3),(2,3),(1,4),(5,4),(6,5),(3,4),(3,5),(2,6),(4,7),(0,3),(7,4)],C,MI,E)
    for a in('right_arm','left_arm'):
        for i,f in enumerate(('front','right','back','left')):z.veins(a,f,[((1+i)%4,3),((1+i)%4,4),((2+i)%4,5),((2+i)%4,6),((1+i)%4,7),((1+i)%4,8),((2+i)%4,9),((i)%4,8)],C,MI,E)
        x=4 if a[0]=='r' else -8
        for i in range(3):z.spike(a,(x+.8+i*1.2,10.4,-1.4),(200,0,0),3,.9,'1c2a20 2c4030 48604a 7a9468')
    J='16241c 20352a 2c4a37 3a6044 4b7650';z.block('head',(-3.2,22.6,-4.9),(6.4,1.6,4),J)
    for x in(-2.6,1.6):z.spike('head',(x+.5,25.2,-4.6),(176,0,0),4.4,1.1,'b8b894 d8d8b4 f0f0d6 ffffee',tip=None)
    SAC='3a7a18 58a820 7ed02c a8f04a d8ff8a'
    for i,(g,p,q) in enumerate([('head',(4.2,25,.4),3.2),('head',(-4.2,25,.4),3.2),('body',(2.4,21,3),4),('body',(-2.2,18,3),4.6),('body',(1.8,14.6,2.8),3)]):
        b=z.bone(g,p,(0,0,0),'sac%d'%i);z.block(b,(p[0]-q/2,p[1]-q/2,p[2]-q/2),(q,q,q),SAC,glow=True);z.block(b,(p[0]-q*.32,p[1]-q*.62,p[2]-q*.32),(q*.64,q*1.24,q*.64),SAC,glow=True);z.block(b,(p[0]-q*.62,p[1]-q*.32,p[2]-q*.32),(q*1.24,q*.64,q*.64),SAC,glow=True)
    for x,y in((-1.4,31.6),(1.2,31.2),(0,32)):z.spike('head',(x,y,1.5+abs(x)),(38,0,-x*14),4.4,1.5,'16241c 20352a 2c4a37 4b7650 7ba268')
    out.append(z)
    # ============ 화염: 굳은 껍질 사이로 비치는 용암
    LA='8a1804 c83408 f4600c ff8c1c ffb63a ffdc70 fff2b0';CR='0e0a0b 181213 241b1b 32262400'.replace('32262400','322624')+' 45352f 5a463c'
    z=A('blazing',LA,LA,LA,5)
    for p in BASE:
        for f in FACES:
            X,Y,w,h=rect(BASE[p][2],BASE[p][1],f)
            for y in range(h):
                for x in range(w):
                    k=vn(x*.55+len(f)*3,y*.45,len(p))*3.4+vn(x*1.4,y*1.4,9)*1.6+.7;c=pick(H(LA),k);z.set(X+x,Y+y,c,tuple(int(v*.55) for v in c))
    def plates(g,o,sz,rows,front,t=.7,infl=0):
        """rows의 글자가 같은 칸끼리 한 장의 껍질이 된다"""
        seen={}
        for j,r in enumerate(rows):
            for i,ch in enumerate(r):
                if ch!='.':seen.setdefault(ch,[]).append((i,j))
        for ch,c in seen.items():
            x0,x1=min(a for a,_ in c),max(a for a,_ in c)+1;y0,y1=min(b for _,b in c),max(b for _,b in c)+1;L,T=x1-x0,y1-y0;gap=.34;top=o[1]+sz[1]
            th=t+(ord(ch)%3)*.22
            if front in('front','back'):
                zz=o[2]-th+.15 if front=='front' else o[2]+sz[2]-.15;xx=(o[0]+sz[0]-x1) if front=='front' else o[0]+x0
                z.block(g,(xx+gap/2,top-y1+gap/2,zz),(L-gap,T-gap,th),CR)
            else:
                xx=o[0]+sz[0]-.15 if front=='right' else o[0]-th+.15;zz=(o[2]+sz[2]-x1) if front=='right' else o[2]+x0
                z.block(g,(xx,top-y1+gap/2,zz+gap/2),(th,T-gap,L-gap),CR)
    hd=((-4,24,-4),(8,8,8));bd=((-4,12,-2),(8,12,4))
    plates('head',*hd,['aaabbbcc','aaabbbcc','aaabbbcc','dddeefff','........','ghhhhhhi','g......i','........'],'front')
    for f in('right','left'):plates('head',*hd,['aaaabbbb','aaaabbbb','aaaabbbb','ccccbbbb','ccccdddd','ccccdddd','eeeedddd','eeeedddd'],f)
    plates('head',*hd,['aaaabbbb','aaaabbbb','aaaabbbb','ccccbbbb','ccccdddd','ccccdddd','eeeedddd','eeeedddd'],'back')
    z.block('head',(-3.4,22.3,-4.8),(6.8,1.8,4.4),CR)
    for x in(-2.8,-1,1,2.4):z.spike('head',(x,24,-4.4),(0,0,0),1.3,.8,CR,n=1)
    plates('body',*bd,['aaaabbbb','aaaabbbb','aaa..bbb','cc....dd','cc....dd','cce..fdd','eee..fff','eeegggff','hhhgggii','hhhgggii','hhhjjjii','hhhjjjii'],'front')
    plates('body',*bd,['aaabbbbb','aaabbbbb','aaabbbbb','aaaccccc','dddccccc','dddccccc','dddeeeff','dddeeeff','ggggeeff','ggggeeff','gggghhhh','gggghhhh'],'back')
    for a in('right_arm','left_arm','right_leg','left_leg'):
        o,sz=BASE[a][0],BASE[a][1]
        for i,f in enumerate(('front','right','back','left')):
            plates(a,o,sz,[['aaab','aaab','aaab','ccbb','ccbb','ccdd','eedd','eedd','eeff','eeff','eeff','gggg'],['aabb','aabb','ccbb','ccbb','ccdd','ccdd','eedd','eeff','eeff','eeff','gggg','gggg']][(i+len(a))%2],f,t=.5)
    for g,x,s_ in(('right_arm',6,-1),('left_arm',-6,1)):
        z.spike(g,(x,24,0),(0,0,s_*28),5,2.4,CR,tip='ff8c1c ffb63a ffdc70');z.spike(g,(x+(-s_)*1.4,23,1),(20,0,s_*62),3.6,1.8,CR)
    for x,r in((3,-24),(-3,24)):z.spike('head',(x,31.6,-1.4),(-8,0,r),5.4,2,CR,tip='ff8c1c ffb63a ffdc70')
    z.pat('head','front',1,4,['wy..yw'],dict(w='fffbe0',y='ffd040'),'wy');out.append(z)
    # ============ 서리: 눈이 쌓이고 수정이 돋은 몸
    z=A('frost','23405c 32587a 457496 5e92b0 7eb0c8 a4cede cae8f0','1a3252 24456a 305a82 3f7199 548bb0 70a6c6','182848 21365c 2c4872 3a5c88 4c739e',7)
    z.face(['wwwwwwww','w.ww.www','..w...w.','nnn..nnn','neen neen'.replace(' ','')[:8],'.nn..nn.','..kkkk..','.kwkwkw.'],dict(w='e6f7fc',n='1c3450',e='dffcff',k='14283e'),'e')
    z.pat('head','front',1,4,['ee..ee'],dict(e='e8ffff'),'e')
    W_='a8cfe0 c8e6f0 e4f6fb ffffff';IC='4aa0d0 74c4e6 a4e2f6 d2f6ff ffffff'
    z.block('head',(-4.3,31.6,-4.3),(8.6,1.3,8.6),W_);z.block('head',(-3,32.7,-2.6),(5,1,5.4),W_)
    for g,x in(('right_arm',3.7),('left_arm',-8.3)):z.block(g,(x,23.6,-2.3),(4.6,1.2,4.6),W_)
    for p,r,L,w in[((-.2,32,0),(4,0,4),9,2.6),((2.4,32,-1),(-6,0,-20),7,2.2),((-2.6,32,-.6),(-4,0,22),6.4,2.1),((1.4,32,2.6),(30,0,-12),6,1.9),((-1.8,32,2.8),(34,0,16),5,1.8),((.6,32,-3),(-24,0,-4),3.8,1.4)]:z.spike('head',p,r,L,w,IC,tip='d2f6ff ffffff')
    for i,h in enumerate((2.4,3.8,5,3.4,2)):z.spike('head',(2.6-i*1.3,24.2,-3.9),(180,0,0),h,1.2,IC)
    for p,r,L,w in[((-5.6,24,0),(0,0,30),7,2.4),((-7,23.4,1),(10,0,62),5.4,2),((-6,24,-1.4),(-28,0,20),4,1.5)]:z.spike('left_arm',p,r,L,w,IC,tip='d2f6ff ffffff')
    for p,r,L,w in[((1.6,20.5,1.6),(58,0,-14),7.6,2.6),((-1.8,18.6,1.6),(66,0,14),7,2.4),((.4,15,1.6),(74,0,-4),5.6,2)]:z.spike('body',p,r,L,w,IC,tip='d2f6ff ffffff')
    z.block('right_arm',(3.4,11,-2.6),(5.2,6,5.2),IC);z.block('right_arm',(4,16.6,-2.3),(4,1.6,4.6),IC)
    for i,(dx,L) in enumerate(((.3,7),(1.9,9),(3.5,6.6))):z.spike('right_arm',(4.1+dx,11.6,-1.2+(i%2)*1.6),(180,0,(i-1)*7),L,1.8,IC,tip='d2f6ff ffffff')
    for x,y,w,h in((-4.3,12,3,1.4),(1,12.2,2.4,1.2)):z.block('body',(x,y,-2.7),(w,h,1),W_)
    for g,x in(('right_leg',-.3),('left_leg',-4.3)):z.block(g,(x,0,-2.5),(4.6,2.2,5),IC);z.spike(g,(x+2,1.6,-2.2),(-34,0,0),3.2,1.5,IC)
    z.veins('body','front',[(3,3),(4,4),(3,5),(2,6),(5,5),(6,6),(4,7),(1,7)],'f4ffff','9ae8ff','305a82');out.append(z)
    # ============ 가시: 살을 뚫고 나온 검은 가시, 고슴도치처럼 뒤로 눕는다
    z=A('thorns','141f16 1f2e20 2d422c 3d583a 50704a 678a5c 82a474','17130f 241d17 332a20 43372a 544635','120f0d 1d1814 2a231d 382f27 473c32',13,hem=3,sleeve=3)
    z.face(['.d...d..','dd.d.dd.','.dd.dd.d','nnnddnnn','needdeen','dnn..nnd','.kkkkkk.','kwkwwkwk'],dict(d='1a2618',n='0c120c',e='c8ff3c',k='0a0806',w='b8b090'),'e')
    z.pat('head','front',1,4,['ee..ee'],dict(e='c8ff3c'),'e')
    N='0e0a0c 191215 261c1f 352830 463640';TH='120c10 20161c 33232b 4a3440 66495a';TP='8e2438 c43a4c ec7c7c';GR='16260f 22400f 356018 4c8024'
    z.rope('body',wrapbox(0,0,4.7,2.8,12.6,22.6,2.3,22,.6),1.3,N);z.rope('body',wrapbox(0,0,4.8,2.9,13.4,21,-1.5,14,2.2),.9,N)
    # 머리: 이마에서 뒤로 눕는 가시 세 줄, 옆머리, 턱
    for r_,(y,q,a,L) in enumerate(((31.6,-3,38,5),(32,-.6,54,7),(31.8,2,70,8.6),(29.6,3.8,88,8),(26.8,3.8,100,6))):
        for k in((-2.6,0,2.6) if r_%2==0 else (-3.4,-1.2,1.2,3.4)):z.spike('head',(k,y-abs(k)*.12,q),(a,0,-k*7),L*(1-abs(k)*.06),1.7,TH,tip=None);
    for s_ in(1,-1):
        for y,q,L in((29.6,0,3.6),(27,1.6,4.4),(24.8,-.6,3)):z.spike('head',(s_*3.8,y,q),(52,0,-s_*64),L,1.4,TH)
        z.spike('head',(s_*2.6,24.4,-3.4),(-150,0,s_*18),2.8,1.1,TH)
    z.rope('head',[(4.3,30.6,-3),(3,30,-4.4),(.6,30.9,-4.5),(-1.6,29.9,-4.4),(-4.3,28.6,-3.4),(-4.5,26.8,-.6)],1,N);z.rope('head',[(4.4,26,-1),(4.2,25.2,-3.6),(2.4,24.3,-4.6)],.9,N)
    # 등: 큰 가시가 부채처럼
    for y,L,w,a in((22.4,11,2.8,52),(19.4,11.6,2.8,70),(16.2,9.4,2.5,88),(13.4,6.6,2.1,104)):
        z.spike('body',(0,y,1.4),(a,0,0),L,w,TH)
        for s_ in(1,-1):z.spike('body',(s_*2.7,y-.8,1.4),(a+4,0,-s_*30),L*.78,w*.8,TH)
    for g,cx in(('right_arm',6),('left_arm',-6)):
        s_=1 if cx>0 else -1;z.rope(g,wrapbox(cx,0,2.6,2.6,12.6,22.4,2,17,1 if s_>0 else 2.6),1,N)
        for y,L in((23.4,7),(20.6,6),(17.8,5),(15,3.8)):z.spike(g,(cx+s_*1.4,y,1),(48,0,-s_*52),L,1.8,TH)
        for y,L in((21.8,4.6),(18.8,4),(16,3.2)):z.spike(g,(cx,y,1.6),(76,0,-s_*8),L,1.5,TH)
        for i in range(4):z.spike(g,(cx-1.5+i,12.2,-1.2),(190,0,(i-1.5)*5),4.6,.95,TH,tip=TP)
    # 가슴: 살이 벌어진 자리로 뚫고 나온 가시
    z.pat('body','front',2,3,['.rr.','rkkr','rkkr','.rr.'],dict(r='5a1420',k='1a0508'))
    for x,y,a,b in((.9,19.6,-74,-16),(-.9,18.4,-84,14),(.2,17.2,-104,-4)):z.spike('body',(x,y,-1.8),(a,0,b),4.6,1.4,TH,tip=TP)
    for g,cx in(('right_leg',2),('left_leg',-2)):
        s_=1 if cx>0 else -1;z.rope(g,wrapbox(cx,0,2.4,2.5,.8,9 if s_>0 else 6,1.6,12,cx),.95,N)
        for y,L in((8.4,4),(4.6,3.4)):z.spike(g,(cx+s_*1.5,y,.6),(44,0,-s_*60),L,1.4,TH)
    out.append(z)
    # ============ 저주: 두건 속 세 번째 눈
    z=A('cursed','1c1826 2a2438 3c344e 524868 6c6084 887ca0 a89cbc','140d20 1f1432 2d1d46 3d295c 503874 68508c','100b1a 1a1228 261a38 34254a 44325e',17,sleeve=7)
    z.face(['nnnnnnnn','nn.vv.nn','n.vVVv.n','nnnvvnnn','needdeen','nnnkknnn','.b.bb.b.','bkbkkbkb'],dict(n='17101f',v='c060ff',V='fbe8ff',e='d070ff',d='0c0614',k='0c0614',b='a89cbc'),'vVe')
    RO='120a1c 1c102c 2a183f 3a2354 4c306a 634484';TR='6a4a1a 9a7430 c8a24c ecd088'
    z.block('head',(-5,31.2,-5),(10,2,10.2),RO);z.block('head',(3.9,23.4,-5),(1.6,8.4,10.2),RO);z.block('head',(-5.5,23.4,-5),(1.6,8.4,10.2),RO);z.block('head',(-4.4,23.4,3.8),(8.8,8.4,1.6),RO)
    z.block('head',(-3.4,33,-3.6),(6.8,1.4,8.4),RO);z.spike('head',(0,31.4,4.6),(118,0,0),7,4.2,RO)
    z.block('head',(-5.1,30.6,-5.6),(10.2,1.1,1),TR)
    for x in(4.4,-5.4):z.block('head',(x,23.6,-5.6),(1,7.2,.9),TR)
    z.block('body',(-4.8,21.6,-2.9),(9.6,2.8,5.8),RO)
    for g,x in(('right_arm',3.6),('left_arm',-8.4)):
        z.block(g,(x,14.6,-2.5),(4.8,7,5),RO);z.block(g,(x-.3,13.6,-2.8),(5.4,1.3,5.6),TR)
        for i in range(3):z.spike(g,(x+1.1+i*1.3,12.4,-1.3),(184,0,0),4,.95,'2a2438 524868 887ca0 c8bcd8')
        z.veins(g,'front',[(1,9),(2,9),(1,10),(2,11)],'fbe8ff','c060ff','1c1826')
    for i,(x,r,L) in enumerate(((-3.2,-4,10),(-1,3,12),(1.2,-2,11),(3.2,5,9))):
        for q,n in((-2.7,'f'),(2.1,'b')):b=z.bone('body',(x,13,q),(0,0,r),'rag%s%d'%(n,i));z.block(b,(x-1.2,13-L,q),(2.4,L,.7),RO,fade=2.6)
    z.block('body',(-4.5,12.2,-2.9),(9,1.4,5.8),TR);z.block('body',(-1.1,11.6,-3.6),(2.2,2.4,1),'8020c0 c060ff f0c8ff',glow=True)
    z.veins('body','front',[(2,4),(3,3),(4,3),(5,4),(5,5),(4,6),(3,6),(2,5),(3,8),(4,8),(1,5),(6,5)],'fbe8ff','c060ff','140d20');out.append(z)
    # ============ 흡혈: 해진 망토와 피의 심장
    z=A('vampiric','4a4450 645c6a 827a86 a098a2 bcb4bc d6ced4 ece6ea','240a10 380e17 501420 6a1c2a 842836 a03c48','121016 1c1920 29252e 37323e 48424f',19,sleeve=9)
    z.face(['hhhhhhhh','hhhhhhhh','hh.hh.hh','.nnn.nnn','needdeen'.replace('d','.'),'.nn..nn.','.krrrrk.','..rrrr..'],dict(h='15121a',n='3a2a38',e='ff3040',k='2a0810',r='8c0e1e'),'e')
    for f in('right','left','back'):z.pat('head',f,0,0,['hhhhhhhh','hhhhhhhh','hhhhhhhh','hh.hhhhh' if f=='right' else 'hhhhh.hh' if f=='left' else 'hhhhhhhh']+(['hhhhhhhh','.hhhhhh.'] if f=='back' else []),dict(h='15121a'))
    HA='0a080c 15121a 221e28 332d3a 4a4252';CP='1a0508 2c090f 420e18 5c1522 78202e';IN='5a0a14 8a1220 b81c2e dc3a48'
    z.block('head',(-4.4,31.4,-3.6),(8.8,1.4,8),HA);z.block('head',(-1.2,30.6,-4.6),(2.4,2,1),HA)
    for x,r in((2.8,-12),(0,0),(-2.8,12)):z.spike('head',(x,31.8,2.6),(70,0,r),4.6,2.2,HA)
    for x,s_ in((4,-1),(-4,1)):z.spike('head',(x,27.4,.4),(24,0,s_*58),4.6,1.6,'827a86 a098a2 bcb4bc d6ced4')
    for x in(-1.7,1.7):z.spike('head',(x,25.2,-4.3),(180,0,0),3,1,'e8e2dc f6f2ee ffffff')
    for x,s_ in((3,1),(-3,-1)):
        b=z.bone('body',(x,22.6,1),(-14,s_*-16,s_*-14));z.block(b,(x-2.4,22.4,1.2),(4.8,8,1),CP);z.block(b,(x-2,22.6,.7),(4,7,.6),IN)
    for i,(x,L) in enumerate(((-4.2,18),(-1.5,21),(1.3,20),(4,17))):b=z.bone('body',(x,23.4,2.6),(8,0,-x*1.6),'cape%d'%i);z.block(b,(x-1.55,23.4-L,2.5),(3.1,L,.9),CP,fade=2.4);z.block(b,(x-1.3,23.9-L,2.1),(2.6,L-1,.5),IN,fade=2.6);z.block(b,(x-.9,22-L,2.6),(1.6,1.8,.7),CP,dark=1)
    z.block('body',(-4.7,22.8,-2.7),(9.4,1.4,6),CP)
    b=z.bone('body',(0,20.6,-3),(0,0,45),'heart');z.block(b,(-1.5,19.1,-3.6),(3,3,1.4),'b01024 ff2a40 ff7a80',glow=True);z.block('body',(-2.4,21.8,-3),(4.8,.7,.9),'a87c34 d8b05c f4dc94')
    for g,x in(('right_arm',4),('left_arm',-8)):
        z.block(g,(x-.3,13.9,-2.3),(4.6,1.6,4.6),'c8c0c4 e4dee0 ffffff')
        for i in range(4):z.spike(g,(x+.6+i*.95,12.6,-1.4),(176,0,(i-1.5)*4),5,.8,'8c0e1e bcb4bc ece6ea ffffff',tip=None)
        z.pat(g,'front',0,9,['r..r','rr.r','rrrr'],dict(r='8c0e1e'))
    out.append(z)
    # ============ 폭발: 갈비뼈 안에서 부푸는 불덩이
    z=A('explosive','2c2c1a 40402a 58573a 72704a 8c885c a8a272 c4bc8c','2a1a12 3c261a 523524 684630 80593e','1a1614 26201c 342c26 443a32 564a40',23)
    z.face(['........','.o....o.','oo.oo.oo','nnnoonnn','neennnen'.replace('n.','n.'),'.nn..nn.','.kkkkkk.','.wkwwkw.'],dict(o='ff8a18',n='1e1a10',e='ffc040',k='120c08',w='d8ceb0'),'oe')
    z.pat('head','front',1,4,['ee..ee'],dict(e='ffc040'),'e');z.pat('body','front',1,2,['kkkkkk']*8,dict(k='1a0a06'))
    b=z.bone('body',(0,17.4,-2.6),(0,0,0),'core');CO='ff6a10 ff9a20 ffc848 fff0a0 ffffff'
    z.block(b,(-2.7,14.7,-5),(5.4,5.4,4.6),CO,glow=True);z.block(b,(-3.3,15.7,-4.4),(6.6,3.4,3.4),CO,glow=True);z.block(b,(-1.8,13.9,-4.4),(3.6,7,3.4),CO,glow=True)
    SK='2c2c1a 40402a 58573a 72704a 8c885c';BO='8f866e b9b095 dcd5bd f6f2e2'
    for y in(20.6,18,15.4,13):
        for s_ in(1,-1):
            pts=[(s_*4.1,y+.6,-1.6),(s_*4.3,y+.3,-4),(s_*3,y,-5.7),(s_*1.3,y-.2,-6.1)];z.rope('body',pts,1.05,BO)
    for s_ in(1,-1):z.block('body',(4*s_-.9,12.4,-3.4),(1.8,9.4,2.4),SK);z.spike('body',(s_*3.6,21.4,-3),(-40,0,s_*24),2.6,1.4,SK)
    TN='7a1414 a81e1c d0302a ec5a48';RP='6a5230 8c7044 b09260'
    for x,L in((-2.7,8),(0,9.4),(2.7,8)):
        z.block('body',(x-1.25,14.4,2.2),(2.5,L,2.5),TN);z.block('body',(x-1.35,14.2,2.1),(2.7,.8,2.7),'c8b890 e8dcb8');z.block('body',(x-1.35,14+L,2.1),(2.7,.8,2.7),'c8b890 e8dcb8');z.spike('body',(x,14.6+L,3.4),(-12+x*3,0,-x*8),2.8,.7,'3a3028 5a4a3a')
    z.block('body',(-4.4,16,2),(8.8,1.1,3.1),RP);z.block('body',(-4.4,19.8,2),(8.8,1.1,3.1),RP)
    for s_ in(1,-1):z.rope('body',[(s_*3.4,23.9,2.4),(s_*3.5,24.3,-.4),(s_*3.5,23,-2.6),(s_*4.3,20,-3)],1.2,RP)
    for a in('right_arm','left_arm'):
        for i,f in enumerate(('front','right','left')):z.veins(a,f,[(1+i%2,4),(2,5),(1,6),(1+i%2,7),(2,8)],'ffd060','e8641a','3c180a')
    for f in('right','left'):z.veins('head',f,[(1,1),(2,2),(2,3),(3,4),(4,3),(3,5)],'ffd060','e8641a','3c180a')
    z.block('body',(-4.4,11.6,-2.6),(8.8,1.4,5.2),'2a1c12 402c1c 5a4028');out.append(z)
    # ============ 전염: 버섯이 자라난 몸
    z=A('infectious','2e3226 444a36 5e6448 7a7e5c 969872 b0b088 cac8a0','2a2a34 393946 4b4b5a 5f5f70 757586','22201c 302d27 403c34 524d43 66604f',29)
    z.face(['.m....m.','m..m....','..m...m.','nnn..nnn','nee..Enn','.nn..nnn','.mkkkkm.','m.kwkwkm'],dict(m='d8a070',n='242818',e='f4ffb0',E='f4ffb0',k='161810',w='c8c49a'),'eE')
    CAP='7a2418 a83a20 d05a2c f08448 ffb070';STM='a89c7c c8bc98 e4dab8 f8f2dc';DOT='ffe8c0 fff8e8';GIL='6a3020 8c4a30'
    def shroom(g,p,rot,h,w,cap=CAP):
        b=z.bone(g,p,rot,'sh%d'%len(z.groups));x,y,q=p;z.block(b,(x-w*.16,y,q-w*.16),(w*.32,h,w*.32),STM);z.block(b,(x-w*.42,y+h-.4,q-w*.42),(w*.84,.7,w*.84),GIL)
        z.block(b,(x-w/2,y+h,q-w/2),(w,w*.3,w),cap);z.block(b,(x-w*.34,y+h+w*.3,q-w*.34),(w*.68,w*.22,w*.68),cap,dark=-.7)
        for dx,dz,s_ in((-.52,.1,.2),(.3,-.52,.22),(.05,.3,.2),(-.2,-.54,.16)):z.block(b,(x+dx*w,y+h+w*.06,q+dz*w),(w*s_,w*.18,w*s_),DOT)
        z.block(b,(x-w*.14,y+h+w*.5,q-w*.2),(w*.24,w*.07,w*.24),DOT)
    for a in(('head',(1.4,31.6,0),(-4,0,-10),4.4,6.6),('head',(-2.4,31.6,1.6),(8,0,20),2.6,4.2),('head',(-2.6,31.4,-2.8),(-18,0,16),1.8,2.8),('head',(4,28,1),(0,0,-74),1.8,3),('left_arm',(-6.4,23.8,0),(0,0,20),2.8,4.8),('left_arm',(-7.8,20.4,.6),(10,0,68),1.6,3),('right_arm',(6.6,23.8,.4),(8,0,-22),1.8,3.2),
        ('body',(1.8,20,1.8),(72,0,-16),2.6,4.6),('body',(-2,16.6,1.8),(80,0,18),2.2,3.8),('body',(-3,15,-1.8),(-78,0,10),1.2,2.6),('right_leg',(3.6,6,-1),(-20,0,-66),1.2,2.6),('right_arm',(7.6,17.6,0),(0,0,-80),1,2.4)):shroom(*a)
    PU='8a9a2c b4c43c dcec60 f8ffb0'
    for i,(g,p,q) in enumerate([('head',(-2.2,28,-4.1),2.6),('body',(2.4,18.4,-2.2),3),('body',(3,14.6,-2.1),2),('left_leg',(-3,8,-2.1),2.4),('right_arm',(5.6,15,-2.1),2)]):b=z.bone(g,p,(0,0,0),'pu%d'%i);x,y,k=p;z.block(b,(x-q/2,y-q/2,k-q*.3),(q,q,q*.6),PU,glow=True);z.block(b,(x-q*.3,y-q*.65,k-q*.3),(q*.6,q*1.3,q*.5),PU,glow=True)
    for i,(x,L) in enumerate(((-2.4,4),(-.9,6),(.7,5),(2.2,3.4))):b=z.bone('head',(x,24.4,-4),(0,0,0),'ten%d'%i);z.block(b,(x-.4,24.4-L,-4.4),(.8,L,.8),STM,fade=2.4);z.block(b,(x-.6,23.6-L,-4.6),(1.2,1,1.2),CAP)
    for f in('front','right','left','back'):
        for a in('right_arm','left_arm','right_leg','body'):
            for i in range(9):z.px(a,f,int(vn(i*3.1,1,len(a)+len(f))*7),2+int(vn(i*5.3,2,len(a)*2+len(f))*9),['d8a070','b87848','e8c898'][i%3])
    out.append(z)
    # ============ 흡수: 배에 세로로 찢어진 입. maw는 다른 몸에도 얹는다
    LIP='4a0c1c 741428 a41e38 cc3450 ec6474';GUM='3a0c18 5c1624 82243a';TO='7c1c38 a82c4c d04a68 f07c90';IVO='b8b094 d8d2b8 f0ecd8 ffffff'
    def maw(z,zf,hw,y0,y1,n=6,w=2,tl=2.5):
        h=y1-y0;ym=(y0+y1)/2;z.block('body',(-hw,y0+.8,zf),(2*hw,h-1.6,1.5),'020807 04110f 081c19',fade=0);z.block('body',(-hw*.7,y0-.1,zf),(hw*1.4,1.2,1.5),GUM);z.block('body',(-hw*.7,y1-1.1,zf),(hw*1.4,1.2,1.5),GUM)
        for s_,nm in((1,'lipR'),(-1,'lipL')):
            b=z.bone('body',(s_*(hw+.9),ym,zf+.6),(0,0,0),nm)
            for i in range(n):
                y=y0+h*i/n;k=math.sin(math.pi*(i+.5)/n)**.55;x=s_*(.5+hw*k);W=w*(.8+.35*k)
                z.block(b,(x-W/2+s_*.3,y-.1,zf-1.5),(W,h/n+.25,3),LIP,dark=.3*(i%2));z.block(b,(x-W*.3-s_*.8,y+.1,zf-1.1),(W*.5,h/n-.1,2),GUM)
            for i in range(n):
                y=y0+h*(i+.5)/n;k=math.sin(math.pi*(i+.5)/n)**.55;x=s_*(hw*k-.3)
                if k>.55:z.spike(b,(x,y+.2*s_,zf-1.1),(-10 if s_>0 else 10,0,s_*(90+(i-n/2)*5)),hw*(.62+.3*(i%2)),1.25,IVO,n=2,taper=.5)
        p='body'
        for i in range(5):
            q=tl*(1-.07*i);zz=zf+.6-i*tl;p=z.bone(p,(0,y0+h*.3,zz),(0,0,0),'tong%d'%i);wd=2.7-.32*i;z.block(p,(-wd/2,y0+h*.3-.6,zz-tl-.15),(wd,1.25-.08*i,tl+.3),TO);z.block(p,(-.25,y0+h*.3+.35-.05*i,zz-tl-.1),(.5,.4,tl+.2),'7c1c38 5a1228')
    FL='5c343c 7c4a50 9c6466 b87f7c d09c94 e6bcb0';CLO='1a1a24 262632 343442 444454'
    z=A('absorb','4c2a34 6c3e46 8c565a aa7070 c48c88 daaaa2 ecc8bc','1a1a24 22222e 2c2c3a 383848 464658','17161c 211f28 2c2a36 393644 474454',31,sleeve=2,hem=5)
    z.face(['........','.v....v.','.nv..vn.','nnn..nnn','needdeen','.nn..nn.','.kkkkkk.','.wkwkwk.'],dict(v='a85a64',n='4c2a34',d='3a1c26',e='5affd8',k='240810',w='f0ecd8'),'e');z.pat('head','front',1,4,['ee..ee'],dict(e='8affe4'),'e')
    z.block('head',(-3.6,22.4,-5),(7.2,2.6,4.6),FL);z.block('head',(-4.5,22.6,-3.4),(9,1.8,7.6),FL,dark=.6)
    for x in(-2.4,-.8,.8,2.4):z.spike('head',(x,24.6,-4.7),(0,0,0),1.7 if abs(x)>1 else 1.2,.9,IVO,n=1)
    for x,y,q,r in((3.7,29,-1,-50),(-3.7,29,-1,50),(3.6,30.6,2,-40),(-3.6,30.6,2,40)):z.spike('head',(x,y,q),(18,0,r),3.4,1.5,FL,tip='5a1c28 7c2c38')
    for o,q in(((-4.9,11.4,-4.4),(9.8,10.4,8)),((-4.3,12.4,-5.4),(8.6,8,2)),((-5.5,12.6,-3.2),(11,7.2,6)),((-4,12.6,2.6),(8,7,2.4)),((-4.5,21,-3),(9,2.4,6))):z.block('body',o,q,FL)
    for x,y,q,w in((-5,20.8,-4.7,2.4),(3.4,21,-4.7,1.8),(-5,10.8,-4.6,3),(2.6,10.6,-4.6,2.6)):z.block('body',(x,y,q),(w,2.4,1),CLO)
    z.block('body',(-5.2,10.9,-3.6),(10.4,1.5,7.6),'2a1c12 402c1c 5a4028')
    # 살갗 밑에서 밀고 나오는 얼굴들
    F1={(0,1):'3a1c26',(1,1):'3a1c26',(3,1):'3a1c26',(4,1):'3a1c26',(2,3):'240810',(1,3):'240810',(3,3):'240810',(2,4):'240810'}
    for g,x,y,q,r in(('body',-3,14.4,4.6,180),('right_arm',6.4,20.6,-3,0),('left_arm',-6.6,17,-2.9,0)):
        b=z.bone(g,(x+(3 if g=='body' else 0),y,q),(0,r,0));px=x+(3 if g=='body' else 0);z.block(b,(px-2.5,y-2.6,q-.9),(5,5.4,1.6),FL,mark=F1,dark=-.6)
    for g,x in(('right_arm',3.6),('left_arm',-8.4)):
        z.block(g,(x-.2,19.4,-2.6),(5.2,5.2,5.2),FL);z.block(g,(x+.1,13.4,-2.4),(4.6,5,4.8),FL,dark=.4);z.block(g,(x-.1,17.8,-2.7),(5,1.2,5.4),CLO)
        for i in range(3):z.spike(g,(x+1+i*1.4,13.2,-1.4),(182,0,(i-1)*7),3.8,1.3,IVO,n=2)
    for g,x in(('right_leg',-.5),('left_leg',-4.5)):z.block(g,(x,6.6,-2.6),(5,5,5.2),CLO);z.block(g,(x-.1,0,-2.9),(5.2,2.8,5.6),FL);[z.block(g,(x+.3+i*1.6,0,-3.9),(1.3,1.2,1.4),IVO) for i in range(3)]
    maw(z,-5.7,3.5,10.4,22.4,7,2.3,2.7);out.append(z)
    z=A('maw','4c2a34 6c3e46 8c565a aa7070 c48c88','1a1a24 22222e 2c2c3a 383848 464658','17161c 211f28 2c2a36',37);z.cubes=[]
    z.block('body',(-3.9,12,-3.4),(7.8,10.6,1.4),FL);maw(z,-3.9,3,11.6,23,7,2,2.3);out.append(z)
    build.kit=(A,wrapbox,vn);return out
