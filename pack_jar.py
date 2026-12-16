"""把编译产物 + 资源打成 mod jar。

用法: python pack_jar.py <项目根> <class 目录> <输出 jar>
"""
import os
import sys
import zipfile

root, classes, out = sys.argv[1], sys.argv[2], sys.argv[3]
res = os.path.join(root, "src", "main", "resources")

entries = []
for base in (classes, res):
    for dirpath, _dirnames, filenames in os.walk(base):
        for name in filenames:
            full = os.path.join(dirpath, name)
            arc = os.path.relpath(full, base).replace("\\", "/")
            entries.append((arc, full))

manifest = (
    "Manifest-Version: 1.0\r\n"
    "Specification-Title: lhmr_transmute\r\n"
    "Implementation-Title: lhmr_transmute\r\n"
    "Implementation-Version: 3.2.6-fix1\r\n"
    "MixinConfigs: lhmr_transmute.mixins.json\r\n"
    "\r\n"
).encode("utf-8")

with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
    z.writestr("META-INF/MANIFEST.MF", manifest)
    for arc, full in sorted(entries):
        z.write(full, arc)

with zipfile.ZipFile(out) as z:
    bad = z.testzip()
    print(f"entries={len(z.namelist())} size={os.path.getsize(out)} bad={bad}")
