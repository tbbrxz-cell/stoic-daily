# Generates per-font widget layout variants + the WidgetFont enum.
# RemoteViews cannot change fontFamily at runtime, so each font maps to its own
# inflated layout. Every family here ships with Android, so nothing can glitch
# or go missing on a real device.
#
# Run from the StoicDaily folder:
#   powershell -ExecutionPolicy Bypass -File tools/gen_widget_layouts.ps1

$ErrorActionPreference = "Stop"

$root   = Split-Path -Parent $PSScriptRoot
$layout = Join-Path $root "app/src/main/res/layout"
$kotlin = Join-Path $root "app/src/main/java/com/stoicdaily/app/widget/WidgetFont.kt"

$families = @(
    @{ name = "Serif";          fam = "serif";                    slug = "serif";         cat = "SERIF"   },
    @{ name = "Serif Mono";     fam = "serif-monospace";          slug = "serifmono";     cat = "SERIF"   },
    @{ name = "Sans";           fam = "sans-serif";               slug = "sans";          cat = "SANS"    },
    @{ name = "Sans Light";     fam = "sans-serif-light";         slug = "sanslight";     cat = "SANS"    },
    @{ name = "Sans Thin";      fam = "sans-serif-thin";          slug = "sansthin";      cat = "SANS"    },
    @{ name = "Sans Medium";    fam = "sans-serif-medium";        slug = "sansmedium";    cat = "SANS"    },
    @{ name = "Sans Black";     fam = "sans-serif-black";         slug = "sansblack";     cat = "SANS"    },
    @{ name = "Sans Condensed"; fam = "sans-serif-condensed";     slug = "sanscond";      cat = "SANS"    },
    @{ name = "Condensed Light";fam = "sans-serif-condensed-light";slug = "sanscondlight";cat = "SANS"    },
    @{ name = "Small Caps";     fam = "sans-serif-smallcaps";     slug = "sanssmallcaps"; cat = "SANS"    },
    @{ name = "Monospace";      fam = "monospace";                slug = "mono";          cat = "MONO"    },
    @{ name = "Casual";         fam = "casual";                   slug = "casual";        cat = "DISPLAY" },
    @{ name = "Cursive";        fam = "cursive";                  slug = "cursive";       cat = "DISPLAY" }
)

$styles = @(
    @{ xml = "normal";     label = "";            style = "NORMAL"       },
    @{ xml = "bold";       label = " Bold";       style = "BOLD"         },
    @{ xml = "italic";     label = " Italic";     style = "ITALIC"       },
    @{ xml = "bolditalic"; label = " Bold Italic";style = "BOLD_ITALIC"  }
)

function New-LayoutXml([string]$font, [string]$textStyle) {
@"
<?xml version="1.0" encoding="utf-8"?>
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/widget_root"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/widget_bg_midnight"
    android:clickable="true"
    android:focusable="true">

    <ImageView
        android:id="@+id/widget_background_image"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:contentDescription="@null"
        android:importantForAccessibility="no"
        android:scaleType="centerCrop"
        android:visibility="gone" />

    <TextView
        android:id="@+id/widget_scrim"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:background="@drawable/widget_scrim"
        android:importantForAccessibility="no"
        android:visibility="gone" />

    <LinearLayout
        android:id="@+id/widget_content"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:orientation="vertical"
        android:padding="18dp">

        <LinearLayout
            android:id="@+id/widget_header"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:gravity="center_vertical"
            android:orientation="horizontal">

            <TextView
                android:id="@+id/widget_label"
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:fontFamily="sans-serif-medium"
                android:letterSpacing="0.16"
                android:maxLines="1"
                android:text="@string/app_name"
                android:textAllCaps="true"
                android:textColor="@color/gold"
                android:textSize="9sp" />

            <TextView
                android:id="@+id/widget_save"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:background="@drawable/widget_button_bg_dark"
                android:contentDescription="@string/widget_save_description"
                android:fontFamily="sans-serif"
                android:gravity="center"
                android:includeFontPadding="false"
                android:minWidth="30dp"
                android:paddingStart="8dp"
                android:paddingTop="5dp"
                android:paddingEnd="8dp"
                android:paddingBottom="4dp"
                android:text="@string/widget_save_empty"
                android:textColor="@color/gold"
                android:textSize="13sp" />

            <TextView
                android:id="@+id/widget_edit"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginStart="5dp"
                android:background="@drawable/widget_button_bg_dark"
                android:contentDescription="@string/widget_edit_description"
                android:fontFamily="sans-serif-medium"
                android:letterSpacing="0.10"
                android:paddingStart="8dp"
                android:paddingTop="5dp"
                android:paddingEnd="8dp"
                android:paddingBottom="5dp"
                android:text="@string/widget_edit"
                android:textColor="@color/gold"
                android:textSize="8sp" />

            <TextView
                android:id="@+id/widget_refresh"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginStart="5dp"
                android:background="@drawable/widget_button_bg_dark"
                android:contentDescription="@string/widget_refresh_description"
                android:fontFamily="sans-serif-medium"
                android:letterSpacing="0.10"
                android:paddingStart="8dp"
                android:paddingTop="5dp"
                android:paddingEnd="8dp"
                android:paddingBottom="5dp"
                android:text="@string/widget_refresh"
                android:textColor="@color/gold"
                android:textSize="8sp" />
        </LinearLayout>

        <TextView
            android:id="@+id/widget_mark"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="0dp"
            android:fontFamily="$font"
            android:gravity="start"
            android:includeFontPadding="false"
            android:text="@string/widget_quote_mark"
            android:textColor="@color/gold"
            android:textSize="34sp"
            android:textStyle="$textStyle" />

        <TextView
            android:id="@+id/widget_quote"
            android:layout_width="match_parent"
            android:layout_height="0dp"
            android:layout_weight="1"
            android:ellipsize="end"
            android:fontFamily="$font"
            android:gravity="center_vertical"
            android:includeFontPadding="false"
            android:lineSpacingExtra="2dp"
            android:maxLines="40"
            android:text="@string/widget_description"
            android:textColor="@color/ivory"
            android:textSize="17sp"
            android:textStyle="$textStyle" />

        <TextView
            android:id="@+id/widget_rule"
            android:layout_width="26dp"
            android:layout_height="1dp"
            android:layout_marginTop="7dp"
            android:background="#80D4AF37"
            android:importantForAccessibility="no" />

        <TextView
            android:id="@+id/widget_author"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="6dp"
            android:ellipsize="end"
            android:fontFamily="sans-serif-medium"
            android:maxLines="1"
            android:text="@string/widget_default_author"
            android:textColor="@color/gold"
            android:textSize="10sp" />

        <TextView
            android:id="@+id/widget_category"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="2dp"
            android:ellipsize="end"
            android:fontFamily="sans-serif"
            android:letterSpacing="0.11"
            android:maxLines="1"
            android:text="@string/widget_default_category"
            android:textAllCaps="true"
            android:textColor="@color/muted"
            android:textSize="8sp" />

        <TextView
            android:id="@+id/widget_hijri"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="2dp"
            android:ellipsize="end"
            android:fontFamily="sans-serif"
            android:letterSpacing="0.08"
            android:maxLines="1"
            android:text="@string/widget_default_hijri"
            android:textAllCaps="true"
            android:textColor="@color/muted"
            android:textSize="8sp" />
    </LinearLayout>
</FrameLayout>
"@
}

