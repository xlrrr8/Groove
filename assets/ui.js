const $=s=>document.querySelector(s), main=$('main'), footer=$('footer')
const paths={
 sun:'M17 12a5 5 0 1 1-10 0 5 5 0 1 1 10 0 M12 1v3m0 16v3M1 12h3m16 0h3M4 4l2 2m12 12 2 2M4 20l2-2M18 6l2-2',
 moon:'M21 14A9.5 9.5 0 0 1 10 3a9.5 9.5 0 1 0 11 11Z',
 Home:'M3 10l9-8 9 8v11h-6v-7H9v7H3Z',Search:'M17 10a7 7 0 1 1-14 0 7 7 0 1 1 14 0M15 15l6 6',
 Library:'M4 4v16M9 4v16M14 5l5 15',Insights:'M4 20v-6M11 20V9M18 20V3',
 play:'M6 3v18l14-9Z',pause:'M6 4h4v16H6zM14 4h4v16h-4z',
 next:'M4 5v14l12-7ZM19 5v14',prev:'M20 5v14L8 12ZM5 5v14',
 heart:'M12 21L3 12C-2 4 7 0 12 7C17 0 26 4 21 12Z',
 repeat:'M3 11V9q0-4 4-4h13l-3-3M20 5l-3 3M21 13v2q0 4-4 4H4l3-3M4 19l3 3',
 shuffle:'M2 5c10 0 9 14 19 14l-3-3M21 19l-3 3M2 19q5 0 7-4M14 9q2-4 7-4l-3-3M21 5l-3 3',
 back:'M4 8l8 8 8-8',more:'M4 12h1m6 0h1m6 0h1'}
