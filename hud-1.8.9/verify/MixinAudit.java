import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import java.io.*;
import java.util.*;
import java.util.zip.*;

/**
 * Mixin target audit for the remapped (intermediary) mod jar.
 * Usage: java -cp asm.jar:asm-tree.jar:. MixinAudit <mod.jar> <minecraft-intermediary.jar> [more classpath jars...]
 * For every mixin listed in every *.mixins.json of the mod jar it checks:
 *  - each @Mixin target class exists in the game jar
 *  - each injector/accessor/invoker/@Shadow method target exists in the target class (or its supers)
 *  - each @At(INVOKE|FIELD|NEW) target owner/member/descriptor exists in the game jar (or supers)
 * and prints the require level, so a missing target with require=0 is reported as SOFT instead of FAIL.
 */
public class MixinAudit {
    static Map<String, ClassNode> game = new HashMap<>();
    static int fails = 0, softs = 0, oks = 0;

    public static void main(String[] a) throws Exception {
        for (int i = 1; i < a.length; i++) loadJar(a[i], game);
        Map<String, ClassNode> mod = new HashMap<>();
        Map<String, String> res = new HashMap<>();
        try (ZipInputStream z = new ZipInputStream(new FileInputStream(a[0]))) {
            ZipEntry e;
            while ((e = z.getNextEntry()) != null) {
                byte[] b = z.readAllBytes();
                if (e.getName().endsWith(".class")) { ClassNode cn = new ClassNode(); new ClassReader(b).accept(cn, 0); mod.put(cn.name, cn); }
                else if (e.getName().endsWith(".mixins.json")) res.put(e.getName(), new String(b, "UTF-8"));
            }
        }
        for (Map.Entry<String, String> cfg : res.entrySet()) {
            String j = cfg.getValue();
            String pkg = str(j, "package");
            boolean required = j.replaceAll("\\s", "").contains("\"required\":true");
            int defReq = j.replaceAll("\\s", "").contains("\"defaultRequire\":0") ? 0 : 1;
            System.out.println("== " + cfg.getKey() + " (required=" + required + ", defaultRequire=" + defReq + ")");
            for (String list : new String[]{"mixins", "client", "server"}) {
                int s = j.indexOf("\"" + list + "\"");
                if (s < 0) continue;
                String arr = j.substring(j.indexOf('[', s) + 1, j.indexOf(']', s));
                for (String n : arr.split(",")) {
                    n = n.trim().replace("\"", "");
                    if (n.isEmpty()) continue;
                    ClassNode mc = mod.get((pkg + "." + n).replace('.', '/'));
                    if (mc == null) { fail(n, "mixin class missing from jar", 1); continue; }
                    audit(mc, defReq, required);
                }
            }
        }
        System.out.println("\nRESULT: ok=" + oks + " soft-missing(require=0)=" + softs + " FAIL=" + fails);
        System.exit(fails == 0 ? 0 : 1);
    }

