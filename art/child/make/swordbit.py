"""명인이 날리는 장미 검 한 자루. 자루 끝이 원점이고 칼끝은 위를 본다. 실행: python3 swordbit.py <결과 폴더>"""
import sys; O=sys.argv[1]; sys.argv=[sys.argv[0],O]
from bloomlings import *
s=W('x',3); s.m.name='rosesword'; rosesword(s,'sw','b',(0,0,0),(0,0,0)); s.clip('idle',1); s.mv('b',lambda t:(0,0,0)); s.save(O)
