import sys, math; sys.path.insert(0,'.')
from px import *
from emotes import E, PART_ORDER
from PIL import Image, ImageDraw
sk=mannequin_skin()
PIV={'head':(0,0,0),'body':(0,0,0),'rightArm':(-5,2,0),'leftArm':(5,2,0),'rightLeg':(-1.9,12,0),'leftLeg':(1.9,12,0)}
BOX={'head':((-4,-8,-4),(8,8,8),(0,0)),'body':((-4,0,-2),(8,12,4),(16,16)),'rightArm':((-3,-2,-2),(4,12,4),(40,16)),
     'leftArm':((-1,-2,-2),(4,12,4),(32,48)),'rightLeg':((-2,0,-2),(4,12,4),(0,16)),'leftLeg':((-2,0,-2),(4,12,4),(16,48))}
def kf(k,t):
    if t<=k[0][0]: a=b=k[0]; f=0
    elif t>=k[-1][0]: a=b=k[-1]; f=0
    else:
        for i in range(1,len(k)):
            if t<=k[i][0]:
                a,b=k[i-1],k[i]; f=(t-a[0])/(b[0]-a[0]); f=f*f*(3-2*f); break
    return tuple(math.radians(a[j]+(b[j]-a[j])*f) for j in (1,2,3))
rows=[]
for e in E:
    times=[0.3,0.7,1.05,1.5] if e['id']!='think' else [0.5,1.2,1.8,2.4]
    ims=[]
    for t in times:
        bx=[]
        for p in PART_ORDER:
            r=kf(e['keys'][p],t) if p in e['keys'] else (0,0,0)
            o,s,uv=BOX[p]
            bx.append(Box(o,s,uv,sk,part=(PIV[p],r)))
        ims.append(render(bx,yaw=-30,pitch=8,scale=8,size=(230,330),center=(0,4,0)))
    row=Image.new('RGBA',(230*4,345),(28,29,38,255))
    for i,im in enumerate(ims): row.paste(im,(i*230,0))
    ImageDraw.Draw(row).text((6,330),e['id']+'  t='+','.join(map(str,times)),fill=(230,230,240,255))
    rows.append(row)
sh=Image.new('RGBA',(230*4*2,345*3),(20,20,26,255))
for i,r in enumerate(rows): sh.paste(r,((i%2)*920,(i//2)*345))
sh.save('../previews/emotes_poses.png')
