package app.shadowscore.text

object FinnishTexts : Texts {
    override val scores = "Nuotit"
    override fun scoresCount(count: Int) =
        if (count == 1) "1 kappale · Harjoittele napauttamalla sitä" else "$count kappaletta · Harjoittele napauttamalla yhtä"
    override val noScores =
        "Ei vielä nuotteja. Tuo MusicXML-tiedosto tai avaa sellainen Shadow Scorella toisesta sovelluksesta."
    override val importScore = "Tuo nuotit"
    override fun bars(count: Int) = if (count == 1) "1 tahti" else "$count tahtia"
    override val cantReadFile = "Sovellus ei pysty lukemaan tätä tiedostoa. Muut nuottisi toimivat edelleen."
    override fun cantReadFile(name: String) =
        "Sovellus ei pysty lukemaan tiedostoa $name. Muut nuottisi toimivat edelleen."
    override val remove = "Poista"

    override fun keyName(english: String): String {
        val (tonic, mode) = english.split(" ", limit = 2).takeIf { it.size == 2 } ?: return english
        val alteration = tonic.count { it == '♯' } - tonic.count { it == '♭' }
        val name = finnishNoteName(tonic.first(), alteration)
        return if (mode == "minor") "$name-molli" else "${name.replaceFirstChar { it.uppercase() }}-duuri"
    }

    override val pianoConnected = "Piano yhdistetty"
    override val noPiano = "Ei pianoa"
    override val back = "Takaisin"
    override fun barOf(bar: Int, bars: Int) = "Tahti $bar/$bars"
    override val debugKeyboard = "Testikoskettimet"
    override val playNext = "Soita seuraava"
}

/**
 * The Finnish name of a note without its octave, in small letters, such as "fis" for F♯.
 *
 * @param step the letter of the note in English, so B is the Finnish H.
 * @param alteration how many half steps the note is above the letter. Flats are negative.
 */
internal fun finnishNoteName(step: Char, alteration: Int): String {
    val letter = if (step.lowercaseChar() == 'b') "h" else step.lowercase()
    if (alteration >= 0) return letter + "is".repeat(alteration)
    if (letter == "h" && alteration == -1) return "b"
    val flats = "es".repeat(-alteration)
    // E and A drop the vowel of the first ending: es and as, eses and ases.
    return letter + if (letter == "e" || letter == "a") flats.drop(1) else flats
}
