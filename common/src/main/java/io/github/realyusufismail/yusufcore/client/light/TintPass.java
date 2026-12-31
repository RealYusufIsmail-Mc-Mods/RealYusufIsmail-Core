package io.github.realyusufismail.yusufcore.client.light;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import io.github.realyusufismail.yusufcore.YusufCore;
import io.github.realyusufismail.yusufcore.light.LightAtlas;
import io.github.realyusufismail.yusufcore.light.LightTint;
import io.github.realyusufismail.yusufcore.light.MovingLights;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.List;
import java.util.stream.Collectors;

// draws the colour of each light over the world, from the depth of what is already drawn
final class TintPass {
    private static final int DEPTH_UNIT = GL13.GL_TEXTURE0;
    private static final int ATLAS_UNIT = GL13.GL_TEXTURE1;

    private static final String SHARED = "#define MAX_LIGHTS " + MovingLights.MAX_LIGHTS
            + "\n#define ACROSS " + LightAtlas.ACROSS + ".0\n#define SLOT " + LightAtlas.SLOT + ".0\n";

    private static TintPass instance;
    private static boolean failed;

    private final int program;
    private final int vertexArray;
    private final int framebuffer;
    private final int atlas;
    private final int inverseViewProjection;
    private final int count;
    private final int lights;
    private final int spreads;
    private final int corners;
    private final int tints;
    private final int flickers;
    private int checkedTexture;
    private int checkedWidth;
    private int checkedHeight;

