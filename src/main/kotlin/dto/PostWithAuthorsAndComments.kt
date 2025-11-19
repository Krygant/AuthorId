package ru.netology.coroutines.dto

import Author

data class PostWithAuthorsAndComments(
    val post: Post,
    val author: Author?,
    val comments: List<Comment>? = emptyList(),
    val commentAuthors: Map<Long, Author?> = emptyMap()
)

