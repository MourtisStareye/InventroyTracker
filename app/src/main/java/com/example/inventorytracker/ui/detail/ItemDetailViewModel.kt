package com.example.inventorytracker.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.inventorytracker.data.local.entity.InventoryItem
import com.example.inventorytracker.data.repository.InventoryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Distinguishes "still reading the database" from "the item does not exist". */
sealed interface ItemDetailState {
    data object Loading : ItemDetailState
    data class Loaded(val item: InventoryItem?) : ItemDetailState
}

class ItemDetailViewModel(
    private val repository: InventoryRepository,
    private val itemId: Long
) : ViewModel() {

    val state: StateFlow<ItemDetailState> = repository.getItemByIdFlow(itemId)
        .map<InventoryItem?, ItemDetailState> { ItemDetailState.Loaded(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ItemDetailState.Loading
        )

    private val currentItem: InventoryItem?
        get() = (state.value as? ItemDetailState.Loaded)?.item

    fun updateQuantity(delta: Int) {
        if (currentItem == null) return
        viewModelScope.launch {
            repository.adjustQuantity(itemId, delta)
        }
    }

    fun deleteItem(onDeleted: () -> Unit) {
        if (currentItem == null) return
        viewModelScope.launch {
            repository.deleteItemById(itemId)
            onDeleted()
        }
    }

    class Factory(
        private val repository: InventoryRepository,
        private val itemId: Long
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ItemDetailViewModel::class.java)) {
                return ItemDetailViewModel(repository, itemId) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
