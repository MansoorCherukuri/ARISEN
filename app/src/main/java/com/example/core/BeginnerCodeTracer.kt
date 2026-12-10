package com.example.core

import kotlin.math.abs

data class TraceStep(
    val stepNumber: Int,
    val lineNumber: Int,
    val sourceLine: String,
    val explanation: String,
    val variablesBefore: Map<String, String>,
    val variablesAfter: Map<String, String>,
    val changedKeys: Set<String>,
    val emittedOutputLine: String? = null,
    val isError: Boolean = false,
)

data class CodeErrorDetail(
    val lineNumber: Int,
    val errorTitle: String,
    val plainExplanation: String,
    val howToFix: String,
    val exampleFix: String,
)

data class CodeTraceResult(
    val steps: List<TraceStep>,
    val finalOutputLines: List<String>,
    val finalVariables: Map<String, String>,
    val error: CodeErrorDetail? = null,
    val whyOutputSummary: String,
    val nextExercisePrompt: String,
    val isInteractiveSimulated: Boolean = true,
)

enum class PredictionMatchKind {
    EMPTY,
    EXACT_MATCH,
    CLOSE_MATCH,
    NEEDS_REVIEW,
}

data class PredictionFeedback(
    val kind: PredictionMatchKind,
    val title: String,
    val explanation: String,
)

data class CodingPracticeExercise(
    val id: String,
    val title: String,
    val level: String,
    val instruction: String,
    val starterCode: String,
    val expectedOutputHint: String,
)

object BeginnerCodeTracer {

    private sealed class RuntimeVal {
        data class Num(val value: Double, val isInt: Boolean) : RuntimeVal() {
            override fun toString(): String = if (isInt) value.toLong().toString() else value.toString()
        }
        data class Str(val value: String) : RuntimeVal() {
            override fun toString(): String = "\"$value\""
            fun raw(): String = value
        }
        data class Bool(val value: Boolean) : RuntimeVal() {
            override fun toString(): String = if (value) "true" else "false"
        }
        data class Arr(val items: List<RuntimeVal>) : RuntimeVal() {
            override fun toString(): String = "[${items.joinToString(", ")}]"
        }
    }

    fun beginnerExercisesFor(language: String, level: String): List<CodingPracticeExercise> {
        val isPy = language.equals("Python", ignoreCase = true) ||
            language !in setOf("JavaScript", "TypeScript", "Kotlin", "Java", "C", "C++")
        return when {
            isPy && level == CodingLevels.ZERO -> listOf(
                CodingPracticeExercise(
                    id = "ex_zero_1",
                    title = "Store & Print Your Score",
                    level = level,
                    instruction = "Create a variable named score with 10, add 5 to it, and print the final score.",
                    starterCode = "score = 10\nscore = score + 5\nprint(\"Final score:\", score)",
                    expectedOutputHint = "Final score: 15",
                ),
                CodingPracticeExercise(
                    id = "ex_zero_2",
                    title = "Fix the Missing Quotes Bug",
                    level = level,
                    instruction = "Spot why the text below is missing quotes and predict the output after fixing it.",
                    starterCode = "subject = \"Science\"\nmarks = 95\nprint(\"Subject:\", subject)\nprint(\"Marks:\", marks)",
                    expectedOutputHint = "Subject: Science\nMarks: 95",
                ),
            )
            isPy -> listOf(
                CodingPracticeExercise(
                    id = "ex_beg_1",
                    title = "Count Up With a Loop",
                    level = CodingLevels.BEGINNER,
                    instruction = "Predict what happens to total after each round of the loop, then step line by line.",
                    starterCode = "total = 0\nfor i in range(1, 4):\n    total += i\n    print(\"Round\", i, \"total =\", total)\nprint(\"Done:\", total)",
                    expectedOutputHint = "Round 1 total = 1\nRound 2 total = 3\nRound 3 total = 6\nDone: 6",
                ),
                CodingPracticeExercise(
                    id = "ex_beg_2",
                    title = "Decision Branching (If / Else)",
                    level = CodingLevels.BEGINNER,
                    instruction = "Trace which branch runs when temperature is 32.",
                    starterCode = "temp = 32\nif temp >= 30:\n    status = \"Warm Day\"\nelse:\n    status = \"Cool Day\"\nprint(status)",
                    expectedOutputHint = "Warm Day",
                ),
            )
            language.equals("Kotlin", ignoreCase = true) -> listOf(
                CodingPracticeExercise(
                    id = "ex_kt_1",
                    title = "Kotlin Variable Update",
                    level = level,
                    instruction = "Predict the updated points value and watch variables change line by line.",
                    starterCode = "fun main() {\n    var points = 10\n    points += 5\n    println(\"Points: \$points\")\n}",
                    expectedOutputHint = "Points: 15",
                ),
            )
            language.equals("JavaScript", ignoreCase = true) || language.equals("TypeScript", ignoreCase = true) -> listOf(
                CodingPracticeExercise(
                    id = "ex_js_1",
                    title = "JavaScript Step Trace",
                    level = level,
                    instruction = "Trace how count changes inside a tiny JavaScript snippet.",
                    starterCode = "let count = 2;\ncount = count * 3;\nconsole.log(\"Count is\", count);",
                    expectedOutputHint = "Count is 6",
                ),
            )
            else -> listOf(
                CodingPracticeExercise(
                    id = "ex_gen_1",
                    title = "Trace Variables & Output",
                    level = level,
                    instruction = "Predict what this short snippet prints before pressing Run & Trace.",
                    starterCode = "// Practice ($language)\nvalue = 10\nvalue = value + 5\nprint(value)",
                    expectedOutputHint = "15",
                ),
            )
        }
    }

