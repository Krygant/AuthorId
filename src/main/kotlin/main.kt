package ru.netology.coroutines

import Author
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.logging.HttpLoggingInterceptor
import ru.netology.coroutines.dto.Comment
import ru.netology.coroutines.dto.Post
import ru.netology.coroutines.dto.PostWithAuthorsAndComments
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

private val gson = Gson()
private val BASE_URL = "http://127.0.0.1:9999"
private val client = OkHttpClient.Builder()
    .addInterceptor(HttpLoggingInterceptor(::println).apply {
        level = HttpLoggingInterceptor.Level.BODY
    })
    .connectTimeout(30, TimeUnit.SECONDS)
    .build()

fun main() {
    runBlocking {
        val result = loadPostsWithAuthorsAndComments(client)
        println(result)
    }
}

suspend fun loadPostsWithAuthorsAndComments(client: OkHttpClient): List<PostWithAuthorsAndComments> {
    val posts = getPosts(client)

    return posts.map { post ->
        val author = getAuthor(client, post.authorId)

        // Опционально получаем комментарии и их авторов
        val comments = getComments(client, post.id)
        val commentAuthors = comments.mapNotNull { comment ->
            try {
                val authorForComment = getAuthor(client, comment.authorId)
                Pair(comment.id, authorForComment)
            } catch (e: Exception) {
                null
            }
        }.toMap()

        PostWithAuthorsAndComments(
            post = post,
            author = author,
            comments = comments,
            commentAuthors = commentAuthors
        )
    }
}

suspend fun OkHttpClient.apiCall(url: String): Response {
    return suspendCoroutine { continuation ->
        Request.Builder()
            .url(url)
            .build()
            .let(::newCall)
            .enqueue(object : Callback {
                override fun onResponse(call: Call, response: Response) {
                    continuation.resume(response)
                }

                override fun onFailure(call: Call, e: IOException) {
                    continuation.resumeWithException(e)
                }
            })
    }
}

suspend fun <T> makeRequest(url: String, client: OkHttpClient, typeToken: TypeToken<T>): T =
    withContext(Dispatchers.IO) {
        client.apiCall(url)
            .let { response ->
                if (!response.isSuccessful) {
                    response.close()
                    throw RuntimeException(response.message)
                }
                val body = response.body ?: throw RuntimeException("response body is null")
                gson.fromJson(body.string(), typeToken.type)
            }
    }

suspend fun getPosts(client: OkHttpClient): List<Post> =
    makeRequest("$BASE_URL/api/slow/posts", client, object : TypeToken<List<Post>>() {})

// Новый метод для загрузки списка авторов
suspend fun getAuthor(client: OkHttpClient, id: Long): Author =
    makeRequest("$BASE_URL/api/authors/$id", client, object : TypeToken<Author>() {})

// Метод получения комментариев теперь принимает пост ID
suspend fun getComments(client: OkHttpClient, postId: Long): List<Comment> =
    makeRequest("$BASE_URL/api/slow/posts/$postId/comments", client, object : TypeToken<List<Comment>>() {})

