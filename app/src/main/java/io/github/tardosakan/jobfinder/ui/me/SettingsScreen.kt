package io.github.tardosakan.jobfinder.ui.me

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.PayPeriod
import io.github.tardosakan.jobfinder.model.SalaryMode
import io.github.tardosakan.jobfinder.model.StartMode
import io.github.tardosakan.jobfinder.ui.ChoiceSwitch
import io.github.tardosakan.jobfinder.ui.SettingsViewModel
import io.github.tardosakan.jobfinder.ui.TopBar
import io.github.tardosakan.jobfinder.ui.aboveKeyboard
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Settings with the app's shared [settingsViewModel] (the notification switches, kept on the
 * phone), [cvAutoViewModel] (the automatic CV, kept on the server), [autoApproveViewModel]
 * (the automatic approval, kept on the server), [payViewModel] (the pay
 * choice, kept on the server), [languageViewModel] (the account's language) and
 * [applyDetailsViewModel] (the apply details, kept on the server). [onPayChanged] and [onLanguageChanged] run once a new choice is
 * saved. Back calls [onBack].
 */
@Composable
fun SettingsRoute(
    settingsViewModel: SettingsViewModel,
    cvAutoViewModel: CvAutoViewModel,
    autoApproveViewModel: AutoApproveViewModel,
    payViewModel: PayViewModel,
    languageViewModel: LanguageViewModel,
    applyDetailsViewModel: ApplyDetailsViewModel,
    onPayChanged: () -> Unit,
    onLanguageChanged: () -> Unit,
    onBack: () -> Unit
) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val cvAuto by cvAutoViewModel.uiState.collectAsStateWithLifecycle()
    val autoApprove by autoApproveViewModel.uiState.collectAsStateWithLifecycle()
    val pay by payViewModel.uiState.collectAsStateWithLifecycle()
    val language by languageViewModel.uiState.collectAsStateWithLifecycle()
    val applyDetails by applyDetailsViewModel.uiState.collectAsStateWithLifecycle()
    SettingsScreen(
        morning = settings?.morning ?: true,
        onMorning = settingsViewModel::setMorning,
        applied = settings?.applied ?: true,
        onApplied = settingsViewModel::setApplied,
        cvAuto = cvAuto,
        onCvAuto = cvAutoViewModel::choose,
        autoApprove = autoApprove,
        onAutoApprove = autoApproveViewModel::choose,
        pay = pay,
        onPay = { payViewModel.choose(it, onPayChanged) },
        language = language,
        onLanguage = { languageViewModel.choose(it, onLanguageChanged) },
        onBack = onBack,
        applyDetails = applyDetails,
        onApplyDetail = applyDetailsViewModel::type,
        onSalaryMode = applyDetailsViewModel::chooseSalaryMode,
        onStartMode = applyDetailsViewModel::chooseStartMode,
        onStartDate = applyDetailsViewModel::pickDate,
        onSaveApplyDetails = applyDetailsViewModel::save
    )
}

/**
 * Settings, opened from Me: the top bar (Back for [onBack], "Settings"); Notifications with
 * the Morning notification's On | Off ([morning]; a tap calls [onMorning]) and the Applied
 * notification's ([applied], [onApplied]); then CVs for jobs: the automatic CV's Yes | No
 * ([cvAuto]; a tap calls [onCvAuto]) and the automatic approval's ([autoApprove],
 * [onAutoApprove]), each with what it means and "Not saved"; then Pay: "Show pay as" with
 * Hour | Week | Month | Year ([pay]; a tap calls [onPay]), the note under it, and "Not saved"
 * after a failed save. With no answer from the server, a line says so instead of the choices.
 * Then Language: Magyar | English ([language]; a tap calls [onLanguage] with "hu" or "en"),
 * and "Not saved" when the account didn't get it. Last, Apply details ([applyDetails]):
 * Expected salary's Suggest per job | Always my figure ([onSalaryMode]) and its box; Earliest
 * start's Now | Notice | From a date | My own words ([onStartMode]) and the one box that mode
 * needs (weeks, a day picked in a calendar for [onStartDate], or the words); the line under
 * the name. Typing gives the box and its text to [onApplyDetail]; Save
 * ([onSaveApplyDetails]), then "Saved" or "Not saved".
 */
