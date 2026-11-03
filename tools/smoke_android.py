#!/usr/bin/env python3
"""Read-only emulator QA. Never submits credentials, signup, email, quest or bank writes."""
import argparse,json,re,subprocess,time,xml.etree.ElementTree as ET
from pathlib import Path
p=argparse.ArgumentParser();p.add_argument('--adb',default='adb');p.add_argument('--out',type=Path,default=Path('.local/account-smoke'));args=p.parse_args();args.out.mkdir(parents=True,exist_ok=True)
package='org.chargajoe.chajajwo'
def adb(*words):return subprocess.check_output([args.adb,*words],timeout=30)
def tree():
 adb('shell','uiautomator','dump','/sdcard/account-smoke.xml')
 return ET.fromstring(adb('shell','cat','/sdcard/account-smoke.xml').decode('utf-8'))
def match(value,root=None):
 root=tree() if root is None else root
 for n in root.iter('node'):
  if n.get('text')==value or n.get('content-desc')==value:return n
 return None
def button(value):
 for n in tree().iter('node'):
  if n.get('class')=='android.widget.Button' and n.get('text')==value:return n
 raise AssertionError('Missing button: '+value)
def expect(value):
 for _ in range(8):
  n=match(value)
  if n is not None:print('PASS visible:',value,flush=True);return n
  time.sleep(.5)
 raise AssertionError('Missing: '+value)
def tapnode(n):
 x1,y1,x2,y2=map(int,re.findall(r'\d+',n.get('bounds')));assert x2>x1 and y2>y1
 adb('shell','input','tap',str((x1+x2)//2),str((y1+y2)//2))
def tap(value):tapnode(expect(value))
def reveal(value,up=True):
 for _ in range(5):
  n=match(value)
  if n is not None:return n
  adb('shell','input','swipe','600', '2050' if up else '700','600','700' if up else '2050','400')
 raise AssertionError('Cannot reveal: '+value)
def shot(name):args.out.joinpath(name+'.png').write_bytes(adb('exec-out','screencap','-p'))
def launch(preview=False,screen='home'):
 adb('shell','am','force-stop',package)
 words=['shell','am','start','-W','-n',package+'/.MainActivity']
 if preview:words+=['--ez','preview_content','true','--es','screen',screen]
 adb(*words)
before_crashes=adb('logcat','-d','-b','crash','-t','100').decode('utf-8',errors='replace')
results=[]
launch();expect('로그인');assert match('홈') is None;assert match('캠퍼스의 부탁을, 함께 해결해요.') is None
assert button('로그인').get('enabled')=='false';shot('01-login');results.append('Auth-first entry; no home tabs or guest access')
# Input validation only: never tap the enabled login action.
root=tree();fields=[n for n in root.iter('node') if n.get('class')=='android.widget.EditText']
tapnode(fields[0]);adb('shell','input','text','preview@example.invalid')
root=tree();fields=[n for n in root.iter('node') if n.get('class')=='android.widget.EditText'];tapnode(fields[1]);adb('shell','input','text','preview-only-password')
adb('shell','input','keyevent','4');assert button('로그인').get('enabled')=='true'
results.append('Valid email/password enables login without submitting credentials')
launch();expect('로그인')

tap('회원가입');expect('[필수] 만 19세 이상입니다');assert expect('동의하고 가입하기').get('enabled')=='false';shot('02-signup')
tapnode(reveal('개인정보 처리방침'));expect('문서 버전 '+next(p['version'] for p in json.loads(Path('app/src/main/assets/account-policies.json').read_text()) if p['kind']=='privacy'));shot('03-privacy');adb('shell','input','keyevent','4')
tapnode(reveal('로그인으로 돌아가기',up=False));expect('로그인');results.append('Signup return, disabled consent submission and pre-auth privacy')
tap('비밀번호 찾기');expect('비밀번호 재설정');assert expect('재설정 메일 받기').get('enabled')=='false';shot('04-reset');adb('shell','input','keyevent','4')
tapnode(reveal('카카오 QR 로그인'));expect('카카오 화면에서 ‘QR코드 로그인’을 선택해 주세요.');assert expect('동의하고 계속').get('enabled')=='false';shot('05-kakao-qr-guide');adb('shell','input','keyevent','4');results.append('Reset validation; official QR guide and explicit consent gate')
# A callback with no device verifier must not establish a session.
adb('shell','am','start','-W','-a','android.intent.action.VIEW','-d','org.chargajoe.chajajwo://auth/callback?code=emulator-invalid-code',package)
expect('인증을 요청한 기기에서 다시 시도해 주세요.');assert match('홈') is None;shot('06-callback-rejected');results.append('No-verifier callback rejected; no session or home created')
# DEBUG-only public preview does not set tokens or grant server permissions.
launch(True,'quests');expect('퀘스트');expect('오가는 길에, 작은 도움');shot('07-server-quests')
tap('내 퀘스트');expect('로그인');results.append('Private quest access returns to auth even in DEBUG public preview')
launch(True,'me');expect('내 정보');expect('닉네임·계정 관리');shot('08-profile')
tap('나의 거래');expect('로그인');results.append('Private transaction access is authenticated')
crashes=adb('logcat','-d','-b','crash','-t','100').decode('utf-8',errors='replace')
# Only report this app's current crash evidence; test does not clear device logs.
new_crashes='\\n'.join(line for line in crashes.splitlines() if line not in before_crashes.splitlines())
assert 'Process: '+package not in new_crashes,new_crashes
launch();expect('로그인')
args.out.joinpath('report.json').write_text(json.dumps({'passed':results,'limits':['No real OAuth grant or QR scan','No real signup, auth email delivery, account deletion or financial writes','Authenticated quest roles use the shared server RPC contracts; no production actors were created']},ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
print('PASS:',len(results),'read-only emulator flows',flush=True)
