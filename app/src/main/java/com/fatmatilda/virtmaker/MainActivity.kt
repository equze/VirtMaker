package com.fatmatilda.virtmaker

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.ColorMatrix as AndroidColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RectF
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.widget.Toast
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.math.roundToInt
import kotlin.math.atan2
import kotlin.math.PI
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Slider
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.heightIn
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val Background = Color(0xFF0A0A0C)
private val Surface = Color(0xFF151519)
private val SurfaceRaised = Color(0xFF1D1D23)
private val TextPrimary = Color(0xFFF4F1F3)
private val TextMuted = Color(0xFF969198)
private val Accent = Color(0xFFF3A0BD)
private val AccentDeep = Color(0xFFDB789E)

private enum class AppScreen {
    HOME,
    CREATE_OPTIONS,
    SOURCES,
    PHOTO_ACTIONS,
    EDITOR,
    GALLERY
}

private enum class PickerMode { IMPORT, REPLACE }

private enum class ExportQuality(val label: String, val maxDimension: Int, val jpegQuality: Int) {
    P480("480p", 854, 80),
    P720("720p", 1280, 84),
    P1080("1080p", 1920, 89),
    K2("2K", 2560, 92),
    K4("4K", 3840, 95)
}

private enum class OverlayFont(
    val label: String,
    val androidFamily: String,
    val composeFamily: FontFamily,
    val weight: FontWeight
) {
    ROBOTO_THIN("Roboto Thin", "sans-serif-thin", FontFamily.SansSerif, FontWeight.Thin),
    ROBOTO_LIGHT("Roboto Light", "sans-serif-light", FontFamily.SansSerif, FontWeight.Light),
    ROBOTO("Roboto", "sans-serif", FontFamily.SansSerif, FontWeight.Normal),
    ROBOTO_MEDIUM("Roboto Medium", "sans-serif-medium", FontFamily.SansSerif, FontWeight.Medium),
    ROBOTO_BOLD("Roboto Bold", "sans-serif", FontFamily.SansSerif, FontWeight.Bold),
    ROBOTO_BLACK("Roboto Black", "sans-serif-black", FontFamily.SansSerif, FontWeight.Black),
    ROBOTO_CONDENSED_LIGHT("Roboto Condensed Light", "sans-serif-condensed-light", FontFamily.SansSerif, FontWeight.Light),
    ROBOTO_CONDENSED("Roboto Condensed", "sans-serif-condensed", FontFamily.SansSerif, FontWeight.Normal),
    ROBOTO_CONDENSED_MEDIUM("Roboto Condensed Medium", "sans-serif-condensed", FontFamily.SansSerif, FontWeight.Medium),
    SANS_SERIF("Sans Serif", "sans-serif", FontFamily.SansSerif, FontWeight.Normal),
    SANS_SERIF_SMALL_CAPS("Sans Serif Small Caps", "sans-serif-smallcaps", FontFamily.SansSerif, FontWeight.Normal),
    SERIF("Serif", "serif", FontFamily.Serif, FontWeight.Normal),
    SERIF_MONOSPACE("Serif Monospace", "serif-monospace", FontFamily.Serif, FontWeight.Normal),
    MONOSPACE("Monospace", "monospace", FontFamily.Monospace, FontWeight.Normal),
    CASUAL("Casual", "casual", FontFamily.SansSerif, FontWeight.Normal),
    CURSIVE("Cursive", "cursive", FontFamily.Serif, FontWeight.Normal)
}

private enum class TextColorTarget(val label: String) {
    TEXT("Цвет текста"),
    OUTLINE("Цвет обводки"),
    SHADOW("Цвет тени"),
    FRAME("Цвет рамки")
}

private data class TextOverlaySettings(
    val text: String = "",
    val sizeSp: Float = 23f,
    val rotationDegrees: Float = 0f,
    val scale: Float = 1f,
    val offsetXFraction: Float = 0f,
    val offsetYFraction: Float = 0f,
    val font: OverlayFont = OverlayFont.ROBOTO_LIGHT,
    val colorArgb: Int = android.graphics.Color.WHITE,
    val underline: Boolean = false,
    val bold: Boolean = false,
    val monospace: Boolean = false,
    val strikeThrough: Boolean = false,
    val italic: Boolean = false,
    val outlineWidth: Float = 0.7f,
    val outlineColorArgb: Int = android.graphics.Color.BLACK,
    val shadowBlur: Float = 3.5f,
    val shadowOffsetX: Float = 0.5f,
    val shadowOffsetY: Float = 1.7f,
    val shadowColorArgb: Int = android.graphics.Color.argb(210, 0, 0, 0),
    val frameWidth: Float = 0f,
    val framePadding: Float = 8f,
    val frameRadius: Float = 10f,
    val frameColorArgb: Int = android.graphics.Color.WHITE
)

private data class ExportRequest(
    val fileName: String,
    val quality: ExportQuality,
    val grayscaleStrength: Int,
    val textOverlay: TextOverlaySettings
)

private const val CREATED_PHOTOS_KEY = "created_photo_uris"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(10, 10, 12)
        window.navigationBarColor = android.graphics.Color.rgb(10, 10, 12)
        setContent {
            VirtMakerTheme {
                VirtMakerApp()
            }
        }
    }
}

@Composable
private fun VirtMakerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent,
            onPrimary = Background,
            secondary = AccentDeep,
            background = Background,
            onBackground = TextPrimary,
            surface = Surface,
            onSurface = TextPrimary,
            surfaceVariant = SurfaceRaised,
            onSurfaceVariant = TextMuted
        ),
        content = content
    )
}

