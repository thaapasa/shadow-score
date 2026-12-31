// The score view: renders a MusicXML score with Verovio as one column of line
// cards, colors the notes that the app marks as hits and misses, shows the
// position marker, and scrolls with the position. A round of the training is a
// score too, with a layout of its own.
//
// The app keeps one page for all scores. It talks to the page through the
// ScoreView object, and the page answers with JSON messages through the bridge
// that the app adds. Each message has the number of the load that it belongs to,
// so that the app can ignore the messages of an earlier score:
//
// - { type: "ready" } when Verovio has started.
// - { type: "loaded", events, bars, barStarts, tempos, tempoBeat } when the page
//   shows the score. bars is the number of written bars. The rest is what
//   scoreEvents() returns, with the line index of each event.
// - { type: "error", message } when Verovio can't render the score.
// - { type: "tapNote", event, bar, staves, x, notes } when the player taps a
//   note. The event is the index of the event to move to, or null if no note
//   comes after a tied note at the end. The bar is the one of the tapped note,
//   x is the center of its note head, and staves is the number of staves. The
//   notes are the ones to show: { pitch, step, key, staff, onLine, held }.
// - { type: "tapBar", event } when the player taps anywhere else. The event is
//   the index of the first event of the tapped bar, or null if the tap is
//   between the lines, or if no note comes after the start of the bar.
// - { type: "timing", step, ms } after each step of the start and of a load,
//   for the debug log.
//
// When a repeat plays the tapped note or bar several times, the event is in the
// pass closest to the position.
"use strict";

