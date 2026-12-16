package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "local_menu_dishes")
data class LocalMenuDishEntity(
    @PrimaryKey val id: String,
    val name: String,
    val counterName: String,
    val description: String,
    val price: Int,
    val originalPrice: Int,
    val prepMinutes: Int,
    val rating: Double,
    val veg: Boolean,
    val category: String,
    val badgeText: String?,
    val imageUrl: String,
    val imageKey: String,
    val specialOffer: Boolean,
    val available: Boolean,
    val sortOrder: Int,
)

@Entity(tableName = "local_student_profiles")
data class LocalStudentProfileEntity(
    @PrimaryKey val userId: String,
    val displayName: String,
    val email: String,
    val phoneNumber: String,
    val profilePhotoUri: String,
    val themeMode: String,
    val campusName: String,
    val rollNumber: String,
    val hostel: String,
    val favouriteDishIdsJson: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
)

@Entity(tableName = "local_canteen_orders")
data class LocalCanteenOrderEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val orderCode: String,
    val tokenNumber: String,
    val campusName: String,
    val counterName: String,
    val status: String,
    val pickupSlot: String,
    val estimatedMinutes: Long,
    val paymentMethod: String,
    val paymentStatus: String,
    val paymentReference: String,
    val upiId: String,
    val couponCode: String,
    val cookingInstructions: String,
    val itemSubtotal: Long,
    val couponDiscount: Long,
    val totalPaid: Long,
    val itemsJson: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
)

@Dao
interface CampusBiteDao {
    // Menu Dishes CRUD (Admin + Student live sync)
    @Query("SELECT * FROM local_menu_dishes ORDER BY sortOrder ASC, name ASC")
    fun observeAllDishes(): Flow<List<LocalMenuDishEntity>>

    @Query("SELECT COUNT(*) FROM local_menu_dishes")
    suspend fun getDishCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDishes(dishes: List<LocalMenuDishEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissingDishes(dishes: List<LocalMenuDishEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDish(dish: LocalMenuDishEntity)

    @Query("UPDATE local_menu_dishes SET available = :available WHERE id = :dishId")
    suspend fun updateDishAvailability(dishId: String, available: Boolean)

    @Query("DELETE FROM local_menu_dishes WHERE id = :dishId")
    suspend fun deleteDishById(dishId: String)

    // Student Profile
    @Query("SELECT * FROM local_student_profiles WHERE userId = :userId LIMIT 1")
    fun observeProfile(userId: String): Flow<LocalStudentProfileEntity?>

    @Query("SELECT * FROM local_student_profiles WHERE userId = :userId LIMIT 1")
    suspend fun getProfileOnce(userId: String): LocalStudentProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: LocalStudentProfileEntity)

    @Query("UPDATE local_student_profiles SET favouriteDishIdsJson = :favouritesJson, updatedAtMillis = :updatedAt WHERE userId = :userId")
    suspend fun updateFavourites(userId: String, favouritesJson: String, updatedAt: Long)

    @Query("UPDATE local_student_profiles SET campusName = :campusName, updatedAtMillis = :updatedAt WHERE userId = :userId")
    suspend fun updateCampus(userId: String, campusName: String, updatedAt: Long)

    @Query("UPDATE local_student_profiles SET profilePhotoUri = :photoUri, updatedAtMillis = :updatedAt WHERE userId = :userId")
    suspend fun updateProfilePhoto(userId: String, photoUri: String, updatedAt: Long)

    @Query("UPDATE local_student_profiles SET themeMode = :themeMode, updatedAtMillis = :updatedAt WHERE userId = :userId")
    suspend fun updateThemeMode(userId: String, themeMode: String, updatedAt: Long)

    @Query(
        "UPDATE local_student_profiles SET displayName = :displayName, email = :email, " +
            "phoneNumber = :phoneNumber, campusName = :campusName, rollNumber = :rollNumber, " +
            "hostel = :hostel, updatedAtMillis = :updatedAt WHERE userId = :userId"
    )
    suspend fun updateProfileDetails(
        userId: String,
        displayName: String,
        email: String,
        phoneNumber: String,
        campusName: String,
        rollNumber: String,
        hostel: String,
        updatedAt: Long,
    )

    // Orders & Payments
    @Query("SELECT * FROM local_canteen_orders WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeOrders(userId: String): Flow<List<LocalCanteenOrderEntity>>

    @Query("SELECT * FROM local_canteen_orders WHERE id = :orderId AND userId = :userId LIMIT 1")
    suspend fun getOrderById(userId: String, orderId: String): LocalCanteenOrderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: LocalCanteenOrderEntity)

    @Query("UPDATE local_canteen_orders SET status = :status, estimatedMinutes = :estimatedMinutes, updatedAtMillis = :updatedAt WHERE id = :orderId AND userId = :userId")
    suspend fun updateOrderStage(
        userId: String,
        orderId: String,
        status: String,
        estimatedMinutes: Long,
        updatedAt: Long,
    )

    @Query(
        "UPDATE local_canteen_orders SET status = 'CANCELLED', estimatedMinutes = 0, " +
            "updatedAtMillis = :updatedAt " +
            "WHERE id = :orderId AND userId = :userId AND status IN ('RECEIVED', 'ACCEPTED')"
    )
    suspend fun cancelOrderAtomically(
        userId: String,
        orderId: String,
        updatedAt: Long,
    ): Int

    @Query(
        "UPDATE local_canteen_orders SET paymentStatus = :paymentStatus, " +
            "paymentReference = COALESCE(:paymentReference, paymentReference), " +
            "updatedAtMillis = :updatedAt WHERE id = :orderId AND userId = :userId"
    )
    suspend fun updatePaymentStatus(
        userId: String,
        orderId: String,
        paymentStatus: String,
        paymentReference: String?,
        updatedAt: Long,
    )
}

@Database(
    entities = [
        LocalMenuDishEntity::class,
        LocalStudentProfileEntity::class,
        LocalCanteenOrderEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class CampusBiteDatabase : RoomDatabase() {
    abstract fun campusBiteDao(): CampusBiteDao

    companion object {
        @Volatile
        private var INSTANCE: CampusBiteDatabase? = null

        fun getInstance(context: Context): CampusBiteDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CampusBiteDatabase::class.java,
                    "campusbite_local.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