$entries = New-Object System.Collections.Generic.List[string]

foreach ($fam in $families) {
    foreach ($st in $styles) {
        $id = "$($fam.slug)_$($st.xml)"
        $display = "$($fam.name)$($st.label)"

        if ($fam.slug -eq "serif" -and $st.xml -eq "normal") {
            $layoutRes = "R.layout.widget_quote"
        } else {
            $file = "widget_quote_$($fam.slug)_$($st.xml).xml"
            $layoutRes = "R.layout.widget_quote_$($fam.slug)_$($st.xml)"
            $xmlText = New-LayoutXml -font $fam.fam -textStyle ($(if ($st.xml -eq "bolditalic") { "bold|italic" } else { $st.xml }))
            Set-Content -Path (Join-Path $layout $file) -Value $xmlText -Encoding UTF8
        }

        $entries.Add(@"
            WidgetFont(
                id = "$id",
                displayName = "$display",
                family = "$($fam.fam)",
                style = Typeface.$($st.style),
                layoutRes = $layoutRes,
                category = Category.$($fam.cat),
            ),
"@)
    }
}

$enumBody = $entries -join "`n"

$kotlinText = @"
package com.stoicdaily.app.widget

import android.graphics.Typeface
import androidx.annotation.LayoutRes
import com.stoicdaily.app.R

/**
 * A widget typeface. RemoteViews cannot change fontFamily at runtime, so every
 * font maps to its own pre-inflated layout. Each family ships with Android, so
 * nothing here can glitch, corrupt or go missing on a device - if a family is
 * unavailable the platform falls back to sans-serif without crashing.
 *
 * [style] is the Typeface style used both to render the layout and to measure
 * text in WidgetUpdater, so the fit calculation always matches what is drawn.
 */
data class WidgetFont(
    val id: String,
    val displayName: String,
    val family: String,
    val style: Int,
    @LayoutRes val layoutRes: Int,
    val category: Category,
) {
    enum class Category(val label: String) {
        SERIF("Serif"),
        SANS("Sans Serif"),
        MONO("Monospace"),
        DISPLAY("Display & Handwriting"),
    }

    companion object {
        val all: List<WidgetFont> = listOf(
$enumBody
        )

        val default: WidgetFont = all.first { it.id == "serif_normal" }

        fun fromId(id: String?): WidgetFont =
            all.firstOrNull { it.id == id } ?: default

        fun byCategory(category: Category): List<WidgetFont> =
            all.filter { it.category == category }

        val categories: List<Category> = Category.values().toList()
    }
}
"@

Set-Content -Path $kotlin -Value $kotlinText -Encoding UTF8

Write-Host "Generated $(($families.Count * $styles.Count)) font entries."
Write-Host "Layout files written to $layout"
Write-Host "WidgetFont enum written to $kotlin"
