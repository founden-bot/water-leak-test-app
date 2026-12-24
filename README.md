# Leak Detector: a home test for water leaks

A free phone app that finds out whether a home has a hidden water leak, and how big it is, with the home's own water meter. Made by
[WaterDamageRepair.Now](https://waterdamagerepair.now).

**Get it:** [Water Leak Detector: Home Test on Google Play](https://play.google.com/store/apps/details?id=now.waterdamagerepair.leaktest),
for Android 8 or later in the United States. The iPhone version is in Apple's review. Without the app, the same
[water meter test](https://waterdamagerepair.now/tools/water-leak-test) works in a browser.

- **Water meter test.** Two readings with the water off, 30 minutes to 2 hours apart: gallons a day, gallons a month and what they cost.
- **Yard or house.** The same test with the main valve shut tells which side the leak is on.
- **Toilet test.** Food coloring in the tank and a 10-minute clock.
- **Dripping faucet.** Tap along with the drops, see the gallons a year.
- **Listen for the leak.** Compares how loud the water sounds from spot to spot.
- **Water coming out right now.** What to do first, in order.

In English and Spanish. No account, no ads, no tracking. The Android app has no permission to use the internet: its links open in the reader's
own browser. The microphone is used only while "Listen for the leak" is open; the sound is measured on the phone and never recorded.

It is not a measuring instrument and it can miss a leak.

## Where the numbers come from

- The meter test and the toilet test: US Environmental Protection Agency, [Fix a Leak Week](https://www.epa.gov/watersense/fix-leak-week).
- $18.72 per 1,000 gallons of water and sewer, the average for US homes in 2024: EPA WaterSense, Data and Information Used by WaterSense.
- 15,140 drops to a gallon: US Geological Survey, [Drip Calculator](https://water.usgs.gov/edu/activity-drip.html).

## The code

`words/words.py` holds every word of the app in both languages and writes the files the apps read. `android/` is the Android app (Kotlin, Jetpack
Compose) and `ios/` the iPhone app (SwiftUI). Each push builds both on GitHub's machines and walks through them on an emulator and a simulator
(`.github/workflows/`); the builds and their pictures are in the releases.
