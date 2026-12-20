#!/usr/bin/env python3
"""
ArrowManga level generator (stdlib only).

Game rule modelled here
-----------------------
A board is a shape mask filled with bent polyline arrows.  Each arrow's
cells are ordered tail -> head; the head is the last cell and `dir` is the
exit direction (for length >= 2 it equals head - previous cell).  Tapping an
arrow removes it iff the straight ray from its head, in `dir`, to the board
edge contains no cells belonging to other remaining arrows.  An arrow's own
cells never block itself.

Guaranteed solvability (reverse construction)
---------------------------------------------
Arrows are *placed* in reverse removal order.  When an arrow is placed, its
head ray is required to contain no already-placed arrow cells (those are the
arrows that will be removed *later*).  Its ray may cross not-yet-placed
cells, because those arrows are removed *earlier*.  Therefore removing the
arrows in exact reverse placement order always works: by the time an arrow
is removed, every cell in its ray belongs to an already-removed arrow (or
to itself).  The dependency graph is thus acyclic by construction, and the
greedy solver below (repeatedly remove any removable arrow) is also
guaranteed to clear the board.  Every generated level is nevertheless
verified with that solver, and attempts that do not clear 100% are rejected.

Placement order heuristic: seed each new arrow at a deepest remaining cell
(largest distance-to-outside) and walk generally outwards, so early-placed
(late-removed) arrows sit in the interior and later-placed (early-removed)
arrows sit near the boundary pointing out.  Orientation of each path is
chosen among the orientations that satisfy the reverse-construction rule,
preferring few blockers on easy levels and many blockers on hard levels
(more blockers = the arrow only becomes removable late = harder).
"""

from __future__ import annotations

import json
import random
from collections import deque
from pathlib import Path

HERE = Path(__file__).resolve().parent

DIRS = {"up": (0, -1), "down": (0, 1), "left": (-1, 0), "right": (1, 0)}
DIR_NAME = {v: k for k, v in DIRS.items()}

# ---------------------------------------------------------------------------
# Shape masks.  '#' = filled cell.  Each mask is drawn bold (no 1-cell-wide
# features that matter) so it survives area-coverage scaling to the
# target grid sizes (tutorial ~7 cells up to hard ~18 cells).  Masks are
# scaled with aspect preserved; see scale_mask().
# ---------------------------------------------------------------------------

