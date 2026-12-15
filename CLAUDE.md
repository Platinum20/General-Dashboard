# Canvas (General-Dashboard): read this first

Personal Android app for Antonio ("Canvas"). Kotlin + Jetpack Compose + Material 3, minSdk 26, compileSdk 36,
no backend. Package `com.platinum20.dashboard`. Auto-updates from GitHub releases.

**Cost rule.** This file is the map. Read it, then open only the files the task touches: grep for the symbol and
read that range (MainActivity, NotesScreen and other big files never in full). No wide `grep -r`/`find` passes.
Read only the top section of `CHANGELOG.md`. Keep this file SHORT and CURRENT: describe what the code is now,
no history ("since 1.x", "removed in"). Add a line only when you create or move something a future thread needs.

## Code map (`app/src/main/java/com/platinum20/dashboard/`)

**Shell**: `MainActivity.kt` = only the Activity (startup, theme); `Routes.kt` (`object Routes`, `hasBar`), `OpenRequest.kt` (notification deep links). The rest in `shell/`:
`AppShell.kt` `AppContent` (Scaffold + NavHost + bar + layers, how they stack), `AppGraph.kt` `canvasPages` (every `composable(route)`), `Navigation.kt` (`AppRoot`/`InAppNav`, `switchTab`, `openCalendar`), `OpenRequests.kt` `openFrom`,
`PlusBar.kt` `CanvasNavBar` (only a round "+" bottom-right, no tabs; ONE key does everything (opened it turns into the send arrow), gestures read by the bar's pointerInput: tap = Claude-style box `CaptureComposerInput` (open: tap sends), hold = voice, up = lock, left = cancel (`VoiceSlide`); keys `COMPOSER_KEY_DP`), `VoiceBox.kt` (the voice box), `PlusVoice.kt` (`PlusVoice` = what happens after: dictation, song id, save/dialog; voice text always lands in the box, never sent), `ScreenLayers.kt` (`MiniPlayerLayer` inside the `screenBackdrop` box, `GlassLayers` = queue, bubbles, dialogs, What's new OUTSIDE it). News and Media
are pages pushed over Home (`switchTab`), predictive back, PullToSearch. Agenda page (UI name "Agenda"; code keeps Calendar*/NOTES names) = `Routes.NOTES`, pushed over Home; top-right `AgendaViewSwitch` = 4 icons Lista/Settimana/Mese/Anno (enum order = icon order) (`AppSettings.agendaView`, `anchor` day kept across views; month `AgendaMonthUi.kt` pager + `showDayBubble`, pure `AgendaMonth.kt`; week hours + year circles `AgendaWeekUi.kt`, pure `AgendaWeek.kt`). Bar + "+" rule = `Routes.hasBar` (list pages yes; detail/editor/player/settings/search no); list pages pad their bottom with `listBottom(min)` (Common.kt, reads `LocalBarSpace`).
`settings/AppSettings.kt` = every preference (StateFlow). `ui/theme/Theme.kt` = themes Canvas / Material You / Puro, Inter.

**Shared UI (`ui/screens/`, always reuse)**
- `Common.kt`: `TopLevelBar` (collapses with scroll), `CanvasCard`, `CardSection`/`CardTitle(opens=)` (Home card title
  INSIDE the card, "DA FARE ›"), `SectionHeader`, `OpenableHeader`, `RowDivider`, `CanvasChip`, `RoundIconButton`,
  `IconTile`, `MoreButton` (THE ⋯: always top-right on the back-arrow row, glass round key; pages with ← show no info/count line), `CanvasButton` (`ButtonLevel`), `CanvasCheck` (CanvasCheck.kt = THE square tick, never circles), `bouncyPress`, haptics, `RollingText`, `LoadingPulse`/`Placeholder`
  (no spinners), `Clip.copy`, `relativeTime`, `rememberRowAtStart` (Media LazyRows), `PlusAction`.
