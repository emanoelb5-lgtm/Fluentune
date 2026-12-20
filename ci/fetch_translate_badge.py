"""Fetch the official attribution art, without altering Google marks."""
import io, pathlib, struct, urllib.request, zipfile
url="https://docs.cloud.google.com/static/translate/images/google-translate-attribution.zip"
with urllib.request.urlopen(url, timeout=40) as response:
    archive=zipfile.ZipFile(io.BytesIO(response.read(10*1024*1024)))
choices=[]
for entry in archive.infolist():
    name=entry.filename.lower()
    if not name.endswith(".png") or entry.file_size>1500000 or "__macosx" in name: continue
    data=archive.read(entry)
    if data[:8]!=b"\x89PNG\r\n\x1a\n": continue
    w,h=struct.unpack(">II",data[16:24])
    if w<50 or h<8 or not 1.9 < w/h < 12: continue
    # Prefer a full-color horizontal badge readable on a white background.
    score=100*("color" in name)+65*("powered" in name)+15*("translate" in name)-75*("white" in name or "dark" in name)-30*("black" in name)+min(w,1000)/1000
    choices.append((score,entry.filename,data))
if not choices:
    raise RuntimeError("No suitable official PNG in attribution archive: "+", ".join(archive.namelist()))
_,name,data=max(choices,key=lambda x:x[0])
out=pathlib.Path("app/src/main/assets/google_translate_badge.png")
out.parent.mkdir(parents=True,exist_ok=True);out.write_bytes(data)
print("Packaged official attribution:",name)
