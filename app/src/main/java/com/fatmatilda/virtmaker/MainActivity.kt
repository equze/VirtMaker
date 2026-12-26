package com.fatmatilda.virtmaker

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.webkit.MimeTypeMap
import java.io.File
import java.io.FileOutputStream
import android.widget.Toast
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
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Collections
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

private enum class AppScreen { HOME, LIBRARY, GALLERY, PREVIEW }

private data class PhotoItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val uri: String? = null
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
    var selectedPhoto by remember { mutableStateOf<PhotoItem?>(null) }
    var selectedPhotoIsSaved by remember { mutableStateOf(false) }
    var importedPhotos by remember { mutableStateOf(loadImportedPhotoUris(context)) }
    var createdPhotos by remember { mutableStateOf(loadCreatedPhotos(context)) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(AppConfig.MAX_IMPORTED_PHOTOS)
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
            val merged = (importedPhotos + uris.map(Uri::toString))
                .distinct()
                .takeLast(AppConfig.MAX_IMPORTED_PHOTOS)
            importedPhotos = merged
            saveImportedPhotoUris(context, merged)
        }
    }

    val createPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val uriString = uri.toString()
            val merged = (importedPhotos + uriString)
                .distinct()
                .takeLast(AppConfig.MAX_IMPORTED_PHOTOS)
            importedPhotos = merged
            saveImportedPhotoUris(context, merged)
            selectedPhoto = PhotoItem(
                id = uriString,
                title = "НОВОЕ ФОТО",
                subtitle = "Исходное фото",
                uri = uriString
            )
            selectedPhotoIsSaved = false
            screen = AppScreen.PREVIEW
        }
    }

    BackHandler(enabled = screen != AppScreen.HOME) {
        screen = when (screen) {
            AppScreen.PREVIEW -> if (selectedPhotoIsSaved) AppScreen.GALLERY else AppScreen.LIBRARY
            AppScreen.GALLERY, AppScreen.LIBRARY -> AppScreen.HOME
            AppScreen.HOME -> AppScreen.HOME
        }
    }

    val openTelegram: () -> Unit = {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(AppConfig.TELEGRAM_URL)))
        }.onFailure {
            Toast.makeText(context, "Не удалось открыть Telegram", Toast.LENGTH_SHORT).show()
        }
    }

    when (screen) {
        AppScreen.HOME -> HomeScreen(
            galleryPhotos = createdPhotos,
            onCreatePhoto = {
                createPhotoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onOpenLibrary = { screen = AppScreen.LIBRARY },
            onOpenGallery = { screen = AppScreen.GALLERY },
            onOpenTelegram = openTelegram
        )

        AppScreen.LIBRARY -> PhotoLibraryScreen(
            importedPhotoUris = importedPhotos,
            onBack = { screen = AppScreen.HOME },
            onImport = {
                photoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onSelectImported = { uri ->
                selectedPhoto = PhotoItem(
                    id = uri,
                    title = "МОЁ ФОТО",
                    subtitle = "Исходное фото из галереи",
                    uri = uri
                )
                selectedPhotoIsSaved = false
                screen = AppScreen.PREVIEW
            }
        )

        AppScreen.GALLERY -> GalleryScreen(
            photos = createdPhotos,
            onBack = { screen = AppScreen.HOME },
            onSelectPhoto = { photo ->
                selectedPhoto = photo
                selectedPhotoIsSaved = true
                screen = AppScreen.PREVIEW
            }
        )

        AppScreen.PREVIEW -> selectedPhoto?.let { photo ->
            PhotoPreviewScreen(
                photo = photo,
                isSaved = selectedPhotoIsSaved,
                onBack = {
                    screen = if (selectedPhotoIsSaved) AppScreen.GALLERY else AppScreen.LIBRARY
                },
                onSave = {
                    runCatching {
                        savePhotoToGallery(context, photo.uri ?: error("No photo URI"))
                        createdPhotos = loadCreatedPhotos(context)
                        selectedPhotoIsSaved = true
                        screen = AppScreen.GALLERY
                        Toast.makeText(context, "Копия сохранена в галерею VirtMaker", Toast.LENGTH_SHORT).show()
                    }.onFailure {
                        Toast.makeText(context, "Не удалось сохранить фото", Toast.LENGTH_LONG).show()
                    }
                }
            )
        } ?: run { screen = AppScreen.LIBRARY }
    }
}

@Composable
private fun HomeScreen(
    galleryPhotos: List<PhotoItem>,
    onCreatePhoto: () -> Unit,
    onOpenLibrary: () -> Unit,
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
            .padding(top = 24.dp, bottom = 14.dp)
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
                    Icon(
                        Icons.AutoMirrored.Outlined.Send,
                        contentDescription = "Telegram Fat Matilda",
                        tint = TextMuted,
                        modifier = Modifier.size(17.dp)
                    )
                }
            )
        }

        Spacer(Modifier.height(12.dp))
        Text(
            text = "Создавай свои фото в virt-стиле — добавляй текст, фактуры и эффекты.",
            color = TextMuted,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )

        Spacer(Modifier.height(25.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenGallery),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "ГАЛЕРЕЯ",
                color = TextPrimary,
                fontSize = 12.sp,
                letterSpacing = 1.5.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.weight(1f))
            Text(
                "${galleryPhotos.size} ФОТО  ·  ОТКРЫТЬ",
                color = Accent,
                fontSize = 9.sp,
                letterSpacing = 0.8.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(12.dp))

        if (galleryPhotos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Surface)
                    .border(1.dp, Color(0xFF29272E), RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenGallery)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Outlined.Collections,
                        contentDescription = null,
                        tint = Accent,
                        modifier = Modifier.size(25.dp)
                    )
                    Spacer(Modifier.height(7.dp))
                    Text(
                        "Здесь будут храниться фото, сохранённые в VirtMaker",
                        color = TextMuted,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            PhotoGrid(
                photos = galleryPhotos.take(2),
                onPhotoClick = { onOpenGallery() }
            )
        }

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
            Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                "СОЗДАТЬ ФОТО",
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.1.sp
            )
        }

        Spacer(Modifier.height(10.dp))

        Button(
            onClick = onOpenLibrary,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(17.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SurfaceRaised,
                contentColor = TextPrimary
            )
        ) {
            Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(9.dp))
            Text(
                "РЕДАКТИРОВАТЬ ФОТО",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
        }
    }
}

