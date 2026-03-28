package com.example.facetosheet.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.facetosheet.data.AppDatabase
import com.example.facetosheet.data.Attendance
import com.example.facetosheet.data.Student
import com.example.facetosheet.ml.FaceClassifier
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

class AttendanceViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val studentDao = db.studentDao()
    private val attendanceDao = db.attendanceDao()
    private val faceClassifier = FaceClassifier(application)

    val allStudents = studentDao.getAllStudents()
    val allAttendance = attendanceDao.getAllAttendance()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    private val _recognitionStatus = MutableStateFlow<String>(
        if (faceClassifier.isInitialized) "Ready to scan" else "Error: Model file missing!"
    )
    val recognitionStatus: StateFlow<String> = _recognitionStatus

    fun registerStudent(name: String, studentId: String, branch: String, faceBitmap: Bitmap) {
        if (!faceClassifier.isInitialized) {
            _message.value = "Error: Face model not loaded"
            return
        }
        viewModelScope.launch {
            _isProcessing.value = true
            try {
                val newEmbedding = faceClassifier.getEmbedding(faceBitmap)
                
                val existingStudents = studentDao.getAllStudents().first()
                var duplicateFound: Student? = null
                
                for (student in existingStudents) {
                    val similarity = faceClassifier.calculateCosineSimilarity(newEmbedding, student.faceEmbedding)
                    if (similarity > 0.75f) {
                        duplicateFound = student
                        break
                    }
                }
                
                if (duplicateFound != null) {
                    _message.value = "Duplicate: Already registered as ${duplicateFound.name}"
                } else {
                    val studentWithId = studentDao.getStudentById(studentId)
                    if (studentWithId != null) {
                        _message.value = "Error: Student ID already exists"
                    } else {
                        val student = Student(name = name, studentId = studentId, branch = branch, faceEmbedding = newEmbedding)
                        studentDao.insertStudent(student)
                        _message.value = "Student $name enrolled successfully!"
                    }
                }
            } catch (e: Exception) {
                _message.value = "Enrollment error"
            } finally {
                _isProcessing.value = false
            }
        }
    }

    fun deleteStudent(student: Student) {
        viewModelScope.launch {
            studentDao.deleteStudent(student)
            _message.value = "Student ${student.name} removed"
        }
    }

    fun recognizeAndMarkAttendance(faceBitmap: Bitmap) {
        if (_isProcessing.value || !faceClassifier.isInitialized) return
        
        viewModelScope.launch {
            _isProcessing.value = true
            try {
                val currentEmbedding = faceClassifier.getEmbedding(faceBitmap)
                val students = studentDao.getAllStudents().first()
                
                var bestMatch: Student? = null
                var maxSimilarity = -1f 

                for (student in students) {
                    val similarity = faceClassifier.calculateCosineSimilarity(currentEmbedding, student.faceEmbedding)
                    if (similarity > maxSimilarity) {
                        maxSimilarity = similarity
                        bestMatch = student
                    }
                }

                if (bestMatch != null && maxSimilarity > 0.75f) {
                    val calendar = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val startOfDay = calendar.timeInMillis
                    
                    val todayAttendance = attendanceDao.getAttendanceForStudentSince(bestMatch.studentId, startOfDay)
                    
                    if (todayAttendance.isEmpty()) {
                        _recognitionStatus.value = "Verified: ${bestMatch.name} (${bestMatch.branch})"
                        attendanceDao.insertAttendance(Attendance(studentId = bestMatch.studentId, studentName = bestMatch.name))
                        _message.value = "Attendance Logged: ${bestMatch.name}"
                    } else {
                        _recognitionStatus.value = "Already Marked: ${bestMatch.name}"
                    }
                } else {
                    _recognitionStatus.value = "Unknown / Adjust Position"
                }
            } catch (e: Exception) {
                _recognitionStatus.value = "Recognition Error"
            } finally {
                delay(3000)
                _recognitionStatus.value = "Ready to scan"
                _isProcessing.value = false
            }
        }
    }

    fun clearMessage() {
        _message.value = null
    }

    override fun onCleared() {
        super.onCleared()
        faceClassifier.close()
    }
}