    fun comparePrediction(predicted: String, actualOutputLines: List<String>): PredictionFeedback {
        val predNorm = predicted.trim().replace("\r\n", "\n")
        if (predNorm.isBlank()) {
            return PredictionFeedback(
                kind = PredictionMatchKind.EMPTY,
                title = "No prediction typed yet",
                explanation = "Try guessing what the program will print before running—even a rough guess helps your brain remember the logic!",
            )
        }
        val actualNorm = actualOutputLines.joinToString("\n").trim()
        if (actualNorm.isBlank()) {
            return PredictionFeedback(
                kind = PredictionMatchKind.NEEDS_REVIEW,
                title = "Nothing was printed on screen",
                explanation = "This code didn't produce print output (either no print command ran or it hit an error first). Check the Errors or Step Trace below.",
            )
        }
        val predCompact = predNorm.lowercase().replace("\\s+".toRegex(), " ")
        val actualCompact = actualNorm.lowercase().replace("\\s+".toRegex(), " ")
        return when {
            predNorm == actualNorm -> PredictionFeedback(
                kind = PredictionMatchKind.EXACT_MATCH,
                title = "Spot-on prediction!",
                explanation = "Your guess matched the actual output word for word. You traced how the computer thinks!",
            )
            predCompact == actualCompact || actualCompact.contains(predCompact) -> PredictionFeedback(
                kind = PredictionMatchKind.CLOSE_MATCH,
                title = "Very close!",
                explanation = "You got the main answer right! Only spacing, uppercase/lowercase, or extra label text differed.",
            )
            else -> PredictionFeedback(
                kind = PredictionMatchKind.NEEDS_REVIEW,
                title = "Good try — let's see why it differed",
                explanation = "You expected:\n\"$predNorm\"\nActual output was:\n\"$actualNorm\"\nUse the Next Step button below to watch each line change the variables.",
            )
        }
    }

    fun trace(code: String, language: String = "Python"): CodeTraceResult {
        val normalized = code.replace("\r\n", "\n")
        val lines = normalized.lines()
        if (lines.all { it.isBlank() }) {
            return CodeTraceResult(
                steps = emptyList(),
                finalOutputLines = emptyList(),
                finalVariables = emptyMap(),
                error = CodeErrorDetail(
                    lineNumber = 1,
                    errorTitle = "Empty Code Editor",
                    plainExplanation = "There are no instructions written yet for the computer to run.",
                    howToFix = "Tap 'Sample' or type a simple line like print(\"Hello ARISEN!\").",
                    exampleFix = "print(\"Hello ARISEN!\")",
                ),
                whyOutputSummary = "Nothing ran because the editor was empty.",
                nextExercisePrompt = "Start with 1 line: store your name in a variable and print it.",
            )
        }

        // 1. Pre-flight syntax & common beginner bug scan
        detectSyntaxOrKnownBugs(lines, language)?.let { err ->
            val beforeStep = TraceStep(
                stepNumber = 1,
                lineNumber = err.lineNumber,
                sourceLine = lines.getOrNull(err.lineNumber - 1)?.trim().orEmpty(),
                explanation = "Stopped at line ${err.lineNumber}: ${err.plainExplanation}",
                variablesBefore = emptyMap(),
                variablesAfter = emptyMap(),
                changedKeys = emptySet(),
                emittedOutputLine = null,
                isError = true,
            )
            return CodeTraceResult(
                steps = listOf(beforeStep),
                finalOutputLines = emptyList(),
                finalVariables = emptyMap(),
                error = err,
                whyOutputSummary = "Execution paused before finishing because line ${err.lineNumber} has a ${err.errorTitle.lowercase()}. Fixing that single clue will let the program run cleanly.",
                nextExercisePrompt = "Read the fix tip for line ${err.lineNumber}, update the code, and tap Run & Trace again!",
            )
        }

        // 2. Step-by-step sandbox execution
        val env = linkedMapOf<String, RuntimeVal>()
        val steps = mutableListOf<TraceStep>()
        val output = mutableListOf<String>()
        var runtimeError: CodeErrorDetail? = null

        val isPythonStyle = !lines.any { it.trim().endsWith("{") || it.trim().startsWith("}") } &&
            language in setOf("Python", "Ruby", "R")

        val state = ExecContext(
            lines = lines,
            language = language,
            isPythonStyle = isPythonStyle,
            env = env,
            steps = steps,
            output = output,
        )
        runBlock(state, startIdx = 0, endIdxExclusive = lines.size, minIndent = -1)
        runtimeError = state.error

        val whySummary = when {
            runtimeError != null ->
                "The program ran ${steps.size} step(s) before stopping at line ${runtimeError.lineNumber} (${runtimeError.errorTitle})."
            output.isNotEmpty() -> buildString {
                append("Execution ran top-to-bottom across ${steps.size} traced step(s). ")
                if (env.isNotEmpty()) {
                    append("Variables tracked: ${env.entries.joinToString(", ") { "${it.key} = ${it.value}" }}. ")
                }
                append("Each output statement printed to the terminal box as it ran.")
            }
            steps.isNotEmpty() ->
                "All ${steps.size} line(s) executed cleanly without errors. Add a print/println statement if you want to display variable values on screen."
            else ->
                "Your code structure was scanned. Tap 'Teach / Run' for a deep AI walkthrough in $language."
        }

        val nextPrompt = if (runtimeError != null) {
            "Fix line ${runtimeError.lineNumber}: ${runtimeError.howToFix}"
        } else {
            "Try changing one number or text string in the code, predict the new output, and run again!"
        }

        return CodeTraceResult(
            steps = steps,
            finalOutputLines = output,
            finalVariables = env.mapValues { it.value.toString() },
            error = runtimeError,
            whyOutputSummary = whySummary,
            nextExercisePrompt = nextPrompt,
        )
    }

    private class ExecContext(
        val lines: List<String>,
        val language: String,
        val isPythonStyle: Boolean,
        val env: LinkedHashMap<String, RuntimeVal>,
        val steps: MutableList<TraceStep>,
        val output: MutableList<String>,
        var error: CodeErrorDetail? = null,
        var loopGuardCount: Int = 0,
    )

