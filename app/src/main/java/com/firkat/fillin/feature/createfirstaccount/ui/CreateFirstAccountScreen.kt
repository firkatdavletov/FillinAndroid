package com.firkat.fillin.feature.createfirstaccount.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.firkat.fillin.R
import com.firkat.fillin.feature.budgetprofile.domain.BudgetCurrency
import com.firkat.fillin.fmdesignsystem.FMBottomSheet
import com.firkat.fillin.fmdesignsystem.FMOutlinedButton
import com.firkat.fillin.fmdesignsystem.FMPrimaryButton
import com.firkat.fillin.fmdesignsystem.FMSnackbar
import com.firkat.fillin.fmdesignsystem.FMSnackbarType
import com.firkat.fillin.fmdesignsystem.FMTextButton
import com.firkat.fillin.fmdesignsystem.FMTextField
import com.firkat.fillin.fmdesignsystem.FMTheme
import com.firkat.fillin.fmdesignsystem.R as FMR
import java.text.NumberFormat
import java.util.Locale
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun CreateFirstAccountScreen(
    sourceScreen: FirstAccountSourceScreen,
    onSwitchAccount: () -> Unit,
    onAccountCreated: () -> Unit,
    viewModel: CreateFirstAccountViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val switchAccount by rememberUpdatedState(onSwitchAccount)
    val accountCreated by rememberUpdatedState(onAccountCreated)
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.events.collect { event ->
                when (event) {
                    CreateFirstAccountEvent.SwitchAccount -> if (!viewModel.state.value.isSaving) switchAccount()
                    CreateFirstAccountEvent.OpenHome -> accountCreated()
                }
            }
        }
    }
    CreateFirstAccountContent(
        state = state,
        showSwitchAccount = sourceScreen == FirstAccountSourceScreen.Launch ||
            sourceScreen == FirstAccountSourceScreen.AuthenticationFlow,
        onAction = viewModel::onAction
    )
}

@Composable
private fun CreateFirstAccountContent(
    state: CreateFirstAccountState,
    showSwitchAccount: Boolean,
    onAction: (CreateFirstAccountAction) -> Unit,
    modifier: Modifier = Modifier
) {
    FMTheme {
        val dimensions = FMTheme.dimensions
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .background(FMTheme.colors.background)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .testTag("create_first_account_screen"),
            contentAlignment = Alignment.TopCenter
        ) {
            val wide = maxWidth > 728.dp
            val stagePadding = (maxHeight * 0.07f).coerceIn(dimensions.spaceLarge, 80.dp)
            val layoutSpacing = if (wide) (maxWidth * 0.06f).coerceIn(32.dp, 72.dp) else dimensions.spaceLarge
            val columnSpacing = (maxWidth * 0.08f).coerceIn(40.dp, 100.dp)
            val titleSize = (maxWidth.value * 0.06f).coerceIn(44f, 76f).sp
            val titleStyle = FMTheme.typography.displayTitle.copy(fontSize = titleSize, lineHeight = titleSize)
            val form: @Composable (Modifier) -> Unit = { formModifier ->
                AccountForm(
                    name = state.name,
                    currency = state.currency,
                    amount = state.amount,
                    nameError = if (state.nameInvalid) stringResource(R.string.first_account_name_error) else null,
                    amountError = if (state.amountInvalid) {
                        stringResource(R.string.first_account_amount_error)
                    } else {
                        null
                    },
                    saveError = state.saveError?.let { stringResource(it) },
                    isSaving = state.isSaving,
                    spacing = if (wide) dimensions.spaceLarge else dimensions.spaceMedium,
                    onNameChanged = { onAction(CreateFirstAccountAction.NameChanged(it)) },
                    onAmountChanged = { onAction(CreateFirstAccountAction.AmountChanged(it)) },
                    onCurrencyClick = { onAction(CreateFirstAccountAction.CurrencyClicked) },
                    onCreateClick = { onAction(CreateFirstAccountAction.CreateClicked) },
                    onSwitchAccountClick = if (showSwitchAccount) {
                        { onAction(CreateFirstAccountAction.SwitchAccountClicked) }
                    } else {
                        null
                    },
                    modifier = formModifier
                )
            }
            Column(
                modifier = Modifier
                    .padding(horizontal = dimensions.spaceLarge)
                    .widthIn(max = if (wide) 1024.dp else 420.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = stagePadding),
                verticalArrangement = Arrangement.spacedBy(layoutSpacing)
            ) {
                AccountBrand()
                if (wide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(columnSpacing)) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(dimensions.spaceExtraLarge)
                        ) {
                            AccountIntro(titleStyle)
                            AccountBalanceCard(state.name, state.amount, state.currency)
                        }
                        form(Modifier.weight(0.9f))
                    }
                } else {
                    AccountIntro(titleStyle)
                    form(Modifier.fillMaxWidth())
                }
            }
        }
        if (state.currencyPickerVisible) {
            val onDismiss = { onAction(CreateFirstAccountAction.CurrencyPickerDismissed) }
            FMBottomSheet(onDismissRequest = onDismiss) {
                CurrencySheetContent(
                    currency = state.currency,
                    onSelect = { onAction(CreateFirstAccountAction.CurrencySelected(it)) },
                    onDismiss = onDismiss
                )
            }
        }
    }
}

