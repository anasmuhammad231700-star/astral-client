"""Rebuild every Astral Collection asset + preview sheet."""
import sys, os, math, subprocess; sys.path.insert(0,'.')
from px import *
from wear import *
from PIL import Image, ImageDraw
os.makedirs('../aura',exist_ok=True)
for k,c in paint_particles().items():
    c.im.save(f'../aura/{k}.png')
# particle preview
ims=[up(Image.open(f'../aura/{k}.png'),12) for k in AURAS]
s=Image.new('RGBA',(ims[0].width+20,sum(i.height+10 for i in ims)),(24,24,32,255));y=0
for i in ims: s.alpha_composite(i,(10,y)); y+=i.height+10
s.save('../previews/aura_sprites.png')
