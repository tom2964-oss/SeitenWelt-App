package com.example.data.repository

import android.util.Log
import com.example.data.model.LottoDateUtils
import com.example.data.model.LottoDrawResult
import com.example.data.model.LottoEvaluator
import com.example.data.model.LottoGameType
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET

data class LottoHessenDrawDto(
    @Json(name = "Datum") val datum: String? = null,
    @Json(name = "Ziehung") val ziehung: String? = null,
    @Json(name = "Superzahl") val superzahl: Int? = null,
    @Json(name = "Zahl") val zahl: List<Int>? = null,
    @Json(name = "Eurozahl") val eurozahl: List<Int>? = null,
    @Json(name = "Spiel77") val spiel77: String? = null,
    @Json(name = "Super6") val super6: String? = null
)

data class LottoAddonDrawDto(
    @Json(name = "Datum") val datum: String? = null,
    @Json(name = "Ziehung") val ziehung: String? = null,
    @Json(name = "Zahl") val zahl: Any? = null,
    @Json(name = "Gewinnzahl") val gewinnzahl: Any? = null,
    @Json(name = "Nummer") val nummer: Any? = null
)

data class FetchedLottoDraw(
    val gameType: LottoGameType,
    val drawResult: LottoDrawResult,
    val drawDate: String,
    val drawDateIso: String,
    val drawDay: String
) {
    fun formattedSummaryLabel(): String {
        val parts = listOf(drawDay.trim(), drawDate.trim()).filter { it.isNotEmpty() }
        return parts.joinToString(", ").ifEmpty { "Aktuelle Ziehung" }
    }
}

interface LottoDrawApiService {
    @GET("spielinformationen/gewinnzahlen/lotto")
    suspend fun getLotto6aus49Draw(): LottoHessenDrawDto

    @GET("spielinformationen/gewinnzahlen/eurojackpot")
    suspend fun getEurojackpotDraw(): LottoHessenDrawDto

    @GET("spielinformationen/gewinnzahlen/spiel77")
    suspend fun getSpiel77Draw(): LottoAddonDrawDto

    @GET("spielinformationen/gewinnzahlen/super6")
    suspend fun getSuper6Draw(): LottoAddonDrawDto
}

