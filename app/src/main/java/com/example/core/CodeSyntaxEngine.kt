package com.example.core

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.example.ui.theme.DaylightPrimary
import com.example.ui.theme.DaylightSecondary
import com.example.ui.theme.DaylightTextPrimary
import com.example.ui.theme.DaylightTextSecondary
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.WarmAmber

enum class CodeTokenRole(val label: String) {
    KEYWORD("Keyword"),
    FUNCTION("Function"),
    VARIABLE("Variable"),
    STRING("String (Text)"),
    NUMBER("Number / Value"),
    OPERATOR("Operator / Symbol"),
    COMMENT("Comment (Note)"),
    PLAIN("Code"),
}

data class CodeToken(
    val text: String,
    val startIndex: Int,
    val endIndex: Int,
    val lineNumber: Int,
    val role: CodeTokenRole,
)

data class TokenExplanation(
    val tokenText: String,
    val roleLabel: String,
    val simpleMeaning: String,
    val example: String,
)

object CodeSyntaxEngine {

    private val commonKeywords = setOf(
        "if", "elif", "else", "for", "while", "do", "break", "continue", "return",
        "def", "fun", "fn", "function", "class", "struct", "interface", "enum", "object",
        "val", "var", "let", "const", "int", "float", "double", "char", "string", "String",
        "boolean", "bool", "void", "public", "private", "protected", "static", "final",
        "import", "from", "package", "include", "using", "namespace", "try", "catch",
        "except", "finally", "throw", "throws", "new", "this", "self", "super", "in",
        "is", "not", "and", "or", "true", "false", "True", "False", "None", "null", "nil",
        "switch", "case", "default", "when", "match", "async", "await", "yield", "pass",
        "SELECT", "FROM", "WHERE", "INSERT", "UPDATE", "DELETE", "CREATE", "TABLE",
    )

    private val commonBuiltins = setOf(
        "print", "println", "printf", "scanf", "input", "len", "range", "type", "str",
        "int", "float", "list", "dict", "set", "tuple", "sum", "min", "max", "abs",
        "sorted", "enumerate", "append", "push", "pop", "log", "main", "System", "out",
        "console", "cout", "cin", "endl", "std", "readLine", "toString", "toInt",
    )

    fun roleColor(role: CodeTokenRole, isDark: Boolean): Color = when (role) {
        CodeTokenRole.KEYWORD -> if (isDark) ElectricIndigo else DaylightPrimary
        CodeTokenRole.FUNCTION -> if (isDark) LuminousCyan else DaylightSecondary
        CodeTokenRole.VARIABLE -> if (isDark) SlateTextPrimary else DaylightTextPrimary
        CodeTokenRole.STRING -> if (isDark) Color(0xFF34D399) else Color(0xFF059669)
        CodeTokenRole.NUMBER -> if (isDark) WarmAmber else Color(0xFFD97706)
        CodeTokenRole.OPERATOR -> if (isDark) Color(0xFFFB7185) else Color(0xFFE11D48)
        CodeTokenRole.COMMENT -> if (isDark) SlateTextSecondary else DaylightTextSecondary
        CodeTokenRole.PLAIN -> if (isDark) SlateTextPrimary else DaylightTextPrimary
    }

