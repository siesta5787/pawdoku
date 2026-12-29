package io.github.siesta5787.pawdoku.game

/** Deduction techniques, ordered by how hard they are for a human to spot. */
enum class Technique(val level: Int) {
    WRONG_MARK(0),
    CROSS_OUT(1),
    LAST_SPOT(1),
    CONFINED(2),
    LOOKAHEAD(3),
    GROUP_COUNT(4),
    REVEAL(5),
}

/** Group names; `{region}`/`{regions}`/`{piece}` placeholders are filled in by the UI theme. */
enum class GroupKind(val singular: String, val plural: String) {
    ROW("row", "rows"),
    COLUMN("column", "columns"),
    REGION("{region}", "{regions}"),
}

class Group(val kind: GroupKind, val cells: IntArray)

/**
 * One logical step.
 * @property place cell that must hold a piece.
 * @property cross cells that cannot hold a piece.
 * @property unmark cells wrongly marked ✕ by the player.
 * @property focus cells that explain the step (highlighted in the UI).
 */
data class Deduction(
    val technique: Technique,
    val message: String,
    val place: Int? = null,
    val cross: Set<Int> = emptySet(),
    val unmark: Set<Int> = emptySet(),
    val focus: Set<Int> = emptySet(),
) {
    val targets: Set<Int> get() = cross + unmark + listOfNotNull(place)
}

data class Rating(
    /** Hardest technique level needed, 1..4; [UNSOLVABLE] if logic alone gets stuck. */
    val level: Int,
    val steps: Int,
) {
    companion object { const val UNSOLVABLE = 5 }
}

/** Human-style solver used for hints and for rating difficulty. */
class Logic(private val p: Puzzle) {
    private val n = p.size
    private val rows = List(n) { r -> Group(GroupKind.ROW, IntArray(n) { c -> r * n + c }) }
    private val cols = List(n) { c -> Group(GroupKind.COLUMN, IntArray(n) { r -> r * n + c }) }
    private val areas = List(n) { reg -> Group(GroupKind.REGION, p.regions.indices.filter { p.regions[it] == reg }.toIntArray()) }
    private val groups = rows + cols + areas

    private fun groupOf(kind: GroupKind, cell: Int): Group = when (kind) {
        GroupKind.ROW -> rows[p.row(cell)]
        GroupKind.COLUMN -> cols[p.col(cell)]
        GroupKind.REGION -> areas[p.region(cell)]
    }

    private fun indexOf(kind: GroupKind, cell: Int): Int = when (kind) {
        GroupKind.ROW -> p.row(cell)
        GroupKind.COLUMN -> p.col(cell)
        GroupKind.REGION -> p.region(cell)
    }

    private fun groupsOf(kind: GroupKind) = when (kind) {
        GroupKind.ROW -> rows
        GroupKind.COLUMN -> cols
        GroupKind.REGION -> areas
    }

    /**
     * Next step from the player's board. [pieces] are always correct (the game rejects wrong ones);
     * [crossed] may contain mistakes, which are reported first.
     */
    fun next(pieces: Set<Int>, crossed: Set<Int>, allowReveal: Boolean = true): Deduction? {
        val wrong = crossed.filter { p.isSolutionCell(it) }.toSet()
        if (wrong.isNotEmpty()) {
            val cell = wrong.first()
            return Deduction(
                Technique.WRONG_MARK,
                "This ✕ is covering a spot that needs a {piece}. Remove it.",
                unmark = setOf(cell),
                focus = setOf(cell),
            )
        }
        if (pieces.size == n) return null

        // Cells ruled out by pieces already on the board.
        val blocked = (0 until n * n).filter { c ->
            c !in pieces && c !in crossed && pieces.any { p.conflicts(it, c) }
        }.toSet()
        if (blocked.isNotEmpty()) {
            val why = pieces.filter { pc -> blocked.any { p.conflicts(pc, it) } }.toSet()
            return Deduction(
                Technique.CROSS_OUT,
                "No other {piece} can share a row, column or {region} with a {piece}, or touch it. Cross these out.",
                cross = blocked,
                focus = why,
            )
        }

        val cand = BooleanArray(n * n) { it !in pieces && it !in crossed }
        val open = groups.filter { g -> g.cells.none { it in pieces } }
        fun cands(g: Group) = g.cells.filter { cand[it] }

        lastSpot(open, ::cands)?.let { return it }
        confined(open, ::cands)?.let { return it }
        lookahead(open, cand, ::cands)?.let { return it }
        groupCount(open, ::cands)?.let { return it }

        if (!allowReveal) return null
        val g = open.minBy { cands(it).size }
        val cell = g.cells.first { p.isSolutionCell(it) }
        return Deduction(
            Technique.REVEAL,
            "There's no simple step here, so here's a free {piece}.",
            place = cell,
            focus = setOf(cell),
        )
    }

