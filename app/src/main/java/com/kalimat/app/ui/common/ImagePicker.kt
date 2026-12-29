package com.kalimat.app.ui.common

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.kalimat.app.util.ImageUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** pickSource(): اختيار «المعرض» أو «الكاميرا» ثم ضغط الصورة وتسليمها كـ data:image/jpeg. */
@Composable
fun rememberImagePicker(title: String = "اختيار صورة", maxDim: Int = 1080, onPicked: (String) -> Unit): () -> Unit {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var chooser by remember { mutableStateOf(false) }
    var camUri by remember { mutableStateOf<Uri?>(null) }
    fun handle(u: Uri?) {
        if (u == null) return
        scope.launch {
            val d = withContext(Dispatchers.IO) { runCatching { ImageUtil.uriToDataUri(ctx, u, maxDim)?.let { ImageUtil.shrink(it) } }.getOrNull() }
            if (d == null) ToastBus.show("تعذّر قراءة الصورة.") else onPicked(d)
        }
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { handle(it) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) handle(camUri) }
    if (chooser) KModal(title, { chooser = false }) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KButton("من المعرض", { chooser = false; gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.weight(1f), kind = KBtn.Ghost, icon = KIcons.image)
            KButton("الكاميرا", {
                chooser = false
                val f = File(File(ctx.cacheDir, "camera").apply { mkdirs() }, "img_${System.currentTimeMillis()}.jpg")
                val u = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f)
                camUri = u; camera.launch(u)
            }, Modifier.weight(1f), kind = KBtn.Ghost, icon = KIcons.camera)
        }
    }
    return { chooser = true }
}

