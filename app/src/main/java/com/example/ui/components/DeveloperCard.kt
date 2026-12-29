package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DEVELOPER_WHATSAPP_NUMBER
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.PlayfairDisplayFontFamily

private val LuxuryObsidian = Color(0xFF0E0D0B)
private val LuxuryCharcoal = Color(0xFF191611)
private val LuxuryUmber = Color(0xFF211B10)
private val AntiqueGold = Color(0xFFD4AF5A)
private val ChampagneGold = Color(0xFFEFD79B)
private val DeepGold = Color(0xFF9C7B32)
private val IvoryText = Color(0xFFF7F2E6)

/**
 * Compact Luxury Golden Developer Card displayed at the bottom of Settings.
 * Pairs a deep obsidian-espresso surface with refined antique gold accents and
 * Playfair Display serif typography — clean, executive, zero clutter.
 */
@Composable
fun DeveloperCard(modifier: Modifier = Modifier) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val isEn = s.language == AppLanguage.EN

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(
                    ChampagneGold.copy(alpha = 0.72f),
                    DeepGold.copy(alpha = 0.35f),
                    AntiqueGold.copy(alpha = 0.65f)
                )
            )
        ),
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("developer_card")
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(LuxuryObsidian, LuxuryCharcoal, LuxuryUmber)
                    )
                )
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AntiqueGold.copy(alpha = 0.14f),
                        border = BorderStroke(0.8.dp, AntiqueGold.copy(alpha = 0.55f)),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Code,
                                contentDescription = null,
                                tint = ChampagneGold,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "DEVELOPER & ARCHITECT",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                letterSpacing = 1.6.sp
                            ),
                            color = AntiqueGold,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "MD ASHIK MOLLA",
                                fontFamily = PlayfairDisplayFontFamily,
                                fontSize = 18.sp,
                                lineHeight = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = IvoryText,
                                letterSpacing = 0.6.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = ChampagneGold,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(
                    thickness = 0.7.dp,
                    color = AntiqueGold.copy(alpha = 0.22f)
                )

                Text(
                    text = if (isEn) {
                        "Crafted for modern, transparent society management. Report bugs or share suggestions anytime."
                    } else {
                        "আধুনিক ও স্বচ্ছ সমিতি ব্যবস্থাপনার জন্য নির্মিত। যেকোনো সমস্যা বা পরামর্শে সরাসরি যোগাযোগ করুন।"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    ),
                    color = IvoryText.copy(alpha = 0.78f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Button(
                    onClick = { openDeveloperWhatsApp(context, DEVELOPER_WHATSAPP_NUMBER) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AntiqueGold,
                        contentColor = Color(0xFF1A1407)
                    ),
                    shape = RoundedCornerShape(11.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .pressBounce(0.97f)
                        .testTag("developer_whatsapp_button")
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_whatsapp),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "WhatsApp • $DEVELOPER_WHATSAPP_NUMBER",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.5.sp,
                            letterSpacing = 0.3.sp
                        ),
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
