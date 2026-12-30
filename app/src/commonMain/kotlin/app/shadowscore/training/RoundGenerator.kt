package app.shadowscore.training

import app.shadowscore.music.KeySignature
import app.shadowscore.music.WrittenNote
import kotlin.random.Random

/** What the player plays at one time. Each hand has its notes from the lowest up, or none. */
data class Item(val right: List<WrittenNote> = emptyList(), val left: List<WrittenNote> = emptyList()) {
    val notes: List<WrittenNote> get() = left + right

    /** The MIDI notes to play, from the lowest up. */
    val pitches: List<Int> get() = notes.map { it.pitch }.distinct().sorted()
}

/** The music of a round. With one staff, all the items are for the same hand. */
data class RoundMusic(val key: KeySignature, val staves: List<Staff>, val items: List<Item>)

enum class Staff { TREBLE, BASS }

/** Picks the key signature and the items of a round. */
fun generateRound(level: TrainingLevel, random: Random = Random.Default): RoundMusic {
    val key = KeySignature(level.keys.random(random))
    val all = possibleItems(level, key)
    val changed = all.filter { item -> item.notes.any(key::changes) }
    val altered = if (level.accidentals) all.mapNotNull { withAccidental(it, key) } else emptyList()

    // The list that each item comes from.
    val special = buildList {
        if (changed.isNotEmpty()) repeat(CHANGED_ITEMS) { add(changed) }
        if (altered.isNotEmpty()) repeat(ACCIDENTAL_ITEMS) { add(altered) }
    }
    val sources = (special + List(ITEMS_IN_ROUND - special.size) { all }).shuffled(random)
    val items = mutableListOf<Item>()
    for (source in sources) {
        // Middle C on either staff is the same piano key, so compare the pitches.
        items += source.filter { it.pitches != items.lastOrNull()?.pitches }.random(random)
    }
    val staves = listOfNotNull(Staff.TREBLE.takeIf { level.right != null }, Staff.BASS.takeIf { level.left != null })
    return RoundMusic(key, staves, items)
}

/** All the items that the level can have in the key, without accidentals. */
private fun possibleItems(level: TrainingLevel, key: KeySignature): List<Item> {
    val right = level.right?.let { notesOfHand(it, level.rightRange, key) }.orEmpty()
    val left = level.left?.let { notesOfHand(it, level.leftRange, key) }.orEmpty()
    if (!level.together) return right.map { Item(right = it) } + left.map { Item(left = it) }
    return right.flatMap { high ->
        left.filter { low -> low.last().pitch < high.first().pitch }.map { low -> Item(high, low) }
    }
}

private fun notesOfHand(shape: HandShape, range: NoteRange, key: KeySignature): List<List<WrittenNote>> {
    val places = staffPlace(range.lowest)..staffPlace(range.highest)
    return shape.forms.flatMap { form ->
        places.filter { it + form.last() in places }.map { lowest -> form.map { noteAt(lowest + it, key) } }
    }
}

private const val STEPS = "cdefgab"

/** The place of a note on the staff, counted in lines and spaces from C0. */
private fun staffPlace(note: WrittenNote) = note.octave * STEPS.length + STEPS.indexOf(note.step)

private fun noteAt(place: Int, key: KeySignature): WrittenNote {
    val step = STEPS[place % STEPS.length]
    return WrittenNote(step, if (step in key.steps) key.alteration else 0, place / STEPS.length)
}

/**
 * The item of one note with an accidental: a natural if the key signature changes the note, and
 * otherwise a sharp or a flat like the ones of the key signature. Returns null for a note such as E♯,
 * which has a simpler name.
 */
private fun withAccidental(item: Item, key: KeySignature): Item? {
    val rare = if (key.alteration > 0) "eb" else "cf"
    val note = item.notes.single()
    if (note.alteration == 0 && note.step in rare) return null
    val altered = listOf(note.copy(alteration = if (note.alteration == 0) key.alteration else 0))
    return if (item.right.isEmpty()) Item(left = altered) else Item(right = altered)
}
