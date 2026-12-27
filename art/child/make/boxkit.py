"""상자 모델 공용 도구: 모양과 텍스처를 모아 뷰어용 json, png, Blockbench 파일로 저장한다.
좌표는 Blockbench와 같다 (Y가 위, 앞은 -Z, +X가 몸의 오른쪽, 1칸 = 1픽셀)."""
import json,base64,io,uuid,random
from PIL import Image
rgb=lambda h:tuple(int(h[i:i+2],16) for i in (1,3,5))
def ramp(s): return [rgb('#'+c) for c in s.split()]
lit=lambda c:c[:3]+(1,)                      # 어두운 곳에서도 빛나는 픽셀
GOLD=ramp('5a3308 a8691a e8a92c ffe07a'); BONE=ramp('1d1430 7d7663 9d967f d2cdb8 f4f1e4')
SKIN=ramp('22331f 36512f 4a6e3e 5f8a4e 79a563'); WOOD=ramp('21130f 3a2419 573826 7a5438')
STEEL=ramp('15161d 2c2f3c 4a5062 737b8e a5adbc dfe5ee'); LEATHER=ramp('120c0c 2a1a18 452a22 63402f 86593f a9795a')
RED=ramp('2a0710 5c0f1c 94192a c92a35 ef5a50')
SH=dict(north=0,south=0,east=0,west=-.4,up=1,down=-2)
FOLD=[0,.5,1,0,-1,-.3,.6,0,-.9,.3,1,-.6]; OFF=dict(east=0,north=3,west=5,south=2,up=0,down=0)
def cl(r,i): return r[max(0,min(len(r)-1,int(i)))]

def b64(im): b=io.BytesIO(); im.save(b,'PNG'); return 'data:image/png;base64,'+base64.b64encode(b.getvalue()).decode()

def write_bbmodel(path,name,groups,cubes,anim,tex):
    tw,th=tex.size; uid=lambda s:str(uuid.uuid5(uuid.NAMESPACE_URL,'levelzombies/'+name+'/'+s))
    pivot={g['name']:g['pivot'] for g in groups}; el=[]
    for c in cubes:
        w,h,d=c['size'];u,v=c['uv'];o=list(c['org'])
        fuv=dict(north=(u+d,v+d,u+d+w,v+d+h),east=(u,v+d,u+d,v+d+h),south=(u+2*d+w,v+d,u+2*d+2*w,v+d+h),west=(u+d+w,v+d,u+2*d+w,v+d+h),up=(u+d+w,v+d,u+d,v),down=(u+d+2*w,v,u+d+w,v+d))
        el.append({'name':c['name'],'box_uv':True,'rescale':False,'locked':False,'from':o,'to':[o[i]+c['size'][i] for i in range(3)],'autouv':0,'color':0,'inflate':c['infl'],
            'origin':list(pivot[c['group']]),'uv_offset':[u,v],'faces':{f:{'uv':list(q),'texture':0} for f,q in fuv.items()},'type':'cube','uuid':uid('cube/'+c['name'])})
    def node(g): return {'name':g['name'],'origin':list(g['pivot']),'rotation':list(g['rot']),'color':0,'uuid':uid('group/'+g['name']),'export':True,'mirror_uv':False,'isOpen':False,'locked':False,'visibility':True,'autouv':0,
        'children':[uid('cube/'+c['name']) for c in cubes if c['group']==g['name']]+[node(k) for k in groups if k['parent']==g['name']]}
    # 4.10 형식의 키프레임은 X, Y 회전과 X 위치의 부호가 반대다 (Blockbench 5.2.4에서 확인)
    SIGN=dict(rotation=(-1,-1,1),position=(-1,1,1),scale=(1,1,1))
    anims=[]
    for an,a in anim.items():
        ad={}
        for bone,tr in a['tracks'].items():
            ad[uid('group/'+bone)]={'name':bone,'type':'bone','keyframes':[{'channel':ch,'data_points':[dict(zip('xyz',(str(round(q*s,4)) for q,s in zip(k[1:],SIGN[ch]))))],
                'uuid':uid(f'key/{an}/{bone}/{ch}/{i}'),'time':k[0],'color':-1,'interpolation':'linear'} for ch,ks in tr.items() for i,k in enumerate(ks)]}
        anims.append({'uuid':uid('anim/'+an),'name':an,'loop':'loop','override':False,'length':a['length'],'snapping':24,'selected':False,'anim_time_update':'','blend_weight':'','start_delay':'','loop_delay':'','animators':ad})
    t={'path':'','name':name+'.png','folder':'','namespace':'','id':'0','width':tw,'height':th,'uv_width':tw,'uv_height':th,'particle':False,'render_mode':'default','render_sides':'auto','visible':True,'internal':True,'saved':False,'uuid':uid('tex'),'source':b64(tex)}
    json.dump({'meta':{'format_version':'4.10','model_format':'modded_entity','box_uv':True},'name':name,'model_identifier':'','modded_entity_entity_class':'','modded_entity_version':'1.17','modded_entity_flip_y':True,
        'visible_box':[4,3,1],'variable_placeholders':'','resolution':{'width':tw,'height':th},'elements':el,'outliner':[node(g) for g in groups if g['parent'] is None],'textures':[t],'animations':anims},open(path,'w'),ensure_ascii=False)

