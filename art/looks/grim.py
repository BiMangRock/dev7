"""새 능력 다섯의 몸: 적응, 영역 전개, 복사, 사망 선고, 봉인. abilities.build를 먼저 부른 뒤에 쓴다."""
import math,random
from abilities import build
def make(H,BASE,FACES,rect):
    A,wrapbox,vn=build.kit;out=[]
    GO='5c3c0c 8a6018 b88828 e0b440 ffdc78 fff2bc'
    # ============ 적응: 맞은 자리가 도자기 같은 판으로 굳는다. pl0~pl9는 하나씩 돋는 판
    z=A('adapt','2e2a2c 4a4446 6c6462 8e857e b0a698 cec4b2 e6decc','15181e 1f242c 2c333d 3b444f 4d5864 64717e','121318 1b1d24 272a33 353944 454b58',51,sleeve=3)
    PL='4c525e 6e7683 959da8 b4bcc4 cfd6d8 e8ecea';DK='1a1d24 272c35 38404b 4c5662'
    z.face(['dddddddd','dddggddd','nnnggnnn','needdeen','nnnddnnn','needdeen','.nnnnnn.','.k.k.k..'],dict(d='2c333d',g='e0b440',n='1a181c',e='ffd850',k='2e2a2c'),'eg')
    z.block('head',(-4.3,30.6,-4.4),(8.6,1.8,8.8),DK);z.block('head',(-.8,24.6,-4.9),(1.6,7.6,1),GO)
    for s in(1,-1):z.block('head',(s*3.2-1.3,23.2,-4.9),(2.6,2.2,3.4),DK)
    def slab(b,o,q,trim='down'):
        z.block(b,o,q,PL);x,y,k=o;w,h,d=q;z.block(b,(x-.2,y-.45,k-.2),(w+.4,.8,d+.4),GO)
    n=0
    def pl(g,p,rot):
        nonlocal n;b=z.bone(g,p,rot,'pl%d'%n);n+=1;return b
    for s,g in((1,'right_arm'),(-1,'left_arm')):
        b=pl(g,(s*6,22,0),(0,0,-s*6))
        for i in range(3):slab(b,(s*6-3.2+s*(1.1-i*.2)-(.3*i if s>0 else -.3*i),23.4-i*2.3,-3.1+i*.25),(6.4-i*.5,2.1,6.2-i*.5))
        z.spike(b,(s*8.4,24.6,0),(0,0,-s*38),6.4,2.6,PL,tip='e0b440 ffdc78 fff2bc');z.spike(b,(s*7,25,1.6),(24,0,-s*16),4.6,2,PL,tip='e0b440 ffdc78')
    b=pl('body',(0,20,-2),(0,0,0))
    for s in(1,-1):slab(b,(s*2.35-2.15,18.6,-3.5),(4.3,4.6,1.6))
    b=pl('body',(0,14,-2),(0,0,0))
    for i in range(3):slab(b,(-3.6+i*.4,16-i*2,-3.4+i*.15),(7.2-i*.8,1.7,1.4))
    b=pl('head',(0,31,0),(0,0,0))
    for i,(L,a) in enumerate(((7,-16),(9.4,14),(9,42),(7.4,70),(5.4,98))):
        z.spike(b,(0,31.6,-3.6+i*1.9),(a,0,0),L,2.5,PL,tip='e0b440 ffdc78 fff2bc')
        if i in(1,2,3):
            for s in(1,-1):z.spike(b,(s*2.6,31.2,-2.6+i*1.6),(a+4,0,-s*24),L*.62,1.9,PL,tip='e0b440 ffdc78')
    b=pl('left_arm',(-6,15,0),(0,0,0))     # 팔에 자란 방패
    for i,(w,h) in enumerate(((7,3.6),(8.6,3.6),(7.4,3.4),(5,3))):slab(b,(-6-w/2-1.2,19.4-i*3.3,-3.8-i*.1),(w,h-.5,1.8))
    z.block(b,(-8.2,13.6,-4.7),(2,5,1),GO,glow=True)
    b=pl('right_arm',(6,14,0),(0,0,0))
    for i in range(3):slab(b,(3.4+i*.2,16.6-i*2.2,-2.7),(5.2-i*.4,1.9,5.4))
    for i in range(3):z.spike(b,(4.6+i*1.4,11.6,-1.3),(184,0,(i-1)*6),4.6,1.3,PL,tip='e0b440 ffdc78')
    b=pl('body',(0,18,2),(0,0,0))
    for i in range(5):slab(b,(-4.4+i*.35,21-i*2.2,1.8+i*.1),(8.8-i*.7,2,2.2));z.spike(b,(0,22-i*2.2,3.4),(58+i*7,0,0),4.6-i*.4,1.7,PL,tip='e0b440 ffdc78')
    for s,g in((1,'right_leg'),(-1,'left_leg')):
        b=pl(g,(s*2,9,0),(0,0,0))
        for i in range(3):slab(b,(s*2-2.4,8.4-i*2.6,-2.7),(4.8,2.2,5.4))
        z.block(g,(s*2-2.2,0,-3),(4.4,1.8,5.2),DK)
    z.veins('body','front',[(0,2),(1,3),(2,4),(5,5),(6,6),(7,7),(1,9),(5,10)],'fff2bc','e0b440','15181e');out.append(z)
    # ============ 영역 전개: 별이 비치는 검은 몸과 금 간 흰 가면
    VO='05050c 0a0a16 121224 1c1b34 292748 3a3664'
    z=A('domain',VO,VO,VO,57,sleeve=9);r=random.Random(4)
    ST=['ffffff','ff5aa8','ffd0ec','8ab4ff','ffffff','6a5cc8']
    for p in BASE:
        for f in FACES:
            for i in range(9 if p!='head' else 6):
                x,y=r.randrange(8),r.randrange(12);z.px(p,f,x,y,r.choice(ST),True)
    MA='8c84a0 b8b0c4 dcd6e2 f2eef4 ffffff'
    mk={}
    for x,y in((1,3),(2,3),(5,3),(6,3),(1,4),(2,4),(5,4),(6,4)):mk[(x,y)]='08060e'
    for x,y in((4,0),(4,1),(3,2),(4,3),(3,4),(3,5),(4,6)):mk[(x,y)]='ff3d9a'
    for x,y in((1,5),(6,5),(6,6)):mk[(x,y)]='b8b0c4'
    z.block('head',(-3.8,24.2,-5.1),(7.6,7.8,1.2),MA,mark=mk,fade=.6)
    for x in(-2.6,1.4):z.block('head',(x,27.5,-5.35),(1.2,.8,.5),'ff3d9a ff9ad0 ffffff',glow=True)
    for i,(x,L,a) in enumerate(((-3.2,5,20),(-1.6,7.4,9),(0,10,0),(1.6,7.4,-9),(3.2,5,-20))):z.spike('head',(x,31.4,.6),(-8,0,a),L,1.5,VO,tip='ff3d9a ff9ad0 ffffff')
    # 목 둘레에 꽃잎처럼 벌어진 깃
    for i in range(7):
        a=math.radians(-105+i*35);x,k=4*math.sin(a),3*math.cos(a)
        b=z.bone('body',(x,22.6,k),(34*math.cos(a),0,-44*math.sin(a)));L=8.5 if i in(2,3,4) else 6.4;z.block(b,(x-1.9,22.6,k-.5),(3.8,L,1),VO,dark=-.8);z.block(b,(x-1.9,22.4+L,k-.6),(3.8,.7,1.2),'ff3d9a ff7ab8',glow=True)
    for s,g in((1,'right_arm'),(-1,'left_arm')):
        x=s*6;z.block(g,(x-2.6,13.6,-2.7),(5.2,8,5.4),VO,dark=-.5);z.block(g,(x-3,12.2,-3.1),(6,1.8,6.2),VO,dark=-1);z.block(g,(x-3.1,11.9,-3.2),(6.2,.6,6.4),'ff3d9a ff7ab8',glow=True);z.block(g,(x-2.9,11.4,-3),(5.8,.6,6),VO);z.block(g,(x-1.6,10.6,-1.6),(3.2,1.6,3.2),MA)
        for i in range(4):z.spike(g,(x-1.35+i*.9,11,-1),(182,0,(i-1.5)*3),4.8,.8,MA)
    for i in range(8):
        a=i*math.tau/8+.2;x,k=4.3*math.cos(a),2.6*math.sin(a);b=z.bone('body',(x,13,k),(-14*math.sin(a),0,-14*math.cos(a)),'hem%d'%i);L=9+3*(i%2);z.block(b,(x-1.6,13-L,k-.5),(3.2,L,1),VO,dark=-.4);z.block(b,(x-1.6,12.4-L,k-.55),(3.2,.7,1.1),'ff3d9a ff7ab8',glow=True)
    z.block('body',(-4.5,12.2,-2.7),(9,1.3,5.4),MA);z.block('body',(-1.5,17,-3),(3,3,1.2),'05050c 0a0a16');z.block('body',(-.9,17.6,-3.5),(1.8,1.8,.8),'ff3d9a ff9ad0 ffffff',glow=True);out.append(z)
    # ============ 복사: 얼굴이 없는 거울 인형
    CH='4c5478 6c78a0 93a0c4 bcc8e0 dce6f4 f4f9ff ffffff'
    z=A('copy',CH,'5a6288 7c88ae a2aed0 c6d0e8 e2eaf8 ffffff','3a3f5e 545c80 7680a6 9aa6c8 bec8e2',61,sleeve=20,cuff=20,hem=-3)
    for p in BASE:
        for f in FACES:
            X,Y,w,h=rect(BASE[p][2],BASE[p][1],f)
            for y in range(h):
                for x in range(w):
                    k=(x*2+y+len(p)*3+len(f))%13;c=z.im.getpixel((X+x,Y+y))[:3]
                    if k in(0,1):z.set(X+x,Y+y,tuple(min(255,v+46) for v in c))
                    elif k==7:z.set(X+x,Y+y,tuple(int(v*.74) for v in c))
    C,MG,YE='28e0f0','ff4ab0','ffe040'
    mk={}
    for y in range(8):
        for x in range(8):
            d=(x+y)%16;mk[(x,y)]='ffffff' if d in(4,5,6) else 'e8f2ff' if d in(3,7,10) else '8fa0cc' if d>11 else 'b4c4e6'
    z.block('head',(-3.7,24.4,-4.7),(7.4,7.4,.9),CH,mark=mk)
    for o,q in(((-4.3,31.5,-5),(8.6,.9,1.4)),((-4.3,23.8,-5),(8.6,.9,1.4)),((3.6,24.4,-5),(.9,7.4,1.4)),((-4.5,24.4,-5),(.9,7.4,1.4))):z.block('head',o,q,'2c3050 444a70 626a94')
    # 이음매: 청록, 분홍, 노랑
    for g,x,c in(('right_arm',6,MG),('left_arm',-6,C)):
        z.block(g,(x-2.25,20.2,-2.25),(4.5,.8,4.5),c,glow=True);z.block(g,(x-2.25,15.4,-2.25),(4.5,.7,4.5),'2c3050 444a70');z.block(g,(x-2.3,12,-2.3),(4.6,1.2,4.6),'2c3050 444a70')
    z.block('body',(-4.25,17.2,-2.25),(8.5,.7,4.5),YE,glow=True);z.block('body',(-4.3,12,-2.3),(8.6,1.1,4.6),'2c3050 444a70')
    for g,x,c in(('right_leg',2,C),('left_leg',-2,MG)):z.block(g,(x-2.15,6,-2.2),(4.3,.7,4.4),c,glow=True)
    MI='8ea0cc b8c8e8 dce8fa ffffff'
    for g,p,rot,w,h in(('body',(2.6,21,2.6),(28,16,-24),4.6,9),('body',(-2.6,21,2.6),(28,-16,24),4.6,9),('body',(0,17,2.8),(48,0,0),4,8),('right_arm',(7,23.4,0),(0,0,-34),3.6,6),('left_arm',(-7,23.4,0),(0,0,34),3.6,6),('head',(2.4,31.6,.4),(14,0,-22),3,5.6),('head',(-2,31.6,1.2),(20,0,18),2.8,4.6),('head',(.2,31.8,-1),(-4,0,-3),3.2,7)):
        b=z.bone(g,p,rot);x,y,k=p;z.block(b,(x-w/2,y,k-.35),(w,h*.7,.7),MI,fade=2.4);z.block(b,(x-w*.32,y+h*.7,k-.3),(w*.64,h*.3,.6),MI,dark=-1);z.block(b,(x-w/2-.25,y,k-.3),(.3,h*.7,.6),[C,MG,YE][len(z.groups)%3],glow=True)
    out.append(z)
    from doom import doom
    out.append(doom(A,BASE,FACES,rect))
    from seal import seal
    out.append(seal(A,BASE,FACES,rect,wrapbox,H))
    return out
