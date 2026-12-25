import sys; sys.path.insert(0,'.')
from px import *
from capes import comet_trail, ember
from PIL import Image
ANIMS=[('comet_trail_animated',comet_trail,12,2),('ember_animated',ember,10,2)]  # id, fn, frames, frametime(ticks)
if __name__=='__main__':
    strips=[]
    for aid,fn,n,ft in ANIMS:
        frames=[fn(i,n).im for i in range(n)]
        st=Image.new('RGBA',(256,128*n))
        for i,fr in enumerate(frames): st.paste(fr,(0,128*i))
        st.save(f'../capes/{aid}.png')
        import json
        json.dump({"animation":{"frametime":ft,"interpolate":False,"frames":list(range(n))},
                   "astralclient":{"note":"vertical strip of %d full 256x128 cape frames; client slices it (see COSMETICS_SPEC.md 2.1)"%n,"frame_count":n,"frame_height_px":128}},
                  open(f'../capes/{aid}.png.mcmeta','w'),indent=2)
        fronts=[up(fr.crop((4,4,44,68)),4) for fr in frames]
        row=Image.new('RGBA',(n*164,260),(20,20,26,255))
        for i,fr in enumerate(fronts): row.paste(fr,(i*164,0))
        strips.append(row)
        g=[up(fr.crop((4,4,44,68)),6) for fr in frames]
        g[0].save(f'../previews/{aid}.gif',save_all=True,append_images=g[1:],duration=ft*50,loop=0,disposal=2)
    W=max(r.width for r in strips); sh=Image.new('RGBA',(W,260*len(strips)),(20,20,26,255))
    for i,r in enumerate(strips): sh.paste(r,(0,260*i))
    sh.save('../previews/animated_frames.png')
