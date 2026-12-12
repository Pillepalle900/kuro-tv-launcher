package com.kurotv.launcher;

import android.app.WallpaperManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.ImageView;

import java.io.File;

public class BackgroundHelper {

    public static void apply(Context ctx, Config cfg, ImageView bgView, View dimView) {
        if ("black".equals(cfg.background)) {
            bgView.setImageDrawable(null);
            bgView.setBackgroundColor(cfg.getThemeBackgroundColor());
            dimView.setVisibility(View.GONE);
            return;
        }

        Bitmap src = null;
        if (cfg.backgroundImage != null && !cfg.backgroundImage.isEmpty()) {
            src = decodeSampled(cfg.backgroundImage, 1920, 1080);
        }

        if ("blur".equals(cfg.background) && src == null) {
            try {
                Drawable d = WallpaperManager.getInstance(ctx).getDrawable();
                if (d instanceof BitmapDrawable) {
                    src = ((BitmapDrawable) d).getBitmap();
                } else if (d != null) {
                    Bitmap b = Bitmap.createBitmap(320, 180, Bitmap.Config.ARGB_8888);
                    Canvas c = new Canvas(b);
                    d.setBounds(0, 0, 320, 180);
                    d.draw(c);
                    src = b;
                }
            } catch (Throwable ignored) {
            }
        }

        if (src == null) {
            bgView.setImageDrawable(null);
            bgView.setBackgroundColor(cfg.getThemeBackgroundColor());
            dimView.setVisibility(View.GONE);
            return;
        }

        if ("blur".equals(cfg.background)) {
            Bitmap blurred = fastBlur(src);
            bgView.setImageBitmap(blurred);
            bgView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            dimView.setBackgroundColor(0x99000000);
            dimView.setVisibility(View.VISIBLE);
        } else {
            bgView.setImageBitmap(src);
            bgView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            dimView.setBackgroundColor(0x8C000000); // ~55% Schwarz-Overlay
            dimView.setVisibility(View.VISIBLE);
        }
    }

    private static Bitmap decodeSampled(String path, int reqW, int reqH) {
        try {
            File f = new File(path);
            if (!f.exists() || !f.canRead()) return null;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, opts);
            int inSample = 1;
            int h = opts.outHeight;
            int w = opts.outWidth;
            if (h > reqH || w > reqW) {
                int halfH = h / 2;
                int halfW = w / 2;
                while ((halfH / inSample) >= reqH && (halfW / inSample) >= reqW) {
                    inSample *= 2;
                }
            }
            opts.inJustDecodeBounds = false;
            opts.inSampleSize = inSample;
            return BitmapFactory.decodeFile(path, opts);
        } catch (Throwable t) {
            return null;
        }
    }

    private static Bitmap fastBlur(Bitmap src) {
        try {
            int w = Math.max(16, src.getWidth() / 8);
            int h = Math.max(9, src.getHeight() / 8);
            Bitmap small = Bitmap.createScaledBitmap(src, w, h, true);
            Bitmap work = small.copy(Bitmap.Config.ARGB_8888, true);
            int[] pix = new int[w * h];
            int[] tmp = new int[w * h];
            work.getPixels(pix, 0, w, 0, 0, w, h);

            for (int pass = 0; pass < 3; pass++) {
                boxBlurHorizontal(pix, tmp, w, h, 3);
                boxBlurVertical(tmp, pix, w, h, 3);
            }
            work.setPixels(pix, 0, w, 0, 0, w, h);
            return work;
        } catch (Throwable t) {
            return src;
        }
    }

    private static void boxBlurHorizontal(int[] src, int[] dst, int w, int h, int radius) {
        int div = radius * 2 + 1;
        for (int y = 0; y < h; y++) {
            int row = y * w;
            for (int x = 0; x < w; x++) {
                int r = 0, g = 0, b = 0;
                for (int k = -radius; k <= radius; k++) {
                    int sx = Math.max(0, Math.min(w - 1, x + k));
                    int c = src[row + sx];
                    r += (c >> 16) & 0xFF;
                    g += (c >> 8) & 0xFF;
                    b += c & 0xFF;
                }
                dst[row + x] = 0xFF000000 | ((r / div) << 16) | ((g / div) << 8) | (b / div);
            }
        }
    }

    private static void boxBlurVertical(int[] src, int[] dst, int w, int h, int radius) {
        int div = radius * 2 + 1;
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                int r = 0, g = 0, b = 0;
                for (int k = -radius; k <= radius; k++) {
                    int sy = Math.max(0, Math.min(h - 1, y + k));
                    int c = src[sy * w + x];
                    r += (c >> 16) & 0xFF;
                    g += (c >> 8) & 0xFF;
                    b += c & 0xFF;
                }
                dst[y * w + x] = 0xFF000000 | ((r / div) << 16) | ((g / div) << 8) | (b / div);
            }
        }
    }
}
