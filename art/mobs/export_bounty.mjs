// 포졸, 현상수배 게시판, 전설의 왕관을 두 버전의 mob_models와 그림으로 내보낸다: node art/mobs/export_bounty.mjs
import fs from 'node:fs';
import path from 'node:path';
import zlib from 'node:zlib';
import {fileURLToPath} from 'node:url';

const {min,max,floor,round,sin,cos,PI,abs}=Math,clamp=(v,a,b)=>max(a,min(b,v));
const dice=(a,b=0)=>{const x=sin(a*127.1+b*311.7+7.3)*43758.5453;return x-floor(x)};
// ---- 색칠 ----
const hx=c=>[1,3,5].map(i=>parseInt(c.slice(i,i+2),16)),mul=(c,k)=>'rgb('+hx(c).map(v=>clamp(round(v*k),0,255)).join()+')';
/** 천: 세로 주름, 가죽: 얼룩, 쇠: 위쪽이 밝다 */
const cloth=(c,o={})=>(x,y,w,h,f)=>{if(o.at){const r=o.at(x,y,w,h,f);if(r)return r[0]==='#'?mul(r,.94+dice(x*3+f,y)*.12):r}const k=f===2?1.12:f===3?.6:.9+dice(floor(x/1.5)*5.1+f*9+(o.s||0))*.2+(dice(x+f*3,y*7)-.5)*.08-(y/h)*.14-(y===h-1?.16:0)+(y===0?.08:0);return mul(c,k)};
const hide=(c,o={})=>(x,y,w,h,f)=>{if(o.at){const r=o.at(x,y,w,h,f);if(r)return r[0]==='#'?mul(r,.94+dice(x*3+f,y)*.12):r}const e=(x===0||y===0||x===w-1||y===h-1);return mul(c,(f===2?1.1:f===3?.6:.98)+(dice(floor(x/2)+f*5,floor(y/2)+3)-.5)*.2+(dice(x,y+f)-.5)*.08-(e?.14:0))};
const metal=c=>(x,y,w,h,f)=>mul(c,(f===2?1.25:f===3?.6:1.12-y/h*.4)+(dice(x+f,y)-.5)*.12);
const flat=c=>()=>c;
const wood=c=>(x,y,w,h,f)=>{const l=w>h?y:x;return mul(c,.88+dice(l*3+f*5)*.2+(dice(x,y)-.5)*.1)};
const SK='#c08a6b';
/** 얼굴 앞: 16x20 */
const face=o=>(x,y,w,h,f)=>{let k=(f===2?1.05:f===3?.7:.98)+(dice(x+f*4,y)-.5)*.07-(y>15?.05:0);if(o.hair&&(f===4||f<2)&&(y<(f===4?14:11)||f<2&&x*(f?-1:1)+(f?0:0)>99))return mul(o.hair,.85+dice(x*2,f)*.3);
 if(f!==5)return mul(SK,k);const m=x<8?x:15-x;
 if(o.patch&&x>8&&y>7&&y<13&&x<15)return mul('#231a18',1+(dice(x,y)-.5)*.3);if(o.patch&&(y===abs(x-20)-6||y===round(6+(15-x)*-.1)&&x<9&&y===6))return'#231a18';
 if(y>=7&&y<=8&&m>=2&&m<=6&&!(y===7&&m===6))return mul(o.brow||'#3b2618',.9+dice(x,y)*.3);
 if(y>=9&&y<=11&&m>=2&&m<=5)return m<=3?'#f4efe6':y===9?mul(o.eye||'#3f7d52',.7):o.eye||'#3f7d52';
 if(y===12&&m>=2&&m<=5)return mul(SK,.8);
 if(o.scar&&x===4&&y>5&&y<16||o.scar&&x===5&&y===13)return'#8f4a3c';
 if(o.stub&&(y>14||y>12&&m<2))k-=dice(x*3,y)*.2;
 if(y===16&&m>=5)return mul('#7a4536',1);return mul(SK,k)};

