package ke.co.scxlabs.synchela.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import ke.co.scxlabs.synchela.ui.components.Notice
import ke.co.scxlabs.synchela.ui.components.NoticeTone
import ke.co.scxlabs.synchela.ui.theme.Synchela

@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    onSignedIn: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    val colors = Synchela.colors
    val isSignUp = state.mode == LoginViewModel.Mode.SIGN_UP

    Box(
        modifier = Modifier.fillMaxSize().background(colors.bg),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(Synchela.space.s6),
            verticalArrangement = Arrangement.spacedBy(Synchela.space.s4),
        ) {
            Text(
                text = "SyncHela",
                color = colors.ink,
                fontSize = Synchela.fontSizes.xxl,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = "Personal finance built for Kenya.",
                color = colors.ink3,
                fontSize = Synchela.fontSizes.base,
            )

            Box(Modifier.height(Synchela.space.s4))

            state.error?.let { message ->
                Notice(message = message, tone = NoticeTone.ERROR)
            }

            OutlinedTextField(
                value = state.email,
                onValueChange = viewModel::email,
                label = { Text("Email") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                ),
                shape = RoundedCornerShape(Synchela.shapes.tile),
                modifier = Modifier.fillMaxWidth(),
            )

            if (isSignUp) {
                OutlinedTextField(
                    value = state.displayName,
                    onValueChange = viewModel::displayName,
                    label = { Text("Your name") },
                    singleLine = true,
                    shape = RoundedCornerShape(Synchela.shapes.tile),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            OutlinedTextField(
                value = state.password,
                onValueChange = viewModel::password,
                label = { Text(if (isSignUp) "Password (12 characters or more)" else "Password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
                shape = RoundedCornerShape(Synchela.shapes.tile),
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = { viewModel.submit(onSignedIn) },
                enabled = state.canSubmit,
                shape = RoundedCornerShape(Synchela.shapes.pill),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                if (state.submitting) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.height(20.dp))
                } else {
                    Text(if (isSignUp) "Create account" else "Sign in")
                }
            }

            TextButton(onClick = viewModel::switchMode, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (isSignUp) "I already have an account" else "Create an account",
                    color = colors.accent,
                )
            }
        }
    }
}
