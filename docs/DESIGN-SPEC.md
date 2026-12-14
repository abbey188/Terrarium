# Terrarium v3 spec (supersedes SPEC.md where they differ)

Frames 390x844. Files in /home/claude/terrarium/project/. Read an existing sibling (Main.dc.html) for the exact Design Canvas syntax: `<x-dc>`, `<helmet>`, `DCLogic` class, dotted holes only (`{{a.b}}`), `onClick="{{fn}}"`, no sc-if inside SVG, hint-* on sc-if/sc-for, per-item colours inside sc-for. Real clock sets day/night, 44px sun/moon toggle in header. Do not render or publish; re-read for unclosed tags.

## Taste (from Pinterest round 2)
- Crypto apps: big hero number, soft radial glow behind it, rounded cards, area chart with gradient fill + glowing end dot, pill segmented control (1H 1D 1W 1M), round token marks in lists.
- Cozy game UI: chunky bordered panels, pressable buttons with a darker 4px bottom edge, currency-style chips at the top (streak, freeze, seeds), inventory slot grid for collectibles, thick pixel-bordered progress bars.
- Tamagotchi: a vitals row of small icon chips under the creature (Mood, Streak, Seeds).
- Widgets: Nothing-style dot-matrix numerals, huge and few, tight rounded grids.
- Nav: floating glass pill, active item gets a capsule with its label, others icon-only.

## Cut the exposition
App screens have no explainer paragraphs. Remove: "Sky follows your local time", "A widget is a snapshot" card, "What do the plants mean?" card, Learn accordions, the "Because" paragraph, all instructional sentences. One-line max for any helper text, 12px+. Explanation lives in tiny inline math ("38% x +7.5% = +2.85 pts") or an info chip, never a paragraph. A small "Sample data" chip in the header is the only disclaimer. Keep "Data provided by CoinGecko" as one muted line near data. The Lesson artboard is removed; its slider lives on Moved as a "What if?" sheet.

## Tokens (unchanged)
Day: bg #F6F3FF card #FFFFFF border #E3DCFA text #1D1738 text2 #4A4375 muted #6B6590 accent #5B4BDB gain #187A3C loss #C42B31 nav rgba(255,255,255,0.78)
Night: bg #0E0B1A card #1B1633 border #2A2450 text #EDE9FF text2 #B7B0DD muted #9A93B8 accent #6C5CE7 gain #5FCB71 loss #F2555A nav rgba(27,22,51,0.78)
Fonts: Pixelify Sans titles (22-28px), Doto numerals, Inter body. Creature #7F77DD core #EF9F27 water #4CC2FF gold #F5C84B warn #F2A93B.

## Components (use exactly)
- Card: radius 20, 1px border, background card, padding 16.
- Primary button: height 48, radius 16, accent fill, white text 600 15px, box-shadow `0 4px 0 <accent darkened>`; pressed state not needed.
- Chip: height 32, radius 16, border, 13px text, optional 16px icon.
- Segmented control: container radius 16 padding 4, items height 36 radius 12, active = accent fill.
- Floating nav: position absolute left 16 right 16 bottom 12, height 64, radius 32, glass (nav colour, backdrop-filter blur(16px), 1px border). 5 items Home, Tokens, Discover, Streak, Widgets. Active item: capsule (accent at 18% fill, accent text) showing icon + 12px label; inactive: icon only, 44px touch target, aria-label. Scroll area bottom padding 96.
- Header: left title (Pixelify) or back link, right: Sample data chip + 44px theme toggle. Height 64.

## Token marks and bloom plants
Each token plant = stem (2px green, height scales with share of wallet) + 2 leaves + an 8x8 pixel "bloom" that is the token's logo. Wilting: stem bends, leaves grey-green, bloom desaturated and 1px lower. Weed: spiky leaves #8C7AA6, bloom is a grey "?" with red dot. Marks as 8x8 rect lists (viewBox 0 0 8 8):
- SOL: rect(2,1,6,1) #19E3A6; rect(0,3,6,1) #9B6DFF; rect(2,5,6,1) #7B5CFF.
- JUP: ring #C7F284: (2,0,4,1)(1,1,1,1)(6,1,1,1)(0,2,1,4)(7,2,1,4)(1,6,1,1)(6,6,1,1)(2,7,4,1); centre (3,3,2,2).
- BONK: face (1,1,6,6) #F7A23B; ears (0,0,2,2)(6,0,2,2) #D9792A; eyes (2,3,1,1)(5,3,1,1) #2A1A10; nose (3,5,2,1) #2A1A10.
- USDC: disc #2775CA via (2,0,4,8)(0,2,8,4)(1,1,6,6); white S: (3,2,2,1)(3,3,1,1)(3,4,2,1)(4,5,1,1)(3,6,2,1).
- NIMBUS (fictional): cloud #7CCBF5; TOADSTL: red cap #E5484D with white dots; WOBBLE: pink jelly #FF8FB1; FERN: green leaf #5FCB71.
In lists the same mark is drawn as a 40px rounded-square tile (mark scaled 4x, tile bg = mark colour at 16%).

## Sample data (same as v1 SPEC)
Wallet $1,240.50, +3.2% (+$38.50); NGN rate 1,540. SOL 38% $471.39 price $152.40 +7.5% +$34.30; JUP 12% $148.86 $0.92 +8.0% +$11.50; BONK 8% $99.24 $0.000021 -9.0% -$8.70; Smaller tokens 12% +1% +$1.40; USDC 30% $1.00 flat; FREE-CLAIM weed token GT 22 (risky). Streak: 5 days (Dec 9-13), Mon 14 Dec check-in pending, 1 freeze left, longest 11. Seeds: NIMBUS planted 3 days ago +40% (GT 91), TOADSTL planted 1 day ago -6% (GT 78).

## Safety / weed alert
Any token with GT Score under 50 is a weed. Surface: amber card on Home ("FREE-CLAIM looks risky", "GT Score 22", button "Check"), flagged row in Tokens, and a verdict banner at the top of Token detail (Healthy / Careful / Risky with GT Score).

## Rotating widget strip
Widget scene stays fixed; a strip below rotates: Value, Streak, 24h chart, New seed. Panel dots show position; "tap to switch" is shown once as a muted caption outside the widget.
