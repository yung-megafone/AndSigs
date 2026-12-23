package io.github.yungmegafone.opensophia.ui.components

import androidx.compose.ui.graphics.Color
import io.github.yungmegafone.opensophia.model.Category
import io.github.yungmegafone.opensophia.ui.theme.CatAudio
import io.github.yungmegafone.opensophia.ui.theme.CatConsumer
import io.github.yungmegafone.opensophia.ui.theme.CatDrone
import io.github.yungmegafone.opensophia.ui.theme.CatFleet
import io.github.yungmegafone.opensophia.ui.theme.CatInfrastructure
import io.github.yungmegafone.opensophia.ui.theme.CatSurveillance
import io.github.yungmegafone.opensophia.ui.theme.CatUnknown
import io.github.yungmegafone.opensophia.ui.theme.CatVehicle

fun Category.color(): Color = when (this) {
    Category.INFRASTRUCTURE -> CatInfrastructure
    Category.VEHICLE -> CatVehicle
    Category.SURVEILLANCE -> CatSurveillance
    Category.DRONE -> CatDrone
    Category.FLEET -> CatFleet
    Category.AUDIO -> CatAudio
    Category.CONSUMER -> CatConsumer
    Category.UNKNOWN -> CatUnknown
}
