package com.bioinfo.phosscope.desktop.i18n;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.bioinfo.phosscope.model.Language;

import org.junit.jupiter.api.Test;

/** French and English expose the same keys, and the guide is loaded. */
class MessagesTest {

    @Test
    void bothLanguagesHaveTheSameKeys() {
        Messages english = Messages.of(Language.EN);
        Messages french = Messages.of(Language.FR);
        assertEquals(english.keys(), french.keys());
        assertEquals("!missing!", english.get("missing"));
        assertTrue(english.guide().contains("PhosScope"));
        assertTrue(french.guide().contains("PhosScope"));
        assertEquals(Language.EN, Messages.of(null).language());
    }

    @Test
    void missingOrUnreadableGuideFallsBackToTheTitle() throws Exception {
        assertEquals(
                Messages.of(Language.EN).get("help.title"),
                guideFrom(loader(name -> name.contains("/help/guide_"), false)));
        assertEquals(
                Messages.of(Language.FR).get("help.title"),
                guideFrom(loader(name -> name.contains("/help/guide_"), true)));
    }

    private static String guideFrom(ClassLoader loader) throws Exception {
        Class<?> type = loader.loadClass(Messages.class.getName());
        Object messages = type.getMethod("of", Language.class).invoke(null, Language.EN);
        if (loader.toString().contains("fr-guide")) {
            messages = type.getMethod("of", Language.class).invoke(null, Language.FR);
        }
        return (String) type.getMethod("guide").invoke(messages);
    }

    private static ClassLoader loader(java.util.function.Predicate<String> hide, boolean french) {
        java.net.URL classes;
        try {
            classes =
                    Messages.class
                            .getProtectionDomain()
                            .getCodeSource()
                            .getLocation()
                            .toURI()
                            .toURL();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        return new java.net.URLClassLoader(
                new java.net.URL[] {classes}, Messages.class.getClassLoader()) {
            @Override
            public String toString() {
                return french ? "fr-guide" : "en-guide";
            }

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
                            // Fall through to the parent for shared types.
                        }
                    }
                    return super.loadClass(name, resolve);
                }
            }

            @Override
            public java.io.InputStream getResourceAsStream(String name) {
                if (hide.test(name)) {
                    if (french) {
                        return new java.io.InputStream() {
                            @Override
                            public int read() throws java.io.IOException {
                                throw new java.io.IOException("unreadable");
                            }
                        };
                    }
                    return null;
                }
                return super.getResourceAsStream(name);
            }
        };
    }
}
