import javax.swing.*;
import java.nio.FloatBuffer;
import com.jogamp.common.nio.Buffers;
import com.jogamp.opengl.*;
import com.jogamp.opengl.awt.GLCanvas;

public class Sierpinski extends JFrame implements GLEventListener {

	private GLCanvas myCanvas;

	// How many times to split the triangle; each level triples the point count.
	private static final int DEPTH = 10;

	// Flat list of x,y pairs for every point in the gasket.
	private float[] points;
	private int pointCount = 0;

	// ID of the compiled shader program (vertex + fragment).
	private int renderingProgram;

	// OpenGL IDs for the vertex array and the buffer holding the points.
	private int[] vao = new int[1];
	private int[] vbo = new int[1];

	public Sierpinski() {
		setTitle("Sierpinski Gasket");
		setSize(600, 600);
		setLocation(200, 200);
		// Ask for a GL4 profile so the #version 410 shaders are supported.
		GLCapabilities caps = new GLCapabilities(GLProfile.get(GLProfile.GL4));
		myCanvas = new GLCanvas(caps);
		myCanvas.addGLEventListener(this);
		this.add(myCanvas);
		setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		setVisible(true);
	}

	// Runs once when OpenGL is ready: build points, shaders, and GPU buffers.
	public void init(GLAutoDrawable drawable) {
		GL4 gl = (GL4) GLContext.getCurrentGL();

		// Each point needs 2 floats (x, y); there are 3^DEPTH points.
		points = new float[2 * (int) Math.pow(3, DEPTH)];
		// Corners of the big triangle, in OpenGL screen coordinates (-1 to 1).
		subdivide(-0.9f, -0.9f, 0.9f, -0.9f, 0.0f, 0.9f, DEPTH);
		System.out.println("Points generated: " + pointCount);

		renderingProgram = createShaderProgram(gl);
		setupBuffers(gl);
	}

	// Copies the points into a GPU buffer and tells OpenGL how to read them.
	private void setupBuffers(GL4 gl) {
		// A VAO remembers how the buffer data is laid out.
		gl.glGenVertexArrays(1, vao, 0);
		gl.glBindVertexArray(vao[0]);

		// A VBO holds the point data on the GPU.
		gl.glGenBuffers(1, vbo, 0);
		gl.glBindBuffer(GL4.GL_ARRAY_BUFFER, vbo[0]);
		FloatBuffer buf = Buffers.newDirectFloatBuffer(points, 0, pointCount * 2);
		gl.glBufferData(GL4.GL_ARRAY_BUFFER, buf.limit() * 4L, buf, GL4.GL_STATIC_DRAW);

		// Attribute 0 (the vertex shader's position) reads 2 floats per point.
		gl.glVertexAttribPointer(0, 2, GL4.GL_FLOAT, false, 0, 0);
		gl.glEnableVertexAttribArray(0);
	}

	// Splits a triangle into three smaller corner triangles, skipping the middle hole.
	private void subdivide(float ax, float ay, float bx, float by, float cx, float cy, int depth) {
		if (depth == 0) {
			// Smallest triangle reached: store its center as one point.
			points[2 * pointCount] = (ax + bx + cx) / 3.0f;
			points[2 * pointCount + 1] = (ay + by + cy) / 3.0f;
			pointCount++;
			return;
		}
		// Midpoints of each side of the triangle.
		float abx = (ax + bx) / 2.0f, aby = (ay + by) / 2.0f;
		float bcx = (bx + cx) / 2.0f, bcy = (by + cy) / 2.0f;
		float acx = (ax + cx) / 2.0f, acy = (ay + cy) / 2.0f;
		// Recurse into the three corner triangles only.
		subdivide(ax, ay, abx, aby, acx, acy, depth - 1);
		subdivide(abx, aby, bx, by, bcx, bcy, depth - 1);
		subdivide(acx, acy, bcx, bcy, cx, cy, depth - 1);
	}

	// Reads a shader file and returns its lines.
	private String[] readShaderSource(String filename) {
		try {
			java.util.List<String> lines = java.nio.file.Files.readAllLines(java.nio.file.Paths.get(filename));
			String[] source = new String[lines.size()];
			for (int i = 0; i < source.length; i++) {
				source[i] = lines.get(i) + "\n";
			}
			return source;
		} catch (java.io.IOException e) {
			System.out.println("Could not read shader file: " + filename);
			return new String[0];
		}
	}

	// Compiles both shaders and links them into one program.
	private int createShaderProgram(GL4 gl) {
		// Vertex shader passes positions through; fragment shader outputs one color.
		String[] vShaderSource = readShaderSource("shaders/vertShader.glsl");
		String[] fShaderSource = readShaderSource("shaders/fragShader.glsl");

		int vShader = gl.glCreateShader(GL4.GL_VERTEX_SHADER);
		gl.glShaderSource(vShader, vShaderSource.length, vShaderSource, null, 0);
		gl.glCompileShader(vShader);
		printShaderLog(gl, vShader, "vertex");

		int fShader = gl.glCreateShader(GL4.GL_FRAGMENT_SHADER);
		gl.glShaderSource(fShader, fShaderSource.length, fShaderSource, null, 0);
		gl.glCompileShader(fShader);
		printShaderLog(gl, fShader, "fragment");

		int program = gl.glCreateProgram();
		gl.glAttachShader(program, vShader);
		gl.glAttachShader(program, fShader);
		gl.glLinkProgram(program);

		// Shaders are copied into the program, so the originals can go.
		gl.glDeleteShader(vShader);
		gl.glDeleteShader(fShader);
		return program;
	}

	// Prints a message if the shader failed to compile.
	private void printShaderLog(GL4 gl, int shader, String name) {
		int[] status = new int[1];
		gl.glGetShaderiv(shader, GL4.GL_COMPILE_STATUS, status, 0);
		if (status[0] == 1) {
			System.out.println(name + " shader compiled OK");
		} else {
			int[] len = new int[1];
			gl.glGetShaderiv(shader, GL4.GL_INFO_LOG_LENGTH, len, 0);
			byte[] log = new byte[len[0]];
			gl.glGetShaderInfoLog(shader, len[0], null, 0, log, 0);
			System.out.println(name + " shader error: " + new String(log));
		}
	}

	// Runs every frame: clear the screen, then draw all points.
	public void display(GLAutoDrawable drawable) {
		GL4 gl = (GL4) GLContext.getCurrentGL();
		gl.glClearColor(0.1f, 0.1f, 0.1f, 1.0f);
		gl.glClear(GL4.GL_COLOR_BUFFER_BIT);

		// Allow the vertex shader to set the point size.
		gl.glEnable(GL4.GL_PROGRAM_POINT_SIZE);
		gl.glUseProgram(renderingProgram);
		gl.glBindVertexArray(vao[0]);
		// Draw every point as a dot.
		gl.glDrawArrays(GL4.GL_POINTS, 0, pointCount);
	}

	public void reshape(GLAutoDrawable drawable, int x, int y, int width, int height) {
	}

	public void dispose(GLAutoDrawable drawable) {
	}

	public static void main(String[] args) {
		new Sierpinski();
	}
}
