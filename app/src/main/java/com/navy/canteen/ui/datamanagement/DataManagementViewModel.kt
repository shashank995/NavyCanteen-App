package com.navy.canteen.ui.datamanagement

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.navy.canteen.data.local.AppDatabase
import com.navy.canteen.data.local.dinerfeedback.DinerFeedback
import com.navy.canteen.data.local.foodmenu.FoodMenu
import com.navy.canteen.data.local.foodmenu.FoodMenuSchedule
import com.navy.canteen.data.local.foodmenu.FoodMenuScheduleItem
import com.navy.canteen.data.local.sync.SyncRepository
import com.navy.canteen.data.local.usercontext.UserContext
import com.navy.canteen.data.local.usercontext.UserContextRepository
import com.navy.canteen.data.local.usermanagement.User
import com.navy.canteen.ui.BaseViewModel
import com.navy.canteen.utils.FileUtils
import com.navy.canteen.utils.withoutTimeUTC
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.random.Random

data class DataManagementState(
    val isLoading: Boolean = false,
    val progress: Float = 0f,
    val status: String = "",
    val userContext: UserContext = UserContext()
)

class DataManagementViewModel(
    private val db: AppDatabase,
    userContextRepository: UserContextRepository,
    private val gson: Gson,
    syncRepository: SyncRepository
) : BaseViewModel(userContextRepository, syncRepository) {

    private val _uiState = MutableStateFlow(DataManagementState())
    val uiState = _uiState.asStateFlow()

    var restoreUri: Uri? = null

    init {
        viewModelScope.launch {
            userContextRepository.userContext.collect { context ->
                _uiState.update { it.copy(userContext = context) }
            }
        }
    }

    fun backupData(context: Context, directoryUri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, progress = 0f, status = "Starting backup...") }
            try {
                withContext(Dispatchers.IO) {
                    val users = db.userDao().getUsers().first()
                    val foodMenus = db.foodMenuDao().getAllFoodMenus().first()
                    val foodMenuSchedules = db.foodMenuScheduleDao().getAll()
                    val foodMenuScheduleItems = db.foodMenuScheduleItemDao().getAll()
                    val dinerFeedback = db.dinerFeedbackDao().getAll().first()

                    val dateFormat = SimpleDateFormat("MM-yyyy", Locale.getDefault())
                    val scheduleMonths = foodMenuSchedules.groupBy { dateFormat.format(it.menuDate) }.keys
                    val scheduleItemMonths = foodMenuScheduleItems.groupBy { item ->
                        dateFormat.format(foodMenuSchedules.find { it.id == item.scheduleId }?.menuDate ?: Date())
                    }.keys
                    val feedbackMonths = dinerFeedback.groupBy { dateFormat.format(it.date) }.keys

                    val totalOperations = 1 + // Users
                            foodMenus.size + // Each food menu JSON
                            foodMenus.count { it.photoUri != null } + // Each food menu image
                            scheduleMonths.size + // Food menu schedules by month
                            scheduleItemMonths.size + // Food menu schedule items by month
                            feedbackMonths.size // Diner feedback by month

                    var completedOperations = 0

                    fun updateProgress(status: String) {
                        completedOperations++
                        val progress = completedOperations.toFloat() / totalOperations.toFloat()
                        _uiState.update { it.copy(progress = progress, status = status) }
                    }

                    // Backup Users
                    writeJsonToFile(context, directoryUri, "users.json", users)
                    updateProgress("Users backed up")

                    // Backup Food Menus
                    foodMenus.forEach { menu ->
                        writeJsonToFile(context, directoryUri, "food_menus_${menu.rowGuid}.json", menu)
                        updateProgress("Food menu ${menu.menuName} backed up")

                        // Backup associated image
                        menu.photoUri?.let { photoUriStr ->
                            try {
                                val uri = Uri.parse(photoUriStr)
                                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                                    val fileName = uri.lastPathSegment ?: "image_${menu.rowGuid}.jpg"
                                    val mimeType = context.contentResolver.getType(uri) ?: "image/*"
                                    writeFileToBackup(context, directoryUri, fileName, mimeType, inputStream)
                                }
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                            updateProgress("Image for ${menu.menuName} backed up")
                        }
                    }

                    // Backup Food Menu Schedules
                    foodMenuSchedules.groupBy { dateFormat.format(it.menuDate) }
                        .forEach { (monthYear, records) ->
                            writeJsonToFile(context, directoryUri, "food_menu_schedules-$monthYear.json", records)
                            updateProgress("Food menu schedules for $monthYear backed up")
                        }

                    // Backup Food Menu Schedule Items
                    foodMenuScheduleItems.groupBy { item ->
                        dateFormat.format(foodMenuSchedules.find { it.id == item.scheduleId }?.menuDate ?: Date())
                    }.forEach { (monthYear, records) ->
                        writeJsonToFile(context, directoryUri, "food_menu_schedule_items-$monthYear.json", records)
                        updateProgress("Food menu schedule items for $monthYear backed up")
                    }

                    // Backup Diner Feedback
                    dinerFeedback.groupBy { dateFormat.format(it.date) }
                        .forEach { (monthYear, records) ->
                            writeJsonToFile(context, directoryUri, "diner_feedback-$monthYear.json", records)
                            updateProgress("Diner feedback for $monthYear backed up")
                        }
                }
                _uiState.update { it.copy(isLoading = false, progress = 1f, status = "Backup completed successfully.") }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, status = "Backup failed: ${e.message}") }
            }
        }
    }

    fun restoreData(context: Context, directoryUri: Uri, fromYear: Int, fromMonth: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, progress = 0f, status = "Scanning backup files...") }

            val fromCalendar = Calendar.getInstance().apply {
                clear()
                set(Calendar.YEAR, fromYear)
                set(Calendar.MONTH, fromMonth - 1)
            }

            try {
                withContext(Dispatchers.IO) {
                    val dateFormat = SimpleDateFormat("MM-yyyy", Locale.getDefault())
                    val jsonFiles = mutableMapOf<String, String>()
                    val backupFiles = mutableMapOf<String, Uri>()
                    val contentResolver = context.contentResolver
                    val treeDocId = DocumentsContract.getTreeDocumentId(directoryUri)
                    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(directoryUri, treeDocId)

                    val fileList = mutableListOf<Triple<String, Uri, String>>()

                    contentResolver.query(childrenUri, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE), null, null, null)?.use { cursor ->
                        while (cursor.moveToNext()) {
                            val docId = cursor.getString(cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID))
                            val fileName = cursor.getString(cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME))
                            val mimeType = cursor.getString(cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE))
                            val fileUri = DocumentsContract.buildDocumentUriUsingTree(directoryUri, docId)
                            
                            backupFiles[fileName] = fileUri
                            fileList.add(Triple(fileName, fileUri, mimeType))
                        }
                    }

                    val filesToProcess = fileList.filter { (fileName, _, mimeType) ->
                        if (mimeType == "application/json" || fileName.endsWith(".json")) {
                            val isMonthlyFile = fileName.startsWith("food_menu_schedules-") || fileName.startsWith("food_menu_schedule_items-") || fileName.startsWith("diner_feedback-")
                            if (isMonthlyFile) {
                                val monthYear = fileName.substringAfter("-").substringBefore(".json")
                                val fileDate = try { dateFormat.parse(monthYear) } catch (e: Exception) { null }
                                fileDate != null && !fileDate.before(fromCalendar.time)
                            } else {
                                true
                            }
                        } else {
                            false
                        }
                    }

                    val totalOperations = filesToProcess.size + 1 // +1 for clearing tables
                    var completedOperations = 0

                    fun updateProgress(status: String) {
                        completedOperations++
                        val progress = completedOperations.toFloat() / totalOperations.toFloat()
                        _uiState.update { it.copy(progress = progress, status = status) }
                    }

                    db.runInTransaction {
                        db.clearAllTables()
                    }
                    updateProgress("Database cleared")

                    // Read JSON contents
                    filesToProcess.forEach { (fileName, fileUri, _) ->
                        contentResolver.openInputStream(fileUri)?.use { inputStream ->
                            jsonFiles[fileName] = InputStreamReader(inputStream).readText()
                        }
                    }

                    // Restore Users
                    jsonFiles["users.json"]?.let { content ->
                        val users: List<User> = gson.fromJson(content, object : TypeToken<List<User>>() {}.type)
                        db.userDao().insertUsers(users)
                        updateProgress("Users restored")
                    } ?: run {
                        // If users.json was in filesToProcess but not restored above, we should still account for it in progress if it were missing.
                        // But it's in filesToProcess, so it will be handled.
                    }

                    // Restore Food Menus and Images
                    val foodMenusList = mutableListOf<FoodMenu>()
                    val individualMenuFiles = jsonFiles.filterKeys { it.startsWith("food_menus_") && it.endsWith(".json") }
                    
                    individualMenuFiles.forEach { (fileName, content) ->
                        val menu = gson.fromJson(content, FoodMenu::class.java)
                        
                        // Handle image restoration
                        var restoredMenu = menu
                        menu.photoUri?.let { photoUriStr ->
                            val uri = Uri.parse(photoUriStr)
                            val imgFileName = uri.lastPathSegment
                            if (imgFileName != null && backupFiles.containsKey(imgFileName)) {
                                val sourceUri = backupFiles[imgFileName]!!
                                try {
                                    contentResolver.openInputStream(sourceUri)?.use { input ->
                                        val bytes = input.readBytes()
                                        val newUri = FileUtils.saveImageFromBytes(context, bytes, imgFileName)
                                        restoredMenu = menu.copy(photoUri = newUri?.toString())
                                    }
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                        }
                        foodMenusList.add(restoredMenu)
                        updateProgress("Restored food menu: ${menu.menuName}")
                    }
                    
                    // Handle legacy single file format
                    if (jsonFiles.containsKey("food_menus.json")) {
                        val legacyContent = jsonFiles["food_menus.json"]
                        val type = object : TypeToken<List<FoodMenu>>() {}.type
                        val legacyMenus: List<FoodMenu> = gson.fromJson(legacyContent, type)
                        legacyMenus.forEach { menu ->
                            if (foodMenusList.none { it.rowGuid == menu.rowGuid }) {
                                foodMenusList.add(menu)
                            }
                        }
                        updateProgress("Restored legacy food menus")
                    }
                    
                    if (foodMenusList.isNotEmpty()) {
                        db.foodMenuDao().insertFoodMenus(foodMenusList)
                    }

                    // Restore partitioned tables
                    val scheduleFiles = jsonFiles.filterKeys { it.startsWith("food_menu_schedules-") }
                    scheduleFiles.forEach { (fileName, content) ->
                        val records: List<FoodMenuSchedule> = gson.fromJson(content, object : TypeToken<List<FoodMenuSchedule>>() {}.type)
                        db.foodMenuScheduleDao().insertSchedules(records)
                        updateProgress("Restored schedules: ${fileName.substringAfter("-").substringBefore(".json")}")
                    }

                    val scheduleItemFiles = jsonFiles.filterKeys { it.startsWith("food_menu_schedule_items-") }
                    scheduleItemFiles.forEach { (fileName, content) ->
                        val records: List<FoodMenuScheduleItem> = gson.fromJson(content, object : TypeToken<List<FoodMenuScheduleItem>>() {}.type)
                        db.foodMenuScheduleItemDao().insertScheduleItems(records)
                        updateProgress("Restored schedule items: ${fileName.substringAfter("-").substringBefore(".json")}")
                    }

                    val feedbackFiles = jsonFiles.filterKeys { it.startsWith("diner_feedback-") }
                    feedbackFiles.forEach { (fileName, content) ->
                        val records: List<DinerFeedback> = gson.fromJson(content, object : TypeToken<List<DinerFeedback>>() {}.type)
                        db.dinerFeedbackDao().insertDinerFeedbacks(records)
                        updateProgress("Restored diner feedback: ${fileName.substringAfter("-").substringBefore(".json")}")
                    }
                }
                _uiState.update { it.copy(isLoading = false, progress = 1f, status = "Restore completed successfully.") }
            } catch (e: Exception) {
                e.printStackTrace()
                _uiState.update { it.copy(isLoading = false, status = "Restore failed: ${e.message}") }
            }
        }
    }

    fun archiveData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, progress = 0f, status = "Starting archive...") }
            try {
                withContext(Dispatchers.IO) {
                    val calendar = Calendar.getInstance()
                    calendar.add(Calendar.MONTH, -6)
                    val yearOfSixMonthsAgo = calendar.get(Calendar.YEAR)
                    
                    // Set to January 1st of the year discovered 6 months back
                    calendar.set(yearOfSixMonthsAgo, Calendar.JANUARY, 1, 0, 0, 0)
                    calendar.set(Calendar.MILLISECOND, 0)
                    val archiveThresholdDate = calendar.time

                    val oldSchedules = db.foodMenuScheduleDao().getAll().filter { it.menuDate.before(archiveThresholdDate) }
                    val oldFeedback = db.dinerFeedbackDao().getAll().first().filter { it.date.before(archiveThresholdDate) }

                    if (oldSchedules.isEmpty() && oldFeedback.isEmpty()) {
                        _uiState.update { it.copy(isLoading = false, status = "No data older than Jan 1st $yearOfSixMonthsAgo found.") }
                        return@withContext
                    }

                    val totalOps = 2 // Simple removal operations
                    var completedOps = 0

                    fun updateProgress(status: String) {
                        completedOps++
                        _uiState.update { it.copy(progress = completedOps.toFloat() / totalOps, status = status) }
                    }

                    // Delete from DB without JSON backup
                    db.foodMenuScheduleDao().deleteSchedules(oldSchedules)
                    updateProgress("Old schedules removed")
                    
                    db.dinerFeedbackDao().deleteFeedback(oldFeedback)
                    updateProgress("Old feedback removed")
                }
                _uiState.update { it.copy(isLoading = false, progress = 1f, status = "Archive completed successfully. Older records removed from database.") }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, status = "Archive failed: ${e.message}") }
            }
        }
    }

    fun generateDummyData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, progress = 0f, status = "Generating dummy data...") }
            try {
                withContext(Dispatchers.IO) {
                    // 1. Create 100 Users
                    val dummyUsers = (1..100).map { i ->
                        User(
                            loginId = "user$i",
                            password = "password",
                            userName = "Dummy User $i",
                            userEmail = "user$i@example.com",
                            mobileNumber = "12345678$i",
                            role = if (i <= 10) 2 else 3, // 10 Chefs, rest Diners
                            isSystemUser = false
                        )
                    }
                    db.userDao().insertUsers(dummyUsers)
                    val chefs = db.userDao().getUsersByRole(2).first()
                    val chefIds = chefs.map { it.id }

                    // 2. Create 150 Food Menus (random Veg/Non-Veg)
                    val dummyMenus = (1..150).map { i ->
                        val foodType = Random.nextInt(1, 3) // 1: Veg, 2: Non-Veg
                        FoodMenu(
                            menuName = "Food Item $i",
                            menuDesc = "Description for Food Item $i",
                            foodType = foodType,
                            photoUri = null,
                            createdBy = 1,
                            createdOn = Date(),
                            updatedBy = 1,
                            updatedOn = Date()
                        )
                    }
                    db.foodMenuDao().insertFoodMenus(dummyMenus)
                    val allMenus = db.foodMenuDao().getAllFoodMenus().first()
                    val menuIds = allMenus.map { it.id }

                    // 3. Create Schedules and Feedback for last 365 days
                    val calendar = Calendar.getInstance()
                    calendar.set(Calendar.HOUR_OF_DAY, 0)
                    calendar.set(Calendar.MINUTE, 0)
                    calendar.set(Calendar.SECOND, 0)
                    calendar.set(Calendar.MILLISECOND, 0)
                    calendar.add(Calendar.DAY_OF_YEAR, -365)
                    
                    val totalDays = 365
                    for (day in 1..totalDays) {
                        val menuDate = calendar.time.withoutTimeUTC()
                        
                        // For each day: Breakfast (0), Lunch (1), Dinner (2)
                        for (slot in 0..2) {
                            val chefId = if (chefIds.isNotEmpty()) chefIds[Random.nextInt(chefIds.size)] else 1
                            val schedule = FoodMenuSchedule(
                                chefId = chefId,
                                menuDate = menuDate,
                                menuSlot = slot,
                                rowGuid = UUID.randomUUID().toString(),
                                createdBy = 1,
                                createdOn = Date()
                            )
                            val scheduleId = db.foodMenuScheduleDao().insert(schedule).toInt()
                            
                            // Randomly pick 3-5 items for this schedule
                            val itemsToSelectCount = Random.nextInt(3, 6)
                            val selectedMenuIds = mutableSetOf<Int>()
                            while (selectedMenuIds.size < itemsToSelectCount) {
                                selectedMenuIds.add(menuIds[Random.nextInt(menuIds.size)])
                            }
                            
                            val scheduleItems = selectedMenuIds.map { menuId ->
                                FoodMenuScheduleItem(
                                    scheduleId = scheduleId,
                                    foodMenuId = menuId
                                )
                            }
                            db.foodMenuScheduleItemDao().insertScheduleItems(scheduleItems)
                            
                            // 4. Create 3 reviews per schedule
                            for (r in 1..3) {
                                val feedback = DinerFeedback(
                                    date = menuDate,
                                    foodMenuId = selectedMenuIds.elementAt(Random.nextInt(selectedMenuIds.size)),
                                    scheduleId = scheduleId,
                                    menuSlot = slot,
                                    chefId = chefId,
                                    rating = Random.nextInt(1, 6),
                                    comments = "Review $r for day $day, slot $slot",
                                    dinerName = "Diner ${Random.nextInt(1, 101)}",
                                    dinerPhone = "9876543210",
                                    createdBy = 1,
                                    createdOn = Date()
                                )
                                db.dinerFeedbackDao().insert(feedback)
                            }
                        }
                        
                        calendar.add(Calendar.DAY_OF_YEAR, 1)
                        if (day % 10 == 0) { // Update UI progress every 10 days
                            val progress = day.toFloat() / totalDays.toFloat()
                            _uiState.update { it.copy(progress = progress, status = "Generated data for day $day of 365") }
                        }
                    }
                }
                _uiState.update { it.copy(isLoading = false, progress = 1f, status = "Dummy data generated successfully.") }
            } catch (e: Exception) {
                e.printStackTrace()
                _uiState.update { it.copy(isLoading = false, status = "Generation failed: ${e.message}") }
            }
        }
    }

    private fun writeJsonToFile(context: Context, directoryUri: Uri, fileName: String, data: Any) {
        val jsonString = gson.toJson(data)
        writeFileToBackup(context, directoryUri, fileName, "application/json", jsonString.byteInputStream())
    }

    private fun writeFileToBackup(context: Context, directoryUri: Uri, fileName: String, mimeType: String, inputStream: InputStream) {
        val resolver = context.contentResolver
        val directoryId = DocumentsContract.getTreeDocumentId(directoryUri)
        val parentUri = DocumentsContract.buildDocumentUriUsingTree(directoryUri, directoryId)
        
        // Check if file already exists and delete it to overwrite
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(directoryUri, directoryId)
        resolver.query(childrenUri, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val existingName = cursor.getString(cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME))
                if (existingName == fileName) {
                    val existingDocId = cursor.getString(cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID))
                    val existingUri = DocumentsContract.buildDocumentUriUsingTree(directoryUri, existingDocId)
                    DocumentsContract.deleteDocument(resolver, existingUri)
                    break
                }
            }
        }

        val newFileUri = DocumentsContract.createDocument(resolver, parentUri, mimeType, fileName)
        newFileUri?.let { uri ->
            resolver.openOutputStream(uri)?.use { outputStream ->
                inputStream.copyTo(outputStream)
            }
        }
    }
}
