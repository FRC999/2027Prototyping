from pathlib import Path
import re,html
from reportlab.pdfgen import canvas
from reportlab.lib.colors import HexColor as color
from reportlab.pdfbase import pdfmetrics as fm
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.lib.styles import ParagraphStyle
from reportlab.platypus import Paragraph
# Windows, Python 3 + ReportLab. Rebuild the checked-in student packet from Markdown.
root=Path(__file__).resolve().parents[1]
for k,f in [('R','calibri'),('B','calibrib'),('M','consola'),('MB','consolab'),('H','segoeuib')]:
 fm.registerFont(TTFont(k,'C:/Windows/Fonts/'+f+'.ttf'))
for k,b in [('R','B'),('M','MB')]:fm.registerFontFamily(k,normal=k,bold=b,italic=k,boldItalic=b)
out=root/'POST_CALIBRATION.pdf'
C=canvas.Canvas(str(out),pagesize=(612,792))
C.setTitle('Team 999 | 2026 Worlds robot | Post-calibration trials')
C.setAuthor('Team 999 MechaRAMS')
ink='#172B3A'; muted='#385368'; teal='#00665E'; blue='#135881'; shade='#ECF3F4'; rule='#9FB3BB'; white='#FFFFFF'; rust='#93391F'; warm='#FBF2EB'
L=42; R=570; W=528; N=13
def txt(x,y,s,size=11,font='R',col=ink,align='left'):
 C.setFillColor(color(col));C.setFont(font,size)
 if align=='right': x-=fm.stringWidth(s,font,size)
 if align=='center': x-=fm.stringWidth(s,font,size)/2
 C.drawString(x,792-y,s)
def line(a,b,x,y,col=rule,w=.7,dash=False):
 C.setLineWidth(w);C.setStrokeColor(color(col));C.setDash([4,3] if dash else [])
 C.line(a,792-b,x,792-y);C.setDash([])
def box(x,y,w,h,bg=shade,stroke=None):
 if bg:C.setFillColor(color(bg))
 if stroke:C.setStrokeColor(color(stroke));C.setLineWidth(.6)
 C.rect(x,792-y-h,w,h,stroke=int(bool(stroke)),fill=int(bool(bg)))
def clean(s):return s.translate(str.maketrans('–—−‑’‘“”','----\'\'""'))
def markup(s,size):
 s=html.escape(clean(s),quote=False)
 def lk(m):
  label,href=m.groups()
  if not href.startswith('https://'):raise ValueError(href)
  target=href
  return '<link color="'+blue+'" href="'+target+'"><u>'+label+'</u></link>'
 s=re.sub(r'\[([^\]]+)\]\(([^)]+)\)',lk,s)
 s=re.sub(r'\*\*(.+?)\*\*',r'<b>\1</b>',s)
 s=re.sub(r'`([^`]+)`',lambda m:f'<font name="M" size="{size*.876:.2f}">'+m[1]+'</font>',s)
 return s
def par(s,w,size=11.6,ld=None,col=ink,font='R'):
 p=Paragraph(markup(s,size),ParagraphStyle('p',fontName=font,fontSize=size,textColor=color(col),leading=ld or size*1.22))
 return p,p.wrap(w,1000)[1]
def drawp(x,y,p,h):p.drawOn(C,x,792-y-h)
def para(x,y,w,s,size=11.6,ld=None,col=ink,font='R'):
 p,h=par(s,w,size,ld,col,font);drawp(x,y,p,h);return h
