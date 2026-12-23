# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project follows [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Fixed
- Photo scan (Android): a failed scan no longer crashes the app, a scan changes only the rows and scores it could read, large photos are shrunk before reading, and a photo is no longer lost if the screen rotates while the camera is open. Scores and names on the board are no longer read as marks. The app no longer asks for the camera permission, and deletes its own photo after reading it.
- VS Bot in Full Bull mode no longer offers a 1-mark "25" button (Android and web).
- Site deploy stops, instead of publishing a page without download buttons, when GitHub can't list the releases.

### Changed
- Advisor scores can be typed in (Android and web).
- The Advisor board and the current VS Bot leg are kept when the app is closed or the page is refreshed (Android and web).

### Added
- Bot Style selector on VS Bot (Android and web, I-008): play against Pro Optimal, Aggressive Pointer, Strict Closer or Conservative instead of only Pro Optimal. Saved with the other VS Bot settings.
- "What's the throw?" drill on the Playbook tab (Android and web, I-007): deals realistic Cricket spots (point deficit, 3rd-dart pivot, bull shootout, cushion check) at your Advisor MPRs and bull mode, you tap your target, then it shows whether you matched the Pro Coach with its reasoning and full ranking. Session score only, nothing saved.
- VS Bot coach review: at the end of a leg, shows how often you aimed where the Pro Coach said, plus your 3 biggest deviations with the coach's reason (Android, I-001).
- "Find my MPR" test on VS Bot (Android and web, I-006): throw 7 rounds, tap the marks hit each round, and the app works out your MPR and offers to use it (rounded to the nearest 0.25) for the coach, or for the coach and the bot.
- Remembers MPR, bull mode and coach settings between launches (Advisor, VS Bot, Simulator), on Android and on the web app (I-005).
- Web version of the app at `/app/` on the Pages site (`site/app/index.html`): Advisor (tap-in board), VS Bot, Simulator and Playbook, with the strategy engine ported to JavaScript. The Android APK is unchanged.
- Automatic APK builds (`apk.yml`): every push to `main` or `dev` makes a numbered release that installs over the last one, signed with the shared fixed key.
- Public download page on GitHub Pages (`pages.yml`, `site/index.html`) serving the newest main and dev APKs.
- Standard Soft-Tip Cricket domain engine supporting Split Bull (25/50) and Full Bull (50/50) modes.
- Calibrated 1.00–5.00 MPR skill profiles in 0.25 increments (`SkillProfile`).
- World-Champion Cricket Strategy Engine (`ProStrategyEngine`) incorporating dynamic point cushions, deficit defense, and 3rd-dart efficiency.
- Monte Carlo Cricket Simulator (`CricketSimulator`) comparing 4 strategies and generating a 17-tier 1.00–5.00 MPR ladder.
- On-device ML Kit OCR scoreboard scanner (`ScoreboardOcrParser`) with camera/gallery capture and interactive quick-tap board editor (`AdvisorScreen`).
- Interactive AI Bot Match mode (`PlayBotScreen`) with live Pro Coach recommendations.
- Pro Cricket Playbook (`PlaybookScreen`) summarizing championship soft-tip tactics.
- Unit tests (`CricketStrategyTest`) verifying MPR calibration, tactical recommendations, and simulation performance.
