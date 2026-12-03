package cn.paperfly.workbench;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.TextureView;
import android.view.View;

/** One in-memory frame, captured before hiding a task can clear its real display buffer. */
final class RailFramePreview extends View {
    private static final int MAX_BUFFER_EDGE = 512;

    private final Bitmap image;
    private final Rect source;
    private final int contentWidth, contentHeight;
    private final RectF destination = new RectF();
    private final Paint imagePaint = new Paint(Paint.FILTER_BITMAP_FLAG);

    static RailFramePreview capture(TextureView texture, int canvasWidth, int canvasHeight) {
        int width = texture.getWidth(), height = texture.getHeight();
        if (!texture.isAvailable() || width <= 0 || height <= 0) return null;

        float scale = Math.min(1f, (float) MAX_BUFFER_EDGE / Math.max(width, height));
        Bitmap image;
        try {
            image = texture.getBitmap(Math.max(1, Math.round(width * scale)),
                    Math.max(1, Math.round(height * scale)));
        } catch (IllegalStateException unavailable) {
            return null;
        }
        if (image == null) return null;

        // Stable canvases use the upper-left part of a square TextureView.
        int contentWidth = Math.min(width, canvasWidth);
        int contentHeight = Math.min(height, canvasHeight);
        int right = Math.max(1, Math.round((float) image.getWidth() * contentWidth / width));
        int bottom = Math.max(1, Math.round((float) image.getHeight() * contentHeight / height));
        if (Color.alpha(image.getPixel(right / 2, bottom / 2)) == 0) {
            // TextureView can return the unchanged transparent bitmap on a failed readback.
            image.recycle();
            return null;
        }
        return new RailFramePreview(texture, image, new Rect(0, 0, right, bottom),
                contentWidth, contentHeight);
    }

    private RailFramePreview(TextureView texture, Bitmap image, Rect source,
            int contentWidth, int contentHeight) {
        super(texture.getContext());
        this.image = image;
        this.source = source;
        this.contentWidth = contentWidth;
        this.contentHeight = contentHeight;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override protected void onDraw(Canvas canvas) {
        float scale = Math.min((float) getWidth() / contentWidth, (float) getHeight() / contentHeight);
        float left = (getWidth() - contentWidth * scale) / 2f;
        float top = (getHeight() - contentHeight * scale) / 2f;
        destination.set(left, top, getWidth() - left, getHeight() - top);
        canvas.drawBitmap(image, source, destination, imagePaint);
    }
}
