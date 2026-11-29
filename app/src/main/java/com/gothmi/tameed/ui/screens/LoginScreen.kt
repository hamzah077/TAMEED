package com.gothmi.tameed.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gothmi.tameed.R
import com.gothmi.tameed.ui.GhostButton
import com.gothmi.tameed.ui.MainViewModel
import com.gothmi.tameed.ui.PrimaryButton
import com.gothmi.tameed.ui.fieldColors
import com.gothmi.tameed.ui.theme.Tm
import kotlinx.coroutines.launch

@Composable
fun Logo(size: Dp = 72.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.22f)).background(Tm.navy),
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = "تعميد",
            modifier = Modifier.size(size * 1.5f))
    }
}

@Composable
fun SplashScreen(vm: MainViewModel) {
    Column(
        Modifier.fillMaxSize().background(Tm.navy).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Logo(96.dp)
        Spacer(Modifier.height(16.dp))
        Text("تعميد", style = MaterialTheme.typography.headlineMedium, color = Color.White)
        Text("إدارة المشتريات ومقارنة أسعار الموردين", color = Color.White.copy(alpha = 0.75f),
            style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(28.dp))
        val err = vm.splashError
        if (err == null) {
            CircularProgressIndicator(color = Tm.gold, strokeWidth = 3.dp)
        } else {
            Text(err, color = Color.White, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            PrimaryButton("إعادة المحاولة", color = Tm.gold.copy(alpha = 0.95f)) { vm.start() }
        }
    }
}

@Composable
fun LoginScreen(vm: MainViewModel) {
    var user by rememberSaveable { mutableStateOf("") }
    var pass by rememberSaveable { mutableStateOf("") }
    var keep by rememberSaveable { mutableStateOf(true) }
    var show by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current

    fun submit() {
        if (loading) return
        if (user.isBlank() || pass.isEmpty()) {
            error = "اكتب اسم المستخدم وكلمة المرور."
            return
        }
        error = null
        loading = true
        scope.launch {
            try {
                vm.login(user, pass, keep)
            } catch (e: Exception) {
                error = e.message
            } finally {
                loading = false
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Tm.bg)
            .verticalScroll(rememberScrollState())
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // الشريط الكحلي أعلى الشاشة مع الشعار
        Column(
            Modifier
                .fillMaxWidth()
                .background(Tm.navy)
                .statusBarsPadding()
                .padding(top = 36.dp, bottom = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Logo(80.dp)
            Spacer(Modifier.height(12.dp))
            Text("تعميد", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Text("إدارة المشتريات ومقارنة أسعار الموردين", color = Color.White.copy(alpha = 0.75f),
                style = MaterialTheme.typography.bodyMedium)
        }
        Column(
            Modifier
                .padding(horizontal = 18.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .offset(y = (-32).dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Tm.panel)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("تسجيل الدخول", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = user, onValueChange = { user = it; error = null },
                label = { Text("اسم المستخدم") }, singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null, tint = Tm.inkSoft) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = fieldColors(),
            )
            OutlinedTextField(
                value = pass, onValueChange = { pass = it; error = null },
                label = { Text("كلمة المرور") }, singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = Tm.inkSoft) },
                trailingIcon = {
                    IconButton(onClick = { show = !show }) {
                        Icon(if (show) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (show) "إخفاء" else "إظهار", tint = Tm.inkSoft)
                    }
                },
                visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = fieldColors(),
            )
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { keep = !keep },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = keep, onCheckedChange = { keep = it },
                    colors = CheckboxDefaults.colors(checkedColor = Tm.navy))
                Text("تذكرني", style = MaterialTheme.typography.bodyMedium)
            }
            val e = error
            if (e != null) {
                Text(e, color = Tm.danger, style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Tm.dangerSoft)
                        .padding(10.dp))
            }
            if (loading) {
                Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Tm.navy, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
                }
            } else {
                PrimaryButton("دخول", modifier = Modifier.fillMaxWidth()) { submit() }
            }
            GhostButton("نسيت كلمة المرور؟", modifier = Modifier.fillMaxWidth(), color = Tm.inkSoft) {
                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(vm.repo.api.site + "/login")))
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("ليس لديك حساب؟ سجل شركتك من الموقع", color = Tm.navy, style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(vm.repo.api.site + "/register")))
            }.padding(8.dp))
        Spacer(Modifier.height(24.dp))
    }
}

