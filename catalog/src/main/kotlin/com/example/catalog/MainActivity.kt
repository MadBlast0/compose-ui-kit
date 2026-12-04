package com.example.catalog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // For testing on a device: `am start ... --es section "Menus"` opens the catalog at that section,
        // `--ez dark false` starts it light, and `--es material "Frosted"` (a preset name, or "None") picks the material.
        val section = intent?.getStringExtra("section")
        val dark = intent?.takeIf { it.hasExtra("dark") }?.getBooleanExtra("dark", true)
        val material = intent?.getStringExtra("material")
        setContent { Catalog(section, dark, material) }
    }
}
