package com.example.moneymate

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.example.moneymate.model.Transaction
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object BackupRestoreUtils {

    private val gson = Gson()

    fun backupData(context: Context, transactions: List<Transaction>, folderUri: Uri, onResult: (Boolean) -> Unit) {
        try {
            val json = gson.toJson(transactions)
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "MoneyMate_Backup_$timeStamp.json"

            val documentFile = DocumentFile.fromTreeUri(context, folderUri)
            val newFile = documentFile?.createFile("application/json", fileName)

            if (newFile != null) {
                val outputStream = context.contentResolver.openOutputStream(newFile.uri)
                outputStream?.use {
                    it.write(json.toByteArray())
                    it.flush()
                }
                onResult(true)
            } else {
                onResult(false)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            onResult(false)
        }
    }

    fun restoreData(context: Context, uri: Uri, onResult: (List<Transaction>?) -> Unit) {
        try {
            val inputStream = context.contentResolver.openInputStream(uri)
            val json = inputStream?.bufferedReader().use { it?.readText() }
            inputStream?.close()

            if (json != null) {
                val type = object : TypeToken<List<Transaction>>() {}.type
                val transactions: List<Transaction> = gson.fromJson(json, type) ?: emptyList()
                onResult(transactions)
            } else {
                onResult(null)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            onResult(null)
        }
    }
}