    private fun lastSpot(open: List<Group>, cands: (Group) -> List<Int>): Deduction? {
        for (g in open) {
            val c = cands(g)
            if (c.size == 1) {
                return Deduction(
                    Technique.LAST_SPOT,
                    "This ${g.kind.singular} has only one free spot left, so the {piece} must go there.",
                    place = c[0],
                    focus = g.cells.toSet(),
                )
            }
        }
        return null
    }

    /** All candidates of group A lie inside a single group B: the rest of B is ruled out. */
    private fun confined(open: List<Group>, cands: (Group) -> List<Int>): Deduction? {
        val pairs = listOf(
            GroupKind.REGION to GroupKind.ROW, GroupKind.REGION to GroupKind.COLUMN,
            GroupKind.ROW to GroupKind.REGION, GroupKind.COLUMN to GroupKind.REGION,
        )
        for ((a, b) in pairs) {
            for (g in open.filter { it.kind == a }) {
                val c = cands(g)
                if (c.isEmpty()) continue
                val bIndex = indexOf(b, c[0])
                if (c.any { indexOf(b, it) != bIndex }) continue
                val inside = c.toSet()
                val elim = cands(groupOf(b, c[0])).filter { it !in inside }.toSet()
                if (elim.isNotEmpty()) {
                    return Deduction(
                        Technique.CONFINED,
                        "Every free spot in this ${a.singular} is in the same ${b.singular}, " +
                            "so the rest of that ${b.singular} can be crossed out.",
                        cross = elim,
                        focus = g.cells.toSet(),
                    )
                }
            }
        }
        return null
    }

    /** A piece on a cell would leave some other group with no room: that cell is ruled out. */
    private fun lookahead(open: List<Group>, cand: BooleanArray, cands: (Group) -> List<Int>): Deduction? {
        for (c in cand.indices) {
            if (!cand[c]) continue
            for (g in open) {
                if (c in g.cells) continue
                val gc = cands(g)
                if (gc.isNotEmpty() && gc.all { p.conflicts(c, it) }) {
                    return Deduction(
                        Technique.LOOKAHEAD,
                        "A {piece} here would leave no free spot in the highlighted ${g.kind.singular}.",
                        cross = setOf(c),
                        focus = g.cells.toSet(),
                    )
                }
            }
        }
        return null
    }

    /** k groups of kind A whose candidates fit inside k groups of kind B: the rest of those B groups is ruled out. */
    private fun groupCount(open: List<Group>, cands: (Group) -> List<Int>): Deduction? {
        val pairs = listOf(
            GroupKind.REGION to GroupKind.ROW, GroupKind.REGION to GroupKind.COLUMN,
            GroupKind.ROW to GroupKind.REGION, GroupKind.COLUMN to GroupKind.REGION,
            GroupKind.ROW to GroupKind.COLUMN, GroupKind.COLUMN to GroupKind.ROW,
        )
        for ((a, b) in pairs) {
            val as_ = open.filter { it.kind == a }
            val m = as_.size
            if (m < 3) continue
            val masks = as_.map { g -> cands(g).fold(0) { acc, cell -> acc or (1 shl indexOf(b, cell)) } }
            // Smallest subsets first: those are the easiest to see.
            for (k in 2 until m) {
                for (subset in 1 until (1 shl m)) {
                    if (Integer.bitCount(subset) != k) continue
                    var touched = 0
                    for (i in 0 until m) if (subset and (1 shl i) != 0) touched = touched or masks[i]
                    if (Integer.bitCount(touched) != k) continue
                    val inside = (0 until m).filter { subset and (1 shl it) != 0 }.flatMap { cands(as_[it]) }.toSet()
                    val elim = groupsOf(b).withIndex()
                        .filter { (i, _) -> touched and (1 shl i) != 0 }
                        .flatMap { (_, g) -> cands(g) }
                        .filter { it !in inside }
                        .toSet()
                    if (elim.isNotEmpty()) {
                        val focus = (0 until m).filter { subset and (1 shl it) != 0 }.flatMap { as_[it].cells.toList() }.toSet()
                        return Deduction(
                            Technique.GROUP_COUNT,
                            "These $k ${a.plural} only have room inside $k ${b.plural}, " +
                                "so every other spot in those ${b.plural} can be crossed out.",
                            cross = elim,
                            focus = focus,
                        )
                    }
                }
            }
        }
        return null
    }

    /** Solve from an empty board using logic only, recording the hardest technique needed. */
    fun rate(): Rating {
        val pieces = HashSet<Int>()
        val crossed = HashSet<Int>()
        var level = 1
        var steps = 0
        while (pieces.size < n) {
            val d = next(pieces, crossed, allowReveal = false) ?: return Rating(Rating.UNSOLVABLE, steps)
            check(d.cross.none { p.isSolutionCell(it) }) { "unsound ${d.technique}" }
            d.place?.let { check(p.isSolutionCell(it)) { "unsound ${d.technique}" }; pieces.add(it) }
            crossed.addAll(d.cross)
            level = maxOf(level, d.technique.level)
            steps++
        }
        return Rating(level, steps)
    }
}
