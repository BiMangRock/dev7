"""배운 기술에 쓰는 모델. 실행: python3 taughtbits.py <결과 폴더> <좀비 json>
vinebow: 꽃 덩굴 활(pull 0초는 놓은 것, 1초는 다 당긴 것). seedarrow: 씨앗 화살(촉이 위). leafguard: 겹잎 방패(open 0초는 봉오리, 1초는 활짝).
slot: 기술 칸. notebook: 기술 수첩. stonezombie: 발끝부터 덮을 수 있게 얇게 썬 돌 좀비"""
import sys,os,json,io,base64; O,ZB=sys.argv[1],sys.argv[2]; sys.argv=[sys.argv[0],O]
from bloomlings import *
wood=lambda x,y,z,nx,ny,nz,i,j: smo(MOSS,2.2+ny+nz*-.8+(int(y+40)%4==0)*.9) if (int(y+x+40)//3)%3==0 else smo(BARK,2.2+ny-nz*.8+(int(y*1.3+40)%4==0)*.8)
PK=ramp('b03070 dc5490 f884b0 ffacca ffcfe0 ffe8f0 fffafc')
# 활: 손잡이에서 위아래로 굽은 가지 다섯 마디. 시위는 +Z 쪽
s=W('x',5); s.m.name='vinebow'; CM.RIM=RIM; s.B('b',-1,-3,-1.5,2,6,3,lambda *k: smo(BARK,1.4+(k[7]+k[6])%2)); s.B('b',-1.5,-1,-2,3,2,4,lambda *k: smo(MOSS,3+k[4]))
tip={}
for q,n in((1,'u'),(-1,'d')):
    par='b'; y=3*q; z=-.5; ang=0; py,pz=y,z
    for j,(l,a) in enumerate(((6,24),(6,14),(5,4),(4,-34))):
        nn=f'{n}{j}'; s.G(nn,par,(0,y,z),(q*a,0,0)); s.B(nn,-1,y if q>0 else y-l,z-1,2,l+(q>0)*0,2,wood,-.12*j); ang+=a; py+=q*l*math.cos(rad(ang)); pz+=l*math.sin(rad(ang)); y+=q*l; par=nn
    s.blade(f'l{n}0',f'{n}1',(0,3*q+8*q,z-.8),(-60 if q>0 else -120,24*q,0),4,((3,0),(4,-24)),MOSS,ROUND,'leaf',True,share='lf'); s.blade(f'l{n}1',f'{n}2',(0,3*q+13*q,z-.8),(-50 if q>0 else -130,-30*q,0),3,((4,0),),MOSS,ROUND,'leaf',True,share='lg')
    tip[q]=(py,pz)
s.flower('fl','b',(0,0,-2.4),(0,0,0),((5,3,4,-62),(5,2,3,-34)),PK,GD,cs_=2)
H,Z0=tip[1]; Zs=round(Z0,1)
for q in(1,-1): s.G(f's{q}','b',(0,H*q,Zs)); s.B(f's{q}',-.5,0 if q>0 else -H,Zs-.5,1,round(H),1,lambda *k: lit((244,255,226)),-.3)
s.clip('pull',1,24); PULL=13
for q in(1,-1): s.mv(f's{q}',lambda t,q=q:(-q*math.degrees(math.atan2(PULL*t,H)),0,0),None,lambda t:(1,math.hypot(PULL*t,H)/H,1))
for q,n in((1,'u'),(-1,'d')): s.mv(f'{n}0',lambda t,q=q:(q*3*t,0,0))
s.save(O); print('bow tip',H,Z0)
# 화살: 자루 끝이 원점, 촉은 위
s=W('x',5); s.m.name='seedarrow'; SEEDC=ramp('4a2410 6c3818 905024 b87034 dc9850 f8c884 fff0c8')
s.B('b',-.5,0,-.5,1,20,1,lambda x,y,z,*k: smo(MOSS,2.6+(int(y)%4==0)*1.4)); s.B('b',-1.5,18,-1.5,3,4,3,lambda x,y,z,nx,ny,nz,i,j: smo(SEEDC,1.6+(y-18)*.5+(i%2)*.8-nz*.4)); s.B('b',-1,22,-1,2,2,2,lambda *k: smo(SEEDC,4.4)); s.B('b',-.5,24,-.5,1,2,1,lambda *k: lit(smo(SEEDC,6)))
for i in range(4): s.blade(f'v{i}','b',(-.8*sn(rad(90*i)),17.4,-.8*cs(rad(90*i))),(-38,90*i,0),3,((4,0),),MOSS,ROUND,'leaf',True,share='v')
for i in range(4): s.G(f'f{i}g','b',(0,0,0),(0,45+90*i,0)); petal(s,f'f{i}',f'f{i}g',(0,1,-.4),(-20,0,0),4,((6,0),),PK,POINT,1.4,5.6,True,.02,'f')
s.clip('idle',1); s.mv('b',lambda t:(0,0,0)); s.save(O)
# 방패: 큰 잎 여섯 장, 안쪽 잎 다섯 장, 가운데 겹꽃. 앞(-Z)을 본다
s=W('x',5); s.m.name='leafguard'; big=[]
for k,(m,r0,w,sg,rp,t0,z0) in enumerate(((6,3,13,((9,0),(8,-10),(4,-14)),MOSS,-10,1.4),(6,2,9,((7,0),(6,-14)),ramp('2c6428 448834 64ac44 8ccc5c b8e484 d8f4a8 f4ffdc'),-20,.2))):
    for i in range(m): s.G(f'g{k}{i}z','b',(0,0,z0),(0,0,360/m*(i+.5*k))); big.append((s.blade(f'g{k}{i}',f'g{k}{i}z',(0,r0,z0-.35*(i%2)),(t0,0,0),w,sg,rp,ROUND,'leaf',True,.8,5,.04,f'g{k}'),k))
fl=s.flower('fl','b',(0,0,-1.4),(0,0,0),((6,5,8,-34),(6,4,6,-54),(5,3,4,-72)),PK,GD,cs_=4)
s.clip('open',1,24)
for nn,k in big: [s.mv(b,lambda t,j=j,k=k:((-70 if j==0 else -26)*(1-sm(.05+.12*k,.7+.12*k,t))-(8 if j==0 else 0)*bmp(.62,.76,.76,1,t),0,0)) for j,b in enumerate(nn)]
for i,nn in enumerate(fl): s.mv(nn[0],lambda t,i=i:(-46*(1-sm(.4+.02*i,.72+.02*i,t)),0,0))
s.mv('b',None,None,lambda t:(max(.02,sm(0,.45,t)),)*3); s.save(O)
# 기술 칸: 나무 테두리와 어두운 안쪽, 금빛 모서리
s=W('x',5); s.m.name='slot'; WD=ramp('3c2414 5a3820 785030 98683c b8864c d8a868 f0cc90')
s.B('b',-8,-8,0,16,16,1,lambda x,y,z,nx,ny,nz,i,j: smo(ramp('1c1830 28223e 342c4e 40385e 50486e 605880 706890'),1.4+(vn(x*.6,y*.6)*1.6)+(max(abs(x),abs(y))>5.6)*-.9))
for a,b,w,h in((-9,7,18,2),(-9,-9,18,2),(-9,-7,2,14),(7,-7,2,14)): s.B('b',a,b,-1.2,w,h,3,lambda x,y,z,nx,ny,nz,i,j: smo(WD,2.4+ny*1.2-nz*.6+nx*-.4+(1.2 if (int(x+20)+int(y+20)*3)%7==0 else 0)))
for a in(-1,1):
    for b in(-1,1): s.B('b',a*8.5-2,b*8.5-2,-1.8,4,4,4,lambda x,y,z,nx,ny,nz,i,j: smo(GD,1.6+ny-nz*.8+((i+j)%3==0)))
s.clip('idle',1); s.mv('b',lambda t:(0,0,0)); s.save(O)
# 기술 수첩: 잎사귀 표지. open 0초는 닫힘, 1초는 펼침
s=W('x',5); s.m.name='notebook'; pg=lambda x,y,z,nx,ny,nz,i,j: smo(ramp('b89c70 d0b888 e4d0a4 f0e2bc f8eed4 fffaea ffffff'),4.4-(int(y*1)%3==0 and abs(nz)>0)*1.2)
for q in(1,-1):
    s.G(f'h{q}','b',(0,0,0),(0,0,0)); x0=0 if q>0 else -13
    s.B(f'h{q}',x0,-9,.6,13,18,1,lambda x,y,z,nx,ny,nz,i,j: smo(MOSS,1.8+ny+(max(abs(abs(x)-6.5),abs(y)*.72)>5.4)*1.2+((i-j)%5==0)*.6)); s.B(f'h{q}',x0+(0 if q>0 else 1),-8,-.9,12,16,2,pg,-.1)
s.flower('fl','h1',(6.5,0,1.8),(0,180,0),((5,4,4,-20),),PK,GD,cs_=2)
s.clip('open',1,24); [s.mv(f'h{q}',lambda t,q=q:(0,-q*(88-72*sm(0,1,t)),0)) for q in(1,-1)]; s.save(O)
# 돌 좀비: 상자를 세 칸 높이로 썰고 그림은 돌빛으로 바꾼다
Z=json.load(open(ZB)); im=Image.open(io.BytesIO(base64.b64decode(Z['skins']['zombie'][0].split(',')[1]))).convert('RGBA'); ST=ramp('3c3e40 55585a 6e7274 888c8c a2a6a4 bcc0bc d8dcd6'); px=im.load()
import random; R_=random.Random(4)
for y in range(im.height):
    for x in range(im.width):
        r,g,b,a=px[x,y]
        if a<128: continue
        v=(.3*r+.59*g+.11*b)/255; c=smo(ST,1.2+6.4*v+R_.choice((-.4,0,0,.4)))
        if (x*7+y*13+int(vn(x*.3,y*.3)*9))%31==0: c=smo(ST,.3)
        if vn(x*.22+9,y*.22)>.74: c=tuple(int(lerp(p,q,.45)) for p,q in zip(c,(104,140,72)))
        px[x,y]=(*c[:3],255)
cb=[]
for g,o,(w,h,d),f,(u,v) in Z['cubes']:
    y=0
    while y<h:
        q=min(3,h-y); cb.append([g,[o[0],o[1]+h-y-q,o[2]],[w,q,d],f+.12,[u,v+y]]); y+=q
b=io.BytesIO(); im.save(b,'PNG'); t='data:image/png;base64,'+base64.b64encode(b.getvalue()).decode(); e=io.BytesIO(); Image.new('RGBA',im.size,(0,0,0,255)).save(e,'PNG'); e='data:image/png;base64,'+base64.b64encode(e.getvalue()).decode()
json.dump(dict(tw=Z['tw'],th=Z['th'],groups=Z['groups'],cubes=cb,anim=Z['anim'],skins=dict(stone=[t,e])),open(sys.argv[1]+'/../page/m/stonezombie.json','w'),separators=(',',':')); print('stone cubes',len(cb))

# 영혼 손: 망자의 군주가 부르는 뼈 손을 푸르게 바꾼다
Z=json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'src/new_bonehand.json'))); im=Image.open(io.BytesIO(base64.b64decode(Z['skins']['bonehand'][0].split(',')[1]))).convert('RGBA'); gl=Image.new('RGBA',im.size,(0,0,0,255)); SO=ramp('103c5c 1c6484 2c94ac 4cc4d0 84e8e8 c0fcf8 f4ffff'); px,gx=im.load(),gl.load()
for y in range(im.height):
    for x in range(im.width):
        r,g,b,a=px[x,y]
        if a>127: v=(.3*r+.59*g+.11*b)/255; c=smo(SO,-.6+5.4*v); px[x,y]=(*c[:3],255); gx[x,y]=(*[int(q*.14) for q in c[:3]],255)
