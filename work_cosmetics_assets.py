import os, shutil, sys
from PIL import Image
W=os.path.dirname(os.path.abspath(__file__))
C=os.path.join(W,'cosmetics')
def install(root):
    A=os.path.join(root,'src/main/resources/assets/astralclient/textures')
    os.makedirs(A+'/cape',exist_ok=True)
    for f in os.listdir(C+'/capes'):
        if f.endswith('.png') and not f.endswith('_animated.png'):
            shutil.copy(C+'/capes/'+f, A+'/cape/'+f)
    # animated strips -> pre-sliced frames textures/cape/<id>/f<k>.png
    for aid in ('comet_trail_animated','ember_animated'):
        im=Image.open(C+'/capes/'+aid+'.png').convert('RGBA')
        n=im.height//128
        d=A+'/cape/'+aid; os.makedirs(d,exist_ok=True)
        for k in range(n):
            im.crop((0,128*k,256,128*k+128)).save(d+'/f%d.png'%k, optimize=True)
        print(aid,n,'frames')
    for sub,src in (('hat','headwear'),('body','bodywear'),('aura','aura')):
        d=A+'/cosmetic/'+sub; os.makedirs(d,exist_ok=True)
        for f in os.listdir(C+'/'+src):
            if f.endswith('.png'): shutil.copy(C+'/'+src+'/'+f, d+'/'+f)
    # menu icons cropped from the art-review sheets (same generator art)
    d=A+'/gui/cosmetics'; os.makedirs(d,exist_ok=True)
    hw=Image.open(C+'/previews/headwear_sheet.png').convert('RGBA')
    for i,hid in enumerate(['bandana_paisley','bandana_onyx','bandana_bluecamo','bandana_tricolore','snapback_nightfall','snapback_sandstone']):
        hw.crop((0,320*i,300,320*i+300)).resize((96,96),Image.LANCZOS).save(d+'/'+hid+'.png')
    bw=Image.open(C+'/previews/bodywear_sheet.png').convert('RGBA')
    bw.crop((395,108,555,268)).resize((96,96),Image.LANCZOS).save(d+'/backpack_trailblazer.png')
    bw.crop((395,548,555,708)).resize((96,96),Image.LANCZOS).save(d+'/backpack_nebula.png')
    bw.crop((75,960,245,1130)).resize((96,96),Image.LANCZOS).save(d+'/necklace_star.png')
for r in sys.argv[1:]: install(os.path.join(W,r))
