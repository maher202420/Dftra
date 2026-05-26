package com.example.data

import kotlinx.coroutines.flow.Flow

class DaftraRepository(private val db: AppDatabase) {
    val transactionDao = db.transactionDao()
    val productDao = db.productDao()
    val userDao = db.userDao()
    val settingsDao = db.settingsDao()
    val categoryDao = db.categoryDao()
    val supplierDao = db.supplierDao()

    val allTransactions: Flow<List<TransactionEntity>> = transactionDao.getAllTransactions()
    val allProducts: Flow<List<ProductEntity>> = productDao.getAllProducts()
    val allUsers: Flow<List<UserEntity>> = userDao.getAllUsers()
    val settingsFlow: Flow<SettingsEntity?> = settingsDao.getSettingsFlow()
    val allCategories: Flow<List<CategoryEntity>> = categoryDao.getAllCategories()
    val allSuppliers: Flow<List<SupplierEntity>> = supplierDao.getAllSuppliers()

    suspend fun getSettings(): SettingsEntity? = settingsDao.getSettings()
    suspend fun saveSettings(settings: SettingsEntity) = settingsDao.insertOrUpdateSettings(settings)

    // Transactions
    suspend fun insertTransaction(transaction: TransactionEntity): Long = transactionDao.insertTransaction(transaction)
    suspend fun updateTransaction(transaction: TransactionEntity) = transactionDao.updateTransaction(transaction)
    suspend fun deleteTransaction(transaction: TransactionEntity) = transactionDao.deleteTransaction(transaction)
    suspend fun getTransactionById(id: Long): TransactionEntity? = transactionDao.getTransactionById(id)

    // Products
    suspend fun insertProduct(product: ProductEntity): Long = productDao.insertProduct(product)
    suspend fun updateProduct(product: ProductEntity) = productDao.updateProduct(product)
    suspend fun deleteProduct(product: ProductEntity) = productDao.deleteProduct(product)

    // Users
    suspend fun getUserByUsername(username: String): UserEntity? = userDao.getUserByUsername(username)
    suspend fun insertUser(user: UserEntity): Long = userDao.insertUser(user)
    suspend fun updateUser(user: UserEntity) = userDao.updateUser(user)
    suspend fun deleteUser(user: UserEntity) = userDao.deleteUser(user)
    suspend fun getUserById(id: Long): UserEntity? = userDao.getUserById(id)

    // Categories
    suspend fun insertCategory(category: CategoryEntity): Long = categoryDao.insertCategory(category)
    suspend fun updateCategory(category: CategoryEntity) = categoryDao.updateCategory(category)
    suspend fun deleteCategory(category: CategoryEntity) = categoryDao.deleteCategory(category)

    // Suppliers
    suspend fun insertSupplier(supplier: SupplierEntity): Long = supplierDao.insertSupplier(supplier)
    suspend fun updateSupplier(supplier: SupplierEntity) = supplierDao.updateSupplier(supplier)
    suspend fun deleteSupplier(supplier: SupplierEntity) = supplierDao.deleteSupplier(supplier)
    suspend fun getSupplierById(id: Long): SupplierEntity? = supplierDao.getSupplierById(id)

    // Reset database to initial schema / erase
    suspend fun clearAllTransactions() {
        transactionDao.clearAll()
    }
}
