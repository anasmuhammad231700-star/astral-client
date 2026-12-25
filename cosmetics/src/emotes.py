"""Astral Collection emotes: keyframed limb rotations (degrees) -> paste-ready Java for 1.8.9 and 1.21.11/26.4.
Keyframe row = (time_s, pitch_deg, yaw_deg, roll_deg) = (xRot, yRot, zRot) of the vanilla ModelPart.
Conventions (identical in 1.8.9 and 1.21+, same as the shipped TPOSE/CLAP/DAB):
  xRot < 0 lifts an arm forward/up; rightArm zRot > 0 lifts it sideways (leftArm: zRot < 0) - once an arm points UP, a further +zRot on rightArm
  (past 180) leans it inward over the head, so overhead poses use 140..175 on rightArm / -140..-175 on leftArm;
  rightArm yRot < 0 swings it inward across the chest (leftArm: yRot > 0); head xRot > 0 looks down."""
import json, math, os, sys

E = [
    dict(id='facepalm', const='FACEPALM', en='Facepalm', it='Facepalm', glyph='\u2639', icon='eye', dur=2.6, loop=False,
         keys={
             'rightArm': [(0, 0, 0, 0), (0.35, -128, -38, 0), (2.2, -128, -38, 0), (2.6, 0, 0, 0)],
             'leftArm': [(0, 0, 0, 0), (0.4, -8, 0, -6), (2.6, -8, 0, -6)],
             'head': [(0, 0, 0, 0), (0.35, 24, 0, 0), (0.7, 26, -9, 0), (1.05, 26, 9, 0), (1.4, 26, -9, 0),
                      (1.75, 26, 7, 0), (2.1, 24, 0, 0)],
             'body': [(0, 0, 0, 0), (0.4, 8, 0, 0), (2.6, 8, 0, 0)],
         }),
    dict(id='victory', const='VICTORY', en='Victory', it='Vittoria', glyph='\u270c', icon='crown', dur=2.8, loop=False,
         keys={
             'rightArm': [(0, 0, 0, 0), (0.3, -10, 0, 152), (0.6, -10, 0, 128), (0.9, -10, 0, 152), (1.2, -10, 0, 128),
                          (1.5, -10, 0, 152), (2.8, -10, 0, 152)],
             'leftArm': [(0, 0, 0, 0), (0.3, -10, 0, -152), (0.6, -10, 0, -128), (0.9, -10, 0, -152), (1.2, -10, 0, -128),
                         (1.5, -10, 0, -152), (2.8, -10, 0, -152)],
             'head': [(0, 0, 0, 0), (0.3, -22, 0, 0), (2.8, -22, 0, 0)],
             'rightLeg': [(0, 0, 0, 0), (0.3, 0, 0, 8), (2.8, 0, 0, 8)],
             'leftLeg': [(0, 0, 0, 0), (0.3, 0, 0, -8), (2.8, 0, 0, -8)],
         }),
    dict(id='salute', const='SALUTE', en='Salute', it='Saluto Militare', glyph='\u2691', icon='flag', dur=2.5, loop=False,
         keys={
             'rightArm': [(0, 0, 0, 0), (0.25, -146, -12, 22), (2.1, -146, -12, 22), (2.5, 0, 0, 0)],
             'leftArm': [(0, 0, 0, 0), (0.25, 0, 0, -2), (2.5, 0, 0, -2)],
             'head': [(0, 0, 0, 0), (0.25, -4, 0, 0), (2.5, -4, 0, 0)],
             'rightLeg': [(0, 0, 0, 0), (0.25, 0, 0, 0)], 'leftLeg': [(0, 0, 0, 0), (0.25, 0, 0, 0)],
         }),
    dict(id='shrug', const='SHRUG', en='Shrug', it='Boh', glyph='\u00af', icon='arrow', dur=2.2, loop=False,
         keys={
             'rightArm': [(0, 0, 0, 0), (0.3, -28, 18, 34), (1.8, -28, 18, 34), (2.2, 0, 0, 0)],
             'leftArm': [(0, 0, 0, 0), (0.3, -28, -18, -34), (1.8, -28, -18, -34), (2.2, 0, 0, 0)],
             'head': [(0, 0, 0, 0), (0.3, -6, 0, 13), (0.8, -6, 0, -13), (1.3, -6, 0, 13), (1.8, -6, 0, 0)],
         }),
    dict(id='think', const='THINK', en='Think', it='Pensieroso', glyph='?', icon='chat', dur=3.2, loop=False,
         keys={
             'rightArm': [(0, 0, 0, 0), (0.4, -104, -42, 0), (2.8, -104, -42, 0), (3.2, 0, 0, 0)],
             'leftArm': [(0, 0, 0, 0), (0.4, -42, 34, 0), (2.8, -42, 34, 0), (3.2, 0, 0, 0)],
             'head': [(0, 0, 0, 0), (0.4, 6, -14, 8), (1.2, 10, -14, 8), (1.8, 4, -14, 8), (2.4, 10, -14, 8), (2.8, 6, -14, 8)],
         }),
    dict(id='cheer', const='CHEER', en='Cheer', it='Tifo', glyph='\u2605', icon='sun', dur=3.0, loop=False,
         keys={
             'rightArm': [(0, 0, 0, 0)] + [(0.3 * k, -8, 0, 172 if k % 2 else 140) for k in range(1, 8)] + [(2.4, -8, 0, 156)],
             'leftArm': [(0, 0, 0, 0)] + [(0.3 * k, -8, 0, -140 if k % 2 else -172) for k in range(1, 8)] + [(2.4, -8, 0, -156)],
             'head': [(0, 0, 0, 0)] + [(0.3 * k, -14, 0, 8 if k % 2 else -8) for k in range(1, 8)] + [(2.4, -14, 0, 0)],
             'body': [(0, 0, 0, 0)] + [(0.3 * k, 0, 6 if k % 2 else -6, 0) for k in range(1, 8)] + [(2.4, 0, 0, 0)],
         }),
]
PART_ORDER = ['head', 'body', 'rightArm', 'leftArm', 'rightLeg', 'leftLeg']