@Composable
private fun VirtMakerApp() {
    val context = LocalContext.current
    var screen by remember { mutableStateOf(AppScreen.HOME) }
    var pickerMode by remember { mutableStateOf(PickerMode.IMPORT) }
    var importedPhotoUris by remember { mutableStateOf(loadImportedPhotoUris(context)) }
    var createdPhotoUris by remember { mutableStateOf(loadCreatedPhotoUris(context)) }
    var selectedSourceUri by remember { mutableStateOf<String?>(null) }
    var editorPhotoUri by remember { mutableStateOf<String?>(null) }
    var editorReturnScreen by remember { mutableStateOf(AppScreen.PHOTO_ACTIONS) }
    var pendingExportRequest by remember { mutableStateOf<ExportRequest?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { pickedUri ->
        if (pickedUri != null) {
            val newUri = pickedUri.toString()
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    pickedUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }

            when (pickerMode) {
                PickerMode.IMPORT -> {
                    importedPhotoUris = (importedPhotoUris + newUri)
                        .distinct()
                        .takeLast(AppConfig.MAX_IMPORTED_PHOTOS)
                    saveImportedPhotoUris(context, importedPhotoUris)
                    selectedSourceUri = newUri
                }

                PickerMode.REPLACE -> {
                    val oldUri = selectedSourceUri
                    val updated = if (oldUri != null && importedPhotoUris.contains(oldUri)) {
                        importedPhotoUris.map { if (it == oldUri) newUri else it }
                    } else {
                        importedPhotoUris + newUri
                    }
                    importedPhotoUris = updated.distinct().takeLast(AppConfig.MAX_IMPORTED_PHOTOS)
                    saveImportedPhotoUris(context, importedPhotoUris)
                    if (oldUri != null && oldUri != newUri) {
                        runCatching {
                            context.contentResolver.releasePersistableUriPermission(
                                Uri.parse(oldUri),
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                            )
                        }
                    }
                    selectedSourceUri = newUri
                }
            }
            screen = AppScreen.PHOTO_ACTIONS
        }
    }

    val launchImport = {
        pickerMode = PickerMode.IMPORT
        imagePicker.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val launchReplace = {
        pickerMode = PickerMode.REPLACE
        imagePicker.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val completeExport: (ExportRequest) -> Unit = { request ->
        runCatching {
            exportPhotoToDownloads(
                context,
                editorPhotoUri ?: error("No photo selected"),
                request.fileName,
                request.quality,
                request.grayscaleStrength,
                request.textOverlay
            )
            createdPhotoUris = loadCreatedPhotoUris(context)
            screen = AppScreen.GALLERY
            Toast.makeText(context, "Фото сохранено в Загрузки и добавлено в галерею VirtMaker", Toast.LENGTH_LONG).show()
        }.onFailure { error ->
            Toast.makeText(context, "Не удалось экспортировать фото: ${error.message ?: "ошибка"}", Toast.LENGTH_LONG).show()
        }
    }

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val request = pendingExportRequest
        pendingExportRequest = null
        if (granted && request != null) {
            completeExport(request)
        } else if (request != null) {
            Toast.makeText(context, "Для сохранения в Загрузки нужно разрешение на файлы", Toast.LENGTH_LONG).show()
        }
    }

    val requestExport: (ExportRequest) -> Unit = { request ->
        if (
            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingExportRequest = request
            storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            completeExport(request)
        }
    }

    val openTelegram: () -> Unit = {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(AppConfig.TELEGRAM_URL))
            )
        }.onFailure {
            Toast.makeText(context, "Не удалось открыть Telegram", Toast.LENGTH_SHORT).show()
        }
    }

    BackHandler(enabled = screen != AppScreen.HOME) {
        screen = when (screen) {
            AppScreen.CREATE_OPTIONS -> AppScreen.HOME
            AppScreen.SOURCES -> AppScreen.CREATE_OPTIONS
            AppScreen.PHOTO_ACTIONS -> AppScreen.SOURCES
            AppScreen.EDITOR -> editorReturnScreen
            AppScreen.GALLERY -> AppScreen.HOME
            AppScreen.HOME -> AppScreen.HOME
        }
    }

    when (screen) {
        AppScreen.HOME -> HomeScreen(
            galleryCount = createdPhotoUris.size,
            onCreatePhoto = { screen = AppScreen.CREATE_OPTIONS },
            onOpenGallery = { screen = AppScreen.GALLERY },
            onOpenTelegram = openTelegram
        )

        AppScreen.CREATE_OPTIONS -> CreateOptionsScreen(
            onBack = { screen = AppScreen.HOME },
            onChooseSources = { screen = AppScreen.SOURCES },
            onImportFromPhone = launchImport
        )

        AppScreen.SOURCES -> SourcesScreen(
            photoUris = importedPhotoUris,
            onBack = { screen = AppScreen.CREATE_OPTIONS },
            onImport = launchImport,
            onSelectPhoto = { uri ->
                selectedSourceUri = uri
                screen = AppScreen.PHOTO_ACTIONS
            }
        )

        AppScreen.PHOTO_ACTIONS -> selectedSourceUri?.let { uri ->
            ImportedPhotoActionsScreen(
                photoUri = uri,
                onBack = { screen = AppScreen.SOURCES },
                onDelete = {
                    importedPhotoUris = importedPhotoUris.filterNot { it == uri }
                    saveImportedPhotoUris(context, importedPhotoUris)
                    runCatching {
                        context.contentResolver.releasePersistableUriPermission(
                            Uri.parse(uri),
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                    selectedSourceUri = null
                    screen = AppScreen.SOURCES
                    Toast.makeText(context, "Фото удалено из исходников", Toast.LENGTH_SHORT).show()
                },
                onReplace = launchReplace,
                onEdit = {
                    editorPhotoUri = uri
                    editorReturnScreen = AppScreen.PHOTO_ACTIONS
                    screen = AppScreen.EDITOR
                }
            )
        } ?: run {
            screen = AppScreen.SOURCES
        }

        AppScreen.EDITOR -> editorPhotoUri?.let { uri ->
            PhotoEditorScreen(
                photoUri = uri,
                onBack = { screen = editorReturnScreen },
                onExport = { fileName, quality, textOverlay, grayscaleStrength ->
                    requestExport(ExportRequest(fileName, quality, grayscaleStrength, textOverlay))
                }
            )
        } ?: run {
            screen = AppScreen.SOURCES
        }

        AppScreen.GALLERY -> GalleryScreen(
            photoUris = createdPhotoUris,
            onBack = { screen = AppScreen.HOME },
            onSelectPhoto = { uri ->
                editorPhotoUri = uri
                editorReturnScreen = AppScreen.GALLERY
                screen = AppScreen.EDITOR
            }
        )
    }
}

@Composable
private fun HomeScreen(
    galleryCount: Int,
    onCreatePhoto: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenTelegram: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp)
            .padding(top = 28.dp, bottom = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "VirtMaker",
                color = TextPrimary,
                fontSize = 42.sp,
                lineHeight = 46.sp,
                letterSpacing = (-1.8).sp,
                fontWeight = FontWeight.Black
            )
        }

        Spacer(Modifier.height(24.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Surface)
                .border(1.dp, Color(0xFF29272E), RoundedCornerShape(20.dp))
                .padding(18.dp)
        ) {
            Text(
                "VIRT PHOTO STUDIO",
                color = Accent,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.5.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "VirtMaker — приложение для создания фотографий в вирт-стиле.",
                color = TextMuted,
                fontSize = 14.sp,
                lineHeight = 21.sp
            )
        }

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = onCreatePhoto,
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            shape = RoundedCornerShape(17.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Accent,
                contentColor = Background
            )
        ) {
            Icon(
                Icons.Outlined.AddPhotoAlternate,
                contentDescription = null,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                "СОЗДАТЬ ФОТО",
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.1.sp
            )
            Spacer(Modifier.weight(1f))
            Icon(
                Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(Modifier.height(10.dp))

        Button(
            onClick = onOpenGallery,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(17.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SurfaceRaised,
                contentColor = TextPrimary
            )
        ) {
            Icon(Icons.Outlined.Collections, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(9.dp))
            Text(
                "ГАЛЕРЕЯ",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp
            )
            Spacer(Modifier.width(7.dp))
            Text(
                "· $galleryCount",
                color = Accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(8.dp))
        TextButton(
            onClick = onOpenTelegram,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_telegram_logo),
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                "TELEGRAM",
                color = TextPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp
            )
        }
        Spacer(Modifier.weight(1f))
        TextButton(
            onClick = onOpenTelegram,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
        ) {
            Text(
                "Жирная Матильда",
                color = TextMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.1.sp
            )
        }
        Text(
            text = "v${BuildConfig.VERSION_NAME}",
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF626067),
            fontSize = 9.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CreateOptionsScreen(
    onBack: () -> Unit,
    onChooseSources: () -> Unit,
    onImportFromPhone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp, bottom = 24.dp)
    ) {
        ScreenHeader(
            title = "СОЗДАТЬ ФОТО",
            subtitle = "Выбери, откуда начать",
            onBack = onBack
        )
        Spacer(Modifier.height(28.dp))
        OptionButton(
            title = "ВЫБРАТЬ ИЗ ИСХОДНИКОВ",
            subtitle = "Твои импортированные фотографии",
            onClick = onChooseSources,
            primary = false
        )
        Spacer(Modifier.height(12.dp))
        OptionButton(
            title = "ИМПОРТИРОВАТЬ С ТЕЛЕФОНА",
            subtitle = "Загрузить фотографию из галереи",
            onClick = onImportFromPhone,
            primary = false
        )
        Spacer(Modifier.weight(1f))
        Text(
            "Выбранное фото откроется в редакторе, где его можно будет экспортировать.",
            color = TextMuted,
            fontSize = 11.sp,
            lineHeight = 17.sp
        )
    }
}

