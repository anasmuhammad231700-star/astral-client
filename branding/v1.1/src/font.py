from fontTools.ttLib import TTFont
from fontTools.varLib import instancer
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
F='/workspace/projects/ae56835d-bceb-41a7-bcd9-ff1433e71267/work/src1/assets/fonts/inter-latin-wght-normal.woff2'
_c={}
def font(w):
    if w not in _c:
        f=TTFont(F); _c[w]=instancer.instantiateVariableFont(f,{'wght':w})
    return _c[w]
def text_path(txt,w,size,x,y,track=0.0):
    f=font(w); gs=f.getGlyphSet(); cmap=f.getBestCmap(); upm=f['head'].unitsPerEm; sc=size/upm
    pen=SVGPathPen(gs); cx=x
    for ch in txt:
        gn=cmap[ord(ch)]; g=gs[gn]
        tp=TransformPen(pen,(sc,0,0,-sc,cx,y)); g.draw(tp)
        cx+=g.width*sc+track*size
    return pen.getCommands(), cx-track*size-x
