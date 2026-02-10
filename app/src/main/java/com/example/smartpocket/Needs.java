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
    // Added Delete URL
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

        addItem.setOnClickListener(v -> {
            Intent intent = new Intent(Needs.this, AddItem.class);
            intent.putExtra("category", "Needs");
            startActivity(intent);
        });

        finishBtn.setOnClickListener(v -> startActivity(new Intent(Needs.this, Wants.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        needsItemsGrid.removeAllViews();
        SharedPreferences prefs = getSharedPreferences("SmartPocketPrefs", MODE_PRIVATE);
        double budget = Double.parseDouble(prefs.getString("needsAmnt", "0"));
        needsAmount.setText(String.format("₱%,.2f", budget));
        runningBalance = budget;
        fetchData();
    }

    private void fetchData() {
        StringRequest request = new StringRequest(Request.Method.POST, FETCH_URL,
                response -> {
                    try {
                        JSONArray array = new JSONArray(response);
                        // Reset balance to the full budget before subtracting
                        SharedPreferences prefs = getSharedPreferences("SmartPocketPrefs", MODE_PRIVATE);
                        double budget = Double.parseDouble(prefs.getString("needsAmnt", "0"));
                        runningBalance = budget;

                        for (int i = 0; i < array.length(); i++) {
                            JSONObject obj = array.getJSONObject(i);
                            String name = obj.getString("transaction_name");
                            double amount = obj.getDouble("amount");
                            runningBalance -= amount;
                            addItemToDisplay(name, amount);
                        }
                        remainingMoney.setText(String.format("₱%,.2f", runningBalance));

                        // --- ADD THIS LINE ---
                        // Save the calculated remaining money so Home.java can find it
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

    // Added Deletion Method
    private void deleteEntry(String name) {
        StringRequest request = new StringRequest(Request.Method.POST, DELETE_URL,
                response -> {
                    // Remove from local history tags
                    SharedPreferences prefs = getSharedPreferences("SmartPocketPrefs", MODE_PRIVATE);
                    String userID = prefs.getString("userID", "0");
                    String historyKey = "itemHistory_Needs_" + userID;
                    Set<String> tags = new HashSet<>(prefs.getStringSet(historyKey, new HashSet<>()));
                    tags.remove(name);
                    prefs.edit().putStringSet(historyKey, tags).apply();

                    Toast.makeText(this, "Deleted: " + name, Toast.LENGTH_SHORT).show();
                    onResume(); // Refresh the page
                },
                error -> Toast.makeText(this, "Delete Error", Toast.LENGTH_SHORT).show()) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                SharedPreferences prefs = getSharedPreferences("SmartPocketPrefs", MODE_PRIVATE);
                params.put("transaction_name", name);
                params.put("userID", prefs.getString("userID", "0"));
                params.put("table", "needs");
                return params;
            }
        };
        Volley.newRequestQueue(this).add(request);
    }

    private void addItemToDisplay(String name, double amount) {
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

        // Added Deletion "X" Button
        TextView deleteBtn = new TextView(this);
        deleteBtn.setText("X");
        deleteBtn.setTextColor(Color.RED);
        deleteBtn.setTextSize(20);
        deleteBtn.setTypeface(null, Typeface.BOLD);
        RelativeLayout.LayoutParams deleteParams = new RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.WRAP_CONTENT, RelativeLayout.LayoutParams.WRAP_CONTENT);
        deleteParams.addRule(RelativeLayout.ALIGN_PARENT_END);
        deleteBtn.setLayoutParams(deleteParams);
        deleteBtn.setOnClickListener(v -> deleteEntry(name));

        inner.addView(text);
        inner.addView(deleteBtn); // Add X to view
        card.addView(inner);
        needsItemsGrid.addView(card);
    }
}