- `KeyboardDismiss.kt`: root nestedScroll in AppShell = a finger drag on any page hides the keyboard (code scrolls don't).
- `Motion.kt`: only `Motion.settle()`, `Motion.lively()`, `Motion.gesture()` + `Motion.fling` + page push/pop (slide only, no fades, no card cascade). Every NavHost destination sits on its own `pageFloor` (AppGraph `composable` wrapper) so pages never show through each other.
- `ActionBubble.kt` = every menu/confirm (glass bubble, bottom center). One grammar: `BubbleHead` › chip rows (`choice`/`selector`, `BubbleChip` with icon/emoji/color, max 4 equal named chips per row via `chipRows`) › rows by `BubbleGroup` (`act`) › bar `Slot.*` (MAIN, KEEP, SEND, AWAY red last; `confirm` = tap twice). Share = `Slot.share`/`Slot.shareText`: the same bubble morphs into PDF (notes, news, mail, documents) › Copia › Manda a… + Indietro (`ActionBubble.morph`/`back`); no copy-only buttons. Never auto-close, no bubble from bubble. Glass = `Modifier.glass(shape, overScrim=)` (Common.kt, draws its own rim: no extra border) + numbers in `GlassStyle.kt` `Glass` (blur, tint, scrim, rim) also used by dialogs. Two backdrops in AppShell: `backdrop` (NavHost, read by bar/+) and `screenBackdrop` (pages+bar+mini player, read by overlay layers, which must stay OUTSIDE its Box or the RenderNode loops). `liquidGlass` paints `floor` (app background) first: pages have no own background. `GlassDialog.kt` `CanvasDialog` = every dialog, drawn as the bottom glass bubble (title = head, buttons = bar; `LocalInBubble` makes Confirm/DismissButton bar keys and fields borderless). Day/time = `DayChooser` (inline month DatePicker, always open)/`TimeChooser` wheels (PickerBubble.kt, pure labels `PickerDays`) inside `DatePickDialog`/`DateTimePickDialog`/`TimePickDialog` (Pickers.kt).
  Share texts per type = pure `share/ShareTexts.kt` (title, detail lines, link; .ics; note ☐/☑), glue in `ShareActions.kt` (`calendarShare`, `noteShare`, `articleShare`, `mediaShare`, `pdfToDownloads`).
  `SaveToNotesLayer.kt` (`BottomBubble`, `BubbleRow`), `SwipeAway.kt`, `Pickers.kt`, `CanvasSearchField` (SearchField.kt).
- `RowActions.kt` `rememberRowActions()` = long-press bubble of calendar rows. RULE: anything with a page/menu of
  actions gets the same actions on long press.
- `Timeline.kt`: `TimelineRow` (line on the left, `RowDot`, `TripBlock` for timed events/trains/shifts), day/month
  markers, `TimelineNowMarker` + `PastBarrier`, `RowFlash`/`FlashNewRows`. Page transitions = `Motion.pushEnter/pushExit/popEnter/popExit` only (open = new page slides in fully from the right, back = it slides out to the right; no shared elements, cards never grow into pages).
- `StatusLine.kt` `LinkStatus` (old data says so + "Rientra"/"Aggiorna"), `net/Online.kt` connectivity.
- `DetailPage.kt` = THE detail scaffold (← + ⋯ top row, bottom `primary`) + `BackArrow` (← + where you return in ONE glass pill, mirrors `MoreButton`); `WhenHero.kt` first block.
- `HomeScreen.kt` `Urgent.color()` = the attention orange in every theme (don't use `colorScheme.tertiary` for it).
- `PageFloor.kt` `Modifier.pageFloor()` = THE page background (theme color + `Glow` blobs; `AppSettings.glowMode` Spento/Fisso/Vivo: Vivo = time of day + sky + parallax, Fisso on battery saver; rainy = slate), drawn in screen coords: every Scaffold uses `containerColor = Transparent` + `.pageFloor()` (TopLevelBar too). Cards = `glassCard` fill + `glassRim()`; hero blocks `heroBrush`.

**Home** (`HomeScreen.kt`, `HomeCards.kt`, gear = Settings in `TopLevelBar` actions, `HomeMediaCards.kt` Musica/Video cards, order in `HomeCard` / `CustomizeScreen.kt`): `InvitesRow` (orange line on
top, only when something needs doing), Adesso/weather (`WeatherBits.kt`, page `WeatherScreen.kt`, pure phrases `weather/WeatherText.kt`), Riprendi, `CalendarCard` = Home "Agenda" card (today + tomorrow, OGGI hidden when today is empty: `withoutEmptyToday`,
count to month end), `LaterCard` (LaterUi.kt) = ONE "Appunti" card drawn from `appuntiCard` parts: found items, to-dos (max `HOME_TODO_MAX`),
habits (`HabitTodoRow`, repeat badge; `habitTodoLine`/`habitFlame` in BriefActions.kt; orange from `HABIT_LATE_HOUR`),
note checklists (`NoteListRow`), thin line, then notes/photos, saved Media/News (`withoutLists`: a note shows once); one
full page `LaterArchiveScreen` (also `Routes.JOTTINGS_ARCHIVE`). News card, SIM (`ContiCard`),
Documenti (title › = wallet page `DocumentsPage.kt` `Routes.DOCUMENTS`, pure `docs/DocWallet.kt`; "Avvisami prima" = `Document.remindId`; expiry/remind dates become calendar events `countdownEvent`/`remindEvent` via `PromemoriaMove.moveDocs`), Dalla posta. Logic in `today/` (`Briefing`, `Upcoming`, `Invites`, `Greeting`, `HomeResume`).

**Agenda** (UI name; one calendar for everything): page `NotesScreen.kt` (pills `AgendaPill.kt`: «Oggi ↑», «↑ 2 nuove»), pure `AgendaMarks.kt` (week marker, ore libere, accavallo, libero, andata/ritorno, `AgendaPills`), ONE model `agenda/` (pure): `AgendaItem` (+ `AgendaKind`: EVENT, SHIFT, TRIP, REMINDER, DATE, TODO, NOTE_DUE, NOTE, SIM, TODAY),
`AgendaSources` = one adapter per source (events, tasks, notes, SIM) that says where each thing goes, `Agenda.build` → `AgendaBook`
(`days` = past + OGGI + future, `loose` = undated things for Appunti). Every reader (list, week, month, year, Home card, Appunti,
`today/DayAgenda`, Search long press) reads it; switch on `kind`, never on null fields. Rows to draw = pure `AgendaRows.kt`
`agendaEntries` (→ `TimelineEntry`); event lines = `EventLines.kt` (`tripStops` middle line order stato › durata › luogo ›
con chi › ↻ › 🔔); Appunti rows = pure `AppuntiItems.kt` (`looseItems`, `appuntiCard` = the Home card parts), data
`notes/NotesStore.kt` (one JSON: tasks, notes, habits). Dated tasks = events-like (`alert`, `place`,
`notes`, `allDay` dates; only undated tasks are tickable). `ItemDetailScreen.kt` (tasks, dates, habits),
event pages in `CalendarScreen.kt` (`EventDetailScreen` edits in place, no edit page: who can change what + alarms/repeat in pure `calendar/EventEdits.kt`, time in `EventWhenDialog` in Pickers.kt). `calendar/` = CalendarContract (`CalendarRepository` reads status, rrule, guests, alarms in batched queries; pure `EventFacts` = con chi/avviso/↻/anniversario/online), `Trips` (`sigla`) (travel mails → one trip event; `TripMode` train/flight/bus/ferry = labels, notification lead, live delay only for trains).
Reminders: `TaskReminderWorker`, `HabitReminderWorker`, `notes/ReminderText.kt`.
Attached notes: `Note.about` key (`notes/AttachedNotes.kt`: "ev:<id>[@day]", "habit:<id>") = "Note" block (UI name) on
event/shift/train/habit pages (`AttachedNotesBlock`; the event's calendar description is its `seed`; same look for task notes via `AppuntiCard`), `📝` line in timeline rows, live + morning notifications;
`NoteNotify.kt` (leftovers after an event, notification buttons), `NotePlaces.kt` (note → place proximity alert),
`LineReminder` + `NoteExtrasUi.kt` (editor "Altro": Ricordamelo on the cursor line, place).

**Notes editor** (Sheets-style): a tap on a line/cell only picks it (`NoteSheet.kt`: `NoteSheet` state via `LocalNoteSheet`, `NoteSheetBox` = the box where you write, `hideSheetOnDrag`); `NoteBar.kt` `NoteBar` = the one glass bar always at the bottom (Annulla, Ripeti, Aa, Trasforma, Dentro, Fuori, +, keyboard key fixed right; +/Trasforma = `BarPanel` in place of the keyboard; note-wide actions = ⋯ top-right `more()`; status (dictation, recording) = a line above the bar, sections from `panelSections` in NoteEditor); drag a line/block by long press = `holdToMove` in NoteBody, pure `notes/NoteMove.kt`; table columns never wrap (`NoteTable.widths`, row scrolls sideways). `NoteEditor.kt` › `NoteBody.kt` = the note in pieces (pure `notes/NotePieces.kt`: text pieces = one
`RichNoteField` each with a `PieceLink` to the global text/history; block pieces = real composables in `NoteBlockPiece.kt`
(`BlockHost`); each piece in its own `key` group, no early returns in the loop (slot mix-up = endless redraw); Backspace at the
start of the piece under a block arms it (`armed`, blue border) then removes it after focus moves up; `NoteBodyFocus.request()`
= focus the piece with the cursor). IME commands in one frame are replayed on the editor text by pure `notes/ImeRebase.kt`.
`RichNote.kt` (`RichNoteField`, `RichToolbar`), pure `notes/NoteLines.kt`
(text/bullet/number/check/heading per line, indent levels, renumber), `notes/NoteFormat.kt` (marks never shown,
`afterEdit` keeps them intact), `notes/NoteHistory.kt` (undo/redo), `NoteTable` (| a | b | rows), `NoteAudio` (audio: links), `NoteVersions` (older texts), `NotePdf`, `NoteSmart` (pure: #tags, dates, codes in the text, "Citato in" backlinks, shift people); `NoteLinksUi.kt` (`TagScreen`, `PersonScreen`, `CitedIn` block at the bottom of detail pages); Raccolte = tag page as Lista/Bacheca/Galleria/Tabella (pure `notes/Collections.kt`, `NotesData.collections`, `Note.status`/`due` → Agenda row `notedue-`, UI `CollectionsUi.kt`, block `[raccolta:tag]` = `Kind.RACCOLTA`); `NoteDrawing.kt`, `NoteTableUi.kt` (`NoteTableBlock`: cells edited inline, wrap; row height measured in RichNote; typed columns ☐/◷/★ mark in the header, last row "Σ" = footer counts, sort/types/footer pure in `NoteTable`; date cells `[dd/MM/yyyy](data:<taskId>)` = an all-day task in Agenda), pure `notes/NoteBlocks.kt` + `NoteBlocksBUi.kt` (one-line blocks: Pulsante `(tasto:…)`, code ```…```, file `(file:path)` via `notes/NoteFiles.kt` (copy, PdfRenderer viewer, OCR text for search), Agenda del giorno `(giorno:YYYY-MM-DD)`), pure `notes/AppBlocks.kt` + `AppBlocksUi.kt` (`Kind.APP` live app blocks: `(abitudine:id)` = `HabitDaysCard` also on the habit page, `(manca:date)`; id 0 = pick inside the block; + row "Dall'app", long-press a date in the note), `InlineMarks.kt` (formats inside table cells/columns), `notes/NotePhotos.kt`. `notes/NoteLists.kt` = note checklists as rows in Home Da fare + Ricomincia/Duplica;
Notion-style structure (pure): `NoteLines.foldRanges/foldKeys/childCount` (headings AND list items with sub-items fold; state per note in `NoteFolds` prefs, Altro «Chiudi/Apri tutto»), `NoteOutline` (selection → sotto-nota, `SubNotesIndex` in NoteLinksUi = "Sotto-note" block at the bottom), `NoteFormat.headingUrl/noteTarget` (`nota:ID?t=Titolo`, route `noteEdit(at=)`), `NoteMargins` (`[✎](margine:…)` at line end, stripped from share/PDF/voice/plainLine), `SyncBlocks` (`[⇄](blocco:ID)`…`[⇄ fine](blocco:ID)` = Kind.SYNC; `NotesStore.saveNote` spreads the block to other notes keeping their ticks; NoteEditor reloads on ON_START if the store changed).
Notes from elsewhere: `notes/NoteInbox.kt` (append to a note / "Dalle news"), `notes/NoteSeek.kt` (`[▶ 6:52](seek:…)` player
timestamps, "Annota" in SaveToNotesLayer), `notes/NoteSpoken.kt` (Ascolta script, song lines → Spotify), `mail/MailFacts.kt`,
`ExtraTextToolbar.kt` `WithTextExtras` (extra items in the long-press text menu: reader). Share/tiles: `QuickCaptureActivity`.
`notes/ExampleNotes.kt` = example notes seeded once (MainActivity) + the "Guida di Canvas" (#guida, one note per `GuidePage`, rewritten in place on the phone when `GUIDE_V2_KEY` is bumped: keep it in step with the app). `notes/NotePhotoText.kt` = OCR text of note photos (own file, scanned from AppShell) for search; `NotesSearch` gives the matching line.
Note lifecycle (pure `notes/NoteLife.kt` + UI `NoteLifeUi.kt`): manual delete = `NotesStore.trashNote` → `NotesData.trash`, 30 days, page `NoteTrashScreen` (`Routes.NOTE_TRASH`, row at the bottom of Appunti); `deleteNote` = permanent (Canvas's own cleanups). `Note.locked` (editor `readOnly` + `tapParts`), `Note.remake`/`madeFrom` (Rifalla: copy each day/week/month, `NotesStore.daily()` at start/ON_START), Info bubble, `NoteProgressLine` under the title, `NoteTemplates` (ready + notes with #modello, strip in an empty new note), `NoteAutoSymbols` (-> →, `AppSettings.noteSymbols`, Impostazioni › Note).
Keyboard bar `RichToolbar` = 8 fixed keys (+ · undo · redo | bullets · numbers · check | Aa · hide keyboard); Aa/selection = ONE row (B I S highlight color title | quote callout), "@" hits and date/link chips float ABOVE it in a Popup (`FloatPanel`). `KeyboardBarSwap` = bottom buttons ↔ bar crossfade. Tick/line-glide animations live in RichNoteField (`sweepEnd`, pure `NoteLines.moved`). `RichBar.Target.add` = the "+" bubble (no "/" menu: `slashEntries` only feeds the + bubbles). Line drag (`lineDrag`, pure `lineDragStep`): up/down moves, sideways indents; `lineHandle` ⋮⋮ on the cursor text line. NoteEditor saves after `SAVE_PAUSE_MS` (typing) and on ON_STOP/exit.
`richText`: one ParagraphStyle (TextIndent = hanging indent) per line, the `\n` between them drawn as ZWSP (a `\n` inside
a paragraph = blank line). Page scroll while typing = `keepLineDelta` in NoteEditor (`keepInView`), not bringIntoView.

**Capture "+"** (`capture/`): `CaptureComposer` (bar morphs into input), `CaptureDestination` chips
Da fare/Appunti/Calendario/Abitudine (never ask the type), `CaptureGuess`, `CaptureSave` (+ undo), `CaptureWhen`,
`CaptureAsk` (questions answered locally), `LastTime` («Rifai» on the past event's row in Già in Canvas: past event as template), `PhotoAttach` (OCR), `VoiceCapture`/`Dictation`. UI `CaptureComposerLayer.kt`.

**News** (`news/`): free sources, `NewsStories` (pure grouping, unread), `NewsHistory` (last visit), reader
`news/reader/` on `ReaderScreen` (DetailPage), voice `news/voice/` (Piper via sherpa-onnx, AAR downloaded by gradle).

**Media**: `media/CanvasPlayer.kt` = THE player (one ExoPlayer, app queue, `QueueOps.kt` pure); `PlayerService.kt` =
the one MediaSession/notification; `Playback.kt` = what screens show. Spotify = `media/spotify/` (PKCE auth, Web
Playback SDK in a hidden WebView = audio only, `MadeStore` own mixes + track radio from `media/deezer/` (free public API, no key: similar, charts, genres), playlists edit). YouTube = `media/youtube/`
(NewPipe `YtResolver`, `YtPlayer`, `YtSync` two-way with the web login, `SponsorBlock`, `YtOriginals` = always the
original-language titles). Also `media/radio/` (`RadioHero`), `media/podcast/` (`PodcastHero`), `media/lyrics/`,
`media/SavedDownloads.kt`. Radio page `ListenScreen` and `PodcastPage` use `MediaHero` + flat `mediaGroup` rows too.
Screens: no Media page (`Routes.MEDIA` goes back Home); `MediaScreen.kt` = shared bits (`MediaNowCard`, tiles, `openResumeItem`), `MusicScreen` (`PerTeRow`), `MediaPageKit.kt` (`MediaHero`, `mediaGroup`,
`mediaShelf`, `MediaRow`: pages on the background, no cards), `MediaMarks.kt` (`MediaTile`, `MediaLine`),
`PlayerScreen` (audio = tinted full page; YouTube = `YouTubeWatchScreen` page + `WatchDetails.kt` below the video), `QueueScreen` (popup).
ONE video surface: `VideoStage.kt` `VideoStageLayer` = the only PlayerView (SurfaceView) drawn over the pages at the rect of its host
(page `VideoSlot` or mini box), flies between them; page controls = `VideoChrome.kt` (drawn by the stage, one gesture `VideoSlide`).
`PlayerLayers` (MiniPlayer.kt) = stage + mini player `MiniPlayerLayer` (box in 4 corners, edge tab, drag onto the + to close =
`PlusMark`; pure rules `MiniTuck.kt`, shared state/room `MiniDock.kt`; bars that stay put mark `Modifier.miniPlayerFloor()`). Any WebView goes through `MediaWebViews.inFrame`.

**Accounts / data from websites**: ONE engine `net/SiteLogin.kt` (abstract; `WindTreLink` and `CreatorsLink` are objects that only say what they read): WebView setup, shared JS bridge `CanvasLogin`, hidden `refresh` (one at a time, joins a running read, NonCancellable, `autoGapMs`, anti-robot pause 6 h, pure `outcome` = when "Rientra"), `shouldRead(within)`, visible login `beginVisible/endVisible`, `gotData` (stores call it on commit), `forget`. Inside it `session` = `net/WebSession.kt` (sealed cookies + sessionStorage) and `auto` = `net/AutoLogin.kt` (saved login in Vault, fill/capture/code scripts; WindTre `loginEveryMs` 12 h = one code mail max). Mail codes via `mail/MailCode.kt` (Gmail IMAP; `sim/WindTreCode.kt` = query + parse). Workers `work/KeepAliveWorker` (SIM), `ShiftWorker`. `sim/` WindTre
(SIM card + `SimScreen`), `shifts/` Creators Pro shifts + pay (`ShiftParse`, `ShiftPay`, `CreatorsLink`), `mail/`
Gmail read-only (IMAP app password preferred), `tickets/` QR from ticket mails, `trips/` live train/shift
notification (`TrainLive` ViaggiaTreno, `LiveTrip`, `ShiftLive`, RemoteViews in `work/TripLiveWorker`), `docs/`
documents scan. `security/Vault.kt` = Keystore for tokens.

`today/DayAgenda.kt` = one day's Agenda rows outside the Agenda page (note block «Agenda del giorno», morning notification).

**Other**: Cerca = `SearchScreen.kt` (groups, best result, filters in one row, `SearchCache` keeps results on back) +
`SearchResults.kt` (`Found` row model, `Finder` builds rows from every source, `FoundRow`) + pure `search/` (`SearchMatch` words in any order + typos + highlight ranges,
`SearchWhen` "domani/venerdì/marzo", `SearchSources` settings index/mail/docs/tags/tickets, `SearchRecents` queries + opened items, `CaptureMatch`);
`CaptureMatchesUi.kt` = matches above the "+" box while typing,
`work/` (Morning, RainAlert, UpdateCheck), `update/` (self-update, `UpdateTrust`, `WhatsNew` from
CHANGELOG), `SettingsScreen.kt` (`SettingsPageScreen(SettingsPage)`: main page = theme + menu rows Le sezioni / L'app),
`AccountsUi.kt` + pure `AccountTiles.kt` (Account page: one row per account, bubble actions; rows live in SimUi/ShiftsUi/MailUi),
`UpdatesScreen.kt`, `adblock/`, `backup/`. `diag/` = registro per il debug, OFF by default (`AppSettings.diagLog`, `DiagLog.on`; `DiagLog` events + 15 s samples: battery temp, thermal, CPU per thread, UI fps, `pesante` = app stack of busy DefaultDispatcher/main threads; `DiagExo` player decoder/format; export in Impostazioni › Informazioni with own logcat): log new heavy things with `DiagLog.event`.

**Tests** `app/src/test/java/com/platinum20/dashboard/`: JVM/Robolectric, one `*Test.kt` per feature, class names
unique. Tours (`ScreenshotTour`, `YouTubeTour`, …) and `LiveChecks` run only with `-Ptour=true` / `-Plive=true`.

## Product rules (Antonio's: don't re-ask, don't undo)

- Everything native in-app: no external browser/app handoff, no service website shown in a WebView. Spotify audio
  only via the official Web Playback SDK. Never bypass paywalls.
- One look: Canvas components, no ElevatedCard, no FABs, no buttons in section headers (search = pull down,
  settings = gear on Home). One colored hero per page. No serif fonts. UI polish before new features.
- The Canvas row: left = time or icon, middle = name + at most one line, right = value or action.
- One color, one meaning: blue = now + actions, orange = attention, red = delete, rest ink.
- Every page answers one question. Each piece of info lives in one place. Settings = set-once things only.
  Old data says so, with refresh/re-login next to it. Subtitles fit on ONE line.
- Long press on anything with options opens the bubble with those options. Every bubble row has a one-line subtitle.
- "+" and voice never ask for the type. NO money/expense tracking anywhere (shift pay stays). NO parcel/package tracking (removed 2026-12-14; old `pacco:` note lines stripped on load).
- Month views show only the current month. Player: one source at a time, no sleep timer, no close button.
- Nav pill animation stays exactly as it is. Only the three springs.
- No tab bar: only Home + the "+"; Settings = gear on Home.
- Rejected, don't re-add: calendar fast scroll / day scrubber, hold+drag on the Calendar card, filter chips,
  home-screen widgets (all removed 2026-12-14), stories row in Media, auto diary ("La linea che ricorda"), YouTube Music, One UI ProgressStyle notification.
- GUIDE RULE: any change to something the Guida di Canvas explains (names, gestures, bubbles, signs) updates `notes/ExampleNotes.kt` in the SAME version and bumps `GUIDE_V2_KEY` (rename a page via `GuidePage.old`).
- Salva = bookmark (lands in Appunti); Mi piace = heart (stays in its section). The "Da fare" card/page is named "Appunti".
- Mockups for him: PRIMA vs DOPO side by side, rows stacked vertically, readable on a phone, in
  `/mnt/project-files/<topic>/`.

## Conventions

UI text and comments in Italian, short KDoc saying why. Stores = `object XxxStore` with StateFlow; pure logic in
separate functions so it can be unit-tested; new logic ships with a test. `TopLevelBar` screens need
`@OptIn(ExperimentalMaterial3Api::class)`. Never commit tokens or keys (public repo).

## Build and release (CI only)

- No local Gradle (sandbox can't reach dl.google.com). Verify by dispatching `.github/workflows/build.yml` on your
  branch (unit tests + assembleRelease, ~4 min; branch builds never release).
- Release = on main, `version.properties` with a version that has no GitHub release yet: bump `VERSION_NAME`
  (minor +1) and `VERSION_CODE` (+1), add `## <version>` at the top of `CHANGELOG.md` (bold title + Italian bullets
  for Antonio = release notes). Docs-only changes need no bump.
- Standing approval: push, build, squash-merge to main and release without asking, one small release per fix.
  Exception: while a design is still being iterated, don't publish until he says it's final.
- Parallel threads: right before merging, `git fetch origin main`, merge it, bump past the highest version among
  main, open PRs and active `claude/*` branches, then merge immediately.
- CI errors: GitHub MCP `get_job_logs` with `tail_lines` ~600, grep ` e: ` (Kotlin) or `FAILED` (tests). Runs:
  `curl https://api.github.com/repos/Platinum20/General-Dashboard/actions/runs?branch=<b>&per_page=3`.
- Look changes: check every theme × light/dark with `ThemeTour` (dispatch `screenshots.yml` with input `tests=*ThemeTour`).
- Visual check for risky changes: dispatch `screenshots.yml`; PNGs land on branch `screenshots` under
  `<branch>/<run>/`. In tours never use `performScrollToNode` (hangs), use `performScrollToIndex`.
- Other dispatch-only workflows: `verifica.yml`, `ytcheck.yml`, `logincheck.yml`, `bubblecheck.yml` (androidTest `BubbleShotsCheck`: real bubbles on an emulator, PNGs in `screenshots` under `bubble-check/<n>/`), `agendacheck.yml` (androidTest on real CalendarContract events, e.g. `ModificaEventoCheck`; PNGs under `agenda-check/<run>/`).
- Glass on a real emulator: `glasscheck.yml` (`GlassListCheck` list pages, `GlassDeviceCheck` MainActivity; PNGs in `screenshots` under `glass-check/<run>/`). Compose test rule freezes animations: `mainClock.advanceTimeBy` before a shot.
- The "+" bar with real touches (tap, hold, up, left): `plusbarcheck.yml` (androidTest `PlusBarCheck`, PNGs + log under `plus-check/<run>/`).
- Notes editor on a real emulator + real keyboard: `notecheck.yml` (androidTest `NoteEditorDeviceCheck`, type with `input text`,
  never `performTextInput`; inputs `only` = comma list of methods, `night` = dark mode); log + screenshots on branch `screenshots` under `note-check/<run>/`. If every test times out on
  `imeOpen`, the emulator keyboard didn't start: rerun.

## Sandbox gotchas

- `git push --delete` fails (proxy). Use `git fetch origin main && git merge --ff-only origin/main`.
- Maven Central 429 → repo1.maven.org. NewPipeExtractor (JitPack) pinned to the commit the NewPipe app uses:
  follow NewPipe's `gradle/libs.versions.toml`, never an older tag.
- Robolectric: guard GraphicsLayer with `nativeCanvas.isHardwareAccelerated`; don't wait on `Playback.now` across tests.
- Old backlog/UX notes live on the orphan branch `backlog` (mostly stale).
