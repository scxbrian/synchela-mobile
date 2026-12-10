"""Builds the Android adaptive launcher icon from synchela-web/assets/sentisvg.svg.

Writes res/drawable/ic_launcher_foreground.xml (the gradient mark), ..._monochrome.xml (one
colour, for Android 13 themed icons) and mipmap-anydpi-v26/ic_launcher(.xml|_round.xml).
Usage: python docs/gen_launcher.py <sentisvg.svg> <androidMain/res>
"""
import os, re, sys, xml.etree.ElementTree as ET

src, res = sys.argv[1], sys.argv[2]
NS = "{http://www.w3.org/2000/svg}"
root = ET.parse(src).getroot()
grads = {}
for g in root.iter(NS + "linearGradient"):
    pct = lambda v: float(v.rstrip("%")) / 100
    stops = [(float(s.get("offset").rstrip("%")) / 100, s.get("stop-color").lstrip("#")) for s in g.iter(NS + "stop")]
    grads[g.get("id")] = (pct(g.get("x1")), pct(g.get("y1")), pct(g.get("x2")), pct(g.get("y2")), stops)

# The 240-unit mark fills 58 of the 108dp adaptive canvas: inside the 66dp safe circle.
SIZE = 58.0
scale = SIZE / 240
offset = (108 - SIZE) / 2

def paths(mono):
    out = []
    for p in root.iter(NS + "path"):
        d = p.get("d")
        if mono:
            out.append(f'        <path android:fillColor="#FFFFFFFF" android:pathData="{d}"/>')
            continue
        gid = re.search(r"url\(#(\w+)\)", p.get("fill")).group(1)
        nums = [float(n) for n in re.findall(r"-?\d+(?:\.\d+)?", d)]
        xs, ys = nums[0::2], nums[1::2]
        x0, y0, x1, y1 = min(xs), min(ys), max(xs), max(ys)
        gx1, gy1, gx2, gy2, stops = grads[gid]
        items = "\n".join(f'                    <item android:offset="{o}" android:color="#FF{c.upper()}"/>' for o, c in stops)
        out.append(f'''        <path android:pathData="{d}">
            <aapt:attr name="android:fillColor">
                <gradient android:type="linear"
                    android:startX="{x0 + gx1 * (x1 - x0):.1f}" android:startY="{y0 + gy1 * (y1 - y0):.1f}"
                    android:endX="{x0 + gx2 * (x1 - x0):.1f}" android:endY="{y0 + gy2 * (y1 - y0):.1f}">
{items}
                </gradient>
            </aapt:attr>
        </path>''')
    return "\n".join(out)

def vector(mono):
    return f'''<?xml version="1.0" encoding="utf-8"?>
<!-- GENERATED from synchela-web/assets/sentisvg.svg by docs/gen_launcher.py; do not edit by hand. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp" android:height="108dp"
    android:viewportWidth="108" android:viewportHeight="108">
    <group android:translateX="{offset:.2f}" android:translateY="{offset:.2f}" android:scaleX="{scale:.5f}" android:scaleY="{scale:.5f}">
{paths(mono)}
    </group>
</vector>
'''

ADAPTIVE = '''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background"/>
    <foreground android:drawable="@drawable/ic_launcher_foreground"/>
    <monochrome android:drawable="@drawable/ic_launcher_monochrome"/>
</adaptive-icon>
'''
os.makedirs(f"{res}/drawable", exist_ok=True)
os.makedirs(f"{res}/mipmap-anydpi-v26", exist_ok=True)
open(f"{res}/drawable/ic_launcher_foreground.xml", "w", newline="\n").write(vector(False))
open(f"{res}/drawable/ic_launcher_monochrome.xml", "w", newline="\n").write(vector(True))
for name in ("ic_launcher", "ic_launcher_round"):
    open(f"{res}/mipmap-anydpi-v26/{name}.xml", "w", newline="\n").write(ADAPTIVE)
open(f"{res}/values/ic_launcher_background.xml", "w", newline="\n").write(
    '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n    <!-- The dark theme\'s page colour, so the green mark reads like the app. -->\n'
    '    <color name="ic_launcher_background">#FF0C120F</color>\n</resources>\n'
)
print("launcher icon written")
