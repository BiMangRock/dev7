"""떨어진 머리 뱀(head_snake)을 세 하드 메두사의 색으로 다시 칠한다. 모양과 동작은 그대로다. 실행: python3 snake_colors.py <결과 폴더>"""
import os,sys,re; OUT=sys.argv[1] if len(sys.argv)>1 else 'out'
from PIL import Image
A=os.path.abspath(__file__).split('art/mobs')[0]+'1.20.1/src/main/resources/assets/levelzombies/textures/entity/'; src=open(__file__.replace('snake_colors','hard3')).read()
PAL={v:{k:q.split() for k,q in re.findall(r"(\w+)='([0-9a-f ]{13,})'",line)} for v,line in re.findall(r"^ ([abc])=dict\((.*)$",src,re.M)}
SCALE='0a1214 0c2628 123f3c 1a6150 2f9068 6cc890'.split(); BELLY=dict(zip('8c6c3a bc9a58 dfc88a'.split(),(1,2,3))); GOLD=dict(zip('4a2a08 8a5516 cf8e24 f8c84e'.split(),(0,1,2,3))); EYE=dict(ffb03a=1,fff0b0=2,fff2b0=2)
rgb=lambda h: tuple(int(h[i:i+2],16) for i in(0,2,4))
for v,P in PAL.items():
    M={rgb(h):rgb(P['hair'][i]) for i,h in enumerate(SCALE)}
    for D,k in((BELLY,'belly'),(GOLD,'metal'),(EYE,'eye')): M.update({rgb(h):rgb(P[k][i]) for h,i in D.items()})
    for g in('','_glow'):
        im=Image.open(f'{A}head_snake{g}.png').convert('RGBA'); px=im.load()
        for y in range(im.height):
            for x in range(im.width): c=px[x,y]; px[x,y]=(*M.get(c[:3],c[:3]),c[3])
        im.save(f'{OUT}/head_snake_{v}{g}.png')
