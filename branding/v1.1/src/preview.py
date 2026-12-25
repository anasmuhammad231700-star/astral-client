from PIL import Image, ImageDraw
O='/workspace/projects/ae56835d-bceb-41a7-bcd9-ff1433e71267/work/branding/v1.1'
W,H=1600,1000
im=Image.new('RGBA',(W,H),(11,12,16,255)); d=ImageDraw.Draw(im)
L=lambda p: Image.open(p).convert('RGBA')
im.alpha_composite(L(f'{O}/png/astral-icon-512.png'),(40,40))
x=600
for s in [256,128,64,48,32,24,16]:
    im.alpha_composite(L(f'{O}/png/astral-icon-{s}.png'),(x,40+(256-s))); x+=s+24
# light background strip
d.rectangle([600,330,1560,560],fill=(236,237,241,255))
wm=L(f'{O}/png/astral-wordmark-128h.png'); im.alpha_composite(wm,(40,600))
im.alpha_composite(L(f'{O}/png/astral-wordmark-white-64h.png'),(40,780))
im.alpha_composite(L(f'{O}/png/astral-mark-128.png'),(640,380))
x=800
for s in [64,32,16]:
    im.alpha_composite(L(f'{O}/png/astral-icon-{s}.png'),(x,380+(64-s))); x+=s+20
blk=Image.open(f'{O}/png/astral-mark-white-128.png'); 
im.alpha_composite(L(f'{O}/ingame/astral-ingame-white-128.png'),(1000,600))
im.alpha_composite(L(f'{O}/ingame/astral-ingame-128.png'),(1150,600))
im.save(f'{O}/preview-board.png'); print('ok')
