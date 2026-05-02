package com.navy.canteen.utils

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream

object FileUtils {

    const val MENU_IMAGES_FOLDER = "menu_images"

    fun getFileNameFromUri(context: Context, uri: Uri): String? {
        var fileName: String? = null
        if (uri.scheme == "content") {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1) {
                        fileName = cursor.getString(nameIndex)
                    }
                }
            }
        }
        if (fileName == null) {
            fileName = uri.path
            val cut = fileName?.lastIndexOf('/') ?: -1
            if (cut != -1) {
                fileName = fileName?.substring(cut + 1)
            }
        }
        return fileName
    }

    fun saveImageFromUri(context: Context, uri: Uri): Uri? {
        val fileName = getFileNameFromUri(context, uri) ?: return null
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val imagesDir = File(context.filesDir, MENU_IMAGES_FOLDER)
            if (!imagesDir.exists()) {
                imagesDir.mkdirs()
            }
            val file = File(imagesDir, fileName)
            FileOutputStream(file).use { outputStream ->
                inputStream.use { it.copyTo(outputStream) }
            }
            Uri.fromFile(file)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun saveImageFromBytes(context: Context, bytes: ByteArray, fileName: String): Uri? {
        return try {
            val imagesDir = File(context.filesDir, MENU_IMAGES_FOLDER)
            if (!imagesDir.exists()) {
                imagesDir.mkdirs()
            }
            val file = File(imagesDir, fileName)
            file.writeBytes(bytes)
            Uri.fromFile(file)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun getImageUri(context: Context, fileName: String): Uri? {
        val imagesDir = File(context.filesDir, MENU_IMAGES_FOLDER)
        val imageFile = File(imagesDir, fileName)
        return if (imageFile.exists()) {
            Uri.fromFile(imageFile)
        } else {
            null
        }
    }
}