    fun tokenize(code: String, language: String = "Python"): List<CodeToken> {
        val tokens = mutableListOf<CodeToken>()
        val n = code.length
        var i = 0
        var line = 1

        fun isIdentStart(c: Char): Boolean = c.isLetter() || c == '_' || c == '$'
        fun isIdentPart(c: Char): Boolean = c.isLetterOrDigit() || c == '_' || c == '$'

        while (i < n) {
            val ch = code[i]
            if (ch == '\n') {
                line++
                i++
                continue
            }
            if (ch.isWhitespace()) {
                i++
                continue
            }

            // Line comments: # (Python/Ruby/R/Bash) or // (C/Java/Kotlin/JS/Dart) or -- (SQL)
            val isHashComment = ch == '#' && !language.contains("C#", ignoreCase = true) && !code.startsWith("#include", i)
            val isSlashComment = ch == '/' && i + 1 < n && code[i + 1] == '/'
            val isDashComment = ch == '-' && i + 1 < n && code[i + 1] == '-' && language.equals("SQL", ignoreCase = true)
            if (isHashComment || isSlashComment || isDashComment) {
                val start = i
                while (i < n && code[i] != '\n') i++
                tokens.add(CodeToken(code.substring(start, i), start, i, line, CodeTokenRole.COMMENT))
                continue
            }

            // Block comments: /* ... */
            if (ch == '/' && i + 1 < n && code[i + 1] == '*') {
                val start = i
                i += 2
                while (i < n - 1 && !(code[i] == '*' && code[i + 1] == '/')) {
                    if (code[i] == '\n') line++
                    i++
                }
                i = (i + 2).coerceAtMost(n)
                tokens.add(CodeToken(code.substring(start, i), start, i, line, CodeTokenRole.COMMENT))
                continue
            }

            // Strings: "...", '...', `...`
            if (ch == '"' || ch == '\'' || ch == '`') {
                val quote = ch
                val start = i
                i++
                while (i < n) {
                    val cur = code[i]
                    if (cur == '\\' && i + 1 < n) {
                        i += 2
                        continue
                    }
                    if (cur == '\n') {
                        // Stop unclosed single-line string cleanly for highlighting
                        break
                    }
                    i++
                    if (cur == quote) break
                }
                tokens.add(CodeToken(code.substring(start, i), start, i, line, CodeTokenRole.STRING))
                continue
            }

            // Numbers
            if (ch.isDigit()) {
                val start = i
                while (i < n && (code[i].isDigit() || code[i] == '.' || code[i] == '_')) {
                    i++
                }
                tokens.add(CodeToken(code.substring(start, i), start, i, line, CodeTokenRole.NUMBER))
                continue
            }

            // Identifiers, Keywords, Functions, Variables
            if (isIdentStart(ch)) {
                val start = i
                while (i < n && isIdentPart(code[i])) i++
                val word = code.substring(start, i)
                var lookahead = i
                while (lookahead < n && code[lookahead] == ' ') lookahead++
                val followedByParen = lookahead < n && code[lookahead] == '('
                val role = when {
                    word in commonKeywords || word.uppercase() in commonKeywords -> CodeTokenRole.KEYWORD
                    followedByParen || word in commonBuiltins -> CodeTokenRole.FUNCTION
                    else -> CodeTokenRole.VARIABLE
                }
                tokens.add(CodeToken(word, start, i, line, role))
                continue
            }

            // Multi-char operators
            val twoChar = if (i + 1 < n) code.substring(i, i + 2) else ""
            if (twoChar in setOf("==", "!=", "<=", ">=", "+=", "-=", "*=", "/=", "&&", "||", "->", "=>", "::", "//", "<<", ">>", "++", "--")) {
                tokens.add(CodeToken(twoChar, i, i + 2, line, CodeTokenRole.OPERATOR))
                i += 2
                continue
            }

            // Single-char operators & punctuation
            tokens.add(CodeToken(ch.toString(), i, i + 1, line, CodeTokenRole.OPERATOR))
            i++
        }
        return tokens
    }

