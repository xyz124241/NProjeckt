Aus 8 Jar-Dateien rekonstruierte Quellcodes (Decompiler: Vineflower 1.11.1)

Jedes Unterverzeichnis ist ein Maven-Projekt:
  src/main/java       dekompilierter Java-Code
  src/main/resources  plugin.yml, config.yml, Modul-Configs, Skripte
  pom.xml             Original-pom aus dem Jar (bei SimpleVerse0/3 neu erzeugt)

Bauen: mvn clean package   (Java 21, NeptuneCommandWhitelist braucht laut pom Java 25)

Hinweis: Kommentare, Originalformatierung und Variablennamen (bei Lambdas/Schleifen) gehen beim
Kompilieren verloren. Der Code ist funktional, aber nicht zeichengleich mit dem Original.
