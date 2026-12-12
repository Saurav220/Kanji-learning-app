package com.kanjiforge.app.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Targeted Apache-2.0 Material Design vector icons extracted so the app
 * depends only on `material-icons-core` rather than the full `material-icons-extended` artifact.
 */
object KanjiIcons {
    object AutoMirrored {
        object Outlined {
            val FormatListBulleted: ImageVector
                get() {
                    _formatListBulleted?.let { return it }
                    _formatListBulleted = kanjiIcon(name = "AutoMirrored.Outlined.FormatListBulleted", autoMirror = true) {
                        kanjiPath {
                            moveTo(4.0f, 10.5f)
                            curveToRelative(-0.83f, 0f, -1.5f, 0.67f, -1.5f, 1.5f)
                            reflectiveCurveToRelative(0.67f, 1.5f, 1.5f, 1.5f)
                            reflectiveCurveToRelative(1.5f, -0.67f, 1.5f, -1.5f)
                            reflectiveCurveToRelative(-0.67f, -1.5f, -1.5f, -1.5f)
                            close()
                            moveTo(4.0f, 4.5f)
                            curveToRelative(-0.83f, 0f, -1.5f, 0.67f, -1.5f, 1.5f)
                            reflectiveCurveTo(3.17f, 7.5f, 4.0f, 7.5f)
                            reflectiveCurveTo(5.5f, 6.83f, 5.5f, 6.0f)
                            reflectiveCurveTo(4.83f, 4.5f, 4.0f, 4.5f)
                            close()
                            moveTo(4.0f, 16.5f)
                            curveToRelative(-0.83f, 0f, -1.5f, 0.68f, -1.5f, 1.5f)
                            reflectiveCurveToRelative(0.68f, 1.5f, 1.5f, 1.5f)
                            reflectiveCurveToRelative(1.5f, -0.68f, 1.5f, -1.5f)
                            reflectiveCurveToRelative(-0.67f, -1.5f, -1.5f, -1.5f)
                            close()
                            moveTo(7.0f, 19.0f)
                            horizontalLineToRelative(14.0f)
                            verticalLineToRelative(-2.0f)
                            lineTo(7.0f, 17.0f)
                            verticalLineToRelative(2f)
                            close()
                            moveTo(7.0f, 13.0f)
                            horizontalLineToRelative(14.0f)
                            verticalLineToRelative(-2.0f)
                            lineTo(7.0f, 11.0f)
                            verticalLineToRelative(2f)
                            close()
                            moveTo(7.0f, 5.0f)
                            verticalLineToRelative(2f)
                            horizontalLineToRelative(14.0f)
                            lineTo(21.0f, 5.0f)
                            lineTo(7.0f, 5.0f)
                            close()
                        }
                    }
                    return _formatListBulleted!!
                }

            private var _formatListBulleted: ImageVector? = null

            val MenuBook: ImageVector
                get() {
                    _menuBook?.let { return it }
                    _menuBook = kanjiIcon(name = "AutoMirrored.Outlined.MenuBook", autoMirror = true) {
                        kanjiPath {
                            moveTo(21.0f, 5.0f)
                            curveToRelative(-1.11f, -0.35f, -2.33f, -0.5f, -3.5f, -0.5f)
                            curveToRelative(-1.95f, 0f, -4.05f, 0.4f, -5.5f, 1.5f)
                            curveToRelative(-1.45f, -1.1f, -3.55f, -1.5f, -5.5f, -1.5f)
                            reflectiveCurveTo(2.45f, 4.9f, 1f, 6.0f)
                            verticalLineToRelative(14.65f)
                            curveToRelative(0f, 0.25f, 0.25f, 0.5f, 0.5f, 0.5f)
                            curveToRelative(0.1f, 0f, 0.15f, -0.05f, 0.25f, -0.05f)
                            curveTo(3.1f, 20.45f, 5.05f, 20.0f, 6.5f, 20.0f)
                            curveToRelative(1.95f, 0f, 4.05f, 0.4f, 5.5f, 1.5f)
                            curveToRelative(1.35f, -0.85f, 3.8f, -1.5f, 5.5f, -1.5f)
                            curveToRelative(1.65f, 0f, 3.35f, 0.3f, 4.75f, 1.05f)
                            curveToRelative(0.1f, 0.05f, 0.15f, 0.05f, 0.25f, 0.05f)
                            curveToRelative(0.25f, 0f, 0.5f, -0.25f, 0.5f, -0.5f)
                            verticalLineTo(6.0f)
                            curveTo(22.4f, 5.55f, 21.75f, 5.25f, 21.0f, 5.0f)
                            close()
                            moveTo(21.0f, 18.5f)
                            curveToRelative(-1.1f, -0.35f, -2.3f, -0.5f, -3.5f, -0.5f)
                            curveToRelative(-1.7f, 0f, -4.15f, 0.65f, -5.5f, 1.5f)
                            verticalLineTo(8.0f)
                            curveToRelative(1.35f, -0.85f, 3.8f, -1.5f, 5.5f, -1.5f)
                            curveToRelative(1.2f, 0f, 2.4f, 0.15f, 3.5f, 0.5f)
                            verticalLineTo(18.5f)
                            close()
                        }
                        kanjiPath {
                            moveTo(17.5f, 10.5f)
                            curveToRelative(0.88f, 0f, 1.73f, 0.09f, 2.5f, 0.26f)
                            verticalLineTo(9.24f)
                            curveTo(19.21f, 9.09f, 18.36f, 9.0f, 17.5f, 9.0f)
                            curveToRelative(-1.7f, 0f, -3.24f, 0.29f, -4.5f, 0.83f)
                            verticalLineToRelative(1.66f)
                            curveTo(14.13f, 10.85f, 15.7f, 10.5f, 17.5f, 10.5f)
                            close()
                        }
                        kanjiPath {
                            moveTo(13.0f, 12.49f)
                            verticalLineToRelative(1.66f)
                            curveToRelative(1.13f, -0.64f, 2.7f, -0.99f, 4.5f, -0.99f)
                            curveToRelative(0.88f, 0f, 1.73f, 0.09f, 2.5f, 0.26f)
                            verticalLineTo(11.9f)
                            curveToRelative(-0.79f, -0.15f, -1.64f, -0.24f, -2.5f, -0.24f)
                            curveTo(15.8f, 11.66f, 14.26f, 11.96f, 13.0f, 12.49f)
                            close()
                        }
                        kanjiPath {
                            moveTo(17.5f, 14.33f)
                            curveToRelative(-1.7f, 0f, -3.24f, 0.29f, -4.5f, 0.83f)
                            verticalLineToRelative(1.66f)
                            curveToRelative(1.13f, -0.64f, 2.7f, -0.99f, 4.5f, -0.99f)
                            curveToRelative(0.88f, 0f, 1.73f, 0.09f, 2.5f, 0.26f)
                            verticalLineToRelative(-1.52f)
                            curveTo(19.21f, 14.41f, 18.36f, 14.33f, 17.5f, 14.33f)
                            close()
                        }
                    }
                    return _menuBook!!
                }

            private var _menuBook: ImageVector? = null

            val OpenInNew: ImageVector
                get() {
                    _openInNew?.let { return it }
                    _openInNew = kanjiIcon(name = "AutoMirrored.Outlined.OpenInNew", autoMirror = true) {
                        kanjiPath {
                            moveTo(19.0f, 19.0f)
                            horizontalLineTo(5.0f)
                            verticalLineTo(5.0f)
                            horizontalLineToRelative(7.0f)
                            verticalLineTo(3.0f)
                            horizontalLineTo(5.0f)
                            curveToRelative(-1.11f, 0f, -2.0f, 0.9f, -2.0f, 2f)
                            verticalLineToRelative(14.0f)
                            curveToRelative(0f, 1.1f, 0.89f, 2f, 2f, 2f)
                            horizontalLineToRelative(14.0f)
                            curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                            verticalLineToRelative(-7.0f)
                            horizontalLineToRelative(-2.0f)
                            verticalLineToRelative(7.0f)
                            close()
                            moveTo(14.0f, 3.0f)
                            verticalLineToRelative(2f)
                            horizontalLineToRelative(3.59f)
                            lineToRelative(-9.83f, 9.83f)
                            lineToRelative(1.41f, 1.41f)
                            lineTo(19.0f, 6.41f)
                            verticalLineTo(10.0f)
                            horizontalLineToRelative(2f)
                            verticalLineTo(3.0f)
                            horizontalLineToRelative(-7.0f)
                            close()
                        }
                    }
                    return _openInNew!!
                }

            private var _openInNew: ImageVector? = null

            val Undo: ImageVector
                get() {
                    _undo?.let { return it }
                    _undo = kanjiIcon(name = "AutoMirrored.Outlined.Undo", autoMirror = true) {
                        kanjiPath {
                            moveTo(12.5f, 8.0f)
                            curveToRelative(-2.65f, 0f, -5.05f, 0.99f, -6.9f, 2.6f)
                            lineTo(2f, 7.0f)
                            verticalLineToRelative(9.0f)
                            horizontalLineToRelative(9.0f)
                            lineToRelative(-3.62f, -3.62f)
                            curveToRelative(1.39f, -1.16f, 3.16f, -1.88f, 5.12f, -1.88f)
                            curveToRelative(3.54f, 0f, 6.55f, 2.31f, 7.6f, 5.5f)
                            lineToRelative(2.37f, -0.78f)
                            curveTo(21.08f, 11.03f, 17.15f, 8.0f, 12.5f, 8.0f)
                            close()
                        }
                    }
                    return _undo!!
                }

            private var _undo: ImageVector? = null

