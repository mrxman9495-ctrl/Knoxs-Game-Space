package com.xeno.knoxsgamespace

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.xeno.knoxsgamespace.ui.GamesFragment
import com.xeno.knoxsgamespace.ui.HomeFragment
import com.xeno.knoxsgamespace.ui.ProfilesFragment
import com.xeno.knoxsgamespace.ui.SettingsFragment
import com.xeno.knoxsgamespace.ui.ToolsFragment

class MainActivity : AppCompatActivity() {

    private var selectedItemId: Int = R.id.nav_home

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNav)
        selectedItemId = savedInstanceState?.getInt(STATE_SELECTED_ITEM)
            ?: R.id.nav_home

        bottomNav.setOnItemSelectedListener { item ->
            showDestination(item.itemId)
        }

        bottomNav.setOnItemReselectedListener {
            // Keep the current fragment; reselection should not reset its state.
        }

        if (savedInstanceState == null) {
            bottomNav.selectedItemId = R.id.nav_home
        } else {
            bottomNav.selectedItemId = selectedItemId
            if (supportFragmentManager.findFragmentById(R.id.fragmentContainer) == null) {
                showDestination(selectedItemId)
            }
        }
    }

    private fun showDestination(itemId: Int): Boolean {
        val fragment: Fragment = when (itemId) {
            R.id.nav_home -> HomeFragment()
            R.id.nav_games -> GamesFragment()
            R.id.nav_tools -> ToolsFragment()
            R.id.nav_profiles -> ProfilesFragment()
            R.id.nav_settings -> SettingsFragment()
            else -> return false
        }

        val current = supportFragmentManager.findFragmentById(R.id.fragmentContainer)
        if (current != null && current::class == fragment::class) {
            selectedItemId = itemId
            return true
        }

        supportFragmentManager.beginTransaction()
            .setReorderingAllowed(true)
            .replace(R.id.fragmentContainer, fragment)
            .commit()

        selectedItemId = itemId
        return true
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(STATE_SELECTED_ITEM, selectedItemId)
        super.onSaveInstanceState(outState)
    }

    companion object {
        private const val STATE_SELECTED_ITEM = "selected_bottom_nav_item"
    }
}
