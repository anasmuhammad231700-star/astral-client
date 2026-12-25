import sys
P='/workspace/projects/ae56835d-bceb-41a7-bcd9-ff1433e71267/work/hud-1.8.9/src/main/java/com/astralclient/screen/'
def load(f): return open(P+f).read()
def save(f,s): open(P+f,'w').write(s)
def method(s, start, end, new):
    a=s.index(start); b=s.index(end, a+len(start))
    assert s.count(start)==1, start
    return s[:a]+new+s[b:]
def sub(s, old, new, count=1):
    n=s.count(old)
    assert n==count, (old, n)
    return s.replace(old,new)
