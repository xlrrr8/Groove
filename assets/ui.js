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
let page='Home',from='Home',dark=Groove.dark(),tracks=[],problem='',st=[-1,false,0,0,'',false,false],filter='',flash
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
function library(data,issue=''){tracks=data;problem=issue;if(page!='Search')render();else search()}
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
let flight=null, pendingSkip=null, returnScroll=0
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
function enter(old,snapshot,carry){
 const a=tabs.indexOf(old),b=tabs.indexOf(page)
 const forward=a>=0&&b>=0?Math.sign(b-a):['Home','Editor','Settings'].includes(page)?-1:1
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
function go(p,source=null,carry=0){
 finishSwipe()
 const old=page
 if(old===p){main.scrollTo({top:0,behavior:reduced.matches?'auto':'smooth'});return}
 const snapshot=coverSnapshot(flight?.ghost||source||(old==='Player'?$('.cover'):p==='Player'?$('.mini img'):null))
 clearFlight()
 if(p==='Player'&&page!=='Queue'){from=page;returnScroll=main.scrollTop}
 if(main.getAnimations)main.getAnimations().forEach(a=>a.cancel())
 page=p;render()
 main.scrollTop=old==='Player'&&p===from?returnScroll:0
 enter(old,snapshot,carry)
}
function skipTrack(direction){
 pendingSkip={direction,time:performance.now()}
 cmd(direction>0?'next':'prev')
}
function back(){if(page=='Home')return false;go(page=='Details'?'Editor':page=='Editor'?'Settings':page=='Player'?from:page=='Queue'?'Player':'Home');return true}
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
    go(from==='Queue'?'Home':from);return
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
 if(page=='Settings')html+=btn('Editor',null,'pill','Edit covers and song details')+'<h2>Music &amp; Download</h2><p>Indexed audio from both folders and their subfolders on internal storage.</p>'+btn('scan',null,'pill','Refresh library')+btn('settings',null,'pill','Android permissions')+'<h2>Groove 0.1.9</h2>'+btn('updates',null,'pill','Check for updates')
 else if(page=='Insights'){
   const [days,ranks,total]=JSON.parse(Groove.insights())
   html+=weekChart(days)+`<h2>Top tracks</h2><p>All time · ${minutes(total)} min</p>`
   const map=new Map(tracks.map(t=>[t[0],t]))
   html+=(ranks.filter(([id,v])=>v&&map.has(id)).sort((a,b)=>b[1]-a[1]).slice(0,10).map(([id,v])=>btn('song:'+id,null,'row',art(map.get(id))+info(map.get(id))+`<small>${minutes(v)} min</small>`)).join('')||'<p>Play a track to see it here.</p>')
 }else if(!tracks.length){
   html+='<div class="hero"><b>Afterglow<br>Sessions</b></div><h2>Your music, offline.</h2><p>Groove looks for audio in Music and Download, including subfolders.</p>'
   html+=problem=='permission'?btn('grant',null,'pill','Allow audio access')+btn('settings',null,'pill','Open permissions'): '<p>No indexed audio found.</p>'+btn('scan',null,'pill','Scan again')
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
 }else if(page=='Collection')html+=rows(tracks.filter(t=>t[filter[0]]==filter[1]))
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
 if(k==='original'){draft.picture='original';drawEditor();return}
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
 else if(k=='group'){const i=page=='Artists'?2:3;filter=[i,tracks[n][i]];go('Collection')}
 else if(k=='song'||k=='mix'){
   const t=k=='song'?tracks.find(t=>t[0]==n):tracks[Math.floor(Math.random()*tracks.length)]
   if(k=='mix'&&!st[5])cmd('shuffle')
   t[5]=Date.now();cmd('play',t[0]);st=[t[0],false,0,t[4],'',st[5],st[6]];go('Player',el.querySelector('img'))
 }else if(k==='next'||k==='prev')skipTrack(k==='next'?1:-1)
 else if(k=='fav'){let t=current();t[6]=!t[6];cmd('fav',t[0]);el.classList.toggle('on',t[6]);el.innerHTML=icon('heart',t[6]);motion($('[data-do=fav] svg'),[{transform:'scale(.75)'},{transform:'scale(1.32)'},{transform:'none'}],350)}
 else if(k=='scan'){go('Home');cmd(k)}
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
 const pic=draft.picture==='original'?'<img class="editArt" alt="" src="/art/'+draft.id+'?original=1">':
 draft.picture?'<img class="editArt" alt="" src="/art/'+draft.id+'?draft='+encodeURIComponent(draft.picture)+'">':art(t,'editArt')
 main.innerHTML='<h1>Song details</h1><div class="editTop">'+pic+'<div>'+btn('picture',null,'pill','Choose cover')+btn('original',null,'pill','Use original art')+'</div></div>'+
 '<div id="scope"></div>'+['title','artist','album'].map(k=>'<label class="field">'+k+'<input maxlength="500" type="text" id="'+k+'"></label>').join('')+
 '<p class="note">Changes stay in Groove. Original files are untouched.</p>'+btn('save',null,'pill primary','Save changes')+btn('reset',null,'pill','Restore original details and cover')+'<p id="feedback" role="status"></p>'
 for(const key of ['title','artist','album']){
  const el=$('#'+key);el.value=draft[key]||''
  el.oninput=()=>{draft[key]=el.value;if(key==='album'){draft.whole=false;scope()}}
 }
 scope()
}
function albumIds(){
 const album=(draft.album||'').trim().toLowerCase()
 if(!album||album==='unknown'||album==='<unknown>')return [draft.id]
 return tracks.filter(t=>t[0]===draft.id||(t[3]||'').trim().toLowerCase()===album).map(t=>t[0])
}
function scope(){
 const ids=albumIds()
 $('#scope').innerHTML=draft.picture&&ids.length>1?'<label class="apply"><input type="checkbox" id="whole">Apply cover to all '+ids.length+' tracks with this album name</label>':''
 if($('#whole')){$('#whole').checked=draft.whole;$('#whole').onchange=e=>draft.whole=e.target.checked}
}
function picked(id,token){
 if(page!=='Details'||draft.id!==id)return
 if(!token){$('#feedback').textContent='Could not load this image. Try a different one.';return}
 draft.picture=token;drawEditor()
}
function submitTags(reset){
 if(!reset&&!(draft.title||'').trim()){$('#title').focus();$('#feedback').textContent='Enter a song title.';return}
 const form={...draft,reset,ids:draft.whole?albumIds():[draft.id]}
 main.querySelectorAll('button').forEach(b=>b.disabled=true)
 Groove.saveTags(draft.id,JSON.stringify(form))
}
function saved(id,ok){
 if(page!=='Details'||draft.id!==id)return
 if(!ok){drawEditor();$('#feedback').textContent='Unable to save. Check storage and try again.';return}
 editSearch='';go('Editor')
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
