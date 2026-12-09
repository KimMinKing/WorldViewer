package dev.worldviewer

import android.app.Activity
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.pm.ActivityInfo
import android.content.res.ColorStateList
import android.content.Intent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.Rect
import android.graphics.BitmapFactory
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.BatteryManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.os.storage.StorageManager
import android.provider.OpenableColumns
import android.text.SpannableString
import android.text.Spanned
import android.text.Editable
import android.text.InputType
import android.text.TextUtils
import android.text.TextWatcher
import android.text.format.Formatter
import android.text.style.ForegroundColorSpan
import android.text.style.BackgroundColorSpan
import android.util.Log
import android.view.Gravity
import android.view.GestureDetector
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import android.view.WindowInsets
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.CheckBox
import android.widget.ArrayAdapter
import android.widget.AdapterView
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dev.worldviewer.backup.BackupFormatException
import dev.worldviewer.backup.RestoreConflictPolicy
import dev.worldviewer.backup.RestorePreview
import dev.worldviewer.backup.WorldViewerBackup
import dev.worldviewer.backup.WorldViewerRestore
import dev.worldviewer.lookup.DictionaryLookupCoordinator
import dev.worldviewer.lookup.DictionaryLookupRequest
import dev.worldviewer.lookup.DictionaryLookupResponse
import dev.worldviewer.lookup.DebugAzureCredentialImport
import dev.worldviewer.lookup.LegacyDictionaryCleanup
import dev.worldviewer.lookup.AzureTranslationProvider
import dev.worldviewer.lookup.AzureTranslatorCredentialStore
import dev.worldviewer.lookup.AzureTranslatorCredentials
import dev.worldviewer.lookup.AzureUsageStore
import dev.worldviewer.lookup.DeepSeekChapterTranslator
import dev.worldviewer.lookup.MyMemoryTranslationProvider
import dev.worldviewer.lookup.savableMeanings
import dev.worldviewer.reader.AutoBookCover
import dev.worldviewer.reader.AnnotationType
import dev.worldviewer.reader.AutomaticChapter
import dev.worldviewer.reader.AutomaticChapterDetector
import dev.worldviewer.reader.ChapterTranslationRangeSelector
import dev.worldviewer.reader.ChapterTranslationRange
import dev.worldviewer.reader.ChapterTranslationDecoration
import dev.worldviewer.reader.SavedChapterTranslation
import dev.worldviewer.reader.SavedChapterTranslationSummary
import dev.worldviewer.reader.SavedChapterTranslationStore
import dev.worldviewer.reader.BlockRenderer
import dev.worldviewer.reader.BookCatalog
import dev.worldviewer.reader.BookCatalogEntry
import dev.worldviewer.reader.BookCatalogStore
import dev.worldviewer.reader.BookshelfList
import dev.worldviewer.reader.BookshelfSort
import dev.worldviewer.reader.FolderTxtCandidate
import dev.worldviewer.reader.FolderTxtScan
import dev.worldviewer.reader.FolderTxtScanner
import dev.worldviewer.reader.EpubChapter
import dev.worldviewer.reader.EpubChapterNavigator
import dev.worldviewer.reader.EpubChapterProgress
import dev.worldviewer.reader.EpubImporter
import dev.worldviewer.reader.EpubPublication
import dev.worldviewer.reader.EpubPublicationStore
import dev.worldviewer.reader.ImportMetadata
import dev.worldviewer.reader.ImportMetadataStore
import dev.worldviewer.reader.ImportCancellation
import dev.worldviewer.reader.ImportProgress
import dev.worldviewer.reader.ImportProgressPhase
import dev.worldviewer.reader.IndexedTextBlockSource
import dev.worldviewer.reader.InMemoryTextBlockSource
import dev.worldviewer.reader.ManualChapter
import dev.worldviewer.reader.ManualChapterStore
import dev.worldviewer.reader.MeaningQuery
import dev.worldviewer.reader.MeaningScope
import dev.worldviewer.reader.ReaderFixture
import dev.worldviewer.reader.PinyinDisplayMode
import dev.worldviewer.reader.ReadingPosition
import dev.worldviewer.reader.ReadingPositionResolver
import dev.worldviewer.reader.ReadingPositionStore
import dev.worldviewer.reader.ReadingTimeKey
import dev.worldviewer.reader.ReadingTimeLedger
import dev.worldviewer.reader.ReadingTimeStore
import dev.worldviewer.reader.ReadingProgress
import dev.worldviewer.reader.ReaderStyle
import dev.worldviewer.reader.ReaderFontStore
import dev.worldviewer.reader.ReaderTapAction
import dev.worldviewer.reader.ReaderTapZones
import dev.worldviewer.reader.ReaderStyleColors
import dev.worldviewer.reader.ReaderStylePreferences
import dev.worldviewer.reader.ReaderStyleStore
import dev.worldviewer.reader.ReaderTheme
import dev.worldviewer.reader.hasReadableContrast
import dev.worldviewer.reader.resolvedBackgroundColor
import dev.worldviewer.reader.resolvedTextColor
import dev.worldviewer.reader.StagedTextImport
import dev.worldviewer.reader.StreamingTextIndex
import dev.worldviewer.reader.StreamingTextSearch
import dev.worldviewer.reader.TextBlock
import dev.worldviewer.reader.TextBlockAdapter
import dev.worldviewer.reader.TextBlockSource
import dev.worldviewer.reader.TextBlocker
import dev.worldviewer.reader.TextSearchCancellation
import dev.worldviewer.reader.TextSearchResult
import dev.worldviewer.reader.TxtImporter
import dev.worldviewer.reader.TxtImportCancelledException
import dev.worldviewer.reader.TxtImportException
import dev.worldviewer.reader.UserMeaningStore
import dev.worldviewer.reader.UserMeaning
import dev.worldviewer.reader.UserMeaningIndex
import dev.worldviewer.reader.sameMeaningAndTarget
import dev.worldviewer.reader.savedMeaningDisplays
import dev.worldviewer.reader.trailingLineBreakCount
import dev.worldviewer.reader.UserAnnotationStore
import dev.worldviewer.reader.UserAnnotation
import dev.worldviewer.pinyin.PinyinBlockCoordinator
import dev.worldviewer.pinyin.UnihanPinyinAdapter
import dev.worldviewer.pinyin.UnihanPinyinTable
import dev.worldviewer.selection.SelectionGestureController
import dev.worldviewer.selection.CachedBlockSelectionTextNavigator
import dev.worldviewer.selection.SelectionEdge
import dev.worldviewer.selection.SelectionRange
import dev.worldviewer.selection.SelectionRequestGate
import dev.worldviewer.selection.StringSelectionTextNavigator
import dev.worldviewer.sync.SupabaseAccount
import dev.worldviewer.sync.SupabaseBookSync
import dev.worldviewer.sync.SupabaseSessionStore
import java.util.concurrent.Executors
import java.util.UUID
import java.io.File
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.time.LocalDate
import java.time.ZoneId
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