const paper=(k=0)=>(x,y,w,h,f)=>{if(f!==5&&f!==4)return'#cdb684';if(f===4)return mul('#d9c592',.95+dice(x,y)*.1);if(y>1&&y<4&&x>1&&x<w-2)return x%3===2?'#e4d2a0':'#a3271d';const cx=w/2,fy=h*.5;if(abs(x+.5-cx)<w*.27&&abs(y-fy)<h*.2){const u=abs(x+.5-cx),t=y-fy;if(t>-2&&t<=0&&u>=1&&u<=2.6)return'#1c1410';if(t>1&&t<=2.4&&u<2)return'#1c1410';return mul('#5f8f4a',.85+dice(x+k,y)*.3)}if(y>=h-4&&y<h-1&&x>2&&x<w-3)return dice(x,k)>.3?'#c99a2e':'#ead7a8';return mul('#ead7a8',.93+dice(x,y+k)*.1-(x===0||y===h-1?.12:0))};
const lantern=(a,n,x,y,z)=>{a.box(n,x-3,y+7,z-3,6,1.6,6,metal('#4a4640'));a.box(n,x-1.5,y+8.6,z-1.5,3,1.4,3,metal('#4a4640'));a.box(n,x-3,y-1.6,z-3,6,1.6,6,metal('#4a4640'));a.box(n,x-2,y,z-2,4,7,4,flat('#fff'),'#ffc65a');for(const[i,j]of[[-2.8,-2.8],[1.8,-2.8],[-2.8,1.8],[1.8,1.8]])a.box(n,x+i,y,z+j,1,7,1,metal('#5a554c'))};
/** 함께 쓰는 몸. 키 68칸, 얼굴은 -z쪽 */
const base=(a,o)=>{a.bone('root',null,0,0,0);a.bone('body','root',0,24,0);a.bone('head','body',0,48,0);for(const[s,k]of[['r',-1],['l',1]]){a.bone('leg_'+s,'root',k*4,24,0);a.box('leg_'+s,k*4-3.8,8,-4,7.6,16,8,cloth(o.legs,{s:k}));a.box('leg_'+s,k*4-4,0,-5,8,10,9.4,hide(o.boot,{at:(x,y,w,h,f)=>f!==2&&f!==3&&(y===0||y===1)?o.cuff||'#7a5534':y>=h-1?'#1a120d':0}));
  a.bone('arm_'+s,'body',k*11,46,0);a.bone('fore_'+s,'arm_'+s,k*12,36,0);a.box('arm_'+s,k*12-4,35,-4,8,12.5,8,o.sleeve);a.box('fore_'+s,k*12-3.8,27,-3.8,7.6,9.5,7.6,o.fore||o.sleeve);a.box('fore_'+s,k*12-3.4,22.5,-3.4,6.8,5,6.8,o.glove||hide(SK))}
 a.box('body',-8,24,-5.5,16,24,11,o.torso);a.box('head',-8,48,-8,16,20,16,face(o.face));a.box('head',-2,51,-11.6,4,8,4,hide('#b57f60'))};