def write_view(path,groups,cubes,anim,tex,glow):
    json.dump(dict(tw=tex.width,th=tex.height,groups=groups,cubes=[{k:c[k] for k in('name','group','org','size','infl','uv')} for c in cubes],anim=anim,tex=b64(tex),glow=b64(glow)),open(path,'w'),separators=(',',':'))

def sample(ks,t):
    i=0
    while i<len(ks)-2 and t>ks[i+1][0]: i+=1
    if len(ks)==1: return list(ks[0][1:])
    a,b=ks[i],ks[i+1]; k=min(1,max(0,(t-a[0])/(b[0]-a[0])))
    if abs(b[2]-a[2])<100: k=k*k*(3-2*k)
    return [a[n]+(b[n]-a[n])*k for n in(1,2,3)]
def make_ready(act,t0,L,shake=1.6):
    """스킬 직전의 준비 자세: 0.4초 동안 자세를 잡고, 떨면서 버티다가, 발동 동작의 t0 자세로 끝난다"""
    out={}
    for bone,tr in act['tracks'].items():
        out[bone]={}
        for ch,ks in tr.items():
            v=sample(ks,t0); e=min(.4,L*.6); k=[[0,*ks[0][1:]],[round(e,3),*v]]
            if ch=='rotation' and bone in('right_arm','left_arm','head','horse_head'):
                n=int((L-e)/.12)
                for i in range(1,n): k.append([round(e+i*.12,3),v[0]+shake*(1 if i%2 else -1),v[1],v[2]])
            k.append([L,*v]); out[bone][ch]=k
    return dict(length=L,tracks=out)

