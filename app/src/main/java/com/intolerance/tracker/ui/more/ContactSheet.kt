package com.intolerance.tracker.ui.more

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.R

private const val CONTACT_EMAIL = "digestly.public504@passmail.net"

private enum class ContactType(
    val subjectTag: String,
    val icon: ImageVector,
    @StringRes val title: Int,
    @StringRes val subtitle: Int
) {
    BUG("Bug", Icons.Default.BugReport, R.string.contact_bug_title, R.string.contact_bug_subtitle),
    QUESTION("Question", Icons.AutoMirrored.Filled.HelpOutline, R.string.contact_question_title, R.string.contact_question_subtitle),
    IDEA("Idea", Icons.Default.Lightbulb, R.string.contact_idea_title, R.string.contact_idea_subtitle)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(modifier = Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(
                text = stringResource(R.string.contact_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).semantics { heading() }
            )
            ContactType.entries.forEach { type ->
                ListItem(
                    leadingContent = { Icon(type.icon, contentDescription = null) },
                    headlineContent = { Text(stringResource(type.title)) },
                    supportingContent = { Text(stringResource(type.subtitle)) },
                    modifier = Modifier.clickable {
                        onDismiss()
                        sendContactEmail(context, type.subjectTag)
                    }
                )
            }
        }
    }
}

private fun sendContactEmail(context: Context, subjectTag: String) {
    val appName = context.getString(R.string.app_name)
    @Suppress("DEPRECATION")
    val version = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull().orEmpty()
    val body = "\n\n---\n$appName $version\n" +
        "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n" +
        "${Build.MANUFACTURER} ${Build.MODEL}\n"
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
        putExtra(Intent.EXTRA_EMAIL, arrayOf(CONTACT_EMAIL))
        putExtra(Intent.EXTRA_SUBJECT, "[$subjectTag] $appName $version")
        putExtra(Intent.EXTRA_TEXT, body)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(appName, CONTACT_EMAIL))
        Toast.makeText(context, context.getString(R.string.contact_no_mail_app), Toast.LENGTH_LONG).show()
    }
}
