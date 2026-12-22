# Fork changes — intent & acceptance criteria

Fork of `marcio-morais/sony_remote_tv_android`. Two changes only; no behaviour change to
the TV protocol layer.

## Intent

1. Dark theme that follows the system (light + dark).
2. English UI, with Portuguese kept as a locale (`values-pt`).

## Acceptance criteria

- The whole UI renders correctly in both system light and dark mode; switching the phone
  theme switches the app with no restart. Dark mode uses dark surfaces and light text;
  the brand red top bar and the coloured TV keys (red/green/yellow/blue, power) stay the
  same in both.
- Text contrast meets WCAG AA in both themes.
- Default (no locale match) UI is English. A device set to Portuguese shows Portuguese.
  No Portuguese string remains hard-coded in the UI or status messages.
- No change to: IRCC-IP sending, PSK/PIN auth, IR (SIRC), SSDP discovery, Wake-on-LAN,
  the update checker, or persisted settings.
- Builds with the existing CI (`./gradlew assembleDebug`); `SonyRemote.apk` artifact and
  the rolling `latest` release are produced.

## Implementation notes

- Colours: `ui/Palette.kt` defines `RemotePalette` with light/dark instances, provided via
  `LocalRemotePalette`. `MainActivity` picks the palette and the Material colour scheme
  from `isSystemInDarkTheme()`. The hard-coded `Color` vals in `RemoteScreen.kt` were
  replaced by palette lookups. Window background follows the theme via `values-night`.
- Strings: all user-facing text moved to `res/values/strings.xml` (English) and
  `res/values-pt/strings.xml` (Portuguese originals). `TransportMode` carries a
  `@StringRes labelRes` instead of a hard-coded label. `RemoteViewModel` resolves status
  text through `getString` (it is an `AndroidViewModel`).

## Known follow-up / risk

- Dark palette values are a first pass; may need tuning once seen on the device
  (especially `bad`/`warning`/`good` status dots on the dark surface).
