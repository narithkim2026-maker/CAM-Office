package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class OfficeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userRoot(uid: String) = db.collection("users").document(uid)
    private fun docsCol(uid: String) = userRoot(uid).collection("documents")
    private fun docRef(uid: String, docId: String) = docsCol(uid).document(docId)
    private fun prefsRef(uid: String) = userRoot(uid).collection("settings").document("preferences")

    private fun safeId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    private inline fun <T> observeSafe(
        uid: String,
        path: String,
        crossinline flowProvider: () -> Flow<T>
    ): Flow<T> = flow {
        emitAll(
            flowProvider().catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val ex = firestoreError ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(ex, OperationType.LIST, path)
                }
                throw error
            }
        )
    }

    // --- Observers ---
    fun observeDocuments(userId: String): Flow<List<OfficeDocument>> =
        observeSafe(userId, "users/$userId/documents") {
            docsCol(userId).snapshots().map { snapshot ->
                snapshot.toObjects(OfficeDocument::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        }

    fun observePreferences(userId: String): Flow<UserPreferences> =
        observeSafe(userId, "users/$userId/settings/preferences") {
            prefsRef(userId).snapshots().map { snapshot ->
                snapshot.toObject(UserPreferences::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserPreferences(userId = userId)
            }
        }

    fun observeWriterBlocks(userId: String, docId: String): Flow<List<WriterBlock>> =
        observeSafe(userId, "users/$userId/documents/$docId/blocks") {
            docRef(userId, docId).collection("blocks")
                .orderBy("order", Query.Direction.ASCENDING)
                .snapshots()
                .map { it.toObjects(WriterBlock::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    fun observeSheetCells(userId: String, docId: String): Flow<List<SheetCell>> =
        observeSafe(userId, "users/$userId/documents/$docId/cells") {
            docRef(userId, docId).collection("cells")
                .snapshots()
                .map { it.toObjects(SheetCell::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    fun observeSlides(userId: String, docId: String): Flow<List<PresentationSlide>> =
        observeSafe(userId, "users/$userId/documents/$docId/slides") {
            docRef(userId, docId).collection("slides")
                .orderBy("order", Query.Direction.ASCENDING)
                .snapshots()
                .map { it.toObjects(PresentationSlide::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    fun observePdfAnnotations(userId: String, docId: String): Flow<List<PdfAnnotation>> =
        observeSafe(userId, "users/$userId/documents/$docId/annotations") {
            docRef(userId, docId).collection("annotations")
                .snapshots()
                .map { it.toObjects(PdfAnnotation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    fun observeComments(userId: String, docId: String): Flow<List<DocComment>> =
        observeSafe(userId, "users/$userId/documents/$docId/comments") {
            docRef(userId, docId).collection("comments")
                .snapshots()
                .map { it.toObjects(DocComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    // --- Preferences ---
    suspend fun savePreferences(
        darkMode: Boolean? = null,
        autoSave: Boolean? = null,
        showRuler: Boolean? = null,
        showStatusBar: Boolean? = null,
        ribbonCompact: Boolean? = null,
        defaultZoom: Long? = null
    ): Result<Unit> {
        var path = "users/unknown/settings/preferences"
        return try {
            val uid = requireUserId()
            val ref = prefsRef(uid)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "darkMode" to (darkMode ?: false),
                    "autoSave" to (autoSave ?: true),
                    "showRuler" to (showRuler ?: true),
                    "showStatusBar" to (showStatusBar ?: true),
                    "ribbonCompact" to (ribbonCompact ?: false),
                    "defaultZoom" to (defaultZoom ?: 100L).coerceIn(50L, 250L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
                darkMode?.let { updates["darkMode"] = it }
                autoSave?.let { updates["autoSave"] = it }
                showRuler?.let { updates["showRuler"] = it }
                showStatusBar?.let { updates["showStatusBar"] = it }
                ribbonCompact?.let { updates["ribbonCompact"] = it }
                defaultZoom?.let { updates["defaultZoom"] = it.coerceIn(50L, 250L) }
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Document CRUD ---
    suspend fun createDocument(
        title: String,
        docType: DocType,
        folder: String = "My Documents",
        templateId: String? = null
    ): Result<OfficeDocument> {
        var path = "users/unknown/documents"
        return try {
            val uid = requireUserId()
            val docId = safeId("doc")
            val ref = docRef(uid, docId)
            path = ref.path
            val safeTitle = title.trim().ifBlank { "Untitled ${docType.displayName}" }.take(160)
            val safeFolder = folder.trim().ifBlank { "My Documents" }.take(80)
            val sheetList = if (docType == DocType.SPREADSHEET) listOf("Sheet1", "Sheet2") else emptyList()
            val initialPageCount = when (docType) {
                DocType.PDF -> 3L
                DocType.PRESENTATION -> if (templateId != null) 4L else 1L
                else -> 1L
            }
            val initialThemeId = if (docType == DocType.WRITER) "CLASSIC|A4|P|N|NONE" else "CLASSIC"
            val payload = mapOf(
                "userId" to uid,
                "title" to safeTitle,
                "docType" to docType.name,
                "folder" to safeFolder,
                "starred" to false,
                "trashed" to false,
                "tags" to listOf(docType.shortLabel.lowercase()),
                "previewText" to defaultPreviewFor(docType, templateId),
                "wordCount" to 0L,
                "pageCount" to initialPageCount,
                "zoomPercent" to 100L,
                "themeId" to initialThemeId,
                "sheetNames" to sheetList,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()

            // Seed initial real subcollection content based on module / template
            when (docType) {
                DocType.WRITER -> seedWriterContent(uid, docId, safeTitle, templateId)
                DocType.SPREADSHEET -> seedSpreadsheetContent(uid, docId, templateId)
                DocType.PRESENTATION -> seedPresentationContent(uid, docId, safeTitle, templateId)
                DocType.PDF -> seedPdfContent(uid, docId, templateId)
            }

            Result.success(
                OfficeDocument(
                    id = docId,
                    userId = uid,
                    title = safeTitle,
                    docType = docType.name,
                    folder = safeFolder,
                    previewText = defaultPreviewFor(docType, templateId),
                    pageCount = initialPageCount,
                    themeId = initialThemeId,
                    sheetNames = sheetList
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private fun defaultPreviewFor(type: DocType, templateId: String?): String = when (type) {
        DocType.WRITER -> when (templateId) {
            "tpl_exec_report" -> "Quarterly leadership briefing with milestones, KPI table, and action owners."
            "tpl_meeting_notes" -> "Structured agenda, key decisions, and tracked follow-up checklist."
            "tpl_resume" -> "Clean executive resume layout with experience and technical skills."
            else -> "Blank rich text document ready for formatting, headings, tables, and comments."
        }
        DocType.SPREADSHEET -> when (templateId) {
            "tpl_q4_budget" -> "Department budget with live SUM, AVERAGE, and variance percentage formulas."
            "tpl_sales_tracker" -> "Regional pipeline tracker with revenue formulas and chart visualization."
            else -> "Interactive multi-sheet workbook with real formula evaluation engine."
        }
        DocType.PRESENTATION -> when (templateId) {
            "tpl_strategy_deck" -> "Executive 4-slide keynote deck with dark cover, KPI cards, and speaker notes."
            "tpl_product_pitch" -> "Product launch deck featuring cover art, vision, roadmap, and closing."
            else -> "16:9 widescreen slide deck ready for themes, transitions, and presenter mode."
        }
        DocType.PDF -> when (templateId) {
            "tpl_vendor_pdf" -> "3-page service agreement ready for highlights, stamps, and handwritten signature."
            "tpl_invoice_pdf" -> "Formal project invoice ready for review notes and PAID/APPROVED stamps."
            else -> "Multi-page PDF studio with highlighters, stamps, sticky notes, and stylus signing."
        }
    }

    suspend fun updateDocumentMeta(
        docId: String,
        title: String? = null,
        folder: String? = null,
        starred: Boolean? = null,
        trashed: Boolean? = null,
        previewText: String? = null,
        wordCount: Long? = null,
        pageCount: Long? = null,
        zoomPercent: Long? = null,
        themeId: String? = null,
        sheetNames: List<String>? = null
    ): Result<Unit> {
        var path = "users/unknown/documents/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank()) { "Document ID cannot be blank" }
            val ref = docRef(uid, docId)
            path = ref.path
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            title?.let { updates["title"] = it.trim().ifBlank { "Untitled" }.take(160) }
            folder?.let { updates["folder"] = it.trim().ifBlank { "My Documents" }.take(80) }
            starred?.let { updates["starred"] = it }
            trashed?.let { updates["trashed"] = it }
            previewText?.let { updates["previewText"] = it.take(300) }
            wordCount?.let { updates["wordCount"] = it.coerceIn(0L, 10_000_000L) }
            pageCount?.let { updates["pageCount"] = it.coerceIn(1L, 10_000L) }
            zoomPercent?.let { updates["zoomPercent"] = it.coerceIn(50L, 250L) }
            themeId?.let { updates["themeId"] = it.take(40) }
            sheetNames?.let { updates["sheetNames"] = it.take(8) }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDocumentPermanently(docId: String): Result<Unit> {
        var path = "users/unknown/documents/$docId"
        return try {
            val uid = requireUserId()
            val ref = docRef(uid, docId)
            path = ref.path
            // Delete known subcollection docs first (bounded client cleanup)
            listOf("blocks", "cells", "slides", "annotations", "comments").forEach { sub ->
                val snap = ref.collection(sub).get().await()
                if (snap.documents.isNotEmpty()) {
                    val batch = db.batch()
                    snap.documents.take(400).forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDocumentsBatch(docIds: List<String>): Result<Int> {
        var deleted = 0
        return try {
            docIds.forEach { id ->
                deleteDocumentPermanently(id).onSuccess { deleted++ }
            }
            Result.success(deleted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun duplicateDocument(source: OfficeDocument): Result<OfficeDocument> =
        createDocument(
            title = "${source.title} (Copy)",
            docType = source.type,
            folder = source.folder,
            templateId = null
        )

    // --- Writer Block CRUD ---
    private fun blockMap(block: WriterBlock, includeCreated: Boolean): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "order" to block.order.coerceIn(0L, 50_000L),
            "blockType" to BlockType.fromRaw(block.blockType).name,
            "text" to block.text.take(10_000),
            "bold" to block.bold,
            "italic" to block.italic,
            "underline" to block.underline,
            "strikethrough" to block.strikethrough,
            "fontSize" to block.fontSize.coerceIn(8L, 64L),
            "fontFamily" to DocFontFamily.fromRaw(block.fontFamily).name,
            "align" to TextAlignMode.fromRaw(block.align).name,
            "textColorHex" to block.textColorHex.take(12),
            "highlightHex" to block.highlightHex.take(12),
            "checked" to block.checked,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (includeCreated) map["createdAt"] = FieldValue.serverTimestamp()
        return map
    }

    suspend fun upsertWriterBlock(docId: String, block: WriterBlock): Result<String> {
        var path = "users/unknown/documents/$docId/blocks"
        return try {
            val uid = requireUserId()
            val id = block.id.ifBlank { safeId("blk") }
            val ref = docRef(uid, docId).collection("blocks").document(id)
            path = ref.path
            val exists = block.id.isNotBlank() && ref.get().await().exists()
            if (exists) {
                ref.update(blockMap(block, includeCreated = false)).await()
            } else {
                ref.set(blockMap(block, includeCreated = true)).await()
            }
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteWriterBlock(docId: String, blockId: String): Result<Unit> {
        var path = "users/unknown/documents/$docId/blocks/$blockId"
        return try {
            val uid = requireUserId()
            val ref = docRef(uid, docId).collection("blocks").document(blockId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Spreadsheet Cell CRUD ---
    suspend fun upsertSheetCell(docId: String, cell: SheetCell): Result<Unit> {
        val cellId = SpreadsheetEngine.cellDocId(cell.sheetName, cell.row.toInt(), cell.col.toInt())
        var path = "users/unknown/documents/$docId/cells/$cellId"
        return try {
            val uid = requireUserId()
            val ref = docRef(uid, docId).collection("cells").document(cellId)
            path = ref.path
            val existing = ref.get().await()
            val data = mutableMapOf<String, Any>(
                "sheetName" to cell.sheetName.trim().ifBlank { "Sheet1" }.take(40),
                "row" to cell.row.coerceIn(0L, 200L),
                "col" to cell.col.coerceIn(0L, 26L),
                "rawValue" to cell.rawValue.take(500),
                "bold" to cell.bold,
                "italic" to cell.italic,
                "align" to cell.align.takeIf { it in listOf("LEFT", "CENTER", "RIGHT") }.orEmpty().ifEmpty { "LEFT" },
                "bgColorHex" to cell.bgColorHex.take(12),
                "textColorHex" to cell.textColorHex.take(12),
                "numberFormat" to CellNumberFormat.fromRaw(cell.numberFormat).name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                ref.update(data).await()
            } else {
                data["createdAt"] = FieldValue.serverTimestamp()
                ref.set(data).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSheetCell(docId: String, sheetName: String, row: Int, col: Int): Result<Unit> {
        val cellId = SpreadsheetEngine.cellDocId(sheetName, row, col)
        var path = "users/unknown/documents/$docId/cells/$cellId"
        return try {
            val uid = requireUserId()
            val ref = docRef(uid, docId).collection("cells").document(cellId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Presentation Slide CRUD ---
    private fun slideMap(slide: PresentationSlide, includeCreated: Boolean): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "order" to slide.order.coerceIn(0L, 50_000L),
            "layout" to SlideLayoutType.fromRaw(slide.layout).name,
            "title" to slide.title.take(200),
            "subtitle" to slide.subtitle.take(400),
            "bullets" to slide.bullets.take(12).map { it.take(300) },
            "speakerNotes" to slide.speakerNotes.take(4000),
            "accentHex" to slide.accentHex.take(12).ifBlank { "#2563EB" },
            "bgStyle" to SlideBgStyle.fromRaw(slide.bgStyle).name,
            "transition" to SlideTransition.fromRaw(slide.transition).name,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (includeCreated) map["createdAt"] = FieldValue.serverTimestamp()
        return map
    }

    suspend fun upsertSlide(docId: String, slide: PresentationSlide): Result<String> {
        var path = "users/unknown/documents/$docId/slides"
        return try {
            val uid = requireUserId()
            val id = slide.id.ifBlank { safeId("sld") }
            val ref = docRef(uid, docId).collection("slides").document(id)
            path = ref.path
            val exists = slide.id.isNotBlank() && ref.get().await().exists()
            if (exists) {
                ref.update(slideMap(slide, includeCreated = false)).await()
            } else {
                ref.set(slideMap(slide, includeCreated = true)).await()
            }
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSlide(docId: String, slideId: String): Result<Unit> {
        var path = "users/unknown/documents/$docId/slides/$slideId"
        return try {
            val uid = requireUserId()
            val ref = docRef(uid, docId).collection("slides").document(slideId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- PDF Annotation CRUD ---
    suspend fun addPdfAnnotation(docId: String, annotation: PdfAnnotation): Result<String> {
        var path = "users/unknown/documents/$docId/annotations"
        return try {
            val uid = requireUserId()
            val id = safeId("ann")
            val ref = docRef(uid, docId).collection("annotations").document(id)
            path = ref.path
            val payload = mutableMapOf<String, Any>(
                "pageNumber" to annotation.pageNumber.coerceIn(1L, 500L),
                "annType" to PdfAnnType.fromRaw(annotation.annType).name,
                "text" to annotation.text.take(1000),
                "colorHex" to annotation.colorHex.take(12).ifBlank { "#F59E0B" },
                "posX" to annotation.posX.coerceIn(0.0, 1.0),
                "posY" to annotation.posY.coerceIn(0.0, 1.0),
                "widthFrac" to annotation.widthFrac.coerceIn(0.05, 1.0),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (annotation.strokePoints.isNotBlank()) {
                payload["strokePoints"] = annotation.strokePoints.take(12_000)
            }
            ref.set(payload).await()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePdfAnnotation(docId: String, annId: String): Result<Unit> {
        var path = "users/unknown/documents/$docId/annotations/$annId"
        return try {
            val uid = requireUserId()
            val ref = docRef(uid, docId).collection("annotations").document(annId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Review Comments CRUD ---
    suspend fun addComment(docId: String, authorName: String, text: String, anchorLabel: String): Result<Unit> {
        var path = "users/unknown/documents/$docId/comments"
        return try {
            val uid = requireUserId()
            val id = safeId("cmt")
            val ref = docRef(uid, docId).collection("comments").document(id)
            path = ref.path
            ref.set(
                mapOf(
                    "authorName" to authorName.trim().ifBlank { "Reviewer" }.take(100),
                    "text" to text.trim().take(1000),
                    "anchorLabel" to anchorLabel.trim().take(80),
                    "resolved" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleCommentResolved(docId: String, commentId: String, resolved: Boolean): Result<Unit> {
        var path = "users/unknown/documents/$docId/comments/$commentId"
        return try {
            val uid = requireUserId()
            val ref = docRef(uid, docId).collection("comments").document(commentId)
            path = ref.path
            ref.update(mapOf("resolved" to resolved, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(docId: String, commentId: String): Result<Unit> {
        var path = "users/unknown/documents/$docId/comments/$commentId"
        return try {
            val uid = requireUserId()
            val ref = docRef(uid, docId).collection("comments").document(commentId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Real Firestore Starter Seeder ---
    suspend fun createStarterWorkspace(): Result<Unit> = runCatching {
        createDocument("Q4 Executive Report", DocType.WRITER, "Work", "tpl_exec_report").getOrThrow()
        createDocument("Annual Operating Budget", DocType.SPREADSHEET, "Finance", "tpl_q4_budget").getOrThrow()
        createDocument("2027 Product Strategy", DocType.PRESENTATION, "Work", "tpl_strategy_deck").getOrThrow()
        createDocument("Vendor Service Agreement", DocType.PDF, "Legal", "tpl_vendor_pdf").getOrThrow()
    }

    private suspend fun seedWriterContent(uid: String, docId: String, title: String, templateId: String?) {
        val blocks = when (templateId) {
            "tpl_exec_report" -> listOf(
                WriterBlock(order = 0, blockType = BlockType.TITLE.name, text = title, bold = true, fontSize = 26, fontFamily = DocFontFamily.SANS.name),
                WriterBlock(order = 1, blockType = BlockType.CALLOUT.name, text = "Prepared by Operations & Strategy  •  Status: Ready for Review", fontSize = 12, textColorHex = "#1E3A8A", highlightHex = "#EFF6FF"),
                WriterBlock(order = 2, blockType = BlockType.H1.name, text = "1. Executive Summary", bold = true, fontSize = 19),
                WriterBlock(order = 3, blockType = BlockType.PARAGRAPH.name, text = "Overall operational output exceeded targets by 14.2% this quarter, driven by streamlined tablet workflows and improved cross-team document turnaround.", fontSize = 14, fontFamily = DocFontFamily.SERIF.name),
                WriterBlock(order = 4, blockType = BlockType.H2.name, text = "2. Key Milestones", bold = true, fontSize = 16),
                WriterBlock(order = 5, blockType = BlockType.CHECKLIST.name, text = "Finalize regional budget workbook and variance audit", checked = true, fontSize = 14),
                WriterBlock(order = 6, blockType = BlockType.CHECKLIST.name, text = "Circulate signed vendor MSA to Finance and Legal", checked = true, fontSize = 14),
                WriterBlock(order = 7, blockType = BlockType.CHECKLIST.name, text = "Present 2027 tablet suite roadmap to board", checked = false, fontSize = 14),
                WriterBlock(order = 8, blockType = BlockType.TABLE.name, text = "Metric | Target | Actual | Status\nActive Users | 120,000 | 137,400 | Exceeded\nSync Reliability | 99.5% | 99.94% | On Track\nSupport SLA | < 4 hrs | 2.1 hrs | Exceeded", fontSize = 13, fontFamily = DocFontFamily.MONO.name),
                WriterBlock(order = 9, blockType = BlockType.QUOTE.name, text = "Consistency across desktop-class tablet apps turns review cycles from days into minutes.", italic = true, fontSize = 14, fontFamily = DocFontFamily.SERIF.name)
            )
            "tpl_meeting_notes" -> listOf(
                WriterBlock(order = 0, blockType = BlockType.TITLE.name, text = title, bold = true, fontSize = 24),
                WriterBlock(order = 1, blockType = BlockType.H2.name, text = "Agenda", bold = true, fontSize = 16),
                WriterBlock(order = 2, blockType = BlockType.NUMBERED.name, text = "Review Q4 launch readiness metrics", fontSize = 14),
                WriterBlock(order = 3, blockType = BlockType.NUMBERED.name, text = "Approve updated hardware accessory pricing", fontSize = 14),
                WriterBlock(order = 4, blockType = BlockType.H2.name, text = "Action Items", bold = true, fontSize = 16),
                WriterBlock(order = 5, blockType = BlockType.CHECKLIST.name, text = "Share revised slide deck with stakeholders", checked = false, fontSize = 14),
                WriterBlock(order = 6, blockType = BlockType.CHECKLIST.name, text = "Confirm invoice PDF sign-off before Friday", checked = false, fontSize = 14)
            )
            "tpl_resume" -> listOf(
                WriterBlock(order = 0, blockType = BlockType.TITLE.name, text = "Alex Morgan", bold = true, fontSize = 26, align = TextAlignMode.CENTER.name),
                WriterBlock(order = 1, blockType = BlockType.PARAGRAPH.name, text = "Product Operations Lead  •  Singapore  •  alex.morgan@example.com", fontSize = 12, align = TextAlignMode.CENTER.name, textColorHex = "#475569"),
                WriterBlock(order = 2, blockType = BlockType.DIVIDER.name, text = ""),
                WriterBlock(order = 3, blockType = BlockType.H1.name, text = "Experience", bold = true, fontSize = 18),
                WriterBlock(order = 4, blockType = BlockType.BULLET.name, text = "Led tablet productivity rollout across 14 regional offices (2024–Present).", fontSize = 14),
                WriterBlock(order = 5, blockType = BlockType.BULLET.name, text = "Built automated quarterly reporting templates cutting close cycle by 40%.", fontSize = 14)
            )
            else -> listOf(
                WriterBlock(
                    order = 0,
                    blockType = BlockType.PARAGRAPH.name,
                    text = "",
                    bold = false,
                    fontSize = 11,
                    fontFamily = DocFontFamily.SANS.name,
                    textColorHex = "#0F172A",
                    align = TextAlignMode.LEFT.name
                )
            )
        }
        val batch = db.batch()
        blocks.forEach { b ->
            val ref = docRef(uid, docId).collection("blocks").document(safeId("blk"))
            batch.set(ref, blockMap(b, includeCreated = true))
        }
        batch.commit().await()
    }

    suspend fun createWriterWithContent(title: String, bodyText: String): Result<OfficeDocument> {
        val created = createDocument(title.substringBeforeLast(".").ifBlank { title }, DocType.WRITER, "My Documents", null)
        return created.onSuccess { doc ->
            val uid = auth.currentUser?.uid ?: return@onSuccess
            val existing = docRef(uid, doc.id).collection("blocks").get().await()
            val target = existing.documents.firstOrNull()
            if (target != null) {
                target.reference.update(
                    mapOf(
                        "text" to bodyText.take(9800),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                upsertWriterBlock(doc.id, WriterBlock(order = 0, blockType = BlockType.PARAGRAPH.name, text = bodyText.take(9800), fontSize = 11))
            }
            updateDocumentMeta(doc.id, previewText = bodyText.take(140))
        }
    }

    suspend fun createWriterFromParsedDocument(title: String, parsed: ParsedOfficeDocument): Result<OfficeDocument> {
        val cleanTitle = title.substringBeforeLast(".").ifBlank { title }
        val created = createDocument(cleanTitle, DocType.WRITER, "My Documents", null)
        return created.onSuccess { doc ->
            val uid = auth.currentUser?.uid ?: return@onSuccess
            val blocksCol = docRef(uid, doc.id).collection("blocks")
            val existing = blocksCol.get().await()
            if (!existing.isEmpty) {
                val clearBatch = db.batch()
                existing.documents.forEach { clearBatch.delete(it.reference) }
                clearBatch.commit().await()
            }

            val allBlocks = parsed.blocks.ifEmpty {
                listOf(WriterBlock(order = 0, blockType = BlockType.PARAGRAPH.name, text = "", fontSize = 11))
            }
            allBlocks.chunked(380).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { block ->
                    val ref = blocksCol.document(safeId("blk"))
                    batch.set(ref, blockMap(block, includeCreated = true))
                }
                batch.commit().await()
            }

            val preview = allBlocks.firstOrNull {
                val s = com.example.ui.writer.RichBlockCodec.extractPlainSummary(it.text)
                s.isNotBlank() && s != "— Page Break —"
            }?.let { com.example.ui.writer.RichBlockCodec.extractPlainSummary(it.text) }
                ?.replace(Regex("\\s+"), " ")
                ?.take(140)
                ?: parsed.formatLabel

            updateDocumentMeta(
                docId = doc.id,
                previewText = preview,
                wordCount = parsed.wordCount.coerceAtLeast(0L),
                pageCount = parsed.pageCount.coerceIn(1L, 10_000L),
                themeId = parsed.themeId.take(40).ifBlank { "CLASSIC|A4|P|N|NONE" }
            )
        }
    }

    suspend fun createSpreadsheetFromCsv(title: String, csvText: String): Result<OfficeDocument> {
        val created = createDocument(title.substringBeforeLast(".").ifBlank { title }, DocType.SPREADSHEET, "My Documents", null)
        return created.onSuccess { doc ->
            val uid = auth.currentUser?.uid ?: return@onSuccess
            val col = docRef(uid, doc.id).collection("cells")
            val existing = col.get().await()
            val clearBatch = db.batch()
            existing.documents.forEach { clearBatch.delete(it.reference) }
            clearBatch.commit().await()

            val batch = db.batch()
            val rows = csvText.lines().filter { it.isNotBlank() }.take(40)
            rows.forEachIndexed { rIdx, line ->
                val vals = line.split(",").take(12)
                vals.forEachIndexed { cIdx, raw ->
                    val clean = raw.trim().trim('"')
                    val cellId = SpreadsheetEngine.cellDocId("Sheet1", rIdx, cIdx)
                    batch.set(
                        col.document(cellId),
                        mapOf(
                            "sheetName" to "Sheet1",
                            "row" to rIdx.toLong(),
                            "col" to cIdx.toLong(),
                            "rawValue" to clean.take(400),
                            "bold" to (rIdx == 0),
                            "italic" to false,
                            "align" to "LEFT",
                            "bgColorHex" to if (rIdx == 0) "#ECFDF5" else "",
                            "textColorHex" to "#0F172A",
                            "numberFormat" to CellNumberFormat.GENERAL.name,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            updateDocumentMeta(doc.id, previewText = "Imported CSV (${rows.size} rows)")
        }
    }

    private suspend fun seedSpreadsheetContent(uid: String, docId: String, templateId: String?) {
        val seedCells: List<SheetCell> = when (templateId) {
            "tpl_q4_budget" -> listOf(
                SheetCell(sheetName = "Sheet1", row = 0, col = 0, rawValue = "Department", bold = true, bgColorHex = "#ECFDF5", textColorHex = "#065F46"),
                SheetCell(sheetName = "Sheet1", row = 0, col = 1, rawValue = "Planned", bold = true, align = "RIGHT", bgColorHex = "#ECFDF5", textColorHex = "#065F46"),
                SheetCell(sheetName = "Sheet1", row = 0, col = 2, rawValue = "Actual", bold = true, align = "RIGHT", bgColorHex = "#ECFDF5", textColorHex = "#065F46"),
                SheetCell(sheetName = "Sheet1", row = 0, col = 3, rawValue = "Variance", bold = true, align = "RIGHT", bgColorHex = "#ECFDF5", textColorHex = "#065F46"),
                SheetCell(sheetName = "Sheet1", row = 0, col = 4, rawValue = "Var %", bold = true, align = "RIGHT", bgColorHex = "#ECFDF5", textColorHex = "#065F46"),
                SheetCell(sheetName = "Sheet1", row = 1, col = 0, rawValue = "Engineering"),
                SheetCell(sheetName = "Sheet1", row = 1, col = 1, rawValue = "185000", align = "RIGHT", numberFormat = CellNumberFormat.CURRENCY.name),
                SheetCell(sheetName = "Sheet1", row = 1, col = 2, rawValue = "178400", align = "RIGHT", numberFormat = CellNumberFormat.CURRENCY.name),
                SheetCell(sheetName = "Sheet1", row = 1, col = 3, rawValue = "=B2-C2", align = "RIGHT", numberFormat = CellNumberFormat.CURRENCY.name),
                SheetCell(sheetName = "Sheet1", row = 1, col = 4, rawValue = "=(C2-B2)/B2", align = "RIGHT", numberFormat = CellNumberFormat.PERCENT.name),
                SheetCell(sheetName = "Sheet1", row = 2, col = 0, rawValue = "Design & UX"),
                SheetCell(sheetName = "Sheet1", row = 2, col = 1, rawValue = "92000", align = "RIGHT", numberFormat = CellNumberFormat.CURRENCY.name),
                SheetCell(sheetName = "Sheet1", row = 2, col = 2, rawValue = "89500", align = "RIGHT", numberFormat = CellNumberFormat.CURRENCY.name),
                SheetCell(sheetName = "Sheet1", row = 2, col = 3, rawValue = "=B3-C3", align = "RIGHT", numberFormat = CellNumberFormat.CURRENCY.name),
                SheetCell(sheetName = "Sheet1", row = 2, col = 4, rawValue = "=(C3-B3)/B3", align = "RIGHT", numberFormat = CellNumberFormat.PERCENT.name),
                SheetCell(sheetName = "Sheet1", row = 3, col = 0, rawValue = "Marketing"),
                SheetCell(sheetName = "Sheet1", row = 3, col = 1, rawValue = "110000", align = "RIGHT", numberFormat = CellNumberFormat.CURRENCY.name),
                SheetCell(sheetName = "Sheet1", row = 3, col = 2, rawValue = "116200", align = "RIGHT", numberFormat = CellNumberFormat.CURRENCY.name),
                SheetCell(sheetName = "Sheet1", row = 3, col = 3, rawValue = "=B4-C4", align = "RIGHT", numberFormat = CellNumberFormat.CURRENCY.name),
                SheetCell(sheetName = "Sheet1", row = 3, col = 4, rawValue = "=(C4-B4)/B4", align = "RIGHT", numberFormat = CellNumberFormat.PERCENT.name),
                SheetCell(sheetName = "Sheet1", row = 4, col = 0, rawValue = "Operations"),
                SheetCell(sheetName = "Sheet1", row = 4, col = 1, rawValue = "64000", align = "RIGHT", numberFormat = CellNumberFormat.CURRENCY.name),
                SheetCell(sheetName = "Sheet1", row = 4, col = 2, rawValue = "61200", align = "RIGHT", numberFormat = CellNumberFormat.CURRENCY.name),
                SheetCell(sheetName = "Sheet1", row = 4, col = 3, rawValue = "=B5-C5", align = "RIGHT", numberFormat = CellNumberFormat.CURRENCY.name),
                SheetCell(sheetName = "Sheet1", row = 4, col = 4, rawValue = "=(C5-B5)/B5", align = "RIGHT", numberFormat = CellNumberFormat.PERCENT.name),
                SheetCell(sheetName = "Sheet1", row = 5, col = 0, rawValue = "Total", bold = true, bgColorHex = "#F1F5F9"),
                SheetCell(sheetName = "Sheet1", row = 5, col = 1, rawValue = "=SUM(B2:B5)", bold = true, align = "RIGHT", bgColorHex = "#F1F5F9", numberFormat = CellNumberFormat.CURRENCY.name),
                SheetCell(sheetName = "Sheet1", row = 5, col = 2, rawValue = "=SUM(C2:C5)", bold = true, align = "RIGHT", bgColorHex = "#F1F5F9", numberFormat = CellNumberFormat.CURRENCY.name),
                SheetCell(sheetName = "Sheet1", row = 5, col = 3, rawValue = "=SUM(D2:D5)", bold = true, align = "RIGHT", bgColorHex = "#F1F5F9", numberFormat = CellNumberFormat.CURRENCY.name),
                SheetCell(sheetName = "Sheet1", row = 5, col = 4, rawValue = "=AVERAGE(E2:E5)", bold = true, align = "RIGHT", bgColorHex = "#F1F5F9", numberFormat = CellNumberFormat.PERCENT.name),
                SheetCell(sheetName = "Sheet2", row = 0, col = 0, rawValue = "Quarter", bold = true, bgColorHex = "#EFF6FF"),
                SheetCell(sheetName = "Sheet2", row = 0, col = 1, rawValue = "Forecast", bold = true, align = "RIGHT", bgColorHex = "#EFF6FF"),
                SheetCell(sheetName = "Sheet2", row = 1, col = 0, rawValue = "Q1"),
                SheetCell(sheetName = "Sheet2", row = 1, col = 1, rawValue = "410000", align = "RIGHT", numberFormat = CellNumberFormat.CURRENCY.name),
                SheetCell(sheetName = "Sheet2", row = 2, col = 0, rawValue = "Q2"),
                SheetCell(sheetName = "Sheet2", row = 2, col = 1, rawValue = "445000", align = "RIGHT", numberFormat = CellNumberFormat.CURRENCY.name)
            )
            "tpl_sales_tracker" -> listOf(
                SheetCell(sheetName = "Sheet1", row = 0, col = 0, rawValue = "Region", bold = true, bgColorHex = "#ECFDF5"),
                SheetCell(sheetName = "Sheet1", row = 0, col = 1, rawValue = "Q3 Revenue", bold = true, align = "RIGHT", bgColorHex = "#ECFDF5"),
                SheetCell(sheetName = "Sheet1", row = 0, col = 2, rawValue = "Q4 Revenue", bold = true, align = "RIGHT", bgColorHex = "#ECFDF5"),
                SheetCell(sheetName = "Sheet1", row = 0, col = 3, rawValue = "Growth %", bold = true, align = "RIGHT", bgColorHex = "#ECFDF5"),
                SheetCell(sheetName = "Sheet1", row = 1, col = 0, rawValue = "APAC"),
                SheetCell(sheetName = "Sheet1", row = 1, col = 1, rawValue = "240000", align = "RIGHT", numberFormat = CellNumberFormat.CURRENCY.name),
                SheetCell(sheetName = "Sheet1", row = 1, col = 2, rawValue = "298000", align = "RIGHT", numberFormat = CellNumberFormat.CURRENCY.name),
                SheetCell(sheetName = "Sheet1", row = 1, col = 3, rawValue = "=(C2-B2)/B2", align = "RIGHT", numberFormat = CellNumberFormat.PERCENT.name),
                SheetCell(sheetName = "Sheet1", row = 2, col = 0, rawValue = "EMEA"),
                SheetCell(sheetName = "Sheet1", row = 2, col = 1, rawValue = "195000", align = "RIGHT", numberFormat = CellNumberFormat.CURRENCY.name),
                SheetCell(sheetName = "Sheet1", row = 2, col = 2, rawValue = "221000", align = "RIGHT", numberFormat = CellNumberFormat.CURRENCY.name),
                SheetCell(sheetName = "Sheet1", row = 2, col = 3, rawValue = "=(C3-B3)/B3", align = "RIGHT", numberFormat = CellNumberFormat.PERCENT.name),
                SheetCell(sheetName = "Sheet1", row = 3, col = 0, rawValue = "Americas"),
                SheetCell(sheetName = "Sheet1", row = 3, col = 1, rawValue = "310000", align = "RIGHT", numberFormat = CellNumberFormat.CURRENCY.name),
                SheetCell(sheetName = "Sheet1", row = 3, col = 2, rawValue = "356000", align = "RIGHT", numberFormat = CellNumberFormat.CURRENCY.name),
                SheetCell(sheetName = "Sheet1", row = 3, col = 3, rawValue = "=(C4-B4)/B4", align = "RIGHT", numberFormat = CellNumberFormat.PERCENT.name),
                SheetCell(sheetName = "Sheet1", row = 4, col = 0, rawValue = "Total", bold = true, bgColorHex = "#F1F5F9"),
                SheetCell(sheetName = "Sheet1", row = 4, col = 1, rawValue = "=SUM(B2:B4)", bold = true, align = "RIGHT", bgColorHex = "#F1F5F9", numberFormat = CellNumberFormat.CURRENCY.name),
                SheetCell(sheetName = "Sheet1", row = 4, col = 2, rawValue = "=SUM(C2:C4)", bold = true, align = "RIGHT", bgColorHex = "#F1F5F9", numberFormat = CellNumberFormat.CURRENCY.name),
                SheetCell(sheetName = "Sheet1", row = 4, col = 3, rawValue = "=(C5-B5)/B5", bold = true, align = "RIGHT", bgColorHex = "#F1F5F9", numberFormat = CellNumberFormat.PERCENT.name)
            )
            else -> listOf(
                SheetCell(sheetName = "Sheet1", row = 0, col = 0, rawValue = "Item", bold = true, bgColorHex = "#F1F5F9"),
                SheetCell(sheetName = "Sheet1", row = 0, col = 1, rawValue = "Value", bold = true, align = "RIGHT", bgColorHex = "#F1F5F9"),
                SheetCell(sheetName = "Sheet1", row = 1, col = 0, rawValue = "Line A"),
                SheetCell(sheetName = "Sheet1", row = 1, col = 1, rawValue = "120", align = "RIGHT"),
                SheetCell(sheetName = "Sheet1", row = 2, col = 0, rawValue = "Line B"),
                SheetCell(sheetName = "Sheet1", row = 2, col = 1, rawValue = "280", align = "RIGHT"),
                SheetCell(sheetName = "Sheet1", row = 3, col = 0, rawValue = "Total", bold = true, bgColorHex = "#ECFDF5"),
                SheetCell(sheetName = "Sheet1", row = 3, col = 1, rawValue = "=SUM(B2:B3)", bold = true, align = "RIGHT", bgColorHex = "#ECFDF5")
            )
        }
        val batch = db.batch()
        seedCells.forEach { c ->
            val id = SpreadsheetEngine.cellDocId(c.sheetName, c.row.toInt(), c.col.toInt())
            val ref = docRef(uid, docId).collection("cells").document(id)
            batch.set(
                ref,
                mapOf(
                    "sheetName" to c.sheetName,
                    "row" to c.row,
                    "col" to c.col,
                    "rawValue" to c.rawValue,
                    "bold" to c.bold,
                    "italic" to c.italic,
                    "align" to c.align,
                    "bgColorHex" to c.bgColorHex,
                    "textColorHex" to c.textColorHex,
                    "numberFormat" to c.numberFormat,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
    }

    private suspend fun seedPresentationContent(uid: String, docId: String, title: String, templateId: String?) {
        val slides = if (templateId == "tpl_strategy_deck" || templateId == "tpl_product_pitch") {
            listOf(
                PresentationSlide(
                    order = 0,
                    layout = SlideLayoutType.TITLE_COVER.name,
                    title = title,
                    subtitle = "CAM-Office Executive Briefing  •  2027 Roadmap",
                    bullets = listOf("Prepared for Tablet Leadership Review"),
                    speakerNotes = "Welcome everyone. Today we review our operational goals, core KPIs, and quarterly milestones.",
                    accentHex = "#2563EB",
                    bgStyle = SlideBgStyle.ARTWORK.name,
                    transition = SlideTransition.FADE.name
                ),
                PresentationSlide(
                    order = 1,
                    layout = SlideLayoutType.KEY_METRICS.name,
                    title = "Q4 Performance Snapshot",
                    subtitle = "Exceeding key adoption and reliability targets",
                    bullets = listOf("137.4K Active Tablet Seats (+18%)", "99.94% Cloud Sync Uptime", "2.1 hr Average Support SLA", "42% Faster Document Reviews"),
                    speakerNotes = "Emphasize the sharp reduction in document turnaround time since switching to unified multi-tab editing.",
                    accentHex = "#059669",
                    bgStyle = SlideBgStyle.LIGHT.name,
                    transition = SlideTransition.SLIDE.name
                ),
                PresentationSlide(
                    order = 2,
                    layout = SlideLayoutType.TWO_COLUMN.name,
                    title = "Strategic Priorities",
                    subtitle = "Balancing core velocity with enterprise polish",
                    bullets = listOf("Real-time multi-tab workflows", "Native stylus PDF signing", "Formula engine parity", "Dark mode & accessibility"),
                    speakerNotes = "Discuss resource allocation across Writer, Spreadsheets, Presentation, and PDF Studio.",
                    accentHex = "#EA580C",
                    bgStyle = SlideBgStyle.LIGHT.name,
                    transition = SlideTransition.ZOOM.name
                ),
                PresentationSlide(
                    order = 3,
                    layout = SlideLayoutType.CLOSING.name,
                    title = "Thank You",
                    subtitle = "Questions, feedback, and next-step sign-off",
                    bullets = listOf("Follow up with Operations before Friday"),
                    speakerNotes = "Open floor for Q&A.",
                    accentHex = "#1E3A8A",
                    bgStyle = SlideBgStyle.DARK.name,
                    transition = SlideTransition.FADE.name
                )
            )
        } else {
            listOf(
                PresentationSlide(
                    order = 0,
                    layout = SlideLayoutType.TITLE_COVER.name,
                    title = title,
                    subtitle = "Click to edit subtitle",
                    bullets = listOf("Presenter Name"),
                    speakerNotes = "Add your speaker notes here.",
                    accentHex = "#EA580C",
                    bgStyle = SlideBgStyle.ARTWORK.name,
                    transition = SlideTransition.FADE.name
                )
            )
        }
        val batch = db.batch()
        slides.forEach { s ->
            val ref = docRef(uid, docId).collection("slides").document(safeId("sld"))
            batch.set(ref, slideMap(s, includeCreated = true))
        }
        batch.commit().await()
    }

    private suspend fun seedPdfContent(uid: String, docId: String, templateId: String?) {
        val sampleAnns = when (templateId) {
            "tpl_vendor_pdf" -> listOf(
                PdfAnnotation(pageNumber = 1, annType = PdfAnnType.HIGHLIGHT.name, text = "Net 30 payment terms confirmed", colorHex = "#FDE047", posX = 0.08, posY = 0.44, widthFrac = 0.78),
                PdfAnnotation(pageNumber = 2, annType = PdfAnnType.NOTE.name, text = "Confirm regional SLA addendum with Legal.", colorHex = "#3B82F6", posX = 0.72, posY = 0.30, widthFrac = 0.22),
                PdfAnnotation(pageNumber = 3, annType = PdfAnnType.STAMP.name, text = "REVIEWED", colorHex = "#059669", posX = 0.60, posY = 0.62, widthFrac = 0.30)
            )
            "tpl_invoice_pdf" -> listOf(
                PdfAnnotation(pageNumber = 1, annType = PdfAnnType.STAMP.name, text = "APPROVED", colorHex = "#059669", posX = 0.62, posY = 0.18, widthFrac = 0.28)
            )
            else -> emptyList()
        }
        if (sampleAnns.isNotEmpty()) {
            val batch = db.batch()
            sampleAnns.forEach { ann ->
                val ref = docRef(uid, docId).collection("annotations").document(safeId("ann"))
                batch.set(
                    ref,
                    mapOf(
                        "pageNumber" to ann.pageNumber,
                        "annType" to ann.annType,
                        "text" to ann.text,
                        "colorHex" to ann.colorHex,
                        "posX" to ann.posX,
                        "posY" to ann.posY,
                        "widthFrac" to ann.widthFrac,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
        }
    }
}
