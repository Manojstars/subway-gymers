package com.kriyabreathing.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kriyabreathing.app.BuildConfig
import com.kriyabreathing.app.R
import com.kriyabreathing.app.billing.EntitlementConfig

/**
 * Settings & About (store-compliance surface): privacy policy, terms
 * and support are reachable here — outside any paywall — alongside
 * the user's data controls (export / delete), purchase restore, the
 * guide-voice source choice, and the app's honest disclosures
 * (AI-generated voice, non-medical positioning, initiation boundary).
 *
 * One primary action per section; destructive actions always confirm.
 */
@Composable
fun SettingsScreen(
    isPremium: Boolean,
    voiceOn: Boolean,
    soundOn: Boolean,
    useRecordedVoice: Boolean,
    diaryCount: Int,
    onToggleVoice: (Boolean) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onVoiceSource: (Boolean) -> Unit,
    onExportDiary: () -> Unit,
    onDeleteDiary: () -> Unit,
    onDeleteAllData: () -> Unit,
    onRestorePurchases: () -> Unit,
    onOpenPaywall: () -> Unit,
    accountName: String? = null,
    onOpenAccount: () -> Unit = {},
    languageCode: String = "en",
    onSetLanguage: (String) -> Unit = {},
    onBack: () -> Unit,
    debugPreviewOn: Boolean = false,
    onToggleDebugPreview: (Boolean) -> Unit = {},
    profile: com.kriyabreathing.app.data.UserProfile? = null,
    onSaveProfile: (com.kriyabreathing.app.data.UserProfile) -> Unit = {},
    kriyabaConsent: Boolean = false,
    onToggleKriyabaConsent: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    var confirmDeleteDiary by remember { mutableStateOf(false) }
    var confirmDeleteAll by remember { mutableStateOf(false) }

    fun open(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(KriyaColors.Cream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.semantics { contentDescription = "Back" }
            ) {
                Icon(KriyaIcons.Back, contentDescription = null, tint = KriyaColors.BodyBrown)
            }
            Text(
                stringResource(R.string.settings_title),
                fontFamily = KriyaFonts.Display,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = KriyaColors.HeadingBrown
            )
        }

        // ------------------------------------------------------ Practice
        SectionTitle(stringResource(R.string.settings_practice))
        SettingsCard {
            // Guide-voice language (audit H1): Hindi is Premium;
            // choosing it without Premium opens the paywall.
            Text(
                stringResource(R.string.settings_language),
                fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                color = KriyaColors.BodyBrown,
                modifier = Modifier.padding(top = 2.dp)
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LanguageChoice(
                    label = "English",
                    selected = languageCode != "hi",
                    modifier = Modifier.weight(1f)
                ) { onSetLanguage("en") }
                LanguageChoice(
                    label = if (isPremium) "हिन्दी" else "हिन्दी · Premium",
                    selected = languageCode == "hi" && isPremium,
                    modifier = Modifier.weight(1f)
                ) { onSetLanguage("hi") }
            }
            Text(
                stringResource(
                    if (com.kriyabreathing.app.data.PremiumConfig.ENABLED)
                        R.string.settings_language_note
                    else R.string.settings_language_note_neutral
                ),
                fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
                modifier = Modifier.padding(top = 6.dp)
            )
            ToggleRow(
                label = stringResource(R.string.settings_voice),
                checked = voiceOn,
                onCheckedChange = onToggleVoice
            )
            ToggleRow(
                label = stringResource(R.string.settings_sound),
                checked = soundOn,
                onCheckedChange = onToggleSound
            )
            ToggleRow(
                label = stringResource(R.string.settings_recorded_voice),
                checked = useRecordedVoice,
                onCheckedChange = onVoiceSource
            )
            Text(
                stringResource(R.string.settings_recorded_voice_note),
                fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        // ------------------------------------------------------ Profile (v0.5.0)
        SectionTitle("Profile")
        SettingsCard {
            var editName by remember(profile?.preferredName) {
                mutableStateOf(profile?.preferredName.orEmpty())
            }
            var editBand by remember(profile?.ageBand) {
                mutableStateOf(profile?.ageBand ?: com.kriyabreathing.app.data.AgeBand.UNSPECIFIED)
            }
            var editIntention by remember(profile?.intention) {
                mutableStateOf(profile?.intention)
            }
            if (profile?.profileDeferred == true) {
                Text(
                    stringResource(R.string.profile_deferred_body),
                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    color = KriyaColors.Ochre
                )
                Spacer(Modifier.height(8.dp))
            }
            Text(
                "What Kriyaba calls you, your age range, and what brought you here. Stored only on this phone.",
                fontSize = 13.sp, color = KriyaColors.BodyBrown
            )
            androidx.compose.material3.OutlinedTextField(
                value = editName,
                onValueChange = { editName = it },
                label = { Text("Your name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
            )
            Text(
                "Age range", fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                color = KriyaColors.HeadingBrown, modifier = Modifier.padding(top = 14.dp)
            )
            com.kriyabreathing.app.data.AgeBand.entries.forEach { band ->
                Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.material3.RadioButton(
                        selected = editBand == band,
                        onClick = { editBand = band }
                    )
                    Text(band.label, fontSize = 14.sp, color = KriyaColors.BodyBrown)
                }
            }
            if (editBand == com.kriyabreathing.app.data.AgeBand.UNDER_18) {
                Text(
                    if (com.kriyabreathing.app.data.PremiumConfig.ENABLED)
                        "Under 18: account and Premium stay closed without a parent or guardian's consent. Free practice is complete."
                    else
                        "Under 18: an account stays closed without a parent or guardian's consent. Your practice is complete.",
                    fontSize = 12.sp, color = KriyaColors.Ochre, modifier = Modifier.padding(top = 6.dp)
                )
            }
            Text(
                "What brings you to Kriya", fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                color = KriyaColors.HeadingBrown, modifier = Modifier.padding(top = 14.dp)
            )
            com.kriyabreathing.app.data.Intention.entries.forEach { option ->
                Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.material3.RadioButton(
                        selected = editIntention == option,
                        onClick = { editIntention = option }
                    )
                    Text(option.label, fontSize = 14.sp, color = KriyaColors.BodyBrown)
                }
            }
            TextButton(
                onClick = {
                    onSaveProfile(
                        (profile ?: com.kriyabreathing.app.data.UserProfile()).copy(
                            preferredName = editName.trim(),
                            ageBand = editBand,
                            intention = editIntention,
                            googleSub = if (editBand == com.kriyabreathing.app.data.AgeBand.UNDER_18) null
                                else profile?.googleSub,
                            welcomeComplete = true,
                            profileDeferred = false
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("Save profile", color = KriyaColors.Ochre, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
        }

        // ------------------------------------------------------ AI companion (v0.6.0)
        SectionTitle(stringResource(R.string.settings_ai_companion))
        SettingsCard {
            ToggleRow(
                label = stringResource(R.string.settings_kriyaba_toggle),
                checked = kriyabaConsent,
                onCheckedChange = onToggleKriyabaConsent
            )
            Text(
                stringResource(R.string.settings_kriyaba_body),
                fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
                modifier = Modifier.padding(top = 6.dp)
            )
            Text(
                stringResource(R.string.settings_kriyaba_processors),
                fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        LinkRow(stringResource(R.string.settings_privacy)) { open(EntitlementConfig.PRIVACY_URL) }

        // ------------------------------------------------------ Your data
        SectionTitle(stringResource(R.string.settings_your_data))
        SettingsCard {
            Text(
                stringResource(R.string.settings_data_body),
                fontSize = 13.sp, color = KriyaColors.BodyBrown
            )
            TextButton(
                onClick = onExportDiary,
                enabled = diaryCount > 0,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(
                    KriyaIcons.Download, contentDescription = null,
                    tint = if (diaryCount > 0) KriyaColors.Ochre else KriyaColors.SecondaryBrown,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    "  " + stringResource(R.string.settings_export_diary),
                    color = if (diaryCount > 0) KriyaColors.Ochre else KriyaColors.SecondaryBrown,
                    fontWeight = FontWeight.SemiBold, fontSize = 14.sp
                )
            }
            if (diaryCount == 0) {
                Text(
                    stringResource(R.string.settings_export_empty),
                    fontSize = 12.sp, color = KriyaColors.SecondaryBrown
                )
            }
            TextButton(
                onClick = { confirmDeleteDiary = true },
                enabled = diaryCount > 0,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(
                    stringResource(R.string.settings_delete_diary),
                    color = if (diaryCount > 0) KriyaColors.ErrorRed else KriyaColors.SecondaryBrown,
                    fontWeight = FontWeight.SemiBold, fontSize = 14.sp
                )
            }
            TextButton(
                onClick = { confirmDeleteAll = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(
                    stringResource(R.string.settings_delete_all),
                    color = KriyaColors.ErrorRed,
                    fontWeight = FontWeight.SemiBold, fontSize = 14.sp
                )
            }
        }

        // ------------------------------------------------------ Account (optional)
        SectionTitle(stringResource(R.string.settings_account))
        SettingsCard {
            Text(
                if (accountName != null)
                    stringResource(R.string.account_signed_in_as) + " " + accountName
                else if (com.kriyabreathing.app.data.PremiumConfig.ENABLED)
                    stringResource(R.string.settings_account_signed_out)
                else stringResource(R.string.settings_account_signed_out_neutral),
                fontSize = 14.sp, lineHeight = 20.sp, color = KriyaColors.BodyBrown
            )
            TextButton(
                onClick = onOpenAccount,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(
                    stringResource(R.string.settings_account_open),
                    color = KriyaColors.Ochre, fontWeight = FontWeight.SemiBold, fontSize = 14.sp
                )
            }
        }

        // ------------------------------------------------------ Premium
        // v0.7.1: hidden entirely while Premium is not offered.
        if (com.kriyabreathing.app.data.PremiumConfig.ENABLED) {
        SectionTitle(stringResource(R.string.settings_premium))
        SettingsCard {
            Text(
                if (isPremium) stringResource(R.string.settings_premium_active)
                else stringResource(R.string.settings_premium_free),
                fontSize = 14.sp, color = KriyaColors.BodyBrown
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(
                    onClick = onRestorePurchases,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text(
                        stringResource(R.string.settings_restore),
                        color = KriyaColors.Ochre, fontWeight = FontWeight.SemiBold, fontSize = 14.sp
                    )
                }
                if (isPremium) {
                    TextButton(
                        onClick = { open(EntitlementConfig.MANAGE_SUBSCRIPTIONS_URL) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text(
                            stringResource(R.string.settings_manage),
                            color = KriyaColors.Ochre, fontWeight = FontWeight.SemiBold, fontSize = 14.sp
                        )
                    }
                } else {
                    TextButton(
                        onClick = onOpenPaywall,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text(
                            stringResource(R.string.settings_view_premium),
                            color = KriyaColors.Ochre, fontWeight = FontWeight.SemiBold, fontSize = 14.sp
                        )
                    }
                }
            }
        }
        } // end Premium section (hidden while PremiumConfig.ENABLED=false)

        // ------------------------------------------------------ About
        SectionTitle(stringResource(R.string.settings_about))
        SettingsCard {
            Text(
                "Kriya Breathing ${BuildConfig.VERSION_NAME}",
                fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                color = KriyaColors.HeadingBrown
            )
            Text(
                stringResource(R.string.settings_about_body),
                fontSize = 13.sp, color = KriyaColors.BodyBrown,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        LinkRow(stringResource(R.string.settings_privacy)) { open(EntitlementConfig.PRIVACY_URL) }
        LinkRow(stringResource(R.string.settings_terms)) { open(EntitlementConfig.TERMS_URL) }
        LinkRow(stringResource(R.string.settings_support)) { open(EntitlementConfig.SUPPORT_PAGE_URL) }
        LinkRow(stringResource(R.string.settings_support_email)) { open(EntitlementConfig.SUPPORT_URL) }

        // ------------------------------------------------------ Disclosures
        SectionTitle(stringResource(R.string.settings_disclosures))
        SettingsCard {
            Text(
                stringResource(R.string.settings_ai_voice),
                fontSize = 13.sp, color = KriyaColors.BodyBrown
            )
            Text(
                stringResource(R.string.settings_medical),
                fontSize = 13.sp, color = KriyaColors.BodyBrown,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                stringResource(R.string.settings_initiation),
                fontSize = 13.sp, color = KriyaColors.BodyBrown,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                stringResource(R.string.settings_licences),
                fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        if (BuildConfig.DEBUG && com.kriyabreathing.app.data.PremiumConfig.ENABLED) {
            SectionTitle("Developer (debug build only)")
            SettingsCard {
                ToggleRow(
                    label = "Premium preview (debug only — release builds ignore this)",
                    checked = debugPreviewOn,
                    onCheckedChange = onToggleDebugPreview
                )
            }
        }

        // The classic medallion: the face Kriyaba first wore in this app,
        // kept here in honour of the original darshan (v0.4.0 artwork pass).
        SectionTitle("The classic medallion")
        SettingsCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.art_classic),
                    contentDescription = "The classic medallion portrait of Kriyaba",
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .border(2.dp, KriyaColors.GoldIcon, CircleShape),
                    contentScale = ContentScale.Crop,
                    alignment = androidx.compose.ui.BiasAlignment(0f, -0.35f)
                )
                Column(Modifier.padding(start = 14.dp)) {
                    Text(
                        "Kriyaba, as first seen",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KriyaColors.HeadingBrown
                    )
                    Text(
                        "The medallion that began Kriya Breathing. The breathing " +
                            "figure now wears a restored portrait; this classic " +
                            "darshan remains here, unchanged in spirit.",
                        fontSize = 13.sp,
                        color = KriyaColors.BodyBrown,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(28.dp))
    }

    if (confirmDeleteDiary) {
        AlertDialog(
            onDismissRequest = { confirmDeleteDiary = false },
            title = { Text(stringResource(R.string.settings_delete_diary)) },
            text = { Text(stringResource(R.string.settings_delete_diary_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteDiary = false
                    onDeleteDiary()
                }) {
                    Text(
                        stringResource(R.string.settings_delete_diary),
                        color = KriyaColors.ErrorRed
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteDiary = false }) {
                    Text(stringResource(R.string.settings_keep), color = KriyaColors.Ochre)
                }
            }
        )
    }
    if (confirmDeleteAll) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAll = false },
            title = { Text(stringResource(R.string.settings_delete_all)) },
            text = { Text(stringResource(
                if (com.kriyabreathing.app.data.PremiumConfig.ENABLED)
                    R.string.settings_delete_all_confirm
                else R.string.settings_delete_all_confirm_neutral
            )) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteAll = false
                    onDeleteAllData()
                }) {
                    Text(
                        stringResource(R.string.settings_delete_all),
                        color = KriyaColors.ErrorRed
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAll = false }) {
                    Text(stringResource(R.string.settings_keep), color = KriyaColors.Ochre)
                }
            }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = KriyaColors.Ochre,
        modifier = Modifier.padding(top = 20.dp, bottom = 6.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(KriyaColors.PaleCream, RoundedCornerShape(16.dp))
            .border(1.dp, KriyaColors.OutlineStrong, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) { content() }
}

@Composable
private fun LinkRow(label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .background(KriyaColors.PaleCream, RoundedCornerShape(14.dp))
            .border(1.dp, KriyaColors.OutlineStrong, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .semantics {
                role = Role.Button
                contentDescription = label
            }
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = KriyaColors.HeadingBrown,
            modifier = Modifier.weight(1f)
        )
        Icon(
            KriyaIcons.Forward, contentDescription = null,
            tint = KriyaColors.Ochre, modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun LanguageChoice(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .border(
                1.dp,
                if (selected) KriyaColors.GoldIcon else KriyaColors.OutlineStrong,
                RoundedCornerShape(12.dp)
            )
            .background(
                if (selected) KriyaColors.GoldTint else KriyaColors.PaleCream,
                RoundedCornerShape(12.dp)
            )
            .semantics {
                role = Role.RadioButton
                stateDescription = if (selected) "Selected" else "Not selected"
            }
    ) {
        Text(
            label,
            color = KriyaColors.HeadingBrown,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            fontSize = 14.sp, color = KriyaColors.BodyBrown,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = KriyaColors.White,
                checkedTrackColor = KriyaColors.GoldIcon,
                uncheckedThumbColor = KriyaColors.SecondaryBrown,
                uncheckedTrackColor = KriyaColors.GoldTint,
                uncheckedBorderColor = KriyaColors.OutlineStrong
            ),
            modifier = Modifier.semantics {
                contentDescription = label
                stateDescription = if (checked) "On" else "Off"
            }
        )
    }
}
