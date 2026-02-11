package com.example.smartpocket;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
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

public class WantsHome extends AppCompatActivity {
    MaterialCardView needsBtn, feedsBtn, statusBadge;
    TextView wantsHomeRemainingMoney, mainWantsDetailText, statusText;
    LinearLayout dynamicCategoryContainer;
    LinearProgressIndicator mainWantsProgress;
    String FETCH_URL = "http://10.0.2.2/smartpocket/tblBudget.php";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_wants_home);

        // Map UI (Ensure these IDs exist in your activity_wants_home.xml)
        needsBtn = findViewById(R.id.needsBtn);
        feedsBtn = findViewById(R.id.feedsBtn);
        wantsHomeRemainingMoney = findViewById(R.id.wantsHomeRemainingMoney);
        dynamicCategoryContainer = findViewById(R.id.dynamicCategoryContainer);
        mainWantsProgress = findViewById(R.id.mainWantsProgress);
        mainWantsDetailText = findViewById(R.id.mainWantsDetailText);
        statusBadge = findViewById(R.id.statusBadge);
        statusText = findViewById(R.id.statusText);

        needsBtn.setOnClickListener(v -> startActivity(new Intent(WantsHome.this, Home.class)));
        feedsBtn.setOnClickListener(v -> startActivity(new Intent(WantsHome.this, Feed.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        fetchDashboardData();
    }

    private void fetchDashboardData() {
        SharedPreferences prefs = getSharedPreferences("SmartPocketPrefs", MODE_PRIVATE);
        // Requirement 1: Pull from Wants Amount specifically
        String budgetStr = prefs.getString("wantsAmnt", "0").replaceAll("[^\\d.]", "");
        double totalBudget = budgetStr.isEmpty() ? 0 : Double.parseDouble(budgetStr);
        String userID = prefs.getString("userID", "0");

        dynamicCategoryContainer.removeAllViews();

        StringRequest request = new StringRequest(Request.Method.POST, FETCH_URL,
                response -> {
                    try {
                        JSONArray array = new JSONArray(response);
                        double totalSpent = 0;
                        for (int i = 0; i < array.length(); i++) {
                            JSONObject obj = array.getJSONObject(i);
                            totalSpent += obj.getDouble("amount");
                            addCategoryCard(obj.getString("transaction_name"), obj.getDouble("amount"));
                        }
                        updateUI(totalSpent, totalBudget);
                    } catch (Exception e) { updateUI(0, totalBudget); }
                }, error -> updateUI(0, totalBudget)) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("userID", userID);
                return params;
            }
        };
        Volley.newRequestQueue(this).add(request);
    }

    private void updateUI(double spent, double budget) {
        double remaining = budget - spent;
        wantsHomeRemainingMoney.setText(String.format("₱%,.2f", remaining));
        mainWantsDetailText.setText(String.format("₱%,.2f / ₱%,.2f Left", remaining, budget));

        int progress = (budget > 0) ? (int) ((spent * 100) / budget) : 0;
        mainWantsProgress.setProgress(Math.min(progress, 100));

        if (spent > budget) {
            statusBadge.setVisibility(View.VISIBLE);
            statusBadge.setCardBackgroundColor(Color.RED);
            statusText.setText("LIMIT EXCEEDED!");
        } else {
            statusBadge.setVisibility(View.GONE);
        }
    }

    private void addCategoryCard(String name, double spent) {
        View cardView = LayoutInflater.from(this).inflate(R.layout.item_home_category, dynamicCategoryContainer, false);
        ((TextView) cardView.findViewById(R.id.catTitle)).setText(name);
        ((TextView) cardView.findViewById(R.id.catAmountText)).setText(String.format("₱%,.2f", spent));
        dynamicCategoryContainer.addView(cardView);
    }
}