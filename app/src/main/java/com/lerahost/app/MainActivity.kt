package com.lerahost.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Background = Color(0xFF09090D)
private val Panel = Color(0xFF171720)
private val Accent = Color(0xFF9875FF)
private val Muted = Color(0xFF9999A8)

enum class ServerType(val label: String) {
    MINECRAFT_JAVA("Minecraft Java"),
    MINECRAFT_BEDROCK("Minecraft Bedrock"),
    NODE_JS("Node.js")
}

data class ServerProfile(
    val id: String,
    val name: String,
    val type: ServerType
)

private object ServerStorage {
    private const val FILE = "lerahost_settings"
    private const val KEY = "server_profiles"

    fun load(activity: ComponentActivity): List<ServerProfile> {
        return try {
            val raw = activity.getSharedPreferences(FILE, 0)
                .getString(KEY, "[]") ?: "[]"
            val array = JSONArray(raw)
            val result = mutableListOf<ServerProfile>()

            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                val type = ServerType.values().firstOrNull {
                    it.name == item.optString("type")
                } ?: continue

                result.add(
                    ServerProfile(
                        id = item.optString("id"),
                        name = item.optString("name"),
                        type = type
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(activity: ComponentActivity, servers: List<ServerProfile>) {
        val array = JSONArray()
        servers.forEach { server ->
            array.put(JSONObject().apply {
                put("id", server.id)
                put("name", server.name)
                put("type", server.type.name)
            })
        }
        activity.getSharedPreferences(FILE, 0)
            .edit()
            .putString(KEY, array.toString())
            .apply()
    }
}

class MainActivity : ComponentActivity() {
    private val prefs by lazy {
        getSharedPreferences("lerahost_settings", MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var accepted by remember {
                mutableStateOf(prefs.getBoolean("hosting_warning_accepted", false))
            }
            val servers = remember {
                mutableStateListOf<ServerProfile>().apply {
                    addAll(ServerStorage.load(this@MainActivity))
                }
            }

            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Background,
                    surface = Panel,
                    primary = Accent
                )
            ) {
                if (!accepted) {
                    WarningScreen {
                        prefs.edit()
                            .putBoolean("hosting_warning_accepted", true)
                            .apply()
                        accepted = true
                    }
                } else {
                    DashboardScreen(
                        servers = servers,
                        onCreate = { name, type ->
                            servers.add(
                                ServerProfile(
                                    id = UUID.randomUUID().toString(),
                                    name = name,
                                    type = type
                                )
                            )
                            ServerStorage.save(this@MainActivity, servers)
                        },
                        onDelete = { server ->
                            servers.remove(server)
                            ServerStorage.save(this@MainActivity, servers)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun WarningScreen(onAccept: () -> Unit) {
    var checked by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .padding(22.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("LeraHost", color = Accent, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp))
        Text("YOUR DEVICE IS THE SERVER", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Text("جهازك هو السيرفر المستضيف فعلياً", color = Accent, fontSize = 16.sp)
        Spacer(Modifier.height(20.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(Modifier.padding(18.dp)) {
                Text("تنبيه مهم قبل المتابعة", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(12.dp))
                listOf(
                    "سيتم استخدام موارد جهازك مثل CPU وRAM.",
                    "الاستضافة تحتاج اتصال إنترنت مستمراً.",
                    "قد يرتفع استهلاك البطارية وحرارة الجهاز.",
                    "إيقاف الجهاز أو انقطاع الاتصال يؤثر على السيرفر.",
                    "قد يوقف Android العمليات الخلفية عند تقييد التطبيق.",
                    "أنت تتحكم بالسيرفرات التي تنشئها."
                ).forEach {
                    Text("• $it", color = Color.LightGray, fontSize = 14.sp, modifier = Modifier.padding(vertical = 5.dp))
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = checked,
                onCheckedChange = { checked = it },
                colors = CheckboxDefaults.colors(checkedColor = Accent)
            )
            Text("قرأت التحذير وأوافق على استخدام جهازي للاستضافة.", color = Color.White, fontSize = 13.sp)
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onAccept,
            enabled = checked,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Accent, disabledContainerColor = Color.DarkGray)
        ) {
            Text("موافقة ومتابعة", color = Color.White)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "الموافقة لا تشغّل الاستضافة تلقائياً.",
            color = Muted,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun DashboardScreen(
    servers: List<ServerProfile>,
    onCreate: (String, ServerType) -> Unit,
    onDelete: (ServerProfile) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().background(Background).padding(20.dp)
    ) {
        Text("LeraHost", color = Accent, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Text("HOST CONTROL CENTER", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(22.dp))

        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(18.dp)) {
                Text("HOST STATUS", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                Text("INACTIVE", color = Color(0xFFFFC66D), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("محرك الاستضافة غير مفعّل حالياً.", color = Color.LightGray, fontSize = 13.sp)
            }
        }

        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("MY SERVERS", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text("${servers.size} SERVERS", color = Accent, fontSize = 12.sp)
        }
        Spacer(Modifier.height(12.dp))

        Button(
            onClick = { showCreateDialog = true },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Accent),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("+ إنشاء سيرفر جديد", color = Color.White)
        }

        Spacer(Modifier.height(14.dp))
        if (servers.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("لا توجد سيرفرات حالياً", color = Color.White, fontSize = 16.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("أنشئ أول ملف سيرفر لإضافته إلى قائمتك.", color = Muted, fontSize = 12.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(servers, key = { it.id }) { server ->
                    ServerCard(server) { onDelete(server) }
                }
            }
        }

        Text(
            "LeraHost • Local Server Profiles",
            color = Muted,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (showCreateDialog) {
        CreateServerDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, type ->
                onCreate(name, type)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun ServerCard(server: ServerProfile, onDelete: () -> Unit) {
    var confirmDelete by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(server.name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(server.type.label, color = Accent, fontSize = 12.sp)
                }
                Text("NOT RUNNING", color = Color(0xFFFFC66D), fontSize = 10.sp)
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = Color(0xFF30303B))
            Spacer(Modifier.height(8.dp))
            Text("ملف إعداد فقط. لم يتم تشغيل محرك السيرفر.", color = Muted, fontSize = 12.sp)
            TextButton(onClick = { confirmDelete = true }) {
                Text("حذف الملف", color = Color(0xFFFF7777))
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = Panel,
            title = { Text("حذف السيرفر؟", color = Color.White) },
            text = { Text("سيتم حذف ملف السيرفر من التطبيق.", color = Color.LightGray) },
            confirmButton = {
                TextButton(onClick = {
                    onDelete()
                    confirmDelete = false
                }) {
                    Text("حذف", color = Color(0xFFFF7777))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("إلغاء", color = Color.White)
                }
            }
        )
    }
}

@Composable
private fun CreateServerDialog(
    onDismiss: () -> Unit,
    onCreate: (String, ServerType) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(ServerType.MINECRAFT_JAVA) }
    var expanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text("إنشاء سيرفر", color = Color.White) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("اسم السيرفر") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Text("نوع السيرفر", color = Color.LightGray, fontSize = 13.sp)
                Spacer(Modifier.height(6.dp))
                Box {
                    OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(selectedType.label, color = Color.White)
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        ServerType.values().forEach { type ->
                            DropdownMenuItem(
                                text = { Text(type.label) },
                                onClick = { selectedType = type; expanded = false }
                            )
                        }
                    }
                }
                error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = Color(0xFFFF7777), fontSize = 12.sp)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "سيتم حفظ ملف السيرفر محلياً. الإنشاء لا يشغّل عملية استضافة.",
                    color = Muted,
                    fontSize = 11.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cleanName = name.trim()
                when {
                    cleanName.isEmpty() -> error = "اكتب اسم السيرفر أولاً."
                    cleanName.length > 32 -> error = "الاسم يجب ألا يتجاوز 32 حرفاً."
                    else -> onCreate(cleanName, selectedType)
                }
            }) {
                Text("إنشاء", color = Accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = Color.White)
            }
        }
    )
}