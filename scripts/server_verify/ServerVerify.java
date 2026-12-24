import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import org.objectweb.asm.tree.analysis.*;

/**
 * Simulates the dedicated-server bytecode verifier: a class is "absent" when it is net/minecraft/client/** or carries a
 * class-level @SideOnly(CLIENT) (the server jar lacks it, or FML's SideTransformer refuses to load it). Each method of
 * each mod class is analysed; an assignability check that needs an absent class (HotSpot rules: equal names, Object
 * and interface targets need no source load) is reported. Classes not on the jar list are assumed present (launcher
 * libraries), except net/minecraft/client/**. Args: classesDir jarList.txt. Run through scripts/server_verify.py, which
 * also drops classes that only load on the client.
 */
public class ServerVerify {
    static final String SIDEONLY = "Lnet/minecraftforge/fml/relauncher/SideOnly;";
    static final class Info { String sup; String[] itf; boolean iface; boolean client; }
    static final Map<String, Info> H = new HashMap<>();

    static final class Missing extends RuntimeException {
        final String cls;
        Missing(String c) { super(c, null, false, false); cls = c; }
    }

    static void index(byte[] b) {
        ClassReader cr = new ClassReader(b);
        Info i = new Info();
        i.sup = cr.getSuperName(); i.itf = cr.getInterfaces(); i.iface = (cr.getAccess() & Opcodes.ACC_INTERFACE) != 0;
        final boolean[] client = {cr.getClassName().startsWith("net/minecraft/client/")};
        cr.accept(new ClassVisitor(Opcodes.ASM9) {
            @Override public AnnotationVisitor visitAnnotation(String d, boolean v) {
                if (!SIDEONLY.equals(d)) return null;
                return new AnnotationVisitor(Opcodes.ASM9) {
                    @Override public void visitEnum(String n, String desc, String val) { if ("CLIENT".equals(val)) client[0] = true; }
                };
            }
        }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        i.client = client[0];
        H.putIfAbsent(cr.getClassName(), i);
    }

    static Info need(String name) {
        Info i = H.get(name);
        if (i == null) {
            if (name.startsWith("java/") || name.startsWith("javax/") || name.startsWith("jdk/") || name.startsWith("sun/")) {
                try {
                    Class<?> c = Class.forName(name.replace('/', '.'), false, ClassLoader.getPlatformClassLoader());
                    Info j = new Info();
                    j.sup = c.getSuperclass() == null ? null : c.getSuperclass().getName().replace('.', '/');
                    j.itf = Arrays.stream(c.getInterfaces()).map(x -> x.getName().replace('.', '/')).toArray(String[]::new);
                    j.iface = c.isInterface();
                    H.put(name, j);
                    return j;
                } catch (ClassNotFoundException e) { return null; }
            }
            // Not indexed: a client class by name is absent on a server; anything else (Guava, Gson, Netty, fastutil
            // and other launcher libraries) is assumed present, and its checks pass.
            if (name.startsWith("net/minecraft/client/")) throw new Missing(name);
            return null;
        }
        if (i.client) throw new Missing(name);
        return i;
    }

    static boolean subtype(String target, String src) {
        for (String c = src; c != null; ) {
            if (c.equals(target)) return true;
            Info i = need(c);
            if (i == null) return true; // unknown library type: cannot judge, assume it fits
            for (String it : i.itf) if (implementsItf(it, target)) return true;
            c = i.sup;
        }
        return false;
    }

    static boolean implementsItf(String itf, String target) {
        if (itf.equals(target)) return true;
        Info i = H.get(itf);
        if (i == null) return false;
        for (String s : i.itf) if (implementsItf(s, target)) return true;
        return false;
    }

    static final class V extends SimpleVerifier {
        V() { super(Opcodes.ASM9, null, null, null, false); }
        @Override protected boolean isInterface(Type t) { Info i = need(t.getInternalName()); return i != null && i.iface; }
        @Override protected Type getSuperClass(Type t) {
            Info i = need(t.getInternalName());
            if (i == null) return Type.getObjectType("java/lang/Object");
            return i.sup == null ? null : Type.getObjectType(i.sup);
        }
        @Override protected boolean isAssignableFrom(Type target, Type src) {
            if (target.equals(src)) return true;
            if (target.getSort() == Type.ARRAY || src.getSort() == Type.ARRAY) {
                if (target.getDescriptor().equals("Ljava/lang/Object;")) return true;
                if (target.getSort() == Type.ARRAY && src.getSort() == Type.ARRAY) {
                    Type te = target.getElementType(), se = src.getElementType();
                    if (target.getDimensions() == src.getDimensions() && te.getSort() == Type.OBJECT && se.getSort() == Type.OBJECT)
                        return isAssignableFrom(te, se);
                }
                return target.getDescriptor().equals("Ljava/lang/Cloneable;") || target.getDescriptor().equals("Ljava/io/Serializable;");
            }
            String t = target.getInternalName();
            if (t.equals("java/lang/Object")) return true;
            Info ti = need(t);
            if (ti == null || ti.iface) return true; // HotSpot: interface targets pass without loading the source
            return subtype(t, src.getInternalName());
        }
        // Merging two unrelated types: HotSpot uses the declared stack-map frame instead, so do not load anything here.
        @Override public BasicValue merge(BasicValue a, BasicValue b) {
            if (a.equals(b)) return a;
            try { return super.merge(a, b); } catch (Missing m) { return BasicValue.REFERENCE_VALUE; }
        }
    }

    public static void main(String[] a) throws Exception {
        Path classes = Paths.get(a[0]);
        for (String jar : Files.readAllLines(Paths.get(a[1]))) {
            jar = jar.replace("﻿", "").trim();
            if (jar.isEmpty()) continue;
            try (ZipFile z = new ZipFile(jar)) {
                for (Enumeration<? extends ZipEntry> e = z.entries(); e.hasMoreElements(); ) {
                    ZipEntry en = e.nextElement();
                    if (!en.getName().endsWith(".class") || en.getName().startsWith("META-INF")) continue;
                    try (InputStream in = z.getInputStream(en)) { index(in.readAllBytes()); } catch (Exception ignored) {}
                }
            } catch (IOException ignored) {}
        }
        List<Path> files = new ArrayList<>();
        Files.walk(classes).filter(p -> p.toString().endsWith(".class")).forEach(files::add);
        for (Path p : files) index(Files.readAllBytes(p));
        int n = 0;
        for (Path p : files) {
            ClassNode cn = new ClassNode();
            new ClassReader(Files.readAllBytes(p)).accept(cn, 0);
            Info self = H.get(cn.name);
            String tag = self != null && self.client ? "[class @SideOnly(CLIENT)] " : "";
            try { need(cn.name); if (cn.superName != null) subtype("java/lang/Object", cn.name); }
            catch (Missing m) { System.out.println(tag + cn.name + " :: <load> needs " + m.cls); n++; continue; }
            for (MethodNode mn : cn.methods) {
                if (mn.instructions.size() == 0) continue;
                boolean methodClient = false;
                if (mn.visibleAnnotations != null) for (AnnotationNode an : mn.visibleAnnotations)
                    if (SIDEONLY.equals(an.desc) && an.values != null && an.values.toString().contains("CLIENT")) methodClient = true;
                if (methodClient) continue; // stripped on the server before verification
                try { new Analyzer<>(new V()).analyze(cn.name, mn); }
                catch (AnalyzerException e) {
                    Throwable c = e; while (c.getCause() != null && !(c instanceof Missing)) c = c.getCause();
                    if (c instanceof Missing) { System.out.println(tag + cn.name + " :: " + mn.name + mn.desc + " needs " + ((Missing) c).cls); n++; }
                } catch (Missing m) { System.out.println(tag + cn.name + " :: " + mn.name + mn.desc + " needs " + m.cls); n++; }
            }
        }
        System.out.println("findings " + n + " classes " + files.size());
    }
}
