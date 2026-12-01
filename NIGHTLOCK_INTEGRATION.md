# NightLock to Goals 2027 summaries

NightLock keeps the daily numbers. At the end of a week or month it produces a short text summary and shares it to Goals 2027 (Android share sheet, "Goals 2027") or the text is pasted in Goals 2027 > Settings > Import from NightLock. Goals 2027 shows a preview, then applies it.

## Format

```json
{"app":"nightlock","v":1,"period":"week","from":"2027-01-04","to":"2027-01-10",
 "data":{"weight":82.4,"trading_pct":3.1,"conversations":2,"dates":1,"coffees":1,
         "meetups":1,"japanese_streak":23,"milestones_done":["First sale"]}}
```

Every key in `data` is optional.

| key | meaning | how Goals 2027 applies it |
| --- | --- | --- |
| weight | latest weight in kg | logged as a new reading |
| trading_pct | return for the month that `from` falls in | saved as that month's return |
| japanese_streak | current streak in days | sets the streak to that number |
| conversations, dates, coffees, meetups | counts for the period | added to the totals, weekly summaries only |
| milestones_done | milestone titles (partial match) | ticked as done |

`period` is `week` or `month`. Counts are taken from weekly summaries only, so a month is never counted twice. Each period is applied once: importing the same `period` and `from` again asks for confirmation first.
