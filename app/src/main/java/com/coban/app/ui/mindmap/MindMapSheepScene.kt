package com.coban.app.ui.mindmap

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import com.coban.app.domain.model.MindMapRegion
import com.coban.app.domain.model.ThoughtCategory
import io.github.sceneview.Scene
import io.github.sceneview.math.Position
import io.github.sceneview.node.ModelNode
import io.github.sceneview.rememberCameraNode
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.rememberNode
import kotlin.math.sqrt

private const val PLANE_HALF_WIDTH = 1.6f
private const val PLANE_HALF_HEIGHT = 1.6f
private const val MIN_SHEEP_SCALE = 0.15f
private const val MAX_SHEEP_SCALE = 0.27f
private const val SELECTED_SCALE_BOOST = 1.3f

/**
 * Zihin Haritası'ndaki her kategoriyi, düz emoji yerine gerçek, bağımsız bir 3D koyun modeli
 * (app/src/main/assets/models/sheep.glb) olarak gösterir. Her koyun paylaşılan tek bir Filament
 * sahnesinde kendi [ModelNode]'u — yani birbirinden tamamen ayrı, bağımsız hareket edebilen bir
 * nesne. Konumlandırma/boyutlandırma [MindMapScreen]'deki görünmez dokunma kutularıyla (aynı
 * positionX/Y fraksiyonu + effectiveShare) birebir aynı mantığı kullanır; burada sadece normalize
 * (0f-1f) ekran fraksiyonu sabit bir 3D düzlem üzerindeki dünya koordinatına çevriliyor. Sürükleme
 * sırasındaki anlık konum [liveFractions] üzerinden akar, böylece koyun parmağı gecikmeden takip
 * eder; bırakıldığında kalıcı konum region.positionX/Y'ye yazılınca oradan devam eder.
 */
@Composable
fun MindMapSheepScene(
    regions: List<MindMapRegion>,
    liveFractions: Map<ThoughtCategory, Pair<Float, Float>>,
    selectedCategory: ThoughtCategory?,
    modifier: Modifier = Modifier
) {
    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    val cameraNode = rememberCameraNode(engine) {
        position = Position(z = 6f)
        // Varsayılan yön ışığı 100.000 lux; Brain3DBackdrop'taki kalibrasyonun aynısı,
        // aksi halde koyunlar simsiyah render edilir.
        setExposure(16.0f, 1.0f / 125.0f, 100.0f)
    }

    val sheepNodes = regions.map { region ->
        key(region.category) {
            val node = rememberNode {
                ModelNode(
                    modelInstance = modelLoader.createModelInstance(assetFileLocation = "models/sheep.glb"),
                    scaleToUnits = 1f
                )
            }

            val (defaultX, defaultY) = defaultPositionFraction(region.category)
            val (fracX, fracY) = liveFractions[region.category]
                ?: (region.positionX ?: defaultX) to (region.positionY ?: defaultY)

            val shareFraction = (region.effectiveShare / MindMapRegion.MAX_SHARE).coerceIn(0f, 1f)
            val baseScale = MIN_SHEEP_SCALE + (MAX_SHEEP_SCALE - MIN_SHEEP_SCALE) * sqrt(shareFraction)
            val scale = if (selectedCategory == region.category) baseScale * SELECTED_SCALE_BOOST else baseScale

            LaunchedEffect(fracX, fracY, scale) {
                node.position = Position(
                    x = (fracX - 0.5f) * 2f * PLANE_HALF_WIDTH,
                    y = (0.5f - fracY) * 2f * PLANE_HALF_HEIGHT,
                    z = 0f
                )
                node.scale = Position(scale, scale, scale)
            }
            node
        }
    }

    Scene(
        modifier = modifier,
        engine = engine,
        modelLoader = modelLoader,
        cameraNode = cameraNode,
        childNodes = listOf(cameraNode) + sheepNodes
    )
}
