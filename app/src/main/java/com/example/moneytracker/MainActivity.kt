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
                onAddAccount = { nav.navigate("addAccount") }
            )
        }
        composable("addAccount") {
            AddAccountScreen(
                onSuccess = { nav.popBackStack() },
                onBack = { nav.popBackStack() }
            )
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
    onAddAccount: () -> Unit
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
                onClick = onAddAccount,
                modifier = Modifier.weight(1f)
            ) {
                Text("+ 添加账户")
            }
            OutlinedButton(onClick = onLogout) {
                Text("退出")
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