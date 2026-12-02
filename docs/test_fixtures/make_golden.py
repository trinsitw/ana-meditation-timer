"""Builds the golden fixture for Ana's tests and prints the values the app must compute from it.

The numbers are computed here, outside the app, so they check the app (never the other way round).
Run:  python3 docs/test_fixtures/make_golden.py   (writes golden_sits.csv and golden_expected.json next to this file)
Today for every test: 2026-11-27 (Friday), time zone Asia/Bangkok unless a row says otherwise.
"""
import csv, json, random, os
from datetime import date, datetime, timedelta, timezone
from zoneinfo import ZoneInfo
from collections import defaultdict

HERE = os.path.dirname(os.path.abspath(__file__))
TODAY = date(2026, 11, 27)
BKK = "Asia/Bangkok"
rnd = random.Random(20261127)
rows = []

def add(day, hh, mm, ss, planned_min, actual_sec, zone=BKK, rid=None):
    local = datetime(day.year, day.month, day.day, hh, mm, ss, tzinfo=ZoneInfo(zone))
    rows.append(dict(id=rid or f"s{len(rows)+1:04d}", start_utc=local.astimezone(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
                     zone=zone, planned_sec=planned_min * 60, actual_sec=actual_sec))

# 1. A regular habit from 2026-08-10 to 2026-11-26 (yesterday), with rest days, so the streak runs up to yesterday.
d = date(2026, 8, 10)
while d < TODAY:
    gap = d in {date(2026, 9, 1), date(2026, 9, 2), date(2026, 10, 13), date(2026, 11, 3)} or rnd.random() < 0.08
    if d >= date(2026, 11, 4):
        gap = False                        # unbroken from 4 Nov to 26 Nov: streak 23 on 27 Nov before sitting today
    if not gap:
        planned = rnd.choice([10, 15, 20, 20, 20, 30, 30, 45])
        actual = planned * 60 if rnd.random() > 0.12 else planned * 60 - rnd.randint(60, 300)
        add(d, rnd.choice([5, 5, 5, 6]), rnd.randint(0, 59), rnd.randint(0, 59), planned, actual)
        if rnd.random() < 0.3:
            add(d, rnd.choice([20, 21]), rnd.randint(0, 59), 0, 15, 15 * 60)
    d += timedelta(days=1)

# 2. Edge cases, each with a fixed id so a test can point at it.
add(date(2026, 10, 20), 23, 59, 55, 20, 20 * 60, rid="edge-midnight")      # countdown starts 23:59:55: counts on 20 Oct
add(date(2026, 10, 21), 23, 50, 0, 30, 30 * 60, rid="edge-across")          # 23:50 to 00:20: counts on 21 Oct
add(date(2026, 10, 22), 6, 0, 0, 120, 120 * 60, rid="edge-longest")          # longest sit, 120 min
add(date(2026, 9, 15), 7, 0, 0, 20, 20 * 60 + 59, rid="edge-seconds")       # 20 min 59 s is shown as 20 min
add(date(2026, 9, 16), 8, 30, 0, 20, 9 * 60 + 40, rid="edge-early")         # ended early: shown 9 / 20
add(date(2026, 8, 20), 9, 0, 0, 25, 25 * 60, zone="Asia/Tokyo", rid="edge-tokyo")  # sat abroad: hour 9 in Tokyo time

rows.sort(key=lambda r: r["start_utc"])
with open(os.path.join(HERE, "golden_sits.csv"), "w", newline="") as f:
    w = csv.DictWriter(f, fieldnames=["id", "start_utc", "zone", "planned_sec", "actual_sec"])
    w.writeheader(); w.writerows(rows)

# ---- expected values, by the rules in docs/design.md section 5 and 3.6 ----
def local(r):
    return datetime.strptime(r["start_utc"], "%Y-%m-%dT%H:%M:%SZ").replace(tzinfo=timezone.utc).astimezone(ZoneInfo(r["zone"]))

day_sec = defaultdict(int)
for r in rows: day_sec[local(r).date()] += r["actual_sec"]
days = set(day_sec)

def streak(today):
    x = today if today in days else today - timedelta(days=1)
    n = 0
    while x in days: n += 1; x -= timedelta(days=1)
    return n

def best_streak():
    best = 0
    for x in days:
        if x - timedelta(days=1) not in days:
            n, y = 0, x
            while y in days: n += 1; y += timedelta(days=1)
            best = max(best, n)
    return best

total = sum(r["actual_sec"] for r in rows)
first = min(days)
last28 = sum(s for dd, s in day_sec.items() if TODAY - timedelta(days=27) <= dd <= TODAY)
month_days = [date(2026, 11, i) for i in range(1, 28)]
month_sat = sum(1 for dd in month_days if dd in days)
month_sec = sum(day_sec.get(dd, 0) for dd in month_days)
oct_days = [date(2026, 10, i) for i in range(1, 32)]
# Calendar shades relative to the user's usual day (owner, 1 Dec 2026): the median of the minutes sat on every day with
# a sit; under half of it 1, under it 2, under 1.5 times it 3, else 4.
_mins = sorted(sec // 60 for sec in day_sec.values() if sec > 0)
usual = (_mins[len(_mins) // 2] + _mins[(len(_mins) - 1) // 2]) / 2
level = lambda m: 0 if m <= 0 else 1 if m * 2 < usual else 2 if m < usual else 3 if m * 2 < usual * 3 else 4
# Time sat by day, week or month (owner, 2 Dec 2026): every period from the first sit's to today's, oldest first, empty
# periods included; weeks start on Monday. The axis is fixed for the whole history of one span: a round step with at
# most five of them reaching the tallest bar (days in minutes, weeks and months in hours).
def period_key(dd, span):
    return dd if span == "day" else dd - timedelta(days=dd.weekday()) if span == "week" else dd.replace(day=1)

def next_key(k, span):
    if span == "day": return k + timedelta(days=1)
    if span == "week": return k + timedelta(weeks=1)
    return (k.replace(day=28) + timedelta(days=4)).replace(day=1)

STEPS = {"day": [5, 10, 15, 30, 60, 120], "week": [1, 2, 5, 10, 20, 50, 100, 200], "month": [1, 2, 5, 10, 20, 50, 100, 200]}
periods = {}
for span in ("day", "week", "month"):
    acc = defaultdict(int)
    for dd, s in day_sec.items(): acc[period_key(dd, span)] += s
    k, end, out = period_key(first, span), period_key(TODAY, span), []
    while k <= end:
        out.append([k.isoformat(), acc.get(k, 0)]); k = next_key(k, span)
    unit = 60 if span == "day" else 3600
    top_value = max(sec for _, sec in out) / unit
    step = next((x for x in STEPS[span] if x * 5 >= top_value), STEPS[span][-1])
    top = max(step, -(-top_value // step) * step)
    periods[span] = {"first": out[0][0], "count": len(out), "last3_sec": [sec for _, sec in out[-3:]],
                     "sum_sec": sum(sec for _, sec in out), "empty": sum(1 for _, sec in out if sec == 0),
                     "axis_top": int(top), "axis_step": step}
hours = [0] * 24
for r in rows: hours[local(r).hour] += 1
# How long you sit (owner, 1 Dec 2026): minutes actually sat, rounded down, in eleven fixed bars
EDGES = [5, 10, 15, 20, 25, 30, 45, 60, 90, 120, 240]
minutes_bars = {str(e): 0 for e in EDGES}
for r in rows:
    m = r["actual_sec"] // 60
    minutes_bars[str(next((e for e in EDGES if m <= e), 240))] += 1
planned_counts = defaultdict(int)
for r in rows: planned_counts[r["planned_sec"] // 60] += 1
year_days = [date(2026, 1, 1) + timedelta(days=i) for i in range((TODAY - date(2026, 1, 1)).days + 1)]

def best_period(keyf):
    acc = defaultdict(int)
    for dd, s in day_sec.items(): acc[keyf(dd)] += s
    k = max(acc, key=lambda x: (acc[x], x)); return k, acc[k]

bd = max(day_sec, key=lambda x: (day_sec[x], x))
bw = best_period(lambda dd: (dd - timedelta(days=dd.weekday())).isoformat())
bm = best_period(lambda dd: f"{dd.year}-{dd.month:02d}")
longest = max(rows, key=lambda r: (r["actual_sec"], r["start_utc"]))

exp = {
    "today": TODAY.isoformat(), "rows": len(rows),
    "total_sec": total, "total_hours_shown": total // 3600,
    "streak_today_before_sitting": streak(TODAY),
    "streak_if_sat_today": streak(TODAY) + 1,
    "streak_tomorrow_without_sitting_today": 0,
    "best_streak": best_streak(),
    "avg_min_per_day_28": (last28 // 60) // 28,
    "first_sit_day": first.isoformat(),
    "nov_summary": {"days_sat": month_sat, "of_days": 27, "minutes": month_sec // 60},
    "oct_summary": {"days_sat": sum(1 for dd in oct_days if dd in days), "of_days": 31, "minutes": sum(day_sec.get(dd, 0) for dd in oct_days) // 60},
    "usual_day_minutes": usual,
    "oct_levels": {dd.day: level(day_sec.get(dd, 0) // 60) for dd in oct_days},
    "edge_days": {"edge-midnight": "2026-10-20", "edge-across": "2026-10-21", "edge-tokyo_hour": 9},
    "periods": periods,
    "year_2026": {"days_sat": sum(1 for dd in year_days if dd in days), "of_days": len(year_days), "hours": sum(day_sec.get(dd, 0) for dd in year_days) // 3600},
    "sits_by_hour": hours,
    "sits_by_planned_minutes": dict(sorted(planned_counts.items())),
    "minutes_sat_bars": minutes_bars,
    "records": {"longest_sit": {"id": longest["id"], "minutes": longest["actual_sec"] // 60},
                "best_day": {"date": bd.isoformat(), "minutes": day_sec[bd] // 60},
                "best_week_monday": {"date": bw[0], "minutes": bw[1] // 60},
                "best_month": {"month": bm[0], "minutes": bm[1] // 60},
                "longest_streak_days": best_streak()},
}
with open(os.path.join(HERE, "golden_expected.json"), "w") as f: json.dump(exp, f, indent=1, ensure_ascii=False)
print(json.dumps({k: v for k, v in exp.items() if k not in ("oct_levels", "sits_by_hour")}, indent=1))
