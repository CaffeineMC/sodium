package net.caffeinemc.mods.sodium.client.gpu.device.backend;

import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;

public enum DrawBackend {
    OPENGL,
    VK_MULTIDRAW,
    VK_INDIRECT;

    public static final DrawBackend BACKEND = chooseBackend();

    private static DrawBackend chooseBackend() {
        GpuDevice device = RenderSystem.getDevice();

        if (device.getDeviceInfo().backendName().equals("OpenGL")) {
            return DrawBackend.OPENGL;
        } else if (device.getDeviceInfo().features().multiDrawDirectInterleaved()) {
            return DrawBackend.VK_MULTIDRAW;
        } else if (device.getDeviceInfo().features().multiDrawIndirect()) {
            return DrawBackend.VK_INDIRECT;
        } else {
            throw new IllegalStateException("Somehow, none of the multidraw backends are supported by this device.");
        }
    }

    public String getName() {
        return switch (this) {
            case OPENGL -> "gl_multidraw (sodium)";
            case VK_MULTIDRAW -> "ext_multidraw (sodium)";
            case VK_INDIRECT -> "indirect (sodium)";
        };
    }
}