SHAPES: dict[str, list[str]] = {
    "heart": [
        "..###.....###..",
        ".#####...#####.",
        "#######.#######",
        "###############",
        "###############",
        ".#############.",
        ".#############.",
        "..###########..",
        "..###########..",
        "...#########...",
        "....#######....",
        ".....#####.....",
        "......###......",
        ".......#.......",
    ],
    "star": [
        ".......#.......",
        "......###......",
        "......###......",
        "......###......",
        ".....#####.....",
        ".#############.",
        "..###########..",
        "...#########...",
        "....#######....",
        "...#########...",
        "..#####.#####..",
        "..####...####..",
        ".####.....####.",
        ".###.......###.",
        ".##.........##.",
    ],
    "apple": [
        ".......##......",
        "......####.....",
        ".......##......",
        "....#######....",
        "..###########..",
        ".#############.",
        "###############",
        "###############",
        "###############",
        ".#############.",
        ".#############.",
        "..###########..",
        "...#########...",
        "....##...##....",
    ],
    "leaf": [
        "...........#####",
        ".........#######",
        ".......#########",
        ".....##########.",
        "...##########...",
        "..##########....",
        ".#########......",
        "########........",
        "#######.........",
        "#####...........",
        "###.............",
        "##..............",
    ],
    "pear": [
        "......##.......",
        ".....####......",
        "......##.......",
        ".....####......",
        "....######.....",
        "....######.....",
        "...########....",
        "..##########...",
        ".############..",
        "###############",
        "###############",
        ".#############.",
        "..###########..",
        "...#########...",
    ],
    "mushroom": [
        ".....#####.....",
        "...#########...",
        "..###########..",
        ".#############.",
        "###############",
        "###############",
        ".#############.",
        "..###########..",
        ".....#####.....",
        ".....#####.....",
        ".....#####.....",
        "....#######....",
        "....#######....",
    ],
    "fish": [
        ".....######.....",
        "...##########...",
        ".############.##",
        "#############.##",
        "##############..",
        "#############.##",
        ".############.##",
        "...##########...",
        ".....######.....",
    ],
    "cat": [
        ".##.........##.",
        ".###.......###.",
        ".####.....####.",
        ".#############.",
        "###############",
        "###############",
        ".#############.",
        "..###########..",
        "...#########...",
        "..###########..",
        ".#############.",
        ".#############.",
        "###############",
    ],
    "butterfly": [
        ".####.....####.",
        "######...######",
        "#######.#######",
        ".#############.",
        "..###########..",
        "...####.####...",
        "...####.####...",
        "..###########..",
        ".#############.",
        "#######.#######",
        "######...######",
        ".####.....####.",
    ],
    "crab": [
        "##...........##",
        "###.........###",
        ".###.......###.",
        "..###########..",
        ".#############.",
        "###############",
        "###############",
        ".#############.",
        "##.#########.##",
        "###..#####..###",
        "##....###....##",
    ],
    "owl": [
        ".##.......##.",
        ".###.....###.",
        ".###########.",
        "#############",
        "#############",
        "#############",
        "#############",
        "#############",
        ".###########.",
        ".###########.",
        "..#########..",
        "..#########..",
        "...##...##...",
    ],
    "pineapple": [
        ".....#.#.#.....",
        "....#######....",
        ".....#####.....",
        "....#######....",
        "...#########...",
        "..###########..",
        "..###########..",
        ".#############.",
        ".#############.",
        ".#############.",
        "..###########..",
        "..###########..",
        "...#########...",
        "....#######....",
    ],
    "rocket": [
        ".......#.......",
        "......###......",
        "......###......",
        ".....#####.....",
        ".....#####.....",
        "....#######....",
        "....#######....",
        "....#######....",
        "...#########...",
        "..###########..",
        ".###.#####.###.",
        ".##...###...##.",
        "......###......",
        ".....#####.....",
        "......###......",
        ".......#.......",
    ],
    "balloon": [
        "....#######....",
        "..###########..",
        ".#############.",
        "###############",
        "###############",
        "###############",
        ".#############.",
        ".#############.",
        "..###########..",
        "...#########...",
        "....#######....",
        "......###......",
        ".....#####.....",
        ".....#####.....",
        "......###......",
    ],
    "elephant": [
        "....########...",
        "..############.",
        ".#############.",
        "###############",
        "############.##",
        "############.##",
        ".##########..##",
        ".##########...#",
        "..########.....",
        "..##..##..##...",
        "..##..##..##...",
        "..##..##..##...",
    ],
}

# ---------------------------------------------------------------------------
# Mask scaling / cleanup
# ---------------------------------------------------------------------------


def mask_cells(rows: list[str]) -> set[tuple[int, int]]:
    return {(x, y) for y, row in enumerate(rows) for x, ch in enumerate(row) if ch == "#"}


def scale_mask(shape: str, max_dim: int) -> tuple[int, int, set[tuple[int, int]]]:
    """Scale a shape mask so its larger side is ~max_dim, aspect preserved.

    Area-coverage sampling: a target cell is filled when at least 35% of
    the source area it covers is filled.  This preserves thin features
    (fish tail, rocket fins, cat ears, owl feet) at small sizes far better
    than nearest-neighbour sampling, which deletes them.  Then cleanup:
    drop connected components of < 3 cells (scaling artefacts / detached
    specks), then trim empty border rows/columns.
    Returns (cols, rows, cells).
    """
    src = SHAPES[shape]
    sh, sw = len(src), len(src[0])
    # Board cap: at most 16 columns x 18 rows, whatever max_dim asks for.
    scale = min(max_dim / max(sw, sh), 16 / sw, 18 / sh)
    cols = max(4, round(sw * scale))
    rows = max(4, round(sh * scale))
    cells: set[tuple[int, int]] = set()
    sub = 6  # supersamples per axis for the coverage estimate
    for y in range(rows):
        for x in range(cols):
            hits = 0
            for j in range(sub):
                sy = min(sh - 1, int((y + (j + 0.5) / sub) * sh / rows))
                for i in range(sub):
                    sx = min(sw - 1, int((x + (i + 0.5) / sub) * sw / cols))
                    if src[sy][sx] == "#":
                        hits += 1
            if hits / (sub * sub) >= 0.35:
                cells.add((x, y))

    # Drop tiny detached components (keep components of >= 3 cells; a real
    # detached part such as a basket/tail is bigger than that, specks are not).
    seen: set[tuple[int, int]] = set()
    keep: set[tuple[int, int]] = set()
    for start in cells:
        if start in seen:
            continue
        comp, stack = [], [start]
        seen.add(start)
        while stack:
            c = stack.pop()
            comp.append(c)
            for dx, dy in DIRS.values():
                n = (c[0] + dx, c[1] + dy)
                if n in cells and n not in seen:
                    seen.add(n)
                    stack.append(n)
        if len(comp) >= 3:
            keep.update(comp)
    cells = keep

    # Trim empty borders.
    xs = [c[0] for c in cells]
    ys = [c[1] for c in cells]
    minx, miny = min(xs), min(ys)
    cells = {(x - minx, y - miny) for x, y in cells}
    return max(xs) - minx + 1, max(ys) - miny + 1, cells


