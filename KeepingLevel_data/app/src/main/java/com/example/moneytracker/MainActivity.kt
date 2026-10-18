package com.example.moneytracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.moneytracker.ui.theme.MoneyTrackerTheme
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        TokenManager.init(applicationContext)

        setContent {
            MoneyTrackerTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    AppNav(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
fun AppNav(modifier: Modifier = Modifier) {
    val nav = rememberNavController()
    val start = if (TokenManager.isLoggedIn()) "home" else "login"

    NavHost(navController = nav, startDestination = start, modifier = modifier) {
        composable("login") {
            LoginScreen(
                onSuccess = {
                    nav.navigate("home") {
                        popUpTo("login") { inclusive = true }
                    }
                },
                onGoRegister = { nav.navigate("register") }
            )
        }
        composable("register") {
            RegisterScreen(
                onSuccess = {
                    nav.navigate("home") {
                        popUpTo("login") { inclusive = true }
                    }
                },
                onBack = { nav.popBackStack() }
            )
        }
        composable("home") {
            HomeScreen(
                onLogout = {
                    TokenManager.clear()
                    nav.navigate("login") {
                        popUpTo("home") { inclusive = true }
                    }
                },
                onAddAccount = { nav.navigate("addAccount") },
                onAddTransaction = { nav.navigate("addTransaction") },
                onStats = { nav.navigate("stats") }
            )
        }
        composable("addAccount") {
            AddAccountScreen(
                onSuccess = { nav.popBackStack() },
                onBack = { nav.popBackStack() }
            )
        }
        composable("addTransaction") {
            AddTransactionScreen(
                onSuccess = { nav.popBackStack() },
                onBack = { nav.popBackStack() }
            )
        }
        composable("transactions") {
            TransactionListScreen(onBack = { nav.popBackStack() })
        }
        composable("addAccount") {
            AddAccountScreen(
                onSuccess = { nav.popBackStack() },
                onBack = { nav.popBackStack() }
            )
        }
        composable("stats") {
            StatsScreen(onBack = { nav.popBackStack() })
        }
    }
}

// ==================== 登录页 ====================
@Composable
fun LoginScreen(
    onSuccess: () -> Unit,
    onGoRegister: () -> Unit
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("登录", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("用户名") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("密码") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(24.dp))

        Button(
            onClick = {
                if (username.isBlank() || password.isBlank()) {
                    message = "请输入用户名和密码"
                    return@Button
                }
                loading = true
                message = ""
                scope.launch {
                    try {
                        val res = RetrofitClient.api.login(
                            LoginRequest(username, password)
                        )
                        TokenManager.token = res.token
                        onSuccess()
                    } catch (e: Exception) {
                        message = "登录失败: ${e.message}"
                    } finally {
                        loading = false
                    }
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (loading) "登录中..." else "登录")
        }

        Spacer(Modifier.height(12.dp))

        TextButton(onClick = onGoRegister) {
            Text("没有账号？去注册")
        }

        if (message.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(message, color = MaterialTheme.colorScheme.error)
        }
    }
}

// ==================== 注册页 ====================
@Composable
fun RegisterScreen(
    onSuccess: () -> Unit,
    onBack: () -> Unit
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("注册", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("用户名（3-30 位）") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("密码（6-50 位）") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = nickname,
            onValueChange = { nickname = it },
            label = { Text("昵称（可选）") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(24.dp))

        Button(
            onClick = {
                if (username.length < 3) {
                    message = "用户名至少 3 位"
                    return@Button
                }
                if (password.length < 6) {
                    message = "密码至少 6 位"
                    return@Button
                }
                loading = true
                message = ""
                scope.launch {
                    try {
                        val res = RetrofitClient.api.register(
                            RegisterRequest(username, password, nickname)
                        )
                        TokenManager.token = res.token
                        onSuccess()
                    } catch (e: Exception) {
                        message = "注册失败: ${e.message}"
                    } finally {
                        loading = false
                    }
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (loading) "注册中..." else "注册")
        }

        Spacer(Modifier.height(12.dp))

        TextButton(onClick = onBack) {
            Text("已有账号？去登录")
        }

        if (message.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(message, color = MaterialTheme.colorScheme.error)
        }
    }
}

// ==================== 首页 ====================
@Composable
fun HomeScreen(
    onLogout: () -> Unit,
    onAddAccount: () -> Unit,
    onAddTransaction: () -> Unit,
    onStats: () ->Unit
) {
    var user by remember { mutableStateOf<UserDto?>(null) }
    var accounts by remember { mutableStateOf<List<AccountDto>>(emptyList()) }
    var message by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    suspend fun loadData() {
        try {
            val meRes = RetrofitClient.api.me()
            user = meRes.user
            val accRes = RetrofitClient.api.listAccounts()
            accounts = accRes.data
            message = ""
        } catch (e: Exception) {
            message = "加载失败: ${e.message}"
        }
    }

    LaunchedEffect(Unit) { loadData() }

    val total = accounts.sumOf { it.initial_balance }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp)
    ) {
        // 顶部：总资产
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("总资产", style = MaterialTheme.typography.labelMedium)
                Text(
                    "¥${"%.2f".format(total)}",
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "欢迎，${user?.nickname ?: "..."}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // 账户列表
        if (accounts.isEmpty() && message.isEmpty()) {
            Text("还没有账户，点下面按钮添加")
        }

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(accounts) { acc ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(acc.icon, style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(acc.name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                acc.type,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(
                            "¥${"%.2f".format(acc.initial_balance)}",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        }

        if (message.isNotEmpty()) {
            Text(message, color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(8.dp))
        }

        // 底部按钮
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onAddTransaction,
                modifier = Modifier.weight(1f)
            ) {
                Text("+ 记一笔")
            }
            OutlinedButton(
                onClick = onAddAccount,
                modifier = Modifier.weight(1f)
            ) {
                Text("+ 账户")
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onStats,
                modifier = Modifier.weight(1f)
            ) {
                Text("📊 统计")
            }
            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier.weight(1f)
            ) {
                Text("退出登录")
            }
        }
    }
}
// ==================== 新增账户页 ====================
@Composable
fun AddAccountScreen(
    onSuccess: () -> Unit,
    onBack: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("cash") }
    var balance by remember { mutableStateOf("") }
    var icon by remember { mutableStateOf("💰") }
    var message by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val types = listOf(
        "cash" to "现金",
        "bank" to "银行卡",
        "wechat" to "微信",
        "alipay" to "支付宝"
    )
    val icons = listOf("💰", "🏦", "📱", "💳", "💵", "🪙")

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("新增账户", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("账户名（如：招行卡）") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = balance,
            onValueChange = { balance = it },
            label = { Text("初始余额") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))

        Text("账户类型", modifier = Modifier.align(Alignment.Start))
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            types.forEach { (key, label) ->
                FilterChip(
                    selected = type == key,
                    onClick = { type = key },
                    label = { Text(label) }
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        Text("图标", modifier = Modifier.align(Alignment.Start))
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            icons.forEach { emoji ->
                FilterChip(
                    selected = icon == emoji,
                    onClick = { icon = emoji },
                    label = { Text(emoji, style = MaterialTheme.typography.titleLarge) }
                )
            }
        }
        Spacer(Modifier.height(24.dp))

        Button(
            onClick = {
                if (name.isBlank()) {
                    message = "请输入账户名"
                    return@Button
                }
                val balanceValue = balance.toDoubleOrNull() ?: 0.0
                loading = true
                message = ""
                scope.launch {
                    try {
                        RetrofitClient.api.createAccount(
                            AccountCreateRequest(
                                name = name,
                                type = type,
                                initial_balance = balanceValue,
                                icon = icon
                            )
                        )
                        onSuccess()
                    } catch (e: Exception) {
                        message = "添加失败: ${e.message}"
                    } finally {
                        loading = false
                    }
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (loading) "保存中..." else "保存")
        }

        Spacer(Modifier.height(12.dp))

        TextButton(onClick = onBack) {
            Text("取消")
        }

        if (message.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(message, color = MaterialTheme.colorScheme.error)
        }
    }
}
// ==================== 记一笔页 ====================
@Composable
fun AddTransactionScreen(
    onSuccess: () -> Unit,
    onBack: () -> Unit
) {
    var type by remember { mutableStateOf(1) }          // 1支出 2收入 3转账
    var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("餐饮") }
    var remark by remember { mutableStateOf("") }
    var accountId by remember { mutableStateOf<Int?>(null) }
    var toAccountId by remember { mutableStateOf<Int?>(null) }
    var accounts by remember { mutableStateOf<List<AccountDto>>(emptyList()) }
    var message by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val categories = when (type) {
        1 -> listOf("餐饮", "交通", "购物", "娱乐", "居住", "医疗", "其他")
        2 -> listOf("工资", "奖金", "红包", "退款", "其他")
        else -> listOf("转账")
    }

    LaunchedEffect(Unit) {
        try {
            val res = RetrofitClient.api.listAccounts()
            accounts = res.data
            if (accounts.isNotEmpty()) {
                accountId = accounts.first().id
                if (accounts.size > 1) toAccountId = accounts[1].id
            }
        } catch (e: Exception) {
            message = "加载账户失败: ${e.message}"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("记一笔", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))

        // 类型切换
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = type == 1, onClick = { type = 1; category = "餐饮" }, label = { Text("支出") })
            FilterChip(selected = type == 2, onClick = { type = 2; category = "工资" }, label = { Text("收入") })
            FilterChip(selected = type == 3, onClick = { type = 3; category = "转账" }, label = { Text("转账") })
        }
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = amount,
            onValueChange = { amount = it },
            label = { Text("金额") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))

        // 账户选择
        Text("账户", modifier = Modifier.align(Alignment.Start))
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            accounts.forEach { acc ->
                FilterChip(
                    selected = accountId == acc.id,
                    onClick = { accountId = acc.id },
                    label = { Text("${acc.icon} ${acc.name}") }
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        // 转账时显示目标账户
        if (type == 3) {
            Text("转入账户", modifier = Modifier.align(Alignment.Start))
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                accounts.filter { it.id != accountId }.forEach { acc ->
                    FilterChip(
                        selected = toAccountId == acc.id,
                        onClick = { toAccountId = acc.id },
                        label = { Text("${acc.icon} ${acc.name}") }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // 分类
        Text("分类", modifier = Modifier.align(Alignment.Start))
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(cat) }
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = remark,
            onValueChange = { remark = it },
            label = { Text("备注（可选）") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(24.dp))

        Button(
            onClick = {
                val amt = amount.toDoubleOrNull()
                if (amt == null || amt <= 0) {
                    message = "请输入有效金额"
                    return@Button
                }
                if (accountId == null) {
                    message = "请选择账户"
                    return@Button
                }
                loading = true
                message = ""
                scope.launch {
                    try {
                        RetrofitClient.api.createTransaction(
                            TransactionCreateRequest(
                                type = type,
                                amount = amt,
                                account_id = accountId!!,
                                to_account_id = if (type == 3) toAccountId else null,
                                category = category,
                                remark = remark,
                                trans_date = java.time.LocalDate.now().toString()
                            )
                        )
                        onSuccess()
                    } catch (e: Exception) {
                        message = "保存失败: ${e.message}"
                    } finally {
                        loading = false
                    }
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (loading) "保存中..." else "保存")
        }

        Spacer(Modifier.height(12.dp))
        TextButton(onClick = onBack) { Text("取消") }

        if (message.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(message, color = MaterialTheme.colorScheme.error)
        }
    }
}
// ==================== 交易列表页 ====================
@Composable
fun TransactionListScreen(onBack: () -> Unit) {
    var transactions by remember { mutableStateOf<List<TransactionDto>>(emptyList()) }
    var message by remember { mutableStateOf("加载中...") }
    val scope = rememberCoroutineScope()

    suspend fun load() {
        try {
            val res = RetrofitClient.api.listTransactions()
            transactions = res.data
            message = ""
        } catch (e: Exception) {
            message = "加载失败: ${e.message}"
        }
    }

    LaunchedEffect(Unit) { load() }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← 返回") }
            Text("交易记录", style = MaterialTheme.typography.headlineSmall)
        }
        Spacer(Modifier.height(12.dp))

        if (message.isNotEmpty()) {
            Text(message, color = MaterialTheme.colorScheme.error)
        }

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(transactions) { t ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            when (t.type) {
                                1 -> "支出"
                                2 -> "收入"
                                else -> "转账"
                            },
                            style = MaterialTheme.typography.labelSmall
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(t.category, style = MaterialTheme.typography.bodyLarge)
                            if (t.remark.isNotEmpty()) {
                                Text(t.remark, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(t.trans_date, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            when (t.type) {
                                1 -> "-¥${"%.2f".format(t.amount)}"
                                2 -> "+¥${"%.2f".format(t.amount)}"
                                else -> "↔¥${"%.2f".format(t.amount)}"
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = when (t.type) {
                                1 -> MaterialTheme.colorScheme.error
                                2 -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        }
    }
}

// ==================== 统计页 ====================
@Composable
fun StatsScreen(onBack: () -> Unit) {
    var month by remember {
        mutableStateOf(java.time.LocalDate.now().let {
            "%04d-%02d".format(it.year, it.monthValue)
        })
    }
    var summary by remember { mutableStateOf<SummaryDto?>(null) }
    var categories by remember { mutableStateOf<List<CategoryStatDto>>(emptyList()) }
    var trend by remember { mutableStateOf<List<TrendItemDto>>(emptyList()) }
    var message by remember { mutableStateOf("加载中...") }
    val scope = rememberCoroutineScope()

    suspend fun load() {
        message = "加载中..."
        try {
            summary = RetrofitClient.api.statsSummary(month).data
            categories = RetrofitClient.api.statsByCategory(month, 1).data
            trend = RetrofitClient.api.statsTrend(6).data
            message = ""
        } catch (e: Exception) {
            message = "加载失败: ${e.message}"
        }
    }

    LaunchedEffect(month) { load() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← 返回") }
            Text("统计", style = MaterialTheme.typography.headlineSmall)
        }
        Spacer(Modifier.height(12.dp))

        // 月份选择
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = {
                // 上一月
                val parts = month.split("-")
                var y = parts[0].toInt()
                var m = parts[1].toInt() - 1
                if (m <= 0) { m = 12; y -= 1 }
                month = "%04d-%02d".format(y, m)
            }) { Text("◀") }

            Text(month, style = MaterialTheme.typography.titleLarge)

            TextButton(onClick = {
                val parts = month.split("-")
                var y = parts[0].toInt()
                var m = parts[1].toInt() + 1
                if (m > 12) { m = 1; y += 1 }
                month = "%04d-%02d".format(y, m)
            }) { Text("▶") }
        }

        Spacer(Modifier.height(12.dp))

        if (message.isNotEmpty()) {
            Text(message, color = MaterialTheme.colorScheme.error)
        }

        // 月度汇总
        summary?.let { s ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("本月概览", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("收入", style = MaterialTheme.typography.labelSmall)
                            Text(
                                "¥${"%.2f".format(s.income)}",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("支出", style = MaterialTheme.typography.labelSmall)
                            Text(
                                "¥${"%.2f".format(s.expense)}",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("结余", style = MaterialTheme.typography.labelSmall)
                            Text(
                                "¥${"%.2f".format(s.balance)}",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // 分类统计柱状图
        if (categories.isNotEmpty()) {
            Text("分类支出", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            CategoryBarChart(categories)
        }

        Spacer(Modifier.height(16.dp))

        // 趋势柱状图
        if (trend.isNotEmpty()) {
            Text("近 6 个月趋势", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            TrendBarChart(trend)
        }
    }
}
// ==================== 分类柱状图 ====================
@Composable
fun CategoryBarChart(data: List<CategoryStatDto>) {
    val maxAmount = data.maxOfOrNull { it.amount } ?: 1.0

    Column(modifier = Modifier.fillMaxWidth()) {
        data.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    item.category,
                    modifier = Modifier.width(60.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(24.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(
                                if (maxAmount > 0) (item.amount / maxAmount).toFloat() else 0f
                            )
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    "¥${"%.0f".format(item.amount)}",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.width(60.dp)
                )
            }
        }
    }
}

// ==================== 趋势柱状图 ====================
@Composable
fun TrendBarChart(data: List<TrendItemDto>) {
    val maxAmount = data.maxOfOrNull { maxOf(it.income, it.expense) } ?: 1.0

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        data.forEach { item ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // 收入柱
                    Box(
                        modifier = Modifier
                            .width(10.dp)
                            .height(
                                if (maxAmount > 0)
                                    ((item.income / maxAmount) * 100).dp
                                else 0.dp
                            )
                            .background(MaterialTheme.colorScheme.primary)
                    )
                    // 支出柱
                    Box(
                        modifier = Modifier
                            .width(10.dp)
                            .height(
                                if (maxAmount > 0)
                                    ((item.expense / maxAmount) * 100).dp
                                else 0.dp
                            )
                            .background(MaterialTheme.colorScheme.error)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    item.month.substring(5),  // 只显示月份
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}