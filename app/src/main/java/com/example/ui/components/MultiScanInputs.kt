package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MultiScanTextStyles
import com.example.ui.theme.MultiScanTheme

@Composable
fun FigmaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    testTag: String = "figma_text_field",
    leadingIcon: ImageVector? = null,
    leadingPrefixText: String? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    errorText: String? = null,
    helperText: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: () -> Unit = {}
) {
    val colors = MultiScanTheme.colors
    var isFocused by remember { mutableStateOf(false) }

    val borderColor = when {
        errorText != null -> colors.danger
        isFocused && !readOnly && enabled -> colors.primary
        else -> colors.border
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.Medium),
                color = if (errorText != null) colors.danger else colors.textSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        val boxHeight = if (singleLine) 52.dp else 96.dp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = boxHeight)
                .clip(RoundedCornerShape(14.dp))
                .background(if (enabled && !readOnly) colors.bgInput else colors.bgSubtle)
                .border(
                    width = if ((isFocused && !readOnly && enabled) || errorText != null) 1.5.dp else 1.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 14.dp, vertical = if (singleLine) 0.dp else 12.dp),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (errorText != null) colors.danger else colors.textTertiary,
                    modifier = Modifier
                        .padding(top = if (singleLine) 0.dp else 2.dp)
                        .size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
            } else if (leadingPrefixText != null) {
                Text(
                    text = leadingPrefixText,
                    style = MultiScanTextStyles.BodyLarge,
                    color = colors.textTertiary
                )
                Spacer(modifier = Modifier.width(8.dp))
            }

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MultiScanTextStyles.BodyMedium,
                        color = colors.textTertiary
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    readOnly = readOnly,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused }
                        .testTag(testTag),
                    textStyle = MultiScanTextStyles.BodyMedium.copy(
                        color = if (enabled && !readOnly) colors.textPrimary else colors.textSecondary
                    ),
                    singleLine = singleLine,
                    minLines = minLines,
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = keyboardType,
                        imeAction = imeAction
                    ),
                    keyboardActions = KeyboardActions(
                        onAny = { onImeAction() }
                    )
                )
            }

            if (trailingContent != null) {
                Spacer(modifier = Modifier.width(8.dp))
                trailingContent()
            }
        }

        if (errorText != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = errorText,
                style = MultiScanTextStyles.Caption,
                color = colors.danger
            )
        } else if (helperText != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = helperText,
                style = MultiScanTextStyles.Caption,
                color = colors.textTertiary
            )
        }
    }
}

@Composable
fun FigmaPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    testTag: String = "figma_password_field",
    leadingIcon: ImageVector? = null,
    errorText: String? = null,
    helperText: String? = null,
    enabled: Boolean = true,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: () -> Unit = {}
) {
    val colors = MultiScanTheme.colors
    var isFocused by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }

    val borderColor = when {
        errorText != null -> colors.danger
        isFocused && enabled -> colors.primary
        else -> colors.border
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.Medium),
                color = if (errorText != null) colors.danger else colors.textSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.bgInput)
                .border(
                    width = if (isFocused || errorText != null) 1.5.dp else 1.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (errorText != null) colors.danger else colors.textTertiary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
            }

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MultiScanTextStyles.BodyMedium,
                        color = colors.textTertiary
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused }
                        .testTag(testTag),
                    textStyle = MultiScanTextStyles.BodyMedium.copy(
                        color = if (enabled) colors.textPrimary else colors.textSecondary
                    ),
                    singleLine = true,
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = imeAction
                    ),
                    keyboardActions = KeyboardActions(
                        onAny = { onImeAction() }
                    )
                )
            }

            IconButton(
                onClick = { visible = !visible },
                enabled = enabled,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${testTag}_visibility_toggle")
            ) {
                Icon(
                    imageVector = if (visible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                    contentDescription = if (visible) "Hide password" else "Show password",
                    tint = colors.textTertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (errorText != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = errorText,
                style = MultiScanTextStyles.Caption,
                color = colors.danger
            )
        } else if (helperText != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = helperText,
                style = MultiScanTextStyles.Caption,
                color = colors.textTertiary
            )
        }
    }
}

@Composable
fun FigmaSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    testTag: String = "search_bar",
    onFilterClick: (() -> Unit)? = null,
    readOnlyOnClick: (() -> Unit)? = null
) {
    val colors = MultiScanTheme.colors
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(shape)
            .background(colors.bgCard)
            .border(1.dp, colors.border, shape)
            .then(
                if (readOnlyOnClick != null) {
                    Modifier.clickable(onClick = readOnlyOnClick)
                } else Modifier
            )
            .padding(start = 14.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = "Search",
            tint = colors.textTertiary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MultiScanTextStyles.BodyMedium,
                    color = colors.textTertiary
                )
            }
            if (readOnlyOnClick == null) {
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(testTag),
                    textStyle = MultiScanTextStyles.BodyMedium.copy(color = colors.textPrimary),
                    singleLine = true,
                    cursorBrush = SolidColor(colors.primary)
                )
            }
        }

        if (query.isNotEmpty() && readOnlyOnClick == null) {
            IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Clear search",
                    tint = colors.textTertiary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (onFilterClick != null) {
            IconButton(
                onClick = onFilterClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${testTag}_filter_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = "Filter scans",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
