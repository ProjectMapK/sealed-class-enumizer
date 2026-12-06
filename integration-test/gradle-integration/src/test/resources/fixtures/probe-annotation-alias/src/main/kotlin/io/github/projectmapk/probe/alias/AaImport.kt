package io.github.projectmapk.probe.alias

import io.github.projectmapk.sealedClassEnumizer.Enumize as Ez

// docs/test/ケース04-診断.md DIA-67: import 別名表記の付与は生成へ到達する（Main が entries を観測）
@Ez
sealed interface AaIm {
    data object I1 : AaIm
}
