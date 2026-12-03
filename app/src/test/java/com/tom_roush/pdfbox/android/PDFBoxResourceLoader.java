package com.tom_roush.pdfbox.android;

import android.content.Context;
import android.content.res.AssetManager;
import java.io.IOException;
import java.io.InputStream;

public class PDFBoxResourceLoader {

    private static AssetManager ASSET_MANAGER = null;

    public static void init(Context context) {
        if (context != null) {
            ASSET_MANAGER = context.getAssets();
        }
    }

    public static boolean isReady() {
        return ASSET_MANAGER != null;
    }

    public static InputStream getStream(String path) throws IOException {
        if (ASSET_MANAGER != null) {
            try {
                return ASSET_MANAGER.open(path);
            } catch (Exception ignored) {}
        }

        InputStream is = PDFBoxResourceLoader.class.getResourceAsStream("/" + path);
        if (is != null) return is;

        is = PDFBoxResourceLoader.class.getResourceAsStream("/assets/" + path);
        if (is != null) return is;

        is = PDFBoxResourceLoader.class.getClassLoader().getResourceAsStream("assets/" + path);
        if (is != null) return is;

        is = PDFBoxResourceLoader.class.getClassLoader().getResourceAsStream(path);
        if (is != null) return is;

        throw new IOException("Resource not found: " + path);
    }
}