let page='Home',dark=Groove.dark(),tracks=[],problem='',st=[-1,false,0,0,'',false,false],filter='',flash
const cmd=(k,n=0)=>Groove.send(k,n)
const esc=v=>String(v??'').replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;')
function icon(k,fill=false){return `<svg viewBox="0 0 24 24" aria-hidden="true"><path d="${paths[k]}" fill="${fill||['play','pause','next','prev'].includes(k)?'currentColor':'none'}" stroke-width="${k=='more'?3.5:1.7}"/></svg>`}
const btn=(act,k,cl='',text='',fill=false)=>`<button data-do="${act}" class="${cl}" aria-label="${k||act}">${k?icon(k,fill):''}${text}</button>`
const art=(t,cl='')=>`<img loading="lazy" alt="" class="${cl}" src="/art/${t[0]}?v=${t[7]||0}">`
document.addEventListener('error',e=>{if(e.target.tagName=='IMG'&&e.target.src.includes('/art/'))e.target.src='hills.png'},true)
const current=()=>tracks.find(t=>t[0]==st[0])
const info=t=>`<div class="info"><b>${esc(t[1])}</b><small>${esc(t[2])}</small></div>`
const time=n=>Math.floor(n/60000)+':'+String(Math.floor(n/1000)%60).padStart(2,'0')
const minutes=n=>n>0&&n<60000?'&lt;1':Math.floor(n/60000).toLocaleString()
function rows(ts){return ts.map(t=>btn('song:'+t[0],null,'row',art(t)+info(t)+`<small>${time(t[4])}</small>`)).join('')||'<p>No tracks here yet.</p>'}
function library(data,issue=''){
 const offset=$('.tiles')?.scrollLeft||0,y=main.scrollTop
 tracks=data
 if(optionsSheet.open&&!data.some(t=>t[0]===optionId))closeOptions()
 problem=issue
 if(page==='Search'&&main.querySelector('input[type=search]'))search()
 else render()
 main.scrollTop=y
 if(offset&&$('.tiles'))$('.tiles').scrollLeft=offset
}
const tabs=['Home','Search','Library','Insights']
const reduced=matchMedia('(prefers-reduced-motion: reduce)')
function motion(el,frames,duration=360,delay=0){
 if(el&&!reduced.matches&&el.animate)el.animate(frames,{duration,delay,fill:'backwards',easing:'cubic-bezier(.19,.82,.24,1)'})
}
let period=7,dayOffset=0
function weekChart(history){
 const days=history.slice(-period)
 const last=days.length-1
 const dates=days.map((_,i)=>{
  const date=new Date()
  date.setDate(date.getDate()-last+i)
  return date
 })
 const stamp=i=>dates[i].toLocaleDateString('en-GB',{day:'numeric',month:'short'})
 const selectedDay=last-Math.min(dayOffset,last)
 const radius=days.length>7?2.2:3.6
 const max=Math.max(1,...days)
 const points=days.map((v,i)=>[7+i*288/last,76-v*68/max])
 // Horizontal handles round each daily peak without overshooting the values.
 const line=points.map(([x,y],i)=>{
  if(!i)return `M${x},${y}`
  const [prevX,prevY]=points[i-1]
  const mid=(prevX+x)/2
  return `C${mid},${prevY} ${mid},${y} ${x},${y}`
 }).join(' ')
 const labels=dates.map((date,i)=>last===6?date.toLocaleDateString('en',{weekday:'short'}):stamp(i))
 const sum=days.reduce((a,b)=>a+b,0)
 const best=days.lastIndexOf(max)
 const average=sum/days.length
 const ticks=last===6?[0,1,2,3,4,5,6]:[0,7,14,21,29]
 return `<section class="chart">
  <div class="periods" role="group" aria-label="Listening period">
   ${[7,30].map(n=>`<button data-do="period:${n}" aria-pressed="${period===n}">${n} days</button>`).join('')}
  </div>
  <div class="total" data-ms="${sum}">${minutes(sum)}</div>minutes listened
  <svg viewBox="0 0 302 84" preserveAspectRatio="none" role="img"
    aria-label="${labels.map((d,i)=>d+' '+minutes(days[i])+' min').join(', ')}">
   <defs>
    <linearGradient id="weekFill" x1="0" y1="0" x2="0" y2="1">
     <stop stop-color="#9fffd1" stop-opacity=".52"/>
     <stop offset="1" stop-color="#9fffd1" stop-opacity=".02"/>
    </linearGradient>
    <clipPath id="weekClip"><rect width="302" height="84"/></clipPath>
   </defs>
   <path d="M7 8H295 M7 42H295 M7 76H295" stroke="#ffffff30" stroke-width="1" stroke-dasharray="2 5"/>
   <g clip-path="url(#weekClip)">
    <path class="week-area" fill="url(#weekFill)" stroke="none" d="${line} V82 H7 Z"/>
    <path d="${line}" fill="none" stroke="#acffd4" stroke-width="2.6"/>
   </g>
   ${points.map(([x,y],i)=>`<circle class="${i===selectedDay?'chosen':''}" data-label="${stamp(i)} · ${minutes(days[i])} min" cx="${x}" cy="${y}" r="${radius}" stroke="#075547" fill="#d9ffed"/>`).join('')}
  </svg>
  <div class="line">${ticks.map(i=>'<span>'+labels[i]+'</span>').join('')}</div>
  <div class="day-readout">
   <button data-do="day:-1" aria-label="Previous day" ${selectedDay===0?'disabled':''}>‹</button>
   <strong aria-live="polite">${stamp(selectedDay)} · ${minutes(days[selectedDay])} min</strong>
   <button data-do="day:1" aria-label="Next day" ${selectedDay===last?'disabled':''}>›</button>
  </div>
 </section>
 <section class="stats">
  <div><small>Daily avg</small><b>${average<60000?minutes(average):Math.round(average/60000).toLocaleString()} min</b></div>
  <div><small>Active days</small><b>${days.filter(v=>v>0).length} / ${days.length}</b></div>
  <button data-do="peak:${best}" ${best<0?'disabled':''}><small>Peak day</small><b>${best<0?'—':stamp(best)}</b></button>
 </section>`
}
function chooseDay(i){
 const dots=$('.chart').querySelectorAll('circle')
 const last=dots.length-1
 i=Math.max(0,Math.min(last,i))
 dayOffset=last-i
 dots.forEach((dot,j)=>dot.classList.toggle('chosen',j===i))
 $('.day-readout strong').textContent=dots[i].dataset.label
 $('[data-do="day:-1"]').disabled=i===0
 $('[data-do="day:1"]').disabled=i===last
}
function animateWeek(){
 const chart=$('.chart')
 if(!chart||reduced.matches)return
 const total=chart.querySelector('.total'),ms=Number(total.dataset.ms)
 if(!ms)return
 const finalText=total.textContent
 const clip=chart.querySelector('rect'),dots=chart.querySelectorAll('circle')
 const area=chart.querySelector('.week-area')
 const radius=dots.length>7?2.2:3.6
 const start=performance.now()+80
 function draw(now){
  if(!chart.isConnected)return
  const t=reduced.matches?1:Math.min(1,Math.max(0,(now-start)/1300))
  const progress=1-Math.pow(1-t,1.65)
  const x=302*progress
  clip.setAttribute('width',x)
  area.style.opacity=Math.min(1,t*1.7)
  dots.forEach((dot,i)=>{
   const u=Math.min(1,Math.max(0,(x-7-i*288/(dots.length-1))/26+t**16))
   dot.setAttribute('r',radius*(u+.33*Math.sin(Math.PI*u)))
   dot.style.opacity=Math.min(1,3*u)
  })
  total.textContent=t===1?finalText:Math.floor(ms/60000*progress).toLocaleString()
  if(t<1)requestAnimationFrame(draw)
 }
 draw(start)
}
// Keep one artwork transition alive at a time, including during rapid swipes.
let flight=null, pendingSkip=null
function clearFlight(){
 if(!flight)return
 const {animation,ghost,dest}=flight
 flight=null
 animation.cancel()
 ghost.remove()
 dest.style.visibility=''
}
function coverSnapshot(img){
 if(!img||!img.complete||!img.naturalWidth||reduced.matches||!img.animate)return null
 const box=img.getBoundingClientRect()
 if(!box.width||box.bottom<=0||box.top>=innerHeight)return null
 return {box,src:img.currentSrc||img.src}
}
function flyCover(snapshot,dest,dir=0){
 clearFlight()
 if(!snapshot||!dest||reduced.matches)return
 const a=snapshot.box,b=dest.getBoundingClientRect()
 if(!b.width)return
 const ghost=new Image()
 ghost.alt=''
 ghost.src=snapshot.src
 ghost.className='art-flight'
 Object.assign(ghost.style,{left:a.x+'px',top:a.y+'px',width:a.width+'px',height:a.height+'px'})
 document.body.append(ghost)
 const distance=Math.max(a.width,b.width)+22
 const duration=dir?360:465
 if(!dir)dest.style.visibility='hidden'
 else motion(dest,[{transform:'translateX('+dir*distance+'px) scale(.92)',opacity:.2},{transform:'none',opacity:1}],duration)
 const end=dir?{transform:'translateX('+(-dir*distance)+'px) scale(.92)',opacity:0}:
  {transform:'translate('+(b.x-a.x)+'px,'+(b.y-a.y)+'px) scale('+(b.width/a.width)+','+(b.height/a.height)+')'}
 const animation=ghost.animate([{transform:'none',opacity:1},end],{duration,easing:'cubic-bezier(.22,.78,.23,1)'})
 flight={animation,ghost,dest}
 animation.onfinish=()=>{if(flight?.ghost===ghost)clearFlight()}
}
function dissolveBackground(background){
 if(!background||reduced.matches||!document.body.animate)return
 document.querySelectorAll('.old-tint').forEach(el=>el.remove())
 const layer=document.createElement('div')
 layer.className='old-tint'
 layer.style.background=background
 document.body.prepend(layer)
 const fade=layer.animate([{opacity:1},{opacity:0}],{duration:520,easing:'ease-out'})
 fade.onfinish=fade.oncancel=()=>layer.remove()
}
function stopEffects(){
 clearFlight()
 document.querySelectorAll('.old-tint').forEach(el=>el.remove())
 if(document.getAnimations)document.getAnimations().forEach(a=>a.cancel())
}
window.addEventListener('resize',clearFlight)
if(reduced.addEventListener)reduced.addEventListener('change',()=>{if(reduced.matches)stopEffects()})
function enter(old,snapshot,carry,reverse){
 const a=tabs.indexOf(old),b=tabs.indexOf(page)
 const forward=a>=0&&b>=0?Math.sign(b-a):reverse?-1:1
 if(page==='Player'){
  flyCover(snapshot,$('.cover'))
  if(!flight)motion($('.cover'),[{transform:'translateY(42px) scale(.9)',opacity:0},{transform:'none',opacity:1}],420)
  motion($('.controls'),[{transform:'translateY(54px)',opacity:0},{transform:'none',opacity:1}],415,40)
 }else if(old==='Player'){
  flyCover(snapshot,$('.mini img'))
  motion(main,[{opacity:.1,transform:'scale(.97) translateY(-10px)'},{opacity:1,transform:'none'}],320)
  motion(nav,[{transform:'translateY(22px)',opacity:.1},{transform:'none',opacity:1}],380)
 }else{
  const shift=forward*(carry?Math.max(42,main.clientWidth*.36-Math.abs(carry)):Math.min(128,main.clientWidth*.3))
  motion(main,[{opacity:.18,transform:'translate3d('+shift+'px,0,0)'},{opacity:1,transform:'none'}],340)
 }
 motion($('nav .active svg'),[{transform:'scale(.86)'},{transform:'scale(1.11)',offset:.6},{transform:'none'}],310)
 if(page==='Insights')animateWeek()
}
// Store view state only. Playback, favorites and library data stay live.
const trail=[]
function remember(){
 return {page,filter,period,dayOffset,editSearch,
  draft:page==='Details'?{...draft}:null,
  query:main.querySelector('input[type=search]')?.value||'',
  y:main.scrollTop,x:$('.tiles')?.scrollLeft||0}
}
function go(p,source=null,carry=0,collection=null,restore=null){
 finishSwipe()
 const old=page
 if(!restore&&old===p&&(!collection||collection.every((v,i)=>v===filter[i]))){
  main.scrollTo({top:0,behavior:reduced.matches?'auto':'smooth'});return
 }
 const snapshot=coverSnapshot(flight?.ghost||source||(old==='Player'?$('.cover'):p==='Player'?$('.mini img'):null))
 clearFlight()
 if(!restore){
  trail.push(remember())
  if(collection)filter=collection
 }else{
  filter=restore.filter
  if(p==='Details')draft=restore.draft
  if(p==='Editor')editSearch=restore.editSearch
  if(p==='Insights'){period=restore.period;dayOffset=restore.dayOffset}
 }
 if(main.getAnimations)main.getAnimations().forEach(a=>a.cancel())
 page=p;render()
 if(restore&&p==='Search'&&main.querySelector('input[type=search]')){
  main.querySelector('input[type=search]').value=restore.query
  search()
 }
 main.scrollTop=restore?.y||0
 if(restore?.x&&$('.tiles'))$('.tiles').scrollLeft=restore.x
 enter(old,snapshot,carry,!!restore)
}
function skipTrack(direction){
 pendingSkip={direction,time:performance.now()}
 cmd(direction>0?'next':'prev')
}
function back(){
 if(optionsSheet.open){closeOptions();return true}
 const previous=trail.pop()
 if(!previous)return false
 go(previous.page,null,0,null,previous)
 return true
}
const nav=document.createElement('nav')
nav.setAttribute('aria-label','Main navigation')
nav.innerHTML=tabs.map(k=>btn(k,k,'',k==='Insights'?'':'<span><b>'+k+'</b></span>')).join('')
footer.append(nav)
let selected=0,start=null,skipClick=false
function highlight(i){
 nav.dataset.tab=i
 Array.from(nav.children).forEach((el,j)=>el.classList.toggle('active',i===j))
}
function select(i){
 selected=i;highlight(i)
 Array.from(nav.children).forEach((el,j)=>{
  if(i===j)el.setAttribute('aria-current','page');else el.removeAttribute('aria-current')
 })
}
nav.onpointerdown=e=>{
 if(!e.isPrimary||e.button!==0)return
 if(!e.target.closest('button'))return
 // Freeze hit areas so expanding a label cannot move the next drag target.
 const bounds=Array.from(nav.children,el=>el.getBoundingClientRect())
 const edges=bounds.slice(1).map((r,i)=>(bounds[i].right+r.left)/2)
 skipClick=false;start={x:e.clientX,id:e.pointerId,edges}
}
function position(e){
 return start.edges.filter(x=>e.clientX>=x).length
}
nav.onpointermove=e=>{
 if(!start||start.id!==e.pointerId)return
 if(!skipClick&&Math.abs(e.clientX-start.x)<7)return
 skipClick=true;nav.setPointerCapture(e.pointerId);highlight(position(e))
}
nav.onpointerup=e=>{
 if(!start||start.id!==e.pointerId)return
 const i=position(e)
 start=null
 if(skipClick){select(i);go(tabs[i])}
}
nav.onpointercancel=()=>{start=null;highlight(selected)}
nav.addEventListener('click',e=>{if(skipClick&&e.detail){e.stopPropagation();skipClick=false}},true)
// Keep taps and vertical scrolling native until the gesture is horizontal.
// Tab swipes and track swipes share one direction lock and release threshold.
let swipe=null,blockTap=false
function beginSwipe(e){
 if(!e.isPrimary){finishSwipe();return}
 blockTap=false
 if(e.button!==0||start||e.target.closest('.tiles,input,.scrub,textarea,select,[contenteditable]'))return
 const surface=e.target.closest('.mini,.deck')
 if(!surface&&(!tabs.includes(page)||e.currentTarget!==main))return
 if(surface&&(!current()||e.target.closest('button:not(.info)')))return
 const target=surface||main
 swipe={id:e.pointerId,x:e.clientX,y:e.clientY,time:e.timeStamp,tab:tabs.indexOf(page),
        width:target.clientWidth,locked:false,root:e.currentTarget,target,
        song:surface?st[0]:null,source:page}
}
function moveSwipe(e){
 const s=swipe
 if(!s||s.id!==e.pointerId)return
 if(e.pointerType==='mouse'&&!(e.buttons&1)){finishSwipe();return}
 const dx=e.clientX-s.x,dy=e.clientY-s.y
 if(!s.locked){
  if(Math.max(Math.abs(dx),Math.abs(dy))<10)return
  s.down=s.source==='Player'&&main.scrollTop<=0&&dy>Math.abs(dx)*1.5
  if(!s.down&&Math.abs(dx)<Math.abs(dy)*1.4){swipe=null;return}
  clearFlight()
  s.root.setPointerCapture(e.pointerId)
  s.locked=blockTap=true
  if(s.target.getAnimations)s.target.getAnimations().forEach(a=>a.cancel())
 }
 const edge=s.song===null&&!tabs[s.tab-Math.sign(dx)]
 if(!reduced.matches){
  const offset=(edge?16:s.song===null?112:86)*Math.tanh(dx/135)
  s.target.style.transform=s.down?'translateY('+Math.max(0,dy*.84)+'px) scale('+(1-Math.min(.15,Math.max(0,dy)/main.clientHeight*.35))+')':'translateX('+offset+'px)'
 }
}
function finishSwipe(e){
 const s=swipe
 if(!s||(e&&e.pointerId!==s.id))return
 if(e&&e.type==='lostpointercapture'&&e.target!==s.root)return
 swipe=null
 if(!s.locked)return
 const origin=s.target.style.transform
 s.target.style.transform=''
 if(e&&e.type==='pointerup'&&s.source===page&&s.target.isConnected){
  const dx=e.clientX-s.x,dist=Math.abs(dx)
  const flick=dist>=34&&dist/Math.max(1,e.timeStamp-s.time)>.48
  if(s.down){
   const dy=e.clientY-s.y
   if(dy>Math.abs(dx)*1.35&&dy>=Math.min(84,Math.max(52,main.clientHeight*.13))){
    s.target.style.transform=origin
    back();return
   }
  }else if(dist>Math.abs(e.clientY-s.y)&&(dist>=Math.min(88,s.width*.18)||flick)){
   if(s.song!==null){
    if(st[0]===s.song)skipTrack(dx<0?1:-1)
   }else{
    const next=tabs[s.tab-Math.sign(dx)]
    if(next){go(next,null,dx);return}
   }
  }
 }
 if(origin)motion(s.target,[{transform:origin},{transform:'none'}],220)
}
for(const root of [main,footer]){
 root.addEventListener('pointerdown',beginSwipe)
 root.addEventListener('pointermove',moveSwipe)
 root.addEventListener('dragstart',e=>{if(swipe)e.preventDefault()})
 for(const event of ['pointerup','pointercancel','lostpointercapture'])root.addEventListener(event,finishSwipe)
 root.addEventListener('click',e=>{
  if(blockTap&&e.detail){blockTap=false;e.preventDefault();e.stopPropagation()}
 },true)
}
window.addEventListener('blur',()=>finishSwipe())
function bar(){
 const t=current()
 footer.hidden=page=='Player'
 const mini=footer.querySelector('.mini')
 if(!t){if(mini)mini.remove()}
 else if(!footer.hidden){
  const item=mini||document.createElement('div')
  item.className='mini'
  if(!mini)footer.prepend(item)
  const id=JSON.stringify([t[0],t[1],t[2],t[7]])
  if(item.dataset.key!==id){
   item.dataset.key=id
   item.innerHTML=art(t)+btn('Player',null,'info',info(t))+btn('toggle',st[1]?'pause':'play')+btn('next','next')
  }
  const miniToggle=item.querySelector('[data-do=toggle]')
  const playLabel=st[1]?'pause':'play'
  if(miniToggle.getAttribute('aria-label')!==playLabel){
   miniToggle.setAttribute('aria-label',playLabel)
   miniToggle.innerHTML=icon(playLabel)
   motion(item.querySelector('[data-do=toggle] svg'),[{transform:'scale(.65)'},{transform:'none'}],220)
  }
 }
 if(!start)select(['Artists','Albums','Favorites','Collection'].includes(page)?2:tabs.indexOf(page)<0?selected:tabs.indexOf(page))
}
function header(){
 const tint=page==='Player'&&document.body.classList.contains('tinted')
 document.body.className=(dark?'dark ':'')+(page=='Player'?'player':'')+(tint?' tinted':'')
 $('header').innerHTML=(['Player','Details','Editor'].includes(page)?btn('back','back'):'')+'<strong>'+(page=='Player'?'':'Groove')+'</strong>'+btn('Settings','more')+btn('theme',dark?'sun':'moon')
}
function render(){
 main.classList.toggle("swipeable",tabs.includes(page))
 if(page!=='Player')document.body.classList.remove('tinted')
 header();bar()
 if(page==='Details'){drawEditor();return}
 if(page==='Editor'){
  main.innerHTML='<h1>Edit music</h1><p>Select a song to edit its details or cover.</p><input type="search" aria-label="Find a song" placeholder="Song, artist or album"><section id="matches"></section>'
  const input=main.querySelector('input');input.value=editSearch
  input.oninput=()=>{editSearch=input.value;editList()};editList();return
 }
 const t=current()
 let html=`<h1>${page}</h1>`
 if(page=='Settings')html+=btn('Editor',null,'pill','Edit covers and song details')+'<h2>Music &amp; Download</h2><p>Indexed audio from both folders and their subfolders on internal storage.</p>'+btn('refreshLibrary',null,'pill','Refresh library')+btn('settings',null,'pill','Android permissions')+'<h2>Groove '+esc(Groove.installedVersion?.()||'')+'</h2>'+btn('updates',null,'pill','Check for updates')
 else if(page=='Insights'){
   const [days,ranks,total]=JSON.parse(Groove.insights())
   html+=weekChart(days)+`<h2>Top tracks</h2><p>All time · ${minutes(total)} min</p>`
   const map=new Map(tracks.map(t=>[t[0],t]))
   html+=(ranks.filter(([id,v])=>v&&map.has(id)).sort((a,b)=>b[1]-a[1]).slice(0,10).map(([id,v])=>btn('song:'+id,null,'row',art(map.get(id))+info(map.get(id))+`<small>${minutes(v)} min</small>`)).join('')||'<p>Play a track to see it here.</p>')
 }else if(!tracks.length){
   html+='<div class="hero"><b>Afterglow<br>Sessions</b></div><h2>Your music, offline.</h2><p>Groove looks for audio in Music and Download, including subfolders.</p>'
   html+=problem=='permission'?btn('grant',null,'pill','Allow audio access')+btn('settings',null,'pill','Open permissions'): '<p>No indexed audio found.</p>'+btn('refreshLibrary',null,'pill','Refresh library')
 }else if(page=='Home'){
   const recent=tracks.filter(t=>t[5]).sort((a,b)=>b[5]-a[5])
   html+='<p>Your music, offline.</p>'+btn('mix',null,'hero','<b>Afterglow<br>Sessions<span>YOUR LOCAL MIX</span></b>'+icon('play'))+
   '<h2>'+(recent.length?'Recently played':'From your library')+'</h2><div class="tiles">'+(recent.length?recent:tracks).slice(0,12).map(t=>btn('song:'+t[0],null,'tile',art(t)+`<b>${esc(t[1])}</b><small>${esc(t[2])}</small>`)).join('')+'</div><h2>Your library</h2><div class="grid">'+btn('Library','Library','','Songs · '+tracks.length)+btn('Favorites','heart','','Favorites')+btn('Artists',null,'','Artists')+btn('Albums',null,'','Albums')+'</div>'
 }else if(page=='Player'&&t){
   html='<section class="deck"><div class="sleeve">'+art(t,'cover')+'</div><div class="controls">'+'<div class="line">'+info(t)+btn('fav','heart',t[6]?'on':'','',t[6])+'</div>'+timeline()+'<div class="buttons">'+btn('shuffle','shuffle',st[5]?'on':'')+btn('prev','prev')+btn('toggle',st[1]?'pause':'play','big')+btn('next','next')+btn('repeat','repeat',st[6]?'on':'')+'</div>'+btn('Queue','Library','pill','Play queue')+'</div></section>'
 }else if(page=='Search')html+='<input type="search" placeholder="Songs, artists or albums" aria-label="Search"><section></section>'
 else if(page=='Artists'||page=='Albums'){
   const col=page=='Artists'?2:3
   html+=[...new Set(tracks.map(t=>t[col]))].map(v=>btn('group:'+tracks.findIndex(t=>t[col]==v),null,'pill',esc(v||'Unknown'))).join('')
 }else if(page=='Queue')html+=queueList()
 else if(page=='Collection')html='<h1 class="collectionName">'+esc(filter[1]||'Unknown')+'</h1>'+rows(tracks.filter(t=>t[filter[0]]==filter[1]))
 else html+=rows(page=='Favorites'?tracks.filter(t=>t[6]):tracks)
 main.innerHTML=html
 mountSeek()
 if(page==='Player')main.classList.toggle('scrollable',main.scrollHeight>main.clientHeight+2)
 if(page=='Search'&&$('input')){$('input').oninput=search;search()}
}
function search(){if($('input[type=search]'))$('section').innerHTML=rows(tracks.filter(t=>t.slice(1,4).join(' ').toLowerCase().includes($('input').value.toLowerCase())))}
function timeline(){
 return `<div class="timeline">
  <div class="scrub">
   <input aria-label="Seek" type="range" min="0" max="${Math.max(0,st[3])}" value="${st[2]}" ${st[3]>0?'':'disabled'}>
   <span class="stamp" aria-hidden="true"></span>
  </div>
  <div class="clocks"><small id="at"></small><small id="left"></small></div>
 </div>`
}
let dragging=false,frame=0,syncedAt=0
function mountSeek(){
 cancelAnimationFrame(frame)
 dragging=false
 const slider=$('.scrub input')
 if(!slider)return
 const wrap=slider.parentNode,stamp=wrap.querySelector('.stamp'),at=$('#at'),left=$('#left')
 const duration=+slider.max
 function paint(ms){
  const pos=Math.min(duration,Math.max(0,Math.round(ms)))
  const percent=duration?100*pos/duration:0
  wrap.style.setProperty('--progress',percent+'%')
  const label=time(pos)
  if(at.textContent!==label){
   at.textContent=stamp.textContent=label
   slider.setAttribute('aria-valuetext',label+' of '+time(duration))
  }
  const rest=duration?'−'+time(Math.ceil((duration-pos)/1000)*1000):'–:––'
  if(left.textContent!==rest)left.textContent=rest
 }
 function sync(){
  cancelAnimationFrame(frame)
  if(dragging||!slider.isConnected)return
  const elapsed=st[1]&&!reduced.matches?Math.min(1000,performance.now()-syncedAt):0
  slider.value=st[2]+elapsed
  paint(+slider.value)
  if(st[1]&&!reduced.matches&&elapsed<1000&&+slider.value<duration)frame=requestAnimationFrame(sync)
 }
 slider.sync=sync
 let pointer=null
 function scrub(e){
  const box=slider.getBoundingClientRect()
  const fraction=(e.clientX-box.left-7.5)/Math.max(1,box.width-15)
  slider.value=duration*Math.max(0,Math.min(1,fraction))
  paint(+slider.value)
 }
 wrap.onpointerdown=e=>{
  if(!e.isPrimary||e.button!==0||slider.disabled)return
  e.preventDefault()
  pointer=e.pointerId
  dragging=true
  wrap.classList.add('seeking')
  wrap.closest('.controls').classList.add('scrubbing')
  wrap.setPointerCapture(pointer)
  scrub(e)
 }
 wrap.onpointermove=e=>{if(pointer===e.pointerId)scrub(e)}
 wrap.onpointerup=e=>{
  if(pointer!==e.pointerId)return
  scrub(e)
  slider.onchange()
  end()
 }
 slider.oninput=()=>paint(+slider.value)
 slider.onkeydown=e=>{
  if(!['ArrowLeft','ArrowRight','ArrowDown','ArrowUp'].includes(e.key))return
  e.preventDefault()
  slider.value=+slider.value+(['ArrowRight','ArrowUp'].includes(e.key)?5000:-5000)
  slider.onchange()
 }
 slider.onchange=()=>{
  st[2]=+slider.value
  syncedAt=performance.now()
  paint(st[2])
  cmd('seek',st[2])
 }
 function end(){
  pointer=null
  dragging=false
  wrap.classList.remove('seeking')
  wrap.closest('.controls').classList.remove('scrubbing')
  sync()
 }
 wrap.onlostpointercapture=wrap.onpointercancel=e=>{if(pointer===e.pointerId)end()}
 sync()
}
function statusUpdate(a){
 const before=st, switched=st[0]!==a[0], changed=[0,1,3,5,6].some(i=>st[i]!=a[i])
 st=a
 if(page==='Queue'&&(switched||JSON.stringify(before[7])!==JSON.stringify(a[7])))render()
 syncedAt=performance.now()
 if(a[4]){clearTimeout(flash);$('aside').hidden=false;$('aside').textContent=a[4];flash=setTimeout(()=>$('aside').hidden=true,3500)}
 if(switched){
  const full=page==='Player', selector=full?'.cover':'.mini img'
  const snapshot=coverSnapshot($(selector))
  const dir=pendingSkip&&performance.now()-pendingSkip.time<2000?pendingSkip.direction:1
  pendingSkip=null
  clearFlight()
  if(full)render();else bar()
  if(snapshot&&current()){
   flyCover(snapshot,$(selector),dir)
   motion($(full?'.controls .info':'.mini .info'),[{opacity:.05,transform:'translateX('+dir*36+'px)'},{opacity:1,transform:'none'}],300)
  }
 }else if(changed&&page==='Player'&&$('.deck')){
  const toggle=$('.big')
  if(before[1]!==a[1]){
   const key=a[1]?'pause':'play'
   toggle.innerHTML=icon(key)
   toggle.setAttribute('aria-label',key)
   motion(toggle.firstElementChild,[{opacity:.3,transform:'scale(.6)'},{transform:'scale(1.09)',offset:.65},{opacity:1,transform:'none'}],245)
  }
  for(const [key,index] of [['shuffle',5],['repeat',6]]){
   const button=$('[data-do='+key+']')
   button.classList.toggle('on',a[index])
   if(before[index]!==a[index])motion(button.firstElementChild,[{transform:'scale(.75)'},{transform:'scale(1.16)',offset:.6},{transform:'none'}],280)
  }
  if(before[3]!==a[3]){$('.timeline').outerHTML=timeline();mountSeek()}
 }else if(changed)bar()
 const slider=$('.scrub input')
 if(slider)slider.sync()
}
document.addEventListener('click',e=>{
 const plot=e.target.closest('.chart svg')
 if(plot){
  const rect=plot.getBoundingClientRect()
  const x=(e.clientX-rect.left)*302/rect.width
  chooseDay(Math.round((x-7)*(plot.querySelectorAll('circle').length-1)/288))
  return
 }
 const el=e.target.closest('button');if(!el)return
 const [k,n]=el.dataset.do.split(':')
 if(k==='edit'){openEditor(tracks.find(t=>t[0]==n));return}
 if(k==='picture'){cmd('picture',draft.id);return}
 if(k==='original'){draft.whole=false;delete draft.crop;draft.picture='original';drawEditor();return}
 if(k==='save'){submitTags(false);return}
 if(k==='reset'){
  el.textContent='Tap again to restore this song';el.dataset.do='confirmReset';return
 }
 if(k==='confirmReset'){submitTags(true);return}
 if(k==='period'){
  if(period!==+n){period=+n;dayOffset=0;render();animateWeek()}
  return
 }
 if(k==='peak'){chooseDay(+n);return}
 if(k==='day'){chooseDay(document.querySelectorAll('.chart circle').length-1-dayOffset+Number(n));return}
 if(k=='theme'){dark=!dark;cmd('dark');header();motion($('[data-do=theme] svg'),[{transform:'rotate(-100deg) scale(.6)'},{transform:'none'}],430)}
 else if(k=='back')back()
 else if(k=='group'){const i=page=='Artists'?2:3;go('Collection',null,0,[i,tracks[n][i]])}
 else if(k=='song'||k=='mix'){
   const t=k=='song'?tracks.find(t=>t[0]==n):tracks[Math.floor(Math.random()*tracks.length)]
   if(k=='mix'&&!st[5])cmd('shuffle')
   t[5]=Date.now();cmd('play',t[0]);st=[t[0],false,0,t[4],'',st[5],st[6],queueIds().filter(v=>v!==t[0])];go('Player',el.querySelector('img'))
 }else if(k==='next'||k==='prev')skipTrack(k==='next'?1:-1)
 else if(k=='fav'){let t=current();t[6]=!t[6];cmd('fav',t[0]);el.classList.toggle('on',t[6]);el.innerHTML=icon('heart',t[6]);motion($('[data-do=fav] svg'),[{transform:'scale(.75)'},{transform:'scale(1.32)'},{transform:'none'}],350)}
 else if(k=='refreshLibrary'){go('Home');cmd(k)}
 else if(/^[A-Z]/.test(k))go(k)
 else cmd(k)
})
header();main.innerHTML='<h2>Finding your music…</h2>'



