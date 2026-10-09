import urllib.request
import json
import sys

sys.stdout.reconfigure(encoding='utf-8')

sentences = [
    ("Sentence A (Ramesh)", "மதியம் 12 மணிக்கு ரமேஷ் அலுவலகத்தில் இருந்தார். அவர் கைகளில் ஒரு கடிதம் வைத்திருந்தார்."),
    ("Sentence B (Kamala)", "காலை 7 மணிக்கு கமலா வீட்டை விட்டு கிளம்பினார். அவள் ஒரு சிவப்பு கார் ஓட்டினாள்."),
    ("Sentence C (Senthil)", "மாலை 6 மணிக்கு செந்தில் கடையில் இருந்தார். அவன் பணம் எடுக்கவில்லை.")
]

for label, text in sentences:
    req = urllib.request.Request(
        'http://127.0.0.1:8000/translate',
        data=json.dumps({'text': text, 'sourceLang': 'ta', 'targetLang': 'en'}).encode('utf-8'),
        headers={'Content-Type': 'application/json'}
    )
    with urllib.request.urlopen(req) as res:
        data = json.loads(res.read().decode('utf-8'))
        print(f"{label}:")
        print(f"  Input:          {text}")
        print(f"  TranslatedText: {data.get('translatedText')}")
        print(f"  Confidence:     {data.get('confidence')}")
        print(f"  Engine:         {data.get('engine')}")
        print(f"  Success:        {data.get('success')}")
        print()
