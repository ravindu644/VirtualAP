---
version: alpha
name: VirtualAP
description: The visual language of the VirtualAP Android app, shared with its sibling Droidspaces. Calm Material 3 Expressive in the manner of Android's own Settings app. One screen of segmented rows that says what the access point is doing, real Material buttons, no outlines but a text field's, colour always from the theme.
colors:
  primary: "#2D6A45"
  on-primary: "#FFFFFF"
  primary-container: "#B0F1C2"
  on-primary-container: "#00210F"
  secondary-container: "#D1E8D4"
  on-secondary-container: "#0D1F13"
  tertiary-container: "#BEEAF7"
  on-tertiary-container: "#001F26"
  warning-container: "#FFDF9E"
  on-warning-container: "#261A00"
  warning: "#7A5900"
  error: "#B3261E"
  on-error: "#FFFFFF"
  error-container: "#F9DEDC"
  on-error-container: "#410E0B"
  background: "#EAEFE8"
  surface-container: "#FFFFFF"
  surface-container-high: "#E5EAE2"
  surface-container-highest: "#DFE4DD"
  on-surface: "#181D19"
  on-surface-variant: "#414942"
  outline: "#717971"
  dark-primary: "#95D5A8"
  dark-on-primary: "#00391D"
  dark-primary-container: "#0F512F"
  dark-on-primary-container: "#B0F1C2"
  dark-secondary-container: "#384B3D"
  dark-on-secondary-container: "#D1E8D4"
  dark-tertiary-container: "#214C57"
  dark-on-tertiary-container: "#BEEAF7"
  dark-warning-container: "#5D4200"
  dark-on-warning-container: "#FFDF9E"
  dark-warning: "#FFDF9E"
  dark-error: "#F2B8B5"
  dark-on-error: "#601410"
  dark-error-container: "#8C1D18"
  dark-on-error-container: "#F9DEDC"
  dark-background: "#0F1511"
  dark-surface-container: "#1C211C"
  dark-surface-container-high: "#262B27"
  dark-surface-container-highest: "#313631"
  dark-on-surface: "#DFE4DD"
  dark-on-surface-variant: "#C0C9BF"
  dark-outline: "#8B938A"
  amoled-background: "#000000"
  amoled-surface-container: "#181D19"
  amoled-surface-container-high: "#262B27"
  amoled-surface-container-highest: "#313631"
typography:
  headline-medium:
    fontFamily: Google Sans Flex
    fontSize: 28px
    fontWeight: 500
    lineHeight: 36px
    letterSpacing: 0px
  title-large:
    fontFamily: Google Sans Flex
    fontSize: 22px
    fontWeight: 500
    lineHeight: 28px
    letterSpacing: 0px
  title-medium:
    fontFamily: Google Sans Flex
    fontSize: 16px
    fontWeight: 500
    lineHeight: 24px
    letterSpacing: 0px
  title-small:
    fontFamily: Google Sans Flex
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0px
  body-large:
    fontFamily: Google Sans Flex
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-medium:
    fontFamily: Google Sans Flex
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  body-small:
    fontFamily: Google Sans Flex
    fontSize: 12px
    fontWeight: 400
    lineHeight: 16px
    letterSpacing: 0px
  label-large:
    fontFamily: Google Sans Flex
    fontSize: 14px
    fontWeight: 500
    lineHeight: 20px
    letterSpacing: 0px
  mono-large:
    fontFamily: JetBrains Mono
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  mono-medium:
    fontFamily: JetBrains Mono
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  mono-small:
    fontFamily: JetBrains Mono
    fontSize: 12px
    fontWeight: 400
    lineHeight: 16px
    letterSpacing: 0px
rounded:
  extra-small: 4px
  medium: 12px
  large: 16px
  large-increased: 20px
  extra-large: 28px
  full: 9999px
spacing:
  gap: 2px
  xs: 4px
  sm: 8px
  md: 12px
  lg: 16px
  xl: 20px
  xxl: 24px
  xxxl: 32px
  gutter: 16px
  gutter-setup: 24px
  gutter-compact: 8px
  touch: 48px
  row: 56px
  row-two-line: 72px
  leading: 40px
  text-start: 72px
motion:
  fast:
    duration: 150ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  medium:
    duration: 200ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  slow:
    duration: 300ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  blink:
    duration: 1400ms
    timingFunction: cubic-bezier(0.4, 0, 0.2, 1)
