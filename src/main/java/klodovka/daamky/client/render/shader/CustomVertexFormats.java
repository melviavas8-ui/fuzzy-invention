package klodovka.daamky.client.render.shader;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.vertex.VertexFormat;

public final class CustomVertexFormats {
    private static final GpuFormat POSITION = GpuFormat.RGB32_FLOAT;
    private static final GpuFormat COLOR = GpuFormat.RGBA8_UNORM;
    private static final GpuFormat UV0 = GpuFormat.RG32_FLOAT;
    private static final GpuFormat UV1 = GpuFormat.RG16_SINT;
    private static final GpuFormat UV2 = GpuFormat.RG16_SINT;
    private static final GpuFormat NORMAL = GpuFormat.RGBA8_SNORM;
    private static final GpuFormat LINE_WIDTH = GpuFormat.R32_FLOAT;

    public static final VertexFormat POSITION_COLOR_TEX_OVERLAY_LIGHT_NORMAL_LINE_WIDTH = VertexFormat.builder(0)
        .addAttribute("Position", POSITION)
        .addAttribute("Color", COLOR)
        .addAttribute("UV0", UV0)
        .addAttribute("UV1", UV1)
        .addAttribute("UV2", UV2)
        .addAttribute("Normal", NORMAL)
        .addAttribute("LineWidth", LINE_WIDTH)
        .build();
    public static final VertexFormat POSITION_TEX_COLOR_LIGHT_LINE_WIDTH = VertexFormat.builder(0)
        .addAttribute("Position", POSITION)
        .addAttribute("UV0", UV0)
        .addAttribute("Color", COLOR)
        .addAttribute("UV2", UV2)
        .addAttribute("LineWidth", LINE_WIDTH)
        .build();
    public static final VertexFormat POSITION_TEX_LINE_WIDTH = VertexFormat.builder(0)
        .addAttribute("Position", POSITION)
        .addAttribute("UV0", UV0)
        .addAttribute("LineWidth", LINE_WIDTH)
        .build();

    private CustomVertexFormats() {
    }
}
