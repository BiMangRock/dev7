#!/bin/bash
# 어린이, 청소년, 어른 열여덟을 한꺼번에 다시 만든다. 이름을 주면 그것만 만든다
cd "$(dirname "$0")"; [ $# = 0 ] && set -- {teen_,adult_,grown_}{red,yellow,tree,wither,rainbow,rage}
printf '%s\n' "$@" | xargs -P4 -I{} sh -c 'python3 bloomlings.py ../out {} 2>&1 | grep -i "error\|cubes"; python3 pack.py ../out ../page/m {} >/dev/null'
