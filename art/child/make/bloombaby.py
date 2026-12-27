"""아기 단계: 받은 아기 모델(sprout.py의 baby)을 그대로 두고, 먹은 것마다 드러나는 조각과 빛깔만 더한다.
조각은 뼈 t_red, t_yellow, t_tree, t_wither, t_rainbow, t_rage 아래에 있어서 게임에서 켜고 끈다. 실행: python3 bloombaby.py <결과 폴더>"""
import sys,json,os
OUT=sys.argv[1]; sys.argv=[sys.argv[0],OUT]
import bloomlings as BL
import face3d as F3
from bloomlings import *
src=open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'sprout.py')).read().split("if __name__=='__main__'")[0]
FP7="ramp('780818 b41420 e83420 fc6c24 ffa838 ffdc74 fff4b0')"; FP6="ramp('b41420 e83420 fc6c24 ffa838 ffdc74 fff4b0')"; HEAD0="s.B('head',-7,14,-6.5,14,13,13,skn); s.B('head',-6,13.4,-5.5,12,14,11,skn,.02); s.B('head',-7.5,15,-5.5,15,10,11,skn,-.1)"; assert HEAD0 in src
src=src.replace(HEAD0,"s.B('head',-7,17.6,-6.5,14,9,13,skn); s.B('head',-6,15.6,-6.5,12,2,12,skn,-.02); s.B('head',-4.5,14,-6.5,9,2,10,skn,-.04); s.B('head',-7.5,18,-5.5,15,7,11,skn,-.1)")   # 네모난 머리를 아래로 갈수록 좁아지게
a,b=src.split('def baby(',1); b,c=b.split('def small(',1); src=a+'def baby('+b.replace(FP7,'FA').replace(FP6,'FB')+'def small('+c
NS={'__name__':'sprout_','__file__':__file__}; exec(src,NS); F7=ramp('780818 b41420 e83420 fc6c24 ffa838 ffdc74 fff4b0'); F6=ramp('b41420 e83420 fc6c24 ffa838 ffdc74 fff4b0'); P1_,P2_=NS['P1'],NS['P2']
MIX=dict(plain=None,red=ROSE,yellow=SUN,tree=MOSS,wither=BLACK,rainbow=ramp('9864e0 58a0f0 78d8c0 b0ecb0 fff0a8 ffd8dc ffffff'),rage=BLOOD)
def traits(s):
    top=33; bl=s.m; g=lambda n,p,at,rot=(0,0,0): s.G(n,p,at,rot)
    g('t_red','head',(8,24,-3),(-6,-52,0)); CM.RIM=ramp('b02040 e85870 f89098'); CM.bloom(s,'r1','t_red',(8,24,-3),(0,0,0),((6,7,6,-14),(5,6,5,-38),(4,4,3,-62)),2,'tr',ROSE)
    for q in(-1,1): s.blade(f'r2{q}','t_red',(8,24,-2.4),(-10,0,110+q*34),4,((7,0),),CO,POINT,'leaf',True,share='tl')
    g('t_yellow','head',(0,21,3)); CM.RIM=ramp('e09818 ffc838 ffe88c')
    for i in range(11): a=(i+.5)*360/11; s.G(f'y{i}z','t_yellow',(0,21,3),(0,0,a)); petal(s,f'y{i}',f'y{i}z',(0,30,3+.4*(i%2)),(4,0,0),7,((5,0),(4,-16)),SUN,POINT,1.4,5,True,.04,'ty')
    g('t_tree','head',(0,30,0)); wood=lambda x,y,z,nx,ny,nz,i,j: smo(BARK,2+ny+2.2*vn(x*1.1+z,y*.4,z))
    for q in(-1,1):
        g(f'w{q}','t_tree',(q*5,29,0),(0,0,-q*34)); s.B(f'w{q}',q*5-1.5,28,-1.5,3,8,3,wood); g(f'w{q}b',f'w{q}',(q*5,34.4,0),(-6,0,q*38)); s.B(f'w{q}b',q*5-1,34.4,-1,2,6,2,wood); 
        for j in range(4): s.blade(f'wl{q}{j}',f'w{q}b',(q*5,40,0),(-56,90*j+20,0),5,((6,0),),MOSS,POINT,'leaf',True,1.4,4.4,share='wl')
    s.B('t_tree',-5,5.6,-5,10,3,10,lambda x,y,z,nx,ny,nz,i,j: smo(BARK,1.6+ny+2*vn(x*.8+z,y*.3)),.3) if False else None
    g('t_wither','head',(-3,32,0),(0,0,14)); y=31
    p='t_wither'
    for j,(l,w,rz) in enumerate(((5,3,8),(5,2,34),(4,2,48))): g(f'd{j}',p,(-3,y,0),(6,0,rz)); s.B(f'd{j}',-3-w/2,y-.4,-w/2,w,l+1,w,lambda x,yy,z,nx,ny,nz,i,jj: smo(DRY,1.4+ny+(int(yy)%3==0))); p=f'd{j}'; y+=l
    CM.RIM=ramp('981c74 d8389c ff6cc4'); bk=mixr(BLACK,HAG,.35); g('dh',p,(-3,y,0),(-90,0,0)); CM.bloom(s,'db','dh',(-3,y,0),(0,0,0),((6,6,7,-24),(5,5,5,-54)),2,'tw',bk)
    for i in range(4): a=(-60,-24,24,60)[i]; petal(s,f'dp{i}','t_wither' if False else 'head',(-7.4*sn(rad(a)),30,-7.4*cs(rad(a))),(26,a,0),6,((6,0),),bk,POINT,.8,4,False,.12,'td') if False else None
    g('t_rainbow','head',(0,28,0))
    for i in range(6): a=(-75+30*i); r=10.1*min(1/max(abs(sn(rad(a))),abs(cs(rad(a)))),1.18); h=(-r*sn(rad(a)),30.2,-r*cs(rad(a))); g(f'n{i}','t_rainbow',h,(-16,a,0)); CM.RIM=HUE[i][1:4]; [ (s.G(f'n{i}{k}z',f'n{i}',h,(0,0,72*k)),petal(s,f'n{i}{k}',f'n{i}{k}z',(h[0],h[1]+.4,h[2]),(-10,0,0),4,((4,0),),HUE[i],ROUND,1,4.4,True,.03,f'tn{i}')) for k in range(5)]; s.B(f'n{i}',h[0]-1,h[1]-1,h[2]-1,2,2,2,lambda *q: lit(smo(GD,3)),0,'tnc')
    g('t_rage','head',(0,30,0)); CM.RIM=ramp('ff6048 ffc070 fff0c0')
    for i in range(5): a=-56+28*i; c=(2,4,6,4,2)[i]; r=8.6; h=(-r*sn(rad(a)),29,-r*cs(rad(a))); g(f'g{i}','t_rage',h,(-10,a,0)); s.B(f'g{i}',h[0]-1,h[1],h[2]-1,2,c+1,1,lambda x,y,z,*k: lit(smo(GD,2+(y-29)*.4)) if y<28+c else lit(rgb('#ff3040')))
    for i in range(7): a=(i-3)*38; s.G(f'gh{i}z','t_rage',(0,23,7),(0,0,a)); petal(s,f'gh{i}',f'gh{i}z',(0,31,7),(18,0,0),8,((7,0),(6,-14)),BLOOD,ROUND,.6,4.8,True,.04,'tg')
