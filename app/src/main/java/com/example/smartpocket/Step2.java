package com.example.smartpocket;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import java.util.HashMap;
import java.util.Map;

public class Step2 extends AppCompatActivity {
    EditText needsAmnt, wantsAmnt;
    Button finishBtn;
    double totalIncome = 0; //variable para ma-store yung nilagay na income sa step1


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_step2);

        needsAmnt = findViewById(R.id.needsAmnt);
        wantsAmnt = findViewById(R.id.wantsAmnt);
        finishBtn = findViewById(R.id.finishBtn);


        SharedPreferences sharedPreferences = getSharedPreferences("SmartPocketPrefs", MODE_PRIVATE);
        String incomeString = sharedPreferences.getString("userIncome", "0"); //para makuha yung data sa step1


        try {
            totalIncome = Double.parseDouble(incomeString);
        } catch (NumberFormatException e) {
            totalIncome = 0;
        }

        finishBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                validateAndProceed(); //for validation
            }
        });
    }

    private void validateAndProceed() {
        String needsStr = needsAmnt.getText().toString().trim();
        String wantsStr = wantsAmnt.getText().toString().trim();

        if (needsStr.isEmpty()) needsStr = "0";
        if (wantsStr.isEmpty()) wantsStr = "0";

        double needsAmount = Double.parseDouble(needsStr);
        double wantsAmount = Double.parseDouble(wantsStr);
        double totalSplit = needsAmount + wantsAmount;

        if (totalSplit > totalIncome) {
            double exceededBy = totalSplit - totalIncome;
            Toast.makeText(this, "Budget Exceeded!", Toast.LENGTH_LONG).show();
        } else {
            // DO NOT show "Saved" or switch Intent here yet!
            saveBudget(needsAmount, wantsAmount, totalSplit);
        }
    }

    private void saveBudget(double needs, double wants, double total) {
        String URL = "http://10.0.2.2/smartpocket/tblBudget.php";

        // Use a progress message so the user knows something is happening
        Toast.makeText(this, "Saving to database...", Toast.LENGTH_SHORT).show();
        SharedPreferences prefs = getSharedPreferences("SmartPocketPrefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        StringRequest stringRequest = new StringRequest(Request.Method.POST, URL,
                response -> {
                    // ONLY proceed if PHP confirms success
                    if (response.trim().equalsIgnoreCase("success")) {
                        Toast.makeText(Step2.this, "Database Sync Successful!", Toast.LENGTH_SHORT).show();

                        editor.putString("needsAmnt", String.valueOf(needs));
                        editor.putString("wantsAmnt", String.valueOf(wants));
                        editor.apply();

                        Intent intent = new Intent(Step2.this, Needs.class);
                        startActivity(intent);
                    } else {
                        Toast.makeText(Step2.this, "Server Error: " + response, Toast.LENGTH_LONG).show();
                    }
                },
                error -> Toast.makeText(Step2.this, "Network Error: " + error.getMessage(), Toast.LENGTH_SHORT).show()) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("amountNeeds", String.valueOf(needs));
                params.put("amountWants", String.valueOf(wants));
                params.put("totalBudget", String.valueOf(total));
                String currentUserID = prefs.getString("userID", "");
                params.put("userID", currentUserID);
                return params;
            }
        };

        Volley.newRequestQueue(getApplicationContext()).add(stringRequest);
    }
}
