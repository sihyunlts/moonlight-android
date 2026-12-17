package com.limelight.ui;

import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import com.limelight.nvstream.NvConnection;

/** Presentation-only zoom: the decoder and its surface buffer size stay unchanged. */
public final class StreamZoom {
    private static final float MAX_ZOOM = 5f;

    private final StreamView stream;
    private final View viewport;
    private final int gestureSlop;
    private final boolean enabled;
    private float zoom = 1f;
    private float centerX = .5f, centerY = .5f;
    private float cursorX = Float.NaN, cursorY = Float.NaN;
    private boolean keyboardVisible;

    private enum Gesture { NONE, PENDING, SCROLL, PINCH, DRAIN }
    private Gesture gesture = Gesture.NONE;
    private float startSpan, startX, startY, startZoom, anchorX, anchorY;

    public StreamZoom(StreamView stream, boolean enabled) {
        this.enabled = enabled;
        this.stream = stream;
        this.viewport = (View) stream.getParent();
        this.gestureSlop = ViewConfiguration.get(stream.getContext()).getScaledTouchSlop();
        stream.setPivotX(0);
        stream.setPivotY(0);
        stream.addOnLayoutChangeListener((view, l, t, r, b, oldL, oldT, oldR, oldB) -> apply());
    }

    public void setKeyboardVisible(boolean visible) {
        if (keyboardVisible == visible) return;
        keyboardVisible = visible;
        gesture = Gesture.NONE;
        apply();
    }

    private boolean isZoomed() {
        return !keyboardVisible && zoom > 1f && stream.getWidth() > 0 && stream.getHeight() > 0;
    }

    private float viewportCenterX() {
        return (viewport.getPaddingLeft() + viewport.getWidth() - viewport.getPaddingRight()) * .5f;
    }

    private float viewportCenterY() {
        return (viewport.getPaddingTop() + viewport.getHeight() - viewport.getPaddingBottom()) * .5f;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float place(float center, float size, float start, float end) {
        float span = end - start;
        return size < span ? start + (span - size) * .5f
                : clamp((start + end) * .5f - center * size, end - size, start);
    }

    private void apply() {
        if (!isZoomed()) {
            stream.setScaleX(1f);
            stream.setScaleY(1f);
            stream.setTranslationX(0f);
            stream.setTranslationY(0f);
            return;
        }
        float width = stream.getWidth() * zoom;
        float height = stream.getHeight() * zoom;
        float left = place(centerX, width, viewport.getPaddingLeft(), viewport.getWidth() - viewport.getPaddingRight());
        float top = place(centerY, height, viewport.getPaddingTop(), viewport.getHeight() - viewport.getPaddingBottom());
        stream.setScaleX(zoom);
        stream.setScaleY(zoom);
        stream.setTranslationX(left - stream.getLeft());
        stream.setTranslationY(top - stream.getTop());
        // Use the actual clamped center as the origin of the next zoom or pan.
        centerX = (viewportCenterX() - left) / width;
        centerY = (viewportCenterY() - top) / height;
    }

    private float viewX(View view, float x) {
        return (x * view.getScaleX()) + view.getX();
    }

    private float viewY(View view, float y) {
        return (y * view.getScaleY()) + view.getY();
    }

    public float inputScale(View view, boolean trackpad) {
        if (isZoomed()) {
            if (view == stream) return trackpad ? zoom : 1f;
            if (!trackpad) return 1f / zoom;
        }
        return 1f;
    }

    public float inputX(View view, float x, boolean trackpad) {
        if (view == stream) return isZoomed() && trackpad ? viewX(view, x) : x;
        if (trackpad) return x;
        return (x - stream.getX()) * inputScale(view, false);
    }

    public float inputY(View view, float y, boolean trackpad) {
        if (view == stream) return isZoomed() && trackpad ? viewY(view, y) : y;
        if (trackpad) return y;
        return (y - stream.getY()) * inputScale(view, false);
    }

    /**
     * Returns true for move events that belong to a pinch or are still waiting to be
     * classified. An ordinary two-finger scroll and the three-finger keyboard shortcut
     * otherwise keep using the existing handlers.
     */
    public boolean handleTouch(View view, MotionEvent event, Runnable cancelTouches) {
        if (!enabled) return false;
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_CANCEL
                || event.getPointerCount() > 2 || keyboardVisible || view == null) {
            gesture = Gesture.NONE;
            return false;
        }
        if (gesture == Gesture.DRAIN || (gesture == Gesture.PINCH
                && (action == MotionEvent.ACTION_POINTER_UP || action == MotionEvent.ACTION_UP))) {
            gesture = action == MotionEvent.ACTION_UP ? Gesture.NONE : Gesture.DRAIN;
            return true;
        }
        if (event.getPointerCount() != 2 || stream.getWidth() == 0 || stream.getHeight() == 0) return false;

        float x0 = viewX(view, event.getX(0)), x1 = viewX(view, event.getX(1));
        float y0 = viewY(view, event.getY(0)), y1 = viewY(view, event.getY(1));
        float x = (x0 + x1) * .5f, y = (y0 + y1) * .5f;
        float span = (float) Math.hypot(x1 - x0, y1 - y0);
        if (action == MotionEvent.ACTION_POINTER_DOWN) {
            gesture = Gesture.PENDING;
            startSpan = Math.max(span, gestureSlop);
            startX = x;
            startY = y;
            startZoom = zoom;
            anchorX = (x - stream.getX()) / (stream.getWidth() * zoom);
            anchorY = (y - stream.getY()) / (stream.getHeight() * zoom);
            return false;
        }
        if (action != MotionEvent.ACTION_MOVE || gesture == Gesture.NONE || gesture == Gesture.SCROLL) return false;
        if (gesture == Gesture.PENDING) {
            float stretch = Math.abs(span - startSpan);
            float travel = (float) Math.hypot(x - startX, y - startY);
            if (stretch > gestureSlop && stretch > travel * 1.25f) {
                gesture = Gesture.PINCH;
                cancelTouches.run();
            } else if (travel > gestureSlop) {
                gesture = Gesture.SCROLL;
                return false;
            } else {
                return true;
            }
        }
        zoom = clamp(startZoom * span / startSpan, 1f, MAX_ZOOM);
        centerX = anchorX + (viewportCenterX() - x) / (stream.getWidth() * zoom);
        centerY = anchorY + (viewportCenterY() - y) / (stream.getHeight() * zoom);
        apply();
        return true;
    }

