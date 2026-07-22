package com.example.data

import kotlinx.coroutines.flow.Flow

class PeriodCareRepository(
    private val careSpotDao: CareSpotDao,
    private val supportRequestDao: SupportRequestDao,
    private val trackerLogDao: TrackerLogDao,
    private val chatMessageDao: ChatMessageDao
) {
    // Care Spots
    val allSpots: Flow<List<CareSpot>> = careSpotDao.getAllSpots()
    suspend fun insertSpot(spot: CareSpot) = careSpotDao.insertSpot(spot)
    suspend fun updateSpot(spot: CareSpot) = careSpotDao.updateSpot(spot)
    suspend fun updateStockStatus(id: Int, status: String) = careSpotDao.updateStockStatus(id, status)

    // Support Requests
    val allRequests: Flow<List<SupportRequest>> = supportRequestDao.getAllRequests()
    suspend fun insertRequest(request: SupportRequest) = supportRequestDao.insertRequest(request)
    suspend fun updateRequest(request: SupportRequest) = supportRequestDao.updateRequest(request)
    suspend fun offerSupport(id: Int, offeredBy: String, instructions: String) = 
        supportRequestDao.offerSupport(id, "OFFERED", offeredBy, instructions)
    suspend fun completeRequest(id: Int) = supportRequestDao.completeRequest(id)
    suspend fun deleteRequest(id: Int) = supportRequestDao.deleteRequest(id)

    // Tracker Logs
    val allLogs: Flow<List<TrackerLog>> = trackerLogDao.getAllLogs()
    suspend fun insertLog(log: TrackerLog) = trackerLogDao.insertLog(log)
    suspend fun deleteLog(id: Int) = trackerLogDao.deleteLogById(id)

    // Chat History
    val chatHistory: Flow<List<ChatMessage>> = chatMessageDao.getChatHistory()
    suspend fun insertMessage(message: ChatMessage) = chatMessageDao.insertMessage(message)
    suspend fun clearChat() = chatMessageDao.clearHistory()
}
