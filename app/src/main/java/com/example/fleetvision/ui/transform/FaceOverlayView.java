package com.example.fleetvision.ui.transform;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import com.google.mlkit.vision.face.Face;

import java.util.ArrayList;
import java.util.List;

public class FaceOverlayView extends View {
    private final Paint paint = new Paint();
    private List<Face> faces = new ArrayList<>();
    private int imageWidth, imageHeight;

    public FaceOverlayView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        paint.setColor(Color.GREEN);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(5f);
    }

    public void setFaces(List<Face> faces, int imageWidth, int imageHeight) {
        this.faces = faces;
        this.imageWidth = imageWidth;
        this.imageHeight = imageHeight;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (imageWidth == 0 || imageHeight == 0) return;

        float scaleX = (float) getWidth() / imageHeight; // Swapped because of rotation
        float scaleY = (float) getHeight() / imageWidth;

        for (Face face : faces) {
            Rect bounds = face.getBoundingBox();
            // Map coordinate from image to view
            float left = bounds.left * scaleX;
            float top = bounds.top * scaleY;
            float right = bounds.right * scaleX;
            float bottom = bounds.bottom * scaleY;

            canvas.drawRect(left, top, right, bottom, paint);
        }
    }
}