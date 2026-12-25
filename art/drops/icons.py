"""드롭템 아이콘 16x16. 실행: python3 icons.py <결과 폴더>"""
import sys,os
from PIL import Image
OUT=sys.argv[1] if len(sys.argv)>1 else 'icons'; os.makedirs(OUT,exist_ok=True)
C=dict(k='140a1c',g='f8c838',G='9c600c',y='ffe880',b='ece8d6',B='a8a088',c='7df0ff',C='1c86b4',w='ffffff',r='e8443c',R='84101e',u='3f94ee',U='163a94',p='a068ff',P='40208a',n='1f8463',N='0c4030',m='6cd4a0',l='c8ff50',L='5c9c14',i='ff9ccc',I='b83c80',e='7fae66',E='2f4a28',o='ff8c24',O='a03c08',s='a5adbc',S='4a5062',t='a88650',T='5c4428',h='6cec7c',H='1c7c3c',f='fff080',F='e8a818',a='98ecf8',A='2c8cb4',x='ff6c60',X='a01428')
I={
'crown':["................",".k............k.","kbk..........kbk","kBk..k.kk.k..kBk","kBbkkbkbbkbkkbBk",".kBkbbkbbkbbkBk.",".kbgkbkbbkbkgbk.","..kggbbccbbggk..","..kygbbbbbbgyk..","..kGgkkbbkkgGk..","..kygkcbbckgyk..","..kGgbbkkbbgGk..","..kggbkbbkbggk..","...kkkbkkbkkk...",".....kkkkkk.....","................"],
'mask':["..kk........kk..",".kygk......kgyk.",".kgkrkk..kkukgk.","..k.krrkkuuk.k..",".....krruuk.....","...kkkggggkkk...","..kbrrrpwuuubk..","..kbbbbggbbbbk..","..kkkkbggbkkkk..","..kkykbrubkykk..","..kbkkrruukkbk..","..kbbbbrubbbbk..","..kkbbbbbbbbkk..","...kwkwkwkwkk...","...kbbbrubbbk...","....kkkkkkkk...."],
'eye':["...kkk....kkk...","..knmlk..klmnk..","..kwnnkkkknnwk..","...kknmnnmnkk...","...knnggggnnk...","..knnkwwwwknnk..","..kmkwlLLlwkmk..","..knkwLlklLwknk.","..knkwLlklLwknk.","..kmkwlLLlwkmk..","..knnkwwwwknnk..","...knnggggnnk...","....kknggnkk....","......kngk......","......kgnk......",".......kk......."],
'wings':["................",".kkk........kkk.","kgigkk....kkgigk","kiwiigk..kgiiwik","kgiiiik..kiiiigk",".kiiImgkkgmIiik.",".kgiImmkkmmIigk.","..kgimmggmmigk..","...kkmgyygmkk...","..kgimmggmmigk..",".kiiImkeekmIiik.",".kiwikkeekkiwik.",".kgigkkiikkgigk.","..kkk.keek.kkk..","......kiik......",".......kk......."],
'token':["....kpk..kpk....","....kppkkppk....",".....kpPPpk.....","......kggk......","....kkyyggkk....","...kyykkkkggk...","..kyykgygykggk..","..kykkgggggkkgk.","..kykkbbbbbkkgk.","..kykkbkbkbkkgk.","..kgkkbbbbbkkGk.","..kggkkbkbkkGGk.","...kggkkkkkGGk..","....kkggGGkk....","......kkkk......","................"]}
FLAME=["......kk........",".....khhk..k....","..k.khhhk.khk...",".khkhhhhhkhhk...",".khhhhhhhhhhhk..",".khhfffffffhhk..","..khffffffffhk..","..kh%%%%%%%%hk..","..kh%%%%%%%%hk..","..kh%%%%%%%%hk..","..kh%%%%%%%%hk..","..kHhhhhhhhhHk..","...kHHhhhhHHk...","....kkHHHHkk....","......kHHk......",".......kk......."]
def soul(hi,mid,lo,face,over):
    r=[q.replace('h','1').replace('f','2').replace('H','3') for q in FLAME]
    for i,q in enumerate(face): r[7+i]=r[7+i].replace('%%%%%%%%',q)
    r=[''.join({'1':mid,'2':hi,'3':lo}.get(c,c) for c in q) for q in r]
    for (x,y),q in over.items():
        for j,c in enumerate(q):
            if c!='.': r[y]=r[y][:x+j]+c+r[y][x+j+1:]
    return r
I['soul_healer']=soul('w','h','H',["wwwwwwww","wkkwwkkw","wwwkkwww","wwwwwwww"],{(4,0):"kyyyyyyk",(4,1):".kkkkkk.",(4,2):".kwhhwk.",(4,3):"kwhhhhwk",(4,4):"kwwhhwwk",(4,5):"kggggggk"})
I['soul_killer']=soul('x','r','X',["kkxxxxkk","kfkxxkkk","xxxxxxxx","kxkxkxkx"],{(3,4):"ktttttttk",(3,5):"kTkTTkTTTk",(13,6):"kk",(12,7):"kssk"[:4],(12,8):"kssk",(12,9):"krsk",(12,10):".Tk",(12,11):".Tk"})
I['soul_trident']=soul('w','f','F',["kkwwwwkk","wkkwwkkw","wwwwwwww","wwkkkkww"],{(3,0):"kk..kk..kk",(3,1):"wk..wk..wk"[:10],(3,2):"gk.kgk.kgk",(3,3):"gkkkgkkkgk",(3,4):"ggggggggggk"[:10],(3,5):"GGGuuGGGG"[:9]})
I['soul_horse']=soul('w','a','A',["wwkkwwww","wwkkwwaa","bbwwwwaa","kbkbwaaa"],{(3,1):"kk..kk...",(3,2):"akkrrkak.",(3,3):"aakrrkaak",(3,4):"aaakkaaaa"})
I['soul_chief']=soul('y','o','O',["kkyggykk","kwkggkwk","yyyggyyy","kwkwkwkw"],{(5,0):"krrrrk..",(5,1):"krggrk..",(5,2):"kkkkkk..",(2,3):"kbk",(11,3):"kbk",(2,4):"kbkssssssskbk"[:12],(2,5):"kbkSSssSSSkbk"[:12],(3,6):"kgggggggggk"[:11]})
for n,r in I.items():
    im=Image.new('RGBA',(16,16)); assert len(r)==16,n
    for y,q in enumerate(r):
        for x,c in enumerate(q[:16]):
            if c!='.' : h=C[c]; im.putpixel((x,y),tuple(int(h[i:i+2],16) for i in(0,2,4))+(255,))
    im.save(f'{OUT}/icon_{n}.png')
S=Image.new('RGBA',(10*140,140),(110,100,130,255))
for i,n in enumerate(I): q=Image.open(f'{OUT}/icon_{n}.png').resize((128,128),0); S.paste(q,(i*140+6,6),q)
S.save(f'{OUT}/_sheet.png')