    private fun runBlock(
        ctx: ExecContext,
        startIdx: Int,
        endIdxExclusive: Int,
        minIndent: Int,
    ): Int {
        var i = startIdx
        var skipElseChain = false

        while (i < endIdxExclusive && ctx.error == null) {
            val raw = ctx.lines[i]
            val indent = raw.takeWhile { it == ' ' || it == '\t' }.length
            val trimmed = raw.trim()

            if (trimmed.isEmpty() || isCommentOrBoilerplate(trimmed)) {
                i++
                continue
            }

            if (ctx.isPythonStyle && minIndent >= 0 && indent <= minIndent) {
                return i
            }
            if (!ctx.isPythonStyle && trimmed == "}") {
                return i + 1
            }

            val lineNum = i + 1
            val cleaned = cleanStatement(trimmed)

            // Function definitions without top-level calls: explain structure & skip body unless top-level
            if (isFunctionDefHeader(cleaned)) {
                val blockEnd = findBlockEnd(ctx.lines, i, ctx.isPythonStyle)
                recordStep(
                    ctx,
                    lineNum,
                    trimmed,
                    "Defines a reusable function (${extractFunctionName(cleaned)}). The computer saves this recipe to run when called.",
                )
                i = blockEnd
                skipElseChain = false
                continue
            }

            // IF / ELIF / ELSE
            if (cleaned.startsWith("if ") || cleaned.startsWith("if(")) {
                val condStr = extractCondition(cleaned, "if")
                val condRes = evalCondition(condStr, ctx.env)
                if (condRes == null) {
                    ctx.error = CodeErrorDetail(
                        lineNumber = lineNum,
                        errorTitle = "Could Not Evaluate Condition",
                        plainExplanation = "Check the condition '$condStr' on line $lineNum to make sure variables are defined before comparing.",
                        howToFix = "Define variables above the 'if' line and use '==' for equality.",
                        exampleFix = "if score >= 50:",
                    )
                    return endIdxExclusive
                }
                val blockEnd = findBlockEnd(ctx.lines, i, ctx.isPythonStyle)
                recordStep(
                    ctx,
                    lineNum,
                    trimmed,
                    "Checks condition ($condStr) -> result is ${if (condRes) "TRUE (enters this block)" else "FALSE (skips this block)"}.",
                )
                if (condRes) {
                    runBlock(ctx, i + 1, blockEnd, indent)
                    skipElseChain = true
                } else {
                    skipElseChain = false
                }
                i = blockEnd
                continue
            }

            if (cleaned.startsWith("elif ") || cleaned.startsWith("else if")) {
                val condStr = extractCondition(cleaned, if (cleaned.startsWith("elif")) "elif" else "else if")
                val blockEnd = findBlockEnd(ctx.lines, i, ctx.isPythonStyle)
                if (skipElseChain) {
                    recordStep(ctx, lineNum, trimmed, "Skipped '$cleaned' because an earlier 'if' branch already matched.")
                } else {
                    val condRes = evalCondition(condStr, ctx.env) ?: false
                    recordStep(
                        ctx,
                        lineNum,
                        trimmed,
                        "Checks backup condition ($condStr) -> ${if (condRes) "TRUE (enters block)" else "FALSE (skips)"}.",
                    )
                    if (condRes) {
                        runBlock(ctx, i + 1, blockEnd, indent)
                        skipElseChain = true
                    }
                }
                i = blockEnd
                continue
            }

            if (cleaned == "else:" || cleaned == "else" || cleaned == "else {") {
                val blockEnd = findBlockEnd(ctx.lines, i, ctx.isPythonStyle)
                if (skipElseChain) {
                    recordStep(ctx, lineNum, trimmed, "Skipped 'else' because an earlier branch already ran.")
                } else {
                    recordStep(ctx, lineNum, trimmed, "Enters 'else' fallback branch because earlier conditions were false.")
                    runBlock(ctx, i + 1, blockEnd, indent)
                }
                skipElseChain = false
                i = blockEnd
                continue
            }
            skipElseChain = false

            // FOR loop
            if (cleaned.startsWith("for ") || cleaned.startsWith("for(")) {
                val blockEnd = findBlockEnd(ctx.lines, i, ctx.isPythonStyle)
                val ran = executeForLoop(ctx, i, blockEnd, indent, trimmed, cleaned)
                if (!ran) {
                    recordStep(ctx, lineNum, trimmed, "Loop header prepared. Tap 'Teach / Run' for full AI walkthrough of complex iterators.")
                }
                i = blockEnd
                continue
            }

            // WHILE loop
            if (cleaned.startsWith("while ") || cleaned.startsWith("while(")) {
                val condStr = extractCondition(cleaned, "while")
                val blockEnd = findBlockEnd(ctx.lines, i, ctx.isPythonStyle)
                var iter = 0
                while (iter < 40 && ctx.error == null) {
                    val ok = evalCondition(condStr, ctx.env)
                    if (ok == null) {
                        ctx.error = CodeErrorDetail(
                            lineNumber = lineNum,
                            errorTitle = "Loop Condition Error",
                            plainExplanation = "Cannot evaluate '$condStr' on line $lineNum.",
                            howToFix = "Make sure every variable inside '$condStr' is initialized above the while loop.",
                            exampleFix = "count = 0\nwhile count < 3:",
                        )
                        break
                    }
                    recordStep(
                        ctx,
                        lineNum,
                        trimmed,
                        "While check ($condStr) -> ${if (ok) "TRUE (iteration ${iter + 1})" else "FALSE (loop stops)"}.",
                    )
                    if (!ok) break
                    iter++
                    ctx.loopGuardCount++
                    if (ctx.loopGuardCount > 60) {
                        ctx.error = CodeErrorDetail(
                            lineNumber = lineNum,
                            errorTitle = "Possible Infinite Loop Detected",
                            plainExplanation = "The loop repeated more than 60 steps without stopping! Usually this happens when the loop variable is never updated.",
                            howToFix = "Make sure a variable inside the loop changes toward the stop condition (for example: count += 1).",
                            exampleFix = "while count < 5:\n    count += 1",
                        )
                        break
                    }
                    runBlock(ctx, i + 1, blockEnd, indent)
                }
                i = blockEnd
                continue
            }

            // PRINT / OUTPUT statements
            val printArgs = extractPrintArgs(cleaned)
            if (printArgs != null) {
                val before = snapshot(ctx.env)
                val rendered = evaluatePrintArgs(printArgs, ctx.env)
                if (rendered.errorDetail != null) {
                    ctx.error = rendered.errorDetail.copy(lineNumber = lineNum)
                    return endIdxExclusive
                }
                ctx.output.add(rendered.text)
                recordStep(
                    ctx = ctx,
                    lineNumber = lineNum,
                    sourceLine = trimmed,
                    explanation = "Displays \"${rendered.text}\" in the output terminal.",
                    beforeOverride = before,
                    emittedOutput = rendered.text,
                )
                i++
                continue
            }

            // COMPOUND INCREMENT / ASSIGNMENT (x += 1, i++, etc.)
            if (handleIncrementOrCompound(ctx, lineNum, trimmed, cleaned)) {
                i++
                continue
            }

            // STANDARD ASSIGNMENT (val x = ..., int x = ..., x = ...)
            if (handleAssignment(ctx, lineNum, trimmed, cleaned)) {
                i++
                continue
            }

            // Return statement inside main
            if (cleaned.startsWith("return")) {
                recordStep(ctx, lineNum, trimmed, "Ends the current function cleanly ($cleaned).")
                i++
                continue
            }

            // Any other valid line (e.g. class/main wrapper)
            recordStep(ctx, lineNum, trimmed, "Executes statement: $cleaned")
            i++
        }
        return i
    }

