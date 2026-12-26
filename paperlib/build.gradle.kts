repositories {
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly(libs.paper.api)
    // LMili unified-scheduling API (compileOnly; provided by LMili at runtime).
    compileOnly("io.github.xucy10:lmili-api:26.2-R0.3")
}