def jump(page,x,y,w,h):C.linkRect('',f'p{page}',(x,792-y-h,x+w,792-y),relative=0,thickness=0)
def start(n,title,sub='',pointer='',chapter=None):
 global y,acc
 assert n==C.getPageNumber()
 acc=teal if n<=7 or 13<=n<=18 or n>=25 else blue
 if n==7:acc=rust
 section=chapter
 C.bookmarkPage('p'+str(n));C.addOutlineEntry(f'{n:02}   {title}',f'p{n}',0)
 box(L,29,6,15,acc);txt(L+13,41,'TEAM 999    /    MechaRAMS',10,'H')
 txt(R,41,section,9.5,'H',acc,'right');line(L,52,R,52,acc,1.15)
 fs=23.6
 while fm.stringWidth(title,'H',fs)>W:fs-=.25
 txt(L,84,title,fs,'H');y=95
 if sub:y+=para(L,y,W,sub,11.4,14.2,muted)+9
 else:y+=5
 line(L,746,R,746,rule);txt(L,762,'2026 WORLDS     /     TEAM 999',8.6,'H',muted)
 txt(304,762,pointer,9.3,'B',acc,'center');txt(R,762,f'{n:02}   /   {N}',9.6,'H',ink,'right')
 jump(1,L,750,145,18)
def end():
 print(f'page {C.getPageNumber():02}: end {y:.1f}')
 if y>740:raise ValueError(('OVERFLOW',C.getPageNumber(),y))
 C.showPage()
def cap(label):
 global y
 txt(L,y+12,label,12,'H',teal);y+=20
def band(s):return ('note',s)
def warn(s):return ('warning',s)
def head(s):return ('head',s)
def code(lines):return ('code',lines)
def run(items,sz,ld,gap,draw):
 global y
 for kind,s in items:
  if kind=='code':
   h=14*len(s)+14
   if draw:
    box(L+25,y,W-25,h,'#EFF3F6')
    for j,st in enumerate(s):txt(L+36,y+16+j*14,st,10.2,'M')
   y+=h
  elif kind in ('warning','note'):
   p,h=par(s,W-26,sz-.25,ld-.25)
   if draw:
    box(L,y,W,h+17,warm if kind=='warning' else shade);box(L,y,3,h+17,rust if kind=='warning' else acc)
    drawp(L+13,y+8,p,h)
   y+=h+17
  elif kind=='text':
   p,h=par(s,W,sz,ld)
   if draw:drawp(L,y,p,h)
   y+=h
  else:
   p,h=par(s,W-27,sz,ld)
   if draw:
    txt(L+15,y+sz,kind,sz,'H',acc,'right');line(L+20,y+1,L+20,y+ld-1,acc,1)
    drawp(L+27,y,p,h)
   y+=h
  y+=gap
 y-=gap
def fit(items,limit=732,big=12.2):
 global y
 top=y
 for s in range(round(big*10),95,-1):
  size=s/10;ld=size*1.235;gap=min(11,6+(size-10)*2)
  y=top;run(items,size,ld,gap,False)
  if y<=limit:break
 print('  text',size,'limit',limit,'used',round(y))
 y=top;run(items,size,ld,gap,True)

data=(root/'POST_CALIBRATION.md').read_text(encoding='utf-8')
for n,chunk in enumerate(data.split('\n## ')[1:],1):
 title,body=chunk.split('\n',1)
 start(n,title.split('. ',1)[1],['',
       'Student guide   /   2026 Worlds chassis     •     Use with the calibration workbook.','Desktop only     •     No connection to a real robot.',
       'Mentor review     •     Start from the approved calibration commit.','Mentor review     •     Set limits for stationary evaluation first.',
       'Field creator     •     Use the approved field file. Record every name and rectangle on page 13.','Mentor review     •     Use measured positions, signed angles and enclosed footprints.',
       'Hardware     •     Driver Station disabled throughout this page.','Hardware     •     One reviewed course, one arm and one fresh hold.',
       'AdvantageScope     •     Keep a log, independent reference and worksheet for every attempt.','Diagnostics     •     Disable immediately on any fault.',
       'Desktop only     •     Use the checked-in demo files and restore them afterward.', 'Field creator     •     Match the robot center and heading to the surveyed floor marks.'][n], 'codex/localization-health-trajectories',chapter='POST-CALIBRATION    /    TRIALS')
 items=[]
 for i,block in enumerate(body.split('```')):
  if i%2:items.append(code(block.strip().splitlines()));continue
  for ln in block.strip().splitlines():
   if not ln:continue
   m=re.match(r'^(\d+)\. (.*)',ln)
   if m:items.append(m.groups())
   elif ln.startswith('**'):items.append(warn(ln) if ln.startswith(('**Emergency','**No obstacle','**Mentor')) else band(ln))
   else:items.append(('text',ln))
 fit(items,big=12.4)
 end()
