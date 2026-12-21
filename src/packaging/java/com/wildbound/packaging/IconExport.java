package com.wildbound.packaging;

import com.wildbound.ui.CreatureArt;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import javax.imageio.ImageIO;

/**
 * Writes the app icon (the in-game icon, drawn by {@link CreatureArt#icon}) in the formats the
 * native packages need: icon.png (Linux), icon.ico (Windows) and icon.icns (macOS). Both .ico and
 * .icns hold PNG images, which every supported OS version reads.
 */
public final class IconExport
{
	private IconExport() { }

	public static void main(String[] args) throws IOException
	{
		Path dir = Paths.get(args.length > 0 ? args[0] : "build/icons");
		Files.createDirectories(dir);
		Files.write(dir.resolve("icon.png"), png(512));
		Files.write(dir.resolve("icon.ico"), ico(16, 24, 32, 48, 64, 128, 256));
		Files.write(dir.resolve("icon.icns"), icns());
		System.out.println("Icons written to " + dir.toAbsolutePath());
	}

	private static byte[] png(int size) throws IOException
	{
		BufferedImage img = CreatureArt.icon(size);
		ByteArrayOutputStream o = new ByteArrayOutputStream();
		ImageIO.write(img, "png", o);
		return o.toByteArray();
	}

	private static byte[] ico(int... sizes) throws IOException
	{
		byte[][] imgs = new byte[sizes.length][];
		for (int i = 0; i < sizes.length; i++) imgs[i] = png(sizes[i]);
		int header = 6 + 16 * sizes.length, total = header;
		for (byte[] b : imgs) total += b.length;
		ByteBuffer bb = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN);
		bb.putShort((short) 0).putShort((short) 1).putShort((short) sizes.length);
		int offset = header;
		for (int i = 0; i < sizes.length; i++)
		{
			int s = sizes[i] >= 256 ? 0 : sizes[i];
			bb.put((byte) s).put((byte) s).put((byte) 0).put((byte) 0);
			bb.putShort((short) 1).putShort((short) 32).putInt(imgs[i].length).putInt(offset);
			offset += imgs[i].length;
		}
		for (byte[] b : imgs) bb.put(b);
		return bb.array();
	}

	private static byte[] icns() throws IOException
	{
		String[] types = {"icp4", "icp5", "icp6", "ic07", "ic08", "ic09", "ic10"};
		int[] sizes = {16, 32, 64, 128, 256, 512, 1024};
		ByteArrayOutputStream body = new ByteArrayOutputStream();
		DataOutputStream d = new DataOutputStream(body);
		for (int i = 0; i < types.length; i++)
		{
			byte[] p = png(sizes[i]);
			d.writeBytes(types[i]);
			d.writeInt(p.length + 8);
			d.write(p);
		}
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		DataOutputStream o = new DataOutputStream(out);
		o.writeBytes("icns");
		o.writeInt(body.size() + 8);
		o.write(body.toByteArray());
		return out.toByteArray();
	}
}
