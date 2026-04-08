package com.example.androidgk.data.storage

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object LocalImageStorage {
    private const val PRODUCT_IMAGE_DIR = "product_images"
    private const val USER_IMAGE_DIR = "user_images"

    fun saveProductImage(context: Context, sourceUri: Uri): Result<String> {
        return try {
            val imageDir = File(context.filesDir, PRODUCT_IMAGE_DIR)
            if (!imageDir.exists()) {
                imageDir.mkdirs()
            }

            val imageFile = File(imageDir, "product_${UUID.randomUUID()}.jpg")

            context.contentResolver.openInputStream(sourceUri).use { input ->
                if (input == null) {
                    return Result.failure(IllegalStateException("Cannot open selected image"))
                }
                FileOutputStream(imageFile).use { output ->
                    input.copyTo(output)
                }
            }

            Result.success(Uri.fromFile(imageFile).toString())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun saveUserImage(context: Context, sourceUri: Uri): Result<String> {
        return try {
            val imageDir = File(context.filesDir, USER_IMAGE_DIR)
            if (!imageDir.exists()) {
                imageDir.mkdirs()
            }

            val imageFile = File(imageDir, "user_${UUID.randomUUID()}.jpg")

            context.contentResolver.openInputStream(sourceUri).use { input ->
                if (input == null) {
                    return Result.failure(IllegalStateException("Cannot open selected image"))
                }
                FileOutputStream(imageFile).use { output ->
                    input.copyTo(output)
                }
            }

            Result.success(Uri.fromFile(imageFile).toString())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun deleteLocalImage(imagePath: String) {
        if (!imagePath.startsWith("file://")) {
            return
        }

        val file = File(Uri.parse(imagePath).path ?: return)
        if (file.exists()) {
            file.delete()
        }
    }
}