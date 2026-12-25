import os, io, cairosvg
from PIL import Image
from mark import geom
from font import text_path
OUT=os.path.abspath(os.path.join(os.path.dirname(__file__),'..'))
M=geom(star_pos=(256,384),star_r=(38,56))
MS=geom(T=118,g=46)  # small-size cut: heavier legs, wider split so it survives 16px
ROUND=6  # corner softening (stroke in same paint, round joins)
def grads(p=''):
    return (f'<linearGradient id="{p}r" x1="140" y1="470" x2="380" y2="40" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#6A79FF"/><stop offset="1" stop-color="#D4D9FF"/></linearGradient>'
            f'<linearGradient id="{p}l" x1="60" y1="470" x2="240" y2="180" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#4C59E0"/><stop offset="1" stop-color="#8C99FF"/></linearGradient>')
def mark_body(p='',mono=None,star=True,m=None):
    m=m or M
    def sh(d,paint): return f'<path d="{d}" fill="{paint}" stroke="{paint}" stroke-width="{ROUND}" stroke-linejoin="round"/>'
    if mono:
        b=sh(m['right'],mono)+sh(m['left'],mono)
        if star: b+=f'<path d="{m["star"]}" fill="{mono}"/>'
        return b
    b=sh(m['right'],f'url(#{p}r)')+sh(m['left'],f'url(#{p}l)')
    if star: b+=f'<path d="{m["star"]}" fill="#FFFFFF"/>'
    return b
def svg(vb,defs,body): return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{vb}"><defs>{defs}</defs>{body}</svg>\n'
# --- mark (transparent) ---
mark=svg('0 0 512 512',grads(),mark_body())
mark_white=svg('0 0 512 512','',mark_body(mono='#FFFFFF'))
mark_black=svg('0 0 512 512','',mark_body(mono='#0B0C10'))
# --- app icon tile ---
def icon(scale=.68,star=True,rx=112,m=None):
    defs=grads()+('<linearGradient id="bg" x1="0" y1="0" x2="0" y2="512" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#1B1E2C"/><stop offset="1" stop-color="#0B0C12"/></linearGradient>'
      '<radialGradient id="gl" cx="256" cy="140" r="300" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#7C8CFF" stop-opacity=".22"/><stop offset="1" stop-color="#7C8CFF" stop-opacity="0"/></radialGradient>'
      '<linearGradient id="ed" x1="0" y1="0" x2="0" y2="512" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#FFFFFF" stop-opacity=".16"/><stop offset="1" stop-color="#FFFFFF" stop-opacity=".03"/></linearGradient>')
    body=(f'<rect x="16" y="16" width="480" height="480" rx="{rx}" fill="url(#bg)"/><rect x="16" y="16" width="480" height="480" rx="{rx}" fill="url(#gl)"/>'
          f'<rect x="17.5" y="17.5" width="477" height="477" rx="{rx-1.5}" fill="none" stroke="url(#ed)" stroke-width="3"/>'
          f'<g transform="translate(256 260) scale({scale}) translate(-256 -256)">{mark_body(star=star,m=m)}</g>')
    return svg('0 0 512 512',defs,body)
icon_master=icon()
icon_small=icon(scale=.80,star=False,rx=96,m=MS)   # <=32px: bigger mark, no star (would be sub-pixel)
icon_mid=icon(scale=.74,rx=104)               # 48-64px
# --- wordmark lockups ---
def lockup(white=False, stacked=False):
    cap=100  # font size
    a,wa=text_path('ASTRAL',680,cap,0,0,0.07)
    c,wc=text_path('CLIENT',420,cap,0,0,0.07)
    capH=cap*0.727
    mh=capH*1.7; ms=mh/416  # mark glyph height 416 units (48..464)
    gap=mh*0.36
    tx=gap+ 424*ms  # mark width 424 units (44..468)
    ty=mh/2+capH/2   # baseline so caps centre on mark
    textc='#FFFFFF' if white else '#ECEDF1'; sub='#FFFFFF' if white else '#9A9FAD'
    subop=' fill-opacity=".62"' if white else ''
    a,wa=text_path('ASTRAL',680,cap,tx,ty,0.07)
    c,wc=text_path('CLIENT',420,cap,tx+wa+cap*0.30,ty,0.07)
    W=tx+wa+cap*0.30+wc; H=mh
    pad=8
    body=(f'<g transform="translate({pad} {pad}) "><g transform="scale({ms:.5f}) translate(-44 -48)">{mark_body(p="w",mono="#FFFFFF" if white else None)}</g>'
          f'<path d="{a}" fill="{textc}"/><path d="{c}" fill="{sub}"{subop}/></g>')
    return svg(f'0 0 {W+2*pad:.1f} {H+2*pad:.1f}',grads('w') if not white else '',body)
wm=lockup(); wm_white=lockup(white=True)
files={'astral-mark.svg':mark,'astral-mark-white.svg':mark_white,'astral-mark-black.svg':mark_black,
       'astral-icon.svg':icon_master,'astral-icon-small.svg':icon_small,'astral-icon-mid.svg':icon_mid,
       'astral-wordmark.svg':wm,'astral-wordmark-white.svg':wm_white}
for k,v in files.items(): open(os.path.join(OUT,k),'w').write(v)
def png(svgtxt,size,path=None,w=None,h=None):
    b=cairosvg.svg2png(bytestring=svgtxt.encode(),output_width=w or size,output_height=h or size)
    if path: open(path,'wb').write(b)
    return Image.open(io.BytesIO(b)).convert('RGBA')
os.makedirs(OUT+'/png',exist_ok=True)
ims={}
for s in [16,24,32,48,64,128,256,512,1024]:
    src=icon_small if s<=32 else icon_mid if s<=64 else icon_master
    ims[s]=png(src,s,f'{OUT}/png/astral-icon-{s}.png')
    png(mark if s>32 else mark,s,f'{OUT}/png/astral-mark-{s}.png')
    png(mark_white,s,f'{OUT}/png/astral-mark-white-{s}.png')
# ico (multi-res)
ims[256].save(f'{OUT}/astral.ico',sizes=[(s,s) for s in [16,24,32,48,64,128,256]],append_images=[ims[s] for s in [16,24,32,48,64,128]])
# in-game menu assets (transparent mark; menus draw it on their own dark panel)
os.makedirs(OUT+'/ingame',exist_ok=True)
for s in [128,256]:
    png(mark,s,f'{OUT}/ingame/astral-ingame-{s}.png'); png(mark_white,s,f'{OUT}/ingame/astral-ingame-white-{s}.png')
# wordmark pngs
import re
vb=[float(x) for x in re.search(r'viewBox="([^"]+)"',wm).group(1).split()]
for h in [64,128,256]:
    w=int(round(vb[2]/vb[3]*h))
    png(wm,0,f'{OUT}/png/astral-wordmark-{h}h.png',w=w,h=h); png(wm_white,0,f'{OUT}/png/astral-wordmark-white-{h}h.png',w=w,h=h)
print('ok',vb)
