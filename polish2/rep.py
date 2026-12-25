import sys
def between(s, start, end, new, include_end=False):
    i = s.index(start)
    j = s.index(end, i + len(start))
    if include_end: j += len(end)
    return s[:i] + new + s[j:]
def ed(s,a,b,count=1):
    assert s.count(a)==count, (s.count(a), a[:200])
    return s.replace(a,b)
