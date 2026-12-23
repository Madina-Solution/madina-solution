package com.madinasolution.android

import android.animation.ValueAnimator
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.madinasolution.android.account.AccountSheetContent
import com.madinasolution.android.account.AuthViewModel
import com.madinasolution.android.cart.CartSheetContent
import com.madinasolution.android.cart.CartViewModel
import com.madinasolution.android.cart.NativeConfigurator
import com.madinasolution.android.catalog.CatalogState
import com.madinasolution.android.catalog.CatalogDetailState
import com.madinasolution.android.catalog.CatalogViewModel
import com.madinasolution.android.ui.CatalogEmptyState
import com.madinasolution.android.ui.CatalogLoadingSkeleton
import com.madinasolution.core.network.CatalogItem
import kotlinx.coroutines.launch
import dagger.hilt.android.AndroidEntryPoint
import java.text.NumberFormat
import java.util.Locale

private val Brand = Color(0xFFE8590C)
private val Gold = Color(0xFFC89B52)
private val LightCanvas = Color(0xFFFFF7ED)
private val LightTint = Color(0xFFFFEBDD)
private val DarkCanvas = Color(0xFF171512)
private val DarkSurface = Color(0xFF24211D)
private val DarkTint = Color(0xFF3B2B20)
private val MutedInk = Color(0xFF65736D)

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { MadinaTheme { CatalogScreen() } }
    }
}

