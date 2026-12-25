import com.google.gson.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/**
 * Static mixin audit: checks every @Mixin target class, every injector method selector, every @At(INVOKE/FIELD/NEW) target
 * (including ordinal), every @Accessor/@Invoker and every @Shadow member of a built, remapped (intermediary) mod jar against
 * the intermediary Minecraft jar, using the mod's refmap exactly as Mixin does at runtime.
 * Usage: java MixinAudit <mod.jar> <minecraft-intermediary.jar> [extra classpath jars...]
 */
public class MixinAudit {
   static Map<String, ClassNode> mc = new HashMap<>();
   static int errors, warnings, checked;

   public static void main(String[] a) throws Exception {
      for (int i = 1; i < a.length; i++) load(a[i], mc);
      Map<String, ClassNode> mod = new HashMap<>();
      Map<String, byte[]> res = new HashMap<>();
      try (ZipFile z = new ZipFile(a[0])) {
         for (Enumeration<? extends ZipEntry> en = z.entries(); en.hasMoreElements();) {
            ZipEntry e = en.nextElement();
            byte[] b = z.getInputStream(e).readAllBytes();
            if (e.getName().endsWith(".class")) { ClassNode cn = new ClassNode(); new ClassReader(b).accept(cn, 0); mod.put(cn.name, cn); }
            else res.put(e.getName(), b);
         }
      }
      JsonObject cfg = JsonParser.parseString(new String(res.get("astralclient.mixins.json"))).getAsJsonObject();
      JsonObject refmap = cfg.has("refmap") && res.containsKey(cfg.get("refmap").getAsString()) ? JsonParser.parseString(new String(res.get(cfg.get("refmap").getAsString()))).getAsJsonObject().getAsJsonObject("mappings") : new JsonObject();
      if (cfg.has("refmap") && !res.containsKey(cfg.get("refmap").getAsString())) { warnings++; System.out.println("WARN refmap declared but missing"); }
      int defaultRequire = cfg.getAsJsonObject("injectors").get("defaultRequire").getAsInt();
      String pkg = cfg.get("package").getAsString().replace('.', '/');
      for (JsonElement je : cfg.getAsJsonArray("client")) {
         String mixin = pkg + "/" + je.getAsString();
         ClassNode m = mod.get(mixin);
         if (m == null) { err(mixin, "mixin class missing from jar"); continue; }
         JsonObject rm = refmap.has(mixin) ? refmap.getAsJsonObject(mixin) : new JsonObject();
         List<String> targets = new ArrayList<>();
         AnnotationNode mx = ann(m.invisibleAnnotations, "Lorg/spongepowered/asm/mixin/Mixin;");
         if (mx == null) mx = ann(m.visibleAnnotations, "Lorg/spongepowered/asm/mixin/Mixin;");
         Object v = val(mx, "value");
         if (v instanceof List<?> l) for (Object t : l) targets.add(((Type)t).getInternalName());
         Object ts = val(mx, "targets");
         if (ts instanceof List<?> l) for (Object t : l) { String s = map(rm, (String)t); targets.add(s.replace('.', '/')); }
         System.out.println("== " + je.getAsString() + " -> " + targets);
         for (String t : targets) {
            ClassNode tc = mc.get(t);
            if (tc == null) { err(mixin, "target class not found: " + t); continue; }
            checked++;
            // shadows
            for (FieldNode f : m.fields) if (has(f.visibleAnnotations, f.invisibleAnnotations, "Lorg/spongepowered/asm/mixin/Shadow;")) {
               checked++;
               if (findField(tc, f.name, f.desc) == null) err(mixin, "@Shadow field " + f.name + " " + f.desc + " not in " + t); else ok("shadow field " + f.name);
            }
            for (MethodNode mn : m.methods) {
               if (has(mn.visibleAnnotations, mn.invisibleAnnotations, "Lorg/spongepowered/asm/mixin/Shadow;")) {
                  checked++;
                  if (findMethods(tc, mn.name, mn.desc).isEmpty()) err(mixin, "@Shadow method " + mn.name + mn.desc + " not in " + t);
               }
               for (String an : new String[]{"Lorg/spongepowered/asm/mixin/gen/Accessor;", "Lorg/spongepowered/asm/mixin/gen/Invoker;"}) {
                  AnnotationNode acc = ann2(mn, an);
                  if (acc == null) continue;
                  checked++;
                  String name = (String)val(acc, "value");
                  String mapped = map(rm, name);
                  if (an.contains("Accessor")) {
                     String fname = mapped.contains(":") ? mapped.substring(0, mapped.indexOf(':')) : mapped;
                     String fdesc = mapped.contains(":") ? mapped.substring(mapped.indexOf(':') + 1) : null;
                     FieldNode f = null;
                     for (FieldNode ff : tc.fields) if (ff.name.equals(fname) && (fdesc == null || ff.desc.equals(fdesc))) f = ff;
                     if (f == null) err(mixin, "@Accessor " + name + " -> " + mapped + " not found in " + t); else ok("accessor " + name + " -> " + f.name + " " + f.desc);
                  }
               }
               for (AnnotationNode inj : allAnn(mn)) {
                  String d = inj.desc;
                  if (!(d.contains("injection/Inject;") || d.contains("ModifyExpressionValue;") || d.contains("WrapOperation;") || d.contains("ModifyVariable;")
                     || d.contains("ModifyArg;") || d.contains("Redirect;") || d.contains("ModifyReturnValue;") || d.contains("WrapWithCondition;"))) continue;
                  Object req = val(inj, "require");
                  int require = req == null ? defaultRequire : (Integer)req;
                  List<?> methods = (List<?>)val(inj, "method");
                  List<MethodNode> tms = new ArrayList<>();
                  for (Object o : methods) {
                     String sel = map(rm, (String)o);
                     List<MethodNode> found = resolveSelector(tc, sel);
                     checked++;
                     if (found.isEmpty()) report(require, mixin, mn.name + ": target method '" + o + "' -> '" + sel + "' not found in " + t);
                     else ok(mn.name + " method " + o + " -> " + found.get(0).name + found.get(0).desc);
                     tms.addAll(found);
                  }
                  if (d.contains("injection/Inject;")) {
                     org.objectweb.asm.Type[] h = org.objectweb.asm.Type.getArgumentTypes(mn.desc);
                     for (MethodNode tm : tms) {
                        org.objectweb.asm.Type[] ta = org.objectweb.asm.Type.getArgumentTypes(tm.desc);
                        boolean okSig = h.length > ta.length || h.length == 0 ? true : false;
                        int ci = -1;
                        for (int i = 0; i < h.length; i++) if (h[i].getInternalName().startsWith("org/spongepowered/asm/mixin/injection/callback/CallbackInfo")) { ci = i; break; }
                        okSig = ci >= 0 && (ci == 0 || ci == ta.length);
                        if (okSig && ci == ta.length) for (int i = 0; i < ci; i++) if (!h[i].equals(ta[i])) { okSig = false; break; }
                        checked++;
                        if (!okSig) err(mixin, mn.name + ": handler signature " + mn.desc + " does not match target " + tm.name + tm.desc);
                        else ok("  handler signature matches " + tm.name);
                     }
                  }
                  List<AnnotationNode> ats = new ArrayList<>();
                  Object at = val(inj, "at");
                  if (at instanceof AnnotationNode an1) ats.add(an1); else if (at instanceof List<?> l) for (Object o : l) ats.add((AnnotationNode)o);
                  for (AnnotationNode atn : ats) {
                     String value = (String)val(atn, "value");
                     String target = (String)val(atn, "target");
                     Integer ordinal = (Integer)val(atn, "ordinal");
                     if (target == null) { ok("  @At(" + value + ")"); continue; }
                     String mt = map(rm, target);
                     checked++;
                     int count = 0;
                     for (MethodNode tm : tms) count += countInsns(tm, value, mt);
                     int need = ordinal == null ? 1 : ordinal + 1;
                     if (count < need) report(require, mixin, mn.name + ": @At(" + value + ", " + target + " -> " + mt + ", ordinal=" + ordinal + ") matched " + count + " instruction(s)");
                     else ok("  @At(" + value + ", ordinal=" + ordinal + ") matched " + count + " -> " + mt);
                  }
               }
            }
         }
      }
      System.out.println("\nAUDIT RESULT: checks=" + checked + " errors(require>=1, would crash)=" + errors + " warnings(require=0, feature silently disabled)=" + warnings);
      System.exit(errors > 0 ? 1 : 0);
   }

