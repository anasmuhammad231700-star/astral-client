from mark import *
V={}
def svg(i,m,tile=False,two=True,starfill='#fff'):
    defs=f'''<linearGradient id="r{i}" x1="140" y1="470" x2="380" y2="40" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#6A79FF"/><stop offset="1" stop-color="#D4D9FF"/></linearGradient>
<linearGradient id="l{i}" x1="60" y1="470" x2="240" y2="180" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#4C59E0"/><stop offset="1" stop-color="#8C99FF"/></linearGradient>'''
    bg='<rect width="512" height="512" fill="#0B0C10"/>'
    if tile:
        defs+=f'''<linearGradient id="t{i}" x1="0" y1="0" x2="0" y2="512" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#1A1D2A"/><stop offset="1" stop-color="#0D0E14"/></linearGradient>'''
        bg='<rect width="512" height="512" fill="#2a2a2a"/><rect x="16" y="16" width="480" height="480" rx="108" fill="url(#t%s)"/><rect x="17" y="17" width="478" height="478" rx="107" fill="none" stroke="#fff" stroke-opacity=".1" stroke-width="2"/>'%i
    body=f'<path d="{m["right"]}" fill="url(#r{i})"/><path d="{m["left"]}" fill="url(#{"l" if two else "r"}{i})"/><path d="{m["star"]}" fill="{starfill}"/>'
    if tile: body=f'<g transform="translate(256 262) scale(.66) translate(-256 -256)">{body}</g>'
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512"><defs>{defs}</defs>{bg}{body}</svg>'
V['a-counter']=svg('a',geom())
V['b-thin']=svg('b',geom(T=92,g=22))
V['c-starhigh']=svg('c',geom(star_pos=(256,300),star_r=(30,46)))
V['d-comethead']=svg('d',geom(g=30,star_pos=(214,176),star_r=(30,46)))
V['e-tile']=svg('e',geom(),tile=True)
V['f-tile-mono1']=svg('f',geom(),tile=True,two=False)
import json; json.dump(V,open('variants.json','w'))
open('sheet.html','w').write('<html><body style="margin:0;background:#222;display:flex;flex-wrap:wrap;gap:12px;padding:12px">'+''.join(f'<div style="color:#fff;font:12px sans-serif">{k}<br>{v.replace("<svg ","<svg width=220 height=220 ")}<br>'+v.replace('<svg ','<svg width=48 height=48 ')+v.replace('<svg ','<svg width=32 height=32 ')+v.replace('<svg ','<svg width=16 height=16 ')+'</div>' for k,v in V.items())+'</body></html>')
