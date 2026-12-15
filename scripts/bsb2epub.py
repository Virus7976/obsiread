"""Turns the BSB USFM files into one EPUB per Bible book. Chapters are EPUB chapters."""
import sys, os, re, zipfile, html, uuid
src, out = sys.argv[1], sys.argv[2]
os.makedirs(out, exist_ok=True)

def verse(t):
    m = re.match(r'\\v (\d+[-\d]*) ?(.*)', t)
    if not m: return clean(t)
    return f'<sup>{m.group(1)}</sup>' + clean(m.group(2))

def clean(t):
    t = re.sub(r'\\f .*?\\f\*', '', t)            # footnotes
    t = re.sub(r'\\x .*?\\x\*', '', t)            # cross references
    t = re.sub(r'\\w ([^|\\]*)\|[^\\]*\\w\*', r'\1', t)  # words with Strong's numbers
    t = re.sub(r'\\\+?w\*?', '', t)
    t = re.sub(r'\\(it|wj|add|nd|bk|qs|sc|em|bd)\*?', '', t)
    t = re.sub(r'\s+', ' ', t).strip()
    return html.escape(t, quote=False)

for order, name in enumerate(sorted(n for n in os.listdir(src) if n.endswith('.usfm')), 1):
    code = name[3:6]
    lines = open(os.path.join(src, name), encoding='utf-8').read().splitlines()
    title = code
    chapters = []  # (number, [html parts])
    cur = None
    para = None  # (class, [text])
    def flush():
        global para
        if para and cur is not None:
            cls, parts = para
            txt = ' '.join(p for p in parts if p).strip()
            if txt: cur[1].append(f'<p class="{cls}">{txt}</p>')
        para = None
    for raw in lines:
        line = raw.strip()
        if not line: continue
        m = re.match(r'\\(\S+)\s?(.*)', line)
        if not m:
            if para: para[1].append(clean(line))
            continue
        tag, rest = m.group(1), m.group(2)
        if tag == 'h': title = rest.strip(); continue
        if tag in ('id', 'toc1', 'toc2', 'toc3', 'mt1', 'mt', 'r', 'mr', 'ide', 'rem'): continue
        if tag == 'c':
            flush(); cur = (int(rest.split()[0]), []); chapters.append(cur); continue
        if cur is None: continue
        if tag in ('s1', 's2', 's', 'ms1', 'ms', 'qa'):
            flush(); cur[1].append(f'<p class="s"><b>{clean(rest)}</b></p>'); continue
        if tag == 'd':
            flush(); cur[1].append(f'<p class="d"><i>{clean(rest)}</i></p>'); continue
        if tag == 'b':
            flush(); continue
        if tag in ('m', 'p', 'pmo', 'pc', 'q1', 'q2', 'q', 'qr', 'li1', 'li2', 'li', 'pi', 'nb'):
            flush(); para = ({'q1': 'q1', 'q': 'q1', 'q2': 'q2', 'li1': 'q1', 'li': 'q1', 'li2': 'q2', 'pc': 'pc', 'qr': 'qr'}.get(tag, 'p'), [])
            if rest.strip(): para[1].append(verse(rest) if rest.startswith('\\v') else clean(rest))
            continue
        if tag == 'v':
            if para is None: para = ('p', [])
            para[1].append(verse(line)); continue
        if para: para[1].append(clean(rest))
    flush()
    if False: pass
    book_id = str(uuid.uuid5(uuid.NAMESPACE_URL, 'obsiread-bsb-' + code))
    label = 'Psalm' if code == 'PSA' else 'Chapter'
    fn = os.path.join(out, f'{order:02d} {title}.epub')
    with zipfile.ZipFile(fn, 'w') as z:
        z.writestr(zipfile.ZipInfo('mimetype'), 'application/epub+zip', compress_type=zipfile.ZIP_STORED)
        z.writestr('META-INF/container.xml', '<?xml version="1.0"?><container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>', compress_type=zipfile.ZIP_DEFLATED)
        man, spine, nav = [], [], []
        for n, parts in chapters:
            body = f'<h2>{label} {n}</h2>\n' + '\n'.join(parts)
            z.writestr(f'OEBPS/c{n}.xhtml', f'<?xml version="1.0" encoding="utf-8"?>\n<html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops"><head><title>{html.escape(title)} {n}</title><link rel="stylesheet" href="s.css"/></head><body>\n{body}\n</body></html>', compress_type=zipfile.ZIP_DEFLATED)
            man.append(f'<item id="c{n}" href="c{n}.xhtml" media-type="application/xhtml+xml"/>')
            spine.append(f'<itemref idref="c{n}"/>')
            nav.append(f'<li><a href="c{n}.xhtml">{label} {n}</a></li>')
        z.writestr('OEBPS/s.css', 'sup{font-size:.6em;vertical-align:super;opacity:.6}.q1{margin:0 0 0 1.5em}.q2{margin:0 0 0 3em}.qr{text-align:right}.pc{text-align:center}.s{margin-top:1.4em;font-size:1.05em}', compress_type=zipfile.ZIP_DEFLATED)
        z.writestr('OEBPS/nav.xhtml', f'<?xml version="1.0" encoding="utf-8"?><html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops"><head><title>{html.escape(title)}</title></head><body><nav epub:type="toc"><ol>{"".join(nav)}</ol></nav></body></html>', compress_type=zipfile.ZIP_DEFLATED)
        z.writestr('OEBPS/content.opf', f'<?xml version="1.0" encoding="utf-8"?><package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="id"><metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:identifier id="id">urn:uuid:{book_id}</dc:identifier><dc:title>{html.escape(title)}</dc:title><dc:creator>Berean Standard Bible</dc:creator><dc:language>en</dc:language><dc:rights>Public domain (CC0)</dc:rights><meta name="calibre:series" content="Bible"/><meta name="calibre:series_index" content="{order}"/><meta property="dcterms:modified">2026-12-15T00:00:00Z</meta></metadata><manifest><item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/><item id="css" href="s.css" media-type="text/css"/>{"".join(man)}</manifest><spine>{"".join(spine)}</spine></package>', compress_type=zipfile.ZIP_DEFLATED)
