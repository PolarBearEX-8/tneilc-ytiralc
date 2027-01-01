package need.clarity.agent;

import java.net.URL;
import java.net.URLClassLoader;

public final class ClarityIsolatedLoader extends URLClassLoader {
    private static final String CHILD_FIRST = "need.clarity.agent.net.";

    public ClarityIsolatedLoader(URL[] uRLs, ClassLoader classLoader) {
        super(uRLs, classLoader);
    }

    @Override
    protected Class loadClass(String string, boolean bl) throws ClassNotFoundException {
        synchronized (this.getClassLoadingLock(string)) {
            var class_ = this.findLoadedClass(string);
            if (class_ == null && string.startsWith("need.clarity.agent.net.")) {
                try {
                    class_ = this.findClass(string);
                } catch (ClassNotFoundException classNotFoundException) {
                }
            }

            if (class_ == null) {
                return super.loadClass(string, bl);
            }

            if (bl) {
                this.resolveClass(class_);
            }

            return class_;
        }
    }
}
