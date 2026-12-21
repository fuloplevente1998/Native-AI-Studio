#!/usr/bin/env python3
"""Check ELF LOAD alignment and uncompressed ZIP offsets in 64-bit Android APKs."""
import argparse
import re
import struct
from zipfile import ZIP_STORED, ZipFile

PAGE = 16384


def check_elf(data):
    if data[:6] != b'\x7fELF\x02\x01':
        raise ValueError('expected little-endian ELF64')
    offset, = struct.unpack_from('<Q', data, 32)
    stride, count = struct.unpack_from('<HH', data, 54)
    if stride < 56 or offset + count * stride > len(data):
        raise ValueError('invalid program header table')
    loads = []
    for index in range(count):
        kind, _, file_offset, address, _, _, _, align = struct.unpack_from(
            '<IIQQQQQQ', data, offset + index * stride)
        if kind == 1:  # PT_LOAD
            if align < PAGE or align & (align - 1) or (file_offset - address) % PAGE:
                raise ValueError(f'bad PT_LOAD {index}, alignment {align}')
            loads.append(align)
    if not loads:
        raise ValueError('no PT_LOAD segments')
    return min(loads)


def verify(path):
    with open(path, 'rb') as raw, ZipFile(path) as apk:
        libraries = [item for item in apk.infolist()
                     if re.fullmatch(r'lib/(arm64-v8a|x86_64)/[^/]+\.so', item.filename)]
        if not libraries:
            raise ValueError('no supported 64-bit native libraries found')
        for item in libraries:
            align = check_elf(apk.read(item))
            packing = 'compressed'
            if item.compress_type == ZIP_STORED:
                raw.seek(item.header_offset + 26)
                name, extra = struct.unpack('<HH', raw.read(4))
                start = raw.tell() + name + extra
                if start % PAGE:
                    raise ValueError(f'{item.filename}: misaligned ZIP offset {start}')
                packing = f'offset={start}'
            print(path, item.filename, f'min_align={align}', packing)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('apk', nargs='+')
    for filename in parser.parse_args().apk:
        verify(filename)
