package com.madinasolution.android.cart

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.madinasolution.core.network.OrderAddressRequest
import com.madinasolution.core.network.OrderCustomerRequest
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

@Composable
fun CartSheetContent(
    state: CartUiState,
    isAuthenticated: Boolean,
    initialCustomerName: String?,
    initialCustomerEmail: String?,
    initialCustomerPhone: String?,
    onUpdateQuantity: (lineId: String, quantity: Int) -> Unit,
    onRemoveItem: (lineId: String) -> Unit,
    onClearCart: () -> Unit,
    onSetDeliveryMethod: (String) -> Unit,
    onSetShippingMethod: (String) -> Unit,
    onSetPaymentMethod: (String) -> Unit,
    onCouponInput: (String) -> Unit,
    onApplyCoupon: () -> Unit,
    onRemoveCoupon: () -> Unit,
    onRetryOptions: () -> Unit,
    onSubmitOrder: (OrderCustomerRequest, OrderAddressRequest?, String) -> Unit,
    onDismissOrderResult: () -> Unit,
) {
    var showAllShipping by remember { mutableStateOf(false) }
    var customerName by remember { mutableStateOf(initialCustomerName.orEmpty()) }
    var customerEmail by remember { mutableStateOf(initialCustomerEmail.orEmpty()) }
    var customerPhone by remember { mutableStateOf(initialCustomerPhone.orEmpty()) }
    var customerWhatsapp by remember { mutableStateOf("") }
    var recipientName by remember { mutableStateOf(initialCustomerName.orEmpty()) }
    var recipientPhone by remember { mutableStateOf(initialCustomerPhone.orEmpty()) }
    var streetAddress by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var province by remember { mutableStateOf("") }
    var postalCode by remember { mutableStateOf("") }
    var orderNotes by remember { mutableStateOf("") }

    LaunchedEffect(initialCustomerName, initialCustomerEmail, initialCustomerPhone) {
        if (customerName.isBlank()) customerName = initialCustomerName.orEmpty()
        if (customerEmail.isBlank()) customerEmail = initialCustomerEmail.orEmpty()
        if (customerPhone.isBlank()) customerPhone = initialCustomerPhone.orEmpty()
        if (recipientName.isBlank()) recipientName = initialCustomerName.orEmpty()
        if (recipientPhone.isBlank()) recipientPhone = initialCustomerPhone.orEmpty()
    }

    LaunchedEffect(state.pendingOrderRequest) {
        state.pendingOrderRequest?.let { request ->
            customerName = request.customer.name
            customerEmail = request.customer.email
            customerPhone = request.customer.phone
            customerWhatsapp = request.customer.whatsapp.orEmpty()
            recipientName = request.address?.recipientName.orEmpty()
            recipientPhone = request.address?.phone.orEmpty()
            streetAddress = request.address?.address.orEmpty()
            district = request.address?.district.orEmpty()
            city = request.address?.city.orEmpty()
            province = request.address?.province.orEmpty()
            postalCode = request.address?.postalCode.orEmpty()
            orderNotes = request.notes.orEmpty()
        }
    }

    val emailValid = EMAIL_PATTERN.matches(customerEmail.trim())
    val customerValid = customerName.trim().length >= 2 &&
        emailValid &&
        customerPhone.filter(Char::isDigit).length >= 8
    val addressValid = state.deliveryMethod != "delivery" ||
        (recipientName.trim().length >= 2 &&
            recipientPhone.filter(Char::isDigit).length >= 8 &&
            streetAddress.trim().length >= 5 &&
            city.trim().length >= 2 &&
            province.trim().length >= 2)
    val selectedPayment = state.checkoutOptions?.paymentMethods
        ?.firstOrNull { it.id == state.paymentMethodId }
    val supportedPayment = selectedPayment?.type == "bank_transfer"
    val inputEnabled = !state.isSubmitting && !state.hasPendingOrderAttempt
    val gatewayMethods = state.checkoutOptions?.paymentMethods.orEmpty()
        .filter { it.type == "gateway" }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        state.orderResult?.let { order ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pesanan berhasil dibuat", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("Nomor pesanan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(order.orderNumber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    MoneyLine("Total pesanan", order.total)
                    Text("Status: ${order.status}", style = MaterialTheme.typography.bodySmall)
                    state.orderPaymentMethod?.let { method ->
                        Text("Metode pembayaran: ${method.name}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        method.bankName?.takeIf(String::isNotBlank)?.let { Text("Bank: $it") }
                        method.accountNumber?.takeIf(String::isNotBlank)?.let { Text("Nomor rekening: $it", fontWeight = FontWeight.SemiBold) }
                        method.accountHolder?.takeIf(String::isNotBlank)?.let { Text("Atas nama: $it") }
                        method.instructions?.takeIf(String::isNotBlank)?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Text(
                        "Pembayaran belum dikonfirmasi otomatis. Simpan nomor pesanan dan ikuti instruksi pembayaran. Jangan mengirim ulang pesanan yang sama.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(onClick = onDismissOrderResult, modifier = Modifier.fillMaxWidth()) {
                        Text("Selesai")
                    }
                }
            }
            return@Column
        }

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
                TextButton(onClick = onClearCart, enabled = inputEnabled) { Text("Kosongkan") }
            }
        }

        if (state.isLoading) {
            CircularProgressIndicator()
            return@Column
        }

        if (state.hasPendingOrderAttempt) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Percobaan pesanan belum mendapat jawaban", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Aplikasi menyimpan detail pesanan secara terenkripsi. Tombol di bawah akan mengirim ulang permintaan yang sama dengan kunci yang sama. Data tidak dapat diedit sampai server mengonfirmasi hasilnya.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (state.items.isEmpty() && !state.hasPendingOrderAttempt) {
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
                                enabled = inputEnabled && item.quantity > item.minOrder,
                            ) { Text("−") }
                            Text(
                                "${item.quantity} ${item.unit}",
                                modifier = Modifier.padding(top = 10.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            TextButton(
                                onClick = { onUpdateQuantity(item.lineId, item.quantity + 1) },
                                enabled = inputEnabled && item.quantity < 1_000_000,
                            ) { Text("+") }
                        }
                        TextButton(onClick = { onRemoveItem(item.lineId) }, enabled = inputEnabled) { Text("Hapus") }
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

        Text("Data pemesan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        OutlinedTextField(
            value = customerName,
            onValueChange = { customerName = it.take(255) },
            label = { Text("Nama lengkap") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            enabled = inputEnabled,
        )
        OutlinedTextField(
            value = customerEmail,
            onValueChange = { customerEmail = it.take(255) },
            label = { Text("Email") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth(),
            enabled = inputEnabled,
        )
        OutlinedTextField(
            value = customerPhone,
            onValueChange = { customerPhone = it.filter(Char::isDigit).take(20) },
            label = { Text("Nomor telepon") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth(),
            enabled = inputEnabled,
        )
        OutlinedTextField(
            value = customerWhatsapp,
            onValueChange = { customerWhatsapp = it.filter(Char::isDigit).take(20) },
            label = { Text("WhatsApp (opsional)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth(),
            enabled = inputEnabled,
        )
        if (isAuthenticated) {
            Text(
                "Data akun terisi otomatis. Periksa kembali sebelum membuat pesanan.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                "Anda dapat memesan sebagai tamu. Gunakan email dan nomor telepon yang aktif untuk komunikasi pesanan.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Text("Metode pemenuhan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.deliveryMethod == "pickup",
                onClick = { onSetDeliveryMethod("pickup") },
                enabled = inputEnabled,
                label = { Text("Ambil sendiri") },
            )
            FilterChip(
                selected = state.deliveryMethod == "delivery",
                onClick = { onSetDeliveryMethod("delivery") },
                enabled = inputEnabled,
                label = { Text("Dikirim") },
            )
        }

        if (state.deliveryMethod == "delivery") {
            Text("Alamat pengiriman", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = recipientName,
                onValueChange = { recipientName = it.take(255) },
                label = { Text("Nama penerima") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                enabled = inputEnabled,
            )
            OutlinedTextField(
                value = recipientPhone,
                onValueChange = { recipientPhone = it.filter(Char::isDigit).take(20) },
                label = { Text("Telepon penerima") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
                enabled = inputEnabled,
            )
            OutlinedTextField(
                value = streetAddress,
                onValueChange = { streetAddress = it.take(500) },
                label = { Text("Alamat lengkap") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                enabled = inputEnabled,
            )
            OutlinedTextField(
                value = district,
                onValueChange = { district = it.take(100) },
                label = { Text("Kecamatan (opsional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                enabled = inputEnabled,
            )
            OutlinedTextField(
                value = city,
                onValueChange = { city = it.take(100) },
                label = { Text("Kabupaten / Kota") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                enabled = inputEnabled,
            )
            OutlinedTextField(
                value = province,
                onValueChange = { province = it.take(100) },
                label = { Text("Provinsi") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                enabled = inputEnabled,
            )
            OutlinedTextField(
                value = postalCode,
                onValueChange = { postalCode = it.filter(Char::isDigit).take(10) },
                label = { Text("Kode pos (opsional)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                enabled = inputEnabled,
            )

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
                            enabled = inputEnabled,
                            label = {
                                Text(
                                    "${method.name} · ${formatIdr(method.cost)}",
                                    maxLines = 2,
                                )
                            },
                        )
                    }
                    if (methods.size > 4) {
                        TextButton(onClick = { showAllShipping = !showAllShipping }, enabled = inputEnabled) {
                            Text(if (showAllShipping) "Tampilkan lebih sedikit" else "Lihat semua metode")
                        }
                    }
                }
            }
        } else {
            Text(
                "Alamat tidak diperlukan untuk pengambilan sendiri.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Text("Metode pembayaran", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        val paymentMethods = state.checkoutOptions?.paymentMethods.orEmpty()
        val bankTransferMethods = paymentMethods.filter { it.type == "bank_transfer" }
        if (bankTransferMethods.isEmpty()) {
            Text(
                "Belum ada transfer bank aktif. Metode gateway belum dapat diproses dengan aman dari aplikasi Android; gunakan checkout website atau hubungi admin.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                bankTransferMethods.forEach { method ->
                    FilterChip(
                        selected = state.paymentMethodId == method.id,
                        onClick = { onSetPaymentMethod(method.id) },
                        enabled = inputEnabled,
                        label = { Text(method.name) },
                    )
                }
            }
            selectedPayment?.let { method ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        method.bankName?.takeIf(String::isNotBlank)?.let { Text("Bank: $it") }
                        method.accountNumber?.takeIf(String::isNotBlank)?.let { Text("Rekening: $it", fontWeight = FontWeight.SemiBold) }
                        method.accountHolder?.takeIf(String::isNotBlank)?.let { Text("Atas nama: $it") }
                        method.instructions?.takeIf(String::isNotBlank)?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
            if (paymentMethods.any { it.type == "gateway" }) {
                Text(
                    "Pembayaran otomatis melalui gateway belum diaktifkan pada alur native. Pilih transfer bank atau lanjutkan melalui website.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
                enabled = inputEnabled && state.appliedCouponCode == null,
            )
            Button(
                onClick = onApplyCoupon,
                enabled = inputEnabled && state.couponInput.isNotBlank() && state.appliedCouponCode == null && !state.isQuoting,
                modifier = Modifier.padding(top = 6.dp),
            ) { Text("Pakai") }
        }
        state.appliedCouponCode?.let { code ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Kupon $code diterapkan", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = onRemoveCoupon, enabled = inputEnabled) { Text("Hapus kupon") }
            }
        }

        OutlinedTextField(
            value = orderNotes,
            onValueChange = { orderNotes = it.take(2000) },
            label = { Text("Catatan pesanan (opsional)") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
            enabled = inputEnabled,
        )

        state.optionsError?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = onRetryOptions, enabled = !state.isSubmitting && !state.hasPendingOrderAttempt) { Text("Muat ulang opsi checkout") }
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
                        if (quote.isPriceLocked) {
                            "Harga telah dikunci oleh server untuk tahap ini."
                        } else {
                            "Harga berasal dari server dan belum dikunci. Nilai akhir akan dihitung ulang saat pesanan dibuat."
                        },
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

        val canSubmit = !state.isSubmitting && if (state.hasPendingOrderAttempt) {
            true
        } else {
            !state.isQuoting &&
                state.quote != null &&
                customerValid &&
                addressValid &&
                supportedPayment &&
                (state.deliveryMethod != "delivery" || state.shippingMethodId != null)
        }

        Button(
            onClick = {
                val customer = OrderCustomerRequest(
                    name = customerName.trim(),
                    email = customerEmail.trim(),
                    phone = customerPhone.filter(Char::isDigit),
                    whatsapp = customerWhatsapp.filter(Char::isDigit).ifBlank { null },
                )
                val address = if (state.deliveryMethod == "delivery") {
                    OrderAddressRequest(
                        recipientName = recipientName.trim(),
                        phone = recipientPhone.filter(Char::isDigit),
                        address = streetAddress.trim(),
                        city = city.trim(),
                        province = province.trim(),
                        district = district.trim().ifBlank { null },
                        postalCode = postalCode.trim().ifBlank { null },
                    )
                } else null
                onSubmitOrder(customer, address, orderNotes)
            },
            enabled = canSubmit,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (state.isSubmitting) CircularProgressIndicator()
            else Text(if (state.hasPendingOrderAttempt) "Kirim ulang pesanan yang sama" else "Buat pesanan")
        }
        Text(
            "Pengiriman dan pembayaran akan divalidasi ulang oleh server. Tombol ini membuat satu pesanan; jangan menekan ulang bila jaringan sedang memproses.",
            style = MaterialTheme.typography.labelSmall,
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

private val EMAIL_PATTERN = Regex("^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
