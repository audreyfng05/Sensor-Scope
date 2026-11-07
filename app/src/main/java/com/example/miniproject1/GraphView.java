package com.example.miniproject1;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Locale;

public class GraphView extends View {

    private static final int X_COLOR = Color.BLUE;
    private static final int Y_COLOR = Color.rgb(0, 150, 0);
    private static final int Z_COLOR = Color.RED;

    private final Paint textPaint = new Paint();
    private final Paint linePaint = new Paint();
    private final Path path = new Path();

    private String xLabel = "";
    private String yLabel = "";

    // x axis values and signals
    private float[] horizontal;
    private float[] xSignal;
    private float[] ySignal;
    private float[] zSignal;
    private float minH;
    private float maxH;

    // Y range
    private float left;
    private float right;
    private float top;
    private float bottom;
    private float minY;
    private float maxY;

    public void setLabels(String xLabel, String yLabel) {
        this.xLabel = xLabel;
        this.yLabel = yLabel;
        invalidate();
    }

    public void setData(float[] horizontal, float[] xSignal, float[] ySignal, float[] zSignal,
                        float minH, float maxH) {
        this.horizontal = horizontal;
        this.xSignal = xSignal;
        this.ySignal = ySignal;
        this.zSignal = zSignal;
        this.minH = minH;
        this.maxH = maxH;
        invalidate();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);

        float w = getWidth();
        float h = getHeight();

        left = w * 0.16f;
        right = w * 0.88f;
        top = h * 0.16f;
        bottom = h * 0.80f;

        float textSize = h * 0.06f;
        textPaint.setColor(Color.DKGRAY);
        textPaint.setTextSize(textSize);
        textPaint.setStrokeWidth(3);

        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(4);

        // draw axis
        canvas.drawLine(left, top, left, bottom, textPaint);
        canvas.drawLine(left, bottom, right, bottom, textPaint);

        // label axis
        canvas.drawText(yLabel, 0, top * 0.6f, textPaint);
        canvas.drawText(xLabel, (left + right) / 2 - textSize * 2, h * 0.97f, textPaint);

        drawLegend(canvas, w, textSize);

        if (horizontal == null) {
            canvas.drawText("Waiting for data...", left + textSize, (top + bottom) / 2, textPaint);
            return;
        }

        findYRange();

        // y axis min, middle, max
        canvas.drawText(format(maxY), 0, top + textSize, textPaint);
        canvas.drawText(format((minY + maxY) / 2), 0, (top + bottom) / 2, textPaint);
        canvas.drawText(format(minY), 0, bottom, textPaint);

        // x axis min, middle, max
        float numbersY = bottom + textSize * 1.3f;
        canvas.drawText(format(minH), left, numbersY, textPaint);
        canvas.drawText(format((minH + maxH) / 2), (left + right) / 2, numbersY, textPaint);
        canvas.drawText(format(maxH), right - textSize * 2, numbersY, textPaint);

        drawSignal(canvas, xSignal, X_COLOR);
        drawSignal(canvas, ySignal, Y_COLOR);
        drawSignal(canvas, zSignal, Z_COLOR);
    }

    // finds smallest and largest value across X, Y, Z
    private void findYRange() {
        minY = xSignal[0];
        maxY = xSignal[0];
        for (int i = 0; i < horizontal.length; i++) {
            minY = Math.min(minY, Math.min(xSignal[i], Math.min(ySignal[i], zSignal[i])));
            maxY = Math.max(maxY, Math.max(xSignal[i], Math.max(ySignal[i], zSignal[i])));
        }

        float padding = (maxY - minY) * 0.1f;
        if (padding < 0.01f) {
            padding = 0.1f;
        }
        minY = minY - padding;
        maxY = maxY + padding;
    }


    // one path per axis, converting value into point
    private void drawSignal(Canvas canvas, float[] signal, int color) {
        path.reset();
        for (int i = 0; i < horizontal.length; i++) {
            float px = toScreenX(horizontal[i]);
            float py = toScreenY(signal[i]);
            if (i == 0) {
                path.moveTo(px, py);
            } else {
                path.lineTo(px, py);
            }
        }
        linePaint.setColor(color);
        canvas.drawPath(path, linePaint);
    }

    private void drawLegend(Canvas canvas, float w, float textSize) {
        String[] names = {"X", "Y", "Z"};
        int[] colors = {X_COLOR, Y_COLOR, Z_COLOR};

        for (int i = 0; i < 3; i++) {
            float y = top + textSize * (i + 1) * 1.3f;
            linePaint.setColor(colors[i]);
            canvas.drawLine(right + w * 0.02f, y - textSize / 3, right + w * 0.06f, y - textSize / 3, linePaint);
            canvas.drawText(names[i], right + w * 0.07f, y, textPaint);
        }
    }

    // converts data to pixel
    private float toScreenX(float value) {
        return left + (value - minH) / (maxH - minH) * (right - left);
    }

    private float toScreenY(float value) {
        return bottom - (value - minY) / (maxY - minY) * (bottom - top);   // screen y grows downward
    }

    private String format(float value) {
        return String.format(Locale.US, "%.2f", value);
    }

    public GraphView(Context context) {
        super(context);
    }

    public GraphView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public GraphView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }
}