@Composable
private fun SourcesScreen(
    photoUris: List<String>,
    onBack: () -> Unit,
    onImport: () -> Unit,
    onSelectPhoto: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp, bottom = 20.dp)
    ) {
        ScreenHeader(
            title = "ИСХОДНИКИ",
            subtitle = "Твои фотографии для работы",
            onBack = onBack
        )
        Spacer(Modifier.height(22.dp))
        if (photoUris.isEmpty()) {
            Text(
                text = "Исходников пока нет",
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                color = TextMuted,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                textAlign = TextAlign.Center
            )
        } else {
            OptionButton(
                title = "ИМПОРТИРОВАТЬ С ТЕЛЕФОНА",
                subtitle = "Добавить новое исходное фото",
                onClick = onImport,
                primary = true
            )
            Spacer(Modifier.height(22.dp))
            SectionHeading("ТВОИ ФОТО", "${photoUris.size}")
            Spacer(Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                PhotoGrid(
                    photoUris = photoUris,
                    titlePrefix = "ИСХОДНИК",
                    onPhotoClick = onSelectPhoto
                )
            }
        }
    }
}

@Composable
private fun ImportedPhotoActionsScreen(
    photoUri: String,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onReplace: () -> Unit,
    onEdit: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp, bottom = 20.dp)
    ) {
        ScreenHeader(
            title = "ИСХОДНОЕ ФОТО",
            subtitle = "Выбери действие",
            onBack = onBack
        )
        Spacer(Modifier.height(18.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Surface),
            contentAlignment = Alignment.Center
        ) {
            ImportedPhotoArtwork(
                uriString = photoUri,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onDelete,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(15.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SurfaceRaised,
                contentColor = TextPrimary
            )
        ) {
            Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("УДАЛИТЬ", fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
        }
        Spacer(Modifier.height(9.dp))
        Button(
            onClick = onReplace,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(15.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SurfaceRaised,
                contentColor = TextPrimary
            )
        ) {
            Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("ЗАМЕНИТЬ", fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
        }
        Spacer(Modifier.height(9.dp))
        Button(
            onClick = onEdit,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(15.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Accent,
                contentColor = Background
            )
        ) {
            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("РЕДАКТИРОВАТЬ", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp)
        }
    }
}

@Composable
private fun PhotoEditorScreen(
    photoUri: String,
    onBack: () -> Unit,
    onExport: (String, ExportQuality, TextOverlaySettings, Int) -> Unit
) {
    var showExportDialog by remember(photoUri) { mutableStateOf(false) }
    var showTextInput by remember(photoUri) { mutableStateOf(false) }
    var showFontPicker by remember(photoUri) { mutableStateOf(false) }
    var showColorPicker by remember(photoUri) { mutableStateOf(false) }
    var showAdvancedSettings by remember(photoUri) { mutableStateOf(false) }
    var colorTarget by remember(photoUri) { mutableStateOf(TextColorTarget.TEXT) }
    var fileName by remember(photoUri) { mutableStateOf("VirtMaker_photo") }
    var selectedQuality by remember(photoUri) { mutableStateOf(ExportQuality.P1080) }
    var grayscaleStrength by remember(photoUri) { mutableStateOf(0f) }
    var textOverlay by remember(photoUri) { mutableStateOf(TextOverlaySettings()) }
    var pickerHue by remember(photoUri) { mutableStateOf(0f) }
    var pickerSaturation by remember(photoUri) { mutableStateOf(0.82f) }
    var pickerBrightness by remember(photoUri) { mutableStateOf(1f) }
    val textFocusRequester = remember(photoUri) { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(showTextInput) {
        if (showTextInput) {
            textFocusRequester.requestFocus()
            keyboardController?.show()
        } else {
            keyboardController?.hide()
        }
    }

    LaunchedEffect(showColorPicker, colorTarget) {
        if (showColorPicker) {
            val currentColor = when (colorTarget) {
                TextColorTarget.TEXT -> textOverlay.colorArgb
                TextColorTarget.OUTLINE -> textOverlay.outlineColorArgb
                TextColorTarget.SHADOW -> textOverlay.shadowColorArgb
                TextColorTarget.FRAME -> textOverlay.frameColorArgb
            }
            val hsv = FloatArray(3)
            android.graphics.Color.colorToHSV(currentColor, hsv)
            pickerHue = hsv[0]
            pickerSaturation = hsv[1]
            pickerBrightness = hsv[2]
        }
    }

    fun applyPickerColor() {
        val color = android.graphics.Color.HSVToColor(
            floatArrayOf(pickerHue, pickerSaturation, pickerBrightness)
        )
        textOverlay = when (colorTarget) {
            TextColorTarget.TEXT -> textOverlay.copy(colorArgb = color)
            TextColorTarget.OUTLINE -> textOverlay.copy(outlineColorArgb = color)
            TextColorTarget.SHADOW -> textOverlay.copy(shadowColorArgb = color)
            TextColorTarget.FRAME -> textOverlay.copy(frameColorArgb = color)
        }
    }

    fun openColorPicker(target: TextColorTarget) {
        colorTarget = target
        showColorPicker = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp)
            .padding(top = 10.dp, bottom = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundIconButton(
                onClick = onBack,
                icon = {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Назад",
                        tint = TextPrimary
                    )
                }
            )
            Spacer(Modifier.width(10.dp))
            Text(
                "РЕДАКТОР",
                modifier = Modifier.weight(1f),
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.5.sp
            )
            Button(
                onClick = { showExportDialog = true },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Accent,
                    contentColor = Background
                )
            ) {
                Text("ЭКСПОРТ", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.7.sp)
            }
        }

        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Surface),
            contentAlignment = Alignment.Center
        ) {
            ImportedPhotoArtwork(
                uriString = photoUri,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
                grayscaleStrength = grayscaleStrength.roundToInt()
            )

            if (textOverlay.text.isNotBlank()) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    val canvasWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                    val canvasHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                    val textMaxWidth = maxWidth * 0.90f
                    val density = LocalDensity.current
                    val outlineStrokePx = with(density) { textOverlay.outlineWidth.dp.toPx() }
                    val shadowBlurPx = with(density) { textOverlay.shadowBlur.dp.toPx() }
                    val shadowOffsetXPx = with(density) { textOverlay.shadowOffsetX.dp.toPx() }
                    val shadowOffsetYPx = with(density) { textOverlay.shadowOffsetY.dp.toPx() }

                    val previewTextStyle = TextStyle(
                        color = Color(textOverlay.colorArgb),
                        fontSize = textOverlay.sizeSp.sp,
                        lineHeight = (textOverlay.sizeSp * 1.12f).sp,
                        fontFamily = if (textOverlay.monospace) FontFamily.Monospace else textOverlay.font.composeFamily,
                        fontWeight = if (textOverlay.bold) FontWeight.Bold else textOverlay.font.weight,
                        fontStyle = if (textOverlay.italic) FontStyle.Italic else FontStyle.Normal,
                        textDecoration = overlayTextDecoration(textOverlay),
                        textAlign = TextAlign.Center,
                        shadow = if (textOverlay.shadowBlur > 0f || textOverlay.shadowOffsetX != 0f || textOverlay.shadowOffsetY != 0f) {
                            Shadow(
                                color = Color(textOverlay.shadowColorArgb),
                                offset = Offset(shadowOffsetXPx, shadowOffsetYPx),
                                blurRadius = shadowBlurPx
                            )
                        } else {
                            null
                        }
                    )

                    Box(
                        modifier = Modifier
                            .widthIn(max = maxWidth * 0.92f)
                            .graphicsLayer {
                                translationX = textOverlay.offsetXFraction * canvasWidthPx
                                translationY = textOverlay.offsetYFraction * canvasHeightPx
                                scaleX = textOverlay.scale
                                scaleY = textOverlay.scale
                                rotationZ = textOverlay.rotationDegrees
                            }
                            .pointerInput(canvasWidthPx, canvasHeightPx) {
                                detectTransformGestures { _, pan, zoomChange, rotationChange ->
                                    textOverlay = textOverlay.copy(
                                        offsetXFraction = (textOverlay.offsetXFraction + pan.x / canvasWidthPx)
                                            .coerceIn(-0.48f, 0.48f),
                                        offsetYFraction = (textOverlay.offsetYFraction + pan.y / canvasHeightPx)
                                            .coerceIn(-0.48f, 0.48f),
                                        scale = (textOverlay.scale * zoomChange).coerceIn(0.35f, 4f),
                                        rotationDegrees = (textOverlay.rotationDegrees + rotationChange)
                                            .coerceIn(-180f, 180f)
                                    )
                                }
                            }
                            .then(
                                if (textOverlay.frameWidth > 0f) {
                                    Modifier
                                        .border(
                                            width = textOverlay.frameWidth.dp,
                                            color = Color(textOverlay.frameColorArgb),
                                            shape = RoundedCornerShape(textOverlay.frameRadius.dp)
                                        )
                                        .padding(textOverlay.framePadding.dp)
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        Box {
                            if (textOverlay.outlineWidth > 0f) {
                                Text(
                                    text = textOverlay.text,
                                    modifier = Modifier.widthIn(max = textMaxWidth),
                                    style = previewTextStyle.copy(
                                        color = Color(textOverlay.outlineColorArgb),
                                        shadow = null,
                                        drawStyle = Stroke(width = outlineStrokePx)
                                    )
                                )
                            }
                            Text(
                                text = textOverlay.text,
                                modifier = Modifier.widthIn(max = textMaxWidth),
                                style = previewTextStyle
                            )
                        }
                    }
                }
            } else {
                Text(
                    "Текст появится здесь",
                    color = TextMuted.copy(alpha = 0.72f),
                    fontSize = 12.sp
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 380.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Surface)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { showTextInput = true },
                    modifier = Modifier.weight(1f).height(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Accent,
                        contentColor = Background
                    )
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        if (textOverlay.text.isBlank()) "Создать текст" else "Изменить текст",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                if (textOverlay.text.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    TextButton(
                        onClick = { textOverlay = TextOverlaySettings() },
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text("УДАЛИТЬ", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (textOverlay.text.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextStyleToggle(
                        label = "Изменить шрифт · ${textOverlay.font.label}",
                        selected = false,
                        onClick = { showFontPicker = true }
                    )
                    TextStyleToggle(
                        label = "Изменить цвет",
                        selected = false,
                        onClick = { openColorPicker(TextColorTarget.TEXT) }
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextStyleToggle("Подч.", textOverlay.underline) {
                        textOverlay = textOverlay.copy(underline = !textOverlay.underline)
                    }
                    TextStyleToggle("Жирный", textOverlay.bold) {
                        textOverlay = textOverlay.copy(bold = !textOverlay.bold)
                    }
                    TextStyleToggle("Mono", textOverlay.monospace) {
                        textOverlay = textOverlay.copy(monospace = !textOverlay.monospace)
                    }
                    TextStyleToggle("Зачерк.", textOverlay.strikeThrough) {
                        textOverlay = textOverlay.copy(strikeThrough = !textOverlay.strikeThrough)
                    }
                    TextStyleToggle("Курсив", textOverlay.italic) {
                        textOverlay = textOverlay.copy(italic = !textOverlay.italic)
                    }
                }

                EditorSliderRow(
                    label = "РАЗМЕР",
                    value = textOverlay.sizeSp,
                    valueRange = 12f..56f,
                    suffix = " sp",
                    onValueChange = { textOverlay = textOverlay.copy(sizeSp = it) }
                )

                TextButton(
                    onClick = { showAdvancedSettings = !showAdvancedSettings },
                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 1.dp)
                ) {
                    Text(
                        if (showAdvancedSettings) "СКРЫТЬ ОБВОДКУ · ТЕНЬ · РАМКУ" else "ОБВОДКА · ТЕНЬ · РАМКА",
                        color = Accent,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.45.sp
                    )
                }

                if (showAdvancedSettings) {
                    Text("ОБВОДКА", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                    TextStyleToggle("Цвет обводки", false) { openColorPicker(TextColorTarget.OUTLINE) }
                    EditorSliderRow(
                        label = "ТОЛЩИНА",
                        value = textOverlay.outlineWidth,
                        valueRange = 0f..5f,
                        suffix = " dp",
                        onValueChange = { textOverlay = textOverlay.copy(outlineWidth = it) }
                    )

                    Text("ТЕНЬ", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                    TextStyleToggle("Цвет тени", false) { openColorPicker(TextColorTarget.SHADOW) }
                    EditorSliderRow(
                        label = "РАЗМЫТИЕ",
                        value = textOverlay.shadowBlur,
                        valueRange = 0f..24f,
                        suffix = " dp",
                        onValueChange = { textOverlay = textOverlay.copy(shadowBlur = it) }
                    )
                    EditorSliderRow(
                        label = "СДВИГ X",
                        value = textOverlay.shadowOffsetX,
                        valueRange = -20f..20f,
                        suffix = " dp",
                        onValueChange = { textOverlay = textOverlay.copy(shadowOffsetX = it) }
                    )
                    EditorSliderRow(
                        label = "СДВИГ Y",
                        value = textOverlay.shadowOffsetY,
                        valueRange = -20f..20f,
                        suffix = " dp",
                        onValueChange = { textOverlay = textOverlay.copy(shadowOffsetY = it) }
                    )

                    Text("РАМКА", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                    TextStyleToggle("Цвет рамки", false) { openColorPicker(TextColorTarget.FRAME) }
                    EditorSliderRow(
                        label = "ТОЛЩИНА",
                        value = textOverlay.frameWidth,
                        valueRange = 0f..8f,
                        suffix = " dp",
                        onValueChange = { textOverlay = textOverlay.copy(frameWidth = it) }
                    )
                    EditorSliderRow(
                        label = "ОТСТУП",
                        value = textOverlay.framePadding,
                        valueRange = 0f..28f,
                        suffix = " dp",
                        onValueChange = { textOverlay = textOverlay.copy(framePadding = it) }
                    )
                    EditorSliderRow(
                        label = "СКРУГЛЕНИЕ",
                        value = textOverlay.frameRadius,
                        valueRange = 0f..32f,
                        suffix = " dp",
                        onValueChange = { textOverlay = textOverlay.copy(frameRadius = it) }
                    )
                }
            }

            Text("ФИЛЬТРЫ", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextStyleToggle(
                    label = "ЧБ",
                    selected = grayscaleStrength > 0f,
                    onClick = {
                        grayscaleStrength = if (grayscaleStrength > 0f) 0f else 100f
                    }
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Чёрно-белый",
                    color = TextPrimary,
                    fontSize = 10.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${grayscaleStrength.roundToInt()}%",
                    color = Accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Slider(
                value = grayscaleStrength,
                onValueChange = { grayscaleStrength = it },
                valueRange = 0f..100f,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                if (textOverlay.text.isNotBlank()) {
                    "Перемещай, поворачивай и меняй масштаб двумя пальцами. Для клавиатуры используй «Изменить текст»."
                } else {
                    "Добавь надпись или выбери силу фильтра ЧБ от 0 до 100%."
                },
                color = TextMuted,
                fontSize = 8.sp,
                lineHeight = 11.sp
            )
        }
    }

    if (showTextInput) {
        AlertDialog(
            onDismissRequest = { showTextInput = false },
            title = {
                Text(
                    if (textOverlay.text.isBlank()) "СОЗДАТЬ ТЕКСТ" else "ИЗМЕНИТЬ ТЕКСТ",
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                )
            },
            text = {
                OutlinedTextField(
                    value = textOverlay.text,
                    onValueChange = { textOverlay = textOverlay.copy(text = it.take(500)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(textFocusRequester),
                    minLines = 2,
                    maxLines = 6,
                    label = { Text("Твой текст") },
                    placeholder = { Text("Напиши что-нибудь...") }
                )
            },
            confirmButton = {
                Button(
                    onClick = { showTextInput = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Accent,
                        contentColor = Background
                    )
                ) {
                    Text("ГОТОВО", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTextInput = false }) {
                    Text("ОТМЕНА", color = TextMuted)
                }
            },
            containerColor = Surface,
            titleContentColor = TextPrimary,
            textContentColor = TextMuted
        )
    }

    if (showFontPicker) {
        AlertDialog(
            onDismissRequest = { showFontPicker = false },
            title = {
                Text("ВЫБРАТЬ ШРИФТ", color = TextPrimary, fontWeight = FontWeight.ExtraBold)
            },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    OverlayFont.values().forEach { font ->
                        TextButton(
                            onClick = {
                                textOverlay = textOverlay.copy(font = font, monospace = false)
                                showFontPicker = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                font.label,
                                modifier = Modifier.fillMaxWidth(),
                                color = if (textOverlay.font == font && !textOverlay.monospace) Accent else TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = font.weight
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFontPicker = false }) { Text("ЗАКРЫТЬ", color = Accent) }
            },
            containerColor = Surface,
            titleContentColor = TextPrimary,
            textContentColor = TextMuted
        )
    }

    if (showColorPicker) {
        val pickerColor = when (colorTarget) {
            TextColorTarget.TEXT -> textOverlay.colorArgb
            TextColorTarget.OUTLINE -> textOverlay.outlineColorArgb
            TextColorTarget.SHADOW -> textOverlay.shadowColorArgb
            TextColorTarget.FRAME -> textOverlay.frameColorArgb
        }
        AlertDialog(
            onDismissRequest = { showColorPicker = false },
            title = {
                Text(colorTarget.label.uppercase(), color = TextPrimary, fontWeight = FontWeight.ExtraBold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ColorWheelPicker(
                        selectedColorArgb = pickerColor,
                        modifier = Modifier
                            .size(176.dp)
                            .align(Alignment.CenterHorizontally),
                        onColorSelected = { color ->
                            val hsv = FloatArray(3)
                            android.graphics.Color.colorToHSV(color, hsv)
                            pickerHue = hsv[0]
                            applyPickerColor()
                        }
                    )
                    Text(
                        String.format("#%06X", 0xFFFFFF and pickerColor),
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(pickerColor),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold
                    )
                    EditorSliderRow(
                        label = "НАСЫЩЕННОСТЬ",
                        value = pickerSaturation,
                        valueRange = 0f..1f,
                        suffix = "%",
                        onValueChange = {
                            pickerSaturation = it
                            applyPickerColor()
                        }
                    )
                    EditorSliderRow(
                        label = "ЯРКОСТЬ",
                        value = pickerBrightness,
                        valueRange = 0f..1f,
                        suffix = "%",
                        onValueChange = {
                            pickerBrightness = it
                            applyPickerColor()
                        }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showColorPicker = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Background)
                ) { Text("ГОТОВО", fontWeight = FontWeight.Bold) }
            },
            containerColor = Surface,
            titleContentColor = TextPrimary,
            textContentColor = TextMuted
        )
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = {
                Text(
                    "ЭКСПОРТ ФОТО",
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = fileName,
                        onValueChange = { fileName = it.take(80) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Название файла") }
                    )
                    Text(
                        "КАЧЕСТВО",
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        "Максимальная сторона изображения",
                        color = TextMuted,
                        fontSize = 10.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        ExportQuality.values().take(3).forEach { option ->
                            QualityOption(
                                option = option,
                                selected = selectedQuality == option,
                                modifier = Modifier.weight(1f),
                                onClick = { selectedQuality = option }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        ExportQuality.values().drop(3).forEach { option ->
                            QualityOption(
                                option = option,
                                selected = selectedQuality == option,
                                modifier = Modifier.weight(1f),
                                onClick = { selectedQuality = option }
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExportDialog = false
                        onExport(fileName, selectedQuality, textOverlay, grayscaleStrength.roundToInt())
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Accent,
                        contentColor = Background
                    )
                ) {
                    Text("ЭКСПОРТИРОВАТЬ", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("ОТМЕНА", color = TextMuted)
                }
            },
            containerColor = Surface,
            titleContentColor = TextPrimary,
            textContentColor = TextMuted
        )
    }
}
@Composable
private fun EditorSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    suffix: String,
    onValueChange: (Float) -> Unit
) {
    val displayValue = if (suffix == "%") (value * 100f).roundToInt() else value.roundToInt()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            modifier = Modifier.width(90.dp),
            color = TextMuted,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.weight(1f)
        )
        Text(
            "${displayValue}$suffix",
            modifier = Modifier.width(40.dp),
            color = Accent,
            fontSize = 9.sp,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun TextStyleToggle(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) Accent.copy(alpha = 0.2f) else SurfaceRaised),
        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = if (selected) Accent else TextPrimary,
            fontSize = 9.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
        )
    }
}

@Composable
private fun ColorWheelPicker(
    selectedColorArgb: Int,
    modifier: Modifier = Modifier.size(42.dp),
    onColorSelected: (Int) -> Unit
) {
    androidx.compose.foundation.Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { touch ->
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val angle = atan2(touch.y - center.y, touch.x - center.x)
                    val hue = ((angle * 180f / PI.toFloat()) + 360f) % 360f
                    val color = android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.82f, 1f))
                    onColorSelected(color)
                }
            }
    ) {
        val wheel = Brush.sweepGradient(
            listOf(
                Color.Red,
                Color.Yellow,
                Color.Green,
                Color.Cyan,
                Color.Blue,
                Color.Magenta,
                Color.Red
            )
        )
        drawCircle(
            brush = wheel,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = size.minDimension * 0.28f)
        )
        drawCircle(
            color = Color(selectedColorArgb),
            radius = size.minDimension * 0.22f
        )
        drawCircle(
            color = Color.White,
            radius = size.minDimension * 0.22f,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
        )
    }
}

private fun overlayTextDecoration(settings: TextOverlaySettings): TextDecoration {
    return when {
        settings.underline && settings.strikeThrough ->
            TextDecoration.combine(listOf(TextDecoration.Underline, TextDecoration.LineThrough))
        settings.underline -> TextDecoration.Underline
        settings.strikeThrough -> TextDecoration.LineThrough
        else -> TextDecoration.None
    }
}

@Composable
private fun QualityOption(
    option: ExportQuality,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Accent else SurfaceRaised)
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            option.label,
            color = if (selected) Background else TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun GalleryScreen(
    photoUris: List<String>,
    onBack: () -> Unit,
    onSelectPhoto: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp, bottom = 20.dp)
    ) {
        ScreenHeader(
            title = "ГАЛЕРЕЯ",
            subtitle = "${photoUris.size} экспортированных фото",
            onBack = onBack
        )
        Spacer(Modifier.height(14.dp))
        if (photoUris.isEmpty()) {
            EmptyState(
                icon = {
                    Icon(Icons.Outlined.Collections, contentDescription = null, tint = Accent, modifier = Modifier.size(32.dp))
                },
                title = "Галерея пока пуста",
                subtitle = "Экспортируй фотографии из редактора — они будут храниться здесь."
            )
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                PhotoGrid(
                    photoUris = photoUris,
                    titlePrefix = "VIRTMAKER",
                    onPhotoClick = onSelectPhoto,
                    showFileNames = true
                )
            }
        }
    }
}

