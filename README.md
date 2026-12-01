# Goals 2027

Personal Android goals tracker for 2027: goal cards with progress, a weekly check-in that can lock other apps until it is done, a daily quote (Gita, Jain, Stoic and original lines), a wins log and weekly reminders.

## Build

Push to `main`. GitHub Actions (`.github/workflows/build.yml`) builds a debug APK. Download it from the run's Artifacts (`Goals2027-debug-apk`) and install it on the phone.

## Weekly lock

Settings > Strict lock (off by default, so the first weeks are reminders only). It needs the accessibility service enabled (Settings > Open accessibility settings). Calls, bank and UPI apps, maps and trading apps are never blocked. One 2-hour snooze a week, plus an emergency bypass.

## Editing quotes

Edit `tools/quotes_main.txt` and `tools/quotes_rest.txt` (`kind|author|text`), then run `python3 tools/gen_quotes.py` to regenerate `app/src/main/assets/quotes.json`.

## NightLock import

See `NIGHTLOCK_INTEGRATION.md` for the summary format Goals 2027 reads.
