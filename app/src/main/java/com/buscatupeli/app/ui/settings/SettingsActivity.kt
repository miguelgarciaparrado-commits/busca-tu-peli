package com.buscatupeli.app.ui.settings

import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.leanback.app.GuidedStepSupportFragment
import androidx.lifecycle.lifecycleScope
import com.buscatupeli.app.App
import com.buscatupeli.app.MainActivity
import com.buscatupeli.app.ui.SettingsCardPresenter
import com.buscatupeli.app.ui.profile.OnboardPlatformsFragment
import com.buscatupeli.app.ui.profile.ProfilePickerActivity
import kotlinx.coroutines.launch

/**
 * Puerta única de ajustes. La pantalla concreta depende del extra EXTRA_ACTION
 * enviado por la home.
 */
class SettingsActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return

        val action = intent.getStringExtra(EXTRA_ACTION)
            ?.let { runCatching { SettingsCardPresenter.Entry.valueOf(it) }.getOrNull() }

        when (action) {
            SettingsCardPresenter.Entry.CHANGE_PROFILE -> {
                startActivity(
                    Intent(this, ProfilePickerActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                finish()
            }
            SettingsCardPresenter.Entry.EDIT_PLATFORMS -> {
                lifecycleScope.launch {
                    val profile = App.container().profileRepository.activeProfile()
                    if (profile == null) {
                        finish()
                        return@launch
                    }
                    GuidedStepSupportFragment.addAsRoot(
                        this@SettingsActivity,
                        OnboardPlatformsFragment.forProfile(profile.id),
                        android.R.id.content
                    )
                }
            }
            SettingsCardPresenter.Entry.CLEAR_HISTORY -> {
                GuidedStepSupportFragment.addAsRoot(
                    this,
                    ClearHistoryFragment(),
                    android.R.id.content
                )
            }
            null -> finish()
        }
    }

    fun openHome() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        finish()
    }

    companion object {
        const val EXTRA_ACTION = "extra_action"
    }
}