const constable=a=>{const NA='#27365e',WH='#ece6d8';base(a,{legs:WH,boot:'#26221f',cuff:'#ece6d8',sleeve:cloth(WH,{s:2}),fore:cloth(WH,{at:(x,y,w,h)=>y>h-3?'#27365e':0}),glove:hide(SK),torso:cloth(NA,{at:(x,y,w,h,f)=>{if(y>15&&y<20)return y===16||y===19?'#8c1f1a':'#c8342a';if(f!==5)return 0;const c=7.5-y*.55;if(abs(x-7.5)<c)return abs(x-7.5)>c-1.6?'#fffaf0':WH;return x===7||x===8?'#1a2647':0}}),face:{hair:'#1d1816',brow:'#1d1816',eye:'#3a2a20'}});
 // 쾌자 자락 (앞 둘, 뒤 하나)
 for(const k of[-1,1]){a.bone('flap'+k,'body',k*5,31,-5.6,5,0,k*3);a.box('flap'+k,k>0?.8:-8.6,7,-6.8,7.8,24,1.4,cloth(NA,{s:k,at:(x,y,w,h)=>y>h-3?'#c8342a':x===(k>0?0:7)?'#1a2647':0}));a.box('body',k>0?7.6:-9,9,-5.4,1.4,22,10.8,cloth(NA,{at:(x,y,w,h)=>y>h-3?'#c8342a':0}));a.box('arm_'+(k>0?'l':'r'),k*12-4.5,43,-4.6,9,5,9.2,cloth(NA,{at:(x,y,w,h,f)=>f!==2&&y>h-2?'#c8342a':0}));a.box('leg_'+(k>0?'l':'r'),k*4-4.1,9,-4.4,8.2,3,8.8,cloth('#27365e'))}
 a.bone('tail','body',0,31,5.4,-6);a.box('tail',-8.6,7,5,17.2,24,1.4,cloth(NA,{at:(x,y,w,h)=>y>h-3?'#c8342a':abs(x-8)<1?'#1a2647':0}));
 // 띠 매듭
 a.box('body',-3,28,-7.4,6,4.4,2,cloth('#c8342a'));a.bone('kn','body',0,29,-8);a.box('kn',-4,14,-8.4,2.8,15,1,cloth('#c8342a'));a.box('kn',.8,16,-8.4,2.8,13,1,cloth('#c8342a'));
 // 상투 그림자와 수염
 a.box('head',-3,46.6,-9,6,5,2,cloth('#1d1816'));for(const k of[-1,1])a.box('head',k>0?2:-6,51,-8.9,4,1.4,1.2,cloth('#1d1816'));
 // 전립
 a.bone('hat','head',0,66,0,-4);const FE='#1c1a1d';a.box('hat',-15,64,-10,30,1.8,20,hide(FE));a.box('hat',-10,64,-15,20,1.8,30,hide(FE));a.box('hat',-13,64.05,-13,26,1.75,26,hide(FE));a.box('hat',-8.4,65,-8.4,16.8,6,16.8,hide('#242127',{at:(x,y,w,h,f)=>f!==2&&f!==3&&y>3?'#d8a437':0}));a.box('hat',-6.4,71,-6.4,12.8,4,12.8,hide('#242127'));a.box('hat',-1.6,75,-1.6,3.2,3,3.2,metal('#ffd34f'));
 a.bone('tas','hat',0,77,0,0,0,0);a.box('tas',-1,77,-1,2,3,2,cloth('#c8342a'));a.bone('tas2','tas',0,79.6,0,0,0,-68);for(let i=0;i<5;i++)a.box('tas2',-2.4+(i%3)*1.6,79.6,-2.4+i,1.8,17-i%2*3,1.6,cloth(i%2?'#e2493c':'#b3231a',{s:i}));a.box('hat',5,67,-9.6,1,9,3.2,(x,y,w,h,f)=>f<2?mul(y<4?'#3f8fb0':'#2f7a4c',.9+dice(x,y)*.3):'#2f7a4c');
 // 갓끈
 for(const k of[-1,1]){a.box('head',k>0?8:-9,50,-3,1,15,1.6,flat('#d8a437'));for(let i=0;i<4;i++)a.box('head',k>0?7.8:-9.2,52+i*3.4,-3.3,1.4,1.6,2.2,flat(i%2?'#c8342a':'#ffd34f'))}
 // 육모방망이와 마패
 a.bone('bat','fore_r',-12,25,0,-62);a.box('bat',-13.7,10,-1.7,3.4,34,3.4,(x,y,w,h,f)=>f===2||f===3?'#5e1c14':y%11===3?'#ffd34f':mul('#8c2a1d',.85+x*.12+dice(x,y)*.1));a.box('bat',-13.2,8,-1.2,2.4,2,2.4,metal('#ffd34f'));a.box('bat',-12.6,2,-.6,1.2,6,1.2,cloth('#3f5fa8'));
 a.bone('tok','body',7,28,-7,0,0,0);a.box('tok',6.6,22,-7.6,1,6,1,flat('#c8342a'));a.box('tok',3.6,15,-7.8,7,7,1.2,(x,y,w,h,f)=>f===5&&(x===0||x===6)&&(y===0||y===6)?null:f===5&&x>1&&x<5&&y>1&&y<5?'#8a5f14':mul('#e0ac3a',1.1-y*.04));
 a.bone('note','fore_l',12,24,-4);a.box('note',4,11,-5.6,16,20,.8,paper(9))};