@Composable
private fun PhotoLibraryScreen(
    importedPhotoUris: List<String>,
    onBack: () -> Unit,
    onImport: () -> Unit,
    onSelectImported: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundIconButton(onClick = onBack, icon = {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад", tint = TextPrimary)
            })
            Spacer(Modifier.width(15.dp))
            Column {
                Text(
                    "РЕДАКТИРОВАТЬ ФОТО",
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    letterSpacing = 1.25.sp
                )
                Text("Только твои исходные фотографии", color = TextMuted, fontSize = 11.sp)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Accent)
                    .clickable(onClick = onImport)
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0x28FFFFFF)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.AddPhotoAlternate,
                        contentDescription = null,
                        tint = Background,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(13.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "ИМПОРТИРОВАТЬ ИЗ ГАЛЕРЕИ",
                        color = Background,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        letterSpacing = 0.25.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Загрузи своё исходное фото",
                        color = Background.copy(alpha = 0.72f),
                        fontSize = 10.sp
                    )
                }
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = Background)
            }

            Spacer(Modifier.height(25.dp))
            SectionHeading("ТВОИ ИСХОДНЫЕ ФОТО", "${importedPhotoUris.size} ФОТО")
            Spacer(Modifier.height(13.dp))

            if (importedPhotoUris.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Surface),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Outlined.Image,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.height(9.dp))
                        Text(
                            "Пока нет исходных фото",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            "Импортируй фотографию из галереи телефона, и она появится здесь.",
                            color = TextMuted,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                PhotoGrid(
                    photos = importedPhotoUris.mapIndexed { index, uri ->
                        PhotoItem(
                            id = uri,
                            title = "МОЁ ФОТО ${index + 1}",
                            subtitle = "Исходное фото",
                            uri = uri
                        )
                    },
                    onPhotoClick = { onSelectImported(it.uri.orEmpty()) }
                )
            }
        }
    }
}

