package io.github.tardosakan.jobfinder.ui.me

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.model.PayPeriod
import io.github.tardosakan.jobfinder.ui.ChoiceSwitch
import io.github.tardosakan.jobfinder.ui.SettingsViewModel
import io.github.tardosakan.jobfinder.ui.TopBar
import io.github.tardosakan.jobfinder.ui.aboveKeyboard
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme

/**
 * Settings with the app's shared [settingsViewModel] (the notification switches, kept on the
 * phone), [cvAutoViewModel] (the automatic CV, kept on the server), [payViewModel] (the pay
 * choice, kept on the server), [languageViewModel] (the account's language) and
 * [applyDetailsViewModel] (the apply details, kept on the server). [onPayChanged] and [onLanguageChanged] run once a new choice is
 * saved. Back calls [onBack].
 */
@Composable
fun SettingsRoute(
    settingsViewModel: SettingsViewModel,
    cvAutoViewModel: CvAutoViewModel,
    payViewModel: PayViewModel,
    languageViewModel: LanguageViewModel,
    applyDetailsViewModel: ApplyDetailsViewModel,
    onPayChanged: () -> Unit,
    onLanguageChanged: () -> Unit,
    onBack: () -> Unit
) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val cvAuto by cvAutoViewModel.uiState.collectAsStateWithLifecycle()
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
        pay = pay,
        onPay = { payViewModel.choose(it, onPayChanged) },
        language = language,
        onLanguage = { languageViewModel.choose(it, onLanguageChanged) },
        onBack = onBack,
        applyDetails = applyDetails,
        onApplyDetail = applyDetailsViewModel::type,
        onSaveApplyDetails = applyDetailsViewModel::save
    )
}

/**
 * Settings, opened from Me: the top bar (Back for [onBack], "Settings"); Notifications with
 * the Morning notification's On | Off ([morning]; a tap calls [onMorning]) and the Applied
 * notification's ([applied], [onApplied]); then CVs for jobs: the automatic CV's Yes | No
 * ([cvAuto]; a tap calls [onCvAuto]) with what each means, and "Not saved"; then Pay: "Show pay as" with
 * Hour | Week | Month | Year ([pay]; a tap calls [onPay]), the note under it, and "Not saved"
 * after a failed save. With no answer from the server, a line says so instead of the choices.
 * Then Language: Magyar | English ([language]; a tap calls [onLanguage] with "hu" or "en"),
 * and "Not saved" when the account didn't get it. Last, Apply details: three boxes
 * ([applyDetails]; typing gives the box and its text to [onApplyDetail]) and Save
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
    pay: PayUiState,
    onPay: (PayPeriod) -> Unit,
    language: LanguageUiState,
    onLanguage: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    applyDetails: ApplyDetailsUiState = ApplyDetailsUiState(),
    onApplyDetail: (ApplyDetail, String) -> Unit = { _, _ -> },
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
                OnOff(R.string.me_applied, applied, onApplied)
            }
            SectionLabel(R.string.me_cv_for_jobs)
            SettingsCard {
                Text(
                    stringResource(R.string.me_cv_auto),
                    style = MaterialTheme.typography.bodyMedium
                )
                val on = cvAuto.on
                if (on == null) {
                    if (cvAuto.unreachable) Muted(R.string.pay_unreachable)
                } else {
                    ChoiceSwitch(
                        choices = listOf(true, false),
                        selected = on,
                        icon = { if (it) R.drawable.ic_check else R.drawable.ic_close },
                        label = {
                            if (it) {
                                stringResource(
                                    R.string.me_yes
                                )
                            } else {
                                stringResource(R.string.me_no)
                            }
                        },
                        onSelect = onCvAuto
                    )
                }
                Muted(R.string.me_cv_auto_sub)
                if (cvAuto.notSaved) NotSaved()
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
            SettingsCard { ApplyDetailsPart(applyDetails, onApplyDetail, onSaveApplyDetails) }
        }
    }
}

/** The three apply-detail boxes, Save, and how the last save went. */
@Composable
private fun ApplyDetailsPart(
    state: ApplyDetailsUiState,
    onType: (ApplyDetail, String) -> Unit,
    onSave: () -> Unit
) {
    Muted(R.string.apply_details_sub)
    if (!state.loaded) {
        if (state.unreachable) Muted(R.string.pay_unreachable)
        return
    }
    val details = state.details
    DetailBox(R.string.apply_salary, details.salary) { onType(ApplyDetail.SALARY, it) }
    DetailBox(R.string.apply_start, details.start) { onType(ApplyDetail.START, it) }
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
        icon = { if (it) R.drawable.ic_check else R.drawable.ic_close },
        label = {
            if (it) stringResource(R.string.me_on) else stringResource(R.string.me_off)
        },
        onSelect = onSelect
    )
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
                pay = PayUiState(PayPeriod.MONTH),
                onPay = {},
                language = LanguageUiState("en"),
                onLanguage = {},
                onBack = {}
            )
        }
    }
}
