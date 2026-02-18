package com.example.dapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.widget.*;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthProvider;
import com.google.firebase.database.*;

import java.util.HashMap;
import java.util.Map;

public class OtpActivity extends AppCompatActivity {

    private static final String TAG = "OtpActivity";
    private static final String DB_URL = "https://dpro-f4332-default-rtdb.firebaseio.com/";

    private EditText otp1, otp2, otp3, otp4, otp5, otp6;
    private Button btnVerify;
    private ProgressBar progressBar;

    private FirebaseAuth auth;
    private DatabaseReference usersRef;

    // DATA FROM MAIN ACTIVITY
    private String verificationId, name, phone, place;

    // =====================================================
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_otp);

        otp1 = findViewById(R.id.otp1);
        otp2 = findViewById(R.id.otp2);
        otp3 = findViewById(R.id.otp3);
        otp4 = findViewById(R.id.otp4);
        otp5 = findViewById(R.id.otp5);
        otp6 = findViewById(R.id.otp6);

        btnVerify = findViewById(R.id.btnVerify);
        progressBar = findViewById(R.id.progressBarOtp);

        auth = FirebaseAuth.getInstance();
        usersRef = FirebaseDatabase.getInstance(DB_URL).getReference("users");

        // ===== GET DATA SAFELY FROM INTENT =====
        Intent intent = getIntent();

        verificationId = intent.getStringExtra("verificationId");
        name = intent.getStringExtra("name");
        phone = intent.getStringExtra("phone");
        place = intent.getStringExtra("state");

        if (verificationId == null || verificationId.isEmpty()) {
            Toast.makeText(this, "Session expired. Please request OTP again.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        setupOtpInputs();
        otp1.requestFocus();

        btnVerify.setOnClickListener(v -> verifyOtp());
    }

    // =====================================================
    // OTP INPUT AUTO MOVE
    // =====================================================

    private void setupOtpInputs() {

        EditText[] otps = {otp1, otp2, otp3, otp4, otp5, otp6};

        for (int i = 0; i < otps.length; i++) {
            final int index = i;

            otps[i].addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
                @Override public void afterTextChanged(Editable s) {}

                @Override
                public void onTextChanged(CharSequence s, int st, int b, int c) {
                    if (s.length() == 1 && index < otps.length - 1) {
                        otps[index + 1].requestFocus();
                    }
                }
            });

            otps[i].setOnKeyListener((v, keyCode, event) -> {
                if (keyCode == KeyEvent.KEYCODE_DEL &&
                        event.getAction() == KeyEvent.ACTION_DOWN &&
                        otps[index].getText().toString().isEmpty() &&
                        index > 0) {
                    otps[index - 1].requestFocus();
                }
                return false;
            });
        }
    }

    // =====================================================
    // VERIFY OTP
    // =====================================================

    private void verifyOtp() {

        String otp =
                otp1.getText().toString().trim() +
                        otp2.getText().toString().trim() +
                        otp3.getText().toString().trim() +
                        otp4.getText().toString().trim() +
                        otp5.getText().toString().trim() +
                        otp6.getText().toString().trim();

        if (otp.length() != 6) {
            showError("Enter complete OTP");
            return;
        }

        if (verificationId == null) {
            showError("Session expired. Please request OTP again.");
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        btnVerify.setEnabled(false);

        PhoneAuthCredential credential =
                PhoneAuthProvider.getCredential(verificationId, otp);

        auth.signInWithCredential(credential)
                .addOnSuccessListener(result -> saveUserAndNavigate())
                .addOnFailureListener(e -> showError("Invalid OTP: " + e.getMessage()));
    }

    // =====================================================
    // SAVE USER
    // =====================================================

    private void saveUserAndNavigate() {

        if (auth.getCurrentUser() == null) {
            showError("Login failed: No current user");
            return;
        }

        String uid = auth.getCurrentUser().getUid();
        DatabaseReference userNode = usersRef.child(uid);

        userNode.get().addOnSuccessListener(snapshot -> {
            if (snapshot.exists()) {
                Integer serial = snapshot.child("serial").getValue(Integer.class);
                updateUser(userNode, serial == null ? 1 : serial);
            } else {
                generateSerialAndSave(userNode);
            }
        }).addOnFailureListener(e -> showError("DB Read Failed: " + e.getMessage()));
    }

    // =====================================================
    // GENERATE SERIAL NUMBER
    // =====================================================

    private void generateSerialAndSave(DatabaseReference userNode) {

        DatabaseReference counterRef =
                FirebaseDatabase.getInstance(DB_URL)
                        .getReference("counters")
                        .child("usersCount");

        counterRef.runTransaction(new Transaction.Handler() {

            @Override
            public Transaction.Result doTransaction(MutableData currentData) {

                Integer count = currentData.getValue(Integer.class);
                currentData.setValue(count == null ? 1 : count + 1);

                return Transaction.success(currentData);
            }

            @Override
            public void onComplete(DatabaseError error, boolean committed, DataSnapshot snapshot) {

                if (error != null) {
                    showError("Transaction Failed: " + error.getMessage());
                    return;
                }

                if (!committed || snapshot == null) {
                    showError("Serial generation failed");
                    return;
                }

                updateUser(userNode, snapshot.getValue(Integer.class));
            }
        });
    }

    // =====================================================
    // UPDATE USER DATA
    // =====================================================

    private void updateUser(DatabaseReference userNode, int serial) {

        Map<String, Object> user = new HashMap<>();

        user.put("serial", serial);
        user.put("name", name);
        user.put("phone", phone);
        user.put("place", place);

        userNode.setValue(user)
                .addOnSuccessListener(unused -> {
                    progressBar.setVisibility(View.GONE);
                    startActivity(new Intent(OtpActivity.this, firstpageActivity.class));
                    finish();
                })
                .addOnFailureListener(e -> showError("DB Write Failed: " + e.getMessage()));
    }

    // =====================================================
    private void showError(String msg) {
        Log.e(TAG, "ERROR: " + msg);
        progressBar.setVisibility(View.GONE);
        btnVerify.setEnabled(true);
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }
}
