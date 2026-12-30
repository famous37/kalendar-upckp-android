"""Create an offline browser import from a private Android reading pair."""
from calendar_lives import Path, load, encode, sha256, build
import sys
folder,out=map(Path,sys.argv[1:])
uk,en=[load(folder/(x+'.json')) for x in ('UA','EN')]
build(uk,en)
out.write_bytes(encode(dict(format='upckp-pair-1',uk=uk,en={k:en[sha256(encode(v)).hexdigest()] for k,v in uk.items()})))
