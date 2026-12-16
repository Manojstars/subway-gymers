package com.kriyabreathing.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kriyabreathing.app.R
import com.kriyabreathing.app.account.AccountState
import com.kriyabreathing.app.billing.EntitlementConfig

/**
 * Optional account (v0.3.0). One primary action per state:
 * signed out → Sign in with Google; signed in → Sign out.
 * Account deletion (Go-Live A3) is always reachable from here and
 * explains that Play subscriptions are cancelled in Google Play.
 *
 * The free core is never gated: copy states plainly that practice
 * works fully without an account.
 */
@Composable
fun AccountScreen(
    state: AccountState,
    isConfigured: Boolean,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onBack: () -> Unit,
    under18Restricted: Boolean = false
) {
    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(KriyaColors.Cream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        if (under18Restricted) {
            androidx.compose.material3.Card(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
                shape = RoundedCornerShape(Tokens.RadiusCard)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "Accounts need a guardian", fontFamily = KriyaFonts.Display,
                        fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
                        color = KriyaColors.HeadingBrown
                    )
                    Text(
                        "For practitioners under 18, creating an account needs a parent or " +
                            "guardian's consent under India's DPDP Act. Your practice needs " +
                            "no account at all — it is complete and free on this phone.",
                        fontSize = 14.sp, color = KriyaColors.BodyBrown,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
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
                stringResource(R.string.account_title),
                fontFamily = KriyaFonts.Display,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = KriyaColors.HeadingBrown
            )
        }

        Spacer(Modifier.height(10.dp))
        AccountCard {
            Text(
                stringResource(R.string.account_optional_note),
                fontSize = 14.sp, lineHeight = 20.sp, color = KriyaColors.BodyBrown
            )
            Text(
                stringResource(
                    if (com.kriyabreathing.app.data.PremiumConfig.ENABLED)
                        R.string.account_benefits
                    else R.string.account_benefits_neutral
                ),
                fontSize = 13.sp, lineHeight = 19.sp, color = KriyaColors.SecondaryBrown,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Spacer(Modifier.height(14.dp))
        when (state) {
            is AccountState.SignedIn -> {
                val profile = state.profile
                AccountCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(KriyaColors.GoldTint)
                                .border(2.dp, KriyaColors.GoldIcon, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                profile.initial,
                                fontFamily = KriyaFonts.Display,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = KriyaColors.HeadingBrown
                            )
                        }
                        Column(Modifier.padding(start = 14.dp)) {
                            Text(
                                stringResource(R.string.account_signed_in_as),
                                fontSize = 12.sp, color = KriyaColors.SecondaryBrown
                            )
                            Text(
                                profile.name,
                                fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                                color = KriyaColors.HeadingBrown
                            )
                            Text(profile.email, fontSize = 13.sp, color = KriyaColors.BodyBrown)
                        }
                    }
                    Text(
                        stringResource(
                            if (com.kriyabreathing.app.data.PremiumConfig.ENABLED)
                                R.string.account_identity_note
                            else R.string.account_identity_note_neutral
                        ),
                        fontSize = 13.sp, lineHeight = 19.sp, color = KriyaColors.SecondaryBrown,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KriyaColors.GoldEnd,
                            contentColor = KriyaColors.OnGold
                        )
                    ) {
                        Text(
                            stringResource(R.string.account_sign_out),
                            fontSize = 15.sp, fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        stringResource(R.string.account_sign_out_note),
                        fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            AccountState.SigningIn -> {
                AccountCard {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(color = KriyaColors.GoldIcon)
                        Text(
                            stringResource(R.string.account_signing_in),
                            fontSize = 14.sp, color = KriyaColors.BodyBrown,
                            modifier = Modifier.padding(start = 12.dp)
                        )
                    }
                }
            }

            else -> {
                AccountCard {
                    if (under18Restricted) {
                        Text(
                            "Sign-in stays closed until a parent or guardian helps you set it up.",
                            fontSize = 14.sp, lineHeight = 20.sp, color = KriyaColors.BodyBrown
                        )
                    } else if (!isConfigured) {
                        Text(
                            stringResource(R.string.account_not_configured),
                            fontSize = 14.sp, lineHeight = 20.sp, color = KriyaColors.BodyBrown
                        )
                    } else {
                        Button(
                            onClick = onSignIn,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KriyaColors.GoldEnd,
                                contentColor = KriyaColors.OnGold
                            )
                        ) {
                            Text(
                                stringResource(R.string.account_sign_in_google),
                                fontSize = 15.sp, fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (state is AccountState.SignInFailed) {
                        Text(
                            stringResource(R.string.account_error),
                            fontSize = 13.sp, color = KriyaColors.SecondaryBrown,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                }
            }
        }

        // ------------------------------------------ Account deletion (A3)
        Spacer(Modifier.height(14.dp))
        AccountCard {
            TextButton(
                onClick = { confirmDelete = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(
                    stringResource(R.string.account_delete),
                    color = KriyaColors.Ochre, fontWeight = FontWeight.SemiBold, fontSize = 14.sp
                )
            }
            // v0.7.1: subscription management only exists while
            // Premium is offered.
            if (com.kriyabreathing.app.data.PremiumConfig.ENABLED) TextButton(
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse(EntitlementConfig.MANAGE_SUBSCRIPTIONS_URL)
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(
                    stringResource(R.string.account_delete_play_link),
                    color = KriyaColors.Ochre, fontWeight = FontWeight.SemiBold, fontSize = 14.sp
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.account_delete)) },
            text = { Text(stringResource(
                if (com.kriyabreathing.app.data.PremiumConfig.ENABLED)
                    R.string.account_delete_confirm
                else R.string.account_delete_confirm_neutral
            )) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDeleteAccount()
                }) { Text(stringResource(R.string.account_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.settings_keep))
                }
            }
        )
    }
}

@Composable
private fun AccountCard(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(KriyaColors.PaleCream)
            .border(1.dp, KriyaColors.OutlineStrong, RoundedCornerShape(18.dp))
            .padding(18.dp)
    ) { content() }
}
