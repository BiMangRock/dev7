// 낚시꾼과 보물 좀비를 두 버전의 mob_models, 그림, 죽을 때 부서지는 조각으로 내보낸다: node art/mobs/export_fisher_treasure.mjs
import fs from 'node:fs';
import path from 'node:path';
import {fileURLToPath} from 'node:url';

const {min,max,floor,round,ceil,sin,cos,PI,abs}=Math,TAU=PI*2,DEG=180/PI,clamp=v=>max(0,min(1,v)),mix=(a,b,k)=>a+(b-a)*k,ramp=(a,b,t)=>{const k=clamp((t-a)/(b-a));return k*k*(3-2*k)};
const here=path.dirname(fileURLToPath(import.meta.url)),DATA=JSON.parse(fs.readFileSync(path.join(here,'fisher_treasure.json')));
const save=(file,data)=>{for(const v of ['1.18.2','1.20.1']){const to=path.join(here,'../..',v,'src/main/resources/assets/levelzombies',file);fs.mkdirSync(path.dirname(to),{recursive:true});fs.writeFileSync(to,data)}};

// ---- 자세: 뼈마다 더할 회전(라디안). [x, y, z, 크기], 자리는 at_뼈 ----
function fishPose(t,o={}){const p={right_arm:[o.a??1.12,o.yaw||0,o.out??.1],left_arm:[o.l??.6,0,o.lo??-.72],head:[(o.nod||0)+.04*sin(t*PI),(o.turn||0)+.08*sin(t*PI/2),0],right_leg:[o.leg||0,0,0],left_leg:[-(o.leg||0),0,0]},b=o.bend??.05+.02*sin(t*PI);
 for(let i=0;i<6;i++)p['rod'+i]=[-b*(.45+i*.22),0,o.side||0];p.reel=[o.reel||0,0,0];
 for(let i=0;i<9;i++){p['kelp'+i]=[.07*sin(t*PI+i*.9),0,.05*cos(t*PI+i)];p['kelq'+i]=[.12*sin(t*PI+i*.9-1),0,.07*cos(t*PI+i-1)]}
 for(let i=0;i<10;i++)p['hem'+i]=[.05*sin(t*PI+i*1.3),0,.05*cos(t*PI+i)];for(const i of [0,1])p['tail'+i]=[0,0,.12*sin(t*TAU+i*2)];
 p.m3lamp=[.05*sin(t*PI),0,.06*cos(t*PI)];if(o.lean)p.root=[-o.lean,0,0];return p}
function goldPose(t,lv,o={}){const r=o.run??1,f=t*TAU*1.5,s=sin(f),p={right_leg:[1*s*r,0,.06],left_leg:[-1*s*r,0,-.06],body:[.06*sin(f*2)*r,.1*s*r,.05*s*r],head:[.12*sin(f*2+.5)*r+.1,(o.turn??.45*sin(t*PI/2)),.08*s*r],jaw:[-.12-.12*sin(f*2)*r,0,0]};
 const up=o.arms??r;p.right_arm=lv>4?[mix(.9,1.5,up)+.22*sin(f+.6)*r,0,.28+.12*s*r]:[mix(.4,2.6,up)+.35*sin(f+.6)*r,0,mix(.3,-.62,up)+.2*s*r];p.left_arm=[mix(.4,2.6,up)-.35*sin(f+.6)*r,0,mix(-.3,.62,up)+.2*s*r];if(lv>2&&!o.bare)p.left_arm=[mix(.4,1.25,up)-.3*sin(f+.6)*r,0,-.75-.12*s*r];
 p[lv<3?'hat1':lv<5?'hat3':'hat5']=[.1*sin(f*2+1)*r,0,.07*s*r];
 for(const i of [0,1]){p['knot'+i]=[.5*sin(f*2+i)*r,0,.3*s*r];p['ear'+i]=[.12*sin(f*2+i)*r,0,(i?-1:1)*.12*sin(f*2)*r];p['purse'+i]=[.35*sin(f*2+i*2)*r,0,.2*s*r];p['cape'+i]=[.16*sin(f+i*2)*r-.14*r,0,(i?1:-1)*(.12+.1*sin(f*2)*r)];for(let j=0;j<3;j++)p['coat'+i+j]=[(.22*sin(f*2+j)-.16)*r,0,.08*s*r]}p.keys=[.4*sin(f*2+2)*r,0,.3*s*r];
 const bag=lv<3?'sack':lv<5?'chestW':'chestG';p[bag]=[.05*sin(f*2)*r,0,.05*s*r,o.bare?.01:1];if(o.bare)p.m3flask=[0,0,0,.01];const lid=[o.lid??1.5+.16*sin(f*2+.8)*r,0,0];p.lidW=lid;p.lidG=lid;
 p.root=[-(o.lean??.16*r),0,.03*s*r,o.s??1];p.at_root=[0,(o.y||0)+abs(s)*1.8*r,-(o.z||0)];return p}

