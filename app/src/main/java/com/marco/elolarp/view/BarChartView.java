package com.marco.elolarp.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.marco.elolarp.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Minimalist Strava-inspired vertical bar chart drawn cleanly on Android Canvas.
 */
public class BarChartView extends View {

    public static class BarItem {
        public final String label;
        public final float value;
        public final String valueLabel;
        public final boolean highlighted;

        public BarItem(String label, float value, String valueLabel, boolean highlighted) {
            this.label = label;
            this.value = value;
            this.valueLabel = valueLabel;
            this.highlighted = highlighted;
        }
    }

    private final List<BarItem> items = new ArrayList<>();
    private float fixedMax = -1f;

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barMutedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF barRect = new RectF();

    public BarChartView(Context context) {
        super(context);
        init(context);
    }

    public BarChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public BarChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        float density = context.getResources().getDisplayMetrics().density;

        gridPaint.setColor(ContextCompat.getColor(context, R.color.divider_subtle));
        gridPaint.setStrokeWidth(1f * density);

        barPaint.setColor(ContextCompat.getColor(context, R.color.accent_primary));
        barMutedPaint.setColor(0xFFFFB291); // Soft warm orange for secondary bars

        labelPaint.setColor(ContextCompat.getColor(context, R.color.text_secondary));
        labelPaint.setTextSize(11.5f * density);
        labelPaint.setTextAlign(Paint.Align.CENTER);

        valuePaint.setColor(ContextCompat.getColor(context, R.color.text_primary));
        valuePaint.setTextSize(12f * density);
        valuePaint.setFakeBoldText(true);
        valuePaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setData(List<BarItem> newItems, float fixedMaxValue) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        this.fixedMax = fixedMaxValue;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (items.isEmpty()) return;

        float density = getResources().getDisplayMetrics().density;
        float padTop = 26f * density;
        float padBottom = 26f * density;
        float padH = 12f * density;

        float chartW = getWidth() - padH * 2f;
        float chartH = getHeight() - padTop - padBottom;
        if (chartW <= 0 || chartH <= 0) return;

        // 3 clean horizontal gridlines
        for (int i = 0; i <= 2; i++) {
            float y = padTop + chartH * (i / 2f);
            canvas.drawLine(padH, y, getWidth() - padH, y, gridPaint);
        }

        float maxVal = fixedMax > 0f ? fixedMax : 0f;
        if (maxVal <= 0f) {
            for (BarItem item : items) {
                if (item.value > maxVal) maxVal = item.value;
            }
        }
        if (maxVal <= 0f) maxVal = 1f;

        float slotW = chartW / items.size();
        float barW = Math.min(slotW * 0.48f, 44f * density);
        float radius = 8f * density;

        for (int i = 0; i < items.size(); i++) {
            BarItem item = items.get(i);
            float cx = padH + slotW * i + slotW / 2f;
            float ratio = Math.max(0f, Math.min(1f, item.value / maxVal));
            float barH = Math.max(ratio * chartH, item.value > 0 ? 4f * density : 0f);
            float bottom = padTop + chartH;
            float top = bottom - barH;

            barRect.set(cx - barW / 2f, top, cx + barW / 2f, bottom);
            canvas.drawRoundRect(barRect, radius, radius, item.highlighted ? barPaint : barMutedPaint);

            // Value text above bar
            if (item.valueLabel != null && !item.valueLabel.isEmpty()) {
                canvas.drawText(item.valueLabel, cx, top - 7f * density, valuePaint);
            }

            // Category label below baseline
            canvas.drawText(item.label, cx, bottom + 17f * density, labelPaint);
        }
    }
}
