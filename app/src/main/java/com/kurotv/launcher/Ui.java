package com.kurotv.launcher;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;

public class Ui {

    public static final int COLOR_DOCK_BG = 0xD9141417; // #141417 @ 85%
    public static final int COLOR_DOCK_BORDER = 0x1FFFFFFF; // rgba(255,255,255,0.12)
    public static final int COLOR_TILE_BG = Color.parseColor("#141418");
    public static final int COLOR_TILE_BORDER = 0x1EFFFFFF;
    public static final int COLOR_TEXT_SECONDARY = Color.parseColor("#A0A0A5");

    public static int dp(Context ctx, int dp) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, ctx.getResources().getDisplayMetrics()));
    }

    public static GradientDrawable makeTileDrawable(Context ctx, int bgColor, int strokeColor, int strokePx, int radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setColor(bgColor);
        gd.setStroke(strokePx, strokeColor);
        gd.setCornerRadius(dp(ctx, radiusDp));
        return gd;
    }

    public static GradientDrawable makeAmbientSquircle(Context ctx, int topColor, int bottomColor, int radiusDp) {
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{topColor, bottomColor}
        );
        gd.setCornerRadius(dp(ctx, radiusDp));
        return gd;
    }

    public static int blendColor(int c1, int c2, float ratio) {
        float inv = 1f - ratio;
        int r = Math.round(Color.red(c1) * inv + Color.red(c2) * ratio);
        int g = Math.round(Color.green(c1) * inv + Color.green(c2) * ratio);
        int b = Math.round(Color.blue(c1) * inv + Color.blue(c2) * ratio);
        return Color.rgb(Math.max(0, Math.min(255, r)),
                Math.max(0, Math.min(255, g)),
                Math.max(0, Math.min(255, b)));
    }

    public interface FocusListener {
        void onTileFocusChanged(View tile, boolean hasFocus);
    }

    public static class SquircleTile {
        public FrameLayout card;
        public ImageView image;
        public ValueAnimator glowAnimator;
        public String label;
    }

    public static SquircleTile createSquircleTile(final Context ctx, final Config cfg, String label, final FocusListener listener) {
        final int sizePx = dp(ctx, cfg.getIconSizeDp());
        final int radiusDp = cfg.getIconRadiusDp();
        final int accent = cfg.getAccentColor();
        final int borderNormal = Math.max(1, dp(ctx, 1));
        final int borderFocus = Math.max(2, Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 1.5f, ctx.getResources().getDisplayMetrics())));

        final FrameLayout card = new FrameLayout(ctx);
        card.setLayoutParams(new LinearLayout.LayoutParams(sizePx, sizePx));
        card.setFocusable(true);
        card.setFocusableInTouchMode(true);
        card.setClipToOutline(true);
        card.setBackground(makeTileDrawable(ctx, COLOR_TILE_BG, Color.TRANSPARENT, 0, radiusDp));
        card.setForeground(makeTileDrawable(ctx, Color.TRANSPARENT, COLOR_TILE_BORDER, borderNormal, radiusDp));

        final ImageView iv = new ImageView(ctx);
        iv.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        card.addView(iv);

        final SquircleTile holder = new SquircleTile();
        holder.card = card;
        holder.image = iv;
        holder.label = label;

        card.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) {}
            @Override public void onViewDetachedFromWindow(View v) {
                if (holder.glowAnimator != null) {
                    holder.glowAnimator.cancel();
                    holder.glowAnimator = null;
                }
            }
        });

        card.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                if (holder.glowAnimator != null) {
                    holder.glowAnimator.cancel();
                    holder.glowAnimator = null;
                }
                if (hasFocus) {
                    card.setElevation(dp(ctx, 14));
                    v.animate()
                            .scaleX(1.15f)
                            .scaleY(1.15f)
                            .alpha(1.0f)
                            .setDuration(220)
                            .setInterpolator(new OvershootInterpolator(1.35f))
                            .start();

                    final int glowSoft = Color.argb(170, Color.red(accent), Color.green(accent), Color.blue(accent));
                    final GradientDrawable fg = makeTileDrawable(ctx, Color.TRANSPARENT, accent, borderFocus, radiusDp);
                    card.setForeground(fg);

                    ValueAnimator anim = ValueAnimator.ofFloat(0f, 1f);
                    anim.setDuration(1300);
                    anim.setRepeatCount(ValueAnimator.INFINITE);
                    anim.setRepeatMode(ValueAnimator.REVERSE);
                    anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                        @Override
                        public void onAnimationUpdate(ValueAnimator animation) {
                            float f = (float) animation.getAnimatedValue();
                            fg.setStroke(borderFocus, blendColor(accent, glowSoft, f));
                        }
                    });
                    anim.start();
                    holder.glowAnimator = anim;
                } else {
                    card.setForeground(makeTileDrawable(ctx, Color.TRANSPARENT, COLOR_TILE_BORDER, borderNormal, radiusDp));
                    card.setElevation(0f);
                    v.animate()
                            .scaleX(1.0f)
                            .scaleY(1.0f)
                            .setDuration(180)
                            .setInterpolator(new DecelerateInterpolator())
                            .start();
                }

                if (listener != null) {
                    listener.onTileFocusChanged(v, hasFocus);
                }
            }
        });

        return holder;
    }

    public static void applyDockMagnification(LinearLayout strip, View focusedView, Context ctx) {
        int focusedIdx = -1;
        for (int i = 0; i < strip.getChildCount(); i++) {
            if (strip.getChildAt(i) == focusedView) {
                focusedIdx = i;
                break;
            }
        }
        int shiftPx = dp(ctx, 6);
        int outerShiftPx = dp(ctx, 3);
        for (int i = 0; i < strip.getChildCount(); i++) {
            View child = strip.getChildAt(i);
            if (!(child instanceof FrameLayout)) continue;
            if (focusedIdx == -1) {
                child.animate().translationX(0f).scaleX(1f).scaleY(1f).alpha(1f).setDuration(180).start();
            } else if (i == focusedIdx) {
                child.animate().translationX(0f).setDuration(200).start();
            } else {
                int dist = i - focusedIdx;
                float tx = (dist < 0) ? (dist == -1 ? -shiftPx : -outerShiftPx) : (dist == 1 ? shiftPx : outerShiftPx);
                float sc = (Math.abs(dist) == 1) ? 1.04f : 1.0f;
                child.animate()
                        .translationX(tx)
                        .scaleX(sc)
                        .scaleY(sc)
                        .setDuration(200)
                        .setInterpolator(new DecelerateInterpolator())
                        .start();
            }
        }
    }

    public static void playLaunchAnimation(final View tileView, final Runnable onLaunch) {
        tileView.animate()
                .scaleX(1.24f)
                .scaleY(1.24f)
                .alpha(0.75f)
                .setDuration(130)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        onLaunch.run();
                        tileView.postDelayed(new Runnable() {
                            @Override
                            public void run() {
                                tileView.setScaleX(tileView.hasFocus() ? 1.15f : 1.0f);
                                tileView.setScaleY(tileView.hasFocus() ? 1.15f : 1.0f);
                                tileView.setAlpha(1.0f);
                            }
                        }, 350L);
                    }
                })
                .start();
    }

    public static void applySquircleVisual(Context ctx, Config cfg, SquircleTile tile, AppRepository.Visual v) {
        if (v == null || v.drawable == null) return;
        int radius = cfg.getIconRadiusDp();
        if (v.isFullBleed) {
            tile.image.setPadding(0, 0, 0, 0);
            tile.image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            tile.image.setImageDrawable(v.drawable);
            int bg = v.ambientColor != 0 ? v.ambientColor : COLOR_TILE_BG;
            tile.card.setBackground(makeTileDrawable(ctx, bg, Color.TRANSPARENT, 0, radius));
        } else {
            int pad = dp(ctx, Math.max(10, Math.round(cfg.getIconSizeDp() * 0.16f)));
            tile.image.setPadding(pad, pad, pad, pad);
            tile.image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            tile.image.setImageDrawable(v.drawable);
            int top = blendColor(v.ambientColor, Color.WHITE, 0.08f);
            int bot = Color.parseColor("#0D0D10");
            tile.card.setBackground(makeAmbientSquircle(ctx, top, bot, radius));
        }
    }

    public static void applySystemSquircle(Context ctx, Config cfg, SquircleTile tile, int drawableRes, int tintColor) {
        int pad = dp(ctx, Math.max(14, Math.round(cfg.getIconSizeDp() * 0.24f)));
        tile.image.setPadding(pad, pad, pad, pad);
        tile.image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        Drawable d = ctx.getDrawable(drawableRes);
        if (d != null) {
            d = d.mutate();
            d.setTint(tintColor);
            tile.image.setImageDrawable(d);
        }
        int top = Color.parseColor("#383842");
        int bot = Color.parseColor("#1C1C22");
        tile.card.setBackground(makeAmbientSquircle(ctx, top, bot, cfg.getIconRadiusDp()));
    }
}