    private fun executeForLoop(
        ctx: ExecContext,
        headerIdx: Int,
        blockEnd: Int,
        headerIndent: Int,
        rawTrimmed: String,
        cleaned: String,
    ): Boolean {
        val lineNum = headerIdx + 1
        // Match Python: for i in range(...)
        val pyRangeMatch = Regex("""^for\s+([A-Za-z_]\w*)\s+in\s+range\(([^)]+)\)\s*:?$""").find(cleaned)
        if (pyRangeMatch != null) {
            val varName = pyRangeMatch.groupValues[1]
            val args = splitTopLevelArgs(pyRangeMatch.groupValues[2]).mapNotNull {
                (evalExpr(it, ctx.env) as? RuntimeVal.Num)?.value?.toInt()
            }
            val (start, stop, step) = when (args.size) {
                1 -> Triple(0, args[0], 1)
                2 -> Triple(args[0], args[1], 1)
                3 -> Triple(args[0], args[1], if (args[2] == 0) 1 else args[2])
                else -> return false
            }
            var cur = start
            var count = 0
            while (((step > 0 && cur < stop) || (step < 0 && cur > stop)) && count < 30 && ctx.error == null) {
                val before = snapshot(ctx.env)
                ctx.env[varName] = RuntimeVal.Num(cur.toDouble(), true)
                recordStep(
                    ctx,
                    lineNum,
                    rawTrimmed,
                    "Loop sets '$varName' = $cur (round ${count + 1}).",
                    beforeOverride = before,
                )
                runBlock(ctx, headerIdx + 1, blockEnd, headerIndent)
                cur += step
                count++
            }
            return true
        }

        // Match Python/Kotlin for-each: for n in nums / for (n in nums)
        val forEachMatch = Regex("""^for\s*\(?\s*(?:(?:int|var|val|const|let)\s+)?([A-Za-z_]\w*)\s*(?:in|:)\s*([^):]+)\)?\s*:?\{?$""").find(cleaned)
        if (forEachMatch != null) {
            val varName = forEachMatch.groupValues[1]
            val iterableExpr = forEachMatch.groupValues[2].trim()
            val iterableVal = evalExpr(iterableExpr, ctx.env)
            if (iterableVal is RuntimeVal.Arr) {
                iterableVal.items.take(30).forEachIndexed { idx, item ->
                    if (ctx.error != null) return true
                    val before = snapshot(ctx.env)
                    ctx.env[varName] = item
                    recordStep(
                        ctx,
                        lineNum,
                        rawTrimmed,
                        "Loop picks item #${idx + 1} -> sets '$varName' = $item.",
                        beforeOverride = before,
                    )
                    runBlock(ctx, headerIdx + 1, blockEnd, headerIndent)
                }
                return true
            }
        }
        return false
    }

    private fun handleIncrementOrCompound(
        ctx: ExecContext,
        lineNum: Int,
        rawTrimmed: String,
        cleaned: String,
    ): Boolean {
        val incMatch = Regex("""^([A-Za-z_]\w*)\s*(\+\+|--)$""").find(cleaned)
        if (incMatch != null) {
            val name = incMatch.groupValues[1]
            val delta = if (incMatch.groupValues[2] == "++") 1.0 else -1.0
            val cur = ctx.env[name] as? RuntimeVal.Num ?: return false
            val before = snapshot(ctx.env)
            val next = RuntimeVal.Num(cur.value + delta, cur.isInt)
            ctx.env[name] = next
            recordStep(ctx, lineNum, rawTrimmed, "Updates '$name' from $cur to $next.", beforeOverride = before)
            return true
        }

        val compMatch = Regex("""^([A-Za-z_]\w*)\s*(\+=|-=|\*=|/=)\s*(.+)$""").find(cleaned) ?: return false
        val name = compMatch.groupValues[1]
        val op = compMatch.groupValues[2]
        val rhsExpr = compMatch.groupValues[3]
        val cur = ctx.env[name]
        if (cur == null) {
            ctx.error = CodeErrorDetail(
                lineNumber = lineNum,
                errorTitle = "Variable '$name' Used Before Creation",
                plainExplanation = "You tried to update '$name' with '$op', but '$name' has not been given a starting value yet.",
                howToFix = "Create '$name' above this line first, e.g. $name = 0.",
                exampleFix = "$name = 0\n$name $op 1",
            )
            return true
        }
        val rhs = evalExpr(rhsExpr, ctx.env) ?: return false
        val before = snapshot(ctx.env)
        if (cur is RuntimeVal.Num && rhs is RuntimeVal.Num) {
            if (op == "/=" && rhs.value == 0.0) {
                ctx.error = divisionByZeroError(lineNum)
                return true
            }
            val result = when (op) {
                "+=" -> cur.value + rhs.value
                "-=" -> cur.value - rhs.value
                "*=" -> cur.value * rhs.value
                else -> cur.value / rhs.value
            }
            val isInt = cur.isInt && rhs.isInt && op != "/="
            val next = RuntimeVal.Num(result, isInt)
            ctx.env[name] = next
            recordStep(ctx, lineNum, rawTrimmed, "Updates '$name': $cur $op $rhs -> now $next.", beforeOverride = before)
            return true
        } else if (op == "+=" && cur is RuntimeVal.Str) {
            val joined = RuntimeVal.Str(cur.value + displayString(rhs))
            ctx.env[name] = joined
            recordStep(ctx, lineNum, rawTrimmed, "Appends text to '$name' -> now $joined.", beforeOverride = before)
            return true
        }
        return false
    }

