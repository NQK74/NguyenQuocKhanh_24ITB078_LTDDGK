package com.example.androidgk.presentation.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.androidgk.data.models.ManagedUser
import com.example.androidgk.data.storage.LocalImageStorage
import com.example.androidgk.presentation.viewmodels.UserManagementViewModel

@Composable
fun UserAddEditScreen(
    viewModel: UserManagementViewModel,
    user: ManagedUser? = null,
    canEditRole: Boolean = true,
    onUserSaved: (() -> Unit)? = null,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    var username by remember { mutableStateOf(user?.username ?: "") }
    var password by remember { mutableStateOf(user?.password ?: "") }
    var role by remember { mutableStateOf(user?.role ?: "user") }
    var filePath by remember { mutableStateOf(user?.filePath ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val oldPath = filePath
            val result = LocalImageStorage.saveUserImage(context, uri)
            result.onSuccess { savedPath ->
                filePath = savedPath
                if (oldPath.isNotBlank() && oldPath != savedPath) {
                    LocalImageStorage.deleteLocalImage(oldPath)
                }
                error = null
            }
            result.onFailure { e ->
                error = e.message ?: "Lưu ảnh thất bại"
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = if (user == null) "Thêm user" else "Sửa user",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        if (!error.isNullOrBlank() || !uiState.error.isNullOrBlank()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Text(
                    text = error ?: uiState.error ?: "",
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .padding(bottom = 16.dp)
        ) {
            if (filePath.isNotBlank()) {
                AsyncImage(
                    model = filePath,
                    contentDescription = "user image",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(48.dp))
                    Text("Chưa có ảnh")
                }
            }
        }

        Button(
            onClick = { imagePickerLauncher.launch("image/*") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Text("Chọn ảnh user")
        }

        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("Username") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            enabled = !uiState.isLoading
        )

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            enabled = !uiState.isLoading
        )

        Text(
            text = "Role: $role",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        )

        if (canEditRole) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = role == "user", onClick = { role = "user" }, enabled = !uiState.isLoading)
                    Text(text = "User")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = role == "admin", onClick = { role = "admin" }, enabled = !uiState.isLoading)
                    Text(text = "Admin")
                }
            }
        } else {
            // Keep spacing consistent when role editing is locked.
            Column(modifier = Modifier.padding(bottom = 24.dp)) {}
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(onClick = onNavigateBack, modifier = Modifier.weight(1f), enabled = !uiState.isLoading) {
                Text("Hủy")
            }

            Button(
                onClick = {
                    val payload = ManagedUser(
                        id = user?.id ?: "",
                        username = username.trim(),
                        password = password,
                        role = role,
                        filePath = filePath
                    )

                    if (user == null) {
                        viewModel.createUser(payload) {
                            onUserSaved?.invoke()
                            onNavigateBack()
                        }
                    } else {
                        viewModel.updateUser(payload, shouldReloadUsers = canEditRole) {
                            onUserSaved?.invoke()
                            onNavigateBack()
                        }
                    }
                },
                modifier = Modifier.weight(1f),
                enabled = !uiState.isLoading && username.isNotBlank() && (user != null || password.isNotBlank())
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text(if (user == null) "Thêm" else "Lưu")
                }
            }
        }
    }
}
