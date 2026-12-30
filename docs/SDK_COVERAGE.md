# Ad SDK coverage (2026 provider list)

Source: `ad-provider-sdks-updated-2026.txt` (checked 2026-12-30). Machine-readable markers live in
[`config/sdk_catalog.json`](../config/sdk_catalog.json) and are used by `scripts/scan_target.py`.

## Support tiers

| Tier | Meaning |
| --- | --- |
| `native` | Built-in Java hook installed on `Application.attach`; no config needed |
| `native-via-*` | Handled by the corresponding mediation hook (e.g. legacy ironSource via LevelPlay) |
| `detect-only` | Scanner/SelfCheck can identify the SDK; a recipe or native hook can be added when an APK sample is available |
| `mediated-demand` | Bidding/exchange partner with no standalone rewarded-video SDK; the ad is served through AdMob / AppLovin MAX / Unity LevelPlay and credited by that mediation hook |
| `none` | Legacy/discontinued network (AdColony, Nend) |

## Native hooks (17/17)

AppLovin MAX, Google AdMob (legacy `gms.ads`), Google Mobile Ads (GMA) SDK, Unity LevelPlay /
ironSource, Unity Ads, Mintegral, Liftoff Monetize (Vungle), Pangle / CSJ, Tencent GDT /
Youlianghui, Kuaishou Ads, Baidu Mobads, Sigmob, GDT variant 2, Kuaishou variant 2, HyprMX,
GMA Rewarded, Meta Audience Network, Yandex Ads, Tapjoy, plus the data-driven generic recipe
engine (20/20 hooks).

## Detect-only SDKs with verified class markers

Digital Turbine FairBid, Appodeal, AdMost (AMR), Nimbus, Chartboost Mediation, TopOn/AnyThink,
Chartboost, InMobi, Moloco, DT Exchange (Fyber), BidMachine, BIGO Ads,
Amazon Publisher Services (APS), Ogury, MobileFuse, Verve (HyBid), Smaato, Maio,
myTarget, Vpon, Start.io, AppNext, LoopMe, Criteo, Google IMA SDK, Kidoz,
SuperAwesome (AwesomeAds), Prebid Mobile, PubMatic OpenWrap, Equativ, Taboola, CloudX, Tappx.

## Mediated demand (no standalone hook needed)

Ad Generation, Adagio, Bidease, Chocolate Platform, Equativ, Fluct, Improve Digital, Index
Exchange, InMobi Exchange, Magnite, Media.net, MobFox, Nativo, Nexxen, OneTag, OpenX, PubMatic,
Rise, Sharethrough, Sonobi, TripleLift, Yieldmo, YieldOne, Adjoe, RevU, OfferToro, Odeeo.

## Adding support for a new SDK

1. Run `python scripts/scan_target.py <package> --out recipe.json` on a game that bundles the SDK.
   The scanner uses `config/sdk_catalog.json` to report every recognized provider and generates
   recipe templates for the callback pattern.
2. If the SDK uses a standard `setListener`/`showAd` rewarded API, enable the generated recipe in
   `recipe.json` and push it to `/data/local/tmp/rewardskip_generic.json` (no APK rebuild).
3. If the SDK needs custom logic (like HyprMX or GMA), add a `BaseHook` subclass in
   `app/src/main/java/dev/jhonkeithman123/skipreward/hook/`, register it in `Start.java`, add its marker
   to `SelfCheck.java` and `config/sdk_catalog.json`, then assemble with `build.bat` / `./build.sh`.

> Hooks should only be written against a real APK sample and an observed real-ad callback flow;
> guessing class/method names can break games. See [USAGE.md](USAGE.md#7-add-support-for-a-new-game).