def depth_map(cells: set[tuple[int, int]]) -> dict[tuple[int, int], int]:
    """Distance (in cells) from each mask cell to the nearest non-mask cell.

    Boundary cells have depth 1; deep interior cells have larger depth.
    """
    depth: dict[tuple[int, int], int] = {}
    queue: deque[tuple[int, int]] = deque()
    for c in cells:
        if any((c[0] + dx, c[1] + dy) not in cells for dx, dy in DIRS.values()):
            depth[c] = 1
            queue.append(c)
    while queue:
        c = queue.popleft()
        for dx, dy in DIRS.values():
            n = (c[0] + dx, c[1] + dy)
            if n in cells and n not in depth:
                depth[n] = depth[c] + 1
                queue.append(n)
    return depth


# ---------------------------------------------------------------------------
# Solver (greedy) + difficulty metrics
# ---------------------------------------------------------------------------


def ray_cells(head: tuple[int, int], direction: str, cols: int, rows: int):
    dx, dy = DIRS[direction]
    x, y = head
    while True:
        x, y = x + dx, y + dy
        if not (0 <= x < cols and 0 <= y < rows):
            return
        yield (x, y)


def solve(arrows: list[dict], cols: int, rows: int) -> dict:
    """Greedily remove any removable arrow until empty or stuck.

    Returns dict with cleared flag, removal order, initial removable count,
    dependency depth (longest blocker chain) and mean blocker count.
    """
    n = len(arrows)
    owner: dict[tuple[int, int], int] = {}
    for i, a in enumerate(arrows):
        for c in a["cells"]:
            owner[tuple(c)] = i
    blockers: list[set[int]] = []
    for i, a in enumerate(arrows):
        head = tuple(a["cells"][-1])
        b = {owner[c] for c in ray_cells(head, a["dir"], cols, rows) if c in owner}
        b.discard(i)  # own cells never block itself
        blockers.append(b)

    remaining = set(range(n))
    order: list[int] = []
    initial_removable = sum(1 for i in remaining if not blockers[i])
    while remaining:
        ready = [i for i in remaining if not (blockers[i] & remaining)]
        if not ready:
            break
        pick = ready[0]
        remaining.remove(pick)
        order.append(pick)

    # Longest dependency chain (only meaningful if acyclic, which the
    # construction guarantees; guard against cycles anyway).
    memo: dict[int, int] = {}

    def chain(i: int, visiting: frozenset[int]) -> int:
        if i in memo:
            return memo[i]
        if i in visiting:
            return 0
        best = 0
        for b in blockers[i]:
            best = max(best, chain(b, visiting | {i}))
        memo[i] = best + 1
        return memo[i]

    depth = max((chain(i, frozenset()) for i in range(n)), default=0)
    return {
        "cleared": not remaining,
        "removed": len(order),
        "order": order,
        "initial_removable": initial_removable,
        "dependency_depth": depth,
        "avg_blockers": (sum(len(b) for b in blockers) / n) if n else 0.0,
    }


