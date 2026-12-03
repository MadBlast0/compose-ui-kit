package com.example.catalog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // For testing on a device: `am start ... --es section "Menus"` opens the catalog at that section.
        val section = intent?.getStringExtra("section")
        setContent { Catalog(section) }
    }
}