@Composable
private fun MadinaTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val scheme = if (dark) {
        darkColorScheme(
            primary = Color(0xFFFF8A45), onPrimary = Color(0xFF351300), secondary = Color(0xFFE2BD7E),
            background = DarkCanvas, surface = DarkSurface, onSurface = Color(0xFFF2EEE8),
            surfaceVariant = DarkTint, onSurfaceVariant = Color(0xFFD4C8BC),
            error = Color(0xFFFFB4AB),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFFC44D0A), onPrimary = Color.White, secondary = Color(0xFF805A10),
            background = LightCanvas, surface = Color.White, onSurface = Color(0xFF1A1A1A),
            surfaceVariant = LightTint, onSurfaceVariant = MutedInk,
            error = Color(0xFFB3261E),
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatalogScreen(
    viewModel: CatalogViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel(),
    cartViewModel: CartViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val accountState by authViewModel.state.collectAsStateWithLifecycle()
    val cartState by cartViewModel.state.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val kind by viewModel.kind.collectAsStateWithLifecycle()
    val detailState by viewModel.detail.collectAsStateWithLifecycle()
    val supportWhatsApp = (state as? CatalogState.Ready)?.supportWhatsApp.orEmpty()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    var selected by remember { mutableStateOf<CatalogItem?>(null) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var showCartSheet by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(painter = painterResource(id = R.mipmap.ic_launcher), contentDescription = null, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("MADINA SOLUTION", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                        Text("Creative business partner", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } },
                actions = {
                    IconButton(
                        onClick = { selected = null; showAccountSheet = false; showCartSheet = true },
                        modifier = Modifier.semantics { contentDescription = "Keranjang belanja" },
                    ) {
                        Icon(Icons.Outlined.ShoppingCart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(
                        onClick = { selected = null; showCartSheet = false; showAccountSheet = true },
                        modifier = Modifier.semantics { contentDescription = "Akun pelanggan" },
                    ) {
                        Icon(Icons.Outlined.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { openSupport(context, supportWhatsApp) }, modifier = Modifier.semantics { contentDescription = "Hubungi Madina Solution" }) {
                        Icon(Icons.Outlined.Chat, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { insets ->
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(insets),
            contentAlignment = Alignment.TopCenter,
        ) {
        val contentWidth = maxWidth.coerceAtMost(720.dp)
        LazyColumn(
            modifier = Modifier.width(contentWidth),
            state = listState,
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Surface(shape = RoundedCornerShape(28.dp), color = Color(0xFFB84208), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.background(Brush.linearGradient(listOf(Color(0xFFC84808), Color(0xFF9E3500)))).padding(horizontal = 22.dp, vertical = 24.dp)) {
                        Text("IDEA, MADE REAL.", color = Color(0xFFE2C48E), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        Spacer(Modifier.height(10.dp))
                        Text("Bawa brand Anda\nselangkah lebih maju.", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(10.dp))
                        Text("Temukan produk cetak dan layanan kreatif yang sesuai kebutuhan bisnis Anda.", color = Color(0xFFD4E1DA), style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(18.dp))
                        Button(
                            onClick = { scope.launch {
                                if (ValueAnimator.areAnimatorsEnabled()) listState.animateScrollToItem(1)
                                else listState.scrollToItem(1)
                            } },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFFC44D0A)),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Text("Jelajahi katalog", fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = viewModel::search,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Cari produk atau layanan") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { viewModel.search("") }) { Icon(Icons.Filled.Close, contentDescription = "Hapus pencarian") } },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                )
            }
            item {
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 2.dp)) {
                    items(listOf("all" to "Semua", "products" to "Produk", "services" to "Layanan")) { (value, label) ->
                        FilterChip(selected = kind == value, onClick = { viewModel.selectKind(value) }, label = { Text(label) })
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text("Pilihan untuk Anda", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        val loadedCount = (state as? CatalogState.Ready)?.items?.size
                        Text(loadedCount?.let { "$it pilihan dimuat" } ?: "Katalog terkini dari Madina Solution", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            when (val content = state) {
                CatalogState.Loading -> item { CatalogLoadingSkeleton() }
                is CatalogState.Failed -> item {
                    Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Katalog belum dapat dimuat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(content.message, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = viewModel::refresh) { Text("Coba lagi") }
                    }
                }
                is CatalogState.Ready -> if (content.items.isEmpty()) {
                    item { CatalogEmptyState(query, onClear = { viewModel.search("") }) }
                } else {
                    items(content.items, key = { "${it.kind}-${it.id}" }) { item ->
                        CatalogCard(item, onClick = {
                            showAccountSheet = false
                            selected = item
                            viewModel.loadDetail(item)
                        })
                    }
                    if (content.hasMore) {
                        item(key = "catalog-load-more") {
                            TextButton(onClick = viewModel::loadMore, enabled = !content.loadingMore, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                                if (content.loadingMore) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text("Memuat pilihan…")
                                } else {
                                    Text("Tampilkan pilihan lainnya")
                                    Spacer(Modifier.width(8.dp))
                                    Icon(Icons.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
            item { SupportCard(supportWhatsApp) }
        }
        }
    }
    if (showAccountSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAccountSheet = false; authViewModel.clearError() },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            AccountSheetContent(
                state = accountState,
                onLogin = authViewModel::login,
                onRegister = authViewModel::register,
                onLogout = authViewModel::logout,
                onRefresh = authViewModel::refresh,
                onClearError = authViewModel::clearError,
            )
        }
    }

    if (showCartSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCartSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            CartSheetContent(
                state = cartState,
                isAuthenticated = accountState.user != null,
                initialCustomerName = accountState.user?.name,
                initialCustomerEmail = accountState.user?.email,
                initialCustomerPhone = accountState.user?.phone,
                onUpdateQuantity = cartViewModel::updateQuantity,
                onRemoveItem = cartViewModel::removeItem,
                onClearCart = cartViewModel::clearCart,
                onSetDeliveryMethod = cartViewModel::setDeliveryMethod,
                onSetShippingMethod = cartViewModel::setShippingMethod,
                onSetPaymentMethod = cartViewModel::setPaymentMethod,
                onCouponInput = cartViewModel::updateCouponInput,
                onApplyCoupon = cartViewModel::applyCoupon,
                onRemoveCoupon = cartViewModel::removeCoupon,
                onRetryOptions = cartViewModel::retryOptions,
                onSubmitOrder = cartViewModel::submitOrder,
                onDismissOrderResult = cartViewModel::dismissOrderResult,
            )
        }
    }

    selected?.let { item ->
        ModalBottomSheet(
            onDismissRequest = { selected = null; viewModel.clearDetail() },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            val detail = (detailState as? CatalogDetailState.Ready)?.response?.item
            val detailSupportNumber = (detailState as? CatalogDetailState.Ready)?.response?.supportWhatsApp
                ?.takeIf(String::isNotBlank) ?: supportWhatsApp
            Column(Modifier.fillMaxWidth().fillMaxHeight(0.88f).imePadding()) {
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp).padding(top = 4.dp, bottom = 16.dp),
                ) {
                Text(if (item.kind == "product") "PRODUK" else "LAYANAN", color = Gold, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Spacer(Modifier.height(8.dp))
                Text(detail?.name ?: item.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                val description = detail?.description?.takeIf(String::isNotBlank)
                    ?: detail?.shortDescription?.takeIf(String::isNotBlank)
                    ?: item.description?.takeIf(String::isNotBlank)
                Text(description ?: "Detail selengkapnya dapat ditanyakan kepada tim Madina Solution.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                Text(priceLabel(item), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                when (detailState) {
                    CatalogDetailState.Loading -> Box(Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                    CatalogDetailState.Failed -> Text("Spesifikasi belum tersedia. Anda tetap dapat menghubungi tim kami.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    is CatalogDetailState.Ready -> {
                        detail?.let { detailItem ->
                            val gallery = (listOfNotNull(detailItem.imageUrl) + detailItem.images.orEmpty()).distinct()
                            if (gallery.isNotEmpty()) {
                                Spacer(Modifier.height(14.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(end = 4.dp)) {
                                    items(gallery) { image ->
                                        AsyncImage(model = image, contentDescription = "Foto ${detailItem.name}", contentScale = ContentScale.Crop,
                                            modifier = Modifier.width(280.dp).height(190.dp).clip(RoundedCornerShape(18.dp)))
                                    }
                                }
                            }
                        }
                        detail?.let { detailItem ->
                            val orderInfo = listOfNotNull(
                                detailItem.minOrder?.let { "Minimum $it ${detailItem.unit ?: "unit"}" },
                                detailItem.productionDays?.let { "Produksi sekitar $it hari" },
                                detailItem.estimatedDays?.let { "Estimasi layanan sekitar $it hari" },
                            ).joinToString(" · ")
                            if (orderInfo.isNotEmpty()) {
                                Spacer(Modifier.height(12.dp))
                                Text(orderInfo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        detail?.specifications?.takeIf { it.isNotEmpty() }?.let { specs ->
                            Spacer(Modifier.height(16.dp))
                            Text("Spesifikasi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            specs.forEach { (key, value) ->
                                Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(key, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                                    Spacer(Modifier.width(12.dp))
                                    Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                        val serviceFeatures = detail?.features.orEmpty() + detail?.deliverables.orEmpty()
                        if (serviceFeatures.isNotEmpty()) {
                            Spacer(Modifier.height(16.dp))
                            Text("Layanan mencakup", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            serviceFeatures.forEach { Text("•  $it", modifier = Modifier.padding(top = 6.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
                        }
                        detail?.options?.takeIf { it.isNotEmpty() }?.let { options ->
                            Spacer(Modifier.height(16.dp))
                            Text("Opsi kustom", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            options.forEach { option ->
                                Text(option.name + if (option.required) " · wajib" else "", modifier = Modifier.padding(top = 7.dp), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                option.values?.takeIf { it.isNotEmpty() }?.let { values ->
                                    Text(
                                        values.joinToString("  /  ") { value ->
                                            value.priceModifier?.takeIf { it != 0.0 }?.let { "${value.label} (+${formatIdr(it)})" } ?: value.label
                                        },
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                                option.helpText?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }
                    null -> Unit
                }
                }
                Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 22.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        detail?.let { detailItem ->
                            NativeConfigurator(
                                detail = detailItem,
                                kind = item.kind,
                                onAdd = { cartItem ->
                                    cartViewModel.addItem(cartItem)
                                    selected = null
                                    viewModel.clearDetail()
                                    showCartSheet = true
                                },
                            )
                        }
                        SupportButton(
                            "Tanya tentang item ini",
                            detailSupportNumber,
                            detail?.name ?: item.name,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogCard(item: CatalogItem, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { role = Role.Button }.clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column {
            if (!item.imageUrl.isNullOrBlank()) {
                AsyncImage(model = item.imageUrl, contentDescription = item.name, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(174.dp).clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)))
            } else {
                Box(Modifier.fillMaxWidth().height(112.dp).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                    Text("MADINA", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                }
            }
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = CircleShape) {
                        Text(if (item.kind == "product") "PRODUK" else "LAYANAN", modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    if (item.featured) {
                        Spacer(Modifier.width(8.dp))
                        Text("Pilihan", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                item.description?.takeIf(String::isNotBlank)?.let {
                    Spacer(Modifier.height(5.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(12.dp))
                Text(priceLabel(item), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SupportCard(supportWhatsApp: String) {
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text("Punya kebutuhan khusus?", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text("Tim kami siap membantu merancang solusinya.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
            SupportButton("Hubungi", supportWhatsApp)
        }
    }
}

@Composable
private fun SupportButton(
    label: String,
    supportWhatsApp: String,
    itemName: String? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Button(
        modifier = modifier,
        onClick = {
            val message = itemName?.let { "Halo Madina Solution, saya ingin bertanya tentang $it." }
            openSupport(context, supportWhatsApp, message)
        },
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Icon(Icons.Outlined.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, maxLines = 1)
    }
}

private fun openSupport(context: android.content.Context, configuredNumber: String, message: String? = null) {
    val digits = configuredNumber.filter(Char::isDigit)
    val destination = if (digits.length in 8..15) {
        "https://wa.me/$digits" + message?.let { "?text=${Uri.encode(it)}" }.orEmpty()
    } else {
        BuildConfig.API_BASE_URL.trimEnd('/') + "/contact"
    }
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(destination))) }
        .onFailure {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.API_BASE_URL)))
            }
        }
}

private fun formatIdr(value: Double): String =
    NumberFormat.getCurrencyInstance(Locale("id", "ID")).format(value)

private fun priceLabel(item: CatalogItem): String {
    val value = item.price ?: return "Hubungi untuk penawaran"
    val amount = formatIdr(value)
    return if (item.kind == "service") "Mulai $amount" else "$amount${item.unit?.let { " / $it" } ?: ""}"
}
