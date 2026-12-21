package com.marco.elolarp.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.marco.elolarp.R;
import com.marco.elolarp.data.PgnAnalyzer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Strava-style smooth area/line chart displaying remaining clock seconds per move
 * for White (orange) and Black (ink charcoal), with panic threshold and Biggest Tank marker.
 */
public class ClockLineChartView extends View {

    private final List<PgnAnalyzer.MoveClockPoint> whiteMoves = new ArrayList<>();
    private final List<PgnAnalyzer.MoveClockPoint> blackMoves = new ArrayList<>();
    private double maxSeconds = 180.0;
    private double panicThreshold = 10.0;
    private PgnAnalyzer.MoveClockPoint tankPoint;

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint panicLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint whiteLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint whiteFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint blackLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tankDotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tankRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path whitePath = new Path();
    private final Path whiteFillPath = new Path();
    private final Path blackPath = new Path();

    public ClockLineChartView(Context context) {
        super(context);
        init(context);
    }

    public ClockLineChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public ClockLineChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        float d = context.getResources().getDisplayMetrics().density;

        gridPaint.setColor(ContextCompat.getColor(context, R.color.divider_subtle));
        gridPaint.setStrokeWidth(1f * d);

        panicLinePaint.setColor(ContextCompat.getColor(context, R.color.data_loss));
        panicLinePaint.setStrokeWidth(1.2f * d);
        panicLinePaint.setStyle(Paint.Style.STROKE);
        panicLinePaint.setPathEffect(new DashPathEffect(new float[]{6f * d, 5f * d}, 0f));

        whiteLinePaint.setColor(ContextCompat.getColor(context, R.color.accent_primary));
        whiteLinePaint.setStrokeWidth(2.4f * d);
        whiteLinePaint.setStyle(Paint.Style.STROKE);
        whiteLinePaint.setStrokeJoin(Paint.Join.ROUND);
        whiteLinePaint.setStrokeCap(Paint.Cap.ROUND);

        blackLinePaint.setColor(ContextCompat.getColor(context, R.color.text_primary));
        blackLinePaint.setStrokeWidth(2.0f * d);
        blackLinePaint.setStyle(Paint.Style.STROKE);
        blackLinePaint.setStrokeJoin(Paint.Join.ROUND);
        blackLinePaint.setStrokeCap(Paint.Cap.ROUND);

        tankDotPaint.setColor(ContextCompat.getColor(context, R.color.accent_primary));
        tankDotPaint.setStyle(Paint.Style.FILL);

        tankRingPaint.setColor(ContextCompat.getColor(context, R.color.white));
        tankRingPaint.setStrokeWidth(2f * d);
        tankRingPaint.setStyle(Paint.Style.STROKE);

