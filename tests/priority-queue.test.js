// Run: node tests/priority-queue.test.js
const fs=require('fs'),vm=require('vm'),assert=require('assert');
const html=fs.readFileSync(require('path').join(__dirname,'../app/src/main/assets/index.html'),'utf8');
const a=html.indexOf('const QUEUE={'),b=html.indexOf('const clockLeft=',a);
let saved=['group-1','group-2','group-3'];
const DB={get:(k,d)=>k==='so_queue'?saved:d,set:(k,v)=>{if(k==='so_queue')saved=[...v];},groups:()=>[],saveGroups:()=>{}};
const ctx={DB,Date,Math,console};vm.createContext(ctx);
vm.runInContext(html.slice(a,b)+';globalThis.Q=QUEUE;',ctx);
const now=Date.now();
const normal=[1,2,3].map((id)=>({key:'group-'+id,kind:'group',groupId:id,dueAt:now-60000,priority:1}));
const priority={key:'group-errors',kind:'group',reviewKind:'error-batch',groupId:-1,dueAt:now,priority:0};
const result=ctx.Q.admit([...normal,priority]);
assert.deepStrictEqual(ctx.Q.ids,['group-1','group-2','group-3']);
assert.strictEqual(ctx.Q.ids.length,3);
assert.strictEqual(result[0].key,'group-1');
console.log('PASS: xatolar guruhi FIFO bo‘yicha navbatini kutadi');
