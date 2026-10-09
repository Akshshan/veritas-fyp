import requests

login_resp = requests.post("http://localhost:8080/api/auth/login", json={"email": "admin@gmail.com", "password": "Admin@Veritas2026"})
token = login_resp.json()["data"]["token"]
headers = {"Authorization": f"Bearer {token}"}

cases = requests.get("http://localhost:8080/api/cases", headers=headers).json().get("data", [])
print(f"Total cases: {len(cases)}")
for c in cases:
    print(f"Case ID: {c['id']}, Number: {c['caseNumber']}, Title: {c['title']}")
    stmts = requests.get(f"http://localhost:8080/api/cases/{c['id']}/statements", headers=headers).json().get("data", [])
    print(f"  Statements ({len(stmts)}):")
    for s in stmts:
        print(f"    - [{s['id']}] {s['speakerName']} ({s['role']}): {s['originalText'][:60]}... (lang: {s['language']})")
