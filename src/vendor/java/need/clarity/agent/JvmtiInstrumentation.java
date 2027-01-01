package need.clarity.agent;

import java.lang.instrument.ClassDefinition;
import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.lang.instrument.UnmodifiableClassException;
import java.nio.charset.StandardCharsets;
import java.security.ProtectionDomain;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.jar.JarFile;

public final class JvmtiInstrumentation implements Instrumentation {
    private static final CopyOnWriteArrayList<JvmtiInstrumentation.Entry> transformers =
            new CopyOnWriteArrayList<>();

    private static native Class[] n_getAllLoadedClasses();

    private static native boolean n_isModifiable(Class class_);

    private static native int n_retransform(Class[] class_);

    private static native int n_appendSystem(String string);

    private static native int n_appendBoot(String string);

    private static native int n_addModuleOpens(Module module, String string, Module module1);

    private static native void n_setHookEnabled(boolean bl);

    public static byte[] dispatch(ClassLoader classLoader, String string, Class class_, byte[] b) {
        byte[] c = b;

        for (var entry : transformers) {
            try {
                byte[] d =
                        entry.tf.transform(classLoader, string, class_, (ProtectionDomain) null, c);
                if (d != null) {
                    c = d;
                }
            } catch (Throwable throwable) {
            }
        }

        return c == b ? null : c;
    }

    @Override
    public void addTransformer(ClassFileTransformer classFileTransformer, boolean bl) {
        transformers.add(new JvmtiInstrumentation.Entry(classFileTransformer, bl));
        n_setHookEnabled(true);
    }

    @Override
    public void addTransformer(ClassFileTransformer classFileTransformer) {
        this.addTransformer(classFileTransformer, false);
    }

    @Override
    public boolean removeTransformer(ClassFileTransformer classFileTransformer) {
        boolean bl = transformers.removeIf(entry -> entry.tf == classFileTransformer);
        if (transformers.isEmpty()) {
            n_setHookEnabled(false);
        }

        return bl;
    }

    @Override
    public boolean isRetransformClassesSupported() {
        return true;
    }

    @Override
    public void retransformClasses(Class... class_) throws UnmodifiableClassException {
        if (class_ != null && class_.length != 0) {
            int i = n_retransform(class_);
            if (i != 0) {
                String string = String.valueOf(i);
                throw new UnmodifiableClassException("jvmti RetransformClasses error " + string);
            }
        }
    }

    @Override
    public boolean isModifiableClass(Class class_) {
        return n_isModifiable(class_);
    }

    @Override
    public Class[] getAllLoadedClasses() {
        return n_getAllLoadedClasses();
    }

    @Override
    public void appendToBootstrapClassLoaderSearch(JarFile jarFile) {
        n_appendBoot(jarFile.getName());
    }

    @Override
    public void appendToSystemClassLoaderSearch(JarFile jarFile) {
        n_appendSystem(jarFile.getName());
    }

    @Override
    public boolean isModifiableModule(Module module) {
        return true;
    }

    @Override
    public void redefineModule(
            Module module,
            Set<Module> set,
            Map<String, Set<Module>> map1,
            Map<String, Set<Module>> map,
            Set<Class<?>> set1,
            Map<Class<?>, List<Class<?>>> map2) {
        if (map != null) {
            for (var entry : map.entrySet()) {
                for (Module module1 : entry.getValue()) {
                    n_addModuleOpens(module, entry.getKey(), module1);
                }
            }
        }
    }

    @Override
    public boolean isRedefineClassesSupported() {
        return false;
    }

    @Override
    public void redefineClasses(ClassDefinition... classDefinition) {
        throw new UnsupportedOperationException("redefineClasses: use retransformClasses");
    }

    @Override
    public Class[] getInitiatedClasses(ClassLoader classLoader) {
        throw new UnsupportedOperationException();
    }

    @Override
    public long getObjectSize(Object object) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean isNativeMethodPrefixSupported() {
        return false;
    }

    @Override
    public void setNativeMethodPrefix(ClassFileTransformer classFileTransformer, String string) {
        throw new UnsupportedOperationException();
    }

    private record Entry(ClassFileTransformer tf, boolean canRetransform) {}
}
