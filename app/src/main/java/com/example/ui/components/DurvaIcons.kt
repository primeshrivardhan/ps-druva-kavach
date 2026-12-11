package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight bundled Material vector icons used by PS Durva Kavach.
 * Replaces the ~20 MB material-icons-extended library so the APK installs fast
 * and occupies minimal device storage.
 */
object DurvaIcons {

    private fun icon(name: String, autoMirror: Boolean = false, block: androidx.compose.ui.graphics.vector.ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = autoMirror
        ).apply(block).build()
    }

    val Dashboard: ImageVector by lazy {
        icon("Dashboard") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 13f); horizontalLineToRelative(8f); verticalLineTo(3f); horizontalLineTo(3f); verticalLineToRelative(10f); close()
                moveTo(3f, 21f); horizontalLineToRelative(8f); verticalLineToRelative(-6f); horizontalLineTo(3f); verticalLineToRelative(6f); close()
                moveTo(13f, 21f); horizontalLineToRelative(8f); verticalLineTo(11f); horizontalLineToRelative(-8f); verticalLineToRelative(10f); close()
                moveTo(13f, 3f); verticalLineToRelative(6f); horizontalLineToRelative(8f); verticalLineTo(3f); horizontalLineToRelative(-8f); close()
            }
        }
    }

    val Business: ImageVector by lazy {
        icon("Business") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 7f); verticalLineTo(3f); horizontalLineTo(2f); verticalLineToRelative(18f); horizontalLineToRelative(20f); verticalLineTo(7f); horizontalLineTo(12f); close()
                moveTo(6f, 19f); horizontalLineTo(4f); verticalLineToRelative(-2f); horizontalLineToRelative(2f); verticalLineToRelative(2f); close()
                moveTo(6f, 15f); horizontalLineTo(4f); verticalLineToRelative(-2f); horizontalLineToRelative(2f); verticalLineToRelative(2f); close()
                moveTo(6f, 11f); horizontalLineTo(4f); verticalLineTo(9f); horizontalLineToRelative(2f); verticalLineToRelative(2f); close()
                moveTo(6f, 7f); horizontalLineTo(4f); verticalLineTo(5f); horizontalLineToRelative(2f); verticalLineToRelative(2f); close()
                moveTo(10f, 19f); horizontalLineTo(8f); verticalLineToRelative(-2f); horizontalLineToRelative(2f); verticalLineToRelative(2f); close()
                moveTo(10f, 15f); horizontalLineTo(8f); verticalLineToRelative(-2f); horizontalLineToRelative(2f); verticalLineToRelative(2f); close()
                moveTo(10f, 11f); horizontalLineTo(8f); verticalLineTo(9f); horizontalLineToRelative(2f); verticalLineToRelative(2f); close()
                moveTo(10f, 7f); horizontalLineTo(8f); verticalLineTo(5f); horizontalLineToRelative(2f); verticalLineToRelative(2f); close()
                moveTo(20f, 19f); horizontalLineToRelative(-8f); verticalLineToRelative(-2f); horizontalLineToRelative(2f); verticalLineToRelative(-2f); horizontalLineToRelative(-2f); verticalLineToRelative(-2f); horizontalLineToRelative(2f); verticalLineToRelative(-2f); horizontalLineToRelative(-2f); verticalLineTo(9f); horizontalLineToRelative(8f); verticalLineToRelative(10f); close()
                moveTo(18f, 11f); horizontalLineToRelative(-2f); verticalLineToRelative(2f); horizontalLineToRelative(2f); verticalLineToRelative(-2f); close()
                moveTo(18f, 15f); horizontalLineToRelative(-2f); verticalLineToRelative(2f); horizontalLineToRelative(2f); verticalLineToRelative(-2f); close()
            }
        }
    }

    val AddBusiness: ImageVector by lazy {
        icon("AddBusiness") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(15f, 17f); horizontalLineToRelative(2f); verticalLineToRelative(-3f); horizontalLineToRelative(1f); verticalLineToRelative(-2f); lineToRelative(-1f, -5f); horizontalLineTo(2f); lineToRelative(-1f, 5f); verticalLineToRelative(2f); horizontalLineToRelative(1f); verticalLineToRelative(6f); horizontalLineToRelative(9f); verticalLineToRelative(-6f); horizontalLineToRelative(4f); verticalLineToRelative(3f); close()
                moveTo(9f, 18f); horizontalLineTo(4f); verticalLineToRelative(-4f); horizontalLineToRelative(5f); verticalLineToRelative(4f); close()
                moveTo(2f, 4f); horizontalLineToRelative(15f); verticalLineToRelative(2f); horizontalLineTo(2f); verticalLineTo(4f); close()
                moveTo(20f, 18f); verticalLineToRelative(-3f); horizontalLineToRelative(-2f); verticalLineToRelative(3f); horizontalLineToRelative(-3f); verticalLineToRelative(2f); horizontalLineToRelative(3f); verticalLineToRelative(3f); horizontalLineToRelative(2f); verticalLineToRelative(-3f); horizontalLineToRelative(3f); verticalLineToRelative(-2f); horizontalLineToRelative(-3f); close()
            }
        }
    }

    val Forum: ImageVector by lazy {
        icon("Forum") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(21f, 6f); horizontalLineToRelative(-2f); verticalLineToRelative(9f); horizontalLineTo(6f); verticalLineToRelative(2f); curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f); horizontalLineToRelative(11f); lineToRelative(4f, 4f); verticalLineTo(7f); curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f); close()
                moveTo(17f, 12f); verticalLineTo(3f); curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f); horizontalLineTo(3f); curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f); verticalLineToRelative(14f); lineToRelative(4f, -4f); horizontalLineToRelative(10f); curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f); close()
            }
        }
    }

    val AdminPanelSettings: ImageVector by lazy {
        icon("AdminPanelSettings") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(17f, 11f); curveToRelative(0.34f, 0f, 0.67f, 0.04f, 1f, 0.09f); verticalLineTo(6.27f); lineTo(10.5f, 3f); lineTo(3f, 6.27f); verticalLineToRelative(4.91f); curveToRelative(0f, 4.54f, 3.2f, 8.79f, 7.5f, 9.82f); curveToRelative(0.55f, -0.13f, 1.08f, -0.32f, 1.6f, -0.55f); curveToRelative(-0.69f, -0.98f, -1.1f, -2.17f, -1.1f, -3.45f); curveToRelative(0f, -3.31f, 2.69f, -6f, 6f, -6f); close()
                moveTo(17f, 13f); curveToRelative(-2.21f, 0f, -4f, 1.79f, -4f, 4f); curveToRelative(0f, 2.21f, 1.79f, 4f, 4f, 4f); curveToRelative(2.21f, 0f, 4f, -1.79f, 4f, -4f); curveToRelative(0f, -2.21f, -1.79f, -4f, -4f, -4f); close()
                moveTo(17f, 19.38f); curveToRelative(-1.31f, 0f, -2.38f, -1.07f, -2.38f, -2.38f); curveToRelative(0f, -1.31f, 1.07f, -2.38f, 2.38f, -2.38f); curveToRelative(1.31f, 0f, 2.38f, 1.07f, 2.38f, 2.38f); curveToRelative(0f, 1.31f, -1.07f, 2.38f, -2.38f, 2.38f); close()
            }
        }
    }

    val BusinessCenter: ImageVector by lazy {
        icon("BusinessCenter") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(10f, 16f); verticalLineToRelative(-1f); horizontalLineTo(3.01f); lineTo(3f, 19f); curveToRelative(0f, 1.11f, 0.89f, 2f, 2f, 2f); horizontalLineToRelative(14f); curveToRelative(1.11f, 0f, 2f, -0.89f, 2f, -2f); verticalLineToRelative(-4f); horizontalLineToRelative(-7f); verticalLineToRelative(1f); horizontalLineToRelative(-4f); close()
                moveTo(20f, 7f); horizontalLineToRelative(-4f); verticalLineTo(5f); lineToRelative(-2f, -2f); horizontalLineToRelative(-4f); lineTo(8f, 5f); verticalLineToRelative(2f); horizontalLineTo(4f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(3f); curveToRelative(0f, 1.11f, 0.89f, 2f, 2f, 2f); horizontalLineToRelative(6f); verticalLineToRelative(-2f); horizontalLineToRelative(4f); verticalLineToRelative(2f); horizontalLineToRelative(6f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineTo(9f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
                moveTo(14f, 7f); horizontalLineToRelative(-4f); verticalLineTo(5f); horizontalLineToRelative(4f); verticalLineToRelative(2f); close()
            }
        }
    }

    val Agriculture: ImageVector by lazy {
        icon("Agriculture") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(4f, 9f); horizontalLineToRelative(5f); verticalLineToRelative(2f); horizontalLineTo(4f); verticalLineTo(9f); close()
                moveTo(19f, 13f); curveToRelative(-0.85f, 0f, -1.64f, 0.25f, -2.31f, 0.68f); lineTo(15.42f, 9f); horizontalLineTo(17f); verticalLineTo(7f); horizontalLineToRelative(-3.46f); lineToRelative(-1.31f, -3f); horizontalLineTo(5f); verticalLineToRelative(2f); horizontalLineToRelative(5.91f); lineToRelative(0.87f, 2f); horizontalLineTo(9f); verticalLineToRelative(2f); horizontalLineToRelative(4.65f); lineToRelative(1.31f, 3.04f); curveToRelative(-1.53f, -1.24f, -3.54f, -1.87f, -5.68f, -1.52f); curveToRelative(-2.46f, 0.4f, -4.38f, 2.4f, -4.71f, 4.88f); curveToRelative(-0.46f, 3.43f, 2.2f, 6.6f, 5.56f, 6.6f); curveToRelative(2.86f, 0f, 5.21f, -2.14f, 5.57f, -4.9f); curveToRelative(0.82f, 1.15f, 2.15f, 1.9f, 3.66f, 1.9f); curveToRelative(2.49f, 0f, 4.5f, -2.01f, 4.5f, -4.5f); curveTo(23.5f, 15.01f, 21.49f, 13f, 19f, 13f); close()
                moveTo(10f, 20f); curveToRelative(-1.93f, 0f, -3.5f, -1.57f, -3.5f, -3.5f); curveTo(6.5f, 14.57f, 8.07f, 13f, 10f, 13f); curveToRelative(1.93f, 0f, 3.5f, 1.57f, 3.5f, 3.5f); curveTo(13.5f, 18.43f, 11.93f, 20f, 10f, 20f); close()
                moveTo(19f, 19.5f); curveToRelative(-1.1f, 0f, -2f, -0.9f, -2f, -2f); curveToRelative(0f, -1.1f, 0.9f, -2f, 2f, -2f); curveToRelative(1.1f, 0f, 2f, 0.9f, 2f, 2f); curveTo(21f, 18.6f, 20.1f, 19.5f, 19f, 19.5f); close()
            }
        }
    }

    val LocalShipping: ImageVector by lazy {
        icon("LocalShipping") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(20f, 8f); horizontalLineToRelative(-3f); verticalLineTo(4f); horizontalLineTo(3f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(11f); horizontalLineToRelative(2f); curveToRelative(0f, 1.66f, 1.34f, 3f, 3f, 3f); curveToRelative(1.66f, 0f, 3f, -1.34f, 3f, -3f); horizontalLineToRelative(6f); curveToRelative(0f, 1.66f, 1.34f, 3f, 3f, 3f); curveToRelative(1.66f, 0f, 3f, -1.34f, 3f, -3f); horizontalLineToRelative(2f); verticalLineToRelative(-5f); lineToRelative(-3f, -4f); close()
                moveTo(6f, 18.5f); curveToRelative(-0.83f, 0f, -1.5f, -0.67f, -1.5f, -1.5f); curveToRelative(0f, -0.83f, 0.67f, -1.5f, 1.5f, -1.5f); curveToRelative(0.83f, 0f, 1.5f, 0.67f, 1.5f, 1.5f); curveToRelative(0f, 0.83f, -0.67f, 1.5f, -1.5f, 1.5f); close()
                moveTo(19.5f, 9.5f); lineToRelative(1.96f, 2.5f); horizontalLineTo(17f); verticalLineTo(9.5f); horizontalLineToRelative(2.5f); close()
                moveTo(18f, 18.5f); curveToRelative(-0.83f, 0f, -1.5f, -0.67f, -1.5f, -1.5f); curveToRelative(0f, -0.83f, 0.67f, -1.5f, 1.5f, -1.5f); curveToRelative(0.83f, 0f, 1.5f, 0.67f, 1.5f, 1.5f); curveToRelative(0f, 0.83f, -0.67f, 1.5f, -1.5f, 1.5f); close()
            }
        }
    }

    val Sync: ImageVector by lazy {
        icon("Sync") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 4f); verticalLineTo(1f); lineTo(8f, 5f); lineToRelative(4f, 4f); verticalLineTo(6f); curveToRelative(3.31f, 0f, 6f, 2.69f, 6f, 6f); curveToRelative(0f, 1.01f, -0.25f, 1.97f, -0.7f, 2.8f); lineToRelative(1.46f, 1.46f); curveTo(19.54f, 15.03f, 20f, 13.57f, 20f, 12f); curveToRelative(0f, -4.42f, -3.58f, -8f, -8f, -8f); close()
                moveTo(12f, 18f); curveToRelative(-3.31f, 0f, -6f, -2.69f, -6f, -6f); curveToRelative(0f, -1.01f, 0.25f, -1.97f, 0.7f, -2.8f); lineTo(5.24f, 7.74f); curveTo(4.46f, 8.97f, 4f, 10.43f, 4f, 12f); curveToRelative(0f, 4.42f, 3.58f, 8f, 8f, 8f); verticalLineToRelative(3f); lineToRelative(4f, -4f); lineToRelative(-4f, -4f); verticalLineToRelative(3f); close()
            }
        }
    }

    val CloudDone: ImageVector by lazy {
        icon("CloudDone") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19.35f, 10.04f); curveTo(18.67f, 6.59f, 15.64f, 4f, 12f, 4f); curveTo(9.11f, 4f, 6.6f, 5.64f, 5.35f, 8.04f); curveTo(2.34f, 8.36f, 0f, 10.91f, 0f, 14f); curveToRelative(0f, 3.31f, 2.69f, 6f, 6f, 6f); horizontalLineToRelative(13f); curveToRelative(2.76f, 0f, 5f, -2.24f, 5f, -5f); curveToRelative(0f, -2.64f, -2.05f, -4.78f, -4.65f, -4.96f); close()
                moveTo(10f, 17f); lineToRelative(-3.5f, -3.5f); lineToRelative(1.41f, -1.41f); lineTo(10f, 14.17f); lineTo(15.18f, 9f); lineToRelative(1.41f, 1.41f); lineTo(10f, 17f); close()
            }
        }
    }

    val CloudOff: ImageVector by lazy {
        icon("CloudOff") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19.35f, 10.04f); curveTo(18.67f, 6.59f, 15.64f, 4f, 12f, 4f); curveToRelative(-1.48f, 0f, -2.85f, 0.43f, -4.01f, 1.17f); lineToRelative(1.46f, 1.46f); curveTo(10.21f, 6.23f, 11.08f, 6f, 12f, 6f); curveToRelative(3.04f, 0f, 5.5f, 2.46f, 5.5f, 5.5f); verticalLineToRelative(0.5f); horizontalLineTo(19f); curveToRelative(1.66f, 0f, 3f, 1.34f, 3f, 3f); curveToRelative(0f, 1.13f, -0.64f, 2.11f, -1.56f, 2.62f); lineToRelative(1.45f, 1.45f); curveTo(23.16f, 18.16f, 24f, 16.68f, 24f, 15f); curveToRelative(0f, -2.64f, -2.05f, -4.78f, -4.65f, -4.96f); close()
                moveTo(3f, 5.27f); lineToRelative(2.75f, 2.74f); curveTo(2.56f, 8.15f, 0f, 10.77f, 0f, 14f); curveToRelative(0f, 3.31f, 2.69f, 6f, 6f, 6f); horizontalLineToRelative(11.73f); lineToRelative(2f, 2f); lineTo(21f, 20.73f); lineTo(4.27f, 4f); lineTo(3f, 5.27f); close()
            }
        }
    }

    val Backup: ImageVector by lazy {
        icon("Backup") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19.35f, 10.04f); curveTo(18.67f, 6.59f, 15.64f, 4f, 12f, 4f); curveTo(9.11f, 4f, 6.6f, 5.64f, 5.35f, 8.04f); curveTo(2.34f, 8.36f, 0f, 10.91f, 0f, 14f); curveToRelative(0f, 3.31f, 2.69f, 6f, 6f, 6f); horizontalLineToRelative(13f); curveToRelative(2.76f, 0f, 5f, -2.24f, 5f, -5f); curveToRelative(0f, -2.64f, -2.05f, -4.78f, -4.65f, -4.96f); close()
                moveTo(14f, 13f); verticalLineToRelative(4f); horizontalLineToRelative(-4f); verticalLineToRelative(-4f); horizontalLineTo(7f); lineToRelative(5f, -5f); lineToRelative(5f, 5f); horizontalLineToRelative(-3f); close()
            }
        }
    }

    val HealthAndSafety: ImageVector by lazy {
        icon("HealthAndSafety") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(10.5f, 13f); horizontalLineTo(8f); verticalLineToRelative(-3f); horizontalLineToRelative(2.5f); verticalLineTo(7.5f); horizontalLineToRelative(3f); verticalLineTo(10f); horizontalLineTo(16f); verticalLineToRelative(3f); horizontalLineToRelative(-2.5f); verticalLineToRelative(2.5f); horizontalLineToRelative(-3f); verticalLineTo(13f); close()
                moveTo(12f, 2f); lineTo(4f, 5f); verticalLineToRelative(6.09f); curveToRelative(0f, 5.05f, 3.41f, 9.76f, 8f, 10.91f); curveToRelative(4.59f, -1.15f, 8f, -5.86f, 8f, -10.91f); verticalLineTo(5f); lineToRelative(-8f, -3f); close()
            }
        }
    }

    val RestoreFromTrash: ImageVector by lazy {
        icon("RestoreFromTrash") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19f, 4f); horizontalLineToRelative(-3.5f); lineToRelative(-1f, -1f); horizontalLineToRelative(-5f); lineToRelative(-1f, 1f); horizontalLineTo(5f); verticalLineToRelative(2f); horizontalLineToRelative(14f); verticalLineTo(4f); close()
                moveTo(6f, 7f); verticalLineToRelative(12f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(8f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineTo(7f); horizontalLineTo(6f); close()
                moveTo(14f, 14f); verticalLineToRelative(4f); horizontalLineToRelative(-4f); verticalLineToRelative(-4f); horizontalLineTo(8f); lineToRelative(4f, -4f); lineToRelative(4f, 4f); horizontalLineToRelative(-2f); close()
            }
        }
    }

    val Logout: ImageVector by lazy {
        icon("Logout", autoMirror = true) {
            path(fill = SolidColor(Color.Black)) {
                moveTo(17f, 7f); lineToRelative(-1.41f, 1.41f); lineTo(18.17f, 11f); horizontalLineTo(8f); verticalLineToRelative(2f); horizontalLineToRelative(10.17f); lineToRelative(-2.58f, 2.58f); lineTo(17f, 17f); lineToRelative(5f, -5f); close()
                moveTo(4f, 5f); horizontalLineToRelative(8f); verticalLineTo(3f); horizontalLineTo(4f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(14f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(8f); verticalLineToRelative(-2f); horizontalLineTo(4f); verticalLineTo(5f); close()
            }
        }
    }

    val DeleteOutline: ImageVector by lazy {
        icon("DeleteOutline") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 19f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(8f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineTo(7f); horizontalLineTo(6f); verticalLineToRelative(12f); close()
                moveTo(8f, 9f); horizontalLineToRelative(8f); verticalLineToRelative(10f); horizontalLineTo(8f); verticalLineTo(9f); close()
                moveTo(15.5f, 4f); lineToRelative(-1f, -1f); horizontalLineToRelative(-5f); lineToRelative(-1f, 1f); horizontalLineTo(5f); verticalLineToRelative(2f); horizontalLineToRelative(14f); verticalLineTo(4f); close()
            }
        }
    }

    val Description: ImageVector by lazy {
        icon("Description") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(14f, 2f); horizontalLineTo(6f); curveToRelative(-1.1f, 0f, -1.99f, 0.9f, -1.99f, 2f); lineTo(4f, 20f); curveToRelative(0f, 1.1f, 0.89f, 2f, 1.99f, 2f); horizontalLineTo(18f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineTo(8f); lineToRelative(-6f, -6f); close()
                moveTo(16f, 18f); horizontalLineTo(8f); verticalLineToRelative(-2f); horizontalLineToRelative(8f); verticalLineToRelative(2f); close()
                moveTo(16f, 14f); horizontalLineTo(8f); verticalLineToRelative(-2f); horizontalLineToRelative(8f); verticalLineToRelative(2f); close()
                moveTo(13f, 9f); verticalLineTo(3.5f); lineTo(18.5f, 9f); horizontalLineTo(13f); close()
            }
        }
    }

    val PictureAsPdf: ImageVector by lazy {
        icon("PictureAsPdf") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(20f, 2f); horizontalLineTo(8f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(12f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(12f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineTo(4f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
                moveTo(11.5f, 9.5f); curveToRelative(0f, 0.83f, -0.67f, 1.5f, -1.5f, 1.5f); horizontalLineTo(9f); verticalLineToRelative(2f); horizontalLineTo(7.5f); verticalLineTo(7f); horizontalLineTo(10f); curveToRelative(0.83f, 0f, 1.5f, 0.67f, 1.5f, 1.5f); verticalLineToRelative(1f); close()
                moveTo(16.5f, 11.5f); curveToRelative(0f, 0.83f, -0.67f, 1.5f, -1.5f, 1.5f); horizontalLineToRelative(-2.5f); verticalLineTo(7f); horizontalLineTo(15f); curveToRelative(0.83f, 0f, 1.5f, 0.67f, 1.5f, 1.5f); verticalLineToRelative(3f); close()
                moveTo(20.5f, 8.5f); horizontalLineTo(19f); verticalLineToRelative(1f); horizontalLineToRelative(1.5f); verticalLineTo(11f); horizontalLineTo(19f); verticalLineToRelative(2f); horizontalLineToRelative(-1.5f); verticalLineTo(7f); horizontalLineToRelative(3f); verticalLineToRelative(1.5f); close()
                moveTo(4f, 6f); horizontalLineTo(2f); verticalLineToRelative(14f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(14f); verticalLineToRelative(-2f); horizontalLineTo(4f); verticalLineTo(6f); close()
            }
        }
    }

    val CalendarMonth: ImageVector by lazy {
        icon("CalendarMonth") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19f, 4f); horizontalLineToRelative(-1f); verticalLineTo(2f); horizontalLineToRelative(-2f); verticalLineToRelative(2f); horizontalLineTo(8f); verticalLineTo(2f); horizontalLineTo(6f); verticalLineToRelative(2f); horizontalLineTo(5f); curveToRelative(-1.11f, 0f, -1.99f, 0.9f, -1.99f, 2f); lineTo(3f, 20f); curveToRelative(0f, 1.1f, 0.89f, 2f, 2f, 2f); horizontalLineToRelative(14f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineTo(6f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
                moveTo(19f, 20f); horizontalLineTo(5f); verticalLineTo(10f); horizontalLineToRelative(14f); verticalLineToRelative(10f); close()
                moveTo(9f, 14f); horizontalLineTo(7f); verticalLineToRelative(-2f); horizontalLineToRelative(2f); verticalLineToRelative(2f); close()
                moveTo(13f, 14f); horizontalLineToRelative(-2f); verticalLineToRelative(-2f); horizontalLineToRelative(2f); verticalLineToRelative(2f); close()
                moveTo(17f, 14f); horizontalLineToRelative(-2f); verticalLineToRelative(-2f); horizontalLineToRelative(2f); verticalLineToRelative(2f); close()
                moveTo(9f, 18f); horizontalLineTo(7f); verticalLineToRelative(-2f); horizontalLineToRelative(2f); verticalLineToRelative(2f); close()
                moveTo(13f, 18f); horizontalLineToRelative(-2f); verticalLineToRelative(-2f); horizontalLineToRelative(2f); verticalLineToRelative(2f); close()
            }
        }
    }

    val MyLocation: ImageVector by lazy {
        icon("MyLocation") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 8f); curveToRelative(-2.21f, 0f, -4f, 1.79f, -4f, 4f); curveToRelative(0f, 2.21f, 1.79f, 4f, 4f, 4f); curveToRelative(2.21f, 0f, 4f, -1.79f, 4f, -4f); curveToRelative(0f, -2.21f, -1.79f, -4f, -4f, -4f); close()
                moveTo(20.94f, 11f); curveToRelative(-0.46f, -4.17f, -3.77f, -7.48f, -7.94f, -7.94f); verticalLineTo(1f); horizontalLineToRelative(-2f); verticalLineToRelative(2.06f); curveTo(6.83f, 3.52f, 3.52f, 6.83f, 3.06f, 11f); horizontalLineTo(1f); verticalLineToRelative(2f); horizontalLineToRelative(2.06f); curveToRelative(0.46f, 4.17f, 3.77f, 7.48f, 7.94f, 7.94f); verticalLineTo(23f); horizontalLineToRelative(2f); verticalLineToRelative(-2.06f); curveToRelative(4.17f, -0.46f, 7.48f, -3.77f, 7.94f, -7.94f); horizontalLineTo(23f); verticalLineToRelative(-2f); horizontalLineToRelative(-2.06f); close()
                moveTo(12f, 19f); curveToRelative(-3.87f, 0f, -7f, -3.13f, -7f, -7f); curveToRelative(0f, -3.87f, 3.13f, -7f, 7f, -7f); curveToRelative(3.87f, 0f, 7f, 3.13f, 7f, 7f); curveToRelative(0f, 3.87f, -3.13f, 7f, -7f, 7f); close()
            }
        }
    }

    val PhotoCamera: ImageVector by lazy {
        icon("PhotoCamera") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(20f, 4f)
                horizontalLineToRelative(-3.17f)
                lineTo(15f, 2f)
                horizontalLineTo(9f)
                lineTo(7.17f, 4f)
                horizontalLineTo(4f)
                curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                verticalLineToRelative(12f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                horizontalLineToRelative(16f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                verticalLineTo(6f)
                curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                close()
                moveTo(12f, 17f)
                curveToRelative(-2.76f, 0f, -5f, -2.24f, -5f, -5f)
                reflectiveCurveToRelative(2.24f, -5f, 5f, -5f)
                reflectiveCurveToRelative(5f, 2.24f, 5f, 5f)
                reflectiveCurveToRelative(-2.24f, 5f, -5f, 5f)
                close()
                moveTo(12f, 8.8f)
                curveToRelative(-1.77f, 0f, -3.2f, 1.43f, -3.2f, 3.2f)
                reflectiveCurveToRelative(1.43f, 3.2f, 3.2f, 3.2f)
                reflectiveCurveToRelative(3.2f, -1.43f, 3.2f, -3.2f)
                reflectiveCurveToRelative(-1.43f, -3.2f, -3.2f, -3.2f)
                close()
            }
        }
    }

    val WhatsApp: ImageVector by lazy {
        icon("WhatsApp") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12.04f, 2f)
                curveTo(6.51f, 2f, 2.04f, 6.47f, 2.04f, 12f)
                curveToRelative(0f, 1.98f, 0.58f, 3.82f, 1.58f, 5.37f)
                lineTo(2.05f, 22f)
                lineToRelative(4.78f, -1.53f)
                curveTo(8.34f, 21.44f, 10.12f, 22f, 12.04f, 22f)
                curveToRelative(5.52f, 0f, 9.96f, -4.48f, 9.96f, -10f)
                reflectiveCurveTo(17.56f, 2f, 12.04f, 2f)
                close()
                moveTo(12.04f, 20.15f)
                curveToRelative(-1.67f, 0f, -3.23f, -0.49f, -4.54f, -1.33f)
                lineToRelative(-0.33f, -0.2f)
                lineToRelative(-2.83f, 0.91f)
                lineToRelative(0.92f, -2.76f)
                lineToRelative(-0.21f, -0.34f)
                curveToRelative(-0.91f, -1.39f, -1.44f, -3.05f, -1.44f, -4.83f)
                curveToRelative(0f, -4.64f, 3.79f, -8.42f, 8.43f, -8.42f)
                curveToRelative(4.64f, 0f, 8.42f, 3.78f, 8.42f, 8.42f)
                curveToRelative(0f, 4.65f, -3.78f, 8.25f, -8.42f, 8.25f)
                close()
                moveTo(16.66f, 14.08f)
                curveToRelative(-0.25f, -0.13f, -1.49f, -0.74f, -1.72f, -0.82f)
                curveToRelative(-0.23f, -0.09f, -0.4f, -0.13f, -0.57f, 0.13f)
                curveToRelative(-0.17f, 0.25f, -0.65f, 0.82f, -0.8f, 0.99f)
                curveToRelative(-0.15f, 0.17f, -0.3f, 0.19f, -0.55f, 0.06f)
                curveToRelative(-0.25f, -0.13f, -1.07f, -0.39f, -2.04f, -1.26f)
                curveToRelative(-0.75f, -0.67f, -1.26f, -1.5f, -1.41f, -1.75f)
                curveToRelative(-0.15f, -0.25f, -0.02f, -0.39f, 0.11f, -0.51f)
                curveToRelative(0.11f, -0.11f, 0.25f, -0.3f, 0.38f, -0.44f)
                curveToRelative(0.13f, -0.15f, 0.17f, -0.25f, 0.25f, -0.42f)
                curveToRelative(0.08f, -0.17f, 0.04f, -0.32f, -0.02f, -0.44f)
                curveToRelative(-0.06f, -0.13f, -0.57f, -1.37f, -0.78f, -1.88f)
                curveToRelative(-0.21f, -0.5f, -0.42f, -0.43f, -0.57f, -0.44f)
                horizontalLineToRelative(-0.49f)
                curveToRelative(-0.17f, 0f, -0.44f, 0.06f, -0.68f, 0.32f)
                curveToRelative(-0.23f, 0.25f, -0.89f, 0.87f, -0.89f, 2.11f)
                reflectiveCurveToRelative(0.91f, 2.45f, 1.04f, 2.62f)
                curveToRelative(0.13f, 0.17f, 1.79f, 2.74f, 4.35f, 3.84f)
                curveToRelative(0.61f, 0.26f, 1.08f, 0.42f, 1.45f, 0.54f)
                curveToRelative(0.61f, 0.19f, 1.16f, 0.17f, 1.6f, 0.1f)
                curveToRelative(0.49f, -0.07f, 1.49f, -0.61f, 1.7f, -1.2f)
                curveToRelative(0.21f, -0.59f, 0.21f, -1.1f, 0.15f, -1.2f)
                curveToRelative(-0.06f, -0.11f, -0.23f, -0.17f, -0.48f, -0.3f)
                close()
            }
        }
    }

    val Storefront: ImageVector by lazy {
        icon("Storefront") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(21.9f, 8.89f); lineToRelative(-1.05f, -4.37f); curveToRelative(-0.22f, -0.9f, -1f, -1.52f, -1.91f, -1.52f); horizontalLineTo(5.05f); curveToRelative(-0.9f, 0f, -1.69f, 0.63f, -1.9f, 1.52f); lineTo(2.1f, 8.89f); curveToRelative(-0.24f, 1.02f, -0.02f, 2.06f, 0.62f, 2.88f); curveToRelative(0.08f, 0.11f, 0.19f, 0.19f, 0.28f, 0.29f); verticalLineTo(19f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(14f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineToRelative(-6.94f); curveToRelative(0.09f, -0.09f, 0.2f, -0.18f, 0.28f, -0.28f); curveToRelative(0.64f, -0.82f, 0.87f, -1.87f, 0.62f, -2.89f); close()
                moveTo(5f, 19f); verticalLineToRelative(-5f); horizontalLineToRelative(4f); verticalLineToRelative(5f); horizontalLineTo(5f); close()
                moveTo(11f, 19f); verticalLineToRelative(-5f); horizontalLineToRelative(8f); verticalLineToRelative(5f); horizontalLineToRelative(-8f); close()
            }
        }
    }

    val EventNote: ImageVector by lazy {
        icon("EventNote") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(17f, 10f); horizontalLineTo(7f); verticalLineToRelative(2f); horizontalLineToRelative(10f); verticalLineToRelative(-2f); close()
                moveTo(19f, 3f); horizontalLineToRelative(-1f); verticalLineTo(1f); horizontalLineToRelative(-2f); verticalLineToRelative(2f); horizontalLineTo(8f); verticalLineTo(1f); horizontalLineTo(6f); verticalLineToRelative(2f); horizontalLineTo(5f); curveToRelative(-1.11f, 0f, -1.99f, 0.9f, -1.99f, 2f); lineTo(3f, 19f); curveToRelative(0f, 1.1f, 0.89f, 2f, 2f, 2f); horizontalLineToRelative(14f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineTo(5f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
                moveTo(19f, 19f); horizontalLineTo(5f); verticalLineTo(8f); horizontalLineToRelative(14f); verticalLineToRelative(11f); close()
                moveTo(14f, 14f); horizontalLineTo(7f); verticalLineToRelative(2f); horizontalLineToRelative(7f); verticalLineToRelative(-2f); close()
            }
        }
    }

    val PersonAdd: ImageVector by lazy {
        icon("PersonAdd") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(15f, 12f); curveToRelative(2.21f, 0f, 4f, -1.79f, 4f, -4f); curveToRelative(0f, -2.21f, -1.79f, -4f, -4f, -4f); curveToRelative(-2.21f, 0f, -4f, 1.79f, -4f, 4f); curveToRelative(0f, 2.21f, 1.79f, 4f, 4f, 4f); close()
                moveTo(6f, 10f); verticalLineTo(7f); horizontalLineTo(4f); verticalLineToRelative(3f); horizontalLineTo(1f); verticalLineToRelative(2f); horizontalLineToRelative(3f); verticalLineToRelative(3f); horizontalLineToRelative(2f); verticalLineToRelative(-3f); horizontalLineToRelative(3f); verticalLineToRelative(-2f); horizontalLineTo(6f); close()
                moveTo(15f, 14f); curveToRelative(-2.67f, 0f, -8f, 1.34f, -8f, 4f); verticalLineToRelative(2f); horizontalLineToRelative(16f); verticalLineToRelative(-2f); curveToRelative(0f, -2.66f, -5.33f, -4f, -8f, -4f); close()
            }
        }
    }

    val RadioButtonUnchecked: ImageVector by lazy {
        icon("RadioButtonUnchecked") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f); curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f); curveToRelative(0f, 5.52f, 4.48f, 10f, 10f, 10f); curveToRelative(5.52f, 0f, 10f, -4.48f, 10f, -10f); curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f); close()
                moveTo(12f, 20f); curveToRelative(-4.42f, 0f, -8f, -3.58f, -8f, -8f); curveToRelative(0f, -4.42f, 3.58f, -8f, 8f, -8f); curveToRelative(4.42f, 0f, 8f, 3.58f, 8f, 8f); curveToRelative(0f, 4.42f, -3.58f, 8f, -8f, 8f); close()
            }
        }
    }

    val ImageExport: ImageVector by lazy {
        icon("ImageExport") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(21f, 19f); verticalLineTo(5f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); horizontalLineTo(5f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(14f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(14f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); close()
                moveTo(8.5f, 13.5f); lineToRelative(2.5f, 3.01f); lineTo(14.5f, 12f); lineToRelative(4.5f, 6f); horizontalLineTo(5f); lineToRelative(3.5f, -4.5f); close()
            }
        }
    }

    val ContentCopy: ImageVector by lazy {
        icon("ContentCopy") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(16f, 1f); horizontalLineTo(4f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(14f); horizontalLineToRelative(2f); verticalLineTo(3f); horizontalLineToRelative(12f); verticalLineTo(1f); close()
                moveTo(19f, 5f); horizontalLineTo(8f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(14f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(11f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineTo(7f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
                moveTo(19f, 21f); horizontalLineTo(8f); verticalLineTo(7f); horizontalLineToRelative(11f); verticalLineToRelative(14f); close()
            }
        }
    }

    val Visibility: ImageVector by lazy {
        icon("Visibility") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 4.5f)
                curveTo(7f, 4.5f, 2.73f, 7.61f, 1f, 12f)
                curveToRelative(1.73f, 4.39f, 6f, 7.5f, 11f, 7.5f)
                reflectiveCurveToRelative(9.27f, -3.11f, 11f, -7.5f)
                curveToRelative(-1.73f, -4.39f, -6f, -7.5f, -11f, -7.5f)
                close()
                moveTo(12f, 17f)
                curveToRelative(-2.76f, 0f, -5f, -2.24f, -5f, -5f)
                reflectiveCurveToRelative(2.24f, -5f, 5f, -5f)
                reflectiveCurveToRelative(5f, 2.24f, 5f, 5f)
                reflectiveCurveToRelative(-2.24f, 5f, -5f, 5f)
                close()
                moveTo(12f, 9f)
                curveToRelative(-1.66f, 0f, -3f, 1.34f, -3f, 3f)
                reflectiveCurveToRelative(1.34f, 3f, 3f, 3f)
                reflectiveCurveToRelative(3f, -1.34f, 3f, -3f)
                reflectiveCurveToRelative(-1.34f, -3f, -3f, -3f)
                close()
            }
        }
    }

    val VisibilityOff: ImageVector by lazy {
        icon("VisibilityOff") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 7f)
                curveToRelative(2.76f, 0f, 5f, 2.24f, 5f, 5f)
                curveToRelative(0f, 0.65f, -0.13f, 1.26f, -0.36f, 1.83f)
                lineToRelative(2.92f, 2.92f)
                curveToRelative(1.51f, -1.26f, 2.7f, -2.89f, 3.43f, -4.75f)
                curveToRelative(-1.73f, -4.39f, -6f, -7.5f, -11f, -7.5f)
                curveToRelative(-1.4f, 0f, -2.74f, 0.25f, -3.98f, 0.7f)
                lineToRelative(2.16f, 2.16f)
                curveTo(10.74f, 7.13f, 11.35f, 7f, 12f, 7f)
                close()
                moveTo(2f, 4.27f)
                lineToRelative(2.28f, 2.28f)
                lineToRelative(0.46f, 0.46f)
                curveTo(3.08f, 8.3f, 1.78f, 10.02f, 1f, 12f)
                curveToRelative(1.73f, 4.39f, 6f, 7.5f, 11f, 7.5f)
                curveToRelative(1.55f, 0f, 3.03f, -0.3f, 4.38f, -0.84f)
                lineToRelative(0.42f, 0.42f)
                lineTo(19.73f, 22f)
                lineTo(21f, 20.73f)
                lineTo(3.27f, 3f)
                lineTo(2f, 4.27f)
                close()
                moveTo(7.53f, 9.8f)
                lineToRelative(1.55f, 1.55f)
                curveToRelative(-0.05f, 0.21f, -0.08f, 0.43f, -0.08f, 0.65f)
                curveToRelative(0f, 1.66f, 1.34f, 3f, 3f, 3f)
                curveToRelative(0.22f, 0f, 0.44f, -0.03f, 0.65f, -0.08f)
                lineToRelative(1.55f, 1.55f)
                curveToRelative(-0.67f, 0.33f, -1.41f, 0.53f, -2.2f, 0.53f)
                curveToRelative(-2.76f, 0f, -5f, -2.24f, -5f, -5f)
                curveToRelative(0f, -0.79f, 0.2f, -1.53f, 0.53f, -2.2f)
                close()
                moveTo(11.84f, 9.02f)
                lineToRelative(3.15f, 3.15f)
                lineToRelative(0.02f, -0.16f)
                curveToRelative(0f, -1.66f, -1.34f, -3f, -3f, -3f)
                lineToRelative(-0.17f, 0.01f)
                close()
            }
        }
    }

    val Settings: ImageVector by lazy {
        icon("Settings") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19.14f, 12.94f)
                curveToRelative(0.04f, -0.3f, 0.06f, -0.61f, 0.06f, -0.94f)
                curveToRelative(0f, -0.32f, -0.02f, -0.64f, -0.07f, -0.94f)
                lineToRelative(2.03f, -1.58f)
                curveToRelative(0.18f, -0.14f, 0.23f, -0.41f, 0.12f, -0.61f)
                lineToRelative(-1.92f, -3.32f)
                curveToRelative(-0.12f, -0.22f, -0.37f, -0.29f, -0.59f, -0.22f)
                lineToRelative(-2.39f, 0.96f)
                curveToRelative(-0.5f, -0.38f, -1.03f, -0.7f, -1.62f, -0.94f)
                lineTo(14.4f, 2.81f)
                curveToRelative(-0.04f, -0.24f, -0.24f, -0.41f, -0.48f, -0.41f)
                horizontalLineToRelative(-3.84f)
                curveToRelative(-0.24f, 0f, -0.43f, 0.17f, -0.47f, 0.41f)
                lineTo(9.25f, 5.35f)
                curveTo(8.66f, 5.59f, 8.12f, 5.92f, 7.63f, 6.29f)
                lineTo(5.24f, 5.33f)
                curveToRelative(-0.22f, -0.08f, -0.47f, 0f, -0.59f, 0.22f)
                lineTo(2.74f, 8.87f)
                curveTo(2.62f, 9.08f, 2.66f, 9.34f, 2.86f, 9.48f)
                lineToRelative(2.03f, 1.58f)
                curveTo(4.84f, 11.36f, 4.8f, 11.69f, 4.8f, 12f)
                reflectiveCurveToRelative(0.02f, 0.64f, 0.07f, 0.94f)
                lineToRelative(-2.03f, 1.58f)
                curveToRelative(-0.18f, 0.14f, -0.23f, 0.41f, -0.12f, 0.61f)
                lineToRelative(1.92f, 3.32f)
                curveToRelative(0.12f, 0.22f, 0.37f, 0.29f, 0.59f, 0.22f)
                lineToRelative(2.39f, -0.96f)
                curveToRelative(0.5f, 0.38f, 1.03f, 0.7f, 1.62f, 0.94f)
                lineToRelative(0.36f, 2.54f)
                curveToRelative(0.05f, 0.24f, 0.24f, 0.41f, 0.48f, 0.41f)
                horizontalLineToRelative(3.84f)
                curveToRelative(0.24f, 0f, 0.44f, -0.17f, 0.47f, -0.41f)
                lineToRelative(0.36f, -2.54f)
                curveToRelative(0.59f, -0.24f, 1.13f, -0.56f, 1.62f, -0.94f)
                lineToRelative(2.39f, 0.96f)
                curveToRelative(0.22f, 0.08f, 0.47f, 0f, 0.59f, -0.22f)
                lineToRelative(1.92f, -3.32f)
                curveToRelative(0.12f, -0.22f, 0.07f, -0.47f, -0.12f, -0.61f)
                lineTo(19.14f, 12.94f)
                close()
                moveTo(12f, 15.6f)
                curveToRelative(-1.98f, 0f, -3.6f, -1.62f, -3.6f, -3.6f)
                reflectiveCurveToRelative(1.62f, -3.6f, 3.6f, -3.6f)
                reflectiveCurveToRelative(3.6f, 1.62f, 3.6f, 3.6f)
                reflectiveCurveToRelative(-1.62f, 3.6f, -3.6f, 3.6f)
                close()
            }
        }
    }
}
