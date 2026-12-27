// 여섯 종류의 어린이, 청소년, 어른을 한 장에
const {chromium}=require('playwright');(async()=>{const out=process.argv[2],b=await chromium.launch({args:['--use-gl=swiftshader','--enable-webgl','--ignore-gpu-blocklist']}),p=await b.newPage({viewport:{width:1500,height:1000},deviceScaleFactor:2});p.on('pageerror',e=>console.log('ERR',e.message));await p.goto('http://localhost:8123/look.html');
const L=['teen','adult','grown'].flatMap(a=>['red','yellow','tree','wither','rainbow','rage'].map(k=>[a+'_'+k,'idle',.1]));
await p.evaluate(l=>look(l,{w:1500,h:1000,cols:6,rh:39,gap:28.5,yaw:20,bare:1,bg:'#cfe4ee',cy:18}),L);
await p.evaluate(()=>{const t=(x,y,s,z)=>{const d=document.createElement('div');d.textContent=s;d.style.cssText=`position:absolute;left:${x}px;top:${y}px;font:700 ${z}px sans-serif;color:#28343c;white-space:nowrap;transform:translateX(-50%)`;document.body.append(d)};['장미 전사','해바라기 치유사','나무 수호자','삐뚤어진 아이','무지개 아이','화난 여신'].forEach((s,i)=>t(750+(i-2.5)*231,14,s,20));['어린이','청소년','어른'].forEach((s,i)=>t(38,[245,505,800][i],s,20))});
await p.screenshot({path:out,type:'jpeg',quality:92});await b.close()})()