@Composable
fun SettingsScreen(
    morning: Boolean,
    onMorning: (Boolean) -> Unit,
    applied: Boolean,
    onApplied: (Boolean) -> Unit,
    cvAuto: CvAutoUiState,
    onCvAuto: (Boolean) -> Unit,
    autoApprove: CvAutoUiState,
    onAutoApprove: (Boolean) -> Unit,
    pay: PayUiState,
    onPay: (PayPeriod) -> Unit,
    language: LanguageUiState,
    onLanguage: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    applyDetails: ApplyDetailsUiState = ApplyDetailsUiState(),
    onApplyDetail: (ApplyDetail, String) -> Unit = { _, _ -> },
    onSalaryMode: (SalaryMode) -> Unit = {},
    onStartMode: (StartMode) -> Unit = {},
    onStartDate: (LocalDate) -> Unit = {},
    onSaveApplyDetails: () -> Unit = {}
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopBar(title = stringResource(R.string.me_settings), onBack = onBack) }
    ) { contentPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .aboveKeyboard(contentPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionLabel(R.string.me_notifications)
            SettingsCard {
                OnOff(R.string.me_morning, morning, onMorning)
                NextSetting()
                OnOff(R.string.me_applied, applied, onApplied)
            }
            SectionLabel(R.string.me_cv_for_jobs)
            SettingsCard {
                ServerYesNo(R.string.me_cv_auto, R.string.me_cv_auto_sub, cvAuto, onCvAuto)
                NextSetting()
                ServerYesNo(
                    R.string.me_auto_approve,
                    R.string.me_auto_approve_sub,
                    autoApprove,
                    onAutoApprove
                )
            }
            SectionLabel(R.string.pay_title)
            SettingsCard {
                Text(
                    stringResource(R.string.pay_label),
                    style = MaterialTheme.typography.bodyMedium
                )
                val chosen = pay.pay
                if (chosen == null) {
                    if (pay.unreachable) Muted(R.string.pay_unreachable)
                } else {
                    ChoiceSwitch(
                        choices = PayPeriod.entries,
                        selected = chosen,
                        icon = { null },
                        label = { stringResource(it.label()) },
                        onSelect = onPay,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Muted(R.string.pay_sub)
                if (pay.notSaved) NotSaved()
            }
            SectionLabel(R.string.me_language)
            SettingsCard {
                ChoiceSwitch(
                    choices = APP_LANGUAGES,
                    selected = language.language,
                    icon = { null },
                    label = {
                        stringResource(
                            if (it ==
                                "hu"
                            ) {
                                R.string.language_hu
                            } else {
                                R.string.language_en
                            }
                        )
                    },
                    onSelect = onLanguage,
                    modifier = Modifier.fillMaxWidth()
                )
                if (language.notSaved) NotSaved()
            }
            SectionLabel(R.string.apply_details)
            SettingsCard {
                ApplyDetailsPart(
                    state = applyDetails,
                    onType = onApplyDetail,
                    onSalaryMode = onSalaryMode,
                    onStartMode = onStartMode,
                    onStartDate = onStartDate,
                    onSave = onSaveApplyDetails
                )
            }
        }
    }
}

/** The apply details: salary and start with their modes, the sign-off, Save, how it went. */
@Composable
private fun ApplyDetailsPart(
    state: ApplyDetailsUiState,
    onType: (ApplyDetail, String) -> Unit,
    onSalaryMode: (SalaryMode) -> Unit,
    onStartMode: (StartMode) -> Unit,
    onStartDate: (LocalDate) -> Unit,
    onSave: () -> Unit
) {
    Muted(R.string.apply_details_sub)
    if (!state.loaded) {
        if (state.unreachable) Muted(R.string.pay_unreachable)
        return
    }
    val details = state.details
    Text(stringResource(R.string.apply_salary), style = MaterialTheme.typography.bodyMedium)
    ChoiceSwitch(
        choices = SalaryMode.entries,
        selected = details.salaryMode,
        icon = { null },
        label = { stringResource(it.label()) },
        onSelect = onSalaryMode,
        modifier = Modifier.fillMaxWidth()
    )
    Muted(R.string.apply_salary_hint)
    // Always shown: Suggest falls back on it when there's too little data.
    DetailBox(R.string.apply_salary_figure, details.salary) { onType(ApplyDetail.SALARY, it) }
    NextSetting()
    Text(stringResource(R.string.apply_start), style = MaterialTheme.typography.bodyMedium)
    ChoiceSwitch(
        choices = StartMode.entries,
        selected = details.startMode,
        icon = { null },
        label = { stringResource(it.label()) },
        onSelect = onStartMode,
        modifier = Modifier.fillMaxWidth()
    )
    Muted(R.string.apply_start_hint)
    when (details.startMode) {
        StartMode.NOW -> Unit

        StartMode.NOTICE -> WeeksBox(state.weeks, state.badWeeks) {
            onType(ApplyDetail.WEEKS, it)
        }

        StartMode.DATE -> DayPicker(details.startDate, onStartDate)

        StartMode.TEXT -> DetailBox(R.string.apply_start_words, details.start) {
            onType(ApplyDetail.START, it)
        }
    }
    DetailBox(R.string.apply_sign_off, details.signOff) { onType(ApplyDetail.SIGN_OFF, it) }
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(onClick = onSave, enabled = !state.saving) {
            Text(stringResource(R.string.apply_save))
        }
        if (state.saved) {
            Text(
                stringResource(R.string.apply_saved),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (state.notSaved) NotSaved()
    }
}

/** One apply detail's box, its [label] above the text. */
@Composable
private fun DetailBox(@StringRes label: Int, value: String, onValue: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        label = { Text(stringResource(label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}

/** The weeks-of-notice box: digits only; [bad] (out of 0..26) shows under it in red. */
@Composable
private fun WeeksBox(text: String, bad: Boolean, onValue: (String) -> Unit) {
    OutlinedTextField(
        value = text,
        onValueChange = onValue,
        label = { Text(stringResource(R.string.apply_start_weeks)) },
        singleLine = true,
        isError = bad,
        supportingText =
            if (bad) {
                { Text(stringResource(R.string.apply_start_weeks_bad)) }
            } else {
                null
            },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth()
    )
}

/**
 * "First day" and the picked [day] (or "Pick a day") on a button that opens Material's
 * calendar; its OK gives the day to [onPick].
 */
@OptIn(ExperimentalMaterial3Api::class) // DatePicker
@Composable
private fun DayPicker(day: LocalDate?, onPick: (LocalDate) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Text(
        stringResource(R.string.apply_start_first_day),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
        Text(
            day?.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG))
                ?: stringResource(R.string.apply_start_pick_day)
        )
    }
    if (!open) return
    // The calendar counts in milliseconds since 1970 at UTC midnight.
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = day?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
    )
    DatePickerDialog(
        onDismissRequest = { open = false },
        confirmButton = {
            TextButton(
                onClick = {
                    pickerState.selectedDateMillis?.let {
                        onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    open = false
                },
                enabled = pickerState.selectedDateMillis != null
            ) {
                Text(stringResource(R.string.apply_date_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = { open = false }) {
                Text(stringResource(R.string.apply_date_cancel))
            }
        }
    ) {
        DatePicker(state = pickerState)
    }
}

@StringRes
private fun SalaryMode.label(): Int = when (this) {
    SalaryMode.SUGGEST -> R.string.apply_salary_suggest
    SalaryMode.FIXED -> R.string.apply_salary_fixed
}

@StringRes
private fun StartMode.label(): Int = when (this) {
    StartMode.NOW -> R.string.apply_start_now
    StartMode.NOTICE -> R.string.apply_start_notice
    StartMode.DATE -> R.string.apply_start_date
    StartMode.TEXT -> R.string.apply_start_text
}

@StringRes
private fun PayPeriod.label(): Int = when (this) {
    PayPeriod.HOUR -> R.string.pay_hour
    PayPeriod.WEEK -> R.string.pay_week
    PayPeriod.MONTH -> R.string.pay_month
    PayPeriod.YEAR -> R.string.pay_year
}

/** A section's small heading over its card ("Notifications", "Pay"). */
@Composable
private fun SectionLabel(@StringRes text: Int) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 16.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(
                    MaterialTheme.colorScheme.surfaceContainerLow,
                    RoundedCornerShape(12.dp)
                )
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

/** More room before the next setting of a card than between a setting's own parts. */
@Composable
private fun NextSetting() = Spacer(Modifier.height(4.dp))

/** "Not saved", in the error colour, under a choice the server didn't take. */
@Composable
private fun NotSaved() {
    Text(
        stringResource(R.string.pay_not_saved),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error
    )
}

@Composable
private fun Muted(@StringRes text: Int) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** One notification's name and its On | Off. */
@Composable
private fun OnOff(@StringRes name: Int, on: Boolean, onSelect: (Boolean) -> Unit) {
    Text(stringResource(name), style = MaterialTheme.typography.bodyMedium)
    ChoiceSwitch(
        choices = listOf(true, false),
        selected = on,
        icon = { null },
        label = {
            if (it) stringResource(R.string.me_on) else stringResource(R.string.me_off)
        },
        onSelect = onSelect,
        modifier = Modifier.fillMaxWidth()
    )
}

/**
 * A Yes | No kept on the server: its [label], the switch ([state]; a tap calls [onSelect]),
 * what it means ([hint]) and "Not saved". With no answer from the server, a line says so
 * instead of the switch.
 */
@Composable
private fun ServerYesNo(
    @StringRes label: Int,
    @StringRes hint: Int,
    state: CvAutoUiState,
    onSelect: (Boolean) -> Unit
) {
    Text(stringResource(label), style = MaterialTheme.typography.bodyMedium)
    val on = state.on
    if (on == null) {
        if (state.unreachable) Muted(R.string.pay_unreachable)
    } else {
        ChoiceSwitch(
            choices = listOf(true, false),
            selected = on,
            icon = { null },
            label = {
                if (it) stringResource(R.string.me_yes) else stringResource(R.string.me_no)
            },
            onSelect = onSelect,
            modifier = Modifier.fillMaxWidth()
        )
    }
    Muted(hint)
    if (state.notSaved) NotSaved()
}

@Preview(name = "Settings", showSystemUi = true)
@Composable
private fun SettingsScreenPreview() {
    JobFinderTheme {
        Surface {
            SettingsScreen(
                morning = true,
                onMorning = {},
                applied = false,
                onApplied = {},
                cvAuto = CvAutoUiState(false),
                onCvAuto = {},
                autoApprove = CvAutoUiState(true),
                onAutoApprove = {},
                pay = PayUiState(PayPeriod.MONTH),
                onPay = {},
                language = LanguageUiState("en"),
                onLanguage = {},
                onBack = {}
            )
        }
    }
}
