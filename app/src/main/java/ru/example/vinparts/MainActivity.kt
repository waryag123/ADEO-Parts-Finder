package ru.example.vinparts

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    VinPartsApp()
                }
            }
        }
    }
}

@Composable
private fun VinPartsApp() {
    var vin by rememberSaveable { mutableStateOf("") }
    var acceptedVin by rememberSaveable { mutableStateOf("") }
    var errorMessage by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "VIN Запчасти",
            style = MaterialTheme.typography.headlineMedium
        )

        Text(
            text = "Введите VIN автомобиля, чтобы начать подбор.",
            style = MaterialTheme.typography.bodyLarge
        )

        OutlinedTextField(
            value = vin,
            onValueChange = { rawValue ->
                vin = rawValue
                    .uppercase()
                    .filter { it in 'A'..'Z' || it in '0'..'9' }
                    .take(17)

                acceptedVin = ""
                errorMessage = ""
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("VIN-код") },
            supportingText = { Text("${vin.length} из 17 символов") },
            singleLine = true
        )

        Button(
            onClick = {
                if (isStandardVin(vin)) {
                    acceptedVin = vin
                    errorMessage = ""
                } else {
                    acceptedVin = ""
                    errorMessage =
                        "Введите 17 символов. В стандартном VIN не используются буквы I, O и Q."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Продолжить")
        }

        if (errorMessage.isNotEmpty()) {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error
            )
        }

        if (acceptedVin.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Формат VIN принят",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(text = acceptedVin)
                    Text(
                        text = "Каталог запчастей и цены пока не подключены. " +
                            "Приложение не показывает вымышленные детали или предложения."
                    )
                }
            }
        }

        Text(
            text = "Сейчас приложение проверяет только формат VIN и не отправляет его в интернет."
        )
    }
}

private fun isStandardVin(value: String): Boolean {
    if (value.length != 17) return false

    return value.all { character ->
        (character in 'A'..'Z' || character in '0'..'9') &&
            character != 'I' &&
            character != 'O' &&
            character != 'Q'
    }
}
