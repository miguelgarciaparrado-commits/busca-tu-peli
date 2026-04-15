package com.buscatupeli.app

import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import com.buscatupeli.app.ui.DetailsFragment

class DetailsActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_details)
        if (savedInstanceState == null) {
            val fragment = DetailsFragment().apply {
                arguments = Bundle().apply {
                    putInt(EXTRA_ID, intent.getIntExtra(EXTRA_ID, 0))
                    putString(EXTRA_MEDIA_TYPE, intent.getStringExtra(EXTRA_MEDIA_TYPE))
                    putString(EXTRA_TITLE, intent.getStringExtra(EXTRA_TITLE))
                    putString(EXTRA_OVERVIEW, intent.getStringExtra(EXTRA_OVERVIEW))
                    putString(EXTRA_POSTER, intent.getStringExtra(EXTRA_POSTER))
                    putString(EXTRA_BACKDROP, intent.getStringExtra(EXTRA_BACKDROP))
                    intent.getIntArrayExtra(EXTRA_GENRE_IDS)?.let {
                        putIntArray(EXTRA_GENRE_IDS, it)
                    }
                    putString(EXTRA_ORIG_LANG, intent.getStringExtra(EXTRA_ORIG_LANG))
                }
            }
            supportFragmentManager.beginTransaction()
                .replace(R.id.details_fragment, fragment)
                .commit()
        }
    }

    companion object {
        const val EXTRA_ID = "extra_id"
        const val EXTRA_MEDIA_TYPE = "extra_media_type"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_OVERVIEW = "extra_overview"
        const val EXTRA_POSTER = "extra_poster"
        const val EXTRA_BACKDROP = "extra_backdrop"
        const val EXTRA_GENRE_IDS = "extra_genre_ids"
        const val EXTRA_ORIG_LANG = "extra_orig_lang"
    }
}
