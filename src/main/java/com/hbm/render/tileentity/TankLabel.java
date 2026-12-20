package com.hbm.render.tileentity;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import org.lwjgl.opengl.GL11;

import com.hbm.inventory.fluid.FluidType;
import com.hbm.inventory.fluid.Fluids;
import com.hbm.inventory.fluid.tank.FluidTank;
import com.hbm.inventory.fluid.trait.FT_Corrosive;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.EnumChatFormatting;

/** Localized nameplates drawn on model faces with Minecraft's existing font atlas. */
public final class TankLabel {

	private static final int NEUTRAL = 0xFFFFFF;
	private static final double PADDING = 0.025;

	private TankLabel() { }

	static FluidType contents(FluidTank tank) {
		if(tank == null || tank.getFill() <= 0) return null;
		FluidType type = tank.getTankType();
		return type == Fluids.NONE ? null : type;
	}

	static int color(FluidType type) {
		int color = type == null ? -1 : type.getColor();
		return color >= 0 && color <= 0xFFFFFF ? color : NEUTRAL;
	}

	public static void reload() {
		for(Surface surface : Surface.values()) surface.labels.clear();
	}

	enum Surface {
		TANK_SIDE(3.55, 0.40), DAMAGED_SIDE(0.90, 0.40), BAT9000(0.90, 0.78), BARREL(0.69, 0.29);

		private final double width;
		private final double height;
		private final Map<FluidType, Layout> labels = new WeakHashMap<>();

		Surface(double width, double height) {
			this.width = width;
			this.height = height;
		}

		void render(FluidType type, double yaw, double radius, double y, double pitch) {
			render(type, yaw, 0, radius, y, pitch);
		}

		void render(FluidType type, double yaw, double x, double radius, double y, double pitch) {
			FontRenderer font = Minecraft.getMinecraft().fontRenderer;
			Layout label = labels.get(type);
			if(label == null) {
				label = layout(font, type);
				labels.put(type, label);
			}

			GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT);
			GL11.glPushMatrix();
			try {
				GL11.glRotated(yaw, 0, 1, 0);
				GL11.glTranslated(x, y, radius);
				GL11.glRotated(pitch, 1, 0, 0);
				GL11.glDisable(GL11.GL_LIGHTING);
				GL11.glDisable(GL11.GL_CULL_FACE);
				GL11.glDisable(GL11.GL_TEXTURE_2D);
				Tessellator tess = Tessellator.instance;
				tess.startDrawingQuads();
				tess.setColorOpaque_I(label.border);
				quad(tess, width / 2, height / 2, 0);
				tess.setColorOpaque_I(0x202124);
				quad(tess, width / 2 - 0.012, height / 2 - 0.012, 0.001);
				tess.draw();

				GL11.glEnable(GL11.GL_TEXTURE_2D);
				GL11.glTranslated(0, 0, 0.002);
				GL11.glScaled(label.scale, -label.scale, label.scale);
				int yText = -label.lines.size() * font.FONT_HEIGHT / 2;
				for(int i = 0; i < label.lines.size(); i++) {
					font.drawString(label.lines.get(i), -label.widths[i] / 2, yText, 0xFFFFFFFF);
					yText += font.FONT_HEIGHT;
				}
			} finally {
				GL11.glPopMatrix();
				GL11.glPopAttrib();
			}
		}

		private Layout layout(FontRenderer font, FluidType type) {
			String name = EnumChatFormatting.getTextWithoutFormattingCodes(type.getLocalizedName()).trim();
			if(name.isEmpty() || name.equals(type.getUnlocalizedName())) name = type.getName().replace('_', ' ');
			name = name.replaceAll("\\s+", " ");

			double textWidth = width - 2 * PADDING;
			double textHeight = height - 2 * PADDING;
			// Wrap at the size of two lines. If a translation needs more lines, fit the entire name.
			int wrapWidth = (int) (textWidth * 2 * font.FONT_HEIGHT / textHeight);
			List<String> lines = font.listFormattedStringToWidth(name, wrapWidth);
			int[] widths = new int[lines.size()];
			int widest = 1;
			for(int i = 0; i < lines.size(); i++) {
				widths[i] = font.getStringWidth(lines.get(i));
				widest = Math.max(widest, widths[i]);
			}

			double scale = Math.min(textWidth / widest, textHeight / (lines.size() * font.FONT_HEIGHT));
			FT_Corrosive corrosive = type.getTrait(FT_Corrosive.class);
			int border = type.isAntimatter() || corrosive != null && corrosive.isHighlyCorrosive() ? 0xE3493D : color(type);
			return new Layout(lines, widths, scale, border);
		}
	}

	private static void quad(Tessellator tess, double halfWidth, double halfHeight, double z) {
		tess.addVertex(-halfWidth, -halfHeight, z);
		tess.addVertex(halfWidth, -halfHeight, z);
		tess.addVertex(halfWidth, halfHeight, z);
		tess.addVertex(-halfWidth, halfHeight, z);
	}

	private static final class Layout {
		final List<String> lines;
		final int[] widths;
		final double scale;
		final int border;

		Layout(List<String> lines, int[] widths, double scale, int border) {
			this.lines = lines;
			this.widths = widths;
			this.scale = scale;
			this.border = border;
		}
	}
}
