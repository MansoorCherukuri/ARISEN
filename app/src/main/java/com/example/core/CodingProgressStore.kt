package com.example.core

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

object CodingLevels {
    const val ZERO = "No Prior Coding (From Zero)"
    const val BEGINNER = "Beginner"
    const val INTERMEDIATE = "Intermediate"
    const val ADVANCED = "Advanced"

    val all = listOf(ZERO, BEGINNER, INTERMEDIATE, ADVANCED)

    fun stageDescription(level: String): String = when (level) {
        ZERO -> "Starts from absolute zero: what code is, variables, print, basic decisions & your very first bug fix."
        BEGINNER -> "Covers loops, lists/arrays, functions, reading error tracebacks & fixing beginner logic bugs."
        INTERMEDIATE -> "Covers OOP, recursion, hash maps, trees/graphs, edge-case debugging & Big-O efficiency."
        ADVANCED -> "Covers dynamic programming, graph algorithms, concurrency, memory profiling & production debugging."
        else -> stageDescription(ZERO)
    }
}

data class CodingLessonItem(
    val id: String,
    val stage: String,
    val stepNumber: Int,
    val title: String,
    val summary: String,
    val focusPrompt: String,
)

data class CodingProgressState(
    val level: String = CodingLevels.ZERO,
    val completedLessonIds: Set<String> = emptySet(),
    val assessedOnce: Boolean = false,
)

