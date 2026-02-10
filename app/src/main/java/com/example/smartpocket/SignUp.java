package com.example.smartpocket;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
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
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;


public class SignUp extends AppCompatActivity {
    EditText etUsername, etPassword, etEmail;

    String URL = "http://10.0.2.2/smartpocket/signup.php";
    private Button move;
    Button createBtn;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_sign_up);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        createBtn = findViewById(R.id.createBtn);
        createBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                createBtn();
            }
        });
        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        etEmail = findViewById(R.id.etEmail);

    }

    private void createBtn() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String email = etEmail.getText().toString().trim();

        // Basic validation to prevent empty requests
        if (username.isEmpty() || password.isEmpty() || email.isEmpty()) {
            Toast.makeText(SignUp.this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        StringRequest request = new StringRequest(
                Request.Method.POST, URL,
                response -> {
                    try {
                        System.out.println("Response: " + response);

                        JSONObject jsonObject = new JSONObject(response);
                        String status = jsonObject.getString("status");
                        String message = jsonObject.getString("message");

                        Toast.makeText(SignUp.this, message, Toast.LENGTH_LONG).show();

                        // Inside your SignUp.java StringRequest onResponse:
                        if (status.equals("success")) {
                            String userID = jsonObject.getString("userID"); // Ensure your PHP returns this!

                            // Save to SharedPreferences so ALL steps can use it
                            SharedPreferences sharedPreferences = getSharedPreferences("SmartPocketPrefs", MODE_PRIVATE);
                            sharedPreferences.edit().putString("userID", userID).apply();

                            Intent intent = new Intent(SignUp.this, Step1.class);
                            startActivity(intent);
                            finish();
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                        // Change this line to see the REAL error from PHP
                        Toast.makeText(SignUp.this, "Server Sent: " + response, Toast.LENGTH_LONG).show();
                    }
                },
                error -> {
                    Toast.makeText(SignUp.this, "Volley Error: " + error.getMessage(), Toast.LENGTH_LONG).show();
                }
        ) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("userName", username);
                params.put("password", password);
                params.put("email", email);
                return params;
            }
        };

        RequestQueue queue = Volley.newRequestQueue(this);
        queue.add(request);
    }
}
