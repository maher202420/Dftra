package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        TransactionEntity::class,
        ProductEntity::class,
        UserEntity::class,
        SettingsEntity::class,
        CategoryEntity::class,
        SupplierEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun productDao(): ProductDao
    abstract fun userDao(): UserDao
    abstract fun settingsDao(): SettingsDao
    abstract fun categoryDao(): CategoryDao
    abstract fun supplierDao(): SupplierDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "daftra_database"
                )
                .fallbackToDestructiveMigration()
                .addCallback(DatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateDatabase(database)
                }
            }
        }

        private suspend fun populateDatabase(db: AppDatabase) {
            // 1. App Settings
            db.settingsDao().insertOrUpdateSettings(
                SettingsEntity(
                    id = 1,
                    appName = "تطبيق الماهر للحسابات - Maher Accounting App",
                    primaryColor = "#1A237E",
                    secondaryColor = "#FFD700",
                    backgroundColor = "#FFFFFF",
                    logoUrl = "",
                    notificationsEnabled = true,
                    customColumns = "الملاحظات" // Option for some note or custom extra info
                )
            )

            // 2. Default Admin User
            db.userDao().insertUser(
                UserEntity(
                    username = "WAM2026",
                    password = "123456",
                    isAdmin = true,
                    permissions = "ALL",
                )
            )
            // Storing the secondary password in UserEntity or separate mechanism?
            // The secondary password "123456" is for the admin. Let's make sure it's also stored,
            // we can list it as a secondary user or store it in Settings/Prefs.
            // Let's also create backup password in users DB or settings!
            // Let's add standard user:
            db.userDao().insertUser(
                UserEntity(
                    username = "موظف 1",
                    password = "123",
                    isAdmin = false,
                    permissions = "ADD,EDIT",
                )
            )

            // 3. Default Categories
            val cat1 = db.categoryDao().insertCategory(CategoryEntity(nameAr = "مواد غذائية", nameEn = "Groceries", iconUrl = "shopping_basket"))
            val cat2 = db.categoryDao().insertCategory(CategoryEntity(nameAr = "منظفات", nameEn = "Detergents", iconUrl = "cleaning_services"))
            val cat3 = db.categoryDao().insertCategory(CategoryEntity(nameAr = "قرطاسية", nameEn = "Stationery", iconUrl = "menu_book"))
            val cat4 = db.categoryDao().insertCategory(CategoryEntity(nameAr = "ملابس", nameEn = "Clothing", iconUrl = "checkroom"))

            // 4. Default Products
            db.productDao().insertProduct(ProductEntity(name = "حليب كامل الدسم", price = 5.5, category = "مواد غذائية"))
            db.productDao().insertProduct(ProductEntity(name = "أرز بسمتي 5 كجم", price = 45.0, category = "مواد غذائية"))
            db.productDao().insertProduct(ProductEntity(name = "صابون غسيل الصحون", price = 12.0, category = "منظفات"))
            db.productDao().insertProduct(ProductEntity(name = "دفتر 100 ورقة", price = 3.5, category = "قرطاسية"))
            db.productDao().insertProduct(ProductEntity(name = "قميص قطن رجالي", price = 85.0, category = "ملابس"))

            // 5. Default Transactions to show a rich table out-of-the-box
            db.transactionDao().insertTransaction(
                TransactionEntity(
                    customerName = "أحمد محمد سالم",
                    totalAmount = 150.0,
                    paidAmount = 100.0,
                    debtAmount = 50.0,
                    items = "أرز بسمتي 5 كجم (1), صابون غسيل الصحون (2)",
                    date = "2026-05-26",
                    time = "14:30",
                    isFullyPaid = false,
                    additionalFields = "الملاحظات:الدفع نهاية الشهر"
                )
            )
            db.transactionDao().insertTransaction(
                TransactionEntity(
                    customerName = "ياسين علي التميمي",
                    totalAmount = 250.0,
                    paidAmount = 250.0,
                    debtAmount = 0.0,
                    items = "قميص قطن رجالي (2), حليب كامل الدسم (4)",
                    date = "2026-05-26",
                    time = "16:15",
                    isFullyPaid = true,
                    additionalFields = "الملاحظات:مستلم ومغلف كهدية"
                )
            )
            db.transactionDao().insertTransaction(
                TransactionEntity(
                    customerName = "سارة عبد الله الفضلي",
                    totalAmount = 18.5,
                    paidAmount = 10.0,
                    debtAmount = 8.5,
                    items = "دفتر 100 ورقة (3), حليب كامل الدسم (1)",
                    date = "2026-05-25",
                    time = "10:00",
                    isFullyPaid = false,
                    additionalFields = "الملاحظات:رصيد سابق"
                )
            )

            // 6. Default Suppliers
            db.supplierDao().insertSupplier(
                SupplierEntity(
                    name = "شركة المراعي المحدودة",
                    phone = "920000244",
                    address = "الرياض، المملكة العربية السعودية",
                    balance = 12500.0
                )
            )
            db.supplierDao().insertSupplier(
                SupplierEntity(
                    name = "مؤسسة التموين الغذائي العربي",
                    phone = "0114059341",
                    address = "جدة، حي الشرفية",
                    balance = 3450.0
                )
            )
        }
    }
}
