package com.example.dapp;

import android.animation.ArgbEvaluator;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class secondpageActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_secondpage);

        TextView text = findViewById(R.id.instructionText);
        Button feetButton = findViewById(R.id.feetButton);

        // Blink (fade in/out)
        ObjectAnimator alphaAnim = ObjectAnimator.ofFloat(text, "alpha", 1f, 0.2f);
        alphaAnim.setDuration(60000);
        alphaAnim.setRepeatCount(ValueAnimator.INFINITE);
        alphaAnim.setRepeatMode(ValueAnimator.REVERSE);
        alphaAnim.start();

        // Color highlight (white <-> muted_coral)
        ObjectAnimator colorAnim = ObjectAnimator.ofInt(
                text,
                "textColor",
                getResources().getColor(android.R.color.white),
                getResources().getColor(R.color.ic_launcher_background)
        );
        colorAnim.setEvaluator(new ArgbEvaluator());
        colorAnim.setDuration(10000);
        colorAnim.setRepeatCount(ValueAnimator.INFINITE);
        colorAnim.setRepeatMode(ValueAnimator.REVERSE);
        colorAnim.start();

        // Navigate to Third Page when button is clicked
        feetButton.setOnClickListener(v -> {
            Intent intent = new Intent(secondpageActivity.this, thirdpageActivity.class);
            startActivity(intent);
            finish(); // optional: prevents going back to this page
        });
    }
}