components:
  screen:
    backgroundColor: "{colors.background}"
    textColor: "{colors.on-surface}"
    typography: "{typography.title-large}"
  row:
    backgroundColor: "{colors.surface-container}"
    textColor: "{colors.on-surface}"
    typography: "{typography.title-medium}"
    rounded: "{rounded.extra-small}"
    height: 72px
    padding: 12px 16px
  row-supporting:
    backgroundColor: "{colors.surface-container}"
    textColor: "{colors.on-surface-variant}"
    typography: "{typography.body-medium}"
  group:
    rounded: "{rounded.large-increased}"
  section-label:
    backgroundColor: "{colors.background}"
    textColor: "{colors.primary}"
    typography: "{typography.title-small}"
  row-icon:
    backgroundColor: "{colors.secondary-container}"
    textColor: "{colors.on-secondary-container}"
    rounded: "{rounded.full}"
    size: 40px
  status-icon-running:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.on-primary}"
    rounded: "{rounded.medium}"
    size: 40px
  status-icon-stopped:
    backgroundColor: "{colors.surface-container-highest}"
    textColor: "{colors.on-surface-variant}"
    rounded: "{rounded.full}"
    size: 40px
  status-icon-changing:
    backgroundColor: "{colors.secondary-container}"
    textColor: "{colors.on-secondary-container}"
    rounded: "{rounded.full}"
    size: 40px
  status-icon-failed:
    backgroundColor: "{colors.error-container}"
    textColor: "{colors.on-error-container}"
    rounded: "{rounded.full}"
    size: 40px
  log-button-live:
    backgroundColor: "{colors.secondary-container}"
    textColor: "{colors.on-secondary-container}"
    rounded: "{rounded.full}"
    size: 40px
  log-button-failed:
    backgroundColor: "{colors.error-container}"
    textColor: "{colors.on-error-container}"
    rounded: "{rounded.full}"
    size: 40px
  bottom-action:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.on-primary}"
    typography: "{typography.label-large}"
    rounded: "{rounded.full}"
    height: 56px
  bottom-action-stop:
    backgroundColor: "{colors.surface-container-highest}"
    textColor: "{colors.on-surface}"
    typography: "{typography.label-large}"
    rounded: "{rounded.full}"
    height: 56px
  button-tonal:
    backgroundColor: "{colors.secondary-container}"
    textColor: "{colors.on-secondary-container}"
    typography: "{typography.label-large}"
    rounded: "{rounded.full}"
    height: 44px
  button-text:
    backgroundColor: "{colors.surface-container-high}"
    textColor: "{colors.primary}"
    typography: "{typography.label-large}"
    rounded: "{rounded.full}"
    height: 40px
  connected-button:
    backgroundColor: "{colors.secondary-container}"
    textColor: "{colors.on-secondary-container}"
    typography: "{typography.label-large}"
    height: 48px
  connected-button-selected:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.on-primary}"
    typography: "{typography.label-large}"
    rounded: "{rounded.full}"
    height: 48px
  menu:
    backgroundColor: "{colors.surface-container-highest}"
    textColor: "{colors.on-surface}"
    typography: "{typography.body-large}"
    rounded: "{rounded.large}"
  menu-item-selected:
    backgroundColor: "{colors.secondary-container}"
    textColor: "{colors.on-secondary-container}"
    typography: "{typography.body-large}"
    rounded: "{rounded.medium}"
  text-field:
    textColor: "{colors.on-surface}"
    typography: "{typography.body-large}"
    rounded: "{rounded.large}"
  text-field-mono:
    textColor: "{colors.on-surface}"
    typography: "{typography.mono-large}"
    rounded: "{rounded.large}"
  text-field-hint:
    textColor: "{colors.on-surface-variant}"
    typography: "{typography.body-small}"
  dialog:
    backgroundColor: "{colors.surface-container-high}"
    textColor: "{colors.on-surface}"
    typography: "{typography.title-large}"
    rounded: "{rounded.extra-large}"
    padding: 24px
  bottom-sheet:
    backgroundColor: "{colors.surface-container-high}"
    textColor: "{colors.on-surface}"
    typography: "{typography.title-large}"
    rounded: "{rounded.extra-large}"
  notice-info:
    backgroundColor: "{colors.tertiary-container}"
    textColor: "{colors.on-tertiary-container}"
    typography: "{typography.body-medium}"
    rounded: "{rounded.large-increased}"
    padding: 16px
  notice-warning:
    backgroundColor: "{colors.warning-container}"
    textColor: "{colors.on-warning-container}"
    typography: "{typography.body-medium}"
    rounded: "{rounded.large-increased}"
    padding: 16px
  notice-error:
    backgroundColor: "{colors.error-container}"
    textColor: "{colors.on-error-container}"
    typography: "{typography.body-medium}"
    rounded: "{rounded.large-increased}"
    padding: 16px
  log:
    backgroundColor: "{colors.surface-container}"
    textColor: "{colors.on-surface}"
    typography: "{typography.mono-small}"
    rounded: "{rounded.large-increased}"
    padding: 16px
  log-warning:
    backgroundColor: "{colors.surface-container}"
    textColor: "{colors.warning}"
    typography: "{typography.mono-small}"
  machine-value:
    backgroundColor: "{colors.surface-container}"
    textColor: "{colors.on-surface}"
    typography: "{typography.mono-medium}"
  qr-plate:
    backgroundColor: "#FFFFFF"
    textColor: "#000000"
    rounded: "{rounded.large}"
    size: 240px
    padding: 12px
  setup-title:
    backgroundColor: "{colors.background}"
    textColor: "{colors.on-surface}"
    typography: "{typography.headline-medium}"
  setup-copy:
    backgroundColor: "{colors.background}"
    textColor: "{colors.on-surface-variant}"
    typography: "{typography.body-large}"
  setup-hero:
    backgroundColor: "{colors.primary-container}"
    textColor: "{colors.on-primary-container}"
    size: 240px
  setup-hero-failed:
    backgroundColor: "{colors.error-container}"
    textColor: "{colors.on-error-container}"
    size: 240px
---

# DESIGN.md

