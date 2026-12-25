# Astral v1.1 mark geometry ("Split Apex"): an A whose left leg is sliced off by a gap
# parallel to the right leg, with a four-point star in the counter.
def star(cx,cy,rx,ry,k=0.16):
    wx,wy=rx*k,ry*k
    f=lambda v: f"{v:.2f}".rstrip('0').rstrip('.')
    return (f"M{f(cx)} {f(cy-ry)} C{f(cx+wx*0.4)} {f(cy-wy*1.2)} {f(cx+wx*1.2)} {f(cy-wy*0.4)} {f(cx+rx)} {f(cy)} "
            f"C{f(cx+wx*1.2)} {f(cy+wy*0.4)} {f(cx+wx*0.4)} {f(cy+wy*1.2)} {f(cx)} {f(cy+ry)} "
            f"C{f(cx-wx*0.4)} {f(cy+wy*1.2)} {f(cx-wx*1.2)} {f(cy+wy*0.4)} {f(cx-rx)} {f(cy)} "
            f"C{f(cx-wx*1.2)} {f(cy-wy*0.4)} {f(cx-wx*0.4)} {f(cy-wy*1.2)} {f(cx)} {f(cy-ry)} Z")
def geom(apex=(256,48), base=464, W=212, T=108, g=26, star_pos=None, star_r=(34,52)):
    ax,ay=apex; s=W/(base-ay)
    oL=lambda y: ax-s*(y-ay); oR=lambda y: ax+s*(y-ay)
    iR=lambda y: oR(y)-T; iL=lambda y: oL(y)+T
    yj=ay+T/(2*s)
    right=[(ax,ay),(oR(base),base),(iR(base),base),(oL(yj),yj)]
    y1=ay+(T+g)/(2*s); y2=ay+(2*T+g)/(2*s)
    left=[(oL(y1),y1),(iL(y2),y2),(iL(base),base),(oL(base),base)]
    P=lambda pts: 'M'+' L'.join(f"{x:.2f} {y:.2f}" for x,y in pts)+' Z'
    if star_pos is None:
        sy=base-(base-yj)*0.36; star_pos=(ax,sy)
    return dict(right=P(right),left=P(left),star=star(star_pos[0],star_pos[1],*star_r))
