package com.adam.storageorganizer.data

data class Game(
    val id: String = "",
    val name: String = "",
    val status: String = "IN_STORAGE",
    val barcode: String = ""
)