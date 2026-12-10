"""Verify the shipped source configuration and class definitions inside an APK."""

import argparse
import json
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
    expected = {
        "schemaVersion": 1,
        "language": "fr",
        "builtInSources": ["ONO_FR_CURATED"],
        "externalPackages": [],
        "externalRepositories": [],
    }
    with ZipFile(args.apk) as archive:
        if json.loads(archive.read("assets/sources-allowlist.json")) != expected:
            raise SystemExit("Unexpected source configuration.")
        dex_files = [name for name in archive.namelist() if re.fullmatch(r"classes\d*\.dex", name)]
        if not dex_files:
            raise SystemExit("No application DEX found.")
        if any(name.endswith((".apk", ".dex", ".jar")) for name in archive.namelist() if name not in dex_files):
            raise SystemExit("Unexpected embedded executable archive.")
        forbidden = (
            "Lorg/koitharu/kotatsu/parsers/site/",
            "Lorg/koitharu/kotatsu/parsers/core/ParsersBundleImpl",
            "Lorg/koitharu/kotatsu/parsers/model/MangaParserSource",
        )
        novel_prefix = "Lio/github/landwarderer/futon/novel/data/source/"
        required = {
            "Lio/github/landwarderer/futon/core/content/OnoCatalogue;",
            "Lio/github/landwarderer/futon/core/content/OnoCatalogueParser;",
            "Lio/github/landwarderer/futon/core/content/ContentPolicy;",
        }
        for name in dex_files:
            for descriptor in class_descriptors(archive.read(name)):
                required.discard(descriptor)
                if descriptor.startswith(forbidden) or (
                    descriptor.startswith(novel_prefix) and "Repository" in descriptor.removeprefix(novel_prefix)
                ):
                    raise SystemExit(f"Unapproved parser class in {name}.")
        if required:
            raise SystemExit("Required Clean catalogue or policy classes missing.")
    print(f"Verified the ONO curated allowlist, policy and parser exclusion across {len(dex_files)} DEX files.")


if __name__ == "__main__":
    main()
