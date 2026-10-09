import urllib.request
import json
import sys

sys.stdout.reconfigure(encoding='utf-8')

auth_req = urllib.request.Request(
    'http://localhost:8080/api/auth/login',
    data=json.dumps({'email': 'admin@gmail.com', 'password': 'Admin@Veritas2026'}).encode('utf-8'),
    headers={'Content-Type': 'application/json'}
)
with urllib.request.urlopen(auth_req) as res:
    token = json.loads(res.read().decode('utf-8'))['data']['token']

req = urllib.request.Request('http://localhost:8080/api/cases', headers={'Authorization': f'Bearer {token}'})
with urllib.request.urlopen(req) as res:
    cases = json.loads(res.read().decode('utf-8'))['data']

for c in cases:
    cid = c['id']
    print(f"=== Case {cid}: {c['title']} ===")
    sreq = urllib.request.Request(f'http://localhost:8080/api/cases/{cid}/statements', headers={'Authorization': f'Bearer {token}'})
    with urllib.request.urlopen(sreq) as sres:
        stmts = json.loads(sres.read().decode('utf-8'))['data']
        for s in stmts:
            print(f" - [{s['id']}] {s['speakerName']} ({s['role']}, lang={s['language']}, time={s.get('statementTime')}):")
            print(f"     Original: {s.get('originalText')}")
            print(f"     Translated: {s.get('translatedText')}")
