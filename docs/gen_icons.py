import sys, re, xml.etree.ElementTree as ET
# Usage: gen_icons.py <icons.svg> [<more.svg> ...] <out.kt>. Later files add symbols (docs/icons-extra.svg).
*srcs, out = sys.argv[1:]
NS = "{http://www.w3.org/2000/svg}"
roots = [ET.parse(s).getroot() for s in srcs]
def f(v): return float(v)
def rect_d(e):
    x,y,w,h = (f(e.get(k,0)) for k in ("x","y","width","height"))
    rx = f(e.get("rx", e.get("ry", 0))); ry = f(e.get("ry", rx))
    if rx == 0:
        return f"M{x} {y}H{x+w}V{y+h}H{x}Z"
    return (f"M{x+rx} {y}H{x+w-rx}A{rx} {ry} 0 0 1 {x+w} {y+ry}V{y+h-ry}A{rx} {ry} 0 0 1 {x+w-rx} {y+h}"
            f"H{x+rx}A{rx} {ry} 0 0 1 {x} {y+h-ry}V{y+ry}A{rx} {ry} 0 0 1 {x+rx} {y}Z")
def circle_d(e):
    cx,cy,r = f(e.get("cx",0)), f(e.get("cy",0)), f(e.get("r"))
    return f"M{cx-r} {cy}A{r} {r} 0 1 0 {cx+r} {cy}A{r} {r} 0 1 0 {cx-r} {cy}Z"
def line_d(e):
    return f"M{e.get('x1')} {e.get('y1')}L{e.get('x2')} {e.get('y2')}"
def name_kt(n):
    parts = n.split("-"); return parts[0] + "".join(p.capitalize() for p in parts[1:])
lines = []
names = []
for sym in (x for r in roots for x in r.iter(NS+"symbol")):
    sid = sym.get("id"); names.append(sid)
    sw = sym.get("stroke-width", "1.75"); sfill = sym.get("fill", "none")
    parts = []
    for e in sym:
        tag = e.tag.replace(NS, "")
        d = {"path": lambda e: e.get("d"), "rect": rect_d, "circle": circle_d, "line": line_d}[tag](e)
        fill = e.get("fill", sfill); stroke = e.get("stroke", "currentColor")
        w = e.get("stroke-width", sw)
        parts.append((d, fill != "none", stroke != "none", w))
    body = "\n".join(
        f'            p("{d}", fill = {str(fl).lower()}, stroke = {str(st).lower()}, width = {w}f)'
        for d, fl, st, w in parts)
    lines.append(f'    val {name_kt(sid)}: ImageVector by lazy {{\n        icon("{sid}") {{\n{body}\n        }}\n    }}')
reg = ",\n".join(f'        "{n}" to {name_kt(n)}' for n in names)
kt = f'''package ke.co.scxlabs.synchela.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * GENERATED from synchela-web/assets/icons.svg by gen_icons.py; do not edit by hand.
 * Each icon is the web's 24x24 line glyph. They are drawn in black and tinted where used,
 * the way the web's currentColor works.
 */
object SynchelaIcons {{
    private class Scope(val b: ImageVector.Builder) {{
        fun p(d: String, fill: Boolean, stroke: Boolean, width: Float) {{
            b.addPath(
                pathData = addPathNodes(d),
                fill = if (fill) SolidColor(Color.Black) else null,
                stroke = if (stroke) SolidColor(Color.Black) else null,
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }}
    }}

    private fun icon(name: String, block: Scope.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).also {{ Scope(it).block() }}.build()

{chr(10).join(lines)}

    /** By the web's name, so data that names a glyph ("cart", "sim") finds it. */
    val byName: Map<String, ImageVector> by lazy {{
        mapOf(
{reg},
        )
    }}
}}
'''
open(out, "w", encoding="utf-8").write(kt)
print(len(names), "icons")
