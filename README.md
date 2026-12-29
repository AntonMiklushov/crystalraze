# Crystalraze

Crystalraze is an early free, open-source match-3 game with glass crystals. It
is licensed under GPL-3.0.

`index.html` is the whole game: raw WebGL2, no libraries. Every crystal is a set
of planes, ray traced per pixel with refraction, dispersion and its own light
tent. Open it in a browser with WebGL2, or build the Android app.

- **Crystals**: three in a row without end, no score. A crystal follows the finger
  towards its neighbour and past the middle the two change places; or tap one and
  then the other. A crystal in a line cracks from the inside and comes apart into
  13 to 15 shards, each a real solid, ray traced too. They fall down off the
  screen.
- **Prism**: the slider breaks it. In the first half cracks run through the
  prism, in the second the shards drift apart as if in slow motion. It also goes
  backwards.
- **Day and night** follow the clock of the device: the sun crosses the table
  between 6 and 20, gold when it is low, and then the moon does, brighter the
  fuller it is. Neither is seen, only their light. Sunrise and sunset do not know
  the season or the place yet.
- **Light** is traced from the sun or the moon through every crystal onto the
  tray and through the prism onto the wall, so shadows, spots of colour and the
  rainbow follow the hour, each turn and each crack. On a phone, tilting it turns
  the crystals.
- **Touch**: in the app the motor of the phone plays the cracks, the blows and
  the landings.
- **Sliders**: time of day, touch, the look of the glass and break speed.
  The last line shows the frame rate and the rays traced. Sharpness and the
  number of crystals redrawn at once follow what the device can do.
- **Speed**: what does not change is worked out once. Every crystal has a baked
  chart of all directions that tells a ray which faces lie ahead, so it needs
  about two steps where it used to test every plane. The light tent, the lamps,
  the colours of thin cracks and the relief of broken faces are baked as well.
  Only crystals that have turned are traced again, many in one call.

`index.html#bench` shows a sample sheet with all three tiers of each colour. The
game uses only the first tier so far.

An address such as `index.html#20x20` opens the table in that size, 4 to 20 each way.

`index.html#concepts` shows forms that are not in the game yet: the drop, the
lime and the brilliant in three tiers each, and black glass for barriers and
locks, which grows together over several cells.

## Android

`sh android/build.sh` packs `index.html` into `Crystalraze.apk`, a full-screen
WebView that needs no network. The script lists what it needs. It signs with the
Android debug key, so the result is for testing, not for release.
