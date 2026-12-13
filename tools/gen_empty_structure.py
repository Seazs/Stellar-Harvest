"""Writes the empty 3x3x3 structure used as GameTest template (data/stellarharvest/structure/empty.nbt)."""
import gzip
import struct
import sys
from pathlib import Path

DATA_VERSION = 3955  # Minecraft 1.21.1


def name(s):
    b = s.encode("utf-8")
    return struct.pack(">H", len(b)) + b


def tag_int(n, v):
    return b"\x03" + name(n) + struct.pack(">i", v)


def tag_list(n, elem_type, payloads):
    return b"\x09" + name(n) + bytes([elem_type]) + struct.pack(">i", len(payloads)) + b"".join(payloads)


def compound_payload(*tags):
    return b"".join(tags) + b"\x00"


def tag_string(n, v):
    return b"\x08" + name(n) + name(v)


root = b"\x0a" + name("") + compound_payload(
    tag_int("DataVersion", DATA_VERSION),
    tag_list("size", 3, [struct.pack(">i", 3)] * 3),
    tag_list("palette", 10, [compound_payload(tag_string("Name", "minecraft:air"))]),
    tag_list("blocks", 10, []),
    tag_list("entities", 10, []),
)

out = Path(sys.argv[1]) / "src/main/resources/data/stellarharvest/structure/empty.nbt"
out.parent.mkdir(parents=True, exist_ok=True)
out.write_bytes(gzip.compress(root))
print("written", out)
