package com.duckcraftian.upf.ps2.gfx;

import com.duckcraftian.upf.UPF;
import com.duckcraftian.upf.engine.gfx.Framebuffer;
import com.duckcraftian.upf.engine.gfx.FramebufferQuad;
import com.duckcraftian.upf.engine.gfx.ShaderProgram;
import com.duckcraftian.upf.impl.IDisposable;

import java.util.List;

import static com.duckcraftian.upf.ps2.gfx.GSBatch.INTS_PER_VERTEX;
import static org.lwjgl.opengl.GL11.*;

public class GSRenderer implements IDisposable {

    public static final int SCREEN_WIDTH = 640;
    public static final int SCREEN_HEIGHT = 448;

    private GSBatch batch;

    private ShaderProgram colorShader;
    private ShaderProgram blitShader;

    private Framebuffer frame;
    private FramebufferQuad screen;

    public GSRenderer() {
        batch = new GSBatch();
        colorShader = new ShaderProgram("shaders/ps2/gs_color");
        blitShader = new ShaderProgram("shaders/ps2/gs_blit");
        frame = new Framebuffer(SCREEN_WIDTH, SCREEN_HEIGHT, GL_NEAREST, GL_NEAREST, GL_RGBA8, true);
        screen = new FramebufferQuad(frame);
    }

    public void upload(List<GSVertex> triangles) {
        int count = triangles.size();
        int[] verts = new int[count * INTS_PER_VERTEX];

        for (int i = 0; i < count; i++) {
            GSVertex vertex = triangles.get(i);
            int at = i * INTS_PER_VERTEX;
            verts[at] = vertex.getX();
            verts[at + 1] = vertex.getY();
            verts[at + 2] = (int) vertex.getRgbaq();
            verts[at + 3] = (int) vertex.getZ();
        }

        batch.upload(verts);
    }

    public void onRender() {
        glClearDepth(0.0f);
        screen.begin();
        glEnable(GL_DEPTH_TEST);
        glDepthFunc(GL_GEQUAL);
        colorShader.begin();
        batch.draw();
        colorShader.end();
        glDisable(GL_DEPTH_TEST);
        screen.end();
        glClearDepth(1.0f);

        int windowWidth = UPF.WINDOW.getWindowWidth();
        int windowHeight = UPF.WINDOW.getWindowHeight();

        float scaleX = (float) windowWidth / SCREEN_WIDTH;
        float scaleY = (float) windowHeight / SCREEN_HEIGHT;
        float scale = Math.min(scaleX, scaleY);

        int width = Math.round(SCREEN_WIDTH * scale);
        int height = Math.round(SCREEN_HEIGHT * scale);
        int x = (windowWidth - width) / 2;
        int y = (windowHeight - height) / 2;

        glViewport(x, y, width, height);
        blitShader.begin();
        screen.draw();
        blitShader.end();
    }

    @Override
    public void onDispose() {
        colorShader.onDispose();
        blitShader.onDispose();

        batch.onDispose();

        screen.onDispose();
    }
}