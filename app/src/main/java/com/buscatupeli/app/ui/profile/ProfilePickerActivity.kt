package com.buscatupeli.app.ui.profile

import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.leanback.app.GuidedStepSupportFragment
import androidx.lifecycle.lifecycleScope
import com.buscatupeli.app.App
import com.buscatupeli.app.MainActivity
import kotlinx.coroutines.launch

class ProfilePickerActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return

        lifecycleScope.launch {
            val profiles = App.container().profileRepository.all()
            val initial = if (profiles.isEmpty()) {
                CreateProfileFragment()
            } else {
                ProfilePickerFragment()
            }
            GuidedStepSupportFragment.addAsRoot(this@ProfilePickerActivity, initial, android.R.id.content)
        }
    }

    fun openHome() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        finish()
    }
}