object CodingCurriculumCatalog {
    val lessons: List<CodingLessonItem> = listOf(
        // Stage 0: No Prior Coding (From Zero)
        CodingLessonItem(
            id = "z1_what_is_code",
            stage = CodingLevels.ZERO,
            stepNumber = 1,
            title = "1. What Is Coding & First Output",
            summary = "Understand what a program is and print your very first message on screen.",
            focusPrompt = "Teach Lesson 1 from absolute zero: what a program is, how instructions run top-to-bottom, and how printing works.",
        ),
        CodingLessonItem(
            id = "z2_variables",
            stage = CodingLevels.ZERO,
            stepNumber = 2,
            title = "2. Variables: Labeled Memory Boxes",
            summary = "Store names, whole numbers, decimals, and true/false values in variables.",
            focusPrompt = "Teach Lesson 2 from zero: explain variables as labeled boxes, data types (text, integers, booleans), and naming rules.",
        ),
        CodingLessonItem(
            id = "z3_first_debug",
            stage = CodingLevels.ZERO,
            stepNumber = 3,
            title = "3. Your First Bug Fix (Syntax Errors)",
            summary = "Learn why error messages happen and fix missing quotes, brackets, or typos calmly.",
            focusPrompt = "Teach Debugging from zero: explain syntax errors vs logic errors and walk through fixing a broken 3-line beginner program.",
        ),
        CodingLessonItem(
            id = "z4_if_else",
            stage = CodingLevels.ZERO,
            stepNumber = 4,
            title = "4. Making Decisions (If / Else)",
            summary = "Make your program choose different paths based on conditions.",
            focusPrompt = "Teach Lesson 4 from zero: comparisons (==, >, <) and if/else branching with real-life examples and a small practice task.",
        ),
        // Stage 1: Beginner
        CodingLessonItem(
            id = "b1_loops",
            stage = CodingLevels.BEGINNER,
            stepNumber = 5,
            title = "5. Loops (For & While) + Infinite Bugs",
            summary = "Repeat actions cleanly and debug loops that never stop or miss the last item.",
            focusPrompt = "Teach Beginner Loops (for and while), dry-run iteration tables, and how to catch off-by-one and infinite loop bugs.",
        ),
        CodingLessonItem(
            id = "b2_arrays_strings",
            stage = CodingLevels.BEGINNER,
            stepNumber = 6,
            title = "6. Lists, Arrays & Strings (0-Indexing)",
            summary = "Store collections, slice strings, and debug IndexOutOfBounds errors.",
            focusPrompt = "Teach Beginner Arrays/Lists and Strings, zero-based indexing, iteration, and debugging index-out-of-range crashes.",
        ),
        CodingLessonItem(
            id = "b3_functions",
            stage = CodingLevels.BEGINNER,
            stepNumber = 7,
            title = "7. Functions, Inputs & Return Values",
            summary = "Break code into reusable blocks and fix missing-return / scope mistakes.",
            focusPrompt = "Teach Beginner Functions: parameters vs arguments, return values vs print, and debugging variable scope bugs.",
        ),
        CodingLessonItem(
            id = "b4_tracebacks",
            stage = CodingLevels.BEGINNER,
            stepNumber = 8,
            title = "8. Reading Tracebacks & Dry-Run Tables",
            summary = "Track variable values step by step on paper to find silent wrong answers.",
            focusPrompt = "Teach Beginner Debugging Workflow: reading stack trace line numbers, print-debugging, and building a dry-run variable trace table.",
        ),
        // Stage 2: Intermediate
        CodingLessonItem(
            id = "i1_recursion",
            stage = CodingLevels.INTERMEDIATE,
            stepNumber = 9,
            title = "9. Recursion & Call Stack Debugging",
            summary = "Design base cases and recursive steps while avoiding StackOverflow errors.",
            focusPrompt = "Teach Intermediate Recursion: call stack frames, base case design, and debugging infinite recursion.",
        ),
        CodingLessonItem(
            id = "i2_oop",
            stage = CodingLevels.INTERMEDIATE,
            stepNumber = 10,
            title = "10. OOP: Classes, Objects & Null Bugs",
            summary = "Model real entities with classes, constructors, inheritance, and safe state.",
            focusPrompt = "Teach Intermediate OOP (classes, objects, encapsulation) and debugging null-reference / mutated-state bugs.",
        ),
        CodingLessonItem(
            id = "i3_hash_two_ptr",
            stage = CodingLevels.INTERMEDIATE,
            stepNumber = 11,
            title = "11. HashMaps, Sets & Two-Pointer DSA",
            summary = "Speed up O(n^2) loops to O(n) and test empty/duplicate edge cases.",
            focusPrompt = "Teach Intermediate HashMaps, Sets, and Two-Pointer techniques with Big-O comparison and boundary-case debugging.",
        ),
        CodingLessonItem(
            id = "i4_sorting_search",
            stage = CodingLevels.INTERMEDIATE,
            stepNumber = 12,
            title = "12. Binary Search & Sorting Debugging",
            summary = "Write bug-free binary search bounds and avoid integer overflow in mid.",
            focusPrompt = "Teach Intermediate Binary Search and Sorting, invariant checks, and debugging subtle infinite loops in mid updates.",
        ),
        // Stage 3: Advanced
        CodingLessonItem(
            id = "a1_trees_graphs",
            stage = CodingLevels.ADVANCED,
            stepNumber = 13,
            title = "13. Trees, Graphs, BFS & Shortest Paths",
            summary = "Traverse hierarchies and cyclic graphs safely with visited sets and queues.",
            focusPrompt = "Teach Advanced Trees and Graphs (BFS, DFS, Dijkstra), cycle detection, and debugging missing visited checks.",
        ),
        CodingLessonItem(
            id = "a2_dp",
            stage = CodingLevels.ADVANCED,
            stepNumber = 14,
            title = "14. Dynamic Programming & Memoization",
            summary = "Transform exponential recursion into polynomial DP tables cleanly.",
            focusPrompt = "Teach Advanced Dynamic Programming: state definition, recurrence relation, memoization vs tabulation, and base-case debugging.",
        ),
        CodingLessonItem(
            id = "a3_concurrency",
            stage = CodingLevels.ADVANCED,
            stepNumber = 15,
            title = "15. Concurrency, Race Conditions & Deadlocks",
            summary = "Reason about async execution, shared state hazards, and synchronization.",
            focusPrompt = "Teach Advanced Concurrency & Async debugging: race conditions, deadlocks, immutability, and safe state coordination.",
        ),
        CodingLessonItem(
            id = "a4_system_perf",
            stage = CodingLevels.ADVANCED,
            stepNumber = 16,
            title = "16. Profiling, Memory & Production Debug",
            summary = "Eliminate memory leaks, bottlenecks, and hidden production failure modes.",
            focusPrompt = "Teach Advanced Systems & Production Debugging: algorithmic bottlenecks, memory/GC leaks, defensive assertions, and unit tests.",
        ),
    )