const board=a=>{a.bone('b',null,0,0,0);const w=wood('#6b4424'),l=wood('#8a5a30');for(const k of[-1,1]){a.box('b',k*29-3,0,-3,6,74,6,w);a.box('b',k*29-4,0,-4,8,5,8,(x,y,p,h,f)=>mul('#7d7f82',.85+dice(floor(x/3),floor(y/2)+f)*.3))}
 for(let i=0;i<5;i++)a.box('b',-26,24+i*8.6,-1.5+(i%2)*.4,52,8.2,2.6,l);a.box('b',-28,21.6,-2.6,56,3,5,w);a.box('b',-28,66.8,-2.6,56,3,5,w);
 const tile=(x,y,w,h,f)=>f===2?mul(['#8e3a2a','#7f3324','#9a4433'][floor(x/8+floor(y/5)*.5)%3],y%5===4?.7:1):'#4a2d17';
 a.bone('rf','b',0,79,0,28);a.box('rf',-35,77.5,-15,70,2.6,16,tile);a.bone('rb','b',0,79,0,-28);a.box('rb',-35,77.5,-1,70,2.6,16,tile);a.box('b',-36,78,-1.6,72,3,3.2,w);
 [[-23,44,2],[-6,45,-3],[10,43,1],[-19,25.5,-2],[3,24.6,3]].forEach(([x,y,r],i)=>{const W=i>2?13:14,H=i>2?16:20;a.bone('p'+i,'b',x+W/2,y+H,-3,0,0,r);a.box('p'+i,x,y,-3+(i%2)*.3,W,H,.7,paper(i*7));a.box('p'+i,x+W/2-1,y+H-2.4,-4.2,2,2,1.6,metal('#7f8790'))});
 a.box('b',24,62,-12,1.6,1.6,10,metal('#4a4640'));a.box('b',24.4,58.6,-11.6,.8,4,.8,metal('#4a4640'));lantern(a,'b',24.8,48.6,-11.2)};

/** 발밑이 0이고 몹의 머리에 맞는 크기 */
const crown=a=>{a.bone('root',null,0,0,0);const g=(x,y,w,h,f)=>mul('#ffcf3c',(f===2?1.15:f===3?.7:1.05-y*.12)+(dice(x+f,y)-.5)*.14);
 for(const[x,z,w,d]of[[-5,-5,10,1],[-5,4,10,1],[-5,-4,1,8],[4,-4,1,8]])a.box('root',x,0,z,w,3,d,g);
 for(const[x,z]of[[-5,-5],[-1,-5],[4,-5],[-5,4],[-1,4],[4,4],[-5,-1],[4,-1]])a.box('root',x,3,z,abs(x)===1&&abs(z)>3?2:1,2,abs(z)===1?2:1,g);
 a.box('root',-1,1,-5.4,2,2,1,flat('#e8402a'));for(const x of[-5.4,4.4])a.box('root',x,1,-1,1,2,2,flat('#3f8fd8'))};