@Composable
private fun ScreenHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RoundIconButton(
            onClick = onBack,
            icon = {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Назад",
                    tint = TextPrimary
                )
            }
        )
        Spacer(Modifier.width(14.dp))
        Column {
            Text(
                title,
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.35.sp
            )
            Text(subtitle, color = TextMuted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun OptionButton(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    primary: Boolean
) {
    val container = if (primary) Accent else SurfaceRaised
    val content = if (primary) Background else TextPrimary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(17.dp))
            .background(container)
            .clickable(onClick = onClick)
            .padding(horizontal = 17.dp, vertical = 17.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                color = content,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.45.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                subtitle,
                color = content.copy(alpha = if (primary) 0.72f else 0.62f),
                fontSize = 10.sp
            )
        }
        Icon(
            Icons.AutoMirrored.Outlined.ArrowForward,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun EmptyState(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(230.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Surface)
            .border(1.dp, Color(0xFF29272E), RoundedCornerShape(20.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            icon()
            Spacer(Modifier.height(12.dp))
            Text(
                title,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                subtitle,
                color = TextMuted,
                fontSize = 11.sp,
                lineHeight = 17.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SectionHeading(title: String, meta: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            color = TextPrimary,
            fontSize = 11.sp,
            letterSpacing = 1.2.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.weight(1f))
        Text(
            meta,
            color = Accent,
            fontSize = 9.sp,
            letterSpacing = 0.8.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun PhotoGrid(
    photoUris: List<String>,
    titlePrefix: String,
    onPhotoClick: (String) -> Unit,
    showFileNames: Boolean = false
) {
    val context = LocalContext.current
    photoUris.chunked(2).forEachIndexed { rowIndex, rowPhotos ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            rowPhotos.forEachIndexed { columnIndex, uri ->
                val displayTitle = remember(uri, showFileNames) {
                    if (showFileNames) savedPhotoDisplayName(context, uri)
                    else "$titlePrefix ${rowIndex * 2 + columnIndex + 1}"
                }
                PhotoGridTile(
                    uriString = uri,
                    title = displayTitle,
                    modifier = Modifier.weight(1f),
                    onClick = { onPhotoClick(uri) }
                )
            }
            if (rowPhotos.size == 1) Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun PhotoGridTile(
    uriString: String,
    title: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(17.dp))
            .background(Surface)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.82f)
                .background(SurfaceRaised)
        ) {
            ImportedPhotoArtwork(
                uriString = uriString,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            1f to Color(0x99000000)
                        )
                    )
            )
        }
        Text(
            title,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
            color = TextPrimary,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ImportedPhotoArtwork(
    uriString: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    grayscaleStrength: Int = 0
) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = uriString) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                decodeUriThumbnail(context, uriString)?.asImageBitmap()
            }.getOrNull()
        }
    }

    if (bitmap != null) {
        val saturation = 1f - (grayscaleStrength.coerceIn(0, 100) / 100f)
        val filterMatrix = remember(saturation) {
            ColorMatrix().apply { setToSaturation(saturation) }
        }
        Image(
            bitmap = bitmap!!,
            contentDescription = "Фотография",
            modifier = modifier,
            contentScale = contentScale,
            colorFilter = if (grayscaleStrength > 0) ColorFilter.colorMatrix(filterMatrix) else null
        )
    } else {
        Box(
            modifier = modifier.background(SurfaceRaised),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.Image, contentDescription = null, tint = TextMuted, modifier = Modifier.size(25.dp))
        }
    }
}