class MainActivity : Activity() {
    private val blockExecutor = Executors.newSingleThreadExecutor()
    private val pinyinExecutor = Executors.newSingleThreadExecutor()
    private val positionExecutor = Executors.newSingleThreadExecutor()
    private val backupExecutor = Executors.newSingleThreadExecutor()
    private val dictionaryExecutor = Executors.newSingleThreadExecutor()
    private val syncExecutor = Executors.newSingleThreadExecutor()
    private val supabaseAccount by lazy { SupabaseAccount(SupabaseSessionStore(applicationContext)) }
    private var signedInEmail: String? = null
    private var accountStatusLoaded = false
    private lateinit var bookshelfSyncStatus: TextView
    @Volatile private var syncGeneration = 0
    @Volatile private var chapterTranslationGeneration = 0
    private var chapterTranslationDialog: AlertDialog? = null
    private var activeChapterTranslator: DeepSeekChapterTranslator? = null
    private val readingTimeHandler = Handler(Looper.getMainLooper())
    private var readingTimeLedger: ReadingTimeLedger? = null
    private var readingTimeLoadError: Throwable? = null
    @Volatile private var readingTimeSaveError: Throwable? = null
    private var readingTimeResumed = false
    private var readingTimeWindowFocused = false
    private var readingTimeScreenOn = true
    private var readingTimeActiveBook: String? = null
    private var screenReceiverRegistered = false
    private var batteryReceiverRegistered = false
    private val readingTimeTick = object : Runnable {
        override fun run() {
            if (readingTimeActiveBook == null) return
            syncReadingTimer()
            if (readingTimeActiveBook != null) {
                checkpointReadingTime()
                readingTimeHandler.postDelayed(this, READING_TIME_TICK_MS)
            }
        }
    }
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF || intent?.action == Intent.ACTION_SCREEN_ON) {
                readingTimeScreenOn = intent.action == Intent.ACTION_SCREEN_ON
                syncReadingTimer()
            }
        }
    }
    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != Intent.ACTION_BATTERY_CHANGED) return
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            batteryPercent = if (scale > 0 && level in 0..scale) level * 100 / scale else null
            updateReaderFooter()
        }
    }
    private lateinit var rootLayout: FrameLayout
    private lateinit var bookshelfHome: LinearLayout
    private lateinit var bookshelfItems: ListView
    private lateinit var bookshelfSearch: EditText
    private lateinit var bookshelfSort: Spinner
    private lateinit var bookshelfEmptyView: TextView
    private lateinit var bookshelfStatusView: TextView
    private lateinit var continueReadingButton: Button
    private var bookshelfSnapshot: BookshelfSnapshot? = null
    private var visibleBookshelfBooks: List<BookCatalogEntry> = emptyList()
    private var readerBackCallback: OnBackInvokedCallback? = null
    private lateinit var readerChrome: LinearLayout
    private lateinit var selectionControls: LinearLayout
    private lateinit var reader: RecyclerView
    private lateinit var readerLayoutManager: LinearLayoutManager
    private lateinit var statusView: TextView
    private lateinit var bookshelfButton: Button
    private lateinit var bookmarkButton: Button
    private lateinit var styleButton: Button
    private lateinit var tableOfContentsButton: Button
    private lateinit var chapterNavigationControls: LinearLayout
    private var epubChapters: List<EpubChapter> = emptyList()
    private var epubChapterProgress: EpubChapterProgress? = null
    private lateinit var searchButton: Button
    private lateinit var openTxtButton: Button
    private lateinit var cancelImportButton: Button
    private lateinit var readingProgressView: TextView
    private lateinit var readerFooter: TextView
    private lateinit var chapterProgressView: TextView
    private lateinit var readingProgressSeekBar: SeekBar
    private var readerFooterProgress = 0
    private var batteryPercent: Int? = null
    private lateinit var previousLocationButton: Button
    private var textBlockAdapter: TextBlockAdapter? = null
    private var pinyinCoordinator: PinyinBlockCoordinator? = null
    private var selectionGestureController: SelectionGestureController? = null
    private var pinyinMode = PinyinDisplayMode.ORIGINAL
    private var inlineChapterTranslation: SavedChapterTranslation? = null
    private var chapterTranslationDecoration: ChapterTranslationDecoration? = null
    private lateinit var translationButton: Button
    private var anchorRestoreGeneration = 0L
    private var retainedReaderAnchor: ReaderAnchor? = null
    private val pagePositionSave = Runnable { persistReadingPosition() }
    private var pendingPinyinReadings: Map<Int, List<dev.worldviewer.pinyin.PinyinReading>>? = null
    private var pendingImport: StagedTextImport? = null
    private var activeImportCancellation: ImportCancellation? = null
    private var folderCancellation: ImportCancellation? = null
    private var folderOperationDialog: AlertDialog? = null
    private var currentDocumentSha256: String? = null
    private var currentReaderStyle = ReaderStyle.DEFAULT
    private var volumeKeysTurnPages = false
    private var animatePageTurns = false
    private var topTapPercent = 40
    private var bottomTapPercent = 40
    private var currentReaderTypeface: Typeface? = null
    private var documentUtf16Length = 0
    private var trackingReadingProgress = false
    private var navigationInFlight = false
    private var navigationGeneration = 0L
    private var pendingNavigationOrigin: ReaderAnchor? = null
    private var previousNavigationAnchor: ReaderAnchor? = null
    private var activeSearchCancellation: TextSearchCancellation? = null
    private var activeSearchDialog: AlertDialog? = null
    private var searchGeneration = 0L
    private var pendingBackupIncludesOriginals: Boolean? = null
    private var pendingCoverBookId: String? = null
    private var pendingRestoreFile: File? = null
    private var backupOperationDialog: AlertDialog? = null
    private var backupOperationInProgress = false
    private var restoreInProgress = false
    private var readerChromeVisible = false
    private var dictionaryLookupCoordinator: DictionaryLookupCoordinator? = null
    private var dictionaryProgressDialog: AlertDialog? = null
    private val selectionRequestGate = SelectionRequestGate()

    private val pinyinScrollListener = object : RecyclerView.OnScrollListener() {
        override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
            requestVisiblePinyin()
        }

        override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
            if (newState != RecyclerView.SCROLL_STATE_IDLE) {
                // A real drag or animated page move establishes a new visible position.
                retainedReaderAnchor = null
                anchorRestoreGeneration++
            }
            if (newState == RecyclerView.SCROLL_STATE_DRAGGING) {
                setReaderChromeVisible(false)
            }
            if (newState != RecyclerView.SCROLL_STATE_IDLE) return
            updateReadingProgress()
            if (!navigationInFlight && !trackingReadingProgress) persistReadingPosition()
            requestVisiblePinyin()
            pendingPinyinReadings?.let { readings ->
                pendingPinyinReadings = null
                applyPinyinReadings(readings)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (DebugAzureCredentialImport.importIfPresent(applicationContext)) {
            Log.i(MEANING_TAG, "Imported local Azure Translator credentials into Android Keystore")
        }
        val removedLegacyDirectories = LegacyDictionaryCleanup.clean(applicationContext)
        if (removedLegacyDirectories > 0) {
            Log.i(MEANING_TAG, "Removed $removedLegacyDirectories discontinued dictionary directories")
        }
        if (WorldViewerRestore(filesDir, ::availableStorageBytes).recoverInterruptedRestore()) {
            Log.w(RESTORE_TAG, "Recovered an interrupted backup restore before loading reader data")
        }

        val horizontalPadding = 20.dp
        val compactControls = resources.configuration.screenWidthDp < 600 ||
            resources.configuration.fontScale >= 1.5f
        rootLayout = FrameLayout(this).apply {
            setBackgroundColor(Color.rgb(250, 248, 243))
        }
        val root = rootLayout
        pendingCoverBookId = savedInstanceState?.getString(STATE_PENDING_COVER_BOOK_ID)
        readerChromeVisible = savedInstanceState?.getBoolean(STATE_READER_CHROME_VISIBLE, false) ?: false
        readerChrome = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = if (readerChromeVisible) View.VISIBLE else View.GONE
            elevation = 6.dp.toFloat()
        }
        statusView = TextView(this).apply {
            setTextColor(Color.rgb(47, 93, 80))
            textSize = 14f
            gravity = Gravity.CENTER_VERTICAL
            setPadding(horizontalPadding, 12.dp, horizontalPadding, 12.dp)
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            text = getString(R.string.reader_loading, BuildConfig.VERSION_NAME)
        }
        selectionControls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        val selectionControlRows = List(2) {
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                selectionControls.addView(
                    this,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    ),
                )
            }
        }
        var selectionButtonCount = 0
        fun selectionButton(
            label: String,
            accessibilityLabel: String,
            action: () -> Unit,
        ) = Button(this).apply {
            text = label
            textSize = 12f
            contentDescription = accessibilityLabel
            setOnClickListener { action() }
            selectionControlRows[selectionButtonCount / SELECTION_BUTTONS_PER_ROW].addView(
                this,
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
            )
            selectionButtonCount += 1
        }
        selectionButton("앞으로 늘리기", "선택 시작을 한 글자 앞쪽으로 확장") {
            selectionGestureController?.adjust(SelectionEdge.START, -1)
        }
        selectionButton("앞에서 줄이기", "선택 시작을 한 글자 뒤쪽으로 축소") {
            selectionGestureController?.adjust(SelectionEdge.START, 1)
        }
        selectionButton("뒤에서 줄이기", "선택 끝을 한 글자 앞쪽으로 축소") {
            selectionGestureController?.adjust(SelectionEdge.END, -1)
        }
        selectionButton("뒤로 늘리기", "선택 끝을 한 글자 뒤쪽으로 확장") {
            selectionGestureController?.adjust(SelectionEdge.END, 1)
        }
        selectionButton("뜻", "선택한 원문의 저장된 뜻 또는 Azure 번역 보기") {
            showSelectedMeanings()
        }
        selectionButton("주석", "선택한 원문에 강조 또는 메모 추가") {
            showSelectionAnnotationMenu()
        }
        selectionButton("병음 수정", "선택한 첫 글자의 임시 병음 수정") {
            editSelectedPinyin()
        }
        selectionButton("취소", "선택 취소") {
            selectionGestureController?.cancelSelection()
        }
        val restoredPosition = savedInstanceState?.getInt(STATE_FIRST_VISIBLE_POSITION, 0) ?: 0
        val restoredOffset = savedInstanceState?.getInt(STATE_FIRST_VISIBLE_OFFSET, 0) ?: 0
        val restoredWidth = savedInstanceState?.getInt(STATE_READER_WIDTH, 0) ?: 0
        val restoredAnchor = savedInstanceState?.takeIf {
            it.containsKey(STATE_READER_ANCHOR_UTF16)
        }?.let {
            ReaderAnchor(
                position = restoredPosition,
                globalUtf16 = it.getInt(STATE_READER_ANCHOR_UTF16),
                screenY = it.getInt(STATE_READER_ANCHOR_SCREEN_Y, 1),
            )
        }
        previousNavigationAnchor = savedInstanceState?.takeIf {
            it.containsKey(STATE_PREVIOUS_NAVIGATION_UTF16)
        }?.let {
            ReaderAnchor(
                position = it.getInt(STATE_PREVIOUS_NAVIGATION_POSITION),
                globalUtf16 = it.getInt(STATE_PREVIOUS_NAVIGATION_UTF16),
                screenY = it.getInt(STATE_PREVIOUS_NAVIGATION_SCREEN_Y, 1),
            )
        }
        pinyinMode = savedInstanceState?.getString(STATE_PINYIN_MODE)?.let { saved ->
            runCatching { PinyinDisplayMode.valueOf(saved) }.getOrNull()
        } ?: PinyinDisplayMode.ORIGINAL
        val renderer = BlockRenderer.entries.firstOrNull {
            it.launchValue == intent.getStringExtra(EXTRA_RENDERER)
        } ?: BlockRenderer.TEXT_VIEW

        readerLayoutManager = LinearLayoutManager(this)
        reader = RecyclerView(this).apply {
            layoutManager = readerLayoutManager
            setHasFixedSize(false)
            itemAnimator = null
            isClickable = true
            setOnClickListener { handleReaderChromeClick() }
            accessibilityDelegate = object : View.AccessibilityDelegate() {
                override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfo) {
                    super.onInitializeAccessibilityNodeInfo(host, info)
                    info.isClickable = true
                    info.addAction(
                        AccessibilityNodeInfo.AccessibilityAction(
                            AccessibilityNodeInfo.ACTION_CLICK,
                            getString(
                                if (readerChromeVisible) {
                                    R.string.reader_controls_hide
                                } else {
                                    R.string.reader_controls_show
                                },
                            ),
                        ),
                    )
                }

                override fun performAccessibilityAction(host: View, action: Int, args: Bundle?): Boolean {
                    if (action == AccessibilityNodeInfo.ACTION_CLICK) {
                        return host.performClick()
                    }
                    return super.performAccessibilityAction(host, action, args)
                }
            }
        }
        val readerTapDetector = GestureDetector(
            this,
            object : GestureDetector.SimpleOnGestureListener() {
                override fun onDown(event: android.view.MotionEvent): Boolean = true

                override fun onSingleTapUp(event: android.view.MotionEvent): Boolean {
                    if (readerChromeVisible) {
                        setReaderChromeVisible(false, animate = true)
                        return true
                    }
                    return when (ReaderTapZones.action(event.y, reader.height, topTapPercent, bottomTapPercent)) {
                        ReaderTapAction.PREVIOUS_PAGE -> pageReader(-1)
                        ReaderTapAction.TOGGLE_CONTROLS -> reader.performClick()
                        ReaderTapAction.NEXT_PAGE -> pageReader(1)
                    }
                }
            },
        )
        reader.setOnTouchListener { _, event ->
            readerTapDetector.onTouchEvent(event)
            false
        }

        val topControls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        bookshelfButton = Button(this).apply {
            text = getString(R.string.reader_back_to_bookshelf)
            contentDescription = getString(R.string.reader_back_to_bookshelf_description)
            textSize = 18f
            isEnabled = false
            setOnClickListener { showBookshelf() }
        }
        topControls.addView(
            bookshelfButton,
            LinearLayout.LayoutParams(56.dp, LinearLayout.LayoutParams.WRAP_CONTENT),
        )
        topControls.addView(
            statusView,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
        )
        bookmarkButton = Button(this).apply {
                text = getString(R.string.bookmark_add_short)
                textSize = 18f
                contentDescription = getString(R.string.bookmark_here)
                setOnClickListener { addBookmarkHere() }
            }
        topControls.addView(
            bookmarkButton,
            LinearLayout.LayoutParams(56.dp, LinearLayout.LayoutParams.WRAP_CONTENT),
        )
        readerChrome.addView(
            topControls,
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        )
        styleButton = Button(this).apply {
            text = getString(R.string.reader_style)
            textSize = 12f
            contentDescription = getString(R.string.reader_style_description)
            isEnabled = false
            setOnClickListener { showReaderStyle() }
        }
        tableOfContentsButton = Button(this).apply {
            text = getString(R.string.table_of_contents)
            textSize = 12f
            contentDescription = getString(R.string.table_of_contents_description)
            isEnabled = false
            setOnClickListener { showTableOfContentsMenu() }
        }
        openTxtButton = Button(this).apply {
            text = getString(R.string.open_txt_short)
            textSize = 12f
            contentDescription = getString(R.string.open_txt_description)
            setOnClickListener { openTxtPicker() }
        }
        cancelImportButton = Button(this).apply {
            text = getString(R.string.cancel_import)
            textSize = 12f
            contentDescription = getString(R.string.cancel_import_description)
            visibility = View.GONE
            setOnClickListener {
                isEnabled = false
                activeImportCancellation?.cancel()
                statusView.text = getString(R.string.reader_import_cancelling)
            }
        }
        val pinyinControls = LinearLayout(this).apply {
            orientation = if (compactControls) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
        }
        val pinyinButton = Button(this).apply {
            text = getString(R.string.reader_pinyin_menu)
            textSize = 12f
            setOnClickListener { showPinyinMenu() }
        }
        translationButton = Button(this).apply {
            text = getString(R.string.reader_translation_show)
            textSize = 12f
            setOnClickListener { toggleInlineChapterTranslation() }
        }
        searchButton = Button(this).apply {
            text = getString(R.string.search)
            textSize = 12f
            contentDescription = getString(R.string.search_description)
            isEnabled = false
            setOnClickListener {
                if (activeSearchCancellation != null) cancelActiveSearch() else showSearchInput()
            }
        }
        val toolsButton = Button(this).apply {
            text = getString(R.string.reader_tools)
            textSize = 12f
            contentDescription = getString(R.string.reader_tools_description)
            setOnClickListener { showReaderTools() }
        }
        val menuButtons = listOf(pinyinButton, translationButton, tableOfContentsButton, searchButton, styleButton, toolsButton)
        if (compactControls) {
            menuButtons.chunked(3).forEach { buttons ->
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                buttons.forEach { button ->
                    row.addView(button, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                }
                pinyinControls.addView(row, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            }
        } else {
            menuButtons.forEach { button ->
                pinyinControls.addView(button, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            }
        }
        readerChrome.addView(pinyinControls, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        val navigationControls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        readingProgressView = TextView(this).apply {
            setTextColor(Color.rgb(47, 93, 80))
            textSize = 13f
            gravity = Gravity.CENTER
            text = getString(R.string.reading_progress, 0.0)
            setPadding(12.dp, 0, 4.dp, 0)
        }
        readingProgressSeekBar = SeekBar(this).apply {
            max = ReadingProgress.MAX
            isEnabled = false
            contentDescription = getString(R.string.reading_progress_control)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                    if (fromUser) updateReadingProgressLabel(progress)
                }

                override fun onStartTrackingTouch(seekBar: SeekBar) {
                    if (documentUtf16Length <= 1 || navigationInFlight) return
                    trackingReadingProgress = true
                    pendingNavigationOrigin = captureReaderAnchor()
                }

                override fun onStopTrackingTouch(seekBar: SeekBar) {
                    trackingReadingProgress = false
                    val origin = pendingNavigationOrigin
                    pendingNavigationOrigin = null
                    if (documentUtf16Length <= 1 || origin == null) {
                        updateReadingProgress()
                        return
                    }
                    navigateToUtf16(
                        targetUtf16 = ReadingProgress.toOffset(seekBar.progress, documentUtf16Length),
                        returnAnchor = origin,
                        screenY = reader.paddingTop + 1,
                    )
                }
            })
        }
        previousLocationButton = Button(this).apply {
            text = getString(R.string.previous_location)
            textSize = 12f
            isEnabled = false
            contentDescription = getString(R.string.previous_location_description)
            setOnClickListener {
                val target = previousNavigationAnchor ?: return@setOnClickListener
                val origin = captureReaderAnchor() ?: return@setOnClickListener
                navigateToUtf16(target.globalUtf16, origin, target.screenY)
            }
        }
        if (compactControls) {
            navigationControls.orientation = LinearLayout.VERTICAL
            val positionRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            positionRow.addView(readingProgressView, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            positionRow.addView(previousLocationButton, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            navigationControls.addView(positionRow, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            navigationControls.addView(readingProgressSeekBar, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        } else {
            navigationControls.addView(readingProgressView, LinearLayout.LayoutParams(92.dp, LinearLayout.LayoutParams.WRAP_CONTENT))
            navigationControls.addView(readingProgressSeekBar, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            navigationControls.addView(previousLocationButton, LinearLayout.LayoutParams(132.dp, LinearLayout.LayoutParams.WRAP_CONTENT))
        }
        readerChrome.addView(
            navigationControls,
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        )
        chapterNavigationControls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            visibility = View.GONE
            addView(Button(this@MainActivity).apply {
                text = getString(R.string.previous_chapter)
                setOnClickListener { navigateAdjacentEpubChapter(-1) }
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(Button(this@MainActivity).apply {
                text = getString(R.string.next_chapter)
                setOnClickListener { navigateAdjacentEpubChapter(1) }
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        if (compactControls) {
            readerChrome.addView(chapterNavigationControls,
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        } else {
            navigationControls.addView(chapterNavigationControls,
                LinearLayout.LayoutParams(240.dp, LinearLayout.LayoutParams.WRAP_CONTENT))
        }
        readerFooter = TextView(this).apply {
            textSize = 11f
            gravity = Gravity.CENTER
            minHeight = 18.dp
            setPadding(8.dp, 0, 8.dp, 0)
            isClickable = false
        }
        updateReaderFooter()
        chapterProgressView = TextView(this).apply {
            textSize = 11f
            gravity = Gravity.CENTER
            minHeight = 18.dp
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(8.dp, 0, 8.dp, 0)
            visibility = View.GONE
            isClickable = false
        }
        val readerBody = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, 16.dp)
            addView(reader, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
            addView(chapterProgressView, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ))
            addView(readerFooter, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ))
        }
        root.addView(
            readerBody,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )
        root.addView(
            readerChrome,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM,
            ).apply { bottomMargin = 18.dp },
        )
        root.addView(
            selectionControls,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM,
            ),
        )
        val startOnBookshelf = savedInstanceState?.getBoolean(STATE_BOOKSHELF_VISIBLE)
            ?: !intent.getBooleanExtra(EXTRA_OPEN_READER, false)
        bookshelfHome = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true
            isFocusable = true
            setPadding(horizontalPadding, 16.dp, horizontalPadding, 8.dp)
            setBackgroundColor(Color.rgb(250, 248, 243))
            visibility = if (startOnBookshelf) View.VISIBLE else View.GONE
        }
        bookshelfHome.addView(TextView(this).apply {
            text = getString(R.string.bookshelf)
            textSize = 26f
            setTextColor(Color.rgb(35, 33, 29))
            setPadding(0, 0, 0, 12.dp)
        })
        continueReadingButton = Button(this).apply {
            visibility = View.GONE
            textSize = 16f
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setOnClickListener {
                val catalog = bookshelfSnapshot?.catalog ?: return@setOnClickListener
                val book = catalog.books.firstOrNull { it.bookId == catalog.currentBookId }
                    ?: catalog.books.maxByOrNull { it.lastOpenedAtEpochMillis }
                    ?: return@setOnClickListener
                if (book.bookId == currentDocumentSha256) openReaderFromBookshelf()
                else openCatalogBook(book)
            }
        }
        bookshelfHome.addView(continueReadingButton,
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        val bookshelfActions = LinearLayout(this).apply {
            orientation = if (compactControls) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
        }
        var bookshelfActionCount = 0
        fun bookshelfAction(label: Int, action: () -> Unit) {
            val button = Button(this).apply {
                text = getString(label)
                textSize = 12f
                setOnClickListener { action() }
            }
            val row = if (compactControls) {
                if (bookshelfActionCount % 2 == 0) {
                    bookshelfActions.addView(LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL })
                }
                bookshelfActions.getChildAt(bookshelfActionCount / 2) as LinearLayout
            } else {
                bookshelfActions
            }
            row.addView(button, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            bookshelfActionCount++
        }
        bookshelfAction(R.string.open_txt, ::openTxtPicker)
        bookshelfAction(R.string.open_epub, ::openEpubPicker)
        bookshelfAction(R.string.bookshelf_settings, ::showReaderStyle)
        bookshelfAction(R.string.bookshelf_manage) {
            bookshelfSnapshot?.let(::showBookshelfDialog)
        }
        bookshelfHome.addView(bookshelfActions)
        val accountAndTranslations = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        accountAndTranslations.addView(Button(this).apply {
            text = "계정 · 동기화"
            setOnClickListener { showSyncAccountMenu() }
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        accountAndTranslations.addView(Button(this).apply {
            text = "저장 번역 보기"
            setOnClickListener { showBookshelfTranslations() }
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        bookshelfHome.addView(accountAndTranslations)
        val syncAndMore = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        bookshelfSyncStatus = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.rgb(65, 62, 56))
            gravity = Gravity.CENTER_VERTICAL
            minHeight = 48.dp
            setPadding(8.dp, 0, 8.dp, 0)
            setOnClickListener { showSyncAccountMenu() }
        }
        syncAndMore.addView(bookshelfSyncStatus,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        renderSyncStatus()
        syncAndMore.addView(Button(this).apply {
            text = getString(R.string.bookshelf_more)
            setOnClickListener {
                val labels = arrayOf(
                    getString(R.string.bookshelf_add_folder),
                    getString(R.string.reading_time),
                    getString(R.string.azure_usage_title),
                )
                AlertDialog.Builder(this@MainActivity)
                    .setTitle(R.string.bookshelf_more)
                    .setItems(labels) { _, which ->
                        when (which) {
                            0 -> openFolderPicker()
                            1 -> showReadingTime()
                            2 -> showAzureUsage()
                        }
                    }
                    .setNegativeButton(android.R.string.cancel, null)
                    .show()
            }
        }, LinearLayout.LayoutParams(112.dp, LinearLayout.LayoutParams.WRAP_CONTENT))
        bookshelfHome.addView(syncAndMore)
        val bookshelfFindRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        bookshelfSearch = EditText(this).apply {
            hint = getString(R.string.bookshelf_search_hint)
            contentDescription = getString(R.string.bookshelf_search_hint)
            inputType = InputType.TYPE_CLASS_TEXT
            setSingleLine(true)
            setText((savedInstanceState?.getString(STATE_BOOKSHELF_QUERY)
                ?: intent.getStringExtra(STATE_BOOKSHELF_QUERY)).orEmpty())
        }
        bookshelfFindRow.addView(bookshelfSearch, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        bookshelfSort = Spinner(this).apply {
            contentDescription = getString(R.string.bookshelf_sort_description)
            adapter = ArrayAdapter.createFromResource(
                this@MainActivity,
                R.array.bookshelf_sort_options,
                android.R.layout.simple_spinner_dropdown_item,
            )
            setSelection((savedInstanceState?.getInt(STATE_BOOKSHELF_SORT)
                ?: intent.getIntExtra(STATE_BOOKSHELF_SORT, 0)).coerceIn(0, 1))
        }
        bookshelfFindRow.addView(bookshelfSort, LinearLayout.LayoutParams(132.dp, LinearLayout.LayoutParams.WRAP_CONTENT))
        bookshelfHome.addView(bookshelfFindRow)
        bookshelfStatusView = TextView(this).apply {
            text = getString(R.string.bookshelf_loading)
            setPadding(0, 12.dp, 0, 12.dp)
        }
        bookshelfHome.addView(bookshelfStatusView)
        bookshelfEmptyView = TextView(this).apply {
            text = getString(R.string.bookshelf_empty)
            textSize = 18f
            visibility = View.GONE
            setPadding(0, 24.dp, 0, 0)
        }
        bookshelfHome.addView(bookshelfEmptyView)
        bookshelfItems = ListView(this).apply {
            setOnItemClickListener { _, _, position, _ ->
                val book = visibleBookshelfBooks.getOrNull(position) ?: return@setOnItemClickListener
                if (book.bookId == currentDocumentSha256) openReaderFromBookshelf()
                else openCatalogBook(book)
            }
            setOnItemLongClickListener { _, _, position, _ ->
                visibleBookshelfBooks.getOrNull(position)?.let(::showBookEditMenu)
                true
            }
        }
        bookshelfHome.addView(bookshelfItems, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f,
        ))
        bookshelfSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = renderBookshelfItems()
            override fun afterTextChanged(s: Editable?) = Unit
        })
        bookshelfSort.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) =
                renderBookshelfItems()
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
        root.addView(bookshelfHome, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT,
        ))
        if (startOnBookshelf) {
            reader.visibility = View.INVISIBLE
            readerFooter.visibility = View.GONE
        }
        root.setOnApplyWindowInsetsListener { view, insets ->
            val bars = insets.systemBarInsets()
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        setContentView(root)
        syncExecutor.execute {
            val email = runCatching { supabaseAccount.current()?.email }.getOrNull()
            runOnUiThread { if (!isDestroyed) {
                signedInEmail = email
                accountStatusLoaded = true
                renderSyncStatus()
            } }
            if (email != null && bookshelfHome.visibility == View.VISIBLE) syncKnownBooksSilently()
        }
        updateReaderBackHandling()
        readingTimeScreenOn = getSystemService(PowerManager::class.java).isInteractive
        val screenFilter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(screenReceiver, screenFilter, Context.RECEIVER_NOT_EXPORTED)
        else {
            @Suppress("DEPRECATION")
            registerReceiver(screenReceiver, screenFilter)
        }
        screenReceiverRegistered = true
        val batteryFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(batteryReceiver, batteryFilter, Context.RECEIVER_NOT_EXPORTED)
        else {
            @Suppress("DEPRECATION")
            registerReceiver(batteryReceiver, batteryFilter)
        }
        batteryReceiverRegistered = true
        backupExecutor.execute {
            val result = runCatching {
                readingTimeStore().cleanStalePartials()
                readingTimeStore().load().orEmpty()
            }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                result.onSuccess { readingTimeLedger = ReadingTimeLedger(it); syncReadingTimer() }
                    .onFailure { error ->
                        readingTimeLoadError = error
                        Log.e(READING_TIME_TAG, "saved reading time unavailable; existing file preserved", error)
                    }
            }
        }

        blockExecutor.execute {
            val preparationStarted = SystemClock.elapsedRealtime()
            val removedPartials = TxtImporter.cleanStalePartials(importDirectory()) +
                metadataStore().cleanStalePartials() +
                readingPositionStore().cleanStalePartials() +
                bookCatalogStore().cleanStalePartials() +
                readerStyleStore().cleanStalePartials() +
                manualChapterStore().cleanStalePartials() +
                userMeaningStore().cleanStalePartials() +
                userAnnotationStore().cleanStalePartials() +
                savedChapterTranslationStore().cleanStalePartials()
            if (removedPartials > 0) {
                Log.i(IMPORT_TAG, "removedStalePartials=$removedPartials")
            }
            if (BuildConfig.DEBUG && intent.getBooleanExtra(EXTRA_PINYIN_PROBE, false)) {
                reportPinyinProbe()
            }
            val recentResult = runCatching {
                val metadata = metadataStore().load() ?: return@runCatching null
                val savedPosition = runCatching {
                    readingPositionStore().load(metadata.sha256)
                }.onFailure { error ->
                    Log.e(POSITION_TAG, "saved position ignored", error)
                }.getOrNull()
                val inspected = TxtImporter.inspectStored(
                    resolveStoredImport(metadata.storedName),
                    expectedEncoding = metadata.encoding,
                )
                if (
                    inspected.sha256 != metadata.sha256 ||
                    inspected.byteCount != metadata.byteCount ||
                    inspected.encoding != metadata.encoding
                ) {
                    throw IllegalStateException("최근 문서의 원본 검증값이 일치하지 않습니다.")
                }
                runCatching {
                    bookCatalogStore().reconcileCurrent(metadata, System.currentTimeMillis(), updateLastOpened = false)
                }.onFailure { error ->
                    Log.e(CATALOG_TAG, "catalog reconciliation deferred", error)
                }
                val summary = StreamingTextIndex.build(
                    original = inspected.storedFile,
                    destinationDirectory = File(cacheDir, TEXT_INDEX_DIRECTORY),
                    contentId = inspected.sha256,
                    encoding = inspected.encoding,
                    maxBlockUtf16 = MAX_BLOCK_UTF16,
                )
                val indexReader = StreamingTextIndex.Reader(summary.indexFile, summary.dataFile)
                try {
                    val savedBlockPosition = savedPosition
                        ?.takeIf { summary.blockCount > 0 && it.utf16Offset in 0..summary.utf16Length }
                        ?.let { position ->
                            indexReader.positionForUtf16(
                                position.utf16Offset.coerceAtMost(summary.utf16Length - 1),
                            )
                        }
                    val restoredAnchorPosition = restoredAnchor
                        ?.takeIf { summary.blockCount > 0 && it.globalUtf16 in 0 until summary.utf16Length }
                        ?.let { anchor -> indexReader.positionForUtf16(anchor.globalUtf16) }
                    val initialPosition = when {
                        restoredAnchorPosition != null -> restoredAnchorPosition
                        savedBlockPosition != null -> savedBlockPosition
                        else -> restoredPosition
                    }.coerceIn(0, maxOf(0, summary.blockCount - 1))
                    val initialBlocks = buildSet {
                        if (summary.blockCount > 0) add(0)
                        for (position in initialPosition - 2..initialPosition + 2) {
                            if (position in 0 until summary.blockCount) add(position)
                        }
                    }.associateWith(indexReader::blockAt)
                    val resolvedSavedPosition = if (savedPosition != null && savedBlockPosition != null) {
                        ReadingPositionResolver.resolve(
                            currentDocumentSha256 = metadata.sha256,
                            documentUtf16Length = summary.utf16Length,
                            containingBlockPosition = savedBlockPosition,
                            availableBlocks = initialBlocks,
                            saved = savedPosition,
                        )
                    } else {
                        null
                    }
                    PreparedRecentDocument(
                        metadata = metadata,
                        indexReader = indexReader,
                        initialBlocks = initialBlocks,
                        utf16Length = summary.utf16Length,
                        savedPosition = resolvedSavedPosition,
                        restoredAnchorPosition = restoredAnchorPosition,
                        epubChapters = runCatching {
                            epubPublicationStore().load(metadata.sha256)?.chapters.orEmpty()
                        }.onFailure { Log.w(CHAPTER_TAG, "EPUB chapter shortcuts unavailable", it) }
                            .getOrDefault(emptyList()),
                    )
                } catch (error: Exception) {
                    indexReader.close()
                    throw error
                }
            }
            val recent = recentResult.getOrNull()
            val metadata = recent?.metadata
            val stylePreferences = runCatching {
                readerStyleStore().load() ?: ReaderStylePreferences()
            }.onFailure { error ->
                Log.e(STYLE_TAG, "saved reader style ignored", error)
            }.getOrDefault(ReaderStylePreferences())
            val resolvedStyle = stylePreferences.resolved(metadata?.sha256)
            val resolvedTypeface = runCatching { readerFontStore().load() }
                .onFailure { Log.e(STYLE_TAG, "saved reading font ignored", it) }.getOrNull()
            val sourceText = ReaderFixture.text
            val documentName = metadata?.displayName ?: getString(R.string.fixture_name)
            val blockSource: TextBlockSource = if (recent != null) {
                IndexedTextBlockSource(
                    reader = recent.indexReader,
                    deliver = { action -> reader.post { action() } },
                    initialBlocks = recent.initialBlocks,
                )
            } else {
                InMemoryTextBlockSource(TextBlocker.split(sourceText, MAX_BLOCK_UTF16))
            }
            runOnUiThread {
                if (isDestroyed) {
                    blockSource.close()
                    return@runOnUiThread
                }
                currentReaderStyle = resolvedStyle
                volumeKeysTurnPages = stylePreferences.volumeKeysTurnPages
                animatePageTurns = stylePreferences.animatePageTurns
                topTapPercent = stylePreferences.topTapPercent
                bottomTapPercent = stylePreferences.bottomTapPercent
                currentReaderTypeface = resolvedTypeface
                applyReaderTheme(resolvedStyle)
                val adapter = TextBlockAdapter(blockSource, renderer, resolvedStyle)
                adapter.setCustomTypeface(resolvedTypeface)
                currentDocumentSha256 = metadata?.sha256
                epubChapters = recent?.epubChapters.orEmpty()
                syncReadingTimer()
                textBlockAdapter = adapter
                reader.adapter = adapter
                chapterTranslationDecoration?.let(reader::removeItemDecoration)
                chapterTranslationDecoration = ChapterTranslationDecoration(adapter).also(reader::addItemDecoration)
                inlineChapterTranslation = null
                translationButton.text = getString(R.string.reader_translation_show)
                adapter.setPinyinMode(pinyinMode)
                adapter.restorePinyinOverrides(restoredPinyinOverrides(savedInstanceState))
                val documentLength = recent?.utf16Length ?: sourceText.length
                documentUtf16Length = documentLength
                val chapterProgress = EpubChapterProgress(epubChapters, documentLength)
                epubChapterProgress = chapterProgress
                chapterNavigationControls.visibility = if (chapterProgress.distinctChapterCount > 1)
                    View.VISIBLE else View.GONE
                chapterProgressView.visibility = View.GONE
                previousNavigationAnchor = previousNavigationAnchor?.takeIf { anchor ->
                    anchor.position in 0 until blockSource.blockCount &&
                        anchor.globalUtf16 in 0 until documentLength
                }
                readingProgressSeekBar.isEnabled = documentLength > 1
                previousLocationButton.isEnabled = previousNavigationAnchor != null
                if (renderer == BlockRenderer.TEXT_VIEW && documentLength > 0) {
                    val delay = intent.getIntExtra(EXTRA_SELECTION_DELAY, DEFAULT_SELECTION_DELAY)
                        .takeIf { it in SELECTION_DELAYS } ?: DEFAULT_SELECTION_DELAY
                    selectionGestureController = SelectionGestureController(
                        reader = reader,
                        adapter = adapter,
                        text = recent?.let {
                            CachedBlockSelectionTextNavigator(documentLength, adapter::cachedBlockAt)
                        } ?: StringSelectionTextNavigator(sourceText),
                        confirmationDelayMillis = delay.toLong(),
                        onSelectionChanged = { range ->
                            selectionRequestGate.selectionChanged()
                            cancelDictionaryLookup()
                            selectionControls.visibility = if (range == null) View.GONE else View.VISIBLE
                            if (range != null) setReaderChromeVisible(false)
                        },
                        onSelectionCompleted = { range ->
                            preserveReaderAnchor { adapter.setCompletedPinyinSelection(range) }
                        },
                    )
                    restoredSelection(savedInstanceState, documentLength)?.let { restored ->
                        selectionGestureController?.restoreSelection(restored)
                    }
                    val pinyinAdapter by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
                        val table = assets.open(UnihanPinyinTable.ASSET_PATH).use(UnihanPinyinTable::load)
                        UnihanPinyinAdapter(table)
                    }
                    pinyinCoordinator = PinyinBlockCoordinator(
                        blockCount = blockSource.blockCount,
                        blockAt = adapter::blockAtOrNull,
                        worker = pinyinExecutor,
                        deliver = { action -> reader.post { action() } },
                        convert = { block -> pinyinAdapter.convert(block.text) },
                        onUpdate = { readings ->
                            if (pinyinMode == PinyinDisplayMode.ORIGINAL) {
                                adapter.setPinyinReadings(readings)
                            } else if (reader.scrollState != RecyclerView.SCROLL_STATE_IDLE) {
                                pendingPinyinReadings = readings
                            } else {
                                applyPinyinReadings(readings)
                            }
                        },
                    )
                    adapter.onBlockLoaded = {
                        if (pinyinMode != PinyinDisplayMode.ORIGINAL) reader.post { requestVisiblePinyin() }
                    }
                    reader.addOnScrollListener(pinyinScrollListener)
                }
                val savedReadingAnchor = recent?.savedPosition
                val restoredReadingAnchor = if (recent != null) {
                    recent.restoredAnchorPosition?.let { restoredAnchor?.copy(position = it) }
                } else {
                    restoredAnchor
                }
                savedReadingAnchor?.let { position ->
                    Log.i(
                        POSITION_TAG,
                        "restoring document=${position.documentSha256} block=${position.blockIndex} " +
                            "utf16=${position.utf16Offset}",
                    )
                }
                val requestedReaderAnchor = restoredReadingAnchor ?: savedReadingAnchor?.let { position ->
                    ReaderAnchor(
                        position = position.blockIndex,
                        globalUtf16 = position.utf16Offset,
                        screenY = reader.paddingTop + 1,
                    )
                }
                if (requestedReaderAnchor != null || savedInstanceState != null) {
                    reader.post {
                        if (requestedReaderAnchor != null) {
                            val viewportTop = reader.paddingTop + 1
                            val viewportBottom = (reader.height - reader.paddingBottom - 1)
                                .coerceAtLeast(viewportTop)
                            val screenY = if (reader.width != restoredWidth) {
                                viewportTop
                            } else {
                                requestedReaderAnchor.screenY.coerceIn(viewportTop, viewportBottom)
                            }
                            restoreReaderAnchor(requestedReaderAnchor.copy(screenY = screenY))
                        } else {
                            val offset = if (reader.width == restoredWidth) restoredOffset else 0
                            readerLayoutManager.scrollToPositionWithOffset(restoredPosition, offset)
                        }
                    }
                }
                metadata?.sha256?.let { bookId ->
                    loadSavedInlineChapter(bookId, requestedReaderAnchor?.globalUtf16 ?: 0, announceMissing = false)
                }
                reader.post { updateReadingProgress() }
                reader.postDelayed({ updateReadingProgress() }, NAVIGATION_SETTLE_DELAY_MS)
                statusView.text = recentResult.exceptionOrNull()?.let { error ->
                    getString(R.string.reader_import_failed, error.message ?: getString(R.string.unknown_error))
                } ?: getString(
                    R.string.reader_ready,
                    documentName,
                    metadata?.encoding ?: "fixture",
                    blockSource.blockCount,
                    documentLength,
                )
                bookshelfButton.isEnabled = true
                styleButton.isEnabled = true
                tableOfContentsButton.isEnabled = documentLength > 0
                searchButton.isEnabled = documentLength > 0
                Log.i(
                    BLOCK_SOURCE_TAG,
                    "source=${if (recent == null) "memory" else "indexed"} " +
                        "blocks=${blockSource.blockCount} utf16=$documentLength " +
                        "prepareMs=${SystemClock.elapsedRealtime() - preparationStarted}",
                )
                if (BuildConfig.DEBUG && intent.getBooleanExtra(EXTRA_PROBE, false)) {
                    reader.post { reportRendererProbe(adapter, renderer) }
                }
                if (pinyinMode != PinyinDisplayMode.ORIGINAL) {
                    reader.post { requestVisiblePinyin() }
                }
                refreshHighlights()
            }
        }
        if (startOnBookshelf) showBookshelf()
    }

    private fun handleReaderChromeClick() {
        if (::selectionControls.isInitialized && selectionControls.visibility == View.VISIBLE) {
            val controller = selectionGestureController
            if (controller != null) {
                controller.cancelSelection()
            } else {
                textBlockAdapter?.setSelection(null)
                selectionControls.visibility = View.GONE
            }
            return
        }
        setReaderChromeVisible(!readerChromeVisible, animate = true)
    }

    private fun pageReader(direction: Int): Boolean {
        if (::selectionControls.isInitialized && selectionControls.visibility == View.VISIBLE) {
            handleReaderChromeClick()
            return true
        }
        setReaderChromeVisible(false, animate = true)
        if (::bookmarkButton.isInitialized) bookmarkButton.text = getString(R.string.bookmark_add_short)
        val page = (reader.height * 0.88f).toInt().coerceAtLeast(1)
        reader.animate().cancel()
        reader.alpha = 1f
        reader.translationY = 0f
        reader.stopScroll()
        retainedReaderAnchor = null
        anchorRestoreGeneration++
        val distance = direction.coerceIn(-1, 1) * page
        reader.scrollBy(0, distance)
        if (animatePageTurns && ValueAnimator.areAnimatorsEnabled()) {
            reader.alpha = 0.82f
            reader.animate().alpha(1f).setDuration(PAGE_TURN_ANIMATION_MS).start()
        }
        reader.postOnAnimation { updateReadingProgress() }
        reader.removeCallbacks(pagePositionSave)
        reader.postDelayed(pagePositionSave, NAVIGATION_SETTLE_DELAY_MS)
        Log.i(NAVIGATION_TAG, "tap page direction=$direction pixels=$distance")
        return true
    }

    private fun setReaderChromeVisible(visible: Boolean, animate: Boolean = false) {
        if (!::readerChrome.isInitialized || readerChromeVisible == visible) return
        readerChromeVisible = visible
        readerChrome.animate().cancel()
        if (!animate || !ValueAnimator.areAnimatorsEnabled()) {
            readerChrome.alpha = 1f
            readerChrome.translationY = 0f
            readerChrome.visibility = if (visible) View.VISIBLE else View.GONE
        } else if (visible) {
            readerChrome.alpha = 0f
            readerChrome.translationY = 8.dp.toFloat()
            readerChrome.visibility = View.VISIBLE
            readerChrome.animate().alpha(1f).translationY(0f).setDuration(READER_CHROME_ANIMATION_MS).start()
        } else {
            readerChrome.animate().alpha(0f).translationY(8.dp.toFloat())
                .setDuration(READER_CHROME_ANIMATION_MS)
                .withEndAction {
                    if (!readerChromeVisible) readerChrome.visibility = View.GONE
                }
                .start()
        }
        if (::reader.isInitialized) {
            reader.sendAccessibilityEvent(
                android.view.accessibility.AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED,
            )
        }
    }

    private fun openTxtPicker() {
        val picker = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/plain"
        }
        @Suppress("DEPRECATION")
        startActivityForResult(picker, REQUEST_OPEN_TXT)
    }

    private fun openEpubPicker() {
        val picker = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            // Some Samsung and cloud document providers report EPUB as ZIP or application/octet-stream.
            // Show every openable file and validate the EPUB container after selection.
            type = "*/*"
        }
        @Suppress("DEPRECATION")
        startActivityForResult(picker, REQUEST_OPEN_EPUB)
    }

    private fun openFolderPicker() {
        if (folderCancellation != null) return
        @Suppress("DEPRECATION")
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }, REQUEST_OPEN_FOLDER)
    }

    private fun showBackupRestoreMenu() {
        if (backupOperationInProgress) {
            Toast.makeText(this, R.string.backup_restore_busy, Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.backup_restore)
            .setItems(
                arrayOf(
                    getString(R.string.backup_create),
                    getString(R.string.restore_open),
                ),
            ) { _, which ->
                if (which == 0) showBackupContentsChoice() else openRestorePicker()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showBackupContentsChoice() {
        AlertDialog.Builder(this)
            .setTitle(R.string.backup_contents_title)
            .setMessage(R.string.backup_contents_message)
            .setPositiveButton(R.string.backup_include_originals) { _, _ -> openBackupDestination(true) }
            .setNeutralButton(R.string.backup_without_originals) { _, _ -> openBackupDestination(false) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun openBackupDestination(includeOriginals: Boolean) {
        pendingBackupIncludesOriginals = includeOriginals
        val timestamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val picker = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/vnd.worldviewer.backup"
            putExtra(Intent.EXTRA_TITLE, "worldviewer-$timestamp.wvb")
        }
        @Suppress("DEPRECATION")
        startActivityForResult(picker, REQUEST_CREATE_BACKUP)
    }

    private fun openRestorePicker() {
        val picker = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        @Suppress("DEPRECATION")
        startActivityForResult(picker, REQUEST_OPEN_BACKUP)
    }

    private fun createBackup(uri: Uri, includeOriginals: Boolean) {
        val position = captureReadingPosition()
        beginBackupOperation(getString(R.string.backup_creating), isRestore = false)
        backupExecutor.execute {
            var temporary: File? = null
            val result = runCatching {
                temporary = File.createTempFile("worldviewer-backup-", ".wvb", cacheDir)
                position?.let { current ->
                    positionExecutor.submit { readingPositionStore().save(current) }.get()
                }
                val preview = WorldViewerBackup(filesDir, ::availableStorageBytes).create(
                    destination = requireNotNull(temporary),
                    includeOriginalTexts = includeOriginals,
                )
                try {
                    val output = contentResolver.openOutputStream(uri, "wt")
                        ?: throw BackupFormatException("선택한 위치에 백업을 쓸 수 없습니다.")
                    output.buffered().use { destination ->
                        requireNotNull(temporary).inputStream().buffered().use { source ->
                            source.copyTo(destination)
                        }
                    }
                } catch (error: Exception) {
                    if (error is BackupFormatException) throw error
                    throw BackupFormatException(
                        "선택한 위치에 백업을 저장하지 못했습니다. 저장 공간과 쓰기 권한을 확인하세요.",
                        error,
                    )
                }
                preview
            }
            temporary?.delete()
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                endBackupOperation()
                result.onSuccess { preview ->
                    statusView.text = getString(
                        R.string.backup_created,
                        preview.entries.size,
                        Formatter.formatShortFileSize(this, preview.totalBytes),
                    )
                    Toast.makeText(this, R.string.backup_created_short, Toast.LENGTH_SHORT).show()
                    Log.i(
                        RESTORE_TAG,
                        "backup created entries=${preview.entries.size} bytes=${preview.totalBytes} " +
                            "originals=${preview.originalTextCount}",
                    )
                }.onFailure { error -> showBackupRestoreFailure(R.string.backup_failed, error) }
            }
        }
    }

    private fun inspectRestore(uri: Uri, displayName: String) {
        // Freeze reading time and position from inspection through the preview decision.
        // Otherwise the app's own timer can invalidate the preview before Restore is tapped.
        beginBackupOperation(getString(R.string.restore_inspecting, displayName), isRestore = true)
        backupExecutor.execute {
            var temporary: File? = null
            val result = runCatching {
                temporary = File.createTempFile("worldviewer-restore-", ".wvb", cacheDir)
                copyRestoreSource(uri, requireNotNull(temporary))
                WorldViewerRestore(filesDir, ::availableStorageBytes).preview(requireNotNull(temporary))
            }
            runOnUiThread {
                if (isDestroyed) {
                    temporary?.delete()
                    return@runOnUiThread
                }
                if (result.isSuccess) endBackupOperation(keepRestoreGuard = true)
                else endBackupOperation()
                result.onSuccess { preview -> showRestorePreview(requireNotNull(temporary), displayName, preview) }
                    .onFailure { error ->
                        temporary?.delete()
                        showBackupRestoreFailure(R.string.restore_inspect_failed, error)
                    }
            }
        }
    }

    private fun copyRestoreSource(uri: Uri, destination: File) {
        val declaredSize = contentSize(uri)
        if (declaredSize != null && declaredSize > MAX_BACKUP_ARCHIVE_BYTES) {
            throw BackupFormatException("백업 파일이 허용 크기를 넘습니다.")
        }
        if (
            declaredSize != null &&
            availableStorageBytes(cacheDir) < declaredSize + TEMPORARY_SPACE_MARGIN_BYTES
        ) {
            throw BackupFormatException("백업을 검사할 임시 공간이 부족합니다. 기기 저장 공간을 확보하세요.")
        }
        try {
            val input = contentResolver.openInputStream(uri)
                ?: throw BackupFormatException("선택한 백업 파일을 읽을 수 없습니다.")
            input.buffered().use { source ->
                destination.outputStream().buffered().use { output ->
                    val buffer = ByteArray(BACKUP_COPY_BUFFER_SIZE)
                    var copied = 0L
                    while (true) {
                        val read = source.read(buffer)
                        if (read < 0) break
                        copied += read
                        if (copied > MAX_BACKUP_ARCHIVE_BYTES) {
                            throw BackupFormatException("백업 파일이 허용 크기를 넘습니다.")
                        }
                        output.write(buffer, 0, read)
                    }
                }
            }
        } catch (error: Exception) {
            if (error is BackupFormatException) throw error
            throw BackupFormatException(
                "백업 파일을 임시 공간에 복사하지 못했습니다. 저장 공간과 읽기 권한을 확인하세요.",
                error,
            )
        }
    }

    private fun showRestorePreview(file: File, displayName: String, preview: RestorePreview) {
        pendingRestoreFile?.delete()
        pendingRestoreFile = file
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LOCKED
        val message = getString(
            R.string.restore_preview_message,
            displayName,
            DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                .format(Date(preview.backup.createdAtEpochMillis)),
            preview.backup.entries.size,
            Formatter.formatShortFileSize(this, preview.backup.totalBytes),
            preview.backup.originalTextCount,
            preview.newPaths.size,
            preview.unchangedPaths.size,
            preview.conflicts.size,
        )
        val builder = AlertDialog.Builder(this)
            .setTitle(R.string.restore_preview_title)
            .setMessage(message)
        if (preview.conflicts.isNotEmpty()) {
            builder
                .setPositiveButton(R.string.restore_keep_existing) { _, _ ->
                    if (pendingRestoreFile === file) pendingRestoreFile = null
                    applyRestore(file, preview, RestoreConflictPolicy.KEEP_EXISTING)
                }
                .setNeutralButton(R.string.restore_replace_existing) { _, _ ->
                    if (pendingRestoreFile === file) pendingRestoreFile = null
                    applyRestore(file, preview, RestoreConflictPolicy.REPLACE_EXISTING)
                }
        } else {
            builder.setPositiveButton(R.string.restore_apply) { _, _ ->
                if (pendingRestoreFile === file) pendingRestoreFile = null
                applyRestore(file, preview, RestoreConflictPolicy.KEEP_EXISTING)
            }
        }
        val dialog = builder
            .setNegativeButton(android.R.string.cancel) { _, _ -> clearPendingRestore(file) }
            .create()
        dialog.setOnCancelListener { clearPendingRestore(file) }
        dialog.show()
    }

    private fun clearPendingRestore(file: File) {
        if (pendingRestoreFile === file) {
            pendingRestoreFile = null
            restoreInProgress = false
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            syncReadingTimer()
        }
        file.delete()
    }

    private fun applyRestore(file: File, preview: RestorePreview, policy: RestoreConflictPolicy) {
        beginBackupOperation(getString(R.string.restore_applying), isRestore = true)
        backupExecutor.execute {
            val result = runCatching {
                positionExecutor.submit { }.get()
                WorldViewerRestore(filesDir, ::availableStorageBytes).restore(file, policy, preview)
            }
            file.delete()
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                result.onSuccess { restored ->
                    endBackupOperation(keepRestoreGuard = true)
                    Log.i(
                        RESTORE_TAG,
                        "restore applied=${restored.appliedPaths.size} skipped=${restored.skippedPaths.size} " +
                            "policy=$policy",
                    )
                    Toast.makeText(this, R.string.restore_complete, Toast.LENGTH_SHORT).show()
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                }.onFailure { error ->
                    endBackupOperation()
                    showBackupRestoreFailure(R.string.restore_failed, error)
                }
            }
        }
    }

    private fun beginBackupOperation(message: String, isRestore: Boolean) {
        backupOperationInProgress = true
        restoreInProgress = isRestore
        syncReadingTimer()
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LOCKED
        statusView.text = message
        backupOperationDialog = AlertDialog.Builder(this)
            .setTitle(R.string.backup_restore)
            .setMessage(message)
            .setCancelable(false)
            .show()
    }

    private fun endBackupOperation(keepRestoreGuard: Boolean = false) {
        backupOperationDialog?.dismiss()
        backupOperationDialog = null
        backupOperationInProgress = false
        if (!keepRestoreGuard) {
            restoreInProgress = false
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        syncReadingTimer()
    }

    private fun showBackupRestoreFailure(title: Int, error: Throwable) {
        Log.e(RESTORE_TAG, "backup or restore operation failed", error)
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(error.message ?: getString(R.string.unknown_error))
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    @Suppress("UsableSpace")
    private fun availableStorageBytes(path: File): Long = runCatching {
        val storage = getSystemService(StorageManager::class.java)
        storage.getAllocatableBytes(storage.getUuidForPath(path))
    }.getOrElse { path.usableSpace }

    private fun showBookshelf() {
        cancelDeepSeekChapter()
        if (bookshelfHome.visibility != View.VISIBLE) {
            val leavingPosition = captureReadingPosition()
            persistReadingPosition()
            if (signedInEmail != null && leavingPosition != null) {
                positionExecutor.execute {
                    runCatching { syncKnownBooksSilently() }
                        .onFailure { Log.w("WorldViewerSync", "background sync deferred", it) }
                }
            }
            selectionGestureController?.cancelSelection()
        }
        reader.animate().cancel()
        reader.alpha = 1f
        reader.translationY = 0f
        setReaderChromeVisible(false)
        reader.visibility = View.INVISIBLE
        chapterProgressView.visibility = View.GONE
        readerFooter.visibility = View.GONE
        bookshelfHome.visibility = View.VISIBLE
        syncReadingTimer()
        rootLayout.setBackgroundColor(Color.rgb(250, 248, 243))
        applySystemBarAppearance(false)
        updateReaderBackHandling()
        bookshelfStatusView.text = getString(R.string.bookshelf_loading)
        bookshelfStatusView.visibility = View.VISIBLE
        bookshelfButton.isEnabled = false
        styleButton.isEnabled = false
        tableOfContentsButton.isEnabled = false
        blockExecutor.execute {
            val result = runCatching {
                positionExecutor.submit { }.get()
                val catalog = bookCatalogStore().load() ?: BookCatalog(currentBookId = null, books = emptyList())
                val progress = catalog.books.mapNotNull { book ->
                    runCatching {
                        val position = readingPositionStore().load(book.documentSha256) ?: return@runCatching null
                        val indexDirectory = File(cacheDir, TEXT_INDEX_DIRECTORY)
                        StreamingTextIndex.Reader(
                            File(indexDirectory, "${book.documentSha256}.index"),
                            File(indexDirectory, "${book.documentSha256}.blocks"),
                        ).use { index ->
                            book.bookId to ReadingProgress.fromOffset(position.utf16Offset, index.utf16Length)
                        }
                    }.onFailure { error ->
                        Log.w(CATALOG_TAG, "recent progress unavailable book=${book.bookId}", error)
                    }.getOrNull()
                }.toMap()
                BookshelfSnapshot(catalog, progress)
            }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                bookshelfButton.isEnabled = activeImportCancellation == null
                styleButton.isEnabled = activeImportCancellation == null
                tableOfContentsButton.isEnabled = activeImportCancellation == null && documentUtf16Length > 0
                result.onSuccess(::renderBookshelfHome)
                    .onFailure { error -> showLibraryFailure(getString(R.string.bookshelf_load_failed), error) }
            }
        }
    }

    private fun renderBookshelfHome(snapshot: BookshelfSnapshot) {
        bookshelfSnapshot = snapshot
        bookshelfStatusView.visibility = View.GONE
        val recent = snapshot.catalog.books.firstOrNull { it.bookId == snapshot.catalog.currentBookId }
            ?: snapshot.catalog.books.maxByOrNull { it.lastOpenedAtEpochMillis }
        continueReadingButton.visibility = if (recent == null) View.GONE else View.VISIBLE
        if (recent != null) {
            val progress = snapshot.progressTenths[recent.bookId]
            continueReadingButton.text = getString(R.string.bookshelf_continue_reading, recent.displayName,
                progress?.let { " · ${it / 10.0}%" }.orEmpty())
        }
        renderBookshelfItems()
    }

    private fun renderBookshelfItems() {
        val snapshot = bookshelfSnapshot ?: return
        val sort = if (bookshelfSort.selectedItemPosition == 1) BookshelfSort.TITLE else BookshelfSort.RECENT
        val displayedBooks = BookshelfList.visible(snapshot.catalog.books, bookshelfSearch.text.toString(), sort)
        visibleBookshelfBooks = displayedBooks
        bookshelfEmptyView.text = getString(
            if (snapshot.catalog.books.isEmpty()) R.string.bookshelf_empty else R.string.bookshelf_no_results,
        )
        bookshelfEmptyView.visibility = if (displayedBooks.isEmpty()) View.VISIBLE else View.GONE
        bookshelfItems.adapter = object : ArrayAdapter<CharSequence>(
            this,
            android.R.layout.simple_list_item_1,
            displayedBooks.map(BookCatalogEntry::displayName),
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val book = displayedBooks[position]
                val row = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(8.dp, 8.dp, 8.dp, 8.dp)
                }
                row.addView(bookCoverView(book), LinearLayout.LayoutParams(64.dp, 88.dp).apply {
                    marginEnd = 12.dp
                })
                val title = if (book.bookId == snapshot.catalog.currentBookId) {
                    getString(R.string.bookshelf_current, book.displayName)
                } else {
                    book.displayName
                }
                val details = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
                details.addView(TextView(context).apply {
                    text = title
                    textSize = 16f
                    setTextColor(Color.rgb(35, 33, 29))
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                })
                details.addView(TextView(context).apply {
                    text = getString(R.string.bookshelf_details, book.encoding, book.byteCount)
                    textSize = 12f
                    setTextColor(Color.rgb(82, 79, 74))
                    maxLines = 2
                })
                details.addView(TextView(context).apply {
                    val opened = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                        .format(Date(book.lastOpenedAtEpochMillis))
                    val progress = snapshot.progressTenths[book.bookId]
                    text = if (progress == null) {
                        getString(R.string.bookshelf_recent, opened)
                    } else {
                        getString(R.string.bookshelf_recent_progress, opened, progress / 10.0)
                    }
                    textSize = 13f
                    setTextColor(if (progress == null) Color.rgb(82, 79, 74)
                        else Color.rgb(35, 87, 72))
                    maxLines = 2
                })
                row.addView(details, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                return row
            }
        }
    }

    private fun bookCoverView(book: BookCatalogEntry): View {
        val coverFile = File(bookCoverDirectory(), "${book.bookId}.cover")
        if (coverFile.isFile) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(coverFile.path, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 256 || bounds.outHeight / sample > 352) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(coverFile.path, options)?.let { bitmap ->
                return ImageView(this).apply {
                    setImageBitmap(bitmap)
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    contentDescription = getString(R.string.bookshelf_custom_cover, book.displayName)
                }
            }
        }
        val generated = AutoBookCover.from(book.bookId, book.displayName)
        return TextView(this).apply {
            text = generated.initial
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(generated.colorArgb)
                cornerRadius = 6.dp.toFloat()
            }
        }
    }

    private fun openReaderFromBookshelf() {
        currentDocumentSha256?.let { bookId ->
            blockExecutor.execute {
                runCatching { bookCatalogStore().markOpened(bookId, System.currentTimeMillis()) }
                    .onFailure { error -> Log.e(CATALOG_TAG, "recent book timestamp update failed", error) }
            }
        }
        bookshelfHome.visibility = View.GONE
        reader.visibility = View.VISIBLE
        readerFooter.visibility = View.VISIBLE
        reader.post { updateReadingProgress() }
        syncReadingTimer()
        rootLayout.setBackgroundColor(currentReaderStyle.resolvedBackgroundColor())
        applySystemBarAppearance(hasDarkReaderBackground(currentReaderStyle))
        updateReaderBackHandling()
        reader.requestFocus()
        if (pinyinMode != PinyinDisplayMode.ORIGINAL) reader.post { requestVisiblePinyin() }
    }

    private fun bookshelfLabels(snapshot: BookshelfSnapshot): Array<CharSequence> =
        snapshot.catalog.books.map { book ->
            val title = if (book.bookId == snapshot.catalog.currentBookId) {
                getString(R.string.bookshelf_current, book.displayName)
            } else {
                book.displayName
            }
            val cover = AutoBookCover.from(book.bookId, book.displayName)
            val prefix = "■ ${cover.initial}  "
            SpannableString(
                prefix + getString(
                    R.string.bookshelf_item,
                    title,
                    book.encoding,
                    book.byteCount,
                    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(
                        Date(book.lastOpenedAtEpochMillis),
                    ),
                    snapshot.progressTenths[book.bookId]?.let { progress ->
                        getString(R.string.bookshelf_progress_suffix, progress / 10.0)
                    }.orEmpty(),
                ),
            ).apply {
                setSpan(
                    ForegroundColorSpan(cover.colorArgb),
                    0,
                    prefix.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
            }
        }.toTypedArray()

    private fun showBookshelfDialog(snapshot: BookshelfSnapshot) {
        val catalog = snapshot.catalog
        if (catalog.books.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle(R.string.bookshelf)
                .setMessage(R.string.bookshelf_empty)
                .setPositiveButton(R.string.open_txt) { _, _ -> openTxtPicker() }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
            return
        }
        val labels = bookshelfLabels(snapshot)
        var selected = catalog.books.indexOfFirst { it.bookId == catalog.currentBookId }.coerceAtLeast(0)
        var updateActions: () -> Unit = {}
        lateinit var dialog: AlertDialog
        dialog = AlertDialog.Builder(this)
            .setTitle(R.string.bookshelf)
            .setSingleChoiceItems(labels, selected) { _, which ->
                selected = which
                updateActions()
            }
            .setPositiveButton(R.string.bookshelf_open, null)
            .setNeutralButton(R.string.bookshelf_remove, null)
            .setNegativeButton(android.R.string.cancel, null)
            .create()
        dialog.setOnShowListener {
            val openButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            val removeButton = dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
            updateActions = {
                val selectedBook = catalog.books.getOrNull(selected)
                val isCurrent = selectedBook?.bookId == catalog.currentBookId
                openButton.isEnabled = selectedBook != null && !isCurrent
                removeButton.isEnabled = selectedBook != null && !isCurrent
            }
            openButton.setOnClickListener {
                val selectedBook = catalog.books.getOrNull(selected) ?: return@setOnClickListener
                dialog.dismiss()
                openCatalogBook(selectedBook)
            }
            removeButton.setOnClickListener {
                val selectedBook = catalog.books.getOrNull(selected) ?: return@setOnClickListener
                dialog.dismiss()
                confirmCatalogRemoval(selectedBook)
            }
            updateActions()
        }
        dialog.show()
    }

    private fun showBookEditMenu(book: BookCatalogEntry) {
        AlertDialog.Builder(this)
            .setTitle(book.displayName)
            .setItems(arrayOf(
                getString(R.string.bookshelf_rename),
                getString(R.string.bookshelf_choose_cover),
                getString(R.string.bookshelf_reset_cover),
            )) { _, which ->
                when (which) {
                    0 -> showRenameBook(book)
                    1 -> openBookCoverPicker(book)
                    2 -> {
                        File(bookCoverDirectory(), "${book.bookId}.cover").delete()
                        showBookshelf()
                    }
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showRenameBook(book: BookCatalogEntry) {
        val input = EditText(this).apply {
            setSingleLine(true)
            setText(book.displayName)
            selectAll()
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.bookshelf_rename)
            .setView(input)
            .setPositiveButton(R.string.table_of_contents_save) { _, _ ->
                val title = input.text.toString().trim()
                blockExecutor.execute {
                    val result = runCatching {
                        val catalog = bookCatalogStore().rename(book.bookId, title)
                        if (catalog.currentBookId == book.bookId) {
                            metadataStore().load()?.let { metadataStore().save(it.copy(displayName = title)) }
                        }
                    }
                    runOnUiThread {
                        if (!isDestroyed) result.onSuccess { showBookshelf() }
                            .onFailure { showLibraryFailure(getString(R.string.bookshelf_rename), it) }
                    }
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun openBookCoverPicker(book: BookCatalogEntry) {
        pendingCoverBookId = book.bookId
        @Suppress("DEPRECATION")
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
        }, REQUEST_OPEN_COVER)
    }

    private fun importBookCover(uri: Uri, bookId: String) {
        blockExecutor.execute {
            val result = runCatching {
                val directory = bookCoverDirectory().apply { if (!exists() && !mkdirs()) error("표지 저장 공간을 만들 수 없습니다.") }
                val temporary = File.createTempFile("cover-", ".partial", directory)
                try {
                    var size = 0L
                    contentResolver.openInputStream(uri).use { input ->
                        requireNotNull(input) { "선택한 이미지를 읽을 수 없습니다." }
                        temporary.outputStream().use { output ->
                            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                            while (true) {
                                val read = input.read(buffer)
                                if (read < 0) break
                                size += read
                                if (size > MAX_COVER_BYTES) error("표지 이미지는 10MiB 이하여야 합니다.")
                                output.write(buffer, 0, read)
                            }
                        }
                    }
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(temporary.path, bounds)
                    if (bounds.outWidth !in 1..MAX_COVER_DIMENSION || bounds.outHeight !in 1..MAX_COVER_DIMENSION) {
                        error("지원하지 않는 표지 이미지입니다.")
                    }
                    val target = File(directory, "$bookId.cover")
                    try {
                        Files.move(
                            temporary.toPath(), target.toPath(),
                            StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING,
                        )
                    } catch (_: AtomicMoveNotSupportedException) {
                        Files.move(temporary.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
                    }
                } finally {
                    temporary.delete()
                }
            }
            runOnUiThread {
                if (!isDestroyed) result.onSuccess { showBookshelf() }
                    .onFailure { showLibraryFailure(getString(R.string.bookshelf_choose_cover), it) }
            }
        }
    }

    private fun openCatalogBook(book: BookCatalogEntry) {
        syncGeneration++
        beginLibraryOperation(getString(R.string.bookshelf_opening, book.displayName))
        persistReadingPosition()
        blockExecutor.execute {
            val result = runCatching {
                val inspected = TxtImporter.inspectStored(
                    resolveStoredImport(book.storedName),
                    expectedEncoding = book.encoding,
                )
                if (
                    inspected.sha256 != book.documentSha256 ||
                    inspected.byteCount != book.byteCount ||
                    inspected.encoding != book.encoding
                ) {
                    throw TxtImportException("보존된 책의 검증값이 목록과 일치하지 않습니다.")
                }
                val metadata = ImportMetadata(
                    storedName = book.storedName,
                    displayName = book.displayName,
                    sha256 = book.documentSha256,
                    byteCount = book.byteCount,
                    encoding = book.encoding,
                )
                metadataStore().save(metadata)
                bookCatalogStore().reconcileCurrent(metadata, System.currentTimeMillis())
            }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                result.onSuccess {
                    Log.i(CATALOG_TAG, "opened book=${book.bookId}")
                    startActivity(Intent(this, MainActivity::class.java)
                        .putExtra(EXTRA_OPEN_READER, true)
                        .putExtra(STATE_BOOKSHELF_QUERY, bookshelfSearch.text.toString())
                        .putExtra(STATE_BOOKSHELF_SORT, bookshelfSort.selectedItemPosition))
                    finish()
                }.onFailure { error ->
                    finishLibraryOperation()
                    showLibraryFailure(getString(R.string.bookshelf_open_failed), error)
                }
            }
        }
    }

    private fun confirmCatalogRemoval(book: BookCatalogEntry) {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.bookshelf_remove_title, book.displayName))
            .setMessage(R.string.bookshelf_remove_message)
            .setPositiveButton(R.string.bookshelf_remove) { _, _ -> removeCatalogBook(book) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun removeCatalogBook(book: BookCatalogEntry) {
        beginLibraryOperation(getString(R.string.bookshelf_removing, book.displayName))
        blockExecutor.execute {
            val result = runCatching { bookCatalogStore().removeNonCurrent(book.bookId) }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                finishLibraryOperation()
                result.onSuccess {
                    statusView.text = getString(R.string.bookshelf_removed, book.displayName)
                    Log.i(CATALOG_TAG, "removed book=${book.bookId}; original preserved")
                    showBookshelf()
                }.onFailure { error ->
                    showLibraryFailure(getString(R.string.bookshelf_remove_failed), error)
                }
            }
        }
    }

    private fun beginLibraryOperation(message: String) {
        cancelActiveSearch()
        bookshelfButton.isEnabled = false
        styleButton.isEnabled = false
        tableOfContentsButton.isEnabled = false
        searchButton.isEnabled = false
        openTxtButton.isEnabled = false
        statusView.text = message
        bookshelfStatusView.text = message
        bookshelfStatusView.visibility = View.VISIBLE
    }

    private fun finishLibraryOperation() {
        if (activeImportCancellation != null) return
        bookshelfButton.isEnabled = true
        styleButton.isEnabled = true
        tableOfContentsButton.isEnabled = documentUtf16Length > 0
        searchButton.isEnabled = documentUtf16Length > 0
        openTxtButton.isEnabled = true
    }

    private fun showLibraryFailure(title: String, error: Throwable) {
        statusView.text = getString(
            R.string.bookshelf_operation_failed,
            error.message ?: getString(R.string.unknown_error),
        )
        Log.e(CATALOG_TAG, title, error)
        bookshelfStatusView.text = getString(R.string.bookshelf_operation_failed, error.message ?: getString(R.string.unknown_error))
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(error.message ?: getString(R.string.unknown_error))
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun showReaderStyle() {
        styleButton.isEnabled = false
        bookshelfButton.isEnabled = false
        tableOfContentsButton.isEnabled = false
        blockExecutor.execute {
            val result = runCatching { readerStyleStore().load() ?: ReaderStylePreferences() }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                styleButton.isEnabled = activeImportCancellation == null
                bookshelfButton.isEnabled = activeImportCancellation == null
                tableOfContentsButton.isEnabled = activeImportCancellation == null && documentUtf16Length > 0
                result.onSuccess(::showReaderStyleDialog)
                    .onFailure { error -> showStyleFailure(error) }
            }
        }
    }

    private fun showAutomaticTableOfContents() {
        tableOfContentsButton.isEnabled = false
        val documentId = currentDocumentSha256
        blockExecutor.execute {
            val result = runCatching {
                if (documentId == null) {
                    AutomaticChapterDetector.detect(TextBlocker.split(ReaderFixture.text, MAX_BLOCK_UTF16).asSequence())
                } else {
                    val directory = File(cacheDir, TEXT_INDEX_DIRECTORY)
                    StreamingTextIndex.Reader(
                        File(directory, "$documentId.index"),
                        File(directory, "$documentId.blocks"),
                    ).use { index ->
                        AutomaticChapterDetector.detect(
                            (0 until index.blockCount).asSequence().map(index::blockAt),
                        )
                    }
                }
            }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                tableOfContentsButton.isEnabled = documentUtf16Length > 0
                result.onSuccess(::showAutomaticTableOfContentsDialog)
                    .onFailure { error ->
                        Log.e(CHAPTER_TAG, "automatic table of contents failed", error)
                        AlertDialog.Builder(this)
                            .setTitle(R.string.table_of_contents_failed)
                            .setMessage(error.message ?: getString(R.string.unknown_error))
                            .setPositiveButton(android.R.string.ok, null)
                            .show()
                    }
            }
        }
    }

    private fun showTableOfContentsMenu() {
        val hasEpub = epubChapters.isNotEmpty()
        val actions = if (currentDocumentSha256 == null) {
            listOf(getString(R.string.table_of_contents_automatic))
        } else {
            buildList {
                if (hasEpub) add(getString(R.string.table_of_contents_epub))
                add(getString(R.string.table_of_contents_automatic))
                add(getString(R.string.table_of_contents_manual))
                add(getString(R.string.table_of_contents_add_here))
            }
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.table_of_contents)
            .setItems(actions.toTypedArray()) { _, which ->
                when (which - if (hasEpub) 1 else 0) {
                    -1 -> showEpubTableOfContents()
                    0 -> showAutomaticTableOfContents()
                    1 -> showManualTableOfContents()
                    2 -> addManualChapterHere()
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showEpubTableOfContents() {
        val chapters = epubChapters
        val labels = chapters.map { chapter ->
            getString(R.string.table_of_contents_item, chapter.title,
                ReadingProgress.fromOffset(chapter.utf16Offset, documentUtf16Length) / 10.0)
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(R.string.table_of_contents_epub)
            .setItems(labels) { _, which -> chapters.getOrNull(which)?.let(::navigateToEpubChapter) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun navigateToEpubChapter(chapter: EpubChapter) {
        val origin = captureReaderAnchor() ?: return
        navigateToUtf16(chapter.utf16Offset, origin, reader.paddingTop + 1)
        Log.i(CHAPTER_TAG, "EPUB navigate utf16=${chapter.utf16Offset}")
    }

    private fun navigateAdjacentEpubChapter(direction: Int) {
        if (navigationInFlight) return
        val origin = captureReaderAnchor() ?: return
        val chapter = EpubChapterNavigator.adjacent(epubChapters, origin.globalUtf16, direction)
        if (chapter == null) {
            Toast.makeText(this, if (direction > 0) R.string.no_next_chapter
                else R.string.no_previous_chapter, Toast.LENGTH_SHORT).show()
            return
        }
        navigateToUtf16(chapter.utf16Offset, origin, reader.paddingTop + 1)
    }

    private fun showSearchInput() {
        if (documentUtf16Length <= 0) return
        val input = EditText(this).apply {
            setSingleLine(true)
            hint = getString(R.string.search_hint)
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.search_title)
            .setView(input)
            .setPositiveButton(R.string.search_start) { _, _ ->
                val query = input.text.toString().trim()
                if (query.isBlank() || query.length > StreamingTextSearch.MAX_QUERY_UTF16) {
                    Toast.makeText(this, R.string.search_invalid_query, Toast.LENGTH_SHORT).show()
                } else {
                    startStreamingSearch(query)
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun startStreamingSearch(query: String) {
        cancelActiveSearch()
        val cancellation = TextSearchCancellation()
        val generation = ++searchGeneration
        val documentId = currentDocumentSha256
        val results = ArrayList<TextSearchResult>()
        val labels = ArrayAdapter<String>(this, android.R.layout.simple_list_item_1)
        val status = TextView(this).apply {
            setPadding(24.dp, 12.dp, 24.dp, 12.dp)
            text = getString(R.string.search_progress, 0, 0)
        }
        val list = ListView(this).apply { adapter = labels }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(status, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            addView(list, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 360.dp))
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle(getString(R.string.search_results_title, query))
            .setView(content)
            .setNegativeButton(R.string.search_cancel, null)
            .create()
        activeSearchCancellation = cancellation
        activeSearchDialog = dialog
        searchButton.text = getString(R.string.search_cancel)
        searchButton.contentDescription = getString(R.string.search_cancel_description)
        list.setOnItemClickListener { _, _, position, _ ->
            val result = results.getOrNull(position) ?: return@setOnItemClickListener
            val origin = captureReaderAnchor() ?: return@setOnItemClickListener
            cancelActiveSearch()
            navigateToUtf16(result.utf16Offset, origin, reader.paddingTop + 1)
            Log.i(SEARCH_TAG, "navigate queryLength=${query.length} utf16=${result.utf16Offset}")
        }
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener { cancelActiveSearch() }
        }
        dialog.setOnCancelListener { cancelActiveSearch() }
        dialog.setOnDismissListener {
            if (activeSearchDialog === dialog) cancelActiveSearch()
        }
        dialog.show()

        blockExecutor.execute {
            val searchResult = runCatching {
                fun search(blocks: Sequence<TextBlock>) = StreamingTextSearch.search(
                    blocks = blocks,
                    query = query,
                    cancellation = cancellation,
                    onProgress = { progress ->
                        runOnUiThread {
                            if (
                                isDestroyed || generation != searchGeneration ||
                                activeSearchDialog !== dialog || currentDocumentSha256 != documentId
                            ) return@runOnUiThread
                            progress.matches.forEach { match ->
                                results += match
                                val percent = ReadingProgress.fromOffset(
                                    match.utf16Offset,
                                    documentUtf16Length,
                                ) / 10.0
                                labels.add(getString(R.string.search_result_item, percent, match.preview))
                            }
                            status.text = getString(R.string.search_progress, progress.scannedBlocks, results.size)
                        }
                    },
                )
                if (documentId == null) {
                    search(TextBlocker.split(ReaderFixture.text, MAX_BLOCK_UTF16).asSequence())
                } else {
                    val directory = File(cacheDir, TEXT_INDEX_DIRECTORY)
                    StreamingTextIndex.Reader(
                        File(directory, "$documentId.index"),
                        File(directory, "$documentId.blocks"),
                    ).use { index ->
                        search((0 until index.blockCount).asSequence().map(index::blockAt))
                    }
                }
            }
            runOnUiThread {
                if (
                    isDestroyed || generation != searchGeneration ||
                    activeSearchDialog !== dialog || currentDocumentSha256 != documentId
                ) return@runOnUiThread
                searchResult.onSuccess { summary ->
                    if (activeSearchCancellation === cancellation) activeSearchCancellation = null
                    searchButton.text = getString(R.string.search)
                    searchButton.contentDescription = getString(R.string.search_description)
                    status.text = when {
                        summary.cancelled -> getString(R.string.search_cancelled, results.size)
                        summary.truncated -> getString(R.string.search_truncated, results.size)
                        results.isEmpty() -> getString(R.string.search_empty)
                        else -> getString(R.string.search_complete, results.size)
                    }
                    dialog.getButton(AlertDialog.BUTTON_NEGATIVE).text = getString(android.R.string.ok)
                    Log.i(
                        SEARCH_TAG,
                        "complete queryLength=${query.length} results=${summary.resultCount} " +
                            "blocks=${summary.scannedBlocks} cancelled=${summary.cancelled} " +
                            "truncated=${summary.truncated}",
                    )
                }.onFailure { error ->
                    if (activeSearchCancellation === cancellation) activeSearchCancellation = null
                    searchButton.text = getString(R.string.search)
                    searchButton.contentDescription = getString(R.string.search_description)
                    status.text = getString(
                        R.string.search_failed,
                        error.message ?: getString(R.string.unknown_error),
                    )
                    Log.e(SEARCH_TAG, "search failed", error)
                }
            }
        }
    }

    private fun cancelActiveSearch() {
        val cancellation = activeSearchCancellation
        val dialog = activeSearchDialog
        if (cancellation == null && dialog == null) return
        searchGeneration++
        activeSearchCancellation = null
        activeSearchDialog = null
        cancellation?.cancel()
        if (dialog?.isShowing == true) dialog.dismiss()
        if (::searchButton.isInitialized) {
            searchButton.text = getString(R.string.search)
            searchButton.contentDescription = getString(R.string.search_description)
            searchButton.isEnabled = documentUtf16Length > 0 && activeImportCancellation == null
        }
        Log.i(SEARCH_TAG, "cancelled")
    }

    private fun addManualChapterHere() {
        val position = captureReadingPosition()
        if (position == null) {
            Toast.makeText(this, R.string.table_of_contents_position_unavailable, Toast.LENGTH_SHORT).show()
            return
        }
        val input = EditText(this).apply {
            setSingleLine(true)
            hint = getString(R.string.table_of_contents_title_hint)
        }
        blockExecutor.execute {
            val result = runCatching { manualChapterStore().load(position.documentSha256).size + 1 }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                result.onSuccess { number ->
                    input.setText(getString(R.string.table_of_contents_default_title, number))
                    input.selectAll()
                    AlertDialog.Builder(this)
                        .setTitle(R.string.table_of_contents_add_here)
                        .setView(input)
                        .setPositiveButton(R.string.table_of_contents_save) { _, _ ->
                            val title = input.text.toString().trim()
                            val chapter = ManualChapter(
                                id = UUID.randomUUID().toString(),
                                title = title,
                                utf16Offset = position.utf16Offset,
                                quoteBefore = position.quoteBefore,
                                quoteAfter = position.quoteAfter,
                            )
                            updateManualChapters(position.documentSha256) { chapters -> chapters + chapter }
                        }
                        .setNegativeButton(android.R.string.cancel, null)
                        .show()
                }.onFailure(::showManualChapterFailure)
            }
        }
    }

    private fun showManualTableOfContents() {
        val documentId = currentDocumentSha256 ?: return
        tableOfContentsButton.isEnabled = false
        blockExecutor.execute {
            val result = runCatching { manualChapterStore().load(documentId) }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                tableOfContentsButton.isEnabled = documentUtf16Length > 0
                result.onSuccess(::showManualTableOfContentsDialog)
                    .onFailure(::showManualChapterFailure)
            }
        }
    }

    private fun showManualTableOfContentsDialog(chapters: List<ManualChapter>) {
        if (chapters.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle(R.string.table_of_contents_manual)
                .setMessage(R.string.table_of_contents_manual_empty)
                .setPositiveButton(R.string.table_of_contents_add_here) { _, _ -> addManualChapterHere() }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
            return
        }
        val labels = chapters.map { chapter ->
            val progress = ReadingProgress.fromOffset(chapter.utf16Offset, documentUtf16Length) / 10.0
            getString(R.string.table_of_contents_item, chapter.title, progress)
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(R.string.table_of_contents_manual)
            .setItems(labels) { _, which ->
                chapters.getOrNull(which)?.let(::showManualChapterActions)
            }
            .setPositiveButton(R.string.table_of_contents_add_here) { _, _ -> addManualChapterHere() }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showManualChapterActions(chapter: ManualChapter) {
        AlertDialog.Builder(this)
            .setTitle(chapter.title)
            .setMessage(
                getString(
                    R.string.table_of_contents_manual_position,
                    ReadingProgress.fromOffset(chapter.utf16Offset, documentUtf16Length) / 10.0,
                ),
            )
            .setPositiveButton(R.string.table_of_contents_go) { _, _ ->
                val origin = captureReaderAnchor() ?: return@setPositiveButton
                navigateToUtf16(chapter.utf16Offset, origin, reader.paddingTop + 1)
                Log.i(CHAPTER_TAG, "manual navigate id=${chapter.id} utf16=${chapter.utf16Offset}")
            }
            .setNeutralButton(R.string.table_of_contents_edit) { _, _ -> editManualChapter(chapter) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun editManualChapter(chapter: ManualChapter) {
        val documentId = currentDocumentSha256 ?: return
        val input = EditText(this).apply {
            setSingleLine(true)
            setText(chapter.title)
            selectAll()
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.table_of_contents_edit)
            .setView(input)
            .setPositiveButton(R.string.table_of_contents_save) { _, _ ->
                val title = input.text.toString().trim()
                updateManualChapters(documentId) { chapters ->
                    chapters.map { saved -> if (saved.id == chapter.id) saved.copy(title = title) else saved }
                }
            }
            .setNeutralButton(R.string.table_of_contents_delete) { _, _ ->
                confirmDeleteManualChapter(documentId, chapter)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun confirmDeleteManualChapter(documentId: String, chapter: ManualChapter) {
        AlertDialog.Builder(this)
            .setTitle(R.string.table_of_contents_delete)
            .setMessage(getString(R.string.table_of_contents_delete_message, chapter.title))
            .setPositiveButton(R.string.table_of_contents_delete) { _, _ ->
                updateManualChapters(documentId) { chapters ->
                    chapters.filterNot { saved -> saved.id == chapter.id }
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun updateManualChapters(
        documentId: String,
        transform: (List<ManualChapter>) -> List<ManualChapter>,
    ) {
        tableOfContentsButton.isEnabled = false
        blockExecutor.execute {
            val result = runCatching {
                val store = manualChapterStore()
                val updated = transform(store.load(documentId))
                store.save(documentId, updated)
                updated
            }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                tableOfContentsButton.isEnabled = documentUtf16Length > 0
                result.onSuccess {
                    Toast.makeText(this, R.string.table_of_contents_saved, Toast.LENGTH_SHORT).show()
                }.onFailure(::showManualChapterFailure)
            }
        }
    }

    private fun showManualChapterFailure(error: Throwable) {
        Log.e(CHAPTER_TAG, "manual table of contents failed", error)
        AlertDialog.Builder(this)
            .setTitle(R.string.table_of_contents_manual_failed)
            .setMessage(error.message ?: getString(R.string.unknown_error))
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun showAutomaticTableOfContentsDialog(chapters: List<AutomaticChapter>) {
        if (chapters.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle(R.string.table_of_contents)
                .setMessage(R.string.table_of_contents_empty)
                .setPositiveButton(android.R.string.ok, null)
                .show()
            return
        }
        val labels = chapters.map { chapter ->
            val progress = ReadingProgress.fromOffset(chapter.utf16Offset, documentUtf16Length) / 10.0
            getString(R.string.table_of_contents_item, chapter.title, progress)
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(R.string.table_of_contents_automatic)
            .setItems(labels) { _, which ->
                val chapter = chapters.getOrNull(which) ?: return@setItems
                val origin = captureReaderAnchor() ?: return@setItems
                navigateToUtf16(chapter.utf16Offset, origin, reader.paddingTop + 1)
                Log.i(CHAPTER_TAG, "navigate title=${chapter.title} utf16=${chapter.utf16Offset}")
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showReaderStyleDialog(preferences: ReaderStylePreferences) {
        val bookId = currentDocumentSha256
        val padding = 24.dp
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, 8.dp, padding, 0)
        }
        val scopeGroup = RadioGroup(this).apply { orientation = RadioGroup.HORIZONTAL }
        val bookScope = RadioButton(this).apply {
            id = View.generateViewId()
            text = getString(R.string.reader_style_scope_book)
            isEnabled = bookId != null
        }
        val defaultScope = RadioButton(this).apply {
            id = View.generateViewId()
            text = getString(R.string.reader_style_scope_default)
        }
        scopeGroup.addView(bookScope, RadioGroup.LayoutParams(0, RadioGroup.LayoutParams.WRAP_CONTENT, 1f))
        scopeGroup.addView(defaultScope, RadioGroup.LayoutParams(0, RadioGroup.LayoutParams.WRAP_CONTENT, 1f))
        content.addView(scopeGroup)

        val fontLabel = TextView(this)
        val fontSize = SeekBar(this).apply { max = STYLE_FONT_MAX - STYLE_FONT_MIN }
        val spacingLabel = TextView(this)
        val lineSpacing = SeekBar(this).apply { max = STYLE_LINE_MAX - STYLE_LINE_MIN }
        content.addView(fontLabel)
        content.addView(fontSize)
        val chooseFont = Button(this).apply { text = "전체 책 폰트 파일 선택 (TTF·OTF)" }
        val resetFont = Button(this).apply {
            text = "기본 폰트로 돌아가기"
            isEnabled = currentReaderTypeface != null
        }
        content.addView(chooseFont)
        content.addView(resetFont)
        val volumeButton = Button(this).apply { text = getString(R.string.reader_volume_button_settings) }
        content.addView(volumeButton)
        val pageTurnButton = Button(this).apply { text = getString(R.string.reader_page_turn_settings) }
        content.addView(pageTurnButton)
        content.addView(spacingLabel)
        content.addView(lineSpacing)

        val themeLabel = TextView(this).apply { text = getString(R.string.reader_style_theme) }
        val themeGroup = RadioGroup(this).apply { orientation = RadioGroup.HORIZONTAL }
        val lightTheme = RadioButton(this).apply {
            id = View.generateViewId()
            text = getString(R.string.reader_style_light)
        }
        val darkTheme = RadioButton(this).apply {
            id = View.generateViewId()
            text = getString(R.string.reader_style_dark)
        }
        themeGroup.addView(lightTheme, RadioGroup.LayoutParams(0, RadioGroup.LayoutParams.WRAP_CONTENT, 1f))
        themeGroup.addView(darkTheme, RadioGroup.LayoutParams(0, RadioGroup.LayoutParams.WRAP_CONTENT, 1f))
        content.addView(themeLabel)
        content.addView(themeGroup)

        val textColors = listOf<Int?>(null) + ReaderStyleColors.TEXT
        val backgroundColors = listOf<Int?>(null) + ReaderStyleColors.BACKGROUND
        val textColorSpinner = Spinner(this)
        val backgroundColorSpinner = Spinner(this)
        val savedMeaningMarks = CheckBox(this).apply {
            text = getString(R.string.reader_style_saved_meaning_marks)
        }
        val colorNames = resources.getStringArray(R.array.reader_style_color_names).toList()
        val backgroundNames = resources.getStringArray(R.array.reader_style_background_names).toList()
        textColorSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, colorNames)
        backgroundColorSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, backgroundNames)
        content.addView(TextView(this).apply { text = getString(R.string.reader_style_text_color) })
        content.addView(textColorSpinner)
        content.addView(TextView(this).apply { text = getString(R.string.reader_style_background_color) })
        content.addView(backgroundColorSpinner)
        content.addView(savedMeaningMarks)
        val preview = TextView(this).apply {
            text = getString(R.string.reader_style_preview_sample)
            typeface = currentReaderTypeface ?: Typeface.DEFAULT
            setPadding(12.dp, 12.dp, 12.dp, 12.dp)
        }
        content.addView(preview)
        val contrastMessage = TextView(this).apply { text = getString(R.string.reader_style_contrast_warning) }
        content.addView(contrastMessage)
        var saveButton: Button? = null
        var clearButton: Button? = null

        fun selectedStyle(): ReaderStyle = ReaderStyle(
            fontSizeSp = STYLE_FONT_MIN + fontSize.progress,
            lineSpacingPercent = STYLE_LINE_MIN + lineSpacing.progress,
            theme = if (themeGroup.checkedRadioButtonId == darkTheme.id) ReaderTheme.DARK else ReaderTheme.LIGHT,
            textColorArgb = textColors[textColorSpinner.selectedItemPosition.coerceAtLeast(0)],
            backgroundColorArgb = backgroundColors[backgroundColorSpinner.selectedItemPosition.coerceAtLeast(0)],
            showSavedMeaningMarks = savedMeaningMarks.isChecked,
        )
        fun updatePreview() {
            val style = selectedStyle()
            preview.textSize = style.fontSizeSp.toFloat()
            preview.setLineSpacing(0f, style.lineSpacingPercent / 100f)
            preview.setTextColor(style.resolvedTextColor())
            preview.setBackgroundColor(style.resolvedBackgroundColor())
            contrastMessage.visibility = if (style.hasReadableContrast()) View.GONE else View.VISIBLE
            saveButton?.isEnabled = style.hasReadableContrast()
        }

        fun updateLabels() {
            fontLabel.text = getString(R.string.reader_style_font_size, STYLE_FONT_MIN + fontSize.progress)
            spacingLabel.text = getString(R.string.reader_style_line_spacing, STYLE_LINE_MIN + lineSpacing.progress)
            updatePreview()
        }
        fun putStyle(style: ReaderStyle) {
            fontSize.progress = style.fontSizeSp.coerceIn(STYLE_FONT_MIN, STYLE_FONT_MAX) - STYLE_FONT_MIN
            lineSpacing.progress = style.lineSpacingPercent.coerceIn(STYLE_LINE_MIN, STYLE_LINE_MAX) - STYLE_LINE_MIN
            themeGroup.check(if (style.theme == ReaderTheme.DARK) darkTheme.id else lightTheme.id)
            textColorSpinner.setSelection(textColors.indexOf(style.textColorArgb).coerceAtLeast(0))
            backgroundColorSpinner.setSelection(backgroundColors.indexOf(style.backgroundColorArgb).coerceAtLeast(0))
            savedMeaningMarks.isChecked = style.showSavedMeaningMarks
            updateLabels()
        }
        val colorListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) = updatePreview()
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
        textColorSpinner.onItemSelectedListener = colorListener
        backgroundColorSpinner.onItemSelectedListener = colorListener
        themeGroup.setOnCheckedChangeListener { _, _ -> updatePreview() }
        val sliderListener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) = updateLabels()
            override fun onStartTrackingTouch(seekBar: SeekBar) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar) = Unit
        }
        fontSize.setOnSeekBarChangeListener(sliderListener)
        lineSpacing.setOnSeekBarChangeListener(sliderListener)
        scopeGroup.setOnCheckedChangeListener { _, checkedId ->
            val style = if (checkedId == defaultScope.id) {
                preferences.defaultStyle
            } else {
                bookId?.let(preferences.bookStyles::get) ?: preferences.defaultStyle
            }
            putStyle(style)
            clearButton?.isEnabled = checkedId == defaultScope.id ||
                (bookId != null && preferences.bookStyles.containsKey(bookId))
        }
        if (bookId != null) scopeGroup.check(bookScope.id) else scopeGroup.check(defaultScope.id)

        lateinit var dialog: AlertDialog
        chooseFont.setOnClickListener {
            dialog.dismiss()
            @Suppress("DEPRECATION")
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
            }, REQUEST_OPEN_FONT)
        }
        resetFont.setOnClickListener {
            dialog.dismiss()
            blockExecutor.execute {
                val result = runCatching { readerFontStore().clear() }
                runOnUiThread { if (!isDestroyed) result.onSuccess { applyReaderTypeface(null) }
                    .onFailure(::showStyleFailure) }
            }
        }
        volumeButton.setOnClickListener {
            dialog.dismiss()
            showVolumeKeySettings()
        }
        pageTurnButton.setOnClickListener {
            dialog.dismiss()
            showPageTurnSettings()
        }
        dialog = AlertDialog.Builder(this)
            .setTitle(R.string.reader_style)
            .setView(ScrollView(this).apply { addView(content) })
            .setPositiveButton(R.string.reader_style_save, null)
            .setNeutralButton(R.string.reader_style_use_default, null)
            .setNegativeButton(android.R.string.cancel, null)
            .create()
        dialog.setOnShowListener {
            saveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            clearButton = dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
            clearButton?.isEnabled = scopeGroup.checkedRadioButtonId == defaultScope.id ||
                (bookId != null && preferences.bookStyles.containsKey(bookId))
            updatePreview()
            saveButton?.setOnClickListener {
                val style = selectedStyle()
                val saveForBook = scopeGroup.checkedRadioButtonId == bookScope.id && bookId != null
                saveReaderStyle(dialog) { latest ->
                    if (saveForBook) {
                        latest.copy(bookStyles = latest.bookStyles + (requireNotNull(bookId) to style))
                    } else {
                        latest.copy(defaultStyle = style)
                    }
                }
            }
            clearButton?.setOnClickListener {
                val defaultSelected = scopeGroup.checkedRadioButtonId == defaultScope.id
                saveReaderStyle(dialog) { latest ->
                    if (defaultSelected) latest.copy(defaultStyle = ReaderStyle.DEFAULT)
                    else latest.copy(bookStyles = latest.bookStyles - requireNotNull(bookId))
                }
            }
        }
        dialog.show()
    }

    private fun showVolumeKeySettings() {
        var selected = if (volumeKeysTurnPages) 1 else 0
        AlertDialog.Builder(this)
            .setTitle(R.string.reader_volume_button_settings)
            .setSingleChoiceItems(
                arrayOf(getString(R.string.reader_volume_normal), getString(R.string.reader_volume_pages)),
                selected,
            ) { _, which -> selected = which }
            .setPositiveButton(R.string.reader_style_save) { _, _ ->
                val enabled = selected == 1
                blockExecutor.execute {
                    val result = runCatching {
                        val latest = readerStyleStore().load() ?: ReaderStylePreferences()
                        readerStyleStore().save(latest.copy(volumeKeysTurnPages = enabled))
                        enabled
                    }
                    runOnUiThread {
                        if (isDestroyed) return@runOnUiThread
                        result.onSuccess { saved ->
                            volumeKeysTurnPages = saved
                            Toast.makeText(this, R.string.reader_volume_saved, Toast.LENGTH_SHORT).show()
                        }.onFailure(::showStyleFailure)
                    }
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showPageTurnSettings() {
        var selected = if (animatePageTurns) 1 else 0
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24.dp, 12.dp, 24.dp, 12.dp)
        }
        val choices = RadioGroup(this).apply { orientation = RadioGroup.VERTICAL }
        listOf(R.string.reader_page_turn_instant, R.string.reader_page_turn_animated).forEachIndexed { index, label ->
            choices.addView(RadioButton(this).apply {
                id = View.generateViewId()
                text = getString(label)
                isChecked = selected == index
            })
        }
        choices.setOnCheckedChangeListener { group, checked ->
            selected = group.indexOfChild(group.findViewById(checked))
        }
        container.addView(choices)
        val zoneLabel = TextView(this)
        val topSlider = SeekBar(this).apply { max = 90; progress = topTapPercent }
        val bottomSlider = SeekBar(this).apply { max = 90; progress = bottomTapPercent }
        val readerZoneOverlay = object : android.graphics.drawable.Drawable() {
            private val fill = android.graphics.Paint()
            override fun draw(canvas: android.graphics.Canvas) {
                val topEnd = bounds.height() * topSlider.progress / 100f
                val bottomStart = bounds.height() * (100 - bottomSlider.progress) / 100f
                fill.color = Color.argb(90, 42, 101, 178)
                canvas.drawRect(0f, 0f, bounds.width().toFloat(), topEnd, fill)
                fill.color = Color.argb(65, 130, 130, 130)
                canvas.drawRect(0f, topEnd, bounds.width().toFloat(), bottomStart, fill)
                fill.color = Color.argb(90, 29, 135, 96)
                canvas.drawRect(0f, bottomStart, bounds.width().toFloat(), bounds.height().toFloat(), fill)
            }
            override fun setAlpha(alpha: Int) = Unit
            override fun setColorFilter(filter: android.graphics.ColorFilter?) = Unit
            @Suppress("DEPRECATION")
            override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
        }
        val zonePreview = object : View(this) {
            private val fill = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            override fun onDraw(canvas: android.graphics.Canvas) {
                super.onDraw(canvas)
                val topEnd = height * topSlider.progress / 100f
                val bottomStart = height * (100 - bottomSlider.progress) / 100f
                fill.color = Color.argb(170, 42, 101, 178)
                canvas.drawRect(0f, 0f, width.toFloat(), topEnd, fill)
                fill.color = Color.argb(120, 100, 100, 100)
                canvas.drawRect(0f, topEnd, width.toFloat(), bottomStart, fill)
                fill.color = Color.argb(170, 29, 135, 96)
                canvas.drawRect(0f, bottomStart, width.toFloat(), height.toFloat(), fill)
                fill.color = Color.WHITE
                fill.textSize = 16.dp.toFloat()
                fill.textAlign = android.graphics.Paint.Align.CENTER
                canvas.drawText("이전 ${topSlider.progress}%", width / 2f, topEnd / 2f + 6.dp, fill)
                canvas.drawText("메뉴 ${100 - topSlider.progress - bottomSlider.progress}%", width / 2f,
                    (topEnd + bottomStart) / 2f + 6.dp, fill)
                canvas.drawText("다음 ${bottomSlider.progress}%", width / 2f,
                    (bottomStart + height) / 2f + 6.dp, fill)
            }
        }.apply { minimumHeight = 220.dp }
        container.addView(zoneLabel)
        container.addView(zonePreview, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 220.dp))
        container.addView(topSlider)
        container.addView(bottomSlider)
        fun updateZoneLabel() {
            zoneLabel.text = getString(R.string.reader_tap_zone_sizes,
                topSlider.progress, 100 - topSlider.progress - bottomSlider.progress, bottomSlider.progress)
            zonePreview.invalidate()
            readerZoneOverlay.invalidateSelf()
        }
        val zoneListener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, value: Int, fromUser: Boolean) {
                if (topSlider.progress + bottomSlider.progress > 90) {
                    if (bar === topSlider) bottomSlider.progress = 90 - value
                    else topSlider.progress = 90 - value
                }
                updateZoneLabel()
            }
            override fun onStartTrackingTouch(bar: SeekBar) = Unit
            override fun onStopTrackingTouch(bar: SeekBar) = Unit
        }
        topSlider.setOnSeekBarChangeListener(zoneListener)
        bottomSlider.setOnSeekBarChangeListener(zoneListener)
        updateZoneLabel()
        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.reader_page_turn_settings)
            .setView(ScrollView(this).apply { addView(container) })
            .setPositiveButton(R.string.reader_style_save) { _, _ ->
                val enabled = selected == 1
                val top = topSlider.progress
                val bottom = bottomSlider.progress
                blockExecutor.execute {
                    val result = runCatching {
                        val latest = readerStyleStore().load() ?: ReaderStylePreferences()
                        readerStyleStore().save(latest.copy(animatePageTurns = enabled,
                            topTapPercent = top, bottomTapPercent = bottom))
                    }
                    runOnUiThread {
                        if (isDestroyed) return@runOnUiThread
                        result.onSuccess {
                            animatePageTurns = enabled
                            topTapPercent = top
                            bottomTapPercent = bottom
                            Toast.makeText(this, R.string.reader_page_turn_saved, Toast.LENGTH_SHORT).show()
                        }.onFailure(::showStyleFailure)
                    }
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .create()
        if (::reader.isInitialized) {
            readerZoneOverlay.setBounds(0, 0, reader.width, reader.height)
            reader.overlay.add(readerZoneOverlay)
            dialog.setOnDismissListener { reader.overlay.remove(readerZoneOverlay) }
        }
        dialog.show()
    }

    private fun saveReaderStyle(
        dialog: AlertDialog,
        update: (ReaderStylePreferences) -> ReaderStylePreferences,
    ) {
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = false
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).isEnabled = false
        blockExecutor.execute {
            val result = runCatching {
                val latest = readerStyleStore().load() ?: ReaderStylePreferences()
                val updated = update(latest)
                readerStyleStore().save(updated)
                updated.resolved(currentDocumentSha256)
            }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                result.onSuccess { style ->
                    dialog.dismiss()
                    applyReaderStyle(style)
                    statusView.text = getString(R.string.reader_style_saved)
                }.onFailure { error ->
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = true
                    dialog.getButton(AlertDialog.BUTTON_NEUTRAL).isEnabled = currentDocumentSha256 != null
                    showStyleFailure(error)
                }
            }
        }
    }

    private fun applyReaderStyle(style: ReaderStyle) {
        val anchor = captureReaderAnchor()
        currentReaderStyle = style
        applyReaderTheme(style)
        textBlockAdapter?.setReaderStyle(style)
        restoreReaderAnchor(anchor)
        if (pinyinMode != PinyinDisplayMode.ORIGINAL) reader.post { requestVisiblePinyin() }
        Log.i(
            STYLE_TAG,
            "applied book=${currentDocumentSha256 ?: "fixture"} font=${style.fontSizeSp} " +
                "line=${style.lineSpacingPercent} theme=${style.theme}",
        )
    }

    private fun readerFontStore(): ReaderFontStore = ReaderFontStore(File(filesDir, "reader-font"))

    private fun importReaderFont(uri: Uri) {
        blockExecutor.execute {
            val result = runCatching {
                val input = contentResolver.openInputStream(uri)
                    ?: error("선택한 폰트 파일을 읽을 수 없습니다.")
                readerFontStore().import(input)
            }
            runOnUiThread { if (!isDestroyed) result.onSuccess(::applyReaderTypeface)
                .onFailure(::showStyleFailure) }
        }
    }

    private fun applyReaderTypeface(typeface: Typeface?) {
        val anchor = captureReaderAnchor()
        currentReaderTypeface = typeface
        textBlockAdapter?.setCustomTypeface(typeface)
        restoreReaderAnchor(anchor)
        if (pinyinMode != PinyinDisplayMode.ORIGINAL) reader.post { requestVisiblePinyin() }
    }

    private fun applyReaderTheme(style: ReaderStyle) {
        val dark = hasDarkReaderBackground(style)
        val background = style.resolvedBackgroundColor()
        val text = if (dark) Color.rgb(232, 230, 224) else Color.rgb(35, 34, 31)
        val accent = if (dark) Color.rgb(153, 205, 188) else Color.rgb(47, 93, 80)
        val button = if (dark) Color.rgb(52, 56, 53) else Color.rgb(230, 226, 217)
        rootLayout.setBackgroundColor(if (bookshelfHome.visibility == View.VISIBLE) Color.rgb(250, 248, 243) else background)
        reader.setBackgroundColor(background)
        readerChrome.setBackgroundColor(Color.argb(238, Color.red(background), Color.green(background), Color.blue(background)))
        selectionControls.setBackgroundColor(background)
        statusView.setTextColor(accent)
        readingProgressView.setTextColor(accent)
        chapterProgressView.setTextColor(accent)
        chapterProgressView.setBackgroundColor(background)
        readerFooter.setTextColor(accent)
        readerFooter.setBackgroundColor(background)
        applyControlTheme(readerChrome, text, Color.argb(238, Color.red(button), Color.green(button), Color.blue(button)))
        applyControlTheme(selectionControls, text, button)
        applySystemBarAppearance(dark && bookshelfHome.visibility != View.VISIBLE)
    }

    private fun hasDarkReaderBackground(style: ReaderStyle): Boolean =
        ReaderStyleColors.contrast(style.resolvedBackgroundColor(), Color.WHITE) >
            ReaderStyleColors.contrast(style.resolvedBackgroundColor(), Color.BLACK)

    private fun applySystemBarAppearance(dark: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val mask = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            window.insetsController?.setSystemBarsAppearance(if (dark) 0 else mask, mask)
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = if (dark) {
                0
            } else {
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            }
        }
    }

    private fun applyControlTheme(group: ViewGroup, textColor: Int, buttonColor: Int) {
        for (index in 0 until group.childCount) {
            when (val child = group.getChildAt(index)) {
                is Button -> {
                    child.setTextColor(textColor)
                    child.backgroundTintList = ColorStateList.valueOf(buttonColor)
                }
                is ViewGroup -> applyControlTheme(child, textColor, buttonColor)
            }
        }
    }

    private fun showStyleFailure(error: Throwable) {
        Log.e(STYLE_TAG, "reader style operation failed", error)
        AlertDialog.Builder(this)
            .setTitle(R.string.reader_style_failed)
            .setMessage(error.message ?: getString(R.string.unknown_error))
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    @Deprecated("Uses the platform file picker without adding an Activity Result dependency.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_OPEN_COVER) {
            val bookId = pendingCoverBookId
            pendingCoverBookId = null
            if (resultCode == RESULT_OK && bookId != null) data?.data?.let { importBookCover(it, bookId) }
            return
        }
        if (requestCode == REQUEST_OPEN_FONT) {
            if (resultCode == RESULT_OK) data?.data?.let(::importReaderFont)
            return
        }
        if (requestCode == REQUEST_OPEN_FOLDER) {
            if (resultCode == RESULT_OK) data?.data?.let(::scanFolder)
            return
        }
        if (requestCode == REQUEST_CREATE_BACKUP) {
            val includeOriginals = pendingBackupIncludesOriginals
            pendingBackupIncludesOriginals = null
            if (resultCode == RESULT_OK && includeOriginals != null) {
                data?.data?.let { uri -> createBackup(uri, includeOriginals) }
            }
            return
        }
        if (requestCode == REQUEST_OPEN_BACKUP) {
            if (resultCode == RESULT_OK) {
                data?.data?.let { uri -> inspectRestore(uri, displayName(uri)) }
            }
            return
        }
        if (requestCode == REQUEST_OPEN_EPUB) {
            if (resultCode == RESULT_OK) data?.data?.let(::importEpub)
            return
        }
        if (requestCode != REQUEST_OPEN_TXT || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        val displayName = displayName(uri)
        val cancellation = ImportCancellation()
        beginImportOperation(cancellation, displayName)
        val stageStarted = SystemClock.elapsedRealtime()
        blockExecutor.execute {
            val result = runCatching {
                val input = contentResolver.openInputStream(uri)
                    ?: throw IllegalStateException("선택한 파일을 읽을 수 없습니다.")
                TxtImporter.stage(
                    input = input,
                    destinationDirectory = importDirectory(),
                    totalBytes = contentSize(uri),
                    cancellation = cancellation,
                    onProgress = { progress -> reportImportProgress(cancellation, displayName, progress) },
                )
            }
            val stageMillis = SystemClock.elapsedRealtime() - stageStarted
            runOnUiThread {
                if (isDestroyed) {
                    result.getOrNull()?.close()
                    return@runOnUiThread
                }
                finishImportOperation(cancellation)
                result.onSuccess { staged ->
                    val automatic = staged.candidates.singleOrNull()?.takeIf { it.automatic }
                    if (automatic != null) {
                        commitStagedImport(staged, displayName, automatic.encoding, stageMillis)
                    } else {
                        showEncodingPreview(staged, displayName, stageMillis)
                    }
                }.onFailure(::showImportFailure)
            }
        }
    }

    private fun importEpub(uri: Uri) {
        val pickedName = displayName(uri)
        val cancellation = ImportCancellation()
        beginImportOperation(cancellation, pickedName)
        blockExecutor.execute {
            val result = runCatching {
                cancellation.throwIfCancelled()
                val input = contentResolver.openInputStream(uri)
                    ?: throw TxtImportException("선택한 EPUB을 읽을 수 없습니다.")
                val imported = EpubImporter.import(input, importDirectory(), epubSourceDirectory())
                cancellation.throwIfCancelled()
                val displayName = imported.title?.takeIf(String::isNotBlank) ?: pickedName.removeSuffix(".epub")
                val metadata = ImportMetadata(
                    imported.text.storedFile.name, displayName, imported.text.sha256,
                    imported.text.byteCount, imported.text.encoding,
                )
                epubPublicationStore().save(EpubPublication(
                    imported.text.sha256, imported.sourceSha256, imported.sourceFile.name, imported.chapters,
                ))
                metadataStore().save(metadata)
                bookCatalogStore().reconcileCurrent(metadata, System.currentTimeMillis())
                imported
            }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                finishImportOperation(cancellation)
                result.onSuccess {
                    startActivity(Intent(this, MainActivity::class.java).putExtra(EXTRA_OPEN_READER, true))
                    finish()
                }.onFailure(::showImportFailure)
            }
        }
    }

    private fun scanFolder(treeUri: Uri) {
        val cancellation = ImportCancellation()
        folderCancellation = cancellation
        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.bookshelf_folder_scan_title)
            .setMessage(R.string.bookshelf_folder_scanning)
            .setNegativeButton(android.R.string.cancel) { _, _ -> cancellation.cancel() }
            .setOnCancelListener { cancellation.cancel() }
            .create()
        folderOperationDialog = dialog
        dialog.show()
        blockExecutor.execute {
            val result = runCatching {
                val existing = bookCatalogStore().load()?.books?.map(BookCatalogEntry::bookId).orEmpty().toSet()
                FolderTxtScanner(contentResolver).scan(treeUri, existing, cancellation) { count ->
                    runOnUiThread {
                        if (!isDestroyed && folderCancellation === cancellation) {
                            dialog.setMessage(getString(R.string.bookshelf_folder_scanned, count))
                        }
                    }
                }
            }
            runOnUiThread {
                if (isDestroyed || folderCancellation !== cancellation) return@runOnUiThread
                dialog.dismiss()
                folderOperationDialog = null
                folderCancellation = null
                result.onSuccess(::showFolderPreview).onFailure { error ->
                    if (error !is TxtImportCancelledException) showLibraryFailure(
                        getString(R.string.bookshelf_folder_scan_title), error,
                    )
                }
            }
        }
    }

    private fun showFolderPreview(scan: FolderTxtScan) {
        val examples = scan.newFiles.take(8).joinToString("\n") { "• ${it.displayName}" }
        val failureExamples = scan.failures.take(4).joinToString("\n") { "• $it" }
        val message = getString(
            R.string.bookshelf_folder_preview,
            scan.newFiles.size,
            scan.duplicateCount,
            scan.failures.size,
            scan.newFiles.count { it.encodings.none { candidate -> candidate.automatic } },
        ) + listOf(examples, failureExamples).filter(String::isNotEmpty).joinToString("\n\n", prefix = "\n\n")
        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.bookshelf_folder_scan_title)
            .setMessage(message)
            .setPositiveButton(R.string.bookshelf_folder_import) { _, _ -> startFolderBatch(scan) }
            .setNegativeButton(android.R.string.cancel, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = scan.newFiles.isNotEmpty()
        }
        dialog.show()
    }

    private data class FolderBatch(
        val files: List<FolderTxtCandidate>,
        val cancellation: ImportCancellation,
        val duplicateCount: Int,
        val failures: MutableList<String>,
        var index: Int = 0,
        var added: Int = 0,
    )

    private fun startFolderBatch(scan: FolderTxtScan) {
        val cancellation = ImportCancellation()
        folderCancellation = cancellation
        val batch = FolderBatch(scan.newFiles, cancellation, scan.duplicateCount, scan.failures.toMutableList())
        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.bookshelf_folder_import)
            .setMessage(getString(R.string.bookshelf_folder_progress, 0, batch.files.size, ""))
            .setNegativeButton(android.R.string.cancel) { _, _ -> cancellation.cancel() }
            .setOnCancelListener { cancellation.cancel() }
            .create()
        folderOperationDialog = dialog
        dialog.show()
        continueFolderBatch(batch)
    }

    private fun continueFolderBatch(batch: FolderBatch) {
        if (isDestroyed || batch.cancellation !== folderCancellation) return
        if (batch.index >= batch.files.size || batch.cancellation.isCancelled()) {
            finishFolderBatch(batch)
            return
        }
        val file = batch.files[batch.index]
        val automatic = file.encodings.singleOrNull()?.takeIf { it.automatic }
        if (automatic != null) {
            importFolderFile(batch, file, automatic.encoding)
            return
        }
        var selected = -1
        lateinit var dialog: AlertDialog
        dialog = AlertDialog.Builder(this)
            .setTitle(getString(R.string.encoding_preview_title, file.displayName))
            .setSingleChoiceItems(file.encodings.map { "${it.encoding} · ${it.preview}" }.toTypedArray(), -1) { _, which ->
                selected = which
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = true
            }
            .setPositiveButton(R.string.encoding_open) { _, _ ->
                importFolderFile(batch, file, file.encodings[selected].encoding)
            }
            .setNeutralButton(R.string.bookshelf_folder_skip) { _, _ ->
                batch.failures += "${file.displayName}: 인코딩을 선택하지 않아 건너뜀"
                batch.index++
                continueFolderBatch(batch)
            }
            .setNegativeButton(android.R.string.cancel) { _, _ ->
                batch.cancellation.cancel()
                finishFolderBatch(batch)
            }
            .setOnCancelListener {
                batch.cancellation.cancel()
                finishFolderBatch(batch)
            }
            .create()
        dialog.setOnShowListener { dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = false }
        dialog.show()
    }

    private fun importFolderFile(batch: FolderBatch, file: FolderTxtCandidate, encoding: String) {
        folderOperationDialog?.setMessage(getString(
            R.string.bookshelf_folder_progress, batch.index + 1, batch.files.size, file.displayName,
        ))
        blockExecutor.execute {
            val result = runCatching {
                val input = contentResolver.openInputStream(file.uri)
                    ?: throw TxtImportException("파일을 다시 열 수 없습니다.")
                TxtImporter.stage(
                    input, importDirectory(), totalBytes = file.byteCount, cancellation = batch.cancellation,
                ).use { staged ->
                    if (staged.sha256 != file.sha256) throw TxtImportException("미리보기 뒤 원본 내용이 바뀌었습니다.")
                    val imported = TxtImporter.commit(staged, encoding, batch.cancellation)
                    bookCatalogStore().addImported(imported, file.displayName, System.currentTimeMillis())
                }
            }
            runOnUiThread {
                if (isDestroyed || folderCancellation !== batch.cancellation) return@runOnUiThread
                result.onSuccess { batch.added++ }.onFailure { error ->
                    if (error is TxtImportCancelledException) batch.cancellation.cancel()
                    else batch.failures += "${file.displayName}: ${error.message ?: "가져오기 실패"}"
                }
                batch.index++
                continueFolderBatch(batch)
            }
        }
    }

    private fun finishFolderBatch(batch: FolderBatch) {
        folderOperationDialog?.dismiss()
        folderOperationDialog = null
        folderCancellation = null
        showBookshelf()
        val summary = (if (batch.cancellation.isCancelled()) {
            getString(R.string.bookshelf_folder_cancelled) + "\n\n"
        } else "") + getString(
            R.string.bookshelf_folder_done,
            batch.added, batch.duplicateCount, batch.failures.size,
        ) + batch.failures.take(5).joinToString("\n", prefix = if (batch.failures.isEmpty()) "" else "\n\n")
        AlertDialog.Builder(this).setTitle(R.string.bookshelf_folder_import)
            .setMessage(summary).setPositiveButton(android.R.string.ok, null).show()
    }

    private fun showEncodingPreview(
        staged: StagedTextImport,
        displayName: String,
        stageMillis: Long,
    ) {
        pendingImport?.close()
        pendingImport = staged
        val labels = staged.candidates.map { candidate ->
            "${candidate.encoding} · ${candidate.preview}"
        }.toTypedArray()
        var selected = -1
        lateinit var dialog: AlertDialog
        dialog = AlertDialog.Builder(this)
            .setTitle(getString(R.string.encoding_preview_title, displayName))
            .setSingleChoiceItems(labels, -1) { _, which ->
                selected = which
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = true
            }
            .setPositiveButton(R.string.encoding_open) { _, _ ->
                val candidate = staged.candidates.getOrNull(selected) ?: return@setPositiveButton
                pendingImport = null
                commitStagedImport(staged, displayName, candidate.encoding, stageMillis)
            }
            .setNegativeButton(R.string.encoding_cancel) { _, _ ->
                cancelStagedImport(staged)
            }
            .setOnCancelListener { cancelStagedImport(staged) }
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = false
        }
        dialog.show()
    }

    private fun commitStagedImport(
        staged: StagedTextImport,
        displayName: String,
        encoding: String,
        stageMillis: Long,
    ) {
        val cancellation = ImportCancellation()
        beginImportOperation(cancellation, displayName)
        val commitStarted = SystemClock.elapsedRealtime()
        blockExecutor.execute {
            val result = runCatching {
                TxtImporter.commit(
                    staged = staged,
                    encoding = encoding,
                    cancellation = cancellation,
                    onProgress = { progress -> reportImportProgress(cancellation, displayName, progress) },
                ).also { imported ->
                    val metadata = ImportMetadata(
                        storedName = imported.storedFile.name,
                        displayName = displayName,
                        sha256 = imported.sha256,
                        byteCount = imported.byteCount,
                        encoding = imported.encoding,
                    )
                    metadataStore().save(metadata)
                    runCatching {
                        bookCatalogStore().reconcileCurrent(metadata, System.currentTimeMillis())
                    }.onFailure { error ->
                        Log.e(CATALOG_TAG, "catalog reconciliation deferred", error)
                    }
                }
            }
            val importMillis = stageMillis + (SystemClock.elapsedRealtime() - commitStarted)
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                finishImportOperation(cancellation)
                result.onSuccess { imported ->
                    Log.i(
                        IMPORT_TAG,
                        "stored=${imported.storedFile.name} bytes=${imported.byteCount} " +
                            "encoding=${imported.encoding} sha256=${imported.sha256} " +
                            "importMs=$importMillis",
                    )
                    startActivity(Intent(this, MainActivity::class.java).putExtra(EXTRA_OPEN_READER, true))
                    finish()
                }.onFailure(::showImportFailure)
            }
        }
    }

    private fun cancelStagedImport(staged: StagedTextImport) {
        if (pendingImport === staged) pendingImport = null
        staged.close()
        statusView.text = getString(R.string.reader_import_cancelled)
        Log.i(IMPORT_TAG, "encoding preview cancelled")
    }

    private fun showImportFailure(error: Throwable) {
        if (error is TxtImportCancelledException) {
            statusView.text = getString(R.string.reader_import_cancelled)
            Log.i(IMPORT_TAG, "TXT import cancelled")
        } else {
            statusView.text = getString(
                R.string.reader_import_failed,
                error.message ?: getString(R.string.unknown_error),
            )
            Log.e(IMPORT_TAG, "TXT import failed", error)
        }
    }

    private fun beginImportOperation(cancellation: ImportCancellation, displayName: String) {
        cancelActiveSearch()
        activeImportCancellation = cancellation
        bookshelfButton.isEnabled = false
        styleButton.isEnabled = false
        tableOfContentsButton.isEnabled = false
        searchButton.isEnabled = false
        openTxtButton.isEnabled = false
        cancelImportButton.isEnabled = true
        cancelImportButton.visibility = View.VISIBLE
        statusView.text = getString(R.string.reader_importing, displayName)
    }

    private fun finishImportOperation(cancellation: ImportCancellation) {
        if (activeImportCancellation !== cancellation) return
        activeImportCancellation = null
        bookshelfButton.isEnabled = true
        styleButton.isEnabled = true
        tableOfContentsButton.isEnabled = documentUtf16Length > 0
        searchButton.isEnabled = documentUtf16Length > 0
        openTxtButton.isEnabled = true
        cancelImportButton.visibility = View.GONE
    }

    private fun reportImportProgress(
        cancellation: ImportCancellation,
        displayName: String,
        progress: ImportProgress,
    ) {
        statusView.post {
            if (isDestroyed || activeImportCancellation !== cancellation) return@post
            val phase = when (progress.phase) {
                ImportProgressPhase.COPYING -> getString(R.string.import_phase_copying)
                ImportProgressPhase.VALIDATING -> getString(R.string.import_phase_validating)
            }
            val amount = progress.totalBytes
                ?.takeIf { it > 0L }
                ?.let { total ->
                    getString(
                        R.string.import_progress_percent,
                        (progress.processedBytes * 100L / total).coerceIn(0L, 100L),
                    )
                }
                ?: getString(R.string.import_progress_bytes, progress.processedBytes)
            statusView.text = getString(R.string.reader_import_progress, displayName, phase, amount)
        }
    }

    private fun displayName(uri: Uri): String {
        val queried = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        return (queried ?: uri.lastPathSegment ?: getString(R.string.imported_txt)).safeDisplayName()
    }

    private fun contentSize(uri: Uri): Long? = contentResolver
        .query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
        ?.use { cursor ->
            if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0).takeIf { it >= 0L } else null
        }

    private fun String.safeDisplayName(): String =
        replace('\r', ' ').replace('\n', ' ').trim().take(80).ifEmpty { getString(R.string.imported_txt) }

    private fun importDirectory(): File = File(filesDir, "imports")

    private fun epubSourceDirectory(): File = File(filesDir, "epub-sources")

    private fun bookCoverDirectory(): File = File(filesDir, "book-covers")

    private fun metadataStore(): ImportMetadataStore = ImportMetadataStore(importDirectory())

    private fun bookCatalogStore(): BookCatalogStore = BookCatalogStore(File(filesDir, "library"))

    private fun readerStyleStore(): ReaderStyleStore = ReaderStyleStore(File(filesDir, "reader-styles"))

    private fun manualChapterStore(): ManualChapterStore = ManualChapterStore(File(filesDir, "manual-chapters"))

    private fun epubPublicationStore(): EpubPublicationStore = EpubPublicationStore(File(filesDir, "epub-publications"))

    private fun userMeaningStore(): UserMeaningStore = UserMeaningStore(File(filesDir, "user-meanings"))

    private fun userAnnotationStore(): UserAnnotationStore = UserAnnotationStore(File(filesDir, "user-annotations"))
    private fun savedChapterTranslationStore(): SavedChapterTranslationStore =
        SavedChapterTranslationStore(File(filesDir, "chapter-translations"))

    private fun readingPositionStore(): ReadingPositionStore =
        ReadingPositionStore(File(filesDir, "reading-positions"))

    private fun resolveStoredImport(storedName: String): File {
        if (!STORED_NAME.matches(storedName)) {
            throw IllegalArgumentException("잘못된 보존 파일 이름입니다.")
        }
        val directory = importDirectory().canonicalFile
        val stored = File(directory, storedName).canonicalFile
        if (stored.parentFile != directory || !stored.isFile) {
            throw IllegalArgumentException("보존된 TXT를 찾을 수 없습니다.")
        }
        return stored
    }

    private fun changePinyinMode(mode: PinyinDisplayMode) {
        if (pinyinMode == mode) return
        reader.stopScroll()
        val anchor = captureReaderAnchor()
        pinyinMode = mode
        textBlockAdapter?.setPinyinMode(mode)
        if (mode == PinyinDisplayMode.ORIGINAL) {
            pinyinCoordinator?.clear()
        } else {
            requestVisiblePinyin()
        }
        restoreReaderAnchor(anchor)
        Log.i(
            PINYIN_UI_TAG,
            "mode=$mode position=${anchor?.position} utf16=${anchor?.globalUtf16}",
        )
    }

    private fun showPinyinMenu() {
        val labels = arrayOf(
            getString(R.string.pinyin_original),
            getString(R.string.pinyin_all),
            getString(R.string.pinyin_selection),
        )
        AlertDialog.Builder(this)
            .setTitle(R.string.reader_pinyin_menu)
            .setSingleChoiceItems(labels, pinyinMode.ordinal) { dialog, which ->
                PinyinDisplayMode.entries.getOrNull(which)?.let(::changePinyinMode)
                dialog.dismiss()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun requestVisiblePinyin() {
        if (pinyinMode == PinyinDisplayMode.ORIGINAL || !::readerLayoutManager.isInitialized) return
        val first = readerLayoutManager.findFirstVisibleItemPosition()
        val last = readerLayoutManager.findLastVisibleItemPosition()
        if (first != RecyclerView.NO_POSITION && last >= first) {
            pinyinCoordinator?.requestVisible(first, last)
        }
    }

    private fun applyPinyinReadings(readings: Map<Int, List<dev.worldviewer.pinyin.PinyinReading>>) {
        val adapter = textBlockAdapter ?: return
        // Ruby is drawn over reserved space and cannot change text layout. Restoring the
        // position here can interrupt a fling or pull the reader back after a drag.
        adapter.setPinyinReadings(readings)
    }

    private fun bookSync(): SupabaseBookSync = SupabaseBookSync(
        supabaseAccount, readingPositionStore(), File(filesDir, "reading-positions"),
        savedChapterTranslationStore(),
    )

    private fun renderSyncStatus() {
        if (!::bookshelfSyncStatus.isInitialized) return
        val email = signedInEmail
        val preferences = getSharedPreferences("account-sync-status", MODE_PRIVATE)
        val successAt = preferences.getLong("success_at", 0L)
        val failureAt = preferences.getLong("failure_at", 0L)
        bookshelfSyncStatus.text = when {
            !accountStatusLoaded -> "계정 상태 확인 중…"
            email == null -> "계정 연결 안 됨 · 책과 번역은 이 기기에 저장됩니다."
            failureAt > successAt -> "$email · 마지막 동기화 실패 · 눌러서 다시 시도"
            successAt > 0L -> {
                val date = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                    .format(Date(successAt))
                "$email · 마지막 동기화 $date · 받음 ${preferences.getInt("downloaded", 0)}건 · 보냄 ${preferences.getInt("uploaded", 0)}건"
            }
            else -> "$email · 아직 동기화 결과가 없습니다."
        }
    }

    private fun recordSyncSuccess(downloaded: Int, uploaded: Int) {
        getSharedPreferences("account-sync-status", MODE_PRIVATE).edit()
            .putLong("success_at", System.currentTimeMillis())
            .remove("failure_at")
            .putInt("downloaded", downloaded)
            .putInt("uploaded", uploaded)
            .apply()
        renderSyncStatus()
    }

    private fun recordSyncFailure() {
        getSharedPreferences("account-sync-status", MODE_PRIVATE).edit()
            .putLong("failure_at", System.currentTimeMillis()).apply()
        renderSyncStatus()
    }

    private fun showSyncAccountMenu() {
        if (!accountStatusLoaded) {
            Toast.makeText(this, "계정 상태를 확인하는 중입니다.", Toast.LENGTH_SHORT).show()
            return
        }
        val email = signedInEmail
        if (email == null) {
            AlertDialog.Builder(this)
                .setTitle("계정·동기화")
                .setMessage("로그인하면 읽던 위치와 저장 번역을 계정으로 동기화합니다. 저장 번역에 포함된 회차 원문도 전송합니다. 책 파일 전체는 전송하지 않습니다.")
                .setPositiveButton("로그인") { _, _ -> showSupabaseCredentials(false) }
                .setNeutralButton("회원가입") { _, _ -> showSupabaseCredentials(true) }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
        } else {
            AlertDialog.Builder(this)
                .setTitle("계정·동기화")
                .setMessage("${bookshelfSyncStatus.text}\n\n읽던 위치와 저장 번역을 동기화합니다. 같은 원본 책을 각 기기에 가져와야 합니다.")
                .setPositiveButton("지금 동기화") { _, _ -> syncAllBooks() }
                .setNeutralButton("로그아웃") { _, _ ->
                    syncGeneration++
                    syncExecutor.execute {
                        val result = runCatching { supabaseAccount.signOut() }
                        runOnUiThread {
                            if (!isDestroyed) result.onSuccess {
                                signedInEmail = null
                                renderSyncStatus()
                                Toast.makeText(this, "로그아웃했습니다. 기기 안의 책과 번역은 그대로 있습니다.", Toast.LENGTH_LONG).show()
                            }.onFailure { showSyncFailure(it) }
                        }
                    }
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
        }
    }

    private fun showSupabaseCredentials(register: Boolean) {
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20.dp, 8.dp, 20.dp, 0)
        }
        val email = EditText(this).apply {
            hint = "이메일 (아이디)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        }
        val password = EditText(this).apply {
            hint = "비밀번호"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        form.addView(email)
        form.addView(password)
        val title = if (register) "회원가입" else "로그인"
        val dialog = AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage("Supabase로 위치와 저장 번역(해당 회차 원문 포함)을 동기화합니다. 책 파일 전체는 전송하지 않으며 비밀번호는 기기에 저장하지 않습니다.")
            .setView(form)
            .setPositiveButton(title, null)
            .setNegativeButton(android.R.string.cancel, null)
            .create()
        dialog.setOnShowListener {
            val submit = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            val cancel = dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
            submit.setOnClickListener {
                val address = email.text.toString().trim()
                val secret = password.text.toString()
                if (!address.contains('@') || secret.isBlank()) {
                    if (!address.contains('@')) email.error = "이메일을 입력하세요."
                    if (secret.isBlank()) password.error = "비밀번호를 입력하세요."
                    return@setOnClickListener
                }
                submit.isEnabled = false
                cancel.isEnabled = false
                dialog.setCancelable(false)
                syncExecutor.execute {
                    val result = runCatching {
                        if (register) supabaseAccount.signUp(address, secret)
                        else { supabaseAccount.signIn(address, secret); true }
                    }
                    runOnUiThread {
                        if (isDestroyed) return@runOnUiThread
                        submit.isEnabled = true
                        cancel.isEnabled = true
                        dialog.setCancelable(true)
                        result.onSuccess { active ->
                            password.text?.clear()
                            dialog.dismiss()
                            if (active) {
                                signedInEmail = address
                                renderSyncStatus()
                                Toast.makeText(this, "로그인했습니다.", Toast.LENGTH_SHORT).show()
                                syncAllBooks()
                            } else {
                                Toast.makeText(this, "확인 메일을 보냈습니다. 인증 후 로그인하세요.", Toast.LENGTH_LONG).show()
                            }
                        }.onFailure { error ->
                            password.error = error.message ?: "로그인에 실패했습니다."
                        }
                    }
                }
            }
        }
        dialog.show()
    }

    private fun syncAllBooks() {
        val generation = ++syncGeneration
        val dialog = AlertDialog.Builder(this).setTitle("계정 동기화")
            .setMessage("읽던 위치와 저장 번역을 확인하는 중입니다.")
            .setNegativeButton("취소") { _, _ -> syncGeneration++ }
            .setOnCancelListener { syncGeneration++ }
            .show()
        syncExecutor.execute {
            val result = runCatching {
                val ids = bookCatalogStore().load()?.books.orEmpty().map { it.documentSha256 }.distinct()
                var downloaded = 0
                var uploaded = 0
                for (id in ids) {
                    if (generation != syncGeneration) break
                    val synced = bookSync().syncBook(id) { generation == syncGeneration }
                    downloaded += synced.positionsDownloaded + synced.translationsDownloaded
                    uploaded += synced.positionsUploaded + synced.translationsUploaded
                }
                Triple(downloaded, uploaded, ids.size)
            }
            runOnUiThread {
                dialog.dismiss()
                if (isDestroyed || generation != syncGeneration) return@runOnUiThread
                result.onSuccess { (downloaded, uploaded, books) ->
                    if (books > 0) recordSyncSuccess(downloaded, uploaded)
                    Toast.makeText(this, if (books == 0) "동기화할 책이 없습니다. 책을 먼저 가져오세요."
                        else "동기화 완료 · 받음 ${downloaded}건 · 보냄 ${uploaded}건", Toast.LENGTH_LONG).show()
                    showBookshelf()
                }.onFailure { recordSyncFailure(); showSyncFailure(it) }
            }
        }
    }

    private fun syncKnownBooksSilently() {
        val generation = syncGeneration
        syncExecutor.execute {
            val result = runCatching {
                val ids = bookCatalogStore().load()?.books.orEmpty().map { it.documentSha256 }.distinct()
                var downloaded = 0
                var uploaded = 0
                for (id in ids) {
                    if (generation != syncGeneration) break
                    val synced = bookSync().syncBook(id) { generation == syncGeneration }
                    downloaded += synced.positionsDownloaded + synced.translationsDownloaded
                    uploaded += synced.positionsUploaded + synced.translationsUploaded
                }
                Triple(downloaded, uploaded, ids.size)
            }
            result.onFailure { Log.w("WorldViewerSync", "background sync deferred", it) }
            runOnUiThread {
                if (isDestroyed || generation != syncGeneration) return@runOnUiThread
                result.onSuccess { (downloaded, uploaded, books) ->
                    if (books > 0) recordSyncSuccess(downloaded, uploaded)
                    if (downloaded > 0) {
                        if (bookshelfHome.visibility == View.VISIBLE) showBookshelf()
                        else Toast.makeText(this, "다른 기기 기록을 받았습니다. 책을 다시 열면 적용됩니다.", Toast.LENGTH_LONG).show()
                    }
                }.onFailure { recordSyncFailure() }
            }
        }
    }

    private fun showSyncFailure(error: Throwable) {
        Log.w("WorldViewerSync", "account sync failed", error)
        AlertDialog.Builder(this).setTitle("계정 동기화 실패")
            .setMessage("${error.message ?: "네트워크나 계정 설정을 확인하세요."}\n기기 안의 책과 기록은 그대로 있습니다.")
            .setPositiveButton(android.R.string.ok, null).show()
    }

    private fun showReaderTools() {
        val actions = if (currentDocumentSha256 == null) {
            listOf(
                getString(R.string.vocabulary),
                getString(R.string.backup_restore),
                getString(R.string.reading_time),
                getString(R.string.azure_usage_title),
            )
        } else {
            listOf(
                getString(R.string.vocabulary),
                getString(R.string.backup_restore),
                getString(R.string.reading_time),
                getString(R.string.azure_usage_title),
                getString(R.string.saved_chapter_translations),
                getString(R.string.deepseek_chapter_title),
                getString(R.string.bookmark_here),
                getString(R.string.annotations),
            )
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.reader_tools)
            .setItems(actions.toTypedArray()) { _, which ->
                when (which) {
                    0 -> showVocabulary()
                    1 -> showBackupRestoreMenu()
                    2 -> showReadingTime()
                    3 -> showAzureUsage()
                    4 -> showSavedChapterTranslations()
                    5 -> showDeepSeekChapter()
                    6 -> addBookmarkHere()
                    7 -> showAnnotations()
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun toggleInlineChapterTranslation() {
        if (inlineChapterTranslation != null) {
            preserveReaderAnchor {
                inlineChapterTranslation = null
                chapterTranslationDecoration?.show(null)
                textBlockAdapter?.setInlineChapterTranslation(null)
                reader.invalidateItemDecorations()
            }
            translationButton.text = getString(R.string.reader_translation_show)
            return
        }
        val documentId = currentDocumentSha256 ?: return
        val offset = captureReaderAnchor()?.globalUtf16 ?: return
        loadSavedInlineChapter(documentId, offset, announceMissing = true)
    }

    private fun loadSavedInlineChapter(documentId: String, offset: Int, announceMissing: Boolean) {
        blockExecutor.execute {
            val result = runCatching {
                val store = savedChapterTranslationStore()
                store.listSummaries(documentId).firstNotNullOfOrNull { summary ->
                    store.load(summary.file).takeIf { offset in it.startUtf16 until it.endUtf16 }
                        ?.also { translation ->
                            runCatching { store.removeOlderVersionsOf(translation, summary.file) }
                                .onFailure { Log.w(CHAPTER_TAG, "older translation cleanup failed", it) }
                        }
                }
            }
            runOnUiThread {
                if (isDestroyed || currentDocumentSha256 != documentId) return@runOnUiThread
                result.onSuccess { translation ->
                    if (translation == null) {
                        if (announceMissing) Toast.makeText(this, R.string.reader_translation_missing, Toast.LENGTH_LONG).show()
                    } else {
                        showInlineChapterTranslation(translation)
                    }
                }.onFailure(::showDeepSeekChapterFailure)
            }
        }
    }

    private fun showInlineChapterTranslation(translation: SavedChapterTranslation) {
        preserveReaderAnchor {
            inlineChapterTranslation = translation
            chapterTranslationDecoration?.show(translation)
            textBlockAdapter?.setInlineChapterTranslation(translation)
            reader.invalidateItemDecorations()
        }
        translationButton.text = getString(R.string.reader_translation_hide)
    }

    private fun showDeepSeekChapter() {
        val documentId = currentDocumentSha256 ?: return
        val offset = captureReaderAnchor()?.globalUtf16 ?: return
        val length = documentUtf16Length
        val adapter = textBlockAdapter ?: return
        val generation = ++chapterTranslationGeneration
        blockExecutor.execute {
            val bounds = runCatching {
                val epub = epubPublicationStore().load(documentId)
                val chapters = if (epub != null) epub.chapters.map { it.title to it.utf16Offset }
                else openChapterTranslationIndex(documentId).use { index ->
                    AutomaticChapterDetector.detect((0 until index.blockCount).asSequence().map(index::blockAt))
                        .map { it.title to it.utf16Offset }
                }
                ChapterTranslationRangeSelector.select(
                    chapters, offset, length, DeepSeekChapterTranslator.MAX_CHAPTER_UTF16,
                )
            }
            runOnUiThread {
                if (isDestroyed || generation != chapterTranslationGeneration || currentDocumentSha256 != documentId) return@runOnUiThread
                bounds.onSuccess { range ->
                    adapter.readRange(range.startUtf16, range.endUtf16) { text ->
                        if (isDestroyed || generation != chapterTranslationGeneration || currentDocumentSha256 != documentId) return@readRange
                        text.onSuccess { showDeepSeekChapterConfirmation(range, it) }
                            .onFailure(::showDeepSeekChapterFailure)
                    }
                }.onFailure(::showDeepSeekChapterFailure)
            }
        }
    }

    private fun openChapterTranslationIndex(documentId: String): StreamingTextIndex.Reader {
        val directory = File(cacheDir, TEXT_INDEX_DIRECTORY)
        val indexFile = File(directory, "$documentId.index")
        val dataFile = File(directory, "$documentId.blocks")
        if (!indexFile.isFile || !dataFile.isFile) {
            val metadata = metadataStore().load()
                ?.takeIf { it.sha256 == documentId }
                ?: throw IllegalStateException("현재 책의 원본 정보를 찾지 못해 회차를 읽을 수 없습니다.")
            val stored = resolveStoredImport(metadata.storedName)
            val inspected = TxtImporter.inspectStored(stored, expectedEncoding = metadata.encoding)
            check(inspected.sha256 == documentId && inspected.byteCount == metadata.byteCount) {
                "보존된 원본이 현재 책과 일치하지 않아 회차를 읽지 않았습니다."
            }
            StreamingTextIndex.build(
                original = stored,
                destinationDirectory = directory,
                contentId = documentId,
                encoding = metadata.encoding,
                maxBlockUtf16 = MAX_BLOCK_UTF16,
            )
        }
        return StreamingTextIndex.Reader(indexFile, dataFile)
    }

    private fun showDeepSeekChapterConfirmation(range: ChapterTranslationRange, source: String) {
        val keyInput = EditText(this).apply {
            hint = getString(R.string.deepseek_key_hint)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        }
        val keyDialog = AlertDialog.Builder(this)
            .setTitle(R.string.deepseek_chapter_title)
            .setMessage(R.string.deepseek_key_message)
            .setView(keyInput)
            .setPositiveButton(R.string.deepseek_key_next, null)
            .setNegativeButton(android.R.string.cancel, null)
            .create()
        keyDialog.setOnShowListener {
            keyDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val key = keyInput.text.toString().trim()
                if (key.isEmpty()) {
                    keyInput.error = getString(R.string.deepseek_key_hint)
                    return@setOnClickListener
                }
                keyInput.setText("")
                keyDialog.dismiss()
                showDeepSeekSendConfirmation(range, source, key)
            }
        }
        keyDialog.show()
    }

    private fun showDeepSeekSendConfirmation(range: ChapterTranslationRange, source: String, key: String) {
        val summary = TextView(this).apply {
            text = getString(
                R.string.deepseek_chapter_confirm,
                range.title,
                source.length,
                source.trim().take(40),
                source.trim().takeLast(40),
            )
            textSize = 14f
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20.dp, 8.dp, 20.dp, 8.dp)
            addView(summary)
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.deepseek_chapter_title)
            .setView(ScrollView(this).apply { addView(content) })
            .setPositiveButton(R.string.deepseek_chapter_send) { _, _ -> requestDeepSeekChapter(range, source, key) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun requestDeepSeekChapter(range: ChapterTranslationRange, source: String, key: String) {
        cancelDeepSeekChapter()
        val generation = ++chapterTranslationGeneration
        val documentId = currentDocumentSha256
        val translator = DeepSeekChapterTranslator()
        activeChapterTranslator = translator
        chapterTranslationDialog = AlertDialog.Builder(this)
            .setTitle(R.string.deepseek_chapter_title)
            .setMessage(R.string.deepseek_chapter_progress)
            .setNegativeButton(R.string.translation_cancel) { _, _ -> cancelDeepSeekChapter() }
            .setOnCancelListener { cancelDeepSeekChapter() }
            .show()
        dictionaryExecutor.execute {
            if (generation != chapterTranslationGeneration) return@execute
            val result = runCatching { translator.translate(key, source) }
            if (generation != chapterTranslationGeneration) return@execute
            val stored = result.getOrNull()?.let { translated ->
                runCatching {
                    val chapter = SavedChapterTranslation(
                        documentSha256 = requireNotNull(documentId),
                        startUtf16 = range.startUtf16,
                        endUtf16 = range.endUtf16,
                        title = range.title,
                        createdAtEpochMillis = System.currentTimeMillis(),
                        inputTokens = translated.inputTokens,
                        outputTokens = translated.outputTokens,
                        sections = translated.sections.map { SavedChapterTranslation.Section(it.source, it.translation) },
                    )
                    val store = savedChapterTranslationStore()
                    val file = store.save(chapter)
                    runCatching { store.removeOlderVersionsOf(chapter, file) }
                        .onFailure { Log.w(CHAPTER_TAG, "older translation cleanup failed", it) }
                    if (signedInEmail != null) {
                        val syncAtSave = syncGeneration
                        syncExecutor.execute {
                            val upload = runCatching { bookSync().uploadTranslation(chapter) }
                            upload.onFailure { Log.w("WorldViewerSync", "translation upload deferred", it) }
                            runOnUiThread {
                                if (!isDestroyed && signedInEmail != null && syncAtSave == syncGeneration) {
                                    upload.onSuccess { recordSyncSuccess(0, 1) }
                                        .onFailure { recordSyncFailure() }
                                }
                            }
                        }
                    }
                    chapter
                }
            }
            runOnUiThread {
                if (isDestroyed || generation != chapterTranslationGeneration || currentDocumentSha256 != documentId) return@runOnUiThread
                chapterTranslationDialog?.dismiss()
                chapterTranslationDialog = null
                activeChapterTranslator = null
                result.onSuccess { translated ->
                    stored?.getOrNull()?.let(::showInlineChapterTranslation)
                    showDeepSeekChapterResult(range.title, translated, stored?.isSuccess == true)
                }
                    .onFailure(::showDeepSeekChapterFailure)
            }
        }
    }

    private fun cancelDeepSeekChapter() {
        chapterTranslationGeneration++
        activeChapterTranslator?.cancel()
        activeChapterTranslator = null
        chapterTranslationDialog?.dismiss()
        chapterTranslationDialog = null
    }

    private fun showDeepSeekChapterResult(title: String, result: DeepSeekChapterTranslator.Result, saved: Boolean) {
        showChapterTranslation(title, result.sections.map { SavedChapterTranslation.Section(it.source, it.translation) },
            result.inputTokens, result.outputTokens, saved)
    }

    private fun showSavedChapterTranslations() {
        val documentId = currentDocumentSha256 ?: return
        blockExecutor.execute {
            val result = runCatching { savedChapterTranslationStore().listSummaries(documentId) }
            runOnUiThread {
                if (isDestroyed || currentDocumentSha256 != documentId) return@runOnUiThread
                result.onSuccess { entries ->
                    if (entries.isEmpty()) {
                        AlertDialog.Builder(this).setTitle(R.string.saved_chapter_translations)
                            .setMessage(R.string.saved_chapter_translation_empty)
                            .setPositiveButton(android.R.string.ok, null).show()
                    } else {
                        val labels = entries.map { "${it.title} · ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(it.createdAtEpochMillis))}" }
                        AlertDialog.Builder(this).setTitle(R.string.saved_chapter_translations)
                            .setItems(labels.toTypedArray()) { _, which ->
                                entries.getOrNull(which)?.let { summary ->
                                    blockExecutor.execute {
                                        val saved = runCatching { savedChapterTranslationStore().load(summary.file) }
                                        runOnUiThread {
                                            if (isDestroyed || currentDocumentSha256 != documentId) return@runOnUiThread
                                            saved.onSuccess {
                                                showChapterTranslation(it.title, it.sections, it.inputTokens, it.outputTokens, true)
                                            }.onFailure(::showDeepSeekChapterFailure)
                                        }
                                    }
                                }
                            }
                            .setNegativeButton(android.R.string.cancel, null).show()
                    }
                }.onFailure(::showDeepSeekChapterFailure)
            }
        }
    }

    private fun showBookshelfTranslations() {
        blockExecutor.execute {
            val result = runCatching {
                val books = bookCatalogStore().load()?.books.orEmpty()
                    .associateBy(BookCatalogEntry::documentSha256)
                val translations = savedChapterTranslationStore()
                var unreadable = 0
                val groups = translations.documentIdsWithSavedTranslations().mapNotNull { id ->
                    val summaries = runCatching { translations.listSummaries(id) }
                        .onFailure { error ->
                            unreadable++
                            Log.w(CHAPTER_TAG, "saved translation list unavailable", error)
                        }.getOrNull().orEmpty()
                    if (summaries.isEmpty()) null else {
                        val title = books[id]?.displayName ?: "책장에 없는 원문 · ${id.take(8)}"
                        title to summaries
                    }
                }
                groups to unreadable
            }
            runOnUiThread {
                if (isDestroyed || bookshelfHome.visibility != View.VISIBLE) return@runOnUiThread
                result.onSuccess { (groups, unreadable) ->
                    if (groups.isEmpty()) {
                        AlertDialog.Builder(this).setTitle("저장 번역 보기")
                            .setMessage(if (unreadable > 0) "저장 번역 ${unreadable}권의 목록을 읽지 못했습니다. 파일은 삭제하지 않았습니다."
                                else "이 기기에 저장된 회차 번역이 없습니다. 같은 원본 책을 가져온 뒤 계정 동기화를 실행하면 다른 기기의 번역을 받을 수 있습니다.")
                            .setPositiveButton(android.R.string.ok, null).show()
                    } else {
                        if (unreadable > 0) Toast.makeText(this,
                            "일부 번역 목록을 읽지 못했습니다. 파일은 보존했습니다.", Toast.LENGTH_LONG).show()
                        val labels = groups.map { (title, summaries) -> "$title · ${summaries.size}회차" }
                        AlertDialog.Builder(this).setTitle("저장 번역이 있는 책")
                            .setItems(labels.toTypedArray()) { _, index ->
                                groups.getOrNull(index)?.let { (title, summaries) ->
                                    showBookshelfTranslationChapters(title, summaries)
                                }
                            }.setNegativeButton(android.R.string.cancel, null).show()
                    }
                }.onFailure(::showDeepSeekChapterFailure)
            }
        }
    }

    private fun showBookshelfTranslationChapters(
        bookTitle: String, summaries: List<SavedChapterTranslationSummary>,
    ) {
        val dateFormat = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
        val labels = summaries.map { "${it.title} · ${dateFormat.format(Date(it.createdAtEpochMillis))}" }
        AlertDialog.Builder(this).setTitle(bookTitle)
            .setItems(labels.toTypedArray()) { _, index ->
                val summary = summaries.getOrNull(index) ?: return@setItems
                blockExecutor.execute {
                    val result = runCatching { savedChapterTranslationStore().load(summary.file) }
                    runOnUiThread {
                        if (isDestroyed) return@runOnUiThread
                        result.onSuccess {
                            showChapterTranslation(it.title, it.sections, it.inputTokens, it.outputTokens, true)
                        }.onFailure(::showDeepSeekChapterFailure)
                    }
                }
            }.setNegativeButton(android.R.string.cancel, null).show()
    }

    private fun showChapterTranslation(title: String, sections: List<SavedChapterTranslation.Section>,
        inputTokens: Int, outputTokens: Int, saved: Boolean) {
        val text = TextView(this).apply {
            textSize = 18f
            setLineSpacing(4.dp.toFloat(), 1.08f)
            setTextColor(Color.rgb(35, 33, 29))
            setTextIsSelectable(true)
            setPadding(20.dp, 12.dp, 20.dp, 12.dp)
        }
        val usage = TextView(this).apply {
            textSize = 12f
            setTextColor(Color.rgb(82, 79, 74))
            setPadding(20.dp, 12.dp, 20.dp, 20.dp)
            val peakEstimate = (inputTokens * 0.30 + outputTokens * 1.20) / 1_000_000.0
            this.text = getString(R.string.deepseek_chapter_usage, inputTokens, outputTokens, peakEstimate) +
                "\n" + getString(if (saved) R.string.saved_chapter_translation_saved
                    else R.string.saved_chapter_translation_failed)
        }
        val contentColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(text)
            addView(usage)
        }
        val scroll = ScrollView(this).apply { addView(contentColumn) }
        val searchInput = EditText(this).apply {
            hint = "번역 내용 검색"
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT
        }
        val nextResult = Button(this).apply { this.text = "다음" }
        val searchRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(12.dp, 4.dp, 12.dp, 4.dp)
            addView(searchInput, LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(nextResult)
        }
        val dialogContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(searchRow)
            addView(scroll, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        }
        var displayed = ""
        var nextSearchFrom = 0
        fun render(compare: Boolean) {
            val content = StringBuilder()
            if (!compare) content.append("한국어 · AI 번역\n\n")
            sections.forEachIndexed { index, section ->
                if (compare) content.append(index + 1).append(" · 원문\n")
                    .append(section.source.trim()).append("\n")
                    .append("한국어\n")
                content.append(section.translation.trim()).append(if (compare ||
                    trailingLineBreakCount(section.source) >= 2) "\n\n" else "\n")
            }
            content.append("\n")
            displayed = content.toString()
            text.text = displayed
            nextSearchFrom = 0
            scroll.scrollTo(0, 0)
        }
        nextResult.setOnClickListener {
            val query = searchInput.text.toString().trim()
            if (query.isEmpty()) {
                searchInput.error = "검색어를 입력하세요."
                return@setOnClickListener
            }
            val found = displayed.indexOf(query, nextSearchFrom, ignoreCase = true)
                .takeIf { it >= 0 } ?: displayed.indexOf(query, ignoreCase = true)
            if (found < 0) {
                Toast.makeText(this, "찾는 내용이 없습니다.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val highlighted = SpannableString(displayed).apply {
                setSpan(BackgroundColorSpan(Color.rgb(255, 226, 113)), found,
                    found + query.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            text.text = highlighted
            nextSearchFrom = found + query.length
            text.post {
                val line = text.layout?.getLineForOffset(found) ?: return@post
                scroll.smoothScrollTo(0, text.top + text.layout.getLineTop(line) - 12.dp)
            }
        }
        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                nextSearchFrom = 0
                text.text = displayed
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
        var comparing = false
        render(comparing)
        val dialog = AlertDialog.Builder(this)
            .setTitle(title)
            .setView(dialogContent)
            .setNeutralButton(R.string.saved_chapter_translation_compare, null)
            .setPositiveButton(android.R.string.ok, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                comparing = !comparing
                render(comparing)
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setText(if (comparing)
                    R.string.saved_chapter_translation_only else R.string.saved_chapter_translation_compare)
            }
        }
        dialog.show()
    }

    private fun showDeepSeekChapterFailure(error: Throwable) {
        AlertDialog.Builder(this)
            .setTitle(R.string.deepseek_chapter_title)
            .setMessage(error.message ?: getString(R.string.unknown_error))
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun addBookmarkHere() {
        val position = captureReadingPosition() ?: run {
            Toast.makeText(this, R.string.bookmark_unavailable, Toast.LENGTH_SHORT).show()
            return
        }
        val now = System.currentTimeMillis()
        val value = UserAnnotation(
            id = UUID.randomUUID().toString(),
            type = AnnotationType.BOOKMARK,
            documentSha256 = position.documentSha256,
            startUtf16 = position.utf16Offset,
            endUtf16 = position.utf16Offset,
            quoteBefore = position.quoteBefore,
            quoteSelected = "",
            quoteAfter = position.quoteAfter,
            note = null,
            createdAtEpochMillis = now,
            updatedAtEpochMillis = now,
        )
        bookmarkButton.text = getString(R.string.bookmark_added_short)
        blockExecutor.execute {
            val result = runCatching {
                val store = userAnnotationStore()
                val values = store.load()
                if (values.none {
                        it.type == AnnotationType.BOOKMARK &&
                            it.documentSha256 == value.documentSha256 && it.startUtf16 == value.startUtf16
                    }) {
                    store.save(values + value)
                }
            }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                result.onFailure { error ->
                    bookmarkButton.text = getString(R.string.bookmark_add_short)
                    showAnnotationFailure(error)
                }
            }
        }
    }

    private fun showSelectionAnnotationMenu() {
        val documentId = currentDocumentSha256
        val range = selectionGestureController?.completedSelection()
        val selected = range?.let(::selectedSourceText)
        if (documentId == null || range == null || selected.isNullOrBlank()) {
            Toast.makeText(this, R.string.annotation_selection_unavailable, Toast.LENGTH_SHORT).show()
            return
        }
        val target = AnnotationTarget(
            documentId,
            range,
            selected.safeUtf16Prefix(UserAnnotationStore.MAX_SELECTED_UTF16),
        )
        AlertDialog.Builder(this)
            .setTitle(R.string.annotation_add)
            .setItems(arrayOf(getString(R.string.highlight_add), getString(R.string.note_add))) { _, which ->
                if (which == 0) addSelectionAnnotation(target, AnnotationType.HIGHLIGHT, null)
                else showAddNote(target)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showAddNote(target: AnnotationTarget) {
        val input = EditText(this).apply {
            hint = getString(R.string.note_hint)
            minLines = 3
            maxLines = 7
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.note_add)
            .setView(input)
            .setPositiveButton(R.string.annotation_save) { _, _ ->
                addSelectionAnnotation(target, AnnotationType.NOTE, input.text.toString().trim())
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun addSelectionAnnotation(target: AnnotationTarget, type: AnnotationType, note: String?) {
        val now = System.currentTimeMillis()
        val value = UserAnnotation(
            id = UUID.randomUUID().toString(),
            type = type,
            documentSha256 = target.documentSha256,
            startUtf16 = target.range.startUtf16,
            endUtf16 = target.range.endUtf16,
            quoteBefore = "",
            quoteSelected = target.selectedText,
            quoteAfter = "",
            note = note,
            createdAtEpochMillis = now,
            updatedAtEpochMillis = now,
        )
        updateAnnotations({ it + value }) {
            selectionGestureController?.cancelSelection()
            refreshHighlights()
        }
    }

    private fun showAnnotations() = showAnnotationList(bookmarksOnly = false)

    private fun showBookmarks() = showAnnotationList(bookmarksOnly = true)

    private fun showAnnotationList(bookmarksOnly: Boolean) {
        val documentId = currentDocumentSha256 ?: run {
            Toast.makeText(this, R.string.bookmark_unavailable, Toast.LENGTH_SHORT).show()
            return
        }
        blockExecutor.execute {
            val result = runCatching {
                userAnnotationStore().load()
                    .filter {
                        it.documentSha256 == documentId &&
                            (!bookmarksOnly || it.type == AnnotationType.BOOKMARK)
                    }
                    .sortedWith(compareBy<UserAnnotation> { it.startUtf16 }.thenBy { it.createdAtEpochMillis })
            }
            runOnUiThread {
                if (isDestroyed || currentDocumentSha256 != documentId) return@runOnUiThread
                result.onSuccess { showAnnotationsDialog(it, bookmarksOnly) }
                    .onFailure(::showAnnotationFailure)
            }
        }
    }

    private fun showAnnotationsDialog(values: List<UserAnnotation>, bookmarksOnly: Boolean) {
        val title = if (bookmarksOnly) R.string.bookmarks else R.string.annotations
        if (values.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(if (bookmarksOnly) R.string.bookmarks_empty else R.string.annotations_empty)
                .setPositiveButton(android.R.string.ok, null)
                .show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle(title)
            .setItems(values.map { value ->
                getString(
                    R.string.annotation_item,
                    annotationTypeLabel(value.type),
                    ReadingProgress.fromOffset(value.startUtf16, documentUtf16Length) / 10.0,
                    annotationPreview(value),
                )
            }.toTypedArray()) { _, which ->
                values.getOrNull(which)?.let { showAnnotationActions(it, bookmarksOnly) }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showAnnotationActions(value: UserAnnotation, bookmarksOnly: Boolean) {
        val neutralLabel = if (value.type == AnnotationType.NOTE) R.string.note_edit else R.string.annotation_delete
        AlertDialog.Builder(this)
            .setTitle(annotationTypeLabel(value.type))
            .setMessage(annotationPreview(value))
            .setPositiveButton(R.string.table_of_contents_go) { _, _ ->
                val origin = captureReaderAnchor() ?: return@setPositiveButton
                navigateToUtf16(value.startUtf16, origin, reader.paddingTop + 1)
            }
            .setNeutralButton(neutralLabel) { _, _ ->
                if (value.type == AnnotationType.NOTE) editNote(value)
                else confirmDeleteAnnotation(value, bookmarksOnly)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun editNote(value: UserAnnotation) {
        val input = EditText(this).apply {
            setText(value.note.orEmpty())
            minLines = 3
            maxLines = 7
            selectAll()
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.note_edit)
            .setView(input)
            .setPositiveButton(R.string.annotation_save) { _, _ ->
                updateAnnotations({ values ->
                    values.map { saved ->
                        if (saved.id == value.id) saved.copy(
                            note = input.text.toString().trim(),
                            updatedAtEpochMillis = System.currentTimeMillis(),
                        ) else saved
                    }
                }) { showAnnotations() }
            }
            .setNeutralButton(R.string.annotation_delete) { _, _ -> confirmDeleteAnnotation(value) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun confirmDeleteAnnotation(value: UserAnnotation, bookmarksOnly: Boolean = false) {
        AlertDialog.Builder(this)
            .setTitle(R.string.annotation_delete)
            .setMessage(R.string.annotation_delete_message)
            .setPositiveButton(R.string.annotation_delete) { _, _ ->
                updateAnnotations({ values -> values.filterNot { it.id == value.id } }) {
                    refreshHighlights()
                    if (bookmarksOnly) showBookmarks() else showAnnotations()
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun updateAnnotations(
        transform: (List<UserAnnotation>) -> List<UserAnnotation>,
        onSuccess: () -> Unit,
    ) {
        blockExecutor.execute {
            val result = runCatching {
                val store = userAnnotationStore()
                store.save(transform(store.load()))
            }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                result.onSuccess {
                    Toast.makeText(this, R.string.annotation_saved, Toast.LENGTH_SHORT).show()
                    onSuccess()
                }.onFailure(::showAnnotationFailure)
            }
        }
    }

    private fun refreshHighlights() {
        val documentId = currentDocumentSha256
        if (documentId == null) {
            textBlockAdapter?.setHighlights(emptyList())
            textBlockAdapter?.setSavedMeanings(emptyList())
            return
        }
        blockExecutor.execute {
            val highlightResult = runCatching {
                userAnnotationStore().load().filter {
                    it.documentSha256 == documentId && it.type == AnnotationType.HIGHLIGHT
                }.map { SelectionRange(it.startUtf16, it.endUtf16) }
            }
            val meaningResult = runCatching {
                savedMeaningDisplays(userMeaningStore().load().filter {
                    it.scope == MeaningScope.RANGE && it.documentSha256 == documentId
                })
            }
            runOnUiThread {
                if (!isDestroyed && currentDocumentSha256 == documentId) {
                    highlightResult.onSuccess { ranges -> textBlockAdapter?.setHighlights(ranges) }
                        .onFailure(::showAnnotationFailure)
                    meaningResult.onSuccess { values -> textBlockAdapter?.setSavedMeanings(values) }
                        .onFailure(::showMeaningFailure)
                }
            }
        }
    }

    private fun annotationTypeLabel(type: AnnotationType): String = getString(
        when (type) {
            AnnotationType.BOOKMARK -> R.string.bookmark
            AnnotationType.HIGHLIGHT -> R.string.highlight
            AnnotationType.NOTE -> R.string.note
        },
    )

    private fun annotationPreview(value: UserAnnotation): String =
        (value.note ?: value.quoteSelected.ifBlank { value.quoteAfter })
            .replace(Regex("\\s+"), " ")
            .trim()
            .safeUtf16Prefix(80)

    private fun String.safeUtf16Prefix(maximum: Int): String {
        if (length <= maximum) return this
        val end = if (maximum > 0 && Character.isHighSurrogate(this[maximum - 1])) maximum - 1 else maximum
        return substring(0, end)
    }

    private fun showAnnotationFailure(error: Throwable) {
        Log.e(ANNOTATION_TAG, "annotation operation failed", error)
        AlertDialog.Builder(this)
            .setTitle(R.string.annotation_failed)
            .setMessage(error.message ?: getString(R.string.unknown_error))
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun showSelectedMeanings() {
        val range = selectionGestureController?.completedSelection() ?: return
        if (range.endUtf16 - range.startUtf16 > MAX_TRANSLATION_SELECTION_UTF16) {
            Toast.makeText(this, R.string.meaning_selection_unavailable, Toast.LENGTH_SHORT).show()
            return
        }
        val adapter = textBlockAdapter ?: return
        val selectionVersion = selectionRequestGate.snapshot()
        val documentSha256 = currentDocumentSha256
        blockExecutor.execute {
            adapter.readRange(range.startUtf16, range.endUtf16) { textResult ->
                runOnUiThread {
                    if (isDestroyed || !selectionRequestGate.isCurrent(selectionVersion)) {
                        Log.i(MEANING_TAG, "stale selection result discarded")
                        return@runOnUiThread
                    }
                    textResult.onSuccess { source ->
                        if (source.isBlank() ||
                            source.codePointCount(0, source.length) > AzureTranslationProvider.MAX_REQUEST_CHARACTERS
                        ) {
                            Toast.makeText(this, R.string.meaning_selection_unavailable, Toast.LENGTH_SHORT).show()
                            return@onSuccess
                        }
                        val target = MeaningTarget(
                            sourceText = source,
                            documentSha256 = documentSha256,
                            startUtf16 = range.startUtf16,
                            endUtf16 = range.endUtf16,
                            selectionVersion = selectionVersion,
                        )
                        if (source.length > UserMeaningStore.MAX_SOURCE_UTF16) {
                            startOnlineTranslation(target)
                        } else {
                            loadSavedMeanings(target)
                        }
                    }.onFailure { error ->
                        Log.e(MEANING_TAG, "selected text unavailable", error)
                        Toast.makeText(this, R.string.meaning_selection_unavailable, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun loadSavedMeanings(target: MeaningTarget) {
        blockExecutor.execute {
            val result = runCatching {
                UserMeaningIndex(userMeaningStore().load()).resolve(target.query())
            }
            runOnUiThread {
                if (isDestroyed || !selectionRequestGate.isCurrent(target.selectionVersion)) return@runOnUiThread
                result.onSuccess { meanings ->
                    if (meanings.isEmpty()) showNoSavedMeanings(target)
                    else showMeaningDialog(target, meanings)
                }.onFailure(::showMeaningFailure)
            }
        }
    }

    private fun selectedSourceText(range: SelectionRange): String? {
        val adapter = textBlockAdapter ?: return null
        val result = StringBuilder(range.endUtf16 - range.startUtf16)
        var cursor = range.startUtf16
        while (cursor < range.endUtf16) {
            val block = adapter.cachedBlockAt(cursor) ?: return null
            val localStart = cursor - block.startUtf16
            val globalEnd = minOf(range.endUtf16, block.endUtf16)
            result.append(block.text, localStart, globalEnd - block.startUtf16)
            cursor = globalEnd
        }
        return result.toString()
    }

    private fun showMeaningDialog(target: MeaningTarget, meanings: List<UserMeaning>) {
        val builder = AlertDialog.Builder(this)
            .setTitle(getString(R.string.meaning_title, target.sourceText))
            .setPositiveButton(R.string.azure_translation) { _, _ -> startOnlineTranslation(target) }
            .setNeutralButton(R.string.meaning_add) { _, _ -> showAddMeaning(target) }
            .setNegativeButton(android.R.string.cancel, null)
        builder.setItems(meanings.map { value ->
            getString(R.string.meaning_item, meaningScopeLabel(value.scope), value.meaning)
        }.toTypedArray()) { _, which ->
            meanings.getOrNull(which)?.let { editUserMeaning(it, target) }
        }
        builder.show()
    }

    private fun showNoSavedMeanings(target: MeaningTarget) {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.meaning_title, target.sourceText))
            .setMessage(R.string.meaning_none)
            .setPositiveButton(R.string.azure_translation) { _, _ -> startOnlineTranslation(target) }
            .setNeutralButton(R.string.meaning_add) { _, _ -> showAddMeaning(target) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showDictionaryResult(target: MeaningTarget, response: DictionaryLookupResponse) {
        val isAzure = response.providerId == "azure-translator-f0"
        val title = if (isAzure) R.string.azure_translation else R.string.mymemory_translation
        if (response.entries.isEmpty()) {
            val builder = AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(
                    if (target.canSaveMeaning()) R.string.translation_no_result
                    else R.string.translation_no_result_long,
                )
                .setNegativeButton(android.R.string.cancel, null)
            if (target.canSaveMeaning()) {
                builder.setPositiveButton(R.string.meaning_add) { _, _ -> showAddMeaning(target) }
            }
            builder.show()
            return
        }
        val padding = 24.dp
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, 8.dp, padding, 8.dp)
        }
        val resultTextColor = if (currentReaderStyle.theme == ReaderTheme.DARK) {
            Color.rgb(236, 232, 222)
        } else {
            Color.rgb(35, 33, 29)
        }
        if (!target.canSaveMeaning()) {
            content.addView(TextView(this).apply {
                textSize = 12f
                text = getString(R.string.translation_long_save_unavailable)
            })
        }
        content.addView(TextView(this).apply {
            textSize = 16f
            setTextColor(resultTextColor)
            text = getString(R.string.translation_source, target.sourceText)
        })
        response.entries.forEachIndexed { entryIndex, entry ->
            content.addView(TextView(this).apply {
                textSize = 16f
                setTextColor(resultTextColor)
                text = buildString {
                    if (entryIndex > 0) append("\n")
                    append(getString(R.string.translation_result))
                    if (entry.headword != target.sourceText) append("\n").append(entry.headword)
                    entry.reading?.let { append("  ").append(it) }
                    entry.meanings.forEachIndexed { meaningIndex, meaning ->
                        append("\n")
                        if (entry.meanings.size > 1) append(meaningIndex + 1).append(". ")
                        append(meaning)
                        entry.sourceMeanings.getOrNull(meaningIndex)?.let { source ->
                            append("\n   ").append(source)
                        }
                    }
                }
            })
        }
        content.addView(TextView(this).apply {
            setPadding(0, 16.dp, 0, 8.dp)
            text = getString(
                if (isAzure) R.string.azure_translation_attribution
                else R.string.online_translation_attribution,
            )
            contentDescription = getString(
                if (isAzure) R.string.azure_translation_attribution_description
                else R.string.online_translation_attribution_description,
            )
            setOnClickListener { openWebPage(if (isAzure) AZURE_TRANSLATOR_URL else MYMEMORY_URL) }
        })
        content.addView(TextView(this).apply {
            textSize = 12f
            text = getString(
                if (isAzure) R.string.azure_translation_notice
                else R.string.online_translation_notice,
            )
        })
        val scroll = ScrollView(this).apply { addView(content) }
        val builder = AlertDialog.Builder(this)
            .setTitle(title)
            .setView(scroll)
            .setNegativeButton(android.R.string.cancel, null)
        if (target.canSaveMeaning()) {
            builder.setPositiveButton(R.string.meaning_add) { _, _ -> saveLookupMeanings(target, response) }
        }
        builder.show()
    }

    private fun saveLookupMeanings(target: MeaningTarget, response: DictionaryLookupResponse) {
        if (!target.canSaveMeaning()) return
        val suggestions = response.savableMeanings(UserMeaningStore.MAX_MEANING_UTF16)
        if (suggestions.isEmpty()) {
            showAddMeaning(target)
            return
        }
        val scope = if (target.documentSha256 == null) MeaningScope.GLOBAL else MeaningScope.RANGE
        val now = System.currentTimeMillis()
        updateUserMeanings({ saved ->
            val existing = saved.asSequence()
                .filter {
                    it.sourceText == target.sourceText &&
                        it.scope == scope &&
                        it.documentSha256 == (if (scope == MeaningScope.GLOBAL) null else target.documentSha256) &&
                        it.rangeStartUtf16 == (if (scope == MeaningScope.RANGE) target.startUtf16 else null) &&
                        it.rangeEndUtf16 == (if (scope == MeaningScope.RANGE) target.endUtf16 else null)
                }
                .map(UserMeaning::meaning)
                .toSet()
            saved + suggestions.filterNot(existing::contains).map { meaning ->
                UserMeaning(
                    id = UUID.randomUUID().toString(),
                    sourceText = target.sourceText,
                    meaning = meaning,
                    scope = scope,
                    documentSha256 = if (scope == MeaningScope.GLOBAL) null else target.documentSha256,
                    rangeStartUtf16 = if (scope == MeaningScope.RANGE) target.startUtf16 else null,
                    rangeEndUtf16 = if (scope == MeaningScope.RANGE) target.endUtf16 else null,
                    createdAtEpochMillis = now,
                    updatedAtEpochMillis = now,
                )
            }
        }) {
            if (selectionRequestGate.isCurrent(target.selectionVersion)) {
                selectionGestureController?.cancelSelection()
            }
        }
    }

    private fun startOnlineTranslation(target: MeaningTarget) {
        val credentials = AzureTranslatorCredentialStore(applicationContext).load()
        if (credentials != null) {
            requestAzureTranslation(target, credentials)
            return
        }
        showAzureCredentialsDialog(target)
    }

    private fun showAzureCredentialsDialog(target: MeaningTarget) {
        val padding = 24.dp
        val fields = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, 0, padding, 0)
        }
        val keyField = EditText(this).apply {
            hint = getString(R.string.azure_translation_key_hint)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        }
        val regionField = EditText(this).apply {
            hint = getString(R.string.azure_translation_region_hint)
            inputType = InputType.TYPE_CLASS_TEXT
        }
        fields.addView(keyField)
        fields.addView(regionField)
        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.azure_translation_setup_title)
            .setMessage(R.string.azure_translation_setup_message)
            .setView(fields)
            .setPositiveButton(R.string.azure_translation_save, null)
            .setNegativeButton(android.R.string.cancel, null)
            .create()
        if (target.sourceText.toByteArray(Charsets.UTF_8).size <= 500) {
            dialog.setButton(AlertDialog.BUTTON_NEUTRAL, getString(R.string.azure_translation_use_mymemory)) { _, _ ->
                startMyMemoryTranslation(target)
            }
        }
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val result = runCatching {
                    AzureTranslatorCredentials(
                        key = keyField.text.toString().trim(),
                        region = regionField.text.toString().trim(),
                    )
                }
                result.onSuccess { credentials ->
                    AzureTranslatorCredentialStore(applicationContext).save(credentials)
                    dialog.dismiss()
                    requestAzureTranslation(target, credentials)
                }.onFailure { keyField.error = it.message }
            }
        }
        dialog.show()
    }

    private fun startMyMemoryTranslation(target: MeaningTarget) {
        val preferences = getSharedPreferences(DICTIONARY_PREFERENCES, MODE_PRIVATE)
        if (preferences.getBoolean(MYMEMORY_CONSENT, false)) {
            requestMyMemoryTranslation(target)
            return
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.online_translation_consent_title)
            .setMessage(R.string.online_translation_consent_message)
            .setPositiveButton(R.string.online_translation_continue) { _, _ ->
                preferences.edit().putBoolean(MYMEMORY_CONSENT, true).apply()
                requestMyMemoryTranslation(target)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun requestMyMemoryTranslation(target: MeaningTarget) {
        requestOnlineTranslation(target, MyMemoryTranslationProvider(), isAzure = false)
    }

    private fun requestAzureTranslation(
        target: MeaningTarget,
        credentials: AzureTranslatorCredentials,
    ) {
        val provider = AzureTranslationProvider(credentials, recordUsage = { characters ->
            runCatching { azureUsageStore().record(credentials, characters.toLong(), System.currentTimeMillis()) }
                .onFailure { error ->
                    Log.e(MEANING_TAG, "Azure usage record failed; translation result retained", error)
                    runOnUiThread {
                        if (!isDestroyed) Toast.makeText(this, R.string.azure_usage_save_failed, Toast.LENGTH_LONG).show()
                    }
                }
        })
        requestOnlineTranslation(target, provider, isAzure = true)
    }

    private fun azureUsageStore(): AzureUsageStore = AzureUsageStore(File(filesDir, "azure-usage"))

    private fun showAzureUsage() {
        blockExecutor.execute {
            val result = runCatching {
                val credentials = AzureTranslatorCredentialStore(applicationContext).load()
                credentials?.let { azureUsageStore().summary(it, System.currentTimeMillis()) }
            }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                val message = result.fold(
                    onSuccess = { summary ->
                        if (summary == null) getString(R.string.azure_usage_no_key)
                        else if (summary.firstRecordedAt == null) getString(R.string.azure_usage_empty)
                        else getString(
                            R.string.azure_usage_summary,
                            summary.month.toString(),
                            java.text.NumberFormat.getIntegerInstance().format(summary.characters),
                            java.text.NumberFormat.getIntegerInstance().format(summary.f0MaximumRemaining),
                            java.time.Instant.ofEpochMilli(summary.firstRecordedAt)
                                .atZone(java.time.ZoneOffset.UTC).toLocalDate().toString(),
                        )
                    },
                    onFailure = { getString(R.string.azure_usage_load_failed) },
                )
                AlertDialog.Builder(this)
                    .setTitle(R.string.azure_usage_title)
                    .setMessage(message)
                    .setPositiveButton(R.string.azure_usage_open_portal) { _, _ -> openWebPage(AZURE_PORTAL_URL) }
                    .setNegativeButton(android.R.string.cancel, null)
                    .show()
            }
        }
    }

    private fun requestOnlineTranslation(
        target: MeaningTarget,
        provider: dev.worldviewer.lookup.DictionaryLookupProvider,
        isAzure: Boolean,
    ) {
        cancelDictionaryLookup()
        val coordinator = DictionaryLookupCoordinator(
            worker = dictionaryExecutor,
            deliver = { action -> runOnUiThread(action) },
        ) { request, result ->
            dictionaryProgressDialog?.dismiss()
            dictionaryProgressDialog = null
            if (isDestroyed || !selectionRequestGate.isCurrent(request.selectionVersion)) {
                Log.i(MEANING_TAG, "stale online translation discarded")
                return@DictionaryLookupCoordinator
            }
            result.onSuccess { response -> showDictionaryResult(target, response) }
                .onFailure { error ->
                    Log.e(MEANING_TAG, "online translation failed", error)
                    AlertDialog.Builder(this)
                        .setTitle(R.string.online_translation_failed)
                        .setMessage(
                            getString(
                                if (isAzure) R.string.azure_translation_failed_message
                                else R.string.online_translation_failed_message,
                                error.message ?: getString(R.string.unknown_error),
                            ),
                        )
                        .setPositiveButton(
                            if (isAzure) R.string.azure_translation else R.string.mymemory_translation,
                        ) { _, _ ->
                            if (isAzure) {
                                AzureTranslatorCredentialStore(applicationContext).load()?.let { saved ->
                                    requestAzureTranslation(target, saved)
                                } ?: showAzureCredentialsDialog(target)
                            } else requestMyMemoryTranslation(target)
                        }
                        .setNeutralButton(R.string.azure_translation_change_settings) { _, _ ->
                            if (isAzure) {
                                AzureTranslatorCredentialStore(applicationContext).clear()
                                showAzureCredentialsDialog(target)
                            } else {
                                startOnlineTranslation(target)
                            }
                        }
                        .setNegativeButton(android.R.string.cancel, null)
                        .show()
                }
        }
        dictionaryLookupCoordinator = coordinator
        dictionaryProgressDialog = AlertDialog.Builder(this)
            .setTitle(if (isAzure) R.string.azure_translation else R.string.mymemory_translation)
            .setMessage(
                if (isAzure) R.string.azure_translation_progress else R.string.online_translation_progress,
            )
            .setNegativeButton(R.string.translation_cancel) { _, _ -> cancelDictionaryLookup() }
            .setOnCancelListener { cancelDictionaryLookup() }
            .show()
        coordinator.request(
            DictionaryLookupRequest(
                sourceText = target.sourceText,
                documentId = target.documentSha256,
                documentVersion = target.documentSha256,
                rangeStartUtf16 = target.startUtf16,
                rangeEndUtf16 = target.endUtf16,
                selectionVersion = target.selectionVersion,
            ),
            provider,
        )
    }

    private fun cancelDictionaryLookup() {
        dictionaryLookupCoordinator?.cancel()
        dictionaryLookupCoordinator = null
        dictionaryProgressDialog?.dismiss()
        dictionaryProgressDialog = null
    }

    private fun openWebPage(url: String) {
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            .onFailure { Toast.makeText(this, url, Toast.LENGTH_LONG).show() }
    }

    private fun showAddMeaning(target: MeaningTarget) {
        if (!target.canSaveMeaning()) return
        val padding = 24.dp
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, 8.dp, padding, 0)
        }
        content.addView(TextView(this).apply { text = target.sourceText })
        val input = EditText(this).apply {
            hint = getString(R.string.meaning_hint)
            minLines = 2
            maxLines = 5
        }
        content.addView(input)
        val scopes = RadioGroup(this).apply { orientation = RadioGroup.VERTICAL }
        val rangeScope = RadioButton(this).apply {
            id = View.generateViewId()
            text = getString(R.string.meaning_scope_range)
            isEnabled = target.documentSha256 != null
        }
        val bookScope = RadioButton(this).apply {
            id = View.generateViewId()
            text = getString(R.string.meaning_scope_book)
            isEnabled = target.documentSha256 != null
        }
        val globalScope = RadioButton(this).apply {
            id = View.generateViewId()
            text = getString(R.string.meaning_scope_global)
        }
        scopes.addView(rangeScope)
        scopes.addView(bookScope)
        scopes.addView(globalScope)
        scopes.check(if (target.documentSha256 != null) rangeScope.id else globalScope.id)
        content.addView(scopes)
        AlertDialog.Builder(this)
            .setTitle(R.string.meaning_add)
            .setView(content)
            .setPositiveButton(R.string.meaning_save) { _, _ ->
                val scope = when (scopes.checkedRadioButtonId) {
                    rangeScope.id -> MeaningScope.RANGE
                    bookScope.id -> MeaningScope.BOOK
                    else -> MeaningScope.GLOBAL
                }
                val now = System.currentTimeMillis()
                val value = UserMeaning(
                    id = UUID.randomUUID().toString(),
                    sourceText = target.sourceText,
                    meaning = input.text.toString().trim(),
                    scope = scope,
                    documentSha256 = if (scope == MeaningScope.GLOBAL) null else target.documentSha256,
                    rangeStartUtf16 = if (scope == MeaningScope.RANGE) target.startUtf16 else null,
                    rangeEndUtf16 = if (scope == MeaningScope.RANGE) target.endUtf16 else null,
                    createdAtEpochMillis = now,
                    updatedAtEpochMillis = now,
                )
                updateUserMeanings({ saved ->
                    if (saved.any { it.sameMeaningAndTarget(value) }) saved else saved + value
                }) {
                    if (selectionRequestGate.isCurrent(target.selectionVersion)) {
                        selectionGestureController?.cancelSelection()
                    }
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showVocabulary() {
        blockExecutor.execute {
            val result = runCatching { userMeaningStore().load() }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                result.onSuccess(::showVocabularyDialog).onFailure(::showMeaningFailure)
            }
        }
    }

    private fun showVocabularyDialog(values: List<UserMeaning>) {
        if (values.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle(R.string.vocabulary)
                .setMessage(R.string.vocabulary_empty)
                .setPositiveButton(android.R.string.ok, null)
                .show()
            return
        }
        val ordered = values.sortedWith(
            compareBy<UserMeaning> { it.sourceText }.thenBy { it.scope.ordinal }.thenBy { it.createdAtEpochMillis },
        )
        AlertDialog.Builder(this)
            .setTitle(R.string.vocabulary)
            .setItems(ordered.map { value ->
                getString(
                    R.string.vocabulary_item,
                    value.sourceText,
                    meaningScopeLabel(value.scope),
                    value.meaning,
                )
            }.toTypedArray()) { _, which ->
                ordered.getOrNull(which)?.let { editUserMeaning(it, target = null) }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun editUserMeaning(value: UserMeaning, target: MeaningTarget?) {
        val input = EditText(this).apply {
            setText(value.meaning)
            minLines = 2
            maxLines = 5
            selectAll()
        }
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.meaning_edit_title, value.sourceText, meaningScopeLabel(value.scope)))
            .setView(input)
            .setPositiveButton(R.string.meaning_save) { _, _ ->
                updateUserMeanings({ meanings ->
                    meanings.map { saved ->
                        if (saved.id == value.id) {
                            saved.copy(
                                meaning = input.text.toString().trim(),
                                updatedAtEpochMillis = System.currentTimeMillis(),
                            )
                        } else {
                            saved
                        }
                    }
                }) {
                    if (target != null && selectionRequestGate.isCurrent(target.selectionVersion)) {
                        selectionGestureController?.cancelSelection()
                    } else {
                        showVocabulary()
                    }
                }
            }
            .setNeutralButton(R.string.meaning_delete) { _, _ -> confirmDeleteMeaning(value, target) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun confirmDeleteMeaning(value: UserMeaning, target: MeaningTarget?) {
        AlertDialog.Builder(this)
            .setTitle(R.string.meaning_delete)
            .setMessage(getString(R.string.meaning_delete_message, value.sourceText, value.meaning))
            .setPositiveButton(R.string.meaning_delete) { _, _ ->
                updateUserMeanings({ meanings -> meanings.filterNot { it.id == value.id } }) {
                    if (target != null && selectionRequestGate.isCurrent(target.selectionVersion)) {
                        selectionGestureController?.cancelSelection()
                    } else {
                        showVocabulary()
                    }
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun updateUserMeanings(
        transform: (List<UserMeaning>) -> List<UserMeaning>,
        onSuccess: () -> Unit,
    ) {
        blockExecutor.execute {
            val result = runCatching {
                val store = userMeaningStore()
                val updated = transform(store.load())
                store.save(updated)
            }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                result.onSuccess {
                    Toast.makeText(this, R.string.meaning_saved, Toast.LENGTH_SHORT).show()
                    refreshHighlights()
                    onSuccess()
                }.onFailure(::showMeaningFailure)
            }
        }
    }

    private fun meaningScopeLabel(scope: MeaningScope): String = getString(
        when (scope) {
            MeaningScope.RANGE -> R.string.meaning_scope_range
            MeaningScope.BOOK -> R.string.meaning_scope_book
            MeaningScope.GLOBAL -> R.string.meaning_scope_global
        },
    )

    private fun showMeaningFailure(error: Throwable) {
        Log.e(MEANING_TAG, "user meaning operation failed", error)
        AlertDialog.Builder(this)
            .setTitle(R.string.meaning_failed)
            .setMessage(error.message ?: getString(R.string.unknown_error))
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun editSelectedPinyin() {
        val selection = selectionGestureController?.completedSelection() ?: return
        val start = selection.startUtf16
        val source = textBlockAdapter?.characterAt(start) ?: return
        val input = EditText(this).apply {
            setSingleLine(true)
            setText(textBlockAdapter?.pronunciationAt(start).orEmpty())
            setSelection(text.length)
        }
        AlertDialog.Builder(this)
            .setTitle("'$source' 임시 병음 수정")
            .setView(input)
            .setPositiveButton("적용") { _, _ ->
                preserveReaderAnchor {
                    textBlockAdapter?.setPinyinOverride(start, input.text.toString())
                }
                Log.i(PINYIN_UI_TAG, "override applied offset=$start")
            }
            .setNeutralButton("기본값") { _, _ ->
                preserveReaderAnchor { textBlockAdapter?.setPinyinOverride(start, null) }
                Log.i(PINYIN_UI_TAG, "override cleared offset=$start")
            }
            .setNegativeButton("취소", null)
            .show()
    }

    private fun preserveReaderAnchor(change: () -> Unit) {
        val anchor = captureReaderAnchor()
        change()
        restoreReaderAnchor(anchor)
    }

    private fun updateReadingProgress() {
        if (trackingReadingProgress || navigationInFlight || documentUtf16Length <= 0) return
        val anchor = captureReaderAnchor() ?: return
        val progress = ReadingProgress.fromOffset(anchor.globalUtf16, documentUtf16Length)
        readingProgressSeekBar.progress = progress
        updateReadingProgressLabel(progress, anchor.globalUtf16)
    }

    private fun updateReadingProgressLabel(
        progress: Int,
        chapterOffset: Int = ReadingProgress.toOffset(progress, documentUtf16Length),
    ) {
        readerFooterProgress = progress.coerceIn(0, ReadingProgress.MAX)
        val percent = readerFooterProgress / 10.0
        readingProgressView.text = getString(R.string.reading_progress, percent)
        readingProgressSeekBar.contentDescription = getString(R.string.reading_progress_description, percent)
        updateChapterProgressLabel(chapterOffset)
        updateReaderFooter()
    }

    private fun updateChapterProgressLabel(utf16Offset: Int) {
        if (!::chapterProgressView.isInitialized) return
        if (bookshelfHome.visibility == View.VISIBLE) {
            chapterProgressView.visibility = View.GONE
            return
        }
        val chapter = epubChapterProgress?.atOffset(utf16Offset)
        chapterProgressView.visibility = if (chapter == null) View.GONE else View.VISIBLE
        if (chapter != null) {
            chapterProgressView.text = getString(R.string.reader_chapter_progress,
                chapter.title, chapter.progressTenths / 10.0)
        }
    }

    private fun updateReaderFooter() {
        if (!::readerFooter.isInitialized) return
        val percent = readerFooterProgress / 10.0
        val label = batteryPercent?.let { battery ->
            getString(R.string.reader_footer_with_battery, percent, battery)
        } ?: getString(R.string.reader_footer_progress_only, percent)
        if (readerFooter.text != label) readerFooter.text = label
    }

    private fun navigateToUtf16(targetUtf16: Int, returnAnchor: ReaderAnchor, screenY: Int) {
        val adapter = textBlockAdapter ?: return
        if (documentUtf16Length <= 0) return
        val target = targetUtf16.coerceIn(0, documentUtf16Length - 1)
        val generation = ++navigationGeneration
        navigationInFlight = true
        readingProgressSeekBar.isEnabled = false
        previousLocationButton.isEnabled = false
        selectionGestureController?.cancelSelection()
        adapter.requestBlockContaining(target) { position ->
            if (isDestroyed || generation != navigationGeneration || !navigationInFlight) {
                return@requestBlockContaining
            }
            navigationInFlight = false
            previousNavigationAnchor = returnAnchor
            readingProgressSeekBar.isEnabled = documentUtf16Length > 1
            previousLocationButton.isEnabled = true
            readingProgressSeekBar.progress = ReadingProgress.fromOffset(target, documentUtf16Length)
            updateReadingProgressLabel(readingProgressSeekBar.progress, target)
            restoreReaderAnchor(ReaderAnchor(position, target, screenY))
            Log.i(
                NAVIGATION_TAG,
                "targetUtf16=$target block=$position returnUtf16=${returnAnchor.globalUtf16}",
            )
            reader.postDelayed(
                {
                    if (generation == navigationGeneration && !navigationInFlight) {
                        updateReadingProgress()
                        persistReadingPosition()
                    }
                },
                NAVIGATION_SETTLE_DELAY_MS,
            )
        }
        reader.postDelayed(
            {
                if (generation == navigationGeneration && navigationInFlight) {
                    navigationInFlight = false
                    readingProgressSeekBar.isEnabled = documentUtf16Length > 1
                    previousLocationButton.isEnabled = previousNavigationAnchor != null
                    updateReadingProgress()
                    Log.e(NAVIGATION_TAG, "navigation timed out targetUtf16=$target")
                }
            },
            NAVIGATION_TIMEOUT_MS,
        )
    }

    private fun captureReadingPosition(): ReadingPosition? {
        val documentSha256 = currentDocumentSha256 ?: return null
        val anchor = captureReaderAnchor() ?: return null
        val block = textBlockAdapter?.blockAtOrNull(anchor.position) ?: return null
        var local = (anchor.globalUtf16 - block.startUtf16).coerceIn(0, block.text.length)
        if (
            local in 1 until block.text.length &&
            Character.isLowSurrogate(block.text[local]) &&
            Character.isHighSurrogate(block.text[local - 1])
        ) {
            local--
        }
        var beforeStart = (local - ReadingPositionStore.MAX_QUOTE_UTF16).coerceAtLeast(0)
        if (beforeStart in 1 until block.text.length && Character.isLowSurrogate(block.text[beforeStart])) {
            beforeStart++
        }
        var afterEnd = (local + ReadingPositionStore.MAX_QUOTE_UTF16).coerceAtMost(block.text.length)
        if (
            afterEnd in 1 until block.text.length &&
            Character.isHighSurrogate(block.text[afterEnd - 1]) &&
            Character.isLowSurrogate(block.text[afterEnd])
        ) {
            afterEnd--
        }
        return ReadingPosition(
            documentSha256 = documentSha256,
            blockIndex = anchor.position,
            utf16Offset = block.startUtf16 + local,
            quoteBefore = block.text.substring(beforeStart, local),
            quoteAfter = block.text.substring(local, afterEnd),
        )
    }

    private fun persistReadingPosition() {
        // The reader is initialized behind the bookshelf on startup. Its temporary first
        // visible item is not a reading position and must not replace the saved anchor.
        if (!::bookshelfHome.isInitialized || bookshelfHome.visibility == View.VISIBLE) return
        val position = captureReadingPosition() ?: return
        positionExecutor.execute {
            runCatching {
                val store = readingPositionStore()
                val changed = store.load(position.documentSha256) != position
                if (changed) store.save(position)
                changed
            }
                .onSuccess { changed ->
                    if (changed) Log.i(
                        POSITION_TAG,
                        "saved document=${position.documentSha256} block=${position.blockIndex} " +
                            "utf16=${position.utf16Offset}",
                    )
                }
                .onFailure { error -> Log.e(POSITION_TAG, "position save failed", error) }
        }
    }

    private fun captureReaderAnchor(): ReaderAnchor? =
        retainedReaderAnchor ?: captureVisibleReaderAnchor()

    private fun captureVisibleReaderAnchor(): ReaderAnchor? {
        if (!::readerLayoutManager.isInitialized) return null
        val position = readerLayoutManager.findFirstVisibleItemPosition()
        if (position == RecyclerView.NO_POSITION) return null
        val view = readerLayoutManager.findViewByPosition(position) as? TextView ?: return null
        // A fully visible block can have reserved space above its first text line. Anchor the
        // actual text line so mode changes do not scroll that reserve (and ruby) out of view.
        val contentTop = view.top + view.totalPaddingTop
        val screenY = maxOf(reader.paddingTop, contentTop) + 1
        val localY = (screenY - view.top).toFloat()
        val adapter = textBlockAdapter ?: return null
        val global = adapter.globalUtf16OffsetFor(
            position,
            view,
            (view.totalPaddingLeft + 1).toFloat(),
            localY,
        ) ?: return null
        return ReaderAnchor(position, global, screenY)
    }

    private fun restoreReaderAnchor(anchor: ReaderAnchor?) {
        if (anchor == null) return
        // Reflow can place the requested character in the middle of a new line. Keep its
        // original offset for progress and persistence until the reader actually moves.
        retainedReaderAnchor = anchor
        val generation = ++anchorRestoreGeneration
        restoreReaderAnchor(anchor, generation, remainingPasses = 2, remainingAttempts = 6)
        reader.postDelayed(
            {
                if (!isDestroyed && generation == anchorRestoreGeneration) {
                    restoreReaderAnchor(anchor, generation, remainingPasses = 0, remainingAttempts = 2)
                }
            },
            FINAL_ANCHOR_RESTORE_DELAY_MS,
        )
    }

    private fun restoreReaderAnchor(
        anchor: ReaderAnchor,
        generation: Long,
        remainingPasses: Int,
        remainingAttempts: Int,
    ) {
        reader.postOnAnimation {
            if (isDestroyed || generation != anchorRestoreGeneration) return@postOnAnimation
            val view = readerLayoutManager.findViewByPosition(anchor.position) as? TextView
            val layout = view?.layout
            if (view == null || layout == null) {
                readerLayoutManager.scrollToPositionWithOffset(anchor.position, 0)
                if (remainingAttempts > 0) {
                    restoreReaderAnchor(
                        anchor,
                        generation,
                        remainingPasses,
                        remainingAttempts - 1,
                    )
                }
                return@postOnAnimation
            }
            val adapter = textBlockAdapter ?: return@postOnAnimation
            val block = adapter.blockAtOrNull(anchor.position)
            if (block == null) {
                adapter.requestBlockContaining(anchor.globalUtf16) { loaded ->
                    if (loaded == anchor.position && generation == anchorRestoreGeneration) {
                        restoreReaderAnchor(anchor, generation, remainingPasses, remainingAttempts)
                    }
                }
                return@postOnAnimation
            }
            val local = (anchor.globalUtf16 - block.startUtf16).coerceIn(0, block.text.length)
            val line = layout.getLineForOffset(local)
            val sourceLineTop = view.totalPaddingTop + layout.getLineTop(line)
            readerLayoutManager.scrollToPositionWithOffset(
                anchor.position,
                anchor.screenY - sourceLineTop,
            )
            if (remainingPasses > 0) {
                restoreReaderAnchor(
                    anchor,
                    generation,
                    remainingPasses - 1,
                    remainingAttempts,
                )
            } else if (BuildConfig.DEBUG) {
                reader.postOnAnimation {
                    val actual = captureVisibleReaderAnchor()
                    val actualView = actual?.let {
                        readerLayoutManager.findViewByPosition(it.position) as? TextView
                    }
                    val actualBlock = actual?.let { textBlockAdapter?.blockAt(it.position) }
                    val actualLayout = actualView?.layout
                    val actualLocal = if (actual != null && actualBlock != null) {
                        (actual.globalUtf16 - actualBlock.startUtf16).coerceIn(0, actualBlock.text.length)
                    } else {
                        null
                    }
                    val actualLine = if (actualLocal != null) actualLayout?.getLineForOffset(actualLocal) else null
                    val lineStart = if (actualLine != null && actualBlock != null && actualLayout != null) {
                        actualBlock.startUtf16 + actualLayout.getLineStart(actualLine)
                    } else {
                        null
                    }
                    val lineEnd = if (actualLine != null && actualBlock != null && actualLayout != null) {
                        actualBlock.startUtf16 + actualLayout.getLineEnd(actualLine)
                    } else {
                        null
                    }
                    val visibleLineStarts = if (actualBlock != null && actualLayout != null) {
                        (0 until minOf(actualLayout.lineCount, 12)).joinToString(",") { lineIndex ->
                            (actualBlock.startUtf16 + actualLayout.getLineStart(lineIndex)).toString()
                        }
                    } else {
                        ""
                    }
                    Log.i(
                        PINYIN_UI_TAG,
                        "anchor requested=${anchor.globalUtf16} topLine=$lineStart..$lineEnd " +
                            "contains=${lineStart != null && lineEnd != null && anchor.globalUtf16 in lineStart..lineEnd} " +
                            "position=${anchor.position} lineStarts=$visibleLineStarts",
                    )
                }
            }
        }
    }

    private fun reportPinyinProbe() {
        runCatching {
            val loadStarted = SystemClock.elapsedRealtimeNanos()
            val table = assets.open(UnihanPinyinTable.ASSET_PATH).use(UnihanPinyinTable::load)
            val loadNanos = SystemClock.elapsedRealtimeNanos() - loadStarted
            val convertStarted = SystemClock.elapsedRealtimeNanos()
            val readings = UnihanPinyinAdapter(table).convert("银行行长 A中🙂𠀀𠮷")
            val convertNanos = SystemClock.elapsedRealtimeNanos() - convertStarted
            Log.i(
                PINYIN_PROBE_TAG,
                "entries=${table.entryCount} loadMs=${loadNanos / 1_000_000.0} " +
                    "convertUs=${convertNanos / 1_000.0} tokens=${readings.size} " +
                    "mapped=${readings.count { it.pronunciation != null }}",
            )
        }.onFailure { error ->
            Log.e(PINYIN_PROBE_TAG, "pinyin probe failed", error)
        }
    }

    private fun reportRendererProbe(adapter: TextBlockAdapter, renderer: BlockRenderer) {
        val position = readerLayoutManager.findFirstVisibleItemPosition()
        val child = readerLayoutManager.findViewByPosition(position) ?: return
        val block = adapter.blockAt(position)
        adapter.hitSamples(child).forEach { sample ->
            Log.i(
                PROBE_TAG,
                "hit renderer=${renderer.launchValue} block=$position line=${sample.line} " +
                    "x=${sample.horizontalFraction} local=${sample.utf16Offset} " +
                    "global=${block.startUtf16 + sample.utf16Offset}",
            )
        }
        val node = child.createAccessibilityNodeInfo()
        val actions = node.actionList.joinToString(separator = ",") { action ->
            action.label?.toString() ?: action.id.toString()
        }
        Log.i(
            PROBE_TAG,
            "accessibility renderer=${renderer.launchValue} class=${node.className} " +
                "text=${node.text != null} description=${node.contentDescription != null} " +
                "granularities=${node.movementGranularities} actions=$actions",
        )
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(STATE_READER_CHROME_VISIBLE, readerChromeVisible)
        pendingCoverBookId?.let { outState.putString(STATE_PENDING_COVER_BOOK_ID, it) }
        outState.putBoolean(STATE_BOOKSHELF_VISIBLE, bookshelfHome.visibility == View.VISIBLE)
        outState.putString(STATE_BOOKSHELF_QUERY, bookshelfSearch.text.toString())
        outState.putInt(STATE_BOOKSHELF_SORT, bookshelfSort.selectedItemPosition)
        if (::reader.isInitialized && ::readerLayoutManager.isInitialized) {
            val position = readerLayoutManager.findFirstVisibleItemPosition()
            if (position != RecyclerView.NO_POSITION) {
                val firstVisible = readerLayoutManager.findViewByPosition(position)
                outState.putInt(STATE_FIRST_VISIBLE_POSITION, position)
                outState.putInt(STATE_READER_WIDTH, reader.width)
                outState.putInt(
                    STATE_FIRST_VISIBLE_OFFSET,
                    (firstVisible?.top ?: reader.paddingTop) - reader.paddingTop,
                )
            }
        }
        selectionGestureController?.completedSelection()?.let { selection ->
            outState.putInt(STATE_SELECTION_START, selection.startUtf16)
            outState.putInt(STATE_SELECTION_END, selection.endUtf16)
        }
        captureReaderAnchor()?.let { anchor ->
            outState.putInt(STATE_READER_ANCHOR_UTF16, anchor.globalUtf16)
            outState.putInt(STATE_READER_ANCHOR_SCREEN_Y, anchor.screenY)
        }
        previousNavigationAnchor?.let { anchor ->
            outState.putInt(STATE_PREVIOUS_NAVIGATION_POSITION, anchor.position)
            outState.putInt(STATE_PREVIOUS_NAVIGATION_UTF16, anchor.globalUtf16)
            outState.putInt(STATE_PREVIOUS_NAVIGATION_SCREEN_Y, anchor.screenY)
        }
        outState.putString(STATE_PINYIN_MODE, pinyinMode.name)
        textBlockAdapter?.pinyinOverrides()?.toSortedMap()?.let { overrides ->
            outState.putIntArray(STATE_PINYIN_OVERRIDE_OFFSETS, overrides.keys.toIntArray())
            outState.putStringArray(STATE_PINYIN_OVERRIDE_VALUES, overrides.values.toTypedArray())
        }
        super.onSaveInstanceState(outState)
    }

    private fun updateReaderBackHandling() {
        if (Build.VERSION.SDK_INT < 33) return
        if (bookshelfHome.visibility == View.VISIBLE) {
            readerBackCallback?.let(onBackInvokedDispatcher::unregisterOnBackInvokedCallback)
            readerBackCallback = null
        } else if (readerBackCallback == null) {
            val callback = OnBackInvokedCallback {
                returnToBookshelfOrCancelSelection()
            }
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                callback,
            )
            readerBackCallback = callback
        }
    }

    private fun returnToBookshelfOrCancelSelection() {
        if (selectionControls.visibility == View.VISIBLE) selectionGestureController?.cancelSelection()
        else showBookshelf()
    }

    private fun readingTimeStore(): ReadingTimeStore = ReadingTimeStore(File(filesDir, "reading-time"))

    private fun persistReadingTimeSnapshot() {
        val snapshot = readingTimeLedger?.snapshot() ?: return
        backupExecutor.execute {
            runCatching { readingTimeStore().save(snapshot) }
                .onSuccess { readingTimeSaveError = null }
                .onFailure { error ->
                    readingTimeSaveError = error
                    Log.e(READING_TIME_TAG, "reading time save failed", error)
                }
        }
    }

    private fun checkpointReadingTime() {
        val changed = readingTimeLedger?.checkpoint(
            SystemClock.elapsedRealtime(), System.currentTimeMillis(), ZoneId.systemDefault(),
        ) ?: false
        if (changed) persistReadingTimeSnapshot()
    }

    private fun syncReadingTimer() {
        val requestedBook = currentDocumentSha256?.takeIf {
            readingTimeLedger != null && readingTimeResumed && readingTimeWindowFocused &&
                readingTimeScreenOn && getSystemService(PowerManager::class.java).isInteractive &&
                ::reader.isInitialized && reader.visibility == View.VISIBLE &&
                ::bookshelfHome.isInitialized && bookshelfHome.visibility != View.VISIBLE &&
                !backupOperationInProgress && !restoreInProgress
        }
        if (requestedBook == readingTimeActiveBook) return
        readingTimeHandler.removeCallbacks(readingTimeTick)
        if (readingTimeActiveBook != null) {
            if (readingTimeLedger?.stop(
                    SystemClock.elapsedRealtime(), System.currentTimeMillis(), ZoneId.systemDefault(),
                ) == true
            ) persistReadingTimeSnapshot()
        }
        readingTimeActiveBook = requestedBook
        if (requestedBook != null) {
            readingTimeLedger?.start(
                requestedBook, SystemClock.elapsedRealtime(), System.currentTimeMillis(), ZoneId.systemDefault(),
            )
            readingTimeHandler.postDelayed(readingTimeTick, READING_TIME_TICK_MS)
        }
    }

    private fun showReadingTime() {
        if (readingTimeLoadError != null) {
            AlertDialog.Builder(this).setTitle(R.string.reading_time)
                .setMessage(R.string.reading_time_load_failed)
                .setPositiveButton(android.R.string.ok, null).show()
            return
        }
        val ledger = readingTimeLedger
        if (ledger == null) {
            Toast.makeText(this, R.string.reading_time_loading, Toast.LENGTH_SHORT).show()
            return
        }
        checkpointReadingTime()
        val totals = ledger.snapshot()
        val today = LocalDate.now().toEpochDay()
        backupExecutor.execute {
            val names = runCatching { bookCatalogStore().load()?.books.orEmpty() }
                .getOrDefault(emptyList()).associate { it.bookId to it.displayName }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                val byBook = totals.entries.groupBy { it.key.bookId }
                val message = buildString {
                    append(getString(R.string.reading_time_summary,
                        formatReadingDuration(totals.filterKeys { it.epochDay == today }.values.sum()),
                        formatReadingDuration(totals.values.sum())))
                    byBook.entries.sortedByDescending { (_, entries) -> entries.sumOf { it.value } }
                        .forEach { (bookId, entries) ->
                            append("\n\n")
                            append(names[bookId] ?: bookId.take(12))
                            append("\n")
                            append(getString(R.string.reading_time_book,
                                formatReadingDuration(entries.filter { it.key.epochDay == today }.sumOf { it.value }),
                                formatReadingDuration(entries.sumOf { it.value })))
                        }
                    if (byBook.isEmpty()) append("\n\n${getString(R.string.reading_time_empty)}")
                    if (readingTimeSaveError != null) append("\n\n${getString(R.string.reading_time_save_failed)}")
                }
                AlertDialog.Builder(this).setTitle(R.string.reading_time).setMessage(message)
                    .setPositiveButton(android.R.string.ok, null).show()
            }
        }
    }

    private fun formatReadingDuration(millis: Long): String {
        val seconds = millis / 1_000
        val hours = seconds / 3_600
        val minutes = (seconds % 3_600) / 60
        val remainder = seconds % 60
        return when {
            hours > 0 -> getString(R.string.reading_time_hours_minutes, hours, minutes)
            minutes > 0 -> getString(R.string.reading_time_minutes_seconds, minutes, remainder)
            else -> getString(R.string.reading_time_seconds, remainder)
        }
    }

    override fun onResume() {
        super.onResume()
        readingTimeResumed = true
        syncReadingTimer()
    }

    override fun onPause() {
        readingTimeResumed = false
        syncReadingTimer()
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        readingTimeWindowFocused = hasFocus
        syncReadingTimer()
    }

    override fun onStop() {
        if (::reader.isInitialized) reader.removeCallbacks(pagePositionSave)
        if (!restoreInProgress) persistReadingPosition()
        super.onStop()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val direction = when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> -1
            KeyEvent.KEYCODE_VOLUME_DOWN -> 1
            else -> return super.dispatchKeyEvent(event)
        }
        if (!volumeKeysTurnPages || !::reader.isInitialized || !reader.isShown ||
            !::bookshelfHome.isInitialized || bookshelfHome.visibility == View.VISIBLE
        ) return super.dispatchKeyEvent(event)
        return when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                if (event.repeatCount == 0) pageReader(direction)
                true
            }
            KeyEvent.ACTION_UP -> true
            else -> super.dispatchKeyEvent(event)
        }
    }

    @SuppressLint("GestureBackNavigation") // API 33+ uses OnBackInvokedCallback above.
    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onBackPressed() {
        if (bookshelfHome.visibility == View.VISIBLE) {
            super.onBackPressed()
        } else {
            returnToBookshelfOrCancelSelection()
        }
    }

    override fun onDestroy() {
        syncGeneration++
        cancelDeepSeekChapter()
        if (::reader.isInitialized) reader.removeCallbacks(pagePositionSave)
        readingTimeHandler.removeCallbacks(readingTimeTick)
        if (screenReceiverRegistered) unregisterReceiver(screenReceiver)
        if (batteryReceiverRegistered) unregisterReceiver(batteryReceiver)
        if (Build.VERSION.SDK_INT >= 33) {
            readerBackCallback?.let(onBackInvokedDispatcher::unregisterOnBackInvokedCallback)
            readerBackCallback = null
        }
        cancelDictionaryLookup()
        cancelActiveSearch()
        activeImportCancellation?.cancel()
        activeImportCancellation = null
        folderCancellation?.cancel()
        folderCancellation = null
        folderOperationDialog?.dismiss()
        folderOperationDialog = null
        pendingImport?.close()
        pendingImport = null
        pendingRestoreFile?.delete()
        pendingRestoreFile = null
        backupOperationDialog?.dismiss()
        backupOperationDialog = null
        selectionGestureController?.dispose()
        if (::reader.isInitialized) reader.removeOnScrollListener(pinyinScrollListener)
        pinyinCoordinator?.close()
        textBlockAdapter?.close()
        blockExecutor.shutdownNow()
        pinyinExecutor.shutdownNow()
        positionExecutor.shutdown()
        backupExecutor.shutdown()
        dictionaryExecutor.shutdownNow()
        syncExecutor.shutdown()
        super.onDestroy()
    }

    private val Int.dp: Int
        get() = (this * resources.displayMetrics.density).toInt()

    @Suppress("DEPRECATION")
    private fun WindowInsets.systemBarInsets(): Rect =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bars = getInsets(WindowInsets.Type.systemBars())
            Rect(bars.left, bars.top, bars.right, bars.bottom)
        } else {
            Rect(
                systemWindowInsetLeft,
                systemWindowInsetTop,
                systemWindowInsetRight,
                systemWindowInsetBottom,
            )
        }

    private fun restoredSelection(savedInstanceState: Bundle?, textLength: Int): SelectionRange? {
        if (savedInstanceState == null || !savedInstanceState.containsKey(STATE_SELECTION_START)) return null
        val start = savedInstanceState.getInt(STATE_SELECTION_START)
        val end = savedInstanceState.getInt(STATE_SELECTION_END)
        return if (start >= 0 && end > start && end <= textLength) {
            SelectionRange(start, end)
        } else {
            null
        }
    }

    private fun restoredPinyinOverrides(savedInstanceState: Bundle?): Map<Int, String> {
        val offsets = savedInstanceState?.getIntArray(STATE_PINYIN_OVERRIDE_OFFSETS) ?: return emptyMap()
        val values = savedInstanceState.getStringArray(STATE_PINYIN_OVERRIDE_VALUES) ?: return emptyMap()
        if (offsets.size != values.size) return emptyMap()
        return offsets.indices.associate { index -> offsets[index] to values[index] }
    }

    private companion object {
        const val READING_TIME_TICK_MS = 15_000L
        const val READER_CHROME_ANIMATION_MS = 110L
        const val PAGE_TURN_ANIMATION_MS = 140L
        const val MAX_BLOCK_UTF16 = 160
        const val MAX_TRANSLATION_SELECTION_UTF16 = AzureTranslationProvider.MAX_REQUEST_CHARACTERS * 2
        const val REQUEST_OPEN_TXT = 1001
        const val REQUEST_CREATE_BACKUP = 1002
        const val REQUEST_OPEN_BACKUP = 1003
        const val REQUEST_OPEN_FOLDER = 1004
        const val REQUEST_OPEN_EPUB = 1005
        const val REQUEST_OPEN_COVER = 1006
        const val REQUEST_OPEN_FONT = 1007
        const val MAX_COVER_BYTES = 10L * 1024L * 1024L
        const val MAX_COVER_DIMENSION = 10_000
        const val STATE_FIRST_VISIBLE_POSITION = "reader.firstVisiblePosition"
        const val STATE_READER_CHROME_VISIBLE = "reader.chromeVisible"
        const val STATE_PENDING_COVER_BOOK_ID = "bookshelf.pendingCoverBookId"
        const val STATE_BOOKSHELF_VISIBLE = "bookshelf.visible"
        const val STATE_BOOKSHELF_QUERY = "bookshelf.query"
        const val STATE_BOOKSHELF_SORT = "bookshelf.sort"
        const val STATE_FIRST_VISIBLE_OFFSET = "reader.firstVisibleOffset"
        const val STATE_READER_WIDTH = "reader.width"
        const val STATE_READER_ANCHOR_UTF16 = "reader.anchorUtf16"
        const val STATE_READER_ANCHOR_SCREEN_Y = "reader.anchorScreenY"
        const val STATE_PREVIOUS_NAVIGATION_POSITION = "reader.previousNavigationPosition"
        const val STATE_PREVIOUS_NAVIGATION_UTF16 = "reader.previousNavigationUtf16"
        const val STATE_PREVIOUS_NAVIGATION_SCREEN_Y = "reader.previousNavigationScreenY"
        const val STATE_SELECTION_START = "selection.start"
        const val STATE_SELECTION_END = "selection.end"
        const val STATE_PINYIN_MODE = "pinyin.mode"
        const val STATE_PINYIN_OVERRIDE_OFFSETS = "pinyin.overrideOffsets"
        const val STATE_PINYIN_OVERRIDE_VALUES = "pinyin.overrideValues"
        const val EXTRA_RENDERER = "renderer"
        const val EXTRA_OPEN_READER = "open_reader"
        const val EXTRA_PROBE = "probe_renderer"
        const val PROBE_TAG = "WorldViewerProbe"
        const val EXTRA_PINYIN_PROBE = "probe_pinyin"
        const val PINYIN_PROBE_TAG = "WorldViewerPinyin"
        const val PINYIN_UI_TAG = "WorldViewerPinyinUI"
        const val EXTRA_SELECTION_DELAY = "selection_delay"
        const val IMPORT_TAG = "WorldViewerImport"
        const val RESTORE_TAG = "WorldViewerRestore"
        const val CATALOG_TAG = "WorldViewerCatalog"
        const val STYLE_TAG = "WorldViewerStyle"
        const val READING_TIME_TAG = "WorldViewerReadingTime"
        const val CHAPTER_TAG = "WorldViewerChapter"
        const val SEARCH_TAG = "WorldViewerSearch"
        const val MEANING_TAG = "WorldViewerMeaning"
        const val ANNOTATION_TAG = "WorldViewerAnnotation"
        const val POSITION_TAG = "WorldViewerPosition"
        const val NAVIGATION_TAG = "WorldViewerNavigation"
        const val BLOCK_SOURCE_TAG = "WorldViewerBlocks"
        const val TEXT_INDEX_DIRECTORY = "text-index"
        const val BACKUP_COPY_BUFFER_SIZE = 64 * 1024
        const val MAX_BACKUP_ARCHIVE_BYTES = 21L * 1024 * 1024 * 1024
        const val TEMPORARY_SPACE_MARGIN_BYTES = 8L * 1024 * 1024
        const val SELECTION_BUTTONS_PER_ROW = 4
        const val DEFAULT_SELECTION_DELAY = 350
        const val FINAL_ANCHOR_RESTORE_DELAY_MS = 350L
        const val NAVIGATION_SETTLE_DELAY_MS = 450L
        const val NAVIGATION_TIMEOUT_MS = 3_000L
        const val STYLE_FONT_MIN = 15
        const val STYLE_FONT_MAX = 30
        const val STYLE_LINE_MIN = 100
        const val STYLE_LINE_MAX = 180
        const val DICTIONARY_PREFERENCES = "dictionary"
        const val MYMEMORY_CONSENT = "mymemory_consent"
        const val MYMEMORY_URL = "https://mymemory.translated.net/"
        const val AZURE_TRANSLATOR_URL = "https://azure.microsoft.com/products/ai-services/ai-translator/"
        const val AZURE_PORTAL_URL = "https://portal.azure.com/"
        val SELECTION_DELAYS = setOf(250, 350, 450)
        val STORED_NAME = Regex("[0-9a-f]{64}\\.original")
    }

    private data class ReaderAnchor(
        val position: Int,
        val globalUtf16: Int,
        val screenY: Int,
    )

    private data class PreparedRecentDocument(
        val metadata: ImportMetadata,
        val indexReader: StreamingTextIndex.Reader,
        val initialBlocks: Map<Int, TextBlock>,
        val utf16Length: Int,
        val savedPosition: ReadingPosition?,
        val restoredAnchorPosition: Int?,
        val epubChapters: List<EpubChapter>,
    )

    private data class BookshelfSnapshot(
        val catalog: BookCatalog,
        val progressTenths: Map<String, Int>,
    )

    private data class MeaningTarget(
        val sourceText: String,
        val documentSha256: String?,
        val startUtf16: Int,
        val endUtf16: Int,
        val selectionVersion: Long,
    ) {
        fun canSaveMeaning(): Boolean = sourceText.length <= UserMeaningStore.MAX_SOURCE_UTF16

        fun query() = MeaningQuery(sourceText, documentSha256, startUtf16, endUtf16)
    }

    private data class AnnotationTarget(
        val documentSha256: String,
        val range: SelectionRange,
        val selectedText: String,
    )
}
