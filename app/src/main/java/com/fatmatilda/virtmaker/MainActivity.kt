package com.fatmatilda.virtmaker

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.webkit.MimeTypeMap
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    READY,
    PHOTO_ACTIONS,
    EDITOR,
    GALLERY
}

private enum class PickerMode { IMPORT, REPLACE }

private data class PhotoItem(
    val uri: String,
    val title: String,
    val subtitle: String
)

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
            AppScreen.SOURCES, AppScreen.READY -> AppScreen.CREATE_OPTIONS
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
            onChooseReady = { screen = AppScreen.READY },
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

        AppScreen.READY -> ReadyPhotosScreen(
            onBack = { screen = AppScreen.CREATE_OPTIONS }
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
                onExport = {
                    runCatching {
                        savePhotoToGallery(context, uri)
                        createdPhotoUris = loadCreatedPhotoUris(context)
                        screen = AppScreen.GALLERY
                        Toast.makeText(context, "Фото экспортировано в галерею VirtMaker", Toast.LENGTH_SHORT).show()
                    }.onFailure {
                        Toast.makeText(context, "Не удалось экспортировать фото", Toast.LENGTH_LONG).show()
                    }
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
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "VirtMaker",
                    color = TextPrimary,
                    fontSize = 42.sp,
                    lineHeight = 46.sp,
                    letterSpacing = (-1.8).sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "by Fat Matilda",
                    modifier = Modifier.clickable(onClick = onOpenTelegram),
                    color = Accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.3.sp
                )
            }
            RoundIconButton(
                onClick = onOpenTelegram,
                icon = {
                    Image(
                        painter = painterResource(R.drawable.ic_telegram_logo),
                        contentDescription = "Telegram — канал Fat Matilda",
                        modifier = Modifier.size(25.dp)
                    )
                }
            )
        }

        Spacer(Modifier.height(20.dp))
        Text(
            text = "VirtMaker — приложение для создания фото и видео для TikTok. Собирай собственный визуальный стиль, добавляй настроение и превращай идеи в контент. Сейчас доступны импорт, просмотр и экспорт фотографий; инструменты для видео появятся в следующих обновлениях.",
            color = TextMuted,
            fontSize = 15.sp,
            lineHeight = 23.sp
        )

        Spacer(Modifier.weight(1f))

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
    }
}

@Composable
private fun CreateOptionsScreen(
    onBack: () -> Unit,
    onChooseSources: () -> Unit,
    onChooseReady: () -> Unit,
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
            title = "ВЫБРАТЬ ГОТОВЫЕ",
            subtitle = "Подборка VirtMaker",
            onClick = onChooseReady,
            primary = false
        )
        Spacer(Modifier.height(12.dp))
        OptionButton(
            title = "ИМПОРТИРОВАТЬ С ТЕЛЕФОНА",
            subtitle = "Загрузить фотографию из галереи",
            onClick = onImportFromPhone,
            primary = true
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
        Spacer(Modifier.height(18.dp))
        OptionButton(
            title = "ИМПОРТИРОВАТЬ С ТЕЛЕФОНА",
            subtitle = "Добавить новое исходное фото",
            onClick = onImport,
            primary = true
        )
        Spacer(Modifier.height(22.dp))
        SectionHeading("ТВОИ ФОТО", "${photoUris.size}")
        Spacer(Modifier.height(12.dp))
        if (photoUris.isEmpty()) {
            EmptyState(
                icon = {
                    Icon(Icons.Outlined.Image, contentDescription = null, tint = Accent, modifier = Modifier.size(30.dp))
                },
                title = "Исходников пока нет",
                subtitle = "Импортируй фото с телефона, и оно появится в этом списке."
            )
        } else {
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
private fun ReadyPhotosScreen(onBack: () -> Unit) {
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
            title = "ГОТОВЫЕ ФОТО",
            subtitle = "Подборка VirtMaker",
            onBack = onBack
        )
        Spacer(Modifier.height(18.dp))
        EmptyState(
            icon = {
                Icon(Icons.Outlined.Collections, contentDescription = null, tint = Accent, modifier = Modifier.size(32.dp))
            },
            title = "Здесь пока пусто",
            subtitle = "Готовые фотографии появятся здесь в одном из следующих обновлений."
        )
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
    onExport: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp)
            .padding(top = 12.dp, bottom = 18.dp)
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
            Spacer(Modifier.width(12.dp))
            Text(
                "РЕДАКТОР",
                modifier = Modifier.weight(1f),
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.5.sp
            )
            Button(
                onClick = onExport,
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

        Spacer(Modifier.height(16.dp))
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
        Spacer(Modifier.height(13.dp))
        Text(
            "Рабочая область редактора",
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "Инструменты обработки и эффекты появятся здесь в следующих обновлениях.",
            color = TextMuted,
            fontSize = 11.sp,
            lineHeight = 16.sp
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
                    onPhotoClick = onSelectPhoto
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
    onPhotoClick: (String) -> Unit
) {
    photoUris.chunked(2).forEachIndexed { rowIndex, rowPhotos ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            rowPhotos.forEachIndexed { columnIndex, uri ->
                PhotoGridTile(
                    uriString = uri,
                    title = "$titlePrefix ${rowIndex * 2 + columnIndex + 1}",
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
    contentScale: ContentScale = ContentScale.Crop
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
        Image(
            bitmap = bitmap!!,
            contentDescription = "Фотография",
            modifier = modifier,
            contentScale = contentScale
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
    icon: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(SurfaceRaised)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        icon()
    }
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
    val directory = File(context.filesDir, "created_photos")
    return directory.listFiles()
        ?.filter { it.isFile && it.length() > 0L }
        ?.sortedByDescending { it.lastModified() }
        ?.map { Uri.fromFile(it).toString() }
        .orEmpty()
}

private fun savePhotoToGallery(context: Context, uriString: String): File {
    val sourceUri = Uri.parse(uriString)
    val extension = MimeTypeMap.getSingleton()
        .getExtensionFromMimeType(context.contentResolver.getType(sourceUri))
        ?.lowercase()
        ?.takeIf { it in setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "avif") }
        ?: "jpg"
    val directory = File(context.filesDir, "created_photos")
    check(directory.exists() || directory.mkdirs()) { "Cannot create gallery directory" }

    val destination = File(directory, "virtmaker_${System.currentTimeMillis()}.$extension")
    try {
        val input = context.contentResolver.openInputStream(sourceUri)
            ?: error("Cannot open selected photo")
        input.use { source ->
            FileOutputStream(destination).use { output ->
                source.copyTo(output)
            }
        }
        return destination
    } catch (error: Exception) {
        destination.delete()
        throw error
    }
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
