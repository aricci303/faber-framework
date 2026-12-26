"""jedit.py: safe edits of Java source for the clean tree. Every function asserts what it expects and raises otherwise (nothing is written on failure)."""
import re

def _scan(text, start):
    """index just after the brace block that opens at the first '{' at or after start; skips strings, chars and comments."""
    i, n, depth, opened = start, len(text), 0, False
    while i < n:
        c = text[i]
        if text.startswith('//', i): i = text.find('\n', i); i = n if i < 0 else i; continue
        if text.startswith('/*', i): i = text.find('*/', i) + 2; continue
        if c == '"':
            if text.startswith('"""', i): i = text.find('"""', i + 3) + 3; continue
            i += 1
            while text[i] != '"': i += 2 if text[i] == '\\' else 1
            i += 1; continue
        if c == "'":
            i += 1
            while text[i] != "'": i += 2 if text[i] == '\\' else 1
            i += 1; continue
        if c == '{': depth += 1; opened = True
        elif c == '}':
            depth -= 1
            if opened and depth == 0: return i + 1
        i += 1
    raise ValueError("unbalanced braces")

def method_span(text, name_regex):
    """(start, end) of the single method whose declaration line matches name_regex, with its leading javadoc/comment lines and the blank lines after it."""
    pat = re.compile(r'(?m)^[ \t]*(?:public |private |protected |static |final |synchronized )*[\w<>\[\], .?]+\s+' + name_regex + r'\s*\(')
    ms = list(pat.finditer(text))
    assert len(ms) == 1, (name_regex, len(ms))
    ls = text.rfind('\n', 0, ms[0].start()) + 1
    # leading comments: lines directly above that are comments or javadoc
    lines_before = text[:ls].split('\n')
    k = len(lines_before) - 1; s = ls
    while k > 0:
        ln = lines_before[k - 1].strip() if k - 1 < len(lines_before) else ''
        if ln.startswith(('/**', '*', '*/', '//', '/*')):
            s -= len(lines_before[k - 1]) + 1; k -= 1
        else: break
    end = _scan(text, ms[0].end() - 1)
    # swallow the rest of the line and following blank lines
    while end < len(text) and text[end] in ' \t': end += 1
    if end < len(text) and text[end] == '\n': end += 1
    while end < len(text) and text[end:end + 1] in ('\n', '\t') and text[end:text.find('\n', end) + 1].strip() == '': end = text.find('\n', end) + 1
    return max(s, 0), end

def remove_method(text, name_regex):
    s, e = method_span(text, name_regex); return text[:s] + text[e:]

def replace_once(text, old, new, label=''):
    assert text.count(old) == 1, (label or old[:60], text.count(old)); return text.replace(old, new)

def replace_n(text, old, new, n, label=''):
    assert text.count(old) == n, (label or old[:60], text.count(old), n); return text.replace(old, new)

def remove_line_containing(text, needle, count=1):
    ls = text.split('\n'); idx = [i for i, l in enumerate(ls) if needle in l]; assert len(idx) == count, (needle[:60], len(idx), count)
    for i in reversed(idx): del ls[i]
    return '\n'.join(ls)

def unwrap_block(text, header_substring, nth=None):
    """Replaces `if (...) {  ...body...  }` (the header line contains header_substring and ends, after an optional comment, with '{') by the body, dedented by one level. Exactly one match."""
    ls = text.split('\n'); idx = [i for i, l in enumerate(ls) if header_substring in l]; assert (len(idx) == 1 if nth is None else len(idx) > nth), (header_substring, len(idx))
    h = idx[0 if nth is None else nth]; pos = sum(len(x) + 1 for x in ls[:h]) + ls[h].index(header_substring)
    brace = text.index('{', pos + len(header_substring) - 1) if '{' not in header_substring else pos + header_substring.index('{')
    end = _scan(text, brace)                      # just after the closing brace
    start_line = text.rfind('\n', 0, pos) + 1
    body = text[text.index('\n', brace) + 1: text.rfind('}', 0, end)]
    body = '\n'.join(l[1:] if l.startswith('\t') else l for l in body.rstrip().split('\n')) + '\n'
    tail = text.index('\n', end - 1) + 1 if '\n' in text[end:] else len(text)
    return text[:start_line] + body + text[tail:]
