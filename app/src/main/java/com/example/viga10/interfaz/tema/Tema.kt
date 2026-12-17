package com.example.viga10.interfaz.tema

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun TemaVigia(oscuro: Boolean, contenido: @Composable () -> Unit) {
    val tinta = Color(0xff102639)
    val verde = Color(0xff006951)
    val mar = Color(0xff77edd0)
    val paleta = if (oscuro) darkColorScheme(
        primary=mar, onPrimary=tinta, secondaryContainer=Color(0xff21534f),
        onSecondaryContainer=mar, surface=Color(0xff091722), onSurface=Color(0xfff1f7fb),
        surfaceContainer=Color(0xff142938), onSurfaceVariant=Color(0xffaec4d1),
        outlineVariant=Color(0xff334957), outline=Color(0xff91abba)
    ) else lightColorScheme(
        primary=verde, onPrimary=Color.White, secondaryContainer=Color(0xffd0f6e9),
        onSecondaryContainer=verde, surface=Color(0xfff1f5f7), onSurface=tinta,
        surfaceContainer=Color.White, onSurfaceVariant=Color(0xff4b6170),
        outlineVariant=Color(0xffd8e2e7), outline=Color(0xff697f8a)
    )
    MaterialTheme(colorScheme=paleta, shapes=Shapes(small=RoundedCornerShape(12.dp),
        medium=RoundedCornerShape(18.dp),large=RoundedCornerShape(24.dp)),typography=Tipografia,content=contenido)
}
