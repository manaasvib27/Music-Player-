# Premium system

| | Free | Premium |
|---|---|---|
| Skips | 6 per hour | Unlimited |
| Ads | 5-sec ad break every 3 songs | None |

Plans (sample prices, edit in `premium/PremiumManager.java`): Free Trial (30 days, once), Mini, Student, Individual.

Files added: `premium/PremiumManager.java`, `ui/premium/PremiumFragment.java`, `fragment_premium.xml`, `item_plan.xml`, `baseline_star_24.xml`.
Files changed: `MediaPlaybackService.java` (skip limit + ads), `PlayingFragment.java` + `fragment_playing.xml` (plan label), nav graph, bottom menu, strings.

## Real payments
Checkout is a demo. To take real money, add Google Play Billing (subscriptions) and call
`PremiumManager.subscribe(plan)` only after Play confirms the purchase. For a real app, also verify the
purchase on a server - local SharedPreferences can be edited on a rooted phone.

## Credits
Original music player app by Adam George (https://github.com/adepge/music-player).
Premium system (plans, skip limit, ad breaks, Premium tab) and bundled demo songs added by Manasvi.