@Composable
private fun RoundIconButton(
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(SurfaceRaised)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        icon()
    }
}

private fun savedPhotoDisplayName(context: Context, uriString: String): String {
    val uri = Uri.parse(uriString)
    if (uri.scheme == "file") {
        return uri.lastPathSegment?.substringAfterLast('/') ?: "photo.jpg"
    }
    val name = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()
    return name?.takeIf { it.isNotBlank() }
        ?: uri.lastPathSegment?.substringAfterLast('/')
        ?: "VirtMaker_photo.jpg"
}

private fun loadImportedPhotoUris(context: Context): List<String> {
    return context
        .getSharedPreferences(AppConfig.PREFERENCES_NAME, Context.MODE_PRIVATE)
        .getStringSet(AppConfig.IMPORTED_PHOTOS_KEY, emptySet())
        .orEmpty()
        .sorted()
}

private fun saveImportedPhotoUris(context: Context, uris: List<String>) {
    context
        .getSharedPreferences(AppConfig.PREFERENCES_NAME, Context.MODE_PRIVATE)
        .edit()
        .putStringSet(AppConfig.IMPORTED_PHOTOS_KEY, uris.toSet())
        .apply()
}

private fun loadCreatedPhotoUris(context: Context): List<String> {
    val preferences = context.getSharedPreferences(AppConfig.PREFERENCES_NAME, Context.MODE_PRIVATE)
    val savedUris = preferences.getString(CREATED_PHOTOS_KEY, "")
        .orEmpty()
        .split('\n')
        .filter { it.isNotBlank() }
    val legacyDirectory = File(context.filesDir, "created_photos")
    val legacyUris = legacyDirectory.listFiles()
        ?.filter { it.isFile && it.length() > 0L }
        ?.sortedByDescending { it.lastModified() }
        ?.map { Uri.fromFile(it).toString() }
        .orEmpty()
    return (savedUris + legacyUris).distinct()
}