const ScoreView = (() => {
  const colors = { ink: "#1d2440", hit: "#1f8bff", miss: "#f0479b" };
  // The last FULL marked notes show the full color. The colors of the FADE
  // notes before them fade to a faint tint, which older notes keep.
  const FULL = 8;
  const FADE = 16;
  const TINT = 0.35;
  const CARD_GAP = 16;
  const CARD_PADDING = 20;
  // How each kind of score is laid out. About linesOnScreen lines fit on the
  // screen, as far as the scale stays below maxScale. The toolkit keeps its
  // options from one score to the next, so each layout sets the same ones.
  const LAYOUTS = {
    score: {
      linesOnScreen: 3.1,
      maxScale: 60,
      options: { breaks: "auto", minLastJustification: 0.8 },
    },
    // The file has the line breaks, and all lines have the full width.
    round: {
      linesOnScreen: 2.2,
      maxScale: 80,
      options: { breaks: "encoded", minLastJustification: 0 },
    },
  };
  // How far from the edge of a note head a tap still hits the note.
  const TAP_DISTANCE = 24;
  // How long to wait for the web view to pass its size on to the page.
  const SIZE_WAIT_MS = 1000;

  let toolkit = null;
  let loadNumber = 0;
  let layout = LAYOUTS.score;
  let rendered = false;
  let events = [];
  let held = [];
  let barBeats = new Map();
  let barStarts = [];
  let tempos = [];
  let tempoBeat = null;
  let details = new Map();
  let eventLines = [];
  let lines = [];
  let marks = [];
  let position = 0;
  let sounding = [];
  let renderedWidth = 0;
  // When the current step started. The first one starts with the page.
  let stepStart = 0;

  const sheet = document.getElementById("sheet");
  const cards = document.getElementById("cards");
  const music = document.getElementById("music");
  const marker = document.getElementById("marker");

  function post(message) {
    const text = JSON.stringify({ load: loadNumber, ...message });
    if (window.ShadowBridge) window.ShadowBridge.post(text);
    else if (
      window.webkit &&
      window.webkit.messageHandlers &&
      window.webkit.messageHandlers.shadowBridge
    )
      window.webkit.messageHandlers.shadowBridge.postMessage(text);
    else console.log(text);
  }

  function postError(error) {
    post({ type: "error", message: String((error && error.message) || error) });
  }

  function timing(step) {
    const now = performance.now();
    post({ type: "timing", step, ms: Math.round(now - stepStart) });
    stepStart = now;
  }

  function start() {
    timing("start Verovio");
    toolkit = new verovio.toolkit();
    post({ type: "ready" });
  }

  // Shows a score. The width and the height are the size of the web view in CSS
  // pixels, and layoutName is a key of LAYOUTS.
  function load(number, musicXml, width, height, layoutName) {
    clear();
    loadNumber = number;
    layout = LAYOUTS[layoutName];
    stepStart = performance.now();
    whenSized(width, height, () => {
      if (number !== loadNumber) return;
      timing("wait for the size");
      try {
        open(musicXml);
      } catch (error) {
        postError(error);
        return;
      }
      // The second frame starts when the browser has drawn the score in the
      // first one.
      requestAnimationFrame(() =>
        requestAnimationFrame(() => {
          if (number !== loadNumber) return;
          timing("draw");
          postLoaded();
        }),
      );
    });
  }

  // Removes the score, so that it doesn't show when the next one opens.
  function clear() {
    loadNumber = 0;
    rendered = false;
    events = [];
    held = [];
    barBeats = new Map();
    details = new Map();
    lines = [];
    marks = [];
    sounding = [];
    position = 0;
    music.innerHTML = "";
    cards.innerHTML = "";
    marker.style.display = "none";
    sheet.style.minHeight = "";
    window.scrollTo({ top: 0, behavior: "auto" });
  }

  // The page learns the size of the web view with a delay. Until then, it has the
  // size of the previous score, or no size if the web view was never on the
  // screen. After SIZE_WAIT_MS, the page uses the size that it has.
  function whenSized(width, height, action) {
    const fits = () =>
      Math.abs(window.innerWidth - width) <= 1 &&
      Math.abs(window.innerHeight - height) <= 1;
    if (fits()) {
      action();
      return;
    }
    const finish = () => {
      window.removeEventListener("resize", check);
      clearTimeout(timer);
      action();
    };
    const check = () => {
      if (fits()) finish();
    };
    const timer = setTimeout(finish, SIZE_WAIT_MS);
    window.addEventListener("resize", check);
  }

  function open(musicXml) {
    const musicWidth = document.documentElement.clientWidth - 32;
    toolkit.setOptions({
      ...layoutOptions(40, musicWidth),
      ...layout.options,
      header: "none",
      footer: "none",
      xmlIdSeed: 1,
      // Shows the notes that the player plays, instead of the written notes of
      // a transposing part.
      transposeToSoundingPitch: musicXml.includes("<transpose"),
    });
    if (!toolkit.loadData(musicXml))
      throw new Error("Verovio can't read the score");
    timing("loadData");
    // A new layout keeps the notes and their IDs, so the events stay valid when
    // the size changes.
    ({ events, held, barBeats, barStarts, tempos, tempoBeat } =
      scoreEvents(toolkit));
    timing("scoreEvents");
    details = noteDetails(toolkit.getMEI());
    timing("noteDetails");
    render(true);
    rendered = true;
  }

  function postLoaded() {
    post({
      type: "loaded",
      bars: music.querySelectorAll("g.measure").length,
      barStarts,
      tempos,
      tempoBeat,
      events: events.map((event, index) => ({
        ...event,
        line: eventLines[index],
      })),
    });
  }

  // Lays out the score for the size of the page. Right after loadData(), the
  // score already has the layout of scale 40.
  function render(hasLayout) {
    const width = document.documentElement.clientWidth;
    const musicWidth = width - 32;
    if (!hasLayout) layOut(40, musicWidth);
    insertSvg(40);
    // Size the score so that the lines fit on the screen, as far as the notes
    // stay readable.
    const pitch = linePitch();
    if (pitch > 0) {
      const scale = Math.round(
        Math.min(
          layout.maxScale,
          Math.max(
            28,
            (40 * window.innerHeight) / layout.linesOnScreen / pitch,
          ),
        ),
      );
      timing("measure the lines");
      if (scale !== 40) {
        layOut(scale, musicWidth);
        insertSvg(scale);
      }
    }
    renderedWidth = width;
    music.style.marginTop = "0px";
    layoutCards();
    // Make room for the first card, if something above the first line, such
    // as a tempo mark, takes the space.
    if (lines.length === 0) throw new Error("The score has no music");
    const missing = CARD_GAP - lines[0].top;
    if (missing > 0) {
      music.style.marginTop = `${missing}px`;
      layoutCards();
    }
    // At least the height of the screen, so that a tap below a short score still
    // reaches the sheet.
    sheet.style.minHeight = `max(100vh, ${lines[lines.length - 1].bottom + CARD_GAP}px)`;
    restyleMarks();
    showSounding();
    showPosition(false);
    // The browser lays out the SVG when the cards first measure it, so this
    // includes that layout.
    timing("measure the score and place the cards");
  }

  function layoutOptions(scale, musicWidth) {
    const units = (px) => Math.round((px * 100) / scale);
    return {
      scale,
      pageWidth: units(musicWidth),
      pageHeight: 60000,
      adjustPageHeight: true,
      pageMarginLeft: units(24),
      pageMarginRight: units(24),
      pageMarginTop: units(CARD_PADDING + 12),
      pageMarginBottom: units(CARD_PADDING + 12),
      spacingSystem: 14,
    };
  }

  function layOut(scale, musicWidth) {
    toolkit.setOptions(layoutOptions(scale, musicWidth));
    toolkit.redoLayout();
    timing(`redoLayout at scale ${scale}`);
  }

  function insertSvg(scale) {
    const svg = toolkit.renderToSVG(1);
    timing(`renderToSVG at scale ${scale}`);
    music.innerHTML = svg;
    timing("insert the SVG");
  }

  // The distance from the top of one line to the top of the next, in pixels.
  function linePitch() {
    const systems = [...music.querySelectorAll("g.system")].map((g) =>
      g.getBoundingClientRect(),
    );
    if (systems.length < 2)
      return systems.length === 1
        ? systems[0].height + 2 * CARD_PADDING + CARD_GAP
        : 0;
    return (
      (systems[systems.length - 1].top - systems[0].top) / (systems.length - 1)
    );
  }

  // Places a card behind each line, and finds the line of each event.
  function layoutCards() {
    const origin = sheet.getBoundingClientRect().top;
    const systems = [...music.querySelectorAll("g.system")];
    const boxes = systems.map((g) => {
      const box = g.getBoundingClientRect();
      return { top: box.top - origin, bottom: box.bottom - origin };
    });
    lines = boxes.map((box, i) => {
      const above =
        i > 0
          ? (boxes[i - 1].bottom + box.top) / 2 + CARD_GAP / 2
          : box.top - CARD_PADDING;
      const below =
        i < boxes.length - 1
          ? (box.bottom + boxes[i + 1].top) / 2 - CARD_GAP / 2
          : box.bottom + CARD_PADDING;
      return {
        top: Math.min(above, box.top - 4),
        bottom: Math.max(below, box.bottom + 4),
        system: systems[i],
      };
    });
    cards.innerHTML = "";
    lines.forEach((line) => {
      const card = document.createElement("div");
      card.className = "card";
      card.style.top = `${line.top}px`;
      card.style.height = `${line.bottom - line.top}px`;
      line.card = card;
      cards.appendChild(card);
    });
    const lineOfSystem = new Map(systems.map((g, i) => [g, i]));
    eventLines = events.map((event) => {
      const note = document.getElementById(event.notes[0].id);
      const system = note && note.closest("g.system");
      return system ? lineOfSystem.get(system) : 0;
    });
  }

  // A tap on a note head is hard to aim, so it goes to the closest note. Only
  // the horizontal place tells the events apart, so it comes first: in fast
  // notes, the head of the next note is often closer in height.
  sheet.addEventListener("click", ({ clientX: x, clientY: y }) => {
    let closest = null;
    let aside = Infinity;
    let distance = Infinity;
    const ids = events.flatMap((event) => event.notes.map((note) => note.id));
    for (const id of new Set([...ids, ...held.map((note) => note.id)])) {
      const box = headBox(document.getElementById(id));
      const dx = Math.max(box.left - x, 0, x - box.right);
      const away = Math.hypot(dx, Math.max(box.top - y, 0, y - box.bottom));
      if (away > TAP_DISTANCE) continue;
      if (dx < aside || (dx === aside && away < distance)) {
        closest = id;
        aside = dx;
        distance = away;
      }
    }
    if (closest) tapNote(closest);
    else post({ type: "tapBar", event: barEventAt(x, y) });
  });

  function tapNote(id) {
    const tied = held.find((note) => note.id === id);
    // The player doesn't strike a tied note, so it leads to the next note.
    const index = closestPass(
      tied
        ? tied.beats.map(eventFrom)
        : events.flatMap((event, i) =>
            event.notes.some((note) => note.id === id) ? [i] : [],
          ),
    );
    const event = events[index];
    const notes = tied
      ? [tied, ...(event && tied.beats.includes(event.beat) ? event.notes : [])]
      : event.notes;
    const element = document.getElementById(id);
    const box = headBox(element);
    post({
      type: "tapNote",
      event: event ? index : null,
      bar: (tied || event).bar,
      staves: element.closest("g.measure").querySelectorAll("g.staff").length,
      x: (box.left + box.right) / 2,
      notes: notes.map((note) => ({
        pitch: note.pitch,
        ...details.get(note.id),
        onLine: isOnLine(note.id),
        held: note === tied,
      })),
    });
  }

  function barEventAt(x, y) {
    const top = sheet.getBoundingClientRect().top;
    const line = lines.find((l) => y >= top + l.top && y <= top + l.bottom);
    if (!line) return null;
    const inLine = [...line.system.querySelectorAll("g.measure")];
    // The staff ends at the bar line. The box of the whole measure also has its
    // ties and slurs, which can reach into the next bar.
    const right = (g) =>
      g.querySelector("g.staff").getBoundingClientRect().right;
    const measure =
      inLine.find((g) => x <= right(g)) || inLine[inLine.length - 1];
    const bar = [...music.querySelectorAll("g.measure")].indexOf(measure) + 1;
    // A bar of rests has no event, so the next note is the place to start.
    const event = closestPass((barBeats.get(bar) || []).map(eventFrom));
    return event < events.length ? event : null;
  }

  // The index of the first event at the beat or after it. At the end, the
  // number of events.
  function eventFrom(beat) {
    const index = events.findIndex((event) => event.beat >= beat);
    return index < 0 ? events.length : index;
  }

  // A repeat plays the same bars again. The player who taps there most likely
  // wants the pass that they are in, so take the index closest to the position.
  function closestPass(indexes) {
    const away = (index) => Math.abs(index - position);
    return indexes.sort((a, b) => away(a) - away(b))[0];
  }

  function headBox(note) {
    return (note.querySelector(".notehead") || note).getBoundingClientRect();
  }

  // Whether the note sits on a line of its staff, or on a ledger line, and not
  // in a space.
  function isOnLine(id) {
    const note = document.getElementById(id);
    const staves = note.closest("g.measure").querySelectorAll("g.staff");
    const staff = staves[details.get(id).staff - 1] || note.closest("g.staff");
    const ys = [...staff.querySelectorAll(":scope > path")].map(middle);
    const step = (ys[ys.length - 1] - ys[0]) / (ys.length - 1) / 2;
    const steps =
      (middle(note.querySelector(".notehead") || note) - ys[0]) / step;
    return Math.round(steps) % 2 === 0;
  }

  function middle(element) {
    const box = element.getBoundingClientRect();
    return (box.top + box.bottom) / 2;
  }

  // Adds verdicts: [{ id, verdict: "hit" | "miss" }], in the order that the app
  // decided on them.
  function mark(newMarks) {
    marks.push(...newMarks);
    restyleMarks();
  }

  function clearMarks() {
    for (const { id } of marks) {
      const note = document.getElementById(id);
      if (note) note.removeAttribute("style");
    }
    marks = [];
  }

  // Colors each marked note by its age. A note that was marked again keeps
  // only its latest verdict.
  function restyleMarks() {
    const latest = new Map();
    marks.forEach((m, index) =>
      latest.set(m.id, { verdict: m.verdict, index }),
    );
    const newest = marks.length - 1;
    for (const [id, { verdict, index }] of latest) {
      const note = document.getElementById(id);
      if (!note) continue;
      const age = newest - index;
      const strength =
        age < FULL
          ? 1
          : age < FULL + FADE
            ? 1 - ((1 - TINT) * (age - FULL + 1)) / FADE
            : TINT;
      const color = mix(
        colors.ink,
        verdict === "hit" ? colors.hit : colors.miss,
        strength,
      );
      note.style.fill = color;
      note.style.stroke = color;
    }
  }

  function mix(from, to, amount) {
    const a = parseInt(from.slice(1), 16);
    const b = parseInt(to.slice(1), 16);
    const channel = (shift) =>
      Math.round(
        ((a >> shift) & 255) * (1 - amount) + ((b >> shift) & 255) * amount,
      );
    return `rgb(${channel(16)}, ${channel(8)}, ${channel(0)})`;
  }

  // Highlights the notes that the playback plays: the notes with the given IDs,
  // and no others. The hit and miss colors stay under the highlight.
  function playing(ids) {
    sounding = ids;
    showSounding();
  }

  function showSounding() {
    for (const note of music.querySelectorAll(".note.playing"))
      note.classList.remove("playing");
    for (const id of sounding) {
      const note = document.getElementById(id);
      if (note) note.classList.add("playing");
    }
  }

  // Moves the position marker to the event at the given index, and scrolls so
  // that the current line and the next one show in full.
  function moveTo(index) {
    position = index;
    showPosition(true);
  }

  function showPosition(smooth) {
    const line =
      position < events.length ? eventLines[position] : lines.length - 1;
    lines.forEach((l, i) => l.card.classList.toggle("current", i === line));
    placeMarker();
    scrollToLine(line, smooth);
  }

  function placeMarker() {
    const event = events[position];
    const note = event && document.getElementById(event.notes[0].id);
    if (!note) {
      marker.style.display = "none";
      return;
    }
    const origin = sheet.getBoundingClientRect();
    const head = headBox(note);
    const staves = [
      ...note.closest("g.system").querySelectorAll("g.staff"),
    ].map((g) => g.getBoundingClientRect());
    const top = Math.min(...staves.map((s) => s.top)) - origin.top - 12;
    const bottom = Math.max(...staves.map((s) => s.bottom)) - origin.top + 12;
    marker.style.display = "block";
    marker.style.left = `${head.left + head.width / 2 - origin.left - 14}px`;
    marker.style.top = `${top}px`;
    marker.style.height = `${bottom - top}px`;
  }

  function scrollToLine(index, smooth) {
    const line = lines[index];
    if (!line) return;
    const next = lines[index + 1] || line;
    const viewport = window.innerHeight;
    // Show the next line in full, but never scroll the current line out at
    // the top. At the start, the first line is at the top.
    let target = next.bottom + CARD_GAP - viewport;
    target = Math.min(target, line.top - CARD_GAP);
    target = Math.max(0, target);
    window.scrollTo({ top: target, behavior: smooth ? "smooth" : "auto" });
  }

  window.addEventListener("resize", () => {
    if (!rendered) return;
    if (document.documentElement.clientWidth !== renderedWidth) {
      stepStart = performance.now();
      try {
        render(false);
      } catch (error) {
        postError(error);
      }
    } else {
      showPosition(false);
    }
  });

  return { start, load, clear, mark, clearMarks, playing, moveTo, timing };
})();

// The Verovio script, which loads after this one, defines verovio.module.
// Start when its WebAssembly module has started.
document.addEventListener("DOMContentLoaded", () => {
  ScoreView.timing("read the page");
  if (verovio.module.calledRun) ScoreView.start();
  else verovio.module.onRuntimeInitialized = () => ScoreView.start();
});
