# 旅程の時刻表画像用HTMLを生成する
import html

R = ("良亮", "r")
H = ("莉帆", "h")

days = [
  dict(date="12/30", dow="水", who=[R], title="桜井 → 広島", span="10:54 → 13:55",
       legs=[
         dict(dep="10:54", frm="桜井", fplat="2番線", line="近鉄大阪線", kind="local", dest="大阪上本町行", arr="11:00", to="大和八木", tplat="4番線"),
         dict(dep="11:11", frm="大和八木", fplat="6番線", line="近鉄 特急（橿原線→京都線）", kind="ltd", dest="京都行・特急券必要", note="大和西大寺 11:30 乗換不要（そのまま乗車）", arr="12:00", to="京都", tplat="2番線"),
         dict(dep="12:16", frm="京都", fplat="14番線", line="新幹線 のぞみ143号", kind="shinkansen", dest="広島行", arr="13:55", to="広島", tplat="11番線"),
       ]),
  dict(date="12/31", dow="木", who=[R], title="広島 → 博多", span="14:03 → 15:09",
       legs=[
         dict(dep="14:03", frm="広島", fplat="", line="山陽新幹線", kind="shinkansen", dest="スマートEX 予約番号 2059", arr="15:09", to="博多", tplat=""),
       ]),
  dict(date="12/31", dow="木", who=[H], title="心斎橋 → 博多", span="18:31 → 21:30",
       legs=[
         dict(dep="18:31", frm="心斎橋", fplat="2番線", line="Osaka Metro 御堂筋線", kind="metro", dest="新大阪行", arr="18:46", to="新大阪", tplat="2番線"),
         dict(dep="19:02", frm="新大阪", fplat="22番線", line="新幹線 のぞみ49号", kind="shinkansen", dest="博多行", arr="21:30", to="博多", tplat="15番線"),
       ]),
  dict(date="1/1", dow="金", who=[R, H], title="博多 → 由布院", span="10:11 → 12:27",
       legs=[
         dict(dep="10:11", frm="博多", fplat="", line="特急 ゆふいんの森3号", kind="ltd2", dest="由布院行・3号車 5番A・B（指定席）", note="JR九州 予約番号 69457／QRチケット", arr="12:27", to="由布院", tplat=""),
       ]),
  dict(date="1/2", dow="土", who=[R, H], title="由布院 → 博多 → 桜井", span="12:01 → 18:36",
       legs=[
         dict(dep="12:01", frm="由布院", fplat="", line="特急 ゆふいんの森2号", kind="ltd2", dest="博多行・1号車 1番C・D（指定席）", note="JR九州 予約番号 63172／QRチケット", arr="14:19", to="博多", tplat="6番線"),
         dict(dep="14:36", frm="博多", fplat="13番線", line="新幹線 のぞみ38号", kind="shinkansen", dest="東京行・博多始発", arr="17:20", to="京都", tplat="11番線"),
         dict(dep="17:40", frm="京都", fplat="1番線", line="近鉄 特急（京都線→橿原線）", kind="ltd", dest="橿原神宮前行・特急券必要", note="大和西大寺 18:11 乗換不要（そのまま乗車）", arr="18:27", to="大和八木", tplat="5番線"),
         dict(dep="18:32", frm="大和八木", fplat="2番線", line="近鉄大阪線 急行", kind="local", dest="名張行", arr="18:36", to="桜井", tplat="1番線"),
       ]),
]

e = html.escape
def chip(p): return f'<span class="chip {p[1]}">{p[0]}</span>'

def leg_html(l, i, n):
    plat = lambda p: f'<span class="plat">{e(p)}</span>' if p else ''
    note = f'<div class="note">↓ {e(l["note"])}</div>' if l.get("note") else ''
    transfer = ''
    return f'''
    <div class="leg {l["kind"]}">
      <div class="stop"><div class="t">{l["dep"]}<small>発</small></div><div class="dot"></div><div class="st">{e(l["frm"])}{plat(l["fplat"])}</div></div>
      <div class="ride"><div class="t"></div><div class="bar"></div><div class="info"><div class="line">{e(l["line"])}</div><div class="dest">{e(l["dest"])}</div>{note}</div></div>
      <div class="stop"><div class="t arr">{l["arr"]}<small>着</small></div><div class="dot"></div><div class="st">{e(l["to"])}{plat(l["tplat"])}</div></div>
    </div>'''

def gap_html(a, b):
    h1, m1 = map(int, a.split(":")); h2, m2 = map(int, b.split(":"))
    return f'<div class="gap">乗換 {(h2*60+m2)-(h1*60+m1)}分</div>'

cards = []
for d in days:
    whocls = "both" if len(d["who"]) == 2 else d["who"][0][1]
    body = ""
    if d.get("tbd"):
        body = '<div class="tbd">電車の画像が届いていないため未記入<br><span>（時刻がわかったら追記します）</span></div>'
    for i, l in enumerate(d["legs"]):
        if i: body += gap_html(d["legs"][i-1]["arr"], l["dep"])
        body += leg_html(l, i, len(d["legs"]))
    cards.append(f'''
  <section class="card {whocls}">
    <header><div class="date">{d["date"]}<small>({d["dow"]})</small></div>
      <div class="hd"><div class="who">{"".join(chip(p) for p in d["who"])}{'<span class="together">合流後・二人で</span>' if len(d["who"])==2 else ''}</div>
      <div class="title">{e(d["title"])}</div></div>
      <div class="span">{d["span"]}</div></header>
    <div class="body">{body}</div>
  </section>''')

page = f'''<!doctype html><html lang="ja"><head><meta charset="utf-8">
<link rel="stylesheet" href="style.css"></head><body><main>
<h1>年末年始 旅程<span>電車の時刻 2026/12/30 〜 2027/1/2</span></h1>
<div class="legend">{chip(R)}{chip(H)}<span class="merge">12/31 夜 博多で合流</span></div>
{"".join(cards)}
<p class="foot">※ Yahoo!乗換案内・予約メールより作成。当日は運行情報を確認してください。</p>
</main></body></html>'''
open(__file__.replace("build.py", "itinerary.html"), "w").write(page)
