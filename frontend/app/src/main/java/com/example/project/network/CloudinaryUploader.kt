package com.example.project.network

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

object CloudinaryUploader {
    private const val CLOUD_NAME = "dk5eig1ob"
    private const val UPLOAD_PRESET = "lostfoundpreset"
    private const val UPLOAD_URL = "https://api.cloudinary.com/v1_1/$CLOUD_NAME/image/upload"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun uploadImage(context: Context, imageUri: Uri): String? = withContext(Dispatchers.IO) {
        var tempFile: File? = null
        try {
            Log.d("APP_DEBUG", "Cloudinary: Starting upload for URI: $imageUri")

            tempFile = uriToOptimizedFile(context, imageUri)
            if (tempFile == null || !tempFile.exists()) {
                Log.e("APP_DEBUG", "Cloudinary: Failed to prepare image file from URI")
                return@withContext null
            }

            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(
                    "file",
                    tempFile.name,
                    tempFile.asRequestBody("image/jpeg".toMediaTypeOrNull())
                )
                .addFormDataPart("upload_preset", UPLOAD_PRESET)
                .build()

            val request = Request.Builder()
                .url(UPLOAD_URL)
                .post(requestBody)
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string()

            if (response.isSuccessful && responseBody != null) {
                val json = JSONObject(responseBody)
                val secureUrl = json.getString("secure_url")
                Log.d("APP_DEBUG", "Cloudinary: Upload Success! URL: $secureUrl")
                return@withContext secureUrl
            } else {
                Log.e("APP_DEBUG", "Cloudinary: Upload Failed. Code: ${response.code}, Body: $responseBody")
                return@withContext null
            }
        } catch (e: Exception) {
            Log.e("APP_DEBUG", "Cloudinary: Exception during upload", e)
            return@withContext null
        } finally {
            try {
                tempFile?.delete()
            } catch (_: Exception) {}
        }
    }

    private fun uriToOptimizedFile(context: Context, uri: Uri): File? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val originalBitmap = BitmapFactory.decodeStream(inputStream)
            inputStream.close()

            if (originalBitmap == null) {
                // If decoding fails, fall back to direct raw copy
                return uriToDirectFile(context, uri)
            }

            // Downscale to max 1600px dimension to prevent out-of-memory and upload timeouts
            val maxDimension = 1600
            val width = originalBitmap.width
            val height = originalBitmap.height
            val finalBitmap = if (width > maxDimension || height > maxDimension) {
                val ratio = width.toFloat() / height.toFloat()
                val targetWidth: Int
                val targetHeight: Int
                if (ratio > 1) {
                    targetWidth = maxDimension
                    targetHeight = (maxDimension / ratio).toInt().coerceAtLeast(1)
                } else {
                    targetHeight = maxDimension
                    targetWidth = (maxDimension * ratio).toInt().coerceAtLeast(1)
                }
                Bitmap.createScaledBitmap(originalBitmap, targetWidth, targetHeight, true)
            } else {
                originalBitmap
            }

            val file = File(context.cacheDir, "upload_optimized_${System.currentTimeMillis()}.jpg")
            val outputStream = FileOutputStream(file)
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, 82, outputStream)
            outputStream.flush()
            outputStream.close()
            file
        } catch (e: Exception) {
            Log.e("APP_DEBUG", "Cloudinary: Optimization failed, falling back to direct copy", e)
            uriToDirectFile(context, uri)
        }
    }

    private fun uriToDirectFile(context: Context, uri: Uri): File? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val file = File(context.cacheDir, "upload_raw_${System.currentTimeMillis()}.jpg")
            val outputStream = FileOutputStream(file)
            inputStream.copyTo(outputStream)
            inputStream.close()
            outputStream.close()
            file
        } catch (e: Exception) {
            Log.e("APP_DEBUG", "Cloudinary: Direct copy failed", e)
            null
        }
    }
}