def bends(arrow: dict) -> int:
    cells = [tuple(c) for c in arrow["cells"]]
    count = 0
    for a, b, c in zip(cells, cells[1:], cells[2:]):
        if (b[0] - a[0], b[1] - a[1]) != (c[0] - b[0], c[1] - b[1]):
            count += 1
    return count


def difficulty_score(arrows: list[dict], cols: int, rows: int, sol: dict) -> float:
    """0..~100 composite: board size, arrow count, dependency depth,
    scarcity of initially-removable arrows, blockers and bends."""
    n = len(arrows)
    cells = sum(len(a["cells"]) for a in arrows)
    init_ratio = sol["initial_removable"] / n if n else 1.0
    avg_bends = sum(bends(a) for a in arrows) / n if n else 0.0
    score = (
        22 * min(1.0, cells / 170)
        + 30 * min(1.0, n / 65)
        + 20 * min(1.0, sol["dependency_depth"] / 9)
        + 14 * (1.0 - min(1.0, init_ratio / 0.45))
        + 8 * min(1.0, sol["avg_blockers"] / 4)
        + 6 * min(1.0, avg_bends / 2)
    )
    return round(score, 1)


# ---------------------------------------------------------------------------
# Partition construction (reverse removal order)
# ---------------------------------------------------------------------------


def orientations(path: list[tuple[int, int]]):
    """Yield (cells tail->head, dir) for both ends of a path (or 4 dirs if
    the path is a single cell)."""
    if len(path) == 1:
        for name in DIRS:
            yield list(path), name
        return
    head, prev = path[-1], path[-2]
    yield list(path), DIR_NAME[(head[0] - prev[0], head[1] - prev[1])]
    rev = list(reversed(path))
    head, prev = rev[-1], rev[-2]
    yield rev, DIR_NAME[(head[0] - prev[0], head[1] - prev[1])]


