# JOGL Sierpinski Gasket

Renders the Sierpinski Gasket fractal with Java and JOGL.

- Points are generated recursively.
- The vertex shader passes positions through.
- The fragment shader outputs one solid color.

## Folders

- `src/` holds the Java source.
- `lib/` is where the JOGL and JOML jars go (not committed).

## Run on a Mac

Put the jars in `lib/`, then from the project folder:

```
CP="lib/jogl-all.jar:lib/gluegen-rt.jar:lib/jogl-all-natives-macosx-universal.jar:lib/gluegen-rt-natives-macosx-universal.jar:lib/joml-1.10.9.jar"
javac -cp "$CP" -d out src/Sierpinski.java
java -cp "out:$CP" Sierpinski
```
