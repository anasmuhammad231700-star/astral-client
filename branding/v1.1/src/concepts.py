import cairosvg, math
def star(cx,cy,rx,ry,k=0.18):
    # 4-point sparkle with concave sides; k = waist fraction
    wx,wy=rx*k,ry*k
    return (f"M{cx} {cy-ry} C{cx+wx*0.4} {cy-wy*1.2} {cx+wx*1.2} {cy-wy*0.4} {cx+rx} {cy} "
            f"C{cx+wx*1.2} {cy+wy*0.4} {cx+wx*0.4} {cy+wy*1.2} {cx} {cy+ry} "
            f"C{cx-wx*0.4} {cy+wy*1.2} {cx-wx*1.2} {cy+wy*0.4} {cx-rx} {cy} "
            f"C{cx-wx*1.2} {cy-wy*0.4} {cx-wx*0.4} {cy-wy*1.2} {cx} {cy-ry} Z")
G='''<linearGradient id="g" x1="96" y1="460" x2="400" y2="60" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#5B6BF5"/><stop offset="1" stop-color="#C7CEFF"/></linearGradient>'''
def wrap(body,defs=''):
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512"><defs>{G}{defs}</defs><rect width="512" height="512" fill="#0B0C10"/>{body}</svg>'
C={}
# 1: apex star - A legs with flat cut + star as apex
C['1']=wrap(f'''<mask id="m"><rect width="512" height="512" fill="#fff"/><path d="{star(256,150,74,118,0.16)}" fill="#000" stroke="#000" stroke-width="40" stroke-linejoin="round"/></mask>
<path mask="url(#m)" d="M256 64 L456 464 L352 464 L256 272 L160 464 L56 464 Z" fill="url(#g)"/>
<path d="{star(256,150,74,118,0.16)}" fill="#fff"/>''')
# 2: solid A, negative star in counter-ish, comet slit on left leg
C['2']=wrap(f'''<mask id="m"><rect width="512" height="512" fill="#fff"/><path d="M40 420 L250 232" stroke="#000" stroke-width="22" stroke-linecap="round"/></mask>
<path mask="url(#m)" d="M256 56 L460 464 L356 464 L256 264 L156 464 L52 464 Z" fill="url(#g)"/>
<path d="{star(256,384,46,64,0.16)}" fill="#fff"/>''')
# 3: split blades: left leg detached by gap parallel to right leg
C['3']=wrap(f'''
<path d="M268 56 L468 464 L364 464 L216 162 Z" fill="url(#g)"/>
<path d="M196 202 L250 312 L162 464 L44 464 Z" fill="url(#g)" opacity=".92"/>
<path d="{star(318,372,40,58,0.16)}" fill="#fff"/>''')
# 4: A with orbit ring (over left, under right)
ring='<ellipse cx="256" cy="318" rx="214" ry="62" transform="rotate(-18 256 318)" fill="none" stroke-width="20"'
C['4']=wrap(f'''<mask id="m"><rect width="512" height="512" fill="#fff"/>{ring} stroke="#000" style="stroke-width:48"/></mask>
<clipPath id="front"><rect x="0" y="0" width="256" height="512"/></clipPath><clipPath id="back"><rect x="256" y="0" width="256" height="512"/></clipPath>
<g clip-path="url(#back)">{ring} stroke="#fff" opacity=".9"/></g>
<path mask="url(#m)" d="M256 60 L448 452 L352 452 L256 256 L160 452 L64 452 Z" fill="url(#g)"/>
<path clip-path="url(#back)" d="M256 60 L448 452 L352 452 L256 256 Z" fill="url(#g)" mask="url(#m2)"/>
<g clip-path="url(#front)">{ring} stroke="#fff"/></g>
<path d="{star(256,150,0,0)}"/>''')
open('sheet.html','w').write('<html><body style="margin:0;background:#222;display:flex;flex-wrap:wrap;gap:12px;padding:12px">'+''.join(f'<div style="color:#fff;font:12px sans-serif">{k}<br>{v.replace("<svg ","<svg width=256 height=256 ")}<br>'+v.replace('<svg ','<svg width=32 height=32 ')+v.replace('<svg ','<svg width=16 height=16 ')+'</div>' for k,v in C.items())+'</body></html>')
