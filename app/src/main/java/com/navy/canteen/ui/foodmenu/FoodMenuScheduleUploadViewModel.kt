package com.navy.canteen.ui.foodmenu

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.viewModelScope
import com.navy.canteen.data.local.foodmenu.FoodMenu
import com.navy.canteen.data.local.foodmenu.FoodMenuRepository
import com.navy.canteen.data.local.foodmenu.FoodMenuSchedule
import com.navy.canteen.data.local.foodmenu.FoodMenuScheduleItem
import com.navy.canteen.data.local.foodmenu.FoodMenuScheduleRepository
import com.navy.canteen.data.local.foodmenu.MenuSlot
import com.navy.canteen.data.local.sync.SyncRepository
import com.navy.canteen.data.local.usercontext.UserContextRepository
import com.navy.canteen.data.local.usermanagement.Role
import com.navy.canteen.data.local.usermanagement.User
import com.navy.canteen.data.local.usermanagement.UserRepository
import com.navy.canteen.ui.BaseViewModel
import com.navy.canteen.utils.withoutTimeUTC
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.apache.poi.ss.usermodel.Cell
import org.apache.poi.ss.usermodel.CellType
import org.apache.poi.ss.usermodel.DateUtil
import org.apache.poi.ss.usermodel.WorkbookFactory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class FoodMenuScheduleUploadViewModel(
    private val foodMenuScheduleRepository: FoodMenuScheduleRepository,
    private val userRepository: UserRepository,
    private val foodMenuRepository: FoodMenuRepository,
    userContextRepository: UserContextRepository,
    syncRepository: SyncRepository
) : BaseViewModel(userContextRepository, syncRepository) {

    private val _fileUri = MutableStateFlow<Uri?>(null)
    private val _fileName = MutableStateFlow<String?>(null)
    val fileName: StateFlow<String?> = _fileName.asStateFlow()

    private val _uploadStatus = MutableStateFlow("")
    val uploadStatus: StateFlow<String> = _uploadStatus.asStateFlow()

    fun setFileUri(uri: Uri, context: Context) {
        _fileUri.value = uri
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            cursor.moveToFirst()
            _fileName.value = cursor.getString(nameIndex)
        }
    }

    fun processExcelFile(context: Context) {
        val uri = _fileUri.value ?: run {
            _uploadStatus.value = "Please select a file first."
            return
        }
        _uploadStatus.value = "Processing..."

        viewModelScope.launch {
            try {
                val loggedInUserId = userContext.first().loggedInUserId

                data class ParsedRow(
                    val rowNum: Int,
                    val menuName: String,
                    val menuDateCell: Cell?,
                    val chefName: String,
                    val foodSlotStr: String
                )

                data class ValidatedRow(
                    val foodMenu: FoodMenu,
                    val chef: User,
                    val menuDate: Date,
                    val foodSlot: MenuSlot
                )

                val parsedRows = mutableListOf<ParsedRow>()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { inputStream ->
                        val workbook = WorkbookFactory.create(inputStream)
                        val sheet = workbook.getSheetAt(0)
                        for (i in 1 until sheet.physicalNumberOfRows) {
                            val row = sheet.getRow(i) ?: continue
                            val menuName = row.getCell(0)?.stringCellValue?.trim() ?: ""
                            if (menuName.isBlank()) continue

                            parsedRows.add(
                                ParsedRow(
                                    rowNum = i + 1,
                                    menuName = menuName,
                                    menuDateCell = row.getCell(1),
                                    chefName = row.getCell(2)?.stringCellValue?.trim() ?: "",
                                    foodSlotStr = row.getCell(3)?.stringCellValue?.trim() ?: ""
                                )
                            )
                        }
                    }
                }

                val validationErrors = mutableListOf<String>()
                val validRows = mutableListOf<ValidatedRow>()

                withContext(Dispatchers.IO) {
                    for (pRow in parsedRows) {
                        val errorsInRow = mutableListOf<String>()

                        val foodMenu = foodMenuRepository.getFoodMenuByName(pRow.menuName)
                        if (foodMenu == null) {
                            errorsInRow.add("Menu Name does not exist.")
                        }

                        val chef = userRepository.getUserByUserName(pRow.chefName)
                        if (chef == null) {
                            errorsInRow.add("Chef Name does not exist.")
                        } else if (chef.role != Role.CHEF.intValue || chef.isDeleted) {
                            errorsInRow.add("Chef '${pRow.chefName}' is not a valid or active chef.")
                        }

                        val menuDate: Date? = when (pRow.menuDateCell?.cellType) {
                            CellType.NUMERIC -> {
                                if (DateUtil.isCellDateFormatted(pRow.menuDateCell)) pRow.menuDateCell.dateCellValue else null
                            }

                            CellType.STRING -> {
                                val dateStr = pRow.menuDateCell.stringCellValue
                                try {
                                    SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).parse(dateStr)
                                } catch (e: Exception) {
                                    try {
                                        SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).parse(dateStr)
                                    } catch (e2: Exception) {
                                        null
                                    }
                                }
                            }

                            else -> null
                        }
                        if (menuDate == null) {
                            val cellContent = pRow.menuDateCell?.toString() ?: "empty"
                            errorsInRow.add("Invalid or unparseable date format for '$cellContent'.")
                        }

                        val foodSlot: MenuSlot? = try {
                            MenuSlot.values().find { it.displayName.equals(pRow.foodSlotStr, ignoreCase = true) }
                                ?: MenuSlot.valueOf(pRow.foodSlotStr.uppercase(Locale.ROOT))
                        } catch (e: Exception) {
                            null
                        }
                        if (foodSlot == null) {
                            errorsInRow.add("Invalid food slot '${pRow.foodSlotStr}'. Should be Breakfast, Lunch, or Dinner.")
                        }

                        if (errorsInRow.isEmpty()) {
                            validRows.add(ValidatedRow(foodMenu!!, chef!!, menuDate!!, foodSlot!!))
                        } else {
                            validationErrors.add("Row ${pRow.rowNum}: ${errorsInRow.joinToString(", ")}")
                        }
                    }
                }

                if (validationErrors.isNotEmpty()) {
                    withContext(Dispatchers.Main) {
                        _uploadStatus.value =
                            "Upload failed with validation errors:\n${validationErrors.joinToString("\n")}"
                    }
                    return@launch
                }

                var successCount = 0
                withContext(Dispatchers.IO) {
                    val groupedBySchedule = validRows.groupBy { row ->
                        Triple(row.chef.id, row.menuDate.withoutTimeUTC(), row.foodSlot)
                    }

                    groupedBySchedule.forEach { (scheduleKey, rows) ->
                        val (chefId, menuDate, foodSlot) = scheduleKey

                        var schedule = foodMenuScheduleRepository.findScheduleByChefSlotAndDate(
                            chefId, menuDate, foodSlot.intValue
                        )

                        if (schedule == null) {
                            val newSchedule = FoodMenuSchedule(
                                chefId = chefId,
                                menuDate = menuDate,
                                menuSlot = foodSlot.intValue,
                                createdBy = loggedInUserId,
                                rowGuid = UUID.randomUUID().toString(),
                                createdOn = Date(),
                                updatedBy = loggedInUserId,
                                updatedOn = Date()
                            )
                            val newScheduleId = foodMenuScheduleRepository.createSchedule(newSchedule).toInt()
                            schedule = foodMenuScheduleRepository.getScheduleById(newScheduleId)!!
                        } else {
                            // If the schedule exists, first mark all related Food Menu Schedule Items as IsDeleted = true.
                            foodMenuScheduleRepository.markItemsAsDeletedForSchedule(schedule.id)
                        }

                        // Process Food Menu Schedule Items
                        rows.forEach { rowData ->
                            val existingItem = foodMenuScheduleRepository.findByScheduleAndFoodMenuId(schedule.id, rowData.foodMenu.id)
                            if (existingItem != null) {
                                // If the combination exists, update the record and set IsDeleted = false.
                                foodMenuScheduleRepository.updateScheduleItem(existingItem.copy(isDeleted = false))
                            } else {
                                // If the combination does not exist, create a new Food Menu Schedule Item record.
                                val scheduleItem = FoodMenuScheduleItem(
                                    scheduleId = schedule.id,
                                    foodMenuId = rowData.foodMenu.id,
                                    isDeleted = false
                                )
                                foodMenuScheduleRepository.addScheduleItem(scheduleItem)
                            }
                        }
                        successCount += rows.size
                    }
                }

                withContext(Dispatchers.Main) {
                    _uploadStatus.value =
                        "Upload Complete: $successCount records processed successfully."
                }

            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    _uploadStatus.value = "Error: ${e.message}"
                }
            }
        }
    }
}
