from PIL import Image, ImageDraw
import math, sys, os
OUT=sys.argv[1]; S=256; W=(255,255,255,255)
def new(): im=Image.new('RGBA',(S,S),(0,0,0,0)); return im, ImageDraw.Draw(im)
def save(im,n): im.resize((64,64),Image.LANCZOS).save(os.path.join(OUT,n+'.png'))
def s(v): return int(v*4)
def no(d):  # diagonal slash
    d.line([(s(10),s(54)),(s(54),s(10))],fill=W,width=s(5))
G={}
def motionblur(d):
    for i,a in enumerate([90,60,30]):
        d.rounded_rectangle([s(6+i*6),s(16+i*0),s(28+i*6),s(48)],radius=s(6),outline=(255,255,255,a+80),width=s(3))
    d.ellipse([s(30),s(18),s(58),s(46)],fill=W)
def wavycapes(d):
    pts=[]
    for y in range(8,58): pts.append((s(20+4*math.sin(y/6)),s(y)))
    pts2=[(s(44+4*math.sin(y/6+1)),s(y)) for y in range(57,7,-1)]
    d.polygon(pts+pts2,fill=W)
def drop(d,box):
    x0,y0,x1,y1=box; cx=(x0+x1)/2
    d.polygon([(s(cx),s(y0)),(s(x1-2),s((y0+y1)/2+4)),(s(x0+2),s((y0+y1)/2+4))],fill=W)
    d.ellipse([s(x0),s((y0+y1)/2-6),s(x1),s(y1)],fill=W)
def clearwater(d):
    drop(d,(16,6,48,58)); d.ellipse([s(24),s(36),s(32),s(46)],fill=(0,0,0,0))
def nofog(d):
    for y in (16,28,40):
        d.rounded_rectangle([s(8),s(y),s(56),s(y+6)],radius=s(3),fill=W)
    no(d)
def novignette(d):
    d.rounded_rectangle([s(6),s(10),s(58),s(54)],radius=s(8),outline=W,width=s(4))
    d.ellipse([s(20),s(22),s(44),s(42)],outline=W,width=s(3)); no(d)
def nopumpkin(d):
    d.ellipse([s(8),s(14),s(56),s(56)],fill=W); d.rectangle([s(29),s(6),s(35),s(16)],fill=W)
    d.polygon([(s(18),s(28)),(s(26),s(28)),(s(22),s(36))],fill=(0,0,0,0)); d.polygon([(s(38),s(28)),(s(46),s(28)),(s(42),s(36))],fill=(0,0,0,0))
    d.rectangle([s(20),s(42),s(44),s(46)],fill=(0,0,0,0))
def notoasts(d):
    d.rounded_rectangle([s(8),s(18),s(56),s(46)],radius=s(6),outline=W,width=s(4)); d.rectangle([s(14),s(26),s(24),s(38)],fill=W)
    d.rectangle([s(28),s(28),s(50),s(31)],fill=W); d.rectangle([s(28),s(34),s(44),s(37)],fill=W); no(d)
def stats(d):
    for i,h in enumerate([18,34,26,46]): d.rectangle([s(8+i*13),s(56-h),s(17+i*13),s(56)],fill=W)
def lowhealth(d):
    d.ellipse([s(8),s(12),s(32),s(36)],fill=W); d.ellipse([s(32),s(12),s(56),s(36)],fill=W)
    d.polygon([(s(9),s(28)),(s(55),s(28)),(s(32),s(56))],fill=W)
    d.rectangle([s(29),s(18),s(35),s(36)],fill=(0,0,0,0)); d.rectangle([s(29),s(40),s(35),s(45)],fill=(0,0,0,0))
def totemcounter(d):
    d.rounded_rectangle([s(20),s(6),s(44),s(30)],radius=s(5),fill=W)
    d.rectangle([s(25),s(14),s(29),s(18)],fill=(0,0,0,0)); d.rectangle([s(35),s(14),s(39),s(18)],fill=(0,0,0,0))
    d.rectangle([s(22),s(32),s(42),s(58)],fill=W); d.rectangle([s(8),s(34),s(20),s(40)],fill=W); d.rectangle([s(44),s(34),s(56),s(40)],fill=W)
def arrowcounter(d):
    d.line([(s(12),s(52)),(s(48),s(16))],fill=W,width=s(4)); d.polygon([(s(54),s(10)),(s(40),s(14)),(s(50),s(24))],fill=W)
    d.line([(s(10),s(46)),(s(18),s(54))],fill=W,width=s(3)); d.line([(s(14),s(42)),(s(22),s(50))],fill=W,width=s(3))
def shieldstatus(d):
    d.polygon([(s(32),s(6)),(s(54),s(14)),(s(52),s(36)),(s(32),s(58)),(s(12),s(36)),(s(10),s(14))],fill=W)
    d.polygon([(s(32),s(14)),(s(46),s(19)),(s(45),s(34)),(s(32),s(49))],fill=(0,0,0,0))
def biome(d):
    d.polygon([(s(4),s(54)),(s(24),s(20)),(s(36),s(38)),(s(44),s(28)),(s(60),s(54))],fill=W); d.ellipse([s(42),s(6),s(54),s(18)],fill=W)
def lightlevel(d):
    d.ellipse([s(18),s(6),s(46),s(36)],fill=W); d.rectangle([s(24),s(34),s(40),s(46)],fill=W)
    d.rectangle([s(24),s(48),s(40),s(52)],fill=W); d.rectangle([s(27),s(54),s(37),s(58)],fill=W)
def vanillahud(d):
    for i in range(5): d.rectangle([s(4+i*12),s(40),s(14+i*12),s(52)],outline=W,width=s(2))
    for i in range(5): d.ellipse([s(6+i*10),s(14),s(14+i*10),s(22)],fill=W)
    d.rectangle([s(4),s(30),s(60),s(34)],fill=W)
def fpsboost(d):
    d.polygon([(s(36),s(4)),(s(14),s(36)),(s(30),s(36)),(s(26),s(60)),(s(50),s(26)),(s(34),s(26))],fill=W)
for n,f in list(globals().items()):
    if callable(f) and n in sys.argv[2:]:
        im,d=new(); f(d); save(im,n)
