from playwright.sync_api import sync_playwright
with sync_playwright() as pw:
 b=pw.chromium.launch(headless=True)
 p=b.new_page(viewport={'width':1400,'height':940})
 p.set_default_timeout(6000)
 p.on('pageerror',lambda e:print('error',e))
 p.on('response',lambda r:print(r.status,r.url) if '/api/' in r.url else None)
 p.goto('http://127.0.0.1:4173')
 p.wait_for_selector('[name=email]')
 p.evaluate('document.fonts.ready')
 p.set_viewport_size({'width':390,'height':844})
 p.fill('[name=email]','suvam@example.test')
 p.fill('[name=password]','invalid')
 p.click('.primary')
 p.wait_for_selector('[role=alert]')
 p.fill('[name=password]','NxtJob-Demo-2026')
 p.click('.primary')
 p.wait_for_selector('article')
 assert p.locator('article').count()==9
 p.set_viewport_size({'width':1400,'height':940})
 p.wait_for_timeout(450)
 p.locator('.mark').first.click()
 p.wait_for_selector('article:first-child .marked')
 p.reload()
 p.wait_for_selector('article:first-child .marked')
 p.click('text=Preferences');p.fill('[name=minMatchScore]','92');p.click('text=Save preferences')
 p.wait_for_selector('dialog',state='hidden')
 p.reload();p.wait_for_selector('article')
 p.click('text=Preferences');assert p.input_value('[name=minMatchScore]')=='92';p.keyboard.press('Escape')
 p.click('.avatar');p.click('text=Sign out')
 p.wait_for_selector('[name=email]')
 assert p.request.get('http://127.0.0.1:4173/api/matches').status==401
 p.click('text=Create account')
 p.fill('[name=email]','test2@example.test');p.fill('[name=password]','Second-user-test!');p.fill('[name=code]','LOCAL-DEMO')
 p.click('.primary');p.wait_for_selector('text=Set preferences')
 url='http://127.0.0.1:4173/api/'
 assert p.request.put(url+'matches/1',data={'saved':False}).status==403
 token=p.request.get(url+'csrf').json()['token']
 assert p.request.put(url+'matches/1',data={'saved':False},headers={'X-CSRF-TOKEN':token}).status==404
 print('PASS')