// ---- 동작 ----
/** 처음부터 끝까지 자세를 촘촘히 적는다. keep이 있으면 그 뼈만 적는다. */
function clip(groups,length,pose,{step=1/20,keep}={}){const tracks={},n=max(1,round(length/step)),put=(b,k,t,v)=>{((tracks[b]??={})[k]??=[]).push([round(t*1000)/1000,...v.map(x=>round(x*100)/100)])};
 for(let i=0;i<=n;i++){const t=length*i/n,now=pose(t);for(const [b,v] of Object.entries(now)){const at=b.startsWith('at_'),bone=at?b.slice(3):b;if(!groups.has(bone)||keep&&!keep.test(bone))continue;if(at)put(bone,'position',t,v);else{put(bone,'rotation',t,v.slice(0,3).map(x=>x*DEG));if(v.length>3)put(bone,'scale',t,[v[3],v[3],v[3]])}}}
 // 처음부터 끝까지 그대로인 것은 하나만 적는다.
 for(const track of Object.values(tracks))for(const [k,keys] of Object.entries(track))if(keys.every(a=>a.every((x,i)=>!i||x===keys[0][i]))){if(k==='scale'&&keys[0][1]===1||k==='position'&&keys[0].every(x=>!x))delete track[k];else track[k]=[keys[0]]}
 return {length,linear:true,tracks}}

const stop=/^(root|right_leg|left_leg|body|head|right_arm|left_arm|kelp\d|kelq\d|hem\d|tail\d)$/;
/** 걸음: 노를 젓듯 느릿느릿 걷는다. */
const fishWalk=t=>{const w=t*TAU,s=sin(w),p=fishPose(t*2,{leg:.56*s,a:1.25+.08*sin(w*2),out:.14,l:.6-.35*s,turn:0});p.body=[.05+.03*sin(w*2),.08*s,.05*s];p.head=[.06*sin(w*2),0,-.05*s];p.at_root=[0,abs(s)*.7,0];for(let i=0;i<9;i++){p['kelp'+i][0]+=.12*sin(w*2+i)-.1;p['kelq'+i][0]+=.1*sin(w*2+i-1)}for(let i=0;i<10;i++)p['hem'+i][0]+=.12*sin(w*2+i*1.3);return p};
/** 0.9초에 바늘이 떠난다. */
const cast=t=>{const back=ramp(0,.6,t)*(1-ramp(.76,.92,t)),fwd=ramp(.84,.95,t)*(1-ramp(1.25,1.7,t));return fishPose(t,{a:1.12+1.5*back-.3*fwd,bend:.05-.13*back+.1*fwd,l:.7+.5*back,out:.12,lean:-.12*back+.12*fwd,leg:.22*(back+fwd)})};
/** 0초에 걸리고, 0.3초부터 잡아당겨 1초에 발밑까지 오고, 1.2초에 뜰채로 때린다. */
const haul=t=>{const ten=ramp(0,.12,t)*(1-ramp(.9,1.05,t)),yk=ramp(.26,.5,t)*(1-ramp(1,1.4,t)),up=ramp(.85,1.1,t)*(1-ramp(1.14,1.22,t)),hit=ramp(1.14,1.24,t)*(1-ramp(1.45,1.9,t));
 return fishPose(t,{a:1.12+.85*yk+.25*ten+.03*ten*sin(t*60),bend:.05+.18*ten,reel:t<1?t*26:26,l:.8+1.7*up-.2*hit,lo:-.72+.3*hit,lean:-.18*ten+.16*hit,leg:.28*ten})};
/** 줄이 끊어져 뒤로 넘어졌다가 일어난다. */
const fall=t=>{const f=ramp(0,.32,t)*(1-ramp(1.75,2.2,t)),k=sin(t*20)*.05*f;const p=fishPose(t,{a:1.7+1*f+k,l:.8+1.5*f,lo:-.72-.4*f,leg:.35*f,bend:.05-.06*f*sin(t*18),lean:-1.28*f});p.right_leg=[.5*f+k*3,0,.12*f];p.left_leg=[.25*f-k*3,0,-.12*f];p.at_root=[0,1.6*f,0];return p};
/** 0.4초에 상자를 내려놓고, 1초에 뛰어올라, 1.8초에 상자 속으로 들어간다. 상자는 장면이 따로 그린다. */
const escape=lv=>t=>{const down=ramp(0,.25,t)*(1-ramp(.45,.8,t)),u=clamp((t-1)/.8),air=t>1?1:0,s=u>.6?mix(1,.3,(u-.6)/.4):1;return goldPose(t*1.4,lv,{run:air*.8,arms:t<.1?1:air?1:.3+.3*sin(t*9),bare:t>.4,turn:t<1?.5*sin(t*9):0,lean:.5*down+.1*air,y:sin(u*PI)*22+u*7,z:13*u,s:t>1.79?.01:s})};

