package ru.vsu.cs.schedule.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Streaming
import retrofit2.http.Url

/**
 * Публичное API Яндекс.Диска (ключ не нужен).
 * Документация: https://yandex.ru/dev/disk-api/doc/ru/reference/public
 */
interface YandexDiskApi {

    @GET("https://www.cs.vsu.ru/rasp/")
    suspend fun officialPage(): ResponseBody

    /** Запрос №1: метаданные публичного файла — имя, дата изменения, md5 и ссылка на скачивание. */
    @GET("v1/disk/public/resources")
    suspend fun getPublicResource(@Query("public_key") publicKey: String): PublicResourceDto

    /** Запрос №2: скачивание самого файла по ссылке из ответа первого запроса. */
    @Streaming
    @GET
    suspend fun download(@Url fileUrl: String): ResponseBody

    companion object {
        const val BASE_URL = "https://cloud-api.yandex.net/"
    }
}

@Serializable
data class PublicResourceDto(
    @SerialName("name") val name: String,
    @SerialName("modified") val modified: String? = null,
    @SerialName("md5") val md5: String? = null,
    @SerialName("size") val size: Long? = null,
    @SerialName("file") val fileUrl: String? = null,
)
