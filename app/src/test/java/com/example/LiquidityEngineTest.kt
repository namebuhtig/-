package com.example

import com.example.data.local.SyncStatusEntity
import com.example.data.local.TimeSeriesPointEntity
import com.example.domain.DateUtils
import com.example.domain.LiquidityEngine
import com.example.domain.LiquidityRegime
import com.example.domain.SeriesId
import com.example.domain.Timeframe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LiquidityEngineTest {

    @Test
    fun buildsNetLiquidityAndCompositeScoreCorrectly() {
        val d1 = DateUtils.daysAgoIso(20)
        val d2 = DateUtils.daysAgoIso(1)

        val points = listOf(
            TimeSeriesPointEntity(SeriesId.FED_ASSETS.key, d1, 6900.0, "FRED (WALCL)"),
            TimeSeriesPointEntity(SeriesId.FED_ASSETS.key, d2, 6880.0, "FRED (WALCL)"),
            TimeSeriesPointEntity(SeriesId.TGA.key, d1, 800.0, "US Treasury DTS"),
            TimeSeriesPointEntity(SeriesId.TGA.key, d2, 650.0, "US Treasury DTS"),
            TimeSeriesPointEntity(SeriesId.ON_RRP.key, d1, 300.0, "NY Fed RRP"),
            TimeSeriesPointEntity(SeriesId.ON_RRP.key, d2, 180.0, "NY Fed RRP"),
            TimeSeriesPointEntity(SeriesId.RESERVES.key, d2, 3300.0, "FRED (WRESBAL)"),
            TimeSeriesPointEntity(SeriesId.SOFR.key, d2, 4.32, "NY Fed"),
            TimeSeriesPointEntity(SeriesId.EFFR.key, d2, 4.33, "NY Fed"),
            TimeSeriesPointEntity(SeriesId.T10Y2Y.key, d2, 0.25, "FRED (T10Y2Y)"),
            TimeSeriesPointEntity(SeriesId.MOVE.key, d2, 92.0, "ICE/Market ^MOVE"),
            TimeSeriesPointEntity(SeriesId.HY_OAS.key, d2, 295.0, "FRED (BAMLH0A0HYM2)"),
            TimeSeriesPointEntity(SeriesId.NFCI.key, d2, -0.45, "FRED (NFCI)")
        )

        val statuses = listOf(
            SyncStatusEntity("nyfed_rates", "NY Fed", 1000L, d2, true, "OK")
        )

        val snapshot = LiquidityEngine().buildDashboardSnapshot(points, statuses, Timeframe.M1)
        assertNotNull(snapshot)
        snapshot!!

        // Day 1: 6900 - 800 - 300 = 5800; Day 2: 6880 - 650 - 180 = 6050 (+250B)
        assertEquals(6050.0, snapshot.netLiquidityBillions, 0.01)
        assertEquals(250.0, snapshot.netLiquidityDeltaBillions, 0.01)
        assertTrue(snapshot.tgaValve.isInjectingToMarket)
        assertTrue(snapshot.rrpValve.isInjectingToMarket)
        assertEquals(4, snapshot.dimensions.size)
        assertTrue(snapshot.compositeScore in 70..100)
        assertEquals(LiquidityRegime.ABUNDANT, snapshot.regime)
        assertEquals(-1.0, snapshot.metrics[SeriesId.SOFR_EFFR_SPREAD]?.latestValue ?: 0.0, 0.1)
    }
}