f=lambda i:(lambda b:(i.save(b,'PNG'),'data:image/png;base64,'+base64.b64encode(b.getvalue()).decode())[1])(io.BytesIO())
Z['skins']=dict(soul=[f(im),f(gl)]); json.dump(Z,open(sys.argv[1]+'/../page/m/soulhand.json','w'),separators=(',',':'))
# 마지막 꽃잎: 사람을 감싸는 큰 겹꽃잎. 줄기가 없다. open 0초는 오므린 봉오리, 1초는 활짝
s=W('x',5); s.m.name='petalshell'; WP=ramp('b84880 d870a0 ec98bc f8bcd4 ffdce8 fff4f8'); WQ=ramp('c88430 e4a848 f4c870 fce0a0 fff0cc fffaec'); al=[]
for k,(m,w,l,r0,rp) in enumerate(((7,28,(11,12,12,11,8),9,WP),(6,24,(10,11,11,9),6,WQ))):
    for i in range(m):
        z=s.G(f'z{k}{i}','b',(0,0,0),(0,360/m*(i+.5*k),0)); al.append((s.blade(f'p{k}{i}',z,(0,1,-r0-.3*(i%2)),(0,0,0),w,[(q,0) for q in l],rp,ROUND,'petal',True,.2,4.7,.04,f'ps{k}'),k))
for i in range(8): z=s.G(f'lz{i}','b',(0,0,0),(0,45*i+12,0)); s.blade(f'lf{i}',z,(0,.6,-6),(-78,0,0),12,((9,0),(8,-8),(6,-10)),MOSS,ROUND,'leaf',True,share='pslf')
s.clip('open',1,24)
for nn,k in al:
    for j,b in enumerate(nn): s.mv(b,lambda t,j=j,k=k:((lerp((-30,12,19,27,30)[j],(-76,-2,-4,-8,-12)[j]+k*(18 if j==0 else 0),sm(.05+.1*(1-k),.8+.1*(1-k),t)),0,0)))
s.save(O)
