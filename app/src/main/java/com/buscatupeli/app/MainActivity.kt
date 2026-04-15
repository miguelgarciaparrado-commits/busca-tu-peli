package com.buscatupeli.app

import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.buscatupeli.app.ui.MainFragment
import com.buscatupeli.app.ui.profile.ProfilePickerActivity
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        lifecycleScope.launch {
            val container = App.container()
            val active = container.profileRepository.activeProfile()
            if (active == null) {
                startActivity(
                    Intent(this@MainActivity, ProfilePickerActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                )
                finish()
                return@launch
            }
            // Verificamos que tiene plataformas configuradas; si no, forzamos onboarding.
            val owned = container.profileRepository.ownedPlatforms(active.id)
            if (owned.isEmpty()) {
                startActivity(
                    Intent(this@MainActivity, ProfilePickerActivity::class.java)
                        .putExtra("forceOnboard", active.id)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                )
                finish()
                return@launch
            }
            if (savedInstanceState == null) {
                supportFragmentManager.beginTransaction()
                    .replace(R.id.main_browse_fragment, MainFragment())
                    .commit()
            }
        }
    }
}
