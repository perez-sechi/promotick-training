"""Compile the small static training application using only Python's stdlib."""
import json
import os
from pathlib import Path
import re
import tarfile

commit = os.environ["GIT_COMMIT"]
build = os.environ["BUILD_NUMBER"]
assert re.fullmatch(r"[0-9a-f]{40}", commit)
assert re.fullmatch(r"[0-9]{1,10}", build)
template = Path("src/index.html").read_text()
assert "@@COMMIT@@" in template and "@@BUILD@@" in template
assert "<html" in template and "</html>" in template
output = Path("dist")
output.mkdir(exist_ok=True)
(output / "index.html").write_text(template.replace("@@COMMIT@@", commit).replace("@@BUILD@@", build))
(output / "version.json").write_text(json.dumps({"application": "promotick-proyecto-piloto", "commit": commit, "build": build}) + "\n")
(output / "healthz").write_text("ok\n")
assert "@@" not in (output / "index.html").read_text()
with tarfile.open("piloto.tar.gz", "w:gz") as archive:
    for path in sorted(output.iterdir()):
        archive.add(path, arcname=path.name)
assert Path("piloto.tar.gz").stat().st_size < 524288
print("Static application compiled and release metadata verified")
