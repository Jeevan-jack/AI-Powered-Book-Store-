package com.jeevan.aibookstore

import android.net.Uri

data class PdfModel(
    val name: String,
    val uri: Uri,
    val size: String,
    val date: String
)