"""도안 화면에만 쓰는 것: 날아가는 삼지창 둘과 보통 좀비"""
from zkit import *
from trident import fork
def shot(name,rp,sp,gl):
    s=Z(name); s.G('spear','root',(0,0,0)); fork(s,'spear',0,0,0,14,rp,sp,'tp',gl,12); s.clip('idle',1); s.mv('spear',lambda t:(0,0,360*t)); s.save()
def zombie():
    s=Z('zombie'); sk=hide(SKN,2.8,1); sh_=cloth(ramp('0c4a4a 126464 188080 22a0a0'),2,.5); pt=cloth(ramp('241c54 30286c 3e3488 4c42a0'),2,.5)
    for n,p,at in(('body','root',(0,12,0)),('head','body',(0,24,0)),('right_arm','body',(6,22,0)),('left_arm','body',(-6,22,0)),('right_leg','root',(2,12,0)),('left_leg','root',(-2,12,0))): s.G(n,p,at)
    s.face('head',0,24,0,[SKN[0],SKN[1],BONE[0],BONE[0]],False,8); s.B('body',-4,12,-2,8,12,4,sh_)
    for q,n in((1,'right'),(-1,'left')): s.B(n+'_arm',q*6-2,12,-2,4,12,4,lambda x,y,z,nx,ny,nz,i,j: (sh_ if y>18 else sk)(x,y,z,nx,ny,nz,i,j)); s.B(n+'_leg',q*2-2,0,-2,4,12,4,pt)
    def arms(T,b,a): [s.mv(n+'_arm',lambda t,q=q:(b+a*wob(1,T,t,q),0,q*3)) for q,n in((1,'right'),(-1,'left'))]
    s.clip('idle',2); arms(2,84,3); s.mv('head',lambda t:(3*wob(1,2,t),6*wob(1,2,t,1),0))
    s.clip('walk',1); arms(1,84,5); [s.mv(n+'_leg',lambda t,q=q:(q*34*wob(1,1,t),0,0)) for q,n in((1,'right'),(-1,'left'))]; s.mv('body',lambda t:(-4,4*wob(1,1,t),0))
    s.clip('rise',1.4); [s.mv(n+'_arm',lambda t,q=q:(lerp(175,84,sm(.7,1.3,t))+10*wob(3,1.4,t,q*2),0,q*6)) for q,n in((1,'right'),(-1,'left'))]; s.mv('root',pos=lambda t:(0,-36*(1-sm(0,1,t)),0)); s.mv('head',lambda t:(14*(1-sm(.8,1.3,t)),0,8*wob(2,1.4,t)))
    s.clip('rush',.6,26); T=.6; s.mv('root',lambda t:(0,0,2*wob(1,T,t))); s.mv('body',lambda t:(-20,7*wob(1,T,t),0),lambda t:(0,1.2*wob(2,T,t),0)); s.mv('head',lambda t:(18,0,4*wob(1,T,t))); [(s.mv(n+'_leg',lambda t,q=q:(q*52*wob(1,T,t),0,0)),s.mv(n+'_arm',lambda t,q=q:(112+14*wob(1,T,t,q),0,q*8))) for q,n in((1,'right'),(-1,'left'))]
    s.clip('hang',1.2,20); T=1.2; s.mv('head',lambda t:(-26+6*wob(1,T,t),0,10*wob(1,T,t,1))); [(s.mv(n+'_leg',lambda t,q=q:(-8+12*wob(1,T,t,q),0,q*5)),s.mv(n+'_arm',lambda t,q=q:(10+14*wob(1,T,t,q+1),0,q*(18+10*wob(1,T,t,q))))) for q,n in((1,'right'),(-1,'left'))]
    s.save()
if __name__=='__main__': shot('spear_teal',ramp('0a3a40 1c6a6c 38a09a 78d8c8 c8fff0'),ramp('241c10 4c3a1e 7a6030 a8894a'),False); shot('spear_storm',ramp('a8691a e89a12 ffc81e ffe75a fff6b0'),ramp('141f48 223474 35509e 5478cc'),True); zombie()
