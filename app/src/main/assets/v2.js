// Scheduler <-> ilova ko'prigi. Native kalit formati saqlanadi: group-N (blok: 10000+id).
var V2={
  load(){ let s=DB.get('so_v2',null); if(!s){ s=Scheduler.migrate(DB.groups(),Date.now()); s.due={}; this.save(s); } return s; },
  save(s){ DB.set('so_v2',s); },
  gid(p){ return (p.type==='review'?10000:20000)+Number(p.key.split('-')[1]); },
  tick(s){ return Scheduler.tick(s,Date.now(),DB.words().map(w=>w.id)); },
  candidates(){
    const s=this.tick(this.load()), now=Date.now(); let at=now, c=s, p=Scheduler.next(s,now);
    for(let i=0;!p&&i<40;i++){ at=Scheduler.nextWakeAt(c,at); if(!Number.isFinite(at)) break;
      c=Scheduler.tick(JSON.parse(JSON.stringify(c)),at,DB.words().map(w=>w.id)); p=Scheduler.next(c,at); }
    let out=[];
    if(p){ const id=this.gid(p), key='group-'+id; if(at===now) at=s.due[key]||(s.due[key]=now);
      out=[{key,kind:'group',groupId:id,dueAt:at,retryMs:15*60000,priority:p.type==='review'?0:1,
        title:p.type==='review'?'🔁 Takrorlash: 3 ta so‘z':'📚 Kunlik so‘z',body:p.words.length+' ta so‘z mashqi'}]; }
    this.save(s); return out;
  },
  left(t){ let x=Math.max(0,Math.floor((t-Date.now())/1000)); const d=Math.floor(x/86400); x%=86400;
    return (d?d+' kun ':'')+[x/3600,x/60%60,x%60].map(v=>String(Math.floor(v)).padStart(2,'0')).join(':'); },
  norm(x){ return String(x||'').toLowerCase().replace(/[‘’ʻʼ`]/g,"'").replace(/[^\p{L}\p{N}']+/gu,' ').trim(); },
  addSentences(text){
    const list=DB.get('so_sent',[]), seen=new Set(list.map(x=>this.norm(x))); let added=0;
    String(text).split(/\n|(?<=[.!?])\s+/).map(x=>x.trim()).forEach(x=>{ const k=this.norm(x);
      if(k.includes(' ')&&!seen.has(k)){ seen.add(k); list.push(x); added++; } });
    DB.set('so_sent',list); return added;
  },
  wordRe(en){ return new RegExp('(?<![\\p{L}\\p{N}])'+String(en).trim().replace(/[.*+?^${}()|[\]\\]/g,'\\$&')+'(?:s|es)?(?![\\p{L}\\p{N}])','giu'); },
  examples(en,turn){ const all=DB.get('so_sent',[]).filter(x=>this.wordRe(en).test(x));
    return all.length<=3?all:[0,1,2].map(i=>all[(turn*3+i)%all.length]); },
  sentenceForm(){
    const box=document.createElement('div');
    box.style.cssText='position:fixed;inset:0;z-index:99999;padding:24px;background:#0b1020;color:#fff';
    box.innerHTML='<p>Har qatorga bitta gap</p><textarea style="width:100%;height:50%"></textarea><button>Saqlash</button> <button>Yopish</button>';
    const [save,close]=box.querySelectorAll('button');
    save.onclick=()=>{ const t=box.querySelector('textarea'); alert(this.addSentences(t.value)+' ta yangi gap saqlandi'); t.value=''; };
    close.onclick=()=>box.remove(); document.body.appendChild(box);
  },
  badge(w){
    const s=this.load(), g=s.groups.find(g=>g.wordIds.includes(w.id)), n=this.examples(w.en,0).length;
    const state=!g?'⏳ Navbatda':g.status==='daily'?`📚 ${g.groupId}-guruh · kundalik${g.done.includes(w.id)?' ✓':''}`:`🔁 ${g.groupId}-guruh · ${[0,4,8,12][g.currentStage]} kunlik`;
    return `${state} · ✅ ${w.correctCount||0} ❌ ${w.wrongCount||0} · 💬 ${n}`;
  },
  stats(){
    const s=this.load(), ws=DB.words(), sum=k=>ws.reduce((n,w)=>n+(w[k]||0),0), ok=sum('correctCount'), bad=sum('wrongCount');
    const inG=new Set(s.groups.flatMap(g=>g.wordIds)), st=n=>s.groups.filter(g=>g.status==='waiting'&&g.currentStage===n).length;
    const rows=[['Jami so‘z',ws.length],['Navbatda',ws.filter(w=>!inG.has(w.id)).length],['Kundalik guruh',s.groups.filter(g=>g.status==='daily').length],
      ['4 kunlik',st(1)],['8 kunlik',st(2)],['12 kunlik',st(3)],['Aniqlik',ok+bad?Math.round(ok*100/(ok+bad))+'%':'—'],['Gaplar',DB.get('so_sent',[]).length]];
    return `<div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;margin-bottom:12px">${rows.map(([a,b])=>`<div style="padding:12px;border:1px solid #8884;border-radius:14px"><small>${a}</small><br><b style="font-size:22px">${b}</b></div>`).join('')}</div>`;
  },
  // javoblar statistikaga yoziladi
  score(id,field){ const ws=DB.words(), w=ws.find(w=>w.id===id); if(w){ w[field]=(w[field]||0)+1; DB.set(DB.KEYS.WORDS,ws); } },
  panel(){
    const s=this.tick(this.load()); this.save(s);
    const f=t=>t?`${new Date(t).toLocaleString('uz-UZ')} · <span data-left="${t}">${V2.left(t)}</span>`:'—';
    const total=DB.words().length, inG=s.groups.reduce((n,g)=>n+g.wordIds.length,0);
    const stats=`<p>So‘zlar: ${total} · Guruhlarda: ${inG} · Navbatda: ${total-inG}<br>Guruhlar: ${s.groups.length} · Takrorlashdan o‘tgan bloklar: ${s.batches.filter(b=>b.completedAt).length}</p>`;
    const names={daily:'Kundalik mashq',waiting:'Kutishda'};
    const rows=s.groups.map(g=>{ const b=s.batches.find(b=>b.id===g.reviewBatchId), on=b&&b.status==='active';
      return `<div style="padding:12px;margin:8px 0;border:1px solid #8884;border-radius:12px"><b>${g.groupId}-guruh</b> · ${g.wordIds.length} so‘z<br>${on?`Takrorlanmoqda: ${b.done.length}/${b.totalWords}`:names[g.status]+(g.stageEndsAt?` (${[0,4,8,12][g.currentStage]} kun): ${f(g.stageEndsAt)}`:`: ${g.done.length}/${g.wordIds.length}`)}</div>`; }).join('');
    const l=s.lock, head=l.globalReviewLock?'🔒 Takrorlash rejimi':Date.now()<l.nextDailyResumeAt?`Oddiy mashq qaytadi: ${f(l.nextDailyResumeAt)}`:'Oddiy rejim';
    return `<div style="padding:12px"><h3>${head}</h3>${stats}${rows}</div>`;
  },
  card(){
    const s=this.tick(this.load()); this.save(s);
    const ready=Scheduler.next(s,Date.now());
    return this.panelHead(s)+'<button style="width:100%;padding:12px;margin-bottom:8px" onclick="V2.sentenceForm()">✍️ Gaplar qo‘shish</button>'+(ready?'<button style="width:100%;padding:14px;margin-bottom:12px" onclick="V2.open()">Mashqni boshlash</button>':'');
  },
  panelHead(s){
    const l=s.lock, b=s.batches.find(b=>b.id===l.activeBatchId);
    const text=b?`🔒 Takrorlash: ${b.done.length}/${b.totalWords}`:Date.now()<l.nextDailyResumeAt?'Oddiy mashq ertaga 00:00 da qaytadi':`Yangi tizimdagi guruhlar: ${s.groups.length}`;
    return `<div style="padding:12px;font-weight:bold">${text}</div>`;
  },
  open(taskKey){
    const s=this.tick(this.load()), p=Scheduler.next(s,Date.now()); this.save(s);
    if(document.getElementById('v2box')) return true;
    if(!p||(taskKey&&taskKey!=='group-'+this.gid(p))) return false;
    const all=DB.words(), ws=p.words.map(id=>all.find(w=>w.id===id)).filter(Boolean);
    const box=document.createElement('div'); box.id='v2box';
    box.style.cssText='position:fixed;inset:0;z-index:99999;padding:24px;overflow:auto;background:#0b1020;color:#fff';
    ws.forEach(w=>{ const l=document.createElement('label'), i=document.createElement('input');
      l.textContent=w.uz; l.style.cssText='display:block;margin:16px 0';
      i.style.cssText='display:block;width:100%;padding:12px;font-size:18px'; i.autocapitalize='off'; l.appendChild(i); box.appendChild(l);
      const turn=DB.get('so_turn',0); DB.set('so_turn',turn+1);
      this.examples(w.en,turn).forEach(x=>{ const e=document.createElement('div'); e.textContent=x.replace(this.wordRe(w.en),'_____'); e.dataset.full=x; e.style.cssText='margin:4px 0;opacity:.8'; box.appendChild(e); }); });
    let checked=false;
    const b=document.createElement('button'); b.textContent='Tekshirish'; b.style.cssText='width:100%;padding:14px;font-size:18px';
    b.onclick=()=>{ const norm=x=>String(x||'').replace(/[‘’ʻʼ`]/g,"'").replace(/\s+/g,' ').trim().toLowerCase(); let ok=true;
      box.querySelectorAll('input').forEach((i,n)=>{ if(norm(i.value)!==norm(ws[n].en)){ ok=false; i.value=''; i.placeholder=ws[n].en; this.score(ws[n].id,'wrongCount'); } });
      if(!ok) return;
      if(!checked) ws.forEach(w=>this.score(w.id,'correctCount'));
      const hidden=box.querySelectorAll('[data-full]');
      if(!checked&&hidden.length){ checked=true; hidden.forEach(e=>e.textContent=e.dataset.full);
        box.querySelectorAll('input').forEach((i,n)=>i.value=ws[n].en); b.textContent='Davom etish'; return; }
      const t=this.load(); Scheduler.complete(t,p.key,p.words,Date.now()); delete t.due['group-'+this.gid(p)]; this.save(t);
      box.remove();
      try{ Android.completeReminderTask('group',this.gid(p)); }catch(e){}
      syncNativeReminderQueue(); if(typeof App!=='undefined') App.render();
      try{ Android.closePracticePopup(); }catch(e){} };
    box.appendChild(b); document.body.appendChild(box); return true;
  }
};
if(typeof document!=='undefined') setInterval(()=>document.querySelectorAll('[data-left]').forEach(e=>e.textContent=V2.left(+e.dataset.left)),1000);
