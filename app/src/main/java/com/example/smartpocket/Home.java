package com.example.smartpocket;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.HashMap;
import java.util.Map;

public class Home extends AppCompatActivity {
    MaterialCardView wantsBtn, feedsBtn;
    TextView needsHomeRemainingMoney, mainNeedsDetailText;
    LinearLayout dynamicCategoryContainer;
    LinearProgressIndicator mainNeedsProgress;
    MaterialCardView statusBadge;

    String FETCH_URL = "http://10.0.2.2/smartpocket/getNeeds.php";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        try {
            wantsBtn = findViewById(R.id.wantsBtn);
            feedsBtn = findViewById(R.id.feedsBtn);
            needsHomeRemainingMoney = findViewById(R.id.needsHomeRemainingMoney);
            dynamicCategoryContainer = findViewById(R.id.dynamicCategoryContainer);
            mainNeedsProgress = findViewById(R.id.mainNeedsProgress);
            mainNeedsDetailText = findViewById(R.id.mainNeedsDetailText);
            statusBadge = findViewById(R.id.statusBadge);

            if (wantsBtn != null) {
                wantsBtn.setOnClickListener(v -> startActivity(new Intent(Home.this, WantsHome.class)));
            }
            if (feedsBtn != null) {
                feedsBtn.setOnClickListener(v -> startActivity(new Intent(Home.this, Feed.class)));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        fetchDashboardData();
    }

    private void fetchDashboardData() {
        SharedPreferences prefs = getSharedPreferences("SmartPocketPrefs", MODE_PRIVATE);

        // 1. Get the starting budget from SharedPreferences
        String budgetStr = prefs.getString("needsAmnt", "0");
        final String userID = prefs.getString("userID", "0");

        double tempBudget = 0;
        try {
            // Removes symbols and commas (e.g., ₱1,000 becomes 1000)
            String clean = budgetStr.replaceAll("[^\\d.]", "");
            if (!clean.isEmpty()) {
                tempBudget = Double.parseDouble(clean);
            }
        } catch (Exception e) {
            tempBudget = 0;
        }

        final double totalBudget = tempBudget;

        // 2. Clear UI before loading new data
        if (dynamicCategoryContainer != null) {
            dynamicCategoryContainer.removeAllViews();
        }

        // 3. IMPORTANT: Update the Cyan Header to show FULL BUDGET immediately
        // Since spent is 0, Remaining = Budget - 0
        updateMainSummary(0, totalBudget);

        // 4. Server Request (Checking for transactions, even if none exist yet)
        StringRequest request = new StringRequest(Request.Method.POST, FETCH_URL,
                response -> {
                    try {
                        JSONArray array = new JSONArray(response);
                        double totalSpent = 0;

                        for (int i = 0; i < array.length(); i++) {
                            JSONObject obj = array.getJSONObject(i);
                            String name = obj.getString("transaction_name");
                            double amount = obj.getDouble("amount");
                            totalSpent += amount;

                            // Adds card with spent amount vs total budget
                            addCategoryCard(name, amount, totalBudget);
                        }
                        // Update UI again if transactions were found
                        updateMainSummary(totalSpent, totalBudget);
                    } catch (Exception e) {
                        // If no transactions (empty array), keep showing full budget
                        updateMainSummary(0, totalBudget);
                    }
                },
                error -> updateMainSummary(0, totalBudget)) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("userID", userID);
                return params;
            }
        };
        Volley.newRequestQueue(this).add(request);
    }

    private void updateMainSummary(double spent, double budget) {
        double remaining = budget - spent;

        // Updates the Large Cyan Money text
        if (needsHomeRemainingMoney != null) {
            needsHomeRemainingMoney.setText(String.format("₱%,.2f", remaining));
        }

        // Updates the summary text below the bar
        if (mainNeedsDetailText != null) {
            mainNeedsDetailText.setText(String.format("₱%,.2f spent / ₱%,.2f remaining", spent, remaining));
        }

        // Updates the main progress bar (will be 0 if spent is 0)
        if (mainNeedsProgress != null && budget > 0) {
            int progressPercent = (int) ((spent * 100.0f) / budget);
            mainNeedsProgress.setProgress(Math.min(progressPercent, 100));
        }
    }

    private void addCategoryCard(String name, double spent, double budget) {
        if (dynamicCategoryContainer == null) return;

        View cardView = LayoutInflater.from(this).inflate(R.layout.item_home_category, dynamicCategoryContainer, false);
        TextView title = cardView.findViewById(R.id.catTitle);
        LinearProgressIndicator progress = cardView.findViewById(R.id.catProgress);
        TextView spentPercentText = cardView.findViewById(R.id.spentPercentText);
        TextView remainingPercentText = cardView.findViewById(R.id.remainingPercentText);
        TextView amountText = cardView.findViewById(R.id.catAmountText);

        if (title != null) title.setText(name);

        // If no transactions yet, Spent = 0%, Remaining = 100%
        int spentPercent = 0;
        int remainingPercent = 100;

        if (budget > 0) {
            spentPercent = (int) ((spent * 100.0f) / budget);
            spentPercent = Math.min(spentPercent, 100);
            remainingPercent = 100 - spentPercent;
        }

        if (progress != null) progress.setProgress(spentPercent);
        if (spentPercentText != null) spentPercentText.setText(spentPercent + "%");
        if (remainingPercentText != null) remainingPercentText.setText(remainingPercent + "%");
        if (amountText != null) amountText.setText(String.format("₱%,.2f spent", spent));

        dynamicCategoryContainer.addView(cardView);
    }
}