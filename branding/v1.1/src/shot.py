import sys,asyncio
from playwright.async_api import async_playwright
async def m():
    async with async_playwright() as p:
        b=await p.chromium.launch(); pg=await b.new_page(viewport={'width':int(sys.argv[3]) if len(sys.argv)>3 else 1200,'height':int(sys.argv[4]) if len(sys.argv)>4 else 400},device_scale_factor=1)
        await pg.goto('file://'+sys.argv[1]); await pg.wait_for_timeout(300); await pg.screenshot(path=sys.argv[2],full_page=True); await b.close()
asyncio.run(m())