            val VolumeUp: ImageVector
                get() {
                    _volumeUp?.let { return it }
                    _volumeUp = kanjiIcon(name = "AutoMirrored.Outlined.VolumeUp", autoMirror = true) {
                        kanjiPath {
                            moveTo(3.0f, 9.0f)
                            verticalLineToRelative(6.0f)
                            horizontalLineToRelative(4.0f)
                            lineToRelative(5.0f, 5.0f)
                            lineTo(12.0f, 4.0f)
                            lineTo(7.0f, 9.0f)
                            lineTo(3.0f, 9.0f)
                            close()
                            moveTo(10.0f, 8.83f)
                            verticalLineToRelative(6.34f)
                            lineTo(7.83f, 13.0f)
                            lineTo(5.0f, 13.0f)
                            verticalLineToRelative(-2.0f)
                            horizontalLineToRelative(2.83f)
                            lineTo(10.0f, 8.83f)
                            close()
                            moveTo(16.5f, 12.0f)
                            curveToRelative(0f, -1.77f, -1.02f, -3.29f, -2.5f, -4.03f)
                            verticalLineToRelative(8.05f)
                            curveToRelative(1.48f, -0.73f, 2.5f, -2.25f, 2.5f, -4.02f)
                            close()
                            moveTo(14.0f, 3.23f)
                            verticalLineToRelative(2.06f)
                            curveToRelative(2.89f, 0.86f, 5.0f, 3.54f, 5.0f, 6.71f)
                            reflectiveCurveToRelative(-2.11f, 5.85f, -5.0f, 6.71f)
                            verticalLineToRelative(2.06f)
                            curveToRelative(4.01f, -0.91f, 7.0f, -4.49f, 7.0f, -8.77f)
                            curveToRelative(0f, -4.28f, -2.99f, -7.86f, -7.0f, -8.77f)
                            close()
                        }
                    }
                    return _volumeUp!!
                }

            private var _volumeUp: ImageVector? = null

        }
    }

    object Filled {
        val Bookmark: ImageVector
            get() {
                _bookmark?.let { return it }
                _bookmark = kanjiIcon(name = "Filled.Bookmark") {
                    kanjiPath {
                        moveTo(17.0f, 3.0f)
                        horizontalLineTo(7.0f)
                        curveToRelative(-1.1f, 0f, -1.99f, 0.9f, -1.99f, 2f)
                        lineTo(5.0f, 21.0f)
                        lineToRelative(7.0f, -3.0f)
                        lineToRelative(7.0f, 3.0f)
                        verticalLineTo(5.0f)
                        curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                        close()
                    }
                }
                return _bookmark!!
            }

        private var _bookmark: ImageVector? = null

        val CheckBox: ImageVector
            get() {
                _checkBox?.let { return it }
                _checkBox = kanjiIcon(name = "Filled.CheckBox") {
                    kanjiPath {
                        moveTo(19.0f, 3.0f)
                        lineTo(5.0f, 3.0f)
                        curveToRelative(-1.11f, 0f, -2.0f, 0.9f, -2.0f, 2f)
                        verticalLineToRelative(14.0f)
                        curveToRelative(0f, 1.1f, 0.89f, 2f, 2f, 2f)
                        horizontalLineToRelative(14.0f)
                        curveToRelative(1.11f, 0f, 2f, -0.9f, 2f, -2.0f)
                        lineTo(21.0f, 5.0f)
                        curveToRelative(0f, -1.1f, -0.89f, -2.0f, -2.0f, -2.0f)
                        close()
                        moveTo(10.0f, 17.0f)
                        lineToRelative(-5.0f, -5.0f)
                        lineToRelative(1.41f, -1.41f)
                        lineTo(10.0f, 14.17f)
                        lineToRelative(7.59f, -7.59f)
                        lineTo(19.0f, 8.0f)
                        lineToRelative(-9.0f, 9.0f)
                        close()
                    }
                }
                return _checkBox!!
            }

        private var _checkBox: ImageVector? = null

    }

    object Outlined {
        val Apps: ImageVector
            get() {
                _apps?.let { return it }
                _apps = kanjiIcon(name = "Outlined.Apps") {
                    kanjiPath {
                        moveTo(4.0f, 8.0f)
                        horizontalLineToRelative(4.0f)
                        lineTo(8.0f, 4.0f)
                        lineTo(4.0f, 4.0f)
                        verticalLineToRelative(4.0f)
                        close()
                        moveTo(10.0f, 20.0f)
                        horizontalLineToRelative(4.0f)
                        verticalLineToRelative(-4.0f)
                        horizontalLineToRelative(-4.0f)
                        verticalLineToRelative(4.0f)
                        close()
                        moveTo(4.0f, 20.0f)
                        horizontalLineToRelative(4.0f)
                        verticalLineToRelative(-4.0f)
                        lineTo(4.0f, 16.0f)
                        verticalLineToRelative(4.0f)
                        close()
                        moveTo(4.0f, 14.0f)
                        horizontalLineToRelative(4.0f)
                        verticalLineToRelative(-4.0f)
                        lineTo(4.0f, 10.0f)
                        verticalLineToRelative(4.0f)
                        close()
                        moveTo(10.0f, 14.0f)
                        horizontalLineToRelative(4.0f)
                        verticalLineToRelative(-4.0f)
                        horizontalLineToRelative(-4.0f)
                        verticalLineToRelative(4.0f)
                        close()
                        moveTo(16.0f, 4.0f)
                        verticalLineToRelative(4.0f)
                        horizontalLineToRelative(4.0f)
                        lineTo(20.0f, 4.0f)
                        horizontalLineToRelative(-4.0f)
                        close()
                        moveTo(10.0f, 8.0f)
                        horizontalLineToRelative(4.0f)
                        lineTo(14.0f, 4.0f)
                        horizontalLineToRelative(-4.0f)
                        verticalLineToRelative(4.0f)
                        close()
                        moveTo(16.0f, 14.0f)
                        horizontalLineToRelative(4.0f)
                        verticalLineToRelative(-4.0f)
                        horizontalLineToRelative(-4.0f)
                        verticalLineToRelative(4.0f)
                        close()
                        moveTo(16.0f, 20.0f)
                        horizontalLineToRelative(4.0f)
                        verticalLineToRelative(-4.0f)
                        horizontalLineToRelative(-4.0f)
                        verticalLineToRelative(4.0f)
                        close()
                    }
                }
                return _apps!!
            }

        private var _apps: ImageVector? = null