    private fun handleAssignment(
        ctx: ExecContext,
        lineNum: Int,
        rawTrimmed: String,
        cleaned: String,
    ): Boolean {
        val assignMatch = Regex(
            """^(?:(?:val|var|let|const|int|double|float|String|string|bool|boolean|vector<int>|int\[\])\s+)?([A-Za-z_]\w*)\s*=\s*(.+)$""",
        ).find(cleaned) ?: return false
        val varName = assignMatch.groupValues[1]
        val rhsExpr = assignMatch.groupValues[2].trim()

        // Guard unquoted multi-word text or obvious missing quotes on right-hand side
        if (rhsExpr.matches(Regex("""[A-Za-z_]\w*""")) &&
            rhsExpr !in setOf("true", "false", "True", "False", "None", "null") &&
            !ctx.env.containsKey(rhsExpr)
        ) {
            ctx.error = CodeErrorDetail(
                lineNumber = lineNum,
                errorTitle = "Undefined Name '$rhsExpr'",
                plainExplanation = "The computer looked for a variable called '$rhsExpr', but couldn't find it. If you meant literal text, it needs quotes!",
                howToFix = "Wrap '$rhsExpr' inside double quotes like \"$rhsExpr\", or create a variable named '$rhsExpr' earlier.",
                exampleFix = "$varName = \"$rhsExpr\"",
            )
            return true
        }

        val before = snapshot(ctx.env)
        val evaluated = evalExpr(rhsExpr, ctx.env)
        if (evaluated == null) {
            // Check division by zero inside expression
            if (rhsExpr.contains("/ 0") || rhsExpr.contains("/0")) {
                ctx.error = divisionByZeroError(lineNum)
                return true
            }
            ctx.error = CodeErrorDetail(
                lineNumber = lineNum,
                errorTitle = "Could Not Understand Expression",
                plainExplanation = "Line $lineNum tries to compute '$rhsExpr', which contains a typo or undefined variable.",
                howToFix = "Check spelling, make sure text has quotes, and define variables before using them.",
                exampleFix = "$varName = 10",
            )
            return true
        }
        val wasPresent = ctx.env.containsKey(varName)
        ctx.env[varName] = evaluated
        val actionWord = if (wasPresent) "Updates" else "Creates"
        recordStep(
            ctx,
            lineNum,
            rawTrimmed,
            "$actionWord variable '$varName' and stores $evaluated inside it.",
            beforeOverride = before,
        )
        return true
    }

    private fun recordStep(
        ctx: ExecContext,
        lineNumber: Int,
        sourceLine: String,
        explanation: String,
        beforeOverride: Map<String, String>? = null,
        emittedOutput: String? = null,
    ) {
        val before = beforeOverride ?: snapshot(ctx.env)
        val after = snapshot(ctx.env)
        val changed = after.keys.filter { after[it] != before[it] }.toSet()
        ctx.steps.add(
            TraceStep(
                stepNumber = ctx.steps.size + 1,
                lineNumber = lineNumber,
                sourceLine = sourceLine,
                explanation = explanation,
                variablesBefore = before,
                variablesAfter = after,
                changedKeys = changed,
                emittedOutputLine = emittedOutput,
            ),
        )
    }

    private fun snapshot(env: Map<String, RuntimeVal>): Map<String, String> =
        env.mapValues { it.value.toString() }

    private fun cleanStatement(trimmed: String): String {
        var s = trimmed
        if (s.endsWith(";") && !s.startsWith("for")) s = s.dropLast(1).trim()
        return s
    }

    private fun isCommentOrBoilerplate(trimmed: String): Boolean =
        trimmed.startsWith("#") ||
            trimmed.startsWith("//") ||
            trimmed.startsWith("/*") ||
            trimmed.startsWith("*") ||
            trimmed.startsWith("--") ||
            trimmed.startsWith("import ") ||
            trimmed.startsWith("from ") ||
            trimmed.startsWith("using ") ||
            trimmed.startsWith("public class ") ||
            trimmed.startsWith("public static void main") ||
            trimmed.startsWith("int main(") ||
            trimmed.startsWith("fun main(") ||
            trimmed == "{" ||
            trimmed == "}"

    private fun isFunctionDefHeader(cleaned: String): Boolean =
        Regex("""^(def|fun|function|fn)\s+\w+\s*\(""").containsMatchIn(cleaned) &&
            !cleaned.startsWith("fun main")

    private fun extractFunctionName(cleaned: String): String =
        Regex("""^(?:def|fun|function|fn)\s+(\w+)""").find(cleaned)?.groupValues?.get(1) ?: "function"

    private fun findBlockEnd(lines: List<String>, headerIdx: Int, isPythonStyle: Boolean): Int {
        val headerIndent = lines[headerIdx].takeWhile { it == ' ' || it == '\t' }.length
        if (!isPythonStyle && lines[headerIdx].contains("{")) {
            var depth = lines[headerIdx].count { it == '{' } - lines[headerIdx].count { it == '}' }
            var idx = headerIdx + 1
            while (idx < lines.size && depth > 0) {
                depth += lines[idx].count { it == '{' } - lines[idx].count { it == '}' }
                idx++
            }
            return idx
        }
        var idx = headerIdx + 1
        while (idx < lines.size) {
            val raw = lines[idx]
            val trimmed = raw.trim()
            if (trimmed.isNotEmpty() && !isCommentOrBoilerplate(trimmed)) {
                val ind = raw.takeWhile { it == ' ' || it == '\t' }.length
                if (ind <= headerIndent) return idx
            }
            idx++
        }
        return lines.size
    }

