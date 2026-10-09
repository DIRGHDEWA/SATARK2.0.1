package com.example.ui.screens

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BackendService
import com.example.data.SessionManager
import com.example.ui.AuthViewModel
import kotlinx.coroutines.launch
import java.util.Calendar

private val NavyBackground = Color(0xFFF8FAFC)
private val DeepNavy = Color(0xFF0F172A)
private val BrandTeal = Color(0xFF0D9488)
private val LightTeal = Color(0xFFCCFBF1)
private val CardBorderColor = Color(0xFFE2E8F0)
private val TextSecondary = Color(0xFF64748B)

@Composable
private fun authTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = DeepNavy,
    unfocusedTextColor = DeepNavy,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
    focusedBorderColor = BrandTeal,
    unfocusedBorderColor = CardBorderColor,
    focusedLabelColor = BrandTeal,
    unfocusedLabelColor = TextSecondary,
    focusedPlaceholderColor = TextSecondary,
    unfocusedPlaceholderColor = TextSecondary,
    cursorColor = BrandTeal
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignupScreen(
    authViewModel: AuthViewModel,
    onNavigateToLogin: () -> Unit,
    onSignupSuccess: (registeredUsername: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val signupState by authViewModel.signupState.collectAsState()
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    // Native DatePickerDialog configured to disallow future dates
    val showDatePicker = {
        val calendar = Calendar.getInstance()
        val currentYear = calendar.get(Calendar.YEAR)
        val currentMonth = calendar.get(Calendar.MONTH)
        val currentDay = calendar.get(Calendar.DAY_OF_MONTH)

        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                authViewModel.onSignupDobSelected(year, month, dayOfMonth)
            },
            currentYear - 20, // Default opening around age 20
            currentMonth,
            currentDay
        ).apply {
            datePicker.maxDate = System.currentTimeMillis()
            show()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NavyBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // ==================== SATARK BRANDING ====================
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(LightTeal),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.satark_logo),
                    contentDescription = "SATARK Logo",
                    modifier = Modifier.size(50.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "SATARK",
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp,
                color = DeepNavy,
                modifier = Modifier.testTag("satark_signup_brand_title")
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(BrandTeal)
                )
                Text(
                    text = "Protection Active",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BrandTeal,
                    modifier = Modifier.testTag("satark_signup_protection_status")
                )
            }

            Text(
                text = "Create an account to activate your personal safety shield",
                fontSize = 13.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp, bottom = 20.dp)
            )

            // ==================== ERROR BANNER ====================
            signupState.errorMessage?.let { errorText ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .testTag("signup_error_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = Color(0xFFDC2626),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = errorText,
                            color = Color(0xFFB91C1C),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // ==================== REGISTRATION FORM CARD ====================
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, CardBorderColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_form_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "New User Registration",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepNavy
                    )

                    // 1. Full Name
                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = signupState.fullNameInput,
                            onValueChange = { authViewModel.onSignupFullNameChange(it) },
                            label = { Text("Full Name *") },
                            placeholder = { Text("Enter your full name") },
                            leadingIcon = {
                                Icon(Icons.Default.Person, contentDescription = null, tint = BrandTeal)
                            },
                            isError = signupState.fullNameError != null,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = authTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("full_name_input")
                        )
                        if (signupState.fullNameError != null) {
                            Text(
                                text = signupState.fullNameError!!,
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .padding(start = 12.dp, top = 4.dp)
                                    .testTag("full_name_error_text")
                            )
                        }
                    }

                    // 2. Username
                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = signupState.usernameInput,
                            onValueChange = { authViewModel.onSignupUsernameChange(it) },
                            label = { Text("Username *") },
                            placeholder = { Text("e.g. dirgh123") },
                            leadingIcon = {
                                Icon(Icons.Default.Person, contentDescription = null, tint = BrandTeal)
                            },
                            isError = signupState.usernameError != null,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = authTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("username_input")
                        )
                        if (signupState.usernameError != null) {
                            Text(
                                text = signupState.usernameError!!,
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .padding(start = 12.dp, top = 4.dp)
                                    .testTag("signup_username_error_text")
                            )
                        } else {
                            Text(
                                text = "Letters and numbers, no spaces (minimum 3 chars)",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(start = 12.dp, top = 2.dp)
                            )
                        }
                    }

                    // 3. Email
                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = signupState.emailInput,
                            onValueChange = { authViewModel.onSignupEmailChange(it) },
                            label = { Text("Email *") },
                            placeholder = { Text("user@example.com") },
                            leadingIcon = {
                                Icon(Icons.Default.Email, contentDescription = null, tint = BrandTeal)
                            },
                            isError = signupState.emailError != null,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = authTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("email_input")
                        )
                        if (signupState.emailError != null) {
                            Text(
                                text = signupState.emailError!!,
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .padding(start = 12.dp, top = 4.dp)
                                    .testTag("email_error_text")
                            )
                        }
                    }

                    // 4. Phone Number
                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = signupState.phoneInput,
                            onValueChange = { authViewModel.onSignupPhoneChange(it) },
                            label = { Text("Phone Number *") },
                            placeholder = { Text("+91 98765 43210") },
                            leadingIcon = {
                                Icon(Icons.Default.Phone, contentDescription = null, tint = BrandTeal)
                            },
                            isError = signupState.phoneError != null,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Phone,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { focusManager.clearFocus() }
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = authTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("phone_input")
                        )
                        if (signupState.phoneError != null) {
                            Text(
                                text = signupState.phoneError!!,
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .padding(start = 12.dp, top = 4.dp)
                                    .testTag("phone_error_text")
                            )
                        } else {
                            Text(
                                text = "OTP verification pipeline ready for backend integration",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(start = 12.dp, top = 2.dp)
                            )
                        }
                    }

                    // 5. Date of Birth (DatePicker with Dynamic Age Calculation)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = signupState.dobInput,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Date of Birth *") },
                            placeholder = { Text("Select Date of Birth") },
                            leadingIcon = {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = BrandTeal)
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { showDatePicker() },
                                    modifier = Modifier.testTag("open_dob_picker")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = "Pick Date of Birth",
                                        tint = BrandTeal
                                    )
                                }
                            },
                            isError = signupState.dobError != null,
                            shape = RoundedCornerShape(14.dp),
                            colors = authTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showDatePicker() }
                                .testTag("dob_input")
                        )

                        if (signupState.ageCalculated != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = LightTeal,
                                modifier = Modifier
                                    .padding(start = 12.dp, top = 6.dp)
                                    .testTag("calculated_age_chip")
                            ) {
                                Text(
                                    text = "Age: ${signupState.ageCalculated} (Calculated dynamically)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandTeal,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (signupState.dobError != null) {
                            Text(
                                text = signupState.dobError!!,
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .padding(start = 12.dp, top = 4.dp)
                                    .testTag("dob_error_text")
                            )
                        }
                    }

                    // 6. Password
                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = signupState.passwordInput,
                            onValueChange = { authViewModel.onSignupPasswordChange(it) },
                            label = { Text("Password *") },
                            placeholder = { Text("Minimum 8 characters") },
                            leadingIcon = {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = BrandTeal)
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { authViewModel.toggleSignupPasswordVisibility() },
                                    modifier = Modifier.testTag("toggle_signup_password_visibility")
                                ) {
                                    Icon(
                                        imageVector = if (signupState.isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (signupState.isPasswordVisible) "Hide password" else "Show password",
                                        tint = TextSecondary
                                    )
                                }
                            },
                            visualTransformation = if (signupState.isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            isError = signupState.passwordError != null,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = authTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("password_input")
                        )
                        if (signupState.passwordError != null) {
                            Text(
                                text = signupState.passwordError!!,
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .padding(start = 12.dp, top = 4.dp)
                                    .testTag("signup_password_error_text")
                            )
                        }
                    }

                    // 7. Confirm Password
                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = signupState.confirmPasswordInput,
                            onValueChange = { authViewModel.onSignupConfirmPasswordChange(it) },
                            label = { Text("Confirm Password *") },
                            placeholder = { Text("Re-enter password") },
                            leadingIcon = {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = BrandTeal)
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { authViewModel.toggleSignupConfirmPasswordVisibility() },
                                    modifier = Modifier.testTag("toggle_signup_confirm_password_visibility")
                                ) {
                                    Icon(
                                        imageVector = if (signupState.isConfirmPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (signupState.isConfirmPasswordVisible) "Hide password" else "Show password",
                                        tint = TextSecondary
                                    )
                                }
                            },
                            visualTransformation = if (signupState.isConfirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            isError = signupState.confirmPasswordError != null,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    if (signupState.isFormValid) {
                                        authViewModel.signup(onSuccess = onSignupSuccess)
                                    }
                                }
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = authTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("confirm_password_input")
                        )
                        if (signupState.confirmPasswordError != null) {
                            Text(
                                text = signupState.confirmPasswordError!!,
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .padding(start = 12.dp, top = 4.dp)
                                    .testTag("confirm_password_error_text")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // ==================== CREATE ACCOUNT BUTTON ====================
                    Button(
                        onClick = {
                            focusManager.clearFocus()

                            val capturedName = signupState.fullNameInput.trim()
                            val capturedPhone = signupState.phoneInput.trim()

                            android.util.Log.e("SATARK_DEBUG", ">>> CREATE ACCOUNT BUTTON CLICKED <<<")
                            android.util.Log.e("SATARK_DEBUG", "Form valid: ${signupState.isFormValid}")

                            authViewModel.signup(onSuccess = { username ->
                                android.util.Log.e("SATARK_DEBUG", ">>> authViewModel.signup SUCCEEDED for $username <<<")
                                coroutineScope.launch {
                                    android.util.Log.e("SATARK_DEBUG", ">>> Calling BackendService.registerUser... <<<")
                                    val registeredId = BackendService.registerUser(
                                        name = if (capturedName.isNotEmpty()) capturedName else username,
                                        phone = capturedPhone,
                                        emergencyContacts = emptyList()
                                    )
                                    android.util.Log.e("SATARK_DEBUG", ">>> Backend response ID: $registeredId <<<")

                                    if (registeredId != null) {
                                        SessionManager.saveUser(
                                            context = context,
                                            userId = registeredId,
                                            name = if (capturedName.isNotEmpty()) capturedName else username,
                                            phone = capturedPhone
                                        )
                                        Toast.makeText(context, "Account synced with SATARK Cloud", Toast.LENGTH_SHORT).show()
                                    } else {
                                        android.util.Log.e("SATARK_DEBUG", ">>> BackendService returned null! Check network call. <<<")
                                    }
                                    onSignupSuccess(username)
                                }
                            })
                        },
                        enabled = signupState.isFormValid && !signupState.isLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeepNavy,
                            disabledContainerColor = Color(0xFFCBD5E1),
                            contentColor = Color.White,
                            disabledContentColor = Color(0xFF94A3B8)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("create_account_button")
                    ) {
                        if (signupState.isLoading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = "CREATE ACCOUNT",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ==================== LOGIN NAVIGATION ====================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Already have an account?",
                    fontSize = 14.sp,
                    color = TextSecondary
                )
                TextButton(
                    onClick = onNavigateToLogin,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("login_nav_button")
                ) {
                    Text(
                        text = "Login",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = BrandTeal
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}