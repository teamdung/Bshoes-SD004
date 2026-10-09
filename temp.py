import json
with open('doc/issues/issues.json', 'r', encoding='utf-8') as f:
    data = json.load(f)
for issue in data:
    if issue['member'] == 'Hiếu' and issue['status'] != 'Hoàn thành':
        print(f"{issue['uc']} - {issue['title']} ({issue['status']})")
