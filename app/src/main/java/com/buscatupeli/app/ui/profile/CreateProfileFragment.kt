package com.buscatupeli.app.ui.profile

import android.graphics.Color
import android.os.Bundle
import androidx.leanback.app.GuidedStepSupportFragment
import androidx.leanback.widget.GuidanceStylist
import androidx.leanback.widget.GuidedAction
import androidx.lifecycle.lifecycleScope
import com.buscatupeli.app.App
import com.buscatupeli.app.R
import com.buscatupeli.app.data.ProfileAvatar
import kotlinx.coroutines.launch

class CreateProfileFragment : GuidedStepSupportFragment() {

    override fun onCreateGuidance(savedInstanceState: Bundle?): GuidanceStylist.Guidance =
        GuidanceStylist.Guidance(
            getString(R.string.create_profile_title),
            getString(R.string.create_profile_subtitle),
            getString(R.string.app_name),
            null
        )

    override fun onCreateActions(actions: MutableList<GuidedAction>, savedInstanceState: Bundle?) {
        actions.add(
            GuidedAction.Builder(requireContext())
                .id(ACTION_NAME)
                .title(getString(R.string.create_profile_name_label))
                .description(getString(R.string.create_profile_name_hint))
                .editable(true)
                .editTitle("")
                .build()
        )
    }

    override fun onCreateButtonActions(
        actions: MutableList<GuidedAction>,
        savedInstanceState: Bundle?
    ) {
        actions.add(
            GuidedAction.Builder(requireContext())
                .id(ACTION_CONTINUE)
                .title(getString(R.string.continue_label))
                .build()
        )
    }

    override fun onGuidedActionEditedAndProceed(action: GuidedAction): Long {
        // Permanece en el mismo action tras editar el nombre, solo refresca.
        return GuidedAction.ACTION_ID_NEXT
    }

    override fun onGuidedActionClicked(action: GuidedAction) {
        if (action.id != ACTION_CONTINUE) return
        val name = actions.firstOrNull { it.id == ACTION_NAME }?.editTitle?.toString()?.trim().orEmpty()
        if (name.isBlank()) return

        lifecycleScope.launch {
            val repo = App.container().profileRepository
            val color = randomColor()
            val avatar = ProfileAvatar.random()
            val id = repo.create(name, color, avatar.name)
            repo.activate(id)
            GuidedStepSupportFragment.add(
                parentFragmentManager,
                OnboardPlatformsFragment.forProfile(id)
            )
        }
    }

    private fun randomColor(): Int {
        val palette = intArrayOf(
            Color.rgb(229, 9, 20),    // Netflix red
            Color.rgb(0, 168, 225),   // Disney blue
            Color.rgb(112, 68, 255),  // Max purple
            Color.rgb(0, 168, 132),   // Prime teal
            Color.rgb(255, 87, 34),   // Movistar orange
            Color.rgb(66, 165, 245)
        )
        return palette.random()
    }

    companion object {
        private const val ACTION_NAME = 1L
        private const val ACTION_CONTINUE = 2L
    }
}
