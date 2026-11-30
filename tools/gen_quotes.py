import json, sys
out = []
seen = set()
for fn in ("tools/quotes_main.txt", "tools/quotes_rest.txt"):
    for line in open(fn, encoding="utf-8"):
        line = line.strip()
        if not line:
            continue
        parts = line.split("|", 2)
        assert len(parts) == 3 and parts[0] in ("m", "r"), line
        k, a, t = parts
        if t in seen:
            continue
        seen.add(t)
        out.append({"k": k, "a": a, "t": t})
json.dump(out, open("app/src/main/assets/quotes.json", "w", encoding="utf-8"), ensure_ascii=False, indent=0)
m = sum(1 for q in out if q["k"] == "m"); r = len(out) - m
print("main", m, "rest", r, "total", len(out))
