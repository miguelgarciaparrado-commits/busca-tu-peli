package com.buscatupeli.app.ui

import androidx.leanback.widget.AbstractDetailsDescriptionPresenter

class DetailsDescriptionPresenter : AbstractDetailsDescriptionPresenter() {
    override fun onBindDescription(vh: ViewHolder, item: Any) {
        val d = item as DetailItem
        vh.title.text = d.title
        vh.subtitle.text = d.subtitle
        vh.body.text = d.description
    }
}