let draft=null,editSearch=''
function editList(){
 const results=tracks.filter(t=>t.slice(1,4).join(' ').toLowerCase().includes(editSearch.toLowerCase()))
 $('#matches').innerHTML=results.map(t=>btn('edit:'+t[0],null,'row',art(t)+info(t)+'<span>›</span>')).join('')||'<p>No matching songs.</p>'
}
function openEditor(t){
 draft={id:t[0],title:t[1],artist:t[2],album:t[3],picture:'',whole:false}
 go('Details')
}
function drawEditor(){
 const t=tracks.find(t=>t[0]===draft.id)
 if(!t){main.innerHTML='<p>Track unavailable.</p>'+btn('Editor',null,'pill','Back to songs');return}
 draft.releaseDate??=t[11]||''
 draft.genre??=t[12]||''
 const pic=draft.picture==='original'?'<img class="editArt" alt="" src="/art/'+draft.id+'?original=1">':
 draft.picture?'<img class="editArt" alt="" src="/art/'+draft.id+'?draft='+encodeURIComponent(draft.picture)+'">':art(t,'editArt')
 main.innerHTML='<h1>Song details</h1><div class="editTop">'+pic+'<div>'+btn('picture',null,'pill','Choose cover')+btn('original',null,'pill','Use original art')+'</div></div>'+
 '<div id="scope"></div>'+songFields.map(([k,label])=>'<label class="field">'+label+'<input maxlength="500" type="text" id="'+k+'"></label>').join('')+
 '<p class="note">Changes stay in Groove. Original files are untouched.</p>'+btn('save',null,'pill primary','Save changes')+btn('reset',null,'pill','Restore original details and cover')+'<p id="feedback" role="status"></p>'
 for(const [key] of songFields){
  const el=$('#'+key);el.value=draft[key]||''
  el.oninput=()=>{draft[key]=el.value;if(key==='artist'){draft.whole=false;scope()}}
 }
 if(draft.crop!=null){
  const image=$('.editTop img')
  const adjust=()=>{
   if(!image.isConnected||image.naturalWidth===image.naturalHeight||$('#cropPosition'))return
   const horizontal=image.naturalWidth>image.naturalHeight
   const label=document.createElement('label')
   label.className='cropControl'
   label.innerHTML='Square crop · '+(horizontal?'Left to right':'Top to bottom')+'<input id="cropPosition" type="range" min="0" max="100">'
   $('#scope').before(label)
   const range=$('#cropPosition')
   range.value=draft.crop
   range.oninput=()=>{
    draft.crop=+range.value
    image.style.objectPosition=range.value+'% '+range.value+'%'
   }
   range.oninput()
  }
  image.onload=adjust
  if(image.complete)adjust()
 }
 scope()
}
function artistKey(name){
 return (name||'').trim().replace(/\s+/g,' ').normalize('NFC').toLowerCase()
}
function artistIds(){
 const artist=artistKey(draft.artist)
 if(!artist||['unknown','<unknown>','unknown artist','<unknown artist>'].includes(artist))return [draft.id]
 return tracks.filter(t=>t[0]===draft.id||artistKey(t[2])===artist).map(t=>t[0])
}
function scope(){
 const count=artistIds().length-1
 const slot=$('#scope')
 slot.textContent=''
 if(!draft.picture||!count){draft.whole=false;return}
 slot.innerHTML='<label class="apply"><input type="checkbox" id="whole"><span></span></label>'
 const action=draft.picture==='original'?'Restore original covers for':'Apply cover to'
 slot.querySelector('span').textContent=action+' all songs by '+draft.artist.trim()+' ('+count+' other '+(count===1?'song':'songs')+')'
 const box=$('#whole')
 box.checked=draft.whole
 box.onchange=()=>draft.whole=box.checked
}
function picked(id,token){
 if(page!=='Details'||draft.id!==id)return
 if(!token){$('#feedback').textContent='Could not load this image. Try a different one.';return}
 draft.whole=false;draft.picture=token;draft.crop=50;drawEditor()
}
function submitTags(reset){
 if(!reset&&!(draft.title||'').trim()){$('#title').focus();$('#feedback').textContent='Enter a song title.';return}
 const form={...draft,reset,ids:!reset&&draft.picture&&draft.whole?artistIds():[draft.id]}
 main.querySelectorAll('button').forEach(b=>b.disabled=true)
 Groove.saveTags(draft.id,JSON.stringify(form))
}
function saved(id,ok){
 if(page!=='Details'||draft.id!==id)return
 if(!ok){drawEditor();$('#feedback').textContent='Unable to save. Check storage and try again.';return}
 back()
 const toast=$('aside');toast.hidden=false;toast.textContent='Saved in Groove'
 clearTimeout(flash);flash=setTimeout(()=>toast.hidden=true,2000)
}
// Sample artwork locally. Keep the original Sage gradient for missing covers.
function shadeCover(img){
 if(img.matches('.cover')&&img.isConnected&&!img.src.includes('/art/')){
  const old=getComputedStyle(document.body).backgroundImage
  document.body.classList.remove('tinted')
  dissolveBackground(old)
  return
 }
 if(!img.matches('.cover')||!img.isConnected||!img.src.includes('/art/'))return
 try{
  const canvas=document.createElement('canvas')
  canvas.width=canvas.height=16
  const ctx=canvas.getContext('2d');ctx.drawImage(img,0,0,16,16)
  const pixels=ctx.getImageData(0,0,16,16).data
  const zones=[[0,0,0,0],[0,0,0,0]]
  for(let i=0;i<pixels.length;i+=4){
   const z=zones[i<512?0:1],r=pixels[i],g=pixels[i+1],b=pixels[i+2]
   const weight=1+(Math.max(r,g,b)-Math.min(r,g,b))/32
   z[0]+=r*weight;z[1]+=g*weight;z[2]+=b*weight;z[3]+=weight
  }
  const old=getComputedStyle(document.body).backgroundImage
  zones.forEach((z,i)=>{
   const values=z.slice(0,3).map(v=>v/z[3])
   const scale=(i?72:110)/Math.max(100,...values)
   document.body.style.setProperty('--art'+i,'rgb('+values.map(v=>Math.round(9+v*scale)).join(',')+')')
  })
  document.body.classList.add('tinted')
  if(old!==getComputedStyle(document.body).backgroundImage)dissolveBackground(old)
 }catch(e){document.body.classList.remove('tinted')}
}
document.addEventListener('load',e=>{if(e.target.tagName==='IMG')shadeCover(e.target)},true)

