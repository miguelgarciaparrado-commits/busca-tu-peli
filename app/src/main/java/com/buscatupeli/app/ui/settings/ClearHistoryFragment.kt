package com.buscatupeli.app.ui.settings

import android.os.Bundle
import androidx.leanback.app.GuidedStepSupportFragment
import androidx.leanback.widget.GuidanceStylist
import androidx.leanback.widget.GuidedAction
import androidx.lifecycle.lifecycleScope
import com.buscatupeli.app.App
import com.buscatupeli.app.R
import kotlinx.coroutines.launch

class ClearHistoryFragment : GuidedStepSupportFragment() {

    override fun onCreateGuidance(savedInstanceState: Bundle?): GuidanceStylist.Guidance =
        GuidanceStylist.Guidance(
            getString(R.string.clear_history_title),
            getString(R.string.clear_history_subtitle),
            getString(R.string.app_name),
            null
        )

    override fun onCreateActions(actions: MutableList<GuidedAction>, savedInstanceState: Bundle?) {
        actions.add(
            GuidedAction.Builder(requireContext())
                .id(ACTION_CONFIRM)
                .title(getString(R.string.clear_history_confirm))
                .build()
        )
        actions.add(
            GuidedAction.Builder(requireContext())
                .id(ACTION_CANCEL)
                .title(getString(R.string.cancel_label))
                .build()
        )
    }

    override fun onGuidedActionClicked(action: GuidedAction) {
        when (action.id) {
            ACTION_CONFIRM -> lifecycleScope.launch {
                val container = App.container()
                container.profileRepository.activeProfile()?.let { p ->
                    container.interactionRepository.clear(p.id)
                }
                (activity as? SettingsActivity)?.openHome()
            }
            ACTION_CANCEL -> (activity as? SettingsActivity)?.openHome()
        }
    }

    companion object {
        private const val ACTION_CONFIRM = 1L
        private const val ACTION_CANCEL = 2L
    }
}
