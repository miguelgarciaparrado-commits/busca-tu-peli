package com.buscatupeli.app.ui.profile

import android.os.Bundle
import androidx.leanback.app.GuidedStepSupportFragment
import androidx.leanback.widget.GuidanceStylist
import androidx.leanback.widget.GuidedAction
import androidx.lifecycle.lifecycleScope
import com.buscatupeli.app.App
import com.buscatupeli.app.R
import kotlinx.coroutines.launch

/**
 * Selector de perfil. Lista los perfiles existentes y permite crear uno nuevo.
 */
class ProfilePickerFragment : GuidedStepSupportFragment() {

    override fun onCreateGuidance(savedInstanceState: Bundle?): GuidanceStylist.Guidance {
        return GuidanceStylist.Guidance(
            getString(R.string.profile_picker_title),
            getString(R.string.profile_picker_subtitle),
            getString(R.string.app_name),
            null
        )
    }

    override fun onCreateActions(actions: MutableList<GuidedAction>, savedInstanceState: Bundle?) {
        // Acción de crear — siempre disponible. Los perfiles se añaden async.
        actions.add(
            GuidedAction.Builder(requireContext())
                .id(ACTION_CREATE)
                .title(getString(R.string.profile_picker_create))
                .description(getString(R.string.profile_picker_create_hint))
                .build()
        )
        lifecycleScope.launch {
            val ctx = requireContext()
            val all = App.container().profileRepository.all()
            val newActions = mutableListOf<GuidedAction>()
            all.forEach { p ->
                newActions.add(
                    GuidedAction.Builder(ctx)
                        .id(p.id)
                        .icon(AvatarDrawables.forProfile(ctx, p))
                        .title(p.name)
                        .description(getString(R.string.profile_entry_description))
                        .build()
                )
            }
            newActions.add(
                GuidedAction.Builder(ctx)
                    .id(ACTION_CREATE)
                    .title(getString(R.string.profile_picker_create))
                    .description(getString(R.string.profile_picker_create_hint))
                    .build()
            )
            setActions(newActions)
        }
    }

    override fun onGuidedActionClicked(action: GuidedAction) {
        val id = action.id
        if (id == ACTION_CREATE) {
            GuidedStepSupportFragment.add(parentFragmentManager, CreateProfileFragment())
            return
        }
        // Seleccionar perfil existente.
        lifecycleScope.launch {
            val repo = App.container().profileRepository
            repo.activate(id)
            val owned = repo.ownedPlatforms(id)
            if (owned.isEmpty()) {
                GuidedStepSupportFragment.add(
                    parentFragmentManager,
                    OnboardPlatformsFragment.forProfile(id)
                )
            } else {
                (activity as? ProfilePickerActivity)?.openHome()
            }
        }
    }

    companion object {
        private const val ACTION_CREATE = 9_000L
    }
}
