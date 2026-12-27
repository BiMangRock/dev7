# 어른 여섯만 다시 만든다
cd "$(dirname "$0")"; printf '%s\n' ${@:-red yellow tree wither rainbow rage} | xargs -P4 -I{} sh -c 'python3 bloomlings.py ../out grown_{} 2>&1 | grep -i "error\|cubes"; python3 pack.py ../out ../page/m grown_{} >/dev/null'