    private fun extractCondition(cleaned: String, keyword: String): String {
        var rest = cleaned.removePrefix(keyword).trim()
        if (rest.endsWith("{")) rest = rest.dropLast(1).trim()
        if (rest.endsWith(":")) rest = rest.dropLast(1).trim()
        if (rest.startsWith("(") && rest.endsWith(")")) rest = rest.drop(1).dropLast(1).trim()
        return rest
    }

    private data class PrintEval(val text: String, val errorDetail: CodeErrorDetail? = null)

    private fun extractPrintArgs(cleaned: String): String? {
        val prefixes = listOf(
            "System.out.println(",
            "System.out.print(",
            "console.log(",
            "println(",
            "print(",
            "printf(",
        )
        for (p in prefixes) {
            if (cleaned.startsWith(p) && cleaned.endsWith(")")) {
                return cleaned.removePrefix(p).dropLast(1).trim()
            }
        }
        if (cleaned.startsWith("cout <<")) {
            return cleaned.removePrefix("cout <<")
                .replace("<< endl", "")
                .replace("<<", ",")
                .trim()
        }
        return null
    }

    private fun evaluatePrintArgs(argText: String, env: Map<String, RuntimeVal>): PrintEval {
        if (argText.isBlank()) return PrintEval("")
        val args = splitTopLevelArgs(argText)
        if (args.isEmpty()) return PrintEval("")

        // Support basic C printf("Apples = %d\n", apples)
        val firstTrim = args.first().trim()
        if ((firstTrim.startsWith("\"") && firstTrim.endsWith("\"")) &&
            (firstTrim.contains("%d") || firstTrim.contains("%s") || firstTrim.contains("%f")) &&
            args.size > 1
        ) {
            var template = firstTrim.drop(1).dropLast(1).replace("\\n", "")
            args.drop(1).forEach { arg ->
                val v = evalExpr(arg, env) ?: return PrintEval("", CodeErrorDetail(1, "Undefined Variable '$arg'", "Variable '$arg' hasn't been created yet.", "Define $arg above this line.", "$arg = 10"))
                template = template.replaceFirst(Regex("%[dfs]"), displayString(v))
            }
            return PrintEval(template)
        }

        val renderedParts = mutableListOf<String>()
        for (arg in args) {
            val evaluated = evalExpr(arg, env)
            if (evaluated == null) {
                return PrintEval(
                    text = "",
                    errorDetail = CodeErrorDetail(
                        lineNumber = 1,
                        errorTitle = "Cannot Print '$arg'",
                        plainExplanation = "The computer tried to evaluate '$arg' inside print(...), but couldn't find that variable or value.",
                        howToFix = "If '$arg' is text, wrap it in quotes like \"$arg\". Otherwise define it first!",
                        exampleFix = "print(\"$arg\")",
                    ),
                )
            }
            renderedParts.add(displayString(evaluated))
        }
        return PrintEval(renderedParts.joinToString(" "))
    }

    private fun displayString(v: RuntimeVal): String = when (v) {
        is RuntimeVal.Str -> v.raw()
        else -> v.toString()
    }

    private fun evalCondition(expr: String, env: Map<String, RuntimeVal>): Boolean? {
        val trimmed = expr.trim()
        val ops = listOf("==", "!=", "<=", ">=", "<", ">")
        for (op in ops) {
            val idx = findTopLevelOperator(trimmed, op)
            if (idx > 0) {
                val left = evalExpr(trimmed.substring(0, idx), env) ?: return null
                val right = evalExpr(trimmed.substring(idx + op.length), env) ?: return null
                return compareValues(left, right, op)
            }
        }
        val single = evalExpr(trimmed, env) ?: return null
        return when (single) {
            is RuntimeVal.Bool -> single.value
            is RuntimeVal.Num -> single.value != 0.0
            is RuntimeVal.Str -> single.value.isNotEmpty()
            is RuntimeVal.Arr -> single.items.isNotEmpty()
        }
    }

    private fun compareValues(a: RuntimeVal, b: RuntimeVal, op: String): Boolean {
        if (a is RuntimeVal.Num && b is RuntimeVal.Num) {
            return when (op) {
                "==" -> abs(a.value - b.value) < 1e-9
                "!=" -> abs(a.value - b.value) >= 1e-9
                "<" -> a.value < b.value
                ">" -> a.value > b.value
                "<=" -> a.value <= b.value
                ">=" -> a.value >= b.value
                else -> false
            }
        }
        val sa = displayString(a)
        val sb = displayString(b)
        return when (op) {
            "==" -> sa == sb
            "!=" -> sa != sb
            "<" -> sa < sb
            ">" -> sa > sb
            "<=" -> sa <= sb
            ">=" -> sa >= sb
            else -> false
        }
    }

