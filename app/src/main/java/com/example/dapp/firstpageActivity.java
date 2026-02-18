package com.example.dapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class firstpageActivity extends AppCompatActivity {

    TextView tvHello;
    Button btnNext;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_firstpage);

        tvHello = findViewById(R.id.tvHello);
        btnNext = findViewById(R.id.btnNext);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();

        FirebaseDatabase.getInstance()
                .getReference("users")
                .child(uid)
                .child("name")
                .addListenerForSingleValueEvent(new ValueEventListener() {

                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        String name = snapshot.getValue(String.class);

                        if (name == null || name.trim().isEmpty()) {
                            tvHello.setText("Hello User");
                        } else {
                            name = name.substring(0,1).toUpperCase() + name.substring(1);
                            tvHello.setText("We welcome " + name +
                                    " and your family with the divine blessings of Lord Sri Venkateswara.");
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(firstpageActivity.this,
                                "Failed to load user",
                                Toast.LENGTH_SHORT).show();
                    }
                });

        // NEXT BUTTON ACTION
        btnNext.setOnClickListener(v -> {
            startActivity(new Intent(firstpageActivity.this, secondpageActivity.class));
        });
    }
}
