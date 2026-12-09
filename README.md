# Building

Run Gradle with JDK 25. Minecraft 26.3 requires Java 25, so the client toolchain is also JDK 25 (no separate JDK 21 needed once upgraded).

```
./gradlew build
```

or for Windows:

```
.\gradlew build
```

The built JAR is in `build/libs/`.
