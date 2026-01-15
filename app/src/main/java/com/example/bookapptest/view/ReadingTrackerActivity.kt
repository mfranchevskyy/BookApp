package com.example.bookapptest.view

import android.app.Dialog
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.bookapptest.R
import com.example.bookapptest.controller.NoteController
import com.example.bookapptest.controller.ReadingSessionController
import com.example.bookapptest.model.Note
import com.example.bookapptest.model.ReadingSession
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReadingTrackerActivity : AppCompatActivity() {

    private lateinit var backButton: ImageView
    private lateinit var bookThumbnail: ImageView
    private lateinit var progressBar: ProgressBar
    private lateinit var progressText: TextView
    private lateinit var remainingTimeText: TextView
    private lateinit var startStopButton: Button
    private lateinit var sessionList: LinearLayout
    private lateinit var readingClock: TextView
    private lateinit var notepadButton: ImageButton
    private lateinit var hourglassButton: ImageButton
    private lateinit var notesInput: EditText
    private lateinit var readingSessionsHeader: TextView

    private val noteController = NoteController()
    private var isSavingNote = false

    private var isTracking = false
    private var sessionStartTime: Long = 0L
    private var totalElapsedTime: Long = 0L
    private var sessionStartPage: Int = 0
    private var sessionEndPage: Int = 0

    private val handler = Handler(Looper.getMainLooper())
    private val updateClockRunnable = object : Runnable {
        override fun run() {
            if (isTracking) {
                val elapsedMillis = totalElapsedTime + (SystemClock.elapsedRealtime() - sessionStartTime)
                val elapsedSeconds = elapsedMillis / 1000
                val hours = elapsedSeconds / 3600
                val minutes = (elapsedSeconds % 3600) / 60
                val seconds = elapsedSeconds % 60
                readingClock.text = String.format("%02d:%02d:%02d", hours, minutes, seconds)
                handler.postDelayed(this, 1000)
            }
        }
    }

    private lateinit var bookTitle: String
    private var bookThumbnailUrl: String? = null
    private var bookPageCount: Int = 0
    private var bookProgressPages: Int = 0
    private lateinit var collectionKey: String

    private val readingSessionController = ReadingSessionController()
    private val memorySessions = mutableMapOf<String, MutableList<ReadingSession>>()

    private val debounceHandler = Handler(Looper.getMainLooper())
    private var saveRunnable: Runnable? = null

    private lateinit var ratingSlider: SeekBar
    private lateinit var ratingDisplay: TextView
    private var bookRating: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_reading_tracker)

        // Initialize views first
        initializeViews()

        // Retrieve collectionKey and book details from Intent
        collectionKey = intent.getStringExtra("collectionKey") ?: run {
            showErrorAndFinish("Collection key missing")
            return
        }

        bookTitle = intent.getStringExtra("bookTitle") ?: run {
            showErrorAndFinish("Book title missing")
            return
        }
        bookThumbnailUrl = intent.getStringExtra("bookThumbnailUrl")
        bookPageCount = intent.getIntExtra("bookPageCount", 0)
        bookProgressPages = intent.getIntExtra("bookProgressPages", 0)

        // Set up buttons
        hourglassButton.setOnClickListener {
            sessionList.visibility = View.VISIBLE
            notesInput.visibility = View.GONE
            readingSessionsHeader.text = "Reading Sessions"

            // Update button states
            hourglassButton.isSelected = true
            notepadButton.isSelected = false
        }

        notepadButton.setOnClickListener {
            sessionList.visibility = View.GONE
            notesInput.visibility = View.VISIBLE
            readingSessionsHeader.text = "Notes"

            // Load the note
            noteController.loadNote(collectionKey, bookTitle) { note ->
                notesInput.setText(note?.text ?: "")
            }

            // Update button states
            hourglassButton.isSelected = false
            notepadButton.isSelected = true
        }

        // Add text change listener to notesInput
        notesInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                saveRunnable?.let { debounceHandler.removeCallbacks(it) }
                saveRunnable = Runnable {
                    saveNoteToFirebase(s.toString())
                }
                debounceHandler.postDelayed(saveRunnable!!, 500)
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        // Simulate the hourglass button being pressed on start
        hourglassButton.performClick()

        setupBookDetails()
        loadSessionsFromFirebase()

        startStopButton.setOnClickListener {
            if (isTracking) {
                showEndPageDialog()
            } else {
                showStartPageDialog()
            }
        }
    }

    private fun initializeViews() {
        backButton = findViewById(R.id.backBtn)
        bookThumbnail = findViewById(R.id.bookThumbnail)
        progressBar = findViewById(R.id.progressBar)
        progressText = findViewById(R.id.progressText)
        remainingTimeText = findViewById(R.id.remainingTimeText)
        startStopButton = findViewById(R.id.startStopButton)
        sessionList = findViewById(R.id.sessionList)
        readingClock = findViewById(R.id.readingClock)
        notepadButton = findViewById(R.id.notepadButton)
        hourglassButton = findViewById(R.id.hourglassButton)
        readingSessionsHeader = findViewById(R.id.readingSessionsHeader)
        notesInput = findViewById(R.id.notesInput)
        ratingSlider = findViewById(R.id.ratingSlider)
        ratingDisplay = findViewById(R.id.ratingDisplay)

        readingClock.visibility = View.GONE

        backButton.setOnClickListener { finish() }

        ratingSlider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                bookRating = progress
                updateRatingDisplay()
                saveRatingToFirebase(progress)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
    }

    private fun setupBookDetails() {
        val highQualityThumbnailUrl = bookThumbnailUrl?.replace("zoom=1", "zoom=0")
        if (!highQualityThumbnailUrl.isNullOrEmpty()) {
            Glide.with(this)
                .load(highQualityThumbnailUrl.replace("http://", "https://"))
                .placeholder(R.drawable.ic_image_placeholder)
                .error(R.drawable.ic_image_placeholder)
                .into(bookThumbnail)
        } else {
            bookThumbnail.setImageResource(R.drawable.ic_image_placeholder)
        }
    }

    private fun showStartPageDialog() {
        val lastSession = memorySessions[bookTitle]?.maxByOrNull { it.timestamp } // Fetch latest session
        val defaultStartPage = lastSession?.endPage ?: 1 // Default to 1 if no sessions exist

        val dialogView = layoutInflater.inflate(R.layout.dialog_page_input, null)
        val dialog = Dialog(this, R.style.Theme_MyApp_Dialog)
        dialog.setContentView(dialogView)

        val pageInput = dialogView.findViewById<EditText>(R.id.pageInputEt)
        val cancelBtn = dialogView.findViewById<Button>(R.id.cancelBtn)
        val confirmBtn = dialogView.findViewById<Button>(R.id.confirmBtn)

        pageInput.setText(defaultStartPage.toString()) // Prepopulate the input

        cancelBtn.setOnClickListener { dialog.dismiss() }
        confirmBtn.setOnClickListener {
            val startPage = pageInput.text.toString().toIntOrNull()
            if (startPage != null && startPage in 1..bookPageCount) {
                sessionStartPage = startPage
                startReadingSession()
                dialog.dismiss()
            } else {
                Toast.makeText(this, "Invalid page number!", Toast.LENGTH_SHORT).show()
            }
        }
        dialog.show()
    }

    private fun showEndPageDialog() {
        // Pause timer temporarily
        stopTimer()

        val dialogView = layoutInflater.inflate(R.layout.dialog_page_input, null)
        val dialog = Dialog(this, R.style.Theme_MyApp_Dialog)
        dialog.setContentView(dialogView)

        val pageInput = dialogView.findViewById<EditText>(R.id.pageInputEt)
        val cancelBtn = dialogView.findViewById<Button>(R.id.cancelBtn)
        val confirmBtn = dialogView.findViewById<Button>(R.id.confirmBtn)

        cancelBtn.setOnClickListener {
            // Resume timer if the dialog is canceled
            resumeTimer()
            dialog.dismiss()
        }

        confirmBtn.setOnClickListener {
            val endPage = pageInput.text.toString().toIntOrNull()
            if (endPage != null && endPage in sessionStartPage..bookPageCount) {
                sessionEndPage = endPage
                finalizeSession() // Finalize the session if the end page is valid
                dialog.dismiss()
            } else {
                Toast.makeText(this, "Invalid page number!", Toast.LENGTH_SHORT).show()
            }
        }

        dialog.setCancelable(true)
        dialog.show()
    }

    private fun stopTimer() {
        if (isTracking) {
            totalElapsedTime += SystemClock.elapsedRealtime() - sessionStartTime
            sessionStartTime = 0L
            handler.removeCallbacks(updateClockRunnable)
            isTracking = false
        }
    }

    private fun resumeTimer() {
        if (!isTracking) {
            sessionStartTime = SystemClock.elapsedRealtime()
            handler.post(updateClockRunnable)
            isTracking = true
        }
    }

    private fun startReadingSession() {
        isTracking = true
        sessionStartTime = SystemClock.elapsedRealtime()
        startStopButton.text = "Stop"
        readingClock.visibility = View.VISIBLE
        handler.post(updateClockRunnable)
    }

    private fun finalizeSession() {
        stopTimer()

        val session = ReadingSession.createSession(
            startPage = sessionStartPage,
            endPage = sessionEndPage,
            durationMillis = totalElapsedTime,
            date = getCurrentDate()
        )

        // Update progressPages
        bookProgressPages = sessionEndPage

        // Save the updated progressPages to Firebase
        saveProgressToFirebase()

        readingSessionController.addReadingSessionToMemory(
            bookTitle = bookTitle,
            durationMillis = totalElapsedTime,
            startPage = sessionStartPage,
            endPage = sessionEndPage,
            memorySessions = memorySessions
        )

        readingSessionController.saveReadingSessionToFirebase(
            collectionKey = collectionKey,
            bookTitle = bookTitle,
            session = session
        ) { success, error ->
            if (success) {
                Toast.makeText(this, "Session saved!", Toast.LENGTH_SHORT).show()
                updateSessionList()
            } else {
                Toast.makeText(this, "Error saving session: $error", Toast.LENGTH_SHORT).show()
            }
        }

        resetSessionVariables()
        updateProgressUI()
    }

    private fun resetSessionVariables() {
        totalElapsedTime = 0L
        sessionStartTime = 0L
        startStopButton.text = "Start"
        readingClock.visibility = View.GONE
    }

    private fun updateSessionList() {
        sessionList.removeAllViews()

        // Ensure the memory list is explicitly reversed for consistent ordering
        val sessions = memorySessions[bookTitle]?.sortedByDescending { it.timestamp } ?: emptyList()

        if (sessions.isNotEmpty()) {
            val avgSpeed = ReadingSession.calculateAverageSpeed(sessions)
            val lowerBound = avgSpeed * 0.95
            val upperBound = avgSpeed * 1.05

            sessions.forEach { session ->
                val sessionView = layoutInflater.inflate(R.layout.item_reading_session, null)

                val dateText = sessionView.findViewById<TextView>(R.id.dateText)
                val pagesReadText = sessionView.findViewById<TextView>(R.id.pagesReadText)
                val percentageText = sessionView.findViewById<TextView>(R.id.percentageText)
                val sessionTimeText = sessionView.findViewById<TextView>(R.id.sessionTimeText)
                val speedGraph = sessionView.findViewById<ImageView>(R.id.speedGraph)
                val speedText = sessionView.findViewById<TextView>(R.id.speedText)

                // Calculate session-specific progress percentage
                val sessionPercentage = ReadingSession.calculateSessionProgressPercentage(
                    session.pagesRead,
                    bookPageCount
                )

                dateText.text = session.date
                pagesReadText.text = "${session.pagesRead} pages"
                percentageText.text = "%.2f%%".format(sessionPercentage) // Display percentage with two decimals
                sessionTimeText.text = formatDurationToReadable(session.durationMillis)
                speedText.text = "${session.readingSpeed} pages/hour"

                speedGraph.setImageResource(
                    when {
                        session.readingSpeed.toDouble() > upperBound -> R.drawable.speed_graph_up
                        session.readingSpeed.toDouble() in lowerBound..upperBound -> R.drawable.speed_graph_flat
                        else -> R.drawable.speed_graph_down
                    }
                )

                // Rotate the graph based on the speed range
                speedGraph.rotation = when {
                    session.readingSpeed.toDouble() > upperBound -> -10f // Green: Up
                    session.readingSpeed.toDouble() in lowerBound..upperBound -> 0f // Yellow: Flat
                    else -> 10f // Red: Down
                }

                // Add session view to the layout
                sessionList.addView(sessionView)
            }
        } else {
            // Placeholder when no sessions exist
            sessionList.addView(TextView(this).apply {
                text = "No reading sessions yet."
                textSize = 16f
                setTextColor(resources.getColor(R.color.text_secondary, theme))
                textAlignment = View.TEXT_ALIGNMENT_CENTER
            })
        }
    }

    private fun loadSessionsFromFirebase() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val bookRef = FirebaseDatabase.getInstance()
            .getReference("Users/$uid/Collections/$collectionKey/${bookTitle.replaceInvalidFirebaseChars()}")

        // Fetch progressPages
        bookRef.child("progressPages").get()
            .addOnSuccessListener { snapshot ->
                val savedProgressPages = snapshot.getValue(Int::class.java)
                if (savedProgressPages != null) {
                    bookProgressPages = savedProgressPages
                    updateProgressUI() // Update progress after loading progressPages
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to load progress.", Toast.LENGTH_SHORT).show()
            }

        // Fetch readingSessions
        bookRef.child("readingSessions").get()
            .addOnSuccessListener { snapshot ->
                val sessionsList = snapshot.children.mapNotNull { it.getValue(ReadingSession::class.java) }
                // Sort sessions by timestamp (newest first)
                memorySessions[bookTitle] = sessionsList.sortedByDescending { it.timestamp }.toMutableList()

                updateSessionList() // Update the session list
                updateProgressUI() // Update progress and estimated time
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to load sessions.", Toast.LENGTH_SHORT).show()
            }
    }

    private fun updateProgressUI() {
        val sessions = memorySessions[bookTitle] ?: emptyList()

        // Calculate the overall progress based on the most recent session
        val currentProgressPages = ReadingSession.getCurrentProgressPages(sessions, bookProgressPages)
        val progressPercentage = ReadingSession.calculateProgressPercentage(currentProgressPages, bookPageCount)

        // Update the progress bar and text with an integer percentage
        progressBar.progress = progressPercentage
        progressText.text = "$progressPercentage%"

        if (progressPercentage == 100) {
            // Hide start/stop button and clock
            startStopButton.visibility = View.GONE
            readingClock.visibility = View.GONE

            // Show rating slider and display
            ratingSlider.visibility = View.VISIBLE
            ratingDisplay.visibility = View.VISIBLE

            // Load rating from Firebase
            loadRatingFromFirebase()
        } else {
            // Show start/stop button and clock
            startStopButton.visibility = View.VISIBLE
            readingClock.visibility = View.VISIBLE

            // Hide rating slider and display
            ratingSlider.visibility = View.GONE
            ratingDisplay.visibility = View.GONE
        }

        // Estimate the remaining time to finish the book
        remainingTimeText.text = ReadingSession.estimateRemainingTime(
            bookPageCount,
            currentProgressPages,
            sessions
        )
    }

    private fun formatDurationToReadable(durationMillis: Long): String {
        val totalMinutes = (durationMillis / (1000 * 60)).toInt()
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return if (hours > 0) "$hours hours $minutes minutes" else "$minutes minutes"
    }

    private fun getCurrentDate(): String {
        val dateFormat = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
        return dateFormat.format(Date())
    }

    private fun saveNoteToFirebase(text: String) {
        val note = Note(text = text)
        noteController.saveNote(collectionKey, bookTitle, note) { success, error ->
            isSavingNote = false
            if (!success) {
                Toast.makeText(this, "Failed to save note: $error", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun saveProgressToFirebase() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
            return
        }

        val bookRef = FirebaseDatabase.getInstance()
            .getReference("Users/$uid/Collections/$collectionKey/${bookTitle.replaceInvalidFirebaseChars()}/progressPages")

        bookRef.setValue(bookProgressPages)
            .addOnSuccessListener {
                Toast.makeText(this, "Progress updated successfully!", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { error ->
                Toast.makeText(this, "Failed to update progress: ${error.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun String.replaceInvalidFirebaseChars() = replace("[.#$\\[\\]]".toRegex(), "_")

    private fun updateRatingDisplay() {
        val ratingText = if (bookRating == 0) {
            " -/5"
        } else {
            " $bookRating/5"
        }
        ratingDisplay.text = ratingText
        ratingDisplay.visibility = View.VISIBLE
    }

    private fun saveRatingToFirebase(rating: Int) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
            return
        }

        val bookRef = FirebaseDatabase.getInstance()
            .getReference("Users/$uid/Collections/$collectionKey/${bookTitle.replaceInvalidFirebaseChars()}/rating")

        bookRef.setValue(rating)
            .addOnSuccessListener {
                Toast.makeText(this, "Rating saved successfully!", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { error ->
                Toast.makeText(this, "Failed to save rating: ${error.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun loadRatingFromFirebase() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        val bookRef = FirebaseDatabase.getInstance()
            .getReference("Users/$uid/Collections/$collectionKey/${bookTitle.replaceInvalidFirebaseChars()}/rating")

        bookRef.get()
            .addOnSuccessListener { snapshot ->
                bookRating = snapshot.getValue(Int::class.java) ?: 0
                ratingSlider.progress = bookRating
                updateRatingDisplay()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to load rating.", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showErrorAndFinish(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        finish()
    }
}
