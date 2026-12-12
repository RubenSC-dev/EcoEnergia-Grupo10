package com.example.ecoenergia.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.ecoenergia.R;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public class BarChartView extends View {

    private static final int LINHAS_EIXO = 4;
    private float[] values = new float[0];
    private String[] labels = new String[0];
    private double maxValue;
    private String[] rotulos = new String[0];

    private Paint barPaint;
    private Paint barHighlightPaint;
    private Paint textPaint;
    private Paint eixoPaint;
    private Paint gridPaint;

    private int barColor;
    private int highlightColor;
    private int textColor;
    private int gridColor;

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
        barColor = ContextCompat.getColor(context, R.color.chart_bar_default);
        highlightColor = ContextCompat.getColor(context, R.color.chart_bar_highlight);
        textColor = ContextCompat.getColor(context, R.color.text_medium);
        gridColor = ContextCompat.getColor(context, R.color.divider);

        barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        barPaint.setColor(barColor);
        barPaint.setStyle(Paint.Style.FILL);

        barHighlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        barHighlightPaint.setColor(highlightColor);
        barHighlightPaint.setStyle(Paint.Style.FILL);

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(textColor);
        textPaint.setTextSize(spToPx(12));
        textPaint.setTextAlign(Paint.Align.CENTER);
        eixoPaint = new Paint(textPaint);
        eixoPaint.setTextAlign(Paint.Align.RIGHT);

        gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        gridPaint.setColor(gridColor);
        gridPaint.setStrokeWidth(dpToPx(1));
    }

    public void setData(float[] values, String[] labels, float maxValue) {
        if (values != null && labels != null && values.length == labels.length) {
            this.values = values.clone();
            this.labels = labels.clone();
            // Ajusta a escala para que consumos superiores ao limite inicial não sejam cortados.
            double maior = Float.isFinite(maxValue) ? Math.max(0, maxValue) : 0;
            for (float value : values) if (Float.isFinite(value)) maior = Math.max(maior, value);
            // Escala ajustada também para consumos pequenos (ex.: uma lâmpada LED).
            if (maior <= 0) maior = 1;
            double passo = Math.pow(10, Math.floor(Math.log10(maior)));
            this.maxValue = Math.ceil(maior / passo) * passo;
            rotulos = rotulosEixo(this.maxValue);
            invalidate();
        }
    }

    static String[] rotulosEixo(double maximo) {
        double intervalo = maximo / (LINHAS_EIXO - 1);
        DecimalFormatSymbols simbolos = DecimalFormatSymbols.getInstance(Locale.forLanguageTag("pt-PT"));
        DecimalFormat formato = new DecimalFormat("0.##", simbolos);
        if (intervalo < 0.0001 || maximo >= 10000000) {
            formato.applyPattern("0.##E0");
        } else {
            int casas = Math.max(2, 1 + (int) Math.ceil(-Math.log10(intervalo)));
            formato.setMaximumFractionDigits(casas);
        }
        String[] rotulos = new String[LINHAS_EIXO];
        for (int i = 0; i < LINHAS_EIXO - 1; i++) {
            rotulos[i] = formato.format(intervalo * (LINHAS_EIXO - 1 - i));
        }
        rotulos[LINHAS_EIXO - 1] = "0";
        return rotulos;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        int height = getHeight();

        float paddingLeft = dpToPx(40);
        for (String rotulo : rotulos) {
            paddingLeft = Math.max(paddingLeft, eixoPaint.measureText(rotulo) + dpToPx(12));
        }
        float paddingBottom = dpToPx(30);
        float paddingTop = dpToPx(20);
        float paddingRight = dpToPx(20);

        float chartWidth = width - paddingLeft - paddingRight;
        float chartHeight = height - paddingTop - paddingBottom;

        if (chartWidth <= 0 || chartHeight <= 0 || values == null || values.length == 0) return;

        textPaint.setTextSize(spToPx(12));
        // Desenha quatro linhas de referência no eixo vertical.
        for (int i = 0; i < LINHAS_EIXO; i++) {
            float y = paddingTop + (chartHeight / (LINHAS_EIXO - 1)) * i;
            canvas.drawLine(paddingLeft, y, width - paddingRight, y, gridPaint);
            canvas.drawText(rotulos[i], paddingLeft - dpToPx(8), y + dpToPx(4), eixoPaint);
        }

        // Desenhar Barras
        int numBars = values.length;
        if (numBars > 8) textPaint.setTextSize(spToPx(9));
        float totalSpace = chartWidth;
        float barWidth = Math.min(dpToPx(32), chartWidth / (numBars * 2f));
        float spacing = (totalSpace - (numBars * barWidth)) / (numBars + 1);

        for (int i = 0; i < numBars; i++) {
            float left = paddingLeft + spacing + i * (barWidth + spacing);
            float right = left + barWidth;

            float valRatio = Float.isFinite(values[i]) ? (float) Math.max(0, Math.min(1, values[i] / maxValue)) : 0;

            float barTop = paddingTop + chartHeight * (1.0f - valRatio);
            float barBottom = paddingTop + chartHeight;

            RectF rect = new RectF(left, barTop, right, barBottom);

            // Destaca a barra do mês atual.
            Paint paintToUse = (i == numBars - 1) ? barHighlightPaint : barPaint;
            float cornerRadius = dpToPx(6);
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, paintToUse);

            // Rótulo do mês (Eixo X)
            if (labels != null && i < labels.length) {
                canvas.drawText(labels[i], left + barWidth / 2f, height - dpToPx(8), textPaint);
            }
        }
    }

    private float dpToPx(float dp) {
        return dp * getResources().getDisplayMetrics().density;
    }

    private float spToPx(float sp) {
        return sp * getResources().getDisplayMetrics().scaledDensity;
    }
}
