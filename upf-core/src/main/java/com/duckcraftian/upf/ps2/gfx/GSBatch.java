package com.duckcraftian.upf.ps2.gfx;

import com.duckcraftian.upf.impl.IDisposable;
import org.lwjgl.system.MemoryUtil;

import java.nio.IntBuffer;

import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL30.*;

public class GSBatch implements IDisposable {

    public static final int INTS_PER_VERTEX = 4;

    private int vao;
    private int vbo;
    private int vertexCount;

    public GSBatch() {
        vao = glGenVertexArrays();
        vbo = glGenBuffers();
        int stride = INTS_PER_VERTEX * 4;

        glBindVertexArray(vao);
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glEnableVertexAttribArray(0);
        glVertexAttribIPointer(0, 2, GL_INT, stride, 0);
        glEnableVertexAttribArray(1);
        glVertexAttribIPointer(1, 1, GL_INT, stride, 8);
        glEnableVertexAttribArray(2);
        glVertexAttribIPointer(2, 1, GL_INT, stride, 12);

        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindVertexArray(0);
    }

    public void upload(int[] data) {
        vertexCount = data.length / INTS_PER_VERTEX;
        IntBuffer buffer = MemoryUtil.memAllocInt(data.length);
        buffer.put(data).flip();
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glBufferData(GL_ARRAY_BUFFER, buffer, GL_DYNAMIC_DRAW);
        glBindBuffer(GL_ARRAY_BUFFER, 0);

        MemoryUtil.memFree(buffer);

    }

    public void draw() {
        glBindVertexArray(vao);
        glDrawArrays(GL_TRIANGLES, 0, vertexCount);
        glBindVertexArray(0);
    }

    @Override
    public void onDispose() {
        glDeleteVertexArrays(vao);
        glDeleteBuffers(vbo);
    }
}