        axisTextPaint.setColor(ContextCompat.getColor(context, R.color.text_muted));
        axisTextPaint.setTextSize(10.5f * d);
    }

    public void setAnalysis(PgnAnalyzer.ClockAnalysis analysis) {
        whiteMoves.clear();
        blackMoves.clear();
        tankPoint = null;
        if (analysis != null) {
            maxSeconds = Math.max(30.0, analysis.baseSeconds);
            panicThreshold = analysis.panicThresholdSeconds;
            tankPoint = analysis.biggestTankOverall;
            for (PgnAnalyzer.MoveClockPoint pt : analysis.moves) {
                if (pt.remainingSec > maxSeconds) {
                    maxSeconds = pt.remainingSec;
                }
                if (pt.isWhite) whiteMoves.add(pt);
                else blackMoves.add(pt);
            }
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (whiteMoves.isEmpty() && blackMoves.isEmpty()) return;

        float d = getResources().getDisplayMetrics().density;
        float padLeft = 40f * d;
        float padRight = 14f * d;
        float padTop = 14f * d;
        float padBottom = 26f * d;

        float chartW = getWidth() - padLeft - padRight;
        float chartH = getHeight() - padTop - padBottom;
        if (chartW <= 0 || chartH <= 0) return;

        // Horizontal gridlines & Y-axis time labels
        axisTextPaint.setTextAlign(Paint.Align.RIGHT);
        for (int i = 0; i <= 2; i++) {
            float frac = i / 2f;
            float y = padTop + chartH * frac;
            canvas.drawLine(padLeft, y, getWidth() - padRight, y, gridPaint);
            double secVal = maxSeconds * (1.0 - frac);
            canvas.drawText(formatMinSec(secVal), padLeft - 6f * d, y + 4f * d, axisTextPaint);
        }

        // Panic threshold dashed line
        if (panicThreshold > 0 && panicThreshold < maxSeconds) {
            float panicY = padTop + chartH * (float) (1.0 - panicThreshold / maxSeconds);
            canvas.drawLine(padLeft, panicY, getWidth() - padRight, panicY, panicLinePaint);
        }

        int maxMoveNum = 1;
        for (PgnAnalyzer.MoveClockPoint pt : whiteMoves) {
            if (pt.moveNumber > maxMoveNum) maxMoveNum = pt.moveNumber;
        }
        for (PgnAnalyzer.MoveClockPoint pt : blackMoves) {
            if (pt.moveNumber > maxMoveNum) maxMoveNum = pt.moveNumber;
        }
        float xDenom = Math.max(1, maxMoveNum - 1);

        // White curve + soft orange fill
        if (!whiteMoves.isEmpty()) {
            whitePath.reset();
            whiteFillPath.reset();
            float firstX = padLeft;
            float lastX = padLeft;
            for (int i = 0; i < whiteMoves.size(); i++) {
                PgnAnalyzer.MoveClockPoint pt = whiteMoves.get(i);
                float x = padLeft + chartW * ((pt.moveNumber - 1) / xDenom);
                float y = padTop + chartH * (float) (1.0 - Math.min(1.0, pt.remainingSec / maxSeconds));
                if (i == 0) {
                    whitePath.moveTo(x, y);
                    whiteFillPath.moveTo(x, padTop + chartH);
                    whiteFillPath.lineTo(x, y);
                    firstX = x;
                } else {
                    whitePath.lineTo(x, y);
                    whiteFillPath.lineTo(x, y);
                }
                lastX = x;
            }
            whiteFillPath.lineTo(lastX, padTop + chartH);
            whiteFillPath.close();

            whiteFillPaint.setShader(new LinearGradient(
                    0, padTop, 0, padTop + chartH,
                    0x38FC4C02, 0x05FC4C02, Shader.TileMode.CLAMP));
            canvas.drawPath(whiteFillPath, whiteFillPaint);
            canvas.drawPath(whitePath, whiteLinePaint);
        }

        // Black curve (ink charcoal)
        if (!blackMoves.isEmpty()) {
            blackPath.reset();
            for (int i = 0; i < blackMoves.size(); i++) {
                PgnAnalyzer.MoveClockPoint pt = blackMoves.get(i);
                float x = padLeft + chartW * ((pt.moveNumber - 1) / xDenom);
                float y = padTop + chartH * (float) (1.0 - Math.min(1.0, pt.remainingSec / maxSeconds));
                if (i == 0) blackPath.moveTo(x, y);
                else blackPath.lineTo(x, y);
            }
            canvas.drawPath(blackPath, blackLinePaint);
        }

        // Highlight Biggest Tank marker
        if (tankPoint != null) {
            float tx = padLeft + chartW * ((tankPoint.moveNumber - 1) / xDenom);
            float ty = padTop + chartH * (float) (1.0 - Math.min(1.0, tankPoint.remainingSec / maxSeconds));
            canvas.drawCircle(tx, ty, 5.5f * d, tankDotPaint);
            canvas.drawCircle(tx, ty, 5.5f * d, tankRingPaint);
        }

        // X-axis move labels
        axisTextPaint.setTextAlign(Paint.Align.CENTER);
        float baseY = padTop + chartH + 17f * d;
        canvas.drawText("Move 1", padLeft + 14f * d, baseY, axisTextPaint);
        if (maxMoveNum > 2) {
            canvas.drawText("Move " + (maxMoveNum / 2), padLeft + chartW / 2f, baseY, axisTextPaint);
        }
        canvas.drawText("Move " + maxMoveNum, getWidth() - padRight - 14f * d, baseY, axisTextPaint);
    }

    private String formatMinSec(double totalSec) {
        int sec = (int) Math.round(totalSec);
        int m = sec / 60;
        int s = sec % 60;
        return String.format(Locale.US, "%d:%02d", m, s);
    }
}