    fun highlightCode(
        code: String,
        language: String = "Python",
        isDark: Boolean = true,
        annotateTokenIndices: Boolean = false,
    ): AnnotatedString {
        val tokens = tokenize(code, language)
        return buildAnnotatedString {
            append(code)
            tokens.forEachIndexed { idx, tok ->
                val color = roleColor(tok.role, isDark)
                val style = when (tok.role) {
                    CodeTokenRole.KEYWORD -> SpanStyle(color = color, fontWeight = FontWeight.Bold)
                    CodeTokenRole.FUNCTION -> SpanStyle(color = color, fontWeight = FontWeight.SemiBold)
                    CodeTokenRole.COMMENT -> SpanStyle(color = color, fontStyle = FontStyle.Italic)
                    CodeTokenRole.OPERATOR -> SpanStyle(color = color, fontWeight = FontWeight.Medium)
                    else -> SpanStyle(color = color)
                }
                addStyle(style, tok.startIndex, tok.endIndex)
                if (annotateTokenIndices) {
                    addStringAnnotation(
                        tag = "TOKEN_IDX",
                        annotation = idx.toString(),
                        start = tok.startIndex,
                        end = tok.endIndex,
                    )
                }
            }
        }
    }

    fun createSyntaxVisualTransformation(
        language: String,
        isDark: Boolean = true,
    ): VisualTransformation = VisualTransformation { text ->
        TransformedText(
            text = highlightCode(text.text, language = language, isDark = isDark, annotateTokenIndices = false),
            offsetMapping = OffsetMapping.Identity,
        )
    }

    fun findTokenAtOffset(tokens: List<CodeToken>, offset: Int): CodeToken? =
        tokens.firstOrNull { offset in it.startIndex until it.endIndex }
            ?: tokens.firstOrNull { offset == it.endIndex }

    fun explainToken(token: CodeToken, language: String): TokenExplanation {
        val t = token.text
        return when (token.role) {
            CodeTokenRole.COMMENT -> TokenExplanation(
                tokenText = t,
                roleLabel = "Comment (Human Note)",
                simpleMeaning = "A sticky note inside your code meant for humans. The computer skips comments completely when running the program.",
                example = "# This adds 2 numbers together",
            )
            CodeTokenRole.STRING -> TokenExplanation(
                tokenText = t,
                roleLabel = "String (Text Data)",
                simpleMeaning = "Text wrapped inside quotes. Quotes tell the computer to treat these letters/words as literal text rather than a command or variable name.",
                example = "name = \"Asha\"",
            )
            CodeTokenRole.NUMBER -> TokenExplanation(
                tokenText = t,
                roleLabel = "Number Literal",
                simpleMeaning = "A numeric value (${if (t.contains('.')) "decimal/floating-point" else "whole integer"}) that the computer can calculate with or store in a variable.",
                example = "score = $t",
            )
            CodeTokenRole.KEYWORD -> explainKeyword(t, language)
            CodeTokenRole.FUNCTION -> explainFunction(t, language)
            CodeTokenRole.OPERATOR -> explainOperator(t)
            CodeTokenRole.VARIABLE, CodeTokenRole.PLAIN -> TokenExplanation(
                tokenText = t,
                roleLabel = "Variable / Identifier",
                simpleMeaning = "'$t' is a custom name created in the program—usually a labeled box (variable) holding a value you can read or update later.",
                example = "$t = 10",
            )
        }
    }

