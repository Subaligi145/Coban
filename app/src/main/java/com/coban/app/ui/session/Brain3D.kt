package com.coban.app.ui.session

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import io.github.sceneview.Scene
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.node.ModelNode
import io.github.sceneview.rememberCameraNode
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.rememberNode
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit.MILLISECONDS

/**
 * Prosedürel olarak (Blender + reaction-diffusion kıvrım deseni ile) üretilmiş gerçek bir 3D
 * beyin modelini (app/src/main/assets/models/brain.glb) yavaşça döndürerek gösterir.
 */
@Composable
fun Brain3DBackdrop(modifier: Modifier = Modifier) {
    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)

    val centerNode = rememberNode(engine)
    val cameraNode = rememberCameraNode(engine) {
        position = Position(y = 0.1f, z = 3.4f)
        lookAt(centerNode)
        centerNode.addChildNode(this)
        // Varsayılan yön ışığı 100.000 lux (güneşli gün) yoğunluğunda; kamerayı buna göre
        // kalibre etmezsek görüntü tamamen karanlık çıkar (bkz. SceneView.DefaultCameraNode).
        setExposure(16.0f, 1.0f / 125.0f, 100.0f)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "BrainRotation")
    val rotationY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24.seconds.toInt(MILLISECONDS), easing = LinearEasing)
        ),
        label = "brainRotationY"
    )

    Scene(
        modifier = modifier,
        engine = engine,
        modelLoader = modelLoader,
        cameraNode = cameraNode,
        isOpaque = false,
        childNodes = listOf(
            centerNode,
            rememberNode {
                ModelNode(
                    modelInstance = modelLoader.createModelInstance(assetFileLocation = "models/brain.glb"),
                    scaleToUnits = 1.3f
                )
            }
        ),
        onFrame = {
            centerNode.rotation = Rotation(y = rotationY)
        }
    )
}
