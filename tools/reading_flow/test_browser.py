#!/usr/bin/env python3
"""Offline Chromium regression checks for the exact two APK assets.

No Arena harness execution or network. Chrome installed on the CI runner;
a CSP and DNS failure rule make the synthetic page self-contained.
"""
import html
from html.parser import HTMLParser
import json
from pathlib import Path
import shutil
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "android/app/src/main/assets"


class ResultParser(HTMLParser):
    def __init__(self):
        super().__init__()
        self.collect = False
        self.state = None
        self.result = []

    def handle_starttag(self, tag, attrs):
        values = dict(attrs)
        if tag == "pre" and values.get("id") == "result":
            self.collect = True
            self.state = values.get("data-state")

    def handle_endtag(self, tag):
        if tag == "pre":
            self.collect = False

    def handle_data(self, data):
        if self.collect:
            self.result.append(data)


def main():
    entry = (ASSETS / "reading-flow-enter.js").read_text()
    exit_script = (ASSETS / "reading-flow-exit.js").read_text()
    for code in (entry, exit_script):
        assert "</script" not in code.lower()
    source = r"""<!doctype html><html><head><meta charset="utf-8">
      <meta http-equiv="Content-Security-Policy" content="default-src 'none'; style-src 'unsafe-inline'; script-src 'unsafe-inline';">
      <title>Offline Reading Flow synthetic checks</title></head>
      <body><main id="fixture"></main><pre id="result" data-state="pending"></pre><script>
      const enter = ENTRY_SCRIPT;
      const exitFlow = EXIT_SCRIPT;
      const token = '1234567890abcdef1234567890abcdef';
      const other = 'aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa';
      const marker = 'data-plasma-reading-' + token;
      const otherMarker = 'data-plasma-reading-' + other;
      const styleId = 'plasma-reading-style-' + token;
      const fixture = document.getElementById('fixture');
      const results = [];
      const delay = ms => new Promise(resolve => setTimeout(resolve,ms));
      const check = (name, ok) => results.push({name, pass:!!ok});
      const original = '<article id="post" style="width:1100px;min-height:100px;border:1px solid red">' +
        '<h2>Invented article</h2><p>Original text is retained for reading with no cloned content.</p>' +
        '<button id="action">An original action</button><svg width="40" height="20"></svg></article>';
      const post = () => document.getElementById('post');
      const paragraph = () => post().querySelector('p');
      const marked = () => document.querySelectorAll('['+marker+']').length;
      const style = () => document.getElementById(styleId);
      function reset(extra='') { exitFlow(token); fixture.innerHTML = original+extra; }
      function start() { return enter(token, location.href); }
      function baseline() { return getComputedStyle(paragraph()).lineHeight; }
      async function tests() {
        reset();
        check('off by default; no global API', !style() && !marked() && !window.__plasmaCircularAdaptive);
        const node = post(), initial = fixture.innerHTML, line = baseline();
        const originalPaint = [getComputedStyle(node).borderTopLeftRadius,getComputedStyle(node).backgroundImage,getComputedStyle(node).boxShadow];
        let clicks=0;
        document.getElementById('action').addEventListener('click',()=>clicks++);
        check('one-document explicit enter', start() === 'applied' && marked()===1 && !!style());
        check('original article identity preserved', post() === node);
        check('ordinary text line measure and spacing applied', baseline()!==line && getComputedStyle(paragraph()).maxInlineSize!=='none');
        check('no extra square/card/rim/background on page content',
          JSON.stringify(originalPaint)===JSON.stringify([getComputedStyle(node).borderTopLeftRadius,getComputedStyle(node).backgroundImage,getComputedStyle(node).boxShadow]));
        document.getElementById('action').click();
        check('original handlers not overridden', clicks===1);
        const key = new KeyboardEvent('keydown',{key:']',cancelable:true,bubbles:true});
        paragraph().dispatchEvent(key);
        check('site shortcuts not intercepted', !key.defaultPrevented);
        check('duplicate token does not install another style', start()==='blocked' && document.querySelectorAll('#'+styleId).length===1);
        check('native restore owns only its generated markers', exitFlow(token)==='reverted');
        await delay(30);
        check('exact synthetic DOM restoration', fixture.innerHTML===initial && !style() && !marked());
        reset();
        post().setAttribute(otherMarker,'1');
        post().setAttribute('data-plasma-cell','site-owned');
        check('existing markers preserved', start()==='applied');
        exitFlow(token);
        await delay(30);
        check('site markers remain', post().getAttribute(otherMarker)==='1' && post().getAttribute('data-plasma-cell')==='site-owned');
        reset('<form><input type="password"></form>');
        const blockedMarkup=fixture.innerHTML;
        check('initial login blocks before modification', start()==='blocked' && fixture.innerHTML===blockedMarkup && !style());
        reset('<input type="search" autocomplete="cc-number">');
        check('payment autocomplete blocks even search-typed fields', start()==='blocked' && !style());
        reset('<form role="search" action="/auth/signin"><input type="search"></form>');
        check('auth-looking search form action blocked', start()==='blocked' && !style());
        reset('<form role="search"><input type="search" id="query"></form>');
        const beforeChange=baseline();
        check('ordinary search-only form allowed', start()==='applied');
        document.getElementById('query').type='password';
        check('CSS guard immediately disables on sensitive attribute change', baseline()===beforeChange);
        await delay(30);
        check('observer removes adaptation after sensitive attribute change', !style() && marked()===0);
        reset();
        const beforeInsertion=baseline();
        check('enter before inserted sensitive UI', start()==='applied');
        const form=document.createElement('form');
        fixture.appendChild(form);
        check('CSS guard disables immediately on inserted form', baseline()===beforeInsertion);
        await delay(30);
        check('observer removes adaptation after inserted form', !style() && marked()===0);
        reset('<dialog id="modal"></dialog>');
        check('closed dialog does not block', start()==='applied');
        document.getElementById('modal').setAttribute('open','');
        await delay(30);
        check('opening dialog removes adaptation', !style() && !marked());
        reset('<iframe></iframe>');
        check('all embedded frame pages blocked', start()==='blocked' && !style());
        reset();
        check('wrong native expected URL blocks', enter(token,location.href+'#different')==='blocked' && !style());
        check('dynamic ordinary article enters', start()==='applied');
        const newArticle=document.createElement('article');
        newArticle.style.minHeight='100px';
        newArticle.textContent='An independently inserted synthetic article';
        fixture.appendChild(newArticle);
        await delay(200);
        check('dynamic article receives mark without reload', newArticle.hasAttribute(marker) && marked()===2);
        window.dispatchEvent(new Event('pagehide'));
        check('pagehide clears marks and style', !style() && !marked());
        reset();
        check('enter before same-document navigation', start()==='applied');
        history.pushState({},'', '#new-page');
        await delay(650);
        check('SPA URL change disables without replacing site history methods', !style() && !marked());
        reset();
        check('new document stays original until entry requested', !style() && !marked());
      }
      tests().catch(error=>results.push({name:'uncaught synthetic test error: '+String(error),pass:false})).finally(()=>{
        const report=document.getElementById('result');
        report.textContent=JSON.stringify(results);
        report.setAttribute('data-state',results.length>=25 && results.every(r=>r.pass)?'pass':'fail');
      });
      </script></body></html>"""
    source = source.replace("ENTRY_SCRIPT", entry).replace("EXIT_SCRIPT", exit_script)
    chrome = shutil.which("google-chrome") or shutil.which("google-chrome-stable") or shutil.which("chromium")
    if not chrome:
        raise RuntimeError("CI Chromium executable is unavailable")
    with tempfile.TemporaryDirectory(prefix="plasma-reading-flow-") as d:
        root = Path(d)
        page = root / "synthetic.html"
        page.write_text(source)
        run = subprocess.run([chrome, "--headless", "--no-sandbox", "--disable-gpu",
            "--disable-dev-shm-usage", "--disable-background-networking", "--disable-component-update",
            "--disable-sync", "--no-first-run", "--no-default-browser-check",
            "--host-resolver-rules=MAP * ~NOTFOUND", "--window-size=1280,900",
            "--user-data-dir=" + str(root / "profile"), "--virtual-time-budget=5000",
            "--dump-dom", page.as_uri()], check=True, capture_output=True, text=True, timeout=90)
    parser = ResultParser()
    parser.feed(run.stdout)
    if parser.state is None:
        raise AssertionError("Chromium produced no result")
    results = json.loads("".join(parser.result))
    for item in results:
        print(("PASS " if item["pass"] else "FAIL ") + item["name"])
    print(f"{sum(r['pass'] for r in results)}/{len(results)} browser checks passed")
    if parser.state != "pass":
        raise AssertionError("Readable flow offline browser checks failed")


if __name__ == "__main__":
    main()
