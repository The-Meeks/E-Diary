package com.example.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class Quote(
    val text: String,
    val author: String
)

object GeminiQuoteService {
    private const val TAG = "GeminiQuoteService"
    private const val MODEL_NAME = "gemini-3.5-flash"

    // High quality offline fallback quotes
    private val OFFLINE_QUOTES = listOf(
        Quote("What you do today can improve all your tomorrows.", "Ralph Marston"),
        Quote("The only journey is the journey within.", "Rainer Maria Rilke"),
        Quote("Write it on your heart that every day is the best day in the year.", "Ralph Waldo Emerson"),
        Quote("The secret of getting ahead is getting started.", "Mark Twain"),
        Quote("An unexamined life is not worth living.", "Socrates"),
        Quote("Act as if what you do makes a difference. It does.", "William James"),
        Quote("Happiness is not something ready-made. It comes from your own actions.", "Dalai Lama"),
        Quote("Keep your face always toward the sunshine—and shadows will fall behind you.", "Walt Whitman"),
        Quote("The best way to predict the future is to create it.", "Abraham Lincoln"),
        Quote("You do not find a happy life. You make it.", "Camilla Eyring Kimball"),
        Quote("Quiet the mind and the soul will speak.", "Ma Jaya Sati Bhagavati"),
        Quote("Your mind is a garden. Your thoughts are the seeds. You can grow flowers or weeds.", "Unknown"),
        Quote("No matter what people tell you, words and ideas can change the world.", "Robin Williams"),
        Quote("The only limit to our realization of tomorrow will be our doubts of today.", "Franklin D. Roosevelt"),
        Quote("We do not remember days, we remember moments.", "Cesare Pavese"),
        Quote("Be yourself; everyone else is already taken.", "Oscar Wilde"),
        Quote("To live is the rarest thing in the world. Most people exist, that is all.", "Oscar Wilde"),
        Quote("In the middle of difficulty lies opportunity.", "Albert Einstein"),
        Quote("The power of imagination makes us infinite.", "John Muir"),
        Quote("Do what you can, with what you have, where you are.", "Theodore Roosevelt")
    )

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    fun getRandomOfflineQuote(): Quote {
        return OFFLINE_QUOTES.random()
    }

    suspend fun getDailyQuote(apiKey: String, userName: String): Quote = withContext(Dispatchers.IO) {
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.d(TAG, "No valid API key provided. Using offline fallback quote.")
            return@withContext getRandomOfflineQuote()
        }

        try {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL_NAME:generateContent?key=$apiKey"
            
            val prompt = """
                Generate a single short, deeply inspiring and thought-provoking daily quote for a personal e-diary dashboard. 
                The user's name is $userName. Make it highly relevant to journaling, self-reflection, mindfulness, or daily goal planning.
                
                Respond ONLY in a clean, strict JSON format with exactly two keys: "text" (the quote text) and "author" (the author name, or 'Unknown' or 'AI Companion' if fitting). 
                Do not include any markdown backticks, explanations, or leading/trailing text. Return ONLY the JSON object.
                Example format: {"text": "Your quote here.", "author": "Author Name"}
            """.trimIndent()

            val partsArray = JSONArray().put(JSONObject().put("text", prompt))
            val contentObject = JSONObject().put("parts", partsArray)
            val contentsArray = JSONArray().put(contentObject)
            val requestBodyJson = JSONObject().put("contents", contentsArray)

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val body = requestBodyJson.toString().toRequestBody(mediaType)

            val request = Request.Builder()
                .url(url)
                .post(body)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.e(TAG, "Gemini API error response code: ${response.code}")
                    return@withContext getRandomOfflineQuote()
                }

                val responseBody = response.body?.string() ?: return@withContext getRandomOfflineQuote()
                Log.d(TAG, "Gemini API response: $responseBody")

                val jsonResponse = JSONObject(responseBody)
                val candidates = jsonResponse.getJSONArray("candidates")
                val firstCandidate = candidates.getJSONObject(0)
                val textResponse = firstCandidate.getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")

                // Try to parse the text response as JSON
                // Sometimes the model returns markdown backticks, clean them
                val cleanedText = textResponse.trim()
                    .removePrefix("```json")
                    .removePrefix("```")
                    .removeSuffix("```")
                    .trim()

                val quoteJson = JSONObject(cleanedText)
                val text = quoteJson.getString("text")
                val author = quoteJson.getString("author")

                return@withContext Quote(text, author)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching quote from Gemini: ${e.message}", e)
            return@withContext getRandomOfflineQuote()
        }
    }
}
