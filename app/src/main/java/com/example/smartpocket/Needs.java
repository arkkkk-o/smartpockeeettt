package com.example.smartpocket;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class Needs extends AppCompatActivity {
    TextView needsAmount, remainingMoney;
    Button addItem, finishBtn;
    double runningBalance = 0;
    GridLayout needsItemsGrid;
    String FETCH_URL = "http://10.0.2.2/smartpocket/getNeeds.php";
    String DELETE_URL = "http://10.0.2.2/smartpocket/deleteTransaction.php";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_needs);

        needsAmount = findViewById(R.id.needsAmount);
        remainingMoney = findViewById(R.id.remainingMoney);
        addItem = findViewById(R.id.addItem);
        needsItemsGrid = findViewById(R.id.needsItemsGrid);
        finishBtn = findViewById(R.id.finishBtn);

        if (addItem != null) {
            addItem.setOnClickListener(v -> {
                Intent intent = new Intent(Needs.this, AddItem.class);
                intent.putExtra("category", "Needs");
                startActivity(intent);
            });
        }

        if (finishBtn != null) {
            finishBtn.setOnClickListener(v -> startActivity(new Intent(Needs.this, Wants.class)));
        }
    }

    private double parseCurrency(String val) {
        if (val == null || val.isEmpty()) return 0.0;
        try {
            String clean = val.replaceAll("[^0-9.]", "");
            return clean.isEmpty() ? 0.0 : Double.parseDouble(clean);
        } catch (Exception e) {
            return 0.0;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (needsItemsGrid != null) needsItemsGrid.removeAllViews();

        SharedPreferences prefs = getSharedPreferences("SmartPocketPrefs", MODE_PRIVATE);
        double budget = parseCurrency(prefs.getString("needsAmnt", "0"));

        if (needsAmount != null) needsAmount.setText(String.format("₱%,.2f", budget));
        runningBalance = budget;
        if (remainingMoney != null) remainingMoney.setText(String.format("₱%,.2f", runningBalance));

        fetchData();
    }

    private void fetchData() {
        StringRequest request = new StringRequest(Request.Method.POST, FETCH_URL,
                response -> {
                    try {
                        if (response == null || response.equals("null")) return;
                        JSONArray array = new JSONArray(response);

                        SharedPreferences prefs = getSharedPreferences("SmartPocketPrefs", MODE_PRIVATE);
                        double budget = parseCurrency(prefs.getString("needsAmnt", "0"));
                        runningBalance = budget;

                        for (int i = 0; i < array.length(); i++) {
                            JSONObject obj = array.getJSONObject(i);
                            String name = obj.optString("transaction_name", "");
                            double amount = obj.optDouble("amount", 0.0);
                            runningBalance -= amount;
                            addItemToDisplay(name, amount);
                        }

                        if (remainingMoney != null) {
                            remainingMoney.setText(String.format("₱%,.2f", runningBalance));
                        }
                        // Save as string to avoid type conflicts
                        prefs.edit().putString("needsRemaining", String.valueOf(runningBalance)).apply();

                    } catch (Exception e) { e.printStackTrace(); }
                },
                error -> Toast.makeText(this, "Fetch Error", Toast.LENGTH_SHORT).show()) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                SharedPreferences prefs = getSharedPreferences("SmartPocketPrefs", MODE_PRIVATE);
                params.put("userID", prefs.getString("userID", "0"));
                return params;
            }
        };
        Volley.newRequestQueue(this).add(request);
    }

    private void addItemToDisplay(String name, double amount) {
        if (needsItemsGrid == null) return;
        CardView card = new CardView(this);
        GridLayout.LayoutParams params = new GridLayout.LayoutParams();
        params.width = GridLayout.LayoutParams.MATCH_PARENT;
        params.setMargins(0, 10, 0, 10);
        card.setLayoutParams(params);
        card.setRadius(25);

        RelativeLayout inner = new RelativeLayout(this);
        inner.setBackgroundResource(R.drawable.bg_selected);
        inner.setPadding(40, 30, 40, 30);

        TextView text = new TextView(this);
        text.setText(name + ": ₱" + String.format("%.2f", amount));
        text.setTextColor(Color.WHITE);
        text.setTextSize(18);
        text.setTypeface(null, Typeface.BOLD);

        inner.addView(text);
        card.addView(inner);
        needsItemsGrid.addView(card);
    }
}