import urllib.request
import json
import sys

sys.stdout.reconfigure(encoding='utf-8')

BASE_URL = 'http://localhost:8080/api'

# 1. Login
login_req = urllib.request.Request(
    f'{BASE_URL}/auth/login',
    data=json.dumps({'email': 'admin@gmail.com', 'password': 'Admin@Veritas2026'}).encode('utf-8'),
    headers={'Content-Type': 'application/json'}
)
with urllib.request.urlopen(login_req) as res:
    login_data = json.loads(res.read().decode('utf-8'))
    token = login_data['data']['token']

headers = {
    'Content-Type': 'application/json',
    'Authorization': f'Bearer {token}'
}

def run_test_case(case_title, case_number, ji_text, arun_text):
    print("=" * 80)
    print(f"RUNNING: {case_title} ({case_number})")
    print("=" * 80)
    print(f"Ji's statement:   \"{ji_text}\"")
    print(f"Arun's statement: \"{arun_text}\"")
    print()

    # Create Case
    case_payload = {
        'title': case_title,
        'caseNumber': case_number,
        'incidentDate': '2026-09-28',
        'status': 'OPEN',
        'leadInvestigator': 'admin@gmail.com'
    }
    req = urllib.request.Request(f'{BASE_URL}/cases', data=json.dumps(case_payload).encode('utf-8'), headers=headers)
    with urllib.request.urlopen(req) as res:
        case_id = json.loads(res.read().decode('utf-8'))['data']['id']

    # Add Ji
    stmt1 = {
        'speakerName': 'Ji',
        'role': 'WITNESS',
        'language': 'en',
        'statementDate': '2026-09-28',
        'statementTime': '21:00:00',
        'originalText': ji_text
    }
    req = urllib.request.Request(f'{BASE_URL}/cases/{case_id}/statements', data=json.dumps(stmt1).encode('utf-8'), headers=headers)
    urllib.request.urlopen(req)

    # Add Arun
    stmt2 = {
        'speakerName': 'Arun',
        'role': 'ACCUSED',
        'language': 'en',
        'statementDate': '2026-09-28',
        'statementTime': '21:00:00',
        'originalText': arun_text
    }
    req = urllib.request.Request(f'{BASE_URL}/cases/{case_id}/statements', data=json.dumps(stmt2).encode('utf-8'), headers=headers)
    urllib.request.urlopen(req)

    # Run Analysis
    req = urllib.request.Request(f'{BASE_URL}/cases/{case_id}/analysis/run', data=b'{}', headers=headers)
    with urllib.request.urlopen(req) as res:
        analysis_res = json.loads(res.read().decode('utf-8'))

    # Fetch Findings
    req = urllib.request.Request(f'{BASE_URL}/cases/{case_id}/contradictions', headers=headers)
    with urllib.request.urlopen(req) as res:
        findings = json.loads(res.read().decode('utf-8'))['data']

    print(f"Total findings: {len(findings)}")
    for i, item in enumerate(findings, 1):
        print(f"  Finding {i} [{item.get('classification')}]:")
        print(f"    Explanation: {item.get('explanation')}")
        print(f"    Conflict Terms: {item.get('conflictTerms')}")
        print(f"    Confidence: {item.get('confidenceScore')} | Engine: {item.get('engineUsed')}")
        print(f"    Source: \"{item.get('sourceSentence')}\"")
        print(f"    Target: \"{item.get('targetSentence')}\"")
    print()

# Test 4: Backward time inheritance (denial BEFORE time)
run_test_case(
    case_title="Test 4: Backward Time Inheritance (Denial first, time after)",
    case_number="CASE-TIME-BACKWARD-01",
    ji_text="I saw Arun take the laptop at 9 PM. He claims he was reading a book.",
    arun_text="I never touched the laptop. I was reading a book at 9 PM."
)

# Test 5: Forward time inheritance (time BEFORE denial)
run_test_case(
    case_title="Test 5: Forward Time Inheritance (Time first, denial after)",
    case_number="CASE-TIME-FORWARD-01",
    ji_text="I saw Arun take the laptop at 9 PM. He claims he was reading a book.",
    arun_text="I was reading a book at 9 PM. I never touched the laptop."
)