// One delegated long press recognizer for all song surfaces.
const optionsSheet=document.createElement('dialog')
optionsSheet.id='songOptions'
optionsSheet.setAttribute('aria-label','Song options')
document.body.append(optionsSheet)
Object.assign(paths,{
 pencil:'M4 16L16 4a2.8 2.8 0 0 1 4 4L8 20l-5 1zM14 6l4 4',
 first:'M4 4H20M4 9H14M4 14H10M14 12V21L21 16.5Z',
 enqueue:'M3 5H21M3 10H13M3 15H9M17 13V21M13 17H21',
 unqueue:'M3 5H21M3 10H13M3 15H9M13 17H21',
 album:'M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0M15 12a3 3 0 1 1-6 0 3 3 0 1 1 6 0',
 artist:'M16 7a4 4 0 1 1-8 0 4 4 0 1 1 8 0M4 21q0-8 8-8t8 8',
 share:'M12 15V2M7 7l5-5 5 5M6 10H4v11h16V10h-2',
 details:'M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0M12 11v6M12 7v.5',
 close:'M6 6l12 12M6 18L18 6'
})
let hold=null,swallow=false,optionId=null
function heldTrack(el){
 const row=el.closest('[data-do^="song:"],[data-do^="edit:"]')
 if(row)return tracks.find(t=>t[0]===Number(row.dataset.do.split(':')[1]))
 if(el.closest('.mini img,.mini .info,.sleeve,.controls .info'))return current()
}
function cancelHold(){if(hold)clearTimeout(hold.timer);hold=null}
function queueIds(){return st[7]||[]}
function queueList(){
 const byId=new Map(tracks.map(t=>[t[0],t]))
 const entries=queueIds().map(id=>byId.get(id)).filter(Boolean)
 return (current()?'<h2>Now playing</h2>'+rows([current()]):'')+
 '<h2>Up next</h2>'+(entries.length?rows(entries):'<p>Hold a song to add it here.</p>')+
 '<h2>Library</h2>'+rows(tracks.filter(t=>!queueIds().includes(t[0])&&t!==current()))
}
function closeOptions(chosen=""){
 if(!optionsSheet.open)return
 if(suggestion&&Groove.keepCover)Groove.keepCover(optionId,chosen)
 else if(recognitionRequest)Groove.identify(optionId,0)
 recognitionRequest=0;suggestion=null
 optionsSheet.close()
 optionId=null
}
function option(action,key,name,filled=false){
 return '<button data-option="'+action+'">'+icon(key,filled)+'<span>'+name+'</span></button>'
}
function showOptions(t,details=false){
 cancelHold()
 if(!t)return
 optionId=t[0]
 const queued=queueIds().includes(optionId)
 const title='<div class="songHead">'+art(t)+info(t)+'<button data-option="close" aria-label="Close">'+icon('close')+'</button></div>'
 let html=''
 if(details){
  const labels=[['Title',t[1]],['Artist',t[2]],['Album',t[3]],['Release date',t[11]],['Genre',t[12]],['Duration',time(t[4])],['File',t[8]],['Size',t[9]?(t[9]/1048576).toFixed(2)+' MB':''],['Format',t[10]]]
  html='<dl>'+labels.map(([k,v])=>'<dt>'+k+'</dt><dd>'+esc(v||'Unknown')+'</dd>').join('')+'</dl>'+option('options','back','Back to options')
 }else{
  html=option('listen','play','Play now')+option('first','first','Play next')+
    (queued?option('unqueue','unqueue','Remove from queue'):option('enqueue','enqueue','Add to queue'))+
    option('favorite','heart',t[6]?'Remove from favorites':'Add to favorites',t[6])+
    option('editSong','pencil','Edit song')+option('findSongs','Search','Find Song Details')+option('findCover','album','Find Cover')+option('identify','Search','Identify song')+option('album','album','Go to album')+option('artist','artist','Go to artist')+
    option('share','share','Share audio file')+option('details','details','Song details')
 }
 optionsSheet.innerHTML='<div class="sheetBody">'+title+html+'</div>'
 if(!optionsSheet.open){
  if(document.activeElement?.tagName==='INPUT')document.activeElement.blur()
  optionsSheet.showModal()
  motion(optionsSheet,[{transform:'translateY(100%)',opacity:.45},{transform:'none',opacity:1}],310)
 }
 optionsSheet.scrollTop=0
}
function fireHold(){
 const h=hold
 if(!h||!h.el.isConnected||h.page!==page||swipe?.locked||heldTrack(h.el)?.[0]!==h.id){cancelHold();return}
 const t=heldTrack(h.el)
 swipe=null;swallow=true
 cmd('hold');showOptions(t)
}
document.addEventListener('pointerdown',e=>{
 cancelHold()
 swallow=false
 if(optionsSheet.open||!e.isPrimary||e.button!==0)return
 const t=heldTrack(e.target)
 if(t)hold={el:e.target,id:t[0],page,x:e.clientX,y:e.clientY,pointer:e.pointerId,timer:setTimeout(fireHold,480)}
},true)
document.addEventListener('pointermove',e=>{
 if(hold&&(e.pointerId!==hold.pointer||Math.hypot(e.clientX-hold.x,e.clientY-hold.y)>9))cancelHold()
},true)
for(const event of ['pointerup','pointercancel','scroll'])document.addEventListener(event,cancelHold,true)
window.addEventListener('blur',cancelHold)
document.addEventListener('contextmenu',e=>{
 const t=heldTrack(e.target)
 if(!t)return
 e.preventDefault()
 if(hold&&!swipe?.locked)fireHold()
 else if(!optionsSheet.open&&!swipe?.locked&&(e.button===2||e.pointerType==='mouse'))showOptions(t)
})
document.addEventListener('keydown',e=>{
 if(e.key==='ContextMenu'||e.shiftKey&&e.key==='F10'){
  const t=heldTrack(e.target)
  if(t){e.preventDefault();showOptions(t)}
 }
})
document.addEventListener('click',e=>{
 if(swallow&&e.detail){swallow=false;e.preventDefault();e.stopImmediatePropagation()}
},true)
optionsSheet.addEventListener('cancel',e=>{e.preventDefault();closeOptions()})
function notifyAction(message){
 const toast=$('aside');toast.hidden=false;toast.textContent=message
 clearTimeout(flash);flash=setTimeout(()=>toast.hidden=true,1600)
}
optionsSheet.addEventListener('click',e=>{
 e.stopPropagation()
 if(e.target===optionsSheet){closeOptions();return}
 const action=e.target.closest('[data-option]')?.dataset.option
 if(!action)return
 const t=tracks.find(t=>t[0]===optionId)
 if(action==='close'||!t){closeOptions();return}
 if(action==='details'||action==='options'){showOptions(t,action==='details');return}
 if(songAction(action,t)||identifyAction(action,t))return
 closeOptions()
 const id=t[0]
 if(action==='editSong'){openEditor(t);return}
 if(action==='listen'){
  t[5]=Date.now();cmd('play',id)
  st=[id,false,0,t[4],'',st[5],st[6],queueIds().filter(v=>v!==id)]
  if(page==='Player')render();else go('Player')
 }else if(action==='favorite'){
  t[6]=!t[6];cmd('fav',id)
  if(page==='Favorites'||page==='Player')render()
  notifyAction(t[6]?'Added to favorites':'Removed from favorites')
 }else if(action==='album'||action==='artist'){
  const col=action==='artist'?2:3
  go('Collection',null,0,[col,t[col]])
 }else if(action==='share')cmd('share',id)
 else{
  cmd(action,id)
  notifyAction(action==='first'?'Playing next':action==='enqueue'?'Added to queue':'Removed from queue')
 }
})