def newface(s,who,at,par,drop,close):
    """예전 얼굴, 눈꺼풀을 걷어 내고 두 배 촘촘한 새 얼굴을 표정마다 붙인다"""
    s.m.cubes=[c for c in s.m.cubes if c['name'] not in('face','lid')]; ns=('smile','happy','shut','brave','cry','hurt') if who[:3]!='tot' else ('smile','shut')
    F3.build(s,par,who,'baby' if who[:3]!='tot' else 'tot',at,ns)
    wink=lambda t: 'shut' if 1.1<t<1.3 or 2.5<t<2.7 else 'smile'
    how=dict(hop=lambda t:'shut' if .1<t<.4 else 'smile',idle=wink,walk=lambda t:'smile',cheer=lambda t:'happy' if .3<t<2.1 else 'smile',throw=lambda t:'brave' if t<1 else 'smile',eat=lambda t:'happy' if .6<t<2.6 else 'smile',hide=lambda t:'cry',die=lambda t:'cry' if t<1.9 else 'smile' if t<2.7 else 'shut')
    for n,c in list(s.clips.items()):
        c['tracks'].pop('lids',None); s.cur=c; s.L=c['length']; s.n=60
        F3.drive(s,how[n],F3.look_around(s.L) if n=='idle' else (lambda t:(0,-1.1*bmp(0,.2,.5,.6,t))) if n=='eat' else None)
    if who[:3]!='tot': F3.moods(s,('cry','happy'))
