package com.example.print

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.FutsalMatch
import com.example.data.model.GroupStandingsResult
import com.example.data.model.MatchEvent
import com.example.data.model.MatchEventType
import com.example.data.model.MatchStatus
import com.example.data.model.Player
import com.example.data.model.PlayerPosition
import com.example.data.model.StandingRow
import com.example.data.model.Team
import com.example.data.model.TopScorerRow
import com.example.data.model.Tournament
import com.example.ui.components.TeamCrestImageHelper
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MatchSheetData(
    val tournament: Tournament,
    val match: FutsalMatch,
    val homeTeam: Team?,
    val awayTeam: Team?,
    val homePlayers: List<Player>,
    val awayPlayers: List<Player>,
    val events: List<MatchEvent>,
    val appLogoBase64: String = ""
)

object MatchSheetPrinter {

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    fun printMatchSheet(context: Context, data: MatchSheetData): Boolean {
        val activity = context.findActivity() ?: return false
        val printManager = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            ?: return false
        val jobName = "Planilla_${data.match.homeTeamName}_vs_${data.match.awayTeamName}"
            .replace(" ", "_")
            .take(50)

        val adapter = object : PrintDocumentAdapter() {
            private var pdfDocument: PrintedPdfDocument? = null

            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                pdfDocument = PrintedPdfDocument(activity, newAttributes)
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val doc = pdfDocument ?: return
                val page = doc.startPage(0)
                if (cancellationSignal?.isCanceled == true) {
                    doc.close()
                    callback.onWriteCancelled()
                    return
                }
                drawMatchSheetPage(
                    context = activity,
                    canvas = page.canvas,
                    pageWidth = page.info.pageWidth.toFloat(),
                    pageHeight = page.info.pageHeight.toFloat(),
                    data = data
                )
                doc.finishPage(page)

                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        doc.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.localizedMessage)
                } finally {
                    doc.close()
                    pdfDocument = null
                }
            }
        }

        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()

        printManager.print(jobName, adapter, attributes)
        return true
    }

    fun writeMatchSheetPdfToUri(
        context: Context,
        destinationUri: android.net.Uri,
        data: MatchSheetData
    ): Boolean {
        return try {
            val pdf = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = pdf.startPage(pageInfo)
            drawMatchSheetPage(context, page.canvas, 595f, 842f, data)
            pdf.finishPage(page)

            context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                pdf.writeTo(out)
            } ?: run {
                pdf.close()
                return false
            }
            pdf.close()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shareMatchSheetPdf(context: Context, data: MatchSheetData): Boolean {
        return try {
            val cacheDir = File(context.cacheDir, "planillas").apply { mkdirs() }
            val safeName = "Planilla_${data.match.id.take(12)}.pdf"
            val pdfFile = File(cacheDir, safeName)

            val pdf = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = pdf.startPage(pageInfo)
            drawMatchSheetPage(context, page.canvas, 595f, 842f, data)
            pdf.finishPage(page)

            FileOutputStream(pdfFile).use { out ->
                pdf.writeTo(out)
            }
            pdf.close()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    "Planilla de Juego: ${data.match.homeTeamName} vs ${data.match.awayTeamName}"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Compartir planilla de juego")
            if (context !is Activity) {
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun printStandingsReport(
        context: Context,
        tournament: Tournament,
        standings: List<StandingRow>,
        topScorers: List<TopScorerRow>,
        appLogoBase64: String = "",
        categoryLabel: String = "",
        groupStandings: GroupStandingsResult? = null
    ): Boolean {
        val activity = context.findActivity() ?: return false
        val printManager = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            ?: return false
        val jobName = "Tabla_${tournament.name.replace(" ", "_").take(35)}"

        val adapter = object : PrintDocumentAdapter() {
            private var pdfDocument: PrintedPdfDocument? = null

            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                pdfDocument = PrintedPdfDocument(activity, newAttributes)
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val doc = pdfDocument ?: return
                val page = doc.startPage(0)
                drawStandingsPage(
                    context = activity,
                    canvas = page.canvas,
                    pageWidth = page.info.pageWidth.toFloat(),
                    pageHeight = page.info.pageHeight.toFloat(),
                    tournament = tournament,
                    standings = standings,
                    topScorers = topScorers,
                    appLogoBase64 = appLogoBase64,
                    categoryLabel = categoryLabel,
                    groupStandings = groupStandings
                )
                doc.finishPage(page)

                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        doc.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.localizedMessage)
                } finally {
                    doc.close()
                    pdfDocument = null
                }
            }
        }

        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()

        printManager.print(jobName, adapter, attributes)
        return true
    }

    private fun drawMatchSheetPage(
        context: Context,
        canvas: Canvas,
        pageWidth: Float,
        pageHeight: Float,
        data: MatchSheetData
    ) {
        val margin = 24f
        val contentWidth = pageWidth - margin * 2

        val bgWhite = Paint().apply { color = Color.WHITE }
        canvas.drawRect(0f, 0f, pageWidth, pageHeight, bgWhite)

        val headerBg = Paint().apply { color = Color.parseColor("#09331F") }
        val goldPaint = Paint().apply { color = Color.parseColor("#F59E0B") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val darkBorderPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val tableHeaderBg = Paint().apply { color = Color.parseColor("#E2EFE9") }
        val zebraBg = Paint().apply { color = Color.parseColor("#F8FAFC") }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D1FAE5")
            textSize = 9.5f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 8.2f
        }
        val cellBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 8.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#09331F")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        // 1. Header Banner
        var y = margin
        val headerHeight = 54f
        canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + headerHeight), 6f, 6f, headerBg)
        canvas.drawRect(margin, y + headerHeight - 3f, pageWidth - margin, y + headerHeight, goldPaint)

        val appLogoBmp = TeamCrestImageHelper.decodeAppLogoOrDefault(context, data.appLogoBase64)
        val titleStartX = if (appLogoBmp != null) {
            val logoRect = RectF(margin + 10f, y + 9f, margin + 44f, y + 43f)
            canvas.drawRoundRect(logoRect, 5f, 5f, bgWhite)
            canvas.drawBitmap(appLogoBmp, null, logoRect, null)
            margin + 52f
        } else {
            margin + 12f
        }

        val fallbackCat = data.tournament.resolvedCategories().firstOrNull().orEmpty()
        val matchCategory = data.match.resolvedCategory(fallbackCat)
        canvas.drawText("PLANILLA OFICIAL DE JUEGO • FUTSAL", titleStartX, y + 20f, titlePaint)
        canvas.drawText(
            "${data.tournament.name.take(26)} • Cat. $matchCategory • Temp. ${data.tournament.season}",
            titleStartX,
            y + 36f,
            subtitlePaint
        )

        val dateFmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        val dateText = if (data.match.scheduledMillis > 0L) {
            dateFmt.format(Date(data.match.scheduledMillis))
        } else {
            "Fecha por definir"
        }
        val rightSubtitle = Paint(subtitlePaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText(data.match.stageLabel.uppercase(), pageWidth - margin - 12f, y + 20f, rightSubtitle)
        canvas.drawText(dateText, pageWidth - margin - 12f, y + 36f, rightSubtitle)

        y += headerHeight + 8f

        // 2. Match Meta Strip
        val metaHeight = 28f
        canvas.drawRect(margin, y, pageWidth - margin, y + metaHeight, borderPaint)
        val venueStr = data.match.venue.ifBlank { data.tournament.venue.ifBlank { "__________________" } }
        val refStr = data.match.refereeName.ifBlank { "______________________" }
        val statusStr = MatchStatus.fromRaw(data.match.status).label
        canvas.drawText("CANCHA: $venueStr", margin + 8f, y + 18f, cellBoldPaint)
        canvas.drawText("ÁRBITRO: $refStr", margin + contentWidth * 0.42f, y + 18f, cellBoldPaint)
        canvas.drawText("ESTADO: $statusStr", margin + contentWidth * 0.78f, y + 18f, cellBoldPaint)

        y += metaHeight + 8f

        // 3. Scoreboard Box (with team crests)
        val scoreBoxHeight = 60f
        canvas.drawRect(margin, y, pageWidth - margin, y + scoreBoxHeight, darkBorderPaint)
        val midX = pageWidth / 2f

        val isScheduled = MatchStatus.fromRaw(data.match.status) == MatchStatus.PROGRAMADO
        val homeScoreText = if (isScheduled) "[   ]" else data.match.homeGoals.toString()
        val awayScoreText = if (isScheduled) "[   ]" else data.match.awayGoals.toString()

        val homeNamePaint = Paint(valuePaint).apply { textSize = 11f }
        val awayNamePaint = Paint(valuePaint).apply { textSize = 11f; textAlign = Paint.Align.RIGHT }

        val crestSize = 32f
        val homeCrestBmp = data.homeTeam?.crestBase64?.let { TeamCrestImageHelper.decodeCrestBitmap(it) }
        val homeTextX = if (homeCrestBmp != null) {
            val dest = RectF(margin + 10f, y + 14f, margin + 10f + crestSize, y + 14f + crestSize)
            canvas.drawBitmap(homeCrestBmp, null, dest, null)
            margin + 18f + crestSize
        } else {
            margin + 10f
        }
        canvas.drawText("LOCAL", homeTextX, y + 20f, labelPaint)
        canvas.drawText(data.match.homeTeamName.take(22), homeTextX, y + 36f, homeNamePaint)
        val homeCoachStr = data.homeTeam?.coachName.orEmpty().let { if (it.isNotBlank()) "DT: $it" else "DT: ____________" }
        canvas.drawText(homeCoachStr.take(26), homeTextX, y + 50f, cellPaint)

        val rightLabelPaint = Paint(labelPaint).apply { textAlign = Paint.Align.RIGHT }
        val rightCellPaint = Paint(cellPaint).apply { textAlign = Paint.Align.RIGHT }
        val awayCrestBmp = data.awayTeam?.crestBase64?.let { TeamCrestImageHelper.decodeCrestBitmap(it) }
        val awayTextX = if (awayCrestBmp != null) {
            val dest = RectF(pageWidth - margin - 10f - crestSize, y + 14f, pageWidth - margin - 10f, y + 14f + crestSize)
            canvas.drawBitmap(awayCrestBmp, null, dest, null)
            pageWidth - margin - 18f - crestSize
        } else {
            pageWidth - margin - 10f
        }
        canvas.drawText("VISITANTE", awayTextX, y + 20f, rightLabelPaint)
        canvas.drawText(data.match.awayTeamName.take(22), awayTextX, y + 36f, awayNamePaint)
        val awayCoachStr = data.awayTeam?.coachName.orEmpty().let { if (it.isNotBlank()) "DT: $it" else "DT: ____________" }
        canvas.drawText(awayCoachStr.take(26), awayTextX, y + 50f, rightCellPaint)

        canvas.drawText("$homeScoreText  -  $awayScoreText", midX, y + 36f, scorePaint)
        y += scoreBoxHeight + 10f

        // 4. Side-by-Side Team Roster Tables
        val colGap = 10f
        val tableWidth = (contentWidth - colGap) / 2f
        val defaultMax = data.tournament.maxPlayersPerTeam.toInt().coerceIn(5, 30)
        val homeMax = data.homeTeam?.maxPlayers?.toInt()?.coerceIn(5, 30) ?: defaultMax
        val awayMax = data.awayTeam?.maxPlayers?.toInt()?.coerceIn(5, 30) ?: defaultMax
        val rowCount = maxOf(homeMax, awayMax, data.homePlayers.size, data.awayPlayers.size)
        val rowHeight = (430f / rowCount).coerceIn(13f, 20f)
        val rosterHeaderHeight = 34f

        val homeEvents = data.events.filter { it.teamId == data.match.homeTeamId }
        val awayEvents = data.events.filter { it.teamId == data.match.awayTeamId }

        drawRosterTable(
            canvas = canvas,
            startX = margin,
            startY = y,
            width = tableWidth,
            title = "NÓMINA LOCAL: ${data.match.homeTeamName.take(20)}",
            coach = data.homeTeam?.coachName.orEmpty(),
            players = data.homePlayers,
            teamEvents = homeEvents,
            rowCount = rowCount,
            rowHeight = rowHeight,
            headerHeight = rosterHeaderHeight,
            headerBg = tableHeaderBg,
            zebraBg = zebraBg,
            borderPaint = borderPaint,
            labelPaint = labelPaint,
            cellPaint = cellPaint,
            cellBoldPaint = cellBoldPaint
        )

        drawRosterTable(
            canvas = canvas,
            startX = margin + tableWidth + colGap,
            startY = y,
            width = tableWidth,
            title = "NÓMINA VISITANTE: ${data.match.awayTeamName.take(18)}",
            coach = data.awayTeam?.coachName.orEmpty(),
            players = data.awayPlayers,
            teamEvents = awayEvents,
            rowCount = rowCount,
            rowHeight = rowHeight,
            headerHeight = rosterHeaderHeight,
            headerBg = tableHeaderBg,
            zebraBg = zebraBg,
            borderPaint = borderPaint,
            labelPaint = labelPaint,
            cellPaint = cellPaint,
            cellBoldPaint = cellBoldPaint
        )

        y += rosterHeaderHeight + (rowCount * rowHeight) + 12f

        // 5. Match Events Summary & Notes (adaptively sized to remaining page space)
        val footerReserve = 66f
        val remainingForNotes = (pageHeight - margin - footerReserve - y).coerceAtLeast(60f)
        canvas.drawRect(margin, y, pageWidth - margin, y + remainingForNotes, borderPaint)
        canvas.drawRect(margin, y, pageWidth - margin, y + 18f, tableHeaderBg)
        canvas.drawText(
            "INCIDENCIAS DEL PARTIDO (GOLES, TARJETAS Y OBSERVACIONES)",
            margin + 8f,
            y + 12f,
            labelPaint
        )

        var evY = y + 32f
        if (data.events.isNotEmpty()) {
            val maxLines = ((remainingForNotes - 36f) / 14f).toInt().coerceAtLeast(1)
            data.events.sortedBy { it.minute }.take(maxLines).forEach { ev ->
                val teamLabel = if (ev.teamId == data.match.homeTeamId) {
                    data.homeTeam?.shortName ?: "LOC"
                } else {
                    data.awayTeam?.shortName ?: "VIS"
                }
                val evLabel = MatchEventType.fromRaw(ev.eventType).label
                val ownGoalSuffix = if (ev.ownGoal) " (Autogol)" else ""
                canvas.drawText(
                    "${ev.minute}'  [$teamLabel]  $evLabel$ownGoalSuffix — #${ev.jerseyNumber} ${ev.playerName}",
                    margin + 8f,
                    evY,
                    cellPaint
                )
                evY += 14f
            }
        } else {
            // Ruled lines for manual writing
            while (evY < y + remainingForNotes - 10f) {
                canvas.drawLine(margin + 8f, evY, pageWidth - margin - 8f, evY, borderPaint)
                evY += 18f
            }
        }
        if (data.match.notes.isNotBlank() && evY < y + remainingForNotes - 8f) {
            canvas.drawText("Notas: ${data.match.notes.take(90)}", margin + 8f, evY, cellBoldPaint)
        }

        // 6. Signature Footer
        val sigY = pageHeight - margin - 24f
        val sigLabels = listOf(
            "Firma Capitán Local",
            "Firma Capitán Visitante",
            "Firma Árbitro Principal",
            "Firma Planillero / Mesa"
        )
        val sigSlotW = contentWidth / sigLabels.size
        val sigLabelPaint = Paint(labelPaint).apply { textAlign = Paint.Align.CENTER }
        sigLabels.forEachIndexed { idx, label ->
            val sx = margin + idx * sigSlotW + 8f
            val ex = margin + (idx + 1) * sigSlotW - 8f
            canvas.drawLine(sx, sigY, ex, sigY, darkBorderPaint)
            canvas.drawText(label, (sx + ex) / 2f, sigY + 12f, sigLabelPaint)
        }
    }

    private fun drawRosterTable(
        canvas: Canvas,
        startX: Float,
        startY: Float,
        width: Float,
        title: String,
        coach: String,
        players: List<Player>,
        teamEvents: List<MatchEvent>,
        rowCount: Int,
        rowHeight: Float,
        headerHeight: Float,
        headerBg: Paint,
        zebraBg: Paint,
        borderPaint: Paint,
        labelPaint: Paint,
        cellPaint: Paint,
        cellBoldPaint: Paint
    ) {
        // Title bar + column header
        canvas.drawRect(startX, startY, startX + width, startY + headerHeight, headerBg)
        canvas.drawRect(startX, startY, startX + width, startY + headerHeight, borderPaint)
        canvas.drawText(title, startX + 6f, startY + 13f, cellBoldPaint)
        if (coach.isNotBlank()) {
            val rightSmall = Paint(cellPaint).apply { textSize = 7f; textAlign = Paint.Align.RIGHT }
            canvas.drawText("DT: ${coach.take(16)}", startX + width - 6f, startY + 13f, rightSmall)
        }

        // Columns: N° | Jugador | C.I. | F.Nac | Pos | G | TA | TR | Firma
        val colWidths = floatArrayOf(
            width * 0.075f, // N°
            width * 0.285f, // Jugador
            width * 0.160f, // C.I.
            width * 0.165f, // F.Nac
            width * 0.070f, // Pos
            width * 0.050f, // G
            width * 0.055f, // TA
            width * 0.055f, // TR
            width * 0.085f  // Firma
        )
        val headers = listOf("N°", "Jugador", "C.I.", "F.Nac", "Pos", "G", "TA", "TR", "Firma")
        val headerLabelPaint = Paint(labelPaint).apply { textSize = 6.8f }
        val rosterCellPaint = Paint(cellPaint).apply { textSize = 6.8f }
        val rosterBoldPaint = Paint(cellBoldPaint).apply { textSize = 6.8f }
        val colHeaderY = startY + 29f
        canvas.drawLine(startX, startY + 18f, startX + width, startY + 18f, borderPaint)

        var cx = startX
        headers.forEachIndexed { idx, h ->
            canvas.drawText(h, cx + 2f, colHeaderY, headerLabelPaint)
            cx += colWidths[idx]
        }

        val sortedPlayers = players.sortedBy { it.jerseyNumber }
        var rowY = startY + headerHeight
        for (i in 0 until rowCount) {
            if (i % 2 == 1) {
                canvas.drawRect(startX, rowY, startX + width, rowY + rowHeight, zebraBg)
            }
            canvas.drawRect(startX, rowY, startX + width, rowY + rowHeight, borderPaint)

            val player = sortedPlayers.getOrNull(i)
            var x = startX
            for (c in colWidths.indices) {
                if (c > 0) {
                    canvas.drawLine(x, startY + 18f, x, rowY + rowHeight, borderPaint)
                }
                if (player != null) {
                    val pEvents = teamEvents.filter { it.playerId == player.id }
                    val goals = pEvents.count {
                        MatchEventType.fromRaw(it.eventType) == MatchEventType.GOL && !it.ownGoal
                    }
                    val yellows = pEvents.count {
                        MatchEventType.fromRaw(it.eventType) == MatchEventType.AMARILLA
                    }
                    val reds = pEvents.count {
                        MatchEventType.fromRaw(it.eventType) == MatchEventType.ROJA
                    }
                    val posCode = PlayerPosition.fromRaw(player.position).shortCode
                    val capMark = if (player.captain) " (C)" else ""
                    val text = when (c) {
                        0 -> player.jerseyNumber.toString()
                        1 -> (player.name + capMark).take(15)
                        2 -> player.nationalId.take(11)
                        3 -> player.birthDate.take(10)
                        4 -> posCode
                        5 -> if (goals > 0) goals.toString() else ""
                        6 -> if (yellows > 0) yellows.toString() else ""
                        7 -> if (reds > 0) reds.toString() else ""
                        else -> ""
                    }
                    canvas.drawText(text, x + 2f, rowY + rowHeight * 0.72f, if (c == 0) rosterBoldPaint else rosterCellPaint)
                }
                x += colWidths[c]
            }
            rowY += rowHeight
        }
    }

    private fun drawStandingsPage(
        context: Context,
        canvas: Canvas,
        pageWidth: Float,
        pageHeight: Float,
        tournament: Tournament,
        standings: List<StandingRow>,
        topScorers: List<TopScorerRow>,
        appLogoBase64: String = "",
        categoryLabel: String = "",
        groupStandings: GroupStandingsResult? = null
    ) {
        val margin = 28f
        val contentWidth = pageWidth - margin * 2

        canvas.drawRect(0f, 0f, pageWidth, pageHeight, Paint().apply { color = Color.WHITE })
        val headerBg = Paint().apply { color = Color.parseColor("#09331F") }
        val tableHeaderBg = Paint().apply { color = Color.parseColor("#E2EFE9") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D1FAE5")
            textSize = 10f
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 9.5f
        }

        var y = margin
        canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 54f), 6f, 6f, headerBg)
        val appLogoBmp = TeamCrestImageHelper.decodeAppLogoOrDefault(context, appLogoBase64)
        val titleStartX = if (appLogoBmp != null) {
            val logoRect = RectF(margin + 10f, y + 10f, margin + 44f, y + 44f)
            canvas.drawRoundRect(logoRect, 5f, 5f, Paint().apply { color = Color.WHITE })
            canvas.drawBitmap(appLogoBmp, null, logoRect, null)
            margin + 54f
        } else {
            margin + 14f
        }
        val subtitleText = buildString {
            append(tournament.name)
            if (categoryLabel.isNotBlank()) append(" • Cat. $categoryLabel")
            append(" • Temporada ${tournament.season}")
        }
        canvas.drawText("TABLA DE POSICIONES Y GOLEADORES", titleStartX, y + 22f, titlePaint)
        canvas.drawText(subtitleText, titleStartX, y + 40f, subPaint)
        y += 68f

        val rowH = 22f
        val cols = listOf("#", "Equipo", "PJ", "PG", "PE", "PP", "GF", "GC", "DG", "PTS")
        val widths = floatArrayOf(0.06f, 0.36f, 0.07f, 0.07f, 0.07f, 0.07f, 0.07f, 0.07f, 0.08f, 0.08f)

        fun drawStandingRows(sectionTitle: String, rows: List<StandingRow>, maxRows: Int) {
            if (y + rowH * 2 > pageHeight - margin) return
            canvas.drawText(sectionTitle, margin, y, boldPaint)
            y += 8f
            canvas.drawRect(margin, y, pageWidth - margin, y + rowH, tableHeaderBg)
            canvas.drawRect(margin, y, pageWidth - margin, y + rowH, borderPaint)

            var cx = margin
            cols.forEachIndexed { idx, col ->
                canvas.drawText(col, cx + 4f, y + 15f, boldPaint)
                cx += contentWidth * widths[idx]
            }
            y += rowH

            rows.take(maxRows).forEach { row ->
                if (y + rowH > pageHeight - margin) return@forEach
                canvas.drawRect(margin, y, pageWidth - margin, y + rowH, borderPaint)
                val vals = listOf(
                    row.rank.toString(),
                    row.team.name.take(24),
                    row.played.toString(),
                    row.won.toString(),
                    row.drawn.toString(),
                    row.lost.toString(),
                    row.goalsFor.toString(),
                    row.goalsAgainst.toString(),
                    if (row.goalDifference > 0) "+${row.goalDifference}" else row.goalDifference.toString(),
                    row.points.toString()
                )
                var x = margin
                vals.forEachIndexed { idx, v ->
                    canvas.drawText(v, x + 4f, y + 15f, if (idx == 0 || idx == 9) boldPaint else cellPaint)
                    x += contentWidth * widths[idx]
                }
                y += rowH
            }
            y += 14f
        }

        if (tournament.resolvedFormat().isTwoGroups && groupStandings != null) {
            if (groupStandings.groupA.isNotEmpty()) {
                drawStandingRows("GRUPO A (CLASIFICAN TOP 2)", groupStandings.groupA, 8)
            }
            if (groupStandings.groupB.isNotEmpty()) {
                drawStandingRows("GRUPO B (CLASIFICAN TOP 2)", groupStandings.groupB, 8)
            }
        } else {
            drawStandingRows("CLASIFICACIÓN GENERAL", standings, 16)
        }

        y += 8f
        if (topScorers.isNotEmpty() && y < pageHeight - 100f) {
            canvas.drawText("TABLA DE GOLEADORES", margin, y, boldPaint)
            y += 8f
            canvas.drawRect(margin, y, pageWidth - margin, y + rowH, tableHeaderBg)
            canvas.drawRect(margin, y, pageWidth - margin, y + rowH, borderPaint)
            canvas.drawText("#", margin + 4f, y + 15f, boldPaint)
            canvas.drawText("Jugador", margin + 32f, y + 15f, boldPaint)
            canvas.drawText("Equipo", margin + 250f, y + 15f, boldPaint)
            canvas.drawText("Goles", pageWidth - margin - 45f, y + 15f, boldPaint)
            y += rowH

            topScorers.take(10).forEach { sc ->
                if (y + rowH > pageHeight - margin) return@forEach
                canvas.drawRect(margin, y, pageWidth - margin, y + rowH, borderPaint)
                canvas.drawText(sc.rank.toString(), margin + 4f, y + 15f, boldPaint)
                canvas.drawText("#${sc.jerseyNumber} ${sc.playerName.take(26)}", margin + 32f, y + 15f, cellPaint)
                canvas.drawText(sc.team?.name?.take(22) ?: "-", margin + 250f, y + 15f, cellPaint)
                canvas.drawText(sc.goals.toString(), pageWidth - margin - 45f, y + 15f, boldPaint)
                y += rowH
            }
        }
    }
}
