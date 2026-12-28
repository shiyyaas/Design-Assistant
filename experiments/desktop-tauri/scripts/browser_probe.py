"""Browser-only test. Synthetic camera and video; not a Windows/WebView2 benchmark."""
from pathlib import Path
import json, os, time
from playwright.sync_api import sync_playwright, expect
out=Path('test-output');out.mkdir(exist_ok=True)
url='http://127.0.0.1:1420'
results={'environment':'Linux Chromium, synthetic camera, browser build (not Tauri WebView2)','checks':{}}
with sync_playwright() as p:
    browser=p.chromium.launch(executable_path=os.getenv('CHROMIUM_PATH'),headless=True,args=['--no-sandbox','--use-fake-device-for-media-stream','--use-fake-ui-for-media-stream','--enable-unsafe-swiftshader','--use-angle=swiftshader'])
    results['browser_version']=browser.version
    context=browser.new_context(viewport={'width':1366,'height':768},permissions=['camera'],reduced_motion='reduce')
    context.add_init_script("""window.__streams=[];window.__requests=0; const media=navigator.mediaDevices; const orig=media.getUserMedia.bind(media);media.getUserMedia=async(...args)=>{window.__requests++; const s=await orig(...args);window.__streams.push(s);return s};""")
    page=context.new_page()
    errors=[]; page.on('pageerror',lambda error:errors.append(str(error)))
    page.goto(url);expect(page.get_by_role('heading',name='Wardrobe')).to_be_visible()
    expect(page.locator('.garment')).to_have_count(9)
    assert page.locator('.garment img').evaluate_all('(imgs)=>imgs.every(i=>i.complete&&i.naturalWidth>0)')
    assert page.evaluate('window.__requests')==0
    results['checks']['sample_garments']=9
    page.get_by_role('button',name='Tops',exact=True).click();expect(page.locator('.garment')).to_have_count(4)
    page.get_by_role('button',name='Refresh').click();expect(page.locator('.garment')).to_have_count(9)
    page.get_by_role('textbox',name='Search garments').fill('ivory');expect(page.locator('.garment')).to_have_count(1);page.get_by_role('button',name='Refresh').click()
    results['checks']['search_filter_refresh']='pass'
    for w,h in [(1366,768),(1440,1024),(900,700),(720,520)]:
        page.set_viewport_size({'width':w,'height':h})
        assert page.evaluate('document.documentElement.scrollWidth <= window.innerWidth')
        assert page.locator('main').evaluate('(el)=>el.scrollWidth <= el.clientWidth+1')
        for theme in ['light','dark']:
            if page.locator('html').get_attribute('data-theme')!=theme:page.get_by_role('button',name='Toggle theme').click()
            expect(page.locator('html')).to_have_attribute('data-theme',theme)
            page.screenshot(path=str(out/f'wardrobe-{w}-{theme}.png'))
    results['checks']['viewports_both_themes']='4 viewports × 2 themes; no horizontal overflow'
    page.set_viewport_size({'width':1366,'height':768})
    page.locator('.garment').first.click();expect(page.get_by_role('heading',name='Garment detail')).to_be_visible()
    page.get_by_role('button',name='View 3D fixture').click()
    expect(page.get_by_role('status')).to_contain_text('GLB rendered',timeout=20000)
    results['checks']['glb']=page.get_by_role('status').inner_text()
    page.get_by_role('button',name='Reset view').click()
    page.screenshot(path=str(out/'glb.png'))
    page.get_by_role('button',name='Runway').click();expect(page.get_by_role('heading',name='Runway review')).to_be_visible()
    page.wait_for_function("document.querySelector('video').readyState >= 1")
    page.get_by_role('button',name='4 s',exact=True).click()
    page.wait_for_function("Math.abs(document.querySelector('video').currentTime-4)<0.15")
    results['checks']['video_seek_seconds']=page.locator('video').evaluate('v=>v.currentTime')
    page.screenshot(path=str(out/'review.png'))
    page.get_by_role('button',name='Mirror',exact=True).click()
    assert page.evaluate('window.__requests')==0
    page.get_by_role('button',name='Start camera').click()
    expect(page.get_by_role('status')).to_contain_text('Active',timeout=10000)
    assert page.evaluate('window.__streams[0].getVideoTracks()[0].readyState')=='live'
    page.get_by_role('button',name='Stop camera').click()
    expect(page.get_by_role('status')).to_have_text('Camera stopped')
    assert page.evaluate('window.__streams[0].getVideoTracks()[0].readyState')=='ended'
    page.get_by_role('button',name='Start camera').click();expect(page.get_by_role('status')).to_contain_text('Active')
    page.get_by_role('button',name='Wardrobe',exact=True).click()
    assert page.evaluate('window.__streams.every(s=>s.getTracks().every(t=>t.readyState==="ended"))')
    results['checks']['camera']='fake camera explicit start, stop & route exit; all tracks ended'
    results['checks']['page_errors']=errors
    assert not errors,errors
    browser.close()
(out/'results.json').write_text(json.dumps(results,indent=2)+'\n')
print(json.dumps(results,indent=2))