        val ArrowDownward: ImageVector
            get() {
                _arrowDownward?.let { return it }
                _arrowDownward = kanjiIcon(name = "Outlined.ArrowDownward") {
                    kanjiPath {
                        moveTo(20.0f, 12.0f)
                        lineToRelative(-1.41f, -1.41f)
                        lineTo(13.0f, 16.17f)
                        verticalLineTo(4.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(12.17f)
                        lineToRelative(-5.58f, -5.59f)
                        lineTo(4.0f, 12.0f)
                        lineToRelative(8.0f, 8.0f)
                        lineToRelative(8.0f, -8.0f)
                        close()
                    }
                }
                return _arrowDownward!!
            }

        private var _arrowDownward: ImageVector? = null

        val ArrowUpward: ImageVector
            get() {
                _arrowUpward?.let { return it }
                _arrowUpward = kanjiIcon(name = "Outlined.ArrowUpward") {
                    kanjiPath {
                        moveTo(4.0f, 12.0f)
                        lineToRelative(1.41f, 1.41f)
                        lineTo(11.0f, 7.83f)
                        verticalLineTo(20.0f)
                        horizontalLineToRelative(2f)
                        verticalLineTo(7.83f)
                        lineToRelative(5.58f, 5.59f)
                        lineTo(20.0f, 12.0f)
                        lineToRelative(-8.0f, -8.0f)
                        lineToRelative(-8.0f, 8.0f)
                        close()
                    }
                }
                return _arrowUpward!!
            }

        private var _arrowUpward: ImageVector? = null

        val AutoStories: ImageVector
            get() {
                _autoStories?.let { return it }
                _autoStories = kanjiIcon(name = "Outlined.AutoStories") {
                    kanjiPath {
                        moveTo(22.47f, 5.2f)
                        curveTo(22.0f, 4.96f, 21.51f, 4.76f, 21.0f, 4.59f)
                        verticalLineToRelative(12.03f)
                        curveTo(19.86f, 16.21f, 18.69f, 16.0f, 17.5f, 16.0f)
                        curveToRelative(-1.9f, 0f, -3.78f, 0.54f, -5.5f, 1.58f)
                        verticalLineTo(5.48f)
                        curveTo(10.38f, 4.55f, 8.51f, 4.0f, 6.5f, 4.0f)
                        curveTo(4.71f, 4.0f, 3.02f, 4.44f, 1.53f, 5.2f)
                        curveTo(1.2f, 5.36f, 1f, 5.71f, 1f, 6.08f)
                        verticalLineToRelative(12.08f)
                        curveToRelative(0f, 0.58f, 0.47f, 0.99f, 1f, 0.99f)
                        curveToRelative(0.16f, 0f, 0.32f, -0.04f, 0.48f, -0.12f)
                        curveTo(3.69f, 18.4f, 5.05f, 18.0f, 6.5f, 18.0f)
                        curveToRelative(2.07f, 0f, 3.98f, 0.82f, 5.5f, 2f)
                        curveToRelative(1.52f, -1.18f, 3.43f, -2.0f, 5.5f, -2.0f)
                        curveToRelative(1.45f, 0f, 2.81f, 0.4f, 4.02f, 1.04f)
                        curveToRelative(0.16f, 0.08f, 0.32f, 0.12f, 0.48f, 0.12f)
                        curveToRelative(0.52f, 0f, 1f, -0.41f, 1f, -0.99f)
                        verticalLineTo(6.08f)
                        curveTo(23.0f, 5.71f, 22.8f, 5.36f, 22.47f, 5.2f)
                        close()
                        moveTo(10.0f, 16.62f)
                        curveTo(8.86f, 16.21f, 7.69f, 16.0f, 6.5f, 16.0f)
                        curveToRelative(-1.19f, 0f, -2.36f, 0.21f, -3.5f, 0.62f)
                        verticalLineTo(6.71f)
                        curveTo(4.11f, 6.24f, 5.28f, 6.0f, 6.5f, 6.0f)
                        curveTo(7.7f, 6.0f, 8.89f, 6.25f, 10.0f, 6.72f)
                        verticalLineTo(16.62f)
                        close()
                        moveTo(19.0f, 0.5f)
                        lineToRelative(-5.0f, 5.0f)
                        verticalLineTo(15.0f)
                        lineToRelative(5.0f, -4.5f)
                        verticalLineTo(0.5f)
                        close()
                    }
                }
                return _autoStories!!
            }

        private var _autoStories: ImageVector? = null

        val Bolt: ImageVector
            get() {
                _bolt?.let { return it }
                _bolt = kanjiIcon(name = "Outlined.Bolt") {
                    kanjiPath {
                        moveTo(11.0f, 21.0f)
                        horizontalLineToRelative(-1.0f)
                        lineToRelative(1f, -7.0f)
                        horizontalLineTo(7.5f)
                        curveToRelative(-0.88f, 0f, -0.33f, -0.75f, -0.31f, -0.78f)
                        curveTo(8.48f, 10.94f, 10.42f, 7.54f, 13.01f, 3.0f)
                        horizontalLineToRelative(1f)
                        lineToRelative(-1.0f, 7.0f)
                        horizontalLineToRelative(3.51f)
                        curveToRelative(0.4f, 0f, 0.62f, 0.19f, 0.4f, 0.66f)
                        curveTo(12.97f, 17.55f, 11.0f, 21.0f, 11.0f, 21.0f)
                        close()
                    }
                }
                return _bolt!!
            }

        private var _bolt: ImageVector? = null

        val BookmarkBorder: ImageVector
            get() {
                _bookmarkBorder?.let { return it }
                _bookmarkBorder = kanjiIcon(name = "Outlined.BookmarkBorder") {
                    kanjiPath {
                        moveTo(17.0f, 3.0f)
                        lineTo(7.0f, 3.0f)
                        curveToRelative(-1.1f, 0f, -2.0f, 0.9f, -2.0f, 2f)
                        verticalLineToRelative(16.0f)
                        lineToRelative(7.0f, -3.0f)
                        lineToRelative(7.0f, 3.0f)
                        lineTo(19.0f, 5.0f)
                        curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                        close()
                        moveTo(17.0f, 18.0f)
                        lineToRelative(-5.0f, -2.18f)
                        lineTo(7.0f, 18.0f)
                        lineTo(7.0f, 5.0f)
                        horizontalLineToRelative(10.0f)
                        verticalLineToRelative(13.0f)
                        close()
                    }
                }
                return _bookmarkBorder!!
            }

        private var _bookmarkBorder: ImageVector? = null

        val Bookmarks: ImageVector
            get() {
                _bookmarks?.let { return it }
                _bookmarks = kanjiIcon(name = "Outlined.Bookmarks") {
                    kanjiPath {
                        moveTo(15.0f, 7.0f)
                        verticalLineToRelative(12.97f)
                        lineToRelative(-4.21f, -1.81f)
                        lineToRelative(-0.79f, -0.34f)
                        lineToRelative(-0.79f, 0.34f)
                        lineTo(5.0f, 19.97f)
                        lineTo(5.0f, 7.0f)
                        horizontalLineToRelative(10.0f)
                        moveToRelative(4.0f, -6.0f)
                        lineTo(8.99f, 1f)
                        curveTo(7.89f, 1f, 7.0f, 1.9f, 7.0f, 3.0f)
                        horizontalLineToRelative(10.0f)
                        curveToRelative(1.1f, 0f, 2f, 0.9f, 2f, 2f)
                        verticalLineToRelative(13.0f)
                        lineToRelative(2f, 1f)
                        lineTo(21.0f, 3.0f)
                        curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                        close()
                        moveTo(15.0f, 5.0f)
                        lineTo(5.0f, 5.0f)
                        curveToRelative(-1.1f, 0f, -2.0f, 0.9f, -2.0f, 2f)
                        verticalLineToRelative(16.0f)
                        lineToRelative(7.0f, -3.0f)
                        lineToRelative(7.0f, 3.0f)
                        lineTo(17.0f, 7.0f)
                        curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                        close()
                    }
                }
                return _bookmarks!!
            }

        private var _bookmarks: ImageVector? = null

        val Cancel: ImageVector
            get() {
                _cancel?.let { return it }
                _cancel = kanjiIcon(name = "Outlined.Cancel") {
                    kanjiPath {
                        moveTo(12.0f, 2f)
                        curveTo(6.47f, 2f, 2f, 6.47f, 2f, 12.0f)
                        reflectiveCurveToRelative(4.47f, 10.0f, 10.0f, 10.0f)
                        reflectiveCurveToRelative(10.0f, -4.47f, 10.0f, -10.0f)
                        reflectiveCurveTo(17.53f, 2f, 12.0f, 2f)
                        close()
                        moveTo(12.0f, 20.0f)
                        curveToRelative(-4.41f, 0f, -8.0f, -3.59f, -8.0f, -8.0f)
                        reflectiveCurveToRelative(3.59f, -8.0f, 8.0f, -8.0f)
                        reflectiveCurveToRelative(8.0f, 3.59f, 8.0f, 8.0f)
                        reflectiveCurveToRelative(-3.59f, 8.0f, -8.0f, 8.0f)
                        close()
                        moveTo(15.59f, 7.0f)
                        lineTo(12.0f, 10.59f)
                        lineTo(8.41f, 7.0f)
                        lineTo(7.0f, 8.41f)
                        lineTo(10.59f, 12.0f)
                        lineTo(7.0f, 15.59f)
                        lineTo(8.41f, 17.0f)
                        lineTo(12.0f, 13.41f)
                        lineTo(15.59f, 17.0f)
                        lineTo(17.0f, 15.59f)
                        lineTo(13.41f, 12.0f)
                        lineTo(17.0f, 8.41f)
                        close()
                    }
                }
                return _cancel!!
            }

        private var _cancel: ImageVector? = null

        val CheckBoxOutlineBlank: ImageVector
            get() {
                _checkBoxOutlineBlank?.let { return it }
                _checkBoxOutlineBlank = kanjiIcon(name = "Outlined.CheckBoxOutlineBlank") {
                    kanjiPath {
                        moveTo(19.0f, 5.0f)
                        verticalLineToRelative(14.0f)
                        horizontalLineTo(5.0f)
                        verticalLineTo(5.0f)
                        horizontalLineToRelative(14.0f)
                        moveToRelative(0f, -2.0f)
                        horizontalLineTo(5.0f)
                        curveToRelative(-1.1f, 0f, -2.0f, 0.9f, -2.0f, 2f)
                        verticalLineToRelative(14.0f)
                        curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                        horizontalLineToRelative(14.0f)
                        curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                        verticalLineTo(5.0f)
                        curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                        close()
                    }
                }
                return _checkBoxOutlineBlank!!
            }

        private var _checkBoxOutlineBlank: ImageVector? = null

        val ChevronRight: ImageVector
            get() {
                _chevronRight?.let { return it }
                _chevronRight = kanjiIcon(name = "Outlined.ChevronRight") {
                    kanjiPath {
                        moveTo(10.0f, 6.0f)
                        lineTo(8.59f, 7.41f)
                        lineTo(13.17f, 12.0f)
                        lineToRelative(-4.58f, 4.59f)
                        lineTo(10.0f, 18.0f)
                        lineToRelative(6.0f, -6.0f)
                        lineToRelative(-6.0f, -6.0f)
                        close()
                    }
                }
                return _chevronRight!!
            }

        private var _chevronRight: ImageVector? = null

        val CollectionsBookmark: ImageVector
            get() {
                _collectionsBookmark?.let { return it }
                _collectionsBookmark = kanjiIcon(name = "Outlined.CollectionsBookmark") {
                    kanjiPath {
                        moveTo(4.0f, 6.0f)
                        lineTo(2f, 6.0f)
                        verticalLineToRelative(14.0f)
                        curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                        horizontalLineToRelative(14.0f)
                        verticalLineToRelative(-2.0f)
                        lineTo(4.0f, 20.0f)
                        lineTo(4.0f, 6.0f)
                        close()
                        moveTo(20.0f, 2f)
                        lineTo(8.0f, 2f)
                        curveToRelative(-1.1f, 0f, -2.0f, 0.9f, -2.0f, 2f)
                        verticalLineToRelative(12.0f)
                        curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                        horizontalLineToRelative(12.0f)
                        curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                        lineTo(22.0f, 4.0f)
                        curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                        close()
                        moveTo(17.0f, 4.0f)
                        verticalLineToRelative(5.0f)
                        lineToRelative(-1.0f, -0.75f)
                        lineTo(15.0f, 9.0f)
                        lineTo(15.0f, 4.0f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(20.0f, 16.0f)
                        lineTo(8.0f, 16.0f)
                        lineTo(8.0f, 4.0f)
                        horizontalLineToRelative(5.0f)
                        verticalLineToRelative(9.0f)
                        lineToRelative(3.0f, -2.25f)
                        lineTo(19.0f, 13.0f)
                        lineTo(19.0f, 4.0f)
                        horizontalLineToRelative(1f)
                        verticalLineToRelative(12.0f)
                        close()
                    }
                }
                return _collectionsBookmark!!
            }

        private var _collectionsBookmark: ImageVector? = null

        val DarkMode: ImageVector
            get() {
                _darkMode?.let { return it }
                _darkMode = kanjiIcon(name = "Outlined.DarkMode") {
                    kanjiPath {
                        moveTo(9.37f, 5.51f)
                        curveTo(9.19f, 6.15f, 9.1f, 6.82f, 9.1f, 7.5f)
                        curveToRelative(0f, 4.08f, 3.32f, 7.4f, 7.4f, 7.4f)
                        curveToRelative(0.68f, 0f, 1.35f, -0.09f, 1.99f, -0.27f)
                        curveTo(17.45f, 17.19f, 14.93f, 19.0f, 12.0f, 19.0f)
                        curveToRelative(-3.86f, 0f, -7.0f, -3.14f, -7.0f, -7.0f)
                        curveTo(5.0f, 9.07f, 6.81f, 6.55f, 9.37f, 5.51f)
                        close()
                        moveTo(12.0f, 3.0f)
                        curveToRelative(-4.97f, 0f, -9.0f, 4.03f, -9.0f, 9.0f)
                        reflectiveCurveToRelative(4.03f, 9.0f, 9.0f, 9.0f)
                        reflectiveCurveToRelative(9.0f, -4.03f, 9.0f, -9.0f)
                        curveToRelative(0f, -0.46f, -0.04f, -0.92f, -0.1f, -1.36f)
                        curveToRelative(-0.98f, 1.37f, -2.58f, 2.26f, -4.4f, 2.26f)
                        curveToRelative(-2.98f, 0f, -5.4f, -2.42f, -5.4f, -5.4f)
                        curveToRelative(0f, -1.81f, 0.89f, -3.42f, 2.26f, -4.4f)
                        curveTo(12.92f, 3.04f, 12.46f, 3.0f, 12.0f, 3.0f)
                        lineTo(12.0f, 3.0f)
                        close()
                    }
                }
                return _darkMode!!
            }

        private var _darkMode: ImageVector? = null

        val DeleteOutline: ImageVector
            get() {
                _deleteOutline?.let { return it }
                _deleteOutline = kanjiIcon(name = "Outlined.DeleteOutline") {
                    kanjiPath {
                        moveTo(6.0f, 19.0f)
                        curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                        horizontalLineToRelative(8.0f)
                        curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                        lineTo(18.0f, 7.0f)
                        lineTo(6.0f, 7.0f)
                        verticalLineToRelative(12.0f)
                        close()
                        moveTo(8.0f, 9.0f)
                        horizontalLineToRelative(8.0f)
                        verticalLineToRelative(10.0f)
                        lineTo(8.0f, 19.0f)
                        lineTo(8.0f, 9.0f)
                        close()
                        moveTo(15.5f, 4.0f)
                        lineToRelative(-1.0f, -1.0f)
                        horizontalLineToRelative(-5.0f)
                        lineToRelative(-1.0f, 1f)
                        lineTo(5.0f, 4.0f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(14.0f)
                        lineTo(19.0f, 4.0f)
                        horizontalLineToRelative(-3.5f)
                        close()
                    }
                }
                return _deleteOutline!!
            }

        private var _deleteOutline: ImageVector? = null

        val Draw: ImageVector
            get() {
                _draw?.let { return it }
                _draw = kanjiIcon(name = "Outlined.Draw") {
                    kanjiPath {
                        moveTo(18.85f, 10.39f)
                        lineToRelative(1.06f, -1.06f)
                        curveToRelative(0.78f, -0.78f, 0.78f, -2.05f, 0f, -2.83f)
                        lineTo(18.5f, 5.09f)
                        curveToRelative(-0.78f, -0.78f, -2.05f, -0.78f, -2.83f, 0f)
                        lineToRelative(-1.06f, 1.06f)
                        lineTo(18.85f, 10.39f)
                        close()
                        moveTo(14.61f, 11.81f)
                        lineTo(7.41f, 19.0f)
                        horizontalLineTo(6.0f)
                        verticalLineToRelative(-1.41f)
                        lineToRelative(7.19f, -7.19f)
                        lineTo(14.61f, 11.81f)
                        close()
                        moveTo(13.19f, 7.56f)
                        lineTo(4.0f, 16.76f)
                        verticalLineTo(21.0f)
                        horizontalLineToRelative(4.24f)
                        lineToRelative(9.19f, -9.19f)
                        lineTo(13.19f, 7.56f)
                        lineTo(13.19f, 7.56f)
                        close()
                        moveTo(19.0f, 17.5f)
                        curveToRelative(0f, 2.19f, -2.54f, 3.5f, -5.0f, 3.5f)
                        curveToRelative(-0.55f, 0f, -1.0f, -0.45f, -1.0f, -1.0f)
                        reflectiveCurveToRelative(0.45f, -1.0f, 1f, -1.0f)
                        curveToRelative(1.54f, 0f, 3.0f, -0.73f, 3.0f, -1.5f)
                        curveToRelative(0f, -0.47f, -0.48f, -0.87f, -1.23f, -1.2f)
                        lineToRelative(1.48f, -1.48f)
                        curveTo(18.32f, 15.45f, 19.0f, 16.29f, 19.0f, 17.5f)
                        close()
                        moveTo(4.58f, 13.35f)
                        curveTo(3.61f, 12.79f, 3.0f, 12.06f, 3.0f, 11.0f)
                        curveToRelative(0f, -1.8f, 1.89f, -2.63f, 3.56f, -3.36f)
                        curveTo(7.59f, 7.18f, 9.0f, 6.56f, 9.0f, 6.0f)
                        curveToRelative(0f, -0.41f, -0.78f, -1.0f, -2.0f, -1.0f)
                        curveTo(5.74f, 5.0f, 5.2f, 5.61f, 5.17f, 5.64f)
                        curveTo(4.82f, 6.05f, 4.19f, 6.1f, 3.77f, 5.76f)
                        curveTo(3.36f, 5.42f, 3.28f, 4.81f, 3.62f, 4.38f)
                        curveTo(3.73f, 4.24f, 4.76f, 3.0f, 7.0f, 3.0f)
                        curveToRelative(2.24f, 0f, 4.0f, 1.32f, 4.0f, 3.0f)
                        curveToRelative(0f, 1.87f, -1.93f, 2.72f, -3.64f, 3.47f)
                        curveTo(6.42f, 9.88f, 5.0f, 10.5f, 5.0f, 11.0f)
                        curveToRelative(0f, 0.31f, 0.43f, 0.6f, 1.07f, 0.86f)
                        lineTo(4.58f, 13.35f)
                        close()
                    }
                }
                return _draw!!
            }

        private var _draw: ImageVector? = null

        val ErrorOutline: ImageVector
            get() {
                _errorOutline?.let { return it }
                _errorOutline = kanjiIcon(name = "Outlined.ErrorOutline") {
                    kanjiPath {
                        moveTo(11.0f, 15.0f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(-2.0f)
                        close()
                        moveTo(11.0f, 7.0f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(6.0f)
                        horizontalLineToRelative(-2.0f)
                        lineTo(11.0f, 7.0f)
                        close()
                        moveTo(11.99f, 2f)
                        curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12.0f)
                        reflectiveCurveToRelative(4.47f, 10.0f, 9.99f, 10.0f)
                        curveTo(17.52f, 22.0f, 22.0f, 17.52f, 22.0f, 12.0f)
                        reflectiveCurveTo(17.52f, 2f, 11.99f, 2f)
                        close()
                        moveTo(12.0f, 20.0f)
                        curveToRelative(-4.42f, 0f, -8.0f, -3.58f, -8.0f, -8.0f)
                        reflectiveCurveToRelative(3.58f, -8.0f, 8.0f, -8.0f)
                        reflectiveCurveToRelative(8.0f, 3.58f, 8.0f, 8.0f)
                        reflectiveCurveToRelative(-3.58f, 8.0f, -8.0f, 8.0f)
                        close()
                    }
                }
                return _errorOutline!!
            }

        private var _errorOutline: ImageVector? = null

        val ExpandLess: ImageVector
            get() {
                _expandLess?.let { return it }
                _expandLess = kanjiIcon(name = "Outlined.ExpandLess") {
                    kanjiPath {
                        moveTo(12.0f, 8.0f)
                        lineToRelative(-6.0f, 6.0f)
                        lineToRelative(1.41f, 1.41f)
                        lineTo(12.0f, 10.83f)
                        lineToRelative(4.59f, 4.58f)
                        lineTo(18.0f, 14.0f)
                        lineToRelative(-6.0f, -6.0f)
                        close()
                    }
                }
                return _expandLess!!
            }

        private var _expandLess: ImageVector? = null

        val ExpandMore: ImageVector
            get() {
                _expandMore?.let { return it }
                _expandMore = kanjiIcon(name = "Outlined.ExpandMore") {
                    kanjiPath {
                        moveTo(16.59f, 8.59f)
                        lineTo(12.0f, 13.17f)
                        lineTo(7.41f, 8.59f)
                        lineTo(6.0f, 10.0f)
                        lineToRelative(6.0f, 6.0f)
                        lineToRelative(6.0f, -6.0f)
                        lineToRelative(-1.41f, -1.41f)
                        close()
                    }
                }
                return _expandMore!!
            }

        private var _expandMore: ImageVector? = null

        val Extension: ImageVector
            get() {
                _extension?.let { return it }
                _extension = kanjiIcon(name = "Outlined.Extension") {
                    kanjiPath {
                        moveTo(10.5f, 4.5f)
                        curveToRelative(0.28f, 0f, 0.5f, 0.22f, 0.5f, 0.5f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(6.0f)
                        verticalLineToRelative(6.0f)
                        horizontalLineToRelative(2f)
                        curveToRelative(0.28f, 0f, 0.5f, 0.22f, 0.5f, 0.5f)
                        reflectiveCurveToRelative(-0.22f, 0.5f, -0.5f, 0.5f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(6.0f)
                        horizontalLineToRelative(-2.12f)
                        curveToRelative(-0.68f, -1.75f, -2.39f, -3.0f, -4.38f, -3.0f)
                        reflectiveCurveToRelative(-3.7f, 1.25f, -4.38f, 3.0f)
                        horizontalLineTo(4.0f)
                        verticalLineToRelative(-2.12f)
                        curveToRelative(1.75f, -0.68f, 3.0f, -2.39f, 3.0f, -4.38f)
                        curveToRelative(0f, -1.99f, -1.24f, -3.7f, -2.99f, -4.38f)
                        lineTo(4.0f, 7.0f)
                        horizontalLineToRelative(6.0f)
                        verticalLineTo(5.0f)
                        curveToRelative(0f, -0.28f, 0.22f, -0.5f, 0.5f, -0.5f)
                        moveToRelative(0f, -2.0f)
                        curveTo(9.12f, 2.5f, 8.0f, 3.62f, 8.0f, 5.0f)
                        horizontalLineTo(4.0f)
                        curveToRelative(-1.1f, 0f, -1.99f, 0.9f, -1.99f, 2f)
                        verticalLineToRelative(3.8f)
                        horizontalLineToRelative(0.29f)
                        curveToRelative(1.49f, 0f, 2.7f, 1.21f, 2.7f, 2.7f)
                        reflectiveCurveToRelative(-1.21f, 2.7f, -2.7f, 2.7f)
                        horizontalLineTo(2f)
                        verticalLineTo(20.0f)
                        curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                        horizontalLineToRelative(3.8f)
                        verticalLineToRelative(-0.3f)
                        curveToRelative(0f, -1.49f, 1.21f, -2.7f, 2.7f, -2.7f)
                        reflectiveCurveToRelative(2.7f, 1.21f, 2.7f, 2.7f)
                        verticalLineToRelative(0.3f)
                        horizontalLineTo(17.0f)
                        curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                        verticalLineToRelative(-4.0f)
                        curveToRelative(1.38f, 0f, 2.5f, -1.12f, 2.5f, -2.5f)
                        reflectiveCurveTo(20.38f, 11.0f, 19.0f, 11.0f)
                        verticalLineTo(7.0f)
                        curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                        horizontalLineToRelative(-4.0f)
                        curveToRelative(0f, -1.38f, -1.12f, -2.5f, -2.5f, -2.5f)
                        close()
                    }
                }
                return _extension!!
            }

        private var _extension: ImageVector? = null

        val Gesture: ImageVector
            get() {
                _gesture?.let { return it }
                _gesture = kanjiIcon(name = "Outlined.Gesture") {
                    kanjiPath {
                        moveTo(4.59f, 6.89f)
                        curveToRelative(0.7f, -0.71f, 1.4f, -1.35f, 1.71f, -1.22f)
                        curveToRelative(0.5f, 0.2f, 0f, 1.03f, -0.3f, 1.52f)
                        curveToRelative(-0.25f, 0.42f, -2.86f, 3.89f, -2.86f, 6.31f)
                        curveToRelative(0f, 1.28f, 0.48f, 2.34f, 1.34f, 2.98f)
                        curveToRelative(0.75f, 0.56f, 1.74f, 0.73f, 2.64f, 0.46f)
                        curveToRelative(1.07f, -0.31f, 1.95f, -1.4f, 3.06f, -2.77f)
                        curveToRelative(1.21f, -1.49f, 2.83f, -3.44f, 4.08f, -3.44f)
                        curveToRelative(1.63f, 0f, 1.65f, 1.01f, 1.76f, 1.79f)
                        curveToRelative(-3.78f, 0.64f, -5.38f, 3.67f, -5.38f, 5.37f)
                        curveToRelative(0f, 1.7f, 1.44f, 3.09f, 3.21f, 3.09f)
                        curveToRelative(1.63f, 0f, 4.29f, -1.33f, 4.69f, -6.1f)
                        lineTo(21.0f, 14.88f)
                        verticalLineToRelative(-2.5f)
                        horizontalLineToRelative(-2.47f)
                        curveToRelative(-0.15f, -1.65f, -1.09f, -4.2f, -4.03f, -4.2f)
                        curveToRelative(-2.25f, 0f, -4.18f, 1.91f, -4.94f, 2.84f)
                        curveToRelative(-0.58f, 0.73f, -2.06f, 2.48f, -2.29f, 2.72f)
                        curveToRelative(-0.25f, 0.3f, -0.68f, 0.84f, -1.11f, 0.84f)
                        curveToRelative(-0.45f, 0f, -0.72f, -0.83f, -0.36f, -1.92f)
                        curveToRelative(0.35f, -1.09f, 1.4f, -2.86f, 1.85f, -3.52f)
                        curveToRelative(0.78f, -1.14f, 1.3f, -1.92f, 1.3f, -3.28f)
                        curveTo(8.95f, 3.69f, 7.31f, 3.0f, 6.44f, 3.0f)
                        curveTo(5.12f, 3.0f, 3.97f, 4.0f, 3.72f, 4.25f)
                        curveToRelative(-0.36f, 0.36f, -0.66f, 0.66f, -0.88f, 0.93f)
                        lineToRelative(1.75f, 1.71f)
                        close()
                        moveTo(13.88f, 18.55f)
                        curveToRelative(-0.31f, 0f, -0.74f, -0.26f, -0.74f, -0.72f)
                        curveToRelative(0f, -0.6f, 0.73f, -2.2f, 2.87f, -2.76f)
                        curveToRelative(-0.3f, 2.69f, -1.43f, 3.48f, -2.13f, 3.48f)
                        close()
                    }
                }
                return _gesture!!
            }

        private var _gesture: ImageVector? = null

        val History: ImageVector
            get() {
                _history?.let { return it }
                _history = kanjiIcon(name = "Outlined.History") {
                    kanjiPath {
                        moveTo(13.0f, 3.0f)
                        curveToRelative(-4.97f, 0f, -9.0f, 4.03f, -9.0f, 9.0f)
                        lineTo(1f, 12.0f)
                        lineToRelative(3.89f, 3.89f)
                        lineToRelative(0.07f, 0.14f)
                        lineTo(9.0f, 12.0f)
                        lineTo(6.0f, 12.0f)
                        curveToRelative(0f, -3.87f, 3.13f, -7.0f, 7.0f, -7.0f)
                        reflectiveCurveToRelative(7.0f, 3.13f, 7.0f, 7.0f)
                        reflectiveCurveToRelative(-3.13f, 7.0f, -7.0f, 7.0f)
                        curveToRelative(-1.93f, 0f, -3.68f, -0.79f, -4.94f, -2.06f)
                        lineToRelative(-1.42f, 1.42f)
                        curveTo(8.27f, 19.99f, 10.51f, 21.0f, 13.0f, 21.0f)
                        curveToRelative(4.97f, 0f, 9.0f, -4.03f, 9.0f, -9.0f)
                        reflectiveCurveToRelative(-4.03f, -9.0f, -9.0f, -9.0f)
                        close()
                        moveTo(12.0f, 8.0f)
                        verticalLineToRelative(5.0f)
                        lineToRelative(4.25f, 2.52f)
                        lineToRelative(0.77f, -1.28f)
                        lineToRelative(-3.52f, -2.09f)
                        lineTo(13.5f, 8.0f)
                        close()
                    }
                }
                return _history!!
            }

        private var _history: ImageVector? = null

        val Language: ImageVector
            get() {
                _language?.let { return it }
                _language = kanjiIcon(name = "Outlined.Language") {
                    kanjiPath {
                        moveTo(11.99f, 2f)
                        curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12.0f)
                        reflectiveCurveToRelative(4.47f, 10.0f, 9.99f, 10.0f)
                        curveTo(17.52f, 22.0f, 22.0f, 17.52f, 22.0f, 12.0f)
                        reflectiveCurveTo(17.52f, 2f, 11.99f, 2f)
                        close()
                        moveTo(18.92f, 8.0f)
                        horizontalLineToRelative(-2.95f)
                        curveToRelative(-0.32f, -1.25f, -0.78f, -2.45f, -1.38f, -3.56f)
                        curveToRelative(1.84f, 0.63f, 3.37f, 1.91f, 4.33f, 3.56f)
                        close()
                        moveTo(12.0f, 4.04f)
                        curveToRelative(0.83f, 1.2f, 1.48f, 2.53f, 1.91f, 3.96f)
                        horizontalLineToRelative(-3.82f)
                        curveToRelative(0.43f, -1.43f, 1.08f, -2.76f, 1.91f, -3.96f)
                        close()
                        moveTo(4.26f, 14.0f)
                        curveTo(4.1f, 13.36f, 4.0f, 12.69f, 4.0f, 12.0f)
                        reflectiveCurveToRelative(0.1f, -1.36f, 0.26f, -2.0f)
                        horizontalLineToRelative(3.38f)
                        curveToRelative(-0.08f, 0.66f, -0.14f, 1.32f, -0.14f, 2f)
                        reflectiveCurveToRelative(0.06f, 1.34f, 0.14f, 2f)
                        lineTo(4.26f, 14.0f)
                        close()
                        moveTo(5.08f, 16.0f)
                        horizontalLineToRelative(2.95f)
                        curveToRelative(0.32f, 1.25f, 0.78f, 2.45f, 1.38f, 3.56f)
                        curveToRelative(-1.84f, -0.63f, -3.37f, -1.9f, -4.33f, -3.56f)
                        close()
                        moveTo(8.03f, 8.0f)
                        lineTo(5.08f, 8.0f)
                        curveToRelative(0.96f, -1.66f, 2.49f, -2.93f, 4.33f, -3.56f)
                        curveTo(8.81f, 5.55f, 8.35f, 6.75f, 8.03f, 8.0f)
                        close()
                        moveTo(12.0f, 19.96f)
                        curveToRelative(-0.83f, -1.2f, -1.48f, -2.53f, -1.91f, -3.96f)
                        horizontalLineToRelative(3.82f)
                        curveToRelative(-0.43f, 1.43f, -1.08f, 2.76f, -1.91f, 3.96f)
                        close()
                        moveTo(14.34f, 14.0f)
                        lineTo(9.66f, 14.0f)
                        curveToRelative(-0.09f, -0.66f, -0.16f, -1.32f, -0.16f, -2.0f)
                        reflectiveCurveToRelative(0.07f, -1.35f, 0.16f, -2.0f)
                        horizontalLineToRelative(4.68f)
                        curveToRelative(0.09f, 0.65f, 0.16f, 1.32f, 0.16f, 2f)
                        reflectiveCurveToRelative(-0.07f, 1.34f, -0.16f, 2f)
                        close()
                        moveTo(14.59f, 19.56f)
                        curveToRelative(0.6f, -1.11f, 1.06f, -2.31f, 1.38f, -3.56f)
                        horizontalLineToRelative(2.95f)
                        curveToRelative(-0.96f, 1.65f, -2.49f, 2.93f, -4.33f, 3.56f)
                        close()
                        moveTo(16.36f, 14.0f)
                        curveToRelative(0.08f, -0.66f, 0.14f, -1.32f, 0.14f, -2.0f)
                        reflectiveCurveToRelative(-0.06f, -1.34f, -0.14f, -2.0f)
                        horizontalLineToRelative(3.38f)
                        curveToRelative(0.16f, 0.64f, 0.26f, 1.31f, 0.26f, 2f)
                        reflectiveCurveToRelative(-0.1f, 1.36f, -0.26f, 2f)
                        horizontalLineToRelative(-3.38f)
                        close()
                    }
                }
                return _language!!
            }

        private var _language: ImageVector? = null

        val LocalFireDepartment: ImageVector
            get() {
                _localFireDepartment?.let { return it }
                _localFireDepartment = kanjiIcon(name = "Outlined.LocalFireDepartment") {
                    kanjiPath {
                        moveTo(16.0f, 6.0f)
                        lineToRelative(-0.44f, 0.55f)
                        curveToRelative(-0.42f, 0.52f, -0.98f, 0.75f, -1.54f, 0.75f)
                        curveTo(13.0f, 7.3f, 12.0f, 6.52f, 12.0f, 5.3f)
                        verticalLineTo(2f)
                        curveToRelative(0f, 0f, -8.0f, 4.0f, -8.0f, 11.0f)
                        curveToRelative(0f, 4.42f, 3.58f, 8.0f, 8.0f, 8.0f)
                        reflectiveCurveToRelative(8.0f, -3.58f, 8.0f, -8.0f)
                        curveTo(20.0f, 10.04f, 18.39f, 7.38f, 16.0f, 6.0f)
                        close()
                        moveTo(12.0f, 19.0f)
                        curveToRelative(-1.1f, 0f, -2.0f, -0.87f, -2.0f, -1.94f)
                        curveToRelative(0f, -0.51f, 0.2f, -0.99f, 0.58f, -1.36f)
                        lineToRelative(1.42f, -1.4f)
                        lineToRelative(1.43f, 1.4f)
                        curveTo(13.8f, 16.07f, 14.0f, 16.55f, 14.0f, 17.06f)
                        curveTo(14.0f, 18.13f, 13.1f, 19.0f, 12.0f, 19.0f)
                        close()
                        moveTo(15.96f, 17.5f)
                        lineTo(15.96f, 17.5f)
                        curveToRelative(0.04f, -0.36f, 0.22f, -1.89f, -1.13f, -3.22f)
                        lineToRelative(0f, 0f)
                        lineTo(12.0f, 11.5f)
                        lineToRelative(-2.83f, 2.78f)
                        lineToRelative(0f, 0f)
                        curveToRelative(-1.36f, 1.34f, -1.17f, 2.88f, -1.13f, 3.22f)
                        curveTo(6.79f, 16.4f, 6.0f, 14.79f, 6.0f, 13.0f)
                        curveToRelative(0f, -3.16f, 2.13f, -5.65f, 4.03f, -7.25f)
                        curveToRelative(0.23f, 1.99f, 1.93f, 3.55f, 3.99f, 3.55f)
                        curveToRelative(0.78f, 0f, 1.54f, -0.23f, 2.18f, -0.66f)
                        curveTo(17.34f, 9.78f, 18.0f, 11.35f, 18.0f, 13.0f)
                        curveTo(18.0f, 14.79f, 17.21f, 16.4f, 15.96f, 17.5f)
                        close()
                    }
                }
                return _localFireDepartment!!
            }

        private var _localFireDepartment: ImageVector? = null

        val LocalOffer: ImageVector
            get() {
                _localOffer?.let { return it }
                _localOffer = kanjiIcon(name = "Outlined.LocalOffer") {
                    kanjiPath {
                        moveTo(21.41f, 11.58f)
                        lineToRelative(-9.0f, -9.0f)
                        curveTo(12.05f, 2.22f, 11.55f, 2f, 11.0f, 2f)
                        horizontalLineTo(4.0f)
                        curveToRelative(-1.1f, 0f, -2.0f, 0.9f, -2.0f, 2f)
                        verticalLineToRelative(7.0f)
                        curveToRelative(0f, 0.55f, 0.22f, 1.05f, 0.59f, 1.42f)
                        lineToRelative(9.0f, 9.0f)
                        curveToRelative(0.36f, 0.36f, 0.86f, 0.58f, 1.41f, 0.58f)
                        reflectiveCurveToRelative(1.05f, -0.22f, 1.41f, -0.59f)
                        lineToRelative(7.0f, -7.0f)
                        curveToRelative(0.37f, -0.36f, 0.59f, -0.86f, 0.59f, -1.41f)
                        reflectiveCurveToRelative(-0.23f, -1.06f, -0.59f, -1.42f)
                        close()
                        moveTo(13.0f, 20.01f)
                        lineTo(4.0f, 11.0f)
                        verticalLineTo(4.0f)
                        horizontalLineToRelative(7.0f)
                        verticalLineToRelative(-0.01f)
                        lineToRelative(9.0f, 9.0f)
                        lineToRelative(-7.0f, 7.02f)
                        close()
                    }
                    kanjiPath {
                        moveTo(6.5f, 6.5f)
                        moveToRelative(-1.5f, 0f)
                        arcToRelative(1.5f, 1.5f, 0f, true, true, 3.0f, 0f)
                        arcToRelative(1.5f, 1.5f, 0f, true, true, -3.0f, 0f)
                    }
                }
                return _localOffer!!
            }

        private var _localOffer: ImageVector? = null

        val Pause: ImageVector
            get() {
                _pause?.let { return it }
                _pause = kanjiIcon(name = "Outlined.Pause") {
                    kanjiPath {
                        moveTo(6.0f, 19.0f)
                        horizontalLineToRelative(4.0f)
                        lineTo(10.0f, 5.0f)
                        lineTo(6.0f, 5.0f)
                        verticalLineToRelative(14.0f)
                        close()
                        moveTo(14.0f, 5.0f)
                        verticalLineToRelative(14.0f)
                        horizontalLineToRelative(4.0f)
                        lineTo(18.0f, 5.0f)
                        horizontalLineToRelative(-4.0f)
                        close()
                    }
                }
                return _pause!!
            }

        private var _pause: ImageVector? = null

        val PauseCircle: ImageVector
            get() {
                _pauseCircle?.let { return it }
                _pauseCircle = kanjiIcon(name = "Outlined.PauseCircle") {
                    kanjiPath {
                        moveTo(9.0f, 16.0f)
                        horizontalLineToRelative(2f)
                        verticalLineTo(8.0f)
                        horizontalLineTo(9.0f)
                        verticalLineTo(16.0f)
                        close()
                        moveTo(12.0f, 2f)
                        curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12.0f)
                        reflectiveCurveToRelative(4.48f, 10.0f, 10.0f, 10.0f)
                        reflectiveCurveToRelative(10.0f, -4.48f, 10.0f, -10.0f)
                        reflectiveCurveTo(17.52f, 2f, 12.0f, 2f)
                        close()
                        moveTo(12.0f, 20.0f)
                        curveToRelative(-4.41f, 0f, -8.0f, -3.59f, -8.0f, -8.0f)
                        reflectiveCurveToRelative(3.59f, -8.0f, 8.0f, -8.0f)
                        reflectiveCurveToRelative(8.0f, 3.59f, 8.0f, 8.0f)
                        reflectiveCurveTo(16.41f, 20.0f, 12.0f, 20.0f)
                        close()
                        moveTo(13.0f, 16.0f)
                        horizontalLineToRelative(2f)
                        verticalLineTo(8.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineTo(16.0f)
                        close()
                    }
                }
                return _pauseCircle!!
            }

        private var _pauseCircle: ImageVector? = null

        val Quiz: ImageVector
            get() {
                _quiz?.let { return it }
                _quiz = kanjiIcon(name = "Outlined.Quiz") {
                    kanjiPath {
                        moveTo(4.0f, 6.0f)
                        horizontalLineTo(2f)
                        verticalLineToRelative(14.0f)
                        curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                        horizontalLineToRelative(14.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineTo(4.0f)
                        verticalLineTo(6.0f)
                        close()
                        moveTo(20.0f, 2f)
                        horizontalLineTo(8.0f)
                        curveTo(6.9f, 2f, 6.0f, 2.9f, 6.0f, 4.0f)
                        verticalLineToRelative(12.0f)
                        curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                        horizontalLineToRelative(12.0f)
                        curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                        verticalLineTo(4.0f)
                        curveTo(22.0f, 2.9f, 21.1f, 2f, 20.0f, 2f)
                        close()
                        moveTo(20.0f, 16.0f)
                        horizontalLineTo(8.0f)
                        verticalLineTo(4.0f)
                        horizontalLineToRelative(12.0f)
                        verticalLineTo(16.0f)
                        close()
                        moveTo(13.51f, 10.16f)
                        curveToRelative(0.41f, -0.73f, 1.18f, -1.16f, 1.63f, -1.8f)
                        curveToRelative(0.48f, -0.68f, 0.21f, -1.94f, -1.14f, -1.94f)
                        curveToRelative(-0.88f, 0f, -1.32f, 0.67f, -1.5f, 1.23f)
                        lineToRelative(-1.37f, -0.57f)
                        curveTo(11.51f, 5.96f, 12.52f, 5.0f, 13.99f, 5.0f)
                        curveToRelative(1.23f, 0f, 2.08f, 0.56f, 2.51f, 1.26f)
                        curveToRelative(0.37f, 0.6f, 0.58f, 1.73f, 0.01f, 2.57f)
                        curveToRelative(-0.63f, 0.93f, -1.23f, 1.21f, -1.56f, 1.81f)
                        curveToRelative(-0.13f, 0.24f, -0.18f, 0.4f, -0.18f, 1.18f)
                        horizontalLineToRelative(-1.52f)
                        curveTo(13.26f, 11.41f, 13.19f, 10.74f, 13.51f, 10.16f)
                        close()
                        moveTo(12.95f, 13.95f)
                        curveToRelative(0f, -0.59f, 0.47f, -1.04f, 1.05f, -1.04f)
                        curveToRelative(0.59f, 0f, 1.04f, 0.45f, 1.04f, 1.04f)
                        curveToRelative(0f, 0.58f, -0.44f, 1.05f, -1.04f, 1.05f)
                        curveTo(13.42f, 15.0f, 12.95f, 14.53f, 12.95f, 13.95f)
                        close()
                    }
                }
                return _quiz!!
            }

        private var _quiz: ImageVector? = null

        val Schedule: ImageVector
            get() {
                _schedule?.let { return it }
                _schedule = kanjiIcon(name = "Outlined.Schedule") {
                    kanjiPath {
                        moveTo(11.99f, 2f)
                        curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12.0f)
                        reflectiveCurveToRelative(4.47f, 10.0f, 9.99f, 10.0f)
                        curveTo(17.52f, 22.0f, 22.0f, 17.52f, 22.0f, 12.0f)
                        reflectiveCurveTo(17.52f, 2f, 11.99f, 2f)
                        close()
                        moveTo(12.0f, 20.0f)
                        curveToRelative(-4.42f, 0f, -8.0f, -3.58f, -8.0f, -8.0f)
                        reflectiveCurveToRelative(3.58f, -8.0f, 8.0f, -8.0f)
                        reflectiveCurveToRelative(8.0f, 3.58f, 8.0f, 8.0f)
                        reflectiveCurveToRelative(-3.58f, 8.0f, -8.0f, 8.0f)
                        close()
                        moveTo(12.5f, 7.0f)
                        lineTo(11.0f, 7.0f)
                        verticalLineToRelative(6.0f)
                        lineToRelative(5.25f, 3.15f)
                        lineToRelative(0.75f, -1.23f)
                        lineToRelative(-4.5f, -2.67f)
                        close()
                    }
                }
                return _schedule!!
            }

        private var _schedule: ImageVector? = null

        val School: ImageVector
            get() {
                _school?.let { return it }
                _school = kanjiIcon(name = "Outlined.School") {
                    kanjiPath {
                        moveTo(12.0f, 3.0f)
                        lineTo(1f, 9.0f)
                        lineToRelative(4.0f, 2.18f)
                        verticalLineToRelative(6.0f)
                        lineTo(12.0f, 21.0f)
                        lineToRelative(7.0f, -3.82f)
                        verticalLineToRelative(-6.0f)
                        lineToRelative(2f, -1.09f)
                        lineTo(21.0f, 17.0f)
                        horizontalLineToRelative(2f)
                        lineTo(23.0f, 9.0f)
                        lineTo(12.0f, 3.0f)
                        close()
                        moveTo(18.82f, 9.0f)
                        lineTo(12.0f, 12.72f)
                        lineTo(5.18f, 9.0f)
                        lineTo(12.0f, 5.28f)
                        lineTo(18.82f, 9.0f)
                        close()
                        moveTo(17.0f, 15.99f)
                        lineToRelative(-5.0f, 2.73f)
                        lineToRelative(-5.0f, -2.73f)
                        verticalLineToRelative(-3.72f)
                        lineTo(12.0f, 15.0f)
                        lineToRelative(5.0f, -2.73f)
                        verticalLineToRelative(3.72f)
                        close()
                    }
                }
                return _school!!
            }

        private var _school: ImageVector? = null

        val SearchOff: ImageVector
            get() {
                _searchOff?.let { return it }
                _searchOff = kanjiIcon(name = "Outlined.SearchOff") {
                    kanjiPath {
                        moveTo(15.5f, 14.0f)
                        horizontalLineToRelative(-0.79f)
                        lineToRelative(-0.28f, -0.27f)
                        curveTo(15.41f, 12.59f, 16.0f, 11.11f, 16.0f, 9.5f)
                        curveTo(16.0f, 5.91f, 13.09f, 3.0f, 9.5f, 3.0f)
                        curveTo(6.08f, 3.0f, 3.28f, 5.64f, 3.03f, 9.0f)
                        horizontalLineToRelative(2.02f)
                        curveTo(5.3f, 6.75f, 7.18f, 5.0f, 9.5f, 5.0f)
                        curveTo(11.99f, 5.0f, 14.0f, 7.01f, 14.0f, 9.5f)
                        reflectiveCurveTo(11.99f, 14.0f, 9.5f, 14.0f)
                        curveToRelative(-0.17f, 0f, -0.33f, -0.03f, -0.5f, -0.05f)
                        verticalLineToRelative(2.02f)
                        curveTo(9.17f, 15.99f, 9.33f, 16.0f, 9.5f, 16.0f)
                        curveToRelative(1.61f, 0f, 3.09f, -0.59f, 4.23f, -1.57f)
                        lineTo(14.0f, 14.71f)
                        verticalLineToRelative(0.79f)
                        lineToRelative(5.0f, 4.99f)
                        lineTo(20.49f, 19.0f)
                        lineTo(15.5f, 14.0f)
                        close()
                    }
                    kanjiPath {
                        moveTo(6.47f, 10.82f)
                        lineToRelative(-2.47f, 2.47f)
                        lineToRelative(-2.47f, -2.47f)
                        lineToRelative(-0.71f, 0.71f)
                        lineToRelative(2.47f, 2.47f)
                        lineToRelative(-2.47f, 2.47f)
                        lineToRelative(0.71f, 0.71f)
                        lineToRelative(2.47f, -2.47f)
                        lineToRelative(2.47f, 2.47f)
                        lineToRelative(0.71f, -0.71f)
                        lineToRelative(-2.47f, -2.47f)
                        lineToRelative(2.47f, -2.47f)
                        close()
                    }
                }
                return _searchOff!!
            }

        private var _searchOff: ImageVector? = null

        val SkipNext: ImageVector
            get() {
                _skipNext?.let { return it }
                _skipNext = kanjiIcon(name = "Outlined.SkipNext") {
                    kanjiPath {
                        moveTo(6.0f, 18.0f)
                        lineToRelative(8.5f, -6.0f)
                        lineTo(6.0f, 6.0f)
                        verticalLineToRelative(12.0f)
                        close()
                        moveTo(8.0f, 9.86f)
                        lineTo(11.03f, 12.0f)
                        lineTo(8.0f, 14.14f)
                        lineTo(8.0f, 9.86f)
                        close()
                        moveTo(16.0f, 6.0f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(12.0f)
                        horizontalLineToRelative(-2.0f)
                        close()
                    }
                }
                return _skipNext!!
            }

        private var _skipNext: ImageVector? = null

        val SkipPrevious: ImageVector
            get() {
                _skipPrevious?.let { return it }
                _skipPrevious = kanjiIcon(name = "Outlined.SkipPrevious") {
                    kanjiPath {
                        moveTo(6.0f, 6.0f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(12.0f)
                        lineTo(6.0f, 18.0f)
                        close()
                        moveTo(9.5f, 12.0f)
                        lineToRelative(8.5f, 6.0f)
                        lineTo(18.0f, 6.0f)
                        lineToRelative(-8.5f, 6.0f)
                        close()
                        moveTo(16.0f, 14.14f)
                        lineTo(12.97f, 12.0f)
                        lineTo(16.0f, 9.86f)
                        verticalLineToRelative(4.28f)
                        close()
                    }
                }
                return _skipPrevious!!
            }

        private var _skipPrevious: ImageVector? = null

        val Stop: ImageVector
            get() {
                _stop?.let { return it }
                _stop = kanjiIcon(name = "Outlined.Stop") {
                    kanjiPath {
                        moveTo(16.0f, 8.0f)
                        verticalLineToRelative(8.0f)
                        horizontalLineTo(8.0f)
                        verticalLineTo(8.0f)
                        horizontalLineToRelative(8.0f)
                        moveToRelative(2f, -2.0f)
                        horizontalLineTo(6.0f)
                        verticalLineToRelative(12.0f)
                        horizontalLineToRelative(12.0f)
                        verticalLineTo(6.0f)
                        close()
                    }
                }
                return _stop!!
            }

        private var _stop: ImageVector? = null

        val SwapHoriz: ImageVector
            get() {
                _swapHoriz?.let { return it }
                _swapHoriz = kanjiIcon(name = "Outlined.SwapHoriz") {
                    kanjiPath {
                        moveTo(6.99f, 11.0f)
                        lineTo(3.0f, 15.0f)
                        lineToRelative(3.99f, 4.0f)
                        verticalLineToRelative(-3.0f)
                        horizontalLineTo(14.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineTo(6.99f)
                        verticalLineToRelative(-3.0f)
                        close()
                        moveTo(21.0f, 9.0f)
                        lineToRelative(-3.99f, -4.0f)
                        verticalLineToRelative(3.0f)
                        horizontalLineTo(10.0f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(7.01f)
                        verticalLineToRelative(3.0f)
                        lineTo(21.0f, 9.0f)
                        close()
                    }
                }
                return _swapHoriz!!
            }

        private var _swapHoriz: ImageVector? = null

        val SwapVert: ImageVector
            get() {
                _swapVert?.let { return it }
                _swapVert = kanjiIcon(name = "Outlined.SwapVert") {
                    kanjiPath {
                        moveTo(16.0f, 17.01f)
                        lineTo(16.0f, 10.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(7.01f)
                        horizontalLineToRelative(-3.0f)
                        lineTo(15.0f, 21.0f)
                        lineToRelative(4.0f, -3.99f)
                        horizontalLineToRelative(-3.0f)
                        close()
                        moveTo(9.0f, 3.0f)
                        lineTo(5.0f, 6.99f)
                        horizontalLineToRelative(3.0f)
                        lineTo(8.0f, 14.0f)
                        horizontalLineToRelative(2f)
                        lineTo(10.0f, 6.99f)
                        horizontalLineToRelative(3.0f)
                        lineTo(9.0f, 3.0f)
                        close()
                        moveTo(16.0f, 17.01f)
                        lineTo(16.0f, 10.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(7.01f)
                        horizontalLineToRelative(-3.0f)
                        lineTo(15.0f, 21.0f)
                        lineToRelative(4.0f, -3.99f)
                        horizontalLineToRelative(-3.0f)
                        close()
                        moveTo(9.0f, 3.0f)
                        lineTo(5.0f, 6.99f)
                        horizontalLineToRelative(3.0f)
                        lineTo(8.0f, 14.0f)
                        horizontalLineToRelative(2f)
                        lineTo(10.0f, 6.99f)
                        horizontalLineToRelative(3.0f)
                        lineTo(9.0f, 3.0f)
                        close()
                    }
                }
                return _swapVert!!
            }

        private var _swapVert: ImageVector? = null

        val Visibility: ImageVector
            get() {
                _visibility?.let { return it }
                _visibility = kanjiIcon(name = "Outlined.Visibility") {
                    kanjiPath {
                        moveTo(12.0f, 6.0f)
                        curveToRelative(3.79f, 0f, 7.17f, 2.13f, 8.82f, 5.5f)
                        curveTo(19.17f, 14.87f, 15.79f, 17.0f, 12.0f, 17.0f)
                        reflectiveCurveToRelative(-7.17f, -2.13f, -8.82f, -5.5f)
                        curveTo(4.83f, 8.13f, 8.21f, 6.0f, 12.0f, 6.0f)
                        moveToRelative(0f, -2.0f)
                        curveTo(7.0f, 4.0f, 2.73f, 7.11f, 1f, 11.5f)
                        curveTo(2.73f, 15.89f, 7.0f, 19.0f, 12.0f, 19.0f)
                        reflectiveCurveToRelative(9.27f, -3.11f, 11.0f, -7.5f)
                        curveTo(21.27f, 7.11f, 17.0f, 4.0f, 12.0f, 4.0f)
                        close()
                        moveTo(12.0f, 9.0f)
                        curveToRelative(1.38f, 0f, 2.5f, 1.12f, 2.5f, 2.5f)
                        reflectiveCurveTo(13.38f, 14.0f, 12.0f, 14.0f)
                        reflectiveCurveToRelative(-2.5f, -1.12f, -2.5f, -2.5f)
                        reflectiveCurveTo(10.62f, 9.0f, 12.0f, 9.0f)
                        moveToRelative(0f, -2.0f)
                        curveToRelative(-2.48f, 0f, -4.5f, 2.02f, -4.5f, 4.5f)
                        reflectiveCurveTo(9.52f, 16.0f, 12.0f, 16.0f)
                        reflectiveCurveToRelative(4.5f, -2.02f, 4.5f, -4.5f)
                        reflectiveCurveTo(14.48f, 7.0f, 12.0f, 7.0f)
                        close()
                    }
                }
                return _visibility!!
            }

        private var _visibility: ImageVector? = null

        val VisibilityOff: ImageVector
            get() {
                _visibilityOff?.let { return it }
                _visibilityOff = kanjiIcon(name = "Outlined.VisibilityOff") {
                    kanjiPath {
                        moveTo(12.0f, 6.0f)
                        curveToRelative(3.79f, 0f, 7.17f, 2.13f, 8.82f, 5.5f)
                        curveToRelative(-0.59f, 1.22f, -1.42f, 2.27f, -2.41f, 3.12f)
                        lineToRelative(1.41f, 1.41f)
                        curveToRelative(1.39f, -1.23f, 2.49f, -2.77f, 3.18f, -4.53f)
                        curveTo(21.27f, 7.11f, 17.0f, 4.0f, 12.0f, 4.0f)
                        curveToRelative(-1.27f, 0f, -2.49f, 0.2f, -3.64f, 0.57f)
                        lineToRelative(1.65f, 1.65f)
                        curveTo(10.66f, 6.09f, 11.32f, 6.0f, 12.0f, 6.0f)
                        close()
                        moveTo(10.93f, 7.14f)
                        lineTo(13.0f, 9.21f)
                        curveToRelative(0.57f, 0.25f, 1.03f, 0.71f, 1.28f, 1.28f)
                        lineToRelative(2.07f, 2.07f)
                        curveToRelative(0.08f, -0.34f, 0.14f, -0.7f, 0.14f, -1.07f)
                        curveTo(16.5f, 9.01f, 14.48f, 7.0f, 12.0f, 7.0f)
                        curveToRelative(-0.37f, 0f, -0.72f, 0.05f, -1.07f, 0.14f)
                        close()
                        moveTo(2.01f, 3.87f)
                        lineToRelative(2.68f, 2.68f)
                        curveTo(3.06f, 7.83f, 1.77f, 9.53f, 1f, 11.5f)
                        curveTo(2.73f, 15.89f, 7.0f, 19.0f, 12.0f, 19.0f)
                        curveToRelative(1.52f, 0f, 2.98f, -0.29f, 4.32f, -0.82f)
                        lineToRelative(3.42f, 3.42f)
                        lineToRelative(1.41f, -1.41f)
                        lineTo(3.42f, 2.45f)
                        lineTo(2.01f, 3.87f)
                        close()
                        moveTo(9.51f, 11.37f)
                        lineToRelative(2.61f, 2.61f)
                        curveToRelative(-0.04f, 0.01f, -0.08f, 0.02f, -0.12f, 0.02f)
                        curveToRelative(-1.38f, 0f, -2.5f, -1.12f, -2.5f, -2.5f)
                        curveToRelative(0f, -0.05f, 0.01f, -0.08f, 0.01f, -0.13f)
                        close()
                        moveTo(6.11f, 7.97f)
                        lineToRelative(1.75f, 1.75f)
                        curveToRelative(-0.23f, 0.55f, -0.36f, 1.15f, -0.36f, 1.78f)
                        curveToRelative(0f, 2.48f, 2.02f, 4.5f, 4.5f, 4.5f)
                        curveToRelative(0.63f, 0f, 1.23f, -0.13f, 1.77f, -0.36f)
                        lineToRelative(0.98f, 0.98f)
                        curveToRelative(-0.88f, 0.24f, -1.8f, 0.38f, -2.75f, 0.38f)
                        curveToRelative(-3.79f, 0f, -7.17f, -2.13f, -8.82f, -5.5f)
                        curveToRelative(0.7f, -1.43f, 1.72f, -2.61f, 2.93f, -3.53f)
                        close()
                    }
                }
                return _visibilityOff!!
            }

        private var _visibilityOff: ImageVector? = null

        val WarningAmber: ImageVector
            get() {
                _warningAmber?.let { return it }
                _warningAmber = kanjiIcon(name = "Outlined.WarningAmber") {
                    kanjiPath {
                        moveTo(12.0f, 5.99f)
                        lineTo(19.53f, 19.0f)
                        lineTo(4.47f, 19.0f)
                        lineTo(12.0f, 5.99f)
                        moveTo(12.0f, 2f)
                        lineTo(1f, 21.0f)
                        horizontalLineToRelative(22.0f)
                        lineTo(12.0f, 2f)
                        close()
                        moveTo(13.0f, 16.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-2.0f)
                        close()
                        moveTo(13.0f, 10.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(4.0f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-4.0f)
                        close()
                    }
                }
                return _warningAmber!!
            }

        private var _warningAmber: ImageVector? = null

        val WbSunny: ImageVector
            get() {
                _wbSunny?.let { return it }
                _wbSunny = kanjiIcon(name = "Outlined.WbSunny") {
                    kanjiPath {
                        moveTo(6.76f, 4.84f)
                        lineToRelative(-1.8f, -1.79f)
                        lineToRelative(-1.41f, 1.41f)
                        lineToRelative(1.79f, 1.79f)
                        close()
                        moveTo(1f, 10.5f)
                        horizontalLineToRelative(3.0f)
                        verticalLineToRelative(2f)
                        lineTo(1f, 12.5f)
                        close()
                        moveTo(11.0f, 0.55f)
                        horizontalLineToRelative(2f)
                        lineTo(13.0f, 3.5f)
                        horizontalLineToRelative(-2.0f)
                        close()
                        moveTo(19.04f, 3.045f)
                        lineToRelative(1.408f, 1.407f)
                        lineToRelative(-1.79f, 1.79f)
                        lineToRelative(-1.407f, -1.408f)
                        close()
                        moveTo(17.24f, 18.16f)
                        lineToRelative(1.79f, 1.8f)
                        lineToRelative(1.41f, -1.41f)
                        lineToRelative(-1.8f, -1.79f)
                        close()
                        moveTo(20.0f, 10.5f)
                        horizontalLineToRelative(3.0f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-3.0f)
                        close()
                        moveTo(12.0f, 5.5f)
                        curveToRelative(-3.31f, 0f, -6.0f, 2.69f, -6.0f, 6.0f)
                        reflectiveCurveToRelative(2.69f, 6.0f, 6.0f, 6.0f)
                        reflectiveCurveToRelative(6.0f, -2.69f, 6.0f, -6.0f)
                        reflectiveCurveToRelative(-2.69f, -6.0f, -6.0f, -6.0f)
                        close()
                        moveTo(12.0f, 15.5f)
                        curveToRelative(-2.21f, 0f, -4.0f, -1.79f, -4.0f, -4.0f)
                        reflectiveCurveToRelative(1.79f, -4.0f, 4.0f, -4.0f)
                        reflectiveCurveToRelative(4.0f, 1.79f, 4.0f, 4.0f)
                        reflectiveCurveToRelative(-1.79f, 4.0f, -4.0f, 4.0f)
                        close()
                        moveTo(11.0f, 19.5f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2.95f)
                        horizontalLineToRelative(-2.0f)
                        close()
                        moveTo(3.55f, 18.54f)
                        lineToRelative(1.41f, 1.41f)
                        lineToRelative(1.79f, -1.8f)
                        lineToRelative(-1.41f, -1.41f)
                        close()
                    }
                }
                return _wbSunny!!
            }

        private var _wbSunny: ImageVector? = null

    }
}

private inline fun kanjiIcon(
    name: String,
    autoMirror: Boolean = false,
    block: ImageVector.Builder.() -> ImageVector.Builder,
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
    autoMirror = autoMirror,
).block().build()

private inline fun ImageVector.Builder.kanjiPath(
    pathBuilder: PathBuilder.() -> Unit,
): ImageVector.Builder = path(
    fill = SolidColor(Color.Black),
    fillAlpha = 1f,
    stroke = null,
    strokeAlpha = 1f,
    strokeLineWidth = 1f,
    strokeLineCap = StrokeCap.Butt,
    strokeLineJoin = StrokeJoin.Bevel,
    strokeLineMiter = 1f,
    pathFillType = PathFillType.NonZero,
    pathBuilder = pathBuilder,
)
