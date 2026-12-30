"""Export just the committed tree, then compare every archive member with Git."""
import argparse
import hashlib
from pathlib import Path
import subprocess
import zipfile


def git(*args):
    return subprocess.check_output(["git", *args])


def verify(path, commit):
    expected = {}
    for entry in git("ls-tree", "-rz", "--full-tree", commit).split(b"\0"):
        if not entry:
            continue
        metadata, filename = entry.split(b"\t", 1)
        mode, kind, oid = metadata.split()
        if kind != b"blob" or mode not in (b"100644", b"100755"):
            raise ValueError(f"Unsupported entry: {filename!r}")
        expected[filename.decode()] = (mode == b"100755", oid.decode())
    count = len(expected)
    if not count:
        raise ValueError("Empty repository")
    with zipfile.ZipFile(path) as archive:
        if archive.comment != commit.encode():
            raise ValueError("Wrong source revision")
        for item in archive.infolist():
            name = item.filename
            if name.startswith("/") or "\\" in name or ".." in name.split("/"):
                raise ValueError(f"Unsafe path: {name}")
            if item.is_dir():
                continue
            spec = expected.pop(name, None)
            if spec is None:
                raise ValueError(f"Unexpected or duplicate member: {name}")
            executable, oid = spec
            if bool((item.external_attr >> 16) & 0o111) != executable:
                raise ValueError(f"Changed executable bit: {name}")
            # Git object IDs identify repository content. ZIP.read also checks CRC.
            raw = archive.read(item)
            actual = hashlib.sha1(f"blob {len(raw)}\0".encode() + raw).hexdigest()
            if actual != oid:
                raise ValueError(f"Changed file: {name}")
    if expected:
        raise ValueError(f"Missing {len(expected)} files, including {next(iter(expected))}")
    print(f"Verified {count} source files at {commit}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("directory", type=Path, help="New directory outside the checkout")
    args = parser.parse_args()
    commit = git("rev-parse", "HEAD").decode().strip()
    tree = git("rev-parse", "HEAD^{tree}").decode().strip()
    output = args.directory.resolve()
    if output.is_relative_to(Path(git("rev-parse", "--show-toplevel").decode().strip()).resolve()):
        parser.error("Use a location outside the checkout")
    output.mkdir(parents=True, exist_ok=False)
    path = output / f"Calendar-UPCKP-{commit[:12]}.zip"
    git("archive", "--format=zip", "-1", f"--output={path}", commit)
    verify(path, commit)
    with path.open("rb") as file:
        digest = hashlib.file_digest(file, "sha256").hexdigest()
    (output / "SHA256SUMS.txt").write_text(f"{digest}  {path.name}\n")
    (output / "REVISION.txt").write_text(f"commit {commit}\ntree {tree}\n")
    print(f"Source archive SHA-256: {digest}")


if __name__ == "__main__":
    main()
