package com.sejusa.hacknplanfeedback.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentDataType
import androidx.compose.ui.semantics.contentDataType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun LoginScreen(viewModel: LoginViewModel) {
    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Text("Entra con tu API key", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Créala en la web de HacknPlan: tu avatar > Settings > API > Create. " +
                "Marca Projects Read, Work Items Read y Work Items Write.",
        )
        OutlinedTextField(
            value = viewModel.key,
            onValueChange = { viewModel.key = it },
            // Sin autorrelleno: le pasaría la key a un gestor de contraseñas externo.
            modifier = Modifier.fillMaxWidth().semantics { contentDataType = ContentDataType.None },
            label = { Text("API key") },
            supportingText = { Text(viewModel.error ?: "Se guarda cifrada en este móvil.") },
            isError = viewModel.error != null,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { viewModel.login() }),
            singleLine = true,
        )
        Button(viewModel::login, Modifier.fillMaxWidth(), enabled = viewModel.key.isNotBlank() && !viewModel.loading) {
            Text(if (viewModel.loading) "Comprobando…" else "Entrar")
        }
    }
}
