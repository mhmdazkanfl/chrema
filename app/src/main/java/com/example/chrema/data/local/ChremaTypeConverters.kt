package com.example.chrema.data.local

import androidx.room3.ColumnTypeConverter
import java.math.BigDecimal

class ChremaTypeConverters {
    @ColumnTypeConverter
    fun fromBigDecimal(value: BigDecimal): String = value.toPlainString()

    @ColumnTypeConverter
    fun toBigDecimal(value: String): BigDecimal = BigDecimal(value)
}
