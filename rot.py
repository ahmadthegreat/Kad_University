import json, urllib.request, urllib.error, time

BASE = "http://localhost:8080"

def chat(q, pid):
    req = urllib.request.Request(BASE + "/api/chat", data=json.dumps({"uniId": "um", "question": q, "playerId": pid}).encode(), headers={"Content-Type": "application/json"})
    t0 = time.time()
    try:
        r = json.load(urllib.request.urlopen(req, timeout=500))
        return r, time.time() - t0, None
    except urllib.error.HTTPError as e:
        return None, time.time() - t0, json.loads(e.read().decode())["error"]

# 1. AI answer (rotation in action)
r, t, e = chat("What are the qualifications to study AI there?", "rot1")
print(f"1. AI answer ({t:.0f}s): src={r['source'] if r else 'ERR'}")
print("   ", (r["answer"][:180] if r else e[:150]))
print("    sources:", len(r.get("sources", [])) if r else "-")

# 2. follow-up
r, t, e = chat("Is student life fun there?", "rot1")
print(f"2. follow-up ({t:.0f}s): src={r['source'] if r else 'ERR'}")
print("   ", (r["answer"][:150] if r else e[:150]))

# 3. off-topic still rejected
r, t, e = chat("What is the capital of France?", "rot1")
print(f"3. off-topic: rejected={e is not None} | {e[:70] if e else r['answer'][:70]}")

print("\n=== server.log (key rotation activity) ===")
log = open(r"unipacks\server.log", encoding="utf-8", errors="ignore").read()
i = log.find("[KeyPool]")
print(log[i:i+500] if i >= 0 else "(no failover events — keys succeeded on first try)")