/** 몸이 다리에서 갈라지고, 머리와 팔이 가슴을 따라 움직이게 다시 엮는다. */
function build(src,has){const m=DATA.models[src],groups=[{name:'root',parent:null,pivot:[0,0,0],rot:[0,0,0]},{name:'body',parent:'root',pivot:[0,12,0],rot:[0,0,0]},{name:'chest',parent:'body',pivot:[0,12.5,0],rot:[0,0,0]}],gone=new Set;
 for(const g of m.groups){const r=v=>v.map(x=>round(x*1000)/1000);if(!has(g.name)||gone.has(g.parent)){gone.add(g.name);continue}if(g.name==='body')continue;
  const parent=g.parent===null?(g.name.endsWith('_leg')?'root':'chest'):g.parent==='body'?'chest':g.parent;groups.push({name:g.name,parent,pivot:r(g.pivot),rot:r(g.rot)});
  if(g.name.endsWith('_arm'))groups.push({name:g.name.replace('arm','fore'),parent:g.name,pivot:r([g.pivot[0],16,g.pivot[2]]),rot:[0,0,0]})}
 const cubes=m.cubes.filter(c=>!gone.has(c.group)).map((c,i)=>{const px=c.px||c.size.map(v=>max(1,ceil(v-.01))),o={name:'c'+i,group:c.group==='body'?'chest':c.group,org:c.org.map(x=>round(x*1000)/1000),size:c.size.map(x=>round(x*1000)/1000),infl:c.infl||0,uv:c.uv};if(px.some((v,k)=>abs(v-c.size[k])>.001))o.px=px;return o});
 return {tw:m.tw,th:m.th,groups,cubes,anim:{}}}

const EXTRA={1:/^m[35]/,3:/^m5/,5:/^$/};
for(const lv of [1,3,5]){
 const fish=build('a_fish',n=>!EXTRA[lv].test(n)),fg=new Set(fish.groups.map(g=>g.name)),tail=lv>1?'_'+lv:'';
 fish.anim={idle:clip(fg,4,t=>fishPose(t,{a:1.2,out:.14}),{step:1/8}),walk:clip(fg,1,fishWalk,{step:1/16,keep:stop}),cast:clip(fg,1.7,cast),haul:clip(fg,1.9,haul),fall:clip(fg,2.2,fall)};
 save(`mob_models/fisher${tail}.json`,JSON.stringify(fish));
 const wrong=new Set(['hat1','hat3','hat5','sack','chestW','chestG']);for(const n of lv<3?['hat1','sack']:lv<5?['hat3','chestW']:['hat5','chestG'])wrong.delete(n);
 const gold=build('a_gold',n=>!EXTRA[lv].test(n)&&!wrong.has(n)),gg=new Set(gold.groups.map(g=>g.name));
 gold.anim={idle:clip(gg,4,t=>goldPose(t,lv,{run:.2,arms:.35+.1*sin(t*PI)}),{step:1/12}),walk:clip(gg,2/3,t=>goldPose(t,lv,{turn:0}),{step:1/24}),escape:clip(gg,4,escape(lv))};
 save(`mob_models/treasure${tail}.json`,JSON.stringify(gold));console.log(lv,fish.cubes.length,gold.cubes.length)}

// 내려놓는 상자: 0.4초에 떨어지고, 2.05초에 닫히고, 떨다가 3초에 사라진다.
{const m=DATA.models.a_chest,groups=m.groups.filter(g=>!/^(head|right_|left_)/.test(g.name)).map(g=>({...g,parent:g.name==='body'?null:g.parent,pivot:g.name==='body'?[0,0,0]:g.pivot})),cubes=m.cubes.map((c,i)=>{const px=c.px||c.size.map(v=>max(1,ceil(v-.01)));return {name:'c'+i,group:c.group,org:c.org,size:c.size,infl:c.infl||0,uv:c.uv,...(px.some((v,k)=>abs(v-c.size[k])>.001)?{px}:{})}});
 const names=new Set(groups.map(g=>g.name)),hit=(t,v,l=.3)=>t>v&&t<v+l?.2*sin((t-v)/l*PI):0,open=clip(names,3.05,t=>{const lift=ramp(2.6,3,t),shake=t>2.05?sin(t*60)*.07*ramp(2.05,3,t):0;return {body:[0,0,shake,max(.01,ramp(.38,.5,t)*(1-.35*lift))],at_body:[0,(1-ramp(.4,.62,t))*16+lift*3,0],lid:[1.85*(1-ramp(1.91,2.05,t)),0,0]}},{step:1/30});
 for(const key of open.tracks.body.scale){const sq=1-hit(key[0],.6)-hit(key[0],2.05)+hit(key[0],2.25,.25)*.6,s=key[1];key.splice(1,3,...[s*(2-sq),s*sq,s*(2-sq)].map(x=>round(x*100)/100))}
 save('mob_models/treasure_chest.json',JSON.stringify({tw:m.tw,th:m.th,groups,cubes,anim:{open}}))}

for(const [from,to] of [['a_fish','fisher'],['a_gold','treasure'],['a_chest','treasure_chest']])for(const s of ['','_glow'])if(DATA.tex[from+s])save(`textures/entity/${to}${s}.png`,Buffer.from(DATA.tex[from+s].split(',').pop(),'base64'));
for(const [from,to] of [['a_fish','fisher'],['a_gold','treasure']])save(`voxels/${to}.json`,JSON.stringify(DATA.vox[from].flatMap(([x,y,z,c])=>[round(x*10),round(y*10),round(z*10),parseInt(c,16)])));
