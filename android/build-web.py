"""Turns ../index.html into the files packed in the app. Stops if index.html no longer has what it expects."""
import pathlib, re, sys
root, out, gen, lib, font = map(pathlib.Path, sys.argv[1:6])
html = (root / 'index.html').read_text(encoding='utf-8')

def swap(pattern, new, text):
    text, n = re.subn(pattern, lambda m: new, text, flags=re.S)
    if n != 1: sys.exit(f'build-web: expected one match, found {n}: {pattern}')
    return text

SITE = 'https://zenithforge01-cpu.github.io/Cadence/'
db = re.search(r"SB_URL='https://([a-z0-9]+\.supabase\.co)'", html).group(1)
# Packed font and library in place of Google Fonts and the CDN
html = swap(r'<link rel="preconnect".*?rel="stylesheet" href="https://fonts\.googleapis\.com/[^>]*>\n', '', html)
html = swap(r'<style>\n', "<style>\n@font-face{font-family:Archivo;font-weight:400 700;font-display:block;src:url(/archivo.woff2) format('woff2')}\n", html)
if 'supabase-js@2.45.4/' not in html: sys.exit('build-web: index.html uses another supabase-js version; update build.sh')
html = swap(r'<script src="https://cdn\.jsdelivr\.net/[^>]*></script>', '<script src="/supabase.js"></script>', html)
js = re.search(r'<script>\n(.*?)</script></body>', html, re.S).group(1)
html = swap(r'<script>\n.*?</script></body>', '<script src="/app.js"></script></body>', html)
# Password-reset links open in a browser, so they must point at the website
js = swap(re.escape("location.protocol=='file:'?{}:{redirectTo:location.href.split('#')[0]}"), "{redirectTo:'" + SITE + "'}", js)
# Someone already logged in goes straight to the planner instead of the landing page
js = swap(re.escape('if(AUTH.id&&fromLink)return startApp()'), 'if(AUTH.id)return startApp()', js)
js += '''
// Android back button: true when the page handled it
window.cadenceBack=()=>{const m=[...document.querySelectorAll('.mo')].pop();if(m){m.remove();if(USER)render();return true}
 const h=document.querySelector('body>.auth [data-au=home]');if(h){h.click();return true}
 if(USER&&S.view!='cal'){S.view='cal';drop(()=>{render();scrollTo(0,0)},document.querySelector('nav [data-v=cal]'));return true}return false};
'''
left = re.findall(r'https?://(?!www\.w3\.org)[^\s"\'`)]+', html)
if left: sys.exit(f'build-web: remote addresses left in the page: {left}')
out.mkdir(parents=True, exist_ok=True); gen.mkdir(parents=True, exist_ok=True)
(out / 'index.html').write_text(html, encoding='utf-8'); (out / 'app.js').write_text(js, encoding='utf-8')
(out / 'supabase.js').write_bytes(lib.read_bytes()); (out / 'archivo.woff2').write_bytes(font.read_bytes())
csp = f"default-src \\'none\\'; script-src \\'self\\'; style-src \\'unsafe-inline\\'; font-src \\'self\\'; img-src data:; connect-src https://{db}; base-uri \\'none\\'; form-action \\'none\\'; frame-ancestors \\'none\\'"
(gen / 'generated.xml').write_text(f'<?xml version="1.0" encoding="utf-8"?>\n<resources>\n    <string name="database_host" translatable="false">{db}</string>\n    <string name="content_policy" translatable="false">{csp}</string>\n</resources>\n')
