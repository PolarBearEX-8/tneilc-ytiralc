package dev.clarity.util;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class ClResource {
    private ClResource() {}

    public static InputStream stream(Class class_, String string) {
        InputStream inputStream = class_.getResourceAsStream(string);
        if (inputStream != null) {
            return inputStream;
        }

        String string1 = string.startsWith("/") ? string.substring(1) : string;
        ClassLoader[] classLoaders =
                new ClassLoader[] {
                    Thread.currentThread().getContextClassLoader(),
                    class_.getClassLoader(),
                    ClassLoader.getSystemClassLoader()
                };

        for (ClassLoader classLoader : classLoaders) {
            if (classLoader != null) {
                inputStream = classLoader.getResourceAsStream(string1);
                if (inputStream != null) {
                    return inputStream;
                }
            }
        }

        String string2 = System.getProperty("clarity.resources.jar");
        if (string2 != null) {
            try {
                final ZipFile zipFile = new ZipFile(string2);
                ZipEntry zipEntry = zipFile.getEntry(string1);
                if (zipEntry != null) {
                    return new FilterInputStream(zipFile.getInputStream(zipEntry)) {
                        @Override
                        public void close() throws IOException {
                            super.close();
                            zipFile.close();
                        }
                    };
                }

                zipFile.close();
            } catch (IOException iOException) {
            }
        }

        return null;
    }

    public static byte[] bytes(Class class_, String string) {
        try (InputStream inputStream = stream(class_, string)) {
            return inputStream == null ? null : inputStream.readAllBytes();
        } catch (IOException iOException) {
            return null;
        }
    }
}