let recognitionSequence=0,recognitionRequest=0,suggestion=null
function coverResult(id,request,token,source){
 if(!optionsSheet.open||optionId!==id||!suggestion?.loading||suggestion.request!==request)return
 if(suggestion.songs){
  if(!token)suggestion.loading=false
  else for(const row of suggestion.rows)if(row.art===source)row.picture=token
  updateSongArt()
  return
 }
 if(!token){suggestion.loading=false;suggestion.message=source}
 else if(!suggestion.covers.some(x=>x.token===token)){
  suggestion.covers.push({token,source})
  if(suggestion.chosen===null)suggestion.chosen=token
 }
 paintCovers()
}
function paintCovers(){
 const box=$('#coverChoices')
 if(!box||!suggestion)return
 const {covers,chosen,loading}=suggestion
 if(suggestion.onlyArt){
  $('#reviewCover').hidden=!covers.length
  if(!covers.length){
   box.innerHTML='<p role="status">'+esc(loading?'Looking for covers…':suggestion.message||'Could not load the artwork. Try another search.')+'</p>'
   return
  }
 }
 const left=box.querySelector('.coverStrip')?.scrollLeft||0
 const enabled=$('#useArtwork')?.checked??true
 box.innerHTML='<div class="choiceTitle"><b>Choose cover</b><small aria-live="polite">'+(loading?'Looking for covers…':covers.length?covers.length+' available':'')+'</small></div>'+
  (covers.length?'<div class="coverStrip">'+covers.map(({token,source},i)=>
   '<button data-option="artChoice" data-index="'+i+'" aria-pressed="'+(chosen===token&&enabled)+'"><img alt="" src="/art/'+optionId+'?draft='+encodeURIComponent(token)+'"><span>'+esc(source)+'</span></button>').join('')+
   '</div><label><input type="checkbox" id="useArtwork" '+(enabled?'checked':'')+'> Use suggested cover</label>':
   '<p>'+(loading?'You can review the details while covers load.':'No cover found. Your current artwork will stay in place.')+'</p>')
 const strip=box.querySelector('.coverStrip')
 if(strip){
  strip.scrollLeft=left
  const check=$('#useArtwork')
  check.onchange=()=>strip.querySelectorAll('button').forEach((button,i)=>button.setAttribute('aria-pressed',String(check.checked&&covers[i].token===suggestion.chosen)))
  strip.querySelectorAll('button').forEach((button,i)=>button.onclick=()=>{
   suggestion.chosen=covers[i].token
   check.checked=true
   check.onchange()
  })
 }
}
function identifyPanel(t,message='',busy=false){
 const current='<div class="songHead">'+art(t)+info(t)+'</div>'
 const notice='Send up to 10 seconds of this song to AudD? Groove may fetch covers from Apple Music, Deezer and the Cover Art Archive. Test access is limited to 10 requests a day.'
 let body='<p role="status">'+esc(message||notice)+'</p>'
 if(suggestion){
  body='<h2>Suggested details</h2><div class="matchText"><b>'+esc(suggestion.title)+'</b><p>'+esc(suggestion.artist||t[2])+' · '+esc(suggestion.album||t[3]||'Unknown')+'</p></div>'+
   '<div id="coverChoices"></div>'+option('reviewMatch','pencil','Review in editor')
 }else if(!busy){
  if(message)body+='<p>'+notice+'</p>'
  body+=option('sendClip','Search','Send clip and identify')
 }
 optionsSheet.innerHTML='<div class="sheetBody recognition"><h2>Identify song</h2>'+current+body+option('close','close',busy?'Dismiss':'Cancel')+'</div>'
 if(suggestion)paintCovers()
 optionsSheet.scrollTop=0
}
function recognitionResult(id,request,match,message){
 if(!optionsSheet.open||id!==optionId||!recognitionRequest||request!==recognitionRequest)return
 recognitionRequest=0
 const t=tracks.find(t=>t[0]===id)
 if(!t){closeOptions();return}
 suggestion=match?.title?{...match,request,covers:match.picture?[{token:match.picture,source:'Apple Music'}]:[],chosen:match.picture||null}:null
 identifyPanel(t,message||'No match found.')
}
const songFields=[['title','Title'],['artist','Artist'],['album','Album'],['releaseDate','Release date'],['genre','Genre']]
function songResults(id,request,rows,message){
 if(!optionsSheet.open||optionId!==id||!suggestion?.songs||suggestion.request!==request)return
 suggestion.rows=rows
 suggestion.loading=rows.some(row=>row.art!=='')
 $('#songStatus').textContent=message||'Choose a recording to review its details.'
 $('#songMatches').innerHTML=rows.map((row,i)=>
  '<button data-option="match'+i+'" aria-pressed="false"><span class="matchArt">'+icon('album')+'</span><span><b>'+esc(row.title)+'</b><small>'+esc(row.artist)+'</small><small>'+esc([row.album,row.releaseDate.slice(0,4)].filter(Boolean).join(' · '))+'</small></span></button>').join('')
}
function updateSongArt(){
 const {rows,selected,loading}=suggestion
 rows.forEach((row,i)=>{
  const box=$('[data-option=match'+i+'] .matchArt')
  if(row.picture&&!box.querySelector('img'))box.innerHTML='<img alt="" src="/art/'+optionId+'?draft='+encodeURIComponent(row.picture)+'">'
 })
 const row=rows[selected],slot=$('#songArt')
 if(!row||!slot||$('#includePicture'))return
 if(row.picture)slot.innerHTML='<label><input type="checkbox" id="includePicture"> Replace my cover</label>'
 else slot.textContent=row.art&&loading?'Loading cover…':'Current cover will be kept.'
}
function songAction(action,t){
 if(action==='findSongs'){
  const file=(t[8]||'').split('/').pop().replace(/\.[^.]+$/,'').replace(/_/g,' ').trim()
  optionsSheet.innerHTML='<div class="sheetBody recognition artSearch songLookup"><h2>Find Song Details</h2>'+
   '<label for="artQuery">Song title, artist or filename</label><input id="artQuery" type="text" maxlength="200" enterkeyhint="search">'+
   (file?option('useFile','pencil','Use filename'):'')+
   '<p>Only your search text goes to Apple. No audio or AudD requests.</p>'+
   option('lookupSongs','Search','Search Apple Music')+'<p role="status" id="songStatus"></p><div id="songMatches"></div><div id="songReview"></div>'+option('close','close','Cancel')+'</div>'
  const field=$('#artQuery')
  field.value=(t[1]||file).slice(0,200)
  field.onkeydown=e=>{if(e.key==='Enter'&&!e.isComposing){e.preventDefault();$('[data-option=lookupSongs]').click()}}
  field.oninput=()=>{
   if(suggestion){Groove.keepCover(t[0],'');suggestion=null}
   for(const id of ['songMatches','songReview','songStatus'])$('#'+id).textContent=''
  }
  if(file)$('[data-option=useFile]').onclick=()=>{field.value=file.slice(0,200);field.oninput();field.focus()}
  optionsSheet.scrollTop=0
  return true
 }
 if(action==='useFile')return true
 if(action==='lookupSongs'){
  const field=$('#artQuery'),query=field.value.trim()
  if(!query){$('#songStatus').textContent='Enter a song title or filename.';field.focus();return true}
  if(suggestion?.loading&&suggestion.query===query)return true
  field.blur();field.oninput()
  suggestion={songs:true,query,loading:true,request:++recognitionSequence,rows:[]}
  $('#songStatus').textContent='Searching Apple Music…'
  Groove.findSongs(t[0],suggestion.request,query)
  return true
 }
 if(/^match\d+$/.test(action)&&suggestion?.songs){
  const i=Number(action.slice(5)),row=suggestion.rows[i]
  suggestion.selected=i
  $('#songMatches').querySelectorAll('button').forEach((b,j)=>b.setAttribute('aria-pressed',String(i===j)))
  const review=$('#songReview')
  review.innerHTML='<h2>Choose details to update</h2>'+songFields.filter(([key])=>row[key]).map(([key,label])=>
   '<label><input type="checkbox" checked id="include_'+key+'"><span><small>'+label+'</small>'+esc(row[key])+'</span></label>').join('')+
   '<div id="songArt"></div>'+option('applySong','pencil','Review in editor')
  updateSongArt()
  review.scrollIntoView({block:'nearest'})
  return true
 }
 if(action==='applySong'&&suggestion?.songs){
  const row=suggestion.rows[suggestion.selected]
  const picture=$('#includePicture')?.checked?row.picture:''
  draft={id:t[0],title:t[1],artist:t[2],album:t[3],releaseDate:t[11]||'',genre:t[12]||'',picture,whole:false}
  for(const [key] of songFields)if($('#include_'+key)?.checked)draft[key]=row[key]
  closeOptions(picture);go('Details')
  return true
 }
 return false
}

