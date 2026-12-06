package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppUpdateConfig
import com.example.ui.theme.BrandNavy
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.StatusMorosoRed
import com.example.ui.theme.StatusMorosoRedBg

@Composable
fun AppUpdateAvailableBanner(
    config: AppUpdateConfig,
    onUpdateClick: () -> Unit,
    onDismissClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("app_update_banner"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = BrandNavy
        ),
        border = BorderStroke(1.dp, BrandTeal.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = "Actualización disponible",
                        tint = Color(0xFF81C784),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Nueva versión v${config.latestVersionName}",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (config.isMandatory) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    color = StatusMorosoRedBg,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "Recomendada",
                                        color = StatusMorosoRed,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        if (config.releaseNotes.isNotBlank()) {
                            Text(
                                text = config.releaseNotes,
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 11.5.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Text(
                                text = "Toca para descargar e instalar la actualización en este teléfono.",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }

                if (onDismissClick != null && !config.isMandatory) {
                    IconButton(
                        onClick = onDismissClick,
                        modifier = Modifier.testTag("app_update_dismiss_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Posponer actualización",
                            tint = Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onUpdateClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandTeal,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("app_update_download_button")
            ) {
                Icon(
                    imageVector = Icons.Default.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Descargar e Instalar Actualización",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun PublishAppUpdateDialog(
    currentPublished: AppUpdateConfig?,
    installedVersionCode: Int,
    installedVersionName: String,
    isSaving: Boolean,
    onPublish: (
        versionCode: Int,
        versionName: String,
        downloadUrl: String,
        releaseNotes: String,
        isMandatory: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val suggestedCode = remember(currentPublished, installedVersionCode) {
        if (currentPublished != null) {
            maxOf(currentPublished.latestVersionCode, installedVersionCode + 1)
        } else {
            installedVersionCode + 1
        }
    }
    var versionCodeText by remember(currentPublished) {
        mutableStateOf(suggestedCode.toString())
    }
    var versionNameText by remember(currentPublished) {
        mutableStateOf(
            currentPublished?.latestVersionName?.takeIf { it != installedVersionName }
                ?: "1.${installedVersionCode}"
        )
    }
    var downloadUrlText by remember(currentPublished) {
        mutableStateOf(currentPublished?.downloadUrl ?: "")
    }
    var releaseNotesText by remember(currentPublished) {
        mutableStateOf(currentPublished?.releaseNotes ?: "")
    }
    var isMandatory by remember(currentPublished) {
        mutableStateOf(currentPublished?.isMandatory ?: false)
    }

    val parsedCode = versionCodeText.trim().toIntOrNull()
    val urlTrimmed = downloadUrlText.trim()
    val isValidUrl = urlTrimmed.startsWith("https://", ignoreCase = true) && urlTrimmed.length >= 10
    val isFormValid = parsedCode != null && parsedCode >= 1 && versionNameText.isNotBlank() && isValidUrl

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.SystemUpdate,
                    contentDescription = null,
                    tint = BrandNavy,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Publicar Actualización Android",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = BrandNavy.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "App instalada aquí: v$installedVersionName (código $installedVersionCode)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = BrandNavy
                        )
                        if (currentPublished != null) {
                            Text(
                                text = "Último aviso publicado: v${currentPublished.latestVersionName} (código ${currentPublished.latestVersionCode})",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Los dispositivos con código menor verán el aviso automático con este enlace de descarga.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = versionCodeText,
                        onValueChange = { input ->
                            versionCodeText = input.filter { it.isDigit() }.take(6)
                        },
                        label = { Text("Código (ej. 2)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        enabled = !isSaving,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("publish_update_code_input")
                    )
                    OutlinedTextField(
                        value = versionNameText,
                        onValueChange = { versionNameText = it.take(32) },
                        label = { Text("Versión (ej. 1.1)") },
                        singleLine = true,
                        enabled = !isSaving,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("publish_update_name_input")
                    )
                }

                OutlinedTextField(
                    value = downloadUrlText,
                    onValueChange = { downloadUrlText = it.take(500) },
                    label = { Text("Enlace HTTPS del APK") },
                    placeholder = { Text("https://drive.google.com/...") },
                    supportingText = {
                        if (downloadUrlText.isNotBlank() && !isValidUrl) {
                            Text("Debe iniciar con https://", color = StatusMorosoRed)
                        } else {
                            Text("Google Drive, Firebase App Distribution o enlace directo HTTPS")
                        }
                    },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("publish_update_url_input")
                )

                OutlinedTextField(
                    value = releaseNotesText,
                    onValueChange = { releaseNotesText = it.take(400) },
                    label = { Text("Novedades / Cambios (opcional)") },
                    maxLines = 3,
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("publish_update_notes_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Aviso permanente (obligatorio)",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp
                        )
                        Text(
                            text = "No permite cerrar el aviso hasta instalar la nueva versión",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isMandatory,
                        onCheckedChange = { isMandatory = it },
                        enabled = !isSaving,
                        modifier = Modifier.testTag("publish_update_mandatory_switch")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val code = parsedCode ?: return@Button
                    onPublish(code, versionNameText, downloadUrlText, releaseNotesText, isMandatory)
                },
                enabled = isFormValid && !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = BrandTeal),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("publish_update_submit_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text("Publicar Aviso", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancelar")
            }
        }
    )
}
