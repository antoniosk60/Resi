package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AccessPolicy
import com.example.data.model.AuthorizedAccount
import com.example.data.model.DebtStatus
import com.example.data.model.UserRole
import com.example.ui.theme.BrandNavy
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.StatusMorosoRed
import com.example.ui.theme.StatusMorosoRedBg
import com.example.ui.theme.StatusParcialAmber
import com.example.ui.theme.StatusParcialAmberBg
import com.example.ui.theme.StatusSolventeGreen
import com.example.ui.theme.StatusSolventeGreenBg
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val currencyFormat = ThreadLocal.withInitial {
    NumberFormat.getCurrencyInstance(Locale("es", "MX")).apply {
        maximumFractionDigits = 2
    }
}
private val dateFormatter = ThreadLocal.withInitial {
    SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
}
private val dateTimeFormatter = ThreadLocal.withInitial {
    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
}

fun formatMoney(amount: Double): String = currencyFormat.get()?.format(amount) ?: "$amount"
fun formatDate(millis: Long): String = dateFormatter.get()?.format(Date(millis)) ?: ""
fun formatDateTime(millis: Long): String = dateTimeFormatter.get()?.format(Date(millis)) ?: ""

@Composable
fun ResidentStatusBadge(
    isMoroso: Boolean,
    pendingBalance: Double = 0.0,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isMoroso) StatusMorosoRedBg else StatusSolventeGreenBg
    val textColor = if (isMoroso) StatusMorosoRed else StatusSolventeGreen
    val label = if (isMoroso) "ACCESO DENEGADO (MOROSO)" else "SÍ PAGA (AL CORRIENTE)"
    val icon = if (isMoroso) Icons.Default.Warning else Icons.Default.CheckCircle

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                color = textColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun DebtStatusBadge(
    status: DebtStatus,
    modifier: Modifier = Modifier
) {
    val (bgColor, textColor) = when (status) {
        DebtStatus.PAGADO -> StatusSolventeGreenBg to StatusSolventeGreen
        DebtStatus.VENCIDO -> StatusMorosoRedBg to StatusMorosoRed
        DebtStatus.PARCIAL -> StatusParcialAmberBg to StatusParcialAmber
        DebtStatus.PENDIENTE -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Text(
            text = status.label,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    subtitle: String = "",
    icon: ImageVector,
    iconTint: Color = BrandNavy,
    cardBg: Color = MaterialTheme.colorScheme.surface,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    ElevatedCard(
        modifier = modifier
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        colors = CardDefaults.elevatedCardColors(containerColor = cardBg),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/**
 * Admin-only dialog to manage up to 3 additional Administradores (same permissions as primary)
 * and up to 5 Capturistas Google accounts.
 */
@Composable
fun AuthorizedAccountsDialog(
    accounts: List<AuthorizedAccount>,
    currentUserEmail: String,
    isSaving: Boolean,
    onAddAdmin: (email: String, displayName: String) -> Unit,
    onAddCapturista: (email: String, displayName: String) -> Unit,
    onRemoveAccount: (AuthorizedAccount) -> Unit,
    onDismiss: () -> Unit
) {
    var emailInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(UserRole.CAPTURISTA) }

    val additionalAdmins = remember(accounts) {
        accounts.filter {
            it.role == UserRole.ADMINISTRADOR &&
                !AccessPolicy.isBuiltInAdmin(it.email)
        }
    }
    val capturistas = remember(accounts) {
        accounts.filter { it.role == UserRole.CAPTURISTA }
    }

    val totalAdmins = AccessPolicy.BOOTSTRAP_ADMIN_EMAILS.size + additionalAdmins.size
    val canAddMoreAdmins = additionalAdmins.size < AccessPolicy.MAX_ADDITIONAL_ADMINS
    val canAddMoreCapturistas = capturistas.size < AccessPolicy.MAX_CAPTURISTAS
    val canAddSelectedRole = if (selectedRole == UserRole.ADMINISTRADOR) canAddMoreAdmins else canAddMoreCapturistas

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.ManageAccounts,
                    contentDescription = null,
                    tint = BrandNavy,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Cuentas Google Autorizadas", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Acceso exclusivo con Google: hasta ${AccessPolicy.MAX_TOTAL_ADMINS} Administradores (${AccessPolicy.BOOTSTRAP_ADMIN_EMAILS.size} principales + ${AccessPolicy.MAX_ADDITIONAL_ADMINS} adicionales) y hasta ${AccessPolicy.MAX_CAPTURISTAS} Capturistas.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Administradores header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Administradores (Permisos Totales)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Surface(
                        color = BrandNavy.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "$totalAdmins / ${AccessPolicy.MAX_TOTAL_ADMINS}",
                            color = BrandNavy,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                // Built-in fixed Administradores
                AccessPolicy.BOOTSTRAP_ADMIN_EMAILS.forEachIndexed { index, builtInEmail ->
                    val isSelf = builtInEmail.equals(currentUserEmail, ignoreCase = true)
                    val roleTitle = if (index == 0) "Administrador Principal" else "Administrador Preautorizado"
                    Card(
                        colors = CardDefaults.cardColors(containerColor = BrandNavy.copy(alpha = 0.08f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("built_in_admin_$index")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = roleTitle,
                                tint = BrandNavy,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = roleTitle,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = BrandNavy
                                )
                                Text(
                                    text = builtInEmail,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isSelf) {
                                Surface(
                                    color = BrandTeal.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "Tu sesión",
                                        color = BrandTeal,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Up to 3 Additional Administradores
                if (additionalAdmins.isEmpty()) {
                    Text(
                        text = "Puedes agregar hasta ${AccessPolicy.MAX_ADDITIONAL_ADMINS} administradores adicionales con los mismos permisos totales.",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    additionalAdmins.forEachIndexed { index, acc ->
                        val isSelf = acc.email.equals(currentUserEmail, ignoreCase = true)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = BrandNavy.copy(alpha = 0.06f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_item_${acc.slotId}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AdminPanelSettings,
                                    contentDescription = "Administrador adicional",
                                    tint = BrandNavy,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${acc.displayName} (Admin adicional ${index + 1}/${AccessPolicy.MAX_ADDITIONAL_ADMINS})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = BrandNavy
                                    )
                                    Text(
                                        text = acc.email,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isSelf) {
                                    Surface(
                                        color = BrandTeal.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "Tu sesión",
                                            color = BrandTeal,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                } else {
                                    IconButton(
                                        onClick = { onRemoveAccount(acc) },
                                        enabled = !isSaving,
                                        modifier = Modifier.testTag("remove_admin_${acc.slotId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Revocar acceso a ${acc.email}",
                                            tint = StatusMorosoRed
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Capturistas Autorizados",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Surface(
                        color = BrandTeal.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${capturistas.size} / ${AccessPolicy.MAX_CAPTURISTAS}",
                            color = BrandTeal,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                if (capturistas.isEmpty()) {
                    Text(
                        text = "No hay capturistas registrados todavía. Agrega hasta ${AccessPolicy.MAX_CAPTURISTAS} cuentas de Google.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    capturistas.forEach { acc ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("capturista_item_${acc.slotId}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${acc.displayName} (Espacio ${acc.slotId}/${AccessPolicy.MAX_CAPTURISTAS})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = acc.email,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveAccount(acc) },
                                    enabled = !isSaving,
                                    modifier = Modifier.testTag("remove_capturista_${acc.slotId}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Revocar acceso a ${acc.email}",
                                        tint = StatusMorosoRed
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                Text(
                    text = "Autorizar Nueva Cuenta Google",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedRole == UserRole.CAPTURISTA,
                        onClick = { selectedRole = UserRole.CAPTURISTA },
                        label = {
                            Text(
                                text = "Capturista (${capturistas.size}/${AccessPolicy.MAX_CAPTURISTAS})",
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandTeal.copy(alpha = 0.18f),
                            selectedLabelColor = BrandTeal
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("role_chip_capturista")
                    )
                    FilterChip(
                        selected = selectedRole == UserRole.ADMINISTRADOR,
                        onClick = { selectedRole = UserRole.ADMINISTRADOR },
                        label = {
                            Text(
                                text = "Admin (${additionalAdmins.size}/${AccessPolicy.MAX_ADDITIONAL_ADMINS})",
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandNavy.copy(alpha = 0.16f),
                            selectedLabelColor = BrandNavy
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("role_chip_admin")
                    )
                }

                if (selectedRole == UserRole.ADMINISTRADOR) {
                    Text(
                        text = "Tendrá los mismos permisos totales que el administrador principal (residentes, PDFs, cierre mensual y gestión de cuentas).",
                        fontSize = 11.sp,
                        color = BrandNavy,
                        fontWeight = FontWeight.Medium
                    )
                }

                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    label = { Text("Correo Google (@gmail.com)") },
                    singleLine = true,
                    enabled = canAddSelectedRole && !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_capturista_email_input")
                )
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Nombre completo (opcional)") },
                    singleLine = true,
                    enabled = canAddSelectedRole && !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_capturista_name_input")
                )

                Button(
                    onClick = {
                        if (selectedRole == UserRole.ADMINISTRADOR) {
                            onAddAdmin(emailInput, nameInput)
                        } else {
                            onAddCapturista(emailInput, nameInput)
                        }
                        emailInput = ""
                        nameInput = ""
                    },
                    enabled = canAddSelectedRole && emailInput.isNotBlank() && !isSaving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedRole == UserRole.ADMINISTRADOR) BrandNavy else BrandTeal
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("add_capturista_submit_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(
                            imageVector = if (selectedRole == UserRole.ADMINISTRADOR) Icons.Default.AdminPanelSettings else Icons.Default.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    val buttonText = when {
                        selectedRole == UserRole.ADMINISTRADOR && canAddMoreAdmins -> "Autorizar Administrador"
                        selectedRole == UserRole.ADMINISTRADOR -> "Límite ${AccessPolicy.MAX_ADDITIONAL_ADMINS}/${AccessPolicy.MAX_ADDITIONAL_ADMINS} Admins adicionales alcanzado"
                        canAddMoreCapturistas -> "Autorizar Capturista"
                        else -> "Límite ${AccessPolicy.MAX_CAPTURISTAS}/${AccessPolicy.MAX_CAPTURISTAS} Capturistas alcanzado"
                    }
                    Text(
                        text = buttonText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}
