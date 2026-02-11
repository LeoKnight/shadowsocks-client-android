package com.shadow.client.ui.screen.scanner

import androidx.lifecycle.ViewModel
import com.shadow.client.core.database.entity.ServerEntity
import com.shadow.client.data.repository.ServerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class QRScannerViewModel @Inject constructor(
    private val serverRepository: ServerRepository,
) : ViewModel() {

    suspend fun addServer(server: ServerEntity): Long {
        return serverRepository.insertServer(server)
    }
}
