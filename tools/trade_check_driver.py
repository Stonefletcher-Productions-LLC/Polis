"""Trade-check side driver for twopc (test tooling only). Usage: python driver.py <inst dir> <total steps> <log file>

Waits for the host's Go, asks the host for its depots and trade keys, then by host step sends the autopilot actions
below to the host (inst/1) and the joiner (inst/2) alternately, changes the speed (host 'speed', joiner 'press'),
and asks both PCs for a trade probe at quiet steps (no change in the 1500 steps before)."""
import json, pathlib, re, sys, time

inst = pathlib.Path(sys.argv[1])
TOTAL = int(sys.argv[2])
OUT = open(sys.argv[3], "a", encoding="utf-8")
EV = {"host": inst / "1/songsofsyx/sosgsgmp/autopilot/events.jsonl",
      "join": inst / "2/songsofsyx/sosgsgmp/autopilot/events.jsonl"}


def log(*a):
    line = time.strftime("%H:%M:%S ") + " ".join(str(x) for x in a)
    print(line, flush=True)
    OUT.write(line + "\n")
    OUT.flush()


def cmd(who, c):
    with open(EV[who].parent / "command.txt", "a", encoding="utf-8") as f:
        f.write(c + "\n")
    log("SEND", who, c)


def events(who):
    try:
        lines = EV[who].read_text(encoding="utf-8").splitlines()
    except FileNotFoundError:
        return []
    out = []
    for l in lines:
        try:
            out.append(json.loads(l))
        except Exception:
            pass
    return out


def step_of(evs):
    s = [e["step"] for e in evs if e.get("event") in ("hash", "status", "cmd") and "step" in e]
    return max(s) if s else -1


def ended(evs):
    return any(e.get("event") in ("done", "closed", "desyncexit", "quitexit", "mismatch") for e in evs)


# speeds by host step: (from step, who presses, speed)
SPEEDS = [(0, "host", 5), (2500, "host", 25), (6000, "join", 1), (7500, "host", 5), (10000, "join", 25),
          (14000, "host", 1), (15500, "host", 5), (19000, "join", 25), (23000, "host", 1), (24500, "join", 5),
          (26500, "host", 25), (TOTAL - 3500, "host", 5)]
PROBES = [13000, 22500, TOTAL - 1200]  # quiet steps: no change in the 1500 steps before each
QUIET = 1500

t0 = time.time()
while True:
    h = events("host")
    if any(e.get("event") == "go" for e in h):
        break
    if time.time() - t0 > 900:
        log("no Go after 15 min"); sys.exit(1)
    time.sleep(1)
log("Go seen")
while step_of(events("host")) < 200:
    time.sleep(0.5)
cmd("host", "depots")
cmd("host", "buildroom export 8 8 4")
cmd("join", "buildroom import 8 8 4")
cmd("host", "tradeprobe")
cmd("join", "tradeprobe")
info = probe = None
while info is None or probe is None:
    for e in events("host"):
        if e.get("event") == "cmd" and e.get("action") == "depots":
            info = e["result"]
        if e.get("event") == "cmd" and e.get("action") == "tradeprobe":
            probe = e["result"]
    time.sleep(0.5)
log("DEPOTS", info)
nI, nE, nS = (int(x) for x in re.findall(r"import (\d+) export (\d+) stockpile (\d+)", info)[0])
keys = re.findall(r"(\S+)=\d+/\d+/\d+/\d+/\d+", probe.split("| trade ")[1])
pref = ["BREAD", "MEAT", "GRAIN", "FISH", "VEGETABLE", "FRUIT", "WOOD", "STONE", "FURNITURE", "CLOTHES", "TOOL", "COAL"]
R = [k for p in pref for k in keys if k.upper() in (p, "RES_" + p)]
R = (R + [k for k in keys if k not in R])[:6]
RES = [k[4:] if k.upper().startswith("RES_") else k for k in R]
log("TRADABLES", R, "RESOURCES", RES)

seq = []  # the category sequence each slot walks
for k in ("buylimit", "buyprice", "buymoney", "selllimit", "sellprice"):
    seq.append(("tradeset", k))
seq += [("importres",), ("exportres",), ("exportradius",)]
if nS: seq += [("stockcrates",), ("stockspecial",), ("stockstoring",), ("stockfetching",)]
seq += [("npcdeal", "buy"), ("npcdeal", "sell")]
VALS = {"buylimit": [40, 120, 0, 300, 75], "buyprice": [500, 90, 2500, 140, 60], "buymoney": [2000, 500, 15000, 1, 7000],
        "selllimit": [30, 0, 250, 100, 10], "sellprice": [200, 15, 900, 60, 350]}