function build(def,wide){const groups=[],cubes=[],jobs=[];let ax=0,ay=0,row=0;
 def({bone(name,parent,x,y,z,rx=0,ry=0,rz=0){groups.push({name,parent:parent||null,pivot:[x,y,z],rot:[rx,ry,rz]})},
  // 그림은 칸 단위라서 크기를 반올림하고, 달라진 만큼 부풀리거나 줄인다.
  box(group,x,y,z,w,h,d,paint,lit){const size=[w,h,d].map(v=>max(1,round(v))),real=[w,h,d],least=real.indexOf(min(...real)),infl=round((real[least]-size[least])*50)/100;
   const [W,H,Z]=size,a=2*(W+Z),b=H+Z;if(ax+a>wide){ax=0;ay+=row;row=0}const u=ax,v=ay;ax+=a;row=max(row,b);
   cubes.push({name:group+cubes.length,group,org:[x,y,z].map((p,i)=>round((p+(real[i]-size[i])/2)*1000)/1000),size,infl,uv:[u,v]});
   [[u,v+Z,Z,H],[u+Z+W,v+Z,Z,H],[u+Z,v,W,Z],[u+Z+W,v,W,Z],[u+2*Z+W,v+Z,W,H],[u+Z,v+Z,W,H]].forEach((r,f)=>jobs.push({r,f,paint,lit}))}});
 let tall=16;while(tall<ay+row)tall*=2;const skin=Buffer.alloc(wide*tall*4),glow=Buffer.alloc(wide*tall*4);
 const rgb=c=>c[0]==='#'?(c.length===4?[1,2,3].map(i=>parseInt(c[i]+c[i],16)):hx(c)):c.match(/\d+/g).map(Number);
 for(const{r:[x,y,w,h],f,paint,lit}of jobs)for(let j=0;j<h;j++)for(let i=0;i<w;i++){const c=lit||paint(i,j,w,h,f);if(!c)continue;const at=((y+j)*wide+x+i)*4;skin.set([...rgb(c),255],at);if(lit)glow.set([...rgb(c),255],at)}
 return{model:{tw:wide,th:tall,groups,cubes,anim:{}},skin,glow,wide,tall}}

// ---- 동작 ----
function keep(length,step,pose){const tracks={};for(let i=0;i<=round(length/step);i++){const t=i*step,now=pose(t/length*2*PI);for(const[b,[kind,...v]]of Object.entries(now))((tracks[b]??={})[kind]??=[]).push([round(t*1000)/1000,...v.map(x=>round(x*100)/100)])}return{length,linear:true,tracks}}
const legs=(p,k)=>({leg_r:['rotation',sin(p)*k,0,0],leg_l:['rotation',-sin(p)*k,0,0]});
const calm=p=>({body:['position',0,sin(p*2)*.25,0],arm_r:['rotation',8+sin(p*2)*2,0,-5],fore_r:['rotation',26+sin(p*2)*2,0,0],arm_l:['rotation',18,-6,0],fore_l:['rotation',38,0,0],note:['rotation',-48,6,0],
 tail:['rotation',-2-sin(p*2)*2,0,0],flap1:['rotation',2+sin(p*2),0,0],'flap-1':['rotation',2+sin(p*2),0,0],kn:['rotation',0,0,sin(p)*3],tas2:['rotation',0,0,sin(p*2)*7],tok:['rotation',0,0,sin(p*2)*5]});
const walk=p=>({...legs(p,30),body:['position',0,abs(sin(p))*.8,0],arm_r:['rotation',-sin(p)*22+6,0,-5],arm_l:['rotation',sin(p)*22+6,0,4],flap1:['rotation',max(0,-sin(p))*26+3,0,0],'flap-1':['rotation',max(0,sin(p))*26+3,0,0],tail:['rotation',-abs(sin(p))*14-4,0,0],kn:['rotation',0,0,sin(p)*8],tas2:['rotation',sin(p*2)*4,0,sin(p*2)*9],tok:['rotation',sin(p*2)*8,0,0]});
const present=p=>({arm_l:['rotation',80+sin(p)*1.5,-6,0],fore_l:['rotation',4,0,0],note:['rotation',-76,16,0]});