    private fun explainKeyword(word: String, language: String): TokenExplanation = when (word) {
        "if" -> TokenExplanation(word, "Decision Keyword (if)", "Asks a yes/no question. The indented or braced code inside runs ONLY when the condition is true.", "if age >= 18:\n    print(\"Adult\")")
        "elif", "else if" -> TokenExplanation(word, "Backup Decision (elif)", "Checked only if the previous 'if' was false, giving the program a second question to check.", "elif score >= 50:\n    print(\"Pass\")")
        "else" -> TokenExplanation(word, "Fallback Branch (else)", "Runs when none of the earlier 'if' or 'elif' conditions were true.", "else:\n    print(\"Try again\")")
        "for" -> TokenExplanation(word, "Loop Keyword (for)", "Repeats a block of code automatically a set number of times or once for every item in a list.", "for i in range(3):\n    print(i)")
        "while" -> TokenExplanation(word, "Loop Keyword (while)", "Keeps repeating a block of code as long as a condition stays true—like 'keep studying while tired is false'.", "while count < 5:\n    count += 1")
        "def", "fun", "fn", "function" -> TokenExplanation(word, "Function Blueprint ($word)", "Defines a reusable mini-recipe with a name so you don't have to rewrite the same steps.", "$word greet(name):\n    print(name)")
        "return" -> TokenExplanation(word, "Output Keyword (return)", "Sends a finished answer back from a function to whoever called it and exits the function.", "return a + b")
        "val", "const" -> TokenExplanation(word, "Read-Only Variable ($word)", "Creates a labeled box whose value cannot be swapped after it is first set.", "$word pi = 3.14")
        "var", "let" -> TokenExplanation(word, "Changeable Variable ($word)", "Creates a labeled box whose stored value can be updated as the program runs.", "$word score = 0")
        "int", "float", "double", "String", "string", "bool", "boolean" -> TokenExplanation(
            word,
            "Data Type ($word)",
            "Tells $language what kind of data is allowed inside a variable (whole numbers, decimals, text, or true/false).",
            "$word value = ...",
        )
        "true", "True", "false", "False" -> TokenExplanation(word, "Boolean Flag ($word)", "One of the two truth values (yes/no) computers use for decisions.", "is_ready = $word")
        "in" -> TokenExplanation(word, "Membership / Loop Connector (in)", "Connects a loop variable to a range or checks whether an item exists inside a collection.", "for item in items:")
        "import", "include", "from" -> TokenExplanation(word, "Toolbox Loader ($word)", "Brings pre-written tools or libraries into your file so you can use them right away.", "import math")
        "class", "object" -> TokenExplanation(word, "Object Blueprint ($word)", "Groups related data (properties) and actions (methods) together into one reusable template.", "class Student:")
        else -> TokenExplanation(
            word,
            "Reserved Keyword ($language)",
            "'$word' is a special reserved instruction word in $language with a built-in grammar rule.",
            "$word ...",
        )
    }

    private fun explainFunction(name: String, language: String): TokenExplanation = when (name) {
        "print", "println", "printf", "log", "cout" -> TokenExplanation(
            name,
            "Output Command ($name)",
            "Displays text or variable values on the screen/terminal so you can see what your program is thinking.",
            "$name(\"Hello ARISEN!\")",
        )
        "input", "scanf", "readLine", "cin" -> TokenExplanation(
            name,
            "Input Command ($name)",
            "Pauses and asks the user to type something from the keyboard so the program can use it.",
            "name = input(\"Your name: \")",
        )
        "range" -> TokenExplanation(
            name,
            "Sequence Builder (range)",
            "Generates a sequence of counting numbers (like 0, 1, 2) often used with 'for' loops.",
            "for i in range(3): # 0, 1, 2",
        )
        "len" -> TokenExplanation(
            name,
            "Length Counter (len)",
            "Counts how many letters are in text or how many items sit inside a list.",
            "len(\"ARISEN\")  # gives 6",
        )
        else -> TokenExplanation(
            name,
            "Function Call ($name)",
            "'$name(...)' runs a named action/recipe in $language. Anything inside the parentheses ( ) is an input passed to it.",
            "$name(value)",
        )
    }

