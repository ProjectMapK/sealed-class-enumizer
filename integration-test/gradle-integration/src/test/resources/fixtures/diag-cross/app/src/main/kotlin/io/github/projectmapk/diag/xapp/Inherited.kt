package io.github.projectmapk.diag.xapp

import io.github.projectmapk.diag.xlib.XAbstractLabel
import io.github.projectmapk.diag.xlib.XLabel
import io.github.projectmapk.sealedClassEnumizer.Enumize

@Enumize
sealed interface Inherited {
    object Concrete : Inherited, XLabel

    object Abstract : Inherited, XAbstractLabel
}
