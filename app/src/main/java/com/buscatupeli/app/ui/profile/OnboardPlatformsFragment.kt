package com.buscatupeli.app.ui.profile

import android.os.Bundle
import androidx.leanback.app.GuidedStepSupportFragment
import androidx.leanback.widget.GuidanceStylist
import androidx.leanback.widget.GuidedAction
import androidx.lifecycle.lifecycleScope
import com.buscatupeli.app.App
import com.buscatupeli.app.R
import com.buscatupeli.app.platform.PlatformKey
import kotlinx.coroutines.launch

/**
 * Onboarding obligatorio la primera vez: "¿Qué plataformas tienes contratadas?".
 * El recomendador filtrará por ellas.
 */
class OnboardPlatformsFragment : GuidedStepSupportFragment() {

    private var profileId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        profileId = arguments?.getLong(ARG_PROFILE_ID, -1L) ?: -1L
    }

    override fun onCreateGuidance(savedInstanceState: Bundle?): GuidanceStylist.Guidance =
        GuidanceStylist.Guidance(
            getString(R.string.onboard_platforms_title),
            getString(R.string.onboard_platforms_subtitle),
            getString(R.string.app_name),
            null
        )

    override fun onCreateActions(actions: MutableList<GuidedAction>, savedInstanceState: Bundle?) {
        // Pre-seleccionar si el perfil ya tenía algo (caso "volver a editar").
        lifecycleScope.launch {
            val preselected = if (profileId > 0)
                App.container().profileRepository.ownedPlatforms(profileId).toSet()
            else emptySet()

            val newActions = PlatformKey.entries.map { key ->
                GuidedAction.Builder(requireContext())
                    .id(key.ordinal.toLong())
                    .title(key.displayName)
                    .checkSetId(GuidedAction.CHECKBOX_CHECK_SET_ID)
                    .checked(key.name in preselected)
                    .build()
            }
            setActions(newActions)
        }
    }

    override fun onCreateButtonActions(
        actions: MutableList<GuidedAction>,
        savedInstanceState: Bundle?
    ) {
        actions.add(
            GuidedAction.Builder(requireContext())
                .id(ACTION_SAVE)
                .title(getString(R.string.save_label))
                .build()
        )
    }

    override fun onGuidedActionClicked(action: GuidedAction) {
        if (action.id != ACTION_SAVE) return
        val selected = actions
            .filter { it.isChecked }
            .mapNotNull { PlatformKey.entries.getOrNull(it.id.toInt())?.name }

        lifecycleScope.launch {
            App.container().profileRepository.setOwnedPlatforms(profileId, selected)
            (activity as? ProfilePickerActivity)?.openHome()
                ?: run {
                    // Caso "desde ajustes": simplemente cerramos este step.
                    requireActivity().finish()
                }
        }
    }

    companion object {
        private const val ARG_PROFILE_ID = "profile_id"
        private const val ACTION_SAVE = 1_000L

        fun forProfile(id: Long) = OnboardPlatformsFragment().apply {
            arguments = Bundle().apply { putLong(ARG_PROFILE_ID, id) }
        }
    }
}