def partition(
    cells: set[tuple[int, int]],
    cols: int,
    rows: int,
    rng: random.Random,
    len_lo: int,
    len_hi: int,
    blocker_pref: float,
    bend_pref: float,
) -> list[dict] | None:
    """Partition mask cells into arrows by reverse construction.

    blocker_pref: -1 prefer clear heads (easy), +1 prefer blocked heads (hard).
    Returns arrows (placement order = reverse removal order) or None on failure.
    """
    depth = depth_map(cells)
    remaining = set(cells)
    placed: set[tuple[int, int]] = set()
    arrows: list[dict] = []
    failed_seeds: set[tuple[int, int]] = set()

    while remaining:
        # Seed at a deepest remaining cell (interior first).  Small random
        # jitter among near-deepest cells keeps attempts diverse.  Seeds that
        # could not be placed in the current state are deferred: placing a
        # different arrow first is still valid reverse construction, as long
        # as that arrow's ray avoids already-placed cells.
        candidates = remaining - failed_seeds
        if not candidates:
            # Last resort: merge a stuck cell into the tail of an adjacent
            # already-placed arrow (head/dir unchanged).  This can in
            # principle create a dependency cycle, so the caller solver-
            # verifies the finished board and rejects the attempt if it does
            # not clear.
            merged = False
            for cell in sorted(remaining):
                for other in arrows:
                    tail = tuple(other["cells"][0])
                    if abs(tail[0] - cell[0]) + abs(tail[1] - cell[1]) == 1:
                        other["cells"] = [list(cell)] + other["cells"]
                        remaining.discard(cell)
                        placed.add(cell)
                        merged = True
                        break
                if merged:
                    break
            if not merged:
                return None
            failed_seeds.clear()
            continue
        max_d = max(depth[c] for c in candidates)
        seeds = [c for c in candidates if depth[c] >= max_d - (1 if rng.random() < 0.35 else 0)]
        seed = rng.choice(seeds)

        target = rng.randint(len_lo, len_hi)
        target = min(target, len(remaining))

        placed_arrow = None
        # Try the grown path, then progressively shorter prefixes of it, then
        # a fresh regrowth; a shorter path has a different head and often
        # satisfies the ray rule when the full path does not.
        for _attempt in range(14):
            path = [seed]
            in_path = {seed}
            while len(path) < target:
                cur = path[-1]
                cands = []
                for dx, dy in DIRS.values():
                    n = (cur[0] + dx, cur[1] + dy)
                    if n in remaining and n not in in_path:
                        cands.append(n)
                if not cands:
                    break
                prev_dir = None
                if len(path) >= 2:
                    prev_dir = (cur[0] - path[-2][0], cur[1] - path[-2][1])

                def weight(n: tuple[int, int]) -> float:
                    w = rng.random() * 1.6
                    # Walk generally outwards (depth non-increasing) so the
                    # head ends up pointing out of the shape; penalise going
                    # deeper than the seed.
                    w += 1.1 * (depth[cur] - depth[n])
                    if depth[n] > depth[seed]:
                        w -= 2.0
                    # Warnsdorff: prefer cells with few onward moves so we
                    # do not strand single cells.
                    onward = sum(
                        1
                        for dx, dy in DIRS.values()
                        if (n[0] + dx, n[1] + dy) in remaining
                        and (n[0] + dx, n[1] + dy) not in in_path
                        and (n[0] + dx, n[1] + dy) != cur
                    )
                    w += 0.55 * (3 - onward)
                    if prev_dir is not None:
                        step = (n[0] - cur[0], n[1] - cur[1])
                        w += bend_pref if step != prev_dir else -bend_pref * 0.4
                    return w

                nxt = max(cands, key=weight)
                path.append(nxt)
                in_path.add(nxt)

            # Evaluate orientations of the full path and its prefixes
            # (prefix = drop cells from the grown end; the dropped cells stay
            # in `remaining` for later arrows).
            options = []
            for cut in range(len(path), 0, -1):
                if cut < len(path) and cut < 2:
                    continue
                # Prefix (contains the seed) and suffix (contains the grown
                # end); dropped cells stay in `remaining` for later arrows.
                subs = [path[:cut]]
                if cut < len(path):
                    subs.append(path[len(path) - cut:])
                for sub in subs:
                    for ocells, odir in orientations(sub):
                        head = ocells[-1]
                        ray = list(ray_cells(head, odir, cols, rows))
                        if any(c in placed for c in ray):
                            continue  # would break the solvability guarantee
                        own = set(ocells)
                        blockers = sum(1 for c in ray if c in remaining and c not in own)
                        # Prefer full-length paths; then blocker preference;
                        # prefer heads nearer the boundary when going easy.
                        score = (
                            3.0 * (cut == len(path))
                            + 1.0 * (seed in sub)
                            + 0.35 * cut
                            + blocker_pref * 0.9 * min(blockers, 6)
                            + rng.random() * 0.8
                        )
                        options.append((score, ocells, odir))
                if options and cut == len(path):
                    break  # full path works; do not shorten
            if options:
                options.sort(key=lambda o: o[0], reverse=True)
                _, ocells, odir = options[0]
                placed_arrow = {"cells": [list(c) for c in ocells], "dir": odir}
                break

        if placed_arrow is None:
            failed_seeds.add(seed)  # defer this seed; try another cell first
            continue
        for c in placed_arrow["cells"]:
            remaining.discard(tuple(c))
            placed.add(tuple(c))
        arrows.append(placed_arrow)
        failed_seeds.clear()

    # Merge any single-cell arrows into a neighbour (tail or head) when
    # possible (a lone cell does not read as an arrow); the merge is kept
    # only if the solver still clears the board.
    i = 0
    while i < len(arrows):
        if len(arrows[i]["cells"]) != 1:
            i += 1
            continue
        cell = tuple(arrows[i]["cells"][0])
        merged = False
        for j, other in enumerate(arrows):
            if j == i or merged:
                continue
            tail = tuple(other["cells"][0])
            head = tuple(other["cells"][-1])
            # Option A: prepend to the neighbour's tail (head/dir unchanged).
            # Option B: append beyond the neighbour's head, making the cell
            # the new head with dir = old head -> cell.  Either is kept only
            # if the solver still clears the whole board.
            variants = []
            if abs(tail[0] - cell[0]) + abs(tail[1] - cell[1]) == 1:
                variants.append(([list(cell)] + other["cells"], other["dir"]))
            if abs(head[0] - cell[0]) + abs(head[1] - cell[1]) == 1:
                new_dir = DIR_NAME[(cell[0] - head[0], cell[1] - head[1])]
                variants.append((other["cells"] + [list(cell)], new_dir))
            for new_cells, new_dir in variants:
                trial = [dict(a, cells=[list(c) for c in a["cells"]]) for a in arrows]
                trial[j]["cells"] = [list(c) for c in new_cells]
                trial[j]["dir"] = new_dir
                del trial[i]
                if solve(trial, cols, rows)["cleared"]:
                    arrows = trial
                    merged = True
                    break
        if not merged:
            i += 1

    return arrows