@Composable
private fun AccountBrand(
    modifier: Modifier = Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(FMTheme.dimensions.spaceMedium)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(FMR.drawable.fm_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.size(38.dp)
            )
            Text(
                text = stringResource(R.string.first_account_brand),
                style = FMTheme.typography.subtitle.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                color = FMTheme.colors.text
            )
        }
        HorizontalDivider(color = FMTheme.colors.controlPressed)
    }
}

@Composable
private fun AccountIntro(
    titleStyle: TextStyle,
    modifier: Modifier = Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(FMTheme.dimensions.spaceSmall)) {
        Text(
            text = stringResource(R.string.first_account_title),
            style = titleStyle,
            color = FMTheme.colors.text,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = stringResource(R.string.first_account_description),
            style = FMTheme.typography.subtitle,
            color = FMTheme.colors.textMuted
        )
    }
}

@Composable
private fun AccountBalanceCard(
    name: String,
    amount: String,
    currency: BudgetCurrency,
    modifier: Modifier = Modifier
) {
    val colors = FMTheme.colors
    val typography = FMTheme.typography
    val displayAmount = remember(amount) {
        val number = normalizeFirstAccountAmount(amount)?.toBigDecimalOrNull()
        if (number == null) {
            amount.ifBlank { "0,00" }
        } else {
            NumberFormat.getNumberInstance(Locale.forLanguageTag("ru-RU")).apply {
                minimumFractionDigits = 2
                maximumFractionDigits = number.scale().coerceIn(2, 340)
            }.format(number)
        }
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.controlHover)
            .drawBehind {
                drawRect(color = colors.accent, size = Size(3.dp.toPx(), size.height))
                val stripeStart = size.width * 0.74f
                val slant = size.height * 0.58f
                val stripeStep = 12.dp.toPx()
                clipRect(left = stripeStart) {
                    var x = stripeStart
                    while (x < size.width + slant) {
                        drawLine(
                            color = colors.controlPressed,
                            start = Offset(x, 0f),
                            end = Offset(x - slant, size.height),
                            strokeWidth = 2.dp.toPx()
                        )
                        x += stripeStep
                    }
                }
            }
            .padding(FMTheme.dimensions.spaceLarge)
    ) {
        Text(
            text = name.trim().ifBlank { stringResource(R.string.first_account_preview_name) },
            style = typography.button,
            color = colors.text
        )
        Text(
            text = stringResource(R.string.first_account_preview_balance),
            style = typography.brand.copy(letterSpacing = 0.sp),
            color = colors.textMuted,
            modifier = Modifier.padding(top = FMTheme.dimensions.spaceExtraLarge)
        )
        Text(
            text = stringResource(R.string.first_account_preview_amount, displayAmount, currency.symbol),
            style = typography.subtitle.copy(fontSize = 28.sp, lineHeight = 35.sp, fontWeight = FontWeight.SemiBold),
            color = colors.text
        )
    }
}

@Composable
private fun AccountForm(
    name: String,
    currency: BudgetCurrency,
    amount: String,
    nameError: String?,
    amountError: String?,
    saveError: String?,
    isSaving: Boolean,
    spacing: Dp,
    onNameChanged: (String) -> Unit,
    onAmountChanged: (String) -> Unit,
    onCurrencyClick: () -> Unit,
    onCreateClick: () -> Unit,
    onSwitchAccountClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(spacing)) {
        FMTextField(
            value = name,
            onValueChange = onNameChanged,
            label = stringResource(R.string.first_account_name),
            placeholder = stringResource(R.string.first_account_name_hint),
            error = nameError,
            enabled = !isSaving,
            inputModifier = Modifier.testTag("first_account_name")
        )
        Column(verticalArrangement = Arrangement.spacedBy(FMTheme.dimensions.spaceSmall)) {
            Text(
                text = stringResource(R.string.first_account_currency),
                style = FMTheme.typography.brand.copy(letterSpacing = 0.sp),
                color = FMTheme.colors.text
            )
            FMOutlinedButton(
                text = currencyLabel(currency),
                onClick = {
                    focusManager.clearFocus()
                    onCurrencyClick()
                },
                modifier = Modifier.fillMaxWidth().testTag("first_account_currency"),
                enabled = !isSaving,
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = FMTheme.colors.textMuted
                    )
                }
            )
        }
        FMTextField(
            value = amount,
            onValueChange = onAmountChanged,
            label = stringResource(R.string.first_account_amount),
            placeholder = stringResource(R.string.first_account_amount_hint),
            error = amountError,
            enabled = !isSaving,
            inputModifier = Modifier.testTag("first_account_amount"),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            suffix = { Text(text = currency.symbol, color = FMTheme.colors.textMuted) }
        )
        if (saveError != null) {
            FMSnackbar(
                message = saveError,
                type = FMSnackbarType.Error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        FMPrimaryButton(
            text = stringResource(R.string.first_account_submit),
            onClick = {
                focusManager.clearFocus()
                onCreateClick()
            },
            modifier = Modifier.fillMaxWidth(),
            isLoading = isSaving,
            trailingIcon = { Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null) }
        )
        if (onSwitchAccountClick != null) {
            FMOutlinedButton(
                text = stringResource(R.string.first_account_switch_account),
                onClick = onSwitchAccountClick,
                modifier = Modifier.fillMaxWidth(),
                enabled = !isSaving
            )
        }
    }
}

