import sys
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont
src, outdir = sys.argv[1], sys.argv[2]
for w, name in [(400,"regular"),(500,"medium"),(600,"semibold"),(700,"bold"),(800,"extrabold")]:
    f = TTFont(src); f.flavor = None
    inst = instantiateVariableFont(f, {"wght": w}, updateFontNames=False)
    inst.save(f"{outdir}/manrope_{name}.ttf"); print(name)
