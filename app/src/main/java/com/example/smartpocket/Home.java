    package com.example.smartpocket;

    import android.content.Intent;
    import android.content.SharedPreferences;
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

    public class Home extends AppCompatActivity {
        MaterialCardView wantsBtn, feedsBtn;
        TextView needsHomeRemainingMoney, mainNeedsDetailText;
        LinearLayout dynamicCategoryContainer;
        LinearProgressIndicator mainNeedsProgress;

        String FETCH_URL = "http://10.0.2.2/smartpocket/getNeeds.php";

        @Override
        protected void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            setContentView(R.layout.activity_home);

            // Standard initialization with null safety
            wantsBtn = findViewById(R.id.wantsBtn);
            feedsBtn = findViewById(R.id.feedsBtn);
            needsHomeRemainingMoney = findViewById(R.id.needsHomeRemainingMoney);
            dynamicCategoryContainer = findViewById(R.id.dynamicCategoryContainer);
            mainNeedsProgress = findViewById(R.id.mainNeedsProgress);
            mainNeedsDetailText = findViewById(R.id.mainNeedsDetailText);

            if (wantsBtn != null) wantsBtn.setOnClickListener(v -> startActivity(new Intent(Home.this, WantsHome.class)));
            if (feedsBtn != null) feedsBtn.setOnClickListener(v -> startActivity(new Intent(Home.this, Feed.class)));
        }

        @Override
        protected void onResume() {
            super.onResume();
            fetchDashboardData();
        }

        private double parseCurrency(String val) {
            if (val == null || val.isEmpty()) return 0.0;
            try {
                // Stronger regex: removes everything except digits and decimal point
                String clean = val.replaceAll("[^0-9.]", "");
                return clean.isEmpty() ? 0.0 : Double.parseDouble(clean);
            } catch (Exception e) {
                return 0.0;
            }
        }

        private void fetchDashboardData() {
            SharedPreferences prefs = getSharedPreferences("SmartPocketPrefs", MODE_PRIVATE);
            String rawBudget = prefs.getString("needsAmnt", "0");
            final double totalBudget = parseCurrency(rawBudget);
            final String userID = prefs.getString("userID", "0");

            if (dynamicCategoryContainer != null) {
                dynamicCategoryContainer.removeAllViews();
            }

            // Immediately update UI so it's not 0 while loading
            updateMainSummary(0, totalBudget);

            StringRequest request = new StringRequest(Request.Method.POST, FETCH_URL,
                    response -> {
                        try {
                            if (response == null || response.equals("null")) return;
                            JSONArray array = new JSONArray(response);
                            double totalSpent = 0;

                            for (int i = 0; i < array.length(); i++) {
                                JSONObject obj = array.getJSONObject(i);
                                String name = obj.optString("transaction_name", "Unknown");
                                double amount = obj.optDouble("amount", 0.0);
                                totalSpent += amount;
                                addCategoryCard(name, amount, totalBudget);
                            }
                            updateMainSummary(totalSpent, totalBudget);
                        } catch (Exception e) {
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
            if (needsHomeRemainingMoney != null) needsHomeRemainingMoney.setText(String.format("₱%,.2f", remaining));
            if (mainNeedsDetailText != null) mainNeedsDetailText.setText(String.format("₱%,.2f spent / ₱%,.2f remaining", spent, remaining));
            if (mainNeedsProgress != null && budget > 0) {
                int progress = (int) ((spent * 100.0f) / budget);
                mainNeedsProgress.setProgress(Math.min(progress, 100));
            }
        }

        private void addCategoryCard(String name, double spent, double budget) {
            if (dynamicCategoryContainer == null) return;
            View card = LayoutInflater.from(this).inflate(R.layout.item_home_category, dynamicCategoryContainer, false);

            TextView title = card.findViewById(R.id.catTitle);
            LinearProgressIndicator progress = card.findViewById(R.id.catProgress);
            TextView spentTxt = card.findViewById(R.id.spentPercentText);

            if (title != null) title.setText(name);
            int percent = (budget > 0) ? (int)((spent * 100.0f) / budget) : 0;
            if (progress != null) progress.setProgress(Math.min(percent, 100));
            if (spentTxt != null) spentTxt.setText(percent + "%");

            dynamicCategoryContainer.addView(card);
        }
    }