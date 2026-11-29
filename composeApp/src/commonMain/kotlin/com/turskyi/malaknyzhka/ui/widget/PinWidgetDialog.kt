package com.turskyi.malaknyzhka.ui.widget

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.AlertDialog
import androidx.compose.material.Card
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.turskyi.malaknyzhka.Platform
import com.turskyi.malaknyzhka.getPlatform
import com.turskyi.malaknyzhka.models.AppWidgetType
import malaknyzhka.composeapp.generated.resources.Res
import malaknyzhka.composeapp.generated.resources.cancel
import malaknyzhka.composeapp.generated.resources.continue_reading_widget_desc
import malaknyzhka.composeapp.generated.resources.continue_reading_widget_title
import malaknyzhka.composeapp.generated.resources.pin_widget
import malaknyzhka.composeapp.generated.resources.random_verse_widget_desc
import malaknyzhka.composeapp.generated.resources.random_verse_widget_title
import malaknyzhka.composeapp.generated.resources.select_widget_to_pin
import org.jetbrains.compose.resources.stringResource

@Composable
fun PinWidgetDialog(
    onDismiss: () -> Unit,
    platform: Platform = getPlatform()
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(Res.string.pin_widget),
                style = MaterialTheme.typography.h6,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = stringResource(Res.string.select_widget_to_pin),
                    style = MaterialTheme.typography.body2
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Continue Reading Widget Option
                WidgetOptionCard(
                    title = stringResource(Res.string.continue_reading_widget_title),
                    description = stringResource(Res.string.continue_reading_widget_desc),
                    onClick = {
                        platform.requestPinWidget(AppWidgetType.CONTINUE_READING)
                        onDismiss()
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Random Verse Widget Option
                WidgetOptionCard(
                    title = stringResource(Res.string.random_verse_widget_title),
                    description = stringResource(Res.string.random_verse_widget_desc),
                    onClick = {
                        platform.requestPinWidget(AppWidgetType.RANDOM_VERSE)
                        onDismiss()
                    }
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.cancel))
            }
        },
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
private fun WidgetOptionCard(
    title: String,
    description: String,
    onClick: () -> Unit
) {
    Card(
        elevation = 2.dp,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.subtitle1,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.caption,
                color = MaterialTheme.colors.onSurface.copy(alpha = 0.7f)
            )
        }
    }
}