class Model:
    def __init__(s,name,tw=128,th=128,seed=7):
        s.name=name;s.groups=[];s.cubes=[];s.anim={};s.tex=Image.new('RGBA',(tw,th));s.glow=Image.new('RGBA',(tw,th));s.r=random.Random(seed)
    def G(s,name,parent,pivot,rot=(0,0,0)): s.groups.append(dict(name=name,parent=parent,pivot=pivot,rot=rot))
    def C(s,name,group,org,size,paint,infl=0,share=None): s.cubes.append(dict(name=name,group=group,org=org,size=size,infl=infl,paint=paint,share=share))
    def n(s,p=.18): r=s.r.random(); return -1 if r<p/2 else 1 if r>1-p/2 else 0
    # --- 재질
    def cloth(s,rp,base=2.6,rag=0,trim=None,fold=1,seed=0):
        r=random.Random(seed);cut=[r.choice([0,0,1,2,rag]) for _ in range(40)] if rag else [0]*40
        def p(f,x,y,w,h):
            if f in('up','down'): return cl(rp,base+SH[f]*.8+s.n(.15)*.6)
            o=OFF[f];dep=h-1-y;c=cut[(x+o*3)%40]
            if dep<c: return None
            if trim and dep==c+(1 if rag else 0): return cl(trim,2 if f=='north' else 1.5)
            if rag and dep==c: return rp[0]
            return cl(rp,base+FOLD[(x+o+seed)%12]*fold*(.45+.55*y/max(1,h-1))+SH[f]+.5-y/max(1,h-1)+s.n(.12)*.5)
        return p
    def plain(s,rp,base,var=.3): return lambda f,x,y,w,h: cl(rp,base+SH[f]*.7+s.n(var)-(.8 if y==h-1 and h>2 else 0))
    def plate(s,rp,base,rim=None,rivet=True):
        def p(f,x,y,w,h):
            if rim and f not in('up','down') and y==h-1: return cl(rim,2-(f=='west')*.6+(x%4==1)*.8)
            i=base+SH[f]*.8+(1 if y==0 else 0)-(1 if y==h-1 else 0)+(.6 if x in(1,2) and w>4 else 0)-(.6 if x==w-1 else 0)+s.n(.08)*.6
            if rivet and w>4 and h>4 and x in(1,w-2) and y==1: i=base+2
            return cl(rp,i)
        return p
    def bar(s,rp,base,step=7): return lambda f,x,y,w,h: cl(rp,base+SH[f]*.5+(-1 if (max(x,y))%step==3 else 1 if max(x,y)%step==4 else 0)+s.n(.2)*.5)
    def gem(s,rp): return lambda f,x,y,w,h: lit(cl(rp,2.6 if 0<x<w-1 and 0<y<h-1 else 1+(x+y)%2+(f=='up')*.5))
    def on(s,base,face,rows,pal,ox=0,oy=0):
        """base 재질 위의 한 면에 픽셀 그림을 얹는다"""
        def p(f,x,y,w,h):
            if f==face and 0<=y-oy<len(rows) and 0<=x-ox<len(rows[0]):
                k=rows[y-oy][x-ox]
                if k=='_': return None
                if k!='.': return pal[k]
            return base(f,x,y,w,h)
        return p
    # --- 저장
    def save(s,out):
        tw,th=s.tex.size;x=y=row=0;seen={}
        for c in sorted(s.cubes,key=lambda c:-(c['size'][1]+c['size'][2])):
            k=c['share'] and (c['share'],c['size'])
            if k in seen and k: c['uv']=seen[k];continue
            w,h,d=c['size'];W=2*(w+d);H=h+d
            if c.get('fixed'): c['uv']=c['fixed'];y=max(y,c['uv'][1]+H)
            else:
                if x+W>tw:x=0;y+=row;row=0
                assert y+H<=th,('텍스처가 가득 참',s.name,c['name'])
                c['uv']=(x,y);x+=W;row=max(row,H)
            if k: seen[k]=c['uv']
            u,v=c['uv']
            for f,(a,b,fw,fh) in dict(east=(u,v+d,d,h),north=(u+d,v+d,w,h),west=(u+d+w,v+d,d,h),south=(u+2*d+w,v+d,w,h),up=(u+d,v,w,d),down=(u+d+w,v,w,d)).items():
                for j in range(fh):
                    for i in range(fw):
                        q=c['paint'](f,i,j,fw,fh)
                        if q is None: continue
                        s.tex.putpixel((a+i,b+j),q[:3]+(255,))
                        if len(q)==4: s.glow.putpixel((a+i,b+j),q[:3]+(255,))
                        if len(q)==5: s.glow.putpixel((a+i,b+j),tuple(int(v*q[4]) for v in q[:3])+(255,))  # 은은하게만 빛나는 픽셀
        th=64 if y+row<=64 else 128 if y+row<=128 else th; s.tex=s.tex.crop((0,0,tw,th)); s.glow=s.glow.crop((0,0,tw,th))
        s.tex.save(f'{out}/{s.name}.png');s.glow.save(f'{out}/{s.name}_glow.png')
        write_bbmodel(f'{out}/{s.name}.bbmodel',s.name,s.groups,s.cubes,s.anim,s.tex)
        write_view(f'{out}/{s.name}.json',s.groups,s.cubes,s.anim,s.tex,s.glow)
        print(s.name,len(s.cubes),'cubes',len(s.groups),'groups, texture rows used',y+row)
