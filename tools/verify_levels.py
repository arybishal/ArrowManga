#!/usr/bin/env python3
"""
Independent verification of levels.json (stdlib only).

Re-reads levels.json from disk and, for every level, checks:
  * schema: level/name/shape/difficulty/cols/rows/arrows with dir in
    {up, down, left, right} and cells ordered tail -> head;
  * every cell is inside the grid, no cell belongs to two arrows;
  * consecutive cells of an arrow are orthogonally adjacent (a polyline);
  * for arrows of length >= 2, dir equals head - previous cell;
  * solvability: a greedy solver repeatedly removes any arrow whose head
    ray to the board edge contains no cells of other remaining arrows
    (an arrow's own cells never block itself) and must clear the board.

Exit code 0 iff all levels pass.  Run:  python3 verify_levels.py
"""

from __future__ import annotations

import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
STEP = {"up": (0, -1), "down": (0, 1), "left": (-1, 0), "right": (1, 0)}


def check_level(lvl: dict) -> list[str]:
    errors: list[str] = []
    cols, rows, arrows = lvl["cols"], lvl["rows"], lvl["arrows"]

    owner: dict[tuple[int, int], int] = {}
    for i, arrow in enumerate(arrows):
        cells = [tuple(c) for c in arrow["cells"]]
        if not cells:
            errors.append(f"arrow {i}: empty cells")
            continue
        if arrow["dir"] not in STEP:
            errors.append(f"arrow {i}: bad dir {arrow['dir']!r}")
        for x, y in cells:
            if not (0 <= x < cols and 0 <= y < rows):
                errors.append(f"arrow {i}: cell {(x, y)} outside {cols}x{rows}")
            if (x, y) in owner:
                errors.append(f"cell {(x, y)} in both arrow {owner[(x, y)]} and {i}")
            owner[(x, y)] = i
        for a, b in zip(cells, cells[1:]):
            if abs(a[0] - b[0]) + abs(a[1] - b[1]) != 1:
                errors.append(f"arrow {i}: non-adjacent step {a} -> {b}")
        if len(cells) >= 2 and arrow["dir"] in STEP:
            head, prev = cells[-1], cells[-2]
            if (head[0] - prev[0], head[1] - prev[1]) != STEP[arrow["dir"]]:
                errors.append(
                    f"arrow {i}: dir {arrow['dir']} inconsistent with last "
                    f"segment {prev} -> {head}"
                )
    if errors:
        return errors

    # Greedy solver: remove any currently-removable arrow until empty/stuck.
    remaining = set(range(len(arrows)))
    removed = 0
    while remaining:
        progressed = False
        for i in sorted(remaining):
            arrow = arrows[i]
            hx, hy = arrow["cells"][-1]
            dx, dy = STEP[arrow["dir"]]
            x, y, blocked = hx + dx, hy + dy, False
            while 0 <= x < cols and 0 <= y < rows:
                j = owner.get((x, y))
                if j is not None and j != i and j in remaining:
                    blocked = True
                    break
                x, y = x + dx, y + dy
            if not blocked:
                remaining.remove(i)
                removed += 1
                progressed = True
                break
        if not progressed:
            errors.append(
                f"solver stuck: removed {removed}/{len(arrows)}, "
                f"{len(remaining)} arrows remain with no removable arrow"
            )
            break
    return errors


def main() -> int:
    _candidates = [HERE / "levels.json", HERE.parent / "app/src/main/assets/levels.json"]
    _path = next((c for c in _candidates if c.exists()), _candidates[0])
    data = json.loads(_path.read_text(encoding="utf-8"))
    levels = data["levels"]
    failures = 0
    for lvl in levels:
        errors = check_level(lvl)
        status = "PASS" if not errors else "FAIL"
        if errors:
            failures += 1
        print(
            f"L{lvl['level']:>2} {lvl['name']:<10} {lvl['difficulty']:<8} "
            f"{lvl['cols']:>2}x{lvl['rows']:<2} arrows={len(lvl['arrows']):>2} "
            f"solver clears {len(lvl['arrows']) if not errors else '?'}/"
            f"{len(lvl['arrows'])}  {status}"
        )
        for e in errors:
            print(f"     ERROR: {e}")
    print(f"\n{len(levels) - failures}/{len(levels)} levels pass schema + solver checks.")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
