package org.navgurukul.mllab

/** Plain-language help for the Python errors beginners meet. */
fun errorHelp(name: String, message: String): String = when {
    // The errors scikit-learn beginners meet most, told apart by their message.
    "Expected 2D array" in message -> "X ek table hona chahiye, isliye do bracket lagao: [[1600]], ya har value apne bracket mein: [[1], [2]]."
    "inconsistent numbers of samples" in message -> "X aur y mein barabar rows honi chahiye. Dono ki lambai len(...) se dekho."
    message.startsWith("cannot import name") -> "Library sahi hai, par us mein yeh naam nahi hai. Spelling aur bade-chhote akshar check karo."
    else -> errorHelp(name) ?: message
}

private fun errorHelp(name: String): String? = when (name) {
    "NameError", "UnboundLocalError" -> "Yeh naam Python ko pata nahi. Spelling check karo, ya jis cell mein yeh bana tha use pehle chalao."
    "SyntaxError" -> "Likhne mein kuch chhoot gaya. Bracket, quote ya line ke end ka : check karo."
    "IndentationError", "TabError" -> "Line ke shuru ki khaali jagah theek nahi. for ya if ke andar ki lines ko 4 space aage rakho."
    "TypeError" -> "Do alag tarah ki cheezein mil gayi hain, jaise text aur number."
    "ValueError" -> "Value sahi tarah ki nahi hai. List ki lambai aur shape check karo."
    "ZeroDivisionError" -> "Kisi number ko 0 se divide nahi kar sakte."
    "IndexError" -> "List mein itne items nahi hain. Ginti 0 se shuru hoti hai."
    "KeyError" -> "Yeh key dictionary mein nahi hai."
    "AttributeError" -> "Is cheez ke paas yeh command nahi hai. Spelling check karo."
    "ModuleNotFoundError", "ImportError" -> "Yeh library is app mein nahi hai. Abhi numpy, pandas, scipy, scikit-learn aur mllab chalte hain."
    "NotFittedError" -> "Model ne abhi seekha nahi. Pehle model.fit(...) chalao."
    "RecursionError" -> "Function khud ko bulata hi ja raha hai. Rukne ki shart (if ... return) jodo."
    "FileNotFoundError" -> "Is naam ki file yahan nahi hai. Naam check karo. Phone ki files yahan nahi khulti: data seedha code mein likho."
    "UnicodeDecodeError", "UnicodeEncodeError" -> "Koi akshar samajh nahi aaya. Use hata kar dobara type karo."
    "StopIteration" -> "List khatam ho gayi, aage kuch nahi bacha."
    "AssertionError" -> "assert ki shart sahi nahi nikli."
    "OverflowError" -> "Number bahut bada ho gaya. Learning rate ya power chhoti karo."
    "LinAlgError" -> "Is data se hisaab nahi ban pa raha. Dekho koi column doosre ki copy toh nahi."
    "MemoryError" -> "Phone ki memory kam pad gayi. Chhota data lo."
    "RuntimeError" -> null // its own message says it best
    else -> "Error ki line dekho aur wahan ka code check karo."
}

data class Edit(val text: String, val cursor: Int)

/**
 * After a keystroke: straightens the curly quotes phone keyboards add, turns the hard spaces of chat apps into plain ones, and indents a new line like the one above
 * (4 more spaces after a colon).
 */
fun tidyTyping(old: String, new: String, cursor: Int): Edit {
    val text = new.map { when (it) { '“', '”' -> '"'; '‘', '’' -> '\''; '\u00A0' -> ' '; else -> it } }.joinToString("")
    val typedNewline = new.length == old.length + 1 && cursor > 0 && text[cursor - 1] == '\n'
    if (!typedNewline) return Edit(text, cursor)
    val above = text.substring(0, cursor - 1).substringAfterLast('\n')
    val indent = above.takeWhile { it == ' ' } + if (above.trimEnd().endsWith(":")) "    " else ""
    return Edit(text.substring(0, cursor) + indent + text.substring(cursor), cursor + indent.length)
}

enum class Token { KEYWORD, TEXT, COMMENT, NUMBER }

private val tokens = Regex(
    """(#[^\n]*)|("[^"\n]*"?|'[^'\n]*'?)|\b(and|as|break|class|continue|def|elif|else|except|False|for|from|if|import|in|is|lambda|None|not|or|pass|return|True|try|while|with)\b|\b(\d+\.?\d*)""",
)

fun highlight(code: String): List<Pair<IntRange, Token>> = tokens.findAll(code).map { m ->
    m.range to when {
        m.groups[1] != null -> Token.COMMENT
        m.groups[2] != null -> Token.TEXT
        m.groups[3] != null -> Token.KEYWORD
        else -> Token.NUMBER
    }
}.toList()
