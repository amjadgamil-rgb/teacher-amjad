package com.example.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.AppUser
import com.example.domain.model.UserRole
import com.example.presentation.AppViewModelProvider
import com.example.ui.components.CompactSearchIconButton
import com.example.ui.components.UnifiedExpandableSearchBar
import com.example.ui.components.PremiumCard
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserManagementScreen(
    viewModel: SettingsViewModel = viewModel(factory = AppViewModelProvider),
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var searchQuery by remember { mutableStateOf("") }
    var isSearchOpen by remember { mutableStateOf(false) }
    var selectedRoleFilter by remember { mutableStateOf<UserRole?>(null) }
    var userToToggle by remember { mutableStateOf<AppUser?>(null) }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    val filteredUsers = remember(uiState.allUsers, searchQuery, selectedRoleFilter) {
        uiState.allUsers.filter { user ->
            val matchesSearch = searchQuery.isBlank() ||
                    user.name.contains(searchQuery, ignoreCase = true) ||
                    user.email.contains(searchQuery, ignoreCase = true) ||
                    user.studentNumber.contains(searchQuery, ignoreCase = true)
            val matchesRole = selectedRoleFilter == null || user.role == selectedRoleFilter
            matchesSearch && matchesRole
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("إدارة الحسابات والمستخدمين", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    CompactSearchIconButton(
                        onClick = { isSearchOpen = !isSearchOpen },
                        hasActiveQuery = searchQuery.isNotEmpty()
                    )
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Search Bar (Zero space when closed)
            UnifiedExpandableSearchBar(
                visible = isSearchOpen,
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                onClose = {
                    isSearchOpen = false
                    searchQuery = ""
                },
                placeholder = "بحث بالاسم أو البريد الإلكتروني..."
            )

            // Role Filter Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedRoleFilter == null,
                    onClick = { selectedRoleFilter = null },
                    label = { Text("الكل (${uiState.allUsers.size})") }
                )
                FilterChip(
                    selected = selectedRoleFilter == UserRole.STUDENT,
                    onClick = { selectedRoleFilter = UserRole.STUDENT },
                    label = { Text("الطلاب") }
                )
                FilterChip(
                    selected = selectedRoleFilter == UserRole.TEACHER,
                    onClick = { selectedRoleFilter = UserRole.TEACHER },
                    label = { Text("المعلمون") }
                )
            }

            // Users List
            if (filteredUsers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.PersonSearch,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            text = if (searchQuery.isNotBlank()) "لا توجد نتائج مطابقة لبحثك" else "لا يوجد مستخدمون مسجلون",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredUsers, key = { it.effectiveUid }) { user ->
                        UserAccountCard(
                            user = user,
                            onToggleStatus = { userToToggle = user }
                        )
                    }
                }
            }
        }
    }

    // Status Toggle Confirmation Dialog
    if (userToToggle != null) {
        val target = userToToggle!!
        val willActivate = !target.isActive
        AlertDialog(
            onDismissRequest = { userToToggle = null },
            icon = {
                Icon(
                    if (willActivate) Icons.Default.CheckCircle else Icons.Default.Block,
                    contentDescription = null,
                    tint = if (willActivate) SuccessGreen else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = if (willActivate) "تفعيل الحساب" else "تعطيل الحساب",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (willActivate)
                        "هل ترغب في إعادة تفعيل حساب الطالب (${target.name})؟ سيتمكن من تسجيل الدخول والمشاركة من جديد."
                    else
                        "هل أنت متأكد من تعطيل حساب (${target.name})؟ لن يتمكن من تسجيل الدخول، مع الحفاظ الكامل على كافة سجلاته الأكاديمية ودرجاته."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.toggleUserActiveStatus(target)
                        userToToggle = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (willActivate) SuccessGreen else MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.testTag("btn_confirm_toggle_user_status")
                ) {
                    Text(
                        if (willActivate) "تفعيل الحساب" else "تعطيل الحساب",
                        color = Color.White
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { userToToggle = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun UserAccountCard(
    user: AppUser,
    onToggleStatus: () -> Unit
) {
    PremiumCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(
                        if (user.isTeacherOrAdmin) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                        else MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)
                    )
            ) {
                val avatar = user.avatarUrl.ifBlank { if (user.isTeacherOrAdmin) "👨‍🏫" else "🧑‍🎓" }
                Text(text = avatar, fontSize = 22.sp)
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = user.name.ifBlank { "مستخدم" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Role Badge
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (user.isTeacherOrAdmin) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        else MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = user.role.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (user.isTeacherOrAdmin) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = user.email.ifBlank { "لا يوجد بريد" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (user.className.isNotBlank()) {
                    Text(
                        text = "الفصل: ${user.className}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Active/Inactive Status Toggle Button
            FilledTonalButton(
                onClick = onToggleStatus,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = if (user.isActive) SuccessGreen.copy(alpha = 0.15f)
                    else MaterialTheme.colorScheme.error.copy(alpha = 0.15f),
                    contentColor = if (user.isActive) SuccessGreen else MaterialTheme.colorScheme.error
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = if (user.isActive) "نشط ✓" else "معطل ✕",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
    }
}
