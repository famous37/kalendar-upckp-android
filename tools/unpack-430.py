"""Materialize the verified bilingual runtime assets for the production variant."""
from hashlib import sha256
from io import BytesIO
import json
import lzma
from pathlib import Path
from zipfile import ZipFile

def install(source, assets):
    data = source.read_bytes()
    if sha256(data).hexdigest() != "2e6c99a2162b8bee3d04dc72b2c69bd064bc9cfaaf21fd320de8264c8fcb957c":
        raise ValueError("Unexpected release asset")
    dest = assets / "lives-uk"
    dest.mkdir(parents=True, exist_ok=True)
    with ZipFile(BytesIO(lzma.decompress(data))) as package:
        codes = {f"{i:04d}" for i in range(1675)}
        files = {f"lives-uk/{lang}{code}.json" for code in codes for lang in ("", "en-")}
        files.add("lives-uk/index.json")
        if sorted(files) != sorted(package.namelist()):
            raise ValueError("Wrong bilingual release contents")
        index = json.loads(package.read("lives-uk/index.json"))
        if len(index) != 1691 or {row[0] for row in index.values()} != codes:
            raise ValueError("Unexpected index")
        digest = sha256()
        for name in sorted(files):
            payload = package.read(name)
            digest.update(("assets/" + name).encode() + b"\0" + sha256(payload).digest())
            (assets / name).write_bytes(payload)
        if digest.hexdigest() != "d42f68fa3c93bd56d5654873da22f5e75d2302a211b7b13f2a9bcb8110307d7a":
            raise ValueError("Offline books differ from the approved edition")
        print("Verified all 1,675 bilingual pairs")

if __name__ == "__main__":
    install(Path("distribution/430/shelf.xz"),Path("app/src/main/assets"))