# ---------------------------------------------------------------------------
# Level plan: 50 levels, rising difficulty
# ---------------------------------------------------------------------------

# (difficulty label, shape order, nominal max_dim range, arrow length range,
#  blocker preference, bend preference, target arrow-count range,
#  target mask-cell range)
# Grid size per level is chosen by target cell count (see build_levels), so
# sparse shapes (leaf, rocket, star) get a larger grid and dense shapes
# (owl, cat, balloon) a smaller one than the nominal dimension alone would
# give; that keeps difficulty comparable across shapes within a tier.
BLOCKS = [
    ("Tutorial", ["heart", "star", "apple", "balloon", "leaf"],
     (7, 8), (4, 6), -1.0, 0.2, (5, 10), (24, 38)),
    ("Easy", ["pear", "mushroom", "fish", "cat", "butterfly",
              "crab", "owl", "pineapple", "rocket", "elephant"],
     (9, 10), (3, 5), -0.4, 0.5, (10, 22), (38, 58)),
    ("Normal", list(SHAPES.keys()),
     (11, 13), (2, 4), 0.35, 0.8, (20, 38), (62, 98)),
    ("Hard", list(SHAPES.keys()) + ["heart", "cat", "crab", "elephant", "rocket"],
     (15, 18), (2, 3), 1.0, 1.0, (36, 72), (105, 165)),
]


def generate_level(shape: str, difficulty: str, max_dim: int,
                   len_range: tuple[int, int], blocker_pref: float,
                   bend_pref: float, target_arrows: tuple[int, int],
                   base_seed: int) -> dict:
    cols, rows, cells = scale_mask(shape, max_dim)
    best = None
    # Sparse shapes (leaf, star) need more attempts to find a board with
    # enough arrows/blockers on Hard; easy tiers settle quickly.
    max_attempts = {"Tutorial": 30, "Easy": 30, "Normal": 40, "Hard": 70}[difficulty]
    for attempt in range(max_attempts):
        rng = random.Random(base_seed * 100003 + attempt)
        arrows = partition(cells, cols, rows, rng, len_range[0], len_range[1],
                           blocker_pref, bend_pref)
        if arrows is None:
            continue
        sol = solve(arrows, cols, rows)
        if not sol["cleared"]:
            continue  # should not happen by construction; reject regardless
        n = len(arrows)
        singles = sum(1 for a in arrows if len(a["cells"]) == 1)
        # Attempt quality: arrow count inside target band, no single-cell
        # arrows, and a sensible initially-removable ratio for the tier.
        lo, hi = target_arrows
        count_penalty = 0 if lo <= n <= hi else min(abs(n - lo), abs(n - hi)) * 2
        init_ratio = sol["initial_removable"] / n
        ratio_target = {"Tutorial": 0.55, "Easy": 0.48, "Normal": 0.40, "Hard": 0.30}[difficulty]
        # Among otherwise-good attempts, prefer the harder board on higher
        # tiers and the gentler board on Tutorial/Easy.
        score_weight = {"Tutorial": -0.05, "Easy": -0.02, "Normal": 0.04, "Hard": 0.10}[difficulty]
        quality = (
            -count_penalty
            - 15 * singles
            - 10 * abs(init_ratio - ratio_target)
            + 0.15 * sol["dependency_depth"]
            + score_weight * difficulty_score(arrows, cols, rows, sol)
            + rng.random() * 0.01
        )
        if best is None or quality > best[0]:
            best = (quality, arrows, sol)
        if count_penalty == 0 and singles == 0 and abs(init_ratio - ratio_target) < 0.10:
            break
    if best is None:
        raise RuntimeError(f"could not generate {shape} ({difficulty}, dim={max_dim})")
    _, arrows, sol = best
    return {
        "name": shape.capitalize(),
        "shape": shape,
        "difficulty": difficulty,
        "cols": cols,
        "rows": rows,
        "arrows": arrows,
        "_cells": len(cells),
        "_sol": sol,
        "_score": difficulty_score(arrows, cols, rows, sol),
    }


