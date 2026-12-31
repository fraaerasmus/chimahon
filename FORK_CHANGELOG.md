# Chimahon Custom: Fork Changelog

Living summary of what this fork changes relative to upstream
([sohilsayed/chimahon](https://github.com/sohilsayed/chimahon)). Per-build notes live on
[GitHub Releases](https://github.com/fraaerasmus/chimahon/releases). Upstream's own
changelog is `CHANGELOG.md` (kept as a byte-clean mirror).

## Changed

- Identity separation (2026-07-12, base: upstream v2.2.0): app id
  `app.chimahon.custom`, app name "Chimahon Custom", in-app updater and About/GitHub
  links point at `fraaerasmus/chimahon`. Installs alongside upstream Chimahon.
- Builds signed with our own keystore (CI secrets), not upstream's.
- CI: the `client_secrets.json` step in `release.yml` / `build_pull_request.yml`
  tolerates a missing `GOOGLE_CLIENT_SECRETS_JSON` secret (upstream requires it;
  Google-account features are simply disabled in builds without it).
- YouTube extension navigation (2026-07-18): minimizes with in-process browser
  history retained, provides separate back, forward, and explicit session-exit
  controls, and defaults fresh signed-in sessions to Watch history with a configurable
  Home start page and signed-out fallback.
- French dictionary lookup (2026-07-18): scans from word starts and across phrases,
  handles elisions such as `l'homme`, ranks lemma definitions first, highlights the
  full matched selection, and formats Yomitan deinflection glossaries consistently
  across novel, manga/OCR, subtitle, recursive-popup, Process Text, and Dictionary-tab
  lookups. After the v2.3.2 merge (2026-08-13) this composes with upstream's
  per-language scan resolution: French keeps the phrase-aware scanner, other
  space-delimited languages use upstream's whole-word expansion.
- Player asset self-heal (2026-08-13): re-copies bundled mpv assets (`cacert.pem`,
  `subfont.ttf`) when the existing copy is unreadable, not just when sizes differ;
  an unreadable `cacert.pem` makes every TLS stream fail.
- Shared YouTube links (2026-08-13): plain VIEW/share intents carrying a YouTube URL
  route through the in-app YouTube pipeline instead of handing watch pages to mpv.
- Player long-press gesture (2026-08-16): new Player > Gestures setting to choose
  between the screenshot sheet (default) and YouTube-style hold-for-2x playback
  speed; speed is restored on release. After the v2.3.4 merge (2026-09-01) it sits
  alongside upstream's Anikku-aligned Gestures screen: upstream's "Disable long-press
  screenshot" toggle still applies, but only while the long-press action is set to
  Screenshot.
- KOReader progress sync (2026-09-01): new Settings > Data and storage > Novel
  KOReader Sync page pairs the novel reader with a kosync server, alongside the
  existing Drive sync. Books are identified by KOReader's partial MD5 over the packed
  EPUB, so the same file on a Kobo matches without changing any setting there. Pull on
  open and on resume applies a newer remote position, taking the chapter from the
  XPointer's DocFragment index and the paragraph from resolving the element path
  against the chapter XHTML, with percentage as the fallback. Push on close sends a
  crengine XPointer that always resolves, since KOReader applies a reflowable pull with
  no percentage fallback and an unresolvable pointer sends the device to page 1.
- OPDS catalog import (2026-09-01): the novel library's add button now offers OPDS
  catalogs as well as the file picker. Saved catalogs carry optional Basic-auth
  credentials, and browsing supports navigation and acquisition feeds, OpenSearch
  templates, and rel=next paging. Every href is resolved against the feed URL, honouring
  xml:base, because calibre's content server emits root-relative links. Downloads are
  streamed to a temp file and imported without repacking.
- Imported EPUBs keep their source bytes (2026-09-01): the importer now stores the
  packed EPUB verbatim beside the extracted tree. It previously kept only the extracted
  files, with images re-encoded to WebP, so there were no original bytes to identify a
  document by. Books imported before this change do not sync until they are re-imported.

- OPDS for manga (2026-09-07): Browse > Sources > add now offers "OPDS", which opens the
  same saved catalogs in comic mode. CBZ/CBR acquisition links (calibre's
  `application/x-cbz` / `x-cbr` and the `vnd.comicbook` types) are downloaded byte-exact and
  saved as `local/<series>/<title>.<ext>` for the local source, then the series is refreshed
  so the chapter appears at once. The series folder is the entry's series metadata when the
  feed has it (calibre writes `SERIES: name [index]` into the entry content) and otherwise
  the title with its trailing volume/chapter marker stripped, so calibre-style
  "Title, Vol. N" entries do not become one folder per volume. When an entry offers both CBR
  and CBZ (calibre lists formats alphabetically) the CBZ is taken, since only a CBZ can carry
  the server's `.mokuro` entry.
- KOReader sync for manga (2026-09-07): the kosync page also syncs CBZ chapters in the local
  source and in downloads, with a "Sync manga chapters" toggle. A chapter is identified by
  KOReader's partial MD5 of the archive file, so the same download from one OPDS catalog
  matches on a Kobo. Progress goes over the wire the way KOReader sends it for documents
  with pages: the 1-based page number as the progress value plus page / page count. Pull
  happens when a chapter opens and on returning to the reader, and applies a remote position
  newer than the last local page turn; push happens when a chapter is left or the reader is
  paused. Pulls are capped at four seconds so an unreachable server does not hold the reader.

- Server upload of downloaded chapters (2026-09-07): a series' three-dot menu gains "Upload
  to server". While on, every downloaded chapter stored as a single CBZ is PUT over WebDAV
  to `<WebDAV URL>/<upload folder>/<series>/<series>, Ch. NNN.cbz` (MKCOL first, skipped when
  the server already has the same size), and each new download follows as it completes.
  The upload reuses the WebDAV sync URL, username and password; the upload folder is a new
  setting under Data and storage > Server upload (default `manga`). After an upload the app
  polls for `<stem>.mokuro` beside the archive, first after two minutes and then doubling,
  giving up after six hours, and stores it as the reader's sibling sidecar so OCR text is
  available without re-downloading. Downloaded ComicInfo.xml now carries `LanguageISO` from
  the source language so the server's OCR sweep knows which engine to use. Turning the toggle
  on first creates the upload folder on the server and reports the outcome, the progress
  notification names the chapter and count, and a job that fails every attempt raises an
  error notification with the series and the last reason.
- OCR lookup respects line breaks (2026-09-08): for space-delimited languages the tap
  lookup in the manga reader and the video OCR overlay no longer runs into the previous or
  next OCR line. Block text joins lines without a separator, so tapping the first word of a
  line used to look up the previous line's last word glued to it. CJK lookups still scan
  across lines.
- Sentence audio from authenticated streams (2026-09-14): Anki cards mined from a
  Jellyfin (or Emby/Plex) video no longer fail with "The selected video source could not
  be read for sentence audio". The sentence-audio resolver refused any remote URL whose
  query carried a credential-looking parameter (`api_key`, `token`, `Signature`, ...) and
  refused the whole input when a source header was not on its allow-list. Jellyfin
  authenticates its stream URLs with `api_key`, so every card lost its audio. The URL is
  already what mpv plays and what frame/scene capture hands to FFmpeg, and the diagnostic
  journal redacts those values, so the query check is gone; headers are now filtered to
  the allow-list instead of being fatal, and the list includes `Authorization`, `Cookie`
  and the Emby/Plex token headers.
- Upstream v2.4.1 merge (2026-09-14): upstream moved the novel reader out of the `chimahon`
  module into `app` (`chimahon.novel`), made the novel library, reader and history DB-first,
  and removed the ttu/Drive sync. KOReader sync was re-threaded onto that: the code now lives
  in `app/src/main/java/chimahon/novel/kosync`, and for registered novels the position is read
  from and written to the novel chapter and history rows (the `bookmark.json` sidecar only
  serves unregistered books). The pull runs before the reader reads its resume rows on open
  and again when the reader returns from a stop; the push runs on stop, after the rows are
  flushed. Upstream now keeps the original EPUB bytes itself (`<folder>.epub`, or `book.epub`
  in the extraction cache), so the fork's `source.epub` copy is gone and kosync recognises all
  three names. OPDS novel downloads go through the same import path as the file picker, so the
  book is registered in the DB like any other import. The "Novel TTU Sync" settings entry is
  gone with upstream's removal; the Novels group holds KOReader Sync alone.
- Vendored FlexibleAdapter (2026-09-14): JitPack purged
  `com.github.arkon.FlexibleAdapter:flexible-adapter:c8013533` after its source repository went
  private, which broke every release build. The AAR and POM Gradle had cached now live in
  `local-maven/`, listed first in `settings.gradle.kts`, so the catalog coordinate stays
  upstream's. Drop it once upstream moves off the JitPack coordinate.
- Player media session reports playing/paused (2026-09-19): the anime player's
  `MediaSession` was created with an actions-only `PlaybackState` that was never updated,
  so outside observers (`MediaController.getPlaybackState`, e.g. a NotificationListener) saw
  state NONE for the whole video. The mpv `pause` observer now publishes `STATE_PLAYING` /
  `STATE_PAUSED`, ahead of the exit guard so the pause on backgrounding is reported too.
  `onDestroy` publishes `STATE_STOPPED` right before releasing the session, so observers
  see playback end instead of a last state stuck on PLAYING.
- Jellyfin playback reporting (2026-09-19): streams from the Jellyfin extension were invisible
  to the server (no session, no now-playing), because nothing called `/Sessions/Playing*`.
  `JellyfinPlaybackReporter` recognises such a stream from the video itself (a `MediaBrowser`
  `Authorization` header plus a `/Videos/{id}/` url), then reports start, pause/resume, a 10s
  progress check-in and stop, reusing that header so the session matches the extension's
  device and token. No settings; other sources, downloads, casting and the external player
  are untouched. Side effect, same as any Jellyfin client: the server now stores the resume
  position and marks items played near the end.
- Upstream v2.4.5 merge (2026-09-19): upstream brought back TTU sync, so the Novels group
  under Data and storage holds both "Novel TTU Sync" and "KOReader Sync" again, and on
  open the reader runs the TTU import and then the KOReader pull before it seeds the resume
  position. Upstream moved the Browse "+" import dialog into a shared
  `LocalMangaImportHost.kt` (also used by the new manga library add button); the fork's
  "OPDS" button is now an optional `onOpds` callback on `LocalMangaImportDialogs`, passed
  only from Browse > Sources. Upstream dropped the `DropdownMenu` import from
  `NovelLibraryScreen.kt` without a conflict while the fork's add menu still uses it; the
  import is restored.
- Player gestures and subtitle list (2026-09-27):
  - Vertical swipe chooser: "Subtitle swipe controls" used to switch off the volume and
    brightness swipes. Player > Gestures gains "Vertical swipe" under that switch, choosing
    between "Replay line / hide subtitles" (default, as before) and "Volume and brightness".
    Horizontal swipes keep moving between subtitle lines either way.
  - Gestures while locked: Player > Player > "Allow gestures while locked" (default off)
    keeps swipes, double tap and long press working while the controls are locked. The
    buttons stay hidden and a single tap still reveals the unlock button.
  - Double tap on the subtitle line: the subtitle layer claimed every touch on its box, so a
    double tap there did nothing. It now only claims touches that land on a word (lookup
    stays instant); the rest of the line, and the whole secondary subtitle line, fall
    through to the player gestures via `sharePointerInputWithSiblings`.
  - Subtitle side list: the active line was centred against the viewport height while item
    offsets start after the top content padding, which parked it half below the bottom edge
    and made each new line snap up and slide back. It is now centred with the viewport
    offsets, follows the cue id (so it keeps following once the history is capped at 120
    lines), and holds still between lines instead of jumping to the end of the list.
- Upstream v2.4.6 merge (2026-09-27): three conflicts, all unions. `PlayerActivity`'s
  `fileLoaded()` runs the Jellyfin reporter and then upstream's new Discord presence update.
  Upstream deleted `SurfacePlaybackLoadGateTest` because its copy no longer compiled against
  the `(url, options)` callback; the fork's copy already follows that callback and stays, so
  the file is fork-only from here on.
- Subtitle position past 100 no longer crashes (2026-09-27): upstream v2.4.6 maps positions
  above 100 (the slider goes to 150) to a negative bottom padding, which Compose rejects
  with "Padding must be non-negative" as soon as a subtitle is drawn. The fork clamps the
  padding at zero and moves the line down by the same amount with an offset. Drop this once
  upstream stops passing a negative padding.
- Selectable subtitle list (2026-09-27): long press a line in the player's subtitle side
  list to select text and get the system text menu: Copy, Select all, apps that handle
  selected text (Translate, this app's dictionary lookup) and the system's smart actions.
  It is Compose's `SelectionContainer`, so items a phone maker builds into its own text
  widget (Share, Samsung's Translate) are not in it; native `TextView` rows would be the
  way to get those. A tap still seeks to the line; the row no longer uses `clickable`,
  which claimed the touch and fired on release after a long hold.
- Seek swipe sensitivity (2026-09-27): Player > Gestures > "Seek swipe sensitivity" sets how
  far a horizontal swipe seeks, from 10% to 300% of the stock distance in steps of 10%
  (default 100%, the stock 0.15 seconds per pixel). It applies to the horizontal seek
  gesture, so it is greyed out while that gesture is off or "Subtitle swipe controls"
  replaces it.
- Lookup with the subtitle list open (2026-09-27): upstream blocks the subtitle dictionary
  popup while any panel, sheet or dialog is showing. The subtitle side list is now exempt,
  so tapping a word in the on-screen subtitle looks it up with the list open. Other panels,
  sheets and dialogs still block it.
- Player key bindings (2026-09-29): Player > "Key bindings" sets what each gamepad button
  and keyboard key does in the player. Upstream hardcodes a handful of keys, ignores gamepad
  buttons, and only sees a key when no view holds focus, so Space did not pause on a real
  device.
  - A binding is one key, a key with Ctrl, Alt or Shift, a long press, or a combination
    (one key pressed while another is held). It is set by pressing the key in the dialog.
  - Actions: play or pause, seek by a number of seconds, volume, previous, next and replay
    subtitle, show or hide subtitles, next subtitle track (primary and secondary), back,
    and any mpv command written as in input.conf.
  - Defaults: Space and gamepad A pause, Left and Right seek 5 seconds, Up and Down change
    the volume, L1 and R1 move between subtitles, Y replays one, Select hides them, L2 and
    R2 cycle the primary and secondary subtitle track, B goes back. Up and Down used to
    reach mpv, which seeks a minute; delete those two bindings to get that back.
  - A key with no binding goes where it went before, so mpv and input.conf keep working.
    While a sheet, panel or dialog is open only a key bound to back is taken.
  - A key that has a long press, or that a combination holds, runs its plain binding when
    it is let go instead of when it is pressed, since only then is it known which was meant.
  - Upstream's swapped Left and Right in `PlayerActivity.onKeyDown` are left as they are.
    The default bindings take both keys first, so the swap only shows if they are deleted.
- Looking words up with keys (2026-09-29): a subtitle word can be looked up, the popup read
  and a card added without touching the screen.
  - "Pick a subtitle word" (gamepad X or Enter) pauses and highlights the first word of the
    subtitle on screen. Left and Right move word by word. A or Enter opens the dictionary
    popup on the word, and Left and Right then move the popup to the next word.
  - In the popup Up and Down change entry, L1 and R1 scroll, Y plays the word's audio and X
    adds the entry to Anki. B or Escape closes it and playback carries on, unless the player
    was paused before the word was picked.
  - Words end where the dictionary's best match ends, which is what a tap on the same
    character looks up, so the cursor and the popup highlight the same text. A spot the
    dictionary does not know is one character in Japanese or Chinese and a whole word in a
    spaced language.
  - These keys are a second set, "While looking a word up", under Player > "Key bindings".
    It applies while a word is picked or the popup is open, including one opened by a tap.
  - Someone who changed their player bindings before this build has to add "Pick a
    subtitle word" themselves, as saved bindings are never rewritten.
  - The popup keys act on the entry nearest the top of the popup, as the popup's own arrows
    do. A last entry too short to scroll to the top cannot be reached with them.
- Key bindings listed by action (2026-09-29): Player > "Key bindings" now lists what can be
  done, under Playback, Subtitles, Look up a word, Dictionary popup and Other, with each
  action's keys drawn as key caps and "Not set" where there is none. Tapping an action opens
  its keys: press a key to add one, a chip makes it a long press, and nothing is kept until
  Save. A seek's seconds are edited there too. The four directions show as arrows, and a
  gamepad button carries a gamepad mark so its A is told from the A key.
- Arrows in a tapped popup (2026-09-29): Left and Right did nothing in a dictionary popup
  opened by a tap, since they move a cursor and a tap made none; they now start on the tapped
  word. Left at the first word, or Right at the last, closed the popup by asking for the word
  it already showed; it now stays open. Keys go to a second popup opened from inside the
  first, when the recursive lookup mode is "popup". A cursor left behind by playback resumed
  with a touch is dropped, so the arrows seek again.
- Volume keys take a size (2026-09-29): a key bound to the volume now moves it by a chosen
  number of the phone's volume steps, the way a seek takes seconds. "Volume up" and "Volume
  down" became one "Volume" action with a step count, negative for down; bindings saved with
  the old two read as one step each. Playback gains "Add a volume change" next to "Add a seek".
- One row per action (2026-09-30): the key bindings list no longer splits a seek or a volume
  change into a row per number, and the "Add a seek", "Add a volume change" and "Add an mpv
  command" rows are gone. Each action is one row, and a key that takes a number carries it on
  its cap ("← -5 s") and in the dialog. Brightness is a new such action: a key moves the
  player window's brightness by a count of 5% steps, negative to dim.
- Previous and next as one action with a step (2026-09-30): "Previous subtitle" and "Next
  subtitle" are one "Subtitle line" row whose keys carry -1 or +1, and the same for the two
  subtitle track rows, "Word", "Entry" and "Scroll" in the popup. A step of 2 or 3 works
  too. L2 and R2 still step the subtitle tracks forward, and holding them now steps back.
  Keys saved with the old names read as a step of one, so nothing changes until edited.
- Inflected words find their lemma (2026-10-01): in the popup, a form the rules cannot
  undo now also shows the word its "form of" entry points at, instead of only that entry.
  A rule for one part of speech no longer lands on an entry of another, and entries
  matched at the same length are ordered by fewest rule steps, exact headword, then
  frequency. Applies to every language deinflected in Kotlin. The looked-up form's own
  "form of" entry now sits right after its lemma instead of below every shorter match:
  the longest match leads, and the lemma-first rule only orders entries of equal length.
- Secondary subtitle on Anki cards (2026-10-01): a `{secondary-subtitle}` marker fills a
  field with the secondary subtitle line on screen when a word is looked up in the player.

- YouTube videos with dubbed audio tracks have sound (2026-10-04): release builds shrank
  away a protobuf message NewPipe uses to read each track's language tags, so any video
  carrying more than one audio track (an original plus YouTube dubs) lost all of its audio
  streams and played silent. A keep rule for protobuf-javalite messages fixes it. The
  resolver also now attaches one audio stream per language (original first, dubs marked)
  and one subtitle format instead of every itag and three formats, and the player selects
  the first audio track as soon as it opens, so audio no longer starts seconds after the
  video. Audio with no preferred language takes the source's first track instead of the
  device language, so an English device gets the original rather than the auto-dub.
- YouTube "Prefer reliable playback over highest audio quality" (2026-10-04): on by
  default in the YouTube settings. Resuming a video part-way seeks the external audio
  stream, and on a throttled connection that seek took 57 s in the Opus/WebM stream while
  the same seek in the AAC/MP4 stream took under a second (same video, same phone). On, the
  AAC stream is used unless only the 48 kbps tier exists; off, the best bitrate wins.
- YouTube captions and dictionary profile (2026-10-04): manually written captions are
  listed before auto-generated ones, which are now labelled "(auto-generated)", so a
  preferred subtitle language picks the uploader's captions when they exist. The YouTube
  settings gain a "Dictionary profile" choice for the whole source (the generic source
  settings screen that holds this picker is not reachable for the built-in extension); a
  profile set on a channel still takes priority.
- YouTube watch history sync (2026-10-05, off by default): the in-app browser intercepts
  every video tap before YouTube sees it, so the signed-in account never learned what was
  watched and its recommendations had nothing to go on. With "Sync watch history to
  YouTube" on, the player reports playback the way the official players do (a start ping,
  then the position every 10 s and on stop) using the browser session's cookies. Best
  effort against undocumented endpoints; failures are logged and ignored.
- Playback log switch (2026-10-05): Player > Advanced > "Write a playback log" saves mpv's
  detailed log to the app's external files folder, so a playback problem can be diagnosed
  without editing mpv.conf. Off by default.
- YouTube stream selection in its own file (2026-10-05): the rules for which audio and
  subtitle streams reach the player moved out of the resolver into `YouTubeStreamSelection`,
  pure functions with their own tests. No behaviour change.
- KOReader sync no longer holds the reader on a dead server (2026-10-06): a pull now gives
  up after 3 s connecting and 4 s reading. It used the same 10 s and 15 s as a push, so
  with the server unreachable a book or chapter sat on the syncing screen for up to 25 s.
  The 4 s cap on the manga side never applied, because the blocking request ignored it.
- KOReader sync sign-out (2026-10-06): the sync page shows a Sign out button once a login is
  stored. It removes the server, username and stored key and keeps the device id.
- Screen lookup respects OCR lines (2026-10-06): the 2026-09 line-break fix for
  space-delimited languages reached the reader and the video overlay but missed the
  screen-lookup overlay. A tap there no longer pulls in the last word of the line above.
- Long-press settings (2026-10-06): "Disable long-press screenshot" is greyed out while the
  long-press action is hold for 2x, where it never had an effect.
- YouTube history sync hardening (2026-10-06): the reporter's state is confined to one
  thread, and a cancelled request cancels its caller instead of being logged as a failure.
- State files survive a crash mid-save (2026-10-06): `kosync.json`, `kosync_manga.json` and
  `opds_catalogs.json` are written to a temporary file and renamed into place.
- Checks on push (2026-10-06): a fork-owned `custom_checks.yml` runs the unit tests and the
  JavaScript lookup tests on every push to `chimahon-custom`. Before this nothing in CI
  tested a push, and the JavaScript tests ran nowhere. `spotlessCheck` is not part of it
  because it fails on upstream's own code.
- Fork code moved out of upstream files (2026-10-06): no behaviour change, but the next
  upstream merge has far less to collide with. Fork lines inside upstream files went from
  about 2,080 to about 1,000, upstream lines the fork deletes from 338 to 195, and eleven
  upstream files are identical to upstream again. Every remaining fork line in an upstream
  file sits inside a `// Custom -->` fence; 435 did not before. Upstream uses
  `// Chimahon -->` for its own additions, so the fork's fences were renamed to tell the two
  apart. Fork strings moved from the tail of upstream's `strings.xml`, where every upstream
  addition conflicted, into `strings_custom.xml`. `FORK_OVERVIEW.md` describes the layout,
  the techniques and the blocks that replace upstream code, and
  `.github/scripts/custom_fence_audit.py` checks the fences on every push.
- Dictionary tab matches the popup (2026-10-06): for every language but Japanese the
  Dictionary tab now runs the popup's lookup. A typed inflected form shows its lemma, a rule
  for one part of speech no longer lands on an entry of another, and results come in the
  popup's order, up to 50 of them. The tab used to deinflect the whole query and rank nothing.
- Elided French words are looked up once (2026-10-06): upstream's French preprocessing strips
  `l'`, `d'`, `qu'` and the rest itself since v2.3.2, so the fork's own stripping looked every
  elided word up a second time. It is gone; the highlight still covers the whole `l'homme`.
- KOReader sync waits 4 seconds at most (2026-10-06): both readers give the server 4 seconds
  before a book or chapter opens without it. The novel reader allowed 7. The manga reader's
  4 second cap now takes effect, because the request can be cancelled. Leaving the OPDS
  browser cancels a download in progress and removes its partial file.
- Server errors in plain words (2026-10-06): KOReader sync, OPDS and server upload report
  "Server not found", "Could not connect to the server" or "The server did not respond in
  time" instead of the exception's text.
- KOReader sync and OPDS settings moved (2026-10-06): both are kept in the app's preference
  store now. The old `kosync-settings` file, including the device id the server knows this
  install by, and `opds_catalogs.json` are taken over on first use. The kosync key and the
  catalogs are private settings, so a backup includes them only when private settings are
  included; the device id never goes into a backup. The address and username fields of both
  login forms no longer autocorrect or capitalise.
- Key bindings apply at once (2026-10-06): a binding edited while the player sits in picture
  in picture works when the player comes back, without reopening the video.
- YouTube start page loads once (2026-10-06): a fresh browser set to open on Watch history
  checks the sign-in cookie first and opens Home directly when nobody is signed in. It used
  to load the history page, ask it whether anyone was signed in, and then load Home.
- Shared plumbing (2026-10-06): no behaviour change beyond the entries above. KOReader sync,
  OPDS and server upload share one HTTP client; the novel and manga sync share one
  `KosyncSession`; a player key action is declared once in `KeyAction`; the fork's gesture
  options live in fork classes, which makes `GesturePreferences` and `PlayerPreferences`
  identical to upstream again; the three OCR tap sites share one helper. `FORK_OVERVIEW.md`
  gains "Shared pieces", a table of what to reuse before writing another client, store or
  login form, and how to add a key action, a gesture option or a YouTube option. Unit tests
  went from 638 to 663, with the kosync pull and push rules covered for the first time.

- Upstream v2.5.0 merge (2026-11-16): eight conflicts. Upstream now draws player subtitles
  with mpv and looks words up from mpv's `sub-text-geometry`, which replaces the Compose
  subtitle layer the fork's player lookup hooked into. Re-threaded onto it
  (`NativeSubtitleLookup`): subtitle lookups still start at the beginning of the tapped word,
  the subtitle side list still allows lookups, the key word cursor reads its line and draws
  its highlight from mpv's geometry and opens the popup through upstream's tap handler, and
  `{secondary-subtitle}` comes from mpv's `secondary-sub-text`. Upstream added its own OPDS
  novel source in `chimahon.novel.opds` with classes named like the fork's, so the fork's
  OPDS (comics, LAN catalogs, KOReader ids) moved to `chimahon.custom.opds`; both are
  available. Upstream moved `lookupWithSearchResolution` into `DictionaryRepository`, so the
  fork no longer widens it. Upstream's Korean analyzer runs through the fork's
  `GenericLookup` branch like every other deinflector.
- Upstream v2.5.6 merge (2026-12-08): nine conflicts. Upstream's long press can now toggle
  the controls; that check runs first and the fork's long-press choice (double speed or
  screenshot) follows it. Upstream's subtitle lookup dismisses through the tap handler
  instead of a full-screen click layer; the key word cursor and its highlight are threaded
  onto that. Upstream's Yomitan non-lemma resolution sits after the fork's `GenericLookup`
  branch, which already follows form-of entries to their lemma. OCR taps on the screen
  overlay keep starting at the word start and use upstream's per-line anchor.
- Upstream v2.6.1 merge (2026-12-31): eleven conflicts. Upstream removed the WebView novel
  reader and dictionary renderer, so what the fork did in their scripts moved to the native
  ones: French lookups in novels and inside the popup start at the word start (`aujourd'hui`,
  `peut-être`), "form of" glossary entries stay readable, and the player's popup keys (entry,
  scroll, word audio, add card) drive the native popup. Local EPUBs are now one database row
  per volume, and KOReader sync reads and writes that row, for each volume of a series
  separately. Going back in a book is now sent to KOReader too; the reader's stored count only
  ever grows, and the sync used to compare that. Upstream's desktop port came after v2.6.1 and
  is not included.

## Dropped (superseded by upstream)

- Player sentence audio mining (2026-07-18, dropped 2026-08-13): upstream v2.3.1/v2.3.2
  ship a full sentence-audio pipeline with external-track selection and AAC transcode.
- mpv config edit handling (2026-07-12, dropped 2026-08-13): upstream now persists
  mpv.conf and input.conf edits via preferences and resolves the config directory with
  a safe fallback, covering our earlier fix.
- Vendored FlexibleAdapter (2026-09-14, dropped 2026-11-16): upstream v2.5.0 moved to
  `eu.davidea:flexible-adapter:5.1.0` from Maven Central, so `local-maven/` is gone.
- Subtitle position past 100 (2026-09-27, dropped 2026-11-16) and touches on the subtitle
  line falling through to the gestures (dropped 2026-11-16): upstream v2.5.0 no longer draws
  the subtitles in Compose. mpv applies the position itself, and upstream's gesture handler
  only takes a touch for a lookup when it lands on a character.
- Sentence audio from authenticated stream URLs (dropped 2026-12-08): upstream v2.5.6 mines
  sentence audio from the stream mpv is playing and forwards the source's headers without
  validating the URL, so Jellyfin `api_key` queries and extra auth headers work without the
  fork's carve-outs (`SentenceAudioInput` is gone).
- Subtitle side list centring, following and selectable text (dropped 2026-12-08): upstream
  v2.5.6 rebuilt the list. It centres with the viewport offsets, follows the active or
  nearest line and stops following while you scroll, and a long press on a line looks the
  word up (or copies the line) with a copy button on the active row. The fork's
  `SelectionContainer` would fight that long press, so the system text menu on the list is
  gone.
- French recursive lookups in the OCR popup (dropped 2026-12-08): upstream v2.5.6 cleans
  recursive queries per script and keeps Latin-script words, apostrophes inside a word
  included, which covers the fork's French carve-out.
