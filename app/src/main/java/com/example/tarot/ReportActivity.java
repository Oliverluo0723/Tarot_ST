package com.example.tarot;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tarot.data.HistoryHelper;
import com.example.tarot.model.TarotCard;
import com.example.tarot.model.TarotReading;
import com.example.tarot.viewmodel.ReportViewModel;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public class ReportActivity extends BaseActivity {

    public static final String EXTRA_READING = "EXTRA_READING";
    public static final String EXTRA_FROM_HISTORY = "EXTRA_FROM_HISTORY";

    private TextView tvReportQuestion;
    private TextView tvReportStats;
    private RecyclerView rvReportCards;
    private EditText etAiPrompt;

    private ReportViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report);

        setupEdgeToEdgePadding(findViewById(R.id.main));
        setupTopHeaderBar();

        viewModel = new ViewModelProvider(this).get(ReportViewModel.class);

        TarotReading intentReading = null;
        if (getIntent().hasExtra(EXTRA_READING)) {
            intentReading = getIntent().getParcelableExtra(EXTRA_READING);
            if (intentReading == null) {
                intentReading = (TarotReading) getIntent().getSerializableExtra(EXTRA_READING);
            }
        }

        viewModel.initialize(intentReading);

        boolean isFromHistory = getIntent().getBooleanExtra(EXTRA_FROM_HISTORY, false);

        tvReportQuestion = findViewById(R.id.tv_report_question);
        tvReportStats = findViewById(R.id.tv_report_stats);
        rvReportCards = findViewById(R.id.rv_report_cards);
        etAiPrompt = findViewById(R.id.et_ai_prompt);

        MaterialButton btnCopyPrompt = findViewById(R.id.btn_copy_prompt);
        MaterialButton btnShare = findViewById(R.id.btn_share);
        MaterialButton btnNewReading = findViewById(R.id.btn_new_reading);

        TarotReading reading = viewModel.getReading();

        if (reading != null) {
            // 如果不是從歷史紀錄打開，則自動存入資料庫
            if (!isFromHistory) {
                HistoryHelper historyHelper = new HistoryHelper(this);
                historyHelper.saveReading(reading);
            }

            tvReportQuestion.setText("占卜問題：" + reading.getQuestion());

            // Compute statistics via ViewModel Summary
            ReportViewModel.Summary summary = viewModel.getSummary();

            String stats = "牌陣：" + reading.getSpreadName() +
                    " | 統計：正位 " + summary.getUprightCount() + " 張 / 逆位 " + summary.getReversedCount() + " 張" +
                    " | 大牌 " + summary.getMajorCount() + " 張 / 小牌 " + summary.getMinorCount() + " 張";
            tvReportStats.setText(stats);

            // RecyclerView Setup
            DrawnCardAdapter adapter = new DrawnCardAdapter(reading.getPositionMeanings(), reading.getDrawnCards());
            rvReportCards.setLayoutManager(new LinearLayoutManager(this));
            rvReportCards.setAdapter(adapter);

            // Generate AI Prompt text via ViewModel
            String promptText = viewModel.generatePrompt();
            etAiPrompt.setText(promptText);
        }

        // Button Listeners
        btnCopyPrompt.setOnClickListener(v -> copyPromptToClipboard());

        btnShare.setOnClickListener(v -> shareReportText());

        btnNewReading.setOnClickListener(v -> {
            Intent intent = new Intent(ReportActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void copyPromptToClipboard() {
        String prompt = etAiPrompt.getText().toString();
        if (prompt.isEmpty()) {
            Toast.makeText(this, "無 Prompt 內容可複製", Toast.LENGTH_SHORT).show();
            return;
        }

        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clip = ClipData.newPlainText("Tarot AI Prompt", prompt);
        if (clipboard != null) {
            clipboard.setPrimaryClip(clip);
            Toast.makeText(this, "已成功複製 AI 解牌 Prompt！可直接貼給 ChatGPT / Claude 解牌", Toast.LENGTH_LONG).show();
        }
    }

    private void shareReportText() {
        String prompt = etAiPrompt.getText().toString();
        if (prompt.isEmpty()) {
            Toast.makeText(this, "無報告內容可分享", Toast.LENGTH_SHORT).show();
            return;
        }

        TarotReading reading = viewModel.getReading();
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "塔羅高塔玩家報告 - " + (reading != null ? reading.getQuestion() : "占卜結果"));
        shareIntent.putExtra(Intent.EXTRA_TEXT, prompt);
        startActivity(Intent.createChooser(shareIntent, "分享塔羅玩家報告"));
    }
}