def fill(*fields,h=27):
 global y
 x=L
 for item in fields:
  name,w=item if type(item)==tuple else (item,W/len(fields))
  txt(x,y+15,name,10.7,'B',muted)
  a=x+fm.stringWidth(name,'B',10.7)+6
  if a>x+w-26:print('SHORT',name)
  line(a,y+18,x+w-7,y+18,muted,.55)
  x+=w
 y+=h
def checks(*items):
 global y
 for i in items:
  box(L+1,y+2,9,9,None,muted)
  y+=para(L+18,y-1,W-18,i,10.8,13.3)+5
 y+=4
def grid(headers,widths,labels,h=30,sz=10.3):
 global y
 assert sum(widths)==528,(headers,sum(widths))
 if type(labels)==int:labels=['']*labels
 ps=[par(t,w-9,sz,None,white,'B') for t,w in zip(headers,widths)]
 hh=max(22,max(ph for p,ph in ps)+7)
 box(L,y,W,hh,ink)
 x=L
 for (p,ph),w in zip(ps,widths):
  drawp(x+4.5,y+(hh-ph)/2,p,ph);x+=w
 y+=hh;top=y
 for row in labels:
  if isinstance(row,str):row=[row]
  if row[0]:box(L,y,widths[0],h,shade)
  x=L
  for label,w in zip(row,widths):
   if label:
    p,ph=par(label,w-8,10.4,None,ink,'B')
    if ph>h-2:print('CELL TALL',label)
    drawp(x+4,y+(h-ph)/2,p,ph)
   x+=w
  y+=h;line(L,y,R,y)
 x=L;line(x,top,x,y)
 for w in widths:x+=w;line(x,top,x,y)
 y+=10
def tip(s):
 global y
 y+=para(L,y,W,s,10.8,13.25,muted)+7
def skip(n=5):
 global y
 y+=n

start(13,'Course review and run record','Copy for each site and revision. Record every exclusion. Use extra copies as needed.','codex/localization-health-trajectories',chapter='POST-CALIBRATION    /    TRIALS')
fill('Date / operator','Field revision','Calibration commit')
fill('Test revision','Plan hash / count','Pi exports')
fill('Start X / Y / heading','Step m / turn °','Survey error')
fill('Front mark X / Y','Preview route','First blocker / clear',h=24)
fill('Speed / acceleration','Yaw rate / acceleration','Start m / °')
fill('Radius + braking + reserve','Clearance m','Corridor m')
cap('Excluded rectangles   /   field coordinates in meters')
grid(['Area name','Minimum X','Minimum Y','Maximum X','Maximum Y','Checked by'],[121,82,82,82,82,79],4,23)
cap('Health settings and evidence')
fill('Age s','Gap m','Residual m','Yaw °','Shadow m')
fill('Drift / stopping data','Independent reference')
checks('All camera transforms and wheel offsets reviewed. Field, both Pi layouts and paired files checked.',
'Every segment checked with clearance and corridor. Area clear. Cutoff and disable plan reviewed.')
fill('Mentor approval','Driver / observer')
cap('Attach a separate workbook sheet 33 for each moving run')
grid(['Run ID','Route','Log / video','Finish or stop reason','Measured miss m / °'],[69,96,114,133,116],4,23)
fill('Next action','Reviewed by')
end()
C.save()
