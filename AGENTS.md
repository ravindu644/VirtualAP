# AGENTS.md

Instructions for AI coding agents working in this repository. Humans should read
[CONTRIBUTING.md](./CONTRIBUTING.md), which carries the inventory of what already exists
here. How the thing works is in
[Documentation/How-It-Works.md](./Documentation/How-It-Works.md).

## What this is

VirtualAP turns a rooted phone into a Wi-Fi access point. Two halves:

- `src/` is the engine, `virtualap`, a static C binary that runs as root and drives two
  more: `hostapd` and `dnsmasq`, built from the git submodules under `externals/` by
  `scripts/build-static.sh`. `make aarch64 armhf` builds `virtualap`. All three land in
  `backend/aarch64/` and `backend/armhf/`, which are gitignored.
- `Android/` is the Compose app that drives `virtualap` over a root shell.

The `prepareAssets` gradle task stages both arch trees into a generated assets root under
`Android/app/build/`, and the app deploys the matching arch to `/data/local/virtualap` on
first run and after every APK update, with a boot module for the root manager. There is no
chroot.

## Build

```
./scripts/build-static.sh    # from the repository root: both arches, needs Docker
./build.sh [release]         # from Android/: the APK, needs JDK 17 or newer, ANDROID_HOME and musl-cross gcc
```

Run the first before the first app build and again whenever `externals/` or the build scripts
change. The app build runs `make aarch64 armhf` itself, so `virtualap` always matches `src/`.
`prepareAssets` fails when `backend/<arch>/` lacks one of the three. `make check` runs the
tests. The version comes from `VAP_VERSION` in `src/include/virtualap.h`. Bump it with
`make bump NEW=x.y.z`, nowhere else. The build and CI details are in the Building section of
How-It-Works.md.

## Commits

- Sign off every commit: `git commit -s`.
- Never add a `Co-Authored-By:` trailer for an AI agent. Human co-authors are fine.
- Prefixes, matching the existing history:
  - `app:` for the Android app, with `app: fix:` and `app: refactor:` for those cases
  - `backend:` for the engine under `src/`, `fix:` for an engine bug fix
  - `scripts:` for the static binary build under `scripts/` and `externals/`, `ci:` for
    `.github/workflows/`, `docs:` for documentation
  - `fix(security):` for anything security related, either half
  - `VirtualAP: bump vX.Y.Z` for a version bump, and nothing else in that commit

`ap:`, `build:`, `ui:`, `feat:` and `refactor:` appear in older history. Do not use them for
new commits.

## Style

Four rules. They apply to code, comments, commit messages, and documentation.

**No em-dashes.** Use a comma, a full stop, or rewrite the sentence.

**No ASCII banner comments.** No rows of `-----`, no `=====`, no boxed section headers.

**Comments sound like a person.** Say why the code does something, or what breaks if it
does not. Skip comments that restate the line below them.

```sh
# Bad: bump the priority
PRIO_FROM_AP=7010

# Good: netd's own rules start at 10000, so 7010 wins before the VPN catch-all
PRIO_FROM_AP=7010
```

**Ten lines that work beat a hundred that do the same thing.** Delete before you add. A
smaller diff in the right place is the goal, not a smaller diff anywhere.

In the documents, every fact is stated once, on the page where a reader looks for it, and
the other pages link to it. The split is fixed: README.md says what, for whom and the steps;
under `Documentation/`, the user pages, in reading order, are Installation.md (getting it
installed and removed), Usage-Android-App.md (every screen, one `##` each, labels exactly as
`strings.xml` has them), Recipes.md (one goal each, bold numbered steps), Command-Line.md
(every `virtualap` command and option, from `vap_keys` and `print_usage`) and
Troubleshooting.md (symptom, cause, fix), chained by a `Previous: | Next:` footer;
How-It-Works.md holds every technical fact and sits outside that chain; this file holds the
rules for agents; CONTRIBUTING.md says how a human gets a change merged and holds the
inventory; DESIGN.md holds the UI values. User pages are for someone who just installed the
app: mechanism goes in How-It-Works.md and gets a link. DESIGN.md's tables stay, they are role
maps and sizes that do not work as prose; elsewhere a list or a paragraph. A docs change is
done when every relative link and anchor resolves, `grep -c '—'` finds none, every label and
option named matches the source, and a label or option renamed in code is renamed on its page
in the same commit. Screenshots live in `Documentation/resources/` with private values
blacked out: `scripts/screenshots/` takes them, `scripts/readme-hero/` renders the README hero from
them, and each script's `--help` or first lines say how. A UI change retakes what it changed.

## UI changes

Anything visual in `Android/` follows [DESIGN.md](./DESIGN.md). Colours, type, spacing, radii and
the action pill pattern are all specified there, and they were read out of the existing app rather
than invented, so following them is also the smallest diff.

If a rule genuinely does not fit your case, deviate, but leave a comment at the site saying what
the deviation buys and say it in the PR. An undocumented deviation is drift and the next
contributor will "fix" it. DESIGN.md's "Decided exceptions" section lists the deviations that
are decisions, do not "fix" those.

## Before you write it at all

Work down this list and stop at the first answer that holds.

1. Does this need to exist? A flag nobody asked for, a knob for a value that never changes,
   an interface with one implementation: skip it and say so in one line.
2. Does it already exist here? See "Reuse before you write" below. Grep first.
3. Does the platform already do it? musl's libc and the kernel's own interfaces (netlink,
   `/proc/sys`) on the engine; the Kotlin and Java stdlib and the Android framework on the
   app side. Mind `minSdk = 26`.
4. Does an installed dependency cover it? libsu, Compose, lifecycle, zxing, appcompat on
   the app side. Never add a new one for what a few lines can do.
