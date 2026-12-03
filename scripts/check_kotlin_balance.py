import sys


def check(path: str) -> int:
    src = open(path, encoding="utf-8").read()
    depth = 0
    paren = 0
    line = 1
    i = 0
    in_str = False
    in_char = False
    esc = False
    in_line_comment = False
    in_block_comment = False
    n = len(src)
    while i < n:
        c = src[i]
        nxt = src[i + 1] if i + 1 < n else ""
        if c == "\n":
            line += 1
            in_line_comment = False
            i += 1
            continue
        if in_line_comment:
            i += 1
            continue
        if in_block_comment:
            if c == "*" and nxt == "/":
                in_block_comment = False
                i += 2
                continue
            i += 1
            continue
        if in_str:
            if esc:
                esc = False
            elif c == "\\":
                esc = True
            elif c == '"':
                in_str = False
            i += 1
            continue
        if in_char:
            if esc:
                esc = False
            elif c == "\\":
                esc = True
            elif c == "'":
                in_char = False
            i += 1
            continue
        if c == "/" and nxt == "/":
            in_line_comment = True
            i += 2
            continue
        if c == "/" and nxt == "*":
            in_block_comment = True
            i += 2
            continue
        if c == '"':
            in_str = True
            i += 1
            continue
        if c == "'":
            in_char = True
            i += 1
            continue
        if c == "{":
            depth += 1
        elif c == "}":
            depth -= 1
            if depth < 0:
                print(f"{path}: EXTRA closing brace at line {line}")
                return 1
        elif c == "(":
            paren += 1
        elif c == ")":
            paren -= 1
            if paren < 0:
                print(f"{path}: EXTRA closing paren at line {line}")
                return 1
        i += 1
    ok = True
    if depth != 0:
        print(f"{path}: unbalanced braces, depth={depth}")
        ok = False
    if paren != 0:
        print(f"{path}: unbalanced parens, depth={paren}")
        ok = False
    if in_str or in_block_comment:
        print(f"{path}: unterminated string/comment")
        ok = False
    if ok:
        print(f"{path}: OK ({line} lines)")
    return 0 if ok else 1


if __name__ == "__main__":
    rc = 0
    for p in sys.argv[1:]:
        rc |= check(p)
    sys.exit(rc)
