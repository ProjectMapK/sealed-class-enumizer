plugins {
    kotlin("jvm")
    id("io.github.projectmapk.sealed-class-enumizer")
}

tasks.register<JavaExec>("runMain") {
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("io.github.projectmapk.sweep.tasfhead.SwSfSiKt")
}
