"""클로리스의 새 근접 동작 세 가지: 꽃잎 베기(cut), 뿌리 내려찍기(slam), 덩굴 채찍(lash).
idle 위에 덮는 동작이라 움직이는 뼈만 적는다. 꽃잎 칼날과 채찍의 길은 게임(ChlorisMoves.java)이 같은 식으로 그린다."""
import math
STEP=.05; TAU=2*math.pi; rad=math.radians
def ramp(a,b,t): k=max(0,min(1,(t-a)/(b-a))); return k*k*(3-2*k)
def key(K,u):
    i=0
    while i<len(K)-2 and u>K[i+1][0]: i+=1
    a,b=K[i],K[i+1]; k=ramp(a[0],b[0],u); return [p+(q-p)*k for p,q in zip(a[1:],b[1:])]
CUT=[(0,80),(.62,122),(.84,-92),(1.22,-120),(1.44,92),(1.95,128),(2.35,142),(2.78,-236),(3.3,-250),(9,-250)]
SWING=[(0,38,-62),(.3,70,-30),(.66,160,40),(.84,146,-14),(1.06,8,-30),(1.32,-62,-26),(1.75,-40,-44),(2.3,30,-62),(3,38,-62)]
def zyx(x,y,z):
    """Y, X, Z 순서로 돌린 각도를 모델이 쓰는 Z, Y, X 순서로 바꾼다"""
    cx,sx,cy,sy,cz,sz=(f(rad(v)) for v in(x,y,z) for f in(math.cos,math.sin))
    m=[[cy*cz+sy*sx*sz,-cy*sz+sy*sx*cz,sy*cx],[cx*sz,cx*cz,-sx],[-sy*cz+cy*sx*sz,sy*sz+cy*sx*cz,cy*cx]]
    return [math.degrees(v) for v in(math.atan2(m[2][1],m[2][2]),math.asin(max(-1,min(1,-m[2][0]))),math.atan2(m[1][0],m[0][0]))]
def cut(u):
    th=key(CUT,u)[0]; on=ramp(.1,.5,u)*(1-ramp(3.1,3.6,u)); big=ramp(2,2.4,u); last=2.3<u<3; spin=360*ramp(2.35,2.82,u) if u>2.3 else 0
    loc=th+(spin if last else 360 if u>=3 else 0); T={'fig':dict(rotation=(0,spin,0),position=(0,10*math.sin(math.pi*ramp(2.3,2.85,u)),0)),'body':dict(rotation=(-10*on*big,-max(-100,min(120,loc))*.22*on,0))}
    both=ramp(1.9,2.2,u)*(1-ramp(3,3.5,u)); w=dict(right=ramp(.1,.5,u)*(1-ramp(.95,1.2,u))+both,left=ramp(.95,1.2,u)*(1-ramp(1.6,1.9,u))+both)
    for s,q in(('right',1),('left',-1)): T[s+'_arm']=dict(rotation=(8+70*w[s],0,q*(9+(60 if big>.5 else 30)*w[s]))); T[s+'_fore']=dict(rotation=(30-22*w[s],0,0))
    return T
def slam(u):
    up=ramp(.35,.95,u)*(1-ramp(1.05,1.17,u)); dn=ramp(1.05,1.17,u)*(1-ramp(2,2.9,u)); T={'fig':dict(rotation=(0,0,0),position=(0,6.8*up-1.2*dn,0)),'body':dict(rotation=(9*up-17*dn,0,0)),'head':dict(rotation=(-6*up+9*dn,0,0))}
    for s,q in(('right',1),('left',-1)): T[s+'_arm']=dict(rotation=(6+112*up+46*dn,0,q*(9+34*up+10*dn))); T[s+'_fore']=dict(rotation=(20+10*up-12*dn,0,0))
    for i,q in((0,1),(7,-1)):
        T[f'root{i}']=dict(rotation=(46*up-4*dn,q*(-14*up-12*dn),0))
        for j in range(4): T[f'root{i}_{j+2}']=dict(rotation=(up*(4,6,-30,-44)[j]-dn*(10,9,24,34)[j],0,0))
    return T
def lash(u):
    on=ramp(0,.3,u)*(1-ramp(2.1,2.8,u)); at=lambda d:key(SWING,max(0,u-d)); t0=at(-.06)[0]; t1,p1=at(0); t2=at(.07)[0]; out=max(-64,min(104,t1-8))
    return {'body':dict(rotation=(6*ramp(.4,.8,u)*on-20*ramp(.86,1.08,u)*on+14*ramp(1.2,2,u)*on,-(t0-38)*.2*on,5*on*math.sin(rad(t1)))),'head':dict(rotation=(0,(t0-38)*.13*on,0)),
      'right_arm':dict(rotation=zyx(10+(84+p1*.8)*on,-out*on*.9,9*(1-on))),'right_fore':dict(rotation=(42-34*ramp(.86,1.06,u)+30*ramp(1.3,1.9,u)+34*ramp(.3,.72,u)*(1-ramp(.86,1.02,u)),0,-(t2-t1)*.3)),
      'left_arm':dict(rotation=(-14*ramp(.86,1.1,u)*on+6,0,-(12+34*on))),'left_fore':dict(rotation=(8+26*on,0,0))}
def add(model):
    """옛 근접 동작을 빼고 새 동작을 넣는다"""
    rest={g['name']:g['rot'] for g in model['groups']}
    for old in('spin','stomp','whip'): model['anim'].pop(old,None)
    for name,fn,length in(('cut',cut,3.6),('slam',slam,3),('lash',lash,3)):
        tracks={}
        for q in range(round(length/STEP)+1):
            for bone,parts in fn(q*STEP).items():
                if bone not in rest: continue
                # 팔은 도안에서 잰 각도 그대로라서 원래 기울기를 뺀다
                for part,v in parts.items():
                    if part=='rotation' and bone.endswith(('_arm','_fore')): v=[a-b for a,b in zip(v,rest[bone])]
                    tracks.setdefault(bone,{}).setdefault(part,[]).append([round(q*STEP,2)]+[round(a,2) for a in v])
        model['anim'][name]=dict(length=length,linear=True,tracks=tracks)
    return model
