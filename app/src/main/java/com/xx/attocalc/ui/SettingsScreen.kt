package com.xx.attocalc.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.StarRate
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.xx.attocalc.R

@Composable
fun SettingsScreen(
    confirmExit: Boolean,
    onConfirmExitChange: (Boolean) -> Unit,
    fontScale: Float,
    onFontScaleChange: (Float) -> Unit,
    onReplayOnboarding: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(stringResource(R.string.appearance_heading), style = MaterialTheme.typography.titleMedium)

        HorizontalDivider()

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(R.string.text_size_label, (fontScale * 100).toInt()),
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                stringResource(R.string.text_size_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = fontScale,
                onValueChange = onFontScaleChange,
                valueRange = 0.85f..1.35f,
                steps = 4,
                modifier = Modifier.semantics {
                    contentDescription = context.getString(
                        R.string.text_size_accessibility,
                        (fontScale * 100).toInt()
                    )
                }
            )
        }

        HorizontalDivider()

        Text(stringResource(R.string.behavior_heading), style = MaterialTheme.typography.titleMedium)
        SettingToggle(
            title = stringResource(R.string.confirm_exit_title),
            description = stringResource(R.string.confirm_exit_description),
            checked = confirmExit,
            onCheckedChange = onConfirmExitChange
        )

        HorizontalDivider()

        Text(stringResource(R.string.support_heading), style = MaterialTheme.typography.titleMedium)
        OutlinedButton(
            onClick = { shareApp(context) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Icon(Icons.Default.Share, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.share_app))
        }
        TextButton(
            onClick = onReplayOnboarding,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Text(stringResource(R.string.show_tutorial))
        }

        HorizontalDivider()

        Text(stringResource(R.string.feedback_heading), style = MaterialTheme.typography.titleMedium)
        OutlinedButton(
            onClick = { rateApp(context) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Icon(Icons.Default.StarRate, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.rate_app))
        }
        OutlinedButton(
            onClick = { sendFeedback(context) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Icon(Icons.Default.Email, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.send_feedback))
        }

        HorizontalDivider()

        Text("Legal & Privacy", style = MaterialTheme.typography.titleMedium)
        OutlinedButton(
            onClick = { openUrl(context, "https://physicsnik.github.io/AttoCalc/privacy.html") },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Text("Privacy Policy")
        }
        OutlinedButton(
            onClick = { openUrl(context, "https://physicsnik.github.io/AttoCalc/terms.html") },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Text("Terms of Service")
        }
    }
}

@Composable
private fun SettingToggle(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .toggleable(
                value = checked,
                onValueChange = onCheckedChange,
                role = Role.Switch
            )
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            modifier = Modifier.semantics {
                contentDescription = "$title. $description"
            }
        )
    }
}

private fun shareApp(context: Context) {
    val appLink = "https://play.google.com/store/apps/details?id=com.xx.attocalc"
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, context.getString(R.string.share_app_message, appLink))
    }

    try {
        context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.share_app)))
    } catch (exception: ActivityNotFoundException) {
        Toast.makeText(context, R.string.share_unavailable, Toast.LENGTH_SHORT).show()
    }
}

private fun rateApp(context: Context) {
    val packageName = context.packageName
    val playStoreIntent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("market://details?id=$packageName")
    )
    try {
        context.startActivity(playStoreIntent)
    } catch (exception: ActivityNotFoundException) {
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
        )
        try {
            context.startActivity(webIntent)
        } catch (webException: ActivityNotFoundException) {
            Toast.makeText(context, R.string.rating_unavailable, Toast.LENGTH_SHORT).show()
        }
    }
}

private fun sendFeedback(context: Context) {
    val emailIntent = Intent(
        Intent.ACTION_SENDTO,
        Uri.parse("mailto:physicsnik@gmail.com")
    ).apply {
        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.feedback_email_subject))
    }
    try {
        context.startActivity(emailIntent)
    } catch (exception: ActivityNotFoundException) {
        Toast.makeText(context, R.string.email_unavailable, Toast.LENGTH_SHORT).show()
    }
}

private fun openUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show()
    }
}
