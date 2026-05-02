package com.navy.canteen

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.navy.canteen.data.local.AppDatabase
import com.navy.canteen.data.local.dinerfeedback.DinerFeedbackRepository
import com.navy.canteen.data.local.foodmenu.FoodMenuRepository
import com.navy.canteen.data.local.foodmenu.FoodMenuScheduleRepository
import com.navy.canteen.data.local.sync.SyncProcessor
import com.navy.canteen.data.local.sync.SyncRepository
import com.navy.canteen.data.local.usercontext.UserContextRepository
import com.navy.canteen.data.local.usermanagement.Role
import com.navy.canteen.data.local.usermanagement.UserRepository
import com.navy.canteen.ui.ViewModelFactory
import com.navy.canteen.ui.navigation.NavGraph
import com.navy.canteen.ui.theme.NavyCanteenAppTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.util.Date
import java.util.UUID

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val _isDbReady = MutableStateFlow(false)
        val isDbReady = _isDbReady.asStateFlow()

        val db = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java, "navy-canteen-db"
        ).addCallback(object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                // This callback runs on a background thread
                db.execSQL(
                    "INSERT INTO users (rowGuid, loginId, password, userName, userEmail, createdOn, role, isSystemUser, isDeleted) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    arrayOf(
                        UUID.randomUUID().toString(),
                        "admin",
                        "admin",
                        "System Administrator",
                        "admin@navy.com",
                        Date().time,
                        Role.SYSTEM_ADMINISTRATOR.intValue,
                        1,
                        0
                    )
                )
                db.execSQL(
                    "INSERT INTO users (rowGuid, loginId, password, userName, userEmail, createdOn, role, isSystemUser, isDeleted) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    arrayOf(
                        UUID.randomUUID().toString(),
                        "kitchen",
                        "kitchen",
                        "Kitchen Administrator",
                        "kitchen@navy.com",
                        Date().time,
                        Role.KITCHEN_ADMINISTRATOR.intValue,
                        1,
                        0
                    )
                )
            }
        }).fallbackToDestructiveMigration().build()

        val gson = GsonBuilder()
            .setDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ")
            .create()

        val userContextRepository = UserContextRepository(applicationContext)
        val userRepository = UserRepository(db.userDao())
        val foodMenuRepository = FoodMenuRepository(db.foodMenuDao())
        val foodMenuScheduleRepository = FoodMenuScheduleRepository(db)
        val dinerFeedbackRepository = DinerFeedbackRepository(db.dinerFeedbackDao())
        val syncRepository = SyncRepository(
            db.syncQueueDao(),
            db.userDao(),
            db.foodMenuDao(),
            db.foodMenuScheduleDao(),
            db.foodMenuScheduleItemDao(),
            gson
        )
        val syncProcessor = SyncProcessor(
            applicationContext,
            db.syncQueueDao(),
            db.userDao(),
            db.foodMenuDao(),
            db.foodMenuScheduleDao(),
            db.foodMenuScheduleItemDao(),
            db.dinerFeedbackDao(),
            gson
        )

        val viewModelFactory = ViewModelFactory(
            application,
            userRepository,
            foodMenuRepository,
            foodMenuScheduleRepository,
            dinerFeedbackRepository, 
            userContextRepository,
            syncRepository,
            syncProcessor,
            db, 
            gson
        )

        // Eagerly initialize the database, load user context, and start listening for sync events
        CoroutineScope(Dispatchers.IO).launch {
            // A simple read operation to ensure the DB is created and seeded.
            userRepository.getUsers().firstOrNull()
            // Wait for the first value from DataStore to. ensure user context is loaded.
            userContextRepository.userContext.first()

            // Once the above lines complete, the app is ready.
            _isDbReady.value = true
            syncRepository.startListening()
        }

        setContent {
            NavyCanteenAppTheme {
                val ready by isDbReady.collectAsState()
                if (ready) {
                    NavGraph(viewModelFactory = viewModelFactory)
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
        }
    }
}
