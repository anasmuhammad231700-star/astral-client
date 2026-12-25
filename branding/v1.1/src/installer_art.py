import io, cairosvg, random
from PIL import Image
from font import text_path
O='/workspace/projects/ae56835d-bceb-41a7-bcd9-ff1433e71267/work/branding/v1.1'
icon=open(O+'/astral-icon.svg').read()
inner=icon.split('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512">')[1].rsplit('</svg>',1)[0]
random.seed(7)
def stars(w,h,n):
    return ''.join(f'<circle cx="{random.uniform(0,w):.1f}" cy="{random.uniform(0,h):.1f}" r="{random.choice([.5,.6,.8,1])}" fill="#fff" fill-opacity="{random.uniform(.15,.5):.2f}"/>' for _ in range(n))
def bg(w,h):
    return (f'<defs><linearGradient id="bgv" x1="0" y1="0" x2="0" y2="{h}" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#11131C"/><stop offset="1" stop-color="#0B0C10"/></linearGradient>'
            f'<radialGradient id="glw" cx="{w/2}" cy="{h*0.33}" r="{w*0.9}" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#7C8CFF" stop-opacity=".20"/><stop offset="1" stop-color="#7C8CFF" stop-opacity="0"/></radialGradient></defs>'
            f'<rect width="{w}" height="{h}" fill="url(#bgv)"/><rect width="{w}" height="{h}" fill="url(#glw)"/>{stars(w,h,28)}')
def centered(txt,wt,size,cx,y,track):
    _,w=text_path(txt,wt,size,0,0,track); d,_=text_path(txt,wt,size,cx-w/2,y,track); return d
W,H=164,314
a=centered('ASTRAL',680,19,W/2,196,0.08); c=centered('CLIENT',460,10,W/2,214,0.32)
wiz=(f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">{bg(W,H)}'
     f'<svg x="{W/2-48}" y="62" width="96" height="96" viewBox="0 0 512 512">{inner}</svg>'
     f'<path d="{a}" fill="#ECEDF1"/><path d="{c}" fill="#9A9FAD"/></svg>')
W2,H2=150,57
hdr=(f'<svg xmlns="http://www.w3.org/2000/svg" width="{W2}" height="{H2}" viewBox="0 0 {W2} {H2}">{bg(W2,H2)}'
     f'<svg x="{W2-52}" y="6" width="45" height="45" viewBox="0 0 512 512">{inner}</svg></svg>')
for name,s in [('wizard',wiz),('header',hdr)]:
    b=cairosvg.svg2png(bytestring=s.encode())
    im=Image.open(io.BytesIO(b)).convert('RGB'); im.save(f'{O}/installer/{name}.bmp'); im.save(f'{O}/installer/{name}-preview.png')
print('ok')
