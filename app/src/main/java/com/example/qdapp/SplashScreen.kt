package com.example.qdapp

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.appcompat.app.AppCompatActivity

class SplashScreen : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        try {
            super.onCreate(savedInstanceState)
            
            // Set content view first to ensure resources are loaded
            setContentView(R.layout.activity_splash_screen)
            
            Handler(Looper.getMainLooper()).postDelayed({
                try {
                    val intent = Intent(this@SplashScreen, MainActivity::class.java)
                    startActivity(intent)
                    finish()
                } catch (e: Exception) {
                    Log.e("SplashScreen", "Error starting MainActivity", e)
                }
            }, 800)
        } catch (e: Exception) {
            Log.e("SplashScreen", "Error in onCreate", e)
            // Fallback: try to start MainActivity directly
            try {
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            } catch (ex: Exception) {
                // Last resort
            }
        }
    }
}