import sys, json; sys.path.insert(0,'.')
from wear import *
items={}
def add(kind, slot, ids, cubes, tex, extra=None):
    for i,meta in ids.items():
        items[i]=dict(id=i, slot=slot, en=meta['en'], it=meta['it'], texture=f'textures/cosmetic/{kind}/{i}.png',
                      declared_tex_size=list(tex), png_size=[tex[0]*DENS, tex[1]*DENS], px_per_unit=DENS,
                      render_type='entity_cutout_no_cull', cubes=[dict(c, faces_uv_units={k:list(v) for k,v in faces(c['uv'],c['size']).items()}) for c in cubes])
add('hat','hat',BANDANAS,BANDANA_CUBES,BANDANA_TEX)
add('hat','hat',CAPS,CAP_CUBES,CAP_TEX)
add('body','body',PACKS,PACK_CUBES,PACK_TEX)
add('body','body',NECKS,NECK_CUBES,NECK_TEX)
import wings as WG
items['wings']=dict(id='wings', slot='wings', follows='body', texture='textures/cosmetic/wings.png', png_size=[WG.TEX,WG.TEX],
    render_type='entity_translucent (double-sided quads)', texels_per_px=WG.DENS, root_px=list(WG.ROOT), backpack_extra_z_px=3.5, astral_cape_extra_z_px=1.2,
    panels=[dict(name='inner', x_px=[0,WG.HINGE_PX], y_px=[WG.TOP_PX,WG.BOT_PX], uv_texels=[0,0,WG.HINGE_T,WG.ART_H]),
            dict(name='outer', hinge_x_px=WG.HINGE_PX, x_px=[0,WG.W_PX-WG.HINGE_PX], y_px=[WG.TOP_PX,WG.BOT_PX], uv_texels=[WG.HINGE_T,0,WG.ART_W,WG.ART_H])],
    transform='translate(s*root) . rotY(s*-yaw) . rotZ(s*-roll) . scale(s,1,1) [inner] . translate(hinge) . rotY(-fold) [outer]',
    animation=WG.ANIM, intensity_targets=WG.INTENSITY)
items['halo']=dict(id='halo', slot='halo', follows='head', texture='textures/cosmetic/halo.png', png_size=[WG.HALO_TEX,WG.HALO_TEX],
    render_type='entity_translucent, full-bright', radius_block=WG.HALO_R_BLOCK, y_block=-0.68,
    animation=dict(bob='0.02*sin(age*0.06)', wobble_x_deg='4*sin(age*0.045)', wobble_z_deg='4*cos(age*0.045)', spin_deg_per_tick=1.2))
json.dump(items, open('../geometry.json','w'), indent=1)
def md_table(cubes):
    L=['| cube | follows | pivot (x,y,z) | rotation deg (x,y,z) | box origin (x,y,z) | size (w,h,d) | texOffs (u,v) | inflate |','|---|---|---|---|---|---|---|---|']
    f=lambda v:', '.join(('%g'%x) for x in v)
    for c in cubes:
        L.append(f"| `{c['name']}` | {c['follows']} | {f(c['pivot'])} | {f(c['rot'])} | {f(c['origin'])} | {f(c['size'])} | {f(c['uv'])} | {c['inflate']:g} |")
    return '\n'.join(L)
def md_faces(cubes):
    L=['| cube | north (front) | south (back) | west (-x, wearer\'s right) | east (+x, wearer\'s left) | up | down |','|---|---|---|---|---|---|---|']
    for c in cubes:
        F=faces(c['uv'],c['size'])
        g=lambda r: '—' if r[2]==0 or r[3]==0 else '%g,%g %gx%g'%r
        L.append(f"| `{c['name']}` | {g(F['north'])} | {g(F['south'])} | {g(F['west'])} | {g(F['east'])} | {g(F['up'])} | {g(F['down'])} |")
    return '\n'.join(L)
if __name__=='__main__':
    print('ok', len(items))
