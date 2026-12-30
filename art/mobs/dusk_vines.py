"""돌진 예고의 가시덩굴: 이미 넣은 가시와 뿌리 그림의 색만 시든 보랏빛으로 바꾼다. 실행: python3 dusk_vines.py
먼저 export_chloris.py와 export_ashen.py를 실행해 둔다."""
import os
from PIL import Image
TEX=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../../1.20.1/src/main/resources/assets/levelzombies/textures/entity')
SHINE=.14
LIGHTS={(255,132,32):(236,52,124),(216,72,16):(172,24,88),(255,188,64):(255,150,196)}
COLORS={
    'chloris_quill':{(132,96,74):(74,40,78),(96,64,48):(50,26,58),(168,132,102):(108,62,104),(64,38,26):(34,16,42),(36,20,15):(18,8,24),(76,72,40):(60,34,66),
                     (204,172,136):(150,96,136),(112,106,60):(88,50,88),(220,196,136):(196,140,170),(156,116,52):(120,60,104),(116,80,31):(84,40,78),**LIGHTS},
    'chloris_root_link':{(88,28,64):(66,34,72),(56,16,44):(40,20,48),(128,44,88):(98,52,96),(168,124,124):(142,96,130),(176,76,120):(130,64,112)},
}
for name,colors in COLORS.items():
    base=Image.open(f'{TEX}/{name}.png').convert('RGBA'); glow=Image.open(f'{TEX}/{name}_glow.png').convert('RGBA'); a,b=base.load(),glow.load()
    for y in range(base.height):
        for x in range(base.width):
            old,shone=a[x,y],b[x,y]
            if not old[3]: continue
            a[x,y]=colors.get(old[:3],old[:3])+(old[3],)
            # 제 색으로 빛나던 곳은 새 색으로, 은은하던 곳은 은은하게 둔다.
            b[x,y]=a[x,y] if shone==old else tuple(int(v*SHINE) for v in a[x,y][:3])+(255,)
    base.save(f'{TEX}/{name}_dark.png'); glow.save(f'{TEX}/{name}_dark_glow.png')
