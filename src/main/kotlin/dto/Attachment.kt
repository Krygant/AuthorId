package ru.netology.coroutines.dto

enum class AttachmentType {
    IMAGE,
    VIDEO,
    AUDIO,
    DOCUMENT
}

data class Attachment(
    val url: String,
    val description: String,
    val type: AttachmentType,
)

