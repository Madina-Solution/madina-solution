package com.madinasolution.android.cart

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

@Composable
fun CartSheetContent(
    state: CartUiState,
    onUpdateQuantity: (lineId: String, quantity: Int) -> Unit,
    onRemoveItem: (lineId: String) -> Unit,
    onClearCart: () -> Unit,
    onSetDeliveryMethod: (String) -> Unit,
    onSetShippingMethod: (String) -> Unit,
    onCouponInput: (String) -> Unit,
    onApplyCoupon: () -> Unit,
    onRemoveCoupon: () -> Unit,
    onRetryOptions: () -> Unit,
) {
    var showAllShipping by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text("Keranjang Anda", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "${state.items.size} baris pesanan",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (state.items.isNotEmpty()) {
                TextButton(onClick = onClearCart) { Text("Kosongkan") }
            }
        }

        if (state.isLoading) {
            CircularProgressIndicator()
            return@Column
        }

        if (state.items.isEmpty()) {
            Text(
                "Keranjang masih kosong. Pilih produk atau layanan dari katalog untuk memulai.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }

        state.items.forEachIndexed { index, item ->
            val quoteItem = state.quote?.items?.getOrNull(index)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (item.kind == "service") "LAYANAN" else "PRODUK",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    item.selectedOptions.entries.takeIf { it.isNotEmpty() }?.let { options ->
                        Text(
                            options.joinToString(" · ") { "${it.key}: ${it.value}" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    item.notes.takeIf(String::isNotBlank)?.let {
                        Text("Catatan: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            TextButton(
                                onClick = { onUpdateQuantity(item.lineId, item.quantity - 1) },
                                enabled = item.quantity > item.minOrder,
                            ) { Text("−") }
                            Text(
                                "${item.quantity} ${item.unit}",
                                modifier = Modifier.padding(top = 10.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            TextButton(
                                onClick = { onUpdateQuantity(item.lineId, item.quantity + 1) },
                                enabled = item.quantity < 1_000_000,
                            ) { Text("+") }
                        }
                        TextButton(onClick = { onRemoveItem(item.lineId) }) { Text("Hapus") }
                    }
                    quoteItem?.let {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Subtotal server", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatIdr(it.subtotal), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        Text("Metode pemenuhan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.deliveryMethod == "pickup",
                onClick = { onSetDeliveryMethod("pickup") },
                label = { Text("Ambil sendiri") },
            )
            FilterChip(
                selected = state.deliveryMethod == "delivery",
                onClick = { onSetDeliveryMethod("delivery") },
                label = { Text("Dikirim") },
            )
        }

        if (state.deliveryMethod == "delivery") {
            Text("Pilih pengiriman", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            val methods = state.checkoutOptions?.shippingMethods.orEmpty()
            if (methods.isEmpty()) {
                Text("Metode pengiriman belum tersedia.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            } else {
                val visibleMethods = if (showAllShipping) methods else methods.take(4)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    visibleMethods.forEach { method ->
                        FilterChip(
                            selected = state.shippingMethodId == method.id,
                            onClick = { onSetShippingMethod(method.id) },
                            label = {
                                Text(
                                    "${method.name} · ${formatIdr(method.cost)}",
                                    maxLines = 2,
                                )
                            },
                        )
                    }
                    if (methods.size > 4) {
                        TextButton(onClick = { showAllShipping = !showAllShipping }) {
                            Text(if (showAllShipping) "Tampilkan lebih sedikit" else "Lihat semua metode")
                        }
                    }
                }
            }
        }

        Text("Kode promo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = state.couponInput,
                onValueChange = onCouponInput,
                modifier = Modifier.weight(1f),
                singleLine = true,
                label = { Text("Kode kupon") },
                enabled = state.appliedCouponCode == null,
            )
            Button(
                onClick = onApplyCoupon,
                enabled = state.couponInput.isNotBlank() && state.appliedCouponCode == null && !state.isQuoting,
                modifier = Modifier.padding(top = 6.dp),
            ) { Text("Pakai") }
        }
        state.appliedCouponCode?.let { code ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Kupon $code diterapkan", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = onRemoveCoupon) { Text("Hapus kupon") }
            }
        }

        state.optionsError?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = onRetryOptions) { Text("Muat ulang opsi checkout") }
        }
        state.error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        if (state.isQuoting) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator()
                Text("Menghitung ulang harga dari server…", style = MaterialTheme.typography.bodySmall)
            }
        }

        state.quote?.let { quote ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Ringkasan harga", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    MoneyLine("Subtotal", quote.subtotal)
                    MoneyLine("Diskon", quote.discount)
                    MoneyLine("Ongkos kirim", quote.shippingCost)
                    Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.medium) {
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Total sementara", fontWeight = FontWeight.Bold)
                            Text(formatIdr(quote.total), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Text(
                        "Harga berasal dari server dan belum dikunci. Nilai akhir akan dihitung ulang saat pesanan dibuat.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } ?: Text(
            "Harga final akan dihitung dari server setelah pilihan checkout lengkap.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MoneyLine(label: String, amount: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(formatIdr(amount), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
}

private fun formatIdr(value: String): String {
    val amount = runCatching { BigDecimal(value) }.getOrNull() ?: return "—"
    return NumberFormat.getCurrencyInstance(Locale("id", "ID")).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 2
    }.format(amount)
}
