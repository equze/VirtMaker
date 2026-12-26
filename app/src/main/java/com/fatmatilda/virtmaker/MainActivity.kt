package com.fatmatilda.virtmaker

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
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

private enum class AppScreen { HOME, LIBRARY, PREVIEW }

private data class PhotoItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val drawableRes: Int? = null,
    val uri: String? = null
)

private val builtInPhotos = listOf(
    PhotoItem("sample_01", "REFERENCE 01", "Встроенная коллекция", R.drawable.library_01),
    PhotoItem("sample_02", "REFERENCE 02", "Встроенная коллекция", R.drawable.library_02),
    PhotoItem("sample_03", "REFERENCE 03", "Встроенная коллекция", R.drawable.library_03),
    PhotoItem("sample_04", "REFERENCE 04", "Встроенная коллекция", R.drawable.library_04),
    PhotoItem("sample_05", "REFERENCE 05", "Встроенная коллекция", R.drawable.library_05),
    PhotoItem("sample_06", "REFERENCE 06", "Встроенная коллекция", R.drawable.library_06),
    PhotoItem("sample_07", "REFERENCE 07", "Встроенная коллекция", R.drawable.library_07),
    PhotoItem("sample_08", "REFERENCE 08", "Встроенная коллекция", R.drawable.library_08),
    PhotoItem("sample_09", "REFERENCE 09", "Встроенная коллекция", R.drawable.library_09),
    PhotoItem("sample_10", "REFERENCE 10", "Встроенная коллекция", R.drawable.library_10)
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
    var importedPhotos by remember { mutableStateOf(loadImportedPhotoUris(context)) }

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

    BackHandler(enabled = screen != AppScreen.HOME) {
        screen = when (screen) {
            AppScreen.PREVIEW -> AppScreen.LIBRARY
            AppScreen.LIBRARY -> AppScreen.HOME
            AppScreen.HOME -> AppScreen.HOME
        }
    }

    when (screen) {
        AppScreen.HOME -> HomeScreen(
            onOpenLibrary = { screen = AppScreen.LIBRARY },
            onOpenTelegram = {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(AppConfig.TELEGRAM_URL)))
                }.onFailure {
                    Toast.makeText(context, "Не удалось открыть Telegram", Toast.LENGTH_SHORT).show()
                }
            }
        )

        AppScreen.LIBRARY -> PhotoLibraryScreen(
            importedPhotoUris = importedPhotos,
            onBack = { screen = AppScreen.HOME },
            onImport = {
                photoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onSelectBuiltIn = { photo ->
                selectedPhoto = photo
                screen = AppScreen.PREVIEW
            },
            onSelectImported = { uri ->
                selectedPhoto = PhotoItem(
                    id = uri,
                    title = "МОЁ ФОТО",
                    subtitle = "Импортировано из галереи",
                    uri = uri
                )
                screen = AppScreen.PREVIEW
            }
        )

        AppScreen.PREVIEW -> selectedPhoto?.let { photo ->
            PhotoPreviewScreen(
                photo = photo,
                onBack = { screen = AppScreen.LIBRARY },
                onContinue = {
                    Toast.makeText(
                        context,
                        "Импорт работает. Редактор будет следующим этапом.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            )
        } ?: run { screen = AppScreen.LIBRARY }
    }
}

@Composable
private fun HomeScreen(
    onOpenLibrary: () -> Unit,
    onOpenTelegram: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
            .padding(top = 18.dp, bottom = 28.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Accent),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "V",
                    color = Background,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Black
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    "VIRT MAKER",
                    color = TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 3.2.sp
                )
                Text(
                    "PHOTO STUDIO",
                    color = TextMuted,
                    fontSize = 9.sp,
                    letterSpacing = 2.4.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(Accent)
            )
        }

        Spacer(Modifier.height(32.dp))

        Text(
            text = "MAKE IT\nYOURS.",
            color = TextPrimary,
            fontSize = 47.sp,
            lineHeight = 48.sp,
            letterSpacing = (-1.6).sp,
            fontWeight = FontWeight.Black
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Create images with a different feeling.",
            color = TextMuted,
            fontSize = 14.sp,
            lineHeight = 20.sp
        )

        Spacer(Modifier.height(22.dp))

        TelegramLink(onClick = onOpenTelegram)

        Spacer(Modifier.height(25.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.88f)
                .clip(RoundedCornerShape(26.dp))
                .background(Surface)
                .clickable(onClick = onOpenLibrary)
        ) {
            Image(
                painter = painterResource(R.drawable.library_01),
                contentDescription = "Virt Maker photo preview",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color(0x16000000),
                            0.38f to Color(0x22000000),
                            1f to Color(0xE6000000)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(20.dp)
            ) {
                Text(
                    "01 / PHOTO EDITOR",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 10.sp,
                    letterSpacing = 2.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(21.dp)
            ) {
                Text(
                    "ТВОЁ ФОТО.\nТВОЯ АТМОСФЕРА.",
                    color = Color.White,
                    fontSize = 25.sp,
                    lineHeight = 29.sp,
                    letterSpacing = (-0.4).sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(9.dp))
                Text(
                    "Ретро-текстуры · Текст · Искажения",
                    color = Color.White.copy(alpha = 0.73f),
                    fontSize = 11.sp,
                    letterSpacing = 0.3.sp
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(18.dp)
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = "Open photo editor",
                    tint = Background
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = onOpenLibrary,
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            shape = RoundedCornerShape(17.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Accent,
                contentColor = Background
            ),
            contentPadding = PaddingValues(horizontal = 20.dp)
        ) {
            Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                "РЕДАКТИРОВАТЬ ФОТО",
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.1.sp
            )
            Spacer(Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
        }

        Spacer(Modifier.height(17.dp))
        Text(
            "ФОТО  ·  9:16  ·  СОЗДАНО НА ТЕЛЕФОНЕ",
            modifier = Modifier.fillMaxWidth(),
            color = TextMuted,
            fontSize = 9.sp,
            letterSpacing = 1.45.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun TelegramLink(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Surface)
            .border(1.dp, Color(0xFF29272E), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.Send,
            contentDescription = null,
            tint = Accent,
            modifier = Modifier.size(17.dp)
        )
        Spacer(Modifier.width(9.dp))
        Text(
            "TELEGRAM CHANNEL",
            color = TextPrimary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.3.sp
        )
        Spacer(Modifier.width(9.dp))
        Text(
            "@FatMatilda",
            color = Accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun PhotoLibraryScreen(
    importedPhotoUris: List<String>,
    onBack: () -> Unit,
    onImport: () -> Unit,
    onSelectBuiltIn: (PhotoItem) -> Unit,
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
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            })
            Spacer(Modifier.width(15.dp))
            Column {
                Text(
                    "ВЫБОР ФОТО",
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                    letterSpacing = 1.8.sp
                )
                Text("Выбери фото или импортируй своё", color = TextMuted, fontSize = 11.sp)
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
            Text(
                "НАЧНИ С ФОТОГРАФИИ",
                color = TextMuted,
                fontSize = 10.sp,
                letterSpacing = 1.8.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(13.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(21.dp))
                    .background(Accent)
                    .clickable(onClick = onImport)
                    .padding(horizontal = 18.dp, vertical = 19.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(Color(0x28FFFFFF)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.AddPhotoAlternate,
                        contentDescription = null,
                        tint = Background,
                        modifier = Modifier.size(25.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "ИМПОРТИРОВАТЬ СВОИ ФОТО",
                        color = Background,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        letterSpacing = 0.4.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Выбери одно или несколько изображений",
                        color = Background.copy(alpha = 0.72f),
                        fontSize = 10.sp
                    )
                }
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = Background)
            }

            if (importedPhotoUris.isNotEmpty()) {
                Spacer(Modifier.height(28.dp))
                SectionHeading("ТВОИ ФОТО", "${importedPhotoUris.size} ДОБАВЛЕНО")
                Spacer(Modifier.height(13.dp))
                PhotoGrid(
                    photos = importedPhotoUris.mapIndexed { index, uri ->
                        PhotoItem(
                            id = uri,
                            title = "МОЁ ФОТО ${index + 1}",
                            subtitle = "Импортировано из галереи",
                            uri = uri
                        )
                    },
                    onPhotoClick = { onSelectImported(it.uri.orEmpty()) }
                )
            }

            Spacer(Modifier.height(29.dp))
            SectionHeading("ВСТРОЕННАЯ КОЛЛЕКЦИЯ", "${builtInPhotos.size} ФОТО")
            Spacer(Modifier.height(13.dp))
            PhotoGrid(photos = builtInPhotos, onPhotoClick = onSelectBuiltIn)

            Spacer(Modifier.height(22.dp))
            Text(
                "Импортированные фотографии останутся в этом списке на устройстве.",
                color = TextMuted,
                fontSize = 10.sp,
                lineHeight = 15.sp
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
    if (photo.drawableRes != null) {
        Image(
            painter = painterResource(photo.drawableRes),
            contentDescription = photo.title,
            modifier = modifier,
            contentScale = contentScale
        )
    } else if (photo.uri != null) {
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
    onBack: () -> Unit,
    onContinue: () -> Unit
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
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            })
            Spacer(Modifier.width(14.dp))
            Column {
                Text("ФОТО ВЫБРАНО", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.3.sp)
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
            "ГОТОВО К СЛЕДУЮЩЕМУ ШАГУ",
            color = Accent,
            fontSize = 10.sp,
            letterSpacing = 1.6.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Фотография выбрана. На следующем этапе здесь появится редактор текста, шрифтов и эффектов.",
            color = TextMuted,
            fontSize = 12.sp,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(15.dp))
        Button(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Background)
        ) {
            Icon(Icons.Outlined.Collections, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(9.dp))
            Text("ПРОДОЛЖИТЬ", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, letterSpacing = 1.sp)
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