class LottoDrawRepository(
    private val apiServiceOverride: LottoDrawApiService? = null
) {
    private val resolvedApiService: LottoDrawApiService? by lazy {
        apiServiceOverride ?: try {
            createDefaultApiService()
        } catch (t: Throwable) {
            Log.w(TAG, "LottoDrawApiService konnte nicht initialisiert werden", t)
            null
        }
    }

    suspend fun fetchLatestDraw(gameType: LottoGameType): Result<FetchedLottoDraw> =
        withContext(Dispatchers.IO) {
            try {
                val apiService = resolvedApiService
                    ?: return@withContext Result.failure(IllegalStateException("Ziehungs-Dienst nicht verfügbar."))

                supervisorScope {
                    when (gameType) {
                        LottoGameType.LOTTO_6AUS49 -> {
                            val mainDeferred = async { apiService.getLotto6aus49Draw() }
                            val s77Deferred = async {
                                try {
                                    extractAddonDigits(apiService.getSpiel77Draw(), LottoEvaluator.LOSNUMMER_MAX_LENGTH)
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Throwable) {
                                    ""
                                }
                            }
                            val s6Deferred = async {
                                try {
                                    extractAddonDigits(apiService.getSuper6Draw(), LottoEvaluator.SUPER6_DIGITS)
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Throwable) {
                                    ""
                                }
                            }
                            val dto = mainDeferred.await()
                            val spiel77Digits = dto.spiel77?.filter { it.isDigit() }
                                ?.takeLast(LottoEvaluator.LOSNUMMER_MAX_LENGTH)
                                .orEmpty()
                                .ifBlank { s77Deferred.await() }
                            val super6Digits = dto.super6?.filter { it.isDigit() }
                                ?.takeLast(LottoEvaluator.SUPER6_DIGITS)
                                .orEmpty()
                                .ifBlank { s6Deferred.await() }

                            parseDrawDto(
                                dto = dto.copy(spiel77 = spiel77Digits, super6 = super6Digits),
                                gameType = gameType
                            )
                        }
                        LottoGameType.EUROJACKPOT -> {
                            val dto = apiService.getEurojackpotDraw()
                            parseDrawDto(dto, gameType)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                Log.w(TAG, "Lotto draw HTTP error ${e.code()}", e)
                Result.failure(Exception("Ziehungsdaten konnten nicht geladen werden (HTTP ${e.code()})."))
            } catch (t: Throwable) {
                Log.w(TAG, "Lotto draw fetch failed", t)
                Result.failure(if (t is Exception) t else Exception(t))
            }
        }

    companion object {
        private const val TAG = "LottoDrawRepo"
        private const val BASE_URL = "https://services.lotto-hessen.de/"

        internal fun extractAddonDigits(dto: LottoAddonDrawDto, expectedLength: Int): String {
            return try {
                val candidates = listOf(dto.zahl, dto.gewinnzahl, dto.nummer)
                for (raw in candidates) {
                    val digits = when (raw) {
                        is String -> raw.filter { it.isDigit() }
                        is Number -> raw.toLong().toString().padStart(expectedLength, '0')
                        is List<*> -> raw.joinToString("") { item ->
                            item?.toString()?.filter { it.isDigit() }.orEmpty()
                        }
                        else -> ""
                    }
                    if (digits.length >= expectedLength) {
                        return digits.takeLast(expectedLength)
                    }
                }
                ""
            } catch (_: Throwable) {
                ""
            }
        }

        fun parseDrawDto(dto: LottoHessenDrawDto, gameType: LottoGameType): Result<FetchedLottoDraw> {
            return try {
                val mainNumbers = LottoEvaluator.normalizeRow(dto.zahl.orEmpty(), gameType)
                if (mainNumbers.size != gameType.mainCount) {
                    return Result.failure(IllegalStateException("Unvollständige Gewinnzahlen empfangen."))
                }

                val superzahl = if (gameType == LottoGameType.LOTTO_6AUS49) {
                    dto.superzahl?.takeIf { it in LottoEvaluator.SUPERZAHL_MIN..LottoEvaluator.SUPERZAHL_MAX }
                } else {
                    null
                }

                val eurozahlen = if (gameType == LottoGameType.EUROJACKPOT) {
                    LottoEvaluator.normalizeEurozahlen(dto.eurozahl.orEmpty())
                } else {
                    emptyList()
                }
                if (gameType == LottoGameType.EUROJACKPOT && eurozahlen.size != gameType.euroCount) {
                    return Result.failure(IllegalStateException("Unvollständige Eurozahlen empfangen."))
                }

                val rawDate = dto.datum.orEmpty().trim()
                val isoDate = LottoDateUtils.parseGermanOrIsoToIso(rawDate)
                    .ifBlank { LottoDateUtils.todayIso() }
                val displayDate = rawDate.ifBlank { LottoDateUtils.isoToGermanDisplay(isoDate) }

                val s77 = if (gameType == LottoGameType.LOTTO_6AUS49) {
                    dto.spiel77.orEmpty().filter { it.isDigit() }.takeLast(LottoEvaluator.LOSNUMMER_MAX_LENGTH)
                        .takeIf { it.length == LottoEvaluator.LOSNUMMER_MAX_LENGTH }.orEmpty()
                } else {
                    ""
                }
                val s6 = if (gameType == LottoGameType.LOTTO_6AUS49) {
                    dto.super6.orEmpty().filter { it.isDigit() }.takeLast(LottoEvaluator.SUPER6_DIGITS)
                        .takeIf { it.length == LottoEvaluator.SUPER6_DIGITS }.orEmpty()
                } else {
                    ""
                }

                Result.success(
                    FetchedLottoDraw(
                        gameType = gameType,
                        drawResult = LottoDrawResult(
                            winningNumbers = mainNumbers,
                            superzahl = superzahl,
                            winningEurozahlen = eurozahlen,
                            spiel77Number = s77,
                            super6Number = s6,
                            drawDateIso = isoDate,
                            drawDateDisplay = displayDate
                        ),
                        drawDate = displayDate,
                        drawDateIso = isoDate,
                        drawDay = dto.ziehung.orEmpty().trim()
                    )
                )
            } catch (t: Throwable) {
                Result.failure(if (t is Exception) t else Exception(t))
            }
        }

        private fun createDefaultApiService(): LottoDrawApiService {
            val client = OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .build()

            val moshi = Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(LottoDrawApiService::class.java)
        }
    }
}
