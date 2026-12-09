import json, urllib.request, urllib.error, time

# post-optimization smoke test: server alive, photos serve, chat works
BASE = "http://localhost:8080"

# 1. renamed photos serve (one former png)
r = urllib.request.urlopen(BASE + "/img/must.jpg", timeout=10)
print("renamed photo serves:", r.status, r.headers.get("Content-Type"))

# 2. AI chat still answers
req = urllib.request.Request(BASE + "/api/chat", data=json.dumps({"uniId": "um", "question": "How big is the campus?", "playerId": "opt"}).encode(), headers={"Content-Type": "application/json"})
d = json.load(urllib.request.urlopen(req, timeout=180))
print("AI chat: src=" + d["source"], "|", d["answer"][:100])
