#!/usr/bin/env python3
"""ADB smoke test on a disposable emulator. No production login or writes."""
import argparse,json,re,subprocess,time,xml.etree.ElementTree as ET
from pathlib import Path
p=argparse.ArgumentParser();p.add_argument('--adb',default='adb');p.add_argument('--out',type=Path,default=Path('.local/smoke'));args=p.parse_args();args.out.mkdir(parents=True,exist_ok=True)
def adb(*words):
 return subprocess.check_output([args.adb,*words],timeout=25)
def tree():
 adb('shell','uiautomator','dump','/sdcard/parity-smoke.xml')
 return ET.fromstring(adb('shell','cat','/sdcard/parity-smoke.xml').decode('utf-8'))
def find(value,root=None):
 root=tree() if root is None else root
 for n in root.iter('node'):
  if n.get('content-desc')==value:return n
 for n in root.iter('node'):
  if n.get('text')==value:return n
 raise AssertionError('Visible control missing: '+value)
def tapnode(node):
 x1,y1,x2,y2=map(int,re.findall(r'\d+',node.get('bounds')));adb('shell','input','tap',str((x1+x2)//2),str((y1+y2)//2))
def tap(value):tapnode(find(value))
def screenshot(name):
 args.out.joinpath(name+'.png').write_bytes(adb('exec-out','screencap','-p'))
def expect(fragment):
 for attempt in range(5):
  root=tree();denied=False
  for node in root.iter('node'):
   if 'permission_deny' in node.get('resource-id',''):
    tapnode(node);denied=True;break
  if denied:continue
  texts=[node.get('text','') for node in root.iter('node')]
  if any(fragment in text for text in texts):
   args.out.joinpath('latest.xml').write_text(ET.tostring(root,encoding='unicode'),encoding='utf-8')
   print('PASS visible:',fragment,flush=True);return root
 raise AssertionError((fragment,texts))
results=[]
root=tree()
for n in root.iter('node'):
 if 'permission_deny' in n.get('resource-id',''):tapnode(n);results.append('Location denial handled');break
expect('홈');screenshot('01-home')
tap('퀘스트');expect('오가는 길에');screenshot('02-quests')
tap('자료 프린트해서 16동에 가져다주세요');expect('퀘스트 수락');tap('퀘스트 수락');expect('수락 완료');screenshot('03-quest-accepted');tap('닫기');results.append('First-come quest acceptance')
tap('결과 보상');tap('중앙도서관에서 에어팟을 잃어버렸어요');root=expect('결과 제출')
for n in root.iter('node'):
 if n.get('class')=='android.widget.EditText':tapnode(n);break
adb('shell','input','text','found_at_library_information_desk');adb('shell','input','keyevent','4');tap('결과 제출');expect('결과 확인 대기');screenshot('04-result-pending');tap('닫기');results.append('Result quest submission')
tap('식당');expect('서울대 관악캠퍼스');screenshot('05-dining');results.append('Dining list')
tap('분실물');expect('학교 안에서');screenshot('06-lost-found');tap('발견된 물건');expect('로그인');results.append('Lost-found auth boundary')
tap('사랑방');expect('서울대 구성원의 이야기가 모이는 곳');screenshot('07-community');results.append('Community auth boundary')
tap('내 정보');expect('내 분실물 신고와 의뢰 관리');screenshot('08-profile');results.append('Profile navigation')
adb('shell','input','keyevent','4');expect('내 주변 퀘스트');results.append('Android system back returns home')
args.out.joinpath('report.json').write_text(json.dumps({'passed':results,'limits':['Map pixels are reviewed separately from accessibility checks','Authenticated production writes were not exercised']},ensure_ascii=False,indent=2),encoding='utf-8')
print(json.dumps(results,ensure_ascii=False),flush=True)
