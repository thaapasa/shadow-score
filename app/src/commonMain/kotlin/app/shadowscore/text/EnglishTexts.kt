package app.shadowscore.text

object EnglishTexts : Texts {
    override val scores = "Scores"
    override fun scoresCount(count: Int) =
        if (count == 1) "1 score · Tap it to practice" else "$count scores · Tap one to practice"
    override val noScores = "No scores yet. Import a MusicXML file, or open one with Shadow Score from another app."
    override val importScore = "Import score"
    override fun bars(count: Int) = if (count == 1) "1 bar" else "$count bars"
    override val cantReadFile = "The app can't read this file. Your other scores still work."
    override fun cantReadFile(name: String) = "The app can't read $name. Your other scores still work."
    override val remove = "Remove"
    override fun keyName(english: String) = english

    override val pianoConnected = "Piano connected"
    override val noPiano = "No piano"
    override val back = "Back"
    override fun barOf(bar: Int, bars: Int) = "Bar $bar of $bars"
    override val debugKeyboard = "Debug keyboard"
    override val playNext = "Play next"
}
