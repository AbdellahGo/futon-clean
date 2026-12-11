"""Verify that the Futon APK has no bundled sources or extensions."""

import argparse
import re
import struct
from pathlib import Path
from zipfile import ZipFile


def class_descriptors(dex):
    if not dex.startswith(b"dex\n"):
        raise ValueError("Invalid DEX header")

    def uint(offset):
        return struct.unpack_from("<I", dex, offset)[0]

    strings_offset = uint(60)
    types_offset = uint(68)
    classes_size, classes_offset = struct.unpack_from("<II", dex, 96)
    for index in range(classes_size):
        type_index = uint(classes_offset + index * 32)
        string_index = uint(types_offset + type_index * 4)
        offset = uint(strings_offset + string_index * 4)
        while dex[offset] & 0x80:
            offset += 1
        start = offset + 1
        yield dex[start:dex.index(0, start)].decode("ascii", errors="replace")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    args = parser.parse_args()
    with ZipFile(args.apk) as archive:
        if any(name == "assets/sources-allowlist.json" or name.startswith("assets/clean/")
               for name in archive.namelist()):
            raise SystemExit("Unexpected allowlist or bundled catalogue.")
        dex_files = [name for name in archive.namelist() if re.fullmatch(r"classes\d*\.dex", name)]
        if not dex_files:
            raise SystemExit("No application DEX found.")
        if any(name.endswith((".apk", ".dex", ".jar")) for name in archive.namelist() if name not in dex_files):
            raise SystemExit("Unexpected embedded executable archive.")
        forbidden = (
            "Lorg/koitharu/kotatsu/parsers/site/",
            "Lorg/koitharu/kotatsu/parsers/core/ParsersBundleImpl",
            "Lorg/koitharu/kotatsu/parsers/model/MangaParserSource",
            "Lio/github/landwarderer/futon/core/content/",
            "Lio/github/landwarderer/futon/core/parser/TestMangaRepository",
        )
        novel_prefix = "Lio/github/landwarderer/futon/novel/data/source/"
        required = {
            "Lio/github/landwarderer/futon/core/parser/EmptyParsersBundle;",
            "Lio/github/landwarderer/futon/mihon/MihonExtensionLoader;",
        }
        for name in dex_files:
            for descriptor in class_descriptors(archive.read(name)):
                required.discard(descriptor)
                if descriptor.startswith(forbidden) or (
                    descriptor.startswith(novel_prefix)
                    and "Repository" in descriptor.removeprefix(novel_prefix)
                    and not descriptor.removeprefix(novel_prefix).startswith("BaseNovelRepository")
                ):
                    raise SystemExit(f"Unapproved parser class in {name}.")
        if required:
            raise SystemExit("Required empty registry or extension loader missing.")
    print(f"Verified the absence of built-in sources and extensions across {len(dex_files)} DEX files.")


if __name__ == "__main__":
    main()
