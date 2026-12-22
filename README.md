# Sony Remote (Android)

A standalone Android app in Kotlin and Jetpack Compose to control a **Sony Bravia** TV. It runs entirely on the phone, with no server: it sends keys over Wi-Fi (Sony's IRCC protocol) or, when the phone has an infrared emitter, over IR (SIRC).

> This is a fork of [marcio-morais/sony_remote_tv_android](https://github.com/marcio-morais/sony_remote_tv_android) with a **dark theme that follows the system** and an **English UI** (Portuguese kept as a locale). No changes to the TV protocol layer.

The original project was started because the author's TV remote broke and Sony's app was discontinued. The web prototype used as a layout reference, with a local Python server, lives in [sony_remote_tv_web](https://github.com/marcio-morais/sony_remote_tv_web).

## Compatibility

Works with **Sony Bravia** TVs that have "IP Control" in the network settings. It was tested **only on a KDL-42W655A**. Other Bravia models should work but are untested. TVs from other brands (LG, Samsung, TCL, …) use other protocols and do not work with this app.

This project is not affiliated with Sony. "Sony" and "Bravia" are trademarks of Sony Group Corporation.

## Install on the phone

Every push to `main` builds an APK through GitHub Actions. On the phone, open the link, download and install it (Android will ask you to allow installing apps from this source):

```
https://github.com/manvatstr/old-BRAVIA-remote_EN/releases/latest/download/SonyRemote.apk
```

The APK is signed with the build's debug key, which changes with every version. Because of that Android may refuse to update over the top; if so, uninstall the app before installing the new one. Under **Settings (gear) > Check for update** the app compares your version with the latest published one.

> Note: the in-app update check (`UpdateChecker.kt`) still points at the original repository's releases. Repoint its URLs to this fork if you want the check to track your own builds.

## What the app does

Two tabs, which also switch with a finger swipe: **Remote** (Input, Home, SEN, Power, arrows and OK, Mute, volume, channel, Options, Back, Exit and Jump) and **Numbers** (0–9, colour keys and media). Holding the arrows, volume or channel repeats the command.

The gear opens the connection screen: automatic discovery of the TV on the network (SSDP and a local-range scan), IP, PSK key, TV MAC, the send mode (Auto, Infrared or Wi-Fi), the app version and the history of the last commands. The TV name appears at the top.

In Auto mode the app uses IR when the phone has an emitter and the key has a SIRC code, and Wi-Fi for the rest.

**Power on/off over Wi-Fi.** On the KDL-42W655A the power-toggle code is ignored: the TV obeys only the power-off code, and in standby it only wakes with Wake-on-LAN. So, over Wi-Fi, the Power button checks the TV state, turns it off if it is on, and sends the Wake-on-LAN packet if it is in standby. The app also wakes the TV when opened. For that the **TV MAC** field must be filled in (enter the MAC of the interface the TV uses on the network; on the TV it appears under Settings > Network > Status). Other models may behave differently.

## Set up the TV

Settings > Network > IP Control, with "Normal and Pre-Shared Key" authentication and the same key entered in the app (default `0000`). Menu names vary between generations. For Wake-on-LAN, the TV needs its "turn on over network" option enabled, where the model offers one.

## Structure

```
app/src/main/java/app/sonyremote/tv/
  SonyKey.kt            keys with IRCC code (Wi-Fi) and SIRC code (IR)
  SonyTvClient.kt       IRCC send over HTTP (OkHttp)
  SonyIrRemote.kt       12-bit SIRC frame on the IR emitter
  TvRemote.kt           chooses IR or Wi-Fi by mode
  TvPower.kt            power state, power-off and Wake-on-LAN
  TvDiscovery.kt        TV discovery (SSDP + /24 scan)
  UpdateChecker.kt      checks GitHub for a new version
  WifiNetworkHelper.kt  pins traffic to the Wi-Fi network (even with mobile data on)
  Settings.kt           IP, name, PSK, MAC and mode saved in DataStore
  ui/                   ViewModel and Compose screens (Palette.kt: light/dark theme)
.github/workflows/build.yml   builds the APK on every push
```

## Build locally

Open the folder in Android Studio, or run `./gradlew assembleDebug` (JDK 17). The APK comes out in `app/build/outputs/apk/debug/`.

## Tested models

| Model | Keys | Power | Notes |
|---|---|---|---|
| KDL-42W655A | Wi-Fi (IRCC) ok | off via IRCC, on via Wake-on-LAN | author's model; IR not tested on all keys |

Tested on another model? Open an issue with **"Report TV model"** and the row goes into the table.

## Contributing

Contributions are welcome, mainly for other Bravia models: confirming key codes, adjusting power-on/off behaviour and reporting what works on your model. See [CONTRIBUTING.md](CONTRIBUTING.md).

## To do

- The SEN, Options, Exit, Jump, number, colour and media codes still need to be validated on the real TV.
- The IR commands for the navigation keys were derived from the IRCC code and have not been tested.
- The APK uses a debug key; publishing on the Play Store would need a key of your own.

## License

[MIT](LICENSE)
