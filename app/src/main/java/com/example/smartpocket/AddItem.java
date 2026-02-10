package com.example.smartpocket;

import android.annotation.SuppressLint;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class AddItem extends AppCompatActivity {
    MaterialCardView needsBtn, wantsBtn;
    LinearLayout needsBg, wantsBg, tagContainer;
    TextView needsTxt, wantsTxt;
    MaterialButton logBtn;
    EditText itemInput, amountInput;
    String currentCategory = "Needs"; // Default

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_item);

        // 1. Initialize UI Elements
        needsBtn = findViewById(R.id.needsBtn);
        wantsBtn = findViewById(R.id.wantsBtn);
        needsBg = findViewById(R.id.needsBg);
        wantsBg = findViewById(R.id.wantsBg);
        needsTxt = findViewById(R.id.needsTxt);
        wantsTxt = findViewById(R.id.wantsTxt);
        logBtn = findViewById(R.id.logBtn);
        itemInput = findViewById(R.id.itemInput);
        amountInput = findViewById(R.id.amountInput);
        tagContainer = findViewById(R.id.tagContainer);

        // 2. CATEGORY LOCKING LOGIC (Check which page sent the user here)
        String forced = getIntent().getStringExtra("category");
        if (forced != null) {
            currentCategory = forced;

            // Disable manual category switching
            needsBtn.setClickable(false);
            wantsBtn.setClickable(false);

            if (forced.equals("Needs")) {
                setNeedsStyle();
            } else {
                setWantsStyle();
            }
        }

        // 3. Load Tags based on the final currentCategory
        loadTagsAsText();

        // 4. Set up Log Button
        logBtn.setOnClickListener(v -> {
            String name = itemInput.getText().toString().trim();
            String amt = amountInput.getText().toString().trim();

            if (!name.isEmpty() && !amt.isEmpty()) {
                saveTagName(name);
                String url = currentCategory.equals("Needs") ?
                        "http://10.0.2.2/smartpocket/tblNeeds.php" :
                        "http://10.0.2.2/smartpocket/tblWants.php";
                sendData(url, name, amt);
            } else {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setNeedsStyle() {
        resetButton();
        needsBtn.setStrokeWidth(0);
        needsBg.setBackgroundResource(R.drawable.bg_card_needs);
        needsTxt.setTextColor(Color.WHITE);
    }

    private void setWantsStyle() {
        resetButton();
        wantsBtn.setStrokeWidth(0);
        wantsBg.setBackgroundResource(R.drawable.bg_card_wants);
        wantsTxt.setTextColor(Color.WHITE);
    }

    private void resetButton() {
        needsBtn.setStrokeWidth(6);
        wantsBtn.setStrokeWidth(6);
        needsBg.setBackgroundColor(Color.WHITE);
        wantsBg.setBackgroundColor(Color.WHITE);
        needsTxt.setTextColor(Color.BLACK);
        wantsTxt.setTextColor(Color.BLACK);
    }

    private void sendData(String url, String name, String amt) {
        StringRequest request = new StringRequest(Request.Method.POST, url,
                r -> {
                    Toast.makeText(this, "Expense Logged!", Toast.LENGTH_SHORT).show();
                    finish();
                },
                e -> Toast.makeText(this, "Network Error", Toast.LENGTH_SHORT).show()) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> p = new HashMap<>();
                SharedPreferences pr = getSharedPreferences("SmartPocketPrefs", MODE_PRIVATE);
                p.put("amount", amt);
                p.put("transaction_name", name);
                p.put("userID", pr.getString("userID", "0"));
                return p;
            }
        };
        Volley.newRequestQueue(this).add(request);
    }

    // SAVES TAG to Category-Specific History (Needs vs Wants)
    private void saveTagName(String name) {
        SharedPreferences prefs = getSharedPreferences("SmartPocketPrefs", MODE_PRIVATE);
        String userID = prefs.getString("userID", "0");

        // Key is unique to Category + User
        String historyKey = "itemHistory_" + currentCategory + "_" + userID;

        Set<String> tags = prefs.getStringSet(historyKey, new HashSet<>());
        Set<String> newTags = new HashSet<>(tags);
        newTags.add(name);

        prefs.edit().putStringSet(historyKey, newTags).apply();
    }

    // LOADS TAGS from Category-Specific History
    private void loadTagsAsText() {
        SharedPreferences prefs = getSharedPreferences("SmartPocketPrefs", MODE_PRIVATE);
        String userID = prefs.getString("userID", "0");

        // Key matches the saving logic
        String historyKey = "itemHistory_" + currentCategory + "_" + userID;

        Set<String> tags = prefs.getStringSet(historyKey, new HashSet<>());

        if (tagContainer != null) {
            tagContainer.removeAllViews();
            for (String tagName : tags) {
                TextView tv = new TextView(this);
                tv.setText(tagName);
                tv.setPadding(25, 12, 25, 12);
                tv.setTextSize(14);
                tv.setTextColor(Color.BLACK);
                tv.setBackgroundResource(R.drawable.bg_tag_outline); // Ensure this exists in drawable

                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                params.setMargins(10, 5, 10, 5);
                tv.setLayoutParams(params);

                tv.setOnClickListener(v -> itemInput.setText(tagName));
                tagContainer.addView(tv);
            }
        }
    }
}