def build_levels() -> list[dict]:
    levels: list[dict] = []
    for block_idx, (difficulty, shapes, dim_range, len_range,
                    blocker_pref, bend_pref, target_arrows,
                    cell_range) in enumerate(BLOCKS):
        block_levels = []
        for idx, shape in enumerate(shapes):
            # Target board size grows across the block.  Pick the grid
            # dimension whose scaled mask cell count is closest to the
            # target, with a small penalty for straying from the nominal
            # dimension range for the tier.
            frac = idx / max(1, len(shapes) - 1)
            nominal_dim = dim_range[0] + frac * (dim_range[1] - dim_range[0])
            target_cells = cell_range[0] + frac * (cell_range[1] - cell_range[0])
            # Tutorial grids stay within 6-8; other tiers may stray by one.
            search_hi = dim_range[1] if difficulty == "Tutorial" else dim_range[1] + 1
            max_dim = min(
                range(max(5, dim_range[0] - 2), search_hi + 1),
                key=lambda d: abs(len(scale_mask(shape, d)[2]) - target_cells)
                + 3 * abs(d - nominal_dim),
            )
            lvl = generate_level(
                shape, difficulty, max_dim, len_range, blocker_pref,
                bend_pref, target_arrows,
                base_seed=block_idx * 1000 + idx * 17 + 7,
            )
            block_levels.append(lvl)
        # Order levels inside the tier by measured difficulty, easiest first,
        # but never put the same shape twice in a row (the Hard tier repeats
        # five shapes); swap a repeat with the next different shape.
        block_levels.sort(key=lambda l: l["_score"])
        for i in range(1, len(block_levels)):
            if block_levels[i]["shape"] != block_levels[i - 1]["shape"]:
                continue
            # Swap one of the pair with the nearest level (either direction)
            # that creates no new adjacency.  Trying both positions of the
            # pair matters at the end of the tier: swapping the first of the
            # pair keeps the hardest level last.
            candidates = sorted(
                ((pos, j) for pos in (i - 1, i)
                 for j in range(len(block_levels)) if j not in (i - 1, i)),
                key=lambda pj: (abs(pj[1] - pj[0]), pj[0] == i),
            )
            for pos, j in candidates:
                trial = list(block_levels)
                trial[pos], trial[j] = trial[j], trial[pos]
                # Only the neighbourhoods of the two swapped positions can
                # gain a new adjacency; check those (a global check would
                # be poisoned by a repeat elsewhere that is fixed later).
                ks = {k for k in (pos - 1, pos, pos + 1, j - 1, j, j + 1)
                      if 1 <= k < len(trial)}
                if all(trial[k]["shape"] != trial[k - 1]["shape"] for k in ks):
                    block_levels = trial
                    break
        levels.extend(block_levels)
    for i, lvl in enumerate(levels, start=1):
        lvl["level"] = i
    return levels


# ---------------------------------------------------------------------------
# Report
# ---------------------------------------------------------------------------

HEAD_GLYPH = {"up": "^", "down": "v", "left": "<", "right": ">"}


def preview(lvl: dict) -> str:
    grid = [["."] * lvl["cols"] for _ in range(lvl["rows"])]
    for a in lvl["arrows"]:
        for x, y in a["cells"]:
            grid[y][x] = "#"
    for a in lvl["arrows"]:
        hx, hy = a["cells"][-1]
        grid[hy][hx] = HEAD_GLYPH[a["dir"]]
    return "\n".join("".join(r) for r in grid)


def mask_preview(shape: str, max_dim: int = 13) -> str:
    cols, rows, cells = scale_mask(shape, max_dim)
    return "\n".join(
        "".join("#" if (x, y) in cells else "." for x in range(cols))
        for y in range(rows)
    )


