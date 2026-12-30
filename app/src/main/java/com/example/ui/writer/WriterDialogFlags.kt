package com.example.ui.writer

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Groups dialog visibility flags and transient UI toggles into a single state holder
 * so WriterEditorScreen ribbon lambdas capture one reference instead of dozens of
 * individual MutableState locals (avoiding JVM method-size limits).
 */
@Stable
class WriterDialogFlags {
    var showOutline by mutableStateOf(true)
    var showComments by mutableStateOf(false)
    var showMarks by mutableStateOf(false)
    var showPageBorder by mutableStateOf(false)
    var trackChanges by mutableStateOf(false)
    var showFindBar by mutableStateOf(false)

    // Design & Layout dialogs
    var showCustomWatermarkDialog by mutableStateOf(false)
    var showPageBordersDialog by mutableStateOf(false)
    var showPageSetupDialog by mutableStateOf(false)
    var showParagraphDialog by mutableStateOf(false)
    var showSaveAsFormatDialog by mutableStateOf(false)

    // References dialogs
    var showFootnoteSettingsDialog by mutableStateOf(false)
    var showAddSourceDialog by mutableStateOf(false)
    var showManageSourcesDialog by mutableStateOf(false)
    var showInsertCaptionDialog by mutableStateOf(false)
    var showMarkIndexDialog by mutableStateOf(false)
    var showMarkAuthorityDialog by mutableStateOf(false)
    var noteNavCursor by mutableIntStateOf(0)

    // Mailings dialogs
    var showEnvelopesDialog by mutableStateOf(false)
    var showLabelsDialog by mutableStateOf(false)
    var showNewRecipientDialog by mutableStateOf(false)
    var showEditRecipientsDialog by mutableStateOf(false)
    var showGreetingLineDialog by mutableStateOf(false)
    var showMatchFieldsDialog by mutableStateOf(false)
    var showFindRecipientDialog by mutableStateOf(false)
    var mailMergeErrors by mutableStateOf<List<String>?>(null)

    // Review dialogs
    var showSpellingDialog by mutableStateOf(false)
    var activeProofingMode by mutableStateOf(ReviewProofingMode.ALL)
    var showThesaurusDialog by mutableStateOf(false)
    var showAccessibilityDialog by mutableStateOf(false)
    var showTranslateDialog by mutableStateOf(false)
    var translateSelectionOnly by mutableStateOf(true)
    var showLanguageDialog by mutableStateOf(false)
    var showCompareDialog by mutableStateOf(false)
    var showRestrictEditingDialog by mutableStateOf(false)
    var showDefinedTermsDialog by mutableStateOf(false)
    var showLinkedNotesDialog by mutableStateOf(false)
    var showMarkupOptionsDialog by mutableStateOf(false)

    // View dialogs
    var showZoomDialog by mutableStateOf(false)
    var showMacrosDialog by mutableStateOf(false)
    var showPropertiesDialog by mutableStateOf(false)

    // Developer dialogs
    var showVisualBasicDialog by mutableStateOf(false)
    var showMacroSecurityDialog by mutableStateOf(false)
    var showWordAddInsDialog by mutableStateOf(false)
    var showComAddInsDialog by mutableStateOf(false)
    var showControlPropertiesDialog by mutableStateOf(false)
    var showTemplateDialog by mutableStateOf(false)

    // Draw dialogs
    var showDrawAddPenDialog by mutableStateOf(false)
    var pendingDrawPenKind by mutableStateOf(DrawPenKind.PEN)
    var showInkToMathDialog by mutableStateOf(false)
    var showInkHelpDialog by mutableStateOf(false)

    // General & Home dialogs
    var showFontPickerDialog by mutableStateOf(false)
    var showFileDialog by mutableStateOf(false)
    var showTableDialog by mutableStateOf(false)
    var showHeaderFooterDialog by mutableStateOf(false)
    var showProofingDialog by mutableStateOf(false)
    var showMailMergeDialog by mutableStateOf(false)
    var showAddInsDialog by mutableStateOf(false)
    var showHelpDialog by mutableStateOf(false)
    var showSearchDialog by mutableStateOf(false)
    var showWordCountDialog by mutableStateOf(false)

    // Insert dialogs
    var showCoverPageDialog by mutableStateOf(false)
    var showShapesDialog by mutableStateOf(false)
    var showIconsDialog by mutableStateOf(false)
    var showIconPackDialog by mutableStateOf(false)
    var showModel3DDialog by mutableStateOf(false)
    var showSmartArtDialog by mutableStateOf(false)
    var showChartDialog by mutableStateOf(false)
    var showOnlineVideoDialog by mutableStateOf(false)
    var showLinkDialog by mutableStateOf(false)
    var showBookmarkDialog by mutableStateOf(false)
    var showCrossRefDialog by mutableStateOf(false)
    var showTextBoxDialog by mutableStateOf(false)
    var showQuickPartsDialog by mutableStateOf(false)
    var showWordArtDialog by mutableStateOf(false)
    var showDateTimeDialog by mutableStateOf(false)
    var showObjectDialog by mutableStateOf(false)
    var showEquationDialog by mutableStateOf(false)
    var showSymbolDialog by mutableStateOf(false)
    var showESignatureDialog by mutableStateOf(false)

    var pendingImageCaption by mutableStateOf("Inserted Picture")
}