    fun evaluatePlacementLevel(
        basicsAnswer: Int,
        loopsDebugAnswer: Int,
        dsaAnswer: Int,
    ): String {
        // Each question scored 0..3:
        // basicsAnswer: 0 = never coded, 1 = heard of print/vars, 2 = write basic vars/if-else, 3 = fluent
        // loopsDebugAnswer: 0 = don't know errors/loops, 1 = learning loops, 2 = debug tracebacks/functions, 3 = confident
        // dsaAnswer: 0 = no DSA, 1 = basic lists, 2 = recursion/OOP/maps, 3 = trees/DP/concurrency
        val total = basicsAnswer.coerceIn(0, 3) + loopsDebugAnswer.coerceIn(0, 3) + dsaAnswer.coerceIn(0, 3)
        return when {
            basicsAnswer == 0 || total <= 1 -> CodingLevels.ZERO
            total <= 4 -> CodingLevels.BEGINNER
            total <= 7 -> CodingLevels.INTERMEDIATE
            else -> CodingLevels.ADVANCED
        }
    }
}

object CodingProgressStore {
    private const val PREFS_NAME = "arisen_coding_progress_prefs"
    private val memoryCache = ConcurrentHashMap<String, CodingProgressState>()

    private fun prefs(context: Context?): SharedPreferences? =
        context?.applicationContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun peek(userId: String): CodingProgressState =
        memoryCache[userId.ifBlank { "default" }] ?: CodingProgressState()

    suspend fun load(context: Context?, userId: String): CodingProgressState = withContext(Dispatchers.IO) {
        val uid = userId.ifBlank { "default" }
        memoryCache[uid]?.let { return@withContext it }
        val p = prefs(context) ?: return@withContext CodingProgressState()
        val level = p.getString("coding_${uid}_level", CodingLevels.ZERO)
            ?.takeIf { it in CodingLevels.all }
            ?: CodingLevels.ZERO
        val completed = p.getStringSet("coding_${uid}_lessons", emptySet()).orEmpty().toSet()
        val assessed = p.getBoolean("coding_${uid}_assessed", false)
        val state = CodingProgressState(
            level = level,
            completedLessonIds = completed,
            assessedOnce = assessed,
        )
        memoryCache[uid] = state
        state
    }

    fun setLevel(context: Context?, userId: String, level: String, assessed: Boolean = false): CodingProgressState {
        val uid = userId.ifBlank { "default" }
        val canonical = if (level in CodingLevels.all) level else CodingLevels.ZERO
        val updated = peek(uid).copy(
            level = canonical,
            assessedOnce = peek(uid).assessedOnce || assessed,
        )
        memoryCache[uid] = updated
        prefs(context)?.edit()
            ?.putString("coding_${uid}_level", updated.level)
            ?.putBoolean("coding_${uid}_assessed", updated.assessedOnce)
            ?.apply()
        return updated
    }

    fun markLessonCompleted(context: Context?, userId: String, lessonId: String): CodingProgressState {
        val uid = userId.ifBlank { "default" }
        val current = peek(uid)
        val updated = current.copy(completedLessonIds = current.completedLessonIds + lessonId)
        memoryCache[uid] = updated
        prefs(context)?.edit()
            ?.putStringSet("coding_${uid}_lessons", updated.completedLessonIds)
            ?.apply()
        return updated
    }
}