def action(i):
    c = seq[i % len(seq)]
    if c[0] in ("importres",) and not nI or c[0] in ("exportres", "exportradius") and not nE:
        c = seq[i % 5]  # no such depot yet: a trade setting instead
    n = i // len(seq)
    r = R[(i + n) % len(R)]
    rs = RES[(i + n) % len(RES)]
    if c[0] == "tradeset":
        return "tradeset %s %s %d" % (c[1], r, VALS[c[1]][(i + n) % 5])
    if c[0] == "importres":
        return "importres %d %s" % (n % nI, rs if n % 4 != 3 else "none")
    if c[0] == "exportres":
        return "exportres %d %s" % (n % nE, rs)
    if c[0] == "exportradius":
        return "exportradius %d %d" % (n % nE, [30, 100, 55, 10, 80][n % 5])
    if c[0] == "stockcrates":
        return "stockcrates %d %s %d" % (n % nS, rs, [2, 0, 4, 1][n % 4])
    if c[0] == "stockspecial":
        return "stockspecial %d %s %d" % (n % nS, rs, [5, 0, 12, 3][n % 4])
    if c[0] == "stockstoring":
        return "stockstoring %d %d" % (n % nS, n % 2)
    if c[0] == "stockfetching":
        return "stockfetching %d %d" % (n % nS, (n + 1) % 2)
    return "npcdeal %s auto %d" % (c[1], [10, 5, 20][n % 3])


slots = []
s = 400
i = 0
while s < TOTAL - 1500 - QUIET:
    if not any(p - QUIET <= s <= p for p in PROBES):
        slots.append((s, "host" if i % 2 == 0 else "join", i))
        i += 1
    s += 150
log("SLOTS", len(slots), "host", sum(1 for x in slots if x[1] == "host"), "join", sum(1 for x in slots if x[1] == "join"))
sent_slots = 0
sent_speed = 0
sent_probe = 0
asked = -10**9
while True:
    if not (nI and nE):
        for e in events("host")[::-1]:
            if e.get("event") == "cmd" and e.get("action") == "depots":
                m = re.findall(r"import (\d+) export (\d+)", e["result"])
                if m and (int(m[0][0]), int(m[0][1])) != (nI, nE):
                    nI, nE = int(m[0][0]), int(m[0][1])
                    log("DEPOTS now import %d export %d" % (nI, nE))
                break
    h = events("host")
    if ended(h):
        break
    st = step_of(h)
    if not (nI and nE) and st - asked >= 500:
        asked = st
        cmd("host", "depots")
    while sent_speed < len(SPEEDS) and st >= SPEEDS[sent_speed][0]:
        _, who, sp = SPEEDS[sent_speed]
        cmd(who, ("speed %d" if who == "host" else "press %d") % sp)
        sent_speed += 1
    while sent_slots < len(slots) and st >= slots[sent_slots][0]:
        _, who, k = slots[sent_slots]
        cmd(who, action(k))
        sent_slots += 1
    while sent_probe < len(PROBES) and st >= PROBES[sent_probe] - QUIET + 300:
        cmd("host", "probeat %d" % PROBES[sent_probe])
        cmd("join", "probeat %d" % PROBES[sent_probe])
        sent_probe += 1
    time.sleep(0.3)
log("run ended; sent", sent_slots, "changes,", sent_speed, "speed changes,", sent_probe, "probes")
time.sleep(3)
P = {w: [e for e in events(w) if e.get("event") == "tradeprobe"] for w in ("host", "join")}
for k in range(max(len(P["host"]), len(P["join"]))):
    a = P["host"][k]["probe"] if k < len(P["host"]) else ""
    b = P["join"][k]["probe"] if k < len(P["join"]) else ""
    log("PROBE %d host step %s: %s" % (k, P["host"][k]["step"] if a else "-", a[:60]))
    log("PROBE %d join step %s: %s" % (k, P["join"][k]["step"] if b else "-", b[:60]))
    strip = lambda x: re.sub(r" step \d+ treasury -?\d+", "", x)
    if strip(a) == strip(b) and a:
        log("PROBE %d SAME (settings, depots, stockpiles identical)" % k)
    else:
        ta, tb = strip(a).split(), strip(b).split()
        log("PROBE %d DIFFERENT:" % k, [x for x in ta if x not in tb][:20], "vs", [x for x in tb if x not in ta][:20])
counts = {}
for w in ("host", "join"):
    for e in events(w):
        if e.get("event") == "cmd":
            act = e["action"].split()[0]
            counts.setdefault(w, {}).setdefault(act, [0, 0])
            counts[w][act][0] += 1
            r = e.get("result", "")
            if act not in ("tradeprobe", "probeat", "depots") and (r.startswith("refused") or r.startswith("failed")
                                                                     or r.endswith("false") or r.startswith("unknown")):
                counts[w][act][1] += 1
                log("NOTE", w, e["action"], "->", r[:200])
log("CMD COUNTS (sent, refused/failed/not-captured):", json.dumps(counts))
for w in ("host", "join"):
    for e in events(w):
        if e.get("event") == "cmd" and e["action"].startswith("npcdeal"):
            log("DEAL", w, e["step"], e["action"], "->", e["result"][:160])
