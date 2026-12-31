package app.shadowscore.text

import app.shadowscore.music.KeySignature
import app.shadowscore.music.WrittenNote
import app.shadowscore.training.TrainingLevel
import kotlin.time.Duration

object FinnishTexts : Texts {
    override val scores = "Nuotit"
    override fun scoresCount(count: Int) =
        "${if (count == 1) "1 kappale" else "$count kappaletta"} · Aloita harjoittelu napauttamalla kappaletta"
    override val noScores =
        "Ei vielä nuotteja. Tuo MusicXML-tiedosto tai avaa sellainen Shadow Scorella toisesta sovelluksesta."
    override val importScore = "Tuo nuotit"
    override fun bars(count: Int) = if (count == 1) "1 tahti" else "$count tahtia"
    override val cantReadFile = "Sovellus ei pysty lukemaan tätä tiedostoa. Muut nuottisi toimivat edelleen."
    override fun cantReadFile(name: String) =
        "Sovellus ei pysty lukemaan tiedostoa $name. Muut nuottisi toimivat edelleen."
    override val remove = "Poista"
    override fun removeScore(title: String) = "Poista $title"
    override fun removeQuestion(title: String) = "Poistetaanko $title?"
    override val removeDetails =
        "Kappale ja sen harjoitustempot poistetaan sovelluksesta. Tuomasi tiedosto säilyy tabletilla."
    override val cancel = "Peruuta"
    override val profiles = "Profiilit"
    override val guest = "Vieras"
    override fun profileOf(name: String) = "Profiili: $name"
    override val addProfile = "Lisää profiili"
    override val editProfile = "Muokkaa profiilia"
    override fun editProfileOf(name: String) = "Muokkaa profiilia: $name"
    override val name = "Nimi"
    override val save = "Tallenna"
    override val chooseImage = "Valitse kuva"
    override val changeImage = "Vaihda kuva"
    override val removeImage = "Poista kuva"
    override val cantOpenImage = "Sovellus ei pysty avaamaan tätä kuvaa."
    override val removeProfile = "Poista profiili"
    override val removeProfileDetails =
        "Profiilin ennätykset ja harjoitustempot poistetaan. Tuodut nuotit säilyvät."
    override val clearData = "Tyhjennä tiedot"
    override fun clearQuestion(name: String) = "Tyhjennetäänkö profiilin tiedot: $name?"
    override val clearDetails = "Ennätykset ja harjoitustempot poistetaan. Nimi, kuva ja kieli säilyvät."
    override val clearGuestDetails = "Tyhjennys poistaa ennätykset ja harjoitustempot. Kieli säilyy."
    override val clear = "Tyhjennä"

    override fun keyName(english: String): String {
        val (tonic, mode) = english.split(" ", limit = 2).takeIf { it.size == 2 } ?: return english
        val alteration = tonic.count { it == '♯' } - tonic.count { it == '♭' }
        val name = finnishNoteName(tonic.first(), alteration)
        return if (mode == "minor") "$name-molli" else "${capitalized(name)}-duuri"
    }

    override val pianoConnected = "Piano yhdistetty"
    override val noPiano = "Ei pianoa"
    override val back = "Takaisin"
    override val openingScore = "Avataan nuotteja"
    override fun barOf(bar: Int, bars: Int) = "Tahti $bar/$bars"
    override val startPlayback = "Kuuntele kappale"
    override val stopPlayback = "Lopeta kuuntelu"
    override val startMetronome = "Laita metronomi päälle"
    override val stopMetronome = "Laita metronomi pois päältä"
    override val slower = "Hitaammin"
    override val faster = "Nopeammin"
    // Without words, because the ending of the number would depend on how it's read: 104:stä, 106:sta.
    override fun percentOf(percent: Int, bpm: Int) = "$percent % ($bpm)"
    override val bpm = "BPM"
    override val debugKeyboard = "Testikoskettimet"
    override val playNext = "Soita seuraava"

    override fun notesToPlay(count: Int) = when (count) {
        0 -> "Ei soitettavia nuotteja"
        1 -> "Soita 1 nuotti"
        else -> "Soita $count nuottia yhtä aikaa"
    }
    override fun bar(bar: Int) = "Tahti $bar"
    override val close = "Sulje"
    override val leftHand = "Vasen käsi"
    override val rightHand = "Oikea käsi"

    override fun noteName(step: Char, alteration: Int) = capitalized(finnishNoteName(step, alteration))

    override fun noteName(note: WrittenNote): String {
        val name = finnishNoteName(note.step, note.alteration)
        return when {
            note.octave < 2 -> capitalized(name) + digit(2 - note.octave, zero = '₀')
            note.octave == 2 -> capitalized(name)
            note.octave == 3 -> name
            else -> name + digit(note.octave - 3, zero = '⁰')
        }
    }