private fun saveCreatedPhotoUri(context: Context, uri: Uri) {
    val preferences = context.getSharedPreferences(AppConfig.PREFERENCES_NAME, Context.MODE_PRIVATE)
    val existing = preferences.getString(CREATED_PHOTOS_KEY, "")
        .orEmpty()
        .split('\n')
        .filter { it.isNotBlank() }
    val updated = (listOf(uri.toString()) + existing)
        .distinct()
        .take(500)
    preferences.edit().putString(CREATED_PHOTOS_KEY, updated.joinToString("\n")).apply()
}

private fun exportPhotoToDownloads(
    context: Context,
    sourceUriString: String,
    requestedName: String,
    quality: ExportQuality,
    grayscaleStrength: Int,
    textOverlay: TextOverlaySettings
): Uri {
    val sourceUri = Uri.parse(sourceUriString)
    val safeName = requestedName
        .trim()
        .replace(Regex("[\\\\/:*?\\\"<>|]"), "_")
        .trim('.')
        .let { raw ->
            when {
                raw.endsWith(".jpeg", ignoreCase = true) -> raw.dropLast(5)
                raw.endsWith(".jpg", ignoreCase = true) -> raw.dropLast(4)
                raw.endsWith(".png", ignoreCase = true) -> raw.dropLast(4)
                else -> raw
            }
        }
        .take(80)
        .ifBlank { "VirtMaker_photo" }

    val decodedBitmap = decodeBitmapForExport(context, sourceUri, quality.maxDimension)
    val bitmap = decodedBitmap.copy(Bitmap.Config.ARGB_8888, true) ?: decodedBitmap
    if (bitmap !== decodedBitmap) {
        if (grayscaleStrength > 0) {
            val filter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(
                    AndroidColorMatrix().apply {
                        setSaturation(1f - (grayscaleStrength.coerceIn(0, 100) / 100f))
                    }
                )
            }
            Canvas(bitmap).drawBitmap(decodedBitmap, 0f, 0f, filter)
        }
        decodedBitmap.recycle()
    }
    val resolver = context.contentResolver

    try {
        drawPhotoTextOverlay(bitmap, textOverlay)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "$safeName.jpg")
                put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/VirtMaker")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val destinationUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Не удалось создать файл в папке Загрузки")
            try {
                resolver.openOutputStream(destinationUri, "w")?.use { output ->
                    check(bitmap.compress(Bitmap.CompressFormat.JPEG, quality.jpegQuality, output)) {
                        "Не удалось записать изображение"
                    }
                    output.flush()
                } ?: error("Не удалось открыть файл для записи")
                val readyValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
                check(resolver.update(destinationUri, readyValues, null, null) >= 0) {
                    "Не удалось завершить сохранение файла"
                }
                saveCreatedPhotoUri(context, destinationUri)
                return destinationUri
            } catch (error: Exception) {
                resolver.delete(destinationUri, null, null)
                throw error
            }
        } else {
            @Suppress("DEPRECATION")
            val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val directory = File(downloads, "VirtMaker")
            check(directory.exists() || directory.mkdirs()) { "Не удалось создать папку Загрузки/VirtMaker" }
            val destination = File(directory, "$safeName.jpg")
            FileOutputStream(destination).use { output ->
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, quality.jpegQuality, output)) {
                    "Не удалось записать изображение"
                }
                output.flush()
            }
            MediaScannerConnection.scanFile(context, arrayOf(destination.absolutePath), arrayOf("image/jpeg"), null)
            val destinationUri = Uri.fromFile(destination)
            saveCreatedPhotoUri(context, destinationUri)
            return destinationUri
        }
    } finally {
        bitmap.recycle()
    }
}

