package ru.example.vinparts

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.net.URLEncoder

private data class VehicleInfo(
    val make: String,
    val model: String,
    val year: String,
    val trim: String,
    val engine: String
)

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
    var vehicle by remember { mutableStateOf<VehicleInfo?>(null) }
    var errorMessage by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "VIN Запчасти",
            style = MaterialTheme.typography.headlineMedium
        )

        Text("Введите VIN. Приложение отправит его в интернет-сервис для расшифровки автомобиля.")

        OutlinedTextField(
            value = vin,
            onValueChange = { value ->
                vin = value
                    .uppercase()
                    .filter { it in 'A'..'Z' || it in '0'..'9' }
                    .take(17)

                vehicle = null
                errorMessage = ""
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("VIN-код") },
            supportingText = { Text("${vin.length} из 17 символов") },
            singleLine = true,
            enabled = !loading
        )

        Button(
            onClick = {
                val requestedVin = vin.trim().uppercase()

                if (!isStandardVin(requestedVin)) {
                    errorMessage =
                        "Введите стандартный VIN из 17 символов. Буквы I, O и Q не используются."
                    vehicle = null
                } else {
                    vin = requestedVin
                    errorMessage = ""
                    vehicle = null
                    loading = true

                    scope.launch {
                        try {
                            vehicle = decodeVinOnline(requestedVin)
                        } catch (e: Exception) {
                            errorMessage = when (e) {
                                is UnknownHostException ->
                                    "Нет подключения к интернету."

                                is SocketTimeoutException ->
                                    "Интернет-сервис не ответил за 15 секунд."

                                else ->
                                    e.message ?: "Не удалось получить данные по VIN."
                            }
                        } finally {
                            loading = false
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !loading
        ) {
            Text(if (loading) "Идёт поиск..." else "Найти автомобиль по VIN")
        }

        if (loading) {
            CircularProgressIndicator()
            Text("Отправляю запрос в интернет...")
        }

        if (errorMessage.isNotBlank()) {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error
            )
        }

        vehicle?.let { info ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Ответ получен из интернета",
                        style = MaterialTheme.typography.titleMedium
                    )

                    if (info.make.isNotBlank()) Text("Марка: ${info.make}")
                    if (info.model.isNotBlank()) Text("Модель: ${info.model}")
                    if (info.year.isNotBlank()) Text("Год: ${info.year}")
                    if (info.trim.isNotBlank()) Text("Комплектация: ${info.trim}")
                    if (info.engine.isNotBlank()) Text("Двигатель: ${info.engine}")

                    Text("Источник: публичный сервис NHTSA vPIC.")
                    Text("Это расшифровка автомобиля, а не каталог деталей и не цены.")
                }
            }
        }

        Text(
            text = "Для поиска конкретной запчасти по каталогам и ценам в рублях " +
                "нужно отдельно подключить каталог деталей и API магазинов или агрегатора."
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

private suspend fun decodeVinOnline(vin: String): VehicleInfo =
    withContext(Dispatchers.IO) {
        val encodedVin = URLEncoder.encode(vin, "UTF-8")
        val url =
            "https://vpic.nhtsa.dot.gov/api/vehicles/DecodeVinValuesExtended/" +
                "$encodedVin?format=json"

        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
        }

        try {
            val statusCode = connection.responseCode
            val stream = if (statusCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val response = stream
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                .orEmpty()

            if (statusCode !in 200..299) {
                throw IllegalStateException("Сервис VIN вернул ошибку HTTP $statusCode.")
            }

            val results = JSONObject(response).optJSONArray("Results")
                ?: throw IllegalStateException("Сервис вернул неожиданный ответ.")

            val item = results.optJSONObject(0)
                ?: throw IllegalStateException("Сервис не вернул данные по VIN.")

            val make = item.cleanString("Make")
            val model = item.cleanString("Model")
            val year = item.cleanString("ModelYear")
            val trim = item.cleanString("Trim")

            val engine = listOfNotNull(
                item.cleanString("DisplacementL")
                    .takeIf { it.isNotBlank() }
                    ?.let { "$it л" },
                item.cleanString("EngineCylinders")
                    .takeIf { it.isNotBlank() }
                    ?.let { "$it цилиндров" }
            ).joinToString(", ")

            if (make.isBlank() && model.isBlank() && year.isBlank()) {
                throw IllegalStateException(
                    "Сервис не распознал этот VIN. Возможно, в его базе нет данных " +
                        "по этому автомобилю или региону."
                )
            }

            VehicleInfo(
                make = make,
                model = model,
                year = year,
                trim = trim,
                engine = engine
            )
        } finally {
            connection.disconnect()
        }
    }

private fun JSONObject.cleanString(key: String): String {
    val value = optString(key, "").trim()

    return if (
        value.isBlank() ||
        value.equals("null", ignoreCase = true) ||
        value.equals("Not Applicable", ignoreCase = true) ||
        value == "0"
    ) {
        ""
    } else {
        value
    }
}
