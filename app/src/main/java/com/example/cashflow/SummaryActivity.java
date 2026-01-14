package com.example.cashflow;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.widget.NestedScrollView;
import com.example.cashflow.model.Transaction;
import com.github.mikephil.charting.animation.Easing;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.PercentFormatter;
import com.google.android.material.button.MaterialButton;

import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import io.realm.Realm;

public class SummaryActivity extends AppCompatActivity {

    private Realm realm;
    private NestedScrollView nestedScrollView;
    private ActivityResultLauncher<Intent> createDocumentLauncher;
    private PdfDocument generatedPdfDocument;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_summary);

        realm = Realm.getDefaultInstance();
        nestedScrollView = findViewById(R.id.nested_scroll_view);

        ImageButton backButton = findViewById(R.id.back_button);
        backButton.setOnClickListener(v -> finish());

        MaterialButton downloadButton = findViewById(R.id.download_button);
        downloadButton.setOnClickListener(v -> savePdf());

        createDocumentLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        Uri uri = result.getData().getData();
                        if (uri != null && generatedPdfDocument != null) {
                            try (OutputStream outputStream = getContentResolver().openOutputStream(uri)) {
                                generatedPdfDocument.writeTo(outputStream);
                                Toast.makeText(this, "PDF saved successfully", Toast.LENGTH_LONG).show();
                            } catch (IOException e) {
                                Toast.makeText(this, "Error saving PDF: " + e.getMessage(), Toast.LENGTH_LONG).show();
                            } finally {
                                generatedPdfDocument.close();
                                generatedPdfDocument = null;
                            }
                        }
                    } else {
                        if (generatedPdfDocument != null) {
                            generatedPdfDocument.close();
                            generatedPdfDocument = null;
                        }
                    }
                });

        setupSummary();
    }

    private void setupSummary() {
        PieChart pieChart = findViewById(R.id.pie_chart);
        BarChart barChart = findViewById(R.id.bar_chart);
        TextView totalIncomeText = findViewById(R.id.total_income_text);
        TextView totalExpenseText = findViewById(R.id.total_expense_text);
        TextView netBalanceText = findViewById(R.id.net_balance_text);
        TextView totalTransactionsText = findViewById(R.id.total_transactions_text);
        TextView highestIncomeText = findViewById(R.id.highest_income_text);
        TextView highestExpenseText = findViewById(R.id.highest_expense_text);

        double totalIncome = realm.where(Transaction.class).equalTo("isIncome", true).sum("amount").doubleValue();
        double totalExpense = realm.where(Transaction.class).equalTo("isIncome", false).sum("amount").doubleValue();
        double netBalance = totalIncome - totalExpense;

        long totalTransactions = realm.where(Transaction.class).count();
        Number maxIncome = realm.where(Transaction.class).equalTo("isIncome", true).max("amount");
        Number maxExpense = realm.where(Transaction.class).equalTo("isIncome", false).max("amount");

        totalIncomeText.setText(String.format(Locale.getDefault(), "BDT %d", (int) totalIncome));
        totalExpenseText.setText(String.format(Locale.getDefault(), "BDT %d", (int) totalExpense));
        netBalanceText.setText(String.format(Locale.getDefault(), "BDT %d", (int) netBalance));
        totalTransactionsText.setText(String.valueOf(totalTransactions));
        highestIncomeText.setText(String.format(Locale.getDefault(), "BDT %d", maxIncome != null ? maxIncome.intValue() : 0));
        highestExpenseText.setText(String.format(Locale.getDefault(), "BDT %d", maxExpense != null ? maxExpense.intValue() : 0));

        // Pie Chart
        List<PieEntry> pieEntries = new ArrayList<>();
        pieEntries.add(new PieEntry((float) totalIncome, "Income"));
        pieEntries.add(new PieEntry((float) totalExpense, "Expense"));

        PieDataSet pieDataSet = new PieDataSet(pieEntries, "");
        pieDataSet.setColors(new int[]{Color.parseColor("#4CAF50"), Color.parseColor("#F44336")});
        pieDataSet.setValueTextColor(Color.WHITE);
        pieDataSet.setValueTextSize(14f);
        pieDataSet.setValueFormatter(new PercentFormatter(pieChart));

        PieData pieData = new PieData(pieDataSet);
        pieChart.setData(pieData);
        pieChart.setUsePercentValues(true);
        pieChart.getDescription().setEnabled(false);
        pieChart.setDrawHoleEnabled(true);
        pieChart.setHoleColor(Color.TRANSPARENT);
        pieChart.setHoleRadius(58f);
        pieChart.setTransparentCircleRadius(61f);
        pieChart.setCenterText("Summary");
        pieChart.setCenterTextColor(Color.BLACK);
        pieChart.setCenterTextSize(22f);
        pieChart.getLegend().setEnabled(false);
        pieChart.animateY(1400, Easing.EaseInOutQuad);

        // Bar Chart
        List<BarEntry> barEntries = new ArrayList<>();
        barEntries.add(new BarEntry(0, (float) totalIncome));
        barEntries.add(new BarEntry(1, (float) totalExpense));

        BarDataSet barDataSet = new BarDataSet(barEntries, "Amount");
        barDataSet.setColors(new int[]{Color.parseColor("#4CAF50"), Color.parseColor("#F44336")});
        barDataSet.setValueTextColor(Color.BLACK);
        barDataSet.setValueTextSize(14f);

        BarData barData = new BarData(barDataSet);
        barChart.setData(barData);
        barChart.getDescription().setEnabled(false);
        barChart.getLegend().setEnabled(false);
        barChart.setDrawValueAboveBar(true);
        barChart.setFitBars(true);

        XAxis xAxis = barChart.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(new String[]{"Income", "Expense"}));
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setDrawGridLines(false);

        barChart.getAxisLeft().setAxisMinimum(0f);
        barChart.getAxisRight().setEnabled(false);
        barChart.animateY(1400, Easing.EaseInOutQuad);
    }

    private void savePdf() {
        generatedPdfDocument = generatePdfDocument();
        if (generatedPdfDocument != null) {
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/pdf");
            intent.putExtra(Intent.EXTRA_TITLE, "CashFlow_Summary.pdf");
            createDocumentLauncher.launch(intent);
        }
    }

    private PdfDocument generatePdfDocument() {
        View view = nestedScrollView.getChildAt(0);
        if (view.getWidth() == 0 || view.getHeight() == 0) {
            Toast.makeText(this, "Error: View not ready to be captured", Toast.LENGTH_SHORT).show();
            return null;
        }

        Bitmap bitmap = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        view.draw(canvas);

        PdfDocument document = new PdfDocument();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(bitmap.getWidth(), bitmap.getHeight(), 1).create();
        PdfDocument.Page page = document.startPage(pageInfo);

        Canvas pdfCanvas = page.getCanvas();
        pdfCanvas.drawBitmap(bitmap, 0, 0, null);
        document.finishPage(page);
        return document;
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (realm != null) {
            realm.close();
        }
    }
}
