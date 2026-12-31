const fs=require('fs'),path=require('path'),assert=require('assert');
const h=fs.readFileSync(path.join(__dirname,'../app/src/main/assets/index.html'),'utf8');
const M=new Function(h.slice(h.indexOf('const MONITOR={'),h.indexOf("// Faqat ekrandagi sanoqni"))+';return MONITOR')();
const g=(groupId,x)=>({groupId,status:'active',nextReviewAt:5,...x});
const r=M.state([g(1),g(2),g(3,{frozen:true}),g(4,{nextReviewAt:50}),{groupId:5,status:'locked'}],['group-1'],10);
assert.strictEqual(r.map(x=>x.state).join(),'queued,waiting,paused,interval,locked');
console.log('PASS');