// ---- 저장 ----
const crc=b=>{let c=~0;for(const x of b){c^=x;for(let k=0;k<8;k++)c=c>>>1^(c&1?0xEDB88320:0)}return~c>>>0};
const chunk=(n,d)=>{const b=Buffer.concat([Buffer.from(n),d]),o=Buffer.alloc(b.length+8);o.writeUInt32BE(d.length);b.copy(o,4);o.writeUInt32BE(crc(b),b.length+4);return o};
const png=(w,h,px)=>{const head=Buffer.alloc(13);head.writeUInt32BE(w);head.writeUInt32BE(h,4);head.set([8,6],8);const raw=Buffer.alloc(h*(w*4+1));for(let y=0;y<h;y++)px.copy(raw,y*(w*4+1)+1,y*w*4,(y+1)*w*4);return Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),chunk('IHDR',head),chunk('IDAT',zlib.deflateSync(raw,{level:9})),chunk('IEND',Buffer.alloc(0))])};
const home=path.join(path.dirname(fileURLToPath(import.meta.url)),'../..');
export function save(file,w,h,px){for(const v of['1.18.2','1.20.1']){const to=path.join(home,v,'src/main/resources/assets/levelzombies',file);fs.mkdirSync(path.dirname(to),{recursive:true});fs.writeFileSync(to,px?png(w,h,px):w)}}
const man=build(constable,256);man.model.anim={idle:keep(6,.25,calm),walk:keep(1,1/16,walk),show:keep(4,.25,present)};
for(const[name,made]of Object.entries({bounty_constable:man,bounty_board:build(board,256),bounty_crown:build(crown,64)})){save(`mob_models/${name}.json`,JSON.stringify(made.model));save(`textures/entity/${name}.png`,made.wide,made.tall,made.skin);save(`textures/entity/${name}_glow.png`,made.wide,made.tall,made.glow);console.log(name,made.model.cubes.length,made.wide,made.tall)}

// 땅에 찍히는 금빛 발자국과 전단의 종이
const step=Buffer.alloc(16*16*4),put=(b,w,x,y,c,a=255)=>b.set([...hx(c),a],(y*w+x)*4);
['................','.....#####......','....#######.....','....#######.....','....#######.....','....#######.....','.....######.....','.....#####......','.....#####......','................','.....#####......','.....#####......','.....#####......','......###.......','................','................'].forEach((l,y)=>[...l].forEach((c,x)=>{if(c==='#')put(step,16,x,y,'#ffd23e',235);else{put(step,16,x,y,'#ff9a1a',max(0,70-9*Math.hypot(x-7,y-7)))}}));
save('textures/gui/bounty_step.png',16,16,step);
const sheet=Buffer.alloc(136*168*4);for(let y=0;y<168;y++)for(let x=0;x<136;x++){const e=min(x,y,135-x,167-y),rag=1+floor(dice(floor(x/3)+floor(y/3)*7,e<2?1:2)*3);if(e<rag)continue;const stain=dice(floor(x/22),floor(y/26))*.07;put(sheet,136,x,y,'#ead7a8');const k=.95+(dice(x,y)-.5)*.05-stain-(e<rag+2?.22:e<10?.07:0)-(abs(y-84)<1?.05:0);sheet.set(hx('#ead7a8').map(v=>clamp(round(v*k),0,255)),(y*136+x)*4)}
save('textures/gui/bounty_paper.png',136,168,sheet);

// 게시판 아이템 그림
const icon=Buffer.alloc(16*16*4);const legend={r:'#8e3a2a',R:'#a94b37',w:'#6b4424',W:'#8a5a30',p:'#ead7a8',k:'#5f8f4a',x:'#a3271d',g:'#c99a2e',y:'#ffc65a',m:'#4a4640'};
['....RRRRRRRR....','..RRrRrRrRrRRR..','.RrRrRrRrRrRrRr.','.rrrrrrrrrrrrrr.','..wWWWWWWWWWWw..','..wpppWpppWppw..','..wxxxWxxxWxxw..','..wkkpWpkkWkkw..','..wkkpWpkkWkkwm.','..wgppWppgWpgwy.','..wWWWWWWWWWWwy.','..wWWWWWWWWWWwm.','..wwwwwwwwwwww..','..w..........w..','..w..........w..','.mmm........mmm.']
 .forEach((l,y)=>[...l].forEach((c,x)=>{if(legend[c])put(icon,16,x,y,legend[c])}));
save('textures/item/wanted_board.png',16,16,icon);