private fun drawPhotoTextOverlay(bitmap: Bitmap, settings: TextOverlaySettings) {
    if (settings.text.isBlank()) return

    val canvas = Canvas(bitmap)
    val imageScale = minOf(bitmap.width, bitmap.height) / 360f * settings.scale
    val textSize = settings.sizeSp * imageScale
    val typefaceStyle = when {
        settings.bold && settings.italic -> Typeface.BOLD_ITALIC
        settings.bold -> Typeface.BOLD
        settings.italic -> Typeface.ITALIC
        else -> Typeface.NORMAL
    }
    val typefaceFamily = if (settings.monospace) "monospace" else settings.font.androidFamily
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        color = settings.colorArgb
        this.textSize = textSize
        typeface = Typeface.create(typefaceFamily, typefaceStyle)
        textAlign = Paint.Align.CENTER
        isUnderlineText = settings.underline
        isStrikeThruText = settings.strikeThrough
        style = Paint.Style.FILL
    }
    val lines = wrapTextForImage(settings.text, fillPaint, bitmap.width * 0.88f)
    if (lines.isEmpty()) return

    val metrics = fillPaint.fontMetrics
    val lineHeight = (metrics.descent - metrics.ascent) * 1.12f
    val totalHeight = lineHeight * lines.size
    val centerX = bitmap.width / 2f + settings.offsetXFraction * bitmap.width
    val centerY = bitmap.height / 2f + settings.offsetYFraction * bitmap.height
    val firstBaseline = centerY - totalHeight / 2f - metrics.ascent

    canvas.save()
    canvas.rotate(settings.rotationDegrees, centerX, centerY)

    val maxLineWidth = lines.maxOfOrNull { fillPaint.measureText(it) } ?: 0f
    val textTop = firstBaseline + metrics.ascent
    val textBottom = firstBaseline + (lines.size - 1) * lineHeight + metrics.descent

    if (settings.frameWidth > 0f) {
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = settings.frameColorArgb
            style = Paint.Style.STROKE
            strokeWidth = settings.frameWidth * imageScale
            strokeJoin = Paint.Join.ROUND
        }
        val pad = settings.framePadding * imageScale
        val radius = settings.frameRadius * imageScale
        canvas.drawRoundRect(
            RectF(
                centerX - maxLineWidth / 2f - pad,
                textTop - pad,
                centerX + maxLineWidth / 2f + pad,
                textBottom + pad
            ),
            radius,
            radius,
            framePaint
        )
    }

    val shadowPaint = Paint(fillPaint).apply {
        color = settings.colorArgb
        setShadowLayer(
            settings.shadowBlur * imageScale,
            settings.shadowOffsetX * imageScale,
            settings.shadowOffsetY * imageScale,
            settings.shadowColorArgb
        )
    }
    val outlinePaint = Paint(fillPaint).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeWidth = settings.outlineWidth * imageScale
        color = settings.outlineColorArgb
    }

    lines.forEachIndexed { index, line ->
        val baseline = firstBaseline + index * lineHeight
        if (settings.shadowBlur > 0f || settings.shadowOffsetX != 0f || settings.shadowOffsetY != 0f) {
            canvas.drawText(line, centerX, baseline, shadowPaint)
        }
        if (settings.outlineWidth > 0f) {
            canvas.drawText(line, centerX, baseline, outlinePaint)
        }
        canvas.drawText(line, centerX, baseline, fillPaint)
    }
    canvas.restore()
}
private fun wrapTextForImage(text: String, paint: Paint, maxWidth: Float): List<String> {
    val result = mutableListOf<String>()
    text.split('\n').forEach { paragraph ->
        val words = paragraph.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) {
            result.add("")
        } else {
            var current = ""
            words.forEach { word ->
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    current = candidate
                } else {
                    if (current.isNotEmpty()) result.add(current)
                    current = word
                }
            }
            if (current.isNotEmpty()) result.add(current)
        }
    }
    return result
}

