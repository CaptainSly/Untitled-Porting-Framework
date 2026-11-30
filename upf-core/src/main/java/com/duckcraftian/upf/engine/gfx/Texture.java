package com.duckcraftian.upf.engine.gfx;

import com.duckcraftian.upf.impl.IDisposable;
import com.duckcraftian.upf.system.FileUtils;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE;
import static org.lwjgl.stb.STBImage.*;

public class Texture implements IDisposable {

    private int textureId;
    private String texturePath;

    private int width, height;

    public Texture(int width, int height, ByteBuffer buf) {
        this.texturePath = "";
        generateTexture(width, height, buf);
    }

    public Texture(String texturePath) {
        this.texturePath = texturePath;
        try {
            load(FileUtils.readBytes(texturePath));
        } catch (IOException | URISyntaxException e) {
            throw new RuntimeException("Could not read texture: " + texturePath, e);
        }
    }

    public Texture(byte[] bytes) {
        texturePath = "";
        load(bytes);
    }

    private void load(byte[] bytes) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer w = stack.mallocInt(1);
            IntBuffer h = stack.mallocInt(1);
            IntBuffer channels = stack.mallocInt(1);

            ByteBuffer fileBuffer = MemoryUtil.memAlloc(bytes.length);
            fileBuffer.put(bytes).flip();

            stbi_set_flip_vertically_on_load(true);
            ByteBuffer pixelBuffer = stbi_load_from_memory(fileBuffer, w, h, channels, 4);
            MemoryUtil.memFree(fileBuffer);
            if (pixelBuffer == null) throw new RuntimeException("Image could not be decoded " + texturePath);

            width = w.get();
            height = h.get();

            generateTexture(width, height, pixelBuffer);
            stbi_image_free(pixelBuffer);
        }
    }

    public void setSmooth() {
        bind();
        glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        unbind();
    }

    public void bind() {
        glBindTexture(GL_TEXTURE_2D, textureId);
    }

    public void unbind() {
        glBindTexture(GL_TEXTURE_2D, 0);
    }

    private void generateTexture(int width, int height, ByteBuffer buf) {
        textureId = glGenTextures();
        this.width = width;
        this.height = height;

        glBindTexture(GL_TEXTURE_2D, textureId);
        glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, width, height, 0, GL_RGBA, GL_UNSIGNED_BYTE, buf);
    }

    public void update(ByteBuffer pixels) {
        bind();
        glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
        glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, width, height, GL_RGBA, GL_UNSIGNED_BYTE, pixels);
        unbind();
    }

    public int getTextureId() {
        return textureId;
    }

    public String getTexturePath() {
        return texturePath;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    @Override
    public void onDispose() {
        glDeleteTextures(textureId);
    }
}