package com.hbm.compat.xenofactions;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import com.hbm.packet.PacketDispatcher;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.client.event.GuiScreenEvent;

/** Uses the Earth viewer's own viewport and projection, with no linkage to XenoFactions classes. */
public final class ResourceMapClient {
    public static final ResourceMapClient INSTANCE = new ResourceMapClient();
    private static final String EARTH_VIEWER = "com.hfr.client.earth.GuiXFEarthMap";
    private Class<?> viewer;
    private Field data, introduction;
    private Method inside, originX, originZ, mapWidth, mapHeight;
    private Object projection;
    private int minX, minZ, width, height;
    private boolean incompatible;
    private GuiScreen screen;
    private World world;
    private int token, x, z;
    private long sentAt;
    private ResourceMapPacket.Result result;

    private ResourceMapClient() { }

    @SubscribeEvent
    public void draw(GuiScreenEvent.DrawScreenEvent.Post event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (screen != event.gui || world != mc.theWorld) {
            screen = event.gui;
            world = mc.theWorld;
            result = null;
            sentAt = 0;
            token++;
        }
        if (world == null || mc.getNetHandler() == null || !EARTH_VIEWER.equals(screen.getClass().getName())) return;
        if (incompatible) return;
        try {
            if (viewer == null) bind(screen.getClass());
            Object current = data.get(screen);
            if (current == null || introduction.getBoolean(screen) || !(Boolean) inside.invoke(screen, event.mouseX, event.mouseY)) return;
            if (projection != current) readProjection(current);
            double u = (event.mouseX - (Double) originX.invoke(screen)) / (Double) mapWidth.invoke(screen);
            double v = (event.mouseY - (Double) originZ.invoke(screen)) / (Double) mapHeight.invoke(screen);
            if (!(u >= 0 && u < 1 && v >= 0 && v < 1)) return;
            int hoverX = MathHelper.floor_double(minX + u * width);
            int hoverZ = MathHelper.floor_double(minZ + v * height);
            long now = Minecraft.getSystemTime();
            boolean matching = sentAt != 0 && x == hoverX && z == hoverZ;
            if (matching && result != null) drawResult(event, mc);
            if (sentAt == 0 || now - sentAt >= (matching ? 5000 : 250)) {
                if (!matching) result = null;
                x = hoverX;
                z = hoverZ;
                sentAt = now;
                PacketDispatcher.wrapper.sendToServer(new ResourceMapPacket(++token, world.provider.dimensionId, x, z));
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError incompatibleViewer) {
            incompatible = true;
        }
    }

    void receive(ResourceMapPacket.Result response) {
        if (response.token == token) result = response;
    }

    private void drawResult(GuiScreenEvent.DrawScreenEvent.Post event, Minecraft mc) {
        String[] lines;
        if (result.estimate == null) {
            lines = new String[] {I18n.format("hbm.xf.resources.unknown")};
        } else {
            Object[] values = ResourceMapServer.lines(result.estimate);
            lines = new String[] {
                I18n.format(result.estimate.historical ? "hbm.xf.resources.cached" : "hbm.xf.resources.live", values[0]),
                I18n.format("hbm.xf.resources.oil", values[1], values[2]),
                I18n.format("hbm.xf.resources.gas", values[3], values[4]),
                I18n.format("hbm.xf.resources.bedrock", values[5])
            };
        }
        int w = 0;
        for (String line : lines) w = Math.max(w, mc.fontRenderer.getStringWidth(line));
        int h = lines.length * 10 + 6;
        int left = Math.max(0, Math.min(event.mouseX + 10, event.gui.width - w - 8));
        int top = Math.max(0, Math.min(event.mouseY + 10, event.gui.height - h));
        Gui.drawRect(left, top, left + w + 8, top + h, 0xee101622);
        for (int i = 0; i < lines.length; i++) mc.fontRenderer.drawStringWithShadow(lines[i], left + 4, top + 4 + i * 10, 0xffffff);
    }

    private void bind(Class<?> type) throws ReflectiveOperationException {
        data = field(type, "data");
        introduction = field(type, "introduction");
        inside = method(type, "inside", int.class, int.class);
        originX = method(type, "originX");
        originZ = method(type, "originZ");
        mapWidth = method(type, "mapWidth");
        mapHeight = method(type, "mapHeight");
        viewer = type;
    }

    private void readProjection(Object map) throws ReflectiveOperationException {
        Object profile = map.getClass().getField("profile").get(map);
        Class<?> type = profile.getClass();
        Object bounds = type.getMethod("getBounds").invoke(profile);
        minX = bounds.getClass().getField("minimumX").getInt(bounds);
        minZ = bounds.getClass().getField("minimumZ").getInt(bounds);
        width = ((Number) type.getMethod("getWidth").invoke(profile)).intValue();
        height = ((Number) type.getMethod("getHeight").invoke(profile)).intValue();
        projection = map;
    }

    private static Field field(Class<?> type, String name) throws ReflectiveOperationException {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static Method method(Class<?> type, String name, Class<?>... args) throws ReflectiveOperationException {
        Method method = type.getDeclaredMethod(name, args);
        method.setAccessible(true);
        return method;
    }
}
