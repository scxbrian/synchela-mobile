"""Converts synchela-web/assets/sentisvg.svg (the SyncHela mark) to a Compose ImageVector."""
import re, sys, xml.etree.ElementTree as ET
src, out = sys.argv[1], sys.argv[2]
NS = "{http://www.w3.org/2000/svg}"
root = ET.parse(src).getroot()
grads = {}
for g in root.iter(NS + "linearGradient"):
    pct = lambda v: float(v.rstrip("%")) / 100
    stops = [(float(s.get("offset").rstrip("%")) / 100, s.get("stop-color").lstrip("#")) for s in g.iter(NS + "stop")]
    grads[g.get("id")] = (pct(g.get("x1")), pct(g.get("y1")), pct(g.get("x2")), pct(g.get("y2")), stops)
paths = []
for p in root.iter(NS + "path"):
    d = p.get("d"); gid = re.search(r"url\(#(\w+)\)", p.get("fill")).group(1)
    nums = [float(n) for n in re.findall(r"-?\d+(?:\.\d+)?", d)]
    xs, ys = nums[0::2], nums[1::2]
    x0, y0, x1, y1 = min(xs), min(ys), max(xs), max(ys)
    gx1, gy1, gx2, gy2, stops = grads[gid]
    sx, sy = x0 + gx1 * (x1 - x0), y0 + gy1 * (y1 - y0)
    ex, ey = x0 + gx2 * (x1 - x0), y0 + gy2 * (y1 - y0)
    st = ", ".join(f"{o}f to Color(0xFF{c.upper()})" for o, c in stops)
    paths.append(f'''        b.addPath(
            pathData = addPathNodes("{d}"),
            fill = Brush.linearGradient({st}, start = Offset({sx:.1f}f, {sy:.1f}f), end = Offset({ex:.1f}f, {ey:.1f}f)),
        )''')
kt = f'''package ke.co.scxlabs.synchela.ui.icons

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** GENERATED from synchela-web/assets/sentisvg.svg by docs/gen_logo.py; do not edit by hand. */
object SynchelaLogo {{
    val mark: ImageVector by lazy {{
        val b = ImageVector.Builder("synchela", 240.dp, 240.dp, 240f, 240f)
{chr(10).join(paths)}
        b.build()
    }}
}}
'''
open(out, "w", encoding="utf-8").write(kt); print(len(paths), "paths")
