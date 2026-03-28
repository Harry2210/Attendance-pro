package com.example.facetosheet.util

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import com.example.facetosheet.data.Attendance
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.*

object ExcelExporter {
    fun exportAttendanceToExcel(context: Context, attendanceList: List<Attendance>) {
        val workbook = XSSFWorkbook()
        val sheet = workbook.createSheet("Attendance")
        
        // Create header row
        val headerRow = sheet.createRow(0)
        headerRow.createCell(0).setCellValue("Student ID")
        headerRow.createCell(1).setCellValue("Name")
        headerRow.createCell(2).setCellValue("Date")
        headerRow.createCell(3).setCellValue("Time")

        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

        attendanceList.forEachIndexed { index, attendance ->
            val row = sheet.createRow(index + 1)
            row.createCell(0).setCellValue(attendance.studentId)
            row.createCell(1).setCellValue(attendance.studentName)
            row.createCell(2).setCellValue(dateFormat.format(Date(attendance.timestamp)))
            row.createCell(3).setCellValue(timeFormat.format(Date(attendance.timestamp)))
        }

        val fileName = "Attendance_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())}.xlsx"

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { outputStream ->
                        workbook.write(outputStream)
                    }
                    Toast.makeText(context, "Saved to Downloads folder", Toast.LENGTH_LONG).show()
                } else {
                    throw Exception("Failed to create MediaStore entry")
                }
            } else {
                val downloadDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!downloadDir.exists()) downloadDir.mkdirs()
                val file = File(downloadDir, fileName)
                FileOutputStream(file).use { outputStream ->
                    workbook.write(outputStream)
                }
                Toast.makeText(context, "Saved to: ${file.absolutePath}", Toast.LENGTH_LONG).show()
            }
            workbook.close()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
