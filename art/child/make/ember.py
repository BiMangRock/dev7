"""불꽃 새싹의 빛깔: 꽃잎 가장자리가 숯처럼 그을리고 불씨가 붙는다. 모양과 상자는 그대로다"""
import io,base64
from PIL import Image
from walkkit import vn
E=[(150,32,16),(226,78,22),(255,136,40),(255,196,90)]
im=lambda q:Image.open(io.BytesIO(base64.b64decode(q.split(',')[1]))).convert('RGBA')
def uri(i): o=io.BytesIO(); i.save(o,'PNG'); return 'data:image/png;base64,'+base64.b64encode(o.getvalue()).decode()
def skin(r,g,b): return r>200 and g>150 and b>130 and r-g<70 and r-b<80 and r>=g>=b-6   # 살빛은 그대로 둔다
def burn(t,g,cubes):
    """꽃잎(두께 없는 상자)의 끝에만 불씨와 그을음을 넣고, 나머지는 조금 따뜻하게만 물들인다"""
    T,G=im(t),im(g); P,Q=T.load(),G.load(); S=T.copy().load(); w,h=T.size; done=set(); seg=lambda n: int(n.rsplit('_',1)[1]) if '_' in n[1:] and n.rsplit('_',1)[1].isdigit() else 0
    last={}
    for c in cubes: b=c['group']; q=b.rsplit('_',1)[0] if seg(b) else b; last[q]=max(last.get(q,0),seg(b))
    for y in range(h):
        for x in range(w):
            r,gg,b,al=S[x,y]
            if al and not Q[x,y][3] and not skin(r,gg,b): P[x,y]=(min(255,int(r*.94+16)),int(gg*.88+6),int(b*.8+2),255)
    for c in cubes:
        cw,ch,d=c['size']; b=c['group']; q=b.rsplit('_',1)[0] if seg(b) else b
        if d or c['name'].startswith('face') or tuple(c['uv']) in done or min(cw,ch)<4: continue
        done.add(tuple(c['uv'])); u,v=c['uv']; end=seg(b)==last[q]
        if not end: continue
        for ox in(u,u+cw):
            a=lambda i,j: 0<=i<cw and S[ox+i,v+j][3]>0
            tipdown=sum(a(i,ch-1) for i in range(cw))<sum(a(i,0) for i in range(cw))
            for j in range(ch):
                k=(j if tipdown else ch-1-j)/max(1,ch-1)   # 1이 끝
                for i in range(cw):
                    if not a(i,j) or k<.35: continue
                    n=vn((u+i)*.6+3,(v+j)*.6); s=1 if tipdown else -1; out=j+s<0 or j+s>=ch or not a(i,j+s); side=not a(i-1,j) or not a(i+1,j); out2=j+2*s<0 or j+2*s>=ch or not a(i,j+2*s)
                    if out or side and k>.6 and n>.5: e=E[1 if n<.5 else 2 if n<.78 else 3]; P[ox+i,v+j]=e+(255,); Q[ox+i,v+j]=e+(255,)
                    elif out2 and n>.35 or side and n>.6: r,gg,b=P[ox+i,v+j][:3]; P[ox+i,v+j]=(int(r*.5+46),int(gg*.36+18),int(b*.34+14),255); Q[ox+i,v+j]=(0,0,0,0)
    return [uri(T),uri(G)]