5. Can it be one line? Then it is one line.
6. Only then write the smallest thing that works.

Two answers work? Take the higher one and move on.

The list shortens the solution, never the reading. Trace the flow the change touches before
you pick a rung. A small diff in the wrong place is a second bug, not a lazy fix. Same for
bug reports: a report names a symptom, so grep every caller before you edit. One guard in
the shared function is smaller than a guard in each caller, and it fixes the siblings the
report did not mention.

Never simplify away input validation at a trust boundary, a fail-closed check, error
handling that loses state, or anything the requester asked for by name.

## Reuse before you write

Grep the inventory in CONTRIBUTING.md, then the tree. These are choke points. Bypassing one
is a bug, not a shortcut.

- `Backend.quote()` in `Android/app/src/main/java/com/virtualap/app/util/Backend.kt` wraps
  every dynamic value that reaches a root shell. `APManager` is the only class that runs
  `virtualap`, and `Backend.startAp` is the only way to spell its path.
- `Hotspot` is the only caller of `APManager.start` and `APManager.stop`. It owns the
  starting/stopping phase, the command log, the running notification and the Quick Settings
  tile sync, so the screen and the tile always agree. `APConfig.isValid()` is the only
  start validation; the screen's button and the tile both ask it.
- `src/` is one folder per layer: `core`, `cli`, `net` (with `net/ipt/`), `radio`, `mode`,
  `monitor`, `cmd`, then `main.c`. A file includes only its own layer and the ones below it,
  in that order. Each folder has one public header, `src/include/<folder>/<folder>.h`, its
  prototypes grouped under a label naming the defining file; what only the folder's own
  files and the tests use goes in `src/<folder>/internal.h`, included as `"internal.h"`
  (tests take it by path). Everything else is `static`. Files run 200 to 800 lines: a new
  function goes into the file of its subsystem, and a new file is for a new subsystem or a
  file past 800. `net/ipt/` has a header of its own because on musl the kernel's netfilter
  headers and libc's networking headers cannot meet in one file. Code ported from
  Droidspaces and USB-Arsenal follows these rules; vendored code stays in `externals/`,
  untouched.
- Logging is `vap_log`, `vap_warn`, `vap_error` (`core/io`). They print to stdout, which
  the app streams into its log sheet with the `[WARN]` and `[ERROR]` tags it reads, and
  append a timestamped copy to `logs/ap.log`. The app never reads that file. A bare
  `printf` is invisible in the log, and anything on stderr is lost.
- Programs are run by `core/proc` (`run_quiet`, `run_detached`, `run_capture`, `run_shown`,
  `run_logged`, `run_lines`), never `popen` or `system`: Android has no `/bin/sh`, and each
  child gets `/dev/null` for stdin and a clean signal mask. Pid files go through its
  `pidfile_*` functions, which signal only a process running the expected program.
- The settings live in one table, `vap_keys` in `cli/options.c`: flag letter, `ap.conf`
  key, default, usage text. A new setting is a field in `struct vap_opts` and a row there,
  and a field in `APConfig`; parsing and the usage text follow. Every value goes through
  `opt_set`, which refuses line breaks. `ap.conf` is the app's: only `APManager.saveConfig`
  writes it, and only a config that passes `APConfig.isValid()`. The engine only reads it.
- The kernel is spoken to through `net/` (rtnetlink: `link` with the addresses and the
  neighbours, `route` with the policy rules and netd's tables, `ttl` with eBPF TC ingress;
  the `ip_tables` engine in `net/ipt/`: `ipt`, `ipt_rules`) and `radio/` (`driver`: nl80211
  and the wpa control socket). No module spawns `ip`, `iw` or `hostapd_cli`; `iptables` is
  spawned only as the TTL fix fallback (`ipt_ttl_*` in `net/ipt/ipt_rules`) when eBPF TC is
  unavailable.
- `upstream_resolve` (`net/route`) is the only place the upstream table is resolved.
  `radio/channel`, `ensure_5g_ir` included, is the only place band and channel policy lives:
  following the station's channel, the DFS fallback, the NO-IR country fix. Do not compare a
  channel number anywhere else. `ipv6_decide` (`mode/ipv6`) is the only place the clients'
  IPv6 is chosen; the start and the monitor both ask it.
- `Constants` holds every path and preference key on the app side, the engine's
  (`Constants.ENGINE`) included. `VirtualAPInstaller` deploys the binaries; it is not
  duplicated elsewhere.
- No text in Kotlin. Every string the app shows is in `res/values/strings.xml` or
  `plurals.xml`, read with `stringResource`, or `getString` outside composition, so Weblate
  can translate it. The rules are in [CONTRIBUTING.md](./CONTRIBUTING.md), Translations.

## Hard constraints

- The app targets `minSdk = 26`. Test on Android 8 behaviour before assuming an API exists.
- The engine is C11 (`gnu11`) on musl, single threaded: `setns` moves only the calling
  thread, and a netlink socket stays in the namespace it was opened in. It builds with no
  warnings under the Makefile's gcc set, which CI turns into errors.
- Binaries are fully static musl builds from the `externals/` submodules, both arches. Never
  a dynamically linked binary, never a prebuilt from elsewhere. A new tool is a new submodule
  plus a block in `scripts/build-in-container.sh`; `virtualap` is the one binary built from
  this repository's own `src/`, with musl-cross gcc and the root `Makefile`.
- No new dependency when an installed one covers it. The app already has libsu, Compose,
  lifecycle, zxing and appcompat.
- Samsung's Broadcom FullMAC driver is the floor for wireless assumptions, and MediaTek's
  gen4m the second; what each one lacks is in "The radio" in How-It-Works.md. A quirk fix
  that is not gated on runtime detection does not go in.
