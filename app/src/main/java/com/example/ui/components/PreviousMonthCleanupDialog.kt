package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AuditLog
import com.example.data.model.ResidentWithFinancials
import com.example.data.model.Tardiness
import com.example.data.model.Visit
import com.example.ui.theme.BrandNavy
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.StatusMorosoRed
import com.example.ui.theme.StatusMorosoRedBg
import com.example.ui.theme.StatusSolventeGreen
import com.example.ui.theme.StatusSolventeGreenBg
import com.example.util.MonthlyArchiveHelper

@Composable
fun PreviousMonthCleanupDialog(
    allResidents: List<ResidentWithFinancials>,
    allVisits: List<Visit>,
    allTardiness: List<Tardiness>,
    allAuditLogs: List<AuditLog>,
    isProcessing: Boolean,
    onExecuteCleanupOnly: () -> Unit,
    onExecuteCleanupWithPdf: () -> Unit,
    onDismiss: () -> Unit
) {
    val plan = remember(allResidents, allVisits, allTardiness, allAuditLogs) {
        MonthlyArchiveHelper.planPreviousMonthCleanup(
            allResidents = allResidents,
            allVisits = allVisits,
            allTardiness = allTardiness,
            allAuditLogs = allAuditLogs
        )
    }

    val hasWork = plan.totalDeletableCount > 0 || plan.mergedResidentUpdates.isNotEmpty()

    Dialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth()
                .testTag("previous_month_cleanup_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(color = BrandNavy, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CleaningServices,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Depurar Mes Anterior",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = "Conserva ${plan.currentMonthLabel} y evita duplicados",
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 11.sp
                                )
                            }
                        }
                        IconButton(
                            onClick = { if (!isProcessing) onDismiss() },
                            enabled = !isProcessing,
                            modifier = Modifier.testTag("close_cleanup_dialog_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cerrar diálogo de depuración",
                                tint = Color.White
                            )
                        }
                    }
                }

                if (isProcessing) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Preserved current-month residents card
                    Card(
                        colors = CardDefaults.cardColors(containerColor = StatusSolventeGreenBg),
                        border = BorderStroke(1.dp, StatusSolventeGreen.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = StatusSolventeGreen,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Se conservan (${plan.currentMonthLabel}): ${plan.residentsToKeep.size} residentes",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = StatusSolventeGreen
                                )
                                Text(
                                    text = "Todos los residentes y claves registrados o actualizados este mes permanecen activos y sin duplicados.",
                                    fontSize = 11.sp,
                                    color = StatusSolventeGreen
                                )
                            }
                        }
                    }

                    // Items to delete from previous months + duplicates
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (hasWork) StatusMorosoRedBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (hasWork) StatusMorosoRed.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Historial anterior (${plan.previousMonthLabel} y previos) y duplicados:",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = if (hasWork) StatusMorosoRed else MaterialTheme.colorScheme.onSurface
                            )
                            Text("• Residentes de periodos anteriores a eliminar: ${plan.previousResidentsToDelete.size}", fontSize = 12.sp)
                            Text("• Residentes/claves duplicados a consolidar: ${plan.duplicateResidentsToDelete.size}", fontSize = 12.sp)
                            Text("• Accesos/Visitas de periodos anteriores: ${plan.previousVisitsToDelete.size}", fontSize = 12.sp)
                            Text("• Retardos de periodos anteriores: ${plan.previousTardinessToDelete.size}", fontSize = 12.sp)
                        }
                    }

                    // Duplicate protection info
                    Card(
                        colors = CardDefaults.cardColors(containerColor = BrandTeal.copy(alpha = 0.08f)),
                        border = BorderStroke(1.dp, BrandTeal.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = BrandTeal,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Protección activa entre periodos: al importar Excel o registrar manualmente, la app actualiza departamentos existentes y bloquea claves duplicadas automáticamente.",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (!hasWork) {
                        Text(
                            text = "Tu padrón ya está limpio para ${plan.currentMonthLabel}: no hay registros anteriores ni duplicados pendientes.",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = onExecuteCleanupOnly,
                        enabled = !isProcessing && hasWork,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandNavy,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("confirm_cleanup_previous_month_btn")
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isProcessing) "Depurando historial..." else "Eliminar Mes Anterior y Duplicados",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = onExecuteCleanupWithPdf,
                        enabled = !isProcessing && hasWork,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("cleanup_with_pdf_previous_month_btn")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Respaldar PDF y Eliminar Mes Anterior",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    TextButton(
                        onClick = onDismiss,
                        enabled = !isProcessing,
                        modifier = Modifier
                            .align(Alignment.End)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Cancelar")
                    }
                }
            }
        }
    }
}
