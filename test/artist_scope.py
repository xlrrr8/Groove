from playwright.sync_api import sync_playwright
from pathlib import Path
with sync_playwright() as p:
 b=p.chromium.launch(executable_path=__import__('os').environ.get('CHROME_BIN'),args=['--no-sandbox'])
 pg=b.new_page(has_touch=True,is_mobile=True,reduced_motion="reduce",viewport={'width':390,'height':810})
 pg.on('pageerror',lambda err:print(err))
 def route(r):
  f=Path(__file__).resolve().parents[1]/'assets'/r.request.url.split('/')[-1]
  if '/art/' in r.request.url:
   color='red' if '/art/1' in r.request.url else 'blue'
   r.fulfill(content_type='image/svg+xml',body=f'<svg xmlns="http://www.w3.org/2000/svg" width="100" height="100"><rect width="100" height="100" fill="{color}"/></svg>')
  elif f.is_file():r.fulfill(path=f)
  else:r.abort()
 pg.route('**/*',route)
 pg.add_init_script('window.Groove={identify:(...args)=>window.calls.push(args),saveTags:(id,data)=>window.form=JSON.parse(data),send:(...args)=>window.calls.push(args),dark:()=>false,insights:()=>JSON.stringify([[0,2000,600000,1200000,30000,1800000,520000],[[1,300000]],300000])}')
 pg.goto('https://groove.invalid/index.html')
 pg.evaluate("window.calls=[]")
 js=pg.evaluate
 js("""library([[1,'S1','Ava North','Sun',100000,0,false],[2,'S2',' AVA  north ','Moon',100000,0,false],[3,'S3','Jay','Sun',100000,0,false],[4,'S4','Ava North','Summer',100000,0,false],[5,'S5','Unknown Artist','Sky',100000,0,false],[6,'S6','Unknown Artist','Sky',100000,0,false]])""")
 def click(k):pg.locator('[data-do="'+k+'"]').first.click(timeout=2000)
 click('Settings')
 assert 'Smart metadata' not in pg.inner_text('main')
 click('refreshLibrary');assert js('calls.at(-1)[0]')=='refreshLibrary'
 js('showOptions(tracks[0])')
 def option(key):pg.locator('[data-option="'+key+'"]').click(timeout=2000)
 js("calls=[]")
 option('identify')
 assert not js('calls.length')
 option('sendClip')
 assert js('calls[0]')==[1,1]
 option('close')
 assert js('calls[1]')==[1,0]
 js("showOptions(tracks[0])")
 option('identify');option('sendClip')
 js("recognitionResult(1,1,{title:'Old'},'')")
 assert 'Old' not in pg.inner_text('#songOptions')
 js("recognitionResult(1,2,null,'No match found.')")
 assert 'No match' in pg.inner_text('#songOptions')
 option('sendClip')
 js("recognitionResult(1,3,{title:'New',picture:'cover'},'')")
 pg.uncheck('#useArtwork')
 option('reviewMatch')
 assert pg.input_value('#title')=='New' and pg.input_value('#artist')=='Ava North'
 assert js("draft.picture==='' && !draft.whole && !window.form")
 click('back')
 click('Settings');click('Editor');click('edit:1')
 assert not pg.locator('#whole').count()
 js("picked(1,'chosen')")
 print(pg.inner_text('#scope'))
 assert not pg.is_checked('#whole')
 click('save');assert js('form.ids')==[1]
 js("drawEditor()");pg.check('#whole')
 pg.fill('#album','New album');assert pg.is_checked('#whole')
 click('save');assert js('form.ids')==[1,2,4]
 js('drawEditor()');pg.fill('#artist','Jay')
 assert not pg.is_checked('#whole')
 pg.check('#whole');click('save');assert js('form.ids')==[1,3]
 js('drawEditor()');click('original');assert not pg.is_checked('#whole')
 pg.check('#whole');click('save');assert js('form.ids')==[1,3] and js('form.picture')=='original'
 js('drawEditor()')
 for name in ['Unknown Artist','unknown','<unknown>','','Solo']:
  pg.fill('#artist',name);assert not pg.locator('#whole').count()
 pg.fill('#artist','Ava North')
 pg.check('#whole');click('reset');click('confirmReset');assert js('form.ids')==[1] and js('form.reset')
 print('Editor tests passed')
 js("Groove.keepCover=(...args)=>window.kept=args;go('Home');showOptions(tracks[0])")
 option('identify');option('sendClip')
 js("""recognitionResult(1,4,{title:'New',artist:'Ava North',loading:true},'')
 coverResult(1,4,'a','Apple Music')
 coverResult(1,4,'b','Deezer')""".replace('\n',';'))
 pg.locator('.coverStrip button').nth(1).click()
 js("coverResult(1,4,'c','Cover Art Archive');coverResult(1,4,'','')")
 assert js("suggestion.chosen==='b'")
 assert pg.locator('.coverStrip button[aria-pressed=true]').inner_text()=='Deezer'
 for width,height in [(320,640),(390,810),(780,390)]:
  pg.set_viewport_size(dict(width=width,height=height))
  assert js('optionsSheet.scrollWidth<=optionsSheet.clientWidth+1')
  rect=pg.locator('.coverStrip img').first.bounding_box()
  assert abs(rect['height']-rect['width'])<1
 option('reviewMatch')
 assert js("kept[0]===1 && kept[1]==='b' && draft.picture==='b'")
 click('save');assert js("form.picture==='b'&&form.ids.length===1")
 js("back();showOptions(tracks[0])")
 option('identify');option('sendClip')
 js("recognitionResult(1,5,{title:'New',loading:true},'');coverResult(1,5,'a','Apple Music')")
 pg.uncheck('#useArtwork')
 js("coverResult(1,5,'d','Deezer')")
 assert not pg.is_checked('#useArtwork')
 option('close')
 js("coverResult(1,5,'e','Deezer')")
 assert js("kept[1]===''&&!optionsSheet.open&&suggestion===null")
 js("showOptions(tracks[0])")
 option('identify');option('sendClip')
 js("recognitionResult(1,6,{title:'New'},'')")
 assert 'No cover found' in pg.inner_text('#coverChoices')
 option('reviewMatch');assert js("draft.picture===''")
 print('Cover selection, late results, cancellation, no artwork and sizing passed')
