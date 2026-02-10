package com.example.smartpocket;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log; // Added for debugging
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONObject;

import java.util.Map;
import java.util.HashMap;

public class Step1 extends AppCompatActivity {
    EditText incomeBudget;
    Button continueBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_step1);

        incomeBudget = findViewById(R.id.incomeBudget);
        continueBtn = findViewById(R.id.continueBtn);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        continueBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveIncome();
            }
        });
    }

    private void saveIncome() {
        String income = incomeBudget.getText().toString().trim();

        SharedPreferences prefs = getSharedPreferences("SmartPocketPrefs", MODE_PRIVATE);
        String userID = prefs.getString("userID", "");

        if (income.isEmpty()){
            incomeBudget.setError("Please enter your income");
            return;
        }

        String URL = "http://10.0.2.2/smartpocket/tblIncome.php";

        StringRequest request = new StringRequest(Request.Method.POST, URL,
                response -> {
                    // --- DEBUG LOG: Check this in Logcat ---
                    Log.d("SERVER_RAW", "Response: " + response);

                    try {
                        // Check if response is actually JSON
                        if (response == null || response.isEmpty()) {
                            Toast.makeText(this, "Empty response from server", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        JSONObject jsonObject = new JSONObject(response);

                        if (jsonObject.getString("status").equals("success")){
                            SharedPreferences.Editor editor = prefs.edit();
                            editor.putString("userIncome", income);
                            editor.apply();

                            Toast.makeText(Step1.this, "Income Saved!", Toast.LENGTH_SHORT).show();
                            Intent intent = new Intent(Step1.this, Step2.class);
                            startActivity(intent);
                            finish();
                        } else {
                            Toast.makeText(this, "Server Error: " + jsonObject.getString("message"), Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e){
                        // This is where the "cannot be converted" error is caught
                        Log.e("JSON_PARSE_ERROR", "Error: " + e.getMessage());
                        Toast.makeText(this, "Response format error. Check Logcat.", Toast.LENGTH_LONG).show();
                    }
                },
                error -> {
                    Log.e("VOLLEY_ERROR", error.toString());
                    Toast.makeText(this, "Connection Error: Check XAMPP/Network", Toast.LENGTH_SHORT).show();
                }
        ) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("userID", userID);
                params.put("income", income);
                return params;
            }
        };
        Volley.newRequestQueue(this).add(request);
    }
}