    override fun octaveName(octave: Int) = octaves.getOrElse(octave) { "" }

    override fun keyHint(note: WrittenNote, onLine: Boolean): String {
        val place = noteName(note.step, 0) + if (onLine) "-viivalla" else ":n viivavälissä"
        return "Nuotti on $place, mutta etumerkinnän takia soitetaan ${noteName(note.step, note.alteration)}."
    }

    override val heldHint = "Sidottu edelliseen nuottiin. Älä soita uudestaan."

    override fun keySignature(key: KeySignature): String {
        val flats = key.sharps < 0
        val from = key.steps.map { noteName(it, 0) }
        val to = key.steps.map { noteName(it, key.alteration) }
        return when (from.size) {
            0 -> "Etumerkintä: ei ylennysmerkkejä eikä alennusmerkkejä."
            1 -> "Etumerkintä: 1 ${if (flats) "alennusmerkki" else "ylennysmerkki"}. Jokainen ${from[0]} soitetaan ${to[0]}-nuottina."
            else -> "Etumerkintä: ${from.size} ${if (flats) "alennusmerkkiä" else "ylennysmerkkiä"}. " +
                "Jokainen ${list(from)} soitetaan ${if (flats) "alennettuna" else "ylennettynä"}: ${list(to)}."
        }
    }

    override val training = "Nuotinluku"
    override val levels = "Tasot"
    override fun level(number: Int) = "Taso $number"
    override fun levelName(level: TrainingLevel) = when (level) {
        TrainingLevel.TREBLE_NOTES -> "G-avain"
        TrainingLevel.BASS_NOTES -> "F-avain"
        TrainingLevel.NOTES -> "Molemmat avaimet"
        TrainingLevel.LEDGER_LINES -> "Apuviivat"
        TrainingLevel.TWO_NOTES -> "Kaksi nuottia"
        TrainingLevel.ROOT_POSITION_CHORDS -> "Soinnut perusmuodossa"
        TrainingLevel.CHORDS -> "Soinnut ja käännökset"
        TrainingLevel.NOTES_IN_EASY_KEYS -> "Etumerkinnät"
        TrainingLevel.NOTES_IN_HARD_KEYS -> "Vaikeammat etumerkinnät"
        TrainingLevel.ACCIDENTALS -> "Tilapäiset etumerkit"
        TrainingLevel.CHORDS_IN_KEYS -> "Soinnut ja etumerkinnät"
        TrainingLevel.BOTH_HANDS -> "Molemmat kädet"
        TrainingLevel.BOTH_HANDS_WITH_CHORDS -> "Molemmat kädet ja soinnut"
    }
    override fun levelKeys(signs: IntRange) = when {
        signs.last == 0 -> "Ei ylennys- eikä alennusmerkkejä"
        signs.last == signs.first + 1 -> "${signs.first} tai ${signs.last} ylennys- tai alennusmerkkiä"
        else -> "${signs.first}–${signs.last} ylennys- tai alennusmerkkiä"
    }
    override fun percent(percent: Int) = "$percent %"
    override fun highScore(percent: Int) = "Ennätys $percent %"
    override val newHighScore = "Uusi ennätys"
    override val noHighScore = "Ei vielä tulosta"
    override val mastered = "Hallussa"
    override fun itemOf(item: Int, items: Int) = "$item/$items"
    override fun mistakes(count: Int) = when (count) {
        0 -> "Ei virheitä"
        1 -> "1 virhe"
        else -> "$count virhettä"
    }
    override fun timePerItem(time: Duration) = "${seconds(time, ',')} s tehtävää kohti"
    override val playAgain = "Soita uudelleen"
    override val nextLevel = "Seuraava taso"
    override val cantShowRound = "Sovellus ei pysty näyttämään tätä kierrosta. Palaa takaisin ja aloita uusi."

    private fun list(names: List<String>) = "${names.dropLast(1).joinToString(", ")} ja ${names.last()}"

    private fun capitalized(name: String) = name.replaceFirstChar { it.uppercase() }

    /** A raised or lowered digit. Most raised digits follow ⁰ in Unicode, but ¹, ², and ³ don't. */
    private fun digit(value: Int, zero: Char) =
        if (zero == '⁰' && value in 1..3) "¹²³"[value - 1] else zero + value

    private val octaves = listOf(
        "subkontraoktaavi",
        "kontraoktaavi",
        "suuri oktaavi",
        "pieni oktaavi",
        "yksiviivainen oktaavi",
        "kaksiviivainen oktaavi",
        "kolmiviivainen oktaavi",
        "neliviivainen oktaavi",
        "viisiviivainen oktaavi",
    )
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