private fun openImageInputStream(context: Context, uri: Uri): java.io.InputStream? {
    return when (uri.scheme) {
        "file" -> uri.path?.let { FileInputStream(File(it)) }
        else -> context.contentResolver.openInputStream(uri)
    }
}

private fun decodeBitmapForExport(context: Context, uri: Uri, maxDimension: Int): Bitmap {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    val boundsInput = openImageInputStream(context, uri)
        ?: error("Не удалось открыть исходное фото")
    // Bounds-only decoding returns null by design; check the dimensions instead.
    boundsInput.use { BitmapFactory.decodeStream(it, null, bounds) }
    check(bounds.outWidth > 0 && bounds.outHeight > 0) {
        "Не удалось прочитать размеры изображения или формат не поддерживается"
    }

    var sampleSize = 1
    while (maxOf(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > maxDimension * 2) {
        sampleSize *= 2
    }
    val options = BitmapFactory.Options().apply {
        inJustDecodeBounds = false
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val decodedInput = openImageInputStream(context, uri)
        ?: error("Не удалось повторно открыть исходное фото")
    val decoded = decodedInput.use { BitmapFactory.decodeStream(it, null, options) }
        ?: error("Не удалось декодировать исходное фото")
    val longestSide = maxOf(decoded.width, decoded.height)
    if (longestSide <= maxDimension) return decoded

    val scale = maxDimension.toFloat() / longestSide.toFloat()
    val width = (decoded.width * scale).roundToInt().coerceAtLeast(1)
    val height = (decoded.height * scale).roundToInt().coerceAtLeast(1)
    val resized = Bitmap.createScaledBitmap(decoded, width, height, true)
    if (resized !== decoded) decoded.recycle()
    return resized
}

private fun decodeUriThumbnail(context: Context, uriString: String): Bitmap? {
    val uri = Uri.parse(uriString)
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }

    var sampleSize = 1
    while (bounds.outWidth / sampleSize > 1000 || bounds.outHeight / sampleSize > 1400) {
        sampleSize *= 2
    }

    val options = BitmapFactory.Options().apply {
        inJustDecodeBounds = false
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.RGB_565
    }
    return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
}
