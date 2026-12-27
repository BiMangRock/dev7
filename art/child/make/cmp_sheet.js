// 지금 모습과 몬스터형을 나란히 놓은 비교 그림
const {chromium}=require('playwright');(async()=>{const out=process.argv[2],b=await chromium.launch({args:['--use-gl=swiftshader','--enable-webgl','--ignore-gpu-blocklist']}),p=await b.newPage({viewport:{width:1400,height:860},deviceScaleFactor:2});p.on('pageerror',e=>console.log('ERR',e.message));await p.goto('http://localhost:8123/look.html');
const rows=['','m'].flatMap(s=>[['teen',22],['adult',22],['grown',22],['teen',140],['adult',140]].map(([n,y])=>[n+'_red'+s,'idle',.1,undefined,y]));
await p.evaluate(([l])=>look(l,{w:1400,h:860,cols:5,rh:42,gap:27,bare:1,bg:'#cfe4ee',cy:20}),[rows]);
await p.evaluate(()=>{const t=(x,y,s,z,w=700)=>{const d=document.createElement('div');d.textContent=s;d.style.cssText=`position:absolute;left:${x}px;top:${y}px;font:${w} ${z}px sans-serif;color:#28343c;white-space:nowrap`;document.body.append(d);return d};
t(24,8,'지금 모습',26);t(24,436,'몬스터형',26);['어린이','청소년','어른','어린이 뒤','청소년 뒤'].forEach((s,i)=>{const d=t(700+(i-2)*265,i?12:50,s,18);d.style.transform='translateX(-50%)'})});
await p.screenshot({path:out,type:'jpeg',quality:92});await b.close()})()
