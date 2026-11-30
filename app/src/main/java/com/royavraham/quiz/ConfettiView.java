package com.royavraham.quiz;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

import java.util.Random;

/** Lightweight confetti burst drawn on a canvas. Touches pass through to the views beneath. */
public class ConfettiView extends View {
    private static final int COUNT = 140;
    private static final long DURATION_NS = 4_500_000_000L;

    private final int[] colors;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random rnd = new Random();
    private float[] x, y, vx, vy, rot, vr, w, h;
    private int[] col;
    private long start, last;

    public ConfettiView(Context ctx, int[] colors) {
        super(ctx);
        this.colors = colors;
    }

    private void init() {
        int width = getWidth();
        float d = getResources().getDisplayMetrics().density;
        x = new float[COUNT]; y = new float[COUNT]; vx = new float[COUNT]; vy = new float[COUNT];
        rot = new float[COUNT]; vr = new float[COUNT]; w = new float[COUNT]; h = new float[COUNT];
        col = new int[COUNT];
        for (int i = 0; i < COUNT; i++) {
            x[i] = rnd.nextFloat() * width;
            y[i] = -rnd.nextFloat() * getHeight() * 0.6f - 20 * d;
            vx[i] = (rnd.nextFloat() - 0.5f) * 160 * d;
            vy[i] = (180 + rnd.nextFloat() * 260) * d;
            rot[i] = rnd.nextFloat() * 360;
            vr[i] = (rnd.nextFloat() - 0.5f) * 720;
            w[i] = (6 + rnd.nextFloat() * 6) * d;
            h[i] = (10 + rnd.nextFloat() * 8) * d;
            col[i] = colors[rnd.nextInt(colors.length)];
        }
        start = last = System.nanoTime();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (getWidth() == 0) return;
        if (x == null) init();
        long now = System.nanoTime();
        float dt = Math.min((now - last) / 1e9f, 0.05f);
        last = now;
        long age = now - start;
        float fade = age > DURATION_NS - 1_000_000_000L
                ? Math.max(0f, (DURATION_NS - age) / 1e9f) : 1f;
        for (int i = 0; i < COUNT; i++) {
            vx[i] *= 0.99f;
            x[i] += vx[i] * dt + (float) Math.sin((age / 1e9f) * 3 + i) * 0.6f;
            y[i] += vy[i] * dt;
            rot[i] += vr[i] * dt;
            paint.setColor(col[i]);
            paint.setAlpha((int) (255 * fade));
            canvas.save();
            canvas.rotate(rot[i], x[i], y[i]);
            canvas.drawRect(x[i] - w[i] / 2, y[i] - h[i] / 2, x[i] + w[i] / 2, y[i] + h[i] / 2, paint);
            canvas.restore();
        }
        if (age < DURATION_NS) postInvalidateOnAnimation();
        else setVisibility(GONE);
    }
}