def jf(v):
    s = ('%.2f' % v).rstrip('0').rstrip('.')
    if s in ('-0', ''):
        s = '0'
    return s + ('.0F' if '.' not in s else 'F')


def table_name(e, part):
    return 'KF_%s_%s' % (e['const'], {'head': 'HEAD', 'body': 'BODY', 'rightArm': 'RIGHT_ARM', 'leftArm': 'LEFT_ARM',
                                      'rightLeg': 'RIGHT_LEG', 'leftLeg': 'LEFT_LEG'}[part])


def java_tables(indent):
    out = []
    for e in E:
        for p in PART_ORDER:
            if p in e['keys']:
                rows = ', '.join('{%s, %s, %s, %s}' % tuple(jf(x) for x in r) for r in e['keys'][p])
                out.append('%sprivate static final float[][] %s = {%s};' % (indent, table_name(e, p), rows))
    return '\n'.join(out)


HELPER = '''{i}/** Astral Collection keyframes: rows {{timeSec, pitchDeg, yawDeg, rollDeg}} sorted by time; smoothstep between keys; returns radians. */
{i}private static float[] kf(float[][] k, float t) {{
{i}   float[] a = k[0];
{i}   float[] b = k[k.length - 1];
{i}   float f = 0.0F;
{i}   if (t <= a[0]) {{
{i}      b = a;
{i}   }} else if (t < b[0]) {{
{i}      for (int i = 1; i < k.length; i++) {{
{i}         if (t <= k[i][0]) {{
{i}            a = k[i - 1];
{i}            b = k[i];
{i}            f = (t - a[0]) / (b[0] - a[0]);
{i}            f = f * f * (3.0F - 2.0F * f);
{i}            break;
{i}         }}
{i}      }}
{i}   }} else {{
{i}      a = b;
{i}   }}
{i}   float d = (float) Math.PI / 180.0F;
{i}   return new float[]{{(a[1] + (b[1] - a[1]) * f) * d, (a[2] + (b[2] - a[2]) * f) * d, (a[3] + (b[3] - a[3]) * f) * d}};
{i}}}'''


def java_121():
    i3 = '   '
    enum = '\n'.join('   %s("%s", "%s", %sF, %s),' % (e['const'], e['id'], ''.join(ch if ord(ch) < 128 else '\\u%04x' % ord(ch) for ch in e['glyph']), e['dur'], 'true' if e['loop'] else 'false') for e in E)
    cases = []
    for e in E:
        lines = ['                  case %s: {' % e['const']]
        for p in PART_ORDER:
            if p in e['keys']:
                lines.append('                     float[] %s = kf(%s, t);' % (p[:1] + p[-3:] if False else 'r' + p[0].upper() + p[1:], table_name(e, p)))
                v = 'r' + p[0].upper() + p[1:]
                lines.append('                     set(m.%s, %s[0], %s[1], %s[2], w);' % (p, v, v, v))
        lines.append('                     break;')
        lines.append('                  }')
        cases.append('\n'.join(lines))
    return enum, '\n'.join(cases), java_tables(i3), HELPER.format(i=i3)