    static void audit(ClassNode mc, int defReq, boolean cfgRequired) {
        List<String> targets = new ArrayList<>();
        for (AnnotationNode an : anns(mc.invisibleAnnotations, mc.visibleAnnotations))
            if (an.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")) {
                for (Object v : vals(an, "value")) targets.add(((Type) v).getInternalName());
                for (Object v : vals(an, "targets")) targets.add(((String) v).replace('.', '/'));
            }
        String sn = mc.name.substring(mc.name.lastIndexOf('/') + 1);
        for (String t : targets) {
            if (!game.containsKey(t)) { fail(sn, "target class " + t + " missing", cfgRequired ? 1 : 0); continue; }
            ok(sn + " -> " + t);
        }
        for (MethodNode m : mc.methods) {
            for (AnnotationNode an : anns(m.invisibleAnnotations, m.visibleAnnotations)) {
                String d = an.desc;
                boolean inj = d.startsWith("Lorg/spongepowered/asm/mixin/injection/") && !d.contains("/callback/");
                boolean acc = d.equals("Lorg/spongepowered/asm/mixin/gen/Accessor;") || d.equals("Lorg/spongepowered/asm/mixin/gen/Invoker;");
                boolean shadow = d.equals("Lorg/spongepowered/asm/mixin/Shadow;");
                if (!inj && !acc && !shadow) continue;
                Object rq = val(an, "require");
                int req = rq == null ? defReq : (Integer) rq;
                if (!cfgRequired) req = Math.min(req, defReq);
                String where = sn + "." + m.name;
                if (shadow) { for (String t : targets) checkMember(where + " @Shadow", t, m.name, m.desc, true, req); continue; }
                if (acc) {
                    Object v = val(an, "value");
                    String name = v != null ? (String) v : m.name;
                    for (String t : targets) {
                        if (d.endsWith("Invoker;")) checkMember(where + " @Invoker", t, name, m.desc, true, req);
                        else checkField(where + " @Accessor", t, name, req);
                    }
                    continue;
                }
                for (Object mv : vals(an, "method")) {
                    String sel = (String) mv;
                    String name = sel, desc = null;
                    int p = sel.indexOf('(');
                    if (p >= 0) { name = sel.substring(0, p); desc = sel.substring(p); }
                    if (name.startsWith("L") && name.contains(";")) name = name.substring(name.indexOf(';') + 1);
                    for (String t : targets) checkMember(where + " method=" + sel, t, name, desc, true, req);
                }
                List<AnnotationNode> ats = new ArrayList<>();
                Object at = val(an, "at");
                if (at instanceof AnnotationNode) ats.add((AnnotationNode) at);
                else if (at instanceof List) for (Object o : (List<?>) at) ats.add((AnnotationNode) o);
                for (AnnotationNode atn : ats) {
                    String kind = (String) val(atn, "value");
                    String tgt = (String) val(atn, "target");
                    if (tgt == null || tgt.isEmpty()) continue;
                    if ("INVOKE".equals(kind) || "INVOKE_ASSIGN".equals(kind) || "INVOKE_STRING".equals(kind)) {
                        int semi = tgt.indexOf(';');
                        String owner = tgt.substring(1, semi), rest = tgt.substring(semi + 1);
                        int pp = rest.indexOf('(');
                        checkMember(where + " @At " + tgt, owner, rest.substring(0, pp), rest.substring(pp), false, req);
                    } else if ("FIELD".equals(kind)) {
                        int semi = tgt.indexOf(';');
                        String owner = tgt.substring(1, semi), rest = tgt.substring(semi + 1);
                        checkField(where + " @At " + tgt, owner, rest.substring(0, rest.indexOf(':')), req);
                    } else if ("NEW".equals(kind)) {
                        String c = tgt.startsWith("L") ? tgt.substring(1, tgt.length() - 1) : tgt;
                        if (game.containsKey(c) || c.startsWith("java/")) ok(where); else fail(where, "NEW " + c + " missing", req);
                    }
                }
            }
        }
    }

    static void checkMember(String where, String owner, String name, String desc, boolean allowLib, int req) {
        if (owner.startsWith("java/") || owner.startsWith("org/lwjgl") || owner.startsWith("com/google")) { ok(where); return; }
        for (String c = owner; c != null; ) {
            ClassNode cn = game.get(c);
            if (cn == null) break;
            for (MethodNode m : cn.methods)
                if (m.name.equals(name) && (desc == null || m.desc.equals(desc))) { ok(where); return; }
            for (String itf : cn.interfaces) { ClassNode ic = game.get(itf); if (ic != null) for (MethodNode m : ic.methods) if (m.name.equals(name) && (desc == null || m.desc.equals(desc))) { ok(where); return; } }
            c = cn.superName;
        }
        fail(where, "member " + owner + "." + name + (desc == null ? "" : desc) + " not found", req);
    }

    static void checkField(String where, String owner, String name, int req) {
        for (String c = owner; c != null; ) {
            ClassNode cn = game.get(c);
            if (cn == null) break;
            for (FieldNode f : cn.fields) if (f.name.equals(name)) { ok(where); return; }
            c = cn.superName;
        }
        fail(where, "field " + owner + "." + name + " not found", req);
    }

    static void ok(String w) { oks++; }
    static void fail(String w, String msg, int req) {
        if (req > 0) { fails++; System.out.println("FAIL  " + w + ": " + msg); }
        else { softs++; System.out.println("SOFT  " + w + ": " + msg + " (require=0, feature disables itself)"); }
    }

    @SafeVarargs static List<AnnotationNode> anns(List<AnnotationNode>... ls) { List<AnnotationNode> r = new ArrayList<>(); for (List<AnnotationNode> l : ls) if (l != null) r.addAll(l); return r; }
    static Object val(AnnotationNode a, String k) { if (a.values == null) return null; for (int i = 0; i < a.values.size(); i += 2) if (a.values.get(i).equals(k)) return a.values.get(i + 1); return null; }
    static List<?> vals(AnnotationNode a, String k) { Object v = val(a, k); if (v == null) return Collections.emptyList(); if (v instanceof List) return (List<?>) v; return Collections.singletonList(v); }
    static String str(String j, String k) { int i = j.indexOf("\"" + k + "\""); int q = j.indexOf('"', j.indexOf(':', i) + 1); return j.substring(q + 1, j.indexOf('"', q + 1)); }
    static void loadJar(String p, Map<String, ClassNode> into) throws IOException {
        try (ZipInputStream z = new ZipInputStream(new FileInputStream(p))) {
            ZipEntry e;
            while ((e = z.getNextEntry()) != null) if (e.getName().endsWith(".class")) {
                ClassNode cn = new ClassNode(); new ClassReader(z.readAllBytes()).accept(cn, ClassReader.SKIP_CODE); into.putIfAbsent(cn.name, cn);
            }
        }
    }
}
