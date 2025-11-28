package com.filesectool.util;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

public class ConfigUtil {
    private static final String CONFIG_DIR = System.getProperty("user.home") + File.separator + ".file-sectool";
    private static final String CONFIG_FILE = CONFIG_DIR + File.separator + "config.properties";
    private static final String KEY_NAME = "key";

    public static String loadKey() {
        try {
            Path pdir = Paths.get(CONFIG_DIR);
            if (!Files.exists(pdir)) return null;
            File f = new File(CONFIG_FILE);
            if (!f.exists()) return null;
            Properties prop = new Properties();
            try (InputStream in = new FileInputStream(f)) {
                prop.load(in);
                return prop.getProperty(KEY_NAME);
            }
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static boolean saveKey(String key24) {
        try {
            Path pdir = Paths.get(CONFIG_DIR);
            if (!Files.exists(pdir)) Files.createDirectories(pdir);
            File f = new File(CONFIG_FILE);
            Properties prop = new Properties();
            prop.setProperty(KEY_NAME, key24);
            try (OutputStream out = new FileOutputStream(f)) {
                prop.store(out, "file-sec-tool config");
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}