    private fun explainOperator(op: String): TokenExplanation = when (op) {
        "=" -> TokenExplanation("=", "Assignment Arrow (=)", "Does NOT mean math equality! It stores the right-side value into the left-side variable box.", "x = 5  # puts 5 inside x")
        "==" -> TokenExplanation("==", "Equality Check (==)", "Asks: 'Are these two values equal?' Gives True or False.", "if x == 5:")
        "!=" -> TokenExplanation("!=", "Not-Equal Check (!=)", "Asks: 'Are these two values different?' Gives True or False.", "if score != 0:")
        "+" -> TokenExplanation("+", "Plus / Join (+)", "Adds numbers together OR joins two pieces of text side-by-side.", "2 + 3 -> 5 | \"Hi \" + \"Sam\" -> \"Hi Sam\"")
        "-", "*", "/", "//", "%" -> TokenExplanation(op, "Math Operator ($op)", when (op) {
            "-" -> "Subtracts the right number from the left number."
            "*" -> "Multiplies two numbers together."
            "/" -> "Divides the left number by the right number."
            "//" -> "Integer division: divides and drops any remainder."
            else -> "Modulo (%): gives ONLY the remainder after division (great for checking even/odd)."
        }, "10 $op 3")
        "+=", "-=" -> TokenExplanation(op, "Shortcut Update ($op)", "Updates a variable in place instead of writing 'x = x ${op[0]} y'.", "score += 1  # adds 1 to score")
        "<", ">", "<=", ">=" -> TokenExplanation(op, "Comparison ($op)", "Compares two values and returns True or False so 'if' or 'while' can decide what to do.", "if marks >= 40:")
        "(", ")" -> TokenExplanation(op, "Parentheses ( )", "Groups inputs sent into a function like print(...) or sets priority in math.", "print(\"Hello\")")
        "{", "}" -> TokenExplanation(op, "Curly Braces { }", "Marks the start '{' and end '}' of a block of code belonging together.", "if (ok) { ... }")
        "[", "]" -> TokenExplanation(op, "Square Brackets [ ]", "Creates a list/array or picks one item out by its index position (starting at 0).", "nums[0]  # first item")
        ":" -> TokenExplanation(":", "Colon (:)", "Signals that an indented block of steps begins on the next line (like after if, for, or def).", "if ready:\n    go()")
        ";" -> TokenExplanation(";", "Semicolon (;)", "Marks the end of one statement/sentence in C, C++, Java, and similar languages.", "int x = 5;")
        else -> TokenExplanation(op, "Symbol ($op)", "A structural symbol or operator connecting parts of an instruction cleanly.", "a $op b")
    }

    fun formatIndentation(code: String, language: String = "Python"): String {
        val rawLines = code.replace("\r\n", "\n").lines()
        val usesBraces = language in setOf(
            "Java", "Kotlin", "C", "C++", "JavaScript", "TypeScript", "C#", "Dart", "Go", "Rust", "PHP", "Swift", "Scala",
        ) || rawLines.any { it.contains('{') || it.contains('}') }

        return if (usesBraces) {
            var indent = 0
            rawLines.joinToString("\n") { line ->
                val trimmed = line.trim()
                if (trimmed.isEmpty()) {
                    ""
                } else {
                    if (trimmed.startsWith("}")) indent = (indent - 1).coerceAtLeast(0)
                    val formatted = "    ".repeat(indent) + trimmed
                    val opens = trimmed.count { it == '{' }
                    val closes = trimmed.count { it == '}' }
                    val net = opens - closes - if (trimmed.startsWith("}")) 0 else 0
                    // Adjust after line when braces open/close on the line
                    indent = if (trimmed.startsWith("}")) {
                        (indent + opens - (closes - 1)).coerceAtLeast(0)
                    } else {
                        (indent + net).coerceAtLeast(0)
                    }
                    formatted
                }
            }.trimEnd()
        } else {
            // Preserve logical Python/indent hierarchy while normalizing tabs to 4 spaces and trimming trailing spaces
            var prevEndedWithColon = false
            rawLines.joinToString("\n") { line ->
                val expanded = line.replace("\t", "    ")
                val trimmed = expanded.trim()
                if (trimmed.isEmpty()) {
                    prevEndedWithColon = false
                    ""
                } else {
                    val leadingSpaces = expanded.takeWhile { it == ' ' }.length
                    val normalized = if (leadingSpaces == 0 && prevEndedWithColon && !trimmed.startsWith("#")) {
                        "    $trimmed"
                    } else {
                        val level = (leadingSpaces + 2) / 4
                        "    ".repeat(level) + trimmed
                    }
                    prevEndedWithColon = trimmed.endsWith(":") && !trimmed.startsWith("#")
                    normalized
                }
            }.trimEnd()
        }
    }
}
