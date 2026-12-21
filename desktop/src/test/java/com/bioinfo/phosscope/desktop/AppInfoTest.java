package com.bioinfo.phosscope.desktop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;

/** Version fallbacks when the Maven resource is absent, incomplete or unreadable. */
class AppInfoTest {

    @Test
    void packagedVersionIsRead() {
        assertTrue(AppInfo.version().contains("0.1.0"));
    }

    @Test
    void missingResourceOrVersionBecomesDev() throws Exception {
        assertEquals("dev", versionFrom(loader(Mode.MISSING)));
        assertEquals("dev", versionFrom(loader(Mode.NO_VERSION)));
    }

    @Test
    void unreadableResourceFailsTheLoad() {
        ExceptionInInitializerError error =
                assertThrows(
                        ExceptionInInitializerError.class,
                        () -> versionFrom(loader(Mode.BROKEN)));
        assertTrue(error.getCause() instanceof UncheckedIOException);
    }

    private static String versionFrom(ClassLoader loader) throws Exception {
        Class<?> type = loader.loadClass(AppInfo.class.getName());
        return (String) type.getMethod("version").invoke(null);
    }

    private enum Mode {
        MISSING,
        NO_VERSION,
        BROKEN
    }

    private static ClassLoader loader(Mode mode) {
        URL classes;
        try {
            classes =
                    AppInfo.class
                            .getProtectionDomain()
                            .getCodeSource()
                            .getLocation()
                            .toURI()
                            .toURL();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        return new URLClassLoader(new URL[] {classes}, AppInfo.class.getClassLoader()) {
            @Override
            protected Class<?> loadClass(String name, boolean resolve)
                    throws ClassNotFoundException {
                synchronized (getClassLoadingLock(name)) {
                    Class<?> loaded = findLoadedClass(name);
                    if (loaded != null) {
                        return loaded;
                    }
                    if (name.startsWith("com.bioinfo.phosscope.desktop.")) {
                        try {
                            loaded = findClass(name);
                            if (resolve) {
                                resolveClass(loaded);
                            }
                            return loaded;
                        } catch (ClassNotFoundException ignored) {
                            // Shared types stay on the parent loader.
                        }
                    }
                    return super.loadClass(name, resolve);
                }
            }

            @Override
            public InputStream getResourceAsStream(String name) {
                if (!name.endsWith("app.properties")) {
                    return super.getResourceAsStream(name);
                }
                if (mode == Mode.MISSING) {
                    return null;
                }
                if (mode == Mode.NO_VERSION) {
                    return new ByteArrayInputStream("other=1\n".getBytes(StandardCharsets.UTF_8));
                }
                return new InputStream() {
                    @Override
                    public int read() throws IOException {
                        throw new IOException("unreadable");
                    }
                };
            }
        };
    }
}