def java_189():
    i4 = '    '
    enum = '\n'.join('        %s("%s", "%s", %d),' % (e['const'], e['id'], e['icon'], int(round(e['dur'] * 1000))) for e in E if e['id'] != 'salute')
    cases = []
    for e in E:
        if e['id'] == 'salute':
            continue
        lines = ['                        case %s: {' % e['const']]
        for p in PART_ORDER:
            if p in e['keys']:
                v = 'r' + p[0].upper() + p[1:]
                lines.append('                            float[] %s = kf(%s, t);' % (v, table_name(e, p)))
                lines.append('                            set(m.%s, b, %s[0], %s[1], %s[2]);' % (p, v, v, v))
        lines.append('                            break;')
        lines.append('                        }')
        cases.append('\n'.join(lines))
    tables = '\n'.join(l for l in java_tables(i4).split('\n') if 'SALUTE' not in l)
    return enum, '\n'.join(cases), tables, HELPER.format(i=i4).replace('   ', '    ')


if __name__ == '__main__':
    out = '../emotes'
    os.makedirs(out, exist_ok=True)
    en, ca, ta, he = java_121()
    with open(out + '/Emote_1.21.11_26.4.java.txt', 'w') as f:
        f.write('// ===== Astral Collection emotes for hud-1.21.11 AND hud-26.4 (identical code) =====\n')
        f.write('// 1) Emote.java - append these constants to the enum (before the final ";" - change the "BOW(...);" line to end with ","):\n')
        f.write(en.rstrip(',') + ';\n\n')
        f.write('// 2) EmoteManager.java - add these fields + helper inside the class (e.g. after BLEND):\n')
        f.write(ta + '\n\n' + he + '\n\n')
        f.write('// 3) EmoteManager.applyPose - add these cases inside switch (e) { ... } after case BOW:\n')
        f.write(ca + '\n')
    en, ca, ta, he = java_189()
    with open(out + '/Emotes_1.8.9.java.txt', 'w') as f:
        f.write('// ===== Astral Collection emotes for hud-1.8.9 (Emotes.java) =====\n')
        f.write('// SALUTE already exists in 1.8.9 with the same pose; only the 5 others are added.\n')
        f.write('// 1) Emotes.Emote enum - append (change "SALUTE(\\"salute\\", \\"flag\\", 2500);" to end with ","):\n')
        f.write(en.rstrip(',') + ';\n\n')
        f.write('// 2) Emotes class body - add these fields + helper:\n')
        f.write(ta + '\n\n' + he + '\n\n')
        f.write('// 3) Emotes.apply - add inside switch (current) { ... } after case SALUTE (t = el / 1000F is already defined):\n')
        f.write(ca + '\n')
    with open(out + '/emotes.json', 'w') as f:
        json.dump([dict(id=e['id'], en=e['en'], it=e['it'], duration_s=e['dur'], loop=e['loop'],
                        glyph_1_21=e['glyph'], icon_1_8_9=e['icon'],
                        keyframes_deg={p: [list(r) for r in e['keys'][p]] for p in PART_ORDER if p in e['keys']}) for e in E],
                  f, indent=1, ensure_ascii=False)
    with open(out + '/lang_additions.txt', 'w') as f:
        f.write('# 1.21.11 / 26.4  en_us.json\n' + ''.join('  "astralclient.emote.%s": "%s",\n' % (e['id'], e['en']) for e in E))
        f.write('\n# 1.21.11 / 26.4  it_it.json\n' + ''.join('  "astralclient.emote.%s": "%s",\n' % (e['id'], e['it']) for e in E))
        f.write('\n# 1.8.9  en_US.lang\n' + ''.join('astralclient.emote.%s=%s\n' % (e['id'], e['en']) for e in E if e['id'] != 'salute'))
        f.write('\n# 1.8.9  it_IT.lang\n' + ''.join('astralclient.emote.%s=%s\n' % (e['id'], e['it']) for e in E if e['id'] != 'salute'))
    print('ok')