    private TintPass() throws IOException {
        program = link();
        inverseViewProjection = GL20.glGetUniformLocation(program, "InverseViewProjection");
        count = GL20.glGetUniformLocation(program, "Count");
        lights = GL20.glGetUniformLocation(program, "Lights");
        spreads = GL20.glGetUniformLocation(program, "Spreads");
        corners = GL20.glGetUniformLocation(program, "Corners");
        tints = GL20.glGetUniformLocation(program, "Tints");
        flickers = GL20.glGetUniformLocation(program, "Flickers");
        GlStateManager._glUseProgram(program);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "Depth"), DEPTH_UNIT - GL13.GL_TEXTURE0);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "Fields"), ATLAS_UNIT - GL13.GL_TEXTURE0);
        vertexArray = GlStateManager._glGenVertexArrays();
        framebuffer = GlStateManager.glGenFramebuffers();
        atlas = createAtlas();
    }

    static boolean failed() {
        return failed;
    }

    static void draw(LightTint.Frame frame, List<LightAtlas.Upload> uploads, Matrix4f frustumMatrix,
                     Matrix4f projectionMatrix, RenderTarget target) {
        State before = new State();
        try {
            if (instance == null) {
                instance = new TintPass();
            }
            instance.upload(uploads);
            instance.render(frame, new Matrix4f(projectionMatrix).mul(frustumMatrix).invert(), target);
        } catch (IOException | RuntimeException e) {
            failed = true;
            YusufCore.LOGGER.warn("Coloured light is off", e);
        } finally {
            before.restore();
        }
    }

    private void upload(List<LightAtlas.Upload> uploads) {
        if (uploads.isEmpty()) {
            return;
        }
        readTightly();
        GlStateManager._activeTexture(ATLAS_UNIT);
        GL11.glBindTexture(GL12.GL_TEXTURE_3D, atlas);
        for (LightAtlas.Upload upload : uploads) {
            ByteBuffer texels = MemoryUtil.memAlloc(upload.texels().length).put(upload.texels()).flip();
            int side = upload.side();
            GL12.glTexSubImage3D(GL12.GL_TEXTURE_3D, 0, upload.u(), upload.v(), 0, side, side, side,
                    GL30.GL_RG, GL11.GL_UNSIGNED_BYTE, texels);
            MemoryUtil.memFree(texels);
        }
    }

    private void render(LightTint.Frame frame, Matrix4f inverse, RenderTarget target) {
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, framebuffer);
        attach(target);
        GlStateManager._viewport(0, 0, target.width, target.height);
        GlStateManager._disableDepthTest();
        GlStateManager._disableCull();
        GlStateManager._enableBlend();
        GL14.glBlendEquation(GL14.GL_FUNC_ADD);
        GlStateManager._blendFuncSeparate(GL11.GL_DST_COLOR, GL11.GL_SRC_COLOR, GL11.GL_ZERO, GL11.GL_ONE);
        GlStateManager._colorMask(true, true, true, false);
        GlStateManager._activeTexture(DEPTH_UNIT);
        GlStateManager._bindTexture(target.getDepthTextureId());
        GlStateManager._activeTexture(ATLAS_UNIT);
        GL11.glBindTexture(GL12.GL_TEXTURE_3D, atlas);

        GlStateManager._glUseProgram(program);
        GL20.glUniformMatrix4fv(inverseViewProjection, false, inverse.get(new float[16]));
        GL20.glUniform1i(count, frame.count());
        GL20.glUniform4fv(lights, frame.lights());
        GL20.glUniform4fv(spreads, frame.spreads());
        GL20.glUniform4fv(corners, frame.corners());
        GL20.glUniform4fv(tints, frame.tints());
        GL20.glUniform1fv(flickers, frame.flickers());
        GlStateManager._glBindVertexArray(vertexArray);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
    }

    // every frame, because a resize can give the new texture the old one's id
    private void attach(RenderTarget target) {
        int colour = target.getColorTextureId();
        GlStateManager._glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D,
                colour, 0);
        if (colour != checkedTexture || target.width != checkedWidth || target.height != checkedHeight) {
            int status = GlStateManager.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER);
            if (status != GL30.GL_FRAMEBUFFER_COMPLETE) {
                throw new IllegalStateException("Framebuffer status " + status);
            }
            checkedTexture = colour;
            checkedWidth = target.width;
            checkedHeight = target.height;
        }
    }

    private static int createAtlas() {
        int texture = GlStateManager._genTexture();
        GlStateManager._activeTexture(ATLAS_UNIT);
        GL11.glBindTexture(GL12.GL_TEXTURE_3D, texture);
        GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL12.GL_TEXTURE_MAX_LEVEL, 0);
        GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL12.GL_TEXTURE_WRAP_R, GL12.GL_CLAMP_TO_EDGE);
        readTightly();
        ByteBuffer empty = MemoryUtil.memCalloc(2 * LightAtlas.WIDTH * LightAtlas.HEIGHT * LightAtlas.DEPTH);
        GL12.glTexImage3D(GL12.GL_TEXTURE_3D, 0, GL30.GL_RG8, LightAtlas.WIDTH, LightAtlas.HEIGHT, LightAtlas.DEPTH,
                0, GL30.GL_RG, GL11.GL_UNSIGNED_BYTE, empty);
        MemoryUtil.memFree(empty);
        return texture;
    }

    // an unpack buffer or pixel store setting left by the last upload would change what is read
    private static void readTightly() {
        GlStateManager._glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
        for (int setting : State.PIXEL_STORE) {
            GlStateManager._pixelStore(setting, setting == GL11.GL_UNPACK_ALIGNMENT ? 1 : 0);
        }
    }

    private static int link() throws IOException {
        int vertex = compile(GL20.GL_VERTEX_SHADER, "shaders/light_tint.vsh");
        int fragment = compile(GL20.GL_FRAGMENT_SHADER, "shaders/light_tint.fsh");
        int program = GlStateManager.glCreateProgram();
        GlStateManager.glAttachShader(program, vertex);
        GlStateManager.glAttachShader(program, fragment);
        GlStateManager.glLinkProgram(program);
        GlStateManager.glDeleteShader(vertex);
        GlStateManager.glDeleteShader(fragment);
        if (GlStateManager.glGetProgrami(program, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            throw new IllegalStateException(GlStateManager.glGetProgramInfoLog(program, 4096));
        }
        return program;
    }

    private static int compile(int type, String path) throws IOException {
        ResourceLocation location = ResourceLocation.fromNamespaceAndPath(YusufCore.MOD_ID, path);
        int shader = GlStateManager.glCreateShader(type);
        try (BufferedReader source = Minecraft.getInstance().getResourceManager().openAsReader(location)) {
            String version = source.readLine();
            GlStateManager.glShaderSource(shader, List.of(version + "\n" + SHARED
                    + source.lines().collect(Collectors.joining("\n"))));
        }
        GlStateManager.glCompileShader(shader);
        if (GlStateManager.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            throw new IllegalStateException(path + ": " + GlStateManager.glGetShaderInfoLog(shader, 4096));
        }
        return shader;
    }

    // what this pass changes, read from GL so that it and GlStateManager's cache end up as they were
    private static final class State {
        private static final int[] PIXEL_STORE = {GL11.GL_UNPACK_ALIGNMENT, GL11.GL_UNPACK_ROW_LENGTH,
                GL12.GL_UNPACK_IMAGE_HEIGHT, GL11.GL_UNPACK_SKIP_PIXELS, GL11.GL_UNPACK_SKIP_ROWS,
                GL12.GL_UNPACK_SKIP_IMAGES};

        private final int drawFramebuffer = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        private final int readFramebuffer = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        private final int[] viewport = new int[4];
        private final int program = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        private final int vertexArray = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
        private final int activeTexture = GlStateManager._getActiveTexture();
        private final int depthUnitTexture;
        private final int atlasUnitTexture;
        private final int unpackBuffer = GL11.glGetInteger(GL21.GL_PIXEL_UNPACK_BUFFER_BINDING);
        private final int[] pixelStore = new int[PIXEL_STORE.length];
        private final boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        private final int sourceColour = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
        private final int destinationColour = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        private final int sourceAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
        private final int destinationAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        private final int colourEquation = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_RGB);
        private final int alphaEquation = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_ALPHA);
        private final boolean depthTest = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        private final boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        private final boolean[] colourMask = new boolean[4];

        private State() {
            GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
            for (int i = 0; i < PIXEL_STORE.length; i++) {
                pixelStore[i] = GL11.glGetInteger(PIXEL_STORE[i]);
            }
            try (MemoryStack stack = MemoryStack.stackPush()) {
                ByteBuffer mask = stack.malloc(4);
                GL11.glGetBooleanv(GL11.GL_COLOR_WRITEMASK, mask);
                for (int i = 0; i < colourMask.length; i++) {
                    colourMask[i] = mask.get(i) != 0;
                }
            }
            GlStateManager._activeTexture(DEPTH_UNIT);
            depthUnitTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            GlStateManager._activeTexture(ATLAS_UNIT);
            atlasUnitTexture = GL11.glGetInteger(GL12.GL_TEXTURE_BINDING_3D);
            GlStateManager._activeTexture(activeTexture);
        }

        private void restore() {
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, drawFramebuffer);
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, readFramebuffer);
            GlStateManager._viewport(viewport[0], viewport[1], viewport[2], viewport[3]);
            GlStateManager._glUseProgram(program);
            GlStateManager._glBindVertexArray(vertexArray);
            GlStateManager._activeTexture(DEPTH_UNIT);
            GlStateManager._bindTexture(depthUnitTexture);
            GlStateManager._activeTexture(ATLAS_UNIT);
            GL11.glBindTexture(GL12.GL_TEXTURE_3D, atlasUnitTexture);
            GlStateManager._activeTexture(activeTexture);
            GlStateManager._glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, unpackBuffer);
            for (int i = 0; i < PIXEL_STORE.length; i++) {
                GlStateManager._pixelStore(PIXEL_STORE[i], pixelStore[i]);
            }
            if (blend) {
                GlStateManager._enableBlend();
            } else {
                GlStateManager._disableBlend();
            }
            GlStateManager._blendFuncSeparate(sourceColour, destinationColour, sourceAlpha, destinationAlpha);
            GL20.glBlendEquationSeparate(colourEquation, alphaEquation);
            if (depthTest) {
                GlStateManager._enableDepthTest();
            } else {
                GlStateManager._disableDepthTest();
            }
            if (cull) {
                GlStateManager._enableCull();
            } else {
                GlStateManager._disableCull();
            }
            GlStateManager._colorMask(colourMask[0], colourMask[1], colourMask[2], colourMask[3]);
        }
    }
}