@Composable
private fun CurrencySheetContent(
    currency: BudgetCurrency,
    onSelect: (BudgetCurrency) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dimensions = FMTheme.dimensions
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = dimensions.spaceLarge, end = dimensions.spaceLarge, bottom = dimensions.spaceLarge),
        verticalArrangement = Arrangement.spacedBy(dimensions.spaceSmall)
    ) {
        Text(
            text = stringResource(R.string.first_account_currency_sheet_title),
            style = FMTheme.typography.subtitle.copy(fontWeight = FontWeight.SemiBold),
            color = FMTheme.colors.text,
            modifier = Modifier.padding(bottom = dimensions.spaceSmall).semantics { heading() }
        )
        BudgetCurrency.entries.forEach { option ->
            val isSelected = option == currency
            FMOutlinedButton(
                text = currencyLabel(option),
                onClick = { onSelect(option) },
                modifier = Modifier.fillMaxWidth().semantics { selected = isSelected },
                selected = isSelected,
                trailingIcon = if (isSelected) {
                    { Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = FMTheme.colors.accent) }
                } else {
                    null
                }
            )
        }
        FMTextButton(
            text = stringResource(R.string.first_account_currency_cancel),
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun currencyLabel(
    currency: BudgetCurrency
): String {
    val name = when (currency) {
        BudgetCurrency.RUB -> R.string.budget_currency_rub
        BudgetCurrency.KZT -> R.string.first_account_currency_kzt
        BudgetCurrency.USD -> R.string.budget_currency_usd
        BudgetCurrency.EUR -> R.string.budget_currency_eur
    }
    return stringResource(R.string.first_account_currency_option, stringResource(name), currency.name)
}

@Preview(name = "Phone", widthDp = 390, heightDp = 820, locale = "ru")
@Preview(name = "Phone at night", widthDp = 390, heightDp = 820, locale = "ru", uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Large text", widthDp = 320, heightDp = 640, locale = "ru", fontScale = 2f)
@Preview(name = "Wide, empty form", widthDp = 840, heightDp = 600, locale = "ru")
@Composable
private fun FirstAccountPreview() {
    CreateFirstAccountContent(state = CreateFirstAccountState(), showSwitchAccount = true, onAction = {})
}

@Preview(name = "Wide, filled form", widthDp = 960, heightDp = 640, locale = "ru", uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Phone, filled form", widthDp = 390, heightDp = 820, locale = "ru")
@Composable
private fun FilledFirstAccountPreview() {
    CreateFirstAccountContent(
        state = CreateFirstAccountState(
            name = "Наличные на семейные расходы",
            amount = "1250,50",
            currency = BudgetCurrency.KZT
        ),
        showSwitchAccount = false,
        onAction = {}
    )
}

@Preview(name = "Saving", widthDp = 390, heightDp = 820, locale = "ru")
@Preview(name = "Saving at night", widthDp = 390, heightDp = 820, locale = "ru", uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun SavingFirstAccountPreview() {
    CreateFirstAccountContent(
        state = CreateFirstAccountState(name = "Наличные", amount = "1250,50", isSaving = true),
        showSwitchAccount = true,
        onAction = {}
    )
}

@Preview(name = "Input errors", widthDp = 390, heightDp = 820, locale = "ru")
@Preview(name = "Input errors at night", widthDp = 390, heightDp = 820, locale = "ru", uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun InvalidFirstAccountPreview() {
    CreateFirstAccountContent(
        state = CreateFirstAccountState(amount = "12,345", nameInvalid = true, amountInvalid = true),
        showSwitchAccount = true,
        onAction = {}
    )
}

@Preview(name = "Save error", widthDp = 390, heightDp = 820, locale = "ru")
@Preview(name = "Save error at night", widthDp = 390, heightDp = 820, locale = "ru", uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun FirstAccountSaveErrorPreview() {
    CreateFirstAccountContent(
        state = CreateFirstAccountState(
            name = "Наличные",
            amount = "1250,50",
            saveError = R.string.first_account_save_error
        ),
        showSwitchAccount = true,
        onAction = {}
    )
}

@Preview(name = "Currency picker", widthDp = 390, locale = "ru")
@Preview(name = "Currency picker at night", widthDp = 390, locale = "ru", uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun CurrencySheetPreview() {
    FMTheme {
        CurrencySheetContent(
            currency = BudgetCurrency.KZT,
            onSelect = {},
            onDismiss = {},
            modifier = Modifier.background(FMTheme.colors.controlHover)
        )
    }
}
