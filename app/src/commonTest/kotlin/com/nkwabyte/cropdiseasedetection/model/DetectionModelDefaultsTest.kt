package com.nkwabyte.cropdiseasedetection.model

import com.nkwabyte.cropdiseasedetection.common.model.DetectionModelCatalog
import kotlin.test.Test
import kotlin.test.assertEquals

/** Per-model detection thresholds follow the held-out operating points: RT-DETR-L's
 *  precision at 0.10 is 0.089, so it defaults to 0.50; YOLO26n keeps 0.10. */
class DetectionModelDefaultsTest {

    @Test
    fun rtDetrDefaultsToHalf() {
        assertEquals(0.50f, DetectionModelCatalog.RtDetr.defaultDetectionThreshold)
    }

    @Test
    fun yoloKeepsTheShippedDefault() {
        assertEquals(0.10f, DetectionModelCatalog.Yolo26.defaultDetectionThreshold)
        assertEquals(0.10f, DetectionModelCatalog.default.defaultDetectionThreshold)
    }

    @Test
    fun unknownIdFallsBackToTheDefaultModelThreshold() {
        assertEquals(0.10f, DetectionModelCatalog.byId("does-not-exist").defaultDetectionThreshold)
    }
}
