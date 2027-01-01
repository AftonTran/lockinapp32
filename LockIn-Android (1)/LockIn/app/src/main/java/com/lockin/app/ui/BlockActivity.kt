package com.lockin.app.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lockin.app.LockInApplication
import com.lockin.app.MainActivity
import com.lockin.app.ui.navigation.LockInRoute
import com.lockin.app.ui.theme.BankAmber
import com.lockin.app.ui.theme.BankAmberDim
import com.lockin.app.ui.theme.BlockCoral
import com.lockin.app.ui.theme.BlockCoralDim
import com.lockin.app.ui.theme.FocusEmerald
import com.lockin.app.ui.theme.LockInTheme
import com.lockin.app.ui.theme.ObsidianBg
import com.lockin.app.ui.theme.SurfaceBorder
import com.lockin.app.ui.theme.TextPrimary
import com.lockin.app.ui.theme.TextSecondary
import com.lockin.app.util.TimeFormatters
import kotlinx.coroutines.launch

/**
 * Full-screen dark block prompt shown whenever a user hits a blocked feed/app
 * with zero active unlock pass time.
 */
class BlockActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appName = intent.getStringExtra(EXTRA_APP_NAME) ?: "Blocked App"
        val ruleTitle = intent.getStringExtra(EXTRA_RULE_TITLE) ?: "Short-Form Feed"
        val reason = intent.getStringExtra(EXTRA_REASON) ?: "This feed is locked."

        setContent {
            LockInTheme {
                val repository = LockInApplication.instance.repository
                val state by repository.state.collectAsState()
                val scope = rememberCoroutineScope()

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBg)
                        .padding(28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(CircleShape)
                            .background(BlockCoralDim),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = BlockCoral,
                            modifier = Modifier.size(44.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = "$appName • $ruleTitle",
                        style = MaterialTheme.typography.labelLarge,
                        color = BlockCoral
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Stay Locked In.",
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "$reason Earn scroll time by finishing a focus session first.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Surface(
                        color = BankAmberDim,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BankAmber.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "Banked Balance: ${TimeFormatters.formatDurationShort(state.bankedScrollSeconds)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = BankAmber,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    Button(
                        onClick = {
                            startActivity(
                                Intent(this@BlockActivity, MainActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                                    putExtra(MainActivity.EXTRA_START_ROUTE, LockInRoute.STUDY.route)
                                }
                            )
                            finish()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FocusEmerald,
                            contentColor = ObsidianBg
                        )
                    ) {
                        Text(
                            text = "Start Studying to Earn Time",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (state.bankedScrollSeconds > 0L) {
                        val passDuration = minOf(5 * 60L, state.bankedScrollSeconds)
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    repository.startUnlockPass(passDuration)
                                    finish()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, BankAmber.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "Use ${TimeFormatters.formatDurationShort(passDuration)} Pass",
                                color = BankAmber
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    TextButton(
                        onClick = {
                            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                                addCategory(Intent.CATEGORY_HOME)
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            }
                            startActivity(homeIntent)
                            finish()
                        }
                    ) {
                        Text("Back to Home", color = TextSecondary)
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_APP_NAME = "extra_app_name"
        const val EXTRA_RULE_TITLE = "extra_rule_title"
        const val EXTRA_REASON = "extra_reason"
    }
}