def moves(s):
    sway=[k for k in s.clips['idle']['tracks'] if k[0]=='h' and k.endswith('_0') or k in('spr',)]
    def soft(L,n=1): [s.mv(b,lambda t,i=i:(3*sn(TAU*n*t/L+i),0,0)) for i,b in enumerate(sway)]
    shut=lambda f: s.mv('lids',scale=lambda t:(1,1 if f(t) else .01,1))
    arms=lambda f,g=None: [s.mv(f'ar{q}',lambda t,q=q,h=h:(h(t)[0],0,q*h(t)[1])) for q,h in((1,f),(-1,g or f))]
    L=2.8; s.clip('eat',L,16); soft(L,2); K=lambda t: bmp(0,.4,1.9,2.2,t); chew=lambda t: bmp(.6,.7,1.7,1.8,t)*sn(t*22); arms(lambda t:(100*K(t),-20*K(t)+20*bmp(2,2.1,2.5,2.7,t))); s.mv('b',None,lambda t:(0,4*max(0,sn((t-1.9)*8))*sm(1.8,1.9,t)*(1-sm(2.6,2.75,t)),0)); s.mv('head',lambda t:(-9*bmp(.3,.6,1.6,1.9,t)+4*chew(t),0,4*chew(t))); s.mv('body',scale=lambda t:(1+.05*chew(t),1-.06*chew(t),1+.05*chew(t))); shut(lambda t:.6<t<2.6)
    L=1.6; s.clip('hide',L,32); soft(L,2); tr=lambda t: sn(TAU*t/L*13); s.mv('b',lambda t:(0,0,1.6*tr(t)),lambda t:(.4*tr(t),-2,0)); s.mv('body',lambda t:(-16,0,0),None,lambda t:(1.05,.9+.02*sn(TAU*t/L*2),1.05)); s.mv('head',lambda t:(8,4*sn(TAU*t/L),3*tr(t))); arms(lambda t:(110+4*tr(t),46)); shut(lambda t:False)
    L=4; s.clip('die',L,16); soft(L); D=lambda t: sm(2.6,3.4,t); s.mv('b',lambda t:(0,0,8*sn(t*6)*(1-sm(.6,1.4,t))+84*D(t)),lambda t:(6*D(t),6*D(t),0)); s.mv('body',lambda t:(-14*sm(.6,1.2,t)*(1-sm(1.4,1.9,t)),0,0)); s.mv('head',lambda t:(14*bmp(1.4,1.9,2.5,2.9,t),0,0)); arms(lambda t:(60*bmp(1.5,2,2.4,2.8,t),10)); shut(lambda t:t>1.9)
def make(fire):
    skins={}; got={}
    def hook(s,out):
        traits(s); moves(s); newface(s,'babyfire' if fire else 'baby',(0,24,-6.7),'head',2,1); s.m.anim=s.clips; s.m.save(out)
    keep=W.save; W.save=hook
    try:
        for k,r in MIX.items():
            f=.78 if k in('tree','wither','yellow') else .66
            m=lambda p: p if r is None else mixr(p,r,f)
            NS['P1'],NS['P2'],NS['FA'],NS['FB']=m(P1_),m(P2_),m(F7),m(F6); NS['baby'](fire); n='baby'+('fire' if fire else ''); j=json.load(open(f'{OUT}/{n}.json')); skins[k]=[j['tex'],j['glow']]
    finally: W.save=keep
    j['skins']=skins; json.dump(j,open(f'{OUT}/{n}.json','w'),separators=(',',':'))
def hop(s):
    """새싹의 첫 기술: 납작해졌다가 폴짝 뛰어 한 바퀴 돌며 꽃가루를 뿌린다(뿌리는 때 .62)"""
    L=1.6; s.clip('hop',L,30); y=lambda t:15*sn(pi*clamp(0,1,(t-.36)/.56)); q=lambda t:.24*bmp(.05,.28,.33,.42,t)-.16*bmp(.36,.46,.6,.75,t)+.2*bmp(.86,.94,.98,1.14,t)
    s.mv('b',lambda t:(0,360*sm(.38,.9,t),0),lambda t:(0,y(t),0)); s.mv('body',lambda t:(0,0,4*sn(t*16)*bmp(.9,1,1.2,1.5,t)),None,lambda t:(1+.7*q(t),1-q(t),1+.7*q(t)))
    s.mv('spr',lambda t:(-30*bmp(.05,.28,.33,.5,t)+34*bmp(.4,.6,.8,.95,t)+10*sn(t*18)*bmp(.9,1,1.2,1.5,t),0,0))
    for k in(-1,1): s.mv(f'sl{k}',lambda t,k=k:(0,0,k*(26*bmp(.4,.55,.75,.95,t)-14*bmp(.05,.28,.33,.42,t)))); s.mv(f'ft{k}',lambda t,k=k:(24*k*bmp(.4,.5,.75,.88,t),0,0))
def tot(fire):
    NS['P1'],NS['P2']=P1_,P2_; keep=W.save; W.save=lambda s,out: (hop(s),newface(s,'totfire' if fire else 'tot',(0,12.6,-7.3),'body',0,2),setattr(s.m,'anim',s.clips),s.m.save(out))
    try: NS['small'](fire,'tot')
    finally: W.save=keep
if __name__=='__main__': make(0); make(1); tot(0); tot(1)
