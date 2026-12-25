import sys, math, os; sys.path.insert(0,'.')
from px import *
from wear import *
from PIL import Image, ImageDraw
os.makedirs('../headwear',exist_ok=True); os.makedirs('../bodywear',exist_ok=True); os.makedirs('../previews',exist_ok=True)
sk=mannequin_skin()
def boxes(cubes, tex):
    out=[]
    for cb in cubes:
        out.append(Box(tuple(cb['origin']),tuple(cb['size']),tuple(cb['uv']),tex.im,dens=DENS,inflate=cb['inflate'],
            local=(tuple(cb['pivot']),tuple(math.radians(a) for a in cb['rot']))))
    return out
def tile(name, cubes, tex, views, label, zoom_head=False):
    ims=[]
    for (yaw,pitch) in views:
        kw=dict(scale=22,size=(300,300),center=(0,-5,0)) if zoom_head else dict(scale=13,size=(300,420),center=(0,7,0))
        ims.append(render(player_boxes(sk)+boxes(cubes,tex),yaw=yaw,pitch=pitch,**kw))
    atlas=up(tex.im,4 if tex.im.width<=64 else 3)
    H=max(max(i.height for i in ims),atlas.height)+20
    t=Image.new('RGBA',(sum(i.width for i in ims)+atlas.width+20,H),(28,29,38,255))
    x=0
    for i in ims: t.paste(i,(x,0)); x+=i.width
    chk=Image.new('RGBA',atlas.size,(60,60,70,255)); chk.alpha_composite(atlas); t.paste(chk,(x+10,0))
    ImageDraw.Draw(t).text((6,H-16),label,fill=(220,220,230,255))
    return t
def sheet(tiles,path):
    W=max(t.width for t in tiles); H=sum(t.height for t in tiles)
    s=Image.new('RGBA',(W,H),(20,20,26,255)); y=0
    for t in tiles: s.paste(t,(0,y)); y+=t.height
    s.save(path)
what=sys.argv[1] if len(sys.argv)>1 else 'all'
if what in('head','all'):
    tl=[]
    for k in BANDANAS:
        tx=paint_bandana(k); tx.im.save(f'../headwear/{k}.png')
        tl.append(tile(k,BANDANA_CUBES,tx,[(-35,15),(150,15),(215,25)],k,True))
    for k in CAPS:
        tx=paint_cap(k); tx.im.save(f'../headwear/{k}.png')
        tl.append(tile(k,CAP_CUBES,tx,[(-35,15),(150,15),(35,-10)],k,True))
    sheet(tl,'../previews/headwear_sheet.png')
if what in('body','all'):
    tl=[]
    for k in PACKS:
        tx=paint_pack(k); tx.im.save(f'../bodywear/{k}.png')
        tl.append(tile(k,PACK_CUBES,tx,[(-30,10),(150,10),(220,10)],k))
    tx=paint_neck(); tx.im.save('../bodywear/necklace_star.png')
    tl.append(tile('necklace_star',NECK_CUBES,tx,[(-20,5),(20,5),(-60,5)],'necklace_star'))
    sheet(tl,'../previews/bodywear_sheet.png')
