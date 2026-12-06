package com.inventtrack.data.export

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.inventtrack.data.model.Movimiento
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Contrato que permite probar el ViewModel sin depender del sistema de archivos Android. */
fun interface MovementReportExporter {
    suspend fun export(movimientos: List<Movimiento>): Uri
}

/** Escribe el CSV en caché y expone únicamente un Uri seguro mediante FileProvider. */
class ReportExporter(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : MovementReportExporter {
    private val appContext = context.applicationContext

    override suspend fun export(movimientos: List<Movimiento>): Uri = withContext(ioDispatcher) {
        val reportsDirectory = File(appContext.cacheDir, "reports").apply {
            if (!exists() && !mkdirs()) {
                throw IllegalStateException("No se pudo crear el directorio temporal de reportes.")
            }
        }
        val reportFile = File(reportsDirectory, "movimientos-${System.currentTimeMillis()}.csv")
        reportFile.writeText(movimientosToCsv(movimientos), Charsets.UTF_8)
        FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            reportFile
        )
    }
}