def write_report(levels: list[dict], path: Path) -> None:
    lines: list[str] = []
    lines.append("# ArrowManga — generated levels report")
    lines.append("")
    lines.append(
        "Generated by `generator.py` (stdlib only, deterministic seeds). "
        "Solvability is guaranteed by reverse construction (see the module "
        "docstring) and every level below was additionally verified with the "
        "greedy solver; `verify_levels.py` re-reads `levels.json` and "
        "independently re-proves that all 50 levels clear."
    )
    lines.append("")
    lines.append("## Level table")
    lines.append("")
    lines.append(
        "| Level | Shape | Grid | Cells | Arrows | Avg len | Bends/arrow | "
        "Initially removable | Dependency depth | Difficulty | Score | Solver |"
    )
    lines.append("|---|---|---|---|---|---|---|---|---|---|---|---|")
    for lvl in levels:
        arrows = lvl["arrows"]
        n = len(arrows)
        sol = lvl["_sol"]
        avg_len = lvl["_cells"] / n
        avg_bends = sum(bends(a) for a in arrows) / n
        lines.append(
            f"| {lvl['level']} | {lvl['name']} | {lvl['cols']}x{lvl['rows']} | "
            f"{lvl['_cells']} | {n} | {avg_len:.1f} | {avg_bends:.1f} | "
            f"{sol['initial_removable']}/{n} | {sol['dependency_depth']} | "
            f"{lvl['difficulty']} | {lvl['_score']} | "
            f"{'PASS (clears ' + str(sol['removed']) + '/' + str(n) + ')' if sol['cleared'] else 'FAIL'} |"
        )
    lines.append("")
    lines.append(
        "Score = composite of board cells, arrow count, dependency depth "
        "(longest blocker chain), scarcity of initially-removable arrows, "
        "mean blockers and bends (0-100). Levels are ordered by score inside "
        "each difficulty tier, except that same-shape repeats in the Hard "
        "tier are separated so no shape appears twice in a row. Grid size "
        "is chosen per shape by target mask-cell count, so sparse shapes "
        "(leaf, rocket, star) get larger grids and dense shapes (owl, cat) "
        "smaller ones than the tier's nominal dimension."
    )
    lines.append("")
    lines.append("## ASCII previews (mask outline, head shown as ^ v < >)")
    lines.append("")
    for lvl_no in (1, 5, 15, 25, 40, 50):
        lvl = levels[lvl_no - 1]
        lines.append(
            f"### Level {lvl['level']} — {lvl['name']} ({lvl['difficulty']}, "
            f"{lvl['cols']}x{lvl['rows']}, {len(lvl['arrows'])} arrows)"
        )
        lines.append("")
        lines.append("```")
        lines.append(preview(lvl))
        lines.append("```")
        lines.append("")
    lines.append("## Shape mask gallery (scaled to max dimension 13)")
    lines.append("")
    lines.append(
        "Sanity check that every shape stays recognisable at gameplay size. "
        "Tutorial levels use max dimension 7-8, hard levels 15-18."
    )
    lines.append("")
    for shape in SHAPES:
        lines.append(f"### {shape.capitalize()}")
        lines.append("")
        lines.append("```")
        lines.append(mask_preview(shape))
        lines.append("```")
        lines.append("")
    path.write_text("\n".join(lines), encoding="utf-8")


def main() -> None:
    levels = build_levels()
    assert len(levels) == 50, len(levels)
    out = {
        "levels": [
            {
                "level": lvl["level"],
                "name": lvl["name"],
                "shape": lvl["shape"],
                "difficulty": lvl["difficulty"],
                "cols": lvl["cols"],
                "rows": lvl["rows"],
                "arrows": lvl["arrows"],
            }
            for lvl in levels
        ]
    }
    (HERE / "levels.json").write_text(json.dumps(out, indent=1), encoding="utf-8")
    write_report(levels, HERE / "levels-report.md")
    for lvl in levels:
        sol = lvl["_sol"]
        print(
            f"L{lvl['level']:>2} {lvl['name']:<10} {lvl['difficulty']:<8} "
            f"{lvl['cols']:>2}x{lvl['rows']:<2} cells={lvl['_cells']:>3} "
            f"arrows={len(lvl['arrows']):>2} init_removable="
            f"{sol['initial_removable']:>2} depth={sol['dependency_depth']} "
            f"score={lvl['_score']:>5} solver={'PASS' if sol['cleared'] else 'FAIL'}"
        )
    print(f"\nWrote {HERE / 'levels.json'} and {HERE / 'levels-report.md'}")


if __name__ == "__main__":
    main()