function identifyAction(action,t){
 if(action==='findCover'){
  optionsSheet.innerHTML='<div class="sheetBody recognition artSearch"><h2>Find Cover</h2>'+
   '<label for="artQuery">Song title or artist</label><input id="artQuery" type="text" maxlength="200" enterkeyhint="search">'+
   '<p>Search by text without sending audio or using AudD.</p>'+
   '<div id="applePanel">'+
   option('searchArt','Search','Search Apple Music')+option('gallery','album','Choose from Gallery')+'<div id="coverChoices"></div>'+
   '<div id="reviewCover" hidden>'+option('reviewMatch','pencil','Review in editor')+'</div></div>'+option('close','close','Cancel')+'</div>'
  const field=$('#artQuery')
  field.value=[t[1],t[2]].filter(v=>v&&!/^<?unknown( artist)?>?$/i.test(v.trim())).join(' ').slice(0,200)
  field.onkeydown=e=>{if(e.key==='Enter'&&!e.isComposing){e.preventDefault();$('[data-option=searchArt]').click()}}
  optionsSheet.scrollTop=0
  return true
 }
 if(action==='gallery'){
  closeOptions()
  openEditor(t)
  cmd('picture',t[0])
  return true
 }
 if(action==='searchArt'){
  const field=$('#artQuery'),query=field.value.trim()
  if(!query){field.focus();field.setCustomValidity('Enter a title or artist.');field.reportValidity();field.oninput=()=>field.setCustomValidity('');return true}
  field.blur()
  if(suggestion?.loading&&suggestion.query===query)return true
  if(suggestion)Groove.keepCover(t[0],'')
  suggestion={onlyArt:true,query,request:++recognitionSequence,covers:[],chosen:null,loading:true}
  paintCovers()
  Groove.findCover(t[0],suggestion.request,query)
  return true
 }
 if(action==='artChoice')return true
 if(action==='identify'){identifyPanel(t);return true}
 if(action==='sendClip'){
  if(recognitionRequest)return true
  recognitionRequest=++recognitionSequence
  identifyPanel(t,'Identifying song…',true)
  Groove.identify(t[0],recognitionRequest)
  return true
 }
 if(action==='reviewMatch'&&suggestion){
  if(suggestion.onlyArt){
   const picture=suggestion.chosen
   if(!picture)return true
   closeOptions(picture)
   draft={id:t[0],title:t[1],artist:t[2],album:t[3],picture,whole:false}
   go('Details')
   return true
  }
  const {title,artist,album,chosen}=suggestion
  const cover=$('#useArtwork')?.checked?chosen:''
  closeOptions(cover||'')
  draft={id:t[0],title,artist:artist||t[2],album:album||t[3],picture:cover||'',whole:false}
  go('Details')
  return true
 }
 return false
}
