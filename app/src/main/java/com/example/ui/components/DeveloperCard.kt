package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DEVELOPER_WHATSAPP_NUMBER
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.HeroChampagne
import com.example.ui.theme.HeroMintMuted
import com.example.ui.theme.HeroObsidianEnd
import com.example.ui.theme.HeroObsidianMid
import com.example.ui.theme.HeroObsidianStart
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.WhatsAppGreenDark
import com.example.ui.theme.WhatsAppGreenLight
import com.example.ui.theme.WhatsAppOnGreenDark

/**
 * Premium Developer Profile Card displayed in Settings (#26).
 */
@Composable
fun DeveloperCard(modifier: Modifier = Modifier) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current

    val shimmer = rememberInfiniteTransition(label = "dev_glow")
    val glowAlpha by shimmer.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    val waBg = if (isDark) WhatsAppGreenDark else WhatsAppGreenLight
    val waFg = if (isDark) WhatsAppOnGreenDark else Color.White

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, HeroChampagne.copy(alpha = glowAlpha)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("developer_card")
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(HeroObsidianStart, HeroObsidianMid, HeroObsidianEnd)
                    )
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(HeroChampagne, HeroMintMuted))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Code,
                            contentDescription = null,
                            tint = Color(0xFF072226),
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "APP DEVELOPED BY",
                            style = MaterialTheme.typography.labelSmall,
                            color = HeroChampagne.copy(alpha = 0.9f),
                            letterSpacing = 1.4.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "MD ASHIK MOLLA",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = null,
                                tint = HeroMintMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = "Designed with dedication, built with innovation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.08f)
                ) {
                    Text(
                        text = if (s.language == AppLanguage.EN) {
                            "Planned, designed, and developed by MD. ASHIK MOLLA with the vision of making cooperative society operations modern, transparent, and technology-driven."
                        } else {
                            "এই অ্যাপের পরিকল্পনা, ডিজাইন ও উন্নয়নে অবদান রেখেছেন MD. ASHIK MOLLA। তাঁর উদ্যোগ ও চিন্তাধারার মাধ্যমে সমিতির কার্যক্রমকে আরও আধুনিক, স্বচ্ছ ও প্রযুক্তিনির্ভর করার প্রচেষ্টা নেওয়া হয়েছে।"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f),
                        lineHeight = 20.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                // Bug report note
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.BugReport,
                        contentDescription = null,
                        tint = HeroChampagne,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "এ্যাপে যদি কোন বাগ বা ভুল পেয়ে থাকেন তাহলে অনুগ্রহ করে ক্রিয়েটর কে জানান।",
                        style = MaterialTheme.typography.labelSmall,
                        color = HeroChampagne.copy(alpha = 0.95f)
                    )
                }

                // WhatsApp button (01650006474)
                Button(
                    onClick = { openDeveloperWhatsApp(context, DEVELOPER_WHATSAPP_NUMBER) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = waBg,
                        contentColor = waFg
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("developer_whatsapp_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Chat,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "WhatsApp • $DEVELOPER_WHATSAPP_NUMBER",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun openDeveloperWhatsApp(context: Context, rawPhone: String) {
    val digits = rawPhone.filter { it.isDigit() }
    val normalized = when {
        digits.startsWith("880") -> digits
        digits.startsWith("0") -> "88$digits"
        else -> "880$digits"
    }
    try {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://wa.me/$normalized")
        )
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "WhatsApp খোলা যায়নি।", Toast.LENGTH_SHORT).show()
    }
}
