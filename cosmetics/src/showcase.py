import sys, math; sys.path.insert(0,'.')
from px import *
from wear import *
from preview_wear import boxes
from PIL import Image, ImageDraw
sk=mannequin_skin()
def L(p): return Image.open(p).convert('RGBA')
class T:  # tiny wrapper so boxes() can take a loaded PNG
    def __init__(s,im): s.im=im
outfits=[
 ('royal_crest', 'snapback_nightfall', CAP_CUBES, 'necklace_star', NECK_CUBES),
 ('eclipse', 'bandana_tricolore', BANDANA_CUBES, None, None),
 (None, 'bandana_paisley', BANDANA_CUBES, 'backpack_trailblazer', PACK_CUBES),
 ('astral_monogram', 'snapback_sandstone', CAP_CUBES, None, None),
]
tiles=[]
for cape,hat,hc,body,bc in outfits:
    bx=player_boxes(sk)
    if cape: bx.append(cape_box(L(f'../capes/{cape}.png'),4,-9))
    bx+=boxes(hc,T(L(f'../headwear/{hat}.png')))
    if body: bx+=boxes(bc,T(L(f'../bodywear/{body}.png')))
    a=render(bx,yaw=-35,pitch=10,scale=12,size=(300,440),center=(0,5,0))
    b=render(bx,yaw=160,pitch=10,scale=12,size=(300,440),center=(0,5,0))
    t=Image.new('RGBA',(600,460),(30,31,42,255)); t.paste(a,(0,0)); t.paste(b,(300,0))
    ImageDraw.Draw(t).text((8,442),' + '.join(x for x in (cape,hat,body) if x),fill=(225,225,235,255))
    tiles.append(t)
sh=Image.new('RGBA',(1200,920),(20,20,26,255))
for i,t in enumerate(tiles): sh.paste(t,((i%2)*600,(i//2)*460))
sh.save('../previews/showcase_outfits.png')