    private fun evalExpr(raw: String, env: Map<String, RuntimeVal>): RuntimeVal? {
        val s = raw.trim()
        if (s.isEmpty()) return null

        // Parenthesized wrapper
        if (s.startsWith("(") && s.endsWith(")") && matchingCloseIndex(s, 0) == s.lastIndex) {
            return evalExpr(s.drop(1).dropLast(1), env)
        }

        // String literal with optional $var interpolation (Kotlin style)
        if ((s.startsWith("\"") && s.endsWith("\"")) || (s.startsWith("'") && s.endsWith("'"))) {
            var inner = s.drop(1).dropLast(1)
            Regex("""\$([A-Za-z_]\w*)""").findAll(inner).toList().reversed().forEach { m ->
                val vName = m.groupValues[1]
                val replacement = env[vName]?.let { displayString(it) } ?: "\$$vName"
                inner = inner.replaceRange(m.range, replacement)
            }
            return RuntimeVal.Str(inner)
        }

        // Array literal: [1, 2, 3] or {2, 4, 6}
        if ((s.startsWith("[") && s.endsWith("]")) || (s.startsWith("{") && s.endsWith("}"))) {
            val body = s.drop(1).dropLast(1).trim()
            if (body.isEmpty()) return RuntimeVal.Arr(emptyList())
            val items = splitTopLevelArgs(body).mapNotNull { evalExpr(it, env) }
            return RuntimeVal.Arr(items)
        }

        // Booleans
        if (s == "true" || s == "True") return RuntimeVal.Bool(true)
        if (s == "false" || s == "False") return RuntimeVal.Bool(false)

        // Numbers
        s.toLongOrNull()?.let { return RuntimeVal.Num(it.toDouble(), isInt = true) }
        s.toDoubleOrNull()?.let { return RuntimeVal.Num(it, isInt = false) }

        // len(x)
        if (s.startsWith("len(") && s.endsWith(")")) {
            val target = evalExpr(s.removePrefix("len(").dropLast(1), env) ?: return null
            val len = when (target) {
                is RuntimeVal.Arr -> target.items.size
                is RuntimeVal.Str -> target.value.length
                else -> return null
            }
            return RuntimeVal.Num(len.toDouble(), isInt = true)
        }

        // Binary operators by precedence (+ / - first, then * / // %)
        for (op in listOf("+", "-")) {
            val idx = findLastTopLevelOperator(s, op)
            if (idx > 0) {
                val left = evalExpr(s.substring(0, idx), env) ?: return null
                val right = evalExpr(s.substring(idx + op.length), env) ?: return null
                if (op == "+" && (left is RuntimeVal.Str || right is RuntimeVal.Str)) {
                    return RuntimeVal.Str(displayString(left) + displayString(right))
                }
                if (left is RuntimeVal.Num && right is RuntimeVal.Num) {
                    val v = if (op == "+") left.value + right.value else left.value - right.value
                    return RuntimeVal.Num(v, left.isInt && right.isInt)
                }
            }
        }
        for (op in listOf("//", "*", "/", "%")) {
            val idx = findLastTopLevelOperator(s, op)
            if (idx > 0) {
                val left = evalExpr(s.substring(0, idx), env) as? RuntimeVal.Num ?: return null
                val right = evalExpr(s.substring(idx + op.length), env) as? RuntimeVal.Num ?: return null
                if ((op == "/" || op == "//" || op == "%") && right.value == 0.0) return null
                return when (op) {
                    "*" -> RuntimeVal.Num(left.value * right.value, left.isInt && right.isInt)
                    "//" -> RuntimeVal.Num((left.value.toLong() / right.value.toLong()).toDouble(), true)
                    "/" -> {
                        val res = left.value / right.value
                        val intLike = left.isInt && right.isInt && (left.value.toLong() % right.value.toLong() == 0L)
                        RuntimeVal.Num(res, intLike)
                    }
                    else -> RuntimeVal.Num((left.value.toLong() % right.value.toLong()).toDouble(), true)
                }
            }
        }

        // Indexing arr[idx]
        val indexMatch = Regex("""^([A-Za-z_]\w*)\[(.+)]$""").find(s)
        if (indexMatch != null) {
            val arrVal = env[indexMatch.groupValues[1]] as? RuntimeVal.Arr ?: return null
            val idxVal = (evalExpr(indexMatch.groupValues[2], env) as? RuntimeVal.Num)?.value?.toInt() ?: return null
            return arrVal.items.getOrNull(idxVal)
        }

        // Variable lookup
        return env[s]
    }

