# 여섯 종류를 넷씩 나란히 만들고 꾸린다: gen.sh [종류 ...]
cd "$(dirname "$0")"; printf '%s\n' ${@:-red yellow tree wither rainbow rage} | xargs -P4 -I{} sh -c 'python3 bloomlings.py ../out {} | grep -v Trace && python3 pack.py ../out ../page/m grown_{} adult_{} teen_{} >/dev/null'
