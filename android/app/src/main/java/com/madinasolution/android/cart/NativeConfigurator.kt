package com.madinasolution.android.cart

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.madinasolution.core.network.CatalogDetail
import java.util.UUID

@Composable
fun NativeConfigurator(
    detail: CatalogDetail,
    kind: String,
    onAdd: (CartItemDraft) -> Unit,
) {
    val minimum = (detail.minOrder ?: 1).coerceAtLeast(1)
    var quantity by remember(detail.id) { mutableIntStateOf(minimum) }
    val options = detail.options.orEmpty()
    val defaults = remember(detail.id, options) {
        options.mapNotNull { option ->
            option.defaultValue?.let { option.key to it }
        }.toMap()
    }
    var selectedOptions by remember(detail.id, defaults) { mutableStateOf(defaults) }
    var notes by remember(detail.id) { mutableStateOf("") }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (options.isNotEmpty()) {
            Text("Sesuaikan spesifikasi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            options.forEach { option ->
                val current = selectedOptions[option.key].orEmpty()
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        option.name + if (option.required) " · wajib" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    option.helpText?.takeIf(String::isNotBlank)?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    when (option.type) {
                        "select", "radio" -> {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                option.values.orEmpty().forEach { value ->
                                    FilterChip(
                                        selected = current == value.value,
                                        onClick = { selectedOptions = selectedOptions + (option.key to value.value) },
                                        label = {
                                            Text(
                                                value.label + (value.priceModifier?.takeIf { it != 0.0 }?.let {
                                                    " (+Rp ${formatModifier(it)})"
                                                } ?: ""),
                                            )
                                        },
                                    )
                                }
                            }
                        }
                        "checkbox" -> {
                            FilterChip(
                                selected = current == "true",
                                onClick = { selectedOptions = selectedOptions + (option.key to if (current == "true") "false" else "true") },
                                label = { Text(option.placeholder ?: "Aktifkan pilihan ini") },
                            )
                        }
                        "file" -> {
                            Text(
                                "Lampiran file desain belum didukung pada aplikasi Android. Unggah file melalui website sebelum mengirim pesanan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        "textarea" -> OutlinedTextField(
                            value = current,
                            onValueChange = { selectedOptions = selectedOptions + (option.key to it.take(1000)) },
                            label = { Text(option.placeholder ?: option.name) },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                        )
                        else -> OutlinedTextField(
                            value = current,
                            onValueChange = { selectedOptions = selectedOptions + (option.key to it.take(255)) },
                            label = { Text(option.placeholder ?: option.name) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (option.type == "number") KeyboardType.Decimal else KeyboardType.Text,
                            ),
                        )
                    }
                }
            }
        }

        Text("Jumlah", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(
                selected = false,
                onClick = { if (quantity > minimum) quantity -= 1 },
                enabled = quantity > minimum,
                label = { Text("−") },
            )
            Text("$quantity ${detail.unit ?: if (kind == "service") "paket" else "pcs"}", fontWeight = FontWeight.SemiBold)
            FilterChip(
                selected = false,
                onClick = { if (quantity < 1_000_000) quantity += 1 },
                enabled = quantity < 1_000_000,
                label = { Text("+") },
            )
            Text("Minimum $minimum", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it.take(1000) },
            label = { Text("Catatan (opsional)") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
        )

        val requiredOptionsComplete = options.all { option ->
            val value = selectedOptions[option.key]
            if (!option.required) true
            else if (option.type == "checkbox") value == "true"
            else option.type != "file" && !value.isNullOrBlank()
        }
        val hasUnsupportedRequiredFile = options.any { it.type == "file" && it.required }

        Button(
            onClick = {
                onAdd(
                    CartItemDraft(
                        lineId = UUID.randomUUID().toString(),
                        productId = if (kind == "product") detail.id else null,
                        serviceId = if (kind == "service") detail.id else null,
                        kind = kind,
                        name = detail.name,
                        slug = detail.slug,
                        imageUrl = detail.imageUrl,
                        unit = detail.unit ?: if (kind == "service") {
                            if (detail.fulfillmentType == "digital") "paket" else "project"
                        } else "pcs",
                        minOrder = minimum,
                        quantity = quantity,
                        selectedOptions = selectedOptions,
                        notes = notes,
                    ),
                )
            },
            enabled = requiredOptionsComplete && !hasUnsupportedRequiredFile,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Tambah ke keranjang")
        }
        if (!requiredOptionsComplete && !hasUnsupportedRequiredFile) {
            Text("Lengkapi opsi yang wajib diisi sebelum menambahkan item.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
        }
    }
}

private fun formatModifier(value: Double): String =
    java.text.NumberFormat.getIntegerInstance(java.util.Locale("id", "ID")).format(value)
