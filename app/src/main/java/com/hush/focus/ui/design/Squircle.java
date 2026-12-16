package com.hush.focus.ui.design;

import android.graphics.Outline;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;
import android.view.ViewOutlineProvider;

/**
 * Continuous-curvature rounded rectangle. The corners follow a superellipse |x/a|^n + |y/b|^n = 1
 * with n = 5 instead of circular arcs.
 */
public final class Squircle {

    public static final float DEFAULT_EXPONENT = 5f;
    private static final int CORNER_STEPS = 12;

    private Squircle() {
    }



    /**
     * Provides the squircle clip path.
     */
    public interface PathProvider {
        Path getPath();
    }



    /**
     * Builds the squircle clip path for the given bounds.
     *
     * @param width the width
     * @param height the height
     * @param radius the radius
     * @return the resulting value
     */
    public static Path path(float width, float height, float radius) {
        return path(width, height, radius, DEFAULT_EXPONENT);
    }



    /**
     * Builds the squircle clip path for the given bounds.
     *
     * @param width the width
     * @param height the height
     * @param radius the radius
     * @param exponent the exponent
     * @return the resulting value
     */
    public static Path path(float width, float height, float radius, float exponent) {
        Path path = new Path();
        if (width <= 0f || height <= 0f) {
            return path;
        }
        float r = Math.max(0f, Math.min(radius, Math.min(width, height) / 2f));
        if (r <= 0.5f) {
            path.addRect(0f, 0f, width, height, Path.Direction.CW);
            return path;
        }
        float power = 2f / exponent;

        path.moveTo(r, 0f);
        path.lineTo(width - r, 0f);

        for (int i = 1; i <= CORNER_STEPS; i++) {
            double t = ((double) i / CORNER_STEPS) * (Math.PI / 2);
            path.lineTo(width - r + r * sx(t, power), r - r * cx(t, power));
        }
        path.lineTo(width, height - r);

        for (int i = 1; i <= CORNER_STEPS; i++) {
            double t = ((double) i / CORNER_STEPS) * (Math.PI / 2);
            path.lineTo(width - r + r * cx(t, power), height - r + r * sx(t, power));
        }
        path.lineTo(r, height);

        for (int i = 1; i <= CORNER_STEPS; i++) {
            double t = ((double) i / CORNER_STEPS) * (Math.PI / 2);
            path.lineTo(r - r * sx(t, power), height - r + r * cx(t, power));
        }
        path.lineTo(0f, r);

        for (int i = 1; i <= CORNER_STEPS; i++) {
            double t = ((double) i / CORNER_STEPS) * (Math.PI / 2);
            path.lineTo(r - r * cx(t, power), r - r * sx(t, power));
        }
        path.close();
        return path;
    }



    /**
     * Outline provider.
     *
     * @param pathProvider the path provider
     * @return the resulting value
     */
    @SuppressWarnings("deprecation")
    public static ViewOutlineProvider outlineProvider(final PathProvider pathProvider) {
        return new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                Path p = pathProvider.getPath();
                if (!p.isEmpty()) {
                    outline.setConvexPath(p);
                }
            }
        };
    }



    /**
     * Clip outline.
     *
     * @param view target view
     * @param path the path
     */
    @SuppressWarnings("deprecation")
    public static void clipOutline(View view, final Path path) {
        view.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline outline) {
                if (!path.isEmpty()) {
                    outline.setConvexPath(path);
                }
            }
        });
        view.setClipToOutline(true);
    }



    /**
     * Path for.
     *
     * @param view target view
     * @param radiusDp the radius dp
     * @return the resulting value
     */
    public static Path pathFor(View view, float radiusDp) {
        return path(
                (float) view.getWidth(),
                (float) view.getHeight(),
                Dimensions.dp(view.getContext(), radiusDp)
        );
    }



    /**
     * Computes the squircle bounds.
     *
     * @param width the width
     * @param height the height
     * @param radius the radius
     * @return the resulting value
     */
    public static RectF bounds(float width, float height, float radius) {
        return new RectF(0f, 0f, width, height);
    }

    public static Path fullSquircle(float width, float height) {
        return fullSquircle(width, height, DEFAULT_EXPONENT);
    }



    /**
     * Full squircle.
     *
     * @param width the width
     * @param height the height
     * @param exponent the exponent
     * @return the resulting value
     */
    public static Path fullSquircle(float width, float height, float exponent) {
        Path path = new Path();
        float a = width / 2f;
        float b = height / 2f;
        float power = 2f / exponent;
        int steps = 96;
        for (int i = 0; i < steps; i++) {
            double theta = ((double) i / steps) * 2 * Math.PI;
            float c = (float) Math.cos(theta);
            float s = (float) Math.sin(theta);
            float x = a + a * sign(c) * pow(Math.abs(c), power);
            float y = b + b * sign(s) * pow(Math.abs(s), power);
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        path.close();
        return path;
    }

    private static float sx(double t, float power) {
        return pow((float) Math.sin(t), power);
    }

    private static float cx(double t, float power) {
        return pow((float) Math.cos(t), power);
    }

    private static float pow(float base, float exponent) {
        return (float) Math.pow((double) base, (double) exponent);
    }

    private static float sign(float value) {
        return value < 0f ? -1f : 1f;
    }
}