    public void onAbsolutePointer(float x, float y, int width, int height) {
        if (width <= 0 || height <= 0) return;
        cursorX = clamp(x / width, 0f, 1f);
        cursorY = clamp(y / height, 0f, 1f);
        if (!isZoomed()) return;

        float viewWidth = viewport.getWidth() - viewport.getPaddingLeft() - viewport.getPaddingRight();
        float viewHeight = viewport.getHeight() - viewport.getPaddingTop() - viewport.getPaddingBottom();
        float streamWidth = stream.getWidth() * zoom, streamHeight = stream.getHeight() * zoom;
        // Keep the cursor just inside the visible region, without panning while it is
        // comfortably on screen. At the desktop boundary apply() clamps the viewport.
        float safeX = viewWidth * .4f, safeY = viewHeight * .4f;
        float dx = (cursorX - centerX) * streamWidth;
        float dy = (cursorY - centerY) * streamHeight;
        if (Math.abs(dx) > safeX || Math.abs(dy) > safeY) {
            centerX += (dx - clamp(dx, -safeX, safeX)) / streamWidth;
            centerY += (dy - clamp(dy, -safeY, safeY)) / streamHeight;
            apply();
        }
    }

    /**
     * The streaming protocol doesn't report the host cursor position. During local
     * zoom, turn relative packets into absolute ones so the pointer we follow is the
     * one that the host receives, not an estimate that drifts with host acceleration.
     */
    public void sendRelativePointer(NvConnection conn, short dx, short dy, boolean absoluteMode) {
        if (dx == 0 && dy == 0) return;
        int width = stream.getWidth(), height = stream.getHeight();
        if (isZoomed()) {
            float x = Float.isNaN(cursorX) ? centerX : cursorX;
            float y = Float.isNaN(cursorY) ? centerY : cursorY;
            // Keep a raw normalized pointer; report the exact integer pixels sent.
            short targetX = (short)Math.round(clamp(x * width + dx, 0, width));
            short targetY = (short)Math.round(clamp(y * height + dy, 0, height));
            conn.sendMousePosition(targetX, targetY, (short)width, (short)height);
            onAbsolutePointer(targetX, targetY, width, height);
        } else {
            cursorX = cursorY = Float.NaN;
            if (absoluteMode) conn.sendMouseMoveAsMousePosition(dx, dy, (short)width, (short)height);
            else conn.sendMouseMove(dx, dy);
        }
    }
}