The visual language of the VirtualAP Android app, which is that of its sibling
[Droidspaces](https://github.com/ravindu644/Droidspaces-OSS). Screen, component and theme code
under `Android/app/src/main/java/com/virtualap/app/ui/` follows it. The engine has no UI, so none
of this applies to `src/`.

The front matter holds the values as tokens in the
[design.md](https://github.com/google-labs-code/design.md) format; the prose says when each one
applies. dp and sp are written as px there, because the format knows no other units.
`npx @google/design.md lint DESIGN.md` must report 0 errors.

## Overview

### What the app looks like, and why

**It should feel like Google's own engineers made it.** The model is Android's Settings app:
Material 3 Expressive used calmly. Professional, never playful.

**Rows, not cards.** A screen is a stack of groups. A group is a stack of rows with a 2dp gap
between them, on a tonal background. Nothing has an outline but a text field.

**Real Material components.** A button is a `Button`, a menu is a menu, a sheet is a
`ModalBottomSheet`, all at their own defaults unless this file says otherwise.

**Colour points at the next useful thing.** Start is loud, Stop is quiet, red means something
is broken or wrong.

**State is an icon and a word.** Never a dot, a pill or a coloured edge.

**One screen does the work.** What the access point is doing, its settings and its one button are
all on it. Settings is the only other page.

### How to use this file

Components first, values second. The reuse inventory in [CONTRIBUTING.md](./CONTRIBUTING.md)
lists what exists. If one fits, use it and stop reading here. Build from the values only when
nothing shared covers the case.

### What is approved

Ravindu reviewed every screen, state, dialog and sheet of the app as a drawing, 53 of them, and
this file is what came out of it. What it says is settled, whether it is his own choice or the
detail that makes the drawings come out the same twice. What he turned down is under "Decided
exceptions", so nobody proposes it again.

## Colors

Roles come from `MaterialTheme.colorScheme`, and `ui/theme/Theme.kt` and `ui/theme/Color.kt` name
its colours. Two things name others, which no role covers: `ColorPaletteSwatch` the black and white
of its tick, which lies on a palette's colours and not on the app's, and the QR code its black
modules on a white plate. Dynamic colour is on by default, the `ThemePalette` fallbacks serve older
devices and users who turn it off, and AMOLED is a switch on top of either. All of them stay, and a
hardcoded colour breaks all of them at once.

The colour tokens are **Broccoli**, the default fallback palette: light, then `dark-`, then
`amoled-` for the surfaces of AMOLED mode, where only the screen and the rows on it get darker. A wallpaper replaces every value and keeps every
role, so code names the role. Only the amber of a warning is the same in every palette, because
Material has no role for it: `warningContainer`, `onWarningContainer` and `warning` in `Color.kt`.

**Every fallback palette is a full scheme,** light and dark, in `Color.kt`, made with Material's
tonal palettes and never by blending two colours. AMOLED comes from the dark one. Each keeps a
character of its own:

| Palette | Primary | Secondary | Tertiary |
| --- | --- | --- | --- |
| Broccoli | Green | Grey green | Blue |
| Sand | Gold | Sand | Olive |
| One UI | Blue | Grey blue | Violet |
| Fedora | GNOME blue | Soft blue | Violet |
| Catppuccin | Its Macchiato blue | Lavender | Mauve |
| Ocean | Deep blue | Cyan | Teal |
| Forest | Leaf green | Olive | Blue |
| Sunset | Orange | Amber | Violet |
| Amethyst | Purple | Violet | Blue |
| Sakura | Pink | Rose | Violet |

They are Droidspaces' own, value for value. A new or changed palette is measured before it goes in,
in all three modes: 4.5:1 for every text on every step it can stand on and for every `on` role on
its container, 3:1 for outlines. Its tertiary stays clear of amber and red, which mean something.

### Surfaces

Four steps, the same names in every mode:

| Step | Role | Used for |
| --- | --- | --- |
| Screen | `background` | Behind everything: the top bar and the start button's bar included |
| Row | `surfaceContainer` | Rows, blocks, the log |
| Shell | `surfaceContainerHigh` | Dialogs and bottom sheets, with rows and the log inside them on the row step |
| Raised | `surfaceContainerHighest` | Menus, the Stop button, a stopped access point's icon |

The names only hold in every mode because the theme arranges them, once, for dynamic and
fallback schemes alike:

```kotlin
// Light: white rows on a tinted screen, as in Android's Settings. Material has it the other way.
private fun ColorScheme.withLightRows() = copy(
    background = surfaceContainer,
    surface = surfaceContainer,
    surfaceContainer = surfaceContainerLowest,
)

// AMOLED: a black screen with rows one step darker. Dialogs, sheets and menus keep the dark theme's
// colours: one step darker too, they would hide the rows on them.
private fun ColorScheme.amoled() = copy(
    background = AMOLED_BLACK,
    surface = AMOLED_BLACK,
    surfaceContainerLowest = AMOLED_BLACK,
    surfaceContainerLow = surfaceContainerLowest,
    surfaceContainer = surfaceContainerLow,
)
```

Dark needs no change. Never branch on `isDark` to pick a surface.

### Text and icons

| Content | Role |
| --- | --- |
| Titles, values, the word on the Stop button | `onSurface` |
| Supporting text, labels of facts, plain icons, placeholders | `onSurfaceVariant` |
| Section labels | `primary` |
| Anything on a coloured container | that container's `on` role |
| Disabled | `onSurface` at `0.38f`, on a fill of `onSurface` at `0.12f` where there is one |

No other alpha on text. `onSurfaceVariant` is already the quiet one.

### What the colours mean

| Meaning | Container | Content |
| --- | --- | --- |
| Running, ready, a good result | `primary` or `primaryContainer` | `onPrimary`, `onPrimaryContainer` |
| Changing: starting, stopping | `secondaryContainer` | `onSecondaryContainer` |
| Good to know | `tertiaryContainer` | `onTertiaryContainer` |
| Works, with a risk or a limit | `warningContainer` | `onWarningContainer` |
| Broken, blocked, failed | `errorContainer` | `onErrorContainer` |
| A wrong value, an error in the log | none | `error` |
| A warning in the log | none | `warning` |
| Stopped, nothing to say | a surface step | `onSurfaceVariant` |

Stopped is not an error, so it is never red. Stopping is not destructive, so the Stop button is
not red either.

## Typography

Google Sans Flex for words, JetBrains Mono for what the machine wrote. Two families, no third.
"Use system font" in Settings, off by default, puts the phone's own font in place of Google Sans
Flex: `FontFamily.Default`, which is the font picked on the phone where the phone lets people pick.
It can be wider, and may come in one weight only. JetBrains Mono stays.

The weight lives in `ui/theme/Type.kt`, so a call site names a style and nothing else: no
`fontWeight`, no `fontSize`, no `letterSpacing`, no `.uppercase()`.

| Used for | Style | Size and weight |
| --- | --- | --- |
| Title of a setup page | `headlineMedium` | 28/36, 500 |
| Screen, dialog and sheet title, the network's name under its QR code | `titleLarge` | 22/28, 500 |
| Row title | `titleMedium` | 16/24, 500 |
| Section label | `titleSmall`, `primary` | 14/20, 600 |
| Text typed into a field, menu item, setup copy | `bodyLarge` | 16/24, 400 |
| Supporting text, labels of facts, dialog copy | `bodyMedium` | 14/20, 400 |
| Helper and error text under a field, the label over connected buttons | `bodySmall` | 12/16, 400 |
| Button label, the value of a fact, the page count of the welcome | `labelLarge` | 14/20, 500 |
| Machine value typed into a field or picked in a menu | `MonoFieldText` | 16/24, 400 |
| Machine value of a fact, the password under the QR code | `MonoMedium` | 14/20, 400 |
| Machine value as a row's supporting text, the log | `MonoSmall` | 12/16, 400 |

The other slots keep Material's sizes in the same family, for library components that read them.
Tracking is 0 everywhere; Material's positive tracking is tuned for Roboto.

Machine text is an IP address, a MAC, an interface name, a version with its commit, a log line. It
reads from left to right in every language. A band, a channel, a width or an uptime is words, even
with digits in it. So is the network's name, which a person made up.

Google Sans Flex has no Cyrillic, Greek, Arabic or CJK. The app ships in English and takes
translations, so a language in any of those can arrive with the next build. Compose falls back to
the system font for them, so never measure a layout by the Latin width. The static 400, 500 and 600
cuts are bundled under its OFL licence: the full variable file is 3.9 MB.

## Layout

### Spacing

The scale is **4, 8, 12, 16, 20, 24, 32**, plus **2** between rows of a group. Nothing else.

| Gap | Value |
| --- | --- |
| Screen edge | 16, via `screenGutter()`; 24 in the setup flow |
| Between groups, and under the last one | 12, carried by the group itself |
| Between rows of a group | 2 |
| Section label | 8 above, 8 below, on top of the group's 12 |
| Inside a row | 16 horizontal, 12 vertical |
| Inside a block of facts, a block of fields, a colored box | 16; 12 over a field, which has 8 of its own above its outline for the label |
| Leading icon to text | 16 |
| Between two fields of one block | 12 |
| Between lines of facts in one block | 8 |
| Between buttons, icon to its label | 8 |
| Dialog and sheet inner padding | 24 |
| Between the parts of a dialog or a sheet | 16 |

The group carries its own bottom gap, so a screen never puts a `Spacer` between groups. The first
thing under the top bar starts 8 below it.

### One set of lines on both screens

Measured from a row's edge:

- **16** is where everything starts: icons, section labels, fields, and text in a row without an
  icon. Only the label over connected buttons stands 4 further in, nearer to where
  the labels of the fields around it start.
- **72** is where text starts in a row with a leading icon, because the leading slot is always 40
  wide. A plain 24dp icon, a radio or a checkbox is centred in that slot.
- **16 from the end** is where the last 24dp glyph stops. A trailing `IconButton` has 12dp of its
  own around the glyph, so that row pads its end by 4 (`iconButtonInset()`).
- The top bar title starts at 16 on the main screen.

A row is at least **56** tall with one line and **72** with two. Those are minimums: text wraps and
the row grows, at large font sizes and in long languages. Leading and trailing parts stay
vertically centred when it does.

### Dividers

A divider is the 2dp gap between two rows, showing the screen through. There is no
`HorizontalDivider` in this app. The gap goes **only where the next thing starts**:

- Between rows that are separate items: settings, switches, devices.
- Between the access point, its devices and its facts.
- Between fields about two things. Who joins, which is the name, the security and the password, is
  one block, and the radio, which is the band, the channel and the width, is the next.
- **Never through facts about one thing.** Upstream, band, security, gateway and DNS are one solid
  block.

Too many gaps make a table and none at all make a slab.

### Small screens

VirtualAP runs on 240x320 flip phones and on phones in landscape with the keyboard up, so every
screen is checked at both.

- Below 320dp wide (`isCompactWidth()`): the gutter is 8, and a row pads 12 instead of 16. A dialog
  has 8 around it and 16 inside, and a sheet 16. The two icon buttons of the status row stay where
  they are, and its name and word wrap. A device drops its icon to leave room for
  its addresses.
- Below 480dp tall (`isShortHeight()`): the top bar is 48 instead of 64, the button at the foot
  keeps its height and has 8 over and under it, and the log sheet takes the whole height instead of
  two thirds. The setup flow has its own rule, see Setup flow.
- The button at the foot stays behind the keyboard, so the fields have what is left of the screen.
  A dialog keeps its buttons, and everything over them scrolls as one.
- On its side a phone has its camera or its three buttons beside the page, so the page keeps clear
  of both.
- No fixed widths or heights on anything that holds text: `heightIn(min = ...)`. Every text in a
  row takes `weight(1f)`.
- Test with `adb shell wm size 240x320` and `wm density 120`, then 160. Read the current
  `wm density` first and put it back after.

### Touch and TalkBack

- Anything tappable is at least **48dp**. No design argument overrides that. The 40dp and 44dp
  buttons and the 40dp icon buttons sit in 48dp touch areas, which Material gives them; never switch
  that off.
- A row is one target and one announcement: title, supporting text, state. A switch, a radio or a
  checkbox inside it takes `onCheckedChange = null` or `onClick = null`, and the row is
  `toggleable` or `selectable`.
- The state word is always text on screen, so the icon that repeats it has a null
  `contentDescription`. The same goes for leading icons and chevrons.
- Every icon button has a description, and one that acts on a device names it: "Remove Pixel-9". So
  do Block and Unblock, whose word on screen is short.
- The state word is a polite live region, so TalkBack reads each change once. While the seconds
  count it hears the bare word, or it would read every one of them.
- Directional icons come from `Icons.AutoMirrored`, and padding is start and end, never left and
  right, because a translation can read from right to left.

## Elevation & Depth

Flat. Depth is a step in the surface colour. Two things cast a shadow, at Material's default,
because they float over content that scrolls: a dropdown's menu and a snackbar.

Nothing has an outline, with one exception: a text field, whose outline is what says it is one.

## Shapes

Use `MaterialTheme.shapes`. Every radius here is one of its defaults, so nothing needs
`RoundedCornerShape(n.dp)`.

| Radius | Shape | Used for |
| --- | --- | --- |
| 28 | `extraLarge` | Dialog, top corners of a sheet |
| 20 | `largeIncreased` | Outer corners of a group, a colored box of its own, the log |
| 16 | `large` | Text field, menu, the QR code's plate |
| 12 | `medium` | A running access point's icon, an item of a menu |
| 4 | `extraSmall` | Inner corners: every row and block inside a group, a colored box among them |
| Full | `CircleShape` | Buttons, icon circles |

The group clips its column to 20 and each row has 4, so the outer corners come out right for any
number of rows, one included, and for rows that come and go. No row needs to know its position.

The setup hero is the one place with other shapes, from `MaterialShapes`.

## Motion

Premium, not playful. **Motion explains, it never entertains:** something moves only because it
opened, closed, changed or finished.

- **No bounce,** no wobble, no button that changes shape when pressed. One exception: Google's
  loading indicator, which changes shape as it turns.
- **Small things are fast, screens take a little longer,** and all of it is over in about a third of
  a second.
- **Something answers every tap at once:** the ripple, then the changed word and the ring, even when
  the root command behind it takes seconds.
- **Lists stay still.** Rows do not fly in when a screen or a sheet opens.
- **With animations off** in Android, everything switches at once and nothing is lost.

### Timing

`VirtualAPTheme` sets `MotionScheme.standard()`, whose springs do not visibly overshoot. Every
animation takes its spec from `MaterialTheme.motionScheme`: a **spatial** spec for what moves or
changes size, an **effects** spec for colour and fades. Never type a spring or a duration.

| Speed | Spec | For |
| --- | --- | --- |
| Fast | `fastEffectsSpec()` | A setup page that changes its state |
| Default | `defaultSpatialSpec()`, `defaultEffectsSpec()` | The status icon, the buttons, the first answer, what opens or closes, one setup page to the next |
| Slow | `slowSpatialSpec()`, `slowEffectsSpec()` | The main screen and Settings, and the one that dims under the other, and a welcome page after Next |

The `motion` tokens are the nearest fixed timings (150, 200, 300 ms), for tools that have no
springs. The one timing the scheme lacks is the log button's blink, in `LogButton`.

### What moves, and how

| Moment | Motion |
| --- | --- |
| Opening Settings | It slides in from the end. The main screen drifts back by a quarter of its width and dims by 40% |
| Going back | The same, reversed |
| One setup page to the next, and on to the main screen | They fade into each other, since they share one frame |
| Bottom sheet | Rises from the bottom while the screen dims, and sinks the same way. A button that closes it lets it sink first |
| Start, stop | See The access point |
| Something of the main screen that is only sometimes there | It opens and closes under what stands above it: `Eased` |
| The app has its first answer | The loading indicator fades over into the page, groups and all, and the button at the foot fades in. The groups do not fly in |
| Welcome pages | The page follows the swipe, or slides over when Next is tapped, and the shape behind the icon stays in place and morphs from page to page |

- **`Eased`** brings the gap over its content along, so nothing jumps by a gap when it starts or
  ends. That is why it shares a plain `Column` with the row above it, and is not a child of the
  group.
- **Screens** get their motion once, on the `AnimatedContent` in `MainActivity`, with
  `slideIntoContainer` and `slideOutOfContainer` towards `Start` and `End`, which turn around by
  themselves in a language that reads from right to left. No screen sets its own.
- **What loops:** the signs under "Waiting" and the log button's blink, nothing else.

### Waiting

Two signs, each with one job, so a person learns them once:

| Sign | For |
| --- | --- |
| Google's loading indicator: `LoadingIndicator` with a `LoadingSize` | A short wait. 24 in the button at the foot, 48 on a page and in a sheet, 144 in the setup hero |
| Ring around the status icon | An access point that starts or stops |

- 24 is Google's minimum for the loading indicator, and `LoadingSize.Small` is no smaller. It
  keeps Google's own timing, and stands still with animations off.
- **The main screen waits once, for everything.** At the start of the app the status, the
  interfaces, the containers and the settings are read together, and one indicator stands in the
  middle of the page until all of them are in. Nothing flashes a stale "Stopped", and nothing pops
  in late. There is no grey skeleton and no shimmer: Material has none for phones.
- **Refresh never empties a page.** Pulling down reads everything again while the page stays and
  stays usable. The indicator shows for 600 ms at least (`withMinLoading`), because an answer that
  comes at once would only flicker. The root check and the installer keep the same time.
- **A list that could not be read again keeps the rows it had.**
- The status is read every 3 seconds while the main screen is up, and the devices as often while
  their sheet is open. A new value just stands there: the numbers do not animate.

### Smooth before pretty

**If a screen drops frames on a real phone, its animation goes before its smoothness does.**

- Animate alpha, translation and scale, inside `graphicsLayer { }`, `drawBehind { }` or
  `offset { }`, so a frame redraws without recomposing. Never read an animated value in composition
  when a lambda will do.
- No blur, and no animated shadow.
- Animate size only on something small, like one row that opens.
- Judge it on a release build. A debug build is slow whatever the code does.

## Voice & Content Strategy

- **Sentence case everywhere.** "Start access point", "Running". No capitals for style.
- **Short and plain.** Say what happened, then what to do: "Could not change that. Try again".
- **Numbers read as words:** "Running for 2 h 14 min", "3 connected", "8 to 63 characters".
- **An uptime has its two largest units,** and seconds only in the first minute.
- **Say the whole sentence.** Never build one from pieces, which no language can translate.
- **Say what a setting has, not how it is stored:** "2 devices", "None", "Managed by OpenWrt".
- **What could not be read says "Unknown".** Never a made-up address or a 0.
- **The log is the engine's own words,** in English, and nothing in it is made up by the app but the
  one line for a command that failed without saying why.
- Keep an existing string when it says the same thing. The labels in this file show the tone; a
  changed English string sends every translation back to work, so change one only when its case
  or its meaning is wrong here. Every new text goes in `strings.xml`.

## Components

### Groups, rows and blocks

```kotlin
GroupHeader("Hotspot")
SettingsGroup {
    NavRow("Language", onClick = { }, icon = icon, value = value)      // leads somewhere
    SwitchItem(icon, "AMOLED mode", summary, checked) { }
    GroupField { /* one field, or a few about one thing */ }
    GroupBlock { /* lines of facts about one thing */ }                // solid, nothing to tap
}
```

`SettingsGroup` is a column with the 2dp gap, clipped to 20, with the page's margins. `RowGroup` is
the same without them, for a dialog or a sheet. Every row in it draws its own `surfaceContainer` with
4dp corners, through one shared `Modifier.groupRow()`, and puts `clickable` after it so the ripple
stays inside the row.

| Part of a row | Value |
| --- | --- |
| Leading, a setting | `RowIcon`: a 24dp icon in a 40dp `secondaryContainer` circle |
| Leading, the access point | `StatusIcon`, see below |
| Leading, a device or the Devices row | Plain 24dp icon, `onSurfaceVariant`, centred in the 40 slot, so the access point's own icon stays the only coloured one |
| Title | `titleMedium`, up to 3 lines, for a large font or a narrow screen |
| Supporting | One text in `bodyMedium`, `onSurfaceVariant`: the current value if there is one, otherwise what the setting does. Mono if a machine wrote it |
| Trailing | One of: a chevron, open-in-new, a switch, up to two icon buttons, a word that acts |

A **chevron** means the row opens something in the app: a page, a dialog, a sheet.
**Open-in-new** means it leaves the app. A row with none of these does nothing when tapped, and has
no ripple. So Devices has no chevron while nobody is connected, because then there is nothing to
open.

A disabled row dims to `0.38f` as a whole, switch and icon included. A locked switch says why in its
supporting text, and where a whole form is locked, one line above it says it for all.

**Section labels** (`GroupHeader`) name a group when the screen has more than one kind. A group
whose first row already says what it is needs none, like the status group. There is one level: no
headings inside groups, no labels under labels. A line about the whole group stands under its label,
`GroupIntro`.

**Facts in a block** are lines of a label at the start and a value at the end, `FactLine`. When
the two do not fit, the value drops under the label.

### The access point's icon is the status

`StatusIcon` is one shared component, and `ApState` has its four states. A 24dp glyph in a 40dp
shape:

| State | Shape | Colours | Word |
| --- | --- | --- | --- |
| Running | Rounded square, 12 | `primary`, `onPrimary` | "Running for 2 h 14 min" |
| Stopped | Circle | `surfaceContainerHighest`, `onSurfaceVariant` | Stopped |
| Changing | Circle with a 3dp `primary` ring 4dp outside it | `secondaryContainer`, `onSecondaryContainer` | Starting, Stopping |
| Failed | Circle | `errorContainer`, `onErrorContainer` | Couldn't start |

The word is always there, as the row's supporting text, because shape and colour alone fail
colour-blind users and TalkBack. The ring draws outside the 40 and takes no space, so nothing moves
when it appears.

**No status dots, anywhere.** Not beside a name, on a button, or in a list.

### The access point

The first group of the main screen, `StatusGroup`, without a label. Its first row is always there,
in every state:

1. **State.** `StatusIcon`, the network's name, or "New access point" before it has one, the state
   word, and the icon buttons.
2. **Devices,** while it runs: how many are connected and a chevron, or "Nobody is connected".
3. **Facts,** while it runs, one solid block: upstream, band with its channel and width, security,
   gateway, DNS. They come from the running access point, so the channel and width can differ from what
   the form asked for. Upstream is what was asked for: "Auto", or the interface that was picked. With a container, the upstream reads "Managed by" and its name, and DNS just its name.

**The log button is always the last one in the row, in every state. While the access point runs, the
QR code button appears to its left. So the log button never moves when the access point starts.**
Ravindu decided this: in the drawings the QR code came last, and pushed the log button aside with
every start. The QR code button only fades, because growing from nothing it would push.

**Start and Stop never cover the screen.** No dialog opens:

- The ring turns around the icon and the word changes.
- The button at the foot says "Starting…" or "Stopping…" beside the loading indicator, and
  keeps its colours.
- The log button blinks, to say there is something to watch: a 40dp `secondaryContainer` circle
  behind the icon fades in and out, 1.4 s a cycle, with the icon in `onSecondaryContainer`. It is a
  slow fade, never a flash.
- The QR code button goes away, and the form is locked.
- When it runs, Devices and the facts open under the first row. When it stops, they stay through the
  stop with their last values and close once it is down.

```kotlin
// From 0 to 1 on purpose: with animations off, Compose jumps to the target, so it stays lit
val alpha = rememberInfiniteTransition(label = "log").animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
    label = "blink",
)
```

The app never makes up steps to fill the time. The log shows what the engine printed.

**When it fails,** the word says so: "Couldn't start", "Couldn't stop". The log button takes
`errorContainer` and stays lit until the log is opened, and the word stays until the next action, or
until the access point is where that action wanted it, however it got there. The icon shows what the
access point now is, so it takes the error colours only if it is down.

### The button at the foot

One filled button over the full width, 56 tall: `PrimaryActionBottomBar`, on the screen colour, 16
around it, with no line above. It is the main screen's one action, so nothing on the page repeats
it.

| State | Label | Colours |
| --- | --- | --- |
| Stopped | Start access point | `primary`, `onPrimary` |
| Stopped, and something in the form is wrong or missing | Start access point | Disabled |
| Starting | "Starting…" with the loading indicator | As Start, and not tappable |
| Running | Stop access point | `surfaceContainerHighest`, `onSurface` |
| Stopping | "Stopping…" with the loading indicator | As Stop, and not tappable |

It is one button that stays in place, and its colours fade from one state to the next.

### Notifications

The permission is asked for at Start, and at switching on Start access point at boot, not when the
app opens. There is no going on without it: the hotspot runs on with the app closed, and its
notification is what says so. After a no, a dialog gives the reason, with Cancel, which leaves
everything as it was, and Allow, which asks again. Once Android no longer shows its prompt, Allow
opens the app's notification settings, and the user taps Start again. The Quick Settings tile cannot
ask, so it opens the app. Stop never asks, from anywhere, and below Android 13 nothing does.

### Buttons

| Button | Component | For |
| --- | --- | --- |
| Filled | `PrimaryActionBottomBar` | The one thing to do next: Start, the button that moves a setup page on |
| Tonal | `DsTonalButton` | A good second: Add device |
| Neutral | `PrimaryActionBottomBar` in `surfaceContainerHighest`, `onSurface` | Available, not suggested: Stop |
| Text | `TextButton` | Every pair of actions at the end of a dialog or a sheet, and Block and Unblock in a row |

A button sits in a 48 touch area, with full radius, `labelLarge` and a 20dp icon, except text
buttons, which have none. A height is `heightIn(min = ...)`, never `height`. Use the overload
without `shapes`, which is the one that does not morph. A label is one line and ellipsizes; if it
wraps, shorten the string. At most one filled button per page, and none in a dialog or a sheet.

**Two actions are two text buttons at the end edge, the one that goes on last.** In dialogs and in
the log sheet. Never two halves that share the width, and never a filled button beside a text one.
The pair is `DialogFooterRow`, `primary` for both. When both do not fit on one line, the second
wraps under the first.

**One of a few short words** (the band, the width, Interface or Container) is Material's connected
button group, `ConnectedButtons`: a `Row` with a 2dp gap of `ToggleButton`s, 48 tall,
`secondaryContainer`, the picked one in `primary` and fully round. Its shapes have a `pressedShape`
equal to their `shape`, so nothing morphs under the finger. Locked, it dims as a whole, so the
choice can still be read.

### Colored boxes

What people must not miss stands in a box, not in plain text: `WarningBlock`. The colour is the
meaning, so pick it by the meaning (`BlockMeaning`) and never by the look:

| Colour | Container | Means | Icon |
| --- | --- | --- | --- |
| Blue, or the palette's tertiary | `tertiaryContainer` | Good to know, asks for nothing | `Info` |
| Yellow | `warningContainer` | Works, with a risk or a limit | `WarningAmber` |
| Red | `errorContainer` | Blocked, failed or dangerous | `ErrorOutline` |

One layout: 16 inside, radius 20, the 24dp icon at the start of the first line, 12, and the title in
`titleMedium` beside it. The text runs under both from edge to edge, 8 below, in `bodyMedium`, so a
long text never sits in a narrow column. A short text without a title stands beside the icon, on
one centre line. Text and icon take the container's `on` role.

Where the box belongs to one setting, it opens under that setting as one more row of the group, with
a row's 4dp corners: the yellow box about WPA3, under the block with Security.

**A wrong value is an error, never a yellow box.** It stands in red under its field and holds back
Start or Add until it is right. Yellow never blocks: WPA3 can be picked and started, because on phones
that handle it, it works.

### Configuration form

Three groups under the status group, `ConfigForm`, each with its label. Fields stand open in the
groups, so what is set can be read and changed where it stands.

- **Access point.** One block: network name, security, password. The password goes away with an open
  network. Then, for both WPA3 modes, the yellow box. Then the radio's block: band, channel, width.
  Only the channels and widths that the band has are offered.
- **Upstream.** Interface or Container, two connected buttons in a row of their own, only while there
  is a container to pick or one is saved. Under it the dropdown for the one that is picked, and its
  helper text says who does DHCP, DNS and NAT.
- **Advanced.** One block with the addresses: gateway and DNS servers, or, with a container, gateway,
  IPv6 gateway and gateway MAC. Then a switch in a row of its own for each of the rest: Hide SSID,
  Protected Management Frames only with WPA2, TTL fix, Enable IPv6 only without a container.

What does not apply is not there. It opens and closes with the setting it depends on, and is never
left standing disabled. The one exception is TTL fix, which a kernel may lack: it stays, disabled,
and says "Not supported by this kernel".

**Everything is locked while the access point runs,** and while it starts and stops, because the
engine reads the settings once, at the start. The fields dim, and one line under the first label says
"Stop the access point to change these." The eye in the password field still works and looks it,
because people read the password off the phone while the access point runs. The gateway MAC then shows
the one really in use.

There is no Save button. A setting is saved as soon as the form is valid, and Start is the button.

| Setting needs | Control |
| --- | --- |
| On or off | `SwitchItem` |
| One of a few short words | `ConnectedButtons`, under a label where a field has its own |
| One of many options | `DsDropdown` in a `GroupField` |
| Free text | `OutlinedTextField`, or `MonoField` for what the engine reads as it is, in a `GroupField` |
| One of a list that opens | `NavRow` to a dialog with `RadioRow`s in a `selectableGroup()` |
| A list of its own | `NavRow` to a sheet |

- **Fields** are Material's own `OutlinedTextField`, default colours, radius 16: `outline` at rest,
  `primary` when focused, `error` when wrong. The label is always there. The line under it is the
  hint, and turns into the error; an error says what would be right.
- **An empty field is not wrong yet.** It turns red with a wrong value. Until then only Start is
  disabled, and the network name says "Enter a network name to get started".
- **An address left blank** is fine, and the line under the field says what blank means.
- **A dropdown's menu** has radius 16 and `surfaceContainerHighest`, and the current value is filled
  in `secondaryContainer` with a tick. The tick's place is kept free on every item, so all labels
  start on one line. A saved interface or container that is gone stays in the menu.
- **Picking takes the keyboard away,** on a switch and on a button alike.

### Settings screen

`GroupHeader`, `SettingsGroup`, rows, in three groups: **Hotspot**, **Appearance**, **About**.

- **Hotspot:** Blocked devices and Allowed devices, each with its count and a chevron to its sheet,
  Only allowed devices can join, Keep Wi-Fi awake with screen off, Start access point at boot. The
  list that is not in use says so in place of its count.
- **Only allowed devices can join** is disabled while its list is empty, and says "Add a device to
  Allowed devices first". Turning it on asks first if somebody is connected who is not on the list.
- **Keep Wi-Fi awake** is locked while the access point runs, like the form, and says why in its own
  row.
- **Appearance:** language, Follow system theme, then only what applies: Dark theme when not
  following, AMOLED mode when the theme can be dark, System colors from Android 12, the accent
  colours without them. Use system font comes last. These rows come and go at once, together with
  the theme they change.
- **The accent colours** are one row of swatches that scrolls sideways, `AccentColorPicker`, under
  the picked palette's name.
- **About** shows the version in mono, and opens a dialog with the maintainer and the source code,
  both with open-in-new.

### Top bar

One shared `DsTopBar(title, onBack, actions)`. 64 tall, `titleLarge`, start aligned, the screen
colour, also while content scrolls under it. The main screen shows the app's name and the settings
button, no logo. Settings shows the back arrow. There is no bottom bar but the button at the foot.

### Log sheet

There is one log, of the last start or stop. The log button opens it at any time: live output during
an action, the last action's output after it, and a new action clears the old one. `LogSheet` is a
`DsBottomSheet` about two thirds of the screen tall:

- "Logs", `titleLarge`, over a `bodyMedium` line: "Starting now", then "Started at 17:54". A close
  button at the end.
- The output in `TerminalConsole`, on a row card, following the last line until the reader scrolls
  up.
- Clear and Copy, two text buttons. Both are disabled while the action runs and when the log is
  empty.

The sheet can be closed while the action runs, and the action goes on.

**A log** is `MonoSmall` on `surfaceContainer`, radius 20, 16 inside. Lines wrap. Only the engine's
`[ERROR]` lines are red and its `[WARN]` lines amber (`classifyLine`); everything else keeps the
normal colour.

### Devices

The Devices row opens a sheet, `DevicesSheet`: **Connected** with its count over the devices, then
**Blocked** with its count, and under that what a block does not do. While only allowed devices can
join, the sheet says so under its title and leaves Blocked out, because that list is not in use then.

`DeviceRow` is a row for one device: its name or "Unnamed device", the IP address and the MAC in
`MonoSmall`, a line each, and one action at the end: Block, Unblock, or a bin where the row takes the
device off the allowed list. A tap on the row copies the MAC, and a small copy icon beside it says
so. None of the actions asks first, and none is red.

**Blocked devices** and **Allowed devices** in Settings are the same rows in a sheet of their own,
with a tonal Add device under the group, over its full width. A list that could not be read is a red
box in place of the rows, never an empty list.

**Adding a device** is a dialog with the MAC and an optional name. The MAC field takes only hex
digits and draws the colons itself, so there is nothing to format. The line under it counts what is
missing, and says what is wrong once the address is whole. A device that is on the other list gets a
blue box: adding it here moves it.

### QR code sheet

The QR code on a white plate, 240 at most, centred, with the network's name under it and the
password in mono, for people who type it by hand. An open network has no password there.

### Dialogs and sheets

Every dialog is `DsDialog`, radius 28, `surfaceContainerHigh`, no outline, 560 wide at most, and it
owns the layout: the bound that keeps it on screen, the scrolling body, the keyboard. The reasons are
in the file. What callers must know:

- **Actions go in the `footer` slot, never in the content.** A `Column` measures its children in
  order against the space left, so actions below a scrolling body are squeezed to nothing in
  landscape. The footer is measured first.
- Never set a width, padding, scroll or `imePadding()`.
- The title comes first: `titleLarge`, start aligned, no icon beside it.
- The footer is `DialogFooterRow`, two text buttons at the end edge, see Buttons. About decides
  nothing, so it has no footer and closes from the top, with `DialogCloseButton`.

**`DsBottomSheet` has one build:** the drag handle, a title, a line under it if there is one, the
content on row cards, and a footer if it has actions. It stops below the status bar and skips the
half-open state.

**Sheet or dialog.** A sheet shows something about the page that stays in view behind it: the log,
the devices, the QR code, a list. A dialog is a decision that blocks, or a short pick: a device to
add, who stays connected, the language.

Rows and logs inside a dialog or a sheet are the same as anywhere, on the same `surfaceContainer`.

### Empty, loading and error states

- **An empty list** says so in its own group, in one quiet line, `EmptyRow`: "Nobody is blocked".
  There is no page for it, because the page around it is never empty.
- **A change that failed** says "Could not change that. Try again", in a snackbar on the page and in
  a toast over a sheet, and the list is read again either way, so it is always true.
- **Copying** is confirmed by a toast, since it happens in sheets.
- Loading is under "Waiting" in Motion.

Text is centred on the pages made of `SetupHero.kt` and under the QR code, and nowhere else.

### Setup flow

The welcome, the root check and the installer share one geometry, `ui/component/SetupHero.kt`, so
the hero, the title and the button never move between pages. `SetupPage` is the skeleton: a 40dp row
above, for the page count, then the frame, then a 44dp row below, for the dots. Every page keeps both
rows, empty or not. `SetupFrame` is a 240dp hero box, 32, then the title and the text in a block of
one height. `SetupActionBar` is the one button, at the foot. Build a new setup page out of these.

- **Welcome** is one opening page and three about what the app does, "1 of 3" at the top and a row of
  dots at the bottom. A swipe or Next turns the page, and only the last one leads on to the root
  check, so nobody skips the rest. Back returns to the opening page. Its hero is a soft burst that
  settles into a cookie, a clover and a sun as the pages slide over it, in `primaryContainer`.
- **The root check and the installer** have a `SetupHero`, a twelve-sided cookie. Only its colour and
  its content change: the loading indicator while it works, then a 96dp glyph, in `primaryContainer`,
  or in `errorContainer` when it failed. While it works the button fades out and keeps its place.
  A grant goes straight on to the installer with the loader still up, so the two read as one wait and
  only the words change.
- **Root** is never asked for before the button is tapped, and nothing skips this page. Denied:
  "Allow VirtualAP in your root manager, then restart the app.", with Restart the app, as in
  Droidspaces. The app closes, opens on this page again and waits for the button.
- **The installer failed:** the reason stands in place of the text, and Try again is the only button,
  because nothing works without the engine.
- **In a short window** the hero is 48 and the title `titleLarge`, or the words would stand below its
  edge. The text block grows with the font.

The phone's permission for notifications is not asked for here, so it never competes with the root
manager. See Notifications.

### Icons

`Icons.Outlined`, 24dp, and never `Icons.Filled`. 20dp inside a button. An icon the library lacks is
a vector in `res/drawable`, never a new dependency.

One meaning, one icon, on every screen. `R.drawable.ic_wifi_tethering` is the access point, in the
app, on the Quick Settings tile and in the notification, and `WifiTetheringOff` stops it.
`R.drawable.ic_droidspaces` is a container, the sibling's own mark and never a generic one.
`Devices` is a connected device, `Block` a blocked one, `CheckCircle` an allowed one, `Article` the
log, `QrCode2` the QR code, `Delete` takes a device off a list.

## Do's and Don'ts

- Do reach for the shared component before building from these values.
- Do put a gap only where the next thing starts. Don't draw one through facts about one thing.
- Don't draw a border, add a shadow, or use a `HorizontalDivider`.
- Don't use a status dot, a status pill, or colour without the word.
- Do keep the log button last in its row. What comes and goes stands to its left.
- Don't make Stop red. Red is for failure, damage and wrong values.
- Do pick a box's colour by its meaning, and put a wrong value in red where it stands.
- Don't put a filled button beside a text one, or split a footer into two halves.
- Don't cover the screen for a start or a stop, and don't empty a page to refresh it.
- Don't leave a setting that does not apply standing disabled. Take it away.
- Don't hardcode a hex colour, an sp size, a weight or a radius. The theme has it.
- Don't put an alpha on text, except disabled.
- Don't animate for show, and don't let anything bounce.
- Do start text at 16 or 72, and nowhere else.
- Do put a dialog's actions in the `footer` slot.
- Do keep everything tappable at 48dp or more.
- Do check every screen at 240x320, in landscape with the keyboard up, in light, dark and AMOLED,
  and with the font at its largest.
- When a rule does not fit, say so in the PR and leave a comment at the site saying what the
  deviation buys. An undocumented deviation is drift, and the next contributor will "fix" it.

## Decided exceptions

Looked at, deliberately left alone. Do not re-open these without a reason the original one misses.

- **Rows are ours, not `SegmentedListItem`.** In material3 1.5.0-alpha18 it has no version without
  a click, it takes its corners from an index and a count, so a row that comes and goes breaks
  them, a group of one gets 4dp corners, and it leaves 12 after the icon instead of 16. The shared
  rows already handle wrapping, TalkBack and disabled states. The gap is ours too, `GroupGap`.
- **The QR plate is `Color.White`** in `QrSheet`, and `QrCodeGenerator.encode` draws black modules on
  white. A scanner needs the contrast the spec assumes; a themed plate under a dark palette reads as
  a broken code.
- **A button that is busy keeps its colours.** The setup flow's (`SetupActionBar`) and the one at the
  foot of the main screen are disabled while a check, an install, a start or a stop runs, and greying
  them out for that moment reads as a flicker.
- **A toast inside a sheet,** where a page has a snackbar. A sheet is a window of its own over the
  page, so the page's snackbar would come up behind it.
- **A device's row copies its MAC when tapped,** although it ends in none of the signs of a row that
  does something. The copy icon stands beside the MAC instead, because the end of the row belongs to
  Block, Unblock or the bin, and the MAC's own line is too low to hit.
- **The settings as rows instead of fields: shown and not chosen.** Each setting was one row with its
  icon and its value, and a tap opened a menu or a dialog. Ravindu saw it beside the fields and kept
  the fields.
- **Turned down in Droidspaces, and so here.** Do not bring these back: status dots; filled buttons
  in a dialog; predictive back, which was tried on a phone beside the build without it, and the app
  feels more premium without.
