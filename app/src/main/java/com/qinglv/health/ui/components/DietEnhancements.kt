package com.qinglv.health.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.CustomFood
import com.qinglv.health.data.FavoriteFood
import com.qinglv.health.data.FoodCategory
import com.qinglv.health.data.FoodDatabase
import com.qinglv.health.data.FoodLibraryItem
import com.qinglv.health.data.FoodMeasureUnit
import com.qinglv.health.data.FoodPortions
import com.qinglv.health.data.HealthRepository
import com.qinglv.health.data.MealCombo
import com.qinglv.health.data.MealType
import com.qinglv.health.ui.theme.QingLvColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID

private data class DietLibraryRow(
    val key: String,
    val food: FoodLibraryItem,
    val custom: CustomFood? = null,
    val favorite: Boolean = false
)

private enum class LibraryFilter { ALL, CUSTOM, FAVORITES }

/** Do not turn a dismissed sheet's coroutine cancellation into a user-facing error. */
internal suspend fun <T> dietIO(block: () -> T): Result<T> = try {
    Result.success(withContext(Dispatchers.IO) { block() })
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (failure: Exception) {
    Result.failure(failure)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EnhancedFoodLibrarySheet(
    initialMealType: MealType,
    favoriteFoods: List<FavoriteFood>,
    onToggleFavorite: (FavoriteFood) -> Unit,
    onAddMeal: (MealType, String, Int, Int, Int, Int) -> Unit,
    onSwitchToCustom: (MealType) -> Unit,
    onDismiss: () -> Unit,
    recordDate: LocalDate? = null
) {
    val context = LocalContext.current.applicationContext
    val repository = remember(context) { HealthRepository(context) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var customFoods by remember { mutableStateOf<List<CustomFood>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf<String?>(null) }
    var mealType by remember(initialMealType) { mutableStateOf(initialMealType) }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<FoodCategory?>(null) }
    var filter by remember { mutableStateOf(LibraryFilter.ALL) }
    var picked by remember { mutableStateOf<DietLibraryRow?>(null) }
    var quantity by remember { mutableStateOf("1") }
    var measured by remember { mutableStateOf(false) }
    var editCustom by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CustomFood?>(null) }
    var deleteFood by remember { mutableStateOf<CustomFood?>(null) }
    var writing by remember { mutableStateOf(false) }

    LaunchedEffect(repository) {
        dietIO { repository.getCustomFoods() }
            .onSuccess { customFoods = it }
            .onFailure { message = "自定义食物载入失败，可关闭后重试。" }
        loading = false
    }

    LaunchedEffect(picked?.key) {
        if (picked != null) listState.animateScrollToItem(4)
    }

    val rows = remember(query, category, filter, favoriteFoods, customFoods) {
        val q = query.trim()
        val favorites = favoriteFoods.map {
            DietLibraryRow(
                "favorite:${it.name}",
                FoodLibraryItem(
                    it.name, FoodCategory.DISH, it.mealType, it.servingDesc.ifBlank { "1份" },
                    it.calories, it.proteinG, it.carbsG, it.fatG, ""
                ),
                favorite = true
            )
        }.filter { q.isBlank() || it.food.name.contains(q, ignoreCase = true) }
        val own = customFoods.filter { q.isBlank() || it.name.contains(q, ignoreCase = true) }
            .map { DietLibraryRow("custom:${it.id}", it.toLibraryFood(), custom = it) }
        val favoriteNames = favoriteFoods.map { it.name }.toSet()
        when (filter) {
            LibraryFilter.CUSTOM -> own
            LibraryFilter.FAVORITES -> favorites
            LibraryFilter.ALL -> (if (category == null) own else emptyList()) +
                FoodDatabase.search(q, category).map {
                    DietLibraryRow("built-in:${it.name}", it, favorite = it.name in favoriteNames)
                }
        }
    }

    fun choose(row: DietLibraryRow) {
        picked = row
        val base = FoodPortions.measureFor(row.food.servingDesc)
        measured = row.custom != null && base != null
        quantity = if (measured) base!!.amount.toInt().toString() else "1"
    }

    QingLvBottomSheet(
        onDismissRequest = { if (!writing) onDismiss() },
        scrollable = false
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 690.dp),
            state = listState,
            contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("食物热量库", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = QingLvColors.InkPrimary)
                        SoftTextAction(
                            text = "+ 自定义食物",
                            enabled = !writing && !loading,
                            containerColor = QingLvColors.VioletSoft,
                            contentColor = QingLvColors.VioletPrimary,
                            fontSize = 12.sp,
                            onClick = { editing = null; editCustom = true }
                        )
                    }
                    recordDate?.let {
                        Text("记录到 ${dietRecordDateLabel(it)} · ${mealType.label}", fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold, color = QingLvColors.VioletPrimary)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "包装食品优先按营养标签填写",
                            fontSize = 12.sp,
                            color = QingLvColors.InkMuted,
                            modifier = Modifier.weight(1f)
                        )
                        SoftTextAction(
                            text = "单次录入 ›",
                            contentColor = QingLvColors.VioletPrimary,
                            fontSize = 12.sp,
                            horizontalPadding = 6.dp,
                            verticalPadding = 3.dp,
                            onClick = { onSwitchToCustom(mealType) }
                        )
                    }
                }
            }

            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MealType.entries.forEach { t ->
                        SoftChip(t.label, mealType == t, onClick = { mealType = t })
                    }
                }
            }

            item {
                SoftInputField(
                    value = query,
                    onValueChange = { query = it; picked = null },
                    label = "",
                    placeholder = "搜索 100+ 食物或自定义食物…",
                    leadingIcon = Icons.Rounded.Search,
                    showClearButton = true
                )
            }

            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SoftChip("全部", filter == LibraryFilter.ALL && category == null, {
                        filter = LibraryFilter.ALL; category = null; picked = null
                    })
                    SoftChip("我的食物 (${customFoods.size})", filter == LibraryFilter.CUSTOM, {
                        filter = LibraryFilter.CUSTOM; category = null; picked = null
                    })
                    SoftChip("收藏 (${favoriteFoods.size})", filter == LibraryFilter.FAVORITES, {
                        filter = LibraryFilter.FAVORITES; category = null; picked = null
                    })
                    FoodCategory.entries.forEach { cat ->
                        SoftChip(cat.label, filter == LibraryFilter.ALL && category == cat, {
                            filter = LibraryFilter.ALL; category = cat; picked = null
                        })
                    }
                }
            }

            picked?.let { row ->
                item(key = "portion:${row.key}") {
                    val base = FoodPortions.measureFor(row.food.servingDesc)
                    val factor = if (measured && base != null) FoodPortions.multiplierFor(base, quantity)
                    else quantity.trim().toDoubleOrNull()?.takeIf { it.isFinite() && it in 0.01..20.0 }
                    val quantityValue = quantity.trim().toDoubleOrNull()
                    val normalized = quantityValue?.let {
                        if (it == it.toLong().toDouble()) it.toLong().toString() else it.toString()
                    }
                    val label = when {
                        measured && base != null -> "${row.food.name} · $normalized${base.unit.symbol}"
                        normalized == "1" -> row.food.name
                        else -> "${row.food.name} ×${normalized ?: "?"}份"
                    }
                    val result = factor?.let { FoodPortions.scale(row.food, it, label) }
                    CleanCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(row.food.name, fontSize = 16.sp, color = QingLvColors.InkPrimary, fontWeight = FontWeight.Bold)
                                    Text("参考份量：${row.food.servingDesc}", color = QingLvColors.InkMuted, fontSize = 12.sp)
                                }
                                Text(result?.let { "${it.calories} kcal" } ?: "— kcal", color = QingLvColors.VioletPrimary, fontWeight = FontWeight.SemiBold, fontSize = 20.sp)
                            }
                            if (base != null) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SoftChip("按份量", !measured, {
                                        if (measured) { measured = false; quantity = "1" }
                                    })
                                    SoftChip("按${if (base.unit == FoodMeasureUnit.GRAM) "克数" else "毫升"}", measured, {
                                        if (!measured) {
                                            measured = true
                                            quantity = if (base.amount == base.amount.toInt().toDouble()) base.amount.toInt().toString() else base.amount.toString()
                                        }
                                    })
                                }
                            }
                            if (!measured) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("0.5", "1", "1.5", "2").forEach { value ->
                                        SoftChip("${value}份", quantity == value, { quantity = value })
                                    }
                                }
                            }
                            SoftInputField(
                                value = quantity,
                                onValueChange = { quantity = it.take(16) },
                                label = if (measured) "实际食用量 (${base?.unit?.symbol.orEmpty()})" else "份数（支持小数）",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                            )
                            Text(
                                result?.let { "蛋白 ${it.proteinG}g · 碳水 ${it.carbsG}g · 脂肪 ${it.fatG}g" }
                                    ?: "请输入有效份量。",
                                fontSize = 12.sp, color = QingLvColors.InkMuted
                            )
                            recordDate?.let {
                                Text("保存到 ${dietRecordDateLabel(it)} · ${mealType.label}", fontSize = 12.sp,
                                    color = QingLvColors.VioletPrimary, fontWeight = FontWeight.Medium)
                            }
                            PrimaryLimeButton(
                                text = result?.let { "添加到${mealType.label} (+${it.calories} kcal)" } ?: "添加到${mealType.label}",
                                enabled = result != null && !writing,
                                onClick = {
                                    result?.let { record ->
                                        onAddMeal(mealType, record.name, record.calories, record.proteinG, record.carbsG, record.fatG)
                                        onDismiss()
                                    }
                                }
                            )
                        }
                    }
                }
            }

            if (loading && filter == LibraryFilter.CUSTOM) {
                item { Text("读取我的食物…", color = QingLvColors.InkMuted, fontSize = 13.sp) }
            } else if (rows.isEmpty()) {
                item { Text("未找到食物，可在上方创建自己的食物。", color = QingLvColors.InkMuted, fontSize = 13.sp) }
            }

            items(rows, key = { it.key }) { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(if (picked?.key == row.key) QingLvColors.VioletSoft else QingLvColors.InputSurface)
                        .bounceClickable(enabled = !writing, onClick = { choose(row) })
                        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(row.food.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = QingLvColors.InkPrimary)
                        Text(
                            "${row.food.servingDesc} · ${row.food.calories} kcal${if (row.custom != null) " · 自定义" else ""}",
                            fontSize = 11.sp, color = QingLvColors.InkMuted
                        )
                    }
                    val custom = row.custom
                    if (custom != null) {
                        SoftIconButton(
                            icon = Icons.Rounded.Edit,
                            contentDescription = "编辑自定义食物",
                            tint = QingLvColors.InkSecondary,
                            enabled = !writing,
                            onClick = { editing = custom; editCustom = true }
                        )
                        SoftIconButton(
                            icon = Icons.Rounded.DeleteOutline,
                            contentDescription = "删除自定义食物",
                            tint = QingLvColors.InkMuted,
                            enabled = !writing,
                            onClick = { deleteFood = custom }
                        )
                    } else {
                        SoftIconButton(
                            icon = if (row.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "收藏常吃",
                            tint = if (row.favorite) QingLvColors.PeachInk else QingLvColors.InkMuted,
                            onClick = {
                                val item = row.food
                                onToggleFavorite(FavoriteFood(item.name, item.servingDesc, item.defaultMealType,
                                    item.calories, item.proteinG, item.carbsG, item.fatG))
                            }
                        )
                    }
                }
            }

        }
    }

    if (editCustom) {
        CustomFoodEditor(
            editing = editing,
            saving = writing,
            onCancel = { if (!writing) editCustom = false },
            onSave = { food ->
                if (!writing) {
                    writing = true
                    scope.launch {
                        val result = dietIO {
                            check(repository.saveCustomFood(food))
                            repository.getCustomFoods()
                        }
                        writing = false
                        result.onSuccess {
                            customFoods = it
                            editCustom = false
                            filter = LibraryFilter.CUSTOM
                            query = ""
                            category = null
                            choose(DietLibraryRow("custom:${food.id}", food.toLibraryFood(), custom = food))
                        }.onFailure { message = "保存失败，未确认写入食物库，请重试。" }
                    }
                }
            }
        )
    }

    deleteFood?.let { food ->
        QingLvDialog(
            onDismissRequest = { if (!writing) deleteFood = null },
            title = "删除「${food.name}」？",
            confirmText = "删除",
            confirmEnabled = !writing,
            confirmDestructive = true,
            dismissEnabled = !writing,
            onConfirm = {
                writing = true
                scope.launch {
                    val result = dietIO {
                        check(repository.deleteCustomFood(food.id))
                        repository.getCustomFoods()
                    }
                    writing = false
                    deleteFood = null
                    result.onSuccess {
                        customFoods = it
                        if (picked?.custom?.id == food.id) picked = null
                    }.onFailure { message = "删除失败，请重试。" }
                }
            }
        ) {
            Text("仅删除食物库中的自定义项目，已经记录的饮食不受影响。", fontSize = 14.sp, color = QingLvColors.InkSecondary)
        }
    }

    message?.let { msg ->
        QingLvDialog(
            onDismissRequest = { message = null },
            title = "提示",
            confirmText = "知道了",
            dismissText = null,
            onConfirm = { message = null }
        ) {
            Text(msg, fontSize = 14.sp, color = QingLvColors.InkSecondary)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomFoodEditor(editing: CustomFood?, saving: Boolean, onCancel: () -> Unit, onSave: (CustomFood) -> Unit) {
    val id = remember(editing) { editing?.id ?: UUID.randomUUID().toString() }
    var name by remember(editing) { mutableStateOf(editing?.name.orEmpty()) }
    var unit by remember(editing) { mutableStateOf(editing?.baseUnit ?: FoodMeasureUnit.GRAM) }
    var calories by remember(editing) { mutableStateOf(editing?.calories?.toString().orEmpty()) }
    var protein by remember(editing) { mutableStateOf(editing?.proteinG?.toString().orEmpty()) }
    var carbs by remember(editing) { mutableStateOf(editing?.carbsG?.toString().orEmpty()) }
    var fat by remember(editing) { mutableStateOf(editing?.fatG?.toString().orEmpty()) }
    val food = CustomFood(id, name.trim(), unit, calories.toIntOrNull() ?: -1, protein.toIntOrNull() ?: if (protein.isBlank()) 0 else -1,
        carbs.toIntOrNull() ?: if (carbs.isBlank()) 0 else -1, fat.toIntOrNull() ?: if (fat.isBlank()) 0 else -1)
    QingLvDialog(
        onDismissRequest = onCancel,
        title = if (editing == null) "新建自定义食物" else "编辑自定义食物",
        confirmText = if (saving) "保存中…" else "保存",
        confirmEnabled = food.isValid && !saving,
        dismissEnabled = !saving,
        onConfirm = { onSave(food) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SoftInputField(name, { name = it.take(100) }, "名称", "例如：自家酸奶")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SoftChip("每100克", unit == FoodMeasureUnit.GRAM, { unit = FoodMeasureUnit.GRAM })
                SoftChip("每100毫升", unit == FoodMeasureUnit.MILLILITER, { unit = FoodMeasureUnit.MILLILITER })
            }
            Text("请按包装营养表或自己的估算填写每100${unit.symbol}的数值，宏量营养素可留空，未填按 0 计入记录（不代表实际含量）。", fontSize = 12.sp, color = QingLvColors.InkMuted)
            SoftInputField(calories, { calories = it.take(4) }, "热量（kcal）", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            SoftInputField(protein, { protein = it.take(3) }, "蛋白质（g）", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            SoftInputField(carbs, { carbs = it.take(3) }, "碳水（g）", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            SoftInputField(fat, { fat = it.take(3) }, "脂肪（g）", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            if (!food.isValid) {
                Text("热量填写 0–1000，营养素 0–100，名称必填。", fontSize = 11.sp, color = QingLvColors.InkMuted)
            }
        }
    }
}

@Composable
fun MealComboNameDialog(
    combo: MealCombo,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (MealCombo) -> Unit
) {
    var name by remember(combo.id) { mutableStateOf(combo.name) }
    val updated = combo.copy(name = name.trim())
    QingLvDialog(
        onDismissRequest = onDismiss,
        title = "保存常用餐组合",
        confirmText = if (saving) "保存中…" else "保存组合",
        confirmEnabled = updated.isValid && !saving,
        dismissEnabled = !saving,
        onConfirm = { onSave(updated) }
    ) {
        Text("${combo.mealType.label} · ${combo.items.size} 项食物 · ${combo.calories} kcal", color = QingLvColors.InkSecondary, fontSize = 13.sp)
        SoftInputField(name, { name = it.take(60) }, "组合名称", "如：常吃早餐")
        Text(
            "保存当前的食物与份量，以后可整餐复录；不会修改已有的饮食记录。",
            fontSize = 12.sp, color = QingLvColors.InkMuted
        )
    }
}

@Composable
fun MealComboCard(
    combo: MealCombo,
    dateLabel: String,
    destination: MealType = combo.mealType,
    enabled: Boolean,
    onAdd: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    CleanCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(combo.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = QingLvColors.InkPrimary)
                    Spacer(Modifier.height(3.dp))
                    Text("${combo.mealType.label} · ${combo.items.size} 项 · ${combo.calories} kcal", fontSize = 12.sp, color = QingLvColors.InkMuted)
                }
                SoftIconButton(
                    icon = Icons.Rounded.Edit,
                    contentDescription = "重命名组合",
                    tint = QingLvColors.InkSecondary,
                    enabled = enabled,
                    iconSize = 18.dp,
                    onClick = onRename
                )
                SoftIconButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = "删除组合",
                    tint = QingLvColors.InkMuted,
                    enabled = enabled,
                    iconSize = 18.dp,
                    onClick = onDelete
                )
            }
            Text(
                combo.items.take(3).joinToString(" · ") { it.name } + if (combo.items.size > 3) " 等" else "",
                fontSize = 12.sp, color = QingLvColors.InkSecondary
            )
            Box(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).background(QingLvColors.VioletSoft)
                    .bounceClickable(enabled = enabled, onClick = onAdd).padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("+ 添加到 $dateLabel · ${destination.label}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = QingLvColors.VioletPrimary)
            }
        }
    }
}
