// Yangi guruh darhol emas, birinchi interval tugagach navbatga kiradi (TZ 2.1).
const fs=require('fs'),path=require('path'),assert=require('assert');
const h=fs.readFileSync(path.join(__dirname,'../app/src/main/assets/index.html'),'utf8');
const b=h.slice(h.indexOf('function buildReminderQueue(){'),h.indexOf('\nfunction syncNativeReminderQueue()'));
assert(b.includes("g.status==='active'"));
assert(!b.includes("g.status==='learning'"));
assert(h.includes('group.nextReviewAt=now+seq[0].ms'));
console.log('PASS');
