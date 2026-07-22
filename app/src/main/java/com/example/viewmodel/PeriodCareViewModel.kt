package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.example.data.CareSpot
import com.example.data.ChatMessage
import com.example.data.GeminiService
import com.example.data.PeriodCareDatabase
import com.example.data.PeriodCareRepository
import com.example.data.SupportRequest
import com.example.data.TrackerLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class PeriodCareViewModel(application: Application) : AndroidViewModel(application) {

    private val database: PeriodCareDatabase by lazy {
        Room.databaseBuilder(
            application,
            PeriodCareDatabase::class.java,
            "period_care_db"
        ).build()
    }

    private val repository: PeriodCareRepository by lazy {
        PeriodCareRepository(
            database.careSpotDao(),
            database.supportRequestDao(),
            database.trackerLogDao(),
            database.chatMessageDao()
        )
    }

    // Navigation and general UI state
    private val _currentTab = MutableStateFlow(0) // 0: Dashboard, 1: Requests, 2: Tracker, 3: Companion Chat
    val currentTab: StateFlow<Int> = _currentTab.asStateFlow()

    // Database states
    val careSpots: StateFlow<List<CareSpot>> = repository.allSpots
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val supportRequests: StateFlow<List<SupportRequest>> = repository.allRequests
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trackerLogs: StateFlow<List<TrackerLog>> = repository.allLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chatHistory: StateFlow<List<ChatMessage>> = repository.chatHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Chat Loading State
    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    // Cycle analysis calculations
    private val _predictedNextPeriodDate = MutableStateFlow("")
    val predictedNextPeriodDate: StateFlow<String> = _predictedNextPeriodDate.asStateFlow()

    private val _daysUntilNextPeriod = MutableStateFlow(0)
    val daysUntilNextPeriod: StateFlow<Int> = _daysUntilNextPeriod.asStateFlow()

    private val _cyclePhase = MutableStateFlow("Tap 'Add Log' to start")
    val cyclePhase: StateFlow<String> = _cyclePhase.asStateFlow()

    init {
        // Pre-populate data if database is empty
        viewModelScope.launch {
            val currentSpots = repository.allSpots.first()
            if (currentSpots.isEmpty()) {
                prepopulateDatabase()
            }
            analyzeCycles()
        }
    }

    fun setTab(index: Int) {
        _currentTab.value = index
    }

    // ==========================================
    // DB OPERATIONS
    // ==========================================

    fun addCareSpot(title: String, description: String, locationDesc: String, type: String) {
        viewModelScope.launch {
            val spot = CareSpot(
                title = title,
                description = description,
                locationDescription = locationDesc,
                latitude = 40.7128 + (Math.random() - 0.5) * 0.05, // Random around city center
                longitude = -74.0060 + (Math.random() - 0.5) * 0.05,
                spotType = type,
                stockStatus = "HIGH"
            )
            repository.insertSpot(spot)
        }
    }

    fun updateSpotStock(id: Int, status: String) {
        viewModelScope.launch {
            repository.updateStockStatus(id, status)
        }
    }

    fun createSupportRequest(productType: String, quantity: Int, urgency: String, description: String) {
        viewModelScope.launch {
            val adjectives = listOf("Sincere", "Gentle", "Resilient", "Kind", "Serene", "Graceful", "Glowing", "Peaceful")
            val flowers = listOf("Rose", "Lily", "Daisy", "Lotus", "Orchid", "Violet", "Tulip", "Iris", "Fern", "Ivy")
            val randomAlias = "${adjectives.random()} ${flowers.random()}"

            val request = SupportRequest(
                requesterAlias = randomAlias,
                productType = productType,
                quantity = quantity,
                urgency = urgency,
                description = description,
                approxDistanceMiles = (0.2 + Math.random() * 2.3).let { Math.round(it * 10) / 10.0 }, // 0.2 to 2.5 miles
                status = "PENDING"
            )
            repository.insertRequest(request)
        }
    }

    fun offerSupport(requestId: Int, instructions: String) {
        viewModelScope.launch {
            val donorAlias = "Sister Care " + (1000..9999).random()
            repository.offerSupport(requestId, donorAlias, instructions)
        }
    }

    fun completeRequest(requestId: Int) {
        viewModelScope.launch {
            repository.completeRequest(requestId)
        }
    }

    fun deleteRequest(requestId: Int) {
        viewModelScope.launch {
            repository.deleteRequest(requestId)
        }
    }

    // ==========================================
    // TRACKER & PREDICTIONS
    // ==========================================

    fun addTrackerLog(startDate: Long, endDate: Long?, intensity: String, symptoms: List<String>, notes: String) {
        viewModelScope.launch {
            val symptomsString = symptoms.joinToString(", ")
            val log = TrackerLog(
                startDateLong = startDate,
                endDateLong = endDate,
                flowIntensity = intensity,
                symptomsJson = symptomsString,
                notes = notes
            )
            repository.insertLog(log)
            analyzeCycles()
        }
    }

    fun deleteTrackerLog(id: Int) {
        viewModelScope.launch {
            repository.deleteLog(id)
            analyzeCycles()
        }
    }

    private fun analyzeCycles() {
        viewModelScope.launch {
            val logs = repository.allLogs.first().sortedByDescending { it.startDateLong }
            if (logs.isEmpty()) {
                _predictedNextPeriodDate.value = "No history logged"
                _daysUntilNextPeriod.value = 0
                _cyclePhase.value = "Log your last cycle"
                return@launch
            }

            val lastLog = logs.first()
            val calendar = Calendar.getInstance()
            calendar.timeInMillis = lastLog.startDateLong

            // Calculate cycle details
            val averageCycleDays = 28 // Default standard cycle
            calendar.add(Calendar.DAY_OF_YEAR, averageCycleDays)
            val nextDate = calendar.time

            val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            _predictedNextPeriodDate.value = sdf.format(nextDate)

            val diffMillis = nextDate.time - System.currentTimeMillis()
            val diffDays = (diffMillis / (1000 * 60 * 60 * 24)).toInt() + 1
            _daysUntilNextPeriod.value = if (diffDays < 0) 0 else diffDays

            // Calculate current phase
            val daysSinceStart = ((System.currentTimeMillis() - lastLog.startDateLong) / (1000 * 60 * 60 * 24)).toInt()
            _cyclePhase.value = when {
                daysSinceStart < 5 -> "Menstrual Phase (Days 1-5)"
                daysSinceStart < 14 -> "Follicular Phase (Days 6-13)"
                daysSinceStart < 16 -> "Ovulatory Phase (Days 14-15)"
                daysSinceStart < 28 -> "Luteal Phase (Days 16-28)"
                else -> "Cycle Overdue (Day ${daysSinceStart + 1})"
            }
        }
    }

    // ==========================================
    // CHAT & GEMINI ASSISTANCE
    // ==========================================

    fun sendMessage(userText: String) {
        if (userText.trim().isEmpty()) return

        viewModelScope.launch {
            // 1. Add User Message to Room
            val userMsg = ChatMessage(sender = "USER", content = userText)
            repository.insertMessage(userMsg)

            _isChatLoading.value = true

            // 2. Prepare System Instructions
            val systemInstructions = """
                You are "Sister Support", a compassionate, medically-grounded, private, and empathetic AI counselor inside the CycleCare Android App.
                Your goal is to address menstrual health, period poverty, and hygiene education.
                
                Guidelines:
                1. Provide helpful, accurate, safe, and objective answers.
                2. Use warm, dignified, and inclusive language.
                3. Address period symptoms, myths, sanitary disposal, toxic shock syndrome (TSS), cycle tracking, and sustainable products.
                4. NEVER give full official medical diagnoses; always include a gentle, dignified reminder to consult health professionals for severe issues.
                5. Keep answers friendly, highly readable, and structured with clean formatting or short bullet points. Avoid clinical jargon; make it simple.
            """.trimIndent()

            // 3. Call Gemini REST Service
            val aiResponse = GeminiService.generateContent(userText, systemInstructions)

            // 4. Add AI Response to Room
            val aiMsg = ChatMessage(sender = "AI", content = aiResponse)
            repository.insertMessage(aiMsg)

            _isChatLoading.value = false
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearChat()
            // Re-add initial welcoming bot message
            val welcomeMsg = ChatMessage(
                sender = "AI",
                content = "Hello! I am Sister Support, your private and anonymous companion. You can ask me any questions about menstrual health, cycles, symptoms, or hygiene in absolute privacy. How can I care for you today?"
            )
            repository.insertMessage(welcomeMsg)
        }
    }

    // ==========================================
    // SEED INITIAL DATA
    // ==========================================

    private suspend fun prepopulateDatabase() {
        // Initial Care Spots
        val initSpots = listOf(
            CareSpot(
                title = "Library Restroom Basket",
                description = "Always stocked with organic pads, regular tampons, and individually wrapped sanitizing wipes.",
                locationDescription = "Central Public Library, 2nd Floor Women's Restroom (basket under the sink cabinet)",
                latitude = 40.7306,
                longitude = -73.9352,
                spotType = "RESTROOM",
                stockStatus = "HIGH"
            ),
            CareSpot(
                title = "Grace Women's Cupboard",
                description = "Discreet and anonymous community cabinet. Contains period supply packs (pads, tampons, liners, heating patches).",
                locationDescription = "Grace Community Center, left side alley door entrance (wooden cupboard labeled 'CycleCare')",
                latitude = 40.7250,
                longitude = -73.9450,
                spotType = "COMMUNITY_BOX",
                stockStatus = "MEDIUM"
            ),
            CareSpot(
                title = "Campus Wellness Hub",
                description = "Discreet collection drawer. Free sanitary boxes, reusable cups, and emergency undergarments.",
                locationDescription = "Student Union Building, Room 104 Lounge (top drawer of the brown cabinet)",
                latitude = 40.7410,
                longitude = -73.9210,
                spotType = "STUDENT_CENTER",
                stockStatus = "HIGH"
            ),
            CareSpot(
                title = "Metro Pharmacy Safe Zone",
                description = "Discreetly request a 'Care Pack' from the cashier, no questions asked.",
                locationDescription = "Corner of 5th Ave and 23rd St, ask cashier for a 'Dignity Pack'",
                latitude = 40.7401,
                longitude = -73.9903,
                spotType = "PARTNER_STORE",
                stockStatus = "MEDIUM"
            )
        )

        for (spot in initSpots) {
            repository.insertSpot(spot)
        }

        // Initial Requests
        val initRequests = listOf(
            SupportRequest(
                requesterAlias = "Golden Meadow",
                productType = "Pads (Regular)",
                quantity = 15,
                urgency = "URGENT",
                description = "Currently stranded at Elm Street public park restrooms. I ran out completely.",
                approxDistanceMiles = 0.4,
                status = "PENDING"
            ),
            SupportRequest(
                requesterAlias = "Graceful Lotus",
                productType = "Tampons & Liners",
                quantity = 20,
                urgency = "NEEDED_TODAY",
                description = "Can meet behind the YMCA anonymously or leave them in Locker 308 (unlocked).",
                approxDistanceMiles = 1.1,
                status = "OFFERED",
                offeredByAlias = "Sister Care 4192",
                dropOffInstructions = "I left a full bag in locker 308 with a blue ribbon around it. Take care!"
            ),
            SupportRequest(
                requesterAlias = "Quiet Orchid",
                productType = "Menstrual Cup",
                quantity = 1,
                urgency = "PREVENTATIVE",
                description = "Hoping for a reusable cup to address period poverty sustainably. Can pick up anywhere near the library.",
                approxDistanceMiles = 1.8,
                status = "PENDING"
            )
        )

        for (req in initRequests) {
            repository.insertRequest(req)
        }

        // Welcome Chat Message
        val welcomeMsg = ChatMessage(
            sender = "AI",
            content = "Hello! I am Sister Support, your private and anonymous companion. You can ask me any questions about menstrual health, cycles, symptoms, or hygiene in absolute privacy. How can I care for you today?"
        )
        repository.insertMessage(welcomeMsg)

        // Seed one historic cycle log so predicted dates immediately appear elegantly
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -24) // 24 days ago
        val testLog = TrackerLog(
            startDateLong = cal.timeInMillis,
            endDateLong = cal.timeInMillis + (5 * 24 * 60 * 60 * 1000L), // 5 days period
            flowIntensity = "MEDIUM",
            symptomsJson = "Cramps, Fatigue",
            notes = "First tracked cycle. Thanks to CycleCare community for stocking the library drawer!"
        )
        repository.insertLog(testLog)
    }
}
