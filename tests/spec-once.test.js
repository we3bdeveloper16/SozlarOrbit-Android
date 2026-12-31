// TZ 13.2: bir sessiya ikki marta hisoblanmaydi.
const fs=require('fs'),path=require('path'),assert=require('assert');
const h=fs.readFileSync(path.join(__dirname,'../app/src/main/assets/index.html'),'utf8');
const claim=new Function(h.slice(h.indexOf('function claimRun('),h.indexOf('// Tiklash: faqat aniq'))+';return claimRun')();
const g={};
assert(claim(g,{startedAt:1})); assert(!claim(g,{startedAt:1})); assert(claim(g,{startedAt:2}));
console.log('PASS');
