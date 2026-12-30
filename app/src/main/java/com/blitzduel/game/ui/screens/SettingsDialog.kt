package com.blitzduel.game.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.blitzduel.game.game.AppLanguage
import com.blitzduel.game.game.GameSettings
import com.blitzduel.game.game.GameStrings
import com.blitzduel.game.ui.theme.ArenaBackground
import com.blitzduel.game.ui.theme.ArenaStroke
import com.blitzduel.game.ui.theme.ArenaSurface
import com.blitzduel.game.ui.theme.DangerRed
import com.blitzduel.game.ui.theme.PlayerOneCyan
import com.blitzduel.game.ui.theme.PlayerTwoCoral
import com.blitzduel.game.ui.theme.TextSecondary

@Composable
fun SettingsDialog(
    settings: GameSettings,
    strings: GameStrings,
    onUpdateSettings: (GameSettings) -> Unit,
    onResetStats: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(ArenaSurface)
                .border(1.5.dp, ArenaStroke, RoundedCornerShape(24.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = strings.settings,
                style = MaterialTheme.typography.headlineMedium.copy(color = Color.White)
            )

            // Sound toggle
            SettingToggleRow(
                label = strings.sound,
                checked = settings.soundEnabled,
                onCheckedChange = { onUpdateSettings(settings.copy(soundEnabled = it)) }
            )

            // Haptics toggle
            SettingToggleRow(
                label = strings.vibration,
                checked = settings.hapticsEnabled,
                onCheckedChange = { onUpdateSettings(settings.copy(hapticsEnabled = it)) }
            )

            // Language picker
            Text(
                text = strings.language,
                style = MaterialTheme.typography.titleMedium.copy(color = TextSecondary)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LanguageChip(
                    label = strings.arabicOption,
                    selected = settings.language == AppLanguage.ARABIC,
                    modifier = Modifier.weight(1f),
                    onClick = { onUpdateSettings(settings.copy(language = AppLanguage.ARABIC)) }
                )
                LanguageChip(
                    label = strings.englishOption,
                    selected = settings.language == AppLanguage.ENGLISH,
                    modifier = Modifier.weight(1f),
                    onClick = { onUpdateSettings(settings.copy(language = AppLanguage.ENGLISH)) }
                )
            }

            // Custom player names
            OutlinedTextField(
                value = settings.playerOneName,
                onValueChange = { onUpdateSettings(settings.copy(playerOneName = it.take(18))) },
                label = { Text(strings.playerOneNameLabel, color = PlayerOneCyan) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PlayerOneCyan,
                    unfocusedBorderColor = ArenaStroke,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )

            OutlinedTextField(
                value = settings.playerTwoName,
                onValueChange = { onUpdateSettings(settings.copy(playerTwoName = it.take(18))) },
                label = { Text(strings.playerTwoNameLabel, color = PlayerTwoCoral) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PlayerTwoCoral,
                    unfocusedBorderColor = ArenaStroke,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )

            Spacer(modifier = Modifier.height(2.dp))

            OutlinedButton(
                onClick = onResetStats,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(text = strings.resetStats, color = DangerRed, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PlayerOneCyan,
                    contentColor = ArenaBackground
                )
            ) {
                Text(text = strings.close, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(color = Color.White)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ArenaBackground,
                checkedTrackColor = PlayerOneCyan
            )
        )
    }
}

@Composable
private fun LanguageChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) PlayerOneCyan.copy(alpha = 0.22f) else ArenaBackground)
            .border(
                width = if (selected) 1.8.dp else 1.dp,
                color = if (selected) PlayerOneCyan else ArenaStroke,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) PlayerOneCyan else TextSecondary,
            fontWeight = FontWeight.Bold
        )
    }
}
