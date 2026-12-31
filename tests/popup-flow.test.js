// Run: node tests/popup-flow.test.js
// New flow: queue-head opens the actual practice session directly; legacy timed mandatory reminder is retired.
const fs=require('fs'),path=require('path'),assert=require('assert');
const html=fs.readFileSync(path.join(__dirname,'../app/src/main/assets/index.html'),'utf8');
const base=path.join(__dirname,'../app/src/main/java/com/sozlarorbit/app');
const helperStart=html.indexOf('function isQueueHeadTask(');
const helperEnd=html.indexOf('\nfunction restoreNativeGroupIntervalState',helperStart);
assert(helperStart>=0&&helperEnd>helperStart,'queue-head popup gate must exist');
const helper=html.slice(helperStart,helperEnd);
let currentHead='group-errors';
const context={window:{Android:{isQueuedTask:key=>key===currentHead}},Android:{isQueuedTask:key=>key===currentHead},QUEUE:{ids:['group-errors','group-4'],all:[]},Date};
vmRun(helper,context);
assert.strictEqual(context.gate('group-errors'),true,'priority error batch may open as queue head');
assert.strictEqual(context.gate('group-4'),false,'ordinary second group cannot bypass priority head');
assert.strictEqual(context.gate('group-9'),false,'outside task cannot open');
function vmRun(code,ctx){const vm=require('vm');vm.createContext(ctx);vm.runInContext(code+'\nglobalThis.gate=isQueueHeadTask;',ctx);}
const start=html.indexOf('  startWordReview(kind=');
const end=html.indexOf('\n  },\n\n  // WORD MASTERY ADAPTIVE SESSION',start);
assert(start>=0&&end>start,'unified error-batch practice entry must exist');
const body=html.slice(start,end);
assert(body.includes("!isQueueHeadTask('group-errors')"),'direct manual entry cannot bypass QueueManager');
assert(body.includes("nativeSetActiveReminderTask('error-batch',-1)"),'native task lock must use group-errors key');
assert(body.includes("taskKey:'group-errors'"),'practice session must retain queue task key');
assert(body.includes('due.length<WORD_GROUP_SIZE'),'must require a full 15-item batch');
assert(!body.includes('intervalSettings'),'error batch must not use a separate interval');
assert(html.includes("if(key==='group-errors') return GAME.startWordReview('combined')"),'queue task must launch real practice directly');
assert(html.includes("else if(requested===-6 && isQueueHeadTask('group-errors')) openTask('group-errors')"),'notification fallback must route to unified batch');
assert(!html.includes('To‘liq mashqni bajarish'),'old mandatory reminder-to-practice gate must be removed');
assert(!html.includes('SMART WORD REMINDER'),'old timed reminder UI must be removed');
const guardStart=html.indexOf('const QUEUEGUARD={'),guardEnd=html.indexOf('\nfunction renderLater()',guardStart);
const guard=html.slice(guardStart,guardEnd);
assert(guard.includes('setTimeout')&&!guard.includes('setInterval'),'scheduler must not poll each second');
const closeStart=html.indexOf('  closeSession(session){'),closeEnd=html.indexOf('\n  },',closeStart);
assert(html.slice(closeStart,closeEnd).includes("session.taskKey==='group-errors'?'error-batch'"),'completion must release exact priority task');
const overlay=fs.readFileSync(path.join(base,'PracticeOverlayActivity.kt'),'utf8');
assert(overlay.includes('"error-batch" -> -6'),'native popup must route to combined error practice');
console.log('PASS 17: queue-head gate, direct practice start, 15-item threshold, unified task key, no legacy mandatory reminder, snooze-safe session, completion gate, scheduler');
