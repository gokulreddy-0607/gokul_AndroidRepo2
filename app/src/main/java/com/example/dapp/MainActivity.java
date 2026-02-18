package com.example.dapp;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.*;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.firebase.FirebaseException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;

import java.util.ArrayList;
import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity {

    // ================= UI =================
    private EditText etName, etPhone;
    private Spinner spState;
    private Button btnSendOtp;
    private ProgressBar progressBar;
    private CheckBox cbTerms;
    private TextView tvTerms;

    private FirebaseAuth auth;

    private static final int LOCATION_PERMISSION_REQUEST = 101;
    private boolean termsShownOnce = false;

    // =========================================================
    // ON CREATE
    // =========================================================
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etName = findViewById(R.id.etName);
        etPhone = findViewById(R.id.etPhone);
        spState = findViewById(R.id.spState);
        btnSendOtp = findViewById(R.id.btnSendOtp);
        progressBar = findViewById(R.id.progressBarSendOtp);
        cbTerms = findViewById(R.id.cbTerms);
        tvTerms = findViewById(R.id.tvTerms);

        auth = FirebaseAuth.getInstance();

        setupStateSpinner();

        // ALWAYS ENABLE BUTTON
        btnSendOtp.setEnabled(true);

        cbTerms.setEnabled(false);

        etPhone.addTextChangedListener(formWatcher);

        tvTerms.setOnClickListener(v -> showTermsDialog());

        // VALIDATE ON CLICK
        btnSendOtp.setOnClickListener(v -> validateAndProceed());
    }

    // =========================================================
    // PHONE TEXT WATCHER
    // =========================================================
    private final TextWatcher formWatcher = new TextWatcher() {
        public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
        public void afterTextChanged(Editable s) {}

        public void onTextChanged(CharSequence s, int st, int b, int c) {

            String phone = etPhone.getText().toString().trim();

            if (phone.matches("\\d{10}")) {
                cbTerms.setEnabled(true);

                if (!termsShownOnce) {
                    termsShownOnce = true;
                    showTermsDialog();
                }
            } else {
                cbTerms.setEnabled(false);
                cbTerms.setChecked(false);
                termsShownOnce = false;
            }
        }
    };

    // =========================================================
    // VALIDATE WHEN BUTTON CLICKED
    // =========================================================
    private void validateAndProceed() {

        String name = etName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String state = spState.getSelectedItem().toString();

        boolean valid = true;

        if (name.isEmpty()) {
            etName.setError("Enter name");
            valid = false;
        }

        if (!phone.matches("\\d{10}")) {
            etPhone.setError("Enter valid 10 digit phone");
            valid = false;
        }

        if (state.equals("Select State")) {
            Toast.makeText(this, "Select state", Toast.LENGTH_SHORT).show();
            valid = false;
        }

        if (!cbTerms.isChecked()) {
            Toast.makeText(this, "Accept terms first", Toast.LENGTH_SHORT).show();
            valid = false;
        }

        if (!valid) return;

        checkLocationAndSendOtp();
    }

    // =========================================================
    // STATE SPINNER
    // =========================================================
    private void setupStateSpinner() {

        ArrayList<String> states = new ArrayList<>();

        states.add("Select State");

        states.add("Andhra Pradesh");
        states.add("Arunachal Pradesh");
        states.add("Assam");
        states.add("Bihar");
        states.add("Chhattisgarh");
        states.add("Goa");
        states.add("Gujarat");
        states.add("Haryana");
        states.add("Himachal Pradesh");
        states.add("Jharkhand");
        states.add("Karnataka");
        states.add("Kerala");
        states.add("Madhya Pradesh");
        states.add("Maharashtra");
        states.add("Manipur");
        states.add("Meghalaya");
        states.add("Mizoram");
        states.add("Nagaland");
        states.add("Odisha");
        states.add("Punjab");
        states.add("Rajasthan");
        states.add("Sikkim");
        states.add("Tamil Nadu");
        states.add("Telangana");
        states.add("Tripura");
        states.add("Uttar Pradesh");
        states.add("Uttarakhand");
        states.add("West Bengal");

        states.add("Andaman and Nicobar Islands");
        states.add("Chandigarh");
        states.add("Dadra and Nagar Haveli and Daman and Diu");
        states.add("Delhi");
        states.add("Jammu and Kashmir");
        states.add("Ladakh");
        states.add("Lakshadweep");
        states.add("Puducherry");

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(this,
                        R.layout.spinner_item_gold,
                        states);

        adapter.setDropDownViewResource(R.layout.spinner_dropdown_green);

        spState.setAdapter(adapter);
    }

    // =========================================================
    // TERMS DIALOG
    // =========================================================
    private void showTermsDialog() {

        new AlertDialog.Builder(this)
                .setTitle("Terms and Conditions")
                .setMessage(
                        "• Used only for authentication\n" +
                                "• No personal data shared\n" +
                                "• Secure OTP verification")
                .setPositiveButton("Agree", (d, w) -> cbTerms.setChecked(true))
                .setNegativeButton("Decline", (d, w) -> cbTerms.setChecked(false))
                .show();
    }

    // =========================================================
    // LOCATION CHECK
    // =========================================================
    private void checkLocationAndSendOtp() {

        LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);

        if (!lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
            return;
        }

        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST);

            return;
        }

        sendOtp();
    }

    // =========================================================
    // SEND OTP
    // =========================================================
    private void sendOtp() {

        progressBar.setVisibility(View.VISIBLE);

        PhoneAuthOptions options =
                PhoneAuthOptions.newBuilder(auth)
                        .setPhoneNumber("+91" + etPhone.getText().toString())
                        .setTimeout(60L, TimeUnit.SECONDS)
                        .setActivity(this)
                        .setCallbacks(callbacks)
                        .build();

        PhoneAuthProvider.verifyPhoneNumber(options);
    }

    // =========================================================
    // CALLBACKS
    // =========================================================
    PhoneAuthProvider.OnVerificationStateChangedCallbacks callbacks =
            new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {

                @Override
                public void onCodeSent(@NonNull String verificationId,
                                       @NonNull PhoneAuthProvider.ForceResendingToken token) {

                    progressBar.setVisibility(View.GONE);

                    Intent i = new Intent(MainActivity.this, OtpActivity.class);

                    i.putExtra("verificationId", verificationId);
                    i.putExtra("name", etName.getText().toString());
                    i.putExtra("phone", etPhone.getText().toString());
                    i.putExtra("state", spState.getSelectedItem().toString());

                    startActivity(i);
                }

                @Override
                public void onVerificationCompleted(@NonNull PhoneAuthCredential credential) {}

                @Override
                public void onVerificationFailed(@NonNull FirebaseException e) {

                    progressBar.setVisibility(View.GONE);

                    Toast.makeText(MainActivity.this,
                            e.getMessage(),
                            Toast.LENGTH_LONG).show();
                }
            };
}
