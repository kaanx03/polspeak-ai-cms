// A library that services use through the local Maven repository.
plugins {
    id("polspeak.java-conventions")
    `java-library`
    `maven-publish`
}

java { withSourcesJar() }

publishing { publications { create<MavenPublication>("library") { from(components["java"]) } } }