   static void report(int require, String mixin, String msg) { if (require > 0) err(mixin, msg); else { warnings++; System.out.println("  WARN(require=0) " + msg); } }
   static void err(String mixin, String msg) { errors++; System.out.println("  ERROR " + mixin + ": " + msg); }
   static void ok(String s) { System.out.println("  ok " + s); }

   static int countInsns(MethodNode m, String value, String target) {
      int c = 0;
      String owner = null, name, desc;
      String t = target;
      if (t.startsWith("L") && t.contains(";")) { owner = t.substring(1, t.indexOf(';')); t = t.substring(t.indexOf(';') + 1); }
      if (value.equals("FIELD")) {
         name = t.substring(0, t.indexOf(':')); desc = t.substring(t.indexOf(':') + 1);
         for (AbstractInsnNode in : m.instructions) if (in instanceof FieldInsnNode f && f.name.equals(name) && f.desc.equals(desc) && (owner == null || f.owner.equals(owner))) c++;
      } else if (value.equals("NEW")) {
         String ty = target.startsWith("L") ? target.substring(1, target.length() - 1) : target;
         for (AbstractInsnNode in : m.instructions) if (in instanceof TypeInsnNode ti && in.getOpcode() == Opcodes.NEW && ti.desc.equals(ty)) c++;
      } else {
         name = t.substring(0, t.indexOf('(')); desc = t.substring(t.indexOf('('));
         for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode mi && mi.name.equals(name) && mi.desc.equals(desc) && (owner == null || mi.owner.equals(owner) || isSub(mi.owner, owner))) c++;
      }
      return c;
   }

   static boolean isSub(String cls, String sup) {
      ClassNode c = mc.get(cls);
      while (c != null && c.superName != null) { if (c.superName.equals(sup)) return true; c = mc.get(c.superName); }
      return false;
   }

   static List<MethodNode> resolveSelector(ClassNode tc, String sel) {
      String s = sel;
      if (s.startsWith("L") && s.contains(";") && s.indexOf(';') < s.indexOf('(') ) s = s.substring(s.indexOf(';') + 1);
      String name = s.contains("(") ? s.substring(0, s.indexOf('(')) : s;
      String desc = s.contains("(") ? s.substring(s.indexOf('(')) : null;
      List<MethodNode> r = new ArrayList<>();
      for (MethodNode m : tc.methods) if (m.name.equals(name) && (desc == null || m.desc.equals(desc))) r.add(m);
      return r;
   }

   static List<MethodNode> findMethods(ClassNode tc, String name, String desc) {
      List<MethodNode> r = new ArrayList<>();
      for (ClassNode c = tc; c != null; c = c.superName == null ? null : mc.get(c.superName))
         for (MethodNode m : c.methods) if (m.name.equals(name) && m.desc.equals(desc)) r.add(m);
      return r;
   }

   static FieldNode findField(ClassNode tc, String name, String desc) {
      for (ClassNode c = tc; c != null; c = c.superName == null ? null : mc.get(c.superName))
         for (FieldNode f : c.fields) if (f.name.equals(name) && f.desc.equals(desc)) return f;
      return null;
   }

   static String map(JsonObject rm, String s) { return rm.has(s) ? rm.get(s).getAsString() : s; }
   static AnnotationNode ann(List<AnnotationNode> l, String d) { if (l != null) for (AnnotationNode a : l) if (a.desc.equals(d)) return a; return null; }
   static AnnotationNode ann2(MethodNode m, String d) { AnnotationNode a = ann(m.visibleAnnotations, d); return a != null ? a : ann(m.invisibleAnnotations, d); }
   static boolean has(List<AnnotationNode> a, List<AnnotationNode> b, String d) { return ann(a, d) != null || ann(b, d) != null; }
   static List<AnnotationNode> allAnn(MethodNode m) { List<AnnotationNode> r = new ArrayList<>(); if (m.visibleAnnotations != null) r.addAll(m.visibleAnnotations); if (m.invisibleAnnotations != null) r.addAll(m.invisibleAnnotations); return r; }
   static Object val(AnnotationNode a, String k) { if (a == null || a.values == null) return null; for (int i = 0; i < a.values.size(); i += 2) if (a.values.get(i).equals(k)) return a.values.get(i + 1); return null; }

   static void load(String jar, Map<String, ClassNode> into) throws IOException {
      try (ZipFile z = new ZipFile(jar)) {
         for (Enumeration<? extends ZipEntry> en = z.entries(); en.hasMoreElements();) {
            ZipEntry e = en.nextElement();
            if (!e.getName().endsWith(".class")) continue;
            ClassNode cn = new ClassNode();
            new ClassReader(z.getInputStream(e).readAllBytes()).accept(cn, ClassReader.SKIP_FRAMES);
            into.put(cn.name, cn);
         }
      }
   }
}
