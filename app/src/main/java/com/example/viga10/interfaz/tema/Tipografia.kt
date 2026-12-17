package com.example.viga10.interfaz.tema

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight.Companion.Bold
import androidx.compose.ui.text.font.FontWeight.Companion.SemiBold
import androidx.compose.ui.unit.sp

val Tipografia = Typography(
    headlineMedium=TextStyle(fontSize=30.sp,lineHeight=36.sp,letterSpacing=(-1).sp,fontWeight=Bold),
    titleLarge=TextStyle(fontSize=22.sp,lineHeight=28.sp,letterSpacing=(-.5).sp,fontWeight=Bold),
    titleMedium=TextStyle(fontSize=17.sp,lineHeight=23.sp,fontWeight=SemiBold),
    bodyLarge=TextStyle(fontSize=16.sp,lineHeight=23.sp),
    labelLarge=TextStyle(fontSize=15.sp,lineHeight=20.sp,fontWeight=SemiBold)
)
