"""흩날리는 꽃잎 한 장. 하얗게 그려 두고 그릴 때 색을 입힌다. 실행: python3 petalbit.py <결과 폴더>"""
import sys; O=sys.argv[1]; sys.argv=[sys.argv[0],O]
from bloomlings import *
s=W('x',3); s.m.name='petal'; CM.RIM=ramp('e8e8e8 f4f4f4 ffffff'); petal(s,'p','b',(0,-4,0),(12,0,0),7,((4,0),(4,-34)),ramp('b0b0b0 c4c4c4 d4d4d4 e4e4e4 f0f0f0 fafafa ffffff'),ROUND,1.4,5.6,True,.02); s.clip('idle',1); s.mv('b',lambda t:(0,0,0)); s.save(O)