@Composable
private fun GalleryScreen(
    photos: List<PhotoItem>,
    onBack: () -> Unit,
    onSelectPhoto: (PhotoItem) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundIconButton(onClick = onBack, icon = {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад", tint = TextPrimary)
            })
            Spacer(Modifier.width(15.dp))
            Column {
                Text(
                    "ГАЛЕРЕЯ",
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                    letterSpacing = 1.8.sp
                )
                Text("${photos.size} сохранённых фото", color = TextMuted, fontSize = 11.sp)
            }
        }

        if (photos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 24.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Surface),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Outlined.Collections,
                        contentDescription = null,
                        tint = Accent,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Галерея пока пуста",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Сохраняй сюда фотографии из VirtMaker — они останутся на устройстве.",
                        color = TextMuted,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Spacer(Modifier.height(10.dp))
                PhotoGrid(photos = photos, onPhotoClick = onSelectPhoto)
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String, meta: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            color = TextPrimary,
            fontSize = 12.sp,
            letterSpacing = 1.15.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.weight(1f))
        Text(
            meta,
            color = Accent,
            fontSize = 9.sp,
            letterSpacing = 1.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun PhotoGrid(
    photos: List<PhotoItem>,
    onPhotoClick: (PhotoItem) -> Unit
) {
    photos.chunked(2).forEach { rowPhotos ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            rowPhotos.forEach { photo ->
                PhotoGridTile(
                    photo = photo,
                    modifier = Modifier.weight(1f),
                    onClick = { onPhotoClick(photo) }
                )
            }
            if (rowPhotos.size == 1) Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun PhotoGridTile(
    photo: PhotoItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Surface)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.84f)
                .background(SurfaceRaised)
        ) {
            PhotoArtwork(photo = photo, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            1f to Color(0x99000000)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .size(29.dp)
                    .clip(CircleShape)
                    .background(Accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    tint = Background,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Column(Modifier.padding(horizontal = 12.dp, vertical = 11.dp)) {
            Text(
                photo.title,
                color = TextPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(photo.subtitle, color = TextMuted, fontSize = 9.sp, maxLines = 1)
        }
    }
}

@Composable
private fun PhotoArtwork(
    photo: PhotoItem,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    if (photo.uri != null) {
        ImportedPhotoArtwork(photo.uri, modifier, contentScale)
    } else {
        Box(modifier.background(SurfaceRaised))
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
            runCatching { decodeUriThumbnail(context, uriString)?.asImageBitmap() }.getOrNull()
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!,
            contentDescription = "Imported photo",
            modifier = modifier,
            contentScale = contentScale
        )
    } else {
        Box(
            modifier = modifier.background(SurfaceRaised),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.Image, contentDescription = null, tint = TextMuted)
        }
    }
}

@Composable
private fun PhotoPreviewScreen(
    photo: PhotoItem,
    isSaved: Boolean,
    onBack: () -> Unit,
    onSave: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundIconButton(onClick = onBack, icon = {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад", tint = TextPrimary)
            })
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    if (isSaved) "ГАЛЕРЕЯ VIRTMAKER" else "ИСХОДНОЕ ФОТО",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.15.sp
                )
                Text(photo.title, color = TextMuted, fontSize = 10.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(23.dp))
                .background(Surface),
            contentAlignment = Alignment.Center
        ) {
            PhotoArtwork(photo, Modifier.fillMaxSize(), ContentScale.Fit)
        }
        Spacer(Modifier.height(18.dp))
        Text(
            if (isSaved) "СОХРАНЕНО НА УСТРОЙСТВЕ" else "ФОТО ВЫБРАНО",
            color = Accent,
            fontSize = 10.sp,
            letterSpacing = 1.6.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (isSaved) {
                "Эта фотография сохранена в галерее VirtMaker."
            } else {
                "Выбранное исходное фото можно сохранить в локальную галерею VirtMaker. Полноценные инструменты обработки появятся отдельно."
            },
            color = TextMuted,
            fontSize = 12.sp,
            lineHeight = 18.sp
        )
        if (!isSaved) {
            Spacer(Modifier.height(15.dp))
            Button(
                onClick = onSave,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Background)
            ) {
                Icon(Icons.Outlined.Collections, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(9.dp))
                Text(
                    "СОХРАНИТЬ В ГАЛЕРЕЮ",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    letterSpacing = 0.8.sp
                )
            }
        }
        Spacer(Modifier.height(5.dp))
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

private fun loadCreatedPhotos(context: Context): List<PhotoItem> {
    val directory = File(context.filesDir, "created_photos")
    return directory.listFiles()
        ?.filter { it.isFile && it.length() > 0L }
        ?.sortedByDescending { it.lastModified() }
        ?.map { file ->
            val uri = Uri.fromFile(file).toString()
            PhotoItem(
                id = file.absolutePath,
                title = file.nameWithoutExtension,
                subtitle = "Сохранено в VirtMaker",
                uri = uri
            )
        }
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

private fun decodeUriThumbnail(context: Context, uriString: String): Bitmap? {
    val uri = Uri.parse(uriString)
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }

    var sampleSize = 1
    while (bounds.outWidth / sampleSize > 900 || bounds.outHeight / sampleSize > 1200) {
        sampleSize *= 2
    }

    val options = BitmapFactory.Options().apply {
        inJustDecodeBounds = false
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.RGB_565
    }
    return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
}
