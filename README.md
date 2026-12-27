# Mining Helper (Fabric, Minecraft 26.1.2)

Display-only Hypixel SkyBlock mining helper. It reads chat, the tab list, the scoreboard, nearby
name holograms and item tooltips, draws text and plays sounds. It never clicks, sends packets or automates anything.

## Features (every one has a toggle in /mh settings)
- Mining Speed Boost timer (15s, or 20s with the Blue Cheese Goblin Omelette toggle) + Rolling Miner countdown
- Profit tracker: session or total, Instasell or Sell Offer, coins per hour, timed windows
  (/mh profit start, /mh profit stop). Items counted from inventory gains and [Sacks] messages.
- Glossy Gemstone: own counter + small top-right alert (inventory and sacks)
- Powder panel (Mithril / Gemstone / Glacite, each row toggleable)
- Drill fuel bar (reads Fuel: current/max from the held drill, so Fuel Tanks are included)
- "HOTM" popup in the Glacite Tunnels and Mineshafts, wrong-loadout warning (Loadout 2 in Tunnels, 1 in Mineshaft)
- Mineshaft popup: shaft info from the scoreboard + Lapis corpse count (all corpse counts go to chat)
- Deployable timer (Glacite Lantern, Will-o'-wisp): 5 minutes, then a red "finished" alert
  (auto-detected from the orb hologram, or /mh deploy glacite lantern)
- Timer / stopwatch / alarm: /mh timer 5m, /mh stopwatch start, /mh alarm 14:30, /mh list
- Max-level enchants in tooltips cycle blue <-> red
- /mh hud = drag every HUD element around (Reset button included)

## Getting the jar with zero setup (GitHub does the building)
1. Make a free GitHub account, create a new repository.
2. Upload everything from this folder (drag and drop it in, including the .github folder).
3. Open the repo's Actions tab, wait ~3 minutes for "build" to finish.
4. Download the "mining-helper-jar" artifact, unzip it, put the jar in .minecraft/mods
   (needs Fabric Loader 0.19.2+ and Fabric API for 26.1.2).

Or build locally with JDK 25 and Gradle 9: `gradle build`.

## Config
.minecraft/config/mininghelper.json holds the editable chat patterns (ability name, Rolling Miner message,
powder message, loadout message, deployable names). If Hypixel changes its wording, edit them there.

## Licence / credits
GPL-3.0-only (see LICENSE). Corpse / Shaft Announce behavior modelled on NoFrills by WhatYouThing (GPL-3.0).
