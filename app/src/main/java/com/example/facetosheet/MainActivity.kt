@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.facetosheet

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.facetosheet.data.Student
import com.example.facetosheet.ml.FaceAnalyzer
import com.example.facetosheet.ui.AttendanceViewModel
import com.example.facetosheet.ui.theme.FaceToSheetTheme
import com.example.facetosheet.util.ExcelExporter
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {
    private val viewModel: AttendanceViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FaceToSheetTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen(viewModel)
                }
            }
        }
    }
}

@Composable
fun MainScreen(viewModel: AttendanceViewModel) {
    val context = LocalContext.current
    var showInfoDialog by remember { mutableStateOf(false) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            hasCameraPermission = granted
        }
    )

    LaunchedEffect(key1 = true) {
        if (!hasCameraPermission) {
            launcher.launch(Manifest.permission.CAMERA)
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = { 
                    Column {
                        Text("ATTENDANCE PRO", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        Text("Face Recognition System", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                actions = {
                    IconButton(onClick = { showInfoDialog = true }) {
                        Icon(Icons.Default.Info, contentDescription = "App Info")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                tonalElevation = 8.dp,
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                listOf(
                    Triple(0, Icons.Default.QrCodeScanner, "Scanner"),
                    Triple(1, Icons.Default.PersonAdd, "Enroll"),
                    Triple(2, Icons.Default.Groups, "Students"),
                    Triple(3, Icons.AutoMirrored.Filled.List, "Reports")
                ).forEach { (index, icon, label) ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontWeight = FontWeight.Medium) },
                        alwaysShowLabel = false
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300))
                },
                label = "ScreenTransition"
            ) { targetTab ->
                if (hasCameraPermission) {
                    when (targetTab) {
                        0 -> ScannerScreen(viewModel)
                        1 -> RegistrationScreen(viewModel)
                        2 -> StudentListScreen(viewModel)
                        3 -> AttendanceLogScreen(viewModel)
                    }
                } else {
                    PermissionWarning()
                }
            }
        }

        if (showInfoDialog) {
            AlertDialog(
                onDismissRequest = { showInfoDialog = false },
                title = { Text("About Attendance Pro", fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text("This is a professional AI-powered attendance system that uses high-accuracy face recognition to mark students.")
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("• Seamless Enrollment\n• Duplicate Prevention\n• Export reports to Excel\n• Instant Face Verification", style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(24.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Developed by Harish patel",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showInfoDialog = false }) { Text("Got it") }
                },
                shape = RoundedCornerShape(28.dp)
            )
        }
    }

    val message by viewModel.message.collectAsStateWithLifecycle()
    LaunchedEffect(message) {
        message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearMessage()
        }
    }
}

@Composable
fun PermissionWarning() {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.Error, contentDescription = null, modifier = Modifier.size(80.dp), tint = MaterialTheme.colorScheme.error)
        Spacer(modifier = Modifier.height(24.dp))
        Text("Camera access is mandatory for face recognition.", textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
fun ScannerScreen(viewModel: AttendanceViewModel) {
    val recognitionStatus by viewModel.recognitionStatus.collectAsStateWithLifecycle()
    val isVerified = recognitionStatus.contains("Verified") || recognitionStatus.contains("Already")
    
    Box(modifier = Modifier.fillMaxSize()) {
        CameraPreview(onFaceDetected = { bitmap ->
            viewModel.recognizeAndMarkAttendance(bitmap)
        })

        // Glassmorphism Overlay
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.4f)),
                    startY = 300f
                )
            )
        ) {
            val infiniteTransition = rememberInfiniteTransition(label = "scan")
            val scanY by infiniteTransition.animateFloat(
                initialValue = 0.2f,
                targetValue = 0.8f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2000, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "scanLine"
            )

            if (!isVerified) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.8f)
                        .height(2.dp)
                        .align(Alignment.Center)
                        .offset(y = (-150).dp + (300 * scanY).dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, Color.Cyan, Color.Transparent)
                            )
                        )
                )
            }

            Box(
                modifier = Modifier
                    .size(280.dp)
                    .border(
                        BorderStroke(2.dp, if (isVerified) Color.Green else Color.White.copy(alpha = 0.6f)),
                        RoundedCornerShape(40.dp)
                    )
                    .align(Alignment.Center)
            )
            
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 48.dp)
                    .padding(horizontal = 24.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                tonalElevation = 8.dp,
                shadowElevation = 12.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (isVerified) Icons.Default.CheckCircle else Icons.Default.Face,
                        contentDescription = null,
                        tint = if (isVerified) Color(0xFF2E7D32) else MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = recognitionStatus,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun RegistrationScreen(viewModel: AttendanceViewModel) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var studentId by remember { mutableStateOf("") }
    var branch by remember { mutableStateOf("") }
    var isCameraActive by remember { mutableStateOf(false) }
    var capturedFace by remember { mutableStateOf<Bitmap?>(null) }
    val isProcessing by viewModel.isProcessing.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()

    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        if (!isCameraActive && capturedFace == null) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    modifier = Modifier.size(120.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.padding(32.dp).size(64.dp), tint = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.height(32.dp))
                Text("New Enrollment", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Register a student with face recognition", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
                
                Spacer(modifier = Modifier.height(48.dp))
                
                Button(
                    onClick = { isCameraActive = true },
                    modifier = Modifier.fillMaxWidth().height(64.dp),
                    shape = RoundedCornerShape(20.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Start Face Capture", style = MaterialTheme.typography.titleMedium)
                }
            }
        } else if (isCameraActive) {
            Box(modifier = Modifier.fillMaxSize().padding(vertical = 24.dp).clip(RoundedCornerShape(32.dp))) {
                CameraPreview(onFaceDetected = { 
                    capturedFace = it
                    isCameraActive = false 
                })
                
                Box(modifier = Modifier.fillMaxSize().border(8.dp, MaterialTheme.colorScheme.background, RoundedCornerShape(32.dp)))
                
                Surface(
                    modifier = Modifier.align(Alignment.TopCenter).padding(24.dp),
                    shape = CircleShape,
                    color = Color.Black.copy(0.6f)
                ) {
                    Text("Hold still for portrait...", modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp), color = Color.White)
                }
            }
        } else if (capturedFace != null) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(scrollState).padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    modifier = Modifier.size(180.dp).shadow(12.dp, RoundedCornerShape(32.dp)),
                    shape = RoundedCornerShape(32.dp),
                    border = BorderStroke(4.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Image(bitmap = capturedFace!!.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop)
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("Full Name") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = studentId, onValueChange = { studentId = it },
                    label = { Text("Student ID / Roll No") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null) },
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = branch, onValueChange = { branch = it },
                    label = { Text("Branch (e.g. CSE, IT)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    leadingIcon = { Icon(Icons.Default.Business, contentDescription = null) },
                    singleLine = true
                )
                
                Spacer(modifier = Modifier.height(32.dp))
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    OutlinedButton(
                        onClick = { capturedFace = null; isCameraActive = true },
                        modifier = Modifier.weight(1f).height(56.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Retake")
                    }
                    Button(
                        onClick = {
                            if (name.isNotBlank() && studentId.isNotBlank() && branch.isNotBlank()) {
                                viewModel.registerStudent(name, studentId, branch, capturedFace!!)
                                name = ""
                                studentId = ""
                                branch = ""
                                capturedFace = null
                            } else {
                                Toast.makeText(context, "Please fill all fields", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f).height(56.dp),
                        enabled = !isProcessing,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        if (isProcessing) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
                        else Text("Complete")
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun CameraPreview(onFaceDetected: (Bitmap) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }

    AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val imageAnalyzer = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also {
                        it.setAnalyzer(Executors.newSingleThreadExecutor(), FaceAnalyzer(onFaceDetected))
                    }
                try {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_FRONT_CAMERA, preview, imageAnalyzer)
                } catch (e: Exception) { e.printStackTrace() }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
fun StudentListScreen(viewModel: AttendanceViewModel) {
    val students by viewModel.allStudents.collectAsState(initial = emptyList())
    if (students.isEmpty()) {
        EmptyState(Icons.Default.GroupOff, "No students enrolled yet")
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(students) { student ->
                StudentListItem(student, onDelete = { viewModel.deleteStudent(student) })
            }
        }
    }
}

@Composable
fun StudentListItem(student: Student, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        ListItem(
            headlineContent = { Text(student.name, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp) },
            supportingContent = { Text("ID: ${student.studentId} • ${student.branch}", color = MaterialTheme.colorScheme.outline) },
            leadingContent = {
                Surface(
                    modifier = Modifier.size(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(student.name.take(1).uppercase(), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
            },
            trailingContent = {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f))
                }
            }
        )
    }
}

@Composable
fun AttendanceLogScreen(viewModel: AttendanceViewModel) {
    val context = LocalContext.current
    val logs by viewModel.allAttendance.collectAsState(initial = emptyList())
    
    Box(modifier = Modifier.fillMaxSize()) {
        if (logs.isEmpty()) {
            EmptyState(Icons.Default.History, "No attendance recorded")
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 100.dp)
            ) {
                items(logs) { entry ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                    ) {
                        ListItem(
                            headlineContent = { Text(entry.studentName, fontWeight = FontWeight.Bold) },
                            supportingContent = {
                                val sdf = SimpleDateFormat("hh:mm a • MMM dd, yyyy", Locale.getDefault())
                                Text(sdf.format(Date(entry.timestamp)))
                            },
                            leadingContent = { 
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(32.dp)) 
                            }
                        )
                    }
                }
            }
        }
        
        ExtendedFloatingActionButton(
            onClick = { ExcelExporter.exportAttendanceToExcel(context, logs) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp),
            icon = { Icon(Icons.Default.FileDownload, contentDescription = null) },
            text = { Text("Export Reports") },
            containerColor = MaterialTheme.colorScheme.primary,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
fun EmptyState(icon: ImageVector, text: String) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(120.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.padding(32.dp), tint = MaterialTheme.colorScheme.outline)
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.outline)
    }
}
