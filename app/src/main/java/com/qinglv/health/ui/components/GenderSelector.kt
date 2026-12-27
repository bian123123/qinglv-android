package com.qinglv.health.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qinglv.health.data.Gender
import com.qinglv.health.ui.theme.QingLvColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GenderSelector(
    selected: Gender,
    unspecifiedLabel: String = Gender.UNSPECIFIED.label,
    onSelect: (Gender) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "性别（用于健康指标参考和人物形象）",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = QingLvColors.InkSecondary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(Gender.FEMALE, Gender.MALE, Gender.UNSPECIFIED).forEach { option ->
                    SoftChip(
                        label = if (option == Gender.UNSPECIFIED) unspecifiedLabel else option.label,
                        selected = selected == option,
                        onClick = { onSelect(option) }
                    )
                }
            }
            QingLvCharacter(Modifier.size(48.dp), gender = selected)
        }
    }
}
