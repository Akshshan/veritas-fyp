import urllib.request
import json
import time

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

# 2. Create Case
case_payload = {
    'title': 'Unauthorized Server Room Access',
    'caseNumber': 'SR-2026-001',
    'incidentDate': '2026-09-28',
    'status': 'OPEN',
    'leadInvestigator': 'admin@gmail.com'
}
req = urllib.request.Request(f'{BASE_URL}/cases', data=json.dumps(case_payload).encode('utf-8'), headers=headers)
with urllib.request.urlopen(req) as res:
    case_res = json.loads(res.read().decode('utf-8'))
    case_id = case_res['data']['id']
    print(f"Created Case #{case_id}: {case_payload['title']}")

# 3. Add 6 Statements
statements = [
    {
        'speakerName': 'Vikram',
        'role': 'WITNESS',
        'language': 'en',
        'statementDate': '2026-09-28',
        'statementTime': '21:00:00',
        'originalText': 'I was at the reception desk from 8 PM to 11 PM. At 9 PM I saw Suresh entering the server room.'
    },
    {
        'speakerName': 'Suresh',
        'role': 'ACCUSED',
        'language': 'en',
        'statementDate': '2026-09-28',
        'statementTime': '21:00:00',
        'originalText': 'I was having tea in the cafeteria at 9 PM. I did not go near the server room. I left the building at 10 PM.'
    },
    {
        'speakerName': 'Kavitha',
        'role': 'WITNESS',
        'language': 'en',
        'statementDate': '2026-09-28',
        'statementTime': '21:00:00',
        'originalText': 'I was having dinner with Suresh in the canteen at 9 PM. He was with me the whole time.'
    },
    {
        'speakerName': 'Vikram',
        'role': 'WITNESS',
        'language': 'en',
        'statementDate': '2026-09-28',
        'statementTime': '21:00:00',
        'originalText': 'I was at the reception desk until 10:30 PM. At 9 PM I saw Suresh standing near the server room door with a laptop bag.'
    },
    {
        'speakerName': 'Meena',
        'role': 'WITNESS',
        'language': 'ta',
        'statementDate': '2026-09-28',
        'statementTime': '21:00:00',
        'originalText': 'இரவு 9 மணிக்கு சுரேஷ் சர்வர் அறை கதவு அருகில் நின்று கொண்டிருந்தார். அவரிடம் ஒரு லேப்டாப் பை இருந்தது.'
    },
    {
        'speakerName': 'Ramesh',
        'role': 'WITNESS',
        'language': 'ta',
        'statementDate': '2026-09-28',
        'statementTime': '12:00:00',
        'originalText': 'மதியம் 12 மணிக்கு ரமேஷ் அலுவலகத்தில் இருந்தார். அவர் கைகளில் ஒரு கடிதம் வைத்திருந்தார்.'
    }
]

for stmt in statements:
    print(f"Adding statement for {stmt['speakerName']} ({stmt['language']})...")
    req = urllib.request.Request(f'{BASE_URL}/cases/{case_id}/statements', data=json.dumps(stmt).encode('utf-8'), headers=headers)
    with urllib.request.urlopen(req) as res:
        res_data = json.loads(res.read().decode('utf-8'))['data']
        print(f" -> Stmt #{res_data['id']}: speaker={res_data['speakerName']}, lang={res_data['language']}, translatedText={res_data.get('translatedText')}, conf={res_data.get('translationConfidence')}")

# 4. Run Analysis
print("\nRunning contradiction analysis...")
req = urllib.request.Request(f'{BASE_URL}/cases/{case_id}/analysis/run', data=b'{}', headers=headers)
with urllib.request.urlopen(req) as res:
    analysis_res = json.loads(res.read().decode('utf-8'))
    print("Analysis run response:", analysis_res.get('message'))

# 5. Fetch Contradictions
req = urllib.request.Request(f'{BASE_URL}/cases/{case_id}/contradictions', headers=headers)
with urllib.request.urlopen(req) as res:
    findings = json.loads(res.read().decode('utf-8'))['data']
    print(f"\nTotal findings in Case #{case_id}: {len(findings)}\n")
    for i, item in enumerate(findings, 1):
        print(f"Finding {i} [{item.get('classification')}]:")
        print(f"   Explanation: {item.get('explanation')}")
        print(f"   Conflict Terms: {item.get('conflictTerms')}")
        print(f"   Confidence: {item.get('confidenceScore')} | Engine: {item.get('engineUsed')}")
        print(f"   Source: \"{item.get('sourceSentence')}\"")
        print(f"   Target: \"{item.get('targetSentence')}\"")
        print()
