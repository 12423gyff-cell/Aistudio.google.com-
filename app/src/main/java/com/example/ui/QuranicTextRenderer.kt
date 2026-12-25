package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.QuranFontFamily

/**
 * Converts Western digits in a string to Arabic-Indic digits (٠, ١, ٢, ...).
 */
fun convertToArabicNumerals(text: String): String {
    val arabicNumerals = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    val builder = StringBuilder()
    for (char in text) {
        if (char in '0'..'9') {
            builder.append(arabicNumerals[char - '0'])
        } else {
            builder.append(char)
        }
    }
    return builder.toString()
}

/**
 * Renders Quranic verses with authentic Madinah Mushaf typography,
 * placing the v2 ornate gold medallion (ic_ayah_frame.png) around every ayah number.
 */
@Composable
fun QuranicTextRenderer(
    text: String,
    modifier: Modifier = Modifier,
    baseColor: Color = MaterialTheme.colorScheme.onSurface,
    fontSize: Float = 27f,
    lineHeightScale: Float = 1.85f,
    fontFamily: FontFamily = com.example.ui.theme.LocalAppFontFamily.current,
    fontWeight: FontWeight = FontWeight.Normal,
    maxLines: Int = Int.MAX_VALUE,
    overflow: androidx.compose.ui.text.style.TextOverflow = androidx.compose.ui.text.style.TextOverflow.Clip
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val numberColor = if (isDark) Color(0xFFD6BA7B) else Color(0xFF7A5C2E)

    // Matches ﴿number﴾, [number], or (number) inside Quranic texts supporting both Western and Arabic-Indic digits
    val regex = Regex("[﴿\\(\\[]\\s*([0-9٠-٩]+)\\s*[﴾\\)\\]]")
    val matches = remember(text) { regex.findAll(text).toList() }

    if (matches.isEmpty()) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = fontSize.sp,
                lineHeight = (fontSize * lineHeightScale).sp,
                textAlign = TextAlign.Center,
                fontFamily = fontFamily,
                fontWeight = fontWeight
            ),
            color = baseColor,
            maxLines = maxLines,
            overflow = overflow,
            modifier = modifier
        )
        return
    }

    val numericFont = com.example.ui.theme.LocalNumericFontFamily.current
    val inlineContent = remember(text, fontSize, isDark, numericFont) { mutableMapOf<String, InlineTextContent>() }
    val annotatedString = remember(text, fontSize, isDark, numericFont) {
        buildAnnotatedString {
            var lastIndex = 0
            matches.forEachIndexed { index, match ->
                val start = match.range.first
                val end = match.range.last + 1

                if (start > lastIndex) {
                    append(text.substring(lastIndex, start))
                }

                val rawNumber = match.groupValues[1].trim()
                val arabicNumber = convertToArabicNumerals(rawNumber)
                val inlineKey = "ayah_${index}_${rawNumber}"

                append(" ")
                appendInlineContent(inlineKey, arabicNumber)
                append(" ")

                inlineContent[inlineKey] = InlineTextContent(
                    Placeholder(
                        width = (fontSize * 1.24f).sp,
                        height = (fontSize * 1.24f).sp,
                        placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
                    )
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_ayah_frame),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize()
                        )
                        Text(
                            text = arabicNumber,
                            fontSize = (fontSize * 0.40f).sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = numberColor,
                            textAlign = TextAlign.Center,
                            fontFamily = numericFont
                        )
                    }
                }

                lastIndex = end
            }

            if (lastIndex < text.length) {
                append(text.substring(lastIndex))
            }
        }
    }

    Text(
        text = annotatedString,
        inlineContent = inlineContent,
        style = MaterialTheme.typography.bodyLarge.copy(
            fontSize = fontSize.sp,
            lineHeight = (fontSize * lineHeightScale).sp,
            textAlign = TextAlign.Center,
            fontFamily = fontFamily,
            fontWeight = fontWeight
        ),
        color = baseColor,
        maxLines = maxLines,
        overflow = overflow,
        modifier = modifier
    )
}
