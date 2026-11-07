package com.example.miniproject1;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class CircleView extends View {

    public enum MotionState {LOW, MEDIUM, HIGH}

    private final Paint paint = new Paint();
    private MotionState state = MotionState.LOW;
    private boolean running = false;

    private float circleX = -1;
    private int direction = 1;
    private long lastTime;

    @Override

    // custom view

    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);

        float w = getWidth();
        float h = getHeight();
        float radius = h / 4f;

        if (circleX < 0 || state == MotionState.LOW) {

            // center of circle
            circleX = w / 2f;
        }

        long now = SystemClock.elapsedRealtime();

        if (running && state != MotionState.LOW) {
            float seconds = (now - lastTime) / 1000f;
            float density = getResources().getDisplayMetrics().density;

            // converts to pixels
            float speed;
            if (state == MotionState.MEDIUM) {
                speed = 100 * density;
            } else {
                speed = 300 * density;
            }

            // distance = speed * time
            circleX += direction * speed * seconds;

            // bounces between left and right boundaries
            if (circleX > w - radius) {
                circleX = w - radius;
                direction = -1;
            } else if (circleX < radius) {
                circleX = radius;
                direction = 1;
            }
        }
        lastTime = now;

        paint.setColor(Color.BLUE);
        canvas.drawCircle(circleX, h / 2f, radius, paint);

        if (running) {
            postInvalidateOnAnimation();
        }
    }

    public void setState(MotionState newState) {
        state = newState;
    }

    public void start() {
        running = true;
        lastTime = SystemClock.elapsedRealtime();
        invalidate();
    }

    public void stop() {
        running = false;
        invalidate();
    }

    public CircleView(Context context) {
        super(context);
    }

    public CircleView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public CircleView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }
}