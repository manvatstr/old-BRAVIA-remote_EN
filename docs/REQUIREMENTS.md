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

## Feature: send text to TV (added)

### Intent
A text bar on the Remote page to paste from the phone clipboard or type, and send the
text to the TV's currently focused text field (e.g. a search box).

### Mechanism
Scalar Web API `POST /sony/appControl` method `setTextForm`, authenticated with the
existing PSK (`X-Auth-PSK`). Sends plaintext (no RSA/AES encryption). Version-agnostic:
tries v1.0 (`params: ["text"]`) first, then v1.1 (`params: [{"encKey":"","text":"text"}]`)
so it works across firmware generations. Verified by curl probe on the KDL-50W815B.

### Acceptance criteria
- Pasting/typing text and tapping send inserts it into a text field that is focused on
  the TV; the status line shows "Text sent".
- When no text field is focused on the TV, the TV returns an error and the status line
  shows "Couldn't send text — open a text field on the TV first."
- No encryption required; works with the PSK already configured.

### Known limitation
- `setTextForm` only writes into a text field that is already focused on the TV; it is
  not free "type anywhere". The app does not pre-check `getApplicationStatusList`; it
  sends directly and reports the TV's error if no field is focused.

## Feature: touchpad + responsive height (added)

### Intent
A touchpad mode for easier on-screen navigation, and a layout that fills the phone
height instead of the top third.

### Touchpad
The Sony touchpad remote (RMF-TX100) is Bluetooth LE, not IR and not the IP protocol,
and the Scalar/IRCC API has no pointer-movement method. So a free cursor is not possible
over Wi-Fi. The touchpad surface maps gestures to the existing focus navigation:
swipe (dominant axis) -> D-pad arrow, tap -> OK (Confirm), long press -> Back. A segmented
toggle on the Remote page switches between the arrow D-pad and the touchpad.

### Responsive height
The Remote page is no longer vertically scrolled; the navigation area (D-pad / touchpad)
takes the remaining height via weight, so the remote fills a tall screen. The Numbers page
stays scrollable (it is denser).

### Acceptance criteria
- On the Remote page, switching to Touchpad shows a large surface that fills the free
  vertical space; swipes move the TV focus, tap confirms, long press goes back.
- The D-pad mode is unchanged in behaviour.
- On a tall phone the remote uses the full height, not ~1/3.

### Known limitation / risk
- Very short screens: because the Remote page is weight-based and not scrolled, extreme
  cases could clip; acceptable on normal/tall phones (CI build + on-device check).
- Material 3 Expressive restyle is intentionally NOT in this change; it comes as a
  separate pass because it needs a Compose dependency bump.