    private fun detectSyntaxOrKnownBugs(lines: List<String>, language: String): CodeErrorDetail? {
        var parenBalance = 0
        var braceBalance = 0
        var bracketBalance = 0
        var firstOpenParenLine = 1
        var firstOpenBraceLine = 1

        lines.forEachIndexed { idx, raw ->
            val lineNum = idx + 1
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("//") || trimmed.startsWith("--")) {
                return@forEachIndexed
            }

            // Check unclosed quotes on single line
            var inSingle = false
            var inDouble = false
            var escaped = false
            for (ch in trimmed) {
                if (escaped) {
                    escaped = false
                    continue
                }
                if (ch == '\\') {
                    escaped = true
                    continue
                }
                if (ch == '"' && !inSingle) inDouble = !inDouble
                else if (ch == '\'' && !inDouble) inSingle = !inSingle
                else if (!inSingle && !inDouble) {
                    when (ch) {
                        '(' -> {
                            if (parenBalance == 0) firstOpenParenLine = lineNum
                            parenBalance++
                        }
                        ')' -> {
                            parenBalance--
                            if (parenBalance < 0) {
                                return CodeErrorDetail(
                                    lineNumber = lineNum,
                                    errorTitle = "Extra Closing Parenthesis ')'",
                                    plainExplanation = "There is an extra ')' on line $lineNum without a matching '(' before it.",
                                    howToFix = "Remove the extra ')' or add a matching '(' earlier on line $lineNum.",
                                    exampleFix = trimmed.replaceFirst(")", ""),
                                )
                            }
                        }
                        '{' -> {
                            if (braceBalance == 0) firstOpenBraceLine = lineNum
                            braceBalance++
                        }
                        '}' -> braceBalance--
                        '[' -> bracketBalance++
                        ']' -> bracketBalance--
                    }
                }
            }
            if (inDouble || inSingle) {
                return CodeErrorDetail(
                    lineNumber = lineNum,
                    errorTitle = "Unclosed Text Quote",
                    plainExplanation = "Line $lineNum starts a text string with a quote, but never closes it at the end.",
                    howToFix = "Add the matching closing quote (${if (inDouble) "\"" else "'"}) at the end of your text.",
                    exampleFix = "$trimmed${if (inDouble) "\"" else "'"}",
                )
            }

            // Detect print("Hello " name) missing comma between string and identifier
            if (Regex("""print\s*\(\s*"[^"]+"\s+[A-Za-z_]\w*\s*\)""").containsMatchIn(trimmed)) {
                return CodeErrorDetail(
                    lineNumber = lineNum,
                    errorTitle = "Missing Comma Inside print()",
                    plainExplanation = "On line $lineNum, a text quote and a variable are placed next to each other inside print(...) without a comma separating them.",
                    howToFix = "Put a comma ',' between the text string and the variable name.",
                    exampleFix = trimmed.replace(Regex("""("\s+)([A-Za-z_]\w*)"""), "\", $2"),
                )
            }

            // Detect common typo printn(...)
            if (trimmed.contains("printn(")) {
                return CodeErrorDetail(
                    lineNumber = lineNum,
                    errorTitle = "Typo in Output Command 'printn'",
                    plainExplanation = "There is no built-in command called 'printn'. You probably meant 'println' (in Kotlin) or 'print' (in Python).",
                    howToFix = "Change 'printn' to '${if (language.equals("Kotlin", true)) "println" else "print"}'.",
                    exampleFix = trimmed.replace("printn(", if (language.equals("Kotlin", true)) "println(" else "print("),
                )
            }

            // Detect Python missing colon on if/for/while/def
            if (language.equals("Python", true) &&
                Regex("""^(if|elif|else|for|while|def)\b.*[^:]$""").matches(trimmed) &&
                !trimmed.contains("#")
            ) {
                return CodeErrorDetail(
                    lineNumber = lineNum,
                    errorTitle = "Missing Colon ':' at End of Line",
                    plainExplanation = "In Python, lines starting with '${trimmed.substringBefore(' ')}' must end with a colon ':' so Python knows an indented block follows.",
                    howToFix = "Add ':' at the very end of line $lineNum.",
                    exampleFix = "$trimmed:",
                )
            }
        }

        if (parenBalance > 0) {
            return CodeErrorDetail(
                lineNumber = firstOpenParenLine,
                errorTitle = "Unclosed Parenthesis '('",
                plainExplanation = "Line $firstOpenParenLine opened '(' but forgot to close it with ')'.",
                howToFix = "Add a matching ')' at the end of the expression or function call.",
                exampleFix = "print(\"Hello\")",
            )
        }
        if (braceBalance != 0) {
            return CodeErrorDetail(
                lineNumber = firstOpenBraceLine,
                errorTitle = "Unmatched Curly Brace '{ }'",
                plainExplanation = "Every opening '{' needs a matching closing '}' so the computer knows where the block ends.",
                howToFix = "Check line $firstOpenBraceLine and balance your '{' and '}' pairs.",
                exampleFix = "if (ready) {\n    // code\n}",
            )
        }
        if (bracketBalance != 0) {
            return CodeErrorDetail(
                lineNumber = 1,
                errorTitle = "Unmatched Square Bracket '[ ]'",
                plainExplanation = "A list or index bracket '[' is missing its closing ']'.",
                howToFix = "Add the missing ']' to close your list or index.",
                exampleFix = "nums = [1, 2, 3]",
            )
        }
        return null
    }

    private fun divisionByZeroError(lineNum: Int) = CodeErrorDetail(
        lineNumber = lineNum,
        errorTitle = "Division by Zero",
        plainExplanation = "You tried to divide by 0 on line $lineNum, which is mathematically undefined and causes programs to crash.",
        howToFix = "Check that the divisor isn't empty or 0 with an 'if' guard before dividing.",
        exampleFix = "if count > 0:\n    avg = total / count",
    )

    private fun splitTopLevelArgs(text: String): List<String> {
        val result = mutableListOf<String>()
        var depthParen = 0
        var depthBracket = 0
        var depthBrace = 0
        var inSingle = false
        var inDouble = false
        var start = 0
        for (i in text.indices) {
            val c = text[i]
            val prev = if (i > 0) text[i - 1] else ' '
            if (c == '"' && !inSingle && prev != '\\') inDouble = !inDouble
            else if (c == '\'' && !inDouble && prev != '\\') inSingle = !inSingle
            else if (!inSingle && !inDouble) {
                when (c) {
                    '(' -> depthParen++
                    ')' -> depthParen--
                    '[' -> depthBracket++
                    ']' -> depthBracket--
                    '{' -> depthBrace++
                    '}' -> depthBrace--
                    ',' -> if (depthParen == 0 && depthBracket == 0 && depthBrace == 0) {
                        result.add(text.substring(start, i).trim())
                        start = i + 1
                    }
                }
            }
        }
        val tail = text.substring(start).trim()
        if (tail.isNotEmpty()) result.add(tail)
        return result
    }

    private fun findTopLevelOperator(s: String, op: String): Int {
        var depth = 0
        var inSingle = false
        var inDouble = false
        var i = 0
        while (i <= s.length - op.length) {
            val c = s[i]
            if (c == '"' && !inSingle) inDouble = !inDouble
            else if (c == '\'' && !inDouble) inSingle = !inSingle
            else if (!inSingle && !inDouble) {
                if (c == '(' || c == '[') depth++
                else if (c == ')' || c == ']') depth--
                else if (depth == 0 && s.startsWith(op, i)) {
                    // Avoid matching single '=' inside '==' or '!=' or '<=' or '>='
                    if ((op == "<" || op == ">") && i + 1 < s.length && s[i + 1] == '=') {
                        i += 2
                        continue
                    }
                    return i
                }
            }
            i++
        }
        return -1
    }

    private fun findLastTopLevelOperator(s: String, op: String): Int {
        var depth = 0
        var inSingle = false
        var inDouble = false
        var best = -1
        var i = 0
        while (i <= s.length - op.length) {
            val c = s[i]
            if (c == '"' && !inSingle) inDouble = !inDouble
            else if (c == '\'' && !inDouble) inSingle = !inSingle
            else if (!inSingle && !inDouble) {
                if (c == '(' || c == '[') depth++
                else if (c == ')' || c == ']') depth--
                else if (depth == 0 && s.startsWith(op, i)) {
                    if (op == "/" && i + 1 < s.length && s[i + 1] == '/') {
                        i += 2
                        continue
                    }
                    if ((op == "+" || op == "-") && i > 0 && s[i - 1] in listOf('+', '-', '*', '/', '(', ',')) {
                        i++
                        continue
                    }
                    best = i
                }
            }
            i++
        }
        return best
    }

    private fun matchingCloseIndex(s: String, openIdx: Int): Int {
        var depth = 0
        var inSingle = false
        var inDouble = false
        for (i in openIdx until s.length) {
            val c = s[i]
            if (c == '"' && !inSingle) inDouble = !inDouble
            else if (c == '\'' && !inDouble) inSingle = !inSingle
            else if (!inSingle && !inDouble) {
                if (c == '(') depth++
                else if (c == ')') {
                    depth--
                    if (depth == 0) return i
                }
            }
        }
        return -1
    }
}
