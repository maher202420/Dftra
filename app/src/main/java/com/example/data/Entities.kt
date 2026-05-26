package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerName: String,
    val totalAmount: Double,
    val paidAmount: Double,
    val debtAmount: Double,
    val items: String,
    val date: String, // YYYY-MM-DD
    val time: String, // HH:MM
    val isFullyPaid: Boolean,
    val additionalFields: String = "", // Stored as "key1:value1|key2:value2"
    val creditAmount: Double = 0.0
) {
    fun getFieldsMap(): Map<String, String> {
        if (additionalFields.isBlank()) return emptyMap()
        return additionalFields.split("|").mapNotNull {
            val idx = it.indexOf(':')
            if (idx != -1) {
                it.substring(0, idx) to it.substring(idx + 1)
            } else null
        }.toMap()
    }

    companion object {
        fun createFieldsString(map: Map<String, String>): String {
            return map.entries.joinToString("|") { "${it.key}:${it.value}" }
        }
    }
}

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val price: Double,
    val category: String, // category name
    val imageUrl: String = "" // drawable name or file path
)

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    val password: String,
    val isAdmin: Boolean,
    val permissions: String = "", // Comma-separated or permissions like "ADD,EDIT,DELETE"
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    val appName: String,
    val primaryColor: String, // e.g., "#1A237E"
    val secondaryColor: String, // e.g., "#FFD700"
    val backgroundColor: String, // e.g., "#FFFFFF"
    val logoUrl: String = "",
    val notificationsEnabled: Boolean = true,
    val customColumns: String = "" // Comma-separated names of custom columns
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nameAr: String,
    val nameEn: String,
    val iconUrl: String = ""
)

@Entity(tableName = "suppliers")
data class SupplierEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val address: String = "",
    val balance: Double = 0.0
)
